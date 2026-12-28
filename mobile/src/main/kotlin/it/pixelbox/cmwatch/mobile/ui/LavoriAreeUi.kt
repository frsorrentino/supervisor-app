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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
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
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

/** «10 fatti · 1 in corso · 2 in coda»: solo ciò che c'è; [idle] = quanti di quelli in corso sono fermi. Dentro ogni voce lo spazio non va a capo: una riga stretta si spezza fra le voci. */
@Composable
private fun counts(x: LavoriAree.Tally, idle: Int = 0): String = listOfNotNull(
    if (x.done > 0) pluralStringResource(R.plurals.works_done, x.done, x.done) else null,
    if (x.now > idle) stringResource(R.string.works_going_n, x.now - idle) else null,
    if (idle > 0) pluralStringResource(R.plurals.works_still_n, idle, idle) else null,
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
internal fun LavoriMark(w: Work, modifier: Modifier = Modifier, idle: Boolean = false) {
    val mine = LavoriAree.mine(w)
    val checking = w.state == "now" && w.checking != null
    val color = when { w.state == "done" -> V3.Good; w.state == "now" -> if (idle && !checking) V3.Tx3 else V3.Busy; w.state == "failed" -> V3.Red; mine -> V3.Wait; else -> V3.Tx3 }
    Canvas(modifier.size(18.dp)) {
        val u = size.width / 24f
        val s = (if (w.state == "queued" || (w.state == "waiting" && !mine)) 1.6f else 2f) * u
        fun line(vararg p: Float) { for (i in 0 until p.size - 2 step 2) drawLine(color, Offset(p[i] * u, p[i + 1] * u), Offset(p[i + 2] * u, p[i + 3] * u), s, StrokeCap.Round) }
        when (w.state) {
            "done" -> line(20f, 6f, 9f, 17f, 4f, 12f)
            "now" -> if (checking) { drawCircle(color, 8.5f * u, style = Stroke(s)); line(8.5f, 12.2f, 10.9f, 14.6f, 15.5f, 9.7f) } else {
                drawCircle(color.copy(alpha = 0.35f), 8.5f * u, style = Stroke(s))
                drawArc(color, -90f, 90f, false, Offset(3.5f * u, 3.5f * u), Size(17f * u, 17f * u), style = Stroke(s, cap = StrokeCap.Round))
            }
            "failed" -> { line(18f, 6f, 6f, 18f); line(6f, 6f, 18f, 18f) }
            else -> drawCircle(color, 7.5f * u, style = Stroke(s))
        }
    }
}

/** La colonna del quando, larga quanto «12:30» anche col testo di sistema grande: i segni restano in colonna. */
@Composable
private fun whenWidth(): Dp = 42.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)

/** Le parole accanto a una linea di fermate: quello che non è riuscito, quello che aspetta te e, dove c'è posto ([queue]), la coda. */
@Composable
private fun saysOf(x: LavoriAree.Tally, queue: Boolean): List<Pair<String, Color>> = listOfNotNull(
    if (x.failed > 0) pluralStringResource(R.plurals.works_failed_n, x.failed, x.failed) to V3.Red else null,
    if (x.mine > 0) pluralStringResource(R.plurals.works_you_n, x.mine, x.mine) to V3.Wait else null,
    if (queue && x.queue > 0) stringResource(R.string.works_queue, x.queue) to V3.Tx2 else null,
)

private val WordStyle get() = V3.Small.copy(lineHeight = 18.sp)
private fun words(l: List<Pair<String, Color>>) = buildAnnotatedString { l.forEachIndexed { i, (text, color) -> if (i > 0) append(", "); withStyle(SpanStyle(color = color)) { append(text) } } }
/** Il nome di un'area: 18 da chiusa, 20 da aperta. */
private fun areaName(on: Boolean) = V3.Name.copy(fontSize = if (on) 20.sp else 18.sp, lineHeight = if (on) 24.sp else 22.sp)

