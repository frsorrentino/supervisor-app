package it.pixelbox.cmwatch.mobile.notes

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhonelinkOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.data.NotesOutbox
import it.pixelbox.cmwatch.data.NotesOutbox.Where
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.NoteAgenda
import it.pixelbox.cmwatch.rules.NoteBlocks
import it.pixelbox.cmwatch.rules.NoteDates
import it.pixelbox.cmwatch.rules.NotePhrases
import it.pixelbox.cmwatch.rules.NoteText
import java.time.LocalDate
import java.time.OffsetDateTime

/*
 * La pagina «Note» del telefono (app-note-31-12), dal disegno scelto da Franz il 31/12 alle 19:23, «Elenco e foglio»: schede in elenco, il
 * campo «Scrivi una nota» in basso come nella chat, e il foglio che si salva da solo. L'unico tasto pieno è quello che salva la nota scritta
 * nel campo.
 */

private val Big get() = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, color = V3.Tx)
private val CardTitle get() = V3.Name.copy(fontFamily = V3.Sans, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp)
private val Page get() = V3.Body.copy(fontSize = 17.sp, lineHeight = 25.sp)
private val Words = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

@Composable
private fun lang() = LocalConfiguration.current.locales[0]

@Composable
private fun Tool(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) =
    IconButton(onClick, Modifier.testTag(tag)) { Icon(icon, label, tint = V3.Tx, modifier = Modifier.size(24.dp)) }

// ---------------------------------------------------------------------- l'elenco

/** [notes] null: la copia sul telefono si sta ancora leggendo. [query] null: la ricerca è chiusa. */
@Composable
fun NotesListScreen(
    notes: List<NotesOutbox.Note>?, now: OffsetDateTime, query: String?, onQuery: (String?) -> Unit, draft: String, onDraft: (String) -> Unit,
    onSave: () -> Unit, onNew: () -> Unit, onMic: (() -> Unit)?, onOpen: (String) -> Unit, undo: Int? = null, onUndo: () -> Unit = {},
    onTick: (NotesOutbox.Note) -> Unit = {}, read: NotePhrases.Read? = null, onPlain: () -> Unit = {}, allUpcoming: Boolean = false,
) = Column(Modifier.fillMaxSize().background(V3.Bg).windowInsetsPadding(WindowInsets.safeDrawing), horizontalAlignment = Alignment.CenterHorizontally) {
    if (query == null) Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.notes_title), style = Big.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f).semantics { heading() })
        if (!notes.isNullOrEmpty()) Tool(Icons.Rounded.Search, stringResource(R.string.notes_search), "note-cerca") { onQuery("") }
    } else SearchRow(query, onQuery)
    val today = now.toLocalDate()
    // Cercando si vedono tutte, anche quelle passate o spuntate; altrimenti una riga con la data sta solo in «Prossimi».
    val shown = remember(notes, query) { if (query.isNullOrBlank()) notes?.filterNot(NoteAgenda::lineOnly) else notes?.filter { NoteText.matches(it.text, it.labels, query) } }
    val upcoming = remember(notes, query, today) { if (query.isNullOrBlank()) NoteAgenda.upcoming(notes.orEmpty(), today) else emptyList() }
    var all by rememberSaveable { mutableStateOf(allUpcoming) }
    val list = rememberLazyListState()
    // L'elenco resta fermo sulla nota che si vedeva: una nuova in cima nascerebbe fuori dallo schermo.
    val top = upcoming.firstOrNull()?.first?.id to shown?.firstOrNull()?.id
    LaunchedEffect(top) { if (list.firstVisibleItemIndex <= 1) list.scrollToItem(0) }
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        when {
            shown == null -> {}
            shown.isEmpty() && upcoming.isEmpty() && query.isNullOrBlank() -> Hint(stringResource(R.string.notes_empty), stringResource(R.string.notes_empty_sub))
            shown.isEmpty() && upcoming.isEmpty() -> Hint(stringResource(R.string.notes_none_found), null)
            else -> LazyColumn(
                Modifier.widthIn(max = 720.dp).fillMaxSize().testTag("note-elenco"), list, verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
            ) {
                if (upcoming.isNotEmpty()) item("prossimi") { Upcoming(upcoming, today, all, { all = it }, onTick, onOpen) }
                items(shown, key = { it.id }) { n -> NoteCard(n, now, query.orEmpty(), Modifier.animateItem()) { onOpen(n.id) } }
            }
        }
    }
    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (undo != null) Undo(undo, onUndo)
        QuickField(draft, onDraft, onSave, onNew, onMic, read, today, onPlain)
    }
}

