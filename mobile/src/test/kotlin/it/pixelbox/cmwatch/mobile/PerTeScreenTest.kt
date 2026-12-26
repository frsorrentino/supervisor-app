package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ResultGroup
import it.pixelbox.cmwatch.contract.ResultItem
import it.pixelbox.cmwatch.mobile.ui.BlockIcon
import it.pixelbox.cmwatch.mobile.ui.ChatBlock
import it.pixelbox.cmwatch.mobile.ui.RiquadriRow
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.PerTeBlock
import it.pixelbox.cmwatch.mobile.ui.ResultsChatRow
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.Guardare
import it.pixelbox.cmwatch.rules.PerTe
import org.junit.After
import org.junit.Rule
import org.junit.Test

/**
 * Il formato unico (app-formato-unico-12-11, Franz 12/11 07:29: formato A e blocchi B): «Per te» in cima alla chat con le voci della
 * sessione del mockup (una domanda, una decisione, una prova), aperto e ridotto, accanto a «Risultati» col lavoro da guardare e
 * «Azioni» ridotti; telefono e colonna del tablet, giorno e notte, schermo stretto coi caratteri grandi. Golden da CI.
 */
class PerTeScreenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 1500), theme = "android:Theme.Material.NoActionBar")
    private val now = 1_789_214_700L
    // Le richieste arrivano come dal relay, con `attese`.
    private val waits = it.pixelbox.cmwatch.contract.ContractJson.decodeWaits("""{"at": $now, "items": [
        {"id": "w1", "label": "reply", "session": "storefront", "title": "Pubblico la 2.4 in produzione?", "text": "Pubblico la 2.4 in produzione?", "at": ${now - 420},
         "actions": [{"label": "sì", "style": "option", "recommended": true, "cmd": {"op": "answer"}}, {"label": "no", "style": "option", "cmd": {"op": "answer"}}]},
        {"id": "w2", "label": "decide", "session": "storefront", "title": "Logo ambra sulla scheda Play", "text": "procedo quando Google approva", "at": ${now - 7200},
         "actions": [{"label": "Procedi", "style": "primary", "cmd": {"op": "approve"}}, {"label": "Non ora", "style": "secondary", "cmd": {"op": "decisione"}}]},
        {"id": "w3", "label": "verify", "session": "storefront", "title": "Prova #569 · link diretto in Verifica", "text": "tocca «prova #550» in un messaggio della master", "at": ${now - 1200},
         "actions": [{"label": "Ok", "style": "primary", "cmd": {"op": "prova"}}, {"label": "Non va", "style": "secondary", "cmd": {"op": "prova"}, "text_field": "text"}]}
    ]}""").items
    private val results = listOf(ResultGroup(
        title = "Rapporto dei test dei pagamenti", session = "storefront", kind = "document", at = now - 3600, versions = 2, unseen = true,
        items = listOf(ResultItem(id = "r1", session = "storefront", title = "Rapporto dei test dei pagamenti", kind = "document", path = "out/report.md", at = now - 3600, version = 2, versions = 2)),
    ))
    private val items = PerTe.voci(waits, "storefront")

    @After fun night() { V3.day = false }

    // app-riquadri-chiusi-16-11: i riquadri della sessione chiusi come pillole col numero, in una riga in alto e una sopra il campo;
    // aperti prendono la riga intera.
    @Composable private fun blocks(open: Boolean) {
        Column(Modifier.fillMaxSize().background(V3.Bg).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RiquadriRow {
                PerTeBlock(items, now, open, {}, {}, { _, _ -> })
                ChatBlock(BlockIcon.WARN, "Avvisi", 1, null, false, {}, amber = true, pill = true) {}
                ChatBlock(BlockIcon.HAND, "Altre sessioni", 2, null, false, {}, amber = true, pill = true) {}
                ResultsChatRow(Guardare.SessionLine(results, results[0].items[0]), onClose = {}, open = open) {}
            }
            RiquadriRow {
                ChatBlock(BlockIcon.BOLT, "Azioni", 2, "prova il checkout dal vivo", false, {}, pill = true) {}
                ChatBlock(BlockIcon.LAYERS, "Contesto", 65, null, false, {}, amber = true, pill = true, count = "65%") {}
            }
        }
    }

    @Test fun reduced() = paparazzi.snapshot { CmPhoneTheme(still = true) { blocks(open = false) } }
    @Test fun reducedDay() = paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { blocks(open = false) } }
    @Test fun open() = paparazzi.snapshot { CmPhoneTheme(still = true) { blocks(open = true) } }
    @Test fun openDay() = paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { blocks(open = true) } }
    @Test fun open320Font13() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (320 * 2.75).toInt(), fontScale = 1.3f, screenHeight = 1800))
        paparazzi.snapshot { CmPhoneTheme(still = true) { blocks(open = true) } }
    }
    // Nella colonna larga del tablet.
    @Test fun tablet() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = 1640, screenHeight = 1200, density = com.android.resources.Density.XHIGH))
        paparazzi.snapshot { CmPhoneTheme(still = true) { blocks(open = true) } }
    }
    @Test fun tabletDay() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = 1640, screenHeight = 1200, density = com.android.resources.Density.XHIGH))
        paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { blocks(open = true) } }
    }

    // app-riall-2-viste-16-11 (direzione A, Franz 16/11): Dalla master per sessione con le stesse righe di «Per te», il gruppo della
    // sessione accanto acceso sul tablet («questa»), in fondo le voci senza sessione; il consiglio sulla riga e il tasto consigliato in
    // ambra; «Per te» nella sessione col rimando «anche in Dalla master ›».
    private val more = it.pixelbox.cmwatch.contract.ContractJson.decodeWaits("""{"at": $now, "items": [
        {"id": "w4", "label": "decide", "session": "win:supervisor-app", "title": "Uscite uniformi delle schede", "text": "si annulla", "at": ${now - 1500},
         "advice": {"text": "le prove sono verdi", "approve": true},
         "actions": [{"label": "Approva", "style": "primary", "recommended": true, "cmd": {"op": "approve"}}, {"label": "Non ora", "style": "secondary", "cmd": {"op": "decisione"}}]},
        {"id": "w5", "label": "decide", "title": "Login di work scade fra 2 giorni", "text": "rifallo dalla master", "at": ${now - 9000},
         "actions": [{"label": "Apri", "style": "primary", "cmd": {"op": "login"}}]}
    ]}""").items
    private val groups = PerTe.groupsOf(waits + more)

    @Composable private fun groupsView(current: Set<String> = emptySet(), width: Int? = null) {
        Column(Modifier.fillMaxSize().background(V3.Bg).padding(12.dp)) {
            Column(if (width != null) Modifier.width(width.dp) else Modifier) { it.pixelbox.cmwatch.mobile.ui.PerTeGroupsBody(groups, now, current, null, {}, {}, { _, _ -> }) }
        }
    }
    @Test fun gruppi() = paparazzi.snapshot { CmPhoneTheme(still = true) { groupsView() } }
    @Test fun gruppiGiorno() = paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { groupsView() } }
    @Test fun gruppiTablet() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = 1640, screenHeight = 1200, density = com.android.resources.Density.XHIGH))
        paparazzi.snapshot { CmPhoneTheme(still = true) { groupsView(setOf("storefront"), width = 420) } }
    }
    @Test fun apertoConRimando() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Column(Modifier.fillMaxSize().background(V3.Bg).padding(vertical = 12.dp)) { RiquadriRow { PerTeBlock(items, now, true, {}, {}, { _, _ -> }, onMaster = {}) } }
        }
    }
}
