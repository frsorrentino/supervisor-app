// app-barre-odometer-04-12 (Franz 04/12 08:11, «per i numeri mi immagino un'animazione del genere»): i numeri del tabellone sono l'Odometer
// di designbookmark.com/motion/odometer (sorgenti in docs/proposte/2026-11-26-animazioni-fedeli/originale/odometer). Ogni colonna di cifre
// rotola sulla sua molla, --spring-settle 280 22 di tokens.css; il riporto va a sinistra una colonna alla volta, 70 ms dopo l'altra; un
// salto grande gira al più due giri. Le cifre stanno su un tamburo basso (raggio 0,9 dell'altezza), con sfocatura verticale e stiramento
// dalla loro velocità; le colonne in testa crescono e si chiudono con la molla di larghezza --count-width 380 22. Compare da 0 quando si
// vede (comparsa.ts) e poi rotola solo quando il valore cambia; col movimento ridotto è il testo, al posto. Lo stesso in rules/Odometro.kt.
import { quandoSiVede } from './comparsa'
import { ridotto } from './molla'

// Franz 04/12 12:5x, «forse sono un po' troppo rapide»: le molle dell'originale una volta e mezza più lente, con lo stesso smorzamento
// (settle 280 22 → 120 14,5, come le barre; count-width 380 22 → 160 14,3), e il riporto da 70 a 100 ms. Come rules/Odometro.kt.
export const K = 120
export const C = 14.5
export const WK = 160
export const WC = 14.3
export const STAGGER_MS = 100
export const R = 0.9
export const WINDOW_EM = 1.32

/** Le colonne: almeno tre (fino a 999), di più solo per un numero più lungo. */
export const digits = (v: number): number => Math.max(3, String(Math.abs(Math.trunc(v))).length)

/** Da dove parte alla comparsa (null: prima volta) o a un cambio; null: al posto, senza moto. Uguale alle barre (riempimento.ts). */
export function from(prev: number | null, next: number, reduced: boolean): number | null {
  if (reduced) return null
  if (prev == null) return next !== 0 ? 0 : null
  if (prev === next) return null
  return prev
}

/** La meta della colonna `c` (0 sono le unità) per il valore `v`: i giri interi. */
export const target = (v: number, c: number): number => Math.floor(v / 10 ** c)

/** La cifra di posto `i` nella colonna `c`: vuota prima di 0, oltre `max`, e a 0 nelle colonne in testa. */
export const glyph = (i: number, c: number, max: number): string =>
  i < 0 || i * 10 ** c > max || (c > 0 && i === 0) ? '' : String(((i % 10) + 10) % 10)

/** Un salto grande gira al più due giri: la posizione si sposta di giri interi e la cifra in vista resta la stessa. */
export function jump(x: number, t: number, c: number): number {
  const d = t - x
  return Math.abs(d) > 25 && (c === 0 || x >= 1) ? x + Math.trunc((d - Math.sign(d) * 15) / 10) * 10 : x
}

/** Le cifre sul tamburo: lo spostamento in altezze di cifra, la scala verticale e l'opacità della cifra `i` con la colonna a `x`. */
export function drum(i: number, x: number): { y: number; scaleY: number; alpha: number } {
  const a = Math.max(-1.5, Math.min(1.5, (i - x) / R))
  const cs = Math.cos(a)
  return { y: R * Math.sin(a), scaleY: cs, alpha: cs * cs * cs }
}

/** La sfocatura verticale in px di una colonna che va a `v` giri al secondo, con cifre alte `h` px: a passi di un quarto. */
export const blur = (v: number, h: number): number => Math.round(Math.min(Math.abs(v) * h * 0.0032, h * 0.16) * 4) / 4
export const stretch = (v: number, h: number): number => 1 + Math.min(Math.abs(v) * h * 0.00005, 0.16)
export const scaleX = (w: number): number => 0.45 + 0.55 * Math.max(0, Math.min(1, w))
export const opacity = (w: number): number => Math.max(0, Math.min(1, Math.max(0, w) * 1.5 - 0.2))

