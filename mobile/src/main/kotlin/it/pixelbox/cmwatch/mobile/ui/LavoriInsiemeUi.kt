package it.pixelbox.cmwatch.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.Work
import it.pixelbox.cmwatch.contract.WorksAll
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Insieme
import it.pixelbox.cmwatch.rules.Kpi
import it.pixelbox.cmwatch.rules.LavoriAree
import java.time.ZoneId
import kotlin.math.roundToInt

/*
 * La pagina «Lavori» della home (app-lavori-insieme-28-12, scelta di Franz del 28/12 13:09: «Foto accanto»; disegni di
 * 2026-12-28-lavori-insieme): la stessa cosa della vista di sessione, ma d'insieme. In alto chi lavora adesso; poi una riga per sessione con la
 * sua immagine, i fatti di oggi e quello che resta ai due lati della stessa barra; le ferme chiuse in una riga; Stanotte, i fatti di oggi, ieri.
 * Le regole in core/rules/Insieme.kt; gemella di Insieme.svelte e Linea.svelte. Colori solo per lo stato; niente testi tagliati.
 */

/**
 * La pagina con le sue due pagine interne: i giorni prima e i lavori di una sessione che lo stato non elenca più. Con un PC senza l'op
 * `works_all` resta quella di prima, che disegna [old]; sua è anche la parte dei giorni prima.
 */
@Composable
fun LavoriPage(
    host: LavoriHost, st: State, now: Long, header: LavoriHeader, onBack: () -> Unit, onNight: () -> Unit, onAddNight: () -> Unit, onRemoveNight: (String) -> Unit,
    old: @Composable (LavoriHeader, LavoriPart) -> Unit,
) {
    if (!host.allOn) return old(header, LavoriPart.ALL)
    LaunchedEffect(st.worksAllRev) { host.loadAll(st.worksAllRev) }
    val sub = host.sub
    BackHandler(enabled = sub != null) { host.sub = null }
    Column(Modifier.fillMaxSize().background(V3.Bg)) {
        // Sul telefono la testata la disegna AppShell, con lo stesso titolo.
        when {
            header == LavoriHeader.BAR || (header == LavoriHeader.DESK && sub != null) -> Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { if (sub != null) host.sub = null else onBack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), tint = Cm.text) }
                Text(lavoriTitle(sub), style = MaterialTheme.typography.titleLarge, color = Cm.text)
            }
            header == LavoriHeader.DESK -> Box(Modifier.padding(horizontal = 12.dp)) { DeskSectionTitle(stringResource(R.string.lavori_title)) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (sub) {
                LavoriHost.Sub.Days -> old(LavoriHeader.NONE, LavoriPart.DAYS)
                is LavoriHost.Sub.Session -> LavoriScroll { LavoriSession(host, sub.session, st.worksAllRev, now, idle = true, onChatOpen = null) }
                null -> {
                    val page = host.all()
                    when {
                        page != null -> LavoriInsieme(
                            page, st, now, host,
                            onSession = { name, session -> if (st.sessions.any { it.name == name }) host.open(name, null) else host.sub = LavoriHost.Sub.Session(name, session) },
                            onDays = { host.sub = LavoriHost.Sub.Days }, onNight = onNight, onAddNight = onAddNight, onRemoveNight = onRemoveNight,
                        )
                        host.allFailed() -> Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.works_read_failed), style = V3.Small, modifier = Modifier.weight(1f))
                            Text(stringResource(R.string.watch_retry), style = V3.Name.copy(fontSize = 15.sp, color = V3.Busy), modifier = Modifier.handCursor().clickable { host.loadAll(st.worksAllRev) }.padding(horizontal = 8.dp, vertical = 14.dp))
                        }
                        else -> Text(stringResource(R.string.works_reading), style = V3.Small, modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp))
                    }
                }
            }
        }
    }
}

/** Il titolo della pagina, anche per la testata del telefono. */
@Composable
internal fun lavoriTitle(sub: LavoriHost.Sub?): String = when (sub) {
    null -> stringResource(R.string.lavori_title)
    LavoriHost.Sub.Days -> stringResource(R.string.works_days)
    is LavoriHost.Sub.Session -> sub.name
}

