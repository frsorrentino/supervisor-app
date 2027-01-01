package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.foundation.border
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.TextUnit
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.AgendaPage
import it.pixelbox.cmwatch.contract.AgendaRow
import it.pixelbox.cmwatch.contract.Commitment
import it.pixelbox.cmwatch.contract.DonePage
import it.pixelbox.cmwatch.contract.Event
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.DayArticle
import it.pixelbox.cmwatch.rules.Lavori
import it.pixelbox.cmwatch.rules.RecapActions
import it.pixelbox.cmwatch.rules.RecapAgenda
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Le due metà del cruscotto del tablet: sinistra Per te e Stanotte, destra In corso e Fatto. DAYS (app-lavori-insieme-28-12): solo i giorni prima di oggi, dentro la vista d'insieme. */
enum class LavoriPart { ALL, LEFT, RIGHT, DAYS }

enum class LavoriHeader { BAR, NONE, DESK }

/** La vista di «In corso» (mockup 22/10 21:16): l'elenco per chi deve muoversi, o il tempo dei sette giorni. */
enum class LavoriView { LIST, TIME }

/**
 * La pagina unica «Lavori» (mockup approvato da Franz il 22/10, `docs/mockup/2026-10-22-lavori/`): al posto di Registro,
 * Recap e della sezione Impegni della home. Quattro blocchi per domanda: Per te (ognuno col suo tasto), In corso (un
 * compito per riga con la barra dei sette giorni), Stanotte (la coda, solo qui), Fatto (per giorno, con la prova). La
 * quota resta in «Utilizzo e limiti». Un solo bottone pieno: «Approva» (o «Aggiungi» quando non c'è un ok da dare).
 */
