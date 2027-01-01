package it.pixelbox.cmwatch.data

import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NoteAck
import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.contract.NoteFile
import it.pixelbox.cmwatch.contract.NoteRow
import it.pixelbox.cmwatch.contract.NotesPage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.OffsetDateTime

/**
 * app-note-31-12: le note si scrivono anche senza rete e col PC spento, e nessun testo si perde. Il PC qui è finto ma segue le regole del
 * contratto 1.198 come il relay (`cm-notes.py`): la base vecchia fa una seconda nota, lo stesso comando ripetuto scrive una volta sola.
 */
class NotesOutboxTest {
    @get:Rule val tmp = TemporaryFolder()
    private var clock = OffsetDateTime.parse("2026-12-31T18:14:05+01:00")
    private val pc = FakePc()
    private var n = 0
    private fun box(dir: File = File(tmp.root, "note")) = NotesOutbox(dir, now = { clock }, copyWords = { "dal Pixel" }, newId = { "a000000${n++}" })
    private fun NotesOutbox.one() = notes.value.single()
    private fun NotesOutbox.text(id: String) = notes.value.first { it.id == id }.text
    private fun later(s: Long = 60) { clock = clock.plusSeconds(s) }

    // ------------------------------------------------------------------ senza rete

    @Test fun aNoteWrittenOfflineStaysHereAndArrivesLater() = runTest {
        val b = box(); pc.offline = true
        val id = b.create("Comprare il pane")
        assertEquals(NotesOutbox.Sync.LATER, b.sync(pc))
        assertEquals(NotesOutbox.Where.HERE, b.one().where)
        assertTrue(b.waiting)
        pc.offline = false
        assertEquals(NotesOutbox.Sync.DONE, b.sync(pc))
        assertEquals("Comprare il pane", pc.notes.getValue(id).text)
        assertEquals(NotesOutbox.Where.EVERYWHERE, b.one().where)
        assertFalse(b.waiting)
    }

    @Test fun afterARestartNothingIsMissing() = runTest {
        val dir = File(tmp.root, "note")
        val b = box(dir); val id = b.create("# Caldaia\n\nFa rumore")
        b.write(id, "# Caldaia\n\nFa rumore", "# Caldaia\n\nFa rumore di notte")
        b.draft = "a metà"
        val again = box(dir)
        assertEquals("# Caldaia\n\nFa rumore di notte", again.one().text)
        assertEquals("a metà", again.draft)
        again.sync(pc)
        assertEquals("# Caldaia\n\nFa rumore di notte", pc.notes.getValue(id).text)
    }

    @Test fun aBrokenFileIsPutAsideAndNeverDeleted() {
        val dir = File(tmp.root, "note"); box(dir).create("Una nota buona")
        File(dir, "deadbeef.json").writeText("{\"id\": \"deadbeef\", \"text\": \"mezza no")
        val b = box(dir)
        assertEquals("Una nota buona", b.one().text)
        assertTrue(dir.listFiles()!!.any { it.name.startsWith("deadbeef") && it.readText().contains("mezza no") })
    }

    @Test fun anEmptyNoteIsNotKept() = runTest {
        val b = box(); val id = b.create("Prova")
        b.write(id, "Prova", "  ")
        b.closed(id)
        assertEquals(emptyList<NotesOutbox.Note>(), b.notes.value)
        b.sync(pc)
        assertEquals(0, pc.notes.size)
    }

    @Test fun aNoteEmptiedAfterItArrivedIsNotDeletedInSilence() = runTest {
        val b = box(); val id = b.create("Prova"); b.sync(pc)
        b.write(id, "Prova", ""); b.closed(id); b.sync(pc)
        assertEquals("", pc.notes.getValue(id).text)
    }

    // ------------------------------------------------------------------ la rete cade a metà

    @Test fun aLostAnswerIsAskedAgainWithTheSameWordsAndMakesNoDouble() = runTest {
        val b = box(); val id = b.create("Comprare il pane")
        pc.dropAnswers = 1
        assertEquals(NotesOutbox.Sync.LATER, b.sync(pc))
        assertEquals("il PC l'ha già", 1, pc.notes.size)
        assertEquals("ma qui non si sa ancora", NotesOutbox.Where.HERE, b.one().where)
        later()
        b.sync(pc)
        val puts = pc.log.filter { it.first == CmdOp.NOTE_PUT }.map { it.second }
        assertEquals(2, puts.size); assertEquals("identico, modified compreso", puts[0], puts[1])
        assertEquals(1, pc.notes.size); assertEquals(1, b.notes.value.size); assertEquals(id, b.one().id)
    }

    @Test fun whatIsWrittenWhileTheAnswerIsLostGoesAfter() = runTest {
        val b = box(); val id = b.create("uno")
        pc.dropAnswers = 1; b.sync(pc)
        later(); b.write(id, "uno", "uno e due")
        val again = box(File(tmp.root, "note"))
        again.sync(pc)
        assertEquals("uno e due", pc.notes.getValue(id).text)
        assertEquals("nessuna seconda nota", 1, pc.notes.size)
        assertEquals("uno e due", again.one().text)
    }

