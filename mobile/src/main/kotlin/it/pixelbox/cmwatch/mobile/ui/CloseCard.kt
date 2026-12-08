package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.mobile.R

/*
 * La chiusura di una sessione, una struttura sola dalla domanda all'esito (app-chiudi-scheda-20-11, Franz 20/11 19:08: bozza C,
 * «va bene c ma non voglio il tasto bianco»). Nella pagina la carta prende il posto del campo di scrittura, senza velo; nella card
 * della home gli stessi testi e gli stessi tasti stanno dentro la card. I tasti: l'azione principale col velo e il bordo ambra
 * (i «Tasti B» di V3Pill e MiniButton, app-sessioni-compatte-06-11), gli altri tonali; una riga intera ciascuno, mai a capo.
 */

/** Le due metà stanno affiancate solo se ognuna entra intera nella sua metà; altrimenti vanno in colonna, a ogni misura del testo. */
internal fun closePairFits(a: Int, b: Int, gap: Int, max: Int): Boolean = maxOf(a, b) * 2 + gap <= max

internal enum class CloseKeyKind { MAIN, TONAL, DANGER }

@Composable
internal fun CloseKey(text: String, kind: CloseKeyKind, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val press = remember { MutableInteractionSource() }
    val main = kind == CloseKeyKind.MAIN
    val fg = when (kind) { CloseKeyKind.MAIN -> V3.Wait; CloseKeyKind.DANGER -> V3.Red; CloseKeyKind.TONAL -> V3.Tx }
    Surface(
        onClick = onClick, interactionSource = press, modifier = modifier.heightIn(min = 48.dp).pressScale(press), shape = pressShape(press),
        color = if (main) V3.Wait.copy(alpha = 0.14f) else V3.S3, contentColor = fg,
        border = if (main) BorderStroke(1.dp, V3.Wait.copy(alpha = 0.6f)) else null,
    ) {
        Box(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), contentAlignment = Alignment.Center) {
            Text(text, style = V3.Name.copy(fontSize = 16.sp, lineHeight = 20.sp, color = fg), maxLines = 1, softWrap = false)
        }
    }
}

/** Due tasti a metà, o uno sopra l'altro quando uno dei due non entra nella sua metà ([closePairFits]). */
@Composable
internal fun CloseKeyPair(first: @Composable () -> Unit, second: @Composable () -> Unit, modifier: Modifier = Modifier) =
    Layout({ first(); second() }, modifier.fillMaxWidth().testTag("close-pair")) { ms, c ->
        val gap = 8.dp.roundToPx()
        val max = c.maxWidth
        val half = (max - gap) / 2
        if (closePairFits(ms[0].maxIntrinsicWidth(Constraints.Infinity), ms[1].maxIntrinsicWidth(Constraints.Infinity), gap, max)) {
            val a = ms[0].measure(Constraints.fixedWidth(half)); val b = ms[1].measure(Constraints.fixedWidth(half))
            layout(max, maxOf(a.height, b.height)) { a.place(0, 0); b.place(half + gap, 0) }
        } else {
            val a = ms[0].measure(Constraints.fixedWidth(max)); val b = ms[1].measure(Constraints.fixedWidth(max))
            layout(max, a.height + gap + b.height) { a.place(0, 0); b.place(0, a.height + gap) }
        }
    }

