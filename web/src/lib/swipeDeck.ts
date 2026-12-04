// Il mazzo di «Avvisi e suggerimenti» (app-suggerimenti-mazzo-03-12, Franz 03/12 14:34, «Posso applicare questo effetto allo scorrimento dei
// suggerimenti?»): lo Swipe deck di designbookmark (docs/proposte/2026-11-26-animazioni-fedeli/originale/swipe-deck/deck.js con le molle di
// shared/motion.js), fedele. La scheda in cima segue il puntatore e si inclina attorno al punto preso; quelle sotto salgono mentre la si
// trascina; lanciata oltre THRESHOLD o abbastanza veloce vola via e torna in fondo al mazzo, e la successiva diventa la prima. Scelte della
// master: il gesto passa solo da una scheda all'altra, non decide niente (niente timbri «Save» e «Skip»); le frecce e i tasti freccia
// lanciano la scheda; con `reduced` il passaggio è immediato. Misure in px CSS come l'originale; molle «rigidità smorzamento» con massa 1,
// 4 sottopassi a fotogramma, fotogramma al massimo di 1/30 s. Lo stesso in rules/SwipeDeck.kt.

export const DRAG: [number, number] = [900, 50] // --deck-drag
export const RETURN: [number, number] = [280, 16] // --deck-return
export const DEPTH: [number, number] = [260, 22] // S(i, 260, 22) di deck.js
export const THRESHOLD = 110 // --deck-threshold
export const FLING_V = 700
export const LAND_S = 0.42
export const SOFT: [number, number] = [260, 24] // --spring-soft: il lancio delle frecce e dei tasti, che parte da fermo
export const SOFT_TILT = 0.02 // la sua inclinazione, un terzo di quella del dito
// Franz 04/12 12:46 (prova 1542): la corsa delle frecce dura SOFT_S, va di SOFT_RUN della larghezza e rimpicciolisce di SOFT_SHRINK; le
// schede sotto salgono con la molla morbida SOFT_DEPTH, smorzata al critico.
export const SOFT_S = 0.8
export const SOFT_RUN = 0.5
export const SOFT_SHRINK = 0.06
export const SOFT_DEPTH: [number, number] = [40, 12.65]

export type Spring = { x: number; v: number; t: number; k: number; c: number }
const S = (x: number, [k, c]: [number, number]): Spring => ({ x, v: 0, t: x, k, c })
const step = (s: Spring, dt: number) => { const a = -s.k * (s.x - s.t) - s.c * s.v; s.v += a * dt; s.x += s.v * dt }
const rest = (s: Spring) => Math.abs(s.x - s.t) < 0.01 && Math.abs(s.v) < 0.01
const reset = (s: Spring, to: number) => { s.x = to; s.t = to; s.v = 0 }
const tune = (s: Spring, [k, c]: [number, number]) => { s.k = k; s.c = c }
const clamp = (v: number, a: number, b: number) => Math.max(a, Math.min(b, v))

export type Card = { id: string; x: Spring; y: Spring; d: Spring; grabSign: number; flying: boolean; soft: boolean; softT: number; softDir: number; softW: number }
export type Look = { x: number; y: number; rotation: number; scale: number; alpha: number; dim: number; z: number; top: boolean; text: number }

export class SwipeDeck {
  order: Card[]
  reduced: boolean
  private ids: string[]
  private drag: { card: Card; x0: number; y0: number; lx: number; ly: number; lt: number; vx: number; vy: number } | null = null
  private timers: { left: number; card: Card }[] = []

  constructor(ids: string[], reduced = false) {
    this.ids = [...ids]
    this.reduced = reduced
    this.order = ids.map((id, i) => SwipeDeck.card(id, i))
  }
  private static card(id: string, depth: number): Card { return { id, x: S(0, DRAG), y: S(0, DRAG), d: S(depth, DEPTH), grabSign: 1, flying: false, soft: false, softT: 0, softDir: 1, softW: 0 } }

  get top(): Card | undefined { return this.order[0] }
  get dragging(): boolean { return this.drag != null }
  /** Un puntatore sulla scheda o una scheda in volo: i tasti fissi sotto il mazzo ignorano il tocco (Franz 03/12 20:11). */
  get moving(): boolean { return this.drag != null || this.order.some(c => c.flying) }

  /** La coda cambia (una scheda risposta esce, una nuova arriva): chi resta tiene le sue molle, le nuove entrano in fondo. */
  sync(next: string[]) {
    if (next.length === this.ids.length && next.every((id, i) => id === this.ids[i])) return
    const keep = this.order.filter(c => next.includes(c.id))
    const have = new Set(keep.map(c => c.id))
    const fresh = next.filter(id => !have.has(id)).map((id, i) => SwipeDeck.card(id, keep.length + i + 0.5))
    this.order = [...keep, ...fresh]
    this.ids = [...next]
    this.timers = this.timers.filter(t => next.includes(t.card.id))
    if (this.drag && !next.includes(this.drag.card.id)) this.drag = null
  }

