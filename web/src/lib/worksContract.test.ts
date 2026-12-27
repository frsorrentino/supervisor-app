import { describe, expect, it } from 'vitest'
import f from '../../../contract/works-sample.json'
import type { WorksPage } from './contract'
import { mode, rows, tally } from './lavoriAree'

// Contratto 1.184 (app-lavori-per-aree-27-12): l'op `works` sull'esempio del relay, copiato intero in contract/works-sample.json.
const page = (k: 'with_areas' | 'under_six' | 'no_works') => f[k] as unknown as WorksPage

describe('contratto 1.184', () => {
  it('i tre casi del relay', () => expect((['with_areas', 'under_six', 'no_works'] as const).map(k => mode(page(k)))).toEqual(['areas', 'flat', 'files']))
  it('ogni lavoro cade in un’area che c’è, e i conti tornano', () => {
    const p = page('with_areas')
    for (const a of p.areas ?? []) expect(rows(p, a.name, true).works.length, a.name).toBe(tally(p, a.name).total)
    expect((p.areas ?? []).reduce((n, a) => n + tally(p, a.name).total, 0)).toBe(tally(p, null).total)
  })
})
