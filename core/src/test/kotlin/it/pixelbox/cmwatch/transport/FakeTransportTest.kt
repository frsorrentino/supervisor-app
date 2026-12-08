package it.pixelbox.cmwatch.transport

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.contract.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class FakeTransportTest {
    private val clock = 1789210800L + 30
    private fun t() = FakeTransport(load = { Fixtures.read("$it.json") }, now = { clock })

    @Test fun startsOnQuestionFixtureRebasedToNow() = runTest {
        val s = t().state.first()
        assertEquals(4, s.sessions.size)
        assertEquals(clock, s.ts)                                          // ts riportato a «adesso»
        assertEquals(1789210500L + 30, s.sessions[0].question!!.askedAt)   // stessi scarti relativi
    }

    @Test fun staleFixtureKeepsOldTs() = runTest {
        val tr = t(); tr.useFixture("state-3-stale")
        assertEquals(1789200000L, tr.state.first().ts)
    }

    @Test fun answerRemovesTheQuestionAndReports() = runTest {
        val tr = t()
        val r = tr.send(Cmd("u1", CmdOp.ANSWER, "ledger-api", "1", clock, "test"))
        assertTrue(r.ok); assertEquals("answered 1. yes", r.text)
        val s = tr.state.first()
        val led = s.sessions.first { it.name == "ledger-api" }
        assertNull(led.question); assertEquals(SessionState.BUSY, led.state)
        assertEquals("ledger-api", s.sessions[1].name)                     // atlas-shop (busy) prima per alfabeto
    }

    // Contratto 1.88, come il relay: choose fuori dalle opzioni è rifiutato e la voce resta; discuss la lascia; choose la toglie.
    @Test fun suggestionChooseAndDiscussLikeTheRelay() = runTest {
        val tr = t(); tr.useFixture("state-3-stale")
        fun sg() = runBlocking { tr.state.first().suggestions.orEmpty().map { it.id } }
        val bad = tr.send(Cmd("s1", CmdOp.SUGGESTION, null, "s-1c0a7e5f21", clock, "test", action = "choose", choice = "Maybe"))
        assertFalse(bad.ok); assertEquals("suggestion: «Maybe» is not one of its options", bad.text); assertTrue("s-1c0a7e5f21" in sg())
        val talk = tr.send(Cmd("s2", CmdOp.SUGGESTION, null, "s-6b5f8a0c76", clock, "test", action = "discuss"))
        assertTrue(talk.ok); assertEquals("sent to master to talk it over", talk.text); assertTrue("s-6b5f8a0c76" in sg())
        val chosen = tr.send(Cmd("s3", CmdOp.SUGGESTION, null, "s-1c0a7e5f21", clock, "test", action = "choose", choice = "Full"))
        assertTrue(chosen.ok); assertEquals("sent to master with the choice", chosen.text); assertFalse("s-1c0a7e5f21" in sg())
    }

    @Test fun answerOnUnknownSessionFails() = runTest {
        val r = t().send(Cmd("u2", CmdOp.ANSWER, "nope", "1", clock, "test"))
        assertFalse(r.ok)
    }

    @Test fun promptAndScreenAndFollow() = runTest {
        val tr = t()
        assertEquals("delivered", tr.send(Cmd("u3", CmdOp.PROMPT, "atlas-shop", "ciao", clock, "test")).text)
        assertTrue(tr.send(Cmd("u4", CmdOp.SCREEN, "atlas-shop", null, clock, "test")).text.lines().size in 1..30)
        tr.send(Cmd("u5", CmdOp.FOLLOW, "atlas-shop", null, clock, "test"))
        assertTrue(tr.state.first().sessions.first { it.name == "atlas-shop" }.followed)
        assertFalse(tr.state.first().sessions.first { it.name == "ledger-api" }.followed)
    }

    @Test fun lastReadsTheWholeReplyOrSaysThereIsNone() = runTest {
        // Contratto 1.4: il finto PC risponde a «last» con l'esito intero della sessione, come fa il relay col transcript.
        val tr = t()
        val s = tr.fetchState().sessions.first { it.outcome != null }
        val r = tr.send(Cmd("u6", CmdOp.LAST, s.name, null, clock, "test"))
        assertTrue(r.ok); assertEquals(s.outcome!!.full, r.text)
        val none = tr.send(Cmd("u7", CmdOp.LAST, "nope", null, clock, "test"))
        assertFalse(none.ok); assertEquals("nope: nessun messaggio da leggere", none.text)
    }

    @Test fun duplicateIdReturnsSameResult() = runTest {
        val tr = t(); val c = Cmd("dup", CmdOp.ANSWER, "ledger-api", "2", clock, "test")
        assertEquals(tr.send(c), tr.send(c))
    }

    @Test fun eventsComeFromFixtureNewestFirst() = runTest {
        val ev = t().events.first()
        // I 10 della fixture (1.40) ci sono tutti, più i 14 sparsi della demo (16/09 16:05).
        assertEquals(20 + 14, ev.size); assertTrue(ev.zipWithNext().all { (a, b) -> a.ts >= b.ts })
        assertEquals(20, ev.count { !it.key.startsWith("demo-") })
    }

    @Test fun pairAcceptsAnySixDigits() = runTest {
        assertEquals("crostini-demo", t().pair("123456", "watch").host)
        assertThrows(TransportException.Network::class.java) { runBlocking { t().pair("12", "watch") } }
    }

    // ---- Demo per i video promozionali (Franz, 16/09 16:05): i dati finti devono sembrare di adesso. ----

    /** La finestra delle 5 ore è in corso, a due ore dalla fine: così il ritmo ha una linea e una proiezione da mostrare. */
    @Test fun laFinestraDelleCinqueOreEInCorso() = runTest {
        val q = t().state.first().quota.getValue("personal")
        assertEquals(clock + 2 * 3600, q.resetH5)
        assertTrue("la settimana riparte nel futuro", q.resetW7!! > clock)
    }

    @Test fun iProgettiSonoStatiUsatiDiRecente() = runTest {
        val p = t().state.first().projects.single { it.name == "atlas-shop" }
        assertEquals(1789210700L + 30, p.lastUsed)
    }

    /** «Oggi» ha colonne in più ore della giornata, mai nel futuro. */
    @Test fun gliEventiRiempionoLaGiornata() = runTest {
        val ev = t().events.first()
        assertTrue(ev.all { it.ts <= clock })
        assertTrue("almeno cinque ore diverse", ev.map { (clock - it.ts) / 3600 }.toSet().size >= 5)
    }

    /** I campioni del ritmo: dentro la finestra, crescenti, e l'ultimo è la quota di adesso. */
    @Test fun iCampioniDelRitmoSalgonoFinoAllaQuotaDiAdesso() = runTest {
        val tr = t()
        val q = tr.state.first().quota.getValue("personal")
        val c = tr.demoQuotaSamples().getValue("personal")
        assertTrue(c.size >= 4)
        assertEquals(q.h5, c.last().pct)
        assertTrue(c.zipWithNext().all { (a, b) -> a.ts < b.ts && a.pct <= b.pct })
        assertTrue(c.all { it.ts >= q.resetH5!! - 5 * 3600 && it.ts <= clock })
        assertNull("senza lettura delle 5 ore niente campioni", tr.demoQuotaSamples()["work"])
    }

    // ---- Storia dei video (piano 16/09): ogni scena parte da uno stato noto, costruito per ruolo e non per nome. ----

    @Test fun calmaNessunaDomanda() = runTest {
        val tr = t(); tr.demoStep(DemoStep.CALM)
        val s = tr.state.first()
        assertTrue(s.sessions.none { it.question != null })
        // Al lavoro con un testo, non «Idle»: una card vuota al polso è un buco nei video (Franz, 18/09 07:39).
        val deploy = s.sessions.first { it.name == "ledger-api" }
        assertEquals(SessionState.BUSY, deploy.state); assertEquals("Running the staging checks for 2.8.0", deploy.toolNote)
        assertTrue(s.sessions.none { it.followed })
    }

    @Test fun laDomandaDelDeployArrivaAdesso() = runTest {
        val tr = t(); tr.demoStep(DemoStep.CALM); tr.demoStep(DemoStep.QUESTION)
        val q = tr.state.first().sessions.first { it.question != null }
        assertEquals(SessionState.WAITING, q.state)
        assertEquals(clock, q.question!!.askedAt)
        assertNotEquals(t().state.first().sessions.first { it.question != null }.question!!.id, q.question!!.id)
    }

    @Test fun iRuoliRestanoDopoUnaRispostaCheRiordina() = runTest {
        val tr = t()
        tr.send(Cmd("r1", CmdOp.ANSWER, "ledger-api", "1", clock, "test"))   // ledger-api scende al secondo posto
        tr.demoStep(DemoStep.DEPLOYED)
        assertNotNull(tr.state.first().sessions.first { it.name == "ledger-api" }.outcome?.short?.takeIf { it.startsWith("Deployed") })
    }

    @Test fun deployFattoConEsitoESeguita() = runTest {
        val tr = t(); tr.demoStep(DemoStep.DEPLOYED)
        val s = tr.state.first().sessions.first { it.outcome?.short == "Deployed 2.8.0, smoke tests green" }
        assertEquals(SessionState.IDLE, s.state); assertNull(s.question); assertTrue(s.followed)
        assertEquals(clock, s.outcome!!.at)
    }

    @Test fun ilPassoDopoLavoraEIlTerminaleCresce() = runTest {
        val tr = t(); tr.demoStep(DemoStep.FOLLOWUP)
        val s = tr.state.first().sessions.first { it.toolNote == "Update the changelog and tag the release" }
        assertEquals(SessionState.BUSY, s.state)
        val uno = tr.send(Cmd("s1", CmdOp.SCREEN, s.name, null, clock, "test")).text.lines().size
        val due = tr.send(Cmd("s2", CmdOp.SCREEN, s.name, null, clock, "test")).text.lines().size
        assertTrue("il terminale deve crescere: $uno → $due", due > uno)
    }

    @Test fun ogniTickFaAvanzareIlLavoroEIlTerminale() = runTest {
        val tr = t(); tr.demoStep(DemoStep.FOLLOWUP)
        val nome = tr.state.first().sessions.first { it.toolNote == "Update the changelog and tag the release" }.name
        val prima = tr.state.first().sessions.first { it.name == nome }
        val righe0 = tr.send(Cmd("k0", CmdOp.SCREEN, nome, null, clock, "test")).text.lines().size
        tr.demoStep(DemoStep.TICK)
        val dopo = tr.state.first().sessions.first { it.name == nome }
        // Il Terminale chiede una cattura nuova solo se la sessione cambia: il tick deve cambiarla.
        assertNotEquals(prima.toolNote, dopo.toolNote)
        assertEquals(SessionState.BUSY, dopo.state)
        val righe1 = tr.send(Cmd("k1", CmdOp.SCREEN, nome, null, clock, "test")).text.lines().size
        assertTrue("$righe0 → $righe1", righe1 > righe0)
    }

    @Test fun ilTickSenzaPassoDopoNonCambiaNiente() = runTest {
        var ora = clock
        val tr = FakeTransport(load = { Fixtures.read("$it.json") }, now = { ora })
        val prima = tr.state.first()
        ora += 600
        tr.demoStep(DemoStep.TICK)
        assertEquals(prima.sessions, tr.state.first().sessions)
        assertEquals(ora, tr.state.first().ts)   // rinfrescato: la demo non diventa «vecchia»
    }

    @Test fun ilBlogSiMetteALavorare() = runTest {
        val tr = t(); tr.demoStep(DemoStep.BLOG)
        val s = tr.state.first().sessions.first { it.name == "field-notes" }
        assertEquals(SessionState.BUSY, s.state); assertEquals("Draft a post about the 2.8.0 release", s.toolNote)
    }

    @Test fun ilLaunchDellaDemoCreaLaSessione() = runTest {
        val tr = t()
        val p = tr.state.first().projects.first()
        val r = tr.send(Cmd("l1", CmdOp.LAUNCH, null, p.path, clock, "test", text = "Draft a post about the 2.8.0 release"))
        assertTrue(r.ok); assertEquals(p.name, r.session)
        val s = tr.state.first().sessions.first { it.name == p.name }
        assertEquals(SessionState.BUSY, s.state); assertEquals("Draft a post about the 2.8.0 release", s.toolNote)
    }

    // Demo del contratto 1.17: la coda della notte si modifica anche senza PC, con i testi del relay.
    @Test fun nightQueueAddAndRemoveInDemo() = runTest {
        val tr = t()
        val path = tr.state.first().projects.first().path
        val add = tr.send(Cmd("n1", CmdOp.NIGHT_ADD, null, path, clock, "test", text = "Refactor the checkout"))
        assertTrue(add.ok); assertTrue(add.text.startsWith("queued for tonight: ")); val job = add.job!!
        assertEquals(3, tr.state.first().night.items!!.size); assertEquals(3, tr.state.first().night.queued)
        assertFalse(tr.send(Cmd("n2", CmdOp.NIGHT_ADD, null, "/nowhere", clock, "test", text = "x")).ok)
        assertFalse(tr.send(Cmd("n3", CmdOp.NIGHT_ADD, null, path, clock, "test", text = "  ")).ok)
        val rm = tr.send(Cmd("n4", CmdOp.NIGHT_REMOVE, null, job, clock, "test"))
        assertTrue(rm.ok); assertEquals("removed from tonight's queue: $job", rm.text)
        assertEquals(2, tr.state.first().night.items!!.size)
        assertFalse(tr.send(Cmd("n5", CmdOp.NIGHT_REMOVE, null, "ffffffff", clock, "test")).ok)
    }

    // Contratto 1.27: la demo cerca negli esiti e nelle domande, senza maiuscole né accenti; il testo vuoto si rifiuta.
    @Test fun searchFindsTheDemoSessionsAndRefusesAnEmptyQuery() = runTest {
        val tr = t()
        val page = ContractJson.decodeSearch(tr.send(Cmd("s1", CmdOp.SEARCH, null, "DEPLOY", clock, "test")).text)
        assertTrue(page.hits.any { it.session == "ledger-api" })
        page.hits.forEach { h -> assertEquals("deploy", h.snippet.substring(h.match[0], h.match[1]).lowercase()) }
        val bad = tr.send(Cmd("s2", CmdOp.SEARCH, null, "  ", clock, "test"))
        assertFalse(bad.ok); assertTrue(bad.text.startsWith("bad query"))
    }

    // Contratto 1.29: la demo ha una cronologia con l'ultimo esito delle sessioni di esempio, anche per una sola.
    @Test fun timelineTellsTheDemoOutcomes() = runTest {
        val tr = t()
        val all = ContractJson.decodeTimeline(tr.send(Cmd("t1", CmdOp.TIMELINE, null, null, clock, "test")).text)
        assertTrue(all.sessions.isNotEmpty()); assertTrue(all.sessions.all { s -> s.events.single().kind == "outcome" })
        val one = ContractJson.decodeTimeline(tr.send(Cmd("t2", CmdOp.TIMELINE, all.sessions[0].session, "6h", clock, "test")).text)
        assertEquals(listOf(all.sessions[0].session), one.sessions.map { it.session })
    }

    // 15/10: con i testi della demo (DemoText) le ferme 1.68 cercavano «atlas-shop» e «field-notes», già rinominate.
    @Test fun theStopsAppearWithTheDemoNamesToo() = runTest {
        val st = FakeTransport(load = { DemoText.dress(Fixtures.read("$it.json")) }, now = { clock }).state.first()
        assertEquals("Log in to the payment sandbox and send me the code", st.sessions.first { it.name == "storefront" }.needsYou?.reason)
        assertEquals("ok to publish the post", st.sessions.first { it.name == "blog" }.turnBlocking?.text)
        assertEquals(setOf("storefront", "blog", "payments-api"), st.attention.orEmpty().mapNotNull { it.session }.toSet())
    }

    /** Contratto 1.72: la pillola sulla sessione della fixture ad adesso; `changes` dalla fixture, un file solo con `file=`. */
    @Test fun changesFromTheContractSample() = runTest {
        val tr = t()
        val shop = tr.state.first().sessions.single { it.changes != null }
        assertEquals("atlas-shop", shop.name); assertEquals(ChangesCount(4, 8, 2, clock), shop.changes)
        val all = ContractJson.decodeChanges(tr.send(Cmd("c1", CmdOp.CHANGES, "atlas-shop", null, clock, "test")).text)
        assertEquals(listOf("src/checkout/totals.ts", "tests/checkout/totals.test.ts", ".env.local", "assets/logo.png"), all.files.map { it.path })
        assertEquals(clock, all.at); assertEquals(ChangesTotals(4, 8, 2), all.totals)
        val one = ContractJson.decodeChanges(tr.send(Cmd("c2", CmdOp.CHANGES, "atlas-shop", "file=src/checkout/totals.ts", clock, "test")).text)
        assertEquals(listOf("src/checkout/totals.ts"), one.files.map { it.path }); assertEquals(ChangesTotals(1, 2, 1), one.totals)
        assertTrue(ContractJson.decodeChanges(tr.send(Cmd("c3", CmdOp.CHANGES, "ledger-api", null, clock, "test")).text).files.isEmpty())
        assertEquals("no session nope", tr.send(Cmd("c4", CmdOp.CHANGES, "nope", null, clock, "test")).text)
        // La demo dell'app non ha la trascrizione (1.22): «Mostra tutto» risponde come il relay a una voce che non c'è.
        val diff = tr.send(Cmd("c5", CmdOp.DIFF, "atlas-shop", "a1.0", clock, "test"))
        assertFalse(diff.ok); assertEquals("no entry a1.0 in the transcript", diff.text)
    }

    // app-root-approva-07-12: la demo come specchio di demoTransport.ts. Una richiesta di root in attesa; la firma (finta) la porta
    // in esecuzione e dopo [rootRunMs] all'esito con uscita 0; una seconda firma è «già usata»; la registrazione si conferma alla
    // seconda lettura dello stato.
    @Test fun rootLikeTheRelay() = runTest {
        val tr = FakeTransport(load = { Fixtures.read("$it.json") }, now = { clock }, rootRunMs = 150)
        val s0 = tr.state.first()
        assertTrue(s0.ops!!.containsAll(listOf("root_approva", "root_rifiuta", "root_reg_info", "root_registra", "root_reg_stato")))
        val r = s0.root!!.single()
        assertEquals(listOf(r.id), it.pixelbox.cmwatch.rules.RootCard.daChiedere(s0.root, clock).map { it.id })
        assertEquals(32, it.pixelbox.cmwatch.crypto.RootFirma.valoreD(r.id, r.sfida, r.comando).size)
        val firma = kotlinx.serialization.json.buildJsonObject { put("tipo", kotlinx.serialization.json.JsonPrimitive("keystore")) }
        val ok = tr.send(Cmd("r1", CmdOp.ROOT_APPROVA, null, r.id, clock, "test", firma = firma))
        assertTrue(ok.ok)
        assertEquals("in_esecuzione", tr.state.first().root!!.single().stato)
        val again = tr.send(Cmd("r2", CmdOp.ROOT_APPROVA, null, r.id, clock, "test", firma = firma))
        assertFalse(again.ok); assertEquals("gia_usata", again.codice)
        assertEquals("sconosciuta", tr.send(Cmd("r3", CmdOp.ROOT_RIFIUTA, null, "ffff", clock, "test")).codice)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { kotlinx.coroutines.delay(600) }
        val fin = tr.state.first().root!!.single()
        assertEquals("finita", fin.stato); assertEquals(0, fin.exit)
        assertEquals(it.pixelbox.cmwatch.rules.RootCard.Esito.OK, it.pixelbox.cmwatch.rules.RootCard.esito(fin))
        val info = tr.send(Cmd("g1", CmdOp.ROOT_REG_INFO, null, null, clock, "test"))
        assertEquals(32, it.pixelbox.cmwatch.crypto.RootFirma.b64uDec((info.risposta!!["nonce"] as kotlinx.serialization.json.JsonPrimitive).content).size)
        assertEquals("registrazione_chiusa", tr.send(Cmd("g2", CmdOp.ROOT_REGISTRA, null, "ab", clock, "test")).codice)
        assertTrue(tr.send(Cmd("g3", CmdOp.ROOT_REGISTRA, null, "ab", clock, "test", spki = "AA", tipo = "keystore")).ok)
        fun stato(id: String) = runBlocking { (tr.send(Cmd(id, CmdOp.ROOT_REG_STATO, null, "ab", clock, "test")).risposta!!["stato"] as kotlinx.serialization.json.JsonPrimitive).content }
        assertEquals("da_confermare", stato("g4")); assertEquals("confermata", stato("g5"))
    }
}
