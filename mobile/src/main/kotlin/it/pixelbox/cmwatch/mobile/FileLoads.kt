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
    private val ask: suspend (session: String?, path: String, want: Want, onProgress: (Float) -> Unit) -> Repo.Opened,
) {
    /** Chiave → file sul telefono. */
    val local = mutableStateMapOf<String, String>()
    val loading = mutableStateListOf<String>()
    /** Quanto è arrivato (0-1), da quando arrivano i pezzi. */
    val progress = mutableStateMapOf<String, Float>()
    /** I file che il PC dice spariti (app-file-mancante-24-11): non si richiedono. */
    val gone = mutableStateListOf<String>()
    private val flying = HashMap<String, Deferred<Got>>()

    /**
     * Come si chiede: [fit] la versione ridotta scelta dalla persona, [webp] una PNG in WebP senza perdita, da guardare (contratto 1.195,
     * app-firebase-leggero-28-12); [have] i byte di un file già qui, dal suo sha256.
     */
    class Want(val fit: Boolean, val webp: Boolean, val have: (String) -> ByteArray?)

    sealed interface Got {
        /** [reducedFrom]: i byte dell'originale, se è la versione ridotta. */
        class Here(val file: File, val mime: String?, val reducedFrom: Long? = null) : Got
        class No(val why: Repo.Opened) : Got
    }

    /** Il file già qui; una copia tolta dal sistema non conta. */
    fun here(key: String): File? = local[key]?.let(::File)?.takeIf { it.isFile }

    /** Il file com'è sul PC, se è già qui: quello che esce dall'app. La copia leggera non conta. */
    fun original(key: String): File? = here(key)?.takeIf { !it.name.endsWith(LIGHT) }

    /**
     * Il file: già qui, in arrivo, sul disco o chiesto al PC. [fit]: la versione ridotta, dopo un rifiuto che la offre. [original]: per aprirlo
     * altrove, salvarlo, copiarlo o condividerlo; senza, di una PNG basta la copia leggera.
     */
    fun get(session: String?, key: String, f: TranscriptFile, fit: Boolean = false, original: Boolean = false): Deferred<Got> = synchronized(flying) {
        val flight = if (original) "$key\u0000originale" else key
        flying[flight]?.let { return it }
        if (!fit) (if (original) original(key) else here(key))?.let { return CompletableDeferred(Got.Here(it, if (it.name.endsWith(LIGHT)) "image/webp" else f.mime)) }
        loading.add(key)
        val job = scope.async(start = CoroutineStart.LAZY) {
            try { fetch(session, key, f, fit, original) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { Got.No(Repo.Opened.Failed) }
            // Solo adesso, col file al suo posto: tolto prima, chi guardava mentre si scriveva sul disco lo richiedeva.
            finally { synchronized(flying) { flying.remove(flight) }; loading.remove(key); progress.remove(key) }
        }
        flying[flight] = job
        job.start()
        job
    }

    private suspend fun fetch(session: String?, key: String, f: TranscriptFile, fit: Boolean, original: Boolean): Got {
        val kept = File(dir, FileCache.name(key, f.path))
        val light = File(dir, kept.nameWithoutExtension + LIGHT)
        if (!fit) withContext(io) { listOfNotNull(kept, light.takeIf { !original }).firstOrNull { it.isFile }?.also { it.setLastModified(System.currentTimeMillis()) } }?.let { found ->
            put(key, found)
            return Got.Here(found, if (found == light) "image/webp" else f.mime)
        }
        val r = ask(session, f.path, Want(fit, webp = !fit && !original && f.path.endsWith(".png", ignoreCase = true), have = ::have)) { p -> progress[key] = p }
        if (r !is Repo.Opened.Ok) {
            if (r is Repo.Opened.Refused && FileRefusal.gone(r.reason) && key !in gone) gone.add(key)
            return Got.No(r)
        }
        // La ridotta sta accanto all'originale, che non c'è (app-file-originali-ricevuti-02-12).
        val out = if (fit) File(dir, kept.nameWithoutExtension + "-ridotta.jpg") else if (r.file.original != null) light else kept
        val inUse = local.values.map { p -> File(p).name }.toSet() + out.name
        withContext(io) {
            dir.mkdirs()
            // Scritto a parte e poi rinominato: un'app chiusa a metà non lascia un video troncato col nome buono.
            val part = File(dir, out.name + ".part")
            part.writeBytes(r.file.bytes)
            if (!part.renameTo(out)) { part.copyTo(out, overwrite = true); part.delete() }
            index.mkdirs(); File(index, sha(r.file.bytes)).writeText(out.name)
            val all = dir.listFiles().orEmpty().filter { x -> x.isFile }.map { x -> FileCache.Entry(x.name, x.length(), x.lastModified()) }
            // app-condividi-subito-30-11: con l'ora escono anche i file non usati da tre giorni (quelli arrivati da soli).
            FileCache.evict(all, keep = inUse, now = System.currentTimeMillis()).forEach { x -> File(dir, x).delete() }
            index.listFiles().orEmpty().forEach { x -> if (!File(dir, x.readText()).isFile) x.delete() }
        }
        put(key, out)
        return Got.Here(out, r.file.mime, r.reducedFrom)
    }

    /** Una copia leggera arrivata dopo l'originale non prende il suo posto: chi sta per condividerlo non lo troverebbe più. */
    private fun put(key: String, file: File) { if (!file.name.endsWith(LIGHT) || original(key) == null) local[key] = file.path }

    /** sha256 → nome del file in [dir]: lo stesso file chiesto con un'altra chiave non si riscarica. */
    private val index = File(dir, ".sha")
    private fun sha(b: ByteArray) = java.security.MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    /** I byte del file con questa impronta, se è già qui e non è cambiato. */
    fun have(sha: String): ByteArray? = runCatching {
        File(index, sha).takeIf { it.isFile }?.let { File(dir, it.readText()) }?.takeIf { it.isFile }?.readBytes()?.takeIf { sha(it) == sha }
    }.getOrNull()

    /** Via i file di un computer da cui ci si è staccati, anche quelli in arrivo. */
    fun clear() {
        synchronized(flying) { flying.values.toList().also { flying.clear() } }.forEach { it.cancel() }
        local.clear(); gone.clear()
        dir.listFiles().orEmpty().forEach { it.deleteRecursively() }
    }

    private companion object {
        /** La fine del nome di una copia leggera, accanto al posto dell'originale. */
        const val LIGHT = "-leggera.webp"
    }
}
