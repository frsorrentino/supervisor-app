package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.NightMode
import it.pixelbox.cmwatch.data.NotesOutbox.Note
import it.pixelbox.cmwatch.data.NotesOutbox.Where
import it.pixelbox.cmwatch.mobile.notes.NoteSheetScreen
import it.pixelbox.cmwatch.mobile.notes.NotesListScreen
import it.pixelbox.cmwatch.mobile.notes.Picture
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.rules.NoteBlocks
import it.pixelbox.cmwatch.rules.NoteText
import org.junit.Rule
import org.junit.Test
import java.time.OffsetDateTime

/** app-note-31-12: la pagina «Note» accanto al disegno scelto da Franz (elenco.png). Note inventate, le stesse del disegno. */
class NoteShotsTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = PHONE, theme = "android:Theme.Material.NoActionBar")

    private val now = OffsetDateTime.parse("2026-12-31T18:20:00+01:00")
    private val caldaia = "# Caldaia\n\nFa rumore quando parte l'acqua calda. La pressione è a 1,2 e scende di notte.\n\n- [x] Foto della targhetta\n- [ ] Chiamare il tecnico\n" +
        "- [ ] Cercare la garanzia\n- [ ] Chiedere se il preventivo vale ancora anche a gennaio, con la manodopera\n\nIl tecnico passa solo di mattina, meglio non di venerdì."
    private fun note(id: String, text: String, at: String, where: Where = Where.EVERYWHERE, refused: String? = null, locked: Boolean = false, from: String? = null) =
        Note(id, text, at, at, where, refused, locked, from)
    private val notes = listOf(
        note("7f3a9c21", caldaia, "2026-12-31T18:14:05+01:00", from = "file:///home/user/Documenti/preventivo-caldaia.pdf"),
        note("7f3a9c22", "# Spesa\n\n- [ ] Pane e limoni\n- [ ] caffè\n- [ ] lampadina E14", "2026-12-31T09:20:00+01:00"),
        note("7f3a9c23", "# Riunione a scuola\n\nSpostata a martedì alle 17", "2026-12-29T10:00:00+01:00"),
        note("7f3a9c24", "# Misure della finestra\n\n118 × 142, apre a sinistra", "2026-12-28T10:00:00+01:00"),
        note("7f3a9c25", "# Treno\n\nPartenza 7:12, binario 3", "2026-12-19T10:00:00+01:00"),
    )

    @Composable private fun List(notes: kotlin.collections.List<Note>, query: String? = null, draft: String = "", undo: Boolean = false) =
        NotesListScreen(notes, now, query, {}, draft, {}, {}, {}, {}, {}, undo)

    @Composable private fun Sheet(n: Note, picture: Picture = Picture.Away) {
        val s = NoteText.split(n.text)
        NoteSheetScreen(n, s.title, {}, NoteBlocks.of(s.body), {}, {}, now, { picture }, {}, {}, {}, {}, null)
    }

    @Test fun empty() = paparazzi.snapshot { CmPhoneTheme(still = true) { List(emptyList()) } }

    @Test fun full() = paparazzi.snapshot { CmPhoneTheme(still = true) { List(notes) } }

    @Test fun oneNote() = paparazzi.snapshot { CmPhoneTheme(still = true) { Sheet(notes[0]) } }

    @Test fun queue() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            List(
                listOf(note("7f3a9c26", "Chiedere a Lia le chiavi della cantina\nPrima di sabato", "2026-12-31T18:19:00+01:00", Where.HERE)) + notes.take(1) +
                    note("7f3a9c2a", "# Ricetta del pane", "2026-12-31T12:00:00+01:00", from = "https://example.org/pane") +
                    note("7f3a9c27", "# Elenco lungo\n\nTutte le misure", "2026-12-30T18:19:00+01:00", Where.REFUSED, "note: il testo supera i 200000 caratteri"),
                draft = "Portare il libro in biblioteca", undo = true,
            )
        }
    }

    @Test fun largeText() { paparazzi.unsafeUpdateConfig(PHONE.copy(fontScale = 1.6f)); paparazzi.snapshot { CmPhoneTheme(still = true) { List(notes) } } }

    @Test fun oneNoteLargeText() { paparazzi.unsafeUpdateConfig(PHONE.copy(fontScale = 1.6f)); paparazzi.snapshot { CmPhoneTheme(still = true) { Sheet(notes[0]) } } }

    @Test fun english() {
        paparazzi.unsafeUpdateConfig(PHONE.copy(locale = "en"))
        paparazzi.snapshot { CmPhoneTheme(still = true) { List(listOf(note("7f3a9c26", "# Boiler\n\nIt knocks when the hot water starts", "2026-12-31T18:14:05+01:00", Where.HERE), note("7f3a9c22", "# Shopping\n\n- [ ] Bread\n- [ ] coffee", "2026-12-29T09:20:00+01:00"))) } }
    }

    @Test fun day() { paparazzi.unsafeUpdateConfig(PHONE.copy(nightMode = NightMode.NOTNIGHT)); paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { List(notes) } } }

    @Test fun oneNoteByDay() { paparazzi.unsafeUpdateConfig(PHONE.copy(nightMode = NightMode.NOTNIGHT)); paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { Sheet(notes[0].copy(where = Where.HERE)) } } }

    @Test fun search() = paparazzi.snapshot { CmPhoneTheme(still = true) { List(notes, query = "tecnico") } }

    @Test fun images() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            val n = note("7f3a9c28", "Prima della targhetta\n![](allegati/7f3a9c28/foto-1.jpg)\nDopo la foto si scrive ancora", "2026-12-24T10:00:00+01:00")
            Sheet(n, Picture.Ready(androidx.compose.runtime.remember { painted() }))
        }
    }

    @Test fun lockedAndAway() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { Sheet(note("7f3a9c29", "# Registro\n\nRiga uno\n- [x] fatta\n![](allegati/7f3a9c29/foto-1.jpg)", "2025-11-09T10:00:00+01:00", locked = true)) }
    }

    private fun painted(): ImageBitmap = android.graphics.Bitmap.createBitmap(800, 450, android.graphics.Bitmap.Config.ARGB_8888).also {
        val c = android.graphics.Canvas(it); c.drawColor(0xFF2F4858.toInt())
        c.drawCircle(560f, 190f, 90f, android.graphics.Paint().apply { color = 0xFFFFB23F.toInt(); isAntiAlias = true })
        c.drawRect(0f, 330f, 800f, 450f, android.graphics.Paint().apply { color = 0xFF1B2B34.toInt() })
    }.asImageBitmap()

    private companion object { val PHONE = DeviceConfig.PIXEL_5.copy(locale = "it") }
}