@Composable
private fun LavoriScroll(content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    // La vista di una sessione porta da sola in vista l'area che si apre, come nella tendina.
    val shade = remember(scroll) { ShadeScroll(scroll) }
    Box(Modifier.fillMaxSize().onPlaced { shade.view = it }.verticalScroll(scroll), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints {
            val wide = maxWidth >= 640.dp
            Box(Modifier.widthIn(max = 866.dp).fillMaxWidth().padding(start = if (wide) 30.dp else 12.dp, end = if (wide) 30.dp else 12.dp, top = if (wide) 6.dp else 4.dp, bottom = if (wide) 40.dp else 28.dp)) {
                CompositionLocalProvider(LocalShadeScroll provides shade) { content() }
            }
        }
    }
}

/** Le misure: l'immagine, poi a sinistra della barra il nome e i fatti, a destra la coda e le sue parole. In dp; la barra è una sola per tutte le righe. */
private class Misure(val width: Float) {
    val wide = width >= 640
    /** Sotto i 340 dp immagine e nome cedono posto alle parole a destra, che se no si spezzerebbero. */
    private val tight = width < 340
    val foto = if (wide) 164f else if (tight) 80f else 117f
    val sin = if (wide) 190f else if (tight) 96f else 114f
    val gap = if (wide) 8.5 else 3.5
    val side = maxOf(6.0, gap)
    val right = width - foto - sin - maxOf(8.0, gap)
    val words = width - foto - sin - 9
}

