// app-barre-odometer-04-12 (Franz 04/12 08:11 sulla 0.2.2578, «non vedo animazioni, tutte le barre sono ferme. Anche i numeri»): alla prima
// home la barra del tabellone partiva appena montata, mentre la colonna era ancora nascosta e il suo blocco entrava trasparente e sfocato
// (entrataHome.ts); a blocco visibile era già ferma. Barre e numeri partono alla loro comparsa quando si vedono: pagina in primo piano,
// elemento nello schermo, colonna non nascosta, nessun blocco della home che sfuma ancora. Come Comparsa in HomeEntrance.kt.
import { ID } from './entrataHome'

/** Le cose che dicono se un elemento si vede. */
export type Vista = { pagina: boolean; inVista: boolean; visibile: boolean; entrata: boolean }

export const siVede = (v: Vista): boolean => v.pagina && v.inVista && v.visibile && !v.entrata

/** Se un blocco non finisce mai di entrare, barre e numeri partono comunque dopo 2,5 s (EntrataHome.COMPARSA_MAX_MS). */
export const COMPARSA_MAX_MS = 2500

/** Un blocco della home sta ancora sfumando: le dissolvenze dell'entrata, non la salita che dura di più. */
const entraAncora = (): boolean =>
  typeof document.getAnimations === 'function' &&
  document.getAnimations().some((a) => a.id === ID && a.playState !== 'finished' && !!(a.effect as KeyframeEffect | null)?.getKeyframes?.().some((k) => k.opacity != null))

/** Chiama `go` una volta, al primo fotogramma in cui `node` si vede; torna la funzione che rinuncia. */
export function quandoSiVede(node: HTMLElement, go: () => void): () => void {
  let raf = 0
  let done = false
  let inVista = typeof IntersectionObserver !== 'function'
  let t0 = 0
  const check = (now: number) => {
    raf = 0
    if (done) return
    if (!t0) t0 = now
    const ok = siVede({ pagina: document.visibilityState !== 'hidden', inVista, visibile: getComputedStyle(node).visibility === 'visible', entrata: entraAncora() })
    if (ok || (inVista && now - t0 > COMPARSA_MAX_MS)) { done = true; io?.disconnect(); go(); return }
    if (inVista) raf = requestAnimationFrame(check)
  }
  const io = typeof IntersectionObserver === 'function'
    ? new IntersectionObserver((es) => { inVista = es.some((e) => e.isIntersecting); if (inVista && !raf && !done) raf = requestAnimationFrame(check) })
    : null
  if (io) io.observe(node)
  else raf = requestAnimationFrame(check)
  return () => { done = true; io?.disconnect(); cancelAnimationFrame(raf) }
}
