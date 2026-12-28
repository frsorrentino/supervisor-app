package it.pixelbox.cmwatch.mobile.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.Filmati
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Filmato

/** app-filma-28-12: i filmati scelti e non ancora mandati; null fuori dall'app (i golden, le anteprime). */
internal val LocalFilmati = staticCompositionLocalOf<Filmati?> { null }

/** Da dove arriva il filmato: «Rifai» e «Cambia» riaprono la stessa strada; con OTHER (incollato) il tasto non c'è. */
internal enum class FilmFrom { CAMERA, GALLERY, FILE, OTHER }

/** Dove va un filmato dal +: [key] il campo (Filmati.session o Filmati.card), [to] la sessione (null in una carta, che lo allega), [text] il testo già scritto, [done] il filmato scelto. */
internal class FilmTarget(val key: String, val to: String?, val text: () -> String, val done: (Uri) -> Unit)

/** A ogni ritorno nell'app, e quando lo schermo cambia forma: il filmato appena girato, o col foglio aperto, riapre la sua chat ([onOpen]). */
@Composable
internal fun FilmReturn(films: Filmati, onOpen: (String) -> Unit) {
    val open by androidx.compose.runtime.rememberUpdatedState(onOpen)
    androidx.lifecycle.compose.LifecycleResumeEffect(films) {
        films.landed()
        films.waiting?.let { open(it) }
        onPauseOrDispose { }
    }
}

/** La fotocamera di sistema in modalità filmato, con la voce; il limite di peso è quello del PC, per le fotocamere che lo rispettano. */
internal class CaptureFilm(private val limit: () -> Long) : ActivityResultContracts.CaptureVideo() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).putExtra(MediaStore.EXTRA_SIZE_LIMIT, limit())
}

