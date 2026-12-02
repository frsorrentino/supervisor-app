package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.mobile.ui.*
import org.junit.Rule
import org.junit.Test

/**
 * app-file-originali-02-12 (Franz 02/12 19:06, «L'app deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli, ma
 * non puoi ridurli all'insaputa dell'utente o senza che lo voglia lui»): un'immagine oltre il limite del relay parte ridotta solo col sì.
 */
class ShrinkOfferTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")

    private fun offer(name: String, incoming: Boolean = false) = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Column(Modifier.background(V3.S1).padding(top = 24.dp)) {
                if (incoming) ShrinkOfferContent(name, "31 MB", "26 MB", onShrink = {}, onCancel = {}, incoming = true)
                else ShrinkOfferContent(name, "63 MB", "52 MB", onShrink = {}, onCancel = {})
            }
        }
    }

    // Il nome, il peso e il limite; «Non mandarla» tonale e «Manda ridotta» col velo ambra dei Tasti B.
    @Test fun shrinkOffer() = offer("PXL_20261202_183412345.jpg")
    // app-file-originali-ricevuti-02-12 (contratto 1.171): un'immagine da una sessione oltre il limite; «Non ora» tonale e «Ricevila ridotta».
    @Test fun fitOffer() = offer("site-survey.png", incoming = true)
    // Un nome lungo va a capo nel testo e i due tasti restano interi.
    @Test fun shrinkOfferLongName() = offer("panorama-della-costa-dal-belvedere-alle-sette-di-sera-versione-completa.png")
}
