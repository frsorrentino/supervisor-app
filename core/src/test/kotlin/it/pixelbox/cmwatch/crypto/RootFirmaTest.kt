package it.pixelbox.cmwatch.crypto

import it.pixelbox.cmwatch.Fixtures
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec

/**
 * app-root-approva-07-12: il valore che il telefono firma per un comando di root (PROTOCOLLO.md di approva-root, §4, §5, §8), sui
 * vettori del servizio (`contract/root-vettori.json`). L'app ricalcola D dall'argv che mostra; le firme del servizio si verificano
 * con lo stesso `SHA256withECDSA` su D che userà il Keystore, così un messaggio o un formato sbagliato qui è rosso prima del telefono.
 */
class RootFirmaTest {
    private val v = Json.parseToJsonElement(Fixtures.read("root-vettori.json")).jsonObject
    private fun JsonElement.s(k: String) = jsonObject[k]!!.jsonPrimitive.content
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private val b64u = RootFirma::b64u

    @Test fun `D, comando_sha256 e i byte del comando come il servizio`() {
        for (a in v["approva"]!!.jsonArray) {
            val argv = a.jsonObject["comando"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(a.s("cmd_bytes_hex"), hex(RootFirma.cmdBytes(argv)))
            assertEquals(a.s("comando_sha256"), b64u(RootFirma.comandoSha256(argv)))
            assertEquals(a.s("D"), b64u(RootFirma.valoreD(a.s("id"), a.s("sfida"), argv)))
        }
    }

    @Test fun `un argomento cambiato cambia D, id e sfida di lunghezza sbagliata non si firmano`() {
        val a = v["approva"]!!.jsonArray[0]
        val argv = a.jsonObject["comando"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertNotEquals(a.s("D"), b64u(RootFirma.valoreD(a.s("id"), a.s("sfida"), argv.dropLast(1) + (argv.last() + "x"))))
        assertThrows(IllegalArgumentException::class.java) { RootFirma.valoreD(a.s("id").drop(2), a.s("sfida"), argv) }
        assertThrows(IllegalArgumentException::class.java) { RootFirma.valoreD(a.s("id"), b64u(ByteArray(31)), argv) }
    }

    @Test fun `registrazione - codice normalizzato, R, impronta e key_id`() {
        val r = v["registra"]!!.jsonArray[0]
        assertEquals(r.s("codice_normalizzato"), RootFirma.normalizzaCodice(r.s("codice")))
        assertEquals(r.s("codice_normalizzato"), RootFirma.normalizzaCodice(" k7m2q 9xhtr "))
        assertNull(RootFirma.normalizzaCodice("K7M2Q-9XHT"))
        assertNull(RootFirma.normalizzaCodice("K7M2Q-9XHT1"))
        val spki = RootFirma.b64uDec(r.s("spki"))
        assertEquals(r.s("R"), b64u(RootFirma.valoreR(r.s("reg_id"), r.s("nonce"), r.s("codice"), spki)))
        assertEquals(r.s("impronta"), RootFirma.impronta(spki))
        assertEquals(r.s("key_id"), RootFirma.keyId(spki))
    }

    @Test fun `le firme keystore del servizio si verificano con SHA256withECDSA sul valore, e il json della firma è quello del protocollo`() {
        val ks = v["firme"]!!.jsonArray.filter { it.jsonObject["firma"]!!.jsonObject["tipo"]!!.jsonPrimitive.content == "keystore" }
        assertEquals(2, ks.size)
        for (f in ks) {
            val spki = RootFirma.b64uDec(f.s("spki"))
            val firma = f.jsonObject["firma"]!!.jsonObject
            val pub = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(spki))
            val ver = Signature.getInstance("SHA256withECDSA").apply { initVerify(pub); update(RootFirma.b64uDec(f.s("valore"))) }
            assertTrue(f.s("nota"), ver.verify(RootFirma.b64uDec(firma.s("firma"))))
            assertEquals(firma, RootFirma.firmaKeystore(spki, RootFirma.b64uDec(firma.s("firma"))))
        }
    }

    @Test fun `una chiave P-256 nuova firma D e il servizio la verificherebbe - la stessa catena del Keystore senza il telefono`() {
        val kp = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val a = v["approva"]!!.jsonArray[1]
        val argv = a.jsonObject["comando"]!!.jsonArray.map { it.jsonPrimitive.content }
        val d = RootFirma.valoreD(a.s("id"), a.s("sfida"), argv)
        val sig = Signature.getInstance("SHA256withECDSA").apply { initSign(kp.private); update(d) }.sign()
        val ver = Signature.getInstance("SHA256withECDSA").apply { initVerify(kp.public); update(d) }
        assertTrue(ver.verify(sig))
        assertEquals(22, RootFirma.keyId(kp.public.encoded).length)
        assertTrue(Regex("[0-9a-f]{4}( [0-9a-f]{4}){3}").matches(RootFirma.impronta(kp.public.encoded)))
    }
}
