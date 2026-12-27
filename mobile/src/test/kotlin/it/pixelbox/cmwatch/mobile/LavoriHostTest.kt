package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.snapshots.Snapshot
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.mobile.ui.LavoriHost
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

    @Test fun `la demo e il PC vero non si mescolano`() = isolated {
        host.source(false, "pc")
        host.readWorks = { page("vero") }
        host.load("s", "a")
        host.source(false, "pc"); assertNotNull(host.page("s"))
        host.source(true, "pc"); assertNull(host.page("s"))
    }
}
