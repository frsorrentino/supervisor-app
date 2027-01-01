package it.pixelbox.cmwatch.mobile.ui

import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SportsScore
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.SystemRules
import it.pixelbox.cmwatch.rules.AttentionQueue
import it.pixelbox.cmwatch.rules.MasterHome
import it.pixelbox.cmwatch.rules.OutsideSessions
import it.pixelbox.cmwatch.rules.uniqueKeys
import it.pixelbox.cmwatch.rules.ModelText
import it.pixelbox.cmwatch.rules.SessionsText
import it.pixelbox.cmwatch.rules.Summary
import it.pixelbox.cmwatch.rules.Lavori
import it.pixelbox.cmwatch.rules.RecapAgenda
import it.pixelbox.cmwatch.rules.AppUpdate
import it.pixelbox.cmwatch.rules.Commitments
import it.pixelbox.cmwatch.mobile.update.AppUpdater
import it.pixelbox.cmwatch.rules.DayArticle

/** Le righe del nome di ogni scheda di sessione disegnata, per i test della plancia (app-home-sessioni-a-se-08-11). */
internal val LocalNameLines = androidx.compose.runtime.staticCompositionLocalOf<((String, Int) -> Unit)?> { null }

/** Per i test (app-ti-aspetta-titolo-320-10-11): il nome di una sessione e se si legge intero, senza il taglio in fondo; card, testata e scheda. */
internal val LocalNameWhole = androidx.compose.runtime.staticCompositionLocalOf<((String, Boolean) -> Unit)?> { null }

