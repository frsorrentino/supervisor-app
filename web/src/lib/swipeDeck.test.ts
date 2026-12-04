import { describe, expect, it } from 'vitest'
import { DRAG, RETURN, SwipeDeck, THRESHOLD } from './swipeDeck'

// app-suggerimenti-mazzo-03-12 (Franz 03/12 14:34): lo Swipe deck di designbookmark, fedele (deck.js + motion.js). Come SwipeDeckTest.kt.
const run = (deck: SwipeDeck, seconds: number) => { for (let t = 0; t < seconds; t += 1 / 60) deck.frame(1 / 60) }
const ids = (deck: SwipeDeck) => deck.order.map(c => c.id)

describe('Swipe deck', () => {
  it("le molle e la soglia dell'originale", () => {
    expect(DRAG).toEqual([900, 50])
    expect(RETURN).toEqual([280, 16])
    expect(THRESHOLD).toBe(110)
  })
  it('trascinata oltre la soglia vola via, la successiva diventa la prima e la lanciata torna in fondo', () => {
    const deck = new SwipeDeck(['a', 'b', 'c'])
    expect(deck.down(100, 50, true, 0)).toBe(true)
    deck.move(160, 52, 100)
    deck.move(240, 54, 200)
    deck.up(360)
    expect(ids(deck)).toEqual(['b', 'c', 'a'])
    expect(deck.counter()).toEqual([2, 3])
    expect(deck.order[2].flying).toBe(true)
    run(deck, 2)
    expect(deck.order[2].flying).toBe(false)
    expect(deck.settled()).toBe(true)
    expect(deck.order[2].d.x).toBeCloseTo(2, 1)
  })
  it('sotto la soglia e lenta torna al suo posto e niente cambia', () => {
    const deck = new SwipeDeck(['a', 'b', 'c'])
    deck.down(100, 50, true, 0)
    deck.move(140, 50, 400)
    deck.move(160, 50, 800)
    deck.up(360)
    expect(ids(deck)).toEqual(['a', 'b', 'c'])
    run(deck, 2)
    expect(deck.settled()).toBe(true)
  })
  it('un gesto interrotto non lancia mai, anche oltre la soglia, e la scheda torna al suo posto', () => {
    const deck = new SwipeDeck(['a', 'b'])
    deck.down(100, 50, true, 0)
    deck.move(300, 50, 100)
    deck.cancel()
    expect(ids(deck)).toEqual(['a', 'b'])
    run(deck, 2)
    expect(deck.settled()).toBe(true)
  })
  it('un lancio veloce sotto la soglia vola via lo stesso', () => {
    const deck = new SwipeDeck(['a', 'b'])
    deck.down(100, 50, false, 0)
    deck.move(110, 50, 8)
    deck.move(125, 50, 16)
    deck.move(145, 50, 24)
    deck.up(360)
    expect(ids(deck)).toEqual(['b', 'a'])
  })
  it('trascinando la prima, il testo della seconda compare col passo della salita', () => {
    const deck = new SwipeDeck(['a', 'b', 'c'])
    expect(deck.order.map(c => deck.look(c).text)).toEqual([1, 0, 0])
    deck.down(100, 50, true, 0)
    deck.move(155, 50, 100)
    run(deck, 1)
    expect(deck.look(deck.order[1]).text).toBeCloseTo(0.5, 1)
    expect(deck.look(deck.order[1]).dim).toBeLessThan(0.22)
    expect(deck.look(deck.order[2]).text).toBe(0)
  })
  it("presa dalla metà bassa si inclina dall'altra parte", () => {
    const deck = new SwipeDeck(['a', 'b'])
    deck.down(100, 50, false, 0)
    deck.move(160, 50, 100)
    run(deck, 0.5)
    expect(deck.look(deck.top!).rotation).toBeLessThan(0)
  })
  it('le schede sotto sono più piccole, più basse e più scure, la quinta sparisce', () => {
    const deck = new SwipeDeck(['a', 'b', 'c', 'd', 'e'])
    const l = deck.order.map(c => deck.look(c))
    expect([l[0].scale, l[0].dim, l[0].top]).toEqual([1, 0, true])
    expect(l[1].scale).toBeCloseTo(0.945, 3)
    expect(l[1].y).toBeCloseTo(16, 3)
    expect(l[1].dim).toBeCloseTo(0.22, 3)
    expect(l[3].alpha).toBeCloseTo(0.6, 3)
    expect(l[4].alpha).toBe(0)
    expect(l[0].z).toBeGreaterThan(l[1].z)
  })
  it('una freccia lancia la scheda; con il movimento ridotto il passaggio è immediato', () => {
    const deck = new SwipeDeck(['a', 'b', 'c'], true)
    deck.fling(1, 360)
    expect(ids(deck)).toEqual(['b', 'c', 'a'])
    expect(deck.settled()).toBe(true)
    expect(deck.order.map(c => c.d.x)).toEqual([0, 1, 2])
  })
  it('una scheda risposta esce e chi resta tiene il suo posto; una nuova entra in fondo', () => {
    const deck = new SwipeDeck(['a', 'b', 'c'])
    deck.sync(['b', 'c'])
    expect(ids(deck)).toEqual(['b', 'c'])
    expect(deck.counter()).toEqual([1, 2])
    deck.sync(['b', 'c', 'n'])
    run(deck, 2)
    expect(deck.order[2].d.x).toBeCloseTo(2, 1)
  })
})

