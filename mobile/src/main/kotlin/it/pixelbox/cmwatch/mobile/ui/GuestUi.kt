package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Guest
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.GuestHome

/**
 * Contratto 1.177 (app-ospite-12-12): l'app abbinata con un QR d'ospite. La home è l'elenco delle pratiche (bozza `home-a-elenco.png`,
 * scelta da Franz il 12/12 alle 07:29): in testa chi è e il consumo rispetto al tetto, poi «Per te» con le domande delle sue sessioni,
 * poi le pratiche dalla più recente con la ricerca, e «Nuova pratica» se le impostazioni lo permettono. Nient'altro dell'app.
 */
class GuestActions(
    val openSession: (name: String) -> Unit,
    val pratica: (GuestHome.Pratica) -> Unit,
    val answer: (session: String, n: Int) -> Unit,
    val newPratica: () -> Unit,
    val settings: () -> Unit,
)

/** Il pallino della riga: ambra chi chiede, azzurro chi lavora, pieno chi è aperta, vuoto chi è chiusa. */
@Composable
private fun PraticaDot(kind: GuestHome.Kind) {
    val m = Modifier.size(12.dp)
    when (kind) {
        GuestHome.Kind.ASKING -> Box(m.background(V3.Wait, CircleShape))
        GuestHome.Kind.WORKING -> Box(m.background(V3.Busy, CircleShape))
        GuestHome.Kind.IDLE -> Box(m.background(V3.Tx2, CircleShape))
        GuestHome.Kind.CLOSED -> Box(m.border(2.dp, V3.Tx2, CircleShape))
    }
}

/** La riga «Uso della settimana», con la barra rispetto al tetto; senza tetto la percentuale e basta. */
@Composable
internal fun GuestUsageRow(g: Guest) {
    val pct = g.usage.pct ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.guest_usage), style = V3.Body, color = V3.Tx2)
        Spacer(Modifier.width(14.dp))
        val cap = g.usage.cap
        if (cap != null && cap > 0) {
            CapBar((pct / cap).toFloat(), Modifier.weight(1f))
            Spacer(Modifier.width(14.dp))
            Text(stringResource(R.string.guest_usage_cap, (pct * 100 / cap).toInt()), style = V3.Body, color = if (g.usage.near || g.usage.atCap) V3.Wait else V3.Tx2)
        } else {
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.guest_usage_pct, pct.toInt()), style = V3.Body, color = V3.Tx2)
        }
    }
}

/** La carta di una domanda in «Per te»: la pratica, quando, la domanda, le opzioni (la prima piena) e «Rispondi» che apre la chat. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AskCard(s: Session, now: Long, acts: GuestActions, enabled: Boolean) {
    val q = s.question ?: return
    Column(Modifier.fillMaxWidth().background(V3.WaitFill, V3.Shape).border(1.dp, V3.WaitLine, V3.Shape).padding(18.dp).testTag("ospite-domanda-${s.name}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).background(V3.Wait, CircleShape))
            Spacer(Modifier.width(12.dp))
            Text(s.name, style = V3.Name.copy(fontSize = 19.sp), color = V3.Wait, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(whenText(q.askedAt, now), style = V3.Body, color = V3.Tx2)
        }
        Spacer(Modifier.height(10.dp))
        Text(q.text, style = V3.Body.copy(fontSize = 17.sp, lineHeight = 24.sp), color = V3.Tx)
        Spacer(Modifier.height(14.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            q.options.take(3).forEachIndexed { i, o ->
                val first = i == 0
                Box(Modifier.alpha(if (enabled) 1f else 0.45f).background(if (first) V3.Wait else V3.S2, RoundedCornerShape(50)).clickable(enabled = enabled) { acts.answer(s.name, o.n) }
                    .padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text(o.label, style = V3.Name, color = if (first) V3.OnAct else V3.Tx, maxLines = 2)
                }
            }
            Box(Modifier.background(V3.S2, RoundedCornerShape(50)).clickable { acts.openSession(s.name) }.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.guest_reply), style = V3.Name, color = V3.Tx)
            }
        }
    }
}

@Composable
private fun PraticaRow(p: GuestHome.Pratica, now: Long, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp).testTag("ospite-pratica-${p.name}"), verticalAlignment = Alignment.CenterVertically) {
        PraticaDot(p.kind)
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, style = V3.Name.copy(fontSize = 19.sp), color = V3.Tx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (p.at > 0) Text(whenText(p.at, now), style = V3.Body, color = V3.Tx2)
            }
            p.line?.let { Text(it, style = V3.Body, color = V3.Tx2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** La home dell'ospite. `staleMin` = da quanti minuti non arriva lo stato (accesso tolto, PC spento): lo si dice in testa. */
