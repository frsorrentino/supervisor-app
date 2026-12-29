// app-pannello-schede-29-12: nel pannello del desktop (`?panel=1`) la testata con Chat, Lavori, Modifiche e i Dettagli la disegna il pannello.
// Concordato con tema-plasma: chiede con `supervisorPannello(NOME, 'lavori')`, e a ogni cambio la pagina scrive in console la riga di `tabLine`,
// chiunque sia stato: la testata, Esc, la maniglia o il passaggio a un'altra sessione. Solo il nome e la tendina, mai testo di chat.
import type { SessionTab } from './sessionTabs'

/** Le tendine che si chiedono da fuori, coi nomi della testata. */
const FROM: ReadonlyMap<unknown, SessionTab> = new Map([['chat', 'chat'], ['lavori', 'risultati'], ['modifiche', 'modifiche'], ['dettagli', 'dettagli']])

export interface PanelTabs {
  /** Chieste e non ancora prese dalla chat: anche di una sessione che si vedrà dopo. */
  asked: Record<string, SessionTab>
  /** Quella aperta in ogni chat montata. */
  open: Record<string, SessionTab>
}
export const NO_TABS: PanelTabs = { asked: {}, open: {} }

/** La richiesta da fuori; null se la tendina non è fra quelle, o manca la sessione. */
export function askTab(p: PanelTabs, name: unknown, what: unknown): PanelTabs | null {
  const tab = FROM.get(what)
  return tab && typeof name === 'string' && name ? { ...p, asked: { ...p.asked, [name]: tab } } : null
}

/** La chat di `name` ha preso la richiesta, o la tendina è cambiata da dentro. */
export function tabTaken(p: PanelTabs, name: string, tab: SessionTab): PanelTabs {
  const { [name]: _, ...asked } = p.asked
  return { asked, open: { ...p.open, [name]: tab } }
}

/** Si passa a un'altra sessione: quella che si lascia torna alla chat. */
export const leaveTab = (p: PanelTabs, name: string): PanelTabs => (tabShown(p, name) === 'chat' ? p : { ...p, asked: { ...p.asked, [name]: 'chat' } })

export const tabShown = (p: PanelTabs, name: string): SessionTab => p.asked[name] ?? p.open[name] ?? 'chat'

export const tabName = (tab: SessionTab): string => (tab === 'risultati' ? 'lavori' : tab)
export const tabLine = (name: string, tab: SessionTab): string => `supervisor:pannello ${JSON.stringify({ s: name, tab: tabName(tab) })}`

/** Esc chiude la tendina; con una finestra aperta sopra chiude prima quella, e alla chat libera il tasto resta al pannello. */
export const escCloses = (e: KeyboardEvent, tab: SessionTab, dialog: boolean): boolean =>
  e.key === 'Escape' && tab !== 'chat' && !dialog && !e.defaultPrevented && !e.isComposing && !e.ctrlKey && !e.metaKey && !e.altKey && !e.shiftKey
