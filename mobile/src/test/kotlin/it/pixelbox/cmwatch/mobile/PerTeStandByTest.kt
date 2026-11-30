package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.WaitAction
import it.pixelbox.cmwatch.contract.WaitItem
import it.pixelbox.cmwatch.mobile.ui.Cm
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.PerTeGroupsBody
import it.pixelbox.cmwatch.rules.PerTe
import it.pixelbox.cmwatch.rules.StandBy
import org.junit.Rule
import org.junit.Test

/**
 * app-standby-per-te-26-11 (Franz 26/11 20:26; contratto 1.163): in fondo a «Per te» il gruppo «In stand by», chiuso di base come i gruppi
 * delle sessioni, col numero dei compiti; aperto, ogni compito col segno della pausa, il titolo breve, la sessione e da quando, e «Riprendi»
 * tonale. Coi soli compiti in stand by il blocco resta, così si possono riprendere. A 360 dp col testo normale e grande.
 */
abstract class PerTeStandByShots(scale: Float) {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (360 * 2.75).toInt(), screenHeight = (800 * 2.75).toInt(), fontScale = scale), theme = "android:Theme.Material.NoActionBar")
    private val now = 1795436100L
    private val day = 86_400L
    private val waits = listOf(
        WaitItem(
            "s1", type = "carta", kind = "choice", label = "choose", labelText = "", session = "storefront", task = "s1", text = "Dove stanno il totale e il tasto Paga",
            at = now - 540, state = "open", title = "Carrello sul telefono",
            actions = listOf(WaitAction("Scegli", style = "primary", cmd = kotlinx.serialization.json.JsonObject(emptyMap()))),
        ),
    )
    private val standby = listOf(
        StandBy.Item("demo-video", "Video promo", "blog", now - 2 * day),
        StandBy.Item("demo-docs", "Pagine API", "payments-api", now - 4 * day),
    )

    private fun shot(groups: Boolean, open: Boolean) = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Box(Modifier.fillMaxSize().background(Cm.bg).padding(12.dp)) {
                PerTeGroupsBody(
                    if (groups) PerTe.groupsOf(waits, emptyList()) else emptyList(), now, emptySet(), null, onSession = {}, onOpen = {}, onMain = {},
                    standby = standby, canResume = true, onResume = {}, standbyOpen = open,
                )
            }
        }
    }

    @Test fun chiuso() = shot(groups = true, open = false)
    @Test fun aperto() = shot(groups = true, open = true)
    @Test fun soloStandBy() = shot(groups = false, open = true)
}

class PerTeStandByTest : PerTeStandByShots(1f)
class PerTeStandByLargeTextTest : PerTeStandByShots(1.3f)
