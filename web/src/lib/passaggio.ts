// app-cambio-sessione-30-12 (Franz 30/12 12:41 e 12:51, «leggermente più lenta»): nel pannello del desktop, cambiando sessione, barra e campo
// restano fermi e si muove solo la conversazione. Quella di prima esce, quella nuova entra dalla parte in cui sta nell'elenco. Durate e curva del
// prototipo in .claude/proposte/2026-12-30-cambio-sessione. Il pannello chiama `window.supervisorPassa(nome, { verso, mosso })`, concordato
// con tema-plasma il 30/12: `verso` 1 se nell'elenco sta più in basso, -1 se più in alto; `mosso` false per frecce, rotella e scorciatoie.
export type Verso = { verso: number; mosso: boolean }

/** La richiesta del pannello, ripulita; null se manca il nome. */
export function chiesto(name: unknown, x: unknown): ({ name: string } & Verso) | null {
  if (typeof name !== 'string' || !name.trim()) return null
  const o = (x && typeof x === 'object' ? x : {}) as { verso?: unknown; mosso?: unknown }
  return { name: name.trim(), verso: Math.sign(Number(o.verso) || 0), mosso: o.mosso === true }
}

/** Millisecondi di uscita, entrata, attesa prima di entrare e dissolvenza del campo; `y` i punti da cui parte la chat nuova. */
export const tempi = ({ verso, mosso }: Verso) => mosso
  ? { via: 140, entra: 290, dopo: 60, y: verso ? 18 * verso : 0, campo: 80 }
  : { via: 60, entra: 90, dopo: 0, y: 0, campo: 60 }

const CURVA = 'cubic-bezier(.23, 1, .32, 1)'
const mine = new WeakMap<Element, Animation>()
function play(el: Element, frames: Keyframe[], o: KeyframeAnimationOptions) {
  mine.get(el)?.cancel()
  mine.set(el, el.animate(frames, { easing: CURVA, ...o }))
}
const stop = (el: Element) => { mine.get(el)?.cancel(); mine.delete(el) }

/** I pezzi di una chat: `fade` si dissolvono, `lines` è la conversazione che si muove, `field` è il campo. */
function parts(view: Element) {
  const chat = view.querySelector(':scope > section') ?? view
  const all = [...chat.children].filter(e => e.tagName !== 'DIALOG')
  return { fade: all.filter(e => !e.matches('.bar')), field: all.filter(e => e.matches('.bar')), lines: chat.querySelector(':scope > .stage > .lines') }
}

type Look = { opacity: string; transform: string }
export type Dove = Map<Element, Look>
/** Dove sono adesso i pezzi delle chat che si vedono: chi cambia idea a metà riparte da lì. */
export function dove(views: Iterable<Element>): Dove {
  const out: Dove = new Map()
  for (const v of views) {
    if (getComputedStyle(v).visibility === 'hidden') continue
    const p = parts(v)
    for (const e of [...p.fade, ...p.field, ...(p.lines ? [p.lines] : [])]) { const c = getComputedStyle(e); out.set(e, { opacity: c.opacity, transform: c.transform }) }
  }
  return out
}

const at = (y: number) => (y ? `translateY(${y}px)` : 'none')

/** Il passaggio, a cambio già fatto nella pagina: `old` è appena passata dietro, `now` è davanti. Senza la chat (`ready` false) restano le sagome. */
export function passa(old: Element | null, now: Element | null, was: Dove, x: Verso, ready: boolean) {
  const T = tempi(x)
  if (old) {
    const p = parts(old)
    // Dietro la chat è nascosta: resta in vista, e sopra, finché è uscita.
    play(old, [{ visibility: 'visible', zIndex: 1 }, { visibility: 'visible', zIndex: 1 }], { duration: T.via })
    for (const e of p.fade) play(e, [{ opacity: was.get(e)?.opacity ?? 1, overflow: 'clip' }, { opacity: 0, overflow: 'clip' }], { duration: T.via, fill: 'forwards' })
    for (const e of p.field) play(e, [{ opacity: was.get(e)?.opacity ?? 1 }, { opacity: 0 }], { duration: T.campo, fill: 'forwards' })
    if (p.lines) play(p.lines, [{ transform: was.get(p.lines)?.transform ?? 'none' }, { transform: at(-T.y * .6) }], { duration: T.via, fill: 'forwards' })
  }
  if (!now) return
  stop(now)
  const p = parts(now), back = p.fade.some(e => was.has(e))
  for (const e of p.field) stop(e)
  for (const e of p.fade) {
    if (!ready && e.matches('.stage')) { stop(e); continue }
    play(e, [{ opacity: was.get(e)?.opacity ?? 0, overflow: 'clip' }, { opacity: 1, overflow: 'clip' }], { duration: T.entra, delay: back ? 0 : T.dopo, fill: 'backwards' })
  }
  if (!p.lines) return
  if (!ready) stop(p.lines)
  else play(p.lines, [{ transform: was.get(p.lines)?.transform ?? at(T.y) }, { transform: 'none' }], { duration: T.entra, delay: back ? 0 : T.dopo, fill: 'backwards' })
}

/** La chat che tardava è arrivata: prende il posto delle sagome, dalla stessa parte. */
export function arrivata(now: Element | null, x: Verso) {
  const lines = now && parts(now).lines
  if (!lines) return
  const T = tempi(x)
  play(lines, [{ opacity: 0, transform: at(T.y) }, { opacity: 1, transform: 'none' }], { duration: T.entra, delay: x.mosso ? 40 : 0, fill: 'backwards' })
}
