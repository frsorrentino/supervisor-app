// app-campo-stagioni-30-12 (Franz 30/12 12:53, «si riesce a fare identico o meglio?», 13:03 «procedi»; 20:40 i dettagli che si vedono da vicino):
// le regole del campo con le stagioni. Il disegno e il movimento li prova scripts/campo-stagioni.mjs in un browser.
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { describe, expect, it } from 'vitest'
import { dettaglio, Ingrandimento, posto, stagioneDi, vista } from './stagioni'

const giorno = (m: number, g = 15) => stagioneDi(new Date(2026, m - 1, g))

describe('la stagione la dice la data', () => {
  it('tre mesi per una, dal primo giorno all\'ultimo', () => {
    expect([12, 1, 2].map(m => giorno(m))).toEqual(['inverno', 'inverno', 'inverno'])
    expect([3, 4, 5].map(m => giorno(m))).toEqual(['primavera', 'primavera', 'primavera'])
    expect([6, 7, 8].map(m => giorno(m))).toEqual(['estate', 'estate', 'estate'])
    expect([9, 10, 11].map(m => giorno(m))).toEqual(['autunno', 'autunno', 'autunno'])
    expect([giorno(2, 28), giorno(3, 1), giorno(11, 30), giorno(12, 1)]).toEqual(['inverno', 'primavera', 'autunno', 'inverno'])
  })
})

describe('i dettagli da vicino', () => {
  it('sotto 1,5 volte niente, da 3 in su tutti, in mezzo crescono', () => {
    expect([1, 1.25, 1.5].map(dettaglio)).toEqual([0, 0, 0])
    expect([3, 4, 5].map(dettaglio)).toEqual([1, 1, 1])
    const m = [1.6, 2, 2.5, 2.9].map(dettaglio)
    expect(m.every((x, i) => x > (m[i - 1] ?? 0) && x < 1)).toBe(true)
  })
  it('lo zoom della pagina conta, uno schermo diverso no', () => {
    const z = new Ingrandimento(1.5, 1200)
    expect(z.di(1.5, 1200, 1)).toBe(1)
    expect(z.di(1.5, 1200, 2.5)).toBe(2.5)          // due dita
    expect(z.di(3, 600, 1)).toBeCloseTo(2)          // Ctrl +: più punti per pixel e finestra più stretta
    expect(z.di(1.5, 1200, 1)).toBeCloseTo(1)       // Ctrl 0
    expect(z.di(3, 1200, 1)).toBeCloseTo(1)         // la finestra passa su uno schermo più fitto: stessa larghezza
    expect(z.di(6, 600, 1)).toBeCloseTo(2)
  })
})

describe('si disegna solo la parte che si vede, alla sua risoluzione', () => {
  const scena = { x: 20, y: 400, w: 800, h: 260 }
  it('a pagina intera la scena è intera', () => {
    expect(vista(scena, { x: 0, y: 0, w: 1000, h: 700, scala: 1 }, 2)).toEqual({ x: 0, y: 0, w: 800, h: 260, k: 2 })
  })
  it('ingrandita, la parte in vista è coperta e i punti non crescono con lo zoom', () => {
    const punti: number[] = []
    for (const scala of [2, 3, 5]) {
      const f = { x: 300, y: 450, w: 1000 / scala, h: 700 / scala, scala }
      const v = vista(scena, f, 2)
      expect(v.k).toBeCloseTo(2 * scala)
      expect(v.x).toBeLessThanOrEqual(f.x - scena.x); expect(v.y).toBeLessThanOrEqual(f.y - scena.y)
      expect(v.x + v.w).toBeGreaterThanOrEqual(Math.min(scena.w, f.x + f.w - scena.x))
      expect(v.y + v.h).toBeGreaterThanOrEqual(Math.min(scena.h, f.y + f.h - scena.y))
      punti.push(v.w * v.k * v.h * v.k)
    }
    expect(Math.max(...punti)).toBeLessThan(1000 * 700 * 4 * 1.4)
  })
  it('fuori dalla vista non c\'è niente da disegnare', () => {
    expect(vista(scena, { x: 0, y: 0, w: 200, h: 140, scala: 5 }, 2)).toMatchObject({ w: 0, h: 0 })
  })
})

describe('quanto posto ha la scena', () => {
  it('a chat vuota è intera, se sopra il campo c\'è la conversazione e basta spazio', () => {
    expect(posto({ vuota: true, sopra: 8, libero: 500, vicino: false })).toEqual({ intera: true, alto: 190 })
    expect(posto({ vuota: true, sopra: 8, libero: 150, vicino: false }).intera).toBe(false)
    expect(posto({ vuota: true, sopra: 60, libero: 500, vicino: false }).intera).toBe(false)
  })
  it('in corso è solo il bordo, e più basso quando sopra il campo c\'è altro', () => {
    expect(posto({ vuota: false, sopra: 8, libero: 500, vicino: false })).toEqual({ intera: false, alto: 24 })
    expect(posto({ vuota: false, sopra: 60, libero: 500, vicino: false })).toEqual({ intera: false, alto: 9 })
    expect(posto({ vuota: false, sopra: 8, libero: 500, vicino: true })).toEqual({ intera: false, alto: 9 })
  })
})

describe('il codice delle scene arriva dopo la pagina', () => {
  it('nessun file dell\'app lo importa in modo diretto', () => {
    for (const f of ['lib/Composer.svelte', 'lib/Chat.svelte', 'lib/Settings.svelte', 'lib/stagioni.ts', 'lib/stagioneCampo.ts', 'App.svelte'])
      expect(readFileSync(join(__dirname, '..', f), 'utf8'), f).not.toMatch(/^\s*import (?!type)[^\n]*stagioni(Motore|Scene)/m)
    expect(readFileSync(join(__dirname, 'stagioneCampo.ts'), 'utf8')).toMatch(/import\('\.\/stagioniMotore'\)/)
  })
})