    @Test fun whatIsWrittenDuringTheSendingIsNotLost() = runTest {
        val b = box(); val id = b.create("uno")
        pc.during = { pc.during = {}; b.write(id, "uno", "uno e due") }
        b.sync(pc)
        assertEquals("uno e due", b.one().text)
        assertEquals("uno e due", pc.notes.getValue(id).text)
        assertEquals(1, pc.notes.size)
    }

    @Test fun aLostAnswerThenThePcChangesTheNote() = runTest {
        val b = box(); val id = b.create("uno")
        pc.dropAnswers = 1; b.sync(pc)
        pc.edit(id, "uno, corretto dal PC")
        b.sync(pc)
        assertEquals("uno, corretto dal PC", b.one().text)
        assertEquals(1, pc.notes.size)
    }

    @Test fun theListIsReadInPagesAndGoesOnFromWhereItStopped() = runTest {
        repeat(5) { pc.edit("b000000$it", "nota $it") }
        pc.page = 2
        val b = box(); pc.offlineAfter = 2
        assertEquals(NotesOutbox.Sync.LATER, b.sync(pc))
        assertEquals("ciò che è arrivato si legge già", 4, b.notes.value.size)
        pc.offlineAfter = null
        b.sync(pc)
        assertEquals(5, b.notes.value.size)
        assertEquals("non da capo", 3, pc.log.count { it.first == CmdOp.NOTES && it.second != null } + 1)
    }

    // ------------------------------------------------------------------ doppio invio

    @Test fun twoSyncsTogetherSendOnce() = runTest {
        val b = box(); b.create("uno")
        listOf(async { b.sync(pc) }, async { b.sync(pc) }).awaitAll()
        assertEquals(1, pc.log.count { it.first == CmdOp.NOTE_PUT })
    }

    @Test fun nothingNewMeansNoTraffic() = runTest {
        val b = box(); b.create("uno"); b.sync(pc)
        val before = pc.log.size
        b.sync(pc, pc.cursor)
        assertEquals(before, pc.log.size)
        pc.edit("b0000001", "dal PC")
        b.sync(pc, pc.cursor)
        assertEquals(before + 1, pc.log.size); assertEquals(2, b.notes.value.size)
    }

    @Test fun writingTheSameTextIsNotAChange() = runTest {
        val b = box(); val id = b.create("uno"); b.sync(pc)
        val m = b.one().modified; later()
        b.write(id, "uno", "uno")
        assertEquals(m, b.one().modified); assertFalse(b.waiting)
    }

    // ------------------------------------------------------------------ conflitto

    @Test fun theSameNoteChangedOnBothSidesStaysTwice() = runTest {
        val b = box(); val id = b.create("# Caldaia\n\nFa rumore"); b.sync(pc)
        pc.offline = true
        b.write(id, "# Caldaia\n\nFa rumore", "# Caldaia\n\nFa rumore. Scritto sul Pixel")
        pc.edit(id, "# Caldaia\n\nFa rumore. Scritto sullo Yoga")
        pc.offline = false; b.sync(pc)
        assertEquals("# Caldaia\n\nFa rumore. Scritto sullo Yoga", b.text(id))
        val mine = b.notes.value.first { it.id != id }
        assertEquals("# Caldaia (dal Pixel)\n\nFa rumore. Scritto sul Pixel", mine.text)
        assertEquals(b.notes.value.associate { it.id to it.text }, pc.notes.mapValues { it.value.text })
        assertTrue(b.notes.value.all { it.where == NotesOutbox.Where.EVERYWHERE })
    }

    @Test fun theConflictSeenByReadingFirstIsTheSame() = runTest {
        val b = box(); val id = b.create("base"); b.sync(pc)
        pc.edit(id, "dallo Yoga")
        // La modifica arriva qui mentre la nostra è ancora in coda: la nostra non si copre, e parte dalla base di prima.
        pc.failPuts = true
        b.write(id, "base", "dal telefono"); b.sync(pc)
        assertEquals("dal telefono", b.text(id))
        pc.failPuts = false; b.sync(pc)
        assertEquals("dallo Yoga", b.text(id))
        assertEquals(setOf("dallo Yoga", "# Dal Pixel\n\ndal telefono"), pc.notes.values.map { it.text }.toSet())
    }