@Composable
fun LavoriScreen(
    state: State, agenda: AgendaPage?, events: List<Event>, now: Long,
    onBack: () -> Unit, onApprove: (task: String, note: String, choice: String?) -> Unit, onAgendaEdit: (RecapAgenda.Edit) -> Unit,
    onStart: (RecapActions.Action) -> Unit, onDoneForPerson: (Commitment) -> Unit,
    onAddNight: () -> Unit, onRemoveNight: (String) -> Unit, onNight: () -> Unit, onSession: (String) -> Unit,
    /** app-riall-3-doppioni-16-11: con la lista unica la voce di un ok si apre in «Ti aspetta»; null senza. */
    onWait: ((String) -> Unit)? = null,
    /** BAR = ← e titolo; NONE = la testata la dà la shell del telefono; DESK = nel cruscotto del tablet, il titolo come le sezioni. */
    header: LavoriHeader = LavoriHeader.BAR, part: LavoriPart = LavoriPart.ALL,
    today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault(),
    /** Contratto 1.77: le pagine dell'op `done` già caricate, per data; con almeno una il blocco Fatto non guarda più gli eventi. `onLoadDay` carica un giorno richiuso. */
    donePages: Map<String, DonePage> = emptyMap(), onLoadDay: (String) -> Unit = {},
    /** Solo per i provini: le pieghe già aperte (`outside`, `claude`, `day:<data>`). */
    startOpen: Set<String> = emptySet(),
    /** La vista di «In corso» all'apertura; dal vivo vale l'ultima scelta (preferenze `lavori`), per i provini questa. */
    startView: LavoriView? = null,
    /** Contratto 1.96: le cifre dell'op `kpi`; 8 in cima a «In corso», 9 in fondo a «Fatto» (compito app-kpi-dati-relay-25-10). */
    kpi: it.pixelbox.cmwatch.contract.KpiData? = null,
) {
    val fy = remember(state, agenda, now, today) { Lavori.forYou(state, agenda, now, today) }
    val ip = remember(state, agenda, now, zone, today) { Lavori.inProgress(state, agenda, now, zone, today) }
    val days = part == LavoriPart.DAYS
    val dn = remember(events, donePages, zone, today, days) { (if (donePages.isNotEmpty()) Lavori.doneFromPages(donePages, zone) else Lavori.done(events, zone, today)).filter { !days || it.date != today } }
    var open by rememberSaveable { mutableStateOf(startOpen) }
    fun toggle(k: String) { open = if (k in open) open - k else open + k }
    // Ieri si apre da solo, appena la sua pagina o il suo conto arrivano: richiuso a mano resta chiuso.
    var began by rememberSaveable { mutableStateOf(false) }
    val yesterday = if (days) dn.firstOrNull { it.date == today.minusDays(1) } else null
    androidx.compose.runtime.LaunchedEffect(yesterday != null) {
        if (yesterday == null || began) return@LaunchedEffect
        began = true
        open = open + "day:${yesterday.date}"
        if (yesterday.rows.isEmpty() && yesterday.n > 0) onLoadDay(yesterday.date.toString())
    }
    val left = part != LavoriPart.RIGHT && !days
    val right = part != LavoriPart.LEFT
    val oldRelay = state.commitments == null
    val hasOk = fy.ok.any { it.approval != null }
    // Elenco | Tempo: la scelta resta (preferenze «lavori»); nei provini non c'è un contesto vero, si legge con cautela.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { runCatching { ctx.getSharedPreferences("lavori", android.content.Context.MODE_PRIVATE) }.getOrNull() }
    var timeView by rememberSaveable { mutableStateOf(startView?.let { it == LavoriView.TIME } ?: runCatching { prefs?.getBoolean("time", false) }.getOrNull() ?: false) }

    LazyColumn(Modifier.fillMaxSize().background(Cm.bg), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 28.dp)) {
        item("head") {
            if (header == LavoriHeader.BAR) Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), tint = Cm.text) }
                Text(stringResource(R.string.lavori_title), style = MaterialTheme.typography.titleLarge, color = Cm.text)
                Text(stringResource(R.string.lavori_for_you_n, fy.ok.size), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
            } else if (header == LavoriHeader.DESK) DeskSectionTitle(stringResource(R.string.lavori_title))
        }
        if (left) {
            // ---- Per te ----
            // Franz 24/10 19:46 (B1): in alto solo quello che blocca adesso, gli ok; il resto in «Più tardi», chiuso.
            item("sec-foryou") { HomeSection(stringResource(R.string.lavori_foryou) + " · " + fy.ok.size, null, true) {} }
            item("expl-foryou") { Expl(stringResource(R.string.lavori_foryou_expl)) }
            if (fy.total == 0) item("foryou-empty") { Expl(stringResource(R.string.lavori_nothing), Cm.text) }
            if (fy.ok.isNotEmpty()) {
                item("grp-ok") { GroupHeader(stringResource(R.string.lavori_ok) + " · " + fy.ok.size, Cm.primary) }
                fy.ok.forEachIndexed { i, r ->
                    // Con la lista unica (app-riall-3-doppioni-16-11) l'ok si dà dalla voce, in «Per te»: qui «aspetta il tuo ok ›» porta lì.
                    val wid = r.approval?.wid?.takeIf { onWait != null }
                    item("fy-ok-$i-${r.approval?.task ?: r.commitment?.task}") {
                        if (wid != null) ForYouCard(r, zone, stringResource(R.string.lavori_to_voce), filled = false, onTap = { onWait?.invoke(wid) }) { _, _ -> }
                        else ForYouCard(r, zone, stringResource(R.string.approve).takeIf { r.approval != null }, filled = true) { note, choice -> r.approval?.let { a -> onApprove(a.task, note, choice) } }
                    }
                }
            }
            val later = fy.outside.size + fy.claude.size
            if (later > 0) item("fold-later") { Fold(stringResource(R.string.lavori_later, later), "later" in open) { toggle("later") } }
            if (fy.outside.isNotEmpty() && "later" in open) {
                item("grp-outside") { Box(foldItem()) { GroupHeader(stringResource(R.string.lavori_outside) + " · " + fy.outside.size, Cm.waiting) } }
                val shown = if ("outside" in open) fy.outside else fy.outside.take(2)
                shown.forEachIndexed { i, r ->
                    item("fy-out-$i-${r.agenda?.key ?: r.commitment?.task ?: r.title}") { Box(foldItem()) {
                        ForYouCard(r, zone, stringResource(R.string.agenda_done), filled = false) { _, _ ->
                            r.agenda?.let { onAgendaEdit(RecapAgenda.Edit(RecapAgenda.Item.DONE, it)) }
                            r.commitment?.let(onDoneForPerson)
                        }
                    } }
                }
                if (fy.outside.size > 2) item("fold-outside") { Box(foldItem()) { Fold(if ("outside" in open) stringResource(R.string.lavori_less) else stringResource(R.string.lavori_more, fy.outside.size - 2), "outside" in open) { toggle("outside") } } }
            }
            if (fy.claude.isNotEmpty() && "later" in open) {
                item("grp-claude") { Box(foldItem()) { GroupHeader(stringResource(R.string.lavori_claude) + " · " + fy.claude.size, Cm.busy) } }
                val shown = if ("claude" in open) fy.claude else fy.claude.take(2)
                shown.forEachIndexed { i, r ->
                    item("fy-cl-$i-${r.agenda?.key ?: r.title}") { Box(foldItem()) { ForYouCard(r, zone, stringResource(R.string.lavori_start), filled = false) { _, _ -> r.agenda?.let { onStart(RecapAgenda.doIt(it)) } } } }
                }
                if (fy.claude.size > 2) item("fold-claude") { Box(foldItem()) { Fold(if ("claude" in open) stringResource(R.string.lavori_less) else stringResource(R.string.lavori_more, fy.claude.size - 2), "claude" in open) { toggle("claude") } } }
            }
        }
        if (right && !days) {
            // ---- In corso: tre gruppi per chi deve muoversi (mockup della master approvato il 22/10 alle 21:16) ----
            item("sec-progress") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { HomeSection(stringResource(R.string.lavori_progress) + " · " + ip.total, null, true) {} }
                    ViewSwitch(timeView) { v -> timeView = v; runCatching { prefs?.edit()?.putBoolean("time", v)?.apply() } }
                }
            }
            // Proposta 8: quattro cifre e, per compito, l'età e i tentativi già spesi.
            kpi?.tasks?.let { t -> item("kpi-8") { Box(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) { Kpi8(t) } } }
            if (oldRelay) item("progress-old") { Expl(stringResource(R.string.lavori_old_relay), Cm.text) }
            else if (ip.total == 0) item("progress-empty") { Expl(stringResource(R.string.lavori_nothing_progress), Cm.text) }
            val groups = listOf(
                Triple(ip.working, R.string.lavori_working, Cm.busy), Triple(ip.you, R.string.lavori_waits_you, Cm.waiting), Triple(ip.others, R.string.lavori_others, Cm.text2),
            )
            if (!timeView) groups.forEach { (lines, label, tone) ->
                if (lines.isEmpty()) return@forEach
                item("grp-$label") { GroupHeader(stringResource(label) + " · " + lines.sumOf { it.n }, tone) }
                lines.forEachIndexed { i, l -> item("ln-$label-$i-${lineKey(l)}") { WorkLine(l, today, zone) } }
            } else {
                if (ip.working.isNotEmpty() || ip.you.isNotEmpty()) item("axis") { AxisRow(ip.axis, labelWidth = GANTT_LABEL) }
                groups.forEach { (lines, label, tone) ->
                    if (lines.isEmpty()) return@forEach
                    item("tgrp-$label") { GroupHeader(stringResource(label) + " · " + lines.sumOf { it.n }, tone) }
                    lines.forEachIndexed { i, l -> item("tl-$label-$i-${lineKey(l)}") { GanttRow(l, ip.axis) } }
                }
                if (ip.total > 0) item("time-key") { Text(stringResource(R.string.lavori_time_key), style = MonoSmall.copy(fontSize = 11.sp), modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 8.dp)) }
            }
        }
        if (left) {
            // ---- Stanotte ----
            item("sec-tonight") { HomeSection(stringResource(R.string.lavori_tonight), null, true) {} }
            item("expl-tonight") { Expl(stringResource(R.string.lavori_tonight_expl)) }
            item("tonight") { Box(Modifier.padding(horizontal = 4.dp)) { Tonight(state, onAddNight, onRemoveNight) } }
            state.night.report?.let { r ->
                item("last-night") {
                    val d = runCatching { LocalDate.parse(r.date) }.getOrNull()
                    Fold(DayArticle.elide(stringResource(R.string.lavori_last_night, d?.let { dayMonth(it) } ?: r.date)), null, onNight)
                }
            }
        }
        if (right) {
            // ---- Fatto ----
            if (!days) item("sec-done") { HomeSection(stringResource(R.string.lavori_done), null, true) {} }
            if (!days) item("expl-done") { Expl(stringResource(R.string.lavori_done_expl)) }
            if (dn.isEmpty()) item("done-empty") { Expl(stringResource(R.string.lavori_done_empty), Cm.text) }
            dn.forEach { day ->
                val key = "day:${day.date}"
                val isToday = day.date == today
                val shown = isToday || key in open
                item("dh-${day.date}") {
                    val label = when {
                        isToday -> stringResource(R.string.lavori_today, dayMonth(day.date), day.n)
                        day.date == today.minusDays(1) -> stringResource(R.string.lavori_yesterday, dayMonth(day.date), day.n)
                        else -> stringResource(R.string.lavori_day, weekdayDayMonth(day.date), day.n)
                    } + (if (day.superseded > 0) " · " + stringResource(R.string.lavori_superseded_n, day.superseded) else "")
                    // Un giorno richiuso con il solo conteggio (1.77) si carica al tocco con `done` di quel giorno.
                    DayHeader(label, shown, if (isToday) null else ({ toggle(key); if (day.rows.isEmpty() && day.n > 0) onLoadDay(day.date.toString()) }))
                }
                if (shown) day.rows.forEach { d -> item("dn-${day.date}-${d.task}") { Box(foldItem()) { DoneRow(d, zone, onSession) } } }
            }
            // Proposta 9: i controlli verdi e rossi della settimana.
            kpi?.checksWeek?.takeIf { it.isNotEmpty() && !days }?.let { d -> item("kpi-9") { Box(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) { Kpi9(d) } } }
            if (!days) item("quota-note") { Expl(stringResource(R.string.lavori_quota_note), Cm.briefGoodInk, top = 14.dp) }
        }
        if (!hasOk && left && !right) item("end") { Spacer(Modifier.height(1.dp)) }
    }
}

