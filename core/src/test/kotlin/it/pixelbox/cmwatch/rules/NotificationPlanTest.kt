package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.QuotaAccount
import it.pixelbox.cmwatch.contract.Tier
import it.pixelbox.cmwatch.rules.NotificationPlan.Act
import org.junit.Assert.*
import org.junit.Test

class NotificationPlanTest {
    private val s = ContractJson.decodeState(Fixtures.stateQuestion)
    private val l = NotificationPlan.Labels(open = "Apri", reply = "Rispondi", retry = "Riprova", read = "Leggi", stop = "Ferma", write = "Scrivi", resume = "Riprendi", sent = "inviato", confirmed = "confermato", notDelivered = "non consegnato", sessions = "sessioni",
        waiting = "in attesa", busy = "al lavoro", idle = "ferma", gone = "chiusa")
    private val ledger = s.sessions[0]

    @Test fun questionMediumHasTwoDirectActionsReplyWithChoicesAndOpen() {
        val p = NotificationPlan.question(ledger, l, history = emptyList())
        // Niente emoji nel titolo (Franz, 16/09 16:30: «? e x un po' grossolani»): lo stato lo dice l'icona grande.
        assertEquals("ledger-api", p.title)
        // Franz, 22/10 13:36: niente emoji nelle notifiche, nemmeno il pallino dell'account davanti al nome.
        assertEquals("ledger-api", p.person)
        assertEquals("Deploy ready with DEPLOY_TOKEN=•••, client ok pending. Deploy now?", p.messages.last())
        assertEquals(listOf(Act.Option(1, "1 yes"), Act.Option(2, "2 no"), Act.Reply, Act.Open), p.actions)
        assertEquals(listOf("1 yes", "2 no"), p.choices)
        assertTrue(p.freeForm); assertTrue(p.chronometer); assertEquals(1789210500L, p.whenS)
        assertEquals(NotificationPlan.CH_QUESTIONS, p.channel); assertEquals("work", p.subText)
        assertFalse(p.autoCancel)
    }

    // Contratto 1.56: sulla schermata di blocco va il testo senza segreti; quello intero resta per l'app aperta.
    @Test fun aQuestionWithASecretShowsItsPreview() {
        val q = ledger.question!!.copy(text = "Use token ghp_abc123 to deploy?", preview = "Use token ••• to deploy?")
        val p = NotificationPlan.question(ledger.copy(question = q), l, history = emptyList())
        assertEquals("Use token ••• to deploy?", p.messages.last())
        assertEquals("Deploy ready with DEPLOY_TOKEN=•••, client ok pending. Deploy now?", ledger.question!!.shareable)
    }

    // Contratto 1.60: anche l'esito ha il suo testo senza segreti.
    @Test fun anOutcomeWithASecretShowsItsPreview() {
        val o = it.pixelbox.cmwatch.contract.Outcome("key sk-123 saved", "Esito: key sk-123 saved", 10, it.pixelbox.cmwatch.contract.OutcomePreview("key ••• saved", "Esito: key ••• saved"))
        val p = NotificationPlan.outcome(ledger.copy(outcome = o), l)
        assertEquals(listOf("key ••• saved"), p.messages)
        assertFalse(p.bigText.orEmpty().contains("sk-123"))
    }

    @Test fun questionHighHasOnlyOpen() {
        val high = ledger.copy(question = ledger.question!!.copy(tier = Tier.HIGH))
        val p = NotificationPlan.question(high, l, emptyList())
        assertEquals(listOf(Act.Open), p.actions); assertTrue(p.choices.isEmpty()); assertFalse(p.freeForm)
    }