/** La carta della pagina: il campo di scrittura diventa questa carta, poi torna campo o porta alla home. */
@Composable
internal fun CloseCardFrame(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Surface(
    modifier.widthIn(max = 560.dp).fillMaxWidth().testTag("close-card"), shape = RoundedCornerShape(20.dp), color = V3.S2,
    border = BorderStroke(1.dp, V3.Line), shadowElevation = 8.dp,
) {
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

@Composable
internal fun CloseTitle(text: String) = Text(text, style = V3.Name.copy(fontSize = 21.sp, lineHeight = 25.sp, color = V3.Tx))

@Composable
internal fun CloseLine(text: String, color: androidx.compose.ui.graphics.Color = V3.Tx2) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)

/** La sessione è aperta anche in una finestra sul PC: si dice prima, ed è un'informazione, non un divieto (supervisor-chiudi-attaccate-20-11). */
@Composable
internal fun CloseAttachedNote() = Surface(Modifier.fillMaxWidth().padding(top = 6.dp).testTag("close-attached"), shape = RoundedCornerShape(14.dp), color = V3.S3) {
    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Rounded.Computer, null, tint = V3.Busy, modifier = Modifier.size(20.dp))
        Column {
            Text(stringResource(R.string.close_attached), style = MaterialTheme.typography.bodyMedium, color = V3.Tx)
            Text(stringResource(R.string.close_attached_line), style = MaterialTheme.typography.bodySmall, color = V3.Tx2)
        }
    }
}

/** I tasti della domanda: con [save] «Salva e chiudi» (contratto 1.155) e sotto «Lascia aperta» e «Chiudi senza salvare». */
@Composable
internal fun CloseAskKeys(save: Boolean, closeLabel: String, onKeep: () -> Unit, onClose: (save: Boolean) -> Unit) =
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (save) {
            CloseKey(stringResource(R.string.close_save), CloseKeyKind.MAIN, { onClose(true) }, Modifier.fillMaxWidth())
            CloseKeyPair(
                { CloseKey(stringResource(R.string.close_keep), CloseKeyKind.TONAL, onKeep) },
                { CloseKey(stringResource(R.string.close_no_save), CloseKeyKind.DANGER, { onClose(false) }) },
            )
        } else CloseKeyPair(
            { CloseKey(stringResource(R.string.close_keep), CloseKeyKind.TONAL, onKeep) },
            { CloseKey(closeLabel, CloseKeyKind.DANGER, { onClose(false) }) },
        )
    }

/** La domanda prima di chiudere [s]: nella pagina col titolo e cosa succede; nella card ([inCard]) la riga breve. */
@Composable
internal fun CloseAskBody(s: Session, save: Boolean, onKeep: () -> Unit, onClose: (save: Boolean) -> Unit, inCard: Boolean = false) {
    if (inCard) CloseLine(stringResource(if (save) R.string.close_inline_save else R.string.close_inline))
    else {
        CloseTitle(stringResource(R.string.close_title, s.name))
        CloseLine(closeStateLine(s))
    }
    // app-chiudi-sessioni-ferme-26-11: Chiudi non si offre solo con Franz al PC su quella sessione (`at_pc`) o con `close_preview` →
    // `blocked_by` busy, question, background o gone; una sessione ferma con la finestra aperta (`attached`) si chiude. Il motivo e
    // «Lascia aperta».
    val preview = LocalClosePreview.current
    var blocked by androidx.compose.runtime.remember(s.name) { androidx.compose.runtime.mutableStateOf<String?>(null) }
    // app-chiudi-subito-02-12 (contratto 1.170): «Chiudi subito» per una sessione al lavoro o ferma su una domanda, se il relay lo prende
    // (close_preview → modes con immediate), dopo la conferma; per una sessione ferma niente tasto nuovo.
    var nowOk by androidx.compose.runtime.remember(s.name) { androidx.compose.runtime.mutableStateOf(false) }
    var nowAsk by androidx.compose.runtime.remember(s.name) { androidx.compose.runtime.mutableStateOf(false) }
    val closeNow = LocalCloseNow.current
    androidx.compose.runtime.LaunchedEffect(s.name, preview) {
        val p = preview?.invoke(listOf(s.name))
        blocked = p?.sessions?.firstOrNull { it.name == s.name }?.blockedBy
        nowOk = p?.immediate == true
    }
    val showNow = nowOk && closeNow != null && (blocked == "busy" || blocked == "question" || s.state == it.pixelbox.cmwatch.contract.SessionState.BUSY)
    if (showNow && nowAsk) { CloseNowAsk(s.name, inCard, onCancel = { nowAsk = false }, onClose = { nowAsk = false; closeNow!!(s.name) }); return }
    if (!it.pixelbox.cmwatch.rules.VociAssenti.close(s, blocked)) {
        CloseBlockedNote(if (s.atPc) "at_pc" else blocked)
        Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CloseKey(stringResource(R.string.close_keep), CloseKeyKind.TONAL, onKeep, Modifier.fillMaxWidth())
            if (showNow) CloseKey(stringResource(R.string.close_now), CloseKeyKind.DANGER, { nowAsk = true }, Modifier.fillMaxWidth().testTag("chiudi-subito"))
        }
        return
    }
    if (!inCard) Text(stringResource(if (save) R.string.close_what_save else R.string.close_what), style = MaterialTheme.typography.bodyMedium, color = V3.Tx2, modifier = Modifier.padding(top = 8.dp))
    CloseAskKeys(save, if (inCard) stringResource(R.string.cleanup_close_short) else stringResource(R.string.cleanup_close, s.name), onKeep, onClose)
    if (showNow) CloseKey(stringResource(R.string.close_now), CloseKeyKind.DANGER, { nowAsk = true }, Modifier.fillMaxWidth().padding(top = 8.dp).testTag("chiudi-subito"))
}