/** La riga che spiega il blocco, con parole semplici. */
@Composable
private fun Expl(text: String, color: Color = Cm.text2, top: androidx.compose.ui.unit.Dp = 0.dp) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color, modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = top, bottom = 8.dp))

/** Una riga richiusa: «Altre N», «Altri N in pausa», «La notte del …»; `open` null = un rimando, non una piega. */
@Composable
private fun Fold(text: String, open: Boolean?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).handCursor().clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, modifier = Modifier.weight(1f))
        if (open == null) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Cm.actionIcon, modifier = Modifier.size(20.dp))
        else TurnArrow(open, Cm.actionIcon, Modifier.size(20.dp))
    }
}

/** Una riga di «Per te»: il segno (ok, agenda, pausa), il titolo, chi e quando, e il suo tasto. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun ForYouCard(
    r: Lavori.ForYou, zone: ZoneId, button: String?, filled: Boolean,
    /** app-riall-3-doppioni-16-11: con la lista unica il tasto apre la voce, senza opzioni né finestra. */
    onTap: (() -> Unit)? = null, onClick: (note: String, choice: String?) -> Unit,
) {
    var ask by rememberSaveable(r.title) { mutableStateOf(false) }
    var choice by rememberSaveable(r.title) { mutableStateOf<String?>(null) }
    val a = r.approval; val who = r.who; val at = r.at; val ag = r.agenda; val cm = r.commitment
    val sub = when (r.kind) {
        Lavori.Kind.OK -> when {
            who != null && at != null -> stringResource(R.string.lavori_asks, who, hhmm(at, zone))
            who != null -> stringResource(R.string.lavori_asks_who, who)
            else -> stringResource(R.string.lavori_waits_ok)
        }
        Lavori.Kind.OUTSIDE -> if (cm != null) who?.let { stringResource(R.string.lavori_unblocks, it) }
            else listOfNotNull(who, ag?.scope?.takeIf { it.isNotBlank() }).joinToString(" · ").ifBlank { null }
        Lavori.Kind.CLAUDE -> listOfNotNull(who, ag?.scope?.takeIf { it.isNotBlank() }).joinToString(" · ").ifBlank { null }
    }
    // Contratto 1.81: un tasto per opzione quando l'ok chiede una scelta; la domanda intera a tutta larghezza e i tasti interi
    // sotto, che vanno a capo fra loro, come nella home (Franz 24/10 18:35, regola di e8afbe1c).
    val opts = if (onTap != null) emptyList() else a?.let { x -> it.pixelbox.cmwatch.rules.Approvals.choices(x) }.orEmpty()
    Column(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(Cm.surfaceLow).padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
    // Una scelta con la sua richiesta è la sua scheda compatta, con le immagini delle opzioni (app-scheda-scelta-12-11).
    choiceCardOf(a)?.let { w -> SceltaCompatte(listOf(w), flat = true); return@Column }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            ag != null -> AgendaMark(ag.scope)
            cm?.paused != null -> Icon(Icons.Rounded.Pause, null, tint = Cm.text2, modifier = Modifier.size(22.dp))
            else -> Icon(Icons.Rounded.Verified, null, tint = Cm.advice, modifier = Modifier.size(22.dp))
        }
        V3Split(Modifier.weight(1f), text = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(r.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text)
                sub?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Cm.text2) }
            }
        }) {
            if (opts.isEmpty() && button != null) {
                val click = onTap ?: { if (a != null) ask = true else onClick("", null) }
                if (filled) Button(onClick = click, colors = ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary)) { Text(button) }
                else FilledTonalButton(onClick = click) { Text(button) }
            }
        }
    }
    if (opts.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(
        Modifier.padding(start = 34.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { opts.forEach { o -> FilledTonalButton(onClick = { choice = o; ask = true }) { Text(o, maxLines = 1, softWrap = false) } } }
    }
    if (ask && a != null) ApproveDialog(a, choice, onConfirm = { n -> ask = false; onClick(n, choice) }, onDismiss = { ask = false })
}

/** La larghezza dell'etichetta nella vista Tempo (mockup: 120 px su 412). */
private val GANTT_LABEL = 120.dp

/** I sette giorni dell'asse, poi «oggi»; una volta sola in testa alla vista Tempo, dopo lo spazio dell'etichetta. */
@Composable
private fun AxisRow(axis: Lavori.Axis, labelWidth: androidx.compose.ui.unit.Dp = 0.dp) {
    Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (labelWidth > 0.dp) Spacer(Modifier.width(labelWidth))
        Row(Modifier.weight(1f)) {
            axis.days.forEach { (label, _) -> Text(label, style = MonoSmall.copy(fontSize = 11.sp), modifier = Modifier.weight(1f)) }
            Text(stringResource(R.string.lavori_axis_today), style = MonoSmall.copy(fontSize = 11.sp, color = Cm.text))
        }
    }
}

