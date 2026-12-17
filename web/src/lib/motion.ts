// Il movimento condiviso con il telefono (docs/plans/2026-10-31-animazioni-app.md). Stessa molla di CmMotion.bounce.
const z = 0.7, w = 20, T = 0.62, wd = w * Math.sqrt(1 - z * z)

export const reducedMotion = (): boolean => typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches

/** Per `animate:flip`: da 0 a 1 con circa il 5% di sforamento. */
export function bounceEase(t: number): number {
  if (t >= 1) return 1
  const s = t * T
  return 1 - Math.exp(-z * w * s) * (Math.cos(wd * s) + (z * w / wd) * Math.sin(wd * s))
}
export const bounceMs = (): number => (reducedMotion() ? 0 : T * 1000)

const cssCurve = (name: string): string => getComputedStyle(document.documentElement).getPropertyValue(name).trim() || 'ease-out'

/** Voce 3: quando lo stato cambia l'icona riparte da 0,9 col rimbalzo e dalla dissolvenza senza; al primo disegno niente. */
export function popOnChange(el: HTMLElement, value: unknown) {
  let last = value
  return {
    update(v: unknown) {
      if (v === last) return
      last = v
      if (reducedMotion() || !el.animate) return
      el.animate([{ transform: 'scale(.9)' }, { transform: 'scale(1)' }], { duration: T * 1000, easing: cssCurve('--spring-bounce') })
      el.animate([{ opacity: 0.3 }, { opacity: 1 }], { duration: 180, easing: 'cubic-bezier(0.23, 1, 0.32, 1)' })
    },
  }
}

/**
 * Voce 1 di app-animazioni-otto-26-11 (Copia che risponde): quando il valore cambia il contenuto riparte da 0,9 con la molla veloce,
 * senza rimbalzo, e dalla dissolvenza; al primo disegno niente, con le animazioni ridotte niente.
 */
export function swapOnChange(el: HTMLElement, value: unknown) {
  let last = value
  return {
    update(v: unknown) {
      if (v === last) return
      last = v
      if (reducedMotion() || !el.animate) return
      el.animate([{ transform: 'scale(.9)', opacity: 0 }, { transform: 'scale(1)', opacity: 1 }], { duration: 200, easing: cssCurve('--spring-fast') })
    },
  }
}

export const FINISH_STILL_MS = 2000, FINISH_GAP_MS = 10000
export type FinishScene = { fingerDown: boolean; listMoving: boolean; sinceTouchMs: number; wasOnScreen: boolean; writing: boolean; sheetOpen: boolean; distancePx: number; viewportPx: number; sinceLastMs: number }

/** Voce 2: lo scorrimento non deve mai rubare il dito. Se manca una condizione la voce diventa verde dove si trova e basta. */
export const finishScrollAllowed = (s: FinishScene): boolean =>
  !s.fingerDown && !s.listMoving && s.sinceTouchMs >= FINISH_STILL_MS && s.wasOnScreen && !s.writing && !s.sheetOpen &&
  Math.abs(s.distancePx) <= s.viewportPx && s.sinceLastMs >= FINISH_GAP_MS

const out = (t: number) => 1 - (1 - t) ** 4

/**
 * L'uscita di una riga o di una scheda chiusa da una conferma (app-prove-chiusura-anim-16-11, Franz 16/11 09:58: in «Da provare» la
 * scheda approvata faceva un giro su se stessa e spesso si vedeva male): si chiude in altezza e sfuma in 160 ms, come le altre
 * schede che si chiudono, e chi sta sotto sale. Con la riduzione del movimento solo la dissolvenza. È l'uscita di tutte le schede
 * chiuse da una conferma (app-uscite-uniformi-16-11, Franz 16/11 10:14): Da provare, Decidi, Da seguire.
 * Lo stesso in Fx.kt (`leaveExit`).
 */
