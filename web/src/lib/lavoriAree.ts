import type { Work, WorkFile, WorksPage } from './contract'
import { kindOf, pos, type Kind } from './guardare'

// Porta di LavoriAree.kt (app-lavori-per-aree-27-12, scelta di Franz del 27/12 17:08, «Unire tutto»): i lavori di una sessione divisi per
// aree, nella tendina «Lavori» e in breve nella scheda della lista. Gli stati vengono dal registro dei compiti; qui si decide solo che
// cosa si mostra e in che ordine. Le parole e gli orari li mette l'app.

/** I lavori senza area, ultimo gruppo. */
export const OTHER = 'Altro'
/** Quanti fatti restano in vista in un'area aperta; i più vecchi si chiudono in una riga, se sono più di uno. */
export const LAST = 3
/** Sotto questo numero l'elenco senza aree si mostra intero. */
const FLAT_MAX = 6

/** `areas` le aree; `flat` sotto i sei lavori, elenco semplice; `files` nessun lavoro ma file consegnati: la pagina di prima; `none` niente. */
export type Mode = 'areas' | 'flat' | 'files' | 'none'
export const mode = (p: WorksPage): Mode => (p.works.length ? (p.areas?.length ? 'areas' : 'flat') : (p.files_total ?? 0) > 0 ? 'files' : 'none')

const inArea = (p: WorksPage, area: string | null): Work[] => (area == null ? p.works : p.works.filter(w => (w.area?.trim() || OTHER) === area))
const past = (w: Work) => w.state === 'done' || w.state === 'failed'
/** Aspetta la persona: l'unica attesa in ambra. */
export const mine = (w: Work) => w.state === 'waiting' && w.waits?.on === 'person'

/** Ora: l'ultimo iniziato; Poi: i primi `n` della fila comune. */
export function head(p: WorksPage, n = LAST): { now: Work | null; next: Work[] } {
  const now = p.works.filter(w => w.state === 'now').reduce<Work | null>((a, w) => (!a || (w.since ?? 0) > (a.since ?? 0) ? w : a), null)
  const next = p.works.filter(w => w.state === 'queued').sort((a, b) => (a.place ?? Infinity) - (b.place ?? Infinity)).slice(0, n)
  return { now, next }
}

/**
 * I conteggi della riga e della barra: fatti, in corso, aspettano te, in coda (la fila e chi aspetta altro), non riusciti. I fatti e il
 * totale vengono da `counts`, che resta intero anche quando i lavori più vecchi restano fuori dalla risposta (`more`).
 */
export type Tally = { done: number; now: number; mine: number; queue: number; failed: number; total: number }
export function tally(p: WorksPage, area: string | null): Tally {
  const c = area == null ? p.counts : p.areas?.find(a => a.name === area)
  const me = inArea(p, area).filter(mine).length
  const { done = 0, now = 0, queued = 0, waiting = 0, failed = 0 } = c ?? {}
  return { done, now, mine: me, queue: queued + Math.max(0, waiting - me), failed, total: done + now + queued + waiting + failed }
}

/**
 * Le righe di un'area aperta, o dell'elenco senza aree: i vecchi chiusi in «Altri N fatti, dal …» (`older`, `from`), poi gli ultimi fatti e il
 * resto nell'ordine delle fermate (non riusciti, aspettano te, in corso, in coda); un non riuscito resta sempre in vista. Il numero viene dai conteggi: con `more` i fatti più vecchi non sono nella risposta, e allora
 * la data del primo non si sa. `fold` = un tocco ne apre altri; falso quando quelli che mancano non sono arrivati.
 */
export function rows(p: WorksPage, area: string | null, all = false): { older: number; from: number | null; fold: boolean; works: Work[] } {
  const l = inArea(p, area), done = l.filter(w => w.state === 'done'), rest = l.filter(w => w.state !== 'done').sort((a, b) => placeOf(a) - placeOf(b))
  const missing = Math.max(0, (area == null ? p.counts.done : p.areas?.find(a => a.name === area)?.done ?? 0) - done.length)
  const can = done.length - LAST
  const closed = all || (area == null && p.works.length < FLAT_MAX) || can < 1 || can + missing < 2 ? 0 : can
  return { older: closed + missing, from: closed && !missing ? done[0].at ?? null : null, fold: closed > 0, works: [...done.slice(closed), ...rest] }
}

/** La colonna a sinistra: l'ora se è di oggi, il giorno, il posto nella fila, «dal» di chi aspetta una data. `day` = l'inizio di oggi. */
export type When = { kind: 'time' | 'day' | 'place' | 'from' | 'none'; value: number }
export function when(w: Work, day: number): When {
  const none: When = { kind: 'none', value: 0 }
  if (w.state === 'queued') return w.place ? { kind: 'place', value: w.place } : none
  if (w.state === 'waiting') return w.waits?.until ? { kind: 'from', value: w.waits.until } : none
  const at = w.state === 'now' ? w.since : w.at
  return at ? { kind: at >= day ? 'time' : 'day', value: at } : none
}

