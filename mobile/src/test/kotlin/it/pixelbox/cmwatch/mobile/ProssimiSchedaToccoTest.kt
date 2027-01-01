package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NextStep
import it.pixelbox.cmwatch.contract.Outcome
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.TranscriptEntry
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.SessionSheet
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import it.pixelbox.cmwatch.mobile.ui.SummaryList
import it.pixelbox.cmwatch.rules.ChatFeed
import it.pixelbox.cmwatch.rules.Summary
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-prossimi-scheda-01-01, coi tocchi veri: un Prossimo che nomina una scheda la apre e non manda niente, né nel campo né alla sessione;
 * due schede con le stesse parole aprono ognuna la sua; gli altri vanno nel campo come prima; chiusa la scheda, il tasto non c'è più.
 */
class ProssimiSchedaToccoTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 2300), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val a = "w0123456789"
    private val b = "wabcdef0123"
    private val open = listOf(NextStep("Approva", true, a), NextStep("Approva", true, b), NextStep("rilancia i test"))
    private val full = "Ho finito.\nEsito: le schede sono aperte\nProssimi: ! Approva #$a · ! Approva #$b · rilancia i test"
    private fun session(next: List<NextStep>): Session = st.sessions.first { it.name == "field-notes" }.copy(
        state = SessionState.IDLE, suggestion = null, needsYou = null, turnBlocking = null, outcome = Outcome("le schede sono aperte", full, st.ts - 100), nextSteps = next,
    )

    @Test fun aboveTheFieldEachCardOpensAndTheOthersGoInTheField() {
        val calls = mutableListOf<String>()
        play(calls, open, listOf("Approva" to 0, "Approva" to 1, "rilancia i test" to 0, "Approva" to 0)) { now ->
            val draft = remember { mutableStateOf("").also { field = it } }
            SessionSheet(
                session(now.value), st.ts, emptyList(), 120, SheetActions({}, {}, { _, x -> calls += "manda $x" }, {}, {}, {}, {}, {}, {}), choices = st.choices, ops = st.ops,
                feed = ChatFeed.merge(listOf(TranscriptEntry("u1", "user", "Com'è messa?", st.ts - 300), TranscriptEntry("a1", "assistant", full, st.ts - 120)), emptyList()),
                draftState = draft, perTeCount = 0,
            )
        }
        assertEquals(listOf("apri #/attesa/$a", "campo ", "apri #/attesa/$b", "campo ", "campo rilancia i test", "apri #/attesa/$a", "campo rilancia i test", "restano 0"), calls)
    }

    /** A scheda aperta la prima voce senza scheda è scritta per intero, il tasto ce l'hanno le altre. */
    @Test fun onTheHomeCardItOpensAndIsNotSent() {
        val calls = mutableListOf<String>()
        play(calls, listOf(NextStep("Approva", true, a), NextStep("rilancia i test"), NextStep("pubblica la bozza")), listOf("Approva" to 0, "pubblica la bozza" to 0, "Approva" to 0)) { now ->
            val s2 = st.copy(sessions = listOf(session(now.value)), approvals = emptyList())
            Column { SummaryList(Summary.build(s2, emptyList(), emptyList(), s2.ts, java.time.ZoneId.of("Europe/Rome"), emptySet()), {}, { _, _ -> }, { _, x -> calls += "manda $x" }, {}, {}, initiallyOpen = "FINISHED:field-notes", now = s2.ts, menuState = s2) }
        }
        assertEquals(listOf("apri #/attesa/$a", "campo ", "manda pubblica la bozza", "campo ", "apri #/attesa/$a", "campo ", "restano 0"), calls)
    }

    /** app-prossimi-ripartita-01-01: ripartita dopo l'esito, la scheda aperta nella home dice cosa fa e non offre più le voci del turno prima. */
    @Test fun aSessionThatStartedAgainDoesNotOfferTheStepsOfTheTurnBefore() = assertEquals(setOf("Bash"), onTheCard(turnStarted = st.ts - 50))

    /** Lo stesso turno dell'esito: le voci sono ancora da scegliere. */
    @Test fun inTheTurnOfTheOutcomeTheStepsAreThere() = assertEquals(setOf("Approva", "rilancia i test", "pubblica la bozza"), onTheCard(turnStarted = st.ts - 200) - "Bash")

    private fun onTheCard(turnStarted: Long): Set<String> {
        val seen = mutableSetOf<String>()
        val s = session(listOf(NextStep("Approva", true, a), NextStep("rilancia i test"), NextStep("pubblica la bozza"))).copy(state = SessionState.BUSY, tool = "Bash", toolNote = null, turnStarted = turnStarted)
        val s2 = st.copy(sessions = listOf(s), approvals = emptyList())
        val view = ComposeView(paparazzi.context)
        view.setContent {
            CmPhoneTheme(still = true) { Column { SummaryList(Summary.build(s2, emptyList(), emptyList(), s2.ts, java.time.ZoneId.of("Europe/Rome"), emptySet()), {}, { _, _ -> }, { _, _ -> }, {}, {}, initiallyOpen = "WORKING:field-notes", now = s2.ts, menuState = s2) } }
            LaunchedEffect(Unit) {
                repeat(12) { withFrameNanos {} }
                seen += all((view.getChildAt(0) as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode).flatMap { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }
            }
        }
        paparazzi.gif(view, end = 500, fps = 60)
        return seen intersect setOf("Approva", "rilancia i test", "pubblica la bozza", "Bash")
    }

    private var field: MutableState<String>? = null

    private fun play(calls: MutableList<String>, open: List<NextStep>, taps: List<Pair<String, Int>>, content: @Composable (MutableState<List<NextStep>>) -> Unit) {
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                val now = remember { mutableStateOf(open) }
                CompositionLocalProvider(LocalUriHandler provides object : UriHandler { override fun openUri(uri: String) { calls += "apri $uri" } }) {
                    CmPhoneTheme(still = true) { content(now) }
                }
                LaunchedEffect(Unit) {
                    repeat(12) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    fun keys(t: String) = all((root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode).filter { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == t } == true }
                    for ((t, i) in taps) {
                        val n = keys(t)[i]
                        tap(root, n.boundsInRoot.center.x, n.boundsInRoot.center.y); repeat(8) { withFrameNanos {} }
                        calls += "campo ${field?.value.orEmpty()}"
                    }
                    now.value = emptyList()
                    repeat(8) { withFrameNanos {} }
                    calls += "restano ${keys("Approva").size}"
                }
            }
        }
        paparazzi.gif(view, end = 2000, fps = 60)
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
