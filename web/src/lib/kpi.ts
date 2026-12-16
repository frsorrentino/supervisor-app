import { atWork } from './contract'
import type { KpiChecksDay, KpiData, KpiResult, KpiSuggestions, KpiTask, KpiTasks, KpiTurn, KpiWaits, Session, State, TimelineEvent, TimelinePage } from './contract'
import { shareable } from './questionRules'
import { stop } from './strongAlert'
import { dtf } from './dtf'

// I KPI coi dati che il relay ha già (proposte 6, 11, 15 e 18 del 25/10, compito app-kpi-medie-25-10), porta di Kpi.kt:
// tutto dalla cronologia di oggi (contratto 1.29) e dallo stato. La cronologia non registra le attese: «ti aspetta» vale
// solo per il tratto in corso, letto dallo stato (master, 29/10 08:07).

export const HOURS = 6
/** Due eventi a meno di 20 minuti l'uno dall'altro sono lo stesso tratto di lavoro. */
export const GAP_S = 20 * 60
/** Un evento isolato vale almeno 10 minuti di lavoro. */
export const MIN_WORK_S = 10 * 60
/** Contratto 1.29: al massimo 40 eventi per sessione; con tanti la cifra è un minimo. */
export const EVENTS_CAP = 40

export type Band = 'work' | 'wait' | 'still'
export type Span = { from: number; to: number; band: Band }

const ACTIVITY = new Set(['prompt', 'test', 'commit', 'outcome', 'compact', 'task'])
const activity = (events: TimelineEvent[]) => events.filter(e => ACTIVITY.has(e.kind))

/** Da quando una sessione aspetta Franz adesso: una domanda aperta o una ferma; null se non aspetta. */
export const waitingSince = (s: Session): number | null => s.question?.asked_at ?? stop(s)?.at ?? null

/** La mezzanotte di oggi nel fuso del browser (o in quello dato, per i test). */
export function midnight(now: number, timeZone?: string): number {
  const parts = dtf('en-US', { timeZone, hourCycle: 'h23', hour: 'numeric', minute: 'numeric', second: 'numeric' }).formatToParts(new Date(now * 1000))
  const n = (t: string) => Number(parts.find(p => p.type === t)?.value ?? 0)
  return now - (n('hour') * 3600 + n('minute') * 60 + n('second'))
}

/** Da dove chiedere la cronologia: la mezzanotte di oggi o sei ore fa, la più vecchia. */
export const since = (now: number, timeZone?: string) => Math.min(midnight(now, timeZone), now - HOURS * 3600)

/** 6 · le ultime sei ore, un conto per ora (la più vecchia prima): prompt, test, commit ed esiti. */
export function hourly(events: TimelineEvent[], now: number, hours = HOURS): number[] {
  const out = new Array<number>(hours).fill(0)
  for (const e of activity(events)) {
    const back = Math.floor((now - e.at) / 3600)
    if (e.at <= now && back < hours) out[hours - 1 - back]++
  }
  return out
}

function merge(spans: Span[]): Span[] {
  const acc: Span[] = []
  for (const s of spans) {
    const last = acc.at(-1)
    if (last && last.band === s.band && last.to === s.from) acc[acc.length - 1] = { ...last, to: s.to }
    else acc.push(s)
  }
  return acc
}

