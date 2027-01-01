@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.liveRegion
import it.pixelbox.cmwatch.mobile.displayName
import it.pixelbox.cmwatch.mobile.isEmptyFile
import androidx.compose.ui.semantics.clearAndSetSemantics
import it.pixelbox.cmwatch.rules.ChatFollow
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.ui.input.nestedscroll.nestedScroll
import kotlinx.coroutines.launch
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Choices
import it.pixelbox.cmwatch.contract.Recurring
import it.pixelbox.cmwatch.rules.NextSteps
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import it.pixelbox.cmwatch.contract.Durations
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.Tier
import it.pixelbox.cmwatch.data.Pending
import it.pixelbox.cmwatch.data.PendingStatus
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.contract.TranscriptEntry
import it.pixelbox.cmwatch.contract.TranscriptFile
import it.pixelbox.cmwatch.contract.TranscriptTurn
import it.pixelbox.cmwatch.rules.AnteprimeAnimate
import it.pixelbox.cmwatch.rules.ChatFeed
import it.pixelbox.cmwatch.rules.ChatNews
import it.pixelbox.cmwatch.rules.ChatRules
import it.pixelbox.cmwatch.contract.ChangesView
import it.pixelbox.cmwatch.rules.DiffRules
import androidx.compose.ui.res.pluralStringResource
import it.pixelbox.cmwatch.rules.ModelText
import it.pixelbox.cmwatch.rules.PhonePrimary
import it.pixelbox.cmwatch.rules.QuestionRules
import it.pixelbox.cmwatch.rules.TieniPremuto
import it.pixelbox.cmwatch.rules.QuotaWarning
import it.pixelbox.cmwatch.rules.Sent
import it.pixelbox.cmwatch.rules.SessionMeters
import it.pixelbox.cmwatch.rules.SessionsText
import it.pixelbox.cmwatch.rules.SessionTabs
import it.pixelbox.cmwatch.rules.SessionBottom
import it.pixelbox.cmwatch.rules.MasterSheet
import it.pixelbox.cmwatch.rules.ToolText
import java.time.Instant
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Contratto 1.24: aprire i file della chat. `local` = dove sta sul telefono un file già scaricato (per percorso sul PC),
 * `loading` = quelli in arrivo. Senza un fornitore i chip restano come prima.
 */
/** Le quattro azioni sotto un file della chat (Franz, 07/10 16:07). */
enum class FileAct { OPEN, DOWNLOAD, COPY, SHARE }

data class FileOpener(
    val open: (String, TranscriptFile) -> Unit = { _, _ -> },
    /** Per chiave di `FileCache`, come `local` (chiave → file locale) e il primo argomento delle funzioni. */
    val loading: Set<String> = emptySet(),
    val local: Map<String, String> = emptyMap(),
    val act: (String, TranscriptFile, FileAct) -> Unit = { _, _, _ -> },
    /** Chiede il file al PC senza aprirlo e senza avvisi se non arriva: l'anteprima che nasce da sola. */
    val preview: (String, TranscriptFile) -> Unit = { _, _ -> },
    /** Una rete senza contatore, come il Wi-Fi: i video arrivano da soli solo lì (`MediaPreview`). */
    val unmetered: () -> Boolean = { false },
    /** «Salva tutti» (DOWNLOAD) e «Condividi tutti» (SHARE) sui file di un gruppo, chiave e file (Franz, 16/10 16:01). */
    val actAll: (List<Pair<String, TranscriptFile>>, FileAct) -> Unit = { _, _ -> },
    /** Le chiavi dei file che il PC dice spariti (app-file-mancante-24-11): il chip lo dice e non li richiede da solo. */
    val gone: Set<String> = emptySet(),
    /** app-condividi-subito-30-11: quanto è arrivato (0-1) di un file in arrivo, e il tasto toccato che aspetta la fine per partire. */
    val progress: Map<String, Float> = emptyMap(),
    val pending: Map<String, FileAct> = emptyMap(),
)
val LocalFileOpener = compositionLocalOf { FileOpener() }

/** L'ultima visita di una sessione (secondi) data da fuori, per la riga «Nuovi» negli snapshot, dove le preferenze non ci sono. */
val LocalChatSeen = staticCompositionLocalOf<((String) -> Long?)?> { null }

data class SheetActions(
    val answer: (Int) -> Unit, val allowAll: () -> Unit, val send: (PhonePrimary.Target, String) -> Unit,
    val follow: (Boolean) -> Unit, val reopen: () -> Unit, val terminal: () -> Unit, val openInClaude: () -> Unit,
    val speak: (String) -> Unit, val retry: (cmdId: String) -> Unit,
    /** «Chat about this» (contratto 1.10), come sull'orologio: la domanda resta gestibile anche senza opzioni. */
    val chat: () -> Unit = {},
    /** Contratto 1.12: modello ed effort di questa sola sessione. */
    val setModel: (id: String) -> Unit = {}, val setEffort: (level: String) -> Unit = {},
    /** Contratto 1.69: il cambio della modalità dei permessi; null = il relay non lo sa fare. */
    val setPermission: ((mode: String) -> Unit)? = null,
    /** Contratto 1.21: il tasto Stop. */
    val interrupt: () -> Unit = {},
    /** Un'immagine dalla galleria, con il testo scritto accanto (contratto 1.19, come «Condividi»). */
    val attach: (Uri, String) -> Unit = { _, _ -> },
    /** Contratto 1.50: più allegati in un messaggio solo, col testo una volta; null se il relay non lo sa fare. */
    val attachMany: ((List<Uri>, String) -> Unit)? = null,
    /** Avviso quota (piano 30/09, Task 3): il testo scritto parte alla ripartenza della finestra, o va nella notte. */
    /** Vero se il testo è partito (o programmato): solo allora la bozza si svuota (revisione finale 01/10, I5). */
    val sendAtReset: (String) -> Boolean = { false }, val sendTonight: (String) -> Boolean = { false },
    /** Contratto 1.63, «Manda alle…»: il testo e l'ora (epoch s); null = il relay non lo sa fare. */
    val sendAt: ((String, Long) -> Unit)? = null,
    /** «@nome» nella chat della master: le sessioni da proporre e l'invio a quella scelta (Franz, 14/10 21:55). */
    val sessions: List<Session> = emptyList(), val sendToSession: ((String, String) -> Unit)? = null,
    /** Tocco sulla riga dell'avviso: la Panoramica, casa dei dati della quota. */
    val overview: () -> Unit = {},
    /** app-avviso-giallo-28-11: la × dell'avviso della quota; torna a una soglia nuova o dopo l'azzeramento (QuotaWarning.shown). */
    val closeQuota: () -> Unit = {},
    /** Contratto 1.25: un comando slash consentito, senza «/», con i suoi argomenti o null. */
    val slash: (cmd: String, args: String?) -> Unit = { _, _ -> },
    /** Contratto 1.155 (app-chiudi-salva-19-11): «Salva e chiudi»; null sulla master o con un relay che non ha `close`. */
    val closeSave: (() -> Unit)? = null,
    /** «Fai controllare alla master» dal menu ⋮; null sulla master stessa o senza master aperta. */
    val askMaster: (() -> Unit)? = null,
    /** La lettura a voce da un paragrafo toccato (Franz, 02/10 00:01: «come in orologio»). */
    val speakFrom: (text: String, block: Int) -> Unit = { _, _ -> },
    /** Il tasto «Apri in supervisor» sotto un messaggio col link di una sessione nota (Franz, 21/10 19:04). */
    val openSession: (String) -> Unit = {},
    /** Contratto 1.37: «Handoff, poi /clear» (il /clear parte a turno finito, lo gestisce chi tiene lo stato); 1.51: null senza comando. */
    val handoff: (() -> Unit)? = {},
    /** Contratto 1.72: la vista «Modifiche», op `changes` con `file` = il percorso relativo o null; null = il relay non la conosce. */
    val changes: (suspend (file: String?) -> DiffRules.Load<ChangesView>)? = null,
    /** Il menu unico della sessione (app-menu-sessione-03-11): lo stato per la regola, i numeri di Tocca a te e dove portano. */
    val menuState: it.pixelbox.cmwatch.contract.State? = null,
    val mine: it.pixelbox.cmwatch.rules.SessionMenu.Mine = it.pixelbox.cmwatch.rules.SessionMenu.Mine(),
    val openMine: ((it.pixelbox.cmwatch.rules.SessionMenu.Kind) -> Unit)? = null,
)

/** Un messaggio della chat con il suo stato e, se non è stato consegnato, il motivo (`ChatRules.status`/`reason`). */
data class ChatRow(val sent: Sent, val status: ChatRules.Status, val reason: String? = null)

/**
 * La scheda sessione (design 29/09; restyling e chat 30/09): testata con badge e contatori toccabili (modello, effort),
 * la domanda come sull'orologio, la chat dei messaggi mandati con il loro stato e l'esito di ogni turno, e in fondo la
 * barra di scrittura sopra la tastiera. Un solo bottone pieno: la prima opzione se la domanda ne ha, altrimenti il tasto
 * della barra (Invia o Stop) o «Riapri».
 */