/** Le altezze delle testate, dagli stessi caratteri con cui si disegnano. */
private class Heads(private val pen: TextMeasurer, private val d: Density, private val size: GridSize) : HeadSize {
    private fun nameH(a: AreaShape, on: Boolean) = pen.measure(a.name, areaName(on), constraints = Constraints(maxWidth = nameWidth(a, on))).size.height
    private val wordH = pen.measure("0", WordStyle).size.height
    private fun px(v: Int) = with(d) { v.dp.roundToPx() }
    /** Quanto può essere largo il nome: da aperta, e nelle righe, lascia il posto alla freccia e al puntino. */
    fun nameWidth(a: AreaShape, on: Boolean): Int = when {
        !on && a.cover -> size.cell
        else -> (if (size.wide && a.cover) size.left else size.width) - px(if (a.cover) 24 else 40)
    }
    private fun inner(a: AreaShape) = nameH(a, false) + if (a.cover) px(3 + 16) + (if (a.words) px(2) + wordH else 0) else px(5) + maxOf(px(16), if (a.words) wordH else 0)
    override fun closed(a: AreaShape) = if (a.cover) px(7) + inner(a) else maxOf(px(62), px(18) + inner(a))
    override fun open(a: AreaShape) = maxOf(px(48), nameH(a, true) + px(if (a.cover) 15 else 18))
    fun topClosed(a: AreaShape) = if (a.cover) px(7) else (closed(a) - inner(a)) / 2
    fun topOpen(a: AreaShape) = (open(a) - nameH(a, true)) / 2
    fun lineTop(a: AreaShape) = topClosed(a) + nameH(a, false) + if (a.cover) px(3) else px(5) + (maxOf(px(16), if (a.words) wordH else 0) - px(16)) / 2
    override fun line(a: AreaShape) = lineTop(a) + px(16) / 2f
}

/** Nome, freccia, linea e parole di un'area; un tocco la apre o la chiude. */
@Composable
private fun AreaHead(a: AreaShape, on: Boolean, moving: Boolean, says: List<Pair<String, Color>>, fresh: Boolean, label: String, heads: Heads, m: Passaggio, now: String?, onClick: () -> Unit) {
    val f = { m.open(a.name, now) }
    val hint = stringResource(if (on) R.string.works_area_close else R.string.works_area_open)
    Layout(
        {
            // Il carattere è già quello d'arrivo, scalato durante il passaggio: il nome non si rimpagina mai.
            Text(a.name, style = areaName(on), modifier = Modifier.layoutId("name"))
            if (!a.cover || on || moving) Canvas(Modifier.layoutId("arrow").size(11.dp, 7.dp)) {
                val u = density
                rotate(180f * f()) { drawPath(Path().apply { moveTo(0.8f * u, 0.9f * u); lineTo(10.2f * u, 0.9f * u); lineTo(5.5f * u, 6.3f * u); close() }, V3.Tx3) }
            }
            if (fresh && !a.cover && !on) Box(Modifier.layoutId("dot").size(8.dp).clip(CircleShape).background(V3.Wait))
            if (!on || moving) {
                Box(Modifier.layoutId("line")) { StopsLine(a.line, if (a.cover) CELL_STEP else ROW_STEP, hidden = { moving && m.moving && it in a.leaving }) }
                if (says.isNotEmpty()) Text(words(says), style = WordStyle, maxLines = 1, softWrap = false, modifier = Modifier.layoutId("words"))
            }
        },
        Modifier.handCursor().clickable(onClickLabel = hint, role = Role.Button, onClick = onClick).clearAndSetSemantics { contentDescription = label }.testTag("area-${a.name}"),
    ) { boxes, c ->
        val by = boxes.associateBy { it.layoutId }
        val free = Constraints()
        val name = by.getValue("name").measure(Constraints(maxWidth = heads.nameWidth(a, on)))
        val arrow = by["arrow"]?.measure(free); val dot = by["dot"]?.measure(free)
        val line = by["line"]?.measure(free); val words = by["words"]?.measure(free)
        val firstLine = 11.sp.toPx()
        layout(c.maxWidth, c.maxHeight) {
            val o = f()
            val s = if (on) lerp(18f / 20, 1f, o) else lerp(1f, 20f / 18, o)
            val top = lerp(heads.topClosed(a).toFloat(), heads.topOpen(a).toFloat(), o)
            name.placeWithLayer(0, top.roundToInt()) { scaleX = s; scaleY = s; transformOrigin = TransformOrigin(0f, 0f) }
            val mid = top + lerp(firstLine, firstLine * 12 / 11, o)
            val gap = 9.dp.roundToPx()
            arrow?.placeWithLayer(if (a.cover) c.maxWidth - arrow.width - 4.dp.roundToPx() else (name.width * s).roundToInt() + gap, (mid - arrow.height / 2).roundToInt()) { alpha = if (a.cover) o else 1f }
            dot?.place((name.width * s).roundToInt() + gap * 2 + (arrow?.width ?: 0), (mid - dot.height / 2).roundToInt())
            val y = heads.lineTop(a)
            line?.placeWithLayer(0, y) { alpha = 1f - o }
            words?.placeWithLayer(if (a.cover) 0 else (line?.width ?: 0) + 6.dp.roundToPx(), if (a.cover) y + 18.dp.roundToPx() else y + ((line?.height ?: 0) - words.height) / 2) { alpha = 1f - o }
        }
    }
}