/**
 * Il riepilogo unico (design 03/10, tavola 4): ogni sessione una volta, nei gruppi del bisogno, una riga aperta alla
 * volta; aperta mostra anche i dettagli delle vecchie card di Sessioni. Sotto, «Chiuse · N» e le righe di servizio.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SummaryList(
    model: Summary.Model, onOpen: (String) -> Unit, onAnswer: (String, Int) -> Unit, onStep: (String, String) -> Unit,
    onService: (MasterHome.Row) -> Unit, onClosed: () -> Unit, initiallyOpen: String? = null,
    /**
     * app-riall-2-viste-16-11 (direzione A): con la lista unica Decidi e Verifica diventano «Per te», Dalla master per sessione. Le righe
     * (anche i risultati da guardare) e l'aperto o chiuso li tiene l'Activity, che ha le voci per tutte le viste.
     */
    perTeRows: Int = 0, perTeOpen: androidx.compose.runtime.MutableState<Boolean>? = null,
    /** app-schede-urgenti-28-12: c'è un'urgente non ancora vista: Bacheca si mostra aperta, senza cambiare l'ordine salvato. */
    urgentFold: UrgentFold? = null,
    /** app-riall-3-doppioni-16-11: le righe di «Per te» di ogni sessione, per la chip sulla sua scheda; null senza la lista unica. */
    perTeBySession: Map<String, Int>? = null,
    /** Cosa è aperto, tenuto dall'Activity perché resti quando la lista si rifà (app-frecce-plancia-tablet-07-11). */
    folds: HomeFolds? = null,
    /** Il tablet (Franz, 04/10 14:31): nell'altezza in più, sotto, le schede di «Utilizzo e limiti». */
    footer: (@Composable () -> Unit)? = null,
    /** L'ok a un compito (contratto 1.37), dalla sezione Lavori; la nota vuota vale «ok». */
    onApprove: (task: String, note: String, choice: String?) -> Unit = { _, _, _ -> },
    /** Tocca a te dentro le sessioni (app-sessioni-compatte-06-11): decisioni e verifiche per sessione, e il loro corpo. */
    todo: Map<String, Pair<Int, Int>> = emptyMap(), sessionTodo: (@Composable (String) -> Unit)? = null,
    /** Contratto 1.80: il tasto «Fatto» di una ferma nella card (op `attention_done`). */
    onDone: (AttentionQueue.Done) -> Unit = {},
    /** Contratto 1.37: «Chiudi» per le sessioni finite o doppie senza finestra; `canExit` = il PC accetta /exit. */
    canExit: Boolean = false, onClose: (String, Boolean) -> Unit = { _, _ -> },
    /** Contratto 1.155 (app-chiudi-salva-19-11): la conferma nella card ha «Salva e chiudi» (pieno) e «Chiudi senza salvare». */
    closeSave: Boolean = false,
    /** Il menu contestuale della card (pressione lunga, Franz 14/10 20:58): segui, fai controllare alla master. */
    onFollow: (String, Boolean) -> Unit = { _, _ -> }, onAskMaster: ((String) -> Unit)? = null,
    /** Il menu unico della sessione (app-menu-sessione-03-11): lo stesso della chat, dalle regole di SessionMenu. */
    menuState: it.pixelbox.cmwatch.contract.State? = null,
    mineOf: (String) -> it.pixelbox.cmwatch.rules.SessionMenu.Mine = { _ -> it.pixelbox.cmwatch.rules.SessionMenu.Mine() },
    onMine: ((String, it.pixelbox.cmwatch.rules.SessionMenu.Kind) -> Unit)? = null,
    onOpenInClaude: ((String) -> Unit)? = null, onRestartClean: ((String) -> Unit)? = null,
    now: Long = System.currentTimeMillis() / 1000,
    /** Un foglio aperto sopra la home: niente scorrimento automatico (voce 2). */
    sheetOpen: Boolean = false,
    /** Il riquadro Notte (mockup approvato l'08/10 alle 12:57): il giorno del rapporto, e la pagina quando è arrivata. */
    nightDate: java.time.LocalDate? = null, nightPage: it.pixelbox.cmwatch.rules.NightPage.Page? = null, onNight: () -> Unit = {},
    /** «Utilizzo»: le schede della quota, nella sua sezione richiudibile. */
    usage: (@Composable () -> Unit)? = null,
    /** Le sezioni aperte la prima volta, prima che tu le apra o chiuda. */
    // Esiti sta dentro Sessioni e parte chiusa (app-home-tre-categorie-06-11).
    // Di partenza le voci sono chiuse col loro riassunto (app-home-voci-chiuse-10-11, Franz 10/11 21:28: «Di base, le voci della home
    // devono apparire chiuse, sia da app che da PWA»); restano aperte le sessioni, che stanno a sé. Una voce toccata si ricorda.
    // app-avvisi-posizione-02-12 (proposte A e B): i suggerimenti in Bacheca si aprono da soli, coi primi tre.
    startOpen: Set<String> = setOf("sessions", "suggestions"),
    /**
     * La sessione appena chiusa dal pannello di chiusura, con la riga «chiusa alle …» (Franz, 08/10 18:59, volo al contrario):
     * la sua card in cima alle sessioni è dove la pagina atterra tornando alla home; poi si richiude da sola.
     */
    justClosed: Pair<it.pixelbox.cmwatch.contract.Session, String>? = null,
    /** La sessione chiusa da una card, finché non esce dallo stato o il PC rifiuta (Franz 24/10 13:20: «nessun feedback»). */
    closing: String? = null,
    /** Il Chiudi rifiutato dal relay: la sessione e il motivo in chiaro; [onCloseSeen] lo toglie (app-chiudi-esito-04-11). */
    closeRefused: Pair<String, String>? = null, onCloseSeen: () -> Unit = {},
    /** Contratto 1.120: il rifiuto si può armare; [onCloseArm] (nome, "after" o "force" già confermato). */
    closeArmable: Boolean = false, onCloseArm: ((String, String) -> Unit)? = null,
    /** Contratto 1.83: le domande aperte dei server MCP, in cima; `onElicit` manda la risposta (action, content). */
    elicitations: List<it.pixelbox.cmwatch.contract.Elicitation> = emptyList(),
    onElicit: (it.pixelbox.cmwatch.contract.Elicitation, String, Map<String, String?>) -> Unit = { _, _, _ -> },
    /** Contratto 1.84 (scheda A): i suggerimenti della master, dopo chi ti aspetta; `onSuggestion` = accept | discuss | later | never, o choose con l'opzione (1.88). */
    suggestions: it.pixelbox.cmwatch.rules.Suggestions.Visible? = null,
    onSuggestion: (it.pixelbox.cmwatch.contract.Suggestion, String, String?) -> Unit = { _, _, _ -> },
    /**
     * I Monitoraggi (app-monitoraggi-09-11): l'ultima sezione di Dalla master, una riga per monitoraggio; null o vuota = la sezione non
     * c'è. `onMonitor` apre la scheda, `onNewMonitor` la chat della master con «monitora » nel campo.
     */
    monitors: List<it.pixelbox.cmwatch.contract.MonitorCard>? = null, onMonitor: (String) -> Unit = {}, onNewMonitor: () -> Unit = {},
    /** app-rendiconti-2-02-11 (contratto 1.103): la pagina dei conti; Rendiconti c'è col relay che la sa leggere, Pagella da 10 casi in su. */
    conti: it.pixelbox.cmwatch.contract.ContiPage? = null,
    /** Contratto 1.84 (B4): l'anteprima di cosa si salva chiudendo le finite, poi la chiusura; null = il relay non le ha. */
    closePreview: (suspend (List<String>) -> it.pixelbox.cmwatch.rules.CloseFinished.Preview?)? = null,
    onCloseMany: (List<String>) -> Unit = {},
    /** La scheda Stanotte con i lavori della coda (mockup approvato l'08/10 alle 20:43); null = la riga di prima. */
    tonight: it.pixelbox.cmwatch.rules.TonightCard.Model? = null,
    /**
     * La sezione «Lavori» (mockup approvato il 22/10): al posto di Da approvare, Impegni e Recap, solo le righe che hanno
     * un tasto (gli ok, le prime due cose da fare fuori dalla chat, la prima che può fare Claude) e la riga «Tutti i lavori».
     * `foryou` null = relay senza impegni e senza agenda: la sezione non c'è.
     */
    foryou: Lavori.ForYouGroups? = null, lavoriLine: String? = null, lavoriCount: Int? = null, lavoriInfo: it.pixelbox.cmwatch.rules.SlotInfo.LavoriInfo? = null, /** I corpi delle voci del programma del 01/11, per chiave: si aprono sul posto (Franz 02/11 08:05). */ sectionBodies: Map<String, @Composable () -> Unit> = emptyMap(), onLavori: () -> Unit = {},
    onAgendaEdit: (RecapAgenda.Edit) -> Unit = {}, onStart: (it.pixelbox.cmwatch.rules.RecapActions.Action) -> Unit = {},
    onDoneForPerson: (it.pixelbox.cmwatch.contract.Commitment) -> Unit = {},
    today: java.time.LocalDate = java.time.LocalDate.now(),
    /** Sul tablet senza colonne Lavori e Utilizzo stanno nel cruscotto a destra (variante B, 09/10): qui non si ripetono. */
    showLavori: Boolean = true, showUsage: Boolean = true,
    /**
     * «Utilizzo e limiti» dal menu, la riga della quota in alto e l'avviso in una sessione portano qui (Utilizzo unito,
     * 09/10): a ogni nuovo valore la sezione si apre, la lista ci arriva e i pannelli si illuminano un attimo.
     */
    usageFocus: Int = 0,
    /**
     * L'ultimo salto già fatto, tenuto da chi ospita la lista: una lista ricreata (il ritorno da una sessione col volo) non lo
     * rifà. Senza, la home scappava su Utilizzo sotto il volo (Franz, 09/10 18:27: «il volo è peggiorato»).
     */
    usageSeen: Int = 0, onUsageFocused: (Int) -> Unit = {},
    /** ▶ sul dettaglio di «Approfondisci» (09/10 16:31). */
    onSpeak: ((String) -> Unit)? = null,
    /** Dove la lista era arrivata (primo elemento e scarto), tenuto da chi la ospita: ricreata, riparte da lì (09/10 17:23). */
    scrollMemo: IntArray? = null,
    /** P6 (21/10): la card dell'aggiornamento in cima quando una release nuova è pronta; null o senza release = niente. */
    update: AppUpdater.Ui? = null, onInstallUpdate: (AppUpdate.Release) -> Unit = {}, onDismissUpdate: (String) -> Unit = {},
    /** Contratto 1.90, la sezione «Sistema»: null con un relay precedente; `onSystem` null = sola lettura (demo, relay senza l'op). */
    system: it.pixelbox.cmwatch.contract.SystemStatus? = null, ops: List<String>? = null,
    onSystem: ((it.pixelbox.cmwatch.contract.CmdOp, String) -> Unit)? = null,
    /** I KPI 6, 11 e 18 (compito app-kpi-medie-25-10): la cronologia di oggi di tutte le sessioni; null finché non c'è. */
    /** Contratto 1.97: l'ordine scelto trascinando un titolo di sezione; null = il relay non lo sa fare. */
    onHomeOrder: ((List<String>) -> Unit)? = null,
    kpiPage: it.pixelbox.cmwatch.contract.TimelinePage? = null, kpiState: it.pixelbox.cmwatch.contract.State? = null,
    /** I tre box in alto aprono la loro pagina (app-box-cliccabili-29-10). */
    onBox: (HomeBox) -> Unit = {},
    /** La riga della quota nel tabellone apre il quadro (stile «Studio e Diretta», 30/10: era nella testata). */
    onQuota: () -> Unit = {},
    /** Contratto 1.96: le cifre dell'op `kpi` (proposte 10, 12, 13, 17, compito app-kpi-dati-relay-25-10); null finché non arrivano. */
    kpiData: it.pixelbox.cmwatch.contract.KpiData? = null,
    /** Contratto 1.156: il tocco su un turno o su un file di «Risultati» apre la sessione su quella voce della chat. */
    onJump: ((session: String, entry: String) -> Unit)? = null,
    /** Contratto 1.95: la sezione «Plugin e skill»; null = relay senza le op. `pluginsInitial` per i test. */
    plugins: it.pixelbox.cmwatch.contract.PluginsSummary? = null,
    onPluginsLoad: (suspend () -> it.pixelbox.cmwatch.contract.PluginsPage?)? = null,
    onPluginCmd: (suspend (it.pixelbox.cmwatch.contract.CmdOp, String?) -> it.pixelbox.cmwatch.contract.CmdResult?)? = null,
    pluginsRunner: it.pixelbox.cmwatch.rules.PluginsRun? = null,
    pluginsInitial: it.pixelbox.cmwatch.contract.PluginsPage? = null,
    /**
     * Una colonna della plancia del tablet (come `part` di Home.svelte, app-tablet-come-pwa-03-11): solo le sezioni di queste
     * categorie, una dopo l'altra, ognuna con prima le voci che Franz tiene in cima; aperte e ferme, senza tabellone, etichette
     * di categoria né riordino. `partHead` resta in alto finché si scorre la sua categoria, `partFoot` le chiude.
     */
    parts: List<String>? = null,
    partHead: (@Composable (String) -> Unit)? = null,
    partFoot: (@Composable (String) -> Unit)? = null,
    /**
     * app-entrata-home-27-11: la home dell'app, che alla prima apertura del processo entra a blocchi ([HomeEntrance]). La chiede solo
     * MainActivity; test, anteprime e colonne della plancia restano fermi.
     */
    entrance: Boolean = false,
) {
    // Pressione lunga su una voce riordinabile (Franz 31/10 14:27, supera la regola delle 01:01): niente si chiude e niente cambia
    // posto alla pressione. La sezione resta dov'è, attenuata e com'era; una copia del titolo segue il dito. Il gesto lo legge la
    // lista e non la voce: una voce che si sposta sotto il dito falserebbe le proprie coordinate e il suo gesto morirebbe con lei.
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val saveOrder by androidx.compose.runtime.rememberUpdatedState(onHomeOrder)
    // Un oggetto solo per tutta la vita della home: il gesto lo cattura una volta sola e non deve restare con uno vecchio.
    val sentOrder = rememberSentOrder(kpiState?.homeOrder)
    val savedOrder = sentOrder.shown
    // La home per categorie (Franz 02/11 16:44, app-home-categorie-02-11): l'ordine piatto è quello delle sezioni dentro le categorie.
    // app-avvisi-posizione-02-12 (Franz 03/12: «suggerimenti non dovrebbe più apparire in bacheca»): i suggerimenti stanno solo nella
    // sottosezione «Avvisi e suggerimenti» di Sessioni, né in Bacheca né sul tabellone. L'ordine salvato li tiene: qui non si mostrano.
    val cats = it.pixelbox.cmwatch.rules.HomeCats.decode(savedOrder).map { c -> c.copy(sections = c.sections - "suggestions") }
    // Lo spazio in cima (app-home-in-cima-02-11): le voci di qualsiasi categoria che Franz tiene sopra le categorie, poi il bordo.
    val up = it.pixelbox.cmwatch.rules.HomeCats.top(savedOrder) - "suggestions"
    val homeOrder = it.pixelbox.cmwatch.rules.HomeCats.flat(up, cats)
    val catsNow by androidx.compose.runtime.rememberUpdatedState(cats)
    val upNow by androidx.compose.runtime.rememberUpdatedState(up)
    fun catFor(k: String): String? = it.pixelbox.cmwatch.rules.HomeCats.catFor(k)
    // Le categorie che hanno disegnato qualcosa: l'etichetta di una categoria aperta e vuota non resta da sola.
    val catHas = remember { mutableMapOf<String, Boolean>() }
    var catFocus by remember { mutableStateOf<String?>(null) }
    // Lo slot del tabellone (Franz 01/11 14:25): l'aggancio salvato nella lista, l'allarme della settimana passa davanti.
    // Lo slot di una voce sola non c'è più: le voci stanno sul tabellone, fino a quattro (app-tabellone-quattro-02-11); nello slot
    // entra solo Utilizzo con l'allarme della settimana, come prima.
    val savedPin: String? = null
    val weekSlot = kpiState?.let { st -> it.pixelbox.cmwatch.rules.UtilizzoRules.weekSlot(st.quota, now) }.takeIf { usage != null && showUsage && parts == null }
    // app-utilizzo-una-barra-03-11: la barra fissa delle 5 ore lascia il tabellone; una finestra vicina al limite (5 ore o settimana) ci
    // entra da sola, in ambra, finché dura. Il nome resta quello di quando scattava solo la settimana.
    val usageAlarm = kpiState?.let { st -> it.pixelbox.cmwatch.rules.UtilizzoRules.usageAlarm(st.quota, now) }.takeIf { usage != null && showUsage && parts == null }
    val weekAlarm = usageAlarm != null
    // Variante B del tabellone (app-tabellone-utilizzo-b-13-11): l'utilizzo è il terzo blocco, non più una riga; con una finestra
    // vicina al limite il blocco dice quella (le 5 ore o la settimana) col suo colore.
    val usageInBoard = weekSlot != null || usageAlarm != null
    val pin = it.pixelbox.cmwatch.rules.HomeOrder.slot(savedPin, weekAlarm)
    val savedPinNow by androidx.compose.runtime.rememberUpdatedState(savedPin)
    val savedOrderNow by androidx.compose.runtime.rememberUpdatedState(savedOrder)
    val alarmNow by androidx.compose.runtime.rememberUpdatedState(weekAlarm)
    var boardBox by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    val shownOrder by androidx.compose.runtime.rememberUpdatedState(homeOrder)
    var dragOrder by remember { mutableStateOf<List<String>?>(null) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragY by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var dragGhostShift by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var ghostFly by remember { mutableStateOf<String?>(null) }
    val ghostY = remember { androidx.compose.animation.core.Animatable(0f) }
    val ghostScope = androidx.compose.runtime.rememberCoroutineScope()
    val flightOff = animationsOff()
    val dragZones = remember { mutableMapOf<String, Pair<String, androidx.compose.ui.layout.LayoutCoordinates>>() }
    val dragPresent = remember { mutableSetOf<String>() }
    var dragBox by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    // Il tabellone è l'unico punto di rilascio (Franz 02/11 20:45, app-tabellone-quattro-02-11): una sezione di qualsiasi categoria,
    // finché le voci sono meno di quattro; Utilizzo con l'allarme resta dov'è.
    fun boardTakes(held: String): Boolean = catFor(held) != null && !(alarmNow && held == "usage") && held !in upNow && upNow.size < it.pixelbox.cmwatch.rules.HomeCats.BOARD_MAX
    fun overSlot(held: String, y: Float): Boolean {
        val box = dragBox?.takeIf { it.isAttached }
        val r = boardBox?.takeIf { it.isAttached }?.let { b -> box?.localBoundingBoxOf(b, false) } ?: return false
        return held !in upNow && catFor(held) != null && y >= r.top && y <= r.bottom
    }
    // Una voce di In cima presa (app-cima-rilascio-reset-03-11): sotto il bordo tutta la zona è un solo bersaglio che la rimette al suo
    // posto; sopra si riordina solo fra le voci di In cima. `offEdge`: dove comincia il bersaglio, nelle coordinate della lista.
    var offEdge by remember { androidx.compose.runtime.mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    fun edgeTop(): Float {
        val box = dragBox?.takeIf { b -> b.isAttached } ?: return Float.POSITIVE_INFINITY
        dragZones.values.firstOrNull { (k, c) -> k == it.pixelbox.cmwatch.rules.HomeCats.EDGE && c.isAttached }?.let { (_, c) -> return box.localBoundingBoxOf(c, false).top }
        // Il bordo fuori schermo: sotto se si vede ancora una voce di In cima, altrimenti è già passato in alto.
        return if (dragZones.values.any { (k, c) -> k in upNow && c.isAttached }) Float.POSITIVE_INFINITY else Float.NEGATIVE_INFINITY
    }
    fun sectionDrag(key: String): Modifier = if (onHomeOrder == null) Modifier else Modifier.onGloballyPositioned { dragZones[key] = key to it }
    // Categorie aperte o chiuse, spostate fra loro: si salva subito con la cima e lo slot di adesso (app-home-in-cima-02-11).
    fun setCats(next: List<it.pixelbox.cmwatch.rules.HomeCats.Cat>) {
        val full = it.pixelbox.cmwatch.rules.HomeCats.encode(next, savedPinNow, upNow) ?: emptyList()
        sentOrder.send(full); saveOrder?.invoke(full)
    }
    val f = folds ?: remember { HomeFolds(HomeFolds.cardOf(initiallyOpen)) }
    // Bacheca aperta da un'urgente resta aperta anche dopo la risposta: se no si richiuderebbe sotto il dito.
    var urgentHeld by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(urgentFold?.open) { if (urgentFold?.open == true) urgentHeld = true }
    var openWork by rememberSaveable { mutableStateOf<String?>(null) }
    // Sezioni richiudibili (Franz, 08/10 12:30): restano come le hai lasciate anche alla prossima apertura. File nuovo col
    // riordino (app-home-riordino-29-10): Utilizzo parte chiusa anche per chi l'aveva aperta, come nella web.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { runCatching { ctx.getSharedPreferences("home_sections_2", android.content.Context.MODE_PRIVATE) }.getOrNull() }
    fun section(key: String): androidx.compose.runtime.MutableState<Boolean> = if (parts != null) f.state("plancia.$key", key in startOpen) else mutableStateOf(runCatching { prefs?.getBoolean(key, key in startOpen) }.getOrNull() ?: (key in startOpen))
    // app-titolo-sessioni-24-11 (Franz 24/11 09:41: «di base solo la sezione sessioni deve essere aperta»): all'aggiornamento Sessioni si
    // apre una volta, anche se era stata chiusa sul tabellone; le categorie si chiudono una volta da HomeCats (rev:8). Dopo si ricorda.
    var sessionsOpen by remember {
        section("sessions").also { s ->
            if (parts == null && "sessions" in startOpen && prefs != null && runCatching { !prefs.getBoolean("sessioni_titolo", false) }.getOrDefault(false)) {
                s.value = true
                runCatching { prefs.edit().putBoolean("sessions", true).putBoolean("sessioni_titolo", true).apply() }
            }
        }
    }
    // app-tabellone-filtro-25-11: il filtro del tabellone apre Sessioni senza ricordarlo, e togliendolo si torna come prima.
    androidx.compose.runtime.LaunchedEffect(f.boardFilter) {
        val n = it.pixelbox.cmwatch.rules.Kpi.boardFold(f.boardFilter, it.pixelbox.cmwatch.rules.Kpi.SessionsFold(sessionsOpen, f.sessionsByFilter))
        if (n.open != sessionsOpen) sessionsOpen = n.open
        f.sessionsByFilter = n.byFilter
    }
    var usageOpen by remember { section("usage") }
    var esitiOpen by remember { section("esiti") }
    // app-avvisi-posizione-02-12: all'aggiornamento i suggerimenti si aprono una volta, anche se erano stati chiusi; dopo si ricorda.
    var suggestionsOpen by remember {
        section("suggestions").also { s ->
            if (parts == null && "suggestions" in startOpen && prefs != null && runCatching { !prefs.getBoolean("suggerimenti_aperti", false) }.getOrDefault(false)) {
                s.value = true
                runCatching { prefs.edit().putBoolean("suggestions", true).putBoolean("suggerimenti_aperti", true).apply() }
            }
        }
    }
    // app-avvisi-posizione-02-12 (03/12): la sottosezione «Avvisi e suggerimenti» si chiude con la freccia e lo stato resta sul dispositivo;
    // un avviso Heads up nuovo la riapre da sola, un suggerimento nuovo cambia solo il numero (Suggestions.bandSeen).
    var bandOpen by remember { mutableStateOf(runCatching { prefs?.getBoolean("avvisi_aperti", true) }.getOrNull() ?: true) }
    val bandIds = suggestions?.all.orEmpty().map { x -> x.id }
    androidx.compose.runtime.LaunchedEffect(bandIds) {
        val all = suggestions?.all.orEmpty()
        if (all.isEmpty()) return@LaunchedEffect
        val seen = runCatching { prefs?.getStringSet("avvisi_visti", null) }.getOrNull().orEmpty()
        val r = it.pixelbox.cmwatch.rules.Suggestions.bandSeen(all, seen)
        if (r.reopen) bandOpen = true
        runCatching { prefs?.edit()?.let { e -> if (r.reopen) e.putBoolean("avvisi_aperti", true); e.putStringSet("avvisi_visti", r.seen).apply() } }
    }
    val toggleBand = { bandOpen = !bandOpen; runCatching { prefs?.edit()?.putBoolean("avvisi_aperti", bandOpen)?.apply() }; Unit }
    var lavoriOpen by remember { section("lavori") }
    var pluginsOpen by remember { section("plugins") }
    var laterOpen by remember(f) { f.state("later", false) }
    var sysManual by remember { mutableStateOf<SystemRules.Manual?>(null) }
    // I KPI: per ogni sessione i suoi eventi di oggi, la voce viva prima di una chiusa omonima.
    val kpiEvents = remember(kpiPage) { kpiPage?.sessions?.sortedBy { it.live }?.associate { it.session to it.events } }
    // Contratto 1.84 (B4): le sessioni di «Chiudi le finite» in attesa della conferma, e l'anteprima del PC.
    var closeAsk by remember { mutableStateOf<List<String>?>(null) }
    var preview by remember { mutableStateOf<it.pixelbox.cmwatch.rules.CloseFinished.Preview?>(null) }
    var previewDone by remember { mutableStateOf(false) }
    closeAsk?.let { names ->
        androidx.compose.runtime.LaunchedEffect(names) { previewDone = false; preview = closePreview?.invoke(names); previewDone = true }
        CloseFinishedDialog(preview, previewDone, onDismiss = { closeAsk = null; preview = null }) { ok -> closeAsk = null; preview = null; onCloseMany(ok) }
    }
    // Le sezioni della plancia non toccano quelle salvate della home del telefono.
    fun save(key: String, v: Boolean) { if (parts == null) runCatching { prefs?.edit()?.putBoolean(key, v)?.apply() } }
    /** `hot`: ha qualcosa per Franz, filo e numero in ambra (app-richiede-te-righe-02-11). */
    class NewRow(val title: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector, val count: String, val tag: String, val open: androidx.compose.runtime.MutableState<Boolean>, val hot: Boolean = false)
    val newOpen = remember { (it.pixelbox.cmwatch.rules.HomeOrder.TOP + "da_guardare" + "monitors" + "rendiconti" + "pagella").associateWith { k -> section(k) } }
    // I corpi delle voci per chiave; i Monitoraggi il loro (app-monitoraggi-09-11).
    // La sezione c'è appena il riassunto dice che ci sono Monitoraggi, anche prima delle schede (app-monitoraggi-attesa-10-11): allora le
    // righe sono «in arrivo».
    val monitorsSection = it.pixelbox.cmwatch.rules.Monitors.section(kpiState?.monitors, monitors)
    val bodies: Map<String, @Composable () -> Unit> = monitorsSection?.let { sec -> sectionBodies + ("monitors" to @Composable { val ms = monitors; if (sec.loading || ms == null) MonitorsLoading() else MonitorsCard(ms, onMonitor, onNewMonitor) }) } ?: sectionBodies
    fun newRow(key: String): NewRow? {
        if (key !in bodies) return null
        val icons = androidx.compose.material.icons.Icons.Outlined
        // Grigia finché nessuno è da guardare: allora il numero si accende (app-monitoraggi-09-11).
        if (key == "monitors") return monitorsSection?.let { sec ->
            NewRow(R.string.monitors_title, androidx.compose.material.icons.Icons.AutoMirrored.Outlined.ShowChart, sec.count.toString(), "home-sez-monitoraggi", newOpen.getValue(key), it.pixelbox.cmwatch.rules.Monitors.looking(kpiState?.monitors, monitors) > 0)
        }
        // app-rendiconti-2-02-11: Rendiconti in Lavori coi clienti del mese; Pagella in Risorse, solo con righe da 10 casi in su.
        if (key == "rendiconti") return conti?.let { c -> NewRow(R.string.home_sec_reports, icons.Description, c.clienti.size.toString(), "home-rendiconti", newOpen.getValue(key)) }
        if (key == "pagella") return it.pixelbox.cmwatch.rules.ContiRules.pagellaRows(conti?.pagella).size.takeIf { n -> n > 0 }?.let { n -> NewRow(R.string.home_sec_scorecard, icons.MilitaryTech, n.toString(), "home-pagella", newOpen.getValue(key)) }
        val st = kpiState ?: return null
        val open = newOpen[key] ?: return null
        return when (key) {
            // Con la domanda aperta chiede Franz: in ambra come le altre voci di Tocca a te (master 02/11 02:08, app-bug-notte-03-11).
            "prima_raccolta" -> st.primaRaccolta?.let { p -> NewRow(R.string.prima_title, icons.Checklist, "${p.done}/${p.total}", "home-prima-raccolta", open, it.pixelbox.cmwatch.rules.PrimaRaccolta.asking(p)) }
            "seguiti" -> it.pixelbox.cmwatch.rules.Seguiti.total(st.seguiti).takeIf { n -> n > 0 }?.let { n -> NewRow(R.string.home_sec_follow, icons.Update, n.toString(), "home-seguiti", open) }
            // Verifica (app-tocca-sezioni-06-11): le prove e i lavori consegnati da guardare in una voce sola.
            // Con la lista unica le prove stanno in «Per te» (app-riall-2-viste-16-11) e qui restano i lavori non visti, «Risultati»: grigia,
            // perché guardarli non ferma nessuno (app-per-te-solo-scelte-26-12).
            "prove" -> if (st.attese != null) st.results?.nUnseen?.takeIf { n -> n > 0 }?.let { n -> NewRow(R.string.watch_results, icons.Visibility, n.toString(), "home-risultati", open) } else {
                val n = it.pixelbox.cmwatch.rules.ToccaRules.counts(st).prove
                val look = st.results?.nUnseen ?: 0
                if (st.prove?.let { p -> p.n + p.ko + p.red > 0 } == true || look > 0) NewRow(R.string.home_sec_verify, icons.Science, (n + look).toString(), "home-da-provare", open, n > 0) else null
            }
            // Prima raccolta sta dentro Decidi finché c'è (app-sezioni-accorpate-03-11, scelta A).
            // Con la lista unica Decidi è «Per te», Dalla master per sessione: tutte le voci, il numero sono le righe (app-riall-2-viste-16-11).
            // app-standby-per-te-26-11: c'è anche coi soli compiti in stand by, senza numero (non aspettano Franz), così si possono riprendere.
            "decisioni" -> if (st.attese != null) (if (perTeRows > 0 || it.pixelbox.cmwatch.rules.StandBy.items(st.commitments).isNotEmpty())
                    NewRow(R.string.fy_title, icons.PanTool, if (perTeRows > 0) perTeRows.toString() else "", "home-per-te", perTeOpen ?: open, perTeRows > 0) else null)
                else it.pixelbox.cmwatch.rules.ToccaRules.counts(st).decidi.takeIf { n -> n > 0 || st.primaRaccolta != null }?.let { n -> NewRow(R.string.fy_title, icons.PanTool, if (n > 0) n.toString() else "", "home-da-decidere", open, true) }
            // Contratto 1.106 (app-da-guardare-02-11): c'è finché qualcosa di consegnato non è ancora visto.
            "da_guardare" -> st.results?.takeIf { x -> x.nUnseen > 0 }?.let { x -> NewRow(R.string.home_sec_look, icons.Visibility, x.nUnseen.toString(), "home-da-guardare", open) }
            else -> null
        }
    }
    fun toggleNew(r: NewRow, key: String) { r.open.value = !r.open.value; save(key, r.open.value) }
    // Il riassunto a destra di una voce chiusa: per i Monitoraggi quanti sono da guardare, altrimenti niente.
    @Composable fun rightOf(key: String): String? =
        if (key == "monitors") monitorsSection?.let { _ -> it.pixelbox.cmwatch.rules.Monitors.looking(kpiState?.monitors, monitors) }?.takeIf { n -> n > 0 }?.let { n -> stringResource(R.string.monitors_look, n) }
        else if (key == "rendiconti") conti?.let { c -> it.pixelbox.cmwatch.rules.ContiRules.monthName(c.mese, androidx.compose.ui.platform.LocalConfiguration.current.locales[0]) }
        else newRight(key, kpiState)
    // Rilasciata sul tabellone, la voce resta aperta col suo contenuto in vista (Franz 02/11 20:45).
    // Presa una voce di In cima, le voci di In cima restano con la sola testata, così sotto si vede il bersaglio (Franz 03/11 12:05,
    // app-cima-rilascio-reset-03-11). Al rilascio tornano come erano: niente si salva.
    val shutForDrag = remember { mutableMapOf<String, Any?>() }
    fun shutTop(keys: List<String>) {
        shutForDrag.clear()
        keys.forEach { k ->
            when (k) {
                "sessions" -> { shutForDrag[k] = sessionsOpen; sessionsOpen = false }
                "usage" -> { shutForDrag[k] = usageOpen; usageOpen = false }
                "esiti" -> { shutForDrag[k] = esitiOpen; esitiOpen = false }
                "suggestions" -> { shutForDrag[k] = suggestionsOpen; suggestionsOpen = false }
                "lavori" -> { shutForDrag[k] = lavoriOpen; lavoriOpen = false }
                "plugins" -> { shutForDrag[k] = pluginsOpen; pluginsOpen = false }
                "system" -> { shutForDrag[k] = sysManual; system?.let { s -> sysManual = SystemRules.Manual(s.level, false) } }
                else -> newOpen[k]?.let { o -> shutForDrag[k] = o.value; o.value = false }
            }
        }
    }
    fun reopenTop() {
        shutForDrag.forEach { (k, v) ->
            when (k) {
                "sessions" -> sessionsOpen = v as Boolean
                "usage" -> usageOpen = v as Boolean
                "esiti" -> esitiOpen = v as Boolean
                "suggestions" -> suggestionsOpen = v as Boolean
                "lavori" -> lavoriOpen = v as Boolean
                "plugins" -> pluginsOpen = v as Boolean
                "system" -> sysManual = v as SystemRules.Manual?
                else -> newOpen[k]?.value = v as Boolean
            }
        }
        shutForDrag.clear()
    }
    fun openOnBoard(k: String) {
        when (k) {
            "sessions" -> sessionsOpen = true
            "usage" -> usageOpen = true
            "esiti" -> esitiOpen = true
            "suggestions" -> suggestionsOpen = true
            "lavori" -> lavoriOpen = true
            "system" -> sysManual = system?.let { s -> SystemRules.Manual(s.level, true) }
            else -> newOpen[k]?.value = true
        }
        if (k != "system") save(k, true)
    }
    // Il segnale di una categoria chiusa (Franz: «un segnale, non uno spostamento»): in ambra quando c'è qualcosa da sapere.
    val catBits: @Composable (String) -> Pair<List<CatBit>, Boolean> = { id ->
        val none = listOf(CatBit(stringResource(R.string.cat_sig_none)))
        // Le voci nella riga chiusa nell'ordine della lista aperta (app-home-nomi-02-11, punto 4).
        val order = cats.firstOrNull { c -> c.id == id }?.sections.orEmpty()
        fun inOrder(parts: List<Pair<String, CatBit?>>) = parts.filter { p -> p.second != null }.sortedBy { p -> order.indexOf(p.first) }.map { p -> p.second!! }
        when (id) {
            "out" -> {
                val out = if ("esiti" in up) null else it.pixelbox.cmwatch.rules.Kpi.outcomes(kpiPage, now, java.time.ZoneId.systemDefault())
                // Lo stesso numero del riquadro «esiti oggi»; un fallito è rosso nella riga ma non la fa ambra (mockup, riga 1).
                val red = out?.red?.size ?: 0
                val n = out?.settled ?: 0
                if (n + red == 0) none to false
                else listOfNotNull(CatBit(stringResource(R.string.cat_sig_today, n)), if (red > 0) CatBit(pluralStringResource(R.plurals.cat_sig_failed, red, red), V3.Red) else null) to false
            }
            "tools" -> {
                // Una voce in cima esce anche dal segnale della sua categoria (Franz 02/11 19:26).
                val w = weekSlot.takeIf { "usage" !in up }
                val sy = system.takeIf { "system" !in up }
                val bits = inOrder(listOf("usage" to w?.let { x -> CatBit("${x.pct}%") }, "system" to sy?.let { s -> CatBit(stringResource(R.string.cat_sig_load, SystemRules.num(s.loadPerCore, italian()))) }))
                bits.ifEmpty { none } to ((w?.alarm == true) || (sy != null && sy.level != "green"))
            }
            "you" -> {
                // Le voci che la accendono (app-richiede-te-righe-02-11): Da decidere, Da provare e, con voci, Suggerimenti (Franz 20:52).
                // Contratto 1.113: lo stesso conto del menu e del registro, dal relay (app-pulizia-tocca-03-11).
                val tc = kpiState?.let(it.pixelbox.cmwatch.rules.ToccaRules::counts)
                // Con la lista unica le righe di «Per te» al posto di decisioni e prove (app-riall-2-viste-16-11).
                val uni = kpiState?.attese != null
                val fy = if (!uni || "decisioni" in up) 0 else perTeRows
                val d = if (uni || "decisioni" in up) 0 else tc?.decidi ?: 0
                val p = if (uni || "prove" in up) 0 else tc?.prove ?: 0
                val look = if (!uni || "prove" in up) 0 else kpiState?.results?.nUnseen ?: 0
                // I suggerimenti non stanno più in Bacheca (app-avvisi-posizione-02-12): non contano nella sua riga.
                val s = 0
                // Prima raccolta che aspetta te accende la riga anche lei (app-bug-notte-03-11).
                val pr = kpiState?.primaRaccolta?.takeIf { x -> !uni && it.pixelbox.cmwatch.rules.PrimaRaccolta.asking(x) && "decisioni" !in up }
                // I Monitoraggi solo quando uno è da guardare, in ambra; altrimenti non contano (app-monitoraggi-09-11).
                val mo = if ("monitors" in up || (monitors == null && kpiState?.monitors == null)) 0 else it.pixelbox.cmwatch.rules.Monitors.looking(kpiState?.monitors, monitors)
                // Le parti per importanza (Franz 03/11 08:07, variante 1): prima quel che ti chiede qualcosa adesso; Suggerimenti in grigio e
                // per ultimo, cade per primo quando non c'è posto (app-riassunti-una-riga-03-11).
                listOfNotNull(
                    fy.takeIf { n -> n > 0 }?.let { n -> CatBit(stringResource(R.string.cat_sig_for_you, n)) },
                    d.takeIf { n -> n > 0 }?.let { n -> CatBit(stringResource(R.string.cat_sig_decide, n)) },
                    p.takeIf { n -> n > 0 }?.let { n -> CatBit(stringResource(R.string.cat_sig_test, n)) },
                    pr?.let { CatBit("${stringResource(R.string.prima_title)} ${stringResource(R.string.home_prima_ask)}") },
                    mo.takeIf { n -> n > 0 }?.let { n -> CatBit(pluralStringResource(R.plurals.cat_sig_monitors, n, n)) },
                    // I risultati non visti si dicono, in grigio, senza accendere la riga (app-per-te-solo-scelte-26-12).
                    look.takeIf { n -> n > 0 }?.let { n -> CatBit(stringResource(R.string.home_verify_look, n), V3.Tx2) },
                    s.takeIf { n -> n > 0 }?.let { n -> CatBit(pluralStringResource(R.plurals.cat_sig_suggestions, n, n), V3.Tx2) },
                ).ifEmpty { none } to (fy + d + p + s + mo > 0 || pr != null)
            }
            else -> {
                // Lavori chiusa (app-home-sessioni-a-se-08-11, tavola A): «N in corso · N esiti» nell'ordine della lista aperta; un
                // rosso fra gli esiti è rosso nella riga.
                val out = if ("esiti" in up) null else it.pixelbox.cmwatch.rules.Kpi.outcomes(kpiPage, now, java.time.ZoneId.systemDefault())
                val done = (out?.settled ?: 0) + (out?.red?.size ?: 0)
                val p = lavoriCount?.takeIf { "lavori" !in up } ?: 0
                inOrder(listOf(
                    "lavori" to p.takeIf { x -> x > 0 }?.let { x -> CatBit(stringResource(R.string.cat_sig_progress, x)) },
                    "esiti" to done.takeIf { x -> x > 0 }?.let { x -> CatBit(pluralStringResource(R.plurals.cat_sig_outcomes, x, x), if (out?.red.isNullOrEmpty()) null else V3.Red) },
                )).ifEmpty { none } to false
            }
        }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(scrollMemo?.get(0) ?: 0, scrollMemo?.get(1) ?: 0)
    // app-preferiti-12-12 (Franz 12/12 07:49): la stellina della testata di Sessioni scorre fino alla sezione Preferiti. La voce può non
    // essere ancora composta: si scorre a passi finché compare, poi le si va sopra.
    val favN = menuState?.let { fs -> it.pixelbox.cmwatch.rules.Favorites.favoritesOf(fs).size } ?: 0
    val favScope = androidx.compose.runtime.rememberCoroutineScope()
    val jumpToFavorites: () -> Unit = {
        favScope.launch {
            repeat(12) {
                val at = listState.layoutInfo.visibleItemsInfo.firstOrNull { v -> v.key == FAV_KEY }
                if (at != null) { listState.animateScrollToItem(at.index); return@launch }
                if (!listState.canScrollForward) return@launch
                listState.animateScrollBy(listState.layoutInfo.viewportSize.height * 0.8f)
            }
        }
    }
    // Effetto D: quanto è scesa la lista, per la testata che si compatta (`HomeScroll`); oltre la prima voce vale «molto».
    if (parts == null) androidx.compose.runtime.DisposableEffect(listState) { onDispose { HomeScroll.px.floatValue = 0f } }
    if (parts == null) androidx.compose.runtime.LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { if (listState.firstVisibleItemIndex > 0) 1000f else listState.firstVisibleItemScrollOffset.toFloat().coerceAtMost(1000f) }
            .collect { HomeScroll.px.floatValue = it }
    }
    if (parts == null) androidx.compose.runtime.LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.canScrollForward }.collect { HomeScroll.more.value = it }
    }
    if (scrollMemo != null) androidx.compose.runtime.LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (i, o) -> scrollMemo[0] = i; scrollMemo[1] = o }
    }
    var usageFlash by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(catFocus) {
        val id = catFocus ?: return@LaunchedEffect
        // Come per Utilizzo: dalla cima si scende finché la categoria non entra in vista, poi la si porta in alto.
        listState.scrollToItem(0)
        repeat(40) {
            androidx.compose.runtime.withFrameNanos { }
            val at = listState.layoutInfo.visibleItemsInfo.firstOrNull { i -> i.key == id }
            if (at != null) { listState.animateScrollToItem(at.index); catFocus = null; return@LaunchedEffect }
            if (!listState.canScrollForward) { catFocus = null; return@LaunchedEffect }
            listState.scrollBy(600f)
        }
        catFocus = null
    }
    androidx.compose.runtime.LaunchedEffect(usageFocus) {
        if (usageFocus == 0 || usageFocus == usageSeen || usage == null || !showUsage) return@LaunchedEffect
        onUsageFocused(usageFocus)
        usageOpen = true; save("usage", true)
        // La sezione può stare sotto lo schermo: dalla cima si scende finché il suo titolo non entra in vista, poi ci si ferma.
        listState.scrollToItem(0)
        // Nello slot è già in cima.
        if (pin == "usage") return@LaunchedEffect
        repeat(30) {
            androidx.compose.runtime.withFrameNanos { }
            val at = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "sec-usage" }
            if (at != null) { listState.scrollToItem(at.index); usageFlash = true; kotlinx.coroutines.delay(1_200); usageFlash = false; return@LaunchedEffect }
            if (!listState.canScrollForward) return@LaunchedEffect
            listState.scrollBy(listState.layoutInfo.viewportSize.height * 0.8f)
        }
    }
    // Una lista «pigra» con le card riconosciute dal nome della sessione: quando una sessione cambia gruppo (da «Al lavoro» a
    // «Ha finito») la sua card scivola al posto nuovo e le altre si spostano (osservazioni del 03/10, transizione 4).
    val off = animationsOff()
    // app-entrata-home-27-11: la corsa dell'entrata, solo per la prima home del processo e mai col movimento ridotto. Le posizioni vanno
    // ai blocchi composti nei primi due fotogrammi; chi arriva dopo, scorrendo o con un dato nuovo, compare fermo.
    val entrata = remember { if (entrance && parts == null) HomeEntrance.start(off) else null }
    // app-tabellone-aggancio-13-12 (Franz 13/12 09:17, variante A «Lastra»): la fascia e la riga Sessioni si agganciano al tabellone al
    // primo disegno della home del processo e quando arrivano; mai scorrendo né tornando alla home. Le presenze di adesso, a ogni composizione.
    val dockRun = remember { if (entrance && parts == null) AggancioRun(HomeEntrance.firstNow, off) else null }
    val dockSess = parts == null && (model.rows.isNotEmpty() || justClosed != null)
    dockRun?.update(band = dockSess && suggestions?.shown?.isNotEmpty() == true, sessions = dockSess, nowMs = nowMs())
    val dockFirst = dockRun?.dockFirst == true
    androidx.compose.runtime.LaunchedEffect(entrata) {
        if (entrata == null) return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { }
        androidx.compose.runtime.withFrameNanos { }
        entrata.order.close()
    }
    // Durante il trascinamento niente rimbalzo: i centri delle testate, letti a metà molla, invertivano la scelta del posto.
    val movingBase: @Composable androidx.compose.foundation.lazy.LazyItemScope.() -> Modifier = {
        if (dragKey != null) Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = androidx.compose.animation.core.tween(120, easing = CmMotion.easing)) else foldItem()
    }
    // Ogni blocco della lista entra con la sua posizione dall'alto (app-entrata-home-27-11), così regge le posizioni che cambiano; fuori
    // dall'entrata il modificatore non c'è.
    val moving: @Composable androidx.compose.foundation.lazy.LazyItemScope.() -> Modifier = { movingBase().entrata(entrataBlock(entrata)) }
    val movingIn: (String) -> @Composable androidx.compose.foundation.lazy.LazyItemScope.() -> Modifier = { sec ->
        // La voce presa non scivola: al suo posto c'è già la copia che segue il dito, e scivolando passerebbe sopra le altre.
        { (if (dragKey == sec) Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null) else moving()).graphicsLayer { alpha = if (dragKey == sec) 0.35f else 1f } }
    }
    // La fascia e la riga Sessioni del tabellone: al primo disegno non entrano dall'alto, si agganciano (HomeAggancio.kt).
    val movingDocked: (String) -> @Composable androidx.compose.foundation.lazy.LazyItemScope.() -> Modifier = { sec ->
        { (if (dragKey == sec) Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null) else if (dockFirst) movingBase() else moving()).graphicsLayer { alpha = if (dragKey == sec) 0.35f else 1f } }
    }
    val dragEdge = with(androidx.compose.ui.platform.LocalDensity.current) { 72.dp.toPx() }
    // Vicino ai bordi la lista scorre da sola: il dito è consumato prima che arrivi alla lista, quindi i due scorrimenti non litigano.
    androidx.compose.runtime.LaunchedEffect(dragKey) {
        val held = dragKey ?: return@LaunchedEffect
        var last = 0L
        while (true) {
            val t = androidx.compose.runtime.withFrameNanos { it }
            val h = listState.layoutInfo.viewportSize.height
            val y = dragY
            val v = when {
                y < dragEdge -> -(dragEdge - y) / dragEdge * 22f
                y > h - dragEdge -> (y - (h - dragEdge)) / dragEdge * 22f
                else -> 0f
            }
            if (v != 0f) listState.scrollBy(v)
            val o = dragOrder ?: continue
            if (t - last < 160_000_000L) continue
            // Sullo slot l'ordine non si tocca: chi aggancia torna dov'era quando esce. Chi esce dallo slot non è in elenco: il suo posto lo decide il rilascio.
            if (overSlot(held, y)) continue
            val fromUp = held in upNow
            if (fromUp) offEdge = edgeTop()
            if (fromUp && y > offEdge) continue
            // Ogni voce ha la sua zona: la testata di una sezione o la riga di una card, anche con più righe nello stesso elemento.
            val box = dragBox?.takeIf { b -> b.isAttached } ?: continue
            // Da In cima si riordina solo fra le voci di In cima: niente scivola per sbaglio in una categoria.
            val mids = dragZones.values.filter { (k, c) -> c.isAttached && (!fromUp || k in upNow) }.associate { (k, c) -> k to box.localBoundingBoxOf(c, false).center.y }
            // Una categoria (app-categorie-trascina-02-11) scavalca solo le testate delle altre categorie, con tutte le sue sezioni.
            val next = if (held.startsWith("cat:")) it.pixelbox.cmwatch.rules.HomeOrder.dragTarget(o, held, y, mids, o.toSet()) else it.pixelbox.cmwatch.rules.HomeCats.dragTarget(o, held, y, mids, dragPresent.toSet(), fromBoard = held in upNow)
            if (next != o) { dragOrder = next; last = t; haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) }
        }
    }
    Box(if (onHomeOrder == null) Modifier else Modifier.onGloballyPositioned { dragBox = it }.pointerInput(Unit) {
        awaitEachGesture {
            val pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
            val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
            val box = dragBox?.takeIf { it.isAttached } ?: return@awaitEachGesture
            val (key, top) = dragZones.values.firstNotNullOfOrNull { (k, c) ->
                // Il bordo della cima riceve, non si prende.
                if (!c.isAttached || k == it.pixelbox.cmwatch.rules.HomeCats.EDGE) null else box.localBoundingBoxOf(c, false).takeIf { it.contains(down.position) }?.let { k to it.top }
            } ?: return@awaitEachGesture
            val gaveUp = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var over = false
                while (!over) {
                    val c = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id }
                    over = c == null || !c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop
                }
                true
            }
            if (gaveUp != null) return@awaitEachGesture
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            dragY = down.position.y; dragGhostShift = top - down.position.y; dragOrder = if (key.startsWith("cat:")) it.pixelbox.cmwatch.rules.HomeCats.catKeys(catsNow) else shownOrder; dragKey = key
            // Presa una voce del tabellone si chiude anche la lista di Sessioni, che ci sta in cima (app-posizioni-sistema-27-11).
            // Sessioni non si chiude mentre si trascina una voce del tabellone: chiudendosi farebbe salire la voce sotto il dito, che finirebbe
            // oltre il bordo e la toglierebbe da In cima (app-posizioni-sistema-27-11).
            if (key in upNow) { shutTop(upNow); offEdge = edgeTop() }
            var commit = false
            try {
                while (true) {
                    val c = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id } ?: break
                    // Al primo passaggio: la lista non scorre e la voce sotto il dito non prende il tocco.
                    c.consume()
                    if (!c.pressed) { commit = true; break }
                    dragY = c.position.y
                }
            } finally {
                val o = dragOrder
                val dropped = overSlot(key, dragY)
                val off = key in upNow && dragY > edgeTop()
                val releaseMids = dragBox?.takeIf { b -> b.isAttached }?.let { b -> dragZones.values.filter { (k, c) -> c.isAttached && k != key }.associate { (k, c) -> k to b.localBoundingBoxOf(c, false).center.y } }.orEmpty().filterKeys { k -> k in dragPresent }
                // Voce 8: la copia del titolo vola al posto finale invece di sparire di colpo.
                val landing = if (dropped) null else listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "sec-$key" }?.offset?.toFloat()
                if (commit && landing != null && !flightOff) {
                    val from = dragY + dragGhostShift
                    ghostFly = key
                    ghostScope.launch { ghostY.snapTo(from); ghostY.animateTo(landing, CmMotion.bounceFloat); ghostFly = null }
                }
                dragOrder = null; dragKey = null; offEdge = Float.POSITIVE_INFINITY; reopenTop()
                if (commit && o != null && key.startsWith("cat:")) {
                    val moved = it.pixelbox.cmwatch.rules.HomeCats.catOrder(catsNow, o)
                    if (moved != catsNow) { val full = it.pixelbox.cmwatch.rules.HomeCats.encode(moved, savedPinNow, upNow) ?: emptyList(); sentOrder.send(full); saveOrder?.invoke(full) }
                } else if (commit && o != null) {
                    // Sul tabellone la voce sale in fondo alle altre e resta aperta (pieno, torna dov'era); altrove vale l'ordine del dito:
                    // una voce del tabellone portata sotto il bordo torna nella sua categoria. Chiuse e aperte non cambiano.
                    val (nextTop, nextCats) = if (off) it.pixelbox.cmwatch.rules.HomeCats.fromTop(catsNow, upNow, key) else if (dropped) (if (boardTakes(key)) it.pixelbox.cmwatch.rules.HomeCats.toTop(catsNow, upNow, key) else upNow to catsNow) else it.pixelbox.cmwatch.rules.HomeCats.settle(catsNow, o)
                    if (dropped && nextTop != upNow) openOnBoard(key)
                    if (nextTop != upNow || nextCats != catsNow || it.pixelbox.cmwatch.rules.HomeOrder.pinned(savedOrderNow) != null) {
                        val full = it.pixelbox.cmwatch.rules.HomeCats.encode(nextCats, null, nextTop) ?: emptyList()
                        sentOrder.send(full); saveOrder?.invoke(full)
                    }
                }
            }
        }
    }) {
    // Voci 1 e 2: chi ha un compito approvato al lavoro ha la linea sul bordo; quando finisce la linea diventa verde e si spegne
    // (WorkEdge), una volta. Niente più contorno verde su tutti i lati (app-fine-compito-verde-05-11, scelta B): ripartiva a ogni
    // compito della sessione che passava a Franz o arrivava, e restava acceso minuti.
    val workingNow = androidx.compose.runtime.remember(kpiState, now) { kpiState?.let { st -> it.pixelbox.cmwatch.rules.Commitments.rows(st, now).filter { r -> !r.yourTurn }.mapNotNull { r -> r.c.session }.toSet() }.orEmpty() }
    val seenWait = androidx.compose.runtime.remember { mutableSetOf<Any>() }
    // Voce 10: la spunta solo alla transizione, da qualcuno che aspetta a nessuno.
    val waitN = model.rows.count { it.group == Summary.Group.WAITING }
    val lastWait = androidx.compose.runtime.remember { intArrayOf(waitN) }
    var allDone by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(waitN) {
        val was = lastWait[0]; lastWait[0] = waitN
        if (was > 0 && waitN == 0 && !off) { allDone = true; kotlinx.coroutines.delay(2_500); allDone = false }
    }
    val rowAt = androidx.compose.runtime.remember { HashMap<String, Pair<Float, Float>>() }
    val wasWorking = androidx.compose.runtime.remember { mutableSetOf<String>() }
    val wasVisible = androidx.compose.runtime.remember { HashMap<String, Boolean>() }
    val touch = androidx.compose.runtime.remember { longArrayOf(0L, 0L, 0L) } // dito giù (0/1), ultimo tocco, ultimo scorrimento da solo
    val writing = androidx.compose.foundation.layout.WindowInsets.isImeVisible
    val currentWriting by androidx.compose.runtime.rememberUpdatedState(writing)
    // Un foglio o un dialogo apre una finestra sua: quella della home perde il fuoco.
    val currentSheet by androidx.compose.runtime.rememberUpdatedState(sheetOpen || !androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused)
    val viewTop = androidx.compose.runtime.remember { floatArrayOf(0f) }
    val finishScope = androidx.compose.runtime.rememberCoroutineScope()
    // app-verifica-vuota-16-11: dalla riga «N prove nella sua scheda» di Verifica la scheda della sessione si apre con le sue prove e viene
    // in vista, come sul web (app-verifica-conto-elenco-12-11). Solo nella lista che ha le sessioni: sulla plancia le altre colonne stanno ferme.
    // app-riall-2-viste-16-11: il rimando «anche in Dalla master ›» apre Dalla master e «Per te»; il gruppo lo porta in vista PerTeGroupsBody.
    androidx.compose.runtime.LaunchedEffect(f.perTeFocus?.n) {
        val fx = f.perTeFocus ?: return@LaunchedEffect
        if (System.currentTimeMillis() - fx.at > 1500) return@LaunchedEffect
        if (catsNow.any { c -> c.id == "you" && !c.open }) setCats(it.pixelbox.cmwatch.rules.HomeCats.toggle(catsNow, "you"))
        perTeOpen?.let { o -> if (!o.value) o.value = true }
    }
    if (parts == null || "sessions" in parts) androidx.compose.runtime.LaunchedEffect(f.cardFocus) {
        if (f.cardFocus == 0) return@LaunchedEffect
        val name = f.card ?: return@LaunchedEffect
        val s = model.rows.firstOrNull { r -> r.session.name == name }?.session ?: return@LaunchedEffect
        // Un filtro del tabellone che la nasconderebbe si toglie; la sezione Sessioni chiusa si apre.
        f.boardFilter?.let { b -> if (!it.pixelbox.cmwatch.rules.Kpi.boardMatch(s, b)) f.boardFilter = null }
        if (!sessionsOpen) { sessionsOpen = true; save("sessions", true) }
        // Dove sta la scheda, in pixel dall'alto della lista; null finché non è sullo schermo.
        fun span(): Pair<Float, Float>? {
            val items = listState.layoutInfo.visibleItemsInfo
            items.firstOrNull { i -> i.key == "s-${s.id}" }?.let { i -> return i.offset.toFloat() to (i.offset + i.size).toFloat() }
            if (items.none { i -> i.key == "sessions-list" }) return null
            return rowAt[name]?.let { (t, b) -> (t - viewTop[0]) to (b - viewTop[0]) }
        }
        androidx.compose.runtime.withFrameNanos { }
        // Come per Utilizzo: se non si vede, dalla cima si scende finché non entra in vista, poi la si porta in alto.
        if (span() == null) listState.scrollToItem(0)
        repeat(40) {
            androidx.compose.runtime.withFrameNanos { }
            val h = listState.layoutInfo.viewportSize.height.toFloat()
            span()?.let { (t, b) -> if (t < 0f || b > h) listState.animateScrollBy(t - h * 0.1f); return@LaunchedEffect }
            if (!listState.canScrollForward) return@LaunchedEffect
            listState.scrollBy(h * 0.8f)
        }
    }
    androidx.compose.runtime.LaunchedEffect(workingNow) {
        val ended = wasWorking - workingNow
        fun visible(name: String): Boolean { val (t, b) = rowAt[name] ?: return false; return b > viewTop[0] && t < viewTop[0] + listState.layoutInfo.viewportSize.height }
        workingNow.forEach { wasVisible[it] = visible(it) }
        wasWorking.clear(); wasWorking += workingNow
        val rows = model.rows.associateBy { it.session.name }
        val done = ended.filter { n -> rows[n]?.group.let { g -> g == Summary.Group.FINISHED || g == Summary.Group.STILL } }
        if (done.isEmpty()) return@LaunchedEffect
        finishScope.launch {
            // Il posto nuovo arriva con la molla; poi, se tutte le condizioni reggono, un solo scorrimento senza rimbalzo.
            kotlinx.coroutines.delay(650)
            val name = done.first()
            val h = listState.layoutInfo.viewportSize.height.toFloat()
            val (t, b) = rowAt[name] ?: return@launch
            val dist = if (t < viewTop[0]) t - viewTop[0] else if (b > viewTop[0] + h) b - (viewTop[0] + h) else 0f
            val ms = System.currentTimeMillis()
            if (!off && dist != 0f && it.pixelbox.cmwatch.rules.FinishScroll.allowed(it.pixelbox.cmwatch.rules.FinishScroll.Scene(touch[0] == 1L, listState.isScrollInProgress, ms - touch[1], wasVisible[name] == true, currentWriting, currentSheet, dist, h, ms - touch[2]))) {
                touch[2] = ms
                listState.animateScrollBy(dist, androidx.compose.animation.core.spring(androidx.compose.animation.core.Spring.DampingRatioNoBouncy, androidx.compose.animation.core.Spring.StiffnessLow))
            }
        }
    }
    // app-barre-odometer-04-12: barre e numeri della home partono alla loro comparsa, a entrata finita (Comparsa in HomeEntrance.kt).
    androidx.compose.runtime.CompositionLocalProvider(LocalComparsa provides (entrata ?: LocalComparsa.current)) {
    androidx.compose.foundation.lazy.LazyColumn(
        // In fondo lo spazio del controller della lettura, che si posa sopra la barra della master (09/10 16:50), e sulla plancia del tablet
        // quello della riga del foglio della master (LocalSheetRoom, app-posizioni-sistema-27-11 gruppo 6).
        Modifier.fillMaxSize().background(V3.Bg).onGloballyPositioned { c -> viewTop[0] = c.boundsInRoot().top }.pointerInput(Unit) {
            awaitPointerEventScope { while (true) { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); touch[0] = if (e.changes.any { it.pressed }) 1L else 0L; touch[1] = System.currentTimeMillis() } }
        }, state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, end = 12.dp, top = if (parts != null) 0.dp else 8.dp, bottom = 12.dp + readingRoom() + LocalSheetRoom.current),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // app-aggiornamento-tablet-02-12: anche in cima alla colonna delle sessioni della plancia (AppUpdate.cardIn); prima sul tablet non c'era.
        if (AppUpdate.cardIn(parts) && update?.phase?.release != null) item(key = "update-card") { Box(moving()) { UpdateCard(update, now, onInstallUpdate, onDismissUpdate) } }
        // La spunta sopra il tabellone, come nella web (app-posizioni-sistema-27-11): sotto staccava Sessioni, che al tabellone si attacca.
        if (allDone && parts == null) item(key = "all-done") { Box(moving().fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) { AllDoneCheck() } }
        // Contratto 1.83: dopo 120 s la domanda torna al terminale, quindi sta sopra a tutto il resto.
        if (parts == null) elicitations.forEach { e -> item(key = "elicit-${e.id}") { Box(moving()) { ElicitationCard(e, now, onElicit) } } }
        // Niente barra «N ti aspetta(no)» in cima (app-per-te-ti-aspetta-05-11, Franz 05/11 13:48, scelta A, come la web): chi
        // aspetta lo dicono il riquadro e «Ti aspettano»; nelle sessioni resta la scheda con Rispondi (ElsewherePill).
        // Strada B (Franz 23/10 23:08, mockup del 23/10): un lavoro di una sessione aperta sta nella sua scheda, come gli ok;
        // in Lavori restano quelli senza sessione, in una lista compatta.
        val placed = foryou?.let { Lavori.place(it, model.rows.map { r -> r.session.name }.toSet(), Summary.attachedTasks(model.rows)) }
        // Franz 24/10 00:46: un suggerimento che riguarda una sessione aperta (il contesto alto) sta nella sua scheda; in Altro restano gli altri.
        val outsidePlaced = OutsideSessions.place(OutsideSessions.groups(model.service, model.closed), model.rows.map { r -> r.session.name }.toSet())
        // Proposta 7 (compito app-kpi-piccole-25-10): tre cifre in testa alla home, con sotto la quota (stile «Studio e Diretta», 30/10).
        // Il filtro del tabellone (app-tabellone-filtri-14-11): quello acceso, se la sua casella conta ancora qualcosa.
        val boardHead = if (parts == null) kpiState?.let { st -> it.pixelbox.cmwatch.rules.Kpi.head(st, kpiPage, now, java.time.ZoneId.systemDefault()) } else null
        val bf = boardHead?.let { h -> it.pixelbox.cmwatch.rules.Kpi.boardShown(f.boardFilter, h) }
        var slotContent: @Composable () -> Unit = {}
        // app-posizioni-sistema-27-11 (Franz 27/11 21:27): Sessioni sta nel tabellone come una voce messa a mano, la prima sotto i tre
        // numeri, quando ha qualcosa da mostrare; senza sessioni la sua riga è Chiuse, che resta raggiungibile. Non si salva in `top:` e
        // non conta fra le quattro voci di Franz.
        val sessionsLive = model.rows.isNotEmpty() || justClosed != null
        val sessionsInBoard = parts == null && (sessionsLive || model.closed.isNotEmpty())
        // app-home-ordine-08-12 (Franz 08/12 16:47): nella home «Avvisi e suggerimenti» sta sopra la riga Sessioni, così la riga resta
        // subito sopra la sua lista; il riquadro separa i numeri dalle righe del tabellone, che non si attaccano più ai numeri.
        val bandAbove = parts == null && sessionsLive && suggestions?.shown?.isNotEmpty() == true
        if (parts == null) kpiState?.let { st ->
            item(key = "kpi-7") {
                // app-entrata-home-27-11: il tabellone entra come gli altri blocchi e la sua barra della settimana cresce 220 ms dopo di lui.
                val block = entrataBlock(entrata)
                val weekBar = entrataBar(block)
                // Sopra le voci che seguono: il segno di adesso della settimana esce dal bordo del tabellone (app-livello-riga-27-11).
                Box(movingBase().entrata(block).zIndex(1f).onGloballyPositioned { c -> boardBox = c }) {
                    val boardClick: (HomeBox) -> Unit = { b ->
                        // I tre riquadri aprono la loro categoria (app-home-categorie-02-11): chiusa, si apre e resta aperta, come col tocco
                        // sulla testata (app-home-in-cima-02-11); poi la lista ci scorre. Esiti sta in Lavori: il suo riquadro apre Lavori e
                        // la sottosezione Esiti.
                        if (b == HomeBox.OUTCOMES) {
                            if (!esitiOpen) { esitiOpen = true; save("esiti", true) }
                            if (catsNow.any { c -> c.id == "work" && !c.open }) setCats(it.pixelbox.cmwatch.rules.HomeCats.toggle(catsNow, "work"))
                            catFocus = "cat-work"
                        } else boardHead?.let { h ->
                            // Le due caselle filtrano la lista sul posto (app-tabellone-filtri-14-11); il secondo tocco toglie il filtro e non scorre.
                            val next = it.pixelbox.cmwatch.rules.Kpi.boardTap(bf, if (b == HomeBox.WAITING) it.pixelbox.cmwatch.rules.Kpi.BoardFilter.WAITING else it.pixelbox.cmwatch.rules.Kpi.BoardFilter.BUSY, h)
                            f.boardFilter = next
                            // Sessioni si apre da sola col filtro (app-tabellone-filtro-25-11): lo fa l'effetto su `f.boardFilter`. Sta nel
                            // tabellone, subito sotto le caselle (app-posizioni-sistema-27-11, Franz 27/11 21:27): la lista filtrata è già in
                            // vista e la home non ci scorre più, che portava le caselle fuori dallo schermo.
                        }
                    }
                    val kh = it.pixelbox.cmwatch.rules.Kpi.head(st, kpiPage, now, java.time.ZoneId.systemDefault())
                    val cell = if (!usageInBoard) null else {
                        val pct = usageAlarm?.pct ?: weekSlot?.pct ?: 0
                        val stale = usageAlarm == null && weekSlot?.stale == true
                        val window = if (usageAlarm == null || usageAlarm.week) it.pixelbox.cmwatch.rules.UtilizzoRules.W7_S else it.pixelbox.cmwatch.rules.UtilizzoRules.H5_S
                        UsageCell(
                            pct, it.pixelbox.cmwatch.rules.UtilizzoRules.elapsedPct(usageAlarm?.resetAt ?: weekSlot?.resetAt, window, now)?.toFloat(),
                            if (usageAlarm != null) (if (pct >= 90) V3.Red else V3.Wait) else if (stale) V3.Tx3 else if (pct >= 90) V3.Red else if (pct >= 75) V3.Wait else V3.Tx2,
                            stringResource(if (usageAlarm != null && !usageAlarm.week) R.string.usage_cell_5h else R.string.usage_cell_week), usageOpen,
                            (usageAlarm?.account ?: weekSlot?.account)?.let { a -> st.quota[a] }?.let { q ->
                                val h5 = usageAlarm != null && !usageAlarm.week
                                it.pixelbox.cmwatch.rules.UtilizzoRules.resetLine(if (h5) q.resetH5 else q.resetW7, now, q.stale, it.pixelbox.cmwatch.rules.UtilizzoRules.dataAge(st, now))
                            }?.let { l -> resetText(l) },
                        ) { usageOpen = !usageOpen; save("usage", usageOpen) }
                    }
                    androidx.compose.runtime.CompositionLocalProvider(LocalWeekBarGrow provides weekBar) {
                        // app-tabellone-aggancio-13-12: con la fascia sotto i numeri restano attaccati anche a lei (prima la fascia li staccava).
                        Kpi7(kh, st, now, boardClick, onQuota, joined = bandAbove || sessionsInBoard || up.any { k -> k != pin }, usage = cell, filter = bf, slot = { slotContent() })
                    }
                    val held = dragKey
                    // Sul tabellone si rilascia una sezione che non c'è ancora; con quattro voci lo dice, e il rilascio non cambia niente.
                    if (held != null && catFor(held) != null && held !in up && !(weekAlarm && held == "usage")) SlotDrop(overSlot(held, dragY) && boardTakes(held), full = !boardTakes(held))
                }
            }
        }
        // Contratto 1.99: le righe col numero, solo se c'è qualcosa; `onProve` e `onDecisions` aprono le pagine.
        // L'ordine (Franz 29/10 20:48, app-home-riordino-29-10): chi aspetta te, le sessioni, i lavori, gli esiti di oggi; poi «Altro».
        val waitRows = model.rows.filter { it.group == Summary.Group.WAITING }
        val restRows = model.rows.filter { it.group != Summary.Group.WAITING }
        // Le righe a schermo sono quelle che la casella accesa conta; i conti e le altre regole guardano ancora tutta la lista.
        val waitShown = if (bf == null) waitRows else waitRows.filter { r -> it.pixelbox.cmwatch.rules.Kpi.boardMatch(r.session, bf) }
        val restShown = if (bf == null) restRows else restRows.filter { r -> it.pixelbox.cmwatch.rules.Kpi.boardMatch(r.session, bf) }
        val looseOk = placed?.loose?.ok.orEmpty()
        val zone = java.time.ZoneId.systemDefault()
        // Un solo bottone pieno: «Fatto» della prima che ti aspetta, se la richiesta non si chiude da sola (correzione 2 del 30/10).
        val primary = waitRows.firstOrNull()?.session?.name
        val lastRed = it.pixelbox.cmwatch.rules.Kpi.outcomes(kpiPage, now, zone)?.red.orEmpty().sortedBy { d -> d.at }.associate { d -> d.session to d.at }
        val card: @Composable (Summary.Row, Boolean) -> Unit = { r, first ->
            val s = r.session
            // Dove sta la scheda, per le pillole + e › del tablet (app-tablet-come-pwa-03-11).
            val spots = LocalSessionSpots.current
            if (spots != null) androidx.compose.runtime.DisposableEffect(s.name) { onDispose { spots.remove(s.name) } }
            Box(if (spots != null) Modifier.onGloballyPositioned { c -> spots[s.name] = c.boundsInRoot() } else Modifier) {
            SummaryCard(
                r, f.isOpen(s.name), onToggle = { f.toggle(s.name) },
                onAnswer = { n -> onAnswer(s.name, n) }, onStep = { t -> onStep(s.name, t) }, onOpen = { onOpen(s.name) },
                firstFilled = false, canExit = canExit, onClose = { save -> onClose(s.name, save) }, closeSave = closeSave && s.master != true && s.name != it.pixelbox.cmwatch.rules.ContextActions.MASTER, closing = closing == s.name, refused = closeRefused?.takeIf { r -> r.first == s.name }?.second, onRefusedSeen = onCloseSeen,
                onArm = onCloseArm?.takeIf { closeArmable }?.let { f -> { w: String -> f(s.name, w) } }, now = now,
                onFollow = { f -> onFollow(s.name, f) }, onAskMaster = onAskMaster?.let { ask -> { ask(s.name) } },
                menuState = menuState, mine = mineOf(s.name), onMine = onMine?.let { m -> { k -> m(s.name, k) } },
                onOpenInClaude = onOpenInClaude?.let { o -> { o(s.name) } }, onRestartClean = onRestartClean?.let { o -> { o(s.name) } },
                onApprove = onApprove, todo = todo[r.session.name], sessionTodo = sessionTodo, onDone = onDone, perTe = perTeBySession?.let { m -> m[s.name] ?: 0 } ?: -1,
                works = placed?.inCards?.get(s.name).orEmpty(), services = outsidePlaced.inCards[s.name].orEmpty(), onService = onService,
                kpiEvents = kpiEvents?.let { m -> m[s.name].orEmpty() },
                kpiTurns = kpiData?.let { d -> it.pixelbox.cmwatch.rules.Kpi.turnsOf(d, s.name) },
                kpiResults = kpiData?.turnsToday?.firstOrNull { x -> x.session == s.name }?.results, onJump = onJump?.let { j -> { e: String -> j(s.name, e) } },
                todayShare = kpiState?.let { st -> it.pixelbox.cmwatch.rules.Kpi.todayShare(st, s.name) },
                onWorkDone = { w -> w.agenda?.let { row -> onAgendaEdit(RecapAgenda.Edit(RecapAgenda.Item.DONE, row)) }; w.commitment?.let(onDoneForPerson) },
                onWorkStart = { w -> w.agenda?.let { row -> onStart(RecapAgenda.doIt(row)) } },
                doneFilled = s.name == primary && s.needsYou?.until != true, lastRed = lastRed[s.name], firstInList = first,
                openKey = parts != null,
            )
            }
        }
        // Ti aspettano si fonde con Sessioni (Franz 02/11 21:41, app-home-nomi-02-11): le sessioni ferme su una domanda stanno in
        // cima alla lista di Sessioni, con la loro card ambra; la riga Sessioni si accende quando ce n'è una.
        // Franz 02/11 23:57: «aspettano te sia un sottoinsieme di sessioni»: un gruppo in cima a Sessioni con le sole sessioni che
        // aspettano Franz, poi le altre. Gli ok senza sessione stanno in cima a Lavori: sono ok a dei compiti.
        val renderWaiting: () -> Unit = { if (waitShown.isNotEmpty()) {
            val moving = movingIn("sessions")
            item(key = "wait-group") { Box(moving()) { WaitGroupLabel(stringResource(R.string.home_waiting), waitShown.size) } }
            // Chiave dall'id, mai dal nome: due sessioni con lo stesso nome chiudevano l'app (15/10 23:41).
            val keys = uniqueKeys(waitShown) { "s-" + it.session.id }
            items(waitShown.size, key = { keys[it] }) { i -> Box(moving().growIn(seenWait.isNotEmpty() && keys[i] !in seenWait)) { androidx.compose.runtime.SideEffect { seenWait += keys[i] }; card(waitShown[i], true) } }
            if (restShown.isNotEmpty()) item(key = "rest-group") { Box(moving()) { WaitGroupLabel(stringResource(R.string.home_sessions_others), null) } }
        } }
        // La Notte è una voce sua sotto le sessioni, fuori da Lavori ed Esiti (app-home-tre-categorie-06-11, Franz 06/11: «Notte deve
        // essere visibile fuori da esito»).
        val nightGroup = outsidePlaced.groups.firstOrNull { g -> g.category == OutsideSessions.Category.NIGHT }
        val outside = outsidePlaced.groups.filter { g -> g.category != OutsideSessions.Category.CLOSED && g.category != OutsideSessions.Category.NIGHT }
        val closedGroup = outsidePlaced.groups.firstOrNull { g -> g.category == OutsideSessions.Category.CLOSED }
        // Contratto 1.84 (scheda A): i suggerimenti dopo le sessioni (Franz 30/10 16:44), fuori dal numero di chi aspetta: un consiglio non blocca nessuno.
        val sug = suggestions?.takeIf { it.shown.isNotEmpty() }
        val bandShown = sug != null
        // La voce nello slot sta solo lì, anche mentre la si trascina fuori: torna in elenco al rilascio, così niente cambia altezza.
        val listSkip = pin
        // Durante il trascinamento di una categoria le categorie seguono l'ordine del dito, ognuna con le sue sezioni.
        val catDrag = dragKey?.startsWith("cat:") == true
        // Lo spazio in cima e il suo bordo (app-home-in-cima-02-11): durante il trascinamento di una sezione l'ordine è quello del dito.
        val edge = it.pixelbox.cmwatch.rules.HomeCats.EDGE
        val live = if (catDrag) null else dragOrder
        val liveTop = live?.let { o -> o.take(o.indexOf(edge).coerceAtLeast(0)) } ?: up
        val liveBelow = live?.let { o -> o.drop(o.indexOf(edge) + 1) }
        // Le righe In cima nel tabellone (app-utilizzo-una-barra-03-11): ognuna si attacca a quella sopra, tranne dopo una voce aperta che
        // mette il suo corpo fra le righe (Sessioni, Esiti, Lavori); lì il pezzo si chiude con gli angoli e il seguente riparte.
        // app-posizioni-sistema-27-11 (Franz 27/11 21:27): la prima riga è Sessioni, poi le voci che Franz ci mette (HomeCats.board).
        // Sotto Sessioni c'è un corpo anche chiusa, finché si vede la scheda di quella appena chiusa.
        val boardKeys = it.pixelbox.cmwatch.rules.HomeCats.board(liveTop.filter { k -> k != listSkip }, sessionsInBoard)
        val bodyBelow: (String) -> Boolean = { k -> (k == "sessions" && ((sessionsLive && (sessionsOpen || justClosed != null)) || (!sessionsLive && bandShown))) || (k == "esiti" && esitiOpen) || (k == "lavori" && lavoriOpen) }
        // Senza il tabellone (lo stato non c'è ancora) la prima riga non ha niente a cui attaccarsi.
        // app-tabellone-aggancio-13-12: con la fascia in mezzo Sessioni si attacca a lei, che sta attaccata ai numeri.
        val boardAbove: (String) -> Boolean = { k -> boardKeys.indexOf(k).let { i -> (i == 0 && kpiState != null) || (i > 0 && !bodyBelow(boardKeys[i - 1])) } }
        val boardBelow: (String) -> Boolean = { k -> boardKeys.indexOf(k).let { i -> i >= 0 && i < boardKeys.size - 1 && !bodyBelow(k) } }
        // app-avvisi-posizione-02-12 (Franz 03/12): «Avvisi e suggerimenti» è la prima sottosezione di Sessioni, sotto la sua riga e sopra
        // «Ti aspettano», uguale nella home e in cima alla colonna Sessioni della plancia. Resta anche con Sessioni chiusa o senza sessioni.
        val renderBand: () -> Unit = {
            // Franz 03/12 20:46: la scheda trascinata o lanciata finiva sotto le voci dopo nella lista: la fascia sta sopra le altre voci.
            sug?.let { v -> item(key = "avvisi-fascia") {
                // app-tabellone-aggancio-13-12: nella home la fascia è una voce del tabellone, fra i numeri e la riga Sessioni.
                val dock = if (parts == null && bandAbove) BoardDock(above = kpiState != null, below = true, frame = aggancioFrame(dockRun, it.pixelbox.cmwatch.rules.Aggancio.Key.BAND)) else null
                Box((if (dock != null) movingDocked("sessions") else movingIn("sessions"))().zIndex(1f)) { AvvisiBand(v, now, onSuggestion, open = bandOpen, onToggle = toggleBand, week = it.pixelbox.cmwatch.rules.Kpi.suggestions7d(kpiState, kpiData), dock = dock) }
            } }
        }
        val renderSessions: () -> Unit = {
        val moving = movingIn("sessions")
        if (sessionsLive) {
            dragPresent += "sessions"
            if (parts == null) renderBand()
            item(key = "sec-sessions") {
                val n = { g: Summary.Group -> restRows.count { it.group == g } }
                // Lo stesso numero di «N aperte» in testata: le sessioni vive, senza la master (app-home-nomi-02-11, punto 6).
                val waitN = waitRows.count { r -> r.session.name != it.pixelbox.cmwatch.rules.ContextActions.MASTER }
                // Al massimo due parti, su una riga: prima chi aspetta Franz (con tre andava a capo).
                val line = (listOfNotNull(waitN.takeIf { w -> w > 0 }?.let { w -> pluralStringResource(R.plurals.home_sessions_waiting, w, w) }) + sessionsLine(n(Summary.Group.WORKING), n(Summary.Group.FINISHED), n(Summary.Group.STILL)).split(" · ").filter { x -> x.isNotEmpty() }).take(2).joinToString(" · ")
                val toggle = { sessionsOpen = !sessionsOpen; save("sessions", sessionsOpen); f.sessionsByFilter = false }
                // Il sottotitolo In cima: i nomi, prima chi aspetta Franz, poi «+N» come Suggerimenti (master 03/11 10:20, app-in-cima-uguali-03-11).
                val boardNames = (waitRows + restRows).map { r -> r.session.name }.filter { x -> x != it.pixelbox.cmwatch.rules.ContextActions.MASTER }.distinct()
                // app-posizioni-sistema-27-11 (Franz 27/11 21:27): nella home la testata è la prima riga del tabellone, la stessa scheda delle
                // voci che Franz ci mette (app-in-cima-uguali-03-11), con la freccia che apre e chiude la lista; non si prende (niente zona
                // di trascinamento). Nella colonna della plancia la testata della colonna la dice già (bozza 19).
                if (parts == null) BoardCard(if (dockFirst) movingBase() else moving(), boardAbove("sessions"), boardBelow("sessions"), dock = aggancioFrame(dockRun, it.pixelbox.cmwatch.rules.Aggancio.Key.SESSIONS)) {
                    SlotRow(Modifier, stringResource(R.string.home_sec_sessions), androidx.compose.material.icons.Icons.Outlined.PlayCircle, model.open.toString(), line.ifEmpty { null }, "home-sez-sessioni", sessionsOpen, dot = if (waitRows.isNotEmpty()) V3.Wait else null, names = boardNames,
                        star = if (favN > 0) ({ if (!sessionsOpen) toggle(); jumpToFavorites() }) else null) { if (!it.pixelbox.cmwatch.rules.Leave.settling(System.currentTimeMillis())) toggle() }
                }
            }
            if (parts != null) renderBand()
            val listOpen = parts != null || sessionsOpen
            // La pillola del filtro acceso dal tabellone, con la × che lo toglie.
            if (listOpen && bf != null) item(key = "board-filter") { Box(moving()) { BoardFilterPill(stringResource(if (bf == it.pixelbox.cmwatch.rules.Kpi.BoardFilter.WAITING) R.string.board_filter_waiting else R.string.board_filter_busy)) { f.boardFilter = null } } }
            if (listOpen) renderWaiting()
            justClosed?.let { (js, line) -> item(key = "just-closed") { Box(moving()) { JustClosedCard(js, line) } } }
            // Una lista sola nell'ordine dei gruppi: il glifo dice lo stato al posto delle intestazioni.
            if (listOpen && restShown.isNotEmpty()) item(key = "sessions-list") {
                val fin = if (closePreview != null) it.pixelbox.cmwatch.rules.CloseFinished.candidates(model.rows, now) else emptyList()
                Column(moving(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    V3List { restShown.forEachIndexed { i, r -> androidx.compose.runtime.key(r.session.id) {
                        val name = r.session.name
                        Box((if (V3.day && r.group == Summary.Group.WAITING) Modifier.background(V3.WaitFill) else Modifier).bounceOnMove(i).onGloballyPositioned { c -> rowAt[name] = c.boundsInRoot().let { it.top to it.bottom } }) {
                            card(r, i == 0)
                            WorkEdge(name in workingNow && r.group == Summary.Group.WORKING, Modifier.align(Alignment.BottomCenter))
                        } } } }
                    if (fin.isNotEmpty() && bf == null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { V3Pill(stringResource(R.string.close_finished_n, fin.size)) { closeAsk = fin.map { x -> x.name } } }
                }
            }
            // app-preferiti-12-12 (Franz 12/12 07:37): la sezione Preferiti in coda a Sessioni.
            if (listOpen && bf == null && favN > 0) menuState?.let { fs -> item(key = FAV_KEY) { Box(moving().padding(top = 4.dp)) { FavSection(fs) } } }
        }
        // Senza sessioni vive la lista non c'è, i preferiti sì.
        if (!sessionsLive && favN > 0) menuState?.let { fs -> item(key = FAV_KEY) { Box(moving().padding(top = 4.dp)) { FavSection(fs) } } }
        }
        val renderNotte: () -> Unit = {
            val g = nightGroup
            if (g != null) {
                val moving = movingIn("notte")
                // Con la coda di stanotte la sua scheda; senza, la Notte su una riga (la coda e com'è andata la notte scorsa; il tocco
                // apre la pagina) e le altre righe della notte. Sempre in vista, senza una testata da aprire.
                if (tonight?.items?.isNotEmpty() == true) item(key = "notte-card") { Box(moving()) { OutsideCard(g.rows, onService, tonight, nightPage, onNight, g.category) } }
                else item(key = "notte") {
                    Box(moving().testTag("home-notte")) {
                        V3List {
                            g.rows.forEachIndexed { i, row ->
                                if (row.kind == MasterHome.Kind.NIGHT) V3Row(i == 0, onNight, { Icon(Icons.Rounded.Bedtime, null, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }, { V3Pill(stringResource(R.string.fy_btn_add)) { onService(row) } }) {
                                    Text(stringResource(R.string.home_sec_night), style = V3.Name)
                                    Text(nightPage?.let { p -> stringResource(R.string.home_night_row, p.counts.done, p.cards.size) } ?: stringResource(R.string.fy_night_empty_short), style = V3.Small)
                                } else {
                                    val (title, detail, action) = serviceText(row)
                                    V3Row(i == 0, null, { Icon(Icons.Rounded.Bedtime, null, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }, { V3Pill(stringResource(action)) { onService(row) } }) {
                                        Text(title, style = V3.Name)
                                        detail?.let { d -> Text(d, style = V3.Small, maxLines = 2, overflow = TextOverflow.Clip) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        val renderLavori: () -> Unit = {
        val moving = movingIn("lavori")
        if (showLavori && (foryou != null || outside.isNotEmpty())) {
            val laterRows = placed?.loose?.let { it.outside + it.claude }.orEmpty()
            if (listSkip != "lavori") dragPresent += "lavori"
            if (listSkip != "lavori" && "lavori" !in liveTop) item(key = "sec-lavori") { Box(moving()) { V3Section(sectionDrag("lavori"), stringResource(R.string.lavori_progress), androidx.compose.material.icons.Icons.Outlined.Checklist, lavoriCount?.toString(), right = if (lavoriOpen) null else lavoriLine, tag = "home-sez-lavori", open = lavoriOpen, dot = if (looseOk.isNotEmpty()) V3.Wait else null, onToggle = { lavoriOpen = !lavoriOpen; save("lavori", lavoriOpen) }) } }
            if (lavoriOpen) {
                // Gli ok ai compiti senza una sessione aperta (Franz 02/11 23:57): in cima ai lavori, con la loro card ambra.
                looseOk.forEachIndexed { i, r ->
                    val k = r.approval?.task ?: r.commitment?.task ?: r.agenda?.key?.takeIf { it.isNotBlank() } ?: "${r.kind}-$i"
                    item(key = "lv-$k") { Box(moving()) { WorkCard(r, openWork == k, { openWork = if (openWork == k) null else k }, onApprove, onDoneForPerson, onAgendaEdit, onStart) } }
                }
                if (laterRows.isNotEmpty()) item(key = "lv-later") {
                    Box(moving()) {
                        V3List { V3Row(first = true, onClick = { laterOpen = !laterOpen }, rail = {}, trailing = { Icon(if (laterOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = V3.Tx3) }) { Text(stringResource(R.string.lavori_later, laterRows.size), style = V3.Name) } }
                    }
                }
                if (laterOpen) laterRows.forEachIndexed { i, r ->
                    val k = r.commitment?.task ?: r.agenda?.key?.takeIf { it.isNotBlank() } ?: "${r.kind}-$i"
                    item(key = "lv-$k") { Box(moving()) { WorkCard(r, openWork == k, { openWork = if (openWork == k) null else k }, onApprove, onDoneForPerson, onAgendaEdit, onStart) } }
                }
                item(key = "lv-list") {
                    Box(moving()) {
                        V3List {
                            var first = true
                            outside.forEach { g ->
                                g.rows.forEach { row ->
                                    run {
                                        val (title, detail, action) = serviceText(row)
                                        V3Row(first, null, { Icon(categoryIcon(g.category), null, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }, { V3Pill(stringResource(action)) { onService(row) } }) {
                                            Text(stringResource(categoryLabel(g.category)), style = V3.Meter)
                                            Text(if (row.kind == MasterHome.Kind.CONTEXT) row.title else title, style = V3.Name)
                                            detail?.let { d -> Text(d, style = V3.Small, maxLines = 2, overflow = TextOverflow.Clip) }
                                        }
                                    }
                                    first = false
                                }
                            }
                            if (foryou != null) V3Row(first, onLavori, { Icon(androidx.compose.material.icons.Icons.Outlined.EventNote, null, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }, { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx3) }) {
                                Text(stringResource(R.string.lavori_all) + (lavoriLine?.let { " · $it" } ?: ""), style = V3.Name)
                            }
                        }
                    }
                }
            }
        }
        }
        val renderEsiti: () -> Unit = {
        val moving = movingIn("esiti")
        // Gli esiti di oggi dalla cronologia: i rossi in cima, poi «Tutti gli esiti» apre la pagina del terzo box.
        it.pixelbox.cmwatch.rules.Kpi.outcomes(kpiPage, now, zone)?.let { out ->
            val liveNames = kpiState?.sessions.orEmpty().filter { x -> x.state != it.pixelbox.cmwatch.contract.SessionState.GONE }.map { x -> x.name }.toSet()
            dragPresent += "esiti"
            item(key = "sec-esiti") {
                // In cima ha la scheda delle altre voci del tabellone (Franz 03/11 08:25, app-in-cima-uguali-03-11).
                if ("esiti" in liveTop) BoardCard(moving(), boardAbove("esiti"), boardBelow("esiti")) { SlotRow(sectionDrag("esiti"), stringResource(R.string.box_outcomes_title), androidx.compose.material.icons.Icons.Outlined.SportsScore, (out.red.size + out.settled).takeIf { n -> n > 0 }?.toString(), right = if (esitiOpen) null else esitiLine(out), tag = "home-sez-esiti", open = esitiOpen, onToggle = { esitiOpen = !esitiOpen; save("esiti", esitiOpen) }) }
                else Box(moving()) { V3Section(sectionDrag("esiti"), stringResource(R.string.box_outcomes_title), androidx.compose.material.icons.Icons.Outlined.SportsScore, (out.red.size + out.settled).takeIf { n -> n > 0 }?.toString(), right = if (esitiOpen) null else esitiLine(out), tag = "home-sez-esiti", open = esitiOpen, onToggle = { esitiOpen = !esitiOpen; save("esiti", esitiOpen) }) }
            }
            if (esitiOpen) item(key = "esiti") {
                Box(moving()) {
                    V3List {
                        val shown = if (out.red.isNotEmpty()) out.red.take(3) else out.settledRows.take(2)
                        if (shown.isEmpty()) V3Row(true, null, {}) { Text(stringResource(R.string.box_outcomes_none), style = V3.Small) }
                        shown.forEachIndexed { i, d ->
                            val red = d.ref != null
                            V3Row(i == 0, { if (d.session in liveNames) onOpen(d.session) else onBox(HomeBox.OUTCOMES) }, {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    StateGlyph(if (red) it.pixelbox.cmwatch.rules.Rail.Glyph.RED else it.pixelbox.cmwatch.rules.Rail.Glyph.DONE)
                                    Text(hhmmOf(d.at), style = V3.RailText.copy(color = if (red) V3.Red else V3.Tx2))
                                }
                            }, fill = if (V3.day && red) V3.RedFill else androidx.compose.ui.graphics.Color.Transparent) {
                                Text(d.session, style = V3.Name)
                                Text(d.text, style = V3.Small, maxLines = 2, overflow = TextOverflow.Clip)
                            }
                        }
                        V3Row(shown.isEmpty(), { onBox(HomeBox.OUTCOMES) }, { StateGlyph(it.pixelbox.cmwatch.rules.Rail.Glyph.DONE) }, {
                            Text(out.settled.toString(), style = V3.Meter, modifier = Modifier.padding(end = 4.dp))
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx3)
                        }) { Text(stringResource(R.string.home_all_outcomes), style = V3.Name) }
                    }
                }
            }
        }
        }
        // Utilizzo, Sistema, Plugin e skill e Chiuse: la stessa struttura delle altre voci (Franz 31/10 17:04), una voce per volta.
        val hasUsage = usage != null && showUsage
        val hasPlugins = plugins != null && onPluginsLoad != null && onPluginCmd != null
        val renderUsage: () -> Unit = {
            val moving = movingIn("usage")
            // Nel tabellone come terzo blocco, l'utilizzo non è più una sezione dell'elenco.
            if (hasUsage && !usageInBoard) {
                dragPresent += "usage"
                item(key = "sec-usage") {
                    val weeks = it.pixelbox.cmwatch.rules.UtilizzoRules.shownQuota(kpiState?.quota.orEmpty()).filter { it.value.w7 != null }
                    // Con più account il nome si accorcia: il riepilogo sta su una riga.
                    val line = weeks.singleOrNull()?.let { (_, q) -> stringResource(R.string.home_usage_week, q.w7!!) } ?: weeks.joinToString(" · ") { (a, q) -> "${if (a.length > 5) a.take(4) + "." else a} ${q.w7}%" }
                    Box(moving()) { V3Section(sectionDrag("usage"), stringResource(R.string.home_sec_usage), androidx.compose.material.icons.Icons.Outlined.DataUsage, right = line.takeIf { it.isNotEmpty() }, tag = "home-sez-utilizzo", open = usageOpen) { usageOpen = !usageOpen; save("usage", usageOpen) } }
                }
                if (usageOpen) item(key = "usage-body") { Box(moving()) { V3List { usage!!() } } }
            }
        }
        // Contratto 1.90 (Franz 28/10 13:19): compatta in verde, aperta da sola in giallo e in rosso; il tocco vale finché il livello non cambia.
        val renderSystem: () -> Unit = {
            val moving = movingIn("system")
            system?.let { sys ->
                dragPresent += "system"
                val sysOpen = SystemRules.isOpen(sys.level, sysManual)
                item(key = "sec-system") {
                    Box(moving()) { V3Section(sectionDrag("system"), stringResource(R.string.home_sec_system), androidx.compose.material.icons.Icons.Outlined.Memory, right = if (sysOpen) null else systemSummary(sys), tag = "home-sez-sistema", open = sysOpen, dot = if (sysOpen || sys.level == "green") null else systemTone(sys.level)) { sysManual = SystemRules.Manual(sys.level, !sysOpen) } }
                }
                if (sysOpen) item(key = "system-body") { Column(moving(), verticalArrangement = Arrangement.spacedBy(8.dp)) { SystemCard(sys, ops, onSystem); kpiData?.health?.let { Kpi12(it) } } }
            }
        }
        // Contratto 1.95: «Plugin e skill», chiusa col numero degli aggiornamenti; l'elenco si chiede all'apertura.
        val renderPlugins: () -> Unit = {
            val moving = movingIn("plugins")
            if (hasPlugins) {
                dragPresent += "plugins"
                item(key = "sec-plugins") {
                    val runnerState = pluginsRunner?.state?.collectAsState()?.value
                    val n = it.pixelbox.cmwatch.rules.Plugins.pending(runnerState?.page, plugins!!)
                    val line = if (pluginsOpen) null else if (n > 0) pluralStringResource(R.plurals.plugins_to_update, n, n) else stringResource(R.string.plugins_up_to_date)
                    Box(moving()) { V3Section(sectionDrag("plugins"), stringResource(R.string.home_sec_plugins), androidx.compose.material.icons.Icons.Outlined.Extension, right = line, tag = "home-sez-plugin", open = pluginsOpen) { pluginsOpen = !pluginsOpen; save("plugins", pluginsOpen) } }
                }
                if (pluginsOpen) item(key = "plugins-body") { Box(moving()) { PluginsCard(plugins!!, onPluginsLoad!!, onPluginCmd!!, pluginsInitial, pluginsRunner) } }
            }
        }
        // Le voci del programma del 01/11 (Franz 02/11 08:05): accordion come le altre, si aprono sul posto; ci sono finché hanno qualcosa.
        fun renderNew(key: String) {
            val r = newRow(key) ?: return
            val moving = movingIn(key)
            dragPresent += key
            item(key = "sec-$key") { Box(moving()) { V3Section(sectionDrag(key), stringResource(r.title), r.icon, r.count, right = if (r.open.value) null else rightOf(key), tag = r.tag, open = r.open.value, hot = r.hot) { toggleNew(r, key) } } }
            if (r.open.value) item(key = "$key-body") { Box(moving()) { bodies[key]?.invoke() } }
        }
        val renderClosed: () -> Unit = {
            val moving = movingIn("closed")
            closedGroup?.let { g ->
                dragPresent += "closed"
                // Dentro Sessioni, ferma come lei: non si prende (app-posizioni-sistema-27-11).
                item(key = "sec-closed") { Box(moving()) { V3Section(Modifier, stringResource(R.string.cat_closed), androidx.compose.material.icons.Icons.Outlined.Inventory2, g.closed.size.toString(), tag = "home-sez-chiuse", nav = true, onToggle = onClosed) } }
            }
        }
        // L'ordine scelto da Franz (Impostazioni › Riordina la home); tabellone e «Ti aspettano» restano fissi qui sopra.
        dragPresent.clear()
        val slotDrag: (String) -> Modifier = { k -> if (weekAlarm && k == "usage") Modifier else sectionDrag(k) }
        // La riga dello slot, col suo dato in più: nello slot dell'allarme e per ogni voce del tabellone (app-tabellone-aperte-02-11).
        val slotFor: @Composable (String) -> Unit = { pin ->
            val icons = androidx.compose.material.icons.Icons.Outlined
            when (pin) {
                "lavori" -> if (showLavori && lavoriInfo != null) LavoriSlotRow(lavoriInfo, now, slotDrag("lavori"), lavoriOpen) { lavoriOpen = !lavoriOpen; save("lavori", lavoriOpen) }
                else if (showLavori && (foryou != null || outside.isNotEmpty())) SlotRow(slotDrag("lavori"), stringResource(R.string.lavori_title), icons.Checklist, lavoriCount?.toString(), right = if (lavoriOpen) null else lavoriLine, tag = "home-sez-lavori", open = lavoriOpen) { lavoriOpen = !lavoriOpen; save("lavori", lavoriOpen) }
                "usage" -> if (hasUsage) {
                    if (weekSlot != null || usageAlarm != null) UsageSlotRow(weekSlot, now, slotDrag("usage"), usageOpen, usageAlarm) { usageOpen = !usageOpen; save("usage", usageOpen) }
                    else SlotRow(slotDrag("usage"), stringResource(R.string.home_sec_usage), icons.DataUsage, tag = "home-sez-utilizzo", open = usageOpen) { usageOpen = !usageOpen; save("usage", usageOpen) }
                    FoldIn(usageOpen) { androidx.compose.runtime.CompositionLocalProvider(LocalUsageInSlot provides true) { usage!!() } }
                }
                "system" -> system?.let { sys ->
                    val sysOpen = SystemRules.isOpen(sys.level, sysManual)
                    SystemSlotRow(it.pixelbox.cmwatch.rules.SlotInfo.system(sys, kpiState?.hostsStatus.orEmpty(), kpiState?.sessions.orEmpty()), slotDrag("system"), sysOpen) { sysManual = SystemRules.Manual(sys.level, !sysOpen) }
                    FoldIn(sysOpen) { Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { SystemCard(sys, ops, onSystem); kpiData?.health?.let { Kpi12(it) } } }
                }
                "plugins" -> if (hasPlugins) {
                    PluginsSlotRow(it.pixelbox.cmwatch.rules.SlotInfo.plugins(plugins!!), zone, slotDrag("plugins"), pluginsOpen) { pluginsOpen = !pluginsOpen; save("plugins", pluginsOpen) }
                    FoldIn(pluginsOpen) { Box(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) { PluginsCard(plugins!!, onPluginsLoad!!, onPluginCmd!!, pluginsInitial, pluginsRunner) } }
                }
                "prima_raccolta", "seguiti", "prove", "decisioni", "da_guardare", "monitors", "rendiconti", "pagella" -> newRow(pin)?.let { r ->
                    SlotRow(slotDrag(pin), stringResource(r.title), r.icon, r.count, right = if (r.open.value) null else rightOf(pin), tag = r.tag, open = r.open.value, hot = r.hot) { toggleNew(r, pin) }
                    FoldIn(r.open.value) { Box(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) { bodies[pin]?.invoke() } }
                }
                "closed" -> closedGroup?.let { g -> SlotRow(slotDrag("closed"), stringResource(R.string.cat_closed), icons.Inventory2, g.closed.size.toString(), tag = "home-sez-chiuse", nav = true, onToggle = onClosed) }
            }
        }
        slotContent = {
            // app-tabellone-utilizzo-a-13-11 (Franz 13/11 15:41 e 15:46): sotto i tre blocchi niente riga degli esiti, che restano nelle voci
            // della Home al loro posto; qui si aprono solo i dettagli dell'utilizzo.
            if (usageInBoard && usage != null) FoldIn(usageOpen) { androidx.compose.runtime.CompositionLocalProvider(LocalUsageInSlot provides true) { usage() } }
            pin?.takeIf { k -> !(usageInBoard && k == "usage") }?.let { k -> slotFor(k) }
        }
        // Il corpo di Lavori è fatto di più elementi della lista: agganciata, la testa sta nello slot e il corpo apre subito sotto.
        if (listSkip == "lavori") renderLavori()
        fun renderKey(k: String) {
            if (k == listSkip) return
            when (k) {
                "prima_raccolta", "seguiti", "prove", "decisioni", "da_guardare", "monitors", "rendiconti", "pagella" -> renderNew(k)
                // Chiuse sta sotto le sessioni, in fondo (scelta 2, Franz 02/11 17:43): sotto la lista aperta di Sessioni; senza sessioni è
                // lei la riga di Sessioni nel tabellone, così resta raggiungibile (app-posizioni-sistema-27-11). Plugin e skill dentro Sistema.
                "sessions" -> {
                    // Senza sessioni vive la sottosezione sta in cima alla colonna della plancia, e nella home sotto la riga di Chiuse.
                    if (!sessionsLive && parts != null) renderBand()
                    renderSessions()
                    if (listSkip != "closed" && (parts != null || (sessionsLive && sessionsOpen))) renderClosed()
                    else if (parts == null && !sessionsLive) closedGroup?.let { g ->
                        item(key = "sec-closed") {
                            BoardCard(movingIn("closed")(), boardAbove("sessions"), boardBelow("sessions")) {
                                SlotRow(Modifier, stringResource(R.string.cat_closed), androidx.compose.material.icons.Icons.Outlined.Inventory2, g.closed.size.toString(), tag = "home-sez-chiuse", nav = true, onToggle = onClosed)
                            }
                        }
                    }
                    if (!sessionsLive && parts == null) renderBand()
                }
                "notte" -> renderNotte()
                "lavori" -> renderLavori()
                "esiti" -> renderEsiti()
                "usage" -> renderUsage()
                "system" -> { renderSystem(); if (listSkip != "plugins" && "system" !in liveTop) renderPlugins() }
            }
        }
        // Una voce del tabellone: la riga dello slot nel suo riquadro, aperta col suo corpo. Sessioni ed Esiti non hanno un dato in più:
        // disegnano da sé la stessa scheda quando stanno in cima (app-in-cima-uguali-03-11). Lavori ha il corpo fatto di più elementi:
        // la riga qui, il corpo subito sotto.
        fun renderBoard(k: String) {
            if (k == listSkip) return
            val has = when (k) {
                "lavori" -> showLavori && (foryou != null || outside.isNotEmpty())
                "usage" -> hasUsage
                "system" -> system != null
                "plugins" -> hasPlugins
                "closed" -> closedGroup != null
                "prima_raccolta", "seguiti", "prove", "decisioni", "da_guardare", "monitors", "rendiconti", "pagella" -> newRow(k) != null
                else -> false
            }
            if (!has) { renderKey(k); return }
            dragPresent += k
            item(key = "sec-$k") {
                BoardCard(movingIn(k)(), boardAbove(k), boardBelow(k)) { slotFor(k) }
            }
            if (k == "lavori") renderLavori()
        }
        val shownCats = it.pixelbox.cmwatch.rules.Urgenti.withUrgent(if (catDrag) it.pixelbox.cmwatch.rules.HomeCats.catOrder(cats, dragOrder.orEmpty()) else cats, urgentFold?.open == true || urgentHeld)
        fun tapCat(id: String) {
            val forced = id == "you" && (urgentFold?.open == true || urgentHeld)
            if (forced) { urgentFold?.takeIf { it.open }?.shut?.invoke(); urgentHeld = false }
            if (!forced || catsNow.any { c -> c.id == id && c.open }) setCats(it.pixelbox.cmwatch.rules.HomeCats.toggle(catsNow, id))
        }
        fun moveCatTo(i: Int, to: Int) = setCats(it.pixelbox.cmwatch.rules.HomeCats.moveCat(cats, i, to))
        // Una colonna della plancia (Home.svelte con `part`): le voci in cima di questa categoria, poi le sue sezioni.
        if (parts != null) parts.forEach { part ->
            // La testata da bordo a bordo della colonna, oltre il margine della lista (12 dp per lato), come nella PWA.
            partHead?.let { h -> stickyHeader(key = "head-$part") { Box(Modifier.layout { m, c -> val e = 12.dp.roundToPx(); val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * e, maxWidth = c.maxWidth + 2 * e)); layout(c.maxWidth, p.height) { p.place(-e, 0) } }) { h(part) } } }
            if (part == "you") {
                elicitations.forEach { e -> item(key = "elicit-${e.id}") { Box(Modifier.animateItem()) { ElicitationCard(e, now, onElicit) } } }
                if (allDone) item(key = "all-done") { Box(Modifier.animateItem().fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) { AllDoneCheck() } }
            }
            // La colonna Sessioni (app-home-sessioni-a-se-08-11): le sessioni stanno a sé, con Chiuse.
            val keys = if (part == "sessions") listOf("sessions") else (up.filter { k -> catFor(k) == part } + cats.firstOrNull { c -> c.id == part }?.sections.orEmpty()).distinct()
            val before = dragPresent.size
            keys.forEach(::renderKey)
            if (part == "tools" && "system" in up && "plugins" !in keys) renderPlugins()
            if (part == "you") kpiState?.let(it.pixelbox.cmwatch.rules.ToccaRules::closedToday)?.let { td -> item(key = "tocca-closed") { ToccaClosedRow(td, Modifier.animateItem()) } }
            if (part == "you" && dragPresent.size == before) item(key = "you-empty") { Text(stringResource(R.string.desk_you_empty), Modifier.padding(horizontal = 6.dp, vertical = 10.dp), color = V3.Tx2, style = MaterialTheme.typography.bodyMedium) }
            partFoot?.let { f -> item(key = "foot-$part") { f(part) } }
        }
        if (parts != null) return@LazyColumn
        // La fascia «In cima» con la sua etichetta non c'è più: le voci sono righe del tabellone (app-utilizzo-una-barra-03-11).
        // Le sessioni a sé (app-home-sessioni-a-se-08-11) non stanno più fra il tabellone e le categorie: sono la sua prima riga, con
        // Chiuse, poi le voci di Franz (app-posizioni-sistema-27-11, Franz 27/11 21:27).
        boardKeys.forEach(::renderBoard)
        // Il bordo non si vede più (app-tabellone-quattro-02-11): serve solo alle voci del tabellone per uscirne verso la loro categoria.
        if (dragKey != null && dragKey in up) dragPresent += edge
        item(key = "top-edge") { Box(Modifier.animateItem()) { TopEdge(false, false, sectionDrag(edge)) } }
        shownCats.forEachIndexed { ci, c ->
            val catZone = sectionDrag("cat:${c.id}")
            if (c.open) item(key = "cat-${c.id}") { Box(movingIn("cat:${c.id}")()) { if (catHas[c.id] == true) CatLabel(c.id, catZone.catMoveActions(catName(c.id), ci, shownCats.size, ::moveCatTo), amber = c.id == "you" && catBits(c.id).second, divider = true) { if (!it.pixelbox.cmwatch.rules.Leave.settling(System.currentTimeMillis())) tapCat(c.id) } } }
            else item(key = "cat-${c.id}") {
                Box(movingIn("cat:${c.id}")()) {
                    val (bits, amber) = catBits(c.id)
                    CatLabel(c.id, catZone.catMoveActions(catName(c.id), ci, shownCats.size, ::moveCatTo), amber = amber, divider = true, bits = bits){ if (!it.pixelbox.cmwatch.rules.Leave.settling(System.currentTimeMillis())) tapCat(c.id) }
                }
            }
            if (!c.open) return@forEachIndexed
            val before = dragPresent.size
            (liveBelow?.filter { k -> catFor(k) == c.id } ?: c.sections).forEach(::renderKey)
            // Con Sistema sul tabellone, Plugin e skill restano nella loro categoria, che si sposta come le altre (Franz 03/11 18:54,
            // app-risorse-categoria-03-11).
            if (c.id == "tools" && "system" in liveTop && listSkip != "plugins" && "plugins" !in liveTop) renderPlugins()
            // Le voci uscite da sole oggi, solo da guardare (app-pulizia-tocca-03-11, contratto 1.113); all'avvio entrano con le altre.
            if (c.id == "you") kpiState?.let(it.pixelbox.cmwatch.rules.ToccaRules::closedToday)?.let { td -> item(key = "tocca-closed") { ToccaClosedRow(td, Modifier.animateItem().entrata(entrataBlock(entrata))) } }
            catHas[c.id] = dragPresent.size > before
        }
        footer?.let { f -> item(key = "footer") { f() } }
    }
    }
    if (dragKey != null && dragKey in up) OffTopDrop(offEdge, dragY > offEdge)
    dragKey?.let { k -> HomeDragGhost(k, Modifier.offset { androidx.compose.ui.unit.IntOffset(0, (dragY + dragGhostShift).toInt()) }, unified = kpiState?.attese != null) }
    if (dragKey == null) ghostFly?.let { k -> HomeDragGhost(k, Modifier.offset { androidx.compose.ui.unit.IntOffset(0, ghostY.value.toInt()) }, unified = kpiState?.attese != null) }
    }
}

internal fun groupLabel(g: Summary.Group) = when (g) {
    Summary.Group.WAITING -> R.plurals.summary_waiting
    Summary.Group.FINISHED -> R.plurals.summary_finished
    Summary.Group.WORKING -> R.plurals.summary_working
    Summary.Group.STILL -> R.plurals.summary_still
}

internal fun groupTone(g: Summary.Group): Color = when (g) {
    Summary.Group.WAITING -> Cm.briefWarn
    Summary.Group.FINISHED -> Cm.briefGood
    Summary.Group.WORKING -> Cm.briefRing
    Summary.Group.STILL -> Cm.text2
}

/**
 * app-scheda-sessione-a-26-11: la riga di stato sotto la testa della scheda aperta, «● aperta · ferma dalle 15:05 · Opus 5.5 medium ·
 * personale»; con la finestra aperta sul PC lo dice al posto di «aperta».
 */
@Composable
private fun SessionStatusLine(s: Session, group: Summary.Group, now: Long) {
    val state = when {
        group == Summary.Group.WORKING -> stringResource(R.string.k_state_working)
        group == Summary.Group.WAITING -> stringResource(R.string.k_state_waiting)
        s.outcome?.at != null -> stringResource(R.string.cleanup_finished_at, clockHm(s.outcome!!.at))
        else -> stringResource(R.string.k_still_since, clockHm(s.since))
    }
    val model = listOfNotNull(ModelText.short(s.model), s.effort).joinToString(" ").ifEmpty { null }
    val open = stringResource(R.string.cleanup_open)
    val attached = stringResource(R.string.cleanup_attached)
    Text(
        androidx.compose.ui.text.buildAnnotatedString {
            if (s.attached) append(attached)
            else withStyle(androidx.compose.ui.text.SpanStyle(color = Cm.idle, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)) { append("● $open") }
            listOfNotNull(state, model, s.account).forEach { append(" · "); append(it) }
        },
        style = V3.Small, modifier = Modifier.testTag("scheda-stato"),
    )
}

/** Priorità e «modello · effort · account» (il contesto sta in testa alla card, l'obiettivo sopra il testo). */
@Composable
private fun details(s: Session): List<String> = listOfNotNull(
    SessionsText.priority(s, stringResource(R.string.low_priority), stringResource(R.string.low_priority_offered)),
    listOfNotNull(ModelText.short(s.model), s.effort, s.account).joinToString(" · ").ifEmpty { null },
)

/**
 * Una sessione del riepilogo (Franz, 03/10 15:18, variante B): una card con il badge (colore della sessione, cerchio o
 * quadrato dell'account, glifo dello stato), nome, contesto e quota delle 5 ore; sotto l'ultimo esito o la domanda su due righe e la
 * barretta del contesto. Aperta: il testo intero, i dettagli, le opzioni o i consigli e la conversazione.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
/** Dentro una colonna della plancia del tablet: le liste senza riquadri (app-superfici-neutre-04-11). */
internal val LocalInColumn = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
private fun SummaryCard(
    r: Summary.Row, open: Boolean, onToggle: () -> Unit,
    onAnswer: (Int) -> Unit, onStep: (String) -> Unit, onOpen: () -> Unit,
    firstFilled: Boolean = true, canExit: Boolean = false, onClose: (save: Boolean) -> Unit = {}, closeSave: Boolean = false, closing: Boolean = false, refused: String? = null, onRefusedSeen: () -> Unit = {}, onArm: ((String) -> Unit)? = null, now: Long = System.currentTimeMillis() / 1000,
    onFollow: (Boolean) -> Unit = {}, onAskMaster: (() -> Unit)? = null,
    menuState: it.pixelbox.cmwatch.contract.State? = null, mine: it.pixelbox.cmwatch.rules.SessionMenu.Mine = it.pixelbox.cmwatch.rules.SessionMenu.Mine(),
    onMine: ((it.pixelbox.cmwatch.rules.SessionMenu.Kind) -> Unit)? = null, onOpenInClaude: (() -> Unit)? = null, onRestartClean: (() -> Unit)? = null,
    /** L'ok a un compito del registro che questa sessione chiede (Franz 23/10: «Approva» nella scheda della sessione). */
    onApprove: (task: String, note: String, choice: String?) -> Unit = { _, _, _ -> },
    todo: Pair<Int, Int>? = null, sessionTodo: (@Composable (String) -> Unit)? = null,
    /**
     * app-riall-3-doppioni-16-11 (direzione A): con la lista unica (≥ 0) la scheda non risponde: la mano di «Per te» col numero porta
     * alla sessione, e spariscono i tasti, le domande, gli ok e i Prossimi. -1: senza la lista unica, come prima.
     */
    perTe: Int = -1,
    /** Contratto 1.80: il tasto «Fatto» di una ferma (op `attention_done`). */
    onDone: (AttentionQueue.Done) -> Unit = {},
    /** Strada B (23/10): i lavori di questa sessione che aspettano te, ognuno col suo tasto (Fatto o Avvia). */
    works: List<Lavori.ForYou> = emptyList(),
    onWorkDone: (Lavori.ForYou) -> Unit = {}, onWorkStart: (Lavori.ForYou) -> Unit = {},
    /** Franz 24/10 00:46: i suggerimenti su questa sessione (il contesto alto), ognuno col suo tasto tonale. */
    services: List<MasterHome.Row> = emptyList(), onService: (MasterHome.Row) -> Unit = {},
    /** I KPI 6 e 11: gli eventi di oggi della sessione; null = cronologia non ancora arrivata (niente grafici). */
    kpiEvents: List<it.pixelbox.cmwatch.contract.TimelineEvent>? = null,
    /** Proposta 10 (1.96): i turni di oggi della sessione col costo; null = op `kpi` non ancora arrivata. */
    kpiTurns: List<it.pixelbox.cmwatch.contract.KpiTurn>? = null,
    /** Contratto 1.156: i risultati di oggi della sessione e il tocco che apre la sessione su una voce della chat. */
    kpiResults: List<it.pixelbox.cmwatch.contract.KpiResult>? = null, onJump: ((String) -> Unit)? = null,
    /** Proposta 5: la parte di token di oggi della sessione sul suo account; null senza dati. */
    todayShare: Int? = null,
    /** Stile «Studio e Diretta»: il «Fatto» è pieno solo per la prima che aspetta; l'ora dell'ultimo rosso di oggi; `firstInList` senza il filo sopra. */
    doneFilled: Boolean = false, lastRed: Long? = null, firstInList: Boolean = true,
    /** «Apri» accanto al nome, nella colonna delle sessioni della plancia (app-sessioni-evidenti-06-11, J2). */
    openKey: Boolean = false,
) {
    val s = r.session
    // La card si segna sullo schermo finché è composta (transizione C): aperta da qui, la sessione vola da lei.
    val onScreen = LocalCardsOnScreen.current
    androidx.compose.runtime.DisposableEffect(onScreen, s.name) {
        onScreen?.let { m -> m[s.name] = (m[s.name] ?: 0) + 1 }
        onDispose { onScreen?.let { m -> val n = (m[s.name] ?: 1) - 1; if (n <= 0) m.remove(s.name) else m[s.name] = n } }
    }
    var closeAsk by rememberSaveable(s.name) { mutableStateOf(false) }
    // app-doppioni-08-12 (contratto 1.174, Franz 08/12 16:43): «Chiudi il doppione» sulla scheda di un doppione senza finestra, in
    // qualunque stato e anche per la master; prende il posto del «Chiudi» della pulizia.
    val closeDup = LocalCloseDuplicate.current
    val dupOn = closeDup != null && it.pixelbox.cmwatch.rules.MasterService.closeDuplicateOk(s, menuState?.ops)
    var dupAsk by rememberSaveable(s.name) { mutableStateOf(false) }
    // Il menu contestuale della sessione sulla card (Franz, 14/10 20:58: «il menu contestuale di una sessione non lo vedo»):
    // pressione lunga o tasto destro; «Chiudi» chiede conferma nella card, come la chiusura del riordino.
    var menu by remember { mutableStateOf(false) }
    // Il tasto di un passo toccato resta segnato «mandato» finché la sessione non cambia esito (Franz, 06/10 12:32).
    var sentSteps by rememberSaveable(s.name, s.outcome?.at) { mutableStateOf(listOf<String>()) }
    val waiting = r.group == Summary.Group.WAITING
    val parsed = androidx.compose.runtime.remember(r.text) { it.pixelbox.cmwatch.rules.NextSteps.parse(r.text.orEmpty()) }
    // app-prossimi-scheda-01-01: le voci che ci sono ancora; una con la sua scheda la apre, e sparisce quando la scheda si chiude. Ripartita, nessuna.
    val nextRow = androidx.compose.runtime.remember(r.text, s.nextSteps, s.outcome?.at, s.turnStarted) { it.pixelbox.cmwatch.rules.NextSteps.row(r.text.orEmpty(), s.outcome?.at, s.outcome?.at, it.pixelbox.cmwatch.rules.NextSteps.of(s)) }
    val nextSend = it.pixelbox.cmwatch.rules.NextSteps.toSend(nextRow)
    val nextCards = nextRow.filter { it.wid != null }
    val cardUri = androidx.compose.ui.platform.LocalUriHandler.current
    // L'esito per primo e senza l'etichetta «Esito:»; la domanda così com'è.
    val shown = if (waiting) parsed.text else s.outcome?.let { o -> it.pixelbox.cmwatch.rules.OutcomeText.summary(o) } ?: parsed.text
    val body = it.pixelbox.cmwatch.rules.Markdown.parse(shown).text.trim()
    // app-attesa-dettagli-02-11: aperta, la scheda dice cosa si sceglie e cosa sta facendo; le statistiche vanno in fondo.
    val detail = androidx.compose.runtime.remember(s, r.group, body) { it.pixelbox.cmwatch.rules.SessionDetail.of(s, r.group, body) }
    val glyph = it.pixelbox.cmwatch.rules.Rail.glyph(s, r.group)
    val sinceWait = it.pixelbox.cmwatch.rules.Kpi.waitingSince(s)
    val railText = when {
        glyph == it.pixelbox.cmwatch.rules.Rail.Glyph.WAITING && sinceWait != null -> railSpan(sinceWait, now)
        glyph == it.pixelbox.cmwatch.rules.Rail.Glyph.BUSY && s.turnStarted != null -> railSpan(s.turnStarted!!, now)
        glyph == it.pixelbox.cmwatch.rules.Rail.Glyph.DONE && s.outcome?.at != null -> hhmmOf(s.outcome!!.at)
        glyph == it.pixelbox.cmwatch.rules.Rail.Glyph.STILL -> hhmmOf(s.since)
        else -> null
    }
    val square = !it.pixelbox.cmwatch.rules.Accounts.personal(s.account, s.accountKind)
    // Franz 02/11 15:38 (app-feedback-azioni-02-11): Fatto e Ok si accendono al tocco (vibrazione di conferma, voce 13) e dopo la
    // conferma la card si chiude in altezza senza aspettare lo stato nuovo (Leave.confirmMs); se dopo 15 s lo stato la mostra
    // ancora, il PC non l'ha chiusa e la card torna.
    val waitKey = "${s.name}@${s.needsYou?.at ?: s.turnBlocking?.at ?: 0}"
    var wPick by remember(waitKey) { mutableStateOf<String?>(null) }
    var wGone by remember(waitKey) { mutableStateOf(false) }
    val offAnim = animationsOff()
    val view = androidx.compose.ui.platform.LocalView.current
    val wScope = androidx.compose.runtime.rememberCoroutineScope()
    val wAct: (String, () -> Unit) -> Unit = { choice, send ->
        if (wPick == null) {
            wPick = choice; Gesture.mark(); view.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM); send()
            wScope.launch { kotlinx.coroutines.delay(it.pixelbox.cmwatch.rules.Leave.confirmMs(offAnim, ok = true)); wGone = true; kotlinx.coroutines.delay(15_000); wGone = false; wPick = null }
        }
    }
    // Solo le card in attesa escono: le altre restano nel loro posto senza contenitori in più (stessa impaginazione di prima).
    // Nelle colonne della plancia del tablet anche le sessioni in attesa sono righe libere con divisori (app-superfici-neutre-04-11).
    val boxed = waiting && !LocalInColumn.current
    // Le sessioni compatte (app-sessioni-compatte-06-11, Franz 06/11 14:56 e 20:25): chiusa, la scheda ha la misura di tutte le
    // altre anche con tasti o testi diversi — il nome, il contesto, la prossima azione su una riga che sfuma e il tasto della
    // scelta, che la apre come la freccia; aperta, tutto il resto e la misura del contenuto. Gli stati di passaggio (chiusura,
    // conferma, rifiuto) si vedono sempre.
    val compact = !open && !closing && !closeAsk && refused == null
    val okStep0 = if (waiting && s.question == null && perTe < 0) AttentionQueue.okOf(s) else null
    val verb = if (!compact) null else if (perTe >= 0) {
        // Resta «Chiudi», che non è una voce di «Per te», e solo quando la sessione non aspetta niente.
        if (perTe == 0 && it.pixelbox.cmwatch.rules.MasterService.cleanup(s, canExit, now)?.canClose == true) stringResource(R.string.cleanup_close_short) else null
    } else when {
        waiting && s.question != null -> stringResource(if (s.question!!.options.isNotEmpty()) R.string.card_choose else R.string.card_reply)
        r.approvals.isNotEmpty() -> stringResource(R.string.approve)
        okStep0 != null -> stringResource(R.string.attention_ok)
        waiting && s.question == null && AttentionQueue.doneOf(s) != null -> stringResource(R.string.attention_done)
        it.pixelbox.cmwatch.rules.MasterService.cleanup(s, canExit, now)?.canClose == true -> stringResource(R.string.cleanup_close_short)
        else -> null
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // La misura fissa: la riga del nome, una riga di testo e i margini, dalla tipografia (regge il testo grande).
    // Il nome prima di tutto (app-ti-aspetta-titolo-320-10-11, Franz: «su un telefono largo 320 dp col testo grande il nome della
    // sessione resta leggibile»): se il nome intero e quello che gli sta accanto (contesto, tasto, freccia) non entrano in una riga,
    // il nome prende la riga sua e il resto va intero sotto, a destra; chiusa, la scheda cresce di quella riga. Prima il nome si
    // stringeva fino a sparire: a 320 dp col testo a 1,3 «Scegli» e «ctx» lasciavano la riga senza nome.
    // Si decide mentre si misura, non con uno stato: la scheda ha `smoothSize`, e una seconda misura la faceva crescere animata appena
    // compariva. `nameExtra`: quanto la riga del nome su due righe è più alta di una, scritto dal blocco del nome e letto dall'altezza
    // fissa della scheda chiusa nello stesso passaggio. Lo scrive a ogni sua misura e resta finché non si rimisura: la scheda si rimisura
    // anche senza di lui.
    var rowW by remember { mutableStateOf(Int.MAX_VALUE) }
    val nameGlyph = it.pixelbox.cmwatch.rules.PermissionModes.homeGlyph(s)
    val nameExtra = remember { intArrayOf(0) }
    // La chiusura armata (contratto 1.120, 1.155) nella scheda chiusa (app-pillola-chiusura-24-11): la pillola sta subito sotto la
    // riga e la scheda cresce solo di lei, misurata nello stesso passaggio come `nameExtra`; prima il fondo la tagliava a metà.
    val armExtra = remember { intArrayOf(0) }
    val armed = compact && s.closing != null
    val compactH = with(density) { maxOf(32.dp, V3.Name.lineHeight.toDp()) + 4.dp + V3.Body.lineHeight.toDp() + 18.dp }
    val cardTap = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    // Il collo (app-effetti-movimenti-04-11, punto 1): sul tablet la scheda si stacca dalla lista prima di diventare la colonna.
    val neck = remember { Neck() }
    val neckScope = androidx.compose.runtime.rememberCoroutineScope()
    val neckOn = LocalReflow.current != null && !animationsOff()
    val openNeck = { if (neckOn) neckScope.launch { neck.t.snapTo(0f); neck.t.animateTo(1f, androidx.compose.animation.core.tween(NeckGeo.MS, easing = androidx.compose.animation.core.LinearEasing)); onOpen(); kotlinx.coroutines.delay(40); neck.t.snapTo(0f) } else onOpen(); Unit }
    val cardBody: @Composable () -> Unit = {
    if (!boxed && !firstInList) Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
    Row(
        // La chat si restringe verso la sua card durante il gesto indietro.
        Modifier.fly("card-${s.id}").reflow("r-${s.name}").fillMaxWidth().then(if (boxed) Modifier.clip(V3.Shape).background(if (V3.day) V3.WaitFill else V3.S2).then(if (V3.day) Modifier.border(1.dp, V3.WaitLine, V3.Shape) else Modifier.border(1.dp, LitEdge, V3.Shape)) else Modifier).smoothSize()
            // Franz, 03/10 17:05: il tocco sulla card porta dritto alla sessione; il tasto ▼ la apre sul posto.
            // Al tocco la scheda si contrae al 98 % prima di diventare la pagina o la colonna (app-effetti-movimenti-04-11, punto 1).
            .neck(neck, V3.S2).cardPress(cardTap).handCursor().combinedClickable(interactionSource = cardTap, indication = androidx.compose.material3.ripple(), onClick = openNeck, onLongClick = { menu = true }).contextClick { menu = true }
            .padding(end = 10.dp, top = 8.dp, bottom = 10.dp)
            .then(if (compact) Modifier.layout { m, c ->
                val p = m.measure(c.copy(minHeight = 0, maxHeight = (compactH + 400.dp).roundToPx()))
                val h = (compactH.roundToPx() + nameExtra[0] + (if (armed) armExtra[0] else 0)).coerceIn(c.minHeight, c.maxHeight)
                layout(p.width, h) { p.place(0, 0) }
            }.clipToBounds() else Modifier),
    ) {
    // Il binario: il glifo dello stato e, sotto, da quanto aspetta o lavora, o l'ora.
    // Il glifo sul centro delle maiuscole del nome (app-suggerimenti-icone-03-11): la riga del nome è alta quanto il tasto ▼ (32 dp)
    // o quanto il nome col testo grande, e il nome ci sta al centro; prima il glifo partiva da 4 dp e restava 2 dp più in alto.
    val nameRow = with(androidx.compose.ui.platform.LocalDensity.current) { maxOf(32.dp, V3.Name.lineHeight.toDp()) }
    Column(Modifier.width(V3.Rail).padding(top = nameRow / 2 - 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.capAlign(V3.Name)) { SessionRailIcon(s, glyph, s.context, square) }
        // Voce 3, fedele all'originale: il tempo di chi lavora ha l'onda del Thinking text.
        railText?.let { x -> if (glyph == it.pixelbox.cmwatch.rules.Rail.Glyph.BUSY) WaveText(x, V3.RailText, V3.tone(glyph)) else Text(x, style = V3.RailText.copy(color = if (glyph == it.pixelbox.cmwatch.rules.Rail.Glyph.STILL) V3.Tx2 else V3.tone(glyph)), maxLines = 1) }
    }
    Spacer(Modifier.width(8.dp))
    // Con «Apri» in una colonna stretta il nome viene prima del contesto: sotto 300 dp «ctx» lascia il posto, e il nome non va più
    // a capo a metà (app-sessioni-evidenti-06-11, golden planciaMasterOpen: «ledger / -api»).
    val ctxRoom = !openKey || rowW >= with(androidx.compose.ui.platform.LocalDensity.current) { 300.dp.roundToPx() }
    Column(Modifier.weight(1f).onSizeChanged { rowW = it.width }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Il segno della modalità dei permessi dopo il nome, solo se diverso dal solito (mockup del 14/10, schermata 2).
        val namePart: @Composable (Modifier) -> Unit = { m ->
            Row(m, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Su una riga sola, tagliato se non ci sta, come il nome nella web (`.name`, nowrap) e nelle altre righe di sessione:
                // nella colonna Sessioni a quattro colonne andava a capo a metà, «ledger- / api» (app-home-sessioni-a-se-08-11).
                val nameLines = LocalNameLines.current
                val nameWhole = LocalNameWhole.current
                Text(
                    s.name, style = V3.Name, modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                    onTextLayout = { l -> nameLines?.invoke(s.name, l.lineCount); nameWhole?.invoke(s.name, !l.hasVisualOverflow) },
                )
                PermissionGlyph(nameGlyph, 14.dp)
            }
        }
        val trailing: @Composable () -> Unit = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (s.duplicateOf != null) Tag(stringResource(R.string.cleanup_dup_tag), Cm.briefWarn)
            // Contratto 1.177 (design §6): la sessione di una cartella condivisa porta il nome dell'accesso, in lilla.
            s.guest?.let { g -> Tag(g.uppercase(), GuestLilac) }
            // «ctx 17%»: il contesto occupato, non un avanzamento del lavoro (osservazioni del 03/10).
            // La quota delle 5 ore dell'account al posto dell'età della sessione (Franz, 03/10 20:31: «non è un'informazione
            // rilevante»); il dato vecchio nel colore dell'attesa, come nel Quadro.
            // La quota 5h sta una volta sola, nel tabellone; qui il contesto e l'ora dell'ultimo rosso di oggi.
            if (ctxRoom && s.context != null && (waiting || r.group == Summary.Group.WORKING)) Text(stringResource(R.string.ctx_short, s.context!!), style = V3.Meter, maxLines = 1)
            if (!waiting && lastRed != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StateGlyph(it.pixelbox.cmwatch.rules.Rail.Glyph.RED, size = 14.dp)
                Text(hhmmOf(lastRed), style = V3.Meter.copy(color = V3.Red), maxLines = 1)
            }
            if (openKey) androidx.compose.material3.Surface(onClick = onOpen, shape = CircleShape, color = V3.S3, modifier = Modifier.handCursor().testTag("apri-${s.name}")) {
                Text(stringResource(R.string.desk_open), style = V3.Small.copy(color = V3.Tx, fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp))
            }
            if (perTe > 0) PerTeCardChip(perTe, onOpen)
            verb?.let { v -> V3Pill(v, filled = waiting, onClick = onToggle) }
            IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
                androidx.compose.material3.Icon(
                    if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    stringResource(if (open) R.string.steps_close else R.string.steps_open), tint = Cm.text2,
                )
            }
        } }
        val nameRowH = with(androidx.compose.ui.platform.LocalDensity.current) { maxOf(32.dp, V3.Name.lineHeight.toDp()) }
        androidx.compose.ui.layout.Layout(content = { namePart(Modifier); trailing() }) { ms, c ->
            val trail = ms[1].measure(c.copy(minWidth = 0, minHeight = 0))
            val gap = 8.dp.roundToPx()
            val rowPx = nameRowH.roundToPx()
            val w = c.maxWidth
            if (ms[0].maxIntrinsicWidth(rowPx) + gap + trail.width <= w) {
                val name = ms[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = (w - gap - trail.width).coerceAtLeast(0)))
                nameExtra[0] = 0
                val h = maxOf(name.height, trail.height)
                layout(w, h) { name.placeRelative(0, (h - name.height) / 2); trail.placeRelative(w - trail.width, (h - trail.height) / 2) }
            } else {
                // Il nome sulla riga sua, intero o tagliato in fondo solo se non entra nemmeno da solo; il resto sotto, a destra.
                val name = ms[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = w))
                val top = maxOf(name.height, rowPx)
                val h = top + 4.dp.roundToPx() + trail.height
                nameExtra[0] = h - rowPx
                layout(w, h) { name.placeRelative(0, (top - name.height) / 2); trail.placeRelative(w - trail.width, top + 4.dp.roundToPx()) }
            }
        }
        // L'obiettivo della sessione, stabile, sopra l'attività del momento (osservazioni del 03/10): si legge anche dopo ore.
        // Aperta, nella forma K, sta in Adesso sotto il compito (app-scheda-sessione-semplice-19-11).
        if (!compact && !open) SessionsText.goalLine(s, stringResource(R.string.goal))?.let { g ->
            Text(g, style = V3.Small, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
        }
        // Le tappe della prova stanno nella scheda aperta, sotto il compito che verificano (app-scheda-sessione-a-26-11).
        // Franz 24/10 19:46 (B2): l'esito di una ferma più vecchio di 6 ore si spegne e dice da quante ore.
        val old = Summary.staleHours(r, now)
        // Chiusa, una sessione al lavoro è una riga: lo strumento in mono (app-home-riordino-29-10).
        val toolLine = s.tool?.takeIf { r.group == Summary.Group.WORKING && !open }
        val chips = todo?.takeIf { perTe < 0 && compact && (it.first > 0 || it.second > 0) }
        val bodyText: @Composable (Boolean) -> Unit = { full ->
            val bodyShown = if (old == null) androidx.compose.ui.text.AnnotatedString(body) else androidx.compose.ui.text.buildAnnotatedString {
                append(body); append("  ")
                withStyle(androidx.compose.ui.text.SpanStyle(color = Cm.briefWarn, fontStyle = androidx.compose.ui.text.font.FontStyle.Normal, fontFamily = V3.Mono, fontSize = 11.sp)) { append(stringResource(R.string.stale_ago, old)) }
            }
            val bodyStyle = (if (waiting || full) V3.Body else V3.Small).copy(fontStyle = if (old != null) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal)
            val bodyInk = if (waiting || full) V3.Tx else if (old != null) V3.Tx2.copy(alpha = 0.75f) else V3.Tx2
            // app-play-lettura-ovunque-27-11: aperta, il testo intero col ▶ oltre una riga (si legge il testo, non quanto è vecchio);
            // chiusa resta la riga d'anteprima, che apre la scheda.
            if (full) LongText(body, style = bodyStyle, color = bodyInk, annotated = bodyShown)
            else Text(bodyShown, style = bodyStyle, color = bodyInk, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.fadeEnd())
        }
        if (chips != null) Row(Modifier.fillMaxWidth().fadeEnd(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // Le richieste della sessione in testa alla riga: la scheda chiusa resta della sua misura (app-sessioni-compatte-06-11).
            if (chips.first > 0) TodoChip(stringResource(R.string.todo_decide, chips.first), true)
            if (chips.second > 0) TodoChip(stringResource(R.string.todo_verify, chips.second), false)
            Text(toolLine ?: body, style = if (toolLine != null) V3.Meter else if (waiting) V3.Body else V3.Small, color = if (waiting || toolLine != null) V3.Tx else V3.Tx2, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
        }
        else if (toolLine != null) Text(toolLine, style = V3.Meter, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.fadeEnd())
        else if (body.isNotBlank() && !open) bodyText(false)
        if (armed) s.closing?.let { c ->
            Box(Modifier.layout { m, k -> val p = m.measure(k); val top = 8.dp.roundToPx(); armExtra[0] = p.height + top; layout(p.width, p.height + top) { p.place(0, top) } }) { ArmedChip(c.mode) }
        }
        // Aperta: modello, effort e account sotto il nome, come nella testata della K.
        // app-scheda-sessione-a-26-11: aperta, sotto la testa la riga di stato «● aperta · ferma dalle 15:05 · modello · account».
        if (open) {
            SessionsText.priority(s, stringResource(R.string.low_priority), stringResource(R.string.low_priority_offered))?.let { p -> Text(p, style = V3.Small, maxLines = 1) }
            SessionStatusLine(s, r.group, now)
        }

        // I blocchi della scheda, gli stessi chiusa e aperta; aperta li mette nell'ordine della K.
        val askedBlock: @Composable () -> Unit = {
            if (waiting && !compact) Summary.askedFor(s)?.let { a ->
                Text(if (a.task != null) stringResource(R.string.asked_for_task, a.from, a.task!!) else stringResource(R.string.asked_for, a.from), style = MonoSmall)
            }
        }
        // Franz 23/10 19:34: gli ok del registro che questa sessione chiede, ognuno col suo Approva, qui e non in schede a parte.
        val approvalsBlock: @Composable () -> Unit = {
            if (!compact) {
                if (perTe < 0) r.approvals.forEach { a -> ApprovalLine(a, onApprove) }
                // Strada B (Franz 23/10 23:08): i lavori di questa sessione che aspettano te, qui come gli ok.
                HeadsUpNoteRow(s, now)
                works.forEach { w -> WorkLine(w, onDone = { onWorkDone(w) }, onStart = { onWorkStart(w) }) }
            }
        }
        val servicesBlock: @Composable () -> Unit = { if (!compact) services.forEach { row -> ServiceLine(row) { onService(row) } } }
        // Contratto 1.80: una ferma si chiude da qui col tasto «Fatto»; la scadenza di un needs-you accanto. Una voce dal «!» di
        // «Prossimi:» ha «Ok», che la manda alla sessione come un seguito (Franz 02/11 11:03).
        val okDoneBlock: @Composable () -> Unit = {
            val okStep = if (compact) null else okStep0
            if (okStep != null) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                V3Pill(stringResource(R.string.attention_ok), filled = doneFilled, confirmed = wPick == "ok") { wAct("ok") { onStep(okStep) } }
            }
            else if (perTe < 0 && waiting && s.question == null && !compact) AttentionQueue.doneOf(s)?.let { d ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.needsYou?.expiresAt?.let { expiryText(it, now) } ?: "", style = MonoSmall, color = Cm.text2, modifier = Modifier.weight(1f))
                    V3Pill(stringResource(R.string.attention_done), filled = doneFilled, confirmed = wPick == "done") { wAct("done") { onDone(d) } }
                }
            }
        }
        // Le opzioni della domanda subito, anche a card chiusa: rispondere è il motivo per cui la card è in cima.
        val questionBlock: @Composable () -> Unit = {
            if (waiting && !compact && perTe < 0) s.question?.let { q ->
                var holdHint by rememberSaveable(q.id) { mutableStateOf(false) }
                // Sul fondo della card il tonale di sempre quasi spariva (provini 03/10): un velo del colore primario.
                QuestionOptions(q, firstFilled = firstFilled, holdHint = holdHint, onHold = { holdHint = true }, onAnswer = onAnswer, tonal = if (V3.day) V3.S1 else V3.S3, v3 = true)
            }
        }
        // I consigli come tasti, sempre visibili (Franz, 03/10 17:27): il tocco li manda subito a quella sessione, che li
        // prende a fine turno se sta lavorando. Aperta, una ferma mostra anche le altre voci di «Prossimi:» (app-attesa-dettagli-02-11).
        val stepsBlock: @Composable (skip: String?) -> Unit = { skip ->
            if (perTe < 0 && (if (waiting) open else !compact) && nextCards.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { nextCards.forEach { c -> StepChip(c.text, c.blocking) { cardUri.openUri(it.pixelbox.cmwatch.rules.TiAspetta.link(c.wid!!)) } } }
            if (perTe < 0 && waiting && open && detail.steps.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val blocking = nextSend.filter { it.blocking }.map { it.text }
                detail.steps.filter { it.trim() != skip }.forEach { step -> StepChip(step, step in blocking, sent = step in sentSteps) { sentSteps = sentSteps + step; onStep(step) } }
            }
            if (perTe < 0 && !waiting && !compact && nextSend.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Contratto 1.38, variante 2: chi sblocca ha il filo ambra e il lucchetto (dal «!» o da `next_steps`).
                nextSend.filter { it.text != skip }.forEach { x -> val step = x.text; StepChip(step, x.blocking, sent = step in sentSteps) { sentSteps = sentSteps + step; onStep(step) } }
            }
        }
        // Contratto 1.37: compito chiuso o doppione, a sessione ferma; «Chiudi» solo senza finestra. Chi ha finito resta qui e
        // dice di essere aperta; la conferma sta nella card, senza finestre (Franz, 06/10 10:57-12:45).
        val cleanup = it.pixelbox.cmwatch.rules.MasterService.cleanup(s, canExit, now)?.takeIf { !compact }
        val cleanupText: @Composable (it.pixelbox.cmwatch.rules.MasterService.Cleanup) -> androidx.compose.ui.text.AnnotatedString = { c ->
            val detail = when {
                s.attached -> null
                c.kind == it.pixelbox.cmwatch.rules.MasterService.Cleanup.Kind.DUPLICATE -> stringResource(R.string.cleanup_duplicate, c.of.orEmpty())
                else -> s.outcome?.at?.let { stringResource(R.string.cleanup_finished_at, clockHm(it)) } ?: stringResource(R.string.cleanup_finished)
            }
            val openWord = stringResource(R.string.cleanup_open)
            if (detail == null) androidx.compose.ui.text.AnnotatedString(stringResource(R.string.cleanup_attached))
            else androidx.compose.ui.text.buildAnnotatedString {
                withStyle(androidx.compose.ui.text.SpanStyle(color = Cm.idle, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)) { append("● $openWord") }
                append(" · $detail")
            }
        }
        val closeKey: @Composable () -> Unit = {
            Surface(onClick = { closeAsk = true }, shape = CircleShape, color = Cm.surfaceHigh, contentColor = Cm.text, modifier = Modifier.heightIn(min = 44.dp)) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.PowerSettingsNew, null, tint = Cm.briefAlertRing, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.cleanup_close_short), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        val dupKey: @Composable () -> Unit = {
            Surface(onClick = { dupAsk = true }, shape = CircleShape, color = Cm.surfaceHigh, contentColor = Cm.text, modifier = Modifier.heightIn(min = 44.dp).testTag("chiudi-doppione")) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.PowerSettingsNew, null, tint = Cm.briefAlertRing, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.dup_close), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        // La conferma del Chiudi, gli stati del Chiudi (in corso, rifiutato, armato) e la conferma dal menu: si vedono sempre.
        val closeStates: @Composable () -> Unit = {
            if (dupOn && dupAsk) CloseDupAsk(s.name, s.duplicateOf.orEmpty(), onCancel = { dupAsk = false }, onClose = { dupAsk = false; closeDup!!(s.name) })
            if (cleanup != null) {
                // Su una riga sua (Franz 27/10 13:23): accanto, col nome lungo, lasciava allo stato due-tre lettere per riga.
                if (closing) ClosingChip(s.name)
                // app-chiudi-scheda-20-11: la stessa domanda e gli stessi tasti della carta della pagina (CloseCard.kt).
                if (cleanup.canClose && closeAsk) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CloseAskBody(s, closeSave, onKeep = { closeAsk = false }, onClose = { save -> closeAsk = false; onClose(save) }, inCard = true)
                }
            }
            if (closing && it.pixelbox.cmwatch.rules.MasterService.cleanup(s, canExit, now) == null) ClosingChip(s.name)
            // Il Chiudi dà sempre un esito (Franz, 04/11): rifiutata, la card dice perché finché non tocchi «Va bene».
            refused?.let { why -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { CloseRefusedBody(s.name, why, onArm, onRefusedSeen, inCard = true) } }
            // Contratto 1.120: armata dal relay, la card lo dice finché non si chiude.
            if (!closing && !armed) s.closing?.let { c -> ArmedChip(c.mode) }
        }

        if (!open) {
            askedBlock()
            approvalsBlock()
            servicesBlock()
            okDoneBlock()
            questionBlock()
            stepsBlock(null)
            if (dupOn) {
                if (!dupAsk) V3Split(Modifier.fillMaxWidth(), gap = 10.dp, text = { Text(stringResource(R.string.cleanup_duplicate, s.duplicateOf.orEmpty()), style = MaterialTheme.typography.bodySmall, color = Cm.text2) }) { dupKey() }
            } else cleanup?.let { c ->
                // Il nome sta già in testa alla scheda: il tasto dice solo «Chiudi» (Franz 30/10 19:46).
                V3Split(Modifier.fillMaxWidth(), gap = 10.dp, text = { Text(cleanupText(c), style = MaterialTheme.typography.bodySmall, color = Cm.text2) }) {
                    if (!closing && c.canClose && !closeAsk) closeKey()
                }
            }
            closeStates()
        } else {
            // La forma K (Franz 19/11 18:42): dall'alto in ordine di tempo, come la chat; il tasto pieno in fondo, sotto il pollice.
            // I KPI che stavano qui sono andati nelle pagine Utilizzo (giornata a fasce, attività per ora) e quote (token per turno,
            // parte di oggi del contesto).
            var allTurns by rememberSaveable(s.name) { mutableStateOf(false) }
            var allResults by rememberSaveable(s.name) { mutableStateOf(false) }
            // app-lavori-per-aree-27-12: col PC che ha `works` Prima e Risultati lasciano il posto ai lavori per aree; Ora dice il lavoro in
            // corso di quella vista e i prossimi due; senza, il compito del registro come prima.
            val lavori = LocalLavori.current?.takeIf { h -> h.on }
            if (lavori != null && s.worksRev != null) androidx.compose.runtime.LaunchedEffect(s.name, s.worksRev) { lavori.load(s.name, s.worksRev) }
            val lavoriPage = if (s.worksRev != null) lavori?.page(s.name) else null
            val lavoriHead = androidx.compose.runtime.remember(lavoriPage) { lavoriPage?.let { p -> it.pixelbox.cmwatch.rules.LavoriAree.head(p, 2) } }
            val results = if (lavori != null) null else androidx.compose.runtime.remember(kpiResults, allResults) { it.pixelbox.cmwatch.rules.SessionK.results(kpiResults, allResults) }
            val toEntry: (String?) -> Unit = { e -> if (e != null && onJump != null) onJump(e) else openNeck() }
            val before = if (lavori != null) null else androidx.compose.runtime.remember(kpiTurns, allTurns) { it.pixelbox.cmwatch.rules.SessionK.before(kpiTurns, allTurns) }
            val task = androidx.compose.runtime.remember(menuState?.commitments, s.name, lavoriHead?.now) {
                lavoriHead?.now?.let { w -> menuState?.commitments?.firstOrNull { c -> c.task == w.id } ?: it.pixelbox.cmwatch.contract.Commitment(task = w.id, title = w.short, session = s.name, state = "running", short = w.short) }
                    ?: it.pixelbox.cmwatch.rules.SessionK.task(menuState?.commitments, s.name)
            }
            val stepList = if (waiting) detail.steps else nextSend.map { it.text }
            val next = it.pixelbox.cmwatch.rules.SessionK.nextStep(task, if (perTe < 0) stepList else emptyList(), menuState?.commitments, s.name)
            // app-scheda-sessione-a-26-11 (proposta A approvata da Franz il 26/11): sezioni a tutta larghezza con una piccola etichetta,
            // senza binario né colonna delle etichette; le tappe della prova come barra sotto il compito che verificano; «Tocca a te» in
            // ambra col tasto; in fondo il contesto come barra sottile e Chiudi.
            val pv = s.steps?.takeIf { x -> x.items.isNotEmpty() }
            val pvHere = pv != null && task != null && pv.task == task.task
            val nowAt = detail.saidAt ?: s.outcome?.at
            KSections(Modifier.padding(top = 10.dp)) {
                before?.let { b ->
                    KSection(stringResource(R.string.k_before), "k-prima", pluralStringResource(R.plurals.k_turns_today, b.total, b.total, b.minutes.toInt())) {
                        KTurns(b, onAll = { allTurns = true }, onOpen = toEntry)
                    }
                }
                results?.let { r ->
                    KSection(stringResource(R.string.k_results), "k-risultati", stringResource(R.string.k_results_today, r.total)) {
                        KResults(r, onAll = { allResults = true }, onEntry = toEntry)
                    }
                }
                // Ora solo se ha qualcosa da dire: una sessione che aspetta senza compito ha tutto in «Tocca a te».
                val goalNow = SessionsText.goalLine(s, stringResource(R.string.goal))
                val hasNow = task != null || lavoriHead?.next?.isNotEmpty() == true || goalNow != null || detail.doing != null || (body.isNotBlank() && !waiting) || detail.said != null || pvHere
                if (!hasNow) servicesBlock()
                if (hasNow) KSection(stringResource(R.string.k_now), "k-adesso", lavoriHead?.now?.since?.let { worksSince(it, now) } ?: nowAt?.let { hhmmOf(it) }) {
                    // app-pulsanti-ci-prova-30-11 (variante B): con le tappe della prova sotto, il compito è «in verifica», in grigio.
                    task?.let { c ->
                        val testing = c.paused == null && pvHere
                        KTaskLine(c.short ?: c.task, stringResource(if (c.paused != null) R.string.k_task_paused else if (testing) R.string.k_task_testing else R.string.k_task_running), paused = c.paused != null, calm = testing)
                    }
                    val goal = SessionsText.goalLine(s, stringResource(R.string.goal))
                    // app-play-lettura-ovunque-27-11: obiettivo, cosa sta facendo, il testo e l'ultimo messaggio, ognuno col ▶ oltre una riga.
                    if (task == null) goal?.let { g -> KTaskLine(g) } else goal?.let { g -> LongText(g, Modifier.padding(top = 2.dp), style = V3.Small, maxLines = 2) }
                    lavoriHead?.next?.takeIf { l -> l.isNotEmpty() }?.let { l -> WorksThen(l, Modifier.padding(top = 6.dp)) }
                    detail.doing?.let { d -> LongText(d, Modifier.padding(top = 6.dp).testTag("scheda-sta-facendo"), style = V3.Meter.copy(color = V3.Tx2)) }
                    if (body.isNotBlank() && !waiting) Box(Modifier.padding(top = 6.dp)) { bodyText(true) }
                    detail.said?.let { said ->
                        LongText(it.pixelbox.cmwatch.rules.Markdown.parse(said).text.trim(), Modifier.padding(top = 6.dp).testTag("scheda-ultimo-messaggio"), style = V3.Body.copy(color = V3.Tx2))
                    }
                    if (pv != null && pvHere) KStepBar(pv)
                    // Oltre la soglia il consiglio del contesto, col suo tasto tonale (i suggerimenti della sessione).
                    servicesBlock()
                }
                if (pv != null && !pvHere) KSection(stringResource(R.string.k_verify), "k-verifica") {
                    KTaskLine(menuState?.commitments?.firstOrNull { c -> c.task == pv.task }?.short ?: pv.task)
                    KStepBar(pv)
                }
                if (lavori != null && s.worksRev != null) LavoriBrevi(lavoriPage, lavori.failed(s.name), now, idle = !it.pixelbox.cmwatch.rules.Insieme.going(it.pixelbox.cmwatch.rules.Insieme.sessione(s, now))) { a -> lavori.open(s.name, a) }
                val waitsHere = waiting || r.approvals.isNotEmpty() || works.isNotEmpty() || okStep0 != null
                if (next != null || waitsHere || (perTe < 0 && (stepList.size > 1 || nextCards.isNotEmpty()))) KSection(stringResource(R.string.k_your_turn), "k-prossimo", you = true) {
                    next?.let { n -> LongText(n, style = V3.Body) }
                    stepsBlock(next?.trim())
                    if (open && perTe < 0 && sessionTodo != null && todo != null && (todo.first > 0 || todo.second > 0)) Box(Modifier.padding(top = 4.dp)) {
                        androidx.compose.runtime.CompositionLocalProvider(LocalSubCard provides true) { sessionTodo(s.name) }
                    }
                    if (waitsHere) Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (waiting && body.isNotBlank()) bodyText(true)
                        askedBlock()
                        approvalsBlock()
                        okDoneBlock()
                        questionBlock()
                    }
                }
                // In fondo il contesto come barra sottile e Chiudi.
                Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
                Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.context?.let { pct ->
                            val bar = when (it.pixelbox.cmwatch.rules.SessionMeters.contextTone(pct)) {
                                it.pixelbox.cmwatch.rules.BriefCards.Tone.ALERT -> V3.Red
                                it.pixelbox.cmwatch.rules.BriefCards.Tone.WARN -> V3.Wait
                                else -> V3.Busy
                            }
                            Text("${stringResource(R.string.k_context)} $pct%", style = V3.Meter.copy(color = V3.Tx2))
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(V3.S3).testTag("kpi-5")) {
                                Box(Modifier.riempita(it.pixelbox.cmwatch.rules.SessionMeters.contextFraction(pct) ?: 0f).height(4.dp).background(bar))
                            }
                        }
                    }
                    if (dupOn) { if (!dupAsk) dupKey() } else cleanup?.let { c -> if (!closing && c.canClose && !closeAsk) closeKey() }
                }
                closeStates()
            }
        }
        if (menu) {
            // Un menu solo, lo stesso della chat e della plancia (app-menu-sessione-03-11): le voci da SessionMenu.
            val st0 = menuState ?: it.pixelbox.cmwatch.contract.State(v = 1, ts = 0, host = "", sessions = listOf(s))
            val items = it.pixelbox.cmwatch.rules.SessionMenu.entries(s, st0, mine, canExit = canExit)
            // app-tieni-premuto-28-11 (Franz 28/11 16:22): il tasto rosso da tenere premuto salva e chiude dove si può, al posto della
            // conferma nella card; «Chiudi senza salvare» resta una voce, e parte dopo i 5 s dell'Annulla (onClose senza salvare).
            val acts = SessionMenuActions(
                prove = onMine?.let { m -> { m(it.pixelbox.cmwatch.rules.SessionMenu.Kind.PROVE) } },
                decidi = onMine?.let { m -> { m(it.pixelbox.cmwatch.rules.SessionMenu.Kind.DECIDI) } },
                guarda = onMine?.let { m -> { m(it.pixelbox.cmwatch.rules.SessionMenu.Kind.GUARDA) } },
                seguiti = onMine?.let { m -> { m(it.pixelbox.cmwatch.rules.SessionMenu.Kind.SEGUITI) } },
                follow = onFollow, askMaster = onAskMaster, openInClaude = onOpenInClaude, restartClean = onRestartClean,
                exit = { onClose(closeSave) },
                exitNoSave = if (closeSave) ({ onClose(false) }) else null,
            )
            MenuPanel(onDismiss = { menu = false }, entries = sessionMenuEntries(s, items, acts), bottom = { close -> SessionMenuHolds(s, items, acts, close) }) {
                SessionBadge(s, 20.dp)
                Text(
                    s.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = Cm.text,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.weight(1f),
                )
            }
        }
    }
    }
    }
    if (waiting) androidx.compose.animation.AnimatedVisibility(!wGone, enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(), exit = leaveExit(offAnim)) { Column { cardBody() } }
    else cardBody()
}

