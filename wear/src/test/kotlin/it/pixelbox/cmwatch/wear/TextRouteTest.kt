package it.pixelbox.cmwatch.wear

import it.pixelbox.cmwatch.contract.Option
import it.pixelbox.cmwatch.contract.Question
import it.pixelbox.cmwatch.contract.QuestionKind
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.Tier
import it.pixelbox.cmwatch.rules.PhonePrimary.Target
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** app-orologio-domanda-01-01: il testo del polso non va a una domanda che accetta solo le sue voci. */
class TextRouteTest {
    private fun session(foot: List<String>?, unreadable: Boolean = false, state: SessionState = SessionState.WAITING) = Session(
        id = "1", name = "prova", account = "a", project = "p", state = state, since = 0,
        question = Question("q1", QuestionKind.PERMISSION, "Procedo?", listOf(Option(1, "Sì"), Option(2, "No")), Tier.MEDIUM, 0, foot = foot, unreadable = unreadable),
    )

    @Test fun aQuestionWithOnlyItsOptionsTakesNoText() {
        assertNull(TextRoute.textTarget(session(foot = emptyList()), "aspetta"))
        assertNull(TextRoute.textTarget(session(foot = listOf("chat")), "aspetta"))
        assertNull(TextRoute.textTarget(session(foot = null, unreadable = true), "aspetta"))
    }

    @Test fun aQuestionWithFreeTextTakesItAsAnswer() {
        assertEquals(Target.ANSWER_TEXT, TextRoute.textTarget(session(foot = listOf("type")), "aspetta"))
        assertEquals(Target.ANSWER_TEXT, TextRoute.textTarget(session(foot = null), "aspetta"))
    }

    @Test fun withoutAQuestionItIsAMessage() {
        assertEquals(Target.PROMPT, TextRoute.textTarget(session(null).copy(question = null, state = SessionState.IDLE), "ciao"))
        assertEquals(Target.PROMPT, TextRoute.textTarget(null, "ciao"))
    }

    /** Una sessione chiusa si riapre col messaggio, anche se lo stato porta ancora la sua vecchia domanda. */
    @Test fun aClosedSessionGetsAMessage() = assertEquals(Target.PROMPT, TextRoute.textTarget(session(foot = emptyList(), state = SessionState.GONE), "ciao"))

    /** Dopo «Parliamone» la domanda risulta ancora aperta per un attimo: il testo è comunque un messaggio. */
    @Test fun afterChatItIsAlwaysAMessage() = assertEquals(Target.PROMPT, TextRoute.textTarget(session(foot = listOf("chat")), "spiegami", forcePrompt = true))
}
