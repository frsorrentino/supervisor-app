import type { Commitment } from './contract'

/**
 * app-standby-per-te-26-11 (Franz 26/11 20:26 dal telefono: poter mettere in stand by i lavori fermi per scelta, perché escano da «Per te»;
 * contratto 1.163). Il tasto «Stand by» della carta di una voce mette da parte il suo compito: il relay lo toglie
 * dalle attese e dalle decisioni e lo segna in `commitments[].paused.waits` = standby. L'app elenca questi compiti in fondo a «Per te», in
 * «In stand by», chiuso di base, ognuno con «Riprendi» (op `standby` con `on` false), che lo rimette in «Per te». Il più recente in cima:
 * chi ha appena messo da parte qualcosa per sbaglio lo ritrova subito. `gone`: quelli appena ripresi da qui, fuori finché lo stato non lo
 * dice. Le stesse regole del telefono (StandBy.kt).
 */
export type InStandBy = { task: string; title: string; session: string | null; since: number }

/** Il valore di `paused.waits` di un compito messo da parte (contratto 1.163). */
export const STANDBY_WAITS = 'standby'

export function inStandBy(commitments: readonly Commitment[] | null | undefined, gone: ReadonlySet<string> = new Set()): InStandBy[] {
  return (commitments ?? []).filter(c => c.paused?.waits === STANDBY_WAITS && !gone.has(c.task))
    .map(c => ({ task: c.task, title: c.short?.trim() || c.title, session: c.session ?? null, since: c.paused?.at ?? 0 }))
    .sort((a, b) => b.since - a.since || (a.task < b.task ? -1 : a.task > b.task ? 1 : 0))
}

/** «Riprendi» c'è solo se il relay conosce l'op (contratto 1.163): con un relay di prima l'elenco non ha tasti che non fanno niente. */
export const canResume = (ops: readonly string[] | null | undefined): boolean => !!ops?.includes('standby')
