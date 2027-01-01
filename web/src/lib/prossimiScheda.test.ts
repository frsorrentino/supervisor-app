import { readFileSync } from 'node:fs'
import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import { box } from './composer'
import type { NextStep, Session, State } from './contract'
import { hero } from './masterHome'
import { parseSteps, rowOf, withCards } from './nextSteps'
import { okOf } from './queue'
import RigaAzioni from './RigaAzioni.svelte'
import { recapActions } from './recapActions'
import { detailOf } from './sessionDetail'

// app-prossimi-scheda-01-01: un Prossimo che nomina una scheda non mostra l'id, apre la scheda e sparisce quando si chiude. I casi sono gli
// stessi di NextStepsRowTest.kt.
type Caso = { caso: string; testo: string; alle: number; stato: { outcome_at: number; next_steps: NextStep[] } | null; riga: unknown }
const casi = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/prossimi-cases.json', import.meta.url), 'utf8')) as Caso[]
const A = 'w0123456789', B = 'wabcdef0123'
const s0 = { name: 'negozio', project: '/p/negozio', state: 'idle', since: 1, outcome: { short: 'x', full: 'x', at: 50 } } as unknown as Session

describe('la riga dei Prossimi', () => {
  for (const c of casi) it(c.caso, () => expect(rowOf(c.testo, c.alle, c.stato)).toEqual(c.riga))
  it("senza l'ora del messaggio vale il testo", () =>
    expect(rowOf('Fatto.\nProssimi: prova', null, { outcome_at: 9, next_steps: [] })).toEqual([{ text: 'prova', blocking: false, wid: null }]))
  it('lo stato senza voci le ha tutte chiuse', () => expect(rowOf(`Fatto.\nProssimi: ! Approva #${A}`, 5, { outcome_at: 9 })).toEqual([]))
  it("i 40 caratteri si contano senza l'id", () => {
    const x = 'x'.repeat(40)
    expect(rowOf(`Fatto.\nProssimi: ${x} #${A}`, 5, null)).toEqual([{ text: x, blocking: false, wid: A }])
    expect(rowOf(`Fatto.\nProssimi: ${x}y`, 5, { outcome_at: 9, next_steps: [{ text: `${x}y`, blocking: false }] })).toEqual([])
  })
})

describe('una voce con la scheda non si manda mai', () => {
  const steps: NextStep[] = [{ text: 'Approva', blocking: true, wid: A }, { text: 'Approva', blocking: true, wid: B }, { text: 'rilancia i test', blocking: false }]
  it('non è fra i consigli da mandare', () => {
    const p = parseSteps(`Fatto.\nProssimi: ! Approva #${A} · rilancia i test`)
    expect(p.steps).toEqual(['rilancia i test']); expect([...p.blocking]).toEqual([]); expect(p.text).toBe('Fatto.')
  })
  it('due schede con le stesse parole restano due, ognuna al suo posto', () => {
    const row = rowOf('', 5, { outcome_at: 9, next_steps: [steps[0], steps[2], steps[1]] })
    expect(withCards(row, ['rilancia i test']).map(x => x.wid ?? x.text)).toEqual([A, 'rilancia i test', B])
    expect(withCards(row, []).map(x => x.wid)).toEqual([A, B])
  })
  it('la stessa scheda due volte: una per parola, mai due tasti uguali', () =>
    expect(rowOf(`Fatto.\nProssimi: ! Approva #${A} · Approva #${A} · Scarta #${A}`, 5, null).map(x => x.text)).toEqual(['Approva', 'Scarta']))
  it("«Ok» non la manda", () => expect(okOf({ ...s0, turn_blocking: { text: 'Approva', at: 50 }, next_steps: steps } as Session)).toBeNull())
  it('la scheda della sessione non la dà come testo', () =>
    expect(detailOf({ ...s0, state: 'waiting', next_steps: steps } as Session, 'waiting', null).steps).toEqual(['rilancia i test']))
  it('le Azioni nemmeno', () =>
    expect(recapActions({ sessions: [{ ...s0, next_steps: steps }], recap: { items: [] } } as unknown as State).map(a => a.send)).toEqual(['rilancia i test']))
  it('il foglio della master la tiene a parte', () => {
    const h = hero([{ role: 'assistant', text: `Esito: pronto\nProssimi: ! Approva #${A} · prova`, at: 6 }], { ...s0, outcome: null } as Session)!
    expect(h.steps).toEqual(['prova']); expect(h.cards).toEqual([{ text: 'Approva', blocking: true, wid: A }])
  })
  it("il suggerito del terminale con l'id non si legge nel campo", () => {
    expect(box([], `Approva #${A}`, '', 4, true).field).toBeNull()
    expect(box(['prova'], `Approva #${A}`, '', 4, true)).toEqual({ field: null, rows: ['prova'] })
    expect(box([], 'Committa', '', 4, true).field).toBe('Committa')
  })
  it("sopra il campo due schede sono due tasti toccabili, senza id, anche con le stesse parole nel campo", () => {
    const actions = [{ text: 'Approva', blocking: true, wid: A }, { text: 'Approva', blocking: true, wid: B }, { text: 'prova', blocking: false, wid: null }]
    const b = render(RigaAzioni, { props: { actions, picked: new Set(['Approva', 'prova']), onPick: () => {}, onHandoff: () => {} } }).body
    const keys = b.match(/<button[^>]*>/g)!
    expect(keys.map(k => k.includes('disabled'))).toEqual([false, false, true])
    expect(b).not.toContain(A); expect(b).not.toContain(B)
  })
})
