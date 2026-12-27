import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import type { Work, WorksPage } from './contract'
import { clip, covers, dated, fileIcon, filesOf, firstOpen, head, looks, marks, mode, order, recent, rows, slots, stops, tally, unseenArea, unseenWork, when } from './lavoriAree'

// app-lavori-per-aree-27-12: gli stessi casi di LavoriAreeTest.kt.
const f = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/lavori-aree-cases.json', import.meta.url), 'utf8')) as Record<string, never> & {
  day: number; pages: Record<string, WorksPage>; mode: [string, string][]; head: { page: string; n: number; now: string | null; next: string[] }[]
  tally: { page: string; area: string | null; out: object }[]
  rows: { name: string; page: string; area: string | null; all: boolean; older: number; from: number | null; fold: boolean; ids: string[] }[]
  when: [string, string, string, number][]; unseen: { page: string; works: string[]; areas: string[] }
  icon: [string, string, string | null][]; first: [string, string | null, string | null][]; recent: [string, string[]][]
  files: { name: string; files: [string, string][]; all: boolean; pics: string[]; docs: string[]; more: number }[]; clip: [string, number | null, string | null][]
  stops: [[number, number, number, number, number], number, string][]; slots: [number, number, number][]; marks: [string, string, number[]][]; order: [number, number | null, number, number[]][]
  dated: [string, string | null, boolean][]; looks: { name: string; areas: Record<string, string[]>; grid: string[]; rows: string[]; over: string[] }[]; covers: { name: string; works: string[]; ids: string[] }[]
}
/** «done:image video» → un lavoro fatto con due file. */
const made = (x: string, i: number, area: string | null = null, pre = 'w'): Work => {
  const [state, kinds] = x.split(':')
  return { id: `${pre}${i}`, short: x, state: state as Work['state'], area, files: kinds.split(' ').filter(Boolean).map((kind, k) => ({ id: `${pre}${i}f${k}`, kind })) }
}
const work = (p: string, id: string) => f.pages[p].works.find(w => w.id === id)!

describe('lavori per aree (app-lavori-per-aree-27-12)', () => {
  it.each(f.mode)('%s si mostra come %s', (p, m) => expect(mode(f.pages[p])).toBe(m))
  it.each(f.head)('Ora e Poi: $page, $n', (c) => {
    const h = head(f.pages[c.page], c.n)
    expect([h.now?.id ?? null, h.next.map(w => w.id)]).toEqual([c.now, c.next])
  })
  it.each(f.tally)('conteggi: $page $area', (c) => expect(tally(f.pages[c.page], c.area)).toEqual(c.out))
  it.each(f.rows)('righe: $name', (c) => {
    const r = rows(f.pages[c.page], c.area, c.all)
    expect([r.older, r.from, r.fold, r.works.map(w => w.id)]).toEqual([c.older, c.from, c.fold, c.ids])
  })
  it.each(f.when)('quando: %s %s', (p, id, kind, value) => {
    expect(when(work(p, id), f.day)).toEqual({ kind, value })
  })
  it('il puntino di un file non visto sale sul lavoro e sull’area', () => {
    const p = f.pages[f.unseen.page]
    expect(p.works.filter(unseenWork).map(w => w.id)).toEqual(f.unseen.works)
    expect(p.areas!.filter(a => unseenArea(p, a.name)).map(a => a.name)).toEqual(f.unseen.areas)
  })
  it.each(f.icon)('icona del file: %s %s', (p, id, k) => expect(fileIcon(work(p, id))).toBe(k))
  // app-lavori-immagini-27-12 (Franz 27/12 20:09): dentro un lavoro le immagini si vedono, non sono tasti.
  it.each(f.files)('i file di un lavoro aperto: $name', (c) => {
    const w: Work = { id: 'w', short: 'w', state: 'done', files: c.files.map(([id, kind]) => ({ id, kind })) }
    const r = filesOf(w, c.all)
    expect([r.pics.map(x => x.id), r.docs.map(x => x.id), r.more]).toEqual([c.pics, c.docs, c.more])
  })
  it.each(f.clip)('la durata nell’angolo: %s %s', (kind, duration_s, out) => expect(clip({ id: 'x', kind, duration_s })).toBe(out))
  it.each(f.first)('area aperta all’inizio: %s, chiesta %s', (p, asked, out) => expect(firstOpen(f.pages[p], asked)).toBe(out))
  it.each(f.recent)('i tre più recenti: %s', (p, ids) => expect(recent(f.pages[p]).map(w => w.id)).toEqual(ids))
  // app-lavori-aspetto-27-12 (Franz 27/12 21:13, «Griglia»).
  it.each(f.dated)('la data %s è già in «%s»: %s', (d, text, out) => expect(dated(text, d)).toBe(out))
  it.each(f.stops)('fermate: %j in %i posti', ([done, failed, mine, now, queue], n, out) => expect(stops({ done, failed, mine, now, queue, total: 0 }, n)).toBe(out))
  it.each(f.slots)('posti: %i largo, passo %i', (w, step, n) => expect(slots(w, step)).toBe(n))
  it.each(f.marks)('da dove parte ogni fermata: %s → %s', (line, list, out) => expect(marks(line, [...list])).toEqual(out))
  it.each(f.order)('ordine della griglia: %i caselle, aperta %s, %i colonne', (n, open, cols, out) => expect(order(n, open, cols)).toEqual(out))
  it.each(f.looks)('griglia, righe, finite: $name', (c) => {
    const works = Object.entries(c.areas).flatMap(([a, l]) => l.map((x, i) => made(x, i, a, a)))
    const areas = Object.keys(c.areas).map(name => { const n = (s: string) => works.filter(w => w.area === name && w.state === s).length; return { name, done: n('done'), now: n('now'), queued: n('queued'), waiting: n('waiting'), failed: n('failed') } })
    expect(looks({ at: 0, session: 's', counts: { done: 0, now: 0, queued: 0, waiting: 0, failed: 0 }, areas, works })).toEqual({ grid: c.grid, rows: c.rows, over: c.over })
  })
  it.each(f.covers)('la copertina: $name', (c) => {
    const p: WorksPage = { at: 0, session: 's', counts: { done: 0, now: 0, queued: 0, waiting: 0, failed: 0 }, works: c.works.map((x, i) => made(x, i)) }
    expect(covers(p, null).map(x => x.file.id)).toEqual(c.ids)
  })
})