    @Test fun whoIsWritingFollowsTheirOwnTextIntoTheSecondNote() = runTest {
        val b = box(); val id = b.create("# Caldaia\n\nFa rumore"); b.sync(pc)
        pc.edit(id, "# Caldaia\n\nDallo Yoga")
        b.write(id, "# Caldaia\n\nFa rumore", "# Caldaia\n\nDal Pixel"); b.sync(pc)
        // Il foglio mostra ancora il suo testo: la lettera dopo va nella seconda nota, non sopra a quello dello Yoga.
        val w = b.write(id, "# Caldaia\n\nDal Pixel", "# Caldaia\n\nDal Pixel!")
        assertNotEquals(id, w.id)
        assertEquals("# Caldaia (dal Pixel)\n\nDal Pixel!", w.text)
        b.sync(pc)
        assertEquals("# Caldaia\n\nDallo Yoga", pc.notes.getValue(id).text)
        assertEquals("# Caldaia (dal Pixel)\n\nDal Pixel!", pc.notes.getValue(w.id).text)
        assertEquals(2, pc.notes.size)
        assertEquals(w.id, b.follow(id, "# Caldaia\n\nDal Pixel"))
        assertEquals("chi guarda il testo dello Yoga resta lì", id, b.follow(id, "# Caldaia\n\nDallo Yoga"))
    }

    @Test fun lettersTypedDuringAConflictStayInTheSecondNote() = runTest {
        val b = box(); val id = b.create("base"); b.sync(pc)
        pc.edit(id, "dallo Yoga")
        b.write(id, "base", "mio")
        pc.during = { pc.during = {}; b.write(id, "mio", "mio e ancora") }
        b.sync(pc)
        assertEquals("dallo Yoga", pc.notes.getValue(id).text)
        assertEquals("# Dal Pixel\n\nmio e ancora", pc.notes.values.first { it.id != id }.text)
        assertEquals(2, pc.notes.size)
    }

    @Test fun aLetterTypedJustAfterThePcChangedTheNoteMakesASecondOne() = runTest {
        val b = box(); val id = b.create("base"); b.sync(pc)
        pc.edit(id, "dallo Yoga"); b.sync(pc)
        // Il foglio non aveva ancora ridisegnato: la lettera partiva dal testo vecchio.
        val w = b.write(id, "base", "base!")
        assertNotEquals(id, w.id); assertEquals("dallo Yoga", b.text(id)); assertEquals("# Dal Pixel\n\nbase!", b.text(w.id))
    }

    @Test fun theSameWordsOnBothSidesAreNotAConflict() = runTest {
        val b = box(); val id = b.create("base"); b.sync(pc)
        pc.edit(id, "uguale"); b.write(id, "base", "uguale"); b.sync(pc)
        assertEquals(1, pc.notes.size); assertEquals("uguale", b.one().text); assertFalse(b.waiting)
    }

    @Test fun aNoteChangedOnThePcArrivesHere() = runTest {
        val b = box(); val id = b.create("base"); b.sync(pc)
        pc.edit(id, "dallo Yoga"); b.sync(pc)
        assertEquals("dallo Yoga", b.one().text); assertFalse(b.waiting)
    }

    @Test fun theNewLineAtTheEndStaysWhileWriting() = runTest {
        val b = box(); val id = b.create("uno"); b.write(id, "uno", "uno\n"); b.sync(pc); b.sync(pc)
        assertEquals("uno", pc.notes.getValue(id).text)
        assertEquals("il PC toglie gli a capo in fondo, il foglio no", "uno\n", b.one().text)
        assertFalse(b.waiting)
    }

    @Test fun whatThisAppDoesNotShowIsLeftAlone() = runTest {
        pc.edit("b0000001", "col colore"); pc.notes["b0000001"] = pc.notes.getValue("b0000001").copy(color = "blu", labels = listOf("casa"), from = "https://example.org")
        val b = box(); b.sync(pc)
        b.write("b0000001", "col colore", "col colore, cambiata"); b.sync(pc)
        val r = pc.notes.getValue("b0000001")
        assertEquals("blu", r.color); assertEquals(listOf("casa"), r.labels); assertEquals("https://example.org", r.from)
        val sent = ContractJson.json.parseToJsonElement(pc.log.last { it.first == CmdOp.NOTE_PUT }.second!!).jsonObject
        assertFalse("un campo assente resta com'è", listOf("color", "labels", "from").any { it in sent })
    }

    // ------------------------------------------------------------------ cancellazione

    @Test fun aDeletedNoteGoesAwayAfterTheTimeToChangeOnesMind() = runTest {
        val b = box(); val id = b.create("uno"); b.sync(pc)
        b.delete(id)
        assertEquals(emptyList<NotesOutbox.Note>(), b.notes.value)
        assertEquals(NotesOutbox.Sync.LATER, b.sync(pc)); assertEquals(1, pc.notes.size)
        later(NotesOutbox.UNDO_S + 1); b.sync(pc)
        assertEquals(0, pc.notes.size); assertFalse(b.waiting)
    }

    @Test fun undoBringsItBack() = runTest {
        val b = box(); val id = b.create("uno"); b.sync(pc)
        b.delete(id); b.restore(id); later(60); b.sync(pc)
        assertEquals("uno", b.one().text); assertEquals(1, pc.notes.size)
    }