type Spring = { x: number; v: number; t: number; k: number; c: number }
const spring = (x: number, k: number, c: number): Spring => ({ x, v: 0, t: x, k, c })
const step = (s: Spring, dt: number) => { const a = -s.k * (s.x - s.t) - s.c * s.v; s.v += a * dt; s.x += s.v * dt }
const still = (s: Spring) => Math.abs(s.x - s.t) < 1e-3 && Math.abs(s.v) < 1e-3
const snap = (s: Spring) => { s.x = s.t; s.v = 0 }

export type Column = { c: number; s: Spring; w: Spring; wait: number }

/** Il contatore di `n` colonne (la 0 sono le unità), avanzato a fotogrammi: 4 sottopassi, al più 1/30 s per fotogramma. */
export class Engine {
  readonly max: number
  readonly columns: Column[]
  value = 0
  constructor(readonly n: number) {
    this.max = 10 ** n - 1
    this.columns = Array.from({ length: n }, (_, c) => ({ c, s: spring(0, K, C), w: spring(c === 0 ? 1 : 0, WK, WC), wait: -1 }))
  }
  private aim(col: Column, t: number, instant: boolean) {
    if (instant) { col.s.x = col.s.t = t; col.s.v = 0 } else { col.s.x = jump(col.s.x, t, col.c); col.s.t = t }
    col.w.t = col.c === 0 || t > 0 ? 1 : 0
    if (instant) snap(col.w)
  }
  set(v: number, instant = false) {
    this.value = v
    for (const col of this.columns) {
      if (instant) { col.wait = -1; this.aim(col, target(v, col.c), true) }
      else if (col.c === 0) this.aim(col, target(v, 0), false)
      else if (col.wait < 0) col.wait = (col.c * STAGGER_MS) / 1000
    }
  }
  frame(dt: number) {
    const d = Math.min(dt, 1 / 30)
    for (const col of this.columns) if (col.wait >= 0) {
      col.wait -= d
      if (col.wait <= 0) { col.wait = -1; this.aim(col, target(this.value, col.c), false) }
    }
    for (let k = 0; k < 4; k++) for (const col of this.columns) { step(col.s, d / 4); step(col.w, d / 4) }
  }
  get still(): boolean { return this.columns.every((col) => col.wait < 0 && still(col.s) && still(col.w)) }
  settle() { for (const col of this.columns) { col.wait = -1; this.aim(col, target(this.value, col.c), true) } }
}

const NS = 'http://www.w3.org/2000/svg'
let uid = 0
let defs: SVGDefsElement | null = null
function filterDefs(): SVGDefsElement {
  if (defs?.isConnected) return defs
  const svg = document.createElementNS(NS, 'svg')
  svg.setAttribute('aria-hidden', 'true')
  svg.style.cssText = 'position:absolute;width:0;height:0'
  defs = document.createElementNS(NS, 'defs')
  svg.appendChild(defs)
  document.body.appendChild(svg)
  return defs
}

/**
 * `use:odometro={n}` su un elemento vuoto (classe `odo`, lo stile in Kpi7.svelte): disegna il numero come l'originale. Col movimento
 * ridotto scrive il testo e basta. Cifre tabulari, colore e carattere di chi lo contiene.
 */
