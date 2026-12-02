package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Il rifiuto «too large» del PC letto come misura (Franz, 04/10 21:55: l'app mostrava «too large: 3630371»). */
class FileRefusalTest {
    @Test fun theSizeOfTodaysRefusal() {
        assertEquals(FileRefusal.TooLarge(3630371, null), FileRefusal.tooLarge("too large: 3630371"))
    }

    @Test fun theLimitWhenThePcSaysIt() {
        assertEquals(FileRefusal.TooLarge(31457280, 26214400), FileRefusal.tooLarge("too large: 31457280 max 26214400"))
    }

    // Contratto 1.171 (app-file-originali-ricevuti-02-12): ridotta su richiesta, la risposta dice da quanto; quel che non si riduce dice perché.
    @Test fun theReductionSaysFromHowMuchAndWhyItCannot() {
        assertEquals(31457280L, FileRefusal.reducedFrom("file ready (image/jpeg, 1843522 bytes, reduced from 31457280 bytes)"))
        assertNull(FileRefusal.reducedFrom("file ready (image/png, 2000 bytes)"))
        assertEquals(FileRefusal.Why.NOT_IMAGE, FileRefusal.cannotReduce("cannot reduce: not an image it can read"))
        assertEquals(FileRefusal.Why.FRAMES, FileRefusal.cannotReduce("cannot reduce: an image with more than one frame"))
        assertEquals(FileRefusal.Why.PIXELS, FileRefusal.cannotReduce("cannot reduce: too many pixels to read"))
        assertEquals(FileRefusal.Why.TOO_LARGE, FileRefusal.cannotReduce("cannot reduce: too large to read: 120000000 max 104857600"))
        assertEquals(FileRefusal.Why.NOT_EVEN_640, FileRefusal.cannotReduce("cannot reduce: it does not fit even at 640 px"))
        assertEquals(FileRefusal.Why.OTHER, FileRefusal.cannotReduce("cannot reduce: something new"))
        assertNull(FileRefusal.cannotReduce("too large: 31457280 max 26214400"))
    }

    @Test fun otherRefusalsStayAsTheyAre() {
        assertNull(FileRefusal.tooLarge("missing or unreadable"))
        assertNull(FileRefusal.tooLarge("not in the transcript"))
    }
}
