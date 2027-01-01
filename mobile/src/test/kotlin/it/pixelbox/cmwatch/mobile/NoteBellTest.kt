package it.pixelbox.cmwatch.mobile

import it.pixelbox.cmwatch.mobile.notes.NoteBell
import it.pixelbox.cmwatch.rules.NoteAgenda
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** app-note-anticipo-01-01: l'avviso arriva prima, anche il giorno prima, e il testo dice quando è l'impegno. */
class NoteBellTest {
    private fun words(of: String, today: String, amount: String? = null) = NoteBell.words(NoteAgenda.read(of)!!, amount, LocalDate.parse(today))

    @Test fun itSaysTheDayOfTheAppointment() {
        assertEquals(R.string.notes_today_at to "15:00", words("2027-01-14T15:00", "2027-01-14"))
        assertEquals("alle 23:45 per le 00:15", R.string.notes_tomorrow_at to "00:15", words("2027-01-14T00:15", "2027-01-13"))
        assertEquals("a cavallo dell'anno", R.string.notes_tomorrow_at to "00:15", words("2027-01-01T00:15", "2026-12-31"))
        assertEquals("a telefono spento", R.string.notes_yesterday_at to "15:00", words("2027-01-14T15:00", "2027-01-15"))
    }

    @Test fun ofAPaymentItSaysHowMuch() {
        assertEquals(R.string.notes_tomorrow_pay to "54,30 €", words("2027-01-14", "2027-01-13", "54,30 €"))
        assertEquals(R.string.notes_today_pay to "54,30 €", words("2027-01-14", "2027-01-14", "54,30 €"))
        assertEquals(R.string.notes_yesterday_pay to "54,30 €", words("2027-01-14", "2027-01-15", "54,30 €"))
        assertEquals("con l'ora vale l'ora", R.string.notes_today_at to "15:00", words("2027-01-14T15:00", "2027-01-14", "54,30 €"))
    }
}
