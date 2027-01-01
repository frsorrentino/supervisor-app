package it.pixelbox.cmwatch.contract

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Contratto 1.198 (app-note-31-12): quante note e da dove rileggerle. Mai titoli né testi nello stato. */
@Serializable data class NotesState(val cursor: String, val count: Int = 0)

@Serializable data class NoteFile(val name: String, val size: Long = 0, val mime: String? = null)

/** Una nota come la dà il PC; [text] è Markdown senza intestazione. [locked]: troppo lunga o non leggibile come testo, solo da leggere. */
@Serializable data class NoteRow(
    val id: String, val rev: String, val created: String? = null, val modified: String? = null,
    @SerialName("written_on") val writtenOn: String? = null, val color: String? = null, val labels: List<String> = emptyList(),
    val from: String? = null, val files: List<NoteFile> = emptyList(), val deleted: Boolean = false, val locked: Boolean = false,
    val text: String? = null,
    @SerialName("when") val on: String? = null, val end: String? = null, val repeat: String? = null, val amount: String? = null, val done: List<String> = emptyList(),
) {
    val date: NoteDate get() = NoteDate(on, end, repeat, amount, done)
    fun with(d: NoteDate) = copy(on = d.on, end = d.end, repeat = d.repeat, amount = d.amount, done = d.done)
}

/** [full]: si riparte da tutto; a [more] false una nota che c'è qui e non è arrivata è stata cancellata. */
@Serializable data class NotesPage(val cursor: String, val more: Boolean = false, val full: Boolean = false, val notes: List<NoteRow> = emptyList())

/** La risposta di `note_put` e `note_delete`; con [conflict] di `note_put`, [id] è quello della seconda nota. */
@Serializable data class NoteAck(val id: String, val rev: String? = null, val conflict: Boolean = false, val deleted: Boolean = false)

/**
 * La data di una nota (contratto 1.199, app-note-date-31-12), com'è scritta nel file: [on] un giorno, un giorno e un'ora o una settimana.
 * Scritta a mano può essere qualsiasi cosa: chi la legge è [it.pixelbox.cmwatch.rules.NoteAgenda].
 */
@Serializable data class NoteDate(
    @SerialName("when") val on: String? = null, val end: String? = null, val repeat: String? = null, val amount: String? = null, val done: List<String> = emptyList(),
) {
    private fun keys(): Map<String, JsonElement> = mapOf(
        "when" to JsonPrimitive(on), "end" to JsonPrimitive(end), "repeat" to JsonPrimitive(repeat), "amount" to JsonPrimitive(amount),
        "done" to if (done.isEmpty()) JsonNull else JsonArray(done.map(::JsonPrimitive)),
    )

    /** Le chiavi da mandare: solo quelle diverse da [old]; null = tolta. */
    fun changedFrom(old: NoteDate): Map<String, JsonElement> { val was = old.keys(); return keys().filter { (k, v) -> was[k] != v } }

    /** Questa data con [keys] cambiate; una chiave assente resta com'è. */
    fun with(keys: Map<String, JsonElement>): NoteDate {
        fun one(k: String, was: String?) = if (k in keys) (keys[k] as? JsonPrimitive)?.contentOrNull else was
        return NoteDate(
            one("when", on), one("end", end), one("repeat", repeat), one("amount", amount),
            if ("done" in keys) (keys["done"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty() else done,
        )
    }
}
