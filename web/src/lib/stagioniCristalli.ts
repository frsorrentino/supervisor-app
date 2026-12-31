// app-stagioni-bozza-31-12 (Franz 31/12 09:43, «ingrandendo i cristalli sono deludenti»): i cristalli di neve, dalle sei forme vere più comuni. Ghiaccio, non linee:
// ogni pezzo è una faccetta con l'interno azzurro e il bordo chiaro. I rami secondari ci sono da 2 volte, quelli minuti da 3 (`rami` in stagioni.ts, da 0 a 2).
import { caso, figura, tra, type Caso, type G } from './stagioniPenna'

export const FORME = ['stella a rami', 'felce', 'piastra', 'piastra a settori', 'dodici punte', 'colonna'] as const
/** Il disegno sta in un raggio di 10, in un riquadro di 22. */
const R = 10, LATO = 22, VARIANTI = 3
export type Cristallo = { x: number; giu: number; l: number; forma: number; tipo: number; giro: number; sepolto: boolean; fase: number }

/** Una faccetta lunga: larga a metà e a punta in fondo, come cresce un ramo di ghiaccio. */
const lama = (p: Path2D, x: number, y: number, a: number, l: number, s: number) => {
  const c = Math.cos(a), n = Math.sin(a), q = (u: number, v: number) => [x + u * c - v * n, y + u * n + v * c] as const
  p.moveTo(...q(0, -s * .55)); p.lineTo(...q(l * .72, -s)); p.lineTo(...q(l, 0)); p.lineTo(...q(l * .72, s)); p.lineTo(...q(0, s * .55)); p.closePath()
}
const poligono = (p: Path2D, l: number, n = 6, giro = 0, l2 = l) => { for (let i = 0; i < n; i++) { const a = giro + i / n * 6.2832, q = i % 2 ? l2 : l; p.lineTo(Math.cos(a) * q, Math.sin(a) * q) } p.closePath() }
type Pezzi = { faccette: Path2D[][]; coste: Path2D[] }

