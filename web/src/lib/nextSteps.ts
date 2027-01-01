import type { NextStep, Session } from './contract'

// La riga «Prossimi: a · b · c» in fondo alla risposta, come NextSteps.parse dell'app Android: si toglie dal testo e diventa
// al massimo 3 consigli di non più di 40 caratteri. Conta l'ultima riga non vuota, saltando quella per l'orologio e quella
// dell'esito: una sessione li aveva scritti prima dell'esito e la riga restava testo (12/10 11:17).
export const MAX = 3
export const MAX_CHARS = 40

/** Una voce della riga; `wid` = la sua scheda: il tocco la apre e non manda niente (app-prossimi-scheda-01-01). */
export type Step = { text: string; blocking: boolean; wid: string | null }
/** L'id di una scheda scritto in un Prossimo, come lo legge il relay (contratto 1.152). */
export const WID = /\s*#(w[0-9a-f]{10})\b/
/** Al massimo tre, non troppo lunghe; la stessa scheda con le stesse parole una volta sola. */
const fit = (row: Step[]) => row.filter((x, i) => x.text && x.text.length <= MAX_CHARS && !(x.wid && row.findIndex(y => y.wid === x.wid && y.text === x.text) < i)).slice(0, MAX)
/**
 * Le voci di una sessione che valgono adesso (app-prossimi-ripartita-01-01). Partito un turno dopo l'esito, quelle del turno prima hanno già avuto
 * la loro risposta: lo stato le tiene fino alla fine del turno, ma non si mostrano e non si mandano più. Come NextSteps.of dell'app.
 */
export const stepsNow = (s: Session): NextStep[] => (restarted(s) ? [] : s.next_steps ?? [])
/** È partito un turno dopo l'ultimo esito. Anche nello stesso secondo (un messaggio in coda): gli orari sono interi, e a sessione ferma `turn_started` è null. */
export const restarted = (s: Session): boolean => !!s.outcome && (s.turn_started ?? 0) >= s.outcome.at
/** Le voci che si mandano alla sessione: una con la sua scheda la apre, e non si manda mai. */
export const toSend = <T extends NextStep>(steps: T[] | null | undefined): T[] => (steps ?? []).filter(x => !x.wid)

/**
 * Contratto 1.38: `blocking` = le voci scritte con «!» davanti, che sbloccano un lavoro fermo; il «!» si toglie. `steps` e `blocking` sono le
 * voci da mandare; `row` tutte, anche quelle con la loro scheda.
 */
export function parseSteps(text: string): { text: string; steps: string[]; blocking: Set<string>; row: Step[] } {
  const lines = text.split('\n')
  let idx = -1
  const closing = (l: string) => l.trimStart().startsWith('Watch:') || l.trimStart().startsWith('Esito:')
  for (let i = lines.length - 1; i >= 0; i--) if (lines[i].trim() && !closing(lines[i])) { idx = i; break }
  if (idx < 0 || !lines[idx].trim().startsWith('Prossimi:')) return { text, steps: [], blocking: new Set(), row: [] }
  // Il «!» e l'id della scheda non contano nei 40 caratteri (regola 10 del kernel).
  const row = fit(lines[idx].trim().slice('Prossimi:'.length).split('·').map(s => s.trim())
    .map(s => ({ text: s.replace(/^!\s*/, '').replace(WID, '').trim(), blocking: s.startsWith('!'), wid: WID.exec(s)?.[1] ?? null })))
  const raw = toSend(row)
  // Tolta fra due righe vuote, una delle due se ne va con lei.
  const before = lines.slice(0, idx)
  if (before.length && !before[before.length - 1].trim() && idx + 1 < lines.length && !lines[idx + 1].trim()) before.pop()
  return { text: [...before, ...lines.slice(idx + 1)].join('\n').trimEnd(), steps: raw.map(x => x.text), blocking: new Set(raw.filter(x => x.blocking).map(x => x.text)), row }
}

/**
 * La riga dei Prossimi di un messaggio scritto alle `alle` (app-prossimi-scheda-01-01). Lo stato della sessione, se il suo esito non è di prima,
 * sa quali schede sono ancora aperte: vale lui, e senza voci non ne resta nessuna. Se no vale il testo. Gli id non ci sono mai. Come
 * NextSteps.row dell'app, con gli stessi casi (prossimi-cases.json).
 */
export function rowOf(text: string, alle: number | null | undefined, stato: { outcome_at?: number | null; next_steps?: NextStep[] | null } | null | undefined): Step[] {
  if (alle == null || stato?.outcome_at == null || stato.outcome_at < alle) return parseSteps(text).row
  return fit((stato.next_steps ?? []).map(n => ({ text: n.text.trim(), blocking: !!n.blocking, wid: n.wid ?? null })))
}
/** Quello che `rowOf` chiede allo stato di una sessione. */
export const stepsState = (s: Session) => ({ outcome_at: s.outcome?.at, next_steps: stepsNow(s) })

/** La riga sopra il campo: le voci con la scheda tutte, al loro posto, e delle altre quelle che restano in `rows`. */
export function withCards(row: Step[], rows: string[]): Step[] {
  const left = [...rows]
  return row.filter(x => { if (x.wid) return true; const i = left.indexOf(x.text); if (i < 0) return false; left.splice(i, 1); return true })
}
