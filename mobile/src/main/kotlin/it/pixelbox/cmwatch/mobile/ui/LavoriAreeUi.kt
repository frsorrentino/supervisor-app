package it.pixelbox.cmwatch.mobile.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Work
import it.pixelbox.cmwatch.contract.WorkFile
import it.pixelbox.cmwatch.contract.WorksPage
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Guardare
import it.pixelbox.cmwatch.rules.Kpi
import it.pixelbox.cmwatch.rules.LavoriAree
import it.pixelbox.cmwatch.rules.Thumbs
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/*
 * app-lavori-per-aree-27-12 (Franz 27/12 17:08, «Unire tutto»; disegni di 2026-12-27-lavori-per-aree): i lavori della sessione al posto dei
 * Risultati ([LavoriAreeView] nella tendina) e in breve nella scheda della lista ([LavoriBrevi]). Gemelli di LavoriAree.svelte e
 * LavoriBrevi.svelte; le regole in core/rules/LavoriAree.kt. Colori solo per lo stato; niente testi tagliati.
 */

private fun dayOf(now: Long): Long = Kpi.midnight(now, ZoneId.systemDefault())
private fun ddmm(epoch: Long): String = DateTimeFormatter.ofPattern("dd/MM").format(Instant.ofEpochSecond(epoch).atZone(ZoneId.systemDefault()))

/** «dal 09/12», «dall’11/12»: l'elisione davanti all'8 e all'11. */
@Composable
private fun fromDay(epoch: Long): String = ddmm(epoch).let { d -> stringResource(if (d.startsWith("08") || d.startsWith("11")) R.string.works_from_l else R.string.works_from, d) }

/** Da quando: «dalle 10:31» se è di oggi, «dal 09/12» se no. */
@Composable
internal fun worksSince(epoch: Long, now: Long): String = if (epoch >= dayOf(now)) stringResource(R.string.works_since, hhmmOf(epoch)) else fromDay(epoch)

/** «10 fatti · 1 in corso · 2 in coda»: solo ciò che c'è. Dentro ogni voce lo spazio non va a capo: una riga stretta si spezza fra le voci. */
@Composable
private fun counts(x: LavoriAree.Tally): String = listOfNotNull(
    if (x.done > 0) pluralStringResource(R.plurals.works_done, x.done, x.done) else null,
    if (x.now > 0) stringResource(R.string.works_going_n, x.now) else null,
    if (x.mine > 0) pluralStringResource(R.plurals.works_you_n, x.mine, x.mine) else null,
    if (x.queue > 0) stringResource(R.string.works_queue, x.queue) else null,
    if (x.failed > 0) pluralStringResource(R.plurals.works_failed_n, x.failed, x.failed) else null,
).joinToString(" · ") { it.replace(' ', '\u00A0') }

@Composable
private fun leftOf(w: Work, day: Long): String = LavoriAree.whenOf(w, day).let { x ->
    when (x.kind) {
        LavoriAree.WhenKind.TIME -> hhmmOf(x.value)
        LavoriAree.WhenKind.DAY -> ddmm(x.value)
        LavoriAree.WhenKind.PLACE -> stringResource(R.string.works_place, x.value.toInt())
        else -> ""
    }
}

@Composable
private fun NewDot() {
    val label = stringResource(R.string.works_new)
    Box(Modifier.size(8.dp).clip(CircleShape).background(V3.Wait).semantics { contentDescription = label })
}

private fun fileIcon(k: Guardare.Kind): ImageVector = when (k) {
    Guardare.Kind.VIDEO -> Icons.Outlined.SmartDisplay
    Guardare.Kind.IMAGE, Guardare.Kind.MOCKUP -> Icons.Outlined.Image
    else -> Icons.Outlined.Description
}

@Composable
private fun fileName(f: WorkFile): String {
    val k = Guardare.kind(f.kind)
    val name = stringResource(
        when (k) {
            Guardare.Kind.VIDEO -> R.string.works_kind_video
            Guardare.Kind.MOCKUP -> R.string.works_kind_mockup
            Guardare.Kind.IMAGE -> R.string.works_kind_image
            Guardare.Kind.DOCUMENT -> R.string.works_kind_document
            else -> R.string.works_kind_other
        },
    )
    val s = f.durationS?.takeIf { k == Guardare.Kind.VIDEO && it > 0 } ?: return name
    return stringResource(R.string.works_video_s, name, maxOf(1, Math.round(s).toInt()))
}

