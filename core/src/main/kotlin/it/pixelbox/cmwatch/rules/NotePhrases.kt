package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.NoteDate
import java.time.LocalDate
import java.time.LocalTime

/**
 * «gio 14 alle 15 dentista»: giorno, ora, ripetizione e importo da una frase (app-note-date-31-12). Regole fisse, nessun modello. La tabella
 * `contract/note-frasi.json` vale uguale per il calendario dello Yoga: se cambia da una parte cambia dall'altra.
 */
object NotePhrases {
    /** [words]: i pezzi capiti, dove stanno nella frase. Senza un giorno [date] è vuota e [text] è la frase com'era. */
    data class Read(val date: NoteDate, val text: String, val words: List<IntRange>)

    private val DAYS = listOf("lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica")
    private val MONTHS = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")
    private val COUNT = mapOf("un" to 1, "una" to 1, "due" to 2, "tre" to 3, "quattro" to 4, "cinque" to 5, "sei" to 6)
    private const val L = "\\p{L}\\p{N}_/"
    private val G = "(" + DAYS.joinToString("|") { "$it|${it.take(3)}" } + ")"
    private val M = "(" + MONTHS.joinToString("|") { "$it|${it.take(3)}" } + ")"
    private const val N = "(\\d{1,2}|primo)"
    private const val HOUR = "(\\d{1,2})(?::(\\d{2}))?"
    private const val MUCH = "((?:\\d{1,3}(?:\\.\\d{3})+|\\d{1,9})(?:,\\d{1,2})?)"
    private fun rule(p: String) = Regex("(?<![$L])(?:$p)(?![$L])", RegexOption.IGNORE_CASE)

    private val AMOUNT = Regex("(?<![$L.,-])$MUCH[ \\u00a0]?(?:€|euro(?![$L]))", RegexOption.IGNORE_CASE)
    private val AMOUNT_ALONE = Regex("$MUCH[ \\u00a0]?(?:€|euro)?", RegexOption.IGNORE_CASE)
    private val DAY_OF_MONTH = rule("il $N di ogni mese")
    private val EVERY_DAY = rule("ogni $G")
    private val EVERY = rule("ogni (giorno|settimana|mese|anno)")
    private val EVERY_N = rule("ogni ([2-9]|[1-9]\\d{1,2}|due|tre|quattro|cinque|sei) (giorni|settimane|mesi|anni)")
    private val FROM_TO_HOUR = rule("dalle $HOUR alle $HOUR")
    private val FROM_TO_DAY = rule("dal (\\d{1,2}) al (\\d{1,2})")
    private val AT = rule("alle $HOUR")
    private val TONIGHT = rule("stasera"); private val IN_TWO = rule("dopodomani"); private val TOMORROW = rule("domani"); private val TODAY = rule("oggi")
    private val AHEAD = rule("fra (\\d{1,3}|un|una|due|tre|quattro|cinque|sei) (giorn[io]|settiman[ae])")
    private val NEXT_WEEK = rule("(?:la )?prossima settimana"); private val THIS_WEEK = rule("in settimana")
    private val DATE = rule("(?:$G |il )?$N $M"); private val DAY_NUMBER = rule("$G (\\d{1,2})"); private val SLASH = rule("(\\d{1,2})/(\\d{1,2})")
    private val THE = rule("il $N"); private val WEEKDAY = rule(G)

    private fun num(s: String) = if (s.equals("primo", ignoreCase = true)) 1 else s.toInt()
    private fun weekday(s: String) = DAYS.indexOfFirst { it.startsWith(s.take(3).lowercase()) }
    private fun month(s: String) = MONTHS.indexOfFirst { it.startsWith(s.take(3).lowercase()) } + 1
    private fun date(y: Int, m: Int, d: Int) = runCatching { LocalDate.of(y, m, d) }.getOrNull()
    private fun hour(h: String, m: String) = runCatching { LocalTime.of(h.toInt(), m.ifEmpty { "0" }.toInt()) }.getOrNull()

    /** Il primo giorno [d] del mese da [from] in poi; il primo [d]/[m] che esiste. */
    private fun onDay(from: LocalDate, d: Int) = (0L..12).firstNotNullOfOrNull { k -> from.withDayOfMonth(1).plusMonths(k).let { date(it.year, it.monthValue, d) }?.takeIf { it >= from } }
    private fun onDate(from: LocalDate, d: Int, m: Int) = (0..8).firstNotNullOfOrNull { k -> date(from.year + k, m, d)?.takeIf { it >= from } }
    /** Il nome di un giorno da solo è il prossimo, mai oggi. */
    private fun after(from: LocalDate, w: Int) = from.plusDays(((w - from.dayOfWeek.value) % 7 + 7) % 7 + 1L)

