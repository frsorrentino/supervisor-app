package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.KpiData
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.TimelinePage
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Kpi
import it.pixelbox.cmwatch.rules.PhoneOverview
import it.pixelbox.cmwatch.rules.UtilizzoRules
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** La colonna dei nomi: «Settimana» col segno dell'account sta su una riga anche coi caratteri di sistema più grandi. */
@Composable private fun labW(): Dp = 100.dp * LocalDensity.current.fontScale
private val ARROW = 24.dp
private val GAP = 10.dp

/**
 * Il blocco Utilizzo aperto (scelta D di Franz, 30/10 20:11): righe compatte, un tocco apre il mini-grafico di quella riga, una
 * aperta per volta. Tutte le frecce su una verticale. La barra delle 5 ore e il grafico hanno la stessa colonna, così la tacca e
 * «adesso» cadono nello stesso punto; il resto sta nella pagina «Utilizzo e limiti», da «Tutti i dettagli».
 * quota-senza-cinque-ore: senza il dato di un account la sua riga delle 5 ore sparisce, e la settimana mostra sempre giorno e ritmo.
 */
@Composable
internal fun UtilizzoV3(rings: List<PhoneOverview.Ring>, st: State, page: TimelinePage?, data: KpiData?, now: Long, onDetails: () -> Unit, startOpen: String? = null, zone: ZoneId = ZoneId.systemDefault()) {
    var open by rememberSaveable { mutableStateOf(startOpen) }
    val shown = PhoneOverview.lineRings(rings)
    // La colonna dei valori si allarga coi caratteri di sistema; barra e grafico restano allineati perché la dividono.
    val valW = 80.dp * LocalDensity.current.fontScale
    val many = shown.size > 1
    val toggle = { k: String -> open = if (open == k) null else k }
    val hm = DateTimeFormatter.ofPattern("HH:mm")
    val age = UtilizzoRules.dataAge(st, now)
    Column(Modifier.fillMaxWidth().testTag("utilizzo-v3")) {
        // Franz 01/11 13:44: «la riga Utilizzo e la riga Settimana» sono ridondanti. Un account: la barra a tutta larghezza, senza riga.
        // Due account: la riga prende il nome dell'account, con «5 ore» rientrata sotto chi ha quel limite. Le origini stanno in «Tutti i dettagli».
        shown.forEach { r ->
            val noH5 = r.h5 == null
            val kw = "w7:${r.account}"
            val pace = weekPaceText(UtilizzoRules.weekDelta(r.w7, r.weekResetAt, now), UtilizzoRules.weekDay(r.weekResetAt, now))
            // app-quota-azzeramento-17-11: sotto ogni barra, sempre, l'ora in cui si azzera (o perché non si sa), dalla lettura vera.
            val q = st.quota[r.account]
            val resetW7 = q?.let { UtilizzoRules.resetLine(it.resetW7, now, it.stale, age) }?.let { resetText(it, zone) }
            val resetH5 = q?.let { UtilizzoRules.resetLine(it.resetH5, now, it.stale, age) }?.let { resetText(it, zone) }
            r.w7?.let { raw ->
                val w7 = raw.coerceIn(0, 100)
                if (!many) {
                    val inSlot = LocalUsageInSlot.current
                    Column(Modifier.fillMaxWidth().testTag("utilizzo-riga-unica").padding(top = if (inSlot) 8.dp else 14.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (!inSlot) {
                            Meter(w7, null, UtilizzoRules.elapsedPct(r.weekResetAt, UtilizzoRules.W7_S, now), Modifier.padding(start = 14.dp, end = 14.dp, bottom = 6.dp).fillMaxWidth(), stale = r.stale)
                            if (!r.stale && age == null) pace?.let { Note(it) }
                        }
                        resetW7?.let { Note(it.replaceFirstChar { c -> c.titlecase() }, Modifier.testTag("utilizzo-azzera-w7")) }
                    }
                } else {
                    UseRow(open == kw, { toggle(kw) }) {
                        Label(usageAccount(r.account, r.personal, shown.count { it.personal == r.personal } > 1))
                        Spacer(Modifier.width(GAP))
                        Meter(w7, null, UtilizzoRules.elapsedPct(r.weekResetAt, UtilizzoRules.W7_S, now), Modifier.weight(1f), stale = r.stale)
                        Spacer(Modifier.width(GAP))
                        Text("$w7%", style = V3.Meter.copy(color = if (r.stale) V3.Tx2 else V3.Tx), textAlign = TextAlign.End, modifier = Modifier.width(valW))
                    }
                    resetW7?.let { ResetNote(it, "utilizzo-azzera-w7") }
                    if (!r.stale && pace != null && (noH5 || open == kw)) Column(Modifier.padding(bottom = 10.dp)) { Note(pace) }
                }
            }
            if (r.h5 != null) {
                val pct = (r.h5 ?: 0).coerceIn(0, 100)
                val proj = r.pace?.projected
                val tick = UtilizzoRules.elapsedPct(r.resetAt, UtilizzoRules.H5_S, now)
                val k5 = "h5:${r.account}"
                UseRow(open == k5, { toggle(k5) }) {
                    Label(stringResource(R.string.kpi7_quota), indent = many)
                    Spacer(Modifier.width(GAP))
                    Meter(pct, proj, tick, Modifier.weight(1f), stale = r.stale)
                    Spacer(Modifier.width(GAP))
                    Text(if (proj != null && !r.stale) "$pct% → $proj%" else "$pct%", style = V3.Meter.copy(color = if (r.stale) V3.Tx2 else V3.Tx), textAlign = TextAlign.End, modifier = Modifier.width(valW))
                }
                resetH5?.let { ResetNote(it, "utilizzo-azzera-h5") }
                if (open == k5) Column(Modifier.padding(bottom = 10.dp)) {
                    run {
                    // «adesso» sopra il grafico, centrato sulla linea: fra le due ore in fondo non ci sta (Franz 30/10, correzione al mockup D).
                    if (tick != null) Aligned(valW) {
                        BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp)) {
                            val x = (maxWidth * (tick / 100f) - 30.dp).coerceIn(0.dp, (maxWidth - 60.dp).coerceAtLeast(0.dp))
                            Text(stringResource(R.string.usage_now), style = V3.Meter.copy(fontSize = 12.5.sp, color = V3.Tx), textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.offset(x = x).width(60.dp))
                        }
                    }
                    Aligned(valW) { Curve(r, now, Modifier.fillMaxWidth().height(58.dp)) }
                    Aligned(valW) {
                        BoxWithConstraints(Modifier.fillMaxWidth().height(18.dp)) {
                            r.resetAt?.let { reset ->
                                Text(hm.format(Instant.ofEpochSecond(reset - UtilizzoRules.H5_S).atZone(zone)), style = V3.Meter.copy(fontSize = 12.5.sp), modifier = Modifier.align(Alignment.CenterStart))
                                Text(hm.format(Instant.ofEpochSecond(reset).atZone(zone)), style = V3.Meter.copy(fontSize = 12.5.sp), modifier = Modifier.align(Alignment.CenterEnd))
                            }
                        }
                    }
                    if (proj != null && r.resetAt != null) Note(stringResource(R.string.usage_projection, proj, hm.format(Instant.ofEpochSecond(r.resetAt!!).atZone(zone))))
                    }
                }
            }
        }
        // Le sessioni dell'account più carico: accanto al numero il nome intero, che va a capo se è lungo.
        val top = shown.filter { !it.stale && it.h5 != null }.maxByOrNull { it.h5 ?: 0 }
        val split = top?.let { Kpi.split(st, it.account, 99) }
        split?.slices?.firstOrNull()?.let { first ->
            UseRow(open == "sessions", { toggle("sessions") }) {
                // Un nome lungo scende sotto l'etichetta e va a capo ai separatori, non a metà parola.
                V3Split(Modifier.weight(1f), gap = GAP, text = {
                    Text(stringResource(R.string.home_sec_sessions), style = V3.Name.copy(fontSize = 15.sp), maxLines = 1)
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(first.session.replace("-", "-\u200B"), style = V3.Small.copy(color = V3.Tx), textAlign = TextAlign.End, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(8.dp))
                        Text("${first.pct}%", style = V3.Meter.copy(color = V3.Tx), maxLines = 1)
                    }
                }
            }
            if (open == "sessions") Column(Modifier.padding(start = 14.dp, end = 12.dp + ARROW, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                split.slices.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(s.session.replace("-", "-\u200B"), style = V3.Small.copy(color = V3.Tx), modifier = Modifier.weight(1f))
                        Text("${s.pct}%", style = V3.Meter.copy(color = V3.Tx), maxLines = 1)
                    }
                }
                if (split.others > 0) Row { Text(stringResource(R.string.kpi4_others), style = V3.Small, modifier = Modifier.weight(1f)); Text("${split.others}%", style = V3.Meter) }
            }
        }
        page?.let { p ->
            val f = Kpi.dayFigures(p, state = st, now = now, zone = zone)
            UseRow(open == "today", { toggle("today") }) {
                Text(stringResource(R.string.usage_today), style = V3.Name.copy(fontSize = 15.sp), modifier = Modifier.width(labW()))
                Spacer(Modifier.width(GAP))
                Text("${f.prompts} ${stringResource(R.string.kpi18_prompt)} · ${f.commits} ${stringResource(R.string.kpi18_commit)}", style = V3.Meter.copy(color = V3.Tx), textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
            }
            if (open == "today") Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Aligned(0.dp) { Hours(f.perHour, Modifier.fillMaxWidth().height(28.dp)) }
                UtilizzoRules.peakHour(f.perHour, f.firstHour)?.let { Note(stringResource(R.string.usage_peak, it)) }
                data?.waits?.let { UtilizzoRules.waits(it.week) }?.let { w -> Note(stringResource(R.string.usage_waits, w.medianMin, w.closed)) }
                // Per esteso (Franz 31/10 22:06: «cos'è quella lettera M»): niente sigle.
                if (f.tokens > 0) Note(when {
                    f.tokens >= 1_000_000 -> (f.tokens / 1_000_000).toInt().let { n -> pluralStringResource(R.plurals.usage_tokens_million, n, n) }
                    f.tokens >= 1_000 -> (f.tokens / 1_000).toInt().let { n -> pluralStringResource(R.plurals.usage_tokens_thousand, n, n) }
                    else -> stringResource(R.string.usage_tokens_few, f.tokens.toInt())
                })
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).handCursor().clickable(onClick = onDetails).padding(start = 14.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.usage_details), style = V3.Name.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx3, modifier = Modifier.size(ARROW))
        }
    }
}

