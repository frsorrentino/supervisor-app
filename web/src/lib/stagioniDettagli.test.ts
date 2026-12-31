// app-stagioni-bozza-31-12 (Franz 31/12 09:43, «mancano dettagli»): da vicino ogni stagione ha i suoi, anche in chat avviata. Le scene girano
// su un contesto 2D che conta i segni: un dettaglio che nessuno chiama, o che non lascia segni, qui manca. Come vengono si guarda nelle foto.
import { afterAll, beforeAll, describe, expect, it, vi } from 'vitest'
import { gradi, type Gradi, type Stagione } from './stagioni'

const conta = vi.hoisted(() => ({ segni: 0, cristalli: 0, visti: new Map<string, number>() }))
vi.mock('./stagioniCristalli', async originale => { const m = await originale<typeof import('./stagioniCristalli')>(); return { ...m, cristallo: (...a: Parameters<typeof m.cristallo>) => { conta.cristalli++; m.cristallo(...a) } } })
vi.mock('./stagioniDettagli', async originale => {
  const m = await originale<Record<string, (...a: unknown[]) => unknown>>()
  return Object.fromEntries(Object.entries(m).map(([nome, f]) => [nome, (...a: unknown[]) => { const da = conta.segni, r = f(...a); conta.visti.set(nome, Math.max(conta.visti.get(nome) ?? 0, conta.segni - da)); return r }]))
})
import { SCENE } from './stagioniScene'
import { FERMA, foglio } from './stagioniPenna'

const SEGNI = new Set(['fill', 'stroke', 'fillRect', 'fillText', 'strokeText', 'drawImage'])
const penna = (): CanvasRenderingContext2D => new Proxy({ globalAlpha: 1 } as Record<string | symbol, unknown>, {
  get: (o, k) => k in o ? o[k] : k === 'getContext' ? undefined : k === 'getTransform' ? () => ({ a: 1, b: 0, c: 0, d: 1, e: 0, f: 0 }) : (..._: unknown[]) => { if (SEGNI.has(String(k)) && (o.globalAlpha as number) > .01) conta.segni++; return String(k).startsWith('create') ? { addColorStop() {}, setTransform() {} } : k === 'measureText' ? { width: 1 } : undefined },
  set: (o, k, v) => { o[k] = v; return true },
}) as unknown as CanvasRenderingContext2D
beforeAll(() => {
  vi.stubGlobal('Path2D', class { constructor() { return new Proxy(this, { get: () => () => {} }) } }); vi.stubGlobal('DOMMatrix', class { constructor() { return new Proxy(this, { get: () => () => this }) } })
  vi.stubGlobal('document', { createElement: () => ({ width: 0, height: 0, getContext: (t: string) => (t === '2d' ? penna() : null), addEventListener() {} }) })
})
afterAll(() => vi.unstubAllGlobals())

function gira(s: Stagione, zoom: number, giorno: boolean, largo = 860, altro: Partial<Gradi> = {}): string[] {
  conta.visti.clear(); conta.segni = conta.cristalli = 0
  const scena = SCENE[s]({ w: largo, F: 56, R: 28, M: 24, T: 190, B: 24, intera: true, basso: true, giorno }), v = { x: -24, y: -190, w: largo + 48, h: 270, k: zoom, ...gradi(zoom), ...altro, coperto: () => 0, parole: { x0: 60, x1: 200 }, tasti: { sx: 50, dx: largo - 130 } }
  for (let t = 0; t < 12; t += .5) { for (let i = 0; i < 15; i++) scena.passo(1 / 30, t + i / 30); scena.disegna(penna(), t, v) }
  return [...conta.visti].filter(([, n]) => n > 0).map(([n]) => n).sort()
}

const DETTAGLI: Record<Stagione, string[]> = {
  inverno: ['aghi', 'casa', 'gufo', 'legna', 'lepre', 'luccichio', 'porta', 'pupazzo', 'slitta', 'zampette'],
  primavera: ['bruco', 'goccia', 'libellula', 'lumaca', 'nido'],
  estate: ['alga', 'barca', 'bottiglia', 'gabbiano', 'polpo', 'stella'],
  autunno: ['bacche', 'castagne', 'coccinella', 'ghiande', 'lanterna', 'scoiattolo', 'volpe'],
}

