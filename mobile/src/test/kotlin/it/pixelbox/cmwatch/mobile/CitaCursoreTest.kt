package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextRange
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.DraftStore
import it.pixelbox.cmwatch.mobile.ui.SessionSheet
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import it.pixelbox.cmwatch.mobile.ui.keepInView
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-cita-cursore-28-12 (Franz 28/12 15:45): dopo «Cita» e «Cita tutto» il cursore è già nel campo, in fondo a quello che c'è scritto, e
 * con la tastiera aperta il punto che si leggeva resta in vista. La scheda è quella vera; Paparazzi fa da motore dei fotogrammi.
 */
class CitaCursoreTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})
    private data class Field(val focused: Boolean, val cursor: TextRange?, val text: String?)

    @Test fun theCursorGoesToTheEndOfTheFieldAfterEachQuote() {
        val s = st.sessions.first { it.state == SessionState.IDLE && it.question == null }
        val drafts = DraftStore()
        drafts.state(s).value = "va bene, procedi"
        val seen = mutableListOf<Field>()
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                val focus = androidx.compose.ui.platform.LocalFocusManager.current
                CmPhoneTheme { SessionSheet(s, st.ts, emptyList(), 120, none, draftState = drafts.state(s), quotes = drafts.quotes(s)) }
                LaunchedEffect(Unit) {
                    suspend fun frames() = repeat(20) { withFrameNanos {} }
                    frames(); seen += view.field()
                    // Un pezzo vuoto non è una citazione: il campo resta com'è.
                    drafts.quotes(s).add("   ", st.ts); frames(); seen += view.field()
                    // Il cursore era a metà della bozza.
                    view.node()!!.config[SemanticsActions.SetSelection].action!!(3, 3, false); frames()
                    focus.clearFocus(); frames(); seen += view.field()
                    drafts.quotes(s).add("la suite è verde", st.ts - 60); frames(); seen += view.field()
                    focus.clearFocus(); frames()
                    drafts.quotes(s).add("manca la nota", st.ts - 60); frames(); seen += view.field()
                }
            }
        }
        paparazzi.gif(view, end = 4_000, fps = 60)
        val end = TextRange("va bene, procedi".length)
        assertEquals(5, seen.size)
        assertEquals("prima di citare il campo non ha il cursore", listOf(false, false, false), seen.take(3).map { it.focused })
        assertEquals("dopo «Cita» il cursore è in fondo alla bozza, intatta", Field(true, end, "va bene, procedi"), seen[3])
        assertEquals("e di nuovo dopo la seconda", Field(true, end, "va bene, procedi"), seen[4])
        assertEquals(2, drafts.quotes(s).items.size)
    }

    // La tastiera toglie metà della chat: il punto citato, che stava in basso, sale quanto serve.
    @Test fun theQuotedPointStaysInViewWhenTheKeyboardOpens() {
        val (low, view) = shrink(from = 900f)
        assertTrue("il punto citato è finito sotto la tastiera: $low su $view", low <= view)
        assertTrue("è salito più del necessario: $low su $view", low > view - 60)
    }

    @Test fun aPointStillInViewDoesNotMove() {
        val (high, view) = shrink(from = 200f)
        assertEquals("la prova non è arrivata in fondo", 500, view)
        assertEquals("un punto già in vista non si sposta", 200f, high, 1f)
    }

    /** Dove finisce il punto `from` (px dalla cima della lista) dopo che la lista passa da 1000 a 500 px; e quanto è alta alla fine. */
    private fun shrink(from: Float): Pair<Float, Int> {
        var end = 0f to 0
        val view = ComposeView(paparazzi.context).apply {
            setContent {
                val list = rememberLazyListState(initialFirstVisibleItemIndex = 5)
                var h by remember { mutableIntStateOf(1_000) }
                val d = LocalDensity.current
                Column {
                    LazyColumn(Modifier.fillMaxWidth().height(with(d) { h.toDp() }), list) { items(40) { Box(Modifier.fillMaxWidth().height(with(d) { 100.toDp() })) } }
                }
                LaunchedEffect(Unit) {
                    repeat(3) { withFrameNanos {} }
                    val before = list.px()
                    launch { list.keepInView(from) }
                    repeat(10) { h -= 50; withFrameNanos {} }
                    repeat(5) { withFrameNanos {} }
                    end = from - (list.px() - before) to list.layoutInfo.viewportSize.height
                }
            }
        }
        paparazzi.gif(view, end = 1_000, fps = 60)
        return end
    }
    private fun LazyListState.px() = firstVisibleItemIndex * 100f + firstVisibleItemScrollOffset

    private fun ComposeView.node(): SemanticsNode? = all((getChildAt(0) as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode)
        .firstOrNull { it.config.getOrNull(SemanticsProperties.EditableText) != null }
    private fun ComposeView.field() = node()!!.config.let { c ->
        Field(c.getOrNull(SemanticsProperties.Focused) == true, c.getOrNull(SemanticsProperties.TextSelectionRange), c.getOrNull(SemanticsProperties.EditableText)?.text)
    }
    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }

    // Fotogrammi buttati, come in ChatScrollTest: un `SnapshotHandler` scritto qui nominerebbe `BufferedImage`.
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
