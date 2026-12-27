package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.snapshots.Snapshot
import it.pixelbox.cmwatch.contract.TranscriptFile
import it.pixelbox.cmwatch.data.Repo
import it.pixelbox.cmwatch.rules.FileCache
import it.pixelbox.cmwatch.transport.FileBlob
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Un file si chiede al PC una volta (app-file-una-volta-sola-27-12): il 27/12 una pagina da 23 MB è scesa tre volte in 40 secondi, perché
 * l'elenco dei file in arrivo stava nella schermata. Ogni prova in uno snapshot suo, buttato alla fine, come HomeFoldsTest.
 */
class FileLoadsTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun isolated(body: () -> Unit) {
        val s = Snapshot.takeMutableSnapshot()
        try { s.enter(body) } finally { s.dispose() }
    }

    private val f = TranscriptFile("/w/promo.html", "text/html", 4)
    private val key = FileCache.key(f, "a1.0")
    private val asked = mutableListOf<String?>()
    private var answer: suspend ((Float) -> Unit) -> Repo.Opened = { Repo.Opened.Ok(FileBlob("text/html", "ciao".toByteArray())) }
    private fun loads(dir: File = tmp.root) =
        FileLoads(CoroutineScope(Dispatchers.Unconfined), dir, EmptyCoroutineContext) { session, _, _, onProgress -> asked += session; answer(onProgress) }

    @Test fun leavingAndComingBackKeepsTheSameDownload() = isolated {
        val pc = CompletableDeferred<Repo.Opened>()
        answer = { p -> p(0.4f); pc.await() }
        val app = loads()
        // La prima schermata chiede e si chiude: la sua coroutine muore, lo scaricamento no.
        val screen = CoroutineScope(Dispatchers.Unconfined)
        val first = app.get("s", key, f)
        screen.async { first.await() }
        screen.cancel()
        assertTrue(key in app.loading)
        assertEquals("l'avanzamento riprende da dov'era", 0.4f, app.progress[key])
        val again = app.get("s", key, f)
        assertSame(first, again)
        pc.complete(Repo.Opened.Ok(FileBlob("text/html", "ciao".toByteArray())))
        assertEquals("una richiesta sola al PC", 1, asked.size)
        assertEquals("ciao", (runBlocking { again.await() } as FileLoads.Got.Here).file.readText())
    }

    @Test fun aFileLeavesTheArrivingOnesOnlyWhenItIsInPlace() = isolated {
        val pc = CompletableDeferred<Repo.Opened>()
        answer = { pc.await() }
        var early = false
        val name = key
        lateinit var app: FileLoads
        // Il disco è lento: mentre si scrive il file deve risultare ancora in arrivo, se no chi guarda in quel momento lo richiede.
        val disk = object : kotlinx.coroutines.CoroutineDispatcher() {
            override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) { if (app.local[name] == null && name !in app.loading) early = true; block.run() }
        }
        app = FileLoads(CoroutineScope(Dispatchers.Unconfined), tmp.root, disk) { s, _, _, _ -> asked += s; pc.await() }
        app.get("s", key, f)
        pc.complete(Repo.Opened.Ok(FileBlob("text/html", "ciao".toByteArray())))
        assertFalse(early)
        assertFalse(key in app.loading)
        assertEquals("ciao", File(app.local.getValue(key)).readText())
    }

    @Test fun onDiskFromAnotherTimeIsNotAsked() = isolated {
        runBlocking { loads().get("s", key, f).await() }
        // L'app riaperta: niente in memoria, la copia sul disco basta.
        val got = runBlocking { loads().get(null, key, f).await() }
        assertTrue(got is FileLoads.Got.Here)
        assertEquals(1, asked.size)
    }

    @Test fun aCopyRemovedByTheSystemIsAskedAgain() = isolated {
        val app = loads()
        runBlocking { app.get("s", key, f).await() }
        assertTrue(File(app.local.getValue(key)).delete())
        assertNull(app.here(key))
        runBlocking { app.get("s", key, f).await() }
        assertEquals(2, asked.size)
        assertTrue(app.here(key)!!.isFile)
    }

    @Test fun aFailureIsNotKeptAndAMissingFileIsMarked() = isolated {
        val app = loads()
        answer = { Repo.Opened.Failed }
        assertTrue(runBlocking { app.get("s", key, f).await() } is FileLoads.Got.No)
        assertFalse(key in app.loading); assertFalse(key in app.gone)
        answer = { throw java.io.IOException("disco pieno") }
        assertTrue(runBlocking { app.get("s", key, f).await() } is FileLoads.Got.No)
        answer = { Repo.Opened.Refused("missing or unreadable") }
        runBlocking { app.get("s", key, f).await() }
        assertTrue(key in app.gone)
        assertEquals(3, asked.size)
    }
}