  /** Il contatore accanto al titolo: la scheda in cima nella coda, «2/5». */
  counter(): [number, number] { return [Math.max(0, this.ids.indexOf(this.top?.id ?? '')) + 1, this.ids.length] }

  down(px: number, py: number, upperHalf: boolean, now: number): boolean {
    const c = this.top
    if (!c || c.flying) return false
    this.drag = { card: c, x0: px - c.x.x, y0: py - c.y.x, lx: px, ly: py, lt: now, vx: 0, vy: 0 }
    c.grabSign = upperHalf ? 1 : -1
    tune(c.x, DRAG); tune(c.y, DRAG)
    return true
  }

  move(px: number, py: number, now: number) {
    const g = this.drag
    if (!g) return
    const dt = Math.max(1, now - g.lt) / 1000
    g.vx = g.vx * 0.5 + ((px - g.lx) / dt) * 0.5
    g.vy = g.vy * 0.5 + ((py - g.ly) / dt) * 0.5
    g.lx = px; g.ly = py; g.lt = now
    g.card.x.t = px - g.x0
    g.card.y.t = (py - g.y0) * 0.6
    if (this.reduced) { reset(g.card.x, g.card.x.t); reset(g.card.y, g.card.y.t) }
  }

  /** Il puntatore lascia: oltre la soglia o lanciata veloce vola via, altrimenti torna al suo posto. `width`: quanto è largo lo spazio. */
  up(width: number) {
    const g = this.drag
    if (!g) return
    this.drag = null
    const c = g.card
    const x = c.x.t
    const dir = Math.abs(x) > THRESHOLD ? Math.sign(x) : Math.abs(g.vx) > FLING_V && Math.sign(g.vx) === Math.sign(x || g.vx) ? Math.sign(g.vx) : 0
    if (dir) { this.fling(dir, width, g.vx, g.vy); return }
    if (this.reduced) { reset(c.x, 0); reset(c.y, 0); return }
    tune(c.x, RETURN); tune(c.y, RETURN)
    c.x.t = 0; c.y.t = 0
  }

  /** Il gesto interrotto (pointercancel): la scheda non vola mai, torna al suo posto (Franz 03/12 21:09). Come SwipeDeck.cancel. */
  cancel() {
    const g = this.drag
    if (!g) return
    this.drag = null
    const c = g.card
    if (this.reduced) { reset(c.x, 0); reset(c.y, 0); return }
    tune(c.x, RETURN); tune(c.y, RETURN)
    c.x.t = 0; c.y.t = 0
  }

  /** Lancia la scheda in cima (`dir` -1 a sinistra, 1 a destra): va in fondo al mazzo e la successiva diventa la prima. */
  fling(dir: number, width: number, vx = 0, vy = 0, soft = false) {
    const c = this.top
    if (!c || c.flying) return
    // Le schede sotto erano salite col trascinamento: la salita resta nelle loro molle, così non ricadono di un livello per risalire.
    const p = clamp(Math.abs(c.x.x) / (THRESHOLD * 1.6), 0, 1)
    this.order.forEach(o => { if (o !== c) o.d.x = Math.max(0, o.d.x - p) })
    this.order = [...this.order.slice(1), c]
    if (this.reduced) {
      reset(c.x, 0); reset(c.y, 0)
      this.order.forEach((o, i) => reset(o.d, i))
      return
    }
    c.flying = true
    if (soft) {
      // Franz 04/12 12:46 (prova 1542): con le frecce «la scheda dovrebbe scomparire prima e il movimento dovrebbe essere molto più lento».
      // Una corsa a tempo di SOFT_S su una curva in uscita lenta: la scheda va di metà larghezza, rimpicciolisce appena ed è trasparente a
      // un terzo del percorso; le schede sotto salgono con una molla morbida e la successiva si schiarisce e mostra il testo da un terzo
      // alla fine (look). Il trascinamento resta com'è. Come SwipeDeck.fling(soft) in rules/SwipeDeck.kt.
      c.soft = true
      c.grabSign = 1
      c.softT = 0; c.softDir = dir; c.softW = width
      reset(c.x, 0); reset(c.y, 0)
      this.order.forEach(o => tune(o.d, SOFT_DEPTH))
      this.timers.push({ left: SOFT_S, card: c })
      return
    }
    // Smorzata abbastanza da continuare la corsa invece di tornare indietro.
    tune(c.x, [70, 17]); tune(c.y, [70, 17])
    c.x.v = dir * Math.max(Math.abs(vx), 1500)
    c.x.t = dir * Math.max(width / 2 + 360, Math.abs(c.x.x) + 420)
    c.y.t = c.y.x + clamp(vy * 0.2, -120, 120)
    this.timers.push({ left: LAND_S, card: c })
  }

