package it.pixelbox.cmwatch.mobile

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import java.io.File
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.ShareFormScreen
import it.pixelbox.cmwatch.mobile.ui.ShareQrScreen
import it.pixelbox.cmwatch.mobile.ui.SharesScreen
import it.pixelbox.cmwatch.rules.Invite
import it.pixelbox.cmwatch.rules.ShareSettings
import it.pixelbox.cmwatch.rules.Shares
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Rule
import org.junit.Test

/**
 * app-ospite-12-12 (contratto 1.177): il lato di Franz dell'accesso limitato, dalle bozze approvate l'11/12 alle 22:45 —
 * il modulo (`franz-condividi.png`), il QR (`franz-qr.png`) e «Accessi condivisi» (`franz-accessi.png`). Dati della fixture del relay.
 */
class ShareGoldenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")

    private val fx = Json.parseToJsonElement(File("../contract/guest-sample.json").readText()).jsonObject
    private val folder = "/home/user/workspaces/personali/pratiche"
    private val settings = ShareSettings(quotaWeek = 20, atCap = ShareSettings.AVVISO, alerts = listOf(ShareSettings.TETTO))

    @Test fun theForm() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { ShareFormScreen(folder, initialName = "Ospite", initial = settings, onClose = {}) { _, _ -> } }
    }

    @Test fun theQrWithItsCountdown() = paparazzi.snapshot {
        val inv = Invite(fx.getValue("qr").toString(), 1797071400)
        CmPhoneTheme(still = true) { ShareQrScreen("Ospite", folder, inv, settings, now = { 1797070819 }, onClose = {}, onSendLink = {}, onAgain = {}) }
    }

    @Test fun theQrExpired() = paparazzi.snapshot {
        val inv = Invite(fx.getValue("qr").toString(), 1797071400)
        CmPhoneTheme(still = true) { ShareQrScreen("Ospite", folder, inv, settings, now = { 1797071500 }, onClose = {}, onSendLink = {}, onAgain = {}) }
    }

    @Test fun theSharedAccesses() = paparazzi.snapshot {
        val text = fx.getValue("share_ops").jsonObject.getValue("results").jsonArray[1].jsonObject.getValue("text").jsonPrimitive.content
        CmPhoneTheme(still = true) { SharesScreen(Shares.entries(text), null, onBack = {}, onSettings = {}, onRevoke = {}, onAnother = {}, now = 1797071500) }
    }
}
