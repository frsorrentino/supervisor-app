package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.snapshots.Snapshot
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.mobile.ui.LavoriHost
import it.pixelbox.cmwatch.rules.Thumbs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.*
import org.junit.Test

/** Quando il telefono legge i lavori di una sessione (app-lavori-per-aree-27-12): una volta per `works_rev`, mai a ogni stato. */
class LavoriHostTest {
    /**
     * Ogni prova in uno snapshot suo, buttato alla fine, come HomeFoldsTest: gli stati di LavoriHost scritti nello snapshot globale della
     * JVM fermavano gli effetti nelle prove di Paparazzi delle classi dopo, e la memoria finiva (164 rosse in CI il 27/12).
     */
    private fun isolated(body: () -> Unit) {
        val s = Snapshot.takeMutableSnapshot()
        try { s.enter(body) } finally { s.dispose() }
    }
    private val host by lazy { LavoriHost(CoroutineScope(Dispatchers.Unconfined)) }
    private fun page(id: String) = ContractJson.json.encodeToString(WorksPage.serializer(), WorksPage(session = "s", works = listOf(Work(id))))
    private fun files(next: Long?, vararg ids: String) = ContractJson.json.encodeToString(ResultsPage.serializer(), ResultsPage(ids.map { ResultGroup(it, session = "s", items = listOf(ResultItem(it))) }, more = next != null, next = next))

    @Test fun `una lettura per rev, e una nuova quando cambia`() = isolated {
        var reads = 0
        host.readWorks = { reads++; page("w$reads") }
        repeat(3) { host.load("s", "a") }
        assertEquals(1, reads)
        host.load("s", "b")
        assertEquals("w2", host.page("s")?.works?.single()?.id)
    }

    @Test fun `la rev cambiata durante la lettura fa leggere ancora`() = isolated {
        val first = CompletableDeferred<String?>()
        var reads = 0
        host.readWorks = { if (reads++ == 0) first.await() else page("nuovo") }
        host.load("s", "a"); host.load("s", "b")
        assertEquals("due letture insieme", 1, reads)
        first.complete(page("vecchio"))
        assertEquals(2, reads)
        assertEquals("nuovo", host.page("s")?.works?.single()?.id)
    }

    @Test fun `un rifiuto lo dice, Riprova rilegge, e una pagina già letta resta`() = isolated {
        host.readWorks = { null }
        host.load("s", "a"); assertTrue(host.failed("s"))
        host.readWorks = { page("w") }
        host.retry("s", "a"); assertFalse(host.failed("s"))
        host.readWorks = { null }
        host.load("s", "b")
        assertFalse(host.failed("s")); assertEquals("w", host.page("s")?.works?.single()?.id)
    }

    @Test fun `i file più vecchi si aggiungono, e uno fuori pagina si chiede da solo`() = isolated {
        val asked = mutableListOf<String>()
        host.readFiles = { a -> asked += a; when { "before" in a -> files(null, "c"); a.startsWith("id=") -> files(null, a.removePrefix("id=")); else -> files(7, "a", "b") } }
        val opened = mutableListOf<String>()
        host.go = { g -> opened += (g as LavoriHost.Go.File).item.id }
        host.loadFiles("s"); host.file("s", "z"); host.moreFiles("s"); host.file("s", "c")
        assertEquals(listOf("session=s", "id=z", "session=s&before=7"), asked)
        assertEquals(listOf("a", "b", "c"), host.files("s")?.groups?.map { it.title })
        assertEquals(listOf("z", "c"), opened)
        assertEquals(false, host.files("s")?.more)
    }

    private fun thumb(kind: String) = ContractJson.json.encodeToString(ThumbPreview.serializer(), ThumbPreview("f", kind = kind, data = if (kind == "image") "/9j/" else null))

