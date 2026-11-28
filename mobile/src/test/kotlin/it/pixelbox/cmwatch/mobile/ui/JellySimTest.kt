package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Voce 5 del terzo giro (gelatina b): l'elastico, il collo calcolato e le molle che si fermano sulla meta. */
class JellySimTest {
    @Test fun rubberStaysInsideAndNeverPasses18Outside() {
        assertEquals(50f, JellySim.rubber(50f, 12f, 100f, 18f), 0f)
        val far = JellySim.rubber(500f, 12f, 100f, 18f)
        assertTrue(far > 100f && far < 118f)
    }

    @Test fun neckOnlyBetweenNearCircles() {
        assertNotNull(JellySim.neck(Offset(0f, 30f), 12f, Offset(0f, -8f), 18f, 46f))
        assertNull(JellySim.neck(Offset(0f, 30f), 12f, Offset(0f, -200f), 18f, 46f))
    }

    @Test fun springsSettleOnTheirTargets() {
        val s = JellySim()
        s.X.t = 100f; s.DY.t = -38f; s.DS.t = 1f
        repeat(200) { s.step(1f / 60f) }
        assertEquals(100f, s.X.x, 0.1f); assertEquals(100f, s.DX.x, 0.5f); assertEquals(-38f, s.DY.x, 0.1f)
        assertTrue(s.still)
    }

    // Prova 1481 (Franz 28/11 21:47, «segue il dito con troppo ritardo»; app-velocita-sotto-dito-28-11): tenuto dal dito il pollice sta
    // sotto il dito in ogni fotogramma, a meno dell'elastico; il passo non lo muove. Come «pollice sotto il dito» in jelly.test.ts.
    @Test fun `in qualunque trascinamento il pollice tenuto sta sotto il dito in ogni fotogramma`() {
        val rnd = java.util.Random(7)
        repeat(50) {
            val lo = 12f
            val hi = lo + 60f + rnd.nextFloat() * 300f
            val s = JellySim()
            s.X.x = lo; s.X.t = lo; s.DX.x = lo; s.DX.t = lo; s.DY.t = -41f; s.DS.t = 1f
            var f = lo + rnd.nextFloat() * (hi - lo)
            repeat(120) {
                // Passi piccoli e ogni tanto uno scatto veloce, anche oltre i bordi.
                f += (rnd.nextFloat() - 0.5f) * (if (rnd.nextFloat() < 0.2f) 400f else 40f)
                val under = JellySim.rubber(f, lo, hi, 18f)
                s.pinned = true; s.X.x = under; s.X.t = under
                s.step(1f / 60f)
                assertEquals(under, s.X.x, 0f)
            }
        }
    }

    @Test fun `le molle restano sulla goccia, in ritardo sul pollice e poi lo raggiunge`() {
        val s = JellySim()
        s.X.x = 100f; s.X.t = 100f; s.DX.x = 100f; s.DX.t = 100f
        s.pinned = true; s.X.x = 160f; s.X.t = 160f
        s.step(1f / 60f)
        assertEquals(160f, s.X.x, 0f)
        assertTrue(s.DX.x < 150f)
        repeat(120) { s.step(1f / 60f) }
        assertEquals(160f, s.X.x, 0f)
        assertEquals(160f, s.DX.x, 0.5f)
        // Lasciato, torna a muoversi con la sua molla, partendo dalla velocità misurata.
        s.pinned = false; s.X.t = 150f
        repeat(200) { s.step(1f / 60f) }
        assertEquals(150f, s.X.x, 0.1f)
    }
}