/** Il ritmo in parole, col giorno davanti se lo si passa; null senza dati. */
@Composable
internal fun weekPaceText(delta: Int?, day: Int?): String? {
    val d = delta ?: return null
    val p = when { d < 0 -> stringResource(R.string.usage_below_pace, -d); d > 0 -> stringResource(R.string.usage_above_pace, d); else -> stringResource(R.string.week_even) }
    return day?.let { stringResource(R.string.week_day_pace, it, p) } ?: p
}

/** Una riga col filo sopra e la freccia sulla verticale comune. */
@Composable
private fun UseRow(open: Boolean, onToggle: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).handCursor().clickable(onClick = onToggle).padding(start = 14.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        content()
        Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = V3.Tx3, modifier = Modifier.padding(start = 4.dp).size(ARROW))
    }
}

/** La colonna della barra, sotto la barra: stesso inizio, stessa fine. */
@Composable
private fun Aligned(valW: Dp, content: @Composable () -> Unit) {
    val end = 12.dp + ARROW + 4.dp + (if (valW > 0.dp) valW + GAP else 0.dp)
    Box(Modifier.fillMaxWidth().padding(start = 14.dp + labW() + GAP, end = end)) { content() }
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) = Text(text, style = V3.Small.copy(fontSize = 14.sp), modifier = modifier.padding(start = 14.dp, end = 12.dp + ARROW))