private fun pixels(x: Thumbs.Shown?) = (x as? Thumbs.Shown.Image)?.bytes?.let { b -> runCatching { BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap() }.getOrNull() }

/**
 * L'immagine di un'area o di un lavoro: riempie la casella che la contiene, che ha già la sua misura. Si chiede solo quando è in vista. Se il
 * primo file non ha un'immagine si prova il successivo; se non ce n'è, l'icona del tipo. [big] = le due copertine grandi, che poi chiedono anche
 * quella da 1080 px. Gemella di Copertina.svelte.
 */
@Composable
internal fun AreaCover(files: List<WorkFile>, host: LavoriHost?, modifier: Modifier = Modifier, big: Boolean = false, small: Boolean = false, corner: Dp = 12.dp, cut: Alignment = Alignment.TopCenter) {
    val ids = files.map { it.id }
    var near by remember { mutableStateOf(false) }
    LaunchedEffect(near, ids, host) { if (near) host?.loadFirst(ids) }
    val id = host?.firstShown(ids)
    val file = files.firstOrNull { it.id == id } ?: files.firstOrNull()
    LaunchedEffect(id, big, near, host) { if (big && near && id != null) host?.loadCover(id) }
    val little = id?.let { host?.thumb(it) }
    val wide = if (big) id?.let { host?.cover(it) } else null
    val bmp = remember(little) { pixels(little) }
    // La grande si decodifica fuori dal disegno: la piccola resta finché non è pronta, senza un lampo.
    val large by produceState<ImageBitmap?>(null, wide) { value = wide?.let { withContext(Dispatchers.Default) { pixels(it) } } }
    val shape = RoundedCornerShape(corner)
    Box(
        modifier.clip(shape).background(V3.S3).border(1.dp, V3.Tx.copy(alpha = 0.1f), shape).then(if (near) Modifier else Modifier.onVisibilityChanged(minFractionVisible = 0.01f) { if (it) near = true }),
        contentAlignment = Alignment.Center,
    ) {
        val video = file != null && Guardare.kind(file.kind) == Guardare.Kind.VIDEO
        val shown = large ?: bmp
        if (shown != null) Image(shown, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = cut)
        else if (file != null && !video) Icon(Icons.Outlined.Image, null, tint = V3.Tx2, modifier = Modifier.size(if (small) 19.dp else 24.dp))
        // Sopra un'immagine qualunque: fondo scuro fisso, di giorno e di notte.
        if (video) Box(
            (if (small) Modifier.align(Alignment.BottomStart).padding(5.dp).size(18.dp) else Modifier.align(Alignment.BottomEnd).padding(8.dp).size(22.dp)).clip(CircleShape).background(Color.Black.copy(alpha = 0.66f)), contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(if (small) 13.dp else 16.dp)) }
    }
}

/** Il lavoro in corso: grande, con la sua immagine a destra sfumata sul fondo; senza, con l'anello blu. Un tocco lo apre nella sua area. */
@Composable
private fun NowCard(w: Work, now: Long, wide: Boolean, host: LavoriHost?, onClick: () -> Unit) {
    val pics = LavoriAree.picsOf(w).take(3)
    val shape = RoundedCornerShape(18.dp)
    val since = w.checking?.let { stringResource(R.string.works_checking, worksSince(it, now)) } ?: w.since?.let { stringResource(R.string.works_going_since, worksSince(it, now)) } ?: stringResource(R.string.works_going)
    val name = V3.Name.copy(fontSize = 24.sp, lineHeight = 27.sp, lineBreak = LineBreak.Heading)
    val base = Modifier.fillMaxWidth().padding(top = 2.dp).clip(shape)
    if (pics.isEmpty()) Row(
        base.background(V3.S2).border(1.dp, V3.Tx.copy(alpha = 0.07f), shape).handCursor().clickable(role = Role.Button, onClick = onClick).testTag("lavori-ora").padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        val bg = V3.S2
        Canvas(Modifier.padding(top = 5.dp).size(17.dp)) { drawStop(LavoriAree.stopOf(w), center, 17f, bg) }
        Column(Modifier.weight(1f)) { Text(w.short, style = name); Text(since, style = V3.Small.copy(color = V3.Busy, fontSize = 14.5.sp)) }
        return
    }
    val bg = V3.Bg
    Box(base.background(bg).handCursor().clickable(role = Role.Button, onClick = onClick).testTag("lavori-ora"), contentAlignment = Alignment.BottomStart) {
        BoxWithConstraints(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            Box(Modifier.fillMaxHeight().width(if (wide) minOf(maxWidth * 0.6f, 440.dp) else maxWidth * 0.74f)) {
                AreaCover(pics, host, Modifier.fillMaxSize(), big = true, corner = 0.dp, cut = BiasAlignment(0.2f, -0.6f))
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0.04f to bg, 0.26f to bg.copy(alpha = 0.88f), 0.44f to bg.copy(alpha = 0.62f), 0.66f to bg.copy(alpha = 0.14f), 0.82f to bg.copy(alpha = 0f))))
            }
        }
        Column(Modifier.fillMaxWidth(0.54f).heightIn(min = if (wide) 150.dp else 114.dp).padding(start = 16.dp, top = 13.dp, bottom = 13.dp), verticalArrangement = Arrangement.Bottom) {
            Text(w.short, style = name)
            Text(since, style = V3.Small.copy(color = V3.Busy, fontSize = 14.5.sp))
        }
        Box(Modifier.matchParentSize().border(1.dp, V3.Tx.copy(alpha = 0.1f), shape))
    }
}