export const LEAVE_MS = 160, LEAVE_FADE_MS = 120
export const leaveOut = (node: Element) => {
  if (reducedMotion()) return { duration: LEAVE_FADE_MS, css: (t: number) => `opacity: ${t}` }
  const h = (node as HTMLElement).offsetHeight
  return { duration: LEAVE_MS, easing: out, css: (t: number) => `overflow: hidden; height: ${(h * t).toFixed(1)}px; opacity: ${t}` }
}

/** Voce 4: un solo passaggio per tutti i tasti che lavorano: tasto, conferma, attesa, esito. */
export const pass = () => ({ duration: reducedMotion() ? 0 : 200, easing: out, css: (t: number) => `opacity: ${t}; transform: scale(${0.96 + 0.04 * t})` })

/**
 * Voce 5: la sezione si apre in altezza, così quel che sta sotto non salta. Come un foglio (app-effetti-movimenti-04-11, punto
 * 5): il contenuto scende dal bordo della testata piegato all'indietro di 14° e si distende mentre l'altezza cresce; chiudendo
 * si ripiega. Con la riduzione delle animazioni, solo dissolvenza.
 */
export const SHEET_DEG = 14
export const fold = (_: Element, { ms = 260 }: { ms?: number } = {}) => ({
  duration: ms, easing: out,
  css: (t: number) => (reducedMotion() ? `opacity: ${t}` : `overflow: hidden; grid-template-rows: ${t}fr; opacity: ${Math.min(1, t * 1.6)}; transform: perspective(900px) rotateX(${(-SHEET_DEG * (1 - t)).toFixed(2)}deg); transform-origin: 50% 0`),
})

// Il cambio forma dei menu (Franz, 01/11: «l'animazione deve riguardare anche il contenuto»; growFromPress in PhoneTheme.kt):
// pannello e contenuto crescono insieme dal punto premuto, come un solo oggetto, da un quinto della grandezza e mai da zero.
export const MENU_FROM = 0.2
const OPEN_MS = T * 1000, CLOSE_MS = 160, BLUR_PX = 6, PRESS_FRESH_MS = 1000
let lastPress: { x: number; y: number; at: number; el: Element | null } | null = null
if (typeof addEventListener === 'function') addEventListener('pointerdown', (e) => {
  const el = e.target instanceof Element ? e.target.closest('[data-testid], button, a, [role="button"]') : null
  lastPress = { x: e.clientX, y: e.clientY, at: performance.now(), el }
}, { capture: true, passive: true })

/** Il perno della crescita, in pixel dal bordo del menu: il punto premuto; senza un tocco recente [fallback], come frazioni del menu. */
export function pressOrigin(r: { left: number; top: number; width: number; height: number }, press: { x: number; y: number } | null, fallback: [number, number] = [1, 0]): string {
  return press ? `${press.x - r.left}px ${press.y - r.top}px` : `${r.width * fallback[0]}px ${r.height * fallback[1]}px`
}
const recentPress = () => (lastPress && performance.now() - lastPress.at < PRESS_FRESH_MS ? lastPress : null)

/** Per i menu in `{#if}`: `transition:growFromPress`. Si può invertire a metà, e la chiusura è più rapida dell'apertura. */
export const growFromPress = (node: Element) => {
  const o = pressOrigin(node.getBoundingClientRect(), recentPress())
  return ({ direction }: { direction?: 'in' | 'out' | 'both' } = {}) => ({
    duration: reducedMotion() ? 0 : direction === 'out' ? CLOSE_MS : OPEN_MS, easing: direction === 'out' ? out : bounceEase,
    css: (t: number) => `transform-origin: ${o}; scale: ${MENU_FROM + (1 - MENU_FROM) * t}; opacity: ${Math.min(1, t * 6)}; filter: blur(${(BLUR_PX * Math.min(1, Math.max(0, (1 - t) / 0.6))).toFixed(2)}px)`,
  })
}

