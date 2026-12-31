package it.pixelbox.cmwatch.data

import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.transport.Transport
import it.pixelbox.cmwatch.transport.TransportException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import it.pixelbox.cmwatch.rules.ChatRules
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

/** SENDING = si sta scrivendo; SENT = il comando è sul canale, il PC non ha ancora risposto; QUEUED = senza rete. */
enum class PendingStatus { SENDING, SENT, QUEUED, FAILED }
data class Pending(val cmd: Cmd, val status: PendingStatus)
/** `receivedAt`: quando il dispositivo ha ricevuto lo stato in uso, epoch in secondi (piano prestazioni, Task 6). */
data class Snapshot(val state: State?, val freshness: Freshness, val pending: List<Pending> = emptyList(), val receivedAt: Long? = null)

/**
 * La verità sull'orologio: ultimo /state (subito da Room, poi dal Transport), comandi ottimistici con
 * /result entro 20 s, coda offline (10 comandi, 10 minuti). Un solo punto letto da app, tile, complication.
 */
class Repo(
    private val store: Store,
    private val transport: Transport,
    private val scope: CoroutineScope,
    private val now: () -> Long,
    private val online: () -> Boolean,
    private val by: String,
    private val freshnessTickMs: Long = FRESHNESS_TICK_MS,
    /** Contratto 1.22: "phone" o "watch" su ogni comando. */
    private val device: String? = null,
) {
    private val _snapshot = MutableStateFlow(Snapshot(null, Freshness.Stale(0)))
    val snapshot: StateFlow<Snapshot> = _snapshot
    private val _quotaSamples = MutableStateFlow<Map<String, List<it.pixelbox.cmwatch.rules.QuotaHistory.Sample>>>(emptyMap())
    /** I campioni della quota delle 5 ore per account, per il ritmo della finestra nella pagina Quota. */
    val quotaSamples: StateFlow<Map<String, List<it.pixelbox.cmwatch.rules.QuotaHistory.Sample>>> = _quotaSamples
    private val _events = MutableStateFlow<List<Event>>(emptyList())
    val events: StateFlow<List<Event>> = _events
    private val _results = MutableSharedFlow<CmdResult>(extraBufferCapacity = 16)
    /** Ogni /result arrivato: per aptica e avvisi. */
    val results: SharedFlow<CmdResult> = _results
    private val _resultsById = MutableStateFlow<Map<String, CmdResult>>(emptyMap())
    /** Gli ultimi risultati per id: per chi si iscrive dopo l'arrivo (es. il Terminale). */
    val resultsById: StateFlow<Map<String, CmdResult>> = _resultsById
    /** La coda senza rete è piena: il comando non parte e il chiamante lo deve dire. */
    class QueueFull : Exception("offline queue full")

    private val _uploads = MutableStateFlow<Map<String, ChatRules.Upload>>(emptyMap())
    /** Le immagini in caricamento o rifiutate, per id del messaggio: la chat ne mostra il passaggio e il motivo. */
    val uploads: StateFlow<Map<String, ChatRules.Upload>> = _uploads
    private val _userResults = MutableSharedFlow<CmdResult>(extraBufferCapacity = 16)
    /**
     * Solo i risultati delle azioni dell'utente (risposte, prompt, lanci, riaperture): per vibrazione e conferma. Le
     * catture che il Terminale chiede da solo ogni pochi secondi (`screen`, `last`) restano fuori (15/09 23:45).
     */
    val userResults: SharedFlow<CmdResult> = _userResults
    private val _notices = MutableSharedFlow<Notice>(extraBufferCapacity = 16)
    val notices: SharedFlow<Notice> = _notices
    private val jobs = HashMap<String, Job>()

    /** Apertura da Room: l'ultimo stato è leggibile anche senza rete, prima che il Transport risponda. */
    suspend fun loadFromStore() {
        // Solo se non è già arrivato uno stato più nuovo: una sveglia FCM a freddo può precedere la lettura (revisione 29/09).
        store.loadState()?.let { (s, at) -> _snapshot.update { if (it.state != null) it else it.copy(state = s, freshness = Freshness.of(s, now()), receivedAt = at) } }
        _events.value = store.loadEvents()
        _quotaSamples.value = store.loadQuotaSamples(now() - SAMPLES_KEEP_S)
        _snapshot.update { it.copy(pending = store.loadPending().map { c -> Pending(c, PendingStatus.QUEUED) }) }
    }

    private val loaded = CompletableDeferred<Unit>()
    /** L'ultima potatura degli eventi in Room: una al giorno basta. */
    @Volatile private var prunedAt = 0L
    private var streams: Job? = null

    /**
     * `live` = stream del transport aperti. L'app li apre solo in primo piano (Franz, 14/09 17:18, batteria): chiusa, lo
     * stato arriva dal GET della sveglia FCM e dalla tile. Il ciclo di freschezza resta: non usa la rete.
     */
    fun start(live: Boolean = true) {
        scope.launch {
            loadFromStore()
            loaded.complete(Unit)
            if (live) live(true)
        }
        if (freshnessTickMs > 0) scope.launch {
            while (isActive) {
                delay(freshnessTickMs)
                _snapshot.update { it.copy(freshness = it.state?.let { s -> Freshness.of(s, now()) } ?: Freshness.Stale(0)) }
            }
        }
    }

    /**
     * Apre o chiude gli stream di /state e /events; idempotente, lo chiama il ciclo di vita del processo. Gli stream
     * partono dopo il caricamento da Room: uno stream aperto prima verrebbe sovrascritto dallo stato vecchio salvato.
     */
    @Synchronized fun live(on: Boolean) {
        if (!on) { streams?.cancel(); streams = null; return }
        if (streams?.isActive == true) return
        streams = scope.launch {
            loaded.await()
            launch { transport.state.collect { s -> accept(s) } }
            launch {
                // Solo le chiavi nuove in Room, unite in memoria; la potatura una volta al giorno (piano prestazioni, Task 10):
                // prima a ogni evento si riscrivevano tutti gli eventi e si rileggeva tutta la tabella.
                transport.events.collect { ev ->
                    val known = _events.value.mapTo(HashSet()) { it.key }
                    val fresh = ev.filter { it.key !in known }
                    if (fresh.isEmpty()) return@collect
                    store.saveEvents(fresh)
                    val t = now()
                    _events.value = (_events.value + fresh).filter { it.ts >= t - EVENTS_KEEP_S }.sortedByDescending { it.ts }
                    if (t - prunedAt >= 86_400) { store.pruneEvents(t - EVENTS_KEEP_S); prunedAt = t }
                }
            }
        }
    }

    /**
     * Al cambio di rete gli stream aperti si riaprono subito: una connessione rimasta mezza aperta si scopriva solo dopo
     * 90 s di silenzio, più l'attesa della ripresa (piano prestazioni, Task 4). Con gli stream chiusi non fa niente.
     */
    @Synchronized fun reconnect() {
        if (streams?.isActive != true) return
        streams?.cancel(); streams = null
        live(true)
    }

    /** Toglie dal Diario gli eventi della Demo (`FakeTransport.eventKeys`), fuori dalla Demo. */
    suspend fun dropEvents(keys: Collection<String>) {
        store.dropEvents(keys)
        _events.value = store.loadEvents()
    }

    private suspend fun accept(s: State) {
        val t = now()
        val cur = _snapshot.value.state
        // Un GET lento (sveglia FCM, tile) può arrivare dopo lo stream con uno stato più vecchio: resta quello in uso, e si
        // segna solo che il PC ha risposto. Più indietro di 10 minuti, o da un altro PC, vale il nuovo: l'orologio del PC
        // è stato spostato o c'è un nuovo accoppiamento (piano prestazioni, Task 6).
        if (cur != null && cur.host == s.host && s.ts < cur.ts && cur.ts - s.ts <= OLDER_IGNORED_S) {
            _snapshot.update { it.copy(receivedAt = t) }
            return
        }
        val ordered = s.copy(sessions = Order.sessions(s.sessions))
        store.saveState(ordered, t)
        _snapshot.update { it.copy(state = ordered, freshness = Freshness.of(ordered, t), receivedAt = t) }
        android.util.Log.i("cmwatch", "state age: ${t - ordered.ts} s")
        recordQuota(ordered)
    }

    /**
     * Demo per i video: i campioni che l'orologio avrebbe registrato, perché nella demo lo stato non cambia mai. Sostituiscono
     * quelli dell'account: aggiunti, le rampe di più accensioni si intrecciavano e il grafico diventava un dente di sega
     * (ripresa della Panoramica, 21/09).
     */
    suspend fun seedQuotaSamples(samples: Map<String, List<it.pixelbox.cmwatch.rules.QuotaHistory.Sample>>) {
        for ((account, list) in samples) {
            store.clearQuotaSamples(account)
            for (s in list) store.saveQuotaSample(account, s)
        }
        _quotaSamples.value = store.loadQuotaSamples(now() - SAMPLES_KEEP_S)
    }

    /**
     * Un campione per account a ogni stato con la lettura delle 5 ore, con l'ora del PC. Uno uguale al precedente entro
     * cinque minuti non si salva: la linea non si riempie di punti fermi. Il dato vecchio (`stale`) non è una lettura.
     */
    private suspend fun recordQuota(s: State) {
        for ((account, q) in s.quota) {
            val pct = q.h5 ?: continue
            if (q.stale) continue
            val ultimo = _quotaSamples.value[account]?.lastOrNull()
            if (ultimo != null && (ultimo.ts >= s.ts || (ultimo.pct == pct && s.ts - ultimo.ts < SAMPLE_MIN_GAP_S))) continue
            store.saveQuotaSample(account, it.pixelbox.cmwatch.rules.QuotaHistory.Sample(s.ts, pct))
        }
        store.pruneQuotaSamples(now() - SAMPLES_KEEP_S)
        _quotaSamples.value = store.loadQuotaSamples(now() - SAMPLES_KEEP_S)
    }

    /** Contratto 1.59: le ultime voci di una sessione da /tail, senza passare dal relay; null se non ci sono. */
    suspend fun tail(sessionId: String): Tail? = runCatching { transport.fetchTail(sessionId) }.getOrNull()

    /** Contratti 1.57 e 1.58: l'evento di una push, letto per chiave e tenuto con gli altri. */
    suspend fun event(key: String): Event? = runCatching { transport.fetchEvent(key) }.getOrNull()?.also { e ->
        if (_events.value.none { it.key == e.key }) _events.value = (_events.value + e).sortedByDescending { it.ts }
    }

    /** Un GET (sveglia FCM). Vero se lo stato è arrivato. */
    suspend fun refresh(): Boolean = runCatching { accept(transport.fetchState()) }.isSuccess

    /**
     * La sveglia di una push (contratto 1.148, app-push-etag-15-11): se il messaggio dice che lo /state sul bus è quello che c'è già
     * qui (PushState.known), niente GET: si segna solo che il PC ha parlato. Senza `etag` e `published_at`, o diversi, come [refresh].
     */
    suspend fun refreshOnPush(data: Map<String, String>): Boolean {
        if (!it.pixelbox.cmwatch.rules.PushState.known(data, transport.stateEtag, _snapshot.value.state?.publishedAt)) return refresh()
        android.util.Log.i("cmwatch", "push: state already here, no GET")
        _snapshot.update { it.copy(receivedAt = now()) }
        return true
    }

    suspend fun answer(session: String, n: Int) = command(CmdOp.ANSWER, session, n.toString())

    /**
     * Contratto 1.131: il comando di un tasto della scheda «Ti aspetta», già pronto dal relay (op, session, arg e i campi dell'op);
     * qui si aggiungono id, issued, by e device. Null se l'op non è una di quelle che l'app conosce.
     */
    suspend fun commandOf(a: it.pixelbox.cmwatch.contract.WaitAction, written: String?, also: List<String> = emptyList()): String? {
        val o = it.pixelbox.cmwatch.rules.TiAspetta.cmdOf(a, written, also)
        fun str(k: String) = (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it.isString }?.content
        val op = runCatching { kotlinx.serialization.json.Json.decodeFromJsonElement(CmdOp.serializer(), o["op"]!!) }.getOrNull() ?: return null
        // Contratto 1.163: `on` di «Stand by» è un booleano, non un testo.
        val on = (o["on"] as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { !it.isString }?.content?.toBooleanStrictOrNull()
        return command(op, str("session"), str("arg"), text = str("text"), action = str("action"), kind = str("kind"), choice = str("choice"), result = str("result"), reason = str("reason"), on = on,
            also = (o["also"] as? kotlinx.serialization.json.JsonArray)?.map { (it as kotlinx.serialization.json.JsonPrimitive).content })
    }
    /** Contratto 1.163 (app-standby-per-te-26-11): un compito messo da parte da «Per te» (`on` true) o ripreso da «In stand by» (false). */
    suspend fun standby(task: String, on: Boolean) = command(CmdOp.STANDBY, null, task, on = on)
    suspend fun prompt(session: String, text: String) = command(CmdOp.PROMPT, session, text)
    /** Contratto 1.10: testo libero a una domanda aperta, dalla voce «Type something.». */
    suspend fun answerText(session: String, text: String) = command(CmdOp.ANSWER, session, it.pixelbox.cmwatch.rules.QuestionRules.textArg(text))
    /** Contratto 1.10: «Chat about this». */
    suspend fun chat(session: String) = command(CmdOp.ANSWER, session, it.pixelbox.cmwatch.rules.QuestionRules.CHAT_ARG)

    /** Contratto 1.83: la risposta a una domanda di un server MCP; `values` come nel modulo (`Elicit.content` li tipizza). */
    suspend fun elicit(e: it.pixelbox.cmwatch.contract.Elicitation, action: String, values: Map<String, String?>) =
        command(CmdOp.ELICIT, e.session, e.id, action = action, content = if (action == "accept") it.pixelbox.cmwatch.rules.Elicit.content(e, values) else null)

    /** Contratto 1.84: la risposta a un suggerimento della master (accept | later | never). */
    /** Contratto 1.88: `choice` solo con `action` = choose, una delle `options` della voce. */
    suspend fun suggestion(id: String, action: String, choice: String? = null) = command(CmdOp.SUGGESTION, null, id, action = action, choice = choice)

    /** Contratto 1.84 (B4): l'anteprima di cosa si salva chiudendo queste sessioni, poi la chiusura. */
    suspend fun closePreview(names: List<String>) = command(CmdOp.CLOSE_PREVIEW, null, names.joinToString(","))
    suspend fun close(names: List<String>) = command(CmdOp.CLOSE, null, names.joinToString(","))
    /** Contratto 1.120: «Chiudi quando finisce» (after) o «Chiudi comunque» (force) di una sessione. */
    suspend fun closeWhen(name: String, whenMode: String) = command(CmdOp.CLOSE, null, name, closeWhen = whenMode)
    /** Contratto 1.155: «Salva e chiudi». */
    suspend fun closeSave(name: String) = command(CmdOp.CLOSE, null, name, save = true)

    /** Ritorna l'id del comando (uuid): stesso id in Riprova, il PC ignora i duplicati. */
    /** `text`: il primo messaggio di un `launch` (contratto 1.13); per gli altri comandi resta null. */
    /** `voice`, `via`, `confirmations`: contratto 1.42, i comandi della modalità live; null = non scritti. */
    suspend fun command(
        op: CmdOp, session: String?, arg: String?, text: String? = null, id: String = UUID.randomUUID().toString(),
        voice: Boolean? = null, via: String? = null, confirmations: Int? = null,
        /** Contratto 1.47, `agenda_set`: azione, giorno di uno snooze, a chi passa. */
        action: String? = null, until: String? = null, blocks: String? = null,
        /** Contratto 1.63: `prompt` da consegnare a quest'ora. Contratto 1.64: `project_new`, conferma e primo messaggio. */
        at: Long? = null, confirm: Boolean? = null, prompt: String? = null,
        /** Contratto 1.65: `prompt` a una sessione chiusa, da riaprire. */
        reopen: Boolean? = null,
        /** Contratto 1.80, `attention_done`: il kind della voce e, per un turn_blocking, il suo since. */
        kind: String? = null, since: Long? = null, choice: String? = null, sid: String? = null,
        /** Contratto 1.99: `prova` e `decisione`, e gli id mostrati sulla card di un ok. */
        result: String? = null, hours: Int? = null, reason: String? = null, also: List<String>? = null,
        /** Contratto 1.100, `prima_raccolta_azione`: si o no sul consenso. */
        value: String? = null,
        /** Contratto 1.102, `seguiti_azione`. */
        product: String? = null, key: String? = null,
        /** Contratto 1.103, `conti` e `conti_azione`: il progetto del cliente. */
        project: String? = null,
        /** Contratto 1.106, `result_note`: il secondo del video. */
        posS: Double? = null,
        /** Contratto 1.83, `elicit`: le risposte del modulo di un server MCP. */
        content: kotlinx.serialization.json.JsonObject? = null,
        /** Contratto 1.120, `close`: after o force. */
        closeWhen: String? = null, save: Boolean? = null,
        /** Contratto 1.121, `feedback_app`. */
        tech: Map<String, String>? = null, share: String? = null, hash: String? = null,
        /** Contratto 1.137, `attesa`: la scheda anche dopo la risposta. */
        archive: Boolean? = null,
        /** Contratto 1.163, `standby`: true mette il compito in stand by, false lo riprende. */
        on: Boolean? = null,
        /** Contratto 1.176, `fav_add`: true = la cartella è un gruppo. */
        group: Boolean? = null,
        /** Contratto 1.177, `share_create` e `share_set`: le impostazioni dell'accesso. */
        settings: kotlinx.serialization.json.JsonObject? = null,
        /** Contratto 1.194, `report`: le parole rilette di un filmato. */
        words: List<FilmWord>? = null,
    ): String {
        // Contratto 1.52: la risposta vale per la domanda aperta adesso, anche se parte dalla coda dopo minuti.
        val question = if (op == CmdOp.ANSWER || op == CmdOp.ALLOW_ALL)
            _snapshot.value.state?.sessions?.firstOrNull { it.name == session }?.question?.id else null
        val cmd = Cmd(
            id, op, session, arg, now(), by, text = text, device = device, voice = voice, via = via, confirmations = confirmations,
            action = action, until = until, blocks = blocks, question = question, at = at, confirm = confirm, prompt = prompt, reopen = reopen,
            kind = kind, since = since, choice = choice, sid = sid, content = content, result = result, hours = hours, reason = reason, also = also, value = value, product = product, key = key, project = project, posS = posS,
            closeWhen = closeWhen, save = save, tech = tech, share = share, screenshotOk = share?.let { true }, hash = hash, archive = archive, on = on, group = group, settings = settings, words = words,
        )
        question?.let { q -> _answered[cmd.id] = q }
        if (!online()) {
            // Le letture delle schermate non entrano nella coda dei comandi dell'utente (revisione 30/09).
            if (op in PASSIVE) throw TransportException.Network("offline")
            enqueue(cmd); return cmd.id
        }
        dispatch(cmd)
        return cmd.id
    }

    /**
     * Contratto 1.173 (app-root-approva-07-12): un'op root_* con la firma e i campi della registrazione, aspettata fino alla risposta
     * del relay; null senza rete o senza risposta entro [ms]. Non va in coda: la richiesta di root scade in dieci minuti.
     */
    suspend fun root(
        op: CmdOp, arg: String?, firma: kotlinx.serialization.json.JsonObject? = null, tipo: String? = null, spki: String? = null,
        credentialId: String? = null, attestazione: List<String>? = null, ms: Long = 60_000,
    ): CmdResult? {
        if (!online()) return null
        val cmd = Cmd(UUID.randomUUID().toString(), op, null, arg, now(), by, device = device, firma = firma, tipo = tipo, spki = spki, credentialId = credentialId, attestazione = attestazione)
        dispatch(cmd)
        val r = kotlinx.coroutines.withTimeoutOrNull(ms) { resultsById.first { it.containsKey(cmd.id) }[cmd.id] }
        forget(cmd.id)
        return r
    }

    /**
     * Contratto 1.174 (app-doppioni-08-12): «Chiudi il doppione» `name`, aspettato fino alla risposta del relay (chiuso, o il motivo
     * del rifiuto in `text`); null senza rete o senza risposta entro [ms]. Non va in coda: a rete tornata il doppione può non esserci più.
     */
    suspend fun closeDuplicate(name: String, ms: Long = 30_000): CmdResult? {
        if (!online()) return null
        val cmd = Cmd(UUID.randomUUID().toString(), CmdOp.CLOSE_DUPLICATE, null, name, now(), by, device = device)
        dispatch(cmd)
        val r = kotlinx.coroutines.withTimeoutOrNull(ms) { resultsById.first { it.containsKey(cmd.id) }[cmd.id] }
        forget(cmd.id)
        return r
    }

    /**
     * Contratto 1.121, `feedback_app`, primo passo: la schermata (se c'è, col sì della persona) in /share, poi tipo, testo e dati
     * tecnici. Torna l'id del comando; la risposta, con la bozza e il suo hash, arriva in `resultsById`.
     */
    suspend fun feedbackDraft(kind: String, text: String, tech: Map<String, String>, image: ByteArray?, maxBytes: Int): String {
        if (!online()) throw TransportException.Network("offline")
        val shareId = image?.let { bytes -> UUID.randomUUID().toString().also { sid -> transport.share(sid, "image/jpeg", bytes, maxBytes, "feedback.jpg") } }
        return command(CmdOp.FEEDBACK_APP, null, null, text, kind = kind, tech = tech, share = shareId)
    }

    /**
     * Contratto 1.19, «Condividi»: prima l'immagine cifrata in /share/<id>, poi `report` con quell'id; senza immagine solo il
     * comando. Senza rete non si accoda: l'immagine non avrebbe dove stare, e il chiamante lo dice all'utente.
     */
    suspend fun report(session: String, text: String?, mime: String?, image: ByteArray?, maxBytes: Int, id: String = UUID.randomUUID().toString(), name: String? = null, partsMax: Long? = null, words: List<FilmWord>? = null): String {
        // Il caricamento dell'immagine è un passaggio visibile, e un rifiuto si dice subito con il motivo (30/09 22:13).
        val fail = { e: Exception -> _uploads.update { it + (id to ChatRules.Upload.Failed(e.message ?: "upload failed")) } }
        if (!online()) { val e = TransportException.Network("offline"); fail(e); throw e }
        val shareId = image?.let { bytes ->
            _uploads.update { it + (id to ChatRules.Upload.Going) }
            val sid = UUID.randomUUID().toString()
            try { transport.share(sid, mime ?: "image/jpeg", bytes, maxBytes, name, partsMax) } catch (e: Exception) { fail(e); throw e }
            _uploads.update { it - id }
            sid
        }
        return command(CmdOp.REPORT, session, shareId, text?.takeIf { it.isNotBlank() }, id = id, words = words)
    }

    /**
     * «Riprova» su un allegato: lo stato «carico» parte al tocco, nello stesso passo, e il secondo tocco trova false: non manda
     * un altro file (Franz 31/10 16:08: «non avendo feedback ho cliccato di nuovo, quindi è arrivato 2 volte»).
     */
    fun beginUpload(id: String): Boolean {
        var free = false
        _uploads.update { u -> free = u[id] != ChatRules.Upload.Going; if (free) u + (id to ChatRules.Upload.Going) else u }
        return free
    }

    /** Il reinvio si ferma prima di caricare: la voce torna fallita, con il motivo. */
    fun failUpload(id: String, reason: String) { _uploads.update { it + (id to ChatRules.Upload.Failed(reason)) } }

    /**
     * Un allegato di `reportMany`: il tipo, i byte e, per un file che non è un'immagine, il nome. [shared] (app-filma-28-12): un filmato già
     * in /share con quell'id, che non si carica di nuovo; [words] le sue parole rilette.
     */
    class SharePart(val mime: String, val bytes: ByteArray, val name: String? = null, val shared: String? = null, val words: List<FilmWord>? = null)

    /** app-filma-28-12: un filmato in /share appena scelto, prima di mandarlo; torna l'id, da usare per `film_words` e poi nel `report`. */
    suspend fun shareFilm(mime: String, bytes: ByteArray, name: String?, maxBytes: Int, partsMax: Long?): String {
        if (!online()) throw TransportException.Network("offline")
        return UUID.randomUUID().toString().also { transport.share(it, mime, bytes, maxBytes, name, partsMax) }
    }

    /** Contratto 1.194: le parole di un filmato già caricato; null senza risposta o con un rifiuto (il filmato si manda lo stesso). */
    suspend fun filmWords(shareId: String): it.pixelbox.cmwatch.contract.FilmWords? {
        val id = UUID.randomUUID().toString()
        val d = deliver(CmdOp.FILM_WORDS, null, shareId, id)
        forget(id)
        return (d as? Delivery.Done)?.result?.takeIf { it.ok }?.let { r -> runCatching { ContractJson.decodeFilmWords(r.text) }.getOrNull() }
    }

    /**
     * Contratto 1.50 (Franz, 10/10 16:52: «due allegati insieme vengono mostrati ancora su 2 post»): più allegati in un
     * `report` solo. Ognuno va in /share col suo id, poi il comando con gli id separati da virgola; un id solo è il `report` di
     * prima. Senza rete non si accoda, come `report`.
     */
    suspend fun reportMany(session: String, text: String?, parts: List<SharePart>, maxBytes: Int, id: String = UUID.randomUUID().toString(), partsMax: Long? = null): String {
        val fail = { e: Exception -> _uploads.update { it + (id to ChatRules.Upload.Failed(e.message ?: "upload failed")) } }
        if (!online()) { val e = TransportException.Network("offline"); fail(e); throw e }
        _uploads.update { it + (id to ChatRules.Upload.Going) }
        val ids = parts.map { p ->
            p.shared?.let { return@map it }
            val sid = UUID.randomUUID().toString()
            try { transport.share(sid, p.mime, p.bytes, maxBytes, p.name, partsMax) } catch (e: Exception) { fail(e); throw e }
            sid
        }
        _uploads.update { it - id }
        return command(CmdOp.REPORT, session, ids.joinToString(",").ifEmpty { null }, text?.takeIf { it.isNotBlank() }, id = id, words = it.pixelbox.cmwatch.rules.Filmato.sole(parts.map { p -> p.words }))
    }

    /** Contratto 1.24: l'esito di aprire un file della chat. */
    sealed interface Opened {
        /** Contratto 1.171: [reducedFrom] i byte dell'originale, quando l'utente ha chiesto la versione ridotta; null per il file com'era. */
        class Ok(val file: it.pixelbox.cmwatch.transport.FileBlob, val reducedFrom: Long? = null) : Opened
        /**
         * Il PC ha detto di no: «not in the transcript», «too large: <byte>», «missing or unreadable»… Contratto 1.171: [fit] il rifiuto
         * «too large» di un'immagine che il relay sa ridurre: solo allora l'app offre la versione ridotta.
         */
        data class Refused(val reason: String, val fit: Boolean = false) : Opened
        /** Nessuna risposta, nessuna rete, o il file non c'era più sul bus. */
        data object Failed : Opened
    }

    /** Chiede al PC un file della conversazione (`file`) e lo legge da /file/<id del comando>. */
    /** `session` null: un file dichiarato in una richiesta (contratto 1.137), servito finché la richiesta è aperta. */
    /** app-condividi-subito-30-11: `onProgress` da 0 a 1 mentre arrivano i pezzi; prima, mentre il PC li prepara, niente. */
    /**
     * Contratto 1.171 (app-file-originali-ricevuti-02-12): [fit] chiede la versione ridotta, solo dopo un rifiuto che la offre. Prima di
     * [onProgress], che resta l'ultimo: chi chiama passa l'avanzamento come lambda finale.
     */
    suspend fun openFile(session: String?, path: String, fit: Boolean = false, webp: Boolean = false, have: (String) -> ByteArray? = { null }, onProgress: (Float) -> Unit = {}): Opened {
        val id = UUID.randomUUID().toString()
        // Contratto 1.34: a pezzi, fino a 25 MB; un relay vecchio ignora `parts` e scrive il nodo unico, letto come prima.
        return when (val d = deliver(CmdOp.FILE, session, path, id, parts = true, fit = fit, webp = webp)) {
            is Delivery.Done -> if (!d.result.ok) Opened.Refused(d.result.text, d.result.fit)
                else runCatching { transport.fetchFile(id, have, onProgress) }.getOrNull()?.let { f -> Opened.Ok(f, it.pixelbox.cmwatch.rules.FileRefusal.reducedFrom(d.result.text)) } ?: Opened.Failed
            Delivery.NotSent -> Opened.Failed
        }
    }

    /** L'esito di `deliver`: il risultato del PC, oppure niente (senza rete, o nessuna risposta entro il limite). */
    sealed interface Delivery {
        data class Done(val result: CmdResult) : Delivery
        data object NotSent : Delivery
    }

    /**
     * Un invio che aspetta il suo esito, per il lavoro in background (invio programmato, revisione finale 01/10): senza
     * rete non entra nella coda offline, che scarta dopo 10 minuti, e il chiamante può riprovare con lo stesso id (il PC
     * ignora i duplicati). Aspetta anche l'apertura da Room, così non sovrascrive i comandi in sospeso salvati.
     */
    suspend fun deliver(op: CmdOp, session: String?, arg: String?, id: String, parts: Boolean = false, fit: Boolean = false, webp: Boolean = false): Delivery {
        loaded.await()
        if (!online()) return Delivery.NotSent
        dispatch(Cmd(id, op, session, arg, now(), by, device = device, parts = parts.takeIf { it }, fit = fit.takeIf { it }, webp = webp.takeIf { it }))
        snapshot.first { s -> s.pending.none { it.cmd.id == id && (it.status == PendingStatus.SENDING || it.status == PendingStatus.SENT) } }
        val r = _resultsById.value[id]
        if (r == null) forget(id)
        return r?.let { Delivery.Done(it) } ?: Delivery.NotSent
    }

    private suspend fun enqueue(cmd: Cmd) {
        val queued = _snapshot.value.pending.filter { it.status == PendingStatus.QUEUED }.map { it.cmd }
        if (queued.size >= MAX_QUEUE) { _notices.tryEmit(Notice.QueueFull); throw QueueFull() }
        _snapshot.update { it.copy(pending = it.pending + Pending(cmd, PendingStatus.QUEUED)) }
        store.savePending(queued + cmd)
    }

    /** app-tasti-riscontro-20-11 (comandi appesi): il PC ha preso il comando? false = ancora in /cmd, null = non si sa o è in coda senza rete. */
    suspend fun taken(id: String): Boolean? =
        if (_snapshot.value.pending.any { p -> p.cmd.id == id && p.status == PendingStatus.QUEUED }) null else transport.taken(id)

    /**
     * L'esito di un comando, anche arrivato dopo che l'attesa normale è finita: la prima volta che lo si trova sul bus entra in
     * `resultsById` e nei risultati, e la voce in attesa sparisce, come per un esito puntuale.
     */
    suspend fun peek(id: String): CmdResult? {
        _resultsById.value[id]?.let { return it }
        val r = runCatching { transport.peekResult(id) }.getOrNull() ?: return null
        _snapshot.update { it.copy(pending = it.pending.filter { p -> p.cmd.id != id }) }
        _resultsById.update { m -> (m + (r.id to r)).entries.toList().takeLast(MAX_RESULTS).associate { e -> e.key to e.value } }
        _results.emit(r)
        return r
    }

    private fun dispatch(cmd: Cmd) {
        _snapshot.update { it.copy(pending = it.pending.filter { p -> p.cmd.id != cmd.id } + Pending(cmd, PendingStatus.SENDING)) }
        if (cmd.op in OPTIMISTIC) optimistic(cmd)
        jobs[cmd.id]?.cancel()
        jobs[cmd.id] = scope.launch {
            val r = try {
                withTimeout(Transport.resultTimeoutMs(cmd.op)) {
                    transport.send(cmd) {
                        _snapshot.update { it.copy(pending = it.pending.map { p -> if (p.cmd.id == cmd.id && p.status == PendingStatus.SENDING) p.copy(status = PendingStatus.SENT) else p }) }
                    }
                }
            } catch (e: TimeoutCancellationException) { null } catch (e: TransportException) { null }
            if (r == null) {
                _snapshot.update { it.copy(pending = it.pending.map { p -> if (p.cmd.id == cmd.id) p.copy(status = PendingStatus.FAILED) else p }) }
            } else {
                // Prima l'esito, poi fuori dall'attesa: chi aspetta (`deliver`) si sveglia lì e lo legge subito.
                _resultsById.update { m -> (m + (r.id to r)).entries.toList().takeLast(MAX_RESULTS).associate { e -> e.key to e.value } }
                _snapshot.update { it.copy(pending = it.pending.filter { p -> p.cmd.id != cmd.id }) }
                _results.emit(r)
                // Contratto 1.112: una lettura rimpiazzata non è un rifiuto dell'utente.
                if (cmd.op !in PASSIVE && !it.pixelbox.cmwatch.rules.QuestionRules.superseded(r)) _userResults.emit(r)
            }
        }
    }

    /** La domanda sparisce subito dallo schermo; la verità torna con /state. */
    private fun optimistic(cmd: Cmd) {
        _snapshot.update { snap ->
            val s = snap.state ?: return@update snap
            snap.copy(state = s.copy(sessions = s.sessions.map {
                if (it.name != cmd.session) it
                else when (cmd.op) {
                    // Segui e non seguire si vedono subito (Franz, 16/09 01:58): campanella e bordo non aspettano il PC,
                    // altrimenti dopo la pressione lunga non cambia niente sullo schermo. Il prossimo stato dal PC comanda.
                    CmdOp.FOLLOW -> it.copy(followed = true)
                    CmdOp.UNFOLLOW -> it.copy(followed = false)
                    else -> it.copy(question = null, state = SessionState.BUSY)
                }
            }))
        }
    }

    /** Contratto 1.55: la domanda a cui rispondeva un comando, per spiegarne il rifiuto. */
    private val _answered = java.util.concurrent.ConcurrentHashMap<String, String>()
    fun answeredQuestion(cmdId: String): String? = _answered[cmdId]

    /** Riprova un comando «non consegnato» con lo stesso uuid. */
    suspend fun retry(id: String) {
        val p = _snapshot.value.pending.firstOrNull { it.cmd.id == id } ?: return
        dispatch(p.cmd)
    }

    fun forget(id: String) {
        _snapshot.update { it.copy(pending = it.pending.filter { p -> p.cmd.id != id }) }
    }

    /** Al ritorno della rete: i comandi in coda partono; quelli più vecchi di 10 minuti si scartano con avviso. */
    suspend fun flushQueue() {
        if (!online()) return
        val queued = _snapshot.value.pending.filter { it.status == PendingStatus.QUEUED }.map { it.cmd }
        if (queued.isEmpty()) return
        store.savePending(emptyList())
        _snapshot.update { it.copy(pending = it.pending.filter { p -> p.status != PendingStatus.QUEUED }) }
        val (fresh, old) = queued.partition { now() - it.issued <= MAX_QUEUE_AGE_S }
        if (old.isNotEmpty()) _notices.tryEmit(Notice.Dropped(old.size))
        fresh.forEach { dispatch(it) }
    }

    sealed class Notice {
        data object QueueFull : Notice()
        data class Dropped(val n: Int) : Notice()
    }

    companion object {
        const val MAX_QUEUE = 10
        /** Uno stato più vecchio di quello in uso, dallo stesso PC, entro questo tempo: si ignora (Task 6). */
        const val OLDER_IGNORED_S = 600L
        const val MAX_QUEUE_AGE_S = 600L
        const val EVENTS_KEEP_S = 30L * 86400
        const val FRESHNESS_TICK_MS = 30_000L
        /** Un campione uguale al precedente entro questo tempo non si salva. */
        const val SAMPLE_MIN_GAP_S = 300L
        /** La finestra di 5 ore e un'ora in più: basta per disegnarla anche appena ripartita. */
        const val SAMPLES_KEEP_S = it.pixelbox.cmwatch.rules.QuotaHistory.WINDOW_S + 3600
        const val MAX_RESULTS = 32

        /**
         * Le azioni che si vedono prima della risposta del PC: risposta e prompt (la sessione riparte), segui e non
         * seguire (campanella e bordo). Il prossimo stato che arriva dal PC comanda comunque.
         */
        private val OPTIMISTIC = setOf(CmdOp.ANSWER, CmdOp.PROMPT, CmdOp.FOLLOW, CmdOp.UNFOLLOW)
        /** Le letture che le schermate fanno da sole (terminale, chat): i loro risultati non sono azioni dell'utente. */
        // Contratto 1.72: anche la vista «Modifiche» e «Mostra tutto»; 1.74: l'elenco delle notti; 1.95 e 1.96: plugin e KPI.
        private val PASSIVE = setOf(CmdOp.SCREEN, CmdOp.LAST, CmdOp.TRANSCRIPT, CmdOp.PROJECTS, CmdOp.SEARCH, CmdOp.TIMELINE, CmdOp.PAIR_ADD, CmdOp.AGENDA, CmdOp.CHANGES, CmdOp.DIFF, CmdOp.NIGHTS, CmdOp.DONE, CmdOp.PLUGINS, CmdOp.KPI, CmdOp.RESULTS, CmdOp.WORKS, CmdOp.WORKS_ALL, CmdOp.SUBAGENTS, CmdOp.FILM_WORDS,
            // app-root-approva-07-12: una firma non si mette in coda (la richiesta scade in dieci minuti) e il rifiuto lo dice il foglio.
            CmdOp.ROOT_APPROVA, CmdOp.ROOT_RIFIUTA, CmdOp.ROOT_REG_INFO, CmdOp.ROOT_REGISTRA, CmdOp.ROOT_REG_STATO,
            // app-doppioni-08-12: «Chiudi il doppione» si fa adesso o non si fa; l'esito lo dice l'avviso.
            CmdOp.CLOSE_DUPLICATE,
            // app-note-31-12: le note hanno la loro coda su disco (NotesOutbox), senza scadenza.
            CmdOp.NOTES, CmdOp.NOTE_PUT, CmdOp.NOTE_DELETE)
    }
}
