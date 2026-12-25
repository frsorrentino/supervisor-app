package it.pixelbox.cmwatch.wear.ui.screens

import it.pixelbox.cmwatch.wear.ui.ambient.animationsOff
import it.pixelbox.cmwatch.rules.Pensiero
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import it.pixelbox.cmwatch.R
import it.pixelbox.cmwatch.wear.ui.theme.rememberRoundSpec
import it.pixelbox.cmwatch.wear.ui.theme.roundListPadding
import it.pixelbox.cmwatch.rules.DoubleConfirm
import it.pixelbox.cmwatch.rules.LiveCard
import it.pixelbox.cmwatch.rules.LiveCard.Kind
import it.pixelbox.cmwatch.rules.LiveTap
import it.pixelbox.cmwatch.rules.LiveTap.Action
import it.pixelbox.cmwatch.ui.tokens.CmColors
import it.pixelbox.cmwatch.wear.ui.components.CmEdgeButton
import it.pixelbox.cmwatch.wear.ui.components.FitName
import it.pixelbox.cmwatch.wear.ui.components.WideButton
import it.pixelbox.cmwatch.wear.ui.theme.morph

/**
 * La scheda della modalità live (specifica live, §3 e §7): la notizia in corso e i suoi tasti. Opzioni di una domanda,
 * Prossimi di un esito (il «!» col bordo ambra), candidati di una scelta; poi Ripeti, Dopo, Salta e, sul bordo, Parla.
 * La richiesta di ok ha «Approva» sul bordo; la doppia conferma un tasto diverso da tenere premuto 2 secondi. `now` in ms
 * epoch, per i conti alla rovescia di `until`.
 */
@Composable
fun LiveScreen(card: LiveCard?, now: Long, onTap: (LiveTap) -> Unit, onTalk: () -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberRoundSpec()
    val kind = card?.kind ?: Kind.OFF
    val cancel = stringResource(R.string.live_cancel)
    val repeat = stringResource(R.string.live_repeat)
    val later = stringResource(R.string.live_later)
    val skip = stringResource(R.string.live_skip)
    val round = stringResource(R.string.live_round)
    val actionsLabel = stringResource(R.string.live_actions)
    val blockingLabel = stringResource(if (card?.onlyBlocking == true) R.string.live_all else R.string.live_only_blocking)
    val stop = stringResource(R.string.live_stop)
    val approve = stringResource(R.string.live_approve)
    val talk = stringResource(R.string.live_talk)
    ScreenScaffold(scrollState = listState, contentPadding = roundListPadding()) { padding ->
        TransformingLazyColumn(state = listState, contentPadding = padding, modifier = Modifier.fillMaxSize()) {
            fun button(text: String, a: Action, index: Int = 0, blocking: Boolean = false) = item {
                WideButton(
                    text, onClick = { onTap(LiveTap(a, index)) }, transformation = SurfaceTransformation(spec),
                    modifier = Modifier.transformedHeight(this, spec), border = if (blocking) BorderStroke(2.dp, CmColors.waiting) else null,
                )
            }
            // Spazio sotto l'ora e il pallino «LIVE» in alto (Franz, 10/10 11:27): senza, la prima riga finiva sotto l'arco.
            item { Spacer(Modifier.height(10.dp)) }
            if (card == null || kind == Kind.OFF) {
                item { Text(stringResource(R.string.live_off), style = MaterialTheme.typography.bodyLarge, color = CmColors.text2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().morph(this, spec)) }
                return@TransformingLazyColumn
            }
            if (card.title.isNotBlank()) {
                item { Text(card.title, style = MaterialTheme.typography.titleMedium, color = CmColors.actionIcon, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().morph(this, spec)) }
            }
            val body = card.text.ifBlank { if (kind == Kind.IDLE) null else card.text }
            if (kind == Kind.IDLE && card.text.isBlank()) {
                item { Text(stringResource(R.string.live_idle), style = MaterialTheme.typography.bodyLarge, color = CmColors.text2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().morph(this, spec)) }
                // Le sessioni come nella pillola aperta del telefono (Franz, 10/10 10:50): chi chiede, chi lavora, chi è ferma.
                // Il tocco su una riga fa leggere alla live lo stato di quella sessione (Franz, 10/10 17:31).
                card.rows.forEach { r -> item { LiveRow(r, now / 1000, Modifier.morph(this, spec)) { onTap(LiveTap(LiveTap.Action.STATUS, text = r.name)) } } }
            } else if (!body.isNullOrBlank()) {
                item { Text(body, style = MaterialTheme.typography.bodyLarge, color = CmColors.text, modifier = Modifier.fillMaxWidth().morph(this, spec)) }
            }
            when (kind) {
                Kind.QUESTION -> card.options.forEachIndexed { i, o -> button("${i + 1} · $o", Action.OPTION, i + 1) }
                Kind.OUTCOME -> card.options.forEachIndexed { i, o -> button(o, Action.STEP, i + 1, card.blocking.getOrElse(i) { false }) }
                Kind.PICK -> card.options.forEachIndexed { i, o -> button("${i + 1} · $o", Action.PICK, i + 1) }
                Kind.CONFIRM -> {
                    val left = ((card.until - now + 999) / 1000).coerceIn(0, DoubleConfirm.TIMEOUT_MS / 1000)
                    item { Text(stringResource(R.string.live_hold_left, left.toInt()), style = MaterialTheme.typography.bodyMedium, color = CmColors.waiting, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().morph(this, spec)) }
                    item { HoldButton(stringResource(R.string.live_hold), onPress = { onTap(LiveTap(Action.PRESS)) }, onRelease = { onTap(LiveTap(Action.RELEASE)) }, modifier = Modifier.morph(this, spec)) }
                    button(cancel, Action.CANCEL)
                }
                Kind.TELL -> {
                    val left = ((card.until - now + 999) / 1000).coerceAtLeast(0)
                    item { Text(stringResource(R.string.live_leaving, left.toInt()), style = MaterialTheme.typography.bodyMedium, color = CmColors.text2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().morph(this, spec)) }
                    button(cancel, Action.CANCEL)
                }
                else -> Unit
            }
            if (kind == Kind.PICK) button(cancel, Action.CANCEL)
            if (kind in setOf(Kind.NEWS, Kind.QUESTION, Kind.OUTCOME, Kind.APPROVAL)) {
                button(repeat, Action.REPEAT)
                button(later, Action.LATER)
                button(skip, Action.SKIP)
            }
            if (kind == Kind.IDLE || kind == Kind.NEWS) {
                button(round, Action.ROUND)
                // Le azioni in attesa, da scegliere e mandare (Franz, 08/10 21:17).
                button(actionsLabel, Action.ACTIONS)
                button(blockingLabel, Action.ONLY_BLOCKING)
                button(stop, Action.STOP)
            }
            // Un solo tasto pieno, sul bordo: Approva sulla richiesta di ok, Parla altrove; niente durante un'interazione.
            when (kind) {
                Kind.APPROVAL -> item { CmEdgeButton(approve, onClick = { onTap(LiveTap(Action.APPROVE)) }) }
                Kind.IDLE, Kind.NEWS, Kind.QUESTION, Kind.OUTCOME -> item { CmEdgeButton(talk, onClick = onTalk) }
                else -> Unit
            }
        }
    }
}