/** Elenco | Tempo nella testata di «In corso», la scelta resta. */
@Composable
private fun ViewSwitch(time: Boolean, onChange: (Boolean) -> Unit) = TwoWaySwitch(time, stringResource(R.string.lavori_view_list), stringResource(R.string.lavori_view_time), onChange = onChange)

/** Una chiave stabile per una riga di «In corso»: il compito, o la chiave dell'agenda. */
private fun lineKey(l: Lavori.Line): String = l.works.first().row?.c?.task ?: l.agenda?.key.orEmpty()

/** «dalle 20:50» oggi, «dal 18/10» prima. */
@Composable
private fun since(at: Long, today: LocalDate, zone: ZoneId): String {
    val d = Instant.ofEpochSecond(at).atZone(zone).toLocalDate()
    return if (d == today) stringResource(R.string.lavori_since_at, hhmm(at, zone)) else DayArticle.elide(stringResource(R.string.lavori_since_on, dayMonth(d)))
}

/**
 * Una riga di «In corso» (mockup 22/10): l'icona del gruppo in un cerchio, il titolo breve su una riga, la riga sotto con la
 * cosa da sapere (per chi aspetta te cosa serve da Franz, per chi lavora sessione e ok, per i fermi su altri il rimando),
 * a destra da quando o fino a quando; «N compiti» per le righe raggruppate. Mai «…»: il titolo breve sta per costruzione,
 * la riga sotto si taglia a due righe.
 */
