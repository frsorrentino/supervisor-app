// app-campo-stagioni-30-12: le quattro scene del campo di scrittura, disegnate dal codice (dal prototipo del 30/12). Le coordinate partono dall'angolo in alto a
// sinistra del campo: y negativa è sopra il bordo. Ogni scena ha due forme: intera, e solo bordo dove la conversazione è bassa. `grana`, `materia` e `segni` sono
// quanto si vedono i dettagli delle tre grandezze (stagioni.ts): a zero non si disegnano affatto. Animali e oggetti ci sono sempre, ognuno sul suo foglietto. `coperto` dice dove c'è un testo davanti: lì quello che vola si
// attenua (app-stagioni-bozza-31-12). Si carica dopo la pagina, da stagioniMotore.ts.
import { type Gradi, type Stagione, type Vista } from './stagioni'
import { cristallo, FORME, semina } from './stagioniCristalli'
import * as Q from './stagioniDettagli'
import { ghiaccio, sottobosco, terra, zitto, type Materia } from './stagioniMaterie'
import { alone, AMBRA, caso, cerchio, dosso, FERMA, figura, foglio, forma, lim, linea, liscio, punto, scelto, tela, tra, verticale, type G, type Giro } from './stagioniPenna'

/** Il posto della scena: larghezza del campo, raggio degli angoli e spazio ai lati, sopra e sotto. `F`, l'altezza del campo, cambia mentre si scrive. */
export type Mondo = { w: number; F: number; R: number; M: number; T: number; B: number; intera: boolean; giorno: boolean
  /** In chat avviata: alberi e fiori stanno nei `SUOLO` px sopra il campo. */
  basso: boolean }
/** La parte in vista, nelle coordinate del campo, i punti per pixel, quanto si vedono i dettagli e quanto un punto sta sotto un testo. */
export type Sguardo = Vista & Gradi & { coperto: (x: number, y: number) => number
  /** Dove cominciano e finiscono le parole del campo, e dove i tasti: lì il materiale si ritira. */
  parole: { x0: number; x1: number }; tasti: { sx: number; dx: number } }
/** Quello che vola dietro a un testo resta un velo. */
const velo = (v: Sguardo, x: number, y: number) => 1 - .88 * v.coperto(x, y)
/** Un oggetto col suo punto d'appoggio e la sua grandezza. */
const posa = (g: G, x: number, y: number, z: number, f: () => void) => { g.save(); g.translate(x, y); g.scale(z, z); f(); g.restore() }
export type Scena = {
  passo(dt: number, t: number): void
  disegna(g: G, t: number, v: Sguardo): void
  tocca(x: number, y: number, vx: number, vy: number): void
  tasto(x: number): void
  soffio(): void
  /** Per quanti secondi si muove ancora dopo il mouse: la brina ci mette più della neve. */
  dopo?: number; piante?: { x: number; h: number }[]
}
/** Il profilo del campo: quanto scende il bordo negli angoli, e quanto la scena si assottiglia lì. */
const profilo = (m: Mondo) => {
  const { w, R } = m
  const bordo = (x: number) => { const d = Math.min(x, w - x); return d < R ? R - Math.sqrt(Math.max(0, R * R - (R - d) ** 2)) : 0 }
  const coda = (x: number, l = R * 1.1) => liscio(0, l, Math.min(x, w - x))
  const fetta = (su: (x: number) => number, giu: (x: number) => number) => {
    const p = new Path2D()
    for (let x = 1; x < w; x += 3) p.lineTo(x, bordo(x) - su(x))
    for (let x = w - 1; x > 0; x -= 3) p.lineTo(x, bordo(x) + giu(x))
    p.closePath(); return p
  }
  const dentro = (g: G, f: () => void) => { g.save(); g.beginPath(); g.roundRect(0, 0, w, m.F, R); g.clip(); f(); g.restore() }
  return { bordo, coda, fetta, dentro }
}

/** Un disegno fermo grande (il gelo): si tiene la parte in vista, e si rifà solo quando cambiano vista, risoluzione o misura del campo. */
const fermo = (f: (g: G) => void) => {
  let c: HTMLCanvasElement | null = null, chiave = '', x = 0, y = 0, w = 0, h = 0
  return (g: G, v: Sguardo, W: number, H: number) => {
    const x0 = Math.max(0, v.x), y0 = Math.max(0, v.y), x1 = Math.min(W, v.x + v.w), y1 = Math.min(H, v.y + v.h)
    if (x1 <= x0 || y1 <= y0) return
    const n = [x0, y0, x1, y1, v.k, W, H].map(a => a.toFixed(1)).join()
    if (n !== chiave || !c) { x = x0; y = y0; w = x1 - x0; h = y1 - y0; c = tela(w, h, v.k, q => { q.translate(-x, -y); f(q) }); chiave = n }
    g.drawImage(c, x, y, c.width / v.k, c.height / v.k)
  }
}

