package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ProofStep
import it.pixelbox.cmwatch.contract.ProofSteps
import it.pixelbox.cmwatch.mobile.ui.Cm
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.KSection
import it.pixelbox.cmwatch.mobile.ui.KSections
import it.pixelbox.cmwatch.mobile.ui.KStepBar
import it.pixelbox.cmwatch.mobile.ui.KTaskLine
import it.pixelbox.cmwatch.mobile.ui.V3
import org.junit.Rule
import org.junit.Test

/**
 * app-pulsanti-ci-prova-30-11 (Franz 30/11 22:46 e 22:56), variante A «Riga di stato», provvisoria: le tappe della prova sotto il compito
 * come una riga di testo coi segni, al posto dei due riquadri «✓ CI» e «Prova» che sembravano tasti. In cima la sezione «Ora» della
 * schermata di Franz (Build verde, Da provare tu, il compito «in verifica» in grigio); sotto gli altri stati: build in corso, build rossa,
 * provata e va, provata e non va, e le quattro tappe del contratto 1.162 che vanno a capo. A 360 dp col testo normale e grande.
 */
abstract class PassiProvaRigaShots(scale: Float) {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (360 * 2.75).toInt(), screenHeight = (800 * 2.75).toInt(), fontScale = scale), theme = "android:Theme.Material.NoActionBar")

    private val labels = mapOf("test" to "Test", "ci" to "CI", "prerelease" to "Pre-release", "proof" to "Prova")
    private fun steps(vararg s: Pair<String, String>) = ProofSteps("icona-piena", s.map { (k, st) -> ProofStep(k, labels[k] ?: k, st) })

    @Test fun stati() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Column(Modifier.fillMaxSize().background(Cm.bg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(V3.S1).padding(horizontal = 14.dp, vertical = 12.dp)
                Column(card) {
                    KSections {
                        KSection("Ora", "k-adesso", "22:26") {
                            KTaskLine("Icona piena per Play", "in verifica", calm = true)
                            Text("icona B in revisione su Play, chiuso", style = V3.Small, modifier = Modifier.padding(top = 6.dp))
                            KStepBar(steps("ci" to "ok", "proof" to "run"))
                        }
                    }
                }
                listOf(
                    steps("ci" to "run", "proof" to "todo"),
                    steps("ci" to "ko", "proof" to "todo"),
                    steps("ci" to "ok", "proof" to "ok"),
                    steps("ci" to "ok", "proof" to "ko"),
                    steps("test" to "ok", "ci" to "ok", "prerelease" to "run", "proof" to "todo"),
                ).forEach { s ->
                    Column(card) {
                        KTaskLine("Icona piena per Play", "in verifica", calm = true)
                        KStepBar(s)
                    }
                }
            }
        }
    }
}

class PassiProvaRigaTest : PassiProvaRigaShots(1f)
class PassiProvaRigaLargeTextTest : PassiProvaRigaShots(1.3f)
