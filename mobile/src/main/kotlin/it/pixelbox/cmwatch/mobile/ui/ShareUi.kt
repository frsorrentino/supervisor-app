package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Invite
import it.pixelbox.cmwatch.rules.ShareEntry
import it.pixelbox.cmwatch.rules.ShareSettings
import it.pixelbox.cmwatch.rules.Shares
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Contratto 1.177 (app-ospite-12-12): il lato di Franz dell'accesso limitato. Le bozze approvate l'11/12 alle 22:45:
 * `franz-condividi.png` (il modulo), `franz-qr.png` (il QR che scorre), `franz-accessi.png` («Accessi condivisi»). Le op partono
 * da [ShareActions], che [it.pixelbox.cmwatch.mobile.MainActivity] fa con `app.repo`.
 */
class ShareActions(
    val create: suspend (folder: String, name: String, settings: ShareSettings) -> CmdResult?,
    val list: suspend () -> CmdResult?,
    val set: suspend (name: String, settings: ShareSettings) -> CmdResult?,
    val revoke: suspend (name: String) -> CmdResult?,
    /** La pagina delle release dove l'ospite scarica l'app. */
    val sendLink: () -> Unit,
)

/** Il lilla dell'accesso limitato, come nelle bozze: la persona, il tetto, i lucchetti. */
internal val GuestLilac = Color(0xFFC6A8F2)

private fun rel(path: String) = path.split('/').filter { it.isNotEmpty() }.takeLast(2).joinToString("/")

/** Iniziale della persona nel tondo lilla. */
@Composable
internal fun GuestAvatar(name: String, size: Int = 44, dim: Boolean = false) {
    Box(Modifier.size(size.dp).background(if (dim) V3.S2 else GuestLilac.copy(alpha = 0.22f), CircleShape), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), style = V3.Name.copy(fontSize = (size * 0.42f).sp), color = if (dim) V3.Tx3 else GuestLilac)
    }
}

@Composable
private fun PageHead(title: String, back: Boolean, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(if (back) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close, stringResource(R.string.settings_back), tint = Cm.text)
        }
        Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text, maxLines = 1)
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(V3.S1, V3.Shape).border(1.dp, V3.Line, V3.Shape), content = content)
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), style = V3.RailText.copy(letterSpacing = 1.sp), color = V3.Tx2, modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp))
}

@Composable
private fun SwitchRow(title: String, sub: String?, on: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(horizontal = 18.dp, vertical = 14.dp).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = V3.Name, color = V3.Tx)
            sub?.let { Text(it, style = V3.Small, color = V3.Tx2) }
        }
        Switch(checked = on, onCheckedChange = onChange, colors = cmSwitchColors())
    }
}

/** «Impostazioni: 20% · avvisami · pratiche nuove sì», sotto il QR. */
@Composable
internal fun shareSummary(s: ShareSettings): String = listOf(
    s.quotaWeek?.let { "$it%" } ?: stringResource(R.string.acl_cap_none),
    stringResource(if (s.atCap == ShareSettings.STOP) R.string.acl_sum_stop else R.string.acl_sum_warn),
    stringResource(if (s.newPratiche) R.string.acl_sum_pratiche_yes else R.string.acl_sum_pratiche_no),
).joinToString(" · ")

