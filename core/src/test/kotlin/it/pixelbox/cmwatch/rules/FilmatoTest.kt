package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Cmd
import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.FilmWord
import it.pixelbox.cmwatch.contract.FilmWords
import it.pixelbox.cmwatch.transport.Transport
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** app-filma-28-12 (contratto 1.194): il filmato allegato e le sue parole. Gli stessi casi di filmato.test.ts. */
class FilmatoTest {
    private val cases = ContractJson.json.parseToJsonElement(javaClass.getResourceAsStream("/filmato-cases.json")!!.bufferedReader().readText()).jsonObject
    private fun of(k: String) = cases[k]!!.jsonArray.map { it.jsonObject }
    private fun JsonObject.s(k: String) = this[k]?.jsonPrimitive?.contentOrNull
    private fun words(xs: List<String>) = xs.mapIndexed { i, x -> FilmWord(i.toDouble(), i + 1.0, x) }

    @Test fun whatIsAFilm() = of("film").forEach { assertEquals(it.s("name"), it["is"]!!.jsonPrimitive.boolean, Filmato.isFilm(it.s("mime"), it.s("name"))) }
    @Test fun whenThePcReads() = of("on").forEach { c ->
        val ops = c["ops"]!!.takeIf { it !is JsonNull }?.jsonArray?.map { it.jsonPrimitive.content }
        assertEquals(c.toString(), c["on"]!!.jsonPrimitive.boolean, Filmato.on(ops, c["any"]!!.jsonPrimitive.boolean))
    }
    @Test fun theMinute() = of("minute").forEach { assertEquals(it.s("is"), Filmato.minute(it["s"]!!.jsonPrimitive.double)) }
    @Test fun whatThePcHeard() {
        of("state").forEach { c ->
            val l = FilmWords(3.0, c["voice"]!!.jsonPrimitive.booleanOrNull, words(List(c["words"]!!.jsonPrimitive.int) { "x" }), c.s("why"))
            assertEquals(c.s("what"), c.s("is"), Filmato.heard(l).name.lowercase())
        }
        assertEquals(Filmato.Heard.UNREAD, Filmato.heard(null))
    }
    @Test fun theSentencesReadAgain() {
        of("clean").forEach { c -> assertEquals(c.s("what"), c["out"]!!.jsonArray.map { it.jsonPrimitive.content }, Filmato.clean(words(c["in"]!!.jsonArray.map { it.jsonPrimitive.content })).map { it.text }) }
        val w = Filmato.clean(words(List(450) { "a".repeat(700) }))
        assertEquals(400 to 600, w.size to w[0].text.length)
    }
    @Test fun howLongThePcKeepsIt() = of("fresh").forEach { c -> assertEquals(c.toString(), c["is"]!!.jsonPrimitive.boolean, Filmato.fresh(c["read"]!!.jsonPrimitive.boolean, 1000, 1000 + c["age"]!!.jsonPrimitive.long)) }
    @Test fun wordsGoWithOneFilmOnly() {
        val w = words(listOf("a"))
        assertEquals(listOf(w, emptyList<FilmWord>(), null, null), listOf(Filmato.sole(listOf(null, w)), Filmato.sole(listOf(emptyList())), Filmato.sole(listOf(w, w)), Filmato.sole(listOf(null))))
    }

    @Test fun theContractIsReadAndWritten() {
        val fx = ContractJson.json.parseToJsonElement(File("../contract/film-words-sample.json").readText()).jsonObject
        val r = ContractJson.decodeFilmWords(fx["result"].toString())
        assertEquals(11.3, r.duration!!, 0.0)
        assertEquals(Filmato.Heard.WORDS, Filmato.heard(r))
        val plain = Cmd("1", CmdOp.REPORT, "blog", "k", 1, "phone")
        assertFalse(ContractJson.encode(plain).contains("\"words\""))
        assertTrue(ContractJson.encode(plain.copy(words = emptyList())).contains("\"words\":[]"))
        assertTrue(ContractJson.encode(plain.copy(op = CmdOp.FILM_WORDS)).contains("\"film_words\""))
        assertEquals(60_000L, Transport.resultTimeoutMs(CmdOp.FILM_WORDS))
    }
}
