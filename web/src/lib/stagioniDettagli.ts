// app-stagioni-bozza-31-12 (Franz 31/12 09:43, «servono altri dettagli»): gli animali e gli oggetti che si scoprono ingrandendo il campo. Ognuno è disegnato attorno al
// suo punto d'appoggio (0, 0), y negativa in su, misure in pixel della pagina; lo mettono al loro posto le scene. Le figure ci sono sempre; da `Gradi`, a 3 volte di
// che cosa sono fatte, a 4 i segni minuscoli. `t` è il tempo della scena: da ferma non cambia. L'ambra c'è solo dove c'è qualcuno.
import type { Gradi } from './stagioni'
import { alone, caso, cerchio, FERMA, foglio, forma, lim, linea, verticale, type G } from './stagioniPenna'

const con = (g: G, o: number, f: () => void) => { if (o <= 0) return; g.save(); g.globalAlpha *= o; f(); g.restore() }
const curva = (g: G, x: number, y: number, ...q: number[]) => { g.beginPath(); g.moveTo(x, y); for (let i = 0; i < q.length; i += 4) g.quadraticCurveTo(q[i], q[i + 1], q[i + 2], q[i + 3]) }
const macchia = (g: G, c: string | CanvasGradient, x: number, y: number, ...q: number[]) => { g.fillStyle = c; curva(g, x, y, ...q); g.closePath(); g.fill() }
const tratto = (g: G, c: string, s: number) => { g.strokeStyle = c; g.lineWidth = s; g.lineCap = 'round'; g.lineJoin = 'round' }
const occhio = (g: G, x: number, y: number, l: number, c = '#120d0a') => { g.fillStyle = c; cerchio(g, x, y, l); g.fillStyle = '#fff'; cerchio(g, x - l * .3, y - l * .35, l * .35) }
const ombra = (g: G, l: number, c: string) => { g.fillStyle = c; cerchio(g, .4, .15, l, l * .14) }
const NEVE = 'rgba(58,88,146,.4)'