export const unseenWork = (w: Work): boolean => (w.files ?? []).some(f => f.seen === false)
export const unseenArea = (p: WorksPage, area: string): boolean => inArea(p, area).some(unseenWork)

/** L'icona a destra: un filmato se c'è, altrimenti un'immagine o un mockup, altrimenti un documento. */
export function fileIcon(w: Work): Kind | null {
  const k = (w.files ?? []).map(f => kindOf(f.kind))
  return (['video', 'mockup', 'image', 'document', 'other'] as const).find(x => k.includes(x)) ?? null
}

/** Quanti file di ogni specie restano in vista in un lavoro aperto; gli altri dietro «Altri N file». */
const FILES = 4
/**
 * I file di un lavoro aperto (app-lavori-immagini-27-12), l'ultimo consegnato per primo: `pics` immagini, mockup e filmati, che si vedono in
 * miniatura; `docs` il resto, un tasto col tipo; `more` quanti restano chiusi.
 */
export function filesOf(w: Work, all = false): { pics: WorkFile[]; docs: WorkFile[]; more: number } {
  const l = [...(w.files ?? [])].reverse(), seen = (f: WorkFile) => ['video', 'mockup', 'image'].includes(kindOf(f.kind))
  const pics = l.filter(seen), docs = l.filter(f => !seen(f)), cut = (x: WorkFile[]) => (all ? x : x.slice(0, FILES))
  return { pics: cut(pics), docs: cut(docs), more: l.length - cut(pics).length - cut(docs).length }
}
/** La durata nell'angolo di un filmato: «15 s», «1:05». */
export const clip = (f: WorkFile): string | null => (kindOf(f.kind) === 'video' && f.duration_s && f.duration_s > 0 ? pos(Math.max(1, Math.round(f.duration_s))) : null)

/** L'area aperta all'inizio: solo quella toccata nella lista; le altre volte sono tutte chiuse, per vederle insieme (app-lavori-aspetto-27-12). */
export const firstOpen = (p: WorksPage, asked: string | null = null): string | null => (asked && (p.areas ?? []).some(a => a.name === asked) ? asked : null)

/** Nella scheda della lista, sotto i sei lavori: i tre più recenti; se non bastano, i primi che vengono dopo. */
export function recent(p: WorksPage, n = LAST): Work[] {
  const at = (w: Work) => (w.state === 'now' ? w.since : w.at) ?? 0
  const begun = p.works.filter(w => past(w) || w.state === 'now').sort((a, b) => at(b) - at(a))
  return [...begun, ...p.works.filter(w => !begun.includes(w))].slice(0, n)
}

// app-lavori-aspetto-27-12 (Franz 27/12 21:13, «Griglia»): ogni area è una casella con la sua immagine e una linea di fermate, una per lavoro.

/** Se quello che si aspetta dice già il suo giorno (`d`, «01/01»): allora la data non si ripete davanti. */
export function dated(text: string | null | undefined, d: string): boolean {
  const [day, month] = d.split('/').map(Number)
  return new RegExp(`(?<!\\d)0?${day}/0?${month}(?!\\d)`).test(text ?? '')
}

/**
 * La fermata di un lavoro: f fatto, x non riuscito, m aspetta te, c in corso, v in verifica (il suo controllo sta girando), h fermo (a metà, e
 * nessuno ci lavora: `still`, lo dice la sessione), p in coda o in attesa d'altro.
 */
export type Stop = 'f' | 'x' | 'm' | 'c' | 'v' | 'h' | 'p'
/** L'ordine dopo i fatti; in corso, in verifica e fermo stanno nello stesso posto. */
const LINE = ['x', 'm', 'cvh', 'p']
const placeOf = (w: Work) => { const k = stopOf(w); return LINE.findIndex(x => x.includes(k)) }
export const stopOf = (w: Work, still = false): Stop => (w.state === 'done' ? 'f' : w.state === 'failed' ? 'x' : w.state === 'now' ? (w.checking ? 'v' : still ? 'h' : 'c') : mine(w) ? 'm' : 'p')
/** Quanti dei suoi lavori in corso sono fermi. */
export const stillN = (p: WorksPage, area: string | null, still: boolean): number => (still ? inArea(p, area).filter(w => stopOf(w, true) === 'h').length : 0)
/** La linea di un'area coi segni veri dei suoi lavori in corso (app-lavori-insieme-28-12): `stops` li conta soltanto. */
export function segni(p: WorksPage, area: string | null, line: string, still: boolean): string {
  const now = inArea(p, area).filter(w => w.state === 'now')
  let i = 0
  return line.replace(/c/g, () => { const w = now[i++]; return w ? stopOf(w, still) : still ? 'h' : 'c' })
}

/** Quante fermate entrano in `width`, una ogni `step`: la prima e l'ultima hanno il loro raggio, l'anello di quella in corso è il più largo. */
export const slots = (width: number, step: number): number => Math.max(0, Math.floor((width - 11) / step)) + 1