function inverno(m: Mondo): Scena {
  const { w, M, T, B, intera, giorno } = m, { bordo, coda, fetta } = profilo(m), r = caso(11), n = Math.ceil(w / 4) + 2, buca = new Float32Array(n)
  const e = lim(w / 736, .66, 1.1), casa = w * .755, bosco = m.basso ? .9 * e : e, tinta = giorno ? 'giorno' : 'neve', aria = giorno ? 'cieloGiorno' : 'cielo', luce = { x: w * .3, y: -60 }, a = 2.1, b = 4.4, c = Math.min(1, T / 24)
  const fiocco = punto(giorno ? '140,168,212' : '255,255,255')
  let raffica = 0, polvere: { x: number; y: number; vx: number; vy: number; l: number; d: number }[] = []
  const base = (x: number) => ((intera ? 8.5 : 6.5 * c) + (2.6 * Math.sin(x / 49 + a) + 1.6 * Math.sin(x / 19 + b)) * (intera ? 1 : .7 * c) + (intera ? 11 * e * dosso(x, casa, w * .1) + 8 * e * dosso(x, w * .135, w * .075) : 0)) * coda(x)
  const alto = (x: number) => { const i = lim(x / 4 | 0, 0, n - 2), f = x / 4 - i; return base(x) * (1 - .8 * (buca[i] * (1 - f) + buca[i + 1] * f)) }
  // Almeno 2,4: sotto c'è il bordo del campo, che col fuoco è di 2 px.
  const sotto = (x: number) => Math.max(2.4, (3.4 + 1.8 * Math.sin(x / 12 + b) + 1.2 * Math.sin(x / 5.1 + a)) * (intera ? 1 : .7)) * coda(x)
  const fiocchi = Array.from({ length: intera ? Math.round(w / 5.5) : 0 }, () => ({ x: tra(r, -M, w + M), y: tra(r, -T, 10), z: r() ** 1.5, f: r() * 6.28, vx: 4, vy: 20, tipo: r() * (FORME.length - 1) | 0, forma: r() * 3 | 0 }))

  // Il gelo sui vetri: rami che si aprono dai lati, più tenui verso il centro dove c'è il testo.
  const gelo = fermo(g => {
    const r = caso(12), F = m.F
    g.beginPath(); g.roundRect(1, 1, w - 2, F - 2, m.R - 1); g.clip()
    const velo = (c: string, q: number) => { const s = g.createLinearGradient(0, 0, w, 0); for (const [p, o] of [[0, 1], [.05, 1], [.13, .08], [.2, 0], [.74, 0], [.84, .25], [.95, 1], [1, 1]]) s.addColorStop(p, `rgba(${c},${q * o})`); return s }
    const C = giorno ? '92,132,190' : '206,229,255', rami = [new Path2D(), new Path2D()]
    const ramo = (x: number, y: number, a: number, l: number, k: number) => {
      const p: [number, number, number, number][] = []; rami[k].moveTo(x, y)
      for (let i = 0; i < l; i += 2.6) { a += (r() - .5) * .1; x += Math.cos(a) * 2.6; y += Math.sin(a) * 2.6; rami[k].lineTo(x, y); p.push([x, y, a, l - i]) }
      if (k < 1) p.forEach(([x, y, a, m], i) => { if (i > 0 && m > 3) for (const v of [-1, 1]) ramo(x, y, a + v * 1.03, m * .42, k + 1) })
    }
    const orlo = (n: number, f: () => void) => { for (let i = 0; i < n; i++) f() }
    orlo(17, () => { const x = 3 + r() ** 1.6 * w * .12; ramo(x, F - 1, -1.57 + tra(r, -.5, .5), tra(r, 10, 32) * (1 - x / (w * .16)), 0) })
    orlo(8, () => ramo(1, tra(r, F * .2, F * .9), tra(r, -.5, .5), tra(r, 12, 30), 0))
    orlo(22, () => { const d = 3 + r() ** 1.5 * w * .15; ramo(w - d, F - 1, -1.57 + tra(r, -.5, .5), tra(r, 10, 34) * (1 - d / (w * .19)), 0) })
    orlo(16, () => { const d = 3 + r() ** 1.4 * w * .16; ramo(w - d, 2, 1.57 + tra(r, -.5, .5), tra(r, 9, 28) * (1 - d / (w * .2)), 0) })
    orlo(9, () => ramo(w - 1, tra(r, F * .17, F * .86), 3.14 + tra(r, -.5, .5), tra(r, 12, 34), 0))
    rami.forEach((p, k) => { g.lineWidth = .85 - .22 * k; g.strokeStyle = velo(C, .46 - .18 * k); g.stroke(p) })
    g.fillStyle = velo(C, .3)
    for (let i = 0; i < w * .7; i++) { const d = r() ** 2 * w * .17; cerchio(g, r() < .55 ? w - d : d, r() * F, tra(r, .18, .6), tra(r, .18, .6)) }
    for (const x of [0, w]) { const s = g.createRadialGradient(x, F / 2, 0, x, F / 2, Math.min(130, w * .18)); s.addColorStop(0, `rgba(${giorno ? '120,160,220' : '170,205,250'},.17)`); s.addColorStop(1, 'rgba(170,205,250,0)'); g.fillStyle = s; g.fillRect(0, 0, w, F) }
    // Attorno al «+» il gelo è sciolto: il segno si legge come senza scena.
    const s = g.createRadialGradient(28, F - 28, 8, 28, F - 28, 23); s.addColorStop(0, 'rgba(0,0,0,.8)'); s.addColorStop(1, 'rgba(0,0,0,0)'); g.globalCompositeOperation = 'destination-out'; g.fillStyle = s; g.fillRect(0, F - 56, 56, 56)
  })
  const punte: number[][] = []
  for (let x = 16; x < w - 16; x += tra(r, 5, 19)) if (r() < .12 + .85 * Math.max(dosso(x, w * .05, w * .06), dosso(x, w * .93, w * .09), .6 * dosso(x, w * .56, w * .04))) punte.push([x, tra(r, 4, intera ? 14 : 8), tra(r, 1, 2.1), r()])

  const abete = (g: G, x: number, h: number, c: string) => {
    const y = 4 - base(x); g.fillStyle = '#0d1424'; g.fillRect(x - 1.2, y - h * .14, 2.4, h * .16)
    for (let i = 0; i < 4; i++) {
      const b = y - h * (.1 + .2 * i), a = b - h * .36, l = h * (.29 - .056 * i)
      g.fillStyle = c; g.beginPath(); g.moveTo(x, a); g.quadraticCurveTo(x + l * .3, b - h * .1, x + l, b); g.quadraticCurveTo(x, b + h * .05, x - l, b); g.quadraticCurveTo(x - l * .3, b - h * .1, x, a); g.fill()
      g.fillStyle = '#e6eefb'; g.beginPath(); g.moveTo(x, a - .6); g.quadraticCurveTo(x + l * .28, b - h * .12, x + l * .8, b - h * .035); g.quadraticCurveTo(x + l * .45, b - h * .075, x + l * .25, b - h * .02); g.quadraticCurveTo(x + l * .05, b - h * .1, x - l * .2, b - h * .03); g.quadraticCurveTo(x - l * .45, b - h * .09, x - l * .8, b - h * .035); g.quadraticCurveTo(x - l * .28, b - h * .12, x, a - .6); g.fill()
      g.fillStyle = 'rgba(74,104,166,.42)'; g.beginPath(); g.moveTo(x, a - .6); g.quadraticCurveTo(x + l * .28, b - h * .12, x + l * .8, b - h * .035); g.quadraticCurveTo(x + l * .4, b - h * .08, x + l * .15, b - h * .06); g.fill()
    }
  }
  const fg = { porta: foglio(18, 11, 15, 12), gufo: foglio(8, 12, 16, 16, giorno ? ['rgba(240,246,255,.5)', 'rgba(255,255,255,.8)', 1.4] : ['rgba(8,14,28,.5)', 'rgba(214,226,250,.8)', 3]), pettirosso: foglio(9, 23, 25, 27), lume: foglio(10, 13, 20, 21), pupazzo: foglio(8, 18, 16, 20), slitta: foglio(8, 6, 20, 8), lepre: foglio(7, 13, 15, 15), legna: foglio(7, 10, 14, 12) }
  const baita = (g: G, t: number, v: Sguardo) => {
    g.save(); g.translate(casa, 4 - base(casa)); g.scale(e, e)
    for (let i = 0; i < 7; i++) { const f = (t * .11 + i / 7) % 1; const fx = 11 + Math.sin(f * 5 + t * .4) * 4 * f + f * 13, fy = -34 - 46 * f; g.globalAlpha = .2 * (1 - f) * liscio(0, .12, f) * velo(v, casa + fx * e, 4 - base(casa) + fy * e); g.drawImage(fiocco.di(3), fx - (5 + 15 * f) / 2, fy - (5 + 15 * f) / 2, 5 + 15 * f, 5 + 15 * f) }
    g.globalAlpha = 1; alone(g, -7, -8, 95, AMBRA, giorno ? .2 : .34)
    forma(g, '#2b3757', 8, -32, 12.5, -32, 12.5, -20, 8, -20); forma(g, '#10172a', 3, 2, 3, -14, 20, -14, 20, 2); forma(g, '#1d2740', -18, 2, -18, -13, -7.5, -25, 3, -13, 3, 2)
    forma(g, '#ffb23f', 8.5, -9.5, 14, -9.5, 14, -4, 8.5, -4); forma(g, '#ffc766', -11.5, -11, -3.5, -11, -3.5, -3, -11.5, -3)
    forma(g, '#1d2740', -7.9, -11, -7.1, -11, -7.1, -3, -7.9, -3); forma(g, '#1d2740', -11.5, -7.4, -3.5, -7.4, -3.5, -6.6, -11.5, -6.6)
    g.fillStyle = verticale(g, -29, -11, '#ffffff', '#b4c8e8'); g.beginPath(); g.moveTo(-8, -28.5); g.lineTo(12, -28.5); g.quadraticCurveTo(14, -28.5, 15, -27); g.lineTo(23, -14.5); g.quadraticCurveTo(23.5, -11, 20, -11.8); g.quadraticCurveTo(16, -10.4, 12.5, -12); g.quadraticCurveTo(8, -10.6, 3.6, -12); g.closePath(); g.fill()
    g.strokeStyle = '#f3f7ff'; g.lineWidth = 3.6; g.lineCap = 'round'; linea(g, -19.5, -12.5, -7.8, -26.6)
    // Dietro la finestra grande c'è qualcuno; attorno, la porta e di che cosa è fatta la casa.
    fg.porta(g, v.materia, t, FERMA, g => { g.fillStyle = 'rgba(120,58,16,.75)'; cerchio(g, -5.6, -7.6, .62); g.beginPath(); g.ellipse(-5.6, -5.3, 1.05, 1.6, 0, Math.PI, 0); g.fill(); posa(g, -14.8, -3.4, 1, () => Q.porta(g, t, v)) }); Q.casa(g, t, v)
    g.fillStyle = '#f3f7ff'; g.beginPath(); g.roundRect(7, -34.4, 6.5, 3.2, 1.5); g.fill(); g.restore()
  }

  // Sulla neve: un pettirosso, un gufo, il pupazzo, la slitta, la lepre, la legna, una finestra accesa lontana. Da vicino anche i cristalli a gruppi e le impronte della lepre.
  const cristalli = semina(caso(29), w, intera ? 1 : .62, intera ? [[w * .225, 4], [w * .335, 7 * e], [w * .43, 4], [w * .5, 9 * e], [w * .613, 7 * e], [casa + 31 * e, 6 * e]] : []), lustri = Array.from({ length: Math.round(w / 13) }, () => [tra(r, 14, w - 14), tra(r, .06, .7), tra(r, .5, 1.15), r() * 6.28])
  const sparsi = (g: G, v: Sguardo, sepolti: boolean) => {
    if (v.grana <= 0) return
    g.save(); g.globalAlpha = v.grana
    for (const c of cristalli) if (c.sepolto === sepolti && c.x > v.x - 8 && c.x < v.x + v.w + 8) {
      const y = bordo(c.x) - alto(c.x) * (1 - c.giu)
      cristallo(g, c.x, y, c.l, c.tipo, c.forma, c.giro, tinta, v.k, v.rami, luce)
    }
    g.restore()
  }
  const dettagli = (g: G, t: number, v: Sguardo) => {
    g.save(); g.globalAlpha = v.grana
    // La lepre è passata da sinistra a destra: due zampe lunghe davanti, le altre due in fila.
    g.fillStyle = giorno ? 'rgba(84,118,176,.7)' : 'rgba(78,108,164,.75)'
    const da = w * (intera ? .27 : .12), al = w * (intera ? .6 : .88)
    if (v.grana > 0) for (let x = da, i = 0; x < al; x += 8.5, i++) { const y = bordo(x) - alto(x) * (.36 + .16 * Math.sin(i * .55)), s = intera ? 1 : .8; cerchio(g, x + 2.2, y - .55, .85 * s, .34 * s, -.1); cerchio(g, x + 2.4, y + .5, .85 * s, .34 * s, .1); cerchio(g, x, y - .1, .36 * s, .26 * s); cerchio(g, x - 1.4, y + .1, .36 * s, .26 * s) }
    g.globalAlpha = 1
    if (intera) {
      const px = w * .225, py = 2 - base(px)
      posa(g, px, py, e, () => fg.pettirosso(g, v.materia, t, FERMA, g => { g.save(); g.lineCap = 'round'; g.strokeStyle = giorno ? '#4a3a34' : '#7a6558'; g.lineWidth = 1.1; g.beginPath(); g.moveTo(0, 2); g.quadraticCurveTo(1, -10, 8, -17); g.stroke()
      g.lineWidth = .7; g.beginPath(); g.moveTo(2, -8); g.quadraticCurveTo(-2, -12, -6, -13); g.moveTo(5, -13.6); g.quadraticCurveTo(9, -14, 12.5, -12.6); g.moveTo(-3, -12); g.lineTo(-3.6, -15); g.stroke()
      g.strokeStyle = '#f3f7ff'; g.lineWidth = .55; g.beginPath(); g.moveTo(1.4, -8.8); g.quadraticCurveTo(-2, -12.6, -5.8, -13.5); g.moveTo(5.4, -14.3); g.quadraticCurveTo(9, -14.6, 12, -13.3); g.stroke()
      g.translate(9.4, -16.9); g.strokeStyle = '#6b4a33'; g.lineWidth = .18; linea(g, -.4, 1.6, -.5, 2.9); linea(g, .4, 1.6, .4, 2.9)
      g.fillStyle = '#6f5a48'; g.beginPath(); g.moveTo(1, -.6); g.lineTo(4.4, 1.3); g.lineTo(4, 1.8); g.lineTo(.6, 1.2); g.fill(); cerchio(g, 0, 0, 2.2, 1.85, .25)
      g.fillStyle = '#f2ece2'; cerchio(g, -.5, .9, 1.4, .95, .2); g.fillStyle = '#e2552c'; cerchio(g, -1.1, -.15, 1.35, 1.35)
      g.fillStyle = '#6f5a48'; cerchio(g, -.9, -1.9, 1.25, 1.1); g.fillStyle = '#e2552c'; cerchio(g, -1.45, -1.5, .85, .8)
      g.fillStyle = '#4d3d31'; cerchio(g, .7, 0, 1.35, .8, .5); g.strokeStyle = 'rgba(242,236,226,.6)'; g.lineWidth = .09; for (let i = 0; i < 4; i++) linea(g, .2 + i * .42, -.4 + i * .22, .7 + i * .4, .5 + i * .16)
      forma(g, '#2a211b', -2.05, -2.05, -3, -1.75, -2.05, -1.6); g.fillStyle = '#120d0a'; cerchio(g, -1.35, -2.15, .24); g.fillStyle = '#fff'; cerchio(g, -1.42, -2.23, .08); g.restore() }))
      posa(g, w * .43, bordo(w * .43) - base(w * .43) + 1.2, 1, () => fg.lume(g, v.materia, t, FERMA, g => {
      const lx = 0, ly = 0; alone(g, lx, ly - 2.4, 9, AMBRA, .5); g.lineCap = 'round'
      forma(g, '#1a2440', lx - 3, ly, lx - 3, ly - 3.2, lx - .2, ly - 5.4, lx + 2.6, ly - 3.2, lx + 2.6, ly); g.strokeStyle = '#eef4ff'; g.lineWidth = .7; linea(g, lx - 3.4, ly - 3, lx - .2, ly - 5.5, lx + 3, ly - 3)
      forma(g, '#ffc766', lx - 1, ly - 2.7, lx + .7, ly - 2.7, lx + .7, ly - 1.1, lx - 1, ly - 1.1); g.strokeStyle = '#1a2440'; g.lineWidth = .14; linea(g, lx - .15, ly - 2.7, lx - .15, ly - 1.1); linea(g, lx - 1, ly - 1.9, lx + .7, ly - 1.9) }))
      const sulla = (u: number, giu: number) => bordo(u) - alto(u) * (1 - giu)
      for (const [u, giu, z, q, n] of [[.335, .3, 1, [2.6, 20], 'pupazzo'], [.5, .42, .95, FERMA, 'slitta'], [.613, .3, 1, [1.7, 28], 'lepre']] as [number, number, number, Giro, 'pupazzo' | 'slitta' | 'lepre'][]) posa(g, u * w, sulla(u * w, giu), z * e, () => fg[n](g, v.materia, t, q, (g, t) => Q[n](g, t, v)))
      posa(g, casa + 31 * e, sulla(casa + 31 * e, .22), .92 * e, () => fg.legna(g, v.materia, t, FERMA, g => Q.legna(g, t, v))); posa(g, .186 * w, sulla(.186 * w, .5), .9 * e, () => Q.zampette(g, t, v, giorno))
    }
    g.restore()
  }

  const scava = (x: number, l: number, quanto: number, q: number, spinta: number) => {
    for (let i = 0; i < n; i++) buca[i] = Math.min(1, buca[i] + quanto * dosso(i * 4, x, l))
    for (let i = 0; i < q; i++) polvere.push({ x: x + tra(r, -l, l), y: bordo(x) - alto(x) * r(), vx: spinta + tra(r, -24, 24), vy: tra(r, -46, 6) * (intera ? 1 : .7), l: tra(r, .5, 1.3), d: tra(r, 2.5, 5.5) })
  }
  return {
    passo(dt, t) {
      raffica *= Math.exp(-dt * 1.3)
      for (const p of fiocchi) {
        p.vx += (Math.sin(t * .9 + p.f) * 7 + (5 + raffica) * (.4 + p.z) - p.vx) * dt * 1.8; p.vy += (11 + 24 * p.z - p.vy) * dt * 1.8; p.x += p.vx * dt; p.y += p.vy * dt
        if (p.x > w + M) p.x -= w + 2 * M; if (p.x < -M) p.x += w + 2 * M
        if (p.x > 3 && p.x < w - 3 ? p.y > bordo(p.x) - alto(p.x) : p.y > m.F + B) { p.y = -T; p.x = tra(r, -M, w + M) }
      }
      for (let i = 0; i < n; i++) buca[i] = Math.max(0, buca[i] - dt * .07)
      polvere = polvere.filter(p => (p.l -= dt) > 0); for (const p of polvere) { p.vy += 150 * dt; p.vx *= 1 - 1.1 * dt; p.x += p.vx * dt; p.y += p.vy * dt }
    },
    disegna(g, t, v) {
      const F = m.F
      if (intera && !giorno) alone(g, w * .5, -30, Math.min(w * .5, 330), '105,135,205', .2)
      // I fiocchi vicini, da due volte in su, sono cristalli che girano; dietro a un testo resta un velo.
      const neve = (da: number, a: number) => {
        for (const p of fiocchi) if (p.z >= da && p.z < a) {
          const f = p.z > .93, d = f ? 17 : 2.6 + 4.6 * p.z, o = (f ? .16 : .4 + .6 * p.z) * liscio(-T, -T + 70, p.y) * (1 - liscio(F - 30, F + B, p.y)) * velo(v, p.x, p.y), c = p.z > .42 ? Math.min(1, v.rami) : 0; if (o <= .01) continue
          if (c < 1) { g.globalAlpha = o * (1 - c); g.drawImage(fiocco.di(3), p.x - d / 2, p.y - d / 2, d, d) }
          if (c > 0) { g.globalAlpha = Math.min(1, o * (f ? 5 : 1.1)) * c; cristallo(g, p.x, p.y, 1.3 + 2.7 * p.z, p.tipo, p.forma, p.f + t * (.25 + .5 * p.z) * (p.f > 3.14 ? 1 : -1), aria, v.k, v.rami) }
        }
        g.globalAlpha = 1
      }
      if (intera) {
        neve(0, .4)
        const [l, s, q] = giorno ? ['#4a6a86', '#33526e', '#3e5d79'] : ['#243454', '#17233f', '#1c2a49']
        for (const [x, h, c] of [[.71, 30, l], [.868, 27, l], [.165, 25, l], [.683, 44, s], [.835, 54, s], [.095, 35, q], [.128, 50, s]] as [number, number, string][]) { abete(g, x * w, h * bosco, c); if (v.materia > 0) posa(g, x * w, 4 - base(x * w), 1, () => Q.aghi(g, h * bosco, v)) }
        posa(g, w * .835 + 6.4 * bosco, 4 - base(w * .835) - 54 * bosco * .345, .74 * e, () => fg.gufo(g, v.materia, t, [.9, 14], (g, t) => Q.gufo(g, t, v)))
        baita(g, t, v)
      }
      sparsi(g, v, true); const manto = fetta(alto, sotto)
      g.fillStyle = giorno ? verticale(g, -26, 8, '#ffffff', '#dfe9f8', '#a3bce0') : verticale(g, -26, 8, '#e9f0fc', '#c3d4ee', '#7492c4'); g.fill(manto)
      g.fillStyle = '#fff'; g.fill(fetta(alto, x => -alto(x) * (.42 + .13 * Math.sin(x / 27 + a) + .07 * Math.sin(x / 11))))
      if (giorno) { g.strokeStyle = 'rgba(112,146,198,.6)'; g.lineWidth = .8; g.beginPath(); for (let x = 1; x < w; x += 3) g.lineTo(x, bordo(x) - alto(x)); g.stroke() }
      if (intera) { g.save(); g.clip(manto); g.globalCompositeOperation = 'multiply'; alone(g, casa - 8, 2 - base(casa), 78, '255,196,110', .75); g.restore() }
      if (v.materia > 0) {
        // Le onde lasciate dal vento.
        g.save(); g.clip(manto); g.globalAlpha = v.materia; g.lineWidth = .28; g.lineCap = 'round'
        for (let i = 0; i < w / 9; i++) { const x = (i * .618 % 1) * (w - 60) + 16, u = .16 + (i * .377 % 1) * .7, l = 9 + (i * .71 % 1) * 20; for (const [q, c] of [[0, giorno ? 'rgba(120,156,212,.5)' : 'rgba(96,132,196,.5)'], [.42, 'rgba(255,255,255,.75)']] as [number, string][]) { g.strokeStyle = c; g.beginPath(); for (let k = 0; k <= l; k += 2) g.lineTo(x + k, bordo(x + k) - alto(x + k) * (1 - u) + Math.sin(k / 4.4 + i) * .5 + q); g.stroke() } }
        g.restore()
      }
      // Granelli che si accendono uno dopo l'altro, col tempo e col mouse.
      for (const [x, u, l, f] of lustri) if (x > v.x - 4 && x < v.x + v.w + 4) Q.luccichio(g, x, bordo(x) - alto(x) * (1 - u), l * (.75 + .5 * v.grana), Math.max(0, Math.sin(t * .9 + f + luce.x / 46)) ** 9, giorno ? '120,170,240' : '255,255,255')
      for (const [x, l, s, q] of punte) {
        const y = bordo(x) + sotto(x) - 1.2
        g.fillStyle = giorno ? verticale(g, y, y + l, 'rgba(150,182,226,.95)', 'rgba(120,160,215,.4)') : verticale(g, y, y + l, 'rgba(214,230,252,.95)', 'rgba(150,186,232,.35)')
        g.beginPath(); g.moveTo(x - s, y); g.quadraticCurveTo(x - s * .3, y + l * .5, x, y + l); g.quadraticCurveTo(x + s * .3, y + l * .5, x + s, y); g.fill(); g.fillStyle = 'rgba(255,255,255,.75)'; g.fillRect(x - s * .45, y, .5, l * .55)
        if (v.materia > 0) {
          // Dentro il ghiacciolo la luce si spezza, e in punta c'è una goccia.
          g.save(); g.globalAlpha = v.materia; g.fillStyle = 'rgba(96,150,222,.55)'; g.beginPath(); g.moveTo(x + s * .15, y + .3); g.quadraticCurveTo(x + s * .34, y + l * .4, x + s * .04, y + l * .82); g.quadraticCurveTo(x - s * .02, y + l * .4, x + s * .15, y + .3); g.fill()
          g.strokeStyle = 'rgba(255,255,255,.8)'; g.lineWidth = .14; for (const k of [.22, .42, .6]) linea(g, x - s * (.5 - k * .5), y + l * k, x + s * (.1 - k * .1), y + l * k + .5); const c = .34 + .3 * ((q + t * .06) % 1); g.fillStyle = giorno ? 'rgba(110,160,226,.9)' : 'rgba(206,230,255,.92)'; cerchio(g, x, y + l + c * .5, c * .8, c); g.fillStyle = '#fff'; cerchio(g, x - c * .25, y + l + c * .3, c * .24); g.restore()
        }
      }
      sparsi(g, v, false)
      if (intera) { gelo(g, v, w, F); neve(.4, 2) }
      dettagli(g, t, v)
      for (const p of polvere) { g.globalAlpha = Math.min(1, p.l * 1.6) * .9; g.drawImage(fiocco.di(3), p.x - p.d / 2, p.y - p.d / 2, p.d, p.d) } g.globalAlpha = 1
    },
    tocca(x, y, vx, vy) {
      luce.x = x; luce.y = y
      for (const p of fiocchi) { const d = Math.hypot(p.x - x, p.y - y); if (d < 90) { const f = (1 - d / 90) ** 2 * .4; p.vx += vx * f; p.vy += vy * f } }
      if (x > 0 && x < w && y > bordo(x) - alto(x) - 12 && y < 14 && Math.abs(vx) + Math.abs(vy) > 40) scava(x, 13, .17, 3, vx * .22)
    },
    tasto(x) { scava(x, 7, .12, 5, 0) },
    soffio() { raffica = 260; for (let x = 12; x < w - 8; x += 8) scava(x, 9, .24 * r(), 2, tra(r, 60, 210)) },
  }
}