    /** Come lo vuole il PC: senza il punto delle migliaia, coi centesimi di due cifre, uno spazio normale davanti a €. */
    private fun euro(s: String): String { val (whole, cents) = (s.replace(".", "") + ",").split(","); return whole + (if (cents.isEmpty()) "" else "," + cents.padEnd(2, '0')) + " €" }
    fun amount(s: String): String? = AMOUNT_ALONE.matchEntire(s.trim())?.let { euro(it.groupValues[1]) }

    fun read(s: String, today: LocalDate): Read {
        val left = StringBuilder(s); val words = mutableListOf<IntRange>()
        /** Il primo pezzo di questa forma che ha anche senso; ciò che è preso non si rilegge. */
        fun <T : Any> take(r: Regex, use: (List<String>) -> T?): T? = r.findAll(left).firstNotNullOfOrNull { m ->
            use(m.groupValues.drop(1))?.also { words += m.range; for (i in m.range) left[i] = '\u0000' }
        }
        val amount = take(AMOUNT) { (n) -> euro(n) }
        var day: LocalDate? = null; var end: LocalDate? = null; var at: LocalTime? = null; var to: LocalTime? = null; var week: LocalDate? = null; var night = false
        val repeat = take(DAY_OF_MONTH) { (n) -> onDay(today, num(n))?.let { day = it; "ogni mese" } }
            ?: take(EVERY_DAY) { (g) -> day = after(today, weekday(g)); "ogni settimana" }
            ?: take(EVERY) { (u) -> "ogni ${u.lowercase()}" }
            ?: take(EVERY_N) { (n, u) -> "ogni ${COUNT[n.lowercase()] ?: n} ${u.lowercase()}" }
        take(FROM_TO_HOUR) { (h, m, h2, m2) -> hour(h, m)?.let { a -> hour(h2, m2)?.let { b -> at = a; to = b } } }
        take(FROM_TO_DAY) { (a, b) -> onDay(today, a.toInt())?.let { f -> onDay(f, b.toInt())?.let { t -> day = f; end = t } } }
        if (at == null) at = take(AT) { (h, m) -> hour(h, m) }
        if (day == null) day = take(TONIGHT) { night = true; today }
            ?: take(IN_TWO) { today.plusDays(2) } ?: take(TOMORROW) { today.plusDays(1) } ?: take(TODAY) { today }
            ?: take(AHEAD) { (n, u) -> today.plusDays((COUNT[n.lowercase()] ?: n.toInt()) * if (u.startsWith("s", ignoreCase = true)) 7L else 1L) }
            ?: run { week = take(NEXT_WEEK) { today.plusDays(7) } ?: take(THIS_WEEK) { today }; null }
            ?: if (week != null) null else take(DATE) { (_, n, m) -> onDate(today, num(n), month(m)) } ?: take(DAY_NUMBER) { (_, n) -> onDay(today, n.toInt()) }
                ?: take(SLASH) { (d, m) -> onDate(today, d.toInt(), m.toInt()) } ?: take(THE) { (n) -> onDay(today, num(n)) } ?: take(WEEKDAY) { (g) -> after(today, weekday(g)) }
                ?: at?.let { today }
        if (night) at = at?.let { if (it.hour < 12) it.plusHours(12) else it }
        val on = week?.let { NoteAgenda.At(it.minusDays(it.dayOfWeek.value - 1L), week = true) } ?: day?.let { NoteAgenda.At(it, at) } ?: return Read(NoteDate(), s, emptyList())
        val until = when { on.week -> null; end != null -> NoteAgenda.At(end!!); to != null -> NoteAgenda.At(on.day.plusDays(if (to!! <= at!!) 1 else 0), to); else -> null }
        val text = left.split('\u0000', ' ').filter { it.isNotEmpty() }.joinToString(" ")
        return Read(NoteDate(on.text(), until?.text(), repeat.takeIf { !on.week }, amount), text, words.sortedBy { it.first })
    }

    /** Il campo «Scrivi una nota»: la prima riga dice quando ed è il titolo, il resto va sotto. null se non c'è un giorno, o non resta niente da fare. */
    fun note(draft: String, today: LocalDate): Read? {
        val r = read(draft.substringBefore('\n'), today)
        val title = NoteText.title(r.text)
        if (r.date.on == null || title.isBlank()) return null
        return r.copy(text = NoteText.Sheet(title.replaceFirstChar { it.uppercase() }, draft.substringAfter('\n', "").trim('\n')).join())
    }
}
