package it.pixelbox.cmwatch.rules

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Test

/** La frase accesa e l'età della scheda «Ti aspetta», coi casi che legge anche web/src/lib/tiAspetta.test.ts. */
class TiAspettaTest {
    private val file = Json.parseToJsonElement(javaClass.getResource("/ti-aspetta-cases.json")!!.readText()).jsonObject

    @Test fun marks() = file["marks"]!!.jsonArray.forEach { c ->
        val o = c.jsonObject
        val want = o["out"]!!.jsonArray.map { s -> s.jsonArray.let { TiAspetta.Seg(it[0].jsonPrimitive.content, it[1].jsonPrimitive.boolean) } }
        assertEquals(o["name"]!!.jsonPrimitive.content, want, TiAspetta.marks(o["text"]!!.jsonPrimitive.content, o["ask"]!!.jsonPrimitive.content))
    }

    @Test fun links() = file["links"]!!.jsonArray.forEach { c ->
        val o = c.jsonObject
        assertEquals(o["link"]!!.jsonPrimitive.content, (o["out"] as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it.isString }?.content, TiAspetta.waitOf(o["link"]!!.jsonPrimitive.content))
    }

    /** La pagina dalla voce della fixture (contratto 1.130): il pezzo con la frase da accendere e il salto, le altre senza di lei. */
    @Test fun pageFromTheFixture() {
        val fake = it.pixelbox.cmwatch.transport.FakeTransport(load = { java.io.File("../contract/$it.json").readText() })
        val one = it.pixelbox.cmwatch.contract.ContractJson.decodeWait(fake.sampleResult("attesa", "wd2f87e85e2").second)
        val all = it.pixelbox.cmwatch.contract.ContractJson.decodeWaits(fake.sampleText("attese")).items
        val p = TiAspetta.pageOf(one, all)
        assertEquals(TiAspetta.Kind.CHOOSE, p.kind); assertEquals("atlas-shop", p.session)
        assertEquals("5d2e8f1a-3c47-4b9e-8a61-7e0d9c4b2f18.0", p.source?.entry)
        // Dalla 0.8.155 la fixture ha anche una verifica coi suoi file (w5c2e8a1f90).
        assertEquals(listOf("wb973ef3ed0", "w5c2e8a1f90"), p.others.map { it.key })
        assertEquals(true, TiAspetta.marks(p.source!!.text, p.source!!.ask).any { it.on })
    }

    /** Contratto 1.149 (app-consiglio-carte-16-11): il consiglio di chi chiede, con la motivazione; gli stessi casi di tiAspetta.test.ts. */
    @Test fun theAdviceOfWhoAsks() {
        val fake = it.pixelbox.cmwatch.transport.FakeTransport(load = { java.io.File("../contract/$it.json").readText() })
        val all = it.pixelbox.cmwatch.contract.ContractJson.decodeWaits(fake.sampleText("attese")).items
        val choice = all.first { w -> w.kind == "choice" }
        assertEquals(it.pixelbox.cmwatch.contract.WaitAdvice("Tested on staging; a tag undoes it", "Release now", null), choice.advice)
        // I segni li porta già recommended: l'opzione consigliata e il suo tasto, e nessun altro. Nella fixture il loro value finisce in
    // « (recommended)» mentre advice.option no: l'app non abbina su advice.option, mostra solo il testo.
        assertEquals(listOf("Release now (recommended)"), choice.options!!.filter { it.recommended }.map { it.value })
        assertEquals(listOf("Release now (recommended)"), choice.actions!!.filter { it.recommended }.map { (it.cmd["choice"] as kotlinx.serialization.json.JsonPrimitive).content })
        fun say(a: it.pixelbox.cmwatch.contract.WaitAdvice?) = TiAspetta.adviceOf(a)?.let { TiAspetta.adviceLine(it, "Consiglio", "approvare", "non approvare") }
        assertEquals("Consiglio: Tested on staging; a tag undoes it", say(choice.advice))
        // Le voci che non sono carte, e le carte nate prima, non hanno consiglio: niente riga.
        assertEquals(true, all.filter { it.kind != "choice" && it.kind != "ok" }.all { say(it.advice) == null })
        assertEquals(listOf(null, null), listOf(say(null), say(it.pixelbox.cmwatch.contract.WaitAdvice("  "))))
        val ap = Json.parseToJsonElement(java.io.File("../contract/approvals-advice-sample.json").readText()).jsonObject["approvals"]!!.jsonArray
            .map { e -> Json { ignoreUnknownKeys = true }.decodeFromJsonElement(it.pixelbox.cmwatch.contract.Approval.serializer(), e) }
        assertEquals(listOf("Consiglio: approvare · Tested on staging; a tag undoes it", "Consiglio: Fewer steps to pay"), ap.map { say(it.advice) })
        assertEquals("Consiglio: non approvare · Not tested on the phone yet", say(it.pixelbox.cmwatch.contract.WaitAdvice("Not tested on the phone yet", approve = false)))
    }