@Composable
private fun WorkLine(l: Lavori.Line, today: LocalDate, zone: ZoneId) {
    val (icon, tint) = when (l.who) {
        Lavori.Who.WORKING -> Icons.Rounded.PlayArrow to Cm.busy
        // La mano di Ti aspettano (Franz 02/11): tocca a te è la stessa cosa.
        Lavori.Who.YOU -> Icons.Outlined.PanTool to Cm.waiting
        Lavori.Who.OTHERS -> Icons.Rounded.HourglassEmpty to Cm.text2
    }
    val a = l.agenda
    val meta = when (l.who) {
        Lavori.Who.OTHERS -> a?.ref?.takeIf { it.isNotBlank() } ?: a?.detail?.lineSequence()?.firstOrNull { it.isNotBlank() }?.trim()
        Lavori.Who.YOU -> l.reason ?: l.next ?: l.session
        Lavori.Who.WORKING -> listOfNotNull(
            l.session,
            l.reason ?: l.approvedAt?.let { at -> val d = Instant.ofEpochSecond(at).atZone(zone).toLocalDate(); if (d == today) stringResource(R.string.lavori_ok_at, hhmm(at, zone)) else DayArticle.elide(stringResource(R.string.lavori_ok_on, dayMonth(d), hhmm(at, zone))) },
        ).joinToString(" · ").ifBlank { null }
    }
    val right = when (l.who) {
        Lavori.Who.OTHERS -> a?.until?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.let { DayArticle.elide(stringResource(R.string.lavori_until, dayMonth(it))) }
        else -> l.since?.let { since(it, today, zone) }
    }
    Box(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp)).background(Cm.surfaceLow)) {
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(l.short, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
                if (l.n > 1) Tag(stringResource(R.string.lavori_n_tasks, l.n), tint)
            }
            meta?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Clip) }
        }
        right?.let { Text(it, style = MonoSmall.copy(fontSize = 12.5.sp), color = Cm.text2) }
    }
    WorkEdge(l.who == Lavori.Who.WORKING, Modifier.align(Alignment.BottomCenter))
    }
}