@Composable
fun SessionSheet(
    s: Session, now: Long, pending: List<Pending>, ttsMinChars: Int, actions: SheetActions,
    chat: List<ChatRow> = emptyList(), choices: Choices? = null, ops: List<String>? = null,
    canTune: Boolean = true, canAttach: Boolean = false,
    /** Contratto 1.25: i comandi slash consentiti (`state.slash`); null = il relay non li supporta. */
    slash: List<String>? = null,
    /** Contratto 1.22: la conversazione vera; null = relay senza `transcript`, resta la chat dei messaggi mandati. */
    feed: List<ChatFeed.Item>? = null, more: Boolean = false, onOlder: () -> Unit = {},
    /** Da Cerca (app-cerca-pagina-03-11): la voce da portare in vista; [onFocused] quando è fatto o non si trova. */
    focus: String? = null, onFocused: () -> Unit = {},
    /** Contratto 1.127: aperta sul punto di un risultato, con voci più nuove dopo: «successivi» e il tasto dell'ultimo vero. */
    newer: Boolean = false, onNewer: () -> Unit = {}, onLatest: () -> Unit = {},
    /** La conversazione vera sta arrivando: niente chat di ripiego nel frattempo, che poi salterebbe (dal vivo 30/09 23:36). */
    loadingFeed: Boolean = false,
    /** Da quando (ms) una lettura della conversazione aspetta il PC; null se nessuna è in volo (piano prestazioni, Task 7). */
    waitingSince: Long? = null,
    /** La copia della chat è più vecchia dell'ultima attività e la prima lettura non è ancora arrivata (Franz, 14/10 18:39). */
    updating: Boolean = false,
    /** Contratto 1.58: la quota finita ancora da decidere, a chi si può passare, e la strada scelta (`arg` di quota_route). */
    quotaLimit: it.pixelbox.cmwatch.contract.Event? = null,
    passTargets: List<String> = emptyList(),
    onQuotaRoute: (String) -> Unit = {},
    /** Contratto 1.61: il turno finito in errore ancora da riprendere, e «Continua» con il suo testo. */
    turnFailed: it.pixelbox.cmwatch.contract.Event? = null, onContinue: (String) -> Unit = {},
    /** L'orologio della riga d'attesa, in ms. */
    clockMs: () -> Long = System::currentTimeMillis,
    /** La finestra di 5 ore dell'account della sessione sta finendo (`QuotaWarning`); null = nessun avviso. */
    quota: QuotaWarning.Warn? = null,
    /** Le frasi rapide del progetto (`QuickPhrases`), come chip sopra la barra. */
    phrases: List<String> = emptyList(),
    /** «Manda stanotte» possibile: il relay ha la notte e la cartella del progetto è nota. */
    canTonight: Boolean = false,
    /** Modello ed effort da mostrare: la scelta fatta dal telefono finché il PC non la riporta (`Tune`). */
    model: it.pixelbox.cmwatch.contract.Model? = s.model, effort: String? = s.effort,
    /** Contratto 1.125: modello ed effort scelti durante il turno, che valgono dal prossimo (Tune.nextTurn). */
    modelNext: Boolean = false, effortNext: Boolean = false,
    /** La casa della master: «Per te» e il Quadro sopra la chat; si chiudono quando si scorre indietro per rileggere. */
    top: (@Composable () -> Unit)? = null,
    /** Contratto 1.106 (app-da-guardare-02-11): la riga «Risultati» fissa in cima alla chat, con quello che la sessione ha consegnato. */
    results: (@Composable () -> Unit)? = null,
    /** «Per te» in cima alla chat: tutto ciò che aspetta la persona in questa sessione (app-formato-unico-12-11). */
    perTe: (@Composable () -> Unit)? = null,
    /** La griglia di puntini dello stile tech dietro la chat (casa della master). */
    grid: Boolean = false,
    /**
     * Casa A (02/10): al posto della chat la pagina della master, con la stessa barra di scrittura. Riceve come mettere un
     * testo nel campo e come mandarlo subito.
     */
    home: (@Composable ColumnScope.(onDraft: (String) -> Unit, onSend: (String) -> Unit) -> Unit)? = null,
    /** L'avviso delle altre sessioni sotto la barra (`Elsewhere`, variante A, Franz 02/10 20:47); null = niente da dire. */
    elsewhere: it.pixelbox.cmwatch.rules.Elsewhere.Alert? = null, onElsewhere: () -> Unit = {}, onElsewhereDismiss: () -> Unit = {},
    /** Riepilogo unico (design 03/10): false = niente intestazione con le pillole di modello ed effort. */
    header: Boolean = true,
    /** Riepilogo unico: il riquadro della master, fermo fra il contenuto e la barra di scrittura. */
    dock: (@Composable () -> Unit)? = null,
    /** La master espansa (Franz, 03/10 16:44): la sua barra in cima, sopra l'intestazione, per ridurla con un tocco. */
    bar: (@Composable () -> Unit)? = null,
    /** Con `home`: true la lista della home con `dock` in basso, false la conversazione con `bar` e l'intestazione. */
    homeOpen: Boolean = true,
    /** Solo per i provini: il foglio della master fermo a questa frazione, come a metà di un trascinamento. */
    homePull: Float? = null,
    /**
     * app-posizioni-sistema-27-11 gruppo 4: con `home`, la misura del foglio della master (riga, metà, intera) e chi la cambia col dito
     * o col tocco; null = da `homeOpen` (la home è la riga, la conversazione l'intera). Dal gruppo 6 anche sul tablet, sopra la colonna
     * della home: le tre misure di prima del tablet (barra, metà, tutta) non ci sono più.
     */
    sheetAt: MasterSheet.Stop? = null, onSheet: (MasterSheet.Stop) -> Unit = {},
    /** La testata della pagina (`PageHeader`), in cima e dentro la parte che vola: scorre e vola con la sessione. */
    appBar: (@Composable () -> Unit)? = null,
    /** Contratto 1.28: nel «+» anche «File», di qualunque formato. */
    canAttachFiles: Boolean = false,
    /** La quota dell'account della sessione: in testata la finestra delle 5 ore (Franz, 03/10 20:31). */
    accountQuota: it.pixelbox.cmwatch.contract.QuotaAccount? = null,
    /** Il tablet (piano 04/10): nome e stato in testa alla riga di modello ed effort, come nel mockup della plancia. */
    headerLead: (@Composable RowScope.() -> Unit)? = null,
    /** La bozza tenuta sopra l'interruttore dei 840 dp: resta quando la finestra passa da telefono a tablet e indietro. */
    draftState: androidx.compose.runtime.MutableState<String>? = null,
    /** Obiettivo e bassa priorità in testata; il tablet con l'ispettore li mostra lì e in testata non si ripetono. */
    notesInHeader: Boolean = true,
    /** Negli snapshot: la vista «Modifiche» già aperta con questa risposta (contratto 1.72). */
    changesShown: DiffRules.Load<ChangesView>? = null,
    /** Negli snapshot: le citazioni già sopra il campo (app-citazione-trascrizione-07-11). */
    quoteStart: QuoteDraft? = null,
    /** Le citazioni tenute con la bozza, sopra la scheda come [draftState] (app-citazione-sparisce-04-12). */
    quotes: QuoteDraft? = null,
    /** app-posizioni-sistema-27-11 gruppo 2: quante voci di «Per te» e quanti risultati nuovi ha la sessione, per i numeri della riga di icone. */
    perTeCount: Int = 0, newResults: Int = 0,
    /** app-richiesta-in-vista-22-12: le richieste aperte di questa sessione, fisse sopra il campo ([InVista]); «Fatto» e «Apri». */
    inVista: List<it.pixelbox.cmwatch.rules.InVista.Item> = emptyList(), onInVistaDone: (it.pixelbox.cmwatch.rules.AttentionQueue.Done) -> Unit = {}, onInVistaOpen: (String) -> Unit = {},
    /** Negli snapshot: la scheda aperta, con la sua tendina già giù (gruppo 2). */
    tabStart: SessionTabs.Key? = null,
) {
    // L'orologio dell'attesa del PC gira solo con una lettura in volo, e si legge solo dentro la lista: il tic di ogni
    // secondo non ricompone la scheda (la digitazione lenta del 05/10 veniva da letture in cima).
    val waitClock = produceState(clockMs(), waitingSince) { while (waitingSince != null) { value = clockMs(); kotlinx.coroutines.delay(1_000) } }
    // Legata anche alla domanda: una domanda nuova non eredita la bozza scritta per quella di prima (revisione 29/09).
    val ownDraft = rememberSaveable(s.id, s.question?.id) { mutableStateOf("") }
    // La bozza si legge solo dove serve (Franz, 05/10 10:45: «la digitazione risulta ancora molto lenta»): letta qui in
    // cima, ogni lettera ricomponeva tutta la scheda e la conversazione. Il campo la legge da sé; qui solo valori derivati,
    // che cambiano quando cambia il risultato.
    val draftHolder = draftState ?: ownDraft
    var draft by draftHolder
    var holdHint by rememberSaveable(s.question?.id) { mutableStateOf(false) }
    // Contratto 1.72: la vista «Modifiche» aperta; resta aperta dopo una rotazione.
    var changesOpen by rememberSaveable(s.name) { mutableStateOf(changesShown != null) }
    // Il box «Prossimi» e il campo (Franz, 04/10 20:21): i consigli dell'ultima risposta stanno sopra il campo, e nel campo vuoto
    // resta il suggerito del terminale solo se è diverso da tutti (sotto, `unite`).
    val idle = s.state == SessionState.IDLE && s.question == null
    // La conversazione raggruppata una volta per feed, non a ogni ricomposizione della lista.
    val groupedFeed = remember(feed) { feed?.let { f -> ChatFeed.group(f) } }
    // La scheda unica (app-chat-scheda-unica-13-11): le voci divise in turni, una riga della lista per turno.
    val turnRows = remember(groupedFeed) { groupedFeed?.let { g -> it.pixelbox.cmwatch.rules.ChatTurns.turns(g) } }
    // L'ultimo passo del lavoro: la riga in fondo ne ripete la frase solo quando non si vede (app-riga-viva-ripetuta-24-12).
    val lastTool = remember(groupedFeed) { groupedFeed?.asReversed()?.firstNotNullOfOrNull { i -> (i as? ChatFeed.Item.Steps)?.entries?.lastOrNull() ?: (i as? ChatFeed.Item.Tool)?.entry } }
    val stepSeen = remember { mutableStateOf(false) }
    val liveStep = remember(lastTool?.id) { LiveStep(lastTool?.id, stepSeen) }
    // app-prossimi-scheda-01-01: quali voci ci sono ancora lo dice lo stato, se è di dopo il messaggio; una voce con la sua scheda la apre, e
    // sparisce quando la scheda si chiude. `steps` sono le altre, che vanno nel campo come prima.
    val nextRow = remember(groupedFeed, s.nextSteps, s.outcome?.at) {
        groupedFeed?.let { g -> g.lastOrNull { x -> x !is ChatFeed.Item.Tool && x !is ChatFeed.Item.Steps } as? ChatFeed.Item.Claude }
            ?.let { c -> NextSteps.row(c.entry.text.orEmpty(), c.entry.at, s.outcome?.at, s.nextSteps) }.orEmpty()
    }
    val steps = remember(nextRow) { NextSteps.toSend(nextRow).map { it.text } }
    val stepsBlocking = remember(nextRow) { NextSteps.toSend(nextRow).filter { it.blocking }.map { it.text }.toSet() }
    val cardUri = androidx.compose.ui.platform.LocalUriHandler.current
    val openCard: (String) -> Unit = { w -> cardUri.openUri(it.pixelbox.cmwatch.rules.TiAspetta.link(w)) }
    // app-posizioni-sistema-27-11 gruppo 4 (B «Foglio»: «la master tiene solo la conversazione, così niente compare due volte»): sul telefono
    // la master nel suo foglio (la home col foglio, non il tablet). Come sul web (Chat `sheet`): in fondo quello delle sessioni (gruppo 3:
    // le Azioni in chip sopra il campo, l'anellino del contesto nel campo, il chip dell'handoff alle stesse condizioni); in cima niente riga
    // dei dati né pillole. Modello ed effort, quota, contesto, obiettivo, gli Avvisi e le voci del ⋮ di prima stanno nel ⋮ della riga del
    // foglio (MasterSheetMore, con LocalHeadMore); Per te e Risultati della master sono nel Per te della home, sopra; le altre nel tabellone.
    // Dal gruppo 6 anche sul tablet: la master sta sempre nel suo foglio.
    val inSheet = home != null
    val stepsBox by remember(steps, s.suggestion, idle, draftHolder) {
        // app-riall-3-doppioni-16-11 (direzione A): in una sessione i Prossimi stanno solo sopra il campo, non nel campo né nel turno; dal
        // gruppo 4 anche nel foglio della master, e da app-prossimi-un-posto-30-11 (Franz 30/11 10:16, «Solo sopra il box») ovunque.
        derivedStateOf { if (idle) NextSteps.box(steps, s.suggestion, draftHolder.value, unite = true) else NextSteps.Box(null, emptyList()) }
    }
    // Le azioni tolte a mano e quelle vecchie (Franz, 08/10 20:50): le tolte non tornano per questa sessione, quelle ripetute
    // in tre risposte di fila vanno in fondo, chiuse in una riga.
    val stepsCtx = androidx.compose.ui.platform.LocalContext.current
    val dismissPrefs = remember { stepsCtx.getSharedPreferences("dismissed_steps", android.content.Context.MODE_PRIVATE) }
    var dismissed by remember(s.name) { mutableStateOf(dismissPrefs.getStringSet(s.name, emptySet()).orEmpty()) }
    val earlierSteps = remember(groupedFeed) {
        groupedFeed.orEmpty().filterIsInstance<ChatFeed.Item.Claude>().dropLast(1).reversed()
            .map { c -> NextSteps.parse(c.entry.text.orEmpty()).steps }.filter { it.isNotEmpty() }
    }
    val stepsSplit = remember(stepsBox.rows, earlierSteps, dismissed) { NextSteps.split(stepsBox.rows, earlierSteps, dismissed) }
    // app-prossimi-concatenabili-01-12: la riga delle Azioni tiene anche quelle già toccate, al loro posto con la spunta, così le altre si
    // toccano in fila; le sue azioni vengono dal box a campo vuoto, che non toglie quelle già nel campo. Come chipBox di Chat.svelte.
    val chipBox = remember(steps, s.suggestion, idle) { if (idle) NextSteps.box(steps, s.suggestion, "", unite = true) else NextSteps.Box(null, emptyList()) }
    val chipSplit = remember(chipBox.rows, earlierSteps, dismissed) { NextSteps.split(chipBox.rows, earlierSteps, dismissed) }
    val dismissStep: (String) -> Unit = { t -> dismissed = dismissed + NextSteps.key(t); dismissPrefs.edit().putStringSet(s.name, dismissed).apply() }
    val draftBlank by remember(draftHolder) { derivedStateOf { draftHolder.value.isBlank() } }
    val boxes = LocalPromptBoxes.current
    val then = stringResource(R.string.next_then)
    val fieldFocus = LocalFieldFocus.current
    val primary by remember(s, draftHolder) { derivedStateOf { PhonePrimary.button(s, draftHolder.value) } }
    val list = rememberLazyListState()
    // L'apertura della sessione (Franz, 10/10 16:01, A + B): le ultime voci entrano a cascata, e quelle arrivate dall'ultima
    // visita hanno sopra la riga «Nuovi» e un fondo che sfuma. L'ultima visita si ricorda lasciando la pagina; la cascata
    // scaglionata vale nel primo secondo, dopo una voce che arriva entra da sola.
    val seenPrefs = remember { stepsCtx.getSharedPreferences("chat_seen", android.content.Context.MODE_PRIVATE) }
    // Negli snapshot (immagini ferme) la visita non si legge e non si ricorda: la dà la prova, se vuole.
    val still = LocalStill.current
    val seenFrom = LocalChatSeen.current
    val seenAt = remember(s.name) { seenFrom?.invoke(s.name) ?: if (still) null else seenPrefs.getLong(s.name, -1L).takeIf { it >= 0L } }
    val latestAt by rememberUpdatedState(ChatNews.latest(groupedFeed.orEmpty()))
    DisposableEffect(s.name) { onDispose { if (!still) latestAt?.let { seenPrefs.edit().putLong(s.name, it).apply() } } }
    val cascaded = remember(s.name) { mutableSetOf<String>() }
    // Voce 1 (app-animazioni-fedeli-26-11): le risposte già presenti all'apertura non scorrono; scorre solo quella che arriva dopo.
    val streamGate = remember(s.name) { StreamGate() }
    turnRows?.let { rs -> if (!streamGate.primed) streamGate.prime(rs.mapNotNull { r -> (r as? it.pixelbox.cmwatch.rules.ChatTurns.Row.Turn)?.answer?.id }) }
    val tinted = remember(s.name) { mutableSetOf<String>() }
    // app-posizioni-sistema-27-11 gruppo 2 (B «Foglio»): in una sessione, non nella master, sotto il nome la riga di icone Chat · Per te ·
    // Risultati · Modifiche · Dettagli al posto delle due righe di pillole e della riga dei dati; una scheda diversa da Chat fa scendere la
    // tendina sopra la chat, fino al campo, col contenuto di oggi di quella sezione (Avvisi dentro Per te). Si chiude toccando di nuovo la
    // scheda aperta o Chat, tirandola su, con Esc e con Indietro, prima di lasciare la sessione. I numeri da SessionTabs.counts.
    val tabsOn = home == null && s.master != true && s.name != it.pixelbox.cmwatch.rules.ContextActions.MASTER
    // In fondo quello delle sessioni: nelle sessioni e nel foglio della master (gruppo 4).
    val bottomOn = tabsOn || inSheet
    // app-barra-stato-28-11 (variante C): la riga di icone lascia il posto alla barra di stato, a sinistra Per te, Risultati e Modifiche coi
    // numeri, a destra modello · effort, quota e contesto, che aprono Dettagli; le schede Chat e Dettagli spariscono (si torna alla chat
    // toccando di nuovo l'icona aperta, tirando su la tendina, con Esc o con Indietro). Anche nel foglio aperto della master, sotto la sua
    // riga, coi numeri dalle stesse regole: il suo Per te con gli Avvisi, i Risultati, le Modifiche; le stesse tendine.
    val barOn = tabsOn || inSheet
    val lavori = LocalLavori.current?.takeIf { it.on }
    var tab by rememberSaveable(s.name) { mutableStateOf(tabStart ?: if (barOn && lavori?.asked == s.name) SessionTabs.Key.RISULTATI else if (barOn && changesShown != null) SessionTabs.Key.MODIFICHE else SessionTabs.Key.CHAT) }
    // La sezione nella tendina, anche mentre si richiude; `opened` conta le aperture, così Modifiche si rilegge a ogni apertura.
    var lastTab by remember(s.name) { mutableStateOf(if (tab == SessionTabs.Key.CHAT) SessionTabs.Key.PERTE else tab) }
    var opened by remember(s.name) { mutableIntStateOf(0) }
    val pickTab: (String) -> Unit = { k ->
        val next = SessionTabs.pick(tab, k)
        if (next != SessionTabs.Key.CHAT && next != tab) { lastTab = next; opened++ }
        tab = next
    }
    val closeTab: () -> Unit = { tab = SessionTabs.Key.CHAT }
    // Un'area toccata nella scheda della lista (app-lavori-per-aree-27-12): la sessione si apre su «Lavori», anche se era già a schermo.
    LaunchedEffect(lavori?.asked) { if (barOn && lavori?.asked == s.name && tab != SessionTabs.Key.RISULTATI) { lastTab = SessionTabs.Key.RISULTATI; tab = SessionTabs.Key.RISULTATI; opened++ } }
    val shadeOpen = barOn && SessionTabs.shadeOpen(tab)
    // Indietro chiude la tendina prima di lasciare la sessione: registrato all'apertura, è l'ultimo arrivato e passa davanti agli altri.
    // Solo a tendina aperta, e mai nelle immagini di prova, dove non c'è chi riceve Indietro.
    if (shadeOpen && !still) androidx.activity.compose.BackHandler(onBack = closeTab)
    val headsNow = LocalHeadsUp.current?.let { a -> it.pixelbox.cmwatch.rules.HeadsUpNote.visible(s, a.dismissed) }
    val tabNotes = SessionTabs.notes(it.pixelbox.cmwatch.rules.BgSession.warns(s), headsNow != null)
    // app-header-altre-sessioni-02-12 (proposta E): la quarta icona conta le altre sessioni che ti aspettano (Elsewhere), o il turno finito altrove.
    // Nel foglio della master no: le altre sessioni stanno nel tabellone della home.
    val tabCounts = SessionTabs.counts(perTeCount, tabNotes, newResults, DiffRules.pill(s)?.files)
        .let { c -> SessionTabs.altre(elsewhere.takeIf { !inSheet }).let { (n, w) -> c.copy(altre = n, altreWait = w) } }
    // Il ⋮ resta in testata, accanto al nome: lo mostra la testata della pagina (PageHeader, TabletColumnHeader) con LocalHeadMore.
    val canExitNow = slash?.contains("exit") == true && s.state != SessionState.GONE
    val moreMenu: (@Composable () -> Unit)? = if (!tabsOn) null else ({
        SessionMoreMenu(s, actions, showTerminal = feed == null, canExit = canExitNow, bg = LocalPageBg.current ?: Cm.bg, changes = null, changesMenu = false, onChanges = null)
    })
    // Gruppo 4: il ⋮ della master nel suo foglio, nella riga del foglio accanto al ▶ (MasterSheetHead lo prende da LocalHeadMore).
    val sheetMore: (@Composable () -> Unit)? = if (!inSheet) null else ({
        MasterSheetMore(s, actions, showTerminal = feed == null, canExit = canExitNow)
    })
    val recurring = LocalRecurring.current
    val recurringRows by remember(recurring, home == null, idle, draftHolder) {
        derivedStateOf {
            if (home == null) emptyList()
            else recurring.filterNot { r -> NextSteps.inDraft(draftHolder.value, r.prompt) }.map { r -> PromptRow(r.label, r.prompt, direct = !r.param && idle) }
        }
    }
    // app-posizioni-sistema-27-11 gruppo 3 (in basso si scrive): in una sessione le Azioni sono una riga di chip sopra il campo, nascosta
    // appena si scrive; il contesto è un anellino nel campo che apre il suo foglio, e dal 70 % il chip «Contesto 72% · Handoff» è il primo
    // della riga. Le regole in SessionBottom; la master resta com'è fino al suo foglio (gruppo 4).
    val chipCtx = if (bottomOn) SessionBottom.ctxChip(s.context, s.state == SessionState.IDLE, actions.handoff != null) else null
    // Gruppo 4: nel foglio della master il suggerito del terminale è il primo chip (riempie il campo come «Usa»), invece di una riga sua sopra
    // il campo stretto: alla conversazione restano almeno 200 dp a metà, a 360 × 780.
    val sheetSug = if (inSheet) chipBox.field else null
    val azioni = remember(nextRow, chipSplit, stepsBlocking, sheetSug, idle) {
        listOfNotNull(sheetSug?.let { x -> AzioneChip(x, terminal = true) }) +
            (if (idle) NextSteps.withCards(nextRow, chipSplit.fresh) else emptyList()).map { x -> AzioneChip(x.text, blocking = x.blocking, wid = x.wid) } + chipSplit.old.map { x -> AzioneChip(x, blocking = x in stepsBlocking, old = true) }
    }
    // Le azioni già nel campo (SessionBottom.picked), lette in un derivato: la riga si ricompone solo quando cambiano.
    val picked by remember(draftHolder, azioni) { derivedStateOf { SessionBottom.picked(azioni.filter { it.wid == null }.map { it.text }, draftHolder.value) } }
    var ctxOpen by remember(s.name) { mutableStateOf(false) }
    // La nicchia del controller (Franz, 10/10 08:19: «una nicchia vuota sotto così non nasconde informazioni»): con un box
    // sopra il campo (Prossimi o Ricorrenti) il controller si posa su uno spazio vuoto suo fra il box e il campo, invece di
    // coprirne le righe; senza box resta sopra la fine della conversazione, che gli lascia posto in fondo. Nella sessione conta la riga
    // delle Azioni anche mentre si scrive, così la nicchia non cambia a ogni lettera.
    val niche = (if (bottomOn) azioni.isNotEmpty() || chipCtx != null else (idle && nextRow.any { it.wid != null }) || stepsSplit.fresh.isNotEmpty() || stepsSplit.old.isNotEmpty()) ||
        (boxes.recurringOpen && recurringRows.isNotEmpty())
    // app-player-sopra-campo-30-11 (Franz 30/11 14:56, «Sopra il campo»): nel foglio aperto della master il controller ha sempre il suo posto
    // subito sopra il campo, alto quanto lui (sotto, nel piede): la conversazione e i chip salgono e lei non gli lascia altro spazio in fondo.
    val docked = home != null && !homeOpen
    // La chat segue l'ultimo testo finché non la si sposta a mano per rileggere (Franz, 01/10 06:52). «Segui» si decide
    // solo quando lo scorrimento si ferma: letto dopo l'arrivo di un testo nuovo, il fondo era già più giù e la chat
    // restava ferma. Un proprio invio torna a seguire; una pagina di messaggi precedenti non rimbalza in fondo.
    var follow by remember(s.id) { mutableStateOf(true) }
    // app-apertura-master-scatti-26-11 (Franz 26/11 23:34): un dito sulla lista ferma subito l'inseguimento del fondo (ChatFollow).
    var touching by remember(s.id) { mutableStateOf(false) }
    // app-scroll-master-lavoro-27-11: lo slancio dopo il dito (finisce quando la lista si ferma) e l'ultimo tocco senza trascinamento.
    var flinging by remember(s.id) { mutableStateOf(false) }
    val tapAt = remember(s.id) { longArrayOf(0L) }
    // app-chat-parte-dalla-fine-30-11: l'ultimo scorrimento del dito o della rotella (NestedScrollSource.UserInput, in `reading` qui sotto).
    val userAt = remember(list) { longArrayOf(0L) }
    LaunchedEffect(list) {
        androidx.compose.runtime.snapshotFlow { list.isScrollInProgress }.collect { moving ->
            if (!moving) {
                // app-chat-parte-dalla-fine-30-11 (Franz 30/11 15:24): il fondo si lascia solo per un gesto vero. Prima ogni scorrimento fermo,
                // anche il nostro verso il fondo, rifaceva «segui» da canScrollForward: con una voce che cresceva ancora (un'immagine, una voce
                // appena misurata) la chat smetteva di seguire e restava sopra l'ultimo messaggio.
                val byUser = touching || flinging || android.os.SystemClock.uptimeMillis() - userAt[0] < ChatFollow.USER_MS
                follow = ChatFollow.afterStop(follow, !list.canScrollForward, byUser)
                flinging = false
            }
        }
    }
    // Il video di Franz del 27/11 04:16: con la master al lavoro la chat riletta scendeva da sola, animata, anche sotto il dito fermo;
    // non da uno scorrimento nostro. Mentre si rilegge ogni «porta in vista» automatico sulla chat resta fermo (ChatFollow).
    val baseSpec = androidx.compose.foundation.gestures.LocalBringIntoViewSpec.current
    val debuggable = (androidx.compose.ui.platform.LocalContext.current.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    // Legata anche alla sessione: segue, dito e slancio sono stati suoi (remember(s.id)), e la lista resta la stessa.
    val holdSpec = remember(list, baseSpec, s.id) {
        object : androidx.compose.foundation.gestures.BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val d = baseSpec.calculateScrollDistance(offset, size, containerSize)
                if (d == 0f) return 0f
                val hold = ChatFollow.holdBringIntoView(follow, !list.canScrollForward, touching, flinging, android.os.SystemClock.uptimeMillis() - tapAt[0])
                if (debuggable) android.util.Log.d("ChatScorre", "porta in vista ${d.toInt()} px ${if (hold) "fermato" else "passa"} (segue $follow, dito $touching, slancio $flinging)")
                return if (hold) 0f else d
            }
        }
    }
    // Solo nelle build di debug: ogni spostamento della chat senza dito né slancio, per trovare chi la muove se il salto torna.
    if (debuggable) LaunchedEffect(list, s.id) {
        androidx.compose.runtime.snapshotFlow { list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset }.collect { (i, o) ->
            if (!touching && !flinging) android.util.Log.d("ChatScorre", "chat a $i/$o senza dito (segue $follow, in corso ${list.isScrollInProgress})")
        }
    }
    // Il dito che risale la chat la stacca dal fondo subito, non quando lo scorrimento si ferma (Franz, 10/10 08:18: «lo
    // scorrimento verso l'alto risulta problematico»): un testo arrivato fra un gesto e l'altro la riportava giù.
    val reading = remember(list) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                if (source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
                    userAt[0] = android.os.SystemClock.uptimeMillis()
                    if (available.y > 0f) follow = false
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    val listScope = androidx.compose.runtime.rememberCoroutineScope()
    val reasons = chat.associate { it.sent.id to it.reason }
    // Alla prima apertura, e quando arriva la prima pagina della conversazione vera, la chat parte dal fondo
    // (Franz, 30/09 22:55: «ancorato alla fine»).
    var retried by remember(s.id) { mutableStateOf<String?>(null) }
    var anchored by remember(s.id, feed != null) { mutableStateOf(false) }
    LaunchedEffect(chat.size, chat.lastOrNull()?.status, feed?.size, feed?.lastOrNull()) {
        if (chat.isEmpty() && feed.isNullOrEmpty()) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { list.layoutInfo.totalItemsCount }.first { it > 0 }
        if (!anchored) { list.scrollToEnd(); anchored = true; follow = true }
    }
    // Franz 27/11 15:17: niente arriva con un'animazione finché la chat non è ferma al suo posto (ancorata in fondo, finita l'apertura);
    // poi arriva solo quello che nasce da un turno visto aperto a chat ferma (StreamGate).
    var openingOver by remember(s.name) { mutableStateOf(false) }
    LaunchedEffect(s.name) {
        val t0 = androidx.compose.runtime.withFrameMillis { it }
        while (androidx.compose.runtime.withFrameMillis { it } - t0 < StreamGate.OPENING_MS) Unit
        openingOver = true
    }
    if (anchored && openingOver) streamGate.settle()
    if (s.state == SessionState.BUSY || s.state == SessionState.AWAITING) streamGate.working(s.turnStarted)
    // Ogni testo nuovo o più lungo in fondo (risposta, riga dal vivo, domanda): giù fino alla fine dell'ultima voce.
    LaunchedEffect(list, anchored) {
        if (!anchored) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { list.layoutInfo.totalItemsCount to list.canScrollForward }.collect { (n, below) ->
            if (ChatFollow.chase(follow, below, n, list.isScrollInProgress || streamGate.current?.running == true, touching)) list.scrollToEnd()
        }
    }
    // app-messaggio-master-effetto-27-11 (opzione E): la corsa della risposta che arriva (ArrivoRisposta.kt), in fondo alla chat; più in alto la
    // risposta compare al suo posto. Un dito sulla lista mostra subito tutto e la lascia al dito.
    val chatAlpha = remember(s.id) { androidx.compose.animation.core.Animatable(1f) }
    val reducedMotion = animationsOff()
    val arriving = streamGate.current
    LaunchedEffect(arriving) {
        val a = arriving ?: return@LaunchedEffect
        if (!a.running) return@LaunchedEffect
        a.job = coroutineContext[kotlinx.coroutines.Job]
        list.runArrival(a, follow && !touching, reducedMotion, chatAlpha)
    }
    LaunchedEffect(touching) { if (touching) streamGate.current?.takeIf { it.running }?.finish() }
    // Da Cerca: si caricano le pagine più vecchie finché la voce non c'è (al massimo 8), poi la chat la porta in vista con un lampo
    // giallo e smette di seguire la fine (app-cerca-pagina-03-11).
    var flash by remember(s.id) { mutableStateOf<String?>(null) }
    var olderTries by remember(focus) { mutableIntStateOf(0) }
    LaunchedEffect(flash) { if (flash != null) { kotlinx.coroutines.delay(2_200); flash = null } }
    LaunchedEffect(focus, groupedFeed?.size, more) {
        val f = focus ?: return@LaunchedEffect
        follow = false
        val at = turnRows?.let { r -> it.pixelbox.cmwatch.rules.ChatTurns.rowOfEntry(r, f) } ?: -1
        when {
            at >= 0 -> {
                list.animateScrollToItem(at + if (more) 1 else 0, -list.layoutInfo.viewportSize.height / 4)
                flash = f; onFocused()
            }
            more && olderTries < 8 -> { olderTries++; onOlder() }
            groupedFeed != null && !loadingFeed -> onFocused()
        }
    }
    // app-trova-messaggi-20-11 (Franz 21:12, «ok A»): il salto fra i miei messaggi. Le fermate sono le richieste dei turni (MineJump); il
    // salto porta il messaggio in vista e lo accende col lampo ambra di Cerca; si comincia dall'ultimo. Arrivati al più vecchio con pagine
    // prima, la freccia su le carica e prosegue.
    var jumping by remember(s.id) { mutableStateOf(false) }
    var jumpAt by remember(s.id) { mutableStateOf<String?>(null) }
    var jumpOlder by remember(s.id) { mutableStateOf(false) }
    val stops = remember(turnRows) { turnRows?.let { r -> it.pixelbox.cmwatch.rules.MineJump.stops(r) }.orEmpty() }
    val jumpScope = rememberCoroutineScope()
    val jumpTo: (it.pixelbox.cmwatch.rules.MineJump.Stop) -> Unit = { st ->
        follow = false; jumpAt = st.flash; flash = st.flash
        jumpScope.launch { list.animateScrollToItem(st.row + if (more) 1 else 0, -list.layoutInfo.viewportSize.height / 4) }
    }
    val jump: (Int) -> Unit = { dir ->
        val first = stops.firstOrNull()?.flash
        if (dir < 0 && jumpAt != null && jumpAt == first && more) { jumpOlder = true; onOlder() }
        else it.pixelbox.cmwatch.rules.MineJump.step(stops, jumpAt, dir)?.let(jumpTo)
    }
    LaunchedEffect(stops) {
        if (!jumpOlder) return@LaunchedEffect
        val n = it.pixelbox.cmwatch.rules.MineJump.step(stops, jumpAt, -1)
        if (n != null && n.flash != jumpAt) { jumpOlder = false; jumpTo(n) }
    }
    // Dopo «Riprova», finito il carico, la chat scorre fino alla voce mandata (Franz 31/10 16:10), anche se nel frattempo è arrivato altro.
    val retriedStatus = retried?.let { r -> chat.firstOrNull { it.sent.id == r }?.status ?: groupedFeed?.firstNotNullOfOrNull { i -> (i as? ChatFeed.Item.Mine)?.takeIf { it.sent.id == r }?.status } }
    LaunchedEffect(retried, retriedStatus) {
        val r = retried ?: return@LaunchedEffect
        if (retriedStatus !in listOf(ChatRules.Status.SENT, ChatRules.Status.DELIVERED, ChatRules.Status.QUEUED, ChatRules.Status.WORKING, ChatRules.Status.DONE)) return@LaunchedEffect
        val at = turnRows?.indexOfFirst { t -> (((t as? it.pixelbox.cmwatch.rules.ChatTurns.Row.Turn)?.request) as? ChatFeed.Item.Mine)?.sent?.id == r } ?: -1
        follow = false
        if (at >= 0) list.animateScrollToItem(at + if (more) 1 else 0) else list.scrollToEnd(animate = true)
        retried = null
    }
    // Le citazioni della trascrizione stanno con la sessione, sopra il suo campo (app-citazione-trascrizione-07-11). Nella bozza della
    // sessione come il testo (app-citazione-sparisce-04-12): tenute nella scheda sparivano quando la scheda si rifaceva.
    val ownQuotes = remember(s.id) { QuoteDraft() }
    val quoteDraft = quoteStart ?: quotes ?: ownQuotes
    // app-cita-cursore-28-12: citando si sta leggendo quel punto, non il fondo; quando sale la tastiera resta in vista.
    val listTop = remember(list) { floatArrayOf(0f) }
    val quotedSeen = remember(quoteDraft) { intArrayOf(quoteDraft.added) }
    LaunchedEffect(quoteDraft, quoteDraft.added) {
        if (quoteDraft.added == quotedSeen[0]) return@LaunchedEffect
        quotedSeen[0] = quoteDraft.added
        quoteDraft.readAt?.let { y -> follow = false; list.keepInView(y - listTop[0]) }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalQuoteDraft provides quoteDraft) {
    // Contratto 1.72: una scatola attorno alla scheda, perché la vista «Modifiche» le stia sopra (nella colonna, sul tablet).
    // Gruppo 2: Alt+1…5 sceglie la scheda ed Esc chiude la tendina, col fuoco in questa sessione (il campo, di solito).
    Box(Modifier.fillMaxSize().then(if (barOn) Modifier.iconRowKeys(SessionTabs.ORDER.map { k -> k.id }, pickTab, if (shadeOpen) closeTab else null) else Modifier)) {
    // Vola come pagina solo la sessione aperta, non la home (app-scorrimento-prima-sessione-09-11, video di Franz 10/11 09:37): con
    // la master la home del telefono è la sua scheda, con la stessa chiave della card della master in «Ti aspettano». Richiudendo
    // una sessione la home intera volava verso quella card: se ne vedeva solo la cima nel riquadro della card, il resto nero.
    Column((if (home == null) Modifier.fly("card-${s.id}", page = true) else Modifier).fillMaxSize().background(LocalPageBg.current ?: Cm.bg).then(if (grid) Modifier.dotGrid() else Modifier)) {
        if (home == null) androidx.compose.runtime.CompositionLocalProvider(LocalHeadMore provides moreMenu) { appBar?.invoke() }
        // app-posizioni-sistema-27-11 gruppo 4: la testata della home resta, col menu ≡, anche col foglio della master a tutta altezza
        // (prima rientrava mentre la master saliva a tutto schermo); dal gruppo 6 anche sul tablet.
        else appBar?.invoke()
        val ime = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
        // Tutto quello che sta sopra il campo in una sessione: barra, intestazione, avviso, conversazione, consigli.
        val masterVoice = home != null && LocalMasterLook.current.voice
        // Contratto 1.37: oltre il 60 % di contesto, a sessione ferma, la proposta «handoff, poi /clear»; chiusa torna a 70 e 80. Dal
        // 16/11 è una pillola nella riga dei riquadri sopra il campo (app-riquadri-chiusi-16-11).
        var ctxDismissed by rememberSaveable(s.name) { mutableStateOf<Int?>(null) }
        val nudge = if (home != null && homeOpen) null else it.pixelbox.cmwatch.rules.ContextActions.nudge(s, ctxDismissed)
        val goHandoff = actions.handoff
        val sb2 = LocalSessionBoxes.current
        val chatArea: @Composable ColumnScope.() -> Unit = { androidx.compose.runtime.CompositionLocalProvider(LocalVoiceAccent provides masterVoice, LocalBubble provides (if (home != null) MasterHighest else if (V3.day && LocalPageBg.current != null) V3.S3 else null)) {
            // Fissa sopra la chat e compatta (Franz, 30/09 22:01: scorreva con la chat ed era troppo grande).
            bar?.invoke()
            // Nella chat della master, mentre rileggi più su, la testata rientra come le barre che si comprimono del Material 3
            // Expressive, e torna quando sei in fondo (Franz, 06/10 22:27).
            if (header && barOn) StatusBarRow(
                tabCounts, tab, pickTab, model = ModelText.short(model) ?: stringResource(R.string.model_title), effort = effort, quota = accountQuota,
                ctx = s.context?.takeIf { s.state != SessionState.GONE }, bg = if (inSheet) MasterHigh else LocalPageBg.current ?: Cm.bg,
                more = if (appBar == null) moreMenu else null,
                // app-testata-spazi-28-11: nel foglio della master i margini e gli spazi della sua testata.
                sheet = inSheet,
            )
            else if (header && !inSheet) androidx.compose.animation.AnimatedVisibility(
                visible = home == null || follow,
                enter = androidx.compose.animation.expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + androidx.compose.animation.fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = androidx.compose.animation.shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + androidx.compose.animation.fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
            ) {
                SheetHeader(
                    s, now, choices, canTune, actions, showTerminal = feed == null, model = model, effort = effort, modelNext = modelNext, effortNext = effortNext, bg = if (home != null) MasterHigh else LocalPageBg.current ?: Cm.bg,
                    canExit = slash?.contains("exit") == true && s.state != SessionState.GONE, quota = accountQuota, lead = headerLead, notesInHeader = notesInHeader,
                    onChanges = if (actions.changes != null) ({ changesOpen = true }) else null,
                )
            }
            // app-riquadri-chiusi-16-11 (Franz 16/11 20:02): i riquadri della sessione in una riga di pillole col numero, aperti al tocco;
            // da solo si apre soltanto «Per te» con una voce che aspetta. Lo stato resta per sessione; un riquadro aperto prende la riga.
            // Gli avvisi (--bg, contratto 1.146, e la nota di Claude Code) stanno in una pillola sola, col loro numero.
            val sb = LocalSessionBoxes.current
            val heads = LocalHeadsUp.current?.let { a -> it.pixelbox.cmwatch.rules.HeadsUpNote.visible(s, a.dismissed) }
            val notesN = (if (it.pixelbox.cmwatch.rules.BgSession.warns(s)) 1 else 0) + (if (heads != null) 1 else 0)
            if (!tabsOn && !inSheet && (perTe != null || results != null || elsewhere != null || notesN > 0)) RiquadriRow(Modifier.padding(top = 6.dp)) {
                perTe?.invoke()
                if (notesN > 0) ChatBlock(
                    BlockIcon.WARN, stringResource(R.string.box_notes), notesN, null, sb.isOpen(s.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.AVVISI),
                    { sb.toggle(s.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.AVVISI) }, amber = true, tag = "chat-avvisi", pill = true,
                ) { Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { BgNoteRow(s); HeadsUpNoteRow(s, now) } }
                elsewhere?.let { a ->
                    val waiting = a is it.pixelbox.cmwatch.rules.Elsewhere.Waiting
                    ChatBlock(
                        if (waiting) BlockIcon.WINDOWS else BlockIcon.FLAG, stringResource(R.string.box_others), (a as? it.pixelbox.cmwatch.rules.Elsewhere.Waiting)?.sessions?.size ?: 1, null,
                        sb.isOpen(s.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.ALTRE), { sb.toggle(s.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.ALTRE) },
                        amber = waiting, tag = "chat-altre", pill = true,
                    ) { ElsewherePill(a, onElsewhere, onElsewhereDismiss) }
                }
                results?.invoke()
            }
            // Nascosto mentre si scrive (con la tastiera la chat e la barra non avrebbero spazio) e mentre si rilegge; mai più
            // alto di 300 dp, con lo scorrimento dentro (revisione finale 02/10).
            top?.let { block ->
                androidx.compose.animation.AnimatedVisibility(visible = follow && !ime) {
                    Box(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) { block() }
                }
            }
            // La conversazione arriva in dissolvenza (osservazioni del 03/10, transizione 5): mentre si carica la rotella, poi la
            // lista entra in 150 ms invece di comparire a pezzi. Con le animazioni spente, subito.
            val feedOff = animationsOff()
            // Chat e box dei Prossimi si dividono quello che resta dopo il campo, che si misura prima e resta intero: prima il
            // box, che se non ci sta scorre dentro, poi la chat (segnalazione del 09/10 20:38: sul tablet, con la tastiera
            // aperta, il box schiacciava il campo e non si vedeva cosa si scriveva).
            Column(Modifier.weight(1f).fillMaxWidth()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
            androidx.compose.animation.AnimatedContent(
                feed == null && loadingFeed, Modifier.fillMaxSize(), label = "feed",
                transitionSpec = {
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(if (feedOff) 0 else 150)) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(if (feedOff) 0 else 100))
                },
            ) { waiting ->
            if (waiting) Box(Modifier.fillMaxSize().padding(vertical = 32.dp), contentAlignment = Alignment.TopCenter) {
                CircularWavyProgressIndicator(color = Cm.actionIcon)
            } else ZoomedText { androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides holdSpec) { LazyColumn(
                // Finché la chat non è ancorata in fondo non si disegna (app-scorrimento-prima-sessione-09-11, telefono di Franz
                // 09/11 23:02): la conversazione vera arriva col dito ancora sulla pagina, l'ancora riparte e il primo fotogramma
                // mostrava l'inizio («Carica i messaggi precedenti») prima dell'ultimo messaggio.
                // Negli snapshot fermi gli effetti non girano e la chat non si ancora: lì si disegna com'è.
                Modifier.fillMaxSize().then(if (still) Modifier else Modifier.graphicsLayer { alpha = if (!anchored && (chat.isNotEmpty() || !feed.isNullOrEmpty())) 0f else chatAlpha.value }).onGloballyPositioned { c -> listTop[0] = c.positionInRoot().y }.nestedScroll(reading)
                    // Un tasto con il fuoco nella chat (tastiera del tablet o del Chromebook) conta come un tocco: il fuoco che scende fra le
                    // voci le porta in vista anche mentre si rilegge (app-scroll-master-lavoro-27-11).
                    .onPreviewKeyEvent { tapAt[0] = android.os.SystemClock.uptimeMillis(); false }.pointerInput(Unit) {
                    // Il dito sulla lista, osservato senza prenderlo: la lista resta sua al primo gesto.
                    awaitEachGesture {
                        val first = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        touching = true
                        var far = 0f
                        do {
                            val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            e.changes.firstOrNull { c -> c.id == first.id }?.let { c -> far = maxOf(far, (c.position - first.position).getDistance()) }
                        } while (e.changes.any { c -> c.pressed })
                        touching = false
                        if (list.isScrollInProgress) flinging = true
                        else {
                            follow = ChatFollow.afterRelease(!list.canScrollForward)
                            if (far < viewConfiguration.touchSlop) tapAt[0] = android.os.SystemClock.uptimeMillis()
                        }
                    }
                }, state = list,
                // Con il controller in vista, in fondo lo spazio per leggere l'ultimo messaggio sopra di lui; con un box sopra il
                // campo il controller ha la sua nicchia sotto il box, e qui basta il margine.
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp + if (niche || docked) 0.dp else readingRoom()), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (feed != null) {
                    if (more) item(key = "older") {
                        TextButton(onClick = { follow = false; onOlder() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.load_older), color = Cm.actionIcon) }
                    }
                    // Un turno per riga (app-chat-scheda-unica-13-11): la richiesta a fumetto e, sotto, la scheda della sessione.
                    val grouped = groupedFeed.orEmpty()
                    val rows = turnRows.orEmpty()
                    val newsFrom = ChatNews.firstNew(grouped, seenAt)?.let { i -> it.pixelbox.cmwatch.rules.ChatTurns.rowOf(rows, grouped[i]).takeIf { r -> r >= 0 } }
                    itemsIndexed(rows, key = { _, r -> it.pixelbox.cmwatch.rules.ChatTurns.key(r) }) { index, row ->
                        val k = it.pixelbox.cmwatch.rules.ChatTurns.key(row)
                        // Franz 27/11 15:17: entra con un'animazione solo quello che arriva a chat ferma: un messaggio mandato da qui, o quello
                        // della sessione quando la sessione lavora; quello che compare prima, anche a pezzi, è di prima.
                        val request = (row as? it.pixelbox.cmwatch.rules.ChatTurns.Row.Turn)?.request
                        val ready = streamGate.settled && (request is it.pixelbox.cmwatch.rules.ChatFeed.Item.Mine || streamGate.live)
                        Column(
                            Modifier.fillMaxWidth().cascadeIn(ChatNews.rank(index, rows.size), ready, cascaded, k, me = request != null)
                                .newsTint(newsFrom != null && index >= newsFrom, tinted, k),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                        if (index == newsFrom) NewsDivider()
                        when (row) {
                            is it.pixelbox.cmwatch.rules.ChatTurns.Row.Sep -> Box(Modifier.flashed(flash != null && row.item.entry.id == flash)) { SeparatorBar(row.item, now) }
                            is it.pixelbox.cmwatch.rules.ChatTurns.Row.Turn -> androidx.compose.runtime.CompositionLocalProvider(LocalStreamGate provides streamGate, LocalLiveStep provides liveStep) { TurnRow(
                                row, flash, focus, ttsMinChars, actions, reasonOf = { id -> reasons[id] }, onRetried = { r -> retried = r }, onEdit = { t -> draft = t },
                            ) }
                        }
                        }
                    }
                    if (newer) item(key = "newer") {
                        TextButton(onClick = { follow = false; onNewer() }, modifier = Modifier.fillMaxWidth().testTag("chat-successivi")) { Text(stringResource(R.string.load_newer), color = Cm.actionIcon) }
                    }
                    // A chat già piena la rotella non c'è: una riga sottile dice da quanto la lettura aspetta il PC, o che la copia
                    // a schermo è più vecchia dell'ultima attività e si sta aggiornando.
                    val waitSecs = ChatFeed.waitingPc(true, waitingSince, waitClock.value)
                    if (waitSecs != null || updating) {
                        item(key = "waiting-pc") {
                            Text(
                                if (waitSecs != null) stringResource(R.string.chat_waiting_pc, waitSecs) else stringResource(R.string.chat_updating),
                                style = MaterialTheme.typography.bodySmall, color = Cm.text2,
                                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                } else if (loadingFeed) {
                    item(key = "loading") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                            CircularWavyProgressIndicator(color = Cm.actionIcon)
                        }
                    }
                } else {
                    // Una conversazione appena nata (dal vivo 03/10 16:37: claude-master ripartita con «Sessione nuova»): senza una
                    // riga la pagina sembrava rotta.
                    if (chat.isEmpty() && s.outcome == null && s.question == null && s.state != SessionState.BUSY && s.state != SessionState.AWAITING) item(key = "empty") {
                        Text(
                            stringResource(R.string.chat_empty), style = MaterialTheme.typography.bodyMedium, color = Cm.text2,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                    items(chat, key = { "c-" + it.sent.id }) { row ->
                        ChatTurn(row, ttsMinChars, actions, onRetried = { r -> retried = r }, onEdit = { draft = it }, onResend = { actions.send(PhonePrimary.Target.PROMPT, it) })
                    }
                    // L'esito di un turno partito dal PC, che nessun messaggio del telefono ha agganciato.
                    s.outcome?.takeIf { o -> chat.none { it.sent.outcomeFull == o.full } }?.let { o ->
                        item(key = "outcome") { ClaudeBubble(o.full, o.at, ttsMinChars, actions.speak, sessions = actions.sessions, onOpenSession = actions.openSession) }
                    }
                }
                // Che cosa sta facendo, come la riga dell'app nativa: asterisco, tempo del turno, strumento o pensiero.
                if (s.state == SessionState.BUSY || s.state == SessionState.AWAITING) item(key = "live") { androidx.compose.runtime.CompositionLocalProvider(LocalLiveStep provides liveStep) { ActivityLine(s, now, lastTool) } }
                // La domanda dopo la chat, sopra la barra: il suo bottone pieno resta in vista (revisione 30/09).
                s.question?.let { q ->
                    item(key = "q-" + q.id) {
                        QuestionCard(q, holdHint, onHold = { holdHint = true }, actions)
                    }
                }
                quotaLimit?.let { e -> item(key = "quota-" + e.key) { QuotaLimitCard(e, passTargets, onQuotaRoute) } }
                turnFailed?.let { e -> item(key = "failed-" + e.key) { TurnFailedCard(e, onContinue) } }
                // Contratto 1.55: risolta al PC, resta qualche minuto invece di sparire.
                if (s.question == null) s.resolved?.let { r ->
                    item(key = "resolved-" + r.id) {
                        MarkedText(
                            StateIcons.done, stringResource(R.string.question_resolved_terminal, it.pixelbox.cmwatch.rules.QuestionRules.optionText(r.text)),
                            Cm.text2, MaterialTheme.typography.bodyMedium, maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        )
                    }
                }
                // Solo i comandi dell'utente: le letture delle schermate non diventano righe «non consegnato».
                pending.filter { it.cmd.session == s.id || it.cmd.session == s.name }
                    .filter { it.cmd.op !in PASSIVE_OPS }
                    .filter { it.status == PendingStatus.FAILED && chat.none { c -> c.sent.id == it.cmd.id } }
                    .forEach { p ->
                        item(key = "p-" + p.cmd.id) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.not_delivered), color = Cm.goneDim, modifier = Modifier.weight(1f))
                                TextButton(onClick = { actions.retry(p.cmd.id) }) { Text(stringResource(R.string.retry), color = Cm.actionIcon) }
                            }
                        }
                    }
            } } }
            }
            // «Torna all'ultimo messaggio» (Franz, 10/10 08:18: «avevamo deliberato un tasto per tornare in diretta, ma non l'ho
            // mai visto»): c'è mentre rileggi più su; il tocco scende in fondo e la chat torna a seguire.
            val behind by remember(list) { derivedStateOf { list.canScrollForward } }
            // Voce 1 di app-animazioni-seconde-26-11 (Messaggio che entra): mentre leggi più in alto i turni arrivati dopo l'ultimo che si
            // conosceva si contano, e il tasto per tornare in fondo diventa «N nuovi ↓»; in fondo il conto riparte. I turni più vecchi
            // caricati in cima non contano.
            var unseen by remember(s.id) { androidx.compose.runtime.mutableIntStateOf(0) }
            var lastTurn by remember(s.id) { mutableStateOf<String?>(null) }
            val turnKeys = turnRows.orEmpty().map { r -> it.pixelbox.cmwatch.rules.ChatTurns.key(r) }
            LaunchedEffect(turnKeys.lastOrNull(), follow, behind) {
                val end = turnKeys.lastOrNull()
                val prev = lastTurn
                if (follow && !behind) unseen = 0
                else if (prev != null && end != prev) { val k = turnKeys.indexOf(prev); if (k >= 0) unseen += turnKeys.size - 1 - k }
                lastTurn = end
            }
            // app-fumetto-menu-file-25-11 (Franz 25/11 12:30): il tasto dei miei messaggi non galleggia più qui, è l'ultima voce del +.
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 12.dp + if (niche || docked) 0.dp else readingRoom()),
                horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            androidx.compose.animation.AnimatedVisibility(
                // Sul punto di un risultato con voci più nuove il tasto c'è anche in fondo alla pagina e porta all'ultima vera.
                visible = ((!follow && behind) || newer) && feed != null,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.8f),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(targetScale = 0.8f),
            ) {
                androidx.compose.material3.SmallFloatingActionButton(
                    onClick = {
                        if (newer) onLatest()
                        follow = true
                        listScope.launch { list.scrollToEnd(animate = true) }
                    },
                    containerColor = Cm.surfaceHigh, contentColor = Cm.actionIcon,
                ) {
                    val pill = it.pixelbox.cmwatch.rules.Animazioni.newPill(follow && !behind, unseen)
                    Row(Modifier.animateContentSize(CmMotion.spec(animationsOff())).padding(horizontal = if (pill) 12.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (pill) Text(pluralStringResource(R.plurals.chat_new_count, unseen, unseen), style = V3.Name.copy(fontSize = 14.sp), modifier = Modifier.padding(end = 6.dp))
                        Icon(Icons.Rounded.ArrowDownward, stringResource(R.string.to_latest))
                    }
                }
            }
            }
            // app-barra-stato-28-11 (Franz, «sotto spunta il testo»): sotto la barra di stato la conversazione sfuma in 12 dp, dal fondo della
            // pagina (o del foglio della master) al trasparente: il testo che le scorre sotto svanisce invece di tagliarsi a metà. Sopra la
            // conversazione e sotto la tendina; non prende i tocchi.
            if (barOn) Box(
                Modifier.fillMaxWidth().height(12.dp).background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(if (inSheet) MasterHigh else LocalPageBg.current ?: Cm.bg, androidx.compose.ui.graphics.Color.Transparent),
                    ),
                ),
            )
            // app-posizioni-sistema-27-11 gruppo 2: la tendina delle schede sopra la chat, fino alle Azioni e al campo, che restano in vista.
            // Il contenitore è Tendina; il contenuto di ogni sezione è quello di prima (pillole e riga dei dati).
            if (barOn) Tendina(shadeOpen, lastTab, closeTab, Modifier.matchParentSize(), bg = if (inSheet) MasterHigh else V3.Bg) {
                when (lastTab) {
                    SessionTabs.Key.MODIFICHE -> {
                        val load = actions.changes
                        if (load != null) androidx.compose.runtime.key(opened) { ChangesBody(s, load, start = changesShown, fill = false) }
                        else ShadeList {
                            val c = DiffRules.pill(s)
                            ShadeNone(if (c != null) pluralStringResource(R.plurals.changes_files, c.files, c.files) + " · " + DiffRules.counts(c.added, c.removed) else stringResource(R.string.changes_none_here))
                        }
                    }
                    SessionTabs.Key.DETTAGLI -> SessionDetailsBody(
                        s, now, choices, canTune, actions, model, effort, modelNext, effortNext, accountQuota, notesInHeader,
                        onCtx = if (canTune && choices != null && s.state != SessionState.GONE) ({ ctxOpen = true }) else null,
                    )
                    SessionTabs.Key.RISULTATI -> ShadeList { if (lavori != null) LavoriSession(lavori, s.name, s.worksRev, now, idle = !it.pixelbox.cmwatch.rules.Insieme.going(it.pixelbox.cmwatch.rules.Insieme.sessione(s, now)), onChatOpen = closeTab) else if (results != null) results() else ShadeNone(stringResource(R.string.results_none)) }
                    // app-header-altre-sessioni-02-12 (Franz 02/12 23:28, proposta E): le altre sessioni che ti aspettano, la più vecchia in alto, ognuna
                    // col suo Rispondi che la apre; senza, il turno finito altrove con Apri; senza niente, una riga.
                    SessionTabs.Key.ALTRE -> ShadeList {
                        if (elsewhere != null) OtherSessionsShade(elsewhere, actions.sessions, now) { n -> closeTab(); actions.openSession(n) }
                        else ShadeNone(stringResource(R.string.others_none))
                    }
                    else -> ShadeList {
                        perTe?.invoke()
                        if (tabNotes > 0) {
                            Text(stringResource(R.string.box_notes).uppercase(), style = MonoSmall.copy(color = V3.Tx2), modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                            val notesShape = RoundedCornerShape(14.dp)
                            Column(
                                Modifier.fillMaxWidth().tendinaRow(perTeCount + 1).clip(notesShape).background(V3.S1).border(1.dp, V3.Line, notesShape).padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) { BgNoteRow(s); HeadsUpNoteRow(s, now) }
                        }
                        if (perTe == null && tabNotes == 0) ShadeNone(stringResource(R.string.per_te_none))
                    }
                }
            }
            }
            // Il box «Prossimi» (variante A del 03/10 15:20, rivista il 04/10 20:21): sopra la barra con la sessione ferma,
            // anche scrivendo; il tocco porta la riga nel campo, accodata con «e poi» se c'è già testo, ↗ la manda subito a
            // campo vuoto. Si chiude a una riga, e resta chiuso finché non lo si riapre.
            // app-riquadri-chiusi-16-11: «Azioni» e l'avviso del contesto in una riga di pillole sopra il campo, aperte al tocco e
            // ricordate per sessione.
            val boxRow = if (idle) NextSteps.withCards(nextRow, stepsSplit.fresh) else emptyList()
            val stepsOn = boxRow.isNotEmpty() || stepsSplit.old.isNotEmpty()
            val nudgeOn = nudge != null && goHandoff != null
            if (bottomOn) {
                // Gruppo 3: le Azioni in chip sopra il campo, a campo vuoto o con un'azione già toccata (app-prossimi-concatenabili-01-12: le
                // altre si accodano con «e poi»), il chip del contesto per primo; mai mentre si salta fra i miei messaggi. La bozza si legge in
                // un derivato: la riga si ricompone solo quando compare o sparisce. Un'azione già nel campo non si accoda di nuovo.
                val rowOn by remember(draftHolder, azioni.size, chipCtx) { derivedStateOf { SessionBottom.rowShown(azioni.size, chipCtx != null, draftHolder.value, picked.isNotEmpty()) } }
                if (rowOn && !jumping) AzioniRow(
                    azioni, chipCtx, onPick = { x -> if (!NextSteps.inDraft(draft, x)) draft = NextSteps.append(draft, x, then) }, onHandoff = { goHandoff?.invoke() },
                    onDismiss = dismissStep, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp), picked = picked, onCard = openCard,
                )
            } else if (stepsOn || nudgeOn) RiquadriRow(Modifier.padding(top = 6.dp, bottom = 2.dp)) {
                if (stepsOn) PromptBox(
                    stringResource(R.string.next_steps), boxRow.map { PromptRow(it.text, it.text, direct = true, blocking = it.blocking, wid = it.wid) },
                    old = stepsSplit.old.map { PromptRow(it, it, direct = true, blocking = it in stepsBlocking) }, onDismiss = { r -> dismissStep(r.text) },
                    open = sb2.isOpen(s.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.AZIONI), onOpen = { _ -> sb2.toggle(s.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.AZIONI) },
                    draftBlank = draftBlank, pill = true,
                    onPick = { r -> r.wid?.let(openCard) ?: run { draft = NextSteps.append(draft, r.text, then) } },
                    onSend = { r -> actions.send(PhonePrimary.Target.PROMPT, r.text); follow = true },
                )
                if (nudgeOn) ChatBlock(
                    BlockIcon.LAYERS, stringResource(R.string.box_context), nudge!!, null, sb2.isOpen(s.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.CONTESTO),
                    { sb2.toggle(s.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.CONTESTO) }, amber = true, tag = "chat-contesto", pill = true, count = "${s.context ?: nudge}%",
                ) { ContextNudge(s.context ?: nudge, onGo = goHandoff!!, onDismiss = { ctxDismissed = nudge }, inBox = true) }
            }
            }
        } }
        // app-anello-angoli-28-11: dove il piede del foglio della master legge l'altezza del foglio, per l'anello attorno a tutti e due.
        val anello = remember { AnelloFoglio() }
        val masterLavora = it.pixelbox.cmwatch.rules.Rail.glyph(s) == it.pixelbox.cmwatch.rules.Rail.Glyph.BUSY
        if (home == null) { chatArea(); dock?.invoke() } else {
            // app-posizioni-sistema-27-11 gruppo 4 (B «Foglio»): la master è un foglio sopra la home (MasterSheetBox), riga · metà · intera;
            // alla riga prende il posto della barra di prima con la sua riga (`dock`), e il campo qui sotto resta fermo, con la bozza. La home
            // sta ferma sotto il foglio e lascia in fondo il posto della riga; alla riga il controller della lettura si posa sopra il foglio.
            // La conversazione (`chatArea`) è il corpo del foglio. Dal gruppo 6 anche sul tablet, nella colonna della home o a destra sopra
            // la plancia senza sessioni.
            val h = home
            MasterSheetBox(
                sheetAt ?: if (homeOpen) MasterSheet.Stop.ROW else MasterSheet.Stop.FULL, onSheet, Modifier.weight(1f).fillMaxWidth(), pull = homePull,
                under = {
                    // Il contenuto della home scorre da sé: il riepilogo è una lista «pigra» (transizione 4).
                    Column(Modifier.weight(1f).fillMaxWidth().homeFadeEnd(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        h({ draft = it }, { t -> actions.send(PhonePrimary.Target.PROMPT, t) })
                    }
                    if (homeOpen) ReadingSlot(s.name, overlay = true)
                },
                head = { androidx.compose.runtime.CompositionLocalProvider(LocalHeadMore provides sheetMore) { dock?.invoke() } },
                body = { chatArea() },
                // app-posizioni-sistema-27-11, prova 1447: a foglio fermo l'ultimo messaggio torna appena sopra il campo con una corsa breve,
                // se la si seguiva.
                onSettled = { if (follow) jumpScope.launch { list.scrollToEnd(animate = true) } },
                // app-bordo-foglio-28-11: il raggio del bordo gira attorno al foglio mentre la master lavora (il suo glifo «al lavoro»);
                // app-anello-angoli-28-11: lo disegna il piede qui sotto, attorno al foglio e al piede insieme.
                anello = anello,
            )
        }
        // Il posto del mini-controller sopra il campo, come il mini-player delle app di musica (Franz, 03/10 23:00); il
        // controller lo disegna `ReadingOverlayHost` sopra tutte le pagine. Con la tastiera aperta no: il campo ha la precedenza.
        val imeOpen = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
        // app-anello-angoli-28-11 (Franz 28/11 17:45): con la master come foglio, da qui al campo (le ricorrenti, il posto del controller della
        // lettura, il campo con l'avviso delle 5 ore) è il piede del foglio: a 8 dp dai lati e dal fondo, gli angoli in basso tondi, e l'anello
        // della master gira attorno a foglio e piede insieme (piedeFoglio). Fuori dalla home niente: i pezzi stanno nella pagina come prima.
        Column(if (home != null) Modifier.piedeFoglio(anello, masterLavora) else Modifier) {
        // Le azioni ricorrenti della master (Franz, 04/10 20:24; contratto 1.33). Chiuse non occupano righe: le apre il tasto
        // ⟳ nel campo (Franz, 04/10 23:55), e il pannello sta sopra il campo con gli stessi gesti dei Prossimi; si chiude
        // dall'intestazione o scegliendo un'azione. Una che aspetta un pezzo (`param`) va nel campo col cursore in fondo.
        if (boxes.recurringOpen && recurringRows.isNotEmpty()) PromptBox(
            stringResource(R.string.recurring), recurringRows,
            open = true, onOpen = { boxes.recurring(false) }, draftBlank = draftBlank,
            onPick = { r ->
                draft = NextSteps.append(draft, if (r.direct) r.text else r.text.trimEnd() + " ", then)
                boxes.recurring(false)
                if (!r.direct) fieldFocus?.target = s.name
            },
            onSend = { r -> boxes.recurring(false); actions.send(PhonePrimary.Target.PROMPT, r.text); follow = true },
            modifier = Modifier.padding(top = 6.dp),
        )
        // Il controller sta sopra la fine della conversazione, non in una fascia sua (Franz, 08/10 20:31: «elemento
        // sovrapposto, il resto mantiene i colori suoi»): qui solo il segno di dove posarlo, sopra il campo.
        // Con la home aperta il segno sta sopra la barra della master, non qui (Franz, 09/10 16:50: il controller la copriva
        // e la master non si apriva più).
        // Anche con la tastiera aperta: il controller resta e si posa sopra il campo, che sale con lei (Franz, 10/10 16:52:
        // «posiziona bene live quando apro tastiera»; senza il segno andava sul bordo della tastiera, sopra il campo).
        // app-player-sopra-campo-30-11 (Franz 30/11 14:56, «Sopra il campo»): nel foglio aperto della master il posto è vero, alto quanto il
        // controller, subito sopra il campo: niente resta coperto. Ai lati il controller sta a 12 dp dal bordo come il campo, sotto a 12 da lui
        // (READER_GAP_DP: i 10 sopra il campo più questi 2), con gli angoli concentrici al foglio. Il posto dice quanto il piede rientra dai lati
        // dello schermo: prima il controller lo prendeva per una pagina a metà scorrimento e restava in fondo allo schermo, sopra il campo.
        if (docked) ReadingSlot(
            s.name, Modifier.padding(top = 6.dp, bottom = (MasterSheet.READER_GAP_DP - COMPOSER_TOP_DP).dp),
            inset = MasterSheet.INSET_DP.dp, corner = MasterSheet.READER_CORNER_DP.dp,
        ) else if (home == null) {
            if (niche) Spacer(Modifier.height(readingRoom()))
            ReadingSlot(s.name, overlay = true)
        }
        // app-richiesta-in-vista-22-12 (Franz 22/12 17:34): la richiesta aperta resta qui, fuori dal trascritto che scorre, finché non si chiude.
        // La domanda ha già la sua carta in fondo al trascritto: la fascia c'è solo quando si è scorsi via da lì.
        InVistaBar(
            inVista.filter { p -> p.kind != it.pixelbox.cmwatch.rules.InVista.Kind.QUESTION || !follow }, now, onInVistaDone, onInVistaOpen,
            onMore = if (barOn) ({ pickTab(SessionTabs.Key.PERTE.id) }) else null,
            onQuestion = { follow = true; jumpScope.launch { list.scrollToEnd(animate = true) } },
        )
        if (home != null && LocalMasterLook.current.thread) MasterThread()
        if (jumping) MineJumpBar(
            it.pixelbox.cmwatch.rules.MineJump.position(stops, jumpAt), canUp = jumpAt != stops.firstOrNull()?.flash || more, canDown = jumpAt != stops.lastOrNull()?.flash,
            onUp = { jump(-1) }, onDown = { jump(+1) }, onClose = { jumping = false; jumpAt = null; jumpOlder = false; follow = true; jumpScope.launch { list.scrollToEnd(animate = true) } },
        ) else Composer(
            s, draftHolder, onDraft = { draft = it }, ops, canAttach, actions, onSent = { draft = ""; follow = true }, quota, phrases, canTonight, slash,
            toMaster = home != null, canAttachFiles = canAttachFiles, fieldSuggestion = if (inSheet) null else stepsBox.field,
            onRecurring = if (recurringRows.isEmpty()) null else ({ boxes.recurring(!boxes.recurringOpen) }), recurringOpen = boxes.recurringOpen,
            onMine = if (stops.isNotEmpty() && feed != null) ({ jumping = true; jumpAt = null; jump(-1) }) else null,
            oneLine = bottomOn,
        )
        }
    }
    // Contratto 1.72: la vista «Modifiche» sopra la sessione: sul telefono ne prende la pagina, sul tablet la colonna.
    val loadChanges = actions.changes
    if (changesOpen && loadChanges != null && !barOn) ChangesPanel(
        s, loadChanges, onClose = { changesOpen = false }, modifier = Modifier.fillMaxSize(), start = changesShown,
    )
    // Il foglio del contesto di prima (handoff, compatta, finestra più grande): dalla riga Contesto di Dettagli (app-barra-stato-28-11; prima
    // dall'anellino nel campo, gruppo 3).
    if (ctxOpen) s.context?.let { pct -> ContextSheet(pct, it.pixelbox.cmwatch.rules.ContextActions.wider(s.copy(model = model), choices), actions) { ctxOpen = false } }
    }
    }
}

