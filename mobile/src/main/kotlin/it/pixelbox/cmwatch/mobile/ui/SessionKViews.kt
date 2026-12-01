package it.pixelbox.cmwatch.mobile.ui

import kotlinx.coroutines.launch
import it.pixelbox.cmwatch.rules.PassiProva.Tone as ProvaTone
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.SessionK

/*
 * La scheda aperta di una sessione nella forma K (app-scheda-sessione-semplice-19-11, Franz 19/11 18:42; bozza
 * docs/mockups/scheda-sessione-19-11/k1.html). Un binario a sinistra fa da linea del tempo, un nodo per gruppo: Prima, Risultati,
 * Adesso, Prossimo, dall'alto come la chat; ogni riga è etichetta, testo e al massimo un tasto, e il tasto pieno sta in fondo.
 * Rifinita con impeccable, apple-design, mobile-native ed emil-design-eng: righe toccabili alte almeno 44 dp, monospazio solo per ore
 * e minuti, icone disegnate, una sola misura di etichetta.
 */

private val KLabel = 64.dp
private val KRail = 22.dp

/** I gruppi della linea del tempo, col binario che li unisce. */
@Composable
internal fun KTimeline(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val rail = V3.S3
    Column(
        modifier.fillMaxWidth().testTag("scheda-k").drawBehind {
            val x = 5.dp.toPx()
            drawRoundRect(rail, Offset(x, 12.dp.toPx()), Size(2.dp.toPx(), (size.height - 30.dp.toPx()).coerceAtLeast(0f)), CornerRadius(1.dp.toPx()))
        },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

enum class KTone { PAST, NOW, NEXT }

/** Un gruppo: il nodo sul binario, il titolo e una nota piccola accanto. */
@Composable
internal fun KGroup(title: String, tone: KTone, note: String? = null, tag: String, content: @Composable ColumnScope.() -> Unit) {
    val node = when (tone) { KTone.PAST -> V3.Tx3; KTone.NOW -> V3.Busy; KTone.NEXT -> V3.Wait }
    Column(Modifier.fillMaxWidth().testTag(tag)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(KRail), contentAlignment = Alignment.CenterStart) {
                Box(
                    Modifier.padding(start = 1.dp).size(10.dp).clip(CircleShape)
                        .then(if (tone == KTone.PAST) Modifier.background(V3.S1).border(2.dp, node, CircleShape) else Modifier.background(node)),
                )
            }
            Text(title, style = V3.Name.copy(color = if (tone == KTone.NEXT) V3.Wait else V3.Tx))
            note?.let { Text("  $it", style = V3.Small.copy(color = V3.Tx3), maxLines = 1) }
        }
        Column(Modifier.padding(start = KRail)) { content() }
    }
}