/**
 * Il modulo dell'accesso (bozza `franz-condividi.png`): nome, tetto della settimana con cosa succede al tetto, cosa può fare,
 * scadenza e avvisi; in fondo l'unico bottone pieno, «Crea il QR» (o «Salva» quando si cambiano le impostazioni di un accesso).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareFormScreen(
    folder: String, initialName: String = "", initial: ShareSettings = ShareSettings(quotaWeek = 20), editing: Boolean = false,
    busy: Boolean = false, onClose: () -> Unit, onSubmit: (name: String, settings: ShareSettings) -> Unit,
) {
    var name by rememberSaveable(folder) { mutableStateOf(initialName) }
    var cap by rememberSaveable(folder) { mutableStateOf(initial.quotaWeek) }
    var stop by rememberSaveable(folder) { mutableStateOf(initial.atCap == ShareSettings.STOP) }
    var newSessions by rememberSaveable(folder) { mutableStateOf(initial.newSessions) }
    var newPratiche by rememberSaveable(folder) { mutableStateOf(initial.newPratiche) }
    var past by rememberSaveable(folder) { mutableStateOf(initial.past) }
    var expires by rememberSaveable(folder) { mutableStateOf(initial.expires) }
    var alertOpen by rememberSaveable(folder) { mutableStateOf(ShareSettings.APERTURA in initial.alerts) }
    var alertCap by rememberSaveable(folder) { mutableStateOf(ShareSettings.TETTO in initial.alerts) }
    var picking by remember { mutableStateOf(false) }
    // app-condividi-nome-28-12: il tasto resta acceso; toccato senza nome porta al campo e dice che cosa manca.
    var tried by rememberSaveable(folder) { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    val missing = tried && name.isBlank()
    val last = folder.trimEnd('/').substringAfterLast('/')
    V3Theme { Column(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("condividi-modulo")) {
        PageHead(if (editing) name else stringResource(R.string.acl_title), back = editing, onBack = onClose)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            val intro = stringResource(R.string.acl_intro, "\u0000")
            Text(buildAnnotatedString {
                val (a, b) = intro.split("\u0000").let { it[0] to it.getOrElse(1) { "" } }
                append(a); withStyle(SpanStyle(color = V3.Tx, fontWeight = FontWeight.Medium)) { append(rel(folder)) }; append(b)
            }, style = V3.Body, color = V3.Tx2, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp))
            Card {
                if (!editing) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Person, null, tint = V3.Tx2)
                        Spacer(Modifier.width(14.dp))
                        Text(stringResource(R.string.acl_name), style = V3.Name, color = V3.Tx, modifier = Modifier.weight(1f))
                        OutlinedTextField(name, { name = it.take(40) }, singleLine = true, isError = missing, modifier = Modifier.widthIn(max = 180.dp).focusRequester(nameFocus).testTag("condividi-nome"),
                            keyboardOptions = KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Words))
                    }
                    if (missing) Text(stringResource(R.string.acl_name_missing), style = V3.Small, color = V3.Red, textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp))
                    HorizontalDivider(color = V3.Line)
                }
                Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.acl_cap), style = V3.Name, color = V3.Tx, modifier = Modifier.weight(1f))
                        Text(cap?.let { "$it%" } ?: stringResource(R.string.acl_cap_none), style = V3.Name, color = GuestLilac)
                    }
                    Text(stringResource(R.string.acl_cap_sub), style = V3.Small, color = V3.Tx2)
                    // 0 sul cursore = senza tetto; poi da 5 a 100 a passi di 5.
                    Slider(value = (cap ?: 0).toFloat(), onValueChange = { v -> cap = (Math.round(v / 5f) * 5).takeIf { it > 0 } }, valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = GuestLilac, activeTrackColor = GuestLilac, inactiveTrackColor = V3.S3), modifier = Modifier.testTag("condividi-tetto"))
                    Row(Modifier.fillMaxWidth().border(1.dp, V3.Line, RoundedCornerShape(50)).padding(3.dp)) {
                        listOf(false to R.string.acl_at_cap_warn, true to R.string.acl_at_cap_stop).forEach { (v, label) ->
                            Box(Modifier.weight(1f).background(if (stop == v) V3.S3 else Color.Transparent, RoundedCornerShape(50)).clickable { stop = v }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center) {
                                Text(stringResource(label), style = V3.RailText, color = if (stop == v) V3.Tx else V3.Tx2)
                            }
                        }
                    }
                }
            }
            Label(stringResource(R.string.acl_can))
            Card {
                SwitchRow(stringResource(R.string.acl_new_sessions), null, newSessions, "condividi-sessioni") { newSessions = it }
                HorizontalDivider(color = V3.Line)
                SwitchRow(stringResource(R.string.acl_new_pratiche), stringResource(R.string.acl_new_pratiche_sub, last), newPratiche, "condividi-pratiche") { newPratiche = it }
                HorizontalDivider(color = V3.Line)
                SwitchRow(stringResource(R.string.acl_past), stringResource(R.string.acl_past_sub), past, "condividi-passate") { past = it }
            }
            Label(stringResource(R.string.acl_time))
            Card {
                Row(Modifier.fillMaxWidth().clickable { picking = true }.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.acl_expires), style = V3.Name, color = V3.Tx, modifier = Modifier.weight(1f))
                    Text(expires?.let { e -> e.split('-').reversed().joinToString("/") } ?: stringResource(R.string.acl_never), style = V3.Body, color = V3.Tx2)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx2)
                }
                HorizontalDivider(color = V3.Line)
                SwitchRow(stringResource(R.string.acl_alert_open), null, alertOpen, "condividi-avviso-apertura") { alertOpen = it }
                HorizontalDivider(color = V3.Line)
                SwitchRow(stringResource(R.string.acl_alert_cap), null, alertCap, "condividi-avviso-tetto") { alertCap = it }
            }
            Spacer(Modifier.height(24.dp))
        }
        Button(
            onClick = {
                if (name.isBlank()) { tried = true; nameFocus.requestFocus() } else onSubmit(name.trim(), ShareSettings(
                    quotaWeek = cap, atCap = if (stop) ShareSettings.STOP else ShareSettings.AVVISO, newSessions = newSessions, newPratiche = newPratiche,
                    past = past, expires = expires, alerts = listOfNotNull(ShareSettings.APERTURA.takeIf { alertOpen }, ShareSettings.TETTO.takeIf { alertCap }),
                ))
            },
            enabled = !busy, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = V3.Tx, contentColor = V3.Bg),
            modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 56.dp).testTag("condividi-crea"),
        ) {
            if (!editing) { Icon(Icons.Outlined.QrCode2, null); Spacer(Modifier.width(10.dp)) }
            Text(stringResource(if (editing) R.string.acl_save else R.string.acl_make_qr), style = V3.Name, color = V3.Bg)
        }
    } }
    if (picking) {
        val dp = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    dp.selectedDateMillis?.let { ms -> expires = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString() }
                    picking = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { expires = null; picking = false }) { Text(stringResource(R.string.acl_never)) } },
        ) { DatePicker(dp) }
    }
}

/**
 * Il QR dell'invito (bozza `franz-qr.png`): «valido ancora m:ss · un solo uso» che scorre, cosa deve fare la persona, il link per
 * scaricare l'app e la riga delle impostazioni. Scaduto: il QR sbiadisce e compare «Crea di nuovo».
 */
