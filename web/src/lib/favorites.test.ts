import { describe, expect, it } from 'vitest'
import type { Favorite, Session, State } from './contract'
import { canFav, favMenuOf, favoritesOf, filterChildren, isFav, parentOffer, sameFolder, sessionPath, tapOf } from './favorites'
import fixture from './favorites.fixture.json'

// app-preferiti-12-12: le regole dei preferiti, gemelle di FavoritesTest.kt; la fixture è quella provvisoria con la forma concordata col relay 1.176.
const W = '/home/franz/Desktop/workspaces'
const favs = fixture.favorites as Favorite[]
const sess = (name: string, project: string, state: Session['state'], since = 0) => ({ id: name, name, account: 'personale', project, state, since }) as Session
const st = (over: Partial<State> = {}): State => ({
  v: 1, ts: 0, host: 'yoga', sessions: [], quota: {}, projects: [], night: {} as State['night'], recap: {} as State['recap'],
  ops: ['launch', 'reopen', 'fav_add', 'fav_remove'], favorites: favs, project_parents: [`${W}/personali/`, `${W}/pixelfarm/`], ...over,
})

describe('quali preferiti ci sono', () => {
  it('senza fav_add fra le op niente preferiti; con fav_add e senza il campo, elenco vuoto (absentFieldMeansEmpty)', () => {
    expect(canFav(st({ ops: ['launch'] }))).toBe(false)
    expect(favoritesOf(st({ ops: ['launch'] }))).toEqual([])
    expect(canFav(st({ favorites: undefined }))).toBe(true)
    expect(favoritesOf(st({ favorites: undefined }))).toEqual([])
    expect(favoritesOf(st()).map(f => f.name)).toEqual(['supervisor-app', 'pratiche-demo', 'tema-plasma', 'vecchio'])
  })
  it('isFav guarda il percorso', () => {
    expect(isFav(st(), `${W}/personali/tema-plasma`)).toBe(true)
    expect(isFav(st(), `${W}/personali/altro`)).toBe(false)
  })
})

describe('cosa fa il tocco', () => {
  it('una voce aperta entra nella sua sessione (tapOpen)', () => {
    expect(tapOf(st(), favs[0])).toEqual({ kind: 'open', session: 'supervisor-app' })
  })
  it('una chiusa riprende la sessione chiusa più recente sulla stessa cartella (tapReopenLatestGone)', () => {
    const s = st({ sessions: [sess('tema-plasma', 'personali/tema-plasma', 'gone', 100), sess('tema-plasma-2', 'personali/tema-plasma', 'gone', 300)] })
    expect(tapOf(s, favs[2])).toEqual({ kind: 'reopen', session: 'tema-plasma-2' })
  })
  it('una sessione chiusa di un\'altra cartella non conta (reopenOnlySameFolder)', () => {
    const f = { path: `${W}/personali/a-b`, name: 'a-b', group: false, open: false } as Favorite
    const s = st({ sessions: [sess('b', 'b', 'gone', 100)] })
    expect(tapOf(s, f)).toEqual({ kind: 'launch', path: `${W}/personali/a-b`, name: 'a-b' })
    expect(sameFolder(`${W}/personali/a-b`, 'personali/a-b')).toBe(true)
    expect(sameFolder(`${W}/personali/a-b`, 'b')).toBe(false)
  })
  it('senza reopen fra le op lancia (tapLaunchWithoutReopenOp)', () => {
    const s = st({ ops: ['launch', 'fav_add'], sessions: [sess('tema-plasma', 'personali/tema-plasma', 'gone', 100)] })
    expect(tapOf(s, favs[2])).toEqual({ kind: 'launch', path: `${W}/personali/tema-plasma`, name: 'tema-plasma' })
  })
  it('un gruppo apre sempre il foglio, anche aperto (groupAlwaysGroup)', () => {
    expect(tapOf(st(), favs[1])).toEqual({ kind: 'group' })
    expect(tapOf(st(), { ...favs[1], open: true, session: 'pratiche-demo' })).toEqual({ kind: 'group' })
  })
  it('una cartella sparita non si lancia (missingNotLaunchable)', () => {
    expect(tapOf(st(), favs[3])).toEqual({ kind: 'missing' })
  })
  it('un figlio del gruppo si comporta come una voce', () => {
    const kids = favs[1].children!
    expect(tapOf(st(), kids[0])).toEqual({ kind: 'open', session: 'accordo-lotto-7' })
    expect(tapOf(st(), kids[2])).toEqual({ kind: 'launch', path: `${W}/personali/pratiche-demo/vivaio`, name: 'vivaio' })
  })
})

