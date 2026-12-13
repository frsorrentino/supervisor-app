// app-tabellone-aggancio-13-12 (Franz 13/12 09:17, «suggerimenti e sessioni dovrebbero avere un aspetto agganciato al tabellone, come se
// la voce venisse trascinata sul tabellone»; variante A «Lastra», docs/mockup/2026-12-13-aggancio-tabellone/): la fascia «Avvisi e
// suggerimenti» e la riga Sessioni sono voci del tabellone, attaccate ai tre numeri e fra loro col filo di 1 px, come le voci che Franz ci
// porta. Al primo disegno della home e quando una delle due arriva, la voce parte 28 px sotto il suo posto, al 97% e sollevata, e la molla
// di --spring-bounce la porta su; all'85% della strada tocca: gli angoli che si toccano si chiudono in 140 ms, l'ombra si spegne in 200 ms
// e il filo sopra si accende d'ambra e torna grigio in 320 ms. Sessioni parte 90 ms dopo la fascia. Con «riduci movimento» niente salita:
// il filo che si spegne e il contenuto che compare in 150 ms. Gemello di Aggancio.kt.

export const RISE_PX = 28
export const SCALE_FROM = 0.97
/** Il contatto: quando la molla ha fatto l'85% della strada. */
export const CONTACT_AT = 0.85
export const CORNER_MS = 140
export const SHADOW_MS = 200
export const LIT_MS = 320
/** Il filo al contatto: ambra al 70% sul grigio del bordo. */
export const LIT_PCT = 70
/** Sessioni parte dopo la fascia. */
export const AFTER_MS = 90
/** Con «riduci movimento» il contenuto della voce compare in 150 ms. */
export const FADE_MS = 150

export type Key = 'kpi' | 'band' | 'sessions'
export type Piece = { key: Key; above: boolean; below: boolean }
export type Mode = 'full' | 'reduced' | 'none'
export type Frame = { y: number; scale: number; contact: number; shadow: number; lit: number; fade: number }

/** I pezzi del tabellone dall'alto: ognuno attaccato a quello sopra e a quello sotto, se c'è. */
export function pieces(kpi: boolean, band: boolean, sessions: boolean): Piece[] {
  const keys = ([kpi && 'kpi', band && 'band', sessions && 'sessions'].filter(Boolean)) as Key[]
  return keys.map((key, i) => ({ key, above: i > 0, below: i < keys.length - 1 }))
}

/** Parte al primo disegno della home o all'arrivo della voce; con «riduci movimento» nella forma ridotta. */
export const mode = (first: boolean, arrived: boolean, reduced: boolean): Mode => (!first && !arrived ? 'none' : reduced ? 'reduced' : 'full')

/** Le voci presenti all'ultimo disegno: una voce arriva quando c'è e prima non c'era, mai al primo disegno (lì è l'entrata). */
export class Seen {
  private on = new Set<string>()
  arrived(key: string, present: boolean, first: boolean): boolean {
    const was = this.on.has(key)
    if (present) this.on.add(key)
    else this.on.delete(key)
    return present && !was && !first
  }
}

// La molla di motion.ts (bounceEase, CmMotion.bounce): z = 0,7, ω = 20, ferma in 620 ms con circa il 5% di sforamento.
const Z = 0.7, W = 20, T = 0.62, WD = W * Math.sqrt(1 - Z * Z)
const spring = (s: number): number => (s <= 0 ? 0 : s >= T ? 1 : 1 - Math.exp(-Z * W * s) * (Math.cos(WD * s) + ((Z * W) / WD) * Math.sin(WD * s)))
const clamp = (x: number): number => Math.min(1, Math.max(0, x))
const out = (t: number): number => 1 - (1 - clamp(t)) ** 4

/** Quando avviene il contatto, in ms dalla partenza della voce. */
export function contactMs(): number {
  for (let ms = 0; ms <= T * 1000; ms++) if (spring(ms / 1000) >= CONTACT_AT) return ms
  return T * 1000
}

const REST: Frame = { y: 0, scale: 1, contact: 1, shadow: 0, lit: 0, fade: 1 }

/** La voce `ms` dopo la sua partenza: scostamento in px, scala, contatto (angoli chiusi), ombra, filo acceso, contenuto visibile. */
export function frame(ms: number, m: Mode): Frame {
  if (m === 'none') return { ...REST }
  if (m === 'reduced') return { ...REST, lit: 1 - clamp(ms / LIT_MS), fade: clamp(ms / FADE_MS) }
  const s = spring(ms / 1000)
  if (s === 1 && ms >= T * 1000 && ms - contactMs() >= LIT_MS) return { ...REST }
  const c = ms - contactMs()
  return {
    y: RISE_PX * (1 - s),
    scale: SCALE_FROM + (1 - SCALE_FROM) * s,
    contact: c <= 0 ? 0 : out(c / CORNER_MS),
    shadow: c <= 0 ? 1 : 1 - clamp(c / SHADOW_MS),
    lit: c <= 0 ? 0 : 1 - clamp(c / LIT_MS),
    fade: 1,
  }
}

