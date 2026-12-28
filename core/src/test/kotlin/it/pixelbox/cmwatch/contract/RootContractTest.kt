package it.pixelbox.cmwatch.contract

import it.pixelbox.cmwatch.Fixtures
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/**
 * Contratto 1.173 (app-root-approva-07-12): le schede «Comando di root» nello stato (`state.root`) e le cinque op root_*, sulla
 * fixture del relay copiata intera in `contract/root-sample.json`.
 */
class RootContractTest {
    private val f = Json.parseToJsonElement(Fixtures.read("root-sample.json")).jsonObject
    private val json = ContractJson.json

    @Test fun `state root - in attesa consueta con avviso, fuori elenco col perché, finita con exit e coda`() {
        val state = json.decodeFromString(State.serializer(), """{"v":1,"ts":1,"host":"yoga","root":${f["root"]}}""")
        val root = state.root!!
        assertEquals(3, root.size)
        val (fin, cons, fuori) = root
        assertEquals("finita", fin.stato); assertEquals(0, fin.exit); assertEquals(9L, fin.durataS); assertFalse(fin.troncato)
        assertTrue(fin.coda!!.contains("fonts-noto-color-emoji")); assertEquals(1796678560L, fin.firmata)
        assertEquals(listOf("/usr/bin/apt", "install", "-y", "plasma-workspace-x", "libkf6notifications-data"), cons.comando)
        assertTrue(cons.consueto); assertTrue(cons.avviso!!.startsWith("sorgenti apt non Ubuntu")); assertEquals(RootStato.IN_ATTESA, cons.statoNoto)
        assertFalse(fuori.consueto); assertTrue(fuori.fuoriElenco!!.startsWith("rm non è"))
        assertEquals(600L, fuori.scade - fuori.creata)
        val after = json.decodeFromString(State.serializer(), """{"v":1,"ts":1,"host":"yoga","root":${f["root_after"]}}""").root!!
        assertEquals(listOf(RootStato.FINITA, RootStato.IN_ESECUZIONE, RootStato.RIFIUTATA), after.map { it.statoNoto })
        assertEquals(RootStato.ALTRO, RootRequest("x", "s", "", listOf("a"), "a", "s", 0, 0, stato = "mai-visto").statoNoto)
    }

    /** Contratto 1.189 (app-root-dispositivo-28-12): il dispositivo che può approvare; null o assente, nessuno. */
    @Test fun `root_device - chi può approvare, null o assente`() {
        fun st(x: String) = json.decodeFromString(State.serializer(), """{"v":1,"ts":1,"host":"yoga"$x}""").rootDevice
        assertEquals(RootDevice("uid-telefono", "Pixel di prova", "phone", 1796670000), st(""","root_device":${f["root_device"]}"""))
        assertNull(st(""","root_device":null""")); assertNull(st(""))
        assertNull(st(""","root_device":{"id":"x","name":"y","kind":null}""")!!.kind)
    }

    @Test fun `senza root uno stato di prima si legge come prima`() {
        assertNull(json.decodeFromString(State.serializer(), Fixtures.stateIdle).root)
    }

    @Test fun `le cinque op si scrivono come nella fixture`() {
        for (c in f["cmds"]!!.jsonArray) {
            val want = c.jsonObject.filterValues { it !is JsonNull }
            val cmd = json.decodeFromJsonElement(Cmd.serializer(), c)
            val got = json.encodeToJsonElement(Cmd.serializer(), cmd).jsonObject.filterValues { it !is JsonNull }
            assertEquals(want, got)
        }
        val reg = json.decodeFromJsonElement(Cmd.serializer(), f["cmds"]!!.jsonArray[3])
        assertEquals(CmdOp.ROOT_REGISTRA, reg.op); assertEquals("keystore", reg.tipo); assertEquals("keystore", reg.firma!!["tipo"]!!.jsonPrimitive.content)
    }

    @Test fun `i risultati - risposta del servizio per la registrazione, codice nei rifiuti`() {
        val rs = f["results"]!!.jsonArray.map { json.decodeFromJsonElement(CmdResult.serializer(), it) }
        assertEquals("abababababababababababababababab", rs[2].risposta!!["reg_id"]!!.jsonPrimitive.content)
        assertEquals("ab12 cd34 ef56 7890", rs[3].risposta!!["impronta"]!!.jsonPrimitive.content)
        assertEquals("confermata", rs[4].risposta!!["stato"]!!.jsonPrimitive.content)
        assertEquals("scaduta", rs[5].codice); assertEquals("non_installato", rs[6].codice)
        assertNull(rs[0].codice)
    }
}
