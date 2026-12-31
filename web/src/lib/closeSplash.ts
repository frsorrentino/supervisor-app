import type { Session } from './contract'

// Il pannello di chiusura di una sessione (CloseSplash.kt; Franz, 08/10 18:06-18:29, variante A): la pagina non sparisce.
// Dopo /exit dice che si sta chiudendo, con i passi veri; poi che è chiusa e a che ora, e dopo 3 s si torna alla home.
export const CLOSED_SHOW_MS = 3_000
export const SLOW_S = 20
/** Contratto 1.120: «Chiudi comunque» si chiude a fine turno o entro 180 s; il pannello dice «più del solito» solo dopo.
 *  app-chiudi-subito-02-12 (contratto 1.170): il tetto vero è `closing.deadline` del relay; 180 resta per chi non la dà. */
export const FORCE_S = 180
/** I motivi per cui il relay arma una chiusura (`close` con when after o force): mai una attaccata o che non gira. */
export const ARMABLE = ['busy', 'question', 'background']
/** Contratto 1.169: un `close_failed` conta per la chiusura chiesta da qui se non è più vecchio della richiesta, con questi secondi di
 * tolleranza fra l'orologio del PC e quello del dispositivo. Quello di un tentativo di prima resta finché il relay non prende la nuova. */
export const SKEW_S = 5

// `refused`: il motivo per cui il relay non l'ha chiusa, già in chiaro, e `armable` se si può chiudere quando finisce o
// comunque (app-chiudi-esito-04-11, contratto 1.120); `force`: la chiusura è un «Chiudi comunque».
// `save`: «Salva e chiudi» (contratto 1.155), prima il passaggio di consegne se serve, entro 180 s.
// `deadline`: l'ultima `closing.deadline` vista per questa chiusura (epoch s), che resta quando `closing` sparisce (app-chiudi-subito-02-12).
export type Leaving = { name: string; sentAt: number; delivered: boolean; refused?: string | null; armable?: boolean; force?: boolean; save?: boolean; deadline?: number | null }
/** Quanti secondi ha una chiusura armata dalla richiesta: da `closing.deadline` (della sessione o tenuta in `l`), se no FORCE_S. Come CloseSplash.cap. */
export const cap = (s: Session | null | undefined, l: Leaving): number => {
  const d = s?.closing?.deadline ?? l.deadline
  return d != null ? Math.max(0, d - l.sentAt) : FORCE_S
}
/** La `closing.deadline` da tenere in `l`: quella della sessione se c'è ed è nuova, altrimenti null. */
export const deadlineToKeep = (s: Session | null | undefined, l: Leaving | null): number | null =>
  s?.closing?.deadline != null && l && s.name === l.name && s.closing.deadline !== l.deadline ? s.closing.deadline : null
/** Dove è arrivato un «Salva e chiudi»: `save` scrive il passaggio di consegne, `exit` lo chiude (closing.mode). */
export type SaveStep = 'save' | 'exit' | null
export type Phase =
  | { kind: 'closing'; name: string; sentAt: number; delivered: boolean; slow: boolean; force: boolean; save: boolean; step: SaveStep }
  | { kind: 'closed'; name: string; at: number; byMe: boolean; save: boolean; handoff: boolean; file: string | null; reason: string | null }
  // `late` (contratto 1.169): una chiusura armata presa dal PC, viva oltre la scadenza senza `closing` e senza un motivo del relay;
  // `why` è vuoto e il pannello dice che la chiusura non è riuscita.
  | { kind: 'refused'; name: string; why: string; armable: boolean; late?: boolean }

/**
 * La fase per la pagina di `name`; null = niente pannello. `lastSeen` è la sessione com'era l'ultima volta nello stato.
 * Chiusa per conto suo ma ancora nello stato resta una pagina con «Riapri» (03/10 19:57): il pannello arriva quando esce.
 * `watched`: chi guarda l'ha vista viva, o l'ha chiusa lui, in questa visita (`Watched`); se no «è chiusa» non si mostra (app-riapre-chiusa-31-12).
 */
export function closeSplash(name: string, sessions: Session[], leaving: Leaving | null, lastSeen: Session | null, now: number, watched = true): Phase | null {
  const s = sessions.find(x => x.name === name)
  const mine = leaving?.name === name
  // Per una gone `since` è l'ultimo avvistamento, cioè quando si è chiusa; per una viva no: allora vale adesso.
  const at = s?.since ?? (lastSeen?.state === 'gone' ? lastSeen.since : now)
  const save = mine && !!leaving!.save
  // Contratto 1.155: la gone dice se si è chiusa col passaggio di consegne (e dove) o se il salvataggio è scaduto.
  const done = (x: Session | null | undefined, byMe: boolean): Phase => {
    const c = x?.state === 'gone' ? x.closed : null
    return { kind: 'closed', name, at, byMe, save, handoff: !!c?.handoff, file: c?.file ?? null, reason: c?.reason ?? null }
  }
  if (!s) return watched ? done(lastSeen, mine) : null
  if (s.state === 'gone') return mine && watched ? done(s, true) : null
  // Il Chiudi dà sempre un esito (Franz, 04/11): rifiutata, il pannello dice perché finché non lo togli.
  if (mine && leaving!.refused) return { kind: 'refused', name, why: leaving!.refused, armable: !!leaving!.armable }
  // Dal vivo 08/10 19:29: dopo /exit Claude Code può chiedere cosa fare dei lavori in background; il pannello non copre la
  // domanda, e torna quando è risposta.
  if (mine && s.question) return null
  if (mine) {
    const f = failed(s, leaving!, now)
    if (f) return f
    const force = !!leaving!.force
    const m = s.closing?.mode
    const step: SaveStep = save ? (m === 'exit' ? 'exit' : m === 'save' ? 'save' : null) : null
    return { kind: 'closing', name, sentAt: leaving!.sentAt, delivered: leaving!.delivered, slow: now - leaving!.sentAt >= (force || save ? cap(s, leaving!) + SLOW_S : SLOW_S), force, save, step }
  }
  return null
}

