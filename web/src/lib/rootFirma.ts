// app-root-approva-07-12 (Franz 07/12 22:33): i comandi di root dello Yoga si approvano dal telefono con una firma al posto della
// password. Qui i valori che si firmano, byte per byte come il servizio approva-root (il suo PROTOCOLLO.md, §4, §5, §8; vettori in
// contract/root-vettori.json). Gemello di RootFirma.kt. Regola: D si ricalcola dall'argv che la scheda mostra, con id e sfida della
// scheda; il campo da_firmare che arriva dal relay non si usa mai, così quello che Franz legge è quello che firma.

const enc = new TextEncoder()

export const b64u = {
  enc(b: Uint8Array): string {
    let s = ''
    for (const x of b) s += String.fromCharCode(x)
    return btoa(s).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
  },
  dec(s: string): Uint8Array {
    const t = s.replace(/-/g, '+').replace(/_/g, '/')
    const bin = atob(t + '='.repeat((4 - (t.length % 4)) % 4))
    return Uint8Array.from(bin, c => c.charCodeAt(0))
  },
}

const cat = (...parts: Uint8Array[]): Uint8Array => {
  const out = new Uint8Array(parts.reduce((n, p) => n + p.length, 0))
  let o = 0
  for (const p of parts) { out.set(p, o); o += p.length }
  return out
}
const sha256 = async (b: Uint8Array): Promise<Uint8Array> => new Uint8Array(await crypto.subtle.digest('SHA-256', b as BufferSource))
const fromHex = (h: string): Uint8Array => {
  if (!/^(?:[0-9a-f]{2})*$/i.test(h)) throw new Error('esadecimale non valido')
  return Uint8Array.from(h.match(/../g) ?? [], x => parseInt(x, 16))
}
const fixed = (b: Uint8Array, n: number, what: string): Uint8Array => {
  if (b.length !== n) throw new Error(`${what}: ${b.length} byte invece di ${n}`)
  return b
}
const Z = new Uint8Array([0])

/** Ogni argomento in UTF-8 seguito da uno zero (§4): niente JSON canonico. */
export function cmdBytes(argv: string[]): Uint8Array {
  return cat(...argv.flatMap(a => [enc.encode(a), Z]))
}

export const comandoSha256 = (argv: string[]) => sha256(cmdBytes(argv))

/** D = SHA-256("approva-root/v1/approva" ‖ 0 ‖ id(16) ‖ sfida(32) ‖ SHA-256(cmd_bytes)). */
export async function valoreD(id: string, sfida: string, argv: string[]): Promise<Uint8Array> {
  return sha256(cat(enc.encode('approva-root/v1/approva'), Z, fixed(fromHex(id), 16, 'id'), fixed(b64u.dec(sfida), 32, 'sfida'), await comandoSha256(argv)))
}

const ALFABETO = /^[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{10}$/

/** Il codice di abbinamento che compare sullo Yoga (XXXXX-XXXXX): maiuscolo, senza spazi né trattini; null se non è un codice. */
export function normalizzaCodice(c: string): string | null {
  const n = c.toUpperCase().replace(/[\s-]/g, '')
  return ALFABETO.test(n) ? n : null
}

/** R = SHA-256("approva-root/v1/registra" ‖ 0 ‖ reg_id(16) ‖ nonce(32) ‖ codice(10) ‖ SHA-256(SPKI DER)). */
export async function valoreR(regId: string, nonce: string, codice: string, spki: Uint8Array): Promise<Uint8Array> {
  const c = normalizzaCodice(codice)
  if (!c) throw new Error('codice non valido')
  return sha256(cat(enc.encode('approva-root/v1/registra'), Z, fixed(fromHex(regId), 16, 'reg_id'), fixed(b64u.dec(nonce), 32, 'nonce'), enc.encode(c), await sha256(spki)))
}

/** L'impronta che Franz confronta con quella sullo Yoga: i primi 8 byte di SHA-256(SPKI) in esadecimale minuscolo, a gruppi di 4. */
export async function impronta(spki: Uint8Array): Promise<string> {
  const h = [...(await sha256(spki)).slice(0, 8)].map(x => x.toString(16).padStart(2, '0')).join('')
  return h.match(/.{4}/g)!.join(' ')
}

/** I primi 16 byte di SHA-256(SPKI), in base64url. */
export const keyId = async (spki: Uint8Array) => b64u.enc((await sha256(spki)).slice(0, 16))

/** La firma di tipo webauthn (§5) dai campi di un'asserzione: la firma ES256 di WebAuthn è già DER. */
export function firmaWebauthn(a: { rawId: Uint8Array; authenticatorData: Uint8Array; clientDataJSON: Uint8Array; signature: Uint8Array }) {
  return {
    tipo: 'webauthn' as const,
    credential_id: b64u.enc(a.rawId),
    authenticator_data: b64u.enc(a.authenticatorData),
    client_data_json: b64u.enc(a.clientDataJSON),
    firma: b64u.enc(a.signature),
  }
}
