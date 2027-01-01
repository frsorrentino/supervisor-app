package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NextStep
import it.pixelbox.cmwatch.contract.Outcome
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.TranscriptEntry
import it.pixelbox.cmwatch.contract.TurnBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * app-prossimi-scheda-01-01: un Prossimo che nomina una scheda non mostra l'id, apre la scheda e sparisce quando si chiude. I casi sono gli
 * stessi di prossimiScheda.test.ts.
 */
class NextStepsRowTest {
    private val cases = Json.parseToJsonElement(javaClass.getResource("/prossimi-cases.json")!!.readText()).jsonArray.map { it.jsonObject }
    private val a = "w0123456789"
    private val b = "wabcdef0123"
    private val base: State = ContractJson.decodeState(java.io.File("../contract/state-1-question.json").readText())
    private val s0: Session = base.sessions.first { it.name == "field-notes" }.copy(state = SessionState.IDLE, needsYou = null, turnBlocking = null, outcome = Outcome("x", "x", 50))
    private val steps = listOf(NextStep("Approva", true, a), NextStep("Approva", true, b), NextStep("rilancia i test"))

    private fun step(o: JsonObject) = NextStep(o["text"]!!.jsonPrimitive.content, o["blocking"]!!.jsonPrimitive.boolean, o["wid"]?.jsonPrimitive?.contentOrNull)

    @Test fun theSharedCases() {
        assertEquals(10, cases.size)
        cases.forEach { c ->
            val st = c["stato"]!!.takeIf { it !is JsonNull }?.jsonObject
            assertEquals(
                c["caso"]!!.jsonPrimitive.content, c["riga"]!!.jsonArray.map { step(it.jsonObject) },
                NextSteps.row(c["testo"]!!.jsonPrimitive.content, c["alle"]!!.jsonPrimitive.long, st?.get("outcome_at")?.jsonPrimitive?.long, st?.get("next_steps")?.jsonArray?.map { step(it.jsonObject) }),
            )
        }
    }

    @Test fun withoutTheTimeOfTheMessageTheTextCounts() =
        assertEquals(listOf(NextStep("prova")), NextSteps.row("Fatto.\nProssimi: prova", null, 9, emptyList()))

    @Test fun aStateWithoutStepsHasThemAllClosed() =
        assertEquals(emptyList<NextStep>(), NextSteps.row("Fatto.\nProssimi: ! Approva #$a", 5, 9, null))

    @Test fun theIdDoesNotCountInTheFortyCharacters() {
        val x = "x".repeat(NextSteps.MAX_CHARS)
        assertEquals(listOf(NextStep(x, false, a)), NextSteps.row("Fatto.\nProssimi: $x #$a", 5, null, null))
        assertEquals(emptyList<NextStep>(), NextSteps.row("", 5, 9, listOf(NextStep(x + "y"))))
    }

    @Test fun aStepWithACardIsNeverAmongTheOnesToSend() {
        val p = NextSteps.parse("Fatto.\nProssimi: ! Approva #$a · rilancia i test")
        assertEquals("Fatto.", p.text)
        assertEquals(listOf("rilancia i test"), p.steps)
        assertEquals(emptySet<String>(), p.blocking)
    }

    @Test fun twoCardsWithTheSameWordsStayTwoEachInItsPlace() {
        val row = listOf(steps[0], steps[2], steps[1])
        assertEquals(row, NextSteps.withCards(row, listOf("rilancia i test")))
        assertEquals(listOf(steps[0], steps[1]), NextSteps.withCards(row, emptyList()))
    }

    @Test fun theSameCardTwiceIsOneButtonForEachWord() =
        assertEquals(listOf("Approva", "Scarta"), NextSteps.row("Fatto.\nProssimi: ! Approva #$a · Approva #$a · Scarta #$a", 5, null, null).map { it.text })

    @Test fun okDoesNotSendIt() = assertNull(AttentionQueue.okOf(s0.copy(turnBlocking = TurnBlocking("Approva", 50), nextSteps = steps)))

    @Test fun theSessionCardDoesNotGiveItAsText() =
        assertEquals(listOf("rilancia i test"), SessionDetail.of(s0.copy(state = SessionState.WAITING, question = null, nextSteps = steps), Summary.Group.WAITING, null).steps)

    @Test fun theActionsOfTheLiveVoiceDoNotSendIt() {
        val st = base.copy(sessions = listOf(s0.copy(nextSteps = steps)), recap = base.recap.copy(items = emptyList()))
        assertEquals(listOf("rilancia i test"), RecapActions.of(st).map { it.send })
    }

    @Test fun theMasterSheetDoesNotSendIt() =
        assertEquals(listOf("prova"), MasterHome.hero(listOf(TranscriptEntry("1", "assistant", "Esito: pronto\nProssimi: ! Approva #$a · prova", 6)), s0.copy(outcome = null))!!.steps)

    @Test fun theTerminalSuggestionWithAnIdIsNotReadInTheField() {
        assertNull(NextSteps.box(emptyList(), "Approva #$a", "", unite = true).field)
        assertNull(NextSteps.box(listOf("prova"), "Approva #$a", "", unite = true).field)
        assertEquals("Committa", NextSteps.box(emptyList(), "Committa", "", unite = true).field)
    }

    /** Il link di una scheda è quello che l'app apre già dai messaggi. */
    @Test fun theLinkOfACardOpensThatCard() = assertEquals(a, TiAspetta.waitOf(TiAspetta.link(a)))
}