/** «12'», «3 h», «2 g»: corto come in una diretta. */
@Composable
private fun railSpan(from: Long, now: Long): String {
    val sp = it.pixelbox.cmwatch.rules.Rail.span(from, now)
    return when (sp.unit) {
        it.pixelbox.cmwatch.rules.Rail.Unit.MIN -> stringResource(R.string.rail_min, sp.n)
        it.pixelbox.cmwatch.rules.Rail.Unit.H -> stringResource(R.string.rail_h, sp.n)
        it.pixelbox.cmwatch.rules.Rail.Unit.D -> stringResource(R.string.rail_d, sp.n)
    }
}

/** «Chiuse · N»: una riga sola, anche con molte sessioni chiuse; apre l'elenco con «Riapri». */

/** Il titolo della parte sotto le sessioni: più forte delle etichette dei gruppi, con il filo e una riga che spiega. */
@Composable
private fun OutsideHeader() {
    Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 18.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.outside_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = Cm.text)
            Box(Modifier.weight(1f).height(1.dp).background(Cm.line))
        }
        Text(stringResource(R.string.outside_sub), style = MaterialTheme.typography.bodySmall, color = Cm.stale)
    }
}

/**
 * L'etichetta di una categoria: icona, nome e conteggio in maiuscoletto, neutri (le etichette colorate sono gli stati delle
 * sessioni, sopra); solo «Da sistemare» nel colore dell'attesa.
 */
