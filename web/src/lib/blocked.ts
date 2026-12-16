import type { Snippet } from 'svelte'
import { lang } from './lang'

// app-home-affectui-15-12 (affectUI blocked-on-you; Franz 15/12 18:23, opzione a): quello che aspetta Franz sta in una pila in cima alla
// home: le domande tornate al terminale, le sessioni ferme su di lui, gli ok ai compiti senza sessione. Prima chi scade (la scadenza più
// vicina), poi chi aspetta da più tempo, poi la chiave: l'ordine non salta fra un disegno e l'altro.
export type Blocked = { kind: 'elicitation' | 'session' | 'ok'; key: string; since: number; expires: number | null }

export function order<T extends Blocked>(items: T[]): T[] {
  return [...items].sort((a, b) =>
    (a.expires == null ? 1 : 0) - (b.expires == null ? 1 : 0)
    || (a.expires ?? 0) - (b.expires ?? 0)
    || a.since - b.since
    || (a.key < b.key ? -1 : a.key > b.key ? 1 : 0))
}

/** Da quanto aspetta, corto: «ora», «25 min», «2 h 05». */
export function waited(s: number): string {
  if (s < 60) return lang === 'en' ? 'now' : 'ora'
  const m = Math.floor(s / 60)
  if (m < 60) return `${m} min`
  const h = Math.floor(m / 60), r = m % 60
  return r ? `${h} h ${String(r).padStart(2, '0')}` : `${h} h`
}

// Franz 16/12 (via master, punto 2): una sessione è un solo elemento. «Serve te» è il primo gruppo del tabellone: la sessione ferma su
// Franz ci sta con la sua scheda e le sue domande MCP in una voce sola; una sessione al lavoro con una domanda ci si sposta dalla lista
// (`moved`, che la lista salta). Restano voci loro le domande di una sessione che non c'è e gli ok ai compiti senza sessione.
type Ask = { id: string; session?: string | null; asked_at: number; expires_at: number | null }
export type ServeItem<R, E extends Ask, W> =
  | (Blocked & { kind: 'session'; name: string; r: R; es: E[] })
  | (Blocked & { kind: 'elicitation'; e: E })
  | (Blocked & { kind: 'ok'; w: W })

export function servePile<R, E extends Ask, W>(x: {
  waiting: { name: string; since: number; expires: number | null; r: R }[]
  rest: { name: string; r: R }[]
  elicitations: E[]
  oks: { key: string; since: number; w: W }[]
}): { items: ServeItem<R, E, W>[]; moved: Set<string> } {
  const min = (a: number | null, b: number | null) => (a == null ? b : b == null ? a : Math.min(a, b))
  const by = new Map<string, Extract<ServeItem<R, E, W>, { kind: 'session' }>>()
  for (const w of x.waiting) if (!by.has(w.name)) by.set(w.name, { kind: 'session', key: `s:${w.name}`, name: w.name, since: w.since, expires: w.expires, r: w.r, es: [] })
  const restOf = new Map(x.rest.map(r => [r.name, r.r]))
  const moved = new Set<string>()
  const items: ServeItem<R, E, W>[] = []
  for (const e of x.elicitations) {
    const n = e.session ?? null
    let s = n ? by.get(n) : undefined
    if (!s && n && restOf.has(n)) {
      s = { kind: 'session', key: `s:${n}`, name: n, since: e.asked_at, expires: e.expires_at, r: restOf.get(n)!, es: [] }
      by.set(n, s)
      moved.add(n)
    }
    if (!s) { items.push({ kind: 'elicitation', key: `e:${e.id}`, since: e.asked_at, expires: e.expires_at, e }); continue }
    s.es.push(e)
    s.since = Math.min(s.since, e.asked_at)
    s.expires = min(s.expires, e.expires_at)
  }
  items.push(...by.values())
  for (const o of x.oks) items.push({ kind: 'ok', key: o.key, since: o.since, expires: null, w: o.w })
  return { items: order(items), moved }
}

/** Quello che la home dà a «Per te» (PerTeGruppi): le sessioni che aspettano Franz, la più urgente prima, e la loro scheda. */
export type ServeHook = { names: string[]; card: Snippet<[string]> }
