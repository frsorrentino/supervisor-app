package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.NoteDate
import java.time.LocalDate
import java.time.LocalTime

/**
 * «gio 14 alle 15 dentista»: giorno, ora, ripetizione e importo da una frase (app-note-date-31-12). Regole fisse, nessun modello. La tabella
 * `contract/note-frasi.json` vale uguale per il calendario dello Yoga: se cambia da una parte cambia dall'altra. Meglio non capire che capire
 * male (app-note-frasi-01-01): un'ora sbagliata fa suonare l'avviso all'ora sbagliata, quindi ciò che non si legge per intero resta testo.
 */
object NotePhrases {
    /** [words]: i pezzi capiti, dove stanno nella frase. Senza un giorno [date] è vuota e [text] è la frase com'era. */
    data class Read(val date: NoteDate, val text: String, val words: List<IntRange>)

    private val DAYS = listOf("lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica")
    private val MONTHS = listOf("gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre")
    private val COUNT = mapOf("un" to 1, "una" to 1, "due" to 2, "tre" to 3, "quattro" to 4, "cinque" to 5, "sei" to 6)
    /** Ciò che è già stato letto, in [Reading.left]. */
    private const val TAKEN = '\u0000'
    private const val SIGNS = ".,;:-–—!?()"
    private const val NOON = 720

    private const val W = "\\p{L}\\p{N}_"; private const val L = "$W/"
    private val FULL = DAYS.joinToString("|") { it.replace("ì", "[iì]") }
    private const val SHORT = "(?:lun|mart?|merc?|giov?|ven|sab|dom)\\.?"
    private val G = "($FULL|$SHORT)"
    private val M = "(" + MONTHS.joinToString("|") + "|(?:genn?|febb?r?|mar|apr|magg?|giu|lugl?|ago|sett?|ott|nov|dic)\\.?)"
    private const val N0 = "(?:1[°º]|\\d{1,2}|primo)"; private const val N = "($N0)"
    private const val IL = "(?:il (?:giorno )?|l['’] ?)"
    private const val PART = "(mattin[ao]|pomeriggio|sera)"
    /** Ora, minuti, mezza o quarto, parte del giorno: quattro gruppi, li legge [hour]. */
    private const val HOUR = "(\\d{1,2})(?:(?:[:.,]| e )(\\d{2})| (e mezz[ao]|e un quarto|meno un quarto))?(?: (?:di|del|della) $PART)?"
    /** Dopo un'ora dice che non è quella: «alle 15 e 5», «alle 9 e tre quarti», «alle 11 di notte», «alle 18 30». */
    private const val NOT_YET = "(?! (?:e \\d|e mezz|e tre quarti|di notte|[0-5]\\d(?![$L.,:])))"
    private const val MUCH = "((?:\\d{1,3}(?:\\.\\d{3})+|\\d{1,9})(?:,\\d{1,2})?)"
    /** Parole intere, e mai il pezzo di un numero più lungo, di «20%» o di «8 per mille». */
    private fun rule(p: String) = Regex("(?<![$L])(?:$p)(?![$L°]|[.,:]\\d| ?%| per (?:cento|mille)(?![$L]))", RegexOption.IGNORE_CASE)
    private fun part(p: String) = Regex(p, RegexOption.IGNORE_CASE)

