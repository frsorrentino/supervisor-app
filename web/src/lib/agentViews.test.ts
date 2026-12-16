import { describe, expect, it } from 'vitest'
import type { Subagent } from './contract'
import { lanes, tree } from './agentViews'

// Le viste agenti di una sessione (Franz 16/12, ordine A): Lanes e Tree coi dati dell'op `subagents` (contratto 1.158).
const a = (id: string, started: number | null, o: Partial<Subagent> = {}): Subagent =>
  ({ id, type: 'general-purpose', desc: id, model: 'claude-sonnet-5-5', bg: true, depth: 1, started, ended: null, finished: false, tokens: null, ...o })

describe('lanes', () => {
  it('una corsia per sottoagente, dalla partenza alla fine o ad adesso, in ordine di partenza', () => {
    const r = lanes([a('b', 200, { finished: true, ended: 260 }), a('a', 100, { finished: true, ended: 150 }), a('c', 300)], 400)
    expect(r.lanes.map(l => [l.id, l.start, l.end, l.running])).toEqual([['a', 100, 150, false], ['b', 200, 260, false], ['c', 300, 400, true]])
    expect([r.t0, r.t1]).toEqual([100, 400])
  })
  it('i sottoagenti di un workflow stanno vicini, al posto del primo partito', () => {
    const r = lanes([a('x', 100), a('w2', 300, { wf: 'wf1' }), a('y', 200), a('w1', 150, { wf: 'wf1' })], 400)
    expect(r.lanes.map(l => l.id)).toEqual(['x', 'w1', 'w2', 'y'])
  })
  it('un finito senza fine (fork senza trascrizione) è un punto; chi non è partito non ha corsia', () => {
    const r = lanes([a('f', 100, { finished: true, ended: null }), a('n', null)], 400)
    expect(r.lanes.map(l => [l.id, l.start, l.end])).toEqual([['f', 100, 100]])
    expect(r.t1).toBeGreaterThan(r.t0)
  })
  it('il colore è quello del modello (palette del 15/12)', () => {
    expect(lanes([a('o', 1, { model: 'claude-opus-5-5' })], 2).lanes[0].color).toBe('var(--opus)')
  })
})

describe('tree', () => {
  it('annida per depth: il genitore è il precedente con depth − 1', () => {
    const r = tree([a('p', 100), a('c1', 110, { depth: 2 }), a('g', 120, { depth: 3 }), a('c2', 130, { depth: 2 }), a('q', 140)], 200)
    const shape = (n: ReturnType<typeof tree>[number]): unknown => [n.id, n.children.map(shape)]
    expect(r.map(shape)).toEqual([['p', [['c1', [['g', []]]], ['c2', []]]], ['q', []]])
  })
  it('i token risalgono i rami; il nodo dice i suoi e quelli sotto', () => {
    const r = tree([a('p', 100, { tokens: { in: 1000, out: 10 } }), a('c', 110, { depth: 2, tokens: { in: 500, out: 5 } })], 200)
    expect([r[0].tokens, r[0].total, r[0].children[0].total]).toEqual([1010, 1515, 505])
  })
  it('i sottoagenti di un workflow sotto un nodo del workflow, con la fase', () => {
    const r = tree([a('w1', 100, { wf: 'wf1', phase: 'Review' }), a('x', 90), a('w2', 120, { wf: 'wf1', phase: 'Verify', finished: true, ended: 150 })], 200)
    expect(r.map(n => [n.id, n.kind, n.children.map(c => [c.id, c.phase])])).toEqual([['x', 'agent', []], ['wf:wf1', 'workflow', [['w1', 'Review'], ['w2', 'Verify']]]])
    expect(r[1].running).toBe(true)
  })
  it('tempo: da quanto lavora, o quanto ha lavorato', () => {
    const r = tree([a('r', 100), a('d', 100, { finished: true, ended: 160 })], 190)
    expect(r.map(n => n.seconds)).toEqual([90, 60])
  })
})
