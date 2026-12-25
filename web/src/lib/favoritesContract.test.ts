import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { Favorite, State } from './contract'
import { canFav, favoritesOf, tapOf } from './favorites'

// Contratto 1.176 (app-preferiti-12-12): state.favorites e le op fav_add / fav_remove, sulla fixture del relay (supervisor 0.8.253)
// copiata intera. Gemello di FavoritesContractTest.kt.
const f = JSON.parse(readFileSync(new URL('../../../contract/favorites-sample.json', import.meta.url), 'utf8'))
const st = { v: 1, ts: 0, host: 'pc', sessions: [], quota: {}, projects: [], ops: f.ops, favorites: f.favorites as Favorite[] } as unknown as State

describe('contratto 1.176: favorites', () => {
  it('le op e le voci nell\'ordine del relay', () => {
    expect(f.ops).toEqual(['launch', 'project_new', 'fav_add', 'fav_remove'])
    expect(canFav(st)).toBe(true)
    expect(favoritesOf(st).map(x => x.name)).toEqual(['sito-esempio', 'pratiche-comune', 'vecchio-progetto'])
  })
  it('il gruppo coi figli dal più recente, la sparita, l\'aperta', () => {
    const [open, group, gone] = favoritesOf(st)
    expect(group.children?.map(c => c.name)).toEqual(['esproprio-via-roma', 'variante-lotto-2', 'recinzione-parco-07-26'])
    expect(tapOf(st, group)).toEqual({ kind: 'group' })
    expect(tapOf(st, gone)).toEqual({ kind: 'missing' })
    expect(tapOf(st, open)).toEqual({ kind: 'open', session: 'sito-esempio' })
    expect(tapOf(st, group.children![0])).toEqual({ kind: 'open', session: 'esproprio-via-roma' })
  })
})
