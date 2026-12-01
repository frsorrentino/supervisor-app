package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.MasterHome
import it.pixelbox.cmwatch.rules.PhoneOverview
import it.pixelbox.cmwatch.rules.Summary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/*
 * I due blocchi in cima alla casa della master (design 01/10, approvato alle 23:02): «Per te» e il Quadro compatto.
 */

private val HM = DateTimeFormatter.ofPattern("HH:mm")
private fun hm(epoch: Long) = HM.format(Instant.ofEpochSecond(epoch).atZone(ZoneId.systemDefault()))

/**
 * «Per te»: al massimo tre righe con un tasto tonale ciascuna (il bottone pieno della schermata è Invia della chat);
 * «+N» apre tutte le righe in un foglio (revisione finale 02/10).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ForYouCard(
    all: List<MasterHome.Row>, onAction: (MasterHome.Row) -> Unit, now: Long = 0L,
    /** La domanda aperta di una sessione, per le opzioni della riga aperta. */
    question: (String) -> it.pixelbox.cmwatch.contract.Question? = { null },
    onAnswer: (session: String, n: Int) -> Unit = { _, _ -> }, onStep: (session: String, text: String) -> Unit = { _, _ -> },
    /** Chi lavora adesso (`MasterHome.working`), il gruppo «al lavoro» che ha preso il posto di «In corso» (02/10 21:29). */
    working: List<MasterHome.Running> = emptyList(), onSession: (String) -> Unit = {},
) {
    if (all.isEmpty() && working.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    // Una riga aperta alla volta (variante 3, Franz 02/10 21:11).
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    val item: @Composable (MasterHome.Row, (MasterHome.Row) -> Unit) -> Unit = { row, act ->
        val s = row.session
        if (s != null && (row.kind == MasterHome.Kind.QUESTION || row.kind == MasterHome.Kind.FINISHED)) {
            val id = row.kind.name + ":" + s
            AttentionRow(row, now, expanded == id, onToggle = { expanded = if (expanded == id) null else id }, question = question(s),
                onAnswer = { n -> onAnswer(s, n) }, onStep = { t -> onStep(s, t) }, onOpen = { act(row) })
        } else ForYouRow(row, act)
    }
    GlassCard(tint = Cm.waiting) {
        RuledLabel(stringResource(R.string.fy_title), Cm.waiting)
        // Prima chi ti aspetta e chi ha finito, poi chi lavora (non toglie posto alle prime), in fondo le righe di servizio.
        val shown = all.take(MasterHome.MAX)
        val (attention, service) = shown.partition { it.kind == MasterHome.Kind.QUESTION || it.kind == MasterHome.Kind.FINISHED }
        attention.forEach { row -> item(row, onAction) }
        // «Al lavoro» con l'ultimo esito e le risposte rapide pronte all'invio (Franz, 03/10 09:15): partono subito e la
        // sessione le prende quando finisce il turno.
        if (working.isNotEmpty()) {
            GroupHeader(stringResource(R.string.fy_working, working.size), Cm.briefRing)
            working.forEach { r ->
                val s = r.session
                val id = "WORK:" + s.name
                AttentionRow(
                    MasterHome.Row(MasterHome.Kind.FINISHED, s.name, r.detail, s.name, at = (s.turnStarted ?: s.since).takeIf { it > 0 }),
                    now, expanded == id, onToggle = { expanded = if (expanded == id) null else id }, question = null,
                    onAnswer = {}, onStep = { t -> onStep(s.name, t) }, onOpen = { onSession(s.name) }, variant = Summary.Group.WORKING, context = s.context,
                )
            }
        }
        service.forEach { row -> item(row, onAction) }
        val more = all.size - MasterHome.MAX
        if (more > 0) TextButton(onClick = { open = true }) { Text(stringResource(R.string.fy_more, more), color = Cm.actionIcon) }
    }
    if (open) ModalBottomSheet(onDismissRequest = { open = false }, containerColor = Cm.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RuledLabel(stringResource(R.string.fy_title), Cm.waiting)
            all.forEach { row -> item(row) { open = false; onAction(it) } }
        }
    }
}

