package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Durations
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.TimelineEvent
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.ModelText
import it.pixelbox.cmwatch.rules.Week7
import it.pixelbox.cmwatch.rules.PhoneOverview
import it.pixelbox.cmwatch.rules.SessionMeters
import it.pixelbox.cmwatch.rules.Summary
import it.pixelbox.cmwatch.rules.Tablet
import it.pixelbox.cmwatch.rules.UtilizzoRules
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/*
 * Il tablet (piano 04/10, mockup approvati da Franz il 04/10 00:03): sugli schermi da 840 dp la plancia. In alto la riga
 * di stato, a sinistra la barra di navigazione, poi le sessioni con le quote, al centro la conversazione (la `SessionSheet`
 * del telefono), a destra l'ispettore. I conti in `Tablet` (core).
 */

/** Monospazio con le cifre tabulari: i numeri non ballano quando cambiano. */
private val Mono get() = TextStyle(fontFamily = V3.Mono, fontFeatureSettings = "tnum", fontSize = 12.5.sp, color = Cm.text2)
private val MonoLabel = Mono.copy(fontSize = 11.sp, letterSpacing = 1.5.sp)

@Composable
private fun MiniBar(fraction: Float, modifier: Modifier = Modifier, color: Color = Cm.qLine) {
    Box(modifier.height(4.dp).clip(RoundedCornerShape(2.dp)).background(Cm.briefTrack)) {
        Box(Modifier.fillMaxHeight().riempita(fraction.coerceIn(0f, 1f)).background(color))
    }
}

/** L'età della riga: da quanto aspetta o lavora, l'ora in cui ha finito, da quanto è ferma. */
@Composable
private fun rowAge(r: Summary.Row, now: Long): String = when (r.group) {
    Summary.Group.WAITING -> Durations.since(r.session.question?.askedAt ?: r.session.since, now)
    Summary.Group.WORKING -> Durations.since(r.session.turnStarted ?: r.session.since, now)
    Summary.Group.FINISHED -> r.at?.let { hhmm(it) }.orEmpty()
    Summary.Group.STILL -> Durations.since(r.session.since, now)
}

private fun contextColor(pct: Int): Color = when (SessionMeters.contextTone(pct)) {
    it.pixelbox.cmwatch.rules.BriefCards.Tone.ALERT -> Cm.briefAlertRing
    it.pixelbox.cmwatch.rules.BriefCards.Tone.WARN -> Cm.briefWarn
    else -> Cm.briefRing
}

/**
 * Il doppio anello del polso (Utilizzo unito, approvato da Franz il 09/10 alle 16:17): la finestra di 5 ore fuori, azzurra
 * (rossa dal 90%), la settimana dentro, lavanda; al centro il segno dell'account. Un dato vecchio non disegna le 5 ore.
 */
@Composable
fun QuotaRing(ring: PhoneOverview.Ring, size: androidx.compose.ui.unit.Dp = 64.dp, stale: Boolean = ring.stale) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.minDimension * 0.1f
            fun arc(inset: Float, color: Color, sweep: Float) = drawArc(
                color, -90f, sweep, false, topLeft = Offset(inset, inset),
                size = Size(this.size.width - 2 * inset, this.size.height - 2 * inset), style = Stroke(w, cap = StrokeCap.Round),
            )
            arc(w / 2, Cm.briefTrack, 360f)
            ring.h5?.takeIf { !stale }?.let { arc(w / 2, if (it >= 90) Cm.briefAlertRing else Cm.qLine, 360f * it.coerceIn(0, 100) / 100f) }
            // quota-senza-cinque-ore: senza il dato l'anello fuori è la settimana, quello dentro resta vuoto.
            if (ring.h5 == null) ring.w7?.let { arc(w / 2, Cm.qLine, 360f * it.coerceIn(0, 100) / 100f) }
            val inner = w / 2 + w + 3.dp.toPx()
            arc(inner, Cm.briefTrack, 360f)
            if (ring.h5 != null) ring.w7?.let { arc(inner, Cm.qLine, 360f * it.coerceIn(0, 100) / 100f) }
        }
        AccountMark(ring.personal, size = size * 0.2f)
    }
}

/**
 * Il pannello di un account, uguale in home, nella colonna del tablet e nel cruscotto (Utilizzo unito, 09/10): in testa
 * l'anello del polso col numero grande e l'ora di ripartenza; sotto la finestra di 5 ore con la previsione al ritmo di
 * adesso fino alla ripartenza (piena fino a ora, tratteggiata dopo, soglie 80 e 100), poi la settimana col ritmo medio.
 */
@Composable
fun TabletQuotaPanel(ring: PhoneOverview.Ring, now: Long, dataStale: Boolean = false, dataAgeS: Long? = null) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Cm.surfaceLow).border(1.dp, Cm.line, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // quota-senza-cinque-ore: senza il dato la testa è la settimana, col giorno e il ritmo, e la sezione delle 5 ore non c'è.
        val noH5 = ring.h5 == null && ring.w7 != null
        val resetH5 = UtilizzoRules.resetLine(ring.readResetH5 ?: ring.resetAt, now, ring.stale, dataAgeS)?.let { resetText(it) }
        val resetW7 = UtilizzoRules.resetLine(ring.readResetW7 ?: ring.weekResetAt, now, ring.stale, dataAgeS)?.let { resetText(it) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            QuotaRing(ring, 64.dp, stale = ring.stale || dataStale)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PanelTitle(stringResource(if (noH5) R.string.tablet_week_label else R.string.tablet_quota_label), ring.account, null)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        (ring.h5 ?: ring.w7)?.let { "$it%" } ?: "–",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                        color = if (ring.stale) Cm.text2 else Cm.text,
                    )
                }
                // app-quota-azzeramento-17-11: la stessa riga del tabellone e del blocco Utilizzo; vecchia o passata lo dice invece dell'ora.
                (if (noH5) resetW7 else resetH5)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = if (ring.stale || dataAgeS != null) Cm.briefWarn else Cm.text2, modifier = Modifier.testTag("pannello-azzera-${if (noH5) "w7" else "h5"}")) }
            }
        }
        val reset = ring.resetAt
        val pct = ring.h5
        // Il ritmo delle cinque ore (1A e 1B, 25/10): solo con la quota letta e non vecchia, altrimenti la frase del perché.
        if (noH5) {
            if (!ring.stale && !dataStale) weekPaceText(UtilizzoRules.weekDelta(ring.w7, ring.weekResetAt, now), UtilizzoRules.weekDay(ring.weekResetAt, now))?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Cm.text)
            }
        } else if (reset != null && pct != null && !ring.stale && !dataStale) {
            val r = it.pixelbox.cmwatch.rules.Rhythm5h.of(ring.pace?.points.orEmpty(), pct, reset, now)
            RhythmBars(r)
            if (r.points.size >= 2) RhythmChart(r, now, Modifier.fillMaxWidth().height(150.dp))
            Text(
                when {
                    r.fullAt != null -> stringResource(R.string.rhythm_full_at, hhmm(r.fullAt!!), hhmm(reset))
                    r.projected != null && r.pct < 100 -> stringResource(R.string.rhythm_at_reset, r.projected!!, hhmm(reset))
                    r.points.size < 2 -> stringResource(R.string.tablet_forecast_none, hhmm(reset))
                    else -> stringResource(R.string.tablet_forecast_flat, hhmm(reset))
                },
                style = MaterialTheme.typography.bodySmall, color = Cm.text,
            )
        } else {
            ring.h5?.let { MiniBar(it / 100f, Modifier.fillMaxWidth()) }
            // Senza ritmo si dice perché: un dato vecchio (si proietterebbe dal passato) o letture ancora troppo poche.
            Text(
                when {
                    reset == null -> stringResource(R.string.ov_no_quota)
                    dataStale || ring.stale -> stringResource(R.string.tablet_forecast_stale, hhmm(reset))
                    else -> stringResource(R.string.tablet_forecast_none, hhmm(reset))
                },
                style = MaterialTheme.typography.bodySmall, color = Cm.text2,
            )
        }
        if (!noH5) {
            HorizontalDivider(color = Cm.line, modifier = Modifier.padding(vertical = 2.dp))
            PanelTitle(stringResource(R.string.tablet_week_label), ring.account, ring.w7?.let { "$it%" })
            resetW7?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Cm.text2, modifier = Modifier.testTag("pannello-azzera-w7")) }
        }
        val wp = ring.weekPoints
        val wr = ring.weekResetAt
        val w7 = ring.w7
        // La settimana ora per ora (2A e 2B, contratto 1.86): solo con i campioni, il rinnovo e la quota non vecchia.
        if (wp != null && wr != null && w7 != null && !ring.stale && !dataStale) {
            val c = Week7.chart(wp, w7, wr, now)
            val days = Week7.days(wp, w7, now)
            WeekChart(c, days, Modifier.fillMaxWidth().height(160.dp))
            ring.weekOrigins?.let { WeekOriginsBar(w7, it) }
            val el = (now - c.start).coerceAtLeast(0)
            val d = (el / 86400).toInt()
            val h = ((el % 86400) / 3600).toInt()
            // Il budget del giorno nella frase, non sulla riga: lì copriva la barra di oggi quando la supera (320 dp).
            val budget = stringResource(R.string.week_budget, String.format(LocalConfiguration.current.locales[0], "%.1f", Week7.BUDGET))
            Text(
                stringResource(R.string.week_used, androidx.compose.ui.res.pluralStringResource(R.plurals.week_days, d, d), androidx.compose.ui.res.pluralStringResource(R.plurals.week_hours, h, h)) + " · " + budget,
                style = MaterialTheme.typography.bodySmall, color = Cm.text,
            )
            WeekDaysChart(days, Modifier.fillMaxWidth().height(130.dp))
            Week7.samplesFrom(wp)?.let { from ->
                Text(stringResource(R.string.week_samples_from, dayShortTime(from)), style = MaterialTheme.typography.bodySmall, color = Cm.text2)
            }
        } else ring.w7?.let { w ->
            ring.weekOrigins?.let { WeekOriginsBar(w, it) }
            val projected = Tablet.weekProjected(w, ring.weekResetAt, now)
            WeekBar(w, projected)
            ring.weekResetAt?.let { at ->
                val runsOut = Tablet.weekRunsOut(w, at, now)
                Text(
                    when {
                        w >= 100 -> stringResource(R.string.tablet_week_full, dayTime(at))
                        runsOut != null -> stringResource(R.string.tablet_week_runs_out, dayTime(runsOut), dayTime(at))
                        projected != null -> stringResource(R.string.tablet_week_forecast, projected, dayTime(at))
                        else -> stringResource(R.string.tablet_week_reset, dayTime(at))
                    },
                    style = MaterialTheme.typography.bodySmall, color = Cm.text,
                )
            }
        }
    }
}

