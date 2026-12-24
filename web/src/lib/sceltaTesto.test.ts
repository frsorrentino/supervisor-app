import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { contrast } from './statusBar'
import { liveDoing, ownText, saysStep, urlAt, urlOf } from './sceltaTesto'

// Gli stessi casi di SceltaTestoTest.kt.
const c = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/scelta-testo-cases.json', import.meta.url), 'utf8'))

describe('Apri: l\'indirizzo toccato dalla selezione (app-apri-url-selezione-22-12)', () => {
  for (const x of c.at) it(x.name, () => { const i = x.text.indexOf(x.sel); expect(urlAt(x.text, i, i + x.sel.length)).toBe(x.out) })
  for (const x of c.of) it(x.name, () => {
    // `near`: quale delle occorrenze sta sotto la selezione.
    let n = 0
    expect(urlOf(x.sel, x.blocks, () => Math.abs(n++ - x.near))).toBe(x.out)
  })
})
describe('la riga di stato dice la descrizione (app-passi-leggibili-22-12)', () => {
  for (const x of c.doing) it(x.name, () => expect(liveDoing(x, x.last)).toEqual(x.out))
})
describe('la riga di stato non ripete il passo che si vede (app-riga-viva-ripetuta-24-12)', () => {
  for (const x of c.says) it(x.name, () => expect(saysStep(liveDoing(x, x.last), x.last)).toBe(x.out))
})
describe('il play dei miei messaggi legge solo il testo mio (app-play-miei-messaggi-22-12)', () => {
  for (const x of c.mine) it(x.name, () => expect(ownText(x.text)).toBe(x.out))
})

const css = readFileSync(new URL('./Feed.svelte', import.meta.url), 'utf8').split('<style>')[1]
const rule = (sel: string) => css.split('\n').filter(l => l.trimStart().startsWith(sel + ' {')).join('\n')
describe('i passi si leggono (app-passi-leggibili-22-12)', () => {
  it('la descrizione va a capo, tre righe al più, senza puntini e a colore pieno', () => {
    const r = rule('.tc .ta')
    expect(r).not.toMatch(/nowrap|ellipsis/)
    expect(r).toMatch(/max-height: 63px/); expect(r).toMatch(/line-height: 21px/); expect(r).toMatch(/color: var\(--tx\)/)
  })
  it('testata del lavoro, tempi e riga di stato fuori dal grigio più chiaro', () => {
    for (const s of ['.zh', '.tmr', '.autoh', '.live']) expect(rule(s), s).not.toMatch(/--tx3/)
  })
  it('contrasti: descrizione oltre 7:1, comandi e percorsi oltre 4,5:1, nei due temi', () => {
    for (const [tile, tx, tx2] of [['#0B0B0B', '#EEEEEE', '#9B9B9B'], ['#FFFFFF', '#141414', '#5B5B5B']]) {
      expect(contrast(tx, tile)).toBeGreaterThan(7); expect(contrast(tx2, tile)).toBeGreaterThan(4.5)
    }
  })
})
