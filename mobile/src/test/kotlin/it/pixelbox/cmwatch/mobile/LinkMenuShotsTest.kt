package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.LinkMenuPanel
import it.pixelbox.cmwatch.mobile.ui.V3
import org.junit.Rule
import org.junit.Test

/**
 * Il menu di un link (app-copia-url-link-01-12, Franz 01/12 21:38: «Dobbiamo aggiungere al supervisor la possibilità di copiare
 * direttamente l'URL di un link»), a 360 dp, fermo: in testa l'indirizzo intero di un link che nel messaggio era solo «l'offerta», a capo
 * a qualunque carattere; «Copia link» e «Apri». Poi lo stesso dopo il tocco su «Copia link»: la spunta e «Link copiato» in verde. Di giorno
 * il menu prende i colori chiari. Golden da CI.
 */
class LinkMenuShotsTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (360 * 2.75).toInt(), screenHeight = (800 * 2.75).toInt()),
        theme = "android:Theme.Material.NoActionBar",
    )
    private val url = "https://www.example.com/hosting/offerta?promo=dicembre&durata=24&piano=business"

    private fun page(day: Boolean = false, content: @Composable () -> Unit) = paparazzi.snapshot {
        CmPhoneTheme(still = true, day = day) { Box(Modifier.fillMaxSize().background(V3.Bg)) { content() } }
    }

    @Test fun menu() = page { LinkMenuPanel(url, onDismiss = {}) }

    @Test fun copiato() = page { LinkMenuPanel(url, copied = true, onDismiss = {}) }

    @Test fun menuGiorno() = page(day = true) { LinkMenuPanel(url, onDismiss = {}) }
}