/** [openRest] e [openNight], solo per le immagini di prova: le due righe già aperte. [onSession]: il nome come nello stato, poi come nel registro. */
@Composable
fun LavoriInsieme(
    page: WorksAll, st: State, now: Long, host: LavoriHost?, onSession: (name: String, session: String) -> Unit, onDays: () -> Unit,
    onNight: () -> Unit, onAddNight: () -> Unit, onRemoveNight: (String) -> Unit, openRest: Boolean = false, openNight: Boolean = false,
) {
    val day = Kpi.midnight(now, ZoneId.systemDefault())
    val all = remember(page, st.sessions, st.commitments, now) {
        val standby = st.commitments.orEmpty().filter { it.paused?.waits == "standby" }.map { it.task }.toSet()
        Insieme.of(page, { n -> Insieme.sessione(st.sessions.firstOrNull { it.name == n }, now) }, standby, day)
    }
    var rest by rememberSaveable { mutableStateOf(openRest) }
    var older by rememberSaveable { mutableStateOf(false) }
    LavoriScroll {
        BoxWithConstraints(Modifier.fillMaxWidth().testTag("lavori-insieme")) {
            val m = remember(maxWidth) { Misure(maxWidth.value) }
            Column(Modifier.fillMaxWidth()) {
                if (all.busy.isNotEmpty()) Adesso(all.busy, now, m.wide, host, onSession)
                if (all.rows.isNotEmpty()) Linee(all, now, m, host, onSession)
                else if (all.rest.isEmpty() && all.done.isEmpty()) Text(stringResource(R.string.works_all_none), style = V3.Body.copy(color = V3.Tx2), modifier = Modifier.padding(vertical = 12.dp))
                if (all.rest.isNotEmpty()) {
                    Row(Modifier.padding(top = 4.dp).handCursor().clickable(role = Role.Button) { rest = !rest }.heightIn(min = 48.dp).testTag("insieme-altre"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (rest) stringResource(R.string.works_rest_open) else pluralStringResource(R.plurals.works_rest, all.rest.size, all.rest.size), style = V3.Name.copy(fontSize = 15.sp, lineHeight = 21.sp, color = V3.Busy))
                        Freccia(rest)
                    }
                    if (rest) Gruppi(all, now, m.wide, onSession)
                }
                Notte(st, m.wide, openNight, onNight, onAddNight, onRemoveNight)
                if (all.done.isNotEmpty()) Fatti(all.done, older, now, host, { older = true }, onSession)
                val line = V3.Line
                Row(
                    // Senza fatti di oggi la riga di «Stanotte» è già qui sopra.
                    Modifier.fillMaxWidth().then(if (all.done.isEmpty()) Modifier else Modifier.padding(top = 6.dp).drawBehind { drawLine(line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }).handCursor().clickable(role = Role.Button, onClick = onDays).heightIn(min = 52.dp).testTag("insieme-ieri"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(stringResource(R.string.works_yesterday), style = V3.Name.copy(fontSize = 16.sp, lineHeight = 22.sp), modifier = Modifier.weight(1f))
                    Text((page.yesterday ?: 0).toString(), style = V3.Meter.copy(fontSize = 14.sp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx2, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun Freccia(open: Boolean) = Canvas(Modifier.size(11.dp, 7.dp)) {
    val u = density
    rotate(if (open) 180f else 0f) { drawPath(Path().apply { moveTo(0.8f * u, 0.9f * u); lineTo(10.2f * u, 0.9f * u); lineTo(5.5f * u, 6.3f * u); close() }, V3.Tx3) }
}

private fun picsOf(w: Work) = LavoriAree.picsOf(w).take(3)

/** Chi lavora adesso: con una sessione sola il suo lavoro ha l'immagine e sotto gli altri aperti; con più, una riga l'una. */
@Composable
private fun Adesso(busy: List<Insieme.Riga>, now: Long, wide: Boolean, host: LavoriHost?, onSession: (String, String) -> Unit) {
    val solo = busy.singleOrNull()
    val shape = RoundedCornerShape(18.dp)
    if (solo != null) {
        AdessoRow(solo, now, true, false, host, onSession)
        val more = solo.now.drop(1)
        if (more.isNotEmpty()) {
            val also = stringResource(R.string.works_also)
            val others = if (more.size > 1) pluralStringResource(R.plurals.works_others, more.size - 1, more.size - 1) else null
            Text(
                buildAnnotatedString { append(also); append(' '); withStyle(SpanStyle(color = V3.Tx)) { append(more.first().short) }; others?.let { append(' '); append(it) } },
                style = V3.Body.copy(color = V3.Tx2, fontSize = 15.sp, lineHeight = 20.sp), modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 8.dp),
            )
        }
        return
    }
    Column(Modifier.fillMaxWidth().clip(shape).background(V3.S2).border(1.dp, V3.Tx.copy(alpha = 0.07f), shape).testTag("insieme-adesso")) {
        busy.forEachIndexed { i, r -> key(r.session) {
            val rule = V3.Tx.copy(alpha = 0.09f)
            Box(if (i == 0) Modifier else Modifier.drawBehind { drawLine(rule, Offset(44.dp.toPx(), 0f), Offset(size.width - 16.dp.toPx(), 0f), 1.dp.toPx()) }) { AdessoRow(r, now, false, wide, host, onSession) }
        } }
    }
}

@Composable
private fun AdessoRow(r: Insieme.Riga, now: Long, solo: Boolean, wide: Boolean, host: LavoriHost?, onSession: (String, String) -> Unit) {
    val w = r.now.first()
    val pics = if (solo) picsOf(w) else emptyList()
    val shape = RoundedCornerShape(18.dp)
    val since = w.checking?.let { stringResource(R.string.works_checking, worksSince(it, now)) } ?: w.since?.let { worksSince(it, now) } ?: stringResource(R.string.works_going)
    val name = V3.Name.copy(fontSize = if (solo) 24.sp else 19.sp, lineHeight = if (solo) 27.sp else 23.sp, lineBreak = LineBreak.Heading)
    val small = V3.Small.copy(fontSize = 14.5.sp, lineHeight = 19.sp)
    val tap = Modifier.handCursor().clickable(role = Role.Button) { onSession(r.name, r.session) }.testTag("adesso-${r.name}")
    val head: @Composable () -> Unit = { Text(w.short, style = name); Text("${r.name}, $since", style = small.copy(color = V3.Busy)) }
    if (pics.isEmpty()) {
        Row(
            (if (solo) Modifier.fillMaxWidth().clip(shape).background(V3.S2).border(1.dp, V3.Tx.copy(alpha = 0.07f), shape) else Modifier.fillMaxWidth()).then(tap).padding(start = 16.dp, end = 16.dp, top = if (solo) 14.dp else 11.dp, bottom = if (solo) 14.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            val bg = V3.S2
            Canvas(Modifier.padding(top = if (solo) 5.dp else 3.dp).size(17.dp)) { drawStop(LavoriAree.stopOf(w), center, 17f, bg) }
            val note = r.note
            if (!wide || note == null) Column(Modifier.weight(1f)) { head(); note?.let { Text(it, style = small, modifier = Modifier.padding(top = 5.dp)) } }
            else {
                Column(Modifier.weight(1f)) { head() }
                Text(note, style = small, modifier = Modifier.weight(1f).padding(start = 13.dp, top = 2.dp))
            }
        }
        return
    }
    val bg = V3.Bg
    Box(Modifier.fillMaxWidth().clip(shape).background(bg).then(tap), contentAlignment = Alignment.BottomStart) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(0.74f)) {
                AreaCover(pics, host, Modifier.fillMaxSize(), big = true, corner = 0.dp, cut = BiasAlignment(0.2f, -0.6f))
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0.04f to bg, 0.26f to bg.copy(alpha = 0.88f), 0.44f to bg.copy(alpha = 0.62f), 0.66f to bg.copy(alpha = 0.14f), 0.82f to bg.copy(alpha = 0f))))
            }
        }
        Column(Modifier.fillMaxWidth(0.58f).heightIn(min = 114.dp).padding(start = 16.dp, top = 13.dp, bottom = 13.dp), verticalArrangement = Arrangement.Bottom) {
            head(); r.note?.let { Text(it, style = small, modifier = Modifier.padding(top = 5.dp)) }
        }
        Box(Modifier.matchParentSize().border(1.dp, V3.Tx.copy(alpha = 0.1f), shape))
    }
}

/** Le parole sotto la linea: chi aspetta te in ambra, i fermi da quando, la coda. */
@Composable
private fun paroleOf(r: Insieme.Riga, now: Long): List<Pair<String, Color>> = Insieme.parole(r).map { p ->
    val since = p.since
    when (p.k) {
        Insieme.Che.MINE -> pluralStringResource(R.plurals.works_you_n, p.n, p.n) to V3.Wait
        Insieme.Che.STILL -> (if (p.n == 1 && since != null) "1 " + stringResource(R.string.works_still, worksSince(since, now)) else pluralStringResource(R.plurals.works_still_n, p.n, p.n)) to V3.Tx2
        Insieme.Che.QUEUE -> stringResource(R.string.works_queue, p.n) to V3.Tx2
    }
}

/** Una riga per sessione, tutte sulla stessa barra: l'immagine, il nome sopra i fatti di oggi, le parole sotto la coda. */
@Composable
private fun Linee(all: Insieme.Vista, now: Long, m: Misure, host: LavoriHost?, onSession: (String, String) -> Unit) {
    val pen = rememberTextMeasurer(cacheSize = 32)
    val density = LocalDensity.current
    val style = V3.Small.copy(lineHeight = 18.sp)
    val axis = m.foto + m.sin
    val rule = lerp(V3.Bg, V3.Tx, 0.26f)
    Column(Modifier.fillMaxWidth().padding(top = 16.dp).drawBehind { drawLine(rule, Offset(axis * density.density, 2.dp.toPx()), Offset(axis * density.density, size.height - 6.dp.toPx()), 1.dp.toPx()) }.testTag("insieme-linee")) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            val head = V3.Body.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp)
            Text(pluralStringResource(R.plurals.works_done_today, all.count, all.count), style = head.copy(textAlign = TextAlign.End), modifier = Modifier.width(axis.dp).padding(end = 9.dp))
            Text(stringResource(R.string.works_left, all.left), style = head, modifier = Modifier.weight(1f).padding(start = 9.dp))
        }
        for (r in all.rows) key(r.session) {
            val words = paroleOf(r, now)
            // Le parole che stanno su una riga; se non ci stanno, le prime: chi aspetta te viene prima della coda.
            var n = words.size
            while (n > 1 && pen.measure(words.take(n).joinToString(", ") { it.first }, style).size.width > m.words * density.density) n--
            val done = r.today.count { it.state == "done" }
            val label = (listOfNotNull(
                r.name, if (r.today.isNotEmpty()) pluralStringResource(R.plurals.works_done_today, done, done) else null, if (r.now.isNotEmpty()) stringResource(R.string.works_going_n, r.now.size) else null,
            ) + words.map { it.first }).joinToString(", ")
            val cover = r.cover
            val before = Insieme.entraPrima(Insieme.past(r), if (cover != null) m.sin - 8.0 else if (m.wide) 180.0 else 78.0, m.gap)
            val after = Insieme.entra(Insieme.next(r), m.right, m.gap)
            val said: @Composable (Float) -> Unit = { start ->
                Text(buildAnnotatedString { words.take(n).forEachIndexed { i, (text, color) -> if (i > 0) append(", "); withStyle(SpanStyle(color = color)) { append(text) } } }, style = style, modifier = Modifier.padding(start = start.dp))
            }
            val name = V3.Name.copy(fontSize = 18.sp, lineHeight = 21.sp)
            Row(
                Modifier.fillMaxWidth().testTag("insieme-${r.name}").handCursor().clickable(role = Role.Button) { onSession(r.name, r.session) }.clearAndSetSemantics { contentDescription = label; role = Role.Button; onClick { onSession(r.name, r.session); true } }
                    .padding(top = if (cover != null) 7.dp else 6.dp, bottom = if (cover != null) 7.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (cover != null) {
                    Box(Modifier.width(m.foto.dp).padding(end = if (m.wide) 16.dp else 9.dp)) { AreaCover(listOf(cover), host, Modifier.fillMaxWidth().aspectRatio(108f / 66), corner = if (m.wide) 12.dp else 10.dp) }
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = name, modifier = Modifier.width(m.sin.dp).padding(end = 3.dp))
                        LineaInsieme(before, after, m.sin, m)
                        said(m.sin + 9)
                    }
                } else Column(Modifier.weight(1f)) {
                    Box(contentAlignment = Alignment.CenterStart) {
                        // Il nome si ferma prima dei fatti di oggi, che qui stanno sulla sua stessa riga.
                        Text(r.name, style = name, modifier = Modifier.width((axis - (if (before.isEmpty()) 3.0 else m.side + Insieme.lungo(before, m.gap) + 6)).toFloat().dp))
                        LineaInsieme(before, after, axis, m)
                    }
                    said(axis + 9)
                }
            }
        }
    }
}