/**
 * «Oggi» (dalla Panoramica tolta il 09/10, l'unica statistica che in home non c'era): gli eventi della giornata per ora, le
 * ore non ancora arrivate a puntino, il totale a destra.
 */
@Composable
fun TodayPanel(bars: List<it.pixelbox.cmwatch.rules.DayBars.Bar>, usage: it.pixelbox.cmwatch.rules.UsageTodayRules.Rows? = null) {
    val shape = RoundedCornerShape(14.dp)
    val total = bars.sumOf { it.count }
    val peak = it.pixelbox.cmwatch.rules.DayBars.peak(bars).coerceAtLeast(1)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Cm.surfaceLow).border(1.dp, Cm.line, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Contratto 1.84 (Franz 24/10 19:46, B5): con `usage_today` al posto del grafico la quota di oggi per sessione.
        if (usage != null) {
            Text(stringResource(R.string.today_usage_label).uppercase(), style = MonoLabel)
            usage.rows.forEach { u -> UsageBar(u.session, u.pct, dim = false) }
            usage.others?.let { o -> UsageBar(stringResource(R.string.today_usage_others, o.n), o.pct, dim = true) }
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tablet_today_label).uppercase(), style = MonoLabel, modifier = Modifier.weight(1f))
            Text(total.toString(), style = Mono.copy(color = Cm.text))
        }
        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            val step = size.width / 24f
            val w = step * 0.6f
            for (h in 0 until 24) {
                val x = h * step + (step - w) / 2
                val count = bars.firstOrNull { it.hour == h }?.count
                if (count == null) {
                    drawCircle(Cm.briefTrack, 2.dp.toPx(), Offset(x + w / 2, size.height - 2.dp.toPx()))
                    continue
                }
                val tall = if (count == 0) 3.dp.toPx() else size.height * count / peak
                drawRoundRect(
                    if (count == 0) Cm.briefTrack else Cm.qLine, Offset(x, size.height - tall), Size(w, tall),
                    androidx.compose.ui.geometry.CornerRadius(w / 2, w / 2),
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("0", "6", "12", "18").forEach { Text(it, style = Mono.copy(fontSize = 11.sp), modifier = Modifier.weight(1f)) }
        }
    }
}

/** Una sessione nella quota di oggi: il nome, la barra, «34 %». */
@Composable
private fun UsageBar(name: String, pct: Int, dim: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(name, style = MaterialTheme.typography.bodyMedium, color = Cm.text, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.fillMaxWidth(0.42f))
        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Cm.briefTrack)) {
            Box(Modifier.riempita((pct.coerceIn(0, 100)) / 100f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(if (dim) Cm.text2.copy(alpha = 0.5f) else Cm.qLine))
        }
        Text("$pct %", style = Mono.copy(fontSize = 12.5.sp), modifier = Modifier.width(40.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

/** Il titolo di una parte del cruscotto, come quelli delle sezioni della home: maiuscolo, monospazio, la riga dopo. */
@Composable
internal fun DeskSectionTitle(text: String) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text.uppercase(), style = Mono.copy(letterSpacing = 1.8.sp))
        Box(Modifier.weight(1f).height(1.dp).background(Cm.line))
    }
}

/**
 * Il cruscotto del tablet senza colonne aperte (variante B, approvata da Franz il 09/10 alle 16:17): a destra della home,
 * Recap e Utilizzo larghi come pagine. Lo spazio stretto (finestra sotto i 720 dp liberi) li mette uno sopra l'altro.
 */
@Composable
fun TabletDashboard(recap: @Composable () -> Unit, usage: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(start = 14.dp, end = 16.dp)) {
        val usageColumn: @Composable (Modifier) -> Unit = { m ->
            Column(m.verticalScroll(rememberScrollState()).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DeskSectionTitle(stringResource(R.string.home_sec_usage))
                usage()
            }
        }
        if (maxWidth >= 720.dp) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight()) { recap() }
            usageColumn(Modifier.weight(1f).fillMaxHeight())
        } else Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(0.6f).fillMaxWidth()) { recap() }
            usageColumn(Modifier.weight(0.4f).fillMaxWidth())
        }
    }
}

/**
 * Il titolo di un pannello: «QUOTA 5H · PERSONAL» e la cifra a destra su una riga; quando non ci sta (carattere grande)
 * l'account va su una riga sua, senza «·», invece di spezzarsi a frammenti.
 */
@Composable
private fun PanelTitle(label: String, account: String, value: String?) {
    Layout(
        content = {
            Text(label.uppercase(), style = MonoLabel)
            Text("·", style = MonoLabel)
            Text(account.uppercase(), style = MonoLabel)
            Text(value.orEmpty(), style = Mono.copy(color = Cm.text))
        },
        modifier = Modifier.fillMaxWidth(),
    ) { m, c ->
        // Si decide sulle larghezze intrinseche, poi ogni pezzo si misura una volta sola.
        val gap = 8.dp.roundToPx()
        val free = Constraints()
        val w = { i: Int -> m[i].maxIntrinsicWidth(Constraints.Infinity) }
        val v = m[3].measure(free)
        if (w(0) + gap + w(1) + gap + w(2) + gap + v.width <= c.maxWidth) {
            val labelP = m[0].measure(free); val dot = m[1].measure(free); val acc = m[2].measure(free)
            val h = maxOf(labelP.height, v.height)
            layout(c.maxWidth, h) {
                labelP.placeRelative(0, 0); dot.placeRelative(labelP.width + gap, 0); acc.placeRelative(labelP.width + 2 * gap + dot.width, 0)
                v.placeRelative(c.maxWidth - v.width, (h - v.height) / 2)
            }
        } else {
            val labelW = m[0].measure(Constraints(maxWidth = (c.maxWidth - v.width - gap).coerceAtLeast(0)))
            val accW = m[2].measure(Constraints(maxWidth = c.maxWidth))
            val top = maxOf(labelW.height, v.height)
            layout(c.maxWidth, top + accW.height) {
                labelW.placeRelative(0, 0); v.placeRelative(c.maxWidth - v.width, (top - v.height) / 2); accW.placeRelative(0, top)
            }
        }
    }
}

/** La settimana: la parte usata piena, fino alla previsione al rinnovo più chiara, la tacca dell'80. */
@Composable
private fun WeekBar(pct: Int, projected: Int?) {
    // app-animazione-barre-numeri-03-12: la parte usata si riempie con la molla settle (Riempimento.kt).
    val fill = rememberRiempimento(pct.coerceIn(0, 100).toFloat())
    Canvas(Modifier.fillMaxWidth().height(10.dp)) {
        val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
        drawRoundRect(Cm.briefTrack, cornerRadius = r)
        projected?.let { drawRoundRect(Cm.qLine.copy(alpha = 0.35f), size = Size(size.width * it / 100f, size.height), cornerRadius = r) }
        drawRoundRect(Cm.qLine, size = Size(size.width * fill.value.coerceIn(0f, 100f) / 100f, size.height), cornerRadius = r)
        val x80 = size.width * 0.8f
        drawLine(Cm.briefWarn, Offset(x80, -2f), Offset(x80, size.height + 2f), strokeWidth = 1.5.dp.toPx())
    }
}


/**
 * 1A, una barra sola (app-utilizzo-barra-unica-01-12, Franz 01/12 13:40: «la doppia barra assieme all'indicatore giallo credo siano
 * ridondanti»): la quota, col pezzo oltre il tempo ambra e il segno giallo del tempo passato; sotto il segno il suo nome in parole,
 * «tempo 53%», giallo come lui ([MarkLabel]); sotto ancora di quanti punti la quota è avanti o indietro. Prima c'era anche la barra
 * «tempo», che ripeteva il segno. Come QuotaPanel.svelte.
 */
