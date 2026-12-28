import type { Session, Work, WorkFile, WorksAll } from './contract'
import { atWork } from './contract'
import { mine, stopOf } from './lavoriAree'

// app-lavori-insieme-28-12 (scelta di Franz del 28/12 13:09, «Foto accanto»): i lavori di tutte le sessioni insieme, nella pagina «Lavori» della
// home. Gemello di Insieme.kt, con gli stessi casi (lavori-insieme-cases.json). Qui si decide chi si vede, in che ordine e con che segni; le
// parole, gli orari e le misure li mette la pagina.

/** Quello che della sessione dice lo stato: aperta, al lavoro, ferma da quanti minuti, che cosa sta facendo. */
export type Sessione = { open: boolean; busy: boolean; idle: number | null; note: string | null }
/** `name` come la chiama lo stato, `session` il registro. */
export type Riga = { name: string; session: string; busy: boolean; note: string | null; cover: WorkFile | null; today: Work[]; mine: Work[]; now: Work[]; still: Work[]; queue: Work[]; waits: Work[] }

/** Un lavoro «in corso» è fermo se la sessione è chiusa, o se non si muove da mezz'ora: nessuno ci sta lavorando. */
const STILL_MIN = 30
export const going = (s: Sessione | null): boolean => !!s?.open && (s.busy || (s.idle ?? 0) < STILL_MIN)
export const sessione = (s: Session | null | undefined, now: number): Sessione | null =>
  s ? { open: s.state !== 'gone', busy: atWork(s), idle: atWork(s) ? null : Math.max(0, Math.floor((now - s.since) / 60)), note: s.tool_note?.trim() || null } : null

function riga(name: string, session: string, works: Work[], cover: WorkFile | null, s: Sessione | null, day: number): Riga {
  const on = going(s), now = works.filter(w => w.state === 'now').sort((a, b) => (b.since ?? 0) - (a.since ?? 0))
  return {
    name, session, busy: !!s?.open && s.busy, note: s?.note ?? null, cover,
    today: works.filter(w => (w.state === 'done' || w.state === 'failed') && (w.at ?? 0) >= day).sort((a, b) => (a.at ?? 0) - (b.at ?? 0)),
    // Il controllo di un lavoro lo fa girare il PC, anche a sessione chiusa: allora non è fermo.
    mine: works.filter(mine), now: now.filter(w => on || w.checking), still: now.filter(w => !on && !w.checking),
    queue: works.filter(w => w.state === 'queued').sort((a, b) => (a.place ?? 99) - (b.place ?? 99)), waits: works.filter(w => w.state === 'waiting' && !mine(w)),
  }
}
export const left = (r: Riga): number => r.mine.length + r.now.length + r.still.length + r.queue.length + r.waits.length
const rank = (r: Riga) => (r.busy && r.now.length ? 0 : r.mine.length ? 1 : r.now.length ? 2 : 3)

/**
 * `live` = aperta con qualcosa da fare, o con qualcosa che aspetta te; `rows` le stesse come si vedono, prima chi ha un'immagine; `busy` chi lavora
 * adesso; `rest` le altre, divise per il motivo: `still` a metà, `waits` aspettano qualcuno, `ready` da avviare, `parked` in stand by.
 */
