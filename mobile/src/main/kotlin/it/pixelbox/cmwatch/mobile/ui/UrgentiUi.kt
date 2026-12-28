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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.PerTe
import it.pixelbox.cmwatch.rules.TieniPremuto
import it.pixelbox.cmwatch.rules.Urgenti

/** Bacheca aperta per un'urgente non ancora vista (app-schede-urgenti-28-12); [shut]: chiusa a mano, resta chiusa fino alla prossima. */
class UrgentFold(val open: Boolean, val shut: () -> Unit)

fun urgentFold(boxes: SessionBoxes, groups: List<PerTe.Gruppo>): UrgentFold {
    val keys = groups.flatMap { g -> g.voci.filter { v -> v.wait.urgency != null }.map { v -> v.key } }
    val kind = it.pixelbox.cmwatch.rules.Riquadri.Kind.PERTE
    return UrgentFold(boxes.isOpen(Urgenti.BOX, kind, keys)) { boxes.toggle(Urgenti.BOX, kind, keys) }
}

/** «albo, aperta da 30 ore. Consiglio: approva, si può annullare»; nella sua sessione comincia da «Aperta». */
@Composable
internal fun urgentOpenText(v: PerTe.Voce, now: Long, session: String?): String {
    val o = Urgenti.openFor(now - v.since)
    val open = pluralStringResource(
        when (o.unit) { Urgenti.Span.MIN -> R.plurals.urgent_open_min; Urgenti.Span.HOUR -> R.plurals.urgent_open_h; Urgenti.Span.DAY -> R.plurals.urgent_open_g }, o.n.toInt(), o.n.toInt(),
    )
    val head = if (session != null) "$session, $open" else open.replaceFirstChar { it.uppercase() }
    val a = v.advice ?: return head
    val what = a.option ?: stringResource(if (a.approve == true) R.string.urgent_approve else R.string.urgent_reject)
    val undo = when (Urgenti.undoOf(a, v.wait.card?.undo)) {
        Urgenti.Undo.YES -> stringResource(R.string.urgent_undo_yes)
        Urgenti.Undo.PARTLY -> stringResource(R.string.urgent_undo_partly)
        Urgenti.Undo.NO -> stringResource(R.string.urgent_undo_no)
        null -> null
    }
    return "$head. ${stringResource(R.string.urgent_advice, what)}" + (undo?.let { ", $it" } ?: "")
}

/**
 * app-schede-urgenti-28-12 (contratto 1.193; disegno idea-6, secondo riquadro), come Urgente.svelte: la fascia «Urgente» in cima a «Per
 * te», in home e nella sessione. Ogni scheda: l'icona del motivo, il titolo, cosa succede intanto in parole semplici, da quanto è aperta
 * col consiglio, e i tasti: la risposta (o un tasto per opzione, come in [VoceRow]) e «Dettagli», che apre la scheda. I testi vanno a capo
 * interi: una riga tagliata nasconderebbe proprio il motivo dell'urgenza. Il rosso non è mai solo: c'è la parola, e ogni motivo ha icona e
 * nome. Il tasto pieno è uno, quello della più vecchia. [flat]: dentro un blocco che ha già il suo bordo.
 */
