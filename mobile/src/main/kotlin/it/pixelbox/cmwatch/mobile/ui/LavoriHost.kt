package it.pixelbox.cmwatch.mobile.ui

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.ResultItem
import it.pixelbox.cmwatch.contract.ResultsPage
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.WorksAll
import it.pixelbox.cmwatch.contract.WorksPage
import it.pixelbox.cmwatch.data.Repo
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.ContextActions
import it.pixelbox.cmwatch.rules.Guardare
import it.pixelbox.cmwatch.rules.PatientRead
import it.pixelbox.cmwatch.rules.Thumbs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * I lavori delle sessioni sul telefono (app-lavori-per-aree-27-12), gemello di web/src/lib/worksStore.svelte.ts: le risposte dell'op `works`,
 * una per sessione. All'apertura si vede subito l'ultima salvata, poi quella nuova; si rilegge solo a vista aperta e con `works_rev`
 * cambiato, mai a ogni stato. Insieme i file di una sessione (`results` con `session=`, contratto 1.184), a pagine.
 * MainActivity ci mette le letture e le azioni; senza ([on] falso, un relay di prima) la sessione e la lista restano com'erano.
 */
class LavoriHost(private val scope: CoroutineScope, private val prefs: SharedPreferences? = null) {
    var on by mutableStateOf(false)
    private var keep = false
    private var source: String? = null

    /** Il PC ha l'op `works_all` (contratto 1.188): la pagina «Lavori» della home è la vista d'insieme (app-lavori-insieme-28-12). */
    var allOn by mutableStateOf(false)
    /** Le due pagine dentro «Lavori»: i giorni prima, e i lavori di una sessione che lo stato non elenca più. */
    sealed interface Sub {
        data object Days : Sub
        /** [name] come nello stato, [session] come nel registro. */
        data class Session(val name: String, val session: String) : Sub
    }
    var sub by mutableStateOf<Sub?>(null)

    var readAll: suspend () -> String? = { null }
    var readWorks: suspend (session: String) -> String? = { null }
    var readFiles: suspend (arg: String) -> String? = { null }
    var readThumb: suspend (id: String) -> String? = { null }
    /** Dove porta un tocco: un file, tutti i file di una sessione, un momento della sua chat, la sessione. */
    sealed interface Go {
        data class File(val item: ResultItem) : Go
        data class All(val session: String) : Go
        data class Chat(val session: String, val at: Long) : Go
        data class Session(val name: String) : Go
    }
    var go: (Go) -> Unit = {}
    /** Un avviso breve, dal suo testo in strings.xml. */
    var say: (Int) -> Unit = {}

    /** Le letture dal PC, con le op `works` e `results` (contratto 1.184) e `thumb` (1.136). */
    fun read(repo: Repo) {
        suspend fun ask(op: CmdOp, arg: String?): String? = PatientRead.result(
            send = { repo.command(op, null, arg) }, results = repo.resultsById, forget = { i -> repo.forget(i) }, giveUpOnRefusal = true,
        )?.takeIf { r -> r.ok }?.text
        readAll = { ask(CmdOp.WORKS_ALL, null) }
        readWorks = { ask(CmdOp.WORKS, it) }
        readFiles = { ask(CmdOp.RESULTS, it) }
        readThumb = { ask(CmdOp.THUMB, it) }
    }
    /** A ogni stato: da quale PC, e se quel PC ha l'op. */
    fun sync(demo: Boolean, who: String?, ops: List<String>?) {
        source(demo, who)
        val now = ops?.contains("works") == true
        if (on != now) on = now
        val all = ops?.contains("works_all") == true
        if (allOn != all) allOn = all
    }

    private val pages = mutableStateMapOf<String, WorksPage>()
    private val failed = mutableStateMapOf<String, Boolean>()
    private val files = mutableStateMapOf<String, ResultsPage>()
    private val filesFailed = mutableStateMapOf<String, Boolean>()
    private val have = HashMap<String, String>()
    private val wanted = HashMap<String, String>()
    private val flying = HashSet<String>()
    private val saved = HashMap<String, WorksPage?>()

    /** La sessione da aprire su «Lavori» appena è a schermo; vale due secondi, la pagina può nascere due volte durante il passaggio. */
    var asked by mutableStateOf<String?>(null)
        private set
    /** L'area toccata nella scheda della lista, per sessione. */
    val area = mutableStateMapOf<String, String?>()

    fun page(session: String): WorksPage? = pages[session] ?: if (!keep) null else saved.getOrPut(session) {
        prefs?.getString(session, null)?.let { runCatching { ContractJson.decodeWorks(it) }.getOrNull() }
    }
    fun failed(session: String): Boolean = failed[session] == true && page(session) == null

