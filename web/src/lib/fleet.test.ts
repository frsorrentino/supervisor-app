import { describe, expect, it } from 'vitest'
import { needsYou, shareFill, shareLabel } from './fleet'
import type { Session } from './contract'

// app-home-affectui-15-12: la card della flotta (affectUI agent-fleet) — quota della settimana della sessione e «Needs you».
const base = { id: 'x', name: 'x', account: 'personal', project: 'p', state: 'idle', since: 1 } as unknown as Session

describe('quota della sessione', () => {
  it('punti della settimana con la virgola, senza ,0', () => {
    expect(shareLabel(2.4)).toBe('2,4% sett')
    expect(shareLabel(13)).toBe('13% sett')
    expect(shareLabel(0)).toBe('0% sett')
  })
  it('senza dato (altro host, lettura non finita): niente etichetta', () => {
    expect(shareLabel(undefined)).toBeNull()
    expect(shareLabel(null)).toBeNull()
  })
  it('il pieno della barra sulla settimana dell\'account', () => {
    expect(shareFill(13.6, 38)).toBeCloseTo(0.358, 3)
    expect(shareFill(50, 38)).toBe(1)
    expect(shareFill(3, 0)).toBe(0)
    expect(shareFill(3, null)).toBe(0)
    expect(shareFill(null, 38)).toBe(0)
  })
})

describe('needsYou', () => {
  it('una domanda aperta o un needs_you', () => {
    expect(needsYou({ ...base, question: { id: 'q', text: 'ok?', asked_at: 10 } } as unknown as Session)).toBe(true)
    expect(needsYou({ ...base, needs_you: { reason: 'login', at: 10 } })).toBe(true)
    expect(needsYou(base)).toBe(false)
  })
})
