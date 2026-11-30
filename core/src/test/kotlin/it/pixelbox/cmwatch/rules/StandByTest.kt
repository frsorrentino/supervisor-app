package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Cmd
import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.Commitment
import it.pixelbox.cmwatch.contract.CommitmentPause
import it.pixelbox.cmwatch.contract.ContractJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-standby-per-te-26-11 (contratto 1.163): i compiti messi da parte da «Per te» e l'elenco «In stand by». */
class StandByTest {
    private fun c(task: String, waits: String?, at: Long = 100, short: String? = null, session: String? = "win:alfa") =
        Commitment(task = task, title = "Il titolo lungo di $task", session = session, short = short, paused = waits?.let { CommitmentPause("motivo", at, "franz", if (it == "-") null else it) })

    @Test fun onlyTheTasksSetAsideAreListed() {
        val list = StandBy.items(listOf(c("a", "standby"), c("b", "person"), c("c", "external"), c("d", "-"), c("e", null)))
        assertEquals(listOf("a"), list.map { it.task })
    }

    @Test fun theShortTitleTheSessionAndSince() {
        val one = StandBy.items(listOf(c("a", "standby", at = 1_700, short = "Video promo"))).single()
        assertEquals(StandBy.Item("a", "Video promo", "win:alfa", 1_700), one)
        assertEquals("senza titolo breve il titolo", "Il titolo lungo di b", StandBy.items(listOf(c("b", "standby", short = "  "))).single().title)
    }

    @Test fun theMostRecentFirstAndTheResumedOnesOut() {
        val all = listOf(c("old", "standby", at = 10), c("new", "standby", at = 30), c("mid-b", "standby", at = 20), c("mid-a", "standby", at = 20))
        assertEquals(listOf("new", "mid-a", "mid-b", "old"), StandBy.items(all).map { it.task })
        assertEquals("ripreso da qui, fuori finché lo stato non lo dice", listOf("new", "old"), StandBy.items(all, gone = setOf("mid-a", "mid-b")).map { it.task })
        assertTrue(StandBy.items(null).isEmpty())
    }

    @Test fun resumeOnlyWithARelayThatKnowsTheOp() {
        assertTrue(StandBy.canResume(listOf("attese", "standby")))
        assertFalse(StandBy.canResume(listOf("attese", "silence")))
        assertFalse(StandBy.canResume(null))
    }

    @Test fun theCommandCarriesOnAsABooleanAndThePauseReadsWaits() {
        val json = ContractJson.json.encodeToString(Cmd.serializer(), Cmd("id1", CmdOp.STANDBY, null, "app-y", 5, "phone", device = "phone", on = false))
        assertTrue(json, json.contains("\"op\":\"standby\"") && json.contains("\"on\":false") && json.contains("\"arg\":\"app-y\""))
        assertFalse("senza on, il campo non c'è", ContractJson.json.encodeToString(Cmd.serializer(), Cmd("id2", CmdOp.PROMPT, "s", "x", 5, "phone")).contains("\"on\""))
        val p = ContractJson.json.decodeFromString(CommitmentPause.serializer(), """{"reason":"Stand by","at":12,"by":"franz","waits":"standby","recheck":null}""")
        assertEquals("standby", p.waits)
    }
}