/**
 * Il campo e la sua bozza, sincronizzati nei due versi: il testo che si vede nel campo è quello che parte (Franz 02/11 09:02, app-invio-dopo-clear-02-11).
 * La bozza cambia con l'id della sessione e con la domanda (dopo /clear, dopo un passaggio di consegne): il collettore scrive sempre in quella di adesso,
 * e il campo mostra quella di adesso. Prima il collettore teneva l'onDraft della prima composizione e scriveva nella bozza vecchia: Invia restava spento.
 */
@Composable
internal fun rememberDraftField(draftState: androidx.compose.runtime.State<String>, onDraft: (String) -> Unit): androidx.compose.foundation.text.input.TextFieldState {
    val draft = draftState.value
    val fieldState = androidx.compose.foundation.text.input.rememberTextFieldState(draft)
    val currentDraft by androidx.compose.runtime.rememberUpdatedState(draft)
    val write by androidx.compose.runtime.rememberUpdatedState(onDraft)
    LaunchedEffect(draftState, draft) { if (fieldState.text.toString() != draft) fieldState.setTextAndPlaceCursorAtEnd(draft) }
    LaunchedEffect(fieldState) {
        androidx.compose.runtime.snapshotFlow { fieldState.text.toString() }.collect { t -> if (t != currentDraft) write(t) }
    }
    return fieldState
}

/** Sopra il campo, dentro la sua barra: il lettore della voce agganciato sopra ne tiene conto (app-player-sopra-campo-30-11). */
private const val COMPOSER_TOP_DP = 10f

/**
 * La barra di scrittura (design 30/09, parti 1 e 7): sopra la tastiera, «+» per un'immagine, il tasto a destra.
 * L'immagine scelta resta in attesa sopra il campo, con la sua anteprima e la ×, e parte con Invia insieme al testo
 * (Franz, 30/09 22:03: prima partiva subito).
 */
@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun Composer(
    s: Session, draftState: androidx.compose.runtime.State<String>, onDraft: (String) -> Unit, ops: List<String>?, canAttach: Boolean, actions: SheetActions, onSent: () -> Unit,
    quota: QuotaWarning.Warn? = null, phrases: List<String> = emptyList(), canTonight: Boolean = false,
    slash: List<String>? = null,
    /** Il campo del riepilogo, che scrive alla master: «Scrivi alla master». */
    toMaster: Boolean = false,
    /** Contratto 1.28: il relay accetta file di qualunque formato. */
    canAttachFiles: Boolean = false,
    /** Il suggerimento del campo vuoto (`NextSteps.box`): il primo dei Prossimi, o il suggerito del terminale. */
    fieldSuggestion: String? = null,
    /** Il tasto ⟳ delle azioni ricorrenti della master nel campo; null senza azioni. */
    onRecurring: (() -> Unit)? = null, recurringOpen: Boolean = false,
    /** «Vai ai tuoi messaggi», l'ultima voce del + (app-fumetto-menu-file-25-11); null senza messaggi miei nella chat. */
    onMine: (() -> Unit)? = null,
    /**
     * Il destinatario su una riga sola, tagliato senza puntini (le sessioni e il foglio della master). app-barra-stato-28-11: l'anellino del
     * contesto del gruppo 3 è uscito dal campo, sta nella barra di stato; il campo torna largo per scrivere.
     */
    oneLine: Boolean = false,
    /** Contratto 1.37: «Salva una decisione» nel + della master. */
) {
    val draft = draftState.value
    // I pezzi citati dalla trascrizione partono con la risposta, in Markdown (app-citazione-trascrizione-07-11).
    val quoteDraft = LocalQuoteDraft.current
    var images by rememberSaveable(s.id) { mutableStateOf(listOf<Uri>()) }
    // clear ed exit svuotano o chiudono la sessione: prima si chiede (Franz, 02/10 11:12).
    var confirm by remember(s.id) { mutableStateOf<it.pixelbox.cmwatch.rules.Slash.Parsed?>(null) }
    val image = images.firstOrNull()
    // «@nome testo» dalla master va a un'altra sessione: la domanda di questa non lo ferma.
    val elsewhere = toMaster && images.isEmpty() && actions.sendToSession != null && it.pixelbox.cmwatch.rules.Mention.parse(draft, actions.sessions, s.name) != null
    // app-note-supervisor-01-01: la domanda accetta solo le sue voci. Il testo resta nel campo e sotto si legge perché «Invia» è spento.
    val locked = draft.isNotBlank() && images.isEmpty() && !elsewhere && PhonePrimary.locked(s)
    val base = PhonePrimary.composer(s, draft, ops, elsewhere)
    // Con un'immagine in attesa c'è sempre qualcosa da mandare, anche con il campo vuoto.
    val mode = if (image != null && base != PhonePrimary.Composer.REOPEN && base != PhonePrimary.Composer.SEND && base != PhonePrimary.Composer.SEND_TONAL)
        (if (PhonePrimary.button(s, "x") == PhonePrimary.Button.OPTION) PhonePrimary.Composer.SEND_TONAL else PhonePrimary.Composer.SEND) else base
    // Il campo della master sta sul fondo della master, velato di celeste e piatto (Celeste velato, Franz 06/10 21:23).
    // app-bordo-master-30-11 (Franz 30/11 11:35): nel piede del foglio la pillola sta a 12 dp dal bordo anche in fondo, come ai lati
    // (MasterSheet.FIELD_GAP_DP; prima 10), e gli angoli in basso del piede sono concentrici ai suoi (piedeFoglio).
    val bar = Modifier.fillMaxWidth().background(if (toMaster) MasterHigh else LocalPageBg.current ?: Cm.bg)
        .imePadding().padding(start = 12.dp, end = 12.dp, top = COMPOSER_TOP_DP.dp, bottom = if (toMaster) MasterSheet.FIELD_GAP_DP.dp else 10.dp)
    // app-filma-28-12: un filmato, dal + o incollato, passa dal suo foglio e parte da lì, col testo del campo; le immagini restano dove sono.
    val filmati = LocalFilmati.current?.takeIf { canAttachFiles && it.on() }
    val filmTarget = FilmTarget(it.pixelbox.cmwatch.mobile.Filmati.session(s.name), s.name, { draft }) { uri -> actions.attach(uri, quoteDraft?.take(draft) ?: draft.trim()); onSent() }
    // Contratto 1.65: anche una sessione chiusa ha il campo; scrivendo, Invia la riapre e le consegna il messaggio.
    Column(bar, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        quoteDraft?.let { QuoteChips(it) }
        quota?.let { w ->
            val can = draft.isNotBlank() && s.question == null && images.isEmpty()
            QuotaLine(w, draft.trim(), canDefer = can, canTonight = can && canTonight, actions, onDeferred = onSent, night = canTonight)
        }
        // Contratto 1.23: il prompt suggerito del terminale, solo per una sessione ferma: attenuato nel campo vuoto, come
        // dopo ❯ nel terminale, e «Usa» lo mette nel campo da ritoccare (design 01/10, variante C; prima era una pillola).
        val sug = fieldSuggestion?.takeIf { image == null }
        // Frasi rapide (piano 30/09, Task 6): stesse mosse del suggerito, solo senza una domanda aperta.
        if (phrases.isNotEmpty() && draft.isBlank() && image == null && s.question == null) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                phrases.forEach { p -> PhraseChip(p, onSend = { actions.send(PhonePrimary.Target.PROMPT, p); onSent() }, onEdit = { onDraft(p) }) }
            }
        }
        // Più immagini insieme (Franz, 30/09 23:04: l'ultima sostituiva la precedente), ognuna con la sua ×.
        if (images.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            images.forEach { uri ->
                Box {
                    UriThumb(uri, Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)))
                    SmallAction(Icons.Rounded.Close, stringResource(R.string.remove_image)) { images = images - uri }
                }
            }
        }
        // app-note-supervisor-01-01: un file di 0 byte si dice appena scelto, da dovunque arrivi, e non resta fra gli allegati.
        val picker = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(images) {
            if (images.isEmpty()) return@LaunchedEffect
            val empty = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { images.filter { u -> picker.contentResolver.isEmptyFile(u) }.associateWith { u -> picker.contentResolver.displayName(u) } }
            if (empty.isEmpty()) return@LaunchedEffect
            images = images - empty.keys
            val names = empty.values.toList()
            val text = if (names.size == 1) picker.getString(R.string.file_empty_named, names[0]) else picker.getString(R.string.files_empty_named, names.joinToString(", "))
            android.widget.Toast.makeText(picker, text, android.widget.Toast.LENGTH_LONG).show()
        }
        // Contratto 1.63: la scelta dell'ora di «Manda alle…»; un'ora passata vale domani.
        var pickTime by remember { mutableStateOf(false) }
        if (pickTime) actions.sendAt?.let { sendAt ->
            val tp = androidx.compose.material3.rememberTimePickerState(initialHour = (java.time.LocalTime.now().hour + 1) % 24, initialMinute = 0, is24Hour = true)
            AlertDialog(
                onDismissRequest = { pickTime = false }, containerColor = Cm.surface,
                title = { Text(stringResource(R.string.send_at_title, s.name)) },
                text = { androidx.compose.material3.TimePicker(tp) },
                confirmButton = {
                    TextButton(onClick = {
                        pickTime = false
                        sendAt(draft.trim(), it.pixelbox.cmwatch.rules.SendAt.epoch(java.time.LocalTime.of(tp.hour, tp.minute), java.time.ZonedDateTime.now()))
                        onSent()
                    }) { Text(stringResource(R.string.send_at_ok), color = Cm.actionIcon) }
                },
                dismissButton = { TextButton(onClick = { pickTime = false }) { Text(stringResource(R.string.cancel), color = Cm.text2) } },
            )
        }
        val send = {
            // Contratto 1.25: un testo che comincia con un comando consentito parte come comando, senza domanda aperta.
            val cmd = it.pixelbox.cmwatch.rules.Slash.parse(draft, slash)?.takeIf { images.isEmpty() && s.question == null }
            // «@nome testo» dalla master va a quella sessione, come prompt.
            val mention = if (toMaster && images.isEmpty()) it.pixelbox.cmwatch.rules.Mention.parse(draft, actions.sessions, s.name) else null
            val toSession = actions.sendToSession
            when {
                locked -> Unit
                mention != null && toSession != null -> { toSession(mention.first, mention.second); onSent() }
                cmd != null && it.pixelbox.cmwatch.rules.Slash.confirm(cmd.cmd) -> confirm = cmd
                cmd != null -> { actions.slash(cmd.cmd, cmd.args); onSent() }
                else -> {
                    // Più allegati in un messaggio solo, se il relay lo sa fare (Franz, 10/10 16:52: «ancora su 2 post»).
                    val many = actions.attachMany
                    val out = quoteDraft?.take(draft) ?: draft.trim()
                    if (images.size > 1 && many != null) many(images, out)
                    else if (images.isNotEmpty()) images.forEachIndexed { i, uri -> actions.attach(uri, if (i == 0) out else "") }
                    else PhonePrimary.target(s, draft)?.let { actions.send(it, out) }
                    images = emptyList()
                    onSent()
                }
            }
        }
        // Scrivendo «@» nella chat della master: le sessioni vive, con stato e attività; il tocco mette «@nome » nel campo.
        val mentionHints = if (toMaster && actions.sendToSession != null) it.pixelbox.cmwatch.rules.Mention.suggest(draft, actions.sessions, s.name) else emptyList()
        if (mentionHints.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            mentionHints.forEach { m ->
                AssistChip(
                    onClick = { onDraft("@${m.name} ") },
                    leadingIcon = { SessionBadge(m, 16.dp) },
                    label = { Text(listOfNotNull("@" + m.name, m.toolNote ?: m.tool).joinToString(" · "), maxLines = 1) },
                )
            }
        }
        // Scrivendo «/»: i comandi consentiti che cominciano così; il tocco li mette nel campo, pronti per gli argomenti.
        val slashHints = it.pixelbox.cmwatch.rules.Slash.suggest(draft, slash).takeIf { s.question == null }.orEmpty()
        if (slashHints.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            slashHints.forEach { c ->
                AssistChip(onClick = { onDraft("/$c ") }, label = { Text("/$c", fontFamily = V3.Mono) })
            }
        }
        // /exit passa dalla stessa domanda di ogni chiusura, col nome e lo stato (Franz, 06/10 12:25).
        confirm?.takeIf { it.cmd == "exit" }?.let { c -> CloseDialog(s, onDismiss = { confirm = null }, onConfirm = { confirm = null; actions.slash(c.cmd, c.args); onSent() }, onSave = actions.closeSave?.let { save -> { confirm = null; save(); onSent() } }) }
        confirm?.takeIf { it.cmd != "exit" }?.let { c ->
            AlertDialog(
                onDismissRequest = { confirm = null }, containerColor = Cm.surface,
                title = { Text(stringResource(R.string.slash_confirm_title, c.cmd, s.name)) },
                text = { Text(stringResource(R.string.slash_confirm_clear)) },
                confirmButton = { TextButton(onClick = { confirm = null; actions.slash(c.cmd, c.args); onSent() }) { Text(stringResource(R.string.slash_confirm_ok), color = Cm.actionIcon) } },
                dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel), color = Cm.text2) } },
            )
        }
        // Allegato e invio dentro il campo, centrati sulla sua altezza (Franz, 30/09 22:13).
        // Il margine destro del tasto si misura sull'altezza della barra a una riga (dal vivo 03/10 20:00: con il testo di
        // sistema più grande la barra cresce, e un margine fisso non era più uguale a quelli sopra e sotto).
        val density = androidx.compose.ui.platform.LocalDensity.current
        var lineH by remember { mutableIntStateOf(0) }
        // app-campo-pillola-29-12: l'altezza del campo e quella che si vede mentre cresce, per tenere i tasti in basso (CampoPillola).
        var fieldH by remember { mutableIntStateOf(0) }
        var seenH by remember { mutableIntStateOf(0) }
        var fieldW by remember { mutableIntStateOf(0) }
        // In un campo stretto (le colonne del tablet col carattere grande) il suggerimento accanto a «Usa» e all'invio andava
        // in frammenti di una parola: lì sta su una riga sua sopra il campo, intero, e il tocco lo mette nel campo.
        val narrow = fieldW > 0 && with(density) { fieldW.toDp() } < 320.dp
        if (narrow && sug != null) Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).handCursor().clickable { onDraft(sug) }.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(sug, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = Cm.stale, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.suggestion_use), color = Cm.actionIcon, style = MaterialTheme.typography.labelLarge)
        }
        val inField = sug.takeIf { !narrow }
        // Scorrendo da una sessione all'altra il cursore segue la pagina che si vede (Franz, 04/10 20:53): chi scorre chiede
        // il fuoco per questa sessione (`FieldFocus.target`), il campo lo prende appena c'è.
        val fieldFocus = LocalFieldFocus.current
        val focusReq = remember { FocusRequester() }
        if (fieldFocus != null) LaunchedEffect(fieldFocus.target) {
            if (fieldFocus.target == s.name) { fieldFocus.target = null; runCatching { focusReq.requestFocus() } }
        }
        // Il testo messo nel campo da fuori («Usa», una riga dei box) porta il cursore in fondo, pronto per continuare.
        // Il campo a stato (TextFieldState): riceve anche immagini e file incollati, dalla tastiera o trascinati da un'altra
        // app (Franz, 05/10 22:29), che vanno fra gli allegati come dal +. La bozza resta sincronizzata nei due versi.
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val fieldState = rememberDraftField(draftState, onDraft)
        QuoteTakesField(quoteDraft, fieldState, focusReq)
        // Voce 6a (Suggerimento nel campo), col moto fedele di GhostHop.kt: preso con «Usa», le lettere vere del suggerimento, sopra il
        // campo, passano dal grigio al colore pieno e fanno un piccolo salto da sinistra a destra; intanto il testo del campo è
        // trasparente, poi torna lui. Con le animazioni spente è subito pieno.
        var hop by remember { mutableStateOf<String?>(null) }
        var leadW by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        var trailW by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        val tookOff = animationsOff()
        val take = { x: String -> onDraft(x); if (!tookOff) hop = x }
        val baseStyle = androidx.compose.material3.LocalTextStyle.current
        // La riga sola è quella misurata; finché non si è vista (il campo si apre già con una bozza di più righe) la stima del testo più i
        // 16 dp sopra e sotto, almeno 56. Oltre una riga e mezza il campo ne ha di più.
        val textH = with(density) { if (baseStyle.lineHeight.isSp) baseStyle.lineHeight.toPx() else 0f }
        val oneLineH = with(density) { maxOf(56.dp.toPx(), textH + 32.dp.toPx()).roundToInt() }
        val oneLineMax = with(density) { maxOf(57.dp.toPx(), textH * 1.5f + 32.dp.toPx()) }
        val rowDp = with(density) { (if (lineH > 0) lineH else oneLineH).toDp() }.value
        val low = Modifier.offset { androidx.compose.ui.unit.IntOffset(0, if (fieldH == 0) 0 else it.pixelbox.cmwatch.rules.CampoPillola.inBasso(seenH.toFloat(), fieldH.toFloat(), lineH.toFloat()).roundToInt()) }
        // Il suggerimento attenuato resta un'indicazione: un tocco nel campo vuoto ci entra e basta, lo mette nel campo solo
        // «Usa» (sugg-focus, Franz 26/10 19:56: la superficie che lo accettava al tocco copriva tutto il campo vuoto).
        OutlinedTextField(
            state = fieldState, lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
            textStyle = if (hop != null) baseStyle.copy(color = androidx.compose.ui.graphics.Color.Transparent) else baseStyle,
            // app-bordo-foglio-28-11: il bordo della master non sta più qui ma attorno al suo foglio (MasterSheetBox).
            modifier = Modifier.fillMaxWidth().onSizeChanged { seenH = it.height }.promptHeight()
                .onSizeChanged { if (it.height <= oneLineMax) lineH = it.height else if (lineH == 0) lineH = oneLineH; fieldH = it.height; fieldW = it.width }
                .ghostHop(
                    hop, baseStyle.copy(color = Cm.text), Cm.stale, Cm.text,
                    // La posizione del testo nel campo Material 3: 16 dp senza icona davanti, dopo l'icona (almeno 48 dp) più 4; a destra
                    // l'area dell'icona dietro (almeno 48 dp) più 4; in alto 16.
                    start = with(androidx.compose.ui.platform.LocalDensity.current) { if (leadW > 0) maxOf(leadW.toFloat(), 48.dp.toPx()) + 4.dp.toPx() else 16.dp.toPx() },
                    top = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() },
                    width = with(androidx.compose.ui.platform.LocalDensity.current) { (fieldW - (if (leadW > 0) maxOf(leadW.toFloat(), 48.dp.toPx()) + 4.dp.toPx() else 16.dp.toPx()) - maxOf(trailW.toFloat(), 48.dp.toPx()) - 4.dp.toPx()).toInt() },
                ) { hop = null }
                .contentReceiver { content ->
                    if (!canAttach) return@contentReceiver content
                    content.consume { item ->
                        val u = item.uri ?: return@consume false
                        val mime = ctx.contentResolver.getType(u).orEmpty()
                        if (!mime.startsWith("image/") && !canAttachFiles) return@consume false
                        if (filmati != null && it.pixelbox.cmwatch.rules.Filmato.isFilm(mime, u.lastPathSegment)) { filmati.add(filmTarget.key, listOf(u), FilmFrom.OTHER); return@consume true }
                        images = (images + u).distinct().take(MAX_IMAGES)
                        true
                    }
                }
                .focusRequester(focusReq)
                .onFocusChanged { f -> fieldFocus?.let { ff -> if (f.isFocused) ff.owner = s.name else if (ff.owner == s.name) ff.owner = null } }
                // Il tablet (pezzo 6): con la tastiera fisica Invio manda e Maiusc+Invio va a capo; la tastiera dello schermo
                // resta com'è (il suo Invio arriva da un dispositivo virtuale, o come testo).
                .onPreviewKeyEvent { e ->
                    val enter = e.key == androidx.compose.ui.input.key.Key.Enter || e.key == androidx.compose.ui.input.key.Key.NumPadEnter
                    if (!enter || e.nativeKeyEvent.device?.isVirtual != false || e.isShiftPressed || e.isCtrlPressed || e.isAltPressed) return@onPreviewKeyEvent false
                    if (e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown && (mode == PhonePrimary.Composer.SEND || mode == PhonePrimary.Composer.SEND_TONAL)) send()
                    true
                },
            placeholder = {
                if (inField != null) Text(inField, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = Cm.stale, maxLines = 5)
                // Il destinatario esplicito, «Scrivi a fable-director» (osservazioni del 03/10). Gruppo 3: accanto all'anellino resta su una
                // riga, tagliato senza puntini, invece di andare a capo.
                else Text(
                    when { s.question?.let { q -> it.pixelbox.cmwatch.rules.VociAssenti.type(q) } == true -> stringResource(R.string.answer_free); toMaster -> stringResource(R.string.master_placeholder); else -> stringResource(if (it.pixelbox.cmwatch.rules.Preposition.ad(s.name)) R.string.write_to_ad else R.string.write_to, s.name) },
                    maxLines = if (oneLine) 1 else 2, softWrap = !oneLine, overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                )
            },
            // app-campo-pillola-29-12: una pillola concentrica al tasto di destra, per la master e per le sessioni; 28 dp con la riga da 56.
            shape = RoundedCornerShape(it.pixelbox.cmwatch.rules.CampoPillola.raggio(rowDp).dp),
            // app-bordo-foglio-28-11: il campo della master è la pillola delle sessioni (l'anello e il raggio corrono attorno al suo foglio);
            // resta il cursore nel corallo di Claude.
            colors = if (toMaster) androidx.compose.material3.OutlinedTextFieldDefaults.colors(cursorColor = Cm.modelOpus)
            else androidx.compose.material3.OutlinedTextFieldDefaults.colors(),
            // Le azioni ricorrenti della master stanno nel menu del + (Franz, 05/10 07:27: il ⟳ nel campo stringeva troppo).
            leadingIcon = if (canAttach || onRecurring != null || onMine != null) ({
                // Anche il + è concentrico alla pillola: il suo tasto è da 48, col centro a mezza riga dal bordo.
                Box(low.onSizeChanged { leadW = it.width }.padding(start = (rowDp / 2 - 24f).coerceAtLeast(0f).dp)) { AttachButton(files = canAttachFiles, attach = canAttach, onRecurring = onRecurring, onMine = onMine, film = filmTarget) { picked -> images = (images + picked).distinct().take(MAX_IMAGES) } }
            }) else null,
            trailingIcon = { Row(low.onSizeChanged { trailW = it.width }, verticalAlignment = Alignment.CenterVertically) {
                // Il promemoria «Invio manda» con la tastiera fisica non c'è più (Invio manda sempre, Maiusc+Invio va a capo).
                if (inField != null && draft.isBlank()) TextButton(onClick = { take(inField) }) { Text(stringResource(R.string.suggestion_use), color = Cm.actionIcon) }
                val filled = IconButtonDefaults.filledIconButtonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary)
                // Il cerchio concentrico all'estremità della barra (segnalazione 03/10 19:18, come ChatGPT): 40 dp nella barra da 56,
                // quindi 8 dp sopra, sotto e a destra.
                val endPad = it.pixelbox.cmwatch.rules.CampoPillola.distanza(rowDp).dp
                val size = Modifier.padding(end = endPad).size(40.dp).handCursor()
                // Contratto 1.63: «Manda alle…» accanto a Invia, con un testo nel campo e senza allegati.
                val sendAt = actions.sendAt
                if (sendAt != null && draft.isNotBlank() && images.isEmpty() && (locked || mode == PhonePrimary.Composer.SEND || mode == PhonePrimary.Composer.SEND_TONAL)) {
                    IconButton(onClick = { pickTime = true }, modifier = Modifier.size(40.dp).handCursor()) { Icon(Icons.Rounded.Schedule, stringResource(R.string.send_at), tint = Cm.text2) }
                }
                when (mode) {
                    // Voce 4 del terzo giro, fedele all'originale (Prompt box; app-animazioni-terzo-c-26-11): un tasto solo che cambia
                    // fondo e colore in 200 ms, la freccia che diventa il quadrato dello Stop con la molla 520 30 (scala e 90° di
                    // rotazione), e al tocco d'invio la freccia che vola su e rientra da sotto (Mention picker).
                    PhonePrimary.Composer.SEND, PhonePrimary.Composer.SEND_TONAL, PhonePrimary.Composer.STOP, PhonePrimary.Composer.NONE ->
                        PromptSend(mode, filled, size, onSend = send, onStop = actions.interrupt)
                    PhonePrimary.Composer.REOPEN -> Button(
                        onClick = actions.reopen, colors = ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary),
                        modifier = Modifier.padding(end = endPad).height(40.dp).handCursor(),
                    ) { Text(stringResource(R.string.reopen)) }
                    else -> PromptSend(mode, filled, size, onSend = {}, onStop = {})
                }
            } },
        )
        if (locked) Text(
            stringResource(R.string.question_only_options), style = MaterialTheme.typography.bodySmall, color = Cm.text2,
            modifier = Modifier.padding(horizontal = 16.dp).testTag("campo-solo-voci").semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
        )
    }
}

/**
 * L'avviso della quota sopra la barra: la finestra e quando riparte, e due bottoni testuali che rimandano il testo scritto (alla
 * ripartenza o stanotte). app-avviso-giallo-28-11 (Franz 28/11 16:37: «questo alert giallo è poco accessibile come lettura»): il
 * linguaggio degli altri avvisi, cioè il velo ambra al 14% con il bordo ambra al 60% dei Tasti B, l'orologio ambra e il testo chiaro.
 * Contrasto misurato sul velo (sopra #0B0B0B-#111111 di notte, #F4F4F4-bianco di giorno): testo almeno 12,5:1, riga sotto 5,1:1, tasti
 * ambra di notte 8,1:1; di giorno i tasti prendono il testo scuro, perché l'ambra lì darebbe 4,2:1. Franz 17:19 («serve cambiare anche
 * l'ingombro o comunque dare la possibilità di chiuderlo»): una riga sola che sfuma; il tocco apre il resto (la riga che dice cosa si può
 * fare o i tasti, e «Utilizzo», che prima apriva il tocco) e lo richiude; la × lo chiude finché non cambia la soglia o non si azzera la
 * finestra (QuotaWarning.shown, ricordato per account).
 */