/** 11 · la giornata a fasce, da `from` a `now`: lavoro dove gli eventi sono vicini, ferma negli intervalli; con `waiting` l'ultimo tratto è «ti aspetta». */
export function day(events: TimelineEvent[], from: number, now: number, waiting: number | null): Span[] {
  const work: [number, number][] = []
  for (const at of activity(events).map(e => e.at).filter(at => at >= from && at <= now).sort((a, b) => a - b)) {
    const last = work.at(-1)
    if (last && at - last[1] <= GAP_S) last[1] = Math.max(last[1], at)
    else work.push([at, at])
  }
  const spans: Span[] = []
  let t = from
  for (const [a, b] of work) {
    const end = Math.min(now, Math.max(b, a + MIN_WORK_S))
    if (a > t) spans.push({ from: t, to: a, band: 'still' })
    if (end > Math.max(a, t)) spans.push({ from: Math.max(a, t), to: end, band: 'work' })
    t = Math.max(t, end)
  }
  if (t < now) spans.push({ from: t, to: now, band: 'still' })
  if (waiting == null) return merge(spans)
  const w = Math.max(waiting, from)
  if (w >= now) return merge(spans)
  const cut = spans.flatMap(s => (s.to <= w ? [s] : s.from < w ? [{ ...s, to: w }] : []))
  return merge([...cut, { from: w, to: now, band: 'wait' }])
}

export const workSeconds = (spans: Span[]) => spans.filter(s => s.band === 'work').reduce((n, s) => n + s.to - s.from, 0)

/** 15 · sei caselle, una per ora: lavoro se ci sono eventi, ferma altrimenti; l'ora in corso è ambra per chi aspetta adesso. */
export const cells = (events: TimelineEvent[], now: number, waitingNow: boolean): Band[] =>
  hourly(events, now).map((n, i) => (i === HOURS - 1 && waitingNow ? 'wait' : n > 0 ? 'work' : 'still'))

/** 18 · la giornata in cifre. `atLeast` = qualche sessione è al tetto di eventi del relay: le cifre sono un minimo. */
export type DayFigures = {
  prompts: number; commits: number; atLeast: boolean; tokens: number; topSession: string | null; topShare: number
  waitingNow: number; oldestWaitS: number | null; perHour: [number, number][]; firstHour: number
}

export function dayFigures(page: TimelinePage | null, st: State | null, now: number, timeZone?: string): DayFigures {
  const from = midnight(now, timeZone)
  const today = (page?.sessions ?? []).flatMap(s => s.events).filter(e => e.at >= from && e.at <= now)
  const prompts = today.filter(e => e.kind === 'prompt')
  const commits = today.filter(e => e.kind === 'commit')
  const usage = st?.usage_today ?? []
  const total = usage.reduce((n, u) => n + u.tokens, 0)
  const top = usage.reduce<(typeof usage)[number] | null>((a, u) => (!a || u.tokens > a.tokens ? u : a), null)
  const waits = (st?.sessions ?? []).map(waitingSince).filter((x): x is number => x != null)
  const hourOf = (at: number) => Math.floor((at - from) / 3600)
  const nowHour = hourOf(now)
  const first = Math.min(nowHour, ...[...prompts, ...commits].map(e => hourOf(e.at)))
  const perHour: [number, number][] = []
  for (let h = first; h <= nowHour; h++) perHour.push([prompts.filter(e => hourOf(e.at) === h).length, commits.filter(e => hourOf(e.at) === h).length])
  return {
    prompts: prompts.length, commits: commits.length,
    atLeast: !!page?.more || (page?.sessions ?? []).some(s => s.events.length >= EVENTS_CAP),
    tokens: total, topSession: top?.session ?? null, topShare: top ? top.tokens / Math.max(1, total) : 0,
    waitingNow: waits.length, oldestWaitS: waits.length ? now - Math.min(...waits) : null, perHour, firstHour: first,
  }
}

// ---- Proposte piccole (4, 5, 7; compito app-kpi-piccole-25-10), porta di Kpi.kt ----

/** 5 · la soglia di handoff sul contesto (fable-director: handoff dal 60%, rosso dall'80%). */
export const HANDOFF = 60

export type Slice = { session: string; pct: number }
export type Split = { account: string; h5: number; slices: Slice[]; others: number }