const times = (k: string, n: number) => k.repeat(Math.max(0, n))
/** I posti presi: una fermata uno, il tratto due. */
export const room = (line: string): number => [...line].reduce((n, k) => n + (k === '-' ? 2 : 1), 0)
/**
 * La linea di fermate dai soli conteggi, nell'ordine fatti, non riusciti, aspettano te, in corso, in coda; `-` è un tratto senza fermate. Più
 * di cinque in coda: tre, tratto, ultima. Se i fatti non ci stanno: la prima, tratto, le ultime che entrano; se non basta si accorcia la coda.
 */
export function stops(x: Tally, n: number): string {
  const live = (each: number, tail: number) =>
    times('x', Math.min(x.failed, each)) + times('m', Math.min(x.mine, each)) + times('c', Math.min(x.now, each)) + (x.queue > 5 ? `${times('p', tail)}-p` : times('p', x.queue))
  for (const [each, tail, least] of [[9, 3, 6], [9, 1, 4], [2, 1, 4], [1, 1, 4]]) {
    const l = live(each, tail), left = n - room(l)
    if (x.done <= left) return times('f', x.done) + l
    if (left >= least) return `f-${times('f', left - 3)}${l}`
  }
  // Pochissimo posto (la riga della lista su uno schermo stretto): una fermata per stato, col tratto dei fatti se ci sta.
  const one = [x.failed && 'x', x.mine && 'm', x.now && 'c', x.queue && 'p'].filter(Boolean).join('')
  return x.done ? (x.done > 1 && room(one) + 3 <= n ? 'f-' : 'f') + one : one
}

/** Dove sta ogni segno della linea, in passi dalla prima fermata; il tratto a metà della sua lunghezza. */
export function steps(line: string): number[] {
  let at = 0
  return [...line].map(k => { const x = k === '-' ? at + 0.5 : at; at += k === '-' ? 2 : 1; return x })
}

/**
 * Per ogni fermata dell'elenco aperto, da quale segno della linea chiusa parte: le stesse a partire dall'ultima, nella coda anche le prime; quelle
 * che nella linea non c'erano escono dal tratto del loro gruppo, o dalla sua prima fermata.
 */
export function marks(line: string, list: readonly string[]): number[] {
  const l = [...line], of = (k: string) => l.flatMap((x, i) => (x === k ? [i] : []))
  return list.map((k, i) => {
    const c = of(k); if (!c.length) return Math.max(0, l.length - 1)
    const nth = list.slice(0, i).filter(x => x === k).length, all = list.filter(x => x === k).length, end = all - 1 - nth
    const gap = l.indexOf('-', c[0]), split = gap > 0 && gap > c[0] && gap < c[c.length - 1] ? gap : -1
    const before = split < 0 ? 0 : c.filter(x => x < split).length
    if (k === 'p' && nth < before) return c[nth]
    if (end < c.length - before) return c[c.length - 1 - end]
    return split < 0 ? c[0] : split
  })
}

/** L'ordine delle caselle con quella aperta sotto la fila in cui era: la casella dopo sale a riempire il posto. */
export function order(n: number, open: number | null, cols: number): number[] {
  const l = Array.from({ length: n }, (_, i) => i)
  if (open == null || open < 0 || open >= n) return l
  l.splice(open, 1)
  l.splice(Math.min(l.length, (Math.floor(open / cols) + 1) * cols), 0, open)
  return l
}

const seenKind = (f: WorkFile) => ['video', 'mockup', 'image'].includes(kindOf(f.kind))
/** Le immagini, le bozze e i filmati di un lavoro, dall'ultimo. */
export const picsOf = (w: Work): WorkFile[] => [...(w.files ?? [])].reverse().filter(seenKind)

/**
 * Le immagini da provare come copertina, al massimo tre: la più recente fra i lavori fatti; se non ce n'è, quelle degli altri, e per ultima quella
 * del lavoro in corso, che sta già in alto.
 */
export function covers(p: WorksPage, area: string | null): { work: string; file: WorkFile }[] {
  const l = inArea(p, area).slice().reverse(), of = (ok: (w: Work) => boolean) => l.filter(ok).flatMap(w => picsOf(w).map(file => ({ work: w.id, file })))
  const done = of(w => w.state === 'done'), rest = done.length ? done : of(w => w.state !== 'done' && w.state !== 'now')
  return (rest.length ? rest : of(w => w.state === 'now')).slice(0, 3)
}

/** Le aree come si vedono: `grid` le vive con un'immagine, `rows` le vive senza, `over` le finite. Se sono tutte finite, tutte come le vive. */
export function looks(p: WorksPage): { grid: string[]; rows: string[]; over: string[] } {
  const names = (p.areas ?? []).map(a => a.name), over = names.filter(a => { const x = tally(p, a); return x.done >= x.total })
  const live = over.length < names.length ? names.filter(a => !over.includes(a)) : names
  const pics = (a: string) => covers(p, a).length > 0
  return { grid: live.filter(pics), rows: live.filter(a => !pics(a)), over: live === names ? [] : over }
}
