// app-web-animazioni-cpu-26-12: la luce che gira attorno al foglio della master (bordoMaster.ts) correva su `offset-path`, che il browser
// ricalcola e ridipinge a ogni fotogramma insieme al bordo mascherato, grande quanto il foglio: da sola costava più di tutte le altre.
// Qui lo stesso percorso di `rect() round`, scritto come posizioni e rotazioni già pronte: la luce si dipinge una volta e la scheda grafica
// la sposta. Stessa partenza, stesso verso, stesso punto dell'orologio; una posizione ogni PASSO_MS.
import { GIRO_MS, posizione, RAGGIO_PX } from './bordoMaster'
import { inizio, PASSO_MS, passi } from './passo'

export interface Punto { x: number; y: number; a: number }
/** I raggi degli angoli, in senso orario dall'alto a sinistra. */
export type Raggi = [number, number, number, number]
/** L'altezza della luce, e il punto (a un terzo circa della lunghezza) che sta sul bordo. */
const ALTA_PX = 24
const ANCORA = 0.35

/** Il bordo di un rettangolo w × h dagli angoli tondi: dalla frazione percorsa in senso orario al punto e alla direzione, in gradi. */
export function percorso(w: number, h: number, raggi: Raggi): (f: number) => Punto {
  // Raggi troppo grandi per il lato: si riducono tutti insieme, come fa il CSS.
  const k = Math.min(1, ...([[0, 1, w], [1, 2, h], [2, 3, w], [3, 0, h]] as const).map(([i, j, lato]) => raggi[i] + raggi[j] > 0 ? lato / (raggi[i] + raggi[j]) : 1))
  const [tl, tr, br, bl] = raggi.map((r) => r * k)
  const arco = (r: number) => (Math.PI * r) / 2
  // Ogni tratto: quanto è lungo e dove si è dopo `d` px. Un arco parte dalla direzione `a` e gira di 90 gradi attorno al suo centro.
  const curva = (cx: number, cy: number, r: number, a: number) => (d: number): Punto => {
    const g = a + (d / arco(r)) * 90, t = (g * Math.PI) / 180
    return { x: cx + r * Math.sin(t), y: cy - r * Math.cos(t), a: g }
  }
  const tratti: [number, (d: number) => Punto][] = [
    [w - tl - tr, (d) => ({ x: tl + d, y: 0, a: 0 })], [arco(tr), curva(w - tr, tr, tr, 0)],
    [h - tr - br, (d) => ({ x: w, y: tr + d, a: 90 })], [arco(br), curva(w - br, h - br, br, 90)],
    [w - br - bl, (d) => ({ x: w - br - d, y: h, a: 180 })], [arco(bl), curva(bl, h - bl, bl, 180)],
    [h - bl - tl, (d) => ({ x: 0, y: h - bl - d, a: 270 })], [arco(tl), curva(tl, tl, tl, 270)],
  ]
  const giro = tratti.reduce((s, [l]) => s + l, 0)
  return (f) => {
    let d = (((f % 1) + 1) % 1) * giro
    for (const [l, dove] of tratti) { if (l > 0 && d <= l) return dove(d); d -= l }
    return tratti[0][1](0)
  }
}

/** La luce con l'ancora sul punto, girata lungo il bordo. */
export const trasforma = (p: Punto): string => `translate(${p.x - RAGGIO_PX * ANCORA}px, ${p.y - ALTA_PX / 2}px) rotate(${p.a}deg)`

/** Un giro intero, un fotogramma per passo: il primo e l'ultimo sono lo stesso punto. */
export function fotogrammi(w: number, h: number, raggi: Raggi): { transform: string }[] {
  const p = percorso(w, h, raggi), n = passi(GIRO_MS)
  return Array.from({ length: n + 1 }, (_, i) => ({ transform: trasforma(p(posizione((i * GIRO_MS) / n))) }))
}

/**
 * La luce sull'elemento, attorno al suo contenitore. Mentre il foglio si muove (`fermo`) sta dov'è sul bordo che cambia misura, senza
 * animazione; all'arrivo riparte da lì (app-master-scorrimento-scatti-01-12).
 */
export function luce(el: HTMLElement, fermo: boolean) {
  const box = el.parentElement!
  let an: Animation | null = null, t = Date.now() % GIRO_MS, misura = ''
  const raggi = (): Raggi => {
    const s = getComputedStyle(box)
    return [s.borderTopLeftRadius, s.borderTopRightRadius, s.borderBottomRightRadius, s.borderBottomLeftRadius].map((r) => parseFloat(r) || 0) as Raggi
  }
  const tempo = () => (an?.currentTime == null ? t : Number(an.currentTime) % GIRO_MS)
  function disegna() {
    const w = box.offsetWidth, h = box.offsetHeight, r = raggi(), m = `${w}|${h}|${r}|${fermo}`
    // Senza misura il foglio non è più nella pagina (o è nascosto): una luce lasciata viva lì sveglierebbe la pagina a ogni fotogramma.
    if (!w || !h) { an?.cancel(); an = null; misura = ''; t = Date.now() % GIRO_MS; return }
    if (m === misura) return
    misura = m; t = tempo(); an?.cancel(); an = null
    if (fermo) { el.style.transform = trasforma(percorso(w, h, r)(posizione(t))); return }
    an = el.animate(fotogrammi(w, h, r), { duration: GIRO_MS, iterations: Infinity, easing: `steps(${GIRO_MS / PASSO_MS})` })
    an.startTime = inizio(Number(document.timeline.currentTime) - t)
  }
  const ro = new ResizeObserver(disegna)
  // La luce nasce al primo avviso, prima che il fotogramma si dipinga: all'avvio un foglio può nascere e sparire senza `destroy`.
  ro.observe(box)
  return { update(f: boolean) { fermo = f; disegna() }, destroy() { ro.disconnect(); an?.cancel() } }
}