/** Oltre questi secondi senza un battito della pagina il computer era sospeso: vale come non aver guardato. */
const ASLEEP_S = 10
/**
 * Le sessioni che chi guarda ha visto vive in questa visita (app-riapre-chiusa-31-12, Franz 31/12 18:20: riaperta dopo ore, la pagina mostrava ancora la schermata di chiusura).
 * Una visita comincia quando la pagina torna a schermo e finisce quando non si vede più: contano solo gli stati arrivati nel mezzo. Come CloseSplash.Watched in Kotlin.
 */
export class Watched {
  private names = new Set<string>()
  private from: number | null = null
  private beat = 0
  start(now: number) { this.from = this.beat = now; this.names.clear() }
  stop() { this.from = null; this.names.clear() }
  tick(now: number) { if (this.from != null && now - this.beat > ASLEEP_S) this.start(now); this.beat = now }
  /** Le sessioni vive in uno stato arrivato a `at`. */
  seen(alive: string[], at: number) { if (this.from != null && at >= this.from) for (const n of alive) this.names.add(n) }
  has(name: string, leaving: Leaving | null): boolean { return this.names.has(name) || (leaving?.name === name && this.from != null && leaving.sentAt >= this.from) }
}
/**
 * La sessione aperta è finita mentre non si guardava: si va dritti alla home. `informed`: è arrivato uno stato in questa visita. Una chiusa ancora nello stato ci va solo se
 * era viva quando è stata aperta (`openedAlive`): dal menu «Chiuse» la si apre apposta per leggerla.
 */
export const goesHome = (s: Session | null, informed: boolean, watched: boolean, openedAlive: boolean): boolean =>
  informed && !watched && (!s || (s.state === 'gone' && openedAlive))

/**
 * Contratto 1.169 (issue #5 di supervisor, app-chiusura-esito-02-12): la chiusura chiesta da qui non è riuscita, e il pannello lo dice
 * invece di restare su «Salvo». Col motivo del relay (`close_failed`, mai insieme a `closing`) se è di questa richiesta (`SKEW_S`).
 * Senza motivo, quando il PC ha preso una chiusura armata («Salva e chiudi» o «Chiudi comunque») e oltre la sua scadenza, `FORCE_S`
 * più `SLOW_S`, la sessione è viva e senza `closing`: un relay prima della 0.8.232, o un motivo già scaduto. Come CloseSplash.kt.
 */
function failed(s: Session, l: Leaving, now: number): Phase | null {
  if (s.closing) return null
  const f = s.close_failed
  if (f && f.at >= l.sentAt - SKEW_S && f.reason?.trim()) return { kind: 'refused', name: s.name, why: f.reason.trim(), armable: false }
  return l.delivered && (l.save || l.force) && now - l.sentAt >= cap(null, l) + SLOW_S ? { kind: 'refused', name: s.name, why: '', armable: false, late: true } : null
}

/**
 * La sessione fantasma per la pagina di `name` quando non è più nello stato: com'era l'ultima volta, chiusa e senza domanda.
 * Mai vista in questa apertura (colonna appuntata o pagina ricordata da un'altra volta): un segnaposto chiuso, mai null,
 * perché la pagina la legge subito (`s.state`) e un null faceva crollare l'app (23/10).
 */
export function ghostSession(name: string, lastSeen: Record<string, Session>): Session {
  const x = lastSeen[name]
  return x ? { ...x, state: 'gone', question: null } : { id: name, name, account: '', project: '', state: 'gone', since: 0, question: null }
}

/** Una riga «<nome> non chiusa: <motivo>» (relay 0.8.196) o «<nome> not closed: <motivo>» (prima), col motivo già in chiaro. */
export type Refusal = { name: string; why: string; armable: boolean }
const NOT_CLOSED = /(?:^|\s)(\S+) (?:non chiusa|not closed): (.+)$/

/**
 * Il motivo del relay come una delle chiavi di `close_preview.blocked_by`; null se non lo riconosce. In italiano dalla 0.8.196
 * (app-chiudi-scheda-20-11), in inglese prima; il sottofondo per primo, perché «c'è un lavoro in sottofondo» dice anche «lavoro».
 */
export function refusalKind(reason: string): string | null {
  if (/background|sottofondo/i.test(reason)) return 'background'
  if (/question|domanda/i.test(reason)) return 'question'
  if (/working|busy|lavorando/i.test(reason)) return 'busy'
  if (/not running|non è in esecuzione/i.test(reason)) return 'gone'
  if (/attached|terminal|open at the PC/i.test(reason)) return 'attached'
  return null
}

/** Le sessioni che il relay non ha chiuso, dal testo del risultato; `texts` sono i motivi in chiaro (`t.closeBlocked`). */
export function closeRefusals(text: string, texts: Record<string, string>, other: (reason: string) => string): Refusal[] {
  return text.split('\n').flatMap(l => {
    const m = NOT_CLOSED.exec(l.trim())
    if (!m) return []
    const k = refusalKind(m[2])
    return [{ name: m[1], why: (k && texts[k]) || other(m[2]), armable: !!k && ARMABLE.includes(k) }]
  })
}