/** app-quota-azzeramento-17-11: la riga dell'azzeramento sotto la barra della riga, nella sua colonna, piccola. */
@Composable
private fun ResetNote(text: String, tag: String) =
    Text(text, style = V3.Small.copy(fontSize = 12.sp, lineHeight = 15.sp, color = V3.Tx3), modifier = Modifier.testTag(tag).padding(start = 14.dp + labW() + GAP, end = 12.dp + ARROW, bottom = 8.dp))

/**
 * app-quota-azzeramento-17-11: la riga sotto ogni percentuale della quota, una sola forma per tabellone, blocco aperto e Risorse:
 * «si azzera gio 3:00» (senza data, app-casella-settimana-27-11), «lettura di 2 h 05 fa», «non aggiornata», «azzerata, aspetto la lettura nuova». Il giorno nella
 * lingua delle stringhe (la configurazione), non in quella della JVM: con `Locale.getDefault()` usciva «Thu» fra parole italiane.
 */
@Composable
internal fun resetText(l: UtilizzoRules.ResetLine, zone: ZoneId = ZoneId.systemDefault()): String = when (l) {
    is UtilizzoRules.ResetLine.At -> UtilizzoRules.resetWhen(l.at, zone, androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).let { w ->
        stringResource(R.string.quota_reset_on, stringResource(R.string.reset_when, w.weekday, w.time))
    }
    UtilizzoRules.ResetLine.Passed -> stringResource(R.string.quota_reset_passed)
    is UtilizzoRules.ResetLine.Stale -> l.ageS?.let { a -> stringResource(R.string.quota_read_ago, it.pixelbox.cmwatch.contract.Durations.since(0, a)) } ?: stringResource(R.string.quota_line_stale)
}

