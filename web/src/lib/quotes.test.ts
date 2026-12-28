import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { MAX, markdown, withQuote } from './quotes'

// Gli stessi casi di QuotesTest in Kotlin, dallo stesso file (app-citazione-trascrizione-07-11).
const file = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/quote-cases.json', import.meta.url), 'utf8')) as {
  max: number; cases: { name: string; quotes: string[]; reply: string; out: string }[]
}

describe('quotes', () => {
  it('same max as the app', () => expect(MAX).toBe(file.max))
  for (const c of file.cases) it(c.name, () => expect(markdown(c.quotes, c.reply)).toBe(c.out))
})

// app-cita-cursore-28-12 (Franz 28/12 15:45): dopo «Cita» e «Cita tutto» il cursore è già nel campo.
describe('app-cita-cursore-28-12: «Cita» porta al campo', () => {
  it('ogni pezzo aggiunto chiede il campo; un pezzo vuoto non aggiunge e non lo chiede', () => {
    let asked = 0
    const focus = () => { asked++ }
    const one = withQuote([], ' la suite è verde ', 60, 0, focus)
    expect(one).toEqual([{ id: 0, text: 'la suite è verde', at: 60 }]); expect(asked).toBe(1)
    const two = withQuote(one, 'manca la nota', null, 1, focus)
    expect(two.map(q => q.text)).toEqual(['la suite è verde', 'manca la nota']); expect(asked).toBe(2)
    expect(withQuote(two, '  \n ', 60, 2, focus)).toBe(two); expect(asked).toBe(2)
  })
})
