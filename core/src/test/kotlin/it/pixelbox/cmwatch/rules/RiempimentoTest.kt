package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * app-animazione-barre-numeri-03-12 (Franz 03/12 22:20, «un'animazione di caricamento alla visualizzazione di tutte le progress bar e anche
 * ai numeri nel tabellone»): le barre si riempiono da 0 alla prima comparsa e dal vecchio al nuovo quando il valore cambia, con la molla
 * settle 280 22 della raccolta; un aggiornamento a valore uguale non muove niente; col movimento ridotto il valore va al posto. Come
 * riempimento.test.ts.
 */
class RiempimentoTest {
    @Test fun theSettleSpringOfTheCollection() {
        // app-barre-odometer-04-12 (Franz 04/12): una volta e mezza più lenta della settle 280 22, stesso smorzamento.
        assertEquals(120f, Riempimento.K)
        assertEquals(14.5f, Riempimento.C)
    }

    @Test fun firstAppearanceFillsFromZero() = assertEquals(0f, Riempimento.from(null, 43f, reduced = false))

    @Test fun aChangeGoesFromTheOldValue() = assertEquals(43f, Riempimento.from(43f, 51f, reduced = false))

    // Il relay aggiorna di continuo: a valore uguale niente animazione.
    @Test fun theSameValueNeverAnimates() = assertNull(Riempimento.from(43f, 43f, reduced = false))

    @Test fun anEmptyBarAppearsWithoutMotion() = assertNull(Riempimento.from(null, 0f, reduced = false))

    @Test fun reducedMotionPutsTheValueInPlace() {
        assertNull(Riempimento.from(null, 43f, reduced = true))
        assertNull(Riempimento.from(43f, 51f, reduced = true))
    }

    // La curva della molla, da 0 a 1 partendo ferma: un solo piccolo rimbalzo, ferma in circa 900-1000 ms (Franz 04/12: «un po' troppo rapide»).
    @Test fun theCurveSettlesInAboutASecond() {
        assertEquals(0f, Riempimento.at(0f), 1e-6f)
        assertTrue("${Riempimento.DURATION_MS} ms", Riempimento.DURATION_MS in 850..1050)
        assertEquals(1f, Riempimento.at(Riempimento.DURATION_MS / 1000f), 0.005f)
        val peak = (0..Riempimento.DURATION_MS).maxOf { Riempimento.at(it / 1000f) }
        assertTrue(peak > 1f && peak < 1.1f)
    }

    // I numeri del tabellone (1/6): la cifra rotola quando cambia, mai alla comparsa e mai a valore uguale.
    @Test fun boardCountsRollOnlyWhenTheyChange() {
        assertTrue(Riempimento.rolls(3, 2))
        assertFalse(Riempimento.rolls(2, 2))
        assertFalse(Riempimento.rolls(null, 2))
    }
}
