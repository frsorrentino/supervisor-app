// app-animazione-barre-numeri-03-12 (Franz 03/12 22:20, «un'animazione di caricamento alla visualizzazione di tutte le progress bar e anche
// ai numeri nel tabellone»). Le barre si riempiono da 0 alla prima comparsa e dal vecchio al nuovo valore quando cambia, con la molla
// --spring-settle 280 22 della raccolta (docs/proposte/2026-11-26-animazioni-fedeli/originale/shared/tokens.css), massa 1; le percentuali
// del tabellone salgono con la loro barra sulla stessa curva; i contatori del tabellone (1/6) cambiano col rotolo della cifra. Il relay
// aggiorna di continuo: a valore uguale niente si muove. Lo stesso in rules/Riempimento.kt.
import { reducedMotion } from './motion'

export const K = 280
export const C = 22

/** Da dove parte la barra che deve mostrare `next`, se prima mostrava `prev` (null alla prima comparsa); null: al posto, senza moto. */
export function from(prev: number | null, next: number, reduced: boolean): number | null {
  if (reduced) return null
  if (prev == null) return next > 0 ? 0 : null
  if (prev === next) return null
  return prev
}

// La molla da 0 a 1 partita ferma, integrata a passi di 1 ms; ferma entro un millesimo da 1, quasi senza velocità.
const CURVE: number[] = []
let settled = -1
{
  let x = 0, v = 0
  for (let i = 0; i <= 2000; i++) {
    CURVE.push(x)
    if (settled < 0 && Math.abs(1 - x) < 1e-3 && Math.abs(v) < 0.05) settled = i
    const a = -K * (x - 1) - C * v
    v += a * 0.001
    x += v * 0.001
  }
}
export const DURATION_MS = settled

/** La posizione della molla dopo `t` secondi. */
export const at = (t: number): number => CURVE[Math.max(0, Math.min(CURVE.length - 1, Math.floor(t * 1000)))]

/** La stessa curva come easing CSS, per le barre con element.animate(): un punto ogni 16 ms, l'ultimo 1. */
let cached = ''
export function easing(): string {
  if (cached) return cached
  const pts: string[] = []
  for (let ms = 0; ms < DURATION_MS; ms += 16) pts.push(+CURVE[ms].toFixed(4) + '')
  cached = `linear(${pts.join(', ')}, 1)`
  return cached
}

/** I numeri del tabellone: la cifra rotola solo quando cambia; alla comparsa e a valore uguale no. */
export const rolls = (prev: number | null, next: number): boolean => prev != null && prev !== next

/**
 * La barra: `use:riempi={pct}` sul pieno, al posto dell'animazione della sua larghezza. La larghezza resta quella del valore nuovo (la
 * scrive Svelte); la barra cresce in `scale` orizzontale dal valore mostrato prima, come l'entrata della home (entrataHome.ts), con
 * element.animate: lo stile scritto da Svelte non la tocca. Un cambio a metà riparte da dove la barra è arrivata.
 */
export function riempi(node: HTMLElement, value: number) {
  let shown: number | null = null
  let anim: Animation | null = null
  let a0 = 0
  // Il valore che la barra mostra adesso: a metà corsa il punto della curva, altrimenti l'ultimo.
  const current = (): number | null => (anim && shown != null ? a0 + (shown - a0) * at(Number(anim.currentTime ?? DURATION_MS) / 1000) : shown)
  const go = (v: number) => {
    const start = from(shown, v, reducedMotion())
    const cur = start == null ? null : anim ? current() : start
    anim?.cancel()
    anim = null
    shown = v
    if (cur == null || v <= 0) return
    a0 = cur
    anim = node.animate([{ scale: `${Math.max(0, cur / v)} 1`, transformOrigin: '0 50%' }, { scale: '1 1', transformOrigin: '0 50%' }], { duration: DURATION_MS, easing: easing() })
    anim.onfinish = () => { anim = null }
  }
  go(value)
  return {
    update(v: number) { if (v !== shown) go(v) },
    destroy() { anim?.cancel() },
  }
}

/**
 * Il numero che sale con la sua barra: `use:conta={pct}` su un elemento vuoto; scrive il valore arrotondato, sulla stessa curva e
 * negli stessi tempi della barra. Cifre tabulari nello stile di chi lo usa.
 */
export function conta(node: HTMLElement, value: number) {
  let shown: number | null = null
  let raf = 0
  let a = 0, b = 0, t0 = 0
  const tick = (now: number) => {
    const t = (now - t0) / 1000
    const k = t * 1000 >= DURATION_MS ? 1 : at(t)
    node.textContent = String(Math.round(a + (b - a) * Math.min(k, 1)))
    raf = k >= 1 ? 0 : requestAnimationFrame(tick)
  }
  const go = (v: number) => {
    const start = from(shown, v, reducedMotion())
    const cur = raf ? Number(node.textContent) : start
    cancelAnimationFrame(raf); raf = 0
    shown = v
    if (start == null) { node.textContent = String(v); return }
    a = cur ?? start; b = v; t0 = performance.now()
    node.textContent = String(Math.round(a))
    raf = requestAnimationFrame(tick)
  }
  go(value)
  return {
    update(v: number) { if (v !== shown) go(v) },
    destroy() { cancelAnimationFrame(raf) },
  }
}