@Composable
fun ShareQrScreen(name: String, folder: String, invite: Invite, settings: ShareSettings, now: () -> Long = { System.currentTimeMillis() / 1000 },
                  onClose: () -> Unit, onSendLink: () -> Unit, onAgain: () -> Unit) {
    var t by remember { mutableLongStateOf(now()) }
    LaunchedEffect(invite.expiresAt) { while (t < invite.expiresAt) { delay(1000); t = now() } }
    val expired = t >= invite.expiresAt
    V3Theme { Column(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("condividi-qr")) {
        PageHead(stringResource(R.string.acl_qr_title, name), back = false, onBack = onClose)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.size(268.dp).background(Color.White, RoundedCornerShape(22.dp)).padding(10.dp)) {
                QrImage(invite.qr, dim = expired, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.background(V3.S1, RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Timer, null, tint = V3.Tx2, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (expired) stringResource(R.string.acl_qr_expired) else stringResource(R.string.acl_qr_left, Shares.left(invite.expiresAt, t)),
                    style = V3.Body, color = if (expired) V3.Red else V3.Tx2, modifier = Modifier.testTag("condividi-qr-tempo"))
            }
            Spacer(Modifier.height(22.dp))
            Text(stringResource(R.string.acl_qr_how), style = V3.Section.copy(fontSize = 22.sp), color = V3.Tx, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.acl_qr_how_sub, name, folder.trimEnd('/').substringAfterLast('/')), style = V3.Body, color = V3.Tx2, textAlign = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            if (expired) {
                Button(onClick = onAgain, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = V3.Tx, contentColor = V3.Bg),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.acl_qr_again), style = V3.Name, color = V3.Bg) }
            } else {
                OutlinedButton(onClick = onSendLink, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Icon(Icons.Outlined.Share, null, tint = V3.Tx); Spacer(Modifier.width(10.dp)); Text(stringResource(R.string.acl_send_link), style = V3.Name, color = V3.Tx)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.acl_settings_line, shareSummary(settings)), style = V3.RailText, color = V3.Tx2, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
        }
    } }
}

