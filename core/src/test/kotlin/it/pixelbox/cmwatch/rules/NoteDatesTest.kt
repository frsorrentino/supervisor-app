package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.OffsetDateTime
import java.util.Locale

/** app-note-31-12: l'ora di una nota, corta nell'elenco e intera nel foglio, nell'ora del telefono. */
class NoteDatesTest {
    private val now = OffsetDateTime.parse("2026-12-31T18:20:00+01:00")
    private fun short(s: String, l: Locale = Locale.ITALIAN) = NoteDates.short(s, now, l)

    @Test fun inTheList() {
        assertEquals("18:14", short("2026-12-31T18:14:05+01:00"))
        assertEquals("09:20", short("2026-12-31T08:20:00Z"))
        assertEquals("mar", short("2026-12-29T10:00:00+01:00"))
        assertEquals("ven", short("2026-12-25T10:00:00+01:00"))
        assertEquals("una settimana fa ha lo stesso nome di oggi: la data", "24 dic", short("2026-12-24T10:00:00+01:00"))
        assertEquals("19 dic", short("2026-12-19T10:00:00+01:00"))
        assertEquals("9 nov 2025", short("2025-11-09T10:00:00+01:00"))
        assertEquals("Tue", short("2026-12-29T10:00:00+01:00", Locale.ENGLISH))
        assertEquals("un'ora che non si legge non si inventa", "", short("ieri"))
    }

    @Test fun inTheSheet() {
        assertEquals(NoteDates.Full(NoteDates.Day.TODAY, "", "18:14"), NoteDates.long("2026-12-31T18:14:05+01:00", now, Locale.ITALIAN))
        assertEquals(NoteDates.Full(NoteDates.Day.YESTERDAY, "", "23:59"), NoteDates.long("2026-12-30T23:59:00+01:00", now, Locale.ITALIAN))
        assertEquals(NoteDates.Full(NoteDates.Day.OTHER, "19 dic", "10:00"), NoteDates.long("2026-12-19T10:00:00+01:00", now, Locale.ITALIAN))
        assertEquals(null, NoteDates.long("", now, Locale.ITALIAN))
    }
}