/** Ciò che si è appena fatto, e il tasto che lo riporta com'era. */
@Composable
private fun Undo(what: Int, onUndo: () -> Unit, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().clip(V3.Shape).background(V3.S3).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Text(stringResource(what), style = V3.Body, modifier = Modifier.weight(1f))
    TextButton(onUndo) { Text(stringResource(R.string.notes_undo), style = V3.Body.copy(fontWeight = FontWeight.Medium, color = V3.Wait)) }
}

private const val FIRST = 3

/** «Prossimi»: chiuso, col numero e i primi tre (app-note-date-31-12). */
@Composable
private fun Upcoming(rows: List<Pair<NotesOutbox.Note, NoteAgenda.Turn>>, today: LocalDate, all: Boolean, onAll: (Boolean) -> Unit, onTick: (NotesOutbox.Note) -> Unit, onOpen: (String) -> Unit) = Column(
    Modifier.fillMaxWidth().clip(V3.Shape).border(1.dp, V3.Line, V3.Shape).background(V3.S1).animateContentSize().testTag("note-prossimi"),
) {
    val more = rows.size > FIRST
    val says = stringResource(if (all) R.string.notes_upcoming_close else R.string.notes_upcoming_open)
    Row(
        Modifier.fillMaxWidth().then(if (more) Modifier.clickable(role = Role.Button, onClickLabel = says) { onAll(!all) } else Modifier).heightIn(min = 48.dp).padding(start = 18.dp, end = 14.dp).testTag("prossimi-tutti"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.notes_upcoming), style = V3.Section, modifier = Modifier.weight(1f).semantics { heading() })
        Text("${rows.size}", style = V3.Body.copy(color = V3.Tx2), modifier = Modifier.padding(end = if (more) 6.dp else 4.dp))
        if (more) Icon(if (all) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = V3.Tx2, modifier = Modifier.size(24.dp))
    }
    for ((n, t) in if (all) rows else rows.take(FIRST)) key(n.id) {
        val title = remember(n.text) { NoteText.title(n.text) }.ifEmpty { stringResource(R.string.notes_untitled) }
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(n.id) }.padding(start = 8.dp, end = 18.dp).testTag("prossimo-${n.id}"), verticalAlignment = Alignment.CenterVertically) {
            Ring(false, t.time == null, stringResource(R.string.notes_tick, title), "spunta-${n.id}", if (n.locked) null else ({ onTick(n) }))
            Column(Modifier.weight(1f).padding(start = 4.dp, top = 8.dp, bottom = 8.dp)) {
                Text(title, style = CardTitle, maxLines = 2, overflow = TextOverflow.Clip)
                Text(if (t.late > 0) lateWords(t.late) else whenWords(n.date, today), style = V3.Small.copy(fontSize = 15.sp, lineHeight = 21.sp, color = if (t.late > 0) V3.Wait else V3.Tx2))
            }
            n.date.amount?.let { Text(it, style = V3.Body.copy(color = V3.Tx2), modifier = Modifier.padding(start = 12.dp)) }
        }
    }
    Spacer(Modifier.size(6.dp))
}

@Composable
private fun Hint(text: String, sub: String?) = Column(
    Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    Text(text, style = V3.Name)
    if (sub != null) Text(sub, style = V3.Small, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
}

@Composable
private fun SearchRow(query: String, onQuery: (String?) -> Unit) = Row(
    Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Tool(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.notes_search_close), "note-cerca-chiudi") { onQuery(null) }
    Field(query, onQuery, stringResource(R.string.notes_search), Modifier.weight(1f).focusRequester(focus).testTag("note-cerca-campo"), V3.Body.copy(fontSize = 17.sp, lineHeight = 24.sp), one = true)
    if (query.isNotEmpty()) Tool(Icons.Rounded.Close, stringResource(R.string.notes_search_clear), "note-cerca-svuota") { onQuery("") }
}