/** I colori della corsa, già risolti dal tema: l'ambra del filo e l'ombra della voce sollevata. */
export type Colors = { wait: string; lift: string }

/** La durata della corsa: la molla ferma in 620 ms; con «riduci movimento» il filo che si spegne. */
export const durationMs = (m: Mode): number => (m === 'full' ? Math.max(T * 1000, contactMs() + LIT_MS) : m === 'reduced' ? Math.max(LIT_MS, FADE_MS) : 0)

/** I fotogrammi chiave per WAAPI, uno ogni 1/60 s: posizione e scala, angoli, ombra con il filo acceso in cima, opacità. */
export function keyframes(m: Mode, c: Colors, radius = 14): Keyframe[] {
  const ms = durationMs(m)
  const n = Math.max(1, Math.round((ms / 1000) * 60))
  return Array.from({ length: n + 1 }, (_, j) => {
    const f = frame((ms * j) / n, m)
    const sh = f.shadow
    return {
      offset: j / n,
      // Le proprietà singole translate e scale (modern-web-guidance «motion»): restano sul compositore.
      translate: `0 ${f.y.toFixed(2)}px`,
      scale: f.scale.toFixed(4),
      borderRadius: `${(radius * (1 - f.contact)).toFixed(2)}px`,
      boxShadow: `0 ${(12 * sh).toFixed(2)}px ${(28 * sh).toFixed(2)}px ${sh > 0 ? c.lift : 'transparent'}, inset 0 1px 0 color-mix(in srgb, ${c.wait} ${Math.round(LIT_PCT * f.lit)}%, transparent)`,
      opacity: f.fade.toFixed(3),
    }
  })
}

/** L'ombra della voce sollevata: più scura di notte, dove il fondo è quasi nero. */
function colorsOf(el: HTMLElement): Colors {
  const cs = getComputedStyle(el)
  const wait = cs.getPropertyValue('--wait').trim() || '#FFB23F'
  const day = document.documentElement.classList.contains('theme-day')
  return { wait, lift: day ? 'rgba(20, 20, 20, 0.16)' : 'rgba(0, 0, 0, 0.55)' }
}

export const ID = 'aggancio'

/** Fa agganciare la voce `el` dopo `delay` ms; durante la corsa ha il fondo del tabellone e sta sopra le righe vicine. */
export function play(el: HTMLElement, m: Mode, delay = 0): Animation | null {
  if (m === 'none' || typeof el.animate !== 'function') return null
  el.classList.add('agganciando')
  const a = el.animate(keyframes(m, colorsOf(el)), { id: ID, delay, duration: durationMs(m), easing: 'linear', fill: 'backwards' })
  void a.finished.catch(() => undefined).finally(() => el.classList.remove('agganciando'))
  return a
}

/** Nel blocco di Sessioni del tabellone (`data-aggancio-host`): la fascia e la riga di Sessioni, se ci sono. */
export function hostPieces(host: HTMLElement): { band: HTMLElement | null; sessions: HTMLElement | null } {
  return {
    band: host.querySelector<HTMLElement>(':scope > .hband'),
    sessions: host.querySelector<HTMLElement>(':scope > .starwrap, :scope > button[data-sec-head="sessions"]'),
  }
}

/** Le due voci nell'ordine, coi loro ritardi: la fascia per prima, Sessioni 90 ms dopo (o subito, senza la fascia). */
export function playHost(host: HTMLElement, m: Mode, delay = 0, only?: { band: boolean; sessions: boolean }): Animation[] {
  const p = hostPieces(host)
  const out: Animation[] = []
  const band = p.band && (only?.band ?? true) ? p.band : null
  const sess = p.sessions && (only?.sessions ?? true) ? p.sessions : null
  if (band) { const a = play(band, m, delay); if (a) out.push(a) }
  if (sess) { const a = play(sess, m, delay + (band ? AFTER_MS : 0)); if (a) out.push(a) }
  return out
}

const seen = new Seen()

/**
 * L'arrivo, sul blocco di Sessioni del tabellone: al primo disegno le voci ci sono già e le aggancia l'entrata della home (o niente,
 * tornando alla home); dopo, una voce che compare si aggancia da sola. Mai allo scorrimento: conta solo la presenza della voce.
 */
export function agganciaHost(host: HTMLElement, v: { band: boolean; sessions: boolean }) {
  seen.arrived('band', v.band, true)
  seen.arrived('sessions', v.sessions, true)
  const reduced = () => typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches
  return {
    update(n: { band: boolean; sessions: boolean }) {
      const band = seen.arrived('band', n.band, false)
      const sessions = seen.arrived('sessions', n.sessions, false)
      if (!band && !sessions) return
      // Al fotogramma dopo, con la voce nuova già nel documento.
      requestAnimationFrame(() => playHost(host, mode(false, true, reduced()), 0, { band, sessions }))
    },
    destroy() { seen.arrived('band', false, false); seen.arrived('sessions', false, false) },
  }
}