/**
 * La vista intera, dentro la tendina della sessione (app-lavori-aspetto-27-12, «Griglia»): il lavoro in corso, il totale, una casella per area
 * con la sua ultima immagine e una linea di fermate, una per lavoro; le aree senza immagini in riga, le finite in fondo. Senza aree la linea è
 * una sola, già verticale. [asked]: l'area toccata nella scheda della lista. [onChat] null = niente «Apri in chat».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LavoriAreeView(page: WorksPage, now: Long, asked: String? = null, onFile: (String) -> Unit = {}, onAll: () -> Unit = {}, onChat: ((Long) -> Unit)? = null, /** Solo per le immagini di prova: il lavoro già aperto. */ openWork: String? = null, /** Le miniature; null = l'icona del tipo. */ thumbs: LavoriHost? = null, /** Solo per le immagini di prova: il passaggio fermo a questi millisecondi, dall'area chiusa a [asked]. */ still: Float? = null, /** Nessuno ci sta lavorando (app-lavori-insieme-28-12): i lavori in corso sono fermi, in grigio. */ idle: Boolean = false) {
    val day = dayOf(now)
    val kind = LavoriAree.mode(page)
    val top = remember(page, idle) { LavoriAree.head(if (idle) page.copy(works = page.works.filter { it.state != "now" || it.checking != null }) else page, 1) }
    val total = remember(page) { LavoriAree.tally(page, null) }
    val see = remember(page) { LavoriAree.looks(page) }
    // Aperta all'inizio solo quella chiesta; poi decide la persona, e una risposta nuova non le chiude niente.
    var open by rememberSaveable(page.session, asked) { mutableStateOf(LavoriAree.firstOpen(page, asked)) }
    var all by rememberSaveable(page.session) { mutableStateOf(emptyList<String>()) }
    var work by rememberSaveable(page.session) { mutableStateOf(openWork) }
    val scope = rememberCoroutineScope()
    val motion = remember { Passaggio(scope).also { m -> still?.let(m::hold) } }
    val place = remember { GridPlace() }
    val off = animationsOff()
    val density = LocalDensity.current
    val shade = LocalShadeScroll.current
    var scrolling by remember { mutableStateOf<Job?>(null) }
    var before by remember { mutableIntStateOf(0) }

    /** L'area aperta, o il lavoro chiesto, tutta in vista se ci sta, se no dal suo inizio, insieme al passaggio; chiudendo si torna dov'eri. */
    fun reveal(a: String?, w: String?, quick: Boolean) {
        val s = shade ?: return
        scrolling?.cancel()
        scrolling = scope.launch {
            // La disposizione nuova è misurata dal fotogramma dopo.
            repeat(2) { withFrameNanos {} }
            val start = s.state.value
            fun target(): Int {
                if (a == null && w == null) return before
                val (y0, y1) = spanOf(place, s, a, w) ?: return start
                val room = s.state.viewportSize
                val (gap, edge) = with(density) { 12.dp.toPx() to 8.dp.toPx() }
                return when {
                    y1 > start + room -> minOf(y1 + gap - room, y0 - edge)
                    y0 < start -> y0 - edge
                    else -> start.toFloat()
                }.roundToInt().coerceAtLeast(0)
            }
            if (!quick) while (motion.ms < Passaggio.MS) {
                s.state.scrollTo(lerp(start, target(), Passaggio.ease(motion.ms)))
                withFrameNanos {}
            }
            s.state.scrollTo(target())
        }
    }
    fun change(next: String?, w: String?) {
        if (open == null && next != null) before = shade?.state?.value ?: 0
        motion.start(open, off)
        open = next; work = w
        reveal(next, w, off)
    }
    LaunchedEffect(asked) { if (asked != null && open != null) reveal(open, null, true) }

    BoxWithConstraints(Modifier.fillMaxWidth().skipOnTouch(motion).testTag("lavori-aree")) {
        val pen = rememberTextMeasurer(cacheSize = 32)
        val wide = maxWidth >= 640.dp
        val size = with(density) {
            val w = constraints.maxWidth; val gap = 12.dp.roundToPx()
            val cols = maxOf(2, (w + gap) / (170.dp.roundToPx() + gap))
            GridSize(w, cols, (w - gap * (cols - 1)) / cols, wide, ((w - 20.dp.roundToPx()) * 2) / 5)
        }
        val heads = remember(pen, density, size.width) { Heads(pen, density, size) }
        fun dp(px: Int) = px / density.density
        fun textWidth(s: String) = dp(pen.measure(s, WordStyle).size.width)

        val list: @Composable (String?, () -> Boolean, String?) -> Unit = { area, moving, big ->
            val r = LavoriAree.rows(page, area, area.orEmpty() in all)
            val tops = place.topsOf(area.orEmpty())
            tops.ids = (if (r.older > 0) listOf("") else emptyList()) + r.works.map { it.id }
            StopsList((if (r.older > 0) "f" else "") + r.works.joinToString("") { LavoriAree.stopOf(it, idle).toString() }, tops, if (wide && area in see.grid) 0.dp else 6.dp, moving) {
                // `fold` falso: i più vecchi non sono nella risposta del PC, la riga dice solo quanti sono.
                if (r.older > 0) Text(
                    r.from?.let { stringResource(R.string.works_older_from, r.older, fromDay(it)) } ?: stringResource(R.string.works_older, r.older),
                    style = V3.Name.copy(fontSize = 15.sp, lineHeight = 21.sp, color = if (r.fold) V3.Busy else V3.Tx2),
                    modifier = Modifier.fillMaxWidth().then(if (r.fold) Modifier.handCursor().clickable(role = Role.Button) { all = all + area.orEmpty() }.heightIn(min = 48.dp) else Modifier.heightIn(min = 34.dp)).testTag("lavori-altri").padding(start = 32.dp),
                )
                r.works.forEach { w -> key(w.id) { WorkRow(w, day, now, idle, work == w.id, { work = if (work == w.id) null else w.id }, onFile, onChat, thumbs, big != w.id) } }
            }
        }

        Column(Modifier.fillMaxWidth()) {
            top.now?.let { w ->
                Box(Modifier.tendinaRow(0)) {
                    NowCard(w, now, wide, thumbs) {
                        val a = page.areas.map { it.name }.firstOrNull { it == (w.area?.trim()?.ifEmpty { null } ?: LavoriAree.OTHER) }
                        if (a != null && open != a) change(a, w.id) else { work = w.id; reveal(a, w.id, off) }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().tendinaRow(1)) {
                top.next.firstOrNull()?.let { w -> ThenOne(w, total.queue - 1, Modifier.padding(start = 2.dp, end = 2.dp, top = 8.dp)) }
                if (kind == LavoriAree.Mode.AREAS || kind == LavoriAree.Mode.FLAT) Text(
                    pluralStringResource(R.plurals.works_total, total.done, total.done, total.total), style = V3.Body.copy(fontFamily = V3.Sans, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
                    modifier = Modifier.padding(top = 11.dp, bottom = 7.dp).testTag("lavori-totale"),
                ) else Text(stringResource(R.string.works_none), style = V3.Body.copy(color = V3.Tx2), modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
            if (kind == LavoriAree.Mode.FLAT) Box(Modifier.fillMaxWidth().tendinaRow(2)) { list(null, { false }, null) }
            if (kind == LavoriAree.Mode.AREAS) {
                val moving = motion.moving
                val shape: @Composable (String, Boolean) -> Pair<AreaShape, List<Pair<String, Color>>> = { a, cover ->
                    val x = LavoriAree.tally(page, a)
                    val every = saysOf(x, !cover)
                    val room = if (cover) dp(size.cell) else dp(size.width) - 80
                    // Le parole intere, o solo «1 aspetta te»: mai tagliate.
                    val says = if (textWidth(words(every).text) <= room) every else every.filter { it.second == V3.Wait }
                    val taken = if (cover || says.isEmpty()) 0f else textWidth(words(says).text) + 8
                    val line = LavoriAree.segni(page, a, LavoriAree.stops(x, LavoriAree.slots((if (cover) dp(size.cell) else dp(size.width)) - taken, if (cover) CELL_STEP else ROW_STEP)), idle)
                    val r = if (a == open || (moving && a == motion.from)) LavoriAree.rows(page, a, a in all) else null
                    AreaShape(a, cover, line, r?.let { (if (it.older > 0) "f" else "") + it.works.joinToString("") { w -> LavoriAree.stopOf(w, idle).toString() } }.orEmpty(), says.isNotEmpty()) to says
                }
                val grid = see.grid.map { shape(it, true) }
                val rows = see.rows.map { shape(it, false) }
                AreasGrid(grid.map { it.first }, rows.map { it.first }, size, heads, open, motion, place, Modifier.tendinaRow(2).onPlaced { place.at = it }) {
                    for ((a, says) in grid + rows) key(a.name) {
                        val on = open == a.name
                        val live = moving && (on || a.name == motion.from)
                        val fresh = LavoriAree.unseen(page, a.name)
                        val covers = if (a.cover) LavoriAree.covers(page, a.name) else emptyList()
                        val shown = covers.map { it.file.id }.let { l -> thumbs?.firstShown(l) ?: l.firstOrNull() }
                        if (a.cover) {
                            // Chiusa apre l'area, come il nome; aperta apre il file nel visore. Da chiusa la annuncia solo il nome.
                            val file = covers.firstOrNull { it.file.id == shown }?.file
                            val name = file?.let { fileName(it) }.orEmpty()
                            Box(Modifier.layoutId("cover:${a.name}").then(if (on) Modifier else Modifier.clearAndSetSemantics {})) {
                                AreaCover(
                                    covers.map { it.file }, thumbs,
                                    Modifier.fillMaxSize().clip(RoundedCornerShape(if (on) 14.dp else 12.dp)).handCursor()
                                        .clickable(role = Role.Button) { if (on) shown?.let(onFile) else change(a.name, null) }.semantics { contentDescription = name }.testTag("copertina-${a.name}"),
                                    big = on, corner = if (on) 14.dp else 12.dp,
                                )
                                if (fresh && !on) Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp).size(13.dp).clip(CircleShape).background(V3.Bg).padding(2.5.dp).clip(CircleShape).background(V3.Wait))
                            }
                        }
                        val label = listOfNotNull(a.name, counts(LavoriAree.tally(page, a.name), LavoriAree.stillN(page, a.name, idle)).takeIf { it.isNotEmpty() }, if (fresh) stringResource(R.string.works_new) else null).joinToString(", ")
                        Box(Modifier.layoutId("head:${a.name}"), propagateMinConstraints = true) { AreaHead(a, on, live, says, fresh, label, heads, motion, open) { change(if (on) null else a.name, null) } }
                        if (on || live) Box(Modifier.layoutId("list:${a.name}")) { list(a.name, { motion.moving }, covers.firstOrNull { it.file.id == shown }?.work) }
                    }
                    if (see.over.isNotEmpty()) {
                        val line = V3.Line
                        FlowRow(Modifier.layoutId("over").fillMaxWidth().drawBehind { drawLine(line, Offset.Zero, Offset(this.size.width, 0f), 1.dp.toPx()) }.padding(vertical = 4.dp).testTag("lavori-finite"), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                            see.over.forEach { a ->
                                Row(Modifier.heightIn(min = 48.dp).handCursor().clickable(role = Role.Button, onClickLabel = stringResource(if (open == a) R.string.works_area_close else R.string.works_area_open)) { change(if (open == a) null else a, null) }.testTag("finita-$a"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    val good = V3.Good
                                    Canvas(Modifier.size(17.dp)) {
                                        val u = this.size.width / 24
                                        drawLine(good, Offset(20 * u, 6 * u), Offset(9 * u, 17 * u), 2.4f * u, StrokeCap.Round); drawLine(good, Offset(9 * u, 17 * u), Offset(4 * u, 12 * u), 2.4f * u, StrokeCap.Round)
                                    }
                                    Text(a, style = V3.Name.copy(lineHeight = 22.sp))
                                    Text(LavoriAree.tally(page, a).done.toString(), style = V3.Meter.copy(fontSize = 14.sp))
                                    if (LavoriAree.unseen(page, a)) NewDot()
                                }
                            }
                        }
                        for (a in see.over) if (open == a || (moving && motion.from == a)) key(a) { Box(Modifier.layoutId("list:$a")) { list(a, { false }, null) } }
                    }
                }
            }
            if (page.filesTotal > 0) {
                val line = V3.Line
                Row(
                    Modifier.fillMaxWidth().tendinaRow(3).drawBehind { drawLine(line, Offset.Zero, Offset(this.size.width, 0f), 1.dp.toPx()) }.heightIn(min = 52.dp).handCursor().clickable(onClick = onAll).testTag("lavori-tutti-i-file"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.works_files), style = V3.Name.copy(fontSize = 16.sp), modifier = Modifier.weight(1f))
                    Text(page.filesTotal.toString(), style = V3.Meter.copy(color = V3.Tx2, fontSize = 14.sp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx2, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Dall'alto al basso di un'area aperta, o di una sua riga, nella pagina che scorre. */
private fun spanOf(place: GridPlace, s: ShadeScroll, a: String?, w: String?): Pair<Float, Float>? {
    val at = place.at?.takeIf { it.isAttached } ?: return null
    val view = s.view?.takeIf { it.isAttached } ?: return null
    val y = view.localPositionOf(at, Offset.Zero).y + s.state.value
    val spot = place.to?.spots?.get(a)
    val tops = place.topsOf(a.orEmpty())
    if (w != null) tops.ids.indexOf(w).takeIf { it in tops.end.indices }?.let { i -> (y + (spot?.list?.y ?: 0f)).let { top -> return top + tops.y[i] to top + tops.end[i] } }
    if (spot != null) return y + minOf(spot.cover.top, spot.head.top) to y + spot.bottom
    // Un'area finita: l'elenco sta sotto le altre, in fondo.
    return place.to?.let { y + it.tail to y + it.height }
}

/** «Poi A e altri 15»: il prossimo della fila e quanti ne restano. */
@Composable
private fun ThenOne(w: Work, others: Int, modifier: Modifier) {
    val then = stringResource(R.string.works_then)
    val more = if (others > 0) pluralStringResource(R.plurals.works_others, others, others) else null
    Text(
        buildAnnotatedString { append(then); append(' '); withStyle(SpanStyle(color = V3.Tx)) { append(w.short) }; more?.let { append(' '); append(it) } },
        style = V3.Body.copy(color = V3.Tx2, fontSize = 15.sp, lineHeight = 20.sp), modifier = modifier.testTag("lavori-poi"),
    )
}

/** «Poi A, B»: i prossimi della fila, nella scheda della lista. */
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

/** Quello che si dice sotto il nome di un lavoro: lo stato se non è finito, se no quando; chi aspetta altro dice la condizione. */
@Composable
private fun underOf(w: Work, day: Long, now: Long, idle: Boolean): Pair<String, Color>? {
    val x = LavoriAree.whenOf(w, day)
    return when {
        w.state == "now" && w.checking != null -> stringResource(R.string.works_checking, worksSince(w.checking ?: 0, now)) to V3.Busy
        w.state == "now" && idle -> (w.since?.let { stringResource(R.string.works_still, worksSince(it, now)) } ?: stringResource(R.string.works_still_one)) to V3.Tx2
        w.night == true && w.state == "queued" -> stringResource(R.string.works_tonight) to V3.Tx2
        w.state == "now" -> stringResource(R.string.works_going) to V3.Busy
        // Le istruzioni della prova possono essere lunghe: stanno nel dettaglio, la riga resta corta.
        LavoriAree.mine(w) -> stringResource(R.string.works_you) to V3.Wait
        w.state == "failed" -> stringResource(R.string.works_failed) to V3.Red
        w.state == "waiting" -> listOfNotNull(w.waits?.until?.takeIf { it > 0 && !LavoriAree.dated(w.waits?.text, ddmm(it)) }?.let { fromDay(it) }, w.waits?.text?.trim()?.ifEmpty { null }).joinToString(", ").ifEmpty { null }?.let { it to V3.Tx2 }
        x.kind == LavoriAree.WhenKind.TIME || x.kind == LavoriAree.WhenKind.DAY -> leftOf(w, day) to V3.Tx2
        else -> null
    }
}

/** Una riga dell'elenco; la fermata la disegna [StopsList]. [mini] falso = la sua immagine è già la copertina qui sopra. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkRow(w: Work, day: Long, now: Long, idle: Boolean, on: Boolean, onToggle: () -> Unit, onFile: (String) -> Unit, onChat: ((Long) -> Unit)?, thumbs: LavoriHost?, mini: Boolean) {
    val ask = w.waits?.text?.trim()?.takeIf { LavoriAree.mine(w) && it.isNotEmpty() }
    val chat = w.chatAt?.takeIf { it > 0 && onChat != null }
    val more = !w.text.isNullOrBlank() || ask != null || w.files.isNotEmpty() || chat != null
    val later = w.state == "queued" || (w.state == "waiting" && !LavoriAree.mine(w))
    Column(Modifier.fillMaxWidth().testTag("lavoro-${w.id}")) {
        Row(
            Modifier.fillMaxWidth().then(if (more) Modifier.handCursor().clickable(onClick = onToggle).heightIn(min = 48.dp) else Modifier.heightIn(min = 34.dp)).padding(start = 32.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(w.short, style = V3.Body.copy(fontSize = 16.sp, lineHeight = 21.sp, color = if (later) lerp(V3.Bg, V3.Tx, 0.78f) else V3.Tx))
                underOf(w, day, now, idle)?.let { (text, color) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (w.night == true && w.state == "queued") Icon(ImageVector.vectorResource(R.drawable.ic_luna), null, tint = V3.Tx2, modifier = Modifier.size(12.dp))
                        Text(text, style = V3.Small.copy(fontSize = 13.5.sp, lineHeight = 17.sp, color = color))
                    }
                }
            }
            if (LavoriAree.unseen(w)) Box(Modifier.padding(top = 7.dp)) { NewDot() }
            w.place?.takeIf { w.state == "queued" && it > 0 }?.let { Text(stringResource(R.string.works_place, it), style = V3.Meter.copy(fontSize = 14.sp, lineHeight = 21.sp, color = V3.Tx3)) }
            val pics = LavoriAree.picsOf(w)
            if (!on) {
                if (pics.isNotEmpty()) { if (mini) AreaCover(pics.take(3), thumbs, Modifier.width(74.dp).aspectRatio(118f / 74), small = true, corner = 8.dp) }
                else LavoriAree.fileIcon(w)?.let { Icon(fileIcon(it), null, tint = V3.Tx2, modifier = Modifier.padding(top = 1.dp).size(19.dp)) }
            }
        }
        if (on && more) Column(Modifier.fillMaxWidth().padding(start = 32.dp, bottom = 10.dp).testTag("lavoro-dettaglio"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
fun LavoriSession(host: LavoriHost, session: String, rev: String?, now: Long, /** Nessuno ci sta lavorando: gli anelli grigi. */ idle: Boolean = false, /** Null = la sessione non c'è più: niente «Apri in chat». */ onChatOpen: (() -> Unit)? = {}) {
    LaunchedEffect(session, rev) { host.load(session, rev) }
    val page = host.page(session)
    when {
        page != null && LavoriAree.mode(page) == LavoriAree.Mode.FILES -> {
            LaunchedEffect(session, rev) { host.loadFiles(session) }
            val line = Guardare.ofSession(host.files(session), session)
            if (line.groups.isEmpty()) Text(stringResource(R.string.works_reading), style = V3.Small, modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp))
            else ResultsChatRows(line) { id -> if (id != null) host.file(session, id) else host.go(LavoriHost.Go.All(session)) }
        }
        page != null -> LavoriAreeView(page, now, host.area[session], { host.file(session, it) }, { host.go(LavoriHost.Go.All(session)) }, onChatOpen?.let { f -> { at: Long -> f(); host.go(LavoriHost.Go.Chat(session, at)) } }, thumbs = host, idle = idle)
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

/** La forma corta nella scheda della lista: una riga per area con la linea di fermate e «10 di 11»; sotto i sei lavori i tre più recenti. */
@Composable
fun LavoriBrevi(page: WorksPage?, failed: Boolean, now: Long, idle: Boolean = false, onOpen: (String?) -> Unit) {
    if (page == null) { KSection(stringResource(R.string.works), "k-lavori-attesa", stringResource(if (failed) R.string.works_read_failed else R.string.works_reading)) {}; return }
    val kind = LavoriAree.mode(page)
    if (kind == LavoriAree.Mode.NONE) return
    val day = dayOf(now)
    KSection(stringResource(R.string.works), "k-lavori", counts(LavoriAree.tally(page, null), LavoriAree.stillN(page, null, idle)).takeIf { it.isNotEmpty() }, wrap = true) {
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
                    BoxWithConstraints(Modifier.weight(2f)) { StopsLine(LavoriAree.segni(page, a.name, LavoriAree.stops(x, LavoriAree.slots(maxWidth.value, CELL_STEP)), idle), bg = V3.S1) }
                    Text(stringResource(R.string.works_of, x.done, x.total), style = V3.Meter.copy(color = V3.Tx2, textAlign = androidx.compose.ui.text.style.TextAlign.End), maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 66.dp))
                }
            }
            LavoriAree.Mode.FLAT -> LavoriAree.recent(page).forEach { w ->
                Row(
                    base.handCursor().clickable { onOpen(null) }.testTag("k-lavoro-${w.id}"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(leftOf(w, day), style = V3.Meter.copy(color = V3.Tx2), maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = whenWidth()))
                    LavoriMark(w, idle = idle)
                    Text(w.short, style = V3.Body.copy(color = if (w.state == "queued" || w.state == "waiting") V3.Tx2 else V3.Tx), modifier = Modifier.weight(1f))
                    if (LavoriAree.unseen(w)) NewDot()
                    if (w.state == "now") (idle && w.checking == null).let { off -> Text(stringResource(if (off) R.string.works_still_one else if (w.checking != null) R.string.works_checking_one else R.string.works_going), style = V3.Small.copy(color = if (off) V3.Tx2 else V3.Busy)) }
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