// ── inverno ──
export function lepre(g: G, t: number, v: Gradi): void {
  ombra(g, 4.6, NEVE); const o = Math.sin(t * 1.7) > .86 ? .35 : 0
  g.fillStyle = '#fbf7f0'; cerchio(g, -4.1, -1.7, 1, .9)
  macchia(g, verticale(g, -7, 0, '#a8917a', '#7c6653'), -3.9, -.2, -4.9, -4.6, -1.2, -5, 1.6, -5.2, 2.3, -3, 2.9, -1.2, 2.2, 0); macchia(g, '#8d7661', -3.6, 0, -3.6, -3.2, -1.4, -3.1, .6, -2.8, .3, 0)
  g.fillStyle = '#6d5848'; cerchio(g, -1.1, -.25, 1.7, .42); cerchio(g, 2, -.2, .95, .34); g.fillStyle = '#e9dfd0'; cerchio(g, 1.9, -1.7, .62, 1.2, -.2)
  for (const [x, a, c] of [[2.2, -.22 - o, '#7c6653'], [3, .12 + o * .4, '#a08872']] as [number, number, string][]) { g.save(); g.translate(x, -6.6); g.rotate(a); g.fillStyle = c; cerchio(g, 0, -2.2, .62, 2.5); g.fillStyle = '#d9a99a'; cerchio(g, .08, -2.1, .26, 1.8); g.fillStyle = '#3a2c24'; cerchio(g, 0, -4.35, .34, .4); g.restore() }
  g.fillStyle = '#a08872'; cerchio(g, 2.8, -5.5, 1.75, 1.5, .22); g.fillStyle = '#efe6d8'; cerchio(g, 3.7, -4.9, .85, .62); g.fillStyle = '#6b3f3a'; cerchio(g, 4.5, -5.2, .24, .2); occhio(g, 3.1, -5.85, .33)
  con(g, v.materia, () => { tratto(g, 'rgba(58,42,32,.5)', .1); for (let i = 0; i < 26; i++) { const x = -3.2 + (i * .618 % 1) * 4.8, y = -1 - (i * .37 % 1) * 3.4; linea(g, x, y, x - .42, y + .16) } })
  con(g, v.segni, () => { tratto(g, 'rgba(255,255,255,.85)', .06); for (const a of [-.3, -.05, .2]) linea(g, 4, -4.9, 6, -4.9 + a * 3) })
}
export function gufo(g: G, t: number, v: Gradi): void {
  tratto(g, '#4a3a34', .7); linea(g, -3.4, .25, 3.2, -.05); const chiusi = Math.sin(t * .9) > .965
  macchia(g, verticale(g, -7, 0, '#8a6c50', '#5c4433'), 0, .1, -2.7, -.6, -2.35, -4, -2.4, -6.4, 0, -6.4, 2.4, -6.4, 2.35, -4, 2.7, -.6, 0, .1); for (const u of [-1, 1]) { macchia(g, '#6d533e', u * 1.7, -5.6, u * 2.2, -6.6, u * 2, -7.4, u * 1, -6.9, u * .6, -6.2); macchia(g, '#4d392b', u * 2.3, -4, u * 2.7, -1.6, u * 1.5, -.3, u * 1.2, -2.6, u * 1.7, -4) }
  g.fillStyle = '#e4d3b8'; for (const u of [-1, 1]) cerchio(g, u * .92, -4.75, 1.06, 1.12); g.fillStyle = '#cdb494'; cerchio(g, 0, -1.8, 1.25, 1.5)
  for (const u of [-1, 1]) if (chiusi) { tratto(g, '#3a2a20', .22); curva(g, u * .92 - .6, -4.75, u * .92, -4.3, u * .92 + .6, -4.75); g.stroke() } else { g.fillStyle = '#ffb23f'; cerchio(g, u * .92, -4.75, .68); occhio(g, u * .92, -4.75, .38) }
  forma(g, '#d08a3c', -.28, -4.35, .28, -4.35, 0, -3.65); g.fillStyle = '#d08a3c'; for (const u of [-.7, .7]) cerchio(g, u, .05, .42, .26)
  con(g, v.materia, () => { tratto(g, 'rgba(74,52,36,.75)', .13); for (let j = 0; j < 4; j++) for (let i = -1; i < 2; i++) { const x = i * .75 + (j % 2) * .37, y = -2.9 + j * .62; curva(g, x - .28, y, x, y + .36, x + .28, y); g.stroke() } g.strokeStyle = 'rgba(120,92,64,.7)'; for (const u of [-1, 1]) for (let i = 0; i < 9; i++) { const a = i / 9 * 6.28; linea(g, u * .92 + Math.cos(a) * .74, -4.75 + Math.sin(a) * .76, u * .92 + Math.cos(a) * 1, -4.75 + Math.sin(a) * 1.04) } })
}
export function pupazzo(g: G, t: number, v: Gradi): void {
  ombra(g, 4.4, NEVE); const palla = (y: number, l: number) => { const s = g.createRadialGradient(-l * .35, y - l * .4, l * .1, 0, y, l); s.addColorStop(0, '#ffffff'); s.addColorStop(.55, '#e3ecfa'); s.addColorStop(1, '#94afd8'); g.fillStyle = s; cerchio(g, 0, y, l) }
  tratto(g, '#5a4334', .42); linea(g, -2.4, -7, -5.6, -9.2); linea(g, -4.7, -8.6, -5.2, -10.1); linea(g, 2.4, -7, 5.4, -8.2); linea(g, 4.6, -7.9, 5.9, -7.2); palla(-3.2, 3.6); palla(-7.9, 2.55); palla(-11.6, 1.95)
  g.fillStyle = '#c53d33'; g.beginPath(); g.ellipse(0, -9.9, 1.95, .62, 0, 0, 7); g.fill(); const o = Math.sin(t * 2.6) * .7; macchia(g, '#c53d33', 1.1, -10, 2.8, -9.4, 4.3 + o * .4, -8.6 + o * .5, 4 + o * .4, -7.8 + o * .4, 3.6 + o * .4, -7.5 + o * .4, 2.2, -8.4, .7, -9.3)
  g.fillStyle = '#232a3c'; cerchio(g, 0, -13.1, 2.2, .42); macchia(g, '#2c3550', -1.4, -13.1, -1.5, -14.8, -1.25, -15.8, 0, -16.1, 1.25, -15.8, 1.5, -14.8, 1.4, -13.1); g.fillStyle = '#c53d33'; g.fillRect(-1.42, -13.9, 2.84, .5)
  for (const u of [-.65, .6]) occhio(g, u, -12.05, .27); forma(g, '#ee7d2b', .05, -11.75, 2.5, -11.25, .1, -11.1); g.fillStyle = '#1c2233'; for (const y of [-8.7, -7.5, -6.2]) cerchio(g, .1, y, .27); for (let i = -2; i < 3; i++) cerchio(g, i * .38, -10.72 - Math.abs(i) * .1, .13)
  con(g, v.materia, () => { tratto(g, 'rgba(255,214,206,.8)', .14); for (let i = -3; i < 4; i++) linea(g, i * .5, -10.35, i * .5 + .1, -9.45); for (const u of [0, .35, .7]) linea(g, 3.4 + u + o * .4, -7.65 + o * .4 - u * .5, 3.5 + u + o * .4, -6.9 + o * .4 - u * .5); g.strokeStyle = 'rgba(126,72,20,.6)'; for (const x of [.6, 1.1, 1.6]) linea(g, x, -11.6 + (x - .6) * .12, x, -11.25); g.strokeStyle = '#8a705c'; linea(g, -3.6, -7.95, -3.9, -8) })
  con(g, v.segni, () => { g.fillStyle = 'rgba(255,255,255,.95)'; const r = caso(8); for (let i = 0; i < 30; i++) cerchio(g, (r() - .5) * 5, -1 - r() * 9, .06 + r() * .06) })
}
export function slitta(g: G, _t: number, v: Gradi): void {
  ombra(g, 6.4, NEVE); tratto(g, '#8f2f28', .55); curva(g, -5.6, -.35, 2, -.2, 5, -.4, 7.2, -.8, 6.4, -3.4); g.stroke(); tratto(g, '#6f4a2e', .5); for (const x of [-4, 0, 3.6]) linea(g, x, -.5, x, -2.6)
  for (const [y, c] of [[-3.5, '#b98552'], [-2.75, '#9c6b40']] as [number, string][]) { g.fillStyle = c; g.beginPath(); g.roundRect(-5.6, y, 10.8, .72, .25); g.fill() } g.fillStyle = '#eff5ff'; g.beginPath(); g.ellipse(-2.2, -3.5, 2.8, .7, 0, Math.PI, 0); g.fill()
  tratto(g, '#d9c6a2', .22); curva(g, 6.3, -3.3, 9.6, -2.2, 8.4, -.3, 7.4, .5, 10.6, .2); g.stroke()
  con(g, v.materia, () => { tratto(g, 'rgba(84,52,28,.7)', .1); for (const y of [-3.3, -3.05, -2.55, -2.3]) linea(g, -5.2, y, 4.8, y + .04); g.fillStyle = '#4b4f5a'; for (const x of [-4, 0, 3.6]) cerchio(g, x, -3.15, .17); g.strokeStyle = 'rgba(255,255,255,.4)'; linea(g, -5, -.45, 2, -.3) })
}
export function legna(g: G, _t: number, v: Gradi): void {
  ombra(g, 5.6, NEVE); const r = caso(4)
  for (const [j, y] of [-1.35, -3.65, -5.95].entries()) for (let i = 0; i < 4 - j; i++) {
    const x = (i - (3 - j) / 2) * 2.62, l = 1.28; g.fillStyle = '#5c3f2b'; cerchio(g, x, y, l); g.fillStyle = ['#d8b483', '#c9a06d', '#e0c094'][(i + j) % 3]; cerchio(g, x, y, l * .82)
    con(g, v.materia, () => { tratto(g, 'rgba(120,78,42,.75)', .09); for (const k of [.26, .46, .66]) { g.beginPath(); g.ellipse(x + .06, y, l * k, l * k * .94, 0, 0, 7); g.stroke() } const a = r() * 6; linea(g, x, y, x + Math.cos(a) * l * .7, y + Math.sin(a) * l * .7) })
    con(g, v.segni, () => { tratto(g, 'rgba(30,18,10,.6)', .07); for (let k = 0; k < 9; k++) { const a = k / 9 * 6.28; linea(g, x + Math.cos(a) * l * .86, y + Math.sin(a) * l * .86, x + Math.cos(a + .12) * l * .98, y + Math.sin(a + .12) * l * .98) } })
  }
  macchia(g, '#f3f7ff', -2.7, -6.5, -2.4, -8.1, 0, -7.9, 2.4, -8.1, 2.7, -6.5, 1.8, -6.9, 1.2, -6.5, 0, -7, -1.2, -6.4, -2, -6.9, -2.7, -6.5)
}
/** La porta della casa con la ghirlanda: la casa ha l'origine in mezzo alla base. */
export function porta(g: G, _t: number, v: Gradi): void {
  g.fillStyle = '#5a3226'; g.beginPath(); g.roundRect(-1.35, -6.3, 2.7, 6.3, .3); g.fill(); g.fillStyle = '#d9b15e'; cerchio(g, .9, -2.9, .2)
  g.fillStyle = '#2f6b3f'; for (let i = 0; i < 11; i++) { const a = i / 11 * 6.28; cerchio(g, Math.cos(a) * .72, -4.4 + Math.sin(a) * .72, .32) } g.fillStyle = '#d8402f'; for (const a of [.4, 2, 3.4, 5]) cerchio(g, Math.cos(a) * .72, -4.4 + Math.sin(a) * .72, .13); forma(g, '#d8402f', 0, -3.7, -.6, -3.2, -.5, -4, .5, -4, .6, -3.2)
  con(g, v.materia, () => { tratto(g, 'rgba(24,10,6,.6)', .1); for (const x of [-.65, .1]) linea(g, x, -6.1, x, -.1); g.strokeStyle = 'rgba(150,196,140,.8)'; g.lineWidth = .07; for (let i = 0; i < 22; i++) { const a = i / 22 * 6.28; linea(g, Math.cos(a) * .55, -4.4 + Math.sin(a) * .55, Math.cos(a + .35) * 1.02, -4.4 + Math.sin(a + .35) * 1.02) } })
}
/** Dentro la finestra grande e attorno: le assi, le tende, chi ci abita, la tazza sul davanzale. Stessa origine della casa. */
export function casa(g: G, t: number, v: Gradi): void {
  con(g, v.materia, () => {
    tratto(g, 'rgba(126,152,204,.34)', .16); for (const y of [-1.4, -3.2, -5, -6.8, -8.6, -10.4, -12.2]) { linea(g, -17.6, y, -11.9, y); linea(g, -3.1, y, 2.7, y); linea(g, 3.4, y, 8.1, y); linea(g, 14.4, y, 19.7, y) } g.strokeStyle = 'rgba(6,10,20,.6)'; for (const [x, y] of [[-15.2, -3.2], [-13.4, -8.6], [-1.4, -5], [.8, -10.4], [6, -6.8], [17, -3.2], [16.2, -8.6]]) linea(g, x, y, x, y - 1.8)
    for (const [x0, x1] of [[-11.5, -3.5]]) for (const u of [-1, 1]) { const x = u < 0 ? x0 : x1; macchia(g, 'rgba(176,58,44,.92)', x, -11, x - u * 2.3, -10.4, x - u * 1.1, -7.2, x - u * .7, -6.6, x, -6.4); tratto(g, 'rgba(92,20,14,.5)', .1); for (const q of [.5, 1.1]) linea(g, x - u * q, -10.9, x - u * q * .6, -7) }
    tratto(g, '#2b3757', .3); linea(g, -12.1, -2.8, -2.9, -2.8); linea(g, 8, -3.8, 14.5, -3.8); g.fillStyle = 'rgba(243,247,255,.95)'; g.fillRect(-12, -3.2, 9, .35)
  })
  con(g, v.segni, () => { g.save(); g.translate(-9.2, -3.2); g.fillStyle = '#f4efe6'; g.beginPath(); g.roundRect(-.62, -1.05, 1.24, 1.05, .2); g.fill(); tratto(g, '#f4efe6', .16); g.beginPath(); g.arc(.72, -.55, .3, -1.4, 1.4); g.stroke(); g.fillStyle = '#c0483a'; g.fillRect(-.62, -.66, 1.24, .16); tratto(g, 'rgba(255,255,255,.6)', .1); for (const u of [-.3, .05, .36]) { const o = Math.sin(t * 2 + u * 9) * .16; curva(g, u, -1.2, u + .25 + o, -1.7, u, -2.1, u - .25 - o, -2.6, u + .05, -3); g.stroke() } g.restore() })
}
export function zampette(g: G, _t: number, v: Gradi, giorno = false): void {
  con(g, v.segni, () => { tratto(g, giorno ? 'rgba(74,108,168,.8)' : 'rgba(66,98,158,.9)', .13); for (let i = 0; i < 9; i++) { const x = i * 1.9, y = Math.sin(i * .5) * .7 + (i % 2) * .8; for (const a of [-.55, 0, .55]) linea(g, x, y, x + Math.cos(a) * .72, y + Math.sin(a) * .6); linea(g, x, y, x - .4, y) } })
}
/** Gli aghi e le pigne sotto la neve di un abete alto `h`, con la base in (0, 0). */
export function aghi(g: G, h: number, v: Gradi): void {
  for (let i = 0; i < 4; i++) {
    const b = -h * (.1 + .2 * i), l = h * (.29 - .056 * i)
    con(g, v.materia, () => { tratto(g, 'rgba(116,164,150,.85)', .16); for (let x = -l * .92; x < l * .92; x += .62) { const y = b + h * .02 * (1 - (x / l) ** 2), q = x / l; linea(g, x, y - .5, x + q * .8, y + .95) } g.lineWidth = .1; g.strokeStyle = 'rgba(178,216,204,.6)'; for (let x = -l * .8; x < l * .8; x += .9) linea(g, x, b - h * .03, x + x / l * .5, b + .55) })
    if (i < 3) for (const u of [-.52, .36]) con(g, v.materia, () => { const x = u * l + i * .4, y = b + h * .025; g.fillStyle = '#7a4d2e'; cerchio(g, x, y + .75, .48, .85); tratto(g, 'rgba(226,178,128,.8)', .09); for (const k of [.2, .55, .9, 1.25]) { curva(g, x - .4, y + k, x, y + k + .3, x + .4, y + k); g.stroke() } })
  }
}

