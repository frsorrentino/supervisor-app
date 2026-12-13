package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.rules.Aggancio
import it.pixelbox.cmwatch.rules.EntrataHome

/**
 * app-tabellone-aggancio-13-12 (Franz 13/12 09:17, variante A «Lastra»): la fascia «Avvisi e suggerimenti» e la riga Sessioni sono voci
 * del tabellone, attaccate ai tre numeri col filo delle voci di Franz (BoardCard). Al primo disegno della home del processo, al posto
 * dell'entrata dall'alto, e quando una delle due arriva, la voce sale da sotto sollevata e si aggancia (le regole in core Aggancio.kt,
 * gemelle di web/src/lib/aggancio.ts). Le partenze stanno qui, fuori dalla lista: una voce che esce dallo schermo e torna scorrendo si
 * ricompone ferma, mai riagganciata.
 */
@Stable
internal class AggancioRun(private val firstHome: Boolean, private val reduced: Boolean) {
    /** Quando parte ogni voce (ms di System.nanoTime) e in che forma. Non osservato: lo legge la voce quando si compone. */
    private val starts = HashMap<Aggancio.Key, Pair<Long, Aggancio.Mode>>()
    private val seen = Aggancio.Seen()
    private var drawn = false

    /** Al primo disegno della home la fascia e Sessioni non entrano dall'alto con le altre voci: si agganciano. */
    val dockFirst: Boolean get() = firstHome && !reduced

    fun start(key: Aggancio.Key): Pair<Long, Aggancio.Mode>? = starts[key]

    /**
     * Le voci presenti adesso, chiamata a ogni composizione della home (le stesse presenze non cambiano niente). Al primo disegno parte
     * l'aggancio della prima home del processo, dopo il tabellone (220 ms dopo il suo blocco, come la barra della settimana); dopo, solo
     * le voci che arrivano.
     */
    fun update(band: Boolean, sessions: Boolean, nowMs: Long) {
        val first = !drawn
        drawn = true
        val b = seen.arrived("band", band, first)
        val s = seen.arrived("sessions", sessions, first)
        if (first) {
            if (!firstHome) return
            val m = Aggancio.mode(true, false, reduced)
            val t = nowMs + if (m == Aggancio.Mode.FULL) EntrataHome.delayMs(1) + EntrataHome.BAR_AFTER_MS else 0
            if (band) starts[Aggancio.Key.BAND] = t to m
            if (sessions) starts[Aggancio.Key.SESSIONS] = (t + if (band) Aggancio.AFTER_MS else 0) to m
            return
        }
        val m = Aggancio.mode(false, true, reduced)
        if (b) starts[Aggancio.Key.BAND] = nowMs to m
        if (s) starts[Aggancio.Key.SESSIONS] = (nowMs + if (b) Aggancio.AFTER_MS else 0) to m
    }
}

internal fun nowMs(): Long = System.nanoTime() / 1_000_000

private fun durationMs(m: Aggancio.Mode): Long = when (m) {
    Aggancio.Mode.FULL -> maxOf(620L, (Aggancio.contactMs + Aggancio.LIT_MS).toLong())
    Aggancio.Mode.REDUCED -> maxOf(Aggancio.LIT_MS, Aggancio.FADE_MS).toLong()
    Aggancio.Mode.NONE -> 0L
}

/** Il punto della corsa della voce [key]; null fuori dalla corsa (ferma e agganciata), anche ricomposta dopo uno scorrimento. */
@Composable
internal fun aggancioFrame(run: AggancioRun?, key: Aggancio.Key): Aggancio.Frame? {
    val st = run?.start(key) ?: return null
    val f = remember(st) { mutableStateOf(frameAt(st)) }
    LaunchedEffect(st) {
        while (f.value != null) {
            withFrameMillis { }
            f.value = frameAt(st)
        }
    }
    return f.value
}

private fun frameAt(st: Pair<Long, Aggancio.Mode>): Aggancio.Frame? {
    val ms = nowMs() - st.first
    return if (ms > durationMs(st.second)) null else Aggancio.frame(ms.coerceAtLeast(0), st.second)
}

/** Come sta una voce del tabellone: attaccata sopra e sotto, e il punto della corsa se si sta agganciando. */
internal data class BoardDock(val above: Boolean, val below: Boolean, val frame: Aggancio.Frame? = null) {
    /** Gli angoli: tondi dove non tocca niente; dove tocca, a 0 da agganciata, tondi mentre è ancora in mano. */
    fun shape(): RoundedCornerShape {
        val r = V3.Corner
        val open = 1f - (frame?.contact ?: 1f)
        val top = if (above) r * open else r
        val bottom = if (below) r * open else r
        return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
    }
}

/** La voce al suo punto della corsa: sollevata (ombra), più bassa e un poco più piccola, col filo in cima acceso d'ambra al contatto. */
internal fun Modifier.aggancio(d: BoardDock?): Modifier {
    val f = d?.frame ?: return this
    val shape = d.shape()
    val lit = V3.Wait.copy(alpha = Aggancio.LIT_PCT / 100f * f.lit)
    return graphicsLayer {
        translationY = f.y.dp.toPx()
        scaleX = f.scale
        scaleY = f.scale
        alpha = f.fade
        shadowElevation = 12.dp.toPx() * f.shadow
        this.shape = shape
        clip = false
    }.drawWithContent {
        drawContent()
        if (f.lit > 0.001f) drawRect(lit, size = Size(size.width, 1.dp.toPx()))
    }
}