/** 4 · la quota 5h di un account divisa per sessione, in proporzione alla parte di token di oggi; le prime tre, il resto insieme. */
export function split(st: State, account: string, top = 3): Split | null {
  const q = st.quota[account]
  if (q?.h5 == null) return null
  const mine = (st.usage_today ?? []).filter(u => u.account === account || (!!q.kind && u.account === q.kind)).sort((a, b) => b.share - a.share)
  if (!mine.length) return null
  const slices = mine.slice(0, top).map(u => ({ session: u.session, pct: Math.round(q.h5! * u.share) }))
  return { account, h5: q.h5, slices, others: mine.length > top ? Math.max(0, q.h5 - slices.reduce((n, x) => n + x.pct, 0)) : 0 }
}

/** 5 · la parte di token di oggi della sessione sul suo account, in percento; null senza dati. */
export const todayShare = (st: State, session: string): number | null => {
  const u = st.usage_today?.find(x => x.session === session)
  return u ? Math.round(u.share * 100) : null
}

/** Il tipo di un esito (contratto 1.98), nell'ordine dei gruppi. Null e valori sconosciuti sono `none`: gli esiti vecchi non ce l'hanno. */
export const OUTCOME_TYPES = ['problem', 'waiting', 'shipped', 'done', 'answer', 'none', 'running'] as const
export type OutcomeType = typeof OUTCOME_TYPES[number]
export const outcomeType = (raw: string | null | undefined): OutcomeType => (raw !== 'none' && (OUTCOME_TYPES as readonly string[]).includes(raw ?? '') ? raw as OutcomeType : 'none')

/** 7 · tre cifre in testa alla home: chi ti aspetta (e da quanto la prima), chi lavora, gli esiti di oggi e i rossi. */
/** `open` (app-tabellone-frazioni-13-11, Franz 13/11 14:10: «sessioni aperte oltre alla master»): le sessioni aperte adesso senza la master, come «N aperte» in testata; è il denominatore delle frazioni, e ferme e al lavoro si contano fra le stesse, così x/N non supera mai N. */
export type Head = { waiting: number; oldestWaitS: number | null; busy: number; outcomes: number | null; red: number | null; open?: number }

export function head(st: State, page: TimelinePage | null, now: number, timeZone?: string): Head {
  const live = st.sessions.filter(s => s.state !== 'gone' && s.name !== 'master')
  const waits = live.map(waitingSince).filter((x): x is number => x != null)
  const from = midnight(now, timeZone)
  const today = page ? page.sessions.flatMap(s => s.events).filter(e => e.at >= from && e.at <= now) : null
  const counted = page?.since === from ? page.outcomes_settled_n : undefined
  return {
    open: live.length, waiting: waits.length, oldestWaitS: waits.length ? now - Math.min(...waits) : null, busy: live.filter(s => atWork(s) && waitingSince(s) == null).length,
    outcomes: counted ?? (today ? today.filter(e => e.kind === 'outcome' && outcomeType(e.type) !== 'running').length : null), red: today ? today.filter(e => e.kind === 'task' && e.ok === false).length : null,
  }
}

/**
 * Franz 16/12 pomeriggio: chi aspetta Franz sta in cima a Sessioni col segno NEEDS YOU, ferma, con una domanda MCP o con una reply aperta
 * (`serve`, dalla home). «Ferme» le conta tutte, con l'attesa più lunga; «al lavoro» perde quelle che contava. La master non conta.
 */
export function serveHead(h: Head, serve: readonly { since: number; session: Session }[], now: number): Head {
  const mine = serve.filter(x => x.session.name !== 'master' && x.session.state !== 'gone')
  const moved = mine.filter(x => atWork(x.session) && waitingSince(x.session) == null).length
  return { ...h, waiting: mine.length, oldestWaitS: mine.length ? now - Math.min(...mine.map(x => x.since)) : null, busy: Math.max(0, h.busy - moved) }
}

// ---- Le caselle del tabellone come filtri (app-tabellone-filtri-14-11, Franz 14/11 14:22), porta di Kpi.kt ----

