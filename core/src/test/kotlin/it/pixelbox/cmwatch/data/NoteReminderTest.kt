package it.pixelbox.cmwatch.data

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.data.NotesOutbox.Note
import it.pixelbox.cmwatch.rules.NoteAgenda
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * app-note-date-31-12, app-note-anticipo-01-01: l'avviso di un impegno, mezz'ora prima. Lo decide il telefono da solo, con la copia delle note che ha su disco: qui non c'è
 * nessun canale, quindi ogni prova è «senza rete e col PC spento». Un [NoteReminders] nuovo sulla stessa cartella è il telefono riacceso.
 */
class NoteReminderTest {
    @get:Rule val tmp = TemporaryFolder()
    private val rome = ZoneId.of("Europe/Rome")
    private var clock = ZonedDateTime.of(2027, 1, 7, 9, 0, 0, 0, rome)
    private val rung = mutableListOf<String>(); private val hushed = mutableListOf<String>(); private val rewritten = mutableListOf<String>(); private var alarm: ZonedDateTime? = null
    private var notes = listOf(note(NoteDate("2027-01-07T15:00")))
    private lateinit var phone: NoteReminders
    @Before fun on() { phone = turnedOn() }

    private fun note(d: NoteDate, id: String = "7f3a9c21", text: String = "# Dentista") = Note(id, text, "", "", date = d)
    private fun turnedOn() = NoteReminders(File(tmp.root, "avvisi"), { clock }, object : NoteReminders.Bell {
        override fun ring(note: Note, of: NoteAgenda.At) { rung += "${note.id} ${of.text()}" }
        override fun rewrite(note: Note, of: NoteAgenda.At) { rewritten += "${note.id} ${of.text()}" }
        override fun hush(id: String) { hushed += id }
        override fun wake(at: ZonedDateTime?) { alarm = at }
    })
    private fun at(h: Int, m: Int = 0, day: Int = 7) { clock = ZonedDateTime.of(2027, 1, day, h, m, 0, 0, rome); phone.check(notes) }
    private fun local() = alarm?.toLocalDateTime()?.toString()

    /** Gli stessi casi valgono per il calendario dello Yoga: dal momento in cui la nota arriva si segue ogni sveglia, e si confronta quando suona. */
    @Test fun theSharedTableOfWarnings() {
        val rows = ContractJson.json.parseToJsonElement(File("../contract/note-avvisi.json").readText()).jsonObject.getValue("casi").jsonArray.map { it.jsonObject }
        assertEquals(17, rows.size)
        fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.contentOrNull
        fun JsonObject.list(k: String) = this[k]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
        fun line(c: JsonObject, l: List<String>) = "${c.str("quando")} ${c.str("perche")}: $l"
        assertEquals(rows.joinToString("\n") { line(it, it.list("avvisi")) }, rows.joinToString("\n") { c ->
            File(tmp.root, "avvisi").delete(); rung.clear(); phone = turnedOn()
            notes = listOf(note(NoteDate(c.str("quando"), c.str("fine"), c.str("ripeti"), c.str("importo"), c.list("fatto"))))
            clock = LocalDateTime.parse(c.str("scritta")).atZone(rome); phone.check(notes)
            val times = mutableListOf<String>()
            while (alarm != null && times.size < (if (c.str("ripeti") == null) 9 else 3)) {
                clock = alarm!!; val before = rung.size; phone.check(notes)
                if (rung.size > before) times += clock.toLocalDateTime().toString()
            }
            line(c, times)
        })
    }

    @Test fun itRingsHalfAnHourBeforeAndOnlyOnce() {
        at(9); assertEquals("2027-01-07T14:30", local()); assertEquals(emptyList<String>(), rung)
        at(14, 30); assertEquals(listOf("7f3a9c21 2027-01-07T15:00"), rung); assertEquals("all'ora non suona di nuovo: resta solo la mezzanotte, che cambia il testo", "2027-01-08T00:00", local())
        at(14, 30); at(14, 31); at(15); at(15, 1); at(16); at(9, day = 8)
        assertEquals("una volta sola", 1, rung.size); assertEquals("2027-01-09T00:00", local())
        at(0, day = 9); assertEquals("niente altro in attesa", null, alarm); assertEquals(1, rung.size)
    }

    @Test fun afterARestartTheAlarmIsSetAgainAndDoesNotRingTwice() {
        at(9); alarm = null
        phone = turnedOn(); at(10); assertEquals("2027-01-07T14:30", local())
        at(14, 30); phone = turnedOn(); at(14, 35); assertEquals("2027-01-08T00:00", local()); at(15, 5)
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
        assertEquals("2027-01-07T17:30", local())
        at(14, 30); assertEquals(emptyList<String>(), rung)
        at(17, 30); assertEquals(listOf("7f3a9c21 2027-01-07T18:00"), rung)
    }

    @Test fun movedAfterItRangTheWarningGoesAwayAndRingsAgain() {
        at(9); at(14, 30); notes = listOf(note(NoteDate("2027-01-07T18:00"))); at(14, 40)
        assertEquals(listOf("7f3a9c21"), hushed)
        at(17, 30); assertEquals(2, rung.size)
    }

    @Test fun tickedItDoesNotRing() {
        at(9); notes = listOf(note(NoteDate("2027-01-07T15:00", done = listOf("2027-01-07")))); at(10)
        assertEquals(null, alarm); at(14, 30); at(15); assertEquals(emptyList<String>(), rung)
    }

