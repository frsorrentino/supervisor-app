package it.pixelbox.cmwatch.rules

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/**
 * app-barre-odometer-04-12 (Franz 04/12 08:11, «per i numeri mi immagino un'animazione del genere»): i numeri del tabellone sono l'Odometer
 * di designbookmark.com/motion/odometer (sorgenti in docs/proposte/2026-11-26-animazioni-fedeli/originale/odometer). Ogni colonna di cifre
 * rotola sulla sua molla, --spring-settle 280 22 di tokens.css; il riporto va a sinistra una colonna alla volta, 70 ms dopo l'altra; un
 * salto grande gira al più due giri. Le cifre stanno su un tamburo basso (raggio 0,9 dell'altezza), con sfocatura verticale e stiramento
 * dalla loro velocità; le colonne in testa crescono e si chiudono con la molla di larghezza --count-width 380 22. Compare da 0 e poi rotola
 * solo quando il valore cambia; col movimento ridotto è al posto. Lo stesso in odometro.ts.
 */
object Odometro {
    // Franz 04/12 12:5x, «forse sono un po' troppo rapide»: le molle dell'originale una volta e mezza più lente, con lo stesso smorzamento
    // (settle 280 22 → 120 14,5, come le barre; count-width 380 22 → 160 14,3), e il riporto da 70 a 100 ms.
    /** La molla di ogni colonna. */
    const val K = 120f
    const val C = 14.5f

    /** La molla della larghezza delle colonne in testa. */
    const val WK = 160f
    const val WC = 14.3f

    /** Di quanto aspetta la colonna più a sinistra per ogni posto: il riporto che va a sinistra. */
    const val STAGGER_MS = 100

    /** Il raggio del tamburo, in altezze di cifra (`R = H * .9`). */
    const val R = 0.9f

    /** L'altezza della finestra in em; la maschera sfuma nel 20 % sopra e nel 20 % sotto. */
    const val WINDOW_EM = 1.32f

    /** Le colonne: almeno tre (fino a 999), di più solo per un numero più lungo. */
    fun digits(v: Int): Int = maxOf(3, abs(v).toString().length)

    /** Da dove parte alla comparsa (null: prima volta) o a un cambio; null: al posto, senza moto. Uguale alle barre ([Riempimento.from]). */
    fun from(prev: Int?, next: Int, reduced: Boolean): Int? = when {
        reduced -> null
        prev == null -> if (next != 0) 0 else null
        prev == next -> null
        else -> prev
    }

    private fun pow10(c: Int): Int { var p = 1; repeat(c) { p *= 10 }; return p }

    /** La meta della colonna [c] (0 sono le unità) per il valore [v]: i giri interi, `floor(v / 10^c)`. */
    fun target(v: Int, c: Int): Int = floor(v.toDouble() / pow10(c)).toInt()

    /** La cifra di posto [i] nella colonna [c]: vuota prima di 0, oltre [max], e a 0 nelle colonne in testa (niente zeri davanti). */
    fun glyph(i: Int, c: Int, max: Int): String =
        if (i < 0 || i.toLong() * pow10(c) > max || (c > 0 && i == 0)) "" else (((i % 10) + 10) % 10).toString()

    /** Un salto grande gira al più due giri: la posizione si sposta di giri interi e la cifra in vista resta la stessa. */
    fun jump(x: Float, t: Float, c: Int): Float {
        val d = t - x
        return if (abs(d) > 25f && (c == 0 || x >= 1f)) x + ((d - sign(d) * 15f) / 10f).toInt() * 10f else x
    }

    /** Le cifre sul tamburo: lo spostamento in altezze di cifra, la scala verticale e l'opacità della cifra [i] con la colonna a [x]. */
    data class Drum(val y: Float, val scaleY: Float, val alpha: Float)

    fun drum(i: Int, x: Float): Drum {
        val a = ((i - x) / R).coerceIn(-1.5f, 1.5f)
        val cs = cos(a)
        return Drum(R * sin(a), cs, cs * cs * cs)
    }

    /** La sfocatura verticale in px di una colonna che va a [v] giri al secondo, con cifre alte [h] px: a passi di un quarto. */
    fun blur(v: Float, h: Float): Float = (min(abs(v) * h * 0.0032f, h * 0.16f) * 4f).roundToInt() / 4f

    /** Lo stiramento verticale della colonna in corsa. */
    fun stretch(v: Float, h: Float): Float = 1f + min(abs(v) * h * 0.00005f, 0.16f)

    /** La colonna che cresce o si chiude, con la larghezza [w] da 0 a 1: la scala orizzontale e l'opacità. */
    fun scaleX(w: Float): Float = 0.45f + 0.55f * w.coerceIn(0f, 1f)
    fun opacity(w: Float): Float = (w.coerceAtLeast(0f) * 1.5f - 0.2f).coerceIn(0f, 1f)

    /** Una molla di massa 1 come in motion.js: a = -k(x - t) - c·v. */
    class Spring(var x: Float, val k: Float, val c: Float) {
        var v = 0f
        var t = x
        fun step(dt: Float) {
            val a = -k * (x - t) - c * v
            v += a * dt
            x += v * dt
        }
        val still: Boolean get() = abs(x - t) < 1e-3f && abs(v) < 1e-3f
        fun snap() { x = t; v = 0f }
    }

    /** Una colonna: il rotolo e la larghezza; [wait] i secondi che mancano prima di prendere la meta nuova. */
    class Column(val c: Int) {
        val s = Spring(0f, K, C)
        val w = Spring(if (c == 0) 1f else 0f, WK, WC)
        internal var wait = -1f
    }

    /**
     * Il contatore di [digits] colonne, ([Column] 0 sono le unità), avanzato a fotogrammi da chi lo disegna: [set] con la meta, [frame]
     * a ogni fotogramma col tempo passato. Come l'originale: 4 sottopassi, al più 1/30 s per fotogramma.
     */
    class Engine(val digits: Int) {
        val max: Int = (1..digits).fold(1) { p, _ -> p * 10 } - 1
        val columns: List<Column> = List(digits) { Column(it) }
        var value = 0
            private set

        private fun aim(col: Column, t: Int, instant: Boolean) {
            val s = col.s
            if (instant) { s.x = t.toFloat(); s.t = s.x; s.v = 0f } else { s.x = jump(s.x, t.toFloat(), col.c); s.t = t.toFloat() }
            col.w.t = if (col.c == 0 || t > 0) 1f else 0f
            if (instant) col.w.snap()
        }

        fun set(v: Int, instant: Boolean = false) {
            value = v
            for (col in columns) {
                val t = target(v, col.c)
                if (instant) { col.wait = -1f; aim(col, t, true) }
                else if (col.c == 0) aim(col, t, false)
                else { if (col.wait < 0f) col.wait = col.c * STAGGER_MS / 1000f }
            }
        }

        fun frame(dt: Float) {
            val d = min(dt, 1f / 30f)
            for (col in columns) if (col.wait >= 0f) {
                col.wait -= d
                if (col.wait <= 0f) { col.wait = -1f; aim(col, target(value, col.c), false) }
            }
            val sub = d / 4f
            repeat(4) { for (col in columns) { col.s.step(sub); col.w.step(sub) } }
        }

        /** Ferma: nessuna colonna in attesa e tutte le molle al posto. */
        val still: Boolean get() = columns.all { it.wait < 0f && it.s.still && it.w.still }

        fun settle() { for (col in columns) { col.wait = -1f; aim(col, target(value, col.c), true) } }
    }
}