@Composable
fun GuestHomeScreen(st: State, g: Guest, now: Long, staleMin: Int?, acts: GuestActions, startQuery: String? = null) {
    var searching by rememberSaveable { mutableStateOf(startQuery != null) }
    var q by rememberSaveable { mutableStateOf(startQuery.orEmpty()) }
    val block = GuestHome.block(g)
    val all = remember(st) { GuestHome.pratiche(st) }
    val list = GuestHome.filter(all, q)
    val asks = remember(st) { GuestHome.perTe(st) }
    V3Theme { Box(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("ospite-home")) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 110.dp)) {
            item {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.guest_title), style = V3.Section.copy(fontSize = 32.sp, lineHeight = 36.sp), color = V3.Tx)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, null, tint = GuestLilac, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.guest_who, g.name, g.folder), style = V3.Body, color = GuestLilac, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Box(Modifier.clickable(onClick = acts.settings).testTag("ospite-impostazioni-apri")) { GuestAvatar(g.name, 48) }
                }
                Spacer(Modifier.height(14.dp))
                GuestUsageRow(g)
                when {
                    block == GuestHome.Block.EXPIRED -> Banner(stringResource(R.string.guest_expired))
                    block == GuestHome.Block.AT_CAP -> Banner(stringResource(R.string.guest_at_cap))
                    staleMin != null -> Banner(stringResource(R.string.guest_stale, staleMin))
                }
            }
            if (asks.isNotEmpty()) {
                item { Head(stringResource(R.string.guest_for_you, asks.size), V3.Wait) }
                items(asks, key = { "ask-" + it.name }) { s -> Box(Modifier.padding(bottom = 10.dp)) { AskCard(s, now, acts, block == null) } }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Head(stringResource(R.string.guest_pratiche, all.size), V3.Tx2) }
                    IconButton(onClick = { searching = !searching; if (!searching) q = "" }) { Icon(Icons.Rounded.Search, stringResource(R.string.guest_search), tint = V3.Tx2) }
                }
                if (searching) OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text(stringResource(R.string.guest_search)) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).testTag("ospite-cerca"))
            }
            item {
                Column(Modifier.fillMaxWidth().background(V3.S1, V3.Shape).border(1.dp, V3.Line, V3.Shape)) {
                    if (list.isEmpty()) Text(stringResource(if (all.isEmpty()) R.string.guest_none else R.string.guest_none_found), style = V3.Body, color = V3.Tx2, modifier = Modifier.padding(18.dp))
                    list.forEachIndexed { i, p ->
                        if (i > 0) HorizontalDivider(color = V3.Line)
                        PraticaRow(p, now) { if (p.session != null) acts.openSession(p.session!!) else acts.pratica(p) }
                    }
                }
            }
        }
        if (g.settings.newPratiche && block == null) Button(
            onClick = acts.newPratica, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = V3.Tx, contentColor = V3.Bg),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp).heightIn(min = 60.dp).testTag("ospite-nuova-pratica"),
        ) { Icon(Icons.Rounded.Add, null, tint = V3.Bg); Spacer(Modifier.width(12.dp)); Text(stringResource(R.string.guest_new_pratica), style = V3.Name.copy(fontSize = 19.sp), color = V3.Bg) }
    } }
}

@Composable
private fun Head(text: String, color: Color) {
    Text(text.uppercase(), style = V3.RailText.copy(fontSize = 16.sp, letterSpacing = 1.sp), color = color, modifier = Modifier.padding(top = 22.dp, bottom = 12.dp, start = 4.dp))
}

@Composable
private fun Banner(text: String) {
    Text(text, style = V3.Body, color = V3.Wait, modifier = Modifier.padding(top = 14.dp).fillMaxWidth().background(V3.WaitFill, V3.Shape).padding(14.dp).testTag("ospite-avviso"))
}