    @Test fun tickedAfterItRangTheWarningGoesAway() {
        at(9); at(14, 30); notes = listOf(note(NoteDate("2027-01-07T15:00", done = listOf("2027-01-07")))); at(14, 31); at(14, 32)
        assertEquals(listOf("7f3a9c21"), hushed)
        notes = listOf(note(NoteDate("2027-01-07T15:00"))); at(14, 35)
        assertEquals("tolta la spunta, quella volta è già suonata", null, alarm); at(15); assertEquals(1, rung.size)
    }

    /** L'avviso è delle 9 del giorno prima; a telefono spento arriva anche il giorno del pagamento. */
    @Test fun aPaymentMissedTheDayBeforeStillArrives() {
        notes = listOf(note(NoteDate("2027-01-09", amount = "54,30 €"))); at(9); assertEquals("2027-01-08T09:00", local())
        phone = turnedOn(); at(11, day = 9); assertEquals(listOf("7f3a9c21 2027-01-09"), rung); assertEquals("2027-01-10T00:00", local())
        notes = listOf(note(NoteDate("2027-01-09"))); at(12, day = 9)
        assertEquals("senza importo non è più un pagamento", listOf("7f3a9c21"), hushed)
    }

    /** «Domani, 54,30 €» lasciato lì direbbe ancora «Domani» il giorno della scadenza (app-note-avviso-giorno-01-01). */
    @Test fun afterMidnightWhatIsStillOpenIsWrittenAgain() {
        notes = listOf(note(NoteDate("2027-01-09", amount = "54,30 €")), note(NoteDate("2027-01-08T00:15"), "00000002"))
        at(9); at(23, 45); assertEquals("c'è un avviso aperto: si sveglia a mezzanotte", "2027-01-08T00:00", local()); assertEquals(emptyList<String>(), rewritten)
        at(0, day = 8); assertEquals(listOf("00000002 2027-01-08T00:15"), rewritten)
        at(0, 1, day = 8); assertEquals("una volta al giorno", 1, rewritten.size); assertEquals("prima quello che suona", "2027-01-08T09:00", local())
        at(9, day = 8); assertEquals(1, rewritten.size); rewritten.clear()
        notes = notes.dropLast(1); at(10, day = 8); assertEquals(listOf("00000002"), hushed)
        phone = turnedOn(); at(7, day = 9); assertEquals("acceso dopo mezzanotte", listOf("7f3a9c21 2027-01-09"), rewritten)
        assertEquals("riscriverlo non è suonare di nuovo", 2, rung.size)
        at(0, day = 10); at(0, day = 11); assertEquals(3, rewritten.size)
        assertEquals("da due giorni dopo c'è la data, che non invecchia", null, alarm); at(0, day = 12); assertEquals(3, rewritten.size)
    }

    @Test fun deletedItDoesNotRing() { at(9); notes = emptyList(); at(15); assertEquals(emptyList<String>(), rung); assertEquals(null, alarm) }

    @Test fun whatRepeatsRingsEveryTimeExceptTheOnesDone() {
        notes = listOf(note(NoteDate("2027-01-04T15:00", repeat = "ogni giorno", done = listOf("2027-01-08"))))
        at(9); at(14, 30); at(0, day = 8); at(0, day = 9); assertEquals("2027-01-09T14:30", local()); at(14, 30, day = 9)
        assertEquals(listOf("7f3a9c21 2027-01-07T15:00", "7f3a9c21 2027-01-09T15:00"), rung)
    }

    @Test fun theFirstOneIsWaitedForAndTheyRingEachAtItsTime() {
        notes = listOf(note(NoteDate("2027-01-07T18:00"), "00000001"), note(NoteDate("2027-01-07T15:00"), "00000002"), note(NoteDate("2027-01-07"), "00000003"), note(NoteDate("domani"), "00000004"))
        at(9); assertEquals("2027-01-07T14:30", local())
        at(14, 30); assertEquals("2027-01-07T17:30", local())
        at(17, 30); assertEquals(listOf("00000002 2027-01-07T15:00", "00000001 2027-01-07T18:00"), rung)
    }

    @Test fun theHourIsTheOneOfThePlaceYouAreIn() {
        at(9); clock = clock.withZoneSameInstant(ZoneId.of("Europe/London")); phone.check(notes)
        assertEquals("2027-01-07T14:30Z[Europe/London]", alarm.toString())
    }

    /** Trovato riaccendendo l'emulatore, tornato al suo fuso: l'avviso già suonato era di nuovo davanti. */
    @Test fun whenTheClockGoesBackItDoesNotRingAgain() {
        at(9); at(14, 30)
        clock = clock.plusMinutes(5).withZoneSameInstant(ZoneId.of("Europe/London")); phone.check(notes)
        assertEquals("2027-01-08T00:00", local())
        clock = clock.plusHours(1); phone.check(notes)
        assertEquals(1, rung.size)
        // Ciò che si ripete va alla volta dopo; spostato, suona.
        notes = listOf(note(NoteDate("2027-01-07T15:00", repeat = "ogni giorno"))); phone.check(notes); assertEquals("2027-01-08T00:00", local()); at(0, day = 8); assertEquals("2027-01-08T14:30", local())
        notes = listOf(note(NoteDate("2027-01-08T15:30"))); phone.check(notes); assertEquals("2027-01-08T15:00", local())
    }

    @Test fun aBrokenFileDoesNotStopTheWarnings() {
        at(9); File(tmp.root, "avvisi").writeText("{mezzo"); phone = turnedOn(); at(10); at(15)
        assertEquals(1, rung.size)
    }
}
