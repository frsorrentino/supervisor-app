package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.contract.*
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** app-pubblica-avanzamento-27-12: gli stessi casi di web/src/lib/uscita.test.ts, in core/src/test/resources/uscita-cases.json. */
class UscitaTest {
    private val f = ContractJson.json.parseToJsonElement(javaClass.getResource("/uscita-cases.json")!!.readText()).jsonObject
    private fun rows(k: String) = f.getValue(k).jsonArray.map { it.jsonObject }
    private fun JsonObject.str(k: String) = getValue(k).jsonPrimitive.contentOrNull
    private fun words(lang: String) = f.getValue("words").jsonObject.getValue(lang).jsonObject.let { w ->
        fun s(k: String) = w.str(k)!!
        Uscita.Words(s("site"), s("phone"), s("theSite"), s("thePhone"), s("theRelease"), s("and"), s("soon"), s("going"), s("goingTo"), s("out"), s("outF"), s("outMany"), s("left"), s("leftMany"),
            s("stop"), s("stopF"), s("stopMany"), s("redTests"), s("allOut"), s("allOutBare"), s("stays"), s("stayMany"), s("fixes"))
    }

    @Test fun `che cosa dice il tasto`() = rows("show").forEach { c ->
        val items = c.getValue("items").jsonArray.map { i -> i.jsonArray.map { it.jsonPrimitive.contentOrNull }.let { (n, s, why) -> ExitItem(n!!, s!!, 1000, why = why) } }
        val o = c.getValue("out").jsonObject
        assertEquals(
            c.str("name"),
            Uscita.Show(Uscita.Tone.valueOf(o.str("tone")!!.uppercase()), o.getValue("done").jsonPrimitive.int, o.getValue("all").jsonPrimitive.int, o.str("text")!!, o.str("note")),
            Uscita.show(Exit("alfa-1", state = c.str("state")!!, items = items), words(c.str("lang")!!)),
        )
    }

    @Test fun `quale voce è di questa scheda`() = rows("of").forEach { c ->
        val list = (c.getValue("list") as? kotlinx.serialization.json.JsonArray)?.map { x -> Exit(x.jsonArray[0].jsonPrimitive.content, okAt = x.jsonArray[1].jsonPrimitive.long) }
        assertEquals(c.str("name"), c.getValue("out").jsonPrimitive.longOrNull, Uscita.of(list, c.str("task"), c.getValue("since").jsonPrimitive.long)?.okAt)
    }

    @Test fun `quando la scheda resta aperta`() = rows("follows").forEach { c ->
        fun act(label: String, style: String) = WaitAction(label = label, style = style, cmd = JsonObject(mapOf("op" to JsonPrimitive("approve"))))
        val w = WaitItem("w1", type = "carta", kind = "ok", label = "decide", text = "x", task = c.str("task"), card = WaitCard(what = c.str("what"), where = c.str("where")), actions = listOf(act("Approva", "primary"), act("Chiudi senza ok", "secondary")))
        assertEquals(c.str("name"), c.getValue("out").jsonPrimitive.boolean, Uscita.follows(w, c.getValue("action").jsonPrimitive.int))
    }

    @Test fun `la scheda aspetta due minuti la voce del PC, e un'uscita finita resta detta`() {
        val run = Exit("alfa-1", okAt = 1000, state = "run"); val end = Exit("alfa-1", okAt = 1000, state = "ok")
        assertEquals("wait", Uscita.shown(null, "alfa-1", 1000, null, null, 1000 + Uscita.GRACE_S - 1)?.state)
        assertNull(Uscita.shown(null, "alfa-1", 1000, null, null, 1000 + Uscita.GRACE_S))
        assertEquals(run, Uscita.shown(listOf(run), "alfa-1", 1000, null, null, 9000))
        assertEquals("tolta dal PC", end, Uscita.shown(null, "alfa-1", 1000, null, end, 9000))
        assertEquals("ripartita dopo la fine", run, Uscita.shown(listOf(run), "alfa-1", 1000, null, end, 9000))
        assertEquals("riaperta dall'archivio", run, Uscita.shown(listOf(run), "alfa-1", null, 990, null, 9000))
        assertNull("una scheda di prima", Uscita.shown(null, "alfa-1", null, 990, null, 1000))
        assertNull("ancora aperta", Uscita.shown(listOf(run), "alfa-1", null, null, null, 1000))
    }

    @Test fun `lo stato del PC porta le uscite`() {
        val raw = Fixtures.read("state-2-idle.json")
        val st = ContractJson.decodeState(raw)
        assertNull(st.exits)
        val one = """{"task":"alfa-1","short":"Lavori","session":"alfa","ok_at":5,"state":"run","end":null,"items":[{"name":"sito","state":"ok","at":6,"url":null}]}"""
        val e = ContractJson.decodeState(raw.trimEnd().removeSuffix("}") + ""","exits":[$one]}""").exits!!.single()
        assertEquals(Exit("alfa-1", "Lavori", "alfa", 5, "run", null, listOf(ExitItem("sito", "ok", 6))), e)
        assertEquals("Lavori", Uscita.title(e)); assertEquals("alfa-1", Uscita.title(e.copy(short = null)))
    }
}