@Composable
private fun Field(
    text: String, onText: (String) -> Unit, hint: String, modifier: Modifier, style: TextStyle, one: Boolean = false, max: Int = if (one) 1 else Int.MAX_VALUE,
    look: VisualTransformation = VisualTransformation.None,
) =
    BasicTextField(
        text, onText, modifier, textStyle = style, singleLine = one, maxLines = max, cursorBrush = SolidColor(V3.Wait), keyboardOptions = Words, visualTransformation = look,
        decorationBox = { inner -> Box { if (text.isEmpty()) Text(hint, style = style.copy(color = V3.Tx3)); inner() } },
    )

@Composable
private fun NoteCard(n: NotesOutbox.Note, now: OffsetDateTime, query: String, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.fillMaxWidth().clip(V3.Shape).background(V3.S2).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 15.dp).testTag("nota-${n.id}"),
    verticalArrangement = Arrangement.spacedBy(5.dp),
) {
    val title = remember(n.text) { NoteText.title(n.text) }
    val today = now.toLocalDate()
    val words = whenWords(n.date, today)
    if (words.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        val late = NoteAgenda.next(n.date, today)?.late ?: 0; val done = n.date.repeat == null && n.date.done.isNotEmpty()
        val tint = if (late > 0) V3.Wait else V3.Tx2
        Icon(if (done) Icons.Rounded.Check else Icons.Outlined.CalendarToday, null, tint = tint, modifier = Modifier.size(15.dp))
        Text(if (late > 0) lateWords(late) else words, style = V3.Small.copy(color = tint))
    }
    val sub = remember(n.text, n.from, query) { (if (query.isBlank()) NoteText.preview(n.text) else NoteText.snippet(n.text, query)).ifEmpty { NoteText.linkName(n.from).orEmpty() } }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            marked(title.ifEmpty { stringResource(if (n.images.isEmpty()) R.string.notes_untitled else R.string.notes_image) }, query), style = CardTitle,
            maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f).alignByBaseline(),
        )
        Text(NoteDates.short(n.modified, now, lang()), style = V3.Small, modifier = Modifier.alignByBaseline())
    }
    if (sub.isNotEmpty()) Text(marked(sub, query), style = V3.Small.copy(fontSize = 16.sp, lineHeight = 23.sp), maxLines = 2, overflow = TextOverflow.Clip)
    if (n.where != Where.EVERYWHERE) Standing(n, Modifier.padding(top = 3.dp))
}

/** Le parole cercate, sottolineate in ambra. */
@Composable
private fun marked(s: String, query: String): AnnotatedString = remember(s, query, V3.day) {
    buildAnnotatedString {
        append(s)
        if (query.isNotBlank()) for (r in NoteText.found(s, query)) addStyle(SpanStyle(color = V3.Wait, textDecoration = TextDecoration.Underline), r.first, r.last + 1)
    }
}

/** Dove sta la nota: anche sul PC, solo qui, o qui perché il PC non la prende. */
@Composable
private fun Standing(n: NotesOutbox.Note, modifier: Modifier = Modifier) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    val tint = when (n.where) { Where.EVERYWHERE -> V3.Tx2; Where.HERE -> V3.Wait; Where.REFUSED -> V3.Red }
    Icon(if (n.where == Where.EVERYWHERE) Icons.Rounded.Check else Icons.Outlined.PhonelinkOff, null, tint = tint, modifier = Modifier.size(16.dp))
    Text(
        when (n.where) {
            Where.EVERYWHERE -> stringResource(R.string.notes_everywhere)
            Where.HERE -> stringResource(R.string.notes_here)
            Where.REFUSED -> stringResource(R.string.notes_refused, n.refused.orEmpty().removePrefix("note: ").removePrefix("notes: "))
        },
        style = V3.Small.copy(color = tint),
    )
}

