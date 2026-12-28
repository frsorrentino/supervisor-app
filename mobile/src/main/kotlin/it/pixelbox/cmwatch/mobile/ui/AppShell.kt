package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.StartRoute
import it.pixelbox.cmwatch.rules.StartRoute.Tab

/**
 * Il guscio del riepilogo unico (design 03/10): niente schede in basso. Senza scheda aperta, in alto «Sessioni · N
 * aperte», la lente e il menu ≡, sotto la quota in una riga; con una scheda aperta il menu delle sessioni al posto del
 * titolo. Il Registro (`Tab.DIARY`) si apre dal menu a tutto schermo, con la freccia indietro. La fascia «Demo» resta.
 */
@Composable
fun AppShell(
    tab: Tab, demo: Boolean, onTab: (Tab) -> Unit, onSettings: () -> Unit,
    sessions: List<Session> = emptyList(), current: String? = null, onPick: (String?) -> Unit = {},
    /** La lente accanto al menu; null = niente lente. */
    onSearch: (() -> Unit)? = null,
    /** «Quadro e quota» nel menu: il foglio della Panoramica. */
    onQuadro: () -> Unit = {},
    /** Tirare giù aggiorna lo stato dal PC (segnalazione 01/10 21:08); null = niente gesto, come con una scheda aperta. */
    onRefresh: (() -> Unit)? = null, refreshing: Boolean = false,
    /** «Lancia una sessione» nel menu (il bottone mobile non c'è più). */
    onLaunch: () -> Unit = {},
    /** Il collegamento in testa al menu: il PC, «aggiornato ora» o «… min fa», ambra se fermo. */
    host: String? = null, updated: String = "", stale: Boolean = false,
    /** Da quanti minuti il PC non pubblica lo stato; null se è fresco (Franz, 08/10 11:51: lo stato fermo un'ora non si vedeva). */
    staleMinutes: Int? = null,
    /** La pagina Notte nel menu ≡ (specifica del 07/10); null = la voce non c'è. */
    onNight: (() -> Unit)? = null,
    /** Le sessioni aperte, per «N aperte» accanto al titolo. */
    openCount: Int = 0,
    /** La quota in una riga sotto la barra, solo sul riepilogo. */
    quota: (@Composable () -> Unit)? = null,
    /** La master espansa a tutta pagina nella home (Franz, 03/10 16:44): la quota sotto la barra si toglie per farle spazio. */
    masterChat: Boolean = false,
    /** La master a tutto schermo sul telefono (Franz, 08/10 18:15): la barra di stato prende il colore della sua testata. */
    masterScreen: Boolean = false,
    /** Per l'età delle sessioni nel menu in alto; «Chiuse · N» del menu apre l'elenco delle chiuse. */
    now: Long = 0, onClosed: () -> Unit = {},
    /** Solo per i provini: il menu già aperto, o quello delle sessioni. */
    menuStartOpen: Boolean = false, sessionMenuStartOpen: Boolean = false,
    /**
     * Ogni pagina della home e delle sessioni disegna la sua testata (`PageHeader`), che scorre con lei (Franz, 03/10
     * 19:19: con la testata unica, allo scorrimento si vedeva uno scatto). Qui restano la barra di stato e la fascia Demo.
     */
    pagedHeaders: Boolean = false,
    content: @Composable (Tab) -> Unit,
) {
    val summary = current == null && tab == Tab.OVERVIEW
    val menu = MenuActions(host, updated, stale, onLaunch, onLavori = { onTab(Tab.LAVORI) }, onQuadro, onSearch, onSettings, onNight = onNight)
    Scaffold(
        containerColor = Cm.bg,
        topBar = {
            val top by androidx.compose.animation.animateColorAsState(if (masterScreen) MasterHighest else Cm.bg, label = "status")
            Column(Modifier.background(top).statusBarsPadding()) {
                when {
                    // Ogni pagina della home e delle sessioni ha la sua testata, anche una sessione aperta dal Registro (dal vivo
                    // 03/10 20:01: due testate uguali).
                    pagedHeaders && (tab == Tab.OVERVIEW || current != null) -> {}
                    tab == Tab.LAVORI && current == null -> Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // app-lavori-insieme-28-12: le due pagine dentro «Lavori» hanno il loro titolo, e la freccia torna alla pagina.
                        val lavori = LocalLavori.current
                        IconButton(onClick = { if (lavori?.sub != null) lavori.sub = null else onTab(Tab.OVERVIEW) }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), tint = Cm.text) }
                        Text(lavoriTitle(lavori?.sub), style = MaterialTheme.typography.titleLarge, color = Cm.text, modifier = Modifier.weight(1f))
                        AppMenu(menu, menuStartOpen)
                    }
                    else -> PageHeader(
                        current, sessions, openCount, now, onPick, onClosed, menu,
                        menuStartOpen = menuStartOpen, sessionMenuStartOpen = sessionMenuStartOpen,
                    )
                }
                if (staleMinutes != null && !demo) {
                    Text(
                        stringResource(R.string.stale_banner, staleMinutes), color = Cm.briefWarnInk, style = MaterialTheme.typography.labelLarge,
                        maxLines = 1, overflow = TextOverflow.Clip,
                        modifier = Modifier.fillMaxWidth().background(V3.Banner).padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                if (demo) {
                    Text(
                        stringResource(R.string.demo_banner), color = Cm.briefWarnInk, style = MaterialTheme.typography.labelLarge,
                        maxLines = 1, overflow = TextOverflow.Clip,
                        modifier = Modifier.fillMaxWidth().background(V3.Banner).padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).consumeWindowInsets(pad).fillMaxSize()) {
            // Sempre lo stesso contenitore, spento con una scheda aperta: cambiarlo ricreava il contenuto a metà del gesto
            // indietro e la scheda si riapriva al rilascio (segnalazioni 01/10 21:50 e 23:04).
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                refreshing, onRefresh ?: {}, Modifier.fillMaxSize(), enabled = onRefresh != null,
            ) { content(tab) }
        }
    }
}

