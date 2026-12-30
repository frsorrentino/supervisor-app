// app-pannello-chat-ferma-30-12 (Franz 30/12 12:00): nel pannello del desktop la chat davanti, il nome nell'indirizzo e chi riceve il campo sono sempre
// la stessa sessione. Un errore mentre si monta una chat ferma il disegno di Svelte ma non gli effetti: le letture seguivano la sessione scelta e il campo
// scriveva ancora a quella di prima. Tre difese, dalla più vicina: ogni chat ha il suo `svelte:boundary` (ChatRotta); dopo un cambio la pagina guarda
// quale chat è davvero davanti e se non è quella scelta si ricarica; un messaggio da una chat che non è quella scelta non parte.
import { panelDraft, savePanelDraft } from './panelEmbed'

type Store = Pick<Storage, 'getItem' | 'setItem' | 'removeItem'>
const AGAIN = 'cm.panel_reloads', ERRORS = 'cm.page_errors'
function list<T>(store: Store | null, key: string): T[] {
  try { const v = JSON.parse(store?.getItem(key) ?? '[]'); return Array.isArray(v) ? v : [] } catch { return [] }
}
function put(store: Store | null, key: string, v: unknown) { try { store?.setItem(key, JSON.stringify(v)) } catch { /* resta com'era */ } }

/** Se la pagina può ricaricarsi da sola: al massimo due volte al minuto, così un errore che torna non la fa girare a vuoto. */
export function mayReload(store: Store | null, atMs: number): boolean {
  const near = list<number>(store, AGAIN).filter(x => atMs - x < 60_000)
  if (near.length >= 2) return false
  put(store, AGAIN, [...near, atMs])
  return true
}

/** Se una chat che non si è disegnata riprova da sola: una volta, poi lo dice. */
export function retryAlone(last: Map<string, number>, name: string, atMs: number): boolean {
  const was = last.get(name)
  last.set(name, atMs)
  return was == null || atMs - was > 30_000
}

/** Il testo di un messaggio fermato va nella bozza della sessione scelta: si ritrova lì e non si perde. */
export function keepDraft(store: Store | null, name: string, text: string) {
  const d = panelDraft(store, name)
  savePanelDraft(store, name, d.text.trim() ? `${d.text}\n${text}` : text, d.quotes)
}

export type PageError = { at: number; what: string; stack: string; front: string | null; asked: string | null }
/** Gli ultimi venti errori della pagina, con la chat davanti e quella scelta: il pannello del desktop non ha una console da guardare. */
export function noteError(store: Store | null, e: unknown, x: Omit<PageError, 'what' | 'stack'>) {
  put(store, ERRORS, [...list<PageError>(store, ERRORS), { ...x, what: String(e).slice(0, 300), stack: String((e as Error | null)?.stack ?? '').slice(0, 1500) }].slice(-20))
}
export const pageErrors = (store: Store | null) => list<PageError>(store, ERRORS)
