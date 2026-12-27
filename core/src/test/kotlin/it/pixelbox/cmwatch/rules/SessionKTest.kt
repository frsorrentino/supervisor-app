package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Commitment
import it.pixelbox.cmwatch.contract.CommitmentWaits
import it.pixelbox.cmwatch.contract.KpiData
import it.pixelbox.cmwatch.contract.KpiResult
import it.pixelbox.cmwatch.contract.KpiSessionTurns
import it.pixelbox.cmwatch.contract.KpiTurn
import it.pixelbox.cmwatch.contract.TimelineEvent
import it.pixelbox.cmwatch.contract.TimelinePage
import it.pixelbox.cmwatch.contract.TimelineSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** La scheda K della sessione (app-scheda-sessione-semplice-19-11), coi turni veri di una sessione del 19/11. */
class SessionKTest {
    private fun t(h: Int, m: Int, min: Int, outcome: String = "ok", text: String? = null): KpiTurn {
        val s = (h * 3600 + m * 60).toLong()
        return KpiTurn(s, s + min * 60, outcome, text = text)
    }
    private val fiori = listOf(t(16, 40, 25, text = "categorie di 252 prodotti corrette"), t(9, 4, 14), t(9, 28, 1), t(9, 35, 6), t(9, 49, 9), t(16, 34, 2, "fail"))

    @Test fun beforeShowsTheLastThreeOldestFirst() {
        val b = SessionK.before(fiori)!!
        assertEquals(listOf(9 * 3600 + 49 * 60L, 16 * 3600 + 34 * 60L, 16 * 3600 + 40 * 60L), b.turns.map { it.start })
        assertEquals(3, b.hidden); assertEquals(6, b.total); assertEquals(57, b.minutes); assertEquals(1, b.failed)
        assertEquals(listOf(true, false, true), b.turns.map { it.ok })
        assertEquals("categorie di 252 prodotti corrette", b.turns.last().text)
        assertNull(b.turns.first().text)
    }

    @Test fun allShowsEveryTurnAndAShortTurnIsOneMinute() {
        val b = SessionK.before(fiori, all = true)!!
        assertEquals(6, b.turns.size); assertEquals(0, b.hidden)
        assertEquals(1, SessionK.before(listOf(KpiTurn(0, 10, "ok")))!!.turns[0].minutes)
        assertNull(SessionK.before(emptyList())); assertNull(SessionK.before(null))
    }

    @Test fun theTaskIsTheFreshestOpenOneOfTheSession() {
        val c = listOf(
            Commitment("fiori-capi-19-11", "CAPI", session = "fiori", idleS = 60, next = "controllare su Meta gli eventi server"),
            Commitment("fiori-old", "vecchio", session = "fiori", idleS = 9000),
            Commitment("other", "altro", session = "kb", idleS = 1),
        )
        assertEquals("fiori-capi-19-11", SessionK.task(c, "fiori")?.task)
        assertNull(SessionK.task(c, "nessuna"))
        assertEquals("controllare su Meta gli eventi server", SessionK.nextStep(c[0].copy(waits = CommitmentWaits(who = "fiori", on = "person")), listOf("altro")))
        assertEquals("rileggi il log", SessionK.nextStep(null, listOf(" rileggi il log ")))
        assertNull(SessionK.nextStep(null, emptyList()))
    }

    /** app-tocca-a-te-solo-persona-27-12: «Tocca a te» è ambra, e l'ambra vuol dire solo «aspetta te». */
    @Test fun `il passo del registro che tocca alla sessione, a un fatto o a nessuno non è tuo`() {
        val x = Commitment("fiori-capi-19-11", "CAPI", session = "fiori", idleS = 60, next = "fiori lavora; chiude con task done fiori-capi-19-11")
        listOf(CommitmentWaits(who = "master", on = "fiori"), CommitmentWaits(who = "fiori", on = "external"), null).forEach { w ->
            assertNull("$w", SessionK.nextStep(x.copy(waits = w), emptyList()))
            assertEquals("$w", "rileggi il log", SessionK.nextStep(x.copy(waits = w), listOf("rileggi il log")))
        }
    }

