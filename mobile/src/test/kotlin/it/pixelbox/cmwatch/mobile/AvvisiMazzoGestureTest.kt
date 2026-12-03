package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.LaunchedEffect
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
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.Suggestion
import it.pixelbox.cmwatch.mobile.ui.AvvisiBand
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.Suggestions
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-suggerimenti-mazzo-03-12 (prova 1530, Franz 03/12 16:04: «lo scorrimento delle card suggerimenti non funziona da app»): il mazzo di
 * «Avvisi e suggerimenti» dentro una lista che scorre in verticale, come la home. Il gesto è vero (MotionEvent sulla vista, un movimento
 * per fotogramma) e Paparazzi fa da motore dei fotogrammi, come in ChatReadingHoldTest. Il dito trascina la scheda in cima di 300 px a
 * sinistra (poi, in un'altra prova, a destra) e la lascia: la scheda vola via e il contatore passa da «1/3» a «2/3». Un dito in verticale
 * scorre la lista e non lancia niente.
 */
class AvvisiMazzoGestureTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )

    private val notes = Json.parseToJsonElement(File("../contract/suggestion-heads-up.json").readText()).jsonObject.getValue("suggestions").jsonArray
        .map { ContractJson.json.decodeFromJsonElement(Suggestion.serializer(), it) }
    private val now = notes.maxOf { it.at } + 13 * 60
    private val idea = Suggestion("sg-idea", "idea", "idea:ledger", "Lancia ledger-api sulla fase 3: la 2 è verde da stamattina.", at = now - 7200, rank = 4, source = "master")
    private val visible = Suggestions.visible(State(v = 1, ts = now, host = "pc", sessions = emptyList(), suggestions = notes + idea), emptySet(), now)

    @Test fun throwLeftShowsTheNextCard() = assertEquals("1/3 → 2/3", swipe(dx = -300f, dy = 0f))

    @Test fun throwRightShowsTheNextCard() = assertEquals("1/3 → 2/3", swipe(dx = 300f, dy = 0f))

    // Un dito che va in verticale scorre la home: il mazzo resta com'è.
    @Test fun aVerticalDragDoesNotThrow() = assertEquals("1/3 → 1/3", swipe(dx = 0f, dy = -300f))

    /** Il contatore prima e dopo il trascinamento di ([dx], [dy]) px dal centro della scheda in cima. */
    private fun swipe(dx: Float, dy: Float): String {
        var before = "?"
        var after = "?"
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme(still = true) {
                    LazyColumn(Modifier.fillMaxSize().background(V3.Bg).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { Box(Modifier.fillMaxWidth().height(120.dp)) }
                        item { AvvisiBand(visible, now, { _, _, _ -> }, open = true, onToggle = {}) }
                        items(12) { Box(Modifier.fillMaxWidth().height(120.dp)) }
                    }
                }
                LaunchedEffect(Unit) {
                    repeat(30) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    fun tree() = (root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode
                    before = counter(tree())
                    val deck = find(tree()) { n -> n.config.getOrNull(SemanticsProperties.TestTag) == "avvisi-mazzo" }!!.boundsInRoot
                    // Dal testo della scheda, non dai tasti: in alto a metà larghezza.
                    val x = deck.left + deck.width / 2f
                    val y = deck.top + 60f
                    val t = SystemClock.uptimeMillis()
                    root.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0))
                    for (k in 1..12) { withFrameNanos {}; root.dispatchTouchEvent(MotionEvent.obtain(t, t + k * 16L, MotionEvent.ACTION_MOVE, x + dx * k / 12f, y + dy * k / 12f, 0)) }
                    withFrameNanos {}
                    root.dispatchTouchEvent(MotionEvent.obtain(t, t + 13 * 16L, MotionEvent.ACTION_UP, x + dx, y + dy, 0))
                    // La scheda vola via e atterra in fondo dopo 0,42 s; il contatore dice subito la nuova in cima.
                    repeat(60) { withFrameNanos {} }
                    after = counter(tree())
                }
            }
        }
        paparazzi.gif(view, end = 2_500, fps = 60)
        return "$before → $after"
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
