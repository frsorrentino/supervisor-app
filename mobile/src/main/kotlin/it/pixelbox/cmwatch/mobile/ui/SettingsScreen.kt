package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.layout
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.AppLanguage
import it.pixelbox.cmwatch.rules.SettingsDevices
import it.pixelbox.cmwatch.rules.SpeechRate

/**
 * Impostazioni (mockup A, scelto da Franz il 03/10 alle 21:59): come le altre pagine, testata con ← e sezioni per
 * argomento, ognuna con la sua etichetta e il filo. Collegamento: lo schema dei dispositivi da toccare (`DeviceScheme`) e
 * «Rifai l'accoppiamento»; Lettura ad alta voce: voce e velocità in pillole; App: lingua, notifiche, Demo; Informazioni:
 * privacy e versione.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    host: String?, phoneName: String, watchName: String?, watchPending: Boolean, demo: Boolean, version: String,
    onRepair: () -> Unit, onDemo: (Boolean) -> Unit, onNotifications: () -> Unit, onPrivacy: () -> Unit,
    language: AppLanguage.Choice = AppLanguage.Choice.SYSTEM, onLanguage: (AppLanguage.Choice) -> Unit = {},
    /** Il tema (app-tema-giorno-notte-11-11): Automatico come il telefono, Giorno o Notte, ricordato sul dispositivo. */
    theme: it.pixelbox.cmwatch.rules.AppTheme.Choice = it.pixelbox.cmwatch.rules.AppTheme.Choice.AUTO, onTheme: (it.pixelbox.cmwatch.rules.AppTheme.Choice) -> Unit = {},
    /** La voce che legge (Franz, 02/10 00:01): le voci italiane del motore, quella scelta (null = predefinita), la prova. */
    voices: List<String> = emptyList(), voice: String? = null, onVoice: (String?) -> Unit = {}, onTryVoice: () -> Unit = {},
    /** La velocità della voce (Franz, 02/10 15:49: «un po' troppo rapida»), da 0,5× a 2× (slider del 07/10). */
    rate: Float = SpeechRate.NORMAL, onRate: (Float) -> Unit = {},
    /** Ogni quanti minuti la live fa il recap delle sessioni (Franz, 08/10 20:15), 0 = spento; il tocco passa al valore dopo. */
    liveRecap: Int = it.pixelbox.cmwatch.rules.LiveDesk.RECAP_DEFAULT_MIN, onLiveRecap: (Int) -> Unit = {},
    /** Lo stato dei dispositivi per lo schema; senza, quello che si sa dall'abbinamento. */
    devices: SettingsDevices.Model = SettingsDevices.build(host, null, null, 0, phoneName, version, true, watchName, watchPending, null),
    onBack: () -> Unit = {},
    /** La pagina «Cosa sa fare» (Franz 01/11 20:39). */
    onFeatures: (() -> Unit)? = null,
    /** app-root-approva-07-12: «Comandi di root», la registrazione del telefono; null se il PC non ha il servizio approva-root. */
    onRoot: (() -> Unit)? = null,
    /** Contratto 1.177 (app-ospite-12-12): «Accessi condivisi»; null se il relay non ha `shares`. */
    onShares: (() -> Unit)? = null,
    /** Il dispositivo con la scheda aperta all'inizio (i provini); di solito il PC. */
    initialDevice: DeviceNode = DeviceNode.PC,
    /** Le sezioni aperte all'inizio (i provini); nell'app tutte chiuse (Franz, 30/10 21:46). */
    initialOpen: Set<String> = emptySet(),
    /** Contratto 1.31: un dispositivo in più dal telefono, senza PC; null con un relay che non lo sa fare. */
    onAddDevice: (() -> Unit)? = null,
    /** Il tablet (Franz, 04/10 14:40): i dettagli della sessione a destra, spenti di default; null fuori dal tablet. */
    tabletDetails: Boolean? = null, onTabletDetails: (Boolean) -> Unit = {},
    /** Contratto 1.32: i dispositivi veri per lo schema B; null con un relay precedente (resta lo schema di prima). */
    linked: List<SettingsDevices.Linked>? = null,
    /** P6 (21/10): la riga «Aggiornamenti» con l'esito dell'ultimo controllo; il tocco controlla ora. Null = niente riga. */
    updateStatus: String? = null, onCheckUpdate: (() -> Unit)? = null,
    /** Contratto 1.89: Revoca accanto a ogni dispositivo dell'elenco (op `unpair`); null = relay senza l'op, niente tasto. */
    onRevoke: ((String) -> Unit)? = null,
    /** «Riordina la home» (app-riordino-sezioni-30-10): l'ordine salvato e il salvataggio; null = relay senza `home_order`, niente voce. */
    homeOrder: List<String>? = null, onHomeOrder: ((List<String>) -> Unit)? = null,
    /** Contratto 1.151, la lista unica delle richieste: la voce «Verifica» della home è «Risultati» (app-per-te-solo-scelte-26-12). */
    unified: Boolean = false,
    /** Il commit accanto alla versione in Informazioni; nei provini vuoto. */
    commit: String = "",
    /**
     * Contratto 1.145 (app-tabellone-frazioni-13-11): il massimo di sessioni (`kpi_health.sessions_max`), null se il relay non lo dice;
     * `onMaxSessions` lo cambia, ed è null se il relay non ha `max_sessions_set`: allora la voce si legge e basta.
     */
    maxSessions: Int? = null, onMaxSessions: ((Int) -> Unit)? = null,
    /** app-nascosta-condivisa-28-12: l'app nera per chi guarda lo schermo condiviso; null sotto Android 15, che non avvisa: niente voce. */
    hideShared: Boolean? = null, onHideShared: (Boolean) -> Unit = {},
) {
    var reorder by rememberSaveable { mutableStateOf(false) }
    if (reorder && onHomeOrder != null) {
        androidx.activity.compose.BackHandler { reorder = false }
        HomeOrderScreen(homeOrder, onBack = { reorder = false }, onSave = { o -> onHomeOrder(o); reorder = false }, unified = unified)
        return
    }
    var choosing by remember { mutableStateOf(false) }
    var choosingTheme by remember { mutableStateOf(false) }
    var choosingMax by remember { mutableStateOf(false) }
    var choosingVoice by remember { mutableStateOf(false) }
    var device by rememberSaveable { mutableStateOf(initialDevice) }
    var opened by rememberSaveable { mutableStateOf(initialOpen.toList()) }
    @Composable fun section(key: String, title: String, icon: ImageVector, right: String?, body: @Composable () -> Unit) {
        val on = key in opened
        V3Section(title, icon, right = if (on) null else right, tag = "impostazioni-sezioni-$key", open = on, onToggle = { opened = if (on) opened - key else opened + key })
        FoldIn(on) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { body() } }
    }
    V3Theme { Column(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.settings_back), tint = Cm.text) }
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val deviceCount = linked?.size
            section("link", stringResource(R.string.sec_link), Icons.Outlined.Link, deviceCount?.let { pluralStringResource(R.plurals.settings_devices, it, it) } ?: host) {
                        if (linked != null && host != null) {
                LinkedList(linked, nowSec(), onRevoke)
            }
            else DeviceScheme(devices, device, onSelect = { device = it }) {
                // Non accoppiati (Demo): accoppiare è l'azione principale, sotto lo schema tratteggiato.
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.connect_pc), style = MaterialTheme.typography.titleLarge, color = Cm.text)
                    Text(stringResource(R.string.connect_pc_sub), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
                    Button(
                        onClick = onRepair, colors = ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text(stringResource(R.string.pair_button)) }
                }
            }
            // Una voce della lista, non un bottone pieno: là sembrava «Salva» (Franz, 30/09 20:26).
            if (host != null) SectionCard {
                SettingsRow(Icons.Outlined.QrCodeScanner, stringResource(R.string.paired_repair), stringResource(R.string.repair_sub), onRepair)
                onAddDevice?.let { SettingsRow(Icons.Outlined.AddLink, stringResource(R.string.add_device), stringResource(R.string.add_device_sub), it) }
            }
            tabletDetails?.let { on ->
                SectionCard {
                    SettingsRow(Icons.Outlined.Info, stringResource(R.string.tablet_details), stringResource(R.string.tablet_details_sub), onClick = { onTabletDetails(!on) }) {
                        androidx.compose.material3.Switch(checked = on, onCheckedChange = onTabletDetails)
                    }
                }
            }

            }
            section("reading", stringResource(R.string.sec_reading), Icons.Outlined.GraphicEq, rateLabel(rate)) {
            SectionCard {
                SettingsRow(Icons.Outlined.GraphicEq, stringResource(R.string.voice), voice ?: stringResource(R.string.voice_default), onClick = { choosingVoice = true })
                SettingsRow(Icons.Outlined.Speed, stringResource(R.string.speech_rate), stringResource(R.string.rate_hint), onClick = null) {
                    Text(rateLabel(rate), style = MaterialTheme.typography.titleSmall, color = Cm.text)
                }
                // Lo stesso slider della barra di lettura (Franz, 07/10, approvato alle 22:06): da 0,5× a 2×, vale al rilascio.
                var draft by remember(rate) { mutableFloatStateOf(rate) }
                RateSlider(
                    draft, onChange = { draft = it }, onDone = { onRate(draft) },
                    modifier = Modifier.fillMaxWidth().padding(start = 60.dp, end = 16.dp, bottom = 14.dp),
                )
                SettingsRow(
                    Icons.Outlined.Headphones, stringResource(R.string.live_recap_setting), stringResource(R.string.live_recap_setting_sub),
                    onClick = { onLiveRecap(it.pixelbox.cmwatch.rules.LiveDesk.nextRecap(liveRecap)) },
                ) {
                    Text(if (liveRecap == 0) stringResource(R.string.live_recap_off) else stringResource(R.string.live_recap_every, liveRecap), style = MaterialTheme.typography.titleSmall, color = Cm.text)
                }
            }

            }
            section("app", stringResource(R.string.sec_app), Icons.Outlined.Tune, languageName(language)) {
            SectionCard {
                SettingsRow(Icons.Outlined.Language, stringResource(R.string.language), languageName(language), onClick = { choosing = true })
                SettingsRow(Icons.Outlined.Contrast, stringResource(R.string.theme), themeName(theme), onClick = { choosingTheme = true })
                // «Sessioni al massimo»: si sceglie da 1 a 20 se il relay ha il comando; se no si legge e basta.
                maxSessions?.let { n ->
                    SettingsRow(Icons.Outlined.Layers, stringResource(R.string.max_sessions), stringResource(if (onMaxSessions != null) R.string.max_sessions_sub else R.string.max_sessions_old), onClick = onMaxSessions?.let { { choosingMax = true } }) {
                        Text(n.toString(), style = V3.Name.copy(fontFeatureSettings = "tnum"), color = V3.Tx, modifier = Modifier.padding(end = 8.dp).testTag("impostazioni-max-sessioni"))
                    }
                }
                SettingsRow(Icons.Outlined.Notifications, stringResource(R.string.notifications), stringResource(R.string.notifications_sub), onNotifications)
                hideShared?.let { on ->
                    SettingsRow(Icons.Outlined.VisibilityOff, stringResource(R.string.hide_shared), stringResource(R.string.hide_shared_sub), onClick = { onHideShared(!on) }) {
                        Switch(checked = on, onCheckedChange = onHideShared, colors = cmSwitchColors())
                    }
                }
                SettingsRow(Icons.Outlined.Science, stringResource(R.string.demo_mode), stringResource(R.string.demo_mode_sub), onClick = { onDemo(!demo) }) {
                    Switch(checked = demo, onCheckedChange = onDemo, colors = cmSwitchColors())
                }
                onHomeOrder?.let { SettingsRow(Icons.Outlined.Reorder, stringResource(R.string.reorder_title), stringResource(R.string.reorder_row_sub), onClick = { reorder = true }) }
            }

            }
            onRoot?.let { go -> SectionCard { SettingsRow(Icons.Rounded.Fingerprint, stringResource(R.string.root_setup_title), stringResource(R.string.root_setup_row_sub), go) } }
            onShares?.let { go -> SectionCard { SettingsRow(Icons.Outlined.QrCode2, stringResource(R.string.acls_title), stringResource(R.string.acls_row_sub), go) } }
            onFeatures?.let { go -> SectionCard { SettingsRow(Icons.Outlined.AutoAwesome, stringResource(R.string.features_title), stringResource(R.string.features_sub), go) } }
            section("info", stringResource(R.string.sec_info), Icons.Outlined.Info, version) {
            SectionCard {
                SettingsRow(Icons.Outlined.PrivacyTip, stringResource(R.string.privacy), stringResource(R.string.privacy_sub), onPrivacy)
                SettingsRow(Icons.Outlined.Info, stringResource(R.string.version_title), stringResource(R.string.version_value, if (commit.isEmpty()) version else "$version · $commit"), onClick = null)
                updateStatus?.let { SettingsRow(Icons.Outlined.SystemUpdate, stringResource(R.string.updates_title), it, onCheckUpdate) }
                Column(Modifier.testTag("info-crediti").padding(start = V3.Rail + 8.dp, end = 16.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.credits_title), style = V3.Name)
                    Text(stringResource(R.string.credits_author), style = V3.Small)
                    Text(stringResource(R.string.credits_fonts), style = V3.Small)
                    Text(stringResource(R.string.credits_libs), style = V3.Small)
                }
            }
            }
        }
    } }
    if (choosingVoice) {
        AlertDialog(
            onDismissRequest = { choosingVoice = false },
            confirmButton = { TextButton(onClick = onTryVoice) { Text(stringResource(R.string.voice_try), color = Cm.actionIcon) } },
            dismissButton = { TextButton(onClick = { choosingVoice = false }) { Text(stringResource(R.string.close), color = Cm.actionIcon) } },
            title = { Text(stringResource(R.string.voice)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    (listOf<String?>(null) + voices).forEach { v ->
                        Row(
                            Modifier.fillMaxWidth().handCursor().clickable { onVoice(v) }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(selected = v == voice, onClick = null)
                            Text(v ?: stringResource(R.string.voice_default), color = Cm.text)
                        }
                    }
                }
            },
        )
    }
    if (choosingMax && onMaxSessions != null) {
        AlertDialog(
            onDismissRequest = { choosingMax = false }, confirmButton = {},
            title = { Text(stringResource(R.string.max_sessions)) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    it.pixelbox.cmwatch.rules.MaxSessions.choices(maxSessions).forEach { n ->
                        Row(
                            Modifier.fillMaxWidth().handCursor().clickable { choosingMax = false; if (n != maxSessions) onMaxSessions(n) }.padding(vertical = 10.dp).testTag("max-sessioni-$n"),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(selected = n == maxSessions, onClick = null)
                            Text(n.toString(), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            containerColor = Cm.surface,
        )
    }
    if (choosingTheme) {
        AlertDialog(
            onDismissRequest = { choosingTheme = false }, confirmButton = {},
            title = { Text(stringResource(R.string.theme)) },
            text = {
                Column {
                    it.pixelbox.cmwatch.rules.AppTheme.Choice.entries.forEach { c ->
                        Row(
                            Modifier.fillMaxWidth().handCursor().clickable { choosingTheme = false; onTheme(c) }.padding(vertical = 12.dp).testTag("tema-${c.key}"),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(selected = c == theme, onClick = null)
                            Text(themeName(c), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            containerColor = Cm.surface,
        )
    }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false }, confirmButton = {},
            title = { Text(stringResource(R.string.language)) },
            text = {
                Column {
                    AppLanguage.Choice.entries.forEach { c ->
                        Row(
                            Modifier.fillMaxWidth().handCursor().clickable { choosing = false; onLanguage(c) }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(selected = c == language, onClick = null)
                            Text(languageName(c), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            containerColor = Cm.surface,
        )
    }
}

/** Una lista della v3; il filo sopra la prima riga resta fuori. */
@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(V3.Shape).background(V3.S1).layout { m, c ->
            val p = m.measure(c); val cut = 1.dp.roundToPx()
            layout(p.width, p.height - cut) { p.place(0, -cut) }
        },
        content = content,
    )
}

/** Una riga come nel menu ≡: icona grigia a contorno nel binario, titolo e valore attuale; la freccia se porta altrove, o un controllo a destra. */
@Composable
private fun SettingsRow(
    icon: ImageVector, title: String, sub: String, onClick: (() -> Unit)?, trailing: (@Composable () -> Unit)? = null,
) {
    V3Row(false, onClick, { Icon(icon, null, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }, {
        when {
            trailing != null -> trailing()
            onClick != null -> Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx3)
        }
    }) {
        Text(title, style = V3.Name)
        Text(sub, style = V3.Small)
    }
}

@Composable
private fun themeName(c: it.pixelbox.cmwatch.rules.AppTheme.Choice): String = stringResource(when (c) {
    it.pixelbox.cmwatch.rules.AppTheme.Choice.AUTO -> R.string.theme_auto
    it.pixelbox.cmwatch.rules.AppTheme.Choice.DAY -> R.string.theme_day
    it.pixelbox.cmwatch.rules.AppTheme.Choice.NIGHT -> R.string.theme_night
})

@Composable
private fun languageName(c: AppLanguage.Choice): String = stringResource(when (c) {
    AppLanguage.Choice.SYSTEM -> R.string.language_system
    AppLanguage.Choice.ITALIAN -> R.string.language_it
    AppLanguage.Choice.ENGLISH -> R.string.language_en
})

/** Adesso in secondi, per le letture dello schema B; fermo nei provini come il resto delle schermate. */
@Composable
private fun nowSec(): Long = if (LocalStill.current) STILL_NOW else System.currentTimeMillis() / 1000

/** L'istante fisso dei provini dello schema B: dieci secondi dopo l'ultima lettura del telefono nelle fixture. */
internal const val STILL_NOW = 1789210800L