@Composable
private fun Label(text: String, indent: Boolean = false) {
    Row(Modifier.width(labW()).padding(start = if (indent) 14.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = V3.Name.copy(fontSize = 15.sp, color = if (indent) V3.Tx2 else V3.Tx), maxLines = 1, softWrap = false)
    }
}

/** Dentro lo slot del tabellone barra e ritmo stanno già nella sua riga. */
internal val LocalUsageInSlot = androidx.compose.runtime.compositionLocalOf { false }

/** Il nome dell'account a parole; due dello stesso tipo si distinguono col nome vero. */
@Composable
internal fun usageAccount(name: String, personal: Boolean, sameKind: Boolean = false): String =
    if (sameKind) name else stringResource(if (personal) R.string.usage_account_personal else R.string.usage_account_work)

/** La barra: il pieno, la proiezione tratteggiata, la tacca di quanto è passato della finestra. */
@Composable
internal fun Meter(pct: Int, projected: Int?, tick: Float?, modifier: Modifier, stale: Boolean = false, alarm: Boolean = false) {
    val tone = if (stale) V3.Tx3 else if (pct >= 90) V3.Red else if (pct >= 75 || alarm) V3.Wait else V3.Tx2
    // app-animazione-barre-numeri-03-12: il pieno si riempie con la molla settle (Riempimento.kt); la proiezione parte dal suo bordo.
    val fill = rememberRiempimento(pct.toFloat())
    Canvas(modifier.height(12.dp)) {
        val pct = fill.value
        val h = 6.dp.toPx(); val y = (size.height - h) / 2; val r = androidx.compose.ui.geometry.CornerRadius(h / 2)
        drawRoundRect(V3.S3, Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, h), r)
        if (projected != null && projected > pct) drawLine(V3.Tx3, Offset(size.width * pct / 100f, size.height / 2), Offset(size.width * projected / 100f, size.height / 2), h, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
        if (pct > 0f) drawRoundRect(tone, Offset(0f, y), androidx.compose.ui.geometry.Size(size.width * pct.coerceAtMost(100f) / 100f, h), r)
        tick?.let { drawRect(Cm.qNow, Offset(size.width * it / 100f - 1.dp.toPx(), 0f), androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height)) }
    }
}

