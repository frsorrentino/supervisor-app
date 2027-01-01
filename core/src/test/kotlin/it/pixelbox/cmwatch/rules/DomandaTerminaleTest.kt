package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Elicitation
import it.pixelbox.cmwatch.contract.Question
import it.pixelbox.cmwatch.transport.Transport
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * app-domanda-terminale-01-01 (contratto 1.200): una domanda MCP rimasta nel terminale e il permesso che ci sta sotto. L'esempio è
 * quello di supervisor, uguale; gli stessi casi in domandaTerminale.test.ts.
 */
class DomandaTerminaleTest {
    private val fx = ContractJson.json.parseToJsonElement(File("../contract/elicitation-terminal.json").readText()).jsonObject
    private val e = ContractJson.json.decodeFromJsonElement(Elicitation.serializer(), fx.getValue("elicitation"))
    private val q = ContractJson.json.decodeFromJsonElement(Question.serializer(), fx.getValue("session_question"))
    private val refused = fx.getValue("refused").jsonObject.getValue("text").jsonPrimitive.content
    private val st = ContractJson.decodeState(File("../contract/state-2-idle.json").readText())

    @Test fun aQuestionLeftInTheTerminalHasNoCountdown() {
        assertTrue(Elicit.inTerminal(e))
        assertFalse(Elicit.inTerminal(e.copy(where = null)))
    }

    /** Resta finché il relay la manda, anche oltre le 24 ore; una col conto finito va via. */
    @Test fun itStaysAsLongAsTheRelaySendsIt() {
        assertEquals(listOf(e), Elicit.open(st.copy(elicitations = listOf(e)), e.expiresAt + 10))
        assertTrue(Elicit.open(st.copy(elicitations = listOf(e.copy(where = null))), e.expiresAt + 10).isEmpty())
    }

    @Test fun theCommandWaitsLongerThanTheTwentySecondsOfWriting() = assertTrue(Transport.resultTimeoutMs(CmdOp.ELICIT) >= 60_000)

    @Test fun theCoveredPermissionLeadsToItsQuestion() {
        assertEquals("tracker", q.coveredBy?.server)
        assertEquals(e, Elicit.coverer(q, listOf(e)))
        assertNull(Elicit.coverer(q, emptyList()))
        assertNull(Elicit.coverer(q.copy(coveredBy = q.coveredBy!!.copy(id = null)), listOf(e)))
        assertNull(Elicit.coverer(q.copy(coveredBy = null), listOf(e)))
    }

    /** Dove c'è una riga sola (notifica, tile, fila) la frase, non un permesso che non si può dare; nella scheda tutt'e due. */
    @Test fun oneLineSaysTheSentenceAndTheCardSaysBoth() {
        assertNull(q.approves)
        assertEquals(q.text, q.shareable)
        assertEquals(q.what, q.copy(coveredBy = null).approves)
        val c = QuestionRules.permissionCard(q)!!
        assertEquals(q.what, c.main)
        assertEquals(q.text, c.question)
    }

    @Test fun theRefusalsInWords() {
        assertEquals(Elicit.Refusal.NotTaken("Must be a valid email address, e.g. user@example.com"), Elicit.refusal(e.id, refused))
        assertEquals(Elicit.Refusal.Covered, Elicit.refusal(e.id, "${e.id}: another question covers it in the terminal, answer that one first"))
        assertEquals(Elicit.Refusal.Other("no question waiting"), Elicit.refusal(e.id, "${e.id}: no question waiting"))
        assertEquals(Elicit.Refusal.NoAnswer, Elicit.refusal(e.id, null))
    }

    /** L'avviso sul telefono resta quanto la domanda, non due minuti: lo toglie lo stato che non la porta più. */
    @Test fun theNotificationGoesAwayWithItsQuestion() {
        val shown = mapOf(e.id to e.askedAt)
        val open = st.copy(elicitations = listOf(e), ts = e.askedAt + 3 * 3600)
        assertTrue(Elicit.alertsToClose(shown, open).isEmpty())
        assertEquals(setOf(e.id), Elicit.alertsToClose(shown, open.copy(elicitations = emptyList())))
        // Uno stato di prima della domanda, arrivato dopo l'avviso, non lo toglie.
        assertTrue(Elicit.alertsToClose(shown, open.copy(elicitations = emptyList(), ts = e.askedAt)).isEmpty())
        // Una col conto finito è ancora nello stato per un giro: l'avviso se ne va quando esce.
        assertTrue(Elicit.alertsToClose(shown, open.copy(elicitations = listOf(e.copy(where = null)))).isEmpty())
    }

    /** supervisor-avviso-domanda-chiusa-01-01: il PC dice che la domanda si è chiusa, e l'avviso se ne va subito, anche ad app chiusa. */
    @Test fun theEventOfAClosedQuestionRemovesItsNotification() {
        val ev = ContractJson.json.decodeFromString(
            it.pixelbox.cmwatch.contract.Event.serializer(),
            """{"key":"1789300000_001","kind":"attention_closed","session":"atlas-shop","ts":1789300000,"title":"tracker","ref":"${e.id}","attention_kind":"elicitation","quiet":true}""",
        )
        assertEquals(listOf("reminder-${e.id}", Elicit.alertTag(e.id)), StrongAlert.tags(ev.attentionKind!!, ev.ref!!))
        assertEquals("elicit-${e.id}", Elicit.alertTag(e.id))
    }

    /** Le altre voci chiudono gli avvisi di prima. */
    @Test fun theOtherItemsCloseTheirOwn() {
        assertEquals(listOf("reminder-x", "stop-x"), StrongAlert.tags("needs_you", "x"))
        assertEquals(listOf("reminder-x", "stop-x"), StrongAlert.tags("turn_blocking", "x"))
        assertEquals(listOf("reminder-x", "turn-failed-x"), StrongAlert.tags("turn_failed", "x"))
        assertEquals(listOf("reminder-x", "quota-limit-x"), StrongAlert.tags("quota_limit", "x"))
        assertEquals(listOf("reminder-x"), StrongAlert.tags("card", "x"))
    }
}