    private val AMOUNT = part("(?<![$L.,-])$MUCH[ \\u00a0]?(?:€|euro(?![$L]))")
    private val AMOUNT_ALONE = part("$MUCH[ \\u00a0]?(?:€|euro)?")
    private const val ALL = "(?:tutti i|tutte le|tutti gli)"
    private val ONE = mapOf("giorni" to "giorno", "settimane" to "settimana", "mesi" to "mese", "anni" to "anno", "mattine" to "mattina", "pomeriggi" to "pomeriggio", "sere" to "sera")
    private val DAY_OF_MONTH = rule("$IL$N di ogni mese|ogni $N del mese")
    /** Il terzo gruppo sono gli altri giorni: «ogni lunedì e giovedì» si ripete di lunedì e resta scritto. */
    private val EVERY_DAY = rule("(?:ogni $G|$ALL ($FULL|sabati|domeniche))((?:(?:,| e| o) (?:(?:il|la|le|i) )?(?:$FULL|sabati|domeniche))*)")
    private val EVERY = rule("ogni (giorno|settimana|mese|anno)|$ALL (giorni|settimane|mesi|anni)")
    private val EVERY_N = rule("ogni ([2-9]|[1-9]\\d{1,2}|due|tre|quattro|cinque|sei) (giorni|settimane|mesi|anni)")
    private val EVERY_PART = rule("ogni (mattina|pomeriggio|sera)|$ALL (mattine|pomeriggi|sere)")
    /** «alle», «ore», «h.»; «fino alle 15» non è quando comincia. */
    private const val AT_ = "(?<!fino )(?:(?:alle ore|alle|(?<!\\d )ore) |(?:alle |(?<!\\d ))h\\.? ?)"
    /** «dalle 9 alle 11» e «alle 15-17»: l'inizio è nei primi quattro gruppi o nei secondi, la fine negli ultimi. «alle 15 - 3 persone» non ha una fine. */
    private val FROM_TO_HOUR = rule("(?:dalle (?:ore )?$HOUR(?: fino)? alle (?:ore )?|(?:$AT_|dalle )$HOUR(?:[-–]| [-–] (?=\\d+[:.]\\d\\d)))$HOUR$NOT_YET")
    private val FROM_HOUR = rule("dalle (?:ore )?\\d.*"); private val AT = rule("$AT_$HOUR$NOT_YET")
    /** «sab 16 gen 20:30», «domani 15:30-16:30»: coi due punti è un'ora anche da sola, se c'è un giorno e nessun'altra ora. */
    private val BARE = rule("(\\d{1,2}):(\\d{2})(?: (?:di|del|della) $PART)?"); private val BARE_TO = rule("(\\d{1,2}):(\\d{2}) ?[-–] ?(\\d{1,2}):(\\d{2})")
    private val SAID = part("(?<![$W])(?:(?:alle|ore|dalle) |h\\.? ?)\\d")
    private val NOW = rule("(?:sta|questa )(?:sera|mattina)|questo pomeriggio"); private val THEN = part(" $PART(?![$L])"); private val NIGHT = part(" notte(?![$L])")
    /** Di «stanotte» non si sa il giorno, «ieri» è passato, «rata 3/12» è la terza di dodici, «il primo lunedì di marzo» non è il primo del mese. */
    private val NOT_A_DAY = rule(
        "stanotte|ieri|(?:$FULL) scors[oa]|scors[oa] (?:$FULL)|rat[ae] \\d{1,2}/\\d{1,2}(?: e \\d{1,2}/\\d{1,2})?|(?:tranne|eccetto|esclus[oa]) (?:(?:il|la) )?(?:$FULL)|" +
            "(?:(?:prim|second|terz|quart|ultim)[oa]|(?:ogni|fra|tra) (?:due|tre|quattro|\\d)) (?:$FULL)",
    )
    /** La parte del giorno staccata: «domani nel pomeriggio alle 4» non sono le 4 di mattina. */
    private val VAGUE = part("(?<![$L])(?:nel|di|il|in|la) (?:pomeriggio|sera|serata)(?![$L])")
    private val IN_TWO = rule("dopo ?domani"); private val TOMORROW = rule("domani|domattina"); private val TODAY = rule("oggi")
    private val AHEAD = rule("(?:fra|tra) (\\d{1,3}|un|una|due|tre|quattro|cinque|sei) (giorn[io]|settiman[ae]|mes[ei]|ann[oi])")
    private const val NEXT = "(?:prossima settimana|settimana prossima)"
    private val NEXT_WEEK = rule("(?:la )?$NEXT"); private val THIS_WEEK = rule("in settimana"); private val DAY_NEXT_WEEK = rule("$G della $NEXT")
    private val DAY_NUMBER = rule("$G (\\d{1,2})(-\\d{1,2})?"); private val THE = rule("$IL$N(?: del (mese prossimo|prossimo mese|mese))?")
    private val WEEKDAY = rule("(?:quest[oa] |(?:(?:il|la) )?prossim[oa] )?($FULL)(?: prossim[oa])?"); private val WEEKDAY_SHORT = rule("($SHORT)")
    private const val DEL = "(?:(?:de|a|da)l (?:giorno )?|(?:de|a|da)ll['’] ?)"
    /** «riunione del 14 alle 9»: «del», «al» e «dal» valgono solo accanto all'ora. */
    private val DEL_14 = rule("(?<=\\x00 )$DEL$N|$DEL$N(?= (?:\\x00|ore \\d|h\\.? ?\\d))")
    private val FROM_TO_WEEKDAY = rule("(?:da|dal|dalla) ($FULL) (?:a|al|alla) ($FULL)")
    /** Giorni elencati: «venerdì, sabato e domenica», «domani e dopodomani», «sabato 16 e domenica 17». */
    private val P = "(?:$FULL)"; private val ON = "(?:$P |$SHORT |$IL)"
    private val LIST_WEEKDAYS = rule("($P(?:, $P)*) ([eo]) ($P)"); private val LIST_NEAR = rule("(oggi|domani) ([eo]) (domani|dopo ?domani)")
    private val LIST_DAYS = rule("($ON$N0(?:, $ON$N0)*) ([eo]) $ON$N"); private val ONE_WEEKDAY = part(P); private val ONE_NUMBER = part("1[°º]|\\d+|primo")
    /** «prima di venerdì», «lunedì e mercoledì»: il giorno vale, ma da solo dice meno della frase, e le parole restano. */
    private val KEEP_BEFORE = part("(?<![$W])(?:prima(?: di| del| dell['’])?|dopo(?: il)?|fino(?: a| al| all['’])?|(?:\\d{1,2}|$P|oggi|domani) [eo]) ?\\z")
    private val KEEP_AFTER = part("(?:,| e| o) (?:(?:il |la |le )?(?:$FULL|sabati|domeniche|oggi|domani|dopo ?domani)(?![$W])|(?:il |l['’] ?)\\d)")
    private val SLASH = rule("(?:$G |($IL))?(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}|\\d{2}))?"); private val DOTS = rule("(?:$G |$IL)?(\\d{1,2})([.-])(\\d{1,2})\\3(\\d{4})")
    /** «1/2 litro di latte». */
    private val FRACTIONS = setOf("1/2", "1/3", "2/3", "1/4", "3/4")
    /** «via 25 aprile» è un indirizzo; «14-15 gennaio» non comincia il 15. */
    private val STREET = listOf("via", "viale", "piazza", "piazzale", "largo").joinToString("") { "(?<!$it )" } + "(?<!\\d-)"
    /** Un anno è tale da [y] a dieci anni dopo: «3 marzo 2000 volantini» sono duemila volantini. */
    private class Dated(y: Int) {
        private val year = "(${(y..y + 10).joinToString("|")})"
        val date = rule("$STREET(?:$G |$IL)?$N (?:del mese di )?$M(?: $year)?")
        val list = rule("$STREET((?:$ON?$N0, )*$ON?$N0)(?: $M)? ([eo]) $ON?$N $M(?: $year)?")
        val fromTo = rule("(?:dal |dall['’] ?)$N(?: $M)? (?:fino )?(?:al |all['’] ?)$N(?: $M)?(?: $year)?")
    }