/** «adesso», «12 min fa», «oggi 18:34», «1 dic»: quando, detto corto (le righe delle pratiche e «Ultimo uso»). */
@Composable
internal fun whenText(at: Long, now: Long = System.currentTimeMillis() / 1000): String {
    val d = now - at
    val zone = java.time.ZoneId.systemDefault()
    val t = java.time.Instant.ofEpochSecond(at).atZone(zone)
    return when {
        d < 120 -> stringResource(R.string.when_now)
        d < 3600 -> stringResource(R.string.when_min, (d / 60).toInt())
        t.toLocalDate() == java.time.Instant.ofEpochSecond(now).atZone(zone).toLocalDate() ->
            stringResource(R.string.when_today, java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(t))
        else -> java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.getDefault()).format(t).removeSuffix(".")
    }
}

/** Come si dice «quando» nella carta: data e ora brevi. */
private fun day(at: Long?): String? = at?.let {
    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(java.time.Instant.ofEpochSecond(it).atZone(java.time.ZoneId.systemDefault()))
}

@Composable
private fun KeyVal(k: String, v: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(k, style = V3.Body, color = V3.Tx2, modifier = Modifier.width(104.dp))
        Box(Modifier.weight(1f)) { v() }
    }
}

/** La barra del consumo rispetto al tetto, lilla; senza tetto non c'è. */
@Composable
internal fun CapBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.height(8.dp).background(V3.S3, RoundedCornerShape(50))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).background(GuestLilac, RoundedCornerShape(50)))
    }
}