/**
 * «Ferme» e «al lavoro» filtrano sul posto la lista delle sessioni della Home, con lo stesso criterio dei conteggi di `head`: la master
 * e le sparite fuori, una al lavoro che aspetta Franz è ferma. Un tocco accende, il secondo spegne, le due si escludono; una casella
 * a 0 non si tocca, e un filtro rimasto senza sessioni cade da solo. I casi: core/src/test/resources/board-filter-cases.json.
 */
export type BoardFilter = 'aspetta' | 'lavoro'
export const boardCount = (h: Head, f: BoardFilter): number => (f === 'aspetta' ? h.waiting : h.busy)
export const boardMatch = (s: Session, f: BoardFilter): boolean => s.state !== 'gone' && s.name !== 'master' && (f === 'aspetta' ? waitingSince(s) != null : atWork(s) && waitingSince(s) == null)
export const boardTap = (cur: BoardFilter | null, f: BoardFilter, h: Head): BoardFilter | null => (boardCount(h, f) === 0 ? cur : cur === f ? null : f)
export const boardShown = (cur: BoardFilter | null, h: Head): BoardFilter | null => (cur && boardCount(h, cur) > 0 ? cur : null)
// app-tabellone-filtro-25-11 (Franz 25/11 17:04): scegliere una casella apre Sessioni, dove si vede il filtro; togliendolo, se l'aveva
// aperta lui, si richiude. Aperta a mano resta aperta. Le stesse regole di Kpi.boardFold.
export type SessionsFold = { open: boolean; byFilter: boolean }
export const boardFold = (filter: BoardFilter | null, cur: SessionsFold): SessionsFold =>
  filter && !cur.open ? { open: true, byFilter: true } : !filter && cur.byFilter ? { open: false, byFilter: false } : cur

// ---- I box della home aperti (compito app-box-cliccabili-29-10, mockup approvato da Franz il 29/10 alle 18:57), porta di Kpi.kt ----

export type WaitKind = 'question' | 'needs_you' | 'blocking'
/** Una sessione che aspetta Franz: perché, da quando; `closesItself` = il relay verifica da sé la condizione (needs-you --until). */
export type Waiting = { session: string; kind: WaitKind; text: string; since: number; closesItself: boolean }

/** «Ti aspettano»: le stesse sessioni contate da `head`, la più vecchia prima. */
export const waitingRows = (st: State): Waiting[] => st.sessions.filter(s => s.state !== 'gone').flatMap((s): Waiting[] => {
  const q = s.question, n = s.needs_you?.reason?.trim() ? s.needs_you : null, b = s.turn_blocking?.text?.trim() ? s.turn_blocking : null
  if (q) return [{ session: s.name, kind: 'question', text: shareable(q), since: q.asked_at, closesItself: false }]
  if (n) return [{ session: s.name, kind: 'needs_you', text: n.reason, since: n.at ?? 0, closesItself: !!n.until }]
  if (b) return [{ session: s.name, kind: 'blocking', text: b.text, since: b.at ?? 0, closesItself: false }]
  return []
}).sort((a, b) => a.since - b.since)

/** Una sessione al lavoro: l'obiettivo (/goal), lo strumento di adesso, da quanto dura il turno. */
export type Working = { session: string; goal: string | null; tool: string | null; toolNote: string | null; turnS: number | null; model: string | null; context: number | null }

/**
 * «Al lavoro adesso»: le sessioni con un turno in corso, il turno più lungo prima. Chi lavora e intanto aspetta te sta solo
 * in «Ti aspettano», come in `head` (app-home-riordino-29-10: una sessione non conta in due box).
 */
export const workingRows = (st: State, now: number): Working[] => st.sessions.filter(s => atWork(s) && waitingSince(s) == null).map(s => ({
  session: s.name, goal: s.goal?.text?.trim() || null, tool: s.tool ?? null, toolNote: s.tool_note?.trim() || null,
  turnS: s.turn_started != null ? Math.max(0, now - s.turn_started) : null, model: s.model ? s.model.label ?? s.model.id : null, context: s.context ?? null,
})).sort((a, b) => (b.turnS ?? -1) - (a.turnS ?? -1))