/** Una riga della vista Tempo: l'etichetta breve (con «(N)» se raggruppata) e la barra dei sette giorni; una riga dell'agenda lo dice, senza barra. */
@Composable
private fun GanttRow(l: Lavori.Line, axis: Lavori.Axis) {
    Row(Modifier.fillMaxWidth().height(40.dp).padding(start = 6.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (l.n > 1) "${l.short} (${l.n})" else l.short, style = MaterialTheme.typography.bodyMedium, color = Cm.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.width(GANTT_LABEL))
        if (l.bars.isNotEmpty()) Box(Modifier.weight(1f)) { LavoriBar(l.bars, axis.now) }
        else Text(stringResource(R.string.lavori_agenda_no_date), style = MonoSmall.copy(fontSize = 11.sp), modifier = Modifier.weight(1f))
    }
}

/** La barra dei sette giorni: pista, tratti pieni (al lavoro) o tratteggiati (in pausa o in coda), la riga di adesso. */
@Composable
private fun LavoriBar(bars: List<Lavori.Bar>, now: Double) {
    val solid = Cm.busy; val dashed = Cm.text2.copy(alpha = 0.7f); val track = Cm.briefTrack; val line = Cm.text
    Canvas(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).height(16.dp)) {
        val h = 8.dp.toPx(); val y = (size.height - h) / 2; val w = size.width
        drawRoundRect(track, Offset(0f, y), Size(w, h), CornerRadius(h / 2))
        bars.forEach { b ->
            val x0 = (b.from * w).toFloat(); val x1 = (b.to * w).toFloat()
            if (!b.dashed) drawRoundRect(solid, Offset(x0, y), Size(x1 - x0, h), CornerRadius(h / 2))
            else { var x = x0; val step = 6.dp.toPx(); val gap = 4.dp.toPx(); while (x < x1) { drawRoundRect(dashed, Offset(x, y), Size(minOf(step, x1 - x), h), CornerRadius(2.dp.toPx())); x += step + gap } }
        }
        val nx = (now * w).toFloat().coerceIn(1f, w - 1f)
        drawRect(line, Offset(nx - 1f, 0f), Size(2f, size.height))
    }
}

