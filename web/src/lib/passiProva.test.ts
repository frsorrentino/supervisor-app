import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { ProofSteps } from './contract'
import { current, fill, filled, line, look, points, reach, word } from './passiProva'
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
  it('il filo a tre punti: il lavoro, la build, la prova (app-pulsanti-ci-prova-30-11, variante B)', () => {
    const of = (...x: [string, string][]): ProofSteps => ({ task: 't', items: x.map(([key, state]) => ({ key, label: key, state, at: null })) })
    const tones = (st: ProofSteps) => points(st).map(p => p.tone)
    const w = (st: ProofSteps) => points(st).map(p => word(p, t.stepWords))
    // La fixture: test ok, CI ok, pre-release in corso, prova da fare; la build è in corso finché la pre-release non è pronta.
    expect(points(app).map(p => p.kind)).toEqual(['work', 'build', 'proof'])
    expect(tones(app)).toEqual(['done', 'run', 'todo'])
    expect(filled(points(app))).toBe(0.5)
    expect(w(app)).toEqual(['Fatto', 'Build in corso', 'da provare dopo'])
    // Quello che il relay manda di solito, CI e prova: il primo punto c'è lo stesso ed è fatto (Franz: «sarà sempre già fatto»).
    const franz = of(['ci', 'ok'], ['proof', 'run'])
    expect(tones(franz)).toEqual(['done', 'done', 'you'])
    expect(filled(points(franz))).toBe(1)
    expect(w(franz)).toEqual(['Fatto', 'Build verde', 'Da provare tu'])
    expect(w(of(['ci', 'ko'], ['proof', 'todo']))).toEqual(['Fatto', 'Build rossa', 'da provare dopo'])
    expect(filled(points(of(['ci', 'ko'], ['proof', 'todo'])))).toBe(0.5)
    expect(w(of(['ci', 'ok'], ['proof', 'ok']))).toEqual(['Fatto', 'Build verde', 'Provata: va'])
    expect(w(of(['ci', 'ok'], ['proof', 'ko']))).toEqual(['Fatto', 'Build verde', 'Provata: non va'])
    expect(w(of(['ci', 'todo'], ['proof', 'todo']))[1]).toBe('Build da fare')
    expect(tones(of(['ci', 'ko'], ['prerelease', 'todo'], ['proof', 'todo']))[1]).toBe('failed')
    // I test della sessione nel primo punto: in corso o falliti si vedono, passati dicono solo «Fatto».
    expect(w(of(['test', 'run'], ['ci', 'todo'], ['proof', 'todo']))[0]).toBe('Test in corso')
    expect(w(of(['test', 'ko'], ['ci', 'todo'], ['proof', 'todo']))[0]).toBe('Test falliti')
    expect(filled(points(of(['test', 'ko'], ['ci', 'todo'], ['proof', 'todo'])))).toBe(0)
    // Una chiave che il relay aggiungerà conta nella build: un suo passo fallito fa rossa la build.
    expect(tones(of(['ci', 'ok'], ['lint', 'ko'], ['proof', 'todo']))).toEqual(['done', 'failed', 'todo'])
    expect(tones(of(['ci', 'ok'], ['lint', 'queued'], ['proof', 'todo']))[1]).toBe('run')
    // Senza build o senza prova i punti sono due; senza tappe nessuno.
    expect(points(of(['proof', 'run'])).map(p => p.kind)).toEqual(['work', 'proof'])
    expect(points(of(['ci', 'run'])).map(p => p.kind)).toEqual(['work', 'build'])
    expect(points({ task: 't', items: [] })).toEqual([])
    expect(points(null)).toEqual([])
    expect((['done', 'run', 'failed', 'you', 'todo'] as const).map(current)).toEqual([false, true, false, true, false])
    // Le stesse parole sul telefono (strings.xml), senza sigle.
    const xml = readFileSync(new URL('../../../mobile/src/main/res/values/strings.xml', import.meta.url), 'utf8')
    const str = (k: string) => xml.match(new RegExp(`<string name="${k}">([^<]*)</string>`))?.[1]
    expect([str('step_work_done'), str('step_build_ok'), str('step_build_run'), str('step_proof_you'), str('step_proof_todo')]).toEqual([t.stepWords.work.done, t.stepWords.build.ok, t.stepWords.build.run, t.stepWords.proof.you, t.stepWords.proof.todo])
  })
})
