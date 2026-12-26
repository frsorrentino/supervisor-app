package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.AtteseState
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.ResultItem
import it.pixelbox.cmwatch.contract.ResultsSummary
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.GuardareActions
import it.pixelbox.cmwatch.mobile.ui.GuardareBody
import it.pixelbox.cmwatch.mobile.ui.LocalWaitFiles
import it.pixelbox.cmwatch.mobile.ui.PerTeGroupsBody
import it.pixelbox.cmwatch.mobile.ui.SummaryList
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.mobile.ui.WaitFilesHost
import it.pixelbox.cmwatch.rules.PerTe
import it.pixelbox.cmwatch.rules.Scelta
import it.pixelbox.cmwatch.rules.Summary
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.ZoneId

/**
 * app-per-te-solo-scelte-26-12 (Franz 26/12 10:35: «in per te dovrebbero esserci i tasti della scelta da effettuare»): sotto la riga di una
 * richiesta le sue immagini, e per una scelta un tasto per opzione con la consigliata in ambra; una prova tiene «Va», un ok «Approva». I
 * risultati non visti stanno solo nella voce «Risultati» della home. Dati e immagini inventati, quelli della demo web. Golden da CI.
 */
class PerTeScelteTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 2700), theme = "android:Theme.Material.NoActionBar")
    private val state = ContractJson.decodeState(File("../contract/state-3-stale.json").readText())
    private val now = state.ts
    private fun file(n: String) = """{"path": "/w/storefront/$n", "name": "$n", "mime": "image/png", "size": 10, "kind": "image"}"""
    private val waits = ContractJson.decodeWaits("""{"at": $now, "items": [
        {"id": "w1", "kind": "choice", "label": "choose", "session": "storefront", "title": "Carrello sul telefono", "text": "Dove stanno il totale e il tasto Paga nel carrello", "at": ${now - 540}, "blocking": true,
         "options": [{"n": 1, "label": "A riepilogo in alto", "value": "alto", "files": [${file("cart-a.png")}]},
                     {"n": 2, "label": "B barra in fondo", "value": "fondo", "recommended": true, "files": [${file("cart-b.png")}]}],
         "actions": [{"label": "A riepilogo in alto", "style": "option", "cmd": {"op": "approve", "arg": "t", "choice": "alto"}},
                     {"label": "B barra in fondo", "style": "primary", "recommended": true, "cmd": {"op": "approve", "arg": "t", "choice": "fondo"}},
                     {"label": "Nessuna, rifare", "style": "secondary", "text_field": "text", "cmd": {"op": "approval_redo", "arg": "t"}}]},
        {"id": "w2", "kind": "prova", "label": "verify", "session": "storefront", "title": "Totali del carrello", "text": "Apri gli esiti di oggi", "at": ${now - 3600}, "blocking": true,
         "files": [${file("checkout-before.png")}],
         "actions": [{"label": "Va", "style": "primary", "cmd": {"op": "prova", "arg": "1", "ok": true}}, {"label": "Non va", "style": "secondary", "cmd": {"op": "prova", "arg": "1", "ok": false}, "text_field": "text"}]},
        {"id": "w3", "kind": "choice", "label": "choose", "session": "payments-api", "title": "Quando parte la migrazione", "text": "Dura dieci minuti", "at": ${now - 900}, "blocking": true,
         "options": [{"n": 1, "label": "Stasera", "value": "s"}, {"n": 2, "label": "Domani mattina prima di colazione", "value": "d"}],
         "actions": [{"label": "Stasera", "style": "option", "cmd": {"op": "approve", "arg": "u", "choice": "s"}}, {"label": "Domani mattina prima di colazione", "style": "option", "cmd": {"op": "approve", "arg": "u", "choice": "d"}}]}
    ]}""").items
    private val files = WaitFilesHost(
        local = waits.flatMap { w -> w.files.orEmpty() + w.options.orEmpty().flatMap { it.files.orEmpty() } }.associate { Scelta.fileKey(it) to File("../web/public/demo-files", it.name).absolutePath },
        decodeNow = true,
    )
    private val unseen = ResultsSummary(2, listOf(
        ResultItem("r1", "storefront", "Pagina del checkout", "image", path = "/w/storefront/checkout.png", at = now - 600, version = 2, versions = 2),
        ResultItem("r2", "blog", "Rapporto di quattro giorni fa", "document", path = "/w/blog/report.md", at = now - 4 * 86_400),
    ))

    @After fun night() { V3.day = false }

    private fun righe(day: Boolean = false) = paparazzi.snapshot {
        CmPhoneTheme(still = true, day = day) {
            CompositionLocalProvider(LocalWaitFiles provides files) {
                Column(Modifier.fillMaxSize().background(V3.Bg).padding(12.dp)) { PerTeGroupsBody(PerTe.groupsOf(waits), now, emptySet(), null, {}, {}, { _, _ -> }) }
            }
        }
    }
    @Test fun righe() = righe(day = false)
    @Test fun righeGiorno() = righe(day = true)
    @Test fun righe320Font13() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (320 * 2.75).toInt(), fontScale = 1.3f, screenHeight = 3000))
        righe()
    }

    // La home con la lista unica: «Per te» conta solo le richieste, «Risultati» i lavori non visti, anche quelli dei giorni prima.
    private fun home(open: Set<String>) = paparazzi.snapshot {
        // La Bacheca aperta: un ordine salvato senza la sua chiusa.
        val order = it.pixelbox.cmwatch.rules.HomeCats.encode(it.pixelbox.cmwatch.rules.HomeCats.DEFAULT.map { c -> if (c.id == "you") c.copy(open = open.isNotEmpty()) else c }, null)
        val st = state.copy(attese = AtteseState(n = waits.size), results = unseen, homeOrder = order)
        CmPhoneTheme(still = true) {
            CompositionLocalProvider(LocalWaitFiles provides files) {
                Column(Modifier.background(V3.Bg)) {
                    SummaryList(
                        Summary.build(st, emptyList(), emptyList(), st.ts, ZoneId.of("Europe/Rome"), emptySet()), {}, { _, _ -> }, { _, _ -> }, {}, {}, now = st.ts, kpiState = st,
                        startOpen = open, perTeRows = waits.size,
                        sectionBodies = mapOf(
                            "decisioni" to { PerTeGroupsBody(PerTe.groupsOf(waits), now, emptySet(), null, {}, {}, { _, _ -> }) },
                            "prove" to { GuardareBody(unseen.items, GuardareActions()) {} },
                        ),
                    )
                }
            }
        }
    }
    @Test fun homeRisultati() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 3600))
        home(setOf("decisioni", "prove"))
    }
    @Test fun homeChiusa() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 1500))
        home(emptySet())
    }
}
