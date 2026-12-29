package it.pixelbox.cmwatch.transport

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.crypto.Blob
import it.pixelbox.cmwatch.crypto.Pairing
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.security.SecureRandom
import java.util.Base64

class FirebaseTransportTest {
    private val server = MockWebServer()
    private val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
    // Il server finto scrive dal suo thread mentre il test legge (app-test-firebase-instabile-05-11: la verifica CI 42034635554
    // cadde con ConcurrentModificationException contando le richieste): strutture sicure fra thread.
    private val store = java.util.concurrent.ConcurrentHashMap<String, String>()          // path → JSON (RTDB finto)
    private val requests = java.util.concurrent.CopyOnWriteArrayList<RecordedRequest>()
    @Volatile private var streamBody = ""
    private val streams = java.util.concurrent.ConcurrentHashMap<String, String>()        // path → corpo dello stream, se diverso
    private var clock = 1789210800L
    private var refuseSeen = false
    private var slowSeenMs = 0L

    @Before fun up() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request
                val path = request.requestUrl!!.encodedPath.removePrefix("/").removeSuffix(".json")
                assertEquals("t0k", request.requestUrl!!.queryParameter("auth"))
                if (request.getHeader("Accept") == "text/event-stream") {
                    return MockResponse().setHeader("Content-Type", "text/event-stream").setBody(streams[path] ?: streamBody)
                }
                if (refuseSeen && path.startsWith("seen/")) return MockResponse().setResponseCode(401)
                if (slowSeenMs > 0 && path.startsWith("seen/")) {
                    store[path] = request.body.readUtf8()
                    return MockResponse().setBody(store[path]!!).setHeadersDelay(slowSeenMs, java.util.concurrent.TimeUnit.MILLISECONDS)
                }
                return when (request.method) {
                    "GET" -> MockResponse().setBody(store[path] ?: "null")
                    "PUT" -> { store[path] = request.body.readUtf8(); MockResponse().setBody(store[path]!!) }
                    "DELETE" -> { store.keys.removeIf { k -> k == path || k.startsWith("$path/") }; MockResponse().setBody("null") }
                    else -> MockResponse().setResponseCode(405)
                }
            }
        }
        server.start()
    }

    @After fun down() = server.shutdown()

    private fun blobOf(json: String) = Blob.seal(json, key)
    private fun transport(timeout: Long = 20_000, key: ByteArray? = this.key, slashTimeout: Long = 60_000, fileTimeout: Long = 180_000, compact: Boolean = true, cursor: EventCursor = EventCursor.InMemory()) = FirebaseTransport(
        rtdb = Rtdb(server.url("/").toString().removeSuffix("/"), token = { "t0k" }),
        key = { key }, uid = { "u1" }, deviceKeyPair = { Pairing.newKeyPair() }, now = { clock },
        resultTimeoutMs = timeout, slashTimeoutMs = slashTimeout, fileTimeoutMs = fileTimeout, pollMs = 10, backoffMs = listOf(10), compact = compact, eventCursor = cursor,
    )

    @Test fun stateArrivesFromTheStreamDecrypted() = runBlocking {
        streamBody = "event: put\ndata: {\"path\":\"/\",\"data\":${blobOf(Fixtures.stateQuestion)}}\n\nevent: keep-alive\ndata: null\n\n"
        val s = transport().state.first()
        assertEquals(4, s.sessions.size); assertEquals("ledger-api", s.sessions[0].name)
    }

    // Contratto 1.195: prima il nodo compresso; con un relay di prima non c'è e si legge /state.
    @Test fun fetchStateFallsBackToThePlainNode() = runBlocking {
        store["state"] = blobOf(Fixtures.stateIdle)
        assertEquals(1, transport().fetchState().sessions.size)
        assertEquals(listOf("/tail/~z/state.json", "/state.json"), requests.filter { it.method == "GET" }.map { it.requestUrl!!.encodedPath })
    }

    @Test fun wrongKeyIsANetworkError() {
        store["state"] = blobOf(Fixtures.stateIdle)
        val other = ByteArray(32).also { SecureRandom().nextBytes(it) }
        assertThrows(TransportException.Network::class.java) { runBlocking { transport(key = other).fetchState() } }
    }

    @Test fun notPairedWithoutKey() {
        assertThrows(TransportException.NotPaired::class.java) { runBlocking { transport(key = null).fetchState() } }
    }

    @Test fun sendWritesTheCommandAndWaitsForTheResult() = runBlocking {
        val cmd = Cmd("id-1", CmdOp.ANSWER, "ledger-api", "1", clock, "watch")
        val t = transport()
        // il PC risponde al terzo poll
        var polls = 0
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.requestUrl!!.encodedPath.removePrefix("/").removeSuffix(".json")
                if (request.method == "PUT") { store[path] = request.body.readUtf8(); return MockResponse().setBody(store[path]!!) }
                if (path == "result/id-1") { polls++; return MockResponse().setBody(if (polls >= 3) blobOf("""{"id":"id-1","ok":true,"text":"answered 1. yes","at":1}""") else "null") }
                return MockResponse().setBody("null")
            }
        }
        val r = t.send(cmd)
        assertTrue(r.ok); assertEquals("answered 1. yes", r.text)
        val written = Json.parseToJsonElement(store.getValue("cmd/id-1")).jsonObject
        assertEquals(1, written.getValue("v").jsonPrimitive.content.toInt())
        // Contratto 1.89: il comando porta l'uid con cui il dispositivo si è abbinato, per il suo ultimo segno di vita.
        assertEquals(cmd.copy(uid = "u1", z = 1), ContractJson.json.decodeFromString(Cmd.serializer(), Blob.open(store.getValue("cmd/id-1"), key)))
    }

    @Test fun noResultIsATimeout() {
        assertThrows(TransportException.Timeout::class.java) {
            runBlocking { transport(timeout = 200).send(Cmd("id-2", CmdOp.SCREEN, "x", null, clock, "watch")) }
        }
    }

    // Dal vivo 02/10 16:30: il relay risponde a /cost dopo aver letto il pannello; lo slash aspetta più degli altri comandi.
    @Test fun aSlashCommandWaitsLongerThanTheOthers() {
        val late = blobOf("""{"id":"id-3","ok":true,"text":"sent /cost to x","at":1}""")
        val start = System.currentTimeMillis()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.requestUrl!!.encodedPath.removePrefix("/").removeSuffix(".json")
                if (request.method == "PUT") { store[path] = request.body.readUtf8(); return MockResponse().setBody(store[path]!!) }
                if (path == "result/id-3" && System.currentTimeMillis() - start > 600) return MockResponse().setBody(late)
                return MockResponse().setBody("null")
            }
        }
        val t = transport(timeout = 200, slashTimeout = 5_000)
        assertEquals("sent /cost to x", runBlocking { t.send(Cmd("id-3", CmdOp.SLASH, "x", "cost", clock, "phone")) }.text)
        assertThrows(TransportException.Timeout::class.java) {
            runBlocking { t.send(Cmd("id-4", CmdOp.SCREEN, "x", null, clock, "phone")) }
        }
    }

    // Dal vivo 23/10 14:00: col PC sotto carico l'op done (contratto 1.77) ci mette 14-23 s e la home restava a «fatto oggi 0»
    // fino al cambio di scheda; aspetta quanto uno slash.
    @Test fun theDoneOpWaitsLikeASlashCommand() {
        val late = blobOf("""{"id":"id-7","ok":true,"text":"done 2026-10-23","at":1}""")
        val start = System.currentTimeMillis()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.requestUrl!!.encodedPath.removePrefix("/").removeSuffix(".json")
                if (request.method == "PUT") { store[path] = request.body.readUtf8(); return MockResponse().setBody(store[path]!!) }
                if (path == "result/id-7" && System.currentTimeMillis() - start > 600) return MockResponse().setBody(late)
                return MockResponse().setBody("null")
            }
        }
        val t = transport(timeout = 200, slashTimeout = 5_000)
        assertEquals("done 2026-10-23", runBlocking { t.send(Cmd("id-7", CmdOp.DONE, null, "2026-10-23", clock, "phone")) }.text)
        // Lo stesso limite per l'attesa del Repo intorno all'invio.
        assertEquals(Transport.SLASH_RESULT_TIMEOUT_MS, Transport.resultTimeoutMs(CmdOp.DONE))
    }

    /** 10/10 15:10: il relay ha risposto «file ready» per un video di 7 MB dopo 39 s di pezzi; l'app aveva già smesso a 20 s. */
    @Test fun aFileCommandWaitsLongerThanTheOthers() {
        val late = blobOf("""{"id":"id-5","ok":true,"text":"file ready (video/mp4, 7211071 bytes)","at":1}""")
        val start = System.currentTimeMillis()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.requestUrl!!.encodedPath.removePrefix("/").removeSuffix(".json")
                if (request.method == "PUT") { store[path] = request.body.readUtf8(); return MockResponse().setBody(store[path]!!) }
                if (path == "result/id-5" && System.currentTimeMillis() - start > 600) return MockResponse().setBody(late)
                return MockResponse().setBody("null")
            }
        }
        val t = transport(timeout = 200, fileTimeout = 5_000)
        assertEquals("file ready (video/mp4, 7211071 bytes)", runBlocking { t.send(Cmd("id-5", CmdOp.FILE, "x", "/v.mp4", clock, "phone")) }.text)
        assertThrows(TransportException.Timeout::class.java) {
            runBlocking { t.send(Cmd("id-6", CmdOp.SCREEN, "x", null, clock, "phone")) }
        }
        // Lo stesso limite per l'attesa del Repo intorno all'invio.
        assertEquals(Transport.FILE_RESULT_TIMEOUT_MS, Transport.resultTimeoutMs(CmdOp.FILE))
        assertTrue(Transport.FILE_RESULT_TIMEOUT_MS > Transport.SLASH_RESULT_TIMEOUT_MS)
    }

    @Test fun eventsAreListedNewestFirst() = runBlocking {
        val ev = ContractJson.decodeEvents(Fixtures.events)
        val obj = JsonObject(ev.associate { it.key to Json.parseToJsonElement(blobOf(ContractJson.json.encodeToString(Event.serializer(), it))) })
        // Piano prestazioni, Task 10: un solo stream filtrato agli ultimi 200, niente GET e niente nodo intero.
        streamBody = "event: put\ndata: {\"path\":\"/\",\"data\":$obj}\n\n"
        val got = transport().events.first()
        assertEquals(20, got.size); assertTrue(got[0].ts >= got[1].ts)   // 1.83: in più l'elicitation; 1.85: il limite del modello
        val stream = requests.single { it.requestUrl!!.encodedPath == "/events.json" }
        assertEquals("text/event-stream", stream.getHeader("Accept"))
        assertEquals("\"\$key\"", stream.requestUrl!!.queryParameter("orderBy")); assertEquals("200", stream.requestUrl!!.queryParameter("limitToLast"))
    }

    @Test fun pairingDerivesTheSameKeyAsThePc() = runBlocking {
        val pc = Pairing.newKeyPair()
        store["pair/123456"] = JsonObject(mapOf("pc_pub" to JsonPrimitive(Pairing.publicB64(pc)), "host" to JsonPrimitive("crostini-demo"), "exp" to JsonPrimitive(clock + 300))).toString()
        val watch = Pairing.newKeyPair()
        val expected = Pairing.sharedKey(pc.private, Pairing.publicB64(watch))
        store["pair/123456/ok"] = JsonObject(mapOf("host" to JsonPrimitive("crostini-demo"), "check" to JsonPrimitive(Pairing.checkCode(expected, "123456:pc")))).toString()
        val t = FirebaseTransport(Rtdb(server.url("/").toString().removeSuffix("/"), { "t0k" }), { null }, { "u1" }, { watch }, { clock }, pollMs = 10, backoffMs = listOf(10))
        val info = t.pair("123456", "watch-pixel5")
        assertEquals("crostini-demo", info.host); assertEquals("u1", info.uid)
        assertArrayEquals(expected, info.key)
        val written = Json.parseToJsonElement(store.getValue("pair/123456/watch")).jsonObject
        assertEquals("watch-pixel5", written.getValue("name").jsonPrimitive.content)
        assertEquals(Pairing.checkCode(expected, "123456"), written.getValue("check").jsonPrimitive.content)
        assertEquals(32, Base64.getDecoder().decode(written.getValue("watch_pub").jsonPrimitive.content).size)
    }

    // Contratto 1.30 col codice a 6 cifre (Franz, 05/10 10:21): con `relay pair --add` la chiave non si deriva, arriva
    // cifrata in /ok; salvare quella del giro rompeva l'orologio.
    @Test fun pairingAnAddSavesTheRelayKey() = runBlocking {
        val pc = Pairing.newKeyPair()
        store["pair/123456"] = JsonObject(mapOf("pc_pub" to JsonPrimitive(Pairing.publicB64(pc)), "host" to JsonPrimitive("crostini-demo"), "exp" to JsonPrimitive(clock + 300), "mode" to JsonPrimitive("add"))).toString()
        val watch = Pairing.newKeyPair()
        val shared = Pairing.sharedKey(pc.private, Pairing.publicB64(watch))
        val relayKey = ByteArray(32) { (96 + it).toByte() }
        val env = Json.parseToJsonElement(Blob.seal("""{"key":"${relayKey.joinToString("") { "%02x".format(it) }}"}""", shared))
        store["pair/123456/ok"] = JsonObject(mapOf("host" to JsonPrimitive("crostini-demo"), "check" to JsonPrimitive(Pairing.checkCode(shared, "123456:pc")), "key" to env)).toString()
        val t = FirebaseTransport(Rtdb(server.url("/").toString().removeSuffix("/"), { "t0k" }), { null }, { "u1" }, { watch }, { clock }, pollMs = 10, backoffMs = listOf(10))
        assertArrayEquals(relayKey, t.pair("123456", "watch-pixel5").key)
        assertEquals("watch", Json.parseToJsonElement(store.getValue("pair/123456/watch")).jsonObject.getValue("kind").jsonPrimitive.content)
    }

    @Test fun pairingWithWrongPcCheckFails() {
        val pc = Pairing.newKeyPair()
        store["pair/123456"] = JsonObject(mapOf("pc_pub" to JsonPrimitive(Pairing.publicB64(pc)), "host" to JsonPrimitive("h"), "exp" to JsonPrimitive(clock + 300))).toString()
        store["pair/123456/ok"] = JsonObject(mapOf("host" to JsonPrimitive("h"), "check" to JsonPrimitive("0000000000000000"))).toString()
        assertThrows(TransportException.Network::class.java) { runBlocking { transport(key = null).pair("123456", "w") } }
    }

    @Test fun pairingWithUnknownCodeFails() {
        assertThrows(TransportException.Network::class.java) { runBlocking { transport(key = null).pair("000000", "w") } }
    }

    // Contratto 1.19: l'immagine di «Condividi» va cifrata in /share/<id> prima del comando `report`.
    @Test fun shareWritesTheSealedImage() = runBlocking {
        val bytes = byteArrayOf(1, 2, 3, 4, 5)
        transport().share("s1", "image/jpeg", bytes, maxBytes = 1_500_000)
        val plain = Json.parseToJsonElement(Blob.open(store.getValue("share/s1"), key)).jsonObject
        assertEquals("image/jpeg", plain.getValue("mime").jsonPrimitive.content)
        assertArrayEquals(bytes, java.util.Base64.getDecoder().decode(plain.getValue("data").jsonPrimitive.content))
    }

    // Contratto 1.28: un file di qualunque formato porta il suo nome nel blob; senza nome la chiave non c'è.
    @Test fun shareCarriesTheFileName() = runBlocking {
        transport().share("s3", "application/pdf", byteArrayOf(9), maxBytes = 1_500_000, name = "Preventivo.pdf")
        val plain = Json.parseToJsonElement(Blob.open(store.getValue("share/s3"), key)).jsonObject
        assertEquals("Preventivo.pdf", plain.getValue("name").jsonPrimitive.content)
        transport().share("s4", "image/jpeg", byteArrayOf(9), maxBytes = 1_500_000)
        assertFalse(Json.parseToJsonElement(Blob.open(store.getValue("share/s4"), key)).jsonObject.containsKey("name"))
    }

    // Contratto 1.48: con i pezzi il file va in /share/<id>/parts/0..n-1 da 1 MiB e il manifesto in /share/<id>/meta, per ultimo.
    @Test fun shareInPartsWritesThePartsThenTheManifest() = runBlocking {
        val bytes = ByteArray(2 * 1_048_576 + 10) { (it % 251).toByte() }
        transport().share("p1", "application/pdf", bytes, maxBytes = 10_000_000, name = "big.pdf", partsMax = 52_428_800)
        val parts = (0 until 3).map { Blob.openBytes(store.getValue("share/p1/parts/$it"), key) }
        assertArrayEquals(bytes, parts.reduce { a, b -> a + b })
        val meta = it.pixelbox.cmwatch.contract.ContractJson.json.decodeFromString(it.pixelbox.cmwatch.contract.FileMeta.serializer(), Blob.open(store.getValue("share/p1/meta"), key))
        assertEquals(3, meta.n); assertEquals(bytes.size.toLong(), meta.size); assertEquals("big.pdf", meta.name)
        val paths = requests.filter { r -> r.method == "PUT" }.map { r -> r.requestUrl!!.encodedPath }
        assertTrue(paths.last().endsWith("share/p1/meta.json"))
        assertFalse(store.containsKey("share/p1"))
        try { transport().share("p2", "application/pdf", ByteArray(100), maxBytes = 10_000_000, partsMax = 50); fail("expected TooLarge") }
        catch (e: TransportException.TooLarge) { assertFalse(store.keys.any { k -> k.startsWith("share/p2") }) }
    }

    // Contratto 1.24: il file chiesto con `file` si legge da /file/<id del comando>, si decifra e si cancella.
    @Test fun fetchFileReadsOpensAndDeletes() = runBlocking {
        store["file/c1"] = blobOf("""{"mime":"image/png","data":"AQID"}""")
        val f = transport().fetchFile("c1")!!
        assertEquals("image/png", f.mime)
        assertArrayEquals(byteArrayOf(1, 2, 3), f.bytes)
        assertFalse(store.containsKey("file/c1"))
        assertNull(transport().fetchFile("c2"))
    }

    // Contratto 1.34: i pezzi in ordine, la misura e lo sha256 controllati, poi via tutto /file/<id>.
    @Test fun fetchFileInPartsJoinsChecksAndDeletes() = runBlocking {
        val file = "hello, parts!\n".toByteArray()
        val sha = java.security.MessageDigest.getInstance("SHA-256").digest(file).joinToString("") { "%02x".format(it) }
        store["file/c3/parts/0"] = sealBytes(file.copyOfRange(0, 8))
        store["file/c3/parts/1"] = sealBytes(file.copyOfRange(8, file.size))
        store["file/c3/meta"] = blobOf("""{"n":2,"size":${file.size},"sha256":"$sha","mime":"text/plain","name":"hello.txt"}""")
        // app-condividi-subito-30-11: l'avanzamento a ogni pezzo, fino a 1.
        val seen = mutableListOf<Float>()
        val f = transport().fetchFile("c3") { p -> seen += p }!!
        assertEquals(listOf(0.5f, 1f), seen)
        assertEquals("text/plain", f.mime)
        assertArrayEquals(file, f.bytes)
        assertTrue(store.keys.none { it.startsWith("file/c3") })
    }

    @Test fun aPartThatDoesNotMatchTheHashIsRefused() = runBlocking {
        store["file/c4/parts/0"] = sealBytes("altro".toByteArray())
        store["file/c4/meta"] = blobOf("""{"n":1,"size":5,"sha256":"00","mime":"text/plain"}""")
        try { transport().fetchFile("c4"); fail("expected a mismatch") } catch (e: TransportException.Network) { }
        assertTrue(store.keys.none { it.startsWith("file/c4") })
    }

    /** Un pezzo come lo scrive il relay: la busta dei byte grezzi (nonce, AES-GCM con lo stesso AAD). */
    private fun sealBytes(b: ByteArray): String {
        val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        c.init(javax.crypto.Cipher.ENCRYPT_MODE, javax.crypto.spec.SecretKeySpec(key, "AES"), javax.crypto.spec.GCMParameterSpec(128, nonce))
        c.updateAAD(Blob.AAD)
        val enc = java.util.Base64.getEncoder().encodeToString(nonce + c.doFinal(b))
        return """{"v":1,"enc":"$enc"}"""
    }

    @Test fun shareTooLargeIsRefusedBeforeWriting() = runBlocking {
        try { transport().share("s2", "image/jpeg", ByteArray(2_000), maxBytes = 1_000); fail("expected TooLarge") }
        catch (e: TransportException.TooLarge) { }
        assertFalse(store.containsKey("share/s2"))
    }

    // Contratto 1.20 (R6): chi riceve lo dice in /seen/<uid> con l'ora del server; il relay ripiega su Telegram solo se nessuno legge.
    /** La ricevuta parte a lato (piano prestazioni, Task 2): la si aspetta qui, non nella lettura. */
    private suspend fun awaitSeen() = kotlinx.coroutines.withTimeout(5_000) { while (store["seen/u1"] == null) kotlinx.coroutines.delay(10) }

    @Test fun fetchStateMarksSeen() = runBlocking {
        store["state"] = blobOf(Fixtures.stateIdle)
        transport().fetchState()
        awaitSeen()
        assertEquals("{\".sv\":\"timestamp\"}", store["seen/u1"]!!.replace(" ", ""))
    }

    @Test fun streamMarksSeenWhenItOpens() = runBlocking {
        streamBody = "event: put\ndata: {\"path\":\"/\",\"data\":${blobOf(Fixtures.stateQuestion)}}\n\nevent: keep-alive\ndata: null\n\n"
        transport().state.first()
        awaitSeen()
        assertNotNull(store["seen/u1"])
    }

    // Piano prestazioni, Task 2 (A1): una ricevuta lenta non ritarda né il primo stato dello stream né la lettura.
    @Test fun aSlowReceiptDoesNotDelayTheState() = runBlocking {
        slowSeenMs = 3_000
        store["state"] = blobOf(Fixtures.stateIdle)
        val t0 = System.nanoTime()
        transport().fetchState()
        assertTrue("fetchState waited for /seen", (System.nanoTime() - t0) / 1_000_000 < 1_500)
        streamBody = "event: put\ndata: {\"path\":\"/\",\"data\":${blobOf(Fixtures.stateQuestion)}}\n\nevent: keep-alive\ndata: null\n\n"
        val t1 = System.nanoTime()
        transport().state.first()
        assertTrue("the first state waited for /seen", (System.nanoTime() - t1) / 1_000_000 < 1_500)
    }

    /** Regole RTDB precedenti: la scrittura di /seen viene rifiutata, e la lettura dello stato non ne soffre. */
    @Test fun refusedSeenDoesNotBreakTheRead() = runBlocking {
        refuseSeen = true
        store["state"] = blobOf(Fixtures.stateIdle)
        assertEquals(1, transport().fetchState().sessions.size)
    }

    // Piano prestazioni, Task 4: `auth_revoked` chiude lo stream e lo si riapre (con un token fresco), invece di restare
    // aperti e sordi; i dati arrivati prima valgono.
    @Test fun authRevokedReopensTheStream() = runBlocking {
        streamBody = "event: put\ndata: {\"path\":\"/\",\"data\":${blobOf(Fixtures.stateQuestion)}}\n\nevent: auth_revoked\ndata: credential is no longer valid\n\n"
        val got = kotlinx.coroutines.withTimeout(5_000) { transport().state.take(2).toList() }
        assertEquals(2, got.size)
        assertTrue("the stream was opened again", requests.count { it.getHeader("Accept") == "text/event-stream" } >= 2)
    }

    // Piano prestazioni, Task 4: il conto della ripresa riparte dal primo dato ricevuto. Con 1-2-5-15-30 s dopo tante cadute
    // ogni ripresa aspettava 30 s; qui, dopo un dato, la ripresa usa di nuovo il primo gradino.
    @Test fun theBackoffStartsAgainAfterData() = runBlocking {
        // un dato buono, poi uno che non si decifra: lo stream cade con un errore dopo aver consegnato
        val other = ByteArray(32).also { SecureRandom().nextBytes(it) }
        streamBody = "event: put\ndata: {\"path\":\"/\",\"data\":${blobOf(Fixtures.stateQuestion)}}\n\n" +
            "event: put\ndata: {\"path\":\"/\",\"data\":${Blob.seal(Fixtures.stateIdle, other)}}\n\n"
        val t = FirebaseTransport(Rtdb(server.url("/").toString().removeSuffix("/"), { "t0k" }), { key }, { "u1" }, { Pairing.newKeyPair() }, { clock },
            pollMs = 10, backoffMs = listOf(10, 5_000))
        val got = kotlinx.coroutines.withTimeout(3_000) { t.state.take(3).toList() }
        assertEquals(3, got.size)   // con il conto che non ripartiva, la terza ripresa avrebbe aspettato 5 s
    }

    // app-firebase-leggero-28-12 (contratto 1.195): risposte, stato e chat compressi; il campione è quello del relay, con la sua chiave.
    private val sample = Json.parseToJsonElement(Fixtures.read("bus-compressed-sample.json")).jsonObject
    private val sampleKey = sample.getValue("key").jsonPrimitive.content.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private fun zipped(json: String, etag: String? = null): String {
        val out = java.io.ByteArrayOutputStream(); java.util.zip.DeflaterOutputStream(out).use { it.write(json.toByteArray()) }
        val o = Json.parseToJsonElement(Blob.sealBytes(out.toByteArray(), key)).jsonObject
        return JsonObject(o + mapOf("z" to JsonPrimitive(1)) + (etag?.let { mapOf("etag" to JsonPrimitive(it)) } ?: emptyMap())).toString()
    }
    private fun sse(data: String) = "event: put\ndata: {\"path\":\"/\",\"data\":$data}\n\n"
    private fun gets() = requests.filter { it.method == "GET" && !it.requestUrl!!.encodedPath.startsWith("/seen") }.map { it.requestUrl!!.encodedPath }

    @Test fun theCompressedSampleOfTheRelayOpens() {
        for (n in listOf("result", "state")) {
            val x = sample.getValue(n).jsonObject
            assertEquals(x.getValue("plain"), Json.parseToJsonElement(Blob.open(x.getValue("doc").toString(), sampleKey)))
        }
    }

    @Test fun anEnvelopeThatSaysCompressedAndIsNotIsAnError() {
        val o = Json.parseToJsonElement(blobOf("{}")).jsonObject
        assertThrows(it.pixelbox.cmwatch.crypto.BlobException::class.java) { Blob.open(JsonObject(o + ("z" to JsonPrimitive(1))).toString(), key) }
    }

    @Test fun aCommandAsksForTheCompressedResultAndReadsIt() = runBlocking {
        store["result/id-z"] = zipped("""{"id":"id-z","ok":true,"text":"perché","at":1}""")
        assertEquals("perché", transport().send(Cmd("id-z", CmdOp.TRANSCRIPT, "ledger-api", null, clock, "watch")).text)
        assertEquals("1", Json.parseToJsonElement(Blob.open(store.getValue("cmd/id-z"), key)).jsonObject.getValue("z").jsonPrimitive.content)
    }

    @Test fun theCompressedStateIsReadAloneWithItsEtag() = runBlocking {
        store["tail/~z/state"] = zipped(Fixtures.stateQuestion, etag = "0123456789abcdef"); store["state"] = blobOf(Fixtures.stateIdle)
        val t = transport()
        assertEquals(4, t.fetchState().sessions.size)
        assertEquals("0123456789abcdef", t.stateEtag)   // quello delle sveglie FCM, non quello calcolato sulla busta compressa
        assertEquals(listOf("/tail/~z/state.json"), gets())
    }

    @Test fun aCompressedStateLeftBehindIsNotBelieved() = runBlocking {
        store["tail/~z/state"] = zipped(Fixtures.stateQuestion); store["state"] = blobOf(Fixtures.stateIdle)
        clock += 601   // stateQuestion è di 1789210800
        assertEquals(1, transport().fetchState().sessions.size)
    }

    @Test fun theStreamListensToTheCompressedStateOnly() = runBlocking {
        streams["tail/~z/state"] = sse(zipped(Fixtures.stateQuestion, etag = "e1")); streams["state"] = sse(blobOf(Fixtures.stateIdle))
        val t = transport()
        assertEquals(4, t.state.first().sessions.size)
        assertEquals("e1", t.stateEtag)
        assertEquals(listOf("/tail/~z/state.json"), gets())
    }

    @Test fun withoutTheCompressedStateTheStreamIsThePlainOne() = runBlocking {
        streams["tail/~z/state"] = sse("null"); streams["state"] = sse(blobOf(Fixtures.stateIdle))
        assertEquals(1, transport().state.first().sessions.size)
        streams["tail/~z/state"] = sse(zipped(Fixtures.stateQuestion)); clock += 601
        assertEquals(1, transport().state.first().sessions.size)
    }

    @Test fun aGuestNeverAsksForTheCompressedNodes() = runBlocking {
        streams["state"] = sse(blobOf(Fixtures.stateIdle)); store["state"] = blobOf(Fixtures.stateIdle)
        store["result/g"] = blobOf("""{"id":"g","ok":true,"text":"","at":1}""")
        val t = transport(compact = false)
        t.state.first(); t.fetchState(); t.fetchTail("S-1"); t.send(Cmd("g", CmdOp.SCREEN, "s", null, clock, "phone"))
        assertTrue(gets().toString(), gets().none { "~z" in it })
        assertNull(Json.parseToJsonElement(Blob.open(store.getValue("cmd/g"), key)).jsonObject["z"])
    }

    @Test fun theFreshChatIsTheCompressedOneWhenThereIs() = runBlocking {
        fun tail(sid: String) = """{"session":"$sid","id":"S-1","at":1,"entries":[]}"""
        val node = Tail.key("S-1")
        store["tail/$node"] = blobOf(tail("plain"))
        assertNotNull(transport().fetchTail("S-1"))
        assertEquals(listOf("/tail/~z/$node.json", "/tail/$node.json"), gets())
        requests.clear(); store["tail/~z/$node"] = zipped(tail("z"))
        assertNotNull(transport().fetchTail("S-1"))
        assertEquals(listOf("/tail/~z/$node.json"), gets())
    }

    // Gli ultimi 200 pesano 82 KB e si riscaricavano a ogni ripresa dello stream: dopo la prima volta si riparte dall'ultima chiave.
    @Test fun eventsStartAgainFromTheLastKeySeen() = runBlocking {
        val ev = ContractJson.decodeEvents(Fixtures.events).sortedBy { it.key }
        fun body(l: List<Event>) = sse(JsonObject(l.associate { it.key to Json.parseToJsonElement(blobOf(ContractJson.json.encodeToString(Event.serializer(), it))) }).toString())
        streams["events"] = body(ev)
        val cursor = EventCursor.InMemory()
        // Due giri: la chiave si salva quando chi ascolta ha preso gli eventi, non prima.
        assertEquals(ev.size, transport(cursor = cursor).events.take(2).toList()[0].size)
        // Dieci voci di margine: se l'app si chiude mentre le salva, al giro dopo tornano (Repo scarta quelle che ha).
        val from = ev[ev.size - 11].key
        assertEquals(from, cursor.last())
        val new = ev.last().copy(key = "9999999999_001", ts = 9_999_999_999)
        streams["events"] = body(ev.takeLast(11) + new); requests.clear()
        // Un trasporto nuovo, come dopo un riavvio dell'app: conta la chiave salvata.
        assertEquals(new.key, transport(cursor = cursor).events.take(2).toList()[0].first().key)
        assertEquals("\"$from\"", requests.first { it.requestUrl!!.encodedPath == "/events.json" }.requestUrl!!.queryParameter("startAt"))
        assertEquals(ev[ev.size - 10].key, cursor.last())
    }

    private fun putFile(id: String, bytes: ByteArray, mime: String, original: String = "") {
        val sha = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        store["file/$id/parts/0"] = Blob.sealBytes(bytes, key)
        store["file/$id/meta"] = blobOf("""{"n":1,"size":${bytes.size},"sha256":"$sha","mime":"$mime","name":"shot.png"$original}""")
    }

    @Test fun aLighterImageSaysWhatTheOriginalWas() = runBlocking {
        putFile("w1", "webp".toByteArray(), "image/webp", ""","original":{"mime":"image/png","size":98400}""")
        val f = transport().fetchFile("w1")!!
        assertEquals("image/webp", f.mime); assertEquals("image/png", f.original?.mime); assertEquals(98400L, f.original?.size)
        putFile("w2", "png".toByteArray(), "image/png")
        assertNull("senza original è il file com'era", transport().fetchFile("w2")!!.original)
    }

    // Il 28/12, 35 riaperture in 24 ore di file che il telefono aveva già: si legge il manifesto e i pezzi restano sul bus.
    @Test fun aFileWeAlreadyHaveIsNotDownloadedAgain() = runBlocking {
        val mine = "già qui".toByteArray(); putFile("h1", mine, "text/plain")
        val f = transport().fetchFile("h1", have = { mine })!!
        assertArrayEquals(mine, f.bytes); assertEquals("text/plain", f.mime)
        assertTrue(gets().none { "/parts/" in it })
        assertTrue("cancellato come dopo una lettura", store.keys.none { it.startsWith("file/h1") })
    }
}
