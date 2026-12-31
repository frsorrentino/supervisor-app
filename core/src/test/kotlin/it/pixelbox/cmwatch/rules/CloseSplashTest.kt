package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Franz, 08/10 18:06: chiusa una sessione, la sua pagina spariva e compariva la home; «non voglio pagine che scompaiono».
// Variante A (18:29): un pannello sopra la pagina dice che si sta chiudendo, poi che è chiusa, e dopo 3 s si torna alla home.
class CloseSplashTest {
    private fun s(n: String, st: SessionState, since: Long = 100) = Session(id = n, name = n, account = "personale", project = n, state = st, since = since)
    private val sent = CloseSplash.Leaving("kb", sentAt = 1_000, cmd = "c1")

    // app-chiudi-subito-02-12 (contratto 1.170): il tetto di una chiusura armata è closing.deadline; 180 s solo senza.
    @Test fun anArmedCloseIsSlowOnlyAfterItsDeadline() {
        val force = CloseSplash.Leaving("kb", sentAt = 1_000, cmd = "c1", force = true)
        val armed = s("kb", SessionState.BUSY).copy(closing = it.pixelbox.cmwatch.contract.Closing("force", at = 1_000, deadline = 1_060))
        assertEquals(60L, CloseSplash.cap(armed, force))
        val slowAt = 1_000 + 60 + CloseSplash.SLOW_S
        assertEquals(false, (CloseSplash.of("kb", listOf(armed), force, null, slowAt - 1, delivered = true) as CloseSplash.Phase.Closing).slow)
        assertEquals(true, (CloseSplash.of("kb", listOf(armed), force, null, slowAt, delivered = true) as CloseSplash.Phase.Closing).slow)
        // Senza closing.deadline vale il tetto di prima, 180 s; quella vista resta nella chiusura quando closing sparisce.
        assertEquals(CloseSplash.FORCE_S, CloseSplash.cap(s("kb", SessionState.BUSY), force))
        assertEquals(1_060L, CloseSplash.deadlineToKeep(armed, force))
        assertEquals(null, CloseSplash.deadlineToKeep(armed, force.copy(deadline = 1_060)))
        assertEquals(60L, CloseSplash.cap(s("kb", SessionState.BUSY), force.copy(deadline = 1_060)))
        // Passata la sua scadenza, viva e senza closing: la chiusura non è riuscita.
        val late = CloseSplash.of("kb", listOf(s("kb", SessionState.BUSY)), force.copy(deadline = 1_060), null, slowAt, delivered = true)
        assertEquals(CloseSplash.Phase.Refused("kb", "", late = true), late)
    }