    // app-orologio-domanda-01-01: una domanda che accetta solo le sue voci non offre testo libero. «Rispondi» resta coi soli tasti
    // delle voci quando sono più delle due già in vista.
    @Test fun aQuestionWithOnlyItsOptionsHasNoFreeText() {
        val q = ledger.question!!.copy(foot = emptyList())
        val two = NotificationPlan.question(ledger.copy(question = q), l, emptyList())
        assertFalse(two.freeForm); assertEquals(listOf(Act.Option(1, "1 yes"), Act.Option(2, "2 no"), Act.Open), two.actions)
        val three = NotificationPlan.question(ledger.copy(question = q.copy(options = q.options + it.pixelbox.cmwatch.contract.Option(3, "later"))), l, emptyList())
        assertFalse(three.freeForm); assertTrue(Act.Reply in three.actions); assertEquals(listOf("1 yes", "2 no", "3 later"), three.choices)
    }

    @Test fun aQuestionTheRelayCannotReadHasNoReply() {
        val p = NotificationPlan.question(ledger.copy(question = ledger.question!!.copy(options = emptyList(), unreadable = true)), l, emptyList())
        assertFalse(p.freeForm); assertEquals(listOf(Act.Open), p.actions)
    }

    @Test fun aQuestionWithFreeTextKeepsIt() {
        val p = NotificationPlan.question(ledger.copy(question = ledger.question!!.copy(foot = listOf("type", "chat"))), l, emptyList())
        assertTrue(p.freeForm); assertTrue(Act.Reply in p.actions)
    }

    @Test fun historyStaysInTheThread() {
        val p = NotificationPlan.question(ledger, l, history = listOf(NotificationPlan.Qa("Run tests?", "1 yes", 1789200000L)))
        assertEquals(2, p.messages.size)
        assertEquals("Run tests? → 1 yes", p.messages[0])
    }

    @Test fun afterTapTheSameNotificationSaysSentThenConfirmed() {
        assertEquals("1 · yes inviato", NotificationPlan.sentLine(1, "yes", l))
        assertEquals("confermato", NotificationPlan.confirmedLine(l))
        assertEquals("non consegnato · Riprova", NotificationPlan.failedLine(l))
    }

    // Mentre legge, il «Leggi» della notifica che ha fatto partire la voce dice «Ferma» (Franz, 14/09 16:08).
    @Test fun ilTastoLeggiDiventaFermaMentreLegge() {
        assertEquals("Ferma", NotificationPlan.readLabel(reading = true, l))
        assertEquals("Leggi", NotificationPlan.readLabel(reading = false, l))
    }

    @Test fun outcomeGoneQuota() {
        val o = NotificationPlan.outcome(s.sessions[1], l)
        assertEquals("atlas-shop", o.title); assertEquals("Migrations 008-011 applied, tests green", o.messages.first())
        assertEquals("Esito: migrations 008-011 applied, tests green.", o.bigText)
        assertEquals(listOf(Act.Read, Act.Write, Act.Open), o.actions); assertTrue(o.autoCancel); assertEquals(12 * 3600_000L, o.timeoutMs)
        val g = NotificationPlan.gone("orbit-docs", "agenzia", l)
        assertEquals("orbit-docs", g.title); assertEquals(listOf(Act.Resume), g.actions)
        // Franz, 15/09 17:27: la chiusura detta a parole, con l'azione per riaprirla.
        val detta = NotificationPlan.gone("orbit-docs", "agenzia", l.copy(goneText = "Sessione chiusa. Per riaprirla tocca Riprendi."))
        assertEquals(listOf("Sessione chiusa. Per riaprirla tocca Riprendi."), detta.messages)
        assertEquals("Sessione chiusa. Per riaprirla tocca Riprendi.", detta.bigText)
        val q = NotificationPlan.quota("personale", QuotaAccount(h5 = 95, w7 = 40, resetW7 = 1789610400), l)
        assertEquals("95 % personale", q.title); assertEquals(95, q.progress); assertEquals(NotificationPlan.CH_QUOTA, q.channel)
    }

    @Test fun groupSummaryOneLinePerSession() {
        val lines = NotificationPlan.summary(s, l)
        assertEquals("4 sessioni · 1?", lines.title)
        assertEquals(listOf("ledger-api · in attesa", "atlas-shop · al lavoro", "field-notes · ferma", "orbit-docs · chiusa"), lines.rows)
    }
}
