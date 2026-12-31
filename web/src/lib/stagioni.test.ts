// app-campo-stagioni-30-12 (Franz 30/12 12:53, «si riesce a fare identico o meglio?», 13:03 «procedi»; 20:40 i dettagli che si vedono da vicino):
// le regole del campo con le stagioni. Il disegno e il movimento li prova scripts/campo-stagioni.mjs in un browser.
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { gradi, Ingrandimento, leggiScelta, posto, prossima, salvaScelta, stagioneDi, SUOLO, vista } from './stagioni'
import { FORME, semina } from './stagioniCristalli'
import { caso } from './stagioniPenna'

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
  it('a pagina intera niente; a 1,5 le cose, a 3 i materiali, a 4 i segni minuscoli', () => {
    expect(gradi(1)).toEqual({ cose: 0, materia: 0, segni: 0, rami: 0 })
    expect(gradi(1.5)).toEqual({ cose: 1, materia: 0, segni: 0, rami: 0 })
    expect(gradi(3)).toEqual({ cose: 1, materia: 1, segni: 0, rami: 2 })
    expect(gradi(4)).toEqual({ cose: 1, materia: 1, segni: 1, rami: 2 })
  })
  it('i rami secondari dei cristalli a 2 volte, quelli minuti da 3', () => { expect([1.5, 2, 2.4, 3].map(z => gradi(z).rami)).toEqual([0, 1, 1, 2]) })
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

// app-stagioni-bozza-31-12 (Franz 31/12 09:43, «non è come nella bozza, mancano dettagli, alberi nevicata»): la scena intera anche in chat avviata.
describe('app-stagioni-bozza-31-12: quanto posto ha la scena', () => {
  it('in chat avviata è intera, con la conversazione alta almeno 360 px', () => {
    expect(posto({ vuota: false, libero: 500, foglio: false })).toEqual({ intera: true, basso: true, alto: 190 })
    expect(posto({ vuota: false, libero: 360, foglio: false }).intera).toBe(true)
    expect(posto({ vuota: false, libero: 359, foglio: false })).toEqual({ intera: false, basso: true, alto: 24 })
  })
  it('a chat vuota le basta meno, e le piante restano alte', () => {
    expect(posto({ vuota: true, libero: 240, foglio: false })).toEqual({ intera: true, basso: false, alto: 190 })
    expect(posto({ vuota: true, libero: 150, foglio: false }).intera).toBe(false)
  })
  it('allegati e citazioni stanno attaccati al campo: resta il bordo', () => { expect(posto({ vuota: false, libero: 900, foglio: false, attaccati: true })).toEqual({ intera: false, basso: true, alto: 24 }) })
  it('nel foglio della master, che scorre sopra la home, resta il bordo', () => { expect(posto({ vuota: false, libero: 900, foglio: true }).intera).toBe(false) })
  it('sopra il campo ci sono 70 px per alberi e casa', () => { expect(SUOLO).toBe(70) })
})

describe('app-stagioni-bozza-31-12: il tasto della stagione', () => {
  const dati = new Map<string, string>()
  const browser = () => vi.stubGlobal('localStorage', { getItem: (k: string) => dati.get(k) ?? null, setItem: (k: string, v: string) => void dati.set(k, v), removeItem: (k: string) => void dati.delete(k) })
  afterEach(() => { vi.unstubAllGlobals(); dati.clear() })
  it('un tocco passa alla stagione dopo, in giro', () => { expect((['inverno', 'primavera', 'estate', 'autunno'] as const).map(prossima)).toEqual(['primavera', 'estate', 'autunno', 'inverno']) })
  it('all\'inizio segue la data; la scelta resta nel browser e si toglie', () => {
    browser(); expect(leggiScelta()).toBeNull(); salvaScelta('estate'); expect(leggiScelta()).toBe('estate'); expect(dati.get('cm.stagione')).toBe('estate'); salvaScelta(null); expect(dati.has('cm.stagione')).toBe(false)
  })
  it('un valore che non è una stagione vale come la data', () => { browser(); dati.set('cm.stagione', 'boh'); expect(leggiScelta()).toBeNull() })
})

describe('app-stagioni-bozza-31-12: i cristalli', () => {
  for (const w of [340, 736, 1200]) it(`a ${w} px sono di sei forme, pochi grandi e molti piccoli, nessuno uguale al vicino, mai in fila`, () => {
    const c = semina(caso(29), w), d = (a: typeof c[0], b: typeof c[0]) => Math.hypot(a.x - b.x, (a.giu - b.giu) * 14)
    expect(FORME).toHaveLength(6); expect(new Set(c.map(q => q.tipo)).size).toBe(6); expect(c.length).toBeGreaterThan(w / 40)
    expect(Math.min(...c.map(q => q.l))).toBeGreaterThanOrEqual(1.5); expect(Math.max(...c.map(q => q.l))).toBeLessThanOrEqual(5); expect(Math.max(...c.map(q => q.l))).toBeGreaterThan(3)
    expect(c.filter(q => q.l < 3.1).length).toBeGreaterThan(c.filter(q => q.l > 3.1).length * 2)
    for (const q of c) { const v = c.filter(o => o !== q).sort((a, b) => d(q, a) - d(q, b))[0]; if (d(q, v) < 20) expect(v.tipo).not.toBe(q.tipo) }
    const g = c.map(q => q.giu), m = g.reduce((a, b) => a + b, 0) / g.length; expect(Math.sqrt(g.reduce((a, b) => a + (b - m) ** 2, 0) / g.length)).toBeGreaterThan(.12)
    expect(c.some(q => q.sepolto)).toBe(true)
  })
  it('lasciano libero il posto di casetta, pupazzo, lepre e slitta', () => {
    const posti: [number, number][] = [[100, 7], [240, 8], [400, 7], [610, 5]], c = semina(caso(29), 736, 1, posti)
    expect(semina(caso(29), 736).some(q => posti.some(([x, m]) => Math.abs(q.x - x) < m + q.l))).toBe(true)
    expect(c.filter(q => posti.some(([x, m]) => Math.abs(q.x - x) < m + q.l))).toEqual([]); expect(c.length).toBeGreaterThan(18)
  })
})

describe('il codice delle scene arriva dopo la pagina', () => {
  it('nessun file dell\'app lo importa in modo diretto', () => {
    for (const f of ['lib/Composer.svelte', 'lib/Chat.svelte', 'lib/Settings.svelte', 'lib/stagioni.ts', 'lib/stagioneCampo.ts', 'App.svelte'])
      expect(readFileSync(join(__dirname, '..', f), 'utf8'), f).not.toMatch(/^\s*import (?!type)[^\n]*stagioni(Motore|Scene|Cristalli|Dettagli|Penna|Testo)/m)
    expect(readFileSync(join(__dirname, 'stagioneCampo.ts'), 'utf8')).toMatch(/import\('\.\/stagioniMotore'\)/)
  })
})
