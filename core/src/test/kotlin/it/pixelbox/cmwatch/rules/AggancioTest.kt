package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.rules.Aggancio.Key
import it.pixelbox.cmwatch.rules.Aggancio.Mode
import it.pixelbox.cmwatch.rules.Aggancio.Piece
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// app-tabellone-aggancio-13-12, variante A «Lastra»: gli stessi casi di web/src/lib/aggancio.test.ts.
class AggancioTest {
    @Test fun `la fascia si attacca ai numeri, Sessioni alla fascia o ai numeri`() {
        assertEquals(listOf(Piece(Key.KPI, false, true), Piece(Key.BAND, true, true), Piece(Key.SESSIONS, true, false)), Aggancio.pieces(true, true, true))
        assertEquals(listOf(Piece(Key.KPI, false, true), Piece(Key.SESSIONS, true, false)), Aggancio.pieces(true, false, true))
        assertEquals(listOf(Piece(Key.KPI, false, true), Piece(Key.BAND, true, false)), Aggancio.pieces(true, true, false))
        assertEquals(Piece(Key.BAND, false, true), Aggancio.pieces(false, true, true)[0])
        assertEquals(listOf(Piece(Key.KPI, false, false)), Aggancio.pieces(true, false, false))
    }

    @Test fun `parte al primo disegno o all'arrivo, mai allo scorrimento`() {
        assertEquals(Mode.FULL, Aggancio.mode(true, false, false))
        assertEquals(Mode.FULL, Aggancio.mode(false, true, false))
        assertEquals(Mode.NONE, Aggancio.mode(false, false, false))
        assertEquals(Mode.REDUCED, Aggancio.mode(true, false, true))
        assertEquals(Mode.REDUCED, Aggancio.mode(false, true, true))
        assertEquals(Mode.NONE, Aggancio.mode(false, false, true))
    }

    @Test fun `una voce arriva quando c'è e prima non c'era`() {
        val s = Aggancio.Seen()
        assertFalse(s.arrived("band", true, true))
        assertFalse(s.arrived("band", true, false))
        assertFalse(s.arrived("band", false, false))
        assertTrue(s.arrived("band", true, false))
        assertFalse(s.arrived("band", true, false))
        assertTrue(s.arrived("sessions", true, false))
    }

    @Test fun `i valori della variante A`() {
        assertEquals(28f, Aggancio.RISE_DP)
        assertEquals(0.97f, Aggancio.SCALE_FROM)
        assertEquals(140, Aggancio.CORNER_MS)
        assertEquals(200, Aggancio.SHADOW_MS)
        assertEquals(320, Aggancio.LIT_MS)
        assertEquals(70, Aggancio.LIT_PCT)
        assertEquals(90, Aggancio.AFTER_MS)
        assertEquals(150, Aggancio.FADE_MS)
        assertEquals(121, Aggancio.contactMs)
    }

    @Test fun `parte sotto e sollevata, sale con la molla, al contatto chiude gli angoli e accende il filo`() {
        val a = Aggancio.frame(0, Mode.FULL)
        assertEquals(Aggancio.RISE_DP, a.y, 0.001f); assertEquals(Aggancio.SCALE_FROM, a.scale, 0.0001f)
        assertEquals(0f, a.contact); assertEquals(1f, a.shadow); assertEquals(0f, a.lit)
        val b = Aggancio.frame((Aggancio.contactMs + Aggancio.CORNER_MS).toLong(), Mode.FULL)
        assertEquals(1f, b.contact, 0.0001f)
        assertTrue(b.lit > 0.4f)
        assertTrue(b.y < Aggancio.RISE_DP * 0.15f)
        val ys = (0 until 70).map { i -> Aggancio.frame(i * 10L, Mode.FULL).y }
        assertTrue(ys.min() < 0f)
        assertTrue(ys.min() > -Aggancio.RISE_DP * 0.06f)
        assertEquals(Aggancio.Frame(0f, 1f, 1f, 0f, 0f, 1f), Aggancio.frame(1000, Mode.FULL))
    }

    @Test fun `con riduci movimento solo il filo e il contenuto`() {
        val a = Aggancio.frame(0, Mode.REDUCED)
        assertEquals(Aggancio.Frame(0f, 1f, 1f, 0f, 1f, 0f), a)
        assertEquals(1f, Aggancio.frame(Aggancio.FADE_MS.toLong(), Mode.REDUCED).fade)
        assertEquals(0f, Aggancio.frame(Aggancio.LIT_MS.toLong(), Mode.REDUCED).lit)
        assertEquals(Aggancio.Frame(0f, 1f, 1f, 0f, 0f, 1f), Aggancio.frame(50, Mode.NONE))
    }
}
