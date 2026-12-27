package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.ComposeView
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import com.android.resources.Density
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.LavoriAreeView
import it.pixelbox.cmwatch.mobile.ui.LocalShadeScroll
import it.pixelbox.cmwatch.mobile.ui.ShadeScroll
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * I tocchi sulla griglia dei lavori (app-lavori-aspetto-27-12): la copertina chiusa apre l'area, un tocco durante il movimento lo porta alla fine
 * e non fa altro, la copertina aperta apre il file; aprendo un'area in basso la pagina la porta in vista, chiudendola si torna dov'eri.
 * Paparazzi fa da motore dei fotogrammi, come in ChatScrollTest.
 */
class LavoriToccoTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, snapshotHandler = silent(SnapshotHandler::class.java))

    /** Quattro aree con un'immagine, due per riga: niente lavoro in corso né coda, così la griglia comincia sotto il totale. */
    private val names = listOf("Uno", "Due", "Tre", "Quattro")
    private val page = WorksPage(
        at = 1_799_000_000, session = "s", counts = WorkCounts(done = 24, waiting = 4),
        areas = names.map { WorkArea(it, done = 6, waiting = 1) },
        works = names.flatMap { n -> (1..6).map { Work("$n$it", short = "$n $it", area = n, state = "done", at = 1_798_000_000L + it, files = listOf(WorkFile("$n-f$it", "image"))) } + Work("$n-w", short = "attende", area = n, state = "waiting") },
    )
    private val opened = mutableListOf<String>()

    /** Un punto per dp: i fotogrammi di uno schermo vero sono lentissimi, e qui nessuno li guarda. */
    private fun touches(height: Int, ms: Long, body: suspend (tap: (Float, Float) -> Unit, scroll: () -> Int) -> Unit) {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(screenWidth = 393, screenHeight = height, density = Density.MEDIUM, xdpi = 160, ydpi = 160))
        var ended = false
        // Un'asserzione rossa qui dentro muore con la coroutine: si tiene e si rilancia fuori.
        var wrong: Throwable? = null
        lateinit var view: View
        fun tap(x: Float, y: Float) {
            val t = SystemClock.uptimeMillis()
            for ((k, a) in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).withIndex()) MotionEvent.obtain(t, t + k * 20, a, x, y, 0).let { view.dispatchTouchEvent(it); it.recycle() }
        }
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme {
                    val scroll = rememberScrollState()
                    val shade = remember { ShadeScroll(scroll) }
                    LaunchedEffect(Unit) { repeat(5) { withFrameNanos {} }; try { body(::tap) { scroll.value } } catch (e: AssertionError) { wrong = e }; ended = true }
                    CompositionLocalProvider(LocalShadeScroll provides shade) {
                        Column(Modifier.fillMaxSize().onPlaced { shade.view = it }.verticalScroll(scroll)) { LavoriAreeView(page, page.at, onFile = { opened += it }) }
                    }
                }
            }
        }
        paparazzi.gif(view, end = ms, fps = 60)
        wrong?.let { throw it }
        assertTrue("la prova non è arrivata in fondo", ended)
    }
    private suspend fun frames(n: Int) = repeat(n) { withFrameNanos {} }

    @Test fun aTouchDuringTheMovementOnlyEndsIt() = touches(900, 1500) { tap, _ ->
        tap(60f, 80f); frames(4)
        assertEquals("chiusa, la copertina apre l'area e non il file", emptyList<String>(), opened)
        // La copertina sta scendendo sotto la prima fila, che ora è «Due, Tre»: qui è a metà strada.
        tap(60f, 140f); frames(4)
        assertEquals("il tocco a metà del movimento non apre il file", emptyList<String>(), opened)
        tap(60f, 240f); frames(4)
        assertEquals("finito, la copertina apre l'ultima immagine", listOf("Uno-f6"), opened)
    }

    @Test fun anAreaBelowIsBroughtIntoViewAndBack() = touches(420, 2600) { tap, scroll ->
        assertEquals(0, scroll())
        tap(60f, 220f); frames(60)
        val at = scroll()
        assertTrue("l'area aperta in basso viene in vista: $at", at > 0)
        // In cima c'è la sua copertina, a 8 dp dal bordo: il tocco apre il suo file.
        tap(200f, 60f); frames(4)
        assertEquals(listOf("Tre-f6"), opened)
        // Sotto la copertina, il nome la richiude.
        tap(60f, 8f + 393f * 160 / 384 + 20f); frames(60)
        assertEquals("chiudendola si torna dov'eri", 0, scroll())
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
