package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Durations
import it.pixelbox.cmwatch.contract.Suggestion
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Suggestions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * La fascia «Avvisi e suggerimenti» in cima alla home (app-avvisi-posizione-02-12, proposta B, la consigliata, 03/12; la scheda di scelta
 * resta aperta e con A l'avviso passa nella chat della sua sessione): le note «Heads up» di Claude Code (contratto 1.172) e i suggerimenti
 * della master, le stesse tre voci della scheda in Bacheca. La voce aperta è intera: chi la riguarda e da quanto, il testo, per una nota il
 * rimedio che Accetta le manda, e i tasti Accetta (il velo ambra dei Tasti B), Parliamone e Scarta; le altre sono righe, e un tocco su una
 * riga la apre lì. Una `choice` ha le sue opzioni al posto di Accetta. Come AvvisiBand.svelte. [onAnswer] riceve accept, discuss, discard
 * (Scarta: «never» per il relay, dopo 5 s con «Annulla», in MainActivity come Mai) o choose con l'opzione.
 *
 * Dal 03/12 (Franz, ritocchi della B) è la prima sottosezione di Sessioni, sotto la sua riga e sopra «Ti aspettano», e la sola casa dei
 * suggerimenti: in Bacheca non ci sono più. [open]/[onToggle]: la riga del titolo la chiude e la apre con la freccia della riga Sessioni
 * ([SectionArrow]); chiusa resta la riga col numero. Senza [onToggle] (i provini) è sempre aperta.
 *
 * Il carosello (Franz 03/12 11:57, «i suggerimenti siano scorrevoli orizzontalmente uno alla volta», scelte della master): tutta la coda
 * una scheda alla volta, prima gli avvisi Heads up e poi i suggerimenti dal più recente ([Suggestions.carousel]); si scorre col dito e si
 * aggancia a una scheda, si vede il bordo della successiva, accanto al titolo «2/5». Ogni scheda ha i suoi tasti; dopo Accetta o Scarta la
 * scheda esce ed entra la successiva al suo posto. Tutte alte come la più alta, così niente salta; niente scorrimento da solo, e con le
 * animazioni ridotte l'aggancio è immediato. [startAt]: la scheda in vista all'inizio, per i provini.
 *
 * [week]: com'è andata la settimana dei suggerimenti (Kpi13, contratto 1.96/1.164), che stava nella sezione della Bacheca: qui in piccolo
 * nella riga del titolo, aperta o chiusa ([WeekMini], master 03/12).
 */
@Composable
internal fun AvvisiBand(v: Suggestions.Visible, now: Long, onAnswer: (Suggestion, String, String?) -> Unit, startAt: Int = 0, open: Boolean = true, onToggle: (() -> Unit)? = null, week: it.pixelbox.cmwatch.contract.KpiSuggestions? = null) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    // Una voce risposta esce subito; se il relay la tiene, dopo 3 secondi torna.
    val leaving = remember { mutableStateMapOf<String, String>() }
    val answer = { s: Suggestion, action: String, opt: String? ->
        if (action == "accept" || action == "choose") view.confirmHaptic()
        leaving[s.id] = action
        onAnswer(s, action, opt)
        scope.launch { delay(3_000); leaving.remove(s.id) }
        Unit
    }
    val cards = Suggestions.carousel(v.all).filter { it.id !in leaving }
    if (cards.isEmpty()) return
    val bulb = ImageVector.vectorResource(R.drawable.ic_bulb)
    val off = animationsOff()
    val density = LocalDensity.current
    val gap = 8.dp
    val pad = 14.dp
    // Quanto si vede della scheda dopo: abbastanza per capire che scorre.
    val peek = 22.dp
    // La larghezza prima di tutto: il passo fra due schede serve già al primo fotogramma (la scheda di partenza, il contatore).
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val cardW = if (cards.size > 1) maxWidth - pad - gap - peek else maxWidth - pad * 2
    val stepPx = with(density) { (cardW + gap).toPx() }
    val scroll = rememberScrollState((startAt * stepPx).roundToInt())
    val index by remember(cards.size, stepPx) {
        derivedStateOf {
            when {
                stepPx <= 0f -> 0
                scroll.maxValue > 0 && scroll.value >= scroll.maxValue - 1 -> cards.size - 1
                else -> (scroll.value / stepPx).roundToInt().coerceIn(0, cards.size - 1)
            }
        }
    }
    // L'aggancio: il dito lascia e la scheda più vicina (o la successiva, con uno slancio) si mette al suo posto.
    val snapFling = remember(scroll, off, stepPx) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                if (stepPx <= 0f) return initialVelocity
                val from = scroll.value.toFloat()
                val at = from / stepPx
                val to = (when { initialVelocity > 600f -> ceil(at); initialVelocity < -600f -> floor(at); else -> round(at) } * stepPx).coerceIn(0f, scroll.maxValue.toFloat())
                if (off) scrollBy(to - from)
                else { var last = from; animate(from, to, initialVelocity, spring(stiffness = Spring.StiffnessMediumLow)) { x, _ -> scrollBy(x - last); last = x } }
                return 0f
            }
        }
    }
    val shape = V3.Shape
    Column(Modifier.fillMaxWidth().clip(shape).background(V3.S1).border(1.dp, lerp(V3.Line, V3.Wait, 0.4f), shape).testTag("avvisi-fascia")) {
        val head = Modifier.fillMaxWidth().then(if (onToggle != null) Modifier.handCursor().clickable(onClick = onToggle) else Modifier).testTag("avvisi-riga")
        // Chiusa, la riga col numero ha lo stesso respiro sopra e sotto; con la freccia il margine destro è quello delle righe del tabellone.
        Row(head.padding(start = 14.dp, end = if (onToggle != null) 10.dp else 14.dp, top = 11.dp, bottom = if (open) 8.dp else 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(bulb, null, Modifier.size(18.dp), tint = V3.Wait)
            Text(stringResource(R.string.notices_title), Modifier.weight(1f), style = V3.Name.copy(fontSize = 16.sp, lineHeight = 22.sp, color = V3.Wait), maxLines = 1, overflow = TextOverflow.Clip)
            week?.let { WeekMini(it) }
            // Aperta il contatore della scheda in vista, «2/5»; chiusa il numero.
            Text(if (open) stringResource(R.string.notices_counter, index + 1, cards.size) else v.total.toString(), Modifier.testTag("avvisi-contatore"), style = TextStyle(fontFamily = V3.Mono, fontSize = 13.sp, lineHeight = 18.sp, color = V3.Tx3))
            if (onToggle != null) SectionArrow(open)
        }
        if (open) {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max).horizontalScroll(scroll, flingBehavior = snapFling).padding(start = pad, end = pad, bottom = 12.dp).testTag("avvisi-carosello"),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                cards.forEach { s ->
                    androidx.compose.runtime.key(s.id) {
                        Box(Modifier.width(cardW).fillMaxHeight().clip(shape).background(V3.S2)) { BandCard(s, now, answer) }
                    }
                }
            }
        }
    }
}
}

