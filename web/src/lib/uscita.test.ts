import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { Exit, State, WaitItem } from './contract'
import { decodeState } from './contract'
import { t } from './t'
import { exitOf, exitShow, exitTitle, followsExit, waitingExit, EXIT_GRACE_S, type ExitWords } from './uscita'

// app-pubblica-avanzamento-27-12: dopo «Pubblica» il tasto dice a che punto è l'uscita. Gli stessi casi di UscitaTest.kt.
type Row = [string, 'run' | 'ok' | 'ko', string | null]
const cases = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/uscita-cases.json', import.meta.url), 'utf8')) as {
  words: Record<'it' | 'en', ExitWords>
  show: { name: string; lang: 'it' | 'en'; state: Exit['state']; items: Row[]; out: object }[]
  of: { name: string; list: [string, number][] | null; task: string | null; since: number; out: number | null }[]
  follows: { name: string; task: string | null; where: string; what: string; action: number; out: boolean }[]
}
const exit = (o: Partial<Exit>): Exit => ({ task: 'alfa-1', short: 'Lavori', session: 'alfa', ok_at: 1000, state: 'run', end: null, items: [], ...o })

describe('uscita: che cosa dice il tasto', () => {
  for (const c of cases.show) it(c.name, () => {
    const e = exit({ state: c.state, items: c.items.map(([name, state, why]) => ({ name, state, at: 1000, url: null, ...(why ? { why } : {}) })) })
    expect(exitShow(e, cases.words[c.lang])).toEqual(c.out)
  })
  it('the words of the app are the ones of the cases', () => expect(t.exitWords).toEqual(cases.words.it))
})

describe('uscita: quale voce è di questa scheda', () => {
  for (const c of cases.of) it(c.name, () => {
    const list = c.list?.map(([task, ok_at]) => exit({ task, ok_at })) ?? null
    expect(exitOf(list, c.task, c.since)?.ok_at ?? null).toBe(c.out)
  })
})

describe('uscita: quando la scheda resta aperta', () => {
  for (const c of cases.follows) it(c.name, () => {
    const w = { id: 'w1', type: 'carta', kind: 'ok', label: 'decide', label_text: 'Decidi', text: 'x', at: 0, task: c.task, card: { what: c.what, where: c.where },
      actions: [{ label: 'Approva', style: 'primary', cmd: { op: 'approve' } }, { label: 'Chiudi senza ok', cmd: { op: 'approve' } }] } as unknown as WaitItem
    expect(followsExit(w, c.action)).toBe(c.out)
  })
  it('without an entry from the PC it waits two minutes, then the card says how it ended', () => {
    expect(waitingExit(1000, 1000 + EXIT_GRACE_S - 1)).toBe(true)
    expect(waitingExit(1000, 1000 + EXIT_GRACE_S)).toBe(false)
    expect(waitingExit(null, 1000)).toBe(false)
  })
})

describe('uscita: lo stato del PC', () => {
  const state = JSON.parse(readFileSync(new URL('../../../contract/state-2-idle.json', import.meta.url), 'utf8')) as State
  it('keeps the entries of state.exits', () => {
    const e = exit({ items: [{ name: 'sito', state: 'ok', at: 1, url: null }] })
    expect(decodeState(JSON.stringify({ ...state, exits: [e] })).exits).toEqual([e])
  })
  it('the row is named after the work, or its id', () => {
    expect(exitTitle(exit({}))).toBe('Lavori')
    expect(exitTitle(exit({ short: null }))).toBe('alfa-1')
  })
})