@Composable
private fun QuotaLine(w: QuotaWarning.Warn, draft: String, canDefer: Boolean, canTonight: Boolean, actions: SheetActions, onDeferred: () -> Unit, night: Boolean = false) {
    val shape = MaterialTheme.shapes.large
    val keys = if (V3.day) Cm.text else V3.Wait
    var open by rememberSaveable(w.account, w.resetAt, QuotaWarning.band(w)) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(shape).background(V3.Wait.copy(alpha = 0.14f)).border(1.dp, V3.Wait.copy(alpha = 0.6f), shape)
            .animateContentSize(CmMotion.spec(animationsOff())),
    ) {
        Row(
            Modifier.fillMaxWidth().handCursor().clickable { open = !open }.padding(start = 12.dp).heightIn(min = 44.dp),
            verticalAlignment = if (open) Alignment.Top else Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Schedule, null, tint = V3.Wait, modifier = Modifier.padding(top = if (open) 13.dp else 0.dp).size(18.dp))
            Text(
                stringResource(if (w.projected) R.string.quota_warn_pace else R.string.quota_warn, w.pct, hhmm(w.resetAt)),
                style = MaterialTheme.typography.bodyMedium, color = Cm.text, maxLines = if (open) Int.MAX_VALUE else 1, softWrap = open,
                overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                modifier = Modifier.weight(1f).padding(start = 10.dp, top = if (open) 11.dp else 0.dp).then(if (open) Modifier else Modifier.fadeEnd()),
            )
            IconButton(onClick = actions.closeQuota, modifier = Modifier.size(44.dp).testTag("quota-chiudi")) {
                Icon(Icons.Rounded.Close, stringResource(R.string.close), tint = Cm.text2, modifier = Modifier.size(18.dp))
            }
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = 40.dp, end = 6.dp)) {
            // Senza testo nel campo, al posto di due bottoni spenti (segnalazione 01/10 21:58) una riga che dice cosa si può fare.
            if (draft.isBlank()) Text(
                stringResource(if (night) R.string.quota_write_hint else R.string.quota_write_hint_reset), style = MaterialTheme.typography.bodySmall, color = Cm.text2,
                modifier = Modifier.padding(end = 6.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = actions.overview) { Text(stringResource(R.string.home_sec_usage), color = keys, fontWeight = FontWeight.SemiBold) }
                if (draft.isNotBlank() && canDefer) TextButton(onClick = { if (actions.sendAtReset(draft)) onDeferred() }) { Text(stringResource(R.string.send_at_reset), color = keys, fontWeight = FontWeight.SemiBold) }
                if (draft.isNotBlank() && canTonight) TextButton(onClick = { if (actions.sendTonight(draft)) onDeferred() }) { Text(stringResource(R.string.send_tonight), color = keys, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

/** Una frase rapida: chip tonale su una riga; tocco = manda, pressione lunga = nel campo. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhraseChip(text: String, onSend: () -> Unit, onEdit: () -> Unit) {
    Surface(
        color = Cm.surfaceHigh, contentColor = Cm.text, shape = MaterialTheme.shapes.large,
        modifier = Modifier.clip(MaterialTheme.shapes.large).handCursor().combinedClickable(onClick = onSend, onLongClick = onEdit),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
    }
}

/** Una riga di un box sopra il campo: quello che si legge, quello che va nel campo, e se può partire subito. */
/** `blocking`: un Prossimo che sblocca un lavoro fermo (contratto 1.38): riga ambra a sinistra e lucchetto. */
/** `wid`: la scheda della voce (app-prossimi-scheda-01-01): il tocco la apre, e non c'è niente da mandare, accodare o togliere. */
private data class PromptRow(val label: String, val text: String, val direct: Boolean, val blocking: Boolean = false, val wid: String? = null)

/**
 * I box sopra il campo, «Prossimi» e «Ricorrenti» (Franz, 04/10 20:21 e 20:24): un riquadro a tutta larghezza, una riga
 * per voce. Il tocco porta la voce nel campo; a campo vuoto ↗ la manda subito, con del testo nel campo + la accoda.
 * L'intestazione apre e chiude il box; chiuso resta una riga, col numero delle voci.
 */
@Composable
private fun PromptBox(
    title: String, rows: List<PromptRow>, open: Boolean, onOpen: (Boolean) -> Unit, draftBlank: Boolean,
    onPick: (PromptRow) -> Unit, onSend: (PromptRow) -> Unit, modifier: Modifier = Modifier,
    /** Le azioni vecchie, chiuse in «+N vecchie» in fondo; `onDismiss` toglie un'azione trascinandola o tenendola premuta. */
    old: List<PromptRow> = emptyList(), onDismiss: ((PromptRow) -> Unit)? = null,
    /** app-riquadri-chiusi-16-11: chiuso è una pillola col numero, nella riga dei riquadri (che ha già i suoi margini). */
    pill: Boolean = false,
) {
    var showOld by remember(old) { mutableStateOf(false) }
    // Dal formato unico (app-formato-unico-12-11, blocchi B): ridotto è una riga con la prima voce, come «Per te» e «Risultati».
    ChatBlock(
        BlockIcon.BOLT, title, rows.size + old.size, (rows.firstOrNull() ?: old.firstOrNull())?.label, open, { onOpen(!open) },
        if (pill) modifier else modifier.padding(horizontal = 12.dp), tag = "chat-box", bg = Cm.surfaceLow, pill = pill,
    ) {
        // Con poco spazio (una colonna del tablet con la tastiera aperta) le righe scorrono dentro il box.
        if (open) Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            (rows + if (showOld) old else emptyList()).forEach { r ->
                androidx.compose.material3.HorizontalDivider(color = Cm.line)
                PromptBoxRow(r, draftBlank, onPick, onSend, onDismiss, faded = r in old)
            }
            if (old.isNotEmpty() && !showOld) {
                androidx.compose.material3.HorizontalDivider(color = Cm.line)
                Text(
                    androidx.compose.ui.res.pluralStringResource(R.plurals.steps_old, old.size, old.size), style = MaterialTheme.typography.bodyMedium, color = Cm.text2,
                    modifier = Modifier.fillMaxWidth().handCursor().clickable { showOld = true }.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

/**
 * Una riga di un box: tocco = nel campo, ↗ = manda. Si toglie trascinandola via o tenendola premuta (Franz, 08/10 20:50).
 * Quelle che sbloccano un lavoro fermo hanno l'etichetta «sblocca» e lo stesso colore delle altre: l'ambra si leggeva come
 * un avviso.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PromptBoxRow(
    r: PromptRow, draftBlank: Boolean, onPick: (PromptRow) -> Unit, onSend: (PromptRow) -> Unit, onDismiss: ((PromptRow) -> Unit)?, faded: Boolean,
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val row: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().background(Cm.surfaceLow).handCursor()
                .combinedClickable(onClick = { onPick(r) }, onLongClick = onDismiss?.takeIf { r.wid == null }?.let { d -> { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); d(r) } })
                .padding(start = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(r.label, style = MaterialTheme.typography.bodyLarge, color = if (faded) Cm.text2 else Cm.text, modifier = Modifier.weight(1f, fill = false).padding(vertical = 10.dp))
                if (r.blocking) Text(
                    stringResource(R.string.steps_unblock), style = MonoSmall.copy(color = Cm.text2),
                    modifier = Modifier.border(1.dp, Cm.line, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (r.wid != null) Unit else if (draftBlank && r.direct) IconButton(onClick = { onSend(r) }, modifier = Modifier.handCursor()) {
                Icon(Icons.Rounded.NorthEast, stringResource(R.string.send), tint = Cm.actionIcon, modifier = Modifier.size(20.dp))
            } else IconButton(onClick = { onPick(r) }, modifier = Modifier.handCursor()) {
                Icon(Icons.Rounded.Add, stringResource(R.string.box_append), tint = Cm.actionIcon, modifier = Modifier.size(20.dp))
            }
        }
    }
    if (onDismiss == null || r.wid != null) { row(); return }
    val state = rememberSwipeToDismissBoxState(confirmValueChange = { v -> if (v != SwipeToDismissBoxValue.Settled) { onDismiss(r); true } else false })
    SwipeToDismissBox(state, backgroundContent = {
        Box(Modifier.fillMaxSize().background(Cm.surface).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
            Text(stringResource(R.string.steps_dismiss), style = MaterialTheme.typography.labelLarge, color = Cm.text2)
        }
    }) { row() }
}

/** I box sopra il campo aperti o chiusi, ricordati dall'app (Franz, 04/10 20:21): Prossimi aperto, Ricorrenti chiuso. */
class PromptBoxes(stepsOpen: Boolean, recurringOpen: Boolean, private val save: (String, Boolean) -> Unit) {
    var stepsOpen by mutableStateOf(stepsOpen)
        private set
    var recurringOpen by mutableStateOf(recurringOpen)
        private set
    fun steps(open: Boolean) { stepsOpen = open; save(STEPS, open) }
    fun recurring(open: Boolean) { recurringOpen = open; save(RECURRING, open) }
    companion object { const val STEPS = "steps_open"; const val RECURRING = "recurring_open" }
}
val LocalPromptBoxes = androidx.compose.runtime.staticCompositionLocalOf { PromptBoxes(false, false) { _, _ -> } }

/**
 * Il segno della master in tutta l'app (Franz, 05/10 11:30: «una soluzione che si integri bene in tutta l'app»), tre
 * direzioni da scegliere: la firma (la sua icona con un anello corallo-lilla dove compare), il filo (una linea corallo-lilla
 * sotto la sua barra e sopra il suo campo), la voce (le sue risposte con una barra lilla a sinistra). Si combinano.
 */
data class MasterLook(val signature: Boolean = false, val thread: Boolean = false, val voice: Boolean = false)
val LocalMasterLook = androidx.compose.runtime.staticCompositionLocalOf { MasterLook() }
/** La sfumatura della master: dal corallo di Claude al lilla. */
val MasterGradient get() = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Cm.modelOpus, androidx.compose.ui.graphics.Color(0xFFCDB8FF)))
/** Il filo della master, 2 dp. */
@Composable
fun MasterThread(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(2.dp).background(MasterGradient))
/** La voce della master: la barra a sinistra delle sue risposte. */
internal val LocalVoiceAccent = androidx.compose.runtime.staticCompositionLocalOf { false }
/** Il fondo delle bolle di Franz: nella chat della master un passo sopra il suo celeste velato, come nella web app (06/10 21:23). */
internal val LocalBubble = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.ui.graphics.Color?> { null }

/** Contratto 1.33: le azioni ricorrenti della master, dallo stato (`state.recurring`). */
val LocalRecurring = androidx.compose.runtime.compositionLocalOf { emptyList<Recurring>() }

/** Un consiglio sotto la risposta: «↳» e il testo nel colore delle azioni; tocco = nel campo, pressione lunga = invio. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NextStep(text: String, onEdit: () -> Unit, onSend: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).handCursor().combinedClickable(onClick = onEdit, onLongClick = onSend).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("↳", style = MaterialTheme.typography.bodyLarge, color = Cm.stale)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = Cm.actionIcon)
    }
}

/** Il prompt suggerito come pillola tonale, a una riga logica; il tocco lo mette nel campo per modificarlo. */
@Composable
private fun SuggestionPill(text: String, onEdit: () -> Unit) {
    Surface(
        color = Cm.surfaceHigh, contentColor = Cm.text, shape = MaterialTheme.shapes.large,
        modifier = Modifier.clip(MaterialTheme.shapes.large).handCursor().clickable(onClick = onEdit),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.AutoAwesome, stringResource(R.string.suggested), tint = Cm.actionIcon, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** L'anteprima di un'immagine scelta dalla galleria, ridotta mentre si legge (una foto intera occuperebbe troppa memoria). */
@Composable
internal fun UriThumb(uri: Uri, modifier: Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val bmp = remember(uri) {
        runCatching {
            val o = android.graphics.BitmapFactory.Options().apply { inSampleSize = 8 }
            ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }?.let { b -> it.pixelbox.cmwatch.mobile.share.ImageShrink.turned(b, it.pixelbox.cmwatch.mobile.share.ImageShrink.orientation(ctx, uri)) }?.asImageBitmap()
        }.getOrNull()
    }
    // Un file che non è un'immagine: l'icona e il suo nome (contratto 1.28).
    if (bmp == null) {
        val name = remember(uri) {
            runCatching {
                ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull() ?: uri.lastPathSegment.orEmpty()
        }
        Column(modifier.background(Cm.surface).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Rounded.Description, null, tint = Cm.actionIcon, modifier = Modifier.size(22.dp))
            Text(name, style = MaterialTheme.typography.labelSmall, color = Cm.text2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    } else
        androidx.compose.foundation.Image(bmp, stringResource(R.string.attach_image), contentScale = ContentScale.Crop, modifier = modifier)
}

/**
 * «+» per un'immagine dalla galleria. Il selettore si registra solo dove c'è un'activity che lo ospita: negli snapshot
 * (Paparazzi) non c'è, e il tasto resta disegnato senza selettore.
 */
@Composable
internal fun AttachButton(
    files: Boolean = false, attach: Boolean = true, onRecurring: (() -> Unit)? = null, onMine: (() -> Unit)? = null,
    /** app-filma-28-12: dove va un filmato, col suo foglio; null = un filmato si allega come un file. */
    film: FilmTarget? = null,
    onPicked: (List<Uri>) -> Unit,
) {
    val icon: @Composable () -> Unit = { Icon(Icons.Rounded.Add, stringResource(R.string.attach_image), tint = Cm.actionIcon) }
    if (androidx.activity.compose.LocalActivityResultRegistryOwner.current == null) { IconButton(onClick = {}, content = icon); return }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val filmati = LocalFilmati.current?.takeIf { film != null && files && it.on() }
    // I filmati vanno in fila per il foglio, uno alla volta; il resto fra gli allegati, come prima.
    val sort = { uris: List<Uri>, road: FilmFrom ->
        val shots = if (filmati == null || film == null) emptyList() else uris.filter { u -> it.pixelbox.cmwatch.rules.Filmato.isFilm(ctx.contentResolver.getType(u), u.lastPathSegment) }
        if (filmati != null && film != null) filmati.add(film.key, shots, road)
        (uris - shots.toSet()).takeIf { it.isNotEmpty() }?.let(onPicked)
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES)) { uris -> sort(uris, FilmFrom.GALLERY) }
    // Franz, 03/10 17:34: anche una foto scattata ora. La fotocamera di sistema la scrive nella cache dell'app, dietro il
    // FileProvider; poi segue la strada delle immagini (ridotta, caricata, `report`).
    var shot by rememberSaveable { mutableStateOf<String?>(null) }
    // Contratto 1.28: file di qualunque formato, solo con un relay che li accetta (`share.any`); più d'uno insieme, fino
    // al limite delle immagini (Franz, 07/10 19:46).
    val document = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> sort(uris.take(MAX_IMAGES), FilmFrom.FILE) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> shot?.let { u -> if (ok) onPicked(listOf(Uri.parse(u))) }; shot = null }
    val filmer = rememberLauncherForActivityResult(remember(filmati) { CaptureFilm { filmati?.limit?.invoke() ?: 0L } }) { ok -> shot?.let { u -> if (ok) sort(listOf(Uri.parse(u)), FilmFrom.CAMERA) }; shot = null; filmati?.shotDone() }
    // La fotocamera scrive nella cache dell'app, dietro il FileProvider; le riprese di ieri, già mandate o lasciate, si tolgono qui.
    val capture = { ext: String, launch: (Uri) -> Unit ->
        val dir = java.io.File(ctx.cacheDir, "camera").apply { mkdirs() }
        dir.listFiles { f -> f.extension == "mp4" && System.currentTimeMillis() - f.lastModified() > 86_400_000L }?.forEach { it.delete() }
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", java.io.File(dir, java.util.UUID.randomUUID().toString() + "." + ext))
        shot = uri.toString()
        runCatching { launch(uri) }.onFailure { shot = null }
        Unit
    }
    val shootFilm = { capture("mp4") { u -> filmati?.shoot(film!!.key, u); filmer.launch(u) } }
    val openGallery = { pick.launch(PickVisualMediaRequest(if (filmati != null) ActivityResultContracts.PickVisualMedia.ImageAndVideo else ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val openFiles = { runCatching { document.launch(arrayOf("*/*")) }; Unit }
    if (filmati != null && film != null) filmati.queue(film.key).firstOrNull()?.let { (uri, from) ->
        androidx.compose.runtime.key(uri) {
            FilmSheet(
                filmati, uri, from, FilmTarget(film.key, film.to, film.text) { u -> filmati.next(film.key, uri); film.done(u) }, onClose = { filmati.drop(uri); filmati.next(film.key, uri) },
                onAgain = { filmati.drop(uri); filmati.next(film.key, uri); when (from) { FilmFrom.CAMERA -> shootFilm(); FilmFrom.GALLERY -> openGallery(); FilmFrom.FILE -> openFiles(); FilmFrom.OTHER -> {} } },
            )
        }
    }
    Box {
        IconButton(onClick = { menu = true }, modifier = Modifier.handCursor(), content = icon)
        PressMenu(expanded = menu, onDismiss = { menu = false }) {
            AttachMenuItems(
                attach = attach, files = files, onRecurring = onRecurring?.let { r -> { menu = false; r() } },
                onMine = onMine?.let { m -> { menu = false; m() } },
                onGallery = { menu = false; openGallery() },
                onCamera = { menu = false; capture("jpg") { u -> camera.launch(u) } },
                onFile = { menu = false; openFiles() },
                onFilm = if (filmati != null) ({ menu = false; shootFilm() }) else null,
            )
        }
    }
}

/**
 * Le voci del menu del +: galleria, fotocamera, file e, nella master, le azioni ricorrenti in fondo (Franz, 05/10 07:27:
 * nel campo il ⟳ stringeva troppo insieme al + e a «Usa»). In coda «Vai ai tuoi messaggi», col fumetto: prima era un tasto
 * tondo che galleggiava sopra la chat (Franz 25/11 12:30: «spostiamo questa opzione nel menu di aggiungi un file, in coda?»).
 * Fuori dal menu solo per il provino, che i popup non li disegna.
 */
@Composable
internal fun AttachMenuItems(
    attach: Boolean, files: Boolean, onRecurring: (() -> Unit)?, onGallery: () -> Unit, onCamera: () -> Unit, onFile: () -> Unit,
    onMine: (() -> Unit)? = null,
    /** app-filma-28-12: «Filma» accanto alla foto, e la galleria mostra anche i filmati; null con un PC che non legge le parole. */
    onFilm: (() -> Unit)? = null,
) {
    if (attach) {
        DropdownMenuItem(text = { Text(stringResource(if (onFilm != null) R.string.attach_gallery_film else R.string.attach_gallery)) }, leadingIcon = { Icon(Icons.Rounded.Image, null, tint = Cm.actionIcon) }, onClick = onGallery)
        DropdownMenuItem(text = { Text(stringResource(R.string.attach_camera)) }, leadingIcon = { Icon(Icons.Rounded.PhotoCamera, null, tint = Cm.actionIcon) }, onClick = onCamera)
        if (onFilm != null) DropdownMenuItem(text = { Text(stringResource(R.string.attach_film)) }, leadingIcon = { Icon(Icons.Rounded.Videocam, null, tint = Cm.actionIcon) }, onClick = onFilm, modifier = Modifier.testTag("allega-filma"))
        if (files) DropdownMenuItem(text = { Text(stringResource(R.string.attach_file)) }, leadingIcon = { Icon(Icons.Rounded.AttachFile, null, tint = Cm.actionIcon) }, onClick = onFile)
    }
    if (onRecurring != null) {
        if (attach) androidx.compose.material3.HorizontalDivider(color = Cm.line)
        DropdownMenuItem(text = { Text(stringResource(R.string.recurring_open)) }, leadingIcon = { Icon(Icons.Rounded.Autorenew, null, tint = Cm.actionIcon) }, onClick = onRecurring)
    }
    if (onMine != null) {
        if (attach && onRecurring == null) androidx.compose.material3.HorizontalDivider(color = Cm.line)
        DropdownMenuItem(
            text = { Text(stringResource(R.string.mine_jump_open)) }, leadingIcon = { Icon(Icons.Rounded.ChatBubbleOutline, null, tint = Cm.actionIcon) },
            onClick = onMine, modifier = Modifier.testTag("mine-jump-open"),
        )
    }
}

/**
 * La domanda nella forma delle schede di «Ti aspettano» (Franz 30/10 21:19, compito app-sessione-blocchi-v3-30-10): fondo neutro, il
 * colore solo nel glifo di stato, la consigliata col bordo chiaro e il numero pieno, nessuna lastra piena. Pressione lunga per il
 * rischio alto, «Parliamone», «Consenti tutto».
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun QuestionCard(
    q: it.pixelbox.cmwatch.contract.Question, holdHint: Boolean, onHold: () -> Unit, actions: SheetActions,
) = V3Theme {
    Surface(color = V3.S2, shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.padding(top = 2.dp)) { StateGlyph(if (q.tier == Tier.HIGH) it.pixelbox.cmwatch.rules.Rail.Glyph.RED else it.pixelbox.cmwatch.rules.Rail.Glyph.WAITING) }
                Box(Modifier.weight(1f)) {
                    val card = QuestionRules.permissionCard(q)
                    if (card == null) Speakable(q.text, speak = true, actions.speak, tint = V3.Tx2)
                    else PermissionText(card, q.id, actions.speak)
                }
            }
            q.expiresAt?.let { Countdown(it) }
            // Contratto 1.181: un dialogo che il relay non riconosce non ha opzioni, e nessun tasto di risposta.
            if (!q.unreadable) QuestionOptions(q, firstFilled = false, holdHint, onHold, actions.answer, tonal = V3.S3, v3 = true)
            CoveringQuestion(q)
            val allowAll = QuestionRules.allowAllVisible(q)
            // Contratto 1.161 (issue #4): «Parliamone» solo se il dialogo l'ha davvero.
            val chatOk = it.pixelbox.cmwatch.rules.VociAssenti.chat(q)
            if (chatOk || allowAll) ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(it) }, modifier = Modifier.fillMaxWidth()) {
                if (chatOk) customItem(
                    buttonGroupContent = {
                        val src = remember { MutableInteractionSource() }
                        OutlinedButton(onClick = actions.chat, interactionSource = src, border = BorderStroke(1.dp, V3.Tx3.copy(alpha = .5f)), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp), modifier = Modifier.weight(1f).animateWidth(src)) {
                            Text(stringResource(R.string.chat_about_this), color = V3.Tx, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    },
                    menuContent = { m -> DropdownMenuItem(text = { Text(stringResource(R.string.chat_about_this)) }, onClick = { m.dismiss(); actions.chat() }) },
                )
                if (allowAll) customItem(
                    buttonGroupContent = {
                        val src = remember { MutableInteractionSource() }
                        OutlinedButton(onClick = actions.allowAll, interactionSource = src, border = BorderStroke(1.dp, V3.Tx3.copy(alpha = .5f)), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp), modifier = Modifier.weight(1f).animateWidth(src)) {
                            Text(stringResource(R.string.allow_all), color = V3.Tx, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    },
                    menuContent = { m -> DropdownMenuItem(text = { Text(stringResource(R.string.allow_all)) }, onClick = { m.dismiss(); actions.allowAll() }) },
                )
            }
        }
    }
}

/**
 * Contratto 1.200: nel terminale una domanda MCP copre il permesso. Il tasto la apre qui dentro, dove si risponde; senza la sua scheda
 * resta la frase, e nessun tasto che non fa niente.
 */
@Composable
private fun CoveringQuestion(q: it.pixelbox.cmwatch.contract.Question) {
    val answers = LocalElicits.current ?: return
    if (q.coveredBy?.id == null) return
    var now by remember { mutableStateOf(System.currentTimeMillis() / 1000) }
    val e = answers.coverer(q, now) ?: return
    LaunchedEffect(e.id) { while (true) { now = System.currentTimeMillis() / 1000; kotlinx.coroutines.delay(1000) } }
    var open by rememberSaveable(e.id) { mutableStateOf(false) }
    if (open) ElicitationCard(e, now, answers::answer, inside = true)
    else OutlinedButton(onClick = { open = true }, border = BorderStroke(1.dp, V3.Tx3.copy(alpha = .5f)), modifier = Modifier.fillMaxWidth().testTag("apri-domanda")) {
        Text(stringResource(R.string.elicit_open_cover, e.server), color = V3.Tx, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/**
 * Contratto 1.101, cosa si approva (Franz, 02/11 01:22): prima che è un permesso, poi il comando per intero, sotto la domanda
 * generica. Un testo lungo si piega con il tasto per aprirlo, mai tagliato senza poterlo aprire.
 */
@Composable
private fun PermissionText(card: QuestionRules.PermissionCard, id: String, speak: (String) -> Unit) {
    var open by rememberSaveable(id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.permission_asks), style = V3.Small, color = V3.Tx2)
        Speakable(card.main, speak = true, speak, tint = V3.Tx2, maxLines = if (card.folds && !open) QuestionRules.FOLD_LINES else Int.MAX_VALUE)
        if (open) card.more?.let { Text(it, style = MonoSmall, color = V3.Tx2) }
        if (card.folds) TextButton(onClick = { open = !open }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp)) {
            Text(stringResource(if (open) R.string.permission_less else R.string.permission_more))
        }
        card.question?.let { Text(it, style = V3.Small, color = V3.Tx2) }
    }
}

private val HHMM = DateTimeFormatter.ofPattern("HH:mm")
private fun hhmm(epoch: Long) = HHMM.format(Instant.ofEpochSecond(epoch).atZone(ZoneId.systemDefault()))

/** Un messaggio mandato (a destra, con lo stato e le azioni) e, se il suo turno è finito con un esito, Claude a sinistra. */
@Composable
private fun ChatTurn(row: ChatRow, ttsMinChars: Int, actions: SheetActions, onRetried: (String) -> Unit, onEdit: (String) -> Unit, onResend: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MineBubble(row.sent, row.status, row.reason, actions, onRetried, onEdit, onResend)
        row.sent.outcomeFull?.let { ClaudeBubble(it, row.sent.doneAt, ttsMinChars, actions.speak, sessions = actions.sessions, onOpenSession = actions.openSession) }
        row.sent.panel?.let { ClaudeBubble(it, row.sent.sentAt, ttsMinChars, actions.speak, sessions = actions.sessions, onOpenSession = actions.openSession) }
    }
}

/** Un messaggio mandato dal telefono: a destra, con l'anteprima dell'allegato, lo stato, l'ora, Copia e, se non è arrivato, Modifica. */
@Composable
private fun MineBubble(m: Sent, status: ChatRules.Status, reason: String?, actions: SheetActions, onRetried: (String) -> Unit, onEdit: (String) -> Unit, onResend: (String) -> Unit) {
    val clip = LocalClipboardManager.current
    // Tutta la larghezza meno un margine a sinistra, non una colonna stretta (Franz, 30/09 22:17).
    Column(Modifier.fillMaxWidth().padding(start = 24.dp), horizontalAlignment = Alignment.End) {
        Surface(
            color = F3.you, shape = RoundedCornerShape(V3.Corner, V3.Corner, 6.dp, V3.Corner),
            modifier = Modifier,
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RequestMeta(null, m.sentAt.takeIf { status != ChatRules.Status.SCHEDULED })
                m.attachment?.let { AttachmentThumb(it) }
                // Contratto 1.50: le immagini mandate insieme, in fila sopra il testo; più di due scorrono.
                if (m.attachments.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    m.attachments.forEach { AttachmentThumb(it, maxW = 150.dp, maxH = 150.dp) }
                }
                // Pressione lunga = selezione di una parte del testo, con la barra di sistema per copiarla (Franz, 02/10 20:31).
                if (m.text.isNotBlank()) Quotable(m.text, m.sentAt) { SelectionContainer { QuotedText(m.text) } }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            StatusMark(status, m.scheduledFor ?: m.sentAt.takeIf { status == ChatRules.Status.SCHEDULED })
            CopyIconAction(m.text)
            PlayOwn(m.text, actions.speak)
            // La matita solo su un messaggio non arrivato, per correggerlo e rimandarlo (Franz, 03/10 21:11): su uno già
            // elaborato non modificava niente, rimetteva solo il testo nel campo come Copia.
            if (status == ChatRules.Status.FAILED || status == ChatRules.Status.UNCERTAIN) SmallAction(Icons.Rounded.Edit, stringResource(R.string.edit)) { onEdit(m.text) }
        }
        // Il ↻ sembrava «Aggiorna» e ogni tocco mandava un doppione (dal vivo 30/09 23:00): ora solo «Riprova», a parole,
        // e solo dove serve.
        if (status == ChatRules.Status.FAILED || status == ChatRules.Status.UNCERTAIN) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (status == ChatRules.Status.FAILED) (reason ?: stringResource(R.string.chat_no_answer)) else stringResource(R.string.chat_uncertain_hint),
                style = MaterialTheme.typography.labelMedium, color = if (status == ChatRules.Status.FAILED) Cm.goneDim else Cm.waiting,
                modifier = Modifier.weight(1f, fill = false),
            )
            TextButton(onClick = { onRetried(m.id); actions.retry(m.id) }) { Text(stringResource(R.string.retry), color = Cm.actionIcon) }
        }
    }
}

/** Un messaggio scritto altrove (al PC, dall'orologio): a destra come i propri, su una superficie più bassa, con da dove. */
@Composable
private fun UserBubble(e: TranscriptEntry, speak: (String) -> Unit, onResend: (String) -> Unit) {
    val clip = LocalClipboardManager.current
    val text = e.text.orEmpty()
    Column(Modifier.fillMaxWidth().padding(start = 24.dp), horizontalAlignment = Alignment.End) {
        val from = when (e.origin) {
            "pc" -> R.string.origin_pc
            "watch" -> R.string.origin_watch
            "phone" -> R.string.origin_phone
            "web" -> R.string.origin_web
            else -> null
        }
        Surface(color = F3.you, shape = RoundedCornerShape(V3.Corner, V3.Corner, 6.dp, V3.Corner)) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RequestMeta(from?.let { stringResource(it) }, e.at)
                Quotable(text, e.at) { SelectionContainer { QuotedText(text) } }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (e.queued) Text(stringResource(R.string.chat_queued), style = MaterialTheme.typography.labelMedium, color = Cm.stale)
            CopyIconAction(text)
            PlayOwn(text, speak)
        }
    }
}

/**
 * Il ▶ sotto i messaggi della persona (app-play-miei-messaggi-22-12, Franz 22/12 18:19), come sotto le risposte: legge il testo scritto da
 * lei, senza le citazioni della sessione; il secondo tocco ferma.
 */
@Composable
private fun PlayOwn(message: String, speak: (String) -> Unit) {
    val text = remember(message) { it.pixelbox.cmwatch.rules.SceltaTesto.own(message) }
    if (text.isBlank()) return
    val reading = LocalSpeaking.current == text
    if (reading) RatePill()
    FilledTonalIconButton(onClick = { speak(text) }, modifier = Modifier.size(36.dp).testTag("chat-play-mio")) {
        Icon(
            if (reading) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, stringResource(if (reading) R.string.stop_reading else R.string.read_aloud),
            tint = Cm.actionIcon, modifier = Modifier.size(20.dp),
        )
    }
}

/** Una chiamata a uno strumento in una riga compatta: nome, cosa fa, esito; sotto i file prodotti, se ce ne sono. */
@Composable
private fun ToolLine(e: TranscriptEntry, files: Boolean = true) {
    val (main, detail) = ToolText.row(e.tool, e.text, e.note)
    val error = e.error == true
    Column(Modifier.fillMaxWidth().padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Un'icona per tipo di strumento, come nell'app nativa; un passaggio fallito ha la ✗ rossa.
            Icon(if (error) Icons.Rounded.ErrorOutline else toolIcon(ToolText.kind(e.tool)), e.tool,
                tint = if (error) Cm.gone else Cm.text2, modifier = Modifier.size(18.dp).padding(top = 1.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(main, style = MaterialTheme.typography.bodyMedium, color = if (error) Cm.goneDim else Cm.text)
                // Il comando o la cartella sotto, in monospazio grigio; al massimo tre righe, tagliate senza puntini.
                detail?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall.copy(fontFamily = V3.Mono),
                        color = Cm.stale, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
                }
            }
        }
        if (files) e.files?.takeIf { it.isNotEmpty() }?.let { fs ->
            Box(Modifier.padding(start = 28.dp)) { FilesGroup(fs.map { it to e.id }) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 28.dp)) {
                fs.forEach { FileChip(it, e.id, siblings = fs.map { x -> x to e.id }) }
            }
        }
        // Contratto 1.72: la riga chiusa del diff sotto il passaggio; in un gruppo le righe stanno in fondo, come i file.
        if (files) e.diff?.let { d -> Box(Modifier.padding(start = 28.dp)) { StepDiffRow(e.id, d) } }
    }
}

private fun toolIcon(k: ToolText.Kind): androidx.compose.ui.graphics.vector.ImageVector = when (k) {
    ToolText.Kind.RUN -> Icons.Rounded.Terminal
    ToolText.Kind.READ -> Icons.Rounded.Description
    ToolText.Kind.EDIT -> Icons.Rounded.Edit
    ToolText.Kind.WRITE -> Icons.Rounded.Save
    ToolText.Kind.SEARCH -> Icons.Rounded.Search
    ToolText.Kind.WEB -> Icons.Rounded.Public
    ToolText.Kind.MESSAGE -> Icons.Rounded.Forum
    ToolText.Kind.DELEGATE -> Icons.Rounded.SmartToy
    ToolText.Kind.PLAN -> Icons.Rounded.Checklist
    // Il pezzo di puzzle per gli strumenti senza tipo (MCP, plugin): la chiave inglese non diceva niente (segnalazione 01/10 18:06).
    ToolText.Kind.OTHER -> Icons.Rounded.Extension
}

/**
 * Due o più file di seguito (Franz, 16/10 16:01: «serve raggruppare i file per salvarli o condividerli quando sono più di uno
 * di seguito»): «N file» con «Salva tutti» e «Condividi tutti»; le card dei singoli file restano sotto. Come la web.
 */
@Composable
private fun FilesGroup(files: List<Pair<TranscriptFile, String>>, v3: Boolean = false) {
    if (!it.pixelbox.cmwatch.rules.FileActions.grouped(files.size)) return
    val opener = LocalFileOpener.current
    val all = files.map { (f, entry) -> it.pixelbox.cmwatch.rules.FileCache.key(f, entry) to f }
    // Il conto a sinistra e i tasti a destra, come nella web.
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, null, tint = if (v3) V3.Tx2 else Cm.actionIcon, modifier = Modifier.size(18.dp))
            Text(pluralStringResource(R.plurals.files_group, files.size, files.size), style = MaterialTheme.typography.labelLarge, color = Cm.text, softWrap = false)
        }
        // I due tasti in un solo pezzo: su uno schermo stretto vanno sotto insieme, mai uno per riga.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((act, icon, label) in listOf(
                Triple(FileAct.DOWNLOAD, Icons.Rounded.Download, R.string.files_save_all),
                Triple(FileAct.SHARE, Icons.Rounded.Share, R.string.files_share_all),
            )) {
                androidx.compose.material3.FilledTonalButton(onClick = { opener.actAll(all, act) }, modifier = Modifier.handCursor(), colors = if (v3) androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = V3.S3, contentColor = V3.Tx) else androidx.compose.material3.ButtonDefaults.filledTonalButtonColors()) {
                    Icon(icon, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(label), softWrap = false)
                }
            }
        }
    }
}

/**
 * Un file prodotto da Claude: icona per tipo, nome e peso. L'anteprima e l'apertura arrivano con il trasferimento dei file.
 * `siblings`: i file dello stesso invio, con la loro voce (app-anteprime-webp-27-11: un WebP o una GIF e la bozza HTML con lo stesso nome).
 */
@Composable
private fun FileChip(f: TranscriptFile, entry: String, v3: Boolean = false, siblings: List<Pair<TranscriptFile, String>> = emptyList()) {
    val icon = when {
        f.mime?.startsWith("image/") == true -> Icons.Rounded.Image
        f.mime == "application/pdf" -> Icons.Rounded.PictureAsPdf
        f.mime?.startsWith("video/") == true -> Icons.Rounded.Movie
        f.mime?.startsWith("audio/") == true -> Icons.Rounded.AudioFile
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
    // Contratto 1.24: il tocco chiede il file al PC; un'immagine arrivata si vede sotto il chip, a tutto schermo al tocco.
    val opener = LocalFileOpener.current
    val key = it.pixelbox.cmwatch.rules.FileCache.key(f, entry)
    val local = opener.local[key]
    // I media nascono già in anteprima (Franz, 10/10 09:54: «vorrei che nascessero già in anteprima, senza doverle
    // cliccare»): un'immagine si chiede al PC appena il suo messaggio è a schermo, fino a 10 MB, in silenzio se non arriva;
    // un video fino a 25 MB, solo in Wi-Fi (15:24).
    // Dal 15/10 22:20 anche i PDF (prima pagina) e i testi (prime righe); gli altri hanno la scheda larga (MediaPreview).
    val kind = it.pixelbox.cmwatch.rules.MediaPreview.kind(f.mime, f.path)
    val autoPreview = it.pixelbox.cmwatch.rules.MediaPreview.auto(f.mime, f.size, opener.unmetered(), f.path)
    val gone = key in opener.gone
    // app-condividi-subito-30-11 (Franz 30/11 22:48): in Wi-Fi ogni file fino al tetto del PC arriva da solo, anche senza anteprima (un
    // .docx), così condividi, apri e salva partono subito; a contatore come prima, solo le anteprime.
    val prefetch = it.pixelbox.cmwatch.rules.MediaPreview.prefetch(f.mime, f.size, opener.unmetered(), f.path)
    LaunchedEffect(key, prefetch) { if (prefetch && opener.local[key] == null && key !in opener.loading && key !in opener.gone) opener.preview(key, f) }
    // app-anteprime-webp-27-11: un WebP o una GIF con la sua bozza HTML nello stesso invio (lo stesso nome) aprono la bozza dal vivo a
    // schermo intero, chiesta al PC se non c'è ancora; l'HTML con accanto la sua anteprima animata non apre il riquadro dal vivo in chat:
    // la sua anteprima leggera è l'immagine che gira.
    val draft = remember(f, siblings) { AnteprimeAnimate.draftOf(f.path, f.mime, siblings.map { s -> s.first.path })?.let { p -> siblings.firstOrNull { s -> s.first.path == p } } }
    val light = remember(f, siblings) { kind == it.pixelbox.cmwatch.rules.MediaPreview.Kind.PAGE && AnteprimeAnimate.previewOf(f.path, siblings.map { s -> s.first.path to s.first.mime }) != null }
    var draftOpen by rememberSaveable(key) { mutableStateOf(false) }
    // Ogni allegato a tutta larghezza della chat (Franz, 12/10 12:27 per immagini e video, 15/10 22:20 per tutti).
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(color = if (v3) V3.S2 else Cm.surface, shape = MaterialTheme.shapes.medium, onClick = { opener.open(key, f) }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (key in opener.loading) opener.progress[key]?.let { p -> CircularProgressIndicator(progress = { p }, modifier = Modifier.size(18.dp), color = Cm.actionIcon, strokeWidth = 2.dp) }
                    ?: CircularProgressIndicator(Modifier.size(18.dp), color = Cm.actionIcon, strokeWidth = 2.dp)
                else Icon(icon, null, tint = if (v3) V3.Tx2 else Cm.actionIcon, modifier = Modifier.size(18.dp))
                // Il nome va a capo nello spazio che resta; il peso sta sempre su una riga (segnalazione 01/10 18:16: con un
                // nome lungo il peso finiva in colonna, una lettera per riga).
                Text(f.path.substringAfterLast('/'), style = MaterialTheme.typography.labelLarge, color = Cm.text, modifier = Modifier.weight(1f, fill = false))
                f.size?.let { Text(sizeLabel(it), style = MaterialTheme.typography.labelMedium, color = Cm.text2, softWrap = false) }
            }
        }
        // Spostato o cancellato sul PC dopo il messaggio: il chip lo dice, l'anteprima non si chiede più (app-file-mancante-24-11).
        if (gone) Text(stringResource(R.string.file_gone_pc_short), style = V3.Small.copy(color = V3.Tx2), modifier = Modifier.testTag("file-non-disponibile"))
        // L'anteprima tra il nome e i tasti (Franz, 13/10 07:16: «l'anteprima del file dovrebbe stare tra nome file e tasti,
        // con i tasti sotto e nome sopra»).
        val seenPath = LocalSeenPath.current
        // Con la bozza accanto il tocco apre la bozza dal vivo (app-anteprime-webp-27-11); senza, il visore come prima.
        fun openDraft(df: TranscriptFile, de: String) {
            draftOpen = true
            seenPath(f.path)
            val dk = it.pixelbox.cmwatch.rules.FileCache.key(df, de)
            if (opener.local[dk] == null) opener.preview(dk, df)
        }
        val toDraft: (() -> Unit)? = if (draft != null) ({ openDraft(draft.first, draft.second) }) else null
        if (local != null && kind == it.pixelbox.cmwatch.rules.MediaPreview.Kind.IMAGE) AttachmentThumb(local, fill = true, mime = f.mime, onTap = toDraft) { seenPath(f.path) }
        draft?.let { (df, de) ->
            val dk = it.pixelbox.cmwatch.rules.FileCache.key(df, de)
            if (draftOpen) PageFullDialog(opener.local[dk], df.mime, df.path.substringAfterLast('/'), missed = dk in opener.gone, onRetry = { opener.preview(dk, df) }) { draftOpen = false }
        }
        if (local != null && kind == it.pixelbox.cmwatch.rules.MediaPreview.Kind.VIDEO) VideoPreview(local)
        if (local != null && kind == it.pixelbox.cmwatch.rules.MediaPreview.Kind.PDF) PdfFirstPage(local) { opener.open(key, f) }
        // app-documenti-espandi-12-12 (Franz 12/12 07:50): l'anteprima tiene 12 righe; il tocco e «Espandi» aprono il testo intero
        // nell'app, col markdown reso. Prima il tocco lo passava a un'altra app, che per un .md spesso non c'è.
        if (local != null && kind == it.pixelbox.cmwatch.rules.MediaPreview.Kind.TEXT) {
            val view = it.pixelbox.cmwatch.rules.MediaPreview.textView(f.mime, f.path) ?: it.pixelbox.cmwatch.rules.MediaPreview.TextView.PLAIN
            var whole by rememberSaveable(key) { mutableStateOf(false) }
            TextFirstLines(local) { whole = true }
            // app-documenti-play-12-12: accanto a «Espandi» il ▶ che legge il documento intero (lo stesso testo del visore).
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilledTonalButton(onClick = { whole = true }, modifier = Modifier.testTag("file-espandi")) { Text(stringResource(R.string.doc_expand)) }
                rememberWholeText(local)?.let { t -> ReadButton(t) }
            }
            if (whole) DocFullDialog(local, f.path.substringAfterLast('/'), view) { whole = false }
        }
        // Franz, 16/10 11:18: HTML e SVG come pagina (PagePreview, WebView isolata); «Codice» mostra il sorgente come prima.
        if (local != null && kind == it.pixelbox.cmwatch.rules.MediaPreview.Kind.PAGE) {
            var code by rememberSaveable(key) { mutableStateOf(false) }
            var full by rememberSaveable(key) { mutableStateOf(false) }
            if (code) TextFirstLines(local) { opener.open(key, f) } else if (!light) PagePreview(local, f.mime)
            // Franz 24/10 00:40 (anteprime in app): «Schermo intero» apre la pagina a tutto schermo, scorrevole e cliccabile.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                androidx.compose.material3.FilledTonalButton(onClick = { code = !code }) { Text(stringResource(if (code) R.string.file_page else R.string.file_code)) }
                androidx.compose.material3.FilledTonalButton(onClick = { full = true }) { Text(stringResource(R.string.file_page_full)) }
            }
            if (full) PageFullDialog(local, f.mime, f.path.substringAfterLast('/')) { full = false }
        }
        // Oltre i limiti, o su una rete a contatore, l'anteprima aspetta il tocco.
        if (local == null && key !in opener.loading && !gone && !autoPreview && it.pixelbox.cmwatch.rules.MediaPreview.canPreview(f.mime, f.path)) {
            androidx.compose.material3.FilledTonalButton(onClick = { opener.preview(key, f) }) { Text(stringResource(R.string.show_preview)) }
        }
        // In fondo i quattro tasti, come Copia e ▶ sotto le risposte (Franz, 07/10 16:07).
        // «Copia» solo dove copia il contenuto: testo e immagini (Franz, 15/10 22:19).
        val copyable = it.pixelbox.cmwatch.rules.FileActions.canCopy(f.mime)
        Row {
            for ((act, icon, label) in listOf(
                Triple(FileAct.OPEN, Icons.AutoMirrored.Rounded.OpenInNew, R.string.file_open),
                Triple(FileAct.DOWNLOAD, Icons.Rounded.Download, R.string.file_download),
                Triple(FileAct.COPY, Icons.Rounded.ContentCopy, R.string.file_copy).takeIf { copyable },
                Triple(FileAct.SHARE, Icons.Rounded.Share, R.string.file_share),
            ).filterNotNull()) {
                val desc = stringResource(label)
                IconButton(onClick = { opener.act(key, f, act) }, modifier = Modifier.size(40.dp).handCursor().testTag("file-${act.name.lowercase()}")) {
                    // app-condividi-subito-30-11: il tasto toccato mentre il file arriva mostra quanto ne manca; arrivato, parte da solo.
                    if (opener.pending[key] == act && key in opener.loading) Box(contentAlignment = Alignment.Center) {
                        opener.progress[key]?.let { p -> CircularProgressIndicator(progress = { p }, modifier = Modifier.size(30.dp), color = Cm.actionIcon, strokeWidth = 2.dp) }
                            ?: CircularProgressIndicator(Modifier.size(30.dp), color = Cm.actionIcon, strokeWidth = 2.dp)
                        Icon(icon, desc, tint = Cm.text2, modifier = Modifier.size(16.dp))
                    } else Icon(icon, desc, tint = Cm.text2, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

private fun sizeLabel(b: Long): String = when {
    b >= 1_000_000 -> "%.1f MB".format(b / 1_000_000.0)
    b >= 1_000 -> "${b / 1_000} KB"
    else -> "$b B"
}

/**
 * A (Franz, 10/10 16:01): la voce sale di 12 dp con una dissolvenza in 200 ms; all'apertura le ultime sei una dopo l'altra,
 * dall'alto, `rank` × 30 ms dopo la prima, così la cascata finisce col volo della card. Una volta sola per voce e pagina:
 * tornando a schermo scorrendo resta ferma. Con le animazioni spente nessun movimento.
 */
@Composable
private fun Modifier.cascadeIn(rank: Int?, ready: Boolean, done: MutableSet<String>, key: String, me: Boolean = false): Modifier {
    val off = animationsOff()
    // All'apertura niente onda (app-sessione-apertura-06-11): la chat arriva col volo, sale solo quello che arriva dopo, a chat ferma
    // ([ready], Franz 27/11 15:17). Ogni riga vista una volta resta vista, anche quando la lista la ricompone tornandoci sopra.
    val first = remember(key) { val fresh = done.add(key); fresh && rank != null && !off && ready }
    if (!first) return this
    val p = remember(key) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(key) {
        // Voce 1, fedele all'originale (Streaming reply; app-animazioni-fedeli-26-11): la bolla nuova entra con la molla 300 22, sale
        // di 14 dp e l'opacità va da 0; quella di Franz anche con la scala da 0,92 (senza limite, così si vede il rimbalzo).
        p.animateTo(1f, Molla.of(300f, 22f))
    }
    // Per i test: la riga entrata con l'animazione.
    return testTag("riga-in-entrata").graphicsLayer {
        alpha = p.value.coerceIn(0f, 1f); translationY = (1f - p.value) * 14.dp.toPx()
        if (me) { val k = 0.92f + 0.08f * p.value; scaleX = k; scaleY = k }
    }
}

/** B: il fondo appena tinto delle voci arrivate dall'ultima visita, che sfuma in 2 s dopo la cascata; una volta sola per voce. */
@Composable
private fun Modifier.newsTint(isNew: Boolean, done: MutableSet<String>, key: String): Modifier {
    val off = animationsOff()
    val first = remember(key) { isNew && !off && done.add(key) }
    if (!first) return this
    val a = remember(key) { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(key) {
        kotlinx.coroutines.delay(600)
        a.animateTo(0f, androidx.compose.animation.core.tween(2_000))
    }
    val tint = Cm.actionIcon
    return drawBehind {
        if (a.value > 0f) {
            val dx = 6.dp.toPx(); val dy = 4.dp.toPx()
            drawRoundRect(
                tint.copy(alpha = .12f * a.value), topLeft = androidx.compose.ui.geometry.Offset(-dx, -dy),
                size = androidx.compose.ui.geometry.Size(size.width + 2 * dx, size.height + 2 * dy),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
            )
        }
    }
}

/** B: la riga «Nuovi» sopra la prima voce arrivata dall'ultima visita. */
@Composable
private fun NewsDivider() {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(Modifier.weight(1f), color = Cm.actionIcon.copy(alpha = .45f))
        Text(stringResource(R.string.chat_news), style = MaterialTheme.typography.labelMedium, color = Cm.actionIcon)
        HorizontalDivider(Modifier.weight(1f), color = Cm.actionIcon.copy(alpha = .45f))
    }
}

private fun feedKey(i: ChatFeed.Item): String = when (i) {
    is ChatFeed.Item.Mine -> "m-" + i.sent.id
    is ChatFeed.Item.User -> "u-" + i.entry.id
    is ChatFeed.Item.Claude -> "a-" + i.entry.id
    is ChatFeed.Item.Tool -> "t-" + i.entry.id
    // Dal primo passaggio: il gruppo che cresce in fondo resta lo stesso elemento della lista.
    is ChatFeed.Item.Steps -> "s-" + i.entries.first().id
    is ChatFeed.Item.Separator -> "x-" + i.entry.id
}

/**
 * Contratto 1.126 (app-barra-conversazioni-05-11, idea di Franz del 07/10): fra due conversazioni della sessione la barra con
 * motivo e ora («/clear · 18:52») e sotto la riga di cosa ricorda la sessione da lì; la compattazione è una riga sola, più
 * leggera. Motivo o memoria che l'app non conosce: il testo del relay.
 */
@Composable
private fun SeparatorBar(sep: ChatFeed.Item.Separator, now: Long) {
    val e = sep.entry
    val reason = when (sep.reason) {
        "clear" -> stringResource(R.string.sep_clear); "startup" -> stringResource(R.string.sep_startup)
        "resume" -> stringResource(R.string.sep_resume); "restart" -> stringResource(R.string.sep_restart)
        "compact" -> stringResource(R.string.sep_compact); else -> null
    }
    val memory = when (sep.memory) {
        "none" -> stringResource(R.string.sep_memory_none); "handoff" -> stringResource(R.string.sep_memory_handoff)
        "all" -> stringResource(R.string.sep_memory_all); "summary" -> stringResource(R.string.sep_memory_summary); else -> null
    }
    val whenText = e.at?.let { at ->
        val zone = java.time.ZoneId.systemDefault()
        val t = java.time.Instant.ofEpochSecond(at).atZone(zone)
        val hm = t.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
        if (t.toLocalDate() == java.time.Instant.ofEpochSecond(now).atZone(zone).toLocalDate()) hm else "${t.dayOfMonth}/${t.monthValue} $hm"
    }
    val head = reason?.let { r -> listOfNotNull(r, whenText).joinToString(" · ") }
    val tint = if (sep.light) Cm.text2.copy(alpha = .7f) else Cm.text2
    Column(Modifier.fillMaxWidth().padding(vertical = if (sep.light) 6.dp else 12.dp).testTag("separatore"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HorizontalDivider(Modifier.weight(1f), color = Cm.line.copy(alpha = if (sep.light) .5f else 1f))
            Text(
                if (sep.light) listOfNotNull(head ?: e.text, memory).joinToString(" · ") else head ?: e.text.orEmpty(),
                style = if (sep.light) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                color = tint, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(4f, fill = false),
            )
            HorizontalDivider(Modifier.weight(1f), color = Cm.line.copy(alpha = if (sep.light) .5f else 1f))
        }
        if (!sep.light && head != null && memory != null) Text(memory, style = MaterialTheme.typography.bodySmall, color = Cm.text2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/**
 * Un gruppo di passaggi (Franz, 01/10 15:59), sempre apribile. Chiuso sta in due righe (Franz, 02/10 00:01): il conteggio
 * con lo strumento più usato, e l'ultimo passaggio in chiaro; aperto, tutte le righe. Fondo appena tinto, senza bordo
 * né barretta (Franz, 02/10 07:38: la barretta a sinistra sapeva di IA standard), e un punto grigio per passaggio, rosso
 * se è fallito. I file prodotti restano sempre in vista sotto.
 */
@Composable
private fun StepsCard(g: ChatFeed.Item.Steps) = V3Theme {
    var open by rememberSaveable(g.entries.first().id) { mutableStateOf(false) }
    val failed = g.entries.count { it.error == true }
    val last = g.entries.last()
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().testTag("sessione-v3").clip(shape).background(if (failed > 0) V3.Red.copy(alpha = .12f).compositeOver(V3.S1) else V3.S1).smoothSize(),
    ) {
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).handCursor().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
                val total = androidx.compose.ui.res.pluralStringResource(R.plurals.steps_count, g.entries.size, g.entries.size)
                val errors = if (failed > 0) androidx.compose.ui.res.pluralStringResource(R.plurals.steps_failed, failed, failed) else null
                // Una riga sola: il totale, lo strumento più usato e quanti altri tipi ci sono.
                val top = g.counts.firstOrNull()?.let { (tool, n) -> "$n $tool" }
                val others = (g.counts.size - 1).takeIf { it > 0 }?.let { "+$it" }
                // «1 fallito» in rosso, non affogato nel grigio del riepilogo (osservazioni del 03/10).
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        append(listOfNotNull(total, top, others).joinToString(" · "))
                        errors?.let { e ->
                            append(" · ")
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = V3.Red, fontWeight = FontWeight.SemiBold)); append(e); pop()
                        }
                    },
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                    style = MaterialTheme.typography.labelLarge, color = V3.Tx2, modifier = Modifier.weight(1f),
                )
                StepDots(g.entries.map { it.error == true })
                Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, stringResource(if (open) R.string.steps_close else R.string.steps_open), tint = V3.Tx2)
            }
            if (open) g.entries.forEach { ToolLine(it, files = false) } else {
                val (main, _) = ToolText.row(last.tool, last.text, last.note)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(if (last.error == true) Icons.Rounded.ErrorOutline else toolIcon(ToolText.kind(last.tool)), last.tool,
                        tint = if (last.error == true) V3.Red else V3.Tx2, modifier = Modifier.size(16.dp))
                    Text(main, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, style = MaterialTheme.typography.bodyMedium,
                        color = if (last.error == true) V3.Red else V3.Tx)
                }
            }
            g.entries.flatMap { e -> e.files.orEmpty().map { it to e.id } }.takeIf { it.isNotEmpty() }?.let { files ->
                FilesGroup(files, v3 = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    files.forEach { (f, id) -> FileChip(f, id, v3 = true, siblings = files) }
                }
            }
            // Contratto 1.72: le righe chiuse dei diff del gruppo, sempre in vista come i file.
            g.entries.forEach { e -> e.diff?.let { d -> StepDiffRow(e.id, d) } }
        }
    }
}

