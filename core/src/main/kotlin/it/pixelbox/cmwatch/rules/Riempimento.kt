package it.pixelbox.cmwatch.rules

import kotlin.math.abs

/**
 * app-animazione-barre-numeri-03-12 (Franz 03/12 22:20, «un'animazione di caricamento alla visualizzazione di tutte le progress bar e anche
 * ai numeri nel tabellone»). Le barre si riempiono da 0 alla prima comparsa e dal vecchio al nuovo valore quando cambia, con la molla
 * --spring-settle 280 22 della raccolta (docs/proposte/2026-11-26-animazioni-fedeli/originale/shared/tokens.css: «landing on a value: one
 * small overshoot»), massa 1. Le percentuali del tabellone salgono con la loro barra, sulla stessa curva. I contatori del tabellone (1/6)
 * cambiano col rotolo della cifra. Il relay aggiorna di continuo: a valore uguale niente si muove. Lo stesso in riempimento.ts.
 */
object Riempimento {
    // app-barre-odometer-04-12 (Franz 04/12 12:5x, «forse sono un po' troppo rapide»): una volta e mezza più lenta della settle 280 22,
    // con lo stesso smorzamento (0,66, lo stesso piccolo rimbalzo): ferma in circa 940 ms invece di 616.
    const val K = 120f
    const val C = 14.5f

    /** Da dove parte la barra che deve mostrare [next], se prima mostrava [prev] (null alla prima comparsa); null: al posto, senza moto. */
    fun from(prev: Float?, next: Float, reduced: Boolean): Float? = when {
        reduced -> null
        prev == null -> if (next > 0f) 0f else null
        prev == next -> null
        else -> prev
    }

    /** La posizione della molla da 0 a 1, partita ferma, dopo [t] secondi (integrata a passi di 1 ms, come la curva linear() del web). */
    fun at(t: Float): Float = CURVE[(t * 1000f).toInt().coerceIn(0, CURVE.lastIndex)]

    /** Quando la molla è ferma: entro un millesimo da 1, quasi senza velocità. */
    val DURATION_MS: Int

    private val CURVE: FloatArray

    init {
        val xs = ArrayList<Float>()
        var x = 0f
        var v = 0f
        var settled = -1
        val dt = 0.001f
        for (i in 0..2000) {
            xs += x
            if (settled < 0 && abs(1f - x) < 1e-3f && abs(v) < 0.05f) settled = i
            val a = -K * (x - 1f) - C * v
            v += a * dt
            x += v * dt
        }
        DURATION_MS = settled
        CURVE = xs.toFloatArray()
    }

    /** I numeri del tabellone: la cifra rotola solo quando cambia; alla comparsa e a valore uguale no. */
    fun rolls(prev: Int?, next: Int): Boolean = prev != null && prev != next
}
