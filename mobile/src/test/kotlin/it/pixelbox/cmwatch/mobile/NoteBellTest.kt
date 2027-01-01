package it.pixelbox.cmwatch.mobile

import it.pixelbox.cmwatch.mobile.notes.NoteBell
import it.pixelbox.cmwatch.rules.NoteAgenda
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.Locale

/**
 * app-note-anticipo-01-01: l'avviso arriva prima, anche il giorno prima, e il testo dice quando è l'impegno. Finché resta lì dice il vero
 * (app-note-avviso-giorno-01-01), con le stesse parole dello Yoga.
 */
class NoteBellTest {
    private fun said(of: String, today: String, amount: String? = null, l: Locale = Locale.ITALIAN, values: String = "values"): String {
        val (id, args) = NoteBell.words(NoteAgenda.read(of)!!, amount, LocalDate.parse(today), l)
        val name = R.string::class.java.fields.first { it.getInt(null) == id }.name
        return Regex("""<string name="$name">(.*?)</string>""").find(File("src/main/res/$values/strings.xml").readText())!!.groupValues[1].format(*args.toTypedArray())
    }

    @Test fun itSaysTheDayOfTheAppointment() {
        assertEquals("Oggi alle 15:00", said("2027-01-14T15:00", "2027-01-14"))
        assertEquals("alle 23:45 per le 00:15", "Domani alle 00:15", said("2027-01-14T00:15", "2027-01-13"))
        assertEquals("a cavallo dell'anno", "Domani alle 00:15", said("2027-01-01T00:15", "2026-12-31"))
        assertEquals("Era ieri alle 15:00", said("2026-12-30T15:00", "2026-12-31"))
        assertEquals("Era il 30/12 alle 15:00", said("2026-12-30T15:00", "2027-01-01"))
        assertEquals("Era l'08/01 alle 15:00", said("2027-01-08T15:00", "2027-01-10"))
        assertEquals("It was on 8 Jan at 15:00", said("2027-01-08T15:00", "2027-01-10", l = Locale.ENGLISH, values = "values-en"))
        assertEquals("It was on 30 Dec at 15:00", said("2026-12-30T15:00", "2027-01-01", l = Locale.ENGLISH, values = "values-en"))
    }

    @Test fun ofAPaymentItSaysHowMuch() {
        assertEquals("Domani, 54,30 €", said("2027-01-14", "2027-01-13", "54,30 €"))
        assertEquals("Oggi, 54,30 €", said("2027-01-14", "2027-01-14", "54,30 €"))
        assertEquals("Era per ieri, 54,30 €", said("2027-01-05", "2027-01-06", "54,30 €"))
        assertEquals("Era per il 05/01, 54,30 €", said("2027-01-05", "2027-01-07", "54,30 €"))
        assertEquals("Era per l'11/01, 54,30 €", said("2027-01-11", "2027-01-13", "54,30 €"))
        assertEquals("con l'ora vale l'ora", "Oggi alle 15:00", said("2027-01-14T15:00", "2027-01-14", "54,30 €"))
    }
}