describe('il foglio del gruppo', () => {
  it('la ricerca non guarda le maiuscole e tiene l\'ordine (childrenFilterKeepsOrder)', () => {
    const kids = [{ name: 'vivaio' }, { name: 'accordo-lotto-7' }, { name: 'parere-acc' }].map(k => ({ ...k, path: `/x/${k.name}`, open: false }))
    expect(filterChildren(kids, 'ACC').map(k => k.name)).toEqual(['accordo-lotto-7', 'parere-acc'])
    expect(filterChildren(kids, '  ')).toEqual(kids)
  })
})

describe('il menu della sessione', () => {
  it('la cartella madre come gruppo, non le radici (parentOfferSkipsRoots)', () => {
    const s = st({ favorites: [] })
    expect(parentOffer(s, `${W}/personali/tema-plasma`)).toBeNull()
    expect(parentOffer(s, `${W}/personali/pratiche-demo/vivaio`)).toBe(`${W}/personali/pratiche-demo`)
    expect(parentOffer(s, `${W}/personali`)).toBeNull()
  })
  it('niente madre se è già un gruppo preferito (parentOfferNullWhenAlreadyGroup)', () => {
    expect(parentOffer(st(), `${W}/personali/pratiche-demo/vivaio`)).toBeNull()
  })
  it('il percorso di una sessione viene dai progetti o dai preferiti', () => {
    const s = st({ projects: [{ path: `${W}/personali/tema-plasma`, name: 'tema-plasma', account: 'personale' }] })
    expect(sessionPath(s, sess('tema-plasma', 'personali/tema-plasma', 'idle'))).toBe(`${W}/personali/tema-plasma`)
    expect(sessionPath(s, sess('vivaio', 'personali/pratiche-demo/vivaio', 'idle'))).toBe(`${W}/personali/pratiche-demo/vivaio`)
    expect(sessionPath(s, sess('x', 'altrove/sconosciuta', 'idle'))).toBeNull()
  })
  it('coi progetti tagliati dallo stato il percorso viene dalle cartelle madri (app-preferiti-elenco-28-12)', () => {
    const s = st({ projects: [], favorites: [] })
    expect(sessionPath(s, sess('vivaio', 'personali/pratiche-nuove/vivaio', 'idle'))).toBe(`${W}/personali/pratiche-nuove/vivaio`)
    expect(favMenuOf(s, sess('vivaio', 'personali/pratiche-nuove/vivaio', 'idle'))).toEqual({ path: `${W}/personali/pratiche-nuove/vivaio`, name: 'vivaio', on: false, parent: `${W}/personali/pratiche-nuove`, parentName: 'pratiche-nuove' })
    // Una madre di due livelli, e la radice stessa, che non è un progetto.
    const due = st({ projects: [], favorites: [], project_parents: ['/home/demo/spazi/lavoro/clienti'] })
    expect(sessionPath(due, sess('atlas', 'lavoro/clienti/atlas.example', 'idle'))).toBe('/home/demo/spazi/lavoro/clienti/atlas.example')
    expect(sessionPath(due, sess('master', 'spazi', 'idle'))).toBeNull()
    expect(sessionPath(due, sess('madre', 'lavoro/clienti', 'idle'))).toBeNull()
  })
})
