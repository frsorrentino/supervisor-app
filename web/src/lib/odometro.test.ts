import { describe, expect, it } from 'vitest'
import { C, Engine, K, STAGGER_MS, WC, WK, blur, digits, drum, from, glyph, jump, opacity, scaleX, stretch, target } from './odometro'
import { siVede } from './comparsa'

// app-barre-odometer-04-12 (Franz 04/12 08:11): i numeri del tabellone sono l'Odometer di designbookmark, con le molle di tokens.css. I
// valori a metà corsa si leggono dal motore avanzato a fotogrammi di 1/60 s. Come OdometroTest.kt.
const run = (e: Engine, ms: number) => { for (let i = 0; i < Math.floor((ms * 60) / 1000); i++) e.frame(1 / 60) }

describe('odometro', () => {
  it("le molle dell'originale una volta e mezza più lente, il riporto a 100 ms (Franz 04/12)", () => {
    expect([K, C, WK, WC, STAGGER_MS]).toEqual([120, 14.5, 160, 14.3, 100])
  })

  it('compare da 0 e poi rotola solo a un cambio', () => {
    expect(from(null, 75, false)).toBe(0)
    expect(from(null, 0, false)).toBeNull()
    expect(from(3, 4, false)).toBe(3)
    expect(from(4, 4, false)).toBeNull()
    expect(from(null, 75, true)).toBeNull()
    expect(from(3, 4, true)).toBeNull()
  })

  it('ogni colonna punta ai suoi giri interi, senza zeri in testa', () => {
    expect([target(75, 0), target(75, 1), target(75, 2), target(105, 1)]).toEqual([75, 7, 0, 10])
    expect([glyph(0, 1, 999), glyph(0, 0, 999), glyph(10, 1, 999), glyph(-1, 0, 999), glyph(10, 2, 999)]).toEqual(['', '0', '0', '', ''])
  })

  it('un salto grande gira al più due giri', () => {
    expect(jump(0, 75, 0)).toBe(60)
    expect(jump(3, 7, 1)).toBe(3)
    expect(jump(0, 75, 1)).toBe(0)
  })

  it('il tamburo', () => {
    expect(drum(5, 5)).toEqual({ y: 0, scaleY: 1, alpha: 1 })
    const n = drum(6, 5)
    expect(n.y).toBeGreaterThan(0.7); expect(n.y).toBeLessThan(0.9); expect(n.alpha).toBeLessThan(0.15)
  })

  it('a 150 ms dalla comparsa del 75 le colonne sono a metà e corrono', () => {
    const e = new Engine(digits(75))
    e.set(0, true)
    e.set(75)
    run(e, 50)
    expect(e.columns[1].s.t).toBe(0)
    run(e, 100)
    const u = e.columns[0].s
    expect(u.x).toBeGreaterThan(60); expect(u.x).toBeLessThan(74.5); expect(u.v).toBeGreaterThan(1)
    const d = e.columns[1]
    expect(d.s.t).toBe(7); expect(d.s.x).toBeGreaterThan(0); expect(d.s.x).toBeLessThan(6.9); expect(d.w.x).toBeGreaterThan(0)
    expect(e.columns[2].w.t).toBe(0)
    expect(e.still).toBe(false)
    run(e, 2000)
    expect(e.still).toBe(true)
    expect(e.columns[0].s.x).toBeCloseTo(75, 2)
    expect(e.columns[1].w.x).toBeCloseTo(1, 2)
  })

  it('un piccolo sforamento', () => {
    const e = new Engine(3)
    e.set(3, true)
    e.set(4)
    let top = 0
    for (let i = 0; i < 120; i++) { e.frame(1 / 60); top = Math.max(top, e.columns[0].s.x) }
    expect(top).toBeGreaterThan(4.02); expect(top).toBeLessThan(4.2)
  })

  it('sfocatura e crescita', () => {
    expect(blur(0, 40)).toBe(0)
    expect(blur(1000, 40)).toBeCloseTo(6.4, 0)
    expect(stretch(0, 40)).toBe(1)
    expect([scaleX(0), scaleX(1), opacity(0), opacity(1)]).toEqual([0.45, 1, 0, 1])
    expect([digits(7), digits(100), digits(1234)]).toEqual([3, 3, 4])
  })
})

// La comparsa: barre e numeri partono solo quando si vedono (comparsa.ts, come Comparsa in HomeEntrance.kt).
describe('comparsa', () => {
  const ok = { pagina: true, inVista: true, visibile: true, entrata: false }
  it('si vede', () => expect(siVede(ok)).toBe(true))
  it('non con un blocco della home che entra', () => expect(siVede({ ...ok, entrata: true })).toBe(false))
  it('non con la colonna nascosta', () => expect(siVede({ ...ok, visibile: false })).toBe(false))
  it('non fuori dallo schermo', () => expect(siVede({ ...ok, inVista: false })).toBe(false))
  it('non con la pagina dietro', () => expect(siVede({ ...ok, pagina: false })).toBe(false))
})