    /** Legge `works` se quella che c'è è di un'altra [rev]. Una lettura per sessione alla volta, nello scope dell'app: chi la chiede può chiudersi. */
    fun load(session: String, rev: String?) = read(session, rev, { readWorks(session) }, ContractJson::decodeWorks) { pages[session] = it }
    private fun <T> read(key: String, rev: String?, ask: suspend () -> String?, decode: (String) -> T, put: (T) -> Unit) {
        val want = rev.orEmpty()
        wanted[key] = want
        if (have[key] == want || !flying.add(key)) return
        scope.launch {
            var ok = false
            try {
                val text = withTimeoutOrNull(WAIT_MS) { ask() }
                val p = text?.let { runCatching { decode(it) }.getOrNull() }
                if (p == null) { failed[key] = true; return@launch }
                ok = true
                have[key] = want
                failed.remove(key)
                put(p)
                if (keep) prefs?.let { x -> x.edit().apply { if (x.all.size >= KEEP && !x.contains(key)) clear() }.putString(key, text).apply() }
            } finally { flying.remove(key) }
            // Cambiata mentre si leggeva: si legge ancora.
            wanted[key]?.takeIf { ok && it != want }?.let { read(key, it, ask, decode, put) }
        }
    }
    fun retry(session: String, rev: String?) { failed.remove(session); load(session, rev) }

    private var allPage by mutableStateOf<WorksAll?>(null)
    private var allSaved: Result<WorksAll?>? = null
    /** I lavori di tutte le sessioni insieme, con la stessa regola: subito l'ultima risposta salvata, poi una lettura per ogni `works_all_rev`. */
    fun all(): WorksAll? = allPage ?: if (!keep) null else (allSaved ?: Result.success(prefs?.getString(ALL, null)?.let { runCatching { ContractJson.decodeWorksAll(it) }.getOrNull() }).also { allSaved = it }).getOrNull()
    fun allFailed(): Boolean = failed[ALL] == true && all() == null
    fun loadAll(rev: String?) = read(ALL, rev, { readAll() }, ContractJson::decodeWorksAll) { allPage = it }

    fun files(session: String): ResultsPage? = files[session]
    fun filesFailed(session: String): Boolean = filesFailed[session] == true && files[session] == null
    fun loadFiles(session: String) = readPage(session, "session=$session") { p ->
        // Le pagine più vecchie già chieste restano in fondo.
        val old = files[session]?.takeIf { p.more && it.groups.size > p.groups.size } ?: return@readPage p
        p.copy(groups = joined(p, old), next = old.next, more = old.more)
    }
    fun moreFiles(session: String) {
        val next = files[session]?.takeIf { it.more }?.next ?: return
        readPage(session, "session=$session&before=$next") { q -> files[session]?.let { p -> q.copy(groups = joined(p, q)) } ?: q }
    }
    private fun joined(a: ResultsPage, b: ResultsPage) = a.groups + b.groups.filter { g -> a.groups.none { x -> x.title == g.title && x.session == g.session } }
    private fun readPage(session: String, arg: String, put: (ResultsPage) -> ResultsPage) {
        if (!flying.add("files:$session")) return
        scope.launch {
            try {
                val p = withTimeoutOrNull(WAIT_MS) { readFiles(arg) }?.let { runCatching { ContractJson.decodeResults(it) }.getOrNull() }
                if (p == null) filesFailed[session] = true else { filesFailed.remove(session); files[session] = put(p) }
            } finally { flying.remove("files:$session") }
        }
    }

    private val thumbs = mutableStateMapOf<String, Thumbs.Shown>()

    /**
     * La miniatura di un file dentro un lavoro (app-lavori-immagini-27-12): dall'op `thumb`, al massimo 30 KB, mai dal file intero. La chiede la
     * casella quando nasce, cioè a lavoro aperto, e resta finché vive l'app. Chi non ne ha ancora una si richiede alla prossima apertura.
     */
    fun thumb(id: String): Thumbs.Shown = thumbs[id] ?: Thumbs.Shown.Icon
    fun loadThumb(id: String) {
        if (id in thumbs || !flying.add("thumb:$id")) return
        scope.launch { try { readImage(id) } finally { flying.remove("thumb:$id") } }
    }
    private suspend fun readImage(id: String): Boolean {
        val p = withTimeoutOrNull(WAIT_MS) { readThumb(id) }?.let { Thumbs.read(true, it) }
        val x = Thumbs.shown(p) as? Thumbs.Shown.Image ?: return false
        thumbs[id] = x
        return true
    }