/** Una sessione ferma che non aspetta Franz, col suo ultimo esito. */
export type Still = { session: string; outcome: string | null; at: number | null }

/** Sotto «Al lavoro adesso»: le ferme senza niente per Franz, l'esito più nuovo prima. */
export const stillRows = (st: State): Still[] => st.sessions.filter(s => s.state !== 'gone' && !atWork(s) && waitingSince(s) == null)
  .map(s => ({ session: s.name, outcome: (s.outcome?.preview?.short ?? s.outcome?.short)?.trim() || null, at: s.outcome?.at ?? null }))
  .sort((a, b) => (b.at ?? -1) - (a.at ?? -1))

/** Una riga di «Esiti di oggi»: un esito (`ref` null) o un compito rosso (`ref` = id del compito). */
export type Done = { session: string; text: string; at: number; ref: string | null; type?: OutcomeType }
/**
 * «Esiti di oggi»: i rossi in cima, poi gli esiti, il più nuovo prima, «in corso» compresi. `settled` è il numero da mostrare: non
 * conta «in corso», conta i senza tipo. `atLeast` = senza i conti del relay il numero può essere un minimo; `cut` = il numero è
 * giusto ma la cronologia è stata tagliata, quindi le righe sono meno.
 */
export type Outcomes = { red: Done[]; done: Done[]; settledRows: Done[]; settled: number; atLeast: boolean; cut: boolean }

/** Un gruppo di «Esiti di oggi»: per tipo (`type`) o per sessione (`session`); «In corso» parte chiuso in entrambe le viste. */
export type OutcomeGroup = { key: string; type: OutcomeType | null; session: string | null; rows: Done[]; startsClosed: boolean }

/** I gruppi per tipo, nell'ordine di `OUTCOME_TYPES`; i vuoti non ci sono. */
export const groupsByType = (done: Done[]): OutcomeGroup[] => OUTCOME_TYPES.flatMap(type => {
  const rows = done.filter(d => (d.type ?? 'none') === type)
  return rows.length ? [{ key: `t:${type}`, type, session: null, rows, startsClosed: type === 'running' }] : []
})

/** I gruppi per sessione, dalla più recente; gli esiti «in corso» di tutte stanno in un solo gruppo in fondo. */
export function groupsBySession(done: Done[]): OutcomeGroup[] {
  const by = new Map<string, Done[]>()
  for (const d of done) if (d.type !== 'running') by.set(d.session, [...(by.get(d.session) ?? []), d])
  const groups: OutcomeGroup[] = [...by].map(([session, rows]) => ({ key: `s:${session}`, type: null, session, rows, startsClosed: false }))
  const running = done.filter(d => d.type === 'running')
  return running.length ? [...groups, { key: 't:running', type: 'running', session: null, rows: running, startsClosed: true }] : groups
}

/** Gli stessi eventi contati da `head`; null senza cronologia. */
export function outcomes(page: TimelinePage | null, now: number, timeZone?: string): Outcomes | null {
  if (!page) return null
  const from = midnight(now, timeZone)
  const today = page.sessions.flatMap(s => s.events.filter(e => e.at >= from && e.at <= now).map(e => ({ s: s.session, e }))).sort((a, b) => b.e.at - a.e.at)
  const done: Done[] = today.filter(x => x.e.kind === 'outcome').map(({ s, e }) => ({ session: s, text: e.text, at: e.at, ref: null, type: outcomeType(e.type) }))
  const settledRows = done.filter(d => d.type !== 'running')
  const counted = page.since === from && page.outcomes_settled_n != null
  return {
    red: today.filter(x => x.e.kind === 'task' && x.e.ok === false).map(({ s, e }) => ({ session: s, text: e.text, at: e.at, ref: e.ref ?? null })),
    done, settledRows,
    settled: counted ? page.outcomes_settled_n! : settledRows.length,
    // I conti del relay valgono solo se la finestra è oggi: prima delle sei la app chiede sei ore e comprendono ieri.
    atLeast: !counted && (!!page.more || page.sessions.some(s => s.events.length >= EVENTS_CAP)),
    cut: counted && (page.outcomes_n ?? 0) > done.length,
  }
}