/** L'intestazione di un gruppo («Al lavoro · N» in «Per te», i gruppi del riepilogo): testo nel colore del gruppo e filo. */
@Composable
internal fun GroupHeader(text: String, tone: Color, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text.uppercase(), style = MonoSmall.copy(color = tone))
        // Contratto 1.84 (B4): un'azione sul gruppo, «Chiudi le finite (N)».
        if (action != null) androidx.compose.material3.Surface(onClick = onAction, shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp), color = Cm.actionIcon.copy(alpha = 0.12f), contentColor = Cm.actionIcon) {
            Text(action, style = androidx.compose.material3.MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Box(Modifier.weight(1f).height(1.dp).background(tone.copy(alpha = 0.25f)))
    }
}

/**
 * Variante 3 dei mockup di «Per te» (Franz, 02/10 21:11): chi ti aspetta (mano) e chi ha finito (bandierina), una riga per
 * sessione con l'inizio della domanda o dell'esito; il tocco la apre sul posto. Aperta: la domanda intera e le opzioni,
 * che rispondono subito (la prima piena, come nella chat), oppure l'esito e i consigli `Prossimi:`, che vanno a quella
 * sessione; sotto, la conversazione.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun AttentionRow(
    row: MasterHome.Row, now: Long, open: Boolean, onToggle: () -> Unit, question: it.pixelbox.cmwatch.contract.Question?,
    onAnswer: (Int) -> Unit, onStep: (String) -> Unit, onOpen: () -> Unit,
    /**
     * Il gruppo del riepilogo unico (design 03/10): mano ambra chi ti aspetta, bandierina verde chi ha finito, fulmine
     * azzurro chi lavora (03/10 09:15, con l'ultimo esito e le risposte rapide), pausa grigia chi è fermo («da 2 h»).
     */
    variant: Summary.Group = if (row.kind == MasterHome.Kind.QUESTION) Summary.Group.WAITING else Summary.Group.FINISHED,
    context: Int? = null,
    /** Da aperta, sotto il testo: i dettagli che stavano nelle card di Sessioni (obiettivo, priorità, modello…). */
    details: List<String> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val waiting = variant == Summary.Group.WAITING
    val tone = when (variant) {
        Summary.Group.WAITING -> Cm.briefWarn
        Summary.Group.WORKING -> Cm.briefRing
        Summary.Group.FINISHED -> Cm.briefGood
        Summary.Group.STILL -> Cm.text2
    }
    val parsed = androidx.compose.runtime.remember(row.detail) { it.pixelbox.cmwatch.rules.NextSteps.parse(row.detail.orEmpty()) }
    val body = it.pixelbox.cmwatch.rules.Markdown.parse(parsed.text).text.trim()
    val since: (Long) -> String = { t -> it.pixelbox.cmwatch.contract.Durations.since(t, now) }
    val age = row.at?.let { t ->
        when (variant) {
            Summary.Group.WAITING, Summary.Group.WORKING -> since(t)
            Summary.Group.FINISHED -> hm(t)
            Summary.Group.STILL -> stringResource(R.string.summary_since, since(t))
        }
    }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (open) tone.copy(alpha = 0.08f) else Color.Transparent)) {
        Row(
            Modifier.fillMaxWidth().handCursor().clickable(onClick = onToggle).padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            androidx.compose.material3.Icon(
                androidx.compose.ui.res.painterResource(when (variant) {
                    Summary.Group.WAITING -> R.drawable.ic_hand
                    Summary.Group.WORKING -> R.drawable.ic_w_working
                    Summary.Group.FINISHED -> R.drawable.ic_flag
                    Summary.Group.STILL -> R.drawable.ic_w_idle
                }),
                null, tint = tone, modifier = Modifier.size(20.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)); append(row.title); pop()
                        age?.let { pushStyle(androidx.compose.ui.text.SpanStyle(color = tone)); append(" · $it"); pop() }
                    },
                    style = MaterialTheme.typography.bodyLarge, color = Cm.text, maxLines = 1, overflow = TextOverflow.Clip,
                )
                // Ferme: una riga breve, nome e «da 2 h» (design 03/10).
                if (!open && variant != Summary.Group.STILL && body.isNotBlank()) Text(body.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = 1, overflow = TextOverflow.Clip)
            }
            context?.let { Text("$it%", style = MonoSmall.copy(color = if (it >= 75) Cm.waiting else Cm.briefRing)) }
            androidx.compose.material3.Icon(
                if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                stringResource(if (open) R.string.steps_close else R.string.steps_open), tint = Cm.text2,
            )
        }
        if (open) Column(Modifier.padding(start = 40.dp, end = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // app-play-lettura-ovunque-27-11: aperta, il testo intero col ▶ accanto se va oltre una riga (chiusa resta l'anteprima).
            if (body.isNotBlank()) LongText(body, style = MaterialTheme.typography.bodyMedium, color = Cm.text)
            details.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Cm.text2, maxLines = 1, overflow = TextOverflow.Clip) }
            // Le stesse opzioni della chat (consulenza del 02/10): colori, etichette e pressione lunga per il rischio alto.
            if (waiting && question != null) {
                var holdHint by rememberSaveable(question.id) { mutableStateOf(false) }
                QuestionOptions(question, firstFilled = true, holdHint = holdHint, onHold = { holdHint = true }, onAnswer = onAnswer)
            }
            if (!waiting && parsed.steps.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                parsed.steps.forEach { step ->
                    OutlinedButton(onClick = { onStep(step) }, border = androidx.compose.foundation.BorderStroke(1.dp, tone.copy(alpha = 0.5f))) {
                        Text(step, color = Cm.text)
                    }
                }
            }
            TextButton(onClick = onOpen) { Text(stringResource(R.string.fy_open_conversation), color = Cm.actionIcon) }
        }
    }
}

