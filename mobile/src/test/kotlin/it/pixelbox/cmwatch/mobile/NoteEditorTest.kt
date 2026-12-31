package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.snapshots.Snapshot
import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.data.NotesOutbox
import it.pixelbox.cmwatch.mobile.notes.NoteEditor
import it.pixelbox.cmwatch.rules.NoteBlocks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.TestRule
import org.junit.runners.model.Statement

/** app-note-31-12: il foglio aperto salva ogni lettera, e se la nota cambia sotto non perde né il suo testo né quello del PC. */
@OptIn(ExperimentalCoroutinesApi::class)
class NoteEditorTest {
    @get:Rule val tmp = TemporaryFolder()
    /** Il foglio tiene stato di Compose: qui vive in uno snapshot suo che poi si butta, se no le prove di schermata dopo questa non vedono più i loro cambi. */
    @get:Rule val apart = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() { val s = Snapshot.takeMutableSnapshot(); try { s.enter { base.evaluate() } } finally { s.dispose() } }
        }
    }
    private val box by lazy { NotesOutbox(tmp.root, copyWords = { "dal Pixel" }) }
    /** Il disco è un passo dietro alle dita: le scritture partono solo con [ts].advanceUntilIdle(). */
    private val ts = TestScope(StandardTestDispatcher())
    private val main = CoroutineScope(UnconfinedTestDispatcher(ts.testScheduler))
    private fun open(id: String) = NoteEditor(box, id, main, StandardTestDispatcher(ts.testScheduler))
    private fun NoteEditor.type(t: String, i: Int = 0) = change(doc.edit(doc.blocks[i].key, t, t.length))
    private fun text(id: String) = box.notes.value.first { it.id == id }.text

    /** La nota sul PC cambia: arriva con la lettura, come dal relay. */
    private fun fromPc(id: String, text: String, rev: String) = runBlocking {
        box.sync(object : NotesOutbox.Link {
            override suspend fun send(op: CmdOp, arg: String?) = CmdResult("x", true, when (op) {
                CmdOp.NOTES -> """{"cursor":"c41f09aa.$rev","more":false,"full":false,"notes":[{"id":"$id","rev":"$rev","modified":"2026-12-31T19:00:00+01:00","text":${kotlinx.serialization.json.JsonPrimitive(text)}}]}"""
                else -> """{"id":"$id","rev":"r$rev"}"""
            }, 0)
            override suspend fun upload(mime: String, bytes: ByteArray, name: String) = "s"
            override suspend fun file(path: String): ByteArray? = null
        })
    }

    @Test fun everyLetterIsSavedInOrder() {
        val id = box.create("# Spesa\n\nPa"); val e = open(id)
        e.type("Pan"); e.type("Pane"); e.title("La spesa"); e.type("Pane e")
        ts.advanceUntilIdle()
        assertEquals("# La spesa\n\nPane e", text(id)); assertEquals(1, box.notes.value.size)
    }

    @Test fun enterInTheTitleMovesTheRestToTheBody() {
        val id = box.create("# Spesa\n\nPane"); val e = open(id)
        e.title("Spe\nsa"); ts.advanceUntilIdle()
        assertEquals("Spe", e.sheet.title); assertEquals("# Spe\n\nsa\nPane", text(id)); assertEquals(e.doc.blocks[0].key, e.doc.focus?.key)
    }

    @Test fun theChangeOfThePcShowsWhileReading() {
        val id = box.create("prima"); val e = open(id); fromPc(id, "prima", "1"); fromPc(id, "# Dal PC\n\ndopo", "2")
        assertTrue(e.refresh(box.notes.value)); assertEquals("Dal PC", e.sheet.title); assertEquals("dopo", e.doc.text())
        e.type("dopo!"); ts.advanceUntilIdle(); assertEquals("# Dal PC\n\ndopo!", text(id)); assertEquals(1, box.notes.value.size)
    }

    @Test fun lettersTypedOverAChangeOfThePcGoInTheSecondNoteWithTheSheet() {
        val id = box.create("prima"); val e = open(id); fromPc(id, "prima", "1")
        e.type("prima, mia"); fromPcWhileWriting(id)
        e.type("prima, mia e ancora")
        ts.advanceUntilIdle()
        assertNotEquals(id, e.id); assertEquals("dal PC", text(id))
        assertEquals("# Dal Pixel\n\nprima, mia e ancora", text(e.id)); assertEquals(text(e.id), e.text)
        assertEquals("due note e non tre", 2, box.notes.value.size)
        e.type("e poi", 0); ts.advanceUntilIdle(); assertEquals("# Dal Pixel\n\ne poi", text(e.id)); assertEquals(2, box.notes.value.size)
    }
    /** La lettura del PC passa davanti alla lettera ancora da scrivere. */
    private fun fromPcWhileWriting(id: String) = fromPc(id, "dal PC", "2")

    @Test fun anImageAddedWhileTypingLosesNothing() {
        val id = box.create("testo"); val e = open(id)
        e.add(listOf(NotesOutbox.Pic("image/png", byteArrayOf(1)), NotesOutbox.Pic("image/png", byteArrayOf(2))))
        e.type("testo e altro")
        ts.advanceUntilIdle()
        val n = box.notes.value.single()
        assertEquals(2, n.images.size); assertTrue(n.text, n.text.startsWith("testo e altro\n\n![](")); assertEquals(n.text, e.text)
    }

    @Test fun aNoteDeletedOnThePcClosesTheSheetOnlyIfNothingWasTyped() {
        val id = box.create("uno"); val e = open(id); ts.advanceUntilIdle()
        box.delete(id); assertFalse(e.refresh(box.notes.value)); box.restore(id)
        e.type("uno e due"); assertTrue(e.refresh(emptyList())); ts.advanceUntilIdle(); assertEquals("uno e due", text(id))
    }

    @Test fun theListButtonFollowsTheCursor() {
        val id = box.create("Pane\nLimoni"); val e = open(id); e.cursor = NoteBlocks.Place(e.doc.blocks[0].key, 7)
        e.change(e.cursor!!.let { e.doc.box(it.key, it.cursor) }); ts.advanceUntilIdle()
        assertEquals("Pane\n- [ ] Limoni", text(id))
    }
}
