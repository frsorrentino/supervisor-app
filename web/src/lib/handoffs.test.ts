import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { parseHandoffs, roleOf, outcomeTone } from './handoffs'

// Contratto 1.179 (Handoff): la fixture del relay, copiata intera in contract/handoffs-sample.json.
const sample = readFileSync(new URL('../../../contract/handoffs-sample.json', import.meta.url), 'utf8')

describe('parseHandoffs', () => {
  it('legge la fixture: due passaggi, il più recente prima, coi file e l\'esito', () => {
    const h = parseHandoffs(sample)!
    expect(h.session).toBe('alfa')
    expect(h.items.map(i => [i.id, i.from, i.to, i.via, i.files.length, i.outcome?.type ?? null])).toEqual([
      ['a00002', 'alfa', 'master', 'send', 1, null], ['a00001', 'master', 'alfa', 'talk', 1, 'done'],
    ])
  })
  it('una risposta senza items, o non JSON, è null', () => {
    expect(parseHandoffs('{"at":1,"session":"x"}')).toBeNull()
    expect(parseHandoffs('no')).toBeNull()
  })
  it('campi mancanti diventano vuoti, non rompono', () => {
    const h = parseHandoffs('{"at":1,"session":"x","items":[{"id":"1","from":"a","to":"x","at":5}]}')!
    expect([h.items[0].text, h.items[0].files, h.items[0].outcome, h.items[0].status]).toEqual(['', [], null, 'delivered'])
  })
})

describe('roleOf e outcomeTone', () => {
  it('per la sessione aperta un passaggio è in entrata o in uscita', () => {
    const h = parseHandoffs(sample)!
    expect(h.items.map(i => roleOf(i, 'alfa'))).toEqual(['out', 'in'])
  })
  it('il colore dell\'esito segue il Tipo: verde fatto e pubblicato, ambra aspetta, rosso problema, blu in corso', () => {
    expect(['shipped', 'done', 'waiting', 'problem', 'running', 'answer', null].map(outcomeTone)).toEqual(['good', 'good', 'wait', 'red', 'busy', 'muted', 'muted'])
  })
})