// ── primavera ──
export function nido(g: G, t: number, v: Gradi): void {
  const r = caso(17), apre = Math.max(0, Math.sin(t * 3.4)) * .55; for (const [x, c] of [[-1.7, '#a9d3dd'], [1.8, '#b9dde4']] as [number, string][]) { g.fillStyle = c; cerchio(g, x, -3.1, 1.05, 1.35, x * .1); g.fillStyle = 'rgba(255,255,255,.6)'; cerchio(g, x - .3, -3.7, .26, .4) }
  g.fillStyle = '#8b8378'; cerchio(g, .1, -3.6, 1.15, 1.3); g.fillStyle = '#a69c8e'; cerchio(g, .1, -4.6, .92, .85); forma(g, '#ef9a3a', .1, -5, 1.55, -5.3 - apre, .7, -4.55); forma(g, '#e07f28', .3, -4.45, 1.45, -4.35 + apre, .7, -4.6); occhio(g, -.1, -4.85, .19)
  tratto(g, '#6b4d33', .3); macchia(g, '#5a4029', -3.9, -2.9, -3.6, .3, 0, .4, 3.6, .3, 3.9, -2.9, 0, -1.5, -3.9, -2.9); const C = ['#8a6847', '#a98560', '#6b4d33', '#c0a07a']; for (let i = 0; i < 26; i++) { g.strokeStyle = C[i % 4]; g.lineWidth = .16 + r() * .14; const y = -2.6 + r() * 2.5, l = 3.6 * (1 - ((y + 1.6) / 4) ** 2); curva(g, -l + r(), y, 0, y + 1.1 + r() * .4, l - r(), y - .1); g.stroke() } for (let i = 0; i < 7; i++) linea(g, -4 + r(), -2.6 + r(), -4.9 + r() * .8, -3.6 + r() * 1.4); for (let i = 0; i < 6; i++) linea(g, 3.6 + r() * .5, -2.6 + r(), 4.3 + r() * .7, -3.6 + r() * 1.4)
  con(g, v.segni, () => { g.fillStyle = 'rgba(92,70,58,.75)'; for (const x of [-1.7, 1.8]) for (let i = 0; i < 9; i++) cerchio(g, x + Math.sin(i * 2.4) * .7, -3.4 + Math.cos(i * 1.7) * .65, .07) })
}
export function lumaca(g: G, t: number, v: Gradi): void {
  const o = Math.sin(t * .8) * .25; macchia(g, '#c9b48e', -4.4, 0, -2.6, -1.5, .6, -1.3, 2.2, -1.4, 2.9, -2.9, 3.6, -3.7, 4.4, -2.8, 4.7, -1.6, 3.6, -.3, 3, 0, -4.4, 0); tratto(g, '#c9b48e', .3); for (const [x, y] of [[3.3 + o, -5], [4.5 + o * .6, -4.7]]) { linea(g, 3.8, -3, x, y); g.fillStyle = '#2b2018'; cerchio(g, x, y, .24) }
  const s = g.createRadialGradient(-1.2, -4, .3, -.6, -2.9, 2.9); s.addColorStop(0, '#e9b684'); s.addColorStop(.6, '#b06f3e'); s.addColorStop(1, '#6e3f22'); g.fillStyle = s; cerchio(g, -.6, -2.9, 2.65, 2.5); tratto(g, 'rgba(74,38,18,.85)', .26); g.beginPath(); for (let a = 0; a < 15; a += .3) g.lineTo(-.6 + Math.cos(a) * a * .165, -2.9 + Math.sin(a) * a * .155); g.stroke()
  con(g, v.materia, () => { tratto(g, 'rgba(255,226,184,.5)', .1); for (let i = 0; i < 14; i++) { const a = i / 14 * 6.28; linea(g, -.6 + Math.cos(a) * 1.9, -2.9 + Math.sin(a) * 1.8, -.6 + Math.cos(a + .1) * 2.45, -2.9 + Math.sin(a + .1) * 2.3) } g.fillStyle = 'rgba(120,96,62,.55)'; for (let i = 0; i < 12; i++) cerchio(g, -3 + i * .56, -.5 - (i % 3) * .22, .11) })
  con(g, v.segni, () => { tratto(g, 'rgba(226,244,248,.55)', .18); linea(g, -4.4, .1, -11, .12) })
}
export function bruco(g: G, t: number, v: Gradi): void {
  const a = .62 + .38 * Math.sin(t * 1.6 + .6), n = 8; for (let i = n - 1; i >= 0; i--) { const u = i / (n - 1), x = 3.6 - u * (7.4 - a * 1.6), y = -.85 - Math.sin(u * Math.PI) * a * 1.9; g.fillStyle = i ? (i % 2 ? '#8fbf4b' : '#a9d45e') : '#d9893a'; cerchio(g, x, y, i ? .86 : .98); con(g, v.segni, () => { g.fillStyle = '#3a2a18'; cerchio(g, x, y + .85, .16, .24); g.fillStyle = '#f0e27a'; if (i) cerchio(g, x, y - .25, .17); tratto(g, 'rgba(240,255,220,.8)', .05); for (const q of [-.5, 0, .5]) linea(g, x + q * .7, y - .7, x + q, y - 1.35) }); if (!i) { occhio(g, x + .35, y - .2, .2); tratto(g, '#3a2a18', .12); linea(g, x + .1, y - .85, x + .5, y - 1.7); linea(g, x + .5, y - .7, x + 1.1, y - 1.4) } }
}
export function libellula(g: G, t: number, v: Gradi, giorno = false): void {
  const b = Math.sin(t * 38) * .22; for (const [x, a, l] of [[1.1, -1.15 + b, 6.4], [.2, -1.9 - b, 6], [1, 1.0 - b, 5.2], [.1, 1.75 + b, 4.9]]) { g.save(); g.translate(x, -.2); g.rotate(a); g.fillStyle = giorno ? 'rgba(74,132,168,.4)' : 'rgba(196,232,246,.42)'; cerchio(g, l * .52, 0, l * .5, .82); tratto(g, giorno ? 'rgba(40,92,124,.8)' : 'rgba(226,246,255,.8)', .12); g.beginPath(); g.ellipse(l * .52, 0, l * .5, .82, 0, 0, 7); g.stroke(); con(g, v.materia, () => { g.lineWidth = .06; linea(g, 0, 0, l, 0); for (let i = 1; i < 9; i++) linea(g, l * i * .11, -.7 * Math.sin(i * .35), l * i * .11 + .2, .7 * Math.sin(i * .35)); g.fillStyle = '#24424f'; g.fillRect(l * .84, -.62, .6, .3) }); g.restore() }
  for (let i = 0; i < 8; i++) { g.fillStyle = i % 2 ? '#1f7f96' : '#37b3c4'; cerchio(g, -1.2 - i * .95, .05 + i * .05, .62, .36 - i * .015) } g.fillStyle = '#2b9db2'; cerchio(g, .6, 0, 1.5, .85); g.fillStyle = '#1d6d84'; cerchio(g, 2.5, -.05, .62, .7); g.fillStyle = '#8fe3d8'; cerchio(g, 2.7, -.4, .42); cerchio(g, 2.7, .3, .4); con(g, v.segni, () => { g.fillStyle = 'rgba(10,50,60,.7)'; for (let i = 0; i < 6; i++) cerchio(g, 2.55 + (i % 3) * .15, -.52 + (i / 3 | 0) * .2, .05) })
}
/** La goccia grande in punta a una foglia: dentro, capovolto, c'è il prato. */
export function goccia(g: G, l: number, v: Gradi, giorno = false): void {
  g.save(); g.beginPath(); g.moveTo(0, -l * 1.5); g.bezierCurveTo(l * .5, -l * .7, l, -l * .3, l, .15 * l); g.arc(0, .15 * l, l, 0, Math.PI); g.bezierCurveTo(-l, -l * .3, -l * .5, -l * .7, 0, -l * 1.5); g.fillStyle = verticale(g, -l, l, giorno ? '#9fce8a' : '#2d6a3c', giorno ? '#cfeaf4' : '#8fc4d8', giorno ? '#eef9ff' : '#d8f0fa'); g.fill(); g.clip()
  con(g, v.segni, () => { for (let i = -6; i < 7; i++) { g.fillStyle = i % 2 ? '#2f7a3c' : '#5b9f45'; const x = i * l * .16; forma(g, g.fillStyle as string, x - l * .07, -l * 1.1, x + l * .07, -l * 1.1, x + l * .05 * (i % 3), -l * (.05 + .16 * ((i * 7 + 20) % 3))) } for (const [x, y, c] of [[-.4, .02, '#fff'], [.3, -.12, '#ee6a4c'], [.02, .18, '#fff']] as [number, number, string][]) { g.fillStyle = c; for (let i = 0; i < 6; i++) cerchio(g, x * l + Math.cos(i * 1.05) * l * .1, y * l + Math.sin(i * 1.05) * l * .1, l * .055); g.fillStyle = '#e9c04e'; cerchio(g, x * l, y * l, l * .05) } })
  g.restore(); g.fillStyle = 'rgba(255,255,255,.95)'; cerchio(g, -l * .42, -l * .2, l * .16, l * .28, .5); g.fillStyle = 'rgba(255,255,255,.6)'; cerchio(g, l * .3, l * .72, l * .34, l * .12, -.3)
}