function primavera(m: Mondo): Scena {
  const { w, R, T, intera, giorno } = m, { bordo, coda, fetta } = profilo(m), r = caso(5), n = Math.ceil(w / 6) + 2, P = new Float32Array(n), V = new Float32Array(n), e = lim(w / 736, .7, 1.1), c0 = Math.min(1, T / 24), su = m.basso ? .54 : 1, fiore = m.basso ? .8 : 1
  let fronte = 1e4, petali: { x: number; y: number; vx: number; vy: number; a: number; g: number; l: number }[] = []
  const piega = (x: number) => { const i = lim(x / 6 | 0, 0, n - 2), f = x / 6 - i; return P[i] * (1 - f) + P[i + 1] * f }
  const folto = (x: number) => { const u = x / w; return intera ? (.34 + .85 * dosso(u, .13, .095) + .9 * dosso(u, .855, .095) + .45 * dosso(u, .68, .075) + .2 * dosso(u, .5, .05)) * coda(x, R * 1.2) : .5 * c0 * coda(x, R) }
  type Filo = { x: number; h: number; a: number; s: number }
  const erba = ([[4.6, 24, 54, 3, giorno ? ['#2f6b3f', '#3a7a48', '#2a5f38'] : ['#15301f', '#1b3a26', '#112619']], [3.6, 14, intera ? 38 : 26, 2.7, ['#285233', '#31633a', '#204529']], [2.7, 7, intera ? 23 : 20, 2.3, ['#4e8842', '#6aa44a', '#86ba57']]] as [number, number, number, number, string[]][]).map(([p, da, a, s, c]) => {
    const f: Filo[][] = [[], [], []]; for (let x = 4; x < w - 4; x += p * tra(r, .5, 1.5)) f[r() * 3 | 0].push({ x, h: tra(r, da, a) * folto(x) * (intera ? e * (m.basso ? .74 : 1) : 1) + 2.5, a: tra(r, -.45, .45), s: s * tra(r, .7, 1.25) }); return { c, f }
  })
  const punta = (f: Filo) => { const y = bordo(f.x) + 1.5, a = f.a + piega(f.x) * f.h / 36; return [f.x + Math.sin(a) * f.h, y - Math.cos(a) * f.h] as const }
  const prato = (g: G, q: typeof erba[0]) => q.f.forEach((l, j) => {
    g.fillStyle = q.c[j]; g.beginPath()
    for (const f of l) { const y = bordo(f.x) + 1.5, cx = f.x + f.a * .12 * f.h, cy = y - f.h * .56; g.moveTo(f.x - f.s / 2, y); g.quadraticCurveTo(cx - f.s * .3, cy, ...punta(f)); g.quadraticCurveTo(cx + f.s * .3, cy, f.x + f.s / 2, y) }
    g.fill()
  })
  const foglia = (g: G, x: number, y: number, a: number, l: number, c: string) => { const sx = Math.sin(a), sy = -Math.cos(a), px = -sy * l * .27, py = sx * l * .27; g.fillStyle = c; g.beginPath(); g.moveTo(x, y); g.quadraticCurveTo(x + sx * l * .45 + px, y + sy * l * .45 + py, x + sx * l, y + sy * l); g.quadraticCurveTo(x + sx * l * .45 - px, y + sy * l * .45 - py, x, y); g.fill() }

  type Fiore = 'margherita' | 'papavero' | 'ranuncolo' | 'lavanda'
  const FIORI = {
    margherita: figura(30, 30, g => {
      const r = caso(51); g.translate(15, 15); g.scale(1, .84)
      for (let j = 0; j < 2; j++) for (let i = 0; i < 13; i++) { g.save(); g.rotate(i / 13 * 6.283 + j * .24 + (r() - .5) * .1); const l = tra(r, 12, 14) - j * 1.5; g.fillStyle = verticale(g, -2, -l, ...(j ? ['#cfc3a6', '#fffdf6', '#ffffff'] : ['#8f8b86', '#d5d2cd', '#e9e6e0'])); g.beginPath(); g.moveTo(0, -1.5); g.bezierCurveTo(2.4, -l * .45, 2.6, -l * .98, .6, -l); g.quadraticCurveTo(0, -l + 1.2, -.6, -l); g.bezierCurveTo(-2.6, -l * .98, -2.4, -l * .45, 0, -1.5); g.fill(); g.strokeStyle = 'rgba(84,70,58,.5)'; g.lineWidth = .32; g.stroke(); g.restore() }
      const c = g.createRadialGradient(-1.3, -1.6, .3, 0, 0, 4.7); c.addColorStop(0, '#ffe09a'); c.addColorStop(.5, '#ffb23f'); c.addColorStop(1, '#a9560f'); g.fillStyle = c; cerchio(g, 0, 0, 4.5); g.fillStyle = 'rgba(110,50,5,.5)'; for (let i = 0; i < 26; i++) { const d = Math.sqrt(i / 26) * 3.9; g.fillRect(Math.cos(i * 2.4) * d - .3, Math.sin(i * 2.4) * d - .3, .6, .6) }
    }),
    papavero: figura(26, 26, g => {
      g.translate(13, 13); g.scale(1, .8)
      for (const [a, c] of [[0, '#c23a33'], [1.6, '#d64a3c'], [-1.6, '#da5040'], [3.14, '#ee6a4c']] as [number, string][]) { g.save(); g.rotate(a); const s = g.createRadialGradient(0, -1, 1, 0, -6, 9.5); s.addColorStop(0, '#6d1a22'); s.addColorStop(.45, c); s.addColorStop(1, '#ff9d78'); g.fillStyle = s; g.beginPath(); g.moveTo(0, 1); g.bezierCurveTo(11, -1, 11, -12, 3.4, -12); g.quadraticCurveTo(0, -10.8, -3.4, -12); g.bezierCurveTo(-11, -12, -11, -1, 0, 1); g.fill(); g.restore() }
      g.fillStyle = '#1b0d15'; cerchio(g, 0, 0, 2.6); g.fillStyle = '#ffcf70'; for (let i = 0; i < 10; i++) g.fillRect(Math.cos(i * .63) * 3.7 - .4, Math.sin(i * .63) * 3.7 - .4, .8, .8)
    }),
    ranuncolo: figura(14, 14, g => { g.translate(7, 7); g.scale(1, .85); for (let i = 0; i < 5; i++) { g.save(); g.rotate(i * 1.257); g.fillStyle = verticale(g, 0, -6.5, '#d98a1c', '#ffc94f', '#ffe08a'); cerchio(g, 0, -3.6, 2.7, 3); g.restore() } g.fillStyle = '#b8690f'; cerchio(g, 0, 0, 1.4) }),
    lavanda: figura(12, 36, g => { for (let i = 0; i < 12; i++) for (const v of [-1, 1, 0]) { g.fillStyle = ['#7566bd', '#9385dc', '#b4a8f0'][v + 1]; cerchio(g, 6 + v * (2.5 - i * .13), 34 - i * 2.75 - (v ? 0 : 1.2), 2 - i * .07, 1.55, v * .5) } }),
  }
  type Pianta = { c: Fiore; x: number; h: number; a: number; t: number; d: number; f: number[][]; tx: number; ty: number }
  const D: Record<Fiore, number[][]> = {
    margherita: [[.082, 62], [.115, 88], [.15, 74], [.186, 54], [.79, 68], [.832, 95], [.87, 78], [.912, 60], [.515, 19], [.43, 14]], papavero: [[.638, 44], [.67, 58], [.704, 40], [.738, 52], [.232, 42]],
    ranuncolo: [[.21, 31], [.262, 27], [.295, 20], [.6, 25], [.945, 38], [.966, 27], [.043, 25], [.56, 17]], lavanda: [[.028, 40], [.05, 52], [.066, 36], [.76, 44], [.774, 34], [.545, 24], [.935, 30]],
  }
  const piante: Pianta[] = []
  if (intera) for (const c of Object.keys(D) as Fiore[]) for (const [u, h0] of D[c]) {
    const h = h0 * e * (h0 > 30 ? su : .5 + su / 2), d = { margherita: h0 < 30 ? 13 : tra(r, 22, 27), papavero: tra(r, 15, 19), ranuncolo: tra(r, 8.5, 11), lavanda: h0 * .24 }[c] * e * fiore
    piante.push({ c, x: u * w, h, a: tra(r, -.13, .13), t: tra(r, -.25, .25), d, f: h0 < 28 ? [] : [[.2, 1, tra(r, 15, 23)], [.33, -1, tra(r, 14, 22)], [.5, 1, tra(r, 11, 16)], [.66, -1, tra(r, 7, 11)]].slice(0, h0 > 60 ? 4 : 3).map(([a, b, l]) => [a, b, l * e * (.4 + .6 * su)]), tx: u * w, ty: -h })
  }
  piante.sort((a, b) => b.h - a.h)
  const gambo = (p: Pianta) => { const y = bordo(p.x) + 1, a = p.a + piega(p.x) * p.h / 58, cx = p.x + p.a * .1 * p.h, cy = y - p.h * .58, x = p.x + Math.sin(a) * p.h, z = y - Math.cos(a) * p.h; return { a, y, cx, cy, x, z, su: (f: number) => { const u = 1 - f; return [u * u * p.x + 2 * u * f * cx + f * f * x, u * u * y + 2 * u * f * cy + f * f * z] as const } } }
  const pianta = (g: G, p: Pianta, k: number) => {
    const s = gambo(p); p.tx = s.x; p.ty = s.z; g.strokeStyle = '#4c8540'; g.lineWidth = p.h > 40 ? 1.8 : 1.2; g.beginPath(); g.moveTo(p.x, s.y); g.quadraticCurveTo(s.cx, s.cy, s.x, s.z); g.stroke()
    for (const [f, v, l] of p.f) foglia(g, ...s.su(f), s.a + v * 1.05, l, v > 0 ? '#66a04c' : '#3f7239')
    const q = FIORI[p.c], h = p.d * q.H / q.W; g.save(); g.translate(s.x, s.z); g.rotate(s.a * .9 + p.t); g.drawImage(q.di(k * p.d / q.W), -p.d / 2, p.c === 'lavanda' ? -h * .86 : -h / 2, p.d, h); g.restore()
  }
  const pendenti: [number, number, number, string][] = [], ciuffi: [number, number, number, string][] = [], tralci: [number, number, number, number, string][][] = []
  for (let x = 8; x < w - 8; x += tra(r, 3, 10)) if (r() < .25 + folto(x) * .6) pendenti.push([x, Math.PI + tra(r, -.7, .7), tra(r, 4, 6 + 5 * folto(x)) * (intera ? 1 : .7), scelto(r, ['#3f7239', '#2b5832', '#5b9447'])])
  if (intera) {
    for (let x = 9; x < w - 9; x += tra(r, 3, 8)) if (r() < folto(x) * .95) ciuffi.push([x, tra(r, -1.15, 1.15), tra(r, 13, 33) * e * Math.min(1, folto(x)) ** .7, scelto(r, ['#2b5832', '#366b3b', '#4a8240', '#5b9447'])])
    for (const u of [.06, .11, .172, .215, .655, .71, .79, .845, .9, .945]) tralci.push(Array.from({ length: 3 + r() * 4 | 0 }, (_, i) => [u * w + Math.sin(i * .8 + u * 40) * 1.6, 2.5 + i * 2.9, i % 2 ? 2.1 : 4.2, tra(r, 4, 6), i % 3 ? '#4e8842' : '#6aa44a']))
  }
  const ali = (giorno ? ['#efe3c4', '#ffb23f', '#86b6ea'] : ['#f6f2e8', '#ffb23f', '#a9cdf5']).map(c => figura(13, 17, (g, d) => {
    const s = g.createLinearGradient(0, 9, 13, 4); ([[0, '#4a3226'], [.22, c], [.82, c], [1, '#2b1d18']] as [number, string][]).forEach(x => s.addColorStop(...x)); g.fillStyle = s
    g.beginPath(); g.moveTo(0, 8.5); g.bezierCurveTo(2, 1, 11, -2, 12.5, 2); g.bezierCurveTo(13.5, 7, 7, 9.5, 0, 9.2); g.fill(); g.beginPath(); g.moveTo(0, 9); g.bezierCurveTo(6, 9, 10.5, 11, 9.3, 14); g.bezierCurveTo(8, 17.5, 2, 15, 0, 10); g.fill()
    if (d) { g.globalAlpha = d; g.strokeStyle = 'rgba(43,29,24,.7)'; g.lineWidth = .18; for (const [x, y] of [[11, 1.6], [11.6, 4], [9.6, 6.6], [8.6, 12], [6.4, 14.4]]) linea(g, 0, 9, x, y); g.fillStyle = '#fff'; for (const [x, y] of [[11.4, 1.7], [11.9, 3.4], [11, 5.6], [8.4, 13.6]]) cerchio(g, x, y, .32) }
  }))
  const mete = piante.filter(p => p.h > 36 * e * su && p.c !== 'lavanda')
  const volanti = mete.length ? [0, 1, 2, 3].map(i => ({ i, x: w * [.27, .6, .45, .74][i], y: [-96, -88, -66, -104][i] * e, vx: 0, vy: 0, f: i * 2, meta: mete[(i * 5 + 2) % mete.length], posa: 0 })) : []
  const lucciola = figura(16, 16, g => { alone(g, 8, 8, 8, AMBRA, .9); alone(g, 8, 8, 2.6, '255,240,200', 1) }), luci = intera && !giorno ? Array.from({ length: Math.round(w / 52) }, () => [tra(r, 4, w - 4), tra(r, -125, -14), r() * 6.28]) : []

  // Nel prato: un nido, una lumaca sul suo sasso, un bruco su un rametto, una libellula, una coccinella sullo stelo. Lumaca e bruco hanno il colore dell'erba: stanno più in
  // alto, contro il cielo. Da vicino anche la rugiada sulle foglie e sui fili, il polline, le formiche in fila.
  const orlo = giorno ? ['rgba(255,253,246,.55)', 'rgba(255,255,255,.9)', 1.2] as const : ['rgba(6,12,8,.75)', 'rgba(255,240,206,.85)', 3] as const
  const fg = { nido: foglio(9, 10, 18, 14, orlo), lumaca: foglio(12, 17, 24, 21, orlo), bruco: foglio(14, 18, 28, 23, orlo), libellula: foglio(12, 10, 20, 19), goccia: foglio(4, 5, 8, 9), coccinella: foglio(4, 4, 9, 7) }
  const sasso = (g: G) => { g.fillStyle = verticale(g, -7, 1, giorno ? '#b9bcb6' : '#8f969a', giorno ? '#8d918c' : '#596064', giorno ? '#6b6f6b' : '#2c3134'); g.beginPath(); g.moveTo(-8, 1.5); g.quadraticCurveTo(-8.6, -3.6, -4.6, -5.6); g.quadraticCurveTo(-.4, -7.2, 4.4, -5.8); g.quadraticCurveTo(8.4, -4.4, 8.2, 1.5); g.closePath(); g.fill(); g.fillStyle = '#5b8f45'; for (const [x, y, a, b] of [[-6, -2.2, 1.7, .8], [-4.6, -3.2, 1.1, .6], [6.3, -1.6, 1.3, .7]]) cerchio(g, x, y, a, b, x < 0 ? -.8 : .7) }
  const rametto = (g: G) => { g.lineCap = 'round'; g.strokeStyle = giorno ? '#6b4b34' : '#8a6a4e'; g.lineWidth = 1.2; g.beginPath(); g.moveTo(-9, 3); g.quadraticCurveTo(-6, -5, 0, -7.2); g.quadraticCurveTo(5, -9, 10.5, -8.6); g.stroke(); g.lineWidth = .7; linea(g, -5.4, -3.6, -8.4, -7.4); g.fillStyle = '#7fb457'; cerchio(g, -8.6, -8, 1.9, .9, -.9) }
  const stille = Array.from({ length: Math.round(w / 15) }, () => [r() * w, tra(r, -58, -4), tra(r, .18, .42), r() * 6.28])
  const goccia = (g: G, x: number, y: number, l: number) => { const s = g.createRadialGradient(x - l * .3, y - l * .35, l * .1, x, y, l); s.addColorStop(0, 'rgba(255,255,255,.95)'); s.addColorStop(.35, 'rgba(205,236,240,.55)'); s.addColorStop(1, 'rgba(120,190,170,.35)'); g.fillStyle = s; cerchio(g, x, y, l * .9, l); g.fillStyle = '#fff'; cerchio(g, x - l * .32, y - l * .4, l * .2) }
  const bagnati = erba[2].f.flat().filter((_, i) => i % 5 === 0), stelo = piante.find(p => p.c === 'margherita' && Math.abs(p.x - w * .87) < 2), fila = Array.from({ length: intera ? 11 : 16 }, (_, i) => i * 5.4 + tra(r, -.8, .8))
  const dettagli = (g: G, t: number, v: Sguardo) => {
    g.save()
    if (v.materia > 0) {
      // Le venature delle foglie, la peluria degli steli, il polline nell'aria.
      g.save(); g.globalAlpha = v.materia; g.lineCap = 'round'
      for (const p of piante) { const s = gambo(p); g.strokeStyle = 'rgba(206,236,176,.42)'; g.lineWidth = .1; for (let f = .08; f < .94; f += .026) { const [x, y] = s.su(f), l = f * 40 % 2 < 1 ? 1 : -1; linea(g, x + l * .7, y, x + l * 1.35, y - .4) } for (const [f, o, l] of p.f) { const [x, y] = s.su(f), a = s.a + o * 1.05, sx = Math.sin(a), sy = -Math.cos(a); g.strokeStyle = 'rgba(214,240,170,.75)'; g.lineWidth = .2; linea(g, x, y, x + sx * l * .92, y + sy * l * .92); g.lineWidth = .11; for (let u = .2; u < .85; u += .13) for (const q of [-1, 1]) { const b = a + q * .7, z = l * .24 * (1 - Math.abs(u - .45)); linea(g, x + sx * l * u, y + sy * l * u, x + sx * l * u + Math.sin(b) * z, y + sy * l * u - Math.cos(b) * z) } } }
      for (const [x, y, l, f] of stille) { const X = (x + t * 5 + Math.sin(t * .6 + f) * 9) % w, Y = y + Math.sin(t * .8 + f) * 5; g.globalAlpha = v.materia * velo(v, X, Y); g.fillStyle = giorno ? '#c9a93c' : '#f4e9a6'; cerchio(g, X, Y, l); if (v.segni > 0) { g.strokeStyle = g.fillStyle; g.lineWidth = .06; for (let i = 0; i < 6; i++) linea(g, X, Y, X + Math.cos(i * 1.05) * l * 1.7, Y + Math.sin(i * 1.05) * l * 1.7) } } g.restore()
    }
    if (intera) {
      posa(g, w * .335, bordo(w * .335) - 1.4, 1.35 * e, () => fg.nido(g, v.materia, t, [3.4, 16], (g, t) => Q.nido(g, t, v)))
      posa(g, w * .405, bordo(w * .405) - 1.6, 1.1 * e, () => fg.lumaca(g, v.materia, t, [.8, 24], (g, t) => { sasso(g); posa(g, 0, -5.8, 1, () => Q.lumaca(g, t, v)) }))
      posa(g, w * .59, bordo(w * .59) - 3, 1.15 * e, () => fg.bruco(g, v.materia, t, [1.6, 24], (g, t) => { rametto(g); g.save(); g.translate(2.6, -7.9); g.rotate(-.16); Q.bruco(g, t, v); g.restore() }))
      posa(g, w * .47 + Math.sin(t * .5) * 12, -40 * e + Math.sin(t * .9) * 4, .95 * e, () => fg.libellula(g, v.materia, t, [38, 5], (g, t) => { g.save(); g.rotate(-.2); Q.libellula(g, t, v, giorno); g.restore() }))
      // La foglia lunga con la goccia grande in punta.
      const x = w * .487, y = bordo(x), a = piega(x) * 4; g.fillStyle = '#6aa44a'; g.beginPath(); g.moveTo(x - 1.1, y + 1); g.quadraticCurveTo(x + a, y - 19 * e, x + (9 + a) * e, y - 12.5 * e); g.quadraticCurveTo(x + (3 + a) * e, y - 13 * e, x + 1.3, y + 1); g.fill(); g.globalAlpha = v.grana; if (v.grana > 0) posa(g, x + (9 + a) * e, y - 9.6 * e, e, () => fg.goccia(g, v.materia, t, FERMA, g => Q.goccia(g, 1.9, v, giorno)))
    } else posa(g, w * .62, bordo(w * .62) - .8, .7, () => fg.lumaca(g, v.materia, t, [.8, 24], (g, t) => Q.lumaca(g, t, v)))
    g.globalAlpha = v.grana
    if (v.grana > 0) bagnati.forEach((f, i) => { const [x, y] = punta(f); goccia(g, x, y + .5, .42 + (i % 3) * .12) })
    if (v.grana > 0) for (const p of piante) { const s = gambo(p); for (const [f, v, l] of p.f) { const [x, y] = s.su(f), a = s.a + v * 1.05; goccia(g, x + Math.sin(a) * l * .8, y - Math.cos(a) * l * .8, .8); goccia(g, x + Math.sin(a) * l * .5 + .6, y - Math.cos(a) * l * .5, .5) } }
    g.globalAlpha = 1
    if (stelo) {
      const s = gambo(stelo), q = .5 + .06 * Math.sin(t * .35), [x, y] = s.su(q), [x1, y1] = s.su(q + .03)
      g.save(); g.translate(x, y); g.rotate(Math.atan2(y1 - y, x1 - x) + (Math.cos(t * .35) < 0 ? Math.PI : 0)); g.translate(0, -1.4); fg.coccinella(g, v.materia, t, FERMA, g => {
      g.strokeStyle = '#15100e'; g.lineWidth = .2; for (const u of [-1, 0, 1]) linea(g, u, .5, u * 1.3, 1.5); linea(g, 1.9, -.4, 2.7, -1); linea(g, 1.9, -.2, 2.9, -.4)
      g.fillStyle = '#15100e'; cerchio(g, 1.7, .1, .75, .7); g.fillStyle = '#d8301f'; g.beginPath(); g.ellipse(0, .5, 1.9, 1.75, 0, Math.PI, 0); g.fill()
      g.fillStyle = '#15100e'; for (const [a, b] of [[-.9, -.1], [.1, -.7], [.8, 0], [-.2, .1]]) cerchio(g, a, b, .27); g.fillStyle = 'rgba(255,255,255,.75)'; cerchio(g, .5, -.95, .3, .14, .4); g.fillStyle = '#fff'; cerchio(g, 1.9, -.2, .16) }); g.restore()
    }
    if (v.grana <= 0) { g.restore(); return }
    g.globalAlpha = v.grana; const da = w * (intera ? .37 : .1), lungo = w * (intera ? .2 : .8)
    g.fillStyle = giorno ? '#2a1712' : '#c98a5e'; g.strokeStyle = giorno ? '#2a1712' : '#c98a5e'; g.lineWidth = .11
    for (const [i, o] of fila.entries()) {
      const x = da + (o * (intera ? 1 : lungo / 86) + t * 3.2) % lungo, y = bordo(x) + 3.4 + Math.sin(x / 7) * .5, p = t * 14 + i
      cerchio(g, x - .75, y, .5, .36); cerchio(g, x, y - .05, .28, .24); cerchio(g, x + .55, y - .1, .32, .28)
      for (const u of [-1, 0, 1]) { const z = Math.sin(p + u * 2) * .22; linea(g, x + u * .18, y, x + u * .5 + z, y + .75); linea(g, x + u * .18, y, x + u * .5 - z, y - .65) }
      linea(g, x + .8, y - .2, x + 1.15, y - .65); if (i % 4 === 1) { g.save(); g.fillStyle = '#86ba57'; g.beginPath(); g.ellipse(x + .4, y - 1.15, .95, .45, -.4, 0, 7); g.fill(); g.restore() }
    }
    g.restore()
  }
  return {
    piante: piante.map(p => ({ x: p.x, h: p.h })),
    passo(dt, t) {
      fronte += dt * 640
      for (let i = 0; i < n; i++) { const x = i * 6, q = (Math.sin(t * 1.15 - x * .011) + .5 * Math.sin(t * 2.4 - x * .029)) * .085; V[i] = lim(V[i] + ((q - P[i]) * 40 - V[i] * 3 + ((P[i - 1] ?? P[i]) + (P[i + 1] ?? P[i]) - 2 * P[i]) * 70 + 90 * dosso(x, fronte, 55)) * dt, -11, 11) }
      for (let i = 0; i < n; i++) P[i] = lim(P[i] + V[i] * dt, -1.15, 1.15)
      for (const o of volanti) {
        if (o.posa > 0) { o.posa -= dt; o.x = o.meta.tx; o.y = o.meta.ty - 2; o.f += dt * 3; if (o.posa <= 0) { o.meta = scelto(r, mete); o.vy = -50 } continue }
        const dx = o.meta.tx - o.x, dy = o.meta.ty - 4 - o.y, d = Math.hypot(dx, dy) || 1, v = o.i === 3 ? 72 : 44
        o.vx += (dx / d * v - o.vx) * dt * 1.7 + Math.sin(t * 4.3 + o.i * 2) * 95 * dt; o.vy += (dy / d * v - o.vy) * dt * 1.7 + Math.cos(t * 6.1 + o.i) * 150 * dt; o.x += o.vx * dt; o.y += o.vy * dt; o.f += dt * (o.i === 3 ? 60 : 15); if (d < 6) o.posa = tra(r, 1.2, 3.5)
      }
      petali = petali.filter(p => (p.l -= dt) > 0); for (const p of petali) { p.vx += (30 - p.vx) * dt * .8; p.vy += (26 + Math.sin(t * 3 + p.a) * 40 - p.vy) * dt * 1.4; p.x += p.vx * dt; p.y += p.vy * dt; p.a += p.g * dt }
    },
    disegna(g, t, v) {
      if (intera && !giorno) alone(g, w * .5, -20, Math.min(w * .5, 330), '70,110,90', .16)
      if (intera) { prato(g, erba[0]); for (const p of piante) if (p.c === 'lavanda') pianta(g, p, v.k) }
      prato(g, erba[1]); for (const [x, a, l, c] of ciuffi) foglia(g, x, bordo(x) + 1, a + piega(x) * l / 42, l, c)
      for (const p of piante) if (p.c !== 'lavanda') pianta(g, p, v.k)
      g.fillStyle = '#2b5832'; g.fill(fetta(x => (2.4 + 1.4 * Math.sin(x / 7)) * coda(x, 8), x => Math.max(2.3, 2 + 1.3 * Math.sin(x / 9 + 1)) * coda(x, 8))); prato(g, erba[2])
      for (const [x, a, l, c] of pendenti) foglia(g, x, bordo(x), a + piega(x) * .3, l, c)
      for (const q of tralci) for (const [x, y, a, l, c] of q) foglia(g, x + piega(x) * y * .35, y, a + piega(x) * .4, l, c)
      dettagli(g, t, v)
      for (const p of petali) { g.save(); g.globalAlpha = Math.min(1, p.l) * velo(v, p.x, p.y); g.translate(p.x, p.y); g.rotate(p.a); g.scale(1, .35 + .65 * Math.abs(Math.cos(p.a * 1.7))); g.fillStyle = giorno ? '#e9dfc6' : '#fbf8f0'; cerchio(g, 0, 0, 4.2, 1.9); g.restore() }
      for (const o of volanti) {
        const chiaro = velo(v, o.x, o.y); g.save(); g.translate(o.x, o.y); g.scale(e * fiore, e * fiore); g.globalAlpha = chiaro
        if (o.i < 3) {
          g.rotate(lim(o.vx / 90, -.6, .6) * (o.posa > 0 ? .3 : 1)); const s = .22 + .78 * Math.abs(Math.sin(o.f))
          for (const u of [-1, 1]) { g.save(); g.scale(u * s, 1); g.drawImage(ali[o.i].di(v.k, v.materia), 0, -8, 10.5, 13.7); g.restore() } g.fillStyle = '#2b1d18'; cerchio(g, 0, 1, .9, 4.4)
          if (v.materia > 0) { g.globalAlpha = v.materia * chiaro; g.strokeStyle = '#2b1d18'; g.lineWidth = .22; for (const u of [-1, 1]) { g.beginPath(); g.moveTo(0, -3); g.quadraticCurveTo(u * .6, -6, u * 2.4, -7); g.stroke(); cerchio(g, u * 2.4, -7, .32) } }
        } else {
          g.scale(o.vx < 0 ? -1 : 1, 1); g.rotate(.15); g.globalAlpha = .6 * chiaro; g.fillStyle = giorno ? '#b9cce4' : '#e6f0ff'; for (const u of [-.5, .35]) cerchio(g, -.6 + u * 2, -4.2, 1.7, 3.9, u + Math.sin(o.f) * .35)
          g.globalAlpha = chiaro; g.fillStyle = '#ffb23f'; cerchio(g, 0, 0, 5, 3.4); g.save(); g.clip(); g.fillStyle = '#24170f'; g.fillRect(-2.6, -4, 1.7, 8); g.fillRect(.6, -4, 1.7, 8); g.restore(); g.fillStyle = '#24170f'; cerchio(g, 4.6, -.3, 2)
          if (v.materia > 0) { g.globalAlpha = v.materia * chiaro; g.strokeStyle = '#24170f'; g.lineWidth = .3; linea(g, 5.4, -1.8, 7, -3.4); linea(g, 5.9, -1.4, 7.9, -2.4); for (const u of [-1.4, .8, 2.6]) linea(g, u, 3, u - .5, 5); g.fillStyle = '#ffd44d'; cerchio(g, -1.9, 5, 1.15, .9); cerchio(g, .4, 5, 1, .8); g.fillStyle = 'rgba(190,110,10,.7)'; for (let i = 0; i < 6; i++) cerchio(g, -2.6 + i * .26 + (i % 2) * .3, 4.7 + (i % 3) * .3, .14); g.fillStyle = 'rgba(230,240,255,.9)'; cerchio(g, 5.3, -.8, .4, .55); g.strokeStyle = 'rgba(255,226,160,.8)'; g.lineWidth = .12; for (let i = 0; i < 9; i++) linea(g, 2.4 + i * .16, -2.6 + i * .5, 3 + i * .16, -3 + i * .5) }
        }
        g.restore()
      }
      for (const [x, y, f] of luci) { const X = x + Math.sin(t * .5 + f) * 14, Y = y + Math.cos(t * .37 + f * 2) * 9; g.globalAlpha = Math.max(0, Math.sin(t * 1.1 + f * 3)) ** 1.6 * velo(v, X, Y); g.drawImage(lucciola.di(v.k), X - 8, Y - 8, 16, 16) } g.globalAlpha = 1
    },
    tocca(x, y, vx) { if (y > -115 && y < 22) for (let i = 0; i < n; i++) V[i] += vx * .0019 * dosso(i * 6, x, 24); for (const o of volanti) if (Math.hypot(o.x - x, o.y - y) < 30) { o.posa = 0; o.meta = scelto(r, mete); o.vy = -130; o.vx += vx * .2 } },
    tasto(x) { const v = r() < .5 ? -1 : 1; for (let i = 0; i < n; i++) V[i] += v * 3.4 * dosso(i * 6, x, 15) },
    soffio() { fronte = -60; for (const p of piante) if (p.c === 'margherita') for (let i = 0; i < 3; i++) petali.push({ x: p.tx, y: p.ty, vx: tra(r, 60, 220), vy: tra(r, -70, 0), a: r() * 6, g: tra(r, -5, 5), l: tra(r, 1.8, 3.4) }) },
  }
}

