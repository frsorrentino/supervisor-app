@file:OptIn(kotlinx.coroutines.FlowPreview::class)

package it.pixelbox.cmwatch.mobile

import androidx.glance.appwidget.updateAll
import it.pixelbox.cmwatch.mobile.widget.CmWidget

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import it.pixelbox.cmwatch.crypto.Pairing
import it.pixelbox.cmwatch.data.Repo
import it.pixelbox.cmwatch.data.RoomStore
import com.google.firebase.messaging.FirebaseMessaging
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.mobile.push.PhoneNotifier
import it.pixelbox.cmwatch.mobile.push.WatchPresence
import it.pixelbox.cmwatch.mobile.pair.KeystoreKeyWrap
import it.pixelbox.cmwatch.pairing.PairingRecord
import it.pixelbox.cmwatch.rules.InVista
import it.pixelbox.cmwatch.rules.PhoneAlert
import it.pixelbox.cmwatch.rules.Wake
import it.pixelbox.cmwatch.mobile.pair.PairingController
import it.pixelbox.cmwatch.mobile.pair.PcPairer
import it.pixelbox.cmwatch.mobile.pair.SdkPhoneFirebase
import it.pixelbox.cmwatch.mobile.pair.WearWatchLink
import it.pixelbox.cmwatch.pairing.FirebaseBoot
import it.pixelbox.cmwatch.pairing.FirebaseConfig
import it.pixelbox.cmwatch.pairing.PhonePairer
import it.pixelbox.cmwatch.rules.TransportChoice
import it.pixelbox.cmwatch.settings.Prefs
import it.pixelbox.cmwatch.settings.Settings
import it.pixelbox.cmwatch.transport.DemoText
import it.pixelbox.cmwatch.transport.FakeTransport
import kotlinx.coroutines.flow.first
import it.pixelbox.cmwatch.transport.FirebaseAuthToken
import it.pixelbox.cmwatch.transport.FirebaseTransport
import it.pixelbox.cmwatch.transport.Rtdb
import it.pixelbox.cmwatch.transport.SwitchableTransport
import it.pixelbox.cmwatch.transport.Transport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class PhoneApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var prefs: Prefs
    /** «Nascondi quando condivido lo schermo» (app-nascosta-condivisa-28-12). */
    val riservatezza by lazy { Riservatezza(this) }
    lateinit var pairing: PairingController
    lateinit var transport: SwitchableTransport
    lateinit var repo: Repo
    lateinit var notifier: PhoneNotifier
    /** La lettura vocale vive con l'app e non con la schermata: continua a schermo spento, dal player (app-player-lettura-03-11). */
    val speech by lazy { Speech(this) }
    private val watch by lazy { WatchPresence(this) }
    /** app-note-31-12: le note, che si allineano anche con la loro pagina chiusa. */
    val notes by lazy { it.pixelbox.cmwatch.mobile.notes.NotesHost(this, scope) }
    /** app-filma-28-12: i filmati scelti, col loro caricamento e le parole rilette; nell'app perché ruotare il telefono non li perda. */
    val filmati by lazy {
        val share = { repo.snapshot.value.state?.share }
        Filmati(
            scope, on = { it.pixelbox.cmwatch.rules.Filmato.on(repo.snapshot.value.state) }, limit = { it.pixelbox.cmwatch.rules.ShareLimits.maxFileBytes(share()) },
            size = { uri -> runCatching { contentResolver.openAssetFileDescriptor(uri, "r")?.use { d -> d.length } }.getOrNull() ?: -1L },
            upload = { uri ->
                val sh = share() ?: throw java.io.IOException(getString(R.string.film_offline))
                val bytes = kotlinx.coroutines.withContext(Dispatchers.IO) { contentResolver.openInputStream(uri)?.use { s -> s.readBytes() } } ?: throw java.io.IOException(getString(R.string.share_unreadable))
                if (bytes.isEmpty()) throw java.io.IOException(getString(R.string.file_empty))
                try { repo.shareFilm(filmMime(uri), bytes, fileName(uri), sh.maxBytes, sh.takeIf { it.parts }?.maxPartsBytes) }
                catch (e: it.pixelbox.cmwatch.transport.TransportException.Network) { throw java.io.IOException(getString(R.string.film_offline), e) }
            },
            read = { id -> repo.filmWords(id) },
        )
    }
    /**
     * Contratti 1.83 e 1.200: le risposte alle domande MCP; nell'app perché ruotare il telefono non perda un invio. Il relay ci mette fino
     * a 20 s se scrive nel terminale: si aspetta un minuto. Il rifiuto di una domanda nel terminale lo dice la scheda, che è rimasta.
     */
    val elicits by lazy {
        it.pixelbox.cmwatch.mobile.ui.ElicitAnswers(
            scope, repo.snapshot.map { it.state },
            send = { e, action, values ->
                val id = repo.elicit(e, action, values)
                kotlinx.coroutines.withTimeoutOrNull(60_000) { repo.resultsById.first { m -> m.containsKey(id) }[id] }
            },
            told = { e, r ->
                val text = if (r?.ok == true) getString(R.string.elicit_answered) else if (it.pixelbox.cmwatch.rules.Elicit.inTerminal(e)) null else r?.text ?: getString(R.string.elicit_refused)
                if (text != null) mainExecutor.execute { android.widget.Toast.makeText(this, text, if (r?.ok == true) android.widget.Toast.LENGTH_SHORT else android.widget.Toast.LENGTH_LONG).show() }
            },
        )
    }
    fun filmMime(uri: android.net.Uri): String = contentResolver.getType(uri)?.takeIf { it.startsWith("video/") } ?: "video/mp4"
    fun fileName(uri: android.net.Uri): String = runCatching {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull() ?: "file"
    /** P6 (21/10): l'aggiornamento dentro l'app, dalle release di GitHub. */
    val updater by lazy { it.pixelbox.cmwatch.mobile.update.AppUpdater(this, scope) }
    @Volatile private var lastState: State? = null
    @Volatile private var foreground = false
    @Volatile private var liveOn = false

    /** Gli stream di /state e /events: aperti con l'app in primo piano e con la modalità live accesa. */
    private fun streams() = repo.live(foreground || liveOn)

    /** La modalità live accesa o spenta (`LiveService`): tiene aperti gli stream anche ad app chiusa. */
    fun liveStreams(on: Boolean) { liveOn = on; streams() }
    val phoneName: String by lazy {
        android.provider.Settings.Global.getString(contentResolver, android.provider.Settings.Global.DEVICE_NAME) ?: android.os.Build.MODEL
    }

    /** I messaggi mandati dal telefono, per la chat della scheda sessione (design 30/09): su file, 7 giorni. */
    val chatLog: it.pixelbox.cmwatch.data.ChatLog by lazy {
        it.pixelbox.cmwatch.data.ChatLog(java.io.File(filesDir, "chat.json")) { System.currentTimeMillis() / 1000 }
    }

    /** La Demo (design 29/09): le fixture del contratto con i testi della demo, come sull'orologio. */
    /** Le conversazioni già lette, per processo e su disco (piano prestazioni, Task 13). */
    val feeds: it.pixelbox.cmwatch.data.FeedCache by lazy { it.pixelbox.cmwatch.data.FeedCache(java.io.File(cacheDir, "feeds")) }
    /** «Plugin e skill»: l'elenco è una lettura passiva; un aggiornamento può durare minuti e il suo esito non dipende dalla schermata. */
    suspend fun pluginsLoad(): it.pixelbox.cmwatch.contract.PluginsPage? {
        val id = runCatching { repo.command(it.pixelbox.cmwatch.contract.CmdOp.PLUGINS, null, null) }.getOrNull() ?: return null
        val r = kotlinx.coroutines.withTimeoutOrNull(30_000) { repo.resultsById.first { m -> m.containsKey(id) }[id] }
        repo.forget(id)
        return r?.takeIf { x -> x.ok }?.let { x -> runCatching { it.pixelbox.cmwatch.contract.ContractJson.decodePlugins(x.text) }.getOrNull() }
    }
    suspend fun pluginsCmd(op: it.pixelbox.cmwatch.contract.CmdOp, arg: String?): it.pixelbox.cmwatch.contract.CmdResult? {
        val id = runCatching { repo.command(op, null, arg) }.getOrNull() ?: return null
        return kotlinx.coroutines.withTimeoutOrNull(180_000) { repo.resultsById.first { m -> m.containsKey(id) }[id] }
    }
    /** I file chiesti al PC (app-file-una-volta-sola-27-12). */
    val files by lazy { FileLoads(scope, java.io.File(cacheDir, "files")) { session, path, w, onProgress -> repo.openFile(session, path, w.fit, w.webp, w.have, onProgress) } }
    val pluginsRun by lazy { it.pixelbox.cmwatch.rules.PluginsRun(scope, ::pluginsLoad, ::pluginsCmd) }

    val fake: FakeTransport by lazy { FakeTransport(load = { DemoText.dress(assets.open("contract/$it.json").bufferedReader().readText()) }, publishEveryMs = 30_000) }

    /** Contratto 1.32: che dispositivo è, per lo schema dei collegamenti di tutti (Android del Chromebook, tablet, telefono). */
    private fun deviceKind(): String = when {
        packageManager.hasSystemFeature("org.chromium.arc") || packageManager.hasSystemFeature("org.chromium.arc.device_management") -> "chromebook"
        resources.configuration.smallestScreenWidthDp >= 600 -> "tablet"
        else -> "phone"
    }

    override fun onCreate() {
        super.onCreate()
        // Il registro dei crash e degli ANR, per primo: copre anche quello che succede dopo (Franz, 05/10 14:08).
        CrashLog.install(this)
        riservatezza.parti()
        prefs = Prefs(this)
        val settings = runBlocking { prefs.current() }
        FirebaseBoot.start(this, FirebaseConfig.fromJson(settings.firebaseJson))
        pairing = PairingController(
            store = prefs,
            firebase = SdkPhoneFirebase(this),
            link = WearWatchLink(this),
            keys = KeystoreKeyWrap,
            pairer = { fb -> PcPairer { qr, uid, name, w -> PhonePairer(fb.rtdb(), kind = deviceKind()).pair(qr, uid, name, w) } },
            phoneName = phoneName,
        )
        transport = SwitchableTransport(choose(settings))
        repo = Repo(RoomStore.open(this), transport, scope, { System.currentTimeMillis() / 1000 }, ::isOnline, phoneName, device = "phone")
        // Come sull'orologio: lo stream RTDB solo con l'app in primo piano; chiusa, la sveglia è FCM.
        repo.start(live = false)
        // Fuori dalla Demo i suoi eventi non restano nel Registro (segnalazione 02/10: storefront e payments-api).
        if (!settings.demoMode) scope.launch { repo.dropEvents(fake.eventKeys) }
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) { foreground = true; streams(); scope.launch { repo.flushQueue() } }
            override fun onStop(owner: LifecycleOwner) { foreground = false; streams() }
        })
        // I comandi scritti senza rete partono quando torna (revisione 29/09: prima restavano in coda per sempre).
        runCatching {
            getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                // Una rete nuova: i comandi in coda partono e gli stream si riaprono subito (piano prestazioni, Task 4).
                override fun onAvailable(network: android.net.Network) { repo.reconnect(); scope.launch { repo.flushQueue(); notes.sync() } }
            })
        }
        notifier = PhoneNotifier(this).also { it.ensureChannels() }
        // L'anteprima del widget nella lista del launcher, una volta per installazione (il versionCode resta 21): il sistema limita quante se ne
        // pubblicano (SET_WIDGET_PREVIEWS_RESULT_RATE_LIMITED); se rifiuta si riprova al prossimo avvio.
        if (android.os.Build.VERSION.SDK_INT >= 35) scope.launch {
            val sp = getSharedPreferences("widget-preview", MODE_PRIVATE)
            val v = packageManager.getPackageInfo(packageName, 0).lastUpdateTime
            if (sp.getLong("version", -1) != v) runCatching {
                val manager = androidx.glance.appwidget.GlanceAppWidgetManager(this@PhoneApp)
                val r = manager.setWidgetPreviews(it.pixelbox.cmwatch.mobile.widget.CmWidgetReceiver::class)
                val r2 = manager.setWidgetPreviews(it.pixelbox.cmwatch.mobile.widget.MasterWidgetReceiver::class)
                val ok = androidx.glance.appwidget.GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
                if (r == ok && r2 == ok) sp.edit().putLong("version", v).apply()
            }
        }
        // Un invio programmato perso con il telefono spento parte al primo giro (piano 30/09, Task 4).
        if (chatLog.messages.value.any { it.scheduledFor != null }) ScheduledSend.sweep(this)
        // Il diff che decide le notifiche gira su ogni nuovo /state, come sull'orologio (CmApp.react).
        scope.launch {
            // I widget si ridisegnano quando cambia quello che mostrano, al più uno ogni 2 s, e almeno ogni 5 minuti per l'ora
            // dell'aggiornamento (piano prestazioni, Task 12): prima a ogni stato, 40 volte in 5 minuti quasi tutte uguali.
            launch {
                repo.snapshot.map { it.state }.filterNotNull().map { st -> st.copy(ts = 0) to st.ts / 300 }.distinctUntilChanged()
                    .debounce(2_000).collect { _ ->
                        runCatching { CmWidget().updateAll(this@PhoneApp) }
                        runCatching { it.pixelbox.cmwatch.mobile.widget.MasterWidget().updateAll(this@PhoneApp) }
                    }
            }
            // Proposta 16 (compito app-kpi-piccole-25-10): la notifica fissa del riepilogo, rifatta quando cambia quello che dice
            // (al minuto per l'attesa), al più una ogni 2 s; tolta in Demo o senza accoppiamento.
            launch {
                repo.snapshot.map { it.state }.map { st -> it.pixelbox.cmwatch.rules.Kpi.pinned(st, System.currentTimeMillis() / 1000)?.let { p -> p.copy(oldestWaitS = p.oldestWaitS?.div(60)) } }
                    .distinctUntilChanged().debounce(2_000).collect { _ ->
                        val s = prefs.current()
                        val st = repo.snapshot.value.state
                        notifier.pinned(if (s.demoMode || !s.paired) null else it.pixelbox.cmwatch.rules.Kpi.pinned(st, System.currentTimeMillis() / 1000))
                    }
            }
            repo.snapshot.map { it.state }.filterNotNull().distinctUntilChanged().collect { cur ->
                val prev = lastState; lastState = cur
                // I passaggi dei messaggi della chat (in coda, in lavorazione, elaborato) si vedono a ogni stato.
                chatLog.advance(cur)
                // Anche al primo stato dopo un riavvio, quando non c'è un «prima» da confrontare.
                runCatching { notifier.closeElicits(cur) }
                if (prev != null) react(prev, cur)
            }
        }
        notes.start()
        subscribeTopic()
    }

    internal fun foreground(): Boolean =
        runCatching { ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) }.getOrDefault(false)

    /** Notifiche dal diff degli stati: con l'app chiusa, e mai in Demo. L'orologio avvisa per primo (PhoneAlert). */
    suspend fun react(prev: State, cur: State) {
        val s = prefs.current()
        if (s.demoMode || !s.paired) return
        val watchPaired = PairingRecord.fromJson(s.pairingJson)?.watchName != null
        for (a in Wake.plan(prev, cur)) when (a) {
            // app-ospite-12-12: in modo ospite contano le sue tre scelte (GuestNotifyPrefs).
            // app-richiesta-in-vista-22-12: una richiesta needs-you avvisa anche ad app aperta, da qualunque pagina: può scadere in un minuto.
            is Wake.Action.Notify -> if ((!foreground() || InVista.alertsInForeground(a.kind, cur.sessions.firstOrNull { it.name == a.session })) && (cur.guest == null || GuestNotifyPrefs.allows(GuestNotifyPrefs.read(this), a.kind, cur.sessions.firstOrNull { it.name == a.session }))) {
                // Contratto 1.62: Franz è al PC su quella sessione, la notifica arriva senza suono.
                // Ad app aperta suona il telefono, anche con l'orologio al polso: è quello che la persona ha in mano.
                val mode = if (InVista.urgent(a.kind, cur.sessions.firstOrNull { it.name == a.session })) PhoneAlert.Mode.SOUND
                    else if (cur.sessions.firstOrNull { it.name == a.session }?.atPc == true) PhoneAlert.Mode.SILENT
                    else if (foreground()) PhoneAlert.Mode.SOUND
                    else PhoneAlert.mode(a.kind, watchPaired, watchPaired && watch.reachable())
                when (a.kind) {
                    Wake.NotifyKind.QUESTION -> cur.sessions.firstOrNull { it.name == a.session }?.let { notifier.question(it, mode) }
                    Wake.NotifyKind.OUTCOME -> cur.sessions.firstOrNull { it.name == a.session }?.let { notifier.outcome(it, mode) }
                    Wake.NotifyKind.QUOTA -> a.session?.let { acc -> cur.quota[acc]?.h5?.let { notifier.quota(acc, getString(R.string.notif_quota, acc, it)) } }
                    Wake.NotifyKind.STOPPED -> cur.sessions.firstOrNull { it.name == a.session }?.let { notifier.stopped(it, mode) }
                    Wake.NotifyKind.GONE -> Unit
                }
            }
            is Wake.Action.CloseQuestion -> notifier.closeQuestion(a.session)
            else -> Unit
        }
        // Contratto 1.68: l'avviso resta finché la voce è in state.attention.
        for (a in it.pixelbox.cmwatch.rules.StrongAlert.closed(prev, cur)) notifier.closeAttention(a)
        // app-root-notifica-09-12: una richiesta di root nuova suona con l'app chiusa (aperta, il foglio si apre da solo); quella che
        // non aspetta più la firma toglie la sua notifica.
        val now = System.currentTimeMillis() / 1000
        if (!foreground()) for (r in it.pixelbox.cmwatch.rules.RootCard.daNotificare(prev.root, cur.root, now, rootDove(cur))) notifier.rootRequest(r, now)
        for (id in it.pixelbox.cmwatch.rules.RootCard.daTogliere(prev.root, cur.root, now)) notifier.closeRoot(id)
    }

    /** app-root-dispositivo-28-12: dove si approva un comando di root. La demo fa il telefono abilitato, la web demo l'altro dispositivo. */
    fun rootDove(s: State?, demo: Boolean = false): it.pixelbox.cmwatch.rules.RootCard.Dove =
        if (demo) it.pixelbox.cmwatch.rules.RootCard.doveApprovare(s?.rootDevice, it.pixelbox.cmwatch.transport.FakeTransport.DEMO_PHONE, true)
        else it.pixelbox.cmwatch.rules.RootCard.doveApprovare(s?.rootDevice, FirebaseAuthToken.uid(), it.pixelbox.cmwatch.mobile.root.RootKey.attiva(this) != null)

    /** L'ultimo stato letto, per sapere se un promemoria vale ancora (contratto 1.68). */
    fun lastState(): State? = lastState

    /**
     * Suono o silenzio per un evento che arriva con la push (1.58, 1.61, 1.68): come per le domande, l'orologio avvisa per
     * primo e con Franz al PC su quella sessione non suona niente.
     */
    suspend fun alertMode(session: String?): PhoneAlert.Mode {
        if (lastState?.sessions?.firstOrNull { it.name == session }?.atPc == true) return PhoneAlert.Mode.SILENT
        val watchPaired = PairingRecord.fromJson(prefs.current().pairingJson)?.watchName != null
        return PhoneAlert.mode(Wake.NotifyKind.STOPPED, watchPaired, watchPaired && watch.reachable())
    }

    /** Stesso topic dell'orologio, solo accoppiati e fuori dalla Demo. */
    fun subscribeTopic() {
        val fb = FirebaseBoot.active ?: return
        if (runBlocking { prefs.current() }.demoMode) return
        runCatching { FirebaseMessaging.getInstance().subscribeToTopic(fb.topic) }
            .onFailure { android.util.Log.w("cmwatch", "fcm: ${it.message}") }
    }

    /** Firebase solo se accoppiato, con la chiave nel vault e Firebase avviato; altrimenti la Demo. */
    fun choose(settings: Settings): Transport {
        val key = settings.wrappedKey?.let { runCatching { KeystoreKeyWrap.unwrap(it) }.getOrNull() }
        val fb = FirebaseBoot.active
        return when (TransportChoice.pick(settings.paired, key != null, fb != null, demo = settings.demoMode)) {
            TransportChoice.Kind.FAKE -> fake
            // Contratto 1.135 (app-letture-leggere-11-11): ogni lettura con l'etag dell'ultima risposta.
            TransportChoice.Kind.FIREBASE -> it.pixelbox.cmwatch.transport.EtagTransport(FirebaseTransport(
                // Contratto 1.177: abbinata come ospite, ogni percorso va nel suo canale (`g/<gid>/…`, `gcmd/<gid>/…`).
                rtdb = Rtdb(fb!!.databaseUrl.removeSuffix("/"), token = { FirebaseAuthToken.token() }, route = { p -> it.pixelbox.cmwatch.transport.BusRoute.of(fb.gid, p) }),
                key = { key }, uid = { FirebaseAuthToken.uid() }, deviceKeyPair = { Pairing.newKeyPair() },
                now = { System.currentTimeMillis() / 1000 },
                compact = fb.gid == null,
                eventCursor = it.pixelbox.cmwatch.transport.EventCursor.of(this, key!!) { repo.events.value.isEmpty() },
            ))
        }
    }

    fun setDemo(on: Boolean) {
        scope.launch {
            prefs.update { it.copy(demoMode = on) }
            transport.switchTo(choose(prefs.current()))
            if (on) repo.seedQuotaSamples(fake.demoQuotaSamples()) else { repo.dropEvents(fake.eventKeys); repo.refresh(); subscribeTopic() }
        }
    }

    /** Dopo l'accoppiamento o il suo rifacimento: il Transport cambia a caldo. */
    fun reconfigure() { scope.launch { transport.switchTo(choose(prefs.current())); subscribeTopic() } }

    /**
     * app-ospite-12-12: «Esci da questo accesso». L'app torna da abbinare: via la chiave dell'ospite, il suo canale e il suo topic; per
     * rientrare serve un QR nuovo. Il PC non sa niente di questa uscita: l'accesso resta in «Accessi condivisi» finché Franz non lo toglie.
     */
    fun leaveGuest() {
        scope.launch {
            FirebaseBoot.active?.topic?.let { t -> runCatching { FirebaseMessaging.getInstance().unsubscribeFromTopic(t) } }
            val plain = FirebaseConfig.fromJson(prefs.current().firebaseJson)?.copy(gid = null, topic = FirebaseConfig.DEFAULT_TOPIC)
            prefs.update { it.copy(paired = false, wrappedKey = null, pairingJson = null, firebaseJson = plain?.toJson() ?: it.firebaseJson) }
            plain?.let { FirebaseBoot.rechannel(it) }
            // Anche i suoi file (app-firebase-leggero-28-12).
            files.clear()
            // I lavori salvati delle sessioni erano di quel PC (app-lavori-per-aree-27-12).
            getSharedPreferences(it.pixelbox.cmwatch.mobile.ui.LavoriHost.PREFS, MODE_PRIVATE).edit().clear().apply()
            transport.switchTo(choose(prefs.current()))
        }
    }

    /** In Demo si è sempre «in linea»: i comandi vanno al finto, mai in coda verso il PC vero (revisione 29/09). */
    fun isOnline(): Boolean {
        if (transport.active === fake) return true
        val cm = getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
