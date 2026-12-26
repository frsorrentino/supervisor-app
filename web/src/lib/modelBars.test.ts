import { describe, expect, it } from 'vitest'
import { barsOf, MODEL_BARS } from './modelBars'
import { world } from './demo'

// Le barre del Model Picker (Franz 16/12, opzione B): giudizio indicativo, il costo ancorato al listino; la tabella sta nell'app.
describe('barsOf', () => {
  it('i valori della tabella della master (16/12)', () => {
    expect(['claude-opus-5-5', 'claude-sonnet-5-5', 'claude-haiku-5-5', 'claude-fable-5-2'].map(id => { const b = barsOf(id)!; return [b.speed, b.quality, b.cost] }))
      .toEqual([[2, 5, 4], [4, 4, 2], [5, 3, 1], [3, 4, 5]])
  })
  it('il costo segue il listino: Fable 5.2 il più caro, Haiku il meno', () => {
    const cost = Object.fromEntries(Object.entries(MODEL_BARS).map(([k, v]) => [k, v.cost]))
    expect(Math.max(...Object.values(cost))).toBe(cost['claude-fable-5-2'])
    expect(Math.min(...Object.values(cost))).toBe(cost['claude-haiku-5-5'])
  })
  it('Fable 5.1, ancora offerto dal relay: costo 5 come 5.2, qualità un filo sotto', () => expect(barsOf('claude-fable-5-1')).toMatchObject({ speed: 3, quality: 3, cost: 5 }))
  // app-web-barre-modelli-26-12 (Franz 26/12): i due modelli arrivati il 22/12 nel menu non avevano barre.
  it('Opus 5.6 e Sonnet 5.6: costo dal listino, velocità e qualità a giudizio', () => {
    expect(['claude-opus-5-6', 'claude-opus-5-6[1m]', 'claude-sonnet-5-6'].map(id => { const b = barsOf(id); return b && [b.speed, b.quality, b.cost] }))
      .toEqual([[3, 5, 4], [3, 5, 4], [4, 4, 2]])
  })
  it('la demo offre i modelli di oggi, tutti con le barre, e le sue sessioni usano quelli', () => {
    const st = world(1_798_300_000).state
    const offered = st.choices!.models.map(m => m.id)
    expect(offered.map(id => id.split('[')[0])).toEqual(expect.arrayContaining(['claude-opus-5-6', 'claude-sonnet-5-6']))
    expect(offered.filter(id => !barsOf(id))).toEqual([])
    expect(st.sessions.map(s => s.model?.id).filter(id => id && !barsOf(id))).toEqual([])
    expect(st.sessions.map(s => s.model?.id).filter(id => /-(opus|sonnet)-5-5/.test(id ?? ''))).toEqual([])
  })
  it('la variante con la finestra lunga è lo stesso modello', () => expect(barsOf('claude-opus-5-5[1m]')).toEqual(barsOf('claude-opus-5-5')))
  it('un modello senza riga non ha barre, nemmeno uno vicino', () => {
    expect(barsOf('claude-opus-5')).toBeNull()
    expect(barsOf(null)).toBeNull()
  })
  it('valori da 1 a 5', () => {
    for (const b of Object.values(MODEL_BARS)) for (const x of [b.speed, b.quality, b.cost]) expect(x >= 1 && x <= 5 && Number.isInteger(x)).toBe(true)
  })
})
