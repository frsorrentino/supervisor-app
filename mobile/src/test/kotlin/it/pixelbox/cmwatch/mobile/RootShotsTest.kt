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
import it.pixelbox.cmwatch.mobile.ui.RootSetupBody
import it.pixelbox.cmwatch.mobile.ui.RootSetupUi
import it.pixelbox.cmwatch.mobile.ui.RootSheetBody
import it.pixelbox.cmwatch.mobile.ui.V3
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-root-approva-07-12 (mockup docs/mockup/2026-12-07-root, approvato l'08/12 alle 07:06): le cinque schermate a 412 dp sulla fixture
 * del relay (contract/root-sample.json): A il comando consueto con l'avviso sulle sorgenti apt, il tasto pieno a metà; B fuori elenco,
 * tasto spento finché non si legge; C l'esito con uscita 0; D la registrazione col codice scritto; E la conferma sullo Yoga. Golden da CI.
 */
class RootShotsTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (412 * 2.75).toInt(), screenHeight = (892 * 2.75).toInt()),
        theme = "android:Theme.Material.NoActionBar",
    )
    private val f = Json.parseToJsonElement(File("../contract/root-sample.json").readText()).jsonObject
    private val root = ContractJson.json.decodeFromJsonElement(ListSerializer(RootRequest.serializer()), f["root"]!!)

    /** Il foglio in fondo allo schermo sopra la home velata, come lo mette ModalBottomSheet. */
    private fun sheet(content: @Composable () -> Unit) = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(V3.S1, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).padding(top = 24.dp)) { content() }
            }
        }
    }

    @Test fun consueto() = sheet {
        val r = root[1]
        RootSheetBody(r, r.creata + 60, RootFase.CHIEDI, null, false, {}, {}, {}, {}, pin = 0.38f)
    }

    @Test fun fuoriElenco() = sheet {
        val r = root[2]
        RootSheetBody(r, r.creata + 30, RootFase.CHIEDI, null, false, {}, {}, {}, {})
    }

    /** Franz, 19/12: «Ho letto il comando intero» acceso, ambra con la spunta; spento è fuoriElenco. */
    @Test fun fuoriElencoLetto() = sheet {
        val r = root[2]
        RootSheetBody(r, r.creata + 30, RootFase.CHIEDI, null, true, {}, {}, {}, {})
    }

    @Test fun esito() = sheet {
        val r = root[0]
        RootSheetBody(r, r.iniziata!! + 60, RootFase.MANDATA, null, false, {}, {}, {}, {})
    }

    @Test fun registrazione() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { RootSetupBody(RootSetupUi.Vuoto, "K7Q2M-9XDH", {}, {}, {}, null, {}) }
    }

    @Test fun conferma() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { RootSetupBody(RootSetupUi.Conferma("3f9a 21c4 7b0e d58a", 1796680480, true), "", {}, {}, {}, null, {}) }
    }
}
