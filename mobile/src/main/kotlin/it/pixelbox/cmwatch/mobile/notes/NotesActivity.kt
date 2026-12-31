package it.pixelbox.cmwatch.mobile.notes

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import it.pixelbox.cmwatch.data.NotesOutbox
import it.pixelbox.cmwatch.mobile.PhoneApp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.decodeScaled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.OffsetDateTime

/** La pagina «Note», con la sua icona fra le app del telefono (app-note-31-12): si apre da sola, senza la home di Supervisor. */
class NotesActivity : ComponentActivity() {
    private val app get() = application as PhoneApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CmPhoneTheme {
                val box by produceState<NotesOutbox?>(null) { value = app.notes.box() }
                val now by produceState(OffsetDateTime.now()) { while (true) { delay(30_000); value = OffsetDateTime.now() } }
                val b = box
                if (b == null) NotesListScreen(null, now, null, {}, "", {}, {}, {}, null, {}) else Notes(b, now)
            }
        }
    }

    override fun onStart() { super.onStart(); app.notes.ui.launch { app.repo.refresh(); app.notes.sync() } }

    @Composable
    private fun Notes(box: NotesOutbox, now: OffsetDateTime) {
        val host = app.notes
        val notes by box.notes.collectAsState()
        var open by rememberSaveable { mutableStateOf<String?>(null) }
        var fresh by rememberSaveable { mutableStateOf(false) }
        var query by rememberSaveable { mutableStateOf<String?>(null) }
        var draft by remember { mutableStateOf(box.draft) }
        var gone by rememberSaveable { mutableStateOf<String?>(null) }
        val setDraft = { t: String -> draft = t; host.ui.launch { withContext(host.writes) { box.draft = t } }; Unit }
        val mic = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { said -> setDraft(if (draft.isBlank()) said else "${draft.trimEnd()} $said") }
        }
        /** Il testo del campo diventa una nota; il campo si svuota solo dopo che la nota è su disco. */
        fun create(text: String, then: (String) -> Unit) { host.ui.launch { val id = withContext(host.writes) { box.create(text).also { box.draft = "" } }; draft = ""; then(id) } }

        gone?.let { id -> LaunchedEffect(id) { delay(NotesOutbox.UNDO_S * 1_000 + 500); gone = null; host.ui.launch { host.sync() } } }
        val id = open
        if (id == null) {
            BackHandler(query != null) { query = null }
            NotesListScreen(
                notes, now, query, { query = it }, draft, setDraft,
                onSave = { create(draft.trim()) {} }, onNew = { create(draft.trim()) { fresh = true; open = it } },
                onMic = {
                    val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    try { mic.launch(ask) } catch (_: ActivityNotFoundException) { say(R.string.notes_mic_none) }
                },
                onOpen = { fresh = false; open = it },
                undo = gone != null, onUndo = { gone?.let { g -> host.ui.launch { withContext(host.writes) { box.restore(g) } } }; gone = null },
            )
        } else Sheet(box, id, notes, now, fresh, onMove = { open = it }, onClose = { deleted -> open = null; if (deleted != null) gone = deleted })
    }

    @Composable
    private fun Sheet(box: NotesOutbox, id: String, notes: List<NotesOutbox.Note>, now: OffsetDateTime, fresh: Boolean, onMove: (String) -> Unit, onClose: (String?) -> Unit) {
        val host = app.notes
        val editor = remember { NoteEditor(box, id, host.ui, host.writes) }
        val close = { host.ui.launch { val at = editor.id; withContext(host.writes) { box.closed(at) } }; onClose(null) }
        BackHandler { close() }
        LaunchedEffect(notes) { if (!editor.refresh(notes)) onClose(null) }
        LaunchedEffect(editor) { snapshotFlow { editor.id }.collect(onMove) }
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(NotesOutbox.ATTACH_MAX)) { uris -> addImages(uris, editor) }
        val note = notes.firstOrNull { it.id == editor.id } ?: return
        NoteSheetScreen(
            note, editor.sheet.title, editor::title, editor.doc, editor::change, { editor.cursor = it }, now, picture = { name -> picture(editor.id, name, note.modified) },
            onBack = close, onList = { editor.change(editor.cursor?.let { editor.doc.box(it.key, it.cursor) } ?: editor.doc.boxAtEnd()) },
            onImage = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onDelete = { val at = editor.id; host.ui.launch { withContext(host.writes) { box.delete(at) } }; onClose(at) },
            // Un file dello Yoga dal telefono non si apre: resta il nome.
            onLink = if (note.from?.startsWith("http") == true) ({ u -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }.onFailure { say(R.string.notes_link_none) } }) else null,
            focusTitle = fresh && note.text.isEmpty(),
        )
    }

    private fun addImages(uris: List<Uri>, editor: NoteEditor) {
        app.notes.ui.launch {
            val got = uris.map { app.notes.read(it) }
            got.filterIsInstance<NotesHost.Picked.Ok>().map { it.pic }.takeIf { it.isNotEmpty() }?.let(editor::add)
            got.filterIsInstance<NotesHost.Picked.No>().firstOrNull()?.let { Toast.makeText(app, it.why, Toast.LENGTH_LONG).show() }
        }
    }

    /** Dal telefono, o dal PC se non è ancora qui; se il PC non c'è si riprova quando la nota cambia o si riapre. */
    @Composable
    private fun picture(id: String, name: String, version: String): Picture {
        val p by produceState<Picture>(Picture.Loading, id, name, version) {
            val f = app.notes.picture(id, name)
            value = f?.let { withContext(Dispatchers.IO) { decodeScaled(it.path, 1600) } }?.let(Picture::Ready) ?: if (value is Picture.Ready) value else Picture.Away
        }
        return p
    }

    private fun say(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
