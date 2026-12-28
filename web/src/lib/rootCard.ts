import type { RootDevice, RootRequest } from './contract'

// app-root-approva-07-12 (Franz 07/12 22:33, mockup approvato l'08/12 alle 07:06): le regole della scheda «Comando di root» e della
// registrazione del telefono che non sono disegno. Gemello di RootCard.kt, con gli stessi casi nei test. Il protocollo è PROTOCOLLO.md
// di approva-root: la scheda mostra il comando intero; con un comando fuori dall'elenco consueto il tasto da tenere premuto si sblocca
// solo dopo «Ho letto il comando intero».

/** Dove si approva un comando di root: qui, su un altro dispositivo (col suo nome, se c'è), o da nessuna parte finché non se ne registra uno. */
export type Dove = { dove: 'qui' } | { dove: 'altrove'; nome: string | null } | { dove: 'registra' }
/**
 * app-root-dispositivo-28-12: qui solo se `root_device` è questo dispositivo e la chiave c'è. Senza `root_device` (null, o un supervisor di
 * prima) o senza il proprio id (il relay in casa) decide la chiave di qui, così chi può firmare non resta mai senza la scheda.
 */
export function doveApprovare(d: RootDevice | null | undefined, mioId: string | null, chiave: boolean): Dove {
  if (chiave && (!d || mioId == null || d.id === mioId)) return { dove: 'qui' }
  if (!d || d.id === mioId) return { dove: 'registra' }
  return { dove: 'altrove', nome: d.name?.trim() || null }
}

/** Le schede da chiedere adesso: in attesa e non scadute, la più vecchia prima. */
export const daChiedere = (root: RootRequest[] | null | undefined, now: number): RootRequest[] =>
  (root ?? []).filter(r => r.stato === 'in_attesa' && r.scade > now).sort((a, b) => a.creata - b.creata)

/** I minuti che restano prima che la richiesta scada, arrotondati in su; 0 se è scaduta. */
export const minutiRestanti = (r: RootRequest, now: number): number => Math.max(0, Math.ceil((r.scade - now) / 60))

/** Un comando consueto si approva subito; uno fuori elenco (anche solo con il perché) dopo «Ho letto il comando intero». */
export const sbloccato = (r: RootRequest, letto: boolean): boolean => (r.consueto && !r.fuori_elenco) || letto

export type Esito = 'attesa' | 'in_corso' | 'ok' | 'ko' | 'scaduta' | 'rifiutata' | 'annullata' | 'firma_non_valida' | 'sconosciuta'

/** Lo stato della scheda come lo dice l'app: finita con uscita 0 è ok, con un'altra uscita è ko. */
export function esito(r: RootRequest): Esito {
  switch (r.stato) {
    case 'in_attesa': return 'attesa'
    case 'in_esecuzione': return 'in_corso'
    case 'finita': return r.exit === 0 ? 'ok' : 'ko'
    case 'scaduta': case 'rifiutata': case 'annullata': case 'firma_non_valida': return r.stato
    default: return 'sconosciuta'
  }
}

/** Le ultime `n` righe dell'uscita, senza le righe vuote in fondo. */
export function ultimeRighe(coda: string | null | undefined, n: number): string[] {
  const righe = (coda ?? '').split(/\r?\n/)
  while (righe.length && righe[righe.length - 1].trim() === '') righe.pop()
  return righe.slice(-n)
}

export type Rifiuto = 'scaduta' | 'gia_usata' | 'firma_non_valida' | 'non_registrato' | 'sconosciuta' | 'non_installato' | 'registrazione_chiusa' | 'altro'
const RIFIUTI: Rifiuto[] = ['scaduta', 'gia_usata', 'firma_non_valida', 'non_registrato', 'sconosciuta', 'non_installato', 'registrazione_chiusa']
/** Il motivo di un rifiuto dal `codice` del risultato (contratto 1.173); un codice nuovo è «altro» e si mostra il testo. */
export const motivoRifiuto = (codice: string | null | undefined): Rifiuto => (RIFIUTI as string[]).includes(codice ?? '') ? codice as Rifiuto : 'altro'

const ALFABETO = '23456789ABCDEFGHJKLMNPQRSTUVWXYZ'
/** Il codice della registrazione mentre si scrive: maiuscolo, solo il suo alfabeto, al massimo dieci, trattino dopo il quinto. */
export function formattaCodice(input: string): string {
  const s = [...input.toUpperCase()].filter(c => ALFABETO.includes(c)).slice(0, 10).join('')
  return s.length > 5 ? `${s.slice(0, 5)}-${s.slice(5)}` : s
}

/** L'origin che lo Yoga accetta per le firme WebAuthn (§5): fuori di lì la pagina non firma. */
export const ORIGIN_WEBAUTHN = 'https://supervisor.francescosorrentino.com'
export const RP_ID = 'supervisor.francescosorrentino.com'
/** La pagina non è sul dominio pubblico (la web servita dal relay in locale, la demo in sviluppo): niente WebAuthn. */
export const webauthnLocale = (origin: string): boolean => origin !== ORIGIN_WEBAUTHN

/** Il flag BE (backup eligible, 0x08) dell'authenticatorData: la passkey si sincronizza e lo Yoga la rifiuta; troppo corta conta come sì. */
export const flagBE = (authenticatorData: Uint8Array): boolean => authenticatorData.length < 33 || (authenticatorData[32] & 0x08) !== 0
