import { ANGOLO_CAMPO } from './angoli'
// Il bordo della master (app-bordo-master-27-11; Franz 27/11 22:21: un Border Beam come quello di Magic UI, «Reverse», che distingua la
// master dalle sessioni; dei tre posti proposti la master ha consigliato A, il campo di testo: dalla-master/bordo-master-2026-11-27/
// bordo-master.html, con tutti i valori nella nota). Sul campo della master un anello fermo di 1,5 px di #93A696, al 12 % sempre (dal 28/11 il 30 %, app-anello-visibile-28-11); mentre
// la master lavora (lo stesso «al lavoro» del suo glifo, rail.glyphOf) un raggio di 220 px corre lungo il bordo, un giro ogni 15 s, lineare,
// verso antiorario, e si accende e si spegne in 240 ms. Con «riduci movimento» niente giro: mentre lavora l'anello sale al 35 % (dal 28/11 il 50 %). Le stesse
// regole in Kotlin (rules/BordoMaster.kt).
// app-bordo-foglio-28-11 (Franz 28/11, variante B di dalla-master/bordo-foglio-28-11.html): anello e raggio corrono attorno a tutto il foglio
// della master, alla riga, a metà e intero, invece che sul campo, che torna una pillola semplice come quello delle sessioni. Il bordo è più
// lungo: il raggio da 320 px. Il disegno sta in MasterSheet.svelte, solo CSS.

/** Il colore del bordo: 20 % del verde dell'app (#71D083) e 80 % del grigio dei testi (#9B9B9B). */
export const COLORE = '#93A696'
/** L'anello: 1,5 px, sempre acceso e fermo. */
export const SPESSORE_PX = 1.5
/** Il raggio degli angoli del campo, per la master e per le sessioni: era 24, una pillola; dal 03/12 il raggio unico, 14; dal 29/12 di nuovo una pillola,
 * concentrica al tasto di destra (app-campo-pillola-29-12, angoli.ts). */
export const ANGOLO_PX = ANGOLO_CAMPO
/**
 * L'anello da fermo, e mentre lavora con «riduci movimento». app-anello-visibile-28-11 (Franz 28/11 22:22, «anello più visibile da
 * ferma»): al 12 % aveva contrasto 1,19 sul fondo del foglio, meno del bordo grigio delle sessioni (1,32), e sembrava sparito. Al 30 %
 * è 1,72, verde e distinto dal bordo; al lavoro con «riduci movimento» 50 % (2,71), pari al punto più acceso del raggio. Il raggio non cambia.
 */
export const ANELLO_FERMO = 0.3
export const ANELLO_RIDOTTO = 0.5
/** Il raggio: 320 px attorno al foglio (era 220 sul campo, più corto), il punto più acceso a un terzo da davanti. */
export const RAGGIO_PX = 320
/** Un giro ogni 15 s, lineare. */
export const GIRO_MS = 15_000
/** Il raggio si accende e si spegne in 240 ms con la curva cubic-bezier(.23, 1, .32, 1). */
export const SFUMA_MS = 240

/** L'opacità dell'anello: 30 % sempre; mentre la master lavora con «riduci movimento», al posto del giro, il 50 %. */
export const anello = (lavora: boolean, ridotto: boolean): number => (lavora && ridotto ? ANELLO_RIDOTTO : ANELLO_FERMO)

/** Il raggio gira solo mentre la master lavora, e mai con «riduci movimento». */
export const gira = (lavora: boolean, ridotto: boolean): boolean => lavora && !ridotto

/**
 * Dove sta il raggio al tempo `ms` (l'orologio, così web e telefono lo mostrano nello stesso punto del bordo): la frazione del bordo da 0
 * a 1, misurata in senso orario dall'estremo sinistro del lato di sopra, dove comincia `rect()` in CSS. Col tempo cala: il raggio gira
 * verso antiorario, un giro ogni GIRO_MS, lineare.
 */
export function posizione(ms: number): number {
  const f = (((ms % GIRO_MS) + GIRO_MS) % GIRO_MS) / GIRO_MS
  return f === 0 ? 0 : 1 - f
}

/**
 * app-home-affectui-15-12 (decisioni del 15/12, «Bordo della master»: l'upgrade del raggio che c'è, stile tab-overload di affectUI): sul
 * web la luce che corre va rosa → bianco → ambra al posto del salvia, e mentre la master lavora il foglio ha un alone caldo fisso. L'anello
 * fermo resta salvia (COLORE), l'identità della master. Il disegno in MasterSheet.svelte; il telefono (BordoMaster.kt) non cambia.
 */
export const RAGGIO_COLORI = ['#fb7185', '#ffffff', '#FFB23F'] as const
/** L'alone: ambra, sfocato 24 px, al 35 %; si accende e si spegne in SFUMA_MS col raggio, solo quando il raggio gira. */
export const ALONE = { colore: '#FFB23F', sfocatura: 24, opacita: 0.35 }