/** Il campo in fondo: il + apre un foglio nuovo, il microfono è quello del sistema; con del testo c'è il tasto che salva. */
@Composable
private fun QuickField(
    draft: String, onDraft: (String) -> Unit, onSave: () -> Unit, onNew: () -> Unit, onMic: (() -> Unit)?, read: NotePhrases.Read?, today: LocalDate, onPlain: () -> Unit,
) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).border(1.dp, V3.Line, RoundedCornerShape(28.dp)).background(V3.S1)) {
    // Il giorno capito si vede prima di salvare; la × lascia la frase com'è scritta, senza data.
    if (read != null) Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp).testTag("note-capito"), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.CalendarToday, null, tint = V3.Wait, modifier = Modifier.size(16.dp))
        Text(
            listOfNotNull(whenWords(read.date, today, near = false), read.date.repeat?.let { repeatWords(it) }, read.date.amount).joinToString(", "), style = V3.Small.copy(color = V3.Wait),
            modifier = Modifier.weight(1f).padding(start = 12.dp),
        )
        IconButton(onPlain, Modifier.size(44.dp).testTag("note-senza-data")) { Icon(Icons.Rounded.Close, stringResource(R.string.notes_as_text), tint = V3.Tx2, modifier = Modifier.size(20.dp)) }
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
    Box(Modifier.heightIn(min = 56.dp), contentAlignment = Alignment.Center) { Tool(Icons.Rounded.Add, stringResource(R.string.notes_new), "note-nuova", onNew) }
    Field(
        draft, onDraft, stringResource(R.string.notes_write), Modifier.weight(1f).align(Alignment.CenterVertically).padding(vertical = 14.dp, horizontal = 4.dp).testTag("note-campo"),
        V3.Body.copy(fontSize = 16.sp, lineHeight = 23.sp), max = 6, look = lit(read?.words.orEmpty()),
    )
    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
        if (draft.isNotBlank()) {
            val label = stringResource(R.string.notes_save)
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(V3.Act).clickable(role = Role.Button, onClick = onSave).semantics { contentDescription = label }.testTag("note-salva"),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Check, null, tint = V3.OnAct) }
        } else if (onMic != null) Tool(Icons.Outlined.Mic, stringResource(R.string.notes_mic), "note-voce", onMic)
    }
    }
}

/** Le parole capite, in ambra. */
@Composable
private fun lit(words: List<IntRange>): VisualTransformation = remember(words, V3.day) {
    if (words.isEmpty()) VisualTransformation.None
    else VisualTransformation { t ->
        TransformedText(buildAnnotatedString { append(t); for (r in words) if (r.last < t.length) addStyle(SpanStyle(color = V3.Wait), r.first, r.last + 1) }, OffsetMapping.Identity)
    }
}

// ---------------------------------------------------------------------- il foglio

/** Il carattere invisibile davanti a ogni pezzo: cancellarlo vuol dire cancellare dall'inizio, cosa che le tastiere non dicono in altro modo. */
private const val Z = "\u200B"

