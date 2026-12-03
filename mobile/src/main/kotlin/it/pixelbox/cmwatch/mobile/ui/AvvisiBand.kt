package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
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

/**
 * La fascia «Avvisi e suggerimenti» in cima alla home (app-avvisi-posizione-02-12, proposta B, la consigliata, 03/12; la scheda di scelta
 * resta aperta e con A l'avviso passa nella chat della sua sessione): le note «Heads up» di Claude Code (contratto 1.172) e i suggerimenti
 * della master, le stesse tre voci della scheda in Bacheca. La voce aperta è intera: chi la riguarda e da quanto, il testo, per una nota il
 * rimedio che Accetta le manda, e i tasti Accetta (il velo ambra dei Tasti B), Parliamone e Scarta; le altre sono righe, e un tocco su una
 * riga la apre lì. Una `choice` ha le sue opzioni al posto di Accetta. Come AvvisiBand.svelte. [onAnswer] riceve accept, discuss, discard
 * (Scarta: «never» per il relay, dopo 5 s con «Annulla», in MainActivity come Mai) o choose con l'opzione.
 *
 * Dal 03/12 (Franz, ritocchi della B) è la prima sottosezione di Sessioni, sotto la sua riga e sopra «Ti aspettano», e la sola casa dei
 * suggerimenti: in Bacheca non ci sono più, quindi qui «Altri N» mostra la coda intera. [open]/[onToggle]: la riga del titolo la chiude e
 * la apre con la freccia della riga Sessioni ([SectionArrow]); chiusa resta la riga col numero. Senza [onToggle] (i provini) è sempre aperta.
 */
@Composable
internal fun AvvisiBand(v: Suggestions.Visible, now: Long, onAnswer: (Suggestion, String, String?) -> Unit, openAtStart: String? = null, open: Boolean = true, onToggle: (() -> Unit)? = null) {
    // [openAtStart]: la voce aperta all'inizio, per i provini del tocco su una riga; nell'app la prima.
    var tapped by remember { mutableStateOf(openAtStart) }
    // «Altri N»: la coda intera, che prima stava in Bacheca.
    var every by remember { mutableStateOf(false) }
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
    val shown = (if (every) v.all else v.shown).filter { it.id !in leaving }
    if (shown.isEmpty()) return
    val opened = Suggestions.bandOpen(v.copy(shown = shown), tapped)
    val othersN = if (every) 0 else Suggestions.others(v)
    val bulb = ImageVector.vectorResource(R.drawable.ic_bulb)
    // Le misure del mockup della scelta (docs/mockup/2026-12-02-avvisi-posizione/avvisi.html, #B): la carta col filo ambra.
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(V3.S1).border(1.dp, lerp(V3.Line, V3.Wait, 0.4f), shape).testTag("avvisi-fascia")) {
        val head = Modifier.fillMaxWidth().then(if (onToggle != null) Modifier.handCursor().clickable(onClick = onToggle) else Modifier).testTag("avvisi-riga")
        // Chiusa, la riga col numero ha lo stesso respiro sopra e sotto; con la freccia il margine destro è quello delle righe del tabellone.
        Row(head.padding(start = 14.dp, end = if (onToggle != null) 10.dp else 14.dp, top = 11.dp, bottom = if (open) 4.dp else 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(bulb, null, Modifier.size(18.dp), tint = V3.Wait)
            Text(stringResource(R.string.notices_title), Modifier.weight(1f), style = V3.Name.copy(fontSize = 16.sp, lineHeight = 22.sp, color = V3.Wait), maxLines = 1, overflow = TextOverflow.Clip)
            Text(v.total.toString(), style = TextStyle(fontFamily = V3.Mono, fontSize = 13.sp, lineHeight = 18.sp, color = V3.Tx3))
            if (onToggle != null) SectionArrow(open)
        }
        if (open) {
            shown.forEachIndexed { i, s ->
                // Il filo divide le voci; la prima, sotto il titolo, non ne ha.
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
                if (s.id == opened) BandOpenItem(s, now, answer) else BandRow(s, now, bulb) { tapped = s.id }
            }
            if (othersN > 0) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
                Box(Modifier.padding(horizontal = 4.dp, vertical = 2.dp).testTag("avvisi-altri")) { SugText(stringResource(R.string.sug_others, othersN)) { every = true } }
            }
        }
    }
}

/** Chi riguarda la voce: la sessione di una nota; per un suggerimento della master il suo tipo. */
@Composable
private fun whoOf(s: Suggestion): String = Suggestions.who(s) ?: stringResource(sugKindLabel(s.kind))

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BandOpenItem(s: Suggestion, now: Long, answer: (Suggestion, String, String?) -> Unit) {
    val small = V3.Body.copy(fontSize = 13.sp, lineHeight = 18.sp, color = V3.Tx2)
    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp).testTag("avviso-${s.id}")) {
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

/** Una voce chiusa: la lampadina, il testo su due righe al massimo (tagliato senza «…»), chi e da quanto; il tocco la apre lì. */
@Composable
private fun BandRow(s: Suggestion, now: Long, bulb: ImageVector, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 11.dp).testTag("avviso-${s.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top,
    ) {
        Icon(bulb, null, Modifier.padding(top = 2.dp).size(18.dp), tint = V3.Tx2)
        Column(Modifier.weight(1f)) {
            Text(s.text, style = V3.Body.copy(fontSize = 15.sp, lineHeight = 21.sp), maxLines = 2, overflow = TextOverflow.Clip)
            Text("${whoOf(s)} · ${Durations.since(s.at, now)}", style = V3.Body.copy(fontSize = 13.sp, lineHeight = 18.sp, color = V3.Tx2), maxLines = 1, overflow = TextOverflow.Clip)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = V3.Tx3)
    }
}
