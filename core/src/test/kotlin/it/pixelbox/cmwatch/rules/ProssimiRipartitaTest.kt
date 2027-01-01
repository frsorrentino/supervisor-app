package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NeedsYou
import it.pixelbox.cmwatch.contract.NextStep
import it.pixelbox.cmwatch.contract.Outcome
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/**
 * app-prossimi-ripartita-01-01: partito un turno dopo l'esito, i Prossimi del turno prima hanno già avuto la loro risposta e non si mostrano
 * più, né si mandano. Lo stato li tiene fino alla fine del turno. Gli stessi casi di prossimiRipartita.test.ts.
 */
class ProssimiRipartitaTest {
    private val base: State = ContractJson.decodeState(java.io.File("../contract/state-1-question.json").readText())
    private val steps = listOf(NextStep("pubblica la bozza", true), NextStep("rilancia i test"))
    private val done: Session = base.sessions.first { it.name == "field-notes" }.copy(
        state = SessionState.IDLE, needsYou = null, turnBlocking = null, turnStarted = null, lowPriority = null,
        outcome = Outcome("bozza pronta", "Esito: bozza pronta\nProssimi: ! pubblica la bozza · rilancia i test", 100), nextSteps = steps,
    )
    private val again = done.copy(state = SessionState.BUSY, turnStarted = 160, tool = "Bash")
    private fun of(s: Session) = base.copy(sessions = listOf(s), approvals = emptyList(), recap = base.recap.copy(items = emptyList()))
    private fun news(prev: Session, cur: Session) =
        LiveFeed.plan(LiveFeed.Feed(), of(prev), of(cur), emptyList(), 200, LiveFeedTest.IT, ZoneId.of("Europe/Rome")).items.filter { it.key == "s:field-notes" }

    @Test fun theyCountUntilAnotherTurnStarts() {
        assertEquals(steps, NextSteps.of(done))
        assertEquals(steps, NextSteps.of(done.copy(state = SessionState.AWAITING, turnStarted = 40)))
        assertEquals(emptyList<NextStep>(), NextSteps.of(again))
        assertEquals(emptyList<NextStep>(), NextSteps.of(again.copy(state = SessionState.AWAITING)))
    }

    /** Con un messaggio in coda il turno riparte nello stesso secondo dell'esito, e gli orari sono in secondi interi. */
    @Test fun aTurnStartedInTheSameSecondOfTheOutcomeIsAnotherTurn() {
        val queued = again.copy(turnStarted = 100)
        assertEquals(emptyList<NextStep>(), NextSteps.of(queued))
        assertEquals("Bash", SessionDetail.of(queued, Summary.Group.WORKING, null).doing)
        assertEquals("Bash", MasterHome.working(of(queued)).single().detail)
    }

    @Test fun whenTheNewTurnEndsTheNewOnesCome() =
        assertEquals(listOf("committa"), NextSteps.of(again.copy(state = SessionState.IDLE, turnStarted = null, outcome = Outcome("x", "x", 300), nextSteps = listOf(NextStep("committa")))).map { it.text })

    @Test fun theLiveActionsDoNotSendThem() {
        assertEquals(steps.map { it.text }, RecapActions.of(of(done)).map { it.send })
        assertEquals(emptyList<String>(), RecapActions.of(of(again)).map { it.send })
    }

    /** Un `needs-you` a turno in corso: la scheda chiede quello, e non ripropone le voci di prima. */
    @Test fun theOpenCardOfASessionThatAsksDoesNotGiveThem() {
        val ask = NeedsYou("rinnova il certificato", 170)
        assertEquals(steps.map { it.text }, SessionDetail.of(done.copy(needsYou = ask), Summary.Group.WAITING, null).steps)
        assertEquals(emptyList<String>(), SessionDetail.of(again.copy(needsYou = ask), Summary.Group.WAITING, null).steps)
    }

    @Test fun theLiveVoiceSaysTheOutcomeWithoutThem() {
        val before = done.copy(outcome = null, nextSteps = null)
        assertTrue(news(before, done).single().let { it.level == 1 && it.text.contains("pubblica la bozza") })
        assertFalse(news(before, again).single().let { it.level == 1 || it.text.contains("pubblica la bozza") })
    }

    /** L'esito è in coda, la sessione riparte prima che la voce ci arrivi: né la frase né la scheda offrono più quelle voci. */
    @Test fun anOutcomeInTheQueueLosesThemIfTheSessionStartsAgainMeanwhile() {
        val lang = LiveDesk.Lang(LiveFeedTest.IT, LiveDeskTest.WORDS, ZoneId.of("Europe/Rome"))
        fun played(now: Session): Pair<String, List<String>> {
            val t = 1_789_220_000_000L
            val first = LiveDesk.state(LiveDesk.Desk(), of(done.copy(outcome = null, nextSteps = null)), emptyList(), t, lang)
            val queued = LiveDesk.state(first.desk.copy(speaking = true), of(done), emptyList(), t + 1_000, lang)
            val meanwhile = LiveDesk.state(queued.desk, of(now), emptyList(), t + 2_000, lang)
            val silent = LiveDesk.spoken(meanwhile.desk, of(now), t + 3_000, lang)
            val fx = silent.effects + LiveDesk.tick(silent.desk, of(now), t + 60_000, lang).effects
            return fx.filterIsInstance<LiveDesk.Effect.Say>().first().text to fx.filterIsInstance<LiveDesk.Effect.Show>().first { it.card.kind == LiveCard.Kind.OUTCOME }.card.options
        }
        assertEquals("field notes ha finito: bozza pronta. Azioni: uno. pubblica la bozza. due. rilancia i test." to steps.map { it.text }, played(done))
        assertEquals("field notes ha finito: bozza pronta." to emptyList<String>(), played(again))
    }
}