@Composable
private fun RhythmBars(r: it.pixelbox.cmwatch.rules.Rhythm5h.View) {
    val e = r.elapsed / 100f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.rhythm_quota), style = MaterialTheme.typography.bodySmall, color = Cm.text2, maxLines = 1, softWrap = false, modifier = Modifier.width(44.dp))
            Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Cm.briefTrack)) {
                Box(Modifier.fillMaxWidth(minOf(r.pct, r.elapsed).coerceIn(0, 100) / 100f).fillMaxHeight().background(Cm.qLine))
                if (r.ahead > 0) androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    Box(Modifier.padding(start = maxWidth * e).width(maxWidth * ((r.pct.coerceAtMost(100) - r.elapsed) / 100f)).fillMaxHeight().background(Cm.qOver))
                }
                Tick(e)
            }
            Text("${r.pct}%", style = Mono.copy(fontSize = 12.5.sp, color = Cm.text), textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.width(40.dp))
        }
        // Le stesse colonne della riga sopra: il nome sta sotto la barra, non sotto l'etichetta o la percentuale.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Spacer(Modifier.width(44.dp))
            MarkLabel(stringResource(R.string.rhythm_time_at, r.elapsed), r.elapsed, Modifier.weight(1f))
            Spacer(Modifier.width(40.dp))
        }
    }
    Text(
        when {
            r.ahead > 0 -> androidx.compose.ui.res.pluralStringResource(R.plurals.rhythm_ahead, r.ahead, r.ahead)
            r.ahead < 0 -> androidx.compose.ui.res.pluralStringResource(R.plurals.rhythm_behind, -r.ahead, -r.ahead)
            else -> stringResource(R.string.rhythm_even)
        },
        style = Mono.copy(fontSize = 12.5.sp, color = if (r.ahead > 0) Cm.qOver else Cm.text2),
    )
}

/** Il nome del segno del tempo sotto la barra, giallo come il segno, centrato su di lui e dentro i bordi ([Rhythm5h.markLabelX]). */
@Composable
private fun MarkLabel(text: String, elapsed: Int, modifier: Modifier = Modifier) {
    Layout({ Text(text, style = Mono.copy(fontSize = 12.5.sp, color = Cm.qNow), maxLines = 1, softWrap = false) }, modifier.testTag("ritmo-tempo")) { ms, c ->
        val p = ms.first().measure(c.copy(minWidth = 0))
        val x = it.pixelbox.cmwatch.rules.Rhythm5h.markLabelX(c.maxWidth, p.width, elapsed)
        layout(c.maxWidth, p.height) { p.placeRelative(x, 0) }
    }
}

/** La tacca del tempo passato sulla barra di 1A. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.Tick(at: Float) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = (maxWidth * at - 1.dp).coerceAtLeast(0.dp)).width(2.dp).fillMaxHeight().background(Cm.qNow))
    }
}

/**
 * 1B: la linea della finestra, la proiezione tratteggiata al ritmo dell'ultima ora, la fascia rossa dei minuti fermi fra il
 * 100% e il reset; etichette sul grafico, tenute dentro i bordi, e quelle che non ci stanno non si disegnano.
 */
@Composable
private fun RhythmChart(r: it.pixelbox.cmwatch.rules.Rhythm5h.View, now: Long, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val label = Mono.copy(fontSize = 11.sp)
    val strong = label.copy(color = Cm.text)
    val resetText = stringResource(R.string.rhythm_reset, hhmm(r.resetAt))
    val hundredText = r.fullAt?.let { stringResource(R.string.rhythm_hundred_at, hhmm(it)) }
    val nowText = stringResource(R.string.rhythm_now, r.pct)
    val idleText = r.idleMin?.let { stringResource(R.string.rhythm_idle, it) }
    val startText = hhmm(r.start)
    val nowTime = hhmm(now)
    Canvas(modifier) {
        val l = 2.dp.toPx()
        val xr = size.width - 6.dp.toPx()
        val y100 = 34.dp.toPx()
        val yb = size.height - 22.dp.toPx()
        fun x(f: Float) = l + (xr - l) * f
        fun y(p: Int) = y100 + (yb - y100) * (1f - p.coerceIn(0, 100) / 100f)
        val fullX = r.fullAt?.let { x(r.x(it)) }
        if (fullX != null) {
            drawRect(Cm.briefAlertRing.copy(alpha = 0.18f), Offset(fullX, y100), Size(xr - fullX, yb - y100))
            idleText?.let { t ->
                val m = measurer.measure(t, label.copy(color = Cm.briefAlertRing))
                if (xr - fullX >= m.size.height + 2.dp.toPx() && m.size.width <= yb - y100 - 8.dp.toPx()) {
                    val c = Offset((fullX + xr) / 2, (y100 + yb) / 2)
                    rotate(-90f, c) { drawText(m, topLeft = Offset(c.x - m.size.width / 2f, c.y - m.size.height / 2f)) }
                }
            }
        }
        drawLine(Cm.text2.copy(alpha = 0.6f), Offset(xr, y100 - 14.dp.toPx()), Offset(xr, yb), strokeWidth = 1.dp.toPx())
        val rt = measurer.measure(resetText, label)
        drawText(rt, topLeft = Offset(xr - rt.size.width, 0f))
        drawLine(Cm.text2, Offset(l, y100), Offset(xr, y100), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())))
        val above = y100 - 4.dp.toPx()
        var leftFree = xr
        if (hundredText != null && fullX != null) {
            val h = measurer.measure(hundredText, strong)
            val end = (fullX + 4.dp.toPx()).coerceIn(l + h.size.width, xr)
            drawText(h, topLeft = Offset(end - h.size.width, above - h.size.height))
            leftFree = end - h.size.width
        }
        val h100 = measurer.measure("100%", label)
        if (l + h100.size.width + 8.dp.toPx() < leftFree) drawText(h100, topLeft = Offset(l, above - h100.size.height))
        val line = Path().apply { r.points.forEachIndexed { i, (px, p) -> if (i == 0) moveTo(x(px), y(p)) else lineTo(x(px), y(p)) } }
        drawPath(line, Cm.qLine, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        val dot = Offset(x(r.nowX), y(r.pct))
        val proj = when {
            fullX != null -> Offset(fullX, y100)
            r.projected != null && r.pct < 100 -> Offset(xr, y(r.projected!!))
            else -> null
        }
        proj?.let {
            drawLine(Cm.qLine, dot, it, strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
            drawCircle(if (fullX != null) Cm.briefAlertRing else Cm.qLine, 4.dp.toPx(), it)
        }
        drawCircle(Cm.qNow, 4.dp.toPx(), dot)
        // «62% ora» a sinistra del punto, o a destra se a sinistra non ci sta; sotto se sopra tocca la riga del 100%.
        val n = measurer.measure(nowText, strong)
        val ny = if (dot.y - 8.dp.toPx() - n.size.height > y100 + 4.dp.toPx()) dot.y - 6.dp.toPx() - n.size.height else dot.y + 6.dp.toPx()
        val nx = if (dot.x - 7.dp.toPx() - n.size.width >= l) dot.x - 7.dp.toPx() - n.size.width else minOf(dot.x + 7.dp.toPx(), xr - n.size.width)
        drawText(n, topLeft = Offset(nx, ny))
        val base = size.height - 14.dp.toPx()
        val st = measurer.measure(startText, label)
        drawText(st, topLeft = Offset(l, base))
        val nt = measurer.measure(nowTime, label)
        val ntx = dot.x - nt.size.width / 2f
        if (ntx > l + st.size.width + 8.dp.toPx() && ntx + nt.size.width <= xr) drawText(nt, topLeft = Offset(ntx, base))
    }
}

/**
 * 2A: la settimana cumulata a gradini contro la diagonale del ritmo pari, la proiezione al ritmo delle ultime 48 ore fino
 * al 100% o al rinnovo; i giorni sotto, oggi in grassetto. Etichette tenute dentro i bordi, come in RhythmChart.
 */