/** I pezzi di una forma, per livello: 0 il corpo, 1 i rami secondari, 2 quelli minuti. Fra una variante e l'altra cambiano le lunghezze. */
function pezzi(tipo: number, r: Caso): Pezzi {
  const faccette: Path2D[][] = [[], [], []], coste = [new Path2D(), new Path2D(), new Path2D()], sesto = Math.PI / 3
  const lame = (liv: number, f: (a: number, p: Path2D) => void, n = 6, giro = 0) => { for (let i = 0; i < n; i++) { const p = new Path2D(); f(giro + i / n * 6.2832, p); faccette[liv].push(p) } }
  const raggi = (liv: number, da: number, a: number, n = 6, giro = 0) => { for (let i = 0; i < n; i++) { const q = giro + i / n * 6.2832; coste[liv].moveTo(Math.cos(q) * da, Math.sin(q) * da); coste[liv].lineTo(Math.cos(q) * a, Math.sin(q) * a) } }
  const lungo = (a: number, u: number) => [Math.cos(a) * u, Math.sin(a) * u] as const
  if (tipo === 0) {
    const passi = [[tra(r, 3.2, 3.9), tra(r, 2, 2.7)], [tra(r, 5.2, 5.9), tra(r, 2.4, 3.1)], [tra(r, 7.2, 7.9), tra(r, 1.4, 1.9)]]
    lame(0, (a, p) => lama(p, 0, 0, a, R, .62)); for (const v of [-1, 1]) lame(0, (a, p) => lama(p, ...lungo(a, passi[1][0]), a + v * sesto, passi[1][1], .5))
    for (const k of [0, 2]) for (const v of [-1, 1]) lame(1, (a, p) => lama(p, ...lungo(a, passi[k][0]), a + v * sesto, passi[k][1], .4))
    for (const v of [-1, 1]) for (const w of [-1, 1]) lame(2, (a, p) => { const [x, y] = lungo(a, passi[1][0]), b = a + v * sesto; lama(p, x + Math.cos(b) * passi[1][1] * .5, y + Math.sin(b) * passi[1][1] * .5, b + w * sesto, .95, .2) })
    const c = new Path2D(); poligono(c, 2.3, 6, sesto / 2); faccette[0].push(c); raggi(0, .4, R * .9); const o = coste[1]; poligono(o, 1.3, 6, sesto / 2)
  } else if (tipo === 1) {
    lame(0, (a, p) => lama(p, 0, 0, a, R, .42))
    for (let k = 0; k < 7; k++) { const u = 2 + k * 1.08, l = (3.5 - k * .4) * tra(r, .85, 1.1); for (const v of [-1, 1]) { lame(k % 2 ? 0 : 1, (a, p) => lama(p, ...lungo(a, u), a + v * sesto, l, .27)); if (l > 1.6) for (const f of [.45, .72]) lame(2, (a, p) => { const [x, y] = lungo(a, u), b = a + v * sesto; lama(p, x + Math.cos(b) * l * f, y + Math.sin(b) * l * f, a, .8, .14) }) } }
    raggi(0, 0, R * .94)
  } else if (tipo === 2) {
    const l = R * tra(r, .82, .92), t = tra(r, .5, .66); for (let i = 0; i < 6; i++) { const p = new Path2D(), a = i * sesto, b = a + sesto; p.moveTo(0, 0); p.lineTo(Math.cos(a) * l, Math.sin(a) * l); p.lineTo(Math.cos(b) * l, Math.sin(b) * l); p.closePath(); faccette[0].push(p) }
    poligono(coste[0], l * t); raggi(0, l * .16, l); poligono(coste[1], l * .86); poligono(coste[1], l * .3, 6, sesto / 2)
    for (let i = 0; i < 6; i++) { const m = (i + .5) * sesto; for (const v of [-1, 0, 1]) { const x = Math.cos(m) * l * .74 - Math.sin(m) * v * 1.7, y = Math.sin(m) * l * .74 + Math.cos(m) * v * 1.7; coste[2].moveTo(x + Math.cos(m) * .5, y + Math.sin(m) * .5); coste[2].lineTo(x - Math.sin(m) * .42, y + Math.cos(m) * .42); coste[2].lineTo(x + Math.sin(m) * .42, y - Math.cos(m) * .42); coste[2].closePath() } }
  } else if (tipo === 3) {
    const s = tra(r, .34, .42), t = tra(r, .52, .62)
    lame(0, (a, p) => { const q = (u: number, v: number) => [Math.cos(a) * u - Math.sin(a) * v, Math.sin(a) * u + Math.cos(a) * v] as const; p.moveTo(0, 0); p.lineTo(...q(R * t, -R * s * .92)); p.lineTo(...q(R * .86, -R * s * .8)); p.lineTo(...q(R, 0)); p.lineTo(...q(R * .86, R * s * .8)); p.lineTo(...q(R * t, R * s * .92)); p.closePath() })
    raggi(0, 0, R * .96); poligono(coste[0], R * .3)
    for (let i = 0; i < 6; i++) { const a = i * sesto, q = (u: number, v: number) => [Math.cos(a) * u - Math.sin(a) * v, Math.sin(a) * u + Math.cos(a) * v] as const; for (const v of [-1, 1]) { coste[1].moveTo(...q(R * .42, 0)); coste[1].lineTo(...q(R * .8, v * R * s * .62)); for (const u of [.6, .74, .88]) { coste[2].moveTo(...q(R * u, 0)); coste[2].lineTo(...q(R * (u + .06), v * R * .12)) } } }
  } else if (tipo === 4) {
    const l = R * tra(r, .7, .82); lame(0, (a, p) => lama(p, 0, 0, a, R, .5)); lame(0, (a, p) => lama(p, 0, 0, a, l, .42), 6, sesto / 2)
    for (const v of [-1, 1]) { lame(1, (a, p) => lama(p, ...lungo(a, R * .52), a + v * sesto, 1.7, .3)); lame(1, (a, p) => lama(p, ...lungo(a, l * .56), a + v * sesto, 1.3, .26), 6, sesto / 2); lame(2, (a, p) => lama(p, ...lungo(a, R * .74), a + v * sesto, 1, .18)); lame(2, (a, p) => lama(p, ...lungo(a, R * .34), a + v * .7, .9, .16), 12) }
    const c = new Path2D(); poligono(c, 2, 12); faccette[0].push(c); raggi(0, .5, l * .9, 12)
  } else {
    const h = R * tra(r, .5, .62), s = tra(r, 2.2, 2.8), c = R * tra(r, .62, .74), quad = (...q: number[]) => { const p = new Path2D(); for (let i = 0; i < q.length; i += 2) p.lineTo(q[i], q[i + 1]); p.closePath(); faccette[0].push(p) }
    quad(-s, -h, -s * .3, -h, -s * .3, h, -s, h); quad(-s * .3, -h, s * .55, -h, s * .55, h, -s * .3, h); quad(s * .55, -h, s, -h, s, h, s * .55, h)
    for (const v of [-1, 1]) { quad(-c, v * h, -c * .5, v * h - 1.3, c * .5, v * h - 1.3, c, v * h, c * .5, v * h + 1.3, -c * .5, v * h + 1.3); coste[1].moveTo(-c * .62, v * h); coste[1].lineTo(-c * .3, v * h - .75); coste[1].lineTo(c * .3, v * h - .75); coste[1].lineTo(c * .62, v * h) }
    coste[1].moveTo(0, -h * .75); coste[1].lineTo(0, h * .75); for (let i = -3; i < 4; i++) { coste[2].moveTo(-s * .8, i * h * .2); coste[2].lineTo(-s * .45, i * h * .2 + .25); coste[2].moveTo(s * .1, i * h * .2 + .3); coste[2].lineTo(s * .42, i * h * .2) }
  }
  return { faccette, coste }
}

