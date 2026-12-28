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

    /** Contratto 1.188 (app-lavori-insieme-28-12): `works_all` sull'esempio del relay copiato intero in `contract/works-all-sample.json`. */
    @Test fun `works_all, coi tre campi nuovi`() {
        val a = Json.parseToJsonElement(Fixtures.read("works-all-sample.json")).jsonObject
        val p = ContractJson.decodeWorksAll(a.getValue("answer").toString())
        assertEquals(24, p.yesterday); assertEquals(listOf("orbit-docs" to "orbit-docs", "stu-atlas-shop" to "atlas-shop"), p.sessions.map { it.session to it.name })
        assertEquals("image", p.sessions[0].cover?.kind); assertNull(p.sessions[1].cover)
        assertEquals(listOf(null, 1798389960L, null, null), p.sessions[0].works.map { it.checking }); assertEquals(listOf(null, null, true, null), p.sessions[0].works.map { it.night })
        assertEquals(p.rev, a.getValue("state").jsonObject.getValue("works_all_rev").jsonPrimitive.content)
        val st = ContractJson.decodeState("""{"v":1,"ts":0,"host":"h","works_all_rev":"0a1b2c3d"}""")
        assertEquals("0a1b2c3d", st.worksAllRev)
    }
}
