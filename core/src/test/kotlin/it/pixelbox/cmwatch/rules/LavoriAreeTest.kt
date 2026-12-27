package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Work
import it.pixelbox.cmwatch.contract.WorkArea
import it.pixelbox.cmwatch.contract.WorkFile
import it.pixelbox.cmwatch.contract.WorksPage
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Test

/** app-lavori-per-aree-27-12: gli stessi casi di web/src/lib/lavoriAree.test.ts, in core/src/test/resources/lavori-aree-cases.json. */
class LavoriAreeTest {
    private val f = ContractJson.json.parseToJsonElement(javaClass.getResource("/lavori-aree-cases.json")!!.readText()).jsonObject
    private val day = f.getValue("day").jsonPrimitive.long
    private fun page(k: String): WorksPage = ContractJson.decodeWorks(f.getValue("pages").jsonObject.getValue(k).toString())
    private fun work(p: String, id: String): Work = page(p).works.first { it.id == id }
    private fun objects(k: String): List<JsonObject> = f.getValue(k).jsonArray.map { it.jsonObject }
    private fun tuples(k: String): List<JsonArray> = f.getValue(k).jsonArray.map { it.jsonArray }
    private fun JsonObject.str(k: String): String? = getValue(k).jsonPrimitive.contentOrNull
    private fun JsonArray.str(i: Int): String? = get(i).jsonPrimitive.contentOrNull
    private fun JsonObject.ids(k: String): List<String> = getValue(k).jsonArray.map { it.jsonPrimitive.content }

    @Test fun `come si mostra la risposta`() = tuples("mode").forEach { assertEquals(it.str(0), it.str(1)!!.uppercase(), LavoriAree.mode(page(it.str(0)!!)).name) }

    @Test fun `Ora e Poi`() = objects("head").forEach { c ->
        val h = LavoriAree.head(page(c.str("page")!!), c.getValue("n").jsonPrimitive.int)
        assertEquals(c.toString(), c.str("now") to c.ids("next"), h.now?.id to h.next.map { it.id })
    }

    @Test fun `i conteggi della riga e della barra`() = objects("tally").forEach { c ->
        val o = c.getValue("out").jsonObject
        fun n(k: String) = o.getValue(k).jsonPrimitive.int
        assertEquals(c.toString(), LavoriAree.Tally(n("done"), n("now"), n("mine"), n("queue"), n("failed"), n("total")), LavoriAree.tally(page(c.str("page")!!), c.str("area")))
    }

    @Test fun `le righe di un'area aperta`() = objects("rows").forEach { c ->
        val r = LavoriAree.rows(page(c.str("page")!!), c.str("area"), c.getValue("all").jsonPrimitive.boolean)
        assertEquals(c.str("name"), listOf(c.getValue("older").jsonPrimitive.int, c.getValue("from").jsonPrimitive.longOrNull, c.getValue("fold").jsonPrimitive.content.toBoolean(), c.ids("ids")), listOf(r.older, r.from, r.fold, r.works.map { it.id }))
    }

    @Test fun `la colonna del quando`() = tuples("when").forEach {
        assertEquals(it.str(1), LavoriAree.When(LavoriAree.WhenKind.valueOf(it.str(2)!!.uppercase()), it[3].jsonPrimitive.long), LavoriAree.whenOf(work(it.str(0)!!, it.str(1)!!), day))
    }

    @Test fun `il puntino di un file non visto sale sul lavoro e sull'area`() {
        val u = f.getValue("unseen").jsonObject
        val p = page(u.str("page")!!)
        assertEquals(u.ids("works"), p.works.filter { LavoriAree.unseen(it) }.map { it.id })
        assertEquals(u.ids("areas"), p.areas.map { it.name }.filter { LavoriAree.unseen(p, it) })
    }

    @Test fun `l'icona del file`() = tuples("icon").forEach { assertEquals(it.str(1), it.str(2)?.uppercase(), LavoriAree.fileIcon(work(it.str(0)!!, it.str(1)!!))?.name) }