const tutti: Pezzi[][] = []
const di = (tipo: number, v: number) => ((tutti[tipo] ??= [])[v] ??= pezzi(tipo, caso(71 + tipo * 13 + v * 5)))
type Ghiaccio = { cuore: string; bordo: string; filo: string; ombra: string }
/** Di notte l'azzurro sulla neve chiara, e bianco nel cielo; di giorno più scuro, sul bianco della pagina. */
const TINTE: Record<string, Ghiaccio> = {
  neve: { cuore: '96,150,226', bordo: '255,255,255', filo: '236,246,255', ombra: '30,62,128' }, giorno: { cuore: '84,136,212', bordo: '255,255,255', filo: '230,242,255', ombra: '40,78,146' },
  cielo: { cuore: '150,196,250', bordo: '240,248,255', filo: '226,240,255', ombra: '40,70,130' }, cieloGiorno: { cuore: '124,164,222', bordo: '84,124,186', filo: '96,136,196', ombra: '66,104,166' },
}
const figure: Record<string, ReturnType<typeof figura>> = {}
const disegno = (tipo: number, v: number, tinta: string) => (figure[`${tipo} ${v} ${tinta}`] ??= figura(LATO, LATO, (g, rami) => {
  const { faccette, coste } = di(tipo, v), c = TINTE[tinta]; g.translate(LATO / 2, LATO / 2); g.lineJoin = 'round'
  // Posato sulla neve ha la sua ombra, della sua forma: una macchia tonda lo faceva sembrare una bolla.
  if (!tinta.startsWith('cielo')) { g.save(); g.translate(.35, .75); g.fillStyle = `rgba(${c.ombra},.34)`; faccette.forEach((f, liv) => { if (rami >= liv) for (const p of f) g.fill(p) }); g.restore() }
  faccette.forEach((f, liv) => {
    const o = Math.min(1, Math.max(0, rami - liv + 1)); if (!o) return
    g.globalAlpha = o
    f.forEach((p, i) => {
      // Ogni faccetta prende la luce secondo da che parte guarda: sono le differenze fra una e l'altra a farne ghiaccio.
      const luce = .5 + .5 * Math.cos(i * 1.0472 + .9 + liv), s = g.createRadialGradient(0, 0, 0, 0, 0, R)
      s.addColorStop(0, `rgba(${c.bordo},${.5 + .3 * luce})`); s.addColorStop(.35, `rgba(${c.cuore},${.42 + .3 * luce})`); s.addColorStop(1, `rgba(${c.cuore},${.6 - .24 * luce})`)
      g.fillStyle = s; g.fill(p); g.strokeStyle = `rgba(${c.ombra},.78)`; g.lineWidth = liv ? .42 : .64; g.stroke(p); g.strokeStyle = `rgba(${c.bordo},${.7 + .3 * luce})`; g.lineWidth = liv ? .17 : .28; g.stroke(p)
    })
    g.strokeStyle = `rgba(${c.filo},.85)`; g.lineWidth = [.2, .15, .1][liv]; g.stroke(coste[liv])
  })
}))

