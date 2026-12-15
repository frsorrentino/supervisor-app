import { describe, expect, it } from 'vitest'
import { budgetStrip, modelColor, timeSplit, tokenBars, ORIGIN_COLOR } from './budget'
import { parseFdRuns } from './fdRuns'
import fdRaw from '../../../contract/fd-runs-sample.json?raw'

// app-home-affectui-15-12: le regole della striscia «Budget» (Time Split e Token Budget).
describe('modelColor', () => {
  it('la palette dei modelli; Opus resta arancio', () => {
    expect(modelColor('claude-opus-5-5')).toBe('var(--opus)')
    expect(modelColor('claude-opus-5[1m]')).toBe('var(--opus)')
    expect(modelColor('claude-sonnet-5-5')).toBe('var(--tint-blue)')
    expect(modelColor('claude-fable-5-2')).toBe('var(--tint-teal)')
    expect(modelColor('claude-haiku-4-5')).toBe('var(--tint-green)')
    expect(modelColor('gpt-x')).toBe('var(--text2)')
    expect(modelColor(null)).toBe('var(--text2)')
  })
})

describe('timeSplit', () => {
  it('40 tick coi resti maggiori, in ordine richieste, automazioni, sessioni', () => {
    const r = timeSplit({ requests: 7, automations: 15.7, sessions: 7.3 })!
    expect(r.ticks).toHaveLength(40)
    const n = (k: string) => r.ticks.filter(x => x === k).length
    expect([n('requests'), n('automations'), n('sessions')]).toEqual([9, 21, 10])
    expect(r.ticks[0]).toBe('requests')
    expect(r.ticks[39]).toBe('sessions')
    expect(r.legend.map(l => l.key)).toEqual(['requests', 'automations', 'sessions'])
    expect(r.legend[1].pts).toBe(15.7)
    expect(r.legend[1].share).toBeCloseTo(0.5233, 3)
    expect(ORIGIN_COLOR).toEqual({ requests: 'var(--tint-blue)', automations: 'var(--wait)', sessions: 'var(--tint-teal)' })
  })
  it('senza dato o a somma zero: niente striscia', () => {
    expect(timeSplit(null)).toBeNull()
    expect(timeSplit(undefined)).toBeNull()
    expect(timeSplit({ requests: 0, automations: 0, sessions: 0 })).toBeNull()
  })
})

describe('tokenBars', () => {
  it('la fixture: una barra oltre il gate, una senza misura', () => {
    const b = tokenBars(parseFdRuns(fdRaw))!
    expect(b.bars).toHaveLength(2)
    expect(b.bars[0].h).toBeCloseTo(2.53 / 4, 5)
    expect(b.bars[0].over).toBeCloseTo((2.53 - 2) / 2.53, 5)
    expect(b.bars[0].color).toBe('var(--opus)')
    expect(b.bars[0].unmeasured).toBe(false)
    expect(b.bars[1]).toMatchObject({ h: 0, over: 0, unmeasured: true })
    expect(b).toMatchObject({ warn: 2, block: 3, median: 2530, overN: 1, unmeasuredN: 1 })
  })
  it('oltre il tetto la barra resta piena', () => {
    const b = tokenBars({ at: 1, available: true, gate: { warn: 2, block: 3 }, runs: [
      { id: 1, at: 1, session: null, task: null, type: null, outcome: 'flagged', budget_out: 100, used_out: 600, budget_in: null, used_in: null, ratio: 6, tokens_eq: null, models: ['claude-haiku-5-5'] },
      { id: 2, at: 2, session: null, task: null, type: null, outcome: 'ok', budget_out: 100, used_out: 100, budget_in: null, used_in: null, ratio: 1, tokens_eq: null, models: [] }] })!
    expect(b.bars[0].h).toBe(1)
    // La parte rosa parte dalla linea del gate anche sulla barra tagliata al tetto: metà di una barra piena (2× su 4×).
    expect(b.bars[0].over).toBe(0.5)
    expect(b.bars[1]).toMatchObject({ over: 0, color: 'var(--text2)' })
    expect(b.median).toBe(350)
  })
  it('senza dati, senza fable-director o tutti senza misura', () => {
    expect(tokenBars(null)).toBeNull()
    expect(tokenBars({ at: 1, available: false, gate: { warn: 2, block: 3 }, runs: [] })).toBeNull()
    const u = tokenBars({ at: 1, available: true, gate: { warn: 2, block: 3 }, runs: [
      { id: 1, at: 1, session: null, task: null, type: null, outcome: 'ok', budget_out: 100, used_out: null, budget_in: null, used_in: null, ratio: null, tokens_eq: null, models: [] }] })!
    expect(u).toMatchObject({ median: null, overN: 0, unmeasuredN: 1 })
  })
})

// Revisione finale (I1): le due tile sono indipendenti; la striscia c'è con almeno una delle due.
describe('budgetStrip', () => {
  const fd = parseFdRuns(fdRaw)
  it('Token Budget anche senza le origini della settimana', () => {
    const s = budgetStrip(null, fd)!
    expect(s.split).toBeNull()
    expect(s.bars?.bars).toHaveLength(2)
  })
  it('Time Split anche senza i run', () => {
    const s = budgetStrip({ requests: 1, automations: 1, sessions: 2 }, null)!
    expect(s.split?.ticks).toHaveLength(40)
    expect(s.bars).toBeNull()
  })
  it('senza nessuna delle due: niente striscia', () => {
    expect(budgetStrip(null, null)).toBeNull()
    expect(budgetStrip({ requests: 0, automations: 0, sessions: 0 }, { at: 1, available: false, gate: { warn: 2, block: 3 }, runs: [] })).toBeNull()
  })
})
