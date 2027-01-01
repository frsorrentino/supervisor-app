package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.NightMode
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.data.NotesOutbox.Note
import it.pixelbox.cmwatch.mobile.notes.NoteDatePanel
import it.pixelbox.cmwatch.data.NotesOutbox.Where
import it.pixelbox.cmwatch.mobile.notes.NoteSheetScreen
import it.pixelbox.cmwatch.mobile.notes.NotesListScreen
import it.pixelbox.cmwatch.mobile.notes.Picture
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.rules.NoteBlocks
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.NotePhrases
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

    @Composable private fun List(notes: kotlin.collections.List<Note>, query: String? = null, draft: String = "", undo: Int? = null) =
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
                draft = "Portare il libro in biblioteca", undo = R.string.notes_deleted,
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

    // ------------------------------------------------------------------ gli impegni (app-note-date-31-12), inventati come nel disegno

    private val day = OffsetDateTime.parse("2027-01-07T09:12:00+01:00")
    private fun dated(id: String, text: String, d: NoteDate) = Note(id, text, "2027-01-06T18:14:05+01:00", "2027-01-06T18:14:05+01:00", date = d)
    private val dentist = dated("7f3a9d01", "# Dentista\n\nPortare la lastra di ottobre.\n\n- [x] Prenotare\n- [ ] Tessera sanitaria\n- [ ] Chiedere quanto costa il bite", NoteDate("2027-01-14T15:00"))
    private val plans = listOf(
        dated("7f3a9d02", "Rinnovo PEC", NoteDate("2027-01-05")), dated("7f3a9d03", "Telefonata con Ida", NoteDate("2027-01-07T17:00")), dated("7f3a9d04", "Cambio gomme", NoteDate("2027-W01")), dentist,
        dated("7f3a9d05", "Fiera", NoteDate("2027-01-19", "2027-01-21")), dated("7f3a9d06", "Assicurazione auto", NoteDate("2027-01-25", repeat = "ogni anno", amount = "412 €")),
        dated("7f3a9d07", "Regalo per Ugo", NoteDate("2027-W02")), Note("7f3a9d08", "# Misure della finestra\n\n118 × 142, apre a sinistra", "2027-01-04T10:00:00+01:00", "2027-01-04T10:00:00+01:00"),
    )

    @Composable private fun Plans(all: Boolean = false, draft: String = "", undo: Int? = null, notes: kotlin.collections.List<Note> = plans, query: String? = null) =
        NotesListScreen(notes, day, query, {}, draft, {}, {}, {}, {}, {}, undo, read = NotePhrases.note(draft, day.toLocalDate()), allUpcoming = all)

    @Composable private fun Dated(n: Note, undo: Int? = null) {
        val s = NoteText.split(n.text)
        NoteSheetScreen(n, s.title, {}, NoteBlocks.of(s.body), {}, {}, day, { Picture.Away }, {}, {}, {}, {}, null, undo = undo)
    }

    @Composable private fun Panel(d: NoteDate, month: java.time.YearMonth? = null) =
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(V3.S1).padding(top = 24.dp)) { NoteDatePanel(d, day.toLocalDate(), {}, month) }

    @Test fun upcoming() = paparazzi.snapshot { CmPhoneTheme(still = true) { Plans() } }

    @Test fun upcomingAll() = paparazzi.snapshot { CmPhoneTheme(still = true) { Plans(all = true, undo = R.string.notes_ticked) } }

    @Test fun upcomingTyping() = paparazzi.snapshot { CmPhoneTheme(still = true) { Plans(draft = "gio 14 alle 15 dentista") } }

    @Test fun upcomingSearch() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { Plans(notes = plans + dated("7f3a9d09", "Rinnovo tessera", NoteDate("2026-12-20", done = listOf("2026-12-21"))), query = "rinnovo") }
    }

    @Test fun upcomingByDay() { paparazzi.unsafeUpdateConfig(PHONE.copy(nightMode = NightMode.NOTNIGHT)); paparazzi.snapshot { CmPhoneTheme(still = true, day = true) { Plans(draft = "gio 14 alle 15 dentista") } } }

    @Test fun upcomingLargeText() { paparazzi.unsafeUpdateConfig(PHONE.copy(fontScale = 1.6f)); paparazzi.snapshot { CmPhoneTheme(still = true) { Plans(all = true) } } }

    @Test fun upcomingEnglish() { paparazzi.unsafeUpdateConfig(PHONE.copy(locale = "en")); paparazzi.snapshot { CmPhoneTheme(still = true) { Plans(all = true) } } }

    @Test fun upcomingSheet() = paparazzi.snapshot { CmPhoneTheme(still = true) { Dated(dentist) } }

    @Test fun upcomingSheetLate() = paparazzi.snapshot { CmPhoneTheme(still = true) { Dated(plans[0]) } }

    @Test fun upcomingSheetLong() = paparazzi.snapshot { CmPhoneTheme(still = true) { Dated(dentist.copy(date = NoteDate("2027-01-14T15:00", "2027-01-14T16:30", "ogni 2 settimane", "450,50 €"))) } }

    @Test fun upcomingSheetTicked() = paparazzi.snapshot { CmPhoneTheme(still = true) { Dated(plans[0].copy(date = NoteDate("2027-01-05", done = listOf("2027-01-07"))), R.string.notes_ticked) } }

    @Test fun upcomingPanel() = paparazzi.snapshot { CmPhoneTheme(still = true) { Panel(NoteDate("2027-01-14T15:00", "2027-01-14T16:30")) } }

    @Test fun upcomingPanelToday() = paparazzi.snapshot { CmPhoneTheme(still = true) { Panel(NoteDate("2027-01-07T17:00")) } }

    @Test fun upcomingPanelDays() = paparazzi.snapshot { CmPhoneTheme(still = true) { Panel(NoteDate("2027-01-19", "2027-01-21", "ogni anno", "450,50 €")) } }

    @Test fun upcomingPanelEmpty() = paparazzi.snapshot { CmPhoneTheme(still = true) { Panel(NoteDate()) } }

    @Test fun upcomingPanelLargeText() { paparazzi.unsafeUpdateConfig(PHONE.copy(fontScale = 1.6f)); paparazzi.snapshot { CmPhoneTheme(still = true) { Panel(NoteDate("2027-W02")) } } }

    private fun painted(): ImageBitmap = android.graphics.Bitmap.createBitmap(800, 450, android.graphics.Bitmap.Config.ARGB_8888).also {
        val c = android.graphics.Canvas(it); c.drawColor(0xFF2F4858.toInt())
        c.drawCircle(560f, 190f, 90f, android.graphics.Paint().apply { color = 0xFFFFB23F.toInt(); isAntiAlias = true })
        c.drawRect(0f, 330f, 800f, 450f, android.graphics.Paint().apply { color = 0xFF1B2B34.toInt() })
    }.asImageBitmap()

    private companion object { val PHONE = DeviceConfig.PIXEL_5.copy(locale = "it") }
}