    @Test fun aLiveSessionWithoutExitShowsNothing() =
        assertNull(CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), leaving = null, lastSeen = null, now = 1_010))

    @Test fun afterExitTheSessionIsClosingUntilThePcConfirms() {
        val p = CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), sent, lastSeen = null, now = 1_002, delivered = false)
        assertEquals(CloseSplash.Phase.Closing("kb", sentAt = 1_000, delivered = false, slow = false), p)
        val d = CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), sent, lastSeen = null, now = 1_004, delivered = true)
        assertEquals(CloseSplash.Phase.Closing("kb", sentAt = 1_000, delivered = true, slow = false), d)
    }

    // Dal vivo 08/10 19:29: dopo /exit Claude Code chiedeva cosa fare dei lavori in background, e il pannello copriva la
    // domanda. Finché la sessione chiede, il pannello si fa da parte; risposto, torna.
    @Test fun aQuestionAfterExitShowsTheQuestionNotThePanel() {
        val q = it.pixelbox.cmwatch.contract.Question(
            id = "q1", kind = it.pixelbox.cmwatch.contract.QuestionKind.ASK, text = "Background tasks are running",
            options = listOf(it.pixelbox.cmwatch.contract.Option(3, "Stay")), tier = it.pixelbox.cmwatch.contract.Tier.LOW, askedAt = 1_010,
        )
        assertNull(CloseSplash.of("kb", listOf(s("kb", SessionState.WAITING).copy(question = q)), sent, lastSeen = null, now = 1_030, delivered = true))
    }

    @Test fun aClosingThatTakesLongerThanUsualSaysSo() {
        val p = CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), sent, lastSeen = null, now = 1_000 + CloseSplash.SLOW_S, delivered = true)
        assertEquals(true, (p as CloseSplash.Phase.Closing).slow)
    }

    @Test fun goneAfterMyExitIsClosedByMeAtItsLastSighting() =
        assertEquals(
            CloseSplash.Phase.Closed("kb", at = 1_003, byMe = true),
            CloseSplash.of("kb", listOf(s("kb", SessionState.GONE, since = 1_003)), sent, lastSeen = null, now = 1_005),
        )

    @Test fun vanishedAfterMyExitIsClosedByMe() =
        assertEquals(
            CloseSplash.Phase.Closed("kb", at = 1_003, byMe = true),
            CloseSplash.of("kb", emptyList(), sent, lastSeen = s("kb", SessionState.GONE, since = 1_003), now = 1_005),
        )

    // Chiusa per conto suo resta con «Riapri» (03/10 19:57); quando esce dallo stato, il pannello dice che non l'hai chiusa tu.
    @Test fun goneOnItsOwnStaysAsAPage() =
        assertNull(CloseSplash.of("kb", listOf(s("kb", SessionState.GONE)), leaving = null, lastSeen = null, now = 1_005))

    @Test fun vanishedOnItsOwnIsClosedNotByMe() =
        assertEquals(
            CloseSplash.Phase.Closed("kb", at = 1_005, byMe = false),
            CloseSplash.of("kb", emptyList(), leaving = null, lastSeen = s("kb", SessionState.IDLE, since = 900), now = 1_005),
        )

    @Test fun anotherSessionsExitDoesNotCount() =
        assertNull(CloseSplash.of("atlas", listOf(s("atlas", SessionState.IDLE)), sent, lastSeen = null, now = 1_005))

    @Test fun neverSeenAndMissingFallsBackToNow() =
        assertEquals(CloseSplash.Phase.Closed("kb", at = 1_005, byMe = false), CloseSplash.of("kb", emptyList(), null, lastSeen = null, now = 1_005))

    // app-chiudi-esito-04-11: il Chiudi rifiutato dice perché, e il pannello resta finché non lo togli. Gli stessi casi della web.
    @Test fun aRefusedExitShowsTheReasonInsteadOfClosing() =
        assertEquals(CloseSplash.Phase.Refused("kb", "resta aperta"), CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), sent.copy(refused = "resta aperta"), null, now = 1_002))

    @Test fun goneAnywayAfterARefusalIsClosed() =
        assertEquals(CloseSplash.Phase.Closed("kb", at = 1_003, byMe = true), CloseSplash.of("kb", listOf(s("kb", SessionState.GONE, 1_003)), sent.copy(refused = "x"), null, now = 1_005))

    @Test fun readsTheBackgroundRefusalTheRelaySendsToday() =
        assertEquals(listOf(CloseSplash.Refusal("kb", "background", "a job is running in the background")), CloseSplash.refusals("ERR kb not closed: a job is running in the background"))

    @Test fun readsOnlyTheRefusedLinesOfACloseWithNames() =
        assertEquals(listOf(CloseSplash.Refusal("atlas-shop", "busy", "it is working")), CloseSplash.refusals("closed: field-notes\natlas-shop not closed: it is working"))

    @Test fun anUnknownReasonHasNoKind() =
        assertEquals(listOf(CloseSplash.Refusal("kb", null, "something else")), CloseSplash.refusals("kb not closed: something else"))

    // Contratto 1.120: «Chiudi quando finisce» e «Chiudi comunque» solo dove il relay arma la chiusura.
    @Test fun aQuestionWaitingCanBeArmedAnAttachedSessionCannot() {
        assertEquals(true, CloseSplash.refusals("kb not closed: a question is waiting").single().armable)
        assertEquals(false, CloseSplash.refusals("kb not closed: it is attached to a terminal").single().armable)
    }

    // Relay 0.8.196 (app-chiudi-scheda-20-11): l'esito della chiusura in italiano; l'inglese resta per i relay di prima.
    @Test fun readsTheItalianRefusalsOfTheRelay() {
        assertEquals(
            listOf(
                CloseSplash.Refusal("atlas-shop", "busy", "sta lavorando"), CloseSplash.Refusal("kb", "question", "c'è una domanda in attesa"),
                CloseSplash.Refusal("notes", "background", "c'è un lavoro in sottofondo"), CloseSplash.Refusal("old", "gone", "non è in esecuzione"),
                CloseSplash.Refusal("stuck", null, "non si riesce a fermarla"),
            ),
            CloseSplash.refusals(
                "chiusa: field-notes\natlas-shop non chiusa: sta lavorando\nkb non chiusa: c'è una domanda in attesa\n" +
                    "notes non chiusa: c'è un lavoro in sottofondo\nold non chiusa: non è in esecuzione\nstuck non chiusa: non si riesce a fermarla",
            ),
        )
        assertEquals(listOf(true, true, true), CloseSplash.refusals("a non chiusa: sta lavorando\nb non chiusa: c'è una domanda in attesa\nc non chiusa: c'è un lavoro in sottofondo").map { it.armable })
        assertEquals("gone", CloseSplash.refusals("old not closed: it is not running").single().kind)
        assertEquals(emptyList<CloseSplash.Refusal>(), CloseSplash.refusals("kb si chiude appena finisce"))
    }

    // app-chiudi-subito-02-12: il tetto è closing.deadline (1_181), non più 180 s fissi dalla richiesta.
    @Test fun aForcedCloseIsNotSlowBeforeIts180s() {
        val f = sent.copy(force = true)
        // Armata dal relay (contratto 1.120): closing force finché non si chiude.
        val busy = s("kb", SessionState.BUSY).copy(closing = it.pixelbox.cmwatch.contract.Closing("force", at = 1_001, deadline = 1_181))
        assertEquals(false, (CloseSplash.of("kb", listOf(busy), f, null, now = 1_000 + CloseSplash.FORCE_S, delivered = true) as CloseSplash.Phase.Closing).slow)
        assertEquals(false, (CloseSplash.of("kb", listOf(busy), f, null, now = 1_181 + CloseSplash.SLOW_S - 1, delivered = true) as CloseSplash.Phase.Closing).slow)
        assertEquals(true, (CloseSplash.of("kb", listOf(busy), f, null, now = 1_181 + CloseSplash.SLOW_S, delivered = true) as CloseSplash.Phase.Closing).slow)
    }

    // Contratto 1.155 (app-chiudi-salva-19-11): «Salva e chiudi» segue i passi del relay e dice com'è finita. Come la web.
    private val saving = sent.copy(save = true)
    private fun armed(mode: String) = s("kb", SessionState.IDLE).copy(closing = it.pixelbox.cmwatch.contract.Closing(mode, at = 1_001, deadline = if (mode == "save") 1_181 else null))

    @Test fun closingModeSaveIsWritingTheHandoffExitIsClosing() {
        assertEquals(null, (CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), saving, null, 1_002) as CloseSplash.Phase.Closing).step)
        assertEquals("save", (CloseSplash.of("kb", listOf(armed("save")), saving, null, 1_010) as CloseSplash.Phase.Closing).step)
        assertEquals("exit", (CloseSplash.of("kb", listOf(armed("exit")), saving, null, 1_020) as CloseSplash.Phase.Closing).step)
        assertNull((CloseSplash.of("kb", listOf(armed("save")), sent, null, 1_010) as CloseSplash.Phase.Closing).step)
    }

    @Test fun aSaveIsNotSlowBeforeIts180Seconds() {
        assertEquals(false, (CloseSplash.of("kb", listOf(armed("save")), saving, null, 1_000 + CloseSplash.FORCE_S) as CloseSplash.Phase.Closing).slow)
        assertEquals(true, (CloseSplash.of("kb", listOf(armed("save")), saving, null, 1_181 + CloseSplash.SLOW_S) as CloseSplash.Phase.Closing).slow)
    }

    @Test fun goneWithAHandoffSaysWhereItIs() {
        val g = s("kb", SessionState.GONE, 1_050).copy(closed = it.pixelbox.cmwatch.contract.ClosedState(at = 1_050, handoff = true, file = "docs/handoff-2026-11-20.md"))
        assertEquals(CloseSplash.Phase.Closed("kb", 1_050, byMe = true, save = true, handoff = true, file = "docs/handoff-2026-11-20.md"), CloseSplash.of("kb", listOf(g), saving, null, 1_060))
    }

    @Test fun goneAfterTheSaveExpiredCarriesTheReason() {
        val g = s("kb", SessionState.GONE, 1_190).copy(closed = it.pixelbox.cmwatch.contract.ClosedState(at = 1_190, reason = "salvataggio scaduto"))
        assertEquals(CloseSplash.Phase.Closed("kb", 1_190, byMe = true, save = true, reason = "salvataggio scaduto"), CloseSplash.of("kb", listOf(g), saving, null, 1_200))
    }

    // Contratto 1.169 (issue #5 di supervisor, app-chiusura-esito-02-12): una chiusura armata che non riesce. Il relay toglie closing
    // e scrive close_failed col motivo; il pannello restava su «Salvo» per sempre. Ora dice che non si è chiusa e perché, e senza
    // motivo lo dice dopo la scadenza. Gli stessi casi della web.
    // La fixture del relay porta solo `v` e la sessione, non uno stato intero.
    private val failed: Session = ContractJson.json.run {
        val root = parseToJsonElement(java.io.File("../contract/close-failed-sample.json").readText()).jsonObject
        decodeFromJsonElement(Session.serializer(), root.getValue("sessions").jsonArray.single())
    }
    private val failedAt = 1_795_000_000L
    private val failedWhy = "«atlas-shop» è aperta in una finestra, ma da qui non posso chiudere la sua scheda (la sua scheda divide la finestra con " +
        "altre 1, e il Terminale chiude solo finestre intere): non la chiudo. Chiudi a mano la sua scheda del Terminale."
    private fun asked(sentAt: Long, save: Boolean = true, force: Boolean = false) = CloseSplash.Leaving("atlas-shop", sentAt, cmd = "c1", save = save, force = force)

    @Test fun theRelaysFixtureCarriesTheFailure() =
        assertEquals(it.pixelbox.cmwatch.contract.CloseFailed(failedAt, failedWhy), failed.closeFailed)

    @Test fun aFailedSaveSaysWhyInsteadOfStayingOnSalvo() =
        assertEquals(CloseSplash.Phase.Refused("atlas-shop", failedWhy), CloseSplash.of("atlas-shop", listOf(failed), asked(failedAt - 60), null, failedAt + 2, delivered = true))

    @Test fun aFailedForceSaysWhyToo() =
        assertEquals(CloseSplash.Phase.Refused("atlas-shop", failedWhy), CloseSplash.of("atlas-shop", listOf(failed), asked(failedAt - 30, save = false, force = true), null, failedAt + 2, delivered = true))

    // Fra l'orologio del PC e quello del telefono qualche secondo di differenza: un close_failed di poco prima della richiesta conta.
    @Test fun aFailureAFewSecondsBeforeTheRequestByThePcClockCounts() =
        assertEquals(CloseSplash.Phase.Refused("atlas-shop", failedWhy), CloseSplash.of("atlas-shop", listOf(failed), asked(failedAt + 3), null, failedAt + 10, delivered = true))

    // Il close_failed di un tentativo di prima resta nello stato finché il relay non prende la richiesta nuova: non conta.
    @Test fun theFailureOfAnEarlierCloseDoesNotCount() =
        assertEquals(
            CloseSplash.Phase.Closing("atlas-shop", failedAt + 600, delivered = true, slow = false, save = true),
            CloseSplash.of("atlas-shop", listOf(failed), asked(failedAt + 600), null, failedAt + 602, delivered = true),
        )

    // Mai insieme a closing: riarmata dal relay, si sta chiudendo.
    @Test fun armedAgainItIsClosing() {
        val again = failed.copy(closing = it.pixelbox.cmwatch.contract.Closing("save", at = failedAt + 5, deadline = failedAt + 185))
        assertEquals("save", (CloseSplash.of("atlas-shop", listOf(again), asked(failedAt - 60), null, failedAt + 10, delivered = true) as CloseSplash.Phase.Closing).step)
    }

    // Senza close_failed (un relay prima della 0.8.232, o il motivo scaduto dopo un'ora): presa dal PC e oltre la scadenza, senza
    // closing né closed, la chiusura non è riuscita.
    @Test fun pastTheDeadlineWithoutClosingTheCloseFailed() {
        val p = CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), saving, null, 1_000 + CloseSplash.FORCE_S + CloseSplash.SLOW_S, delivered = true)
        assertEquals(CloseSplash.Phase.Refused("kb", "", late = true), p)
    }

    @Test fun beforeTheDeadlineOrStillArmedItIsClosing() {
        assertEquals(false, (CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), saving, null, 1_000 + CloseSplash.FORCE_S, delivered = true) as CloseSplash.Phase.Closing).slow)
        assertEquals(true, (CloseSplash.of("kb", listOf(armed("save")), saving, null, 1_181 + CloseSplash.SLOW_S, delivered = true) as CloseSplash.Phase.Closing).slow)
    }

    // Il PC non ha mai risposto (spento, senza rete): ci mette più del solito, non è detto che non riesca.
    @Test fun notDeliveredItIsOnlySlow() =
        assertEquals(true, (CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), saving, null, 1_000 + CloseSplash.FORCE_S + CloseSplash.SLOW_S, delivered = false) as CloseSplash.Phase.Closing).slow)

    // Un /exit semplice non è armato: niente scadenza, resta «più del solito».
    @Test fun aPlainExitHasNoDeadline() =
        assertEquals(true, (CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), sent, null, 1_000 + CloseSplash.FORCE_S + CloseSplash.SLOW_S, delivered = true) as CloseSplash.Phase.Closing).slow)

    // Chiusa a mano dopo il motivo: il pannello dice che è chiusa.
    @Test fun closedByHandAfterTheFailureIsClosed() =
        assertEquals(
            CloseSplash.Phase.Closed("atlas-shop", at = failedAt + 100, byMe = true, save = true),
            CloseSplash.of("atlas-shop", listOf(failed.copy(state = SessionState.GONE, since = failedAt + 100)), asked(failedAt - 60), null, failedAt + 110),
        )

    // app-riapre-chiusa-31-12 (Franz 31/12 18:20: «dopo tempo riapro supervisor, questo si apre con la schermata della sessione che si sta chiudendo, nonostante si sia
    // già chiusa da tempo»): la schermata di chiusura è per chi ha appena chiuso e sta guardando. Gli stessi casi di closeSplash.test.ts.
    @Test fun withoutHavingSeenItAliveInThisVisitThereIsNoClosedPanel() {
        assertNull(CloseSplash.of("kb", emptyList(), null, null, now = 5_000, watched = false))
        assertNull(CloseSplash.of("kb", emptyList(), null, s("kb", SessionState.GONE, 900), now = 5_000, watched = false))
        assertNull(CloseSplash.of("kb", listOf(s("kb", SessionState.GONE, 900)), sent, null, now = 5_000, delivered = true, watched = false))
        // Vista viva, o chiusa da qui, resta com'era.
        assertEquals(CloseSplash.Phase.Closed("kb", at = 5_000, byMe = false), CloseSplash.of("kb", emptyList(), null, null, now = 5_000, watched = true))
        assertEquals(true, CloseSplash.of("kb", listOf(s("kb", SessionState.IDLE)), sent, null, now = 1_002, watched = false) is CloseSplash.Phase.Closing)
    }

    @Test fun onlyWhatArrivesWhileLookingCounts() {
        val w = CloseSplash.Watched()
        w.seen(listOf("kb"), 100); assertEquals(false, w.has("kb", null)) // app non a schermo
        w.start(200); w.seen(listOf("kb"), 150); assertEquals(false, w.has("kb", null)) // la copia salvata dello stato, di prima
        assertEquals(false, w.informed(150)); assertEquals(true, w.informed(200)); assertEquals(false, w.informed(null))
        w.seen(listOf("kb"), 200); assertEquals(true, w.has("kb", null))
        w.seen(emptyList(), 230); assertEquals(true, w.has("kb", null)) // uscita adesso: la schermata serve
        w.stop(); w.start(900); assertEquals(false, w.has("kb", null)) // tornati dopo: no
        w.touch("kb"); assertEquals(true, w.has("kb", null)) // appena nata da qui, non ancora nello stato
    }

    @Test fun aCloseAskedInThisVisitCountsOneFromBeforeDoesNot() {
        val w = CloseSplash.Watched().apply { start(900) }
        assertEquals(true, w.has("kb", sent.copy(sentAt = 950)))
        assertEquals(false, w.has("kb", sent.copy(sentAt = 850)))
        assertEquals(false, w.has("blog", sent.copy(sentAt = 950)))
    }

    @Test fun itGoesHomeWhenItEndedWhileNobodyWasLooking() {
        assertEquals(true, CloseSplash.goesHome(null, informed = true, watched = false, openedAlive = false))
        assertEquals(false, CloseSplash.goesHome(null, informed = false, watched = false, openedAlive = true)) // lo stato fresco non è ancora arrivato
        assertEquals(false, CloseSplash.goesHome(null, informed = true, watched = true, openedAlive = true)) // c'è la schermata di chiusura
        assertEquals(true, CloseSplash.goesHome(s("kb", SessionState.GONE), informed = true, watched = false, openedAlive = true))
        assertEquals(false, CloseSplash.goesHome(s("kb", SessionState.GONE), informed = true, watched = false, openedAlive = false)) // aperta dal menu «Chiuse»
        assertEquals(false, CloseSplash.goesHome(s("kb", SessionState.IDLE), informed = true, watched = false, openedAlive = true))
    }
}
