package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.SessionMenuActions
import it.pixelbox.cmwatch.mobile.ui.SessionMenuHolds
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.mobile.ui.sessionMenuEntries
import it.pixelbox.cmwatch.rules.SessionMenu
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-chiudi-senza-salvare-07-12 (Franz 07/12 12:16): «chiudi senza salvare, più di salva e chiudi, dovrebbe avere il tieni premuto per
 * confermare, perché è un'azione che potenzialmente fa perdere dati, salva e chiudi no». Il menu ⋮ di ledger-api, dove il salvataggio c'è.
 * Un tocco breve su «… senza salvare» non chiude niente; tenuto premuto oltre il tempo del tasto, chiude senza salvare; «Salva e chiudi» è
 * una voce e chiude salvando al tocco. Paparazzi fa da motore dei fotogrammi, come in AvvisiSceltaFeedbackTest.
 *
 * Il menu vero (MenuPanel) è un Popup, un'altra finestra che i tocchi mandati alla vista non raggiungono: le voci si leggono come dati
 * (sessionMenuEntries) e si toccano chiamando la loro azione; i tasti da tenere premuto (SessionMenuHolds) si disegnano qui e si toccano
 * e si tengono davvero. Il tasto conta il tempo vero (SystemClock), quindi mentre si tiene un fotogramma ogni 16 ms.
 */
class ChiudiSenzaSalvareTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )

    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())

    @Test fun closeWithoutSavingNeedsTheHoldAndSaveAndCloseIsATap() {
        val calls = mutableListOf<String>()
        val log = mutableListOf<String>()
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme(still = true) {
                    val s = st.sessions.first { x -> x.name == "ledger-api" }
                    val items = SessionMenu.entries(s, st, canExit = true)
                    val acts = SessionMenuActions(follow = {}, restartClean = {}, exit = { calls += "salva" }, exitNoSave = { calls += "senza" })
                    val entries = sessionMenuEntries(s, items, acts)
                    LaunchedEffect(Unit) {
                        log += "voci: " + entries.filter { e -> e.title.contains("chiudi", ignoreCase = true) }.joinToString { e -> e.title }
                        entries.firstOrNull { e -> e.title == "Salva e chiudi" }?.onClick?.invoke()
                        log += "tocco su Salva e chiudi: $calls"
                        calls.clear()
                    }
                    Box(Modifier.fillMaxSize().background(V3.Bg)) { Column { SessionMenuHolds(s, items, acts) {} } }
                }
                LaunchedEffect(Unit) {
                    repeat(30) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    fun tree() = (root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode
                    fun at(text: String) = find(tree()) { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text.contains(text) } == true }?.boundsInRoot?.center
                    suspend fun frames(ms: Long, until: () -> Boolean = { false }) {
                        val t = SystemClock.uptimeMillis()
                        while (SystemClock.uptimeMillis() - t < ms && !until()) { withFrameNanos {}; Thread.sleep(16) }
                    }
                    suspend fun press(text: String, ms: Long): Boolean {
                        val c = at(text) ?: return false
                        val t = SystemClock.uptimeMillis()
                        root.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, c.x, c.y, 0))
                        frames(ms)
                        root.dispatchTouchEvent(MotionEvent.obtain(t, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, c.x, c.y, 0))
                        return true
                    }

                    val short = press("senza salvare", 60)
                    frames(1_500)
                    log += if (short) "tocco breve: $calls" else "tasto senza salvare: assente"
                    if (press("senza salvare", 1_600)) {
                        frames(2_500) { calls.isNotEmpty() }
                        log += "tenuto: $calls"
                    }
                }
            }
        }
        paparazzi.gif(view, end = 20_000, fps = 60)

        assertEquals(
            "voci: Salva e chiudi · tocco su Salva e chiudi: [salva] · tocco breve: [] · tenuto: [senza]",
            log.joinToString(" · "),
        )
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
