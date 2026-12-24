import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { passoVisto } from './passoVisto'

// app-riga-viva-ripetuta-24-12 (Franz 23/12 16:07): se l'ultimo passo si vede nell'elenco, in fondo non si ripete la sua frase.
type Io = { cb: (es: { intersectionRatio: number }[]) => void; node: unknown; off: boolean }
let ios: Io[] = []
beforeEach(() => {
  ios = []
  vi.stubGlobal('IntersectionObserver', class {
    io: Io
    constructor(cb: Io['cb']) { this.io = { cb, node: null, off: false }; ios.push(this.io) }
    observe(n: unknown) { this.io.node = n }
    disconnect() { this.io.off = true }
  })
})
afterEach(() => vi.unstubAllGlobals())
const node = (name: string) => name as unknown as HTMLElement
const live = () => ios.filter(i => !i.off)
const settle = () => new Promise<void>(r => queueMicrotask(r))

describe("l'ultimo passo sullo schermo", () => {
  it('nessun passo: non si vede niente', () => {
    const said: boolean[] = []
    passoVisto(v => said.push(v))
    expect(said).toEqual([])
  })
  it('si vede, esce scorrendo, torna', () => {
    let seen = false
    const act = passoVisto(v => (seen = v))
    act(node('a'), true)
    expect(seen).toBe(true)
    live()[0].cb([{ intersectionRatio: 0 }]); expect(seen).toBe(false)
    live()[0].cb([{ intersectionRatio: 0.5 }]); expect(seen).toBe(false)
    live()[0].cb([{ intersectionRatio: 1 }]); expect(seen).toBe(true)
  })
  it("solo l'ultimo passo conta", () => {
    let seen = false
    const act = passoVisto(v => (seen = v))
    act(node('a'), false); act(node('b'), true)
    expect(live().map(i => i.node)).toEqual(['b'])
    expect(seen).toBe(true)
  })
  it('un passo nuovo prende il posto del vecchio senza che la frase lampeggi', async () => {
    const said: boolean[] = []
    const act = passoVisto(v => said.push(v))
    const a = act(node('a'), true)
    a.update(false); act(node('b'), true)
    await settle()
    expect(said.every(Boolean)).toBe(true)
    expect(live().map(i => i.node)).toEqual(['b'])
  })
  it("l'elenco che si chiude toglie il passo: la frase torna", async () => {
    let seen = false
    const act = passoVisto(v => (seen = v))
    act(node('a'), true).destroy()
    await settle()
    expect(seen).toBe(false)
    expect(live()).toEqual([])
  })
})
