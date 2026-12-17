import { describe, expect, it } from 'vitest'
import { bounceEase, finishScrollAllowed, growFromPress, MENU_FROM, pressOrigin, ROW_CLOSE_MS, ROW_OPEN_MS, CASCADE_STEP_MS, CASCADE_FADE_MS, rowCascade, type FinishScene } from './motion'

const ok: FinishScene = { fingerDown: false, listMoving: false, sinceTouchMs: 2000, wasOnScreen: true, writing: false, sheetOpen: false, distancePx: 800, viewportPx: 800, sinceLastMs: 10000 }

describe('motion', () => {
  it('il rimbalzo sfora di circa il 5% e si posa a 1', () => {
    const top = Math.max(...Array.from({ length: 200 }, (_, i) => bounceEase(i / 200)))
    expect(top).toBeGreaterThan(1.04); expect(top).toBeLessThan(1.06)
    expect(bounceEase(0)).toBeCloseTo(0); expect(bounceEase(1)).toBe(1)
  })
  it('scorre solo se tutte le condizioni reggono', () => {
    expect(finishScrollAllowed(ok)).toBe(true)
    for (const bad of [{ fingerDown: true }, { listMoving: true }, { sinceTouchMs: 1999 }, { wasOnScreen: false }, { writing: true }, { sheetOpen: true }, { distancePx: -801 }, { sinceLastMs: 9999 }]) expect(finishScrollAllowed({ ...ok, ...bad })).toBe(false)
  })
})

describe('pressOrigin: i menu crescono dal punto premuto', () => {
  const menu = { left: 100, top: 200, width: 300, height: 400 }
  it('il perno è il punto premuto, anche fuori dal menu', () => {
    expect(pressOrigin(menu, { x: 380, y: 170 })).toBe('280px -30px')
  })
  it('senza un tocco recente usa la frazione chiesta', () => {
    expect(pressOrigin(menu, null)).toBe('300px 0px')
    expect(pressOrigin(menu, null, [0.5, 1])).toBe('150px 400px')
  })
  it('non parte mai da zero', () => { expect(MENU_FROM).toBeGreaterThan(0) })
})

describe('growFromPress: rimbalzo e sfocatura', () => {
  const box = { getBoundingClientRect: () => ({ left: 0, top: 0, width: 100, height: 100 }) } as unknown as Element
  it('apre sforando e chiude senza', () => {
    const open = growFromPress(box)({ direction: 'in' }), close = growFromPress(box)({ direction: 'out' })
    const peak = (f: (t: number) => number) => Math.max(...Array.from({ length: 101 }, (_, i) => f(i / 100)))
    expect(peak(open.easing)).toBeGreaterThan(1.02)
    expect(peak(close.easing)).toBeLessThanOrEqual(1)
  })
  it('sfocata in partenza, nitida a metà corsa e oltre, sforamento compreso', () => {
    const { css } = growFromPress(box)({ direction: 'in' })
    expect(css(0)).toContain('blur(6.00px)')
    expect(css(0.5)).toContain('blur(5.00px)')
    expect(css(1)).toContain('blur(0.00px)')
    expect(css(1.04)).toContain('blur(0.00px)')
  })
})

// app-sessioni-apri-chiudi-17-12, proposta 3 scelta da Franz: il contenuto della riga entra in cascata e, chiudendo, sfuma prima che
// la riga se ne vada. La cascata la fa il CSS (v3.css, .casc-in/.casc-out sui figli); qui la riga e la classe giusta al momento giusto.
describe('rowCascade: la proposta 3', () => {
  const row = () => {
    const cls = new Set<string>()
    return { cls, offsetWidth: 1, classList: { add: (c: string) => cls.add(c), remove: (...c: string[]) => c.forEach(x => cls.delete(x)) } } as unknown as Element & { cls: Set<string> }
  }
  it('aprendo mette la cascata sui figli, 50 ms fra un gradino e l’altro, e la riga arriva con la molla', () => {
    const el = row()
    const c = rowCascade(el)({ direction: 'in' })
    expect(el.cls.has('casc-in')).toBe(true)
    expect(CASCADE_STEP_MS).toBe(50)
    expect(c.duration).toBe(ROW_OPEN_MS)
    expect(c.css!(0)).toContain('opacity: 0.000')
    // la riga è piena presto: la cascata sta nel contenuto
    expect(c.css!(0.4)).toContain('opacity: 1.000')
  })
  it('chiudendo il contenuto sfuma prima, poi la riga esce in 190 ms accelerando', () => {
    const el = row()
    const c = rowCascade(el)({ direction: 'out' })
    expect(el.cls.has('casc-out')).toBe(true)
    expect(el.cls.has('casc-in')).toBe(false)
    expect(c.delay).toBe(CASCADE_FADE_MS)
    expect(c.duration).toBe(ROW_CLOSE_MS)
    expect(c.easing!(0.5)).toBeLessThan(0.5)
  })
  it('col movimento ridotto niente classi e niente animazione', () => {
    const was = globalThis.matchMedia
    globalThis.matchMedia = ((q: string) => ({ matches: q.includes('reduce') })) as unknown as typeof matchMedia
    try {
      const el = row()
      expect(rowCascade(el)({ direction: 'in' }).duration).toBe(0)
      expect(el.cls.size).toBe(0)
    } finally { globalThis.matchMedia = was }
  })
})