/** Il segno dello stato: fermo anche quello in corso, le animazioni accese pesano sul processore. */
@Composable
internal fun LavoriMark(w: Work, modifier: Modifier = Modifier) {
    val mine = LavoriAree.mine(w)
    val color = when { w.state == "done" -> V3.Good; w.state == "now" -> V3.Busy; w.state == "failed" -> V3.Red; mine -> V3.Wait; else -> V3.Tx3 }
    Canvas(modifier.size(18.dp)) {
        val u = size.width / 24f
        val s = (if (w.state == "queued" || (w.state == "waiting" && !mine)) 1.6f else 2f) * u
        fun line(vararg p: Float) { for (i in 0 until p.size - 2 step 2) drawLine(color, Offset(p[i] * u, p[i + 1] * u), Offset(p[i + 2] * u, p[i + 3] * u), s, StrokeCap.Round) }
        when (w.state) {
            "done" -> line(20f, 6f, 9f, 17f, 4f, 12f)
            "now" -> {
                drawCircle(color.copy(alpha = 0.35f), 8.5f * u, style = Stroke(s))
                drawArc(color, -90f, 90f, false, Offset(3.5f * u, 3.5f * u), Size(17f * u, 17f * u), style = Stroke(s, cap = StrokeCap.Round))
            }
            "failed" -> { line(18f, 6f, 6f, 18f); line(6f, 6f, 18f, 18f) }
            else -> drawCircle(color, 7.5f * u, style = Stroke(s))
        }
    }
}

/** La barra di un'area: verde fatto, blu in corso, ambra aspetta te, grigio il resto. I numeri sono scritti accanto. */
@Composable
internal fun LavoriBar(x: LavoriAree.Tally, modifier: Modifier = Modifier) {
    val rest = x.queue + x.failed
    val parts = listOf(x.done to V3.Good, x.now to V3.Busy, x.mine to V3.Wait, (if (x.total == 0) 1 else rest) to V3.S3).filter { it.first > 0 }
    Row(modifier.fillMaxWidth().height(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        parts.forEach { (n, c) -> Box(Modifier.weight(n.toFloat()).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(c)) }
    }
}

private val Card = RoundedCornerShape(14.dp)

/** La colonna del quando, larga quanto «12:30» anche col testo di sistema grande: i segni restano in colonna. */
@Composable
private fun whenWidth(): Dp = 42.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)

