package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.TranscriptEntry
import it.pixelbox.cmwatch.contract.TranscriptPage

/**
 * La chat della scheda sessione con la conversazione vera (contratto 1.22, design 30/09): le voci di `transcript` più i
 * messaggi mandati dal telefono, che prendono il posto della loro voce e portano il loro stato. Un messaggio non ancora
 * nella trascrizione si mette al suo orario.
 */
object ChatFeed {
    /** La voce della trascrizione di un elemento, per aprire la chat dove Cerca l'ha trovata (app-cerca-pagina-03-11). */
    fun entryOf(i: Item): String? = when (i) {
        is Item.Mine -> i.entry?.id
        is Item.User -> i.entry.id
        is Item.Claude -> i.entry.id
        is Item.Tool -> i.entry.id
        is Item.Steps -> i.entries.firstOrNull()?.id
        is Item.Separator -> i.entry.id
    }

    sealed interface Item {
        /** Un messaggio mandato dal telefono; `entry` = la sua voce nella trascrizione, null finché non c'è. */
        data class Mine(val sent: Sent, val status: ChatRules.Status, val entry: TranscriptEntry?) : Item
        data class User(val entry: TranscriptEntry) : Item
        data class Claude(val entry: TranscriptEntry) : Item
        data class Tool(val entry: TranscriptEntry) : Item
        /** Due o più passaggi di fila fra due messaggi (Franz, 01/10 15:59): una card chiusa che si apre al tocco. */
        data class Steps(val entries: List<TranscriptEntry>) : Item {
            /** Quanti passaggi per strumento, dal più usato: «7 Bash · 2 Read»; gli MCP col nome corto. */
            val counts: List<Pair<String, Int>>
                get() = entries.groupingBy { it.tool?.let(ToolText::short) ?: "?" }.eachCount().entries
                    .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).map { it.key to it.value }
        }