    @Test fun deletedOfflineAndNeverArrivedLeavesNothing() = runTest {
        val b = box(); val id = b.create("uno"); b.delete(id); later(60)
        b.sync(pc)
        assertEquals(0, pc.log.count { it.first == CmdOp.NOTE_PUT || it.first == CmdOp.NOTE_DELETE }); assertFalse(b.waiting)
        assertEquals(emptyList<NotesOutbox.Note>(), box(File(tmp.root, "note")).notes.value)
    }

    @Test fun deletedAfterALostAnswerIsDeletedThereToo() = runTest {
        val b = box(); val id = b.create("uno"); pc.dropAnswers = 1; b.sync(pc)
        b.delete(id); later(60); b.sync(pc)
        assertEquals(0, pc.notes.size); assertEquals(emptyList<NotesOutbox.Note>(), b.notes.value)
    }

    @Test fun deletedHereButChangedThereComesBack() = runTest {
        val b = box(); val id = b.create("uno"); b.sync(pc)
        b.delete(id); pc.edit(id, "uno, cambiata dal PC"); later(60); b.sync(pc)
        assertEquals("uno, cambiata dal PC", b.one().text); assertEquals(1, pc.notes.size)
    }

    @Test fun deletedOnThePcGoesAwayHere() = runTest {
        val b = box(); val id = b.create("uno"); b.sync(pc); pc.remove(id); b.sync(pc)
        assertEquals(emptyList<NotesOutbox.Note>(), b.notes.value)
    }

    @Test fun deletedOnThePcWhileWritingHereComesBackWithItsId() = runTest {
        val b = box(); val id = b.create("uno"); b.sync(pc)
        pc.remove(id); b.write(id, "uno", "uno e due"); b.sync(pc)
        assertEquals("uno e due", pc.notes.getValue(id).text); assertEquals("uno e due", b.one().text)
        // E quando la cancellazione è già arrivata qui, col foglio ancora aperto.
        pc.remove(id); b.sync(pc); assertEquals(0, b.notes.value.size)
        val w = b.write(id, "uno e due", "uno e due e tre"); b.sync(pc)
        assertEquals("uno e due e tre", pc.notes.getValue(w.id).text)
    }

    @Test fun readingEverythingAgainDropsOnlyWhatThePcHadAndHasNoMore() = runTest {
        val b = box(); val kept = b.create("resta"); val gone = b.create("sparita"); b.sync(pc)
        val mine = b.create("ancora in coda")
        pc.remove(gone); pc.newEpoch(); pc.failPuts = true; pc.page = 1
        b.sync(pc)
        assertEquals(setOf(kept, mine), b.notes.value.map { it.id }.toSet())
    }

    @Test fun aFullReadingInterruptedStillFindsWhatIsGone() = runTest {
        val dir = File(tmp.root, "note"); val b = box(dir)
        val gone = b.create("sparita"); repeat(3) { b.create("resta $it") }; b.sync(pc)
        pc.remove(gone); pc.newEpoch(); pc.page = 1; pc.offlineAfter = 2
        b.sync(pc)
        assertEquals("a metà non si cancella niente", 4, b.notes.value.size)
        pc.offlineAfter = null
        val again = box(dir); again.sync(pc)
        assertEquals(3, again.notes.value.size)
    }

    // ------------------------------------------------------------------ rifiuti

    @Test fun aRefusedNoteStaysHereWithTheReason() = runTest {
        val b = box(); val id = b.create("x".repeat(20)); pc.refuse = "note: il testo supera i 10 caratteri"
        b.sync(pc)
        assertEquals(NotesOutbox.Where.REFUSED, b.one().where); assertEquals("note: il testo supera i 10 caratteri", b.one().refused)
        assertFalse("rimandarla uguale non serve", b.waiting)
        val before = pc.log.count { it.first == CmdOp.NOTE_PUT }; b.sync(pc)
        assertEquals(before, pc.log.count { it.first == CmdOp.NOTE_PUT })
        pc.refuse = null; b.write(id, "x".repeat(20), "corta"); b.sync(pc)
        assertEquals("corta", pc.notes.getValue(id).text); assertNull(b.one().refused)
    }

    @Test fun oneThatCannotGoDoesNotStopTheOthers() = runTest {
        val b = box(); b.create("prima"); later(); b.create("seconda")
        pc.busy = { it.contains("prima") }
        assertEquals(NotesOutbox.Sync.LATER, b.sync(pc))
        assertEquals(listOf("seconda"), pc.notes.values.map { it.text })
        pc.busy = { false }; b.sync(pc); assertEquals(2, pc.notes.size)
    }

    @Test fun aLockedNoteIsNeverWrittenOver() = runTest {
        pc.edit("b0000001", "lunghissima"); pc.notes["b0000001"] = pc.notes.getValue("b0000001").copy(locked = true)
        val b = box(); b.sync(pc)
        assertTrue(b.one().locked)
        val w = b.write("b0000001", "lunghissima", "lunghissima!"); b.sync(pc)
        assertNotEquals("b0000001", w.id); assertEquals("lunghissima", pc.notes.getValue("b0000001").text)
    }

