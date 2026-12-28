package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import com.android.resources.Density
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.mobile.ui.*
import it.pixelbox.cmwatch.rules.Lavori
import it.pixelbox.cmwatch.rules.Summary
import it.pixelbox.cmwatch.transport.DemoText
import it.pixelbox.cmwatch.transport.DemoWorks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneId

/**
 * app-lavori-insieme-28-12: dove porta un tocco nella pagina «Lavori», e la prova chiesta prima di togliere «Per te» da lì: ogni sua voce si
 * vede nella home. Paparazzi fa da motore dei fotogrammi, come in LavoriToccoTest; i testi e i posti si leggono dall'albero semantico.
 */
class LavoriInsiemeTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java))
    private val st = ContractJson.decodeState(DemoText.dress(File("../contract/state-1-question.json").readText()))
    private val all = DemoWorks.worksAll(st.ts, emptySet(), "a")

    private class Screen(val view: ComposeView) {
        private fun nodes(n: SemanticsNode = (view.getChildAt(0) as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { nodes(it) }
        fun texts(): List<String> = nodes().flatMap { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        private fun at(tag: String): Rect? = nodes().firstOrNull { it.config.getOrNull(SemanticsProperties.TestTag) == tag }?.boundsInRoot
        fun has(tag: String) = at(tag) != null
        fun tap(tag: String) {
            val r = at(tag) ?: throw AssertionError("manca $tag")
            val t = SystemClock.uptimeMillis()
            for ((k, a) in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).withIndex()) MotionEvent.obtain(t, t + k * 20, a, r.center.x, r.center.y, 0).let { view.dispatchTouchEvent(it); it.recycle() }
        }
    }
    /** Uno schermo alto quanto serve, un punto per dp: si vede tutto senza scorrere, e i fotogrammi non li guarda nessuno. */
    private fun see(content: @Composable () -> Unit, body: suspend Screen.() -> Unit) {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = 393, screenHeight = 4000, density = Density.MEDIUM, xdpi = 160, ydpi = 160))
        var ended = false
        // Un'asserzione rossa qui dentro muore con la coroutine: si tiene e si rilancia fuori.
        var wrong: Throwable? = null
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme(still = true) { Box { content() } }
                LaunchedEffect(Unit) { frames(5); try { Screen(view).body() } catch (e: AssertionError) { wrong = e }; ended = true }
            }
        }
        paparazzi.gif(view, end = 1200, fps = 30)
        wrong?.let { throw it }
        assertTrue("la prova non è arrivata in fondo", ended)
    }
    private suspend fun frames(n: Int) = repeat(n) { withFrameNanos {} }

    @Test fun aTapOpensTheSessionOrStaysOnThePage() {
        val went = mutableListOf<LavoriHost.Go>()
        lateinit var host: LavoriHost
        // La sessione dei lavori che lo stato non elenca più: i suoi lavori si aprono qui dentro.
        val without = st.copy(sessions = st.sessions.filter { it.name != "blog" })
        see({
            host = remember {
                LavoriHost(CoroutineScope(Dispatchers.Unconfined)).apply {
                    allOn = true; on = true; go = { went += it }
                    readAll = { ContractJson.json.encodeToString(WorksAll.serializer(), all) }
                    readWorks = { n -> ContractJson.json.encodeToString(WorksPage.serializer(), DemoWorks.works(n, st.ts, emptySet())) }
                }
            }
            LavoriPage(host, without, st.ts, LavoriHeader.BAR, {}, {}, {}, {}) { _, part -> androidx.compose.material3.Text("prima:$part") }
        }) {
            assertFalse("la pagina di prima non c'è più", texts().any { it.startsWith("prima:") })
            tap("insieme-storefront"); frames(3)
            assertEquals(listOf<LavoriHost.Go>(LavoriHost.Go.Session("storefront")), went)
            assertEquals("la sessione si apre su «Lavori»", "storefront", host.asked)
            tap("insieme-ieri"); frames(3)
            assertTrue("«Ieri» apre i giorni prima", "prima:DAYS" in texts())
            host.sub = null; frames(3)
            if (!has("ferma-blog") && !has("insieme-blog")) { tap("insieme-altre"); frames(3) }
            tap(if (has("insieme-blog")) "insieme-blog" else "ferma-blog"); frames(3)
            assertEquals(LavoriHost.Sub.Session("blog", "blog"), host.sub)
            assertEquals("una sessione che non c'è più non si apre", 1, went.size)
            assertTrue("i suoi lavori", has("lavori-aree"))
        }
    }

    @Test fun anOlderPcKeepsThePageOfBefore() = see({
        LavoriPage(remember { LavoriHost(CoroutineScope(Dispatchers.Unconfined)) }, st, st.ts, LavoriHeader.BAR, {}, {}, {}, {}) { h, part -> androidx.compose.material3.Text("prima:$part:$h") }
    }) { assertTrue("prima:ALL:BAR" in texts()) }

    // ---- «Per te» nella home
    private val agenda = AgendaPage(listOf(
        AgendaRow("aperto", "personale", "franz", "Rinnovare il dominio della vetrina", "pannello del dominio"),
        AgendaRow("aperto", "agenzia", "claude", "Spostare le immagini del catalogo", "cartella delle immagini"),
    ), owner = "franz")
    private val ok = Approval("ledger-release-14", "Release 1.4 di ledger-api", "tag v1.4 e push", "github.com/example/ledger-api", requestedAt = st.ts - 600)
    /** Fermi finché Franz non fa qualcosa: uno di una sessione aperta, uno di una che non c'è. */
    private fun stopped(task: String, session: String, why: String) = Commitment(task = task, title = task, session = session, state = "running", waits = CommitmentWaits("franz", "person"), paused = CommitmentPause(why, st.ts - 900))
    private val mine = listOf(stopped("gift-cards-prova", "storefront", "Provare le carte regalo"), stopped("dominio-nome", "vecchia-vetrina", "Scegliere il nome del dominio"))
    private fun forYou(s: State) = Lavori.forYou(s, agenda, s.ts, Instant.ofEpochSecond(s.ts).atZone(ZoneId.systemDefault()).toLocalDate())
    @Composable private fun home(s: State, card: String?) = SummaryList(
        Summary.build(s, emptyList(), emptyList(), s.ts, ZoneId.systemDefault(), emptySet()), {}, { _, _ -> }, { _, _ -> }, {}, {}, now = s.ts, foryou = forYou(s), menuState = s, kpiState = s.copy(homeOrder = homeAllOpen),
        folds = remember { HomeFolds(card).apply { state("later", true) } }, startOpen = setOf("sessions", "suggestions", "lavori"), initiallyOpen = card,
    )
    private fun title(r: Lavori.ForYou) = Lavori.shortTitle(r.title, r.agenda?.short ?: r.commitment?.short)

    @Test fun everyVoiceOfForYouIsInTheHome() {
        val s = st.copy(approvals = st.approvals.orEmpty() + ok, commitments = st.commitments.orEmpty() + mine)
        val fy = forYou(s)
        assertTrue("servono voci di ogni tipo: $fy", fy.ok.isNotEmpty() && fy.outside.any { it.commitment?.session == "storefront" } && fy.outside.any { it.commitment?.session == "vecchia-vetrina" } && fy.outside.any { it.agenda != null } && fy.claude.isNotEmpty())
        var seen = emptyList<String>()
        see({ home(s, "storefront") }) { seen = texts() }
        val missing = (fy.ok + fy.outside + fy.claude).filter { r -> seen.none { title(r) in it } }
        assertEquals("voci di «Per te» che la home non mostra", emptyList<String>(), missing.map(::title))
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
