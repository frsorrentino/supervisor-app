package it.pixelbox.cmwatch.rules

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * app-campo-pillola-29-12 (Franz 29/12 13:23, «arrotondiamola in modo che abbia il bordo equidistante dal tasto di destra»): sopra, sotto, a
 * destra e nell'angolo la stessa distanza, a una riga e a più righe, anche col testo di sistema più grande. Le stesse misure sul web:
 * web/scripts/campo-pillola.mjs.
 */
class CampoPillolaTest {
    @Test fun `alla misura normale il raggio è quello del campo e la distanza è 8`() {
        assertEquals(8f, CampoPillola.distanza(56f), 0f)
        assertEquals(Angoli.CAMPO_DP, CampoPillola.raggio(56f), 0f)
        assertEquals(BordoMaster.ANGOLO_DP, CampoPillola.raggio(56f), 0f)
    }

    @Test fun `le quattro distanze sono uguali, a ogni altezza di riga e con più righe`() {
        for (riga in listOf(56f, 60f, 68f, 80f)) for (alto in listOf(riga, riga + 48f, riga + 96f)) {
            val r = CampoPillola.TASTO_DP / 2
            val d = CampoPillola.distanza(riga)
            // Il centro del tasto, dal bordo destro e dal fondo: al centro del campo, più lo spostamento verso il basso.
            val x = d + r
            val y = alto - (alto / 2 + CampoPillola.inBasso(alto, alto, riga))
            val raggio = CampoPillola.raggio(riga)
            assertEquals("sotto, riga $riga alto $alto", d, y - r, 0.01f)
            assertEquals("angolo, riga $riga alto $alto", d, raggio - hypot(raggio - x, raggio - y) - r, 0.01f)
        }
    }

    @Test fun `a una riga i tasti restano al centro`() = assertEquals(0f, CampoPillola.inBasso(56f, 56f, 56f), 0f)

    // Il campo cresce con una molla e sotto è tagliato: i tasti seguono il fondo che si vede, non quello dove arriverà.
    @Test fun `mentre cresce i tasti stanno sul fondo visibile`() {
        val centro = 104f / 2 + CampoPillola.inBasso(visto = 70f, misurato = 104f, riga = 56f)
        assertEquals(70f - 28f, centro, 0.01f)
    }

    // Quando cala è il contrario: il bordo è già alla misura nuova e lo spazio attorno la raggiunge con la molla. I tasti stanno nel bordo.
    @Test fun `mentre cala i tasti restano dentro il bordo`() {
        val centro = 56f / 2 + CampoPillola.inBasso(visto = 90f, misurato = 56f, riga = 56f)
        assertEquals(56f - 28f, centro, 0.01f)
    }
}
