package it.pixelbox.cmwatch.data

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.rules.NoteAgenda
import kotlinx.serialization.Serializable
import java.io.File
import java.time.LocalDateTime
import java.time.ZonedDateTime

/**
 * L'avviso all'ora di un impegno (app-note-date-31-12). Lo decide il telefono con la sua copia delle note: né rete né PC. Su [file] sta che cosa
 * si aspetta e che cosa è già suonato, solo id e ore: così ogni avviso arriva una volta sola, anche se il telefono si riavvia, e uno mancato a
 * telefono spento arriva alla riaccensione. [check] si chiama quando suona la sveglia, quando le note cambiano e quando il telefono riparte.
 */
class NoteReminders(private val file: File, private val now: () -> ZonedDateTime, private val bell: Bell) {
    interface Bell {
        fun ring(note: NotesOutbox.Note, at: LocalDateTime)
        /** L'avviso già mostrato non vale più: spuntato, spostato o cancellato. */
        fun hush(id: String)
        /** L'unica sveglia da tenere, la prossima; null = nessuna. */
        fun wake(at: ZonedDateTime?)
    }

    /** id → ora. [waiting] chi si aspetta, [shown] l'ultimo avviso mostrato. */
    @Serializable private data class Kept(val waiting: Map<String, String> = emptyMap(), val shown: Map<String, String> = emptyMap())
    private var kept = runCatching { ContractJson.json.decodeFromString(Kept.serializer(), file.readText()) }.getOrDefault(Kept())

    @Synchronized fun check(notes: List<NotesOutbox.Note>) {
        val zoned = now(); val t = zoned.toLocalDateTime(); val byId = notes.associateBy { it.id }
        fun holds(id: String, at: String) = byId[id]?.let { NoteAgenda.holds(it.date, LocalDateTime.parse(at)) } == true
        val due = kept.waiting.filter { (id, at) -> LocalDateTime.parse(at).let { it <= t && it >= t.minusHours(LATE_H) } && holds(id, at) }
        val over = kept.shown.filter { (id, at) -> !holds(id, at) }.keys
        val shown = kept.shown - over + due
        // Se l'orologio torna indietro (un altro fuso, l'ora solare) ciò che è già suonato è di nuovo davanti: non si aspetta più.
        val waiting = notes.mapNotNull { n -> NoteAgenda.bell(n.date, maxOf(t, shown[n.id]?.let(LocalDateTime::parse) ?: t))?.let { n.id to it.toString() } }.toMap()
        over.forEach(bell::hush)
        due.entries.sortedBy { it.value }.forEach { (id, at) -> bell.ring(byId.getValue(id), LocalDateTime.parse(at)) }
        val next = Kept(waiting, shown)
        if (next != kept) { kept = next; save() }
        bell.wake(waiting.values.minOrNull()?.let { LocalDateTime.parse(it).atZone(zoned.zone) })
    }

    private fun save() {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(ContractJson.json.encodeToString(Kept.serializer(), kept))
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    private companion object { const val LATE_H = 24L }
}
