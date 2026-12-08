package it.pixelbox.cmwatch.contract

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.rules.MasterService
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/**
 * Contratto 1.174 (app-doppioni-08-12): `sessions[].duplicate_of` e l'op close_duplicate, sulla fixture del relay copiata intera in
 * `contract/duplicate-sample.json`; e quando la scheda offre «Chiudi il doppione».
 */
class DuplicateContractTest {
    private val f = Json.parseToJsonElement(Fixtures.read("duplicate-sample.json")).jsonObject
    private val json = ContractJson.json
    private val ops = listOf("prompt", "close", "close_duplicate")

    /**
     * Le sessioni della fixture hanno i campi di `supervisor sessions --json` (`status`, niente id, progetto, da quando): si
     * completano coi valori di un tipo Session, tenendo intatti nome, attached e duplicate_of.
     */
    private fun sessions(): List<Session> = f["sessions"]!!.jsonArray.map { x ->
        val o = x.jsonObject
        val full = buildJsonObject {
            put("id", o["name"]!!); put("project", "personal/control-room"); put("since", 0)
            put("state", o["status"] ?: JsonPrimitive("idle"))
            o.forEach { (k, v) -> if (k != "status") put(k, v) }
        }
        json.decodeFromJsonElement(Session.serializer(), full)
    }

    @Test fun `master-2 è il doppione di master, master no`() {
        val (master, dup) = sessions()
        assertNull(master.duplicateOf); assertTrue(master.attached)
        assertEquals("master", dup.duplicateOf); assertFalse(dup.attached)
    }

    @Test fun `il tasto sta sul doppione senza finestra e solo con l'op offerta`() {
        val (master, dup) = sessions()
        assertTrue(MasterService.closeDuplicateOk(dup, ops))
        assertFalse(MasterService.closeDuplicateOk(master, ops))
        assertFalse(MasterService.closeDuplicateOk(dup, ops - "close_duplicate"))
        assertFalse(MasterService.closeDuplicateOk(dup, null))
        // aperta in una finestra al PC: il relay la rifiuta, la scheda non la offre
        assertFalse(MasterService.closeDuplicateOk(dup.copy(attached = true), ops))
        // al lavoro resta un doppione: il tasto c'è anche se la pulizia (solo a sessione ferma) non la propone
        val busy = dup.copy(state = SessionState.BUSY)
        assertTrue(MasterService.closeDuplicateOk(busy, ops))
        assertNull(MasterService.cleanup(busy, canExit = true, now = 1))
    }

    @Test fun `l'op si scrive come nella fixture, col nome in arg`() {
        // La fixture del relay non scrive `issued`, che per l'app è obbligatorio: si aggiunge prima di leggerla.
        val c = JsonObject(f["cmds"]!!.jsonArray.single().jsonObject + ("issued" to JsonPrimitive(1796745600)))
        val cmd = json.decodeFromJsonElement(Cmd.serializer(), c)
        assertEquals(CmdOp.CLOSE_DUPLICATE, cmd.op); assertEquals("master-2", cmd.arg); assertNull(cmd.session)
        val got = json.encodeToJsonElement(Cmd.serializer(), cmd).jsonObject.filterValues { it !is JsonNull }
        assertEquals(c.filterValues { it !is JsonNull }, got.filterKeys { it in c.keys })
    }

    @Test fun `i risultati - chiuso, rifiuti col motivo in text`() {
        val rs = f["results"]!!.jsonArray.map { json.decodeFromJsonElement(CmdResult.serializer(), it) }
        assertEquals(listOf(true, false, false), rs.map { it.ok })
        assertEquals("chiuso il doppione «master-2»; resta «master»", rs[0].text)
        assertTrue(rs[1].text.contains("aperta in una finestra al PC"))
        assertTrue(rs[2].text.contains("non è il doppione"))
    }
}