@Composable
private fun WeekChart(c: Week7.Chart, days: List<Week7.Day>, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val label = Mono.copy(fontSize = 11.sp)
    val strong = label.copy(color = Cm.text)
    val renewal = stringResource(R.string.week_renewal, dayShortTime(c.resetAt))
    val endText = when {
        c.fullAt != null -> stringResource(R.string.week_hundred_at, dayTime(c.fullAt!!))
        c.projected != null && c.pct < 100 -> stringResource(R.string.week_at_renewal, c.projected!!)
        else -> null
    }
    val nowText = stringResource(R.string.rhythm_now, c.pct)
    val even = stringResource(R.string.week_even)
    val dayNames = days.map { dayShort(it.start) }
    Canvas(modifier) {
        val l = 2.dp.toPx()
        val xr = size.width - 6.dp.toPx()
        val y100 = 34.dp.toPx()
        val yb = 128.dp.toPx()
        fun x(f: Float) = l + (xr - l) * f
        fun y(p: Int) = y100 + (yb - y100) * (1f - p.coerceIn(0, 100) / 100f)
        val rt = measurer.measure(renewal, label)
        drawText(rt, topLeft = Offset(xr - rt.size.width, 0f))
        drawLine(Cm.text2.copy(alpha = 0.6f), Offset(xr, y100 - 14.dp.toPx()), Offset(xr, yb), strokeWidth = 1.dp.toPx())
        drawLine(Cm.text2, Offset(l, y100), Offset(xr, y100), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())))
        // La diagonale del ritmo pari e la sua scritta, dalla parte opposta alla linea: sotto se la quota è avanti.
        drawLine(Cm.text2.copy(alpha = 0.7f), Offset(l, yb), Offset(xr, y100), strokeWidth = 1.dp.toPx())
        val deg = Math.toDegrees(kotlin.math.atan2((y100 - yb).toDouble(), (xr - l).toDouble())).toFloat()
        val ahead = c.pct > c.nowX * 100
        val e = measurer.measure(even, label)
        val ep = Offset(x(0.2f), yb + (y100 - yb) * 0.2f)
        rotate(deg, ep) { drawText(e, topLeft = Offset(ep.x, if (ahead) ep.y + 2.dp.toPx() else ep.y - e.size.height - 2.dp.toPx())) }
        val fullX = c.fullAt?.let { x(c.x(it)) }
        val dot = Offset(x(c.nowX), y(c.pct))
        val proj = when {
            fullX != null -> Offset(fullX, y100)
            c.projected != null && c.pct < 100 -> Offset(xr, y(c.projected!!))
            else -> null
        }
        var leftFree = xr
        var endBelow = false
        if (endText != null && proj != null) {
            val m = measurer.measure(endText, strong)
            if (fullX != null) {
                val end = (fullX + 4.dp.toPx()).coerceIn(l + m.size.width, xr)
                drawText(m, topLeft = Offset(end - m.size.width, y100 - 4.dp.toPx() - m.size.height))
                leftFree = end - m.size.width
            } else {
                val end = (proj.x - 10.dp.toPx()).coerceIn(l + m.size.width, xr - 10.dp.toPx())
                val top = (proj.y - 10.dp.toPx() - m.size.height).coerceAtLeast(y100 + 2.dp.toPx())
                drawText(m, topLeft = Offset(end - m.size.width, top))
                endBelow = true
            }
        }
        val h100 = measurer.measure("100%", label)
        if (endBelow || l + h100.size.width + 8.dp.toPx() < leftFree) drawText(h100, topLeft = Offset(l, y100 - 4.dp.toPx() - h100.size.height))
        if (c.points.isNotEmpty()) {
            val line = Path().apply { c.points.forEachIndexed { i, (px, p) -> if (i == 0) moveTo(x(px), y(p)) else lineTo(x(px), y(p)) } }
            drawPath(line, Cm.qLine, style = Stroke(2.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        proj?.let {
            drawLine(Cm.qLine, dot, it, strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
            drawCircle(if (fullX != null) Cm.briefAlertRing else Cm.qLine, 4.dp.toPx(), it)
        }
        // Luce 3 (app-luci-02-11): la linea resta normale, brilla solo il punto di oggi (due velature, niente sfocature).
        if (!V3.day) { drawCircle(Cm.qNow.copy(alpha = 0.10f), 9.dp.toPx(), dot); drawCircle(Cm.qNow.copy(alpha = 0.25f), 6.dp.toPx(), dot) }
        drawCircle(Cm.qNow, 4.dp.toPx(), dot)
        val n = measurer.measure(nowText, strong)
        val ny = if (dot.y - 8.dp.toPx() - n.size.height > y100 + 4.dp.toPx()) dot.y - 6.dp.toPx() - n.size.height else dot.y + 6.dp.toPx()
        val nx = if (dot.x - 7.dp.toPx() - n.size.width >= l) dot.x - 7.dp.toPx() - n.size.width else minOf(dot.x + 7.dp.toPx(), xr - n.size.width)
        drawText(n, topLeft = Offset(nx, ny))
        val base = size.height - 14.dp.toPx()
        days.forEachIndexed { i, d ->
            val m = measurer.measure(dayNames[i], if (d.today) strong.copy(fontWeight = FontWeight.Bold) else label)
            drawText(m, topLeft = Offset(x((i + 0.5f) / 7) - m.size.width / 2f, base))
        }
    }
}

/** Da dove viene la settimana: una barra in tre pezzi e sotto le tre cifre, ognuna del colore del suo pezzo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekOriginsBar(w7: Int, o: it.pixelbox.cmwatch.contract.WeekOrigins) {
    Text(stringResource(R.string.week_origins_title, stringResource(if (it.pixelbox.cmwatch.rules.PhoneOverview.elidesArticle(w7)) R.string.week_origins_art_elided else R.string.week_origins_art), w7).uppercase(), style = MonoLabel)
    if (o.sessions + o.automations + o.requests <= 0) return
    val parts = listOf(
        Triple(o.sessions, Cm.qLine, R.string.week_origin_sessions),
        Triple(o.automations, Cm.briefAlertRing, R.string.week_origin_automations),
        Triple(o.requests, Cm.briefGood, R.string.week_origin_requests),
    )
    Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        parts.filter { it.first > 0 }.forEach { (v, c, _) -> Box(Modifier.weight(v.toFloat()).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(c)) }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        parts.forEach { (v, c, r) -> Text(stringResource(r, kotlin.math.round(v).toInt()), style = MaterialTheme.typography.bodySmall, color = c) }
    }
}

/** 2B: la spesa di ogni giorno contro la riga del budget di 100/7 (la cifra sta nella frase sopra), ambra sopra la riga; i giorni a venire tratteggiati. */
@Composable
private fun WeekDaysChart(days: List<Week7.Day>, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val label = Mono.copy(fontSize = 11.sp)
    val strong = label.copy(color = Cm.text)
    val today = stringResource(R.string.week_today)
    val names = days.map { if (it.today) today else dayShort(it.start) }
    Canvas(modifier) {
        val l = 2.dp.toPx()
        val bb = size.height - 18.dp.toPx()
        val slot = (size.width - 2 * l) / 7
        val bw = slot * 0.72f
        val top = maxOf(Week7.BUDGET * 1.35, days.maxOf { (it.spent ?: 0).toDouble() }) * 1.15
        fun y(p: Double) = (bb - (bb - 16.dp.toPx()) * (p / top)).toFloat()
        val yb = y(Week7.BUDGET)
        days.forEachIndexed { i, d ->
            val bx = l + slot * i + (slot - bw) / 2
            val spent = d.spent
            if (d.future) drawRoundRect(
                Cm.text2.copy(alpha = 0.6f), Offset(bx, yb), Size(bw, bb - yb), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
            ) else if (spent != null) {
                val ty = y(spent.toDouble())
                drawRoundRect(if (spent > Week7.BUDGET) Cm.qOver else Cm.qLine, Offset(bx, ty), Size(bw, bb - ty), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                val v = measurer.measure("$spent", strong)
                drawText(v, topLeft = Offset(bx + bw / 2 - v.size.width / 2f, ty - 4.dp.toPx() - v.size.height))
            }
            val m = measurer.measure(names[i], if (d.today) strong.copy(fontWeight = FontWeight.Bold) else label)
            drawText(m, topLeft = Offset(bx + bw / 2 - m.size.width / 2f, size.height - 14.dp.toPx()))
        }
        drawLine(Cm.text.copy(alpha = 0.8f), Offset(l, yb), Offset(size.width - l, yb), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
    }
}

private fun groupWord(g: Summary.Group) = when (g) {
    Summary.Group.WAITING -> R.string.tablet_state_waiting
    Summary.Group.FINISHED -> R.string.tablet_state_finished
    Summary.Group.WORKING -> R.string.tablet_state_working
    Summary.Group.STILL -> R.string.tablet_state_still
}

/**
 * L'ispettore a destra: la sessione (progetto, account, aperta da, turno), tre numeri (contesto, prompt e commit di oggi),
 * l'obiettivo e la cronologia di oggi dal contratto 1.29. `loading` finché la prima cronologia non arriva.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TabletInspector(i: Tablet.Inspector, quotaH5: Int?, loading: Boolean) {
    val s = i.session
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.tablet_insp_title).uppercase(), style = MonoLabel)
        KeyValue(stringResource(R.string.tablet_insp_project), s.project)
        KeyValue(stringResource(R.string.tablet_insp_account), listOfNotNull(s.account, quotaH5?.let { stringResource(R.string.quota_h5_short, it) }).joinToString(" · "))
        KeyValue(stringResource(R.string.tablet_insp_opened), stringResource(R.string.tablet_insp_opened_value, hhmm(i.openedAt), Durations.since(i.openedAt, i.openedAt + i.openFor)))
        KeyValue(
            stringResource(R.string.tablet_insp_turn),
            i.turn?.let { t -> listOfNotNull(Durations.since(0, t), s.tool).joinToString(" · ") } ?: stringResource(R.string.tablet_insp_turn_none),
        )
        ModelText.short(s.model)?.let { m -> KeyValue(stringResource(R.string.tablet_insp_model), listOfNotNull(m, s.effort).joinToString(" · ")) }
        // Contratto 1.16: la sessione in bassa priorità (oltre il limite, o proposta); sul telefono sta sotto la testata.
        it.pixelbox.cmwatch.rules.SessionsText.priority(s, stringResource(R.string.tablet_priority_active), stringResource(R.string.tablet_priority_offered))?.let { p ->
            KeyValue(stringResource(R.string.tablet_insp_priority), p)
        }
        // Col carattere grande due per riga: le etichette restano grandi e vanno a capo fra le parole, mai dentro.
        val perRow = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f) 2 else 3
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = perRow,
        ) {
            StatBox(s.context?.let { "$it%" } ?: "–", stringResource(R.string.tablet_insp_context), Modifier.weight(1f).fillMaxRowHeight())
            StatBox(i.prompts?.toString() ?: "–", stringResource(R.string.tablet_insp_prompts), Modifier.weight(1f).fillMaxRowHeight())
            StatBox(i.commits?.toString() ?: "–", stringResource(R.string.tablet_insp_commits), Modifier.weight(1f).fillMaxRowHeight())
        }
        s.goal?.let { gl ->
            Text(stringResource(R.string.goal).uppercase(), style = MonoLabel, modifier = Modifier.padding(top = 6.dp))
            // app-play-lettura-ovunque-27-11: l'obiettivo col ▶ accanto se va oltre una riga.
            LongText(gl.text, style = MaterialTheme.typography.bodyMedium, color = Cm.briefLabel)
        }
        Box(Modifier.padding(top = 8.dp)) { RuledLabel(stringResource(R.string.tablet_insp_today), Cm.text2) }
        when {
            i.today.isNotEmpty() -> i.today.forEach { e -> TimelineRow(e) }
            loading -> Text(stringResource(R.string.tablet_insp_today_loading), style = MaterialTheme.typography.bodySmall, color = Cm.text2)
            else -> Text(stringResource(R.string.tablet_insp_today_none), style = MaterialTheme.typography.bodySmall, color = Cm.text2)
        }
    }
}

@Composable
private fun KeyValue(key: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(key, style = Mono.copy(fontSize = 12.5.sp))
        Text(value, style = Mono.copy(fontSize = 12.5.sp, color = Cm.text), textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(Cm.surfaceLow).border(1.dp, Cm.line, shape).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(value, style = Mono.copy(fontSize = 22.sp, color = Cm.text, fontWeight = FontWeight.Medium))
        Text(label.uppercase(), style = MonoLabel.copy(fontSize = 11.sp, letterSpacing = 1.sp, lineBreak = androidx.compose.ui.text.style.LineBreak.Heading))
    }
}

/** Una riga della cronologia: l'ora, il tipo in una pillola (verde o rossa per un test), il testo; il commit con il suo hash. */
@Composable
private fun TimelineRow(e: TimelineEvent) {
    val tone = when {
        e.kind == "test" && e.ok == false -> Cm.briefAlertRing
        e.kind == "test" || (e.kind == "task" && e.ok == true) -> Cm.briefGood
        e.kind == "outcome" -> Cm.briefLabel
        else -> Cm.briefRing
    }
    val kind = when (e.kind) {
        "commit" -> R.string.tablet_kind_commit
        "prompt" -> R.string.tablet_kind_prompt
        "test" -> R.string.tablet_kind_test
        "outcome" -> R.string.tablet_kind_outcome
        "task" -> R.string.tablet_kind_task
        else -> null
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(hhmm(e.at), style = Mono.copy(fontSize = 12.5.sp), modifier = Modifier.padding(top = 2.dp))
        Text(
            (kind?.let { stringResource(it) } ?: e.kind).uppercase(), style = MonoLabel.copy(color = tone, fontSize = 11.sp), maxLines = 1,
            modifier = Modifier.border(1.dp, tone.copy(alpha = 0.8f), RoundedCornerShape(5.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
        )
        // app-play-lettura-ovunque-27-11: il testo della voce col ▶ accanto se va oltre una riga (si legge com'è scritto).
        LongText(
            if (e.kind == "commit" && e.ref != null) "${e.ref} ${e.text}" else e.text, Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium, color = Cm.text,
        )
    }
}

@Composable
private fun hhmm(epoch: Long): String =
    DateTimeFormatter.ofPattern("HH:mm", LocalConfiguration.current.locales[0]).format(Instant.ofEpochSecond(epoch).atZone(ZoneId.systemDefault()))

@Composable
private fun dayShort(epoch: Long): String =
    DateTimeFormatter.ofPattern("EEE", LocalConfiguration.current.locales[0]).format(Instant.ofEpochSecond(epoch).atZone(ZoneId.systemDefault())).trimEnd('.')

@Composable
private fun dayShortTime(epoch: Long): String = "${dayShort(epoch)} ${hhmm(epoch)}"

@Composable
private fun dayTime(epoch: Long): String =
    DateTimeFormatter.ofPattern("EEEE'\u00A0'HH:mm", LocalConfiguration.current.locales[0]).format(Instant.ofEpochSecond(epoch).atZone(ZoneId.systemDefault()))

/**
 * La testata di una colonna: l'icona della sessione come sul telefono, il nome, × per toglierla; sotto lo stato, la barra e
 * la cifra del contesto. `drag` è la presa: trascinata sopra un'altra colonna, si scambiano di posto.
 */
@Composable
fun TabletColumnHeader(r: Summary.Row, now: Long, onClose: () -> Unit, drag: Modifier = Modifier) {
    val s = r.session
    Column(Modifier.fillMaxWidth().background(LocalPageBg.current ?: Cm.bg).then(drag)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SessionBadge(s, 24.dp)
            Text(s.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = Cm.text, modifier = Modifier.weight(1f))
            // app-posizioni-sistema-27-11 gruppo 2: il ⋮ della sessione accanto al ×, come nel mockup della master.
            LocalHeadMore.current?.invoke()
            IconButton(onClick = onClose, modifier = Modifier.handCursor()) { Icon(Icons.Rounded.Close, stringResource(R.string.tablet_close_column, s.name), tint = Cm.text2) }
        }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                listOfNotNull(stringResource(groupWord(r.group)), rowAge(r, now).takeIf { r.group == Summary.Group.WORKING || r.group == Summary.Group.WAITING }).joinToString(" · ").uppercase(),
                style = MonoLabel.copy(color = groupTone(r.group)),
            )
        }
        HorizontalDivider(color = Cm.line)
    }
}

/**
 * Il tablet, seconda versione (Franz, 04/10 14:31-16:36): una vista sola, senza barre. La home del telefono in una colonna
 * di lato, a sinistra o a destra con un clic su ⇄; da una a quattro sessioni in colonne affiancate, aggiunte toccando le
 * loro schede nella home. Una colonna trascinata per la testata scambia il posto con quella su cui la si lascia; i bordi
 * fra le colonne si trascinano a scatti di un dodicesimo (`Tablet.Shares`). Con `inspector`, i dettagli dall'altro lato.
 * app-posizioni-sistema-27-11 gruppo 6: la colonna della home è larga 400 dp, 440 da 1680 (Tablet.homeDp, come Desk.svelte), e con la
 * master ha sopra il suo foglio; allora sta a destra e ⇄ non c'è (`onHomeSide` null). Le colonne non si spostano per il foglio.
 */
@Composable
fun TabletDesk(
    home: @Composable () -> Unit, homeRight: Boolean, onHomeSide: (() -> Unit)?,
    columns: List<String>, shares: List<Int>, onSwap: (Int, Int) -> Unit, onShares: (List<Int>) -> Unit,
    column: @Composable (name: String, drag: Modifier) -> Unit,
    empty: @Composable () -> Unit,
    /** Al posto delle colonne, per esempio il Registro aperto dal menu della home. */
    override: (@Composable () -> Unit)? = null,
    inspector: (@Composable () -> Unit)? = null,
    /** Quello che va nella barra del titolo della finestra, quando Android la lascia all'app (Pixel Tablet in finestra). */
    caption: (@Composable RowScope.() -> Unit)? = null,
    /** Le pillole + e › accanto alle sessioni della home, nel filo verso le colonne (app-sessione-sostituisci-03-11). */
    swap: SwapPills? = null,
    /** app-colonne-strette-05-11: la colonna a striscia, col tocco che la riapre; null = mai strisce. */
    strip: (@Composable (name: String, onOpen: () -> Unit) -> Unit)? = null,
) {
    // La barra del titolo nostra (Franz, 05/10 11:21: «come fa Chrome»): in una finestra di Android 15 e successivi la barra
    // è trasparente (MainActivity) e la riempiamo noi, lasciando liberi i tasti di sistema. Senza barra (schermo intero,
    // Chromebook) tutto come prima.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val captionPx = androidx.compose.foundation.layout.WindowInsets.captionBar.getTop(density)
    if (caption != null && captionPx > 0) {
        val view = androidx.compose.ui.platform.LocalView.current
        val buttons = if (android.os.Build.VERSION.SDK_INT >= 35)
            view.rootWindowInsets?.getBoundingRects(android.view.WindowInsets.Type.captionBar()).orEmpty() else emptyList()
        Column(Modifier.fillMaxSize().background(Cm.bg)) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(with(density) { captionPx.toDp() })) {
                val w = constraints.maxWidth
                val left = buttons.filter { it.centerX() < w / 2 }.maxOfOrNull { it.right } ?: 0
                val right = buttons.filter { it.centerX() >= w / 2 }.minOfOrNull { it.left }?.let { w - it } ?: 0
                CaptionStrip(Modifier.padding(start = with(density) { left.toDp() }, end = with(density) { right.toDp() }), caption)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                DeskBody(home, homeRight, onHomeSide, columns, shares, onSwap, onShares, column, empty, override, inspector, insets = false, swap = swap, strip = strip)
            }
        }
        return
    }
    DeskBody(home, homeRight, onHomeSide, columns, shares, onSwap, onShares, column, empty, override, inspector, insets = true, swap = swap, strip = strip)
}

/** La barra del titolo dell'app: le colonne come schede a sinistra, a destra quello che serve (la quota); il resto si trascina. */
@Composable
internal fun CaptionStrip(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

/** Una scheda della barra del titolo: la sessione di una colonna; il tocco porta il cursore nel suo campo, × la chiude. */
@Composable
fun CaptionTab(s: Session, onFocus: () -> Unit, onClose: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(Cm.surface).handCursor().clickable(onClick = onFocus).handCursor()
            .padding(start = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SessionBadge(s, 16.dp)
        Text(s.name, style = MaterialTheme.typography.labelLarge, color = Cm.text, maxLines = 1)
        IconButton(onClick = onClose, modifier = Modifier.size(28.dp).handCursor()) {
            Icon(Icons.Rounded.Close, stringResource(R.string.tablet_close_column, s.name), tint = Cm.text2, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DeskBody(
    home: @Composable () -> Unit, homeRight: Boolean, onHomeSide: (() -> Unit)?,
    columns: List<String>, shares: List<Int>, onSwap: (Int, Int) -> Unit, onShares: (List<Int>) -> Unit,
    column: @Composable (name: String, drag: Modifier) -> Unit, empty: @Composable () -> Unit,
    override: (@Composable () -> Unit)?, inspector: (@Composable () -> Unit)?, insets: Boolean,
    swap: SwapPills? = null, strip: (@Composable (name: String, onOpen: () -> Unit) -> Unit)? = null,
) {
    val edge = androidx.compose.runtime.remember { EdgeSpots() }
    androidx.compose.runtime.SideEffect { edge.swap = swap.takeIf { columns.isNotEmpty() && override == null } }
    // La home cambia lato scivolando sopra le colonne, che scivolano dall'altra parte (Franz, 04/10 22:15: «spartane»). Le
    // parti restano nello stesso punto della composizione e cambiano solo posizione: la home non si ricrea e tiene lo
    // scorrimento.
    val off = animationsOff()
    val side by androidx.compose.animation.core.animateFloatAsState(
        if (homeRight) 1f else 0f,
        // La molla senza rimbalzo dei gesti della master: la home cambia lato insieme a lei (app-lato-animazione-06-11, prova 277).
        if (off) androidx.compose.animation.core.snap() else Fx.land(),
        label = "homeSide",
    )
    // Un solo fondo, il più scuro, su tutta la tela, corsia compresa (app-superfici-plancia-07-11, Franz 07/11 17:02: il grigio più
    // scuro della home contro quello più chiaro dietro le sessioni faceva asimmetria). Prima la luce 4 (app-luci-02-11).
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(Cm.bg).then(if (insets) Modifier.systemBarsPadding() else Modifier.navigationBarsPadding())) {
        // La colonna della home come sulla web larga (app-posizioni-sistema-27-11 gruppo 6): 400 dp, 440 da 1680.
        val homeW = Tablet.homeDp(maxWidth.value.toInt()).dp
        val handleW = CORSIA_DP.dp
        val detailsW = if (inspector != null) 341.dp else 0.dp
        val total = maxWidth
        // Da sinistra: home, maniglia, colonne, dettagli; con la home a destra l'ordine si rovescia.
        val at = { left: androidx.compose.ui.unit.Dp, right: androidx.compose.ui.unit.Dp ->
            Modifier.offset { androidx.compose.ui.unit.IntOffset((left + (right - left) * side).roundToPx(), 0) }
        }
        // Senza colonne lo spazio è del cruscotto (variante B, 09/10): niente puntini dietro.
        val dashboard = override == null && columns.isEmpty()
        Box(at(homeW + handleW, detailsW).width(total - homeW - handleW - detailsW).fillMaxHeight().then(if (dashboard) Modifier else Modifier.dotGrid())) {
            if (override != null) override()
            else if (columns.isEmpty()) empty()
            else Columns(columns, shares, onSwap, onShares, homeRight, column, strip)
        }
        inspector?.let { i ->
            Row(at(total - detailsW, 0.dp).width(detailsW).fillMaxHeight()) {
                if (!homeRight) VerticalDivider(color = Cm.line)
                Box(Modifier.weight(1f).fillMaxHeight()) { i() }
                if (homeRight) VerticalDivider(color = Cm.line)
            }
        }
        // Le colonne di nuovo uguali, quando non lo sono (Franz, 05/10 12:30: «ci vuole un tasto per resettare le dimensioni»).
        val reset = if (columns.size > 1 && shares != Tablet.Shares.equal(columns.size)) ({ onShares(Tablet.Shares.equal(columns.size)) }) else null
        // La corsia fra la home e le colonne, con ⇄ e il ripristino in alto e il + o il filo di ogni sessione (Corsia).
        Corsia(edge, at(homeW, total - homeW - handleW).zIndex(2f)) { HomeSideButtons(homeRight, onHomeSide, reset) }
        // A metà strada la home passa sopra le colonne, con un'ombra che c'è solo mentre si sposta.
        Box(
            at(0.dp, total - homeW).width(homeW).fillMaxHeight().zIndex(1f)
                .graphicsLayer { shadowElevation = 32f * (1f - kotlin.math.abs(side * 2f - 1f)) }
                .background(Cm.bg).onGloballyPositioned { c -> edge.area = c.boundsInRoot() },
        ) {
            // La home finisce dove finiscono le colonne, 10 dp sopra il fondo (prova di Franz, 05/11 21:54). Sfuma la sua lista e non la
            // colonna: con la master in fondo alla colonna c'è il campo del foglio (app-posizioni-sistema-27-11 gruppo 6).
            Box(Modifier.fillMaxSize().padding(bottom = 10.dp)) {
                val toFloor = remember(edge) { { y: Float? -> edge.floor = y } }
                androidx.compose.runtime.CompositionLocalProvider(LocalSessionSpots provides edge.spots.takeIf { swap != null }, LocalSheetTop provides toFloor) { home() }
            }
        }
    }
}

/**
 * In alto nella corsia della plancia: ⇄ porta la home dall'altro lato, sotto il ripristino delle larghezze. Con la master la home sta
 * a destra sotto il suo foglio e ⇄ non c'è (`onHomeSide` null, app-posizioni-sistema-27-11 gruppo 6, come Desk.svelte).
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.HomeSideButtons(homeRight: Boolean, onHomeSide: (() -> Unit)?, onReset: (() -> Unit)? = null) {
    if (onHomeSide != null) Box(
        Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(28.dp).clip(CircleShape).background(Cm.surface)
            .handCursor().clickable(onClickLabel = stringResource(if (homeRight) R.string.tablet_home_left else R.string.tablet_home_right), onClick = onHomeSide).handCursor(),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.SwapHoriz, stringResource(if (homeRight) R.string.tablet_home_left else R.string.tablet_home_right), tint = Cm.text2, modifier = Modifier.size(18.dp)) }
    if (onReset != null) Box(
        Modifier.align(Alignment.TopCenter).padding(top = if (onHomeSide != null) 46.dp else 10.dp).size(28.dp).clip(CircleShape).background(Cm.surface)
            .handCursor().clickable(onClickLabel = stringResource(R.string.tablet_reset_widths), onClick = onReset),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.ViewColumn, stringResource(R.string.tablet_reset_widths), tint = Cm.text2, modifier = Modifier.size(18.dp)) }
}

/** La larghezza della corsia, e del filo: dalla colonna alla scheda della home, i due margini da 13 e la corsia. */
internal const val CORSIA_DP = 28
private const val FILO_DP = 13 + CORSIA_DP + 13

/** Le schede della home viste dalla corsia: dove stanno, l'area della home che le mostra e cosa fare al tocco. */
internal class EdgeSpots {
    val spots = androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>()
    var area by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)
    var swap by mutableStateOf<SwapPills?>(null)
    /** Dove comincia il foglio della master sopra la home, in px dalla radice: le schede sotto non hanno segno (gruppo 6). */
    var floor by mutableStateOf<Float?>(null)
}

/**
 * La corsia fra le colonne e la home della plancia (app-tablet-barre-bordi-05-11): 28 dp con la linea a metà; il + e il filo di ogni
 * sessione all'altezza della sua scheda, il filo lungo dalla colonna alla scheda. Il bordo della master da trascinare è uscito con le
 * posizioni di prima (app-posizioni-sistema-27-11 gruppo 6).
 */
@Composable
internal fun Corsia(edge: EdgeSpots?, modifier: Modifier = Modifier, top: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null) {
    var me by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(modifier.width(CORSIA_DP.dp).fillMaxHeight().onGloballyPositioned { c -> me = c.boundsInRoot() }.testTag("corsia")) {
        Box(Modifier.align(Alignment.Center).width(1.dp).fillMaxHeight().background(Cm.line))
        top?.invoke(this)
        val m = me; val a = edge?.area; val swap = edge?.swap
        if (edge != null && m != null && a != null && swap != null) edge.spots.forEach { (name, r) ->
            // A metà della riga, anche aperta (prova 165 di Franz, 05/11 21:45: col massimo di 44 dp dall'alto il + stava alto).
            val y = r.top + r.height / 2f
            // Le schede coperte dal foglio della master non hanno segno (app-posizioni-sistema-27-11 gruppo 6).
            val bottom = edge.floor?.let { f -> minOf(a.bottom, f) } ?: a.bottom
            if (y > a.top + with(density) { 20.dp.toPx() } && y < bottom - with(density) { 20.dp.toPx() }) {
                val yDp = with(density) { (y - m.top).toDp() }
                if (name in swap.shown) CloseLink(name, swap, Modifier.align(Alignment.TopCenter).offset(y = yDp - 15.dp))
                else SwapPill(name, swap, Modifier.align(Alignment.TopCenter).offset(y = yDp - 15.dp))
            }
        }
    }
}

/**
 * Le colonne a scatti. Larghezze in dodicesimi dello spazio; un bordo trascinato si vede muovere sotto il dito e al rilascio
 * scatta alla parte intera più vicina (mai sotto i due dodicesimi). Una testata trascinata porta con sé la sua colonna, in
 * primo piano; lasciata sopra un'altra, le due si scambiano.
 */
@Composable
private fun Columns(
    columns: List<String>, shares: List<Int>, onSwap: (Int, Int) -> Unit, onShares: (List<Int>) -> Unit, homeRight: Boolean,
    column: @Composable (name: String, drag: Modifier) -> Unit,
    strip: (@Composable (name: String, onOpen: () -> Unit) -> Unit)? = null,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Le colonne dalla usata più di recente (app-colonne-strette-05-11): una nuova entra in testa, un tocco la porta in testa.
    val recent = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    androidx.compose.runtime.LaunchedEffect(columns) { columns.filter { it !in recent }.reversed().forEach { recent.add(0, it) }; recent.retainAll(columns) }
    fun touch(name: String) { if (recent.firstOrNull() != name) { val next = Tablet.Strips.touch(recent, name); recent.clear(); recent.addAll(next) } }
    // app-filma-28-12: la colonna col filmato da rileggere si vede intera, non a striscia.
    val film = LocalFilmati.current?.waiting
    androidx.compose.runtime.LaunchedEffect(film, columns) { if (film != null && film in columns) touch(film) }
    val off = animationsOff()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Il margine delle card della home (13) dai due lati: la linea della corsia sta a metà (app-gutter-centrato-04-11), e con la
    // master di lato la corsia c'è anche dall'altra parte (app-tablet-barre-bordi-05-11).
    val (padStart, padEnd) = 13.dp to 13.dp
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(start = padStart, end = padEnd, top = 10.dp, bottom = 10.dp)) {
        val gapPx = with(density) { 12.dp.toPx() }
        val widthPx = constraints.maxWidth.toFloat() - gapPx * (columns.size - 1)
        val unit = widthPx / Tablet.Shares.TOTAL
        // Sotto la larghezza leggibile le colonne in più sono strisce: larghezze fisse, niente bordi né scambi da trascinare.
        val strips = if (strip == null) emptySet() else Tablet.Strips.of(columns, widthPx / density.density, recent)
        val stripMode = strips.isNotEmpty()
        val stripWidths = if (stripMode) Tablet.Strips.widths(columns, shares, widthPx / density.density, strips).map { it * density.density } else null
        var border by remember { mutableStateOf(-1) }
        var borderPx by remember { mutableStateOf(0f) }
        var dragged by remember { mutableStateOf<String?>(null) }
        var draggedPx by remember { mutableStateOf(0f) }
        // Le larghezze di adesso: col bordo trascinato già a scatti, con la stessa regola del rilascio (la colonna che cresce
        // prende da tutte le altre).
        val live = stripWidths ?: (if (border >= 0) Tablet.Shares.drag(shares, border, Tablet.Shares.parts(borderPx, widthPx)) else shares).map { it * unit }
        val lefts = live.runningFold(0f) { x, w -> x + w + gapPx }
        // La colonna sotto il centro di quella trascinata: lì cadrebbe, e intanto scivola già nel posto lasciato libero
        // (Franz, 04/10 22:15: lo scambio era «spartano»).
        val from = columns.indexOf(dragged)
        val over = if (from < 0) -1 else lefts.dropLast(1).indexOfLast { it <= lefts[from] + live[from] / 2 + draggedPx }.coerceIn(0, columns.size - 1)
        val overNow by androidx.compose.runtime.rememberUpdatedState(over)
        val leftsNow by androidx.compose.runtime.rememberUpdatedState(lefts)
        // Dove va ogni colonna: già il risultato dello scambio, con le larghezze che lo scambio porta con sé (Franz, 09/10
        // 15:46: al rilascio le colonne si ricollocavano a scatti, perché l'anteprima dava alla colonna scavalcata la larghezza
        // del posto e non la sua).
        val (order, orderShares) = if (stripMode) columns to shares else Tablet.preview(columns, shares, from, over)
        val liveP = if (border >= 0 || stripMode) live else orderShares.map { it * unit }
        val leftsP = liveP.runningFold(0f) { x, w -> x + w + gapPx }
        val spec: androidx.compose.animation.core.AnimationSpec<Float> =
            if (off) androidx.compose.animation.core.snap() else Fx.land()
        columns.forEachIndexed { i, name ->
            androidx.compose.runtime.key(name) {
                val slot = order.indexOf(name).takeIf { it >= 0 } ?: i
                val dragging = name == dragged
                val resizing = border >= 0
                // Posizione e larghezza scivolano verso il loro posto: dopo uno scambio, al rilascio di un bordo (che scatta al
                // dodicesimo), quando una colonna arriva o se ne va. Sotto il dito invece seguono senza ritardo.
                val x = remember { androidx.compose.animation.core.Animatable(leftsP[slot]) }
                val w = remember { androidx.compose.animation.core.Animatable(liveP[slot]) }
                androidx.compose.runtime.LaunchedEffect(leftsP[slot], liveP[slot], dragging, resizing) {
                    when {
                        dragging -> w.snapTo(liveP[slot])
                        resizing -> { x.snapTo(leftsP[slot]); w.snapTo(liveP[slot]) }
                        else -> { launch { x.animateTo(leftsP[slot], spec) }; w.animateTo(liveP[slot], spec) }
                    }
                }
                // Presa per la testata la colonna si alza un poco; una colonna nuova entra sfumando.
                val lift by androidx.compose.animation.core.animateFloatAsState(if (dragging) 1f else 0f, if (off) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow), label = "lift")
                val appear = remember { androidx.compose.animation.core.Animatable(if (off) 1f else 0f) }
                androidx.compose.runtime.LaunchedEffect(Unit) { appear.animateTo(1f, androidx.compose.animation.core.tween(220)) }
                val drag = if (stripMode) Modifier else Modifier.grabCursor().pointerInput(name, columns) {
                    detectDragGestures(
                        onDragStart = { dragged = name; draggedPx = 0f },
                        onDragEnd = {
                            val target = overNow
                            dragged = null; draggedPx = 0f
                            if (target >= 0 && target != i) onSwap(i, target)
                        },
                        onDragCancel = { dragged = null; draggedPx = 0f },
                    ) { change, amount ->
                        change.consume(); draggedPx += amount.x
                        scope.launch { x.snapTo(leftsNow[i] + draggedPx) }
                    }
                }
                Box(
                    Modifier.offset { androidx.compose.ui.unit.IntOffset(x.value.roundToInt(), 0) }
                        .width(with(density) { w.value.toDp() }).fillMaxHeight()
                        .zIndex(if (dragging) 2f else if (lift > 0f) 1f else 0f)
                        .graphicsLayer {
                            // Una colonna nuova entra solo sfumando: niente scala che riparte dopo il volo (app-sessione-apertura-06-11).
                            val s = 1f + 0.025f * lift
                            scaleX = s; scaleY = s
                            shadowElevation = 28f * lift
                            alpha = appear.value
                        }
                        // Il pannello della sessione è una scheda come quelle della home: il loro grigio e il loro bordo.
                        .clip(V3.Shape).background(V3.S1)
                        .border(1.dp, if (dragging) Cm.actionIcon.copy(alpha = 0.55f) else Cm.line, V3.Shape)
                        .pointerInput(name) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                touch(name)
                            }
                        },
                ) { if (name in strips) strip!!(name) { touch(name) } else androidx.compose.runtime.CompositionLocalProvider(LocalPageBg provides V3.S1) { column(name, drag) } }
            }
        }
        columns.indices.forEach { i ->
            // Il bordo dopo la colonna: si trascina, e al rilascio scatta al dodicesimo più vicino.
            if (i < columns.size - 1 && !stripMode) Box(
                Modifier.offset { androidx.compose.ui.unit.IntOffset((lefts[i] + live[i]).roundToInt(), 0) }
                    .width(with(density) { gapPx.toDp() }).fillMaxHeight().resizeCursor()
                    .pointerInput(columns, shares) {
                        detectHorizontalDragGestures(
                            onDragStart = { border = i; borderPx = 0f },
                            onDragEnd = { onShares(Tablet.Shares.drag(shares, i, Tablet.Shares.parts(borderPx, widthPx))); border = -1; borderPx = 0f },
                            onDragCancel = { border = -1; borderPx = 0f },
                        ) { change, amount -> change.consume(); borderPx += amount }
                    },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.width(4.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(if (border == i) Cm.actionIcon else Cm.line)) }
        }
    }
}

