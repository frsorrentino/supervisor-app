import { readFileSync } from 'node:fs'
import { render } from 'svelte/server'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { DonePage, State, WorksAll, WorksPage } from './contract'
import { DemoTransport } from './demoTransport'
import Home from './Home.svelte'
import Insieme from './Insieme.svelte'
import { decode, encode } from './homeCats'
import { insieme, sessione } from './insieme'
import { midnight } from './kpi'
import Lavori from './Lavori.svelte'
import LavoriAree from './LavoriAree.svelte'
import { forYou, place, ymd } from './lavori'
import { shortTitle } from './lavori'
import { t } from './t'
import { newCmd } from './transport'

// app-lavori-insieme-28-12: la pagina «Lavori» della home, coi lavori della demo.
const NOW = 1_798_380_000
const demo = () => new DemoTransport(() => NOW)
async function pageOf(d: DemoTransport): Promise<WorksAll> {
  const r = await d.send(newCmd('works_all', null))
  expect(r.ok, r.text).toBe(true)
  return JSON.parse(r.text) as WorksAll
}
const none = { onSession: () => {}, onDays: () => {}, onNight: () => {}, onAddNight: () => {}, onRemoveNight: () => {} }
const html = (page: WorksAll, st: State, over: object = {}) => render(Insieme, { props: { page, st, now: NOW, run: null, ...none, ...over } }).body
const ids = (body: string, prefix: string) => [...body.matchAll(new RegExp(`data-testid="${prefix}([^"]+)"`, 'g'))].map(m => m[1])
const PARTS = '(?!linee|adesso|altre|notte|fatti|ieri)'

describe('app-lavori-insieme-28-12: la pagina «Lavori» d’insieme', () => {
  it('la demo ha l’op, la sua rev, e i tre segni', async () => {
    const d = demo(), p = await pageOf(d), all = p.sessions.flatMap(s => s.works)
    expect(d.state.ops).toContain('works_all'); expect(d.state.works_all_rev).toBeTruthy()
    expect(all.some(w => w.checking)).toBe(true); expect(all.some(w => w.night)).toBe(true)
    // Solo i lavori aperti e quelli chiusi oggi.
    expect(all.every(w => !['done', 'failed'].includes(w.state) || w.at! >= midnight(NOW))).toBe(true)
  })
  it('una riga per sessione viva, prima quelle con un’immagine; le altre chiuse in una riga', async () => {
    const d = demo(), p = await pageOf(d), b = html(p, d.state)
    const all = insieme(p, n => sessione(d.state.sessions.find(s => s.name === n), NOW), new Set(), midnight(NOW))
    expect(all.rows.length).toBeGreaterThan(2); expect(all.rest.length).toBeGreaterThan(1)
    expect(ids(b, `insieme-${PARTS}`)).toEqual(all.rows.map(r => r.name))
    expect(b).toContain(t.worksDoneToday(all.count)); expect(b).toContain(t.worksLeft(all.left)); expect(b).toContain(t.worksRest(all.rest.length))
    expect(ids(b, 'ferma-')).toEqual([])
    expect(ids(html(p, d.state, { openRest: true }), 'ferma-').sort()).toEqual(all.rest.map(r => r.name).sort())
  })
  it('chi lavora adesso, con la nota di quello che fa', async () => {
    const d = demo(), b = html(await pageOf(d), d.state)
    expect(ids(b, 'adesso-').sort()).toEqual(['admin-panel', 'storefront'])
    expect(b).toContain(d.state.sessions.find(s => s.name === 'admin-panel')!.tool_note)
  })
  it('Stanotte: la coda si apre e ogni lavoro si toglie; «La notte scorsa» solo col resoconto', async () => {
    const d = demo(), p = await pageOf(d), st = d.state
    expect(ids(html(p, st), 'notte-togli-')).toEqual([])
    expect(ids(html(p, st, { openNight: true }), 'notte-togli-')).toEqual(st.night.items!.map(j => j.id))
    expect(html(p, st)).toContain('notte-scorsa')
    const quiet = html(p, { ...st, night: { ...st.night, queued: 0, items: [], report: null } })
    expect(quiet).not.toContain('notte-scorsa'); expect(quiet).toContain(t.worksNightNone); expect(quiet).toContain('notte-aggiungi')
  })
  it('gli ultimi tre fatti di oggi, gli altri in una riga', async () => {
    const d = demo(), p = await pageOf(d), b = html(p, d.state)
    const n = p.sessions.flatMap(s => s.works).filter(w => w.state === 'done').length
    expect(n).toBeGreaterThan(4)
    expect(ids(b, 'fatto-').length).toBe(3); expect(b).toContain(t.worksEarlier(n - 3, null))
  })
  it('«Ieri» e i giorni prima dicono lo stesso numero', async () => {
    const d = demo(), p = await pageOf(d), r = await d.send(newCmd('done', null, null))
    expect(r.ok, r.text).toBe(true)
    const zone = Intl.DateTimeFormat().resolvedOptions().timeZone, before = ymd(midnight(NOW) - 3600, zone), pg = JSON.parse(r.text) as DonePage
    expect(p.yesterday).toBeGreaterThan(0); expect(pg.days.find(x => x.date === before)?.n).toBe(p.yesterday)
    const old = JSON.parse((await d.send(newCmd('done', null, before))).text) as DonePage
    const b = render(Lavori, { props: { st: d.state, now: NOW, header: 'none', part: 'days', donePages: { [pg.date]: pg, [old.date]: old } } }).body
    expect(b).toContain(t.lavoriYesterday(`${before.slice(8)}/${before.slice(5, 7)}`, p.yesterday!).toUpperCase()); expect(b).not.toContain(t.lavoriForYouExpl)
    expect(b).not.toContain(t.lavoriDoneExpl)
  })
  it('chi ascolta sente nome e conti; niente «Per te», numeri, Elenco e Tempo', async () => {
    const d = demo(), b = html(await pageOf(d), d.state)
    expect(b).toMatch(/aria-label="storefront, [^"]*in coda/)
    for (const x of [t.lavoriForYouExpl, t.lavoriViewList, t.lavoriViewTime]) expect(b).not.toContain(x)
  })
  it('i tre segni nella vista di sessione: in verifica, fermo, stanotte', async () => {
    const d = demo(), page = async (s: string) => JSON.parse((await d.send(newCmd('works', s, s))).text) as WorksPage
    const see = async (s: string, over: object = {}) => render(LavoriAree, { props: { page: await page(s), now: NOW, onFile: () => {}, onAll: () => {}, onChat: null, ...over } }).body
    expect(await see('payments-api')).toContain(t.worksChecking('').trim())
    const still = await see('blog', { still: true })
    expect(still).toContain(t.worksStill('').trim()); expect(still).not.toContain('lavori-ora')
    expect(await see('blog')).toContain('lavori-ora')
    expect(await see('storefront', { asked: 'Catalogo' })).toContain(t.worksTonight)
  })
})