/** Fin dove arriva il segnaposto («Scrivi a …»): prima di qui la luce è bassa e i pesci non passano. */
const testo = (w: number) => Math.max(w * .4, Math.min(230, w * .66))

function estate(m: Mondo): Scena {
  const { w, R, T, intera, giorno } = m, { bordo, coda, fetta } = profilo(m), r = caso(3), n = Math.ceil(w / 4) + 2, H = new Float32Array(n), V = new Float32Array(n), e = lim(w / 736, .72, 1.1), barca = w * .66, lume = barca + 36 * e, c0 = Math.min(1, T / 24)
  let ora = 0, bolle: { x: number; y: number; v: number; d: number }[] = []
  const onda = (x: number, t: number) => (1.5 * Math.sin(x / 36 - t * 1.25) + Math.sin(x / 15.5 + t * 1.8) + .8 * Math.sin(x / 83 - t * .6)) * (intera ? 1 : .6 * c0)
  const liv = (x: number) => { const i = lim(x / 4 | 0, 0, n - 2), f = x / 4 - i; return (H[i] * (1 - f) + H[i + 1] * f) * (intera ? 1 : .6) }
  const alt = (x: number) => ((intera ? 6 : 4.4 * c0) + liv(x) + onda(x, ora)) * coda(x), dietro = (x: number) => ((intera ? 12 : 8.4 * c0) + .55 * liv(x) + .8 * onda(x + 60, ora * .9)) * coda(x, R * 1.5)
  const pesci = Array.from({ length: intera ? Math.round(w / 76) : 0 }, (_, i) => ({ x: lim(lume + tra(r, -110, 110), testo(w) + 12, w - 30), y: tra(r, .42, .84), v: tra(r, 8, 19) * (i % 2 ? 1 : -1), d: i % 2 ? 1 : -1, s: tra(r, 9, 15), f: r() * 6, u: 0 }))
  const fiocco = punto('255,255,255'), stelle = intera && !giorno ? Array.from({ length: Math.round(w / 22) }, () => [tra(r, 0, w), tra(r, -T + 14, -46), r() ** 3, r() * 6]) : []

  // Sott'acqua: alghe, un polpo, la sabbia con le conchiglie, una stella e un granchio. Da vicino anche i granelli e i pesciolini sotto il pelo dell'acqua. Quello che sta
  // all'altezza delle parole si ritira da lì, come i materiali (`zitto`).
  const fg = { alghe: [0, 1, 2, 3, 4].map(() => foglio(5, 12, 10, 14)), polpo: foglio(9, 9, 18, 20), fondo: foglio(0, 0, w, 12), granchio: foglio(6, 5, 12, 8), bottiglia: foglio(8, 7, 16, 14), gabbiano: foglio(8, 7, 16, 12) }
  const grani = Array.from({ length: Math.round(w * 2.4) }, () => [r() * w, r() ** 1.4 * 4.6, tra(r, .16, .42), r() * 5 | 0]), gusci = [.12, .31, .47, .585, .9].map((u, i) => [u * w, tra(r, 1.6, 2.4), tra(r, -.5, .5), i % 3])
  const nidiata = Array.from({ length: Math.round(w / (intera ? 26 : 15)) }, () => [r(), r(), tra(r, 1.3, 2.2), r() * 6])
  const fondo = (x: number) => m.F - 3.6 - .9 * Math.sin(x / 31) - .5 * Math.sin(x / 11 + 2)
  const dettagli = (g: G, t: number, v: Sguardo) => {
    g.save()
    if (intera) {
      for (const [i, [u, h, c]] of ([[.53, 8, '#3f8f6a'], [.548, 6, '#2f7a5e'], [.835, 9, '#3f8f6a'], [.85, 6.5, '#5aa57a'], [.965, 10, '#2f7a5e']] as [number, number, string][]).entries()) { g.globalAlpha = 1 - .95 * zitto(v, u * w); posa(g, u * w, fondo(u * w) + 1, e, () => fg.alghe[i](g, v.materia, t, [1.1, 28], (g, t) => Q.alga(g, t, h, c, v))) }
      g.globalAlpha = 1 - .95 * zitto(v, w * .605); posa(g, w * .605, m.F * .47, .8 * e, () => fg.polpo(g, v.materia, t, [1.1, 40], (g, t) => Q.polpo(g, t, v))); g.globalAlpha = 1
      posa(g, 0, m.F - 12, 1, () => fg.fondo(g, v.materia, t, FERMA, g => { g.save(); g.translate(0, 12 - m.F)
      g.fillStyle = giorno ? '#e6d3a4' : '#6d5c3c'; g.beginPath(); g.moveTo(0, m.F); for (let x = 0; x <= w; x += 4) g.lineTo(x, fondo(x)); g.lineTo(w, m.F); g.fill()
      const S = giorno ? ['#c9ae74', '#f5e8c6', '#b0935a', '#fff6dd', '#d8a878'] : ['#a58d5e', '#cdb685', '#453a26', '#e6d5a8', '#8e6b4a']; g.globalAlpha = v.grana; if (v.grana > 0) for (const [x, y, l, c] of grani) { g.fillStyle = S[c]; g.beginPath(); g.arc(x, Math.min(m.F, fondo(x) + y), l, 0, 7); g.fill() } g.globalAlpha = 1
      for (const [x, l, a, tipo] of gusci) {
        g.save(); g.translate(x, fondo(x) + .5); g.rotate(a)
        if (tipo < 2) { g.fillStyle = tipo ? '#e9c3ae' : '#f0e2c8'; g.beginPath(); g.moveTo(0, l * .5); g.quadraticCurveTo(-l * 1.2, -l * .1, -l * .7, -l * .7); g.quadraticCurveTo(0, -l * 1.25, l * .7, -l * .7); g.quadraticCurveTo(l * 1.2, -l * .1, 0, l * .5); g.fill(); g.strokeStyle = 'rgba(120,70,50,.6)'; g.lineWidth = .13; for (const u of [-.6, -.3, 0, .3, .6]) linea(g, 0, l * .45, u * l * 1.2, -l * (.92 - u * u * .5)) }
        else { g.fillStyle = '#dcb38e'; g.beginPath(); g.moveTo(-l * 1.3, 0); g.quadraticCurveTo(0, -l * .95, l * .9, -l * .25); g.quadraticCurveTo(l * .8, l * .5, 0, l * .4); g.closePath(); g.fill(); g.strokeStyle = 'rgba(110,66,40,.65)'; g.lineWidth = .15; for (const u of [-.7, -.3, .1, .5]) linea(g, u * l, -l * (.28 + .2 * (u + .7)), u * l + .3, l * .32) }
        g.restore()
      }
      posa(g, w * .7, fondo(w * .7) - .9, .85 * e, () => Q.stella(g, t, v)); g.restore() }, `${m.F} ${v.grana.toFixed(2)}`))
      const gx = w * .38 + Math.sin(t * .5) * 14, gy = fondo(gx) - .7
      posa(g, gx, gy, 1, () => fg.granchio(g, v.materia, t, [1, 63], (g, t) => { const z = Math.sin(t * 9) * .3 * Math.abs(Math.cos(t * .5)); g.strokeStyle = '#b8432a'; g.lineCap = 'round'; g.lineWidth = .32
      for (const u of [-1, 1]) { for (const i of [0, 1, 2]) { const q = u * (1.6 + i * .55) + (i % 2 ? z : -z); linea(g, u * (1 + i * .25), .2, q, -.35 + i * .2, q + u * .5, 1.3) } linea(g, u * 1.6, -.4, u * 2.7, -1.3); g.fillStyle = '#d9573a'; cerchio(g, u * 3, -1.9, .85, .6, u * -.7); g.fillStyle = giorno ? '#e6d3a4' : '#123a44'; forma(g, g.fillStyle as string, u * 3, -1.9, u * 3.7, -2.7, u * 3.15, -2.8) }
      g.fillStyle = '#d9573a'; cerchio(g, 0, -.1, 2, 1.25); g.fillStyle = 'rgba(255,190,160,.6)'; cerchio(g, -.3, -.6, 1.1, .4); g.lineWidth = .2; for (const u of [-.6, .6]) { linea(g, u, -1.1, u * 1.1, -1.9); g.fillStyle = '#120d0a'; cerchio(g, u * 1.1, -2, .28); g.fillStyle = '#fff'; cerchio(g, u * 1.1 - .08, -2.1, .09) } }))
    }
    g.globalAlpha = v.grana; if (v.grana > 0) for (const [i, [a, b, l, f]] of nidiata.entries()) {
      const u = i % 2 ? 1 : -1, x = 10 + (((a * w + u * t * (3 + b * 4)) % (w - 20)) + w - 20) % (w - 20), y = bordo(x) + (intera ? 2 + b * 11 : .2 + b * 5) + Math.sin(t * 1.3 + f) * .5, c = Math.sin(t * 9 + f) * l * .14
      g.save(); g.translate(x, y); g.scale(u, 1); g.fillStyle = giorno ? '#4d8f9c' : '#b9e6ea'; g.beginPath(); g.moveTo(l * .5, 0); g.quadraticCurveTo(l * .1, -l * .3, -l * .3, 0); g.quadraticCurveTo(l * .1, l * .3, l * .5, 0); g.moveTo(-l * .22, 0); g.lineTo(-l * .56, -l * .2 + c); g.lineTo(-l * .56, l * .2 + c); g.fill(); g.fillStyle = '#071c22'; cerchio(g, l * .28, -l * .04, l * .06); g.fillStyle = 'rgba(255,255,255,.6)'; g.fillRect(-l * .1, -l * .03, l * .28, l * .05); g.restore()
    }
    // I pesci grandi, da vicino, hanno squame e pinne.
    g.globalAlpha = v.materia; if (v.materia > 0) for (const p of pesci) { const s = p.s; g.save(); g.translate(p.x, p.y * m.F); g.scale(p.d, 1); g.strokeStyle = 'rgba(8,40,48,.45)'; g.lineWidth = .16; for (let i = 0; i < 5; i++) for (let j = -1; j < 2; j++) { g.beginPath(); g.arc(-s * .12 + i * s * .075, j * s * .055 + (i % 2) * s * .027, s * .035, -1.3, 1.3); g.stroke() } g.beginPath(); g.arc(s * .2, 0, s * .1, -.9, .9); g.stroke(); g.fillStyle = 'rgba(200,240,244,.5)'; g.beginPath(); g.moveTo(s * .06, -s * .14); g.quadraticCurveTo(-s * .06, -s * .27, -s * .16, -s * .22); g.lineTo(-s * .12, -s * .1); g.fill(); g.restore() }
    g.restore()
  }
  const gozzo = (g: G, inc: number, by: number, t: number, v: Sguardo) => {
    g.save(); g.translate(barca, by + 3); g.rotate(inc); g.scale(e, e); g.strokeStyle = '#76849f'; g.lineWidth = 1.2; g.lineCap = 'round'; g.beginPath(); g.moveTo(22, -9); g.quadraticCurveTo(25, -31, 36, -28); g.lineTo(36, -25.5); g.stroke(); g.lineWidth = .8; linea(g, -3, -15, -33, -33)
    g.strokeStyle = giorno ? 'rgba(70,90,120,.6)' : 'rgba(200,215,240,.45)'; g.lineWidth = .5; g.beginPath(); g.moveTo(-33, -33); g.quadraticCurveTo(-36, -14, -34, 0); g.stroke()
    g.fillStyle = '#10172b'; g.beginPath(); g.moveTo(-1, -6); g.quadraticCurveTo(-2, -18.5, 4.5, -18.5); g.quadraticCurveTo(10.5, -18, 10, -6); g.fill(); cerchio(g, 4.2, -21.2, 3); g.fillStyle = '#d9a75c'; cerchio(g, 4.2, -22.6, 5.6, 1.3); g.beginPath(); g.ellipse(4.2, -23.6, 3, 2.2, 0, Math.PI, 0); g.fill()
    g.strokeStyle = '#10172b'; g.lineWidth = 2.4; linea(g, 2, -14.5, -4, -14.5); g.strokeStyle = 'rgba(255,196,110,.85)'; g.lineWidth = .9; g.beginPath(); g.moveTo(10, -7.5); g.quadraticCurveTo(10.6, -17.6, 5.6, -18.4); g.stroke()
    g.fillStyle = verticale(g, -10, 5, '#46588a', '#1b2546'); g.beginPath(); g.moveTo(-27, -9.5); g.quadraticCurveTo(-22, 4, -11, 5); g.lineTo(13, 5); g.quadraticCurveTo(24, 3.5, 30, -12); g.quadraticCurveTo(6, -5, -27, -9.5); g.fill()
    g.strokeStyle = '#eef3ff'; g.lineWidth = 1.5; g.beginPath(); g.moveTo(-27, -9.5); g.quadraticCurveTo(6, -5, 30, -12); g.stroke(); g.strokeStyle = '#d8604a'; g.lineWidth = 1.3; g.beginPath(); g.moveTo(-24.6, -6); g.quadraticCurveTo(6, -1.6, 27.6, -7.6); g.stroke(); Q.barca(g, t, v)
    forma(g, '#3a4767', 32, -22, 34.4, -26, 37.6, -26, 40, -22); alone(g, 36, -20, 30, '255,205,120', giorno ? .5 : .95); g.fillStyle = '#fff4d6'; cerchio(g, 36, -20.4, 2.7, 2.9); g.restore()
  }
  return {
    passo(dt, t) {
      ora = t
      for (let s = 0; s < 2; s++) { const d = dt / 2; for (let i = 0; i < n; i++) V[i] += (((H[i - 1] ?? H[i]) + (H[i + 1] ?? H[i]) - 2 * H[i]) * 1150 - H[i] * 7 - V[i] * 1.15) * d; for (let i = 0; i < n; i++) H[i] = lim(H[i] + V[i] * d, -9, 15) }
      for (const p of pesci) { p.u *= Math.exp(-dt * 1.7); p.f += dt * (5 + Math.abs(p.v) * .3 + p.u * 16); p.x += p.v * (1 + p.u * 6) * dt; if ((p.x - lume) * Math.sign(p.v) > 120 || (p.x > w - 30 && p.v > 0) || (p.x < testo(w) + 12 && p.v < 0)) p.v *= -1; p.d += (Math.sign(p.v) - p.d) * dt * 5; p.y = lim(p.y + Math.sin(p.f * .11) * .05 * dt, .36, .86) }
      bolle = bolle.filter(b => (b.y -= b.v * dt) > bordo(b.x) - 3); for (const b of bolle) b.x += Math.sin(b.y * .3) * 6 * dt
    },
    disegna(g, t, v) {
      const F = m.F, cresta = giorno ? 'rgba(66,150,164,.9)' : 'rgba(165,232,235,.8)'
      if (!intera) {
        // In corso: il pelo dell'acqua, che sfuma nel campo prima del testo.
        g.fillStyle = giorno ? verticale(g, -14, 0, '#bfe2e6', '#8ccbd3') : verticale(g, -14, 0, '#4a9aa3', '#1b5560'); g.fill(fetta(dietro, x => -alt(x) + 1))
        g.fillStyle = giorno ? verticale(g, -6, 11, 'rgb(150,208,217)', 'rgba(176,222,229,.97)', 'rgba(200,232,236,0)') : verticale(g, -6, 11, 'rgb(34,112,124)', 'rgba(21,78,90,.97)', 'rgba(12,44,54,0)'); g.fill(fetta(alt, () => 11))
        dettagli(g, t, v)
        g.strokeStyle = cresta; g.lineWidth = 1.3; g.beginPath(); for (let x = 1; x < w; x += 3) g.lineTo(x, bordo(x) - alt(x)); g.stroke()
        g.strokeStyle = giorno ? 'rgba(255,255,255,.9)' : 'rgba(205,245,246,.7)'; g.lineWidth = .7; for (const b of bolle) { g.beginPath(); g.arc(b.x, b.y, b.d, 0, 7); g.stroke() }
        return
      }
      for (const [x, y, z, f] of stelle) { g.globalAlpha = (.25 + .6 * z) * liscio(-T, -T + 50, y) * (.7 + .3 * Math.sin(t * 1.7 + f)) * velo(v, x, y); const d = 2.4 + 3 * z; g.drawImage(fiocco.di(3), x - d / 2, y - d / 2, d, d) } g.globalAlpha = 1
      const inc = Math.atan2(alt(barca - 14) - alt(barca + 14), 28) * .8, by = bordo(barca) - alt(barca), lx = lume + Math.sin(inc) * 20, ly = by - 20 * e; alone(g, lx, ly, 135, AMBRA, giorno ? .16 : .4)
      const lama = fetta(dietro, x => -alt(x) + 1); g.fillStyle = giorno ? verticale(g, -16, 2, '#cfeaec', '#8ccbd3') : verticale(g, -16, 2, '#4a9aa3', '#1b5560'); g.fill(lama); g.save(); g.clip(lama); alone(g, lx, -6, 125, '255,196,96', giorno ? .5 : 1)
      g.fillStyle = giorno ? 'rgba(255,255,255,.95)' : 'rgba(255,236,190,.9)'; for (let i = 0; i < 34; i++) { const x = lx + ((i * .618 % 1) - .5) * 190, o = Math.sin(t * (2 + i % 3) + i * 2.1); if (o > .1) { g.globalAlpha = o * dosso(x, lx, 80); g.fillRect(x - 4, bordo(x) - alt(x) - 5.4 + (i % 4) * 1.5, 5 + i % 5, .8) } } g.globalAlpha = 1; g.restore()
      { const bx = w * .235, gx = w * .3 + Math.sin(t * .12) * 40, gy = -50 * e + Math.sin(t * .4) * 5; g.save(); posa(g, bx, bordo(bx) - alt(bx) - .4, e, () => fg.bottiglia(g, v.materia, t, [1.2, 24], (g, t) => Q.bottiglia(g, t, v))); g.globalAlpha = velo(v, gx, gy); posa(g, gx, gy, .95 * e, () => fg.gabbiano(g, v.materia, t, [5, 14], (g, t) => Q.gabbiano(g, t, v, giorno))); g.restore() }
      gozzo(g, inc, by, t, v)
      const p = new Path2D(); for (let x = 0; x <= w; x += 3) p.lineTo(x, bordo(x) - alt(x)); p.lineTo(w, R); p.lineTo(w, F - R); p.arcTo(w, F, w - R, F, R); p.lineTo(R, F); p.arcTo(0, F, 0, F - R, R); p.closePath(); g.save(); g.clip(p)
      if (!mare(g, v, w, F, t, lx, giorno)) { g.fillStyle = giorno ? verticale(g, -8, F, '#c4e6e9', '#e2f2f3') : verticale(g, -8, F, '#134750', '#061318'); g.fillRect(0, -18, w, F + 18); alone(g, lx, 0, 120, AMBRA, .3) }
      for (const q of pesci) { const o = dosso(q.x, lx, 70), s = q.s, c = Math.sin(q.f) * s * .12; g.save(); g.translate(q.x, q.y * F); g.scale(q.d, 1); g.fillStyle = giorno ? `rgba(58,128,142,${.5 + .3 * o})` : `rgba(${150 + 105 * o | 0},${215 - 10 * o | 0},${222 - 90 * o | 0},${.5 + .4 * o})`; g.beginPath(); g.moveTo(s * .5, 0); g.quadraticCurveTo(s * .12, -s * .27, -s * .33, 0); g.quadraticCurveTo(s * .12, s * .27, s * .5, 0); g.moveTo(-s * .25, 0); g.lineTo(-s * .58, -s * .19 + c); g.quadraticCurveTo(-s * .44, c * .6, -s * .58, s * .19 + c); g.fill(); g.fillStyle = 'rgba(8,24,30,.8)'; cerchio(g, s * .3, -s * .05, .6); g.restore() }
      dettagli(g, t, v)
      g.strokeStyle = giorno ? 'rgba(255,255,255,.95)' : 'rgba(205,245,246,.7)'; g.lineWidth = .7; for (const b of bolle) { g.beginPath(); g.arc(b.x, b.y, b.d, 0, 7); g.stroke() } g.restore()
      g.strokeStyle = giorno ? 'rgba(66,150,164,.55)' : 'rgba(120,190,198,.42)'; g.lineWidth = 2; g.beginPath(); g.moveTo(1, R); g.lineTo(1, F - R); g.arcTo(1, F - 1, R, F - 1, R - 1); g.lineTo(w - R, F - 1); g.arcTo(w - 1, F - 1, w - 1, F - R, R - 1); g.lineTo(w - 1, R); g.stroke()
      const s = g.createLinearGradient(0, 0, w, 0), u = lx / w; s.addColorStop(0, cresta); s.addColorStop(Math.max(0, u - .13), cresta); s.addColorStop(u, giorno ? '#ffe2a0' : '#fff0c8'); s.addColorStop(Math.min(.99, u + .13), cresta); s.addColorStop(1, cresta); g.strokeStyle = s; g.lineWidth = 1.4; g.beginPath(); for (let x = 1; x < w; x += 3) g.lineTo(x, bordo(x) - alt(x)); g.stroke()
      g.strokeStyle = giorno ? 'rgba(66,150,164,.45)' : 'rgba(150,222,226,.4)'; g.lineWidth = .8; g.beginPath(); for (let x = 4; x < w - 3; x += 3) g.lineTo(x, bordo(x) - dietro(x)); g.stroke()
    },
    tocca(x, y, vx, vy) { if (y > -26 && y < 16) for (let i = 0; i < n; i++) V[i] -= (vy * .10 + Math.abs(vx) * .045) * dosso(i * 4, x, 11); for (const p of pesci) if (Math.hypot(p.x - x, p.y * m.F - y) < 48) { p.u = 1; p.v = Math.abs(p.v) * (p.x < x ? -1 : 1) } },
    tasto(x) { for (let i = 0; i < n; i++) V[i] -= 62 * dosso(i * 4, x, 7); if (intera) for (let i = 0; i < 2; i++) bolle.push({ x: x + tra(r, -4, 4), y: tra(r, 18, 26), v: tra(r, 16, 34), d: tra(r, .8, 1.9) }) },
    soffio() { for (let i = 0; i < n; i++) V[i] += 150 * dosso(i * 4, 30, 26); for (const p of pesci) p.u = 1; if (intera) for (let i = 0; i < 14; i++) bolle.push({ x: tra(r, 30, w - 30), y: tra(r, 30, m.F - 4), v: tra(r, 20, 50), d: tra(r, .8, 2.2) }) },
  }
}

