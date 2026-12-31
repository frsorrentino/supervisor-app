package it.pixelbox.cmwatch.contract

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Contratto 1.198 (app-note-31-12): la fixture del relay, la stessa byte per byte. */
class NotesContractTest {
    private val fx = ContractJson.json.parseToJsonElement(File("../contract/notes-sample.json").readText()).jsonObject
    private fun result(n: Int): CmdResult = ContractJson.decodeResult(fx.getValue("results").jsonArray.first { it.jsonObject.getValue("id").jsonPrimitive.content.endsWith("$n") }.toString())
    private fun cmd(n: Int): JsonObject = fx.getValue("cmds").jsonArray.first { it.jsonObject.getValue("id").jsonPrimitive.content.endsWith("$n") }.jsonObject

    @Test fun theStateSaysHowManyAndFromWhere() {
        val s = ContractJson.json.decodeFromString(NotesState.serializer(), fx.getValue("state").jsonObject.getValue("notes").toString())
        assertEquals(NotesState("c41f09aa.17", 1), s)
    }

    @Test fun theOpsHaveTheNamesOfTheContract() {
        assertEquals(CmdOp.NOTES, ContractJson.json.decodeFromString(CmdOp.serializer(), cmd(1980).getValue("op").toString()))
        assertEquals(CmdOp.NOTE_PUT, ContractJson.json.decodeFromString(CmdOp.serializer(), cmd(1981).getValue("op").toString()))
        assertEquals(CmdOp.NOTE_DELETE, ContractJson.json.decodeFromString(CmdOp.serializer(), cmd(1984).getValue("op").toString()))
    }

    @Test fun aPageOfNotes() {
        val p = ContractJson.decodeNotes(result(1980).text)
        assertTrue(p.full); assertFalse(p.more); assertEquals("c41f09aa.17", p.cursor)
        val n = p.notes.single()
        assertEquals("7f3a9c21", n.id); assertEquals("5b1d0c7e42aa", n.rev); assertEquals("verde", n.color); assertEquals(listOf("casa"), n.labels)
        assertEquals("pixel", n.writtenOn); assertEquals(NoteFile("targhetta.png", 48211, "image/png"), n.files.single())
        assertTrue(n.text!!.startsWith("# Caldaia")); assertFalse(n.deleted); assertFalse(n.locked)
        val gone = ContractJson.decodeNotes(result(1983).text).notes.single()
        assertTrue(gone.deleted); assertNull(gone.text)
    }

    @Test fun theAnswersOfPutAndDelete() {
        assertEquals(NoteAck("7f3a9c21", "5b1d0c7e42aa"), ContractJson.decodeNoteAck(result(1981).text))
        assertEquals(NoteAck("e07b55d1", "91fe6b20c8d4", conflict = true), ContractJson.decodeNoteAck(result(1982).text))
        assertEquals(NoteAck("7f3a9c21", deleted = true), ContractJson.decodeNoteAck(result(1984).text))
        assertTrue(ContractJson.decodeNoteAck(result(1985).text).conflict)
    }

    @Test fun aRefusalSaysIfTryingAgainHelps() {
        assertFalse(result(1986).ok); assertFalse(result(1986).retry)
        assertFalse(result(1987).ok); assertTrue(result(1987).retry)
    }
}