// Prima di togliere «Per te» dalla pagina: ogni sua voce si vede nella home, sul telefono e nelle colonne del PC. Gli ok e quello che aspetta senza
// una sessione aperta stanno in Lavori (gli ok in cima, il resto in «Più tardi», che si apre), le voci di una sessione aperta nella sua scheda.
describe('app-lavori-insieme-28-12: ogni voce di «Per te» sta nella home', () => {
  const zone = Intl.DateTimeFormat().resolvedOptions().timeZone
  const cards = async (st: State, d: DemoTransport) => forYou(st, JSON.parse((await d.send(newCmd('agenda', null))).text), NOW, ymd(NOW, zone))
  beforeEach(() => vi.stubGlobal('localStorage', { getItem: (k: string) => (k === 'home-sections-3' ? '{"lavori":true}' : k.startsWith('home-') ? '1' : null), setItem: () => {} }))
  afterEach(() => vi.unstubAllGlobals())
  it.each([['telefono', null], ['colonne del PC', 'work']] as const)('%s: gli ok in Lavori, il resto in «Più tardi»', async (_n, part) => {
    const d = demo(), st = { ...d.state, sessions: [], home_order: JSON.parse(encode(decode(null).map(c => ({ ...c, open: true })), null)!) } as unknown as State, fy = await cards(st, d)
    const later = [...fy.outside, ...fy.claude]
    expect(fy.ok.length).toBeGreaterThan(0); expect(later.length).toBeGreaterThan(0)
    const agenda = JSON.parse((await d.send(newCmd('agenda', null))).text)
    const b = render(Home, { props: { st, now: NOW, agenda, part, selected: [], onPick: () => {}, onAnswer: () => {}, onStep: () => {} } as never }).body
    for (const r of fy.ok) expect(b, r.title).toContain(shortTitle(r.title, r.agenda?.short ?? r.commitment?.short))
    expect(b).toContain(t.lavoriLater(later.length))
  })
  it('con le sessioni aperte nessuna voce resta fuori: o nella scheda della sua sessione o in Lavori', async () => {
    const d = demo(), st = d.state, fy = await cards(st, d), p = place(fy, new Set(st.sessions.map(s => s.name)))
    const shown = [...p.loose.ok, ...p.loose.outside, ...p.loose.claude, ...[...p.inCards.values()].flat()]
    expect(new Set(shown)).toEqual(new Set([...fy.ok, ...fy.outside, ...fy.claude]))
    expect(readFileSync(new URL('./Home.svelte', import.meta.url), 'utf8')).toMatch(/\{#each mine as w/)
  })
})