/** L'intestazione di un giorno di «Fatto»; oggi non si richiude. */
@Composable
private fun DayHeader(label: String, open: Boolean, onToggle: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().then(if (onToggle != null) Modifier.clip(RoundedCornerShape(10.dp)).handCursor().clickable(onClick = onToggle) else Modifier).padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label.uppercase(), style = MonoSmall.copy(color = Cm.text2, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold))
        Box(Modifier.weight(1f).height(1.dp).background(Cm.line))
        if (onToggle != null) TurnArrow(open, Cm.actionIcon, Modifier.size(18.dp))
    }
}

/** Un compito chiuso: l'ora, il titolo, la sessione e la prova («controllo verde» finché non c'è la 1.77). */
@Composable
private fun DoneRow(d: Lavori.Done, zone: ZoneId, onSession: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp)).background(Cm.surfaceLow).padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // app-silenzio-assenso-23-11: chiuso per silenzio assenso, l'orologio blu e la sua etichetta; mai il verde dell'ok di Franz.
        if (d.silence != null) Icon(Icons.Rounded.Schedule, stringResource(R.string.silence_label), tint = Cm.busy, modifier = Modifier.size(18.dp).padding(top = 1.dp))
        else when (d.outcome) {
            "failed" -> Icon(Icons.Rounded.Close, null, tint = Cm.gone, modifier = Modifier.size(18.dp).padding(top = 1.dp))
            "cancelled", Lavori.SUPERSEDED -> Icon(Icons.Rounded.Remove, null, tint = Cm.text2, modifier = Modifier.size(18.dp).padding(top = 1.dp))
            else -> Icon(Icons.Rounded.Check, null, tint = Cm.briefGoodInk, modifier = Modifier.size(18.dp).padding(top = 1.dp))
        }
        Text(hhmm(d.at, zone), style = MonoSmall.copy(fontSize = 12.5.sp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // app-play-lettura-ovunque-27-11: titolo e prova, ognuno col ▶ accanto se va oltre una riga.
            LongText(d.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Cm.text)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                d.session?.let { s -> Text(s, style = MaterialTheme.typography.bodySmall, color = Cm.text2, modifier = Modifier.clip(RoundedCornerShape(6.dp)).handCursor().clickable { onSession(s) }) }
                if (d.silence != null) Text(
                    stringResource(R.string.silence_label), style = MaterialTheme.typography.bodySmall, color = Cm.busy, maxLines = 1, softWrap = false,
                    modifier = Modifier.border(1.dp, Cm.busy.copy(alpha = 0.45f), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp).testTag("chiuso-silenzio"),
                )
                val uri = LocalUriHandler.current
                val url = d.url
                // Larga quanto il testo (IntrinsicSize.Max), così il tocco del link resta sul testo come prima.
                LongText(
                    // Senza prova l'esito in parole, mai il comando del controllo (Franz 24/10 18:36).
                    // Un superato (1.115) dice perché è chiuso, anche con una prova: non è verificato.
                    (if (d.session != null) "· " else "") + (if (d.outcome == Lavori.SUPERSEDED) stringResource(R.string.lavori_proof_superseded) else d.proof ?: stringResource(when (d.outcome) { "failed" -> R.string.lavori_proof_failed; "cancelled" -> R.string.lavori_proof_cancelled; else -> R.string.lavori_proof_check })),
                    Modifier.width(IntrinsicSize.Max).then(if (url != null && d.outcome != Lavori.SUPERSEDED) Modifier.clip(RoundedCornerShape(6.dp)).handCursor().clickable { runCatching { uri.openUri(url) } } else Modifier),
                    style = MaterialTheme.typography.bodySmall, color = if (d.proof != null && d.outcome != Lavori.SUPERSEDED) Cm.actionIcon else Cm.text2,
                )
            }
        }
    }
}

