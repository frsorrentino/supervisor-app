import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { WaitItem } from './contract'
import { groupsOf, splitBlocking, voci } from './perTe'
import { openFor, openText, reasonOf, splitUrgent, undoOf, withUrgent, mainLabel } from './urgenti'
import { contrast } from './statusBar'
import { waitsDemo } from './demo'
import { isOpen, toggle } from './riquadri'
import type { Cat } from './homeCats'

// app-schede-urgenti-28-12 (contratto 1.193): le schede urgenti in cima a «Per te». Gli stessi casi di UrgentiTest.kt.
const read = (p: string) => readFileSync(new URL(p, import.meta.url), 'utf8')
const c = JSON.parse(read('../../../core/src/test/resources/urgenti-cases.json'))
const fx = JSON.parse(read('../../../contract/schede-urgenti-sample.json'))
const w = (id: string, session: string | null, at: number, o: Partial<WaitItem> = {}): WaitItem =>
  ({ id, type: 'carta', kind: 'ok', label: 'decide', label_text: 'Decidi', session, task: id, text: id, at, card: null, link: '', state: 'open', ...o }) as WaitItem
const urgent = { urgency: fx.attese_urgency }

describe('le urgenti in cima (app-schede-urgenti-28-12)', () => {
  const waits = [w('a1', 'albo', 100), w('u2', 'shop', 90, { ...urgent, blocking: true }), w('b1', 'shop', 10, { blocking: true }), w('u1', 'albo', 50, urgent), w('u0', null, 70, urgent)]
  it('stanno sopra le bloccanti, la più vecchia prima, ognuna con la sua sessione, e una volta sola', () => {
    const s = splitBlocking(groupsOf(waits))
    expect(s.urgent.map(v => [v.key, v.session])).toEqual([['u1', 'albo'], ['u0', null], ['u2', 'shop']])
    expect(s.top.map(v => v.key)).toEqual(['b1'])
    expect(s.groups.map(g => [g.session, g.voci.map(v => v.key)])).toEqual([['albo', ['a1']]])
  })
  it('senza urgenti la pagina è quella di prima', () => {
    const groups = groupsOf([w('a1', 'albo', 100), w('b1', 'shop', 10, { blocking: true })])
    const s = splitBlocking(groups)
    expect(s.urgent).toEqual([])
    expect(s.top.map(v => v.key)).toEqual(['b1'])
  })
  it('nella sessione stanno per prime, anche prima di «Ti aspetta»', () => {
    const items = voci([w('r', 'albo', 1, { label: 'reply' }), w('a', 'albo', 2), w('u', 'albo', 3, urgent)], 'albo')
    expect(items.map(v => v.key)).toEqual(['u', 'r', 'a'])
    expect(splitUrgent(items).urgent.map(v => v.key)).toEqual(['u'])
    expect(splitUrgent(items).rest.map(v => v.key)).toEqual(['r', 'a'])
  })
})

describe('la riga in parole semplici', () => {
  for (const x of c.openFor) it(x.name, () => expect(openFor(x.s)).toEqual({ n: x.n, unit: x.unit }))
  for (const x of c.undo) it(x.name, () => {
    const advice = x.approve != null ? { approve: x.approve, option: null } : x.option ? { approve: null, option: x.option } : null
    expect(undoOf(advice as never, x.undo)).toBe(x.out)
  })
  for (const x of c.reason) it(`motivo ${x.in}`, () => expect(reasonOf({ reason: x.in, meanwhile: '', at: 0 })).toBe(x.out))
  it('dice da quanto è aperta, il consiglio e se si annulla; nella home comincia dalla sessione', () => {
    const v = voci([w('u', 'albo', 0, { ...urgent, advice: { text: 'x', approve: true }, card: { undo: 'si' } })], 'albo')[0]
    expect(openText(v, 108000, null)).toBe('Aperta da 30 ore. Consiglio: approva, si può annullare')
    expect(openText(v, 108000, 'albo')).toBe('albo, aperta da 30 ore. Consiglio: approva, si può annullare')
    expect(openText({ ...v, advice: null }, 3600, null)).toBe('Aperta da 1 ora')
  })
})

