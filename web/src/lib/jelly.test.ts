import { describe, expect, it } from 'vitest'
import { neck, pin, rubber } from './jelly'
import { avanza, molla } from './molla'

// Voce 5 del terzo giro (gelatina b): l'elastico e il collo calcolato, gli stessi del telefono.
describe('jelly', () => {
  it("l'elastico lascia stare dentro la corsa e non supera 18 px fuori", () => {
    expect(rubber(50, 12, 100)).toBe(50)
    expect(rubber(500, 12, 100)).toBeGreaterThan(100)
    expect(rubber(500, 12, 100)).toBeLessThan(118)
    expect(rubber(-500, 12, 100)).toBeGreaterThan(-6)
  })
  it('il collo c\'è fra pollice e goccia vicini, non quando sono lontani', () => {
    expect(neck(0, 30, 12, 0, -8, 18, 46)).toMatch(/^M.*C.*L.*C.*Z$/)
    expect(neck(0, 30, 12, 0, -200, 18, 46)).toBeNull()
  })
})
// Prova 1481 (Franz 28/11 21:47, «segue il dito con troppo ritardo»; app-velocita-sotto-dito-28-11), come JellySimTest sul telefono.
describe('pollice sotto il dito', () => {
  it("in qualunque trascinamento il pollice tenuto sta sotto il dito in ogni fotogramma, a meno dell'elastico", () => {
    let seed = 7
    const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647
    for (let run = 0; run < 50; run++) {
      const lo = 12, hi = lo + 60 + rnd() * 300
      const X = molla(lo, 900, 50), DX = molla(lo, 260, 18), DY = molla(0, 420, 22), DS = molla(0.5, 420, 22)
      DY.t = -41; DS.t = 1
      let f = lo + rnd() * (hi - lo)
      for (let frame = 0; frame < 120; frame++) {
        // Passi piccoli e ogni tanto uno scatto veloce, anche oltre i bordi.
        f += (rnd() - 0.5) * (rnd() < 0.2 ? 400 : 40)
        pin(X, rubber(f, lo, hi))
        DX.t = X.x
        avanza([X, DX, DY, DS], 1 / 60)
        expect(X.x).toBe(rubber(f, lo, hi))
      }
    }
  })
  it('le molle restano sulla goccia: insegue il pollice in ritardo e lo raggiunge quando il dito si ferma', () => {
    const X = molla(100, 900, 50), DX = molla(100, 260, 18)
    pin(X, 160)
    DX.t = X.x
    avanza([X, DX], 1 / 60)
    expect(X.x).toBe(160)
    expect(DX.x).toBeLessThan(150)
    for (let i = 0; i < 120; i++) { DX.t = X.x; avanza([X, DX], 1 / 60) }
    expect(X.x).toBe(160)
    expect(Math.abs(DX.x - 160)).toBeLessThan(0.5)
  })
})
