// app-stagioni-bozza-31-12 (Franz 31/12 09:43, «mancano dettagli»): da vicino ogni stagione ha i suoi, anche in chat avviata. Le scene girano
// su un contesto 2D che conta i segni: un dettaglio che nessuno chiama, o che non lascia segni, qui manca. Come vengono si guarda nelle foto.
import { afterAll, beforeAll, describe, expect, it, vi } from 'vitest'
import { gradi, type Stagione } from './stagioni'

const conta = vi.hoisted(() => ({ segni: 0, visti: new Map<string, number>() }))
vi.mock('./stagioniDettagli', async originale => {
  const m = await originale<Record<string, (...a: unknown[]) => unknown>>()
  return Object.fromEntries(Object.entries(m).map(([nome, f]) => [nome, (...a: unknown[]) => { const da = conta.segni, r = f(...a); conta.visti.set(nome, Math.max(conta.visti.get(nome) ?? 0, conta.segni - da)); return r }]))
})
import { SCENE } from './stagioniScene'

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

function gira(s: Stagione, zoom: number, giorno: boolean, largo = 860): string[] {
  conta.visti.clear()
  const scena = SCENE[s]({ w: largo, F: 56, R: 28, M: 24, T: 190, B: 24, intera: true, basso: true, giorno }), v = { x: -24, y: -190, w: largo + 48, h: 270, k: zoom, ...gradi(zoom), coperto: () => 0, parole: { x0: 60, x1: 200 }, tasti: { sx: 50, dx: largo - 130 } }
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