/**
 * La linea di una sessione con «adesso» in mezzo: a sinistra i fatti di oggi, a destra quello che resta, coi segni di [StopsLine]. [axis] = a che
 * distanza dal bordo sta «adesso». Decorativa: chi ascolta sente i conteggi. Gemella di Linea.svelte.
 */
@Composable
private fun LineaInsieme(before: String, after: String, axis: Float, m: Misure) {
    val bg = V3.Bg
    val grey = railGrey(bg)
    val marks = remember(before, after, axis, m) {
        val from = (axis - m.side - Insieme.lungo(before, m.gap)).roundToInt()
        val start = (axis + m.side).roundToInt()
        Insieme.posti(before, m.gap).mapIndexed { i, x -> before[i] to from + x } + Insieme.posti(after, m.gap).mapIndexed { i, x -> after[i] to start + x }
    }
    val end = marks.lastOrNull()?.second ?: 0
    Canvas(Modifier.size((end + 8).dp, LineHeight)) {
        val y = size.height / 2
        val first = marks.firstOrNull()?.second ?: return@Canvas
        // Verde fin dove il lavoro è arrivato davvero: un lavoro fermo o in coda non lo allunga.
        val live = marks.lastOrNull { it.first in "fxmcv" }?.second ?: first
        if (end > live) drawLine(grey, Offset(live * density, y), Offset(end * density, y), 2 * density)
        if (live > first) drawLine(V3.Good, Offset(first * density, y), Offset(live * density, y), 2.5f * density, StrokeCap.Round)
        for ((k, x) in marks) if (k != '-') drawStop(k, Offset(x * density, y), 15f, bg)
    }
}