@Composable
private fun CategoryHeader(g: OutsideSessions.Group) {
    val (icon, label) = when (g.category) {
        OutsideSessions.Category.FIX -> Icons.Rounded.WarningAmber to R.string.cat_fix
        OutsideSessions.Category.SCHEDULED -> Icons.Rounded.Schedule to R.string.cat_scheduled
        OutsideSessions.Category.RESUME -> Icons.Rounded.Replay to R.string.cat_resume
        OutsideSessions.Category.NIGHT -> Icons.Rounded.Bedtime to R.string.cat_night
        OutsideSessions.Category.CLOSED -> Icons.Rounded.Inventory2 to R.string.cat_closed
    }
    val tone = if (g.category == OutsideSessions.Category.FIX) Cm.waiting else Cm.text2
    val name = stringResource(label)
    val text = if (g.category == OutsideSessions.Category.NIGHT) name else stringResource(R.string.cat_count, name, g.count)
    Row(Modifier.padding(start = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = tone, modifier = Modifier.size(16.dp))
        Text(text.uppercase(), style = MonoSmall.copy(color = tone))
        if (g.category == OutsideSessions.Category.RESUME) Text(stringResource(R.string.cat_resume_note), style = MaterialTheme.typography.labelSmall, color = Cm.stale)
    }
}

