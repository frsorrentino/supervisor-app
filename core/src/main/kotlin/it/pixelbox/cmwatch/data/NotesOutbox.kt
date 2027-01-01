package it.pixelbox.cmwatch.data

import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.NoteAck
import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.contract.NoteFile
import it.pixelbox.cmwatch.contract.NoteRow
import it.pixelbox.cmwatch.rules.NoteText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.SecureRandom
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Le note di Franz sul telefono (app-note-31-12, contratto 1.198; la data di app-note-date-31-12, 1.199): la copia di tutte, un file per nota, e la coda di ciò che il PC non ha
 * ancora. Si legge e si scrive senza rete e col PC spento; [sync] manda e riceve quando il canale risponde.
 *
 * Non si perde mai testo. Quello scritto qui resta finché il PC non risponde di averlo; una risposta persa si richiede con le stesse parole,
 * così non nasce un doppione; se la nota è cambiata dalle due parti restano due note, e chi stava scrivendo segue la sua ([write], [follow]).
 * Nei registri non va niente di una nota, nemmeno il titolo.
 */
class NotesOutbox(
    private val dir: File, private val now: () -> OffsetDateTime = OffsetDateTime::now,
    /** Le parole dopo il titolo della seconda nota: le stesse del relay. */
    private val copyWords: () -> String = { "dal Pixel" },
    private val newId: () -> String = { ByteArray(4).also(RANDOM::nextBytes).joinToString("") { "%02x".format(it) } },
) {
    /** Il canale verso il PC. null = nessuna risposta: non si sa se è arrivato. */
    interface Link {
        suspend fun send(op: CmdOp, arg: String?): CmdResult?
        /** Un'immagine in /share: il suo id. */
        suspend fun upload(mime: String, bytes: ByteArray, name: String): String?
        /** Un file del PC: «note:<id>/<nome>». */
        suspend fun file(path: String): ByteArray?
    }

    enum class Where { EVERYWHERE, HERE, REFUSED }
    /** LATER: è rimasto qualcosa da mandare o da leggere. */
    enum class Sync { DONE, LATER }
    class Pic(val mime: String, val bytes: ByteArray)

    /** Una nota da mostrare. [refused]: perché il PC non la prende, detto da lui. */
    data class Note(
        val id: String, val text: String, val created: String, val modified: String, val where: Where = Where.EVERYWHERE,
        val refused: String? = null, val locked: Boolean = false, val from: String? = null, val labels: List<String> = emptyList(),
        val date: NoteDate = NoteDate(),
    ) {
        val images: List<String> get() = NoteText.images(text)
    }

    /** Dove è finito ciò che si stava scrivendo: di solito la stessa nota, dopo un conflitto la seconda, col suo testo. */
    data class Written(val id: String, val text: String)

    // ------------------------------------------------------------------ sul disco

    /** Un comando partito e senza risposta: si rimanda uguale. [again]: le immagini sono già state ricaricate una volta. */
    @Serializable private data class Sent(val arg: String, val text: String, val pics: List<String> = emptyList(), val again: Boolean = false, val edits: Map<String, JsonElement> = emptyMap())
    @Serializable private data class Waiting(val name: String, val mime: String)

    @Serializable private data class Local(
        val id: String, val text: String, val created: String, val modified: String,
        /** La versione del PC da cui parte [text]; null = il PC non l'ha mai avuta. */
        val base: String? = null,
        /** L'ultima versione letta dal PC: quella che resta se le due non vanno insieme. */
        val pc: NoteRow? = null,
        val dirty: Boolean = false, val sent: Sent? = null, val pics: List<Waiting> = emptyList(),
        val from: String? = null, val deletedAt: Long? = null, val refused: String? = null,
        /** Le chiavi della data cambiate qui e non ancora confermate dal PC (1.199): si mandano solo queste. */
        val edits: Map<String, JsonElement> = emptyMap(),
    ) {
        val date get() = (pc?.date ?: NoteDate()).with(edits)
        val locked get() = pc?.locked == true
        /** Nuova e senza niente dentro: non si manda e non si tiene. */
        val empty get() = base == null && sent == null && pics.isEmpty() && edits.isEmpty() && text.isBlank()
        val waiting get() = sent != null || deletedAt != null || (dirty && refused == null && !empty)
        fun shown() = Note(
            id, text, created, modified, if (refused != null) Where.REFUSED else if (dirty || sent != null) Where.HERE else Where.EVERYWHERE,
            refused, locked, from ?: pc?.from, pc?.labels.orEmpty(), date,
        )
    }

    /** [full]: gli id arrivati finora in una lettura da capo non finita; su disco, perché si possa finirla dopo un riavvio. */
    @Serializable private data class Index(
        val cursor: String? = null, val full: List<String>? = null,
        /** Le note lette hanno la loro data. La prima versione (0.2.2756) non la leggeva: quelle si rileggono da capo, una volta. */
        val dates: Boolean = false,
    )

    private val all = LinkedHashMap<String, Local>()
    private var index = Index()
    private val syncing = Mutex()
    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    /** L'ultima scritta in cima; quelle che si stanno cancellando non ci sono. */
    val notes: StateFlow<List<Note>> = _notes

    init {
        dir.mkdirs()
        for (f in dir.listFiles().orEmpty()) {
            if (!f.name.endsWith(".json") || !ID.matches(f.name.removeSuffix(".json"))) continue
            val n = runCatching { ContractJson.json.decodeFromString(Local.serializer(), f.readText()) }.getOrNull()
            // Un file che non si legge si mette da parte: dentro può esserci del testo.
            if (n == null) f.renameTo(File(dir, f.name + ".rotto-${now().toEpochSecond()}")) else all[n.id] = n
        }
        // Un foglio nuovo rimasto aperto quando l'app è finita, senza niente dentro.
        all.values.filter { it.empty }.forEach { drop(it.id) }
        index = runCatching { ContractJson.json.decodeFromString(Index.serializer(), File(dir, INDEX).readText()) }.getOrDefault(Index()).let { if (it.dates) it else Index(dates = true) }
        show()
    }

    /** Il campo in fondo all'elenco, com'era l'ultima volta. */
    var draft: String = runCatching { File(dir, DRAFT).readText() }.getOrDefault("")
        @Synchronized set(v) { if (field != v) { field = v; write(File(dir, DRAFT), v.toByteArray()) } }

    /** C'è qualcosa che il PC non ha ancora. */
    val waiting: Boolean @Synchronized get() = all.values.any { it.waiting }

    // ------------------------------------------------------------------ scrivere

    @Synchronized fun create(text: String, from: String? = null, images: List<Pic> = emptyList(), date: NoteDate = NoteDate()): String {
        val id = freshId(); val t = stamp()
        var n = Local(id, text, t, t, dirty = true, from = from, edits = date.changedFrom(NoteDate()))
        for (p in images) n = withImage(n, p)
        put(n)
        return id
    }

    /**
     * Il testo di una nota aperta: [old] è quello che il foglio aveva prima di questa modifica. Se intanto la nota è diventata un'altra (l'ha
     * cambiata il PC), il testo nuovo non le passa sopra: va in una seconda nota, e [Written.id] dice quale.
     */
    @Synchronized fun write(id: String, old: String, new: String): Written {
        val n = all[id] ?: return moved(id, old, new) ?: run {
            // Cancellata dal PC col foglio aperto: chi scrive la riprende, con lo stesso id.
            val t = stamp(); put(Local(id, new, t, t, dirty = true)); Written(id, new)
        }
        if (!n.locked && (n.text == new || same(n.text, old))) {
            if (n.text != new) put(n.copy(text = new, modified = stamp(), dirty = true, refused = null, deletedAt = null))
            return Written(id, new)
        }
        return moved(id, old, new) ?: run {
            val second = freshId(); val text = asSecond(new, id, second); val t = stamp()
            copyImages(id, second)
            put(Local(second, text, t, t, dirty = true, pics = n.pics.filter { it.name in NoteText.images(text) }, edits = n.date.changedFrom(NoteDate())))
            moves[id] = Move(second, mutableSetOf(old, new))
            Written(second, text)
        }
    }

    /** La data di una nota, da [old] a [new]: cambia solo ciò che è diverso fra le due, il resto resta com'è adesso, anche se il PC l'ha spostato. */
    @Synchronized fun plan(id: String, old: NoteDate, new: NoteDate) {
        val n = all[id] ?: moves[id]?.let { all[it.to] } ?: return
        val keys = new.changedFrom(old)
        if (!n.locked && n.date.with(keys) != n.date) put(n.copy(edits = n.edits + keys, modified = stamp(), dirty = true, refused = null))
    }

    /** Aggiunge un'immagine in fondo alla nota; le stesse regole di [write]. */
    @Synchronized fun addImage(id: String, old: String, pic: Pic): Written {
        val w = write(id, old, old)
        val n = all[w.id] ?: return w
        val next = withImage(n, pic).copy(modified = stamp(), dirty = true, refused = null)
        put(next)
        return Written(w.id, next.text)
    }

    /** La nota in cui sta [shown], il testo che il foglio [id] mostra: dopo un conflitto è la seconda. */
    @Synchronized fun follow(id: String, shown: String): String {
        val m = moves[id] ?: return id
        return if (all[id]?.text != shown && shown in m.seen && m.to in all) m.to else id
    }

    /** Il foglio si chiude: una nota nuova rimasta vuota non resta. */
    @Synchronized fun closed(id: String) { if (all[id]?.empty == true) drop(id) }

    /** Sparisce subito dall'elenco; al PC si dice dopo [UNDO_S] secondi, così «Annulla» non deve riportare indietro niente. */
    @Synchronized fun delete(id: String) { all[id]?.let { if (it.empty) drop(id) else put(it.copy(deletedAt = now().toEpochSecond())) } }

    @Synchronized fun restore(id: String) { all[id]?.let { put(it.copy(deletedAt = null)) } }

    // ------------------------------------------------------------------ immagini

    private fun pictures(id: String) = File(File(dir, "allegati"), id)

    /** L'immagine di una nota, se è già qui. */
    fun image(id: String, name: String): File? = place(id, name)?.takeIf { it.isFile }

    private fun place(id: String, name: String): File? =
        if (ID.matches(id) && name.isNotBlank() && name != "." && name != ".." && name.none { it == '/' || it == '\\' || it.code < 32 }) File(pictures(id), name) else null

    /** Prende l'immagine dal PC e la tiene. */
    suspend fun fetch(id: String, name: String, link: Link): Boolean {
        val f = place(id, name) ?: return false
        if (f.isFile) return true
        val bytes = link.file("note:$id/$name") ?: return false
        write(f, bytes)
        return true
    }

    private fun withImage(n: Local, p: Pic): Local {
        val ext = TYPES[p.mime] ?: "jpg"
        val day = now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
        val name = generateSequence(1) { it + 1 }.map { "foto-$day-$it.$ext" }.first { !File(pictures(n.id), it).exists() }
        write(File(pictures(n.id), name), p.bytes)
        val gap = if (n.text.isEmpty()) "" else "\n".repeat((2 - n.text.takeLastWhile { it == '\n' }.length).coerceAtLeast(0))
        return n.copy(text = "${n.text}$gap![](allegati/${n.id}/$name)", pics = n.pics + Waiting(name, p.mime))
    }

    private fun copyImages(from: String, to: String) {
        for (f in pictures(from).listFiles().orEmpty()) if (f.isFile && !File(pictures(to), f.name).exists()) write(File(pictures(to), f.name), f.readBytes())
    }

    // ------------------------------------------------------------------ mandare e ricevere

    /** Manda la coda e legge ciò che è cambiato. [remote]: il cursore di `state.notes`; se è quello già letto non si chiede niente. */
    suspend fun sync(link: Link, remote: String? = null): Sync = syncing.withLock {
        var later = false; var sent = false
        val tried = mutableSetOf<String>()
        while (true) {
            // Dopo un conflitto la seconda nota entra nel giro; ognuna una volta sola, le altre volte al prossimo.
            val id = next(tried) ?: break
            tried += id
            when (push(id, link)) {
                Push.OK -> sent = true
                Push.NOTHING -> {}
                Push.LATER -> later = true
                Push.OFFLINE -> return@withLock Sync.LATER
            }
        }
        if (sent || remote == null || remote != index.cursor || index.full != null) if (!pull(link)) return@withLock Sync.LATER
        if (later || waiting) Sync.LATER else Sync.DONE
    }

    @Synchronized private fun next(tried: Set<String>) = all.values.filter { it.waiting && it.id !in tried }.minByOrNull { it.modified }?.id
    @Synchronized private fun get(id: String) = all[id]

    private enum class Push { OK, NOTHING, LATER, OFFLINE }

    private suspend fun push(id: String, link: Link): Push {
        var did = Push.NOTHING
        while (true) {
            var n = get(id) ?: return did
            if (n.sent == null) {
                n.deletedAt?.let { at ->
                    if (now().toEpochSecond() - at < UNDO_S) return Push.LATER
                    return delete(n, link)
                }
                if (!n.waiting) return did
                n = freeze(n, link, again = false) ?: return Push.OFFLINE
            }
            val s = n.sent ?: continue
            val r = link.send(CmdOp.NOTE_PUT, s.arg) ?: return Push.OFFLINE
            if (r.ok) {
                val a = runCatching { ContractJson.decodeNoteAck(r.text) }.getOrNull() ?: return Push.LATER
                acked(id, s, a); did = Push.OK
                if (a.conflict) return did
            } else if (r.retry) return Push.LATER
            // Le immagini sul bus scadono prima della nota: si ricaricano una volta, e il comando è un altro.
            else if (s.pics.isNotEmpty() && !s.again) { freeze(n.copy(sent = null), link, again = true) ?: return Push.OFFLINE }
            else { refused(id, r.text); return did }
        }
    }

    /** Fissa il comando prima che parta: su disco, così una risposta persa si richiede uguale anche dopo un riavvio. null = senza rete. */
    private suspend fun freeze(n: Local, link: Link, again: Boolean): Local? {
        val inText = NoteText.images(n.text).toSet()
        val pics = n.pics.filter { it.name in inText && image(n.id, it.name) != null }.take(ATTACH_MAX)
        val shares = pics.map { p -> link.upload(p.mime, image(n.id, p.name)!!.readBytes(), p.name) ?: return null }
        return synchronized(this) {
            // Il testo è quello di adesso; un'immagine tolta mentre si caricava parte lo stesso e il PC la mette in fondo, meglio di perderla.
            val m = all[n.id] ?: return@synchronized n
            val text = clean(m.text)
            val edits = if (m.base == null) m.edits.filterValues { it != JsonNull } else m.edits
            val arg = JsonObject(buildMap<String, JsonElement> {
                put("id", JsonPrimitive(m.id)); put("base", m.base?.let(::JsonPrimitive) ?: JsonNull); put("text", JsonPrimitive(text))
                // Colore ed etichette qui non si cambiano: assenti vuol dire «come sono».
                if (m.base == null && m.from != null) put("from", JsonPrimitive(m.from))
                put("created", JsonPrimitive(m.created)); put("modified", JsonPrimitive(m.modified)); put("written_on", JsonPrimitive(DEVICE))
                putAll(edits)
                if (shares.isNotEmpty()) put("attach", JsonArray(shares.map(::JsonPrimitive)))
            }).toString()
            m.copy(sent = Sent(arg, text, pics.map { it.name }, again, edits), pics = m.pics.filter { it.name in NoteText.images(m.text) && image(m.id, it.name) != null }).also(::put)
        }
    }

    @Synchronized private fun acked(id: String, s: Sent, a: NoteAck) {
        val n = all[id] ?: return
        val left = n.pics.filter { it.name !in s.pics }
        val edits = n.edits - s.edits
        val changed = !same(n.text, s.text) || left.isNotEmpty() || edits.isNotEmpty()
        val rev = a.rev.orEmpty()
        if (!a.conflict) {
            // Letta dal PC una versione più nuova di quella appena confermata: se qui non c'è altro, vale quella.
            val newer = n.pc?.takeIf { it.rev != n.base && it.rev != rev }
            val row = newer ?: (n.pc ?: NoteRow(id, rev, created = n.created, from = n.from)).let { it.copy(rev = rev, text = s.text, modified = n.modified, writtenOn = DEVICE).with(it.date.with(s.edits)) }
            val next = n.copy(base = rev, pc = row, sent = null, pics = left, dirty = changed, refused = null, edits = edits)
            put(if (newer != null && !changed && n.deletedAt == null) taken(next, newer) else next)
            return
        }
        // La seconda nota ha il testo di qui, la prima torna quella del PC.
        copyImages(id, a.id)
        val text = asSecond(n.text, id, a.id)
        put(Local(
            a.id, text, n.modified, n.modified, base = rev, pc = NoteRow(a.id, rev, created = n.modified, modified = n.modified, writtenOn = DEVICE, text = asSecond(s.text, id, a.id)).with((n.pc?.date ?: NoteDate()).with(s.edits)),
            dirty = changed, pics = left, deletedAt = n.deletedAt, edits = edits,
        ))
        moves[id] = Move(a.id, mutableSetOf(n.text, s.text))
        val pc = n.pc
        if (pc?.text == null) drop(id) else put(taken(n.copy(sent = null, pics = emptyList(), deletedAt = null), pc))
    }

    private suspend fun delete(n: Local, link: Link): Push {
        if (n.base == null) { synchronized(this) { drop(n.id) }; return Push.NOTHING }
        val arg = JsonObject(mapOf("id" to JsonPrimitive(n.id), "base" to JsonPrimitive(n.base))).toString()
        val r = link.send(CmdOp.NOTE_DELETE, arg) ?: return Push.OFFLINE
        if (!r.ok && r.retry) return Push.LATER
        val a = if (r.ok) runCatching { ContractJson.decodeNoteAck(r.text) }.getOrNull() ?: return Push.LATER else null
        synchronized(this) {
            val m = all[n.id] ?: return Push.OK
            when {
                m.deletedAt == null -> {}   // «Annulla» all'ultimo momento: la riporta il giro dopo
                a == null -> put(m.copy(deletedAt = null, refused = r.text))
                a.deleted -> drop(n.id)
                // Cambiata sul PC: resta, col testo del PC.
                else -> put(m.pc?.let { taken(m.copy(deletedAt = null), it) } ?: m.copy(deletedAt = null))
            }
            if (m.deletedAt == null && a?.deleted == true) put(back(m).copy(dirty = true))
        }
        return Push.OK
    }

    @Synchronized private fun refused(id: String, why: String) { all[id]?.let { put(it.copy(sent = null, dirty = true, refused = why.ifBlank { "?" })) } }

    /** Legge le pagine finché ce ne sono; false = da riprendere. Il cursore va su disco dopo le note della sua pagina. */
    private suspend fun pull(link: Link): Boolean {
        repeat(PAGES_MAX) {
            val r = link.send(CmdOp.NOTES, index.cursor) ?: return false
            if (!r.ok) return false
            val p = runCatching { ContractJson.decodeNotes(r.text) }.getOrNull() ?: return false
            val stuck = p.more && p.cursor == index.cursor
            synchronized(this) {
                p.notes.filter { ID.matches(it.id) }.forEach(::arrived)
                var full = if (p.full) emptyList() else index.full
                full = full?.plus(p.notes.filter { !it.deleted }.map { it.id })
                if (!p.more && full != null) {
                    val there = full.toSet()
                    all.values.filter { it.id !in there && it.base != null && !it.dirty && it.sent == null }.forEach { drop(it.id) }
                    full = null
                }
                index = Index(p.cursor, full, dates = true)
                write(File(dir, INDEX), ContractJson.json.encodeToString(Index.serializer(), index).toByteArray())
            }
            if (!p.more) return true
            if (stuck) return false
        }
        return false
    }

    private fun arrived(row: NoteRow) {
        val n = all[row.id]
        when {
            row.deleted -> if (n != null) {
                if (n.sent != null || (n.dirty && n.deletedAt == null)) put(back(n)) else drop(row.id)
            }
            n == null -> put(taken(Local(row.id, "", "", ""), row))
            // Mentre una risposta manca, le stesse parole sul PC dicono che era arrivata.
            n.sent != null && n.sent.pics.isEmpty() && same(n.sent.text, row.text.orEmpty()) && row.date.with(n.sent.edits) == row.date ->
                put((n.edits - n.sent.edits).let { n.copy(base = row.rev, pc = row, sent = null, edits = it, dirty = !same(n.text, n.sent.text) || n.pics.isNotEmpty() || it.isNotEmpty()) }.let { if (it.dirty) it else taken(it, row) })
            n.sent != null || n.dirty || n.deletedAt != null -> put(n.copy(pc = row))
            else -> put(taken(n, row))
        }
    }

    /** Il PC non l'ha più e qui resta: torna come nuova, con le immagini che ci sono qui. */
    private fun back(n: Local) = n.copy(base = null, pc = null, edits = n.date.changedFrom(NoteDate()), pics = NoteText.images(n.text).filter { image(n.id, it) != null }.map { f ->
        Waiting(f, TYPES.entries.firstOrNull { f.endsWith(".${it.value}", ignoreCase = true) }?.key ?: "image/jpeg")
    })

    /** La nota com'è sul PC. Gli a capo in fondo il PC li toglie: chi sta scrivendo li tiene. */
    private fun taken(n: Local, row: NoteRow): Local = n.copy(
        text = row.text.orEmpty().let { if (same(n.text, it)) n.text else it }, base = row.rev, pc = row, dirty = false, refused = null, edits = emptyMap(),
        created = row.created ?: n.created.ifEmpty { stamp() }, modified = row.modified ?: row.created ?: n.modified.ifEmpty { stamp() }, from = null,
    )

    // ------------------------------------------------------------------ dentro

    /** Dove è andato il testo del foglio aperto su una nota: [seen] i testi che ha mostrato. Solo in memoria: un foglio non sopravvive all'app. */
    private class Move(val to: String, val seen: MutableSet<String>)
    private val moves = HashMap<String, Move>()

    private fun moved(id: String, old: String, new: String): Written? {
        val m = moves[id]?.takeIf { old in it.seen } ?: return null
        val n = all[m.to] ?: return null
        val text = asSecond(new, id, m.to)
        m.seen += new
        if (n.text != text) put(n.copy(text = text, modified = stamp(), dirty = true, refused = null, deletedAt = null))
        return Written(m.to, text)
    }

    /** Le chiavi cambiate ancora dopo quelle già partite. */
    private operator fun Map<String, JsonElement>.minus(sent: Map<String, JsonElement>) = filter { (k, v) -> sent[k] != v }

    private fun asSecond(text: String, from: String, to: String) = NoteText.copyTitle(text, copyWords()).replace("allegati/$from/", "allegati/$to/")

    private fun freshId() = generateSequence(newId).first { it !in all }
    private fun stamp() = now().truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    private fun put(n: Local) {
        write(File(dir, "${n.id}.json"), ContractJson.json.encodeToString(Local.serializer(), n).toByteArray())
        all[n.id] = n; show()
    }

    private fun drop(id: String) {
        File(dir, "$id.json").delete(); pictures(id).deleteRecursively()
        all -= id; show()
    }

    private fun show() { _notes.value = all.values.filter { it.deletedAt == null }.map { it.shown() }.sortedByDescending { instant(it.modified) } }

    private fun instant(s: String) = runCatching { OffsetDateTime.parse(s).toEpochSecond() }.getOrDefault(0)

    /** Un file provvisorio, sul disco davvero, poi il cambio di nome: uno spegnimento a metà lascia quello di prima. */
    private fun write(f: File, bytes: ByteArray) {
        f.parentFile?.mkdirs()
        val tmp = File(f.parentFile, f.name + ".tmp")
        FileOutputStream(tmp).use { it.write(bytes); it.fd.sync() }
        try { Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }

    companion object {
        /** Quanto dura «Annulla» dopo una cancellazione. */
        const val UNDO_S = 8L
        const val ATTACH_MAX = 5
        const val DEVICE = "pixel"
        private const val PAGES_MAX = 500
        private const val INDEX = "indice"
        private const val DRAFT = "campo.txt"
        private val ID = Regex("[0-9a-f]{8}")
        private val RANDOM = SecureRandom()
        private val TYPES = mapOf("image/jpeg" to "jpg", "image/png" to "png", "image/webp" to "webp", "image/gif" to "gif", "image/heic" to "heic")
        private val HALF = Regex("[\\uD800-\\uDBFF](?![\\uDC00-\\uDFFF])|(?<![\\uD800-\\uDBFF])[\\uDC00-\\uDFFF]")

        /** Il testo che il PC accetta: senza zeri e mezzi caratteri, e senza gli a capo in fondo che toglierebbe lui. */
        internal fun clean(s: String) = s.replace("\u0000", "").replace(HALF, "\uFFFD").trimEnd('\r', '\n')
        private fun same(a: String, b: String) = a == b || clean(a) == clean(b)
    }
}
