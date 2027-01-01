import { describe, expect, it } from 'vitest'
import type { NextStep, Session, State } from './contract'
import { hero, workingText } from './masterHome'
import { rowOf, stepsNow, stepsState } from './nextSteps'
import { recapActions } from './recapActions'
import { detailOf } from './sessionDetail'

// app-prossimi-ripartita-01-01: partito un turno dopo l'esito, i Prossimi del turno prima hanno già avuto la loro risposta e non si mostrano
// più, né si mandano. Lo stato li tiene fino alla fine del turno. Gli stessi casi di ProssimiRipartitaTest.kt.
const steps: NextStep[] = [{ text: 'pubblica la bozza', blocking: true }, { text: 'rilancia i test', blocking: false }]
const full = 'Esito: bozza pronta\nProssimi: ! pubblica la bozza · rilancia i test'
const done = { name: 'negozio', project: '/p/negozio', state: 'idle', since: 1, turn_started: null, outcome: { short: 'bozza pronta', full, at: 100 }, next_steps: steps } as unknown as Session
const again = { ...done, state: 'busy', turn_started: 160, tool: 'Bash' } as Session
const of = (s: Session) => ({ sessions: [s], recap: { items: [] } }) as unknown as State
const words = (x: { text: string }[]) => x.map(y => y.text)
const all = words(steps)

describe('i Prossimi del turno prima', () => {
  it('valgono finché non parte un altro turno', () => {
    expect(words(stepsNow(done))).toEqual(all)
    expect(words(stepsNow({ ...done, state: 'awaiting', turn_started: 40 } as Session))).toEqual(all)
    expect(stepsNow(again)).toEqual([])
    expect(stepsNow({ ...again, state: 'awaiting' } as Session)).toEqual([])
  })
  it('la scheda della home non li mostra a turno ripartito', () => {
    expect(words(rowOf('Bash', 100, stepsState(done)))).toEqual(all)
    expect(rowOf('Bash', 100, stepsState(again))).toEqual([])
  })
  it("ripartita nello stesso secondo dell'esito (messaggio in coda, orari in secondi interi) è già un altro turno", () => {
    const queued = { ...again, turn_started: 100 } as Session
    expect(stepsNow(queued)).toEqual([])
    expect(detailOf(queued, 'working', null).doing).toBe('Bash')
    expect(workingText(queued)).toBe('Bash')
  })
  it('a turno finito ci sono quelli nuovi', () =>
    expect(words(stepsNow({ ...again, state: 'idle', turn_started: null, outcome: { short: 'x', full: 'x', at: 300 }, next_steps: [{ text: 'committa', blocking: false }] } as Session))).toEqual(['committa']))
  it('le Azioni non li mandano', () => {
    expect(recapActions(of(done)).map(a => a.send)).toEqual(all)
    expect(recapActions(of(again))).toEqual([])
  })
  it('la scheda aperta di chi chiede a turno in corso non li ripropone', () => {
    const ask = { needs_you: { reason: 'rinnova il certificato', at: 170 } }
    expect(detailOf({ ...done, ...ask } as Session, 'waiting', null).steps).toEqual(all)
    expect(detailOf({ ...again, ...ask } as Session, 'waiting', null).steps).toEqual([])
  })
  it('il foglio della master nemmeno', () => {
    const said = [{ role: 'assistant', text: full, at: 98 }]
    expect(hero(said, done)!.steps).toEqual(all)
    expect(hero(said, again)!.steps).toEqual([])
  })
})