    private fun num(s: String) = if (s.first().isDigit()) s.trimEnd('°', 'º').toInt() else 1
    private fun weekday(s: String) = DAYS.indexOfFirst { it.startsWith(s.take(3).lowercase()) }
    private fun month(s: String) = MONTHS.indexOfFirst { it.startsWith(s.take(3).lowercase()) } + 1
    private fun date(y: Int, m: Int, d: Int) = runCatching { LocalDate.of(y, m, d) }.getOrNull()
    private fun evening(part: String) = part.endsWith("sera", ignoreCase = true)
    private fun late(part: String) = part.startsWith("p", ignoreCase = true) || evening(part)

    /** Un'ora in minuti, con la sua parte del giorno: «pomeriggio» e «sera» spostano di dodici ore un'ora sotto le 12. */
    private class Hour(val min: Int, val part: String, val full: Boolean) {
        fun moved() = if (min < NOON) min + NOON else min
        fun on(day: String) = if (late(part.ifEmpty { day })) moved() else min
        /** «stasera alle 12» è mezzanotte, non mezzogiorno. */
        fun midnight(day: String) = min in NOON until NOON + 60 && evening(part.ifEmpty { day })
    }
    private fun hour(g: List<String>): Hour? {
        val h = g[0].toInt(); val m = g[1].ifEmpty { "0" }.toInt(); if (h > 23 || m > 59) return null
        val odd = g[2].lowercase().let { if (it.startsWith("e m")) 30 else if (it.startsWith("e")) 15 else if (it.startsWith("m")) -15 else 0 }
        return Hour(h * 60 + m + odd, g[3], full = g[0].length == 2 && (g[0][0] == '0' || g[1].isNotEmpty())).takeIf { it.min >= 0 && !it.midnight("") }
    }
    private fun clock(min: Int) = LocalTime.of(min / 60, min % 60)

