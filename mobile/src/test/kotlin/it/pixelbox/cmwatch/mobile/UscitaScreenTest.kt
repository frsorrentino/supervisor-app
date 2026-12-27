package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Exit
import it.pixelbox.cmwatch.contract.ExitItem
import it.pixelbox.cmwatch.contract.WaitItem
import it.pixelbox.cmwatch.mobile.ui.*
import it.pixelbox.cmwatch.rules.Uscita
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-pubblica-avanzamento-27-12: il tasto «Pubblica» dopo l'ok, sulla carta e sulla scheda di scelta, e le righe delle uscite in «Esiti di
 * oggi». Gli stessi momenti del banco web: attesa, una tappa su due, ferma, uscita, senza voce del PC, riaperta. Golden da CI.
 */
class UscitaScreenTest {
    private fun dev(dp: Int, h: Int = 1500, locale: String = "it", font: Float = 1f) =
        DeviceConfig.PIXEL_5.copy(locale = locale, screenWidth = (dp * 2.75).toInt(), screenHeight = h, fontScale = font)
    @get:Rule val paparazzi = Paparazzi(deviceConfig = dev(412), theme = "android:Theme.Material.NoActionBar")
    @After fun night() { V3.day = false }

    private val at = 1789210500L
    private fun wait(kind: String, extra: String): WaitItem = ContractJson.json.decodeFromString(WaitItem.serializer(), """
        {"id":"w1","type":"carta","kind":"$kind","label":"decide","label_text":"DECIDI","session":"blog","task":"blog-lavori","title":"Pubblicare la pagina dei lavori",
         "text":"La pagina è pronta: la pubblico su sito e telefono?","at":${at - 300},
         "card":{"what":"La pagina dei lavori nuova, su sito e telefono","where":"sito e telefono","untested":"Il telefono in mano","undo":"si","undo_how":"Si ripubblica la versione di prima"},$extra}""")
    private val ok = """{"label":"Approva","style":"primary","cmd":{"op":"approve","arg":"blog-lavori"}}"""
    private val carta = wait("ok", """"actions":[$ok,{"label":"Chiudi senza ok","style":"secondary","cmd":{"op":"drop","arg":"blog-lavori"}}]""")
    private val answered = wait("ok", """"state":"approved","answered":{"at":$at,"by":"Telefono"}""")
    private val scelta = wait("choice", """"state":"chosen","answered":{"at":$at,"by":"Telefono","choice":"A"},"options":[{"n":1,"label":"A · Elenco","value":"A","recommended":true},{"n":2,"label":"B · Aree","value":"B"}]""")
    private val aperta = wait("choice", """"options":[{"n":1,"label":"A · Elenco","value":"A","recommended":true},{"n":2,"label":"B · Aree","value":"B"}],
        "actions":[{"label":"A · Elenco","style":"primary","recommended":true,"cmd":{"op":"approve","arg":"blog-lavori","choice":"A"}},{"label":"B · Aree","cmd":{"op":"approve","arg":"blog-lavori","choice":"B"}}]""")
    private fun exit(state: String, vararg items: Pair<String, String>) =
        Exit("blog-lavori", "Pagina dei lavori", "blog", at, state, null, items.map { (n, s) -> ExitItem(n, s, at, why = if (s == "ko") "Unit tests" else null) })
    private val half = exit("run", "sito" to "ok", "telefono" to "run")
    private val stopped = exit("ko", "sito" to "ok", "telefono" to "ko")
    private val done = exit("ok", "sito" to "ok", "telefono" to "ok")

    private fun page(day: Boolean = false, content: @Composable () -> Unit) = paparazzi.snapshot { CmPhoneTheme(still = true, day = day) { Box(Modifier.fillMaxSize().background(V3.Bg).padding(14.dp)) { content() } } }
    @Composable private fun card(e: Exit?) = WaitCardBody(carta, exit = e?.let { Uscita.show(it, exitWords()) }, went = true) { _, _ -> }
    @Composable private fun bars() = Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        listOf(Exit("x"), exit("run", "telefono" to "run", "sito" to "run"), half, exit("run", "sito" to "ok", "telefono" to "ko", "release v2.4" to "run"), stopped, done).forEach { UscitaBar(Uscita.show(it, exitWords())) }
    }

    @Test fun cartaAttesa() = page { card(Exit("blog-lavori")) }
    @Test fun cartaMeta() = page { card(half) }
    @Test fun cartaFerma() = page { card(stopped) }
    @Test fun cartaUscita() = page { card(done) }
    @Test fun cartaSenzaVoce() = page { card(null) }
    @Test fun cartaRiaperta() = page { WaitCardBody(answered, exit = Uscita.show(half, exitWords())) { _, _ -> } }
    @Test fun sceltaMeta() = page { SceltaAperta(scelta, waitRows(scelta), exit = Uscita.show(half, exitWords())) { _, _ -> } }
    @Test fun sceltaPartita() = page { SceltaAperta(aperta, waitRows(aperta), exit = Uscita.show(Exit("blog-lavori"), exitWords()), went = true) { _, _ -> } }
    @Test fun tasti() = page { bars() }
    @Test fun tastiGiorno() = page(day = true) { bars() }
    @Test fun tasti320Grande() { paparazzi.unsafeUpdateConfig(deviceConfig = dev(320, 2400, font = 1.3f)); page { bars() } }
    @Test fun tastiInglese() { paparazzi.unsafeUpdateConfig(deviceConfig = dev(412, locale = "en")); page { bars() } }
    @Test fun righe() = page { Column { listOf(half, stopped.copy(task = "b", short = "Ricerca nel catalogo"), done.copy(task = "c", short = "Avvisi del mattino")).forEach { ExitRow(it) } } }

    /** Lo stato scritto qui non deve uscire dalla prova: avvelenerebbe le classi dopo, nella stessa JVM. */
    private fun isolated(body: () -> Unit) { val s = Snapshot.takeMutableSnapshot(); try { s.enter(body) } finally { s.dispose() } }

    @Test fun `la scheda tiene la voce, e un rifiuto del PC la lascia andare`() = isolated {
        val w = ExitWatch()
        assertFalse(w.went)
        w.start(carta, at)
        assertTrue(w.went); assertEquals(carta, w.held); assertEquals(at, w.sentAt)
        w.stop()
        assertFalse(w.went); assertNull(w.held)
    }

    @Test fun fineRestaDetta() {
        val said = mutableListOf<String?>()
        paparazzi.snapshot { CmPhoneTheme(still = true) {
            val seen = remember { ExitWatch().apply { last = done } }
            said += seen.bar(answered, null, at + 900)?.text
            said += remember { ExitWatch() }.bar(answered, null, at + 900)?.text
        } }
        assertEquals("Uscita, sito e telefono", said[0])
        assertNull("una scheda aperta dopo", said[1])
    }

    @Test fun `le parole dell'app sono quelle dei casi`() {
        val words = Json.parseToJsonElement(File("../core/src/test/resources/uscita-cases.json").readText()).jsonObject.getValue("words").jsonObject
        listOf("it" to "values", "en" to "values-en").forEach { (lang, dir) ->
            val xml = File("src/main/res/$dir/strings.xml").readText()
            words.getValue(lang).jsonObject.forEach { (k, v) ->
                val name = "exit_" + k.replace(Regex("[A-Z]")) { "_" + it.value.lowercase() }
                val said = Regex("""<string name="$name">(.*?)</string>""").find(xml)?.groupValues?.get(1)?.removeSurrounding("\"")?.replace("\\'", "'")
                assertEquals("$lang $k", v.jsonPrimitive.content, said)
            }
        }
    }
}
