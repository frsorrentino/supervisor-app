package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.data.NotesOutbox.Note
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters

/**
 * Gli impegni delle note (app-note-date-31-12), con la stessa regola del calendario dello Yoga. La data scritta nella nota non si cambia mai da
 * sola: che una cosa non spuntata sia passata a oggi si calcola quando si guarda.
 */
object NoteAgenda {
    private val DAY = Regex("\\d{4}-\\d{2}-\\d{2}")
    private val TIMED = Regex("$DAY" + "T\\d{2}:\\d{2}")
    private val WEEK = Regex("(\\d{4})-W(\\d{2})")
    private val EVERY = Regex("ogni (?:(giorno|settimana|mese|anno)|([2-9]|[1-9]\\d{1,2}) (giorni|settimane|mesi|anni))")
    private val HM = DateTimeFormatter.ofPattern("HH:mm")
    /** Quanto prima avvisa un impegno con l'ora: l'ha scelto Franz e vale anche per lo Yoga (app-note-anticipo-01-01). */
    private const val BEFORE_MIN = 30L
    /** Un pagamento senza ora avvisa a quest'ora, il giorno prima. */
    private val MORNING = LocalTime.of(9, 0)

    /** Un giorno, un giorno e un'ora, o una settimana ([day] è il lunedì). */
    data class At(val day: LocalDate, val time: LocalTime? = null, val week: Boolean = false) {
        fun text() = if (week) "%04d-W%02d".format(java.util.Locale.ROOT, day.get(IsoFields.WEEK_BASED_YEAR), day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)) else "$day" + time?.let { "T" + HM.format(it) }.orEmpty()
    }

    /** null per ciò che non è una data vera: scritta a mano nel file può essere qualsiasi cosa. */
    fun read(s: String?): At? = s?.let {
        runCatching {
            if (DAY.matches(s)) At(LocalDate.parse(s))
            else if (TIMED.matches(s)) LocalDateTime.parse(s).let { At(it.toLocalDate(), it.toLocalTime()) }
            else WEEK.matchEntire(s)?.destructured?.let { (y, w) ->
                val monday = LocalDate.of(y.toInt(), 1, 4).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(w.toLong() - 1)
                At(monday, week = true).takeIf { it.text() == s }
            }
        }.getOrNull()
    }

    /** La volta numero [k] di ciò che si ripete. Il mese si conta dal primo giorno: il 31 torna il 31 dopo un mese più corto. */
    private class Every(private val n: Long, private val unit: ChronoUnit) {
        fun day(from: LocalDate, k: Long): LocalDate = from.plus(k * n, unit)
        fun before(from: LocalDate, day: LocalDate) = (unit.between(from, day) / n - 1).coerceAtLeast(0)
    }

    private fun every(s: String?): Every? = s?.let(EVERY::matchEntire)?.let { m ->
        val unit = when ((m.groupValues[1].ifEmpty { m.groupValues[3] }).take(3)) { "gio" -> ChronoUnit.DAYS; "set" -> ChronoUnit.WEEKS; "mes" -> ChronoUnit.MONTHS; else -> ChronoUnit.YEARS }
        Every(m.groupValues[2].toLongOrNull() ?: 1, unit)
    }

    /** I giorni in cui cade, dal primo che finisce il giorno [from] o dopo, senza quelli già fatti. */
    private fun turns(d: NoteDate, on: At, from: LocalDate): Sequence<LocalDate> {
        val span = if (on.week) 6L else read(d.end)?.let { ChronoUnit.DAYS.between(on.day, it.day) }?.coerceAtLeast(0) ?: 0
        val e = every(d.repeat) ?: return if (d.done.isEmpty() && on.day.plusDays(span) >= from) sequenceOf(on.day) else emptySequence()
        val done = d.done.toSet()
        return generateSequence(e.before(on.day, from.minusDays(span))) { it + 1 }.map { e.day(on.day, it) }.filter { it.plusDays(span) >= from && it.toString() !in done }
    }

    /**
     * Come si mostra adesso. [day] è il giorno in cui sta, il lunedì se è una cosa della settimana; [late] da quanti giorni aspetta, solo per ciò
     * che è passato a oggi; [turn] il giorno di questa volta, quello che si scrive spuntandola se si ripete.
     */
    data class Turn(val day: LocalDate, val time: LocalTime?, val week: Boolean, val late: Int, val turn: LocalDate)

    /** null: senza data, spuntata, o un appuntamento già passato. */
    fun next(d: NoteDate, today: LocalDate): Turn? {
        val on = read(d.on) ?: return null
        val end = read(d.end)?.day ?: on.day
        if (every(d.repeat) == null && d.done.isEmpty()) {
            if (on.week) return maxOf(on.day, today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))).let { Turn(it, null, true, 0, on.day) }
            // Passa a oggi solo una cosa senza ora e di un giorno solo.
            if (on.time == null && end <= on.day && on.day < today) return Turn(today, null, false, ChronoUnit.DAYS.between(on.day, today).toInt(), on.day)
        }
        val turn = turns(d, on, today).firstOrNull() ?: return null
        return Turn(if (on.week) turn else maxOf(turn, today), on.time, on.week, 0, turn)
    }

    /** Un avviso: suona alle [at] per la volta che comincia in [of]. */
    data class Ring(val at: LocalDateTime, val of: At)

    /** Quando può suonare la volta che comincia in [of]: nel primo di questi momenti ancora da venire, e una volta sola. Vuoto: non avvisa. */
    private fun moments(d: NoteDate, of: At): List<LocalDateTime> = when {
        of.week -> emptyList()
        of.time != null -> of.day.atTime(of.time).let { listOf(it.minusMinutes(BEFORE_MIN), it) }
        d.amount.isNullOrBlank() -> emptyList()
        else -> of.day.atTime(MORNING).let { listOf(it.minusDays(1), it) }
    }

    /** Ha un'ora, o è un pagamento. */
    fun warns(d: NoteDate): Boolean = read(d.on)?.let { moments(d, it).isNotEmpty() } == true

    /** Il prossimo avviso dopo [now]. La volta [rung] è già suonata, e con lei quelle di prima. */
    fun bell(d: NoteDate, now: LocalDateTime, rung: At? = null): Ring? {
        val on = read(d.on)?.takeIf { warns(d) } ?: return null
        val last = rung?.takeIf { isTurn(d, it) }?.day
        return turns(d, on, now.toLocalDate()).filter { last == null || it > last }.map { At(it, on.time) }.firstNotNullOfOrNull { of -> moments(d, of).firstOrNull { it > now }?.let { Ring(it, of) } }
    }

    /** [of] è ancora una volta di questo impegno, spuntata o no: se è già suonata non suona più. */
    fun isTurn(d: NoteDate, of: At): Boolean = holds(d.copy(done = emptyList()), of)

    /** [of] è ancora una volta di questo impegno, e non è stata spuntata. */
    fun holds(d: NoteDate, of: At): Boolean {
        val on = read(d.on)?.takeIf { warns(d) && it.time == of.time } ?: return false
        return of.day in turns(d, on, of.day).takeWhile { it <= of.day }
    }

    /** Quanto è lontano il giorno [of] per il testo di un avviso: 1 domani, 0 oggi, -1 ieri; più indietro -2, che si scrive con la data e non cambia più. */
    fun away(of: At, today: LocalDate): Int = ChronoUnit.DAYS.between(today, of.day).coerceIn(-2, 1).toInt()

    /** L'ultimo momento buono per avvisare della volta [of]: l'ora dell'impegno, o le 9 del giorno del pagamento. */
    fun lastMoment(d: NoteDate, of: At): LocalDateTime? = moments(d, of).lastOrNull()

    /** Spunta, o toglie la spunta. Il giorno è quello in cui si spunta; se si ripete, quello della volta fatta. */
    fun tick(d: NoteDate, today: LocalDate): NoteDate = when {
        every(d.repeat) != null -> next(d, today)?.let { d.copy(done = d.done + it.turn.toString()) } ?: d
        d.done.isEmpty() -> d.copy(done = listOf(today.toString()))
        else -> d.copy(done = emptyList())
    }

    /** Sposta l'inizio, e la fine con lui: il PC non le confronta. Una settimana non ha fine né ripetizione; [to] null toglie tutto. */
    fun move(d: NoteDate, to: At?): NoteDate {
        if (to == null) return NoteDate()
        val on = read(d.on); val end = read(d.end)
        val moved = when {
            to.week || on == null || end == null || on.week -> null
            on.time != null && end.time != null && to.time != null ->
                to.day.atTime(to.time).plusMinutes(ChronoUnit.MINUTES.between(on.day.atTime(on.time), end.day.atTime(end.time))).let { At(it.toLocalDate(), it.toLocalTime()) }
            else -> At(end.day.plusDays(ChronoUnit.DAYS.between(on.day, to.day)), if (to.time == null) null else end.time).takeIf { it.day > to.day }
        }
        val repeat = d.repeat.takeIf { !to.week }
        return d.copy(on = to.text(), end = moved?.text(), repeat = repeat, done = if (repeat != null) d.done else emptyList())
    }

    /** «Prossimi»: prima ciò che aspetta da più giorni, poi le ore, poi il resto del giorno; una cosa della settimana sta alla sua domenica. */
    fun upcoming(notes: List<Note>, today: LocalDate): List<Pair<Note, Turn>> = notes.mapNotNull { n -> next(n.date, today)?.let { n to it } }.sortedWith(
        compareBy({ (_, t) -> if (t.week) t.day.plusDays(6) else t.day }, { (_, t) -> -t.late }, { (_, t) -> t.week }, { (_, t) -> t.time ?: LocalTime.MAX }, { (n, _) -> NoteText.title(n.text) }),
    )

    /** Una riga sola con la data: sta in «Prossimi» e non fra le note. */
    fun lineOnly(n: Note): Boolean = read(n.date.on) != null && n.from.isNullOrBlank() && n.images.isEmpty() && NoteText.preview(n.text).isEmpty()
}