/**
 * Il menu delle sessioni in alto (Franz, 03/10 16:44, variante A): il nome della sessione aperta apre un pannello come il
 * menu ≡. In testa la home («Master»), poi le sessioni nei gruppi del riepilogo con stato, età e contesto, la sessione
 * aperta evidenziata con ✓; in fondo «Chiuse · N». La master non c'è: sta nella home.
 */
@Composable
private fun SessionMenu(
    sessions: List<Session>, current: String?, now: Long, onPick: (String?) -> Unit, onClosed: () -> Unit, modifier: Modifier = Modifier,
    startOpen: Boolean = false,
) {
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(startOpen) }
    val cur = sessions.firstOrNull { it.name == current }
    // Il nome prima di tutto (app-ti-aspetta-titolo-320-10-11): la testata è alta una riga, così se il nome intero non entra col
    // pallino della sessione e la ▾ accanto, sono loro a cadere; il tocco sul nome apre il menu lo stesso. A 320 dp col testo a 1,3
    // «win:supervisor-app» si leggeva «win:superviso».
    val title = cur?.name ?: stringResource(R.string.all_sessions)
    val titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val titleW = androidx.compose.runtime.remember(title, titleStyle, density) { measurer.measure(title, titleStyle, softWrap = false, maxLines = 1).size.width }
    // Dove sta la ▾ sullo schermo: aperto il menu la × del Genie si posa lì (Franz, 12/11: «la X va nel posto sbagliato»), non sotto
    // il dito, che sul nome può essere ovunque. Senza ▾ (nome lungo) resta il punto toccato.
    val arrowAt = androidx.compose.runtime.remember { arrayOfNulls<androidx.compose.ui.geometry.Offset>(1) }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        // Margini 24, pallino 18 e ▾ 24 con i loro 8 di distanza.
        val marks = with(density) { titleW + (24 + 26 + 32).dp.roundToPx() } <= constraints.maxWidth
        if (!marks) arrowAt[0] = null
        Row(
            Modifier.clip(CircleShape).handCursor().clickable { open = true }.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (marks) cur?.let { SessionBadge(it, size = 18.dp) }
            val whole = LocalNameWhole.current
            Text(
                title, style = titleStyle,
                color = Cm.text, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f, fill = false),
                onTextLayout = { l -> whole?.invoke(title, !l.hasVisualOverflow) },
            )
            if (marks) Icon(
                Icons.Rounded.ArrowDropDown, null, tint = Cm.text2,
                modifier = Modifier.onGloballyPositioned { c -> arrowAt[0] = c.positionOnScreen() + androidx.compose.ui.geometry.Offset(c.size.width / 2f, c.size.height / 2f) },
            )
        }
    }
    if (open) {
        val model = androidx.compose.runtime.remember(sessions) { it.pixelbox.cmwatch.rules.SessionsMenu.of(sessions) }
        // Il pannello nasce dal nome della sessione, in alto a sinistra. Nella forma della v3 (app-menu-v3-30-10): glifi di stato a
        // contorno come in home, icone grigie nel binario, nessun cerchio pieno.
        PanelShell(onDismiss = { open = false }, header = {
            Text(stringResource(R.string.menu_goto), style = V3.Small, modifier = Modifier.weight(1f))
        }, origin = androidx.compose.ui.graphics.TransformOrigin(0.2f, 0f), tag = "vai-a-v3", mark = arrowAt[0]) { close ->
            val pick: (String?) -> Unit = { n -> close(); onPick(n) }
            // La home in testa: il riepilogo con la master.
            // app-menu-sessioni-19-11: la riga «Master» apre la chat della master, non la home chiusa; la freccia resta la home.
            V3Row(true, { pick(it.pixelbox.cmwatch.rules.ContextActions.MASTER) }, { Icon(androidx.compose.material.icons.Icons.Outlined.Home, null, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }) {
                Text(stringResource(R.string.summary_title), style = V3.Name)
                Text(stringResource(R.string.menu_home_sub), style = V3.Small)
            }
            model.groups.forEach { (group, list) ->
                val tone = when (group) {
                    it.pixelbox.cmwatch.rules.Summary.Group.WAITING -> V3.Wait
                    it.pixelbox.cmwatch.rules.Summary.Group.WORKING -> V3.Busy
                    else -> V3.Tx2
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
                Text(
                    pluralStringResource(when (group) {
                        it.pixelbox.cmwatch.rules.Summary.Group.WAITING -> R.plurals.summary_waiting
                        it.pixelbox.cmwatch.rules.Summary.Group.WORKING -> R.plurals.summary_working
                        else -> R.plurals.summary_still
                    }, list.size, list.size),
                    style = V3.Small.copy(color = tone), modifier = Modifier.padding(start = 60.dp, top = 8.dp, bottom = 2.dp),
                )
                list.forEachIndexed { i, s -> SessionMenuRow(s, group, now, s.name == current, i == 0) { pick(s.name) } }
            }
            if (model.closed > 0) V3Row(false, { close(); onClosed() }, { Icon(androidx.compose.material.icons.Icons.Outlined.Inventory2, null, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }, {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx3)
            }) { Text(pluralStringResource(R.plurals.summary_closed, model.closed, model.closed), style = V3.Name) }
        }
    }
}

/** Una sessione nel menu: glifo di stato, nome, «domanda · 5 m» / «al lavoro · 1 m» / «ferma da 1 g», contesto; ✓ sulla aperta. */
@Composable
private fun SessionMenuRow(s: Session, group: it.pixelbox.cmwatch.rules.Summary.Group, now: Long, current: Boolean, first: Boolean, onClick: () -> Unit) {
    val since: (Long) -> String = { t -> it.pixelbox.cmwatch.contract.Durations.since(t, now) }
    val status = when (group) {
        it.pixelbox.cmwatch.rules.Summary.Group.WAITING -> stringResource(R.string.menu_row_waiting, since(s.question?.askedAt ?: it.pixelbox.cmwatch.rules.StrongAlert.stop(s)?.at ?: s.since))
        it.pixelbox.cmwatch.rules.Summary.Group.WORKING -> stringResource(R.string.menu_row_working, since(s.turnStarted ?: s.since))
        else -> stringResource(R.string.menu_row_still, since(s.since))
    }
    Box(if (current) Modifier.background(V3.S2) else Modifier) {
        V3Row(first, onClick, { SessionRailIcon(s, it.pixelbox.cmwatch.rules.Rail.glyph(s, group), s.context, square = !it.pixelbox.cmwatch.rules.Accounts.personal(s.account, s.accountKind)) }, {
            s.context?.let { Text(stringResource(R.string.ctx_short, it), style = V3.Meter, maxLines = 1) }
            if (current) Icon(Icons.Rounded.Check, null, tint = V3.Tx, modifier = Modifier.padding(start = 6.dp).size(18.dp))
        }) {
            Text(s.name, style = V3.Name)
            if (now > 0) Text(status, style = V3.Small.copy(color = if (group == it.pixelbox.cmwatch.rules.Summary.Group.WAITING) V3.Wait else V3.Tx2))
        }
    }
}

/**
 * app-posizioni-sistema-27-11 gruppo 2: il ⋮ della sessione aperta. Con la riga di icone resta in testata accanto al nome: la pagina della
 * sessione lo dà alla sua testata, che lo mostra accanto al ≡ ([PageHeader]) o, nella colonna del tablet, accanto al × (TabletColumnHeader).
 */
val LocalHeadMore = androidx.compose.runtime.compositionLocalOf<(@Composable () -> Unit)?> { null }

/** Le voci del menu ≡ e del collegamento in testa, le stesse in ogni testata. */
data class MenuActions(
    val host: String?, val updated: String, val stale: Boolean, val onLaunch: () -> Unit, val onLavori: () -> Unit,
    val onQuadro: () -> Unit, val onSearch: (() -> Unit)?, val onSettings: () -> Unit,
    /** La pagina Notte (specifica del 07/10); null = la voce non c'è. */
    val onNight: (() -> Unit)? = null,
    /** Dove si è, per i dati tecnici del Feedback (app-feedback-menu-04-11); null = la home. */
    val screen: String? = null,
    /** Contratti 1.121 e 1.123, `feedback_app`: i due passi, la bozza (la foto in JPEG, se accesa) e la scelta; null = l'invio resta spento. */
    val feedbackSend: it.pixelbox.cmwatch.rules.Feedback.Link? = null,
)

/**
 * La testata di una pagina (Franz, 03/10 19:19): della home («Master · N aperte», lente, ≡ e sotto la quota) o di una
 * sessione (←, il menu delle sessioni con il suo nome, ≡). Ogni pagina la porta con sé, così scorre e vola insieme a lei.
 */
@Composable
fun PageHeader(
    page: String?, sessions: List<Session>, openCount: Int, now: Long, onPick: (String?) -> Unit, onClosed: () -> Unit,
    menu: MenuActions, quota: (@Composable () -> Unit)? = null, showQuota: Boolean = false,
    menuStartOpen: Boolean = false, sessionMenuStartOpen: Boolean = false,
) {
    Column(Modifier.fillMaxWidth().background(if (page == null) V3.Bg else Cm.bg).then(if (page == null) Modifier.compactRule(V3.Line) else Modifier)) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page != null) {
                // Dalla pagina di una sessione un tocco riporta al riepilogo, dove sta la master (Franz, 03/10 15:25).
                IconButton(onClick = { onPick(null) }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back_to_summary), tint = Cm.text) }
                SessionMenu(sessions, page, now, onPick, onClosed, Modifier.weight(1f), startOpen = sessionMenuStartOpen)
            } else {
                Row(Modifier.weight(1f).padding(start = 12.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.home_title), style = V3.Section.copy(fontSize = 22.sp, lineHeight = 26.sp), color = V3.Tx, modifier = Modifier.alignByBaseline().compactTitle())
                    // Accanto al titolo solo se la larghezza lo permette, mai a schiacciare il resto (Franz 30/10 22:01).
                    if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 400) Text(
                        if (LocalStill.current) "0.2" else it.pixelbox.cmwatch.mobile.BuildConfig.VERSION_NAME, style = V3.Meter, maxLines = 1,
                        modifier = Modifier.testTag("versione-titolo").alignByBaseline(),
                    )
                    Text(
                        pluralStringResource(R.plurals.summary_open, openCount, openCount), style = V3.Small.copy(fontSize = 15.sp), color = V3.Tx2,
                        maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.alignByBaseline(),
                    )
                }
                // Niente «N per te» qui (app-per-te-ti-aspetta-05-11, Franz 05/11 13:48, scelta A, come la web dal 29/10): chi
                // aspetta lo dicono il riquadro e l'elenco «Ti aspettano» della home.
                // La lente solo nella home: la ricerca è di tutte le sessioni, e in una sessione la testa ha già abbastanza comandi.
                menu.onSearch?.let { IconButton(onClick = it) { Icon(Icons.Rounded.Search, stringResource(R.string.search), tint = Cm.text2) } }
            }
            if (page != null) LocalHeadMore.current?.invoke()
            AppMenu(menu, menuStartOpen)
        }
        if (page == null && showQuota) quota?.let { Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) { it() } }
    }
}