export type Insieme = { live: Riga[]; rows: Riga[]; busy: Riga[]; rest: Riga[]; still: Riga[]; waits: Riga[]; ready: Riga[]; parked: Riga[]; done: { w: Work; name: string; session: string }[]; count: number; left: number }
export function insieme(p: WorksAll, of: (name: string) => Sessione | null, standby: Set<string>, day: number): Insieme {
  const all = p.sessions.map(x => { const name = x.name ?? x.session, s = of(name); return { open: !!s?.open, r: riga(name, x.session, x.works, x.cover ?? null, s, day) } })
  const alive = ({ open, r }: (typeof all)[number]) => r.mine.length > 0 || r.now.length > 0 || (open && left(r) > r.waits.length)
  const live = all.filter(alive).map(x => x.r).sort((a, b) => rank(a) - rank(b) || left(b) - left(a))
  const rest = all.filter(x => !alive(x) && left(x.r)).map(x => x.r)
  const why = (r: Riga) => (r.still.length ? 'still' : !r.queue.length ? 'waits' : r.queue.every(w => standby.has(w.id)) ? 'parked' : 'ready')
  const by = (k: string) => rest.filter(r => why(r) === k)
  const done = all.flatMap(({ r }) => r.today.map(w => ({ w, name: r.name, session: r.session }))).sort((a, b) => (a.w.at ?? 0) - (b.w.at ?? 0))
  return {
    live, rows: [...live.filter(r => r.cover), ...live.filter(r => !r.cover)], busy: live.filter(r => r.busy && r.now.length > 0), rest,
    still: by('still'), waits: by('waits'), ready: by('ready'), parked: by('parked'),
    done, count: done.filter(d => d.w.state === 'done').length, left: all.reduce((n, x) => n + left(x.r), 0),
  }
}

/** I segni ai due lati di «adesso»: prima i fatti di oggi, dopo chi aspetta te, in corso o in verifica, fermi, in coda. */
export const past = (r: Riga): string => r.today.map(w => stopOf(w)).join('')
export const next = (r: Riga): string => 'm'.repeat(r.mine.length) + r.now.map(w => stopOf(w)).join('') + 'h'.repeat(r.still.length) + 'p'.repeat(r.queue.length + r.waits.length)

/** Mezza larghezza di un segno: gli anelli sono più larghi dei punti, il tratto prende il posto di due. */
const half = (k: string) => (k === '-' ? 9 : 'chv'.includes(k) ? 7.5 : 4.25)
/** Dove sta ogni segno, dal bordo di partenza. Interi: un punto a mezzo pixel si vede ovale. */
export function posti(line: string, gap: number): number[] {
  let x = 0
  return [...line].map((k, i) => { x += (i ? gap : 0) + half(k); const at = Math.round(x); x += half(k); return at })
}
export const lungo = (line: string, gap: number): number => (line ? posti(line, gap)[line.length - 1] + half(line[line.length - 1]) : 0)

/** Quello che resta, accorciato se non ci sta: prima la coda, poi chi aspetta te; i primi, un tratto, l'ultimo. Quanti sono lo dicono le parole. */
export function entra(line: string, width: number, gap: number): string {
  if (lungo(line, gap) <= width + 1) return line
  let l = line
  for (const k of 'pm') {
    const from = l.indexOf(k), n = l.lastIndexOf(k) - from + 1
    if (from < 0) continue
    const cut = (keep: number) => `${l.slice(0, from)}${k.repeat(keep)}-${k}${l.slice(from + n)}`
    for (let keep = n - 3; keep >= 1; keep--) if (lungo(cut(keep), gap) <= width) return cut(keep)
    if (n > 3) l = cut(1)
  }
  return l
}
/** I fatti di oggi, accorciati allo stesso modo: il primo, un tratto, gli ultimi. */
export function entraPrima(line: string, width: number, gap: number): string {
  if (lungo(line, gap) <= width + 1) return line
  for (let keep = line.length - 2; keep >= 1; keep--) { const l = `${line[0]}-${line.slice(-keep)}`; if (lungo(l, gap) <= width) return l }
  return line.slice(-1)
}

/** Le parole sotto la linea: quanti aspettano te, quanti sono fermi (`since`: il più vecchio), quanti in coda. Solo ciò che c'è. */
export type Conto = { k: 'mine' | 'still' | 'queue'; n: number; since: number | null }
export const parole = (r: Riga): Conto[] => [
  { k: 'mine' as const, n: r.mine.length, since: null }, { k: 'still' as const, n: r.still.length, since: oldest(r.still) }, { k: 'queue' as const, n: r.queue.length + r.waits.length, since: null },
].filter(x => x.n > 0)
export const oldest = (l: Work[]): number | null => l.reduce<number | null>((a, w) => (w.since && (a == null || w.since < a) ? w.since : a), null)
