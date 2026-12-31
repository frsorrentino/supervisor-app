package it.pixelbox.cmwatch.transport

import it.pixelbox.cmwatch.rules.NewProject
import it.pixelbox.cmwatch.rules.ShareEntry
import it.pixelbox.cmwatch.rules.ShareSettings
import it.pixelbox.cmwatch.contract.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.builtins.serializer

/** Gli stati della storia dei video promozionali (piano 16/09): uno per scena, raggiungibili via adb. */
enum class DemoStep { CALM, QUESTION, DEPLOYED, FOLLOWUP, TICK, BLOG, NEW, SHOPASK }

/**
 * Legge le fixture del contratto e simula il PC. Gli scarti temporali delle fixture 1 e 2 vengono riportati
 * a «adesso»; la fixture 3 (stale) tiene il suo ts vecchio perché deve mostrare «PC fermo».
 */
class FakeTransport(
    private val load: (String) -> String,
    private val now: () -> Long = { System.currentTimeMillis() / 1000 },
    /**
     * Ogni quanto il PC finto «ripubblica» lo stato: senza, dopo tre minuti la demo diceva «Dato vecchio» e «aggiornato 3 min fa».
     * 0 (i test) lo lascia com'è: un flusso che non finisce mai bloccava i test che lo raccolgono; le app passano 30 s.
     */
    private val publishEveryMs: Long = 0,
    /** app-root-approva-07-12: quanto «gira» il comando di root della demo dopo la firma, prima dell'esito. */
    private val rootRunMs: Long = 3000,
) : Transport {
    /** La risposta d'esempio a `op` con questo `arg`, o quella con un arg che non c'è (contratto 1.130, `attesa` di una voce chiusa). */
    fun sampleResult(op: String, arg: String?): Pair<Boolean, String> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(load("cmd-result-sample")).let { it as kotlinx.serialization.json.JsonObject }
        fun str(o: kotlinx.serialization.json.JsonElement, k: String) = ((o as kotlinx.serialization.json.JsonObject)[k] as? kotlinx.serialization.json.JsonPrimitive)?.content
        val cmds = (root["cmd"] as kotlinx.serialization.json.JsonArray).filter { str(it, "op") == op }
        val id = (cmds.firstOrNull { str(it, "arg") == arg } ?: cmds.last()).let { str(it, "id") }
        val r = (root["result"] as kotlinx.serialization.json.JsonArray).first { str(it, "id") == id }
        return (str(r, "ok") == "true") to str(r, "text").orEmpty()
    }

    /** L'anteprima della demo (contratto 1.136): dagli esempi del relay, col percorso della consegna; null per un id che la demo non ha. */
    private fun demoThumb(id: String?): String? {
        val item = runCatching { ContractJson.json.decodeFromString(it.pixelbox.cmwatch.contract.ResultsPage.serializer(), sampleText("results")) }.getOrNull()
            ?.groups?.flatMap { g -> g.items }?.firstOrNull { x -> x.id == id }
            ?: id?.let { DemoWorks.result(it, now(), emptySet()) }?.groups?.single()?.items?.single() ?: return null
        val root = kotlinx.serialization.json.Json.parseToJsonElement(load("cmd-result-sample")) as kotlinx.serialization.json.JsonObject
        val texts = (root["result"] as kotlinx.serialization.json.JsonArray).mapNotNull { r -> ((r as kotlinx.serialization.json.JsonObject)["text"] as? kotlinx.serialization.json.JsonPrimitive)?.content }
            .mapNotNull { t -> runCatching { ContractJson.json.decodeFromString(it.pixelbox.cmwatch.contract.ThumbPreview.serializer(), t) }.getOrNull()?.takeIf { p -> p.kind in setOf("image", "text") } }
        val text = item.path.substringAfterLast('.').lowercase() in setOf("md", "txt", "csv", "tsv", "json", "log", "yaml", "yml")
        val p = texts.firstOrNull { it.kind == (if (text) "text" else "image") } ?: return null
        return ContractJson.json.encodeToString(it.pixelbox.cmwatch.contract.ThumbPreview.serializer(), p.copy(id = item.id, path = item.path))
    }

    /**
     * `attesa` della fixture come la darebbe il relay (contratto 1.137): l'esempio con lo stesso id e lo stesso `archive`, poi quello con
     * lo stesso id; un id che non c'è è il rifiuto della fixture.
     */
    fun attesaSample(arg: String?, archive: Boolean): Pair<Boolean, String> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(load("cmd-result-sample")).let { it as kotlinx.serialization.json.JsonObject }
        fun str(o: kotlinx.serialization.json.JsonElement, k: String) = ((o as kotlinx.serialization.json.JsonObject)[k] as? kotlinx.serialization.json.JsonPrimitive)?.content
        val cmds = (root["cmd"] as kotlinx.serialization.json.JsonArray).filter { str(it, "op") == "attesa" }
        val results = (root["result"] as kotlinx.serialization.json.JsonArray)
        fun resultOf(c: kotlinx.serialization.json.JsonElement) = results.first { str(it, "id") == str(c, "id") }.let { r -> (str(r, "ok") == "true") to str(r, "text").orEmpty() }
        val same = cmds.filter { str(it, "arg") == arg }
        val pick = same.firstOrNull { (str(it, "archive") == "true") == archive } ?: same.firstOrNull()
        return pick?.let(::resultOf) ?: cmds.map(::resultOf).firstOrNull { !it.first } ?: (false to "$arg: no wait")
    }

    /**
     * Le attese della fixture portate ad adesso (app-play-aggiornamento-18-11): la pagina è di ora e ogni voce tiene la sua distanza da
     * lei, come fa [rebase] con lo stato; prima una voce diceva «Ti aspetta da 66 g».
     */
    private fun waitsShift(): Long = now() - ContractJson.decodeWaits(sampleText("attese")).at
    private fun waitsNow(): String = ContractJson.decodeWaits(sampleText("attese")).let { p ->
        val d = now() - p.at
        ContractJson.json.encodeToString(WaitsPage.serializer(), p.copy(at = p.at + d, items = listOfNotNull(demoUrgent().takeIf { w -> !urgentDone && !standby.containsKey(w.task!!) }) + p.items.filter { w -> w.task?.let { t -> standby.containsKey(t) } != true }.map { w -> silenced(w.copy(at = w.at + d)) }))
    }
    /** app-schede-urgenti-28-12 (contratto 1.193): la scheda urgente della demo, inventata: una falla aperta di storefront da 20 ore. La stessa di demo.ts. */
    @Volatile private var urgentDone = false
    private fun demoUrgent(): WaitItem {
        val it = java.util.Locale.getDefault().language == "it"
        val at = now() - 72_600
        fun act(label: String, style: String, op: String, field: String? = null) = WaitAction(
            label, style = style, recommended = style == "primary", textField = field,
            cmd = kotlinx.serialization.json.JsonObject(mapOf("op" to kotlinx.serialization.json.JsonPrimitive(op), "arg" to kotlinx.serialization.json.JsonPrimitive(DEMO_URGENT))),
        )
        return WaitItem(
            id = "w00000000f6", type = "carta", kind = "ok", label = "decide", labelText = if (it) "Decidi" else "Decide", session = current.value.sessions.getOrNull(1)?.name, task = DEMO_URGENT,
            title = if (it) "Pagine degli ordini: falla aperta" else "Order pages: open hole",
            text = if (it) "Chiudo le pagine degli ordini a chi non è entrato?" else "Do I close the order pages to whoever is not signed in?",
            at = at, state = "open", cardId = "w00000000f6", blocking = true, link = "#/attesa/w00000000f6", answer = WaitAnswer("approve", DEMO_URGENT),
            card = WaitCard(
                what = if (it) "il controllo sulle pagine degli ordini" else "the check on the order pages", where = if (it) "il sito di storefront" else "storefront's site",
                undo = "si", undoHow = if (it) "tornano le pagine di prima" else "the pages of before come back",
            ),
            urgency = Urgency("falla", if (it) "Chiunque può leggere gli ordini, senza entrare" else "Anyone can read the orders, without signing in", at),
            advice = WaitAdvice(if (it) "Sì: la correzione è pronta e provata in staging." else "Yes: the fix is ready and tried on staging.", approve = true),
            actions = listOf(act(if (it) "Approva" else "Approve", "primary", "approve"), act(if (it) "Chiudi senza ok" else "Close without ok", "secondary", "approval_close", "text")),
        )
    }
    private fun waitNow(raw: String): String = runCatching { ContractJson.decodeWait(raw) }.getOrNull()
        ?.let { w -> ContractJson.json.encodeToString(WaitItem.serializer(), silenced(w.copy(at = w.at + waitsShift()))) } ?: raw
    /** Contratto 1.163 (app-standby-per-te-26-11): i compiti messi in stand by col tasto, con l'ora; le loro voci escono dalle attese, come nel relay. */
    private val standby = java.util.concurrent.ConcurrentHashMap<String, Long>()
    /** Contratto 1.159: le scadenze del silenzio assenso messe col tasto, per compito; le attese le portano come farebbe il relay. */
    private val silence = java.util.concurrent.ConcurrentHashMap<String, Long>()
    /** Contratto 1.177: gli accessi limitati della demo, per nome. */
    private val shares = java.util.concurrent.ConcurrentHashMap<String, ShareEntry>()
    // Contratto 1.160: la fixture è di prima; la demo dà `silence_ok` alle prove, come il registro su una prova che non pubblica.
    private fun silenced(w0: WaitItem): WaitItem {
        val w = if (w0.silenceOk == null) w0.copy(silenceOk = w0.kind == "prova") else w0
        return w.task?.let { t -> silence[t] }?.let { u -> w.copy(silenceUntil = u) } ?: w
    }

    fun sampleText(op: String): String {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(load("cmd-result-sample")).let { it as kotlinx.serialization.json.JsonObject }
        fun str(o: kotlinx.serialization.json.JsonElement, k: String) = ((o as kotlinx.serialization.json.JsonObject)[k] as? kotlinx.serialization.json.JsonPrimitive)?.content
        val id = (root["cmd"] as kotlinx.serialization.json.JsonArray).first { str(it, "op") == op }.let { str(it, "id") }
        return (root["result"] as kotlinx.serialization.json.JsonArray).first { str(it, "id") == id }.let { str(it, "text") }.orEmpty()
    }

    // Contratto 1.106: Da guardare con il risultato della fixture state-3, così la demo e gli screenshot lo mostrano.
    /** Le favicon della demo (app-favicon-siti-18-11): storefront e blog sono siti, payments-api no e tiene l'icona di oggi. */
    @kotlinx.serialization.Serializable private class DemoFavicons(val hashes: Map<String, String> = emptyMap(), val images: Map<String, FaviconImage> = emptyMap())
    private val demoFavicons: DemoFavicons = runCatching {
        ContractJson.json.decodeFromString(DemoFavicons.serializer(), javaClass.getResourceAsStream("demo-favicons.json")!!.bufferedReader().readText())
    }.getOrDefault(DemoFavicons())
    private fun faviconOf(name: String): String? = demoFavicons.hashes[when (name) { "atlas-shop" -> "storefront"; "field-notes" -> "blog"; else -> name }]

    /**
     * I sottoagenti della demo (app-sottoagenti-23-11, contratto 1.158), come nel mockup A scelto da Franz: atlas-shop ne ha lanciati
     * 7, due al lavoro. [at] è l'inizio del più recente; lo stato ne porta 3, l'op `subagents` tutti.
     */
    private fun demoSubagents(name: String, at: Long): Subagents? {
        if (name != "atlas-shop") return null
        fun a(id: String, type: String, desc: String, model: String, bg: Boolean, start: Long, end: Long?, tin: Long = 0, tout: Long = 0) =
            Subagent(id, type, desc, model, bg, 1, at - start, end?.let { at - it }, end != null, if (end != null) SubagentTokens(tin, tout) else null)
        val items = listOf(
            a("a01", "general-purpose", "Measure checkout on three browsers", "claude-sonnet-5-5", true, 240, null),
            a("a02", "Explore", "Find where the cart total is recomputed", "claude-haiku-5-5", false, 0, null),
            a("a03", "Explore", "Read the failing checkout tests", "claude-haiku-5-5", false, 420, 402, 69_142, 589),
            a("a04", "general-purpose", "Compare the Stripe webhook payloads", "claude-sonnet-5-5", true, 900, 610, 182_400, 2_310),
            a("a05", "Explore", "List the slow queries of the orders page", "claude-haiku-5-5", false, 1500, 1440, 54_020, 410),
            a("a06", "general-purpose", "Draft the migration for saved carts", "claude-sonnet-5-5", true, 2600, 2100, 240_900, 5_800),
            a("a07", "Explore", "Map the gift card flow", "claude-haiku-5-5", false, 3300, 3180, 41_200, 350),
        )
        return Subagents(items.size, items.count { !it.finished }, at, items)
    }

    companion object {
        /** app-schede-urgenti-28-12: il compito della scheda urgente della demo. */
        const val DEMO_URGENT = "demo-order-pages"
        /** app-root-dispositivo-28-12: il telefono della demo, quello che approva i comandi di root (l'uid di contract/state-1-question.json). */
        const val DEMO_PHONE = "phoneUid00000000000000000000"
    }
    private val current = MutableStateFlow(stopped(rebase(ContractJson.decodeState(load("state-1-question")))).copy(prove = ProveSummary(2, 1), decisions = DecisionsSummary(2, 1, 3), results = ContractJson.decodeState(load("state-3-stale")).results, monitors = demoSummary(), ops = demoOps(), root = listOf(demoRoot()), rootDevice = RootDevice(DEMO_PHONE, "Pixel 9", "phone", now() - 86400 * 20)))

    // Contratto 1.133 nella demo (app-monitoraggi-aggiorna-10-11): i Monitoraggi della fixture nella home, aggiornabili quelli che la fixture
    // del relay dice tali (prezzi-portatili sì, adozione no); «Aggiorna adesso» gira [DEMO_REFRESH_S] secondi e finisce con l'ora nuova, poi il tasto resta spento per [DEMO_RETRY_S].
    /** I file dei lavori della demo su cui si è toccato «Visto». */
    private val worksSeen: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    private val refreshing = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val refreshed = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private fun demoSummary(): MonitorsSummary? = runCatching { ContractJson.decodeMonitors(sampleText("monitors")).items }.getOrNull()?.let { l -> MonitorsSummary(l.size, l.count { it.status == "watch" }, l.mapNotNull { it.at }.maxOrNull()) }
    // Contratti 1.158 e 1.159: le op dei sottoagenti e del silenzio assenso, finché le fixture del relay non le portano.
    private fun demoOps(): List<String>? = ContractJson.decodeState(load("state-1-question")).ops?.let { o -> o + listOf("works", "works_all", "film_words", "monitor_refresh", "subagents", "silence", "root_approva", "root_rifiuta", "root_reg_info", "root_registra", "root_reg_stato").filter { it !in o } }

    /**
     * app-root-approva-07-12: la richiesta «Comando di root» della demo, la stessa di demo.ts della web: un apt install consueto di
     * storefront in attesa da un minuto, che scade fra nove. Id e sfida finti ma della misura vera (16 e 32 byte), così D si calcola.
     */
    private fun demoRoot(): RootRequest {
        val it = java.util.Locale.getDefault().language == "it"
        val t = now()
        return RootRequest(
            id = "d3e0d3e0d3e0d3e0d3e0d3e0d3e0d3e0", sessione = "storefront",
            motivo = if (it) "Le anteprime dei prodotti vogliono i font delle emoji: senza, le etichette escono a quadratini." else "The product previews need the emoji fonts: without them the labels render as boxes.",
            comando = listOf("/usr/bin/apt", "install", "-y", "fonts-noto-color-emoji"), comandoTesto = "/usr/bin/apt install -y fonts-noto-color-emoji",
            sfida = "ZGVtby1zZmlkYS0zMi1ieXRlLWRlbGxhLWRlbW8tb2s", creata = t - 60, scade = t + 540, consueto = true,
        )
    }
    private val bg = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
    private var regReads = 0
    private fun putRoot(x: RootRequest) { current.value = current.value.let { st -> st.copy(ts = now(), root = st.root?.map { y -> if (y.id == x.id) x else y }) } }
    private fun demoMonitor(c: MonitorCard): MonitorCard {
        if (!c.refreshable) return c.copy(refresh = null)
        val t = now()
        refreshing[c.id]?.let { s ->
            if (t - s < DEMO_REFRESH_S) return c.copy(refreshable = true, refresh = MonitorRefresh("running", s, timeoutS = 60))
            refreshing.remove(c.id); refreshed[c.id] = s + DEMO_REFRESH_S
        }
        refreshed[c.id]?.let { e -> return c.copy(refreshable = true, at = e, refresh = MonitorRefresh("ok", e - DEMO_REFRESH_S, e, 0, null, e + DEMO_RETRY_S, 60)) }
        return c.copy(refreshable = true, refresh = c.refresh ?: MonitorRefresh("idle", timeoutS = 60))
    }
    private fun demoMonitors(): MonitorsPage = ContractJson.decodeMonitors(sampleText("monitors")).let { p -> p.copy(items = p.items.map(::demoMonitor)) }
    private fun cardJson(c: MonitorCard): String = ContractJson.json.encodeToString(MonitorCard.serializer(), c)
    private fun demoProva(arg: String): ProvaOne? {
        val n = arg.trim().toLongOrNull() ?: return null
        val page = runCatching { ContractJson.decodeProve(sampleText("prove")) }.getOrNull() ?: return null
        page.groups.flatMap { it.prove }.firstOrNull { it.id == n }?.let { p ->
            return ProvaOne(p.id, p.task, p.short, p.title, p.session, p.project, p.build, p.dove, p.fai, p.atteso, "todo", null, page.at)
        }
        return page.ko.firstOrNull { it.id == n }?.let { k -> ProvaOne(k.id, k.task, k.short, null, null, null, k.build, k.dove, k.fai, k.atteso, "ko", k.text, page.at) }
    }

    /**
     * Contratto 1.68 nella demo (Franz, 15/10 dalla web app): atlas-shop ferma per te con un login, field-notes con un ok
     * alla fine del turno; tutte e due in `attention`, così si vedono le card in cima, il banner della master e l'avviso.
     * Per posizione nella fixture, non per nome: con DemoText i nomi sono già storefront e blog (15/10, le ferme non
     * comparivano nella demo dell'app).
     */
    private fun stopped(s: State): State {
        val t = s.ts
        val shop = s.sessions.getOrNull(1)?.name ?: return s
        val blog = s.sessions.getOrNull(2)?.name ?: return s
        val login = NeedsYou("Log in to the payment sandbox and send me the code", t - 420)
        val ok = TurnBlocking("ok to publish the post", t - 240)
        val sessions = s.sessions.map {
            when (it.name) {
                shop -> it.copy(needsYou = login)
                blog -> it.copy(turnBlocking = ok)
                else -> it
            }
        }
        val extra = listOf(
            Attention("needs_you", shop, shop, login.reason, login.at),
            Attention("turn_blocking", blog, blog, ok.text, ok.at),
        )
        return s.copy(sessions = sessions, attention = (s.attention.orEmpty() + extra).sortedBy { it.since })
    }
    private val eventList = demoEvents(ContractJson.decodeEvents(load("events-sample")), ContractJson.decodeState(load("state-1-question")))
    private val results = HashMap<String, CmdResult>()

    // app-play-aggiornamento-18-11: lo stato esce con l'ora di adesso a ogni ripubblicazione, come fa il relay e come la demo web.
    override val state: Flow<State> get() = if (publishEveryMs <= 0) current else kotlinx.coroutines.flow.combine(current, kotlinx.coroutines.flow.flow { while (true) { emit(Unit); kotlinx.coroutines.delay(publishEveryMs) } }) { s, _ ->
        s.copy(ts = maxOf(s.ts, now()))
    }
    override val events: Flow<List<Event>> = MutableStateFlow(eventList)
    override suspend fun fetchEvent(key: String): Event? = eventList.firstOrNull { it.key == key }
    /** Le chiavi degli eventi della Demo: fuori dalla Demo si tolgono da Room. */
    val eventKeys: Set<String> get() = eventList.map { it.key }.toSet()

    // Ruoli della storia, per id della fixture `state-1-question`: la sessione della domanda è quella del deploy, la ferma
    // scrive il post. Per id e non per posizione: ogni risposta riordina la lista.
    private val base = ContractJson.decodeState(load("state-1-question"))
    private val deployId = base.sessions[0].id
    private val shopId = base.sessions[1].id
    private val blogId = base.sessions[2].id
    private val newId = base.sessions[3].id
    private val originalQuestion = base.sessions[0].question
    private var screenGrowth = 0
    /** L'agenda della demo (contratti 1.46 e 1.47), che `agenda_set` cambia. */
    private var demoAgenda = listOf(
        AgendaRow("aperto", "agenzia", "franz", "Confirm the 6 client ids with a candidate", ".claude/to-decide-client-id.md",
            detail = "Six ids have a likely client from the invoices.\nConfirm them one by one, then the import can run.", key = "d1"),
        AgendaRow("aperto", "personale", "franz", "Renew the domain of the docs site", "orbit-docs", key = "d2"),
        AgendaRow("aperto", "personale", "claude", "Move the docs site to the new host", "orbit-docs", key = "d3"),
        AgendaRow("aperto", "postazione", "claude", "Clear the orphan plugin caches", "after restarting every session", key = "d4"),
        AgendaRow("sospeso", "agenzia", "terzi", "Staging of atlas-shop not reachable from the CLI", "", until = "2026-10-20", key = "d5"),
        AgendaRow("aperto", "agenzia", "terzi", "Client answer on the domain", "", key = "d6"),
        AgendaRow("fatto", "postazione", "nessuno", "Backups of the workstation every night", "crontab", key = "d7"),
    )
    private var demoAgendaSeq = 7
    /** Acceso da FOLLOWUP: il terminale della sessione del deploy cresce a ogni cattura e TICK fa avanzare il lavoro. */
    private var growing = false
    private val ticks = listOf("Edit CHANGELOG.md" to "Edit", "Tag v2.8.0" to "Bash", "Push the tag" to "Bash")
    private var tick = 0

    /** Porta la demo allo stato di una scena. I testi sono in inglese come la demo. */
    fun demoStep(step: DemoStep) {
        val s = current.value
        val t = now()
        fun at(id: String, f: (Session) -> Session) = s.copy(ts = t, sessions = Order.sessions(s.sessions.map { if (it.id == id) f(it) else it }))
        if (step != DemoStep.FOLLOWUP && step != DemoStep.TICK) growing = false
        current.value = when (step) {
            // Nessuna sessione seguita all'inizio: la pressione lunga della scena 3 deve accendere la campanella, non trovarla accesa.
            // La sessione del rilascio non è mai vuota: al polso una card «Idle» senza testo è un buco (Franz, 18/09 07:39).
            DemoStep.CALM -> s.copy(ts = t, sessions = Order.sessions(s.sessions.map {
                if (it.id == deployId) it.copy(state = SessionState.BUSY, question = null, since = t - 900, turnStarted = t - 900, followed = false, tool = "Bash", toolNote = "Running the staging checks for 2.8.0") else it.copy(followed = false)
            }))
            // Id nuovo a ogni scena: con quello della fixture, già tra le domande viste, la notifica non partiva.
            DemoStep.QUESTION -> at(deployId) { it.copy(state = SessionState.WAITING, since = t, question = originalQuestion?.copy(id = "${originalQuestion.id}-$t", askedAt = t)) }
            DemoStep.DEPLOYED -> at(deployId) {
                it.copy(
                    state = SessionState.IDLE, question = null, since = t, followed = true,
                    outcome = Outcome(
                        "Deployed 2.8.0, smoke tests green",
                        "Deployed 2.8.0 to production. Smoke tests are green on checkout, refunds and webhooks; error rate unchanged after ten minutes.", t,
                    ),
                )
            }
            DemoStep.FOLLOWUP -> {
                screenGrowth = 0; growing = true; tick = 0
                at(deployId) { it.copy(state = SessionState.BUSY, turnStarted = t, since = t, tool = "Bash", toolNote = "Update the changelog and tag the release") }
            }
            // Il Terminale chiede una cattura nuova solo quando la sessione cambia: ogni tick le dà il passo successivo.
            // Senza lavoro in corso il tick rinfresca solo l'ora dello stato: dopo tre minuti fermi la demo risultava
            // vecchia e l'app spegneva i tasti (prova 17/09 07:41).
            DemoStep.TICK -> if (!growing) s.copy(ts = t) else {
                val (note, tool) = ticks[tick % ticks.size]; tick++
                at(deployId) { it.copy(since = t, tool = tool, toolNote = note) }
            }
            // La Panoramica del film arriva DOPO che la domanda del deploy è stata risposta: la domanda aperta che mostra
            // deve essere di un'altra sessione, se no si vede come aperta una cosa già chiusa (Franz, 21/09 08:44).
            DemoStep.SHOPASK -> at(shopId) {
                it.copy(
                    state = SessionState.WAITING, since = t,
                    question = originalQuestion?.copy(
                        id = "shop-$t", askedAt = t,
                        text = "The checkout tests pass. Ship the Stripe webhook change?",
                    ),
                )
            }
            DemoStep.BLOG -> at(blogId) { it.copy(state = SessionState.BUSY, turnStarted = t, since = t, toolNote = "Draft a post about the 2.8.0 release") }
            // L'ultima scena del film («Start the next one»): una sessione appena nata, su un lavoro NUOVO — non una
            // correzione (Franz, 19/09 12:06). Il testo sta in due righe e lascia una barra di quota sulla tile.
            DemoStep.NEW -> s.copy(ts = t, sessions = Order.sessions(s.sessions.map {
                if (it.id == newId) it.copy(
                    state = SessionState.BUSY, question = null, since = t - 120, turnStarted = t - 120, followed = false,
                    tool = "Edit", toolNote = "Sketch the new pricing page for the App Store listing",
                ) else it.copy(state = SessionState.IDLE, question = null, followed = false)
            }))
        }
    }

    fun useFixture(name: String) {
        val s = ContractJson.decodeState(load(name))
        current.value = if (name.endsWith("stale")) s else rebase(s)
    }

    private fun rebase(s: State): State {
        val d = now() - s.ts
        fun sh(t: Long?) = t?.plus(d)
        // La pubblicazione (1.43) segue `ts`: con quella della fixture la demo era vecchia di mesi e la quota diceva «lettura di 66 g fa».
        return s.copy(ts = s.ts + d, publishedAt = null, worksAllRev = s.worksAllRev ?: "demo0000", sessions = s.sessions.map { ses ->
            ses.copy(since = ses.since + d, turnStarted = sh(ses.turnStarted), favicon = ses.favicon ?: faviconOf(ses.name), worksRev = ses.worksRev ?: "demo0000".takeIf { DemoWorks.has(ses.name) },
                subagents = ses.subagents ?: demoSubagents(ses.name, s.ts + d)?.let { it.copy(items = it.items.take(3)) },
                question = ses.question?.let { it.copy(askedAt = it.askedAt + d) },
                outcome = ses.outcome?.let { it.copy(at = it.at + d) },
                // Contratto 1.72: i conteggi della pillola sono di adesso (nella fixture `at` non segue `ts`).
                changes = ses.changes?.copy(at = s.ts + d))
        },
            // Demo per i video (16/09 16:05): la finestra delle 5 ore è in corso da tre ore, così il ritmo ha una linea e una
            // proiezione; la settimana e l'ultimo uso dei progetti seguono lo stesso spostamento delle sessioni.
            quota = s.quota.mapValues { (_, q) ->
                q.copy(
                    resetH5 = if (q.h5 != null && q.resetH5 != null) now() + DEMO_WINDOW_LEFT_S else sh(q.resetH5),
                    resetW7 = sh(q.resetW7),
                )
            },
            projects = s.projects.map { it.copy(lastUsed = sh(it.lastUsed)) },
            // Contratto 1.83: nella demo la domanda del server MCP resta aperta un'ora, il tempo di guardarla.
            elicitations = s.elicitations.map { it.copy(askedAt = it.askedAt + d, expiresAt = now() + 3_600) },
        )
    }

    /**
     * I campioni della quota delle 5 ore che l'orologio avrebbe registrato nelle ultime tre ore: salgono fino alla quota di
     * adesso. Servono solo alla demo, dove lo stato non cambia mai e il ritmo resterebbe senza linea.
     */
    fun demoQuotaSamples(): Map<String, List<it.pixelbox.cmwatch.rules.QuotaHistory.Sample>> {
        val s = current.value
        return s.quota.filter { (_, q) -> q.h5 != null && q.resetH5 != null }.mapValues { (_, q) ->
            val fine = now()
            val inizio = maxOf(q.resetH5!! - it.pixelbox.cmwatch.rules.QuotaHistory.WINDOW_S, fine - 3 * 3600) + 600
            val passi = 9
            (0..passi).map { i ->
                val ts = inizio + (fine - inizio) * i / passi
                it.pixelbox.cmwatch.rules.QuotaHistory.Sample(ts, (q.h5!! * (i + 1) / (passi + 1)))
            }
        }
    }

    /** Gli eventi della fixture portati ad adesso, più un giro di eventi sparsi lungo la giornata per le colonne di «Oggi». */
    private fun demoEvents(fixture: List<Event>, base: State): List<Event> {
        // Il più recente della fixture cade adesso: gli eventi restano tutti, con le stesse distanze, e nessuno nel futuro.
        val d = now() - (fixture.maxOfOrNull { it.ts } ?: base.ts)
        val nomi = base.sessions.map { it.name }
        val tipi = listOf(EventKind.OUTCOME, EventKind.LAUNCHED, EventKind.ANSWERED, EventKind.QUESTION)
        val sparsi = (1..14).map { k ->
            val nome = nomi[k % nomi.size]
            Event(key = "demo-$k", kind = tipi[k % tipi.size], session = nome, ts = now() - k * 47L * 60, title = nome)
        }
        return (fixture.map { it.copy(ts = it.ts + d) } + sparsi).sortedByDescending { it.ts }
    }

    override suspend fun fetchState(): State = current.value

    /** Demo: l'immagine resta in memoria, basta che `report` la trovi. */
    private val shared = HashSet<String>()
    override suspend fun share(id: String, mime: String, data: ByteArray, maxBytes: Int, name: String?, partsMax: Long?) {
        // Come il canale vero: oltre il limite si rifiuta prima di scrivere.
        val max = partsMax?.toInt() ?: maxBytes
        if (data.size > max) throw TransportException.TooLarge(data.size, max)
        shared += id
    }

    /**
     * app-tasti-riscontro-20-11: il comando appeso della demo. «Interrompi» su una sessione al lavoro resta in /cmd per [HANG_TAKEN_S] secondi, poi il PC lo
     * prende e l'esito arriva dopo [HANG_RESULT_S], oltre l'attesa normale: così si vedono tutte le righe di un comando che non torna.
     */
    private val hanging = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, String>>()
    override suspend fun taken(id: String): Boolean? = hanging[id]?.let { (at, _) -> now() - at >= HANG_TAKEN_S } ?: true
    override suspend fun peekResult(id: String): CmdResult? {
        val (at, name) = hanging[id] ?: return results[id]
        if (now() - at < HANG_RESULT_S) return null
        // L'esito tardi ferma davvero il turno, come lo Stop puntuale.
        return results.getOrPut(id) {
            current.value = current.value.let { st -> st.copy(sessions = st.sessions.map { if (it.name == name) it.copy(state = SessionState.IDLE, turnStarted = null) else it }) }
            CmdResult(id, true, "$name: stopped", now())
        }
    }

    override suspend fun send(cmd: Cmd, onWritten: () -> Unit): CmdResult {
        onWritten()
        current.value.sessions.firstOrNull { it.name == cmd.session }?.takeIf { cmd.op == CmdOp.INTERRUPT && (it.state == SessionState.BUSY || it.state == SessionState.AWAITING) }
            ?.let { ses -> if (cmd.id !in results) { hanging.putIfAbsent(cmd.id, now() to ses.name); kotlinx.coroutines.awaitCancellation() } }
        results[cmd.id]?.let { return it }
        val s = current.value
        val ses = s.sessions.firstOrNull { it.name == cmd.session }
        fun ok(text: String) = CmdResult(cmd.id, true, text, now())
        fun ko(text: String) = CmdResult(cmd.id, false, text, now())
        val r = when (cmd.op) {
            CmdOp.ANSWER -> {
                val q = ses?.question
                val opt = q?.options?.firstOrNull { it.n.toString() == cmd.arg }
                when {
                    ses == null -> ko("no session ${cmd.session}")
                    q == null -> ko("${ses.name} has no question")
                    // Contratto 1.10: «Type something.» e «Chat about this», con i testi del relay.
                    cmd.arg?.startsWith("text:") == true -> {
                        val t = cmd.arg.removePrefix("text:")
                        if (t.isBlank()) ko("empty text") else {
                            replace(ses.copy(question = null, state = SessionState.BUSY, since = now(), turnStarted = now(), tool = "Bash", toolNote = t))
                            ok("answered ${q.options.size + 1}. $t")
                        }
                    }
                    cmd.arg == "chat" -> {
                        replace(ses.copy(question = null, state = SessionState.IDLE, since = now()))
                        ok("answered ${q.options.size + 2}. Chat about this")
                    }
                    cmd.arg?.toIntOrNull() == null -> ko("answer ${cmd.arg}: expected a number, text:<text> or chat")
                    else -> {
                        // Dopo la risposta la sessione dice cosa sta facendo, non «turno in corso» (Franz, 18/09 07:39).
                        replace(ses.copy(question = null, state = SessionState.BUSY, since = now(), turnStarted = now(), tool = "Bash", toolNote = "Deploying 2.8.0 to production"))
                        ok("answered ${cmd.arg}. ${opt?.label ?: cmd.arg}")
                    }
                }
            }
            // Contratto 1.63: con `at` il prompt aspetta nella coda della sessione; nella demo non parte.
            CmdOp.PROMPT -> if (ses == null) ko("no session ${cmd.session}") else if (cmd.at != null) {
                val hm = java.time.Instant.ofEpochSecond(cmd.at).atZone(java.time.ZoneId.systemDefault()).toLocalTime().toString().take(5)
                ok("scheduled for $hm: ${ses.name} gets it then (at its first stop after, if it is working)")
            } else {
                replace(ses.copy(state = SessionState.BUSY, question = null, turnStarted = now(), tool = "Bash", toolNote = cmd.text ?: ses.toolNote)); ok("delivered")
            }
            CmdOp.LAUNCH -> s.projects.firstOrNull { it.path == cmd.arg }?.let { p ->
                // Demo (piano 16/09): la sessione del progetto si mette al lavoro, così la storia arriva sulla sua Scheda.
                current.value = s.copy(ts = now(), sessions = Order.sessions(s.sessions.map {
                    if (it.name == p.name) it.copy(state = SessionState.BUSY, question = null, turnStarted = now(), since = now(), tool = "Bash", toolNote = cmd.text ?: it.toolNote) else it
                }))
                CmdResult(cmd.id, true, "launched ${p.name} (${p.account})", now(), session = p.name)
            } ?: ko("unknown project")
            CmdOp.FOLLOW -> if (ses == null) ko("no session ${cmd.session}") else {
                current.value = s.copy(sessions = s.sessions.map { it.copy(followed = it.name == ses.name) }); ok("following ${ses.name}")
            }
            CmdOp.UNFOLLOW -> { current.value = s.copy(sessions = s.sessions.map { it.copy(followed = false) }); ok("unfollowed") }
            CmdOp.RESUME -> if (ses?.state == SessionState.GONE) ko("${ses.name} is gone: use launch") else ok("resumed")
            CmdOp.SCREEN -> if (ses == null) ko("no session ${cmd.session}") else {
                // Dopo il passo FOLLOWUP il terminale cresce a ogni cattura: nel video le righe arrivano dal vivo.
                // Nel video il terminale deve mostrare quello che Claude SCRIVE mentre lavora — le sue frasi e le chiamate
                // agli strumenti — non un log di shell né la risposta finale (Franz, 20/09 17:23). Righe sotto i 28
                // caratteri, la larghezza del polso.
                val extra = listOf("⏺ Updating the changelog", "Edit(CHANGELOG.md)", "⏺ Tagging the release", "Bash(git tag v2.8.0)", "⏺ Pushing the tag", "Bash(git push --tags)")
                val righe = if (ses.id == deployId && growing) extra.take(screenGrowth++.coerceAtMost(extra.size)) else listOf("Edit app/admin.py", "Read app/seed.py")
                ok((listOf("⏺ Reading the checklist", "Read(RELEASE.md)") + righe).joinToString("\n"))
            }
            // Contratto 1.17 (R3): i testi del relay, di successo e di rifiuto.
            CmdOp.NIGHT_ADD -> {
                val p = s.projects.firstOrNull { it.path == cmd.arg }
                val items = s.night.items.orEmpty()
                when {
                    p == null -> ko("${cmd.arg} is not a published project")
                    cmd.text.isNullOrBlank() -> ko("empty prompt: nothing to queue")
                    items.size >= 8 -> ko("tonight's queue is full (8 jobs): remove one first")
                    else -> {
                        val id = "%08x".format((cmd.id + now()).hashCode())
                        val prompt = cmd.text!!.lineSequence().joinToString(" ").trim().let { if (it.length <= 160) it else it.take(160).substringBeforeLast(' ') }
                        val next = items + NightItem(id, p.path, p.name, prompt, now())
                        current.value = s.copy(ts = now(), night = s.night.copy(queued = next.size, items = next))
                        CmdResult(cmd.id, true, "queued for tonight: ${p.name} (${p.account}), job $id", now(), job = id)
                    }
                }
            }
            CmdOp.NIGHT_REMOVE -> {
                val items = s.night.items.orEmpty()
                val it = items.firstOrNull { i -> i.id == cmd.arg }
                when {
                    it == null -> ko("no job ${cmd.arg} in tonight's queue")
                    it.started != null -> ko("job ${it.id} has already started: it cannot be removed")
                    else -> {
                        val next = items - it
                        current.value = s.copy(ts = now(), night = s.night.copy(queued = next.size, items = next))
                        ok("removed from tonight's queue: ${it.id}")
                    }
                }
            }
            // Contratto 1.19 (R5): i testi del relay; la sessione deve essere viva.
            // Contratto 1.50: fino a 5 id separati da virgola, letti tutti prima di salvarne uno.
            // Contratto 1.194: la demo «legge» sempre le stesse due frasi, inventate, come demoTransport.ts.
            CmdOp.FILM_WORDS -> if (cmd.arg == null || cmd.arg !in shared) ko("video missing or unreadable")
                else ok(ContractJson.json.encodeToString(it.pixelbox.cmwatch.contract.FilmWords.serializer(), it.pixelbox.cmwatch.contract.FilmWords(voice = true, words = listOf(
                    it.pixelbox.cmwatch.contract.FilmWord(0.0, 2.6, "La pagina del negozio è aperta."),
                    it.pixelbox.cmwatch.contract.FilmWord(4.0, 8.9, "Quando tocco il carrello, il totale in basso trema."),
                ))))
            CmdOp.REPORT -> {
                val ids = cmd.arg?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                val saved = { i: String -> "docs/segnalazioni/demo-${i.take(8)}.jpg" }
                when {
                    ses == null || ses.state == SessionState.GONE -> ko("no session ${cmd.session}")
                    (cmd.text?.length ?: 0) > 4000 -> ko("text too long: at most 4000 characters")
                    ids.size > 5 -> ko("too many attachments: at most 5")
                    ids.any { it !in shared } -> ko("image missing or unreadable")
                    ids.isEmpty() && cmd.text.isNullOrBlank() -> ko("empty report: nothing to send")
                    ids.size > 1 -> ok("sent to ${ses.name}: images saved as ${ids.joinToString(", ") { saved(it) }}")
                    ids.size == 1 -> ok("sent to ${ses.name}: image saved as ${saved(ids[0])}")
                    else -> ok("sent to ${ses.name}")
                }
            }
            CmdOp.ALLOW_ALL -> ko("no «don't ask again» option on this question")
            CmdOp.LAST -> ses?.outcome?.full?.takeIf { it.isNotBlank() }?.let { ok(it) } ?: ko("${cmd.session}: nessun messaggio da leggere")
            // Contratto 1.9: i testi del relay, di successo e di rifiuto.
            CmdOp.REOPEN -> when {
                // app-play-aggiornamento-18-11: la demo non ha la master e la home offre «Riapri»; prima rispondeva «master is not a
                // closed session». Ora la master si apre, ferma, con un esito e i prossimi passi, come FeatureDemoState.
                ses == null && cmd.session == "master" -> {
                    val t = now()
                    val m = Session(id = "demo-master", name = "master", account = "personal", project = "personal/control-room", state = SessionState.IDLE, since = t,
                        outcome = Outcome("Two sessions wait for you", "Esito: storefront and payments-api wait for your ok; the blog post is ready.\nProssimi: open storefront · publish the post", t))
                    current.value = current.value.let { st -> st.copy(ts = t, sessions = Order.sessions(st.sessions + m)) }
                    ok("reopened master (personal): last conversation in the folder")
                }
                ses == null -> ko("${cmd.session} is not a closed session")
                ses.state != SessionState.GONE -> ko("${ses.name} is already running")
                else -> ok("reopened ${ses.name} (${ses.account}): last conversation in the folder")
            }
            // Contratto 1.12: la demo non cambia modello né effort, lo dice come farebbe il relay con una sessione occupata.
            CmdOp.MODEL, CmdOp.EFFORT -> ko("${cmd.session}: not available in demo")
            // Contratto 1.22: la demo non ha una trascrizione; la chat resta quella dei messaggi mandati.
            CmdOp.TRANSCRIPT -> ko("${cmd.session}: no transcript")
            // La Demo non ha file del PC da servire.
            CmdOp.FILE -> ko("missing or unreadable")
            CmdOp.SLASH -> ok("sent /${cmd.arg} to ${cmd.session}")
            // Contratto 1.26: i progetti della Demo, dal più recente, come li ordina il relay.
            CmdOp.PROJECTS -> ok(ContractJson.json.encodeToString(ProjectsPage.serializer(), ProjectsPage(
                s.projects.sortedWith(compareBy<Project> { it.lastUsed == null }.thenByDescending { it.lastUsed ?: 0 }.thenBy { it.name }),
            )))
            // Contratto 1.27: la demo cerca negli esiti e nelle domande delle sessioni di esempio, con le regole del relay.
            CmdOp.SEARCH -> {
                val q = cmd.arg?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
                if (q.isEmpty() || q.length > 200) ko("bad query: from 1 to 200 characters") else {
                    fun fold(t: String) = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
                    val hits = s.sessions.mapNotNull { x ->
                        val text = (x.outcome?.full ?: x.question?.text ?: return@mapNotNull null).replace('\n', ' ')
                        val at = fold(text).indexOf(fold(q)).takeIf { it >= 0 } ?: return@mapNotNull null
                        val from = (at - 60).coerceAtLeast(0)
                        val snippet = text.substring(from, (from + 160).coerceAtMost(text.length))
                        SearchHit(x.name, x.state != SessionState.GONE, x.project, null, "assistant", x.outcome?.at ?: x.since, snippet, listOf(at - from, at - from + q.length))
                    }
                    ok(ContractJson.json.encodeToString(SearchPage.serializer(), SearchPage(hits.sortedByDescending { it.at ?: 0 })))
                }
            }
            // Contratto 1.29: la demo racconta l'ultimo esito di ogni sessione di esempio, dalla più recente.
            CmdOp.TIMELINE -> ok(ContractJson.json.encodeToString(TimelinePage.serializer(), TimelinePage(
                since = now() - 6 * 3600,
                sessions = s.sessions.filter { cmd.session == null || it.name == cmd.session }.mapNotNull { x ->
                    x.outcome?.let { o -> TimelineSession(x.name, x.state != SessionState.GONE, x.project, listOf(TimelineEvent(o.at, "outcome", o.short.take(160)))) }
                }.sortedByDescending { it.events.last().at },
            )))
            // Contratto 1.31: la demo non ha un PC con una chiave a cui aggiungere un dispositivo; risponde come il relay.
            CmdOp.PAIR_ADD -> ko("pair --add: no saved key, nothing to add to — use `relay pair`")
            // Contratto 1.37: i testi del relay; la demo toglie il compito approvato dalla lista.
            // Contratto 1.99: le pagine e i risultati della fixture del contratto.
            // Contratto 1.134: con l'arg una prova sola, presa dall'elenco della fixture (da fare, o «Non va» con le parole); un numero che non c'è
            // è un errore in una riga, come il relay.
            CmdOp.PROVE -> if (cmd.arg.isNullOrBlank()) ok(sampleText("prove")) else demoProva(cmd.arg)?.let { p -> ok(ContractJson.json.encodeToString(ProvaOne.serializer(), p)) }
                ?: ko(if (cmd.arg.toLongOrNull() == null) "prova: «${cmd.arg}» non è il numero di una prova" else "prova ${cmd.arg}: non esiste")
            CmdOp.DECISIONI, CmdOp.PRIMA_RACCOLTA, CmdOp.SEGUITI -> ok(sampleText(cmd.op.name.lowercase()))
            CmdOp.PRIMA_RACCOLTA_AZIONE -> ok("ok")
            // Contratto 1.106: la pagina dei risultati della fixture; «Visto» toglie il lavoro da Da guardare, la nota risponde come il relay.
            // Contratto 1.184 (app-lavori-per-aree-27-12): i file di una sessione sola, o una consegna sola dal suo id.
            CmdOp.RESULTS -> {
                val of = cmd.arg?.takeIf { it.startsWith("session=") }?.removePrefix("session=")?.substringBefore('&')
                val one = cmd.arg?.takeIf { it.startsWith("id=") }?.removePrefix("id=")
                when {
                    of != null -> ok(ContractJson.json.encodeToString(ResultsPage.serializer(), DemoWorks.results(of, now(), worksSeen)))
                    one != null -> DemoWorks.result(one, now(), worksSeen)?.let { ok(ContractJson.json.encodeToString(ResultsPage.serializer(), it)) } ?: ko("no result $one")
                    else -> ok(sampleText("results"))
                }
            }
            CmdOp.WORKS -> cmd.arg?.let { n -> ok(ContractJson.json.encodeToString(WorksPage.serializer(), DemoWorks.works(n, now(), worksSeen))) } ?: ko("no session")
            CmdOp.WORKS_ALL -> ok(ContractJson.json.encodeToString(WorksAll.serializer(), DemoWorks.worksAll(now(), worksSeen, current.value.worksAllRev)))
            // Contratto 1.136: l'anteprima di una consegna della demo; un testo per i file di testo, la prima pagina degli esempi per gli altri.
            CmdOp.THUMB -> demoThumb(cmd.arg)?.let { ok(it) } ?: ko("result ${cmd.arg} not found")
            // Contratto 1.153 (app-favicon-siti-18-11): le favicon inventate della demo; un'impronta che non c'è è l'errore del relay.
            CmdOp.FAVICON -> demoFavicons.images[cmd.arg]?.let { f -> ok(ContractJson.json.encodeToString(FaviconImage.serializer(), f)) } ?: ko("favicon ${cmd.arg} not found")
            // Contratto 1.158 (app-sottoagenti-23-11): tutti i sottoagenti di atlas-shop; le altre sessioni non ne hanno lanciati.
            CmdOp.SUBAGENTS -> if (ses == null) ko("nessuna sessione ${cmd.session}") else
                ok(ContractJson.json.encodeToString(SubagentsAnswer.serializer(), SubagentsAnswer(ses.subagents?.at?.let { demoSubagents(ses.name, it) })))
            // Contratto 1.159 (app-silenzio-assenso-23-11): la demo risponde come il relay, senza registro dietro.
            CmdOp.SILENCE -> when {
                cmd.text == "off" -> { cmd.arg?.let { silence.remove(it) }; ok("${cmd.arg}: silenzio assenso tolto, si aspetta la risposta") }
                else -> {
                    val until = now() + 3 * 86400
                    cmd.arg?.let { silence[it] = until }
                    ok("${cmd.arg}: silenzio assenso alle ${java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm").format(java.time.Instant.ofEpochSecond(until).atZone(java.time.ZoneId.systemDefault()))}: senza risposta, col controllo verde si chiude da solo").copy(silenceUntil = until)
                }
            }
            // Contratto 1.163 (app-standby-per-te-26-11): la demo risponde come il relay: il compito esce da «Per te» ed entra in «In stand by», o torna.
            // Contratto 1.174 (app-doppioni-08-12): come il relay, chiude subito un doppione senza finestra; i rifiuti col motivo in text.
            // Contratto 1.176 (app-preferiti-12-12): come il relay, idempotente; fuori dal workspace della demo rifiutato (gemello di demoTransport.ts).
            CmdOp.FAV_ADD -> {
                val path = cmd.arg.orEmpty().trimEnd('/')
                val favs = s.favorites.orEmpty()
                when {
                    !path.startsWith("/home/demo/workspaces/") -> ko("$path is outside the workspace")
                    favs.any { it.path == path } -> ok("$path already in favourites")
                    else -> {
                        val live = s.sessions.firstOrNull { it.state != SessionState.GONE && path.endsWith("/${it.project}") }
                        val kids = if (cmd.group == true) s.projects.filter { it.path.startsWith("$path/") }.map { FavoriteChild(it.path, it.name) } else null
                        current.value = s.copy(favorites = favs + Favorite(path, path.substringAfterLast('/'), group = cmd.group == true, open = live != null, session = live?.name, children = kids))
                        ok("added $path to favourites")
                    }
                }
            }
            // Contratto 1.177 (app-ospite-12-12): come il relay; il QR della demo è un invito d'ospite che nessun PC conferma.
            CmdOp.SHARE_CREATE -> {
                val name = cmd.text.orEmpty().trim()
                val folder = cmd.arg.orEmpty().trimEnd('/')
                when {
                    name.isEmpty() -> ko("share_create: manca il nome")
                    !folder.startsWith("/home/demo/workspaces/") -> ko("$folder is outside the workspace")
                    shares.containsKey(name) -> ko("c'è già un accesso di nome $name")
                    else -> {
                        val st = cmd.settings?.let { runCatching { ContractJson.json.decodeFromJsonElement(ShareSettings.serializer(), it) }.getOrNull() }
                            ?: ShareSettings()
                        shares[name] = ShareEntry(name, folder, since = now(), settings = st, inviteOpen = true)
                        val exp = now() + 600
                        ok("""{"invite": {"qr": {"v": 1, "i": "RGVtb0ludml0b0RlbW8wMQ", "c": "j0DFrbaPJWJK5bIU6nZ6bslNgp09e14a0bpvPiE4KF8=", "h": "demo", "e": $exp, "m": "guest", "g": "RGVtb0d1ZXN0RGVtbzAwMQ", "f": {"k": "demo", "p": "demo", "a": "1:1:android:1", "d": "https://demo.invalid", "t": "g-RGVtb0d1ZXN0RGVtbzAwMQ"}}, "expires_at": $exp}}""")
                    }
                }
            }
            CmdOp.SHARES -> ok(ContractJson.json.encodeToString(kotlinx.serialization.builtins.ListSerializer(ShareEntry.serializer()), shares.values.sortedBy { it.since }))
            CmdOp.SHARE_SET -> shares[cmd.text.orEmpty()]?.let { e ->
                val merged = kotlinx.serialization.json.JsonObject(e.settings.toJson() + cmd.settings.orEmpty())
                shares[e.name] = e.copy(settings = ContractJson.json.decodeFromJsonElement(ShareSettings.serializer(), merged))
                ok("impostazioni di ${e.name} aggiornate")
            } ?: ko("nessun accesso di nome ${cmd.text}")
            CmdOp.SHARE_REVOKE -> shares.remove(cmd.text.orEmpty())?.let { ok("accesso di ${it.name} tolto: la sua app non legge più niente") }
                ?: ko("nessun accesso di nome ${cmd.text}")
            CmdOp.CONVERSATIONS -> ok("[]")
            CmdOp.FAV_REMOVE -> {
                val path = cmd.arg.orEmpty().trimEnd('/')
                current.value = s.copy(favorites = s.favorites.orEmpty().filter { it.path != path })
                ok("removed $path from favourites")
            }
            CmdOp.CLOSE_DUPLICATE -> s.sessions.firstOrNull { it.name == cmd.arg }?.let { d ->
                when {
                    d.duplicateOf == null -> ko("chiudi doppione: «${d.name}» non è il doppione di un'altra sessione")
                    d.attached -> ko("chiudi doppione: «${d.name}» è aperta in una finestra al PC; chiudila da lì")
                    else -> { current.value = s.copy(sessions = s.sessions - d); ok("chiuso il doppione «${d.name}»; resta «${d.duplicateOf}»") }
                }
            } ?: ko("chiudi doppione: «${cmd.arg}» non è aperta")
            CmdOp.STANDBY -> {
                val task = cmd.arg
                val on = cmd.on
                when {
                    task == null || on == null -> ko("standby: on must be true or false")
                    current.value.commitments.orEmpty().none { it.task == task } -> ko("$task: not an open task")
                    !on && !standby.containsKey(task) -> ko("$task: not in stand by")
                    else -> {
                        if (on) standby[task] = now() else standby.remove(task)
                        val pause = if (on) CommitmentPause("Stand by", now(), "phone", "standby") else null
                        current.value = current.value.let { st -> st.copy(ts = now(), commitments = st.commitments?.map { x -> if (x.task == task) x.copy(paused = pause) else x }) }
                        ok(if (on) "$task: in stand by" else "$task: ripreso")
                    }
                }
            }
            CmdOp.RESULT_SEEN -> {
                // Un file visto cambia la risposta di `works`: cambia anche il suo `works_rev`, come fa il PC.
                if (cmd.arg != null && worksSeen.add(cmd.arg)) current.value = current.value.let { st -> st.copy(sessions = st.sessions.map { x -> if (x.worksRev == null) x else x.copy(worksRev = "demo%04d".format(worksSeen.size)) }, worksAllRev = "demo%04d".format(worksSeen.size)) }
                current.value = current.value.let { st -> st.copy(results = st.results?.items?.filterNot { it.id == cmd.arg }?.takeIf { it.isNotEmpty() }?.let { ResultsSummary(it.size, it) }) }
                ok("seen")
            }
            CmdOp.RESULT_NOTE -> ok("note sent to ${current.value.results?.items?.firstOrNull { it.id == cmd.arg }?.session ?: "the session"}")
            // Contratto 1.103 (app-play-aggiornamento-18-11): la demo dichiara `conti` e l'app lo chiede all'avvio; senza risposta
            // compariva «CONTI: not in this demo yet». I conti e la bozza della fixture del relay.
            CmdOp.CONTI -> ok(sampleText("conti"))
            CmdOp.CONTI_AZIONE -> sampleResult("conti_azione", cmd.arg).let { r -> CmdResult(cmd.id, r.first, r.second, now()) }
            CmdOp.FEEDBACK_CONSENT, CmdOp.FEEDBACK_SEND, CmdOp.FEEDBACK_TEXT, CmdOp.FEEDBACK_APP -> ko("${cmd.op}: not in this demo yet")
            CmdOp.SEGUITI_AZIONE -> when (cmd.action) {
                "allinea" -> ok("allinea-${cmd.product}-${cmd.key}")
                "ok" -> ok("${cmd.key}: marked aligned with this version")
                "remind_remove" -> ok("reminder removed")
                else -> ko("seguiti_azione: bad action ${cmd.action}")
            }
            CmdOp.PROVA -> ok(if (cmd.result == "ko") "prova ${cmd.arg}: segnalata alla master" else "prove ok: ${cmd.arg?.split(',')?.size ?: 0}")
            CmdOp.DECISIONE -> if (cmd.action == "drop" && cmd.reason.isNullOrBlank()) ko("drop: reason required") else ok(if (cmd.action == "drop") "lasciato perdere" else "non ora: torna tra ${cmd.hours ?: 24} ore")
            CmdOp.APPROVE -> {
                val a = s.approvals.firstOrNull { it.task == cmd.arg }
                val opts = a?.options.orEmpty()
                when {
                    a == null && cmd.arg == DEMO_URGENT && !urgentDone -> { urgentDone = true; ok("approved $DEMO_URGENT") }
                    a == null -> ko("${cmd.arg}: no task waiting for an ok")
                    // Contratto 1.81: una scelta fra le opzioni, con i rifiuti del relay.
                    cmd.choice != null && opts.isEmpty() -> ko("${cmd.arg}: no options to choose from")
                    cmd.choice == null && opts.isNotEmpty() -> ko("${cmd.arg}: choose one of ${opts.joinToString(", ")}")
                    cmd.choice != null && cmd.choice !in opts -> ko("${cmd.arg}: choice ${cmd.choice} not among ${opts.joinToString(", ")}")
                    else -> {
                        current.value = current.value.let { st -> st.copy(approvals = st.approvals.filter { it.task != cmd.arg }) }
                        ok(if (cmd.choice != null) "approved ${cmd.arg} (${cmd.choice})" else "approved ${cmd.arg}")
                    }
                }
            }
            // Contratto 1.129: chiusa come superata; ok anche se il compito non aspettava più (closed false).
            CmdOp.APPROVAL_CLOSE -> if (cmd.arg.isNullOrBlank()) ko("no task") else {
                val urgent = cmd.arg == DEMO_URGENT && !urgentDone
                if (urgent) urgentDone = true
                val was = urgent || s.approvals.any { it.task == cmd.arg }
                current.value = current.value.let { st -> st.copy(approvals = st.approvals.filter { it.task != cmd.arg }) }
                ok("""{"task": "${cmd.arg}", "closed": $was, "state": "${if (was) "superseded" else "unknown"}"}""")
            }
            // Contratto 1.137: «Nessuna, rifare» vuole il motivo; le proposte sono scartate e il compito torna al lavoro; ok anche se
            // non aspettava più (closed false).
            CmdOp.APPROVAL_REDO -> when {
                cmd.arg.isNullOrBlank() -> ko("no task")
                cmd.text.isNullOrBlank() -> ko("${cmd.arg}: «none, redo» needs the reason")
                else -> {
                    val was = s.approvals.any { it.task == cmd.arg }
                    current.value = current.value.let { st -> st.copy(approvals = st.approvals.filter { it.task != cmd.arg }) }
                    ok(
                        if (was) """{"task": "${cmd.arg}", "closed": true, "state": "running", "text": "${cmd.arg}: proposals discarded, the task is back to running"}"""
                        else """{"task": "${cmd.arg}", "closed": false, "state": "unknown", "text": "${cmd.arg}: it no longer waited for an ok, the card closes"}""",
                    )
                }
            }
            // Contratto 1.130: le attese della fixture; `attesa` con l'id della fixture ha il pezzo di trascrizione, le altre sono chiuse.
            CmdOp.ATTESE -> ok(waitsNow())
            // Contratto 1.137: con `archive` la voce dell'archivio (anche di un giro vecchio); un id che la fixture non ha è un rifiuto.
            CmdOp.ATTESA -> if (cmd.arg == "w00000000f6" && !urgentDone) ok(ContractJson.json.encodeToString(WaitItem.serializer(), demoUrgent())) else attesaSample(cmd.arg, cmd.archive == true).let { r -> CmdResult(cmd.id, r.first, if (r.first) waitNow(r.second) else r.second, now()) }
            // Contratto 1.132: l'elenco dei Monitoraggi della fixture; con un id la sua scheda, un id che non c'è più è un errore.
            CmdOp.MONITORS -> if (cmd.arg == null) ok(ContractJson.json.encodeToString(MonitorsPage.serializer(), demoMonitors())) else demoMonitors().items.firstOrNull { it.id == cmd.arg }?.let { c -> ok(cardJson(c)) }
                ?: sampleResult("monitors", cmd.arg).let { r -> CmdResult(cmd.id, r.first, r.second, now()) }
            // Contratto 1.133: gira se il monitoraggio si aggiorna e non è troppo presto; uno già in corso risponde ok con la stessa scheda.
            CmdOp.MONITOR_REFRESH -> demoMonitors().items.firstOrNull { it.id == cmd.arg }.let { c ->
                val r = c?.refresh
                when {
                    c == null -> ko("monitor not found")
                    !c.refreshable -> ko("this monitor has no refresh command")
                    r?.state == "running" -> ok(cardJson(c))
                    r?.retryAt != null && r.retryAt!! > now() -> ko("too early: retry in ${r.retryAt!! - now()} s")
                    else -> { refreshed.remove(c.id); refreshing[c.id] = now(); ok(cardJson(demoMonitor(c))) }
                }
            }
            CmdOp.DECISION -> if (cmd.text.isNullOrBlank()) ko("empty decision") else ok("decision sent to the master")
            // Contratto 1.44: la demo legge la fixture inventata del rapporto della notte.
            CmdOp.NIGHT -> runCatching { load("night-report-sample") }.map { ok(it) }.getOrElse { ko("no night report yet") }
            // Contratto 1.74: la demo ha una notte sola, quella della fixture.
            CmdOp.NIGHTS -> runCatching { ContractJson.decodeNightReport(load("night-report-sample")) }
                .map { r -> ok(ContractJson.json.encodeToString(NightList.serializer(), NightList(listOf(NightIndex(r.date, r.title, r.generatedAt, r.v))))) }
                .getOrElse { ok("""{"nights": []}""") }
            // Contratto 1.73: la pagina Studio sta nella PWA Studio, non in questa app.
            CmdOp.STUDIO -> ko("unknown op studio")
            // Contratto 1.77: i giorni prima, dai lavori della demo (app-lavori-insieme-28-12: ci porta «Ieri»).
            CmdOp.DONE -> ok(ContractJson.json.encodeToString(DonePage.serializer(), DemoWorks.done(now(), worksSeen, cmd.arg)))
            // Contratto 1.80: la demo non ha voci da chiudere.
            CmdOp.ATTENTION_DONE -> ko("${cmd.kind} ${cmd.arg}: nothing to close")
            // Contratto 1.145: da 1 a 20, intero in testo; la risposta buona porta il numero.
            CmdOp.MAX_SESSIONS_SET -> cmd.arg?.toIntOrNull()?.takeIf { it in 1..20 }?.let { ok("{\"max_sessions\": $it}") } ?: ko("max_sessions out of range 1-20")
            // Contratto 1.97 (app-play-aggiornamento-18-11): aprire o spostare una sezione salva l'ordine; la demo lo rifiutava e ogni
            // tocco su una sezione mostrava «the demo does not save the order». Lo tiene in memoria, come il relay nello stato.
            CmdOp.HOME_ORDER -> runCatching { cmd.arg?.takeIf { a -> a.isNotBlank() }?.let { a -> ContractJson.json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(String.serializer()), a) }.orEmpty() }
                .getOrNull()?.let { o -> current.value = current.value.copy(homeOrder = o.takeIf { x -> x.isNotEmpty() }); ok("home order saved") }
                ?: ko("home_order: not an array of strings")
            // Contratto 1.84 (B4): la demo non chiude: l'anteprima dice cosa salverebbe, la chiusura non c'è.
            CmdOp.CLOSE_PREVIEW -> ok("""{"sessions": []}""")
            CmdOp.CLOSE -> ko("the demo does not close sessions")
            CmdOp.SYS_KILL -> ko("the demo does not close processes")
            CmdOp.SYS_UNIT_STOP -> ko("the demo does not stop services")
            CmdOp.PLUGINS -> ok("""{"checked_at": null, "accounts": []}""")
            CmdOp.PLUGIN_CHECK, CmdOp.PLUGIN_UPDATE, CmdOp.PLUGIN_UPDATE_ALL -> ko("the demo does not update plugins")
            CmdOp.KPI -> ko("the demo has no KPI numbers")
            // app-note-31-12: lo stato della demo non ha `notes`, quindi qui le note non chiedono e non mandano niente.
            CmdOp.NOTES, CmdOp.NOTE_PUT, CmdOp.NOTE_DELETE -> ko("notes: not in the demo")
            // Contratto 1.173 (app-root-approva-07-12), come demoTransport.ts: la firma della demo è finta e si accetta; il comando «gira»
            // [rootRunMs] e finisce con uscita 0. La registrazione dà la sua finestra, prende la chiave e alla seconda lettura è confermata,
            // come se sullo Yoga avessero scritto «si».
            CmdOp.ROOT_APPROVA, CmdOp.ROOT_RIFIUTA -> {
                val r = s.root.orEmpty().firstOrNull { it.id == cmd.arg }
                when {
                    r == null -> ko("approva-root: richiesta sconosciuta").copy(codice = "sconosciuta")
                    r.stato != "in_attesa" -> ko("approva-root: già firmata, annullata o rifiutata").copy(codice = "gia_usata")
                    r.scade <= now() -> ko("approva-root: la richiesta è scaduta").copy(codice = "scaduta")
                    cmd.op == CmdOp.ROOT_RIFIUTA -> { putRoot(r.copy(stato = "rifiutata")); ok("rifiutata: ${r.sessione} (${r.id.take(8)})") }
                    else -> {
                        val t0 = now()
                        putRoot(r.copy(stato = "in_esecuzione", firmata = t0, iniziata = t0))
                        bg.launch {
                            kotlinx.coroutines.delay(rootRunMs)
                            current.value.root?.firstOrNull { it.id == r.id }?.takeIf { it.stato == "in_esecuzione" }?.let { x ->
                                putRoot(x.copy(stato = "finita", exit = 0, durataS = maxOf(1L, rootRunMs / 1000), troncato = false,
                                    coda = "Lettura elenco dei pacchetti...\nI seguenti pacchetti NUOVI saranno installati:\n  fonts-noto-color-emoji\nConfigurazione di fonts-noto-color-emoji (2.047-0ubuntu1) ...\nElaborazione dei trigger per fontconfig (2.15.0-2ubuntu1) ...\n"))
                            }
                        }
                        ok("approvata: ${r.sessione} (${r.id.take(8)}), in esecuzione")
                    }
                }
            }
            CmdOp.ROOT_REG_INFO -> ok("fatto").copy(risposta = kotlinx.serialization.json.buildJsonObject {
                put("reg_id", kotlinx.serialization.json.JsonPrimitive("abababababababababababababababab"))
                put("nonce", kotlinx.serialization.json.JsonPrimitive("ZGVtby1ub25jZS0zMi1ieXRlLWRlbGxhLWRlbW8tb2s"))
                put("rp_id", kotlinx.serialization.json.JsonPrimitive("supervisor.francescosorrentino.com"))
                put("scade", kotlinx.serialization.json.JsonPrimitive(now() + 600))
            })
            CmdOp.ROOT_REGISTRA -> if (cmd.spki == null) ko("approva-root: chiave mancante").copy(codice = "registrazione_chiusa")
                else ok("fatto").copy(risposta = kotlinx.serialization.json.buildJsonObject { put("stato", kotlinx.serialization.json.JsonPrimitive("da_confermare")) })
            CmdOp.ROOT_REG_STATO -> { regReads += 1; ok("fatto").copy(risposta = kotlinx.serialization.json.buildJsonObject { put("stato", kotlinx.serialization.json.JsonPrimitive(if (regReads >= 2) "confermata" else "da_confermare")) }) }
            // Contratto 1.84: accept manda il prompt alla master; later e never tolgono la voce. 1.88: choose con una delle
            // opzioni la toglie (fuori dalle opzioni rifiutato, la voce resta); discuss la lascia.
            CmdOp.SUGGESTION -> s.suggestions.orEmpty().firstOrNull { it.id == cmd.arg }?.let { sg ->
                when {
                    cmd.action == "discuss" -> ok("sent to master to talk it over")
                    cmd.action == "choose" && cmd.choice !in sg.options.orEmpty() -> ko("suggestion: «${cmd.choice}» is not one of its options")
                    else -> {
                        current.value = s.copy(suggestions = s.suggestions.orEmpty() - sg)
                        ok(when (cmd.action) { "accept" -> "sent to master"; "choose" -> "sent to master with the choice"; "later" -> "hidden until the next round"; else -> "never again" })
                    }
                }
            } ?: ko("unknown suggestion ${cmd.arg}")
            // Contratto 1.83: la domanda del server MCP, controllata come il relay; risposta, esce dallo stato.
            CmdOp.ELICIT -> {
                val e = s.elicitations.firstOrNull { it.id == cmd.arg && it.expiresAt > now() }
                val values = cmd.content.orEmpty().mapValues { (_, v) -> (v as? kotlinx.serialization.json.JsonPrimitive)?.content }
                val bad = e?.fields.orEmpty().firstOrNull { f -> it.pixelbox.cmwatch.rules.Elicit.problem(f, values[f.key]) != null }
                when {
                    e == null -> ko("${cmd.arg}: no question waiting")
                    e.mode == "url" && cmd.action == "accept" -> ko("${e.id}: ${e.server} asks to open a link, answer in the terminal")
                    cmd.action == "accept" && bad != null -> ko("${e.id}: ${bad.key} is not valid")
                    else -> {
                        current.value = s.copy(elicitations = s.elicitations - e)
                        ok("${mapOf("accept" to "answered", "decline" to "declined").getOrElse(cmd.action ?: "") { "cancelled" }} ${e.server} (${e.id})")
                    }
                }
            }
            // Contratti 1.46 e 1.47: la demo ha un'agenda inventata, un gruppo per ognuno di chi deve muoversi, e la cambia
            // con `agenda_set` come il relay (key nuova a ogni modifica, «agenda row changed» con una key vecchia).
            CmdOp.AGENDA -> ok(ContractJson.json.encodeToString(AgendaPage.serializer(), AgendaPage(demoAgenda, owner = "franz")))
            // Contratto 1.72: le modifiche della cartella. La sessione con `changes` nello stato (storefront nella demo) ha quelle
            // della fixture del contratto, le altre sono pulite; `file=` dà quel file solo, coi suoi conteggi.
            CmdOp.CHANGES -> if (ses == null) ko("no session ${cmd.session}") else {
                val all = if (ses.changes != null) ContractJson.decodeChanges(load("changes-sample")).copy(at = now())
                    else ChangesView("git", "/home/demo/workspaces/${ses.project}", "f00ba47", at = now())
                val file = cmd.arg?.takeIf { it.startsWith("file=") }?.removePrefix("file=")
                val v = if (file == null) all else all.files.filter { it.path == file }.let { fs ->
                    all.copy(files = fs, totals = ChangesTotals(fs.size, fs.sumOf { it.added }, fs.sumOf { it.removed }), cut = false)
                }
                ok(ContractJson.json.encodeToString(ChangesView.serializer(), v))
            }
            // Contratto 1.72: la demo dell'app non ha la trascrizione (1.22), quindi nessun passaggio da dare intero.
            CmdOp.DIFF -> ko("no entry ${cmd.arg} in the transcript")
            // Contratto 1.64: la cartella si crea al secondo tocco, con `confirm`; nella demo nasce solo il risultato.
            // Contratto 1.69: i testi del relay; nella demo la modalità cambia subito nello stato.
            CmdOp.PERMISSION_MODE -> when {
                ses == null || ses.state == SessionState.GONE -> ko("no session ${cmd.session}")
                cmd.arg !in setOf("default", "acceptEdits", "plan", "auto", "bypassPermissions") -> ko("unknown permission mode: ${cmd.arg}")
                cmd.arg == "bypassPermissions" && !ses.permissionBypass -> ko("${ses.name}: bypassPermissions is not in this session's Shift+Tab cycle, left on ${ses.permissionMode ?: "default"}")
                else -> { replace(ses.copy(permissionMode = cmd.arg)); ok("${ses.name}: permissions now ${cmd.arg}") }
            }
            CmdOp.PROJECT_NEW -> {
                val name = cmd.text.orEmpty()
                val path = cmd.arg.orEmpty().trimEnd('/') + "/" + name
                when {
                    !NewProject.validName(name) -> ko("bad project name: $name (letters, digits, . _ -, at most 64)")
                    cmd.confirm != true -> ko("confirm: create $path")
                    else -> CmdResult(cmd.id, true, "created $path and launched it (personal)", now(), session = name)
                }
            }
            // Contratto 1.58: le tre strade dopo una quota finita, con i testi del relay.
            CmdOp.QUOTA_ROUTE -> {
                val name = cmd.session.orEmpty()
                val arg = cmd.arg.orEmpty()
                when {
                    current.value.sessions.none { it.name == name } -> ko("$name is not running")
                    arg == "other_account" -> CmdResult(cmd.id, true, "$name-2 continues on work from the handoff", now(), session = "$name-2")
                    arg == "at_reset" -> ok("$name resumes by itself at 18:00, when the quota resets")
                    arg.startsWith("pass:") -> arg.removePrefix("pass:").let { to ->
                        if (current.value.sessions.none { it.name == to }) ko("$to is not running") else ok("passed to $to with the handoff")
                    }
                    else -> ko("quota_route $arg: expected other_account, at_reset or pass:<session>")
                }
            }
            CmdOp.AGENDA_SET -> {
                val i = demoAgenda.indexOfFirst { it.key == cmd.arg }
                if (i < 0) ko("agenda row changed") else {
                    val r = demoAgenda[i]
                    val nu = when (cmd.action) {
                        "done" -> r.copy(state = "fatto")
                        "snooze" -> cmd.until?.takeIf { runCatching { java.time.LocalDate.parse(it) }.isSuccess }?.let { r.copy(state = "sospeso", until = it) }
                        "remove" -> r.copy(state = "scartato")
                        "pass" -> cmd.blocks?.takeIf { it == "claude" || it == "franz" }?.let { r.copy(blocks = it) }
                        else -> null
                    }
                    when {
                        nu == null && cmd.action !in setOf("done", "snooze", "remove", "pass") -> ko("bad agenda action: ${cmd.action}")
                        nu == null && cmd.action == "snooze" -> ko("bad until date: ${cmd.until}")
                        nu == null -> ko("bad blocks: ${cmd.blocks}")
                        else -> {
                            val k = nu.copy(key = "d" + (++demoAgendaSeq))
                            demoAgenda = demoAgenda.toMutableList().also { it[i] = k }
                            ok(ContractJson.json.encodeToString(AgendaSetResult.serializer(), AgendaSetResult(k)))
                        }
                    }
                }
            }
            // Contratto 1.39: la demo toglie il dispositivo dalla lista, come il relay.
            CmdOp.UNPAIR -> s.devices?.firstOrNull { it.uid == cmd.arg }?.let { d ->
                current.value = current.value.let { st -> st.copy(devices = st.devices?.filter { it.uid != d.uid }) }
                ok("removed ${d.name}")
            } ?: ko("unknown device ${cmd.arg}")
            // Contratto 1.21: i testi del relay; la demo ferma davvero il turno, così lo Stop si vede.
            CmdOp.INTERRUPT -> when {
                ses == null || ses.state == SessionState.GONE -> ko("${cmd.session} is not running")
                ses.state != SessionState.BUSY && ses.state != SessionState.AWAITING -> ko("${ses.name}: nothing to stop")
                else -> {
                    current.value = current.value.let { st -> st.copy(sessions = st.sessions.map { if (it.name == ses.name) it.copy(state = SessionState.IDLE, turnStarted = null) else it }) }
                    ok("${ses.name}: stopped")
                }
            }
        }
        results[cmd.id] = r
        return r
    }

    private fun replace(ses: Session) {
        val s = current.value
        current.value = s.copy(ts = now(), sessions = Order.sessions(s.sessions.map { if (it.id == ses.id) ses else it }))
    }

    override suspend fun pair(code: String, deviceName: String): PairingInfo {
        if (!code.matches(Regex("\\d{6}"))) throw TransportException.Network("bad code")
        return PairingInfo(uid = "fake-$deviceName", host = current.value.host)
    }
}

private const val DEMO_WINDOW_LEFT_S = 2L * 3600
/** Contratto 1.133 nella demo: quanto gira «Aggiorna adesso» e quanto resta spento dopo. */
private const val DEMO_REFRESH_S = 4L
private const val DEMO_RETRY_S = 20L

/** app-tasti-riscontro-20-11: il comando appeso della demo (Interrompi su una sessione al lavoro), preso dal PC finto dopo 8 s e con l'esito dopo 30 s (oltre i 20 s di attesa). */
internal const val HANG_TAKEN_S = 8L
internal const val HANG_RESULT_S = 30L