/** Un cristallo di raggio `l`; `k` i punti per pixel. Il riflesso guarda verso la luce, che è il mouse. */
export function cristallo(g: G, x: number, y: number, l: number, tipo: number, forma: number, giro: number, tinta: string, k: number, rami: number, luce?: { x: number; y: number }): void {
  const c = l * LATO / R; g.save(); g.translate(x, y); g.rotate(giro); g.drawImage(disegno(tipo, forma, tinta).di(k * l / R * 1.6, rami), -c / 2, -c / 2, c, c)
  if (luce && l * k > 7) {
    const a = Math.atan2(luce.y - y, luce.x - x) - giro, d = Math.min(1, Math.hypot(luce.x - x, luce.y - y) / 60) * R * .62; g.scale(l / R, l / R)
    const s = g.createRadialGradient(Math.cos(a) * d, Math.sin(a) * d, 0, Math.cos(a) * d, Math.sin(a) * d, R * .46); s.addColorStop(0, 'rgba(255,255,255,.9)'); s.addColorStop(.35, 'rgba(255,255,255,.3)'); s.addColorStop(1, 'rgba(255,255,255,0)')
    g.fillStyle = s; for (const p of di(tipo, forma).faccette[0]) g.fill(p)
  }
  g.restore()
}

/** Le stelle e le felci sono più delle piastre e delle colonne, come nella neve vera a pochi gradi sotto zero. */
const PESO = [0, 0, 0, 1, 1, 1, 2, 3, 4, 4, 5]
/** Dove stanno i cristalli sulla neve: a gruppi, di solito uno grande in mezzo a molti piccoli, ognuno di forma diversa dai vicini. `giu` è quanto stanno sotto il bordo della neve, in parti del suo spessore; dove c'è un oggetto (`occupati`) non ne cadono. */
export function semina(r: Caso, w: number, misura = 1, occupati: [x: number, mezzo: number][] = []): Cristallo[] {
  const out: Cristallo[] = []
  for (let c = tra(r, 16, 34); c < w - 12; c += tra(r, 34, 104)) for (let i = 0, n = 4 + r() * 6 | 0; i < n; i++) {
    const grande = i ? r() < .06 : r() < .85, l = (grande ? tra(r, 3.8, 5) : 1.7 + 1.35 * r() ** 1.6) * misura, x = c + (r() + r() - 1) * 30, sepolto = r() < (grande ? .4 : .25), giu = sepolto ? tra(r, -.04, .12) : tra(r, .12, .82)
    if (x < 12 || x > w - 12 || occupati.some(([o, m]) => Math.abs(o - x) < m + l) || out.some(q => Math.hypot(q.x - x, (q.giu - giu) * 14) < (q.l + l) * .8)) continue
    const vicini = out.filter(q => Math.abs(q.x - x) < 22).map(q => q.tipo), libere = PESO.filter(k => !vicini.includes(k) && !(sepolto && k === 5))
    if (libere.length) out.push({ x, giu, l, tipo: libere[r() * libere.length | 0], forma: r() * VARIANTI | 0, giro: r() * 6.28, sepolto, fase: r() * 6.28 })
  }
  return out
}
