package it.pixelbox.cmwatch.data

import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.data.NotesOutbox.Note
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * app-note-date-31-12: l'avviso all'ora di un impegno. Lo decide il telefono da solo, con la copia delle note che ha su disco: qui non c'è
 * nessun canale, quindi ogni prova è «senza rete e col PC spento». Un [NoteReminders] nuovo sulla stessa cartella è il telefono riacceso.
 */
class NoteReminderTest {
    @get:Rule val tmp = TemporaryFolder()
    private val rome = ZoneId.of("Europe/Rome")
    private var clock = ZonedDateTime.of(2027, 1, 7, 9, 0, 0, 0, rome)
    private val rung = mutableListOf<String>(); private val hushed = mutableListOf<String>(); private var alarm: ZonedDateTime? = null
    private var notes = listOf(note(NoteDate("2027-01-07T15:00")))
    private lateinit var phone: NoteReminders
    @Before fun on() { phone = turnedOn() }

    private fun note(d: NoteDate, id: String = "7f3a9c21", text: String = "# Dentista") = Note(id, text, "", "", date = d)
    private fun turnedOn() = NoteReminders(File(tmp.root, "avvisi"), { clock }, object : NoteReminders.Bell {
        override fun ring(note: Note, at: java.time.LocalDateTime) { rung += "${note.id} $at" }
        override fun hush(id: String) { hushed += id }
        override fun wake(at: ZonedDateTime?) { alarm = at }
    })
    private fun at(h: Int, m: Int = 0, day: Int = 7) { clock = ZonedDateTime.of(2027, 1, day, h, m, 0, 0, rome); phone.check(notes) }
    private fun local() = alarm?.toLocalDateTime()?.toString()

    @Test fun itRingsAtTheHourAndOnlyOnce() {
        at(9); assertEquals("2027-01-07T15:00", local()); assertEquals(emptyList<String>(), rung)
        at(15); assertEquals(listOf("7f3a9c21 2027-01-07T15:00"), rung)
        at(15); at(15, 1); at(16); at(9, day = 8)
        assertEquals("una volta sola", 1, rung.size); assertEquals("niente altro in attesa", null, alarm)
    }

    @Test fun afterARestartTheAlarmIsSetAgainAndDoesNotRingTwice() {
        at(9); alarm = null
        phone = turnedOn(); at(10); assertEquals("2027-01-07T15:00", local())
        at(15); phone = turnedOn(); at(15, 5)
        assertEquals(1, rung.size)
    }

    @Test fun ifThePhoneWasOffItRingsWhenItComesBack() {
        at(9); phone = turnedOn(); at(17, 30)
        assertEquals(listOf("7f3a9c21 2027-01-07T15:00"), rung)
    }

    @Test fun afterADayItIsTooLate() { at(9); phone = turnedOn(); at(16, day = 8); assertEquals(emptyList<String>(), rung) }

    @Test fun anAppointmentAlreadyPastWhenItIsWrittenDoesNotRing() { at(16); at(17); assertEquals(emptyList<String>(), rung); assertEquals(null, alarm) }

    @Test fun movedItRingsAtTheNewHour() {
        at(9); notes = listOf(note(NoteDate("2027-01-07T18:00"))); at(10)
        assertEquals("2027-01-07T18:00", local())
        at(15); assertEquals(emptyList<String>(), rung)
        at(18); assertEquals(listOf("7f3a9c21 2027-01-07T18:00"), rung)
    }

    @Test fun movedAfterItRangTheWarningGoesAwayAndRingsAgain() {
        at(9); at(15); notes = listOf(note(NoteDate("2027-01-07T18:00"))); at(15, 10)
        assertEquals(listOf("7f3a9c21"), hushed)
        at(18); assertEquals(2, rung.size)
    }

    @Test fun tickedItDoesNotRing() {
        at(9); notes = listOf(note(NoteDate("2027-01-07T15:00", done = listOf("2027-01-07")))); at(10)
        assertEquals(null, alarm); at(15); assertEquals(emptyList<String>(), rung)
    }

    @Test fun tickedAfterItRangTheWarningGoesAway() {
        at(9); at(15); notes = listOf(note(NoteDate("2027-01-07T15:00", done = listOf("2027-01-07")))); at(15, 1); at(15, 2)
        assertEquals(listOf("7f3a9c21"), hushed)
    }

    @Test fun deletedItDoesNotRing() { at(9); notes = emptyList(); at(15); assertEquals(emptyList<String>(), rung); assertEquals(null, alarm) }

    @Test fun whatRepeatsRingsEveryTimeExceptTheOnesDone() {
        notes = listOf(note(NoteDate("2027-01-04T15:00", repeat = "ogni giorno", done = listOf("2027-01-08"))))
        at(9); at(15); assertEquals("2027-01-09T15:00", local())
        at(15, day = 8); at(15, day = 9)
        assertEquals(listOf("7f3a9c21 2027-01-07T15:00", "7f3a9c21 2027-01-09T15:00"), rung)
    }

    @Test fun theFirstOneIsWaitedForAndTheyRingEachAtItsTime() {
        notes = listOf(note(NoteDate("2027-01-07T18:00"), "00000001"), note(NoteDate("2027-01-07T15:00"), "00000002"), note(NoteDate("2027-01-07"), "00000003"), note(NoteDate("domani"), "00000004"))
        at(9); assertEquals("2027-01-07T15:00", local())
        at(15); assertEquals("2027-01-07T18:00", local())
        at(18); assertEquals(listOf("00000002 2027-01-07T15:00", "00000001 2027-01-07T18:00"), rung)
    }

    @Test fun theHourIsTheOneOfThePlaceYouAreIn() {
        at(9); clock = clock.withZoneSameInstant(ZoneId.of("Europe/London")); phone.check(notes)
        assertEquals("2027-01-07T15:00Z[Europe/London]", alarm.toString())
    }

    /** Trovato riaccendendo l'emulatore, tornato al suo fuso: le 15:00 già suonate erano di nuovo davanti. */
    @Test fun whenTheClockGoesBackItDoesNotRingAgain() {
        at(9); at(15)
        clock = clock.plusMinutes(5).withZoneSameInstant(ZoneId.of("Europe/London")); phone.check(notes)
        assertEquals(null, alarm)
        clock = clock.plusHours(1); phone.check(notes)
        assertEquals(1, rung.size)
        // Ciò che si ripete va alla volta dopo; spostato, suona.
        notes = listOf(note(NoteDate("2027-01-07T15:00", repeat = "ogni giorno"))); phone.check(notes); assertEquals("2027-01-08T15:00", local())
        notes = listOf(note(NoteDate("2027-01-07T15:30"))); phone.check(notes); assertEquals("2027-01-07T15:30", local())
    }

    @Test fun aBrokenFileDoesNotStopTheWarnings() {
        at(9); File(tmp.root, "avvisi").writeText("{mezzo"); phone = turnedOn(); at(10); at(15)
        assertEquals(1, rung.size)
    }
}
