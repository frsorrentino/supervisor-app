package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.EntrataRun
import it.pixelbox.cmwatch.mobile.ui.LocalComparsa
import it.pixelbox.cmwatch.mobile.ui.Odometro
import it.pixelbox.cmwatch.mobile.ui.entrata
import it.pixelbox.cmwatch.mobile.ui.entrataBlock
import it.pixelbox.cmwatch.mobile.ui.rememberRiempimento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * app-barre-odometer-04-12 (Franz 04/12 08:11 sulla 0.2.2578, «non vedo animazioni, tutte le barre sono ferme. Anche i numeri»): alla
 * prima home la barra e il numero del tabellone correvano appena composti, mentre il loro blocco entrava ancora trasparente e sfocato;
 * a blocco visibile erano già fermi. Partono quando l'entrata è finita: allora, a metà corsa, si leggono valori intermedi. Paparazzi fa
 * da motore dei fotogrammi (60 al secondo), con la corsa d'entrata vera della home.
 */
class ComparsaFrameTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )

    private class Frame(val fade: Float, val bar: Float, val width: Int)

    @Test fun barAndNumberRunWhenTheBlockIsVisible() {
        val run = EntrataRun()
        val frames = mutableListOf<Frame>()
        var digit = 0
        var width = 0
        val view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme {
                    CompositionLocalProvider(LocalComparsa provides run) {
                        val b = entrataBlock(run)
                        val fill = rememberRiempimento(75f)
                        Column(Modifier.entrata(b)) {
                            // Un numero di una cifra sola per misurare quanto è larga una colonna; il 75 ne apre una seconda alla comparsa.
                            Box(Modifier.onPlaced { digit = it.size.width }) { Odometro(5, TextStyle(fontSize = 38.sp, lineHeight = 40.sp), Color.White) {} }
                            Box(Modifier.onPlaced { width = it.size.width }) { Odometro(75, TextStyle(fontSize = 38.sp, lineHeight = 40.sp), Color.White) {} }
                        }
                        LaunchedEffect(Unit) {
                            withFrameNanos { }
                            withFrameNanos { }
                            run.order.close()
                            while (true) withFrameNanos { frames += Frame(b!!.fade.value, fill.value, width) }
                        }
                    }
                }
            }
        }
        paparazzi.gif(view, end = 2500, fps = 60)

        assertTrue("fotogrammi: ${frames.size}", frames.size > 100)
        assertTrue("una colonna: $digit", digit > 0)
        val hidden = frames.filter { it.fade < 0.9f }
        assertTrue("il blocco entra: ${hidden.size} fotogrammi", hidden.isNotEmpty())
        assertTrue("la barra corre dietro il blocco ancora trasparente: ${hidden.map { it.bar }}", hidden.all { it.bar == 0f })
        assertTrue("il numero si apre dietro il blocco ancora trasparente: ${hidden.map { it.width }}", hidden.all { it.width == digit })
        val shown = frames.filter { it.fade >= 0.99f }
        assertTrue("a blocco visibile la barra non è mai a metà: ${shown.map { it.bar }}", shown.any { it.bar > 10f && it.bar < 65f })
        assertTrue("a blocco visibile il numero non si apre mai: ${shown.map { it.width }}", shown.any { it.width > digit && it.width < 2 * digit })
        assertEquals(75f, frames.last().bar, 0.5f)
        assertEquals(2 * digit, frames.last().width)
    }

    // Fotogrammi buttati, come in ChatScrollTest: un `SnapshotHandler` scritto qui nominerebbe `BufferedImage`.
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