function autunno(m: Mondo): Scena {
  const inAria = (g: G, f: () => void) => { if (giorno) { f(); return } g.save(); g.beginPath(); g.rect(-60, -400, m.w + 120, 400); g.clip(); f(); g.restore() }
  const { w, R, M, T, B, intera, giorno } = m, { bordo, coda } = profilo(m), r = caso(21), e = lim(w / 736, .66, 1.1), c0 = Math.min(1, T / 24)
  const ACERO = new Path2D('m-90 2030 45-863a95 95 0 0 0-111-98l-859 151 116-320a65 65 0 0 0-20-73l-941-762 212-99a65 65 0 0 0 34-79l-186-572 542 115a65 65 0 0 0 73-38l105-247 423 454a65 65 0 0 0 111-57l-204-1052 327 189a65 65 0 0 0 91-27l332-652 332 652a65 65 0 0 0 91 27l327-189-204 1052a65 65 0 0 0 111 57l423-454 105 247a65 65 0 0 0 73 38l542-115-186 572a65 65 0 0 0 34 79l212 99-941 762a65 65 0 0 0-20 73l116 320-859-151a95 95 0 0 0-111 98l45 863z')
  let raffica = 0, att = 0
  const forme: ((g: G) => void)[] = [
    g => { g.scale(.0056, .0056); g.fill(ACERO) },
    g => { g.beginPath(); g.moveTo(0, -10.5); g.bezierCurveTo(7, -5, 6, 5.5, .5, 9); g.lineTo(.5, 11.5); g.lineTo(-.5, 11.5); g.lineTo(-.5, 9); g.bezierCurveTo(-6, 5.5, -7, -5, 0, -10.5); g.fill() },
    g => { g.beginPath(); g.moveTo(0, -9.5); g.bezierCurveTo(3.5, -5, 10, 1, 7, 5.5); g.quadraticCurveTo(3, 8.5, .5, 7); g.lineTo(.5, 11.5); g.lineTo(-.5, 11.5); g.lineTo(-.5, 7); g.quadraticCurveTo(-3, 8.5, -7, 5.5); g.bezierCurveTo(-10, 1, -3.5, -5, 0, -9.5); g.fill() },
  ]
  const carte = forme.map((f, i) => ['#c8402b', '#dd5a2c', '#ee862b', '#ffb23f', '#8f2c2a', '#b04a26', '#e3bd55'].map(c => [0, 1].map(buia => figura(24, 24, (g, d) => {
    g.save(); g.translate(12, 12); g.fillStyle = c; f(g); g.restore(); g.globalCompositeOperation = 'source-atop'
    const s = g.createLinearGradient(3, 2, 21, 22); ([[0, 'rgba(255,228,160,.45)'], [.5, 'rgba(255,200,120,0)'], [1, 'rgba(50,8,0,.5)']] as [number, string][]).forEach(x => s.addColorStop(...x)); g.fillStyle = s; g.fillRect(0, 0, 24, 24)
    const nervi = i ? [[12, 3], [7, 8], [17, 8], [7, 13], [17, 13]] : [[12, 2], [3, 8], [21, 8], [6, 17], [18, 17]], ox = 12, oy = (y: number) => (i ? y + 4 : 17.5)
    g.strokeStyle = 'rgba(80,20,4,.45)'; g.lineWidth = .6; for (const [x, y] of nervi) linea(g, ox, oy(y), x, y); linea(g, 12, 3, 12, 22)
    // Da vicino si vedono le nervature fini, che partono dalle grandi.
    if (d) {
      g.lineWidth = .2; g.strokeStyle = `rgba(80,20,4,${.6 * d})`
      for (const [x, y] of nervi) { const y0 = oy(y), dx = x - ox, dy = y - y0, l = Math.hypot(dx, dy) || 1; for (let u = .25; u < .95; u += .14) for (const v of [-1, 1]) { const a = Math.atan2(dy, dx) + v * .85, q = l * .3 * (1.1 - u); linea(g, ox + dx * u, y0 + dy * u, ox + dx * u + Math.cos(a) * q, y0 + dy * u + Math.sin(a) * q) } }
      g.fillStyle = `rgba(70,24,6,${.35 * d})`; for (let j = 0; j < 9; j++) cerchio(g, 5 + (j * 37 % 14), 5 + (j * 53 % 13), .3)
    }
    if (buia) { g.fillStyle = giorno ? 'rgba(70,24,10,.3)' : 'rgba(18,7,9,.58)'; g.fillRect(0, 0, 24, 24) }
  }))))
  const monte = (x: number) => (intera ? (17 * dosso(x, w * .15, w * .07) + 44 * dosso(x, w * .72, w * .115) + 10 * dosso(x, w * .9, w * .065)) * e + 1.6 : (4 * dosso(x, w * .12, w * .06) + 7 * dosso(x, w * .74, w * .08) + 3 * dosso(x, w * .93, w * .05) + .35) * c0) * coda(x, R)
  const nb = Math.ceil(w / 8) + 1, conta = new Float32Array(nb), lanterna = w * .27, IN_ARIA = intera ? 17 : 0
  type Foglia = { x: number; y: number; q: number; s: number; c: number; d: number; a: number; g: number; f: number; vx: number; vy: number; w: number; su: boolean }
  const foglie: Foglia[] = []
  const quante = intera ? w * .95 : w * .2, tetto = intera ? 48 : 8
  for (let i = 0; i < 6e4 && foglie.length < quante; i++) {
    const x = tra(r, 3, w - 3); if (r() * tetto >= monte(x) + (intera ? .5 : .1)) continue
    const s = r() < .68 ? 0 : r() < .55 ? 1 : 2, c = r() * 7 | 0; foglie.push({ x, y: 0, q: r(), s, c, d: tra(r, 11, 17) * (s ? .85 : 1) * (intera ? 1 : .72), a: r() * 6.28, g: tra(r, .5, 1), f: r() * 6.28, vx: 0, vy: 0, w: 0, su: false }); conta[x / 8 | 0]++
  }
  let sm = 0, sc = 0; for (let i = 0; i < nb; i++) { sm += monte(i * 8 + 4); sc += conta[i] }
  const resa = sm / Math.max(1, sc), quota = (x: number) => { const i = lim(x / 8 | 0, 1, nb - 2); return (conta[i - 1] + 2 * conta[i] + conta[i + 1]) / 4 * resa }, N = foglie.length, scure = N * .42 | 0
  for (const f of foglie) f.y = bordo(f.x) - f.q * quota(f.x)
  const alza = (f: Foglia) => { if (!f.su) { f.su = true; conta[lim(f.x / 8 | 0, 0, nb - 1)]-- } }
  const cielo = (f: Foglia, y = -T - 10) => { alza(f); f.x = tra(r, intera ? -M * .7 : 6, w - 6); f.y = y; f.vx = 0; f.vy = 24; f.w = tra(r, -3, 3) }
  if (scure) for (let i = 0; i < IN_ARIA; i++) cielo(foglie[i * 7 % scure], tra(r, -T + 10, -55))

  // Fra le foglie: la volpe e il riccio al lume della lanterna, dove la terra è nuda, lo scoiattolo in cima al mucchio, contro il cielo, e poi funghi, castagne, ghiande e bacche.
  // Hanno i colori delle foglie: a staccarli è l'orlo. Da vicino anche una ragnatela con le gocce accanto alla lanterna.
  const orlo = giorno ? ['rgba(255,250,240,.7)', 'rgba(255,255,255,.95)', 1.4] as const : ['rgba(10,5,4,.85)', 'rgba(255,226,176,.95)', 3] as const
  const fg = { volpe: foglio(13, 12, 27, 17, orlo), riccio: foglio(11, 11, 23, 16, orlo), scoiattolo: foglio(11, 18, 22, 23, orlo), castagne: foglio(8, 10, 16, 14, orlo), ghiande: foglio(8, 9, 16, 13, orlo), bacche: foglio(9, 15, 19, 19, orlo), funghi: [0, 1, 2, 3].map(() => foglio(9, 13, 18, 17, orlo)) }
  // Lo scoiattolo sale e scende col mucchio, quando le foglie volano via e poi tornano.
  const SCO = .652; let cima = -1
  const tela8 = (g: G, x: number, y: number, l: number) => {
    const raggi = Array.from({ length: 9 }, (_, i) => [-2.75 + i * .33, l * (.8 + .25 * Math.abs(Math.sin(i * 2.3)))]), p = ([a, q]: number[], u: number) => [x + Math.cos(a) * q * u, y + Math.sin(a) * q * u] as const
    g.strokeStyle = giorno ? 'rgba(90,90,100,.8)' : 'rgba(226,232,244,.75)'; g.lineWidth = .11; for (const s of raggi) linea(g, x, y, ...p(s, 1.05))
    for (let u = .2; u < 1; u += .13) { g.beginPath(); raggi.forEach((s, i) => { const q = p(s, u); if (!i) { g.moveTo(...q); return } const o = p(raggi[i - 1], u); g.quadraticCurveTo((o[0] + q[0]) / 2 * .94 + x * .06, (o[1] + q[1]) / 2 * .94 + y * .06, ...q) }); g.stroke() }
    raggi.forEach((s, i) => { for (let u = .33; u < 1; u += .26) { const [a, b] = p(s, u + (i % 2) * .06); g.fillStyle = giorno ? 'rgba(130,170,200,.9)' : 'rgba(214,232,250,.9)'; cerchio(g, a, b + .15, .26, .31); g.fillStyle = '#fff'; cerchio(g, a - .08, b + .04, .08) } })
    const [a, b] = p(raggi[5], .46); g.fillStyle = giorno ? '#3a2c26' : '#d6b48c'; cerchio(g, a, b, .55, .7); cerchio(g, a, b - .8, .34); g.strokeStyle = g.fillStyle; g.lineWidth = .09; for (const v of [-1, 1]) for (let i = 0; i < 4; i++) linea(g, a, b - .4, a + v * (.8 + i * .1), b - 1.3 + i * .55, a + v * (1.2 + i * .1), b - .9 + i * .75)
  }
  const fungo = (g: G, h: number, c: string, a: number) => {
    g.save(); g.rotate(a); g.fillStyle = '#efe2cb'; g.beginPath(); g.moveTo(-h * .13, 0); g.quadraticCurveTo(-h * .06, -h * .5, -h * .1, -h * .7); g.lineTo(h * .1, -h * .7); g.quadraticCurveTo(h * .06, -h * .5, h * .15, 0); g.fill()
    g.fillStyle = '#cdb796'; cerchio(g, 0, -h * .66, h * .4, h * .11); g.strokeStyle = 'rgba(96,66,40,.7)'; g.lineWidth = .1; for (let i = -4; i < 5; i++) linea(g, i * h * .025, -h * .67, i * h * .09, -h * .6)
    g.fillStyle = c; g.beginPath(); g.moveTo(-h * .46, -h * .64); g.quadraticCurveTo(-h * .4, -h * 1.1, 0, -h * 1.12); g.quadraticCurveTo(h * .4, -h * 1.1, h * .46, -h * .64); g.quadraticCurveTo(0, -h * .78, -h * .46, -h * .64); g.fill(); g.fillStyle = '#fbf3e4'; for (const [u, v, l] of [[-.22, -.86, .055], [.05, -1, .06], [.24, -.82, .05], [-.04, -.82, .035]]) cerchio(g, u * h, v * h, l * h, l * h * .75); g.restore()
  }
  const riccio = (g: G, t: number) => {
    g.save(); const f = 1 + .02 * Math.sin(t * 2.2); g.fillStyle = '#3a2a20'; for (const u of [-1.6, .4, 2]) cerchio(g, u, -.2, .5, .35)
    g.fillStyle = '#5b4332'; g.beginPath(); g.ellipse(-.3, -.4, 4, 3.5 * f, 0, Math.PI, 0); g.fill()
    for (let j = 0; j < 4; j++) for (let i = 0; i < 17; i++) { const a = Math.PI * (1.02 + (i + (j % 2) * .5) / 17 * .86), q = 1.2 + j * .85, x0 = -.3 + Math.cos(a) * (q + 1), y0 = -.4 + Math.sin(a) * (q + .55) * f, b = a - .35; g.strokeStyle = (i + j) % 3 ? '#8d6e51' : '#dcc39b'; g.lineWidth = .16; linea(g, x0, y0, x0 + Math.cos(b) * 1.15, y0 + Math.sin(b) * 1.15) }
    g.fillStyle = '#c9a57d'; g.beginPath(); g.moveTo(2.3, -2.6); g.quadraticCurveTo(4.6, -2.2, 6, -.75); g.quadraticCurveTo(5, -.05, 2.4, -.1); g.quadraticCurveTo(1.6, -1.4, 2.3, -2.6); g.fill(); g.fillStyle = '#a07c58'; cerchio(g, 2.7, -2.5, .62, .7); g.fillStyle = '#140e0b'; cerchio(g, 6, -.85, .42); cerchio(g, 4.1, -1.5, .32); g.fillStyle = '#fff'; cerchio(g, 4, -1.62, .1); g.restore()
  }
  const dettagli = (g: G, t: number, v: Sguardo) => {
    const funghi = (z: number, q: [number, number, string, number][]) => q.forEach(([u, h, c, a], i) => posa(g, u * w, bordo(u * w) - .2, 1, () => fg.funghi[i](g, v.materia, t, FERMA, g => fungo(g, h * z, c, a))))
    if (intera) {
      const su = (u: number, f: number) => bordo(u * w) - monte(u * w) * f, px = lanterna - 24 * e + Math.sin(t * .22) * 4
      posa(g, w * .425, bordo(w * .425), .95 * e, () => fg.castagne(g, v.materia, t, FERMA, g => Q.castagne(g, t, v))); posa(g, w * .592, su(.592, .6), .95 * e, () => fg.ghiande(g, v.materia, t, FERMA, g => Q.ghiande(g, t, v))); posa(g, w * .055, su(.055, .8), e, () => fg.bacche(g, v.materia, t, [1.4, 20], (g, t) => Q.bacche(g, t, v)))
      posa(g, w * SCO, bordo(w * SCO) - (cima < 0 ? quota(w * SCO) : cima) + 1.6 * e, 1.3 * e, () => fg.scoiattolo(g, v.materia, t, [1.375, 46], (g, t) => Q.scoiattolo(g, t, v))); posa(g, w * .79, su(.79, .8), .95 * e, () => Q.coccinella(g, t, v)); posa(g, lanterna, -1, e, () => Q.lanterna(g, t, v))
      if (v.grana > 0) { g.save(); g.globalAlpha = v.grana; tela8(g, lanterna + 7.5 * e, -23 * e, 9.5 * e); g.restore() }
      funghi(1, [[.385, 7, '#b5452c', -.08], [.397, 4.6, '#c9562f', .14], [.455, 5.6, '#a8713c', .05], [.965, 5, '#b5452c', -.1]])
      posa(g, lanterna + 27 * e, bordo(lanterna + 27 * e) + .3, 1.6 * e, () => fg.volpe(g, v.materia, t, [1.5, 20], (g, t) => Q.volpe(g, t, v))); posa(g, px, bordo(px), 1.4 * e, () => fg.riccio(g, v.materia, t, [2.2, 16], riccio))
    } else { funghi(c0, [[.3, 6, '#b5452c', -.08], [.312, 4, '#c9562f', .14], [.86, 5, '#a8713c', .05]]); const x = w * .52 + Math.sin(t * .22) * 9; if (c0 === 1) posa(g, x, bordo(x), .85, () => fg.riccio(g, v.materia, t, [2.2, 16], riccio)) }
  }
  return {
    passo(dt, t) {
      raffica *= Math.exp(-dt * 1.2); let aria = 0; { const q = quota(w * SCO); cima = cima < 0 ? q : cima + (q - cima) * Math.min(1, dt * 2.5) }
      for (const f of foglie) if (f.su) {
        aria++; f.vx += (Math.sin(t * 2.1 + f.f) * 42 + 10 + raffica - f.vx * 1.15) * dt; f.vy += (84 + Math.cos(t * 2.1 + f.f) * 46 - f.vy * (2.3 + .7 * Math.sin(f.f * 7))) * dt; f.x += f.vx * dt; f.y += f.vy * dt; f.a += f.w * dt; f.g = .28 + .72 * Math.abs(Math.cos(t * 1.7 + f.f))
        if (f.x > 3 && f.x < w - 3 && f.vy > 0 && f.y >= bordo(f.x) - f.q * quota(f.x) - 1 && f.y < 14) { f.su = false; f.vx = f.vy = 0; f.g = Math.max(.5, f.g); conta[f.x / 8 | 0]++ } else if (f.y > m.F + B + 12 || f.x > w + M + 40) cielo(f, tra(r, -T * 2.6, -T - 10)) // sparse: tante spinte fuori insieme non rientrano in fila
      }
      att += dt; if (aria < IN_ARIA && att > .22 && scure) { att = 0; const f = foglie[r() * scure | 0]; if (!f.su) cielo(f) }
    },
    disegna(g, t, v) {
      const F = m.F, luce = giorno ? .5 : 1
      if (intera) inAria(g, () => { alone(g, lanterna, -14, 150, AMBRA, .26 * luce); alone(g, w * .72, -20, 190, '150,70,40', .16 * luce) })      // la terra ha la sua luce (sottobosco)
      const metti = (da: number, a: number) => {
        for (let i = da; i < a; i++) { const f = foglie[i]; if (f.x < v.x - 20 || f.x > v.x + v.w + 20) continue; const s = carte[f.s][f.c][i < scure && !f.su ? 1 : 0].di(v.k * f.d / 24, v.materia); g.save(); g.globalAlpha = f.su && intera ? liscio(-T, -T + 60, f.y) * (1 - liscio(F - 14, F + B, f.y)) * velo(v, f.x, f.y) : 1; g.translate(f.x, f.y); g.rotate(f.a); g.scale(f.g, 1); g.drawImage(s, -f.d / 2, -f.d / 2, f.d, f.d); g.restore() }
      }
      metti(0, scure)
      if (intera) {
        g.save(); g.translate(lanterna, -1); g.scale(e, e); const c = .92 + .08 * Math.sin(t * 7) * Math.sin(t * 3.1); g.strokeStyle = '#4a4f5c'; g.lineWidth = 1.5; g.beginPath(); g.arc(0, -33.5, 4, Math.PI * .95, Math.PI * 2.05); g.stroke()
        g.fillStyle = '#2a2d36'; g.beginPath(); g.moveTo(-8.5, -24); g.quadraticCurveTo(-5, -26, -3.6, -31); g.lineTo(3.6, -31); g.quadraticCurveTo(5, -26, 8.5, -24); g.fill(); g.fillStyle = verticale(g, -24, -3, '#c9701c', '#ffb23f', '#ffd489'); g.fillRect(-6.4, -24, 12.8, 20); alone(g, 0, -12, 13, '255,246,214', c)
        g.fillStyle = '#fffdf2'; g.beginPath(); g.moveTo(0, -19 * c - 1); g.quadraticCurveTo(4, -11, 0, -8); g.quadraticCurveTo(-4, -11, 0, -19 * c - 1); g.fill(); g.fillStyle = '#2a2d36'; for (const x of [-7, -.45, 6]) g.fillRect(x, -24, x > -1 && x < 0 ? .9 : 1, 20); g.beginPath(); g.roundRect(-8.5, -5, 17, 5, 1.5); g.fill(); g.fillStyle = '#4a4f5c'; g.fillRect(-8.5, -24.6, 17, 1.3); g.fillRect(-8.5, -5, 17, 1); g.restore()
      }
      metti(scure, N); dettagli(g, t, v)
      if (intera && !giorno) inAria(g, () => { g.globalCompositeOperation = 'lighter'; alone(g, lanterna, -10, 95, '255,150,50', .2) })
    },
    tocca(x, y, vx, vy) { if (Math.abs(vx) + Math.abs(vy) < 30) return; const l = intera ? 27 : 18; for (const f of foglie) { const d = Math.hypot(f.x - x, f.y - y); if (d < l) { const p = 1 - d / l; alza(f); f.vx += (vx * .34 + tra(r, -30, 30)) * p; f.vy += (vy * .2 - tra(r, 20, 95)) * p * (intera ? 1 : .6); f.w = tra(r, -7, 7) } } },
    tasto(x) { let n = 0; for (let i = N - 1; i > 0 && n < 7; i--) { const f = foglie[i]; if (!f.su && Math.abs(f.x - x) < 14) { alza(f); f.vy = -tra(r, 60, 150) * (intera ? 1 : .5); f.vx = tra(r, -35, 35); f.w = tra(r, -6, 6); n++ } } },
    soffio() { raffica = intera ? 210 : 120; for (const f of foglie) if (!f.su && r() < .55) { alza(f); f.vx = tra(r, 60, intera ? 330 : 200); f.vy = -tra(r, 60, 330) * (intera ? 1 : .35); f.w = tra(r, -9, 9) } },
  }
}

