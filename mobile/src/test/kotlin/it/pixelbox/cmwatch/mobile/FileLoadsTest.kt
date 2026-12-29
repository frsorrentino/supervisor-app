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

    // app-firebase-leggero-28-12: un PNG si guarda nella copia WebP senza perdita; quello che esce dall'app è l'originale.
    private val png = TranscriptFile("/w/shot.png", "image/png", 9)
    private val pngKey = FileCache.key(png, "a1.0")
    private val wants = mutableListOf<FileLoads.Want>()
    private fun pc(dir: File = tmp.root, converts: Boolean = true, bytes: (Boolean) -> String = { if (it) "webp" else "originale" }) =
        FileLoads(CoroutineScope(Dispatchers.Unconfined), dir, EmptyCoroutineContext) { _, _, w, _ ->
            wants += w
            val light = w.webp && converts
            Repo.Opened.Ok(FileBlob(if (light) "image/webp" else "image/png", bytes(light).toByteArray(), if (light) it.pixelbox.cmwatch.contract.FileOriginal("image/png", 9) else null))
        }
    private fun text(g: FileLoads.Got) = (g as FileLoads.Got.Here).file.readText()

    @Test fun anImageIsSeenLightAndLeavesTheAppAsItWas() = isolated {
        val app = pc()
        assertEquals("webp", text(runBlocking { app.get("s", pngKey, png).await() }))
        assertNull("la copia leggera non è l'originale", app.original(pngKey))
        val out = runBlocking { app.get("s", pngKey, png, original = true).await() }
        assertEquals("originale", text(out)); assertTrue((out as FileLoads.Got.Here).file.name.endsWith("shot.png"))
        assertEquals("originale", app.original(pngKey)?.readText())
        // Arrivato l'originale vale per tutti: niente altre richieste.
        assertEquals("originale", text(runBlocking { app.get("s", pngKey, png).await() }))
        assertEquals(listOf(true, false), wants.map { it.webp })
        // Riaperta l'app, le due copie si ritrovano sul disco.
        assertEquals("originale", text(runBlocking { pc().get("s", pngKey, png, original = true).await() })); assertEquals(2, wants.size)
    }

    @Test fun anImageThePcCouldNotLightenIsAlreadyTheOriginal() = isolated {
        val app = pc(converts = false)
        runBlocking { app.get("s", pngKey, png).await() }
        assertEquals("originale", app.original(pngKey)?.readText())
        runBlocking { app.get("s", pngKey, png, original = true).await() }
        assertEquals(1, wants.size)
    }

    @Test fun onlyAPngIsAskedLighter() = isolated {
        val app = pc(converts = false)
        val jpg = TranscriptFile("/w/foto.jpg", "image/jpeg", 9)
        runBlocking { app.get("s", FileCache.key(jpg, "a"), jpg).await() }
        assertEquals(listOf(false), wants.map { it.webp })
    }

    @Test fun theSameBytesUnderAnotherKeyAreFoundByTheirHash() = isolated {
        val app = pc(); runBlocking { app.get("s", pngKey, png, original = true).await() }
        val sha = java.security.MessageDigest.getInstance("SHA-256").digest("originale".toByteArray()).joinToString("") { "%02x".format(it) }
        assertEquals("originale", app.have(sha)?.let { String(it) })
        assertNull(app.have("0".repeat(64)))
        // Un file cambiato sul disco non passa per quello di prima.
        app.original(pngKey)!!.writeText("altro")
        assertNull(app.have(sha))
    }

    @Test fun leavingTheComputerTakesItsFilesAway() = isolated {
        val app = pc(); runBlocking { app.get("s", pngKey, png).await() }
        app.clear()
        assertNull(app.here(pngKey)); assertEquals(emptyList<String>(), tmp.root.listFiles().orEmpty().map { it.name })
    }

    @Test fun aLightCopyLandingLateDoesNotReplaceTheOriginal() = isolated {
        val late = CompletableDeferred<Unit>()
        val app = FileLoads(CoroutineScope(Dispatchers.Unconfined), tmp.root, EmptyCoroutineContext) { _, _, w, _ ->
            if (w.webp) { late.await(); Repo.Opened.Ok(FileBlob("image/webp", "webp".toByteArray(), it.pixelbox.cmwatch.contract.FileOriginal("image/png", 9))) }
            else Repo.Opened.Ok(FileBlob("image/png", "originale".toByteArray()))
        }
        val seen = app.get("s", pngKey, png)
        runBlocking { app.get("s", pngKey, png, original = true).await() }
        assertTrue("la leggera è ancora in arrivo", pngKey in app.loading)
        late.complete(Unit); runBlocking { seen.await() }
        assertFalse(pngKey in app.loading)
        assertEquals("originale", app.original(pngKey)?.readText())
    }

    @Test fun leavingTheComputerStopsWhatIsStillArriving() = isolated {
        val pc = CompletableDeferred<Repo.Opened>()
        answer = { pc.await() }
        val app = loads(); val coming = app.get("s", key, f)
        app.clear(); pc.complete(Repo.Opened.Ok(FileBlob("text/html", "ciao".toByteArray())))
        assertTrue(coming.isCancelled); assertNull(app.here(key)); assertFalse(key in app.loading)
        assertEquals(0, tmp.root.listFiles().orEmpty().size)
    }
}