/** Un punto per passaggio, i primi 12, poi «+N»: quanti e com'è andata, a colpo d'occhio. */
@Composable
private fun StepDots(failed: List<Boolean>) {
    Row(Modifier.padding(start = 8.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        failed.take(MAX_DOTS).forEach { bad ->
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (bad) V3.Red else V3.Tx3))
        }
        if (failed.size > MAX_DOTS) Text("+${failed.size - MAX_DOTS}", style = MaterialTheme.typography.labelSmall, color = Cm.text2, modifier = Modifier.padding(start = 2.dp))
    }
}

private const val MAX_DOTS = 12

/** L'esito di un turno come fumetto di Claude, con Copia e Ascolta sotto (come nell'app nativa, senza fissa e dirama). */
@Composable
private fun ClaudeBubble(
    raw: String, at: Long?, ttsMinChars: Int, onSpeak: (String) -> Unit, cut: Boolean = false, turn: TranscriptTurn? = null,
    /** Contratto 1.99: il tipo dell'esito con cui finisce il messaggio; senza, la riga resta neutra. */
    outcomeType: String? = null,
    /** Mostra i consigli della riga `Prossimi:` (solo l'ultima risposta); la riga non si vede mai nel testo. */
    withSteps: Boolean = false, onStep: (String) -> Unit = {}, onSendStep: (String) -> Unit = {},
    onSpeakFrom: (String, Int) -> Unit = { _, _ -> },
    /** Le sessioni dello stato: il link di una di loro nel testo diventa il tasto «Apri in supervisor» (Franz, 21/10 19:04). */
    sessions: List<Session> = emptyList(), onOpenSession: (String) -> Unit = {},
) {
    val parsed = it.pixelbox.cmwatch.rules.NextSteps.parse(raw)
    val text = parsed.text
    // A schermo il testo senza i link delle sessioni note, che diventano tasti; Copia e la voce tengono il testo intero.
    val stripped = remember(text, sessions) { it.pixelbox.cmwatch.rules.SessionLinks.strip(text, sessions) }
    // I link delle richieste escono dal testo e al loro posto c'è la scheda compatta (app-scheda-scelta-12-11).
    val waits = remember(stripped.text) { it.pixelbox.cmwatch.rules.SessionLinks.stripWaits(stripped.text) }
    val clip = LocalClipboardManager.current
    // Claude a tutta larghezza, senza fumetto, come nell'app nativa (Franz, 30/09 22:17: «non limitiamo nei balloon»).
    // Nella chat della master, con la «voce», una barra lilla a sinistra.
    val voice = LocalVoiceAccent.current
    Column(
        Modifier.fillMaxWidth().then(
            if (voice) Modifier.drawBehind { drawRect(androidx.compose.ui.graphics.Color(0xFFCDB8FF).copy(alpha = 0.8f), size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)) }.padding(start = 10.dp)
            else Modifier,
        ),
        horizontalAlignment = Alignment.Start,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Durante la lettura a voce il testo si mostra a paragrafi, quello letto in evidenza; il tocco su un paragrafo
                // fa ripartire la lettura da lì (Franz, 02/10 00:01: «come in orologio»).
                if (LocalSpeaking.current == text) {
                    val blocks = LocalBlocksOf.current(text)
                    val cur = LocalSpeakingBlock.current
                    val word = LocalSpeakingWord.current
                    blocks.forEachIndexed { i, b ->
                        // Voce 2, fedele all'originale (Read along): nel paragrafo letto le parole già dette in chiaro e la pillola dietro
                        // quella di adesso; il tocco sul paragrafo fa ripartire la lettura da lì, come prima.
                        val shownText = linked(b.text)
                        val paraMod = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                            .background(if (i == cur) Cm.surfaceHigh else androidx.compose.ui.graphics.Color.Transparent)
                            .handCursor().clickable { onSpeakFrom(text, i) }.padding(horizontal = 6.dp, vertical = 4.dp)
                        if (i == cur && word != null) ReadAlongText(shownText, word, MaterialTheme.typography.bodyLarge, Cm.text2, paraMod)
                        else LinkText(shownText, style = MaterialTheme.typography.bodyLarge, color = if (i == cur) Cm.text else Cm.text2, modifier = paraMod)
                    }
                // Fuori dalla lettura il testo si seleziona a pezzi con la pressione lunga (Franz, 02/10 20:31); durante la lettura
                // il tocco sui paragrafi resta per ripartire da lì.
                } else Quotable(waits.text, at) { SelectionContainer {
                    val shown = it.pixelbox.cmwatch.rules.OutcomeLine.forPhone(waits.text, stringResource(R.string.outcome_label))
                    ChatBody(shown, outcomeType)
                } }
                // Un tasto per sessione linkata, nell'ordine in cui compare; la pressione lunga apre il link com'era.
                stripped.buttons.forEach { b -> SessionButton(b, onOpen = { onOpenSession(b.session) }) }
                // Le prove citate come schede compatte coi loro tasti (app-prova-scheda-in-chat-11-11).
                ProvaCards(waits.text)
                // Le richieste citate come schede compatte, al posto del loro link: titolo, stato e immagini delle opzioni.
                SceltaCompatte(waits.ids)
                // Variante C: «Prossimi» e i consigli in colonna; tocco = nel campo, pressione lunga = invio.
                if (withSteps && parsed.steps.isNotEmpty()) Column(Modifier.padding(top = 2.dp)) {
                    Text(stringResource(R.string.next_steps), style = MaterialTheme.typography.labelMedium, color = Cm.text2)
                    parsed.steps.forEach { step -> NextStep(step, onEdit = { onStep(step) }, onSend = { onSendStep(step) }) }
                }
                if (cut) Text(stringResource(R.string.text_cut), style = MaterialTheme.typography.labelMedium, color = Cm.text2)
                // Il costo del turno sull'ultima voce: durata e token scritti (quelli letti comprendono la cache).
                turn?.let { t ->
                    val secs = (t.ended ?: 0) - (t.started ?: 0)
                    val parts = listOfNotNull(
                        // Sotto il minuto in secondi: «0 m» per un turno di 45 s diceva niente (provini 30/09).
                        secs.takeIf { t.started != null && t.ended != null && it > 0 }?.let { d -> if (d < 60) "$d s" else Durations.since(0, d) },
                        t.out?.let { o -> stringResource(R.string.turn_tokens, o) },
                    )
                    if (parts.isNotEmpty()) Text(parts.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = Cm.briefSecondary)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            CopyIconAction(text)
            // Esiti sempre leggibili a voce (regola del ▶: esiti, risposte e domande, oltre alla soglia dei 120 caratteri).
            val reading = LocalSpeaking.current == text
            if (reading) RatePill()
            // Il ▶ tondo come nel riepilogo e nel riquadro della master (Franz, 03/10 16:13), non l'altoparlante.
            FilledTonalIconButton(onClick = { onSpeak(text) }, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (reading) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, stringResource(if (reading) R.string.stop_reading else R.string.read_aloud),
                    tint = Cm.actionIcon, modifier = Modifier.size(20.dp),
                )
            }
            at?.let { Text(hhmm(it), style = MaterialTheme.typography.labelMedium, color = Cm.text2, modifier = Modifier.padding(start = 4.dp)) }
        }
    }
}

/**
 * «Apri in supervisor» col nome della sessione sotto, al posto del link `claude.ai/code/session_…` del testo (Franz, 21/10
 * 19:04): il tocco apre la sua chat qui; la pressione lunga apre il link com'era, nel browser o nell'app Claude.
 */
@Composable
private fun SessionButton(b: it.pixelbox.cmwatch.rules.SessionLinks.Button, onOpen: () -> Unit) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    // In evidenza la sessione che si apre, sotto «Apri in supervisor» (Franz 02/11 13:48: «la gerarchia deve essere invertita»).
    OptionButton(
        b.session, filled = false, onClick = onOpen, onLongClick = { runCatching { uri.openUri(b.url) } },
        modifier = Modifier.wrapContentWidth(), shape = MaterialTheme.shapes.large, tonal = Cm.surfaceHigh,
        note = stringResource(R.string.open_in_supervisor),
    )
}

/**
 * Lo stato preciso di un messaggio, sempre con la parola (Franz, 30/09 22:13): orologio mentre parte, una spunta quando è
 * sul canale, due quando la sessione l'ha ricevuto, azzurre quando Claude l'ha preso in carico e quando ha finito.
 */
@Composable
private fun StatusMark(st: ChatRules.Status, scheduledFor: Long? = null) {
    val (icon, tint, label) = when (st) {
        ChatRules.Status.SCHEDULED -> Triple(Icons.Rounded.Alarm, Cm.waiting, R.string.chat_scheduled)
        ChatRules.Status.OFFLINE -> Triple(Icons.Rounded.CloudOff, Cm.stale, R.string.chat_offline)
        ChatRules.Status.UPLOADING -> Triple(Icons.Rounded.CloudUpload, Cm.text2, R.string.chat_uploading)
        ChatRules.Status.SENDING -> Triple(Icons.Rounded.Schedule, Cm.text2, R.string.chat_sending)
        ChatRules.Status.SENT -> Triple(Icons.Rounded.Check, Cm.text2, R.string.chat_sent)
        ChatRules.Status.UNCERTAIN -> Triple(Icons.Rounded.HourglassTop, Cm.waiting, R.string.chat_uncertain)
        ChatRules.Status.FAILED -> Triple(Icons.Rounded.ErrorOutline, Cm.gone, R.string.chat_failed)
        ChatRules.Status.DELIVERED -> Triple(Icons.Rounded.DoneAll, Cm.text2, R.string.chat_delivered)
        ChatRules.Status.QUEUED -> Triple(Icons.Rounded.DoneAll, Cm.stale, R.string.chat_queued)
        ChatRules.Status.WORKING -> Triple(Icons.Rounded.DoneAll, Cm.busy, R.string.chat_working)
        ChatRules.Status.DONE -> Triple(Icons.Rounded.DoneAll, Cm.actionIcon, R.string.chat_done)
    }
    val text = if (st == ChatRules.Status.SCHEDULED && scheduledFor != null) stringResource(label, hhmm(scheduledFor)) else stringResource(label)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // Voce 3: si vede che il tocco è stato preso. Scala con rimbalzo, dissolvenza senza; alla prima composizione niente.
        val off = animationsOff()
        val scale = remember { androidx.compose.animation.core.Animatable(1f) }
        val fade = remember { androidx.compose.animation.core.Animatable(1f) }
        val seen = remember { arrayOf(st) }
        LaunchedEffect(st) {
            if (seen[0] != st && !off) {
                seen[0] = st
                scale.snapTo(0.9f); fade.snapTo(0.3f)
                launch { fade.animateTo(1f, androidx.compose.animation.core.tween(180, easing = CmMotion.easing)) }
                scale.animateTo(1f, CmMotion.bounceFloat)
            } else seen[0] = st
        }
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value; alpha = fade.value })
        Text(text, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}

/** Le letture che le schermate fanno da sole: non sono comandi dell'utente e non diventano righe «non consegnato». */
private val PASSIVE_OPS = setOf(it.pixelbox.cmwatch.contract.CmdOp.SCREEN, it.pixelbox.cmwatch.contract.CmdOp.LAST, it.pixelbox.cmwatch.contract.CmdOp.TRANSCRIPT, it.pixelbox.cmwatch.contract.CmdOp.FILE, it.pixelbox.cmwatch.contract.CmdOp.CHANGES, it.pixelbox.cmwatch.contract.CmdOp.DIFF)

@Composable
private fun SmallAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) =
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) { Icon(icon, label, tint = Cm.text2, modifier = Modifier.size(18.dp)) }

/**
 * L'anteprima dell'immagine allegata, piccola nel fumetto e letta ridotta (con l'immagine intera il fumetto restava vuoto);
 * tocco = visore a tutto schermo con lo zoom. Niente se il file non c'è più. app-anteprime-webp-27-11: un WebP o una GIF (`mime`, o
 * l'estensione) che si muovono girano a schermo, fermi col ▶ con le animazioni ridotte (MovingImage); `onTap` prende il posto del
 * visore (la bozza dal vivo accanto all'immagine).
 */
@Composable
private fun AttachmentThumb(
    path: String, maxW: androidx.compose.ui.unit.Dp = 240.dp, maxH: androidx.compose.ui.unit.Dp = 180.dp, fill: Boolean = false,
    mime: String? = null, onTap: (() -> Unit)? = null, onFull: () -> Unit = {},
) {
    var full by remember { mutableStateOf(false) }
    // Aperta a tutto schermo: chi la mostra lo sa (un risultato con questo file diventa visto, app-risultati-visti-03-11).
    androidx.compose.runtime.LaunchedEffect(full) { if (full) onFull() }
    // Il visore apre allo stato in cui il pizzico ha lasciato l'immagine (app-zoom-continuo-02-11); null = intera.
    var start by remember { mutableStateOf<ViewerStart?>(null) }
    val bmp = remember(path, fill) { decodeScaled(path, if (fill) 1080 else 720) } ?: return
    // `fill`: a tutta larghezza, alta secondo le proporzioni e al massimo il doppio della larghezza (gli screenshot del telefono).
    val box = if (fill) Modifier.fillMaxWidth().aspectRatio((bmp.width.toFloat() / bmp.height).coerceAtLeast(.5f)) else Modifier.widthIn(max = maxW).heightIn(max = maxH)
    // Il pizzico sull'anteprima (Franz 02/11 23:31: «deve essere continuo senza doppio tocco»): l'immagine cresce subito sopra la
    // chat seguendo le dita, in una finestra sovrapposta che non prende i tocchi; al rilascio, se è cresciuta, il visore si apre
    // allo stesso ingrandimento e con lo stesso punto sotto le dita, e lì si continua.
    // In pixel dello schermo (Franz 03/11 00:41: il punto dello zoom non era quello delle dita): anteprima, finestra sovrapposta e
    // visore stanno in finestre diverse, e le coordinate della finestra di una non valgono per l'altra.
    var thumb by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var pinch by remember { mutableStateOf<ThumbPinch?>(null) }
    var layerAt by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    // Segnata per lo zoom del testo: un pizzico che comincia qui è dell'immagine (app-zoom-testo-02-11).
    val images = LocalChatImages.current
    val me = remember { Any() }
    androidx.compose.runtime.DisposableEffect(images) { onDispose { images.remove(me) } }
    MovingImage(
        path, AnteprimeAnimate.capable(mime, path), bmp, stringResource(R.string.attach_image), contentScale = ContentScale.Crop, max = if (fill) 1080 else 720,
        modifier = box.onGloballyPositioned { c ->
            thumb = androidx.compose.ui.geometry.Rect(c.localToScreen(androidx.compose.ui.geometry.Offset.Zero), c.size.toSize())
            images[me] = c.boundsInWindow().let { r -> it.pixelbox.cmwatch.rules.ChatZoom.Area(r.left, r.top, r.right, r.bottom) }
        }.graphicsLayer { alpha = if (pinch != null) 0f else 1f }
            .clip(RoundedCornerShape(14.dp)).handCursor().clickable { if (onTap != null) onTap() else { start = null; full = true } }.pointerInput(path) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var p: ThumbPinch? = null
                    do {
                        val e = awaitPointerEvent()
                        if (e.changes.count { it.pressed } >= 2 || p != null) {
                            val c = e.calculateCentroid(useCurrent = true)
                            if (c.isSpecified) {
                                val at = androidx.compose.ui.geometry.Offset(thumb.left + c.x, thumb.top + c.y)
                                p = (p ?: ThumbPinch(at, at, 1f)).let { q -> q.copy(scale = (q.scale * e.calculateZoom()).coerceIn(1f, 8f), finger = at) }
                                pinch = p
                            }
                            e.changes.forEach { it.consume() }
                        }
                    } while (e.changes.any { it.pressed })
                    val done = p
                    if (done != null && done.scale > 1.05f) {
                        // Dove si vedeva l'immagine intera al rilascio: il visore riparte esattamente da lì. La finestra sovrapposta
                        // resta ferma finché il visore non è al suo posto (onShown), così fra le due non c'è un fotogramma vuoto.
                        start = ViewerStart(done.at(thumb, bmp.width.toFloat(), bmp.height.toFloat()))
                        full = true
                    } else pinch = null
                }
            },
    )
    pinch?.let { p ->
        // Sopra tutto, senza prendere i tocchi: le dita restano sull'anteprima, che continua a leggere il gesto.
        androidx.compose.ui.window.Popup(popupPositionProvider = OverlayAtOrigin, properties = androidx.compose.ui.window.PopupProperties(focusable = false, clippingEnabled = false)) {
            val d = androidx.compose.ui.platform.LocalDensity.current
            Box(Modifier.fillMaxSize().onGloballyPositioned { c -> layerAt = c.localToScreen(androidx.compose.ui.geometry.Offset.Zero) }
                .background(Cm.bg.copy(alpha = ((p.scale - 1f) / 0.6f).coerceIn(0f, 0.92f)))) {
                // Il riquadro dell'anteprima cresce attorno al punto dove sono cominciate le dita e lo segue (ZoomPan.pinched).
                val at = layerAt
                val r = p.box(thumb)
                if (at != null) androidx.compose.foundation.Image(
                    bmp, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset((r.left - at.x).roundToInt(), (r.top - at.y).roundToInt()) }
                        .size(with(d) { r.width.toDp() }, with(d) { r.height.toDp() })
                        .clip(RoundedCornerShape(14.dp * p.scale)),
                )
            }
        }
    }
    if (full) ImageViewer(path, start, onShown = { pinch = null }) { full = false; start = null; pinch = null }
}

/**
 * La finestra sovrapposta del pizzico sta all'origine della finestra dell'app e non si sposta mai (app-pinch-primo-tocco-09-11, Franz
 * 09/11 08:19: «il pinch to zoom non è centrato al primo tocco»). Un Popup nasce in alto a sinistra e, appena misurato, si sposta dove
 * dice il provider; lo spostamento della sola finestra non richiama onGloballyPositioned, così col provider di serie (sotto la bolla)
 * `layerAt` restava quello di partenza e l'immagine cresceva spostata in basso a destra di quanto la bolla dista dall'alto: sotto le
 * dita il velo scuro.
 */
internal object OverlayAtOrigin : androidx.compose.ui.window.PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize,
    ) = androidx.compose.ui.unit.IntOffset.Zero
}

/** Il pizzico in corso sull'anteprima, in pixel dello schermo: dove è cominciato, dove sono le dita, quanto è cresciuta. */
private data class ThumbPinch(val origin: androidx.compose.ui.geometry.Offset, val finger: androidx.compose.ui.geometry.Offset, val scale: Float) {
    private fun grow(r: it.pixelbox.cmwatch.rules.ZoomPan.Box) = it.pixelbox.cmwatch.rules.ZoomPan.pinched(r, origin.x, origin.y, scale, finger.x, finger.y)
    /** Il riquadro dell'anteprima, cresciuto. */
    fun box(thumb: androidx.compose.ui.geometry.Rect) = grow(it.pixelbox.cmwatch.rules.ZoomPan.Box(thumb.left, thumb.top, thumb.width, thumb.height))
    /** L'immagine intera dietro il riquadro (che la ritaglia al centro), cresciuta: quella che il visore riprende. */
    fun at(thumb: androidx.compose.ui.geometry.Rect, imageW: Float, imageH: Float) =
        grow(it.pixelbox.cmwatch.rules.ZoomPan.cropped(it.pixelbox.cmwatch.rules.ZoomPan.Box(thumb.left, thumb.top, thumb.width, thumb.height), imageW, imageH))
}

/** Lo stato da cui il visore riparte dopo il pizzico: dove si vedeva l'immagine intera, in pixel dello schermo. */
internal data class ViewerStart(val image: it.pixelbox.cmwatch.rules.ZoomPan.Box)

/** La prima pagina di un PDF a tutta larghezza (PdfRenderer); un PDF che non si apre lascia solo la scheda. */
@Composable
private fun PdfFirstPage(path: String, onClick: () -> Unit) {
    val page = remember(path) {
        runCatching {
            android.os.ParcelFileDescriptor.open(java.io.File(path), android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                android.graphics.pdf.PdfRenderer(fd).use { r ->
                    r.openPage(0).use { p ->
                        val w = 1080
                        val h = (w.toFloat() * p.height / p.width).toInt().coerceAtMost(w * 2)
                        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        p.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp.asImageBitmap()
                    }
                }
            }
        }.getOrNull()
    } ?: return
    androidx.compose.foundation.Image(
        page, null, contentScale = ContentScale.FillWidth, alignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(MaterialTheme.shapes.large).handCursor().clickable(onClick = onClick),
    )
}

/** Le prime righe di un file di testo in un riquadro; un testo più lungo sfuma in fondo. */
@Composable
private fun TextFirstLines(path: String, onClick: () -> Unit) {
    val (lines, more) = remember(path) {
        runCatching { it.pixelbox.cmwatch.rules.MediaPreview.firstLines(java.io.File(path).bufferedReader().use { r -> String(CharArray(16_000).let { b -> b.copyOf(r.read(b).coerceAtLeast(0)) }) }) }
            .getOrNull() ?: ("" to false)
    }
    if (lines.isEmpty()) return
    Box(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Cm.surfaceLow).border(1.dp, Cm.line, MaterialTheme.shapes.large)
            .handCursor().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(lines, style = MonoSmall.copy(color = Cm.text, fontSize = 12.5.sp, lineHeight = 19.sp))
        if (more) Box(Modifier.matchParentSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0.7f to androidx.compose.ui.graphics.Color.Transparent, 1f to Cm.surfaceLow)))
    }
}

/**
 * Decodifica un file immagine riducendolo fino a stare entro `max` pixel sul lato lungo e, se dato, entro `maxPixels` in tutto
 * (il visore: un mockup alto 824×6652 resta intero, prima diventava largo 206 px e ingrandito non si leggeva).
 */
internal fun decodeScaled(path: String, max: Int, maxPixels: Long = Long.MAX_VALUE): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > max || bounds.outWidth.toLong() / sample * (bounds.outHeight / sample) > maxPixels) sample *= 2
    android.graphics.BitmapFactory.decodeFile(path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })?.let { b -> it.pixelbox.cmwatch.mobile.share.ImageShrink.turned(b, it.pixelbox.cmwatch.mobile.share.ImageShrink.orientation(path)) }?.asImageBitmap()
}.getOrNull()

/**
 * L'immagine a tutto schermo su fondo nero; × per chiudere. Il gesto si legge sulla scatola, fuori dallo strato ingrandito
 * (Franz, 15/10 22:25: ingrandita si muoveva a un quarto della velocità del dito): lo spostamento segue il dito 1:1, lo zoom
 * resta attorno alle dita, i bordi tengono l'immagine, il doppio tocco ingrandisce o torna a 1x, al rilascio scivola con
 * l'inerzia. Il calcolo sta in ZoomPan, con i test. Decodifica fino a 3072 px per lato (prima 2048).
 */
@Composable
private fun ImageViewer(path: String, start: ViewerStart? = null, onShown: () -> Unit = {}, onClose: () -> Unit) {
    // Fino a 8192 px per lato e 16 milioni di pixel (64 MB): oltre, la scheda grafica non disegna la bitmap.
    val bmp = remember(path) { decodeScaled(path, 8192, 16_000_000L) }
    // Senza immagine niente visore, ma la finestra del pizzico va tolta lo stesso.
    if (bmp == null) { androidx.compose.runtime.SideEffect { onShown() }; return }
    // app-anteprime-webp-27-11: un WebP o una GIF che si muovono girano nel visore, anche con le animazioni ridotte: il tocco li ha aperti apposta.
    val moving = rememberMoving(path, 2048)
    PlayWhile(moving, visible = true)
    ImageViewer(bmp, start, onShown, onClose, moving)
}

/** Lo stesso visore per un file (Risultati, app-immagini-ingrandibili-03-11): decodifica fuori dal thread dell'interfaccia, poi a tutto schermo. */
@Composable
internal fun FileImageViewer(path: String, onClose: () -> Unit) {
    val bmp by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { decodeScaled(path, 8192, 16_000_000L) } }
    // app-anteprime-webp-27-11: anche qui un WebP o una GIF animati girano.
    val moving = rememberMoving(path, 2048)
    PlayWhile(moving, visible = true)
    bmp?.let { ImageViewer(it, null, {}, onClose, moving) }
}

/** Lo stesso visore per una bitmap già in memoria (le immagini di Funzioni, app-immagini-ingrandibili-03-11). */
@Composable
internal fun BitmapImageViewer(bmp: androidx.compose.ui.graphics.ImageBitmap, onClose: () -> Unit) = ImageViewer(bmp, null, {}, onClose)

@Composable
private fun ImageViewer(bmp: androidx.compose.ui.graphics.ImageBitmap, start: ViewerStart?, onShown: () -> Unit, onClose: () -> Unit, moving: androidx.compose.ui.graphics.painter.Painter? = null) {
    // A tutto schermo sotto le barre e senza l'animazione d'apertura del dialog: l'immagine compare dove il pizzico l'ha lasciata.
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val dialogWindow = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        androidx.compose.runtime.SideEffect { dialogWindow?.setWindowAnimations(0); dialogWindow?.setDimAmount(0f) }
        ZoomableImage(bmp, start, onShown, moving = moving) {
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(8.dp)) {
                Icon(Icons.Rounded.Close, stringResource(R.string.close), tint = Cm.text)
            }
        }
    }
}

/**
 * L'immagine che si ingrandisce e si sposta col dito, a tutta la scatola: il visore di una sola immagine e le pagine del visore delle
 * richieste (app-scheda-scelta-12-11). A 1x un dito solo non consuma niente, così la pagina scorre di lato; ingrandita, lo spostamento
 * è suo. `onZoom`: ingrandita o intera; `overlay` sta sopra l'immagine. `moving` (app-anteprime-webp-27-11): il WebP o la GIF che
 * girano al posto della bitmap, che resta per le misure.
 */
