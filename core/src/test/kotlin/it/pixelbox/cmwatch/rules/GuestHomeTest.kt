package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.SessionState
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Contratto 1.177: la home dell'ospite dalla fixture del relay; gemello di `web/src/lib/guestHome.test.ts`. */
class GuestHomeTest {
    private val state = ContractJson.decodeState(Json.parseToJsonElement(Fixtures.read("guest-sample.json")).jsonObject.getValue("state").toString())

    @Test fun oneRowPerFolderMostRecentFirst() {
        val list = GuestHome.pratiche(state)
        assertEquals(listOf("recinzione-parco-02", "collaudo-fontana", "ledger-api"), list.map { it.name })
        assertEquals(GuestHome.Kind.CLOSED, list[0].kind)
        assertNull(list[0].session)
        assertEquals("/home/user/workspaces/personali/pratiche/recinzione-parco-02", list[0].path)
        assertEquals(GuestHome.Kind.ASKING, list[2].kind)
        assertEquals("ledger-api", list[2].session)
        assertEquals(state.sessions[0].question!!.text, list[2].line)
    }

    @Test fun aSessionOfTheFolderSitsInItsProjectRow() {
        val s = state.copy(sessions = listOf(state.sessions[0].copy(project = "personali/pratiche/collaudo-fontana", state = SessionState.BUSY, question = null, toolNote = "scrive la relazione", since = 1797080000)))
        val list = GuestHome.pratiche(s)
        assertEquals(listOf("collaudo-fontana", "recinzione-parco-02"), list.map { it.name })
        assertEquals(GuestHome.Kind.WORKING, list[0].kind)
        assertEquals("scrive la relazione", list[0].line)
        assertEquals(1797080000L, list[0].at)
    }

    @Test fun perTeIsTheOpenQuestions() = assertEquals(listOf("ledger-api"), GuestHome.perTe(state).map { it.name })

    @Test fun searchIgnoresCaseAndAccents() {
        val list = GuestHome.pratiche(state)
        assertEquals(listOf("collaudo-fontana"), GuestHome.filter(list, "COLLAUDO").map { it.name })
        assertEquals(3, GuestHome.filter(list, "  ").size)
        assertEquals(1, GuestHome.filter(listOf(list[0].copy(name = "perizia-città")), "citta").size)
    }

    @Test fun expiredOrAtCapBlocks() {
        val g = state.guest!!
        assertNull(GuestHome.block(g))
        assertEquals(GuestHome.Block.EXPIRED, GuestHome.block(g.copy(expired = true)))
        assertEquals(GuestHome.Block.AT_CAP, GuestHome.block(g.copy(usage = g.usage.copy(atCap = true))))
    }
}
