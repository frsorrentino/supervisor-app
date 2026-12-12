// Il menu della sessione, uno solo per home, chat e plancia larga (Franz 03/11 15:58, app-menu-sessione-03-11: «allineiamo questi
// menu?»). Qui l'ordine e quali voci ci sono; testi e icone li mette chi disegna. Le voci vuote non compaiono. Gemello di SessionMenu.kt.
import type { Session, State } from './contract'
import { canClear, handoffPrompt } from './masterService'
import { MASTER } from './summary'
import { canFav, parentOffer, sessionPath } from './favorites'

export type MenuKind = 'changes' | 'prove' | 'decidi' | 'guarda' | 'seguiti' | 'follow' | 'fav' | 'fav_parent' | 'ask_master' | 'open_in_claude' | 'restart_clean' | 'exit'
/** Una voce; `n` è il numero accanto al titolo per le voci di Tocca a te. */
export type MenuItem = { kind: MenuKind; n?: number }
/** Le voci di Tocca a te che riguardano la sessione, nell'ordine della categoria (Prova, Decidi, Guarda, Segui). */
export type Mine = { prove?: number; decidi?: number; guarda?: number; seguiti?: number }

/** I risultati non visti della sessione, da `state.results` (al massimo 10 voci nello stato: un minimo, non il totale). */
export const unseenResults = (st: State, name: string): number => st.results?.items?.filter(r => r.session === name && r.seen_at == null).length ?? 0

/** `changes`: modifiche da mostrare che la riga delle pillole non tiene; `canExit`: il PC accetta /exit dall'app. */
export function sessionMenu(s: Session, st: State, mine: Mine = {}, opt: { changes?: boolean; canExit?: boolean } = {}): MenuItem[] {
  const live = s.state !== 'gone'
  const out: MenuItem[] = []
  if (opt.changes) out.push({ kind: 'changes' })
  for (const k of ['prove', 'decidi', 'guarda', 'seguiti'] as const) if ((mine[k] ?? 0) > 0) out.push({ kind: k, n: mine[k] })
  out.push({ kind: 'follow' })
  // app-preferiti-12-12: «Aggiungi ai preferiti» o «Togli dai preferiti», poi la cartella madre come gruppo, dove ha senso.
  const path = canFav(st) ? sessionPath(st, s) : null
  if (path) {
    out.push({ kind: 'fav' })
    if (parentOffer(st, path)) out.push({ kind: 'fav_parent' })
  }
  if (s.name !== MASTER && st.sessions.some(x => x.name === MASTER && x.state !== 'gone')) out.push({ kind: 'ask_master' })
  if (s.link?.trim()) out.push({ kind: 'open_in_claude' })
  // Riparti pulito: l'handoff col comando della sessione, poi /clear a turno finito (il «Handoff, poi /clear» del foglio del contesto).
  if (live && canClear(st) && handoffPrompt(st, s, c => c) != null) out.push({ kind: 'restart_clean' })
  if (live && opt.canExit) out.push({ kind: 'exit' })
  return out
}

/** Le icone delle voci nuove, nel tratto delle altre del menu (24×24, solo contorno). */
export const MENU_ICON: Partial<Record<MenuKind, string>> = {
  prove: 'M9 3h6M10 3v6l-5 9a2 2 0 0 0 1.7 3h10.6a2 2 0 0 0 1.7-3l-5-9V3M7 15h10',
  decidi: 'M10 2h4M12 14l3-3M12 22a8 8 0 1 0 0-16 8 8 0 0 0 0 16',
  guarda: 'M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7-10-7-10-7M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6',
  seguiti: 'M21 12a9 9 0 1 1-3-6.7L21 8M21 3v5h-5M12 7v5l3 2',
  restart_clean: 'M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5',
  fav: 'M12 2.5l2.9 6 6.6.9-4.8 4.6 1.2 6.5L12 17.4l-5.9 3.1 1.2-6.5L2.5 9.4l6.6-.9z',
  fav_parent: 'M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.7-.9l-.8-1.2A2 2 0 0 0 7.9 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2ZM12 9.5l1.2 2.4 2.6.4-1.9 1.8.5 2.6-2.4-1.3-2.4 1.3.5-2.6-1.9-1.8 2.6-.4z',
}

/**
 * I numeri di Tocca a te della sessione: dal relay (contratto 1.111, contati su tutto); con un relay precedente solo i risultati
 * non visti dello stato. Con un relay 1.111 una sessione senza `tocca` non ha niente.
 */
export function mineOf(st: State, name: string): Mine {
  const s = st.sessions.find(x => x.name === name)
  if (s?.tocca) return { prove: s.tocca.prove, decidi: s.tocca.decidi, guarda: s.tocca.guarda, seguiti: s.tocca.segui }
  if (st.sessions.some(x => x.tocca)) return {}
  return { guarda: unseenResults(st, name) }
}
