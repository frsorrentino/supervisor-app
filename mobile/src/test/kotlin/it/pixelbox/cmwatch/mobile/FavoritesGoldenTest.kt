package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.Favorite
import it.pixelbox.cmwatch.contract.FavoriteChild
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.FavGroupBody
import it.pixelbox.cmwatch.mobile.ui.FavSection
import it.pixelbox.cmwatch.mobile.ui.V3
import org.junit.Rule
import org.junit.Test

/**
 * app-preferiti-12-12 (Franz 12/12 07:37): la sezione «Preferiti» in coda a Sessioni, con una voce aperta, un gruppo, una chiusa e una
 * sparita; e il foglio del gruppo con la ricerca (bozza gruppo-b-foglio.png).
 */
class FavoritesGoldenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")

    private val w = "/home/franz/Desktop/workspaces/personali"
    private val kids = listOf("accordo-lotto-7", "piano-luci", "vivaio", "parere-tetto", "manutenzione-verde", "sopralluogo-ponte-nord-2")
        .map { n -> FavoriteChild("$w/pratiche-demo/$n", n, open = n == "accordo-lotto-7", session = if (n == "accordo-lotto-7") n else null) }
    private val favs = listOf(
        Favorite("$w/supervisor-app", "supervisor-app", open = true, session = "supervisor-app"),
        Favorite("$w/pratiche-demo", "pratiche-demo", group = true, children = kids),
        Favorite("$w/tema-plasma", "tema-plasma"),
        Favorite("$w/vecchio", "vecchio", missing = true),
    )
    private val st = State(
        v = 1, ts = 0, host = "yoga", ops = listOf("launch", "reopen", "fav_add", "fav_remove", "project_new"), favorites = favs,
        sessions = listOf(
            Session(id = "a", name = "supervisor-app", account = "personale", project = "personali/supervisor-app", state = SessionState.BUSY, since = 0),
            Session(id = "b", name = "accordo-lotto-7", account = "personale", project = "personali/pratiche-demo/accordo-lotto-7", state = SessionState.IDLE, since = 0),
        ),
    )

    @Test fun theSectionAtTheEndOfSessions() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { Column(Modifier.fillMaxWidth().background(V3.Bg).padding(12.dp)) { FavSection(st) } }
    }

    @Test fun theGroupSheetWithSearch() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { Column(Modifier.fillMaxWidth().background(V3.S1).padding(top = 16.dp)) { FavGroupBody(st, favs[1], null, {}, startQuery = "er") } }
    }
}
