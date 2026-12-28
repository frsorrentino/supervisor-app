package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.BottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.wakeWhenStill
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * app-lancia-tocchi-28-12 (Franz, 28/12 19:32: «dall'app il tap sulla stella non produce alcuna modifica»). Alzato con uno scatto, il foglio
 * cambia misura mentre si muove (fa posto alla barra di stato): Compose segna un'animazione che poi nessuno chiude, e da lì ogni tocco vale
 * come «ferma il foglio». Il gesto vero, col foglio di Material e [wakeWhenStill].
 */
@OptIn(ExperimentalMaterial3Api::class)
class FoglioToccabileTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java),
    )

    private class Seen { var taps = 0; var value: SheetValue? = null; var running: Boolean? = null; var y = Float.NaN; var top = 0f }

    private fun raiseAndTap(guard: Boolean): Seen {
        val seen = Seen()
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme(still = true) {
                    val state: SheetState = rememberModalBottomSheetState()
                    var sheet = 0
                    Box(Modifier.fillMaxSize()) {
                        BottomSheet(
                            modifier = (if (guard) Modifier.wakeWhenStill(state) else Modifier).onSizeChanged { sheet = it.height }, state = state, onDismissRequest = {},
                            // Lo spazio della barra di stato, che nel foglio vero arriva mentre sale.
                            contentWindowInsets = { WindowInsets(0, if ((runCatching { state.requireOffset() }.getOrNull() ?: 9999f) < 500f) 120 else 0, 0, 0) },
                            // Senza onda al tocco: su un riquadro così grande layoutlib ci mette minuti.
                        ) { Box(Modifier.fillMaxWidth().height(640.dp).clickable(interactionSource = null, indication = null) { seen.taps++ }) }
                    }
                    LaunchedEffect(Unit) {
                        repeat(3) { withFrameNanos {} }
                        state.partialExpand()
                        repeat(5) { withFrameNanos {} }
                        val root = view.getChildAt(0)
                        val t0 = SystemClock.uptimeMillis()
                        val x = root.width / 2f; val from = root.height * .8f
                        send(root, t0, 0, MotionEvent.ACTION_DOWN, x, from)
                        for (i in 1..8) { withFrameNanos {}; send(root, t0, i * 16L, MotionEvent.ACTION_MOVE, x, from - i * 70f) }
                        send(root, t0, 8 * 16L + 1, MotionEvent.ACTION_UP, x, from - 8 * 70f)
                        repeat(120) { withFrameNanos {} }
                        seen.value = state.currentValue; seen.running = state.isAnimationRunning; seen.y = state.requireOffset()
                        seen.top = (root.height - sheet).toFloat()
                        val t1 = SystemClock.uptimeMillis()
                        send(root, t1, 0, MotionEvent.ACTION_DOWN, x, root.height * .6f); withFrameNanos {}
                        send(root, t1, 40, MotionEvent.ACTION_UP, x, root.height * .6f); repeat(4) { withFrameNanos {} }
                    }
                }
            }
        }
        paparazzi.gif(view, end = 4000, fps = 60)
        return seen
    }

    @Test fun aSheetRaisedWithAFlingStillTakesTaps() {
        val s = raiseAndTap(guard = true)
        assertEquals("il foglio è salito", SheetValue.Expanded, s.value)
        assertEquals("in cima, non un po' sotto", s.top, s.y, 1f)
        assertEquals("y=${s.y}: animazione chiusa", false, s.running)
        assertEquals("tocchi arrivati", 1, s.taps)
    }

    /** Il guasto c'è davvero in Compose: quando questa cade, un aggiornamento l'ha corretto e [wakeWhenStill] si può togliere. */
    @Test fun withoutTheGuardComposeEatsTheTap() {
        val s = raiseAndTap(guard = false)
        assertEquals("y=${s.y}: animazione mai chiusa", true, s.running)
        assertEquals("tocchi arrivati", 0, s.taps)
    }

    private fun send(v: View, t0: Long, dt: Long, action: Int, x: Float, y: Float) { v.dispatchTouchEvent(MotionEvent.obtain(t0, t0 + dt, action, x, y, 0)) }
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
