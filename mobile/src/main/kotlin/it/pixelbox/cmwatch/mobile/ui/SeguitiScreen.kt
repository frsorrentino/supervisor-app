package it.pixelbox.cmwatch.mobile.ui

import it.pixelbox.cmwatch.rules.ItemRows
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.contract.AltroveRun
import it.pixelbox.cmwatch.contract.RimastoItem
import it.pixelbox.cmwatch.contract.SeguitiPage
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.DayArticle
import it.pixelbox.cmwatch.rules.Seguiti

/**
 * «Da seguire» (contratto 1.102, fase B del programma del 01/11): rimasto_indietro, stesso_difetto e promemoria in una pagina. `onAction` è il tocco
 * (`action`, `product`, `key`): allinea e ok su una voce, remind_remove su un promemoria. Quello che non si sa resta detto come non saputo.
 */
@Composable
fun SeguitiScreen(page: SeguitiPage?, failed: Boolean, onBack: () -> Unit, onAction: (String, String?, String) -> Unit, onLavori: () -> Unit, onMaster: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Cm.bg).systemBarsPadding().verticalScroll(rememberScrollState()).testTag("seguiti").padding(start = 12.dp, end = 12.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), tint = Cm.text) }
            Text(stringResource(R.string.seguiti_title), style = MaterialTheme.typography.titleLarge, color = Cm.text)
        }
        SeguitiBody(page, failed, onAction, onLavori, onMaster)
    }
}

/** Il corpo, in home si apre sul posto. */
@Composable
fun SeguitiBody(page: SeguitiPage?, failed: Boolean, onAction: (String, String?, String) -> Unit, onLavori: () -> Unit, onMaster: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Note(stringResource(R.string.seguiti_intro))
        if (failed) Note(stringResource(R.string.seguiti_read_failed))
        if (page == null) { if (!failed) Note(stringResource(R.string.prove_loading)); return@Column }
        Heading(stringResource(R.string.seguiti_rimasto))
        if (page.rimasto.isEmpty()) Note(stringResource(R.string.seguiti_rimasto_empty))
        // Le voci come righe (app-richiede-te-righe-02-11): il tocco apre la scheda coi tasti.
        val rim = Seguiti.ordered(page.rimasto)
        ItemList(rim.map { ItemRows.rimasto(it) }, "seguito") { r -> rim.firstOrNull { x -> ItemRows.rimasto(x).key == r.key }?.let { RimastoCard(it, onAction) } }
        Heading(stringResource(R.string.seguiti_altrove))
        if (page.altrove.isEmpty()) Note(stringResource(R.string.seguiti_altrove_empty))
        ItemList(page.altrove.map { ItemRows.altrove(it) }, "altrove") { r -> page.altrove.firstOrNull { x -> "a-${x.id}" == r.key }?.let { AltroveCard(it, onLavori) } }
        Heading(stringResource(R.string.seguiti_promemoria))
        if (page.promemoria.isEmpty()) Note(stringResource(R.string.seguiti_promemoria_empty))
        ItemList(page.promemoria.map { ItemRows.promemoria(it) }, "promemoria") { r -> page.promemoria.firstOrNull { x -> "p-${x.id}" == r.key }?.let { p ->
            Card {
                Text(when {
                    p.atTime != null -> DayArticle.elide(stringResource(R.string.seguiti_at_time, Seguiti.whenText(p.atTime!!)))
                    else -> stringResource(R.string.seguiti_until)
                }, style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
                p.expiresAt?.let { Text(DayArticle.elide(stringResource(R.string.seguiti_expires, Seguiti.whenText(it))), style = MaterialTheme.typography.bodyMedium, color = Cm.text2) }
                var gone by androidx.compose.runtime.remember(p.id) { androidx.compose.runtime.mutableStateOf(false) }
                TextButton(onClick = { gone = true; onAction("remind_remove", null, p.id) }, enabled = !gone, modifier = Modifier.align(Alignment.End)) { Text((if (gone) "✓ " else "") + stringResource(R.string.seguiti_remove)) }
            }
        } }
        Note(stringResource(R.string.seguiti_add_hint))
        TextButton(onClick = onMaster, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.seguiti_write_master)) }
        if (page.promemoriaScattati.isNotEmpty()) {
            Heading(stringResource(R.string.seguiti_fired_title))
            page.promemoriaScattati.forEach { p ->
                Boxed {
                    LongText(p.text, style = MaterialTheme.typography.bodyLarge, color = Cm.text)
                    p.at?.let { Text(DayArticle.elide(stringResource(if (Seguiti.fired(p)) R.string.seguiti_fired else R.string.seguiti_expired, Seguiti.whenText(it))), style = MaterialTheme.typography.bodyMedium, color = Cm.text2) }
                }
            }
        }
    }
}

