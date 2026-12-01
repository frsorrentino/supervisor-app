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

// app-pulsanti-ci-prova-30-11, variante B «Il filo» (Franz 01/12: «va bene b ma aggiungerei un punto precedente anche se sarà sempre
// già fatto, 3 punti sono più chiari di 2»): tre punti su un filo, il lavoro, la build (CI e pre-release insieme) e la prova. Porta di
// PassiProva.points: il lavoro è sempre fatto salvo i suoi test in corso o falliti; una chiave che il relay aggiungerà conta nella
// build; per la prova «run» vuol dire che una prova è aperta e aspetta la persona (contratto 1.162): «you», ambra con la mano.
export type Tone = 'done' | 'run' | 'failed' | 'you' | 'todo'
export type Kind = 'work' | 'build' | 'proof'
export type Point = { kind: Kind; tone: Tone }
/** Più tappe in un punto: rosso se una è fallita, verde se tutte sono passate, in corso se una gira o è già passata, se no da fare. */
const group = (xs: ProofStep[]): Tone =>
  xs.some(s => s.state === 'ko') ? 'failed' : xs.every(s => s.state === 'ok') ? 'done' : xs.some(s => s.state === 'run' || s.state === 'ok') ? 'run' : 'todo'
/** I punti del filo: il lavoro, la build se il relay manda una sua tappa, la prova se c'è; nessuno senza tappe. */
export function points(steps: ProofSteps | null | undefined): Point[] {
  const items = steps?.items ?? []
  if (!items.length) return []
  const test = items.filter(s => s.key === 'test')
  const build = items.filter(s => s.key !== 'test' && s.key !== 'proof')
  const proof = items.find(s => s.key === 'proof')
  const out: Point[] = [{ kind: 'work', tone: test.some(s => s.state === 'ko') ? 'failed' : test.some(s => s.state === 'run') ? 'run' : 'done' }]
  if (build.length) out.push({ kind: 'build', tone: group(build) })
  if (proof) out.push({ kind: 'proof', tone: proof.state === 'ok' ? 'done' : proof.state === 'ko' ? 'failed' : proof.state === 'run' ? 'you' : 'todo' })
  return out
}
/** Fin dove arriva il verde sul filo, da 0 a 1: al primo punto non passato; tutti passati, pieno. */
export function filled(ps: Point[]): number {
  if (ps.length <= 1) return 1
  const i = ps.findIndex(p => p.tone !== 'done')
  return i < 0 ? 1 : i / (ps.length - 1)
}
/** Il punto diventato quello di adesso (in corso o tocca a te) fa il pop: gli altri restano fermi. */
export const current = (x: Tone): boolean => x === 'run' || x === 'you'
type Words = { work: Record<'done' | 'run' | 'ko', string>; build: Record<'run' | 'ok' | 'ko' | 'todo', string>; proof: Record<'you' | 'ok' | 'ko' | 'todo', string> }
/** Le parole di un punto (t.stepWords): il lavoro fatto o i suoi test, la build, la prova. */
export function word(p: Point, w: Words): string {
  if (p.kind === 'work') return p.tone === 'failed' ? w.work.ko : p.tone === 'run' ? w.work.run : w.work.done
  if (p.kind === 'build') return p.tone === 'done' ? w.build.ok : p.tone === 'failed' ? w.build.ko : p.tone === 'todo' ? w.build.todo : w.build.run
  return p.tone === 'done' ? w.proof.ok : p.tone === 'failed' ? w.proof.ko : p.tone === 'todo' ? w.proof.todo : w.proof.you
}