/**
 * Tutti i `<dialog>` dell'app, in un posto solo: crescono dal tasto all'apertura e ci tornano alla chiusura, anche a metà
 * corsa. `close()` aspetta la fine dell'uscita. Restano fuori gli avvisi, che non nascono da un menu e stanno al centro.
 */
export function installDialogGrow() {
  if (typeof HTMLDialogElement !== 'function') return
  const P = HTMLDialogElement.prototype, show = P.showModal, close = P.close
  const runs = new WeakMap<HTMLDialogElement, { all: Animation[]; closing: boolean }>()
  const grows = (d: HTMLDialogElement) => !reducedMotion() && !!d.animate && !d.matches('.alert, .revdlg, .closef')
  P.showModal = function (this: HTMLDialogElement) {
    const r = runs.get(this)
    if (r?.closing) { r.closing = false; for (const a of r.all) { a.onfinish = null; a.updatePlaybackRate(1); a.play() } return }
    show.call(this)
    if (!grows(this)) return
    const transformOrigin = pressOrigin(this.getBoundingClientRect(), recentPress(), [0.5, 1])
    const all = [
      this.animate([{ scale: MENU_FROM, opacity: 0, transformOrigin, filter: `blur(${BLUR_PX}px)` }, { opacity: 1, offset: 0.15 }, { filter: 'blur(0px)', offset: 0.4 }, { scale: 1, opacity: 1, transformOrigin, filter: 'blur(0px)' }], { duration: OPEN_MS, easing: cssCurve('--spring-bounce'), fill: 'backwards' }),
      this.animate({ opacity: [0, 1] }, { duration: OPEN_MS, pseudoElement: '::backdrop', fill: 'backwards' }),
    ]
    runs.set(this, { all, closing: false })
  }
  P.close = function (this: HTMLDialogElement, value?: string) {
    const r = runs.get(this)
    if (!r || !this.open || !grows(this)) { runs.delete(this); close.call(this, value); return }
    if (r.closing) return
    r.closing = true
    let left = r.all.length
    for (const a of r.all) {
      a.effect?.updateTiming({ fill: 'both' })
      a.onfinish = () => { if (--left || !r.closing) return; runs.delete(this); close.call(this, value); for (const x of r.all) x.cancel() }
      a.updatePlaybackRate(-(OPEN_MS / CLOSE_MS)); a.play()
    }
  }
  // Esc passa dalla stessa uscita.
  document.addEventListener('cancel', (e) => { if (e.target instanceof HTMLDialogElement && runs.has(e.target) && !e.defaultPrevented) { e.preventDefault(); e.target.close() } }, true)
}

/**
 * Il morphing delle pagine (compito app-audit-grafica-animazioni-04-11, parte 2): la voce premuta (una casella del tabellone, una
 * voce della home che porta altrove, una voce di menu) diventa la pagina che apre, e all'Indietro la pagina torna in quella voce.
 * Con le View Transitions di `smooth`: la voce e la pagina portano a turno lo stesso nome, `morph`. La pagina si dichiara con
 * `data-morph-target`. Senza un tocco recente, con la riduzione delle animazioni o senza la voce di partenza: niente, resta la
 * dissolvenza di sempre.
 */
const MORPH = 'morph'
let morphBack: { el: Element; key: string | null } | null = null
/** La voce di partenza ridisegnata nel frattempo (la home torna da capo): la si ritrova per `data-testid` o per etichetta. */
const keyOf = (el: Element): string | null => {
  const id = el.getAttribute('data-testid'), label = el.getAttribute('aria-label')
  return id ? `[data-testid="${CSS.escape(id)}"]` : label ? `${el.tagName.toLowerCase()}[aria-label="${CSS.escape(label)}"]` : null
}
const named = (el: Element | null, on: boolean) => { if (el instanceof HTMLElement || el instanceof SVGElement) el.style.viewTransitionName = on ? MORPH : '' }
const onScreen = (el: Element) => { const r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0 && r.bottom > 0 && r.top < innerHeight }

export type Morph = { before: () => void; after: () => void; done: () => void }

