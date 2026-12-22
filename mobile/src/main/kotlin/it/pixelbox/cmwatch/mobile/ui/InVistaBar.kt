package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.AttentionQueue
import it.pixelbox.cmwatch.rules.InVista
import it.pixelbox.cmwatch.rules.TiAspetta
import kotlinx.coroutines.delay

/**
 * La richiesta aperta di questa sessione, fissa sopra il campo (app-richiesta-in-vista-22-12): il testo intero di cosa fare e il suo tasto.
 * Una sola alla volta; le altre restano in «Per te», e la riga sotto le conta. Fatta o chiusa, la fascia se ne va. Gemello di InVista.svelte.
 */
@Composable
internal fun InVistaBar(items: List<InVista.Item>, now: Long, onDone: (AttentionQueue.Done) -> Unit, onOpen: (String) -> Unit, onMore: (() -> Unit)?, onQuestion: () -> Unit = {}) {
    val first = items.firstOrNull() ?: return
    val shape = RoundedCornerShape(16.dp)
    val head = stringResource(when (first.kind) { InVista.Kind.QUESTION -> R.string.pin_question; InVista.Kind.NEEDS_YOU -> R.string.pin_needs; InVista.Kind.OK -> R.string.pin_ok; InVista.Kind.CHOICE -> R.string.pin_choice })
    val info = listOfNotNull(first.since.takeIf { it > 0 }?.let { TiAspetta.age(maxOf(0L, now - it)) }, first.expiresAt?.takeIf { first.kind != InVista.Kind.QUESTION }?.let { expiryText(it, now) }).joinToString(" · ")
    Row(
        Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp).fillMaxWidth().testTag("richiesta-in-vista").semantics { liveRegion = LiveRegionMode.Assertive }
            .clip(shape).background(V3.Wait.copy(alpha = .14f).compositeOver(V3.S2)).border(1.dp, V3.Wait.copy(alpha = .6f), shape)
            .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.PanTool, null, tint = V3.Wait, modifier = Modifier.padding(top = 1.dp).size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(head, style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp), color = V3.Tx)
            if (info.isNotEmpty()) Text(info, style = TextStyle(fontFamily = V3.Sans, fontSize = 13.sp, lineHeight = 18.sp), color = V3.Tx2)
            if (first.kind == InVista.Kind.QUESTION) first.expiresAt?.let { Countdown(it) }
            Text(first.text, style = TextStyle(fontFamily = V3.Sans, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, lineHeight = 22.sp), color = V3.Tx)
            if (items.size > 1 && onMore != null) Text(
                pluralStringResource(R.plurals.pin_more, items.size - 1, items.size - 1),
                style = TextStyle(fontFamily = V3.Sans, fontSize = 13.sp, lineHeight = 18.sp, textDecoration = TextDecoration.Underline), color = V3.Tx2,
                modifier = Modifier.clickable(onClick = onMore).padding(vertical = 6.dp),
            )
        }
        val done = first.done
        val wid = first.wid
        // Il velo ambra del tasto sta sul fondo pieno, non sopra quello della fascia: di giorno il testo scendeva a 3,85:1.
        Box(Modifier.align(Alignment.CenterVertically)) {
            if (first.kind == InVista.Kind.QUESTION) V3Pill(stringResource(R.string.pin_answer), filled = true, base = V3.S2) { onQuestion() }
            else if (done != null) V3Pill(stringResource(R.string.attention_done), filled = true, base = V3.S2) { onDone(done) }
            else if (wid != null) V3Pill(stringResource(R.string.pin_open), filled = true, base = V3.S2) { onOpen(wid) }
        }
    }
}

/** L'ora in secondi per il conto alla rovescia; ferma negli screenshot. */
internal val LocalEpoch = staticCompositionLocalOf<() -> Long> { { System.currentTimeMillis() / 1000 } }

/** Contratto 1.181: Claude Code blocca da solo la richiesta a `at`; i secondi scorrono qui, senza aspettare lo stato. */
@Composable
internal fun Countdown(at: Long) {
    val clock = LocalEpoch.current
    var now by remember(at) { mutableLongStateOf(clock()) }
    LaunchedEffect(at) { while (now < at) { delay(1_000); now = clock() } }
    Text(
        stringResource(R.string.pin_blocks, InVista.countdown(at, now)), modifier = Modifier.testTag("domanda-scade"), color = V3.Wait,
        style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum"),
    )
}