  /** Un fotogramma di `elapsed` secondi: i tempi, poi 4 sottopassi delle molle. */
  frame(elapsed: number) {
    const dt = Math.min(elapsed, 1 / 30)
    for (const t of [...this.timers]) {
      t.left -= dt
      if (t.left <= 0) { this.timers = this.timers.filter(x => x !== t); this.land(t.card) }
    }
    this.order.forEach(c => { if (c.flying && c.soft) { c.softT += dt; reset(c.x, c.softDir * c.softW * SOFT_RUN * softEase(c)) } })
    const sub = dt / 4
    for (let k = 0; k < 4; k++) {
      this.order.forEach((c, i) => { c.d.t = i })
      this.order.forEach(c => { step(c.x, sub); step(c.y, sub); step(c.d, sub) })
    }
  }

  /** Fermo: nessun puntatore, nessuna scheda in volo, tutte le molle a riposo. Allora i fotogrammi si possono fermare. */
  settled(): boolean {
    return !this.drag && !this.timers.length && this.order.every((c, i) => rest(c.x) && rest(c.y) && rest(c.d) && Math.abs(c.d.t - i) < 0.01)
  }

  look(c: Card): Look {
    const t = this.top
    const p = t && !t.flying ? clamp(Math.abs(t.x.x) / (THRESHOLD * 1.6), 0, 1) : 0
    const isTop = c === t
    const depth = Math.max(0, c.d.x - (isTop || c.flying ? 0 : p))
    const dd = Math.min(depth, 3)
    // La successiva mentre si trascina la prima (Franz 03/12 21:49): si schiarisce e mostra il testo in proporzione, piena alla soglia;
    // se il puntatore torna indietro torna scura.
    const q = this.order[1] === c && this.drag && t ? clamp(Math.abs(t.x.x) / THRESHOLD, 0, 1) : 0
    // La corsa delle frecce: la scheda che parte sparisce a un terzo del percorso e rimpicciolisce appena; la nuova prima si schiarisce e
    // mostra il testo da un terzo alla fine del tempo.
    if (c.flying && c.soft) {
      const e = softEase(c)
      return { x: c.x.x, y: c.y.x, rotation: c.x.x * SOFT_TILT * c.grabSign, scale: 1 - SOFT_SHRINK * e, alpha: clamp(1 - 3 * e, 0, 1), dim: 0, z: 50, top: false, text: 1 }
    }
    const f = isTop ? this.order.find(o => o.flying && o.soft) : undefined
    if (f) {
      const reveal = clamp((f.softT / SOFT_S - 1 / 3) * 1.5, 0, 1)
      return { x: c.x.x, y: c.y.x + dd * 16, rotation: 0, scale: 1 - dd * 0.055, alpha: clamp(3.6 - depth, 0, 1), dim: 0.22 * (1 - reveal), z: 40 - Math.round(c.d.t), top: true, text: reveal }
    }
    return {
      x: c.x.x, y: c.y.x + dd * 16, rotation: c.x.x * (c.soft ? SOFT_TILT : 0.065) * c.grabSign, scale: 1 - dd * 0.055,
      alpha: clamp(3.6 - depth, 0, 1), dim: depth > 0.01 ? dd * 0.22 * (1 - q) : 0, z: c.flying ? 50 : 40 - Math.round(c.d.t), top: isTop,
      // Il testo (Franz 03/12 21:03 e 21:49): pieno sulla scheda in cima e su quella in volo; su quella subito sotto compare mentre la prima
      // si trascina, col passo della sua salita; sulle altre niente.
      text: isTop || c.flying ? 1 : q,
    }
  }

  private land(c: Card) {
    c.flying = false
    if (c.soft && !this.order.some(o => o !== c && o.flying && o.soft)) this.order.forEach(o => tune(o.d, DEPTH))
    c.soft = false
    tune(c.x, DRAG); tune(c.y, DRAG)
    reset(c.x, 0); reset(c.y, 0)
    // Ricompare da più in fondo dell'ultima.
    c.d.x = this.order.length + 0.5
  }
}

/** Quanto della corsa delle frecce è fatto: la curva in uscita lenta 1 - (1 - t)², che arriva a un terzo del percorso in circa 150 ms. */
function softEase(c: Card): number { const r = 1 - clamp(c.softT / SOFT_S, 0, 1); return 1 - r * r }