@Composable private fun Heading(t: String) = Text(t, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = Cm.text, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
@Composable private fun Note(t: String) = Text(t, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, modifier = Modifier.padding(horizontal = 4.dp))
/** Dentro una riga aperta: niente fondo, la riga lo dà già (app-richiede-te-righe-02-11). Le schede scattate restano schede. */
@Composable private fun Card(content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
@Composable private fun Boxed(content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cm.surfaceLow).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RimastoCard(i: RimastoItem, onAction: (String, String?, String) -> Unit) = Card {
    Text(listOfNotNull(i.product, i.where?.takeIf { it.isNotBlank() }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
    Text(when (Seguiti.age(i)) {
        Seguiti.Age.ALIGNED -> stringResource(R.string.seguiti_aligned)
        Seguiti.Age.BEHIND -> when {
            Seguiti.changedPaths(i) != null -> stringResource(R.string.seguiti_behind_paths, Seguiti.changedPaths(i)!!)
            Seguiti.why(i) == Seguiti.Why.CHECK -> stringResource(R.string.seguiti_behind_check)
            else -> stringResource(R.string.seguiti_behind)
        }
        Seguiti.Age.UNKNOWN -> stringResource(when (Seguiti.why(i)) {
            Seguiti.Why.NO_GIT -> R.string.seguiti_unknown_no_git
            Seguiti.Why.NO_PROJECT -> R.string.seguiti_unknown_no_project
            Seguiti.Why.CHECK_TIMEOUT -> R.string.seguiti_unknown_timeout
            else -> R.string.seguiti_unknown
        })
    }, style = MaterialTheme.typography.bodyMedium, color = Cm.text)
    Text(if (i.alignedVersion != null || i.alignedAt != null) stringResource(R.string.seguiti_last_aligned, listOfNotNull(i.alignedVersion, i.alignedAt?.let { Seguiti.whenText(it) }).joinToString(", ")) else stringResource(R.string.seguiti_never_aligned), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
    i.task?.let { Text(stringResource(R.string.seguiti_task, it), style = MaterialTheme.typography.bodyMedium, color = Cm.text2) }
    if (Seguiti.canAccept(i) || Seguiti.canResume(i)) FlowRow(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // Franz 02/11 15:38 (app-feedback-azioni-02-11): il tasto toccato diventa la conferma finché la scheda cambia.
        var tapped by androidx.compose.runtime.remember(i.product, i.key, i.alignedAt, i.task) { androidx.compose.runtime.mutableStateOf<String?>(null) }
        if (Seguiti.canAccept(i)) ConfirmButton(stringResource(R.string.seguiti_accept), confirmed = tapped == "ok", enabled = tapped == null, faded = tapped == Seguiti.RESUME, outlined = true) { tapped = "ok"; onAction("ok", i.product, i.key) }
        // app-riprendi-tasto-28-11: «Riprendi» sempre; dal contratto 1.166 l'action «riprendi», con o senza compito aperto.
        if (Seguiti.canResume(i)) ConfirmButton(stringResource(R.string.seguiti_align), confirmed = tapped == Seguiti.RESUME, enabled = tapped == null, faded = tapped == "ok") {
            tapped = Seguiti.RESUME; onAction(Seguiti.RESUME, i.product, i.key)
        }
    }
}

@Composable
private fun AltroveCard(r: AltroveRun, onLavori: () -> Unit) = Card {
    Text((if (Seguiti.partial(r)) stringResource(R.string.seguiti_partial, r.done, r.total) else stringResource(R.string.seguiti_checked, r.done, r.total)) + (r.at?.let { " · " + Seguiti.whenText(it) } ?: ""), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
    if (r.running) Text(stringResource(R.string.seguiti_running), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
    if (r.positive.isNotEmpty()) { Text(stringResource(R.string.seguiti_found_in), style = MaterialTheme.typography.bodyMedium, color = Cm.text2); r.positive.forEach { LongText(it, style = MaterialTheme.typography.bodyMedium, color = Cm.text) } }
    if (r.errors.isNotEmpty()) { Text(stringResource(R.string.seguiti_errors), style = MaterialTheme.typography.bodyMedium, color = Cm.text2); r.errors.forEach { LongText(it, style = MaterialTheme.typography.bodyMedium, color = Cm.text) } }
    if (Seguiti.clean(r)) Text(stringResource(R.string.seguiti_clean), style = MaterialTheme.typography.bodyMedium, color = Cm.text)
    r.task?.let {
        Text(stringResource(R.string.seguiti_card, it), style = MaterialTheme.typography.bodyMedium, color = Cm.text)
        TextButton(onClick = onLavori, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.seguiti_open_lavori)) }
    }
}
