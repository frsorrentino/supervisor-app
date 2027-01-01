package it.pixelbox.cmwatch.mobile.notes

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.res.stringResource
import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.data.NotesOutbox
import it.pixelbox.cmwatch.mobile.PhoneApp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.ModalBottomSheet
import it.pixelbox.cmwatch.mobile.ui.decodeScaled
import it.pixelbox.cmwatch.rules.NoteAgenda
import it.pixelbox.cmwatch.rules.NotePhrases
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.OffsetDateTime

/** La pagina «Note», con la sua icona fra le app del telefono (app-note-31-12): si apre da sola, senza la home di Supervisor. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
class NotesActivity : ComponentActivity() {
    private val app get() = application as PhoneApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) asked = intent.getStringExtra(NOTE)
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

    /** La nota chiesta da un avviso (app-note-date-31-12): si apre appena la pagina è pronta. */
    private var asked by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); asked = intent.getStringExtra(NOTE) }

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
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
        /** Un impegno con l'ora e un pagamento avvisano: senza il permesso delle notifiche non potrebbero. */
        fun hour(d: NoteDate) {
            val needs = NoteAgenda.warns(d) && d.done.isEmpty()
            if (needs && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val today = now.toLocalDate()
        // «× »: la frase resta com'è scritta, finché il campo non si svuota.
        var plain by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(draft.isEmpty()) { if (draft.isEmpty()) plain = false }
        val read = remember(draft, today, plain) { if (plain) null else NotePhrases.note(draft, today) }
        /** La nota spuntata, com'era e com'è, per «Annulla». */
        var ticked by remember { mutableStateOf<Triple<String, NoteDate, NoteDate>?>(null) }
        fun plan(id: String, old: NoteDate, new: NoteDate) { host.ui.launch { withContext(host.writes) { box.plan(id, old, new) } }; hour(new) }
        val tick = { n: NotesOutbox.Note -> val new = NoteAgenda.tick(n.date, today); plan(n.id, n.date, new); gone = null; ticked = if (new.done.size > n.date.done.size) Triple(n.id, n.date, new) else null }
        val undo = { gone?.let { g -> host.ui.launch { withContext(host.writes) { box.restore(g) } } } ?: ticked?.let { (id, old, new) -> plan(id, new, old) }; gone = null; ticked = null }
        val done = if (gone != null) R.string.notes_deleted else if (ticked != null) R.string.notes_ticked else null
        ticked?.let { LaunchedEffect(it) { delay(NotesOutbox.UNDO_S * 1_000); ticked = null } }
        // Con un foglio già aperto l'avviso ne apre un altro: se ne fa uno nuovo.
        var jump by remember { mutableStateOf(0) }
        asked?.let { a -> LaunchedEffect(a, notes) { if (notes.any { it.id == a }) { fresh = false; open = a; jump++ }; asked = null } }
        /** Il testo del campo diventa una nota; il campo si svuota solo dopo che la nota è su disco. */
        val saved = read?.let { stringResource(R.string.notes_upcoming_saved, whenWords(it.date, today)) }
        fun create(then: (String) -> Unit) {
            val text = read?.text ?: draft.trim(); val date = read?.date ?: NoteDate()
            host.ui.launch { val id = withContext(host.writes) { box.create(text.trimEnd(), date = date).also { box.draft = "" } }; draft = ""; hour(date); then(id) }
        }

        gone?.let { id -> LaunchedEffect(id) { delay(NotesOutbox.UNDO_S * 1_000 + 500); gone = null; host.ui.launch { host.sync() } } }
        val id = open
        if (id == null) {
            BackHandler(query != null) { query = null }
            NotesListScreen(
                notes, now, query, { query = it }, draft, setDraft,
                onSave = { create { if (saved != null) Toast.makeText(this@NotesActivity, saved, Toast.LENGTH_SHORT).show() } }, onNew = { create { fresh = true; open = it } },
                onMic = {
                    val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    try { mic.launch(ask) } catch (_: ActivityNotFoundException) { say(R.string.notes_mic_none) }
                },
                onOpen = { fresh = false; open = it },
                undo = done, onUndo = undo, onTick = tick, read = read, onPlain = { plain = true },
            )
        } else key(jump) {
            Sheet(box, id, notes, now, fresh, done, undo, tick, ::plan, onMove = { open = it }, onClose = { deleted -> open = null; if (deleted != null) { ticked = null; gone = deleted } })
        }
    }

    @Composable
    private fun Sheet(
        box: NotesOutbox, id: String, notes: List<NotesOutbox.Note>, now: OffsetDateTime, fresh: Boolean, undo: Int?, onUndo: () -> Unit, onTick: (NotesOutbox.Note) -> Unit,
        onPlan: (String, NoteDate, NoteDate) -> Unit, onMove: (String) -> Unit, onClose: (String?) -> Unit,
    ) {
        val host = app.notes
        var dating by rememberSaveable { mutableStateOf(false) }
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
            focusTitle = fresh && note.text.isEmpty(), onTick = { onTick(note) }, onDate = { dating = true }, undo = undo, onUndo = onUndo,
        )
        if (dating) ModalBottomSheet({ dating = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            NoteDatePanel(note.date, now.toLocalDate(), { onPlan(editor.id, note.date, it) })
        }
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

    companion object { /** L'id della nota da aprire, da un avviso. */ const val NOTE = "nota" }

    private fun say(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