    /** app-tocca-a-te-solo-persona-27-12: la sessione lavora ad altro, ma un suo compito aspetta te. */
    @Test fun `un altro compito della sessione che aspetta te si vede, il più fresco`() {
        val you = CommitmentWaits(who = "fiori", on = "person")
        fun c(task: String, session: String, idle: Long, next: String, waits: CommitmentWaits?, state: String = "running") = Commitment(task, task, session = session, idleS = idle, next = next, waits = waits, state = state)
        val now = c("ora", "fiori", 5, "fiori lavora", CommitmentWaits(who = "master", on = "fiori"))
        val l = listOf(now, c("vecchia", "fiori", 900, "la prova n. 3", you), c("fresca", "fiori", 60, "la prova n. 7", you), c("altrui", "kb", 1, "la prova n. 9", you), c("chiusa", "fiori", 1, "la prova n. 1", you, "done"))
        assertEquals("la prova n. 7", SessionK.nextStep(now, listOf("altro"), l, "fiori"))
        assertEquals("fiori lavora", SessionK.nextStep(now.copy(waits = you), emptyList(), l, "fiori"))
        assertNull(SessionK.nextStep(now, emptyList(), listOf(now), "fiori"))
    }

    @Test fun `la pagina Utilizzo elenca chi ha lavorato oggi, il più recente in cima`() {
        fun ev(at: Long) = TimelineEvent(at, "stop", "")
        val page = TimelinePage(0, listOf(
            TimelineSession("ieri", false, events = listOf(ev(50))),
            TimelineSession("supervisor", true, events = listOf(ev(150), ev(400))),
            TimelineSession("app", true, events = listOf(ev(300))),
        ))
        val data = KpiData(0, turnsToday = listOf(KpiSessionTurns("fioreria", fiori)))
        assertEquals(listOf("fioreria", "supervisor", "app"), SessionK.todaySessions(page, data, 100))
        assertEquals(emptyList<String>(), SessionK.todaySessions(null, null, 100))
    }

    // Contratto 1.156: la voce di ogni turno e la riga «Risultati», come in web/src/lib/sessionK.test.ts.
    @Test fun `il turno porta la sua voce della chat`() {
        val b = SessionK.before(listOf(t(9, 0, 5, text = "categorie corrette").copy(entry = "u-1.2"), t(10, 0, 3)))!!
        assertEquals(listOf("u-1.2", null), b.turns.map { it.entry })
    }

    private fun r(kind: String, at: Long, label: String = kind + at, entry: String? = "e$at", url: String? = null): KpiResult {
        val web = kind == "link" || kind == "release"
        return KpiResult(kind, label, path = if (web) null else "/w/$at", url = url ?: if (web) "https://x.dev/$at" else null, at = at, entry = entry)
    }

    @Test fun `i risultati vanno dal più nuovo e quelli che non si aprono restano fuori`() {
        val l = listOf(r("image", 1), r("link", 3), r("release", 2), r("file", 4, entry = null), r("link", 5, url = "javascript:alert(1)"), r("video", 6), r("file", 7, label = " "))
        val k = SessionK.results(l)!!
        assertEquals(listOf(3L, 2L, 1L), k.shown.map { it.at })
        assertEquals(listOf(true, true, false), k.shown.map { it.url != null })
        assertEquals(listOf(0, 3), listOf(k.hidden, k.total))
    }

    @Test fun `oltre cinque se ne vedono quattro, al massimo venti`() {
        val many = (0 until 25).map { r("image", it.toLong()) }
        assertEquals(0, SessionK.results(many.take(5))!!.hidden)
        val k = SessionK.results(many)!!
        assertEquals(listOf(4, 16, 20), listOf(k.shown.size, k.hidden, k.total))
        assertEquals(24L, k.shown[0].at)
        assertEquals(20, SessionK.results(many, all = true)!!.shown.size)
        assertNull(SessionK.results(emptyList()))
        assertNull(SessionK.results(null))
    }
}
