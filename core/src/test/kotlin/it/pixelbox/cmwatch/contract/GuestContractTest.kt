package it.pixelbox.cmwatch.contract

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.pairing.PairQr
import it.pixelbox.cmwatch.rules.ShareSettings
import it.pixelbox.cmwatch.rules.Shares
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contratto 1.177 (app-ospite-12-12): l'accesso limitato con un QR. La fixture del relay (supervisor 0.8.256) è
 * `contract/guest-sample.json`, copiata intera. Gemello di `web/src/lib/shares.test.ts`.
 */
class GuestContractTest {
    private val f = Json.parseToJsonElement(Fixtures.read("guest-sample.json")).jsonObject
    private fun text(group: String?, list: String, i: Int): String {
        val root = if (group == null) f else f.getValue(group).jsonObject
        return root.getValue(list).jsonArray[i].jsonObject.getValue("text").jsonPrimitive.content
    }

    @Test fun theGuestStateReads() {
        val s = ContractJson.decodeState(f.getValue("state").toString())
        val g = s.guest!!
        assertEquals("Ospite", g.name)
        assertEquals("pratiche", g.folder)
        assertEquals(20, g.usage.cap)
        assertEquals(3.4, g.usage.pct!!, 0.001)
        assertTrue(g.settings.past)
        assertFalse(g.expired)
        assertTrue("conversations" in s.ops.orEmpty())
        assertFalse("share_create" in s.ops.orEmpty())
        assertNull(s.sessions.single().guest)
    }

    @Test fun franzSeesTheShareNameOnTheSession() {
        // La riga della fixture ha solo i campi che contano: si legge su una riga intera dello stato.
        val m = f.getValue("maintainer_session").jsonObject
        assertEquals("ospiti", m.getValue("account").jsonPrimitive.content)
        val full = f.getValue("state").jsonObject.getValue("sessions").jsonArray[0].jsonObject + ("guest" to m.getValue("guest"))
        val row = ContractJson.json.decodeFromString(Session.serializer(), JsonObject(full).toString())
        assertEquals("Ospite", row.guest)
    }

    @Test fun theQrIsAGuestInvite() {
        val q = PairQr.parse(f.getValue("qr").toString())!!
        assertTrue(q.guest)
        assertEquals("R3Vlc3RJZDAxMjM0NTY3OA", q.g)
        assertEquals("g-R3Vlc3RJZDAxMjM0NTY3OA", q.f.t)
    }

    @Test fun shareCreateGivesTheInvite() {
        val inv = Shares.invite(JsonObject(mapOf("invite" to JsonObject(mapOf("qr" to f.getValue("qr"), "expires_at" to JsonPrimitive(1797071400))))).toString())!!
        assertEquals(1797071400L, inv.expiresAt)
        assertTrue(PairQr.parse(inv.qr)!!.guest)
        assertEquals("9:41", Shares.left(inv.expiresAt, 1797070819))
        assertEquals("0:00", Shares.left(inv.expiresAt, 1797071500))
    }

    @Test fun sharesGivesTheEntries() {
        val e = Shares.entries(text("share_ops", "results", 1)).single()
        assertEquals("Ospite", e.name)
        assertEquals("/home/user/workspaces/personali/pratiche", e.folder)
        assertEquals(3.4, e.weekPct!!, 0.001)
        assertEquals(ShareSettings.STOP, e.settings.atCap)
        assertEquals(20, e.settings.quotaWeek)
        assertEquals(listOf("apertura", "tetto"), e.settings.alerts)
        assertEquals("Pixel", e.devices.single().name)
        assertFalse(e.inviteOpen)
    }

    @Test fun conversationsGivesThePast() {
        val c = Shares.conversations(text(null, "results", 1)).single()
        assertEquals("9a1f0c2e-0000-4000-8000-000000000009", c.id)
        assertEquals("collaudo-fontana", c.folder)
        assertEquals("Collaudo della fontana: relazione finale", c.title)
    }

    // Le impostazioni partono intere: il relay non indovina nessun campo.
    @Test fun settingsGoWhole() {
        val o = ShareSettings(quotaWeek = 20, atCap = ShareSettings.STOP).toJson()
        assertEquals(setOf("quota_week", "at_cap", "new_sessions", "new_pratiche", "past", "expires", "alerts"), o.keys)
        val cmd = Cmd(id = "m1", op = CmdOp.SHARE_CREATE, session = null, arg = "/x", issued = 0, by = "phone", text = "Ospite", settings = o)
        val back = Json.parseToJsonElement(ContractJson.encode(cmd)).jsonObject
        assertEquals("share_create", back.getValue("op").jsonPrimitive.content)
        assertEquals("stop", back.getValue("settings").jsonObject.getValue("at_cap").jsonPrimitive.content)
    }
}