@Composable
internal fun ZoomableImage(
    bmp: androidx.compose.ui.graphics.ImageBitmap, start: ViewerStart?, onShown: () -> Unit, onZoom: (Boolean) -> Unit = {},
    moving: androidx.compose.ui.graphics.painter.Painter? = null,
    overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {},
) {
    var view by remember { mutableStateOf(it.pixelbox.cmwatch.rules.ZoomPan.View()) }
    var box by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    // Dal pizzico sull'anteprima: alla prima misura il visore si mette dove il pizzico ha lasciato l'immagine.
    var started by remember { mutableStateOf(start == null) }
    val scope = rememberCoroutineScope()
    val glide = remember { androidx.compose.animation.core.Animatable(androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset.VectorConverter) }
    val decay = androidx.compose.animation.splineBasedDecay<androidx.compose.ui.geometry.Offset>(androidx.compose.ui.platform.LocalDensity.current)
    fun fitted(): Pair<Float, Float> = it.pixelbox.cmwatch.rules.ZoomPan.fit(bmp.width.toFloat(), bmp.height.toFloat(), box.width.toFloat(), box.height.toFloat())
    // Fuori dai bordi o sotto 1x (dopo il passaggio) a fine gesto si torna allo stato valido più vicino, animando.
    val settling = remember { androidx.compose.animation.core.Animatable(0f) }
    fun settleIfNeeded() {
        val (cw, ch) = fitted()
        val from = view
        val to = it.pixelbox.cmwatch.rules.ZoomPan.settle(from, cw, ch, box.width.toFloat(), box.height.toFloat(), it.pixelbox.cmwatch.rules.ZoomPan.maxScale(cw, box.width.toFloat()))
        if (to == from) return
        scope.launch {
            settling.snapTo(0f)
            settling.animateTo(1f, androidx.compose.animation.core.tween(260)) {
                view = it.pixelbox.cmwatch.rules.ZoomPan.View(from.scale + (to.scale - from.scale) * value, from.x + (to.x - from.x) * value, from.y + (to.y - from.y) * value)
            }
        }
    }
    val zoomed = view.scale > 1f
    LaunchedEffect(zoomed) { onZoom(zoomed) }
    Box(
        Modifier.fillMaxSize().background(Cm.bg).onSizeChanged { box = it }.onGloballyPositioned { c ->
            if (!started && start != null && box.width > 0) {
                started = true
                val at = c.localToScreen(androidx.compose.ui.geometry.Offset.Zero)
                val (cw, ch) = fitted()
                view = it.pixelbox.cmwatch.rules.ZoomPan.handOff(start.image, at.x, at.y, cw, ch, box.width.toFloat(), box.height.toFloat())
                onShown()
            }
        }
            .pointerInput(bmp) {
                detectTapGestures(onDoubleTap = { p ->
                    scope.launch { glide.stop() }
                    val (cw, ch) = fitted()
                    view = it.pixelbox.cmwatch.rules.ZoomPan.doubleTap(view, p.x, p.y, cw, ch, box.width.toFloat(), box.height.toFloat())
                })
            }
            .pointerInput(bmp) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    scope.launch { glide.stop(); settling.stop() }
                    val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    do {
                        val e = awaitPointerEvent()
                        val zoom = e.calculateZoom()
                        val pan = e.calculatePan()
                        // A 1x un dito solo non sposta niente: lascia passare lo scorrimento e il tocco.
                        if (zoom != 1f || (view.scale > 1f && pan != androidx.compose.ui.geometry.Offset.Zero)) {
                            val c = e.calculateCentroid(useCurrent = false)
                            val (cw, ch) = fitted()
                            view = it.pixelbox.cmwatch.rules.ZoomPan.step(view, zoom, pan.x, pan.y, c.x, c.y, cw, ch, box.width.toFloat(), box.height.toFloat(), it.pixelbox.cmwatch.rules.ZoomPan.maxScale(cw, box.width.toFloat()))
                            e.changes.forEach { ch -> if (ch.positionChanged()) ch.consume() }
                        }
                        e.changes.firstOrNull()?.let { tracker.addPointerInputChange(it) }
                    } while (e.changes.any { it.pressed })
                    val (cw0, ch0) = fitted()
                    if (it.pixelbox.cmwatch.rules.ZoomPan.settle(view, cw0, ch0, box.width.toFloat(), box.height.toFloat(), it.pixelbox.cmwatch.rules.ZoomPan.maxScale(cw0, box.width.toFloat())) != view) settleIfNeeded()
                    else if (view.scale > 1f) {
                        val v = tracker.calculateVelocity()
                        val from = view
                        scope.launch {
                            glide.snapTo(androidx.compose.ui.geometry.Offset.Zero)
                            glide.animateDecay(androidx.compose.ui.geometry.Offset(v.x, v.y), decay) {
                                val (cw, ch) = fitted()
                                view = it.pixelbox.cmwatch.rules.ZoomPan.clamp(from.copy(x = from.x + value.x, y = from.y + value.y), cw, ch, box.width.toFloat(), box.height.toFloat())
                            }
                        }
                    }
                }
            },
    ) {
        val shown = Modifier.fillMaxSize().graphicsLayer { scaleX = view.scale; scaleY = view.scale; translationX = view.x; translationY = view.y }
        if (moving != null) androidx.compose.foundation.Image(moving, stringResource(R.string.attach_image), contentScale = ContentScale.Fit, modifier = shown)
        else androidx.compose.foundation.Image(bmp, stringResource(R.string.attach_image), contentScale = ContentScale.Fit, modifier = shown)
        overlay()
    }
}

/**
 * Testata fissa e compatta (Franz, 30/09 22:01: «grafica premium»): stato ed età, contesto ad anello, ⋮ con Segui, Apri
 * in Claude e Terminale; sotto modello ed effort toccabili (contratto 1.12) e, se ci sono, obiettivo e bassa priorità. Il
 * nome e la forma dell'account stanno nel menu delle sessioni in alto.
 */
@Composable
private fun SheetHeader(
    s: Session, now: Long, choices: Choices?, canTune: Boolean, actions: SheetActions, showTerminal: Boolean,
    model: it.pixelbox.cmwatch.contract.Model? = s.model, effort: String? = s.effort,
    modelNext: Boolean = false, effortNext: Boolean = false,
    /** Il fondo della testata: il foglio per la master, il nero per le altre. */
    bg: androidx.compose.ui.graphics.Color = Cm.bg,
    /** Contratto 1.25: il PC accetta /exit per questa sessione; il menu offre di chiuderla, dopo una conferma. */
    canExit: Boolean = false,
    quota: it.pixelbox.cmwatch.contract.QuotaAccount? = null,
    lead: (@Composable RowScope.() -> Unit)? = null,
    notesInHeader: Boolean = true,
    /** Contratto 1.72: il tocco sulla pillola delle modifiche; null = il relay non ha l'op `changes`. */
    onChanges: (() -> Unit)? = null,
) {
    var picker by remember { mutableStateOf<String?>(null) }   // "tune": il foglio di modello ed effort
    var ctxSheet by remember { mutableStateOf(false) }
    val tunable = canTune && choices != null && s.state != SessionState.GONE
    // Contratto 1.37: il consiglio di fable-director, dentro il foglio; il puntino solo se la scelta attuale è diversa.
    val advice = it.pixelbox.cmwatch.rules.MasterService.advice(s, choices, now)
    // Sul telefono la pillola è la prima voce del menu ⋮, col puntino sul ⋮: la testata resta su una riga (Franz, 16/10 13:08).
    val changes = DiffRules.pill(s)
    val changesMenu = changes != null && DiffRules.inMenu(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp)
    var changesInline by remember(s.name) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().background(bg)) {
        Row(Modifier.fillMaxWidth().padding(start = if (lead != null) 16.dp else 12.dp, end = 0.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // Una riga sola: modello, quota, contesto e menu. Lo stato e il tempo vanno nella riga dal vivo in fondo alla chat
            // (Franz, 30/09 23:01: «disordinata», «lavora 5 h potrebbe essere rimosso»).
            // Modello ed effort in una pillola sola, «Opus 5.5 · medium», che apre un foglio con le due scelte (osservazioni del 03/10:
            // troppi comandi in testa).
            // Contratto 1.54: la modalità dei permessi in coda col segno del terminale (mockup del 14/10), se non è quella normale.
            val tune = listOfNotNull(ModelText.short(model) ?: stringResource(R.string.model_title), effort).joinToString(" · ")
            // Sul tablet il nome e lo stato a sinistra, nel posto che resta; le pillole a destra (mockup della plancia).
            if (lead != null) Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { lead() }
            // Tre pillole uguali (variante A, scelta da Franz il 09/10 alle 17:50): modello, quota delle 5 ore con l'ora in cui si
            // azzera, contesto; ognuna si tocca. Se la riga non ci sta la quota si accorcia (`MeterPills`).
            MeterPills(
                fill = lead == null,
                tune = { TunePill(tune, tunable, dot = tunable && advice?.dot == true, mode = s.permissionMode) { picker = "tune" } },
                quota = quota?.h5?.let { pct -> { form -> QuotaPill(pct, quota.resetH5, quota.stale, now, form, onClick = actions.overview) } },
                context = s.context?.let { pct -> { ContextPill(pct, enabled = tunable) { ctxSheet = true } } },
                changes = changes?.takeIf { !changesMenu }?.let { c -> { ChangesPill(c, onChanges) } },
                onChangesInline = { if (changesInline != it) changesInline = it },
            ) {
            SessionMoreMenu(s, actions, showTerminal, canExit, bg, changes, changesMenu, onChanges)
            }
        }
        // Contratto 1.72: «4 file · +8 −2» nella riga delle pillole quando ci sta (MeterPills), altrimenti in una riga sua sotto.
        // Anche su una sessione chiusa: la cartella c'è ancora e la vista funziona.
        changes?.takeIf { !changesMenu && !changesInline }?.let { c -> ChangesPill(c, onChanges, Modifier.padding(start = if (lead != null) 16.dp else 12.dp, top = 6.dp)) }
        val goalNote = SessionsText.goalLine(s, stringResource(R.string.goal)).takeIf { notesInHeader }
        val notes = listOfNotNull(
            goalNote,
            SessionsText.priority(s, stringResource(R.string.low_priority), stringResource(R.string.low_priority_offered)).takeIf { notesInHeader },
            SessionsText.window(s, stringResource(R.string.no_window)),
        )
        // app-play-lettura-ovunque-27-11: l'obiettivo (la prima nota, se c'è) va a capo e non si apre al tocco: oltre una riga ha il ▶.
        notes.forEachIndexed { i, n ->
            if (i == 0 && goalNote != null) LongText(n, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.labelMedium, color = Cm.briefLabel)
            else Text(n, style = MaterialTheme.typography.labelMedium, color = Cm.briefLabel, modifier = Modifier.padding(horizontal = 16.dp))
        }
        // Senza note sotto le pillole lo stesso margine di sopra, così stanno al centro della barra (Franz, 10/10 14:32: «riduci barra»).
        Spacer(Modifier.height(if (notes.isEmpty() && (changes == null || changesMenu || changesInline)) 2.dp else 8.dp))
        HorizontalDivider(color = Cm.line)
    }
    if (ctxSheet) s.context?.let { pct -> ContextSheet(pct, it.pixelbox.cmwatch.rules.ContextActions.wider(s.copy(model = model), choices), actions) { ctxSheet = false } }
    // Il pannello Modello ed effort, dalla pillola (bozza approvata da Franz il 07/10 alle 00:06).
    if (picker != null && choices != null) TunePanel(choices, model?.id, effort, advice, onModel = actions.setModel, onEffort = actions.setEffort, onDismiss = { picker = null }, session = s, onPermission = actions.setPermission, modelNext = modelNext, effortNext = effortNext)
}

/**
 * Il menu ⋮ della sessione (app-menu-sessione-03-11), lo stesso dalla riga dei dati (la master) e dalla testata col nome (una sessione,
 * app-posizioni-sistema-27-11 gruppo 2): pannello, voci spiegate, e Chiudi la sessione dopo la conferma.
 */
@Composable
private fun SessionMoreMenu(
    s: Session, actions: SheetActions, showTerminal: Boolean, canExit: Boolean, bg: androidx.compose.ui.graphics.Color,
    changes: it.pixelbox.cmwatch.contract.ChangesCount?, changesMenu: Boolean, onChanges: (() -> Unit)?,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menu = true }, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more), tint = Cm.text2) }
        if (changesMenu) Box(Modifier.align(Alignment.TopEnd).padding(top = 7.dp, end = 7.dp).size(10.dp).background(bg, CircleShape).padding(2.dp).background(Cm.actionIcon, CircleShape))
        // Il menu della sessione come quello dell'app (Franz, 03/10 15:26): pannello, voci spiegate.
        if (menu) {
            // Un menu solo, lo stesso dalla home e dalla plancia (app-menu-sessione-03-11): le voci da SessionMenu.
            val st0 = actions.menuState ?: it.pixelbox.cmwatch.contract.State(v = 1, ts = 0, host = "", sessions = (actions.sessions + s).distinctBy { x -> x.name })
            val items = it.pixelbox.cmwatch.rules.SessionMenu.entries(s, st0, actions.mine, changes = changes != null && changesMenu, terminal = showTerminal, canExit = canExit)
            val acts = closeActions(s, actions, SessionMenuActions(
                changes = { onChanges?.invoke() },
                changesTitle = changes?.let { c -> DiffRules.menuLine(stringResource(R.string.changes_title), pluralStringResource(R.plurals.changes_files, c.files, c.files), c) },
                changesSub = stringResource(R.string.changes_open),
                prove = actions.openMine?.let { o -> { o(it.pixelbox.cmwatch.rules.SessionMenu.Kind.PROVE) } },
                decidi = actions.openMine?.let { o -> { o(it.pixelbox.cmwatch.rules.SessionMenu.Kind.DECIDI) } },
                guarda = actions.openMine?.let { o -> { o(it.pixelbox.cmwatch.rules.SessionMenu.Kind.GUARDA) } },
                seguiti = actions.openMine?.let { o -> { o(it.pixelbox.cmwatch.rules.SessionMenu.Kind.SEGUITI) } },
                follow = actions.follow, askMaster = actions.askMaster, openInClaude = actions.openInClaude, terminal = actions.terminal,
                restartClean = actions.handoff,
            ))
            MenuPanel(onDismiss = { menu = false }, entries = sessionMenuEntries(s, items, acts), bottom = { close -> SessionMenuHolds(s, items, acts, close) }) {
                SessionBadge(s, 20.dp)
                Text(
                    s.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = Cm.text,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * app-tieni-premuto-28-11 (Franz 28/11 16:22): il tasto rosso del menu fa quello che faceva «Salva e chiudi» della carta «Chiudere X?»
 * (handoff, poi /exit), o /exit dove il salvataggio non c'è (la master, un relay senza «close»); «Chiudi senza salvare» resta una voce,
 * con l'Annulla di 5 s che è la sua conferma (voce 4 di app-animazioni-seconde-26-11).
 */
@Composable
private fun closeActions(s: Session, actions: SheetActions, a: SessionMenuActions): SessionMenuActions {
    val undo = stringResource(R.string.undo_close, s.name)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val exit: () -> Unit = { actions.slash("exit", null) }
    return SessionMenuActions(
        changes = a.changes, changesTitle = a.changesTitle, changesSub = a.changesSub, prove = a.prove, decidi = a.decidi, guarda = a.guarda,
        seguiti = a.seguiti, follow = a.follow, askMaster = a.askMaster, openInClaude = a.openInClaude, terminal = a.terminal,
        restartClean = a.restartClean,
        exit = actions.closeSave ?: exit,
        exitNoSave = actions.closeSave?.let { _ -> { Undo.later(scope, undo, exit) } },
    )
}

/**
 * Il ⋮ della master nel suo foglio sul telefono (app-posizioni-sistema-27-11 gruppo 4): le voci del ⋮ di prima (SessionMenu: Tocca a te,
 * Segui, Apri in Claude, Ricomincia pulita) e in fondo Chiudi, con la sua conferma. app-barra-stato-28-11: modello ed effort, quota,
 * contesto e note stanno nella barra di stato del foglio e in Dettagli, gli Avvisi in Per te, le Modifiche nella loro tendina: qui non si
 * ripetono.
 */
@Composable
private fun MasterSheetMore(s: Session, actions: SheetActions, showTerminal: Boolean, canExit: Boolean) {
    var menu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menu = true }, modifier = Modifier.size(44.dp).testTag("foglio-altro")) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more), tint = Cm.text2) }
        if (menu) {
            val st0 = actions.menuState ?: it.pixelbox.cmwatch.contract.State(v = 1, ts = 0, host = "", sessions = (actions.sessions + s).distinctBy { x -> x.name })
            val items = it.pixelbox.cmwatch.rules.SessionMenu.entries(s, st0, actions.mine, changes = false, terminal = showTerminal, canExit = canExit)
            val acts = closeActions(s, actions, SessionMenuActions(
                prove = actions.openMine?.let { o -> { o(it.pixelbox.cmwatch.rules.SessionMenu.Kind.PROVE) } },
                decidi = actions.openMine?.let { o -> { o(it.pixelbox.cmwatch.rules.SessionMenu.Kind.DECIDI) } },
                guarda = actions.openMine?.let { o -> { o(it.pixelbox.cmwatch.rules.SessionMenu.Kind.GUARDA) } },
                seguiti = actions.openMine?.let { o -> { o(it.pixelbox.cmwatch.rules.SessionMenu.Kind.SEGUITI) } },
                follow = actions.follow, askMaster = actions.askMaster, openInClaude = actions.openInClaude, terminal = actions.terminal,
                restartClean = actions.handoff,
            ))
            val entries = sessionMenuEntries(s, items, acts)
            PanelShell(onDismiss = { menu = false }, header = {
                SessionBadge(s, 20.dp)
                Text(
                    s.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = Cm.text,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.weight(1f),
                )
            }, tag = "foglio-menu") { close ->
                entries.forEachIndexed { i, e -> SheetMoreRow(e.icon, e.title, e.sub, first = i == 0) { close(); e.onClick() } }
                // app-tieni-premuto-28-11: in fondo i tasti da tenere premuto, gli stessi del ⋮ di ogni sessione.
                SessionMenuHolds(s, items, acts, close)
            }
        }
    }
}

/** Una voce del ⋮ del foglio della master (gruppo 4), nella forma delle voci dei menu a pannello (MenuItem): icona, titolo, una riga. */
@Composable
private fun SheetMoreRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, first: Boolean, enabled: Boolean = true, destructive: Boolean = false, onClick: () -> Unit) {
    val tone = if (destructive) V3.Red else V3.Tx2
    Box(Modifier.alpha(if (enabled) 1f else 0.45f)) {
        V3Row(first, if (enabled) onClick else null, { Icon(icon, null, tint = tone, modifier = Modifier.size(22.dp)) }) {
            Text(title, style = V3.Name.copy(color = if (destructive) V3.Red else V3.Tx))
            if (sub.isNotEmpty()) Text(sub, style = V3.Small)
        }
    }
}

/** Una sezione della tendina che scorre (gruppo 2): le schede una sotto l'altra. */
@Composable
private fun ShadeList(content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    val shade = remember(scroll) { ShadeScroll(scroll) }
    CompositionLocalProvider(LocalShadeScroll provides shade) {
        Column(
            // app-barra-stato-28-11: alta quanto il suo contenuto; scorre solo quando la tendina arriva al campo.
            Modifier.fillMaxWidth().onPlaced { shade.view = it }.verticalScroll(scroll).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
        )
    }
}

/** La riga di una sezione vuota della tendina (gruppo 2). */
@Composable
private fun ShadeNone(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Cm.text2, modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 14.dp))

/**
 * La scheda Dettagli della sessione (app-posizioni-sistema-27-11, gruppo 2): quello che stava nella riga dei dati della testata e sotto,
 * con le stesse pillole e gli stessi tocchi. Modello ed effort aprono il pannello Modello ed effort (tenuta premuta, la scheda dei
 * permessi); la quota delle 5 ore porta a Utilizzo; il contesto apre il suo foglio (app-barra-stato-28-11: l'anellino è uscito dal campo, sta
 * nella barra di stato); poi obiettivo, priorità e finestra, a capo. Le modifiche hanno la loro scheda.
 */
@Composable
private fun SessionDetailsBody(
    s: Session, now: Long, choices: Choices?, canTune: Boolean, actions: SheetActions,
    model: it.pixelbox.cmwatch.contract.Model?, effort: String?, modelNext: Boolean, effortNext: Boolean,
    quota: it.pixelbox.cmwatch.contract.QuotaAccount?, notesInHeader: Boolean,
    /** Il foglio del contesto; null = spento (nessuna scelta dal relay, sessione chiusa). */
    onCtx: (() -> Unit)? = null,
) {
    var picker by remember { mutableStateOf(false) }
    val tunable = canTune && choices != null && s.state != SessionState.GONE
    val advice = it.pixelbox.cmwatch.rules.MasterService.advice(s, choices, now)
    val tune = listOfNotNull(ModelText.short(model) ?: stringResource(R.string.model_title), effort).joinToString(" · ")
    val goalNote = SessionsText.goalLine(s, stringResource(R.string.goal)).takeIf { notesInHeader }
    val notes = listOfNotNull(
        goalNote,
        SessionsText.priority(s, stringResource(R.string.low_priority), stringResource(R.string.low_priority_offered)).takeIf { notesInHeader },
        SessionsText.window(s, stringResource(R.string.no_window)),
    )
    val shape = RoundedCornerShape(14.dp)
    val h5 = quota?.h5
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Column(Modifier.fillMaxWidth().clip(shape).background(V3.S1).border(1.dp, V3.Line, shape).testTag("dettagli")) {
            DetailRow(stringResource(R.string.details_model), 0) {
                TunePill(tune, tunable, dot = tunable && advice?.dot == true, mode = s.permissionMode) { picker = true }
            }
            if (quota != null && h5 != null) DetailRow(stringResource(R.string.details_quota), 1) {
                QuotaPill(h5, quota.resetH5, quota.stale, now, QuotaForm.FULL, onClick = actions.overview)
            }
            val ctx = s.context?.takeIf { s.state != SessionState.GONE }
            if (ctx != null) DetailRow(stringResource(R.string.details_ctx), 2) { ContextPill(ctx, enabled = onCtx != null) { onCtx?.invoke() } }
            notes.forEachIndexed { i, n ->
                Column(Modifier.fillMaxWidth().tendinaRow((if (ctx != null) 3 else 2) + i)) {
                    HorizontalDivider(color = V3.Line)
                    if (i == 0 && goalNote != null) LongText(n, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = Cm.briefLabel)
                    else Text(n, style = MaterialTheme.typography.labelMedium, color = Cm.briefLabel, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                }
            }
        }
    }
    if (picker && choices != null) TunePanel(choices, model?.id, effort, advice, onModel = actions.setModel, onEffort = actions.setEffort, onDismiss = { picker = false }, session = s, onPermission = actions.setPermission, modelNext = modelNext, effortNext = effortNext)
}

/** Una riga di Dettagli (gruppo 2): il nome a sinistra, la pillola di prima a destra; la [row]-esima riga della tendina. */
@Composable
private fun DetailRow(label: String, row: Int, value: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().tendinaRow(row)) {
        if (row > 0) HorizontalDivider(color = V3.Line)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(label, style = V3.Name.copy(fontSize = 15.sp), maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.weight(1f))
            value()
        }
    }
}

/** La proposta del contesto pieno sopra il campo (contratto 1.37): «Contesto al 64%», «Fallo», ×. */
@Composable
private fun ContextNudge(pct: Int, onGo: () -> Unit, onDismiss: () -> Unit, inBox: Boolean = false) {
    Row(
        // Dentro il riquadro «Contesto» (app-riquadri-chiusi-16-11) senza una scheda sua: lo sfondo è quello del riquadro.
        if (inBox) Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 6.dp)
        else Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp).clip(RoundedCornerShape(14.dp)).background(Cm.surfaceHigh).padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.Layers, null, tint = Cm.briefWarn, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.ctx_nudge, pct), style = MaterialTheme.typography.labelLarge, color = Cm.text, maxLines = 1)
            Text(stringResource(R.string.ctx_nudge_sub), style = MaterialTheme.typography.bodySmall, color = Cm.text2, maxLines = 1)
        }
        FilledTonalButton(onClick = onGo) { Text(stringResource(R.string.ctx_nudge_go)) }
        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.close), tint = Cm.text2) }
    }
}

/**
 * Il foglio del contesto: «Scrivi l'handoff e riparti pulita» (pieno dall'80 %, `ContextActions.urgent`), «Compatta» e,
 * se il modello ha una finestra più grande fra le scelte, «Passa alla finestra da 1M». Sono prompt normali alla sessione.
 */
@Composable
private fun ContextSheet(pct: Int, wider: it.pixelbox.cmwatch.contract.Model?, actions: SheetActions, onClose: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Cm.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.ctx_title, pct), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text)
            // Contratto 1.37: «Handoff, poi /clear», pieno dal 60 % (mockup approvato il 05/10 21:07); le voci spiegate sotto.
            val handoff = { actions.handoff?.invoke(); onClose() }
            val two: @Composable (Int, Int) -> Unit = { title, sub ->
                Column(Modifier.fillMaxWidth()) {
                    Text(stringResource(title))
                    Text(stringResource(sub), style = MaterialTheme.typography.bodySmall, modifier = Modifier.alpha(.8f))
                }
            }
            if (actions.handoff == null) Unit
            else if (it.pixelbox.cmwatch.rules.ContextActions.band(pct) != null) {
                Button(onClick = handoff, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary)) { two(R.string.ctx_handoff_clear, R.string.ctx_handoff_clear_sub) }
            } else FilledTonalButton(onClick = handoff, modifier = Modifier.fillMaxWidth()) { two(R.string.ctx_handoff_clear, R.string.ctx_handoff_clear_sub) }
            FilledTonalButton(onClick = { actions.send(PhonePrimary.Target.PROMPT, "/compact"); onClose() }, modifier = Modifier.fillMaxWidth()) { two(R.string.ctx_compact, R.string.ctx_compact_sub) }
            wider?.let { m -> FilledTonalButton(onClick = { actions.setModel(m.id); onClose() }, modifier = Modifier.fillMaxWidth()) { two(R.string.ctx_wider, R.string.ctx_wider_sub) } }
        }
    }
}

/**
 * Le opzioni di una domanda, uguali dovunque (chat, fila «Ti aspettano», «Per te»; consulenza del 02/10): la prima piena
 * se è l'azione della schermata, le altre tonali; con il rischio alto la risposta vuole la pressione lunga
 * (`QuestionRules.needsLongPress`), e il tocco breve lo ricorda.
 */
@Composable
internal fun QuestionOptions(
    q: it.pixelbox.cmwatch.contract.Question, firstFilled: Boolean, holdHint: Boolean, onHold: () -> Unit, onAnswer: (Int) -> Unit,
    /** Il fondo delle opzioni non piene; sulle card del riepilogo un velo del primario, che resta visibile. */
    tonal: androidx.compose.ui.graphics.Color = Cm.surface,
    /** Stile «Studio e Diretta» (30/10): un'opzione per riga col numero, la consigliata a bordo chiaro, mai piena. */
    v3: Boolean = false,
) {
    val long = QuestionRules.needsLongPress(q.tier)
    if (long) Text(
        stringResource(if (holdHint) R.string.question_hold else R.string.question_high_risk),
        style = MaterialTheme.typography.labelLarge, color = if (holdHint) Cm.waiting else Cm.briefAlert,
    )
    // Righe B (Franz, 03/10 15:18: tasti sproporzionati): 44 dp; due o tre opzioni brevi in parti uguali su una riga.
    val inline = !v3 && QuestionRules.inline(q.options)
    // Contratto 1.53: piena l'opzione consigliata, e sotto ogni tasto la riga che la spiega.
    val primary = QuestionRules.primaryIndex(q.options)
    val recommended = stringResource(R.string.option_recommended)
    val button: @Composable (Int, it.pixelbox.cmwatch.contract.Option, Modifier, androidx.compose.ui.graphics.Shape) -> Unit = { i, o, m, shape ->
        OptionButton(
            QuestionRules.optionLabel(o).let { l -> if (v3) l.removePrefix("${o.n} · ") else l }, filled = i == primary && firstFilled, note = QuestionRules.optionNote(o, recommended),
            onClick = { if (long) onHold() else onAnswer(o.n) },
            onLongClick = if (long) ({ onAnswer(o.n) }) else null,
            modifier = m, shape = if (v3) RoundedCornerShape(14.dp) else shape, center = inline, tonal = tonal,
            number = if (v3) o.n else null, outlined = v3 && i == primary,
        )
    }
    // app-tieni-premuto-28-11: l'opzione consigliata di una domanda che pubblica («Deploy now?») lascia l'elenco e diventa il tasto ambra da
    // tenere premuto 1,5 s, sotto le altre; le altre restano com'erano.
    val hold = remember(q) { TieniPremuto.holdOption(q) }
    val shown = q.options.filter { o -> o.n != hold }
    if (inline) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        val last = shown.lastIndex
        shown.forEachIndexed { k, o ->
            val start = if (k == 0) 22.dp else 6.dp
            val end = if (k == last) 22.dp else 6.dp
            button(q.options.indexOf(o), o, Modifier.weight(1f), RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end))
        }
    } else shown.forEach { o -> button(q.options.indexOf(o), o, Modifier.fillMaxWidth(), CircleShape) }
    q.options.firstOrNull { o -> o.n == hold }?.let { o ->
        HoldButton(
            stringResource(R.string.hold_publish), onDone = { onAnswer(o.n) }, holdMs = TieniPremuto.holdMs(TieniPremuto.Place.PUBBLICA), tone = HoldTone.AMBER,
            icon = Icons.Outlined.RocketLaunch, a11y = stringResource(R.string.hold_publish) + ": " + QuestionRules.optionLabel(o), said = stringResource(R.string.hold_said_publish),
            tag = "domanda-pubblica",
        )
    }
}

/**
 * Contratto 1.58: quota finita. Una riga e i tasti delle strade che il relay propone; «passa a un'altra sessione» apre la
 * lista delle sessioni vive, un tasto per ognuna.
 */
@Composable
private fun QuotaLimitCard(e: it.pixelbox.cmwatch.contract.Event, passTargets: List<String>, onRoute: (String) -> Unit) {
    val words = it.pixelbox.cmwatch.rules.AlertEvents.Words(
        stringResource(R.string.quota_way_other), stringResource(R.string.quota_way_reset), stringResource(R.string.quota_way_pass),
        stringResource(R.string.quota_way_model),
    )
    val ways = it.pixelbox.cmwatch.rules.AlertEvents.ways(e, words) { s ->
        java.time.Instant.ofEpochSecond(s).atZone(java.time.ZoneId.systemDefault()).toLocalTime().toString().take(5)
    }
    var picking by remember(e.key) { mutableStateOf(false) }
    Surface(color = Cm.surfaceHigh, shape = MaterialTheme.shapes.extraLarge, border = BorderStroke(2.dp, Cm.gone)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(e.title, style = MaterialTheme.typography.bodyLarge, color = Cm.text)
            ways.forEachIndexed { i, w ->
                OptionButton(w.label, filled = i == 0, onClick = { w.arg?.let(onRoute) ?: run { picking = !picking } }, onLongClick = null)
            }
            if (picking) passTargets.forEach { name ->
                OptionButton(name, filled = false, onClick = { onRoute(it.pixelbox.cmwatch.rules.AlertEvents.passArg(name)) }, onLongClick = null)
            }
        }
    }
}

/** Contratto 1.61: il turno finito in errore, una riga e «Continua», che manda alla sessione il testo del relay. */
@Composable
private fun TurnFailedCard(e: it.pixelbox.cmwatch.contract.Event, onContinue: (String) -> Unit) {
    Surface(color = Cm.surfaceHigh, shape = MaterialTheme.shapes.extraLarge, border = BorderStroke(2.dp, Cm.waiting)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(e.title, style = MaterialTheme.typography.bodyLarge, color = Cm.text)
            e.continueText?.takeIf { it.isNotBlank() }?.let { text ->
                OptionButton(stringResource(R.string.turn_continue), filled = true, onClick = { onContinue(text) }, onLongClick = null)
            }
        }
    }
}

/** Un'opzione della domanda: piena la prima, tonali le altre; con il rischio alto risponde solo la pressione lunga. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OptionButton(
    label: String, filled: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier.fillMaxWidth(), shape: androidx.compose.ui.graphics.Shape = CircleShape, center: Boolean = false,
    tonal: androidx.compose.ui.graphics.Color = Cm.surface,
    /** Contratto 1.53: «consigliata · spiegazione», una riga sotto l'etichetta. */
    note: String? = null, number: Int? = null, outlined: Boolean = false,
) {
    Surface(
        // Tasti B (app-sessioni-compatte-06-11): la consigliata e l'azione principale col velo e il bordo ambra, mai il bianco pieno.
        border = if (outlined || filled) androidx.compose.foundation.BorderStroke(1.dp, V3.Wait.copy(alpha = 0.6f)) else null,
        color = if (outlined || filled) V3.Wait.copy(alpha = 0.14f).compositeOver(tonal) else tonal, contentColor = if (outlined || filled) V3.Wait else Cm.text,
        shape = shape,
        modifier = modifier.heightIn(min = 44.dp).clip(shape).handCursor().combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(Modifier.padding(horizontal = if (number != null) 14.dp else 18.dp, vertical = 10.dp), horizontalArrangement = if (center) Arrangement.Center else Arrangement.spacedBy(10.dp)) {
            number?.let { n ->
                Box(Modifier.size(22.dp).clip(CircleShape).background(if (outlined) V3.Wait else androidx.compose.ui.graphics.Color.Transparent).then(if (outlined) Modifier else Modifier.border(1.5.dp, V3.Tx2, CircleShape)), contentAlignment = Alignment.Center) {
                    Text(n.toString(), style = V3.Meter.copy(color = if (outlined) V3.Bg else V3.Tx2))
                }
            }
            Column {
                Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize), maxLines = if (center) 1 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
                if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = Cm.text2)
            }
        }
    }
}

/**
 * Una tabella del testo (Franz, 02/10 21:11): stretta (`MarkdownTable.compact`) resta una griglia con l'intestazione in
 * grassetto; larga diventa una scheda per riga, titolo dalla prima colonna e «intestazione: valore» per le altre.
 */
@Composable
private fun TableBlock(t: it.pixelbox.cmwatch.rules.MarkdownTable.Table) {
    // Per la copia (CopiaChat): quale tabella è, e di ogni cella riga e colonna.
    val id = remember { Any() }
    if (it.pixelbox.cmwatch.rules.MarkdownTable.compact(t)) Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            t.header.forEachIndexed { k, h -> CopyAs(it.pixelbox.cmwatch.rules.CopiaChat.Role.Cell(id, 0, k)) { LinkText(linked(h), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text2, modifier = Modifier.weight(1f)) } }
        }
        t.rows.forEachIndexed { i, r ->
            HorizontalDivider(color = Cm.line)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                r.forEachIndexed { k, c -> CopyAs(it.pixelbox.cmwatch.rules.CopiaChat.Role.Cell(id, i + 1, k)) { LinkText(linked(c), style = MaterialTheme.typography.bodyMedium, color = Cm.text, modifier = Modifier.weight(1f)) } }
            }
        }
    } else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        it.pixelbox.cmwatch.rules.MarkdownTable.cards(t).forEachIndexed { i, c ->
            Surface(color = Cm.surface, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (c.title.isNotBlank()) CopyAs(it.pixelbox.cmwatch.rules.CopiaChat.Role.Cell(id, i + 1, 0, t.header)) { LinkText(linked(c.title), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = Cm.text) }
                    c.lines.forEach { line ->
                        val head = line.substringBefore(": ")
                        CopyAs(it.pixelbox.cmwatch.rules.CopiaChat.Role.Cell(id, i + 1, t.header.indexOf(head).coerceAtLeast(0), t.header)) { LinkText(
                            androidx.compose.ui.text.buildAnnotatedString {
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = Cm.text2)); append("$head: "); pop()
                                append(linked(line.substringAfter(": ")))
                            },
                            style = MaterialTheme.typography.bodyMedium, color = Cm.text,
                        ) }
                    }
                }
            }
        }
    }
}

/** I nomi dei compiti da mostrare in chat e cosa fa il tocco su uno (Franz 01/11 21:31). */
/** app-bozze-link-19-11: i file visivi del turno e come aprirne uno, per le bozze citate nel testo. */
class BozzeOpen(val files: List<String>, val open: (Int) -> Unit)
class TaskLinks(val names: Map<String, String>, val bozze: BozzeOpen? = null, val open: (String) -> Unit)
val LocalTaskLinks = staticCompositionLocalOf { TaskLinks(emptyMap()) {} }

/** Il corpo di una risposta: testo, tabelle, il riquadro «Da te» e «Non provato» (Franz 01/11 21:24), coi nomi dei compiti. */
@Composable
internal fun ChatBody(full: String, outcomeType: String? = null) {
    val esito = it.pixelbox.cmwatch.rules.Kpi.OutcomeType.of(outcomeType)
    val label = stringResource(R.string.outcome_label)
    val cut = remember(full, label, esito) { if (esito == it.pixelbox.cmwatch.rules.Kpi.OutcomeType.NONE) it.pixelbox.cmwatch.rules.ChatEsito.Split(full, null) else it.pixelbox.cmwatch.rules.ChatEsito.split(full, label) }
    val line = cut.outcome
    if (line == null) { ChatParts(full); return }
    // La riga Esito col suo tipo, come in «Esiti di oggi» (Franz 01/11 21:31).
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (cut.body.isNotBlank()) ChatParts(cut.body)
        // Forma A (mockup scelto il 02/11): linea sopra, colore del tipo solo sull'icona, centrata sulla prima riga; le righe dopo stanno sotto il testo.
        val style = MaterialTheme.typography.bodyLarge
        val lineDp = with(androidx.compose.ui.platform.LocalDensity.current) { (if (style.lineHeight.isSp) style.lineHeight else style.fontSize * 1.4f).toDp() }
        Column(Modifier.testTag("chat-esito"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(outcomeIcon(esito), label, tint = outcomeTone(esito), modifier = Modifier.padding(top = it.pixelbox.cmwatch.rules.ChatEsito.iconTop(lineDp.value, 18f).dp).size(18.dp))
                LinkText(linked(it.pixelbox.cmwatch.rules.ChatEsito.text(line, label), LocalTaskLinks.current), style = style, color = Cm.text)
            }
        }
    }
}

@Composable
private fun ChatParts(source: String, tone: androidx.compose.ui.graphics.Color = Cm.text, big: Boolean = false) {
    val tasks = LocalTaskLinks.current
    val text = remember(source, tasks.names) { it.pixelbox.cmwatch.rules.ChatNames.replace(source, tasks.names) }
    val parts = remember(text) { it.pixelbox.cmwatch.rules.ChatLabels.split(text) }
    val one = parts.singleOrNull() as? it.pixelbox.cmwatch.rules.ChatLabels.Plain
    if (one != null) ChatPlain(one.text, tasks, tone, big)
    else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        parts.forEachIndexed { i, p ->
            when (p) {
                is it.pixelbox.cmwatch.rules.ChatLabels.Plain -> ChatPlain(p.text, tasks, tone, big && i == 0)
                is it.pixelbox.cmwatch.rules.ChatLabels.ForYou -> Column(Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(V3.S3).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.PanTool, null, tint = V3.Wait, modifier = Modifier.size(20.dp))
                        Text(p.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = V3.Wait, modifier = Modifier.spot(rememberTextSpot(p.title, it.pixelbox.cmwatch.rules.CopiaChat.Role.H)))
                    }
                    RichText(p.body, tasks, Cm.text)
                }
                is it.pixelbox.cmwatch.rules.ChatLabels.NotTested -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.Info, null, tint = V3.Tx3, modifier = Modifier.padding(top = 3.dp).size(18.dp))
                    LinkText(linked(p.text, tasks), style = MaterialTheme.typography.bodyLarge, color = Cm.text2)
                }
            }
        }
    }
}

