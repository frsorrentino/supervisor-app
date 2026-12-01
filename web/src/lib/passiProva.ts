import type { ProofStep, ProofSteps } from './contract'

// Le tappe della prova su un filo (voce 5 della prima proposta di animazioni, app-animazioni-passi-26-11, contratto 1.162), porta di
// PassiProva.kt.
export type Look = 'done' | 'now' | 'failed' | 'todo'
export const look = (s: ProofStep): Look => (s.state === 'ok' ? 'done' : s.state === 'run' ? 'now' : s.state === 'ko' ? 'failed' : 'todo')
/** Fin dove arriva il filo: la prima tappa non passata (tutte passate = l'ultima). */
export function reach(items: ProofStep[]): number {
  const i = items.findIndex(s => s.state !== 'ok')
  return i < 0 ? Math.max(0, items.length - 1) : i
}
/** Il filo pieno da 0 a 1. */
export const fill = (items: ProofStep[]): number => (items.length <= 1 ? 1 : reach(items) / (items.length - 1))
export type Say = 'running' | 'failed' | 'todo' | 'all_done'
/** La riga sotto il filo; null senza tappe. */
export function line(steps: ProofSteps | null | undefined): { say: Say; label: string } | null {
  const items = steps?.items ?? []
  if (!items.length) return null
  const ko = items.find(s => s.state === 'ko'); if (ko) return { say: 'failed', label: ko.label }
  const run = items.find(s => s.state === 'run'); if (run) return { say: 'running', label: run.label }
  const todo = items.find(s => s.state !== 'ok'); if (todo) return { say: 'todo', label: todo.label }
  return { say: 'all_done', label: '' }
}

// app-pulsanti-ci-prova-30-11 (Franz 30/11 22:46 e 22:56), variante A «Riga di stato», provvisoria finché Franz non sceglie fra A, B e C:
// le tappe come riga di testo, ognuna col suo segno e il suo colore, con parole intere. Porta di PassiProva.Tone e PassiProva.Kind. Per la
// prova «run» vuol dire che una prova è aperta e aspetta la persona (contratto 1.162): «you», ambra con la mano, non «in corso».
export type Tone = 'done' | 'run' | 'failed' | 'you' | 'todo'
export const tone = (s: ProofStep): Tone =>
  s.state === 'ok' ? 'done' : s.state === 'ko' ? 'failed' : s.state === 'run' ? (s.key === 'proof' ? 'you' : 'run') : 'todo'
/** Quale tappa: le quattro del contratto 1.162; «other» per una chiave che il relay aggiungerà, detta col suo nome. */
export type Kind = 'test' | 'build' | 'pre' | 'proof' | 'other'
export const kind = (s: ProofStep): Kind =>
  s.key === 'test' ? 'test' : s.key === 'ci' ? 'build' : s.key === 'prerelease' ? 'pre' : s.key === 'proof' ? 'proof' : 'other'
/** La tappa diventata quella di adesso (in corso o tocca a te) fa il pop: le altre restano ferme. */
export const current = (x: Tone): boolean => x === 'run' || x === 'you'
type Words = Record<Exclude<Kind, 'other'>, Record<'run' | 'ok' | 'ko' | 'todo', string>>
type Other = { running: (x: string) => string; failed: (x: string) => string; todo: (x: string) => string }
/** Le parole di una tappa: le quattro del contratto con le loro frasi (t.stepWords); una chiave nuova col nome che le dà il relay. */
export function word(s: ProofStep, w: Words, other: Other): string {
  const x = tone(s), k = kind(s)
  const st = x === 'done' ? 'ok' : x === 'failed' ? 'ko' : x === 'todo' ? 'todo' : 'run'
  if (k !== 'other') return w[k][st]
  return st === 'ok' ? s.label : st === 'ko' ? other.failed(s.label) : st === 'todo' ? other.todo(s.label) : other.running(s.label)
}