    /** app-lavori-immagini-27-12: due caselle dello stesso file fanno una lettura sola; una miniatura arrivata resta. */
    @Test fun `una miniatura si chiede una volta e resta`() = isolated {
        val first = CompletableDeferred<String?>()
        val asked = mutableListOf<String>()
        host.readThumb = { asked += it; first.await() }
        host.loadThumb("f"); host.loadThumb("f")
        assertEquals(Thumbs.Shown.Icon, host.thumb("f"))
        first.complete(thumb("image"))
        host.loadThumb("f")
        assertEquals(listOf("f"), asked)
        assertTrue(host.thumb("f") is Thumbs.Shown.Image)
    }

    @Test fun `una miniatura che il PC non ha ancora si richiede alla prossima apertura`() = isolated {
        val answers = ArrayDeque(listOf(null, thumb("none"), thumb("image")))
        host.readThumb = { answers.removeFirst() }
        repeat(2) { host.loadThumb("f"); assertEquals(Thumbs.Shown.Icon, host.thumb("f")) }
        host.loadThumb("f")
        assertTrue(host.thumb("f") is Thumbs.Shown.Image)
        host.source(true, null)
        assertEquals("un altro PC", Thumbs.Shown.Icon, host.thumb("f"))
    }

    @Test fun `la demo e il PC vero non si mescolano`() = isolated {
        host.source(false, "pc")
        host.readWorks = { page("vero") }
        host.load("s", "a")
        host.source(false, "pc"); assertNotNull(host.page("s"))
        host.source(true, "pc"); assertNull(host.page("s"))
    }

    /** app-lavori-aspetto-27-12: la copertina di un'area prova un file dopo l'altro e si ferma alla prima immagine. */
    @Test fun `la copertina passa al file dopo se il primo non ha immagine`() = isolated {
        val asked = mutableListOf<String>()
        host.readThumb = { asked += it; if (it == "a") thumb("none") else thumb("image") }
        host.loadFirst(listOf("a", "b", "c"))
        assertEquals(listOf("a", "b"), asked)
        assertEquals("b", host.firstShown(listOf("a", "b", "c")))
        host.loadFirst(listOf("a", "b", "c"))
        assertEquals("già trovata, non si richiede", listOf("a", "b"), asked)
    }

    /** La grande si chiede con `<id>:cover`; un PC che non la conosce rifiuta: resta la piccola e non si richiede. */
    @Test fun `la copertina grande, e la piccola se il PC la rifiuta`() = isolated {
        val asked = mutableListOf<String>()
        host.readThumb = { asked += it; if (it == "no:cover") null else thumb("image") }
        listOf("si", "no").forEach { host.loadThumb(it) }
        repeat(2) { host.loadCover("si"); host.loadCover("no") }
        assertEquals(listOf("si", "no", "si:cover", "no:cover"), asked)
        assertTrue(host.cover("si") is Thumbs.Shown.Image)
        assertNull(host.cover("no"))
        assertTrue(host.thumb("no") is Thumbs.Shown.Image)
    }

    /** app-lavori-insieme-28-12: la vista d'insieme, una lettura per `works_all_rev`; il PC cambiato la butta. */
    @Test fun `la vista d'insieme si legge una volta per rev`() = isolated {
        var reads = 0
        host.readAll = { reads++; ContractJson.json.encodeToString(WorksAll.serializer(), WorksAll(at = reads.toLong())) }
        host.sync(false, "pc", listOf("works", "works_all")); assertTrue(host.allOn)
        repeat(3) { host.loadAll("a") }
        assertEquals(1, reads)
        host.loadAll("b")
        assertEquals(2L, host.all()?.at)
        host.readAll = { null }; host.loadAll("c")
        assertFalse("una pagina già letta resta", host.allFailed()); assertEquals(2L, host.all()?.at)
        host.sub = LavoriHost.Sub.Days
        host.sync(false, "altro", listOf("works")); assertNull(host.all()); assertNull(host.sub); assertFalse(host.allOn)
        host.loadAll("a"); assertTrue(host.allFailed())
    }
}