/** Le ferme, divise per il motivo; sul largo due gruppi per riga. */
@Composable
private fun Gruppi(all: Insieme.Vista, now: Long, wide: Boolean, onSession: (String, String) -> Unit) {
    val what: @Composable (Insieme.Riga) -> String = { r -> if (r.left == 1) (r.still + r.waits + r.queue).first().short else pluralStringResource(R.plurals.works_n, r.left, r.left) }
    val groups = listOf(R.string.works_half to all.still, R.string.works_waiting to all.waits, R.string.works_ready to all.ready, R.string.works_parked to all.parked).filter { it.second.isNotEmpty() }
    Column(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        groups.chunked(if (wide) 2 else 1).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                line.forEach { (title, rows) ->
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(title), style = V3.Small.copy(lineHeight = 20.sp), modifier = Modifier.padding(bottom = 2.dp))
                        rows.forEach { r ->
                            val since = if (title == R.string.works_half) Insieme.oldest(r.still) else null
                            Row(
                                Modifier.fillMaxWidth().handCursor().clickable(role = Role.Button) { onSession(r.name, r.session) }.heightIn(min = 48.dp).testTag("ferma-${r.name}").padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(r.name, style = V3.Name.copy(fontSize = 16.sp, lineHeight = 21.sp), modifier = Modifier.widthIn(max = 200.dp).alignByBaseline())
                                Text(what(r) + (since?.let { ", " + worksSince(it, now) } ?: ""), style = V3.Small.copy(textAlign = TextAlign.End), modifier = Modifier.weight(1f).alignByBaseline())
                            }
                        }
                    }
                }
                if (wide && line.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

/** La coda della notte: quanti lavori, «Aggiungi», il resoconto della notte scorsa. Si apre qui: «Togli» sta solo in questa pagina. */
@Composable
private fun Notte(st: State, wide: Boolean, startOpen: Boolean, onNight: () -> Unit, onAdd: () -> Unit, onRemove: (String) -> Unit) {
    val jobs = st.night.items.orEmpty()
    var open by rememberSaveable { mutableStateOf(startOpen) }
    val line = V3.Line
    val now = listOfNotNull(st.night.running?.let { stringResource(R.string.works_night_now, it) }, if (st.night.queued > 0) stringResource(R.string.works_queue, st.night.queued) else null).joinToString(", ").ifEmpty { stringResource(R.string.works_night_none) }
    val last: @Composable (Modifier) -> Unit = { at ->
        Row(at.handCursor().clickable(role = Role.Button, onClick = onNight).heightIn(min = 48.dp).testTag("notte-scorsa"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.works_last_night), style = V3.Name.copy(fontSize = 15.sp, lineHeight = 21.sp, color = V3.Busy))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Busy, modifier = Modifier.size(18.dp))
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp).drawBehind { for (y in listOf(0f, size.height)) drawLine(line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx()) }.testTag("insieme-notte"),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                Modifier.weight(1f).then(if (jobs.isNotEmpty()) Modifier.handCursor().clickable(role = Role.Button) { open = !open } else Modifier).heightIn(min = 54.dp).testTag("notte-apri"),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Icon(ImageVector.vectorResource(R.drawable.ic_luna), null, tint = V3.Tx2, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.lavori_tonight), style = V3.Name.copy(fontSize = 18.sp, lineHeight = 22.sp))
                Text(now, style = V3.Small.copy(lineHeight = 18.sp), modifier = Modifier.weight(1f, fill = false).padding(top = 2.dp))
                if (jobs.isNotEmpty()) Freccia(open)
            }
            if (wide && st.night.report != null) last(Modifier.padding(end = 6.dp))
            // Contratto 1.17: senza `items` il relay è precedente e la coda non si tocca dall'app.
            if (st.night.items != null) Text(
                stringResource(R.string.reg_add), style = V3.Name.copy(fontSize = 15.sp),
                modifier = Modifier.clip(CircleShape).background(V3.S3).handCursor().clickable(role = Role.Button, onClick = onAdd).testTag("notte-aggiungi").padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        if (!wide && st.night.report != null) last(Modifier.padding(start = 27.dp))
        if (open) Column(Modifier.fillMaxWidth().padding(start = 27.dp, bottom = 8.dp)) {
            jobs.forEach { j -> key(j.id) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(j.name, style = V3.Name.copy(fontSize = 16.sp, lineHeight = 21.sp))
                        LongText(j.prompt, style = V3.Small)
                        if (j.started != null) Text(stringResource(R.string.night_started), style = V3.Small.copy(color = V3.Busy))
                    }
                    Text(
                        stringResource(R.string.night_remove), style = V3.Name.copy(fontSize = 15.sp, lineHeight = 21.sp, color = if (j.started == null) V3.Busy else V3.Tx3),
                        modifier = Modifier.handCursor().clickable(enabled = j.started == null, role = Role.Button) { onRemove(j.id) }.testTag("notte-togli-${j.id}").padding(horizontal = 6.dp, vertical = 14.dp),
                    )
                }
            } }
        }
    }
}