// ── estate ──
export function stella(g: G, _t: number, v: Gradi): void {
  g.save(); g.scale(1, .82); g.rotate(.2); g.fillStyle = '#e2714b'; g.beginPath(); for (let i = 0; i < 10; i++) { const a = -1.57 + i * .628, l = i % 2 ? 1.25 : 3.1; if (i) g.quadraticCurveTo(Math.cos(a - .314) * (i % 2 ? 1.95 : 1.95), Math.sin(a - .314) * 1.95, Math.cos(a) * l, Math.sin(a) * l); else g.moveTo(Math.cos(a) * l, Math.sin(a) * l) } g.closePath(); g.fill(); tratto(g, '#e2714b', .5); g.stroke()
  g.fillStyle = 'rgba(255,214,180,.85)'; for (let i = 0; i < 5; i++) { const a = -1.57 + i * 1.257; for (const l of [.7, 1.35, 1.95, 2.5]) cerchio(g, Math.cos(a) * l, Math.sin(a) * l, .17 - l * .025) } con(g, v.segni, () => { g.fillStyle = 'rgba(140,48,24,.8)'; for (let i = 0; i < 5; i++) { const a = -1.57 + i * 1.257; for (const l of [.9, 1.4, 1.9]) for (const u of [-1, 1]) cerchio(g, Math.cos(a) * l - Math.sin(a) * u * .34, Math.sin(a) * l + Math.cos(a) * u * .34, .07) } }); g.restore()
}
export function polpo(g: G, t: number, v: Gradi): void {
  const su = Math.sin(t * 1.1) * .8; g.save(); g.translate(0, su); for (let i = 0; i < 7; i++) { const u = i - 3, o = Math.sin(t * 2.2 + i * 1.1) * 1.1; tratto(g, i % 2 ? '#a44f66' : '#c26a7e', .9); curva(g, u * .72, .8, u * 1.3 + o * .5, 3.2, u * 1.25 + o, 5.2 + Math.abs(o) * .3); g.stroke(); tratto(g, g.strokeStyle as string, .5); curva(g, u * 1.25 + o, 5.2 + Math.abs(o) * .3, u * 1.3 + o * 1.3, 6.3, u * 1.6 + o * 1.8, 6); g.stroke(); con(g, v.materia, () => { g.fillStyle = 'rgba(255,220,226,.85)'; for (const f of [.3, .5, .7, .88]) { const q = 1 - f; cerchio(g, q * q * u * .72 + 2 * q * f * (u * 1.3 + o * .5) + f * f * (u * 1.25 + o) + .22, q * q * .8 + 2 * q * f * 3.2 + f * f * (5.2 + Math.abs(o) * .3), .17) } }) }
  const s = g.createRadialGradient(-1, -3.4, .3, 0, -1.6, 4); s.addColorStop(0, '#eda5b3'); s.addColorStop(1, '#9c4560'); macchia(g, s, -2.5, 1, -2.2, -.2, -3.1, -1.7, -3.2, -5, 0, -5, 3.2, -5, 3.1, -1.7, 2.2, -.2, 2.5, 1, 0, 2, -2.5, 1); for (const u of [-1, 1]) { g.fillStyle = '#f6ead6'; cerchio(g, u * 1.15, -.35, .72, .62); g.fillStyle = '#1b0d15'; g.fillRect(u * 1.15 - .42, -.48, .84, .26) } con(g, v.segni, () => { g.fillStyle = 'rgba(120,38,66,.55)'; for (let i = 0; i < 16; i++) cerchio(g, Math.sin(i * 2.4) * 2.2, -3 + Math.cos(i * 1.9) * 1.5, .12 + (i % 3) * .06) }); g.restore()
}
export function bottiglia(g: G, t: number, v: Gradi): void {
  g.save(); g.rotate(-.42 + Math.sin(t * 1.2) * .08); g.fillStyle = 'rgba(116,190,150,.5)'; g.beginPath(); g.roundRect(-4, -1.5, 6, 3, 1); g.fill(); g.beginPath(); g.moveTo(1.7, -1.3); g.quadraticCurveTo(2.8, -.7, 4.4, -.62); g.lineTo(4.4, .62); g.quadraticCurveTo(2.8, .7, 1.7, 1.3); g.fill(); g.fillStyle = '#f3e6c6'; g.beginPath(); g.roundRect(-3.2, -.85, 4.3, 1.7, .4); g.fill(); g.fillStyle = '#c0483a'; g.fillRect(-1.4, -.86, .5, 1.72); g.fillStyle = '#b98552'; g.fillRect(4.2, -.55, 1.1, 1.1); tratto(g, 'rgba(214,250,232,.85)', .16); g.beginPath(); g.roundRect(-4, -1.5, 6, 3, 1); g.stroke(); linea(g, -3.3, -1.1, 1, -1.1)
  con(g, v.segni, () => { tratto(g, 'rgba(84,56,34,.8)', .07); for (const y of [-.5, -.25, 0, .25, .5]) { linea(g, -2.9, y, -1.6, y); linea(g, -.7, y, .5 + (y > .4 ? -.5 : .3), y) } }); g.restore()
}
/** Reti, corda, assi, cirripedi e nome sul gozzo: ha l'origine e la grandezza della barca. */
const RETI = foglio(25, 16, 44, 10)
export function barca(g: G, _t: number, v: Gradi): void {
  RETI(g, v.materia, 0, FERMA, g => { macchia(g, 'rgba(66,96,108,.95)', -23.5, -9, -21, -14.2, -17, -13.4, -13.4, -14, -11.8, -8.2); tratto(g, 'rgba(178,206,204,.75)', .2); for (let i = 0; i < 6; i++) { linea(g, -23 + i * 2, -9, -20.4 + i * 1.6, -13); linea(g, -21.6 + i * 1.9, -13 + (i % 2) * .4, -23 + i * 2.2 - .6, -9.2) } g.fillStyle = '#e8794a'; for (const [x, y] of [[-21.6, -11.6], [-18, -13.4], [-14, -12.4]]) cerchio(g, x, y, .62); tratto(g, '#d9c6a2', .42); for (const y of [-8.6, -9.3, -10]) { g.beginPath(); g.ellipse(15.5, y, 2.1, .6, 0, 0, 7); g.stroke() } })
  con(g, v.materia, () => { tratto(g, 'rgba(10,16,36,.55)', .18); curva(g, -23, -3.4, 4, 1.2, 25, -4.6); g.stroke(); curva(g, -19, .4, 2, 3.6, 21, -.4); g.stroke(); for (const [x, y] of [[-15, -4], [-3, -2.6], [9, -2.6], [19, -4.4], [-9, .6], [4, 1.4], [14, .8]]) linea(g, x, y, x + .3, y + 1.9); g.strokeStyle = 'rgba(158,178,226,.3)'; g.lineWidth = .1; for (let i = 0; i < 9; i++) curva(g, -20 + i * 4.6, -2.5 + (i % 2) * 2.2, -18 + i * 4.6, -1.9 + (i % 2) * 2.2, -16.4 + i * 4.6, -2.3 + (i % 2) * 2.2), g.stroke() })
  con(g, v.segni, () => { g.save(); g.translate(6.5, -4.75); g.rotate(-.1); g.fillStyle = '#eef3ff'; g.font = '600 2.1px Barlow, sans-serif'; g.fillText('Marinella', 0, 0); g.restore(); for (let i = 0; i < 12; i++) { const x = -9 + i * 1.7, y = 4.3 - Math.abs(i - 6) * .06; g.fillStyle = '#c8cbbd'; cerchio(g, x, y, .34, .28); g.fillStyle = '#5a5f5c'; cerchio(g, x, y - .06, .14, .1) } })
}
export function alga(g: G, t: number, h: number, c: string, v: Gradi): void {
  for (const [i, u] of [-1.2, 0, 1.3].entries()) { const o = Math.sin(t * 1.1 + i * 1.4 + h) * 1.3, a = h * (1 - Math.abs(u) * .22); tratto(g, c, .55); curva(g, u, 0, u - o * .5, -a * .5, u + o, -a); g.stroke(); con(g, v.materia, () => { for (const f of [.3, .5, .7, .88]) { const q = 1 - f, x = q * q * u + 2 * q * f * (u - o * .5) + f * f * (u + o), y = -2 * q * f * a * .5 - f * f * a; g.fillStyle = c; cerchio(g, x + .5, y, .55, .2, -.5); cerchio(g, x - .5, y + .3, .55, .2, .5) } }) }
}
export function gabbiano(g: G, t: number, v: Gradi, giorno = false): void {
  const b = Math.sin(t * 5) * 1.5; tratto(g, giorno ? '#5d7690' : '#e8eef6', .62); curva(g, -5.6, -.8 - b, -2.8, -2.6 - b * .3, 0, 0, 2.8, -2.6 - b * .3, 5.6, -.8 - b); g.stroke(); g.fillStyle = giorno ? '#7d93aa' : '#f6f9fd'; cerchio(g, .2, .15, 1.7, .56); cerchio(g, 1.8, -.2, .56, .5); forma(g, '#eea23c', 2.3, -.3, 3.2, -.05, 2.3, .1); con(g, v.materia, () => { tratto(g, '#2a3342', .22); for (const u of [-1, 1]) for (const q of [0, .35, .7]) linea(g, u * (4.6 + q), -1.2 - b * .8 + q * .3, u * (5.2 + q * .6), -.4 - b * .9 + q * .3); occhio(g, 1.95, -.3, .11) })
}