@Composable
internal fun ForYouRow(row: MasterHome.Row, onAction: (MasterHome.Row) -> Unit) {
    val (title, detail, action) = when (row.kind) {
        MasterHome.Kind.QUESTION -> Triple(stringResource(R.string.fy_question, row.title), row.detail, R.string.fy_btn_answer)
        // Di solito sta in `AttentionRow`; qui solo una riga senza sessione.
        MasterHome.Kind.FINISHED -> Triple(stringResource(R.string.elsewhere_finished, row.title), row.detail?.lineSequence()?.firstOrNull { it.isNotBlank() }, R.string.elsewhere_open)
        MasterHome.Kind.CONTEXT -> Triple(stringResource(R.string.fy_context, row.title, row.number ?: 0), stringResource(R.string.fy_context_detail), R.string.fy_btn_handoff)
        MasterHome.Kind.NIGHT_REPORT -> Triple(row.title, row.detail?.lineSequence()?.firstOrNull { it.isNotBlank() }, R.string.fy_btn_listen)
        MasterHome.Kind.NIGHT -> Triple(
            if ((row.number ?: 0) > 0) stringResource(R.string.fy_night_queued, row.number ?: 0) else stringResource(R.string.fy_night_empty),
            stringResource(R.string.fy_night_detail), R.string.fy_btn_add,
        )
        MasterHome.Kind.NEXT_STEP -> Triple(stringResource(R.string.fy_next, row.title), row.detail, R.string.fy_btn_start)
        MasterHome.Kind.SCHEDULED -> Triple(
            pluralStringResource(R.plurals.fy_scheduled, row.number ?: 1, row.number ?: 1),
            row.at?.let { stringResource(R.string.fy_scheduled_detail, hm(it)) }, R.string.fy_btn_see,
        )
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Cm.text)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Cm.text2, maxLines = 2, overflow = TextOverflow.Clip) }
        }
        // app-play-lettura-ovunque-27-11: «Ascolta» del resoconto della notte è il ▶ della lettura; il tocco resta quello della riga.
        if (row.kind == MasterHome.Kind.NIGHT_REPORT) ReadButton(row.detail.orEmpty()) { onAction(row) }
        else FilledTonalButton(onClick = { onAction(row) }) { Text(stringResource(action)) }
    }
}

/**
 * Il Quadro compatto: led e «aggiornato», le quote con numeri da strumento, i chip delle sessioni (senza la master), con
 * la percentuale del contesto da 75 %. Tocco = il Quadro completo (il foglio della Panoramica).
 */
