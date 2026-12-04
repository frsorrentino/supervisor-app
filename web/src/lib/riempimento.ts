// app-animazione-barre-numeri-03-12 (Franz 03/12 22:20, «un'animazione di caricamento alla visualizzazione di tutte le progress bar e anche
// ai numeri nel tabellone»). Le barre si riempiono da 0 alla prima comparsa e dal vecchio al nuovo valore quando cambia, con la molla
// --spring-settle 280 22 della raccolta (docs/proposte/2026-11-26-animazioni-fedeli/originale/shared/tokens.css), massa 1; le percentuali
// del tabellone salgono con la loro barra sulla stessa curva; i contatori del tabellone (1/6) cambiano col rotolo della cifra. Il relay
// aggiorna di continuo: a valore uguale niente si muove. Lo stesso in rules/Riempimento.kt.
import { reducedMotion } from './motion'
import { quandoSiVede } from './comparsa'

// app-barre-odometer-04-12 (Franz 04/12 12:5x, «forse sono un po' troppo rapide»): una volta e mezza più lenta della settle 280 22, con
// lo stesso smorzamento (0,66, lo stesso piccolo rimbalzo): ferma in circa 940 ms invece di 616. Come rules/Riempimento.kt.
export const K = 120
export const C = 14.5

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
 * app-barre-odometer-04-12: alla comparsa resta vuota finché si vede (comparsa.ts) e poi si riempie verso l'ultimo valore; prima correva
 * appena montata, dietro la colonna nascosta e il blocco che entrava.
 */
export function riempi(node: HTMLElement, value: number) {
  let shown: number | null = null
  let anim: Animation | null = null
  let hold: Animation | null = null
  let stop = () => {}
  let want = value
  let a0 = 0
  // Il valore che la barra mostra adesso: a metà corsa il punto della curva, altrimenti l'ultimo.
  const current = (): number | null => (anim && shown != null ? a0 + (shown - a0) * at(Number(anim.currentTime ?? DURATION_MS) / 1000) : shown)
  const corri = (cur: number, v: number) => {
    if (v <= 0) return
    a0 = cur
    anim = node.animate([{ scale: `${Math.max(0, cur / v)} 1`, transformOrigin: '0 50%' }, { scale: '1 1', transformOrigin: '0 50%' }], { duration: DURATION_MS, easing: easing() })
    anim.onfinish = () => { anim = null }
  }
  const go = (v: number) => {
    want = v
    if (hold) return
    const start = from(shown, v, reducedMotion())
    if (start != null && shown == null && typeof node.animate === 'function') {
      // Vuota e ferma finché non si vede; lo stile scritto da Svelte non la tocca.
      hold = node.animate([{ scale: '0 1', transformOrigin: '0 50%' }, { scale: '0 1', transformOrigin: '0 50%' }], { duration: 1, fill: 'forwards' })
      stop = quandoSiVede(node, () => {
        hold?.cancel()
        hold = null
        stop = () => {}
        shown = want
        if (!reducedMotion()) corri(0, want)
      })
      return
    }
    const cur = start == null ? null : anim ? current() : start
    anim?.cancel()
    anim = null
    shown = v
    if (cur == null || v <= 0) return
    corri(cur, v)
  }
  go(value)
  return {
    update(v: number) { if (v !== (hold ? want : shown)) go(v) },
    destroy() { stop(); hold?.cancel(); anim?.cancel() },
  }
}
