package it.pixelbox.cmwatch.mobile

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import it.pixelbox.cmwatch.contract.FilmWord
import it.pixelbox.cmwatch.contract.FilmWords
import it.pixelbox.cmwatch.mobile.ui.FilmFrom
import it.pixelbox.cmwatch.rules.Filmato
import it.pixelbox.cmwatch.transport.TransportException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * app-filma-28-12: i filmati scelti e non ancora mandati, uno stato per ognuno. Vive nell'app e non nella schermata: ruotando il telefono il
 * caricamento continua e le parole corrette restano. Il filmato sale appena scelto ([upload]), poi il PC ne legge le parole ([read]).
 */
class Filmati(
    private val scope: CoroutineScope,
    /** Il PC sa leggere le parole: altrimenti un filmato si allega come un file qualunque. */
    val on: () -> Boolean,
    val limit: () -> Long,
    private val size: (Uri) -> Long,
    private val upload: suspend (Uri) -> String,
    private val read: suspend (String) -> FilmWords?,
    private val now: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    enum class Phase { TOO_BIG, UPLOADING, FAILED, READING, WORDS, SILENT, UNREAD }
    /** Una frase mostrata: [k] la riconosce mentre si toglie o si corregge. */
    data class Line(val k: Int, val from: Double, val to: Double, val text: String)

    class Film(val uri: Uri, size: Long) {
        /** -1 finché il sistema non lo dice: allora lo si sa leggendo. */
        var size by mutableStateOf(size)
            internal set
        var phase by mutableStateOf(Phase.UPLOADING)
        var why by mutableStateOf("")
        var duration by mutableStateOf<Double?>(null)
        var editing by mutableStateOf(false)
        val lines = mutableStateListOf<Line>()
        internal var id: String? = null
        internal var at = 0L
        internal var job: Job? = null
        /** Si manda appena il filmato è sul PC, anche mentre legge o se non ci riesce. */
        val ready: Boolean get() = phase == Phase.READING || phase == Phase.WORDS || phase == Phase.SILENT || phase == Phase.UNREAD
    }

    private val films = mutableStateMapOf<Uri, Film>()
    /** Un filmato in attesa del suo foglio, e da dove arriva. */
    internal data class Queued(val uri: Uri, val from: FilmFrom)
    private val queues = mutableStateMapOf<String, List<Queued>>()
    private var shooting: Pair<String, Uri>? = null

    /** I filmati da far rileggere nel campo [key] ([session] o [card]), uno alla volta. */
    internal fun queue(key: String): List<Queued> = queues[key].orEmpty()
    internal fun add(key: String, uris: List<Uri>, from: FilmFrom) { if (uris.isNotEmpty()) queues[key] = (queue(key) + uris.map { Queued(it, from) }).distinctBy { it.uri } }
    internal fun next(key: String, uri: Uri) { queue(key).filter { it.uri != uri }.let { if (it.isEmpty()) queues.remove(key) else queues[key] = it } }

    /**
     * La fotocamera si apre dal campo [key]. Chi filma gira spesso il telefono: al ritorno lo schermo è largo, il campo non c'è più e la
     * risposta della fotocamera non arriva a nessuno. [landed], a ogni ritorno nell'app, guarda se il filmato c'è e lo mette in fila.
     */
    internal fun shoot(key: String, uri: Uri) { shooting = key to uri }
    internal fun shotDone() { shooting = null }
    internal fun landed() { shooting?.let { (key, uri) -> if (size(uri) > 0) add(key, listOf(uri), FilmFrom.CAMERA) }; shooting = null }

    /** La sessione che ha un filmato da rileggere: la sua chat si riapre se lo schermo è cambiato intanto. */
    val waiting: String? get() = queues.keys.firstOrNull { it.startsWith(SESSION) }?.removePrefix(SESSION)

    private val chosen = java.util.concurrent.ConcurrentHashMap<Uri, Filmato.Ready>()

    fun open(uri: Uri): Film = films[uri] ?: Film(uri, size(uri)).also { f ->
        films[uri] = f
        if (f.size > limit()) f.phase = Phase.TOO_BIG else start(f)
    }

    fun retry(f: Film) { if (f.phase == Phase.FAILED) start(f) }

    private fun start(f: Film) {
        f.phase = Phase.UPLOADING
        f.job = scope.launch {
            val id = try { upload(f.uri) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: TransportException.TooLarge) {
                f.size = e.size.toLong(); f.phase = Phase.TOO_BIG
                return@launch
            } catch (e: Exception) {
                f.why = e.message ?: e.javaClass.simpleName; f.phase = Phase.FAILED
                return@launch
            }
            f.id = id; f.at = now()
            f.phase = Phase.READING
            val l = try { read(id) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
            l?.words?.forEachIndexed { k, w -> f.lines += Line(k, w.from, w.to, w.text) }
            l?.duration?.let { f.duration = it }
            f.phase = when (Filmato.heard(l)) { Filmato.Heard.WORDS -> Phase.WORDS; Filmato.Heard.SILENT -> Phase.SILENT; Filmato.Heard.UNREAD -> Phase.UNREAD }
        }
    }

    /** «Manda» o «Allega»: da qui l'invio usa il filmato già salito e le parole rilette. */
    fun choose(f: Film) {
        val id = f.id ?: return
        val words = if (f.phase == Phase.WORDS) Filmato.clean(f.lines.map { FilmWord(it.from, it.to, it.text) }) else null
        chosen[f.uri] = Filmato.Ready(id, words, read = f.phase == Phase.WORDS || f.phase == Phase.SILENT, at = f.at)
        films.remove(f.uri)
    }

    /** Chiuso senza mandare: il caricamento si ferma. */
    fun drop(uri: Uri) { films.remove(uri)?.job?.cancel(); chosen.remove(uri) }

    /** Il filmato scelto; [id] null se sul PC è scaduto e va caricato di nuovo: le parole rilette valgono lo stesso. */
    class Chosen(val id: String?, val words: List<FilmWord>?)
    fun chosen(uri: Uri): Chosen? = chosen[uri]?.let { r -> Chosen(r.id.takeIf { Filmato.fresh(r.read, r.at, now()) }, r.words) }

    companion object {
        private const val SESSION = "s:"
        fun session(name: String) = SESSION + name
        fun card(title: String) = "c:$title"
    }
}