    @Test fun charactersThatCannotGoInAFileAreCleaned() = runTest {
        val b = box(); val id = b.create("a\u0000b\uD83Dc 😀"); b.sync(pc)
        assertEquals("ab\uFFFDc 😀", pc.notes.getValue(id).text); assertFalse(b.waiting)
    }

    // ------------------------------------------------------------------ immagini

    @Test fun imagesGoWithTheirNoteAndStayReadableHere() = runTest {
        val b = box(); pc.offline = true
        val id = b.create("Targhetta", images = listOf(NotesOutbox.Pic("image/jpeg", byteArrayOf(1, 2, 3))))
        val name = b.one().images.single()
        assertTrue(name.endsWith(".jpg")); assertTrue(b.one().text.contains("![](allegati/$id/$name)"))
        assertArrayEquals(byteArrayOf(1, 2, 3), b.image(id, name)!!.readBytes())
        b.sync(pc); pc.offline = false; b.sync(pc)
        assertArrayEquals(byteArrayOf(1, 2, 3), pc.files.getValue("$id/$name"))
        assertFalse(b.waiting); assertEquals("anche dopo", 3, b.image(id, name)!!.readBytes().size)
        assertEquals("una volta sola", 1, pc.uploads)
    }

    @Test fun moreThanFiveImagesGoInMoreTrips() = runTest {
        val b = box(); val id = b.create("Tante", images = List(7) { NotesOutbox.Pic("image/png", byteArrayOf(it.toByte())) })
        b.sync(pc)
        assertEquals(7, pc.files.keys.count { it.startsWith("$id/") }); assertEquals(1, pc.notes.size); assertFalse(b.waiting)
        assertTrue(pc.attached.all { it <= 5 })
    }

    @Test fun anImageThatExpiredOnTheWayIsSentAgain() = runTest {
        val b = box(); pc.dropBefore = 1
        val id = b.create("Con foto", images = listOf(NotesOutbox.Pic("image/png", byteArrayOf(9))))
        b.sync(pc); pc.shares.clear()   // il comando non era arrivato, e intanto l'immagine sul bus è scaduta
        b.sync(pc)
        assertEquals(1, pc.files.keys.count { it.startsWith("$id/") }); assertFalse(b.waiting)
    }

    @Test fun anImageTakenAwayBeforeLeavingIsNotSent() = runTest {
        val b = box(); val id = b.create("Con foto", images = listOf(NotesOutbox.Pic("image/png", byteArrayOf(9))))
        b.write(id, b.one().text, "Senza foto"); b.sync(pc)
        assertEquals(0, pc.uploads); assertEquals("Senza foto", pc.notes.getValue(id).text); assertFalse(b.waiting)
    }

    @Test fun anImageOfThePcIsFetchedOnceAndKept() = runTest {
        pc.edit("b0000001", "Con foto\n![](allegati/b0000001/uno%20due.png)"); pc.files["b0000001/uno due.png"] = byteArrayOf(5, 6)
        pc.notes["b0000001"] = pc.notes.getValue("b0000001").copy(files = listOf(NoteFile("uno due.png", 2, "image/png")))
        val b = box(); b.sync(pc)
        assertNull(b.image("b0000001", "uno due.png"))
        assertTrue(b.fetch("b0000001", "uno due.png", pc)); pc.offline = true
        assertArrayEquals(byteArrayOf(5, 6), b.image("b0000001", "uno due.png")!!.readBytes())
    }

    @Test fun anImageNameNeverLeavesTheFolder() = runTest {
        val b = box()
        for (bad in listOf("../fuori.png", "a/b.png", "..", ".", "", "a\\b.png")) { assertNull(b.image("b0000001", bad)); assertFalse(b.fetch("b0000001", bad, pc)) }
        assertNull(b.image("../../x", "a.png"))
        pc.edit("b0000001", "buona"); pc.notes["../../fuori"] = NoteRow("../../fuori", "x", text = "cattiva"); pc.touch("../../fuori")
        b.sync(pc)
        assertEquals("un id che non è di otto cifre non diventa un file", listOf("b0000001"), b.notes.value.map { it.id })
    }

    @Test fun theImagesFollowTheTextIntoTheSecondNote() = runTest {
        val b = box(); val id = b.create("base"); b.sync(pc); pc.edit(id, "dallo Yoga")
        b.addImage(id, "base", NotesOutbox.Pic("image/png", byteArrayOf(7)))
        b.sync(pc)
        val mine = b.notes.value.first { it.id != id }
        assertTrue(mine.text.contains("allegati/${mine.id}/")); assertFalse(mine.text.contains("allegati/$id/"))
        assertArrayEquals(byteArrayOf(7), b.image(mine.id, mine.images.single())!!.readBytes())
        assertArrayEquals(byteArrayOf(7), pc.files.getValue("${mine.id}/${mine.images.single()}"))
    }

