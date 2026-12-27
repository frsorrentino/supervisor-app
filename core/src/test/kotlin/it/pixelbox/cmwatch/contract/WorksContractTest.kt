package it.pixelbox.cmwatch.contract

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.rules.LavoriAree
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** Contratto 1.184 (app-lavori-per-aree-27-12): l'op `works` sull'esempio del relay copiato intero in `contract/works-sample.json`. */
class WorksContractTest {
    private val f = Json.parseToJsonElement(Fixtures.read("works-sample.json")).jsonObject
    private fun page(k: String) = ContractJson.decodeWorks(f.getValue(k).toString())

    @Test fun `i tre casi del relay`() {
        assertEquals(listOf(LavoriAree.Mode.AREAS, LavoriAree.Mode.FLAT, LavoriAree.Mode.FILES), listOf("with_areas", "under_six", "no_works").map { LavoriAree.mode(page(it)) })
    }

    @Test fun `ogni lavoro cade in un'area che c'è, e i conti tornano`() {
        val p = page("with_areas")
        assertEquals(LavoriAree.tally(p, null).total, p.areas.sumOf { LavoriAree.tally(p, it.name).total })
        p.areas.forEach { a -> assertEquals(a.name, LavoriAree.tally(p, a.name).total, LavoriAree.rows(p, a.name, all = true).works.size) }
    }

    @Test fun `works_rev arriva nella riga della sessione`() {
        val row = buildJsonObject { put("id", "x"); put("account", "a"); put("project", "p"); put("state", "idle"); put("since", 0); f.getValue("session_row").jsonObject.forEach { (k, v) -> put(k, v) } }
        assertEquals("0a1b2c3d", ContractJson.json.decodeFromJsonElement(Session.serializer(), row).worksRev)
    }
}
