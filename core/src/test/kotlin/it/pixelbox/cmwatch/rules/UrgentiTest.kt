package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Attention
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Event
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.Urgency
import it.pixelbox.cmwatch.contract.WaitItem
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.booleanOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** app-schede-urgenti-28-12 (contratto 1.193): le schede urgenti in cima a «Per te». Gli stessi casi di urgenti.test.ts. */
class UrgentiTest {
    private val cases = ContractJson.json.parseToJsonElement(javaClass.getResourceAsStream("/urgenti-cases.json")!!.bufferedReader().readText()).jsonObject
    private val fx = ContractJson.json.parseToJsonElement(File("../contract/schede-urgenti-sample.json").readText()).jsonObject
    private fun JsonObject.s(k: String) = this[k]?.jsonPrimitive?.contentOrNull
    private val urgency = ContractJson.json.decodeFromJsonElement(Urgency.serializer(), fx["attese_urgency"]!!)
    private fun w(id: String, session: String?, at: Long, u: Urgency? = null, blocking: Boolean? = null, label: String = "decide") =
        WaitItem(id, type = "carta", kind = "ok", label = label, session = session, task = id, text = id, at = at, state = "open", blocking = blocking, urgency = u)

    @Test fun theContractIsRead() {
        val a = ContractJson.json.decodeFromJsonElement(Attention.serializer(), fx["attention"]!!)
        assertEquals("falla", a.urgency?.reason)
        assertEquals("Chiunque può leggere il database, senza login", urgency.meanwhile)
        val e = ContractJson.json.decodeFromJsonElement(Event.serializer(), fx["event"]!!)
        assertTrue(e.urgent)
        assertEquals(urgency, e.urgency)
    }

    @Test fun urgentAboveTheBlockingOnesOldestFirstAndOnlyOnce() {
        val o = PerTe.splitBlocking(PerTe.groupsOf(listOf(
            w("a1", "albo", 100), w("u2", "shop", 90, urgency, true), w("b1", "shop", 10, blocking = true), w("u1", "albo", 50, urgency), w("u0", null, 70, urgency),
        )))
        assertEquals(listOf("u1" to "albo", "u0" to null, "u2" to "shop"), o.urgent.map { it.voce.key to it.session })
        assertEquals(listOf("b1"), o.top.map { it.voce.key })
        assertEquals(listOf("albo" to listOf("a1")), o.groups.map { g -> g.session to g.voci.map { it.key } })
    }

    @Test fun inTheSessionTheyComeFirst() {
        val items = PerTe.voci(listOf(w("r", "albo", 1, label = "reply"), w("a", "albo", 2), w("u", "albo", 3, urgency)), "albo")
        assertEquals(listOf("u", "r", "a"), items.map { it.key })
    }

    @Test fun openFor() = cases["openFor"]!!.jsonArray.map { it.jsonObject }.forEach { x ->
        val o = Urgenti.openFor(x["s"]!!.jsonPrimitive.long)
        assertEquals(x.s("name"), x["n"]!!.jsonPrimitive.long to x.s("unit"), o.n to o.unit.key)
    }

    @Test fun undo() = cases["undo"]!!.jsonArray.map { it.jsonObject }.forEach { x ->
        val ok = x["approve"]?.jsonPrimitive?.booleanOrNull
        val advice = if (ok != null) PerTe.Advice(ok, null) else x.s("option")?.let { PerTe.Advice(null, it) }
        assertEquals(x.s("name"), x.s("out"), Urgenti.undoOf(advice, x.s("undo"))?.key)
    }

    @Test fun reason() = cases["reason"]!!.jsonArray.map { it.jsonObject }.forEach { x -> assertEquals(x.s("out"), Urgenti.reasonOf(Urgency(x.s("in")!!, "", 0)).key) }

    /** Bacheca, chiusa di base, si mostra aperta finché c'è un'urgente; chiusa a mano resta chiusa fino alla prossima. */
    @Test fun theBoardOpensForAnUrgentOne() {
        val cats = listOf(HomeCats.Cat("you", false, emptyList()), HomeCats.Cat("work", false, emptyList()))
        assertEquals(listOf(true, false), Urgenti.withUrgent(cats, true).map { it.open })
        assertEquals(cats, Urgenti.withUrgent(cats, false))
        val shut = Riquadri.toggle(Riquadri.State(), Riquadri.Kind.PERTE, listOf("u1"))
        assertFalse(Riquadri.isOpen(shut, Riquadri.Kind.PERTE, listOf("u1")))
        assertTrue(Riquadri.isOpen(shut, Riquadri.Kind.PERTE, listOf("u1", "u2")))
    }

    /** L'avviso dice la riga semplice, mai il titolo tecnico; senza `urgency` resta quello di prima. */
    @Test fun theNoticeSaysThePlainLine() {
        val e = ContractJson.json.decodeFromJsonElement(Event.serializer(), fx["event"]!!)
        assertEquals("Chiunque può leggere il database, senza login", Urgenti.noticeOf(e))
        assertNull(Urgenti.noticeOf(e.copy(urgent = false, urgency = null)))
        // Il testo ripulito dai segreti vince sulla riga com'è scritta.
        assertEquals("riga pulita", Urgenti.noticeOf(e.copy(preview = it.pixelbox.cmwatch.contract.EventPreview("t", "riga pulita"))))
    }

    /** Il promemoria suona finché la scheda aspetta: la voce di `attention` ha lo stesso ref dell'evento. */
    @Test fun itRingsWhileTheCardWaits() {
        val a = ContractJson.json.decodeFromJsonElement(Attention.serializer(), fx["attention"]!!)
        val e = ContractJson.json.decodeFromJsonElement(Event.serializer(), fx["event"]!!)
        val st = State(v = 1, ts = 0, host = "pc", sessions = emptyList(), attention = listOf(a))
        assertTrue(StrongAlert.open(st, e))
        assertFalse(StrongAlert.open(st.copy(attention = emptyList()), e))
    }

    /** La demo ha una scheda urgente sola, inventata; approvata, esce dalle attese. */
    @Test fun theDemoHasOneAndTheOkClosesIt() = kotlinx.coroutines.runBlocking<Unit> {
        val fake = it.pixelbox.cmwatch.transport.FakeTransport(load = { File("../contract/$it.json").readText() })
        // Un id per comando: il finto relay a un id già visto ridà l'esito di prima.
        var n = 0
        suspend fun urgent() = ContractJson.decodeWaits(fake.send(it.pixelbox.cmwatch.contract.Cmd(id = "a${n++}", op = it.pixelbox.cmwatch.contract.CmdOp.ATTESE, issued = 0, by = "t")).text).items.filter { w -> w.urgency != null }
        val u = urgent().single()
        assertTrue(u.urgency!!.meanwhile.length <= 90)
        assertEquals(true, PerTe.voceOf(u).main?.tap)
        assertEquals(PerTe.voceOf(u).wait.actions!!.first().label, Urgenti.mainLabel(PerTe.voceOf(u)))
        assertTrue(fake.send(it.pixelbox.cmwatch.contract.Cmd(id = "c2", op = it.pixelbox.cmwatch.contract.CmdOp.APPROVE, arg = u.task, issued = 0, by = "t")).ok)
        assertEquals(emptyList<WaitItem>(), urgent())
    }
}