/** Il nome a sinistra e i conteggi a destra; se non ci stanno, i conteggi vanno sotto interi. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameAndCounts(name: String, x: LavoriAree.Tally, modifier: Modifier = Modifier, big: Boolean = true, dot: Boolean = false) =
    FlowRow(modifier, horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name, style = if (big) V3.Name else V3.Name.copy(fontSize = 15.sp), modifier = Modifier.weight(1f, fill = false))
            if (dot) NewDot()
        }
        Text(counts(x), style = V3.Meter.copy(color = V3.Tx2, letterSpacing = (-0.02).em))
    }

/** La vista intera, dentro la tendina della sessione. [asked]: l'area toccata nella scheda della lista. [onChat] null = niente «Apri in chat». */
@Composable
fun LavoriAreeView(page: WorksPage, now: Long, asked: String? = null, onFile: (String) -> Unit = {}, onAll: () -> Unit = {}, onChat: ((Long) -> Unit)? = null, /** Solo per le immagini di prova: il lavoro già aperto. */ openWork: String? = null, /** Le miniature dei lavori aperti; null = l'icona del tipo. */ thumbs: LavoriHost? = null) {
    val day = dayOf(now)
    val kind = LavoriAree.mode(page)
    val top = remember(page) { LavoriAree.head(page) }
    // Aperta all'inizio quella chiesta, o quella del lavoro in corso; poi decide la persona, e una risposta nuova non le chiude niente.
    var open by rememberSaveable(page.session, asked) { mutableStateOf(LavoriAree.firstOpen(page, asked)) }
    var all by rememberSaveable(page.session) { mutableStateOf(emptyList<String>()) }
    var work by rememberSaveable(page.session) { mutableStateOf(openWork) }
    Column(Modifier.fillMaxWidth().testTag("lavori-aree")) {
        if (top.now != null || top.next.isNotEmpty()) Column(
            Modifier.fillMaxWidth().tendinaRow(0).clip(Card).background(V3.S1).border(1.dp, V3.Line, Card).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp).testTag("lavori-ora"),
        ) {
            top.now?.let { w ->
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.k_now).uppercase(), style = V3.Meter.copy(color = V3.Tx3, letterSpacing = 0.08.em))
                    w.since?.let { Text(worksSince(it, now), style = V3.Meter.copy(color = V3.Tx3)) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(w.short, style = V3.Name, modifier = Modifier.weight(1f).alignByBaseline())
                    Text(stringResource(R.string.works_going), style = V3.Small.copy(color = V3.Busy), modifier = Modifier.alignByBaseline())
                }
            }
            if (top.next.isNotEmpty()) WorksThen(top.next, Modifier.padding(top = if (top.now != null) 6.dp else 0.dp))
        }
        if (kind == LavoriAree.Mode.AREAS || kind == LavoriAree.Mode.FLAT) {
            NameAndCounts(
                stringResource(R.string.works_all), LavoriAree.tally(page, null),
                Modifier.fillMaxWidth().tendinaRow(1).padding(start = 14.dp, end = 14.dp, top = if (top.now != null || top.next.isNotEmpty()) 14.dp else 4.dp, bottom = 8.dp).testTag("lavori-totale"), big = false,
            )
            val row: @Composable (Work) -> Unit = { w -> WorkRow(w, day, work == w.id, { work = if (work == w.id) null else w.id }, onFile, onChat, thumbs) }
            val list: @Composable (String?) -> Unit = { area ->
                val r = LavoriAree.rows(page, area, area.orEmpty() in all)
                // `fold` falso: i più vecchi non sono nella risposta del PC, la riga dice solo quanti sono.
                if (r.older > 0) Box(
                    Modifier.fillMaxWidth().then(if (r.fold) Modifier.handCursor().clickable { all = all + area.orEmpty() } else Modifier).heightIn(min = 48.dp).testTag("lavori-altri").padding(start = 52.dp + whenWidth(), end = 14.dp), contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        r.from?.let { stringResource(R.string.works_older_from, r.older, fromDay(it)) } ?: stringResource(R.string.works_older, r.older),
                        style = V3.Name.copy(fontSize = 15.sp, color = if (r.fold) V3.Busy else V3.Tx2),
                    )
                }
                r.works.forEach { row(it) }
            }
            Column(Modifier.fillMaxWidth().tendinaRow(2).clip(Card).background(V3.S1).border(1.dp, V3.Line, Card)) {
                if (kind == LavoriAree.Mode.FLAT) Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { list(null) }
                else page.areas.forEachIndexed { i, a ->
                    val x = LavoriAree.tally(page, a.name)
                    val on = open == a.name
                    if (i > 0) HorizontalDivider(color = V3.Line)
                    Column(
                        Modifier.fillMaxWidth().handCursor().clickable { open = if (on) null else a.name }.testTag("area-${a.name}").padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NameAndCounts(a.name, x, Modifier.weight(1f), dot = !on && LavoriAree.unseen(page, a.name))
                            Icon(if (on) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, stringResource(if (on) R.string.works_area_close else R.string.works_area_open), tint = V3.Tx2, modifier = Modifier.size(20.dp))
                        }
                        LavoriBar(x)
                    }
                    if (on) Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        list(a.name)
                    }
                }
            }
        } else Text(stringResource(R.string.works_none), style = V3.Body.copy(color = V3.Tx2), modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        if (page.filesTotal > 0) Row(
            Modifier.fillMaxWidth().tendinaRow(3).padding(top = 4.dp).heightIn(min = 48.dp).handCursor().clickable(onClick = onAll).testTag("lavori-tutti-i-file").padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.works_files), style = V3.Name.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
            Text(page.filesTotal.toString(), style = V3.Meter.copy(color = V3.Tx2))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx2, modifier = Modifier.size(20.dp))
        }
    }
}

