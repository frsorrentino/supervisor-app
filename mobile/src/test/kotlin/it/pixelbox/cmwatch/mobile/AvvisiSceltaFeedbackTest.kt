package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.Suggestion
import it.pixelbox.cmwatch.mobile.ui.AvvisiBand
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.Suggestions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * app-feedback-scelte-05-12 (Franz 05/12 22:08, dal telefono: «i tasti di scelta dentro le schede funzionano, ma alla pressione non si ha
 * alcun feedback, la scheda scompare all'istante»). La scheda Scelta di «Avvisi e suggerimenti» con «Dopo 60 minuti» e «Lascia così», e
 * sotto un'idea. Come nell'app, la risposta toglie subito la voce dallo stato (sugDone in MainActivity). Il dito tocca «Dopo 60 minuti»
 * e poi Accetta (app-suggerimento-scelta-24-12): il comando parte subito; la scheda resta col tasto scelto confermato per circa un secondo; poi esce, e in cima resta l'idea. Paparazzi
 * fa da motore dei fotogrammi, come in AvvisiMazzoGestureTest; il tempo si conta sui fotogrammi.
 */
class AvvisiSceltaFeedbackTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )

    private val now = 1_796_500_000L
    private val choice = Suggestion(
        "sg-scelta", "choice", "choice:yoga-sospensione",
        "Yoga a batteria non va mai in sospensione: la imposto dopo 60 minuti senza tastiera, anche se lo usi dal telefono?",
        at = now - 60, source = "master", options = listOf("Dopo 60 minuti", "Lascia così"),
    )
    private val idea = Suggestion("sg-idea", "idea", "idea:ledger", "Lancia ledger-api sulla fase 3: la 2 è verde da stamattina.", at = now - 7200, rank = 4, source = "master")

    @Test fun aChoiceConfirmsForAboutASecondThenTheCardLeaves() {
        val answered = mutableListOf<String>()
        val before = mutableListOf<Int>()
        // Il tempo dal tocco (ms, sui fotogrammi) → la scheda Scelta c'è, il tasto scelto è confermato, il contatore.
        val seen = mutableListOf<Triple<Long, Boolean, Pair<Boolean, String>>>()
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                var done by remember { mutableStateOf(emptySet<String>()) }
                val visible = Suggestions.visible(State(v = 1, ts = now, host = "pc", sessions = emptyList(), suggestions = listOf(choice, idea)), done, now)
                CmPhoneTheme {
                    Box(Modifier.fillMaxSize().background(V3.Bg).padding(12.dp)) {
                        AvvisiBand(visible, now, { s, action, opt -> answered += "${s.id} $action $opt"; if (action != "discuss") done = done + s.id }, open = true, onToggle = {})
                    }
                }
                LaunchedEffect(Unit) {
                    repeat(30) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    fun tree() = (root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode
                    suspend fun tap(label: String) {
                        val b = find(tree()) { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true }!!.boundsInRoot
                        val t = SystemClock.uptimeMillis()
                        root.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, b.center.x, b.center.y, 0))
                        withFrameNanos {}
                        root.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, b.center.x, b.center.y, 0))
                    }
                    // app-suggerimento-scelta-24-12: Accetta senza opzione e il tocco sull'opzione, da soli, non mandano niente.
                    tap("Accetta"); repeat(20) { withFrameNanos {} }; before += answered.size
                    tap("Dopo 60 minuti"); repeat(20) { withFrameNanos {} }; before += answered.size
                    tap("Accetta")
                    var t0 = -1L
                    repeat(150) {
                        val ms = withFrameNanos { n -> if (t0 < 0) t0 = n; (n - t0) / 1_000_000 }
                        val n = tree()
                        val card = find(n) { x -> x.config.getOrNull(SemanticsProperties.TestTag) == "avviso-sg-scelta" } != null
                        val confirmed = find(n) { x -> x.config.getOrNull(SemanticsProperties.TestTag) == "avviso-confermata" } != null
                        seen += Triple(ms, card, confirmed to counter(n))
                    }
                }
            }
        }
        paparazzi.gif(view, end = 5_000, fps = 60)

        assertEquals("senza opzione, o con la sola opzione, non parte niente", listOf(0, 0), before)
        assertEquals("il comando parte al tocco di Accetta", listOf("sg-scelta choose Dopo 60 minuti"), answered)
        fun near(ms: Long) = seen.minByOrNull { kotlin.math.abs(it.first - ms) }!!.let { "${it.second}/${it.third.first}/${it.third.second}" }
        // A 100, 500 e 1000 ms la scheda c'è e il tasto scelto è confermato; a 1,6 s è uscita e l'idea è l'unica in cima.
        assertEquals(
            "100 ms true/true/1/2 · 500 ms true/true/1/2 · 1000 ms true/true/1/2 · 1600 ms false/false/1/1",
            "100 ms ${near(100)} · 500 ms ${near(500)} · 1000 ms ${near(1000)} · 1600 ms ${near(1600)}",
        )
    }

    private fun counter(n: SemanticsNode): String =
        find(n) { x -> x.config.getOrNull(SemanticsProperties.TestTag) == "avvisi-contatore" }
            ?.config?.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text } ?: "?"

    private fun find(n: SemanticsNode, p: (SemanticsNode) -> Boolean): SemanticsNode? =
        if (p(n)) n else n.children.firstNotNullOfOrNull { find(it, p) }

    // Fotogrammi buttati, come in ChatScrollTest.
    private fun <T> silent(type: Class<T>): T = type.cast(
        java.lang.reflect.Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, m, _ ->
            when (m.name) {
                "newFrameHandler" -> silent(SnapshotHandler.FrameHandler::class.java)
                "hashCode" -> 0
                "equals" -> false
                "toString" -> "silent"
                else -> null
            }
        },
    )
}
