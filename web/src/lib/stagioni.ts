// app-campo-stagioni-30-12 (Franz 30/12 12:47-13:03): il campo di scrittura ha la scena della stagione. Qui le regole, piccole e senza disegno: stanno nel codice
// della pagina. Le scene (stagioniScene.ts) e chi le muove (stagioniMotore.ts) arrivano dopo, da stagioneCampo.ts.

export type Stagione = 'inverno' | 'primavera' | 'estate' | 'autunno'
export const STAGIONI: Stagione[] = ['inverno', 'primavera', 'estate', 'autunno']

/** Da dicembre a febbraio inverno, e poi tre mesi per una. */
export const stagioneDi = (d: Date): Stagione => STAGIONI[Math.floor(((d.getMonth() + 1) % 12) / 3)]

/** L'interruttore delle impostazioni, acceso se nessuno l'ha toccato. */
export const STAGIONI_KEY = 'cm.stagioni'
export const leggiAccese = (): boolean => { try { return localStorage.getItem(STAGIONI_KEY) !== 'no' } catch { return true } }
export function salvaAccese(v: boolean): void { try { if (v) localStorage.removeItem(STAGIONI_KEY); else localStorage.setItem(STAGIONI_KEY, 'no') } catch { /* vale per questa visita */ } }

/** Quanto si vedono i dettagli piccoli: niente fino a 1,5 volte, tutti da 3 (Franz 30/12 20:40). */
export function dettaglio(zoom: number): number { const x = Math.min(1, Math.max(0, (zoom - 1.5) / 1.5)); return x * x * (3 - 2 * x) }

/**
 * Quante volte è ingrandita la pagina rispetto a quando si è aperta: due dita (`visualViewport.scale`) per lo zoom del browser. `devicePixelRatio` da solo non basta,
 * cambia anche passando su uno schermo più fitto: lì la finestra resta larga uguale, con Ctrl + invece si stringe di altrettanto.
 */
export class Ingrandimento {
  private pagina = 1
  constructor(private dpr: number, private largo: number) {}
  di(dpr: number, largo: number, dita: number): number {
    if (dpr !== this.dpr) {
      const r = dpr / this.dpr
      if (Math.abs((largo * r) / this.largo - 1) < 0.05) this.pagina *= r
      this.dpr = dpr
    }
    this.largo = largo
    return this.pagina * dita
  }
}

export type Riquadro = { x: number; y: number; w: number; h: number }
export type Vista = Riquadro & { k: number }

/**
 * La parte della scena da disegnare, nelle sue coordinate, e i punti per pixel. A pagina intera è tutta; ingrandita è quella che si vede, con un margine per quando ci
 * si sposta: così la risoluzione segue lo zoom e la memoria no.
 */
export function vista(scena: Riquadro, finestra: Riquadro & { scala: number }, dpr: number): Vista {
  const k = dpr * finestra.scala
  if (finestra.scala < 1.02) return { x: 0, y: 0, w: scena.w, h: scena.h, k }
  const mx = finestra.w * 0.08, my = finestra.h * 0.08
  const x = Math.max(0, finestra.x - scena.x - mx), y = Math.max(0, finestra.y - scena.y - my)
  const x1 = Math.min(scena.w, finestra.x + finestra.w - scena.x + mx), y1 = Math.min(scena.h, finestra.y + finestra.h - scena.y + my)
  return x1 <= x || y1 <= y ? { x: 0, y: 0, w: 0, h: 0, k } : { x, y, w: x1 - x, h: y1 - y, k }
}

/** L'altezza sopra il campo: la scena intera, il bordo, e il bordo basso quando sopra il campo ci sono pillole o allegati. */
export const ALTO = 190, BORDO = 24, BASSO = 9
export function posto(o: { vuota: boolean; sopra: number; libero: number; vicino: boolean }): { intera: boolean; alto: number } {
  const accanto = !o.vicino && o.sopra <= 14
  if (o.vuota && accanto && o.libero >= ALTO + 40) return { intera: true, alto: ALTO }
  return { intera: false, alto: accanto ? BORDO : BASSO }
}