/** Grammatica unica (Franz 24/10 00:01): ogni voce di Altro è una scheda della famiglia, col glifo della categoria. */
@Composable
private fun OutsideCard(
    rows: List<MasterHome.Row>, onAction: (MasterHome.Row) -> Unit,
    tonight: it.pixelbox.cmwatch.rules.TonightCard.Model? = null, lastNight: it.pixelbox.cmwatch.rules.NightPage.Page? = null, onNight: () -> Unit = {},
    category: OutsideSessions.Category = OutsideSessions.Category.FIX,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            if (row.kind == MasterHome.Kind.NIGHT && tonight != null) TonightBlock(row, tonight, lastNight, onAction, onNight) else OutsideRow(row, category, onAction)
        }
    }
}

private fun categoryIcon(c: OutsideSessions.Category): androidx.compose.ui.graphics.vector.ImageVector = when (c) {
    OutsideSessions.Category.FIX -> Icons.Rounded.WarningAmber
    OutsideSessions.Category.SCHEDULED -> Icons.Rounded.Schedule
    OutsideSessions.Category.RESUME -> Icons.Rounded.Replay
    OutsideSessions.Category.NIGHT -> Icons.Rounded.Bedtime
    OutsideSessions.Category.CLOSED -> Icons.Rounded.Inventory2
}

