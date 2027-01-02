import type { Session, State } from './contract'
import { choices } from './approvals'
import type { Done } from './queue'
import { approves, shareable } from './questionRules'

// app-richiesta-in-vista-22-12 (Franz 22/12 17:34: «c'era una richiesta di impronta sul telefono ma non era in evidenza perché era nel
// transcript in corso»). Una richiesta aperta nella chat si vedeva solo come numero sulla scheda «Per te», chiusa. Adesso resta sopra
// il campo finché è aperta. Porta di InVista.kt.

export type PinnedItem = { kind: 'question' | 'needs_you' | 'ok' | 'choice'; text: string; since: number; expiresAt: number | null; wid: string | null; done: Done | null }

const needs = (s: Session) => (s.state !== 'gone' && s.needs_you?.reason?.trim() ? s.needs_you : null)

const asks = (s: Session) => (s.state !== 'gone' && s.question ? s.question : null)

/** Il conto alla rovescia di una domanda che Claude Code blocca da solo (1.181): minuti e secondi, mai sotto zero. */
export function countdown(at: number, now: number): string {
  const left = Math.max(0, Math.floor(at - now))
  return `${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}`
}

/** Quello che la sessione `name` aspetta dalla persona: la domanda aperta, poi needs-you, poi le schede ok e scelta dei suoi compiti, dalla più vecchia. */
export function pinned(st: State, name: string): PinnedItem[] {
  const s = st.sessions.find(x => x.name === name)
  if (!s || s.state === 'gone') return []
  const n = needs(s), q = asks(s)
  const jobs = new Map((st.commitments ?? []).filter(c => c.session === name).map(c => [c.task, c]))
  const cards = (st.approvals ?? []).filter(a => jobs.has(a.task)).sort((a, b) => a.requested_at - b.requested_at)
  return [
    ...(q ? [{ kind: 'question' as const, text: approves(q) ?? q.text, since: q.asked_at, expiresAt: q.expires_at ?? null, wid: null, done: null }] : []),
    ...(n ? [{ kind: 'needs_you' as const, text: n.reason, since: n.at ?? 0, expiresAt: n.expires_at ?? null, wid: null, done: { kind: 'needs_you' as const, ref: name } }] : []),
    ...cards.map(a => ({ kind: choices(a).length ? 'choice' as const : 'ok' as const, text: jobs.get(a.task)?.short?.trim() || a.title, since: a.requested_at, expiresAt: null, wid: a.wid ?? null, done: null })),
  ]
}

export type Ask = { session: string; text: string; at: number }

/** Quello per cui la sessione avvisa: needs-you, e una domanda col conto alla rovescia (1.181). `always`: anche con la persona al PC. */
const alerting = (s: Session): (Ask & { always: boolean })[] => {
  const n = needs(s), q = asks(s)
  return [
    ...(n ? [{ session: s.name, text: n.reason, at: n.at, always: !!n.urgent }] : []),
    ...(q?.urgent ? [{ session: s.name, text: shareable(q), at: q.asked_at, always: true }] : []),
  ]
}
const same = (a: Ask, b: Ask) => a.session === b.session && a.at === b.at && a.text === b.text

/** Le richieste comparse o cambiate fra due stati: avvisano una volta. Al primo stato niente; con la persona al PC su quella sessione (1.62) niente, salvo una urgente (1.180). */
export function arrived(prev: State | null, cur: State): Ask[] {
  if (!prev) return []
  const before = prev.sessions.flatMap(alerting)
  return cur.sessions.flatMap(s => alerting(s).filter(a => (a.always || !s.at_pc) && !before.some(b => same(a, b))).map(({ always: _, ...a }) => a))
}

/** Le sessioni che avvisavano nello stato di prima e adesso non aspettano più niente: il loro avviso se ne va. */
export const settled = (prev: State, cur: State): string[] =>
  prev.sessions.filter(s => alerting(s).length && !cur.sessions.some(x => x.name === s.name && alerting(x).length)).map(s => s.name)

/** Dove guarda la persona: una pagina sopra, la chat aperta sul telefono, le colonne del largo con quelle ridotte a striscia. */
export type View = { page: boolean; wide: boolean; open: string | null; cols: string[]; strips: Set<string> }

/** L'ultima richiesta ancora aperta la cui chat non è a schermo: è quella che l'avviso in alto mostra. Una striscia non è a schermo. */
export function outOfSight(asks: Ask[], st: State, v: View): Ask | null {
  const seen = (n: string) => !v.page && (v.open === n || (v.wide && v.cols.includes(n) && !v.strips.has(n)))
  const now = st.sessions.flatMap(alerting)
  const stillOpen = (a: Ask) => now.some(b => same(a, b))
  return asks.filter(a => stillOpen(a) && !seen(a.session)).at(-1) ?? null
}
