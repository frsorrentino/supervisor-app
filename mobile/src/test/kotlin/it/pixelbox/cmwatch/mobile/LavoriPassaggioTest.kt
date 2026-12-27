package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.mobile.ui.Passaggio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Il passaggio della griglia dei lavori (app-lavori-aspetto-27-12): parte da zero, finisce da solo nel suo tempo, un tocco lo porta alla fine,
 * e col moto ridotto è già finito. Paparazzi fa da motore dei fotogrammi, come in ChatScrollTest.
 */
class LavoriPassaggioTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, snapshotHandler = silent(SnapshotHandler::class.java))

    private fun frames(body: suspend (Passaggio) -> Unit) {
        var ended = false
        val view = ComposeView(paparazzi.context).apply {
            setContent {
                val scope = rememberCoroutineScope()
                val motion = remember { Passaggio(scope) }
                LaunchedEffect(Unit) { withFrameNanos {}; body(motion); ended = true }
                Box(Modifier.fillMaxSize())
            }
        }
        paparazzi.gif(view, end = 2500, fps = 60)
        assertTrue("la prova non è arrivata in fondo", ended)
    }

    @Test fun opensFromZeroAndEndsByItself() = frames { m ->
        assertEquals(1f, m.open("a", "a"), 0f)
        m.start("b", still = false)
        assertEquals("l'area che si apre parte chiusa", 0f, m.open("a", "a"), 0f)
        assertEquals("quella di prima parte aperta", 1f, m.open("b", "a"), 0f)
        val start = withFrameNanos { it }
        val seen = mutableListOf<Float>()
        var end = start
        while (m.moving) { end = withFrameNanos { it }; seen += m.open("a", "a") }
        assertTrue("va solo avanti: $seen", seen == seen.sorted() && seen.any { it > 0f && it < 1f })
        assertEquals(Passaggio.END, (end - start) / 1e6f, 60f)
        assertEquals(1f, m.open("a", "a"), 0f); assertEquals(0f, m.open("b", "a"), 0f)
    }

    @Test fun aTouchTakesItToTheEnd() = frames { m ->
        assertFalse("fermo, il tocco è per chi sta sotto", m.skip())
        m.start(null, still = false)
        repeat(4) { withFrameNanos {} }
        assertTrue(m.moving)
        assertTrue(m.skip())
        assertFalse(m.moving)
        repeat(4) { withFrameNanos {} }
        assertEquals("non riparte", 1f, m.open("a", "a"), 0f)
    }

    @Test fun reducedMotionIsImmediate() = frames { m ->
        m.start("b", still = true)
        assertFalse(m.moving)
        assertEquals(1f, m.open("a", "a"), 0f)
    }

    /** Le fermate una dopo l'altra, 16 ms a passo; dalla tredicesima insieme. */
    @Test fun stopsLeaveOneAfterTheOther() = frames { m ->
        m.start(null, still = false)
        while (m.ms < 100f) withFrameNanos {}
        val l = (0..20).map { m.open("a", "a", it) }
        assertTrue("$l", l.take(7).zipWithNext().all { (a, b) -> a > b } && l[12] == l[20])
        while (m.moving) withFrameNanos {}
        assertTrue((0..20).all { m.open("a", "a", it) == 1f })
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