/** La curva delle 5 ore sulla stessa scala della barra: la linea verticale è la tacca. */
@Composable
private fun Curve(r: PhoneOverview.Ring, now: Long, modifier: Modifier) {
    val reset = r.resetAt ?: return
    val start = reset - UtilizzoRules.H5_S
    val pts = r.pace?.points.orEmpty()
    val tick = UtilizzoRules.elapsedPct(reset, UtilizzoRules.H5_S, now)
    Canvas(modifier) {
        val x = { t: Long -> size.width * ((t - start).toFloat() / UtilizzoRules.H5_S).coerceIn(0f, 1f) }
        val y = { p: Int -> size.height * (1f - p.coerceIn(0, 100) / 100f) }
        if (pts.size >= 2) {
            val line = Path().apply { pts.forEachIndexed { i, s -> if (i == 0) moveTo(x(s.ts), y(s.pct)) else lineTo(x(s.ts), y(s.pct)) } }
            val area = Path().apply { addPath(line); lineTo(x(pts.last().ts), size.height); lineTo(x(pts.first().ts), size.height); close() }
            drawPath(area, V3.S2)
            drawPath(line, V3.Tx2, style = Stroke(2.dp.toPx()))
            r.pace?.projected?.let { p -> drawLine(V3.Tx3, Offset(x(pts.last().ts), y(pts.last().pct)), Offset(size.width, y(p)), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))) }
        }
        tick?.let { val tx = size.width * it / 100f; drawLine(Cm.qNow, Offset(tx, 0f), Offset(tx, size.height), 2.dp.toPx()) }
    }
}

/** Le colonnine per ora, neutre: il colore spetta agli stati. */
@Composable
private fun Hours(perHour: List<Pair<Int, Int>>, modifier: Modifier) {
    val top = (perHour.maxOfOrNull { it.first + it.second } ?: 0).coerceAtLeast(1)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        perHour.forEach { (p, c) ->
            val n = p + c
            Box(Modifier.weight(1f).fillMaxHeight(if (n == 0) 0.08f else (n.toFloat() / top).coerceAtLeast(0.15f)).clip(RoundedCornerShape(1.5.dp)).background(if (n == 0) V3.S3 else V3.Tx2))
        }
    }
}

/** La pagina «Utilizzo e limiti», aperta da «Tutti i dettagli», dal menu e dalla riga della quota: quello che il blocco non mostra più. */
@Composable
internal fun UsagePage(st: State, ov: PhoneOverview.Model, page: TimelinePage?, data: KpiData?, now: Long, dataStale: Boolean, onBack: () -> Unit, zone: ZoneId = ZoneId.systemDefault(), pagella: it.pixelbox.cmwatch.contract.Pagella? = null) = V3Theme {
    Column(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("usage-page")) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), tint = V3.Tx) }
            Text(stringResource(R.string.menu_quadro), style = V3.Section.copy(fontSize = 22.sp, lineHeight = 26.sp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PhoneOverview.lineRings(ov.rings).forEach { r -> TabletQuotaPanel(r, now, dataStale = dataStale, dataAgeS = UtilizzoRules.dataAge(st, now)) }
            TodayPanel(ov.today, it.pixelbox.cmwatch.rules.UsageTodayRules.rows(st.usageToday))
            st.quota.keys.forEach { a -> Kpi.split(st, a)?.let { sp -> Kpi4(sp) } }
            page?.let { p -> Kpi18(Kpi.dayFigures(p, state = st, now = now, zone = zone)) }
            data?.waits?.let { w -> Kpi17(w, now) }
            KSessionsToday(st, page, data, now, zone)
            // app-rendiconti-2-02-11: la pagella anche qui, solo con righe da 10 casi in su.
            pagella?.takeIf { p -> it.pixelbox.cmwatch.rules.ContiRules.pagellaRows(p).isNotEmpty() }?.let { p ->
                Column(Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(V3.S1).then(Modifier.border(1.dp, V3.Line, androidx.compose.foundation.shape.RoundedCornerShape(14.dp))).padding(top = 12.dp)) {
                    Text(stringResource(R.string.home_sec_scorecard), style = V3.Section.copy(fontSize = 17.sp), modifier = Modifier.padding(start = 14.dp, bottom = 6.dp))
                    PagellaBody(p, zone)
                }
            }
        }
    }
}
