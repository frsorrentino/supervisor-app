import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import { DemoTransport } from './demoTransport'
import SessionDetails from './SessionDetails.svelte'

// app-dettagli-ordine-22-12 (Franz 22/12 12:07): toccando «5h 20% 48%» in alto a destra, in cima modello, quota e contesto, poi tutto il resto.
describe('Dettagli della sessione', () => {
  const st = new DemoTransport().state
  // admin-panel nella demo ha tutto: sottoagenti, scambi con la master, obiettivo.
  const s = st.sessions.find((x) => x.name === 'admin-panel')!
  const tune = { label: 'Sonnet 5 · high', glyph: 'none' as const, permTitle: '', tunable: true, dot: false }
  const order = (over: Partial<typeof s> = {}) => {
    const { body } = render(SessionDetails, { props: { s: { ...s, ...over }, st, tune, onTune: () => {}, onUsage: () => {}, onHandoffs: async () => null } })
    return [...body.matchAll(/data-testid="(dettagli-modello|dettagli-quota|dettagli-contesto|agenti)"|class="(dn)[ "]/g)].map((m) => m[1] ?? m[2])
  }

  it('modello, quota e contesto in cima, poi le note, in fondo gli agenti', () => {
    expect(order()).toEqual(['dettagli-modello', 'dettagli-quota', 'dettagli-contesto', 'dn', 'dn', 'agenti'])
  })
  it('lo stesso con i soli scambi, senza sottoagenti', () => {
    expect(order({ subagents: null })).toEqual(['dettagli-modello', 'dettagli-quota', 'dettagli-contesto', 'dn', 'dn', 'agenti'])
  })
})