    @Test fun aNoteWithImagesDeletedOnThePcComesBackWithThem() = runTest {
        val b = box(); val id = b.create("Con foto", images = listOf(NotesOutbox.Pic("image/png", byteArrayOf(9)))); b.sync(pc)
        val name = b.one().images.single()
        pc.remove(id); pc.files.clear(); pc.failPuts = true
        b.write(id, b.one().text, "Ancora\n\n![](allegati/$id/$name)"); b.sync(pc)
        pc.failPuts = false; b.sync(pc); b.sync(pc)
        assertArrayEquals(byteArrayOf(9), pc.files["$id/$name"])
    }

    // ------------------------------------------------------------------ l'elenco

    @Test fun theLastWrittenIsOnTop() = runTest {
        val b = box(); val a = b.create("a"); later(); val c = b.create("c"); assertEquals(listOf(c, a), b.notes.value.map { it.id })
        later(); b.write(a, "a", "a!"); assertEquals(listOf(a, c), b.notes.value.map { it.id })
    }

    /** Il PC con le regole di `cm-notes.py`. */
    // ------------------------------------------------------------------ la data (1.199, app-note-date-31-12)

    private val dentist = NoteDate("2027-01-14T15:00", "2027-01-14T16:00")
    private fun NotesOutbox.date(id: String) = notes.value.first { it.id == id }.date
    private fun puts() = pc.log.filter { it.first == CmdOp.NOTE_PUT }.map { ContractJson.json.parseToJsonElement(it.second!!).jsonObject }
    private val five = setOf("when", "end", "repeat", "amount", "done")

    @Test fun aDateWrittenOfflineStaysAndArrives() = runTest {
        val dir = File(tmp.root, "note"); val b = box(dir); pc.offline = true
        val id = b.create("Dentista", date = dentist); b.sync(pc)
        val again = box(dir)
        assertEquals(dentist, again.date(id))
        pc.offline = false; again.sync(pc)
        assertEquals(dentist, pc.notes.getValue(id).date); assertEquals(dentist, again.date(id)); assertFalse(again.waiting)
        assertEquals("solo ciò che c'è", setOf("when", "end"), puts().single().keys intersect five)
    }

    @Test fun changingTheTextDoesNotTouchTheDate() = runTest {
        val b = box(); pc.edit("7f3a9c21", "Dentista"); pc.date("7f3a9c21", dentist); b.sync(pc)
        b.write("7f3a9c21", "Dentista", "Dentista\nPortare la lastra"); b.sync(pc)
        assertEquals(emptySet<String>(), puts().single().keys intersect five)
        assertEquals(dentist, pc.notes.getValue("7f3a9c21").date)
    }

    @Test fun onlyWhatChangedIsSentAndNullTakesAway() = runTest {
        val b = box(); val id = b.create("Dentista", date = dentist.copy(amount = "80 €")); b.sync(pc)
        later(); b.plan(id, b.date(id), dentist); b.sync(pc)
        val o = puts().last()
        assertEquals(setOf("amount"), o.keys intersect five); assertEquals(JsonNull, o["amount"])
        assertEquals(dentist, pc.notes.getValue(id).date); assertEquals(dentist, b.date(id)); assertFalse(b.waiting)
    }

    @Test fun aDateMovedOnThePcArrivesHere() = runTest {
        val b = box(); val id = b.create("Dentista", date = dentist); b.sync(pc)
        pc.date(id, NoteDate("2027-01-15")); b.sync(pc)
        assertEquals(NoteDate("2027-01-15"), b.date(id)); assertEquals(1, b.notes.value.size)
    }

    @Test fun aDateChangedDuringTheSendingGoesAfter() = runTest {
        val b = box(); val id = b.create("Dentista", date = dentist)
        pc.during = { pc.during = {}; b.plan(id, dentist, dentist.copy(done = listOf("2027-01-02"))) }
        b.sync(pc)
        assertEquals(listOf("2027-01-02"), pc.notes.getValue(id).date.done); assertEquals(1, pc.notes.size)
        assertEquals(setOf("done"), puts().last().keys intersect five)
    }

    @Test fun aLostAnswerDoesNotForgetTheDate() = runTest {
        val b = box(); val id = b.create("Dentista"); b.sync(pc)
        // Le parole sul PC sono le stesse di qui, la data no: non è la risposta persa.
        pc.dropBefore = 1; b.plan(id, NoteDate(), dentist); b.sync(pc)
        pc.failPuts = true; pc.touch(id); b.sync(pc)
        assertEquals(dentist, b.date(id)); assertTrue(b.waiting)
        pc.failPuts = false; b.sync(pc)
        assertEquals(dentist, pc.notes.getValue(id).date); assertFalse(b.waiting)
    }