export function morphStart(kind: 'open' | 'back'): Morph | null {
  if (reducedMotion()) return null
  if (kind === 'open') {
    const src = recentPress()?.el ?? null
    if (!src || !src.isConnected || !onScreen(src) || src.closest('[data-morph-target]')) return null
    morphBack = { el: src, key: keyOf(src) }
    named(src, true)
    let dst: Element | null = null
    return {
      before: () => named(src, false),
      after: () => { dst = document.querySelector('[data-morph-target]'); named(dst, true) },
      done: () => named(dst, false),
    }
  }
  const from = document.querySelector('[data-morph-target]'), back = morphBack
  morphBack = null
  if (!from || !back) return null
  named(from, true)
  let dst: Element | null = null
  return {
    before: () => named(from, false),
    after: () => {
      const el = back.el.isConnected ? back.el : back.key ? document.querySelector(back.key) : null
      if (el && onScreen(el)) { dst = el; named(dst, true) }
    },
    done: () => named(dst, false),
  }
}

/**
 * La linea del lavoro in corso che finisce (app-effetti-movimenti-04-11, punto 7): si raccoglie verso il centro prendendo il verde
 * di «finito» fino a un punto, che poi si spegne. Col movimento ridotto sparisce e basta.
 */
export const GATHER_MS = 520
export const gather = (_: Element) => ({
  duration: reducedMotion() ? 0 : GATHER_MS,
  css: (t: number, u: number) => {
    const k = Math.min(1, u / 0.6)
    const sx = 1 - 0.985 * (1 - (1 - k) ** 3)
    const o = u > 0.6 ? 1 - (u - 0.6) / 0.4 : 1
    return `transform: scaleX(${sx.toFixed(3)}); transform-origin: 50% 50%; background: var(--good); opacity: ${o.toFixed(3)}; --edge-sweep: none`
  },
})

/**
 * Il Genie dei menu (app-genie-menu-09-11, approvato da Franz il 09/11 22:14; Genie.kt nell'app): dal tasto premuto cade una goccia che
 * si gonfia fino al pannello in 0,32 s e le voci passano da sfocate a nitide; chiudendo, lo stesso all'indietro e più svelto. Il
 * pannello resta alla sua misura: la goccia è un ritaglio (`clip-path`), non una scala, così il testo non si deforma. Le voci leggono
 * `--genie-k` (0 nascoste e sfocate, 1 nitide). Senza un tocco recente la goccia parte dal lato `fallback` del pannello.
 */
export const GENIE_OPEN_MS = 320, GENIE_CLOSE_MS = 220, GENIE_DROP = 0.3, GENIE_CONTENT = 0.55
export type GenieRect = { left: number; top: number; right: number; bottom: number; radius: number }
const easeOut3 = (t: number) => { const u = Math.min(1, Math.max(0, t)); return 1 - (1 - u) ** 3 }
/** Il riquadro della goccia nel pannello `w`×`h` all'avanzamento `p`, sotto il tasto (`cx`); come Genie.rect in Kotlin. */
export function genieRect(p: number, w: number, h: number, cx: number, drop: number, r: number): GenieRect {
  const q = Math.min(1, Math.max(0, p))
  const clampX = (dw: number) => Math.min(Math.max(0, w - dw), Math.max(0, cx - dw / 2))
  if (q <= GENIE_DROP) {
    const t = q / GENIE_DROP, dw = drop * (0.55 + 0.45 * t), dh = drop * (0.55 + 0.75 * t), x = clampX(dw)
    return { left: x, top: 0, right: x + dw, bottom: dh, radius: dw / 2 }
  }
  const t = easeOut3((q - GENIE_DROP) / (1 - GENIE_DROP)), dw = drop, dh = drop * 1.3, x0 = clampX(dw)
  return { left: x0 * (1 - t), top: 0, right: x0 + dw + (w - x0 - dw) * t, bottom: dh + (h - dh) * t, radius: dw / 2 + (r - dw / 2) * t }
}
/** Quanto si vedono le voci all'avanzamento `p`: niente fino a GENIE_CONTENT, poi a salire. */
export const genieContent = (p: number) => Math.min(1, Math.max(0, (p - GENIE_CONTENT) / (1 - GENIE_CONTENT)))
/** Per i menu in `{#if}`: `transition:genie`. */
export const genie = (node: Element, { fallback = 1 }: { fallback?: number } = {}) => {
  const r = node.getBoundingClientRect(), press = recentPress()
  const cx = press ? press.x - r.left : r.width * fallback
  return ({ direction }: { direction?: 'in' | 'out' | 'both' } = {}) => ({
    duration: reducedMotion() ? 0 : direction === 'out' ? GENIE_CLOSE_MS : GENIE_OPEN_MS, easing: (t: number) => t,
    css: (t: number) => {
      const g = genieRect(t, r.width, r.height, cx, 44, 14)
      return `clip-path: inset(${g.top.toFixed(1)}px ${(r.width - g.right).toFixed(1)}px ${(r.height - g.bottom).toFixed(1)}px ${g.left.toFixed(1)}px round ${g.radius.toFixed(1)}px); --genie-k: ${genieContent(t).toFixed(3)}`
    },
  })
}