describe('app-stagioni-bozza-31-12: i dettagli da vicino', () => {
  for (const s of Object.keys(DETTAGLI) as Stagione[]) for (const giorno of [false, true]) it(`${s}, ${giorno ? 'giorno' : 'notte'}: ci sono tutti e lasciano segni`, () => {
    // Di notte l'autunno ha anche il sottobosco nel campo (app-materiali-stagioni-31-12), con una lumaca fra le foglie.
    expect(gira(s, 5, giorno)).toEqual(s === 'autunno' && !giorno ? [...DETTAGLI[s], 'lumaca'].sort() : DETTAGLI[s])
  })
  it('sono tutti quelli del modulo: nessuno resta senza una stagione', async () => { expect(Object.values(DETTAGLI).flat().sort()).toEqual(Object.keys(await import('./stagioniDettagli')).sort()) })
})

// app-stagioni-particolari-31-12 (Franz 31/12 17:48, «meno dettagliati e minuscoli anche prima di zoomare»): le figure ci sono sempre, i puntini solo ingrandendo.
describe('app-stagioni-particolari-31-12: a grandezza normale', () => {
  // La coccinella dell'autunno e le orme dell'uccellino sono segni da 4 volte in su; gli aghi, le trame da 2; la goccia è rugiada.
  const MINUSCOLI = ['aghi', 'casa', 'coccinella', 'goccia', 'zampette']
  for (const s of Object.keys(DETTAGLI) as Stagione[]) for (const giorno of [false, true]) {
    it(`${s}, ${giorno ? 'giorno' : 'notte'}: animali e oggetti ci sono già`, () => { const visti = gira(s, 1, giorno); expect(DETTAGLI[s].filter(n => !MINUSCOLI.includes(n) && !visti.includes(n))).toEqual([]) })
    it(`${s}, ${giorno ? 'giorno' : 'notte'}: i puntini no, compaiono con la grana`, () => {
      expect(gradi(1).grana).toBe(0); expect(gradi(1.5).grana).toBe(1)
      gira(s, 1, giorno); const senza = conta.segni, c = conta.cristalli; gira(s, 1, giorno, 860, { grana: 1 })
      // L'autunno ha solo la ragnatela: una trentina di segni a disegno; le altre ne hanno centinaia.
      expect(conta.segni - senza).toBeGreaterThan(24 * (s === 'autunno' ? 25 : 60)); expect(c).toBe(0); if (s === 'inverno') expect(conta.cristalli).toBeGreaterThan(0)
    })
  }
  // A mandare ogni volta un foglietto nuovo alla scheda grafica, l'estate costava 11 punti di un core in più.
  it('una figura ferma si disegna una volta, una che si muove una volta per passo e poi più', () => {
    const volte = new Map<string, number>(), M = { a: 1.5, b: 0, c: 0, d: 1.5, e: 0, f: 0 }, g = new Proxy(penna(), { get: (o, k) => (k === 'getTransform' ? () => M : (o as never)[k]) }), ferma = foglio(4, 4, 8, 8), viva = foglio(4, 4, 8, 8), passi: number[] = []
    const segna = (n: string) => () => { volte.set(n, (volte.get(n) ?? 0) + 1) }
    for (let i = 0; i < 600; i++) { ferma(g, 0, i / 60, FERMA, segna('ferma')); viva(g, 0, i / 60, [Math.PI, 8], (_, t) => passi.push(t)) }
    // Un giro dura due secondi: otto passi a un quarto di secondo, e nei quattro giri dopo nessun disegno.
    expect(passi).toEqual([0, .25, .5, .75, 1, 1.25, 1.5, 1.75])
    M.a = M.d = 3; ferma(g, 0, 1, FERMA, segna('ingrandita')); for (let i = 0; i < 5; i++) ferma(g, .2, 1, FERMA, segna('vicina'))
    expect(Object.fromEntries(volte)).toEqual({ ferma: 1, ingrandita: 1, vicina: 5 })
  })
})