// ── autunno ──
export function scoiattolo(g: G, t: number, v: Gradi): void {
  const o = Math.sin(t * 1.375) * .25, m = Math.sin(t * 11) * .12; macchia(g, verticale(g, -12, 0, '#d9773a', '#9a4320'), -1.5, -.4, -5.4, -1.2, -5.2 + o, -6, -5.4 + o, -11.6, -1.7 + o, -11, .6 + o, -10, -.7 + o, -8.2, -2.6, -8.8, -2.5, -6, -2.2, -3, -.6, -1.4)
  macchia(g, '#b5562a', -1.9, 0, -2.3, -4.8, .4, -5.6, 2.3, -5.4, 2.2, -2.4, 2.3, -.6, 1.6, 0); macchia(g, '#f0dcc0', .8, -.6, .4, -3.6, 1.6, -4.9, 2.6, -3, 1.9, -.6); g.fillStyle = '#9a4320'; cerchio(g, -.3, -1.5, 1.45, 1.5); cerchio(g, .8, -.2, 1.35, .36)
  g.fillStyle = '#b5562a'; cerchio(g, 1.6, -6.5, 1.5, 1.3, .15); macchia(g, '#b5562a', .5, -7.3, .3, -9.2, .9, -9.4, 1.5, -8.6, 1.4, -7.5); macchia(g, '#9a4320', 1.5, -7.5, 1.7, -9, 2.2, -9, 2.3, -8.2, 2.1, -7.4); g.fillStyle = '#f0dcc0'; cerchio(g, 2.4, -5.95, .7, .52); g.fillStyle = '#2b1710'; cerchio(g, 3.05, -6.4, .22); occhio(g, 1.9, -6.8, .32)
  g.save(); g.translate(3.2, -4 + m); g.fillStyle = '#c28a48'; cerchio(g, 0, .2, .75, .95); g.fillStyle = '#6e4a2a'; g.beginPath(); g.ellipse(0, -.3, .86, .55, 0, Math.PI, 0); g.fill(); linea(g, 0, -.8, .1, -1.2); g.restore(); tratto(g, '#b5562a', .6); linea(g, 1.5, -4.4, 2.7, -3.8 + m); linea(g, 1.7, -3.6, 2.7, -3.3 + m)
  con(g, v.materia, () => { tratto(g, 'rgba(255,196,140,.55)', .11); for (let i = 0; i < 22; i++) { const u = i / 22, y = -1.6 - u * 8.6; linea(g, -3.9 + Math.sin(u * 3) * .5 + o * u, y, -4.8 + o * u, y - .9); linea(g, -3 + Math.sin(u * 3) * .4 + o * u, y, -2.6 + o * u, y - .9) } }); con(g, v.segni, () => { tratto(g, 'rgba(255,255,255,.8)', .05); for (const a of [-.25, 0, .25]) linea(g, 2.8, -6, 4.3, -6 + a * 2); tratto(g, 'rgba(60,34,16,.7)', .06); for (const u of [-.5, -.2, .1, .4]) { linea(g, 3.2 + u, -4.75 + m, 3.4 + u, -4.35 + m); linea(g, 3.4 + u, -4.75 + m, 3.2 + u, -4.35 + m) } })
}
export function volpe(g: G, t: number, v: Gradi): void {
  const f = 1 + .025 * Math.sin(t * 1.5); macchia(g, verticale(g, -7, 0, '#e07a35', '#a5461d'), -7.4, -.2, -8, -5.2 * f, -1.6, -6.3 * f, 5.4, -6.6 * f, 6.8, -1.8, 6.8, 0, 4, 0); macchia(g, '#c55d28', 6.6, -.1, 8.6, -3.4, 4.6, -4, .4, -4.2, -3.4, -1.9, -5.4, -.8, -6.6, -.1); macchia(g, '#f6ead8', -3.2, -1.9, -5.4, -1, -6.8, -.1, -4, .2, -1.6, -.1, -1.6, -1.5, -3.2, -1.9)
  // Il muso sulla coda, con le orecchie fuori dalla sagoma: è da quelle che si riconosce.
  g.save(); g.translate(4.1, -2.5); macchia(g, 'rgba(110,40,14,.55)', -2.9, -.2, -2.6, -3, .1, -2.9, 1.6, -2.7, 2.6, -.8, 1, .6, -2.9, -.2); macchia(g, '#e88a42', -2.5, -.6, -2.2, -2.5, .1, -2.4, 2, -2.2, 3.7, .4, 3.6, 1, 2.4, 1.2, -.4, 1.7, -2.5, -.6); macchia(g, '#f6ead8', .2, .2, 1.6, -.2, 3.6, .5, 3.5, 1, 2.4, 1.2, .8, 1.4, .2, .2); for (const [x, c] of [[-1.7, '#b5521f'], [.1, '#e88a42']] as [number, string][]) { forma(g, c, x - .7, -1.8, x + .1, -4.1, x + 1, -1.9); forma(g, '#2b1710', x - .1, -3, x + .1, -4.1, x + .55, -3) } g.fillStyle = '#1b0f0a'; cerchio(g, 3.6, .55, .36, .3); tratto(g, '#2b1710', .2); curva(g, .6, -.55, 1.1, -.15, 1.6, -.5); g.stroke(); con(g, v.segni, () => { tratto(g, 'rgba(255,255,255,.8)', .05); for (const a of [0, .3, .6]) linea(g, 2.8, .7, 4.6, .5 + a * 1.6) }); g.restore()
  con(g, v.materia, () => { tratto(g, 'rgba(255,206,150,.5)', .11); for (let i = 0; i < 30; i++) { const u = i / 30, x = -6.6 + u * 11.6, y = -2.8 - Math.sin(u * 3.1) * 2.6 * f + (i % 3) * .7; linea(g, x, y, x - .7, y + .35) } tratto(g, 'rgba(120,44,14,.4)', .11); for (let i = 0; i < 12; i++) linea(g, 5.6 - i * .75, -2.6 + (i % 3) * .6, 4.9 - i * .75, -2.4 + (i % 3) * .6) })
}
export function castagne(g: G, _t: number, v: Gradi): void {
  tratto(g, '#a9b45a', .16); for (let i = 0; i < 26; i++) { const a = Math.PI + i / 25 * Math.PI; linea(g, Math.cos(a) * 2, -1.6 + Math.sin(a) * 1.5, Math.cos(a) * 3.5, -1.6 + Math.sin(a) * 2.7) } macchia(g, '#8a9444', -2.7, -.2, -3.1, -3, 0, -3.1, 3.1, -3, 2.7, -.2, 0, .3, -2.7, -.2); macchia(g, '#e9dcb4', -2, -.4, -2.1, -2.4, 0, -2.4, 2.1, -2.4, 2, -.4, 0, 0, -2, -.4)
  for (const u of [-1, 1]) { const s = g.createRadialGradient(u * .85 - .3, -1.7, .1, u * .85, -1.2, 1.3); s.addColorStop(0, '#c67a45'); s.addColorStop(1, '#4f2413'); macchia(g, s, u * .85, -2.5, u * .85 + 1.1, -1.7, u * .85 + .8, -.5, u * .85, -.2, u * .85 - .8, -.5, u * .85 - 1.1, -1.7, u * .85, -2.5) } con(g, v.materia, () => { g.fillStyle = '#e2c9a0'; for (const u of [-1, 1]) cerchio(g, u * .85, -.5, .5, .2); tratto(g, 'rgba(255,214,170,.6)', .1); for (const u of [-1, 1]) for (const q of [-.35, 0, .35]) linea(g, u * .85 + q, -2 + Math.abs(q), u * .85 + q * 1.3, -.8) })
  con(g, v.segni, () => { tratto(g, 'rgba(220,228,150,.9)', .07); for (let i = 0; i < 40; i++) { const a = Math.PI + (i * .618 % 1) * Math.PI, l = 1.9 + (i * .37 % 1) * .8; linea(g, Math.cos(a) * l, -1.3 + Math.sin(a) * l * .7, Math.cos(a) * (l + .8), -1.3 + Math.sin(a) * (l + .8) * .75) } })
}
/** I vetri, il ferro e la ruggine della lanterna, con la sua origine; attorno, una falena. */
export function lanterna(g: G, t: number, v: Gradi): void {
  con(g, v.materia, () => { g.fillStyle = 'rgba(255,255,255,.34)'; forma(g, g.fillStyle as string, -5.6, -23, -3.4, -23, -5.6, -12); forma(g, g.fillStyle as string, 1.4, -23, 2.6, -23, 1.4, -17); tratto(g, 'rgba(120,60,10,.35)', .14); linea(g, -5.9, -7, -1, -5.6); linea(g, 1, -8, 5.6, -6); const r = caso(33), C = ['#a4562a', '#7e3d1e', '#c4743a']; for (let i = 0; i < 46; i++) { const su = i % 3; g.fillStyle = C[su]; const x = -8 + r() * 16, y = su === 0 ? -24.4 + r() * 1 : su === 1 ? -4.6 + r() * 4.2 : -25.5 - r() * 5; if (su === 2 && Math.abs(x) > 3.4 + (-25 - y) * -.1) continue; cerchio(g, x, y, .12 + r() * .34, .1 + r() * .2) } g.fillStyle = '#6a707e'; for (const x of [-7.4, 7.4]) for (const y of [-24, -4.2]) cerchio(g, x, y, .3) })
  con(g, 1, () => { const a = t * 1.7, x = Math.cos(a) * 11 + 1, y = -20 + Math.sin(a * 1.6) * 7, b = Math.abs(Math.sin(t * 19)); g.save(); g.translate(x, y); g.rotate(.4 * Math.sin(a)); for (const u of [-1, 1]) { g.save(); g.scale(u * (.35 + .65 * b), 1); macchia(g, '#d9c8a8', 0, -.6, 2.6, -2.2, 2.7, -.2, 2.4, 1.4, 0, .7); con(g, v.materia, () => { g.fillStyle = '#7a5c3e'; cerchio(g, 1.6, -.5, .34); tratto(g, 'rgba(122,92,62,.7)', .09); linea(g, .3, 0, 2.4, -.9); linea(g, .3, .2, 2.2, .7) }); g.restore() } g.fillStyle = '#8a6c4c'; cerchio(g, 0, 0, .38, 1.15); g.restore() })
}
export function coccinella(g: G, t: number, v: Gradi): void {
  con(g, v.segni, () => { g.save(); g.rotate(Math.sin(t * .4) * .3); tratto(g, '#15100e', .1); for (const u of [-.6, 0, .6]) linea(g, u, 0, u * 1.2, .55); g.fillStyle = '#15100e'; cerchio(g, 1.05, -.35, .42); g.fillStyle = '#d8301f'; g.beginPath(); g.ellipse(0, 0, 1.15, 1.05, 0, Math.PI, 0); g.fill(); g.fillStyle = '#15100e'; for (const [x, y] of [[-.5, -.3], [.1, -.65], [.5, -.25], [-.1, -.2]]) cerchio(g, x, y, .15); g.fillStyle = 'rgba(255,255,255,.8)'; cerchio(g, -.35, -.72, .2, .09, -.5); g.restore() })
}
export function ghiande(g: G, _t: number, v: Gradi): void {
  for (const [x, a] of [[-1.3, -1.2], [1.2, 1.05]] as [number, number][]) { g.save(); g.translate(x, -.95); g.rotate(a); g.fillStyle = verticale(g, -1, 1.8, '#d3a05a', '#8a5a2c'); cerchio(g, 0, .5, .85, 1.25); g.fillStyle = '#6e4a2a'; g.beginPath(); g.ellipse(0, -.2, 1.02, .75, 0, Math.PI, 0); g.fill(); tratto(g, '#6e4a2a', .22); linea(g, 0, -.9, .2, -1.5); g.fillStyle = 'rgba(255,240,210,.6)'; cerchio(g, -.35, .4, .13, .5); con(g, v.segni, () => { tratto(g, 'rgba(196,150,104,.8)', .06); for (let i = -3; i < 4; i++) { linea(g, i * .25, -.3, i * .25 + .3, -.75); linea(g, i * .25, -.3, i * .25 - .3, -.75) } }); g.restore() }
}
export function bacche(g: G, t: number, v: Gradi): void {
  const o = Math.sin(t * 1.4) * .3; tratto(g, '#5a4334', .34); curva(g, 0, 0, -.6, -4, 1.6 + o, -8.4); g.stroke(); curva(g, -.1, -3.6, 1.6, -5, 3.2 + o, -5.2); g.stroke(); curva(g, .3, -6, -1.4, -7.2, -2.4 + o, -7); g.stroke(); for (const [x, y] of [[1.6 + o, -8.9], [3.5 + o, -5], [-2.8 + o, -6.8]]) { const s = g.createRadialGradient(x - .3, y - .3, .1, x, y, 1.1); s.addColorStop(0, '#ff8d6a'); s.addColorStop(1, '#a81f1c'); g.fillStyle = s; cerchio(g, x, y, .95, 1.1); con(g, v.materia, () => { tratto(g, '#3a2418', .12); for (const a of [-.5, 0, .5]) linea(g, x, y - 1, x + a, y - 1.6); g.fillStyle = 'rgba(255,255,255,.9)'; cerchio(g, x - .3, y - .35, .16, .24) }) }
}
export const luccichio = (g: G, x: number, y: number, l: number, o: number, c: string): void => { if (o < .04) return; con(g, lim(o, 0, 1), () => { alone(g, x, y, l * 1.4, c, .8); g.fillStyle = `rgb(${c})`; forma(g, g.fillStyle, x - l, y, x, y - l * .12, x + l, y, x, y + l * .12); forma(g, g.fillStyle, x, y - l, x + l * .12, y, x, y + l, x - l * .12, y) }) }
