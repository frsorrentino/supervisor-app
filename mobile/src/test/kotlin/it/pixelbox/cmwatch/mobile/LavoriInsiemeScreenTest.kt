package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.mobile.ui.*
import it.pixelbox.cmwatch.transport.DemoText
import it.pixelbox.cmwatch.transport.DemoWorks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * app-lavori-insieme-28-12 («Foto accanto», scelta di Franz del 28/12 alle 13:09): la pagina «Lavori» con tutte le sessioni insieme, sui dati
 * della demo, nomi inventati. Sul telefono, larga, di giorno, in inglese, col testo grande; e i segni nuovi nella vista di sessione. Golden da CI.
 */
class LavoriInsiemeScreenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")
    private val was = Locale.getDefault()
    @Before fun italian() { Locale.setDefault(Locale.ITALY) }
    @After fun back() { Locale.setDefault(was); V3.day = false }

    private val st = ContractJson.decodeState(DemoText.dress(File("../contract/state-1-question.json").readText()))
    private val all = DemoWorks.worksAll(st.ts, emptySet(), "a")
    private val sample = (ContractJson.json.parseToJsonElement(File("../contract/cmd-result-sample.json").readText()) as JsonObject).getValue("result").jsonArray.map { it.jsonObject }
        .single { it.getValue("id").jsonPrimitive.content.endsWith("1360") }.getValue("text").jsonPrimitive.content

    private fun host() = LavoriHost(CoroutineScope(Dispatchers.Unconfined)).apply {
        on = true; allOn = true
        readThumb = { if (it.endsWith(":cover")) null else sample }
        (all.sessions.mapNotNull { it.cover } + all.sessions.flatMap { it.works }.flatMap { it.files }).forEach { loadThumb(it.id) }
        readWorks = { n -> ContractJson.json.encodeToString(WorksPage.serializer(), DemoWorks.works(n, st.ts, emptySet())) }
        readAll = { ContractJson.json.encodeToString(WorksAll.serializer(), all) }
    }
    private fun shot(dp: Int = 412, high: Int = 915, scale: Float = 1f, locale: String = "it", light: Boolean = false, content: @Composable () -> Unit) {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = locale, screenWidth = (dp * 2.75).toInt(), screenHeight = (high * 2.75).toInt(), fontScale = scale))
        paparazzi.snapshot { CmPhoneTheme(still = true, day = light) { Box(Modifier.fillMaxSize().background(V3.Bg)) { content() } } }
    }
    @Composable private fun view(state: State = st, rest: Boolean = false, night: Boolean = false) =
        LavoriInsieme(all, state, st.ts, remember { host() }, { _, _ -> }, {}, {}, {}, {}, openRest = rest, openNight = night)

    @Test fun insieme412() = shot { view() }
    @Test fun insieme_aperte412() = shot(high = 1300) { view(rest = true, night = true) }
    @Test fun insieme_giorno412() = shot(light = true) { view() }
    @Test fun insieme_largo() = shot(866) { view(rest = true) }
    @Test fun insieme320_grande() = shot(320, 1200, 1.3f) { view() }
    @Test fun insieme_en() { Locale.setDefault(Locale.ENGLISH); shot(locale = "en") { view() } }
    /** Due al lavoro: una riga l'una, con quello che stanno facendo. */
    private val two = st.copy(sessions = st.sessions.map { if (it.name == "payments-api") it.copy(state = SessionState.BUSY, toolNote = "Provo i rimborsi parziali sul conto di prova") else it })
    @Test fun insieme_due412() = shot { view(two) }
    @Test fun insieme_due_largo() = shot(866) { view(two) }
    @Test fun insieme_vuota412() = shot { LavoriInsieme(WorksAll(at = st.ts), st.copy(night = Night()), st.ts, null, { _, _ -> }, {}, {}, {}, {}) }

    /** La pagina intera sul largo, coi giorni prima e con una sessione che lo stato non elenca più. */
    @Composable private fun page(sub: LavoriHost.Sub?) = LavoriPage(remember { host().apply { this.sub = sub; load("blog", st.worksAllRev) } }, st, st.ts, LavoriHeader.BAR, {}, {}, {}, {}) { h, part ->
        val zone = ZoneId.systemDefault()
        val today = java.time.Instant.ofEpochSecond(st.ts).atZone(zone).toLocalDate()
        val pages = listOf<LocalDate?>(null, today.minusDays(1)).associate { d -> DemoWorks.done(st.ts, emptySet(), d?.toString()).let { it.date to it } }
        LavoriScreen(st, null, emptyList(), st.ts, {}, { _, _, _ -> }, {}, {}, {}, {}, {}, {}, {}, header = h, part = part, today = today, zone = zone, donePages = pages, startOpen = setOf("day:${today.minusDays(1)}"))
    }
    @Test fun insieme_giorni_prima412() = shot { page(LavoriHost.Sub.Days) }
    @Test fun insieme_sessione_chiusa412() = shot { page(LavoriHost.Sub.Session("blog", "blog")) }

    /** I segni nella vista di sessione: in verifica, fermo, stanotte. */
    @Composable private fun session(n: String, asked: String? = null, idle: Boolean = false) = LavoriAreeView(DemoWorks.works(n, st.ts, emptySet()), st.ts, asked, onChat = {}, idle = idle)
    @Test fun sessione_in_verifica412() = shot { session("payments-api") }
    @Test fun sessione_ferma412() = shot { session("blog", idle = true) }
    @Test fun sessione_stanotte412() = shot { session("storefront", "Catalogo") }
}
