package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.rules.CopiaChat.Block
import it.pixelbox.cmwatch.rules.CopiaChat.Role
import it.pixelbox.cmwatch.rules.CopiaChat.Spot
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** app-copia-elenchi-telefono-30-12: gli stessi casi di web/src/lib/copiaChat.test.ts, e la lettura del testo che dà Compose. */
class CopiaChatTest {
    private fun runs(a: JsonArray) = a.joinToString("") { it.jsonObject["text"]!!.jsonPrimitive.content }
    private fun block(o: JsonObject): Block = when (o["kind"]!!.jsonPrimitive.content) {
        "p" -> Block.P(runs(o["runs"]!!.jsonArray))
        "h" -> Block.H(runs(o["runs"]!!.jsonArray))
        "li" -> Block.Li(o["depth"]!!.jsonPrimitive.int, o["mark"]!!.takeIf { it !is JsonNull }?.jsonPrimitive?.content, runs(o["runs"]!!.jsonArray))
        "code" -> Block.Code(o["text"]!!.jsonPrimitive.content)
        "table" -> Block.Table(o["rows"]!!.jsonArray.map { r -> r.jsonArray.map { runs(it.jsonArray) } })
        else -> Block.Gap
    }

    @Test fun `gli stessi casi del web`() {
        val cases = Json.parseToJsonElement(javaClass.getResource("/copia-cases.json")!!.readText()).jsonObject["text"]!!.jsonArray
        assertEquals(9, cases.size)
        cases.forEach { c -> val o = c.jsonObject; assertEquals(o["name"]!!.jsonPrimitive.content, o["out"]!!.jsonPrimitive.content, CopiaChat.text(o["blocks"]!!.jsonArray.map { block(it.jsonObject) })) }
    }

    // Come sono disegnati: il segno e la voce sono due testi, e Compose li unisce con un a capo.
    private val list = listOf(
        Spot("Che cosa è successo", Role.H), Spot("•", Role.Mark), Spot("21:56: avvia il pagamento.", Role.Item(0, "•")),
        Spot("•", Role.Mark), Spot("21:57: la banca registra la rata.", Role.Item(0, "•")), Spot("•", Role.Mark), Spot("ricevuta", Role.Item(1, "•")), Spot("Fine.", Role.P),
    )
    private fun all(s: List<Spot>) = s.joinToString("\n") { it.text }

    @Test fun `un messaggio intero`() = assertEquals(
        "Che cosa è successo\n- 21:56: avvia il pagamento.\n- 21:57: la banca registra la rata.\n  - ricevuta\n\nFine.", CopiaChat.copied(all(list), list))

    @Test fun `da metà di una voce a metà di un'altra`() =
        assertEquals("avvia il pagamento.\n- 21:57: la banca", CopiaChat.copied("avvia il pagamento.\n•\n21:57: la banca", list))

    @Test fun `la prima voce dal suo inizio ha il segno anche se il pallino non è scelto`() =
        assertEquals("- 21:56: avvia il pagamento.\n- 21:57", CopiaChat.copied("21:56: avvia il pagamento.\n•\n21:57", list))

    @Test fun `una voce sola è il suo testo, col pallino ha il segno`() {
        assertEquals("ricevuta", CopiaChat.copied("ricevuta", list))
        assertEquals("- ricevuta", CopiaChat.copied("•\nricevuta", list))
        assertEquals("banca", CopiaChat.copied("banca", list))
    }

    @Test fun `le etichette dell'app restano fuori`() =
        assertEquals("- ricevuta\n\nFine.", CopiaChat.copied("ricevuta\nCopia\nFine.", list))

    @Test fun `un testo che non è del messaggio non si tocca`() = assertNull(CopiaChat.copied("altro\nancora", list))

    @Test fun `la griglia torna tabella`() {
        val t = listOf("Nome", "Ore", "alfa", "2", "beta", "3").mapIndexed { i, s -> Spot(s, Role.Cell(1, i / 2, i % 2)) }
        assertEquals("Nome\tOre\nalfa\t2\nbeta\t3", CopiaChat.copied(all(t), t))
        assertEquals("beta\t3", CopiaChat.copied("beta\n3", t))
        assertEquals("alfa", CopiaChat.copied("alfa", t))
    }

    @Test fun `anche la tabella larga, disegnata a schede, coi titoli delle colonne`() {
        val head = listOf("Servizio", "Tempo", "Nota")
        val t = listOf(
            Spot("pagamenti", Role.Cell(1, 1, 0, head)), Spot("Tempo: 120 ms", Role.Cell(1, 1, 1, head)), Spot("Nota: regolare", Role.Cell(1, 1, 2, head)),
            Spot("ricevute", Role.Cell(1, 2, 0, head)), Spot("Nota: da rivedere", Role.Cell(1, 2, 2, head)),
        )
        assertEquals("Servizio\tTempo\tNota\npagamenti\t120 ms\tregolare\nricevute\t\tda rivedere", CopiaChat.copied(all(t), t))
        assertEquals("120 ms", CopiaChat.copied("120 ms", t))
    }

    @Test fun `il codice con righe uguali ai testi resta identico`() {
        val s = listOf(Spot("Ecco:", Role.P), Spot("if (a) {\n    b()\n}", Role.Code), Spot("b()", Role.P))
        assertEquals("Ecco:\n\nif (a) {\n    b()\n}\n\nb()", CopiaChat.copied(all(s), s))
        assertEquals("    b()\n}", CopiaChat.copied("    b()\n}", s))
    }
}
