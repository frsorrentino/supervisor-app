package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.RootRequest
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.RootFase
import it.pixelbox.cmwatch.mobile.ui.RootNotice
import it.pixelbox.cmwatch.mobile.ui.RootSheetBody
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.RootCard
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-root-dispositivo-28-12 (Franz 28/12 15:03: «la conferma di un comando root appaia solo sul dispositivo abilitato e sugli altri
 * appare un avviso che dice di accettare su quel dispositivo»): l'avviso e il foglio in sola lettura. Gemello di rootAvviso.test.ts.
 */
class RootDispositivoTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (412 * 2.75).toInt(), screenHeight = (892 * 2.75).toInt()),
        theme = "android:Theme.Material.NoActionBar",
    )
    private val f = Json.parseToJsonElement(File("../contract/root-sample.json").readText()).jsonObject
    private val root = ContractJson.json.decodeFromJsonElement(ListSerializer(RootRequest.serializer()), f["root"]!!)
    private val cons = root[1]; private val fuori = root[2]
    private val now = cons.creata + 60
    private val altrove = RootCard.Dove.Altrove("Pixel di prova")

    private fun screen(content: @Composable () -> Unit) = paparazzi.snapshot {
        CmPhoneTheme(still = true) { Box(Modifier.fillMaxSize().background(V3.Bg)) { Box(Modifier.align(Alignment.BottomCenter).padding(12.dp)) { content() } } }
    }

    @Test fun avviso() = screen { RootNotice(listOf(cons), altrove, now, {}, {}) }
    @Test fun avvisoDue() = screen { RootNotice(listOf(cons, fuori), altrove, now, {}, {}) }
    @Test fun avvisoRegistra() = screen { RootNotice(listOf(cons), RootCard.Dove.Registra, now, {}, {}) }

    @Test fun foglioSolaLettura() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(V3.S1, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).padding(top = 24.dp)) {
                    RootSheetBody(fuori, now, RootFase.CHIEDI, null, false, {}, {}, {}, {}, dove = altrove)
                }
            }
        }
    }
}