/** Il menu ≡ dell'app: apre il pannello (`AppMenuPanel`) al posto della vecchia tendina. */
@Composable
internal fun AppMenu(menu: MenuActions, startOpen: Boolean = false) {
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(startOpen) }
    IconButton(onClick = { open = true }) { Icon(Icons.Rounded.Menu, stringResource(R.string.menu), tint = Cm.actionIcon) }
    // Feedback (app-feedback-menu-04-11): la foto della pagina si fa subito, quando il menu si è chiuso e prima del foglio; si
    // allega solo se la si accende.
    var feedback by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var shot by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<android.graphics.Bitmap?>(null) }
    val view = androidx.compose.ui.platform.LocalView.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val onFeedback = {
        open = false
        scope.launch {
            repeat(2) { androidx.compose.runtime.withFrameNanos { } }
            shot = runCatching { val r = view.rootView; android.graphics.Bitmap.createBitmap(r.width, r.height, android.graphics.Bitmap.Config.ARGB_8888).also { r.draw(android.graphics.Canvas(it)) } }.getOrNull()
            feedback = true
        }
        Unit
    }
    if (open) AppMenuPanel(menu.host, menu.updated, menu.stale, menu.onLaunch, menu.onLavori, menu.onQuadro, menu.onSearch ?: {}, menu.onSettings, onDismiss = { open = false }, onNight = menu.onNight, onFeedback = onFeedback)
    if (feedback) FeedbackSheet(menu.screen ?: stringResource(R.string.feedback_home), shot, menu.feedbackSend, onDismiss = { feedback = false; shot = null })
}
