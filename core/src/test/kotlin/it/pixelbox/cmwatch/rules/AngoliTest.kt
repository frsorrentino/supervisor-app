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

    // app-campo-pillola-29-12: il campo ha un raggio suo, anche questo uguale nell'app e sul web.
    @Test fun `il web dice lo stesso raggio del campo`() {
        val n = Angoli.CAMPO_DP.toInt()
        assertTrue(File("../web/src/v3.css").readText().contains("--angolo-campo: ${n}px;"))
        assertTrue(File("../web/src/lib/angoli.ts").readText().contains("export const ANGOLO_CAMPO = $n\n"))
    }
}