@Composable
fun QuadroStrip(model: PhoneOverview.Model, sessions: List<Session>, onOpen: () -> Unit, onSession: (String) -> Unit) {
    GlassCard(Modifier.handCursor().clickable(onClick = onOpen)) {
        RuledLabel(stringResource(R.string.quadro_title), Cm.idle, rule = false) {
            Led(stale = model.updated.stale)
            Text(
                if (model.updated.minutes <= 0) stringResource(R.string.ov_updated_now, model.updated.host)
                else stringResource(R.string.ov_updated_ago, model.updated.minutes, model.updated.host),
                style = MonoSmall, modifier = Modifier.weight(1f),
            )
            Text(stringResource(R.string.quadro_all), style = MaterialTheme.typography.labelLarge, color = Cm.actionIcon)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            model.rings.forEach { r ->
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniGauge(r.h5, r.w7, r.stale)
                    Column {
                        InstrumentNumber(r.h5?.toString() ?: "–", "%")
                        Text(stringResource(R.string.quadro_week, r.account, r.w7 ?: 0), style = MaterialTheme.typography.labelSmall, color = Cm.text2)
                        val note = when {
                            r.stale -> stringResource(R.string.quadro_old)
                            r.resetAt != null -> stringResource(R.string.quadro_resets, hm(r.resetAt!!))
                            else -> null
                        }
                        note?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = if (r.stale) Cm.waiting else Cm.text2) }
                    }
                }
            }
        }
        if (sessions.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sessions.forEach { s -> SessionChip(s) { onSession(s.name) } }
        }
    }
}

/** Il chip di una sessione: barretta nel colore dello stato (con alone se lavora), nome, contesto da 75 %. */
@Composable
private fun SessionChip(s: Session, onClick: () -> Unit) {
    val color = when (s.state) {
        SessionState.WAITING -> Cm.waiting
        SessionState.BUSY, SessionState.AWAITING -> Cm.busy
        else -> Cm.idle
    }
    val shape = RoundedCornerShape(50)
    val waiting = s.state == SessionState.WAITING
    Row(
        Modifier.clip(shape).background(if (waiting) Cm.waiting.copy(alpha = 0.14f) else Cm.surfaceHigh).handCursor().clickable(onClick = onClick).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val working = s.state == SessionState.BUSY || s.state == SessionState.AWAITING
        Box(Modifier.width(4.dp).fillMaxHeight().then(if (working) Modifier.shadow(6.dp, ambientColor = color, spotColor = color) else Modifier).background(color))
        Text(s.name, style = MaterialTheme.typography.labelLarge, color = Cm.text, modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = if ((s.context ?: 0) >= 75) 4.dp else 10.dp))
        s.context?.takeIf { it >= 75 }?.let { Text("$it%", style = MonoSmall.copy(color = Cm.waiting), modifier = Modifier.padding(end = 10.dp)) }
    }
}

/** Due anelli aperti come sul polso: fuori le 5 ore, dentro la settimana; grigi con un dato vecchio. */
@Composable
private fun MiniGauge(h5: Int?, w7: Int?, stale: Boolean) {
    Canvas(Modifier.size(38.dp)) {
        val w = 4.dp.toPx()
        fun arc(inset: Float, pct: Int?, color: Color) {
            val tl = androidx.compose.ui.geometry.Offset(inset, inset)
            val sz = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset)
            drawArc(Cm.briefTrack, 135f, 270f, false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
            if (pct != null && pct > 0) drawArc(color, 135f, 270f * (pct.coerceIn(0, 100) / 100f), false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        arc(w / 2, h5, if (stale) Cm.text2 else Cm.qLine)
        arc(w / 2 + w * 1.6f, w7, if (stale) Cm.text2.copy(alpha = 0.6f) else Cm.qLine)
    }
}

/**
 * Senza master aperta (app-master-avvia-19-11): «Avvia la master» con un tocco, anche dopo /exit; dopo il tocco «si sta
 * avviando» con l'anello che gira; un rifiuto col testo del relay e «Riprova»; con lo stato vecchio il PC è spento o WSL è
 * fermo, e il tasto non c'è perché nessuno lo riceverebbe. [canLaunch] falso con un relay senza `reopen`.
 */
@Composable
fun MasterAbsent(card: it.pixelbox.cmwatch.rules.MasterLaunch.Card, canLaunch: Boolean = true, onLaunch: () -> Unit) {
    val k = card.kind
    val off = k == it.pixelbox.cmwatch.rules.MasterLaunch.Kind.PC_OFF
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (k == it.pixelbox.cmwatch.rules.MasterLaunch.Kind.STARTING) androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), color = Cm.primary, strokeWidth = 2.5.dp)
            Text(
                stringResource(when (k) {
                    it.pixelbox.cmwatch.rules.MasterLaunch.Kind.PC_OFF -> R.string.master_pc_off_title
                    it.pixelbox.cmwatch.rules.MasterLaunch.Kind.STARTING -> R.string.master_starting_title
                    it.pixelbox.cmwatch.rules.MasterLaunch.Kind.FAILED -> R.string.master_failed_title
                    it.pixelbox.cmwatch.rules.MasterLaunch.Kind.LAUNCH -> R.string.master_launch_title
                }),
                style = MaterialTheme.typography.titleMedium, color = if (off) Cm.text2 else Cm.text,
            )
        }
        Text(
            card.error ?: stringResource(when (k) {
                it.pixelbox.cmwatch.rules.MasterLaunch.Kind.PC_OFF -> R.string.master_pc_off_detail
                it.pixelbox.cmwatch.rules.MasterLaunch.Kind.STARTING -> R.string.master_starting_detail
                else -> R.string.master_launch_detail
            }),
            style = MaterialTheme.typography.bodyMedium, color = Cm.text2,
        )
        if (card.button && canLaunch) Button(onClick = onLaunch, colors = ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary)) {
            Text(stringResource(if (k == it.pixelbox.cmwatch.rules.MasterLaunch.Kind.FAILED) R.string.master_retry else R.string.master_launch))
        }
    }
}

