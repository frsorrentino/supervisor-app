// app-stagioni-bozza-31-12: i pennelli delle scene del campo, in comune fra stagioniScene.ts, stagioniCristalli.ts e stagioniDettagli.ts.
export type G = CanvasRenderingContext2D
export type Caso = () => number

export const AMBRA = '255,178,63'
export const caso = (s: number): Caso => () => { s = s + 0x6D2B79F5 | 0; let t = Math.imul(s ^ s >>> 15, 1 | s); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296 }
export const tra = (r: Caso, a: number, b: number) => a + (b - a) * r()
export const lim = (x: number, a: number, b: number) => Math.min(b, Math.max(a, x))
export const liscio = (a: number, b: number, x: number) => { x = lim((x - a) / (b - a), 0, 1); return x * x * (3 - 2 * x) }
export const dosso = (x: number, c: number, l: number) => Math.exp(-(((x - c) / l) ** 2))
export const scelto = <T>(r: Caso, a: T[]): T => a[r() * a.length | 0]

export const tela = (W: number, H: number, z: number, f: (g: G) => void) => {
  const c = document.createElement('canvas'); c.width = Math.max(1, Math.ceil(W * z)); c.height = Math.max(1, Math.ceil(H * z))
  const g = c.getContext('2d')!; g.scale(z, z); f(g); return c
}
/**
 * Una figura piccola ripetuta molte volte: si disegna una volta per risoluzione (3, 6 o 12 punti per pixel) e si copia, così ingrandita resta nitida.
 * Le copie hanno grandezze diverse e possono stare a cavallo di due risoluzioni: si tengono le ultime due, se no ogni copia rifarebbe il disegno.
 */
export const figura = (W: number, H: number, f: (g: G, d: number) => void) => {
  const pronte = new Map<number, { c: HTMLCanvasElement; q: number }>()
  return { W, H, di(k: number, d = 0) {
    const z = k <= 3 ? 3 : k <= 6 ? 6 : 12, q = Math.round(d * 4) / 4; let p = pronte.get(z)
    if (!p || p.q !== q) { p = { c: tela(W, H, z, g => f(g, q)), q }; pronte.delete(z); pronte.set(z, p); if (pronte.size > 2) pronte.delete(pronte.keys().next().value!) }
    return p.c
  } }
}
export const alone = (g: G, x: number, y: number, r: number, c: string, a: number) => {
  const s = g.createRadialGradient(x, y, 0, x, y, r)
  s.addColorStop(0, `rgba(${c},${a})`); s.addColorStop(.3, `rgba(${c},${a * .42})`); s.addColorStop(.65, `rgba(${c},${a * .1})`); s.addColorStop(1, `rgba(${c},0)`)
  g.fillStyle = s; g.fillRect(x - r, y - r, 2 * r, 2 * r)
}
export const verticale = (g: G, a: number, b: number, ...c: string[]) => { const s = g.createLinearGradient(0, a, 0, b); c.forEach((x, i) => s.addColorStop(i / (c.length - 1), x)); return s }
export const punto = (c: string) => figura(16, 16, g => alone(g, 8, 8, 8, c, 1))
export const cerchio = (g: G, x: number, y: number, a: number, b = a, giro = 0) => { g.beginPath(); g.ellipse(x, y, a, b, giro, 0, 7); g.fill() }
export const linea = (g: G, ...p: number[]) => { g.beginPath(); for (let i = 0; i < p.length; i += 2) g.lineTo(p[i], p[i + 1]); g.stroke() }
export const forma = (g: G, c: string, ...p: number[]) => { g.fillStyle = c; g.beginPath(); for (let i = 0; i < p.length; i += 2) g.lineTo(p[i], p[i + 1]); g.closePath(); g.fill() }
