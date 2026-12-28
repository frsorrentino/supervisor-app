package it.pixelbox.cmwatch.mobile

import android.net.Uri
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.mobile.ui.FilmFrom
import it.pixelbox.cmwatch.contract.FilmWord
import it.pixelbox.cmwatch.contract.FilmWords
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** app-filma-28-12: un filmato scelto, dal caricamento a «Manda»: la rete che cade, troppo grande, senza voce, scaduto sul PC. */
class FilmatiTest {
    @get:Rule val paparazzi = Paparazzi() // solo per le classi di Android (Uri)
    private val uri get() = Uri.parse("content://films/1")
    private val said = listOf(FilmWord(0.0, 2.0, "Il negozio è aperto."), FilmWord(4.0, 8.0, "Il totale trema."))
    private var clock = 1000L
    private var size = 5L
    private val ups = mutableListOf<Uri>()
    private var up: suspend () -> String = { "k${ups.size}" }
    private var read: suspend () -> FilmWords? = { FilmWords(11.0, true, said) }
    /** Lo stato Compose scritto fuori da una composizione rovina le classi che girano dopo nella stessa JVM: qui sta in un'istantanea a parte. */
    private fun isolated(block: () -> Unit) {
        val s = androidx.compose.runtime.snapshots.Snapshot.takeMutableSnapshot()
        try { s.enter(block) } finally { s.dispose() }
    }
    private fun films() = Filmati(CoroutineScope(Dispatchers.Unconfined), { true }, { 50L }, { size }, { u -> ups += u; up() }, { read() }, { clock })

    @Test fun theWordsAreCorrectedAndRemovedBeforeSending() = isolated {
        val fs = films(); val f = fs.open(uri)
        assertEquals(Filmati.Phase.WORDS, f.phase); assertEquals(11.0, f.duration!!, 0.0)
        assertSame("la stessa schermata rifatta ritrova il filmato", f, fs.open(uri)); assertEquals(1, ups.size)
        f.lines[1] = f.lines[1].copy(text = "Il totale in basso trema. "); f.lines.removeAt(0)
        fs.choose(f)
        val c = fs.chosen(uri)!!
        assertEquals("k1", c.id); assertEquals(listOf(FilmWord(4.0, 8.0, "Il totale in basso trema.")), c.words)
    }

    @Test fun anExpiredFilmGoesUpAgainWithTheSameWords() = isolated {
        val fs = films(); val f = fs.open(uri); f.lines.clear(); fs.choose(f)
        clock += 1600
        assertNull(fs.chosen(uri)!!.id); assertEquals(emptyList<FilmWord>(), fs.chosen(uri)!!.words)
    }

    @Test fun tooBigIsSaidBeforeUploading() = isolated {
        size = 51; val fs = films(); val f = fs.open(uri)
        assertEquals(Filmati.Phase.TOO_BIG, f.phase); assertFalse(f.ready); assertTrue(ups.isEmpty())
    }

    @Test fun anUnknownSizeOverTheLimitIsTooBigAndNotABrokenNetwork() = isolated {
        size = -1; up = { throw it.pixelbox.cmwatch.transport.TransportException.TooLarge(77, 50) }
        val f = films().open(uri)
        assertEquals(Filmati.Phase.TOO_BIG to 77L, f.phase to f.size)
    }

    /** Girato di traverso, al ritorno la chat che aspettava la fotocamera non c'è più: la ripresa la ritrova l'app, dalla sua sessione. */
    @Test fun aFilmShotWhileTheScreenChangesIsNotLost() = isolated {
        val fs = films(); val s = Filmati.session("storefront")
        fs.shoot(s, uri); assertNull(fs.waiting)
        fs.landed()
        assertEquals(listOf(uri to FilmFrom.CAMERA), fs.queue(s).map { it.uri to it.from }); assertEquals("storefront", fs.waiting)
        fs.add(s, listOf(uri), FilmFrom.CAMERA); fs.landed()
        assertEquals("la risposta della fotocamera, se arriva, non lo raddoppia", 1, fs.queue(s).size)
        assertTrue("un'altra chat non lo prende", fs.queue(Filmati.session("blog")).isEmpty())
        fs.next(s, uri); assertNull(fs.waiting)
    }

    @Test fun aCancelledShotLeavesNothing() = isolated {
        val fs = films(); val s = Filmati.session("storefront")
        size = -1; fs.shoot(s, uri); fs.landed(); assertTrue(fs.queue(s).isEmpty())
        size = 0; fs.shoot(s, uri); fs.landed(); assertTrue(fs.queue(s).isEmpty())
        size = 5; fs.shoot(s, uri); fs.shotDone(); fs.landed(); assertTrue(fs.queue(s).isEmpty())
    }

    @Test fun aFilmOfACardDoesNotOpenAChat() = isolated {
        val fs = films(); fs.add(Filmati.card("Il titolo"), listOf(uri), FilmFrom.GALLERY)
        assertNull(fs.waiting); assertEquals(1, fs.queue(Filmati.card("Il titolo")).size)
    }

    @Test fun theNetworkDropsAndRetryWorks() = isolated {
        up = { throw java.io.IOException("offline") }
        val fs = films(); val f = fs.open(uri)
        assertEquals(Filmati.Phase.FAILED to "offline", f.phase to f.why); assertFalse(f.ready)
        up = { "k2" }; fs.retry(f)
        assertEquals(Filmati.Phase.WORDS, f.phase); assertEquals(2, ups.size)
    }

    @Test fun itIsSentWhileThePcReadsAndWhenItCannot() = isolated {
        val wait = CompletableDeferred<FilmWords?>(); read = { wait.await() }
        val fs = films(); val f = fs.open(uri)
        assertEquals(Filmati.Phase.READING, f.phase); assertTrue(f.ready)
        fs.choose(f); assertNull("le legge il PC da solo", fs.chosen(uri)!!.words); assertEquals("k1", fs.chosen(uri)!!.id)
        read = { error("no answer") }
        val g = films().open(uri); assertEquals(Filmati.Phase.UNREAD, g.phase); assertTrue(g.ready)
        read = { FilmWords(3.0, false) }
        assertEquals(Filmati.Phase.SILENT, films().open(uri).phase)
    }

    @Test fun closedWithoutSendingItIsForgotten() = isolated {
        val fs = films(); val f = fs.open(uri); fs.drop(uri)
        assertNull(fs.chosen(uri)); assertNotSame(f, fs.open(uri))
    }
}