    @Test fun bothNotesOfAConflictKeepTheirDate() = runTest {
        val b = box(); val id = b.create("Dentista", date = dentist); b.sync(pc)
        pc.date(id, NoteDate("2027-01-20T09:00")); b.plan(id, dentist, NoteDate("2027-01-21T11:00")); b.sync(pc)
        val second = b.notes.value.single { it.id != id }
        assertEquals("2027-01-20T09:00", b.date(id).on); assertEquals("2027-01-21T11:00", second.date.on)
        assertEquals(b.notes.value.associate { it.id to it.date }, pc.notes.mapValues { it.value.date })
    }

    @Test fun theSecondNoteOfALetterTypedLateKeepsTheDate() = runTest {
        val b = box(); val id = b.create("base", date = dentist); b.sync(pc); pc.edit(id, "dallo Yoga"); b.sync(pc)
        val w = b.write(id, "base", "base!"); b.sync(pc)
        assertNotEquals(id, w.id); assertEquals(dentist, pc.notes.getValue(w.id).date)
    }

    @Test fun deletedOnThePcWhileMovingItComesBackWithItsDate() = runTest {
        val b = box(); val id = b.create("Dentista", date = dentist); b.sync(pc)
        pc.remove(id); pc.failPuts = true; b.plan(id, dentist, dentist.copy(amount = "80 €")); b.sync(pc)
        pc.failPuts = false; b.sync(pc)
        assertEquals(dentist.copy(amount = "80 €"), pc.notes.getValue(id).date)
    }

    /** La 0.2.2756 leggeva le note senza le chiavi nuove e segnava di averle lette: il cursore da solo non le farebbe tornare. */
    @Test fun theDatesThatTheVersionBeforeDidNotReadArrive() = runTest {
        val dir = File(tmp.root, "note"); val b = box(dir); pc.edit("7f3a9c21", "Dentista"); b.sync(pc)
        File(dir, "indice").writeText("{\"cursor\": \"${pc.cursor}\"}")
        pc.notes["7f3a9c21"] = pc.notes.getValue("7f3a9c21").with(dentist)
        val now = box(dir); now.sync(pc, pc.cursor)
        assertEquals(dentist, now.date("7f3a9c21"))
        val reads = pc.log.size; box(dir).sync(pc, pc.cursor)
        assertEquals("una volta sola", reads, pc.log.size)
    }

    private class FakePc : NotesOutbox.Link {
        val notes = linkedMapOf<String, NoteRow>()
        val files = mutableMapOf<String, ByteArray>()
        val shares = mutableMapOf<String, Pair<String, ByteArray>>()
        val log = mutableListOf<Pair<CmdOp, String?>>()
        val attached = mutableListOf<Int>()
        var uploads = 0
        var offline = false; var dropAnswers = 0; var dropBefore = 0; var failPuts = false; var refuse: String? = null; var page = 100; var offlineAfter: Int? = null
        var busy: (String) -> Boolean = { false }
        var during: () -> Unit = {}
        private val seqs = linkedMapOf<String, Int>(); private val gone = mutableSetOf<String>(); private val puts = mutableMapOf<String, NoteAck>()
        private var seq = 0; private var epoch = "c41f09aa"; private var reads = 0
        val cursor get() = "$epoch.$seq"
        private fun rev(r: NoteRow) = Integer.toHexString((listOf(r.text, r.color, r.labels, r.from) + listOf(r.date).filter { it != NoteDate() }).hashCode())
        fun date(id: String, d: NoteDate) = save(notes.getValue(id).with(d))
        fun touch(id: String) { seqs[id] = ++seq }
        private fun save(r: NoteRow) { notes[r.id] = r.copy(rev = rev(r)); gone -= r.id; touch(r.id) }
        fun edit(id: String, text: String) = save((notes[id] ?: NoteRow(id, "", created = "2026-12-01T10:00:00+01:00", writtenOn = "yoga")).copy(text = text, modified = "2026-12-31T19:00:00+01:00"))
        fun remove(id: String) { notes -= id; gone += id; touch(id) }
        fun newEpoch() { epoch = "d52a10bb"; gone.clear(); seqs.keys.retainAll(notes.keys) }

        override suspend fun upload(mime: String, bytes: ByteArray, name: String): String? {
            if (offline) return null
            uploads++; val id = "share$uploads"; shares[id] = name to bytes; return id
        }

        override suspend fun file(path: String): ByteArray? = if (offline) null else files[path.removePrefix("note:")]

