import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import type { Work, WorksAll, WorksPage } from './contract'
import { entra, entraPrima, going, insieme, lungo, next, parole, past, posti, type Sessione } from './insieme'
import { segni } from './lavoriAree'

// app-lavori-insieme-28-12: gli stessi casi di InsiemeTest.kt.
const f = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/lavori-insieme-cases.json', import.meta.url), 'utf8')) as {
  day: number; now: number; page: WorksAll; state: Record<string, Sessione>; standby: string[]
  view: Record<'live' | 'rows' | 'busy' | 'rest' | 'still' | 'waits' | 'ready' | 'parked' | 'done', string[]> & { count: number; left: number }
  lines: { session: string; past: string; next: string; words: [string, number][] }[]
  going: [boolean, boolean, number | null, boolean][]; posti: [string, number, number[]][]; lungo: [string, number, number][]
  next_fit: [string, number, number, string][]; past_fit: [string, number, number, string][]
  signs: [string, string[], number[], boolean, string][]
}
const all = insieme(f.page, n => f.state[n] ?? null, new Set(f.standby), f.day)

describe('i lavori di tutte le sessioni insieme (app-lavori-insieme-28-12)', () => {
  it.each(['live', 'rows', 'busy', 'rest', 'still', 'waits', 'ready', 'parked'] as const)('le sessioni: %s', k => expect(all[k].map(r => r.name)).toEqual(f.view[k]))
  it('i fatti di oggi in ordine, quanti sono, quanti restano', () => expect([all.done.map(d => d.w.id), all.count, all.left]).toEqual([f.view.done, f.view.count, f.view.left]))
  it.each(f.lines)('la linea di $session', c => {
    const r = [...all.live, ...all.rest].find(x => x.name === c.session)!
    expect([past(r), next(r), parole(r).map(p => [p.k, p.n])]).toEqual([c.past, c.next, c.words])
  })
  it('un lavoro in corso è fermo se la sessione è chiusa o non si muove da mezz’ora', () => { for (const [open, busy, idle, out] of f.going) expect(going({ open, busy, idle, note: null }), `${open} ${busy} ${idle}`).toBe(out) })
  it.each(f.posti)('i posti di «%s» a passo %s', (l, gap, out) => expect(posti(l, gap)).toEqual(out))
  it.each(f.lungo)('quanto è lunga «%s»', (l, gap, out) => expect(lungo(l, gap)).toBe(out))
  it.each(f.next_fit)('quello che resta, «%s» in %s', (l, w, gap, out) => expect(entra(l, w, gap)).toBe(out))
  it.each(f.past_fit)('i fatti, «%s» in %s', (l, w, gap, out) => expect(entraPrima(l, w, gap)).toBe(out))
  it.each(f.signs)('i tre segni nella linea di un’area: %s', (line, states, checks, still, out) => {
    const works = states.map((state, i): Work => ({ id: `w${i}`, short: '', state, ...(checks.includes(i) ? { checking: 1 } : {}) }))
    expect(segni({ works } as WorksPage, null, line, still)).toBe(out)
  })
})
