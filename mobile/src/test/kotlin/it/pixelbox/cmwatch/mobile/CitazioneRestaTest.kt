package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.DraftStore
import it.pixelbox.cmwatch.mobile.ui.SessionSheet
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-citazione-sparisce-04-12 (Franz 04/12 12:40, «quando clicco su cita e poi scrivo il testo che accompagna la citazione, il blocco
 * citato rimane per un periodo di tempo limitato, se non invio in tempo la citazione scompare»): con una citazione e un testo nella
 * casella arriva uno stato nuovo della sessione e la scheda si rifà. Il testo resta, perché sta nella bozza della sessione; la citazione
 * deve restare con lui. Paparazzi fa da motore dei fotogrammi, come in ArrivoRispostaFrameTest.
 */
class CitazioneRestaTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})

    @Test fun aChatUpdateKeepsTheQuoteAndTheText() {
        val first = st.sessions.first { it.state == SessionState.IDLE && it.question == null }
        val drafts = DraftStore()
        drafts.quotes(first).add("la suite è verde su Linux e su Windows", st.ts - 60)
        drafts.state(first).value = "va bene, procedi"
        val sess = mutableStateOf(first)
        val gen = mutableIntStateOf(0)
        val before = mutableListOf<Pair<Boolean, Boolean>>()
        val after = mutableListOf<Pair<Boolean, Boolean>>()
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                val s by sess
                CmPhoneTheme {
                    // Un aggiornamento della chat che rifà la scheda: la sessione arriva come oggetto nuovo, con lo stesso id.
                    key(gen.intValue) { SessionSheet(s, st.ts, emptyList(), 120, none, draftState = drafts.state(s), quotes = drafts.quotes(s)) }
                }
                LaunchedEffect(Unit) {
                    repeat(30) { withFrameNanos {} }
                    before += seen()
                    sess.value = first.copy(since = st.ts - 5)
                    gen.intValue++
                    repeat(30) { withFrameNanos {} }
                    after += seen()
                }
            }
        }
        paparazzi.gif(view, end = 1_200, fps = 60)
        assertTrue("prima dell'aggiornamento citazione e testo non ci sono: $before", before.singleOrNull() == (true to true))
        val (quote, text) = after.single()
        assertTrue("dopo l'aggiornamento il testo scritto non c'è più", text)
        assertTrue("dopo l'aggiornamento della chat la citazione è sparita, il testo scritto no", quote)
    }

    private fun ComposeView.seen(): Pair<Boolean, Boolean> {
        val r = (getChildAt(0) as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode
        val all = all(r)
        val quote = all.any { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { "la suite è verde" in it.text } }
        val text = all.any { n -> n.config.getOrNull(SemanticsProperties.EditableText)?.text?.contains("va bene, procedi") == true }
        return quote to text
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
