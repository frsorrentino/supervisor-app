import { describe, expect, it } from 'vitest'
import { bounceEase, finishScrollAllowed, growFromPress, MENU_FROM, pressOrigin, ROW_CLOSE_MS, ROW_OPEN_MS, rowOpenClose, SUBS_LAG_MS, subsFollow, type FinishScene } from './motion'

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

// app-sessioni-apri-chiudi-17-12: la riga di una sessione che si apre o si chiude nella lista della home.
describe('rowOpenClose: la riga si apre con la molla e si chiude più decisa', () => {
  const row = (h: number, running = false) => ({ offsetHeight: h, getAnimations: () => (running ? [{}] : []) }) as unknown as Element
  const peak = (f: (t: number) => number) => Math.max(...Array.from({ length: 101 }, (_, i) => f(i / 100)))
  it('apre in 300 ms con la molla di casa accorciata, chiude in 190 ms accelerando', () => {
    const open = rowOpenClose(row(80))({ direction: 'in' }), close = rowOpenClose(row(80))({ direction: 'out' })
    expect([ROW_OPEN_MS, ROW_CLOSE_MS]).toEqual([300, 190])
    expect(open.duration).toBe(300)
    expect(open.easing).toBe(bounceEase)
    expect(peak(open.easing!)).toBeGreaterThan(1.02)
    expect(close.duration).toBe(190)
    // ease-in: a metà corsa ha fatto meno di metà strada
    expect(close.easing!(0.5)).toBeLessThan(0.5)
    expect(peak(close.easing!)).toBeLessThanOrEqual(1)
  })
  it('da chiusa a aperta: dissolvenza, scala da 0,96 e 4 px più su, ancorata in alto; senza altezza né transform', () => {
    const { css } = rowOpenClose(row(80))({ direction: 'in' })
    expect(css!(0)).toBe('opacity: 0.000; translate: 0 -4.00px; scale: 0.9600; transform-origin: 50% 0')
    expect(css!(1)).toBe('opacity: 1.000; translate: 0 0.00px; scale: 1.0000; transform-origin: 50% 0')
    // il posto lo fanno i vicini con animate:flip; Svelte tiene ferma la riga che esce con un transform suo
    expect(css!(0.5)).not.toMatch(/height|transform:/)
  })
  it('lo sforamento della molla tocca solo la scala: l’opacità si ferma al pieno', () => {
    const { css } = rowOpenClose(row(80))({ direction: 'in' })
    expect(css!(1.04)).toContain('opacity: 1.000')
    expect(css!(1.04)).toContain('scale: 1.0016')
  })
  it('i sottoagenti seguono 50 ms dopo, solo aprendo', () => {
    expect(SUBS_LAG_MS).toBe(50)
    const open = subsFollow(row(30))({ direction: 'in' }), close = subsFollow(row(30))({ direction: 'out' })
    expect(open.delay).toBe(50)
    expect(open.duration).toBe(ROW_OPEN_MS - SUBS_LAG_MS)
    expect(close.delay ?? 0).toBe(0)
    expect(open.css!(0, 1)).toContain('opacity: 0.000')
    expect(open.css!(0, 1)).toContain('translate: 0 -4.00px')
  })
  it('con il movimento ridotto nessuna animazione, né della riga né dei sottoagenti', () => {
    const was = globalThis.matchMedia
    globalThis.matchMedia = ((q: string) => ({ matches: q.includes('reduce') })) as unknown as typeof matchMedia
    try {
      expect(rowOpenClose(row(80))({ direction: 'in' }).duration).toBe(0)
      expect(rowOpenClose(row(80))({ direction: 'out' }).duration).toBe(0)
      expect(subsFollow(row(30))({ direction: 'in' }).duration).toBe(0)
    } finally { globalThis.matchMedia = was }
  })
})
