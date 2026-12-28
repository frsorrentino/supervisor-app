package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.WaitItem
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.PerTeBlock
import it.pixelbox.cmwatch.mobile.ui.PerTeGroupsBody
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.PerTe
import org.junit.After
import org.junit.Rule
import org.junit.Test

/** I dati inventati delle prove di app-schede-urgenti-28-12: una falla da 30 ore, un sito fermo, una scadenza con due opzioni, più una che blocca e un gruppo. */
internal object UrgentiDemo {
    const val NOW = 1_795_436_100L
    private fun card(id: String, session: String, title: String, ago: Long, more: String) =
        """{"id": "$id", "type": "carta", "kind": "ok", "label": "decide", "session": "$session", "task": "$id", "title": "$title", "text": "Dettaglio tecnico di $id", "at": ${NOW - ago}, "state": "open", $more}"""
    private fun ok(id: String) = """"actions": [{"label": "Approva", "style": "primary", "recommended": true, "cmd": {"op": "approve", "arg": "$id", "text": "ok"}}, {"label": "Chiudi senza ok", "style": "secondary", "cmd": {"op": "approval_close", "arg": "$id"}, "text_field": "text"}]"""
    val falla = card("falla", "storefront", "Pagine degli ordini: falla aperta", 108_000, """"blocking": true, "card": {"undo": "si"}, "advice": {"text": "x", "approve": true}, "urgency": {"reason": "falla", "meanwhile": "Chiunque può leggere gli ordini, senza entrare", "at": 1}, ${ok("falla")}""")
    val fermo = card("fermo", "blog", "Blog: non risponde", 2_640, """"card": {"undo": "no"}, "advice": {"text": "x", "approve": true}, "urgency": {"reason": "fermo", "meanwhile": "Chi apre il blog vede una pagina bianca, e la posta dei moduli non parte finché non riparte", "at": 1}, ${ok("fermo")}""")
    val scade = card("scade", "payments-api", "Rinnovo del dominio", 900, """"urgency": {"reason": "scadenza", "meanwhile": "Da mezzanotte il dominio torna libero", "at": 1},
        "options": [{"n": 1, "label": "Un anno", "value": "1"}, {"n": 2, "label": "Tre anni", "value": "3", "recommended": true}],
        "actions": [{"label": "Un anno", "style": "option", "cmd": {"op": "approve", "arg": "scade", "choice": "1"}}, {"label": "Tre anni", "style": "option", "recommended": true, "cmd": {"op": "approve", "arg": "scade", "choice": "3"}}]""").replace("\"kind\": \"ok\"", "\"kind\": \"choice\"")
    val blocca = card("blocca", "storefront", "Carrello sul telefono", 540, """"blocking": true, ${ok("blocca")}""")
    val altra = card("altra", "blog", "Immagine di copertina", 1_200, ok("altra"))
    fun items(vararg j: String): List<WaitItem> = ContractJson.decodeWaits("""{"at": $NOW, "items": [${j.joinToString(",")}]}""").items
}

/** app-schede-urgenti-28-12 (contratto 1.193, disegno idea-6): la fascia «Urgente» in home e nella sessione, di notte, di giorno e a 320 dp col testo grande. */
class UrgentiScreenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 2300), theme = "android:Theme.Material.NoActionBar")
    private val d = UrgentiDemo
    @After fun night() { V3.day = false }

    private fun home(vararg j: String, day: Boolean = false) = paparazzi.snapshot {
        CmPhoneTheme(still = true, day = day) {
            Column(Modifier.fillMaxSize().background(V3.Bg).padding(12.dp)) { PerTeGroupsBody(PerTe.groupsOf(d.items(*j)), d.NOW, emptySet(), null, {}, {}, { _, _ -> }) }
        }
    }
    @Test fun una() = home(d.falla, d.blocca, d.altra)
    @Test fun tre() = home(d.falla, d.fermo, d.scade, d.blocca, d.altra)
    @Test fun treGiorno() = home(d.falla, d.fermo, d.scade, d.blocca, d.altra, day = true)
    @Test fun tre320Font13() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (320 * 2.75).toInt(), fontScale = 1.3f, screenHeight = 3400))
        home(d.falla, d.fermo, d.scade, d.blocca)
    }
    @Test fun sessione() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Column(Modifier.fillMaxSize().background(V3.Bg).padding(12.dp)) {
                PerTeBlock(PerTe.voci(d.items(d.blocca, d.falla), "storefront"), d.NOW, open = true, onToggle = {}, onOpen = {}, onMain = { _, _ -> }, onMaster = {})
            }
        }
    }
}
