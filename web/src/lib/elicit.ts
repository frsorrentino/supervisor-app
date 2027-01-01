import type { ElicitField, Elicitation, Question, State } from './contract'
import { t } from './t'

// Contratto 1.83 (lavoro mcp-elicitation-lavoro-24-10, approvato da Franz): le domande dei server MCP, come Elicit.kt.
// I valori del modulo stanno come testo (choice = il value, boolean = "true"/"false", numeri come digitati) e diventano
// JSON solo all'invio. Il relay ricontrolla tutto: qui si ferma solo l'invio che sarebbe rifiutato di sicuro.
export type Problem =
  | { kind: 'required' } | { kind: 'length'; min?: number; max?: number } | { kind: 'not_number' } | { kind: 'not_whole' }
  | { kind: 'range'; min?: number; max?: number } | { kind: 'not_option' }
export type Values = Record<string, string | null | undefined>

/** Contratto 1.200: nessuno ha risposto in tempo e la domanda è rimasta aperta nel terminale; `expires_at` non è più un conto. */
export const inTerminal = (e: Pick<Elicitation, 'where'>): boolean => e.where === 'terminal'

/** Le domande ancora aperte: fino a `expires_at`, o finché il relay le manda se sono rimaste nel terminale. */
export const openElicitations = (st: Pick<State, 'elicitations'> | null | undefined, now: number) => (st?.elicitations ?? []).filter(e => inTerminal(e) || e.expires_at > now)

/** Contratto 1.200: la domanda che copre questo permesso, se la sua scheda c'è. */
export const coverer = (q: Pick<Question, 'covered_by'>, open: Elicitation[]): Elicitation | null =>
  (q.covered_by?.id && open.find(e => e.id === q.covered_by!.id)) || null

/** Un rifiuto dell'op `elicit` in parole (i due del contratto 1.200), senza l'id della domanda; null = il PC non ha risposto. */
export function refusal(id: string, text: string | null): string {
  if (text == null) return t.elicitNoAnswer
  const s = text.startsWith(`${id}: `) ? text.slice(id.length + 2) : text
  if (s.startsWith('another question covers it in the terminal')) return t.elicitCovered
  const why = /^the terminal did not take the answer \((.*)\), the question is still open$/s.exec(s)?.[1]
  return why ? t.elicitNotTaken(why) : s
}

/** Il valore di partenza: il `default` del server, se c'è; mai inventato. */
export const initial = (f: ElicitField): string | null => (f.default == null ? null : String(f.default))

const num = (x: string) => { const n = Number(x.replace(',', '.')); return x.trim() === '' || Number.isNaN(n) ? null : n }

/** Cosa non va nel valore di un campo; null = va bene (vuoto e facoltativo va bene). */
export function problem(f: ElicitField, v: string | null | undefined): Problem | null {
  const x = (v ?? '').trim()
  if (!x) return f.required ? { kind: 'required' } : null
  if (f.kind === 'choice') return (f.options ?? []).some(o => o.value === x) ? null : { kind: 'not_option' }
  if (f.kind === 'boolean') return x === 'true' || x === 'false' ? null : { kind: 'not_option' }
  if (f.kind === 'text') return (f.min_length != null && x.length < f.min_length) || (f.max_length != null && x.length > f.max_length) ? { kind: 'length', min: f.min_length, max: f.max_length } : null
  if (f.kind === 'number' || f.kind === 'integer') {
    const n = num(x)
    if (n == null) return { kind: 'not_number' }
    if (f.kind === 'integer' && !Number.isInteger(n)) return { kind: 'not_whole' }
    if ((f.min != null && n < f.min) || (f.max != null && n > f.max)) return { kind: 'range', min: f.min, max: f.max }
  }
  return null
}

/** Si può mandare: ogni campo senza problemi. */
export const ready = (e: Elicitation, values: Values) => (e.fields ?? []).every(f => problem(f, values[f.key]) == null)

/** Il `content` dell'op `elicit`: i campi compilati, con il tipo giusto (numeri come numeri, sì/no come booleani). */
export function content(e: Elicitation, values: Values): Record<string, string | number | boolean> {
  const out: Record<string, string | number | boolean> = {}
  for (const f of e.fields ?? []) {
    const x = (values[f.key] ?? '').trim()
    if (!x) continue
    if (f.kind === 'boolean') out[f.key] = x === 'true'
    else if (f.kind === 'integer' || f.kind === 'number') { const n = num(x); if (n != null) out[f.key] = f.kind === 'integer' ? Math.trunc(n) : n }
    else out[f.key] = x
  }
  return out
}
