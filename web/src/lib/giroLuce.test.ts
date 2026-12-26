// app-web-animazioni-cpu-26-12: la luce attorno alla master, lo stesso giro di offset-path rect() scritto a trasformazioni.
import { afterEach, describe, expect, it, vi } from 'vitest'
import { GIRO_MS, posizione, RAGGIO_PX } from './bordoMaster'
import { fotogrammi, luce, percorso, trasforma } from './giroLuce'

describe('il giro della luce', () => {
  it("parte dall'inizio dritto del lato di sopra e gira in senso orario", () => {
    const p = percorso(400, 200, [20, 20, 20, 20]), giro = 2 * 360 + 2 * 160 + 2 * Math.PI * 20
    expect(p(0)).toEqual({ x: 20, y: 0, a: 0 })
    const q = (px: number) => p(px / giro)
    expect(q(360).x).toBeCloseTo(380, 6)
    // A metà dell'angolo in alto a destra: 45 gradi, sull'arco.
    const m = q(360 + (Math.PI * 20) / 4)
    expect([m.x, m.y, m.a].map((n) => +n.toFixed(3))).toEqual([+(380 + 20 * Math.SQRT1_2).toFixed(3), +(20 - 20 * Math.SQRT1_2).toFixed(3), 45])
    const destra = q(360 + 10 * Math.PI + 80)
    expect([destra.x, destra.y, destra.a].map((n) => +n.toFixed(3))).toEqual([400, 100, 90])
    const sotto = q(360 + 160 + 20 * Math.PI + 180)
    expect([sotto.x, sotto.y, sotto.a].map((n) => +n.toFixed(3))).toEqual([200, 200, 180])
  })
  it('angoli diversi, anche a zero, e raggi troppo grandi ristretti come in CSS', () => {
    const p = percorso(300, 100, [14, 14, 0, 0])
    expect(p(0)).toEqual({ x: 14, y: 0, a: 0 })
    for (let i = 0; i <= 100; i++) { const { x, y } = p(i / 100); expect(x >= -1e-6 && x <= 300 + 1e-6 && y >= -1e-6 && y <= 100 + 1e-6).toBe(true) }
    expect(percorso(100, 40, [40, 40, 40, 40])(0).x).toBeCloseTo(20, 6)
  })
  it("il punto più acceso, a un terzo della luce, sta sul bordo dove dice l'orologio", () => {
    const f = fotogrammi(400, 200, [20, 20, 20, 20])
    expect(f.length).toBe(301)
    expect(f[0].transform).toBe(trasforma(percorso(400, 200, [20, 20, 20, 20])(0)))
    expect(f[75].transform).toBe(trasforma(percorso(400, 200, [20, 20, 20, 20])(posizione(GIRO_MS / 4))))
    expect(trasforma({ x: 20, y: 0, a: 0 })).toBe(`translate(${20 - RAGGIO_PX * 0.35}px, -12px) rotate(0deg)`)
  })
})

// All'avvio un secondo foglio nasce e viene tolto subito, senza che Svelte chiami `destroy`: la sua luce restava viva fuori dalla pagina e
// chiedeva un fotogramma a ogni giro dello schermo. ResizeObserver non avvisa per chi viene tolto
// prima del primo giro, e avvisa con misura zero chi viene tolto dopo.
describe('la luce sul foglio', () => {
  afterEach(() => vi.unstubAllGlobals())
  function prova() {
    let avvisa = () => {}
    const box = { offsetWidth: 400, offsetHeight: 200 }, nate: { currentTime: number; startTime: number; viva: boolean; cancel(): void }[] = []
    vi.stubGlobal('ResizeObserver', class { constructor(f: () => void) { avvisa = f } observe() {} disconnect() {} })
    vi.stubGlobal('getComputedStyle', () => ({ borderTopLeftRadius: '20px', borderTopRightRadius: '20px', borderBottomRightRadius: '20px', borderBottomLeftRadius: '20px' }))
    vi.stubGlobal('document', { timeline: { currentTime: 1234.5 } })
    const style = { transform: '' }
    const el = { parentElement: box, style, animate: () => { const a = { currentTime: 3000, startTime: 0, viva: true, cancel() { a.viva = false } }; nate.push(a); return a } }
    return { box, nate, style, el: el as unknown as HTMLElement, avvisa: () => avvisa() }
  }
  it('tolto il foglio la luce si spegne, e se torna riparte', () => {
    const p = prova(); luce(p.el, false)
    expect(p.nate).toEqual([]) // nasce al primo avviso: un foglio tolto prima non lo riceve, e non lascia niente di vivo
    p.avvisa()
    expect(p.nate.map((a) => a.viva)).toEqual([true])
    p.box.offsetWidth = 0; p.box.offsetHeight = 0; p.avvisa()
    expect(p.nate.map((a) => a.viva)).toEqual([false])
    p.box.offsetWidth = 400; p.box.offsetHeight = 200; p.avvisa()
    expect(p.nate.map((a) => a.viva)).toEqual([false, true])
  })
  it('mentre il foglio si muove sta ferma dov\'è, e riparte da lì', () => {
    const p = prova(), l = luce(p.el, false)
    p.avvisa(); l.update(true)
    expect(p.nate.map((a) => a.viva)).toEqual([false])
    expect(p.style.transform).toBe(trasforma(percorso(400, 200, [20, 20, 20, 20])(posizione(3000))))
    l.update(false)
    expect(p.nate[1].startTime).toBe(-1750) // 1234,5 - 3000 sul battito di 50
    l.destroy(); expect(p.nate[1].viva).toBe(false)
  })
})
