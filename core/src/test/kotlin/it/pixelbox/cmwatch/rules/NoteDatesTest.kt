package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NoteDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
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

    // ------------------------------------------------------------------ la riga che capisce giorno e ora (app-note-date-31-12)

    private val table = ContractJson.json.parseToJsonElement(File("../contract/note-frasi.json").readText()).jsonObject
    private val today = LocalDate.parse(table.getValue("oggi").jsonPrimitive.content)
    private fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.contentOrNull

    /** La stessa tabella vale per il calendario dello Yoga: le frasi si capiscono uguali da tutte e due le parti. */
    @Test fun theSharedTableOfSentences() {
        val rows = table.getValue("frasi").jsonArray.map { it.jsonObject }
        assertTrue("${rows.size}", rows.size >= 31)
        fun line(f: String?, d: NoteDate, text: String?) = "$f: ${d.on} ${d.end} ${d.repeat} ${d.amount} «$text»"
        assertEquals(
            rows.joinToString("\n") { line(it.str("frase"), NoteDate(it.str("quando"), it.str("fine"), it.str("ripeti"), it.str("importo")), it.str("testo")) },
            rows.joinToString("\n") { r -> NotePhrases.read(r.str("frase")!!, today).let { line(r.str("frase"), it.date, it.text) } },
        )
    }

    @Test fun theWordsUnderstoodAreTheOnesLitUp() {
        fun lit(s: String) = NotePhrases.read(s, today).words.map { s.substring(it) }
        assertEquals(listOf("gio 14", "alle 15"), lit("gio 14 alle 15 dentista"))
        assertEquals(listOf("12 €", "il 25 di ogni mese"), lit("Figma 12 € il 25 di ogni mese"))
        assertEquals("senza un giorno non si accende niente", emptyList<String>(), lit("pane 3 €"))
    }

    @Test fun whatIsNotADayStaysText() {
        for (s in listOf("alle 45 persone un invito", "31/2 non esiste", "il 40 non esiste", "sabbia per il gatto", "codice 12/2027", "pane 3 €", "ogni mese risparmiare", "fra 99999999999 giorni"))
            assertEquals(s, NotePhrases.Read(NoteDate(), s, emptyList()), NotePhrases.read(s, today))
    }

    @Test fun theFieldBecomesANote() {
        assertEquals(NotePhrases.Read(NoteDate("2027-01-14T15:00"), "# Dentista", listOf(0..5, 7..13)), NotePhrases.note("gio 14 alle 15 dentista", today))
        val more = NotePhrases.note("domani alle 9 banca\nPortare il 5 di picche", today)!!
        assertEquals("solo la prima riga ha la data", "# Banca\n\nPortare il 5 di picche", more.text); assertEquals("2027-01-08T09:00", more.date.on)
        assertEquals("i segni davanti non entrano nel titolo", "# Pane", NotePhrases.note("- [ ] domani pane", today)!!.text)
        assertNull("una data senza niente da fare resta com'è scritta", NotePhrases.note("domani alle 9", today))
        assertNull(NotePhrases.note("comprare il pane", today))
    }
}
