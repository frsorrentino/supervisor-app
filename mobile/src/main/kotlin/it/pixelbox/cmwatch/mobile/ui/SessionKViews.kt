package it.pixelbox.cmwatch.mobile.ui

import kotlinx.coroutines.launch
import it.pixelbox.cmwatch.rules.PassiProva.Tone as ProvaTone
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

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
            Box(Modifier.riempita(fraction.coerceIn(0f, 1f)).heightIn(min = 6.dp).clip(RoundedCornerShape(3.dp)).background(color))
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
internal fun KSection(label: String, tag: String, note: String? = null, you: Boolean = false, wrap: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val head: @Composable () -> Unit = {
        // [wrap]: una nota lunga (i conteggi dei lavori) va sotto l'etichetta intera, invece di stringerla.
        if (wrap) androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label.uppercase(), style = V3.Meter.copy(color = V3.Tx3, letterSpacing = 0.08.em), maxLines = 1, modifier = Modifier.padding(end = 8.dp))
            note?.let { Text(it, style = V3.Meter.copy(color = V3.Tx3)) }
        } else Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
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
 * in grigio quando sotto ci sono le tappe della prova (app-pulsanti-ci-prova-30-11, variante B): il lavoro è fatto e il blu di «in
 * corso» diceva il contrario; di chi è il turno lo dice il filo delle tappe.
 */
@Composable
internal fun KTaskLine(title: String, state: String? = null, paused: Boolean = false, calm: Boolean = false) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LongText(title, Modifier.weight(1f), style = V3.Name.copy(fontSize = 17.sp))
        state?.let { Text(it, style = V3.Small.copy(color = if (paused) V3.Wait else if (calm) V3.Tx2 else V3.Busy), maxLines = 1) }
    }

/**
 * Le tappe della prova come filo a tre punti (app-pulsanti-ci-prova-30-11, variante B «Il filo»; Franz 01/12: «va bene b ma
 * aggiungerei un punto precedente anche se sarà sempre già fatto, 3 punti sono più chiari di 2»). Sotto il compito che verificano, tre
 * pallini su una linea sottile e sotto i nomi in parole intere ([it.pixelbox.cmwatch.rules.PassiProva.points]): il lavoro della
 * sessione, sempre fatto; la build, verde quando la si può installare; la prova, ambra con la mano e l'alone quando tocca a Franz.
 * Niente riquadri che sembrano tasti e niente riga sotto che ripete. Il moto fedele dei passi (app-animazioni-fedeli-26-11) sul filo: il
 * verde arriva al primo punto non passato con la molla 160 22, un punto passato si riempie di verde (260 24) e la spunta si disegna
 * 120 ms dopo (140 20), il punto che diventa quello di adesso fa il pop da 0,7 (500 14, spinta 6), in corso l'anello gira (un giro in
 * 0,8 s) e il nome ha l'onda (50 ms per lettera). Con le animazioni spente tutto al posto e l'anello fermo, che col suo spacco dice
 * comunque «in corso». Uguale sul web (StepBar.svelte).
 */