private fun categoryLabel(c: OutsideSessions.Category): Int = when (c) {
    OutsideSessions.Category.FIX -> R.string.cat_fix
    OutsideSessions.Category.SCHEDULED -> R.string.cat_scheduled
    OutsideSessions.Category.RESUME -> R.string.cat_resume
    OutsideSessions.Category.NIGHT -> R.string.cat_night
    OutsideSessions.Category.CLOSED -> R.string.cat_closed
}

/**
 * La scheda Stanotte (mockup approvato da Franz l'08/10 alle 20:43), nella grammatica unica (24/10): luna, «Stanotte», «in corso ·
 * in coda» in mono, quanti lavori, poi un lavoro per riga con il progetto e le prime due righe di cosa deve fare; l'ultima notte
 * e il rapporto; in fondo «Aggiungi» tonale.
 */
@Composable
private fun TonightBlock(
    row: MasterHome.Row, m: it.pixelbox.cmwatch.rules.TonightCard.Model, last: it.pixelbox.cmwatch.rules.NightPage.Page?,
    onAction: (MasterHome.Row) -> Unit, onNight: () -> Unit,
) {
    val line = @Composable { Box(Modifier.fillMaxWidth().height(1.dp).background(Cm.line)) }
    Column(familyCard(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FamilyTop(Icons.Rounded.Bedtime, stringResource(R.string.cat_night), stringResource(R.string.tonight_meta, m.running, m.queued), chevron = false)
        Text(
            if (m.items.isEmpty()) stringResource(R.string.fy_night_empty_short) else pluralStringResource(R.plurals.tonight_title, m.items.size, m.items.size),
            style = MaterialTheme.typography.bodyMedium, color = Cm.text2,
        )
        m.items.forEachIndexed { i, it ->
            line()
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val running = it.runningMin != null
                Box(Modifier.size(24.dp).clip(CircleShape).background(if (running) Cm.busy else Cm.surface), contentAlignment = Alignment.Center) {
                    if (running) Icon(Icons.Rounded.PlayArrow, null, tint = Cm.bg, modifier = Modifier.size(16.dp))
                    else Text((i + 1).toString(), style = MaterialTheme.typography.labelMedium, color = Cm.text2)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(it.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = Cm.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
                    Text(it.prompt, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
                }
                Text(
                    if (running) stringResource(R.string.tonight_running, it.runningMin ?: 0) else stringResource(R.string.tonight_queued),
                    style = MonoSmall.copy(color = if (running) Cm.busy else Cm.text2),
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (running) Cm.busy.copy(alpha = 0.14f) else Cm.surface).padding(horizontal = 7.dp, vertical = 4.dp),
                )
            }
        }
        last?.let { p ->
            line()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(DayArticle.elide(stringResource(R.string.tonight_last, p.dayBefore.dayOfMonth, p.day.dayOfMonth)), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
                if (p.counts.done > 0) MarkedText(StateIcons.done, pluralStringResource(R.plurals.night_c_done, p.counts.done, p.counts.done), Cm.briefGood, MaterialTheme.typography.bodyMedium)
                if (p.counts.stopped > 0) MarkedText(StateIcons.stopped, pluralStringResource(R.plurals.night_c_stopped, p.counts.stopped, p.counts.stopped), Cm.gone, MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                Text(stringResource(R.string.tonight_report), style = MaterialTheme.typography.labelLarge, color = Cm.actionIcon, modifier = Modifier.clip(RoundedCornerShape(8.dp)).handCursor().clickable(onClick = onNight).padding(6.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                if (m.items.isEmpty()) stringResource(R.string.tonight_empty_sub) else stringResource(R.string.tonight_sub, m.running, m.queued),
                style = MonoSmall.copy(color = Cm.text2), maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f),
            )
            MiniButton(stringResource(R.string.fy_btn_add), filled = false) { onAction(row) }
        }
    }
}

/** Titolo, dettaglio e tasto di una riga di servizio, per la scheda di Altro e per la riga nella scheda della sessione. */
@Composable
private fun serviceText(row: MasterHome.Row): Triple<String, String?, Int> {
    val n = row.number ?: 0
    return when (row.kind) {
        MasterHome.Kind.CONTEXT -> Triple(stringResource(R.string.fy_context, row.title, n), stringResource(R.string.fy_context_detail), R.string.fy_btn_handoff)
        MasterHome.Kind.SCHEDULED -> Triple(
            androidx.compose.ui.res.pluralStringResource(R.plurals.fy_scheduled, n.coerceAtLeast(1), n.coerceAtLeast(1)),
            row.at?.let { stringResource(R.string.fy_scheduled_detail, OUT_HM.format(java.time.Instant.ofEpochSecond(it).atZone(java.time.ZoneId.systemDefault()))) },
            R.string.fy_btn_see,
        )
        // Il nome del progetto basta: «prossimo passo» lo dice già l'etichetta della categoria.
        MasterHome.Kind.NEXT_STEP -> Triple(row.title, row.detail, R.string.fy_btn_start)
        MasterHome.Kind.NIGHT_REPORT -> Triple(row.title, row.detail?.lineSequence()?.firstOrNull { it.isNotBlank() }, R.string.fy_btn_listen)
        MasterHome.Kind.NIGHT -> Triple(
            if (n > 0) stringResource(R.string.fy_night_queued, n) else stringResource(R.string.fy_night_empty_short),
            stringResource(R.string.fy_night_detail), R.string.fy_btn_add,
        )
        MasterHome.Kind.QUESTION, MasterHome.Kind.FINISHED -> Triple(row.title, row.detail, R.string.fy_btn_see)
    }
}

@Composable
private fun OutsideRow(row: MasterHome.Row, category: OutsideSessions.Category, onAction: (MasterHome.Row) -> Unit) {
    val n = row.number ?: 0
    val (title, detail, action) = serviceText(row)
    // Grammatica unica (24/10): il contesto di una sessione ha il suo nome in testa e «ctx N%» in mono; gli altri il titolo.
    val context = row.kind == MasterHome.Kind.CONTEXT
    val meta = when (row.kind) {
        MasterHome.Kind.CONTEXT -> stringResource(R.string.ctx_short, n)
        MasterHome.Kind.SCHEDULED -> row.at?.let { OUT_HM.format(java.time.Instant.ofEpochSecond(it).atZone(java.time.ZoneId.systemDefault())) }
        else -> null
    }
    val body = if (context) listOfNotNull(title, detail).joinToString(". ") else detail
    Column(familyCard(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FamilyTop(categoryIcon(category), if (context) row.title else title, meta, chevron = false)
        body?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = 2, overflow = TextOverflow.Clip) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(categoryLabel(category)), style = MonoSmall.copy(color = Cm.text2), maxLines = 1, modifier = Modifier.weight(1f))
            // app-play-lettura-ovunque-27-11: «Ascolta» del resoconto della notte è il ▶ della lettura; il tocco resta quello della
            // riga, che legge il resoconto e lo segna letto.
            if (row.kind == MasterHome.Kind.NIGHT_REPORT) ReadButton(row.detail.orEmpty()) { onAction(row) }
            else MiniButton(stringResource(action), filled = false) { onAction(row) }
        }
    }
}

private val OUT_HM = java.time.format.DateTimeFormatter.ofPattern("HH:mm")

/** Le sessioni chiuse in una riga: i primi tre nomi e quante altre; il tocco apre l'elenco. */
/** La card della sessione appena chiusa: stessa chiave di volo della sua pagina, bordo d'accento finché resta. */
@Composable
private fun JustClosedCard(s: it.pixelbox.cmwatch.contract.Session, line: String) {
    Row(
        Modifier.fly("card-${s.id}").fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cm.surface)
            .border(1.5.dp, Cm.actionIcon.copy(alpha = 0.7f), RoundedCornerShape(14.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SessionBadge(s, 22.dp)
        Column(Modifier.weight(1f)) {
            Text(s.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = Cm.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
            Text(line, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
        }
    }
}

@Composable
private fun ClosedCard(closed: List<Session>, onClick: () -> Unit) {
    val names = closed.take(3).joinToString(", ") { it.name } + if (closed.size > 3) " " + stringResource(R.string.closed_more, closed.size - 3) else ""
    val description = pluralStringResource(R.plurals.summary_closed, closed.size, closed.size)
    Column(familyCard(onClick).semantics { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FamilyTop(Icons.Rounded.Inventory2, stringResource(R.string.cat_closed), closed.size.toString(), chevron = true)
        Text(names, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = 2, overflow = TextOverflow.Clip)
    }
}

/** Un Prossimo come tasto; con `blocking` (contratto 1.38, variante 2) il filo ambra e il lucchetto aperto. */
@Composable
internal fun StepChip(text: String, blocking: Boolean, sent: Boolean = false, onClick: () -> Unit) {
    val label = stringResource(R.string.step_sent, text)
    Surface(
        onClick = onClick, enabled = !sent, shape = CircleShape,
        color = if (sent) Cm.idle.copy(alpha = 0.14f) else Cm.primary.copy(alpha = 0.12f), contentColor = if (sent) Cm.text2 else Cm.text,
        border = if (blocking && !sent) androidx.compose.foundation.BorderStroke(1.5.dp, Cm.waiting.copy(alpha = 0.65f)) else null,
        modifier = if (sent) Modifier.semantics { contentDescription = label } else Modifier,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (sent) Icon(Icons.Rounded.Check, null, tint = Cm.idle, modifier = Modifier.size(16.dp))
            else if (blocking) Icon(Icons.Rounded.LockOpen, null, tint = Cm.waiting, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Un'etichetta piccola nel colore dato, «DOPPIONE» o «PRODUZIONE». */
@Composable
internal fun Tag(text: String, tone: Color) = Text(
    text.uppercase(), style = MonoSmall.copy(color = tone, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
    modifier = Modifier.clip(CircleShape).background(tone.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 3.dp),
)

/** Contratto 1.37: un compito che aspetta l'ok — cosa esce, dove, da quanto — con «Approva» e la conferma. */
@Composable
internal fun ApprovalCard(a: it.pixelbox.cmwatch.contract.Approval, now: Long, onApprove: (String, String, String?) -> Unit) {
    var ask by rememberSaveable(a.task) { mutableStateOf(false) }
    var choice by rememberSaveable(a.task) { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cm.surfaceLow).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Verified, null, tint = Cm.advice, modifier = Modifier.size(24.dp))
            Text(a.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = Cm.text, modifier = Modifier.weight(1f))
            if (a.deploy) Tag(stringResource(R.string.approval_prod), Cm.prod)
        }
        listOfNotNull(
            a.what?.let { stringResource(R.string.approval_what) to it },
            a.where?.let { stringResource(R.string.approval_where) to it },
            stringResource(R.string.approval_asked) to it.pixelbox.cmwatch.contract.Durations.since(a.requestedAt, now),
        ).forEach { (k, v) ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(k, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, modifier = Modifier.width(64.dp))
                Text(v, style = MaterialTheme.typography.bodyMedium, color = Cm.text)
            }
        }
        OkInfo(a)
        androidx.compose.material3.Button(
            onClick = { ask = true }, modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary),
        ) { Text(stringResource(R.string.approve)) }
    }
    if (ask) ApproveDialog(a, choice, onConfirm = { n -> ask = false; onApprove(a.task, n, choice) }, onDismiss = { ask = false })
}

/**
 * Una riga che sfuma al bordo destro invece di finire con «…» (regole di larghezza, Franz 12/09): la scheda chiusa delle sessioni
 * compatte (app-sessioni-compatte-06-11). Una maschera sul bordo, come homeFadeEnd in verticale.
 */
internal fun Modifier.fadeEnd(): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val w = size.width * 0.18f
        drawRect(
            androidx.compose.ui.graphics.Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = size.width - w, endX = size.width),
            topLeft = androidx.compose.ui.geometry.Offset(size.width - w, 0f), size = androidx.compose.ui.geometry.Size(w, size.height),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
    }

/** Il chip di una richiesta nella riga chiusa (app-sessioni-compatte-06-11): ambra per Decidi, tenue per Verifica. */
@Composable
private fun TodoChip(text: String, wait: Boolean) {
    val c = if (wait) V3.Wait else V3.Tx2
    Text(text, style = V3.Small.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c), maxLines = 1, softWrap = false,
        modifier = Modifier.clip(CircleShape).background(V3.S1).border(1.dp, if (wait) V3.Wait.copy(alpha = 0.5f) else V3.Line, CircleShape).padding(horizontal = 10.dp, vertical = 2.dp))
}

/** «Superata» su una carta di scelta (app-scelte-chiudibili-06-11): chi la fornisce chiude la carta; null = niente tasto. */
internal val LocalApprovalClose = androidx.compose.runtime.staticCompositionLocalOf<((String) -> Unit)?> { null }

/**
 * Un ok del registro dentro la card della sessione che lo chiede: il titolo e «Approva», o un tasto per opzione. La conferma sta
 * nella carta, senza finestra (app-scelte-chiudibili-06-11, Franz 06/11 15:06): sul telefono il tocco su A, B o C non arrivava al
 * relay, e la finestra era il passaggio che poteva fermarlo. «Superata» la chiude sempre.
 */
@Composable
private fun ApprovalLine(a: it.pixelbox.cmwatch.contract.Approval, onApprove: (String, String, String?) -> Unit) {
    // Una scelta con la sua richiesta è la sua scheda compatta, con le immagini delle opzioni (app-scheda-scelta-12-11).
    choiceCardOf(a)?.let { w -> SceltaCompatte(listOf(w), flat = true); return }
    var ask by rememberSaveable(a.task) { mutableStateOf(false) }
    var choice by rememberSaveable(a.task) { mutableStateOf<String?>(null) }
    val close = LocalApprovalClose.current
    // Franz 24/10 09:22: con le opzioni il titolo intero sopra e i tasti sotto, che vanno a capo fra loro.
    val withOptions = it.pixelbox.cmwatch.rules.Approvals.choices(a).isNotEmpty()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Verified, null, tint = Cm.advice, modifier = Modifier.size(18.dp))
            V3Split(Modifier.weight(1f), gap = 10.dp, text = { Text(a.title, style = MaterialTheme.typography.bodySmall, color = Cm.text) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (a.deploy) Tag(stringResource(R.string.approval_prod), Cm.prod)
                    if (!withOptions) OkButtons(a, filled = true) { o -> choice = o; ask = true }
                }
            }
        }
        if (withOptions) Box(Modifier.padding(start = 28.dp)) { OkButtons(a, filled = true) { o -> choice = o; ask = true } }
        if (ask) {
            // La conferma sul posto: cosa si manda, poi Conferma o Annulla.
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(Modifier.padding(start = 28.dp).testTag("carta-conferma"), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Text(choice?.let { stringResource(R.string.choose_short, it) } ?: stringResource(R.string.approve_short), style = MaterialTheme.typography.bodyMedium, color = Cm.text)
                MiniButton(stringResource(R.string.approval_confirm), filled = true) { ask = false; onApprove(a.task, "", choice) }
                MiniButton(stringResource(R.string.cancel), filled = false) { ask = false; choice = null }
            }
        }
        Box(Modifier.padding(start = 28.dp)) { OkInfo(a) }
        if (close != null && !ask) Text(
            stringResource(R.string.approval_superseded), style = MaterialTheme.typography.labelLarge, color = Cm.text2,
            modifier = Modifier.padding(start = 28.dp).clip(RoundedCornerShape(8.dp)).handCursor().clickable { close(a.task) }.padding(horizontal = 6.dp, vertical = 8.dp).testTag("carta-superata"),
        )
    }
}