/** Quanti fatti di oggi si vedono prima di aprire gli altri. */
private const val LAST = 3

/** I lavori di oggi: la linea in verticale, com'è già nella vista di sessione. */
@Composable
private fun Fatti(all: List<Insieme.Fatto>, older: Boolean, now: Long, host: LavoriHost?, onOlder: () -> Unit, onSession: (String, String) -> Unit) {
    val done = if (older || all.size <= LAST + 1) all else all.takeLast(LAST)
    val hid = all.size - done.size
    val tops = remember { Tops() }
    Text(stringResource(R.string.works_today), style = V3.Name.copy(fontSize = 20.sp, lineHeight = 24.sp), modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
    Box(Modifier.fillMaxWidth().padding(bottom = 4.dp).testTag("insieme-fatti")) {
        StopsList((if (hid > 0) "f" else "") + done.joinToString("") { LavoriAree.stopOf(it.w).toString() }, tops, 4.dp, { false }) {
            if (hid > 0) {
                val from = all.first().w.at
                Text(
                    if (from != null) pluralStringResource(R.plurals.works_earlier_since, hid, hid, worksSince(from, now)) else pluralStringResource(R.plurals.works_earlier, hid, hid),
                    style = V3.Name.copy(fontSize = 15.sp, lineHeight = 21.sp, color = V3.Busy), modifier = Modifier.fillMaxWidth().handCursor().clickable(role = Role.Button, onClick = onOlder).heightIn(min = 48.dp).testTag("fatti-altri").padding(start = 32.dp),
                )
            }
            done.forEach { d -> key(d.w.id) {
                val pics = picsOf(d.w)
                Row(Modifier.fillMaxWidth().handCursor().clickable(role = Role.Button) { onSession(d.name, d.session) }.heightIn(min = 48.dp).testTag("fatto-${d.w.id}").padding(start = 32.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(d.w.short, style = V3.Body.copy(fontSize = 16.sp, lineHeight = 21.sp))
                        Text(
                            listOfNotNull(d.name, if (d.w.state == "failed") stringResource(R.string.works_failed) else null, hhmmOf(d.w.at ?: 0)).joinToString(", "),
                            style = V3.Small.copy(fontSize = 13.5.sp, lineHeight = 17.sp),
                        )
                    }
                    if (pics.isNotEmpty()) AreaCover(pics, host, Modifier.width(74.dp).aspectRatio(118f / 74), small = true, corner = 8.dp)
                }
            } }
        }
    }
}