/**
 * Le bozze del campo, una per sessione e domanda come la `rememberSaveable` della scheda, tenute sopra l'interruttore dei
 * 840 dp: la scheda del telefono e quella della plancia stanno in punti diversi della composizione, e la bozza si perdeva
 * quando la finestra cambiava larghezza (standard della master, 04/10).
 */
class DraftStore(initial: Map<String, String> = emptyMap(), initialQuotes: Map<String, List<Pair<String, Long?>>> = emptyMap()) {
    // Uno stato per bozza, non una mappa osservata tutta insieme (Franz, 05/10 10:21: «la digitazione è molto rallentata»):
    // con la mappa ogni lettera ricomponeva tutte le colonne e le pagine che leggevano una bozza qualsiasi.
    private val states = HashMap<String, androidx.compose.runtime.MutableState<String>>().apply {
        initial.forEach { (k, v) -> put(k, androidx.compose.runtime.mutableStateOf(v)) }
    }

    fun state(s: Session): androidx.compose.runtime.MutableState<String> =
        states.getOrPut(s.id + "/" + s.question?.id.orEmpty()) { androidx.compose.runtime.mutableStateOf("") }

    // app-citazione-sparisce-04-12 (Franz 04/12 12:40, «se non invio in tempo la citazione scompare»): le citazioni sopra il campo stanno
    // nella bozza della sessione come il testo, non nella scheda, che le perdeva quando si rifaceva.
    private val quotes = HashMap<String, QuoteDraft>().apply { initialQuotes.forEach { (k, v) -> put(k, QuoteDraft.of(v)) } }

