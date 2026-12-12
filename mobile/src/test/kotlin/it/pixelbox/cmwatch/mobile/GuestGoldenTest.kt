package it.pixelbox.cmwatch.mobile

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Outcome
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.GuestActions
import it.pixelbox.cmwatch.mobile.ui.GuestHomeScreen
import it.pixelbox.cmwatch.mobile.ui.GuestNotify
import it.pixelbox.cmwatch.mobile.ui.GuestSettingsScreen
import it.pixelbox.cmwatch.rules.Wake
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-ospite-12-12 (contratto 1.177): il modo ospite dalla fixture del relay — la home a elenco (bozza `home-a-elenco.png`), la stessa
 * scaduta, e le impostazioni minime (`ospite-impostazioni.png`). In più le tre scelte delle notifiche.
 */
class GuestGoldenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")

    private val st = ContractJson.decodeState(Json.parseToJsonElement(File("../contract/guest-sample.json").readText()).jsonObject.getValue("state").toString())
    private val now = 1797071000L
    private val acts = GuestActions({}, {}, { _, _ -> }, {}, {})

    @Test fun theHomeAsAList() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { GuestHomeScreen(st, st.guest!!, now, null, acts) }
    }

    @Test fun theHomeExpiredWithSearch() = paparazzi.snapshot {
        val g = st.guest!!.copy(expired = true)
        CmPhoneTheme(still = true) { GuestHomeScreen(st.copy(guest = g), g, now, null, acts, startQuery = "peri") }
    }

    @Test fun theMinimalSettings() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { GuestSettingsScreen(st.guest!!, GuestNotify(), {}, "come il telefono", {}, {}, {}) }
    }

    @Test fun theThreeNotificationChoices() {
        val s = st.sessions[0]
        val word = s.copy(state = SessionState.IDLE, outcome = Outcome("Determina pronta: determina-affidamento.docx", "", 0))
        val plain = s.copy(state = SessionState.IDLE, outcome = Outcome("Ho riletto il parere.", "", 0))
        assertTrue(GuestNotifyPrefs.allows(GuestNotify(), Wake.NotifyKind.QUESTION, s))
        assertFalse(GuestNotifyPrefs.allows(GuestNotify(ask = false), Wake.NotifyKind.QUESTION, s))
        // Di predefinito il documento pronto suona, la fine lavoro no.
        assertTrue(GuestNotifyPrefs.allows(GuestNotify(), Wake.NotifyKind.OUTCOME, word))
        assertFalse(GuestNotifyPrefs.allows(GuestNotify(), Wake.NotifyKind.OUTCOME, plain))
        assertTrue(GuestNotifyPrefs.allows(GuestNotify(done = true), Wake.NotifyKind.OUTCOME, plain))
        assertFalse(GuestNotifyPrefs.allows(GuestNotify(), Wake.NotifyKind.STOPPED, plain))
    }
}
