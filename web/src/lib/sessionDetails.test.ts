import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import { DemoTransport } from './demoTransport'
import SessionDetails from './SessionDetails.svelte'

// app-dettagli-ordine-22-12 (Franz 22/12 12:07): toccando «5h 20% 48%» in alto a destra, in cima modello, quota e contesto, poi tutto il resto.
describe('Dettagli della sessione', () => {
  const st = new DemoTransport().state
  // admin-panel nella demo ha tutto: sottoagenti e obiettivo.
  const s = st.sessions.find((x) => x.name === 'admin-panel')!
  const tune = { label: 'Sonnet 5 · high', glyph: 'none' as const, permTitle: '', tunable: true, dot: false }
  const order = (over: Partial<typeof s> = {}) => {
    const { body } = render(SessionDetails, { props: { s: { ...s, ...over }, st, tune, onTune: () => {}, onUsage: () => {} } })
    return [...body.matchAll(/data-testid="(dettagli-modello|dettagli-quota|dettagli-contesto|agenti)"|class="(dn)[ "]/g)].map((m) => m[1] ?? m[2])
  }

  it('modello, quota e contesto in cima, poi le note, in fondo gli agenti', () => {
    expect(order()).toEqual(['dettagli-modello', 'dettagli-quota', 'dettagli-contesto', 'dn', 'dn', 'agenti'])
  })
  // app-togli-passaggi-31-12 (Franz 31/12 10:27: «toglierei i passaggi da qui, non sono utilizzati, e fanno troppo rumore»).
  it('app-togli-passaggi-31-12: senza sottoagenti i Dettagli finiscono con contesto e note, anche se la sessione ha scambi con le altre', () => {
    expect(order({ subagents: null, handoffs_n: 228 } as Partial<typeof s>)).toEqual(['dettagli-modello', 'dettagli-quota', 'dettagli-contesto', 'dn', 'dn'])
  })
  it('app-togli-passaggi-31-12: con sottoagenti ci sono Corsie e Albero, niente altro, e chi aveva scelto Passaggi trova le Corsie', () => {
    const had = Object.getOwnPropertyDescriptor(globalThis, 'localStorage')
    Object.defineProperty(globalThis, 'localStorage', { configurable: true, value: { getItem: (k: string) => (k === 'sessione-viste-agenti' ? 'handoffs' : null), setItem: () => {} } })
    try {
      const { body } = render(SessionDetails, { props: { s: { ...s, handoffs_n: 228 } as typeof s, st: { ...st, ops: [...(st.ops ?? []), 'handoffs'] }, tune, onTune: () => {}, onUsage: () => {}, onHandoffs: async () => null } as never })
      expect([...body.matchAll(/data-testid="(agenti-(?!contesto)[a-z-]+)"/g)].map((m) => m[1])).toEqual(['agenti-corsie', 'agenti-albero', 'agenti-vista-corsie'])
      expect(body).not.toMatch(/passagg/i)
    } finally { if (had) Object.defineProperty(globalThis, 'localStorage', had); else delete (globalThis as { localStorage?: unknown }).localStorage }
  })
})
