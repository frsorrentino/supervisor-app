import type { Tally } from './lavoriAree'
import { dtf } from './dtf'
import { midnight } from './kpi'
import { locale } from './lang'
import { t } from './t'

/** «10 fatti · 1 in corso · 2 in coda»: solo ciò che c'è (app-lavori-per-aree-27-12). */
export const quanti = (x: Tally): string[] => [
  x.done ? t.worksDone(x.done) : '', x.now ? t.worksGoingN(x.now) : '', x.mine ? t.worksYouN(x.mine) : '', x.queue ? t.worksQueue(x.queue) : '', x.failed ? t.worksFailedN(x.failed) : '',
].filter(Boolean)

export const ora = (s: number) => dtf(locale, { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).format(new Date(s * 1000))
export const giorno = (s: number) => dtf(locale, { day: '2-digit', month: '2-digit' }).format(new Date(s * 1000))
/** Da quando: «dalle 10:31» se è di oggi, «dal 09/12» se no. */
export const daQuando = (s: number, now: number) => (s >= midnight(now) ? t.worksSince(ora(s)) : t.worksFrom(giorno(s)))