/** «Poi A, B»: i prossimi della fila. */
@Composable
internal fun WorksThen(next: List<Work>, modifier: Modifier = Modifier) {
    val then = stringResource(R.string.works_then)
    Text(
        buildAnnotatedString {
            append(then); append(' ')
            next.forEachIndexed { i, w -> if (i > 0) append(", "); withStyle(SpanStyle(color = V3.Tx)) { append(w.short) } }
        },
        style = V3.Body.copy(color = V3.Tx2, fontSize = 15.sp), modifier = modifier.testTag("lavori-poi"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkRow(w: Work, day: Long, on: Boolean, onToggle: () -> Unit, onFile: (String) -> Unit, onChat: ((Long) -> Unit)?, thumbs: LavoriHost?) {
    val mine = LavoriAree.mine(w)
    // Quello che aspetta te porta le istruzioni della prova, anche 200 caratteri: stanno nel dettaglio, la riga resta una riga.
    val waitsFor = w.waits?.text?.trim()?.takeIf { w.state == "waiting" && it.isNotEmpty() }
    val why = waitsFor?.takeIf { !mine }
    val ask = waitsFor?.takeIf { mine }
    val chat = w.chatAt?.takeIf { it > 0 && onChat != null }
    val more = !w.text.isNullOrBlank() || ask != null || w.files.isNotEmpty() || chat != null
    Column(Modifier.fillMaxWidth().testTag("lavoro-${w.id}")) {
        Row(
            Modifier.fillMaxWidth().then(if (more) Modifier.handCursor().clickable(onClick = onToggle) else Modifier).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(leftOf(w, day), style = V3.Meter.copy(color = V3.Tx2), maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = whenWidth()))
            LavoriMark(w)
            Column(Modifier.weight(1f)) {
                Text(w.short, style = V3.Body.copy(color = if (w.state == "queued" || w.state == "waiting") V3.Tx2 else V3.Tx))
                why?.let { Text(it, style = V3.Small) }
            }
            if (LavoriAree.unseen(w)) NewDot()
            val until = w.waits?.until
            when {
                w.state == "now" -> Text(stringResource(R.string.works_going), style = V3.Small.copy(color = V3.Busy))
                mine -> Text(stringResource(R.string.works_you), style = V3.Small.copy(color = V3.Wait))
                w.state == "failed" -> Text(stringResource(R.string.works_failed), style = V3.Small.copy(color = V3.Red))
                w.state == "waiting" && until != null && until > 0 -> Text(fromDay(until), style = V3.Small)
            }
            LavoriAree.fileIcon(w)?.let { Icon(fileIcon(it), null, tint = V3.Tx2, modifier = Modifier.size(19.dp)) }
        }
        if (on && more) Column(Modifier.fillMaxWidth().padding(start = 52.dp + whenWidth(), end = 14.dp, bottom = 6.dp).testTag("lavoro-dettaglio"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ask?.let { LongText(it, Modifier.testTag("lavoro-attesa"), style = V3.Small.copy(color = V3.Tx)) }
            w.text?.trim()?.takeIf { it.isNotEmpty() }?.let { LongText(it, style = V3.Small) }
            var full by rememberSaveable(w.id) { mutableStateOf(false) }
            // L'ultimo consegnato per primo: di solito è quello da guardare. Le immagini si vedono, i documenti restano tasti.
            val l = LavoriAree.filesOf(w, full)
            if (l.pics.isNotEmpty()) ThumbGrid { l.pics.forEach { f -> WorkThumb(f, thumbs) { onFile(f.id) } } }
            if (l.docs.isNotEmpty() || l.more > 0 || chat != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                l.docs.forEach { f -> WorkPill(fileName(f), fileIcon(Guardare.kind(f.kind)), "lavoro-file-${f.id}", dot = f.seen == false) { onFile(f.id) } }
                if (l.more > 0) l.more.let { n -> WorkPill(pluralStringResource(R.plurals.works_more_files, n, n), null, "lavoro-altri-file") { full = true } }
                if (chat != null) WorkPill(stringResource(R.string.works_chat), Icons.Outlined.ChatBubbleOutline, "lavoro-chat") { onChat?.invoke(chat) }
            }
        }
    }
}

/** Caselle uguali, 118:74: due per riga anche sugli schermi stretti, quante ne entrano sul largo. */
@Composable
private fun ThumbGrid(content: @Composable () -> Unit) = Layout(content, Modifier.fillMaxWidth().testTag("lavoro-miniature")) { boxes, c ->
    val gap = 8.dp.roundToPx()
    val cols = maxOf(2, (c.maxWidth + gap) / (118.dp.roundToPx() + gap))
    val w = (c.maxWidth - gap * (cols - 1)) / cols
    val h = w * 74 / 118
    val placed = boxes.map { it.measure(Constraints.fixed(w, h)) }
    val rows = (placed.size + cols - 1) / cols
    layout(c.maxWidth, rows * h + (rows - 1) * gap) { placed.forEachIndexed { i, p -> p.placeRelative((i % cols) * (w + gap), (i / cols) * (h + gap)) } }
}

/**
 * Un'immagine, un mockup o un filmato dentro un lavoro aperto (app-lavori-immagini-27-12, Franz 27/12 20:09): la casella dei Risultati con la
 * miniatura del PC. Ha la sua misura da subito, così la riga non balla mentre arriva; senza, l'icona del tipo. Gemella di Miniatura.svelte.
 */
@Composable
private fun WorkThumb(f: WorkFile, thumbs: LavoriHost?, onClick: () -> Unit) {
    LaunchedEffect(f.id, thumbs) { thumbs?.loadThumb(f.id) }
    val shown = thumbs?.thumb(f.id)
    val bmp = remember(shown) { (shown as? Thumbs.Shown.Image)?.bytes?.let { b -> runCatching { BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap() }.getOrNull() } }
    val video = Guardare.kind(f.kind) == Guardare.Kind.VIDEO
    val name = listOfNotNull(fileName(f), if (f.seen == false) stringResource(R.string.works_new) else null).joinToString(", ")
    // Un'immagine bianca su una scheda bianca, o nera su nera, ha lo stesso un bordo.
    BoxWithConstraints(
        Modifier.clip(RoundedCornerShape(10.dp)).background(V3.S3).border(1.dp, V3.Line, RoundedCornerShape(10.dp)).handCursor().clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = name }.testTag("lavoro-miniatura-${f.id}"),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        else if (!video) Icon(fileIcon(Guardare.kind(f.kind)), null, tint = V3.Tx2, modifier = Modifier.size(24.dp))
        // Sopra un'immagine qualunque: fondo scuro fisso, di giorno e di notte. In una casella stretta il segno al centro finirebbe sotto la durata.
        val narrow = maxWidth < 110.dp
        if (video) Box((if (narrow) Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 5.dp).size(24.dp) else Modifier.size(36.dp)).clip(CircleShape).background(Color.Black.copy(alpha = 0.58f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(if (narrow) 17.dp else 24.dp))
        }
        LavoriAree.clip(f)?.let {
            Text(
                it, style = V3.Meter.copy(color = Color.White, fontSize = 12.sp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.66f)).padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
        if (f.seen == false) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(13.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).padding(2.dp).clip(CircleShape).background(V3.Wait))
    }
}

@Composable
private fun WorkPill(text: String, icon: ImageVector?, tag: String, dot: Boolean = false, onClick: () -> Unit) = Row(
    Modifier.heightIn(min = 48.dp).clip(CircleShape).background(V3.S3).handCursor().clickable(onClick = onClick).testTag(tag).padding(start = 12.dp, end = 14.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
) {
    icon?.let { Icon(it, null, tint = V3.Tx2, modifier = Modifier.size(19.dp)) }
    Text(text, style = V3.Small.copy(color = V3.Tx))
    if (dot) NewDot()
}

/** La scheda «Lavori» nella tendina: legge l'op `works` quando si apre e la mostra; con solo file consegnati, la pagina dei file di prima. */
@Composable
fun LavoriSession(host: LavoriHost, session: String, rev: String?, now: Long, onChatOpen: () -> Unit = {}) {
    LaunchedEffect(session, rev) { host.load(session, rev) }
    val page = host.page(session)
    when {
        page != null && LavoriAree.mode(page) == LavoriAree.Mode.FILES -> {
            LaunchedEffect(session, rev) { host.loadFiles(session) }
            val line = Guardare.ofSession(host.files(session), session)
            if (line.groups.isEmpty()) Text(stringResource(R.string.works_reading), style = V3.Small, modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp))
            else ResultsChatRows(line) { id -> if (id != null) host.file(session, id) else host.go(LavoriHost.Go.All(session)) }
        }
        page != null -> LavoriAreeView(page, now, host.area[session], { host.file(session, it) }, { host.go(LavoriHost.Go.All(session)) }, { onChatOpen(); host.go(LavoriHost.Go.Chat(session, it)) }, thumbs = host)
        host.failed(session) -> Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.works_read_failed), style = V3.Small, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.watch_retry), style = V3.Name.copy(fontSize = 15.sp, color = V3.Busy),
                modifier = Modifier.handCursor().clickable { host.retry(session, rev) }.padding(horizontal = 8.dp, vertical = 14.dp),
            )
        }
        else -> Text(stringResource(R.string.works_reading), style = V3.Small, modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp))
    }
}