    /** app-lavori-immagini-27-12 (Franz 27/12 20:09): dentro un lavoro le immagini si vedono, non sono tasti. */
    @Test fun `i file di un lavoro aperto`() = objects("files").forEach { c ->
        val w = Work(id = "w", short = "w", state = "done", files = c.getValue("files").jsonArray.map { x -> WorkFile(id = x.jsonArray.str(0)!!, kind = x.jsonArray.str(1)!!) })
        val r = LavoriAree.filesOf(w, c.getValue("all").jsonPrimitive.boolean)
        assertEquals(c.str("name"), listOf(c.ids("pics"), c.ids("docs"), c.getValue("more").jsonPrimitive.int), listOf(r.pics.map { it.id }, r.docs.map { it.id }, r.more))
    }

    @Test fun `la durata nell'angolo`() = tuples("clip").forEach { assertEquals(it.toString(), it.str(2), LavoriAree.clip(WorkFile(id = "x", kind = it.str(0)!!, durationS = it[1].jsonPrimitive.doubleOrNull))) }

    @Test fun `l'area aperta all'inizio`() = tuples("first").forEach { assertEquals(it.toString(), it.str(2), LavoriAree.firstOpen(page(it.str(0)!!), it.str(1))) }

    @Test fun `i tre più recenti`() = tuples("recent").forEach { assertEquals(it.str(0), it[1].jsonArray.map { x -> x.jsonPrimitive.content }, LavoriAree.recent(page(it.str(0)!!)).map { w -> w.id }) }

    // app-lavori-aspetto-27-12 (Franz 27/12 21:13, «Griglia»).
    private fun JsonArray.ints(i: Int): List<Int> = get(i).jsonArray.map { it.jsonPrimitive.int }
    /** «done:image video» → un lavoro fatto con due file. */
    private fun made(x: String, i: Int, area: String? = null, pre: String = "w") = Work(
        id = "$pre$i", short = x, state = x.substringBefore(':'), area = area,
        files = x.substringAfter(':').split(' ').filter { it.isNotEmpty() }.mapIndexed { k, kind -> WorkFile("$pre${i}f$k", kind) },
    )

    @Test fun `la data che il testo dice già`() = tuples("dated").forEach { assertEquals(it.toString(), it[2].jsonPrimitive.boolean, LavoriAree.dated(it.str(1), it.str(0)!!)) }
    @Test fun `la linea di fermate`() = tuples("stops").forEach {
        val (done, failed, mine, now, queue) = it.ints(0)
        assertEquals(it.toString(), it.str(2), LavoriAree.stops(LavoriAree.Tally(done, now, mine, queue, failed, 0), it[1].jsonPrimitive.int))
    }
    @Test fun `i posti`() = tuples("slots").forEach { assertEquals(it.toString(), it[2].jsonPrimitive.int, LavoriAree.slots(it[0].jsonPrimitive.int.toFloat(), it[1].jsonPrimitive.int.toFloat())) }
    @Test fun `da dove parte ogni fermata`() = tuples("marks").forEach { assertEquals(it.toString(), it.ints(2), LavoriAree.marks(it.str(0)!!, it.str(1)!!)) }
    @Test fun `l'ordine della griglia`() = tuples("order").forEach { assertEquals(it.toString(), it.ints(3), LavoriAree.order(it[0].jsonPrimitive.int, it.str(1)?.toInt(), it[2].jsonPrimitive.int)) }

    @Test fun `griglia, righe, finite`() = objects("looks").forEach { c ->
        val areas = c.getValue("areas").jsonObject
        val works = areas.flatMap { (a, l) -> l.jsonArray.mapIndexed { i, x -> made(x.jsonPrimitive.content, i, a, a) } }
        fun n(a: String, state: String) = works.count { it.area == a && it.state == state }
        val counts = areas.keys.map { WorkArea(it, n(it, "done"), n(it, "now"), n(it, "queued"), n(it, "waiting"), n(it, "failed")) }
        assertEquals(c.str("name"), LavoriAree.Looks(c.ids("grid"), c.ids("rows"), c.ids("over")), LavoriAree.looks(WorksPage(areas = counts, works = works)))
    }
    @Test fun `la copertina`() = objects("covers").forEach { c ->
        assertEquals(c.str("name"), c.ids("ids"), LavoriAree.covers(WorksPage(works = c.ids("works").mapIndexed { i, x -> made(x, i) }), null).map { it.file.id })
    }
}
