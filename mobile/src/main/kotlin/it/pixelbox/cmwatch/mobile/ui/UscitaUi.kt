package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Exit
import it.pixelbox.cmwatch.contract.WaitItem
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Scelta
import it.pixelbox.cmwatch.rules.Uscita

/*
 * app-pubblica-avanzamento-27-12 (Franz 27/12 19:20, «Tutte e due»): dopo «Pubblica» la scheda resta aperta e il tasto dice a che punto è
 * l'uscita. Gemello di UscitaBar.svelte e di ciò che TiAspettaView.svelte tiene della scheda; le regole in core/rules/Uscita.kt.
 */

@Composable
internal fun exitWords() = Uscita.Words(
    stringResource(R.string.exit_site), stringResource(R.string.exit_phone), stringResource(R.string.exit_the_site),
    stringResource(R.string.exit_the_phone), stringResource(R.string.exit_the_release), stringResource(R.string.exit_and),
    stringResource(R.string.exit_soon), stringResource(R.string.exit_going), stringResource(R.string.exit_going_to),
    stringResource(R.string.exit_out), stringResource(R.string.exit_out_f), stringResource(R.string.exit_out_many),
    stringResource(R.string.exit_left), stringResource(R.string.exit_left_many), stringResource(R.string.exit_stop),
    stringResource(R.string.exit_stop_f), stringResource(R.string.exit_stop_many), stringResource(R.string.exit_red_tests),
    stringResource(R.string.exit_all_out), stringResource(R.string.exit_all_out_bare), stringResource(R.string.exit_stays),
    stringResource(R.string.exit_stay_many), stringResource(R.string.exit_fixes),
)

/**
 * La scheda di una carta dopo «Pubblica»: la voce com'era ([held], perché esce subito dagli elenchi), l'ora dell'ok ([sentAt]) e l'uscita
 * finita ([last]), che resta detta finché la scheda è aperta. Il PC rifiuta l'ok: [stop], e il tasto torna da premere.
 */
class ExitWatch {
    var held by mutableStateOf<WaitItem?>(null)
        private set
    var sentAt by mutableStateOf<Long?>(null)
        private set
    var last by mutableStateOf<Exit?>(null)
    val went: Boolean get() = sentAt != null
    fun start(w: WaitItem, now: Long) { held = w; sentAt = now }
    fun stop() { held = null; sentAt = null }

    /** Che cosa dice il tasto; null: la scheda dice com'è finita la carta, come prima. */
    @Composable
    fun bar(item: WaitItem?, exits: List<Exit>?, now: Long): Uscita.Show? {
        val out = item?.let(Scelta::outcomeOf)
        val answered = out?.at?.takeIf { out.state == Scelta.State.APPROVED || out.state == Scelta.State.CHOSEN }
        val e = Uscita.shown(exits, item?.task, sentAt, answered, last, now)
        LaunchedEffect(e) { if (e?.state == "ok") last = e }
        return e?.let { Uscita.show(it, exitWords()) }
    }

    /** Come si intitola la scheda appena mandata: «Scelta fatta» o «Approvata», alle; null se non è partita da qui. */
    @Composable
    fun title(choice: Boolean): Pair<String, String>? = sentAt?.let { at ->
        stringResource(if (choice) R.string.scelta_done_chosen else R.string.scelta_approved) to stringResource(R.string.scelta_answered, sceltaWhen(at))
    }
}

/** Una per scheda: chiusa, o passata a un'altra voce, si riparte da capo. */
@Composable
fun rememberExitWatch(id: String): ExitWatch = remember(id) { ExitWatch() }

private val Fill = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
private val Grow = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

@Composable
private fun toneOf(t: Uscita.Tone): Color = when (t) { Uscita.Tone.RUN -> V3.Busy; Uscita.Tone.OK -> V3.Good; Uscita.Tone.KO -> V3.Red }

/**
 * Il tasto «Pubblica» dopo l'ok: la stessa pillola, blu col pieno delle tappe finite, verde con la spunta, rossa con che cosa si è fermato e,
 * sotto, chi lo corregge. [born]: nasce dal cerchio verde del tasto appena tenuto premuto e da lì si allarga; riaperta la scheda è già
 * com'è. Con le animazioni spente cambia senza scorrere. Una frase lunga va a capo e la pillola cresce.
 */
@Composable
internal fun UscitaBar(show: Uscita.Show, born: Boolean = false, modifier: Modifier = Modifier) {
    val off = animationsOff()
    val tone by animateColorAsState(toneOf(show.tone), if (off) snap() else tween(250), label = "uscita-colore")
    val part by animateFloatAsState(if (show.tone == Uscita.Tone.RUN && show.all > 0) show.done / show.all.toFloat() else 0f, if (off) snap() else tween(400, easing = Fill), label = "uscita-pieno")
    val grown = remember { Animatable(if (born && !off) 0f else 1f) }
    LaunchedEffect(Unit) { if (grown.value < 1f) grown.animateTo(1f, tween(320, easing = Grow)) }
    val good = V3.Good
    val shape = RoundedCornerShape(26.dp)
    Column(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.testTag("uscita-tasto"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .drawWithContent {
                    val g = grown.value
                    if (g >= 1f) { drawContent(); return@drawWithContent }
                    // Dal cerchio, largo quanto la pillola è alta, alla pillola intera.
                    val w = size.height + (size.width - size.height) * g
                    val left = (size.width - w) / 2f
                    clipPath(Path().apply { addRoundRect(RoundRect(left, 0f, left + w, size.height, CornerRadius(26.dp.toPx()))) }) { this@drawWithContent.drawContent() }
                }
                .clip(shape)
                .drawBehind {
                    drawRect(lerp(good, tone.copy(alpha = 0.12f), grown.value))
                    if (part > 0f) drawRect(tone.copy(alpha = 0.32f), size = Size(size.width * part, size.height))
                }
                .border(1.dp, tone.copy(alpha = 0.45f), shape).padding(horizontal = 20.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.graphicsLayer { alpha = grown.value }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (show.tone != Uscita.Tone.RUN) Icon(if (show.tone == Uscita.Tone.OK) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = tone, modifier = Modifier.size(20.dp))
                Text(show.text, style = V3.Name.copy(fontSize = 15.sp, lineHeight = 20.sp, textAlign = TextAlign.Center), modifier = Modifier.weight(1f, fill = false))
            }
        }
        show.note?.let { Text(it, style = V3.Small.copy(fontSize = 14.sp, lineHeight = 20.sp)) }
    }
}

/** Una riga sottile per ogni uscita in corso, in «Esiti di oggi»: il nome del lavoro e a che punto è. Non conta fra ciò che aspetta. */
@Composable
internal fun ExitRow(e: Exit) {
    val s = Uscita.show(e, exitWords())
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("uscita-${e.task}"), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(when (s.tone) { Uscita.Tone.RUN -> Cm.busy; Uscita.Tone.OK -> Cm.idle; Uscita.Tone.KO -> Cm.gone }))
        Text(
            buildAnnotatedString { withStyle(SpanStyle(color = Cm.text, fontWeight = FontWeight.SemiBold)) { append(Uscita.title(e)) }; append("  "); append(s.text) },
            style = MaterialTheme.typography.bodyMedium, color = Cm.text2, modifier = Modifier.weight(1f),
        )
    }
}