/**
 * «% accettati» dei 7 giorni in piccolo (Kpi13, master 03/12): la percentuale in verde e sotto la barra di come sono finiti i suggerimenti,
 * coi colori di Kpi13; largo 30 dp, così il titolo resta intero anche a 320. Niente se nella settimana non ce ne sono stati.
 */
@Composable
private fun WeekMini(s: it.pixelbox.cmwatch.contract.KpiSuggestions) {
    val rate = it.pixelbox.cmwatch.rules.Kpi.acceptRate(s) ?: return
    val parts = listOf(s.accepted to Cm.briefGood, s.discussed to Cm.busy, s.later to Cm.briefWeek, s.never to Cm.stale, s.expired to Cm.briefTrack)
    val label = stringResource(R.string.kpi13_rate, rate)
    Column(Modifier.width(30.dp).semantics { contentDescription = label }.testTag("avvisi-kpi"), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$rate%", style = TextStyle(fontFamily = V3.Mono, fontSize = 11.sp, lineHeight = 13.sp, color = Cm.briefGood), maxLines = 1, softWrap = false)
        Row(Modifier.padding(top = 2.dp).fillMaxWidth().height(3.dp), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
            parts.forEach { (n, c) -> if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxHeight().clip(RoundedCornerShape(1.5.dp)).background(c)) }
        }
    }
}

/** Chi riguarda la voce: la sessione di una nota; per un suggerimento della master il suo tipo. */
@Composable
private fun whoOf(s: Suggestion): String = Suggestions.who(s) ?: stringResource(sugKindLabel(s.kind))

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BandCard(s: Suggestion, now: Long, answer: (Suggestion, String, String?) -> Unit) {
    val small = V3.Body.copy(fontSize = 13.sp, lineHeight = 18.sp, color = V3.Tx2)
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp).testTag("avviso-${s.id}")) {
        Text("${whoOf(s)} · ${Durations.since(s.at, now)}", style = small, maxLines = 1, overflow = TextOverflow.Clip)
        Text(s.text, Modifier.padding(top = 2.dp), style = V3.Body.copy(fontSize = 15.5.sp, lineHeight = 22.sp))
        Suggestions.remedy(s)?.let { fix ->
            val label = stringResource(R.string.sug_remedy)
            Text(
                buildAnnotatedString { withStyle(SpanStyle(color = V3.Tx, fontWeight = FontWeight.Medium)) { append(label) }; append(" "); append(fix) },
                Modifier.padding(top = 6.dp), style = V3.Body.copy(fontSize = 14.sp, lineHeight = 20.sp, color = V3.Tx2),
            )
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val opts = Suggestions.options(s)
            if (opts.isEmpty()) Box(Modifier.testTag("avviso-accetta")) { V3Pill(stringResource(R.string.sug_accept), filled = true) { answer(s, "accept", null) } }
            else opts.forEach { o -> V3Pill(o) { answer(s, "choose", o) } }
            Box(Modifier.testTag("avviso-parliamone")) { V3Pill(stringResource(R.string.sug_discuss)) { answer(s, "discuss", null) } }
            Box(Modifier.testTag("avviso-scarta")) { SugText(stringResource(R.string.sug_discard)) { answer(s, "discard", null) } }
        }
    }
}
