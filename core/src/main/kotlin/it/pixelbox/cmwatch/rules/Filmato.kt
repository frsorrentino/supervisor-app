package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.FilmWord
import it.pixelbox.cmwatch.contract.FilmWords
import it.pixelbox.cmwatch.contract.State

/**
 * app-filma-28-12 (contratto 1.194; disegno idea-5, scelto da Franz il 28/12): un filmato allegato si carica subito, il PC ne legge le parole
 * (`film_words`) e la persona le rilegge prima di mandare. Le regole, gemelle di filmato.ts, coi casi di filmato-cases.json.
 */
object Filmato {
    /** Un filmato già sul PC: l'id di /share, le parole rilette (null = le legge il PC da solo), quando è salito. */
    data class Ready(val id: String, val words: List<FilmWord>?, val read: Boolean, val at: Long)
    /** WORDS: ci sono frasi da rileggere; SILENT: nel filmato non si parla; UNREAD: il PC non le ha lette. In ogni caso si manda. */
    enum class Heard { WORDS, SILENT, UNREAD }

    private const val MAX_WORDS = 400
    private const val MAX_CHARS = 600
    private val EXT = Regex("\\.(mp4|m4v|mov|webm|mkv|3gp|avi)$", RegexOption.IGNORE_CASE)

    fun isFilm(mime: String?, name: String?): Boolean =
        mime?.startsWith("video/") == true || ((mime.isNullOrEmpty() || mime == "application/octet-stream") && EXT.containsMatchIn(name.orEmpty()))

    /** Senza l'op (un PC di prima, un ospite) un filmato è un file come gli altri, e le parole le legge comunque il PC se sa farlo. */
    fun on(st: State?): Boolean = on(st?.ops, st?.share?.any == true)
    fun on(ops: List<String>?, any: Boolean): Boolean = any && ops?.contains("film_words") == true

    fun minute(s: Double): String = s.toLong().coerceAtLeast(0).let { "%d:%02d".format(java.util.Locale.ROOT, it / 60, it % 60) }

    fun heard(l: FilmWords?): Heard = if (l == null || l.why != null) Heard.UNREAD else if (l.words.isNotEmpty()) Heard.WORDS else Heard.SILENT

    /** Le frasi come le vuole `report`: niente vuote, al più 400 da 600 caratteri. Tutte tolte = un elenco vuoto, che il PC rispetta. */
    fun clean(ws: List<FilmWord>): List<FilmWord> = ws.map { it.copy(text = it.text.trim().take(MAX_CHARS)) }.filter { it.text.isNotEmpty() }.take(MAX_WORDS)

    /** Il PC tiene 30 minuti un filmato di cui ha letto le parole, 10 uno solo caricato: con un margine, poi si ricarica. */
    fun fresh(read: Boolean, at: Long, now: Long): Boolean = now - at < (if (read) 1500 else 480)

    /** Contratto 1.194: le parole valgono con un filmato solo nel `report` (anche insieme a delle foto); con due il relay le ignora. */
    fun sole(all: List<List<FilmWord>?>): List<FilmWord>? = all.filterNotNull().singleOrNull()
}