@Composable
private fun ChatPlain(text: String, tasks: TaskLinks, tone: androidx.compose.ui.graphics.Color = Cm.text, big: Boolean = false) {
    val blocks = remember(text) { it.pixelbox.cmwatch.rules.MarkdownTable.blocks(text) }
    if (blocks.none { b -> b is it.pixelbox.cmwatch.rules.MarkdownTable.Table }) RichText(text, tasks, tone, big)
    // Le tabelle (Franz, 02/10 21:11): griglia se stretta, una scheda per riga se larga.
    else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEachIndexed { i, b ->
            when (b) {
                is it.pixelbox.cmwatch.rules.MarkdownTable.Text -> RichText(b.text, tasks, tone, big && i == 0)
                is it.pixelbox.cmwatch.rules.MarkdownTable.Table -> TableBlock(b)
            }
        }
    }
}

/**
 * Il testo della sessione a pezzi (app-chat-scheda-unica-13-11, `Answer.rich`): paragrafi, voci d'elenco col loro segno e il rientro,
 * comandi in una riga con «Copia». `big` = il primo paragrafo più grande, in apertura di una risposta coi titoli.
 */
@Composable
private fun RichText(text: String, tasks: TaskLinks, tone: androidx.compose.ui.graphics.Color, big: Boolean = false) {
    val parts = remember(text) { it.pixelbox.cmwatch.rules.Answer.rich(text) }
    val body = MaterialTheme.typography.bodyLarge
    val lead = if (big) body.copy(fontSize = 17.sp, lineHeight = 25.sp) else body
    val one = parts.singleOrNull() as? it.pixelbox.cmwatch.rules.Answer.Rich.P
    if (one != null) { LinkText(linked(one.text, tasks), style = lead, color = tone); return }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.forEachIndexed { i, p ->
            when (p) {
                is it.pixelbox.cmwatch.rules.Answer.Rich.P -> LinkText(linked(p.text, tasks), style = if (i == 0) lead else body, color = tone)
                is it.pixelbox.cmwatch.rules.Answer.Rich.Li -> Row(Modifier.padding(start = (p.depth * 18).dp)) {
                    val number = p.mark != "•"
                    Text(
                        p.mark, style = if (number) body.copy(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold) else body,
                        color = if (number) V3.Tx2 else V3.Tx3, modifier = Modifier.width(22.dp).spot(rememberTextSpot(p.mark, it.pixelbox.cmwatch.rules.CopiaChat.Role.Mark)),
                    )
                    CopyAs(it.pixelbox.cmwatch.rules.CopiaChat.Role.Item(p.depth, p.mark)) { LinkText(linked(p.text, tasks), style = body, color = tone, modifier = Modifier.weight(1f)) }
                }
                is it.pixelbox.cmwatch.rules.Answer.Rich.Code -> CommandCard(p.text)
                is it.pixelbox.cmwatch.rules.Answer.Rich.Quote -> QuoteCard(p.text, tasks)
            }
        }
    }
}

/**
 * Un testo da mandare a qualcuno, che la sessione cita con «>» (app-chat-testo-da-inviare-13-11, Franz 13/11 10:35: «un suo box
 * specifico, formattato correttamente, senza simbolo ">" e tasto apposito»): in un box suo, col markdown reso; «Copia» lo mette negli
 * appunti pulito, pronto per una mail.
 */
@Composable
private fun QuoteCard(text: String, tasks: TaskLinks) {
    val quoteBar = V3.Tx.copy(alpha = 0.28f)
    Column(
        // app-citazioni-estetica-26-11: anche nelle risposte la citazione ha la barra a sinistra; resta «Copia».
        // app-copia-in-cima-30-11: «Copia» su una riga sua in cima a destra, dentro la barra; il testo sotto a tutta larghezza.
        Modifier.fillMaxWidth().testTag("chat-citazione").drawBehind { drawRect(quoteBar, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)) }.padding(start = 12.dp, end = 0.dp, top = 4.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { CopyPill { it.pixelbox.cmwatch.rules.Answer.copyText(text) } }
        RichText(text, tasks, V3.Tx2)
    }
}

/**
 * app-citazioni-estetica-26-11 (Franz 26/11 15:46): il testo di un fumetto con le righe «>» come blocco di citazione (barra a sinistra,
 * testo più piccolo e tenue, tre righe e «altro»), il resto com'era.
 */
@Composable
private fun QuotedText(text: String) {
    val parts = remember(text) { it.pixelbox.cmwatch.rules.Citazione.parts(text) }
    if (parts.none { p -> p.quote }) { LinkText(linked(text), style = requestStyle(text), color = Cm.text); return }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        parts.forEach { p ->
            // Con una citazione accanto il testo usa la misura dei messaggi lunghi, come uno con più righe.
            if (p.quote) QuoteBlock(p.text) else LinkText(linked(p.text), style = requestStyle(p.text + "\n"), color = Cm.text)
        }
    }
}

/** Una citazione: barra a sinistra, testo tenue, al massimo [Citazione.LINES] righe finché non si tocca «altro». */
@Composable
internal fun QuoteBlock(text: String) {
    val spot = rememberTextSpot(text)
    var open by remember(text) { mutableStateOf(false) }
    var over by remember(text) { mutableStateOf(false) }
    val bar = V3.Tx.copy(alpha = 0.28f)
    Column(
        Modifier.drawBehind { drawRect(bar, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)) }.padding(start = 12.dp, top = 2.dp, bottom = 2.dp).testTag("citazione"),
    ) {
        Text(
            text, modifier = Modifier.spot(spot), style = V3.Small.copy(fontSize = 14.sp, lineHeight = 20.sp, color = V3.Tx2),
            maxLines = if (open) Int.MAX_VALUE else it.pixelbox.cmwatch.rules.Citazione.LINES, overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
            onTextLayout = { r -> spot?.layout = r; if (!open) over = r.hasVisualOverflow },
        )
        if (over && !open) Text(
            stringResource(R.string.quote_more), style = V3.Small.copy(fontSize = 13.5.sp, color = V3.Tx, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
            modifier = Modifier.handCursor().clickable { open = true }.padding(vertical = 4.dp),
        )
    }
}

/**
 * Un comando o un testo da copiare (```text) scritto dalla sessione in un blocco di codice, con «Copia». app-copia-in-cima-30-11 (Franz
 * 30/11 08:17: «il tasto copia deve essere accessibile o all'inizio o alla fine, senza rubare spazio in larghezza»): «Copia» in cima a
 * destra, su una riga sua con l'icona del comando, come nei blocchi di codice delle altre app. Si vede appena il blocco entra nello
 * schermo, anche quando è lungo, e il testo sotto usa tutta la larghezza. Gemello di `.cmd` in Feed.svelte.
 */
@Composable
private fun CommandCard(code: String) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(V3.Bg).border(1.dp, V3.Line, shape).padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Icon(Icons.Rounded.Terminal, null, tint = V3.Tx3, modifier = Modifier.size(18.dp))
            CopyPill { code }
        }
        val spot = rememberTextSpot(code, it.pixelbox.cmwatch.rules.CopiaChat.Role.Code)
        Text(
            code, style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Mono, fontSize = 13.5.sp, lineHeight = 21.sp), color = V3.Tx, modifier = Modifier.fillMaxWidth().padding(end = 6.dp).spot(spot),
            onTextLayout = { r -> spot?.layout = r },
        )
    }
}

// ---- La scheda unica (app-chat-scheda-unica-13-11, Franz 13/11 09:32: E1 a quattro zone, separate come in F3) ----

/** I fondi degli strati: veli sotto il 12 %, il blu di «al lavoro» per la richiesta, il colore del tipo per il piede, il resto grigi v3. */
private object F3 {
    private val base get() = if (V3.day) androidx.compose.ui.graphics.Color.White else V3.Bg
    val you get() = V3.Busy.copy(alpha = if (V3.day) .09f else .13f).compositeOver(base)
    val seam get() = if (V3.day) androidx.compose.ui.graphics.Color(0xFFF7F7F7) else androidx.compose.ui.graphics.Color(0xFF131313)
    val paper get() = if (V3.day) androidx.compose.ui.graphics.Color.White else V3.S2
    val tile get() = if (V3.day) androidx.compose.ui.graphics.Color.White else V3.Bg
    fun foot(t: it.pixelbox.cmwatch.rules.Kpi.OutcomeType) = when (t) {
        it.pixelbox.cmwatch.rules.Kpi.OutcomeType.DONE, it.pixelbox.cmwatch.rules.Kpi.OutcomeType.SHIPPED -> V3.Good.copy(alpha = if (V3.day) .09f else .10f).compositeOver(base)
        it.pixelbox.cmwatch.rules.Kpi.OutcomeType.PROBLEM -> V3.Red.copy(alpha = .10f).compositeOver(paper)
        it.pixelbox.cmwatch.rules.Kpi.OutcomeType.WAITING -> V3.Wait.copy(alpha = .10f).compositeOver(paper)
        it.pixelbox.cmwatch.rules.Kpi.OutcomeType.RUNNING -> V3.Busy.copy(alpha = .10f).compositeOver(paper)
        else -> V3.Tx.copy(alpha = .04f).compositeOver(paper)
    }
    /** Il lampo dell'esito che arriva (opzione E): lo stesso colore del piede, acceso (26 % invece del 10 %, come nel mockup). */
    fun flash(t: it.pixelbox.cmwatch.rules.Kpi.OutcomeType) = when (t) {
        it.pixelbox.cmwatch.rules.Kpi.OutcomeType.DONE, it.pixelbox.cmwatch.rules.Kpi.OutcomeType.SHIPPED -> V3.Good.copy(alpha = if (V3.day) .20f else .26f).compositeOver(base)
        it.pixelbox.cmwatch.rules.Kpi.OutcomeType.PROBLEM -> V3.Red.copy(alpha = .26f).compositeOver(paper)
        it.pixelbox.cmwatch.rules.Kpi.OutcomeType.WAITING -> V3.Wait.copy(alpha = .26f).compositeOver(paper)
        it.pixelbox.cmwatch.rules.Kpi.OutcomeType.RUNNING -> V3.Busy.copy(alpha = .26f).compositeOver(paper)
        else -> V3.Tx.copy(alpha = .12f).compositeOver(paper)
    }
    val label get() = androidx.compose.ui.text.TextStyle(fontFamily = V3.Mono, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 16.sp, letterSpacing = 1.4.sp, color = V3.Tx2)
}

/** Il lampo giallo della voce trovata da Cerca. */
private fun Modifier.flashed(on: Boolean): Modifier = if (on) background(androidx.compose.ui.graphics.Color(0x38FFB23F), RoundedCornerShape(12.dp)) else this

/** Sopra il testo della richiesta: «Tu», da dove, a che ora. */
@Composable
private fun RequestMeta(from: String?, at: Long?) {
    Text(
        listOfNotNull(stringResource(R.string.chat_you), from, at?.let(::hhmm)).joinToString(" · "),
        style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Sans, fontSize = 12.5.sp, lineHeight = 16.sp), color = V3.Tx2,
    )
}

/** Una richiesta corta si legge come un titolo; una lunga come testo. */
@Composable
private fun requestStyle(text: String): androidx.compose.ui.text.TextStyle =
    if (text.length > 140 || '\n' in text) MaterialTheme.typography.bodyLarge
    else androidx.compose.ui.text.TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp)

/** Un turno: la richiesta a fumetto a destra e, sotto, tutto quello che scrive la sessione in una scheda sola. */
@Composable
private fun TurnRow(
    t: it.pixelbox.cmwatch.rules.ChatTurns.Row.Turn, flash: String?, focus: String?, ttsMinChars: Int, actions: SheetActions, reasonOf: (String) -> String?,
    onRetried: (String) -> Unit, onEdit: (String) -> Unit,
) {
    // app-bozze-link-19-11: le bozze citate nel testo del turno aprono le immagini o gli HTML mandati nello stesso turno.
    val files = remember(t) { (t.work.map { it.entry } + listOfNotNull(t.answer)).flatMap { e -> e.files.orEmpty().filter(it.pixelbox.cmwatch.rules.BozzeLinks::visual).map { f -> f to e.id } } }
    val opener = LocalFileOpener.current
    val base = LocalTaskLinks.current
    val links = if (files.isEmpty()) base else TaskLinks(base.names, BozzeOpen(files.map { it.first.path }) { i -> val (f, id) = files[i]; opener.open(it.pixelbox.cmwatch.rules.FileCache.key(f, id), f) }, base.open)
    CompositionLocalProvider(LocalTaskLinks provides links) { TurnRowBody(t, flash, focus, ttsMinChars, actions, reasonOf, onRetried, onEdit) }
}

@Composable
private fun TurnRowBody(
    t: it.pixelbox.cmwatch.rules.ChatTurns.Row.Turn, flash: String?, focus: String?, ttsMinChars: Int, actions: SheetActions, reasonOf: (String) -> String?,
    onRetried: (String) -> Unit, onEdit: (String) -> Unit,
) {
    Column(Modifier.widthIn(max = 780.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (val q = t.request) {
            is ChatFeed.Item.Mine -> Column(Modifier.fillMaxWidth().flashed(flash != null && (q.entry?.id == flash || q.sent.id == flash)), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Una voce ancora in coda nel turno (scritta mentre Claude lavora) si dice «in coda».
                MineBubble(q.sent, if (q.entry?.queued == true && q.status != ChatRules.Status.FAILED) ChatRules.Status.QUEUED else q.status, reasonOf(q.sent.id), actions, onRetried, onEdit, onResend = { x -> actions.send(PhonePrimary.Target.PROMPT, x) })
                // Il pannello che un comando slash ha aperto sul PC (/cost) risponde sotto il comando.
                q.sent.panel?.let { p -> ClaudeBubble(p, q.sent.sentAt, ttsMinChars, actions.speak, sessions = actions.sessions, onOpenSession = actions.openSession) }
            }
            is ChatFeed.Item.User -> Box(Modifier.fillMaxWidth().flashed(flash != null && q.entry.id == flash)) { UserBubble(q.entry, actions.speak, onResend = { x -> actions.send(PhonePrimary.Target.PROMPT, x) }) }
            else -> Unit
        }
        // Un turno partito senza richiesta (un avviso automatico, una notifica): una testata piccola con l'ora al posto del fumetto.
        if (t.auto) Text(
            listOfNotNull(stringResource(R.string.chat_auto_turn), (t.work.firstOrNull()?.entry?.at ?: t.answer?.at)?.let(::hhmm)).joinToString(" · "),
            style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Sans, fontSize = 12.5.sp, lineHeight = 16.sp), color = V3.Tx2, modifier = Modifier.padding(horizontal = 6.dp).testTag("chat-avviso-automatico"),
        )
        // app-messaggio-master-effetto-27-11: la risposta nata a chat aperta e ferma arriva con l'effetto E. Il turno la passa a scheda e riga dei
        // dati insieme, così nessuna delle due compare per un fotogramma al posto sbagliato; negli screenshot fermi niente arrivo.
        val gate = LocalStreamGate.current
        val stillShot = LocalStill.current
        val arr = remember(t.answer?.id) { t.answer?.let { a -> if (!stillShot && gate?.claim(a.id, a.at) == true) Arrival(a.id) else null } }
        androidx.compose.runtime.SideEffect { if (arr != null && arr.running) gate?.publish(arr) }
        if (t.work.isNotEmpty() || t.answer != null) V3Theme {
            // app-angoli-uniformi-03-12: il raggio unico (era 22).
            val shape = V3.Shape
            Column(Modifier.fillMaxWidth().testTag("chat-scheda").clip(shape).then(if (V3.day) Modifier.border(1.dp, V3.Line, shape) else Modifier)) {
                if (t.work.isNotEmpty()) WorkZone(t, flash, focus, actions)
                t.answer?.let { AnswerZones(it, flash == it.id, actions, arr) }
            }
            t.answer?.let { AnswerTail(it, actions, arr) }
        }
    }
}

/** Il lavoro: una linea del tempo, un nodo per voce, le frasi della sessione al loro posto fra un passo e l'altro. */
@Composable
private fun WorkZone(t: it.pixelbox.cmwatch.rules.ChatTurns.Row.Turn, flash: String?, focus: String?, actions: SheetActions) {
    val fold = it.pixelbox.cmwatch.rules.ChatTurns.foldable(t.work)
    var open by rememberSaveable(t.key) { mutableStateOf(false) }
    val all = open || (focus != null && focus in t.entryIds)
    Column(Modifier.fillMaxWidth().background(F3.seam).padding(start = 8.dp, end = 10.dp, top = 12.dp, bottom = 12.dp).smoothSize()) {
        if (t.tools > 0) Row(
            Modifier.fillMaxWidth().padding(bottom = 10.dp).then(if (fold) Modifier.clip(MaterialTheme.shapes.small).handCursor().clickable { open = !all } else Modifier).padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val steps = androidx.compose.ui.res.pluralStringResource(R.plurals.chat_work_steps, t.tools, t.tools).uppercase()
            val failed = if (t.failed > 0) androidx.compose.ui.res.pluralStringResource(R.plurals.steps_failed, t.failed, t.failed).uppercase() else null
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    append(steps)
                    if (failed != null) { append(" · "); pushStyle(androidx.compose.ui.text.SpanStyle(color = V3.Red, fontWeight = FontWeight.SemiBold)); append(failed); pop() }
                },
                style = F3.label, modifier = Modifier.weight(1f),
            )
            if (fold) Icon(if (all) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, stringResource(if (all) R.string.steps_close else R.string.steps_open), tint = V3.Tx3, modifier = Modifier.size(20.dp))
        }
        Column(
            Modifier.fillMaxWidth(),
            // app-passi-leggibili-22-12: i passi di fila stanno stretti, una frase della sessione ha aria sopra e sotto.
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val work = it.pixelbox.cmwatch.rules.ChatTurns.shownWork(t.work, all)
            work.forEachIndexed { i, w ->
                key(w.entry.id) {
                    if (i > 0 && (w.say || work[i - 1].say)) Spacer(Modifier.height(2.dp))
                    androidx.compose.runtime.CompositionLocalProvider(LocalLastNode provides (i == work.lastIndex)) {
                        if (w.say) SayNode(w.entry, flash == w.entry.id, actions) else ToolNode(w.entry, flash == w.entry.id)
                    }
                }
            }
        }
    }
}

/**
 * app-riga-viva-ripetuta-24-12 (Franz 23/12 16:07): l'ultimo passo del lavoro ([id]) e se si vede davvero nell'elenco ([seen]). Lo scrive
 * il suo nodo, a ogni posizione nuova e quando esce; lo legge la riga in fondo, che allora non ne ripete la frase. Come passoVisto.ts.
 */
internal class LiveStep(val id: String?, val seen: androidx.compose.runtime.MutableState<Boolean>)
private val LocalLiveStep = androidx.compose.runtime.compositionLocalOf<LiveStep?> { null }
/** Quanta parte del passo deve stare sullo schermo perché conti come visto. */
private const val STEP_SEEN_MIN = 0.6f

/** L'ultimo nodo del lavoro: la linea va da un cerchio al prossimo e dopo di lui non sporge, anche se il suo testo va a capo. */
private val LocalLastNode = androidx.compose.runtime.staticCompositionLocalOf { false }

/** Un nodo della linea: il cerchio sulla linea e, accanto, il contenuto. */
@Composable
private fun WorkNode(ring: androidx.compose.ui.graphics.Color, flashed: Boolean, mark: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val last = LocalLastNode.current
    val line = V3.Line
    val thread = if (last) Modifier else Modifier.drawBehind { val x = 14.dp.toPx(); drawLine(line, androidx.compose.ui.geometry.Offset(x, 12.dp.toPx()), androidx.compose.ui.geometry.Offset(x, size.height + 20.dp.toPx()), 2.dp.toPx()) }
    Row(Modifier.fillMaxWidth().then(thread).flashed(flashed), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(F3.seam).border(1.5.dp, ring, CircleShape), contentAlignment = Alignment.Center) { mark() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Il messaggio letto una volta: senza le righe Tipo e Prossimi, coi link delle sessioni e delle richieste tolti, l'esito a parte. */
private class ReadEntry(
    val text: String, val tipo: String?, val buttons: List<it.pixelbox.cmwatch.rules.SessionLinks.Button>,
    val waits: it.pixelbox.cmwatch.rules.SessionLinks.Waits, val body: String, val outcome: String?,
)

private fun readEntry(raw: String, label: String, sessions: List<Session>): ReadEntry {
    val tp = it.pixelbox.cmwatch.rules.Answer.stripTipo(raw, label)
    val ps = NextSteps.parse(tp.text)
    val stripped = it.pixelbox.cmwatch.rules.SessionLinks.strip(ps.text, sessions)
    val waits = it.pixelbox.cmwatch.rules.SessionLinks.stripWaits(stripped.text)
    val cut = it.pixelbox.cmwatch.rules.ChatEsito.split(it.pixelbox.cmwatch.rules.OutcomeLine.forPhone(waits.text, label), label)
    return ReadEntry(ps.text, tp.tipo, stripped.buttons, waits, cut.body, cut.outcome)
}

/** Quello che una voce porta oltre al testo: i tasti delle sessioni linkate, le prove e le richieste citate, il testo accorciato. */
@Composable
private fun EntryExtras(e: TranscriptEntry, r: ReadEntry, actions: SheetActions) {
    r.buttons.forEach { b -> SessionButton(b, onOpen = { actions.openSession(b.session) }) }
    ProvaCards(r.waits.text)
    SceltaCompatte(r.waits.ids)
    if (e.cut) Text(stringResource(R.string.text_cut), style = MaterialTheme.typography.labelMedium, color = Cm.text2)
}

/** La riga dell'esito: l'icona del tipo col suo colore, centrata sulla prima riga, e le parole della sessione. */
@Composable
private fun EsitoRow(line: String, type: it.pixelbox.cmwatch.rules.Kpi.OutcomeType, strong: Boolean, iconScale: (() -> Float)? = null) {
    val label = stringResource(R.string.outcome_label)
    val style = if (strong) MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.5.sp, lineHeight = 24.sp) else MaterialTheme.typography.bodyLarge
    val lineDp = with(androidx.compose.ui.platform.LocalDensity.current) { (if (style.lineHeight.isSp) style.lineHeight else style.fontSize * 1.4f).toDp() }
    val icon = if (strong) 20f else 18f
    Row(Modifier.testTag("chat-esito"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            outcomeIcon(type), label, tint = outcomeTone(type),
            modifier = Modifier.padding(top = it.pixelbox.cmwatch.rules.ChatEsito.iconTop(lineDp.value, icon).dp).size(icon.dp)
                .then(if (iconScale == null) Modifier else Modifier.graphicsLayer { val k = iconScale(); scaleX = k; scaleY = k }),
        )
        LinkText(linked(it.pixelbox.cmwatch.rules.ChatEsito.text(line, label), LocalTaskLinks.current), style = style, color = Cm.text)
    }
}

/** Una frase della sessione fra un passo e l'altro: corpo, interlinea e colore della risposta (app-testo-lavoro-leggibile-22-12, Franz 22/12 17:34). */
@Composable
private fun SayNode(e: TranscriptEntry, flashed: Boolean, actions: SheetActions) {
    val label = stringResource(R.string.outcome_label)
    val r = remember(e.text, label, actions.sessions) { readEntry(e.text.orEmpty(), label, actions.sessions) }
    WorkNode(V3.Line, flashed, mark = { Box(Modifier.size(8.dp).clip(CircleShape).background(V3.Tx3)) }) {
        Box(Modifier.padding(top = 3.dp)) { Quotable(r.waits.text, e.at) { SelectionContainer { DocBody(r.body, index = false, tone = V3.Tx) } } }
        r.outcome?.let { line -> EsitoRow(line, it.pixelbox.cmwatch.rules.Kpi.OutcomeType.of(e.outcomeType), strong = false) }
        EntryExtras(e, r, actions)
    }
}

/** Un passo del lavoro a una riga: l'icona del tipo sulla linea, nome e argomento, la pillola del risultato; il tocco lo apre. */
@Composable
private fun ToolNode(e: TranscriptEntry, flashed: Boolean) {
    val ln = remember(e) { it.pixelbox.cmwatch.rules.ChatTurns.stepLine(e) }
    val dt = remember(e) { it.pixelbox.cmwatch.rules.ChatTurns.stepDetail(e) }
    val can = dt.note != null || dt.text != null || e.diff != null
    val error = e.error == true
    var open by rememberSaveable(e.id) { mutableStateOf(false) }
    val tone = if (error) V3.Red else V3.Good
    WorkNode(tone.copy(alpha = .5f).compositeOver(V3.Line), flashed, mark = {
        Icon(if (error) Icons.Rounded.ErrorOutline else toolIcon(ToolText.kind(e.tool)), e.tool, tint = tone, modifier = Modifier.size(16.dp))
    }) {
        val shape = RoundedCornerShape(12.dp)
        val seen = LocalLiveStep.current?.takeIf { x -> x.id == e.id }?.seen
        if (seen != null) DisposableEffect(e.id) { onDispose { seen.value = false } }
        Row(
            Modifier.fillMaxWidth().then(if (seen == null) Modifier else Modifier.onGloballyPositioned { c -> seen.value = c.size.height > 0 && c.boundsInWindow().height >= c.size.height * STEP_SEEN_MIN })
                .heightIn(min = 32.dp).clip(shape).background(F3.tile).border(1.dp, V3.Line, shape)
                .then(if (can) Modifier.handCursor().clickable { open = !open } else Modifier).padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // La descrizione di un comando si legge intera: va a capo, tre righe al più, a colore pieno; lo strumento lo dice l'icona. Comandi e
            // percorsi restano su una riga, più piccoli, col nome dello strumento (app-passi-leggibili-22-12, Franz 22/12 18:17).
            if (!ln.prose) Text(ln.name, style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Sans, fontSize = 13.sp, lineHeight = 21.sp), color = V3.Tx2, maxLines = 1)
            Text(
                ln.arg, color = if (ln.prose) V3.Tx else V3.Tx2,
                style = if (ln.prose) androidx.compose.ui.text.TextStyle(fontFamily = V3.Sans, fontSize = 15.sp, lineHeight = 21.sp) else androidx.compose.ui.text.TextStyle(fontFamily = V3.Mono, fontSize = 13.sp, lineHeight = 21.sp),
                maxLines = if (!ln.prose) 1 else if (open) Int.MAX_VALUE else 3, softWrap = ln.prose, overflow = androidx.compose.ui.text.style.TextOverflow.Clip, modifier = Modifier.weight(1f),
            )
            val pill = androidx.compose.ui.text.TextStyle(fontFamily = V3.Sans, fontSize = 13.sp, lineHeight = 19.sp, fontFeatureSettings = "tnum")
            if (error) Text(stringResource(R.string.chat_step_failed), style = pill, color = V3.Red, modifier = Modifier.clip(CircleShape).background(V3.Red.copy(alpha = .16f)).padding(horizontal = 9.dp, vertical = 1.dp))
            else e.diff?.let { d ->
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        pushStyle(androidx.compose.ui.text.SpanStyle(color = V3.Good)); append("+${d.added}"); pop()
                        append(" ")
                        pushStyle(androidx.compose.ui.text.SpanStyle(color = V3.Red)); append("−${d.removed}"); pop()
                    },
                    style = pill, modifier = Modifier.clip(CircleShape).background(V3.S3).padding(horizontal = 9.dp, vertical = 1.dp),
                )
            }
            if (can) Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, stringResource(if (open) R.string.steps_close else R.string.steps_open), tint = V3.Tx3, modifier = Modifier.size(20.dp))
        }
        if (open && can) Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            dt.note?.takeIf { n -> !ln.prose || n != ln.arg }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = V3.Tx2) }
            dt.text?.let { Text(it, style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Mono, fontSize = 12.5.sp, lineHeight = 19.sp), color = V3.Tx) }
            // Contratto 1.72: il diff del passo, già aperto.
            e.diff?.let { d -> StepDiffRow(e.id, d, startOpen = true) }
        }
        e.files?.takeIf { it.isNotEmpty() }?.let { fs ->
            FilesGroup(fs.map { it to e.id })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { fs.forEach { FileChip(it, e.id, siblings = fs.map { x -> x to e.id }) } }
        }
    }
}

/** Il testo diviso ai titoli della sessione (`Answer.sections`); `index` = l'indice dei titoli in cima, nella risposta. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DocBody(text: String, index: Boolean, tone: androidx.compose.ui.graphics.Color) {
    val d = remember(text) { it.pixelbox.cmwatch.rules.Answer.sections(text) }
    if (d.secs.isEmpty()) { if (d.lead.isNotEmpty()) ChatParts(d.lead, tone); return }
    val tasks = LocalTaskLinks.current
    val reqs = remember(d.secs.size) { List(d.secs.size) { androidx.compose.foundation.relocation.BringIntoViewRequester() } }
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(if (index) 14.dp else 8.dp)) {
        if (d.lead.isNotEmpty()) ChatParts(d.lead, tone, big = index)
        if (index && d.secs.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            d.secs.forEachIndexed { i, sec ->
                Row(
                    Modifier.clip(CircleShape).background(V3.S3).handCursor().clickable { scope.launch { reqs[i].bringIntoView() } }.padding(start = 10.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.ArrowDownward, null, tint = V3.Tx3, modifier = Modifier.size(16.dp))
                    Text(linked(sec.title).text, style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Sans, fontSize = 14.sp, lineHeight = 20.sp), color = V3.Tx2)
                }
            }
        }
        d.secs.forEachIndexed { i, sec ->
            Column(Modifier.fillMaxWidth().bringIntoViewRequester(reqs[i]), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (index && (i > 0 || d.lead.isNotEmpty())) { Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line)); Spacer(Modifier.height(2.dp)) }
                CopyAs(it.pixelbox.cmwatch.rules.CopiaChat.Role.H) { LinkText(
                    linked(sec.title, tasks), color = Cm.text,
                    style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.Bold, fontSize = if (index) 19.sp else 16.5.sp, lineHeight = if (index) 24.sp else 22.sp),
                ) }
                if (sec.body.isNotEmpty()) ChatParts(sec.body, tone)
            }
        }
    }
}

/**
 * app-documenti-espandi-12-12 (Franz 12/12 07:50: «Servirebbe un tasto "espandi" che mostrasse il testo intero, anche se lungo»): un
 * documento di testo della chat o di Guardare, intero e a tutto schermo. Il markdown con [DocBody], come le risposte (titoli coi
 * salti in cima, elenchi, tabelle, codice); gli altri testi a caratteri fissi, selezionabili. Indietro o × chiudono, e la chat sotto
 * resta dov'era. Fino a 5 MB letti dal file locale; oltre, i primi 5 MB.
 */
@Composable
internal fun DocFullDialog(path: String, name: String, view: it.pixelbox.cmwatch.rules.MediaPreview.TextView, onClose: () -> Unit) {
    val text by produceState<String?>(null, path) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                java.io.File(path).inputStream().use { inp -> String(inp.readNBytesCompat(DOC_FULL_MAX), Charsets.UTF_8) }
            }.getOrNull()?.let { t -> it.pixelbox.cmwatch.rules.MediaPreview.wholeText(t) }
        }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DocFullBody(text, name, view, onClose)
    }
}

private const val DOC_FULL_MAX = 5_000_000

private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(64 * 1024)
    while (out.size() < max) {
        val n = read(buf, 0, minOf(buf.size, max - out.size()))
        if (n < 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

/**
 * Il contenuto del visore, senza la finestra: lo usano il dialogo e il golden. `text` null = ancora in lettura. app-documenti-play-12-12
 * (Franz 12/12 09:31: «espandi ok ma serve tasto play»): in testata il ▶ di sempre ([ReadButton]), che legge tutto il documento con la voce
 * dell'app; mentre legge, la pillola di sempre (velocità, pausa, paragrafi) sta in fondo al visore, perché la finestra del dialogo copre
 * quella della pagina sotto.
 */
@Composable
internal fun DocFullBody(text: String?, name: String, view: it.pixelbox.cmwatch.rules.MediaPreview.TextView, onClose: () -> Unit) {
    val reading = LocalReadingOverlay.current?.bar
    Box(Modifier.fillMaxSize().background(Cm.bg).safeDrawingPadding().testTag("documento-intero")) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = Cm.text, modifier = Modifier.weight(1f))
                if (text != null) ReadButton(text, Modifier.padding(start = 8.dp))
                IconButton(onClick = onClose, modifier = Modifier.testTag("documento-chiudi")) { Icon(Icons.Rounded.Close, stringResource(R.string.close), tint = Cm.text) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
            if (text == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = V3.Tx2) }
            else {
                // app-documenti-play-12-12 (Franz 12/12 09:40: «facciamo come per la chat, divisione in paragrafi selezionabili durante la
                // lettura»): mentre la voce legge questo documento, i paragrafi come nella scheda di risposta, quello letto in evidenza e il
                // tocco che riparte da lì; a lettura finita torna il documento reso. Al cambio la pagina resta allo stesso punto, in proporzione
                // (un piano di 9 pagine non torna in cima): la frazione si salva solo mentre il modo mostrato è quello giusto.
                val speaking = LocalSpeaking.current == text
                val scroll = rememberScrollState()
                var shown by remember { mutableStateOf(speaking) }
                var frac by remember { mutableFloatStateOf(0f) }
                val speakingNow by rememberUpdatedState(speaking)
                LaunchedEffect(scroll) {
                    snapshotFlow { scroll.value to scroll.maxValue }.collect { (v, m) -> if (shown == speakingNow) frac = if (m > 0) v.toFloat() / m else 0f }
                }
                LaunchedEffect(speaking) {
                    if (shown == speaking) return@LaunchedEffect
                    val f = frac
                    androidx.compose.runtime.withFrameNanos { }
                    androidx.compose.runtime.withFrameNanos { }
                    scroll.scrollTo((f * scroll.maxValue).roundToInt())
                    shown = speaking
                }
                Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = if (reading != null) 120.dp else 40.dp)) {
                    if (speaking) DocReading(text)
                    else if (view == it.pixelbox.cmwatch.rules.MediaPreview.TextView.MARKDOWN) DocBody(text, index = true, tone = Cm.text)
                    else SelectionContainer { Text(text, style = MonoSmall.copy(color = Cm.text, fontSize = 13.sp, lineHeight = 20.sp)) }
                }
            }
        }
        reading?.let { bar -> Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().widthIn(max = 640.dp).padding(start = 12.dp, end = 12.dp, bottom = 12.dp).testTag("documento-pillola")) { bar() } }
    }
}

/** Il documento mentre la voce lo legge: i paragrafi della voce, come nella scheda di risposta ([AnswerZones]). */
@Composable
private fun DocReading(text: String) {
    val blocks = LocalBlocksOf.current(text)
    val cur = LocalSpeakingBlock.current
    val word = LocalSpeakingWord.current
    val from = LocalSpeakFrom.current
    Column(Modifier.fillMaxWidth().testTag("documento-paragrafi"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEachIndexed { i, b ->
            val shownText = linked(b.text)
            val paraMod = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(if (i == cur) V3.S3 else androidx.compose.ui.graphics.Color.Transparent)
                .then(if (from != null) Modifier.handCursor().clickable { from(text, i) } else Modifier).padding(horizontal = 6.dp, vertical = 4.dp)
            if (i == cur && word != null) ReadAlongText(shownText, word, MaterialTheme.typography.bodyLarge, Cm.text2, paraMod)
            else LinkText(shownText, style = MaterialTheme.typography.bodyLarge, color = if (i == cur) Cm.text else Cm.text2, modifier = paraMod)
        }
    }
}

/** app-documenti-play-12-12: il testo intero del documento per il ▶ dell'anteprima in chat, letto dal file come nel visore. */
@Composable
private fun rememberWholeText(path: String): String? = produceState<String?>(null, path) {
    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching { java.io.File(path).inputStream().use { inp -> String(inp.readNBytesCompat(DOC_FULL_MAX), Charsets.UTF_8) } }.getOrNull()?.let { t -> it.pixelbox.cmwatch.rules.MediaPreview.wholeText(t) }
    }
}.value

