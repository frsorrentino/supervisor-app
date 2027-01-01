package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Elicitation
import it.pixelbox.cmwatch.contract.Question
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.ElicitAnswers
import it.pixelbox.cmwatch.mobile.ui.ElicitationCard
import it.pixelbox.cmwatch.mobile.ui.LocalElicits
import it.pixelbox.cmwatch.mobile.ui.QuestionCard
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Gli esempi del contratto 1.200 (app-domanda-terminale-01-01), gli stessi di DomandaTerminaleTest e domandaTerminale.test.ts. */
internal object Terminale {
    private val fx = ContractJson.json.parseToJsonElement(File("../contract/elicitation-terminal.json").readText()).jsonObject
    val e = ContractJson.json.decodeFromJsonElement(Elicitation.serializer(), fx.getValue("elicitation"))
    val q = ContractJson.json.decodeFromJsonElement(Question.serializer(), fx.getValue("session_question"))
    val refused = fx.getValue("refused").jsonObject.getValue("text").jsonPrimitive.content
    val st: State = ContractJson.decodeState(File("../contract/state-2-idle.json").readText()).copy(elicitations = listOf(e))
    val actions = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})
}

/**
 * Coi tocchi veri: dal permesso coperto si apre la domanda, si sceglie e si manda; mentre il relay scrive la scheda resta e un secondo
 * tocco non manda niente; un rifiuto si legge e la scelta è ancora lì; presa la risposta, la domanda sparisce.
 */
class DomandaTerminaleToccoTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 2300), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val writing = "Scrivo la risposta nel terminale: ci vogliono fino a 20 secondi"
    private val notTaken = "Il terminale non ha preso la risposta: Must be a valid email address, e.g. user@example.com. La domanda è ancora aperta"
    private val openIt = "Apri la domanda di tracker"

    @Test fun fromTheCoveredPermissionToTheAnswer() {
        val log = mutableListOf<String>()
        play(Terminale.q, log) { tap, seen, sent ->
            log += "tasto ${seen(openIt)}"
            tap(openIt)
            log += "aperta ${seen("Invia")}"
            tap("Not now"); tap("Invia")
            log += "scrive ${seen(writing)}"
            tap("Invia")
            sent.last().complete(CmdResult("c", false, Terminale.refused, 0)); repeat(8) { withFrameNanos {} }
            log += "rifiuto ${seen(notTaken)} scrive ${seen(writing)}"
            tap("Invia")
            sent.last().complete(CmdResult("c", true, "answered", 0)); repeat(8) { withFrameNanos {} }
            log += "resta ${seen("Invia")} tasto ${seen(openIt)}"
        }
        assertEquals(
            listOf("tasto true", "aperta true", "manda accept Not now", "scrive true", "rifiuto true scrive false", "manda accept Not now", "resta false tasto false"), log,
        )
    }

    /** Senza la scheda della domanda resta la frase, e nessun tasto che non fa niente. */
    @Test fun withoutTheCardThereIsOnlyTheSentence() {
        val log = mutableListOf<String>()
        play(Terminale.q.copy(coveredBy = Terminale.q.coveredBy!!.copy(id = null)), log) { _, seen, _ -> log += "frase ${seen(Terminale.q.text)} tasto ${seen(openIt)}" }
        assertEquals(listOf("frase true tasto false"), log)
    }

    private fun play(q: Question, log: MutableList<String>, steps: suspend (suspend (String) -> Unit, (String) -> Boolean, List<CompletableDeferred<CmdResult?>>) -> Unit) {
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                val sent = remember { mutableListOf<CompletableDeferred<CmdResult?>>() }
                val answers = remember {
                    ElicitAnswers(CoroutineScope(Dispatchers.Unconfined), MutableStateFlow(Terminale.st), { _, a, v -> log += "manda $a ${v["choice"]}"; CompletableDeferred<CmdResult?>().also { sent += it }.await() }, { _, _ -> })
                }
                CompositionLocalProvider(LocalElicits provides answers) { CmPhoneTheme(still = true) { Column { QuestionCard(q, false, {}, Terminale.actions) } } }
                LaunchedEffect(Unit) {
                    repeat(12) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    fun nodes(t: String) = all((root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode).filter { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == t } == true }
                    steps({ t -> nodes(t).first().boundsInRoot.center.let { tap(root, it.x, it.y) }; repeat(8) { withFrameNanos {} } }, { nodes(it).isNotEmpty() }, sent)
                }
            }
        }
        paparazzi.gif(view, end = 2500, fps = 60)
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

/** Le immagini: la domanda rimasta nel terminale, mentre scrive e col rifiuto; il permesso coperto col tasto. */
class DomandaTerminaleShotsTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")
    private val now = Terminale.e.askedAt + 3 * 3600

    @Composable private fun Shot(reply: CmdResult?, sends: Boolean, content: @Composable (ElicitAnswers) -> Unit) {
        val answers = remember {
            ElicitAnswers(CoroutineScope(Dispatchers.Unconfined), MutableStateFlow(Terminale.st), { _, _, _ -> reply ?: CompletableDeferred<CmdResult?>().await() }, { _, _ -> })
                .also { if (sends) it.answer(Terminale.e, "accept", emptyMap()) }
        }
        CompositionLocalProvider(LocalElicits provides answers) { CmPhoneTheme(still = true) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content(answers) } } }
    }

    @Test fun domandaNelTerminale() = paparazzi.snapshot { Shot(null, false) { ElicitationCard(Terminale.e, now, it::answer) } }
    @Test fun domandaCheScrive() = paparazzi.snapshot { Shot(null, true) { ElicitationCard(Terminale.e, now, it::answer) } }
    @Test fun domandaRifiutata() = paparazzi.snapshot { Shot(CmdResult("c", false, Terminale.refused, 0), true) { ElicitationCard(Terminale.e, now, it::answer) } }
    @Test fun permessoCoperto() = paparazzi.snapshot { Shot(null, false) { QuestionCard(Terminale.q, false, {}, Terminale.actions) } }
}
