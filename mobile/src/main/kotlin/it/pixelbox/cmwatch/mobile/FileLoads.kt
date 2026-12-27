package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import it.pixelbox.cmwatch.contract.TranscriptFile
import it.pixelbox.cmwatch.data.Repo
import it.pixelbox.cmwatch.rules.FileCache
import it.pixelbox.cmwatch.rules.FileRefusal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.CoroutineContext

/**
 * I file chiesti al PC, uno scaricamento per file (app-file-una-volta-sola-27-12). Vive con l'app, nello [scope] dell'app: una schermata che
 * si chiude o si rifà mentre un file arriva ritrova lo stesso scaricamento e il suo avanzamento. Prima l'elenco stava nella schermata, e una
 * pagina da 23 MB è scesa tre volte in 40 secondi. Le chiavi sono quelle di [FileCache], le stesse per chat, schede e Risultati.
 */
class FileLoads(
    private val scope: CoroutineScope,
    private val dir: File,
    private val io: CoroutineContext = Dispatchers.IO,
    private val ask: suspend (session: String?, path: String, fit: Boolean, onProgress: (Float) -> Unit) -> Repo.Opened,
) {
    /** Chiave → file sul telefono. */
    val local = mutableStateMapOf<String, String>()
    val loading = mutableStateListOf<String>()
    /** Quanto è arrivato (0-1), da quando arrivano i pezzi. */
    val progress = mutableStateMapOf<String, Float>()
    /** I file che il PC dice spariti (app-file-mancante-24-11): non si richiedono. */
    val gone = mutableStateListOf<String>()
    private val flying = HashMap<String, Deferred<Got>>()

    sealed interface Got {
        /** [reducedFrom]: i byte dell'originale, se è la versione ridotta. */
        class Here(val file: File, val mime: String?, val reducedFrom: Long? = null) : Got
        class No(val why: Repo.Opened) : Got
    }

    /** Il file già qui; una copia tolta dal sistema non conta. */
    fun here(key: String): File? = local[key]?.let(::File)?.takeIf { it.isFile }

    /** Il file: già qui, in arrivo, sul disco o chiesto al PC. [fit]: la versione ridotta, dopo un rifiuto che la offre. */
    fun get(session: String?, key: String, f: TranscriptFile, fit: Boolean = false): Deferred<Got> = synchronized(flying) {
        flying[key]?.let { return it }
        if (!fit) here(key)?.let { return CompletableDeferred(Got.Here(it, f.mime)) }
        loading.add(key)
        val job = scope.async(start = CoroutineStart.LAZY) {
            try { fetch(session, key, f, fit) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { Got.No(Repo.Opened.Failed) }
            // Solo adesso, col file al suo posto: tolto prima, chi guardava mentre si scriveva sul disco lo richiedeva.
            finally { synchronized(flying) { flying.remove(key) }; loading.remove(key); progress.remove(key) }
        }
        flying[key] = job
        job.start()
        job
    }

    private suspend fun fetch(session: String?, key: String, f: TranscriptFile, fit: Boolean): Got {
        val kept = File(dir, FileCache.name(key, f.path))
        if (!fit && withContext(io) { kept.isFile.also { found -> if (found) kept.setLastModified(System.currentTimeMillis()) } }) {
            local[key] = kept.path
            return Got.Here(kept, f.mime)
        }
        val r = ask(session, f.path, fit) { p -> progress[key] = p }
        if (r !is Repo.Opened.Ok) {
            if (r is Repo.Opened.Refused && FileRefusal.gone(r.reason) && key !in gone) gone.add(key)
            return Got.No(r)
        }
        // La ridotta sta accanto all'originale, che non c'è (app-file-originali-ricevuti-02-12).
        val out = if (fit) File(dir, kept.nameWithoutExtension + "-ridotta.jpg") else kept
        val inUse = local.values.map { p -> File(p).name }.toSet() + out.name
        withContext(io) {
            dir.mkdirs()
            // Scritto a parte e poi rinominato: un'app chiusa a metà non lascia un video troncato col nome buono.
            val part = File(dir, out.name + ".part")
            part.writeBytes(r.file.bytes)
            if (!part.renameTo(out)) { part.copyTo(out, overwrite = true); part.delete() }
            val all = dir.listFiles().orEmpty().map { x -> FileCache.Entry(x.name, x.length(), x.lastModified()) }
            // app-condividi-subito-30-11: con l'ora escono anche i file non usati da tre giorni (quelli arrivati da soli).
            FileCache.evict(all, keep = inUse, now = System.currentTimeMillis()).forEach { x -> File(dir, x).delete() }
        }
        local[key] = out.path
        return Got.Here(out, r.file.mime, r.reducedFrom)
    }
}
