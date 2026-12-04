import { describe, expect, it } from 'vitest'
import { C, DURATION_MS, K, at, easing, from, rolls } from './riempimento'

// app-animazione-barre-numeri-03-12 (Franz 03/12 22:20): barre e numeri del tabellone. Come RiempimentoTest.kt.
describe('riempimento', () => {
  it('la settle 280 22 una volta e mezza più lenta, stesso smorzamento (Franz 04/12)', () => {
    expect([K, C]).toEqual([120, 14.5])
  })
  it('alla prima comparsa da 0, a un cambio dal vecchio valore', () => {
    expect(from(null, 43, false)).toBe(0)
    expect(from(43, 51, false)).toBe(43)
  })
  it('a valore uguale, a barra vuota e col movimento ridotto niente moto', () => {
    expect(from(43, 43, false)).toBeNull()
    expect(from(null, 0, false)).toBeNull()
    expect(from(null, 43, true)).toBeNull()
    expect(from(43, 51, true)).toBeNull()
  })
  it('la curva si ferma in circa 900-1000 ms con un solo piccolo rimbalzo', () => {
    expect(at(0)).toBe(0)
    expect(DURATION_MS).toBeGreaterThanOrEqual(850)
    expect(DURATION_MS).toBeLessThanOrEqual(1050)
    expect(at(DURATION_MS / 1000)).toBeCloseTo(1, 2)
    const peak = Math.max(...Array.from({ length: DURATION_MS }, (_, i) => at(i / 1000)))
    expect(peak).toBeGreaterThan(1)
    expect(peak).toBeLessThan(1.1)
  })
  it("l'easing per le barre è la stessa curva in linear()", () => {
    expect(easing().startsWith('linear(0')).toBe(true)
    expect(easing().endsWith(', 1)')).toBe(true)
  })
  it('i numeri del tabellone rotolano solo quando cambiano', () => {
    expect(rolls(3, 2)).toBe(true)
    expect(rolls(2, 2)).toBe(false)
    expect(rolls(null, 2)).toBe(false)
  })
})
