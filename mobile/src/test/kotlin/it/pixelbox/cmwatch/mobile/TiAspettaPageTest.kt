package it.pixelbox.cmwatch.mobile

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.LocalPageBg
import it.pixelbox.cmwatch.mobile.ui.LocalWaitRows
import it.pixelbox.cmwatch.mobile.ui.SessionDecisions
import it.pixelbox.cmwatch.mobile.ui.TiAspettaPage
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.TiAspetta
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * La scheda «Ti aspetta» come nel mockup approvato (app-scheda-ti-aspetta-07-11): la carta in alto, «Da dove viene» con la frase
 * della domanda accesa e il salto, le altre che aspettano. I dati del contratto non ci sono ancora: la pagina e una decisione della
 * fixture, solo dati demo.
 */
class TiAspettaPageTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 2400), theme = "android:Theme.Material.NoActionBar")
    private val fake = it.pixelbox.cmwatch.transport.FakeTransport(load = { File("../contract/$it.json").readText() })
    private val dec = ContractJson.decodeDecisions(fake.sampleText("decisioni"))
    private val now = 1_800_000_000L
    private val page = TiAspetta.Page(
        "storefront-release-2-4", TiAspetta.Kind.DECIDE, "storefront", now - 1500,
        TiAspetta.Source(
            "storefront", now - 1560,
            "Staging è verde: rimborsi, webhook e checkout passano. Il carrello tiene anche con dieci articoli.\n\nPubblico la 2.4 in produzione solo con il tuo ok: l'unica cosa che non ho provato è il pagamento da un telefono vero.",
            "Pubblico la 2.4 in produzione solo con il tuo ok", "e-42",
        ),
        listOf(
            TiAspetta.Other("branch", TiAspetta.Kind.CHOOSE, "Scegli il nome del branch", "payments-api", now - 720),
            TiAspetta.Other("carrello", TiAspetta.Kind.VERIFY, "Verifica i totali del carrello", "storefront", now - 3 * 3600),
        ),
    )
    private val card = @androidx.compose.runtime.Composable { SessionDecisions(listOf(dec.groups.first()), { _, _ -> }, {}, {}, { _, _ -> }, {}) }

    @After fun night() { V3.day = false }

    // Contratto 1.130: una domanda nata in chat (i Prossimi della fixture) con le sue scelte, la consigliata in ambra.
    @Test fun phoneChat() {
        val all = ContractJson.decodeWaits(fake.sampleText("attese")).items
        val chat = all.first { w -> w.type == "chat" }
        val one = ContractJson.decodeWait(fake.sampleResult("attesa", "wd2f87e85e2").second)
        paparazzi.snapshot { CmPhoneTheme(still = true) {
            TiAspettaPage(TiAspetta.pageOf(chat.copy(msg = one.msg), all), chat.at + 300, wide = false, onBack = {}, onJump = {}, onOther = {}) {
                it.pixelbox.cmwatch.mobile.ui.WaitCardBody(chat) { _, _ -> }
            }
        } }
    }

    // Contratto 1.182 (app-scheda-compresi-24-12): la scheda di un ok con `--also` elenca gli altri compiti che approva.
    private fun withAlso(day: Boolean) {
        val rd = ContractJson.json.parseToJsonElement(File("../contract/attese-rd-sample.json").readText()) as kotlinx.serialization.json.JsonObject
        val all = ContractJson.decodeWaits(rd["attese"].toString()).items
        val ok = all.first { w -> w.kind == "ok" && w.also != null }.copy(also = listOf(
            it.pixelbox.cmwatch.contract.ApprovalAlso("storefront-notes", "Note di rilascio", "Note di rilascio della 2.4 in italiano e in inglese"),
            it.pixelbox.cmwatch.contract.ApprovalAlso("storefront-banner", "Banner della versione"),
        ))
        paparazzi.snapshot { CmPhoneTheme(still = true, day = day) {
            TiAspettaPage(TiAspetta.pageOf(ok, all), ok.at + 300, wide = false, onBack = {}, onJump = {}, onOther = {}) { it.pixelbox.cmwatch.mobile.ui.WaitCardBody(ok) { _, _ -> } }
        } }
    }
    @Test fun okAlsoNight() = withAlso(false)
    @Test fun okAlsoDay() = withAlso(true)

    // app-ti-aspetta-lista-chiusa-08-11: «Ti aspettano anche 2» parte chiusa, la riga con la freccia e nessuna voce disegnata.
    @Test fun phone() {
        val rows = mutableListOf<String>()
        paparazzi.snapshot { CmPhoneTheme(still = true) { androidx.compose.runtime.CompositionLocalProvider(LocalWaitRows provides { k -> rows += k }) {
            TiAspettaPage(page, now, wide = false, onBack = {}, onJump = {}, onOther = {}, card = card)
        } } }
        org.junit.Assert.assertEquals(emptyList<String>(), rows)
    }
    // Aperta col tocco sulla riga: le due voci sotto, la freccia girata.
    @Test fun phoneOthersOpen() {
        val rows = mutableSetOf<String>()
        paparazzi.snapshot { CmPhoneTheme(still = true) { androidx.compose.runtime.CompositionLocalProvider(LocalWaitRows provides { k -> rows += k }) {
            TiAspettaPage(page, now, wide = false, onBack = {}, onJump = {}, onOther = {}, othersOpen = true, card = card)
        } } }
        org.junit.Assert.assertEquals(setOf("branch", "carrello"), rows)
    }
    @Test fun phoneDay() = paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { TiAspettaPage(page, now, wide = false, onBack = {}, onJump = {}, onOther = {}, card = card) } }
    // Nella colonna del tablet: la carta e «Da dove viene» affiancate, sul grigio delle schede.
    @Test fun column() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = 1640, screenHeight = 1000, density = com.android.resources.Density.XHIGH))
        paparazzi.snapshot { CmPhoneTheme(still = true) { androidx.compose.runtime.CompositionLocalProvider(LocalPageBg provides V3.S1) { TiAspettaPage(page, now, wide = true, onBack = {}, onJump = {}, onOther = {}, card = card) } } }
    }

    // app-attesa-dopo-scelta-17-11: la via per la home sempre, accanto al titolo; una voce che non c'è più ha la home sotto la riga.
    private fun withHome(day: Boolean) = paparazzi.snapshot { CmPhoneTheme(still = true, day = day) {
        TiAspettaPage(page, now, wide = false, onBack = {}, onJump = {}, onOther = {}, onHome = {}, card = card)
    } }
    @Test fun homeNight() = withHome(false)
    @Test fun homeDay() = withHome(true)
    private fun goneHome(day: Boolean) = paparazzi.snapshot { CmPhoneTheme(still = true, day = day) {
        it.pixelbox.cmwatch.mobile.ui.TiAspettaEmpty(androidx.compose.ui.res.stringResource(it.pixelbox.cmwatch.mobile.R.string.ti_aspetta_gone), onHome = {}) {}
    } }
    @Test fun goneNight() = goneHome(false)
    @Test fun goneDay() = goneHome(true)

    // app-attesa-caricamento-17-11: la voce nota subito, col segno dei dettagli in arrivo; oltre 10 s il PC lento con Riprova e la sessione.
    private fun loading(l: TiAspetta.Load, day: Boolean) = paparazzi.snapshot { CmPhoneTheme(still = true, day = day) {
        TiAspettaPage(page, now, wide = false, onBack = {}, onJump = {}, onOther = {}, onHome = {}, load = l, onSession = {}, card = card)
    } }
    @Test fun detailsNight() = loading(TiAspetta.Load.DETAILS, false)
    @Test fun detailsDay() = loading(TiAspetta.Load.DETAILS, true)
    @Test fun slowNight() = loading(TiAspetta.Load.SLOW, false)
    @Test fun slowDay() = loading(TiAspetta.Load.SLOW, true)
}