    fun quotes(s: Session): QuoteDraft = quotes.getOrPut(s.id) { QuoteDraft() }

    companion object {
        // Le citazioni hanno la chiave con un prefisso che un id di sessione non ha, e il valore a pezzi: testo, ora, testo, ora.
        private const val Q = "\u0000q:"
        private const val SEP = "\u0001"
        val Saver = androidx.compose.runtime.saveable.Saver<DraftStore, ArrayList<String>>(
            save = { st ->
                ArrayList(
                    st.states.filterValues { it.value.isNotEmpty() }.flatMap { listOf(it.key, it.value.value) } +
                        st.quotes.filterValues { it.items.isNotEmpty() }.flatMap { (k, d) -> listOf(Q + k, d.saved().joinToString(SEP) { (t, a) -> t + SEP + (a?.toString() ?: "") }) },
                )
            },
            restore = { l ->
                val pairs = l.chunked(2).filter { it.size == 2 }
                DraftStore(
                    pairs.filterNot { it[0].startsWith(Q) }.associate { it[0] to it[1] },
                    pairs.filter { it[0].startsWith(Q) }.associate { p -> p[0].removePrefix(Q) to p[1].split(SEP).chunked(2).filter { it.size == 2 }.map { (t, a) -> t to a.toLongOrNull() } },
                )
            },
        )
    }
}

