import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { decodeState } from './contract'
import type { Session, State } from './contract'
import { mineOf, sessionMenu, unseenResults } from './sessionMenu'

// Un menu della sessione, lo stesso da home, chat e plancia (app-menu-sessione-03-11). Gli stessi casi di SessionMenuTest.kt.
const s = (x: Partial<Session> = {}): Session => ({ id: 'kb', name: 'kb', account: 'personal', project: 'p', state: 'idle', since: 0, link: '', handoff: null, ...x }) as Session
const st = (ss: Session[], x: Partial<State> = {}): State => ({ v: 1, ts: 0, host: 'pc', sessions: ss, ...x }) as State
const kinds = (m: { kind: string }[]) => m.map(i => i.kind)

describe('sessionMenu', () => {
  it('ogni voce al suo posto quando la sessione ha tutto', () => {
    const kb = s({ link: 'https://claude.ai/code/x', handoff: '/fable-director:handoff' })
    const m = sessionMenu(kb, st([kb, s({ name: 'master' })], { slash: ['clear'] }), { prove: 2, decidi: 1, guarda: 3, seguiti: 1 }, { changes: true, canExit: true })
    expect(kinds(m)).toEqual(['changes', 'prove', 'decidi', 'guarda', 'seguiti', 'follow', 'ask_master', 'open_in_claude', 'restart_clean', 'exit'])
    expect(m.filter(i => i.n != null).map(i => i.n)).toEqual([2, 1, 3, 1])
  })
  it('le voci vuote non compaiono', () => {
    const kb = s()
    expect(kinds(sessionMenu(kb, st([kb]), { prove: 0 }))).toEqual(['follow'])
  })
  it('la master non si fa controllare da sé, e senza master aperta la voce non c’è', () => {
    const m = s({ name: 'master' })
    expect(kinds(sessionMenu(m, st([m])))).toEqual(['follow'])
    expect(kinds(sessionMenu(s(), st([s(), s({ name: 'master', state: 'gone' })])))).toEqual(['follow'])
  })
  it('Riparti pulito vuole un comando di handoff e /clear', () => {
    const kb = s({ handoff: '/h' })
    expect(kinds(sessionMenu(kb, st([kb])))).not.toContain('restart_clean')
    expect(kinds(sessionMenu(s(), st([s()], { slash: ['clear'] })))).not.toContain('restart_clean')
    expect(kinds(sessionMenu(kb, st([kb], { slash: ['clear'] })))).toContain('restart_clean')
  })
  it('una sessione chiusa tiene le voci che funzionano ancora, ma non riparte e non si chiude', () => {
    const gone = s({ state: 'gone', link: 'https://claude.ai/code/x', handoff: '/h' })
    expect(kinds(sessionMenu(gone, st([gone], { slash: ['clear'] }), {}, { canExit: true }))).toEqual(['follow', 'open_in_claude'])
  })
  it('i risultati non visti contano solo quelli di questa sessione', () => {
    const item = (id: string, session: string, seen_at: number | null = null) => ({ id, session, title: '', kind: 'other', path: '', at: 0, version: 1, versions: 1, seen_at })
    const r = { n_unseen: 4, items: [item('1', 'kb'), item('2', 'kb', 5), item('3', 'web'), item('4', 'kb')] }
    expect(unseenResults(st([s()], { results: r } as Partial<State>), 'kb')).toBe(2)
    expect(unseenResults(st([s()]), 'kb')).toBe(0)
  })
  it('con il contratto 1.111 valgono i numeri del relay', () => {
    const idle = decodeState(readFileSync(new URL('../../../contract/state-2-idle.json', import.meta.url), 'utf8'))
    expect(mineOf(idle, 'atlas-shop')).toEqual({ prove: 2, decidi: 1, guarda: 3, seguiti: 1 })
    // Un'altra sessione senza tocca con un relay 1.111: niente, anche con un risultato non visto nello stato.
    const item = { id: 'r', session: 'web', title: '', kind: 'other', path: '', at: 0, version: 1, versions: 1, seen_at: null }
    const st = { ...idle, sessions: [...idle.sessions, s({ name: 'web' })], results: { n_unseen: 1, items: [item] } } as State
    expect(mineOf(st, 'web')).toEqual({})
    // Relay precedente: solo i non visti dello stato.
    expect(mineOf({ ...st, sessions: st.sessions.map(x => ({ ...x, tocca: undefined })) }, 'web')).toEqual({ guarda: 1 })
  })
})

// app-preferiti-12-12: «Aggiungi ai preferiti» (o «Togli») dopo Segui, e la cartella madre come gruppo; solo con fav_add fra le op.
describe('le voci dei preferiti', () => {
  const W = '/home/franz/Desktop/workspaces'
  const vivaio = s({ name: 'vivaio', project: 'personali/pratiche-demo/vivaio' })
  const base = { ops: ['fav_add', 'fav_remove'], project_parents: [`${W}/personali/`], projects: [{ path: `${W}/personali/pratiche-demo/vivaio`, name: 'vivaio', account: 'personale' }] }
  it('dopo Segui, con la madre come gruppo', () => {
    expect(kinds(sessionMenu(vivaio, st([vivaio], base)))).toEqual(['follow', 'fav', 'fav_parent'])
  })
  it('senza fav_add fra le op niente', () => {
    expect(kinds(sessionMenu(vivaio, st([vivaio], { ...base, ops: ['launch'] })))).toEqual(['follow'])
  })
  it('senza il percorso della sessione niente', () => {
    expect(kinds(sessionMenu(vivaio, st([vivaio], { ...base, projects: [], project_parents: [] })))).toEqual(['follow'])
  })
  // app-preferiti-elenco-28-12: il relay toglie i progetti dallo stato quando supera il tetto, e le voci sparivano.
  it('coi progetti tagliati dallo stato le voci restano', () => {
    expect(kinds(sessionMenu(vivaio, st([vivaio], { ...base, projects: [] })))).toEqual(['follow', 'fav', 'fav_parent'])
  })
  it('la madre non c\'è se è una cartella madre del PC o è già un gruppo', () => {
    const tp = s({ name: 'tema-plasma', project: 'personali/tema-plasma' })
    expect(kinds(sessionMenu(tp, st([tp], { ...base, projects: [{ path: `${W}/personali/tema-plasma`, name: 'tema-plasma', account: 'personale' }] })))).toEqual(['follow', 'fav'])
    const g = { ...base, favorites: [{ path: `${W}/personali/pratiche-demo`, name: 'pratiche-demo', group: true, open: false }] }
    expect(kinds(sessionMenu(vivaio, st([vivaio], g)))).toEqual(['follow', 'fav'])
  })
})
