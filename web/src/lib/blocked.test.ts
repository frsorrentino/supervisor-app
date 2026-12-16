import { describe, expect, it } from 'vitest'
import { order, servePile, waited, type Blocked } from './blocked'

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

// Franz 16/12 (via master): una sessione è un solo elemento. «Serve te» raccoglie la sessione ferma su Franz e le sue domande MCP in una
// voce sola; una sessione al lavoro con una domanda si sposta qui dalla lista (moved); le domande senza sessione viva e gli ok senza
// sessione restano voci loro.
describe('servePile', () => {
  const e = (id: string, session: string | null, asked_at: number, expires_at: number | null = null) => ({ id, session, asked_at, expires_at })
  const wait = (name: string, since: number, expires: number | null = null) => ({ name, since, expires, r: { name } })
  const rest = (name: string) => ({ name, r: { name } })
  it('la domanda di una sessione ferma sta nella sua voce, non in una voce sua', () => {
    const p = servePile({ waiting: [wait('shop', 100)], rest: [], elicitations: [e('q1', 'shop', 300)], oks: [] })
    expect(p.items.map(x => x.key)).toEqual(['s:shop'])
    expect(p.items[0].kind === 'session' && p.items[0].es.map(x => x.id)).toEqual(['q1'])
    expect([...p.moved]).toEqual([])
  })
  it('una sessione al lavoro con una domanda si sposta in Serve te, una volta sola', () => {
    const p = servePile({ waiting: [], rest: [rest('api'), rest('blog')], elicitations: [e('q1', 'api', 50, 900), e('q2', 'api', 70)], oks: [] })
    expect(p.items.map(x => x.key)).toEqual(['s:api'])
    expect(p.items[0].kind === 'session' && p.items[0].es.map(x => x.id)).toEqual(['q1', 'q2'])
    expect(p.items[0].since).toBe(50)
    expect(p.items[0].expires).toBe(900)
    expect([...p.moved]).toEqual(['api'])
  })
  it('una sessione ferma prende l\'attesa più vecchia e la scadenza più vicina fra lei e le sue domande', () => {
    const p = servePile({ waiting: [wait('shop', 400, 2000)], rest: [], elicitations: [e('q1', 'shop', 100, 1500)], oks: [] })
    expect(p.items[0].since).toBe(100)
    expect(p.items[0].expires).toBe(1500)
  })
  it('la domanda di una sessione che non c\'è resta una voce sua; gli ok senza sessione pure', () => {
    const p = servePile({ waiting: [wait('shop', 200)], rest: [], elicitations: [e('q9', 'sparita', 100), e('q8', null, 150)], oks: [{ key: 'o:t1', since: 50, w: { t: 1 } }] })
    expect(p.items.map(x => x.key)).toEqual(['o:t1', 'e:q9', 'e:q8', 's:shop'])
  })
  it('ogni sessione compare una volta sola', () => {
    const p = servePile({ waiting: [wait('a', 10), wait('b', 20)], rest: [rest('c')], elicitations: [e('q1', 'a', 5), e('q2', 'c', 30), e('q3', 'a', 6)], oks: [] })
    const names = p.items.flatMap(x => (x.kind === 'session' ? [x.name] : []))
    expect(names).toEqual(['a', 'b', 'c'])
    expect(new Set(names).size).toBe(names.length)
  })
})
