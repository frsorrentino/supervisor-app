package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.*
import org.junit.Assert.*
import org.junit.Test

/** app-richiesta-in-vista-22-12 (Franz 22/12 17:34): una richiesta aperta resta sopra il campo. Gli stessi casi di inVista.test.ts. */
class InVistaTest {
    private val ask = NeedsYou("Metti ora l'impronta sul Pixel", 50, until = true, expiresAt = 1850)
    private fun s(name: String, st: SessionState = SessionState.BUSY) = Session(id = name, name = name, account = "personale", project = name, state = st, since = 0)
    private fun st(vararg ss: Session, approvals: List<Approval> = emptyList(), jobs: List<Commitment> = emptyList()) =
        State(v = 1, ts = 100, host = "pc", sessions = ss.toList(), approvals = approvals, commitments = jobs)
    private fun ok(task: String, at: Long, options: List<String> = emptyList()) = Approval(task = task, title = "Titolo di $task", requestedAt = at, wid = "w$task", options = options)
    private fun job(task: String, session: String, short: String? = null) = Commitment(task = task, title = task, short = short, session = session, state = "awaiting_ok")

    @Test fun aWorkingSessionShowsItsRequestWithTheWholeTextAndTheExpiry() {
        val p = InVista.pinned(st(s("ads-widget").copy(needsYou = ask)), "ads-widget").single()
        assertEquals(InVista.Item(InVista.Kind.NEEDS_YOU, ask.reason, 50, 1850, null, AttentionQueue.Done("needs_you", "ads-widget")), p)
    }

    @Test fun aClosedRequestOrAnotherSessionsLeavesNothing() {
        assertTrue(InVista.pinned(st(s("ads-widget")), "ads-widget").isEmpty())
        assertTrue(InVista.pinned(st(s("ads-widget").copy(needsYou = ask), s("kb")), "kb").isEmpty())
        assertTrue(InVista.pinned(st(s("ads-widget", SessionState.GONE).copy(needsYou = ask)), "ads-widget").isEmpty())
    }

    @Test fun theCardsOfTheSessionComeAfterOldestFirstWithTheShortTitle() {
        val state = st(
            s("kb").copy(needsYou = ask), approvals = listOf(ok("b", 40, listOf("A", "B")), ok("a", 30), ok("c", 10)),
            jobs = listOf(job("a", "kb", "Deploy del sito"), job("b", "kb"), job("c", "altra")),
        )
        assertEquals(
            listOf(Triple(InVista.Kind.NEEDS_YOU, ask.reason, null), Triple(InVista.Kind.OK, "Deploy del sito", "wa"), Triple(InVista.Kind.CHOICE, "Titolo di b", "wb")),
            InVista.pinned(state, "kb").map { Triple(it.kind, it.text, it.wid) },
        )
    }

    /** Ad app aperta suona solo una richiesta needs-you, mai con Franz al PC su quella sessione. */
    @Test fun withTheAppOpenOnlyANeedsYouAlerts() {
        val asking = s("ads-widget").copy(needsYou = ask)
        assertTrue(InVista.alertsInForeground(Wake.NotifyKind.STOPPED, asking))
        assertFalse(InVista.alertsInForeground(Wake.NotifyKind.STOPPED, asking.copy(atPc = true)))
        assertFalse(InVista.alertsInForeground(Wake.NotifyKind.STOPPED, s("kb").copy(turnBlocking = TurnBlocking("ok al deploy", 10))))
        assertFalse(InVista.alertsInForeground(Wake.NotifyKind.OUTCOME, asking))
    }

    /** Contratto 1.180 (needs-you --now): impronta, passkey, codice. Suona sempre, anche con Franz al PC o con l'orologio al polso. */
    @Test fun anUrgentRequestAlwaysAlerts() {
        val now = s("ads-widget").copy(needsYou = ask.copy(urgent = true), atPc = true)
        assertTrue(InVista.urgent(Wake.NotifyKind.STOPPED, now))
        assertTrue(InVista.alertsInForeground(Wake.NotifyKind.STOPPED, now))
        assertFalse(InVista.urgent(Wake.NotifyKind.STOPPED, s("ads-widget").copy(needsYou = ask)))
        assertFalse(InVista.urgent(Wake.NotifyKind.OUTCOME, now))
    }

    // Contratto 1.181: Claude Code blocca da solo un permesso dopo un paio di minuti.
    private val question = Question("q1", QuestionKind.PERMISSION, "Do you want to proceed?", listOf(Option(1, "Yes"), Option(2, "No")), Tier.LOW, 60, what = "rm -rf build")
    private fun asks(q: Question) = s("kb", SessionState.WAITING).copy(question = q)
    private val dueQuestion = question.copy(expiresAt = 190, urgent = true)

    @Test fun theCountdownInMinutesAndSecondsNeverBelowZero() =
        assertEquals(listOf("2:03", "0:05", "0:00", "0:00"), listOf(77L, 195L, 200L, 260L).map { InVista.countdown(200, it) })

    @Test fun anOpenQuestionIsPinnedFirstWithItsExpiry() =
        assertEquals(
            listOf(Triple(InVista.Kind.QUESTION, "rm -rf build", 190L), Triple(InVista.Kind.NEEDS_YOU, ask.reason, 1850L)),
            InVista.pinned(st(asks(dueQuestion).copy(needsYou = ask)), "kb").map { Triple(it.kind, it.text, it.expiresAt) },
        )

    @Test fun aQuestionWithACountdownAlwaysAlertsOneWithoutDoesNot() {
        assertTrue(InVista.alertsInForeground(Wake.NotifyKind.QUESTION, asks(dueQuestion).copy(atPc = true)))
        assertTrue(InVista.urgent(Wake.NotifyKind.QUESTION, asks(dueQuestion)))
        assertFalse(InVista.alertsInForeground(Wake.NotifyKind.QUESTION, asks(question)))
    }

    /** Il conto alla rovescia può comparire dopo la domanda: si avvisa di nuovo, una volta sola. */
    @Test fun aCountdownThatShowsUpLaterNotifiesOnceMore() {
        val again = Wake.Action.Notify(Wake.NotifyKind.QUESTION, "kb")
        assertTrue(Wake.plan(st(asks(question)), st(asks(dueQuestion))).contains(again))
        assertFalse(Wake.plan(st(asks(dueQuestion)), st(asks(dueQuestion))).contains(again))
    }

    @Test fun theContractFieldsAreRead() {
        val q = ContractJson.json.decodeFromString(Question.serializer(), """{"id":"q","kind":"permission","text":"x","options":[],"tier":"low","asked_at":1,"unreadable":true,"urgent":true,"expires_at":9}""")
        assertEquals(Triple(true, true, 9L), Triple(q.unreadable, q.urgent, q.expiresAt))
    }
}