/** Una riga: l'etichetta piccola, il testo e al massimo un tasto. [onTap] la rende toccabile per intero. */
@Composable
internal fun KRow(label: String, mono: Boolean = false, onTap: (() -> Unit)? = null, action: (@Composable RowScope.() -> Unit)? = null, stack: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    // «Ti aspetta» porta la domanda e le scelte (app-colonna-ti-aspetta-24-11): accanto all'etichetta, a 320 dp col testo grande,
    // restavano 120 dp e si spezzavano le parole («consigli» / «ata»). Con `stack`, se accanto restano meno di 10 em del testo,
    // l'etichetta sta sopra e il contenuto prende tutta la riga.
    if (stack) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            val minText = with(androidx.compose.ui.platform.LocalDensity.current) { (V3.Body.fontSize * 10).toDp() }
            if (maxWidth - KLabel - 12.dp >= minText) KRow(label, mono, onTap, action, stack = false, content)
            else Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(if (onTap != null) Modifier.handCursor().clickable(onClick = onTap) else Modifier).padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(label, style = if (mono) V3.Meter.copy(color = V3.Tx2) else V3.Small.copy(color = V3.Tx2))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
                if (action != null) Row(verticalAlignment = Alignment.CenterVertically) { action() }
            }
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
            .then(if (onTap != null) Modifier.handCursor().clickable(onClick = onTap) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Mai una parola spezzata (app-tasti-riscontro-20-11: col testo grande di Franz «Contest» / «o»): la colonna è larga KLabel
        // o quanto la parola più lunga dell'etichetta, e va a capo solo fra le parole.
        Text(label, style = if (mono) V3.Meter.copy(color = V3.Tx2) else V3.Small.copy(color = V3.Tx2), maxLines = 2, modifier = Modifier.widthIn(min = KLabel).width(IntrinsicSize.Min).padding(top = 1.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
        if (action != null) Row(Modifier.padding(start = 10.dp).align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) { action() }
    }
}

/** Prima: «Altri N turni prima» in cima, poi gli ultimi turni dal più vecchio; il tocco apre la conversazione. */
@Composable
internal fun KTurns(b: SessionK.Before, onAll: () -> Unit, onOpen: (entry: String?) -> Unit) {
    if (b.hidden > 0) Text(
        pluralStringResource(R.plurals.k_more_turns, b.hidden, b.hidden), style = V3.Body.copy(color = V3.Busy),
        modifier = Modifier.heightIn(min = 44.dp).handCursor().clickable(onClick = onAll).padding(vertical = 12.dp).testTag("k-altri-turni"),
    )
    b.turns.forEach { t ->
        KRow(hhmmOf(t.start), mono = true, onTap = { onOpen(t.entry) }, action = {
            Text(stringResource(R.string.k_minutes, t.minutes), style = V3.Meter.copy(color = V3.Tx3), maxLines = 1, modifier = Modifier.widthIn(min = 44.dp))
        }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(if (t.ok) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = if (t.ok) V3.Good else V3.Red, modifier = Modifier.size(18.dp))
                Text(
                    t.text ?: stringResource(if (t.ok) R.string.k_turn_ok else R.string.k_turn_failed),
                    style = V3.Body.copy(color = if (t.text == null) V3.Tx2 else V3.Tx, fontStyle = if (t.text == null) FontStyle.Italic else FontStyle.Normal),
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.fadeEnd(),
                )
            }
        }
    }
}

/**
 * Contratto 1.156, Risultati: i risultati di oggi come pillole, il più nuovo per primo, che vanno a capo; un link o una release si apre
 * fuori, un file o un'immagine sulla sua voce della chat. Oltre cinque, quattro e «Altri N». Come la sezione k-risultati di Home.svelte.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun KResults(r: SessionK.Results, onAll: () -> Unit, onEntry: (String?) -> Unit) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        r.shown.forEach { x ->
            val icon = when (x.kind) {
                "image" -> Icons.Rounded.Image; "file" -> Icons.Rounded.Description
                "release" -> Icons.Rounded.Sell; else -> Icons.Rounded.Link
            }
            Row(
                Modifier.heightIn(min = 44.dp).clip(CircleShape).background(V3.S2).handCursor()
                    .clickable { val u = x.url; if (u != null) runCatching { uri.openUri(u) } else onEntry(x.entry) }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, null, tint = V3.Tx2, modifier = Modifier.size(16.dp))
                Text(x.label, style = V3.Body, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f, fill = false).fadeEnd())
            }
        }
        if (r.hidden > 0) Text(
            pluralStringResource(R.plurals.k_more_results, r.hidden, r.hidden), style = V3.Body.copy(color = V3.Busy),
            modifier = Modifier.align(Alignment.CenterVertically).heightIn(min = 44.dp).handCursor().clickable(onClick = onAll).padding(vertical = 12.dp).testTag("k-altri-risultati"),
        )
    }
}

/** La barra del contesto della riga Contesto: la percentuale accanto, ambra o rossa oltre le soglie. */
@Composable
internal fun KContextBar(fraction: Float, pct: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).heightIn(min = 6.dp).clip(RoundedCornerShape(3.dp)).background(V3.S3)) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).heightIn(min = 6.dp).clip(RoundedCornerShape(3.dp)).background(color))
        }
        Text("$pct%", style = V3.Meter.copy(color = if (color == V3.Busy) V3.Tx else color))
    }
}

