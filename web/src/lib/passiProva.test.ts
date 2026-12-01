import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { ProofSteps } from './contract'
import { current, fill, kind, line, look, reach, tone, word } from './passiProva'
import { t } from './t'

// Le tappe della prova su un filo (app-animazioni-passi-26-11, contratto 1.162), dalla fixture del relay: gli stessi casi di
// PassiProvaTest in Kotlin.
const fx = JSON.parse(readFileSync(new URL('../../../contract/steps-in-verifica.json', import.meta.url), 'utf8')) as { sessions: { name: string; steps?: ProofSteps }[] }
const app = fx.sessions.find(s => s.name === 'supervisor-app')!.steps!
describe('passi della prova', () => {
  it('la fixture: tappe e null', () => {
    expect(app.task).toBe('app-animazioni-otto-26-11')
    expect(app.items.map(s => s.label)).toEqual(['Test', 'CI', 'Pre-release', 'Prova'])
    expect(app.items.map(look)).toEqual(['done', 'done', 'now', 'todo'])
    expect(fx.sessions.find(s => s.name === 'gamma')!.steps ?? null).toBeNull()
  })
  it('il filo arriva alla tappa di adesso', () => {
    expect(reach(app.items)).toBe(2)
    expect(fill(app.items)).toBeCloseTo(2 / 3)
    expect(fill(app.items.map(s => ({ ...s, state: 'ok' })))).toBe(1)
    expect(fill(app.items.map(s => ({ ...s, state: 'todo' })))).toBe(0)
  })
  it('la riga dice dove si è', () => {
    expect(line(app)).toEqual({ say: 'running', label: 'Pre-release' })
    expect(line({ ...app, items: app.items.map((s, i) => (i === 1 ? { ...s, state: 'ko' } : s)) })).toEqual({ say: 'failed', label: 'CI' })
    expect(line({ ...app, items: app.items.map(s => (s.key === 'proof' ? s : { ...s, state: 'ok' })) })).toEqual({ say: 'todo', label: 'Prova' })
    expect(line({ ...app, items: app.items.map(s => ({ ...s, state: 'ok' })) })).toEqual({ say: 'all_done', label: '' })
    expect(line(null)).toBeNull()
    expect(line({ task: 't', items: [] })).toBeNull()
  })
  it('la riga di stato: colore e parole di ogni tappa (app-pulsanti-ci-prova-30-11, variante A)', () => {
    expect(app.items.map(tone)).toEqual(['done', 'done', 'run', 'todo'])
    expect(app.items.map(kind)).toEqual(['test', 'build', 'pre', 'proof'])
    // La prova aperta aspetta Franz (contratto 1.162): ambra con la mano, non «in corso».
    const open = app.items.map(s => (s.key === 'proof' ? { ...s, state: 'run' } : { ...s, state: 'ok' }))
    expect(open.map(tone)).toEqual(['done', 'done', 'done', 'you'])
    const other = { running: t.proofRunning, failed: t.proofFailed, todo: t.proofTodo }
    const w = (s: (typeof app.items)[number]) => word(s, t.stepWords, other)
    expect(app.items.map(w)).toEqual([t.stepWords.test.ok, t.stepWords.build.ok, t.stepWords.pre.run, t.stepWords.proof.todo])
    expect(open.map(w)[3]).toBe(t.stepWords.proof.run)
    expect(w({ ...app.items[1], state: 'ko' })).toBe(t.stepWords.build.ko)
    expect(w({ ...app.items[3], state: 'ok' })).toBe(t.stepWords.proof.ok)
    expect(w({ ...app.items[3], state: 'ko' })).toBe(t.stepWords.proof.ko)
    // Una chiave che il relay aggiungerà: il suo nome con le frasi di sempre; uno stato sconosciuto è da fare.
    expect(w({ key: 'lint', label: 'Lint', state: 'run', at: null })).toBe(t.proofRunning('Lint'))
    expect(w({ key: 'lint', label: 'Lint', state: 'ok', at: null })).toBe('Lint')
    expect(tone({ key: 'lint', label: 'Lint', state: 'queued', at: null })).toBe('todo')
    expect((['done', 'run', 'failed', 'you', 'todo'] as const).map(current)).toEqual([false, true, false, true, false])
    // Le parole che Franz ha visto nel mockup (italiano): niente sigle.
    expect([t.stepWords.build.ok, t.stepWords.proof.run, t.stepWords.proof.ok, t.stepWords.proof.ko].every(x => !/^(CI|Prova)$/.test(x))).toBe(true)
  })
})
