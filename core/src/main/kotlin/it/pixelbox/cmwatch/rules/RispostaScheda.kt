package it.pixelbox.cmwatch.rules

/**
 * app-feedback-scelte-05-12 (Franz 05/12 22:08, «i tasti di scelta dentro le schede funzionano, ma alla pressione non si ha alcun
 * feedback, la scheda scompare all'istante»): la risposta a una scheda di «Avvisi e suggerimenti», nell'ordine di [Leave]. Al tocco il
 * tasto cede (pressScale, `.ck:active`) e il comando parte subito; il tasto scelto diventa la conferma, verde con la spunta disegnata, e
 * gli altri si spengono, per [CONFIRM_MS], il tempo della spunta ([Leave.CHECK_MS]); poi la scheda esce in [EXIT_MS], sfuma e si
 * stringe un poco, e la successiva sale con le sue molle. Scarta non ha conferma sul tasto (c'è «Annulla» in basso): esce subito, con
 * la stessa uscita. Col movimento ridotto niente attesa né uscita, come [Leave.confirmMs]. Lo stesso in rispostaScheda.ts.
 */
object RispostaScheda {
    const val CONFIRM_MS = Leave.CHECK_MS
    /** L'uscita è più rapida dell'entrata: 200 ms, ease-out cubica. */
    const val EXIT_MS = 200L
    const val EXIT_SCALE = 0.96f
    /** Gli altri tasti mentre lo scelto conferma: come `.fade` delle carte di Decidi. */
    const val DIM = 0.35f

    /** Quanto resta la conferma: niente per Scarta («discard» sul telefono, «never» sul web) e col movimento ridotto. */
    fun confirmMs(off: Boolean, action: String): Long = if (off || action == "discard" || action == "never") 0 else CONFIRM_MS

    fun exitMs(off: Boolean): Long = if (off) 0 else EXIT_MS

    /** Come si vede la scheda: [confirming] mentre il tasto scelto conferma, poi trasparenza e scala dell'uscita. */
    data class Look(val alpha: Float, val scale: Float, val confirming: Boolean)

    /** La scheda [ms] dopo il tocco di [action]; null quando è uscita e si toglie. */
    fun at(ms: Long, action: String, off: Boolean): Look? {
        val c = confirmMs(off, action)
        val e = exitMs(off)
        if (ms >= c + e) return null
        if (ms < c) return Look(1f, 1f, true)
        val p = (ms - c).toFloat() / e
        val k = 1f - (1f - p) * (1f - p) * (1f - p)
        return Look(1f - k, 1f - (1f - EXIT_SCALE) * k, false)
    }
}