/**
 * La pagina Utilizzo dopo la K: per ogni sessione che ha lavorato oggi, la più recente in cima, il nome con l'attività per ora e
 * «oggi Y%» dell'account, poi la giornata a fasce e i token per turno. Prima stavano nella carta aperta; come «Sessioni di oggi» in web/src/lib/SessionsToday.svelte.
 */
@Composable
internal fun KSessionsToday(st: it.pixelbox.cmwatch.contract.State, page: it.pixelbox.cmwatch.contract.TimelinePage?, data: it.pixelbox.cmwatch.contract.KpiData?, now: Long, zone: java.time.ZoneId) {
    val from = it.pixelbox.cmwatch.rules.Kpi.midnight(now, zone)
    val names = androidx.compose.runtime.remember(page, data, from) { SessionK.todaySessions(page, data, from) }
    if (names.isEmpty()) return
    val events = androidx.compose.runtime.remember(page) { page?.sessions.orEmpty().associate { it.session to it.events } }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(V3.S1).border(1.dp, V3.Line, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp).testTag("sessioni-oggi"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.sessions_today_title), style = V3.Section.copy(fontSize = 17.sp))
        names.forEachIndexed { i, name ->
            val s = st.sessions.firstOrNull { it.name == name }
            val live = s != null && s.state != it.pixelbox.cmwatch.contract.SessionState.GONE
            val ev = events[name].orEmpty()
            val share = it.pixelbox.cmwatch.rules.Kpi.todayShare(st, name)
            val turns = data?.let { d -> it.pixelbox.cmwatch.rules.Kpi.turnsOf(d, name) }.orEmpty()
            if (i > 0) Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).background(V3.Line))
            Column(Modifier.fillMaxWidth().testTag("sessione-oggi"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(name, style = V3.Body.copy(color = V3.Tx), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f).fadeEnd())
                    if (ev.isNotEmpty() && live) Kpi6(it.pixelbox.cmwatch.rules.Kpi.hourly(ev, now))
                    share?.let { p -> Text(stringResource(R.string.kpi5_today, p), style = V3.Meter.copy(color = V3.Tx2), maxLines = 1) }
                }
                if (ev.isNotEmpty()) Kpi11(it.pixelbox.cmwatch.rules.Kpi.day(ev, from, now, if (live) it.pixelbox.cmwatch.rules.Kpi.waitingSince(s!!) else null), from, now)
                if (turns.isNotEmpty()) Kpi10(turns)
            }
        }
    }
}

// ---- app-scheda-sessione-a-26-11 (proposta A approvata da Franz il 26/11): sezioni a tutta larghezza, senza binario né etichette ----

/** Le sezioni della scheda aperta, una sotto l'altra, divise da una riga. */
@Composable
internal fun KSections(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().testTag("scheda-k"), content = content)

/**
 * Una sezione: l'etichetta piccola in mono maiuscolo e, a destra, una nota (l'ora, «2 turni oggi»); [you] è «Tocca a te», un
 * riquadro ambra col suo tasto.
 */
@Composable
internal fun KSection(label: String, tag: String, note: String? = null, you: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val head: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(), style = V3.Meter.copy(color = if (you) V3.Wait else V3.Tx3, letterSpacing = 0.08.em), maxLines = 1, modifier = Modifier.weight(1f))
            note?.let { Text(it, style = V3.Meter.copy(color = V3.Tx3), maxLines = 1) }
        }
    }
    if (you) Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(V3.Wait.copy(alpha = 0.09f).compositeOver(V3.S1))
            .border(1.dp, V3.Wait.copy(alpha = 0.45f), RoundedCornerShape(14.dp)).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp).testTag(tag),
    ) { head(); content() }
    else Column(Modifier.fillMaxWidth().testTag(tag)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
        Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp)) { head(); content() }
    }
}

/**
 * Il compito di una sezione: il nome a sinistra, lo stato a destra (in corso in blu, in pausa in ambra). Senza compito ci sta
 * l'obiettivo: oltre una riga il ▶ accanto (app-play-lettura-ovunque-27-11), come a ogni testo lungo della scheda. [calm]: «in verifica»
 * in grigio quando sotto ci sono le tappe della prova (app-pulsanti-ci-prova-30-11, variante A): il lavoro è fatto e il blu di «in
 * corso» diceva il contrario; di chi è il turno lo dice la riga delle tappe.
 */