    /**
     * «dalle 3 alle 5 del pomeriggio»: la parte detta una volta vale per tutte e due le ore, se l'inizio resta prima della fine. «dalle 10 alle 1»
     * finisce alle 13; «dalle 18 alle 9» no, chi scrive 18 intende le 9, e nemmeno «alle 01:00» o «alle 10:00», che scritte per intero sono di ventiquattro.
     */
    private fun fromTo(a: Hour, b: Hour, day: String): Pair<Int, Int> {
        var from = a.on(day); var to = b.on("")
        if (a.part.isEmpty() && day.isEmpty() && late(b.part) && a.moved() < to) from = a.moved()
        if (b.part.isEmpty() && late(a.part.ifEmpty { day }) && b.moved() > from) to = b.moved()
        if (b.part.isEmpty() && b.midnight(a.part.ifEmpty { day })) to -= NOON
        if (b.part.isEmpty() && !b.full && from < NOON + 60 && to in 60..minOf(from, NOON - 1)) to += NOON
        return from to to
    }

    /** Il primo giorno [d] del mese da [from] in poi; il primo [d]/[m] che esiste. */
    private fun onDay(from: LocalDate, d: Int) = (0L..12).firstNotNullOfOrNull { k -> from.withDayOfMonth(1).plusMonths(k).let { date(it.year, it.monthValue, d) }?.takeIf { it >= from } }
    private fun onDate(from: LocalDate, d: Int, m: Int) = (0..8).firstNotNullOfOrNull { k -> date(from.year + k, m, d)?.takeIf { it >= from } }
    /** «dal 19 al 21 marzo»: il mese detto una volta vale per tutti e due i giorni, se l'ordine torna; il primo tratto che non è già finito. */
    private fun fromTo(from: LocalDate, a: Int, am: String, b: Int, bm: String, y: String): Pair<LocalDate, LocalDate>? {
        if (am.isEmpty() && bm.isEmpty()) return onDay(from, a)?.let { f -> onDay(f, b)?.let { f to it } }
        val m2 = if (bm.isNotEmpty()) month(bm) else if (a <= b) month(am) else month(am) % 12 + 1
        val m1 = if (am.isNotEmpty()) month(am) else if (a <= b) m2 else (m2 + 10) % 12 + 1
        if (m1 == m2 && b < a) return null
        val end = (if (y.isEmpty()) onDate(from, b, m2) else date(y.toInt(), m2, b)) ?: return null
        return date(if (m1 > m2) end.year - 1 else end.year, m1, a)?.let { it to end }
    }
    private fun ahead(from: LocalDate, n: Long, unit: String) = when (unit.first().lowercaseChar()) { 'g' -> from.plusDays(n); 's' -> from.plusWeeks(n); 'm' -> from.plusMonths(n); else -> from.plusYears(n) }
    private fun inNextMonth(from: LocalDate, d: Int) = from.plusMonths(1).let { date(it.year, it.monthValue, d) }

