import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { locked, mode, target } from './composer'
import type { Session } from './contract'
import { incoming } from './shareLimits'

// app-note-supervisor-01-01: dove va il testo scritto quando c'è una domanda, e un file di 0 byte. Gli stessi casi di CampoFileTest in Kotlin.
const read = (n: string) => JSON.parse(readFileSync(new URL(`../../../core/src/test/resources/${n}`, import.meta.url), 'utf8'))
type Campo = { caso: string; stato: string; domanda: object | null; testo: string; atteso: string | null }
const campo = read('campo-cases.json') as Campo[]
const file = read('file-cases.json') as { caso: string; mime: string | null; byte: number; atteso: string }[]
const ses = (c: Campo) => ({ name: 'prova', state: c.stato, question: c.domanda && { options: [{ n: 1, label: 'Sì' }, { n: 2, label: 'No' }], ...c.domanda } }) as unknown as Session

describe('il testo a una domanda', () => {
  it.each(campo)('$caso', c => expect(target(ses(c), c.testo)).toBe(c.atteso))
  it.each(campo.filter(c => c.testo.trim()))('Invia è spento solo se il testo non ha dove andare: $caso', c => {
    expect(mode(ses(c), c.testo, ['interrupt']) === 'none').toBe(c.atteso === null)
    expect(locked(ses(c))).toBe(c.atteso === null)
  })
  it('«@nome testo» dalla master va altrove: la domanda non lo ferma', () =>
    expect(mode(ses(campo.find(c => c.atteso === null)!), '@blog ciao', null, true)).toBe('send_tonal'))
})

describe('un file di 0 byte', () => {
  it.each(file)('$caso', c => expect(incoming(c.mime, c.byte, { max_bytes: 1 << 20, any: true })).toBe(c.atteso))
  it('vuoto viene prima anche di un relay che non prende altri file', () => expect(incoming('application/pdf', 0, null)).toBe('empty'))
})