/** L'acqua: la luce sul fondo e i raggi della lampara, calcolati dalla scheda grafica. `m` è il limite della luce dietro il testo, più basso a sinistra dove c'è il segnaposto. Torna false se il browser non ha WebGL. */
const mare = (() => {
  let c: HTMLCanvasElement | null = null, gl: WebGLRenderingContext | null = null, u: (n: string) => WebGLUniformLocation | null = () => null
  const VS = 'attribute vec2 p;void main(){gl_Position=vec4(p,0.,1.);}', FS = `precision highp float;uniform vec2 o;uniform float z,h,t,l,w,f,g,e;
float rete(vec2 u){vec2 p=mod(u*6.28318,6.28318)-250.,i=p;float c=1.;for(int n=0;n<5;n++){float s=t*.6*(1.-3.5/float(n+1));i=p+vec2(cos(s-i.x)+sin(s+i.y),sin(s-i.y)+cos(s+i.x));c+=1./length(vec2(p.x/(sin(i.x+s)/.005),p.y/(cos(i.y+s)/.005)));}return pow(abs(1.17-pow(c/5.,1.4)),8.);}
void main(){float X=gl_FragCoord.x/z+o.x,y=(h-gl_FragCoord.y)/z+o.y,q=max(y,0.),x=X-l,a=atan(x,q+30.),b=exp(-pow(x/(38.+q*1.6),2.))*exp(-q/62.),v=.62+.38*sin(a*24.+sin(a*9.-t*.35)*2.2+t*.4),k=rete(vec2(X/170.,(y+9.)/92.));
vec3 am=vec3(1.,.63,.2),te=vec3(.34,.76,.8),n=mix(vec3(.075,.235,.275),vec3(.018,.058,.085),smoothstep(-8.,f,y)),C=n+am*b*v*.85+mix(te*.55,am*1.2,clamp(b*1.7,0.,1.))*k*(.32+b*1.1);
float L=dot(C*C,vec3(.2126,.7152,.0722)),m=mix(.05,.22,smoothstep(e,e+w*.16,X));m=mix(.6,m,smoothstep(-4.,16.,y));C*=inversesqrt(1.+L/m);
vec3 G=mix(vec3(.72,.89,.91),vec3(.9,.96,.965),smoothstep(-6.,f*.7,y))+vec3(1.)*k*.16+vec3(.16,.08,-.12)*b*v;gl_FragColor=vec4(mix(C,min(G,1.),g),1.);}`
  const prepara = () => {
    c = document.createElement('canvas'); gl = c.getContext('webgl', { preserveDrawingBuffer: true, antialias: false }); if (!gl) return
    c.addEventListener('webglcontextlost', () => { c = null; gl = null })
    const p = gl.createProgram()!; for (const [t, s] of [[gl.VERTEX_SHADER, VS], [gl.FRAGMENT_SHADER, FS]] as [number, string][]) { const q = gl.createShader(t)!; gl.shaderSource(q, s); gl.compileShader(q); gl.attachShader(p, q) }
    gl.linkProgram(p); if (!gl.getProgramParameter(p, gl.LINK_STATUS)) { console.warn('stagioni: acqua', gl.getProgramInfoLog(p)); gl = null; return }
    gl.useProgram(p); gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW); const i = gl.getAttribLocation(p, 'p'); gl.enableVertexAttribArray(i); gl.vertexAttribPointer(i, 2, gl.FLOAT, false, 0, 0)
    const q = gl; u = n => q.getUniformLocation(p, n)
  }
  return (g: G, v: Sguardo, w: number, F: number, t: number, l: number, giorno: boolean): boolean => {
    if (!c) prepara(); if (!c || !gl) return false
    const x0 = Math.max(0, v.x), y0 = Math.max(-18, v.y), x1 = Math.min(w, v.x + v.w), y1 = Math.min(F, v.y + v.h); if (x1 <= x0 || y1 <= y0) return true
    const W = Math.ceil((x1 - x0) * v.k), H = Math.ceil((y1 - y0) * v.k); if (c.width !== W || c.height !== H) { c.width = W; c.height = H; gl.viewport(0, 0, W, H) }
    gl.uniform2f(u('o'), x0, y0); for (const [n, x] of [['z', v.k], ['h', H], ['t', t], ['l', l], ['w', w], ['e', testo(w)], ['f', F], ['g', giorno ? 1 : 0]] as [string, number][]) gl.uniform1f(u(n), x)
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4); g.drawImage(c, x0, y0, W / v.k, H / v.k); return true
  }
})()

/** La scena col suo materiale: prima quello che riempie il campo, poi neve, prato o foglie sul bordo. */
const riempi = (s: Scena, x: Materia): Scena => {
  let v: Sguardo | null = null
  return {
    dopo: x.dopo,
    passo(dt, t) { x.passo(dt, t, v); s.passo(dt, t) },
    disegna(g, t, q) { v = q; x.sotto(g, t, q); s.disegna(g, t, q); x.sopra(g, t, q) },
    tocca(a, b, vx, vy) { x.tocca(a, b, vx, vy); s.tocca(a, b, vx, vy) },
    tasto(a) { x.tasto(a); s.tasto(a) },
    soffio() { x.soffio(); s.soffio() },
  }
}
export const SCENE: Record<Stagione, (m: Mondo) => Scena> = {
  inverno: m => m.intera && !m.giorno ? riempi(inverno(m), ghiaccio(m)) : inverno(m), estate,
  primavera: m => { const s = primavera(m); return m.intera && !m.giorno ? riempi(s, terra(m, s.piante!)) : s },
  autunno: m => m.intera && !m.giorno ? riempi(autunno(m), sottobosco(m)) : autunno(m),
}
