import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { ANGOLO } from './angoli'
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
  it('foglio della master, colonna, campo e lettore hanno quel raggio', () => {
    expect([CORNER, COLUMN_TOP, ANGOLO_PX, READER_CORNER]).toEqual([ANGOLO, ANGOLO, ANGOLO, ANGOLO])
  })
})
