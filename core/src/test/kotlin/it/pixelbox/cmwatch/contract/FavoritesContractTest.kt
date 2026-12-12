package it.pixelbox.cmwatch.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contratto 1.176 (app-preferiti-12-12): `state.favorites` e le op `fav_add` / `fav_remove`, con la forma concordata con supervisor il
 * 12/12. Alla release del relay la fixture del relay va in `contract/favorites-sample.json` e questo test la legge al posto del testo qui.
 */
class FavoritesContractTest {
    private val json = ContractJson.json
    private val w = "/home/franz/Desktop/workspaces"
    private val state = """
        {"v": 1, "ts": 0, "host": "yoga", "ops": ["launch", "reopen", "fav_add", "fav_remove", "close_duplicate"],
         "favorites": [
           {"path": "$w/personali/supervisor-app", "name": "supervisor-app", "group": false, "open": true, "session": "supervisor-app", "missing": null, "children": null},
           {"path": "$w/personali/antonietta", "name": "antonietta", "group": true, "open": false, "session": null, "children": [
             {"path": "$w/personali/antonietta/accordo-bonario-02-07-26", "name": "accordo-bonario-02-07-26", "open": true, "session": "accordo-bonario-02-07-26"},
             {"path": "$w/personali/antonietta/canile", "name": "canile", "open": false, "session": null}]},
           {"path": "$w/personali/vecchio", "name": "vecchio", "group": false, "open": false, "missing": true}
         ]}
    """.trimIndent()

    @Test fun favoritesParse() {
        val st = json.decodeFromString<State>(state)
        val f = st.favorites!!
        assertEquals(listOf("supervisor-app", "antonietta", "vecchio"), f.map { it.name })
        assertEquals(listOf("accordo-bonario-02-07-26", "canile"), f[1].children!!.map { it.name })
        assertTrue(f[1].group)
        assertNull("i null del relay non fanno cadere la lettura", f[0].children)
        assertEquals(true, f[2].missing)
        assertTrue("fav_add cercato per nome, non in coda", "fav_add" in st.ops!!)
    }

    @Test fun absentFieldMeansNull() {
        val st = json.decodeFromString<State>("""{"v": 1, "ts": 0, "host": "yoga", "ops": ["fav_add"]}""")
        assertNull(st.favorites)
    }

    @Test fun favAddEncodesGroup() {
        val c = json.encodeToString(Cmd.serializer(), Cmd(id = "1", op = CmdOp.FAV_ADD, arg = "$w/personali/antonietta", issued = 0, by = "phone", group = true))
        assertTrue(c, "\"op\":\"fav_add\"" in c && "\"group\":true" in c)
        val r = json.encodeToString(Cmd.serializer(), Cmd(id = "2", op = CmdOp.FAV_REMOVE, arg = "$w/personali/antonietta", issued = 0, by = "phone"))
        assertTrue(r, "\"op\":\"fav_remove\"" in r && "group" !in r)
    }
}