export function odometro(root: HTMLElement, value: number) {
  let shown: number | null = null
  let eng: Engine | null = null
  let stop = () => {}
  let raf = 0
  let last = 0
  let H = 0, DW = 0, Rp = 1
  let filters: SVGFilterElement[] = []
  type Col = { col: Column; el: HTMLElement; nodes: HTMLElement[]; g: SVGFEGaussianBlurElement; id: string; blur: number }
  let cols: Col[] = []
  let probe: HTMLElement | null = null

  const plain = (v: number) => { clear(); root.classList.remove('odo'); root.textContent = String(v) }
  function clear() { cancelAnimationFrame(raf); raf = 0; filters.forEach((f) => f.remove()); filters = []; cols = []; eng = null; root.replaceChildren() }

  function build(n: number) {
    clear()
    root.classList.add('odo')
    eng = new Engine(n)
    probe = document.createElement('span')
    probe.className = 'probe'
    probe.textContent = '0'
    root.appendChild(probe)
    for (let c = n - 1; c >= 0; c--) {
      const el = document.createElement('span')
      el.className = 'col'
      // Una cifra ferma e invisibile dà alla colonna la linea di base del testo: il numero sta sulla riga come prima.
      const base = document.createElement('span')
      base.className = 'base'
      base.textContent = '0'
      el.appendChild(base)
      const nodes = Array.from({ length: 4 }, () => { const d = document.createElement('span'); d.className = 'dg'; el.appendChild(d); return d })
      const f = document.createElementNS(NS, 'filter')
      const id = 'odb' + uid++
      f.id = id
      f.setAttribute('x', '-20%'); f.setAttribute('y', '-60%'); f.setAttribute('width', '140%'); f.setAttribute('height', '220%')
      const g = document.createElementNS(NS, 'feGaussianBlur')
      g.setAttribute('stdDeviation', '0 0')
      f.appendChild(g)
      filterDefs().appendChild(f)
      filters.push(f)
      cols.push({ col: eng.columns[c], el, nodes, g, id, blur: 0 })
      root.appendChild(el)
    }
    measure()
  }

  function measure() {
    if (!probe) return
    const r = probe.getBoundingClientRect()
    H = r.height; DW = r.width; Rp = H * R
  }

  function render() {
    if (!eng) return
    if (!H) measure()
    for (const k of cols) {
      const s = k.col.s, x = s.x, base = Math.floor(x)
      k.nodes.forEach((n, j) => {
        const i = base - 1 + j
        const txt = glyph(i, k.col.c, eng!.max)
        if (n.textContent !== txt) n.textContent = txt
        const a = Math.max(-1.5, Math.min(1.5, ((i - x) * H) / Rp)), cs = Math.cos(a)
        n.style.transform = `translate3d(-50%,${(Rp * Math.sin(a)).toFixed(2)}px,0) scaleY(${cs.toFixed(3)})`
        n.style.opacity = (cs * cs * cs).toFixed(3)
      })
      const w = Math.max(0, k.col.w.x)
      k.el.style.width = (w * DW).toFixed(2) + 'px'
      k.el.style.opacity = String(opacity(w))
      const b = blur(s.v, H)
      if (b !== k.blur) {
        k.blur = b
        if (b < 0.25) k.el.style.filter = 'none'
        else { k.g.setAttribute('stdDeviation', `0 ${b}`); k.el.style.filter = `url(#${k.id})` }
      }
      k.el.style.transform = `scale(${scaleX(w).toFixed(3)},${stretch(s.v, H).toFixed(3)})`
    }
  }

  const loop = (now: number) => {
    if (!eng) return
    eng.frame((now - last) / 1000)
    last = now
    if (eng.still) { eng.settle(); render(); raf = 0; return }
    render()
    raf = requestAnimationFrame(loop)
  }
  const run = () => { if (!raf) { last = performance.now(); raf = requestAnimationFrame(loop) } }

  let want = value
  let waiting = false
  const ready = (n: number, at: number) => { if (!eng || eng.n !== n) { build(n); eng!.set(at, true) } }

  function go(v: number) {
    want = v
    if (waiting) return
    const reduced = ridotto()
    if (reduced || typeof requestAnimationFrame !== 'function') { shown = v; plain(v); return }
    const start = from(shown, v, reduced)
    if (start == null) { shown = v; ready(digits(v), v); eng!.set(v, true); render(); return }
    ready(digits(v), eng ? eng.value : start)
    if (shown == null) {
      // Alla comparsa: da 0, quando si vede; un valore nuovo nel frattempo diventa la meta.
      waiting = true
      eng!.set(0, true)
      render()
      stop = quandoSiVede(root, () => {
        waiting = false
        stop = () => {}
        shown = want
        ready(digits(want), 0)
        eng!.set(want)
        run()
      })
      return
    }
    shown = v
    eng!.set(v)
    run()
  }

  go(value)
  document.fonts?.ready.then(() => { measure(); render() })
  return {
    update(v: number) { if (v !== (waiting ? want : shown)) go(v) },
    destroy() { stop(); clear() },
  }
}
