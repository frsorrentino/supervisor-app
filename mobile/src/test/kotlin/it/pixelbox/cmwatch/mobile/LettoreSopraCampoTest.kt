package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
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
import it.pixelbox.cmwatch.mobile.ui.LocalReadingOverlay
import it.pixelbox.cmwatch.mobile.ui.MasterSheetHead
import it.pixelbox.cmwatch.mobile.ui.ReadingOverlay
import it.pixelbox.cmwatch.mobile.ui.ReadingOverlayHost
import it.pixelbox.cmwatch.mobile.ui.ReadingPill
import it.pixelbox.cmwatch.mobile.ui.SessionSheet
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import it.pixelbox.cmwatch.rules.ChatFeed
import it.pixelbox.cmwatch.rules.MasterHome
import it.pixelbox.cmwatch.rules.MasterSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-player-sopra-campo-30-11 (Franz 30/11 14:43, schermata della 0.2.2498: il lettore della voce copriva il campo «Scrivi alla master»;
 * 14:56, «Sopra il campo»): col foglio della master aperto, a metà e intero, il lettore sta subito sopra il campo, a 12 dp da lui, dentro il
 * foglio e largo quanto il campo, e non lo copre. Prima il piede del foglio, che rientra di 8 dp dai lati dello schermo, sembrava all'host una
 * pagina a metà scorrimento: il lettore restava fermo in fondo allo schermo, sopra il campo. Qui il foglio vero con l'host del controller
 * sopra, come nell'app; Paparazzi fa da motore dei fotogrammi (come in ChatReadingHoldTest): il posto si misura dopo il primo disegno, l'host
 * lo legge al fotogramma dopo e ci scivola in 220 ms.
 */
class LettoreSopraCampoTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (360 * 2.75).toInt(), screenHeight = (780 * 2.75).toInt()),
        theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})
    private val master = st.sessions.first { it.state == SessionState.IDLE }.copy(name = "master", question = null, suggestion = null)
    private val entries = listOf(
        TranscriptEntry("u1.0", "user", text = "Mi serve un caricatore nuovo per lo Yoga?", at = st.ts - 600, origin = "phone"),
        TranscriptEntry(
            "a1.0", "assistant",
            text = "Il powerbank Baseus Blade H1 dà allo Yoga i 65 W pieni e circa l'80 % di una ricarica.\n\nEsito: per ora nessun caricatore nuovo",
            at = st.ts - 560,
        ),
    )

    private class Seen { var pill: Rect? = null; var field: Rect? = null; var dp = 1f }

    @Test fun halfSheet() = check(MasterSheet.Stop.HALF)
    @Test fun fullSheet() = check(MasterSheet.Stop.FULL)

    private fun check(stop: MasterSheet.Stop) {
        val r = run(stop)
        val pill = r.pill
        val field = r.field
        assertTrue("il lettore non si vede", pill != null)
        assertTrue("il campo non si vede", field != null)
        pill!!
        field!!
        val gap = field.top - pill.bottom
        assertTrue("il lettore copre il campo: fondo del lettore ${pill.bottom}, cima del campo ${field.top}", gap >= -0.5f)
        assertEquals("fra lettore e campo ${gap / r.dp} dp", MasterSheet.READER_GAP_DP * r.dp, gap, 2f)
        assertEquals("a sinistra il lettore non è allineato al campo", field.left, pill.left, 1.5f)
        assertEquals("a destra il lettore non è allineato al campo", field.right, pill.right, 1.5f)
    }

    private fun run(stop: MasterSheet.Stop): Seen {
        val seen = Seen()
        val o = ReadingOverlay().apply {
            source = "master"
            bar = {
                Box(Modifier.testTag("lettore")) {
                    ReadingPill(
                        "master", "Quel powerbank è il Baseus Blade H1: dà allo Yoga i 65 W pieni.", onOpen = null, onStop = {},
                        rate = 1f, onRate = {}, voice = null, onVoice = null, blocks = 3, block = 0, onSeek = {},
                    )
                }
            }
        }
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme {
                    // Come in MainActivity: il foglio dentro il CompositionLocal della lettura, l'host fuori, sopra tutto.
                    Box(Modifier.fillMaxSize()) {
                        CompositionLocalProvider(LocalReadingOverlay provides o) {
                            SessionSheet(
                                master, st.ts, emptyList(), 120, none, grid = true, canAttach = true,
                                home = { _, _ -> }, homeOpen = false, sheetAt = stop,
                                dock = { MasterSheetHead(master, MasterHome.hero(entries, master), {}, closed = false) },
                                feed = ChatFeed.merge(entries, emptyList()),
                            )
                        }
                        ReadingOverlayHost(o)
                    }
                }
                LaunchedEffect(Unit) {
                    // Un secondo: il foglio fermo, il posto misurato, il lettore arrivato.
                    repeat(60) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    val tree = (root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode
                    seen.dp = root.resources.displayMetrics.density
                    seen.pill = find(tree) { n -> n.config.getOrNull(SemanticsProperties.TestTag) == "lettore" }?.boundsInRoot
                    seen.field = find(tree) { n -> SemanticsProperties.EditableText in n.config }?.boundsInRoot
                }
            }
        }
        paparazzi.gif(view, end = 1_500, fps = 60)
        return seen
    }

    private fun find(n: SemanticsNode, p: (SemanticsNode) -> Boolean): SemanticsNode? =
        if (p(n)) n else n.children.firstNotNullOfOrNull { find(it, p) }

    // Fotogrammi buttati, come in ChatReadingHoldTest.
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
