package it.pixelbox.cmwatch.rules

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * app-tabellone-aggancio-13-12 (Franz 13/12 09:17, «suggerimenti e sessioni dovrebbero avere un aspetto agganciato al tabellone, come
 * se la voce venisse trascinata sul tabellone»; variante A «Lastra», docs/mockup/2026-12-13-aggancio-tabellone/): la fascia «Avvisi e
 * suggerimenti» e la riga Sessioni sono voci del tabellone, attaccate ai tre numeri e fra loro col filo di 1 dp, come le voci che Franz
 * ci porta. Al primo disegno della home e quando una delle due arriva, la voce parte 28 dp sotto il suo posto, al 97% e sollevata, e la
 * molla di CmMotion.bounce la porta su; all'85% della strada tocca: gli angoli che si toccano si chiudono in 140 ms, l'ombra si spegne in
 * 200 ms e il filo sopra si accende d'ambra e torna grigio in 320 ms. Sessioni parte 90 ms dopo la fascia. Con «riduci movimento» niente
 * salita: il filo che si spegne e il contenuto che compare in 150 ms. Gemello di web/src/lib/aggancio.ts.
 */
object Aggancio {
    const val RISE_DP = 28f
    const val SCALE_FROM = 0.97f
    /** Il contatto: quando la molla ha fatto l'85% della strada. */
    const val CONTACT_AT = 0.85
    const val CORNER_MS = 140
    const val SHADOW_MS = 200
    const val LIT_MS = 320
    /** Il filo al contatto: ambra al 70% sul grigio del bordo. */
    const val LIT_PCT = 70
    /** Sessioni parte dopo la fascia. */
    const val AFTER_MS = 90
    /** Con «riduci movimento» il contenuto della voce compare in 150 ms. */
    const val FADE_MS = 150

    enum class Key { KPI, BAND, SESSIONS }
    enum class Mode { FULL, REDUCED, NONE }
    data class Piece(val key: Key, val above: Boolean, val below: Boolean)
    data class Frame(val y: Float, val scale: Float, val contact: Float, val shadow: Float, val lit: Float, val fade: Float)

    /** I pezzi del tabellone dall'alto: ognuno attaccato a quello sopra e a quello sotto, se c'è. */
    fun pieces(kpi: Boolean, band: Boolean, sessions: Boolean): List<Piece> {
        val keys = listOfNotNull(Key.KPI.takeIf { kpi }, Key.BAND.takeIf { band }, Key.SESSIONS.takeIf { sessions })
        return keys.mapIndexed { i, k -> Piece(k, i > 0, i < keys.size - 1) }
    }

    /** Parte al primo disegno della home o all'arrivo della voce; con «riduci movimento» nella forma ridotta. */
    fun mode(first: Boolean, arrived: Boolean, reduced: Boolean): Mode = if (!first && !arrived) Mode.NONE else if (reduced) Mode.REDUCED else Mode.FULL

    /** Le voci presenti all'ultimo disegno: una voce arriva quando c'è e prima non c'era, mai al primo disegno (lì è l'entrata). */
    class Seen {
        private val on = mutableSetOf<String>()
        fun arrived(key: String, present: Boolean, first: Boolean): Boolean {
            val was = key in on
            if (present) on += key else on -= key
            return present && !was && !first
        }
    }

    // La molla di CmMotion.bounce (motion.ts bounceEase): z = 0,7, ω = 20, ferma in 620 ms con circa il 5% di sforamento.
    private const val Z = 0.7
    private const val W = 20.0
    private const val T = 0.62
    private val WD = W * sqrt(1 - Z * Z)
    private fun spring(s: Double): Double = if (s <= 0) 0.0 else if (s >= T) 1.0 else 1 - exp(-Z * W * s) * (cos(WD * s) + (Z * W / WD) * sin(WD * s))
    private fun clamp(x: Double): Double = x.coerceIn(0.0, 1.0)
    private fun out(t: Double): Double { val c = clamp(t); return 1 - (1 - c) * (1 - c) * (1 - c) * (1 - c) }

    /** Quando avviene il contatto, in ms dalla partenza della voce. */
    val contactMs: Int by lazy { (0..(T * 1000).toInt()).firstOrNull { ms -> spring(ms / 1000.0) >= CONTACT_AT } ?: (T * 1000).toInt() }

    private val REST = Frame(0f, 1f, 1f, 0f, 0f, 1f)

    /** La voce `ms` dopo la sua partenza: scostamento in dp, scala, contatto (angoli chiusi), ombra, filo acceso, contenuto visibile. */
    fun frame(ms: Long, m: Mode): Frame {
        if (m == Mode.NONE) return REST
        if (m == Mode.REDUCED) return REST.copy(lit = (1 - clamp(ms / LIT_MS.toDouble())).toFloat(), fade = clamp(ms / FADE_MS.toDouble()).toFloat())
        val s = spring(ms / 1000.0)
        if (s == 1.0 && ms >= T * 1000 && ms - contactMs >= LIT_MS) return REST
        val c = (ms - contactMs).toDouble()
        return Frame(
            y = (RISE_DP * (1 - s)).toFloat(),
            scale = (SCALE_FROM + (1 - SCALE_FROM) * s).toFloat(),
            contact = if (c <= 0) 0f else out(c / CORNER_MS).toFloat(),
            shadow = if (c <= 0) 1f else (1 - clamp(c / SHADOW_MS)).toFloat(),
            lit = if (c <= 0) 0f else (1 - clamp(c / LIT_MS)).toFloat(),
            fade = 1f,
        )
    }
}