// ---- Proposte coi dati nuovi del relay (8, 9, 10, 12, 13, 17; contratto 1.96, compito app-kpi-dati-relay-25-10) ----

/** 8 · la barra d'età di un compito: piena da un giorno in su. */
export const ageFraction = (ageS: number) => Math.min(1, Math.max(0, ageS / 86400))

/** 8 · i compiti fermi prima, poi i più vecchi. */
export const tasksOrder = (t: KpiTasks): KpiTask[] => t.tasks.slice().sort((a, b) => Number(b.stalled) - Number(a.stalled) || b.age_s - a.age_s)

/** 9 · i verdi e i rossi della settimana. */
export const checksTotals = (days: KpiChecksDay[]): [number, number] => [days.reduce((n, d) => n + d.green, 0), days.reduce((n, d) => n + d.red, 0)]

/** 10 · i turni di oggi di una sessione; vuoto se il relay non ne ha. */
export const turnsOf = (data: KpiData | null, session: string): KpiTurn[] => data?.kpi_turns_today?.find(x => x.session === session)?.turns ?? []

export type TurnsSummary = { n: number; minutes: number; failed: number; tokensFirst: number; tokensLast: number; tokensMax: number }

/** 10 · quanti turni, i minuti in tutto, i falliti e il costo del primo, dell'ultimo e del più caro. */
export function turnsSummary(turns: KpiTurn[]): TurnsSummary {
  const secs = turns.reduce((n, x) => n + Math.max(0, x.end - x.start), 0)
  return {
    n: turns.length, minutes: Math.floor((secs + 30) / 60), failed: turns.filter(x => x.outcome === 'fail').length,
    tokensFirst: turns[0]?.tokens ?? 0, tokensLast: turns.at(-1)?.tokens ?? 0, tokensMax: Math.max(0, ...turns.map(x => x.tokens)),
  }
}

export const suggestionsTotal = (s: KpiSuggestions) => s.accepted + s.discussed + s.later + s.never + s.expired

/** 13 · i suggerimenti dei sette giorni: quelli della push quando ci sono (contratto 1.164, app-suggerimenti-push-27-11), che cambiano
 *  appena Franz accetta o sceglie; altrimenti quelli dell'op `kpi`, riletta al più ogni 5 minuti. */
export const suggestions7d = (st: Pick<State, 'suggestions_7d'> | null | undefined, kpi: Pick<KpiData, 'kpi_suggestions_7d'> | null | undefined): KpiSuggestions | null =>
  st?.suggestions_7d ?? kpi?.kpi_suggestions_7d ?? null

/** 13 · la parte accettata in percento; null senza suggerimenti nei sette giorni. */
export function acceptRate(s: KpiSuggestions): number | null {
  const total = suggestionsTotal(s)
  return total ? Math.round((s.accepted * 100) / total) : null
}

/** 17 · le attese chiuse nella settimana e la mediana più alta, per la scala delle colonne. */
export const waitsClosed = (w: KpiWaits) => w.week.reduce((n, d) => n + d.n, 0)
export const waitsTop = (w: KpiWaits) => Math.max(0, ...w.week.map(d => d.median_min ?? 0))
/** Contratto 1.156: i risultati di oggi della sessione, dal più nuovo; [] con un relay di prima. */
export const resultsOf = (data: KpiData | null, session: string): KpiResult[] => data?.kpi_turns_today?.find(x => x.session === session)?.results ?? []
