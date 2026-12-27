package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.mobile.ui.*
import it.pixelbox.cmwatch.rules.ChatFeed
import it.pixelbox.cmwatch.rules.LavoriAree
import it.pixelbox.cmwatch.rules.SessionTabs
import it.pixelbox.cmwatch.rules.Summary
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
import java.time.ZoneId
import java.util.Locale

/**
 * app-lavori-per-aree-27-12 (disegni 1, 2 e 3 approvati da Franz il 27/12 alle 17:08), sui dati della demo, nomi inventati: la vista «Lavori»
 * nella sessione, un'area aperta, sotto i sei lavori, senza lavori; la forma corta nella scheda della lista. Golden da CI.
 */
class LavoriAreeScreenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")
    private val was = Locale.getDefault()
    @Before fun italian() { Locale.setDefault(Locale.ITALY) }
    @After fun back() { Locale.setDefault(was); V3.day = false }

    private val st = ContractJson.decodeState(DemoText.dress(File("../contract/state-1-question.json").readText()))
        .let { s -> s.copy(sessions = s.sessions.map { x -> if (DemoWorks.has(x.name)) x.copy(worksRev = "a") else x }) }
    private fun page(n: String) = DemoWorks.works(n, st.ts, emptySet())
    private fun host() = LavoriHost(CoroutineScope(Dispatchers.Unconfined)).apply {
        on = true
        readWorks = { n -> ContractJson.json.encodeToString(WorksPage.serializer(), this@LavoriAreeScreenTest.page(n)) }
        readFiles = { a -> ContractJson.json.encodeToString(ResultsPage.serializer(), DemoWorks.results(a.removePrefix("session="), st.ts, emptySet())) }
        listOf("storefront", "blog", "pricing-page").forEach { load(it, "a"); loadFiles(it) }
    }

    private fun shot(dp: Int = 412, scale: Float = 1f, locale: String = "it", light: Boolean = false, content: @Composable () -> Unit) {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = locale, screenWidth = (dp * 2.75).toInt(), screenHeight = (915 * 2.75).toInt(), fontScale = scale))
        paparazzi.snapshot { CmPhoneTheme(still = true, day = light) { Column(Modifier.fillMaxSize().background(V3.Bg)) { content() } } }
    }
    @Composable private fun view(n: String, asked: String? = null, work: String? = null) = Column(Modifier.padding(12.dp)) { LavoriAreeView(page(n), st.ts, asked, onChat = {}, openWork = work) }

    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})
    private val menu = MenuActions(null, "", false, {}, {}, {}, {}, {})
    @Composable private fun session(n: String) {
        val s = st.sessions.first { it.name == n }.copy(context = 42, needsYou = null)
        CompositionLocalProvider(LocalLavori provides remember { host() }) {
            SessionSheet(
                s, st.ts, emptyList(), 120, none, choices = st.choices, ops = st.ops, canAttach = true, accountQuota = st.quota.getValue(s.account),
                feed = ChatFeed.merge(listOf(TranscriptEntry("u1.0", "user", text = "Il carrello sul telefono?", at = st.ts - 600, origin = "phone")), emptyList()),
                appBar = { PageHeader(s.name, st.sessions, 3, st.ts, {}, {}, menu) }, newResults = 2, tabStart = SessionTabs.Key.RISULTATI,
            )
        }
    }
    @Composable private fun list(open: String) = CompositionLocalProvider(LocalLavori provides remember { host() }) {
        SummaryList(Summary.build(st, emptyList(), emptyList(), st.ts, ZoneId.systemDefault(), emptySet()), {}, { _, _ -> }, { _, _ -> }, {}, {}, initiallyOpen = open, now = st.ts, menuState = st)
    }
    @Test fun lavori_sessione() = shot { session("storefront") }
    @Test fun lavori_aree412() = shot { view("storefront") }
    @Test fun lavori_area_chiesta() = shot { view("storefront", LavoriAree.OTHER) }
    @Test fun lavori_lavoro_aperto() = shot { view("storefront", "Checkout", page("storefront").works.first { it.area == "Checkout" && it.files.isNotEmpty() && it.at == page("storefront").works.filter { x -> x.area == "Checkout" && x.files.isNotEmpty() }.maxOf { x -> x.at ?: 0 } }.id) }
    /** app-lavori-immagini-27-12: le caselle di un lavoro aperto; «sei» senza miniatura, un filmato non visto, un documento, altri dietro il tasto. */
    private val sample = (ContractJson.json.parseToJsonElement(File("../contract/cmd-result-sample.json").readText()) as JsonObject).getValue("result").jsonArray.map { it.jsonObject }
        .single { it.getValue("id").jsonPrimitive.content.endsWith("1360") }.getValue("text").jsonPrimitive.content
    private val pictures = listOf("uno" to "image", "due" to "image", "tre" to "mockup", "doc" to "document", "quattro" to "video", "cinque" to "image", "sei" to "video")
        .map { (id, kind) -> WorkFile(id, kind, durationS = if (kind == "video") 64.8 else null, seen = id != "sei") }
    @Composable private fun opened(files: List<WorkFile>) {
        val h = remember { host().apply { readThumb = { if (it == "sei") null else sample }; files.forEach { loadThumb(it.id) } } }
        val w = Work("w", short = "Copertina della vetrina", text = "La copertina nuova, con le foto dei prodotti in tre misure.", state = "done", at = st.ts - 3600, files = files, chatAt = st.ts - 3600)
        Column(Modifier.padding(12.dp)) { LavoriAreeView(WorksPage(st.ts, "blog", WorkCounts(done = 1), works = listOf(w), filesTotal = files.size), st.ts, onChat = {}, openWork = "w", thumbs = h) }
    }
    @Test fun lavori_immagini412() = shot { opened(pictures) }
    @Test fun lavori_immagini320_grande() = shot(320, 1.3f) { opened(pictures) }
    @Test fun lavori_immagini_giorno_largo() = shot(720, light = true) { opened(pictures) }
    @Test fun lavori_immagine_sola() = shot { opened(pictures.take(1)) }
    /** app-lavori-aspetto-27-12 («Griglia», scelta da Franz il 27/12 alle 21:13): la griglia con le immagini, un'area aperta, il passaggio a metà. */
    @Composable private fun grid(asked: String? = null, still: Float? = null, work: String? = null) {
        val p = page("storefront")
        val h = remember { host().apply { readThumb = { sample }; p.works.flatMap { it.files }.forEach { loadThumb(it.id) } } }
        Column(Modifier.padding(12.dp)) { LavoriAreeView(p, st.ts, asked, onChat = {}, openWork = work, thumbs = h, still = still) }
    }
    @Test fun lavori_griglia412() = shot { grid() }
    @Test fun lavori_griglia_aperta412() = shot { grid("Checkout") }
    @Test fun lavori_griglia_passaggio412() = shot { grid("Checkout", still = 90f) }
    @Test fun lavori_griglia_giorno412() = shot(light = true) { grid("Checkout") }
    @Test fun lavori_griglia320_grande() = shot(320, 1.3f) { grid() }
    @Test fun lavori_griglia_larga() = shot(720) { grid("Checkout") }
    @Test fun lavori_attesa_aperta320() = shot(320) { view("storefront", "Carrello", page("storefront").works.first { it.waits?.on == "person" && it.area == "Carrello" }.id) }
    @Test fun lavori_aree320_grande() = shot(320, 1.3f) { view("storefront") }
    @Test fun lavori_aree_giorno() = shot(light = true) { view("storefront") }
    @Test fun lavori_aree_en() { Locale.setDefault(Locale.ENGLISH); shot(locale = "en") { view("storefront") } }
    @Test fun lavori_pochi412() = shot { view("blog") }
    @Test fun lavori_nessuno412() = shot { view("master") }
    @Test fun lavori_solo_file412() = shot { remember { host() }.let { h -> Column(Modifier.padding(12.dp)) { LavoriSession(h, "pricing-page", "a", st.ts) } } }
    @Test fun lavori_breve412() = shot { Column(Modifier.padding(12.dp)) { LavoriBrevi(page("storefront"), false, st.ts) {}; LavoriBrevi(page("blog"), false, st.ts) {}; LavoriBrevi(page("pricing-page"), false, st.ts) {} } }
    @Test fun lavori_breve320_grande() = shot(320, 1.3f) { Column(Modifier.padding(12.dp)) { LavoriBrevi(page("storefront"), false, st.ts) {} } }
    @Test fun lavori_lista_aree() = shot { list("WORKING:storefront") }
    @Test fun lavori_lista_pochi() = shot { list("STILL:blog") }
}