/** La forma corta nella scheda della lista: una riga per area con la barra e «10 di 11»; sotto i sei lavori i tre più recenti. */
@Composable
fun LavoriBrevi(page: WorksPage?, failed: Boolean, now: Long, onOpen: (String?) -> Unit) {
    if (page == null) { KSection(stringResource(R.string.works), "k-lavori-attesa", stringResource(if (failed) R.string.works_read_failed else R.string.works_reading)) {}; return }
    val kind = LavoriAree.mode(page)
    if (kind == LavoriAree.Mode.NONE) return
    val day = dayOf(now)
    KSection(stringResource(R.string.works), "k-lavori", counts(LavoriAree.tally(page, null)).takeIf { it.isNotEmpty() }, wrap = true) {
        val base = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        when (kind) {
            LavoriAree.Mode.AREAS -> page.areas.forEach { a ->
                val x = LavoriAree.tally(page, a.name)
                Row(
                    base.handCursor().clickable { onOpen(a.name) }.testTag("k-area-${a.name}"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(Modifier.weight(3f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(a.name, style = V3.Body, modifier = Modifier.weight(1f, fill = false))
                        if (LavoriAree.unseen(page, a.name)) NewDot()
                    }
                    LavoriBar(x, Modifier.weight(2f))
                    Text(stringResource(R.string.works_of, x.done, x.total), style = V3.Meter.copy(color = V3.Tx2, textAlign = androidx.compose.ui.text.style.TextAlign.End), maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 66.dp))
                }
            }
            LavoriAree.Mode.FLAT -> LavoriAree.recent(page).forEach { w ->
                Row(
                    base.handCursor().clickable { onOpen(null) }.testTag("k-lavoro-${w.id}"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(leftOf(w, day), style = V3.Meter.copy(color = V3.Tx2), maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = whenWidth()))
                    LavoriMark(w)
                    Text(w.short, style = V3.Body.copy(color = if (w.state == "queued" || w.state == "waiting") V3.Tx2 else V3.Tx), modifier = Modifier.weight(1f))
                    if (LavoriAree.unseen(w)) NewDot()
                    if (w.state == "now") Text(stringResource(R.string.works_going), style = V3.Small.copy(color = V3.Busy))
                    else if (LavoriAree.mine(w)) Text(stringResource(R.string.works_you), style = V3.Small.copy(color = V3.Wait))
                }
            }
            else -> Row(base.handCursor().clickable { onOpen(null) }.testTag("k-tutti-i-file"), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.works_files), style = V3.Body, modifier = Modifier.weight(1f))
                Text(page.filesTotal.toString(), style = V3.Meter.copy(color = V3.Tx2))
            }
        }
    }
}
