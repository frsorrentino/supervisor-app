package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * app-barre-odometer-04-12 (Franz 04/12 08:11): i numeri del tabellone sono l'Odometer di designbookmark, con le molle di tokens.css. I
 * valori a metà corsa si leggono dal motore avanzato a fotogrammi di 1/60 s, come lo disegnano telefono e web. Come odometro.test.ts.
 */
class OdometroTest {
    private fun run(e: Odometro.Engine, ms: Int) = repeat(ms * 60 / 1000) { e.frame(1f / 60f) }

    @Test fun theSpringsOfTheCollection() {
        // Franz 04/12 12:5x: una volta e mezza più lente dell'originale (280 22 e 380 22), stesso smorzamento; il riporto da 70 a 100 ms.
        assertEquals(120f, Odometro.K); assertEquals(14.5f, Odometro.C)
        assertEquals(160f, Odometro.WK); assertEquals(14.3f, Odometro.WC)
        assertEquals(100, Odometro.STAGGER_MS)
    }

    @Test fun appearsFromZeroThenRollsOnlyOnAChange() {
        assertEquals(0, Odometro.from(null, 75, reduced = false))
        assertNull(Odometro.from(null, 0, reduced = false))
        assertEquals(3, Odometro.from(3, 4, reduced = false))
        assertNull(Odometro.from(4, 4, reduced = false))
        assertNull(Odometro.from(null, 75, reduced = true))
        assertNull(Odometro.from(3, 4, reduced = true))
    }

    @Test fun eachColumnAimsAtItsWholeTurns() {
        assertEquals(75, Odometro.target(75, 0))
        assertEquals(7, Odometro.target(75, 1))
        assertEquals(0, Odometro.target(75, 2))
        assertEquals(10, Odometro.target(105, 1))
    }

    @Test fun noLeadingZeros() {
        assertEquals("", Odometro.glyph(0, 1, 999))
        assertEquals("0", Odometro.glyph(0, 0, 999))
        assertEquals("0", Odometro.glyph(10, 1, 999))
        assertEquals("", Odometro.glyph(-1, 0, 999))
        assertEquals("", Odometro.glyph(10, 2, 999))
    }

    // Il salto da 0 a 75 delle unità gira un giro e mezzo, non sette e mezzo: la cifra in vista non cambia.
    @Test fun aBigJumpSpinsAtMostTwoTurns() {
        assertEquals(60f, Odometro.jump(0f, 75f, 0))
        assertEquals(3f, Odometro.jump(3f, 7f, 1))
        assertEquals(0f, Odometro.jump(0f, 75f, 1))
    }

    @Test fun theDrum() {
        val rest = Odometro.drum(5, 5f)
        assertEquals(0f, rest.y, 1e-6f); assertEquals(1f, rest.scaleY, 1e-6f); assertEquals(1f, rest.alpha, 1e-6f)
        val next = Odometro.drum(6, 5f)
        assertTrue(next.y > 0.7f && next.y < 0.9f)
        assertTrue(next.alpha < 0.15f)
    }

    // La comparsa del 75: a 150 ms le unità sono fra la partenza e la meta e corrono; le decine aspettano 100 ms e crescono.
    @Test fun midwayTheColumnsAreRolling() {
        val e = Odometro.Engine(Odometro.digits(75))
        e.set(0, instant = true)
        e.set(75)
        run(e, 50)
        assertEquals("le decine aspettano il riporto", 0f, e.columns[1].s.t)
        run(e, 100)
        val u = e.columns[0].s
        assertTrue("unità a metà: ${u.x}", u.x > 60f && u.x < 74.5f)
        assertTrue("unità in corsa: ${u.v}", u.v > 1f)
        val d = e.columns[1]
        assertEquals(7f, d.s.t)
        assertTrue("decine a metà: ${d.s.x}", d.s.x > 0f && d.s.x < 6.9f)
        assertTrue("la colonna delle decine cresce: ${d.w.x}", d.w.x > 0f)
        assertEquals("le centinaia restano chiuse", 0f, e.columns[2].w.t)
        assertFalse(e.still)
        run(e, 2000)
        assertTrue(e.still)
        assertEquals(75f, e.columns[0].s.x, 1e-2f)
        assertEquals(7f, e.columns[1].s.x, 1e-2f)
        assertEquals(1f, e.columns[1].w.x, 1e-2f)
    }

    // La molla settle ha un piccolo sforamento: la colonna passa la meta e torna.
    @Test fun oneSmallOvershoot() {
        val e = Odometro.Engine(3)
        e.set(3, instant = true)
        e.set(4)
        var top = 0f
        repeat(120) { e.frame(1f / 60f); top = maxOf(top, e.columns[0].s.x) }
        assertTrue("sforamento: $top", top > 4.02f && top < 4.2f)
    }

    @Test fun motionBlurFollowsTheSpeed() {
        assertEquals(0f, Odometro.blur(0f, 40f))
        assertEquals(40f * 0.16f, Odometro.blur(1000f, 40f), 0.13f)
        assertEquals(1f, Odometro.stretch(0f, 40f))
        assertEquals(0.45f, Odometro.scaleX(0f)); assertEquals(1f, Odometro.scaleX(1f))
        assertEquals(0f, Odometro.opacity(0f)); assertEquals(1f, Odometro.opacity(1f))
    }

    @Test fun threeColumnsUpToNineNineNine() {
        assertEquals(3, Odometro.digits(7))
        assertEquals(3, Odometro.digits(100))
        assertEquals(4, Odometro.digits(1234))
    }
}
