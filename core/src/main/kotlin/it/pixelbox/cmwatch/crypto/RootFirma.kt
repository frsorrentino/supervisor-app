package it.pixelbox.cmwatch.crypto

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Base64

/**
 * app-root-approva-07-12 (Franz 07/12 22:33): i comandi di root dello Yoga si approvano dal telefono con una firma al posto della
 * password. Qui i valori che si firmano, byte per byte come il servizio approva-root (il suo PROTOCOLLO.md, §4, §5, §8; vettori in
 * `contract/root-vettori.json`). Gemello di rootFirma.ts. D si ricalcola dall'argv che la scheda mostra, con id e sfida della
 * scheda; il campo `da_firmare` del relay non si usa mai, così quello che Franz legge è quello che firma. La firma la fa il Keystore
 * con `SHA256withECDSA` sul valore (D o R, 32 byte), dopo l'impronta.
 */
object RootFirma {
    private val enc = Base64.getUrlEncoder().withoutPadding()
    private val dec = Base64.getUrlDecoder()
    fun b64u(b: ByteArray): String = enc.encodeToString(b)
    fun b64uDec(s: String): ByteArray = dec.decode(s)

    private fun sha256(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)
    private fun fromHex(h: String): ByteArray {
        require(h.length % 2 == 0 && h.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) { "esadecimale non valido" }
        return ByteArray(h.length / 2) { h.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
    }
    private fun fixed(b: ByteArray, n: Int, what: String): ByteArray = b.also { require(it.size == n) { "$what: ${it.size} byte invece di $n" } }
    private fun cat(vararg parts: ByteArray): ByteArray = ByteArrayOutputStream().apply { parts.forEach { write(it) } }.toByteArray()
    private val Z = byteArrayOf(0)

    /** Ogni argomento in UTF-8 seguito da uno zero (§4): niente JSON canonico. */
    fun cmdBytes(argv: List<String>): ByteArray = cat(*argv.flatMap { listOf(it.toByteArray(Charsets.UTF_8), Z) }.toTypedArray())

    fun comandoSha256(argv: List<String>): ByteArray = sha256(cmdBytes(argv))

    /** D = SHA-256("approva-root/v1/approva" ‖ 0 ‖ id(16) ‖ sfida(32) ‖ SHA-256(cmd_bytes)). */
    fun valoreD(id: String, sfida: String, argv: List<String>): ByteArray =
        sha256(cat("approva-root/v1/approva".toByteArray(), Z, fixed(fromHex(id), 16, "id"), fixed(b64uDec(sfida), 32, "sfida"), comandoSha256(argv)))

    private val ALFABETO = Regex("[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{10}")

    /** Il codice che compare sullo Yoga (XXXXX-XXXXX): maiuscolo, senza spazi né trattini; null se non è un codice. */
    fun normalizzaCodice(c: String): String? = c.uppercase().filterNot { it.isWhitespace() || it == '-' }.takeIf { ALFABETO.matches(it) }

    /** R = SHA-256("approva-root/v1/registra" ‖ 0 ‖ reg_id(16) ‖ nonce(32) ‖ codice(10) ‖ SHA-256(SPKI DER)). */
    fun valoreR(regId: String, nonce: String, codice: String, spki: ByteArray): ByteArray {
        val c = requireNotNull(normalizzaCodice(codice)) { "codice non valido" }
        return sha256(cat("approva-root/v1/registra".toByteArray(), Z, fixed(fromHex(regId), 16, "reg_id"), fixed(b64uDec(nonce), 32, "nonce"), c.toByteArray(), sha256(spki)))
    }

    /** L'impronta che Franz confronta con quella sullo Yoga: i primi 8 byte di SHA-256(SPKI) in esadecimale minuscolo, a gruppi di 4. */
    fun impronta(spki: ByteArray): String = sha256(spki).copyOf(8).joinToString("") { "%02x".format(it) }.chunked(4).joinToString(" ")

    /** I primi 16 byte di SHA-256(SPKI), in base64url. */
    fun keyId(spki: ByteArray): String = b64u(sha256(spki).copyOf(16))

    /** La firma di tipo keystore (§5): la firma DER del Keystore e la chiave che l'ha fatta. */
    fun firmaKeystore(spki: ByteArray, der: ByteArray): JsonObject =
        JsonObject(mapOf("tipo" to JsonPrimitive("keystore"), "key_id" to JsonPrimitive(keyId(spki)), "firma" to JsonPrimitive(b64u(der))))
}