/**
 * Casa A (mockup approvato da Franz, 02/10 07:38): l'ultimo esito della master in grande con i consigli, poi «Per te»,
 * le sessioni in corso una riga ciascuna e la quota in due barre. La conversazione intera è a un tocco.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HeroCard(hero: MasterHome.Hero?, master: Session, onSpeak: () -> Unit, onConversation: () -> Unit, onStep: (String) -> Unit, onSendStep: (String) -> Unit) {
    GlassCard(Modifier.handCursor().clickable(onClick = onConversation)) {
        RuledLabel(hero?.at?.let { stringResource(R.string.home_last, hm(it)) } ?: stringResource(R.string.home_last_bare), Cm.idle, rule = false) {
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(stateColor(master.state)))
        }
        // Il markdown come nella chat (segnalazione 02/10 18:47: le backtick del percorso si vedevano).
        hero?.let { h ->
            LinkText(linked(h.headline), style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = Cm.text)
            if (h.body.isNotBlank()) LinkText(linked(h.body), style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = 4, overflow = TextOverflow.Clip)
        }
        // Variante 3 dei mockup (Franz, 02/10 21:56): ▶ tondo per ascoltare, la pillola larga per la conversazione.
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // app-play-lettura-ovunque-27-11: il ▶ di ReadButton (36 dp, «Leggi ad alta voce», ■ mentre legge titolo e corpo); il tocco
            // resta onSpeak di chi chiama.
            if (hero != null) ReadButton(listOf(hero.headline, hero.body).filter { it.isNotBlank() }.joinToString("\n"), onClick = onSpeak)
            FilledTonalButton(onClick = onConversation, modifier = Modifier.weight(1f).height(44.dp)) {
                Text(stringResource(R.string.fy_open_conversation))
                androidx.compose.material3.Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Cm.actionIcon, modifier = Modifier.size(20.dp))
            }
        }
        if (hero != null && hero.steps.isNotEmpty()) {
            androidx.compose.material3.HorizontalDivider(color = Cm.line)
            Text(stringResource(R.string.next_steps), style = MonoSmall)
            // Come sotto l'ultima risposta: tocco = nel campo, pressione lunga = invio subito.
            hero.steps.forEach { step ->
                // Contratto 1.38, variante 2: chi sblocca ha il lucchetto aperto ambra al posto di «↳».
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                        .handCursor().combinedClickable(onClick = { onStep(step) }, onLongClick = { onSendStep(step) }).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (step in hero.blocking) androidx.compose.material3.Icon(Icons.Rounded.LockOpen, null, tint = Cm.waiting, modifier = Modifier.size(18.dp))
                    Text(if (step in hero.blocking) step else "↳ $step", style = MaterialTheme.typography.bodyLarge, color = Cm.actionIcon)
                }
            }
        }
    }
}

/**
 * La quota in una riga sottile sotto il titolo della home (osservazioni del 03/10: le due caselle occupavano troppo per un
 * dato che si guarda di rado): per ogni account la sua forma (tondo personale, quadrato lavoro), una barra fina delle 5 ore
 * e la percentuale; ambra da 75 %, rossa da 90 %, «non aggiornata» se il dato è vecchio. Tocco = Quadro e quota.
 */
