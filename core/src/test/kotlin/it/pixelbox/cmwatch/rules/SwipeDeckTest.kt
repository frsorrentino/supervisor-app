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

    @Test fun `con una freccia la scheda parte da ferma, esce in circa 400 ms e si inclina poco`() {
        val deck = SwipeDeck(listOf("a", "b"))
        deck.fling(1, 360f, soft = true)
        val a = deck.order.last()
        assertEquals(0f, a.x.v, 0f)
        run(deck, 0.1f)
        // Dopo un decimo di secondo è ancora in corsa, senza lo slancio di un lancio col dito.
        assertTrue(a.x.x > 20f && a.x.x < 450f)
        assertTrue(abs(deck.look(a).rotation) < a.x.x * 0.03f)
        run(deck, 0.3f)
        assertTrue(a.x.x > 360f / 2f + 160f)   // fuori di lato entro 400 ms
        run(deck, 2f)
        assertTrue(deck.settled())
        assertEquals(false, a.soft)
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
