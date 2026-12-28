import type { Tally } from './lavoriAree'
import { dtf } from './dtf'
import { midnight } from './kpi'
import { locale } from './lang'
import { t } from './t'

/** «10 fatti · 1 in corso · 2 in coda»: solo ciò che c'è (app-lavori-per-aree-27-12); `still` = quanti di quelli in corso sono fermi. */
export const quanti = (x: Tally, still = 0): string[] => [
  x.done ? t.worksDone(x.done) : '', x.now > still ? t.worksGoingN(x.now - still) : '', still ? t.worksStillN(still, null) : '', x.mine ? t.worksYouN(x.mine) : '', x.queue ? t.worksQueue(x.queue) : '', x.failed ? t.worksFailedN(x.failed) : '',
].filter(Boolean)

export const ora = (s: number) => dtf(locale, { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).format(new Date(s * 1000))
export const giorno = (s: number) => dtf(locale, { day: '2-digit', month: '2-digit' }).format(new Date(s * 1000))
/** Da quando: «dalle 10:31» se è di oggi, «dal 09/12» se no. */
export const daQuando = (s: number, now: number) => (s >= midnight(now) ? t.worksSince(ora(s)) : t.worksFrom(giorno(s)))

/** Le parole accanto a una linea di fermate (app-lavori-aspetto-27-12): quello che non è riuscito, quello che aspetta te e, dove c'è posto, la coda. */
export type Parola = { k: 'bad' | 'wait' | ''; text: string }
export const parole = (x: Tally, queue: boolean): Parola[] => [
  { k: 'bad' as const, n: x.failed, text: t.worksFailedN(x.failed) }, { k: 'wait' as const, n: x.mine, text: t.worksYouN(x.mine) }, { k: '' as const, n: queue ? x.queue : 0, text: t.worksQueue(x.queue) },
].filter(p => p.n > 0).map(({ k, text }) => ({ k, text }))

let pen: CanvasRenderingContext2D | null | undefined
/** Quanto è larga una scritta da 14 px nel carattere dell'app; fuori dal browser una stima. */
export function largo(text: string): number {
  if (pen === undefined) pen = typeof document === 'undefined' ? null : document.createElement('canvas').getContext('2d')
  if (!pen) return text.length * 7
  pen.font = `400 14px ${getComputedStyle(document.body).fontFamily}`
  return pen.measureText(text).width
}
/** Le parole che ci stanno intere in `width`; se no solo «1 aspetta te». Mai tagliate. */
export const entrano = (l: Parola[], width: number): Parola[] => (largo(l.map(p => p.text).join(', ')) <= width ? l : l.filter(p => p.k === 'wait'))
