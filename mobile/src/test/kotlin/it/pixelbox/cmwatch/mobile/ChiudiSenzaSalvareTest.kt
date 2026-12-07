package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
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
import it.pixelbox.cmwatch.mobile.ui.MenuPanel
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
                    Box(Modifier.fillMaxSize().background(V3.Bg)) {
                        MenuPanel(onDismiss = {}, entries = sessionMenuEntries(s, items, acts), bottom = { close -> SessionMenuHolds(s, items, acts, close) }) {
                            Text(s.name, modifier = Modifier.weight(1f))
                        }
                    }
                }
                LaunchedEffect(Unit) {
                    repeat(30) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    fun tree() = (root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode
                    fun at(text: String) = find(tree()) { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text.contains(text) } == true }?.boundsInRoot?.center
                    suspend fun press(text: String, ms: Long): Boolean {
                        val c = at(text) ?: return false
                        val t = SystemClock.uptimeMillis()
                        root.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, c.x, c.y, 0))
                        do withFrameNanos {} while (SystemClock.uptimeMillis() - t < ms)
                        val u = SystemClock.uptimeMillis()
                        root.dispatchTouchEvent(MotionEvent.obtain(t, u, MotionEvent.ACTION_UP, c.x, c.y, 0))
                        return true
                    }
                    suspend fun settle(n: Int) = repeat(n) { withFrameNanos {} }

                    press("senza salvare", 60)
                    settle(150)
                    log += "tocco breve: $calls"
                    press("senza salvare", 1_600)
                    var k = 0
                    while (calls.isEmpty() && k++ < 400) withFrameNanos {}
                    log += "tenuto: $calls"
                    settle(150)
                    val there = press("Salva e chiudi", 60)
                    settle(60)
                    log += if (there) "salva e chiudi: $calls" else "salva e chiudi: assente"
                }
            }
        }
        paparazzi.gif(view, end = 12_000, fps = 60)

        assertEquals(
            "tocco breve: [] · tenuto: [senza] · salva e chiudi: [senza, salva]",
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
