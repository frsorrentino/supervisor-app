package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.LivePill
import it.pixelbox.cmwatch.mobile.ui.SessionSheet
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import it.pixelbox.cmwatch.mobile.ui.wordFade
import it.pixelbox.cmwatch.rules.LivePanel
import it.pixelbox.cmwatch.rules.Pensiero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-parole-pensiero-25-12: come entra la parola nuova e che cosa sente il lettore di schermo. Paparazzi fa solo da motore dei
 * fotogrammi, come in ChatScrollTest: nessuna immagine di riferimento.
 */
class ParolaPensieroTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java))

    private fun play(content: @Composable () -> Unit) = paparazzi.gif(ComposeView(paparazzi.context).apply { setContent(content) }, end = 1000, fps = 60)

    /** Le opacità viste, fotogramma per fotogramma, prima e dopo il cambio della parola. */
    private fun fades(still: Boolean): Pair<List<Float>, List<Float>> {
        val before = mutableListOf<Float>(); val after = mutableListOf<Float>()
        play {
            CmPhoneTheme(still = still) {
                var word by remember { mutableStateOf("rimuginando…") }
                val a = wordFade(word).value
                (if (word == "rimuginando…") before else after) += a
                LaunchedEffect(Unit) { repeat(10) { withFrameNanos {} }; word = "impastando…" }
            }
        }
        return before to after
    }

    @Test fun theNewWordFadesInAndTheFirstIsThere() {
        val (before, after) = fades(still = false)
        assertTrue("la prima parola in dissolvenza: $before", before.isNotEmpty() && before.all { it == 1f })
        assertEquals("la parola nuova parte piena", 0f, after.first())
        assertTrue("nessun passaggio: $after", after.any { it > 0f && it < 1f })
        assertEquals("la parola nuova non arriva piena", 1f, after.last())
    }

    @Test fun withoutAnimationsTheWordJustChanges() {
        val (_, after) = fades(still = true)
        assertTrue("si muove con le animazioni spente: $after", after.isNotEmpty() && after.all { it == 1f })
    }

    private fun texts(n: SemanticsNode): List<String> =
        n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.children.flatMap(::texts)

    /** Tutto quello che il lettore di schermo può dire di una schermata. */
    private fun heard(content: @Composable () -> Unit): List<String> {
        var out = emptyList<String>()
        play {
            val view = LocalView.current
            CmPhoneTheme(still = true) { content() }
            LaunchedEffect(Unit) { repeat(20) { withFrameNanos {} }; out = texts((view as RootForTest).semanticsOwner.unmergedRootSemanticsNode) }
        }
        return out
    }
    private fun noWord(said: List<String>) = said.forEach { x -> assertTrue("si sente la parola: $x", Pensiero.PAROLE.none { "$it…" in x }) }

    @Test fun inTheChatTheScreenReaderHearsThinking() {
        val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
        val s = st.sessions.first { it.question == null }.copy(tool = null, toolNote = null, turnStarted = st.ts - 36)
        val said = heard { SessionSheet(s, st.ts, emptyList(), 120, SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})) }
        assertTrue("$said", "36 s · sto pensando" in said)
        noWord(said)
    }

    @Test fun inTheLivePanelTheScreenReaderHearsThinking() {
        val rows = listOf(LivePanel.Row("blog", LivePanel.Kind.WORKING, null, 2, null, 1000L))
        val said = heard { LivePill(null, speaking = false, paused = false, noHeadset = false, onlyBlocking = false, onPause = {}, onFilter = {}, onStop = {}, rows = rows, startOpen = true, now = 1163L) }
        assertTrue("$said", "sto pensando" in said && "blog" in said)
        noWord(said)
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
