package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

// app-suggerimenti-mazzo-03-12 (Franz 03/12 14:34): lo Swipe deck di designbookmark, fedele (deck.js + motion.js).
class SwipeDeckTest {
    private fun run(deck: SwipeDeck, seconds: Float) { var t = 0f; while (t < seconds) { deck.frame(1f / 60f); t += 1f / 60f } }
    private fun ids(deck: SwipeDeck) = deck.order.map { it.id }

    // Franz 04/12 12:46 (prova 1542): con le frecce «la scheda dovrebbe scomparire prima e il movimento dovrebbe essere molto più lento».
    @Test fun `con una freccia la scheda va di mezza larghezza in 800 ms, sparisce a un terzo e la successiva si mostra da un terzo alla fine`() {
        val deck = SwipeDeck(listOf("a", "b", "c"))
        deck.fling(1, 360f, soft = true)
        val a = deck.order.last()
        val b = deck.top!!
        class F(val t: Float, val x: Float, val alpha: Float, val scale: Float, val text: Float, val dim: Float, val flying: Boolean)
        val fs = mutableListOf<F>()
        var t = 0f
        while (t < 1.2f) {
            deck.frame(1f / 60f); t += 1f / 60f
            val la = deck.look(a); val lb = deck.look(b)
            fs += F(t, la.x, la.alpha, la.scale, lb.text, lb.dim, a.flying)
        }
        val flight = fs.filter { it.flying }
        // Si sposta di poco, metà della sua larghezza, e rimpicciolisce appena.
        assertTrue("corsa: ${flight.maxOf { it.x }}", flight.maxOf { it.x } in 170f..181f)
        assertTrue("scala: ${flight.minOf { it.scale }}", flight.minOf { it.scale } in 0.9f..0.97f)
        // A un terzo del percorso è già trasparente, così non attraversa il resto.
        val third = flight.first { it.x >= 60f }
        assertEquals("opacità a un terzo: ${third.alpha}", 0f, third.alpha, 0.01f)
        assertTrue("all'inizio si vede: ${flight.first().alpha}", flight.first().alpha > 0.5f)
        // Il movimento dura circa 800 ms: a 700 ms è ancora in corsa, a 850 è atterrata.
        assertTrue(fs.first { it.t >= 0.7f }.flying)
        assertFalse(fs.first { it.t >= 0.85f }.flying)
        // La successiva si schiarisce e mostra il testo da un terzo alla fine.
        assertTrue("testo prima di un terzo: ${fs.filter { it.t < 0.25f }.map { it.text }}", fs.filter { it.t < 0.25f }.all { it.text == 0f })
        val mid = fs.first { it.t >= 0.5f }
        assertTrue("a metà: testo ${mid.text}, scuro ${mid.dim}", mid.text > 0.2f && mid.text < 0.8f && mid.dim > 0f && mid.dim < 0.2f)
        assertEquals(1f, fs.first { it.t >= 0.81f }.text, 0.01f)
        run(deck, 2f)
        assertTrue(deck.settled())
        assertEquals(false, a.soft)
        assertEquals(0f, deck.look(deck.top!!).dim, 0.001f)
    }

    @Test fun `le molle e la soglia dell'originale`() {
        assertEquals(900f, SwipeDeck.DRAG_K, 0f); assertEquals(50f, SwipeDeck.DRAG_C, 0f)
        assertEquals(280f, SwipeDeck.RETURN_K, 0f); assertEquals(16f, SwipeDeck.RETURN_C, 0f)
        assertEquals(110f, SwipeDeck.THRESHOLD, 0f)
    }

    @Test fun `trascinata oltre la soglia vola via, la successiva diventa la prima e la lanciata torna in fondo`() {
        val deck = SwipeDeck(listOf("a", "b", "c"))
        assertTrue(deck.down(100f, 50f, upperHalf = true, now = 0f))
        deck.move(160f, 52f, 100f)
        deck.move(240f, 54f, 200f)
        deck.up(360f)
        assertEquals(listOf("b", "c", "a"), ids(deck))
        assertEquals(2 to 3, deck.counter())
        assertTrue(deck.order.last().flying)
        run(deck, 2f)
        assertFalse(deck.order.last().flying)
        assertTrue(deck.settled())
        assertEquals(0f, deck.order.last().x.x, 0.01f)
        assertEquals(2f, deck.order.last().d.x, 0.02f)
    }