/** La risposta: il documento coi suoi titoli e, sotto, il piede con Esito e Tipo; fra i due cambia solo il fondo. */
@Composable
private fun AnswerZones(e: TranscriptEntry, flashed: Boolean, actions: SheetActions, arr: Arrival? = null) {
    val label = stringResource(R.string.outcome_label)
    val r = remember(e.text, label, actions.sessions) { readEntry(e.text.orEmpty(), label, actions.sessions) }
    val type = it.pixelbox.cmwatch.rules.Kpi.OutcomeType.of(e.outcomeType)
    // app-messaggio-master-effetto-27-11 (opzione E): la risposta che arriva compare intera in 120 ms e sale con la lista; poi il lampo
    // sull'esito e la spunta (ArrivoRisposta.kt). Corpo e piede in una scatola sola, con la stessa opacità.
    Column(Modifier.fillMaxWidth().arrivalPart(arr, first = true)) {
    if (r.body.isNotBlank() || r.buttons.isNotEmpty() || r.waits.ids.isNotEmpty() || e.cut) Column(
        Modifier.fillMaxWidth().background(F3.paper).flashed(flashed).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Durante la lettura a voce il testo si mostra a paragrafi, quello letto in evidenza; il tocco su un paragrafo fa ripartire
        // la lettura da lì (Franz, 02/10 00:01: «come in orologio»).
        if (LocalSpeaking.current == r.text) {
            val blocks = LocalBlocksOf.current(r.text)
            val cur = LocalSpeakingBlock.current
            val word = LocalSpeakingWord.current
            blocks.forEachIndexed { i, b ->
                // Prova 1391 (Franz, 27/11 11:39, scelta a della master): anche nella scheda di risposta il paragrafo letto segue la voce
                // parola per parola, con la pillola di Read along del fumetto (ReadAlongText, stesse molle; animazioni spente: al posto).
                val shownText = linked(b.text)
                val paraMod = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(if (i == cur) V3.S3 else androidx.compose.ui.graphics.Color.Transparent)
                    .handCursor().clickable { actions.speakFrom(r.text, i) }.padding(horizontal = 6.dp, vertical = 4.dp)
                if (i == cur && word != null) ReadAlongText(shownText, word, MaterialTheme.typography.bodyLarge, Cm.text2, paraMod)
                else LinkText(shownText, style = MaterialTheme.typography.bodyLarge, color = if (i == cur) Cm.text else Cm.text2, modifier = paraMod)
            }
        } else Quotable(r.waits.text, e.at) { SelectionContainer { DocBody(r.body, index = true, tone = Cm.text) } }
        EntryExtras(e, r, actions)
    }
    // I PROSSIMI non stanno nel piede di nessun messaggio, nemmeno nella master (app-prossimi-un-posto-30-11, Franz 30/11 10:16: «Solo sopra
    // il box»): restano solo i tasti sopra il campo, dall'ultima risposta, e nei messaggi vecchi non tornano. ESITO e TIPO restano.
    if (r.outcome != null || r.tipo != null) Column(
        // app-messaggio-master-effetto-27-11 (opzione E): all'arrivo il fondo del piede si accende e torna (il lampo, letto solo nel disegno).
        Modifier.fillMaxWidth().then(
            if (arr == null) Modifier.background(F3.foot(type))
            else { val base = F3.foot(type); val lit = F3.flash(type); Modifier.drawBehind { drawRect(androidx.compose.ui.graphics.lerp(base, lit, arr.flash)) } },
        ).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        r.outcome?.let { FootHead(label, true); EsitoRow(it, type, strong = true, iconScale = arr?.let { a -> { a.check } }) }
        r.tipo?.let { tipo ->
            FootHead(stringResource(R.string.chat_type_label), r.outcome == null)
            val tone = outcomeTone(type)
            Text(
                tipo, style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp), color = tone,
                modifier = Modifier.clip(CircleShape).background(tone.copy(alpha = .18f)).padding(horizontal = 11.dp, vertical = 1.dp),
            )
        }
    }
    }
}

/** L'etichetta di una riga del piede. */
@Composable
private fun FootHead(text: String, first: Boolean) = Text(text.uppercase(), style = F3.label, modifier = Modifier.padding(top = if (first) 0.dp else 6.dp))

/** Sotto la scheda: Copia e ▶ a sinistra, quanto è durato il turno e l'ora a destra. */
@Composable
private fun AnswerTail(e: TranscriptEntry, actions: SheetActions, arr: Arrival? = null) {
    val label = stringResource(R.string.outcome_label)
    val text = remember(e.text, label) { NextSteps.parse(it.pixelbox.cmwatch.rules.Answer.stripTipo(e.text.orEmpty(), label).text).text }
    val clip = LocalClipboardManager.current
    Row(
        Modifier.fillMaxWidth().arrivalPart(arr, first = false).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        CopyIconAction(text)
        val reading = LocalSpeaking.current == text
        if (reading) RatePill()
        FilledTonalIconButton(onClick = { actions.speak(text) }, modifier = Modifier.size(36.dp)) {
            Icon(
                if (reading) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, stringResource(if (reading) R.string.stop_reading else R.string.read_aloud),
                tint = Cm.actionIcon, modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        // Il costo del turno: durata e token scritti (quelli letti comprendono la cache); poi l'ora.
        val cost = e.turn?.let { t ->
            val secs = (t.ended ?: 0) - (t.started ?: 0)
            listOfNotNull(
                secs.takeIf { t.started != null && t.ended != null && it > 0 }?.let { d -> if (d < 60) "$d s" else Durations.since(0, d) },
                t.out?.let { o -> stringResource(R.string.turn_tokens, o) },
            )
        }.orEmpty()
        val tail = (cost + listOfNotNull(e.at?.let(::hhmm))).joinToString(" · ")
        if (tail.isNotEmpty()) Text(tail, style = androidx.compose.ui.text.TextStyle(fontFamily = V3.Sans, fontSize = 13.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum"), color = V3.Tx2, modifier = Modifier.padding(end = 2.dp))
    }
}

/** I link `http(s)://` del testo toccabili, nel colore delle azioni e sottolineati; il tocco apre il browser (Franz, 01/10 20:05). */
internal fun linked(text: String, tasks: TaskLinks? = null): AnnotatedString = androidx.compose.ui.text.buildAnnotatedString {
    // La formattazione del markdown (Franz, 01/10 20:17: «**prova**» si vedeva con gli asterischi): il testo senza i
    // segni, poi grassetto, corsivo, codice in monospazio e link con testo; infine i link nudi.
    val md = it.pixelbox.cmwatch.rules.Markdown.parse(text)
    val plain = md.text
    append(plain)
    val link = androidx.compose.ui.text.TextLinkStyles(androidx.compose.ui.text.SpanStyle(color = Cm.actionIcon, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline))
    val linked = mutableListOf<IntRange>()
    md.spans.forEach { sp ->
        val (a, b) = sp.range.first to sp.range.last + 1
        when (sp.kind) {
            it.pixelbox.cmwatch.rules.Markdown.Kind.BOLD -> addStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold), a, b)
            it.pixelbox.cmwatch.rules.Markdown.Kind.ITALIC -> addStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), a, b)
            it.pixelbox.cmwatch.rules.Markdown.Kind.CODE -> addStyle(androidx.compose.ui.text.SpanStyle(fontFamily = V3.Mono, background = Cm.surfaceHigh), a, b)
            it.pixelbox.cmwatch.rules.Markdown.Kind.LINK -> {
                val url = sp.url!!
                val prefix = it.pixelbox.cmwatch.rules.ChatNames.TASK_URL
                if (tasks != null && url.startsWith(prefix)) addLink(androidx.compose.ui.text.LinkAnnotation.Clickable(url, link) { tasks.open(url.removePrefix(prefix)) }, a, b)
                else addLink(androidx.compose.ui.text.LinkAnnotation.Url(url, link), a, b)
                linked += sp.range
            }
        }
    }
    it.pixelbox.cmwatch.rules.Links.find(plain).filter { r -> linked.none { l -> r.first <= l.last && l.first <= r.last } }.forEach { r ->
        addLink(androidx.compose.ui.text.LinkAnnotation.Url(plain.substring(r), link), r.first, r.last + 1)
        linked += r
    }
    // Le prove citate (app-prova-link-10-11, Franz 10/11 20:59): «prova #518», «prove #518 e #527» aprono la scheda di quella prova
    // dentro l'app, col link `#/prova/<n>` che DownloadLinks porta lì come `#/attesa` e `#/monitor`.
    it.pixelbox.cmwatch.rules.ProvaLinks.find(plain).filter { r -> linked.none { l -> r.range.first <= l.last && l.first <= r.range.last } }.forEach { r ->
        addLink(androidx.compose.ui.text.LinkAnnotation.Url(it.pixelbox.cmwatch.rules.ProvaLinks.link(r.n), link), r.range.first, r.range.last + 1)
    }
    // Le bozze citate (app-bozze-link-19-11): «le tre bozze», «bozza A», «A, riepilogo:» aprono il file mandato nello stesso turno.
    tasks?.bozze?.let { bz ->
        it.pixelbox.cmwatch.rules.BozzeLinks.find(plain, bz.files).filter { r -> linked.none { l -> r.range.first <= l.last && l.first <= r.range.last } }.forEach { r ->
            addLink(androidx.compose.ui.text.LinkAnnotation.Clickable("bozza-${r.file}", link) { bz.open(r.file) }, r.range.first, r.range.last + 1)
        }
    }
}

/** Testo con il tasto ▶ accanto (regola di Franz 12/09: testi lunghi, esiti, risposte e domande). */
@Composable
fun Speakable(text: String, speak: Boolean, onSpeak: (String) -> Unit, tint: androidx.compose.ui.graphics.Color = Cm.actionIcon, maxLines: Int = Int.MAX_VALUE) {
    Row(verticalAlignment = Alignment.Top) {
        LinkText(linked(text), style = MaterialTheme.typography.bodyLarge, color = Cm.text, modifier = Modifier.weight(1f), maxLines = maxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
        val reading = LocalSpeaking.current == text
        if (speak && reading) RatePill()
        if (speak) IconButton(onClick = { onSpeak(text) }) {
            Icon(if (reading) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, stringResource(if (reading) R.string.stop_reading else R.string.read_aloud), tint = tint)
        }
    }
}

/** Una pillola compatta e toccabile per il modello (contratto 1.12); la freccia solo se si può cambiare. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun TunePill(label: String, enabled: Boolean, dot: Boolean = false, mode: String? = null, onClick: () -> Unit) {
    val glyph = it.pixelbox.cmwatch.rules.PermissionModes.glyph(mode)
    var card by remember { mutableStateOf(false) }
    Box {
        // Tenendo premuta la pillola, la scheda della modalità dei permessi (mockup del 14/10, schermata 1).
        Surface(
            color = V3.S2, shape = CircleShape,
            modifier = Modifier.clip(CircleShape).combinedClickable(enabled = enabled || glyph != it.pixelbox.cmwatch.rules.PermissionModes.Glyph.NONE,
                onClick = { if (enabled) onClick() }, onLongClick = { if (glyph != it.pixelbox.cmwatch.rules.PermissionModes.Glyph.NONE) card = true }),
        ) {
            Row(Modifier.padding(start = 12.dp, end = if (enabled) 6.dp else 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = PillText, color = V3.Tx, maxLines = 1, softWrap = false)
                // Lo spazio solo col segno: senza, la pillola resta larga come prima e la quota tiene l'ora del reset.
                if (glyph != it.pixelbox.cmwatch.rules.PermissionModes.Glyph.NONE) { Spacer(Modifier.width(4.dp)); PermissionGlyph(glyph, 14.dp) }
                if (enabled) Icon(Icons.Rounded.ArrowDropDown, null, tint = V3.Tx2, modifier = Modifier.size(18.dp))
            }
        }
        // Contratto 1.37: c'è un consiglio diverso dalla scelta di adesso (mockup approvato il 05/10 21:07).
        if (dot) Box(Modifier.align(Alignment.TopEnd).size(10.dp).background(Cm.bg, CircleShape).padding(2.dp).background(V3.Tx2, CircleShape))
        GrowPopup(card, popup = { c -> androidx.compose.ui.window.Popup(onDismissRequest = { card = false }, offset = androidx.compose.ui.unit.IntOffset(0, 120)) { c() } }) {
            Box(Modifier.width(320.dp)) { PermissionCard(mode) }
        }
    }
}

/** «CONSIGLIATO» accanto al modello che fable-director consiglia (contratto 1.37), nel pannello Modello ed effort. */
@Composable
internal fun AdviceTag() = Text(
    stringResource(R.string.advice_tag).uppercase(), style = MonoSmall.copy(color = Cm.advice, fontWeight = FontWeight.SemiBold),
    modifier = Modifier.clip(CircleShape).background(Cm.advice.copy(alpha = .14f)).padding(horizontal = 9.dp, vertical = 3.dp),
)

/** Il testo delle pillole della testata: 13 sp, così le tre stanno su una riga di telefono (variante A, 09/10). */
private val PillText get() = androidx.compose.ui.text.TextStyle(fontFamily = V3.Sans, fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp), fontWeight = FontWeight.Medium, letterSpacing = androidx.compose.ui.unit.TextUnit(0.1f, androidx.compose.ui.unit.TextUnitType.Sp))

/**
 * La forma della pillola della quota, dalla più lunga: «5h 4% · 20:00», «5h 4%», «5h 4%» senza anello. «5h» resta sempre,
 * l'ora del reset solo dove ci sta (Franz, 12/10 21:25: «aggiungiamo 5h alla percentuale senza indicazioni»).
 */
internal enum class QuotaForm { FULL, SHORT, TINY }

/** Il testo della pillola: `h5` è «5h 4%», `reset` l'ora in cui si azzera se la si sa. */
internal fun quotaLabel(form: QuotaForm, h5: String, reset: String?): String =
    if (form == QuotaForm.FULL && reset != null) "$h5 · $reset" else h5

/**
 * La riga delle tre pillole (variante A, 09/10 17:50): modello, quota, contesto, poi il menu ⋮ in fondo a destra. La quota
 * prende la forma più lunga che ci sta: col carattere grande o su uno schermo stretto si accorcia invece di andare a capo.
 * `fill` = tutta la larghezza (il menu a destra); senza, la larghezza che serve (sul tablet il nome sta a sinistra).
 */
@Composable
private fun MeterPills(
    fill: Boolean, tune: @Composable () -> Unit, quota: (@Composable (QuotaForm) -> Unit)?, context: (@Composable () -> Unit)?,
    changes: (@Composable () -> Unit)? = null, onChangesInline: (Boolean) -> Unit = {},
    more: @Composable () -> Unit,
) {
    androidx.compose.ui.layout.Layout(
        content = {
            Box { tune() }
            QuotaForm.entries.forEach { f -> Box { quota?.invoke(f) } }
            Box { context?.invoke() }
            Box { more() }
            Box { changes?.invoke() }
        },
    ) { ms, c ->
        val gap = 6.dp.roundToPx()
        val loose = c.copy(minWidth = 0, minHeight = 0)
        val tuneP = ms[0].measure(loose)
        val quotas = (1..3).map { ms[it].measure(loose) }
        val ctxP = ms[4].measure(loose)
        val moreP = ms[5].measure(loose)
        val chP = ms[6].measure(loose)
        // Sul tablet il nome sta a sinistra e prende il resto: le pillole non oltre due terzi della riga.
        val room = if (fill) c.maxWidth else c.maxWidth * 2 / 3
        // Franz, 24/10 18:23: le modifiche accanto al modello quando ci stanno con la quota nella forma più lunga.
        val base = { q: androidx.compose.ui.layout.Placeable -> listOf(tuneP, q, ctxP).filter { it.width > 0 } }
        val needOf = { ps: List<androidx.compose.ui.layout.Placeable> -> ps.sumOf { it.width } + gap * ps.size + moreP.width }
        val inline = chP.width > 0 && needOf(base(quotas[0]) + chP) <= room
        onChangesInline(inline)
        val parts = { q: androidx.compose.ui.layout.Placeable -> base(q).let { if (inline) listOf(it[0], chP) + it.drop(1) else it } }
        val need = { q: androidx.compose.ui.layout.Placeable -> needOf(parts(q)) }
        val q = quotas.firstOrNull { need(it) <= room } ?: quotas.last()
        // Il menu ⋮ sempre in fondo e libero (app-menu-tre-puntini-05-11, Franz 05/11 23:58): se neanche la quota più corta ci
        // sta, la quota esce dalla riga (è anche nella home), come nella web.
        val shown = if (need(q) <= room || q.width == 0) parts(q) else parts(q).filter { it !== q }
        val h = (shown + moreP).maxOf { it.height }
        val w = if (fill && c.hasBoundedWidth) c.maxWidth else minOf(needOf(shown), c.maxWidth)
        layout(w, h) {
            var x = 0
            shown.forEach { p -> p.placeRelative(x, (h - p.height) / 2); x += p.width + gap }
            moreP.placeRelative(w - moreP.width, (h - moreP.height) / 2)
        }
    }
}

/** La pillola del contesto: anellino nel colore delle soglie (`SessionMeters`) e «ctx 74%»; il tocco apre il suo foglio. */
@Composable
private fun ContextPill(pct: Int, enabled: Boolean, onClick: () -> Unit) {
    val tone = when (SessionMeters.contextTone(pct)) {
        it.pixelbox.cmwatch.rules.BriefCards.Tone.ALERT -> V3.Red
        it.pixelbox.cmwatch.rules.BriefCards.Tone.WARN -> V3.Wait
        else -> V3.Tx2
    }
    val frac = SessionMeters.contextFraction(pct) ?: 0f
    MeterPill(enabled, onClick) {
        MeterRing(frac, tone)
        // «ctx» davanti alla percentuale (Franz, 04/10 20:43), come «5h» davanti alla quota.
        Text(stringResource(R.string.ctx_short, pct), style = PillText, color = V3.Tx, maxLines = 1, softWrap = false)
    }
}

/** Il fondo comune delle pillole: stessa forma, stessa altezza della pillola del modello. Senza anello il testo sta al centro. */
@Composable
private fun MeterPill(enabled: Boolean, onClick: () -> Unit, ring: Boolean = true, content: @Composable RowScope.() -> Unit) {
    Surface(onClick = onClick, enabled = enabled, color = V3.S2, shape = CircleShape) {
        Row(Modifier.padding(start = if (ring) 8.dp else 10.dp, end = 10.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), content = content)
    }
}

/** L'anello delle misure: il binario e l'arco della frazione nel colore del tono. */
@Composable
private fun MeterRing(frac: Float, tone: androidx.compose.ui.graphics.Color) {
    androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
        val w = 2.5.dp.toPx()
        val inset = w / 2
        val sz = androidx.compose.ui.geometry.Size(size.width - w, size.height - w)
        drawArc(V3.S3, -90f, 360f, false, topLeft = androidx.compose.ui.geometry.Offset(inset, inset), size = sz, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
        drawArc(tone, -90f, 360f * frac, false, topLeft = androidx.compose.ui.geometry.Offset(inset, inset), size = sz, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}

/**
 * La quota delle 5 ore in testata (Franz, 04/10 20:43: «manca l'info di data e ora azzeramento»): anellino, «5h 4%» e l'ora in
 * cui si azzera sulla stessa riga, col giorno se non è oggi. Un dato vecchio nel colore dell'attesa. Il tocco porta a Utilizzo.
 */
@Composable
private fun QuotaPill(pct: Int, resetAt: Long?, stale: Boolean, now: Long, form: QuotaForm, onClick: () -> Unit) {
    val tone = if (stale) V3.Wait else when (SessionMeters.quotaTone(pct)) {
        it.pixelbox.cmwatch.rules.BriefCards.Tone.ALERT -> V3.Red
        it.pixelbox.cmwatch.rules.BriefCards.Tone.WARN -> V3.Wait
        else -> V3.Tx2
    }
    val zone = ZoneId.systemDefault()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val reset = resetAt?.takeIf { it > now }?.let { r ->
        java.time.format.DateTimeFormatter.ofPattern(if (SessionMeters.resetNeedsDay(r, now, zone)) "EEE HH:mm" else "HH:mm", locale)
            .format(Instant.ofEpochSecond(r).atZone(zone))
    }
    val desc = reset?.let { stringResource(R.string.quota_reset_desc, pct, it) } ?: stringResource(R.string.quota_h5_short, pct)
    val label = quotaLabel(form, stringResource(R.string.quota_h5_short, pct), reset)
    // Nella forma più corta l'anello lascia il posto a «5h», e il colore delle soglie passa al testo.
    val ring = form != QuotaForm.TINY
    Box(Modifier.semantics(mergeDescendants = true) { contentDescription = desc }) {
        MeterPill(true, onClick, ring) {
            if (ring) MeterRing((pct / 100f).coerceIn(0f, 1f), tone)
            Text(label, style = PillText, color = if (stale || !ring && tone != V3.Tx2) tone else V3.Tx, maxLines = 1, softWrap = false)
        }
    }
}

/** Quante immagini si possono mandare insieme: ognuna è un `report`, e il relay le esegue una per volta. */
private const val MAX_IMAGES = 5

/** Il testo che la voce sta leggendo: il suo tasto diventa Stop. Fornito da `MainActivity` da `Speech.speaking`. */
val LocalSpeaking = androidx.compose.runtime.staticCompositionLocalOf<String?> { null }
/** Franz 24/10 09:25: leggere un testo ad alta voce da dove non arriva un onSpeak (la finestra di conferma di un ok). */
val LocalSpeakText = androidx.compose.runtime.staticCompositionLocalOf<((String) -> Unit)?> { null }

/** Dove stanno le immagini della chat, per lo zoom del testo (app-zoom-testo-02-11). Fuori dalla chat, un registro che nessuno legge. */
internal val LocalChatImages = androidx.compose.runtime.staticCompositionLocalOf<MutableMap<Any, it.pixelbox.cmwatch.rules.ChatZoom.Area>> { java.util.concurrent.ConcurrentHashMap() }

/** Lo zoom del testo della conversazione (`ChatZoom`) e come cambiarlo, da `MainActivity`. */
val LocalChatZoom = androidx.compose.runtime.staticCompositionLocalOf { 1f }
val LocalSetChatZoom = androidx.compose.runtime.staticCompositionLocalOf<(Float) -> Unit> { {} }

/**
 * La conversazione si ingrandisce con due dita (Franz, 03/10 21:16): cambia la grandezza dei caratteri, che vanno a capo da
 * soli. Con un dito solo lo scorrimento resta della lista; con due il gesto è dello zoom.
 */
@Composable
private fun ZoomedText(content: @Composable () -> Unit) {
    val zoom = LocalChatZoom.current
    val current by androidx.compose.runtime.rememberUpdatedState(zoom)
    val setZoom by androidx.compose.runtime.rememberUpdatedState(LocalSetChatZoom.current)
    val d = androidx.compose.ui.platform.LocalDensity.current
    // Le immagini della chat, in pixel della finestra (app-zoom-testo-02-11): un pizzico che comincia lì non è del testo.
    val images = remember { java.util.concurrent.ConcurrentHashMap<Any, it.pixelbox.cmwatch.rules.ChatZoom.Area>() }
    val at = remember { floatArrayOf(0f, 0f) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { c -> c.positionInWindow().let { p -> at[0] = p.x; at[1] = p.y } }.pointerInput(Unit) {
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
            val downs = linkedMapOf(first.id to first.position)
            var mine: Boolean? = null
            do {
                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                event.changes.forEach { c -> if (c.pressed && c.id !in downs) downs[c.id] = c.position }
                if (event.changes.count { it.pressed } >= 2) {
                    // Si decide una volta, coi punti dove sono scese le dita: il gesto resta di chi l'ha cominciato.
                    val own = mine ?: it.pixelbox.cmwatch.rules.ChatZoom.textOwns(downs.values.map { p -> (p.x + at[0]) to (p.y + at[1]) }, images.values).also { o -> mine = o }
                    if (own) {
                        val z = event.calculateZoom()
                        if (z != 1f) setZoom(it.pixelbox.cmwatch.rules.ChatZoom.clamp(current * z))
                        event.changes.forEach { c -> c.consume() }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale * zoom),
            LocalChatImages provides images,
        ) { content() }
    }
}

/** La velocità della voce e come cambiarla mentre legge (`Speech.rate`, `Speech.setRateNow`), da `MainActivity`. */
val LocalSpeechRate = androidx.compose.runtime.staticCompositionLocalOf { it.pixelbox.cmwatch.rules.SpeechRate.NORMAL }

/**
 * Il campo che ha il cursore e quello che deve prenderlo (Franz, 04/10 20:53: cambiando sessione con lo swipe il testo
 * finiva nella sessione di prima). Il pager tiene viva la pagina che ha il fuoco anche fuori dallo schermo: chi scorre
 * sposta il fuoco sul campo della pagina che si vede.
 */
class FieldFocus {
    /** La sessione il cui campo ha il cursore adesso. */
    var owner by mutableStateOf<String?>(null)
    /** La sessione il cui campo deve prendere il cursore appena c'è. */
    var target by mutableStateOf<String?>(null)
}
val LocalFieldFocus = androidx.compose.runtime.staticCompositionLocalOf<FieldFocus?> { null }
val LocalSetSpeechRate = androidx.compose.runtime.staticCompositionLocalOf<(Float) -> Unit> { {} }

/**
 * La pillola «1,25×» accanto a ■ durante la lettura (Franz, 03/10 21:16). Dal 08/10 (19:50) il tocco passa alla velocità
 * dopo (`SpeechRate.next`) e la voce la usa subito; tenuta premuta apre lo slider nella barra di lettura.
 */
@Composable
fun RatePill() {
    val overlay = LocalReadingOverlay.current
    val rate = LocalSpeechRate.current
    val setRate = LocalSetSpeechRate.current
    RatePill(rate, onClick = { setRate(it.pixelbox.cmwatch.rules.SpeechRate.next(rate)) }, onLongClick = {
        overlay?.let { it.rateOpen = true; it.rateTouched = System.currentTimeMillis() }
    })
}

/** La stessa pillola con velocità, tocco e pressione lunga espliciti: la barra di lettura sta fuori dal provider della lettura. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun RatePill(rate: Float, onClick: () -> Unit, onLongClick: () -> Unit, interactive: Boolean = true) {
    val label = rateLabel(rate)
    val desc = stringResource(R.string.speech_rate_change, label)
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Surface(
        color = Cm.surface, shape = CircleShape,
        modifier = Modifier.clip(CircleShape).handCursor().semantics { contentDescription = desc }
            .then(if (interactive) Modifier.combinedClickable(onClick = onClick, onLongClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onLongClick() }) else Modifier),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Cm.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

/** Il paragrafo che la voce sta leggendo (`Speech.block`) e come dividere un testo in paragrafi (`Speech.blocksOf`). */
val LocalSpeakingBlock = androidx.compose.runtime.staticCompositionLocalOf<Int?> { null }
/** Voce 2 di app-animazioni-otto-26-11: la parola detta nel paragrafo letto, o null. */
val LocalSpeakingWord = androidx.compose.runtime.compositionLocalOf<Int?> { null }
val LocalBlocksOf = androidx.compose.runtime.staticCompositionLocalOf<(String) -> List<it.pixelbox.cmwatch.rules.AnswerText.Block>> {
    { t: String -> listOf(it.pixelbox.cmwatch.rules.AnswerText.Block(it.pixelbox.cmwatch.rules.AnswerText.Kind.PARA, t)) }
}

/**
 * La riga dal vivo in fondo alla chat, come nell'app nativa (Franz, 30/09 23:06): asterisco che gira nel corallo di
 * Claude, tempo del turno al secondo, e che cosa sta facendo (la descrizione dello strumento, o lo strumento, o una parola
 * di [it.pixelbox.cmwatch.rules.Pensiero]). Ferma con le animazioni spente.
 */
@Composable
private fun ActivityLine(s: Session, now: Long, last: TranscriptEntry? = null) {
    val off = animationsOff()
    // Il contatore e il lampeggio non sono movimento: vanno anche con le animazioni di sistema a zero, come il cursore
    // di testo (Franz, 01/10 15:57: sul suo telefono le scale sono a 0 e la riga restava ferma). Fermi solo negli
    // snapshot, che partono dall'ora della scheda.
    val still = LocalStill.current
    val nowS by androidx.compose.runtime.produceState(now, s.turnStarted, still) {
        if (!still) while (true) { value = System.currentTimeMillis() / 1000; kotlinx.coroutines.delay(1_000) }
    }
    // Lampeggio graduale, non acceso/spento (Franz, 01/10 18:13): l'opacità segue un coseno di 1,2 s calcolato a mano,
    // perché con le scale a zero le animazioni di Compose saltano subito al valore finale.
    val fade by androidx.compose.runtime.produceState(1f, still) {
        if (!still) while (true) {
            val t = (System.currentTimeMillis() % 1_200) / 1_200.0
            value = 0.3f + 0.7f * (0.5f + 0.5f * kotlin.math.cos(2 * Math.PI * t).toFloat())
            kotlinx.coroutines.delay(33)
        }
    }
    // Gira e pulsa mentre la sessione elabora (Franz, 01/10 06:44: «il simbolo accanto alla riga di stato pulsante»).
    val motion = if (off) null else androidx.compose.animation.core.rememberInfiniteTransition(label = "spin")
    // Stati letti solo nel livello dell'asterisco (Franz, 05/10 12:30): letti qui ricomponevano la riga a ogni fotogramma.
    val spinState = motion?.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2400, easing = androidx.compose.animation.core.LinearEasing)), label = "a")
    val pulseState = motion?.animateFloat(0.7f, 1.15f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(700), androidx.compose.animation.core.RepeatMode.Reverse), label = "p")
    val secs = s.turnStarted?.let { (nowS - it).coerceAtLeast(0) }
    // app-passi-leggibili-22-12: la descrizione, anche quando lo stato non la porta: la dice l'ultimo passo della trascrizione.
    val doing = remember(s.tool, s.toolNote, last) { it.pixelbox.cmwatch.rules.SceltaTesto.doing(s.tool, s.toolNote, last) }
    // app-riga-viva-ripetuta-24-12: se l'ultimo passo si vede nell'elenco e dice la stessa cosa, qui restano l'icona e il tempo.
    val repeated = LocalLiveStep.current?.seen?.value == true && remember(doing, last) { it.pixelbox.cmwatch.rules.SceltaTesto.saysStep(doing, last) }
    // app-parole-pensiero-25-12: senza un passo, la parola del momento; il lettore di schermo sente sempre «sto pensando».
    val word = if (repeated || doing != null) null else thinkingWord(s.name, s.turnStarted ?: s.since, nowS)
    val wordAlpha = wordFade(word)
    val what = if (repeated) "" else doing?.text ?: word.orEmpty()
    val spoken = if (word == null) null else listOfNotNull(secs?.let { elapsed(it) }, stringResource(R.string.live_thinking_me)).joinToString(" · ")
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        androidx.compose.foundation.Canvas(Modifier.size(18.dp).graphicsLayer { val spin = spinState?.value ?: 0f; val pulse = pulseState?.value ?: 1f; rotationZ = spin; scaleX = pulse; scaleY = pulse; alpha = if (motion == null) fade else 0.55f + 0.45f * ((pulse - 0.7f) / 0.45f) }) {
            val c = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2
            repeat(8) { i ->
                val ang = Math.toRadians(i * 45.0)
                val dx = kotlin.math.cos(ang).toFloat(); val dy = kotlin.math.sin(ang).toFloat()
                drawLine(Cm.modelOpus, androidx.compose.ui.geometry.Offset(c.x + dx * r * 0.25f, c.y + dy * r * 0.25f), androidx.compose.ui.geometry.Offset(c.x + dx * r, c.y + dy * r), strokeWidth = r * 0.22f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
        Text(
            modifier = Modifier.testTag("chat-riga-viva").then(if (spoken == null) Modifier else Modifier.clearAndSetSemantics { testTag = "chat-riga-viva"; text = AnnotatedString(spoken) }), text = androidx.compose.ui.text.buildAnnotatedString {
                secs?.let { pushStyle(androidx.compose.ui.text.SpanStyle(color = Cm.text2)); append(elapsed(it) + if (repeated) "" else " · "); pop() }
                if (doing?.raw == true) pushStyle(androidx.compose.ui.text.SpanStyle(color = Cm.text2, fontFamily = V3.Mono, fontSize = 13.sp))
                if (word != null) pushStyle(androidx.compose.ui.text.SpanStyle(color = Cm.text.copy(alpha = Cm.text.alpha * wordAlpha.value)))
                append(what)
            },
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 21.sp), color = Cm.text, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
        )
    }
}

/**
 * La chat fino in fondo, alla fine dell'ultima voce anche quando è più alta dello schermo: prima la voce, poi quello che
 * ne resta sotto il bordo. Mai `scrollToItem(ultima, Int.MAX_VALUE)`: sotto le transizioni condivise della home (un
 * LookaheadScope) la LazyColumn prende quello scostamento per 2^31 px da recuperare nella misura che si vede, il conto
 * trabocca e per mezzo secondo compare la cima della chat (video di Franz, 10/10 22:19).
 */
internal suspend fun androidx.compose.foundation.lazy.LazyListState.scrollToEnd(animate: Boolean = false) {
    val last = layoutInfo.totalItemsCount - 1
    if (last < 0) return
    // app-apertura-master-scatti-26-11 (Franz 26/11 23:27, «scorre a scatti»): se l'ultima voce è già in vista e sta solo crescendo,
    // basta scorrere di quanto è cresciuta, un movimento solo. Prima ogni riga nuova rifaceva scrollToItem, che riporta la voce in
    // cima, e poi scrollBy con una misura vecchia: uno strappo per riga.
    if (layoutInfo.visibleItemsInfo.none { it.index == last }) { if (animate) animateScrollToItem(last) else scrollToItem(last) }
    val info = layoutInfo
    val item = info.visibleItemsInfo.lastOrNull()?.takeIf { it.index == last } ?: return
    val over = (item.offset + item.size - (info.viewportEndOffset - info.afterContentPadding)).toFloat()
    if (over > 0f) if (animate) animateScrollBy(over) else scrollBy(over)
}

@Composable
private fun elapsed(s: Long): String = when {
    s < 60 -> stringResource(R.string.live_s, s)
    s < 3600 -> stringResource(R.string.live_ms, s / 60, s % 60)
    else -> stringResource(R.string.live_hm, s / 3600, (s % 3600) / 60)
}


/**
 * app-trova-messaggi-20-11: la barra del salto al posto del campo, sotto il pollice: «I tuoi messaggi», «11 di 12», le due frecce piccole
 * (su il messaggio prima, giù quello dopo) e la ✕ che torna al campo e in fondo. Ai capi la freccia si spegne.
 */
@Composable
internal fun MineJumpBar(pos: Pair<Int, Int>?, canUp: Boolean, canDown: Boolean, onUp: () -> Unit, onDown: () -> Unit, onClose: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).navigationBarsPadding().testTag("mine-jump-bar"),
        shape = RoundedCornerShape(28.dp), color = V3.S2, border = androidx.compose.foundation.BorderStroke(1.dp, V3.Line), shadowElevation = 6.dp,
    ) {
        Row(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(1f)) {
                // Col testo grande va a capo, mai tagliato (una riga logica, due righe fisiche).
                Text(stringResource(R.string.mine_jump), style = V3.Name.copy(fontSize = 15.sp))
                pos?.let { (i, n) -> Text(stringResource(R.string.mine_jump_pos, i, n), style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = V3.Tx2, maxLines = 1) }
            }
            MineJumpArrow(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.mine_jump_prev), canUp, onUp)
            MineJumpArrow(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.mine_jump_next), canDown, onDown)
            MineJumpArrow(Icons.Rounded.Close, stringResource(R.string.mine_jump_close), true, onClose)
        }
    }
}

@Composable
private fun MineJumpArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(onClick = onClick, enabled = on, interactionSource = press, modifier = Modifier.size(44.dp).pressScale(press), shape = CircleShape, color = V3.S3, contentColor = if (on) V3.Tx else V3.Tx3.copy(alpha = .4f)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, modifier = Modifier.size(22.dp)) }
    }
}

/**
 * Voce 2, fedele all'originale (Read along; app-animazioni-fedeli-26-11): nel paragrafo letto una pillola sta dietro la parola che la
 * voce sta dicendo, le parole già dette sono in chiaro. La pillola ha due bordi con due molle, quello davanti 520 40 e quello dietro
 * 210 26, così si allunga mentre va; l'altezza segue con la 600 48 e la comparsa con la 300 30. A capo non scivola: si riapre dalla
 * parola nuova. Margine di 0,16 em ai lati, alta 1,3 em, angoli di 0,34 em. Con le animazioni spente, al posto.
 */
@Composable
internal fun ReadAlongText(t: AnnotatedString, word: Int, style: androidx.compose.ui.text.TextStyle, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    val ws = it.pixelbox.cmwatch.rules.Animazioni.words(t.text)
    val k = if (ws.isEmpty()) -1 else word.coerceIn(0, ws.lastIndex)
    val off = animationsOff()
    var layout by remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val L = remember { androidx.compose.animation.core.Animatable(0f) }
    val R = remember { androidx.compose.animation.core.Animatable(0f) }
    val Y = remember { androidx.compose.animation.core.Animatable(0f) }
    val O = remember { androidx.compose.animation.core.Animatable(0f) }
    var lineTop by remember { androidx.compose.runtime.mutableFloatStateOf(Float.NaN) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val em = with(density) { style.fontSize.toPx() }
    LaunchedEffect(k, layout) {
        val lay = layout ?: return@LaunchedEffect
        if (k < 0 || ws[k].last >= lay.layoutInput.text.length) { scope.launch { O.animateTo(0f, Molla.of(300f, 30f)) }; return@LaunchedEffect }
        val a = lay.getBoundingBox(ws[k].first)
        val b = lay.getBoundingBox(ws[k].last)
        val line = lay.getLineForOffset(ws[k].first)
        val l = a.left - 0.16f * em
        val r = b.right + 0.16f * em
        val top = lay.getLineTop(line) + (lay.getLineBottom(line) - lay.getLineTop(line) - 1.3f * em) / 2f
        val forward = l >= L.targetValue
        if (off || lineTop.isNaN() || kotlin.math.abs(top - lineTop) > 2f || O.value < 0.05f) {
            L.snapTo(l); R.snapTo(l); Y.snapTo(top)
        }
        lineTop = top
        if (off) { L.snapTo(l); R.snapTo(r); Y.snapTo(top); O.snapTo(1f); return@LaunchedEffect }
        scope.launch { O.animateTo(1f, Molla.of(300f, 30f)) }
        scope.launch { L.animateTo(l, if (forward) Molla.of(210f, 26f) else Molla.of(520f, 40f)) }
        scope.launch { R.animateTo(r, if (forward) Molla.of(520f, 40f) else Molla.of(210f, 26f)) }
        scope.launch { Y.animateTo(top, Molla.of(600f, 48f)) }
    }
    val pill = V3.Busy.copy(alpha = 0.3f)
    val shown = if (k < 0) t else androidx.compose.ui.text.buildAnnotatedString {
        append(t)
        addStyle(androidx.compose.ui.text.SpanStyle(color = Cm.text), 0, ws[k].last + 1)
    }
    Text(
        shown, style = style, color = color, onTextLayout = { layout = it },
        modifier = modifier.drawBehind {
            val o = O.value.coerceIn(0f, 1f)
            if (o <= 0f) return@drawBehind
            val w = (R.value - L.value).coerceAtLeast(0f)
            drawRoundRect(
                pill.copy(alpha = pill.alpha * o), topLeft = androidx.compose.ui.geometry.Offset(L.value, Y.value),
                size = androidx.compose.ui.geometry.Size(w, 1.3f * em), cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.34f * em),
            )
        },
    )
}