/** Strada B: un lavoro nella scheda della sua sessione: glifo nel colore del gruppo, titolo breve, «da te · chiede alle HH:MM» o «può partire», e il tasto. */
@Composable
private fun WorkLine(w: Lavori.ForYou, onDone: () -> Unit, onStart: () -> Unit) {
    val outside = w.kind == Lavori.Kind.OUTSIDE
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        WorkGlyph(w.kind, if (outside) Cm.briefWarn else Cm.briefRing)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(Lavori.shortTitle(w.title, w.commitment?.short ?: w.agenda?.short), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = Cm.text, maxLines = 1, overflow = TextOverflow.Clip)
            val sub = if (outside) (w.at?.let { stringResource(R.string.lavori_you_at, hhmmOf(it)) } ?: stringResource(R.string.lavori_you)) else stringResource(R.string.lavori_can_start)
            Text(sub, style = MonoSmall.copy(color = Cm.text2), maxLines = 1, overflow = TextOverflow.Clip)
        }
        // Franz 02/11 15:38 (app-feedback-azioni-02-11): Fatto e Avvia si accendono al tocco e restano accesi finché la riga cambia;
        // il Fatto di una voce d'agenda apre il suo editor, che è già il segno, e non si accende.
        var tapped by remember(w.title, w.at, w.kind) { mutableStateOf(false) }
        val view = androidx.compose.ui.platform.LocalView.current
        val tap = { send: () -> Unit -> if (!tapped) { if (!(outside && w.agenda != null)) { tapped = true; view.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM) }; send() } }
        if (outside) MiniButton(stringResource(R.string.agenda_done), filled = true, confirmed = tapped) { tap(onDone) }
        else MiniButton(stringResource(R.string.lavori_start), filled = false, confirmed = tapped) { tap(onStart) }
    }
}

/** Contratto 1.81 (Franz 23/10 23:08): un tasto per opzione quando l'ok chiede una scelta (`Approvals.choices`), altrimenti «Approva». */
@Composable
private fun OkButtons(a: it.pixelbox.cmwatch.contract.Approval, filled: Boolean, onPick: (choice: String?) -> Unit) {
    val opts = it.pixelbox.cmwatch.rules.Approvals.choices(a)
    if (opts.isEmpty()) MiniButton(stringResource(R.string.approve), filled = filled) { onPick(null) }
    else {
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { opts.forEach { o -> MiniButton(o, filled = false) { onPick(o) } } }
    }
}

/** Il tasto piccolo delle righe (come l'Approva della scheda): l'azione principale col velo e il bordo ambra (tasti B,
 * app-sessioni-compatte-06-11; prima bianca), tonale per l'agenda. */
@Composable
private fun MiniButton(text: String, filled: Boolean, confirmed: Boolean = false, onClick: () -> Unit) {
    val press = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    // `confirmed` (voce 11, app-feedback-azioni-02-11): il tasto toccato diventa la conferma, verde con la spunta.
    // D3 (app-motion-loops-04-11): confermato, verde scuro col bordo, l'etichetta sparisce e la spunta si disegna.
    val bg by androidx.compose.animation.animateColorAsState(if (confirmed) CheckFill else if (filled) V3.Wait.copy(alpha = 0.14f) else Cm.surfaceHigh, androidx.compose.animation.core.tween(it.pixelbox.cmwatch.rules.Leave.CHECK_LABEL_MS), label = "mini-bg")
    Surface(onClick = { if (!confirmed) onClick() }, interactionSource = press, modifier = Modifier.pressScale(press), shape = pressShape(press), color = bg, contentColor = if (confirmed) V3.Tx else if (filled) V3.Wait else Cm.text, border = if (confirmed) androidx.compose.foundation.BorderStroke(1.dp, CheckLine) else if (filled) androidx.compose.foundation.BorderStroke(1.dp, V3.Wait.copy(alpha = 0.6f)) else null) {
        Box(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) { CheckLabel(confirmed) { Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false) } }
    }
}



/** Franz 24/10 00:44: ogni voce di Lavori è una scheda della famiglia (badge, titolo breve, meta in mono, chevron); aperta mostra i dettagli (`Lavori.details`). */
@Composable
private fun WorkCard(
    r: Lavori.ForYou, open: Boolean, onToggle: () -> Unit, onApprove: (String, String, String?) -> Unit, onDoneForPerson: (it.pixelbox.cmwatch.contract.Commitment) -> Unit,
    onAgendaEdit: (RecapAgenda.Edit) -> Unit, onStart: (it.pixelbox.cmwatch.rules.RecapActions.Action) -> Unit,
) {
    var ask by rememberSaveable(r.title) { mutableStateOf(false) }
    var choice by rememberSaveable(r.title) { mutableStateOf<String?>(null) }
    val a = r.approval; val ag = r.agenda; val cm = r.commitment; val who = r.who?.takeIf { it.isNotBlank() }; val at = r.at
    // Franz 24/10 09:22: per un ok «chi chiede» sta nella riga in fondo; in testa resta corto e non schiaccia il titolo.
    val meta = ag?.scope?.takeIf { it.isNotBlank() } ?: cm?.session
    val sub = when (r.kind) {
        Lavori.Kind.OK -> when {
            who != null && at != null -> stringResource(R.string.lavori_asks, who, hhmmOf(at))
            who != null -> stringResource(R.string.lavori_asks_who, who)
            else -> stringResource(R.string.lavori_waits_ok)
        }
        Lavori.Kind.OUTSIDE -> if (cm != null) who?.let { stringResource(R.string.lavori_unblocks, it) } else who
        Lavori.Kind.CLAUDE -> who
    }
    // Voce 11: dopo l'ok il tasto scelto diventa la conferma. Se la card resta (il PC non risponde) i tasti tornano.
    var sent by rememberSaveable(r.title) { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(sent) { if (sent != null) { kotlinx.coroutines.delay(8_000); sent = null } }
    val off = animationsOff()
    Column(familyCard().then(if (off) Modifier else Modifier.animateContentSize(CmMotion.bounceSize)), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Una scelta con la sua richiesta è la sua scheda compatta, con le immagini delle opzioni (app-scheda-scelta-12-11).
        choiceCardOf(a)?.let { w -> SceltaCompatte(listOf(w), flat = true); return@Column }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WorkBadge(r.kind, ag?.let { RecapAgenda.mark(it.scope) } ?: RecapAgenda.Mark.NONE)
            Text(Lavori.shortTitle(r.title, ag?.short ?: cm?.short), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
            meta?.let { Text(it, style = MonoSmall, color = Cm.text2, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.widthIn(max = 120.dp)) }
            IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
                Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, stringResource(if (open) R.string.steps_close else R.string.steps_open), tint = Cm.text2)
            }
        }
        // Franz 24/10 09:22: per una scelta la domanda intera, sempre.
        val asksChoice = a?.let { x -> it.pixelbox.cmwatch.rules.Approvals.choices(x).isNotEmpty() } == true
        Text(r.title, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = if (open || asksChoice) Int.MAX_VALUE else 2, overflow = TextOverflow.Clip)
        if (open) Lavori.details(r).forEach { d ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(detailLabel(d.kind)), style = MaterialTheme.typography.bodySmall, color = Cm.text2)
                Text(if (d.kind == Lavori.Detail.ASKED_AT) hhmmOf(d.value.toLong()) else d.value, style = MaterialTheme.typography.bodySmall, color = Cm.text)
            }
        }
        val opts = a?.let { x -> it.pixelbox.cmwatch.rules.Approvals.choices(x) }.orEmpty()
        androidx.compose.animation.Crossfade(sent, Modifier.fillMaxWidth(), if (off) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(150), label = "ok") { done ->
        if (done != null) OkSent(done)
        else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (opts.isNotEmpty()) {
            // Franz 24/10 09:22: con le opzioni, chi chiede su una riga sua e i tasti interi sotto, che vanno a capo fra loro.
            sub?.let { Text(it, style = MonoSmall.copy(color = Cm.text2), maxLines = 1, overflow = TextOverflow.Clip) }
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                opts.forEach { o -> MiniButton(o, filled = false) { choice = o; ask = true } }
            }
        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(sub.orEmpty(), style = MonoSmall.copy(color = Cm.text2), maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
            when (r.kind) {
                Lavori.Kind.OK -> if (a != null) OkButtons(a, filled = true) { o -> choice = o; ask = true }
                Lavori.Kind.OUTSIDE -> MiniButton(stringResource(R.string.agenda_done), filled = false) { ag?.let { row -> onAgendaEdit(RecapAgenda.Edit(RecapAgenda.Item.DONE, row)) }; cm?.let(onDoneForPerson) }
                Lavori.Kind.CLAUDE -> MiniButton(stringResource(R.string.lavori_start), filled = false) { ag?.let { row -> onStart(RecapAgenda.doIt(row)) } }
            }
        }
        }
        }
    }
    val okWord = choice ?: stringResource(R.string.approve)
    if (ask && a != null) ApproveDialog(a, choice, onConfirm = { n -> ask = false; sent = okWord; onApprove(a.task, n, choice) }, onDismiss = { ask = false })
}

/** La conferma che prende il posto dei tasti: si allarga con la molla, poi la card esce quando il PC risponde. */
@Composable
private fun OkSent(text: String) {
    val off = animationsOff()
    val w = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (off) 1f else 0.45f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (!off) w.animateTo(1f, CmMotion.bounceFloat) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Row(
            Modifier.fillMaxWidth(w.value.coerceAtMost(1f)).clip(CircleShape).background(Cm.primary).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            // La spunta si disegna anche sulla conferma di un'approvazione (D3).
            DrawnCheck(size = 18.dp)
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = Cm.onPrimary, maxLines = 1, softWrap = false)
        }
    }
}

private fun detailLabel(k: Lavori.Detail): Int = when (k) {
    Lavori.Detail.WAITS -> R.string.lavori_d_waits
    Lavori.Detail.LAST_STEP -> R.string.lavori_d_last_step
    Lavori.Detail.NEXT -> R.string.lavori_d_next
    Lavori.Detail.FOLDER -> R.string.lavori_d_folder
    Lavori.Detail.EXPECTED -> R.string.lavori_d_expected
    Lavori.Detail.PAUSED -> R.string.lavori_d_paused
    Lavori.Detail.REF -> R.string.lavori_d_ref
    Lavori.Detail.DETAIL -> R.string.lavori_d_detail
    Lavori.Detail.BLOCKS -> R.string.lavori_d_blocks
    Lavori.Detail.UNTIL -> R.string.lavori_d_until
    Lavori.Detail.WHAT -> R.string.lavori_d_what
    Lavori.Detail.WHERE -> R.string.lavori_d_where
    Lavori.Detail.ASKED_AT -> R.string.lavori_d_asked_at
}

