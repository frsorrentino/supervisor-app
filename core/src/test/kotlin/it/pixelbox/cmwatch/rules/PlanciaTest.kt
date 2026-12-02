package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La plancia del tablet senza sessioni aperte, come `Plancia.svelte` (app-tablet-come-pwa-03-11). */
class PlanciaTest {
    private val order = listOf("you", "work", "out", "tools")

    // Quante colonne da 360 ci stanno, tolto il pannello della master: da 1 a 4 (320 fino ad app-home-sessioni-a-se-08-11).
    @Test fun columnsThatFit() {
        assertEquals(3, Plancia.count(1280f, null)); assertEquals(4, Plancia.count(1440f, null))
        assertEquals(2, Plancia.count(1280f, 420f))
        assertEquals(1, Plancia.count(1280f, 720f))
        assertEquals(1, Plancia.count(200f, null))
        assertEquals(4, Plancia.count(2560f, null))
    }

    // app-colonne-master-aperta-02-12 (Franz 02/12 18:34, «da correggere le colonne con master aperta e home»): la master è l'ultima colonna
    // della plancia e non copre più la terza; gli stessi casi di masterSheet.planciaCols della web (app-master-colonna-plancia-30-11).
    @Test fun masterIsTheLastColumn() {
        assertEquals(3, Plancia.withMaster(1536f, 4)); assertEquals(3, Plancia.withMaster(1871f, 4)); assertEquals(4, Plancia.withMaster(1872f, 4))
        assertEquals(4, Plancia.withMaster(1920f, 4)); assertEquals(4, Plancia.withMaster(2560f, 4))
        assertEquals(2, Plancia.withMaster(1440f, 4)); assertEquals(2, Plancia.withMaster(1280f, 4))
        assertEquals(1, Plancia.withMaster(1024f, 4)); assertEquals(1, Plancia.withMaster(840f, 4))
        // Da 840 a 2560 dp le colonne della home e la master, con gli stacchi, non scendono mai sotto i 360 dp; una in più non ci starebbe.
        val each = { w: Int, cols: Int -> (w - (cols + 1) * Plancia.GAP) / cols }
        for (w in 840..2560) {
            val n = Plancia.withMaster(w.toFloat(), 4)
            assertTrue("$w dp: $n colonne e la master", each(w, n + 1) >= Plancia.COL)
            if (n < 4) assertTrue("$w dp: ne starebbe un'altra", each(w, n + 2) < Plancia.COL)
        }
        // Mai più colonne delle categorie che ci sono.
        assertEquals(2, Plancia.withMaster(2560f, 2))
        assertEquals(12f, Plancia.GAP)
    }

    // Quelle che non stanno scendono in fondo all'ultima che si vede, nell'ordine della home.
    @Test fun overflowGoesUnderTheLast() {
        assertEquals(listOf(listOf("you"), listOf("work"), listOf("out"), listOf("tools")), Plancia.layout(order, 4))
        assertEquals(listOf(listOf("you"), listOf("work", "out", "tools")), Plancia.layout(order, 2))
        assertEquals(listOf(listOf("tools", "you", "work", "out")), Plancia.layout(listOf("tools", "you", "work", "out"), 1))
        assertEquals(listOf(listOf("you"), listOf("work")), Plancia.layout(listOf("you", "work"), 4))
    }
}
