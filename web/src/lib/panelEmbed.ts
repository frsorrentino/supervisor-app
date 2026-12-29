// `/?s=NOME&panel=1` (compito app-web-dentro-mensola-27-12, Franz 27/12 08:51): la sola chat di una sessione dentro il pannello del desktop,
// che ha già di suo l'elenco, il nome e lo stato. Niente intestazione, freccia indietro né riga di icone, e i comandi dicono «dal PC».
// Concordato con tema-plasma (27/12): il pannello tiene una pagina sola e cambia sessione con `location.hash = NOME`; l'indirizzo torna
// subito `?s=NOME&panel=1`, così si legge sempre quale si vede. Le bozze restano anche se la pagina viene scaricata.
import { askedSession } from './sessionLinks'
import type { Quote } from './quotes'

/** La sessione da mostrare nel pannello, dal `#NOME` o da `?s=NOME`; null fuori dal pannello, o senza una sessione scelta. */
export function panelSession(search: string, hash = ''): string | null {
  const q = new URLSearchParams(search)
  return q.get('panel') === '1' ? askedSession('', hash) ?? (q.get('s')?.trim() || null) : null
}

/** L'indirizzo del pannello su un'altra sessione; il resto dell'indirizzo (`lang`, …) resta. */
export function panelUrl(name: string, search: string): string {
  const q = new URLSearchParams(search)
  q.set('s', name); q.set('panel', '1')
  return `/?${q}`
}

/** app-chat-larga-pannello-29-12: la chat riempie la larghezza se lo chiede il pannello, che dal 29/12 si può tirare dai lati. */
export const panelWide = (search: string, hash = ''): boolean => new URLSearchParams(search).get('wide') === '1' && panelSession(search, hash) != null

/** Da dove partono i comandi di questa pagina (contratto 1.183): «pc» dal pannello, «web» dal browser. */
export const pageDevice = (): 'pc' | 'web' => (typeof location !== 'undefined' && panelSession(location.search ?? '', location.hash ?? '') ? 'pc' : 'web')

/** Le chat che restano montate, la più recente prima: tornando su una sessione ci sono la bozza, gli allegati e il punto dove si leggeva. */
export const keepViews = (views: string[], name: string, max = 3) => [name, ...views.filter(n => n !== name)].slice(0, max)

type Store = Pick<Storage, 'getItem' | 'setItem' | 'removeItem'>
const DRAFTS = 'cm.panel_drafts'
function all(store: Store | null): Record<string, { text?: string; quotes?: Quote[] }> {
  try { const v = JSON.parse(store?.getItem(DRAFTS) ?? '{}'); return v && typeof v === 'object' ? v : {} } catch { return {} }
}
export function panelDraft(store: Store | null, name: string): { text: string; quotes: Quote[] } {
  const d = all(store)[name]
  return { text: typeof d?.text === 'string' ? d.text : '', quotes: Array.isArray(d?.quotes) ? d.quotes : [] }
}
export function savePanelDraft(store: Store | null, name: string, text: string, quotes: Quote[]) {
  const d = all(store)
  if (text || quotes.length) d[name] = { text, quotes }; else if (name in d) delete d[name]; else return
  try { if (Object.keys(d).length) store?.setItem(DRAFTS, JSON.stringify(d)); else store?.removeItem(DRAFTS) } catch { /* resta finché la pagina è aperta */ }
}

/** Se il campo può prendere la tastiera: mai a chi scrive altrove, né con qualcosa di aperto sopra la chat. */
export const takesKeyboard = (active: Pick<Element, 'matches'> | null, busy: boolean) => !busy && !active?.matches('input, textarea, select, [contenteditable]')
