import { describe, expect, it } from 'vitest'
import { at, CONFIRM_MS, EXIT_MS } from './rispostaScheda'

// app-feedback-scelte-05-12: il tasto scelto conferma per circa un secondo, poi la scheda esce animata. Come RispostaSchedaTest.kt.
describe('rispostaScheda', () => {
  it('la scelta conferma per circa un secondo, poi la scheda esce', () => {
    expect(at(0, 'choose', false)).toEqual({ alpha: 1, scale: 1, confirming: true })
    expect(at(1000, 'choose', false)?.confirming).toBe(true)
    const mid = at(CONFIRM_MS + 80, 'choose', false)!
    expect(mid.confirming).toBe(false)
    expect(mid.alpha).toBeGreaterThan(0.05); expect(mid.alpha).toBeLessThan(0.6)
    expect(mid.scale).toBeGreaterThan(0.96); expect(mid.scale).toBeLessThan(0.99)
    expect(at(CONFIRM_MS + EXIT_MS, 'choose', false)).toBeNull()
  })

  it('i tempi: la spunta e una uscita breve', () => expect([CONFIRM_MS, EXIT_MS]).toEqual([1100, 200]))

  it('Accetta e Parliamone confermano come una scelta', () => {
    expect(at(900, 'accept', false)?.confirming).toBe(true)
    expect(at(900, 'discuss', false)?.confirming).toBe(true)
  })

  it('Scarta esce subito, ma animata', () => {
    expect(at(0, 'never', false)?.confirming).toBe(false)
    expect(at(0, 'discard', false)?.confirming).toBe(false)
    expect(at(100, 'never', false)!.alpha).toBeLessThan(0.5)
    expect(at(200, 'never', false)).toBeNull()
  })

  it('col movimento ridotto la scheda va subito', () => expect(at(0, 'choose', true)).toBeNull())
})
