package it.pixelbox.cmwatch.mobile.notes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import it.pixelbox.cmwatch.data.NotesOutbox
import it.pixelbox.cmwatch.rules.NoteBlocks
import it.pixelbox.cmwatch.rules.NoteText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Il foglio aperto su una nota (app-note-31-12): titolo e pezzi del corpo. Ogni modifica va subito su disco, in ordine; se la nota cambia sul
 * PC il foglio la mostra, e se le due non vanno insieme segue il proprio testo nella seconda nota.
 *
 * Tutto lo stato si legge e si cambia sul thread principale; solo le scritture stanno su [writes].
 */
class NoteEditor(private val box: NotesOutbox, id: String, private val scope: CoroutineScope, private val writes: CoroutineDispatcher) {
    var id by mutableStateOf(id); private set
    var sheet by mutableStateOf(NoteText.Sheet("", "")); private set
    var doc by mutableStateOf(NoteBlocks.of("")); private set
    /** Il pezzo e la posizione del cursore, per il tasto dell'elenco. */
    var cursor: NoteBlocks.Place? = null

    /** L'ultimo testo che la nota e il foglio hanno avuto uguale. */
    private var saved = ""
    private var writing = 0
    private var adding = 0
    private val pics = Mutex()

    init { show(box.notes.value.firstOrNull { it.id == id }?.text.orEmpty()) }

    val text: String get() = sheet.copy(body = doc.text()).join()

    private fun show(t: String) { saved = t; sheet = NoteText.split(t); doc = NoteBlocks.of(sheet.body); cursor = null }

    /** «Invio» nel titolo porta al corpo, con ciò che stava dopo il cursore. */
    fun title(t: String) {
        sheet = sheet.copy(title = t.substringBefore('\n'))
        if ('\n' in t) doc = doc.fromTitle(t.substringAfter('\n'))
        save()
    }
    fun change(d: NoteBlocks.Doc) { doc = d; save() }

    /** Mentre un'immagine si aggiunge il testo aspetta: la nota sta cambiando sotto, e si salva subito dopo. */
    private fun save() { val new = text; if (new != saved && adding == 0) push(new) }

    /** Una scrittura: [saved] diventa subito [new], così la prossima parte da lì; se il testo è finito in un'altra nota il foglio ci va. */
    private fun push(new: String) {
        val old = saved; val at = id
        saved = new; writing++
        scope.launch {
            val w = withContext(writes) { box.write(at, old, new) }
            writing--
            if (w.id != at && id == at) follow(w, new)
            refresh(box.notes.value)
        }
    }

    private fun follow(w: NotesOutbox.Written, sent: String) {
        val mine = text; val from = id
        id = w.id
        if (mine == sent) return show(w.text)
        // Si è scritto ancora mentre la nota si sdoppiava: resta il testo di adesso, col titolo della seconda.
        saved = w.text; sheet = sheet.copy(title = NoteText.split(w.text).title)
        if ("allegati/$from/" in mine) doc = NoteBlocks.of(doc.text().replace("allegati/$from/", "allegati/${w.id}/"))
        save()
    }

    /** Le immagini vanno in fondo alla nota, anche se intanto si scrive. */
    fun add(new: List<NotesOutbox.Pic>) {
        adding++
        scope.launch {
            pics.withLock {
                for (p in new) {
                    val old = saved; val at = id
                    val w = withContext(writes) { box.addImage(at, old, p) }
                    if (w.id != at) follow(w, old)
                    else if (text == old) show(w.text)
                    else {
                        val line = w.text.substring(w.text.lastIndexOf("![](allegati/"))
                        val mine = "${text.trimEnd('\n')}\n\n$line"
                        show(mine); saved = w.text
                    }
                }
            }
            adding--
            save()
        }
    }

    /** L'elenco delle note è cambiato. Torna false se la nota non c'è più e qui non c'è altro da salvare. */
    fun refresh(notes: List<NotesOutbox.Note>): Boolean {
        if (writing > 0 || adding > 0 || text != saved) return true
        val to = box.follow(id, saved)
        val n = notes.firstOrNull { it.id == to } ?: return false
        if (to != id) { id = to; show(n.text) }
        else if (n.text != saved) show(n.text)
        return true
    }
}