/**
 * Un filmato allegato, prima di mandarlo (contratto 1.194; disegno idea-5, secondo riquadro). Come FilmSheet.svelte: si carica appena scelto,
 * il PC ne legge le parole e qui si rileggono col minuto; la matita le apre, si correggono o si tolgono. Non si chiude trascinandolo né
 * toccando fuori: una ripresa non si rifà. Lo chiude la ×.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun FilmSheet(films: Filmati, uri: Uri, from: FilmFrom, target: FilmTarget, onAgain: () -> Unit, onClose: () -> Unit) {
    val film = androidx.compose.runtime.remember(uri) { films.open(uri) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val size = { b: Long -> android.text.format.Formatter.formatShortFileSize(ctx, b) }
    val state = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != androidx.compose.material3.SheetValue.Hidden })
    val tall = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.34f).dp
    ModalBottomSheet(onDismissRequest = {}, sheetState = state) {
        FilmContent(
            film, from, to = target.to, text = target.text().trim(), size = size(film.size), limit = size(films.limit()),
            onClose = onClose, onAgain = onAgain, onRetry = { films.retry(film) }, onSend = { films.choose(film); target.done(uri) },
        ) { FilmPreview(uri, tall) { d -> if (film.duration == null) film.duration = d } }
    }
}

@Composable
internal fun FilmContent(
    film: Filmati.Film, from: FilmFrom, to: String?, text: String, size: String, limit: String,
    onClose: () -> Unit, onAgain: () -> Unit, onRetry: () -> Unit, onSend: () -> Unit, preview: @Composable () -> Unit,
) = Column(Modifier.fillMaxWidth().imePadding().testTag("filmato")) {
    val phase = film.phase
    Row(Modifier.padding(start = 20.dp, end = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (to != null) stringResource(R.string.film_for, to) else stringResource(R.string.film_title), style = V3.Name.copy(fontSize = 20.sp, lineHeight = 24.sp), modifier = Modifier.weight(1f))
        FilmIcon(Icons.Rounded.Close, stringResource(R.string.close), "filmato-chiudi", onClose)
    }
    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box {
            preview()
            film.duration?.let { d ->
                Row(
                    Modifier.align(Alignment.TopStart).padding(8.dp).background(Color.Black.copy(alpha = .72f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(Filmato.minute(d), style = V3.Small.copy(color = Color.White, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"))
                    if (phase == Filmati.Phase.WORDS) Text(stringResource(R.string.film_voice), style = V3.Small.copy(color = Color(0xFFFFB340)))
                }
            }
        }
        if (phase == Filmati.Phase.WORDS && (film.lines.isNotEmpty() || film.editing)) FilmWordsBox(film)
        val bad = phase == Filmati.Phase.TOO_BIG || phase == Filmati.Phase.FAILED
        Text(
            when (phase) {
                Filmati.Phase.TOO_BIG -> stringResource(R.string.film_too_big, size, limit)
                Filmati.Phase.UPLOADING -> stringResource(R.string.film_uploading)
                Filmati.Phase.FAILED -> stringResource(R.string.film_failed, film.why)
                Filmati.Phase.READING -> stringResource(R.string.film_reading)
                Filmati.Phase.SILENT -> stringResource(R.string.film_silent)
                Filmati.Phase.UNREAD -> stringResource(R.string.film_unread)
                Filmati.Phase.WORDS -> stringResource(if (film.lines.isEmpty()) R.string.film_no_words else R.string.film_check)
            },
            style = V3.Small.copy(color = if (bad) V3.Red else V3.Tx), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("filmato-stato"),
        )
        if (text.isNotEmpty()) Text(stringResource(R.string.film_with, text), style = V3.Small)
        Text(stringResource(R.string.film_note), style = V3.Small)
    }
    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (from != FilmFrom.OTHER) FilmButton(stringResource(if (from == FilmFrom.CAMERA) R.string.film_again else R.string.film_other), "filmato-rifai", Modifier, onClick = onAgain)
        if (phase == Filmati.Phase.FAILED) FilmButton(stringResource(R.string.film_retry), "filmato-riprova", Modifier.weight(1f), main = true, onClick = onRetry)
        else if (phase != Filmati.Phase.TOO_BIG) FilmButton(stringResource(if (to != null) R.string.film_send else R.string.film_attach), "filmato-manda", Modifier.weight(1f), main = true, enabled = film.ready, onClick = onSend)
    }
}

/** Le frasi col minuto in ambra e la matita; mentre si corregge, un campo per frase con la sua ×, e il segno di fine sotto. */
@Composable
private fun FilmWordsBox(film: Filmati.Film) {
    val pen = @Composable {
        FilmIcon(if (film.editing) Icons.Rounded.Check else Icons.Rounded.Edit, stringResource(if (film.editing) R.string.film_edit_done else R.string.film_edit), "filmato-matita") {
            film.editing = !film.editing
            if (!film.editing) film.lines.removeAll { it.text.isBlank() }
        }
    }
    Row(Modifier.fillMaxWidth().background(V3.Bg, RoundedCornerShape(14.dp)).padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp).testTag("filmato-parole")) {
        Column(Modifier.weight(1f)) {
            film.lines.forEach { w ->
                val minute = Filmato.minute(w.from)
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = if (film.editing) Alignment.CenterVertically else Alignment.Top) {
                    Text(minute, style = V3.Body.copy(color = V3.Wait, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), modifier = Modifier.widthIn(min = 34.dp))
                    if (!film.editing) Text(w.text, style = V3.Body, modifier = Modifier.weight(1f))
                    else {
                        val label = stringResource(R.string.film_phrase, minute)
                        BasicTextField(
                            w.text, { x -> val i = film.lines.indexOfFirst { it.k == w.k }; if (i >= 0) film.lines[i] = film.lines[i].copy(text = x.take(600)) },
                            textStyle = V3.Body, cursorBrush = SolidColor(V3.Wait),
                            modifier = Modifier.weight(1f).semantics { contentDescription = label }.testTag("filmato-frase-${w.k}"),
                            decorationBox = { inner -> Box(Modifier.background(V3.S2, RoundedCornerShape(10.dp)).border(1.dp, V3.Line, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 9.dp)) { inner() } },
                        )
                        FilmIcon(Icons.Rounded.Close, stringResource(R.string.film_phrase_remove, minute), "filmato-togli-${w.k}") { film.lines.removeAll { it.k == w.k } }
                    }
                }
            }
            if (film.editing) Box(Modifier.align(Alignment.End)) { pen() }
        }
        if (!film.editing) pen()
    }
}

@Composable
private fun FilmIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tag: String, onClick: () -> Unit) =
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp).handCursor().testTag(tag)) { Icon(icon, label, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }

/** I due tasti in fondo: tonale, o pieno ambra per l'unico che manda. */
@Composable
private fun FilmButton(text: String, tag: String, modifier: Modifier, main: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    androidx.compose.material3.Surface(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(50), color = (if (main) V3.Wait else V3.S3).copy(alpha = if (enabled) 1f else .5f), modifier = modifier.handCursor().testTag(tag),
    ) {
        Box(Modifier.defaultMinSize(minHeight = 48.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(text, style = V3.Name.copy(fontSize = 16.sp, color = if (main) V3.Bg else V3.Tx), maxLines = 1)
        }
    }
