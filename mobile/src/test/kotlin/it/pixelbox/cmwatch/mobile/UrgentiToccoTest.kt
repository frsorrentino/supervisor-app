package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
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
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.PerTeGroupsBody
import it.pixelbox.cmwatch.rules.PerTe
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** app-schede-urgenti-28-12: coi tocchi veri, «Approva» risponde alla sua scheda e «Dettagli» la apre; nessuno dei due fa anche l'altro. */
class UrgentiToccoTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 2300), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val d = UrgentiDemo

    @Test fun approveAnswersAndDetailsOpen() {
        val calls = mutableListOf<String>()
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme(still = true) {
                    PerTeGroupsBody(PerTe.groupsOf(d.items(d.falla, d.fermo)), d.NOW, emptySet(), null, {}, onOpen = { v -> calls += "apri ${v.key}" }, onMain = { v, _ -> calls += "risponde ${v.key}" })
                }
                LaunchedEffect(Unit) {
                    repeat(10) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    for (t in listOf("urgente-falla-tasto", "urgente-falla-dettagli", "urgente-fermo-tasto")) {
                        val n = all((root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode).single { it.config.getOrNull(SemanticsProperties.TestTag) == t }
                        calls += texts(n)
                        tap(root, n.boundsInRoot.center.x, n.boundsInRoot.center.y); repeat(6) { withFrameNanos {} }
                    }
                }
            }
        }
        paparazzi.gif(view, end = 1000, fps = 60)
        assertEquals(listOf("Approva", "risponde falla", "Dettagli", "apri falla", "Approva", "risponde fermo"), calls)
    }

    private fun texts(n: SemanticsNode): String = all(n).flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.joinToString(" ") { it.text }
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
