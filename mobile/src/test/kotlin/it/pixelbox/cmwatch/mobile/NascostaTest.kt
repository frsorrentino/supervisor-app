package it.pixelbox.cmwatch.mobile

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.mobile.ui.*
import org.junit.Rule
import org.junit.Test

/** app-nascosta-condivisa-28-12: la riga in cima a schermo condiviso, e la voce nelle Impostazioni. */
class NascostaTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")

    private fun riga(day: Boolean) = paparazzi.snapshot {
        CmPhoneTheme(still = true, day = day) { Box(Modifier.background(V3.Bg).padding(12.dp)) { NascostaBand({}) } }
    }
    @Test fun rigaNotte() = riga(false)
    @Test fun rigaGiorno() = riga(true)
    @Test fun riga320Grande() {
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = 880, fontScale = 1.3f))
        riga(false)
    }

    private fun voce(day: Boolean, on: Boolean?) = paparazzi.snapshot {
        CmPhoneTheme(still = true, day = day) {
            SettingsScreen("penguin", "Pixel 9", "Pixel Watch 5", false, false, "0.2", {}, {}, {}, {}, initialOpen = setOf("app"), hideShared = on)
        }
    }
    @Test fun voceSpenta() = voce(false, false)
    @Test fun voceAccesaGiorno() = voce(true, true)
}
