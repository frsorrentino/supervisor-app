package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.TranscriptEntry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/** Gli stessi casi di web/src/lib/sceltaTesto.test.ts, dallo stesso file. */
class SceltaTestoTest {
    private val cases = Json.parseToJsonElement(javaClass.getResource("/scelta-testo-cases.json")!!.readText()).jsonObject
    private fun str(o: JsonObject, k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
    private fun each(k: String, f: (JsonObject) -> Unit) = cases[k]!!.jsonArray.also { assert(it.isNotEmpty()) }.forEach { f(it.jsonObject) }

    @Test fun `l'indirizzo toccato dalla selezione`() = each("at") { o ->
        val t = str(o, "text")!!; val s = str(o, "sel")!!; val i = t.indexOf(s)
        assertEquals(str(o, "name"), str(o, "out"), SceltaTesto.urlAt(t, i, i + s.length))
    }

    @Test fun `fra parole uguali decide il posto`() = each("of") { o ->
        var n = 0
        val near = o["near"]!!.jsonPrimitive.int
        assertEquals(str(o, "name"), str(o, "out"), SceltaTesto.urlOf(str(o, "sel")!!, o["blocks"]!!.jsonArray.map { it.jsonPrimitive.content }) { kotlin.math.abs(n++ - near).toFloat() })
    }

    @Test fun `la riga di stato dice la descrizione`() = each("doing") { o ->
        val last = (o["last"] as? JsonObject)?.let { TranscriptEntry(id = "x", role = "tool", tool = str(it, "tool"), text = str(it, "text"), note = str(it, "note")) }
        val out = (o["out"] as? JsonObject)?.let { SceltaTesto.Doing(str(it, "text")!!, it["raw"]!!.jsonPrimitive.boolean) }
        assertEquals(str(o, "name"), out, SceltaTesto.doing(str(o, "tool"), str(o, "tool_note"), last))
    }

    @Test fun `la riga di stato ripete il passo quando dice la stessa cosa`() = each("says") { o ->
        val last = (o["last"] as? JsonObject)?.let { TranscriptEntry(id = "x", role = "tool", tool = str(it, "tool"), text = str(it, "text"), note = str(it, "note")) }
        assertEquals(str(o, "name"), o["out"]!!.jsonPrimitive.boolean, SceltaTesto.saysStep(SceltaTesto.doing(str(o, "tool"), str(o, "tool_note"), last), last))
    }

    @Test fun `dei miei messaggi si legge solo il testo mio`() = each("mine") { o -> assertEquals(str(o, "name"), str(o, "out"), SceltaTesto.own(str(o, "text")!!)) }
}
