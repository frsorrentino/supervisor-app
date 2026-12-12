// Contratto 1.177 (app-ospite-12-12): la home dell'ospite, «Pratiche» a elenco (bozza `home-a-elenco.png`). Una riga per cartella,
// dai progetti e dalle sessioni del suo canale, dalla più recente. Gemello di GuestHome.kt.

import type { Guest, Session, State } from './contract'

export type PraticaKind = 'asking' | 'working' | 'idle' | 'closed'
/** `path` assoluto se il relay lo conosce, altrimenti il `project` relativo della sessione; `line` = domanda, lavoro o esito. */
export type Pratica = { name: string; path: string; session: string | null; kind: PraticaKind; line: string | null; at: number }

const live = (s: Session) => s.state !== 'gone'

function kindOf(s: Session | undefined): PraticaKind {
  if (!s || !live(s)) return 'closed'
  if (s.question) return 'asking'
  if (s.state === 'busy') return 'working'
  return 'idle'
}

function lineOf(s: Session | undefined): string | null {
  if (!s) return null
  if (live(s)) return s.question?.text ?? s.tool_note ?? s.outcome?.short ?? null
  return s.outcome?.short ?? null
}

export function pratiche(state: State): Pratica[] {
  const used = new Set<string>()
  const fromProjects = (state.projects ?? []).map(p => {
    const m = state.sessions.filter(s => p.path.endsWith('/' + s.project))
    const s = m.find(live) ?? m[0]
    if (s) used.add(s.id)
    return { name: p.name, path: p.path, session: s && live(s) ? s.name : null, kind: kindOf(s), line: lineOf(s), at: Math.max(p.last_used ?? 0, s?.since ?? 0) }
  })
  const alone = state.sessions.filter(s => !used.has(s.id) && live(s)).map(s => ({
    name: s.project.split('/').pop() ?? s.project, path: s.project, session: s.name, kind: kindOf(s), line: lineOf(s), at: s.since,
  }))
  return [...fromProjects, ...alone].sort((a, b) => b.at - a.at)
}

/** «Per te»: le sessioni aperte con una domanda, dalla più recente. */
export const perTe = (state: State): Session[] => state.sessions.filter(s => live(s) && s.question).sort((a, b) => b.since - a.since)

const fold = (s: string) => s.normalize('NFD').replace(/\p{M}+/gu, '').toLowerCase()

export function filterPratiche(list: Pratica[], q: string): Pratica[] {
  const k = fold(q.trim())
  return k ? list.filter(p => fold(p.name).includes(k)) : list
}

/** Perché l'ospite non può scrivere né aprire: accesso scaduto, o tetto raggiunto con «si ferma» (il relay lo dice con `at_cap`). */
export function guestBlock(g: Guest | null | undefined): 'expired' | 'at_cap' | null {
  if (!g) return null
  if (g.expired) return 'expired'
  if (g.usage.at_cap) return 'at_cap'
  return null
}
