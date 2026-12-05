// app-feedback-scelte-05-12 (Franz 05/12 22:08, «i tasti di scelta dentro le schede funzionano, ma alla pressione non si ha alcun
// feedback, la scheda scompare all'istante»): la risposta a una scheda di «Avvisi e suggerimenti», nell'ordine di leave.ts. Al tocco il
// tasto cede (`.ck:active`) e il comando parte subito; il tasto scelto diventa la conferma, verde con la spunta disegnata, e gli altri si
// spengono, per CONFIRM_MS, il tempo della spunta (CHECK_MS); poi la scheda esce in EXIT_MS, sfuma e si stringe un poco, e la successiva
// sale con le sue molle. Scarta non ha conferma sul tasto (c'è «Annulla» in basso): esce subito, con la stessa uscita. Col movimento
// ridotto niente attesa né uscita, come confirmMs di leave.ts. Lo stesso in rules/RispostaScheda.kt.
import { CHECK_MS } from './leave'

export const CONFIRM_MS = CHECK_MS
/** L'uscita è più rapida dell'entrata: 200 ms, ease-out cubica. */
export const EXIT_MS = 200
export const EXIT_SCALE = 0.96
/** Gli altri tasti mentre lo scelto conferma: come `.fade` delle carte di Decidi. */
export const DIM = 0.35

/** Quanto resta la conferma: niente per Scarta («never» sul web, «discard» sul telefono) e col movimento ridotto. */
export const confirmMs = (off: boolean, action: string): number => (off || action === 'never' || action === 'discard' ? 0 : CONFIRM_MS)
export const exitMs = (off: boolean): number => (off ? 0 : EXIT_MS)

export type Look = { alpha: number; scale: number; confirming: boolean }

/** La scheda `ms` dopo il tocco di `action`; null quando è uscita e si toglie. */
export function at(ms: number, action: string, off: boolean): Look | null {
  const c = confirmMs(off, action), e = exitMs(off)
  if (ms >= c + e) return null
  if (ms < c) return { alpha: 1, scale: 1, confirming: true }
  const k = 1 - (1 - (ms - c) / e) ** 3
  return { alpha: 1 - k, scale: 1 - (1 - EXIT_SCALE) * k, confirming: false }
}