@Composable
internal fun KStepBar(
    steps: it.pixelbox.cmwatch.contract.ProofSteps,
) {
    val P = it.pixelbox.cmwatch.rules.PassiProva
    val pts = P.points(steps)
    if (pts.isEmpty()) return
    val n = pts.size
    val tones = pts.map { p -> p.tone }
    val off = animationsOff()
    val bar = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(P.filled(pts)) }
    val fs = androidx.compose.runtime.remember(n) { List(n) { k -> androidx.compose.animation.core.Animatable(if (tones[k] == ProvaTone.DONE) 1f else 0f) } }
    val cs = androidx.compose.runtime.remember(n) { List(n) { k -> androidx.compose.animation.core.Animatable(if (tones[k] == ProvaTone.DONE) 1f else 0f) } }
    val ps = androidx.compose.runtime.remember(n) { List(n) { androidx.compose.animation.core.Animatable(1f) } }
    val prev = androidx.compose.runtime.remember(n) { arrayOf(tones) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(tones, off) {
        val before = prev[0]
        prev[0] = tones
        if (off) {
            bar.snapTo(P.filled(pts))
            tones.forEachIndexed { k, t -> val d = if (t == ProvaTone.DONE) 1f else 0f; fs[k].snapTo(d); cs[k].snapTo(d); ps[k].snapTo(1f) }
            return@LaunchedEffect
        }
        scope.launch { bar.animateTo(P.filled(pts), Molla.of(160f, 22f)) }
        tones.forEachIndexed { k, t ->
            val done = t == ProvaTone.DONE
            scope.launch { fs[k].animateTo(if (done) 1f else 0f, Molla.of(260f, 24f)) }
            if (done && cs[k].targetValue < 1f) scope.launch { kotlinx.coroutines.delay(120); cs[k].animateTo(1f, Molla.of(140f, 20f)) }
            if (!done) scope.launch { cs[k].snapTo(0f) }
            if (P.current(t) && before.getOrNull(k) != t) scope.launch { ps[k].snapTo(0.7f); ps[k].animateTo(1f, Molla.of(500f, 14f), initialVelocity = 6f) }
        }
    }
    val running = !off && tones.any { t -> t == ProvaTone.RUN }
    val clock = if (!running) 0f else {
        val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "tappa")
        t.animateFloat(0f, 4000f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(4000, easing = androidx.compose.animation.core.LinearEasing)), label = "tempo").value
    }
    val turn = (clock % 800f) / 800f * 360f
    val wave = androidx.compose.animation.core.CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    val hand = androidx.compose.ui.res.painterResource(R.drawable.ic_hand)
    val good = V3.Good; val red = V3.Red; val busy = V3.Busy; val wait = V3.Wait; val track = V3.Line; val ink = V3.Tx3; val bg = V3.S1
    val words = pts.map { p -> pointWord(p) }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp).testTag("passi-prova")) {
        // Come .fl del mockup: pallini da 20 dp su una linea da 2, il primo e l'ultimo a filo dei bordi, il verde fin dove si è arrivati.
        // La linea va da un pallino all'altro e i pallini sono vuoti dentro: il filo sta bene su ogni fondo (la scheda è S2 di notte e
        // ha il velo ambra di giorno). L'alone ambra di 4 dp attorno al punto che tocca a Franz sta dentro i 28 dp di altezza.
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(28.dp)) {
            val r = 10.dp.toPx()
            val cy = size.height / 2
            val x0 = r
            val x1 = size.width - r
            val at = { i: Int -> if (n == 1) x0 else x0 + (x1 - x0) * i / (n - 1) }
            val line = 2.dp.toPx()
            for (i in 0 until n - 1) {
                val a = at(i) + r
                val e = at(i + 1) - r
                drawLine(track, Offset(a, cy), Offset(e, cy), line)
                val k = (bar.value.coerceIn(0f, 1f) * (n - 1) - i).coerceIn(0f, 1f)
                if (k > 0f) drawLine(good, Offset(a, cy), Offset(a + (e - a) * k, cy), line)
            }
            // Spunta e ✕ su una griglia di 24 alta 15 dp centrata sul punto, col colore della scheda sul pieno.
            val u = 15.dp.toPx() / 24f
            val round = androidx.compose.ui.graphics.drawscope.Stroke(2.8f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
            val ring = androidx.compose.ui.graphics.drawscope.Stroke(line)
            tones.forEachIndexed { i, t ->
                val c = Offset(at(i), cy)
                val f = fs[i].value.coerceIn(0f, 1f)
                val o = c - Offset(12f * u, 12f * u)
                scale(ps[i].value, c) {
                    if (t == ProvaTone.FAILED) {
                        drawCircle(red, r, c)
                        drawLine(bg, Offset(o.x + 8f * u, o.y + 8f * u), Offset(o.x + 16f * u, o.y + 16f * u), 2.8f * u, androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(bg, Offset(o.x + 16f * u, o.y + 8f * u), Offset(o.x + 8f * u, o.y + 16f * u), 2.8f * u, androidx.compose.ui.graphics.StrokeCap.Round)
                    } else {
                        if (t == ProvaTone.YOU) drawCircle(wait.copy(alpha = 0.18f), r + 2.dp.toPx(), c, style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx()))
                        if (f > 0f) drawCircle(good.copy(alpha = good.alpha * f), r, c)
                        if (f < 1f) {
                            val rr = r - line / 2
                            when (t) {
                                // .nd.run: l'anello blu con lo spacco a destra; gira quando le animazioni ci sono.
                                ProvaTone.RUN -> drawArc(busy.copy(alpha = 1f - f), 45f + turn, 270f, false, topLeft = c - Offset(rr, rr), size = Size(2 * rr, 2 * rr), style = ring)
                                ProvaTone.YOU -> drawCircle(wait.copy(alpha = 1f - f), rr, c, style = ring)
                                else -> drawCircle(ink.copy(alpha = 1f - f), rr, c, style = ring)
                            }
                        }
                        if (t == ProvaTone.YOU) {
                            val s = 13.dp.toPx()
                            translate(c.x - s / 2, c.y - s / 2) { with(hand) { draw(Size(s, s), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(wait)) } }
                        }
                        val k = cs[i].value.coerceIn(0f, 1f)
                        if (k > 0f) {
                            val path = androidx.compose.ui.graphics.Path().apply { moveTo(o.x + 5f * u, o.y + 12.5f * u); lineTo(o.x + 9.5f * u, o.y + 17f * u); lineTo(o.x + 19f * u, o.y + 7.5f * u) }
                            val pm = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
                            val part = androidx.compose.ui.graphics.Path()
                            pm.getSegment(0f, pm.length * k, part, true)
                            drawPath(part, bg, style = round)
                        }
                    }
                }
            }
        }
        // I nomi come .lb del mockup, Barlow media 13 su 20: il primo allineato a sinistra sotto il primo punto, l'ultimo a destra sotto
        // l'ultimo, quello in mezzo centrato sotto il suo, con 8 dp d'aria fra l'uno e l'altro. Se a destra o a sinistra manca qualche dp
        // (nella colonna del telefono «Build in corso» e «da provare dopo» sforano di poco) quello in mezzo si sposta di al più 8 dp; se
        // non basta, col testo grande, quello in mezzo sta in un terzo della riga e i nomi vanno a capo, senza mai finire uno sopra l'altro.
        androidx.compose.ui.layout.Layout(
            content = {
                pts.forEachIndexed { i, p ->
                    val t = p.tone
                    val color = when (t) { ProvaTone.DONE -> V3.Good; ProvaTone.RUN -> V3.Busy; ProvaTone.FAILED -> V3.Red; ProvaTone.YOU -> V3.Wait; ProvaTone.TODO -> V3.Tx3 }
                    val w = words[i]
                    val label = if (t == ProvaTone.RUN && running) androidx.compose.ui.text.buildAnnotatedString {
                        w.forEachIndexed { j, ch ->
                            val ph = (((clock - j * 50f) % 1600f) + 1600f) % 1600f / 1600f
                            val half = if (ph < 0.5f) ph * 2f else (1f - ph) * 2f
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = color.copy(alpha = 1f - 0.7f * wave.transform(half))))
                            append(ch)
                            pop()
                        }
                    } else androidx.compose.ui.text.AnnotatedString(w)
                    val align = when (i) { 0 -> androidx.compose.ui.text.style.TextAlign.Start; n - 1 -> androidx.compose.ui.text.style.TextAlign.End; else -> androidx.compose.ui.text.style.TextAlign.Center }
                    Text(
                        label, style = V3.Small.copy(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = color),
                        textAlign = align, maxLines = 3, modifier = Modifier.testTag("tappa-${p.kind.name.lowercase()}"),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        ) { ms, c ->
            val w = c.maxWidth
            val gap = 8.dp.roundToPx()
            val r = 10.dp.toPx()
            val cx = { i: Int -> if (n == 1) r else r + (w - 2 * r) * i / (n - 1) }
            val free = c.copy(minWidth = 0, minHeight = 0)
            // Su una riga: ogni nome largo quanto il suo testo; quello in mezzo (ce n'è uno con tre punti) al più 8 dp fuori centro.
            val nat = ms.map { m -> m.maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity) }
            val midX: Int? = when (n) {
                1 -> if (nat[0] <= w) 0 else null
                2 -> if (nat[0] + gap + nat[1] <= w) 0 else null
                3 -> {
                    val ideal = cx(1) - nat[1] / 2f
                    val lo = (nat[0] + gap).toFloat()
                    val hi = (w - nat[2] - gap - nat[1]).toFloat()
                    if (lo > hi) null else ideal.coerceIn(lo, hi).takeIf { x -> kotlin.math.abs(x - ideal) <= 8.dp.toPx() }?.toInt()
                }
                else -> null
            }
            if (midX != null) {
                val pl = ms.mapIndexed { i, m -> m.measure(free.copy(maxWidth = nat[i].coerceIn(0, w))) }
                val h = pl.maxOf { x -> x.height }
                return@Layout layout(w, h) {
                    pl[0].place(0, 0)
                    if (n > 1) pl[n - 1].place(w - pl[n - 1].width, 0)
                    if (n == 3) pl[1].place(midX, 0)
                }
            }
            // A capo: quello in mezzo in un terzo della riga, ai lati lo spazio che lascia.
            val mid = (1 until n - 1).associateWith { i -> ms[i].measure(free.copy(maxWidth = ((w - 2 * gap) / 3).coerceAtLeast(0))) }
            fun side(left: Boolean): Int = when {
                n == 1 -> w
                n == 2 -> (w - gap) / 2
                left -> (cx(1) - mid.getValue(1).width / 2f - gap).toInt()
                else -> (w - (cx(n - 2) + mid.getValue(n - 2).width / 2f) - gap).toInt()
            }.coerceAtLeast(0)
            val first = ms[0].measure(free.copy(maxWidth = side(true)))
            val last = if (n > 1) ms[n - 1].measure(free.copy(maxWidth = side(false))) else null
            val h = listOfNotNull(first, last).plus(mid.values).maxOf { pl -> pl.height }
            layout(w, h) {
                first.place(0, 0)
                last?.place(w - last.width, 0)
                mid.forEach { (i, pl) -> pl.place((cx(i) - pl.width / 2f).toInt().coerceIn(0, (w - pl.width).coerceAtLeast(0)), 0) }
            }
        }
    }
}

/** Le parole di un punto del filo (variante B): il lavoro fatto o i suoi test, la build, la prova. */
@Composable
private fun pointWord(p: it.pixelbox.cmwatch.rules.PassiProva.Point): String = stringResource(
    when (p.kind) {
        it.pixelbox.cmwatch.rules.PassiProva.Kind.WORK -> when (p.tone) { ProvaTone.FAILED -> R.string.step_work_test_ko; ProvaTone.RUN -> R.string.step_work_test_run; else -> R.string.step_work_done }
        it.pixelbox.cmwatch.rules.PassiProva.Kind.BUILD -> when (p.tone) { ProvaTone.DONE -> R.string.step_build_ok; ProvaTone.FAILED -> R.string.step_build_ko; ProvaTone.TODO -> R.string.step_build_todo; else -> R.string.step_build_run }
        it.pixelbox.cmwatch.rules.PassiProva.Kind.PROOF -> when (p.tone) { ProvaTone.DONE -> R.string.step_proof_ok; ProvaTone.FAILED -> R.string.step_proof_ko; ProvaTone.TODO -> R.string.step_proof_todo; else -> R.string.step_proof_you }
    },
)
