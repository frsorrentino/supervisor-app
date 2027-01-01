package it.pixelbox.cmwatch.data

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.rules.NoteAgenda
import kotlinx.serialization.Serializable
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime

/**
 * L'avviso di un impegno, trenta minuti prima, e di un pagamento, il giorno prima (app-note-date-31-12, app-note-anticipo-01-01). Lo decide il
 * telefono con la sua copia delle note: né rete né PC. Su [file] sta che cosa si aspetta e che cosa è già suonato, solo id e ore: così ogni volta
 * avvisa una volta sola, anche se il telefono si riavvia, e un avviso mancato a telefono spento arriva alla riaccensione. [check] si chiama quando
 * suona la sveglia, quando le note cambiano e quando il telefono riparte.
 */
class NoteReminders(private val file: File, private val now: () -> ZonedDateTime, private val bell: Bell) {
    interface Bell {
        /** [of] è quando comincia l'impegno, non quando suona. */
        fun ring(note: NotesOutbox.Note, of: NoteAgenda.At)
        /** È cambiato il giorno: se l'avviso è ancora lì si riscrive, senza suono e al suo posto; se è stato tolto non torna. */
        fun rewrite(note: NotesOutbox.Note, of: NoteAgenda.At)
        /** L'avviso già mostrato non vale più: spuntato, spostato o cancellato. */
        fun hush(id: String)
        /** L'unica sveglia da tenere, la prossima; null = nessuna. */
        fun wake(at: ZonedDateTime?)
    }

    @Serializable private data class Wait(val at: String, val of: String)
    /** Per id: [waiting] chi si aspetta, [rung] l'ultima volta già suonata (resta anche se la si spunta), [up] gli avvisi ancora mostrati, scritti com'era giusto il giorno [day]. */
    @Serializable private data class Kept(val waiting: Map<String, Wait> = emptyMap(), val rung: Map<String, String> = emptyMap(), val up: Set<String> = emptySet(), val day: String? = null)
    private var kept = runCatching { ContractJson.json.decodeFromString(Kept.serializer(), file.readText()) }.getOrDefault(Kept())

    @Synchronized fun check(notes: List<NotesOutbox.Note>) {
        val zoned = now(); val t = zoned.toLocalDateTime(); val byId = notes.associateBy { it.id }
        fun of(id: String, s: String?, ok: (NoteDate, NoteAgenda.At) -> Boolean) = byId[id]?.let { n -> NoteAgenda.read(s)?.takeIf { ok(n.date, it) } }
        val due = kept.waiting.mapNotNull { (id, w) ->
            val at = LocalDateTime.parse(w.at); val of = of(id, w.of, NoteAgenda::holds)
            if (of == null || at > t || NoteAgenda.lastMoment(byId.getValue(id).date, of)!! < t.minusHours(LATE_H)) null else id to NoteAgenda.Ring(at, of)
        }.toMap()
        val over = kept.up.filter { of(it, kept.rung[it], NoteAgenda::holds) == null }
        val rung = kept.rung.filter { (id, s) -> of(id, s, NoteAgenda::isTurn) != null } + due.mapValues { it.value.of.text() }
        // Una volta già suonata non si aspetta più: né all'ora dopo quello di mezz'ora prima, né se l'orologio torna indietro (un altro fuso, l'ora solare).
        val waiting = notes.mapNotNull { n -> NoteAgenda.bell(n.date, t, NoteAgenda.read(rung[n.id]))?.let { n.id to Wait(it.at.toString(), it.of.text()) } }.toMap()
        over.forEach(bell::hush)
        due.entries.sortedBy { it.value.at }.forEach { (id, r) -> bell.ring(byId.getValue(id), r.of) }
        val up = kept.up - over.toSet() + due.keys; val today = t.toLocalDate(); val wrote = kept.day?.let(LocalDate::parse) ?: today
        val open = up.associateWith { NoteAgenda.read(rung.getValue(it))!! }
        open.filter { (id, of) -> id !in due && NoteAgenda.away(of, wrote) != NoteAgenda.away(of, today) }.forEach { (id, of) -> bell.rewrite(byId.getValue(id), of) }
        // A mezzanotte «Domani» diventa «Oggi»: ci si sveglia solo se c'è un avviso aperto che cambia.
        val midnight = today.plusDays(1).takeIf { d -> open.values.any { NoteAgenda.away(it, today) != NoteAgenda.away(it, d) } }?.atStartOfDay()
        val next = Kept(waiting, rung, up, today.toString())
        if (next != kept) { kept = next; save() }
        bell.wake((waiting.values.map { LocalDateTime.parse(it.at) } + listOfNotNull(midnight)).minOrNull()?.atZone(zoned.zone))
    }

    private fun save() {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(ContractJson.json.encodeToString(Kept.serializer(), kept))
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    private companion object { const val LATE_H = 24L }
}