describe('il rosso si legge, e non è mai solo', () => {
  const css = read('../v3.css'), [night, day] = [css.split('html.theme-day.v3')[0], css.split('html.theme-day.v3')[1]]
  const v = (src: string, n: string) => new RegExp(`--${n}: (#[0-9A-Fa-f]{6})`).exec(src)![1]
  const mix = (a: string, b: string, p: number) => '#' + [1, 3, 5].map(i => Math.round(parseInt(a.slice(i, i + 2), 16) * p + parseInt(b.slice(i, i + 2), 16) * (1 - p)).toString(16).padStart(2, '0')).join('')
  const src = read('./Urgente.svelte')
  const pct = (name: string) => +new RegExp(`${name}: color-mix\\(in srgb, var\\(--red\\) (\\d+)%`).exec(src)![1] / 100
  for (const [name, t] of [['notte', night], ['giorno', day]] as const) it(name, () => {
    const head = mix(v(t, 'red'), v(t, 's2'), pct('--head')), tile = mix(v(t, 'red'), v(t, 's1'), pct('--tile'))
    expect(contrast(v(t, 'tx'), head)).toBeGreaterThanOrEqual(4.5)
    expect(contrast(v(t, 'red'), tile)).toBeGreaterThanOrEqual(3)
    expect(contrast(v(t, 'wait'), v(t, 's1'))).toBeGreaterThanOrEqual(4.5)
    expect(contrast(v(t, 'bg'), v(t, 'wait'))).toBeGreaterThanOrEqual(4.5)
  })
  it('la parola «Urgente» c\'è, e il motivo ha un nome per chi non vede l\'icona', () => {
    expect(src).toMatch(/\{t\.urgentTitle\}/)
    expect(src).toMatch(/t\.urgentReason\[/)
  })
})

describe('il nome del tasto', () => {
  const act = (label: string, style: string, recommended = false) => ({ label, style, recommended })
  it('un ok consigliato è «Approva», senza numero; fra più risposte il numero resta', () => {
    const v = (label: string, actions: unknown[]) => ({ main: { label }, wait: { actions } }) as never
    expect(mainLabel(v('1 · Approva', [act('Approva', 'primary', true), act('Chiudi', 'secondary')]))).toBe('Approva')
    expect(mainLabel(v('1 · Un anno', [act('Un anno', 'option', true), act('Tre anni', 'option')]))).toBe('1 · Un anno')
  })
})

describe('Bacheca con un\'urgente', () => {
  it('chiusa si mostra aperta, le altre categorie no, e senza urgenti resta com\'è', () => {
    const cats = [{ id: 'you', open: false, sections: [] }, { id: 'work', open: false, sections: [] }] as Cat[]
    expect(withUrgent(cats, true).map(c => c.open)).toEqual([true, false])
    expect(withUrgent(cats, false)).toBe(cats)
  })
  it('chiusa a mano resta chiusa; un\'urgente nuova la riapre', () => {
    const shut = toggle({}, 'perte', ['u1'])
    expect(isOpen({}, 'perte', ['u1'])).toBe(true)
    expect(isOpen(shut, 'perte', ['u1'])).toBe(false)
    expect(isOpen(shut, 'perte', ['u1', 'u2'])).toBe(true)
    expect(isOpen(shut, 'perte', [])).toBe(false)
  })
})

describe('le due pagine e la demo', () => {
  it('home e sessione usano la stessa fascia', () => {
    for (const f of ['./PerTeGruppi.svelte', './PerTe.svelte']) expect(read(f)).toMatch(/<Urgente /)
  })
  it('la demo ha una scheda urgente sola, inventata, coi tasti', () => {
    const u = waitsDemo(1_000_000).filter(x => x.urgency)
    expect(u).toHaveLength(1)
    expect(u[0].urgency!.meanwhile.length).toBeLessThanOrEqual(90)
    expect(u[0].actions?.some(a => a.cmd.op === 'approve')).toBe(true)
  })
})
