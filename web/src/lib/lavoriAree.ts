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
 * resto; un non riuscito resta sempre in vista. Il numero viene dai conteggi: con `more` i fatti più vecchi non sono nella risposta, e allora
 * la data del primo non si sa. `fold` = un tocco ne apre altri; falso quando quelli che mancano non sono arrivati.
 */
export function rows(p: WorksPage, area: string | null, all = false): { older: number; from: number | null; fold: boolean; works: Work[] } {
  const l = inArea(p, area), done = l.filter(w => w.state === 'done'), rest = l.filter(w => w.state !== 'done')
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

/** L'area aperta all'inizio: quella chiesta (un'area toccata nella lista), altrimenti quella del lavoro in corso, altrimenti nessuna. */
export function firstOpen(p: WorksPage, asked: string | null = null): string | null {
  const names = (p.areas ?? []).map(a => a.name)
  if (asked && names.includes(asked)) return asked
  const now = head(p).now, a = now ? now.area?.trim() || OTHER : null
  return a && names.includes(a) ? a : null
}

/** Nella scheda della lista, sotto i sei lavori: i tre più recenti; se non bastano, i primi che vengono dopo. */
export function recent(p: WorksPage, n = LAST): Work[] {
  const at = (w: Work) => (w.state === 'now' ? w.since : w.at) ?? 0
  const begun = p.works.filter(w => past(w) || w.state === 'now').sort((a, b) => at(b) - at(a))
  return [...begun, ...p.works.filter(w => !begun.includes(w))].slice(0, n)
}
