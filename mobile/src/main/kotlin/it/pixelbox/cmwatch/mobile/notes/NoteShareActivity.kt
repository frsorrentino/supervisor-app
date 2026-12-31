package it.pixelbox.cmwatch.mobile.notes

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.IntentCompat
import it.pixelbox.cmwatch.mobile.PhoneApp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.NoteText
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** «Condividi» di Android → «Nota» (app-note-31-12): testo, collegamenti e immagini diventano una nota nuova, anche senza rete. */
class NoteShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return   // ricreata a metà: la nota sta già nascendo
        val app = application as PhoneApp
        val uris: List<Uri> = if (intent.action == Intent.ACTION_SEND_MULTIPLE) IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        val (text, from) = NoteText.shared(intent.getStringExtra(Intent.EXTRA_SUBJECT), intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString())
        app.notes.ui.launch {
            val got = uris.map { app.notes.read(it) }
            val pics = got.filterIsInstance<NotesHost.Picked.Ok>().map { it.pic }
            val no = got.filterIsInstance<NotesHost.Picked.No>().firstOrNull()?.why
            val any = text.isNotBlank() || pics.isNotEmpty()
            if (any) { val box = app.notes.box(); withContext(app.notes.writes) { box.create(text, from, pics) } }
            val said = listOfNotNull(if (any) getString(R.string.notes_shared) else null, no ?: if (any) null else getString(R.string.notes_shared_empty))
            Toast.makeText(app, said.joinToString(". "), Toast.LENGTH_LONG).show()
            finish()
        }
    }
}
