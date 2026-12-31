package it.pixelbox.cmwatch.contract

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Contratto 1.198 (app-note-31-12): quante note e da dove rileggerle. Mai titoli né testi nello stato. */
@Serializable data class NotesState(val cursor: String, val count: Int = 0)

@Serializable data class NoteFile(val name: String, val size: Long = 0, val mime: String? = null)

/** Una nota come la dà il PC; [text] è Markdown senza intestazione. [locked]: troppo lunga o non leggibile come testo, solo da leggere. */
@Serializable data class NoteRow(
    val id: String, val rev: String, val created: String? = null, val modified: String? = null,
    @SerialName("written_on") val writtenOn: String? = null, val color: String? = null, val labels: List<String> = emptyList(),
    val from: String? = null, val files: List<NoteFile> = emptyList(), val deleted: Boolean = false, val locked: Boolean = false,
    val text: String? = null,
)

/** [full]: si riparte da tutto; a [more] false una nota che c'è qui e non è arrivata è stata cancellata. */
@Serializable data class NotesPage(val cursor: String, val more: Boolean = false, val full: Boolean = false, val notes: List<NoteRow> = emptyList())

/** La risposta di `note_put` e `note_delete`; con [conflict] di `note_put`, [id] è quello della seconda nota. */
@Serializable data class NoteAck(val id: String, val rev: String? = null, val conflict: Boolean = false, val deleted: Boolean = false)