@Composable
fun NoteSheetScreen(
    note: NotesOutbox.Note, title: String, onTitle: (String) -> Unit, doc: NoteBlocks.Doc, onDoc: (NoteBlocks.Doc) -> Unit, onCursor: (NoteBlocks.Place?) -> Unit,
    now: OffsetDateTime, picture: @Composable (String) -> Picture, onBack: () -> Unit, onList: () -> Unit, onImage: () -> Unit, onDelete: () -> Unit,
    onLink: ((String) -> Unit)?, focusTitle: Boolean = false, onTick: () -> Unit = {}, onDate: () -> Unit = {}, undo: Int? = null, onUndo: () -> Unit = {},
) = Column(Modifier.fillMaxSize().background(V3.Bg).windowInsetsPadding(WindowInsets.safeDrawing).imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Tool(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.notes_back), "nota-indietro", onBack)
        Spacer(Modifier.weight(1f))
        val dated = NoteAgenda.read(note.date.on) != null
        if (!note.locked) {
            // Con una data c'è già la pillola.
            if (!dated) Tool(Icons.Outlined.CalendarToday, stringResource(R.string.notes_date), "nota-quando", onDate)
            Tool(Icons.Outlined.Checklist, stringResource(R.string.notes_list), "nota-elenco", onList)
            Tool(Icons.Outlined.AddPhotoAlternate, stringResource(R.string.notes_add_image), "nota-immagine", onImage)
        }
        Tool(Icons.Outlined.Delete, stringResource(R.string.notes_delete), "nota-cancella", onDelete)
    }
    Column(Modifier.weight(1f).widthIn(max = 720.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        val focus = remember { FocusRequester() }
        if (focusTitle) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        if (note.locked) Text(title, style = Big)
        else Field(title, onTitle, stringResource(R.string.notes_title_hint), Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { if (it.isFocused) onCursor(null) }.testTag("nota-titolo"), Big)
        NoteDates.long(note.modified, now, lang())?.let { d ->
            Text(
                when (d.day) {
                    NoteDates.Day.TODAY -> stringResource(R.string.notes_today_at, d.time)
                    NoteDates.Day.YESTERDAY -> stringResource(R.string.notes_yesterday_at, d.time)
                    NoteDates.Day.OTHER -> stringResource(R.string.notes_day_at, d.date, d.time)
                },
                style = V3.Small, modifier = Modifier.padding(top = 2.dp, bottom = 16.dp),
            )
        }
        DateLine(note.date, now.toLocalDate(), title.ifBlank { NoteText.title(note.text) }, onTick.takeIf { !note.locked }, onDate.takeIf { !note.locked })
        for (b in doc.blocks) key(b.key) {
            val place = doc.focus?.takeIf { it.key == b.key }
            when (b) {
                is NoteBlocks.Words -> Piece(b.text, place, doc, note.locked, Page, Modifier.fillMaxWidth(), { t, c -> onDoc(doc.edit(b.key, t, c)) }, { onDoc(doc.back(b.key)) }) { onCursor(NoteBlocks.Place(b.key, it)) }
                is NoteBlocks.Check -> Row(Modifier.fillMaxWidth()) {
                    // Alta come la prima riga del testo accanto, anche col carattere grande.
                    val line = with(LocalDensity.current) { Page.lineHeight.toDp() }
                    val what = b.text.ifBlank { stringResource(R.string.notes_box_empty) }
                    Box(
                        Modifier.size(width = 36.dp, height = line + 19.dp).toggleable(b.done, MutableInteractionSource(), null, enabled = !note.locked, role = Role.Checkbox) { onDoc(doc.toggle(b.key)) }
                            .semantics { contentDescription = what }.testTag("casella-${b.key}"),
                        contentAlignment = Alignment.CenterStart,
                    ) { Tick(b.done) }
                    Piece(
                        b.text, place, doc, note.locked, if (b.done) Page.copy(color = V3.Tx2, textDecoration = TextDecoration.LineThrough) else Page,
                        Modifier.weight(1f).padding(vertical = 9.5.dp), { t, c -> onDoc(doc.edit(b.key, t, c)) }, { onDoc(doc.back(b.key)) },
                    ) { onCursor(NoteBlocks.Place(b.key, it)) }
                }
                is NoteBlocks.Image -> Photo(picture(b.name), if (note.locked) null else ({ onDoc(doc.remove(b.key)) }))
            }
        }
        NoteText.linkName(note.from)?.let { name ->
            Row(
                Modifier.padding(top = 16.dp).clip(RoundedCornerShape(24.dp)).background(V3.S3).then(if (onLink != null) Modifier.clickable(role = Role.Button) { onLink(note.from!!) } else Modifier)
                    .heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 8.dp).testTag("nota-collegamento"),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) { Icon(Icons.Rounded.Link, null, tint = V3.Tx2, modifier = Modifier.size(20.dp)); Text(name, style = V3.Body) }
        }
        // Sotto l'ultimo pezzo si può sempre toccare e continuare.
        if (!note.locked) Box(Modifier.fillMaxWidth().heightIn(min = 160.dp).clickable(MutableInteractionSource(), null) { onDoc(doc.writeAtEnd()) })
    }
    if (undo != null) Undo(undo, onUndo, Modifier.widthIn(max = 720.dp).padding(horizontal = 12.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
        if (note.locked) Text(stringResource(R.string.notes_locked), style = V3.Small) else Standing(note)
    }
}