/** La conferma di «Chiudi subito» (app-chiudi-subito-02-12): «Chiudere <nome> subito?», cosa succede, Annulla e il tasto pericoloso. */
@Composable
internal fun CloseNowAsk(name: String, inCard: Boolean, onCancel: () -> Unit, onClose: () -> Unit) {
    if (inCard) CloseLine(stringResource(R.string.close_now_ask, name), V3.Tx) else CloseTitle(stringResource(R.string.close_now_ask, name))
    Text(stringResource(R.string.close_now_what), style = MaterialTheme.typography.bodyMedium, color = V3.Tx2)
    CloseKeyPair(
        { CloseKey(stringResource(R.string.close_force_cancel), CloseKeyKind.TONAL, onCancel) },
        { CloseKey(stringResource(R.string.close_now), CloseKeyKind.DANGER, onClose, Modifier.testTag("chiudi-subito-si")) },
        Modifier.padding(top = 12.dp),
    )
}

/**
 * app-doppioni-08-12 (contratto 1.174, Franz 08/12 16:43): la conferma di «Chiudi il doppione» nella scheda: «Chiudere il doppione
 * <nome>?», chi resta aperta, «Lascia aperta» e il tasto pericoloso.
 */
@Composable
internal fun CloseDupAsk(name: String, of: String, onCancel: () -> Unit, onClose: () -> Unit) =
    Column(Modifier.fillMaxWidth().testTag("doppione-conferma"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CloseLine(stringResource(R.string.dup_close_ask, name), V3.Tx)
        Text(stringResource(R.string.dup_close_what, of), style = MaterialTheme.typography.bodyMedium, color = V3.Tx2)
        CloseKeyPair(
            { CloseKey(stringResource(R.string.close_keep), CloseKeyKind.TONAL, onCancel) },
            { CloseKey(stringResource(R.string.dup_close), CloseKeyKind.DANGER, onClose, Modifier.testTag("chiudi-doppione-si")) },
            Modifier.padding(top = 6.dp),
        )
    }

/** «Chiudi il doppione» (contratto 1.174): manda close_duplicate e dice l'esito del relay; null senza l'op. */
val LocalCloseDuplicate = androidx.compose.runtime.staticCompositionLocalOf<((String) -> Unit)?> { null }

/** «Chiudi subito» di una sessione (contratto 1.170): manda `close` con when immediate; null senza l'op. */
val LocalCloseNow = androidx.compose.runtime.staticCompositionLocalOf<((String) -> Unit)?> { null }

/** La lettura `close_preview` del Chiudi (contratto 1.161); null senza l'op. */
val LocalClosePreview = androidx.compose.runtime.staticCompositionLocalOf<(suspend (List<String>) -> it.pixelbox.cmwatch.rules.CloseFinished.Preview?)?> { null }

/** Perché Chiudi non c'è: Franz al PC su quella sessione (`at_pc`), o il `blocked_by` di close_preview. */
@Composable
internal fun CloseBlockedNote(reason: String?) = Surface(Modifier.fillMaxWidth().padding(top = 6.dp).testTag("close-blocked"), shape = RoundedCornerShape(14.dp), color = V3.S3) {
    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Rounded.Computer, null, tint = V3.Busy, modifier = Modifier.size(20.dp))
        Column {
            Text(stringResource(when (reason) { "busy" -> R.string.close_stop_busy; "question" -> R.string.close_stop_question; "gone" -> R.string.close_stop_gone; "background" -> R.string.close_stop_background; else -> R.string.close_stop_attached }), style = MaterialTheme.typography.bodyMedium, color = V3.Tx)
            Text(stringResource(R.string.close_stop_line), style = MaterialTheme.typography.bodySmall, color = V3.Tx2)
        }
    }
}

