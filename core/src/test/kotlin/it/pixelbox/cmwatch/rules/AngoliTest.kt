package it.pixelbox.cmwatch.rules

import java.io.File
import org.junit.Test
import org.junit.Assert.assertTrue

// app-angoli-uniformi-03-12: un token solo, uguale nell'app, nel CSS della web (--angolo) e nel suo TS (angoli.ts).
class AngoliTest {
    @Test fun `il web dice lo stesso raggio dell'app`() {
        val n = Angoli.DP.toInt()
        assertTrue(File("../web/src/v3.css").readText().contains("--angolo: ${n}px;"))
        assertTrue(File("../web/src/lib/angoli.ts").readText().contains("export const ANGOLO = $n\n"))
    }
}
