package it.pixelbox.cmwatch.rules

/**
 * app-campo-pillola-29-12 (Franz 29/12 13:23: «questa barra arrotondiamola in modo che abbia il bordo equidistante dal tasto di destra?»): il
 * campo dove si scrive è una pillola concentrica al suo tasto. Il raggio è quello del tasto più la distanza, cioè metà della riga sola: 28 con
 * la riga da 56, di più col testo di sistema più grande. Con più righe i tasti stanno in basso, alla stessa distanza dall'angolo.
 */
object CampoPillola {
    /** Il tasto di destra, tondo. */
    const val TASTO_DP = 40f

    /** Fra il tasto e il bordo, sopra, sotto e a destra, con la riga sola alta [riga]. */
    fun distanza(riga: Float): Float = ((riga - TASTO_DP) / 2).coerceAtLeast(6f)

    fun raggio(riga: Float): Float = TASTO_DP / 2 + distanza(riga)

    /**
     * Di quanto scendono i tasti, che Material mette al centro del campo: [misurato] è l'altezza del campo, [visto] quella che si vede (cresce
     * con una molla e sotto è tagliato; quando cala è già più alta del bordo, che conta), [riga] la riga sola. Tutti nella stessa unità.
     */
    fun inBasso(visto: Float, misurato: Float, riga: Float): Float = minOf(visto, misurato) - riga / 2 - misurato / 2
}
