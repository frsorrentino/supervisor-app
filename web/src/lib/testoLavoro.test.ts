import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { contrast } from './statusBar'

// app-testo-lavoro-leggibile-22-12 (Franz 22/12 17:34: il testo fra uno strumento e l'altro si legge meno del resto). Le frasi della
// sessione hanno corpo, interlinea e colore della risposta finale, a ogni larghezza.
const css = readFileSync(new URL('./Feed.svelte', import.meta.url), 'utf8').split('<style>')[1]
const rule = (sel: string) => css.split('\n').filter(l => l.trimStart().startsWith(sel + ' {')).join('\n')

describe('il testo del lavoro in corso', () => {
  it('prende corpo, interlinea e colore dalla risposta, senza valori suoi', () => {
    expect(rule('.saytext')).not.toMatch(/font-size|line-height|(^|[^-])color:/)
  })
  it('il contrasto oltre 7:1 nei due temi', () => {
    for (const [seam, tx] of [['#131313', '#EEEEEE'], ['#F7F7F7', '#141414']]) expect(contrast(tx, seam)).toBeGreaterThan(7)
  })
})
