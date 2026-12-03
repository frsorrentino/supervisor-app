package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.Suggestion
import it.pixelbox.cmwatch.mobile.ui.*
import it.pixelbox.cmwatch.rules.Suggestions
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-avvisi-posizione-02-12, proposta B (la consigliata, 03/12; Franz 02/12 19:18: «Vorrei che mostrassi il testo dell'head up nell'app.
 * Accompagnato da un suggerimento per rimediare e i tasti: Accetta, Scarta, Parliamone»): la fascia «Avvisi e suggerimenti» in cima alla
 * home, con le note «Heads up» del contratto 1.172 (le due della fixture del relay) e i suggerimenti della master; e in Bacheca i
 * suggerimenti aperti coi primi tre e «Altri N».
 */
class AvvisiBandTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")

    private val notes = Json.parseToJsonElement(File("../contract/suggestion-heads-up.json").readText()).jsonObject.getValue("suggestions").jsonArray
        .map { ContractJson.json.decodeFromJsonElement(Suggestion.serializer(), it) }
    private val now = notes.maxOf { it.at } + 13 * 60
    private val idea = Suggestion("sg-idea", "idea", "idea:ledger", "Lancia ledger-api sulla fase 3: la 2 è verde da stamattina.", at = now - 7200, rank = 4, source = "master")
    private val choice = Suggestion("sg-choice", "choice", "choice:privacy", "Informativa privacy di orbit-docs: versione breve o completa?", at = now - 2400, rank = 2, source = "master", options = listOf("Breve", "Completa"))
    private val cleanup = Suggestion("sg-clean", "cleanup", "cleanup:atlas", "Chiudi atlas-shop: è ferma da tre giorni e il suo compito è chiuso.", at = now - 2400, rank = 5, source = "script")
    private val recurring = Suggestion("sg-rec", "recurring", "recurring:ci", "Chiedi spesso com'è andata la CI di storefront: la aggiungo ai Ricorrenti?", at = now - 3000, rank = 6, source = "master")

    private fun visible(xs: List<Suggestion>) = Suggestions.visible(State(v = 1, ts = now, host = "pc", sessions = emptyList(), suggestions = xs), emptySet(), now)

    // Nell'app la fascia è la sottosezione di Sessioni con la freccia (03/12): i provini la disegnano così, aperta o chiusa.
    // La settimana dei suggerimenti (Kpi13) in piccolo nella riga del titolo: 6 accettati su 10, il 60 %.
    private val week = it.pixelbox.cmwatch.contract.KpiSuggestions(accepted = 6, discussed = 2, later = 1, never = 1)
    private fun band(xs: List<Suggestion>, at: Int = 0, shut: Boolean = false) = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Column(Modifier.background(V3.Bg).padding(12.dp)) { AvvisiBand(visible(xs), now, { _, _, _ -> }, startAt = at, open = !shut, onToggle = {}, week = week) }
        }
    }

    // Il mazzo (app-suggerimenti-mazzo-03-12, lo Swipe deck): in cima la prima nota intera, atlas-shop e da quanto, il testo, il rimedio,
    // Accetta col velo ambra, Parliamone, Scarta; sotto spuntano le altre due, più piccole e più scure; accanto al titolo «1/3».
    @Test fun fasciaNotaAperta() = band(notes + idea)
    // Lanciata la prima: in cima l'altra nota, «2/3», e la prima in fondo al mazzo.
    @Test fun fasciaSecondaAperta() = band(notes + idea, at = 1)
    // Una scelta della master aperta: le sue opzioni al posto di Accetta, poi Parliamone e Scarta; niente rimedio.
    @Test fun fasciaScelta() = band(listOf(choice, cleanup, idea))

    // In inglese le stesse misure: «Notices and suggestions», Accept, Let's talk, Discard.
    @Test fun fasciaInglese() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "en"))
        band(notes + idea)
    }

    // A 320 dp, la larghezza più stretta: i tre tasti vanno a capo interi, il testo resta su righe piene.
    @Test fun fasciaStretta() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (320 * 2.75).toInt()))
        band(notes + idea)
    }

    // Chiusa (app-avvisi-posizione-02-12, 03/12): resta la riga col titolo, «60%» con la sua barra, il numero e la freccia in giù.
    @Test fun fasciaChiusa() = band(notes + idea, shut = true)
    // Tutta la coda nel mazzo, non più in Bacheca: cinque voci, le note prima, «1/5»; spuntano le due sotto.
    @Test fun fasciaAltri() = band(notes + listOf(idea, cleanup, recurring))

    // In Bacheca i suggerimenti si aprono da soli coi primi tre; il resto con «Altri 2».
    @Test fun bachecaAltri() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            Column(Modifier.background(V3.Bg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SuggestionsCard(visible(notes + listOf(idea, cleanup, recurring))) { _, _, _ -> }
            }
        }
    }
}
