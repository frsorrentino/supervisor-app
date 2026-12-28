import { readFileSync } from 'node:fs'
import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import type { ResultsPage, WorksPage } from './contract'
import { DemoTransport } from './demoTransport'
import LavoriAree from './LavoriAree.svelte'
import { head, looks, mode, rows, tally, unseenArea, unseenWork } from './lavoriAree'
import { quanti } from './lavoriTesti'
import { newCmd } from './transport'
import { t } from './t'

// app-lavori-per-aree-27-12: la vista «Lavori» della sessione e i dati della demo nei tre casi (per aree, sotto i sei lavori, solo file).
const demo = () => new DemoTransport(() => 1_798_380_000)
async function read<T>(d: DemoTransport, op: 'works' | 'results' | 'transcript', session: string, arg: string): Promise<T> {
  const r = await d.send(newCmd(op, session, arg))
  expect(r.ok, r.text).toBe(true)
  return JSON.parse(r.text) as T
}
const works = (d: DemoTransport, s: string) => read<WorksPage>(d, 'works', s, s)
const html = (page: WorksPage, over: object = {}) => render(LavoriAree, { props: { page, now: 1_798_380_000, onFile: () => {}, onAll: () => {}, onChat: () => {}, ...over } }).body
const ids = (body: string, prefix: string) => [...body.matchAll(new RegExp(`data-testid="${prefix}([^"]+)"`, 'g'))].map(m => m[1])