        override suspend fun send(op: CmdOp, arg: String?): CmdResult? {
            if (offline) return null
            if (op == CmdOp.NOTE_PUT && dropBefore > 0) { dropBefore--; return null }
            if (op == CmdOp.NOTES) { offlineAfter?.let { if (reads >= it) return null }; reads++ }
            log += op to arg
            val r = when (op) {
                CmdOp.NOTES -> ok(ContractJson.json.encodeToString(NotesPage.serializer(), changes(arg)))
                CmdOp.NOTE_PUT -> { val a = put(arg!!); during(); a }
                CmdOp.NOTE_DELETE -> {
                    val o = ContractJson.json.parseToJsonElement(arg!!).jsonObject; val id = o.str("id")!!; val old = notes[id]
                    when {
                        old == null -> ack(NoteAck(id, deleted = true))
                        old.rev != o.str("base") -> ack(NoteAck(id, old.rev, conflict = true))
                        else -> { remove(id); ack(NoteAck(id, deleted = true)) }
                    }
                }
                else -> error("$op")
            }
            if (op != CmdOp.NOTES && dropAnswers > 0) { dropAnswers--; return null }
            return r
        }

        private fun ok(t: String) = CmdResult("x", true, t, 0)
        private fun ack(a: NoteAck) = ok(ContractJson.json.encodeToString(NoteAck.serializer(), a))
        private fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.contentOrNull

        private fun put(arg: String): CmdResult {
            puts[arg]?.let { return ack(it) }
            val o = ContractJson.json.parseToJsonElement(arg).jsonObject
            val text = o.str("text")!!.trimEnd('\r', '\n')
            if (failPuts || busy(text)) return CmdResult("x", false, "note: riprova", 0, retry = true)
            refuse?.let { return CmdResult("x", false, it, 0) }
            check(o.str("id")!!.matches(Regex("[0-9a-f]{8}"))) { "id" }
            check(o.str("written_on") == "pixel" && OffsetDateTime.parse(o.str("modified")) != null)
            val attach = (o["attach"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty().also { if (it.isNotEmpty()) attached += it.size }
            val pics = attach.map { shares[it] ?: return CmdResult("x", false, "note: l'immagine non è arrivata, rimandala", 0) }
            var id = o.str("id")!!; val old = notes[id]
            var row = (old ?: NoteRow(id, "", created = o.str("created"))).copy(text = text, modified = o.str("modified"), writtenOn = "pixel")
            if ("color" in o) row = row.copy(color = o.str("color"))
            if ("from" in o) row = row.copy(from = o.str("from"))
            if ("labels" in o) row = row.copy(labels = o.getValue("labels").jsonArray.map { it.jsonPrimitive.content })
            val keys = o.filterKeys { it in setOf("when", "end", "repeat", "amount", "done") }
            if (keys.any { (k, v) -> v !is JsonNull && !(if (v is JsonArray) v.all { fits("day", it.jsonPrimitive.content) } else fits(k, v.jsonPrimitive.content)) }) return CmdResult("x", false, "note: un campo non è nella forma giusta", 0)
            row = row.with(row.date.with(JsonObject(keys)))
            val conflict = old != null && (old.locked || (old.rev != o.str("base") && old.rev != rev(row)))
            if (conflict) {
                val second = "e" + "%07x".format(arg.hashCode() and 0xfffffff)
                val lines = text.split("\n").toMutableList()
                val named = if (lines[0].startsWith("# ")) { lines[0] += " (dal Pixel)"; lines.joinToString("\n") } else "# Dal Pixel\n\n$text"
                row = row.copy(id = second, text = named.replace("allegati/$id/", "allegati/$second/"), locked = false); id = second
            }
            pics.forEach { (name, bytes) -> files["$id/$name"] = bytes }
            row = row.copy(files = files.keys.filter { it.startsWith("$id/") }.map { NoteFile(it.substringAfter('/')) })
            if (old == null || conflict || rev(row) != old.rev || pics.isNotEmpty()) save(row)
            return NoteAck(id, notes.getValue(id).rev, conflict).also { puts[arg] = it }.let(::ack)
        }

        /** Le forme che il relay accetta, le sue stesse espressioni. */
        private fun fits(k: String, v: String) = when (k) {
            "repeat" -> Regex("ogni (?:giorno|settimana|mese|anno|(?:[2-9]|[1-9][0-9]{1,2}) (?:giorni|settimane|mesi|anni))")
            "amount" -> Regex("[0-9]{1,9}(?:,[0-9]{2})? €")
            "day" -> Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")
            else -> Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}(?:T(?:[01][0-9]|2[0-3]):[0-5][0-9])?" + if (k == "when") "|[0-9]{4}-W[0-9]{2}" else "")
        }.matches(v)

        private fun changes(c: String?): NotesPage {
            val full = c == null || c.substringBefore('.') != epoch
            val since = if (full) 0 else c!!.substringAfter('.').toInt()
            val all = seqs.entries.sortedBy { it.value }.filter { it.value > since && !(full && it.key in gone) }
            val now = all.take(page)
            val more = all.size > page
            return NotesPage(if (more) "$epoch.${now.last().value}" else cursor, more, full, now.map { (id, _) -> if (id in gone) NoteRow(id, "x", deleted = true) else notes.getValue(id) })
        }
    }
}