/** La carta di un accesso (bozza `franz-accessi.png`). */
@Composable
fun ShareCard(e: ShareEntry, onSettings: () -> Unit, onRevoke: () -> Unit, now: Long = System.currentTimeMillis() / 1000) {
    Card {
        Column(Modifier.padding(18.dp).testTag("accesso-${e.name}")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GuestAvatar(e.name)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.name, style = V3.Name.copy(fontSize = 20.sp), color = V3.Tx)
                    Text(rel(e.folder), style = V3.Meter, color = V3.Tx2)
                }
                val active = e.devices.isNotEmpty()
                Box(Modifier.size(9.dp).background(if (active) V3.Good else V3.Wait, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (active) R.string.acls_active else R.string.acls_waiting), style = V3.Body, color = if (active) V3.Good else V3.Wait)
            }
            Spacer(Modifier.height(12.dp))
            day(e.since)?.let { d -> KeyVal(stringResource(R.string.acls_since)) { Text(d, style = V3.Body, color = V3.Tx) } }
            e.lastUsed?.let { at -> KeyVal(stringResource(R.string.acls_last)) { Text(whenText(at, now), style = V3.Body, color = V3.Tx) } }
            e.weekPct?.let { pct ->
                // La quota sopra, la barra rispetto al tetto sotto: su una riga sola il «del tetto» finiva tagliato.
                KeyVal(stringResource(R.string.acls_week)) {
                    Column {
                        Text(stringResource(R.string.acls_week_quota, pct.fmt()), style = V3.Body, color = V3.Tx)
                        e.settings.quotaWeek?.let { cap ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CapBar((pct / cap).toFloat(), Modifier.weight(1f)); Spacer(Modifier.width(10.dp))
                                Text(stringResource(R.string.acls_week_cap, (pct * 100 / cap).toInt().toString()), style = V3.Body, color = V3.Tx2, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
            KeyVal(stringResource(R.string.acls_can)) { Text(canLine(e.settings), style = V3.Body, color = V3.Tx) }
            KeyVal(stringResource(R.string.acls_expires)) {
                Text(e.settings.expires?.split('-')?.reversed()?.joinToString("/") ?: stringResource(R.string.acl_never), style = V3.Body, color = V3.Tx)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.background(V3.S2, RoundedCornerShape(50)).clickable(onClick = onSettings).padding(horizontal = 18.dp, vertical = 11.dp).testTag("accesso-impostazioni")) {
                    Text(stringResource(R.string.acls_settings), style = V3.Name, color = V3.Tx)
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.border(1.dp, V3.Red, RoundedCornerShape(50)).clickable(onClick = onRevoke).padding(horizontal = 18.dp, vertical = 10.dp).testTag("accesso-togli")) {
                    Text(stringResource(R.string.acls_revoke), style = V3.Name, color = V3.Red)
                }
            }
        }
    }
}

private fun Double.fmt(): String = if (this == Math.floor(this)) toInt().toString() else String.format(java.util.Locale.ITALIAN, "%.1f", this)

@Composable
private fun canLine(s: ShareSettings): String = listOfNotNull(
    stringResource(R.string.acls_can_sessions).takeIf { s.newSessions },
    stringResource(R.string.acls_can_pratiche).takeIf { s.newPratiche },
    stringResource(R.string.acls_can_past).takeIf { s.past },
).joinToString(", ").ifEmpty { stringResource(R.string.acls_can_only_open) }

/** «Accessi condivisi» (bozza `franz-accessi.png`): una carta per accesso, «Condividi un'altra cartella», la nota su «Togli». */
@Composable
fun SharesScreen(entries: List<ShareEntry>?, error: String?, onBack: () -> Unit, onSettings: (ShareEntry) -> Unit, onRevoke: (ShareEntry) -> Unit, onAnother: () -> Unit, now: Long = System.currentTimeMillis() / 1000) {
    V3Theme { Column(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("accessi-condivisi")) {
        PageHead(stringResource(R.string.acls_title), back = true, onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.acls_intro), style = V3.Body, color = V3.Tx2, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp))
            when {
                error != null -> Text(error, style = V3.Body, color = V3.Red, modifier = Modifier.padding(horizontal = 6.dp))
                entries == null -> Text(stringResource(R.string.acls_loading), style = V3.Body, color = V3.Tx2, modifier = Modifier.padding(horizontal = 6.dp))
                entries.isEmpty() -> Text(stringResource(R.string.acls_empty), style = V3.Body, color = V3.Tx2, modifier = Modifier.padding(horizontal = 6.dp))
                else -> entries.forEach { e -> ShareCard(e, { onSettings(e) }, { onRevoke(e) }, now) }
            }
            OutlinedButton(onClick = onAnother, shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("accessi-altra")) {
                Icon(Icons.Rounded.Add, null, tint = V3.Tx); Spacer(Modifier.width(10.dp)); Text(stringResource(R.string.acls_another), style = V3.Name, color = V3.Tx)
            }
            Row(Modifier.padding(horizontal = 6.dp)) {
                Icon(Icons.Outlined.Info, null, tint = GuestLilac)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.acls_note), style = V3.Body, color = V3.Tx2)
            }
            Spacer(Modifier.height(20.dp))
        }
    } }
}

/** La scelta della cartella per «Condividi un'altra cartella»: prima i gruppi dei preferiti, poi le altre cartelle preferite. */
@Composable
private fun FolderPicker(st: State?, onBack: () -> Unit, onPick: (String) -> Unit) {
    val favs = st?.favorites.orEmpty().filter { it.missing != true }.sortedByDescending { it.group }
    V3Theme { Column(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("accessi-scegli")) {
        PageHead(stringResource(R.string.acls_pick), back = true, onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (favs.isEmpty()) Text(stringResource(R.string.acls_pick_empty), style = V3.Body, color = V3.Tx2, modifier = Modifier.padding(6.dp))
            Card {
                favs.forEachIndexed { i, f ->
                    if (i > 0) HorizontalDivider(color = V3.Line)
                    Row(Modifier.fillMaxWidth().clickable { onPick(f.path) }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Folder, null, tint = if (f.group) FavGold else V3.Tx2)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = V3.Name, color = V3.Tx)
                            Text(rel(f.path), style = V3.Meter, color = V3.Tx2)
                        }
                    }
                }
            }
        }
    } }
}