private fun hhmm(epoch: Long, zone: ZoneId): String = DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochSecond(epoch).atZone(zone))

@Composable private fun dayMonth(d: LocalDate): String = DateTimeFormatter.ofPattern("dd/MM").format(d)

@Composable private fun weekdayDayMonth(d: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofPattern("EEEE dd/MM", locale).format(d).replaceFirstChar { it.titlecase(locale) }
}

/** Stanotte (dal Registro, 22/10): una riga con «Aggiungi» tonale (il bottone pieno in fondo non c'è più), poi i lavori in coda. */
@Composable
internal fun Tonight(state: State, onAdd: () -> Unit, onRemove: (String) -> Unit) {
    val items = state.night.items
    RegCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RegLabel(stringResource(R.string.reg_tonight))
                Text(
                    if (state.night.queued > 0) pluralStringResource(R.plurals.reg_queued, state.night.queued, state.night.queued) else stringResource(R.string.reg_queue_empty),
                    style = MaterialTheme.typography.bodyLarge, color = Cm.text,
                )
            }
            // Contratto 1.17: senza `items` il relay è precedente e la coda non si tocca dall'app.
            if (items != null) FilledTonalButton(onClick = onAdd) { Text(stringResource(R.string.reg_add)) }
        }
        state.night.running?.let {
            Text(stringResource(R.string.night_running, it), color = Cm.busy, style = MaterialTheme.typography.bodyMedium)
            WorkEdgeLine(color = Cm.busy)
        }
        if (items == null) Text(stringResource(R.string.night_update_pc), color = Cm.text2, style = MaterialTheme.typography.bodyMedium)
        items?.forEach { job ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(job.name, fontWeight = FontWeight.SemiBold, color = Cm.text, style = MaterialTheme.typography.bodyMedium)
                    // app-play-lettura-ovunque-27-11: il testo del lavoro col ▶ accanto se va oltre una riga, prima di «Rimuovi».
                    LongText(job.prompt, style = MaterialTheme.typography.bodySmall, color = Cm.text2)
                    if (job.started != null) Text(stringResource(R.string.night_started), color = Cm.busy, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { onRemove(job.id) }, enabled = job.started == null) { Text(stringResource(R.string.night_remove), color = Cm.actionIcon) }
            }
        }
    }
}

/** Il blocco della coda (dal Registro): fondo basso, angoli ampi, come nel mockup. */
@Composable
internal fun RegCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cm.surfaceLow).smoothSize().then(modifier).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
    )

@Composable
internal fun RegLabel(text: String) = Text(text.uppercase(), style = MonoSmall.copy(color = Cm.briefLabel, letterSpacing = androidx.compose.ui.unit.TextUnit(1.5f, androidx.compose.ui.unit.TextUnitType.Sp)))


