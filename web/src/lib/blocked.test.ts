import { describe, expect, it } from 'vitest'
import { order, waited, type Blocked } from './blocked'

// app-home-affectui-15-12 (affectUI blocked-on-you): la pila di quello che aspetta Franz, la più urgente in cima.
const b = (key: string, since: number, expires: number | null = null): Blocked => ({ kind: 'session', key, since, expires })

describe('order', () => {
  it('prima chi scade, la scadenza più vicina in cima', () => {
    expect(order([b('a', 10, 200), b('b', 10, 100)]).map(x => x.key)).toEqual(['b', 'a'])
  })
  it('chi scade prima di chi non scade', () => {
    expect(order([b('a', 1), b('b', 50, 300)]).map(x => x.key)).toEqual(['b', 'a'])
  })
  it('senza scadenza: chi aspetta da più tempo prima', () => {
    expect(order([b('a', 300), b('b', 100), b('c', 200)]).map(x => x.key)).toEqual(['b', 'c', 'a'])
  })
  it('a parità di tutto, in ordine di chiave; stabile', () => {
    expect(order([b('z', 100), b('m', 100), b('a', 100, 50), b('c', 100, 50)]).map(x => x.key)).toEqual(['a', 'c', 'm', 'z'])
  })
  it('vuota resta vuota e non tocca l\'originale', () => {
    expect(order([])).toEqual([])
    const xs = [b('b', 2), b('a', 1)]
    order(xs)
    expect(xs.map(x => x.key)).toEqual(['b', 'a'])
  })
})

describe('waited', () => {
  it('quanto aspetta, corto', () => {
    expect(waited(20)).toBe('ora')
    expect(waited(60)).toBe('1 min')
    expect(waited(25 * 60 + 40)).toBe('25 min')
    expect(waited(3600)).toBe('1 h')
    expect(waited(2 * 3600 + 5 * 60)).toBe('2 h 05')
    expect(waited(-5)).toBe('ora')
  })
})