describe('app-lavori-per-aree-27-12: i lavori della sessione', () => {
  it('la demo ha i tre casi, e i conteggi sono quelli dei lavori', async () => {
    const d = demo()
    expect(mode(await works(d, 'storefront'))).toBe('areas')
    expect(mode(await works(d, 'blog'))).toBe('flat')
    expect(mode(await works(d, 'pricing-page'))).toBe('files')
    expect(mode(await works(d, 'master'))).toBe('none')
    for (const s of ['storefront', 'blog', 'payments-api', 'admin-panel']) {
      const p = await works(d, s)
      expect(Object.values(p.counts).reduce((a, b) => a + b), s).toBe(p.works.length)
    }
  })
  it('`works_rev` c’è solo dove c’è qualcosa, e l’op è fra quelle del PC', () => {
    const st = demo().state
    expect(st.ops).toContain('works')
    expect(st.sessions.filter(s => s.works_rev).map(s => s.name).sort()).toEqual(['admin-panel', 'blog', 'payments-api', 'pricing-page', 'storefront'])
  })
  it('ogni file di un lavoro si apre dal suo id, anche se la pagina di tutte non lo porta', async () => {
    const d = demo(), p = await works(d, 'storefront')
    const all = p.works.flatMap(w => w.files ?? [])
    expect(all.length).toBeGreaterThan(0)
    for (const f of all) expect((await read<ResultsPage>(d, 'results', 'storefront', `id=${f.id}`)).groups[0].items.map(i => i.id)).toEqual([f.id])
    const mine = await read<ResultsPage>(d, 'results', 'storefront', 'session=storefront')
    expect(mine.groups.every(g => g.session === 'storefront')).toBe(true)
    expect(mine.groups.flatMap(g => g.items).length).toBe(p.files_total)
  })
  it('«Visto» toglie il puntino dal lavoro e cambia `works_rev`', async () => {
    const d = demo(), before = d.state.sessions.find(s => s.name === 'storefront')!.works_rev
    const at = async () => (await works(d, 'storefront')).works.find(w => w.id === 'demo-w08')!
    expect(unseenWork(await at())).toBe(true)
    await d.send(newCmd('result_seen', null, 'demo-r2'))
    expect(unseenWork(await at())).toBe(false)
    expect(d.state.sessions.find(s => s.name === 'storefront')!.works_rev).not.toBe(before)
  })
  it('«Apri in chat» va alla voce di quel momento', async () => {
    const d = demo(), w = (await works(d, 'storefront')).works.find(x => x.chat_at)!
    const p = await read<{ anchor: string; entries: { id: string; at?: number }[] }>(d, 'transcript', 'storefront', `50:at=${w.chat_at}`)
    expect(p.entries.some(e => e.id === p.anchor)).toBe(true)
  })

  // app-lavori-aspetto-27-12 (Franz 27/12 21:13, «Griglia»).
  const LIST = 'lavoro-(?!dett|file|chat|mini|attesa)'
  it('all’apertura le aree sono tutte chiuse, le vive prima e le finite in fondo', async () => {
    const p = await works(demo(), 'storefront'), b = html(p), l = looks(p)
    expect(ids(b, 'area-')).toEqual([...l.grid, ...l.rows])
    expect(ids(b, 'finita-')).toEqual(l.over)
    expect(ids(b, LIST)).toEqual([])
    expect(b).toContain(t.worksFiles)
    expect(b).toContain(t.worksTotal(p.counts.done, p.works.length))
  })
  it('in alto il lavoro in corso, poi il primo della fila e quanti altri', async () => {
    const p = await works(demo(), 'storefront'), b = html(p), h = head(p, 1)
    expect(b).toMatch(new RegExp(`data-testid="lavori-ora".*${h.now!.short}`, 's'))
    expect(b).toMatch(new RegExp(`data-testid="lavori-poi".*${h.next[0].short}.*${t.worksOthers(tally(p, null).queue - 1)}`, 's'))
    const none = html({ ...p, works: p.works.filter(w => w.state === 'done') })
    expect(none).not.toContain('lavori-ora'); expect(none).not.toContain('lavori-poi')
  })
  it('chi ascolta sente nome e conteggi; le fermate sono decorative', async () => {
    const p = await works(demo(), 'storefront'), b = html(p), a = p.areas![0].name
    expect(b).toContain(`aria-label="${[a, ...quanti(tally(p, a)), unseenArea(p, a) ? t.worksNew : ''].filter(Boolean).join(', ')}"`)
    expect(b).toMatch(/<span class="linea[^>]*aria-hidden="true"/)
  })
  it('l’area toccata nella lista è quella aperta; i vecchi stanno chiusi in una riga', async () => {
    const p = await works(demo(), 'storefront'), b = html(p, { asked: p.areas![0].name })
    expect(ids(b, LIST)).toEqual(rows(p, p.areas![0].name).works.map(w => w.id))
    expect(b).toContain(t.worksOlder(rows(p, p.areas![0].name).older, '').split(',')[0])
  })
  it('il lavoro della copertina non ripete la miniatura', () => {
    const w = (id: string) => ({ id, area: 'Vetrina', short: id, state: 'done', at: 1_798_370_000, files: [{ id: `${id}f`, kind: 'image' }] })
    const p: WorksPage = { at: 0, session: 's', counts: { done: 2, now: 0, queued: 1, waiting: 0, failed: 0 }, areas: [{ name: 'Vetrina', done: 2, now: 0, queued: 1, waiting: 0, failed: 0 }], works: [w('uno'), w('due'), { id: 'tre', area: 'Vetrina', short: 'tre', state: 'queued', place: 1 }] }
    expect(html(p).match(/class="co[ "]/g)?.length).toBe(1)
    expect(html(p, { asked: 'Vetrina' }).match(/class="co[ "]/g)?.length).toBe(2) // la copertina e la riga dell'altro lavoro
  })
  it('sotto i sei lavori lo stesso elenco, senza righe delle aree', async () => {
    const p = await works(demo(), 'blog'), b = html(p)
    expect(ids(b, 'area-')).toEqual([])
    expect(ids(b, 'lavoro-(?!dett|file|chat|mini|attesa)')).toEqual(p.works.map(w => w.id))
  })
  it('le istruzioni di chi aspetta te stanno nel dettaglio, la condizione di un’attesa esterna sotto il nome', async () => {
    const p = await works(demo(), 'blog'), w = p.works[0]
    const wait = (on: 'person' | 'external') => html({ ...p, works: [{ ...w, state: 'waiting', waits: { on, who: 'blog', until: null, text: '1) Apri il carrello. 2) Aggiungi un articolo.' } }] })
    expect(wait('person')).not.toContain('Apri il carrello'); expect(wait('person')).toContain(t.worksYou)
    expect(wait('external')).toContain('Apri il carrello')
  })
  it('risposta tagliata: il numero dei più vecchi viene dai conteggi, e la riga non finge di aprirli', async () => {
    const p = await works(demo(), 'blog'), done = p.works.filter(w => w.state === 'done').slice(0, 1)
    const body = html({ ...p, works: done, counts: { done: 41, now: 0, queued: 0, waiting: 0, failed: 0 }, more: true })
    expect(body).toMatch(/<button class="r older[^"]*still[^"]*"[^>]*disabled/)
    expect(body).toContain(t.worksOlder(40, null))
  })
  it('in nessun testo ci sono puntini di sospensione', async () => {
    const d = demo()
    for (const s of ['storefront', 'blog', 'payments-api', 'admin-panel']) expect(html(await works(d, s))).not.toContain('…')
  })
})