/** Franz 24/10 00:46: un suggerimento su questa sessione (il contesto alto) nella sua scheda, come gli ok: icona, titolo, dettaglio in mono, tasto tonale. */
@Composable
private fun ServiceLine(row: MasterHome.Row, onAction: () -> Unit) {
    val (title, detail, action) = serviceText(row)
    // Il testo intero e il tasto sotto, a destra (app-tasti-riscontro-20-11: nella scheda K a 80 % si leggeva «Contesto di» /
    // «Conviene un», il resto tagliato dal tasto accanto).
    Column(Modifier.fillMaxWidth().testTag("service-${row.kind.name.lowercase()}"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.WarningAmber, null, tint = Cm.briefWarn, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                // app-play-lettura-ovunque-27-11: titolo e dettaglio del suggerimento, ognuno col ▶ oltre una riga.
                LongText(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = Cm.text)
                detail?.let { LongText(it, style = MonoSmall.copy(color = Cm.text2)) }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { MiniButton(stringResource(action), filled = false, onClick = onAction) }
    }
}

/** Il riepilogo di «Sessioni»: al più due voci, senza gli zeri; il totale sta già accanto al titolo. Su una riga a 360 dp. */
@Composable
private fun sessionsLine(working: Int, finished: Int, still: Int): String = listOfNotNull(
    working.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.home_sessions_working, it, it) },
    finished.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.home_sessions_finished, it, it) },
    still.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.home_sessions_still, it, it) },
).take(2).joinToString(" · ")

/** Il riassunto a sezione chiusa (Franz 31/10 01:15): quanti esiti, quanti falliti, l'ora dell'ultimo. */
@Composable
private fun esitiLine(out: it.pixelbox.cmwatch.rules.Kpi.Outcomes): String? {
    val all = out.red + out.settledRows
    val last = all.maxOfOrNull { it.at } ?: return null
    // Il numero accanto al nome come nelle altre voci (Franz 02/11 09:41); qui a destra l'ultimo.
    val base = stringResource(R.string.home_last_at, hhmmOf(last))
    return if (out.red.isEmpty()) base else pluralStringResource(R.plurals.home_esiti_red, out.red.size, out.red.size) + " · " + base
}

/** Il testo a destra delle voci nuove (Franz 02/11 09:41): quello che il numero non dice, come le altre voci. */
@Composable
private fun newRight(key: String, st: it.pixelbox.cmwatch.contract.State?): String? {
    st ?: return null
    val bits = when (key) {
        // Verifica: le prove, poi quanti lavori consegnati aspettano di essere guardati (app-tocca-sezioni-06-11).
        // Con la lista unica, «Risultati»: l'ultimo non visto (app-per-te-solo-scelte-26-12).
        "prove" -> {
            if (st.attese != null) return newRight("da_guardare", st)
            val p = if (st.prove != null) newRight("prove_only", st) else null
            val l = st.results?.nUnseen?.takeIf { n -> n > 0 }?.let { n -> stringResource(R.string.home_verify_look, n) }
            return listOfNotNull(p, l).joinToString(" · ").ifEmpty { null }
        }
        "prove_only" -> st.prove?.let { x -> it.pixelbox.cmwatch.rules.HomeRight.prove(x) }
        // Prima raccolta sta dentro Decidi: finché non è fatta, il suo stato apre il riassunto (app-sezioni-accorpate-03-11).
        "decisioni" -> {
            val p = if (st.primaRaccolta?.status.let { x -> x != null && x != "done" }) newRight("prima_raccolta", st)?.let { s -> "${stringResource(R.string.prima_title)} $s" } else null
            val d = if (st.decisions != null) newRight("decisioni_only", st) else null
            return listOfNotNull(p, d).joinToString(" · ").ifEmpty { null }
        }
        "decisioni_only" -> st.decisions?.let { x -> it.pixelbox.cmwatch.rules.HomeRight.decisions(x) }
        "seguiti" -> st.seguiti?.let { x -> it.pixelbox.cmwatch.rules.HomeRight.seguiti(x) }
        // Da guardare, chiusa: l'ultimo consegnato, come la riga Risultati della chat.
        "da_guardare" -> return st.results?.items?.firstOrNull()?.let { r -> it.pixelbox.cmwatch.rules.Guardare.line(r).let { l -> l.version?.let { v -> stringResource(R.string.watch_title_version, l.title, v) } ?: l.title } }
        "prima_raccolta" -> return st.primaRaccolta?.let { p -> when (it.pixelbox.cmwatch.rules.PrimaRaccolta.homeStatus(p)) {
            "ask" -> stringResource(R.string.home_prima_ask); "running" -> stringResource(R.string.home_prima_running)
            "interrupted" -> stringResource(R.string.home_prima_interrupted); "done" -> stringResource(R.string.home_prima_done); else -> null
        } }
        else -> null
    } ?: return null
    return bits.map { b ->
        when (b.part) {
            it.pixelbox.cmwatch.rules.HomeRight.Part.BUILDS -> pluralStringResource(R.plurals.home_bit_builds, b.n, b.n)
            it.pixelbox.cmwatch.rules.HomeRight.Part.KO -> pluralStringResource(R.plurals.home_bit_ko, b.n, b.n)
            it.pixelbox.cmwatch.rules.HomeRight.Part.HERE -> stringResource(R.string.home_bit_here, b.n)
            it.pixelbox.cmwatch.rules.HomeRight.Part.UNBLOCKS -> stringResource(R.string.home_bit_unblocks, b.n)
            it.pixelbox.cmwatch.rules.HomeRight.Part.BEHIND -> stringResource(R.string.home_bit_behind, b.n)
            it.pixelbox.cmwatch.rules.HomeRight.Part.ELSEWHERE -> stringResource(R.string.home_bit_elsewhere, b.n)
            it.pixelbox.cmwatch.rules.HomeRight.Part.REMINDERS -> pluralStringResource(R.plurals.home_bit_reminders, b.n, b.n)
        }
    }.joinToString(" · ").ifEmpty { null }
}

/** Titolo di sezione della home: si apre e si chiude al tocco; chiusa, a destra un riassunto se c'è. */
@Composable
internal fun HomeSection(title: String, summary: String?, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().handCursor().clickable(onClick = onToggle).padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        androidx.compose.material3.Icon(
            if (open) androidx.compose.material.icons.Icons.Rounded.ExpandMore else androidx.compose.material.icons.Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            null, tint = Cm.actionIcon, modifier = Modifier.size(18.dp),
        )
        Text(title.uppercase(), style = MonoSmall.copy(color = Cm.text2, letterSpacing = 1.8.sp))
        Box(Modifier.weight(1f).height(1.dp).background(Cm.line))
        summary?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Cm.text2) }
    }
}

/** Grammatica unica (Franz 24/10 00:01): la Notte è una scheda come le altre: luna, «Stanotte», la finestra in mono, una riga di testo, i conteggi, «Apri» tonale. */
@Composable
private fun NightHomeCard(date: java.time.LocalDate, page: it.pixelbox.cmwatch.rules.NightPage.Page?, onOpen: () -> Unit) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val day = page?.day ?: date
    val before = page?.dayBefore ?: date.minusDays(1)
    val hm = remember { java.time.format.DateTimeFormatter.ofPattern("HH:mm").withZone(java.time.ZoneId.systemDefault()) }
    val title = nightTitle(before, day)
    Column(familyCard(onOpen), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FamilyTop(Icons.Rounded.Bedtime, stringResource(R.string.cat_night), page?.let { "${hm.format(java.time.Instant.ofEpochSecond(it.start))}–${hm.format(java.time.Instant.ofEpochSecond(it.end))} · ${it.cards.size}" }, chevron = true)
        if (page == null) Text(stringResource(R.string.night_loading), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
        else {
            Text(stringResource(R.string.night_card_body, title, page.cards.size), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
            val c = page.counts
            if (c.done + c.running + c.partial + c.stopped + c.asking > 0) {
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.done > 0) NightCount(StateIcons.done, pluralStringResource(R.plurals.night_c_done, c.done, c.done), Cm.briefGood)
                    if (c.running > 0) NightCount(StateIcons.running, pluralStringResource(R.plurals.night_c_running, c.running, c.running), Cm.actionIcon)
                    if (c.partial > 0) NightCount(StateIcons.partial, pluralStringResource(R.plurals.night_wc_partial, c.partial, c.partial), Cm.briefWarn)
                    if (c.stopped > 0) NightCount(StateIcons.stopped, pluralStringResource(R.plurals.night_c_stopped, c.stopped, c.stopped), Cm.goneDim)
                    if (c.asking > 0) NightCount(StateIcons.question, pluralStringResource(R.plurals.night_c_asking, c.asking, c.asking), Cm.advice)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val need = page.needs.firstOrNull()
                Text(
                    need?.let { pluralStringResource(R.plurals.home_night_needs, page.needs.size, page.needs.size, it.session, readableSlash(it.text)) } ?: stringResource(R.string.night_no_needs),
                    style = MonoSmall.copy(color = Cm.text2), maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f),
                )
                MiniButton(stringResource(R.string.home_night_open), filled = false, onClick = onOpen)
            }
        }
    }
}

/** Grammatica unica: il badge della famiglia per le schede che non sono sessioni (cerchio del colore della barra, icona bianca). */
@Composable
private fun FamilyBadge(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(Modifier.size(24.dp).clip(CircleShape).background(Cm.briefTrack), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(14.dp))
    }
}

/** La testa di una scheda della famiglia: badge, nome in grassetto, meta in mono, chevron se la scheda si apre. */
@Composable
private fun FamilyTop(icon: androidx.compose.ui.graphics.vector.ImageVector, name: String, meta: String?, chevron: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FamilyBadge(icon)
        V3Split(Modifier.weight(1f), text = { Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text) }) { meta?.let { Text(it, style = MonoSmall, color = Cm.text2, maxLines = 1) } }
        if (chevron) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Cm.text2, modifier = Modifier.size(22.dp))
    }
}

/** La scheda della famiglia: stesso fondo, raggio e margini della scheda di una sessione. */
@Composable
private fun familyCard(onClick: (() -> Unit)? = null): Modifier =
    Modifier.fillMaxWidth().clip(V3.Shape).background(V3.S1).v3Edge()
        .then(if (onClick != null) Modifier.handCursor().clickable(onClick = onClick) else Modifier)
        .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 12.dp)

@Composable
private fun NightCount(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tone: Color) = MarkedText(
    icon, text, tone, MaterialTheme.typography.labelLarge,
    modifier = Modifier.clip(CircleShape).background(Cm.surfaceHigh).padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
)


/**
 * L'aggiornamento dentro l'app (P6, approvata da Franz il 21/10 alle 23:58): in cima alla home la release nuova di GitHub
 * con «Installa» (scarica, verifica col digest, apre l'installer di Android) e «Non ora». Mentre scarica, la barra; se
 * Android vuole prima il permesso di installare app, lo dice; se non va, il perché e «Riprova».
 */
/** Il motivo di un aggiornamento non riuscito, per la carta della home e per la riga «Aggiornamenti» delle Impostazioni. */
internal fun updateReasonText(r: AppUpdater.Reason): Int = when (r) {
    AppUpdater.Reason.NO_DIGEST -> R.string.update_fail_no_digest
    AppUpdater.Reason.BAD_DIGEST -> R.string.update_fail_bad_digest
    AppUpdater.Reason.NETWORK -> R.string.update_fail_network
    AppUpdater.Reason.HTTP -> R.string.update_fail_http
    AppUpdater.Reason.PERMISSION -> R.string.update_fail_permission
    AppUpdater.Reason.INSTALLER -> R.string.update_fail_installer
}

@Composable
internal fun UpdateCard(u: AppUpdater.Ui, now: Long, onInstall: (AppUpdate.Release) -> Unit, onDismiss: (String) -> Unit, newsOpenAtStart: Boolean = false) {
    val p = u.phase
    val r = p.release ?: return
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cm.surfaceLow).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.SystemUpdate, null, tint = Cm.briefGood, modifier = Modifier.size(24.dp))
            Text(
                stringResource(R.string.update_available), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Cm.text, modifier = Modifier.weight(1f),
            )
        }
        Text(
            stringResource(R.string.update_sub, r.name, AppUpdate.sizeLabel(r.size), it.pixelbox.cmwatch.contract.Durations.since(r.publishedAt, now)),
            style = MaterialTheme.typography.bodyMedium, color = Cm.text2,
        )
        // app-changelog-aggiornamento-26-11 (Franz 26/11 14:00): «Novità», chiuso, con la fisarmonica delle sezioni della home; aperto,
        // cosa cambia rispetto alla versione installata, anche saltando più pre-release. Senza righe scritte: «Correzioni minori».
        var newsOpen by rememberSaveable(r.tag) { mutableStateOf(newsOpenAtStart) }
        V3Section(stringResource(R.string.update_news), Icons.Rounded.NewReleases, open = newsOpen, onToggle = { newsOpen = !newsOpen }, tag = "aggiornamento-novita")
        androidx.compose.animation.AnimatedVisibility(
            newsOpen,
            enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(200, easing = CmMotion.easing)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)),
            exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(150, easing = CmMotion.easing)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150)),
        ) {
            val n = u.novita
            // app-novita-cosa-cambia-28-11, Franz 28/11 16:42 «togli spaziatura a sinistra nel testo novità»: le righe partono dal bordo
            // del contenuto della carta, come la riga della versione e i tasti, non più sotto il titolo; 16:43 «aggiungi play anche lì»:
            // accanto il ▶ della voce, che legge le righe una per paragrafo.
            Row(Modifier.fillMaxWidth().testTag("aggiornamento-novita-righe"), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (n == null || n.lines.isEmpty()) Text(stringResource(R.string.update_news_minor), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
                    else {
                        n.lines.forEach { line -> Text("• $line", style = MaterialTheme.typography.bodyMedium, color = Cm.text) }
                        if (n.more > 0) Text(pluralStringResource(R.plurals.update_news_more, n.more, n.more), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
                    }
                }
                if (n != null && n.lines.isNotEmpty()) ReadButton(n.lines.joinToString("\n\n"), Modifier.padding(start = 8.dp))
            }
        }
        when (p) {
            is AppUpdater.Phase.Downloading -> {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { p.percent / 100f }, modifier = Modifier.fillMaxWidth(), color = Cm.briefGood, trackColor = Cm.briefTrack,
                )
                Text(stringResource(R.string.update_downloading, p.percent), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
            }
            is AppUpdater.Phase.Ready -> Text(
                stringResource(if (u.needsPermission) R.string.update_allow else R.string.update_ready),
                style = MaterialTheme.typography.bodyMedium, color = Cm.text2,
            )
            is AppUpdater.Phase.Failed -> Text(
                stringResource(R.string.update_failed, stringResource(updateReasonText(p.reason))),
                style = MaterialTheme.typography.bodyMedium, color = Cm.gone,
            )
            else -> {}
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (p !is AppUpdater.Phase.Downloading) androidx.compose.material3.Button(
                onClick = { onInstall(r) },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary),
            ) { Text(stringResource(if (p is AppUpdater.Phase.Failed) R.string.update_retry else R.string.update_install)) }
            androidx.compose.material3.TextButton(onClick = { onDismiss(r.tag) }) { Text(stringResource(R.string.update_not_now), color = Cm.text2) }
        }
    }
}

/**
 * Un impegno del registro (contratto 1.76, P2 e P4): titolo, «approvato alle 12:01 · fermo da 9 h» (ambra da 2 ore, rosso da
 * 8), a chi tocca e il prossimo passo; «Approva» quando tocca a Franz e c'è l'ok collegato (lo stesso `approve` di «Da
 * approvare»: dopo l'ok il relay risveglia la sessione).
 */
@Composable
internal fun CommitmentCard(r: Commitments.Row, now: Long, onApprove: (String, String, String?) -> Unit) {
    val c = r.c
    var ask by rememberSaveable(c.task) { mutableStateOf(false) }
    var choice by rememberSaveable(c.task) { mutableStateOf<String?>(null) }
    val toneColor = when (r.tone) { Commitments.Tone.ALERT -> Cm.gone; Commitments.Tone.WARN -> Cm.waiting; Commitments.Tone.NORMAL -> Cm.text2 }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Cm.surfaceLow).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Verified, null, tint = if (c.paused != null) Cm.text2 else Cm.advice, modifier = Modifier.size(22.dp))
            Text(c.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text, modifier = Modifier.weight(1f))
            if (c.stalled && c.paused == null) Tag(stringResource(R.string.commit_stalled), toneColor)
        }
        val approvedAt = c.approvedAt
        val when_ = if (c.approved && approvedAt != null) stringResource(R.string.commit_approved_at, hhmmOf(approvedAt)) else if (c.state == "awaiting_ok") stringResource(R.string.commit_awaiting) else null
        val idle = c.paused?.let { stringResource(R.string.commit_paused, it.reason) } ?: stringResource(R.string.commit_idle, it.pixelbox.cmwatch.contract.Durations.since(now - r.idle, now))
        Text(listOfNotNull(when_, idle).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = toneColor)
        Text(
            if (r.yourTurn) stringResource(R.string.commit_your_turn) else stringResource(R.string.commit_turn, r.turn ?: c.session ?: "?"),
            style = MaterialTheme.typography.bodyMedium, color = Cm.text,
        )
        c.next?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.commit_next) + ": " + it, style = MaterialTheme.typography.bodyMedium, color = Cm.text2) }
        if (c.check?.outcome == "red") Text(stringResource(R.string.commit_check_red), style = MaterialTheme.typography.bodySmall, color = Cm.gone)
        val a = r.approval
        if (r.yourTurn && a != null) androidx.compose.material3.Button(
            onClick = { ask = true }, modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary),
        ) { Text(stringResource(R.string.approve)) }
        if (ask && a != null) ApproveDialog(a, choice, onConfirm = { n -> ask = false; onApprove(a.task, n, choice) }, onDismiss = { ask = false })
    }
}

/** La conferma dell'ok (contratto 1.37), la stessa in home e nella pagina Lavori: cosa, dove, una nota facoltativa. */
@Composable
internal fun ApproveDialog(a: it.pixelbox.cmwatch.contract.Approval, choice: String? = null, onConfirm: (note: String) -> Unit, onDismiss: () -> Unit) {
    val hapticView = androidx.compose.ui.platform.LocalView.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var note by rememberSaveable(a.task) { mutableStateOf("") }
    // Franz 24/10 09:25: titolo corto, la domanda una volta sola con il tasto ▶, le opzioni con quella scelta evidenziata,
    // la nota facoltativa, poi Annulla e la conferma.
    val question = listOfNotNull(a.title.takeIf { it.isNotBlank() }, a.what?.takeIf { it.isNotBlank() }, a.where?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.approve_where, it) }).joinToString(". ")
    val opts = it.pixelbox.cmwatch.rules.Approvals.choices(a)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Cm.surface,
        title = { Text(if (choice != null) stringResource(R.string.choose_short, choice) else if (a.deploy) stringResource(R.string.approve_prod_title) else stringResource(R.string.approve_short), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // app-play-lettura-ovunque-27-11: il ▶ è il ReadButton di tutta l'app (prima quello di Speakable), accanto alla domanda
                // quando va oltre una riga; i link restano.
                LongText(question, style = MaterialTheme.typography.bodyLarge, color = Cm.text, annotated = linked(question))
                OkInfo(a)
                if (opts.isNotEmpty()) {
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        opts.forEach { o ->
                            val on = o == choice
                            Text(o, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, color = if (on) Cm.onPrimary else Cm.text2,
                                modifier = Modifier.clip(CircleShape).background(if (on) Cm.primary else Cm.surfaceHigh).padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
                androidx.compose.material3.OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.approve_note)) }, placeholder = { Text("ok") }, singleLine = true)
            }
        },
        // app-tieni-premuto-28-11: un ok che pubblica si tiene premuto 1,5 s (TieniPremuto.holds); ogni altro ok resta un tocco, col finale
        // del cerchio verde, e la finestra si chiude a spunta disegnata.
        confirmButton = {
            val okLabel = choice ?: stringResource(R.string.approve)
            if (it.pixelbox.cmwatch.rules.TieniPremuto.holds(a)) HoldButton(
                stringResource(R.string.hold_publish), onDone = { hapticView.confirmHaptic(); onConfirm(note) },
                holdMs = it.pixelbox.cmwatch.rules.TieniPremuto.holdMs(it.pixelbox.cmwatch.rules.TieniPremuto.Place.PUBBLICA), tone = HoldTone.AMBER,
                icon = Icons.Outlined.RocketLaunch, a11y = stringResource(R.string.hold_publish) + ": " + okLabel, said = stringResource(R.string.hold_said_publish),
            )
            else HoldButton(
                okLabel, onDone = { hapticView.confirmHaptic(); scope.launch { kotlinx.coroutines.delay(it.pixelbox.cmwatch.rules.TieniPremuto.LEAVE_MS); onConfirm(note) } },
                mode = it.pixelbox.cmwatch.rules.TieniPremuto.Mode.TAP, tone = HoldTone.AMBER, form = HoldForm.KEY, said = stringResource(R.string.hold_said_ok),
            )
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = Cm.text2) } },
    )
}

/** Contratto 1.80: la scadenza di un needs-you con il giorno (`Durations.expiry`): oggi solo l'ora, domani, poi la data. */
@Composable
internal fun expiryText(at: Long, now: Long): String {
    val e = it.pixelbox.cmwatch.contract.Durations.expiry(at, now, java.time.ZoneId.systemDefault())
    return when (e.day) {
        it.pixelbox.cmwatch.contract.Durations.Day.TODAY -> stringResource(R.string.expires_at, e.hm)
        it.pixelbox.cmwatch.contract.Durations.Day.TOMORROW -> stringResource(R.string.expires_tomorrow, e.hm)
        it.pixelbox.cmwatch.contract.Durations.Day.LATER -> DayArticle.elide(stringResource(R.string.expires_on, e.date.orEmpty(), e.hm))
    }
}

internal fun hhmmOf(epoch: Long): String =
    java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(java.time.Instant.ofEpochSecond(epoch).atZone(java.time.ZoneId.systemDefault()))

/** Contratto 1.120: la chiusura armata, «si chiude appena finisce» o, per «Chiudi comunque», con la rotella; 1.155 save ed exit. */
@Composable
private fun ArmedChip(mode: String) {
    Surface(shape = CircleShape, color = Cm.surfaceHigh, contentColor = Cm.text) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mode != "after") androidx.compose.material3.CircularProgressIndicator(color = Cm.actionIcon, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
            // Contratto 1.155: save scrive il passaggio di consegne, exit la sta chiudendo.
            Text(stringResource(when (mode) { "force" -> R.string.closing_force; "save" -> R.string.closing_save; "exit" -> R.string.closing_exit; else -> R.string.closing_after }), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Mandato /exit da una card: lo dice finché la sessione non esce; poi in cima la card «chiusa alle» (Franz 24/10 13:20). */
@Composable
private fun ClosingChip(name: String) {
    Surface(shape = CircleShape, color = Cm.surfaceHigh, contentColor = Cm.text) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.CircularProgressIndicator(color = Cm.actionIcon, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
            Text(stringResource(R.string.splash_closing, name), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Contratto 1.84 (B4, Franz 24/10 19:46): la conferma di «Chiudi le finite» dice per ogni sessione cosa salva il PC (esito,
 * prossimo passo, l'id per riprenderla), avvisa dei file non committati e dice chi resta aperta e perché.
 */
@Composable
private fun CloseFinishedDialog(p: it.pixelbox.cmwatch.rules.CloseFinished.Preview?, done: Boolean, onDismiss: () -> Unit, onConfirm: (List<String>) -> Unit) {
    val ok = p?.let { pv -> it.pixelbox.cmwatch.rules.CloseFinished.closable(pv) }.orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Cm.surface,
        title = { Text(stringResource(R.string.close_finished_title)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    !done -> Text(stringResource(R.string.close_finished_loading), color = Cm.text2)
                    p == null -> Text(stringResource(R.string.close_finished_no_preview), color = Cm.text2)
                    else -> {
                        // app-play-lettura-ovunque-27-11: le righe che possono andare oltre una riga hanno il ▶ (questa, esito, prossimo, file).
                        LongText(stringResource(R.string.close_finished_sub), style = MaterialTheme.typography.bodyMedium, color = Cm.text2)
                        p.sessions.forEach { x ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(x.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = if (x.closable) Cm.text else Cm.text2)
                                val small = MaterialTheme.typography.bodySmall
                                if (!x.closable) Text(stringResource(when (x.blockedBy) { "busy" -> R.string.close_blocked_busy; "question" -> R.string.close_blocked_question; "background" -> R.string.close_blocked_background; "attached" -> R.string.close_blocked_attached; "gone" -> R.string.close_blocked_gone; else -> R.string.close_blocked_other }), style = small, color = Cm.text2)
                                else {
                                    x.save?.outcome?.let { LongText(stringResource(R.string.close_saves_outcome, it), style = small, color = Cm.text2) }
                                    x.save?.next?.let { LongText(stringResource(R.string.close_saves_next, it), style = small, color = Cm.text2) }
                                    x.save?.dirtyN?.takeIf { it > 0 }?.let { n -> LongText(stringResource(R.string.close_dirty, n, x.save?.dirty.orEmpty().take(3).joinToString(", ")), style = small, color = Cm.briefWarn) }
                                    if (x.save?.sessionId != null) Text(stringResource(R.string.close_resumable), style = small, color = Cm.idle)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { if (ok.isNotEmpty()) androidx.compose.material3.Button(onClick = { onConfirm(ok) }) { Text(stringResource(R.string.close_finished_go, ok.size)) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** L'ordine scelto col gesto finché il relay non risponde: lo stesso oggetto per tutta la vita della home (vedi [rememberSentOrder]). */
internal class SentOrder(relay: List<String>?) {
    var relay by mutableStateOf(relay)
    private var sent by mutableStateOf<it.pixelbox.cmwatch.rules.HomeOrder.Sent?>(null)
    val shown: List<String>? get() = it.pixelbox.cmwatch.rules.HomeOrder.saved(relay, sent)
    fun send(order: List<String>) { sent = it.pixelbox.cmwatch.rules.HomeOrder.Sent(relay, order) }
}

/** Mai `remember` con una chiave: il gesto gira in `pointerInput(Unit)` e cattura l'oggetto della prima volta (Franz 01/11 19:38). */
@Composable
internal fun rememberSentOrder(relay: List<String>?): SentOrder = remember { SentOrder(relay) }.also { it.relay = relay }

/** Le schede di sessione della home e dove stanno: il filo del tablet ci mette accanto le pillole + e ›. */
internal val LocalSessionSpots = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.snapshots.SnapshotStateMap<String, androidx.compose.ui.geometry.Rect>?> { null }

/** Il contenuto si allarga di `d` a sinistra, oltre il bordo della colonna che lo contiene (le sottoschede sopra il binario). */
private fun Modifier.bleedStart(d: androidx.compose.ui.unit.Dp): Modifier = this.then(androidx.compose.ui.Modifier.layout { m, c ->
    val e = d.roundToPx()
    val p = m.measure(c.copy(minWidth = (c.minWidth + e).coerceAtMost(c.maxWidth + e), maxWidth = if (c.hasBoundedWidth) c.maxWidth + e else c.maxWidth))
    layout((p.width - e).coerceAtLeast(0), p.height) { p.place(-e, 0) }
})

/** La chiave della sezione Preferiti nella lista della home (app-preferiti-12-12). */
private const val FAV_KEY = "favorites"