    /** [n] giorni elencati con «e» sono un tratto se sono uno dopo l'altro; se no, o con «o», vale il primo. */
    private fun together(from: LocalDate?, to: LocalDate?, n: Int, and: String): Pair<LocalDate, LocalDate?>? =
        if (from == null || to == null) null else from to to.takeIf { and.equals("e", ignoreCase = true) && from.plusDays(n - 1L) == to }
    private fun numbers(s: String) = ONE_NUMBER.findAll(s).map { num(it.value) }.toList()
    private fun weekdays(from: LocalDate, s: String, and: String): Pair<LocalDate, LocalDate?>? {
        val w = ONE_WEEKDAY.findAll(s).map { weekday(it.value) }.toList(); val f = after(from, w[0])
        return together(f, f.plusDays(w.size - 1L), if (w.zipWithNext().all { (a, b) -> (b - a).mod(7) == 1 }) w.size else 0, and)
    }
    /** Il nome di un giorno da solo è il prossimo, mai oggi. */
    private fun after(from: LocalDate, w: Int) = from.plusDays(((w - from.dayOfWeek.value) % 7 + 7) % 7 + 1L)

    /** Come lo vuole il PC: senza il punto delle migliaia, coi centesimi di due cifre, uno spazio normale davanti a €. */
    private fun euro(s: String): String { val (whole, cents) = (s.replace(".", "") + ",").split(","); return whole + (if (cents.isEmpty()) "" else "," + cents.padEnd(2, '0')) + " €" }
    fun amount(s: String): String? = AMOUNT_ALONE.matchEntire(s.trim())?.let { euro(it.groupValues[1]) }

    fun read(s: String, today: LocalDate): Read = Reading(s, today).read() ?: Read(NoteDate(), s, emptyList())

    /** Una frase mentre si legge: in [left] resta ciò che non è ancora stato capito. */
    private class Reading(private val s: String, private val today: LocalDate) {
        private val left = StringBuilder(s); private val words = mutableListOf<IntRange>(); private val no = mutableListOf<IntRange>(); private val dated = Dated(today.year)
        private var at: Hour? = null; private var hours: Pair<Hour, Hour>? = null; private var said: IntRange? = null
        private val first get() = at ?: hours?.first

        private fun cover(r: IntRange) { for (i in r) left[i] = TAKEN }

        /** Il primo pezzo di questa forma che ha anche senso; ciò che è preso non si rilegge. [whole]: se non ha senso non se ne legge nemmeno una parte. */
        private fun <T : Any> take(r: Regex, whole: Boolean = false, use: (List<String>) -> T?): T? =
            r.findAll(left).filter { m -> no.none { it.first <= m.range.last && m.range.first <= it.last } }.toList().firstNotNullOfOrNull { m ->
                val t = use(m.groupValues.drop(1))
                if (t != null) { words += m.range; cover(m.range) } else if (whole) no += m.range
                t
            }

        /** Prima del giorno, e di nuovo dopo se non c'era: in «gio 14 ore 15» le ore si vedono solo quando il 14 è preso. */
        private fun readHour() {
            hours = take(FROM_TO_HOUR) { g -> hour(if (g[0].isEmpty()) g.drop(4) else g)?.let { a -> hour(g.drop(8))?.let { b -> a to b } } }
            // «dalle 9 e tre quarti alle 11»: se l'inizio non si legge, la fine non è l'inizio.
            if (hours == null && !FROM_HOUR.containsMatchIn(left)) at = take(AT) { hour(it) }
            if (first != null) said = words.last()
        }

        /** Un'ora che non serve, o che non si sa qual è, resta scritta. */
        private fun giveBack() { said?.let { r -> for (i in r) left[i] = s[i]; words -= r }; at = null; hours = null }

        /** Giorni elencati: un tratto, o il primo. */
        private fun readList(): Pair<LocalDate, LocalDate?>? = take(LIST_WEEKDAYS) { (g, and, last) -> weekdays(today, "$g $last", and) }
            ?: take(LIST_NEAR) { (a, and, b) -> together(today.plusDays(if (a.equals("domani", ignoreCase = true)) 1 else 0), today.plusDays(if (b.startsWith("dopo", ignoreCase = true)) 2 else 1), 2, and) }
            ?: take(dated.list) { g -> numbers(g[0]).let { n -> fromTo(today, n[0], g[1], num(g[3]), g[4], g[5])?.let { (f, t) -> together(f, t, n.size + 1, g[2]) } } }
            ?: take(LIST_DAYS) { (g, and, b) -> numbers(g).let { n -> onDay(today, n[0])?.let { f -> together(f, onDay(f, num(b)), n.size + 1, and) } } }