describe('app-lavori-immagini-27-12: le immagini dentro un lavoro', () => {
  const file = (id: string, kind: string, more: object = {}) => ({ id, kind, ...more })
  const page = (files: object[]): WorksPage => ({ at: 0, session: 'blog', counts: { done: 1, now: 0, queued: 0, waiting: 0, failed: 0 }, works: [{ id: 'w1', short: 'Copertina', text: 'La copertina nuova.', state: 'done', at: 1_798_370_000, files: files as never }] })
  const open = (files: object[]) => html(page(files), { run: async () => null, openWork: 'w1' })
  it('immagini, mockup e filmati sono caselle, i documenti tasti; la più recente per prima', () => {
    const b = open([file('a', 'image'), file('d', 'document'), file('v', 'video', { duration_s: 64.8 }), file('m', 'mockup')])
    expect(ids(b, 'lavoro-miniatura-')).toEqual(['m', 'v', 'a'])
    expect(ids(b, 'lavoro-file-')).toEqual(['d'])
    expect(b).toContain('1:05')
  })
  it('la casella ha il nome del tipo per chi non la vede, e il puntino se il file non è visto', () => {
    const b = open([file('a', 'image', { seen: true }), file('v', 'video', { duration_s: 12, seen: false })])
    expect(b).toMatch(new RegExp(`aria-label="${t.worksKind.video}, ${t.watchSeconds(12)}, ${t.worksNew}"`))
    expect(b).toMatch(new RegExp(`aria-label="${t.worksKind.image}"`))
    expect(b.match(/class="dot[^"]*"/g)?.length).toBe(2) // la riga e la casella
  })
  it('a lavoro chiuso non chiede niente al PC', () => {
    let asked = 0
    const b = html(page([file('a', 'image')]), { run: async () => { asked++; return null } })
    expect(ids(b, 'lavoro-miniatura-')).toEqual([]); expect(asked).toBe(0)
  })
})

describe('app-lavori-riquadro-master-28-12: nella barra della master le caselle stanno sul fondo del pannello', () => {
  it('nessuna classe della vista «Lavori» è fra quelle che la chat della master colora dovunque', async () => {
    const chat = readFileSync(new URL('./Chat.svelte', import.meta.url), 'utf8')
    const painted = new Set([...chat.matchAll(/\.chat\.master :global\(\.([a-z]+)/g)].map(m => m[1]))
    expect(painted).toContain('box')
    const body = html(await works(demo(), 'storefront'))
    const used = new Set([...body.matchAll(/class="([^"]*)"/g)].flatMap(m => m[1].split(/\s+/)))
    expect(ids(body, 'area-').length).toBeGreaterThan(1)
    expect([...used].filter(c => painted.has(c))).toEqual([])
  })
})