    @Test fun `sotto la soglia e lenta torna al suo posto e niente cambia`() {
        val deck = SwipeDeck(listOf("a", "b", "c"))
        deck.down(100f, 50f, upperHalf = true, now = 0f)
        deck.move(140f, 50f, 400f)
        deck.move(160f, 50f, 800f)
        deck.up(360f)
        assertEquals(listOf("a", "b", "c"), ids(deck))
        run(deck, 2f)
        assertEquals(0f, deck.top!!.x.x, 0.01f)
        assertTrue(deck.settled())
    }

    @Test fun `un gesto interrotto non lancia mai, anche oltre la soglia, e la scheda torna al suo posto`() {
        val deck = SwipeDeck(listOf("a", "b"))
        deck.down(100f, 50f, upperHalf = true, now = 0f)
        deck.move(300f, 50f, 100f)
        deck.cancel()
        assertEquals(listOf("a", "b"), ids(deck))
        run(deck, 2f)
        assertEquals(0f, deck.top!!.x.x, 0.01f)
        assertTrue(deck.settled())
    }

    @Test fun `un lancio veloce sotto la soglia vola via lo stesso`() {
        val deck = SwipeDeck(listOf("a", "b"))
        deck.down(100f, 50f, upperHalf = false, now = 0f)
        deck.move(110f, 50f, 8f)
        deck.move(125f, 50f, 16f)
        deck.move(145f, 50f, 24f)
        deck.up(360f)
        assertEquals(listOf("b", "a"), ids(deck))
    }

    @Test fun `trascinando la prima, la seconda si schiarisce e mostra il testo, piena alla soglia, e torna scura se il dito torna`() {
        val deck = SwipeDeck(listOf("a", "b", "c"))
        assertEquals(listOf(1f, 0f, 0f), deck.order.map { deck.look(it).text })
        deck.down(100f, 50f, upperHalf = true, now = 0f)
        deck.move(155f, 50f, 100f)
        run(deck, 1f)
        // 55 px su 110 (la soglia): a metà, meno scura di prima.
        assertEquals(0.5f, deck.look(deck.order[1]).text, 0.02f)
        assertTrue(deck.look(deck.order[1]).dim < 0.22f)
        assertEquals(0f, deck.look(deck.order[2]).text, 0f)
        deck.move(240f, 50f, 300f)
        run(deck, 1f)
        assertEquals(1f, deck.look(deck.order[1]).text, 0f)
        // Il dito torna: la seconda torna scura e senza testo.
        deck.move(100f, 50f, 600f)
        run(deck, 1f)
        assertEquals(0f, deck.look(deck.order[1]).text, 0.01f)
        deck.up(360f)
        run(deck, 2f)
        assertEquals(0f, deck.look(deck.order[1]).text, 0f)
    }

    @Test fun `presa dalla metà bassa si inclina dall'altra parte`() {
        val deck = SwipeDeck(listOf("a", "b"))
        deck.down(100f, 50f, upperHalf = false, now = 0f)
        deck.move(160f, 50f, 100f)
        run(deck, 0.5f)
        assertTrue(deck.look(deck.top!!).rotation < 0f)
    }

    @Test fun `le schede sotto sono più piccole, più basse e più scure, la terza sparisce oltre`() {
        val deck = SwipeDeck(listOf("a", "b", "c", "d", "e"))
        val l = deck.order.map { deck.look(it) }
        assertEquals(1f, l[0].scale, 0f); assertEquals(0f, l[0].dim, 0f); assertTrue(l[0].top)
        assertEquals(0.945f, l[1].scale, 0.001f); assertEquals(16f, l[1].y, 0.001f); assertEquals(0.22f, l[1].dim, 0.001f)
        assertEquals(0.6f, l[3].alpha, 0.001f)
        assertEquals(0f, l[4].alpha, 0.001f)
        assertTrue(l[0].z > l[1].z)
    }

    @Test fun `una freccia lancia la scheda, con il movimento ridotto il passaggio è immediato`() {
        val deck = SwipeDeck(listOf("a", "b", "c"), reduced = true)
        deck.fling(1, 360f)
        assertEquals(listOf("b", "c", "a"), ids(deck))
        assertTrue(deck.settled())
        assertEquals(listOf(0f, 1f, 2f), deck.order.map { it.d.x })
    }

    @Test fun `una scheda risposta esce e chi resta tiene il suo posto, una nuova entra in fondo`() {
        val deck = SwipeDeck(listOf("a", "b", "c"))
        deck.sync(listOf("b", "c"))
        assertEquals(listOf("b", "c"), ids(deck))
        assertEquals(1 to 2, deck.counter())
        deck.sync(listOf("b", "c", "n"))
        assertEquals(listOf("b", "c", "n"), ids(deck))
        run(deck, 2f)
        assertEquals(2f, deck.order.last().d.x, 0.02f)
    }
}