    /** Il primo di [ids] che ha un'immagine arrivata; null = nessuno, per ora. */
    fun firstShown(ids: List<String>): String? = ids.firstOrNull { it in thumbs }
    /** La copertina di un'area (app-lavori-aspetto-27-12): un file dopo l'altro, fino al primo che ha un'immagine. */
    fun loadFirst(ids: List<String>) {
        if (ids.isEmpty() || firstShown(ids) != null || !flying.add("first:$ids")) return
        scope.launch {
            try { for (id in ids) if (id in thumbs || readImage(id)) break } finally { flying.remove("first:$ids") }
        }
    }

    private val refused = HashSet<String>()
    /**
     * La stessa immagine in grande, per le due copertine: `thumb` con `<id>:cover` (contratto 1.187), al massimo 1080 px. Un PC che non la
     * conosce rifiuta, e resta la piccola: non si richiede.
     */
    fun cover(id: String): Thumbs.Shown.Image? = thumbs["$id:cover"] as? Thumbs.Shown.Image
    fun loadCover(id: String) {
        val k = "$id:cover"
        if (k in thumbs || k in refused || !flying.add("thumb:$k")) return
        scope.launch { try { if (!readImage(k)) refused += k } finally { flying.remove("thumb:$k") } }
    }

    /** La demo e il PC vero, o due PC, non si mescolano: al passaggio si riparte da capo. La demo non salva niente. */
    fun source(demo: Boolean, who: String?) {
        val next = if (demo) "demo" else who.orEmpty()
        if (source == next) return
        // Un altro PC mentre l'app è aperta: anche i lavori salvati erano del primo.
        if (source != null && source != "demo" && !demo) prefs?.edit()?.clear()?.apply()
        source = next
        keep = !demo
        pages.clear(); failed.clear(); files.clear(); filesFailed.clear(); thumbs.clear(); refused.clear(); have.clear(); wanted.clear(); saved.clear(); area.clear()
        allPage = null; allSaved = null; sub = null
    }

    /** Il file di un lavoro può essere più vecchio di ogni pagina letta: allora si chiede lui solo. */
    fun file(session: String, id: String) {
        files[session]?.groups?.flatMap { it.items }?.firstOrNull { it.id == id }?.let { go(Go.File(it)); return }
        scope.launch {
            val r = withTimeoutOrNull(WAIT_MS) { readFiles("id=$id") }?.let { runCatching { ContractJson.decodeResults(it) }.getOrNull() }?.groups?.firstOrNull()?.items?.firstOrNull()
            if (r != null) go(Go.File(r)) else say(R.string.file_failed)
        }
    }

    /** Un'area toccata nella lista, o il nome di una sessione nella pagina Lavori: la sessione si apre su «Lavori». */
    fun open(session: String, area: String?) {
        this.area[session] = area
        asked = session
        go(Go.Session(session))
        scope.launch { delay(2_000); if (asked == session) asked = null }
    }

    /** Il nome di una sessione nella pagina Lavori: apre i suoi lavori; non per la master, che non ha questa vista. */
    fun openIfWork(name: String, st: State): Boolean {
        if (!on || name == ContextActions.MASTER || st.sessions.any { it.name == name && it.master == true }) return false
        open(name, null)
        return true
    }

    companion object {
        /** Quante sessioni restano salvate. */
        const val KEEP = 16
        private const val WAIT_MS = 60_000L
        /** La chiave della risposta d'insieme, accanto a quelle delle sessioni: nessuna sessione si chiama così. */
        private const val ALL = "*"
        const val PREFS = "works"
    }
}

/** «Risultati»: di tutte le sessioni come prima, o di una sola con le sue consegne, anche quelle fuori dalla pagina comune. */
@Composable
fun WatchPage(host: LavoriHost, state: State?, page: ResultsPage?, failed: Boolean, session: String?, a: GuardareActions, onBack: () -> Unit) {
    if (session == null || !host.on) return GuardareScreen(page, failed, session, a, onBack = onBack)
    LaunchedEffect(session, state?.sessions?.firstOrNull { it.name == session }?.worksRev) { host.loadFiles(session) }
    val own = host.files(session)
    GuardareScreen(
        own?.let { p -> p.copy(groups = Guardare.withUnseen(p.groups, state?.results?.items)) }, host.filesFailed(session), session, a,
        onMore = if (own?.more == true && own.next != null) ({ host.moreFiles(session) }) else null, onBack = onBack,
    )
}

/** Null nelle immagini di prova e nelle schermate che non lo mettono: tutto com'era. */
val LocalLavori = staticCompositionLocalOf<LavoriHost?> { null }
