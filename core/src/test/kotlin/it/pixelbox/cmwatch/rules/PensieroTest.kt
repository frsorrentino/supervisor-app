package it.pixelbox.cmwatch.rules

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Test

/** app-parole-pensiero-25-12. Gli stessi casi, e lo stesso elenco, di web/src/lib/pensiero.test.ts: se divergono, uno dei due cade. */
class PensieroTest {
    private val cases = Json.parseToJsonElement(javaClass.getResource("/pensiero-cases.json")!!.readText()).jsonObject
    private val words = cases["words"]!!.jsonArray.map { it.jsonPrimitive.content }

    @Test fun `l'elenco e' quello del web`() = assertEquals(words, Pensiero.PAROLE)

    @Test fun `la parola del momento`() = cases["cases"]!!.jsonArray.also { assertEquals(11, it.size) }.forEach {
        val o = it.jsonObject
        fun s(k: String) = o[k]!!.jsonPrimitive.content
        assertEquals(s("name"), s("out"), Pensiero.parola(s("session"), o["turn"]!!.jsonPrimitive.long, o["now"]!!.jsonPrimitive.long))
    }

    @Test fun `non si ripete finche' non sono passate tutte`() = listOf("tema-plasma", "blog", "a").forEach { n ->
        assertEquals(words.size, words.indices.map { Pensiero.parola(n, 1000, 1000 + it * 20L) }.toSet().size)
    }
}