    /** Contratto 1.131: i tasti della fixture, come si mostrano e il testo scritto nel campo giusto del comando. */
    @Test fun actionsOfTheFixture() {
        val fake = it.pixelbox.cmwatch.transport.FakeTransport(load = { java.io.File("../contract/$it.json").readText() })
        val all = it.pixelbox.cmwatch.contract.ContractJson.decodeWaits(fake.sampleText("attese")).items
        val choice = all.first { w -> w.kind == "choice" }
        assertEquals("Release 2.4", choice.title); assertEquals(true, choice.card?.deploy)
        val acts = choice.actions!!
        // Contratto 1.137: dopo le opzioni «None, redo» (`approval_redo`, col motivo in `text`), poi «Close without ok».
        // Contratto 1.151: dopo «Close without ok» anche «Non ora» e «Lascia perdere» della decisione.
        assertEquals(listOf(TiAspetta.Look.OPTION, TiAspetta.Look.OPTION, TiAspetta.Look.TONAL, TiAspetta.Look.TONAL, TiAspetta.Look.TONAL, TiAspetta.Look.TONAL), acts.map(TiAspetta::lookOf))
        assertEquals(listOf("approve", "approve", "approval_redo", "approval_close", "decisione", "decisione"), acts.map { (it.cmd["op"] as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("Release now (recommended)", (TiAspetta.cmdOf(acts[0], null)["choice"] as kotlinx.serialization.json.JsonPrimitive).content)
        assertEquals("too big on the phone", (TiAspetta.cmdOf(acts[2], " too big on the phone ")["text"] as kotlinx.serialization.json.JsonPrimitive).content)
        assertEquals("superseded by the hotfix", (TiAspetta.cmdOf(acts[3], " superseded by the hotfix ")["text"] as kotlinx.serialization.json.JsonPrimitive).content)
        val next = all.first { w -> w.kind == "prossimi" }.actions!!
        val reply = next.first { x -> x.textField == "arg" }
        assertEquals("Commit now", (TiAspetta.cmdOf(reply, "Commit now")["arg"] as kotlinx.serialization.json.JsonPrimitive).content)
        assertEquals("turn_blocking", (next.last().cmd["kind"] as kotlinx.serialization.json.JsonPrimitive).content)
    }

    /**
     * app-scheda-compresi-24-12 (contratto 1.182; 23/12, un ok dato due volte): i compiti compresi nell'ok, come oggetti o come i soli id
     * di prima; il comando li porta solo su `approve` e solo se chi manda li ha mostrati.
     */
    @Test fun theOtherTasksOfTheOk() {
        fun item(also: String) = it.pixelbox.cmwatch.contract.ContractJson.json.decodeFromString(it.pixelbox.cmwatch.contract.WaitItem.serializer(), """{"id":"w1","kind":"ok","task":"atlas-keys","also":$also}""")
        val w = item("""[{"task":"atlas-address","short":"Address","title":"The address is asked only when the pin opens"},{"task":"atlas-map","short":"Map","title":null},{"task":"atlas-x"}]""")
        assertEquals(listOf("The address is asked only when the pin opens", "Map", "atlas-x"), TiAspetta.alsoLines(w))
        assertEquals(listOf("atlas-address"), TiAspetta.alsoLines(item("""["atlas-address"]""")))
        assertEquals(emptyList<String>(), TiAspetta.alsoLines(item("null")))
        fun act(op: String) = it.pixelbox.cmwatch.contract.WaitAction("x", "primary", kotlinx.serialization.json.buildJsonObject { put("op", kotlinx.serialization.json.JsonPrimitive(op)); put("arg", kotlinx.serialization.json.JsonPrimitive("atlas-keys")) })
        assertEquals("""["atlas-address","atlas-map","atlas-x"]""", TiAspetta.cmdOf(act("approve"), null, TiAspetta.alsoIds(w))["also"].toString())
        assertEquals(null, TiAspetta.cmdOf(act("approve"), null)["also"])
        assertEquals(null, TiAspetta.cmdOf(act("approve"), null, TiAspetta.alsoIds(item("null")))["also"])
        assertEquals(null, TiAspetta.cmdOf(act("approval_close"), null, TiAspetta.alsoIds(w))["also"])
    }

    @Test fun age() = file["age"]!!.jsonArray.forEach { c ->
        val o = c.jsonObject
        assertEquals(o["out"]!!.jsonPrimitive.content, TiAspetta.age(o["s"]!!.jsonPrimitive.long))
    }
}