        private fun slash(named: Boolean, d: String, m: String, y: String): LocalDate? {
            if (!named && y.isEmpty() && "$d/$m" in FRACTIONS && !SAID.containsMatchIn(s)) return null
            if (y.isEmpty()) return onDate(today, d.toInt(), m.toInt())
            return (if (y.length == 2) 2000 + y.toInt() else y.toInt()).takeIf { it in today.year..today.year + 10 }?.let { date(it, m.toInt(), d.toInt()) }
        }

        private fun readDate(): LocalDate? = take(dated.date, whole = true) { (_, n, m, y) -> if (y.isEmpty()) onDate(today, num(n), month(m)) else date(y.toInt(), month(m), num(n)) }
            ?: take(DOTS, whole = true) { (g, d, _, m, y) -> slash(g.isNotEmpty(), d, m, y) }
            ?: take(DAY_NUMBER, whole = true) { (_, n, dash) -> if (dash.isEmpty()) onDay(today, n.toInt()) else null }
            ?: take(SLASH, whole = true) { (g, il, d, m, y) -> slash(g.isNotEmpty() || il.isNotEmpty(), d, m, y) }
            ?: take(THE, whole = true) { (n, month) -> if (month.contains("prossimo", ignoreCase = true)) inNextMonth(today, num(n)) else onDay(today, num(n)) }
            ?: take(DEL_14, whole = true) { (a, b) -> onDay(today, num(a.ifEmpty { b })) }
            ?: take(WEEKDAY) { (g) -> after(today, weekday(g)) }
            // Accorciato e senza numero solo a inizio frase: altrove «Gio» può essere una persona.
            ?: WEEKDAY_SHORT.matchAt(left, s.length - s.trimStart().length)?.let { take(WEEKDAY_SHORT) { (g) -> after(today, weekday(g)) } }