        /**
         * Contratto 1.126 (app-barra-conversazioni-05-11): fra due conversazioni della sessione (/clear, avvio, ripresa, riavvio)
         * la barra con motivo e ora e la riga di cosa ricorda; `light` per la compattazione dentro una conversazione. `reason` e
         * `memory` sconosciuti sono null: l'app mostra allora il `text` del relay.
         */
        data class Separator(val entry: TranscriptEntry) : Item {
            val light: Boolean get() = entry.reason == "compact"
            val reason: String? get() = entry.reason?.takeIf { it in REASONS }
            val memory: String? get() = entry.memory?.takeIf { it in MEMORIES }
        }
    }

    val REASONS = setOf("clear", "startup", "resume", "restart", "compact")
    val MEMORIES = setOf("none", "handoff", "all", "summary")

    /** I passaggi consecutivi diventano un gruppo; uno solo resta una riga. */
    fun group(items: List<Item>): List<Item> {
        val out = mutableListOf<Item>()
        var run = mutableListOf<TranscriptEntry>()
        fun flush() {
            when (run.size) {
                0 -> Unit
                1 -> out += Item.Tool(run.single())
                else -> out += Item.Steps(run.toList())
            }
            run = mutableListOf()
        }
        items.forEach { if (it is Item.Tool) run += it.entry else { flush(); out += it } }
        flush()
        return out
    }

    enum class Page { FRESH, AFTER, BEFORE }

    const val PAGE = 50

    fun arg(lastId: String?): String = if (lastId == null) "$PAGE" else "$PAGE:after=$lastId"
    fun olderArg(firstId: String): String = "$PAGE:before=$firstId"
    /** Contratto 1.127: le voci attorno a quella di un risultato di Cerca, metà prima e metà dopo. */
    fun aroundArg(entry: String): String = "$PAGE:around=$entry"
    /** Contratto 1.184: le voci attorno a un momento, «Apri in chat» di un lavoro; quale voce lo dice `anchor`. */
    fun atArg(at: Long): String = "$PAGE:at=$at"
    /** Dove aprire la chat: l'id di una voce, o un momento, scritto `@<epoch>`. */
    fun moment(at: Long): String = "@$at"
    fun isMoment(where: String): Boolean = where.startsWith("@")
    fun whereArg(where: String): String = if (isMoment(where)) atArg(where.drop(1).toLong()) else aroundArg(where)

    /**
     * Una pagina nuova sulla lista che c'è: `AFTER` in coda, `BEFORE` in testa, `FRESH` al posto. Una voce già presente
     * si sostituisce con la sua versione nuova (una voce «in coda» che diventa normale, il costo del turno arrivato dopo):
     * mai due voci con lo stesso id.
     */
    /** Contratto 1.93: una pagina con `reset` vale come prima lettura, qualunque modo si fosse chiesto (anche per il «more»). */
    fun mode(page: TranscriptPage, asked: Page): Page = if (page.reset) Page.FRESH else asked

    fun append(old: List<TranscriptEntry>, page: TranscriptPage, mode: Page): List<TranscriptEntry> {
        // Anche dentro la pagina: una ripresa può ricopiare i messaggi di prima, e due voci uguali rompono l'elenco (app-web-chat-prima-clear-12-11).
        val entries = page.entries.distinctBy { it.id }
        val byId = entries.associateBy { it.id }
        val updated = old.map { byId[it.id] ?: it }
        val seen = old.map { it.id }.toSet()
        val fresh = entries.filter { it.id !in seen }
        return when (mode) {
            Page.FRESH -> entries
            Page.AFTER -> updated + fresh
            Page.BEFORE -> fresh + updated
        }
    }

    /**
     * Da dove ripartire con `after`: prima della prima voce ancora in coda, così la si vede cambiare; senza code dalla
     * penultima, così l'ultima si rilegge quando le arriva il costo del turno. Null = prima lettura.
     */
    /** La rotella solo fino alla prima risposta del relay: una conversazione vuota (sessione appena rilanciata) è una risposta. */
    fun loading(entries: List<TranscriptEntry>, answered: Boolean): Boolean = entries.isEmpty() && !answered

    /**
     * Da quanti secondi una lettura aspetta il PC, quando la chat ha già voci e l'attesa supera [WAITING_PC_MS]; null se
     * non c'è niente da dire. A chat vuota c'è la rotella (piano prestazioni, Task 7).
     */
    fun waitingPc(hasEntries: Boolean, askedAtMs: Long?, nowMs: Long): Int? =
        if (askedAtMs == null || !hasEntries || nowMs - askedAtMs <= WAITING_PC_MS) null else ((nowMs - askedAtMs) / 1000).toInt()

    const val WAITING_PC_MS = 10_000L

    /**
     * La conversazione di una pagina dello scorrimento: quella dal vivo solo se è la sessione aperta e le voci sono sue
     * ([owner]); se no l'ultima copia letta. Dal vivo 03/10 17:49: appena fermata la pagina, le voci dal vivo erano ancora
     * quelle della sessione di prima e la pagina nuova le mostrava per un attimo.
     */
    /**
     * L'ultima lettura in sottofondo di una sessione: la firma della sua attività quando è partita ([activity]), l'ora e se è
     * arrivata. Una lettura fallita si segna con firma vuota, così si riprova dopo la pausa.
     */
    data class Read(val sig: String, val atMs: Long, val done: Boolean = false)

    /**
     * La firma dell'attività di una sessione: cambia con un turno nuovo, ogni strumento, una domanda e un esito. Franz, 14/10
     * 18:39: «quando cambio una chat vedo per qualche secondo il testo vecchio»; la rilettura del 10/10 guardava solo l'esito.
     */
    fun activity(s: it.pixelbox.cmwatch.contract.Session): String =
        "${s.state}|${s.turnStarted}|${s.tool}|${s.toolNote}|${s.question?.id}|${s.outcome?.at}"

    /**
     * Le sessioni da rileggere in sottofondo, nell'ordine dello stato: mai letta, o attività nuova dall'ultima lettura e
     * almeno [BG_GAP_MS] da quella; né chiusa né aperta a schermo, che si legge da sé.
     */
    fun due(
        sessions: List<it.pixelbox.cmwatch.contract.Session>, reads: Map<String, Read>, open: String?, nowMs: Long,
    ): List<String> = sessions.filter { s ->
        if (s.state == it.pixelbox.cmwatch.contract.SessionState.GONE || s.name == open) return@filter false
        val r = reads[s.name] ?: return@filter true
        r.sig != activity(s) && nowMs - r.atMs >= BG_GAP_MS
    }.map { it.name }

    /** La copia in cache è più vecchia dell'ultima attività: aprendo la chat si dice che si sta aggiornando. */
    fun behind(s: it.pixelbox.cmwatch.contract.Session, read: Read?): Boolean = read?.done != true || read.sig != activity(s)

    /**
     * Contratto 1.59: le voci di /tail sulla copia che c'è. Se la prima voce del tail è già nella copia, le nuove vanno in coda
     * e la storia più vecchia resta; altrimenti la copia è troppo vecchia e il tail la sostituisce. `more` solo se sostituisce.
     */
    fun withTail(old: List<TranscriptEntry>, tail: it.pixelbox.cmwatch.contract.Tail): Pair<List<TranscriptEntry>, Boolean?> {
        val first = tail.entries.firstOrNull()?.id ?: return old to null
        val page = TranscriptPage(tail.entries, tail.more)
        return if (old.any { it.id == first }) append(old, page, Page.AFTER) to null else tail.entries to tail.more
    }

    const val BG_GAP_MS = 12_000L
    /** Letture in sottofondo insieme, anche al ritorno in primo piano. */
    const val BG_PARALLEL = 2

    fun pageEntries(
        name: String, open: String?, owner: String?, live: List<TranscriptEntry>, cache: Map<String, List<TranscriptEntry>>,
    ): List<TranscriptEntry> = if (name == open && owner == name) live else cache[name].orEmpty()

    /**
     * Se la chat che si riapre ha voci più vecchie da caricare: lo dice l'ultima pagina letta da capo o all'indietro
     * ([known]). Senza quel dato (voci rimaste dal processo di prima) sì, se ce ne sono: il tasto costa una pagina che
     * risponde `more` = false. Prima la riapertura lo azzerava, e solo una lettura da capo lo riaccendeva: il tasto «Carica i
     * messaggi precedenti» spariva e i messaggi mandati più vecchi della prima voce si ammucchiavano in testa (12/10).
     */
    fun moreOnOpen(cached: List<TranscriptEntry>, known: Boolean?): Boolean = known ?: cached.isNotEmpty()

    /**
     * Franz 23/10 23:17: «il tasto carica messaggi precedenti non funziona» (chat della master dopo un /clear: la pagina
     * «prima» tornava vuota o con voci già note e il tasto restava). Il tasto carica o sparisce: la lista con la pagina in
     * testa e `more` vero solo se la pagina ha portato voci nuove; una pagina rifiutata (null: la voce non c'è più) lo spegne.
     */
    fun older(entries: List<TranscriptEntry>, page: TranscriptPage?): Pair<List<TranscriptEntry>, Boolean> {
        if (page == null) return entries to false
        val list = append(entries, page, Page.BEFORE)
        return list to (page.more && list.size > entries.size)
    }

    fun anchor(entries: List<TranscriptEntry>): String? {
        if (entries.isEmpty()) return null
        val q = entries.indexOfFirst { it.queued }
        val i = if (q >= 0) q - 1 else entries.size - 2
        return entries.getOrNull(i.coerceAtLeast(0))?.id?.takeIf { i >= 0 } ?: entries.first().id
    }

    fun merge(entries: List<TranscriptEntry>, sent: List<Pair<Sent, ChatRules.Status>>, more: Boolean = false): List<Item> {
        val left = sent.sortedBy { it.first.sentAt }.toMutableList()
        val items = entries.map { e ->
            when (e.role) {
                "user" -> {
                    // Il relay antepone al prompt le sue istruzioni: basta che la voce finisca con il testo mandato.
                    val t = e.text?.trim().orEmpty()
                    // Solo le voci arrivate dal telefono (o da un relay che non lo dice), mai i messaggi falliti; fra più
                    // candidati con lo stesso testo quello più vicino nel tempo (revisione 30/09).
                    val at = e.at ?: Long.MAX_VALUE
                    val hit = if (e.origin != null && e.origin != "phone") null else left
                        .filter { (m, st) ->
                            st != ChatRules.Status.FAILED && m.failed == null && !ChatRules.waiting(m) && m.text.isNotBlank() && t.endsWith(m.text.trim()) &&
                                at >= m.sentAt - ChatRules.SKEW_S
                        }
                        .minByOrNull { (m, _) -> kotlin.math.abs(at - m.sentAt) }
                    // La voce nella trascrizione prova che il messaggio è arrivato, anche senza il risultato del comando.
                    if (hit != null) {
                        left.remove(hit)
                        val st = if (hit.second in listOf(ChatRules.Status.UNCERTAIN, ChatRules.Status.SENT, ChatRules.Status.SENDING)) ChatRules.Status.DELIVERED else hit.second
                        Item.Mine(hit.first, st, e)
                    } else Item.User(e)
                }
                "tool" -> Item.Tool(e)
                "separator" -> Item.Separator(e)
                else -> Item.Claude(e)
            }
        }
        // I messaggi non ancora nella trascrizione, al loro orario fra le voci. Con pagine più vecchie ancora da caricare,
        // quelli più vecchi della pagina aspettano la loro pagina invece di accumularsi in testa.
        val result = items.toMutableList()
        val first = entries.firstOrNull()?.at
        left.filterNot { (m, _) -> more && first != null && m.sentAt < first }.forEach { (m, st) ->
            val at = result.indexOfFirst { atOf(it) > m.sentAt }
            val item = Item.Mine(m, st, null)
            if (at < 0) result.add(item) else result.add(at, item)
        }
        return result
    }

    private fun atOf(i: Item): Long = when (i) {
        is Item.Mine -> i.entry?.at ?: i.sent.sentAt
        is Item.User -> i.entry.at ?: 0
        is Item.Claude -> i.entry.at ?: 0
        is Item.Tool -> i.entry.at ?: 0
        is Item.Steps -> i.entries.first().at ?: 0
        is Item.Separator -> i.entry.at ?: 0
    }
}