@Composable
internal fun KTaskLine(title: String, state: String? = null, paused: Boolean = false, calm: Boolean = false) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LongText(title, Modifier.weight(1f), style = V3.Name.copy(fontSize = 17.sp))
        state?.let { Text(it, style = V3.Small.copy(color = if (paused) V3.Wait else if (calm) V3.Tx2 else V3.Busy), maxLines = 1) }
    }

/**
 * Le tappe della prova come riga di stato (app-pulsanti-ci-prova-30-11, variante A «Riga di stato», provvisoria finché Franz non sceglie
 * fra A, B e C): sotto il compito che verificano, una riga di testo che va a capo se non ci sta. Ogni tappa ha il suo segno e il suo
 * colore ([it.pixelbox.cmwatch.rules.PassiProva.Tone]) e dice con parole intere cosa è successo o cosa aspetta Franz: «✓ Build verde»,
 * «✋ Da provare tu». Niente riquadri che sembrano tasti e niente riga sotto che ripeteva la stessa cosa. Il moto fedele dei passi
 * (app-animazioni-fedeli-26-11) resta dove ha ancora senso: la spunta si disegna 120 ms dopo che la tappa è passata (molla 140 20), la
 * tappa che diventa quella di adesso fa il pop da 0,7 (500 14, spinta 6), in corso la rotella (un giro in 0,8 s) e l'onda sul nome
 * (50 ms per lettera). Con le animazioni spente tutto al posto e la rotella ferma, che dice comunque «in corso».
 */
