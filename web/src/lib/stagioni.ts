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

const sale = (a: number, b: number, x: number) => { x = Math.min(1, Math.max(0, (x - a) / (b - a))); return x * x * (3 - 2 * x) }
/**
 * Quanto si vede da vicino, da 0 a 1, in tre grandezze (app-stagioni-bozza-31-12): a 1,5 volte la grana (cristalli, impronte, rugiada, sabbia), a 3 di che cosa sono fatte
 * le cose, a 4 i segni minuscoli. Animali e oggetti ci sono sempre (app-stagioni-particolari-31-12): la grana no, a grandezza normale sono puntini che sembrano sporco.
 * `rami` va da 0 a 2: i rami secondari dei cristalli da 2 volte, quelli minuti da 3.
 */
export type Gradi = { grana: number; materia: number; segni: number; rami: number }
export const gradi = (zoom: number): Gradi => ({ grana: sale(1.15, 1.5, zoom), materia: sale(2, 3, zoom), segni: sale(3, 4, zoom), rami: sale(1.5, 2, zoom) + sale(2.4, 3, zoom) })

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

/** La stagione scelta col tasto nel campo, in questo browser o in questo pannello; senza, la dice la data (app-stagioni-bozza-31-12). */
export const SCELTA_KEY = 'cm.stagione'
export function leggiScelta(): Stagione | null { try { const s = localStorage.getItem(SCELTA_KEY) as Stagione; return STAGIONI.includes(s) ? s : null } catch { return null } }
export function salvaScelta(s: Stagione | null): void { try { if (s) localStorage.setItem(SCELTA_KEY, s); else localStorage.removeItem(SCELTA_KEY) } catch { /* vale per questa visita */ } }
export const prossima = (s: Stagione): Stagione => STAGIONI[(STAGIONI.indexOf(s) + 1) % STAGIONI.length]

/**
 * L'altezza sopra il campo. La scena intera (app-stagioni-bozza-31-12, anche in chat avviata) ha alberi, casa e fiori nei primi `SUOLO` px, che sono solo suoi:
 * messaggi e pillole stanno sopra. Neve, foglie e insetti salgono fino ad `ALTO`, dietro ai messaggi. Dove la conversazione è bassa resta il bordo.
 */
export const SUOLO = 70, ALTO = 190, BORDO = 24
/** Sotto queste altezze della conversazione la scena non è intera: in chat avviata, e a chat vuota. */
const MINIMA = 360, MINIMA_VUOTA = ALTO + 40
export type Posto = { intera: boolean; basso: boolean; alto: number }
/** `attaccati`: allegati e citazioni fanno parte del messaggio e restano addosso al campo; i Prossimi e le altre pillole salgono sopra gli alberi. */
export function posto(o: { vuota: boolean; libero: number; foglio: boolean; attaccati?: boolean }): Posto {
  const intera = !o.foglio && !o.attaccati && o.libero >= (o.vuota ? MINIMA_VUOTA : MINIMA)
  return { intera, basso: !o.vuota, alto: intera ? ALTO : BORDO }
}