@Composable
fun QuotaLine(all: List<PhoneOverview.Ring>, onOpen: () -> Unit) {
    // Con un account non aggiornato si vede solo l'altro, a tutta larghezza e con l'ora in cui si azzera (05/10 20:54).
    // quota-senza-cinque-ore: senza il dato di un account la sua barra è la settimana; senza nessuno dei due niente barra.
    val rings = PhoneOverview.lineRings(all).filter { it.h5 != null || it.w7 != null }
    if (rings.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).handCursor().clickable(onClick = onOpen).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        rings.forEach { r ->
            val pct = (r.h5 ?: r.w7 ?: 0).coerceIn(0, 100)
            val tone = when {
                r.stale -> Cm.text2
                pct >= 90 -> Cm.briefAlertRing
                pct >= 75 -> Cm.briefWarn
                else -> Cm.briefRing
            }
            Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountMark(r.personal, size = 12.dp, color = if (r.stale) Cm.text2 else Cm.text2)
                Text(stringResource(if (r.h5 == null) R.string.quota_line_week else R.string.quota_line_window), style = MonoSmall.copy(color = Cm.text2), maxLines = 1)
                Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Cm.briefTrack)) {
                    Box(Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().background(tone.copy(alpha = if (r.stale) .5f else 1f)))
                }
                Text(
                    "$pct%", style = MonoSmall.copy(color = if (r.stale) Cm.text2.copy(alpha = .6f) else if (pct >= 75) tone else Cm.text2),
                    maxLines = 1, overflow = TextOverflow.Clip,
                )
                val reset = r.resetAt?.takeIf { rings.size == 1 && !r.stale && r.h5 != null && it > Instant.now().epochSecond }
                if (reset != null) Text("· " + stringResource(R.string.quota_resets_at, hm(reset)), style = MonoSmall.copy(color = Cm.text2), maxLines = 1)
            }
            if (r.stale) Text(stringResource(R.string.quota_line_stale), style = MonoSmall.copy(color = Cm.text2), maxLines = 1, softWrap = false)
            }
        }
    }
}

/** La quota in due barre (le 5 ore), con la settimana nel testo; tocco = il Quadro completo. */
@Composable
fun QuotaBars(rings: List<PhoneOverview.Ring>, onOpen: () -> Unit, stacked: Boolean = false) {
    if (rings.isEmpty()) return
    // `stacked`: una barra per riga, a tutta larghezza (nel Registro, dentro un blocco che ha già il fondo).
    val cell: @Composable (PhoneOverview.Ring, Modifier) -> Unit = { r, mod ->
            Column(
                mod.clip(RoundedCornerShape(12.dp)).background(if (stacked) Cm.bg else Cm.surfaceLow).handCursor().clickable(onClick = onOpen).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Senza il dato delle 5 ore, testo e barra dicono la settimana, come il web: mai un finto 0%.
                val h5 = r.h5
                Text(
                    when {
                        h5 == null && r.w7 == null -> stringResource(R.string.home_quota_old, r.account)
                        h5 == null -> stringResource(R.string.quadro_week, r.account, r.w7 ?: 0)
                        else -> stringResource(R.string.home_quota, r.account, h5, r.w7 ?: 0)
                    },
                    style = MaterialTheme.typography.labelMedium, color = Cm.text2, maxLines = 1, overflow = TextOverflow.Clip,
                )
                if (r.stale && (h5 != null || r.w7 != null)) Text(stringResource(R.string.quota_line_stale), style = MaterialTheme.typography.labelSmall, color = Cm.waiting, maxLines = 1, softWrap = false)
                Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Cm.briefTrack)) {
                    Box(Modifier.fillMaxWidth(((h5 ?: r.w7 ?: 0).coerceIn(0, 100)) / 100f).fillMaxHeight().background(if (r.stale) Cm.text2 else Cm.qLine))
                }
            }
    }
    if (stacked) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { rings.forEach { cell(it, Modifier.fillMaxWidth()) } }
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { rings.forEach { cell(it, Modifier.weight(1f)) } }
}

