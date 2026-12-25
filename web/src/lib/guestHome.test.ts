import { describe, expect, it } from 'vitest'
import fixture from '../../../contract/guest-sample.json'
import type { Guest, State } from './contract'
import { filterPratiche, guestBlock, perTe, pratiche } from './guestHome'

const state = fixture.state as unknown as State

describe("home dell'ospite (1.177)", () => {
  it('una riga per cartella, dalla più recente; la sessione aperta con la domanda', () => {
    const list = pratiche(state)
    expect(list.map(p => p.name)).toEqual(['recinzione-parco-02', 'collaudo-fontana', 'ledger-api'])
    expect(list[0]).toMatchObject({ kind: 'closed', session: null, path: '/home/user/workspaces/personali/pratiche/recinzione-parco-02' })
    const asking = list[2]
    expect(asking.kind).toBe('asking')
    expect(asking.session).toBe('ledger-api')
    expect(asking.line).toBe(state.sessions[0].question!.text)
  })

  it('una sessione della cartella sta nella riga del suo progetto, non in una riga sua', () => {
    const s = { ...state, sessions: [{ ...state.sessions[0], project: 'personali/pratiche/collaudo-fontana', state: 'busy', question: null, tool_note: 'scrive la relazione', since: 1797080000 }] } as State
    const list = pratiche(s)
    expect(list.map(p => p.name)).toEqual(['collaudo-fontana', 'recinzione-parco-02'])
    expect(list[0]).toMatchObject({ kind: 'working', session: 'ledger-api', line: 'scrive la relazione', at: 1797080000 })
  })

  it('«Per te» sono le sessioni aperte con una domanda', () => {
    expect(perTe(state).map(s => s.name)).toEqual(['ledger-api'])
  })

  it('la ricerca non guarda maiuscole e accenti', () => {
    const list = pratiche(state)
    expect(filterPratiche(list, 'COLLAUDO').map(p => p.name)).toEqual(['collaudo-fontana'])
    expect(filterPratiche(list, '  ').length).toBe(3)
    expect(filterPratiche([{ ...list[0], name: 'perizia-città' }], 'citta').length).toBe(1)
  })

  it('scaduto o al tetto con «si ferma»: bloccato', () => {
    const g = state.guest as Guest
    expect(guestBlock(g)).toBeNull()
    expect(guestBlock({ ...g, expired: true })).toBe('expired')
    expect(guestBlock({ ...g, usage: { ...g.usage, at_cap: true } })).toBe('at_cap')
    expect(guestBlock(null)).toBeNull()
  })
})
