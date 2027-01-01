package it.pixelbox.cmwatch.mobile

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.ime
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.HorizontalSplit
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Close
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.ExperimentalMaterial3Api
import it.pixelbox.cmwatch.mobile.ui.ModalBottomSheet
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.rules.CloseSplash
import it.pixelbox.cmwatch.rules.ShareLimits
import it.pixelbox.cmwatch.contract.EventKind
import it.pixelbox.cmwatch.mobile.pair.Phase
import it.pixelbox.cmwatch.mobile.ui.*
import androidx.compose.ui.draw.alpha
import it.pixelbox.cmwatch.rules.PairAddText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.pairing.PairingRecord
import it.pixelbox.cmwatch.rules.AppLanguage
import it.pixelbox.cmwatch.rules.PhoneDiary
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.rules.ChatFeed
import it.pixelbox.cmwatch.rules.ChatRules
import it.pixelbox.cmwatch.rules.Tune
import it.pixelbox.cmwatch.rules.PhoneBoard
import it.pixelbox.cmwatch.rules.PhoneOverview
import it.pixelbox.cmwatch.rules.Sent
import it.pixelbox.cmwatch.rules.Slash
import it.pixelbox.cmwatch.rules.PhoneTerminal
import it.pixelbox.cmwatch.rules.TerminalLive
import it.pixelbox.cmwatch.rules.StartRoute
import it.pixelbox.cmwatch.rules.MasterSheet
import it.pixelbox.cmwatch.contract.Freshness
import it.pixelbox.cmwatch.rules.PhonePrimary
import it.pixelbox.cmwatch.data.Repo
import it.pixelbox.cmwatch.rules.DiffRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.async

/** La «sessione» dei riquadri per «Per te» in Dalla master (app-riall-2-viste-16-11): aperta o chiusa come «Per te» in una sessione. */
private const val PER_TE_HOME = "·dalla-master"

/** app-va-riga-riappare-28-11: quanto resta nascosta al massimo una voce risposta da qui, se le attese non la tolgono prima. */
private const val PER_TE_HOLD_MS = 5 * 60_000L
/** app-ospite-12-12: dove l'ospite scarica l'app (le pre-release della CI, contratto 1.177): la pagina delle release del repo pubblico. */
private const val RELEASES_URL = "https://github.com/frsorrentino/supervisor-app/releases"

class MainActivity : ComponentActivity() {
    /** Un dito è sullo schermo: lo guarda la guardia del volo (Franz 31/10 22:15). Qui, prima di ogni gesto che può cancellarsi. */
    private val fingerDown = mutableStateOf(false)

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        fingerDown.value = ev.actionMasked != android.view.MotionEvent.ACTION_UP && ev.actionMasked != android.view.MotionEvent.ACTION_CANCEL
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) it.pixelbox.cmwatch.mobile.ui.LastPress.set(androidx.compose.ui.geometry.Offset(ev.rawX, ev.rawY))
        return super.dispatchTouchEvent(ev)
    }

    private val app get() = application as PhoneApp

    /**
     * app-tasti-riscontro-20-11 (Franz 20/11 08:35: «Occorre che ogni tasto dia un feedback all'utente»; 09:46: «Estendi il
     * controllo ai comandi appesi»): un tocco che manda un comando dice subito «Mando al PC»; se l'esito non arriva, dice a che punto è
     * («Il PC non ha ancora preso il comando», «Il PC ci sta lavorando»), aggiorna quando l'esito arriva anche tardi, e oltre
     * CmdTrack.MAX_S chiude con «nessuna risposta». «In coda» porta il nome della sessione e diventa «consegnato» quando la sessione
     * lo prende. [sent] riceve l'id quando il comando è partito. Le fasi in CmdTrack (core), uguali alla web.
     */
    private fun tapResult(scope: kotlinx.coroutines.CoroutineScope, ok: String, sent: (String) -> Unit = {}, session: String? = null, send: suspend () -> String) {
        fun say(text: String) = android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_SHORT).show()
        say(getString(R.string.tap_sending))
        scope.launch {
            val r0 = runCatching { send() }
            val id = r0.getOrNull()
            if (id == null) { say(getString(R.string.tap_not_sent, r0.exceptionOrNull()?.message ?: getString(R.string.queue_full))); return@launch }
            sent(id)
            val sentAt = System.currentTimeMillis() / 1000
            var shown = it.pixelbox.cmwatch.rules.CmdTrack.Phase.SENDING
            while (true) {
                val elapsed = System.currentTimeMillis() / 1000 - sentAt
                val r = app.repo.resultsById.value[id] ?: if (elapsed >= it.pixelbox.cmwatch.rules.CmdTrack.WAIT_S) app.repo.peek(id) else null
                val taken = if (r == null && elapsed >= it.pixelbox.cmwatch.rules.CmdTrack.WAIT_S) app.repo.taken(id) else null
                val ses = session?.let { n -> app.repo.snapshot.value.state?.sessions?.firstOrNull { x -> x.name == n } }
                val p = it.pixelbox.cmwatch.rules.CmdTrack.phase(elapsed, r, taken, ses, sentAt)
                if (p != shown) {
                    shown = p
                    say(when (p) {
                        it.pixelbox.cmwatch.rules.CmdTrack.Phase.SENDING -> getString(R.string.tap_sending)
                        it.pixelbox.cmwatch.rules.CmdTrack.Phase.NOT_TAKEN -> getString(R.string.track_not_taken)
                        it.pixelbox.cmwatch.rules.CmdTrack.Phase.WORKING -> getString(R.string.track_working)
                        it.pixelbox.cmwatch.rules.CmdTrack.Phase.DONE -> ok
                        it.pixelbox.cmwatch.rules.CmdTrack.Phase.QUEUED -> session?.let { n -> getString(R.string.track_queued, n) } ?: getString(R.string.tap_queued)
                        it.pixelbox.cmwatch.rules.CmdTrack.Phase.DELIVERED -> getString(R.string.track_delivered, session ?: "")
                        it.pixelbox.cmwatch.rules.CmdTrack.Phase.REFUSED -> getString(R.string.tap_refused, r?.text.orEmpty())
                        it.pixelbox.cmwatch.rules.CmdTrack.Phase.NO_ANSWER -> getString(R.string.track_no_answer)
                    })
                }
                // Un «in coda» senza sessione da guardare non diventa mai «consegnato»: ci si ferma lì.
                if (it.pixelbox.cmwatch.rules.CmdTrack.final(p) || (p == it.pixelbox.cmwatch.rules.CmdTrack.Phase.QUEUED && (session == null || elapsed >= 3_600))) break
                kotlinx.coroutines.delay(it.pixelbox.cmwatch.rules.CmdTrack.POLL_MS)
            }
        }
    }
    private val speech get() = (application as PhoneApp).speech
    private val readingOverlay = it.pixelbox.cmwatch.mobile.ui.ReadingOverlay()
    // app-suggerimenti-mazzo-03-12: lo strato in cima alla schermata, sopra la barra della master (la scheda del mazzo in mano o in volo).
    private val topLayer = it.pixelbox.cmwatch.mobile.ui.TopLayer()
    /** app-preferiti-12-12: le azioni dei preferiti, messe da [Main] una volta e date a tutta l'app con LocalFavActions. */
    private val favHolder = mutableStateOf<it.pixelbox.cmwatch.mobile.ui.FavActions?>(null)
    /** I lavori delle sessioni (app-lavori-per-aree-27-12): le letture sono sue, dove si va lo dice Main. */
    private val lavori by lazy { it.pixelbox.cmwatch.mobile.ui.LavoriHost(lifecycleScope, getSharedPreferences(it.pixelbox.cmwatch.mobile.ui.LavoriHost.PREFS, MODE_PRIVATE)).apply { read((application as PhoneApp).repo); say = { r -> android.widget.Toast.makeText(this@MainActivity, r, android.widget.Toast.LENGTH_LONG).show() } } }
    private val localeManager by lazy { getSystemService(android.app.LocaleManager::class.java) }
    /**
     * Un avvio nuovo cambia l'id, una rotazione lo tiene (restyling 30/09): sotto `key(launchId)` lo stato salvato di
     * schede e scheda aperta si ritrova solo dopo una rotazione, non quando il sistema ricrea l'app uccisa in background.
     */
    private var launchId by mutableStateOf("")
    /** Quando l'app è uscita di scena, non per una rotazione: al ritorno dopo un'assenza lunga si riparte dalla Panoramica. */
    private var stoppedAt: Long? = null
    /** Una notifica con domanda chiede la coda «Ti aspettano» (piano 30/09, Task 1); `Main` la apre e la azzera. */
    private var queueAsked by mutableStateOf(false)
    /** Dal widget: il nome della sessione da aprire, "" per la Panoramica, null per niente. */
    private var sessionAsked by mutableStateOf<String?>(null)
    /** app-root-notifica-09-12: la richiesta di root chiesta dalla notifica, finché lo stato non la porta. */
    private var rootAsked by mutableStateOf<String?>(null)
    /** L'invito a zero tocchi dal relay (`cmwatch://pair?q=`): la riga del QR, in attesa della conferma. */
    private var pairInvite by mutableStateOf<String?>(null)

    /**
     * app-file-originali-02-12 (Franz 02/12 19:06): la proposta aperta per un'immagine oltre il limite, col nome, il peso e il limite in byte;
     * il pannello ([it.pixelbox.cmwatch.mobile.ui.ShrinkOfferContent]) completa [answer] col sì («Manda ridotta») o col no.
     */
    private class ShrinkAsk(val name: String, val size: Long, val limit: Long, val answer: kotlinx.coroutines.CompletableDeferred<Boolean>, val incoming: Boolean = false)
    private var shrinkAsk by mutableStateOf<ShrinkAsk?>(null)

    /** Chiede se mandare ridotta un'immagine oltre il limite e aspetta la scelta; chiuso il pannello senza scegliere, è un no. */
    /** [incoming] (app-file-originali-ricevuti-02-12): un file che arriva dal PC, «Ricevila ridotta» invece di «Manda ridotta». */
    private suspend fun askShrink(name: String, size: Long, limit: Long, incoming: Boolean = false): Boolean {
        val a = ShrinkAsk(name, size, limit, kotlinx.coroutines.CompletableDeferred(), incoming)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { shrinkAsk = a }
        return try { a.answer.await() } finally {
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable + kotlinx.coroutines.Dispatchers.Main) { if (shrinkAsk === a) shrinkAsk = null }
        }
    }

    /** Un'immagine da mandare: il tipo e i byte, o perché non parte. */
    private sealed interface Picked {
        class Ok(val mime: String, val bytes: ByteArray) : Picked
        object Declined : Picked
        object Unreadable : Picked
        object Empty : Picked
    }

    /** Contratto 1.171: il perché di un «cannot reduce» del relay, in italiano. */
    private fun fitWhy(w: it.pixelbox.cmwatch.rules.FileRefusal.Why): Int = when (w) {
        it.pixelbox.cmwatch.rules.FileRefusal.Why.NOT_IMAGE -> R.string.fit_why_not_image
        it.pixelbox.cmwatch.rules.FileRefusal.Why.FRAMES -> R.string.fit_why_frames
        it.pixelbox.cmwatch.rules.FileRefusal.Why.PIXELS -> R.string.fit_why_pixels
        it.pixelbox.cmwatch.rules.FileRefusal.Why.TOO_LARGE -> R.string.fit_why_too_large
        it.pixelbox.cmwatch.rules.FileRefusal.Why.NOT_EVEN_640 -> R.string.fit_why_640
        it.pixelbox.cmwatch.rules.FileRefusal.Why.OTHER -> R.string.file_failed
    }

    /** Il tipo di un allegato; le copie di «Riprova» (file://) il sistema non le tipizza: lo dice l'estensione, se no JPEG come prima. */
    private fun mimeOf(uri: Uri): String = contentResolver.getType(uri)
        ?: android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(android.webkit.MimeTypeMap.getFileExtensionFromUrl(uri.toString()).lowercase())
        ?: "image/jpeg"

    /** L'estensione della copia locale di un'immagine, per ritrovarne il tipo a «Riprova». */
    private fun extOf(mime: String): String = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"

    /**
     * app-file-originali-02-12 (Franz 02/12 19:06, «L'app deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli, ma
     * non puoi ridurli all'insaputa dell'utente o senza che lo voglia lui»): un'immagine allegata parte originale, coi suoi byte e il suo tipo,
     * a pezzi come i file. Oltre il limite (ShareLimits, SHRINK_OFFER) si chiede, e solo col sì si riduce (ImageShrink, 1600 px JPEG q85).
     * Prima ogni immagine era ridotta, sempre e senza dirlo.
     */
    private suspend fun pickImage(uri: Uri, mime: String, share: it.pixelbox.cmwatch.contract.Share?): Picked {
        val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { contentResolver.openInputStream(uri)?.use { s -> s.readBytes() } }.getOrNull() }
            ?: return Picked.Unreadable
        when (ShareLimits.incoming(mime, bytes.size.toLong(), share)) {
            ShareLimits.Incoming.EMPTY -> return Picked.Empty
            ShareLimits.Incoming.SHRINK_OFFER -> Unit
            else -> return Picked.Ok(mime, bytes)
        }
        val name = runCatching {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment ?: "immagine"
        if (!askShrink(name, bytes.size.toLong(), it.pixelbox.cmwatch.rules.ShareLimits.maxFileBytes(share))) return Picked.Declined
        val small = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { it.pixelbox.cmwatch.mobile.share.ImageShrink.jpeg(this@MainActivity, uri) }
            ?: return Picked.Unreadable
        return Picked.Ok("image/jpeg", small)
    }

    /**
     * Il tema scelto nelle impostazioni (app-tema-giorno-notte-11-11): lo tiene il sistema per quest'app (UiModeManager, API 31+), così
     * Compose, le risorse `values-night`, il fondo della finestra e le icone delle barre lo seguono; Automatico torna al telefono.
     */
    /**
     * Le prove citate nelle chat come schede (app-prova-scheda-in-chat-11-11): una lettura per prova (op `prove` col numero, con l'etag),
     * poi la cache; si rilegge solo dopo un Ok o un Non va dalla scheda. Le azioni le aggancia Main, dove stanno Verifica e la pagina.
     */
    private val provaCache = androidx.compose.runtime.mutableStateMapOf<Long, it.pixelbox.cmwatch.rules.ProvaLinks.Read?>()
    /**
     * app-favicon-siti-18-11 (contratto 1.153): le favicon dei siti per impronta. Una lettura `favicon` per impronta, poi il file in
     * files/favicons/<impronta>.png: un'impronta nuova è un'icona nuova, la vecchia resta finché la cartella non si svuota.
     */
    private val favicons = androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.graphics.ImageBitmap>()
    private val faviconAsked = mutableSetOf<String>()
    private fun faviconLoad(hash: String) {
        if (hash in favicons || !faviconAsked.add(hash)) return
        app.scope.launch(kotlinx.coroutines.Dispatchers.Main) {
            val file = java.io.File(java.io.File(filesDir, "favicons"), "$hash.png")
            val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { file.readBytes() }.getOrNull() }
                ?: it.pixelbox.cmwatch.rules.PatientRead.result(
                    send = { app.repo.command(CmdOp.FAVICON, null, hash) }, results = app.repo.resultsById, forget = { x -> app.repo.forget(x) }, giveUpOnRefusal = true,
                )?.let { r -> it.pixelbox.cmwatch.rules.Favicons.png(hash, r.ok, r.text) }
                    ?.also { b -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { file.parentFile?.mkdirs(); file.writeBytes(b) } } }
            val bmp = bytes?.let { b -> android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size) }
            if (bmp != null) favicons[hash] = bmp.asImageBitmap() else faviconAsked.remove(hash)
        }
    }
    private var provaOpenFn: (Long) -> Unit = {}
    private var provaOkFn: suspend (Long) -> Boolean = { false }
    private var provaKoFn: suspend (it.pixelbox.cmwatch.contract.ProvaOne, String) -> Boolean = { _, _ -> false }
    private fun provaRead(n: Long) = app.scope.launch(kotlinx.coroutines.Dispatchers.Main) {
        val r = it.pixelbox.cmwatch.rules.PatientRead.result(
            send = { app.repo.command(CmdOp.PROVE, null, n.toString()) }, results = app.repo.resultsById, forget = { x -> app.repo.forget(x) }, giveUpOnRefusal = true,
        )
        if (r != null) provaCache[n] = it.pixelbox.cmwatch.rules.ProvaLinks.read(r.ok, r.text)
    }
    private val provaCards = it.pixelbox.cmwatch.mobile.ui.ProvaCardsHost(
        read = { n -> provaCache[n] },
        ask = { n -> if (n !in provaCache) { provaCache[n] = null; provaRead(n) } },
        open = { n -> provaOpenFn(n) },
        ok = { n -> provaOkFn(n).also { provaRead(n) } },
        ko = { p, why -> provaKoFn(p, why).also { provaRead(p.id) } },
        closedProve = { provaClosedSet },
    )
    /** app-carte-stato-vivo-20-11: le prove viste fra le aperte di `attese` (le stesse di «Per te»), e quelle uscite poi. */
    private val provaSeenOpen = mutableSetOf<Long>()
    private var provaClosedSet by mutableStateOf<Set<Long>>(emptySet())
    /**
     * Le richieste citate nelle chat e fisse in home come schede compatte (app-scheda-scelta-12-11, contratto 1.137): una lettura `attesa`
     * con `archive` per id, poi la cache; un rifiuto (una richiesta che il PC non conosce più, o un relay di prima) lascia il link. Si
     * rileggono dopo una risposta dalla scheda e quando cambiano le richieste aperte nello stato. L'apertura la aggancia Main.
     */
    private val waitCache = androidx.compose.runtime.mutableStateMapOf<String, it.pixelbox.cmwatch.mobile.ui.WaitCardRead?>()
    private var waitOpenFn: (String) -> Unit = {}
    private fun waitRead(id: String) = app.scope.launch(kotlinx.coroutines.Dispatchers.Main) {
        val r = it.pixelbox.cmwatch.rules.PatientRead.result(
            send = { app.repo.command(CmdOp.ATTESA, null, id, archive = true) }, results = app.repo.resultsById, forget = { x -> app.repo.forget(x) }, giveUpOnRefusal = true,
        )
        if (r != null) waitCache[id] = if (!r.ok) it.pixelbox.cmwatch.mobile.ui.WaitCardRead.Gone
            else runCatching { it.pixelbox.cmwatch.contract.ContractJson.decodeWait(r.text) }.getOrNull()?.let { w -> it.pixelbox.cmwatch.mobile.ui.WaitCardRead.Got(w) } ?: it.pixelbox.cmwatch.mobile.ui.WaitCardRead.Gone
    }
    /** Rilegge le schede in cache che `match` sceglie: una risposta partita, le richieste aperte cambiate nello stato. */
    private fun waitRefresh(match: (it.pixelbox.cmwatch.contract.WaitItem) -> Boolean) {
        waitCache.entries.toList().forEach { (id, v) -> if ((v as? it.pixelbox.cmwatch.mobile.ui.WaitCardRead.Got)?.item?.let(match) == true) waitRead(id) }
    }
    private val waitCards = it.pixelbox.cmwatch.mobile.ui.WaitCardsHost(
        read = { id -> waitCache[id] },
        ask = { id -> if (id !in waitCache) { waitCache[id] = null; waitRead(id) } },
        open = { id -> waitOpenFn(id) },
    )
    private val themePrefs by lazy { getSharedPreferences("theme", MODE_PRIVATE) }
    private var themeChoice by mutableStateOf(it.pixelbox.cmwatch.rules.AppTheme.Choice.AUTO)
    private fun applyTheme(c: it.pixelbox.cmwatch.rules.AppTheme.Choice) {
        themePrefs.edit().putString("choice", c.key).apply()
        getSystemService(android.app.UiModeManager::class.java)?.setApplicationNightMode(when (c) {
            it.pixelbox.cmwatch.rules.AppTheme.Choice.AUTO -> android.app.UiModeManager.MODE_NIGHT_AUTO
            it.pixelbox.cmwatch.rules.AppTheme.Choice.DAY -> android.app.UiModeManager.MODE_NIGHT_NO
            it.pixelbox.cmwatch.rules.AppTheme.Choice.NIGHT -> android.app.UiModeManager.MODE_NIGHT_YES
        })
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        themeChoice = it.pixelbox.cmwatch.rules.AppTheme.fromKey(themePrefs.getString("choice", null))
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) intent?.let(::route)
        // app-tablet-controllo-aggiornamenti-03-12 (Franz 03/12 22:10): con l'app aperta un controllo ogni 10 minuti, finché è almeno STARTED;
        // il tablet fermo sulla plancia controllava solo all'avvio (onStart). Il cancello di checkIfDue resta: al più ogni 5 minuti.
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    delay(it.pixelbox.cmwatch.rules.AppUpdate.OPEN_EVERY_S * 1000)
                    app.updater.checkIfDue()
                }
            }
        }
        val rotating = savedInstanceState?.getBoolean(KEY_ROTATING) == true
        launchId = savedInstanceState?.getString(KEY_LAUNCH)?.takeIf { rotating } ?: java.util.UUID.randomUUID().toString()
        enableEdgeToEdge()
        // Pixel Tablet in finestra (Android 15+): la barra del titolo trasparente, la disegna la plancia (Franz, 05/10 11:21).
        if (android.os.Build.VERSION.SDK_INT >= 35) window.insetsController?.setSystemBarsAppearance(
            android.view.WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
            android.view.WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
        )
        setContent {
            // app-download-fuori-scheda-04-11: i link a file (APK, video, archivi) vanno al gestore dei download, non al browser.
            val baseUri = androidx.compose.ui.platform.LocalUriHandler.current
            val uriHandler = remember { DownloadLinks(this@MainActivity, baseUri) }
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalUriHandler provides uriHandler, it.pixelbox.cmwatch.mobile.ui.LocalFavicons provides favicons, it.pixelbox.cmwatch.mobile.ui.LocalFilmati provides app.filmati) {
            CmPhoneTheme {
                val settings by app.prefs.flow.collectAsStateWithLifecycle(initialValue = null)
                val ui by app.pairing.ui.collectAsStateWithLifecycle()
                val scope = rememberCoroutineScope()
                var paste by remember { mutableStateOf(false) }
                // Dopo un riavvio per un altro progetto Firebase si riprende il QR salvato.
                LaunchedEffect(Unit) { app.pairing.resume() }
                LaunchedEffect(ui.phase) {
                    when (ui.phase) {
                        Phase.RESTART -> { app.files.clear(); Restarter.restart(this@MainActivity) }
                        Phase.DONE -> { Buzz.done(this@MainActivity); app.reconfigure() }
                        else -> Unit
                    }
                }
                // app-ospite-12-12: un QR d'ospite su un'app abbinata a Franz la toglierebbe dai suoi dispositivi: prima si chiede.
                var guestOver by remember { mutableStateOf<String?>(null) }
                fun scan() {
                    scope.launch {
                        when (val r = Scanner.scan(this@MainActivity)) {
                            is Scanner.Result.Read -> if (it.pixelbox.cmwatch.pairing.PairQr.parse(r.text)?.guest == true && settings?.paired == true &&
                                it.pixelbox.cmwatch.pairing.FirebaseConfig.fromJson(settings?.firebaseJson)?.gid == null) guestOver = r.text
                                else app.pairing.run(r.text)
                            Scanner.Result.Unavailable -> paste = true
                            Scanner.Result.Cancelled -> Unit
                        }
                    }
                }
                // Indietro da un errore: si torna alla schermata di prima, niente resta a metà.
                BackHandler(enabled = ui.phase == Phase.FAILED) { app.pairing.reset() }
                guestOver?.let { text ->
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { guestOver = null },
                        title = { Text(androidx.compose.ui.res.stringResource(R.string.guest_over_title)) },
                        text = { Text(androidx.compose.ui.res.stringResource(R.string.guest_over_text)) },
                        confirmButton = { androidx.compose.material3.TextButton(onClick = { guestOver = null; scope.launch { app.pairing.run(text) } }) { Text(androidx.compose.ui.res.stringResource(R.string.guest_over_ok)) } },
                        dismissButton = { androidx.compose.material3.TextButton(onClick = { guestOver = null }) { Text(androidx.compose.ui.res.stringResource(android.R.string.cancel)) } },
                    )
                }
                val s = settings ?: return@CmPhoneTheme
                when {
                    ui.phase != Phase.IDLE -> PairingScreen(
                        ui,
                        onRetry = { scope.launch { app.pairing.retry() } },
                        onRescan = ::scan,
                        onWithoutWatch = { scope.launch { app.pairing.retry(withoutWatch = true) } },
                        onInstallOnWatch = { scope.launch { app.pairing.installOnWatch() } },
                        onDone = { app.pairing.reset() },
                    )
                    s.paired || s.demoMode -> it.pixelbox.cmwatch.mobile.ui.ConNascosta(app.riservatezza.nascosta, app.riservatezza::mostra) { key(launchId) {
                        Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                            androidx.compose.runtime.CompositionLocalProvider(it.pixelbox.cmwatch.mobile.ui.LocalReadingOverlay provides readingOverlay, it.pixelbox.cmwatch.mobile.ui.LocalTopLayer provides topLayer) {
                                androidx.compose.runtime.CompositionLocalProvider(it.pixelbox.cmwatch.mobile.ui.LocalProvaCards provides provaCards, it.pixelbox.cmwatch.mobile.ui.LocalWaitCards provides waitCards) {
                                    androidx.compose.runtime.CompositionLocalProvider(it.pixelbox.cmwatch.mobile.ui.LocalFavActions provides favHolder.value, it.pixelbox.cmwatch.mobile.ui.LocalLavori provides lavori) { SpeechLocals { Main(s.demoMode, s.ttsMinChars, s.host, s.pairingJson, ::scan) } }
                                }
                            }
                            it.pixelbox.cmwatch.mobile.ui.ReadingOverlayHost(readingOverlay)
                            it.pixelbox.cmwatch.mobile.ui.TopLayerHost(topLayer)
                            // Contratto 1.55: una risposta a una domanda già risolta al PC lo dice in chiaro.
                            val resolvedWord = androidx.compose.ui.res.stringResource(R.string.answer_already_resolved)
                            val typedWord = androidx.compose.ui.res.stringResource(R.string.typed_refusal)
                            val refusals = remember(resolvedWord, typedWord) {
                                // app-chiudi-scheda-20-11: il no di una chiusura lo dice una volta sola la carta della chiusura, in
                                // italiano; qui sotto ripeteva il testo del relay («not closed: it is attached to the PC»).
                                app.repo.userResults.filter { r -> it.pixelbox.cmwatch.rules.CloseSplash.refusals(r.text).isEmpty() && !it.pixelbox.cmwatch.rules.ProveOk.alreadyDone(r.text) && !it.pixelbox.cmwatch.rules.WaitGone.gone(r.text) }.map { r ->
                                    // Contratto 1.161 (issue #4): il testo scritto a mano nella casella del PC detto per bene.
                                    val typed = it.pixelbox.cmwatch.rules.VociAssenti.typedIn(r.text)
                                    r.copy(text = if (typed != null) typedWord.format(typed) else it.pixelbox.cmwatch.rules.QuestionRules.refusalText(
                                        r, app.repo.answeredQuestion(r.id), app.repo.snapshot.value.state?.sessions.orEmpty(), resolvedWord,
                                    ))
                                }
                            }
                            RefusalBanner(refusals, androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
                        }
                    } }
                    else -> NotPairedScreen(onPair = ::scan, onPaste = { paste = true }, onDemo = { app.setDemo(true) })
                }
                if (paste) PasteDialog(onPair = { t -> paste = false; scope.launch { app.pairing.run(t) } }, onDismiss = { paste = false })
                // Franz, 04/10 15:48 («ok c»): l'invito che il relay apre sul Chromebook. Il link si può aprire anche da una
                // pagina web, quindi mai un accoppiamento silenzioso: si dice a quale PC e si accoppia solo col tocco.
                pairInvite?.let { line ->
                    it.pixelbox.cmwatch.pairing.PairQr.parse(line)?.let { qr ->
                        PairInviteDialog(qr.h, qr.add, onPair = { pairInvite = null; scope.launch { app.pairing.run(line) } }, onDismiss = { pairInvite = null })
                    } ?: run { pairInvite = null }
                }
            }
        }
        }
    }

    /**
     * app-play-voce-ovunque-27-11 (prova 1400 di app-play-lettura-ovunque-27-11, Franz 27/11: «nella card da cui sto rispondendo non c'è alcun tasto play»): la voce per
     * tutte le pagine, anche quelle a tutto schermo che Main apre prima della sua impalcatura (Ti aspetta, Da provare, i box...). Prima stava
     * solo nell'impalcatura, e lì il ▶ (ReadButton) senza voce non c'era. L'impalcatura la ridà uguale.
     */
    @Composable
    private fun SpeechLocals(content: @Composable () -> Unit) {
        val speaking by speech.speaking.collectAsStateWithLifecycle()
        val block by speech.block.collectAsStateWithLifecycle()
        val word by speech.word.collectAsStateWithLifecycle()
        val rate by speech.rate.collectAsStateWithLifecycle()
        ProvideSpeech(speaking, block, word, rate, speech::blocksOf, { t -> speech.toggle(t) }, speech::setRateNow, { t, i -> speech.speakBlocks(t, i) }, content)
    }

    /** app-ospite-12-12 (contratto 1.177): le azioni del lato di Franz dell'accesso limitato, fuori da [Main] (che è al limite della JVM). */
    private fun shareActions(): it.pixelbox.cmwatch.mobile.ui.ShareActions {
        suspend fun shareSend(op: CmdOp, arg: String?, text: String?, settings: it.pixelbox.cmwatch.rules.ShareSettings?): it.pixelbox.cmwatch.contract.CmdResult? {
            val id = runCatching { app.repo.command(op, null, arg, text, settings = settings?.toJson()) }.getOrNull() ?: return null
            return kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
        }
        return it.pixelbox.cmwatch.mobile.ui.ShareActions(
            create = { folder, name, s -> shareSend(CmdOp.SHARE_CREATE, folder, name, s) },
            list = { shareSend(CmdOp.SHARES, null, null, null) },
            set = { name, s -> shareSend(CmdOp.SHARE_SET, null, name, s) },
            revoke = { name -> shareSend(CmdOp.SHARE_REVOKE, null, name, null) },
            sendLink = {
                val text = getString(R.string.acl_link_text, RELEASES_URL)
                startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text), null))
            },
        )
    }

    /**
     * app-ospite-12-12 (contratto 1.177): abbinata con un QR d'ospite, l'app è solo questo: la home a elenco delle pratiche, la chat di
     * una sessione (`session`, la pagina di [Main]), le impostazioni minime. Niente master, Lavori, Risorse, menu, tabellone.
     */
    @Composable
    private fun GuestMain(
        gs: it.pixelbox.cmwatch.contract.State, guestNow: it.pixelbox.cmwatch.contract.Guest, open: String?, setOpen: (String?) -> Unit,
        now: Long, staleMin: Int?, session: @Composable (it.pixelbox.cmwatch.contract.Session) -> Unit,
    ) {
        val scope = rememberCoroutineScope()
        var guestSettings by rememberSaveable { mutableStateOf(false) }
        var guestPratica by remember { mutableStateOf<it.pixelbox.cmwatch.rules.GuestHome.Pratica?>(null) }
        var guestNew by rememberSaveable { mutableStateOf(false) }
        var guestNewBusy by remember { mutableStateOf(false) }
        var guestNotify by remember { mutableStateOf(GuestNotifyPrefs.read(this@MainActivity)) }
        val guestActs = remember {
            it.pixelbox.cmwatch.mobile.ui.GuestActions(
                openSession = { n -> setOpen(n) },
                pratica = { p -> guestPratica = p },
                answer = { n, k -> tapResult(scope, getString(R.string.tap_answered, n)) { app.repo.answer(n, k) } },
                newPratica = { guestNew = true },
                settings = { guestSettings = true },
            )
        }
        /** «Riprendi l'ultima conversazione»: la più recente della cartella fra quelle di `conversations`, riaperta con `reopen`. */
        fun resumePratica(p: it.pixelbox.cmwatch.rules.GuestHome.Pratica) {
            scope.launch {
                val id = runCatching { app.repo.command(CmdOp.CONVERSATIONS, null, null) }.getOrNull()
                val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                val last = r?.takeIf { x -> x.ok }?.let { x -> it.pixelbox.cmwatch.rules.Shares.conversations(x.text).firstOrNull { c -> c.cwd.trimEnd('/') == p.path.trimEnd('/') || p.path.endsWith("/" + c.folder) } }
                if (last == null) android.widget.Toast.makeText(this@MainActivity, r?.takeIf { x -> !x.ok }?.text ?: getString(R.string.guest_no_past), android.widget.Toast.LENGTH_LONG).show()
                else tapResult(scope, getString(R.string.tap_reopening, p.name)) { app.repo.command(CmdOp.REOPEN, null, last.id) }
            }
        }
        val openS = open?.let { x -> gs.sessions.firstOrNull { s -> s.name == x } }
        when {
            openS != null -> {
                it.pixelbox.cmwatch.mobile.ui.PageBackHandler { setOpen(null) }
                session(openS)
            }
            guestSettings -> {
                it.pixelbox.cmwatch.mobile.ui.PageBackHandler { guestSettings = false }
                it.pixelbox.cmwatch.mobile.ui.PageIn {
                    it.pixelbox.cmwatch.mobile.ui.GuestSettingsScreen(
                        guestNow, guestNotify, onNotify = { n -> guestNotify = n; GuestNotifyPrefs.save(this@MainActivity, n) },
                        themeLabel = getString(when (themeChoice) {
                            it.pixelbox.cmwatch.rules.AppTheme.Choice.AUTO -> R.string.theme_auto
                            it.pixelbox.cmwatch.rules.AppTheme.Choice.DAY -> R.string.theme_day
                            it.pixelbox.cmwatch.rules.AppTheme.Choice.NIGHT -> R.string.theme_night
                        }),
                        onTheme = {
                            val c = it.pixelbox.cmwatch.rules.AppTheme.Choice.entries.let { all -> all[(all.indexOf(themeChoice) + 1) % all.size] }
                            themeChoice = c; applyTheme(c)
                        },
                        onBack = { guestSettings = false },
                        onExit = { guestSettings = false; app.leaveGuest() },
                    )
                }
            }
            else -> it.pixelbox.cmwatch.mobile.ui.GuestHomeScreen(gs, guestNow, now, staleMin, guestActs)
        }
        guestPratica?.let { p ->
            it.pixelbox.cmwatch.mobile.ui.PraticaSheet(p, guestNow,
                onResume = if ("conversations" in gs.ops.orEmpty()) ({ guestPratica = null; resumePratica(p) }) else null,
                onNew = if ("launch" in gs.ops.orEmpty()) ({ guestPratica = null; tapResult(scope, getString(R.string.tap_launched, p.name)) { app.repo.command(CmdOp.LAUNCH, null, p.path, null) } }) else null,
                onDismiss = { guestPratica = null })
        }
        if (guestNew) it.pixelbox.cmwatch.mobile.ui.NewGuestPraticaDialog(guestNewBusy, onDismiss = { guestNew = false }) { name ->
            guestNewBusy = true
            scope.launch {
                // Contratto 1.177: `project_new` senza `arg` crea la pratica nella cartella dell'accesso; confermata subito, ci si apre la sessione.
                val id = runCatching { app.repo.command(CmdOp.PROJECT_NEW, null, null, name, confirm = true) }.getOrNull()
                val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                guestNewBusy = false
                if (r?.ok == true) { guestNew = false; r.session?.let { n -> setOpen(n) } }
                else android.widget.Toast.makeText(this@MainActivity, r?.text ?: getString(R.string.chat_no_answer), android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    // Fuori da Main, che è al limite dei 64 KB per metodo (app-riapre-chiusa-31-12): un `remember` mette il suo corpo dentro chi lo chiama.
    /** La riga «Lavori» della home: gli attivi sono il numero accanto al nome; a destra solo le parti non zero (app-richiede-te-righe-02-11). */
    private fun lavoriLineOf(
        st: it.pixelbox.cmwatch.contract.State, events: List<it.pixelbox.cmwatch.contract.Event>,
        donePages: Map<String, it.pixelbox.cmwatch.contract.DonePage>, zone: java.time.ZoneId, today: java.time.LocalDate,
    ): String? {
        val doneToday = it.pixelbox.cmwatch.rules.Lavori.doneToday(donePages, events, zone, today)
        return listOfNotNull(st.night.queued.takeIf { n -> n > 0 }?.let { n -> getString(R.string.lavori_home_night, n) }, doneToday.takeIf { n -> n > 0 }?.let { n -> getString(R.string.lavori_home_today, n) })
            .joinToString(" · ").ifEmpty { null }
    }

    /** Senza la lista unica: decisioni e prove che aspettano, per sessione viva. */
    private fun sessTodoOf(
        decisions: it.pixelbox.cmwatch.contract.DecisionsPage?, prove: it.pixelbox.cmwatch.contract.ProvePage?, live: Set<String>,
        sessionOf: (it.pixelbox.cmwatch.contract.ProveItem) -> String?,
    ): Map<String, Pair<Int, Int>> = buildMap {
        val d = mutableMapOf<String, Int>(); val v = mutableMapOf<String, Int>()
        decisions?.groups?.forEach { g -> g.items.forEach { i -> i.session?.takeIf { x -> x in live }?.let { x -> d[x] = (d[x] ?: 0) + 1 } } }
        prove?.groups?.forEach { g -> g.prove.forEach { x -> sessionOf(x)?.takeIf { n -> n in live }?.let { n -> v[n] = (v[n] ?: 0) + 1 } } }
        (d.keys + v.keys).forEach { n -> put(n, (d[n] ?: 0) to (v[n] ?: 0)) }
    }

    /** L'app accoppiata, o in Demo: tre schede (restyling 30/09), scheda sessione, terminale, Lancia, impostazioni. */
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
    @Composable
    private fun Main(demo: Boolean, ttsMinChars: Int, host: String?, pairingJson: String?, onRepair: () -> Unit) {
        val snap by app.repo.snapshot.collectAsStateWithLifecycle()
        // Il mini-controller della lettura (Franz, 03/10 23:00): cosa legge e da dove; su ogni schermata finché legge.
        val readingNow by speech.speaking.collectAsStateWithLifecycle()
        val fieldFocus = remember { it.pixelbox.cmwatch.mobile.ui.FieldFocus() }
        val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
        val readingSource by speech.source.collectAsStateWithLifecycle()
        // Il permesso delle notifiche si chiede solo accoppiati, mai in Demo.
        val askNotifications = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
        LaunchedEffect(demo) {
            if (!demo && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val events by app.repo.events.collectAsStateWithLifecycle()
        // Un comando rifiutato dal PC si dice in chiaro, con il motivo intero del relay (spec 29/09, «Errori»): `RefusalBanner`.
        val results by app.repo.resultsById.collectAsStateWithLifecycle()
        // Modello ed effort scelti dal telefono, per sessione: «nome/model», «nome/effort» (`Tune`).
        val tunePicks = remember { androidx.compose.runtime.mutableStateMapOf<String, Tune.Pick>() }
        // La riga «Risultati» chiusa con la X, per sessione: il risultato più recente di allora (Guardare.lastKey).
        val resultsPrefs = remember { getSharedPreferences("results_closed", MODE_PRIVATE) }
        // app-avviso-giallo-28-11 (Franz 28/11 17:19): l'avviso della 5 ore chiuso con la ×, per account; torna a una soglia nuova o dopo
        // l'azzeramento della finestra (QuotaWarning.shown).
        val quotaPrefs = remember { getSharedPreferences("quota_closed", MODE_PRIVATE) }
        var quotaClosed by remember { mutableStateOf(quotaPrefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()) }
        val resultsClosed = remember { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { resultsPrefs.all.forEach { (k, v) -> (v as? String)?.let { put(k, it) } } } }
        var refreshing by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val samples by app.repo.quotaSamples.collectAsStateWithLifecycle()
        val chatLog by app.chatLog.messages.collectAsStateWithLifecycle()
        val uploads by app.repo.uploads.collectAsStateWithLifecycle()
        val tabState = rememberSaveable { mutableStateOf(StartRoute.tab(restored = null)) }
        var tab by tabState
        // La master espansa nella home (Franz, 03/10 16:30-16:44). app-posizioni-sistema-27-11 gruppo 4: è il foglio della master e
        // `masterChat` vuol dire «a metà o intera» (`masterFull` dice quale); si riparte dall'ultima misura (MasterSheet.PREF). Gruppo 6: lo
        // stesso foglio sul tablet, con la stessa preferenza; quelle delle posizioni di prima (lato e misura, Home in riga) si tolgono in silenzio.
        val sheetSaved = remember { MasterSheet.read(getSharedPreferences("ui", MODE_PRIVATE).getString(MasterSheet.PREF, null)) }
        LaunchedEffect(Unit) { getSharedPreferences("ui", MODE_PRIVATE).edit().remove("master_place").remove("home_row_since").apply() }
        val masterChatState = rememberSaveable { mutableStateOf(sheetSaved != MasterSheet.Stop.ROW) }
        var masterChat by masterChatState
        var masterFull by rememberSaveable { mutableStateOf(sheetSaved == MasterSheet.Stop.FULL) }
        // Nome della sessione aperta; la master non è mai una pagina: aprirla, da qualunque strada, porta la home sulla sua chat.
        val openState = rememberSaveable { mutableStateOf<String?>(null) }
        val route = remember { OpenRoute(openState, tabState, masterChatState) }
        var open by route
        val visit = rememberVisit(snap)
        val watched = visit.watched
        var terminal by rememberSaveable { mutableStateOf<String?>(null) }   // nome della sessione del terminale
        var screenId by rememberSaveable { mutableStateOf<String?>(null) }
        var settingsOpen by rememberSaveable { mutableStateOf(false) }
        var featuresOpen by rememberSaveable { mutableStateOf(false) }
        // app-root-approva-07-12: «Comandi di root» dalle Impostazioni, la registrazione del telefono.
        var rootSetupOpen by rememberSaveable { mutableStateOf(false) }
        // app-ospite-12-12 (contratto 1.177): la cartella che si sta condividendo con accesso limitato, e «Accessi condivisi».
        var shareFolder by rememberSaveable { mutableStateOf<String?>(null) }
        var sharesOpen by rememberSaveable { mutableStateOf(false) }
        val shareActs = remember { shareActions() }
        var liveRecap by remember { mutableIntStateOf(getSharedPreferences("live", MODE_PRIVATE).getInt("recap_min", it.pixelbox.cmwatch.rules.LiveDesk.RECAP_DEFAULT_MIN)) }
        var launching by rememberSaveable { mutableStateOf(false) }
        // app-preferiti-12-12 (contratto 1.176): aggiungere e togliere un preferito partono subito, con l'Annulla di 5 s che fa il contrario
        // (gemello di App.svelte); il tocco su una voce entra, riprende la sessione chiusa più recente della cartella o la lancia (Favorites.tapOf).
        val favActs = remember {
            val marks = it.pixelbox.cmwatch.mobile.ui.FavMarks()
            suspend fun favSend(op: CmdOp, path: String, group: Boolean?) = marks.follow(path, op == CmdOp.FAV_ADD, app.repo.snapshot.map { s -> s.state }) {
                val id = runCatching { app.repo.command(op, null, path, group = group) }.getOrNull()
                val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                if (r != null && !r.ok) android.widget.Toast.makeText(this@MainActivity, r.text, android.widget.Toast.LENGTH_LONG).show()
                r?.ok == true
            }
            it.pixelbox.cmwatch.mobile.ui.FavActions(
                marks = marks,
                add = { path, group, name ->
                    scope.launch { favSend(CmdOp.FAV_ADD, path, group) }
                    it.pixelbox.cmwatch.mobile.ui.Undo.later(scope, getString(R.string.fav_added, name), {}, { scope.launch { favSend(CmdOp.FAV_REMOVE, path, null) } })
                },
                remove = { path, name, group ->
                    scope.launch { favSend(CmdOp.FAV_REMOVE, path, null) }
                    it.pixelbox.cmwatch.mobile.ui.Undo.later(scope, getString(R.string.fav_removed, name), {}, { scope.launch { favSend(CmdOp.FAV_ADD, path, group) } })
                },
                tap = { t ->
                    when (t) {
                        is it.pixelbox.cmwatch.rules.Favorites.Tap.Open -> open = t.session
                        is it.pixelbox.cmwatch.rules.Favorites.Tap.Reopen -> tapResult(scope, getString(R.string.tap_reopening, t.session)) { app.repo.command(CmdOp.REOPEN, t.session, null) }
                        is it.pixelbox.cmwatch.rules.Favorites.Tap.Launch -> tapResult(scope, getString(R.string.tap_launched, t.name)) { app.repo.command(CmdOp.LAUNCH, null, t.path, null) }
                        else -> Unit
                    }
                },
                share = { p -> shareFolder = p },
                newPratica = { parent, name, first, confirm ->
                    // Contratto 1.64 (e 1.176: un gruppo preferito vale come cartella madre): un comando per tocco; riuscito, si apre la sessione nata.
                    val id = runCatching { app.repo.command(CmdOp.PROJECT_NEW, null, parent, name, confirm = confirm.takeIf { c -> c }, prompt = first.ifBlank { null }) }.getOrNull()
                    val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                    if (r?.ok == true) r.session?.let { n -> watched.touch(n); open = n }
                    r
                },
            )
        }
        LaunchedEffect(favActs) { favHolder.value = favActs }
        var nightAdding by rememberSaveable { mutableStateOf(false) }
        var queueOpen by rememberSaveable { mutableStateOf(false) }
        // La pagina di uno dei tre box in alto della home (app-box-cliccabili-29-10).
        var boxOpen by rememberSaveable { mutableStateOf<it.pixelbox.cmwatch.mobile.ui.HomeBox?>(null) }
        // Contratto 1.99: Da provare e Da decidere; gli elenchi si chiedono all'apertura e dopo ogni tocco.
        var proveOpen by rememberSaveable { mutableStateOf(false) }
        // La prova da mostrare in Verifica, da un link «prova #N» (app-prova-link-diretta-10-11); si scorda chiudendo la pagina.
        var proveFocus by rememberSaveable { mutableStateOf<String?>(null) }
        // Contratto 1.100: la prima raccolta; si apre da sola una volta, all'abbinamento.
        var primaOpen by rememberSaveable { mutableStateOf(false) }
        var primaPage by remember { mutableStateOf<it.pixelbox.cmwatch.contract.PrimaRaccoltaPage?>(null) }
        // Contratto 1.102: quello che resta fuori dal codice.
        var seguitiOpen by rememberSaveable { mutableStateOf(false) }
        var seguitiPage by remember { mutableStateOf<it.pixelbox.cmwatch.contract.SeguitiPage?>(null) }
        var seguitiFailed by remember { mutableStateOf(false) }
        // app-rendiconti-2-02-11 (contratto 1.103): la pagina dei conti, letta all'avvio se il relay ha l'op; un mese o un cliente toccati la rileggono.
        var contiPage by remember { mutableStateOf<it.pixelbox.cmwatch.contract.ContiPage?>(null) }
        var contiFailed by remember { mutableStateOf(false) }
        // Contratto 1.106 (app-da-guardare-02-11): la pagina di Da guardare (tutta, o di una sessione) e il risultato aperto.
        var watchOpen by rememberSaveable { mutableStateOf(false) }
        var watchSession by rememberSaveable { mutableStateOf<String?>(null) }
        var resultsRead by remember { mutableStateOf<it.pixelbox.cmwatch.contract.ResultsPage?>(null) }
        // app-per-te-solo-scelte-26-12: la pagina ha un tetto di byte e può lasciare fuori un non visto di giorni prima; il riassunto lo ha.
        val resultsPage = remember(resultsRead, snap.state?.results) { resultsRead?.let { p -> p.copy(groups = it.pixelbox.cmwatch.rules.Guardare.withUnseen(p.groups, snap.state?.results?.items)) } }
        var resultsFailed by remember { mutableStateOf(false) }
        var resultOpen by remember { mutableStateOf<it.pixelbox.cmwatch.contract.ResultItem?>(null) }
        var decisionsOpen by rememberSaveable { mutableStateOf(false) }
        var provePage by remember { mutableStateOf<it.pixelbox.cmwatch.contract.ProvePage?>(null) }
        var decisionsPage by remember { mutableStateOf<it.pixelbox.cmwatch.contract.DecisionsPage?>(null) }
        // Le frecce della home e della plancia (app-frecce-plancia-tablet-07-11): quello che è aperto resta quando la lista si rifà.
        val homeFolds = remember { it.pixelbox.cmwatch.mobile.ui.HomeFolds() }
        // Contratto 1.80: «Fatto» su una ferma: la richiesta si chiude sul PC (kind e ref, since per una ferma del turno).
        val attentionDone: (it.pixelbox.cmwatch.rules.AttentionQueue.Done) -> Unit = { d -> tapResult(scope, getString(R.string.tap_done)) { app.repo.command(CmdOp.ATTENTION_DONE, null, d.ref, kind = d.kind, since = d.since) } }
        // La chat dal cui banner si è aperta la coda: non è in fila, come nel conto del banner (23/10, come la web).
        var queueSkip by rememberSaveable { mutableStateOf<String?>(null) }
        // La Panoramica in un foglio dal basso sopra la scheda (Franz, 01/10 12:34): si guarda la quota e si torna.
        // «Utilizzo e limiti» (Utilizzo unito, approvato da Franz il 09/10 alle 16:17): niente più foglio dal basso. Il menu, la
        // riga della quota, l'avviso in una sessione e il Registro portano alla sezione Utilizzo della home, che si apre e si
        // illumina; sul tablet senza colonne è già a destra, nel cruscotto.
        var usageFocus by remember { mutableStateOf(0) }
        var usageSeen by remember { mutableStateOf(0) }
        // La pagina «Utilizzo e limiti» (scelta D, 30/10 20:11): nella home resta il blocco compatto.
        var usageOpen by rememberSaveable { mutableStateOf(false) }
        val goUsage: () -> Unit = { open = null; masterChat = false; usageOpen = true }
        var searchOpen by rememberSaveable { mutableStateOf(false) }
        // Da Cerca: sessione e voce su cui aprire la chat (app-cerca-pagina-03-11).
        var searchFocus by remember { mutableStateOf<Pair<String, String>?>(null) }
        var nightOpen by rememberSaveable { mutableStateOf(false) }
        // Contratto 1.82: le conversazioni chiuse aperte dalla Notte, per nome mostrato: si leggono per sid, in sola lettura.
        val sidOf = remember { androidx.compose.runtime.mutableStateMapOf<String, String>() }
        // La scheda «Ti aspetta» (contratto 1.130, app-scheda-ti-aspetta-07-11): un link `#/attesa/<id>` nel testo la apre qui dentro.
        var waitOpen by remember { mutableStateOf<String?>(null) }
        var waitItem by remember { mutableStateOf<it.pixelbox.cmwatch.contract.WaitItem?>(null) }
        var waitOthers by remember { mutableStateOf(emptyList<it.pixelbox.cmwatch.contract.WaitItem>()) }
        var waitGone by remember { mutableStateOf(false) }
        var waitFailed by remember { mutableStateOf(false) }
        // app-attesa-caricamento-17-11: oltre 10 s senza risposta il PC è lento; Riprova rilegge.
        var waitSlow by remember { mutableStateOf(false) }
        var waitTry by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        // I Monitoraggi (app-monitoraggi-09-11, contratto 1.132): le schede dall'op `monitors`, rilette quando `/state.monitors` dice
        // che c'è un valore nuovo; senza monitoraggi la sezione non c'è. La scheda aperta, per id: dalla home, da un link
        // `#/monitor/<id>` o da un suggerimento; una scheda che l'elenco non ha ancora si legge da sola.
        var monitorOpen by remember { mutableStateOf<String?>(null) }
        // La scheda di una prova (app-prova-link-10-11, contratto 1.134): aperta da «prova #N» nel testo o da `#/prova/<n>`; la lettura
        // riprova finché il PC risponde (PatientRead), un rifiuto o un relay di prima si dicono nella scheda.
        var provaOpen by remember { mutableStateOf<Long?>(null) }
        var provaRead by remember { mutableStateOf<it.pixelbox.cmwatch.rules.ProvaLinks.Read?>(null) }
        var monitorsNow by remember { mutableStateOf<List<it.pixelbox.cmwatch.contract.MonitorCard>?>(null) }
        var monitorOne by remember { mutableStateOf<it.pixelbox.cmwatch.contract.MonitorCard?>(null) }
        val linkHandler = androidx.compose.ui.platform.LocalUriHandler.current
        androidx.compose.runtime.SideEffect { (linkHandler as? DownloadLinks)?.let { d -> d.onWait = { w -> waitOpen = w }; d.onMonitor = { m -> monitorOpen = m }; d.onProva = { n -> provaOpen = n } } }
        LaunchedEffect(waitOpen, waitTry) {
            val w = waitOpen ?: return@LaunchedEffect
            waitItem = null; waitGone = false; waitFailed = false; waitSlow = false
            val slowJob = launch { kotlinx.coroutines.delay(it.pixelbox.cmwatch.rules.TiAspetta.SLOW_MS); waitSlow = true }
            suspend fun ask(op: CmdOp, arg: String?): it.pixelbox.cmwatch.contract.CmdResult? {
                // Contratto 1.137: `attesa` con `archive` dà la scheda anche dopo la risposta, con com'è finita.
                val id = runCatching { app.repo.command(op, null, arg, archive = if (op == CmdOp.ATTESA) true else null) }.getOrNull() ?: return null
                val r = kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
                app.repo.forget(id)
                return r
            }
            val one = ask(CmdOp.ATTESA, w)
            slowJob.cancel(); waitSlow = false
            when {
                one == null -> waitFailed = true
                // app-domanda-chiusa-25-11: «non aspetta più» è «Già risolta»; un errore vero resta «Non riesco a leggerla».
                !one.ok -> if (it.pixelbox.cmwatch.rules.WaitGone.gone(one.text)) waitGone = true else waitFailed = true
                else -> runCatching { ContractJson.decodeWait(one.text) }.onSuccess { x -> waitItem = x }.onFailure { waitFailed = true }
            }
            ask(CmdOp.ATTESE, null)?.takeIf { r -> r.ok }?.let { r -> runCatching { ContractJson.decodeWaits(r.text) }.onSuccess { p -> waitOthers = p.items } }
        }
        val openWids = (snap.state?.approvals.orEmpty().mapNotNull { a -> a.wid } + snap.state?.attention.orEmpty().mapNotNull { a -> a.wid }).sorted().joinToString(",")
        // app-carte-stato-vivo-20-11: anche quando cambia `attese.rev` (una risposta data altrove), non solo le richieste nello stato.
        LaunchedEffect(openWids, snap.state?.attese?.rev) { waitRefresh { w -> (w.state ?: "open") == "open" } }
        // «Per te» in cima alla chat di una sessione (app-formato-unico-12-11): le richieste aperte si leggono con `attese` quando
        // cambiano nello stato e dopo una risposta partita da una voce; `perTeSent` sono le voci a cui è già partita la risposta.
        val perTeSent = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
        // app-va-dopo-animazione-28-11 (Franz 28/11 20:05): le voci toccate restano nella lista finché la spunta non è finita, anche se le
        // attese si rileggono prima (Attese.withLeaving); id → fino a quando (ms).
        val waitLeaving = remember { java.util.concurrent.ConcurrentHashMap<String, Long>() }
        val readWaits: suspend () -> Unit = {
            val id = runCatching { app.repo.command(CmdOp.ATTESE, null, null) }.getOrNull()
            val r = id?.let { x -> kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(x) }[x] } }
            id?.let { x -> app.repo.forget(x) }
            r?.takeIf { x -> x.ok }?.let { x -> runCatching { ContractJson.decodeWaits(x.text) }.onSuccess { p -> waitOthers = it.pixelbox.cmwatch.rules.Attese.withLeaving(waitOthers, p.items, waitLeaving, System.currentTimeMillis()) } }
        }
        val attese = snap.state?.ops?.contains("attese") == true
        // app-riall-1-dati-16-11 (contratto 1.151): la lista si rilegge anche quando `state.attese.rev` cambia, e le voci chiuse altrove
        // escono subito da ogni vista. Con un relay senza `state.attese` tutto resta come prima.
        LaunchedEffect(openWids, attese, snap.state?.attese?.rev) { if (attese) readWaits() }
        val closedNow = snap.state?.let { st0 -> it.pixelbox.cmwatch.rules.Attese.closedIds(st0) }.orEmpty()
        // app-va-dopo-animazione-28-11: una voce chiusa dal PC mentre la sua spunta si disegna esce a spunta finita (il suo tocco la
        // nasconde allo scadere di LEAVE_MS), non appena arriva lo stato.
        LaunchedEffect(closedNow) { val now = System.currentTimeMillis(); closedNow.forEach { id -> if ((waitLeaving[id] ?: 0L) <= now) perTeSent[id] = true } }
        val unified = snap.state?.attese != null
        val uItems = if (unified) it.pixelbox.cmwatch.rules.Attese.visible(waitOthers, perTeSent.keys) else null
        // app-carte-stato-vivo-20-11: le carte delle prove nella chat leggono le aperte da qui; quelle che mostrano ancora da fare una prova
        // che non è più aperta si rileggono, e l'esito letto decide come appaiono.
        val openProveNow = if (unified) it.pixelbox.cmwatch.rules.CardLive.openProve(waitOthers) else null
        LaunchedEffect(openProveNow) {
            openProveNow?.let { o -> provaSeenOpen += o }
            provaClosedSet = it.pixelbox.cmwatch.rules.CardLive.closedProve(provaSeenOpen.toSet(), openProveNow)
            val cached = provaCache.mapValues { (_, r) -> (r as? it.pixelbox.cmwatch.rules.ProvaLinks.Read.Found)?.prova }
            it.pixelbox.cmwatch.rules.CardLive.stale(cached, provaClosedSet).forEach { n -> provaRead(n) }
        }
        // La risposta da una voce, uguale in ogni vista: esce subito da tutte; se il PC rifiuta, torna.
        val answerWait: (it.pixelbox.cmwatch.contract.WaitItem, Int) -> Unit = { w, i ->
            w.actions?.getOrNull(i)?.let { a ->
                it.pixelbox.cmwatch.mobile.ui.Gesture.mark()
                // app-tieni-premuto-28-11: dopo un ok o un Va a un tocco la voce esce a spunta disegnata (LEAVE_MS), non subito; se il PC ha
                // già detto di no, non esce.
                var settled = false
                val tap = it.pixelbox.cmwatch.rules.TieniPremuto.placeOf(w, i)?.let { p -> it.pixelbox.cmwatch.rules.TieniPremuto.modeOf(p) == it.pixelbox.cmwatch.rules.TieniPremuto.Mode.TAP } == true
                val t0 = System.currentTimeMillis()
                if (tap) waitLeaving[w.id] = t0 + it.pixelbox.cmwatch.rules.TieniPremuto.LEAVE_MS
                if (tap) scope.launch { kotlinx.coroutines.delay(it.pixelbox.cmwatch.rules.TieniPremuto.LEAVE_MS); if (!settled) perTeSent[w.id] = true } else perTeSent[w.id] = true
                scope.launch {
                    val sentId = runCatching { app.repo.commandOf(a, null) }.getOrNull()
                    val x = sentId?.let { id -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] } }
                    // Chiusa intanto (risposta altrove, sostituita): resta fuori, non torna.
                    // app-va-dopo-animazione-28-11: la rilettura a spunta finita, non a metà animazione.
                    if (x?.ok == true || it.pixelbox.cmwatch.rules.WaitGone.gone(x?.text)) {
                        if (tap) kotlinx.coroutines.delay((t0 + it.pixelbox.cmwatch.rules.TieniPremuto.LEAVE_MS - System.currentTimeMillis()).coerceAtLeast(0L))
                        readWaits()
                    } else { settled = true; waitLeaving.remove(w.id); perTeSent.remove(w.id) }
                }
            }
        }
        val monitorsSum = snap.state?.monitors
        val monitorsOp = snap.state?.ops?.contains("monitors") == true
        // La lettura delle schede riprova finché arrivano e usa anche una risposta arrivata tardi (PatientRead, app-monitoraggi-attesa-10-11).
        suspend fun readMonitors(arg: String?): String? = it.pixelbox.cmwatch.rules.PatientRead.read(
            send = { app.repo.command(CmdOp.MONITORS, null, arg) }, results = app.repo.resultsById, forget = { x -> app.repo.forget(x) }, giveUpOnRefusal = arg != null,
        )
        LaunchedEffect(monitorsSum?.at, monitorsSum?.n, monitorsOp) {
            if (!monitorsOp || (monitorsSum?.n ?: 0) == 0) { monitorsNow = null; return@LaunchedEffect }
            readMonitors(null)?.let { x -> runCatching { ContractJson.decodeMonitors(x) }.onSuccess { p -> monitorsNow = p.items } }
        }
        LaunchedEffect(monitorOpen) {
            val m = monitorOpen ?: return@LaunchedEffect
            if (monitorsNow?.any { x -> x.id == m } == true || !monitorsOp) return@LaunchedEffect
            readMonitors(m)?.let { x -> runCatching { ContractJson.decodeMonitor(x) }.onSuccess { c -> monitorOne = c } }
        }
        LaunchedEffect(provaOpen) {
            provaRead = null
            val n = provaOpen ?: return@LaunchedEffect
            val r = it.pixelbox.cmwatch.rules.PatientRead.result(
                send = { app.repo.command(CmdOp.PROVE, null, n.toString()) }, results = app.repo.resultsById, forget = { x -> app.repo.forget(x) }, giveUpOnRefusal = true,
            )
            if (r != null && provaOpen == n) provaRead = it.pixelbox.cmwatch.rules.ProvaLinks.read(r.ok, r.text)
        }
        // Una prova da fare che Verifica elenca si apre lì, sulla sua scheda, senza la pagina di mezzo (app-prova-link-diretta-10-11, Franz
        // 10/11 22:57); vale anche quando l'elenco arriva dopo il link. Le prove chiuse restano sulla pagina di dettaglio.
        LaunchedEffect(provaOpen, provePage) {
            val n = provaOpen ?: return@LaunchedEffect
            if (!it.pixelbox.cmwatch.rules.ProvaLinks.inVerify(n, provePage)) return@LaunchedEffect
            proveFocus = n.toString(); proveOpen = true; provaOpen = null
        }
        // «Aggiorna adesso» (app-monitoraggi-aggiorna-10-11, contratto 1.133): il comando con l'id; la risposta è la scheda che gira e prende
        // il posto della vecchia, poi la si rilegge ogni POLL_S secondi finché gira, al più fino a `timeout_s`. Un rifiuto resta in una riga.
        val monitorAsked = remember { androidx.compose.runtime.mutableStateListOf<String>() }
        val monitorFailed = remember { androidx.compose.runtime.mutableStateMapOf<String, String>() }
        fun putMonitor(c: it.pixelbox.cmwatch.contract.MonitorCard) {
            monitorsNow = monitorsNow?.map { x -> if (x.id == c.id) c else x }
            if (monitorOne?.id == c.id) monitorOne = c
        }
        suspend fun askMonitor(op: CmdOp, mid: String): it.pixelbox.cmwatch.contract.CmdResult? {
            val id = runCatching { app.repo.command(op, null, mid) }.getOrNull() ?: return null
            val r = kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { x -> x.containsKey(id) }[id] }
            app.repo.forget(id)
            return r
        }
        val refreshMonitor: (String) -> Unit = { mid ->
            if (mid !in monitorAsked) {
                monitorAsked += mid; monitorFailed.remove(mid)
                scope.launch {
                    try {
                        val r = askMonitor(CmdOp.MONITOR_REFRESH, mid)
                        if (r == null || !r.ok) monitorFailed[mid] = r?.text?.takeIf { t -> t.isNotBlank() } ?: getString(R.string.monitor_refresh_failed)
                        else {
                            var card = runCatching { ContractJson.decodeMonitor(r.text) }.getOrNull()
                            card?.let(::putMonitor)
                            monitorAsked.remove(mid)
                            val until = card?.let { c -> it.pixelbox.cmwatch.rules.Monitors.pollUntil(c, System.currentTimeMillis() / 1000) } ?: 0L
                            while (card?.refresh?.state == "running" && System.currentTimeMillis() / 1000 < until) {
                                delay(it.pixelbox.cmwatch.rules.Monitors.POLL_S * 1000)
                                card = askMonitor(CmdOp.MONITORS, mid)?.takeIf { x -> x.ok }?.let { x -> runCatching { ContractJson.decodeMonitor(x.text) }.getOrNull() } ?: card
                                card?.let(::putMonitor)
                            }
                        }
                    } finally { monitorAsked.remove(mid) }
                }
            }
        }
        fun transcriptSid(name: String): String? = sidOf[name]?.takeIf { app.repo.snapshot.value.state?.sessions?.none { s -> s.name == name && s.state != SessionState.GONE } != false }
        // «Parlane con la master» (piano del 09/10): il testo da mettere nel campo della master, poi la sua chat aperta.
        var talkDraft by rememberSaveable { mutableStateOf<String?>(null) }
        // Il tocco sul testo del mini-controller riporta alla sessione da cui legge; la master si apre nella home.
        val readingBar: (@Composable () -> Unit)? = readingNow?.let { text ->
            {
                val src = readingSource
                val live = src != null && snap.state?.sessions?.any { x -> x.name == src && x.state != it.pixelbox.cmwatch.contract.SessionState.GONE } == true
                val rate by speech.rate.collectAsStateWithLifecycle()
                val voices by speech.voices.collectAsStateWithLifecycle()
                val voice by speech.voice.collectAsStateWithLifecycle()
                val paused by speech.paused.collectAsStateWithLifecycle()
                ReadingPill(
                    src, text,
                    paused = paused, onPause = speech::pause, onResume = speech::resume,
                    rate = rate, onRate = speech::setRateNow, onRateLive = speech::setRateAtNextSentence,
                    voice = voice, onVoice = if (voices.isEmpty()) null else ({ speech.setVoiceNow(it.pixelbox.cmwatch.rules.VoiceRules.next(voices, voice)) }),
                    onOpen = if (!live) null else ({
                        settingsOpen = false; searchOpen = false; queueOpen = false; boxOpen = null; tab = StartRoute.Tab.OVERVIEW
                        if (src == it.pixelbox.cmwatch.rules.ContextActions.MASTER) { open = null; masterChat = true } else open = src
                    }),
                    onStop = { speech.stop() },
                    // Voce 8 del terzo giro: lo scrubber dei paragrafi, gli stessi che la chat mostra durante la lettura.
                    blocks = androidx.compose.runtime.remember(text) { speech.blocksOf(text).size },
                    block = speech.block.collectAsStateWithLifecycle().value,
                    onSeek = { i -> speech.speakBlocks(text, i, src) },
                )
            }
        }
        // Con la modalità live accesa e nessuna lettura in corso, al posto del controller della lettura il pannello della
        // live (Franz, 08/10 20:03).
        val liveOn by it.pixelbox.cmwatch.mobile.live.LiveService.running.collectAsStateWithLifecycle()
        val liveBar: (@Composable () -> Unit)? = if (!liveOn) null else ({
            val p by it.pixelbox.cmwatch.mobile.live.LiveService.panel.collectAsStateWithLifecycle()
            val ctx = this@MainActivity
            it.pixelbox.cmwatch.mobile.ui.LivePill(
                p.last, p.speaking, p.paused, p.noHeadset, p.onlyBlocking,
                onPause = { it.pixelbox.cmwatch.mobile.live.LiveService.pause(ctx) },
                onFilter = { it.pixelbox.cmwatch.mobile.live.LiveService.onlyBlocking(ctx) },
                onRecap = { it.pixelbox.cmwatch.mobile.live.LiveService.recap(ctx) },
                rows = snap.state?.let { st -> it.pixelbox.cmwatch.rules.LivePanel.rows(st, System.currentTimeMillis() / 1000) }.orEmpty(),
                onActions = { it.pixelbox.cmwatch.mobile.live.LiveService.tap(ctx, it.pixelbox.cmwatch.rules.LiveTap.Action.ACTIONS) },
                onRepeat = { it.pixelbox.cmwatch.mobile.live.LiveService.tap(ctx, it.pixelbox.cmwatch.rules.LiveTap.Action.REPEAT) },
                onSkip = { it.pixelbox.cmwatch.mobile.live.LiveService.tap(ctx, it.pixelbox.cmwatch.rules.LiveTap.Action.SKIP) },
                onStatus = { n -> it.pixelbox.cmwatch.mobile.live.LiveService.tap(ctx, it.pixelbox.cmwatch.rules.LiveTap.Action.SAY, "com'e messa $n") },
                onStop = { it.pixelbox.cmwatch.mobile.live.LiveService.toggle(ctx) },
                // La domanda o i Prossimi nella pillola (Franz, 10/10 08:37): il tocco risponde come dal watch.
                card = p.card,
                onOption = { i ->
                    val kind = if (p.card?.kind == it.pixelbox.cmwatch.rules.LiveCard.Kind.QUESTION) it.pixelbox.cmwatch.rules.LiveTap.Action.OPTION else it.pixelbox.cmwatch.rules.LiveTap.Action.STEP
                    it.pixelbox.cmwatch.mobile.live.LiveService.tap(ctx, kind, index = i)
                },
            )
        })
        // Nel terminale no, come prima: lì il fondo è del testo dal vivo.
        androidx.compose.runtime.SideEffect { readingOverlay.bar = if (terminal == null) readingBar ?: liveBar else null; readingOverlay.source = readingSource }
        // Gli avvisi delle altre sessioni già visti o chiusi (`Elsewhere`): un turno finito si dice una volta sola.
        val elsewhereSeen = remember { mutableStateListOf<String>() }
        LaunchedEffect(sessionAsked) {
            val n = sessionAsked ?: return@LaunchedEffect
            settingsOpen = false; usageOpen = false; terminal = null; queueOpen = false; boxOpen = null; searchOpen = false
            if (n.isEmpty()) { open = null; tab = StartRoute.Tab.OVERVIEW } else { open = n }
            sessionAsked = null
        }
        LaunchedEffect(queueAsked) { if (queueAsked) { queueSkip = null; queueOpen = true; boxOpen = null; searchOpen = false; settingsOpen = false; terminal = null; queueAsked = false } }
        var now by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
        val updateUi by app.updater.ui.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() / 1000 } }
        val state = snap.state
        val faviconsWanted = it.pixelbox.cmwatch.rules.Favicons.wanted(state)
        LaunchedEffect(faviconsWanted) { faviconsWanted.forEach(::faviconLoad) }
        // Franz 23/10 21:24: dopo Approva la voce sparisce subito; torna solo se il registro rifiuta (Approvals).
        val okPending = remember { mutableStateListOf<String>() }
        val stateShown = state?.let { st -> if (okPending.isEmpty()) st else it.pixelbox.cmwatch.rules.Approvals.withoutApproved(st, okPending.toSet()) }
        LaunchedEffect(state) { state?.let { st -> val s = it.pixelbox.cmwatch.rules.Approvals.settled(st, okPending.toSet()); if (s.isNotEmpty()) okPending.removeAll(s) } }

        // I KPI 6, 11 e 18 della home (compito app-kpi-medie-25-10): la cronologia di oggi di tutte le sessioni, una lettura
        // passiva ogni 5 minuti con l'app in primo piano, solo se il relay ha l'op. Sta prima delle pagine: la usa anche «Esiti di oggi».
        var kpiPage by remember { mutableStateOf<it.pixelbox.cmwatch.contract.TimelinePage?>(null) }
        var kpiData by remember { mutableStateOf<it.pixelbox.cmwatch.contract.KpiData?>(null) }
        val kpiOk = demo || state?.ops?.contains("timeline") == true
        LaunchedEffect(kpiOk) {
            if (!kpiOk) return@LaunchedEffect
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    val since = it.pixelbox.cmwatch.rules.Kpi.since(System.currentTimeMillis() / 1000, java.time.ZoneId.systemDefault())
                    val id = runCatching { app.repo.command(CmdOp.TIMELINE, null, since.toString()) }.getOrNull()
                    if (id != null) {
                        val r = kotlinx.coroutines.withTimeoutOrNull(PhoneTerminal.LOST_MS) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
                        if (r?.ok == true) runCatching { ContractJson.decodeTimeline(r.text) }.onSuccess { page -> kpiPage = page }
                        app.repo.forget(id)
                    }
                    delay(300_000)
                }
            }
        }
        // Effetto B (app-audit-grafica-animazioni-04-11): Indietro predittivo, la pagina rimpicciolisce sotto il dito e rientra nella voce.
        it.pixelbox.cmwatch.mobile.ui.PageBackHandler(enabled = settingsOpen || terminal != null || queueOpen || searchOpen || nightOpen || boxOpen != null || usageOpen) {
            when {
                usageOpen -> usageOpen = false
                nightOpen -> nightOpen = false
                searchOpen -> searchOpen = false
                settingsOpen -> settingsOpen = false
                terminal != null -> { terminal = null; screenId = null }
                boxOpen != null -> boxOpen = null
                else -> queueOpen = false
            }
        }
        // Il gesto indietro dalla scheda mostra la regia mentre lo si trascina: la scheda si restringe verso la card.
        // Il volo card ↔ sessione segue la sessione aperta solo quando cambia per un tocco, un menu o Indietro, non per lo
        // scorrimento (dal vivo 03/10 20:00: scorrendo dalla home alla prima sessione il cambio di contenuto rifaceva la
        // pagina appena vista, con un lampo). `swipeSet`: l'ultimo cambio di `open` viene dallo scorrimento.
        var flyTarget by rememberSaveable { mutableStateOf(open) }
        var swipeSet by remember { mutableStateOf(false) }
        val seek = remember { SeekableTransitionState(flyTarget) }
        // La sessione che il dito sta aprendo dalla home: la sua conversazione si legge dall'inizio del gesto, come per il tocco
        // (app-scorrimento-prima-sessione-09-11). Prima la chat diventava quella della sessione solo al rilascio, con la pagina
        // già grande, e per un fotogramma si vedeva il suo inizio («Carica i messaggi precedenti») prima dell'ultimo messaggio.
        var pullFirst by remember { mutableStateOf<String?>(null) }
        val systemBack = remember { mutableStateOf(false) }
        val flyStale = remember { androidx.compose.runtime.mutableIntStateOf(0) }
        // Transizione C (Franz, 09/10 20:15): fra home e sessione il volo, nei due versi; fra sessioni lo scorrimento. La card
        // vola solo se è sullo schermo; aperta da menu, avviso o ricerca la sessione entra di lato ed esce dallo stesso lato.
        val cardsOnScreen = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
        var flyByCard by remember { mutableStateOf(true) }
        LaunchedEffect(open) {
            it.pixelbox.cmwatch.mobile.ui.flyLog("open $open volo $flyTarget swipeSet $swipeSet card $flyByCard")
            if (!swipeSet) {
                if (open != null && flyTarget == null) flyByCard = cardsOnScreen.containsKey(open)
                flyTarget = open; return@LaunchedEffect
            }
            swipeSet = false
            // Lo scorrimento non vola, ma il volo deve sapere dove si è arrivati (Franz, 09/10 17:23: «alcune hanno un movimento,
            // altre aprono di colpo»). Dopo un volo e uno scorrimento il bersaglio restava la sessione di prima: tornati alla home
            // scorrendo, il tocco su una card non volava più, il pager saltava alla pagina (scivolando o di colpo). Da una
            // sessione aperta col volo, lo scorrimento sposta il bersaglio senza animazione; dalla home resta com'era (03/10 20:00).
            if (flyTarget != null && open != flyTarget) { flyTarget = open; seek.snapTo(open) }
        }
        // Sempre fino in fondo: dopo un gesto completato seekTo ha già messo il bersaglio a null (revisione 29/09).
        // Senza spec la durata è quella della transizione quando parte, ancora 0 perché il volo registra i bordi al layout:
        // il tocco su una card apriva la sessione in un fotogramma (registrazione dal vivo del 03/10 20:57). Con lo spec la
        // frazione avanza da sola. Anche al rilascio del dito, che verso la sessione o verso la home ha portato il volo a metà, lo
        // spec è quello del tocco sul tempo che manca (app-scorrimento-prima-sessione-09-11, Franz 09/11 18:34: «il lampo è sia in
        // apertura che in chiusura nell'esatto momento del rilascio»): senza spec il volo prendeva la durata della transizione
        // in quell'istante, con tutto quello che `open` ricompone, e poteva finire in un fotogramma.
        LaunchedEffect(flyTarget) { seek.land(flyTarget) }
        PredictiveBackHandler(enabled = open != null && flyTarget != null && !settingsOpen && terminal == null) { progress ->
            systemBack.value = true
            try {
                progress.collect { seek.seekTo(it.progress, targetState = null) }
                open = null
            } catch (e: CancellationException) {
                withContext(NonCancellable) { seek.land(flyTarget) }
            } finally {
                systemBack.value = false
            }
        }
        // Arrivati a una sessione scorrendo dalla home non c'è un volo da ripercorrere: Indietro riporta la pagina alla home.
        BackHandler(enabled = open != null && flyTarget == null && !settingsOpen && terminal == null) { open = null }
        // La guardia unica (Franz 31/10 22:15, home e sessione ferme a metà): nessun dito, nessun gesto indietro di sistema e una
        // frazione ferma a metà = la transizione non ha più padrone; va a destinazione, qualunque sia il percorso che l'ha lasciata.
        val flyGuardTarget by rememberUpdatedState(flyTarget)
        LaunchedEffect(seek) {
            androidx.compose.runtime.snapshotFlow { Triple(seek.fraction, fingerDown.value, systemBack.value) }.collectLatest { (f, finger, back) ->
                if (f <= 0f || f >= 1f || finger || back) return@collectLatest
                kotlinx.coroutines.delay(400)
                flyStale.intValue++
                scope.launch { seek.land(flyGuardTarget) }
            }
        }
        val flight = rememberTransition(seek, label = "fly")
        // Il tablet (Franz, 04/10 16:36): da 840 dp una vista sola, la home del telefono di lato e da una a quattro colonne di
        // sessioni. Colonne, larghezze in dodicesimi, lato della home e dettagli a destra stanno nelle preferenze, così
        // restano quando la finestra cambia larghezza.
        val widthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val wide = it.pixelbox.cmwatch.rules.Tablet.wide(widthDp)
        val tabletPrefs = remember { getSharedPreferences("ui", MODE_PRIVATE) }
        // app-posizioni-sistema-27-11 gruppo 4: la misura del foglio della master; l'ultima si ricorda, una preferenza sola, dal gruppo 6 anche
        // sul tablet.
        val sheetStop = if (!masterChat) MasterSheet.Stop.ROW else if (masterFull) MasterSheet.Stop.FULL else MasterSheet.Stop.HALF
        val setSheet: (MasterSheet.Stop) -> Unit = { s -> masterChat = s != MasterSheet.Stop.ROW; if (s != MasterSheet.Stop.ROW) masterFull = s == MasterSheet.Stop.FULL }
        LaunchedEffect(sheetStop) { tabletPrefs.edit().putString(MasterSheet.PREF, sheetStop.id).apply() }
        // I box sopra il campo aperti o chiusi (Franz, 04/10 20:21): Prossimi aperto e Ricorrenti chiuso finché non li tocca.
        val promptBoxes = remember {
            it.pixelbox.cmwatch.mobile.ui.PromptBoxes(
                tabletPrefs.getBoolean(it.pixelbox.cmwatch.mobile.ui.PromptBoxes.STEPS, false),
                tabletPrefs.getBoolean(it.pixelbox.cmwatch.mobile.ui.PromptBoxes.RECURRING, false),
            ) { k, v -> tabletPrefs.edit().putBoolean(k, v).apply() }
        }
        // I riquadri della sessione aperti o chiusi, per sessione (app-riquadri-chiusi-16-11): chiusi finché non li si apre, tranne
        // «Per te» con una voce che aspetta; ricordati in un file loro.
        val boxPrefs = remember { getSharedPreferences("riquadri", MODE_PRIVATE) }
        val sessionBoxes = remember {
            it.pixelbox.cmwatch.mobile.ui.SessionBoxes(
                boxPrefs.all.mapNotNull { (k, v) -> it.pixelbox.cmwatch.rules.Riquadri.decode(v as? String)?.let { st -> k to st } }.toMap(),
            ) { k, st -> boxPrefs.edit().putString(k, it.pixelbox.cmwatch.rules.Riquadri.encode(st)).apply() }
        }
        var pinned by remember { mutableStateOf(it.pixelbox.cmwatch.rules.Tablet.columnsFromPref(tabletPrefs.getString("tablet_columns", null))) }
        // Le colonne viste l'ultima volta, lette subito: prima del primo stato lo scheletro ha già la loro forma (app-avvio-senza-salto-04-11).
        val seenCols = remember { it.pixelbox.cmwatch.rules.Tablet.columnsFromPref(tabletPrefs.getString("tablet_columns_seen", null)).orEmpty() }
        var sharesRaw by remember { mutableStateOf(tabletPrefs.getString("tablet_shares", null)) }
        var homeRight by remember { mutableStateOf(tabletPrefs.getBoolean("tablet_home_right", false)) }
        var tabletDetails by remember { mutableStateOf(tabletPrefs.getBoolean("tablet_details", false)) }
        // Le pagine che prendevano lo schermo di colpo entrano da destra (Franz, 10/10 15:59); tornando da una di loro la home
        // rientra da sinistra. `cameBack` vale solo al primo disegno della home dopo la pagina, quando `PageIn` decide.
        val pageOpen = usageOpen || settingsOpen || terminal != null || nightOpen || searchOpen || (queueOpen && state != null) || (boxOpen != null && state != null)
        val pageWas = remember { booleanArrayOf(false) }
        val cameBack = pageWas[0] && !pageOpen
        pageWas[0] = pageOpen
        // app-root-approva-07-12 (mockup docs/mockup/2026-12-07-root approvato l'08/12 alle 07:06): il foglio «Comando di root», sopra
        // ogni pagina. Si apre da solo per ogni richiesta nuova in attesa (nella demo no: la sua resta nella riga); chiuso senza decidere
        // resta la riga in fondo che lo riapre; dopo la firma segue la stessa scheda fino all'esito.
        val rootChiedere = it.pixelbox.cmwatch.rules.RootCard.daChiedere(state?.root, now)
        var rootAperta by rememberSaveable { mutableStateOf<String?>(null) }
        val rootViste = remember { mutableSetOf<String>() }
        // app-root-dispositivo-28-12: il foglio si apre da solo solo dove si può approvare; la chiave si rilegge dopo la registrazione.
        val rootDove = remember(state?.rootDevice, rootChiedere.isNotEmpty(), rootSetupOpen, demo) { app.rootDove(state, demo) }
        LaunchedEffect(rootChiedere.map { x -> x.id }, rootDove) {
            if (!demo && rootDove == it.pixelbox.cmwatch.rules.RootCard.Dove.Qui && rootAperta == null) rootChiedere.firstOrNull { x -> x.id !in rootViste }?.let { x -> rootViste += x.id; rootAperta = x.id }
        }
        // app-root-notifica-09-12: dalla notifica, il foglio di quella richiesta appena lo stato la porta; non più in attesa, niente foglio.
        LaunchedEffect(rootAsked, state?.root) {
            val id = rootAsked ?: return@LaunchedEffect
            val r = state?.root?.firstOrNull { x -> x.id == id } ?: return@LaunchedEffect
            if (r.id in rootChiedere.map { x -> x.id }) { rootViste += r.id; rootAperta = r.id }
            rootAsked = null
        }
        val rootScheda = rootAperta?.let { id -> state?.root?.firstOrNull { x -> x.id == id } }
        LaunchedEffect(rootAperta, rootScheda == null, state == null) { if (rootAperta != null && state != null && rootScheda == null) rootAperta = null }
        var rootFase by remember { mutableStateOf(it.pixelbox.cmwatch.mobile.ui.RootFase.CHIEDI) }
        var rootErrore by remember { mutableStateOf<String?>(null) }
        var rootLetto by remember { mutableStateOf(false) }
        LaunchedEffect(rootAperta) { rootFase = it.pixelbox.cmwatch.mobile.ui.RootFase.CHIEDI; rootErrore = null; rootLetto = false }
        rootScheda?.let { rq ->
            androidx.compose.material3.ModalBottomSheet(
                onDismissRequest = { rootAperta = null }, containerColor = it.pixelbox.cmwatch.mobile.ui.V3.S1,
                sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
            ) {
                it.pixelbox.cmwatch.mobile.ui.RootSheetBody(rq, now, rootFase, rootErrore, rootLetto, { v -> rootLetto = v },
                    onApprova = {
                        scope.launch {
                            val ctx = this@MainActivity
                            val fail = { t: String -> rootErrore = t; rootFase = it.pixelbox.cmwatch.mobile.ui.RootFase.CHIEDI }
                            rootErrore = null; rootFase = it.pixelbox.cmwatch.mobile.ui.RootFase.FIRMO
                            // Il valore firmato si ricalcola dall'argv che il foglio mostra, mai da un campo del relay.
                            val firma = if (demo) it.pixelbox.cmwatch.crypto.RootFirma.firmaKeystore(ByteArray(91), ByteArray(70)) else {
                                val a = it.pixelbox.cmwatch.mobile.root.RootKey.attiva(ctx) ?: return@launch fail(getString(R.string.root_why_nessuna_chiave))
                                val d = runCatching { it.pixelbox.cmwatch.crypto.RootFirma.valoreD(rq.id, rq.sfida, rq.comando) }.getOrElse { e -> return@launch fail(e.message ?: getString(R.string.root_why_no_answer)) }
                                when (val f = it.pixelbox.cmwatch.mobile.root.RootKey.firma(ctx, a.alias, d, getString(R.string.root_prompt_title), rq.comandoTesto, getString(R.string.root_prompt_cancel))) {
                                    is it.pixelbox.cmwatch.mobile.root.RootKey.Esito.Firmato -> it.pixelbox.cmwatch.crypto.RootFirma.firmaKeystore(f.spki, f.der)
                                    it.pixelbox.cmwatch.mobile.root.RootKey.Esito.Annullato -> return@launch fail(getString(R.string.root_why_annullato))
                                    it.pixelbox.cmwatch.mobile.root.RootKey.Esito.ChiaveAnnullata -> return@launch fail(getString(R.string.root_why_chiave_annullata))
                                    it.pixelbox.cmwatch.mobile.root.RootKey.Esito.NessunaChiave -> return@launch fail(getString(R.string.root_why_nessuna_chiave))
                                    is it.pixelbox.cmwatch.mobile.root.RootKey.Esito.Errore -> return@launch fail(f.testo)
                                }
                            }
                            rootFase = it.pixelbox.cmwatch.mobile.ui.RootFase.MANDATA
                            val res = app.repo.root(CmdOp.ROOT_APPROVA, rq.id, firma = firma)
                            if (res == null || !res.ok) fail(it.pixelbox.cmwatch.mobile.ui.rootWhy(ctx, res?.codice, res?.text))
                        }
                    },
                    onRifiuta = {
                        val id = rq.id
                        rootAperta = null
                        scope.launch {
                            val res = app.repo.root(CmdOp.ROOT_RIFIUTA, id)
                            if (res == null || !res.ok) android.widget.Toast.makeText(this@MainActivity, it.pixelbox.cmwatch.mobile.ui.rootWhy(this@MainActivity, res?.codice, res?.text), android.widget.Toast.LENGTH_LONG).show()
                        }
                    },
                    onClose = { rootAperta = null },
                    dove = rootDove, onRegistra = { rootAperta = null; settingsOpen = true; rootSetupOpen = true },
                )
            }
        }
        if (rootScheda == null && rootChiedere.isNotEmpty() && !rootSetupOpen) {
            val lift = with(androidx.compose.ui.platform.LocalDensity.current) { (androidx.compose.foundation.layout.WindowInsets.navigationBars.getBottom(this) + 16.dp.roundToPx()) }
            androidx.compose.ui.window.Popup(alignment = androidx.compose.ui.Alignment.BottomCenter, offset = androidx.compose.ui.unit.IntOffset(0, -lift)) {
                it.pixelbox.cmwatch.mobile.ui.RootBottom(rootChiedere, rootDove, now, { id -> rootAperta = id }, { settingsOpen = true; rootSetupOpen = true })
            }
        }
        if (settingsOpen) {
            val r = PairingRecord.fromJson(pairingJson)
            val version = remember { packageManager.getPackageInfo(packageName, 0).versionName.orEmpty() }
            // Per lo schema dei dispositivi (mockup A): l'orologio raggiungibile adesso lo dice il Data Layer, le notifiche il sistema.
            var watchNear by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(r?.watchName) {
                watchNear = if (r?.watchName == null) null else it.pixelbox.cmwatch.mobile.pair.WearWatchLink(this@MainActivity).anyConnected() != null
            }
            val notificationsOn = remember { getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled() }
            // Contratto 1.31 (Franz, 04/10 13:47: «pairing dal telefono senza PC»): l'invito per un dispositivo in più lo apre
            // il relay e vale 5 minuti; qui il QR da inquadrare col dispositivo nuovo. Chiuso il foglio, la risposta tardiva si ignora.
            var addDevice by remember { mutableStateOf<AddDeviceUi?>(null) }
            val askInvite: () -> Unit = {
                addDevice = AddDeviceUi.Asking
                scope.launch {
                    val id = runCatching { app.repo.command(CmdOp.PAIR_ADD, null, null) }.getOrNull()
                    var r: it.pixelbox.cmwatch.contract.CmdResult? = null
                    if (id != null) {
                        val until = System.currentTimeMillis() + PhoneTerminal.LOST_MS
                        while (r == null && System.currentTimeMillis() < until) { r = app.repo.resultsById.value[id]; if (r == null) delay(500) }
                        app.repo.forget(id)
                    }
                    val got = r
                    if (addDevice != null) addDevice = when {
                        got == null -> AddDeviceUi.Lost
                        got.ok -> runCatching { ContractJson.decodePairAdd(got.text) }.map { o -> AddDeviceUi.Offer(o.qr, o.code, o.exp) }
                            .getOrElse { AddDeviceUi.Refused(PairAddText.Refusal.OTHER, got.text) }
                        else -> AddDeviceUi.Refused(PairAddText.refusal(got.text), PairAddText.reason(got.text))
                    }
                }
            }
            addDevice?.let { ui ->
                ModalBottomSheet(onDismissRequest = { addDevice = null }, containerColor = it.pixelbox.cmwatch.mobile.ui.Cm.surface) {
                    AddDeviceSheet(ui, onRetry = askInvite, onDone = { addDevice = null })
                }
            }
            shareFolder?.let { f ->
                it.pixelbox.cmwatch.mobile.ui.PageBackHandler { shareFolder = null }
                it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.ShareFlow(state, f, shareActs) { shareFolder = null } }
                return
            }
            if (sharesOpen) {
                it.pixelbox.cmwatch.mobile.ui.PageBackHandler { sharesOpen = false }
                it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.SharesPage(state, shareActs) { sharesOpen = false } }
                return
            }
            if (rootSetupOpen) {
                it.pixelbox.cmwatch.mobile.ui.PageBackHandler { rootSetupOpen = false }
                it.pixelbox.cmwatch.mobile.ui.PageIn {
                    it.pixelbox.cmwatch.mobile.ui.RootSetupScreen(demo, { op, arg, firma, tipo, spki, att -> app.repo.root(op, arg, firma = firma, tipo = tipo, spki = spki, attestazione = att) }, onBack = { rootSetupOpen = false })
                }
                return
            }
            if (featuresOpen) {
                it.pixelbox.cmwatch.mobile.ui.PageBackHandler { featuresOpen = false }
                it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.FeaturesScreen(remember { it.pixelbox.cmwatch.rules.Features.decode(assets.open("features.json").bufferedReader().use { r -> r.readText() }) }, onBack = { featuresOpen = false }, demo = remember {
                    val italian = resources.configuration.locales[0].language == "it"
                    val at = System.currentTimeMillis() / 1000
                    runCatching {
                        it.pixelbox.cmwatch.mobile.ui.FeatureDemoData(
                            it.pixelbox.cmwatch.rules.FeatureDemoState.state(kotlinx.coroutines.runBlocking { app.fake.fetchState() }, at, italian),
                            it.pixelbox.cmwatch.rules.FeatureDemoState.page(at, java.time.ZoneId.systemDefault(), italian),
                            runCatching { ContractJson.decodeNightReport(assets.open("contract/night-report-sample.json").bufferedReader().use { r -> r.readText() }) }.getOrNull(), at,
                        )
                    }.getOrNull()
                }) { route ->
                    featuresOpen = false
                    if (route != "settings" && route != "homeorder") {
                        settingsOpen = false
                        when (route) {
                            "prove" -> proveOpen = true
                            "prima-raccolta" -> primaOpen = true
                            "seguiti" -> seguitiOpen = true
                            "decisions" -> decisionsOpen = true
                            "lavori" -> { open = null; tab = StartRoute.Tab.LAVORI }
                            "queue" -> { queueSkip = null; queueOpen = true }
                            "box-aspetta" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.WAITING
                            "box-lavoro" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.BUSY
                            "box-esiti" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.OUTCOMES
                            "launch" -> launching = true
                            "night" -> nightOpen = true
                            "search" -> searchOpen = true
                            "usage" -> goUsage()
                            else -> { open = null; tab = StartRoute.Tab.OVERVIEW }
                        }
                    }
                } }
                return
            }
            it.pixelbox.cmwatch.mobile.ui.PageIn { SettingsScreen(
                onFeatures = { featuresOpen = true },
                onRoot = if (state?.ops?.contains("root_reg_info") == true) ({ rootSetupOpen = true }) else null,
                onShares = if (state?.ops?.contains("shares") == true) ({ sharesOpen = true }) else null,
                host = host, phoneName = app.phoneName, watchName = r?.watchName, watchPending = r?.watchPending == true, demo = demo,
                version = version, commit = BuildConfig.GIT_COMMIT,
                updateStatus = if (BuildConfig.SELF_UPDATE) updateStatus(updateUi) else null,
                // app-aggiornamento-tablet-02-12 (Franz 02/12 21:35): con una release proposta il tocco la installa; prima ricontrollava soltanto,
                // e sul tablet, dove la carta della home non c'era, «Disponibile» non portava a niente.
                onCheckUpdate = if (BuildConfig.SELF_UPDATE) ({
                    val u = app.updater.ui.value
                    val r = u.phase.release
                    when (it.pixelbox.cmwatch.rules.AppUpdate.tap(r != null, u.phase is it.pixelbox.cmwatch.mobile.update.AppUpdater.Phase.Downloading)) {
                        it.pixelbox.cmwatch.rules.AppUpdate.Tap.INSTALL -> r?.let { x -> app.updater.install(x) }
                        it.pixelbox.cmwatch.rules.AppUpdate.Tap.WAIT -> {}
                        it.pixelbox.cmwatch.rules.AppUpdate.Tap.CHECK -> app.updater.check(manual = true)
                    }
                }) else null,
                devices = it.pixelbox.cmwatch.rules.SettingsDevices.build(
                    host, state, snap.freshness, now, app.phoneName, version, notificationsOn, r?.watchName, r?.watchPending == true, watchNear,
                ),
                homeOrder = state?.homeOrder, unified = state?.attese != null,
                onHomeOrder = if (state?.ops?.contains("home_order") == true) ({ o -> scope.launch { runCatching { app.repo.command(CmdOp.HOME_ORDER, null, it.pixelbox.cmwatch.rules.HomeOrder.arg(o)) } } }) else null,
                onBack = { settingsOpen = false },
                hideShared = app.riservatezza.accesa.takeIf { Riservatezza.possibile }, onHideShared = app.riservatezza::accendi,
                // Contratto 1.145: «Sessioni al massimo»; il numero confermato dal PC vale subito, un rifiuto si legge in un avviso.
                maxSessions = kpiData?.health?.sessionsMax,
                onMaxSessions = if (!demo && it.pixelbox.cmwatch.rules.MaxSessions.canSet(state?.ops)) ({ n ->
                    scope.launch {
                        val id = runCatching { app.repo.command(CmdOp.MAX_SESSIONS_SET, null, n.toString()) }.getOrNull()
                        val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(PhoneTerminal.LOST_MS) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
                        if (r?.ok == true) kpiData = kpiData?.let { d -> d.copy(health = d.health?.copy(sessionsMax = it.pixelbox.cmwatch.rules.MaxSessions.answer(r.text) ?: n)) }
                        else android.widget.Toast.makeText(this@MainActivity, r?.text ?: getString(R.string.chat_no_answer), android.widget.Toast.LENGTH_LONG).show()
                        id?.let { app.repo.forget(it) }
                    }
                }) else null,
                onRepair = onRepair, onDemo = { app.setDemo(it) },
                onNotifications = { startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName)) },
                onPrivacy = { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.privacy_url)))) },
                language = AppLanguage.fromTags(localeManager.applicationLocales.toLanguageTags()),
                // Il sistema ricrea l'activity nella lingua nuova; con «come il telefono» la lista vuota torna a seguirlo.
                onLanguage = { localeManager.applicationLocales = android.os.LocaleList.forLanguageTags(it.tag) },
                // Il tema (app-tema-giorno-notte-11-11): lo applica il sistema all'app, che si ridisegna; la scelta resta anche qui per la riga.
                theme = themeChoice, onTheme = { c -> themeChoice = c; applyTheme(c) },
                voices = speech.voices.collectAsStateWithLifecycle().value, voice = speech.voice.collectAsStateWithLifecycle().value,
                onVoice = speech::setVoice, onTryVoice = { speech.toggle(getString(R.string.voice_sample)) },
                rate = speech.rate.collectAsStateWithLifecycle().value, onRate = speech::setRate,
                liveRecap = liveRecap, onLiveRecap = { m -> liveRecap = m; getSharedPreferences("live", MODE_PRIVATE).edit().putInt("recap_min", m).apply() },
                onAddDevice = if (!demo && state?.ops?.contains("pair_add") == true) askInvite else null,
                tabletDetails = tabletDetails.takeIf { wide },
                onTabletDetails = { on -> tabletDetails = on; tabletPrefs.edit().putBoolean("tablet_details", on).apply() },
                // Contratto 1.32: lo schema dei collegamenti con i dispositivi veri; «questo» è il primo uid dell'accoppiamento.
                linked = it.pixelbox.cmwatch.rules.SettingsDevices.linked(state, r?.uids?.firstOrNull(), now),
                // Contratto 1.89: Revoca dall'elenco; il relay toglie il dispositivo e lo stato dopo lo mostra senza.
                onRevoke = if (!demo && state?.ops?.contains("unpair") == true) ({ uid -> tapResult(scope, getString(R.string.tap_revoked)) { app.repo.command(CmdOp.UNPAIR, null, uid) } }) else null,
            ) }
            return
        }
        terminal?.let { name ->
            // Dal vivo, come sull'orologio (restyling 30/09): una lettura all'apertura, poi una ogni pochi secondi dopo la
            // risposta alla precedente, e subito quando la sessione cambia. Il ciclo muore con la schermata.
            var shown by remember(name) { mutableStateOf<String?>(null) }
            val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
            // Solo con l'app in primo piano (revisione 30/09): a schermo spento o in background nessuna lettura al PC.
            LaunchedEffect(name) { lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                var askedAt: Long? = null
                var prev = app.repo.snapshot.value.state?.sessions?.firstOrNull { it.name == name }
                while (true) {
                    val cur = app.repo.snapshot.value.state?.sessions?.firstOrNull { it.name == name }
                    val answered = screenId?.let { app.repo.resultsById.value[it] } != null
                    val t = System.currentTimeMillis()
                    val moved = answered && TerminalLive.next(prev, cur) != null
                    prev = cur
                    if (moved || PhoneTerminal.shouldAsk(cur, askedAt, answered, t)) {
                        askedAt = t
                        // Senza rete una lettura passiva non parte: si riprova al giro dopo, senza chiudere l'app.
                        runCatching { app.repo.command(CmdOp.SCREEN, name, null) }.onSuccess { screenId = it }
                    }
                    delay(1_000)
                }
            } }
            val text = screenId?.let { results[it]?.text }
            LaunchedEffect(text) { if (text != null) shown = text }
            it.pixelbox.cmwatch.mobile.ui.PageIn { TerminalScreen(name, text ?: shown, loading = screenId != null && text == null, onRefresh = {
                scope.launch { runCatching { app.repo.command(CmdOp.SCREEN, name, null) }.onSuccess { screenId = it } }
            }) }
            return
        }
        // Il riquadro Notte in home (mockup approvato l'08/10 alle 12:57): finché il rapporto più recente non è stato aperto;
        // il rapporto si chiede una volta per giorno, per i conteggi del riquadro.
        val homePrefs = remember { getSharedPreferences("home_sections", MODE_PRIVATE) }
        var nightSeen by remember { mutableStateOf(homePrefs.getString("night_opened", null)) }
        val nightRef = state?.night?.report
        val showNightBox = it.pixelbox.cmwatch.rules.HomeNight.show(nightRef, nightSeen)
        var boxId by remember { mutableStateOf<String?>(null) }
        var boxPage by remember { mutableStateOf<it.pixelbox.cmwatch.rules.NightPage.Page?>(null) }
        LaunchedEffect(nightRef?.date, showNightBox) {
            // Contratto 1.161 (issue #4): `night` solo se il PC ha un rapporto della notte.
            if (!showNightBox || boxPage?.day?.toString() == nightRef?.date || !it.pixelbox.cmwatch.rules.VociAssenti.night(state?.ops)) return@LaunchedEffect
            boxId = runCatching { app.repo.command(CmdOp.NIGHT, null, nightRef?.date) }.getOrNull()
        }
        val boxResult = boxId?.let { results[it] }
        LaunchedEffect(boxResult) {
            boxResult?.takeIf { it.ok }?.let { r ->
                runCatching { ContractJson.decodeNightReport(r.text) }.getOrNull()?.let { rep ->
                    val st = app.repo.snapshot.value.state
                    boxPage = it.pixelbox.cmwatch.rules.NightPage.of(rep, java.time.ZoneId.systemDefault(), live = st?.sessions?.filter { s -> s.state != it.pixelbox.cmwatch.contract.SessionState.GONE }?.map { s -> s.name }?.toSet(), pending = st?.approvals?.map { a -> a.task }?.toSet())
                }
            }
            boxId?.let { id -> if (boxResult != null) app.repo.forget(id) }
        }
        // Il Recap (Franz, 08/10 20:41): le Azioni delle sessioni vive e del recap, e le righe dell'agenda (contratto 1.46),
        // chieste quando il relay le conosce, a ogni recap nuovo e all'apertura della pagina.
        // Solo i «prossimo» del recap del giorno (Franz, 09/10 17:21): i «Prossimi:» delle sessioni stanno sulle loro schede.
        val canAgenda = state?.ops?.contains("agenda") == true
        // Contratto 1.47: l'op che scrive nell'agenda (Fatto, Rimanda, Rimuovi, Passa); senza, il menu non le mostra.
        val canAgendaWrite = state?.ops?.contains("agenda_set") == true
        var agendaId by remember { mutableStateOf<String?>(null) }
        var agenda by remember { mutableStateOf<it.pixelbox.cmwatch.contract.AgendaPage?>(null) }
        val askAgenda: () -> Unit = {
            scope.launch {
                agendaId?.let { app.repo.forget(it) }
                agendaId = runCatching { app.repo.command(CmdOp.AGENDA, null, null) }.getOrNull()
            }
        }
        LaunchedEffect(canAgenda, state?.recap?.date) { if (canAgenda) askAgenda() }
        val agendaResult = agendaId?.let { results[it] }
        LaunchedEffect(agendaResult) {
            agendaResult?.takeIf { it.ok }?.let { r -> runCatching { ContractJson.decodeAgenda(r.text) }.getOrNull()?.let { agenda = it } }
        }
        // Una scrittura nell'agenda (contratto 1.47): riuscita, l'agenda si ricarica; rifiutata, una riga dice perché, e con
        // «agenda row changed» si ricarica comunque (la scheda era cambiata sul PC).
        var editId by remember { mutableStateOf<String?>(null) }
        val editAgenda: (it.pixelbox.cmwatch.rules.RecapAgenda.Edit) -> Unit = { e ->
            it.pixelbox.cmwatch.rules.RecapAgenda.setCmd(e, agenda?.owner)?.let { c ->
                scope.launch { editId = runCatching { app.repo.command(CmdOp.AGENDA_SET, null, c.key, action = c.action, until = c.until, blocks = c.blocks) }.getOrNull() }
            }
        }
        val editResult = editId?.let { results[it] }
        LaunchedEffect(editResult) {
            val r = editResult ?: return@LaunchedEffect
            if (!r.ok) {
                val msg = when {
                    r.text.startsWith("agenda row changed") -> getString(R.string.agenda_changed)
                    r.text.startsWith("agenda busy") -> getString(R.string.agenda_busy)
                    else -> r.text
                }
                android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_LONG).show()
            }
            if (r.ok || r.text.startsWith("agenda row changed")) askAgenda()
            editId?.let { app.repo.forget(it) }; editId = null
        }
        // Contratto 1.49 (Franz, 09/10 21:27, scelta A): le schede del Recap stanotte, alla master, un lavoro per scheda col
        // testo di «Fallo»; dal menu Azioni di una scheda o spuntate nel foglio «Aggiungi alla notte». Un avviso solo, alla fine.
        var nightAgendaIds by remember { mutableStateOf(listOf<String>()) }
        val agendaNight = if (state?.night?.master == true) remember {
            it.pixelbox.cmwatch.mobile.ui.AgendaNight { prompts ->
                scope.launch {
                    val ids = prompts.mapNotNull { p -> runCatching { app.repo.command(CmdOp.NIGHT_ADD, null, it.pixelbox.cmwatch.rules.RecapAgenda.NIGHT_TARGET, p) }.getOrNull() }
                    nightAgendaIds = nightAgendaIds + ids
                }
            }
        } else null
        val nightAgendaDone = nightAgendaIds.mapNotNull { id -> results[id] }
        LaunchedEffect(nightAgendaDone.size, nightAgendaIds.size) {
            if (nightAgendaIds.isEmpty() || nightAgendaDone.size < nightAgendaIds.size) return@LaunchedEffect
            val ok = nightAgendaDone.count { r -> r.ok }
            val msg = nightAgendaDone.firstOrNull { r -> !r.ok }?.text ?: resources.getQuantityString(R.plurals.night_agenda_added, ok, ok)
            android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_LONG).show()
            nightAgendaIds.forEach { id -> app.repo.forget(id) }
            nightAgendaIds = emptyList()
        }
        val agendaError: String? = when {
            state != null && !canAgenda -> getString(R.string.recap_agenda_old)
            agendaResult?.ok == false -> agendaResult.text.let { t -> if (t.startsWith("no agenda file")) getString(R.string.recap_agenda_none) else t }
            else -> null
        }
        if (nightOpen) {
            LaunchedEffect(nightRef?.date) { nightRef?.date?.let { d -> nightSeen = d; homePrefs.edit().putString("night_opened", d).apply() } }
            // La pagina Notte (specifica del 07/10, approvata alle 21:50): il rapporto con l'op `night` (contratto 1.44), chiesto
            // all'apertura e con «Aggiorna»; prima che il relay la conosca, la pagina dice di aggiornare supervisor.
            var nightId by remember { mutableStateOf<String?>(null) }
            var nightReport by remember { mutableStateOf<it.pixelbox.cmwatch.contract.NightReport?>(null) }
            val nightResult = nightId?.let { results[it] }
            // Contratto 1.74: la notte scelta fra le precedenti (null = l'ultima) e l'elenco dall'op `nights`.
            var nightDate by remember { mutableStateOf<String?>(null) }
            var nightsId by remember { mutableStateOf<String?>(null) }
            val nights = nightsId?.let { results[it] }?.takeIf { it.ok }?.let { r -> runCatching { ContractJson.decodeNights(r.text).nights }.getOrNull() }.orEmpty()
            val askNight: () -> Unit = {
                scope.launch {
                    nightId?.let { app.repo.forget(it) }
                    nightId = if (!it.pixelbox.cmwatch.rules.VociAssenti.night(state?.ops)) null else runCatching { app.repo.command(CmdOp.NIGHT, null, nightDate) }.getOrNull()
                    if (state?.ops?.contains("nights") == true) {
                        nightsId?.let { app.repo.forget(it) }
                        nightsId = runCatching { app.repo.command(CmdOp.NIGHTS, null, null) }.getOrNull()
                    }
                }
            }
            LaunchedEffect(Unit) { askNight() }
            // Lo switch «Progetti» / «Obiettivi»: all'inizio «Progetti», poi l'ultima scelta.
            var nightByGoal by remember { mutableStateOf(homePrefs.getBoolean("night_by_goal", false)) }
            LaunchedEffect(nightResult) {
                nightResult?.takeIf { it.ok }?.let { r -> runCatching { ContractJson.decodeNightReport(r.text) }.getOrNull()?.let { nightReport = it } }
            }
            val nightError = nightResult?.takeIf { !it.ok }?.text?.let { t ->
                when {
                    "not allowed" in t -> getString(R.string.night_old)
                    t.startsWith("no night report") -> getString(R.string.night_none)
                    else -> t
                }
            }
            val zone = java.time.ZoneId.systemDefault()
            it.pixelbox.cmwatch.mobile.ui.PageIn { NightScreen(
                // Fra le cose da fare solo quello ancora vero adesso (Franz, 08/10 14:20: /clear chiesto a una sessione chiusa).
                page = remember(nightReport, state) {
                    nightReport?.let { r -> it.pixelbox.cmwatch.rules.NightPage.of(r, zone, live = state?.sessions?.filter { s -> s.state != it.pixelbox.cmwatch.contract.SessionState.GONE }?.map { s -> s.name }?.toSet(), pending = state?.approvals?.map { a -> a.task }?.toSet()) }
                },
                error = nightError, loading = nightId != null && nightResult == null,
                onBack = { nightOpen = false }, onRefresh = askNight,
                gantt = remember(nightReport) {
                    nightReport?.takeIf { r -> it.pixelbox.cmwatch.rules.NightGantt.has(r) }?.let { r ->
                        it.pixelbox.cmwatch.mobile.ui.GanttViews(it.pixelbox.cmwatch.rules.NightGantt.projects(r, zone), it.pixelbox.cmwatch.rules.NightGantt.goals(r, zone))
                    }
                },
                byGoal = nightByGoal, onByGoal = { g -> nightByGoal = g; homePrefs.edit().putBoolean("night_by_goal", g).apply() },
                earlier = nights.filter { n -> n.date != nightReport?.date },
                onNight = { d -> nightDate = d; askNight() },
                onChat = { n ->
                    nightOpen = false; tab = StartRoute.Tab.OVERVIEW
                    if (n == it.pixelbox.cmwatch.rules.ContextActions.MASTER) { open = null; masterChat = true } else open = n
                },
                onTranscript = { title, sid -> sidOf[title] = sid; nightOpen = false; tab = StartRoute.Tab.OVERVIEW; open = title },
                onAnswer = { n, x -> tapResult(scope, getString(R.string.tap_sent_to, n)) { app.repo.answer(n, x) } },
                onApprove = { task -> okPending.add(task); scope.launch {
                    val also = state?.approvals?.firstOrNull { a -> a.task == task }?.let { a -> it.pixelbox.cmwatch.rules.OkInformato.also(a) }
                    val id = runCatching { app.repo.command(CmdOp.APPROVE, null, task, it.pixelbox.cmwatch.rules.MasterService.approveText(""), also = also) }.getOrNull()
                    val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
                    if (r?.ok != true) okPending.remove(task)
                    android.widget.Toast.makeText(this@MainActivity, if (r?.ok == true) getString(R.string.approved) else r?.text ?: getString(R.string.approve_refused), android.widget.Toast.LENGTH_SHORT).show()
                } },
                onSend = { n, text ->
                    tapResult(scope, getString(R.string.tap_sent_to, n), { id -> app.chatLog.add(Sent(id, n, text, System.currentTimeMillis() / 1000)) }, session = n) { app.repo.prompt(n, text) }
                },
            ) }
            return
        }
        if (searchOpen) {
            // Contratto 1.27: con un relay che cerca, la ricerca va nelle conversazioni di tutte le sessioni; una richiesta per
            // volta, la precedente dimenticata.
            var searchId by remember { mutableStateOf<String?>(null) }
            val searchResult = searchId?.let { results[it] }
            val searchPage = searchResult?.takeIf { it.ok }?.let { r -> runCatching { ContractJson.decodeSearch(r.text) }.getOrNull() }
            it.pixelbox.cmwatch.mobile.ui.PageIn { SearchScreen(
                chatLog, events, onOpen = { n, entry -> searchOpen = false; if (n != null) { open = n; searchFocus = entry?.let { e -> n to e } } else { open = null; tab = StartRoute.Tab.LAVORI } },
                onOpenClosed = { n, entry, sid -> searchOpen = false; sidOf[n] = sid; tab = StartRoute.Tab.OVERVIEW; open = n; searchFocus = n to entry },
                remote = state?.ops?.contains("search") == true, page = searchPage, loading = searchId != null && searchResult == null,
                known = state?.sessions?.map { it.name }?.toSet().orEmpty(), sessions = state?.sessions.orEmpty(),
                onQuery = { q ->
                    scope.launch {
                        searchId?.let { app.repo.forget(it) }
                        searchId = runCatching { app.repo.command(CmdOp.SEARCH, null, q) }.getOrNull()
                    }
                },
            ) }
            return
        }
        if (queueOpen && state != null) {
            // La coda usa solo la card della domanda: risposta, «Parliamone», «Consenti tutto» e la lettura a voce.
            it.pixelbox.cmwatch.mobile.ui.PageIn { QueueScreen(state, now, skip = queueSkip, onDone = attentionDone, onOk = { name, text ->
                tapResult(scope, getString(R.string.tap_sent_to, name), { id -> app.chatLog.add(Sent(id, name, text, System.currentTimeMillis() / 1000)) }, session = name) { app.repo.prompt(name, text) }
            }, actionsFor = { s ->
                SheetActions(
                    answer = { n -> tapResult(scope, getString(R.string.tap_answered, s.name)) { app.repo.answer(s.name, n) } },
                    allowAll = { tapResult(scope, getString(R.string.tap_done)) { app.repo.command(CmdOp.ALLOW_ALL, s.name, null) } },
                    send = { _, _ -> }, follow = {}, reopen = {}, terminal = {}, openInClaude = {},
                    speak = { t -> speech.toggle(t, s.name) }, retry = {},
                    chat = { tapResult(scope, getString(R.string.tap_sent_to, s.name)) { app.repo.chat(s.name) }; queueOpen = false; open = s.name },
                )
            }, onSession = { n -> queueOpen = false; open = n }) }
            return
        }
        if (usageOpen) stateShown?.let { st ->
            val ov = remember(st, events, samples, now, snap.freshness) { PhoneOverview.build(st, events, samples, now, java.time.ZoneId.systemDefault(), stale = snap.freshness is Freshness.Stale) }
            it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.UsagePage(st, ov, kpiPage, kpiData, now, snap.freshness is Freshness.Stale, onBack = { usageOpen = false }, pagella = contiPage?.pagella) }
            return
        }
        boxOpen?.let { b -> stateShown?.let { st ->
            it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.HomeBoxScreen(b, st, kpiPage, now, onBack = { boxOpen = null }, onSession = { n -> boxOpen = null; open = n },
                // Contratto 1.158 (app-sottoagenti-23-11): «Tutti e N» chiede al PC l'elenco intero dei sottoagenti della sessione.
                onSubagents = { name ->
                    val id = runCatching { app.repo.command(CmdOp.SUBAGENTS, name, null) }.getOrNull()
                    val r = id?.let { x -> kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(x) }[x] } }
                    id?.let { x -> app.repo.forget(x) }
                    r?.takeIf { it.ok }?.let { ok -> runCatching { it.pixelbox.cmwatch.contract.ContractJson.decodeSubagents(ok.text) }.getOrNull() }
                }) }
            return
        } }
        // Contratto 1.22: la conversazione della scheda aperta, a pagine, letta dal vivo finché la scheda resta aperta.
        val transcriptOk = !demo && state?.ops?.contains("transcript") == true
        // La casa della master (design 01/10): sulla prima scheda, senza schede aperte, la chat è quella della master.
        val masterName = it.pixelbox.cmwatch.rules.ContextActions.master(state)?.name
        val liveNames = state?.sessions?.filter { x -> x.state != it.pixelbox.cmwatch.contract.SessionState.GONE }?.map { x -> x.name }.orEmpty()
        // La colonna di una sessione appena chiusa resta, sotto il pannello di chiusura, finché il pannello non la toglie
        // (Franz, 08/10 18:06: «non voglio pagine che scompaiono»).
        val heldCols = remember { androidx.compose.runtime.mutableStateListOf<String>() }
        val shownCols = remember { androidx.compose.runtime.mutableStateOf(emptyList<String>()) }
        val colsJustClosed = shownCols.value.filter { n -> n !in liveNames && n !in heldCols && watched.has(n, null) }
        // Una riaperta torna una colonna come le altre.
        androidx.compose.runtime.SideEffect { heldCols.addAll(colsJustClosed); heldCols.removeAll { n -> n in liveNames } }
        // La master sta nella home: non diventa una colonna.
        val tabletCols = it.pixelbox.cmwatch.rules.Tablet.columns(pinned, (liveNames + heldCols + colsJustClosed).distinct().filter { n -> n != it.pixelbox.cmwatch.rules.ContextActions.MASTER })
        androidx.compose.runtime.SideEffect { shownCols.value = tabletCols }
        val colsKnown = state != null
        LaunchedEffect(tabletCols, colsKnown) { if (colsKnown) tabletPrefs.edit().putString("tablet_columns_seen", it.pixelbox.cmwatch.rules.Tablet.columnsPref(tabletCols)).apply() }
        val tabletShares = it.pixelbox.cmwatch.rules.Tablet.Shares.fromPref(sharesRaw, tabletCols.size)
        val columnsOn = wide
        val saveCols: (List<String>) -> Unit = { next -> pinned = next; tabletPrefs.edit().putString("tablet_columns", it.pixelbox.cmwatch.rules.Tablet.columnsPref(next)).apply() }
        val saveShares: (List<Int>) -> Unit = { s -> val raw = it.pixelbox.cmwatch.rules.Tablet.Shares.pref(s); sharesRaw = raw; tabletPrefs.edit().putString("tablet_shares", raw).apply() }
        // Sul tablet la conversazione della home è quella della master; le colonne leggono la loro qui sotto.
        val chatName = if (wide) masterName else open ?: pullFirst ?: masterName?.takeIf { tab == StartRoute.Tab.OVERVIEW }
        // I dettagli a destra (spenti di default, si accendono dalle Impostazioni): della prima colonna, se c'è posto.
        val inspectorOn = wide && tabletDetails && tab != StartRoute.Tab.LAVORI && tabletCols.isNotEmpty() && it.pixelbox.cmwatch.rules.Tablet.inspector(widthDp)
        // Sul tablet aprire una sessione, da qualunque strada (scheda della home, ricerca, notifica, menu), la mette in colonna.
        LaunchedEffect(open, wide) {
            val n = open ?: return@LaunchedEffect
            if (wide) { saveCols(it.pixelbox.cmwatch.rules.Tablet.add(tabletCols, n)); open = null }
        }
        it.pixelbox.cmwatch.mobile.ui.FilmReturn(app.filmati) { n -> open = n }
        // Le bozze del campo sopra l'interruttore dei 840 dp (standard della master, 04/10): restano quando la finestra del
        // Chromebook cambia larghezza, in tutte e due le direzioni.
        val drafts = rememberSaveable(saver = DraftStore.Saver) { DraftStore() }
        LaunchedEffect(talkDraft) {
            val t = talkDraft ?: return@LaunchedEffect
            // Sotto quello che c'era già, se c'era: la bozza non si perde.
            app.repo.snapshot.value.state?.sessions?.firstOrNull { s -> s.name == it.pixelbox.cmwatch.rules.ContextActions.MASTER }?.let { m ->
                drafts.state(m).let { d -> d.value = if (d.value.isBlank()) t else d.value.trimEnd() + "\n" + t }
            }
            open = null; tab = StartRoute.Tab.OVERVIEW; masterChat = true; talkDraft = null
        }
        // I resoconti della notte già ascoltati e i prossimi passi già avviati: spariscono da «Per te» e non tornano,
        // nemmeno dopo la coda, una rotazione o un riavvio (revisione finale 02/10: in memoria si perdevano).
        val forYouPrefs = remember { getSharedPreferences("for-you", MODE_PRIVATE) }
        // Contratto 1.37, «Handoff, poi /clear»: il /clear parte a turno finito, una volta sola; dopo 3 ore si lascia perdere.
        val clearAfter = remember { getSharedPreferences("clear-after", MODE_PRIVATE) }
        LaunchedEffect(state) {
            val st0 = state ?: return@LaunchedEffect
            val nowS = System.currentTimeMillis() / 1000
            clearAfter.all.forEach { (name, v) ->
                val sentAt = (v as? Long) ?: return@forEach
                val due = it.pixelbox.cmwatch.rules.ContextActions.clearDue(st0.sessions.firstOrNull { x -> x.name == name }, sentAt)
                if (due && it.pixelbox.cmwatch.rules.VociAssenti.slash(st0, name)) runCatching { app.repo.command(CmdOp.SLASH, name, "clear", null) }
                if (due || nowS - sentAt > 3 * 3600) clearAfter.edit().remove(name).apply()
            }
        }
        val readReports = remember { androidx.compose.runtime.mutableStateListOf<String>().apply { addAll(forYouPrefs.getStringSet("read", emptySet()).orEmpty()) } }
        val markRead: (String) -> Unit = { k -> if (k !in readReports) { readReports.add(k); forYouPrefs.edit().putStringSet("read", readReports.toSet()).apply() } }
        var entries by remember { mutableStateOf<List<it.pixelbox.cmwatch.contract.TranscriptEntry>>(emptyList()) }
        // Di quale sessione sono le voci dal vivo: senza, la pagina appena raggiunta mostrava un attimo quelle di prima.
        var entriesOwner by remember { mutableStateOf<String?>(null) }
        // La sessione chiusa dal telefono con «Chiudi la sessione»: appena è chiusa si torna alla home (dal vivo 03/10 19:57:
        // la sua pagina restava nera).
        var leaving by remember { mutableStateOf<CloseSplash.Leaving?>(null) }
        // app-chiudi-subito-02-12 (contratto 1.170): la `closing.deadline` vista resta nella chiusura, così il tetto dei tempi è quello del
        // relay anche quando `closing` sparisce (CloseSplash.cap).
        LaunchedEffect(state, leaving) {
            val l = leaving ?: return@LaunchedEffect
            CloseSplash.deadlineToKeep(state?.sessions?.firstOrNull { it.name == l.name }, l)?.let { d -> leaving = l.copy(deadline = d) }
        }
        // Contratto 1.120: dopo un Chiudi rifiutato, «Chiudi quando finisce» (after) o «Chiudi comunque» (force, già confermato).
        // Quando finisce la pagina resta com'è e la card lo dice; comunque il pannello segue la chiusura fino a 180 s.
        val armClose: (String, String) -> Unit = { n, w ->
            scope.launch {
                val id = runCatching { app.repo.closeWhen(n, w) }.getOrNull() ?: return@launch
                if (w == "force") leaving = CloseSplash.Leaving(n, System.currentTimeMillis() / 1000, id, force = true)
                // app-chiudi-subito-02-12 (contratto 1.170): «Chiudi subito» la chiude adesso; il pannello la segue come un Chiudi qualsiasi.
                else if (w == "immediate") leaving = CloseSplash.Leaving(n, System.currentTimeMillis() / 1000, id)
                else if (leaving?.name == n) leaving = null
            }
        }
        // Le sessioni com'erano l'ultima volta nello stato: la pagina di una sessione appena uscita resta sotto il pannello di
        // chiusura invece di sparire (Franz, 08/10 18:06).
        val lastSeen = remember { mutableStateMapOf<String, it.pixelbox.cmwatch.contract.Session>() }
        // L'ultima conversazione letta di ogni sessione: riaprendo compare subito, poi si aggiorna.
        // Riparte dalle conversazioni già lette, tenute dal processo e su disco (piano prestazioni, Task 13): prima una finestra
        // ridimensionata o ruotata svuotava tutte le chat. I cambiamenti si salvano un secondo dopo l'ultimo.
        val feedCache = remember { mutableStateMapOf<String, List<it.pixelbox.cmwatch.contract.TranscriptEntry>>().apply { putAll(app.feeds.all()) } }
        LaunchedEffect(feedCache) {
            androidx.compose.runtime.snapshotFlow { feedCache.toMap() }.collectLatest { m ->
                delay(1_000)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.feeds.save(m) }
            }
        }
        var more by remember { mutableStateOf(false) }
        // `more` per chat, dall'ultima pagina letta da capo o all'indietro: la chat riaperta lo ritrova (`ChatFeed.moreOnOpen`).
        val feedMore = remember { mutableStateMapOf<String, Boolean>() }
        var olderId by remember { mutableStateOf<String?>(null) }
        var olderTries by remember { mutableStateOf(0) }
        // Contratto 1.127 (app-ricerca-al-punto-06-11, Franz 06/11 01:09: «mi apre semplicemente la master sull'ultimo
        // messaggio»): un risultato di Cerca apre la conversazione con la pagina attorno alla voce, anche di prima di un /clear.
        // Per sessione: true finché ci sono voci più nuove dopo la pagina (e mentre la pagina arriva); intanto le letture
        // continue di quella conversazione si fermano, se no la riempirebbero da sole. «Successivi» e «ultimo» la riportano giù.
        val aroundOf = remember { mutableStateMapOf<String, Boolean>() }
        var focusReady by remember { mutableStateOf<Pair<String, String>?>(null) }
        var unsupported by remember { mutableStateOf(false) }
        // Da quando la lettura in volo aspetta il PC: la riga «in attesa del PC» della chat (piano prestazioni, Task 7).
        var readSince by remember { mutableStateOf<Long?>(null) }
        val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
        // Le sessioni che non sono a schermo si rileggono da sole (Franz, 10/10 09:47: «così alla loro apertura si vede la
        // risposta già caricata»; 14/10 18:39: «vedo per qualche secondo il testo vecchio»): a ogni attività nuova, anche
        // durante il turno, al massimo una lettura ogni 12 s per sessione, due alla volta; al ritorno in primo piano partono
        // subito quelle con novità. La sessione aperta resta del lettore qui sotto; una risposta che arriva dopo si unisce
        // senza doppioni.
        val shownChat by rememberUpdatedState(chatName)
        // Una pagina della conversazione `name`, aspettata come fa il lettore di sfondo; null se non arriva o è rifiutata.
        suspend fun transcriptPage(name: String, arg: String): it.pixelbox.cmwatch.contract.TranscriptPage? {
            val sid = transcriptSid(name)
            val id = runCatching { app.repo.command(CmdOp.TRANSCRIPT, name.takeIf { sid == null }, arg, sid = sid) }.getOrNull() ?: return null
            val r = kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
            app.repo.forget(id)
            return r?.takeIf { it.ok }?.let { runCatching { ContractJson.decodeTranscript(it.text) }.getOrNull() }
        }
        fun showPage(name: String, list: List<it.pixelbox.cmwatch.contract.TranscriptEntry>, m: Boolean?) {
            feedCache[name] = list; m?.let { feedMore[name] = it }
            if (shownChat == name) { entries = list; entriesOwner = name; m?.let { more = it } }
        }
        LaunchedEffect(searchFocus) {
            val (name, entry) = searchFocus ?: return@LaunchedEffect
            focusReady = null
            aroundOf[name] = true
            val page = transcriptPage(name, ChatFeed.whereArg(entry))
            // Un relay di prima risponde senza `anchor`: resta la ricerca di prima, all'indietro dalla chat aperta.
            if (page?.anchor != null) { showPage(name, page.entries, page.more); if (page.moreAfter) aroundOf[name] = true else aroundOf.remove(name) }
            else aroundOf.remove(name)
            // Un momento («Apri in chat» di un lavoro) che la chat del PC non raggiunge più: si dice, non si cerca all'indietro.
            if (page?.anchor == null && ChatFeed.isMoment(entry)) { lavori.say(R.string.works_no_chat); searchFocus = null; return@LaunchedEffect }
            focusReady = name to (page?.anchor ?: entry)
        }
        // «Successivi»: la pagina dopo l'ultima voce; più corta di una pagina intera vuol dire che si è arrivati in fondo.
        val loadNewer: (String) -> Unit = { name ->
            scope.launch {
                val last = feedCache[name]?.lastOrNull()?.id ?: return@launch
                val page = transcriptPage(name, ChatFeed.arg(last)) ?: return@launch
                showPage(name, ChatFeed.append(feedCache[name].orEmpty(), page, ChatFeed.Page.AFTER), null)
                if (page.entries.size < ChatFeed.PAGE) aroundOf.remove(name)
            }
        }
        // «Ultimo»: si lascia il punto trovato e si torna alle ultime voci; le letture continue ripartono da lì.
        val toLatest: (String) -> Unit = { name ->
            scope.launch {
                val page = transcriptPage(name, ChatFeed.arg(null))
                aroundOf.remove(name)
                if (page != null) showPage(name, page.entries, page.more)
            }
        }
        // Le colonne del tablet hanno il loro lettore.
        val readCols by rememberUpdatedState(if (columnsOn) tabletCols else emptyList())
        val bgReads = remember { mutableStateMapOf<String, ChatFeed.Read>() }
        // La chat aperta che ha già avuto la sua prima lettura: fino ad allora una copia vecchia dice che si aggiorna.
        var freshFor by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(transcriptOk, unsupported) {
            if (!transcriptOk || unsupported) return@LaunchedEffect
            suspend fun readOne(s: it.pixelbox.cmwatch.contract.Session) {
                val name = s.name
                if (aroundOf[name] == true) return
                val sig = ChatFeed.activity(s)
                val t = System.currentTimeMillis()
                bgReads[name] = ChatFeed.Read(sig, t)
                // Contratto 1.59: prima /tail, una lettura dal bus senza passare dal relay; il comando solo se il nodo non c'è.
                app.repo.tail(s.id)?.takeIf { it.entries.isNotEmpty() }?.let { tail ->
                    val (list, more) = ChatFeed.withTail(feedCache[name].orEmpty(), tail)
                    more?.let { feedMore[name] = it }
                    feedCache[name] = list
                    bgReads[name] = ChatFeed.Read(sig, t, done = true)
                    return
                }
                val have = feedCache[name].orEmpty()
                val id = runCatching { transcriptSid(name).let { sid -> app.repo.command(CmdOp.TRANSCRIPT, name.takeIf { sid == null }, ChatFeed.arg(if (have.isEmpty()) null else ChatFeed.anchor(have)), sid = sid) } }.getOrNull()
                val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
                id?.let { app.repo.forget(it) }
                val page = r?.takeIf { it.ok }?.let { runCatching { ContractJson.decodeTranscript(it.text) }.getOrNull() }
                if (page == null) { bgReads[name] = ChatFeed.Read("", t); return }
                val cur = feedCache[name].orEmpty()
                val m = ChatFeed.mode(page, if (cur.isEmpty()) ChatFeed.Page.FRESH else ChatFeed.Page.AFTER)
                if (m == ChatFeed.Page.FRESH) feedMore[name] = page.more
                feedCache[name] = ChatFeed.append(cur, page, m)
                bgReads[name] = ChatFeed.Read(sig, t, done = true)
            }
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    val sessions = app.repo.snapshot.value.state?.sessions.orEmpty()
                    val due = ChatFeed.due(sessions, bgReads, shownChat, System.currentTimeMillis()).filter { it !in readCols }.take(ChatFeed.BG_PARALLEL)
                    if (due.isEmpty()) { delay(1_000); continue }
                    kotlinx.coroutines.coroutineScope {
                        due.mapNotNull { n -> sessions.firstOrNull { it.name == n } }.forEach { s -> launch { readOne(s) } }
                    }
                }
            }
        }
        LaunchedEffect(chatName, transcriptOk, unsupported) {
            entries = chatName?.let { feedCache[it] }.orEmpty(); entriesOwner = chatName
            freshFor = null
            more = ChatFeed.moreOnOpen(entries, chatName?.let { feedMore[it] })
            val name = chatName ?: return@LaunchedEffect
            if (!transcriptOk || unsupported) return@LaunchedEffect
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                var askedAt: Long? = null
                var pendingId: String? = null
                var mode = ChatFeed.Page.FRESH
                // L'ultima voce letta non c'è più (conversazione compattata): si rilegge da capo, ma la chat resta com'è finché la
                // pagina nuova non arriva (Franz, 10/10 08:18: la conversazione spariva e tornava dal fondo mentre rileggeva).
                var restart = false
                var prev = app.repo.snapshot.value.state?.sessions?.firstOrNull { it.name == name }
                var askedSig: String? = null
                // Contratto 1.59: la chat si apre dalle ultime voci di /tail, senza il testo vecchio; poi le voci dopo l'ultima.
                prev?.let { s -> app.repo.tail(s.id) }?.takeIf { it.entries.isNotEmpty() }?.let { tail ->
                    val (list, m) = ChatFeed.withTail(entries, tail)
                    entries = list; feedCache[name] = list
                    m?.let { more = it; feedMore[name] = it }
                    freshFor = name
                }
                readSince = null
                while (true) {
                    val cur = app.repo.snapshot.value.state?.sessions?.firstOrNull { it.name == name }
                    // Ferma su un punto trovato: la lettura in volo si lascia cadere e non se ne chiedono altre.
                    if (aroundOf[name] == true) { pendingId?.let { app.repo.forget(it) }; pendingId = null; readSince = null; delay(1_000); continue }
                    pendingId?.let { app.repo.resultsById.value[it] }?.let { r ->
                        when {
                            r.ok -> runCatching { ContractJson.decodeTranscript(r.text) }.onSuccess { page ->
                                // Contratto 1.93: con `reset` la conversazione è un'altra: le ultime voci prendono il posto della lista.
                                mode = ChatFeed.mode(page, mode)
                                entries = ChatFeed.append(entries, page, mode)
                                feedCache[name] = entries
                                freshFor = name
                                askedSig?.let { sig -> bgReads[name] = ChatFeed.Read(sig, askedAt ?: 0L, done = true) }
                                if (mode == ChatFeed.Page.FRESH) { more = page.more; feedMore[name] = page.more; restart = false }
                            }
                            r.text.contains("no entry") -> { restart = true; askedAt = null }
                            // Relay aggiornato ma servizio ancora vecchio: resta la chat dei messaggi mandati.
                            r.text.contains("not allowed") -> unsupported = true
                        }
                        // Anche una risposta vuota o un errore chiudono la rotella (segnalazione 02/10).
                        feedCache[name] = entries
                        pendingId = null
                        readSince = null
                    }
                    val answered = pendingId == null
                    val moved = answered && TerminalLive.next(prev, cur) != null
                    prev = cur
                    val t = System.currentTimeMillis()
                    // Letture diradate: ogni lettura costa al relay 5-8 s (dal vivo 30/09 23:00).
                    if (moved || PhoneTerminal.shouldAskChat(cur, askedAt, answered, t) || (askedAt == null && transcriptSid(name) != null)) { // 1.82: una conversazione chiusa dalla Notte si legge una volta, per sid
                        askedAt = t
                        askedSig = cur?.let(ChatFeed::activity)
                        mode = if (entries.isEmpty() || restart) ChatFeed.Page.FRESH else ChatFeed.Page.AFTER
                        // Una lettura persa non resta fra i comandi in sospeso (revisione 30/09).
                        pendingId?.let { app.repo.forget(it) }
                        val from = if (mode == ChatFeed.Page.FRESH) null else ChatFeed.anchor(entries)
                        pendingId = runCatching { transcriptSid(name).let { sid -> app.repo.command(CmdOp.TRANSCRIPT, name.takeIf { sid == null }, ChatFeed.arg(from), sid = sid) } }.getOrNull()
                        // Una lettura persa e richiesta di nuovo non azzera l'attesa: si aspetta il PC dalla prima.
                        readSince = if (pendingId == null) null else readSince ?: t
                    }
                    delay(1_000)
                }
            }
        }
        // «Carica i messaggi precedenti»: una pagina `before` in testa.
        // Legata alla sessione aperta e con un limite: una pagina persa non blocca il tasto, e non finisce in un'altra
        // sessione (revisione 30/09).
        LaunchedEffect(chatName) { olderId = null }
        LaunchedEffect(chatName, olderId) {
            val id = olderId ?: return@LaunchedEffect
            val until = System.currentTimeMillis() + PhoneTerminal.LOST_MS
            while (System.currentTimeMillis() < until) {
                val r = app.repo.resultsById.value[id]
                if (r != null && it.pixelbox.cmwatch.rules.QuestionRules.superseded(r) && olderTries < 3) {
                    // Il relay tiene una lettura per sessione: la pagina «prima» veniva superata dalla lettura `after` della chat
                    // aperta e non arrivava mai (relay.log 03-04/11, nessun before=). Superata, si richiede.
                    olderTries++
                    app.repo.forget(id)
                    delay(400L * olderTries)
                    val n = chatName; val first = entries.firstOrNull()?.id
                    olderId = if (n != null && first != null) runCatching { transcriptSid(n).let { sid -> app.repo.command(CmdOp.TRANSCRIPT, n.takeIf { sid == null }, ChatFeed.olderArg(first), sid = sid) } }.getOrNull() else null
                    return@LaunchedEffect
                }
                if (r != null) {
                    olderTries = 0
                    // Franz 23/10 23:17: il tasto carica o sparisce (ChatFeed.older): pagina vuota, già nota o rifiutata = niente tasto.
                    val page = if (r.ok) runCatching { ContractJson.decodeTranscript(r.text) }.getOrNull() else null
                    val (list, m) = ChatFeed.older(entries, page)
                    entries = list; more = m; chatName?.let { n -> feedMore[n] = m }
                    break
                }
                delay(500)
            }
            app.repo.forget(id)
            olderId = null
        }
        val speaking by speech.speaking.collectAsStateWithLifecycle()
        // Un prompt a una sessione, registrato nella sua chat come quelli scritti a mano.
        val sendPrompt: (String, String) -> Unit = { name, text ->
            tapResult(scope, getString(R.string.tap_sent_to, name), { id -> app.chatLog.add(Sent(id, name, text, System.currentTimeMillis() / 1000)) }, session = name) { app.repo.prompt(name, text) }
        }
        // app-tasti-riscontro-20-11 (Franz 20/11 08:35: «ogni tasto dia un feedback»): «Handoff, poi /clear» dalla home dice subito
        // «Mando l'handoff», poi fatto, in coda o il motivo del no. Prima l'invio fallito si perdeva e quello riuscito finiva solo in chat.
        val handoffHome: (String) -> Unit = { n ->
            fun say(text: String) = android.widget.Toast.makeText(this@MainActivity, text, android.widget.Toast.LENGTH_LONG).show()
            val st0 = state
            val s0 = st0?.sessions?.firstOrNull { x -> x.name == n }
            val clear = st0 != null && it.pixelbox.cmwatch.rules.ContextActions.canClear(st0)
            val prompt = if (st0 != null && s0 != null) it.pixelbox.cmwatch.rules.ContextActions.handoffPrompt(st0, s0) { c -> getString(if (clear) R.string.ctx_handoff_clear_prompt else R.string.ctx_handoff_prompt, c) } else null
            when {
                s0 == null -> say(getString(R.string.handoff_gone, n))
                prompt == null -> say(getString(R.string.handoff_none, n))
                // Le fasi di un comando che non torna (in coda col nome, preso, appeso) le dice tapResult, come per gli altri tasti.
                else -> tapResult(scope, getString(if (clear) R.string.handoff_sent_clear else R.string.handoff_sent, n), { id ->
                    app.chatLog.add(Sent(id, n, prompt, System.currentTimeMillis() / 1000))
                    if (clear) clearAfter.edit().putLong(n, System.currentTimeMillis() / 1000).apply()
                }, session = n) { app.repo.prompt(n, prompt) }
            }
        }
        // La pagina e la sezione «Lavori» (mockup approvato il 22/10): l'ok a un compito, «Fatto» su una pausa che aspetta te
        // (la master riprende il compito, nessuna op nuova), le righe per te e la riga dei conteggi della home.
        val approveTask: (String, String, String?) -> Unit = { task, note, choice -> okPending.add(task); scope.launch {
            // Contratto 1.81: l'opzione scelta viaggia con l'ok.
            val also = state?.approvals?.firstOrNull { a -> a.task == task }?.let { a -> it.pixelbox.cmwatch.rules.OkInformato.also(a) }
            val id = runCatching { app.repo.command(CmdOp.APPROVE, null, task, it.pixelbox.cmwatch.rules.MasterService.approveText(note), choice = choice, also = also) }.getOrNull()
            val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
            if (r?.ok == true) android.widget.Toast.makeText(this@MainActivity, getString(R.string.approved), android.widget.Toast.LENGTH_SHORT).show()
            else { okPending.remove(task); android.widget.Toast.makeText(this@MainActivity, r?.text ?: getString(R.string.approve_refused), android.widget.Toast.LENGTH_LONG).show() }
        } }
        // «Superata» su una carta di scelta (app-scelte-chiudibili-06-11, Franz 06/11 15:06: «sempre possibile chiudere queste
        // scelte»): la carta sparisce subito e l'op `approval_close` (contratto 1.129) la chiude nel registro. Il relay risponde ok
        // anche se il compito non aspettava più; se rifiuta o non risponde, la carta torna col motivo e si può ritoccare.
        val closeTask: (String) -> Unit = { task -> okPending.add(task); scope.launch {
            val id = runCatching { app.repo.command(CmdOp.APPROVAL_CLOSE, null, task, getString(R.string.approval_close_reason)) }.getOrNull()
            val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
            if (r?.ok == true) android.widget.Toast.makeText(this@MainActivity, getString(R.string.approval_closed), android.widget.Toast.LENGTH_SHORT).show()
            else { okPending.remove(task); android.widget.Toast.makeText(this@MainActivity, r?.text ?: getString(R.string.approval_close_refused), android.widget.Toast.LENGTH_LONG).show() }
        } }
        // Le voci aperte sul posto nella home (Franz 02/11 08:05): il corpo si segna qui, così si legge come la pagina.
        val inlineOpen = remember { mutableStateListOf<String>() }
        val readDecide: suspend () -> Unit = {
            suspend fun read(op: CmdOp): String? {
                val id = runCatching { app.repo.command(op, null, null) }.getOrNull() ?: return null
                val r = kotlinx.coroutines.withTimeoutOrNull(PhoneTerminal.LOST_MS) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
                app.repo.forget(id)
                return r?.takeIf { x -> x.ok }?.text
            }
            if (primaOpen || "prima_raccolta" in inlineOpen || "decisioni" in inlineOpen) read(CmdOp.PRIMA_RACCOLTA)?.let { t -> runCatching { ContractJson.decodePrimaRaccolta(t) }.onSuccess { p -> primaPage = p } }
            // Il tasto da «Cosa sa fare» c'è anche con un relay vecchio: la pagina dice che non riesce a leggere, non carica per sempre.
            if (seguitiOpen || "seguiti" in inlineOpen) { val t = read(CmdOp.SEGUITI); seguitiFailed = t == null; t?.let { x -> runCatching { ContractJson.decodeSeguiti(x) }.onSuccess { p -> seguitiPage = p } } }
            if (proveOpen || "prove" in inlineOpen || (state?.prove?.n ?: 0) > 0) read(CmdOp.PROVE)?.let { t -> runCatching { ContractJson.decodeProve(t) }.onSuccess { p -> provePage = p } }
            // Sempre (app-sezioni-accorpate-03-11): il numero di Decidi e le prove fuse vengono dalla pagina, senza le pause di prova.
            read(CmdOp.DECISIONI)?.let { t -> runCatching { ContractJson.decodeDecisions(t) }.onSuccess { p -> decisionsPage = p } }
        }
        val inlineKey = inlineOpen.toList()
        LaunchedEffect(proveOpen, decisionsOpen, inlineKey, state?.decisions?.n, state?.prove?.n) { if (state?.decisions != null || state?.prove != null || proveOpen || decisionsOpen || inlineKey.isNotEmpty()) readDecide() }
        // La pagina segue la raccolta: ogni sezione finita cambia il riassunto nello stato.
        LaunchedEffect(primaOpen, state?.primaRaccolta) { if (primaOpen || "prima_raccolta" in inlineOpen || "decisioni" in inlineOpen) readDecide() }
        LaunchedEffect(seguitiOpen, state?.seguiti) { if (seguitiOpen || "seguiti" in inlineOpen) readDecide() }
        // Da guardare: la pagina dei risultati si legge con la voce aperta, la pagina, un risultato o una sessione aperta (la riga
        // «Risultati» della chat), e di nuovo quando cambia quello che non è visto.
        val readResults: suspend () -> Unit = {
            val id = runCatching { app.repo.command(CmdOp.RESULTS, null, null) }.getOrNull()
            val r = id?.let { x -> kotlinx.coroutines.withTimeoutOrNull(PhoneTerminal.LOST_MS) { app.repo.resultsById.first { m -> m.containsKey(x) }[x] } }
            id?.let { x -> app.repo.forget(x) }
            resultsFailed = r?.ok != true
            r?.takeIf { x -> x.ok }?.let { x -> runCatching { ContractJson.decodeResults(x.text) }.onSuccess { p -> resultsRead = p } }
        }
        val wantResults = watchOpen || resultOpen != null || open != null || "da_guardare" in inlineOpen || (state?.results?.nUnseen ?: 0) > 0
        LaunchedEffect(wantResults, open, state?.results) { if (wantResults && state?.ops?.contains("results") == true) readResults() }
        // Il numero della voce è cambiato: anche il corpo aperto.
        LaunchedEffect(state?.prove, state?.decisions) { if ("prove" in inlineOpen || "decisioni" in inlineOpen) readDecide() }
        LaunchedEffect(state?.primaRaccolta?.status) {
            val prefs = getSharedPreferences("prima_raccolta", MODE_PRIVATE)
            if (it.pixelbox.cmwatch.rules.PrimaRaccolta.autoOpen(state?.primaRaccolta, prefs.getBoolean("seen", false))) {
                prefs.edit().putBoolean("seen", true).apply()
                primaOpen = true
            }
        }
        val toast = { t: String? -> if (!t.isNullOrBlank()) android.widget.Toast.makeText(this@MainActivity, t, android.widget.Toast.LENGTH_SHORT).show() }
        // Franz 02/11 15:38 (app-feedback-azioni-02-11): l'esito torna a chi ha toccato, così la scheda esce subito e torna se il PC dice no.
        suspend fun decideRun(op: CmdOp, arg: String, result: String?, hours: Int?, reason: String?, text: String?): Boolean {
            val id = runCatching { app.repo.command(op, null, arg, text = text, action = if (op == CmdOp.DECISIONE) result else null, result = if (op == CmdOp.PROVA) result else null, hours = hours, reason = reason) }.getOrNull()
            val r = id?.let { x -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(x) }[x] } }
            toast(r?.text); id?.let { x -> app.repo.forget(x) }
            scope.launch { readDecide() }
            return r?.ok == true
        }
        // L'Ok di una prova (app-prova-ok-sparisce-04-11): la scheda resta via salvo un rifiuto vero; «già confermata» o nessuna
        // risposta in tempo valgono come fatto. La lista si rilegge dopo ogni esito.
        suspend fun proveOkRun(ids: String): Boolean {
            val id = runCatching { app.repo.command(CmdOp.PROVA, null, ids, result = "ok") }.getOrNull() ?: return false
            val r = kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
            app.repo.forget(id)
            val done = it.pixelbox.cmwatch.rules.ProveOk.done(r?.ok, r?.text)
            if (!done) toast(r?.text)
            scope.launch { readDecide() }
            return done
        }
        androidx.compose.runtime.SideEffect {
            provaOpenFn = { n -> provaOpen = n }
            waitOpenFn = { w -> waitOpen = w }
            provaOkFn = { n -> proveOkRun(n.toString()) }
            provaKoFn = { p, why -> decideRun(CmdOp.PROVA, p.id.toString(), "ko", null, null, why) }
        }
        val decideCmd: (CmdOp, String, String?, Int?, String?, String?) -> Unit = { op, arg, result, hours, reason, text -> scope.launch { decideRun(op, arg, result, hours, reason, text) } }
        val goScreen: (String) -> Unit = { s ->
            when (s) {
                "lavori" -> { open = null; tab = StartRoute.Tab.LAVORI }
                "queue" -> { queueSkip = null; queueOpen = true }
                "box-aspetta" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.WAITING
                "box-lavoro" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.BUSY
                "box-esiti" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.OUTCOMES
                "launch" -> launching = true
                "night" -> nightOpen = true
                "search" -> searchOpen = true
                "usage" -> goUsage()
                "settings", "homeorder" -> settingsOpen = true
                else -> { open = null; tab = StartRoute.Tab.OVERVIEW }
            }
        }
        // Il tocco conta: `device` lo mette il Repo. Dopo ogni tocco la pagina si rilegge.
        val touch: (String, String?) -> Unit = { action, value -> scope.launch {
            val id = runCatching { app.repo.command(CmdOp.PRIMA_RACCOLTA_AZIONE, null, null, action = action, value = value) }.getOrNull()
            val r = id?.let { x -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(x) }[x] } }
            if (r?.ok == false) toast(r.text)
            id?.let { x -> app.repo.forget(x) }
            readDecide()
        } }
        suspend fun contiAsk(op: CmdOp, mese: String?, project: String?): it.pixelbox.cmwatch.contract.CmdResult? {
            val id = runCatching { app.repo.command(op, null, mese, project = project) }.getOrNull() ?: return null
            val r = kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
            app.repo.forget(id)
            return r
        }
        val loadConti: suspend (String?, String?) -> Unit = { mese, project ->
            val r = contiAsk(CmdOp.CONTI, mese, project)
            val p = r?.takeIf { x -> x.ok }?.let { x -> runCatching { ContractJson.decodeConti(x.text) }.getOrNull() }
            if (p != null) { contiPage = p; contiFailed = false } else if (contiPage == null) contiFailed = true
        }
        val askDraft: suspend (String, String) -> Pair<Boolean, String>? = { mese, project -> contiAsk(CmdOp.CONTI_AZIONE, mese, project)?.let { r -> r.ok to r.text } }
        val contiOn = state?.ops?.contains("conti") == true
        LaunchedEffect(contiOn) { if (contiOn) loadConti(null, null) }
        // Il tocco conta: `device` lo mette il Repo. «Allinea» risponde con l'id del compito aperto.
        val act: (String, String?, String) -> Unit = { action, product, key -> scope.launch {
            val id = runCatching { app.repo.command(CmdOp.SEGUITI_AZIONE, null, null, action = action, product = product, key = key) }.getOrNull()
            val r = id?.let { x -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(x) }[x] } }
            toast(if (r == null) getString(R.string.seguiti_read_failed) else if (r.ok && action == "allinea") getString(R.string.seguiti_task_opened, r.text) else r.text)
            id?.let { x -> app.repo.forget(x) }
            readDecide()
        } }
        val proveKo: suspend (it.pixelbox.cmwatch.contract.ProveItem, String, android.net.Uri?) -> Boolean = { p, text, shot ->
            val ok = decideRun(CmdOp.PROVA, p.id.toString(), "ko", null, null, text)
            if (ok && shot != null) attachMany(it.pixelbox.cmwatch.rules.ContextActions.MASTER, listOf(shot), getString(R.string.prove_ko_shot_note, p.short ?: p.task), state?.share)
            ok
        }
        // app-allegati-carta-27-11: il + nel campo di risposta delle carte (Ti aspetta, Banco prova), solo con un relay che accetta allegati.
        // Gli allegati vanno, prima della risposta, alla sessione del compito della carta (AllegatiCarta.target), col titolo della carta.
        val cardAttach: (String?, String?, String) -> CardAttach? = { session, task, title ->
            state?.share?.let { sh ->
                CardAttach(sh.any, title) { uris -> cardFiles(it.pixelbox.cmwatch.rules.AllegatiCarta.target(session, task, state), uris, getString(R.string.card_attach_note, title), sh) }
            }
        }
        val proveAttach: (it.pixelbox.cmwatch.contract.ProveItem) -> CardAttach? = { p -> cardAttach(p.session, p.task, p.short ?: p.title ?: p.task) }
        val decApprove: (String, String?) -> Unit = { task, choice -> scope.launch {
            val also = state?.approvals?.firstOrNull { a -> a.task == task }?.let { a -> it.pixelbox.cmwatch.rules.OkInformato.also(a) }
            val id = runCatching { app.repo.command(CmdOp.APPROVE, null, task, it.pixelbox.cmwatch.rules.MasterService.approveText(""), choice = choice, also = also) }.getOrNull()
            val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
            android.widget.Toast.makeText(this@MainActivity, if (r?.ok == true) getString(R.string.approved) else r?.text ?: getString(R.string.approve_refused), android.widget.Toast.LENGTH_SHORT).show()
            readDecide()
        } }
        // Contratto 1.104: Procedi su una pausa, una scelta e Parliamone arrivano alla master come messaggio; Parliamone spiega senza eseguire.
        val decAsk: (String) -> Unit = { text -> sendPrompt(it.pixelbox.cmwatch.rules.ContextActions.MASTER, text) }
        val decDone: (it.pixelbox.cmwatch.contract.DecisionItem) -> Unit = { i ->
            val c = i.task?.let { t -> state?.commitments?.firstOrNull { x -> x.task == t } }
            if (i.kind == "needs_you") i.session?.let { n -> tapResult(scope, getString(R.string.tap_done), { scope.launch { kotlinx.coroutines.delay(1500); readDecide() } }) { app.repo.command(CmdOp.ATTENTION_DONE, null, n, kind = "needs_you", since = i.since) } }
            else c?.let { x -> sendPrompt(it.pixelbox.cmwatch.rules.ContextActions.MASTER, getString(R.string.lavori_done_prompt, x.paused?.reason ?: i.reason.orEmpty(), x.task)) }
        }
        // I corpi delle voci nuove, gli stessi delle pagine: si aprono sul posto nella home.
        @Composable fun Inline(key: String, content: @Composable () -> Unit) {
            androidx.compose.runtime.DisposableEffect(key) { inlineOpen.add(key); onDispose { inlineOpen.remove(key) } }
            content()
        }
        // Contratto 1.24: i file della chat si aprono dal telefono. Scaricati restano nella cache dell'app: un'immagine
        // compare come miniatura sotto il suo chip, gli altri file vanno all'app di sistema (Franz, 02/10 10:48).
        // Chiavi di `FileCache`: lo stesso percorso riscritto sul PC è un altro file.
        // Lo scaricamento vive nell'app (FileLoads, app-file-una-volta-sola-27-12): la schermata che si rifà ritrova quello in corso.
        val fileLocal = app.files.local
        val fileLoading = app.files.loading
        // app-condividi-subito-30-11: quanto è arrivato di un file (0-1) e il tasto toccato che aspetta la fine del suo arrivo.
        val fileProgress = app.files.progress
        val filePending = remember { mutableStateMapOf<String, FileAct>() }
        // I file che il PC dice spariti (app-file-mancante-24-11): segnati non disponibili, non si richiedono; al tocco l'avviso col nome.
        val fileGone = app.files.gone
        // Il file in memoria o sul disco se c'è, se no chiesto al PC; poi `ready` con il file locale e il suo tipo. Il disco
        // conta dal 12/10: chiusa e riaperta la conversazione, un video di 12 MB si riscaricava ogni volta.
        // `quiet`: l'anteprima che nasce da sola (10/10 09:54) non avvisa se il file non arriva.
        // `out`: il file esce dall'app (apri altrove, salva, copia, condividi) e serve com'è sul PC (app-firebase-leggero-28-12).
        val withFile: (String?, String, it.pixelbox.cmwatch.contract.TranscriptFile, Boolean, Boolean, (java.io.File, String?) -> Unit) -> Unit = { name, key, f, quiet, out, ready ->
            val known = if (out) app.files.original(key) else app.files.here(key)
            if (known != null) ready(known, f.mime)
            else if (key in fileGone) { if (!quiet) android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_gone_pc, it.pixelbox.cmwatch.rules.FileRefusal.name(f.path)), android.widget.Toast.LENGTH_LONG).show() }
            else {
                // Già in arrivo, da solo o per un tocco di prima: si aspetta lo stesso scaricamento, poi si agisce (app-condividi-subito-30-11).
                val coming = app.files.get(name, key, f, original = out)
                scope.launch {
                    val got = coming.await()
                    if (got is FileLoads.Got.Here) { ready(got.file, got.mime); return@launch }
                    filePending.remove(key)
                    when (val r = (got as FileLoads.Got.No).why) {
                        is it.pixelbox.cmwatch.data.Repo.Opened.Ok -> Unit
                        is it.pixelbox.cmwatch.data.Repo.Opened.Refused -> if (it.pixelbox.cmwatch.rules.FileRefusal.gone(r.reason)) {
                            if (!quiet) android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_gone_pc, it.pixelbox.cmwatch.rules.FileRefusal.name(f.path)), android.widget.Toast.LENGTH_LONG).show()
                        } else if (!quiet && r.fit && it.pixelbox.cmwatch.rules.FileRefusal.tooLarge(r.reason) != null) {
                            // app-file-originali-ricevuti-02-12 (contratto 1.171): oltre il limite il relay sa ridurla; la versione ridotta solo se la
                            // scegli, con «Ricevila ridotta». Arriva col suo nome in cache, accanto all'originale che non c'è, e il messaggio dice da quanto.
                            val big = it.pixelbox.cmwatch.rules.FileRefusal.tooLarge(r.reason)!!
                            val size = { b: Long -> android.text.format.Formatter.formatShortFileSize(this@MainActivity, b) }
                            if (askShrink(it.pixelbox.cmwatch.rules.FileRefusal.name(f.path), big.bytes, big.max ?: 0, incoming = true)) {
                                val small = app.files.get(name, key, f, fit = true).await()
                                if (small is FileLoads.Got.Here) {
                                    ready(small.file, small.mime)
                                    small.reducedFrom?.let { b -> android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_reduced_from, size(b)), android.widget.Toast.LENGTH_LONG).show() }
                                } else when (val no = (small as FileLoads.Got.No).why) {
                                    is it.pixelbox.cmwatch.data.Repo.Opened.Refused -> android.widget.Toast.makeText(this@MainActivity,
                                        it.pixelbox.cmwatch.rules.FileRefusal.cannotReduce(no.reason)?.takeIf { w -> w != it.pixelbox.cmwatch.rules.FileRefusal.Why.OTHER }?.let { w -> getString(R.string.file_cannot_reduce, getString(fitWhy(w))) }
                                            ?: getString(R.string.file_refused, no.reason), android.widget.Toast.LENGTH_LONG).show()
                                    else -> android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_failed), android.widget.Toast.LENGTH_LONG).show()
                                }
                            }
                        } else if (!quiet) {
                            // «too large: <byte>» in chiaro (Franz, 04/10 21:55): la misura del file e, se il PC lo dice, il limite.
                            val size = { b: Long -> android.text.format.Formatter.formatShortFileSize(this@MainActivity, b) }
                            val big = it.pixelbox.cmwatch.rules.FileRefusal.tooLarge(r.reason)
                            val msg = big?.let { b -> b.max?.let { m -> getString(R.string.file_refused_large_max, size(b.bytes), size(m)) } ?: getString(R.string.file_refused_large, size(b.bytes)) }
                                ?: getString(R.string.file_refused, r.reason)
                            android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_LONG).show()
                        }
                        it.pixelbox.cmwatch.data.Repo.Opened.Failed -> if (!quiet) android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_failed), android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        // I file delle richieste (contratto 1.137, app-scheda-scelta-12-11): le stesse vie dei file della chat, la cache sul disco e la fila
        // della sessione; uno dichiarato nella richiesta non ha sessione. Un'anteprima che il PC non dà resta segnata: la cornice lo dice e
        // ha il tasto per richiederla.
        val waitMissed = remember { androidx.compose.runtime.mutableStateListOf<String>() }
        val waitFileAsk: (it.pixelbox.cmwatch.contract.WaitFile) -> Unit = { f ->
            val key = it.pixelbox.cmwatch.rules.Scelta.fileKey(f)
            waitMissed.remove(key)
            withFile(f.session, key, it.pixelbox.cmwatch.rules.Scelta.transcriptFile(f), true, false) { _, _ -> }
            scope.launch {
                androidx.compose.runtime.snapshotFlow { key !in fileLoading }.first { gone -> gone }
                if (fileLocal[key] == null && key !in waitMissed) waitMissed.add(key)
            }
        }
        val waitFileOpen: (it.pixelbox.cmwatch.contract.WaitFile) -> Unit = { f ->
            withFile(f.session, it.pixelbox.cmwatch.rules.Scelta.fileKey(f), it.pixelbox.cmwatch.rules.Scelta.transcriptFile(f), false, true) { file, mime -> viewFile(file, mime) }
        }
        @Composable fun waitFiles() = it.pixelbox.cmwatch.mobile.ui.WaitFilesHost(fileLocal.toMap(), fileLoading.toSet(), waitMissed.toSet(), waitFileAsk, waitFileOpen)
        // Il risultato con quello che sa la pagina (didascalia, file, note): lo stato porta solo l'essenziale.
        val fullResult = { r: it.pixelbox.cmwatch.contract.ResultItem -> resultsPage?.groups?.flatMap { g -> g.items }?.firstOrNull { x -> x.id == r.id } ?: r }
        // Le anteprime dei documenti (contratto 1.136, app-anteprime-verifica-11-11): una lettura per versione, anche se più caselle la
        // chiedono insieme; poi la cache. Con un relay senza l'op `thumb` non si chiede niente e resta l'icona.
        val thumbCache = remember { mutableMapOf<String, it.pixelbox.cmwatch.contract.ThumbPreview?>() }
        val thumbFlying = remember { mutableMapOf<String, kotlinx.coroutines.Deferred<it.pixelbox.cmwatch.contract.ThumbPreview?>>() }
        val thumbOp = state?.ops?.contains("thumb") == true
        val guardare = it.pixelbox.cmwatch.mobile.ui.GuardareActions(
            preview = { r, ready ->
                val k = it.pixelbox.cmwatch.rules.Thumbs.key(r)
                when {
                    k in thumbCache -> ready(thumbCache[k])
                    thumbOp -> scope.launch {
                        val job = thumbFlying.getOrPut(k) { scope.async {
                            val x = it.pixelbox.cmwatch.rules.PatientRead.result(
                                send = { app.repo.command(CmdOp.THUMB, null, r.id) }, results = app.repo.resultsById, forget = { i -> app.repo.forget(i) }, giveUpOnRefusal = true,
                            )
                            x?.let { y -> it.pixelbox.cmwatch.rules.Thumbs.read(y.ok, y.text).also { p -> thumbCache[k] = p } }
                        } }
                        val p = job.await()
                        thumbFlying.remove(k)
                        ready(p)
                    }
                }
            },
            file = { r, f, quiet, ready ->
                val key = it.pixelbox.cmwatch.rules.FileCache.key(f, r.id)
                withFile(r.session.orEmpty(), key, f, quiet, false) { file, _ -> ready(file.path) }
                // A caricamento finito: il file (anche se lo stava già chiedendo la miniatura, e withFile non richiama), o null se non è
                // arrivato (rete, PC, file sparito): il visore lo dice invece di girare per sempre (app-bug-notte-03-11).
                scope.launch { androidx.compose.runtime.snapshotFlow { key in fileLoading }.first { loading -> !loading }; ready(fileLocal[key]) }
            },
            seen = { r -> scope.launch {
                val id = runCatching { app.repo.command(CmdOp.RESULT_SEEN, null, r.id) }.getOrNull()
                val x = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                id?.let { i -> app.repo.forget(i) }
                if (x?.ok != true) toast(x?.text ?: getString(R.string.file_failed))
                readResults()
            } },
            note = { r, text, pos -> scope.launch {
                val id = runCatching { app.repo.command(CmdOp.RESULT_NOTE, null, r.id, text = text, posS = pos) }.getOrNull()
                val x = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                id?.let { i -> app.repo.forget(i) }
                toast(x?.text ?: getString(R.string.file_failed))
                readResults()
            } },
            open = { r -> resultOpen = fullResult(r) },
            session = { name -> resultOpen = null; watchOpen = false; open = name },
            external = { r -> val f = it.pixelbox.cmwatch.rules.Guardare.main(r); withFile(r.session.orEmpty(), it.pixelbox.cmwatch.rules.FileCache.key(f, r.id), f, false, true) { file, mime -> viewFile(file, mime ?: f.mime) } },
            externalFile = { r, f -> withFile(r.session.orEmpty(), it.pixelbox.cmwatch.rules.FileCache.key(f, r.id), f, false, true) { file, mime -> viewFile(file, mime ?: f.mime) } },
        )
        // app-lavori-per-aree-27-12 (contratto 1.184): con un relay senza l'op `works` resta tutto com'era. Letture e regole stanno in
        // LavoriHost: Main è al limite dei 64 KB di un metodo, qui solo dove si va.
        lavori.sync(demo, pairingJson, state?.ops)
        LaunchedEffect(tab) { if (tab != StartRoute.Tab.LAVORI) lavori.sub = null }
        lavori.go = { g ->
            when (g) {
                is it.pixelbox.cmwatch.mobile.ui.LavoriHost.Go.File -> resultOpen = g.item
                is it.pixelbox.cmwatch.mobile.ui.LavoriHost.Go.All -> { watchSession = g.session; watchOpen = true }
                is it.pixelbox.cmwatch.mobile.ui.LavoriHost.Go.Chat -> searchFocus = g.session to ChatFeed.moment(g.at)
                is it.pixelbox.cmwatch.mobile.ui.LavoriHost.Go.Session -> {
                    // La master ha il suo foglio (app-lavori-insieme-28-12): si apre lì, sui suoi lavori.
                    val to = StartRoute.go(g.name, it.pixelbox.cmwatch.rules.ContextActions.masterTarget(state))
                    if (to.masterChat) { open = null; masterChat = true } else if (wide) saveCols(it.pixelbox.cmwatch.rules.Tablet.replace(tabletCols, g.name)) else open = g.name
                    tab = StartRoute.Tab.OVERVIEW
                }
            }
        }
        // Tocca a te dentro le sessioni (app-sessioni-compatte-06-11, Franz 06/11 20:25): le decisioni e le verifiche di una sessione
        // aperta stanno nella sua scheda; in Tocca a te resta solo quello che non è di una sessione aperta.
        val todoLive = liveNames.filter { n -> n != it.pixelbox.cmwatch.rules.ContextActions.MASTER }.toSet()
        val proveSession: (it.pixelbox.cmwatch.contract.ProveItem) -> String? = { p -> p.session ?: state?.commitments?.firstOrNull { c -> c.task == p.task }?.session }
        val decHome = decisionsPage?.let(it.pixelbox.cmwatch.rules.ProveFuse::withoutTests)
        val decOfSession: (it.pixelbox.cmwatch.contract.DecisionGroup) -> Boolean = { g -> g.items.any { i -> i.session != null && i.session in todoLive } }
        val proveWhere: ((String?) -> Boolean) -> it.pixelbox.cmwatch.contract.ProvePage? = { keep -> provePage?.let { p ->
            val gs = p.groups.map { g -> g.copy(prove = g.prove.filter { x -> keep(proveSession(x)) }) }.filter { g -> g.prove.isNotEmpty() }
            p.copy(groups = gs, n = gs.sumOf { g -> g.prove.size })
        } }
        val sessTodo: Map<String, Pair<Int, Int>> = if (uItems != null) it.pixelbox.cmwatch.rules.Attese.perSession(uItems).filterKeys { n -> n in todoLive } else sessTodoOf(decHome, provePage, todoLive, proveSession)
        val decNotNow: (String) -> Unit = { key -> decideCmd(CmdOp.DECISIONE, key, "not_now", 24, null, null) }
        val decDrop: (String, String) -> Unit = { key, reason -> decideCmd(CmdOp.DECISIONE, key, "drop", null, reason, null) }
        val sessionTodo: @Composable (String) -> Unit = { name ->
            if (uItems != null) it.pixelbox.cmwatch.mobile.ui.VoceListBody(uItems.filter { w -> w.session == name && !it.pixelbox.cmwatch.rules.Attese.isReply(w) }, now, "sessione-voci", { id -> waitOpen = id }, answerWait)
            else androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                val gs = decHome?.groups.orEmpty().filter { g -> g.items.any { i -> i.session == name } }
                if (gs.isNotEmpty()) it.pixelbox.cmwatch.mobile.ui.SessionDecisions(gs, decApprove, decDone, decNotNow, decDrop, decAsk)
                if ((sessTodo[name]?.second ?: 0) > 0) it.pixelbox.cmwatch.mobile.ui.DaProvareBody(proveWhere { x -> x == name }?.copy(ko = emptyList(), red = emptyList()), { tag -> app.updater.buildOf(tag) }, { ids -> proveOkRun(ids) }, proveKo, goScreen)
            }
        }
        // La testata di «Dalla master»: quello che Franz ha da fare fuori dalle sessioni aperte; i suggerimenti sono contesto.
        // La riga di una voce di «Per te», uguale nella sessione e in Dalla master (app-riall-2-viste-16-11): il tocco e il tasto principale.
        val perTeOpenVoce: (it.pixelbox.cmwatch.rules.PerTe.Voce) -> Unit = { v ->
            waitOpen = v.key
        }
        // Il tasto toccato: il principale, o quello di un'opzione (app-per-te-solo-scelte-26-12).
        val perTeMain: (it.pixelbox.cmwatch.rules.PerTe.Voce, it.pixelbox.cmwatch.rules.PerTe.Main?) -> Unit = { v, m ->
            val w = v.wait
            val a = m?.takeIf { x -> x.direct }?.let { x -> w.actions?.getOrNull(x.index) }
            when {
                a != null -> {
                    // app-tieni-premuto-28-11: dopo un ok o un Va a un tocco la riga esce a spunta disegnata (LEAVE_MS), non subito; se il PC ha
                    // già detto di no, non esce.
                    var settled = false
                    val t0 = System.currentTimeMillis()
                    if (m.tap) waitLeaving[w.id] = t0 + it.pixelbox.cmwatch.rules.TieniPremuto.LEAVE_MS
                    if (m.tap) scope.launch { kotlinx.coroutines.delay(it.pixelbox.cmwatch.rules.TieniPremuto.LEAVE_MS); if (!settled) perTeSent[v.key] = true } else perTeSent[v.key] = true
                    scope.launch {
                    // Dopo l'esito del PC le attese si rileggono; un rifiuto, o nessuna risposta, rimette la voce.
                    val sentId = runCatching { app.repo.commandOf(a, null) }.getOrNull()
                    val x = sentId?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                    if (x?.ok == true) {
                        // app-va-dopo-animazione-28-11: la rilettura a spunta finita, non a metà animazione.
                        if (m.tap) kotlinx.coroutines.delay((t0 + it.pixelbox.cmwatch.rules.TieniPremuto.LEAVE_MS - System.currentTimeMillis()).coerceAtLeast(0L))
                        readWaits(); waitRefresh { o -> o.id == w.id || (w.cardId != null && o.cardId == w.cardId) }
                        // app-va-riga-riappare-28-11 (Franz 28/11 14:14: dopo un «Va» la riga spariva, tornava e spariva di nuovo): la
                        // voce resta nascosta finché le attese non la tolgono, come sulla web (attese.svelte.ts), così una push o una
                        // rilettura col vecchio stato non la rimette; al massimo PER_TE_HOLD_MS.
                        kotlinx.coroutines.withTimeoutOrNull(PER_TE_HOLD_MS) { androidx.compose.runtime.snapshotFlow { waitOthers.any { o -> o.id == w.id } }.first { here -> !here } }
                    } else toast(x?.text)
                    settled = true
                    perTeSent.remove(v.key)
                } }
                else -> waitOpen = v.key
            }
        }
        // app-standby-per-te-26-11 (contratto 1.163): i compiti messi da parte col tasto «Stand by» della loro carta, in fondo a «Per te».
        // «Riprendi» toglie la riga subito; un rifiuto, o nessuna risposta, la rimette e lo dice. Ripreso davvero, lo stato lo toglie
        // dall'elenco e le attese rilette lo rimettono in «Per te».
        val standbyGone = remember { androidx.compose.runtime.mutableStateListOf<String>() }
        val standbyItems = it.pixelbox.cmwatch.rules.StandBy.items(state?.commitments, standbyGone.toSet())
        androidx.compose.runtime.LaunchedEffect(state?.commitments) {
            val live = it.pixelbox.cmwatch.rules.StandBy.items(state?.commitments).map { x -> x.task }.toSet()
            standbyGone.retainAll(live)
        }
        val resumeStandby: (String) -> Unit = { task ->
            if (task !in standbyGone) standbyGone += task
            scope.launch {
                val sentId = runCatching { app.repo.standby(task, false) }.getOrNull()
                val x = sentId?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                if (x?.ok == true) readWaits() else { standbyGone.remove(task); toast(x?.text) }
            }
        }
        // Dalla master per sessione (direzione A): le stesse righe di «Per te», e il numero della sezione sono queste righe. Aperta da sola
        // quando una voce aspetta la persona, chiusa a mano finché non ne arriva una nuova, come «Per te» nella sessione (Riquadri).
        val perTeGroups = if (uItems != null) it.pixelbox.cmwatch.rules.PerTe.groupsOf(waitOthers, perTeSent.keys) else emptyList()
        val perTeRows = perTeGroups.sumOf { g -> g.voci.size }
        val perTeWaitingNow by androidx.compose.runtime.rememberUpdatedState(perTeGroups.flatMap { g -> it.pixelbox.cmwatch.rules.PerTe.waitingKeys(g.voci) })
        val perTeOpenState = remember(sessionBoxes) {
            object : androidx.compose.runtime.MutableState<Boolean> {
                override var value: Boolean
                    get() = sessionBoxes.isOpen(PER_TE_HOME, it.pixelbox.cmwatch.rules.Riquadri.Kind.PERTE, perTeWaitingNow)
                    set(x) { if (x != value) sessionBoxes.toggle(PER_TE_HOME, it.pixelbox.cmwatch.rules.Riquadri.Kind.PERTE, perTeWaitingNow) }
                override fun component1(): Boolean = value
                override fun component2(): (Boolean) -> Unit = { x -> value = x }
            }
        }
        // «anche in Dalla master ›»: sul telefono la home, con Dalla master aperta e il gruppo in vista; sul tablet la home accanto.
        val toMaster: (String) -> Unit = { name -> if (!wide) open = null; homeFolds.focusPerTe(name) }
        val masterTodo = if (uItems != null) perTeRows else ((decHome?.groups.orEmpty().count { g -> !decOfSession(g) }) + (proveWhere { x -> x == null || x !in todoLive }?.n ?: 0) + (if (state?.primaRaccolta != null) 1 else 0))
        val sectionBodies: Map<String, @Composable () -> Unit> = mapOf(
            "rendiconti" to { it.pixelbox.cmwatch.mobile.ui.RendicontiBody(contiPage, contiFailed, { m, p -> scope.launch { loadConti(m, p) } }, askDraft) },
            "pagella" to { contiPage?.pagella?.let { p -> it.pixelbox.cmwatch.mobile.ui.PagellaBody(p) } },
            "da_guardare" to { Inline("da_guardare") { it.pixelbox.cmwatch.mobile.ui.GuardareBody(state?.results?.items.orEmpty().map(fullResult), guardare) { watchSession = null; watchOpen = true } } },
            "prima_raccolta" to { Inline("prima_raccolta") { it.pixelbox.cmwatch.mobile.ui.PrimaRaccoltaBody(primaPage, touch, goScreen) { featuresOpen = true } } },
            "seguiti" to { Inline("seguiti") { it.pixelbox.cmwatch.mobile.ui.SeguitiBody(seguitiPage, seguitiFailed, act, { open = null; tab = StartRoute.Tab.LAVORI }, { open = null; masterChat = true }) } },
            // Contratto 1.107: sopra il banco, le prove che aspettano Franz fuse nella pre-release più nuova (app-sezioni-accorpate-03-11).
            "prove" to { Inline("prove") { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                // app-per-te-solo-scelte-26-12: con la lista unica le prove stanno in «Per te»; qui, «Risultati», solo i lavori non visti.
                if (uItems == null) {
                decisionsPage?.let { p -> it.pixelbox.cmwatch.mobile.ui.ProveFuseBody(it.pixelbox.cmwatch.rules.ProveFuse.cards(p), { keys -> keys.map { k -> decideRun(CmdOp.DECISIONE, k, "provato", null, null, null) }.all { ok -> ok } }, { k, why -> decideRun(CmdOp.DECISIONE, k, "non_va", null, why, null) }) }
                // app-verifica-vuota-16-11: le prove delle sessioni aperte stanno nelle loro schede; qui una riga per sessione che porta lì, come
                // il web dal 12/11 (app-verifica-conto-elenco-12-11). «Niente da provare» solo se nemmeno le sessioni ne hanno.
                val ver = provePage?.let { p -> it.pixelbox.cmwatch.rules.ToccaRules.verifica(p, proveSession, todoLive) }
                if (state?.prove?.let { p -> p.n + p.ko + p.red > 0 } == true && (ver == null || !ver.outsideEmpty || ver.inSessions.isEmpty())) it.pixelbox.cmwatch.mobile.ui.DaProvareBody(ver?.outside, { tag -> app.updater.buildOf(tag) }, { ids -> proveOkRun(ids) }, proveKo, goScreen, onWait = { w -> waitOpen = w }, attach = proveAttach)
                ver?.inSessions?.forEach { r -> it.pixelbox.cmwatch.mobile.ui.ProveInSessionRow(r.session, r.n) { homeFolds.openCard(r.session) } }
                // Verifica porta anche i lavori consegnati da guardare (app-tocca-sezioni-06-11).
                }
                if ((state?.results?.nUnseen ?: 0) > 0) Inline("da_guardare") { it.pixelbox.cmwatch.mobile.ui.GuardareBody(state?.results?.items.orEmpty().map(fullResult), guardare) { watchSession = null; watchOpen = true } }
            } } },
            // Prima raccolta sta dentro Decidi finché c'è (app-sezioni-accorpate-03-11, scelta A).
            "decisioni" to { Inline("decisioni") { androidx.compose.foundation.layout.Column {
                if (uItems != null) it.pixelbox.cmwatch.mobile.ui.PerTeGroupsBody(
                    perTeGroups, now, if (!wide) emptySet() else if (tabletCols.size == 1) tabletCols.toSet() else setOfNotNull(homeFolds.perTeFocus?.session?.takeIf { n -> n in tabletCols }),
                    homeFolds.perTeFocus, onSession = { n -> if (wide) saveCols(it.pixelbox.cmwatch.rules.Tablet.replace(tabletCols, n)) else open = n }, onOpen = perTeOpenVoce, onMain = perTeMain,
                    standby = standbyItems, canResume = it.pixelbox.cmwatch.rules.StandBy.canResume(state?.ops), onResume = resumeStandby,
                ) else {
                if (state?.primaRaccolta != null) it.pixelbox.cmwatch.mobile.ui.PrimaRaccoltaBody(primaPage, touch, goScreen) { featuresOpen = true }
                if ((state?.decisions?.n ?: 0) > 0) it.pixelbox.cmwatch.mobile.ui.CinqueMinutiBody(decHome?.let { p -> p.copy(groups = p.groups.filterNot(decOfSession)) }, decApprove, decDone, decNotNow, decDrop, onAsk = decAsk, rows = true, onWait = { w -> waitOpen = w })
                }
            } } },
        )
        resultOpen?.let { r ->
            it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.ResultViewer(fullResult(r), guardare, onBack = { resultOpen = null }) }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { resultOpen = null }
            return
        }
        if (watchOpen) {
            it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.WatchPage(lavori, state, resultsPage, resultsFailed, watchSession, guardare, onBack = { watchOpen = false }) }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { watchOpen = false }
            return
        }
        if (proveOpen) {
            // app-verifica-file-prova-12-11: le immagini e i documenti delle prove si chiedono al PC solo col fornitore dei file.
            it.pixelbox.cmwatch.mobile.ui.PageIn { androidx.compose.runtime.CompositionLocalProvider(it.pixelbox.cmwatch.mobile.ui.LocalWaitFiles provides waitFiles()) { it.pixelbox.cmwatch.mobile.ui.DaProvareScreen(provePage, { tag -> app.updater.buildOf(tag) }, onBack = { proveOpen = false; proveFocus = null },
                onOk = { ids -> proveOkRun(ids) },
                onKo = proveKo,
                onScreen = { s -> proveOpen = false; proveFocus = null; goScreen(s) }, focus = proveFocus, attach = proveAttach) } }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { proveOpen = false; proveFocus = null }
            return
        }
        if (primaOpen) {
            it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.PrimaRaccoltaScreen(primaPage, onBack = { primaOpen = false }, onTouch = touch,
                onScreen = { s -> primaOpen = false; goScreen(s) }, onFeatures = { primaOpen = false; featuresOpen = true }) }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { primaOpen = false }
            return
        }
        if (seguitiOpen) {
            it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.SeguitiScreen(seguitiPage, seguitiFailed, onBack = { seguitiOpen = false }, onAction = act,
                onLavori = { seguitiOpen = false; open = null; tab = StartRoute.Tab.LAVORI },
                onMaster = { seguitiOpen = false; open = null; masterChat = true }) }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { seguitiOpen = false }
            return
        }
        // La scheda «Ti aspetta»: sul telefono una pagina, sul tablet nella colonna di destra, larga (mockup approvato il 07/11 alle 21:04).
        val waitPage: @Composable (String, Boolean) -> Unit = { wid, wideNow ->
            // app-attesa-caricamento-17-11: subito la voce che l'app ha già nell'elenco; i dettagli del PC arrivano dopo.
            val full = waitItem?.takeIf { x -> x.id == wid }
            // app-pubblica-avanzamento-27-12: dopo «Pubblica» la scheda resta, con la voce com'era.
            val pub = it.pixelbox.cmwatch.mobile.ui.rememberExitWatch(wid)
            val item = pub.held ?: it.pixelbox.cmwatch.rules.TiAspetta.waitShown(wid, full, waitOthers, waitGone)
            val mark = if (pub.went) null else it.pixelbox.cmwatch.rules.TiAspetta.waitLoad(full != null, waitFailed, waitGone, waitSlow)
            // app-attesa-dopo-scelta-17-11: fuori dalla scheda verso la home, chiuse le pagine sotto (la coda «Ti aspettano» restava vuota).
            val home = { waitOpen = null; settingsOpen = false; searchOpen = false; queueOpen = false; boxOpen = null; tab = StartRoute.Tab.OVERVIEW; open = null }
            // Dopo una risposta una riga con quello che è partito e a chi, poi la sessione della voce, o la home (TiAspetta.afterAnswer).
            val leave = { what: String?, to: String? ->
                val live = { n: String -> state?.sessions?.any { x -> x.name == n && x.state != SessionState.GONE } == true }
                val after = it.pixelbox.cmwatch.rules.TiAspetta.afterAnswer(item?.session, what.orEmpty(), to, live)
                android.widget.Toast.makeText(this@MainActivity, if (what != null) getString(R.string.wait_sent_to, after.what, after.to) else getString(R.string.wait_sent_generic, after.to), android.widget.Toast.LENGTH_LONG).show()
                if (waitOpen == wid) { home(); after.session?.let { n -> open = n } }
            }
            val answer = it.pixelbox.cmwatch.mobile.ui.WaitAnswer { leave(null, null) }
            // Dopo l'esito del PC le schede compatte di questa richiesta (chat, home) si rileggono: «Scelto B» al posto di «Da scegliere».
            val send: (it.pixelbox.cmwatch.contract.WaitAction, String?) -> Unit = { a, written ->
                // app-riall-1-dati-16-11: la voce esce subito da ogni vista; se il PC rifiuta, torna.
                item?.let { x -> perTeSent[x.id] = true }
                val stays = item != null && it.pixelbox.cmwatch.rules.Uscita.follows(item, item.actions.orEmpty().indexOf(a))
                if (item != null && stays) pub.start(item, now)
                scope.launch {
                    val sentId = runCatching { app.repo.commandOf(a, written, item?.let(it.pixelbox.cmwatch.rules.TiAspetta::alsoIds).orEmpty()) }.getOrNull()
                    if (sentId == null) { item?.let { x -> perTeSent.remove(x.id) }; pub.stop() }
                    if (sentId != null && item != null) {
                        val res = kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(sentId) }[sentId] }
                        if (res?.ok != true) { perTeSent.remove(item.id); pub.stop() }
                        waitRefresh { w -> w.id == item.id || (item.cardId != null && w.cardId == item.cardId) }
                    }
                }
                val what = it.pixelbox.cmwatch.rules.TiAspetta.sentWhat(a.label, if (a.textField != null) written else null)
                val to = it.pixelbox.cmwatch.rules.TiAspetta.cmdSession(a)
                // app-tieni-premuto-28-11: dopo un ok o un Va a un tocco la carta esce a spunta disegnata (LEAVE_MS), non subito.
                val tap = item?.let { x -> x.actions?.indexOf(a)?.takeIf { i -> i >= 0 }?.let { i -> it.pixelbox.cmwatch.rules.TieniPremuto.placeOf(x, i) } }
                    ?.let { p -> it.pixelbox.cmwatch.rules.TieniPremuto.modeOf(p) == it.pixelbox.cmwatch.rules.TieniPremuto.Mode.TAP } == true
                if (stays) Unit else if (tap) scope.launch { kotlinx.coroutines.delay(it.pixelbox.cmwatch.rules.TieniPremuto.LEAVE_MS); leave(what, to) } else leave(what, to)
            }
            // Contratto 1.159 (app-silenzio-assenso-23-11): «Dai per risolto se tace» e «Annulla» mandano l'op `silence` sul compito della
            // voce e aspettano l'esito; poi la voce si rilegge, così Per te e Dalla master hanno la data.
            val silence: (suspend (String) -> it.pixelbox.cmwatch.contract.CmdResult?)? = item?.task?.takeIf { state?.ops?.contains("silence") == true }?.let { task -> { text: String ->
                val id = runCatching { app.repo.command(CmdOp.SILENCE, null, task, text) }.getOrNull()
                val r = id?.let { x -> kotlinx.coroutines.withTimeoutOrNull(30_000) { app.repo.resultsById.first { m -> m.containsKey(x) }[x] } }
                id?.let { x -> app.repo.forget(x) }
                if (r?.ok == true) waitRefresh { w -> w.id == item.id }
                r
            } }
            val choice = item != null && item.actions != null && it.pixelbox.cmwatch.rules.Scelta.isChoice(item)
            val outcome = item?.let { x -> it.pixelbox.cmwatch.rules.Scelta.outcomeOf(x) }
            val bar = pub.bar(item, state?.exits, now)
            val sentTitle = pub.title(choice)
            val doneTitle = sentTitle?.first ?: when (outcome?.state) {
                null, it.pixelbox.cmwatch.rules.Scelta.State.OPEN -> null
                it.pixelbox.cmwatch.rules.Scelta.State.CHOSEN -> getString(R.string.scelta_done_chosen)
                it.pixelbox.cmwatch.rules.Scelta.State.APPROVED -> getString(R.string.scelta_approved)
                it.pixelbox.cmwatch.rules.Scelta.State.REDO -> getString(R.string.scelta_redo)
                it.pixelbox.cmwatch.rules.Scelta.State.CLOSED -> getString(R.string.scelta_closed)
                it.pixelbox.cmwatch.rules.Scelta.State.SILENCE -> getString(R.string.scelta_done_silence)
            }
            val doneSub = if (doneTitle == null) null else sentTitle?.second ?: outcome?.at?.let { at -> listOfNotNull(getString(R.string.scelta_answered, it.pixelbox.cmwatch.mobile.ui.sceltaWhen(at)), outcome.by).joinToString(" · ") } ?: ""
            androidx.compose.runtime.CompositionLocalProvider(it.pixelbox.cmwatch.mobile.ui.LocalWaitFiles provides waitFiles()) { run {
                if (item == null) it.pixelbox.cmwatch.mobile.ui.TiAspettaEmpty(
                    getString(if (waitGone) R.string.ti_aspetta_gone else if (waitFailed) R.string.ti_aspetta_failed else if (waitSlow) R.string.ti_aspetta_slow else R.string.ti_aspetta_loading),
                    wide = wideNow, onHome = home, loading = mark == it.pixelbox.cmwatch.rules.TiAspetta.Load.DETAILS,
                    onRetry = if (mark == it.pixelbox.cmwatch.rules.TiAspetta.Load.SLOW || mark == it.pixelbox.cmwatch.rules.TiAspetta.Load.FAILED) ({ waitTry += 1 }) else null,
                ) { waitOpen = null }
                else it.pixelbox.cmwatch.mobile.ui.TiAspettaPage(
                    it.pixelbox.cmwatch.rules.TiAspetta.pageOf(item, waitOthers), now, wide = wideNow, onBack = { waitOpen = null },
                    stack = choice, title = doneTitle, sub = doneSub, onHome = home,
                    load = mark, onRetry = { waitTry += 1 }, onSession = item.session?.let { n -> { home(); open = n } },
                    // «Apri nella trascrizione»: la sessione e la voce, come un risultato della ricerca; una sessione chiusa col suo id.
                    onJump = { src ->
                        src.entry?.let { e ->
                            val live = state?.sessions?.any { x -> x.name == src.session && x.state != SessionState.GONE } == true
                            val sid = item.msg?.sessionId
                            waitOpen = null
                            if (!live && sid != null) { sidOf[src.session] = sid; tab = StartRoute.Tab.OVERVIEW }
                            open = src.session; searchFocus = src.session to e
                        }
                    },
                    onOther = { k -> waitOpen = k },
                ) {
                    // La carta che l'app ha già, trovata col wid: le decisioni del registro e le verifiche; le domande nate in chat coi loro tasti.
                    val groups = decisionsPage?.groups.orEmpty().filter { g -> g.items.any { i -> i.wid == item.id } }
                    val prove = provePage?.let { p ->
                        val gs = p.groups.map { g -> g.copy(prove = g.prove.filter { x -> x.wid == item.id }) }.filter { g -> g.prove.isNotEmpty() }
                        p.copy(groups = gs, n = gs.sumOf { g -> g.prove.size }, ko = emptyList(), red = emptyList())
                    }?.takeIf { p -> p.groups.isNotEmpty() }
                    // Contratto 1.131: i tasti del relay per ogni carta; senza `actions` (un relay di prima) la carta che l'app ha già.
                    // app-allegati-carta-27-11: il + nel campo di un tasto, con gli allegati verso la sessione del compito della carta.
                    val attachHere = cardAttach(item.session, item.task, item.title?.takeIf { t -> t.isNotBlank() } ?: item.text)
                    when {
                        // Contratto 1.137: una scelta ha la sua scheda, con le immagini delle opzioni, «Nessuna, rifare» e i giri.
                        choice -> it.pixelbox.cmwatch.mobile.ui.SceltaAperta(item, it.pixelbox.cmwatch.mobile.ui.waitRows(item), attach = attachHere, exit = bar, went = pub.went) { i, written -> item.actions?.getOrNull(i)?.let { a -> send(a, written) } }
                        item.actions != null -> it.pixelbox.cmwatch.mobile.ui.WaitCardBody(item, state?.ops, now, silence, attach = attachHere, exit = bar, went = pub.went, onSend = send)
                        groups.isNotEmpty() -> it.pixelbox.cmwatch.mobile.ui.SessionDecisions(groups, answer.two(decApprove), answer.one(decDone), answer.one(decNotNow), answer.two(decDrop), decAsk)
                        prove != null -> it.pixelbox.cmwatch.mobile.ui.DaProvareBody(prove, { tag -> app.updater.buildOf(tag) }, answer.taken<String> { ids -> proveOkRun(ids) }, answer.taken(proveKo), goScreen, attach = proveAttach)
                        // Contratto 1.131: i tasti del relay, ognuno col suo comando già pronto.
                        else -> it.pixelbox.cmwatch.mobile.ui.WaitCardBody(item, state?.ops, now, silence, attach = attachHere, exit = bar, went = pub.went, onSend = send)
                    }
                }
            } }
        }
        if (!wide) waitOpen?.let { wid ->
            it.pixelbox.cmwatch.mobile.ui.PageIn { waitPage(wid, false) }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { waitOpen = null }
            return
        }
        // La scheda di un monitoraggio: Ferma, Chiedi alla master e Modifica degli avvisi passano dalla chat della master, col testo
        // già scritto nel campo, finché il contratto non porta i comandi (app-monitoraggi-09-11).
        val monitorRefreshUi = it.pixelbox.cmwatch.mobile.ui.MonitorRefreshUi(snap.state?.ops, now, monitorAsked.toSet(), monitorFailed.toMap(), refreshMonitor)
        val monitorPage: @Composable (it.pixelbox.cmwatch.contract.MonitorCard, Boolean) -> Unit = { m, wideNow ->
            androidx.compose.runtime.CompositionLocalProvider(it.pixelbox.cmwatch.mobile.ui.LocalMonitorRefresh provides monitorRefreshUi) {
            it.pixelbox.cmwatch.mobile.ui.MonitorPage(
                m, wideNow, onBack = { monitorOpen = null },
                onStop = { monitorOpen = null; talkDraft = getString(R.string.monitor_stop_draft, m.title) },
                onAsk = { monitorOpen = null; talkDraft = getString(R.string.monitor_ask_draft, m.title) },
                onEditAlerts = { monitorOpen = null; talkDraft = getString(R.string.monitor_alerts_draft, m.title) },
            )
            }
        }
        val monitorShown = monitorOpen?.let { id -> monitorsNow?.firstOrNull { m -> m.id == id } ?: monitorOne?.takeIf { m -> m.id == id } }
        if (!wide) monitorShown?.let { m ->
            it.pixelbox.cmwatch.mobile.ui.PageIn { monitorPage(m, false) }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { monitorOpen = null }
            return
        }
        // La scheda di una prova (app-prova-link-10-11): a tutto schermo anche sul tablet, da un link nel testo; ancora da provare, il
        // tasto apre Verifica, dove si risponde.
        provaOpen?.let { n ->
            it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.ProvaPage(n, provaRead, false, onBack = { provaOpen = null }, onVerify = { provaOpen = null; proveOpen = true }) }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { provaOpen = null }
            return
        }
        if (decisionsOpen) {
            it.pixelbox.cmwatch.mobile.ui.PageIn { it.pixelbox.cmwatch.mobile.ui.CinqueMinutiScreen(decisionsPage, onBack = { decisionsOpen = false },
                onApprove = decApprove,
                onDone = decDone,
                onNotNow = { key -> decideCmd(CmdOp.DECISIONE, key, "not_now", 24, null, null) },
                onDrop = { key, reason -> decideCmd(CmdOp.DECISIONE, key, "drop", null, reason, null) },
                onAsk = decAsk,
            ) }
            it.pixelbox.cmwatch.mobile.ui.PageBackHandler { decisionsOpen = false }
            return
        }
        // Contratto 1.83: la risposta a un server MCP. La scheda sparisce subito e torna solo se il relay rifiuta, col motivo.
        val elicitSent = remember { mutableStateListOf<String>() }
        val answerElicit: (it.pixelbox.cmwatch.contract.Elicitation, String, Map<String, String?>) -> Unit = { e, action, values -> elicitSent.add(e.id); scope.launch {
            val id = runCatching { app.repo.elicit(e, action, values) }.getOrNull()
            val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
            if (r?.ok == true) android.widget.Toast.makeText(this@MainActivity, getString(R.string.elicit_answered), android.widget.Toast.LENGTH_SHORT).show()
            else { elicitSent.remove(e.id); android.widget.Toast.makeText(this@MainActivity, r?.text ?: getString(R.string.elicit_refused), android.widget.Toast.LENGTH_LONG).show() }
        } }
        // Contratto 1.84 (scheda A): la voce sparisce subito e torna solo se il relay rifiuta.
        val sugDone = remember { mutableStateListOf<String>() }
        // «Parliamone» (Franz 25/10 07:36; contratto 1.88): l'op suggestion con discuss, così il registro la vede; la voce resta
        // per Accetta. Se il relay non la prende, il prompt fisso di prima alla master.
        val answerSuggestion: (it.pixelbox.cmwatch.contract.Suggestion, String, String?) -> Unit = { sg, action, choice ->
            // Contratto 1.172: per una nota «Heads up» il relay manda Parliamone e Accetta alla sua sessione; Parliamone apre quella.
            val to = it.pixelbox.cmwatch.rules.Suggestions.who(sg)
            if (action == "discuss") {
            if (to != null) open = to else { open = null; masterChat = true }
            scope.launch {
                val id = runCatching { app.repo.suggestion(sg.id, "discuss") }.getOrNull()
                val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
                if (r?.ok != true && to != null) android.widget.Toast.makeText(this@MainActivity, r?.text ?: getString(R.string.sug_refused), android.widget.Toast.LENGTH_LONG).show()
                else if (r?.ok != true) sendPrompt(it.pixelbox.cmwatch.rules.ContextActions.MASTER, getString(R.string.sug_discuss_prompt, sg.text.trim().let { x -> if (x.endsWith('.') || x.endsWith('?') || x.endsWith('!')) x else "$x." }))
            }
        } else { sugDone.add(sg.id)
            // Voce 4 di app-animazioni-seconde-26-11: Non ora e Mai partono dopo 5 s, con «Annulla» che rimette la voce.
            val go: () -> Unit = { scope.launch {
            // Scarta della fascia in cima alla home (app-avvisi-posizione-02-12) è «never» per il relay, con l'Annulla che dice «Scartato».
            val id = runCatching { app.repo.suggestion(sg.id, if (action == "discard") "never" else action, choice) }.getOrNull()
            val r = id?.let { kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(it) }[it] } }
            if (r?.ok == true) android.widget.Toast.makeText(this@MainActivity, when {
                to != null && (action == "accept" || action == "choose") -> getString(if (it.pixelbox.cmwatch.rules.Preposition.ad(to)) R.string.sug_sent_to_ad else R.string.sug_sent_to, to)
                else -> getString(when (action) { "accept", "choose" -> R.string.sug_sent; "later" -> R.string.sug_hidden; else -> R.string.sug_never_done })
            }, android.widget.Toast.LENGTH_SHORT).show()
            else { sugDone.remove(sg.id); android.widget.Toast.makeText(this@MainActivity, r?.text ?: getString(R.string.sug_refused), android.widget.Toast.LENGTH_LONG).show() }
        } }
            if (action == "later" || action == "never" || action == "discard") it.pixelbox.cmwatch.mobile.ui.Undo.later(scope, getString(when (action) { "later" -> R.string.undo_later; "discard" -> R.string.undo_discard; else -> R.string.undo_never }, sg.text.trim().lineSequence().first()), go) { sugDone.remove(sg.id) }
            else go()
        } }
        val doneForPerson: (it.pixelbox.cmwatch.contract.Commitment) -> Unit = { c ->
            it.pixelbox.cmwatch.rules.ContextActions.master(state)?.name?.let { m -> sendPrompt(m, getString(R.string.lavori_done_prompt, c.paused?.reason.orEmpty(), c.task)) }
        }
        // Contratto 1.77: il blocco Fatto dall'op `done`, una pagina per giorno. Oggi appena il relay offre l'op (la riga di home
        // conta «fatto oggi» da lì, come il blocco) e di nuovo a ogni cambio di scheda; un giorno prima al tocco.
        var donePages by remember { mutableStateOf(mapOf<String, it.pixelbox.cmwatch.contract.DonePage>()) }
        var doneId by remember { mutableStateOf<String?>(null) }
        val canDone = state?.ops?.contains("done") == true
        val askDone: (String?) -> Unit = { day -> scope.launch { doneId?.let { app.repo.forget(it) }; doneId = runCatching { app.repo.command(CmdOp.DONE, null, day) }.getOrNull() } }
        val doneResult = doneId?.let { results[it] }
        LaunchedEffect(doneResult) {
            doneResult?.takeIf { it.ok }?.let { r -> runCatching { ContractJson.decodeDone(r.text) }.getOrNull()?.let { pg -> donePages = donePages + (pg.date to pg) } }
        }
        LaunchedEffect(tab, canDone) { if (canDone) askDone(null) }
        val lavoriZone = java.time.ZoneId.systemDefault()
        val lavoriToday = java.time.LocalDate.now(lavoriZone)
        val lavoriForYou = remember(stateShown, agenda, now) { stateShown?.takeIf { it.commitments != null || agenda != null }?.let { st -> it.pixelbox.cmwatch.rules.Lavori.forYou(st, agenda, now, lavoriToday) } }
        val lavoriLine = remember(state, agenda, now, events, donePages) { state?.let { st -> lavoriLineOf(st, events, donePages, lavoriZone, lavoriToday) } }
        val lavoriCount = remember(state, agenda, now) { state?.let { st -> it.pixelbox.cmwatch.rules.Lavori.inProgress(st, agenda, now, lavoriZone, lavoriToday).total.takeIf { n -> n > 0 } } }
        val lavoriSlot = remember(state, agenda, now) { state?.let { st -> it.pixelbox.cmwatch.rules.SlotInfo.lavori(it.pixelbox.cmwatch.rules.Lavori.inProgress(st, agenda, now, lavoriZone, lavoriToday)) } }
        // Il menu unico della sessione (app-menu-sessione-03-11): i numeri di Tocca a te dalle pagine già lette, dove porta ogni voce,
        // e Riparti pulito (handoff col comando della sessione, poi /clear a turno finito, come il foglio del contesto).
        val mineOf: (String) -> it.pixelbox.cmwatch.rules.SessionMenu.Mine = { n ->
            state?.let { st0 -> it.pixelbox.cmwatch.rules.SessionMenu.mine(st0, n, provePage, decisionsPage, seguitiPage) } ?: it.pixelbox.cmwatch.rules.SessionMenu.Mine()
        }
        val openMine: (String, it.pixelbox.cmwatch.rules.SessionMenu.Kind) -> Unit = { n, k ->
            when (k) {
                // Con la lista unica (app-riall-3-doppioni-16-11) prove e decisioni della sessione stanno nel suo «Per te»: la sessione si apre con lui.
                it.pixelbox.cmwatch.rules.SessionMenu.Kind.PROVE, it.pixelbox.cmwatch.rules.SessionMenu.Kind.DECIDI -> if (uItems != null) {
                    val w = perTeGroups.firstOrNull { g -> g.session == n }?.voci?.let(it.pixelbox.cmwatch.rules.PerTe::waitingKeys).orEmpty()
                    if (!sessionBoxes.isOpen(n, it.pixelbox.cmwatch.rules.Riquadri.Kind.PERTE, w)) sessionBoxes.toggle(n, it.pixelbox.cmwatch.rules.Riquadri.Kind.PERTE, w)
                    if (!wide) open = n else if (n !in tabletCols) saveCols(it.pixelbox.cmwatch.rules.Tablet.replace(tabletCols, n))
                } else if (k == it.pixelbox.cmwatch.rules.SessionMenu.Kind.PROVE) proveOpen = true else decisionsOpen = true
                it.pixelbox.cmwatch.rules.SessionMenu.Kind.GUARDA -> { watchSession = n; watchOpen = true }
                it.pixelbox.cmwatch.rules.SessionMenu.Kind.SEGUITI -> seguitiOpen = true
                else -> Unit
            }
        }
        val restartClean: (String) -> Unit = handoffHome
        val forYouAction: (it.pixelbox.cmwatch.rules.MasterHome.Row) -> Unit = { row ->
            when (row.kind) {
                // Variante 3 (02/10 21:11): la riga si apre sul posto; «Apri la conversazione» porta alla sessione.
                it.pixelbox.cmwatch.rules.MasterHome.Kind.QUESTION -> { open = row.session }
                it.pixelbox.cmwatch.rules.MasterHome.Kind.FINISHED -> { row.key?.let(markRead); open = row.session }
                // Il tasto della riga dice «Handoff, poi /clear»: anche qui il /clear a turno finito, come dal menu (app-tasti-riscontro-20-11).
                it.pixelbox.cmwatch.rules.MasterHome.Kind.CONTEXT -> row.session?.let(handoffHome)
                it.pixelbox.cmwatch.rules.MasterHome.Kind.NIGHT_REPORT -> { row.detail?.let { speech.toggle(it) }; row.key?.let(markRead) }
                it.pixelbox.cmwatch.rules.MasterHome.Kind.NIGHT -> nightAdding = true
                it.pixelbox.cmwatch.rules.MasterHome.Kind.NEXT_STEP -> {
                    val text = row.detail.orEmpty()
                    val n = row.session
                    markRead(it.pixelbox.cmwatch.rules.MasterHome.nextKey(row.title, text))
                    // Con la coda senza rete piena il comando si rifiuta: niente chiusura dell'app (revisione finale 02/10).
                    if (n != null) sendPrompt(n, text) else row.project?.let { p -> tapResult(scope, getString(R.string.tap_launched, p)) { app.repo.command(CmdOp.LAUNCH, null, p, text.ifBlank { null }) } }
                }
                it.pixelbox.cmwatch.rules.MasterHome.Kind.SCHEDULED -> { open = row.session }
            }
        }
        // La pagina di una sessione (scheda e chat), usata dallo scorrimento fra le sessioni e dalla casa della master,
        // che le aggiunge «Per te» e il Quadro in cima (`top`).
        // Il tocco sul chip: un'immagine o un video si vedono sotto il chip (il video con il suo lettore, 10/10 15:24), gli altri
        // file vanno all'app di sistema.
        val openFile: (String, String, it.pixelbox.cmwatch.contract.TranscriptFile) -> Unit = { name, key, f ->
            withFile(name, key, f, false, false) { file, mime ->
                if (mime?.startsWith("image/") != true && !it.pixelbox.cmwatch.rules.MediaPreview.isVideo(mime ?: f.mime)) viewFile(file, mime)
            }
        }
        // I video arrivano da soli solo su una rete senza contatore, come il Wi-Fi di casa.
        val unmetered = { getSystemService(android.net.ConnectivityManager::class.java)?.isActiveNetworkMetered == false }
        // «Scarica» (Franz, 10/10 06:50: «andrebbe bene salvataggio diretto in download, però servirebbe conferma download e
        // opzioni apri cartella o apri file»): la copia va subito in Download e un foglio lo conferma, con «Apri», «Apri la
        // cartella» e «Salva altrove», che apre il foglio «Salva» di sistema per scegliere cartella e nome (06:26). Prima
        // l'avviso breve non si notava: lo stesso video era stato scaricato tre volte. Il file in attesa del foglio di sistema
        // resta salvato anche se l'attività si ricrea.
        var savedFile by remember { mutableStateOf<it.pixelbox.cmwatch.mobile.ui.SavedFile?>(null) }
        var saving by rememberSaveable { mutableStateOf<List<String>?>(null) }
        val saveAs = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { res ->
            val s = saving
            saving = null
            val uri = res.data?.data
            if (res.resultCode == RESULT_OK && uri != null && s != null) scope.launch {
                val mime = s.getOrNull(2)?.takeIf { m -> m.isNotEmpty() }
                if (saveTo(uri, java.io.File(s[0]), s[1])) savedFile = it.pixelbox.cmwatch.mobile.ui.SavedFile(s[1], uri.toString(), mime, s[0], inDownloads = false)
            }
        }
        val saveElsewhere: (String, String, String?) -> Unit = { path, title, mime ->
            val pick = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(mime ?: "application/octet-stream").putExtra(Intent.EXTRA_TITLE, title)
            saving = listOf(path, title, mime.orEmpty())
            runCatching { saveAs.launch(pick) }.onFailure { saving = null }
        }
        // I tasti sotto il file (Franz, 07/10 16:07): apri, scarica, copia, condividi.
        val fileAct: (String, String, it.pixelbox.cmwatch.contract.TranscriptFile, FileAct) -> Unit = { name, key, f, act ->
            // app-condividi-subito-30-11: finché il file arriva il tasto toccato mostra l'avanzamento, e all'arrivo parte da solo.
            if (app.files.original(key) == null) filePending[key] = act
            withFile(name, key, f, false, true) { file, mime ->
                filePending.remove(key)
                when (act) {
                    FileAct.OPEN -> viewFile(file, mime)
                    FileAct.DOWNLOAD -> scope.launch {
                        val title = f.path.substringAfterLast('/')
                        saveToDownloads(file, title, mime)?.let { u -> savedFile = it.pixelbox.cmwatch.mobile.ui.SavedFile(title, u.toString(), mime, file.path, inDownloads = true) }
                    }
                    FileAct.COPY -> copyFile(file, f.path.substringAfterLast('/'), mime)
                    FileAct.SHARE -> shareFile(file, mime)
                }
            }
        }
        // Due o più file di seguito (Franz, 16/10 16:01): «Salva tutti» li mette in Download uno per uno, «Condividi tutti» in un
        // solo foglio (ACTION_SEND_MULTIPLE). Prima ogni file in memoria o sul disco, chiesto al PC se manca; quelli in arrivo si
        // aspettano; quelli che non arrivano restano fuori (l'avviso lo dà withFile).
        val fileActAll: (String, List<Pair<String, it.pixelbox.cmwatch.contract.TranscriptFile>>, FileAct) -> Unit = { name, all, act ->
            scope.launch {
                for ((key, f) in all) if (app.files.original(key) == null) withFile(name, key, f, false, true) { _, _ -> }
                for ((key, _) in all) androidx.compose.runtime.snapshotFlow { app.files.original(key) != null || key !in fileLoading }.first { it }
                val got = all.mapNotNull { (key, f) -> app.files.original(key)?.let { it to f } }
                if (got.isEmpty()) return@launch
                when (act) {
                    FileAct.SHARE -> shareFiles(got.map { it.first }, it.pixelbox.cmwatch.rules.FileActions.groupType(got.map { it.second.mime }))
                    else -> {
                        val saved = got.count { (file, f) -> saveToDownloads(file, f.path.substringAfterLast('/'), f.mime) != null }
                        if (saved > 0) android.widget.Toast.makeText(this@MainActivity, resources.getQuantityString(R.plurals.files_saved_all, saved, saved), android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        // «Fai controllare alla master»: dal menu ⋮ della sessione e dal menu contestuale della card.
        val askMasterAbout: (String, String) -> Unit = { masterName, about ->
            scope.launch {
                val text = getString(R.string.ask_master_prompt, about)
                runCatching { app.repo.prompt(masterName, text) }.getOrNull()?.let { id ->
                    app.chatLog.add(Sent(id, masterName, text, System.currentTimeMillis() / 1000))
                    android.widget.Toast.makeText(this@MainActivity, getString(R.string.ask_master_done), android.widget.Toast.LENGTH_SHORT).show()
                    // La risposta arriva nella chat della master: ci si va subito (Franz, 03/10 15:25: «non funziona»,
                    // la master rispondeva ma la risposta restava fuori vista).
                    open = masterName
                }
            }
        }
        // Contratto 1.72: «Mostra tutto» chiede il passaggio intero con l'op `diff`, una lettura a richiesta fuori dalla coda:
        // senza risposta il PC non è raggiungibile. Senza l'op nello stato il tasto non c'è.
        val readDiff: (String) -> DiffOpener = { name ->
            DiffOpener(full = if (state?.ops?.contains("diff") == true) ({ id ->
                val d = app.repo.deliver(CmdOp.DIFF, name, id, java.util.UUID.randomUUID().toString())
                DiffRules.read((d as? Repo.Delivery.Done)?.result, ContractJson::decodeDiff)
            }) else null)
        }
        val readChanges: (String) -> (suspend (String?) -> DiffRules.Load<it.pixelbox.cmwatch.contract.ChangesView>)? = { name ->
            if (state?.ops?.contains("changes") == true) ({ file ->
                val d = app.repo.deliver(CmdOp.CHANGES, name, file?.let(DiffRules::fileArg), java.util.UUID.randomUUID().toString())
                DiffRules.read((d as? Repo.Delivery.Done)?.result, ContractJson::decodeChanges)
            }) else null
        }
        val sessionPage: @Composable (it.pixelbox.cmwatch.contract.Session, List<it.pixelbox.cmwatch.contract.TranscriptEntry>, (@Composable ColumnScope.((String) -> Unit, (String) -> Unit) -> Unit)?, Boolean, (@Composable () -> Unit)?, (@Composable () -> Unit)?, Boolean, (@Composable () -> Unit)?, (@Composable RowScope.() -> Unit)?) -> Unit = { session, pageEntries, home, header, dock, bar, homeOpen, appBar, lead ->
                        val nightDir = state?.takeIf { it.night.items != null }?.let { st -> ChatRules.nightDir(st, session) }
                        val quotaWarn = state?.let { st -> it.pixelbox.cmwatch.rules.QuotaWarning.of(st, session, samples[session.account].orEmpty(), now) }
                        // Variante A (Franz, 02/10 20:47): chi ti aspetta altrove, poi un turno finito; questo si chiude da sé in 6 s.
                        val elsewhere = state?.let { st -> it.pixelbox.cmwatch.rules.Elsewhere.alert(st, session.name, now, chatLog.map { m -> m.session }.toSet(), elsewhereSeen.toSet()) }
                        LaunchedEffect(elsewhere?.key) {
                            if (elsewhere is it.pixelbox.cmwatch.rules.Elsewhere.Finished) { delay(6_000); elsewhereSeen += elsewhere.key }
                        }
                        // I messaggi mandati restano nella chat con il loro stato (design 30/09, parte 3).
                        run {
                        fun sendAndLog(target: PhonePrimary.Target, text: String) = scope.launch {
                            val sentAt = System.currentTimeMillis() / 1000
                            val id = runCatching {
                                when {
                                    target == PhonePrimary.Target.ANSWER_TEXT -> app.repo.answerText(session.name, text)
                                    // Contratto 1.65: a una sessione chiusa il relay la riapre e poi consegna.
                                    session.state == it.pixelbox.cmwatch.contract.SessionState.GONE -> app.repo.command(CmdOp.PROMPT, session.name, text, reopen = true).also {
                                        android.widget.Toast.makeText(this@MainActivity, getString(R.string.reopening, session.name), android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                    else -> app.repo.prompt(session.name, text)
                                }
                            }.getOrElse {
                                // Coda senza rete piena: il messaggio non si finge partito (revisione 30/09).
                                android.widget.Toast.makeText(this@MainActivity, getString(R.string.queue_full), android.widget.Toast.LENGTH_LONG).show()
                                return@launch
                            }
                            // Una risposta continua il turno della domanda: è presa in carico appena consegnata.
                            app.chatLog.add(Sent(id, session.name, text, sentAt, startedAt = if (target == PhonePrimary.Target.ANSWER_TEXT) sentAt else null))
                        }
                        val rows = chatLog.filter { it.session == session.name }.sortedBy { it.sentAt }.map { m ->
                            val p = snap.pending.firstOrNull { it.cmd.id == m.id }?.status
                            val up = uploads[m.id]
                            ChatRow(m, ChatRules.status(m, p, results[m.id], session, up), ChatRules.reason(p, results[m.id], up, m))
                        }
                        // Un fallimento si salva sul messaggio: non si perde con i risultati in memoria né con un riavvio.
                        LaunchedEffect(rows.map { it.sent.id to it.status }) {
                            // Solo i rifiuti con un motivo: un'attesa senza risposta non è un fallimento (dal vivo 30/09 23:00).
                            rows.filter { it.status == ChatRules.Status.FAILED && it.sent.failed == null && it.reason != null }.forEach { r ->
                                app.chatLog.markFailed(r.sent.id, r.reason!!)
                            }
                            // Il pannello di un comando slash (/cost) arriva col risultato e si salva sul messaggio come il motivo.
                            rows.filter { it.sent.panel == null }.forEach { r ->
                                Slash.panel(r.sent, results[r.sent.id])?.let { p -> app.chatLog.markPanel(r.sent.id, p) }
                            }
                        }
                        // Un file aperto in chat è visto anche in Risultati (app-risultati-visti-03-11, Franz: «rimangono presenti anche se li vedo altrove»).
                        val seenPath: (String) -> Unit = { p -> it.pixelbox.cmwatch.rules.Guardare.seenByPath(state?.results?.items.orEmpty(), p).forEach { id -> guardare.seen(it.pixelbox.cmwatch.contract.ResultItem(id)) } }
                        // app-posizioni-sistema-27-11 gruppo 2: in una sessione, non nella master, «Per te» e «Risultati» stanno nella tendina delle
                        // schede e i loro numeri sulla riga di icone (SessionTabs); nella master restano le pillole (gruppo 4).
                        val tabsOn = home == null && session.master != true && session.name != it.pixelbox.cmwatch.rules.ContextActions.MASTER
                        // app-barra-stato-28-11: anche il foglio aperto della master ha la barra di stato e le tendine, coi suoi numeri.
                        val barOn = tabsOn || home != null
                        val perTeItems = if (attese) it.pixelbox.cmwatch.rules.PerTe.voci(waitOthers, session.name).filterNot { v -> perTeSent[v.key] == true } else emptyList()
                        val resultsLine = it.pixelbox.cmwatch.rules.Guardare.ofSession(resultsPage, session.name)
                        val openResult: (String?) -> Unit = { id -> val r = id?.let { x -> resultsLine.groups.flatMap { g -> g.items }.firstOrNull { i -> i.id == x } }; if (r != null) resultOpen = r else { watchSession = session.name; watchOpen = true } }
                        CompositionLocalProvider(it.pixelbox.cmwatch.mobile.ui.LocalSeenPath provides seenPath, it.pixelbox.cmwatch.mobile.ui.LocalWaitFiles provides waitFiles(), LocalFileOpener provides FileOpener({ k, f -> seenPath(f.path); openFile(session.name, k, f) }, fileLoading.toSet(), fileLocal.toMap(), { k, f, a -> fileAct(session.name, k, f, a) }, { k, f -> withFile(session.name, k, f, true, false) { _, _ -> } }, unmetered, actAll = { all, a -> fileActAll(session.name, all, a) }, gone = fileGone.toSet(), progress = fileProgress.toMap(), pending = filePending.toMap()), LocalDiffOpener provides readDiff(session.name).copy(got = remember(session.name) { mutableMapOf() })) {
                        SessionSheet(session, now, snap.pending, ttsMinChars, SheetActions(
                            answer = { n -> tapResult(scope, getString(R.string.tap_answered, session.name)) { app.repo.answer(session.name, n) } },
                            allowAll = { tapResult(scope, getString(R.string.tap_done)) { app.repo.command(CmdOp.ALLOW_ALL, session.name, null) } },
                            send = { target, text -> sendAndLog(target, text) },
                            // «@nome» dalla chat della master: il messaggio va a quella sessione e ci si resta.
                            sessions = state?.sessions.orEmpty(),
                            sendToSession = if (session.name == it.pixelbox.cmwatch.rules.ContextActions.MASTER) ({ n, text ->
                                scope.launch {
                                    runCatching { app.repo.prompt(n, text) }.onSuccess { id ->
                                        app.chatLog.add(Sent(id, n, text, System.currentTimeMillis() / 1000))
                                        android.widget.Toast.makeText(this@MainActivity, getString(R.string.mention_sent, n), android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) else null,
                            // Contratto 1.63: «Manda alle…», con un relay che conosce `at` (lo dice project_new, della stessa release).
                            sendAt = if (state?.ops?.contains("project_new") == true) ({ text, at ->
                                scope.launch {
                                    runCatching { app.repo.command(CmdOp.PROMPT, session.name, text, at = at) }.onSuccess { id ->
                                        // In chat all'ora dell'invio: il turno che lo prende comincia da lì.
                                        app.chatLog.add(Sent(id, session.name, text, at))
                                    }
                                }
                            }) else null,
                            follow = { on -> tapResult(scope, getString(R.string.tap_done)) { app.repo.command(if (on) CmdOp.FOLLOW else CmdOp.UNFOLLOW, session.name, null) } },
                            reopen = { tapResult(scope, getString(R.string.tap_reopening, session.name)) { app.repo.command(CmdOp.REOPEN, session.name, null) } },
                            terminal = { terminal = session.name; screenId = null },
                            openInClaude = { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(session.link))) },
                            // Il tasto «Apri in supervisor» di un messaggio (Franz, 21/10 19:04): sul tablet in colonna, sul telefono come pagina;
                            // la master a casa sua (`OpenRoute`).
                            openSession = { n -> if (wide && !StartRoute.masterAtHome(n)) saveCols(it.pixelbox.cmwatch.rules.Tablet.add(tabletCols, n)) else open = n },
                            speak = { t -> speech.toggle(t, session.name) },
                            // Un comando perso si riprova con lo stesso id; uno rifiutato dal PC si rimanda come nuovo.
                            retry = { id ->
                                scope.launch {
                                    val m = chatLog.firstOrNull { it.id == id }
                                    when {
                                        app.repo.snapshot.value.pending.any { it.cmd.id == id } -> app.repo.retry(id)
                                        // Un file non consegnato si rimanda dalla sua copia nella cache, con il suo testo; se il sistema
                                        // ha svuotato la cache, si chiede di allegarlo di nuovo (07/10 20:21).
                                        m?.file != null -> {
                                            val f = m.file!!
                                            val src = java.io.File(f.path)
                                            // Stessa voce, stesso id: lo stato parte al tocco e il secondo tocco non manda niente (Franz 31/10 16:08).
                                            if (src.isFile) { if (app.repo.beginUpload(id)) { app.chatLog.clearFailed(id); app.scope.launch { sendFile(session.name, src.readBytes(), f.name, f.mime, f.text, state?.share, retryId = id, words = f.words) } } }
                                            else android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_gone), android.widget.Toast.LENGTH_LONG).show()
                                        }
                                        // Un file mandato prima del 07/10 sera non ha la copia: rimandare il testo «File: nome» come prompt
                                        // direbbe alla sessione di un file che non arriva. Si chiede di allegarlo di nuovo.
                                        m != null && m.attachment == null && m.text.startsWith(getString(R.string.attached_file, "")) ->
                                            android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_gone), android.widget.Toast.LENGTH_LONG).show()
                                        // Più immagini mandate insieme si rimandano insieme, dalle loro copie (contratto 1.50).
                                        m != null && m.attachments.isNotEmpty() -> if (app.repo.beginUpload(id)) { app.chatLog.clearFailed(id); attachMany(session.name, m.attachments.map { p -> Uri.fromFile(java.io.File(p)) }, m.text, state?.share, retryId = id) }
                                        // Un'immagine rifiutata si rimanda dalla sua copia locale, con lo stesso testo.
                                        m?.attachment != null -> if (app.repo.beginUpload(id)) { app.chatLog.clearFailed(id); attachImage(session.name, Uri.fromFile(java.io.File(m.attachment!!)), m.text, state?.share, retryId = id) }
                                        // Un testo rifiutato riparte con un id nuovo: quello vecchio ha già il suo esito sul canale. La voce resta dov'è.
                                        m != null -> runCatching { app.repo.prompt(session.name, m.text) }.getOrNull()?.let { nid -> app.chatLog.resent(id, nid) }
                                    }
                                }
                            },
                            chat = { tapResult(scope, getString(R.string.tap_sent_to, session.name)) { app.repo.chat(session.name) } },
                            // La scelta si vede subito, finché il PC non la riporta al turno dopo (segnalazione 01/10 20:25).
                            setModel = { v -> scope.launch {
                                val was = session.model?.id
                                runCatching { app.repo.command(CmdOp.MODEL, session.name, v) }.getOrNull()?.let { id ->
                                    tunePicks[session.name + "/model"] = Tune.Pick(id, System.currentTimeMillis() / 1000, model = state?.choices?.models?.firstOrNull { it.id == v }, was = was)
                                }
                            } },
                            setEffort = { v -> scope.launch {
                                val was = session.effort
                                runCatching { app.repo.command(CmdOp.EFFORT, session.name, v) }.getOrNull()?.let { id ->
                                    tunePicks[session.name + "/effort"] = Tune.Pick(id, System.currentTimeMillis() / 1000, effort = v, was = was)
                                }
                            } },
                            // Contratto 1.69: la modalità dei permessi, solo con un relay che sa cambiarla.
                            setPermission = if (it.pixelbox.cmwatch.rules.PermissionModes.canChange(state, session)) ({ v ->
                                tapResult(scope, getString(R.string.tap_permission)) { app.repo.command(CmdOp.PERMISSION_MODE, session.name, v) }
                            }) else null,
                            interrupt = { tapResult(scope, getString(R.string.tap_interrupted, session.name)) { app.repo.command(CmdOp.INTERRUPT, session.name, null) } },
                            // Contratto 1.25: il comando resta nella chat come un messaggio, con l'esito del PC.
                            slash = slash@{ c, a -> val at = System.currentTimeMillis() / 1000
                                // Contratto 1.161 (issue #4): niente slash a una sessione che non c'è più.
                                if (!it.pixelbox.cmwatch.rules.VociAssenti.slash(state, session.name)) { android.widget.Toast.makeText(this@MainActivity, getString(R.string.slash_gone, session.name), android.widget.Toast.LENGTH_SHORT).show(); return@slash }
                                if (c == "exit") leaving = CloseSplash.Leaving(session.name, at, null)
                                scope.launch {
                                runCatching { app.repo.command(CmdOp.SLASH, session.name, c, a) }.getOrNull()?.let { id ->
                                    if (c == "exit" && leaving?.name == session.name) leaving = leaving?.copy(cmd = id)
                                    app.chatLog.add(Sent(id, session.name, "/$c" + (a?.let { t -> " $t" } ?: ""), System.currentTimeMillis() / 1000))
                                }
                            } },
                            // Contratto 1.155 (app-chiudi-salva-19-11): «Salva e chiudi» è `close` con save; il pannello segue closing.mode.
                            closeSave = if (session.master != true && session.name != it.pixelbox.cmwatch.rules.ContextActions.MASTER && state?.ops?.contains("close") == true) ({
                                val l = CloseSplash.Leaving(session.name, System.currentTimeMillis() / 1000, null, save = true); leaving = l
                                scope.launch { runCatching { app.repo.closeSave(session.name) }.getOrNull()?.let { id -> if (leaving == l) leaving = l.copy(cmd = id) } }
                            }) else null,
                            attach = { uri, text -> attachAny(session.name, uri, text, state?.share) },
                            attachMany = if (ShareLimits.together(state?.share, 2)) ({ uris, text -> attachMany(session.name, uris, text, state?.share) }) else null,
                            // Avviso quota (piano 30/09, Task 4): il testo resta nella chat come «parte alle …».
                            sendAtReset = { text -> quotaWarn?.let { w ->
                                val t = System.currentTimeMillis() / 1000
                                app.chatLog.add(Sent(java.util.UUID.randomUUID().toString(), session.name, text, t, scheduledFor = w.resetAt))
                                ScheduledSend.schedule(this@MainActivity, w.resetAt)
                                true
                            } ?: false },
                            sendTonight = { text -> nightDir?.let { dir ->
                                // L'avviso dopo il comando; una coda senza rete piena si dice invece di chiudere l'app.
                                scope.launch {
                                    val ok = runCatching { app.repo.command(CmdOp.NIGHT_ADD, null, dir, text) }.isSuccess
                                    android.widget.Toast.makeText(this@MainActivity, getString(if (ok) R.string.night_added else R.string.queue_full), android.widget.Toast.LENGTH_LONG).show()
                                }
                                true
                            } ?: false },
                            overview = goUsage,
                            closeQuota = { quotaWarn?.let { w ->
                                val k = it.pixelbox.cmwatch.rules.QuotaWarning.closeKey(w)
                                quotaClosed = quotaClosed + (w.account to k)
                                quotaPrefs.edit().putString(w.account, k).apply()
                            } },
                            // Proposta approvata (01/10 21:19): la master legge la sessione e risponde nella sua chat.
                            speakFrom = { t, i -> speech.speakBlocks(t, i, session.name) },
                            // Contratto 1.51: senza un comando di handoff il tasto non c'è.
                            handoff = state?.takeIf { st0 -> it.pixelbox.cmwatch.rules.ContextActions.handoffPrompt(st0, session) { "" } != null }?.let { _ -> {
                                state?.let { st0 ->
                                    val clear = it.pixelbox.cmwatch.rules.ContextActions.canClear(st0)
                                    val prompt = it.pixelbox.cmwatch.rules.ContextActions.handoffPrompt(st0, session) { c ->
                                        getString(if (clear) R.string.ctx_handoff_clear_prompt else R.string.ctx_handoff_prompt, c)
                                    }
                                    if (prompt != null) {
                                        sendAndLog(PhonePrimary.Target.PROMPT, prompt)
                                        if (clear) clearAfter.edit().putLong(session.name, System.currentTimeMillis() / 1000).apply()
                                    }
                                }
                            } },
                            askMaster = it.pixelbox.cmwatch.rules.ContextActions.master(state)?.takeIf { m -> m.name != session.name }?.let { m -> { askMasterAbout(m.name, session.name) } },
                            changes = readChanges(session.name),
                            menuState = state, mine = mineOf(session.name), openMine = { k -> openMine(session.name, k) },
                        ), chat = rows, quota = quotaWarn?.takeIf { w -> it.pixelbox.cmwatch.rules.QuotaWarning.shown(w, quotaClosed[w.account]) }, accountQuota = state?.quota?.get(session.account), canTonight = nightDir != null,
                            // Niente frasi rapide (Franz, 01/10 23:34: «via» fisso, generico e fuori luogo): i consigli in più
                            // li scriverà la sessione stessa a fine turno.
                            choices = state?.choices, ops = state?.ops, canTune = !demo, canAttach = state?.share != null,
                            slash = state?.slash?.takeIf { state?.ops?.contains("slash") == true },
                            feed = if (transcriptOk && !unsupported && pageEntries.isNotEmpty()) ChatFeed.merge(pageEntries, rows.map { it.sent to it.status }, more) else null,
                            loadingFeed = transcriptOk && !unsupported && ChatFeed.loading(pageEntries, answered = session.name in feedCache),
                            waitingSince = readSince.takeIf { session.name == chatName },
                            updating = session.name == chatName && session.state != it.pixelbox.cmwatch.contract.SessionState.GONE && freshFor != chatName && ChatFeed.behind(session, bgReads[session.name]),
                            quotaLimit = it.pixelbox.cmwatch.rules.AlertEvents.openLimit(events, session, now, state?.let { s -> s.attention.orEmpty() }),
                            passTargets = it.pixelbox.cmwatch.rules.AlertEvents.passTargets(state?.sessions.orEmpty(), session.name),
                            onQuotaRoute = { arg -> tapResult(scope, getString(R.string.tap_done)) { app.repo.command(CmdOp.QUOTA_ROUTE, session.name, arg) } },
                            turnFailed = it.pixelbox.cmwatch.rules.AlertEvents.openFailure(events, session, now, state?.let { s -> s.attention.orEmpty() }),
                            onContinue = { text -> tapResult(scope, getString(R.string.tap_sent_to, session.name), { id -> app.chatLog.add(Sent(id, session.name, text, System.currentTimeMillis() / 1000)) }, session = session.name) { app.repo.prompt(session.name, text) } },
                            more = more && session.name == chatName,
                            model = tunePicks[session.name + "/model"].let { p -> Tune.model(session, p, p?.let { results[it.cmd] }, now) },
                            effort = tunePicks[session.name + "/effort"].let { p -> Tune.effort(session, p, p?.let { results[it.cmd] }, now) },
                            modelNext = tunePicks[session.name + "/model"].let { p -> Tune.nextTurn(session, p, p?.let { results[it.cmd] }, now) },
                            effortNext = tunePicks[session.name + "/effort"].let { p -> Tune.nextTurn(session, p, p?.let { results[it.cmd] }, now) },
                            home = home, grid = home != null && homeOpen && !wide, header = header, dock = dock, bar = bar, homeOpen = homeOpen, appBar = appBar,
                            // app-posizioni-sistema-27-11 gruppo 6: il foglio della master anche sul tablet; lì senza i puntini dietro la home, come la web.
                            sheetAt = if (home != null) sheetStop else null, onSheet = setSheet,
                            headerLead = lead, draftState = drafts.state(session), quotes = drafts.quotes(session),
                            results = if (barOn) resultsLine.takeIf { l -> l.groups.isNotEmpty() }?.let { l -> { it.pixelbox.cmwatch.mobile.ui.ResultsChatRows(l, onOpen = openResult) } }
                            else it.pixelbox.cmwatch.rules.Guardare.ofSession(resultsPage, session.name).takeIf { l -> it.pixelbox.cmwatch.rules.Guardare.shown(l, resultsClosed[session.name]) }?.let { l -> {
                                it.pixelbox.cmwatch.mobile.ui.ResultsChatRow(l, onClose = {
                                    it.pixelbox.cmwatch.rules.Guardare.lastKey(l)?.let { k -> resultsClosed[session.name] = k; resultsPrefs.edit().putString(session.name, k).apply() }
                                }, open = sessionBoxes.isOpen(session.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.RISULTATI),
                                    onToggle = { sessionBoxes.toggle(session.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.RISULTATI) },
                                ) { id -> val r = id?.let { x -> l.groups.flatMap { g -> g.items }.firstOrNull { i -> i.id == x } }; if (r != null) resultOpen = r else { watchSession = session.name; watchOpen = true } }
                            } },
                            perTe = if (barOn) perTeItems.takeIf { l -> l.isNotEmpty() }?.let { items -> {
                                it.pixelbox.cmwatch.mobile.ui.PerTeRows(items, now, onOpen = perTeOpenVoce, onMain = perTeMain, onMaster = if (uItems != null) ({ toMaster(session.name) }) else null)
                            } }
                            else it.pixelbox.cmwatch.rules.PerTe.voci(waitOthers, session.name).filterNot { v -> perTeSent[v.key] == true }.takeIf { l -> l.isNotEmpty() && attese }?.let { items -> {
                                it.pixelbox.cmwatch.mobile.ui.PerTeBlock(
                                    items, now, sessionBoxes.isOpen(session.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.PERTE, it.pixelbox.cmwatch.rules.PerTe.waitingKeys(items)),
                                    { sessionBoxes.toggle(session.name, it.pixelbox.cmwatch.rules.Riquadri.Kind.PERTE, it.pixelbox.cmwatch.rules.PerTe.waitingKeys(items)) },
                                    onOpen = perTeOpenVoce, onMain = perTeMain,
                                    // app-riall-2-viste-16-11: il rimando a Dalla master; sul tablet con la home accanto solo il numero.
                                    onMaster = if (uItems != null) ({ toMaster(session.name) }) else null, numberOnly = wide && home != null && homeOpen,
                                )
                            } },
                            perTeCount = if (barOn) perTeItems.size else 0,
                            inVista = state?.let { st -> it.pixelbox.cmwatch.rules.InVista.pinned(st, session.name) }.orEmpty(), onInVistaDone = attentionDone, onInVistaOpen = { w -> waitOpen = w },
                            newResults = if (barOn) it.pixelbox.cmwatch.rules.SessionTabs.newResults(resultsLine.groups.map { g -> g.unseen }) else 0,
                            // Con l'ispettore obiettivo e bassa priorità stanno lì: in testata non si ripetono (revisione della master, 04/10).
                            notesInHeader = lead == null || !inspectorOn,
                            canAttachFiles = state?.share?.any == true,
                            // Sul riepilogo chi ti aspetta sta già nella lista: niente avviso doppio (ogni sessione una volta).
                            // Nelle colonne del tablet non si avvisa di chi è già in colonna: lo si vede accanto.
                            elsewhere = elsewhere.takeIf { home == null || !homeOpen }?.takeIf { a ->
                                !columnsOn || when (a) {
                                    is it.pixelbox.cmwatch.rules.Elsewhere.Waiting -> a.sessions.any { n -> n !in tabletCols }
                                    is it.pixelbox.cmwatch.rules.Elsewhere.Finished -> a.session !in tabletCols
                                }
                            },
                            onElsewhere = {
                                when (val a = elsewhere) {
                                    is it.pixelbox.cmwatch.rules.Elsewhere.Waiting -> if (a.sessions.size > 1) { queueSkip = session.name; queueOpen = true } else { open = a.sessions[0] }
                                    is it.pixelbox.cmwatch.rules.Elsewhere.Finished -> { elsewhereSeen += a.key; open = a.session }
                                    null -> {}
                                }
                            },
                            onElsewhereDismiss = { elsewhere?.let { a -> elsewhereSeen += it.pixelbox.cmwatch.rules.Elsewhere.run { a.seenKeys } } },
                            // Da Cerca (app-cerca-pagina-03-11): la chat si apre sul passaggio trovato.
                            focus = focusReady?.takeIf { f -> f.first == session.name }?.second, onFocused = { focusReady = null; searchFocus = null },
                            // Non mentre la pagina attorno alla voce sta arrivando: allora la chat mostra ancora quella di prima.
                            newer = aroundOf[session.name] == true && !(searchFocus?.first == session.name && focusReady == null),
                            onNewer = { loadNewer(session.name) }, onLatest = { toLatest(session.name) },
                            onOlder = {
                                val first = entries.firstOrNull()?.id
                                if (first != null && olderId == null) scope.launch { olderId = runCatching { transcriptSid(session.name).let { sid -> app.repo.command(CmdOp.TRANSCRIPT, session.name.takeIf { sid == null }, ChatFeed.olderArg(first), sid = sid) } }.getOrNull() }
                            },
                        )
                        }
                        }
        }
        // Il riepilogo unico (design 03/10): ogni sessione una volta, nell'ordine del bisogno.
        val summary = stateShown?.let { st ->
            remember(st, events, chatLog, now, readReports.toList()) {
                it.pixelbox.cmwatch.rules.Summary.build(st, events, chatLog, now, java.time.ZoneId.systemDefault(), readReports.toSet())
            }
        }
        var closedOpen by rememberSaveable { mutableStateOf(false) }
        // Se la sessione aperta si chiude, la pagina non sparisce (Franz, 08/10 18:06): resta sotto il pannello di chiusura, che
        // riporta alla home da solo dopo 3 s o col suo tasto (`CloseSplash`).
        LaunchedEffect(state?.sessions) { state?.sessions?.forEach { x -> lastSeen[x.name] = x } }
        // Contratto 1.82: una conversazione chiusa aperta dalla Notte non è una sessione che si sta chiudendo: niente pannello.
        val splash = open?.takeIf { o -> o !in sidOf }?.let { o ->
            state?.let { st ->
                CloseSplash.of(o, st.sessions, leaving, lastSeen[o], now, delivered = leaving?.cmd?.let { id -> results[id] != null } == true, watched = watched.has(o, leaving))
            }
        }
        // Tornando alla home la pagina vola al contrario verso la card della sessione appena chiusa, in cima alle sessioni, che
        // resta un attimo e poi si richiude (Franz, 08/10 18:59).
        var justClosed by remember { mutableStateOf<Pair<it.pixelbox.cmwatch.contract.Session, String>?>(null) }
        var justClosedMs by remember { mutableStateOf(JUST_CLOSED_MS) }
        LaunchedEffect(justClosed) { if (justClosed != null) { delay(justClosedMs); justClosed = null } }
        EndedUnseen(visit, snap, open, leaving, skip = open in sidOf) { card ->
            if (card != null) { justClosedMs = JUST_CLOSED_CARD_MS; justClosed = card }
            if (leaving?.name == open) leaving = null
            flyTarget = null; open = null; tab = StartRoute.Tab.OVERVIEW
        }
        // Chiusa da una card della home, senza la sua pagina a schermo (Franz 24/10 13:20): la card dice «si sta chiudendo» e,
        // uscita la sessione, in cima resta la card «chiusa alle HH:MM» più a lungo, perché qui non c'è stato il pannello.
        // Rifiutata dal PC, card e pannello dicono perché finché non li togli (Franz, 04/11: il Chiudi dà sempre un esito).
        LaunchedEffect(leaving?.cmd?.let { id -> results[id] }) {
            val l = leaving ?: return@LaunchedEffect
            val r = l.cmd?.let { id -> results[id] } ?: return@LaunchedEffect
            if (r.ok || l.refused != null) return@LaunchedEffect
            val first = CloseSplash.refusals(r.text).firstOrNull()
            val why = first?.let { x ->
                when (x.kind) {
                    "busy" -> getString(R.string.close_blocked_busy); "question" -> getString(R.string.close_blocked_question)
                    "background" -> getString(R.string.close_blocked_background); "attached" -> getString(R.string.close_blocked_attached)
                    "gone" -> getString(R.string.close_blocked_gone)
                    else -> getString(R.string.close_refused_other, x.reason)
                }
            } ?: r.text
            leaving = l.copy(refused = why, armable = first?.armable == true)
        }
        LaunchedEffect(leaving, state?.sessions, leaving?.cmd?.let { id -> results[id] }) {
            val l = leaving ?: return@LaunchedEffect
            if (open == l.name || (wide && l.name in tabletCols)) return@LaunchedEffect
            if (l.refused != null || l.cmd?.let { id -> results[id] }?.ok == false) return@LaunchedEffect
            val st = state ?: return@LaunchedEffect
            val c = CloseSplash.of(l.name, st.sessions, l, lastSeen[l.name], now) as? CloseSplash.Phase.Closed ?: return@LaunchedEffect
            (st.sessions.firstOrNull { x -> x.name == l.name } ?: lastSeen[l.name])?.let { x ->
                val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(java.time.Instant.ofEpochSecond(c.at).atZone(java.time.ZoneId.systemDefault()))
                justClosedMs = JUST_CLOSED_CARD_MS
                justClosed = x.copy(state = SessionState.GONE, question = null) to getString(R.string.just_closed_line, hm)
            }
            leaving = null
        }
        val splashHome = {
            val o = open
            (splash as? CloseSplash.Phase.Closed)?.let { c ->
                (state?.sessions?.firstOrNull { x -> x.name == o } ?: o?.let { lastSeen[it] })?.let { x ->
                    val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(java.time.Instant.ofEpochSecond(c.at).atZone(java.time.ZoneId.systemDefault()))
                    justClosedMs = JUST_CLOSED_MS
                    justClosed = x.copy(state = SessionState.GONE, question = null) to getString(R.string.just_closed_line, hm)
                }
            }
            // Il bersaglio del volo cambia insieme a `open` (Franz, 10/10 15:59: «avviene di schianto»): fra i due la pagina in
            // uscita si credeva ancora attiva, cercava la sessione aperta, ormai nessuna, e la sessione chiusa, che è una pagina
            // solo finché è il bersaglio (`SwipePages.of`), spariva dal pager prima del volo verso la sua card.
            if (leaving?.name == o) leaving = null; flyTarget = null; open = null; tab = StartRoute.Tab.OVERVIEW
        }
        // La testata di ogni pagina della home e delle sessioni (Franz, 03/10 19:19): scorre e vola con la sua pagina.
        val menuActions = MenuActions(
            host, updatedLabel(snap.freshness),
            snap.freshness is Freshness.Stale, onLaunch = { launching = true }, onLavori = { tab = StartRoute.Tab.LAVORI; open = null },
            onQuadro = goUsage, onSearch = { searchOpen = true }, onSettings = { settingsOpen = true },
            onNight = { nightOpen = true },
            // `getString`, non `stringResource` (app-scorrimento-prima-sessione-09-11, telefono di Franz 10/11 08:04): un composable
            // chiamato solo con una sessione aperta aggiungeva un gruppo nel corpo di Main, quelli dopo slittavano e Compose rifaceva
            // da capo tutta la home e la pagina appena aperta. Al rilascio del dito la chat ripartiva vuota per un fotogramma.
            screen = open?.let { o -> getString(R.string.feedback_session, o) } ?: if (tab == StartRoute.Tab.LAVORI) getString(R.string.menu_lavori) else null,
            feedbackSend = if (!demo && state?.ops?.contains("feedback_app") == true) feedbackLink else null,
        )
        val pageHeader: @Composable (String?) -> Unit = { page ->
            PageHeader(
                page, state?.let { st -> PhoneBoard.sections(st).flatMap { sec -> sec.sessions } }.orEmpty(), summary?.open ?: 0, now,
                onPick = { n -> val g = StartRoute.go(n, it.pixelbox.cmwatch.rules.ContextActions.masterTarget(state)); open = g.open; masterChat = g.masterChat; if (g.open == null) tab = StartRoute.Tab.OVERVIEW }, onClosed = { closedOpen = true }, menu = menuActions,
                quota = state?.let { st -> {
                    val rings = remember(st, events, samples, now, snap.freshness) {
                        PhoneOverview.build(st, events, samples, now, java.time.ZoneId.systemDefault(), stale = snap.freshness is Freshness.Stale).rings
                    }
                    QuotaLine(rings, onOpen = goUsage)
                } },
                // La quota sta nel tabellone della home (stile «Studio e Diretta», 30/10).
                showQuota = false,
            )
        }
        // «Ha finito» sparisce quando apri la sessione, da qualunque strada: riga, menu in alto, scorrimento, avviso, ricerca.
        LaunchedEffect(open) {
            val n = open ?: return@LaunchedEffect
            summary?.rows?.firstOrNull { r -> r.session.name == n && r.key != null }?.key?.let(markRead)
        }
        // Il Registro si apre dal menu a tutto schermo; Indietro torna al riepilogo.
        BackHandler(enabled = tab == StartRoute.Tab.LAVORI && open == null) { tab = StartRoute.Tab.OVERVIEW }
        // Dalla chat della master Indietro torna alla lista delle sessioni, sempre nella home. Sul tablet anche con una sessione
        // rimasta aperta da un avviso, che lì non si vede (Franz, 09/10 21:02). app-posizioni-sistema-27-11 gruppi 4 e 6: col foglio a metà
        // o intero, sul telefono e sul tablet, Indietro lo riporta alla riga.
        // app-colonne-master-aperta-02-12: sulla plancia senza sessioni la master è una colonna sempre aperta, e Indietro non ha niente da chiudere.
        val masterColumn = wide && tabletCols.isEmpty() && waitOpen == null && monitorOpen == null
        BackHandler(enabled = masterChat && !masterColumn && (open == null || wide) && tab == StartRoute.Tab.OVERVIEW && !settingsOpen && terminal == null && !queueOpen && !searchOpen) { masterChat = false }
        // Lo scorrimento della home sopravvive al cambio di contenuto del volo (09/10 17:23): tornati alla home scorrendo, la
        // lista riparte dove era.
        val homeScroll = remember { IntArray(2) }
        // La pagina del riepilogo: lista, master agganciata sopra «Scrivi alla master», o «Riapri la master» se non c'è.
        // Utilizzo unito (approvato da Franz il 09/10 alle 16:17): per account il pannello con l'anello del polso, la previsione
        // e la settimana, poi «Oggi»; lo stesso contenuto nella sezione della home e nel cruscotto del tablet.
        val usageContent: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            state?.let { st ->
                val ov = remember(st, events, samples, now, snap.freshness) {
                    PhoneOverview.build(st, events, samples, now, java.time.ZoneId.systemDefault(), stale = snap.freshness is Freshness.Stale)
                }
                // Un account fermo (dato vecchio) non ha il suo riquadro se l'altro è aggiornato, come nella riga in alto
                // (Franz, 08/10 20:32: «inutile mostrare anche il suo box»).
                PhoneOverview.lineRings(ov.rings).forEach { r -> TabletQuotaPanel(r, now, dataStale = snap.freshness is Freshness.Stale, dataAgeS = it.pixelbox.cmwatch.rules.UtilizzoRules.dataAge(st, now)) }
                TodayPanel(ov.today, it.pixelbox.cmwatch.rules.UsageTodayRules.rows(st.usageToday))
            }
        }
        // Il cruscotto del tablet (variante B): senza colonne né Registro, Recap e Utilizzo stanno a destra e non nella home.
        val deskDashboard = wide && tabletCols.isEmpty() && tab != StartRoute.Tab.LAVORI && waitOpen == null && monitorOpen == null
        // Le proposte 8, 9, 10, 12, 13 e 17 (contratto 1.96, compito app-kpi-dati-relay-25-10): l'op `kpi`, una lettura passiva
        // ogni 5 minuti con l'app in primo piano, solo se il relay ha l'op.
        val kpiDataOk = !demo && state?.ops?.contains("kpi") == true
        LaunchedEffect(kpiDataOk) {
            if (!kpiDataOk) return@LaunchedEffect
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    val id = runCatching { app.repo.command(CmdOp.KPI, null, null) }.getOrNull()
                    if (id != null) {
                        val r = kotlinx.coroutines.withTimeoutOrNull(PhoneTerminal.LOST_MS) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
                        if (r?.ok == true) runCatching { ContractJson.decodeKpi(r.text) }.onSuccess { d -> kpiData = d }
                        app.repo.forget(id)
                    }
                    delay(300_000)
                }
            }
        }
        val summaryPage: @Composable () -> Unit = summaryPage@{
            // Durante la coreografia del tablet plancia e colonne ci sono tutte e due: ognuna dice la sua (app-home-riposiziona-animata-04-11).
            val dash = it.pixelbox.cmwatch.mobile.ui.LocalDeskDash.current ?: deskDashboard
            val st = state
            if (st == null || summary == null) {
                // Prima del primo stato la rotella: mai un riepilogo vuoto (revisione finale 02/10).
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator(color = it.pixelbox.cmwatch.mobile.ui.Cm.actionIcon)
                }
                return@summaryPage
            }
            val master = summary.master
            // «Avvia la master» (app-master-avvia-19-11): l'ora del tocco e il rifiuto del relay; si azzerano quando compare.
            var launchSent by rememberSaveable { mutableStateOf<Long?>(null) }
            var launchRefused by rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(master != null) { if (master != null) { launchSent = null; launchRefused = null } }
            val launchCard = it.pixelbox.cmwatch.rules.MasterLaunch.card(snap.freshness.takeIf { state != null }, launchSent, launchRefused, now)
            val launchMaster: () -> Unit = {
                launchSent = System.currentTimeMillis() / 1000; launchRefused = null
                scope.launch {
                    val id = runCatching { app.repo.command(CmdOp.REOPEN, it.pixelbox.cmwatch.rules.ContextActions.masterTarget(state), null) }.getOrNull()
                    val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                    if (r != null && !r.ok) launchRefused = r.text
                }
            }
            val masterEntries = master?.let { m -> ChatFeed.pageEntries(m.name, chatName, entriesOwner, entries, feedCache) }.orEmpty()
            // Contratto 1.169 (app-chiusura-esito-02-12): la card della home dice anche quando la chiusura armata non riesce, come il pannello.
            val failedClose = leaving?.takeIf { l -> l.refused == null }?.let { l ->
                CloseSplash.of(l.name, st.sessions, l, lastSeen[l.name], now, delivered = l.cmd?.let { id -> results[id] != null } == true) as? CloseSplash.Phase.Refused
            }?.let { f -> f.name to (if (f.late) getString(R.string.close_failed_late) else f.why) }
            // `parts`: una colonna della plancia del tablet (app-tablet-come-pwa-03-11), con la testata e il fondo di ogni categoria.
            val listPart: @Composable (List<String>?, (@Composable (String) -> Unit)?, (@Composable (String) -> Unit)?) -> Unit = { parts, partHead, partFoot ->
                SummaryList(
                    summary, onQuota = goUsage, parts = parts, partHead = partHead, partFoot = partFoot, todo = sessTodo, sessionTodo = sessionTodo, folds = homeFolds,
                    perTeRows = perTeRows, perTeOpen = perTeOpenState, urgentFold = it.pixelbox.cmwatch.mobile.ui.urgentFold(sessionBoxes, perTeGroups),
                    perTeBySession = if (uItems != null) perTeGroups.mapNotNull { g -> g.session?.let { n -> n to g.voci.size } }.toMap() else null,
                    update = updateUi.takeIf { BuildConfig.SELF_UPDATE }, onInstallUpdate = { r -> app.updater.install(r) }, onDismissUpdate = { t -> app.updater.dismiss(t) },
                    // Aprire una sessione che ha finito la toglie da «Ha finito», come in «Per te».
                    onOpen = { n ->
                        summary.rows.firstOrNull { r -> r.session.name == n && r.key != null }?.key?.let(markRead)
                        // Sul tablet il tocco sulla scheda va al posto della colonna in vista; già in colonna resta (Franz 04/11,
                        // app-scheda-sostituisce-04-11; prima apriva e chiudeva). Il + nel bordo aggiunge, il filo chiude.
                        if (wide) saveCols(it.pixelbox.cmwatch.rules.Tablet.replace(tabletCols, n)) else open = n
                    },
                    onAnswer = { n, k -> tapResult(scope, getString(R.string.tap_answered, n)) { app.repo.answer(n, k) } },
                    onStep = sendPrompt, onService = forYouAction, onClosed = { closedOpen = true },
                    // Contratto 1.37: approvazioni in cima e «Chiudi» per le sessioni finite o doppie senza finestra.
                    onApprove = approveTask,
                    canExit = state?.ops?.contains("slash") == true && state.slash?.contains("exit") == true,
                    onClose = { n, save -> val l = CloseSplash.Leaving(n, System.currentTimeMillis() / 1000, null, save = save); leaving = l
                        val go: () -> Unit = { scope.launch { runCatching { if (save) app.repo.closeSave(n) else app.repo.command(CmdOp.SLASH, n, "exit", null) }.getOrNull()?.let { id -> if (leaving == l) leaving = l.copy(cmd = id) } } }
                        // Voce 4 di app-animazioni-seconde-26-11: «Chiudi senza salvare» parte dopo 5 s, con «Annulla» che la ferma.
                        if (save) go() else it.pixelbox.cmwatch.mobile.ui.Undo.later(scope, getString(R.string.undo_close, n), go) { if (leaving == l) leaving = null } },
                    closeSave = state?.ops?.contains("close") == true,
                    closing = leaving?.takeIf { l -> l.refused == null && failedClose == null }?.name,
                    closeRefused = leaving?.let { l -> l.refused?.let { why -> l.name to why } } ?: failedClose, closeArmable = leaving?.armable == true, onCloseSeen = { leaving = null }, onCloseArm = armClose,
                    elicitations = it.pixelbox.cmwatch.rules.Elicit.open(state, now).filter { e -> e.id !in elicitSent }, onElicit = answerElicit,
                    suggestions = state?.let { st -> it.pixelbox.cmwatch.rules.Suggestions.visible(st, sugDone.toSet(), now) }, onSuggestion = answerSuggestion,
                    monitors = monitorsNow, conti = contiPage.takeIf { contiOn }, onMonitor = { id -> monitorOpen = id }, onNewMonitor = { talkDraft = getString(R.string.monitors_new_draft) },
                    closePreview = if (state?.ops?.contains("close_preview") == true && state.ops?.contains("close") == true) ({ names ->
                        val id = runCatching { app.repo.closePreview(names) }.getOrNull()
                        val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                        r?.takeIf { x -> x.ok }?.let { x -> it.pixelbox.cmwatch.rules.CloseFinished.read(x.text) }
                    }) else null,
                    onCloseMany = { names -> scope.launch {
                        val id = runCatching { app.repo.close(names) }.getOrNull()
                        val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                        android.widget.Toast.makeText(this@MainActivity, if (r?.ok == true) getString(R.string.closed_saved) else r?.text ?: getString(R.string.close_refused), android.widget.Toast.LENGTH_SHORT).show()
                    } },
                    onFollow = { n, f -> tapResult(scope, getString(R.string.tap_done)) { app.repo.command(if (f) CmdOp.FOLLOW else CmdOp.UNFOLLOW, n, null) } },
                    onAskMaster = it.pixelbox.cmwatch.rules.ContextActions.master(state)?.let { m -> { n: String -> if (n != m.name) askMasterAbout(m.name, n) } },
                    menuState = state, mineOf = mineOf, onMine = openMine, onRestartClean = restartClean,
                    onOpenInClaude = { n -> state?.sessions?.firstOrNull { x -> x.name == n }?.link?.takeIf { l -> l.isNotBlank() }?.let { l -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l))) } },
                    now = now,
                    nightDate = nightRef?.date?.takeIf { showNightBox }?.let { d -> runCatching { java.time.LocalDate.parse(d) }.getOrNull() },
                    nightPage = boxPage, onNight = { nightOpen = true },
                    justClosed = justClosed,
                    tonight = st.night.items?.let { _ -> it.pixelbox.cmwatch.rules.TonightCard.of(st.night, now) },
                    // La sezione «Lavori» (22/10): gli ok e le cose da fare fuori dalla chat con il loro tasto; «Tutti i lavori» apre la pagina.
                    foryou = lavoriForYou, lavoriLine = lavoriLine, lavoriCount = lavoriCount, lavoriInfo = lavoriSlot, sectionBodies = sectionBodies, onLavori = { tab = StartRoute.Tab.LAVORI; open = null },
                    onDone = attentionDone,
                    onAgendaEdit = editAgenda, onStart = { a -> sendPrompt(a.to, a.send) }, onDoneForPerson = doneForPerson,
                    // «Utilizzo» (Franz, 08/10 12:30; unito il 09/10): le schede della quota e «Oggi» in una sezione richiudibile.
                    usage = {
                        state?.let { st ->
                            val ov = remember(st, events, samples, now, snap.freshness) { PhoneOverview.build(st, events, samples, now, java.time.ZoneId.systemDefault(), stale = snap.freshness is Freshness.Stale) }
                            it.pixelbox.cmwatch.mobile.ui.UtilizzoV3(ov.rings, st, kpiPage, kpiData, now, onDetails = goUsage)
                        }
                    },
                    showLavori = !dash, showUsage = !dash, usageFocus = usageFocus, usageSeen = usageSeen, onUsageFocused = { n -> usageSeen = n }, scrollMemo = homeScroll,
                    onSpeak = { t -> speech.toggle(t) },
                    // Contratto 1.90: la sezione «Sistema»; il tasto di un consiglio manda la sua op, il testo del relay dice com'è andata.
                    system = state?.system, ops = state?.ops,
                    // Un foglio sopra la home: col foglio della master a metà o intero la home non scorre da sola (app-posizioni-sistema-27-11 gruppo 6).
                    sheetOpen = masterChat && master != null && !dash,
                    kpiPage = kpiPage, kpiState = state?.let { s -> decisionsPage?.let { p -> it.pixelbox.cmwatch.rules.ProveFuse.withoutTests(p) }?.let { d -> s.copy(decisions = s.decisions?.copy(n = d.n, here = d.here, tasks = d.tasks)) } ?: s }?.let { s -> it.pixelbox.cmwatch.rules.ToccaRules.withItems(s, uItems) }, kpiData = kpiData,
                    // Contratto 1.156: un turno o un file di «Risultati» apre la sessione su quella voce, come un risultato della ricerca.
                    onJump = { n, e -> if (wide) saveCols(it.pixelbox.cmwatch.rules.Tablet.replace(tabletCols, n)) else open = n; searchFocus = n to e },
                    onBox = { b -> boxOpen = b },
                    // Contratto 1.95: «Plugin e skill»; l'elenco è una lettura passiva, gli aggiornamenti mostrano il testo del relay.
                    plugins = state?.plugins?.takeIf { !demo && state.ops?.contains("plugins") == true && state.ops?.contains("plugin_update") == true },
                    onPluginsLoad = { app.pluginsLoad() },
                    onPluginCmd = { op, arg -> app.pluginsCmd(op, arg) },
                    pluginsRunner = app.pluginsRun,
                    onHomeOrder = if (parts == null && state?.ops?.contains("home_order") == true) ({ o -> scope.launch { runCatching { app.repo.command(CmdOp.HOME_ORDER, null, it.pixelbox.cmwatch.rules.HomeOrder.arg(o)) } } }) else null,
                    onSystem = if (!demo) ({ op, arg -> scope.launch {
                        val id = runCatching { app.repo.command(op, null, arg) }.getOrNull()
                        val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                        r?.let { x -> android.widget.Toast.makeText(this@MainActivity, x.text, android.widget.Toast.LENGTH_SHORT).show() }
                    } }) else null,
                    // app-entrata-home-27-11: la prima home del processo entra a blocchi; le colonne della plancia (parts) no.
                    entrance = true,
                )
            }
            val list: @Composable () -> Unit = { listPart(null, null, null) }
            // La plancia del tablet senza sessioni aperte, come la PWA larga (Plancia.svelte, app-tablet-come-pwa-03-11): le colonne per
            // categoria con la loro cifra in testa. app-colonne-master-aperta-02-12: la master è l'ultima colonna, alta e larga quanto le altre
            // (Plancia.withMaster), sempre aperta; prima era il foglio sopra le colonne, a destra, e copriva la terza.
            if (dash) {
                val zone = java.time.ZoneId.systemDefault()
                val head = remember(st, kpiPage, now) { it.pixelbox.cmwatch.rules.Kpi.head(st, kpiPage, now, zone) }
                val doneToday = remember(events, now / 3600) { it.pixelbox.cmwatch.rules.Lavori.done(events, zone, java.time.LocalDate.now(zone)).firstOrNull { d -> d.date == java.time.LocalDate.now(zone) }?.rows.orEmpty() }
                it.pixelbox.cmwatch.mobile.ui.Plancia(
                    // Le sessioni a sé (app-home-sessioni-a-se-08-11, scelta A di Franz 08/11 18:35): la colonna Sessioni prima, poi le
                    // categorie nell'ordine della home, Lavori (Notte, In corso, Esiti e Fatto oggi) in una colonna sua.
                    widthDp, listOf("sessions") + it.pixelbox.cmwatch.rules.HomeCats.decode(st.homeOrder).map { c -> c.id }.filter { id -> id != "out" },
                    head = { pageHeader(null) },
                    column = { parts ->
                        listPart(parts, { part ->
                            it.pixelbox.cmwatch.mobile.ui.DeskHead(if (part == "sessions") "work" else part, head, st, now, open = summary.open.takeIf { part == "sessions" }, master = (masterTodo to it.pixelbox.cmwatch.rules.Suggestions.visible(st, sugDone.toSet(), now).shown.size).takeIf { part == "you" }, progress = (lavoriCount ?: 0).takeIf { part == "work" }) {
                                when (part) {
                                    "you" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.WAITING
                                    "sessions" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.BUSY
                                    "work" -> { open = null; tab = StartRoute.Tab.LAVORI }
                                    "out" -> boxOpen = it.pixelbox.cmwatch.mobile.ui.HomeBox.OUTCOMES
                                    else -> goUsage()
                                }
                            }
                        }, { part ->
                            Column(Modifier.fillMaxWidth()) {
                                when (part) {
                                    "work" -> it.pixelbox.cmwatch.mobile.ui.DeskDone(doneToday) { open = null; tab = StartRoute.Tab.LAVORI }
                                    "out" -> { it.pixelbox.cmwatch.mobile.ui.DeskNight(boxPage, loading = nightRef != null && boxPage == null) { nightOpen = true }; it.pixelbox.cmwatch.mobile.ui.DeskDone(doneToday) { open = null; tab = StartRoute.Tab.LAVORI } }
                                    "tools" -> it.pixelbox.cmwatch.mobile.ui.DeskTools(st) { p -> sendPrompt(it.pixelbox.cmwatch.rules.ContextActions.MASTER, p) }
                                }
                            }
                        })
                    },
                    // app-colonne-master-aperta-02-12 (Franz 02/12 18:34): la master è l'ultima colonna della plancia, sempre aperta; il foglio la
                    // riempie (LocalMasterColumn) e sotto di lui non c'è la home: al suo posto una lista vuota, come prima.
                    sheet = master?.let { m -> ({
                        val hero = remember(masterEntries, m.outcome) { it.pixelbox.cmwatch.rules.MasterHome.hero(masterEntries, m) }
                        CompositionLocalProvider(LocalPageBg provides androidx.compose.ui.graphics.Color.Transparent) {
                            sessionPage(
                                m, masterEntries, { _, _ -> Box(Modifier.fillMaxSize()) }, true,
                                { MasterSheetHead(m, hero, onSpeak = { t -> speech.toggle(t, it.pixelbox.cmwatch.rules.ContextActions.MASTER) }, closed = false) },
                                null, false, null, null,
                            )
                        }
                    }) },
                )
                return@summaryPage
            }
            if (master != null) {
                val hero = remember(masterEntries, master.outcome) { it.pixelbox.cmwatch.rules.MasterHome.hero(masterEntries, master) }
                val homeList: @Composable ColumnScope.((String) -> Unit, (String) -> Unit) -> Unit = { _, _ -> list() }
                // app-posizioni-sistema-27-11 gruppo 4 (B «Foglio»): la master è il foglio sopra la home (MasterSheetBox in SessionSheet),
                // riga · metà · intera; alla riga prende del tutto il posto della barra di prima, con la sua riga in testa al foglio e il
                // campo sotto. La home tiene il suo contenuto (niente riga di icone né schede: servono l'ok di Franz) e la Home in riga
                // non c'è più: la home si vede sopra il foglio. Gruppo 6: lo stesso foglio nella colonna della home del tablet, largo
                // quanto lei; le colonne delle sessioni accanto non si spostano.
                sessionPage(
                    master, masterEntries, homeList, true,
                    { MasterSheetHead(master, hero, onSpeak = { t -> speech.toggle(t, it.pixelbox.cmwatch.rules.ContextActions.MASTER) }, closed = !masterChat) },
                    null,
                    !masterChat, { pageHeader(null) }, null,
                )
            } else Column(Modifier.fillMaxSize()) {
                pageHeader(null)
                // Sul tablet la lista sfuma in fondo verso la card qui sotto (app-home-sfuma-sopra-master-04-11; prima la colonna intera).
                Box(Modifier.weight(1f).then(if (wide) Modifier.homeFadeEnd() else Modifier)) { list() }
                Box(Modifier.padding(16.dp)) {
                    MasterAbsent(launchCard, canLaunch = state?.ops?.contains("reopen") != false, onLaunch = launchMaster)
                }
            }
        }
        val speakingBlock by speech.block.collectAsStateWithLifecycle()
        val speakingWord by speech.word.collectAsStateWithLifecycle()
        // Contratto 1.161 (issue #4): la lettura `close_preview` del Chiudi di una sessione; null senza l'op.
        val closeRead: (suspend (List<String>) -> it.pixelbox.cmwatch.rules.CloseFinished.Preview?)? =
            if (state?.ops?.contains("close_preview") == true) { names ->
                val id = runCatching { app.repo.closePreview(names) }.getOrNull()
                val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                r?.takeIf { x -> x.ok }?.let { x -> it.pixelbox.cmwatch.rules.CloseFinished.read(x.text) }
            } else null
        val speechRate by speech.rate.collectAsStateWithLifecycle()
        // Lo zoom del testo della conversazione, uno per tutte le sessioni, salvato quando le dita si fermano.
        val uiPrefs = remember { getSharedPreferences("ui", MODE_PRIVATE) }
        var chatZoom by remember { mutableStateOf(it.pixelbox.cmwatch.rules.ChatZoom.of(uiPrefs.getFloat("chat_zoom", 1f))) }
        LaunchedEffect(chatZoom) { delay(400); uiPrefs.edit().putFloat("chat_zoom", chatZoom).apply() }
        val lavoriPage: @Composable (it.pixelbox.cmwatch.mobile.ui.LavoriHeader) -> Unit = { header ->
            stateShown?.let { st ->
                val toHome = { tab = StartRoute.Tab.OVERVIEW }
                val noNight: (String) -> Unit = { id -> tapResult(scope, getString(R.string.tap_done)) { app.repo.command(CmdOp.NIGHT_REMOVE, null, id) } }
                // app-lavori-insieme-28-12: la vista d'insieme se il PC ha l'op `works_all`; se no, e per i giorni prima, la pagina di prima.
                it.pixelbox.cmwatch.mobile.ui.LavoriPage(lavori, st, now, header, toHome, { nightOpen = true }, { nightAdding = true }, noNight) { h, part ->
                it.pixelbox.cmwatch.mobile.ui.LavoriScreen(
                    st, agenda, events, now, onWait = if (uItems != null) ({ id -> waitOpen = id }) else null,
                    onBack = toHome, onApprove = approveTask, onAgendaEdit = editAgenda,
                    onStart = { a -> sendPrompt(a.to, a.send) }, onDoneForPerson = doneForPerson,
                    onAddNight = { nightAdding = true }, onRemoveNight = noNight,
                    onNight = { nightOpen = true },
                    // Una riga di Lavori apre la sessione del progetto, se è viva.
                    onSession = { n -> if (st.sessions.any { s -> s.name == n && s.state != it.pixelbox.cmwatch.contract.SessionState.GONE }) {
                        if (!lavori.openIfWork(n, st)) { open = n; tab = StartRoute.Tab.OVERVIEW }
                    } },
                    header = h, part = part, today = lavoriToday, zone = lavoriZone,
                    donePages = donePages, onLoadDay = { d -> askDone(d) },
                    kpi = kpiData,
                )
                }
            }
        }
        // Contratto 1.29: la cronologia di oggi della sessione al centro, per l'ispettore del tablet. Una lettura passiva al
        // minuto, solo con l'app in primo piano; cambiando sessione si riparte da capo.
        var timeline by remember { mutableStateOf<it.pixelbox.cmwatch.contract.TimelinePage?>(null) }
        val timelineOk = demo || state?.ops?.contains("timeline") == true
        val inspected = tabletCols.firstOrNull()
        LaunchedEffect(inspectorOn, inspected, timelineOk) {
            timeline = null
            val name = inspected ?: return@LaunchedEffect
            if (!inspectorOn || !timelineOk) return@LaunchedEffect
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    val zone = java.time.ZoneId.systemDefault()
                    val id = runCatching { app.repo.command(CmdOp.TIMELINE, name, it.pixelbox.cmwatch.rules.Tablet.timelineArg(System.currentTimeMillis() / 1000, zone)) }.getOrNull()
                    if (id != null) {
                        val until = System.currentTimeMillis() + PhoneTerminal.LOST_MS
                        while (System.currentTimeMillis() < until) {
                            val r = app.repo.resultsById.value[id]
                            if (r != null) {
                                if (r.ok) runCatching { ContractJson.decodeTimeline(r.text) }.onSuccess { page -> timeline = page }
                                break
                            }
                            delay(500)
                        }
                        app.repo.forget(id)
                    }
                    delay(60_000)
                }
            }
        }
        // Le altre colonne: ognuna legge la sua conversazione con la cadenza della sessione aperta, nella cache delle
        // conversazioni; quella di `chatName` ha già il giro qui sopra.
        if (columnsOn && transcriptOk && !unsupported) tabletCols.filter { n -> n != chatName }.forEach { name ->
            androidx.compose.runtime.key(name) {
                LaunchedEffect(name) {
                    lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                        var askedAt: Long? = null
                        var pendingId: String? = null
                        var mode = ChatFeed.Page.FRESH
                        var prev = app.repo.snapshot.value.state?.sessions?.firstOrNull { x -> x.name == name }
                        while (true) {
                            if (aroundOf[name] == true) { pendingId?.let { id -> app.repo.forget(id) }; pendingId = null; delay(1_000); continue }
                            val cur = app.repo.snapshot.value.state?.sessions?.firstOrNull { x -> x.name == name }
                            pendingId?.let { id -> app.repo.resultsById.value[id] }?.let { r ->
                                val have = feedCache[name].orEmpty()
                                feedCache[name] = when {
                                    r.ok -> runCatching { ContractJson.decodeTranscript(r.text) }.map { page ->
                                        mode = ChatFeed.mode(page, mode)
                                        if (mode == ChatFeed.Page.FRESH) feedMore[name] = page.more
                                        ChatFeed.append(have, page, mode)
                                    }.getOrDefault(have)
                                    r.text.contains("no entry") -> emptyList()
                                    else -> have
                                }
                                pendingId = null
                            }
                            val answered = pendingId == null
                            val moved = answered && TerminalLive.next(prev, cur) != null
                            prev = cur
                            val t = System.currentTimeMillis()
                            if (moved || PhoneTerminal.shouldAskChat(cur, askedAt, answered, t)) {
                                askedAt = t
                                val have = feedCache[name].orEmpty()
                                mode = if (have.isEmpty()) ChatFeed.Page.FRESH else ChatFeed.Page.AFTER
                                pendingId?.let { id -> app.repo.forget(id) }
                                pendingId = runCatching { app.repo.command(CmdOp.TRANSCRIPT, name, ChatFeed.arg(ChatFeed.anchor(have))) }.getOrNull()
                            }
                            delay(1_000)
                        }
                    }
                }
            }
        }
        // Sul tablet il Registro sta al posto delle colonne; Indietro le riporta.
        BackHandler(enabled = wide && tab == StartRoute.Tab.LAVORI && !settingsOpen && terminal == null && !queueOpen && !searchOpen) { tab = StartRoute.Tab.OVERVIEW }
        // + apre accanto, il filo di quella già in colonna la chiude (app-scheda-sostituisce-04-11, come la PWA larga), nella corsia accanto
        // alla home.
        val tabletSwap = it.pixelbox.cmwatch.mobile.ui.SwapPills(
            tabletCols,
            onAdd = { n -> if (n !in tabletCols) saveCols(it.pixelbox.cmwatch.rules.Tablet.add(tabletCols, n)) },
            onClose = { n -> saveCols(tabletCols - n) },
        )
        val tabletDesk: @Composable (it.pixelbox.cmwatch.contract.State, it.pixelbox.cmwatch.rules.Summary.Model) -> Unit = { st, sm ->
            val deskCols = it.pixelbox.cmwatch.mobile.ui.LocalDeskCols.current ?: tabletCols
            val zone = java.time.ZoneId.systemDefault()
            val rows = remember(sm) { it.pixelbox.cmwatch.rules.Tablet.groups(sm).flatMap { g -> g.second } }
            val lastRows = remember { mutableStateMapOf<String, it.pixelbox.cmwatch.rules.Summary.Row>() }
            androidx.compose.runtime.SideEffect { rows.forEach { r -> lastRows[r.session.name] = r } }
            val first = inspected?.let { n -> st.sessions.firstOrNull { x -> x.name == n } }
            TabletDesk(
                // app-posizioni-sistema-27-11 gruppo 6: con la master la home sta a destra, sotto il suo foglio, e ⇄ non c'è (come Desk.svelte);
                // senza, dal lato scelto.
                home = { summaryPage() }, homeRight = if (sm.master != null) true else homeRight,
                onHomeSide = if (sm.master != null) null else ({ homeRight = !homeRight; tabletPrefs.edit().putBoolean("tablet_home_right", homeRight).apply() }),
                // Uscendo dalla coreografia le colonne di prima (LocalDeskCols), con larghezze uguali se non sono più quelle salvate.
                columns = deskCols, shares = if (deskCols == tabletCols) tabletShares else it.pixelbox.cmwatch.rules.Tablet.Shares.equal(deskCols.size),
                // Lo scambio porta con sé la larghezza della colonna.
                onSwap = { a, b ->
                    saveCols(it.pixelbox.cmwatch.rules.Tablet.swap(tabletCols, a, b))
                    saveShares(tabletShares.toMutableList().also { s -> val x = s[a]; s[a] = s[b]; s[b] = x })
                },
                onShares = saveShares,
                column = { name, drag ->
                    val held = name in heldCols
                    (rows.firstOrNull { r -> r.session.name == name } ?: lastRows[name]?.takeIf { held })?.let { r ->
                        // In colonna una gone non resta: conta come chiusa, e il pannello dice da chi e quando.
                        val gone = st.sessions.firstOrNull { x -> x.name == name && x.state == SessionState.GONE }
                        val ses = if (held) (gone ?: lastSeen[name] ?: r.session).copy(state = SessionState.GONE, question = null) else r.session
                        val phase = CloseSplash.of(
                            name, st.sessions.filter { x -> x.state != SessionState.GONE }, leaving, gone ?: lastSeen[name], now,
                            delivered = leaving?.cmd?.let { id -> results[id] != null } == true,
                        )
                        val drop = { heldCols.remove(name); if (leaving?.name == name) leaving = null }
                        Box(Modifier.reflowColumn(name).fillMaxSize()) {
                            sessionPage(
                                // La testata della sessione resta anche in colonna (Franz, 05/10 10:13): modello, quota, contesto e il
                                // menu ⋮ con Segui, Terminale e Chiudi la sessione.
                                ses, ChatFeed.pageEntries(name, chatName, entriesOwner, entries, feedCache), null, true, null, null, true,
                                { TabletColumnHeader(r.copy(session = ses), now, onClose = { if (held) drop() else saveCols(it.pixelbox.cmwatch.rules.Tablet.toggle(tabletCols, name)) }, drag) }, null,
                            )
                            phase?.let { ph ->
                                CloseSplashOverlay(
                                    ph, onHome = drop, onDismiss = { leaving = null }, onArm = { w -> armClose(name, w) },
                                    onReopen = if (ph is CloseSplash.Phase.Closed && st.ops?.contains("reopen") == true && it.pixelbox.cmwatch.rules.VociAssenti.reopen(st.sessions.firstOrNull { x -> x.name == name })) ({
                                        tapResult(scope, getString(R.string.tap_reopening, name)) { app.repo.command(CmdOp.REOPEN, name, null) }
                                        drop()
                                    }) else null,
                                    column = true,
                                )
                            }
                        }
                    }
                },
                // Senza colonne il cruscotto (variante B, approvata da Franz il 09/10 alle 16:17): Recap e Utilizzo larghi.
                empty = {
                    it.pixelbox.cmwatch.mobile.ui.TabletDashboard(
                        recap = { lavoriPage(it.pixelbox.cmwatch.mobile.ui.LavoriHeader.DESK) },
                        usage = usageContent,
                    )
                },
                // La scheda «Ti aspetta» al posto delle colonne, un pannello come quello di una sessione: il grigio e il bordo delle schede.
                override = waitOpen?.let { w -> ({
                    it.pixelbox.cmwatch.mobile.ui.TiAspettaColumn { waitPage(w, true) }
                    it.pixelbox.cmwatch.mobile.ui.PageBackHandler { waitOpen = null }
                }) } ?: monitorShown?.let { m -> ({
                    it.pixelbox.cmwatch.mobile.ui.TiAspettaColumn { monitorPage(m, true) }
                    it.pixelbox.cmwatch.mobile.ui.PageBackHandler { monitorOpen = null }
                }) } ?: if (tab == StartRoute.Tab.LAVORI) ({ lavoriPage(it.pixelbox.cmwatch.mobile.ui.LavoriHeader.BAR) }) else null,
                swap = tabletSwap,
                // app-colonne-strette-05-11: la colonna senza posto leggibile è una striscia; la X la chiude come quella della testata.
                strip = { name, open ->
                    it.pixelbox.cmwatch.mobile.ui.DeskStrip(st.sessions.firstOrNull { x -> x.name == name }, name, open) {
                        saveCols(it.pixelbox.cmwatch.rules.Tablet.toggle(tabletCols, name))
                    }
                },
                inspector = if (inspectorOn && first != null) ({
                    TabletInspector(it.pixelbox.cmwatch.rules.Tablet.inspect(first, timeline, now, zone), st.quota[first.account]?.h5, loading = timelineOk && timeline == null)
                }) else null,
                // La barra del titolo della finestra: le colonne come schede, a destra la quota delle 5 ore per account.
                caption = {
                    tabletCols.forEach { name ->
                        st.sessions.firstOrNull { x -> x.name == name }?.let { ses ->
                            it.pixelbox.cmwatch.mobile.ui.CaptionTab(ses, onFocus = { fieldFocus.target = name }, onClose = { saveCols(it.pixelbox.cmwatch.rules.Tablet.toggle(tabletCols, name)) })
                        }
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    st.quota.forEach { (acc, q) ->
                        q.h5?.let { h -> Text("$acc · " + getString(R.string.quota_h5_short, h), style = it.pixelbox.cmwatch.mobile.ui.MonoSmall, color = if (q.stale) it.pixelbox.cmwatch.mobile.ui.Cm.waiting else it.pixelbox.cmwatch.mobile.ui.Cm.text2) }
                    }
                },
            )
        }
        val headsPrefs = remember { getSharedPreferences("heads_up", MODE_PRIVATE) }
        var headsSeen by remember { mutableStateOf(headsPrefs.getStringSet("seen", emptySet()).orEmpty().toSet()) }
        CompositionLocalProvider(
            it.pixelbox.cmwatch.mobile.ui.LocalHeadsUp provides it.pixelbox.cmwatch.mobile.ui.HeadsUpActions(headsSeen, { k -> headsSeen = headsSeen + k; headsPrefs.edit().putStringSet("seen", headsSeen).apply() }, { n, p -> sendPrompt(n, p) }),
            it.pixelbox.cmwatch.mobile.ui.LocalTaskLinks provides it.pixelbox.cmwatch.mobile.ui.TaskLinks(remember(state?.commitments) { it.pixelbox.cmwatch.rules.ChatNames.names(state) }) { open = null; tab = StartRoute.Tab.LAVORI },
            // Contratto 1.161 (issue #4): il Chiudi di una sessione legge prima `close_preview`, per non offrirlo su un lavoro in sottofondo.
            it.pixelbox.cmwatch.mobile.ui.LocalClosePreview provides closeRead,
            // app-chiudi-subito-02-12: «Chiudi subito» della carta di chiusura, dopo la sua conferma.
            it.pixelbox.cmwatch.mobile.ui.LocalCloseNow provides (if (state?.ops?.contains("close") == true) ({ n: String -> armClose(n, "immediate") }) else null),
            // app-doppioni-08-12 (contratto 1.174): «Chiudi il doppione» dopo la conferma nella scheda; l'esito del relay (chiuso, o perché
            // no: aperta in una finestra al PC, non più un doppione…) lo dice l'avviso.
            it.pixelbox.cmwatch.mobile.ui.LocalCloseDuplicate provides (if (state?.ops?.contains("close_duplicate") == true) ({ n: String ->
                scope.launch {
                    val r = app.repo.closeDuplicate(n)
                    android.widget.Toast.makeText(this@MainActivity, r?.text?.takeIf { it.isNotBlank() } ?: getString(R.string.dup_close_no_answer), android.widget.Toast.LENGTH_LONG).show()
                }
                Unit
            }) else null),
            LocalSpeaking provides speaking, LocalSpeakingBlock provides speakingBlock, it.pixelbox.cmwatch.mobile.ui.LocalSpeakingWord provides speakingWord, LocalBlocksOf provides speech::blocksOf,
            it.pixelbox.cmwatch.mobile.ui.LocalSpeakText provides { t: String -> speech.toggle(t) },
            it.pixelbox.cmwatch.mobile.ui.LocalApprovalClose provides closeTask,
            LocalSpeechRate provides speechRate, LocalSetSpeechRate provides speech::setRateNow,
            it.pixelbox.cmwatch.mobile.ui.LocalFieldFocus provides fieldFocus,
            it.pixelbox.cmwatch.mobile.ui.LocalPromptBoxes provides promptBoxes,
            it.pixelbox.cmwatch.mobile.ui.LocalSessionBoxes provides sessionBoxes,
            it.pixelbox.cmwatch.mobile.ui.LocalRecurring provides state?.recurring.orEmpty(),
            LocalChatZoom provides chatZoom, LocalSetChatZoom provides { z: Float -> chatZoom = z },
            it.pixelbox.cmwatch.mobile.ui.LocalCardsOnScreen provides cardsOnScreen,
            it.pixelbox.cmwatch.mobile.ui.LocalAgendaNight provides agendaNight,
            it.pixelbox.cmwatch.mobile.ui.LocalMonitorRefresh provides monitorRefreshUi,
            it.pixelbox.cmwatch.mobile.ui.LocalWaitFiles provides waitFiles(),
        ) {
        it.pixelbox.cmwatch.mobile.ui.PageIn(fromStart = true, animate = cameBack) {
        // Prima del primo stato lo scheletro con la forma che arriva, mai la pagina del telefono; arrivato lo stato, la pagina
        // entra in un terzo della coreografia (come `.pboot` della web).
        val bootSeen = remember { booleanArrayOf(false) }
        // app-ospite-12-12 (contratto 1.177): abbinata con un QR d'ospite, l'app è solo questo: la home a elenco delle pratiche, la chat di
        // una sessione, le impostazioni minime. Niente master, Lavori, Risorse, menu, tabellone: lo stato dell'ospite non li ha comunque.
        val guestNow = state?.guest
        if (guestNow != null && state != null) {
            GuestMain(state, guestNow, open, { n -> open = n }, now, (snap.freshness as? Freshness.Stale)?.minutes) { sx ->
                sessionPage(sx, ChatFeed.pageEntries(sx.name, chatName, entriesOwner, entries, feedCache), null, true, null, null, true, {
                    it.pixelbox.cmwatch.mobile.ui.GuestSessionBar(sx.name) { open = null }
                }, null)
            }
        } else
        if (wide && (state == null || summary == null)) { bootSeen[0] = true; it.pixelbox.cmwatch.mobile.ui.TabletBoot(seenCols.size, widthDp, master = true) }
        else if (wide && state != null && summary != null) SharedTransitionLayout(Modifier.then(if (!bootSeen[0]) Modifier else {
            val boot = remember { androidx.compose.animation.core.Animatable(0f) }
            val bootOff = animationsOff()
            LaunchedEffect(Unit) { if (bootOff) boot.snapTo(1f) else boot.animateTo(1f, androidx.compose.animation.core.tween((it.pixelbox.cmwatch.rules.HomeReflow.DURATION_MS * 0.35f).toInt())) }
            Modifier.alpha(boot.value)
        })) {
            // La plancia e le colonne: una sola coreografia nei due versi (app-home-riposiziona-animata-04-11). Le schede, la
            // colonna aperta e la master passano da una vista all'altra coi bordi condivisi (reflow); il resto entra ed esce
            // fermo; col movimento ridotto solo un'assolvenza breve.
            val reflowOff = animationsOff()
            // La sessione che è diventata colonna l'ultima volta: chiudendola, la sua scheda della plancia le dà il cambio.
            val reflowCard = remember { arrayOfNulls<String>(1) }
            tabletCols.singleOrNull()?.let { reflowCard[0] = it }
            AnimatedContent(
                DeskView(deskDashboard, tabletCols),
                transitionSpec = {
                    if (reflowOff) fadeIn(androidx.compose.animation.core.tween(it.pixelbox.cmwatch.rules.HomeReflow.REDUCED_FADE_MS)) togetherWith fadeOut(androidx.compose.animation.core.tween(it.pixelbox.cmwatch.rules.HomeReflow.REDUCED_FADE_MS))
                    else EnterTransition.None togetherWith ExitTransition.None
                },
                contentKey = { v -> v.dash }, label = "reflow",
            ) { view ->
            CompositionLocalProvider(
                LocalReflow provides Fly(this@SharedTransitionLayout, this@AnimatedContent).takeIf { !reflowOff },
                LocalDeskDash provides view.dash, LocalDeskCols provides view.cols,
                // La prima colonna aperta prende il nome della sua scheda.
                LocalReflowFocus provides view.cols.singleOrNull()?.takeIf { !view.dash },
                it.pixelbox.cmwatch.mobile.ui.LocalReflowCard provides reflowCard[0],
            ) {
            if (view.dash) summaryPage() else tabletDesk(state, summary)
            }
            }
        } else
        AppShell(
            tab, demo, onTab = { tab = it; open = null }, onSettings = { settingsOpen = true },
            sessions = state?.let { st -> PhoneBoard.sections(st).flatMap { sec -> sec.sessions } }.orEmpty(),
            // La master dal menu in alto apre la sua chat come le altre (design 03/10); «Tutte le sessioni» torna al riepilogo.
            current = open, onPick = { n -> val g = StartRoute.go(n, it.pixelbox.cmwatch.rules.ContextActions.masterTarget(state)); open = g.open; masterChat = g.masterChat; if (g.open == null) tab = StartRoute.Tab.OVERVIEW },
            onQuadro = goUsage, onSearch = { searchOpen = true }, onLaunch = { launching = true },
            onNight = { nightOpen = true },
            host = host, stale = snap.freshness is Freshness.Stale,
            staleMinutes = (snap.freshness as? Freshness.Stale)?.minutes.takeIf { state != null },
            updated = updatedLabel(snap.freshness),
            openCount = summary?.open ?: 0,
            // Con la master espansa la quota sotto la barra lascia spazio alla sua conversazione.
            masterChat = masterChat && masterName != null, masterScreen = masterChat && masterName != null && !wide && open == null && tab == StartRoute.Tab.OVERVIEW, now = now, onClosed = { closedOpen = true }, pagedHeaders = true,
            quota = state?.let { st -> {
                val rings = remember(st, events, samples, now, snap.freshness) {
                    PhoneOverview.build(st, events, samples, now, java.time.ZoneId.systemDefault(), stale = snap.freshness is Freshness.Stale).rings
                }
                QuotaLine(rings, onOpen = goUsage)
            } },
            // Tirare giù chiede lo stato al PC; la rotella resta finché la risposta arriva o la richiesta fallisce.
            onRefresh = if (open == null) ({ refreshing = true; scope.launch { app.repo.refresh(); refreshing = false } }) else null,
            refreshing = refreshing,
        ) { page ->
            // Lavori entra da destra come le altre pagine; tornando, la home rientra da sinistra (Franz, 10/10 15:59).
            val diaryNow = page == StartRoute.Tab.LAVORI && open == null
            val diaryWas = remember { booleanArrayOf(false) }
            val diaryBack = diaryWas[0] && !diaryNow
            diaryWas[0] = diaryNow
            if (diaryNow) {
                it.pixelbox.cmwatch.mobile.ui.PageIn { lavoriPage(it.pixelbox.cmwatch.mobile.ui.LavoriHeader.NONE) }
                return@AppShell
            }
            it.pixelbox.cmwatch.mobile.ui.PageIn(fromStart = true, animate = diaryBack) {
            SharedTransitionLayout {
                val sideOff = animationsOff()
                flight.AnimatedContent(
                    transitionSpec = { it.pixelbox.cmwatch.mobile.ui.flySpec(targetState != null, flyByCard, sideOff) },
                    contentKey = { it != null },
                ) { name ->
                    CompositionLocalProvider(LocalFly provides Fly(this@SharedTransitionLayout, this@AnimatedContent, enabled = flyByCard, flight = seek)) {
                        // Scorrimento laterale fra riepilogo e sessioni (Franz, 03/10 15:59): il riepilogo è sempre la prima
                        // pagina (`null`), poi le sessioni nell'ordine della regia (Franz, 30/09: «lo scroll laterale tra
                        // sessioni»). La pagina ferma decide la sessione aperta, e il menu in alto la segue.
                        // Solo il contenuto di destinazione segue la pagina: durante l'uscita (gesto indietro, volo verso la
                        // card) quello che se ne va non deve riaprire né spostarsi. Attivo = la sua chiave (sessione aperta sì/no)
                        // è quella di adesso; il nome della sessione può cambiare restando nello stesso contenuto (menu in alto).
                        // Transizione C: la home non è più la prima pagina della fila; ci si torna col volo (Indietro, o il dito verso
                        // destra sulla prima sessione), mai scorrendo di lato.
                        if (name == null) {
                            // Il dito verso sinistra sulla home apre la prima sessione della fila (Franz, 09/10 20:38: «non si può
                            // più scorrere le sessioni partendo dalla home?»): guida il volo della sua card, lo specchio del dito
                            // verso destra che la richiude; lasciato oltre un terzo, o con uno slancio, la sessione si apre, se no
                            // torna nella card. Senza la card sullo schermo la pagina entra di lato. Con la master aperta no.
                            val widthPx = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
                            val stateNow by rememberUpdatedState(state)
                            var pulled by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                            LaunchedEffect(flyStale.intValue) { pulled = 0f; pullFirst = null }
                            LaunchedEffect(seek) {
                                androidx.compose.runtime.snapshotFlow { pulled }.collectLatest { d ->
                                    val f = pullFirst
                                    if (d > 0f && f != null) seek.follow((d / widthPx).coerceIn(0f, 0.999f), f) { pulled > 0f }
                                }
                            }
                            Box(Modifier.fillMaxSize().pointerInput(masterChat) {
                                if (masterChat) return@pointerInput
                                val speed = androidx.compose.ui.input.pointer.util.VelocityTracker()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    // Solo verso sinistra: il dito verso destra resta a quello che sta sotto.
                                    var over = 0f
                                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, o -> if (o < 0f) { change.consume(); over = o } }
                                        ?: return@awaitEachGesture
                                    val f = it.pixelbox.cmwatch.rules.SwipePages.of(stateNow, null).firstOrNull { p -> p != null } ?: return@awaitEachGesture
                                    flyByCard = cardsOnScreen.containsKey(f)
                                    it.pixelbox.cmwatch.mobile.ui.flyLog("dito apre $f card $flyByCard")
                                    pullFirst = f
                                    speed.resetTracking()
                                    speed.addPointerInputChange(drag)
                                    pulled = -over
                                    var done = false
                                    try {
                                        done = horizontalDrag(drag.id) { c ->
                                            speed.addPointerInputChange(c)
                                            pulled = (pulled - c.positionChange().x).coerceAtLeast(0f)
                                            c.consume()
                                        }
                                    } finally {
                                        // Gesto cancellato (pointerInput che riparte): il rilascio non arriverà, si torna indietro.
                                        if (!done && pulled > 0f) { pulled = 0f; pullFirst = null; scope.launch { seek.land(null) } }
                                    }
                                    it.pixelbox.cmwatch.mobile.ui.flyLog("dito lascia ${pulled / widthPx} v ${speed.calculateVelocity().x} fatto $done")
                                    if (done && pulled > 0f && (pulled / widthPx > 0.33f || speed.calculateVelocity().x < -1200f)) {
                                        // Il volo riparte subito verso la sessione, da qui: attraverso `open` e i suoi effetti partiva dopo
                                        // 0,6-1 s (Main è troppo grande per il compilatore e ogni ricomposizione è lenta), e intanto la guardia
                                        // qui sopra trovava la frazione ferma e il bersaglio ancora la home, e la riportava lì (registrazione
                                        // nell'emulatore del 09/11 21:07: la pagina piena e poi la home in un lampo).
                                        pulled = 0f; open = f; flyTarget = f; pullFirst = null
                                        scope.launch { seek.land(f) }
                                    }
                                    else if (pulled > 0f) { pulled = 0f; pullFirst = null; scope.launch { seek.land(null) } }
                                    else pullFirst = null
                                }
                            }) { summaryPage() }
                        } else {
                        val active = (name != null) == (flyTarget != null)
                        val target = if (active) open else name
                        // Mentre si scorre fra le sessioni l'ordine resta quello di prima (Franz, 09/10 15:46: al rilascio la sessione
                        // aperta diventava letta, cambiava gruppo e le pagine si riordinavano sotto il dito); sul riepilogo si rifà.
                        val lastPages = remember { arrayOf<List<String?>>(emptyList()) }
                        val pages = remember(state?.sessions, target) {
                            val fresh = it.pixelbox.cmwatch.rules.SwipePages.of(state, target).filter { p -> p != null }
                            (if (target == null) fresh else it.pixelbox.cmwatch.rules.SwipePages.stable(lastPages[0], fresh)).also { p -> if (p != lastPages[0]) it.pixelbox.cmwatch.mobile.ui.flyLog("pagine $p bersaglio $target"); lastPages[0] = p }
                        }
                        val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = pages.indexOf(target).coerceAtLeast(0)) { pages.size }
                        val currentPages by rememberUpdatedState(pages)
                        // Una decisione sola fra lo scorrimento del dito e il riallineamento alla sessione aperta (`SwipePages.step`).
                        // Solo uno scorrimento cambia la sessione aperta; la pagina vista quando il contenuto si riattiva è quella
                        // vecchia e non annulla la scelta del menu in alto (dal vivo 03/10 16:40). Dopo un riordino delle pagine il
                        // pager poteva restare su un'altra sessione, e la chat a schermo non si rileggeva più (07/10 16:09).
                        LaunchedEffect(pager, active) {
                            if (!active) return@LaunchedEffect
                            var prev: Int? = null
                            androidx.compose.runtime.snapshotFlow { Pair(pager.settledPage, pager.isScrollInProgress) to Pair(currentPages, open) }
                                .collect { (pos, sel) ->
                                    val (p, scrolling) = pos
                                    val (pp, o) = sel
                                    val settledMoved = prev != p
                                    val step = it.pixelbox.cmwatch.rules.SwipePages.step(prev, p, scrolling, pp, o)
                                    if (step != it.pixelbox.cmwatch.rules.SwipePages.Step.None) it.pixelbox.cmwatch.mobile.ui.flyLog("pager $step ferma $p prima $prev aperta $o pagine $pp")
                                    when (step) {
                                        is it.pixelbox.cmwatch.rules.SwipePages.Step.Open -> {
                                            swipeSet = true
                                            open = step.name
                                            // Sul riepilogo si torna anche dal Registro: la prima pagina è sempre il riepilogo.
                                            if (step.name == null) tab = StartRoute.Tab.OVERVIEW
                                        }
                                        // Una pagina accanto si raggiunge scorrendo, come col dito; una lontana subito, senza attraversare le altre.
                                        is it.pixelbox.cmwatch.rules.SwipePages.Step.ScrollTo ->
                                            if (kotlin.math.abs(step.page - pager.currentPage) == 1) pager.animateScrollToPage(step.page) else pager.scrollToPage(step.page)
                                        it.pixelbox.cmwatch.rules.SwipePages.Step.None -> Unit
                                    }
                                    if (!scrolling) prev = p
                                    if (settledMoved) {
                                        // Il cursore segue la pagina che si vede (Franz, 04/10 20:53): il pager teneva viva quella di prima
                                        // e il testo scritto finiva lì. Sul riepilogo, che non ha campo, la tastiera si chiude.
                                        val shown = pp.getOrNull(p)
                                        val owner = fieldFocus.owner
                                        if (owner != null && owner != shown) { if (shown != null) fieldFocus.target = shown else focusManager.clearFocus() }
                                    }
                                }
                        }
                        // Il dito verso destra sulla prima sessione richiude la pagina nella sua card (o la riporta di lato): guida
                        // il volo all'indietro come il gesto Indietro; lasciato oltre un terzo, o con uno slancio, arriva alla home.
                        val widthPx = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
                        val flyNow by rememberUpdatedState(flyTarget)
                        var dragged by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                        LaunchedEffect(flyStale.intValue) { dragged = 0f }
                        LaunchedEffect(seek) {
                            androidx.compose.runtime.snapshotFlow { dragged }.collectLatest { d -> if (d > 0f) seek.follow((d / widthPx).coerceIn(0f, 0.999f), null) { dragged > 0f } }
                        }
                        val backDrag = remember(pager) {
                            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                                override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                                    // Il dito torna indietro dopo aver cominciato a richiudere: prima si riapre la pagina.
                                    if (dragged <= 0f || available.x >= 0f) return androidx.compose.ui.geometry.Offset.Zero
                                    val use = maxOf(available.x, -dragged)
                                    dragged += use
                                    return androidx.compose.ui.geometry.Offset(use, 0f)
                                }
                                override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                                    if (source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput || available.x <= 0f || pager.currentPage != 0 || flyNow == null) return androidx.compose.ui.geometry.Offset.Zero
                                    dragged += available.x
                                    return androidx.compose.ui.geometry.Offset(available.x, 0f)
                                }
                                override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                                    if (dragged <= 0f) return androidx.compose.ui.unit.Velocity.Zero
                                    val home = dragged / widthPx > 0.33f || available.x > 1200f
                                    it.pixelbox.cmwatch.mobile.ui.flyLog("dito chiude ${dragged / widthPx} v ${available.x} home $home")
                                    dragged = 0f
                                    if (home) { open = null; flyTarget = null; scope.launch { seek.land(null) } } else scope.launch { seek.land(flyNow) }
                                    return available
                                }
                            }
                        }
                        androidx.compose.foundation.pager.HorizontalPager(pager, modifier = Modifier.nestedScroll(backDrag), key = { pages[it] ?: SUMMARY_PAGE }, beyondViewportPageCount = 0) { page ->
                            val n = pages[page]
                            // La sessione aperta appena uscita dallo stato resta com'era, chiusa, sotto il pannello di chiusura.
                            val session = n?.let { x -> state?.sessions?.firstOrNull { it.name == x } ?: lastSeen[x]?.takeIf { x == target }?.copy(state = SessionState.GONE, question = null)
                                // Contratto 1.82: la conversazione chiusa aperta dalla Notte, in sola lettura, su un segnaposto chiuso.
                                ?: x.takeIf { y -> y in sidOf }?.let { _ -> it.pixelbox.cmwatch.contract.Session(id = x, name = x, account = "", project = "", state = SessionState.GONE, since = 0) } }
                            if (session == null) {
                                // Il riepilogo; sotto la scheda, durante il gesto indietro, è questa pagina.
                                if (n == null) summaryPage()
                                return@HorizontalPager
                            }
                            // La conversazione della pagina: quella dal vivo per la sessione aperta (o che il dito sta aprendo), l'ultima letta per le vicine.
                            val pageEntries = ChatFeed.pageEntries(session.name, chatName, entriesOwner, entries, feedCache)
                            Box(Modifier.fillMaxSize()) {
                                sessionPage(session, pageEntries, null, true, null, null, true, { pageHeader(session.name) }, null)
                                if (session.name == open) splash?.let { ph ->
                                    CloseSplashOverlay(
                                        ph, onHome = splashHome, onDismiss = { leaving = null }, onArm = { w -> armClose(session.name, w) },
                                        onReopen = if (ph is CloseSplash.Phase.Closed && state?.ops?.contains("reopen") == true) ({
                                            val name = ph.name
                                            scope.launch { runCatching { app.repo.command(CmdOp.REOPEN, name, null) } }
                                            splashHome()
                                        }) else null,
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
            }
        }
        }
        }
        // Voce 4 di app-animazioni-seconde-26-11: l'avviso con «Annulla», sopra tutto.
        it.pixelbox.cmwatch.mobile.ui.UndoSnack()
        // Contratto 1.26 (dal vivo 02/10 17:10: /state porta 5 progetti su 98): all'apertura di Lancia o della notte si chiede
        // al PC l'elenco completo; finché non arriva, o con un relay senza l'op, restano quelli di /state.
        var projectsId by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(launching || nightAdding) {
            if ((launching || nightAdding) && state?.ops?.contains("projects") == true) {
                projectsId = runCatching { app.repo.command(CmdOp.PROJECTS, null, null) }.getOrNull()
            }
        }
        val allProjects = projectsId?.let { results[it] }?.takeIf { it.ok }
            ?.let { r -> runCatching { it.pixelbox.cmwatch.contract.ContractJson.decodeProjects(r.text).projects }.getOrNull() }
        if (nightAdding && state != null) {
            // Le schede del Recap da spuntare (contratto 1.49): l'agenda si chiede all'apertura se non è ancora arrivata.
            LaunchedEffect(Unit) { if (canAgenda && agenda == null) askAgenda() }
            val nightCards = remember(agenda) { it.pixelbox.cmwatch.rules.RecapAgenda.night(agenda, java.time.LocalDate.now()) }
            val doText = getString(R.string.recap_do_text); val doRef = getString(R.string.recap_do_ref)
            ModalBottomSheet(onDismissRequest = { nightAdding = false }) {
                LaunchSheet(
                    state, action = R.string.night_add, projects = allProjects ?: state.projects,
                    top = agendaNight?.takeIf { nightCards.isNotEmpty() }?.let { n -> {
                        it.pixelbox.cmwatch.mobile.ui.NightAgendaPicker(nightCards) { rows ->
                            nightAdding = false
                            n.queue(rows.map { r -> it.pixelbox.cmwatch.rules.RecapAgenda.doIt(r, doText, doRef).send })
                        }
                    } },
                ) { project, prompt ->
                    nightAdding = false
                    if (prompt.isNotBlank()) scope.launch { app.repo.command(CmdOp.NIGHT_ADD, null, project.path, prompt) }
                }
            }
        }
        // app-file-originali-02-12 (Franz 02/12 19:06): un'immagine oltre il limite si manda ridotta solo con «Manda ridotta»; chiuso il pannello è un no.
        shrinkAsk?.let { a ->
            it.pixelbox.cmwatch.mobile.ui.ShrinkOfferSheet(
                a.name, android.text.format.Formatter.formatShortFileSize(this@MainActivity, a.size), android.text.format.Formatter.formatShortFileSize(this@MainActivity, a.limit), a.incoming,
            ) { yes -> a.answer.complete(yes) }
        }
        // La conferma di «Scarica» (Franz, 10/10 06:50).
        savedFile?.let { f ->
            ModalBottomSheet(onDismissRequest = { savedFile = null }, containerColor = it.pixelbox.cmwatch.mobile.ui.Cm.surface) {
                it.pixelbox.cmwatch.mobile.ui.FileSavedContent(
                    f, onOpen = { savedFile = null; openSaved(f) },
                    onFolder = if (f.inDownloads) ({ savedFile = null; openDownloads() }) else null,
                    onElsewhere = if (f.inDownloads) ({ savedFile = null; saveElsewhere(f.path, f.name, f.mime) }) else null,
                )
            }
        }
        // «Chiuse · N» del riepilogo: l'elenco delle chiuse con «Riapri».
        if (closedOpen && summary != null) {
            ModalBottomSheet(onDismissRequest = { closedOpen = false }, containerColor = it.pixelbox.cmwatch.mobile.ui.Cm.surface) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(resources.getQuantityString(R.plurals.summary_closed, summary.closed.size, summary.closed.size), style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = it.pixelbox.cmwatch.mobile.ui.Cm.text)
                    summary.closed.forEach { s ->
                        // Contratto 1.84 (B4): lo stato salvato alla chiusura, e «Riprendi» quando c'è l'id della conversazione.
                        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SessionBadge(s, 20.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(s.name, color = it.pixelbox.cmwatch.mobile.ui.Cm.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
                                val small = androidx.compose.material3.MaterialTheme.typography.bodySmall
                                // app-play-lettura-ovunque-27-11: esito, prossimo passo e file salvati, ognuno col ▶ se va oltre una riga.
                                s.closed?.outcome?.let { o -> it.pixelbox.cmwatch.mobile.ui.LongText(getString(R.string.close_saves_outcome, o), style = small, color = it.pixelbox.cmwatch.mobile.ui.Cm.text2) }
                                s.closed?.next?.let { nx -> it.pixelbox.cmwatch.mobile.ui.LongText(getString(R.string.close_saves_next, nx), style = small, color = it.pixelbox.cmwatch.mobile.ui.Cm.text2) }
                                s.closed?.dirtyN?.takeIf { d -> d > 0 }?.let { n -> it.pixelbox.cmwatch.mobile.ui.LongText(getString(R.string.close_dirty, n, s.closed?.dirty.orEmpty().take(3).joinToString(", ")), style = small, color = it.pixelbox.cmwatch.mobile.ui.Cm.briefWarn) }
                            }
                            androidx.compose.material3.FilledTonalButton(onClick = { closedOpen = false; scope.launch { runCatching { app.repo.command(CmdOp.REOPEN, s.name, null) } } }) { Text(getString(if (s.closed?.sessionId != null) R.string.resume_saved else R.string.reopen)) }
                        }
                    }
                }
            }
        }
        if (launching && state != null) {
            ModalBottomSheet(onDismissRequest = { launching = false }) {
                LaunchSheet(state, projects = allProjects ?: state.projects, onSession = { name, reopen ->
                    launching = false
                    // Contratto 1.161 (issue #4): Riapri solo una sessione chiusa; una aperta si apre e basta.
                    if (reopen && it.pixelbox.cmwatch.rules.VociAssenti.reopen(state.sessions.firstOrNull { x -> x.name == name })) scope.launch { app.repo.command(CmdOp.REOPEN, name, null) } else { open = name }
                }, onNewProject = if (state.ops?.contains("project_new") == true && !state.projectParents.isNullOrEmpty()) ({ parent, name, first, confirm ->
                    // Contratto 1.64: un comando per tocco, e il suo esito; riuscito, si apre la sessione nata.
                    val id = runCatching { app.repo.command(CmdOp.PROJECT_NEW, null, parent, name, confirm = confirm.takeIf { c -> c }, prompt = first.ifBlank { null }) }.getOrNull()
                    val r = id?.let { i -> kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(i) }[i] } }
                    if (r?.ok == true) { launching = false; r.session?.let { n -> watched.touch(n); open = n } }
                    r
                }) else null) { project, first ->
                    launching = false
                    scope.launch { app.repo.command(CmdOp.LAUNCH, null, project.path, first.ifBlank { null }) }
                }
            }
        }
    }

    /**
     * Un'immagine dalla barra di scrittura: ridotta come in «Condividi» (contratto 1.19), mandata con `report`, e una copia
     * locale per l'anteprima nel fumetto della chat.
     */
    /** Il «aggiornato» del menu; col PC lento (contratto 1.43) dice di quanti secondi era vecchio lo stato pubblicato. */
    private fun updatedLabel(f: Freshness): String = when (f) {
        is Freshness.Stale -> getString(R.string.menu_updated_ago, f.minutes)
        is Freshness.Slow -> getString(R.string.menu_updated_slow, f.lagS)
        Freshness.Fresh -> getString(R.string.menu_updated_now)
    }

    private fun fileUri(file: java.io.File): Uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", file)

    /** «Salva altrove»: il file copiato dove punta `uri`, scelto col foglio «Salva» di sistema; false se non riesce (lo dice). */
    private suspend fun saveTo(uri: Uri, file: java.io.File, name: String): Boolean {
        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } } ?: error("open") }.isSuccess
        }
        if (!ok) android.widget.Toast.makeText(this, getString(R.string.file_save_failed, name), android.widget.Toast.LENGTH_LONG).show()
        return ok
    }

    /** «Scarica»: la copia in Download con il nome del file; il suo indirizzo, o null se non riesce (lo dice). */
    private suspend fun saveToDownloads(file: java.io.File, name: String, mime: String?): Uri? {
        val uri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name)
                    put(android.provider.MediaStore.Downloads.MIME_TYPE, mime ?: "application/octet-stream")
                }
                val u = contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("insert")
                contentResolver.openOutputStream(u)?.use { out -> file.inputStream().use { it.copyTo(out) } } ?: error("open")
                u
            }.getOrNull()
        }
        if (uri == null) android.widget.Toast.makeText(this, getString(R.string.file_save_failed, name), android.widget.Toast.LENGTH_LONG).show()
        return uri
    }

    /** «Apri» nella conferma: il file salvato all'app di sistema che lo apre. */
    private fun openSaved(f: it.pixelbox.cmwatch.mobile.ui.SavedFile) {
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(f.uri), f.mime ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { startActivity(view) }.onFailure { android.widget.Toast.makeText(this, getString(R.string.file_no_app), android.widget.Toast.LENGTH_LONG).show() }
    }

    /** «Apri la cartella»: i download del telefono nell'app File. */
    private fun openDownloads() {
        runCatching { startActivity(Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { android.widget.Toast.makeText(this, getString(R.string.file_no_app), android.widget.Toast.LENGTH_LONG).show() }
    }

    /** «Copia»: il testo dei file di testo, l'immagine delle immagini; sugli altri il tasto non c'è (FileActions.canCopy). */
    private fun copyFile(file: java.io.File, name: String, mime: String?) {
        val cm = getSystemService(android.content.ClipboardManager::class.java)
        val clip = when (it.pixelbox.cmwatch.rules.FileActions.copyKind(mime)) {
            it.pixelbox.cmwatch.rules.FileActions.CopyKind.TEXT -> android.content.ClipData.newPlainText(name, file.readText())
            it.pixelbox.cmwatch.rules.FileActions.CopyKind.IMAGE -> android.content.ClipData.newUri(contentResolver, name, fileUri(file))
            it.pixelbox.cmwatch.rules.FileActions.CopyKind.NONE -> return
        }
        cm.setPrimaryClip(clip)
        // Da Android 13 il sistema mostra già la sua conferma della copia.
    }

    /** «Condividi»: il foglio di sistema con il file. */
    private fun shareFile(file: java.io.File, mime: String?) {
        val uri = fileUri(file)
        val send = Intent(Intent.ACTION_SEND).setType(mime ?: "*/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = android.content.ClipData.newRawUri(null, uri)
        startActivity(Intent.createChooser(send, null))
    }

    /** «Condividi tutti»: il foglio di sistema con tutti i file del gruppo. */
    private fun shareFiles(files: List<java.io.File>, type: String) {
        val uris = files.map { fileUri(it) }
        val send = Intent(Intent.ACTION_SEND_MULTIPLE).setType(type).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = android.content.ClipData.newRawUri(null, uris[0]).apply { uris.drop(1).forEach { addItem(android.content.ClipData.Item(it)) } }
        startActivity(Intent.createChooser(send, null))
    }

    /** Un file scaricato dalla chat all'app di sistema che lo apre; senza un'app adatta, lo si dice. */
    private fun viewFile(file: java.io.File, mime: String?) {
        val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", file)
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { startActivity(view) }.onFailure {
            android.widget.Toast.makeText(this, getString(R.string.file_no_app), android.widget.Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Un allegato dalla barra di scrittura: le immagini originali (app-file-originali-02-12; oltre il limite ridotte solo col sì); con un
     * relay 1.28 (`share.any`) ogni altro file così com'è, con il suo nome. Oltre il limite si dice subito, senza leggerlo in memoria.
     */
    private fun attachAny(session: String, uri: Uri, text: String, share: it.pixelbox.cmwatch.contract.Share?) {
        val mime = contentResolver.getType(uri) ?: "application/octet-stream"
        if (mime.startsWith("image/")) { attachImage(session, uri, text, share); return }
        app.filmati.chosen(uri)?.let { film -> sendFilm(session, uri, text, film, share); return }
        if (share?.any != true) {
            android.widget.Toast.makeText(this, getString(R.string.share_file_unsupported), android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val (name, size) = runCatching {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) (c.getString(0) ?: "file") to (if (c.isNull(1)) -1L else c.getLong(1)) else null
            }
        }.getOrNull() ?: ("file" to -1L)
        // Il nodo unico codifica il file due volte in base64 (circa 16/9 del file); con i pezzi (contratto 1.48) vale il tetto sul
        // file intero, 50 MB: il conto sta in ShareLimits.
        val limit = it.pixelbox.cmwatch.rules.ShareLimits.maxFileBytes(share)
        if (size > limit) {
            android.widget.Toast.makeText(this, getString(R.string.file_too_big, android.text.format.Formatter.formatShortFileSize(this, limit)), android.widget.Toast.LENGTH_LONG).show()
            return
        }
        app.scope.launch {
            val bytes = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull() ?: return@launch
            sendFile(session, bytes, name, mime, text, share)
        }
    }

    /**
     * app-filma-28-12: un filmato dal suo foglio. È già sul PC e non sale di nuovo, salvo che lì sia scaduto; le parole rilette vanno col
     * `report`, e restano con la copia nella cache per «Riprova».
     */
    private fun sendFilm(session: String, uri: Uri, text: String, film: Filmati.Chosen, share: it.pixelbox.cmwatch.contract.Share?) {
        val id = java.util.UUID.randomUUID().toString()
        val name = app.fileName(uri)
        val mime = app.filmMime(uri)
        app.scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val copy = runCatching {
                java.io.File(java.io.File(cacheDir, "sent-files").apply { mkdirs() }, id).also { f -> contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } } }
            }.getOrNull()?.let { f ->
                // app-note-supervisor-01-01: una copia vuota non si tiene, e un filmato vuoto non parte. Uno già sul PC va col suo id, senza byte.
                if (f.length() > 0) return@let f
                f.delete()
                if (film.id == null) { sayEmpty(name); return@launch }
                null
            }
            val shown = listOfNotNull(getString(R.string.attached_file, name), text.takeIf { it.isNotBlank() }).joinToString("\n")
            app.chatLog.add(Sent(id, session, shown, System.currentTimeMillis() / 1000, file = copy?.let { c -> it.pixelbox.cmwatch.rules.SentFile(c.path, name, mime, text, film.words) }))
            val shared = film.id
            if (shared != null) runCatching { app.repo.reportMany(session, text, listOf(Repo.SharePart(mime, ByteArray(0), name, shared, film.words)), share?.maxBytes ?: 0, id = id) }
            else if (copy == null) app.repo.failUpload(id, getString(R.string.share_unreadable))
            else runCatching { app.repo.report(session, text, mime, copy.readBytes(), share?.maxBytes ?: 0, id = id, name = name, partsMax = share?.takeIf { it.parts }?.maxPartsBytes, words = film.words) }
        }
    }

    /**
     * Un file verso una sessione, con una copia nella cache per «Riprova» (07/10 20:21: senza copia, Riprova rimandava solo
     * il testo «File: nome»). Il messaggio compare subito nella chat; caricamento, invio e rifiuto sono suoi passaggi.
     */
    private suspend fun sendFile(session: String, bytes: ByteArray, name: String, mime: String, text: String, share: it.pixelbox.cmwatch.contract.Share?, retryId: String? = null, words: List<it.pixelbox.cmwatch.contract.FilmWord>? = null) {
        val maxBytes = share?.maxBytes ?: 0
        val limit = it.pixelbox.cmwatch.rules.ShareLimits.maxFileBytes(share)
        // app-note-supervisor-01-01: 0 byte non si manda, e si dice; da «Riprova» la copia vuota si toglie.
        if (ShareLimits.incoming(mime, bytes.size.toLong(), share) == ShareLimits.Incoming.EMPTY) {
            retryId?.let { r -> java.io.File(java.io.File(cacheDir, "sent-files"), r).delete(); app.repo.failUpload(r, getString(R.string.file_empty)) } ?: sayEmpty(name)
            return
        }
        if (bytes.size > limit) {
            retryId?.let { r -> app.repo.failUpload(r, getString(R.string.file_too_big, android.text.format.Formatter.formatShortFileSize(this@MainActivity, limit))) }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_too_big, android.text.format.Formatter.formatShortFileSize(this@MainActivity, limit)), android.widget.Toast.LENGTH_LONG).show()
            }
            return
        }
        val id = retryId ?: java.util.UUID.randomUUID().toString()
        if (retryId == null) {
        val copy = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { java.io.File(java.io.File(cacheDir, "sent-files").apply { mkdirs() }, id).apply { writeBytes(bytes) } }.getOrNull()
        }
        val shown = listOfNotNull(getString(R.string.attached_file, name), text.takeIf { it.isNotBlank() }).joinToString("\n")
        app.chatLog.add(Sent(id, session, shown, System.currentTimeMillis() / 1000, file = copy?.let { c -> it.pixelbox.cmwatch.rules.SentFile(c.path, name, mime, text) }))
        }
        // Contratto 1.48: a pezzi solo se il relay lo dice nello stato.
        runCatching { app.repo.report(session, text, mime, bytes, maxBytes, id = id, name = name, partsMax = share?.takeIf { it.parts }?.maxPartsBytes, words = words) }
    }

    /**
     * Contratto 1.50 (Franz, 10/10 16:52: «due allegati insieme vengono mostrati ancora su 2 post»): più allegati in un
     * messaggio solo, col testo una volta, a gruppi di `share.multi`. Le immagini ridotte come sempre, con la copia per la
     * bolla e per «Riprova»; gli altri file così come sono, se il relay li accetta, e nella bolla il loro nome.
     */
    private fun attachMany(session: String, uris: List<Uri>, text: String, share: it.pixelbox.cmwatch.contract.Share?, retryId: String? = null) {
        val per = (share?.multi ?: 1).coerceAtLeast(1)
        val limit = it.pixelbox.cmwatch.rules.ShareLimits.maxFileBytes(share)
        app.scope.launch {
            uris.chunked(per).forEachIndexed { k, group ->
                val id = if (k == 0) retryId ?: java.util.UUID.randomUUID().toString() else java.util.UUID.randomUUID().toString()
                val parts = mutableListOf<it.pixelbox.cmwatch.data.Repo.SharePart>()
                val copies = mutableListOf<String>()
                val names = mutableListOf<String>()
                var declined = false
                var empty = false
                group.forEachIndexed { i, uri ->
                    // Da «Riprova» arrivano le copie (file://), che il sistema non sa tipizzare: il tipo lo dice l'estensione (mimeOf).
                    val mime = mimeOf(uri)
                    if (mime.startsWith("image/")) {
                        // app-file-originali-02-12: l'immagine parte originale; oltre il limite solo ridotta col sì (pickImage).
                        val img = when (val p = pickImage(uri, mime, share)) {
                            is Picked.Ok -> p
                            Picked.Declined -> { declined = true; return@forEachIndexed }
                            Picked.Empty -> { empty = true; sayEmpty(if (retryId == null) contentResolver.displayName(uri) else null); return@forEachIndexed }
                            Picked.Unreadable -> return@forEachIndexed
                        }
                        val copy = java.io.File(java.io.File(filesDir, "chat").apply { mkdirs() }, "$id-$i.${extOf(img.mime)}").apply { writeBytes(img.bytes) }
                        parts += it.pixelbox.cmwatch.data.Repo.SharePart(img.mime, img.bytes)
                        copies += copy.path
                    } else if (share?.any != true) {
                        return@forEachIndexed
                    } else {
                        val name = runCatching {
                            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                        }.getOrNull() ?: "file"
                        val bytes = runCatching { contentResolver.openInputStream(uri)?.use { s -> s.readBytes() } }.getOrNull() ?: return@forEachIndexed
                        if (bytes.isEmpty()) { empty = true; sayEmpty(name); return@forEachIndexed }
                        if (bytes.size > limit) {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                android.widget.Toast.makeText(this@MainActivity, getString(R.string.file_too_big, android.text.format.Formatter.formatShortFileSize(this@MainActivity, limit)), android.widget.Toast.LENGTH_LONG).show()
                            }
                            return@forEachIndexed
                        }
                        parts += it.pixelbox.cmwatch.data.Repo.SharePart(mime, bytes, name)
                        names += name
                    }
                }
                if (parts.isEmpty()) { if (k == 0) retryId?.let { r -> app.repo.failUpload(r, getString(if (declined) R.string.shrink_declined else if (empty) R.string.file_empty else R.string.share_unreadable)) }; return@forEachIndexed }
                val t = if (k == 0) text else ""
                val shown = (names.map { n -> getString(R.string.attached_file, n) } + listOfNotNull(t.takeIf { x -> x.isNotBlank() })).joinToString("\n")
                if (k != 0 || retryId == null) app.chatLog.add(Sent(id, session, shown, System.currentTimeMillis() / 1000, attachments = copies))
                runCatching { app.repo.reportMany(session, t, parts, share?.maxBytes ?: 0, id = id, partsMax = share?.takeIf { x -> x.parts }?.maxPartsBytes) }
            }
        }
    }

    /**
     * app-allegati-carta-27-11 (Franz 27/11 20:47, «questo campo di testo dovrebbe avere la possibilità di caricare allegati come nelle
     * sessioni»): gli allegati del campo di risposta di una carta, prima della risposta, alla sessione [session] del compito. Come
     * attachMany: le immagini ridotte, gli altri file così come sono (con `share.any`), a gruppi di `share.multi` in un `report` solo
     * col testo nel primo; qui si aspetta l'esito di ogni report. Null se sono arrivati tutti, e i messaggi entrano nella chat della
     * sessione come dal suo campo; altrimenti il motivo, e la carta non manda la risposta e tiene testo e allegati.
     */
    private suspend fun cardFiles(session: String, uris: List<Uri>, text: String, share: it.pixelbox.cmwatch.contract.Share): String? {
        val per = (share.multi ?: 1).coerceAtLeast(1)
        val limit = ShareLimits.maxFileBytes(share)
        for ((k, group) in uris.chunked(per).withIndex()) {
            val id = java.util.UUID.randomUUID().toString()
            val parts = mutableListOf<Repo.SharePart>()
            val copies = mutableListOf<String>()
            val names = mutableListOf<String>()
            for ((i, uri) in group.withIndex()) {
                val mime = mimeOf(uri)
                if (mime.startsWith("image/")) {
                    // app-file-originali-02-12: l'immagine parte originale; oltre il limite solo ridotta col sì, e il no tiene la carta com'è.
                    val img = when (val p = pickImage(uri, mime, share)) {
                        is Picked.Ok -> p
                        Picked.Declined -> return getString(R.string.shrink_declined)
                        Picked.Empty -> return getString(R.string.file_empty_named, contentResolver.displayName(uri))
                        Picked.Unreadable -> return getString(R.string.share_unreadable)
                    }
                    val copy = withContext(kotlinx.coroutines.Dispatchers.IO) { java.io.File(java.io.File(filesDir, "chat").apply { mkdirs() }, "$id-$i.${extOf(img.mime)}").apply { writeBytes(img.bytes) } }
                    parts += Repo.SharePart(img.mime, img.bytes)
                    copies += copy.path
                } else if (!share.any) {
                    return getString(R.string.share_unreadable)
                } else {
                    val name = runCatching {
                        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                    }.getOrNull() ?: "file"
                    // app-filma-28-12: un filmato dal suo foglio è già sul PC, con le parole rilette.
                    val film = app.filmati.chosen(uri)
                    if (film?.id != null) { parts += Repo.SharePart(mime, ByteArray(0), name, film.id, film.words); names += name; continue }
                    val bytes = withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { contentResolver.openInputStream(uri)?.use { s -> s.readBytes() } }.getOrNull() }
                        ?: return getString(R.string.share_unreadable)
                    if (bytes.isEmpty()) return getString(R.string.file_empty_named, name)
                    if (bytes.size > limit) return getString(R.string.file_too_big, android.text.format.Formatter.formatShortFileSize(this, limit))
                    parts += Repo.SharePart(mime, bytes, name, words = film?.words)
                    names += name
                }
            }
            val t = if (k == 0) text else ""
            val sent = runCatching { app.repo.reportMany(session, t, parts, share.maxBytes, id = id, partsMax = share.takeIf { x -> x.parts }?.maxPartsBytes) }
            sent.exceptionOrNull()?.let { e -> return e.message ?: getString(R.string.chat_no_answer) }
            val r = kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }
                ?: return getString(R.string.chat_no_answer)
            if (!r.ok) return r.text.ifBlank { getString(R.string.chat_no_answer) }
            val shown = (names.map { n -> getString(R.string.attached_file, n) } + listOfNotNull(t.takeIf { x -> x.isNotBlank() })).joinToString("\n")
            app.chatLog.add(Sent(id, session, shown, System.currentTimeMillis() / 1000, attachments = copies))
        }
        return null
    }

    /** La bozza di `feedback_app` già mandata: vale una volta, la scelta la consuma. */
    private var feedbackDraft: String? = null

    private suspend fun feedbackWait(id: String) = kotlinx.coroutines.withTimeoutOrNull(60_000) { app.repo.resultsById.first { m -> m.containsKey(id) }[id] }.also { app.repo.forget(id) }

    /**
     * Il Feedback dal menu (contratti 1.121 e 1.123, `feedback_app`). Il primo passo parte a «Prepara la bozza»: manda tipo,
     * testo, dati tecnici e la foto (se accesa) e riceve la bozza col suo hash, la riga sulla schermata e se GitHub è per chi la
     * manda; il secondo manda la scelta. Senza risposta in 60 s, o con un rifiuto, il motivo da dire.
     */
    private val feedbackLink = it.pixelbox.cmwatch.rules.Feedback.Link(
        prepare = { d, tech, jpg ->
            val fb = it.pixelbox.cmwatch.rules.Feedback
            feedbackDraft = null
            val maxBytes = app.repo.snapshot.value.state?.share?.maxBytes ?: 0
            val id = runCatching { app.repo.feedbackDraft(fb.relayKind(d.kind), d.text.take(4000), fb.relayTech(tech), jpg?.takeIf { maxBytes > 0 }, maxBytes) }.getOrNull()
            val r = id?.let { feedbackWait(it) }
            val p = fb.preparedOf(r?.text?.takeIf { r.ok })
            if (p == null) it.pixelbox.cmwatch.rules.Feedback.Ready(null, false, r?.text ?: getString(R.string.feedback_no_answer))
            else { feedbackDraft = p.hash; it.pixelbox.cmwatch.rules.Feedback.Ready(p.notice, p.githubOk, null) }
        },
        choose = { choice ->
            val fb = it.pixelbox.cmwatch.rules.Feedback
            val hash = feedbackDraft
            val id = hash?.let { h -> runCatching { app.repo.command(CmdOp.FEEDBACK_APP, null, null, choice = choice, hash = h) }.getOrNull() }
            val r = id?.let { feedbackWait(it) }
            val c = fb.choiceOf(r?.text?.takeIf { r.ok })
            if (c == null) it.pixelbox.cmwatch.rules.Feedback.Sent(null, r?.text ?: getString(R.string.feedback_no_answer))
            else { feedbackDraft = null; it.pixelbox.cmwatch.rules.Feedback.Sent(c.url, null, c.text) }
        },
    )

    /** app-note-supervisor-01-01: un file di 0 byte non parte, e si dice quale; null per la copia di un'immagine, che non ha il suo nome. */
    private suspend fun sayEmpty(name: String?) = withContext(kotlinx.coroutines.Dispatchers.Main) {
        android.widget.Toast.makeText(this@MainActivity, if (name == null) getString(R.string.file_empty) else getString(R.string.file_empty_named, name), android.widget.Toast.LENGTH_LONG).show()
    }

    private fun attachImage(session: String, uri: Uri, text: String, share: it.pixelbox.cmwatch.contract.Share?, retryId: String? = null) {
        app.scope.launch {
            // app-file-originali-02-12: l'originale, a pezzi se il relay li accetta; oltre il limite solo ridotta col sì (pickImage).
            val img = when (val p = pickImage(uri, mimeOf(uri), share)) {
                is Picked.Ok -> p
                Picked.Empty -> { retryId?.let { r -> app.repo.failUpload(r, getString(R.string.file_empty)) } ?: sayEmpty(contentResolver.displayName(uri)); return@launch }
                Picked.Declined -> { retryId?.let { r -> app.repo.failUpload(r, getString(R.string.shrink_declined)) }; return@launch }
                Picked.Unreadable -> { retryId?.let { r -> app.repo.failUpload(r, getString(R.string.share_unreadable)) }; return@launch }
            }
            // Il messaggio compare subito nella chat; caricamento, invio e rifiuto sono suoi passaggi (30/09 22:13).
            val id = retryId ?: java.util.UUID.randomUUID().toString()
            val copy = java.io.File(java.io.File(filesDir, "chat").apply { mkdirs() }, "$id.${extOf(img.mime)}").apply { writeBytes(img.bytes) }
            if (retryId == null) app.chatLog.add(Sent(id, session, text, System.currentTimeMillis() / 1000, attachment = copy.path))
            runCatching { app.repo.report(session, text, img.mime, img.bytes, share?.maxBytes ?: 0, id = id, partsMax = share?.takeIf { s -> s.parts }?.maxPartsBytes) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        route(intent)
    }

    /** Notifica con domanda → la coda; widget o `cmwatch://session/<nome>` → la scheda della sessione o la Panoramica. */
    private fun route(intent: Intent) {
        // Un invito di accoppiamento (cmwatch://pair?q=…); senza `q` è «Apri sul telefono» dall'orologio e apre l'app e basta.
        intent.data?.toString()?.let { uri -> it.pixelbox.cmwatch.pairing.PairLink.line(uri) }?.let { line -> pairInvite = line }
        // `cmwatch://session/<nome>` da una notifica o da Telegram (Franz, 21/10 19:04): la chat di quella sessione, master compresa.
        intent.data?.toString()?.let(it.pixelbox.cmwatch.rules.SessionLinks::deepLink)?.let { n -> sessionAsked = n }
        if (intent.getBooleanExtra(EXTRA_QUEUE, false)) queueAsked = true
        intent.getStringExtra(EXTRA_SESSION)?.let { sessionAsked = it }
        if (intent.getBooleanExtra(EXTRA_OVERVIEW, false)) sessionAsked = ""
        intent.getStringExtra(EXTRA_ROOT)?.let { rootAsked = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_ROTATING, isChangingConfigurations)
        outState.putString(KEY_LAUNCH, launchId)
    }

    /** La riga «Aggiornamenti» in Impostazioni (P6, 21/10): cosa ha dato l'ultimo controllo delle release su GitHub. */
    private fun updateStatus(u: it.pixelbox.cmwatch.mobile.update.AppUpdater.Ui): String {
        val release = u.phase.release
        val checked = u.checkedAt
        val p = u.phase
        // app-aggiornamento-tablet-02-12: la riga dice sempre a che punto è e, se non è riuscito, perché.
        return when {
            u.checking -> getString(R.string.updates_checking)
            p is it.pixelbox.cmwatch.mobile.update.AppUpdater.Phase.Downloading -> getString(R.string.update_downloading, p.percent)
            p is it.pixelbox.cmwatch.mobile.update.AppUpdater.Phase.Failed -> getString(R.string.update_failed, getString(it.pixelbox.cmwatch.mobile.ui.updateReasonText(p.reason))) + " · " + getString(R.string.updates_tap_retry)
            p is it.pixelbox.cmwatch.mobile.update.AppUpdater.Phase.Ready -> getString(if (u.needsPermission) R.string.update_allow else R.string.update_ready)
            u.error != null -> getString(R.string.updates_error, u.error)
            release != null -> getString(R.string.updates_available, release.name)
            checked != null -> getString(R.string.updates_none, java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(java.time.Instant.ofEpochSecond(checked).atZone(java.time.ZoneId.systemDefault())))
            else -> getString(R.string.updates_never)
        }
    }

    override fun onStart() {
        super.onStart()
        app.updater.checkIfDue()
        val away = stoppedAt?.let { System.currentTimeMillis() - it }
        stoppedAt = null
        if (away != null && StartRoute.resetOnReturn(away)) launchId = java.util.UUID.randomUUID().toString()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) stoppedAt = System.currentTimeMillis()
    }

    override fun onResume() {
        super.onResume()
        app.scope.launch { app.pairing.completePending() }
        app.updater.resumed()
    }

    // La lettura non si chiude con la schermata: la tiene ReadingService (app-player-lettura-03-11).

    companion object {
        private const val KEY_ROTATING = "cm.rotating"
        /** La chiave della prima pagina dello scorrimento, il riepilogo: nessun nome di sessione la può avere. */
        private const val SUMMARY_PAGE = "\u0000summary"
        /** Quanto resta in cima alle sessioni la card della sessione appena chiusa, dopo il volo di ritorno. */
        private const val JUST_CLOSED_MS = 2_500L
        private const val JUST_CLOSED_CARD_MS = 6_000L
        private const val KEY_LAUNCH = "cm.launch"
        /** Extra dell'intent delle notifiche con domanda: apre la coda «Ti aspettano». */
        const val EXTRA_QUEUE = "cm.queue"
        /** Extra del widget: la sessione da aprire, o la Panoramica. */
        const val EXTRA_SESSION = "cm.session"
        const val EXTRA_OVERVIEW = "cm.overview"
        /** app-root-notifica-09-12: il tocco sulla notifica di una richiesta di root apre il suo foglio; il valore è l'id. */
        const val EXTRA_ROOT = "cm.root"
    }
}

/**
 * La sessione aperta, con una regola sola per tutte le strade che la cambiano (card, menu in alto, notifiche, ricerca,
 * avvisi, «Fai controllare»): la master non diventa una pagina, apre la home sulla sua chat (`StartRoute.masterAtHome`).
 */
private class OpenRoute(
    private val open: MutableState<String?>, private val tab: MutableState<StartRoute.Tab>, private val masterChat: MutableState<Boolean>,
) {
    operator fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>): String? = open.value?.takeIf { !StartRoute.masterAtHome(it) }

    operator fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: String?) {
        if (StartRoute.masterAtHome(value)) {
            open.value = null; tab.value = StartRoute.Tab.OVERVIEW; masterChat.value = true
        } else open.value = value
    }
}

