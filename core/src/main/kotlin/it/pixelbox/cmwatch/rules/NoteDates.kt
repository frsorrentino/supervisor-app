package it.pixelbox.cmwatch.rules

import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** L'ora di una nota (app-note-31-12), nell'ora del telefono. */
object NoteDates {
    enum class Day { TODAY, YESTERDAY, OTHER }
    /** «Oggi alle 18:14»: le parole le mette la schermata. [date] solo per un giorno più lontano. */
    data class Full(val day: Day, val date: String, val time: String)

    private val TIME = DateTimeFormatter.ofPattern("HH:mm")
    private fun read(iso: String, now: OffsetDateTime) = runCatching { OffsetDateTime.parse(iso).withOffsetSameInstant(now.offset) }.getOrNull()
    private fun date(d: LocalDate, now: LocalDate, l: Locale) = DateTimeFormatter.ofPattern(if (d.year == now.year) "d MMM" else "d MMM yyyy", l).format(d)

    /** Oggi l'ora, negli ultimi sei giorni il giorno, poi la data. */
    fun short(iso: String, now: OffsetDateTime, l: Locale): String {
        val t = read(iso, now) ?: return ""; val d = t.toLocalDate(); val today = now.toLocalDate()
        return when {
            d == today -> TIME.format(t)
            d < today && d > today.minusDays(7) -> DateTimeFormatter.ofPattern("EEE", l).format(d)
            else -> date(d, today, l)
        }
    }

    fun long(iso: String, now: OffsetDateTime, l: Locale): Full? {
        val t = read(iso, now) ?: return null; val d = t.toLocalDate(); val today = now.toLocalDate()
        val day = when (d) { today -> Day.TODAY; today.minusDays(1) -> Day.YESTERDAY; else -> Day.OTHER }
        return Full(day, if (day == Day.OTHER) date(d, today, l) else "", TIME.format(t))
    }
}
