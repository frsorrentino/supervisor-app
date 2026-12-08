import { b64u, firmaWebauthn, impronta, valoreD, valoreR } from './rootFirma'
import { flagBE, RP_ID, webauthnLocale } from './rootCard'
import type { RootRequest } from './contract'

// app-root-approva-07-12: la firma dei comandi di root dalla web e dalla PWA, con WebAuthn (PROTOCOLLO.md di approva-root, §5 e §8,
// tipo `webauthn`). Le API dirette di navigator.credentials con i byte, senza i parse…FromJSON: vanno anche sui browser che non li
// hanno e non serve un polyfill. Lo Yoga accetta solo una chiave che non si sincronizza (flag BE a 0) e con l'impronta o il PIN (UV):
// una passkey del Gestore password di Google o di iCloud si sincronizza e la rifiuterebbe, quindi la registrazione lo controlla
// subito e lo dice invece di mandarla. Sul telefono la strada è l'app Android, con la chiave nel Keystore.

/** La chiave registrata da questo browser: l'id della credenziale, l'impronta e da quando; `confermata` dopo il «si» sullo Yoga. */
export type ChiaveWeb = { credential_id: string; impronta: string; at: number; reg_id: string; confermata: boolean }
const KEY = 'cm.root.chiave'

export function leggiChiave(): ChiaveWeb | null {
  try { const s = localStorage.getItem(KEY); return s ? JSON.parse(s) as ChiaveWeb : null } catch { return null }
}
export function salvaChiave(c: ChiaveWeb | null) {
  try { if (c) localStorage.setItem(KEY, JSON.stringify(c)); else localStorage.removeItem(KEY) } catch { /* resta in memoria */ }
}

export type Errore = 'locale' | 'non_supportato' | 'annullato' | 'nessuna_chiave' | 'sincronizzata' | 'altro'
export type Firmato = { ok: true; firma: ReturnType<typeof firmaWebauthn> } | { ok: false; errore: Errore; testo?: string }

const supportato = () => typeof PublicKeyCredential !== 'undefined' && !!navigator.credentials
const errore = (e: unknown): Firmato => {
  const n = (e as { name?: string })?.name
  return { ok: false, errore: n === 'NotAllowedError' || n === 'AbortError' ? 'annullato' : 'altro', testo: (e as Error)?.message }
}

/** Il motivo per cui questa pagina non firma, o null: fuori dal dominio pubblico, o un browser senza WebAuthn. */
export const nonFirma = (): Errore | null => (webauthnLocale(location.origin) ? 'locale' : !supportato() ? 'non_supportato' : null)

async function asserzione(credentialId: string, challenge: Uint8Array): Promise<Firmato> {
  try {
    const c = await navigator.credentials.get({
      publicKey: {
        challenge: challenge as BufferSource, rpId: RP_ID, userVerification: 'required', timeout: 120_000,
        // Solo la chiave registrata: mai una passkey qualunque del browser.
        allowCredentials: [{ type: 'public-key', id: b64u.dec(credentialId) as BufferSource }],
      },
    }) as PublicKeyCredential | null
    if (!c) return { ok: false, errore: 'annullato' }
    const r = c.response as AuthenticatorAssertionResponse
    return {
      ok: true,
      firma: firmaWebauthn({ rawId: new Uint8Array(c.rawId), authenticatorData: new Uint8Array(r.authenticatorData), clientDataJSON: new Uint8Array(r.clientDataJSON), signature: new Uint8Array(r.signature) }),
    }
  } catch (e) { return errore(e) }
}

/** Firma la scheda: D ricalcolato dall'argv che la scheda mostra, con la chiave registrata e l'impronta. */
export async function firmaScheda(r: RootRequest): Promise<Firmato> {
  const no = nonFirma()
  if (no) return { ok: false, errore: no }
  const k = leggiChiave()
  if (!k?.confermata) return { ok: false, errore: 'nessuna_chiave' }
  return asserzione(k.credential_id, await valoreD(r.id, r.sfida, r.comando))
}

export type InfoRegistrazione = { reg_id: string; nonce: string; rp_id?: string; scade: number }
export type Registrazione =
  | { ok: true; cmd: { arg: string; tipo: 'webauthn'; spki: string; credential_id: string; firma: ReturnType<typeof firmaWebauthn>; attestazione: null }; impronta: string }
  | { ok: false; errore: Errore; testo?: string }

/**
 * Crea la chiave e firma R (§8, passo 4: per webauthn un `get` dopo il `create`, challenge = R). Torna i campi di `root_registra` e
 * l'impronta da confrontare con quella sullo Yoga; una chiave che si sincronizza si ferma qui, prima di arrivare allo Yoga.
 */
export async function creaChiave(info: InfoRegistrazione, codice: string): Promise<Registrazione> {
  const no = nonFirma()
  if (no) return { ok: false, errore: no }
  if ((info.rp_id ?? RP_ID) !== RP_ID) return { ok: false, errore: 'locale' }
  let cred: PublicKeyCredential | null
  try {
    cred = await navigator.credentials.create({
      publicKey: {
        rp: { id: RP_ID, name: 'Supervisor' },
        user: { id: crypto.getRandomValues(new Uint8Array(16)) as BufferSource, name: 'approva-root', displayName: 'Comandi di root dello Yoga' },
        challenge: b64u.dec(info.nonce) as BufferSource,
        // Solo ES256 (P-256): è l'unica che lo Yoga verifica.
        pubKeyCredParams: [{ type: 'public-key', alg: -7 }],
        // Non serve trovarla senza id (la si chiede sempre per id), e una chiave non residente ha più probabilità di restare sul dispositivo.
        authenticatorSelection: { residentKey: 'discouraged', userVerification: 'required' },
        attestation: 'none', timeout: 120_000,
        ...({ hints: ['security-key', 'client-device'] } as object),
      },
    }) as PublicKeyCredential | null
  } catch (e) { const x = errore(e); return x.ok ? { ok: false, errore: 'altro' } : x }
  if (!cred) return { ok: false, errore: 'annullato' }
  const att = cred.response as AuthenticatorAttestationResponse
  const spkiBuf = att.getPublicKey?.()
  if (!spkiBuf) return { ok: false, errore: 'non_supportato' }
  if (flagBE(new Uint8Array(att.getAuthenticatorData()))) return { ok: false, errore: 'sincronizzata' }
  const spki = new Uint8Array(spkiBuf)
  const credentialId = b64u.enc(new Uint8Array(cred.rawId))
  const f = await asserzione(credentialId, await valoreR(info.reg_id, info.nonce, codice, spki))
  if (!f.ok) return f
  return { ok: true, impronta: await impronta(spki), cmd: { arg: info.reg_id, tipo: 'webauthn', spki: b64u.enc(spki), credential_id: credentialId, firma: f.firma, attestazione: null } }
}
