package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import it.pixelbox.cmwatch.rules.Riempimento
import kotlin.math.roundToInt

/**
 * app-animazione-barre-numeri-03-12 (Franz 03/12 22:20, «un'animazione di caricamento alla visualizzazione di tutte le progress bar e anche
 * ai numeri nel tabellone»): il valore mostrato da una barra. Alla prima comparsa parte da 0, a un cambio dal valore che mostrava (a metà
 * corsa da dove è arrivato, con la sua velocità), con la molla settle 280 22 ([Riempimento]); a valore uguale niente; con le animazioni
 * spente (e negli snapshot, tema fermo) al posto. Alla comparsa parte quando si vede (app-barre-odometer-04-12, [LocalComparsa]). Quello già mostrato si salva, così una riga che torna in vista scorrendo non riparte da 0.
 * Il valore si legge in disegno o in misura, non in composizione: la barra si ridisegna senza ricomporre chi la contiene.
 */
@Composable
internal fun rememberRiempimento(value: Float): Riempita {
    val off = animationsOff()
    val comparsa = LocalComparsa.current
    var shown by rememberSaveable { mutableStateOf<Float?>(null) }
    val r = remember { Riempita(Animatable(if (Riempimento.from(shown, value, off) == 0f) 0f else value)) }
    LaunchedEffect(value, off) {
        val from = Riempimento.from(shown, value, off)
        // app-barre-odometer-04-12: alla comparsa la barra resta vuota finché si vede ([Comparsa]); prima correva dietro l'entrata della home.
        if (shown == null && from != null) comparsa.attendi()
        shown = value
        r.from = r.a.value
        if (from == null) r.a.snapTo(value) else r.a.animateTo(value, Molla.of(Riempimento.K, Riempimento.C))
    }
    return r
}

/** La molla di una barra e da dove è partita l'ultima corsa. */
internal class Riempita(val a: Animatable<Float, AnimationVector1D>) {
    var from = a.value
    val value: Float get() = a.value

    /** La percentuale che sale con la sua barra: arrotondata, senza passare il bersaglio nel rimbalzo (salendo non va oltre, scendendo non va sotto). */
    fun numero(): Int {
        val t = a.targetValue
        return (if (t >= from) minOf(a.value, t) else maxOf(a.value, t)).roundToInt()
    }
}

/** Al posto di `fillMaxWidth(fraction)` sul pieno di una barra: la stessa larghezza, riempita con [rememberRiempimento]. */
@Composable
internal fun Modifier.riempita(fraction: Float): Modifier {
    val a = rememberRiempimento(fraction)
    return layout { m, c ->
        // Il rimbalzo oltre il pieno resta dentro la barra.
        val w = if (c.hasBoundedWidth) (c.maxWidth * a.value.coerceAtLeast(0f)).roundToInt().coerceIn(c.minWidth, c.maxWidth) else c.minWidth
        val p = m.measure(Constraints(w, w, c.minHeight, c.maxHeight))
        layout(p.width, p.height) { p.place(0, 0) }
    }
}
