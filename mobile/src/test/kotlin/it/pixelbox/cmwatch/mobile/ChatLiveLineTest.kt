package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.LaunchedEffect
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
 * app-riga-viva-ripetuta-24-12 (segnalazione di Franz del 23/12 alle 16:07): sotto l'ultimo passo dell'elenco la riga in fondo ripeteva
 * la sua frase. Se il passo si vede restano il tempo e l'icona; se non si vede (fuori dallo schermo, o nella parte chiusa dell'elenco) o
 * se il comando nuovo non è ancora nell'elenco, la frase c'è. Paparazzi fa da motore dei fotogrammi, come in ChatReadingHoldTest.
 */
class ChatLiveLineTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})
    private val t0 = st.ts - 283
    private val note = "Rifaccio l'elenco completo dei siti senza chiave propria"
    private val ask = TranscriptEntry("u", "user", text = "Quali siti usano la chiave comune?", at = t0, origin = "phone")
    private fun tool(i: Int, n: String) = TranscriptEntry("t$i", "tool", text = "python3 elenco.py $i", at = t0 + i, tool = "Bash", note = n)
    private fun say(i: Int, text: String) = TranscriptEntry("s$i", "assistant", text = text, at = t0 + i)

    @Test fun theStepOnScreenIsNotRepeated() = assertEquals("T", line(listOf(ask, tool(1, "Leggo le chiavi"), tool(2, note))))

    @Test fun aNewCommandNotYetInTheListIsSaid() =
        assertEquals("T · $note", line(listOf(ask, tool(1, "Leggo le chiavi"))))

    // Il passo è l'ultimo ma sta sopra lo schermo: dopo di lui una frase più alta della finestra.
    @Test fun aStepScrolledAwayIsSaid() =
        assertEquals("T · $note", line(listOf(ask, tool(1, note), say(2, "Una riga del resoconto dei siti.\n\n".repeat(60)))))

    // L'elenco lungo resta chiuso sulle ultime tre voci e il passo è nella parte chiusa (l'ultima frase è la risposta, non lavoro).
    @Test fun aStepInTheFoldedPartIsSaid() =
        assertEquals("T · $note", line(listOf(ask) + (1..5).map { tool(it, "Passo $it") } + tool(6, note) + (7..10).map { say(it, "Frase $it.") }))

    private fun line(feed: List<TranscriptEntry>): String {
        val s = st.sessions.first { it.state == SessionState.BUSY }.copy(question = null, tool = "Bash python3 elenco.py", toolNote = note, turnStarted = t0)
        var said = "?"
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme { SessionSheet(s, st.ts, emptyList(), 120, none, feed = ChatFeed.merge(feed, emptyList())) }
                LaunchedEffect(Unit) {
                    repeat(60) { withFrameNanos {} }
                    val tree = (view.getChildAt(0) as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode
                    said = find(tree) { n -> n.config.getOrNull(SemanticsProperties.TestTag) == "chat-riga-viva" }
                        ?.config?.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text } ?: "la riga non c'è"
                }
            }
        }
        paparazzi.gif(view, end = 2_000, fps = 60)
        // Il tempo segue l'orologio vero, non quello della fixture: qui conta che ci sia, non quanto dice.
        return said.replace(Regex("^\\d+ (s|min|h)( \\d+ (s|min))?"), "T")
    }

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