@Composable
private fun Tick(done: Boolean) = Box(
    Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).then(if (done) Modifier.background(V3.Tx2) else Modifier.border(1.75.dp, V3.Tx2, RoundedCornerShape(6.dp))),
    contentAlignment = Alignment.Center,
) { if (done) Icon(Icons.Rounded.Check, null, tint = V3.Bg, modifier = Modifier.size(18.dp)) }

/** Un'immagine della nota: pronta, in arrivo, o ancora solo sul PC. */
sealed interface Picture {
    class Ready(val bitmap: ImageBitmap) : Picture
    data object Loading : Picture
    data object Away : Picture
}

@Composable
private fun Photo(p: Picture, onRemove: (() -> Unit)?) = Box(Modifier.padding(vertical = 8.dp).fillMaxWidth().clip(V3.Shape).background(V3.S2)) {
    when (p) {
        is Picture.Ready -> Image(p.bitmap, stringResource(R.string.notes_image), Modifier.fillMaxWidth().heightIn(max = 520.dp), contentScale = ContentScale.FillWidth)
        else -> Text(
            stringResource(if (p == Picture.Away) R.string.notes_image_away else R.string.notes_image_loading), style = V3.Small,
            modifier = Modifier.heightIn(min = 72.dp).padding(start = 16.dp, end = 56.dp, top = 24.dp, bottom = 24.dp),
        )
    }
    if (onRemove != null) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).clip(CircleShape).background(V3.Bg.copy(alpha = 0.6f))) {
        Tool(Icons.Rounded.Close, stringResource(R.string.notes_remove_image), "nota-immagine-via", onRemove)
    }
}

/** Il campo di un pezzo. [onText] ha il testo senza il carattere invisibile e la posizione del cursore; [onBack] è «cancella» dall'inizio. */
@Composable
private fun Piece(
    text: String, place: NoteBlocks.Place?, doc: NoteBlocks.Doc, locked: Boolean, style: TextStyle, modifier: Modifier,
    onText: (String, Int) -> Unit, onBack: () -> Unit, onCursor: (Int) -> Unit,
) {
    if (locked) { Text(text, modifier, style = style); return }
    val focus = remember { FocusRequester() }
    var held by remember { mutableStateOf(TextFieldValue(Z + text, TextRange(text.length + 1))) }
    // Cambiato da fuori (un a capo che fa un'altra casella, il PC): vale il testo nuovo, col cursore dentro.
    val v = if (held.text == Z + text) held else TextFieldValue(Z + text, TextRange((held.selection.end).coerceIn(1, text.length + 1)))
    LaunchedEffect(doc) {
        if (place != null) { held = TextFieldValue(Z + text, TextRange(place.cursor.coerceIn(0, text.length) + 1)); runCatching { focus.requestFocus() } }
    }
    BasicTextField(
        v, onValueChange = { n ->
            if (!n.text.startsWith(Z) && n.text == text) { held = v; onBack(); return@BasicTextField }
            val clean = n.text.replace(Z, "")
            fun at(i: Int) = i - n.text.substring(0, i).count { it == Z[0] }
            held = if (n.text == Z + clean) n.copy(selection = TextRange(n.selection.start.coerceAtLeast(1), n.selection.end.coerceAtLeast(1)))
                else TextFieldValue(Z + clean, TextRange(at(n.selection.start) + 1, at(n.selection.end) + 1))
            val c = held.selection.end - 1
            onCursor(c)
            if (clean != text) onText(clean, c)
        },
        modifier = modifier.focusRequester(focus).onFocusChanged { if (it.isFocused) onCursor((v.selection.end - 1).coerceAtLeast(0)) }, textStyle = style,
        cursorBrush = SolidColor(V3.Wait), keyboardOptions = Words,
    )
}