/**
 * La colonna a striscia (app-colonne-strette-05-11, scelta A): la X in alto, il pallino di stato e il nome in verticale, ruotato;
 * il tocco la riapre e, senza posto, diventa striscia la colonna usata meno di recente.
 */
@Composable
internal fun DeskStrip(s: Session?, name: String, onOpen: () -> Unit, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Cm.bg).handCursor().clickable(onClickLabel = stringResource(R.string.strip_open, name), onClick = onOpen)
            .padding(vertical = 8.dp).testTag("striscia-$name"),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(onClick = onClose, modifier = Modifier.size(32.dp).handCursor()) {
            Icon(Icons.Rounded.Close, stringResource(R.string.tablet_close_column, name), tint = Cm.text2, modifier = Modifier.size(18.dp))
        }
        s?.let { SessionBadge(it, 22.dp) }
        Text(name, style = MaterialTheme.typography.titleSmall, color = Cm.text, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f, fill = false).sideways())
    }
}

/** Il testo ruotato di un quarto di giro, dal basso in alto: misurato sulla lunghezza della striscia, occupa la sua altezza. */
private fun Modifier.sideways(): Modifier = this.layout { m, c ->
    val p = m.measure(androidx.compose.ui.unit.Constraints(maxWidth = c.maxHeight))
    layout(p.height, p.width) { p.placeWithLayer(-(p.width - p.height) / 2, (p.width - p.height) / 2) { rotationZ = -90f } }
}

