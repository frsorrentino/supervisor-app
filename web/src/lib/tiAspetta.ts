import { t } from './t'
// La scheda «Ti aspetta» (app-scheda-ti-aspetta-07-11, mockup approvato da Franz il 07/11 alle 21:04): la frase della domanda
// accesa nel pezzo di trascrizione e da quanto aspetta. La stessa regola di TiAspetta.kt, coi casi di
// core/src/test/resources/ti-aspetta-cases.json. Il modello della pagina segue quello di Kotlin; i dati arrivano col contratto.

export type Kind = 'decide' | 'choose' | 'verify' | 'answer'
export type Source = { session: string; at: number | null; text: string; ask: string | null; entry: string | null }
export type Other = { key: string; kind: Kind; title: string; session: string | null; since: number }
export type Page = { key: string; kind: Kind; session: string | null; since: number; source: Source | null; others: Other[] }
export type Seg = { text: string; on: boolean }

/**
 * La riga del consiglio sotto la domanda (contratto 1.149, app-consiglio-carte-16-11, Franz 16/11 10:24 e 10:29: «il tuo suggerimento con
 * consigliato» e «una breve motivazione»). `verdict` su una carta di ok: vero approvare, falso non approvare; null in una scelta, dove
 * l'opzione consigliata porta già il suo segno. Senza testo niente riga. Come TiAspetta.adviceOf in Kotlin.
 */
export type Advice = { text: string; verdict: boolean | null }
export const adviceOf = (a: { text?: string | null; approve?: boolean | null } | null | undefined): Advice | null =>
  (a?.text?.trim() ? { text: a.text.trim(), verdict: a.approve ?? null } : null)
export const adviceLine = (a: Advice, word: string, yes: string, no: string): string =>
  `${word}: ${[a.verdict == null ? null : a.verdict ? yes : no, a.text].filter(Boolean).join(' · ')}`

/** Contratto 1.131: una scelta numerata (option, o primary con recommended), il tasto pieno o un tasto tonale. Come TiAspetta.lookOf. */
export type Look = 'option' | 'main' | 'tonal'
export function lookOf(a: { style: string; recommended?: boolean }): Look {
  if (a.style === 'option' || (a.style === 'primary' && a.recommended)) return 'option'
  return a.style === 'primary' ? 'main' : 'tonal'
}

/** Il comando del tasto con il testo scritto dalla persona nel campo `text_field` (text, reason o arg). */
export function cmdOf<C extends Record<string, unknown>>(a: { cmd: C; text_field?: string | null }, written: string | null, also: string[] = []): C {
  const c = a.text_field ? { ...a.cmd, [a.text_field]: (written ?? '').trim() } : a.cmd
  return also.length && c.op === 'approve' ? { ...c, also } : c
}

/**
 * Contratto 1.182 (app-scheda-compresi-24-12): gli altri compiti compresi nell'ok della carta (`wait-ok --also`), da mostrare; e i loro id,
 * che vanno nel comando solo da dove l'elenco si vede. Senza, il relay dà l'ok al solo compito della carta (23/12: Franz ha dovuto
 * approvare due volte). Prima della 1.182 il relay manda i soli id.
 */
type Also = { also?: (string | { task: string; short?: string | null; title?: string | null })[] | null }
export const alsoIds = (w: Also): string[] => (w.also ?? []).map(x => (typeof x === 'string' ? x : x.task))
export const alsoLines = (w: Also): string[] => (w.also ?? []).map(x => (typeof x === 'string' ? x : x.title?.trim() || x.short?.trim() || x.task))

/**
 * La pagina a cui torna la scheda chiusa, con Indietro o dopo una risposta (Franz 08/11 21:38: «deve riportarmi alla schermata
 * precedente, da dove sono arrivato», app-ti-aspetta-lista-chiusa-08-11): quella aperta quando si è aperta la scheda; da un'altra
 * scheda resta la prima; aperta da un link, la home (null).
 */
export function backTo<P extends string>(kept: P | null, current: P | 'attesa' | null): P | null {
  return current === 'attesa' ? kept : current
}

const esc = (s: string) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')

/** Il testo con la frase della domanda accesa; maiuscole e spazi non contano. Senza frase o se non c'è, tutto spento. */
export function marks(text: string, ask: string | null): Seg[] {
  const words = (ask ?? '').trim().split(/\s+/).filter(w => w.length > 0)
  if (!words.length) return [{ text, on: false }]
  const m = new RegExp(words.map(esc).join('\\s+'), 'i').exec(text)
  if (!m) return [{ text, on: false }]
  const out: Seg[] = []
  if (m.index > 0) out.push({ text: text.slice(0, m.index), on: false })
  out.push({ text: m[0], on: true })
  const end = m.index + m[0].length
  if (end < text.length) out.push({ text: text.slice(end), on: false })
  return out
}

/** Da quanto aspetta: minuti (almeno 1), poi ore, poi giorni. */
export function age(seconds: number): string {
  if (seconds < 3600) return `${Math.max(1, Math.floor(seconds / 60))} min`
  if (seconds < 86400) return `${Math.floor(seconds / 3600)} h`
  return `${Math.floor(seconds / 86400)} g`
}

/**
 * app-attesa-dopo-scelta-17-11 (Franz 17/11 10:29: «dopo la scelta effettuata dovrebbe o reindirizzarmi o comunque mostrare qualcosa
 * per tornare alla sezione/sessione corretta»): una regola sola per ogni risposta data dalla scheda di una voce (scelta, ok, Approva,
 * Chiudi, prova ok o ko, Parliamone). Una riga di conferma con quello che è partito e a chi, poi la sessione della voce se è aperta;
 * senza sessione (o chiusa) la home, dove sta «Per te». Mai più la pagina di partenza, che dopo la risposta poteva essere vuota.
 */
export type AfterAnswer = { line: string; session: string | null }
export function afterAnswer(w: { session?: string | null }, what: string, to: string | null | undefined, live: (s: string) => boolean): AfterAnswer {
  const who = to || w.session || 'master'
  return { line: t.waitSentTo(what, who), session: w.session && live(w.session) ? w.session : null }
}
/** Quello che è partito: l'etichetta del tasto, col testo scritto se c'era. */
export const sentWhat = (label: string, written: string | null | undefined) => (written?.trim() ? `${label}: ${written.trim()}` : label)

/**
 * app-attesa-caricamento-17-11: la voce da mostrare subito. Quella letta dal PC se c'è; altrimenti quella che l'app ha già
 * nell'elenco delle attese, finché il PC non dice che non c'è più. Null solo per una voce che l'app non conosce.
 */
export function waitShown<T extends { id: string }>(id: string, full: T | null, known: readonly T[], gone: boolean): T | null {
  return full ?? (gone ? null : known.find(x => x.id === id) ?? null)
}
/** Il segno della scheda mentre legge: i dettagli in arrivo, oltre 10 s il PC lento, o la lettura fallita; niente a lettura finita. */
export type WaitLoad = 'details' | 'slow' | 'failed' | null
export const waitLoad = (loaded: boolean, failed: boolean, gone: boolean, slow: boolean): WaitLoad =>
  failed ? 'failed' : loaded || gone ? null : slow ? 'slow' : 'details'