/**
 * Il giro intero di una condivisione nuova: modulo → `share_create` → QR. Un rifiuto del relay resta sul modulo, col suo testo.
 * `folder` null parte dalla scelta della cartella.
 */
@Composable
fun ShareFlow(st: State?, folder: String?, acts: ShareActions, onClose: () -> Unit) {
    var dir by rememberSaveable { mutableStateOf(folder) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var made by remember { mutableStateOf<Triple<String, Invite, ShareSettings>?>(null) }
    val scope = rememberCoroutineScope()
    val lost = stringResource(R.string.acl_no_answer)
    val d = dir
    when {
        d == null -> FolderPicker(st, onBack = onClose) { dir = it }
        made != null -> made!!.let { (name, inv, s) ->
            ShareQrScreen(name, d, inv, s, onClose = onClose, onSendLink = acts.sendLink, onAgain = {
                // Un QR scaduto si rifà con le stesse impostazioni: l'accesso c'è già, si chiede solo un invito nuovo.
                made = null
            })
        }
        else -> Box {
            ShareFormScreen(d, busy = busy, onClose = onClose) { name, s ->
                busy = true; error = null
                scope.launch {
                    val r = acts.create(d, name, s)
                    busy = false
                    when {
                        r == null -> error = lost
                        !r.ok -> error = r.text
                        else -> Shares.invite(r.text)?.let { made = Triple(name, it, s) } ?: run { error = r.text }
                    }
                }
            }
            error?.let { e ->
                AlertDialog(onDismissRequest = { error = null }, confirmButton = { TextButton(onClick = { error = null }) { Text(stringResource(android.R.string.ok)) } },
                    text = { Text(e) })
            }
        }
    }
}

/** «Accessi condivisi» col suo stato: carica `shares`, cambia le impostazioni con `share_set`, toglie con `share_revoke` dopo la conferma. */
@Composable
fun SharesPage(st: State?, acts: ShareActions, onBack: () -> Unit) {
    var entries by remember { mutableStateOf<List<ShareEntry>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<ShareEntry?>(null) }
    var revoking by remember { mutableStateOf<ShareEntry?>(null) }
    var another by rememberSaveable { mutableStateOf(false) }
    var round by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val lost = stringResource(R.string.acl_no_answer)
    LaunchedEffect(round) {
        val r = acts.list()
        when {
            r == null -> error = lost
            !r.ok -> error = r.text
            else -> { entries = Shares.entries(r.text); error = null }
        }
    }
    val ctx = LocalContext.current
    fun toast(t: String) = android.widget.Toast.makeText(ctx, t, android.widget.Toast.LENGTH_LONG).show()
    when {
        another -> { PageBackHandler { another = false }; ShareFlow(st, null, acts) { another = false; round++ } }
        editing != null -> editing!!.let { e ->
            PageBackHandler { editing = null }
            ShareFormScreen(e.folder, e.name, e.settings, editing = true, onClose = { editing = null }) { _, s ->
                scope.launch {
                    val r = acts.set(e.name, s)
                    if (r?.ok == true) { editing = null; round++ } else toast(r?.text ?: lost)
                }
            }
        }
        else -> SharesScreen(entries, error, onBack, onSettings = { editing = it }, onRevoke = { revoking = it }, onAnother = { another = true })
    }
    revoking?.let { e ->
        AlertDialog(
            onDismissRequest = { revoking = null },
            title = { Text(stringResource(R.string.acls_revoke_title, e.name)) },
            text = { Text(stringResource(R.string.acls_revoke_text)) },
            confirmButton = {
                TextButton(onClick = {
                    revoking = null
                    scope.launch { val r = acts.revoke(e.name); if (r?.ok == true) { toast(r.text); round++ } else toast(r?.text ?: lost) }
                }) { Text(stringResource(R.string.acls_revoke), color = V3.Red) }
            },
            dismissButton = { TextButton(onClick = { revoking = null }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
}