        /** null se non c'è un giorno. */
        fun read(): Read? {
            val amount = take(AMOUNT) { (n) -> euro(n) }
            var day: LocalDate? = null; var end: LocalDate? = null; var week: LocalDate? = null; var part = ""; var guessed = false; var keep = false
            val repeat = take(DAY_OF_MONTH) { (a, b) -> onDay(today, num(a.ifEmpty { b }))?.let { day = it; "ogni mese" } }
                ?: take(EVERY_DAY) { (a, b, more) -> day = after(today, weekday(a.ifEmpty { b })); keep = more.isNotEmpty(); "ogni settimana" }
                ?: take(EVERY) { (u, all) -> "ogni ${ONE[all.lowercase()] ?: u.lowercase()}" }
                ?: take(EVERY_N) { (n, u) -> "ogni ${COUNT[n.lowercase()] ?: n} ${u.lowercase()}" }
                ?: take(EVERY_PART) { (p, all) -> part = ONE[all.lowercase()] ?: p; "ogni giorno" }
            /** Dove sta il giorno: la parte del giorno vale solo subito dopo. */
            var spot = if (day != null) words.last() else null
            readHour()
            val fromTo = take(dated.fromTo, whole = true) { (a, am, b, bm, y) -> fromTo(today, num(a), am, num(b), bm, y) }
                ?: take(FROM_TO_WEEKDAY) { (a, b) -> after(today, weekday(a)).let { it to it.plusDays((weekday(b) - weekday(a)).mod(7).let { n -> if (n == 0) 7L else n.toLong() }) } }
            if (fromTo != null) { day = fromTo.first; end = fromTo.second; spot = null }
            else if (day == null) readList()?.let { (f, t) -> day = f; end = t; spot = words.last(); keep = t == null }
            if (day == null) {
                val before = words.size
                take<LocalDate>(NOT_A_DAY, whole = true) { null }
                day = take(NOW) { today }?.also { part = s.substring(words.last()).substringAfter(' ') }
                    ?: take(IN_TWO) { today.plusDays(2) } ?: take(TOMORROW) { today.plusDays(1) } ?: take(TODAY) { today }
                    ?: take(AHEAD) { (n, u) -> ahead(today, (COUNT[n.lowercase()] ?: n.toInt()).toLong(), u) }
                    ?: take(DAY_NEXT_WEEK) { (g) -> today.plusDays(8L - today.dayOfWeek.value + weekday(g)) }
                if (day == null) week = take(NEXT_WEEK) { today.plusDays(7) } ?: take(THIS_WEEK) { today }
                if (day == null && week == null) day = readDate()
                // Un giorno che non esiste non diventa un altro giorno, nemmeno oggi per via dell'ora.
                if (day == null && week == null && no.isNotEmpty()) return null
                if (day != null && words.size > before) spot = words.last() else if (day == null && week == null && first != null) { day = today; guessed = true }
            }
            spot?.let { if (KEEP_BEFORE.containsMatchIn(s.substring(0, it.first)) || KEEP_AFTER.matchAt(s, it.last + 1) != null) keep = true }
            if (day != null && first == null) {
                readHour()
                if (first == null && !SAID.containsMatchIn(s)) hours = take(BARE_TO) { (h, m, h2, m2) -> hour(listOf(h, m, "", ""))?.let { a -> hour(listOf(h2, m2, "", ""))?.let { b -> a to b } } }?.also { said = words.last() }
                if (first == null && !SAID.containsMatchIn(s)) at = take(BARE) { (h, m, p) -> hour(listOf(h, m, "", p)) }?.also { said = words.last() }
            }
            if (week != null) giveBack()
            val where = spot; val start = first
            if (where != null && start != null) {
                val then = THEN.matchAt(left, where.last + 1)
                if (start.midnight(then?.groupValues?.get(1) ?: part) || NIGHT.matchAt(left, where.last + 1) != null && start.min < NOON) giveBack()
                else if (then != null) { part = then.groupValues[1]; cover(then.range); val all = where.first..then.range.last; words[words.indexOf(where)] = all; spot = all }
            } else if (at?.midnight(part) == true) giveBack()
            first?.let { h -> if (h.min < NOON && !late(h.part.ifEmpty { part }) && hours?.let { late(it.second.part) } != true && VAGUE.containsMatchIn(left)) giveBack() }
            if (guessed && first == null) return null // oggi valeva solo per via dell'ora

            if (keep) spot?.let { for (i in it) left[i] = s[i] }
            val (from, to) = hours?.let { (a, b) -> fromTo(a, b, part) } ?: (at?.on(part) to null)
            val on = week?.let { NoteAgenda.At(it.minusDays(it.dayOfWeek.value - 1L), week = true) } ?: day?.let { NoteAgenda.At(it, from?.let(::clock)) } ?: return null
            val until = when { on.week -> null; from != null && to != null -> NoteAgenda.At((end ?: on.day).plusDays(if (to <= from) 1 else 0), clock(to)); else -> end?.let { NoteAgenda.At(it) } }
            return Read(NoteDate(on.text(), until?.text(), repeat.takeIf { !on.week }, amount), rest(), words.sortedBy { it.first })
        }

        /** Ciò che non è stato capito, senza i segni e le paroline («entro venerdì») rimasti soli accanto ai pezzi tolti, e senza la virgola in fondo. */
        private fun rest(): String {
            val all = left.split(' ').filter { it.isNotEmpty() }
            fun gone(i: Int) = all.getOrNull(i)?.contains(TAKEN) == true
            return all.mapIndexedNotNull { i, t ->
                val w = t.replace("$TAKEN", "")
                w.takeUnless { it.isEmpty() || it.all { c -> c in SIGNS } && (gone(i - 1) || gone(i) || gone(i + 1)) || it.lowercase() in LINKS && gone(i + 1) }
            }.joinToString(" ").trimEnd(',', ';', ':', ' ')
        }
    }
    private val LINKS = setOf("entro", "per", "di", "del", "da", "dal", "dalla", "a", "al", "tra", "fra")

    /** Il campo «Scrivi una nota»: la prima riga dice quando ed è il titolo, il resto va sotto. null se non c'è un giorno, o non resta niente da fare. */
    fun note(draft: String, today: LocalDate): Read? {
        val r = read(draft.substringBefore('\n'), today)
        val title = NoteText.title(r.text)
        if (r.date.on == null || title.isBlank()) return null
        return r.copy(text = NoteText.Sheet(title.replaceFirstChar { it.uppercase() }, draft.substringAfter('\n', "").trim('\n')).join())
    }
}
