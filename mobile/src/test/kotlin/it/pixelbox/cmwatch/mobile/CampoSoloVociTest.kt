package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Option
import it.pixelbox.cmwatch.contract.Question
import it.pixelbox.cmwatch.contract.QuestionKind
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.Tier
import it.pixelbox.cmwatch.contract.TranscriptEntry
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.SessionSheet
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import it.pixelbox.cmwatch.rules.ChatFeed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-note-supervisor-01-01, coi tocchi veri: con una domanda che accetta solo le sue voci «Invia» non manda niente, il testo resta nel campo
 * e sotto si legge perché; chiusa la domanda, lo stesso testo parte come messaggio. Una domanda che accetta un testo lo riceve come prima.
 */
class CampoSoloVociTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 2300), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private fun q(vararg foot: String) = Question("q1", QuestionKind.PERMISSION, "Posso pubblicare la bozza?", listOf(Option(1, "Sì"), Option(2, "No")), Tier.MEDIUM, st.ts - 60, foot = foot.toList())
    private fun session(q: Question?): Session = st.sessions.first { it.name == "field-notes" }
        .copy(state = if (q == null) SessionState.IDLE else SessionState.AWAITING, question = q, suggestion = null, needsYou = null, turnBlocking = null, outcome = null, nextSteps = null)

    @Test fun theTextStaysUntilTheQuestionCloses() =
        assertEquals(listOf("perché 1", "campo prima il titolo", "perché 0", "manda PROMPT prima il titolo", "campo "), play(q("chat")))

    @Test fun aQuestionThatTakesATextGetsIt() =
        assertEquals(listOf("perché 0", "manda ANSWER_TEXT prima il titolo", "campo ", "perché 0", "campo "), play(q("type", "chat")))

    private fun play(first: Question): List<String> {
        val calls = mutableListOf<String>()
        lateinit var view: ComposeView
        lateinit var field: MutableState<String>
        view = ComposeView(paparazzi.context).apply {
            setContent {
                val now = remember { mutableStateOf<Question?>(first) }
                val draft = remember { mutableStateOf("prima il titolo").also { field = it } }
                CmPhoneTheme(still = true) {
                    SessionSheet(
                        session(now.value), st.ts, emptyList(), 120, SheetActions({}, {}, { to, x -> calls += "manda $to $x" }, {}, {}, {}, {}, {}, {}), choices = st.choices, ops = st.ops,
                        feed = ChatFeed.merge(listOf(TranscriptEntry("u1", "user", "Com'è messa?", st.ts - 300)), emptyList()), draftState = draft, perTeCount = 0,
                    )
                }
                LaunchedEffect(Unit) {
                    repeat(12) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    fun nodes() = all((root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode)
                    suspend fun send() {
                        calls += "perché ${nodes().count { it.config.getOrNull(SemanticsProperties.TestTag) == "campo-solo-voci" }}"
                        val n = nodes().last { it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Invia") == true }
                        tap(root, n.boundsInRoot.center.x, n.boundsInRoot.center.y); repeat(8) { withFrameNanos {} }
                        calls += "campo ${field.value}"
                    }
                    send()
                    now.value = null
                    repeat(8) { withFrameNanos {} }
                    send()
                }
            }
        }
        paparazzi.gif(view, end = 1500, fps = 60)
        return calls
    }

    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }
    private fun tap(v: View, x: Float, y: Float) {
        val t = SystemClock.uptimeMillis()
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0))
        v.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, x, y, 0))
    }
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
