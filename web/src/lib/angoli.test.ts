import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { ANGOLO, ANGOLO_CAMPO } from './angoli'
import { ANGOLO_PX } from './bordoMaster'
import { COLUMN_TOP, CORNER, READER_CORNER } from './masterSheet'

// app-angoli-uniformi-03-12: un token solo, uguale nel CSS, nel TS e nell'app (core Angoli.DP).
describe('Angoli uniformi', () => {
  it('il CSS, il TS e l\'app dicono lo stesso raggio', () => {
    const css = readFileSync(new URL('../v3.css', import.meta.url), 'utf8')
    expect(css).toMatch(new RegExp(`--angolo: ${ANGOLO}px;`))
    const kt = readFileSync(new URL('../../../core/src/main/kotlin/it/pixelbox/cmwatch/rules/Angoli.kt', import.meta.url), 'utf8')
    expect(kt).toMatch(new RegExp(`const val DP = ${ANGOLO}f`))
  })
  it('foglio della master, colonna e lettore hanno quel raggio', () => {
    expect([CORNER, COLUMN_TOP, READER_CORNER]).toEqual([ANGOLO, ANGOLO, ANGOLO])
  })
})

// app-campo-pillola-29-12 (Franz 29/12 13:23, «arrotondiamola in modo che abbia il bordo equidistante dal tasto di destra»): solo il campo.
// Le distanze nella pagina vera le misura scripts/campo-pillola.mjs.
describe('Il campo a pillola', () => {
  const css = readFileSync(new URL('../v3.css', import.meta.url), 'utf8')
  const campo = readFileSync(new URL('./Composer.svelte', import.meta.url), 'utf8')
  it('ha un raggio suo, metà della riga sola: il tasto da 40 più 8 di distanza', () => {
    expect(ANGOLO_CAMPO).toBe(40 / 2 + 8)
    expect(ANGOLO_PX).toBe(ANGOLO_CAMPO)
    expect(css).toMatch(new RegExp(`--angolo-campo: ${ANGOLO_CAMPO}px;`))
    const kt = readFileSync(new URL('../../../core/src/main/kotlin/it/pixelbox/cmwatch/rules/Angoli.kt', import.meta.url), 'utf8')
    expect(kt).toMatch(new RegExp(`const val CAMPO_DP = ${ANGOLO_CAMPO}f`))
  })
  it('lo usa il campo, e nessun altro', () => {
    expect(campo.match(/var\(--angolo-campo\)/g)).toHaveLength(1)
    expect(campo).toMatch(/\.field \{[^}]*border-radius: var\(--angolo-campo\)/)
    expect(css.match(/--angolo-campo/g)).toHaveLength(1)
  })
})