/**
 * Il Chiudi rifiutato dal PC, col motivo in italiano, una volta sola (app-chiudi-esito-04-11; senza più lo snackbar sotto). Si
 * può armare (contratto 1.120): «Chiudi quando finisce» è l'azione principale, «Chiudi comunque» chiede conferma qui.
 */
@Composable
internal fun CloseRefusedBody(name: String, why: String, onArm: ((String) -> Unit)?, onDismiss: () -> Unit, inCard: Boolean = false) {
    var forceAsk by remember(name, why) { mutableStateOf(false) }
    // app-chiudi-subito-02-12 (contratto 1.170): rifiutata perché al lavoro, anche «Chiudi subito» se il relay lo prende, dopo la conferma.
    var nowAsk by remember(name, why) { mutableStateOf(false) }
    var nowOk by remember(name) { mutableStateOf(false) }
    val preview = LocalClosePreview.current
    androidx.compose.runtime.LaunchedEffect(name, preview, onArm != null) { nowOk = onArm != null && preview?.invoke(listOf(name))?.immediate == true }
    if (nowAsk && onArm != null) CloseNowAsk(name, inCard, onCancel = { nowAsk = false }, onClose = { nowAsk = false; onArm("immediate") })
    else if (forceAsk && onArm != null) {
        if (inCard) CloseLine(stringResource(R.string.close_force_ask, name), V3.Tx) else CloseTitle(stringResource(R.string.close_force_ask, name))
        Text(stringResource(R.string.close_force_what), style = MaterialTheme.typography.bodyMedium, color = V3.Tx2)
        CloseKeyPair(
            { CloseKey(stringResource(R.string.close_force_cancel), CloseKeyKind.TONAL, { forceAsk = false }) },
            { CloseKey(stringResource(R.string.close_force), CloseKeyKind.DANGER, { forceAsk = false; onArm("force") }) },
            Modifier.padding(top = 12.dp),
        )
    } else {
        if (inCard) CloseLine(stringResource(R.string.splash_refused, name), V3.Wait) else CloseTitle(stringResource(R.string.splash_refused, name))
        // app-play-lettura-ovunque-27-11: il motivo del PC col ▶ accanto se va oltre una riga.
        LongText(why, style = MaterialTheme.typography.bodyMedium, color = if (inCard) V3.Tx2 else V3.Tx)
        if (onArm != null) Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CloseKey(stringResource(R.string.close_after), CloseKeyKind.MAIN, { onArm("after") }, Modifier.fillMaxWidth())
            CloseKeyPair(
                { CloseKey(stringResource(R.string.close_keep), CloseKeyKind.TONAL, onDismiss) },
                { CloseKey(stringResource(R.string.close_force), CloseKeyKind.DANGER, { forceAsk = true }) },
            )
            if (nowOk) CloseKey(stringResource(R.string.close_now), CloseKeyKind.DANGER, { nowAsk = true }, Modifier.fillMaxWidth().testTag("chiudi-subito"))
        } else CloseKey(stringResource(R.string.splash_refused_ok), CloseKeyKind.MAIN, onDismiss, Modifier.fillMaxWidth().padding(top = 12.dp))
    }
}