@Composable
internal fun KStepBar(
    steps: it.pixelbox.cmwatch.contract.ProofSteps,
) {
    if (steps.items.isEmpty()) return
    val P = it.pixelbox.cmwatch.rules.PassiProva
    val items = steps.items
    val n = items.size
    val tones = items.map { P.tone(it) }
    val off = animationsOff()
    val cs = androidx.compose.runtime.remember(n) { List(n) { k -> androidx.compose.animation.core.Animatable(if (tones[k] == ProvaTone.DONE) 1f else 0f) } }
    val ps = androidx.compose.runtime.remember(n) { List(n) { androidx.compose.animation.core.Animatable(1f) } }
    val prev = androidx.compose.runtime.remember(n) { arrayOf(tones) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(tones, off) {
        val before = prev[0]
        prev[0] = tones
        tones.forEachIndexed { k, t ->
            val done = t == ProvaTone.DONE
            if (off) { cs[k].snapTo(if (done) 1f else 0f); ps[k].snapTo(1f); return@forEachIndexed }
            if (done && cs[k].targetValue < 1f) scope.launch { kotlinx.coroutines.delay(120); cs[k].animateTo(1f, Molla.of(140f, 20f)) }
            if (!done) scope.launch { cs[k].snapTo(0f) }
            if (P.current(t) && before.getOrNull(k) != t) scope.launch { ps[k].snapTo(0.7f); ps[k].animateTo(1f, Molla.of(500f, 14f), initialVelocity = 6f) }
        }
    }
    val running = !off && tones.any { it == ProvaTone.RUN }
    val clock = if (!running) 0f else {
        val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "tappa")
        t.animateFloat(0f, 4000f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(4000, easing = androidx.compose.animation.core.LinearEasing)), label = "tempo").value
    }
    val wave = androidx.compose.animation.core.CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    // Come .sl del mockup e StepBar.svelte: 14 dp fra le tappe, 4 fra le righe, Barlow media 14/20, segni da 16 dp.
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(top = 8.dp).testTag("passi-prova"),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { i, st ->
            val tone = tones[i]
            val ink = when (tone) { ProvaTone.DONE -> V3.Good; ProvaTone.RUN -> V3.Busy; ProvaTone.FAILED -> V3.Red; ProvaTone.YOU -> V3.Wait; ProvaTone.TODO -> V3.Tx3 }
            val word = stepWord(st, tone)
            Row(
                Modifier.graphicsLayer { scaleX = ps[i].value; scaleY = ps[i].value }.testTag("tappa-${st.key}"),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (tone == ProvaTone.YOU) Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_hand), null, tint = ink, modifier = Modifier.size(16.dp))
                else if (tone != ProvaTone.TODO) androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
                    val u = size.width / 24f
                    val round = androidx.compose.ui.graphics.drawscope.Stroke(2.6f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                    when (tone) {
                        ProvaTone.DONE -> {
                            val path = androidx.compose.ui.graphics.Path().apply { moveTo(5f * u, 12.5f * u); lineTo(9.5f * u, 17f * u); lineTo(19f * u, 7.5f * u) }
                            val pm = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
                            val part = androidx.compose.ui.graphics.Path()
                            pm.getSegment(0f, pm.length * cs[i].value.coerceIn(0f, 1f), part, true)
                            drawPath(part, ink, style = round)
                        }
                        ProvaTone.FAILED -> {
                            drawLine(ink, Offset(7f * u, 7f * u), Offset(17f * u, 17f * u), 2.6f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            drawLine(ink, Offset(17f * u, 7f * u), Offset(7f * u, 17f * u), 2.6f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                        // L'arco di StepBar.svelte (M12 3a9 9 0 0 1 9 9): un quarto di giro di raggio 9 su 24; fermo, parte da mezzogiorno.
                        else -> drawArc(ink, (clock % 800f) / 800f * 360f - 90f, 90f, false, topLeft = Offset(3f * u, 3f * u), size = Size(18f * u, 18f * u), style = round)
                    }
                }
                val label = if (tone == ProvaTone.RUN && running) androidx.compose.ui.text.buildAnnotatedString {
                    word.forEachIndexed { j, ch ->
                        val ph = (((clock - j * 50f) % 1600f) + 1600f) % 1600f / 1600f
                        val half = if (ph < 0.5f) ph * 2f else (1f - ph) * 2f
                        pushStyle(androidx.compose.ui.text.SpanStyle(color = ink.copy(alpha = 1f - 0.7f * wave.transform(half))))
                        append(ch)
                        pop()
                    }
                } else androidx.compose.ui.text.AnnotatedString(word)
                Text(
                    label, style = V3.Small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, lineHeight = 20.sp, color = ink),
                    maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

/** Le parole di una tappa: le quattro del contratto con le loro frasi; una chiave nuova col nome che le dà il relay. */
@Composable
private fun stepWord(s: it.pixelbox.cmwatch.contract.ProofStep, t: ProvaTone): String {
    fun of(run: Int, ok: Int, ko: Int, todo: Int) = when (t) { ProvaTone.DONE -> ok; ProvaTone.FAILED -> ko; ProvaTone.TODO -> todo; else -> run }
    return when (it.pixelbox.cmwatch.rules.PassiProva.kind(s)) {
        it.pixelbox.cmwatch.rules.PassiProva.Kind.TEST -> stringResource(of(R.string.step_test_run, R.string.step_test_ok, R.string.step_test_ko, R.string.step_test_todo))
        it.pixelbox.cmwatch.rules.PassiProva.Kind.BUILD -> stringResource(of(R.string.step_build_run, R.string.step_build_ok, R.string.step_build_ko, R.string.step_build_todo))
        it.pixelbox.cmwatch.rules.PassiProva.Kind.PRERELEASE -> stringResource(of(R.string.step_pre_run, R.string.step_pre_ok, R.string.step_pre_ko, R.string.step_pre_todo))
        it.pixelbox.cmwatch.rules.PassiProva.Kind.PROOF -> stringResource(of(R.string.step_proof_you, R.string.step_proof_ok, R.string.step_proof_ko, R.string.step_proof_todo))
        it.pixelbox.cmwatch.rules.PassiProva.Kind.OTHER -> when (t) {
            ProvaTone.DONE -> s.label
            ProvaTone.FAILED -> stringResource(R.string.proof_failed, s.label)
            ProvaTone.TODO -> stringResource(R.string.proof_todo, s.label)
            else -> stringResource(R.string.proof_running, s.label)
        }
    }
}