@Composable
internal fun UrgentCards(
    items: List<PerTe.Bloccante>, now: Long, onOpen: (PerTe.Voce) -> Unit, onMain: (PerTe.Voce, PerTe.Main?) -> Unit, flat: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().then(if (flat) Modifier else Modifier.clip(shape).background(V3.S1).border(1.dp, V3.Line, shape)).testTag("per-te-urgenti"),
    ) {
        Row(
            Modifier.fillMaxWidth().background(V3.Red.copy(alpha = 0.20f).compositeOver(V3.S2)).heightIn(min = 48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(V3.Red))
            Text(stringResource(R.string.urgent_title), style = V3.Name.copy(fontSize = 16.sp), maxLines = 1, softWrap = false)
            Text(pluralStringResource(R.plurals.per_te_group_n, items.size, items.size), style = V3.Small.copy(fontSize = 13.sp, color = V3.Tx.copy(alpha = 0.8f)), maxLines = 1, softWrap = false)
        }
        items.forEachIndexed { i, b -> key(b.voce.key) {
            if (i > 0) HorizontalDivider(color = V3.Line)
            UrgentCard(b, now, first = i == 0, onOpen, onMain)
        } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UrgentCard(b: PerTe.Bloccante, now: Long, first: Boolean, onOpen: (PerTe.Voce) -> Unit, onMain: (PerTe.Voce, PerTe.Main?) -> Unit) {
    val v = b.voce
    val u = v.wait.urgency ?: return
    val tag = "urgente-${v.key}"
    val (icon, name) = when (Urgenti.reasonOf(u)) {
        Urgenti.Reason.FALLA -> Icons.Outlined.LockOpen to R.string.urgent_falla
        Urgenti.Reason.FERMO -> Icons.Outlined.CloudOff to R.string.urgent_fermo
        Urgenti.Reason.SCADENZA -> Icons.Outlined.Schedule to R.string.urgent_scadenza
        Urgenti.Reason.ALTRO -> Icons.Outlined.WarningAmber to R.string.urgent_title
    }
    val hot = if (first) HoldTone.FULL else HoldTone.AMBER
    Row(
        Modifier.fillMaxWidth().handCursor().clickable(role = Role.Button) { onOpen(v) }.testTag(tag).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(V3.Red.copy(alpha = 0.14f).compositeOver(V3.S1)), contentAlignment = Alignment.Center) {
            Icon(icon, stringResource(name), tint = V3.Red, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(v.title, style = V3.Name)
            Text(u.meanwhile, style = V3.Small.copy(fontSize = 14.sp, lineHeight = 19.sp, color = V3.Tx2))
            Text(urgentOpenText(v, now, b.session), style = V3.Small.copy(fontSize = 13.5.sp, lineHeight = 18.sp, color = V3.Wait), modifier = Modifier.padding(top = 6.dp))
            WaitThumbs(v.wait, Modifier.padding(top = 8.dp), half = true)
            FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Con le opzioni un tasto ciascuna, al posto del principale: sarebbe la stessa scelta due volte.
                if (v.picks.isNotEmpty()) v.picks.forEach { p -> key(p.index) {
                    UrgentButton(p.label, if (p.recommended) hot else HoldTone.GREY, p.tap, "$tag-${p.letter}", stringResource(R.string.scelta_pick_desc, p.letter, p.label.removePrefix("${p.letter} · "))) { onMain(v, p.main) }
                } }
                else v.main?.let { m -> UrgentButton(Urgenti.mainLabel(v), hot, m.tap, "$tag-tasto") { onMain(v, m) } }
                VoceButton(stringResource(R.string.urgent_details), hot = false, tag = "$tag-dettagli") { onOpen(v) }
            }
        }
    }
}

/** Un tasto della scheda urgente: [tap] col finale del cerchio verde (un ok a un tocco), se no apre la scheda. */
@Composable
private fun UrgentButton(label: String, tone: HoldTone, tap: Boolean, tag: String, a11y: String? = null, onClick: () -> Unit) {
    if (tap) HoldButton(label, onDone = onClick, mode = TieniPremuto.Mode.TAP, tone = tone, form = HoldForm.MINI, a11y = a11y, said = stringResource(R.string.hold_said_ok), tag = tag)
    else if (tone == HoldTone.FULL) Text(
        label, style = V3.Name.copy(fontSize = 15.sp, color = V3.Bg), maxLines = 1, softWrap = false,
        modifier = Modifier.clip(CircleShape).background(V3.Wait).handCursor().clickable(role = Role.Button, onClick = onClick).testTag(tag).heightIn(min = 36.dp).padding(horizontal = 14.dp, vertical = 8.dp),
    )
    else VoceButton(label, hot = tone == HoldTone.AMBER, tag = tag, onClick = onClick)
}