/**
 * Il tocco su una pratica chiusa: riprendere la sua ultima conversazione (se l'accesso lo permette e ce n'è una) o aprire una sessione
 * nuova (se permesso). Se non si può fare niente lo dice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PraticaSheet(p: GuestHome.Pratica, g: Guest, onResume: (() -> Unit)?, onNew: (() -> Unit)?, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = V3.S1, modifier = Modifier.testTag("ospite-pratica-foglio")) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(p.name, style = V3.Name.copy(fontSize = 22.sp), color = V3.Tx)
            p.line?.let { Text(it, style = V3.Body, color = V3.Tx2) }
            val blocked = GuestHome.block(g) != null
            if (onResume != null && g.settings.past && !blocked) SheetChoice(Icons.Outlined.History, stringResource(R.string.guest_resume), stringResource(R.string.guest_resume_sub), onResume)
            if (onNew != null && g.settings.newSessions && !blocked) SheetChoice(Icons.Rounded.Add, stringResource(R.string.guest_new_session), stringResource(R.string.guest_new_session_sub), onNew)
            if (blocked || (!g.settings.past && !g.settings.newSessions)) Text(stringResource(R.string.guest_nothing_allowed), style = V3.Body, color = V3.Tx2)
        }
    }
}

@Composable
private fun SheetChoice(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(V3.S2, V3.Shape).clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = V3.Tx)
        Spacer(Modifier.width(14.dp))
        Column { Text(title, style = V3.Name, color = V3.Tx); Text(sub, style = V3.Small, color = V3.Tx2) }
    }
}

/** «Nuova pratica»: il nome della sottocartella; il relay la crea dentro la cartella dell'accesso e ci apre la sessione. */
@Composable
fun NewGuestPraticaDialog(busy: Boolean, onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.guest_new_pratica)) },
        text = {
            Column {
                Text(stringResource(R.string.guest_new_pratica_sub), style = V3.Small, color = V3.Tx2)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(name, { name = it.take(60) }, singleLine = true, modifier = Modifier.testTag("ospite-nuova-nome"))
            }
        },
        confirmButton = { TextButton(onClick = { onCreate(name.trim()) }, enabled = !busy && name.isNotBlank()) { Text(stringResource(R.string.guest_create)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}

/** Le tre scelte delle notifiche dell'ospite, salvate sul telefono; le legge il servizio delle push. */
data class GuestNotify(val ask: Boolean = true, val doc: Boolean = true, val done: Boolean = false)

/**
 * Impostazioni minime dell'ospite (bozza `ospite-impostazioni.png`): chi è e il consumo, le notifiche, il tema, «Esci da questo accesso».
 * Nient'altro: dispositivi, condivisione, Demo, lingua e voce restano dell'app di Franz.
 */
@Composable
fun GuestSettingsScreen(
    g: Guest, notify: GuestNotify, onNotify: (GuestNotify) -> Unit, themeLabel: String, onTheme: () -> Unit, onBack: () -> Unit, onExit: () -> Unit,
) {
    var asking by remember { mutableStateOf(false) }
    V3Theme { Column(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("ospite-impostazioni")) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.settings_back), tint = Cm.text) }
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Column(Modifier.fillMaxWidth().background(V3.S1, V3.Shape).border(1.dp, V3.Line, V3.Shape).padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GuestAvatar(g.name)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(g.name, style = V3.Name.copy(fontSize = 20.sp), color = V3.Tx)
                        Text(g.folder, style = V3.Meter, color = V3.Tx2)
                    }
                }
                Spacer(Modifier.height(14.dp))
                GuestUsageRow(g)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.guest_cap_owner), style = V3.Small, color = V3.Tx2)
            }
            Text(stringResource(R.string.guest_notifications).uppercase(), style = V3.RailText.copy(letterSpacing = 1.sp), color = V3.Tx2, modifier = Modifier.padding(start = 6.dp, top = 20.dp, bottom = 8.dp))
            Column(Modifier.fillMaxWidth().background(V3.S1, V3.Shape).border(1.dp, V3.Line, V3.Shape)) {
                NotifyRow(Icons.Outlined.Notifications, stringResource(R.string.guest_notify_ask), notify.ask) { onNotify(notify.copy(ask = it)) }
                HorizontalDivider(color = V3.Line)
                NotifyRow(Icons.Outlined.Description, stringResource(R.string.guest_notify_doc), notify.doc) { onNotify(notify.copy(doc = it)) }
                HorizontalDivider(color = V3.Line)
                NotifyRow(Icons.Outlined.CheckCircle, stringResource(R.string.guest_notify_done), notify.done) { onNotify(notify.copy(done = it)) }
            }
            Text(stringResource(R.string.guest_look).uppercase(), style = V3.RailText.copy(letterSpacing = 1.sp), color = V3.Tx2, modifier = Modifier.padding(start = 6.dp, top = 20.dp, bottom = 8.dp))
            Row(Modifier.fillMaxWidth().background(V3.S1, V3.Shape).border(1.dp, V3.Line, V3.Shape).clickable(onClick = onTheme).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.WbSunny, null, tint = V3.Tx2)
                Spacer(Modifier.width(14.dp))
                Text(stringResource(R.string.guest_theme), style = V3.Name, color = V3.Tx, modifier = Modifier.weight(1f))
                Text(themeLabel, style = V3.Body, color = V3.Tx2)
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth().background(V3.S1, V3.Shape).border(1.dp, V3.Line, V3.Shape).clickable { asking = true }.padding(18.dp).testTag("ospite-esci"), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = V3.Red)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(stringResource(R.string.guest_exit), style = V3.Name, color = V3.Red)
                    Text(stringResource(R.string.guest_exit_sub), style = V3.Small, color = V3.Tx2)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    } }
    if (asking) androidx.compose.material3.AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(R.string.guest_exit)) },
        text = { Text(stringResource(R.string.guest_exit_sub)) },
        confirmButton = { TextButton(onClick = { asking = false; onExit() }) { Text(stringResource(R.string.guest_exit_ok), color = V3.Red) } },
        dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
}

@Composable
private fun NotifyRow(icon: ImageVector, title: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = V3.Tx2)
        Spacer(Modifier.width(14.dp))
        Text(title, style = V3.Name, color = V3.Tx, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = onChange, colors = cmSwitchColors())
    }
}

/** La testata della chat di una sessione in modo ospite: indietro e il nome della pratica, nient'altro. */
@Composable
fun GuestSessionBar(name: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.settings_back), tint = Cm.text) }
        Text(name, style = V3.Name.copy(fontSize = 20.sp), color = Cm.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
