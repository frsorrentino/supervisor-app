package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.data.NotesOutbox.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** app-note-date-31-12: che cosa sta in «Prossimi» e in che giorno, con la regola comune al calendario dello Yoga. Impegni inventati. */
class NoteAgendaTest {
    private val today = LocalDate.parse("2027-01-07")
    private fun day(s: String) = LocalDate.parse(s)
    private fun next(on: String, end: String? = null, repeat: String? = null, done: List<String> = emptyList(), at: LocalDate = today) = NoteAgenda.next(NoteDate(on, end, repeat, null, done), at)

    @Test fun onlyRealDatesAreRead() {
        assertEquals(NoteAgenda.At(day("2027-01-14"), LocalTime.of(15, 0)), NoteAgenda.read("2027-01-14T15:00"))
        assertEquals(NoteAgenda.At(day("2027-01-11"), week = true), NoteAgenda.read("2027-W02"))
        for (s in listOf(null, "", "domani", "2027-02-30", "2027-01-14T25:00", "2027-01-14T15:00:30", "2027-W53", "2027-W00", "2027-1-4")) assertNull(s, NoteAgenda.read(s))
        assertEquals(NoteAgenda.At(day("2026-12-28"), week = true), NoteAgenda.read("2026-W53"))
        for (s in listOf("2027-01-14", "2027-01-14T09:05", "2026-W53")) assertEquals(s, NoteAgenda.read(s)!!.text())
    }

    @Test fun whatIsNotTickedPassesToTodayAndSaysSinceWhen() {
        val n = next("2027-01-05")!!
        assertEquals(today, n.day); assertEquals(2, n.late)
        assertEquals(0, next("2027-01-07")!!.late)
        assertNull("spuntata", next("2027-01-05", done = listOf("2027-01-06")))
    }

    @Test fun anAppointmentStaysOnItsDay() {
        assertNull("con l'ora", next("2027-01-05T10:00"))
        assertEquals("oggi resta fino a sera", today, next("2027-01-07T08:00")!!.day)
        assertNull("più giorni, finito", next("2027-01-04", "2027-01-06"))
        val n = next("2027-01-06", "2027-01-08")!!
        assertEquals("più giorni, in corso", today, n.day); assertEquals(0, n.late)
    }

    @Test fun aThingForTheWeekGoesOnToTheWeekWeAreIn() {
        assertEquals(day("2027-01-04"), next("2027-W01")!!.day)
        val n = next("2027-W01", at = day("2027-01-12"))!!
        assertTrue(n.week); assertEquals(day("2027-01-11"), n.day); assertEquals(0, n.late)
        assertEquals("quella dopo resta dopo", day("2027-01-18"), next("2027-W03")!!.day)
    }

    @Test fun whatRepeatsShowsTheNextTimeNotDone() {
        assertEquals(day("2027-02-05"), next("2026-09-05", repeat = "ogni mese")!!.day)
        assertEquals("quella saltata resta al suo giorno", 0, next("2026-09-05", repeat = "ogni mese")!!.late)
        assertEquals(day("2027-01-18"), next("2027-01-04", repeat = "ogni 2 settimane")!!.day)
        assertEquals(day("2027-02-01"), next("2027-01-04", repeat = "ogni 2 settimane", done = listOf("2027-01-18"))!!.day)
        assertEquals("il 31 dove non c'è è l'ultimo del mese", day("2027-02-28"), next("2026-12-31", repeat = "ogni mese", at = day("2027-02-01"))!!.day)
        assertEquals(day("2027-03-31"), next("2026-12-31", repeat = "ogni mese", at = day("2027-03-01"))!!.day)
        assertEquals(day("2028-02-29"), next("2024-02-29", repeat = "ogni anno", at = day("2027-03-01"))!!.day)
        assertEquals(today, next("1990-01-01", repeat = "ogni giorno")!!.day)
        assertEquals("una ripetizione che non si capisce vale come nessuna", day("2027-01-09"), next("2027-01-09", repeat = "ogni tanto")!!.day)
    }

    @Test fun tickingWritesTheDayOfTheContract() {
        val once = NoteDate("2027-01-05")
        assertEquals(listOf("2027-01-07"), NoteAgenda.tick(once, today).done)
        assertEquals("toccata di nuovo torna da fare", once, NoteAgenda.tick(NoteAgenda.tick(once, today), today))
        val every = NoteDate("2026-12-05", repeat = "ogni mese", done = listOf("2026-12-05"))
        assertEquals("il giorno della volta fatta", listOf("2026-12-05", "2027-02-05"), NoteAgenda.tick(every, today).done)
    }

