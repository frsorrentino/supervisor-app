package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.crypto.Blob
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Franz, 07/10 19:49: un file da 1 MB passava il controllo del telefono («limite 1,1 MB») e poi il caricamento diceva
 * «troppo grande». La busta di /share codifica il file due volte in base64: pesa circa 16/9 del file, non 4/3.
 */
class ShareLimitsTest {
    private val key = ByteArray(32) { it.toByte() }

    private fun envelope(size: Int, name: String): Int {
        val plain = buildJsonObject {
            put("mime", JsonPrimitive("application/octet-stream"))
            put("data", JsonPrimitive(java.util.Base64.getEncoder().encodeToString(ByteArray(size))))
            put("name", JsonPrimitive(name))
        }.toString()
        return Json.parseToJsonElement(Blob.seal(plain, key)).jsonObject.getValue("enc").jsonPrimitive.content.length
    }

    @Test fun theLimitOfTodaysRelayIsAbout843Kb() {
        assertEquals(842_961L, ShareLimits.maxFileBytes(1_500_000))
    }

    @Test fun aFileAtTheLimitFitsTheEnvelopeEvenWithALongName() {
        val n = ShareLimits.maxFileBytes(1_500_000).toInt()
        assertTrue(envelope(n, "x".repeat(120)) <= 1_500_000)
        assertTrue(envelope(n, "è".repeat(120)) <= 1_500_000)
    }

    @Test fun oneMegabyteDoesNotFitToday() {
        assertTrue(envelope(1_000_000, "a.pdf") > 1_500_000)
        assertTrue(1_000_000 > ShareLimits.maxFileBytes(1_500_000))
    }

    @Test fun noRelayLimitNoFile() {
        assertEquals(0L, ShareLimits.maxFileBytes(0))
    }

    // app-file-originali-02-12 (Franz 02/12 19:06, «L'app deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli,
    // ma non puoi ridurli all'insaputa dell'utente o senza che lo voglia lui»): un'immagine parte originale come un file; oltre il tetto
    // l'app propone di ridurla, e senza la scelta dell'utente non la riduce. Prima ogni immagine era ridotta a 1600 px in JPEG.
    private val parts = it.pixelbox.cmwatch.contract.Share(1_500_000, any = true, parts = true, maxPartsBytes = 52_428_800, multi = 5)
    private val single = it.pixelbox.cmwatch.contract.Share(1_500_000, any = true)

    @Test fun anImageWithinTheCapGoesOriginal() {
        assertEquals(ShareLimits.Incoming.IMAGE, ShareLimits.incoming("image/jpeg", 8_000_000, parts))
        assertEquals(ShareLimits.Incoming.IMAGE, ShareLimits.incoming("image/png", 52_428_800, parts))
        // La misura che il sistema non sa si controlla dopo averla letta.
        assertEquals(ShareLimits.Incoming.IMAGE, ShareLimits.incoming("image/heic", -1, parts))
    }

    @Test fun anImageOverTheCapIsOfferedTheReductionNotReducedSilently() {
        assertEquals(ShareLimits.Incoming.SHRINK_OFFER, ShareLimits.incoming("image/jpeg", 52_428_801, parts))
        // Con un relay senza pezzi il tetto è quello del nodo unico (circa 843 KB): una foto da 3 MB si propone ridotta.
        assertEquals(ShareLimits.Incoming.SHRINK_OFFER, ShareLimits.incoming("image/jpeg", 3_000_000, single))
        assertEquals(ShareLimits.Incoming.IMAGE, ShareLimits.incoming("image/jpeg", 800_000, single))
    }

    @Test fun aFileOverTheCapIsTooBigAndCannotBeReduced() {
        assertEquals(ShareLimits.Incoming.TOO_BIG, ShareLimits.incoming("application/pdf", 60_000_000, parts))
        assertEquals(ShareLimits.Incoming.FILE, ShareLimits.incoming("application/pdf", 60_000, parts))
        assertEquals(ShareLimits.Incoming.NOT_SUPPORTED, ShareLimits.incoming("application/pdf", 60_000, it.pixelbox.cmwatch.contract.Share(1_500_000)))
    }
}
