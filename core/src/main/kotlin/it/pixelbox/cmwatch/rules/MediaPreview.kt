package it.pixelbox.cmwatch.rules

/**
 * Quali file della chat si scaricano da soli per l'anteprima (stessa regola di media.ts nella web). Le immagini fino a
 * 10 MB (Franz, 10/10 09:54: «vorrei che nascessero già in anteprima»), i video fino a 25 MB solo su una rete senza
 * contatore, come il Wi-Fi di casa (10/10 15:24). Dal 15/10 22:20 («ogni file allegato mostri già l'anteprima con width
 * 100%») anche i PDF fino a 10 MB, con la prima pagina, e i testi fino a 1 MB, con le prime righe, ma non su una rete a
 * contatore: lì aspettano «Mostra anteprima». Gli altri file hanno una scheda larga, senza scaricare niente.
 */
object MediaPreview {
    const val IMAGE_AUTO_MAX = 10_000_000L
    /** Il tetto dei file a pezzi dal PC (contratto 1.34): oltre, il PC li rifiuta comunque. */
    const val VIDEO_AUTO_MAX = 26_214_400L
    const val PDF_AUTO_MAX = 10_000_000L
    const val TEXT_AUTO_MAX = 1_000_000L
    /** Le righe di un testo nell'anteprima. */
    const val TEXT_LINES = 12

    /** PAGE: HTML e SVG disegnati come pagina in una WebView isolata (Franz, 16/10 11:18); XML resta testo. */
    enum class Kind { IMAGE, VIDEO, PDF, PAGE, TEXT, OTHER }

    private val TEXTUAL = Regex("""/(json|xml|javascript|x-sh|x-yaml|yaml|toml)$|\+(xml|json)$""")
    private val PAGE_EXT = Regex("""\.(html?|xhtml|svg)$""", RegexOption.IGNORE_CASE)
    private val TEXT_EXT = Regex("""\.(md|markdown|txt|log|csv|tsv|json|ya?ml|toml|ini|sh|py|ts|js|mjs|kt|kts|java|go|rs|rb|svelte|css|scss|sql|xml|env)$""", RegexOption.IGNORE_CASE)

    fun kind(mime: String?, path: String = ""): Kind {
        val m = mime?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        return when {
            m == "text/html" || m == "application/xhtml+xml" || m == "image/svg+xml" -> Kind.PAGE
            (m.isEmpty() || m == "application/octet-stream") && PAGE_EXT.containsMatchIn(path) -> Kind.PAGE
            m.startsWith("image/") -> Kind.IMAGE
            m.startsWith("video/") -> Kind.VIDEO
            m == "application/pdf" || (m.isEmpty() && path.endsWith(".pdf", ignoreCase = true)) -> Kind.PDF
            m.startsWith("text/") || TEXTUAL.containsMatchIn(m) -> Kind.TEXT
            (m.isEmpty() || m == "application/octet-stream") && TEXT_EXT.containsMatchIn(path) -> Kind.TEXT
            else -> Kind.OTHER
        }
    }

    fun auto(mime: String?, size: Long?, unmetered: Boolean, path: String = ""): Boolean = when (kind(mime, path)) {
        Kind.IMAGE -> (size ?: 0L) <= IMAGE_AUTO_MAX
        Kind.VIDEO -> unmetered && size != null && size <= VIDEO_AUTO_MAX
        Kind.PDF -> unmetered && (size ?: 0L) <= PDF_AUTO_MAX
        Kind.TEXT, Kind.PAGE -> unmetered && (size ?: 0L) <= TEXT_AUTO_MAX
        Kind.OTHER -> false
    }

    /**
     * app-condividi-subito-30-11 (Franz 30/11 22:48: «il condividi deve funzionare immediatamente, adesso bisogna attendere il download»):
     * su una rete senza contatore ogni file arriva da solo appena il suo messaggio è a schermo, fino al tetto del PC, anche quelli senza
     * anteprima (un .docx): così condividi, apri e salva partono subito. Su una rete a contatore valgono le anteprime di prima ([auto]).
     */
    fun prefetch(mime: String?, size: Long?, unmetered: Boolean, path: String = ""): Boolean =
        auto(mime, size, unmetered, path) || (unmetered && size != null && size <= VIDEO_AUTO_MAX)

    /** Il tasto «Mostra anteprima»: dove un'anteprima c'è ma non è arrivata da sola. */
    fun canPreview(mime: String?, path: String = ""): Boolean = kind(mime, path) != Kind.OTHER

    /** Franz 24/10 00:40 (anteprime in app): il riquadro di un HTML allegato è alto il 60% dello schermo, fra 360 e 720 dp. */
    fun pageHeight(screenDp: Int): Int = (screenDp * 0.6).toInt().coerceIn(360, 720)

    fun isVideo(mime: String?): Boolean = mime?.startsWith("video/") == true

    /**
     * app-documenti-espandi-12-12 (Franz 12/12 07:50: «non ho modo di leggerlo tutto»): come si legge intero, nell'app, un testo della
     * chat. MARKDOWN = reso coi titoli, gli elenchi, le tabelle e il codice; PLAIN = a caratteri fissi; null = non è un testo.
     */
    enum class TextView { MARKDOWN, PLAIN }

    private val MD_EXT = Regex("""\.(md|markdown)$""", RegexOption.IGNORE_CASE)

    fun textView(mime: String?, path: String = ""): TextView? {
        if (kind(mime, path) != Kind.TEXT) return null
        val m = mime?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        return if (m == "text/markdown" || m == "text/x-markdown" || MD_EXT.containsMatchIn(path)) TextView.MARKDOWN else TextView.PLAIN
    }

    /** Il testo intero da leggere: a capo Unix, senza righe vuote in fondo. */
    fun wholeText(text: String): String = text.replace("\r\n", "\n").replace('\r', '\n').trimEnd('\n', ' ', '\t')

    /** Le prime righe di un testo per l'anteprima, senza righe vuote in fondo; `more` = ce n'erano altre. */
    fun firstLines(text: String, n: Int = TEXT_LINES): Pair<String, Boolean> {
        val all = text.replace("\r\n", "\n").replace('\r', '\n').split('\n').toMutableList()
        while (all.isNotEmpty() && all.last().isBlank()) all.removeAt(all.lastIndex)
        return all.take(n).joinToString("\n") to (all.size > n)
    }
}
