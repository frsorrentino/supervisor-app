package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ProofStep
import it.pixelbox.cmwatch.contract.ProofSteps
import it.pixelbox.cmwatch.contract.Session
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Le tappe della prova su un filo (app-animazioni-passi-26-11, contratto 1.162), dalla fixture del relay
 * (contract/steps-in-verifica.json). Gli stessi casi di web/src/lib/passiProva.test.ts.
 */
class PassiProvaTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val sessions: List<Session> = run {
        val root = Json.parseToJsonElement(java.io.File("../contract/steps-in-verifica.json").readText()).jsonObject
        // Le sessioni della fixture hanno solo nome e tappe: si completano coi campi obbligatori di una sessione vera.
        val base = it.pixelbox.cmwatch.contract.ContractJson.decodeState(java.io.File("../contract/state-1-question.json").readText()).sessions.first()
        root["sessions"]!!.jsonArray.map { e ->
            val o = e.jsonObject
            base.copy(name = o["name"].toString().trim('"'), steps = o["steps"]?.let { json.decodeFromJsonElement(ProofSteps.serializer(), it) })
        }
    }

    @Test fun fixtureReadsStepsAndNull() {
        val s = sessions.first { it.name == "supervisor-app" }.steps!!
        assertEquals("app-animazioni-otto-26-11", s.task)
        assertEquals(listOf("Test", "CI", "Pre-release", "Prova"), s.items.map { it.label })
        assertEquals(listOf(PassiProva.Look.DONE, PassiProva.Look.DONE, PassiProva.Look.NOW, PassiProva.Look.TODO), s.items.map { PassiProva.look(it) })
        assertNull(sessions.first { it.name == "gamma" }.steps)
    }

    @Test fun railReachesTheCurrentStep() {
        val s = sessions.first { it.name == "supervisor-app" }.steps!!
        assertEquals(2, PassiProva.reach(s.items))
        assertEquals(2f / 3f, PassiProva.fill(s.items), 0.001f)
        val all = s.items.map { it.copy(state = "ok") }
        assertEquals(1f, PassiProva.fill(all), 0.001f)
        assertEquals(0f, PassiProva.fill(s.items.map { it.copy(state = "todo") }), 0.001f)
    }

    @Test fun lineSaysWhereItIs() {
        val s = sessions.first { it.name == "supervisor-app" }.steps!!
        assertEquals(PassiProva.Line(PassiProva.Say.RUNNING, "Pre-release"), PassiProva.line(s))
        val ko = s.copy(items = s.items.mapIndexed { i, x -> if (i == 1) x.copy(state = "ko") else x })
        assertEquals(PassiProva.Line(PassiProva.Say.FAILED, "CI"), PassiProva.line(ko))
        assertEquals(PassiProva.Line(PassiProva.Say.TODO, "Prova"), PassiProva.line(s.copy(items = s.items.map { if (it.key == "proof") it else it.copy(state = "ok") })))
        assertEquals(PassiProva.Line(PassiProva.Say.ALL_DONE, ""), PassiProva.line(s.copy(items = s.items.map { it.copy(state = "ok") })))
        assertNull(PassiProva.line(null))
        assertNull(PassiProva.line(ProofSteps("t", emptyList<ProofStep>())))
    }

    @Test fun threadOfThreePoints() {
        // app-pulsanti-ci-prova-30-11, variante B a tre punti (Franz 01/12): il lavoro, la build, la prova.
        val P = PassiProva
        val s = sessions.first { it.name == "supervisor-app" }.steps!!
        fun of(vararg x: Pair<String, String>) = ProofSteps("t", x.map { (k, st) -> ProofStep(k, k, st) })
        fun tones(st: ProofSteps) = P.points(st).map { it.tone }
        // La fixture: test ok, CI ok, pre-release in corso, prova da fare; la build è in corso finché la pre-release non è pronta.
        assertEquals(listOf(PassiProva.Kind.WORK, PassiProva.Kind.BUILD, PassiProva.Kind.PROOF), P.points(s).map { it.kind })
        assertEquals(listOf(PassiProva.Tone.DONE, PassiProva.Tone.RUN, PassiProva.Tone.TODO), tones(s))
        assertEquals(0.5f, P.filled(P.points(s)), 0.001f)
        // Quello che il relay manda di solito, CI e prova: il primo punto c'è lo stesso ed è fatto (Franz: «sarà sempre già fatto»).
        val franz = of("ci" to "ok", "proof" to "run")
        assertEquals(listOf(PassiProva.Kind.WORK, PassiProva.Kind.BUILD, PassiProva.Kind.PROOF), P.points(franz).map { it.kind })
        assertEquals(listOf(PassiProva.Tone.DONE, PassiProva.Tone.DONE, PassiProva.Tone.YOU), tones(franz))
        assertEquals(1f, P.filled(P.points(franz)), 0.001f)
        assertEquals(listOf(PassiProva.Tone.DONE, PassiProva.Tone.RUN, PassiProva.Tone.TODO), tones(of("ci" to "run", "proof" to "todo")))
        assertEquals(listOf(PassiProva.Tone.DONE, PassiProva.Tone.FAILED, PassiProva.Tone.TODO), tones(of("ci" to "ko", "proof" to "todo")))
        assertEquals(listOf(PassiProva.Tone.DONE, PassiProva.Tone.DONE, PassiProva.Tone.DONE), tones(of("ci" to "ok", "proof" to "ok")))
        assertEquals(1f, P.filled(P.points(of("ci" to "ok", "proof" to "ok"))), 0.001f)
        assertEquals(listOf(PassiProva.Tone.DONE, PassiProva.Tone.DONE, PassiProva.Tone.FAILED), tones(of("ci" to "ok", "proof" to "ko")))
        // La CI rossa con la pre-release da fare: la build è rossa; il verde arriva al punto rosso, non oltre.
        assertEquals(PassiProva.Tone.FAILED, P.points(of("ci" to "ko", "prerelease" to "todo", "proof" to "todo"))[1].tone)
        assertEquals(0.5f, P.filled(P.points(of("ci" to "ko", "proof" to "todo"))), 0.001f)
        // I test della sessione nel primo punto: in corso o falliti si vedono, passati dicono solo «Fatto».
        assertEquals(listOf(PassiProva.Tone.RUN, PassiProva.Tone.TODO, PassiProva.Tone.TODO), tones(of("test" to "run", "ci" to "todo", "proof" to "todo")))
        assertEquals(listOf(PassiProva.Tone.FAILED, PassiProva.Tone.TODO, PassiProva.Tone.TODO), tones(of("test" to "ko", "ci" to "todo", "proof" to "todo")))
        assertEquals(0f, P.filled(P.points(of("test" to "ko", "ci" to "todo", "proof" to "todo"))), 0.001f)
        // Una chiave che il relay aggiungerà conta nella build: un suo passo fallito fa rossa la build.
        assertEquals(listOf(PassiProva.Tone.DONE, PassiProva.Tone.FAILED, PassiProva.Tone.TODO), tones(of("ci" to "ok", "lint" to "ko", "proof" to "todo")))
        assertEquals(PassiProva.Tone.RUN, P.points(of("ci" to "ok", "lint" to "queued", "proof" to "todo"))[1].tone)
        // Senza build o senza prova i punti sono due; senza tappe nessuno.
        assertEquals(listOf(PassiProva.Kind.WORK, PassiProva.Kind.PROOF), P.points(of("proof" to "run")).map { it.kind })
        assertEquals(listOf(PassiProva.Kind.WORK, PassiProva.Kind.BUILD), P.points(of("ci" to "run")).map { it.kind })
        assertEquals(emptyList<PassiProva.Point>(), P.points(ProofSteps("t", emptyList<ProofStep>())))
        assertEquals(emptyList<PassiProva.Point>(), P.points(null))
        // DONE, RUN, FAILED, YOU, TODO: il pop solo per in corso e tocca a te.
        assertEquals(listOf(false, true, false, true, false), PassiProva.Tone.entries.map { P.current(it) })
    }

    @Test fun stateWithoutStepsKeyDecodes() {
        // Un relay prima della 1.162, o una sessione senza compito in verifica: la chiave manca e si legge null.
        val st = it.pixelbox.cmwatch.contract.ContractJson.decodeState(java.io.File("../contract/state-1-question.json").readText())
        assertNull(st.sessions.first().steps)
    }
}