    @Test fun movingTheStartMovesTheEndToo() {
        fun move(d: NoteDate, to: String?) = NoteAgenda.move(d, NoteAgenda.read(to))
        assertEquals(NoteDate("2027-01-15T09:00", "2027-01-15T10:30"), move(NoteDate("2027-01-14T15:00", "2027-01-14T16:30"), "2027-01-15T09:00"))
        assertEquals(NoteDate("2027-01-26", "2027-01-28"), move(NoteDate("2027-01-19", "2027-01-21"), "2027-01-26"))
        assertEquals("senza più l'ora non c'è una fine nello stesso giorno", NoteDate("2027-01-14"), move(NoteDate("2027-01-14T15:00", "2027-01-14T16:30"), "2027-01-14"))
        assertEquals("in settimana: né fine né ripetizione", NoteDate("2027-W02", amount = "5 €"), move(NoteDate("2027-01-14", "2027-01-15", "ogni mese", "5 €"), "2027-W02"))
        assertEquals("spostata, è di nuovo da fare", NoteDate("2027-01-20"), move(NoteDate("2027-01-05", done = listOf("2027-01-06")), "2027-01-20"))
        assertEquals("le volte già fatte restano", listOf("2027-01-05"), move(NoteDate("2027-01-05", repeat = "ogni mese", done = listOf("2027-01-05")), "2027-01-06").done)
        assertEquals(NoteDate(), move(NoteDate("2027-01-05", null, "ogni mese", "5 €", listOf("2027-01-05")), null))
    }

    private fun note(id: String, text: String, d: NoteDate, from: String? = null) = Note(id, text, "", "", from = from, date = d)

    @Test fun theOrderOfUpcoming() {
        val notes = listOf(
            note("1", "Regalo per Ugo", NoteDate("2027-W01")), note("2", "Affitto", NoteDate("2026-12-05", repeat = "ogni mese")), note("3", "Fiera", NoteDate("2027-01-19", "2027-01-21")),
            note("4", "Telefonata con Ida", NoteDate("2027-01-07T17:00")), note("5", "Rinnovo PEC", NoteDate("2027-01-05")), note("6", "Banca", NoteDate("2027-01-07T09:00")),
            note("7", "Fatta", NoteDate("2027-01-05", done = listOf("2027-01-05"))), note("8", "Senza data", NoteDate()), note("9", "A mano", NoteDate("domani")), note("a", "Pane", NoteDate("2027-01-07")),
        )
        assertEquals(listOf("5", "6", "4", "a", "1", "3", "2"), NoteAgenda.upcoming(notes, today).map { it.first.id })
    }

    @Test fun aLineWithADateStaysOnlyInUpcoming() {
        val d = NoteDate("2027-01-14")
        assertTrue(NoteAgenda.lineOnly(note("1", "Dentista", d))); assertTrue("anche col titolo", NoteAgenda.lineOnly(note("1", "# Dentista\n", d)))
        assertFalse("altro testo", NoteAgenda.lineOnly(note("1", "Dentista\nPortare la lastra", d)))
        assertFalse("un'immagine", NoteAgenda.lineOnly(note("1", "Dentista\n![](allegati/7f3a9c21/a.png)", d)))
        assertFalse("un collegamento", NoteAgenda.lineOnly(note("1", "Dentista", d, "https://example.org")))
        assertFalse("una data che non si legge", NoteAgenda.lineOnly(note("1", "Dentista", NoteDate("domani"))))
        assertFalse(NoteAgenda.lineOnly(note("1", "Dentista", NoteDate())))
    }

    @Test fun anAmountIsWrittenAsThePcWantsIt() {
        for ((a, b) in listOf("12" to "12 €", "1.200,5" to "1200,50 €", "450,50 €" to "450,50 €", "180 euro" to "180 €", " 7\u00a0€ " to "7 €")) assertEquals(a, b, NotePhrases.amount(a))
        for (s in listOf("", "dieci", "12,345", "-3", "1.20")) assertNull(s, NotePhrases.amount(s))
    }
}
