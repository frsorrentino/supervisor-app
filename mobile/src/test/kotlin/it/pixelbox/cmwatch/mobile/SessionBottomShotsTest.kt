package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NextStep
import it.pixelbox.cmwatch.contract.Option
import it.pixelbox.cmwatch.contract.Outcome
import it.pixelbox.cmwatch.contract.Question
import it.pixelbox.cmwatch.contract.QuestionKind
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.Tier
import it.pixelbox.cmwatch.contract.TranscriptEntry
import it.pixelbox.cmwatch.contract.TranscriptTurn
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.MenuActions
import it.pixelbox.cmwatch.mobile.ui.PageHeader
import it.pixelbox.cmwatch.mobile.ui.SessionSheet
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import it.pixelbox.cmwatch.rules.ChatFeed
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * In basso nella sessione (app-posizioni-sistema-27-11 gruppo 3), a 360 dp e ferma, con la testata vera della pagina e la riga di icone del
 * gruppo 2. Gli stati: la riga delle Azioni con due chip sopra il campo e l'anellino al 18 % nel campo; il campo scritto a mano, con la riga
 * nascosta e l'anellino che resta; il contesto al 72 %, col chip ambra «Contesto 72% · Handoff» per primo e l'anellino ambra. Da
 * app-prossimi-concatenabili-01-12 (Franz 01/12: «ora i tasti per i suggerimenti non si possono più concatenare»): toccata un'azione, la
 * riga resta, quella nel campo ha la spunta e l'altra si tocca ancora; toccate tutte e due, accodate con «e poi», tutte e due con la
 * spunta. Golden da CI.
 */
class SessionBottomShotsTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (360 * 2.75).toInt(), screenHeight = (780 * 2.75).toInt()),
        theme = "android:Theme.Material.NoActionBar",
    )
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})
    private val menu = MenuActions(null, "", false, {}, {}, {}, {}, {})

    @Composable private fun sheet(context: Int, typed: String = "", next: List<NextStep>? = null, ask: Question? = null) {
        // La sessione ferma della fixture, senza il suggerito del terminale: nel campo vuoto resta «Scrivi a field-notes».
        val s = st.sessions.first { it.state == SessionState.IDLE }.let { x ->
            x.copy(context = context, suggestion = null, outcome = next?.let { Outcome("carrello rifatto", "", st.ts - 500) } ?: x.outcome, nextSteps = next, question = ask, state = if (ask == null) x.state else SessionState.AWAITING)
        }
        val t = st.ts - 600
        val entries = listOf(
            TranscriptEntry("u1.0", "user", text = "Il carrello sul telefono: quale delle due costruisco?", at = t, origin = "phone"),
            TranscriptEntry(
                "a1.0", "assistant",
                text = "Il carrello sul telefono è rifatto dopo la tua nota sul primo giro. La A tiene il riepilogo in alto, la B mette totale e Paga in una barra in fondo.\n\nProssimi: scegli B e prosegui · mostrami le due varianti",
                at = t + 40, turn = TranscriptTurn(t, t + 45, 4020, 130),
            ),
        )
        CmPhoneTheme(still = true) {
            SessionSheet(
                s, st.ts, emptyList(), 120, none, choices = st.choices, ops = st.ops, canAttach = true,
                feed = ChatFeed.merge(entries, emptyList()),
                appBar = { PageHeader(s.name, st.sessions, 3, st.ts, {}, {}, menu) },
                draftState = mutableStateOf(typed), perTeCount = 2, newResults = 1,
            )
        }
    }

    @Test fun azioniEAnellino() = paparazzi.snapshot { sheet(18) }
    @Test fun campoScritto() = paparazzi.snapshot { sheet(18, typed = "va bene la B, prosegui") }
    @Test fun azioneToccata() = paparazzi.snapshot { sheet(18, typed = "scegli B e prosegui") }
    @Test fun dueAzioniToccate() = paparazzi.snapshot { sheet(18, typed = "scegli B e prosegui e poi mostrami le due varianti") }
    /** app-prossimi-scheda-01-01: «Approva» ha la sua scheda e la apre; con un'altra azione già nel campo resta un tasto. */
    @Test fun prossimoConLaScheda() = paparazzi.snapshot {
        sheet(18, typed = "mostrami le due varianti", next = listOf(NextStep("Approva", true, "w0123456789"), NextStep("mostrami le due varianti")))
    }
    /** app-note-supervisor-01-01: un permesso senza «Type something.»: «Invia» spento, il testo resta e sotto si legge perché. */
    @Test fun campoSoloVoci() = paparazzi.snapshot {
        sheet(18, typed = "prima cambia il titolo", ask = Question("q1", QuestionKind.PERMISSION, "Posso pubblicare la bozza?", listOf(Option(1, "Sì"), Option(2, "No")), Tier.MEDIUM, st.ts - 60, foot = listOf("chat")))
    }
    @Test fun contesto72() = paparazzi.snapshot { sheet(72) }
}