// Franz 04/12 12:46 (prova 1542): con le frecce «la scheda dovrebbe scomparire prima e il movimento dovrebbe essere molto più lento».
describe('il lancio delle frecce', () => {
  it('va di mezza larghezza in 800 ms, sparisce a un terzo e la successiva si mostra da un terzo alla fine', () => {
    const deck = new SwipeDeck(['a', 'b', 'c'])
    deck.fling(1, 360, 0, 0, true)
    const a = deck.order[deck.order.length - 1]
    const b = deck.top!
    const fs: { t: number; x: number; alpha: number; scale: number; text: number; dim: number; flying: boolean }[] = []
    for (let t = 1 / 60; t < 1.2; t += 1 / 60) {
      deck.frame(1 / 60)
      const la = deck.look(a), lb = deck.look(b)
      fs.push({ t, x: la.x, alpha: la.alpha, scale: la.scale, text: lb.text, dim: lb.dim, flying: a.flying })
    }
    const flight = fs.filter(f => f.flying)
    const maxX = Math.max(...flight.map(f => f.x))
    expect(maxX).toBeGreaterThanOrEqual(170); expect(maxX).toBeLessThanOrEqual(181)
    const minScale = Math.min(...flight.map(f => f.scale))
    expect(minScale).toBeGreaterThanOrEqual(0.9); expect(minScale).toBeLessThanOrEqual(0.97)
    expect(flight.find(f => f.x >= 60)!.alpha).toBeCloseTo(0, 2)
    expect(flight[0].alpha).toBeGreaterThan(0.5)
    expect(fs.find(f => f.t >= 0.7)!.flying).toBe(true)
    expect(fs.find(f => f.t >= 0.85)!.flying).toBe(false)
    expect(fs.filter(f => f.t < 0.25).every(f => f.text === 0)).toBe(true)
    const mid = fs.find(f => f.t >= 0.5)!
    expect(mid.text).toBeGreaterThan(0.2); expect(mid.text).toBeLessThan(0.8); expect(mid.dim).toBeGreaterThan(0); expect(mid.dim).toBeLessThan(0.2)
    expect(fs.find(f => f.t >= 0.81)!.text).toBeCloseTo(1, 2)
    for (let i = 0; i < 120; i++) deck.frame(1 / 60)
    expect(deck.settled()).toBe(true)
    expect(a.soft).toBe(false)
  })
})
