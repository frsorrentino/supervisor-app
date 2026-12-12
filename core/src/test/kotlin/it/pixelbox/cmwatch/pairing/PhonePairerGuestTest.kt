package it.pixelbox.cmwatch.pairing

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.crypto.Pairing
import it.pixelbox.cmwatch.transport.BusRoute
import it.pixelbox.cmwatch.transport.Rtdb
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.security.KeyPair

/**
 * Contratto 1.177 (app-ospite-12-12): l'invito d'ospite usa la stretta di mano di `pair-add.json`; la chiave è quella dell'ospite,
 * sigillata nella conferma, e la conferma porta il `gid` del QR. Vettori di `pair-add.json` con `m: guest` e un `g`.
 */
class PhonePairerGuestTest {
    private val server = MockWebServer()
    private val store = HashMap<String, String>()
    private val paths = mutableListOf<String>()
    private val fx = Json.parseToJsonElement(Fixtures.read("pair-add.json")).jsonObject
    private val gid = "R3Vlc3RJZDAxMjM0NTY3OA"
    private val qr = PairQr.parse(JsonObject(fx["qr"]!!.jsonObject + mapOf("m" to JsonPrimitive("guest"), "g" to JsonPrimitive(gid))).toString())!!
    private val sent = fx["watch"]!!.jsonObject
    private fun priv(from: Int) = Pairing.privateFromRaw((from until from + 32).map { it.toByte() }.toByteArray())
    private val deviceKeys = KeyPair(Pairing.publicFromRaw(Pairing.rawFromB64(sent["watch_pub"]!!.jsonPrimitive.content)), priv(64))
    private var confirm: JsonObject = JsonObject(fx["ok"]!!.jsonObject + ("gid" to JsonPrimitive(gid)))

    @Before fun up() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.requestUrl!!.encodedPath.removePrefix("/").removeSuffix(".json")
                paths += "${request.method} $path"
                return when (request.method) {
                    "GET" -> MockResponse().setBody(store[path] ?: "null")
                    "PUT" -> {
                        val body = request.body.readUtf8()
                        store[path] = body
                        if (path.endsWith("/watch")) store["pair/${qr.i}/ok"] = confirm.toString()
                        MockResponse().setBody(body)
                    }
                    else -> MockResponse().setResponseCode(405)
                }
            }
        }
        server.start()
        store["pair/${qr.i}"] = """{"pc_pub":"${qr.c}","host":"penguin","exp":${qr.e},"mode":"guest"}"""
    }

    @After fun down() = server.shutdown()

    private fun pairer() = PhonePairer(
        Rtdb(server.url("/").toString().removeSuffix("/"), token = { "t0k" }), { deviceKeys }, { qr.e - 60 }, pollMs = 10, timeoutMs = 2_000,
    )

    @Test fun theQrSaysItIsAGuest() {
        assertTrue(qr.guest)
        assertFalse(qr.add)
        assertEquals(gid, qr.g)
        // Senza `g` non è un invito d'ospite valido.
        assertNull(PairQr.parse(JsonObject(fx["qr"]!!.jsonObject + ("m" to JsonPrimitive("guest"))).toString()))
    }

    @Test fun keepsTheGuestKeyAndGid() {
        val r = runBlocking { pairer().pair(qr, sent["uid"]!!.jsonPrimitive.content, "Pixel", null) }
        assertEquals(fx["relay_key"]!!.jsonPrimitive.content, r.key.joinToString("") { "%02x".format(it) })
        assertEquals(gid, r.gid)
    }

    @Test fun anotherGidIsRefused() {
        confirm = JsonObject(fx["ok"]!!.jsonObject + ("gid" to JsonPrimitive("AAAAAAAAAAAAAAAAAAAAAA")))
        assertThrows(PairError.BadConfirm::class.java) { runBlocking { pairer().pair(qr, sent["uid"]!!.jsonPrimitive.content, "Pixel", null) } }
    }

    @Test fun noKeyIsRefusedNotTheHandshakeKey() {
        confirm = JsonObject(fx["ok"]!!.jsonObject - "key" + ("gid" to JsonPrimitive(gid)))
        assertThrows(PairError.BadConfirm::class.java) { runBlocking { pairer().pair(qr, sent["uid"]!!.jsonPrimitive.content, "Pixel", null) } }
    }

    // L'Rtdb di un'app d'ospite scrive i comandi in gcmd/<gid> e legge tutto il resto sotto g/<gid>; il pairing resta in pair/.
    @Test fun theGuestRtdbRoutesItsPaths() {
        val rtdb = Rtdb(server.url("/").toString().removeSuffix("/"), token = { "t0k" }, route = { BusRoute.of(gid, it) })
        runBlocking {
            rtdb.put("cmd/c1", "{}")
            rtdb.get("result/c1")
            rtdb.get("state")
            rtdb.get("pair/${qr.i}")
        }
        assertEquals(listOf("PUT gcmd/$gid/c1", "GET g/$gid/result/c1", "GET g/$gid/state", "GET pair/${qr.i}"), paths)
    }
}
