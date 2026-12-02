package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.contract.Durations
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Elsewhere
import it.pixelbox.cmwatch.rules.Kpi
import it.pixelbox.cmwatch.rules.StrongAlert

/**
 * La tendina della quarta icona, le altre sessioni (app-header-altre-sessioni-02-12, proposta E scelta da Franz il 02/12 alle 23:28, «ok
 * finestre sovrapposte»): nel riquadro le sessioni che ti aspettano, la più vecchia in alto, ognuna col suo Rispondi; senza, il turno finito
 * altrove con Apri. Fa quello che prima della riga di icone faceva l'avviso sotto la barra (ElsewherePill). [onOpen] riceve il nome della
 * sessione da aprire. Una sessione che lo stato non conosce più non ha riga.
 */
@Composable
internal fun OtherSessionsShade(alert: Elsewhere.Alert, sessions: List<Session>, now: Long, onOpen: (String) -> Unit) {
    val rows: List<Pair<Session, Boolean>> = when (alert) {
        is Elsewhere.Waiting -> alert.sessions.mapNotNull { n -> sessions.firstOrNull { o -> o.name == n }?.let { o -> o to true } }
        is Elsewhere.Finished -> listOfNotNull(sessions.firstOrNull { o -> o.name == alert.session }?.let { o -> o to false })
    }
    if (rows.isEmpty()) return
    // Il riquadro come quelli della tendina di Per te (14 dp, S1, il filo): le righe divise da un filo.
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(V3.S1).border(1.dp, V3.Line, shape).testTag("altre-sessioni")) {
        rows.forEachIndexed { i, (o, waiting) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
            OtherSessionRow(o, now, i, waiting) { onOpen(o.name) }
        }
    }
}

/**
 * Una riga: il pallino della sessione col suo segno (il fumetto se ti aspetta), il nome e sotto, in ambra, da quanto ti aspetta, poi la
 * domanda o il motivo; per un turno finito «Ha finito» e l'esito. A destra Rispondi o Apri, tonale: il pieno della schermata resta al campo.
 * [i] è il posto nella tendina, per la cascata d'entrata.
 */
@Composable
private fun OtherSessionRow(o: Session, now: Long, i: Int, waiting: Boolean, onOpen: () -> Unit) {
    val head = if (waiting) Durations.since(Kpi.waitingSince(o) ?: o.since, now) else stringResource(R.string.others_finished)
    val tail = (if (waiting) o.question?.text ?: StrongAlert.stop(o)?.text else o.outcome?.short)
        ?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { t -> t.isNotEmpty() }
    val line = buildAnnotatedString {
        withStyle(SpanStyle(color = if (waiting) V3.Wait else V3.Tx2)) { append(head) }
        if (tail != null) append(" · $tail")
    }
    Row(
        Modifier.fillMaxWidth().tendinaRow(i).padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp).testTag("altra-sessione-${o.name}"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SessionBadge(o, 28.dp)
        Column(Modifier.weight(1f)) {
            Text(o.name, style = V3.Name, color = V3.Tx, maxLines = 1, overflow = TextOverflow.Clip)
            Text(line, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = V3.Sans), color = V3.Tx2, maxLines = 2, overflow = TextOverflow.Clip)
        }
        V3Pill(stringResource(if (waiting) R.string.elsewhere_reply else R.string.elsewhere_open)) { onOpen() }
    }
}