/** Il segno accanto a ogni sessione della home sul tablet: le sessioni già in colonna e cosa fare al tocco. */
data class SwapPills(val shown: List<String>, val onAdd: (String) -> Unit, val onClose: (String) -> Unit)

/** Il filo bianco di una sessione già in colonna è il suo meno: il tocco la chiude (app-scheda-sostituisce-04-11, come la PWA). */
@Composable
private fun CloseLink(name: String, swap: SwapPills, modifier: Modifier) {
    // Il tocco (e il suo alone) nel tondo da 30; il filo fuori dal ritaglio, lungo dalla colonna alla scheda.
    Box(modifier.size(30.dp).testTag("filo-$name"), contentAlignment = Alignment.Center) {
        Box(Modifier.requiredWidth(FILO_DP.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(Cm.text.copy(alpha = 0.8f)))
        Box(Modifier.matchParentSize().clip(RoundedCornerShape(15.dp)).handCursor().clickable(onClickLabel = stringResource(R.string.swap_close, name)) { swap.onClose(name) })
    }
}

/** + apre accanto; tenue, come nella PWA. Sostituire è il tocco sulla scheda. */
@Composable
private fun SwapPill(name: String, swap: SwapPills, modifier: Modifier) {
    Column(modifier.width(28.dp).clip(RoundedCornerShape(14.dp)).background(Cm.surface).border(1.dp, Cm.line, RoundedCornerShape(14.dp)).graphicsLayer { alpha = 0.75f }.testTag("pillola-$name")) {
        Box(Modifier.fillMaxWidth().height(30.dp).handCursor().clickable(onClickLabel = stringResource(R.string.swap_add, name)) { swap.onAdd(name) }, contentAlignment = Alignment.Center) {
            Text("+", style = V3.Name.copy(fontSize = 20.sp, color = Cm.text))
        }
    }
}


/**
 * Il tablet prima del primo stato (app-avvio-senza-salto-04-11, come lo scheletro della web): mai la pagina del telefono né la
 * plancia mezza vuota, ma la forma che sta per arrivare, dalle colonne viste l'ultima volta (lette subito): senza colonne la
 * plancia con le sue colonne grigie, con le colonne una colonna grigia per sessione e la home a destra. app-posizioni-sistema-27-11
 * gruppo 6: in fondo a destra la riga del foglio della master, larga quanto la colonna della home.
 */
@Composable
internal fun TabletBoot(seenCols: Int, widthDp: Int, master: Boolean) {
    val shape = V3.Shape
    val homeW = Tablet.homeDp(widthDp).dp
    Box(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("avvio-scheletro")) {
        Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (seenCols == 0) {
                // app-colonne-master-aperta-02-12: sulla plancia la master è l'ultima colonna (Plancia.withMaster), come quella vera.
                val plancia = it.pixelbox.cmwatch.rules.Plancia
                val n = if (master) plancia.withMaster(widthDp.toFloat(), plancia.MAX) else plancia.count(widthDp.toFloat(), null).coerceAtLeast(1)
                repeat(n) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(shape).background(V3.S1)) { BootRows() }
                }
                if (master) Box(Modifier.weight(1f).fillMaxHeight().clip(shape).background(V3.S2))
            } else {
                // Con la master la home sta a destra, sotto il suo foglio; senza, a sinistra come la preferenza di partenza.
                val home: @Composable () -> Unit = { Box(Modifier.width(homeW - 12.dp).fillMaxHeight().clip(shape).background(V3.S1)) { BootRows() } }
                if (!master) home()
                repeat(seenCols) { Box(Modifier.weight(1f).fillMaxHeight().clip(shape).background(V3.S1).border(1.dp, Cm.line, shape)) }
                if (master) home()
            }
        }
        if (master && seenCols > 0) Box(
            Modifier.align(Alignment.BottomEnd).width(homeW).height(it.pixelbox.cmwatch.rules.MasterSheet.ROW_DP.dp)
                .clip(RoundedCornerShape(topStart = V3.Corner, topEnd = V3.Corner)).background(V3.S2),
        )
    }
}

/** Le righe grigie di una colonna dello scheletro. */
@Composable
private fun BootRows() {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.width(120.dp).height(14.dp).clip(RoundedCornerShape(7.dp)).background(V3.S3))
        repeat(4) { i -> Box(Modifier.fillMaxWidth(if (i % 2 == 0) 0.85f else 0.6f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(V3.S2)) }
    }
}
