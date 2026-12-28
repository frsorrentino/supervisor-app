package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Work
import it.pixelbox.cmwatch.contract.WorksPage
import kotlinx.serialization.json.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** app-lavori-insieme-28-12: gli stessi casi di web/src/lib/insieme.test.ts, in core/src/test/resources/lavori-insieme-cases.json. */
class InsiemeTest {
    private val f = ContractJson.json.parseToJsonElement(javaClass.getResource("/lavori-insieme-cases.json")!!.readText()).jsonObject
    private fun tuples(k: String): List<JsonArray> = f.getValue(k).jsonArray.map { it.jsonArray }
    private fun JsonArray.str(i: Int): String = get(i).jsonPrimitive.content
    private fun JsonArray.num(i: Int): Double = get(i).jsonPrimitive.double
    private fun JsonElement.names(): List<String> = jsonArray.map { it.jsonPrimitive.content }
    private fun sessione(o: JsonObject) = Insieme.Sessione(
        o.getValue("open").jsonPrimitive.boolean, o.getValue("busy").jsonPrimitive.boolean, o.getValue("idle").jsonPrimitive.intOrNull, o.getValue("note").jsonPrimitive.contentOrNull,
    )
    private val view = f.getValue("view").jsonObject
    private val all = Insieme.of(
        ContractJson.decodeWorksAll(f.getValue("page").toString()), { n -> f.getValue("state").jsonObject[n]?.let { sessione(it.jsonObject) } },
        f.getValue("standby").names().toSet(), f.getValue("day").jsonPrimitive.long,
    )

    @Test fun `le sessioni, e in che gruppo stanno`() {
        val out = mapOf("live" to all.live, "rows" to all.rows, "busy" to all.busy, "rest" to all.rest, "still" to all.still, "waits" to all.waits, "ready" to all.ready, "parked" to all.parked)
        out.forEach { (k, l) -> assertEquals(k, view.getValue(k).names(), l.map { it.name }) }
    }

    @Test fun `i fatti di oggi in ordine, quanti sono, quanti restano`() =
        assertEquals(listOf(view.getValue("done").names(), view.getValue("count").jsonPrimitive.int, view.getValue("left").jsonPrimitive.int), listOf(all.done.map { it.w.id }, all.count, all.left))

    @Test fun `la linea di ogni sessione e le sue parole`() = f.getValue("lines").jsonArray.map { it.jsonObject }.forEach { c ->
        val r = (all.live + all.rest).first { it.name == c.getValue("session").jsonPrimitive.content }
        assertEquals(c.toString(), listOf(c.getValue("past").jsonPrimitive.content, c.getValue("next").jsonPrimitive.content), listOf(Insieme.past(r), Insieme.next(r)))
        assertEquals(c.toString(), c.getValue("words").jsonArray.map { it.jsonArray.str(0) to it.jsonArray[1].jsonPrimitive.int }, Insieme.parole(r).map { it.k.name.lowercase() to it.n })
    }

    @Test fun `un lavoro in corso è fermo se la sessione è chiusa o non si muove da mezz'ora`() = tuples("going").forEach { c ->
        assertEquals(c.toString(), c[3].jsonPrimitive.boolean, Insieme.going(Insieme.Sessione(c[0].jsonPrimitive.boolean, c[1].jsonPrimitive.boolean, c[2].jsonPrimitive.intOrNull, null)))
    }

    @Test fun `i posti dei segni e quanto è lunga la linea`() {
        tuples("posti").forEach { c -> assertEquals(c.toString(), c[2].jsonArray.map { it.jsonPrimitive.int }, Insieme.posti(c.str(0), c.num(1))) }
        tuples("lungo").forEach { c -> assertEquals(c.toString(), c.num(2), Insieme.lungo(c.str(0), c.num(1)), 0.0) }
    }

    @Test fun `quello che non ci sta si accorcia`() {
        tuples("next_fit").forEach { c -> assertEquals(c.toString(), c.str(3), Insieme.entra(c.str(0), c.num(1), c.num(2))) }
        tuples("past_fit").forEach { c -> assertEquals(c.toString(), c.str(3), Insieme.entraPrima(c.str(0), c.num(1), c.num(2))) }
    }

    @Test fun `i tre segni nella linea di un'area`() = tuples("signs").forEach { c ->
        val checks = c[2].jsonArray.map { it.jsonPrimitive.int }
        val works = c[1].names().mapIndexed { i, s -> Work(id = "w$i", state = s, checking = if (i in checks) 1 else null) }
        assertEquals(c.toString(), c.str(4), LavoriAree.segni(WorksPage(works = works), null, c.str(0), c[3].jsonPrimitive.boolean))
    }
}
