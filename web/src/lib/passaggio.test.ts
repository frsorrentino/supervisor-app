import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { chiesto, tempi } from './passaggio'

// app-cambio-sessione-30-12 (Franz 30/12 12:41: «in supervisor plasma vorrei una transizione più curata quando si passa da una sessione ad
// un'altra»): durate e verso. Il passaggio vero, fotogramma per fotogramma, lo prova scripts/cambio-sessione.mjs.
describe('il cambio di sessione nel pannello', () => {
  it('col clic la chat entra in 290 ms dalla parte in cui sta nell’elenco', () => {
    expect(tempi({ verso: 1, mosso: true })).toEqual({ via: 140, entra: 290, dopo: 60, y: 18, campo: 80 })
    expect(tempi({ verso: -1, mosso: true }).y).toBe(-18)
    expect(tempi({ verso: 0, mosso: true }).y).toBe(0)
  })
  it('con frecce, rotella e scorciatoie c’è solo una dissolvenza', () => {
    expect(tempi({ verso: 1, mosso: false })).toEqual({ via: 60, entra: 90, dopo: 0, y: 0, campo: 60 })
  })
  it('quello che arriva dal pannello si legge anche se manca o è scritto male', () => {
    expect(chiesto('blog', { verso: -1, mosso: true })).toEqual({ name: 'blog', verso: -1, mosso: true })
    expect(chiesto('blog', undefined)).toEqual({ name: 'blog', verso: 0, mosso: false })
    expect(chiesto(' blog ', { verso: 7, mosso: 'sì' })).toEqual({ name: 'blog', verso: 1, mosso: false })
    expect(chiesto('', { verso: 1 })).toBeNull()
    expect(chiesto(null, null)).toBeNull()
  })
  it('la pagina offre la funzione al pannello, e il campo aspetta la chat', () => {
    const app = readFileSync(new URL('../App.svelte', import.meta.url), 'utf8')
    expect(app).toContain('supervisorPassa')
    expect(app).toMatch(/waiting=\{waitsChat\(name\)\}/)
  })
})
