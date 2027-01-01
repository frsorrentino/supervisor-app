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
        assertTrue("${rows.size}", rows.size >= 176)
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
        assertEquals(listOf("domani sera", "alle 8"), lit("domani sera alle 8 cena"))
        assertEquals("senza un giorno non si accende niente", emptyList<String>(), lit("pane 3 €"))
    }

    @Test fun whatIsNotADayStaysText() {
        for (s in listOf("alle 45 persone un invito", "31/2 non esiste", "il 40 non esiste", "sabbia per il gatto", "codice 12/2027", "pane 3 €", "ogni mese risparmiare", "fra 99999999999 giorni"))
            assertEquals(s, NotePhrases.Read(NoteDate(), s, emptyList()), NotePhrases.read(s, today))
    }

    private fun said(s: String, day: LocalDate = today) = NotePhrases.read(s, day).let { "${it.date.on} ${it.date.end} «${it.text}»" }

    /** Un'ora sbagliata fa suonare l'avviso all'ora sbagliata: ciò che non si sa leggere per intero resta scritto (app-note-frasi-01-01). */
    @Test fun anHourNotReadInFullIsNotAnHour() {
        for (s in listOf("alle 15 e 5 dentista", "alle 15 e 75 dentista", "alle 15 e 300 persone un invito", "alle 9 e tre quarti banca", "alle 11 di notte treno", "alle 15.5 dentista", "alle 15.75 dentista", "alle 1.200 persone un invito", "dalle 9 e tre quarti alle 11 corso", "ogni 8 ore 15 gocce", "alle 24 festa"))
            assertEquals("null null «$s»", said(s))
        assertEquals("il giorno resta", "2027-01-08 null «alle 9 e tre quarti banca»", said("domani alle 9 e tre quarti banca"))
        assertEquals("2027-01-07T09:30 2027-01-07T11:00 «corso»", said("dalle 9 e 30 alle 11 corso"))
    }

    @Test fun thePartOfTheDayMovesBothEnds() {
        assertEquals("2027-01-07T15:00 2027-01-07T17:00 «corso»", said("dalle 3 alle 5 del pomeriggio corso"))
        assertEquals("2027-01-07T10:00 2027-01-07T13:00 «corso»", said("dalle 10 alle 1 del pomeriggio corso"))
        assertEquals("2027-01-08T20:00 2027-01-08T22:00 «cinema»", said("domani sera dalle 8 alle 10 cinema"))
        assertEquals("2027-01-08T22:00 2027-01-09T01:00 «festa»", said("domani sera dalle 10 alle 1 festa"))
        assertEquals("2027-01-11T20:00 null «corso»", said("ogni lunedì sera alle 8 corso"))
        assertEquals("2027-01-07T21:30 null «telefonata»", said("alle 9 e mezzo di sera telefonata"))
    }

    /** Qualunque coppia di ore si scriva, il campo la legge e la fine viene dopo l'inizio: «dalle 12 alle 12» non sono le 24. */
    @Test fun everyPairOfHoursEndsAfterItBegins() {
        for (day in listOf("domani", "domani sera", "domani pomeriggio")) for (a in 0..24) for (b in 0..24) for (m in listOf("", ":30")) for (p in listOf("", " di sera", " del pomeriggio")) {
            val s = "$day dalle $a$m alle $b$p corso"; val d = NotePhrases.read(s, today).date
            assertTrue("$s: $d", d.end == null || d.end!! > d.on!!)
        }
        assertEquals("2027-01-08T12:00 2027-01-09T12:00 «guardia»", said("domani dalle 12 alle 12 guardia"))
    }

    @Test fun aDayThatDoesNotExistIsNotAnotherDay() {
        for (s in listOf("il 31 febbraio visita", "sabato 31 febbraio visita", "sabato 31/2 visita", "29 febbraio 2027 visita", "dal 20 marzo al 10 marzo fiera", "il 3,5 per cento di sconto", "3/3/2000 volantini",
            // neanche quando c'è un'ora: non diventa oggi
            "il 31 febbraio alle 10 bollo", "31/2 alle 10 bollo", "il 40 alle 10 bollo", "gio 40 alle 10 bollo", "3/3/2000 alle 10 volantini", "dal 20 marzo al 10 marzo dalle 9 alle 11 fiera"))
            assertEquals("null null «$s»", said(s))
    }

    @Test fun fromOneDayToAnother() {
        assertEquals("già cominciata", "2027-01-05 2027-01-10 «fiera»", said("dal 5 al 10 gennaio fiera"))
        assertEquals("2026-12-28 2027-01-03 «ferie»", said("dal 28 dicembre al 3 gennaio ferie", LocalDate.parse("2027-01-02")))
        assertEquals("2027-12-28 2028-01-03 «ferie»", said("dal 28 al 3 gennaio ferie"))
        assertEquals("2027-01-30 2027-02-02 «neve»", said("dal 30 gennaio al 2 neve"))
        assertEquals("2028-04-01 2028-04-05 «fiera»", said("dal primo al 5 aprile 2028 fiera"))
    }

    @Test fun theSignsLeftAloneGo() {
        assertEquals("2027-01-08T15:00 null «Ida»", said("Ida - domani alle 15"))
        assertEquals("2027-01-08T15:00 null «Dentista, da Ugo»", said("Dentista, domani alle 15, da Ugo"))
        assertEquals("2027-01-08T15:00 null «Dentista»", said("Dentista (domani alle 15)"))
        assertEquals("gli altri restano", "2027-01-08 null «pane & latte»", said("pane & latte domani"))
        assertEquals("2027-01-08 null «- [ ] pane»", said("- [ ] domani pane"))
    }

    /** Il campo legge a ogni lettera: una frase a metà non lo ferma, e i pezzi accesi stanno dentro e non si toccano. */
    @Test fun everyLetterTypedIsReadable() {
        for (f in table.getValue("frasi").jsonArray.map { it.jsonObject.str("frase")!! }) for (n in 0..f.length) {
            val s = f.take(n); val w = NotePhrases.read(s, today).words
            assertTrue("«$s» $w", w.all { it.first <= it.last && it.last < n } && w.zipWithNext().all { (a, b) -> a.last < b.first })
        }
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
