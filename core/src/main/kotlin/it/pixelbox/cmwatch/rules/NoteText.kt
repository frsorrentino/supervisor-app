package it.pixelbox.cmwatch.rules

import java.net.URLDecoder
import java.text.Normalizer

/**
 * Il testo di una nota (app-note-31-12): Markdown senza intestazione, lo stesso che sta nel file sullo Yoga. Qui come si legge nell'elenco e
 * come si cambia dal foglio, sempre partendo dal testo intero: ciò che il foglio non sa mostrare resta scritto com'è.
 */
object NoteText {
    private val HEADING = Regex("^(\\n*)# (\\S[^\\n]*)(\\n*)")
    private val ITEM = Regex("^[ \\t]*[-*+] .*$")
    private val IMAGE = Regex("^!\\[[^\\]\\n]*]\\(allegati/[0-9a-f]{8}/([^)\\s/]+)\\)[ \\t]*$", RegexOption.MULTILINE)
    private val MARKS = Regex("^\\s*(#{1,6} |[-*+] \\[[ xX]](?: |$)|[-*+] )?")

    private val LINK = Regex("https?://[^\\s<>\"]+")
    private const val LINK_MAX = 2048
    private const val SNIPPET = 60

    // ------------------------------------------------------------------ l'elenco

    private fun lines(text: String) = text.split("\n").filter { it.isNotBlank() && !IMAGE.matches(it) }
    private fun plain(line: String) = line.replaceFirst(MARKS, "").trim()

    /** Il titolo «# …» o la prima riga; vuoto per una nota di sole immagini. */
    fun title(text: String): String = lines(text).firstOrNull()?.let(::plain).orEmpty()

    /** Il resto della nota su una riga sola: le voci di un elenco separate da virgole. */
    fun preview(text: String): String {
        val out = StringBuilder(); var item = false
        for (l in lines(text).drop(1)) {
            val p = plain(l).ifEmpty { continue }
            val now = ITEM.matches(l)
            if (out.isNotEmpty()) out.append(if (item && now) ", " else " ")
            out.append(p); item = now
        }
        return out.toString()
    }

    // ------------------------------------------------------------------ titolo e corpo

    /** Il titolo nel suo campo e il corpo nel suo; [join] ridà il testo com'era, carattere per carattere. */
    data class Sheet(val title: String, val body: String, private val lead: String = "", private val sep: String = "") {
        fun join(): String {
            val t = title.replace('\n', ' ')
            return if (t.isBlank()) lead + body else lead + "# " + t + sep.ifEmpty { if (body.isEmpty()) "" else "\n\n" } + body
        }
    }

    fun split(text: String): Sheet {
        val m = HEADING.find(text) ?: return Sheet("", text)
        val (lead, title, sep) = m.destructured
        return Sheet(title, text.substring(m.range.last + 1), lead, sep)
    }

    // ------------------------------------------------------------------ immagini

    fun images(text: String): List<String> = IMAGE.findAll(text).map { decode(it.groupValues[1]) }.toList()

    internal fun imageOf(line: String): String? = IMAGE.matchEntire(line)?.let { decode(it.groupValues[1]) }

    private fun decode(s: String) = runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)

    // ------------------------------------------------------------------ la seconda nota, la ricerca, il collegamento

    /** Il titolo della seconda nota di un conflitto, come lo scrive il relay: «Caldaia (dal Pixel)». */
    fun copyTitle(text: String, words: String): String {
        val ls = text.split("\n").toMutableList()
        val i = ls.indexOfFirst { it.isNotBlank() }
        if (i >= 0 && ls[i].startsWith("# ")) { ls[i] = "${ls[i].trimEnd()} ($words)"; return ls.joinToString("\n") }
        return "# ${words.replaceFirstChar { it.uppercase() }}\n\n$text"
    }

    /** Una lettera per una lettera, così le posizioni trovate valgono sul testo di partenza. */
    private fun fold(s: String) = String(CharArray(s.length) { i ->
        val c = s[i]
        if (c.code < 128) c.lowercaseChar() else Normalizer.normalize(c.toString(), Normalizer.Form.NFD).first().lowercaseChar()
    })

    private fun words(query: String) = fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** Tutte le parole, in qualunque punto e ordine; maiuscole e accenti non contano. */
    fun matches(text: String, labels: List<String>, query: String): Boolean {
        val hay = fold(text + "\n" + labels.joinToString("\n"))
        return words(query).all { it in hay }
    }

    /** Dove stanno le parole cercate, in ordine e senza sovrapporsi. */
    fun found(text: String, query: String): List<IntRange> {
        val hay = fold(text); val hits = mutableListOf<IntRange>()
        for (w in words(query)) { var i = hay.indexOf(w); while (i >= 0) { hits += i until i + w.length; i = hay.indexOf(w, i + w.length) } }
        return hits.sortedBy { it.first }.fold(mutableListOf()) { acc, r ->
            val l = acc.lastOrNull()
            if (l != null && r.first <= l.last) acc[acc.lastIndex] = l.first..maxOf(l.last, r.last) else acc += r
            acc
        }
    }

    /** L'anteprima di una nota trovata: comincia poco prima della prima parola cercata, se sta più avanti di quello che si vede. */
    fun snippet(text: String, query: String): String {
        val p = preview(text); val at = found(p, query).firstOrNull()?.first ?: return p
        if (at < SNIPPET) return p
        val from = p.lastIndexOf(' ', at - SNIPPET / 3)
        return p.substring(from + 1)
    }

    /**
     * Ciò che arriva da «Condividi»: il titolo se c'è, il testo, e il collegamento per conto suo quando è uno solo. Un indirizzo da solo ha
     * per titolo quello della pagina, o il sito.
     */
    fun shared(subject: String?, text: String?): Pair<String, String?> {
        val body = text.orEmpty().trim(); val links = LINK.findAll(body).map { it.value.trimEnd('.', ',', ')', ';') }.distinct().toList()
        val link = links.singleOrNull()?.takeIf { it.length <= LINK_MAX }
        val title = subject.orEmpty().trim().replace(Regex("\\s+"), " ").takeIf { it.isNotEmpty() && !body.startsWith(it) }
        val words = if (link != null && body == link) "" else body
        return Sheet(title ?: if (words.isEmpty() && link != null) linkName(link).orEmpty() else "", words).join() to link
    }

    /** Come si chiama il collegamento di una nota: il nome del file, o il sito. */
    fun linkName(from: String?): String? {
        val s = from?.trim()?.ifEmpty { null } ?: return null
        val rest = s.substringAfter("://", "").ifEmpty { return s }
        if (s.startsWith("file:")) return decode(rest.trimEnd('/').substringAfterLast('/')).ifEmpty { s }
        return rest.substringBefore('/').substringBefore('?').removePrefix("www.").ifEmpty { s }
    }
}
