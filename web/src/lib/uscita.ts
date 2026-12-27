import type { Exit, WaitItem } from './contract'
import { holdIndex } from './tieniPremuto'

// Dopo «Pubblica» il tasto resta al suo posto e dice a che punto è l'uscita (app-pubblica-avanzamento-27-12, Franz 27/12 19:20, «Tutte e
// due»; contratto 1.185, `state.exits`). Porta di Uscita.kt, con gli stessi casi (core/src/test/resources/uscita-cases.json).
// Il pieno dice le tappe finite (nessuna, una su due, tutte), mai una percentuale stimata.

/** Le parole, dalla lingua dell'app; `%s` è il nome o l'elenco dei nomi. */
export type ExitWords = {
  site: string; phone: string; theSite: string; thePhone: string; theRelease: string; and: string
  soon: string; going: string; goingTo: string; out: string; outF: string; outMany: string; left: string; leftMany: string
  stop: string; stopF: string; stopMany: string; redTests: string; allOut: string; allOutBare: string; stays: string; stayMany: string; fixes: string
}
export type ExitTone = 'run' | 'ko' | 'ok'
/** `done` tappe finite su `all`; `note` la riga piccola sotto un'uscita ferma: che cosa resta fuori e chi corregge. */
export type ExitShow = { tone: ExitTone; done: number; all: number; text: string; note: string | null }

/** Quanto la scheda aspetta la voce del PC dopo l'ok; poi dice com'è finita la carta, come prima della 1.185. */
export const EXIT_GRACE_S = 120
/** Il PC e chi guarda possono avere orologi un po' diversi. */
const SKEW_S = 120

export const waitingExit = (sentAt: number | null, now: number): boolean => sentAt != null && now - sentAt < EXIT_GRACE_S

/** La voce dell'uscita nata con l'ok dato a `since`; quella di un ok di prima dello stesso compito non conta. */
export const exitOf = (list: Exit[] | null | undefined, task: string | null | undefined, since: number): Exit | null =>
  (task ? list?.find(e => e.task === task && e.ok_at >= since - SKEW_S) : null) ?? null

/** Il tasto `i` è «Pubblica» e il PC seguirà la sua uscita: la carta ha un compito e dice dove esce. */
export function followsExit(w: WaitItem, i: number): boolean {
  const where = w.card?.where?.trim()
  return !!w.task && !!where && where !== '-' && holdIndex(w) === i
}

export const exitTitle = (e: Exit): string => e.short?.trim() || e.task

const isSite = (n: string) => n === 'sito' || n === 'website'
const isPhone = (n: string) => n === 'telefono' || n === 'phone'
const isRelease = (n: string) => n.startsWith('release ')
const cap = (s: string) => s.charAt(0).toUpperCase() + s.slice(1)
const put = (tpl: string, x: string) => tpl.replace('%s', () => x)
/** Il primo passo fallito si chiama come nel workflow; le prove hanno un nome nella lingua dell'app. */
const TESTS = 'Unit tests'

export function exitShow(e: Exit, w: ExitWords): ExitShow {
  const bare = (n: string) => (isSite(n) ? w.site : isPhone(n) ? w.phone : n)
  const the = (n: string) => (isSite(n) ? w.theSite : isPhone(n) ? w.thePhone : isRelease(n) ? put(w.theRelease, n) : n)
  const list = (xs: string[]) => (xs.length < 2 ? xs.join('') : xs.slice(0, -1).join(', ') + w.and + xs[xs.length - 1])
  const say = (ns: string[], one: string, f: string, many: string) => put(ns.length > 1 ? many : isRelease(ns[0]) ? f : one, list(ns.map(bare)))
  // Sempre sito, telefono, il resto: il PC le dà come sono partite.
  const rank = (n: string) => (isSite(n) ? 0 : isPhone(n) ? 1 : 2)
  const names = (s: string) => e.items.filter(i => i.state === s).map(i => i.name).sort((a, b) => rank(a) - rank(b))
  const ok = names('ok'), ko = names('ko'), run = names('run')
  const why = ko.length === 1 ? e.items.find(i => i.state === 'ko')?.why?.trim() || null : null
  const stopped = ko.length ? say(ko, w.stop, w.stopF, w.stopMany) + (why ? `: ${why === TESTS ? w.redTests : why}` : '') : null
  const show = (tone: ExitTone, text: string, note: string | null = null): ExitShow => ({ tone, done: ok.length, all: e.items.length, text, note })
  if (e.state === 'ok') return show('ok', ok.length ? put(w.allOut, list(ok.map(bare))) : w.allOutBare)
  if (e.state === 'ko') return show('ko', stopped ? cap(stopped) : w.going, [ok.length ? put(ok.length > 1 ? w.stayMany : w.stays, cap(list(ok.map(the)))) : null, w.fixes].filter(Boolean).join(' '))
  if (e.state === 'wait' || !e.items.length) return show('run', w.soon)
  const left = run.length ? put(run.length > 1 ? w.leftMany : w.left, list(run.map(the))) : null
  const past = [ok.length ? say(ok, w.out, w.outF, w.outMany) : null, stopped].filter((x): x is string => !!x)
  if (!past.length) return show('run', put(w.goingTo, list(run.map(bare))))
  return show('run', cap([...past, left].filter(Boolean).join(', ')))
}
