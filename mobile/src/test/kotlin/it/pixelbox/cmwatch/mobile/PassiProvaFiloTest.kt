package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ProofStep
import it.pixelbox.cmwatch.contract.ProofSteps
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.KSection
import it.pixelbox.cmwatch.mobile.ui.KSections
import it.pixelbox.cmwatch.mobile.ui.KStepBar
import it.pixelbox.cmwatch.mobile.ui.KTaskLine
import it.pixelbox.cmwatch.mobile.ui.V3
import org.junit.Rule
import org.junit.Test

/**
 * app-pulsanti-ci-prova-30-11, variante B «Il filo» a tre punti (Franz 01/12: «va bene b ma aggiungerei un punto precedente anche se
 * sarà sempre già fatto, 3 punti sono più chiari di 2»): le tappe della prova sotto il compito come tre pallini su una linea, coi nomi
 * sotto. Ogni scheda è larga come la colonna del testo della scheda aperta a 360 dp, dopo il binario da 52 dp: in cima la sezione «Ora»
 * di Franz (Fatto, Build verde, Da provare tu, il compito «in verifica» in grigio), sotto gli altri stati: build in corso, build rossa,
 * provata e va, provata e non va, i test della sessione falliti. Col testo normale e grande, e di giorno.
 */
abstract class PassiProvaFiloShots(scale: Float) {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (360 * 2.75).toInt(), screenHeight = (960 * 2.75).toInt(), fontScale = scale), theme = "android:Theme.Material.NoActionBar")

    private fun steps(vararg s: Pair<String, String>) = ProofSteps("icona-piena", s.map { (k, st) -> ProofStep(k, k, st) })

    private val stati = listOf(
        steps("ci" to "run", "proof" to "todo"),
        steps("ci" to "ko", "proof" to "todo"),
        steps("ci" to "ok", "proof" to "ok"),
        steps("ci" to "ok", "proof" to "ko"),
        steps("test" to "ko", "ci" to "todo", "proof" to "todo"),
    )

    // Come la scheda aperta di SummaryList: il binario da 52 dp e 8 dp prima del testo, 10 dp dal bordo destro, il fondo S2.
    @Composable
    private fun Card(content: @Composable ColumnScope.() -> Unit) =
        Row(Modifier.fillMaxWidth().clip(V3.Shape).background(V3.S2).padding(top = 2.dp, bottom = 2.dp, end = 10.dp)) {
            Spacer(Modifier.width(V3.Rail + 8.dp))
            Column(Modifier.weight(1f), content = content)
        }

    @Composable
    protected fun Screen() =
        Column(Modifier.fillMaxSize().background(V3.Bg).padding(horizontal = 10.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Card {
                KSections {
                    KSection("Ora", "k-adesso", "22:26") {
                        KTaskLine("Icona piena per Play", "in verifica", calm = true)
                        Text("icona B in revisione su Play, chiuso", style = V3.Small, modifier = Modifier.padding(top = 6.dp))
                        KStepBar(steps("ci" to "ok", "proof" to "run"))
                    }
                }
            }
            stati.forEach { s ->
                Card {
                    Column(Modifier.padding(vertical = 10.dp)) {
                        KTaskLine("Icona piena per Play", "in verifica", calm = true)
                        KStepBar(s)
                    }
                }
            }
        }

    @Test fun stati() = paparazzi.snapshot { CmPhoneTheme(still = true, day = false) { Screen() } }
}

class PassiProvaFiloTest : PassiProvaFiloShots(1f) {
    @Test fun statiGiorno() = paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { Screen() } }
}

class PassiProvaFiloLargeTextTest : PassiProvaFiloShots(1.3f)