/**
 * Una sessione nella scheda tranquilla, come una riga della pillola aperta del telefono: il pallino del suo stato (viola chi
 * chiede, blu chi lavora, grigio chi è ferma), il nome, da quanto o a che ora, e sotto cosa fa o cosa ha fatto.
 */
@Composable
private fun LiveRow(r: it.pixelbox.cmwatch.rules.LivePanel.Row, now: Long, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val tone = when (r.kind) {
        it.pixelbox.cmwatch.rules.LivePanel.Kind.ASKING -> CmColors.advice
        it.pixelbox.cmwatch.rules.LivePanel.Kind.WORKING -> CmColors.busy
        it.pixelbox.cmwatch.rules.LivePanel.Kind.STILL -> CmColors.text2
    }
    val time = r.minutes?.let { stringResource(R.string.live_row_min, it) }
        ?: r.at?.let { java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(java.time.Instant.ofEpochSecond(it).atZone(java.time.ZoneId.systemDefault())) }
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CmColors.surface).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(end = 8.dp).size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(tone))
            Text(r.name, style = MaterialTheme.typography.titleSmall, color = CmColors.text, maxLines = 1, modifier = Modifier.weight(1f))
            time?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = CmColors.text2, modifier = Modifier.padding(start = 6.dp)) }
        }
        // app-parole-pensiero-25-12: senza un passo, la parola del momento, in italiano; il lettore di schermo sente «sto pensando».
        val thinking = stringResource(R.string.live_row_thinking)
        val word = r.turn?.takeIf { r.what == null && booleanResource(R.bool.thinking_words) }?.let { Pensiero.parola(r.name, it, now) }
        val wordAlpha = wordFade(word)
        val small = MaterialTheme.typography.bodySmall
        val silent = Modifier.graphicsLayer { alpha = wordAlpha.value }.clearAndSetSemantics { text = AnnotatedString(thinking) }
        when {
            word == null -> Text(
                r.what ?: if (r.kind == it.pixelbox.cmwatch.rules.LivePanel.Kind.WORKING) thinking else stringResource(R.string.live_row_still),
                style = small, color = CmColors.text2, maxLines = 2,
            )
            // Una parola sola si stringe quanto basta: «scombussolandomi» lasciava i puntini da soli nella riga dopo.
            ' ' in word -> Text(word, style = small, color = CmColors.text2, maxLines = 2, modifier = silent)
            else -> FitName(word, small, CmColors.text2, silent, maxLines = 1)
        }
    }
}

/** La parola nuova entra in dissolvenza in 200 ms, senza spostarsi, come su telefono e web; la prima, e con le animazioni spente tutte, c'è subito. */
@Composable
private fun wordFade(word: String?): State<Float> {
    val off = animationsOff()
    val shown = remember { arrayOf<String?>(null) }
    val alpha = remember(word) { Animatable(if (off || word == null || shown[0] == null) 1f else 0f) }
    LaunchedEffect(alpha) { shown[0] = word; alpha.animateTo(1f, tween(200, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f))) }
    return alpha.asState()
}

/** Il secondo tasto della doppia conferma: conta la pressione, non il tocco; il telefono misura i 2 secondi. */
@Composable
private fun HoldButton(text: String, onPress: () -> Unit, onRelease: () -> Unit, modifier: Modifier = Modifier) {
    var down by remember { mutableStateOf(false) }
    Box(
        modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(28.dp))
            .background(if (down) CmColors.accentPressed else CmColors.waiting)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    down = true; onPress()
                    tryAwaitRelease()
                    down = false; onRelease()
                })
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = CmColors.onPrimary)
    }
}