/**
 * Una sessione che si apre o si chiude nella lista della home (app-sessioni-apri-chiudi-17-12). Il posto della riga lo aprono e lo
 * chiudono i vicini con l'`animate:flip` che c'è già: Svelte toglie dal flusso la riga che esce (`position: absolute` più un `transform`
 * che la tiene dov'era), quindi qui niente altezza, che sposterebbe i vicini una seconda volta, e niente `transform`, che cancellerebbe
 * quello di Svelte: `translate` e `scale` si sommano.
 */
export const ROW_OPEN_MS = 300, ROW_CLOSE_MS = 190
const ROW_RISE = 4
const easeIn = (t: number) => t * t * t
const clamp01 = (t: number) => Math.min(1, Math.max(0, t))
type Dir = { direction?: 'in' | 'out' | 'both' }
const rise = (t: number) => `translate: 0 ${(-ROW_RISE * (1 - t)).toFixed(2)}px`

/**
 * Proposta 3, scelta da Franz il 17/12 fra la 1 e la 3 («collasso + contenuto a cascata»): la riga è piena presto e il suo
 * contenuto entra sfalsato, glifo, titolo, sottorighe e sottoagenti a 50 ms l'uno dall'altro, con la molla morbida di casa (--spring,
 * v3.css .casc-in); chiudendo il contenuto sfuma in 110 ms (.casc-out) e solo dopo la riga se ne va, in 190 ms accelerando. Niente
 * altezza: il posto lo fanno i vicini con animate:flip. I sottoagenti sono l'ultimo gradino. Col movimento ridotto niente.
 */
export const CASCADE_STEP_MS = 50, CASCADE_FADE_MS = 110
const CASCADE_TAIL_MS = 600
export const rowCascade = (node: Element) => ({ direction }: Dir = {}) => {
  if (reducedMotion()) return { duration: 0 }
  const out = direction === 'out'
  node.classList.remove('casc-in', 'casc-out')
  void (node as HTMLElement).offsetWidth // la cascata riparte anche invertita a metà
  node.classList.add(out ? 'casc-out' : 'casc-in')
  if (!out) setTimeout(() => node.classList.remove('casc-in'), CASCADE_TAIL_MS)
  return {
    delay: out ? CASCADE_FADE_MS : 0,
    duration: out ? ROW_CLOSE_MS : ROW_OPEN_MS,
    easing: out ? easeIn : bounceEase,
    css: (t: number) => `opacity: ${clamp01(t * 3).toFixed(3)}; ${rise(t)}; scale: ${(0.985 + 0.015 * t).toFixed(4)}; transform-origin: 50% 0`,
  }
}

