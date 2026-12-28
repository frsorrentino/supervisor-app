package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Work
import it.pixelbox.cmwatch.contract.WorkFile
import it.pixelbox.cmwatch.contract.WorksPage

/**
 * I lavori di una sessione divisi per aree (app-lavori-per-aree-27-12, scelta di Franz del 27/12 17:08, «Unire tutto»): nella tendina
 * «Lavori» e in breve nella scheda della lista. Gemello di web/src/lib/lavoriAree.ts, con gli stessi casi (lavori-aree-cases.json). Gli stati
 * vengono dal registro dei compiti; qui si decide solo che cosa si mostra e in che ordine. Le parole e gli orari li mette l'app.
 */
object LavoriAree {
    /** I lavori senza area, ultimo gruppo. */
    const val OTHER = "Altro"
    /** Quanti fatti restano in vista in un'area aperta; i più vecchi si chiudono in una riga, se sono più di uno. */
    const val LAST = 3
    /** Sotto questo numero l'elenco senza aree si mostra intero. */
    private const val FLAT_MAX = 6

    /** AREAS le aree; FLAT sotto i sei lavori, elenco semplice; FILES nessun lavoro ma file consegnati: la pagina di prima; NONE niente. */
    enum class Mode { AREAS, FLAT, FILES, NONE }
    fun mode(p: WorksPage): Mode = when {
        p.works.isNotEmpty() -> if (p.areas.isNotEmpty()) Mode.AREAS else Mode.FLAT
        p.filesTotal > 0 -> Mode.FILES
        else -> Mode.NONE
    }

    private fun areaOf(w: Work): String = w.area?.trim()?.ifEmpty { null } ?: OTHER
    private fun inArea(p: WorksPage, area: String?): List<Work> = if (area == null) p.works else p.works.filter { areaOf(it) == area }
    private fun past(w: Work) = w.state == "done" || w.state == "failed"
    /** Aspetta la persona: l'unica attesa in ambra. */
    fun mine(w: Work): Boolean = w.state == "waiting" && w.waits?.on == "person"

    /** Ora: l'ultimo iniziato; Poi: i primi [n] della fila comune. */
    data class Head(val now: Work?, val next: List<Work>)
    fun head(p: WorksPage, n: Int = LAST): Head = Head(
        now = p.works.filter { it.state == "now" }.maxByOrNull { it.since ?: 0 },
        next = p.works.filter { it.state == "queued" }.sortedBy { it.place ?: Int.MAX_VALUE }.take(n),
    )

    /**
     * I conteggi della riga e della barra: fatti, in corso, aspettano te, in coda (la fila e chi aspetta altro), non riusciti. I fatti e il
     * totale vengono da `counts`, che resta intero anche quando i lavori più vecchi restano fuori dalla risposta (`more`).
     */
    data class Tally(val done: Int, val now: Int, val mine: Int, val queue: Int, val failed: Int, val total: Int)
    fun tally(p: WorksPage, area: String?): Tally {
        val a = p.areas.firstOrNull { it.name == area }
        val c = if (area == null) p.counts else a?.counts ?: return Tally(0, 0, 0, 0, 0, 0)
        val me = inArea(p, area).count(::mine)
        return Tally(c.done, c.now, me, c.queued + maxOf(0, c.waiting - me), c.failed, c.done + c.now + c.queued + c.waiting + c.failed)
    }

    /**
     * Le righe di un'area aperta, o dell'elenco senza aree: i vecchi chiusi in «Altri N fatti, dal …» ([Rows.older], [Rows.from]), poi gli ultimi
     * fatti e il resto nell'ordine delle fermate (non riusciti, aspettano te, in corso, in coda); un non riuscito resta sempre in vista. Il
     * numero viene dai conteggi: con `more` i fatti più vecchi non sono nella risposta, e allora la data del primo non si sa. [Rows.fold] = un tocco ne apre altri; falso quando quelli che mancano non sono arrivati.
     */
    data class Rows(val older: Int, val from: Long?, val fold: Boolean, val works: List<Work>)
    fun rows(p: WorksPage, area: String?, all: Boolean = false): Rows {
        val (done, rest) = inArea(p, area).partition { it.state == "done" }
        val missing = maxOf(0, (if (area == null) p.counts.done else p.areas.firstOrNull { it.name == area }?.done ?: 0) - done.size)
        val can = done.size - LAST
        val closed = if (all || (area == null && p.works.size < FLAT_MAX) || can < 1 || can + missing < 2) 0 else can
        return Rows(closed + missing, if (closed > 0 && missing == 0) done.first().at else null, closed > 0, done.drop(closed) + rest.sortedBy { w -> LINE.indexOfFirst { stopOf(w) in it } })
    }

    /** La colonna a sinistra: l'ora se è di oggi, il giorno, il posto nella fila, «dal» di chi aspetta una data. [day] = l'inizio di oggi. */
    enum class WhenKind { TIME, DAY, PLACE, FROM, NONE }
    data class When(val kind: WhenKind, val value: Long)
    fun whenOf(w: Work, day: Long): When {
        val none = When(WhenKind.NONE, 0)
        return when (w.state) {
            "queued" -> w.place?.takeIf { it > 0 }?.let { When(WhenKind.PLACE, it.toLong()) } ?: none
            "waiting" -> w.waits?.until?.takeIf { it > 0 }?.let { When(WhenKind.FROM, it) } ?: none
            else -> (if (w.state == "now") w.since else w.at)?.takeIf { it > 0 }?.let { When(if (it >= day) WhenKind.TIME else WhenKind.DAY, it) } ?: none
        }
    }

    fun unseen(w: Work): Boolean = w.files.any { it.seen == false }
    fun unseen(p: WorksPage, area: String): Boolean = inArea(p, area).any { unseen(it) }

    /** L'icona a destra: un filmato se c'è, altrimenti un'immagine o un mockup, altrimenti un documento. */
    fun fileIcon(w: Work): Guardare.Kind? {
        val k = w.files.map { Guardare.kind(it.kind) }
        return listOf(Guardare.Kind.VIDEO, Guardare.Kind.MOCKUP, Guardare.Kind.IMAGE, Guardare.Kind.DOCUMENT, Guardare.Kind.OTHER).firstOrNull { it in k }
    }

    /** Quanti file di ogni specie restano in vista in un lavoro aperto; gli altri dietro «Altri N file». */
    private const val FILES = 4
    private val SEEN = setOf(Guardare.Kind.VIDEO, Guardare.Kind.MOCKUP, Guardare.Kind.IMAGE)

    /**
     * I file di un lavoro aperto (app-lavori-immagini-27-12), l'ultimo consegnato per primo: [pics] immagini, mockup e filmati, che si vedono
     * in miniatura; [docs] il resto, un tasto col tipo; [more] quanti restano chiusi.
     */
    data class Files(val pics: List<WorkFile>, val docs: List<WorkFile>, val more: Int)
    fun filesOf(w: Work, all: Boolean = false): Files {
        val (pics, docs) = w.files.asReversed().partition { Guardare.kind(it.kind) in SEEN }
        fun cut(l: List<WorkFile>) = if (all) l else l.take(FILES)
        return Files(cut(pics), cut(docs), w.files.size - cut(pics).size - cut(docs).size)
    }

    /** La durata nell'angolo di un filmato: «15 s», «1:05». */
    fun clip(f: WorkFile): String? = f.durationS?.takeIf { Guardare.kind(f.kind) == Guardare.Kind.VIDEO && it > 0 }?.let { Guardare.pos(maxOf(1.0, Math.round(it).toDouble())) }

    /** L'area aperta all'inizio: solo quella toccata nella lista; le altre volte sono tutte chiuse, per vederle insieme (app-lavori-aspetto-27-12). */
    fun firstOpen(p: WorksPage, asked: String? = null): String? = asked?.takeIf { a -> p.areas.any { it.name == a } }

    /** Nella scheda della lista, sotto i sei lavori: i tre più recenti; se non bastano, i primi che vengono dopo. */
    fun recent(p: WorksPage, n: Int = LAST): List<Work> {
        val begun = p.works.filter { past(it) || it.state == "now" }.sortedByDescending { (if (it.state == "now") it.since else it.at) ?: 0 }
        return (begun + p.works.filter { it !in begun }).take(n)
    }

    // app-lavori-aspetto-27-12 (Franz 27/12 21:13, «Griglia»): ogni area è una casella con la sua immagine e una linea di fermate, una per lavoro.

    /** Se quello che si aspetta dice già il suo giorno ([d], «01/01»): allora la data non si ripete davanti. */
    fun dated(text: String?, d: String): Boolean {
        val (day, month) = d.split('/').map { it.toInt() }
        return Regex("(?<!\\d)0?$day/0?$month(?!\\d)").containsMatchIn(text.orEmpty())
    }

    /** L'ordine delle fermate dopo i fatti, nella linea e nell'elenco; in corso, in verifica e fermo stanno nello stesso posto. */
    private val LINE = listOf("x", "m", "cvh", "p")
    /**
     * La fermata di un lavoro: f fatto, x non riuscito, m aspetta te, c in corso, v in verifica (il suo controllo sta girando), h fermo (a metà, e
     * nessuno ci lavora: [still], lo dice la sessione), p in coda o in attesa d'altro.
     */
    fun stopOf(w: Work, still: Boolean = false): Char = when {
        w.state == "done" -> 'f'; w.state == "failed" -> 'x'; w.state == "now" -> if (w.checking != null) 'v' else if (still) 'h' else 'c'; mine(w) -> 'm'; else -> 'p'
    }
    /** Quanti dei suoi lavori in corso sono fermi. */
    fun stillN(p: WorksPage, area: String?, still: Boolean): Int = if (still) inArea(p, area).count { stopOf(it, true) == 'h' } else 0
    /** La linea di un'area coi segni veri dei suoi lavori in corso (app-lavori-insieme-28-12): [stops] li conta soltanto. */
    fun segni(p: WorksPage, area: String?, line: String, still: Boolean): String {
        val now = inArea(p, area).filter { it.state == "now" }.iterator()
        return line.map { k -> if (k != 'c') k else if (now.hasNext()) stopOf(now.next(), still) else if (still) 'h' else 'c' }.joinToString("")
    }

    /** Quante fermate entrano in [width], una ogni [step]: la prima e l'ultima hanno il loro raggio, l'anello di quella in corso è il più largo. */
    fun slots(width: Float, step: Float): Int = maxOf(0, kotlin.math.floor((width - 11) / step).toInt()) + 1

    private fun times(k: Char, n: Int) = k.toString().repeat(maxOf(0, n))
    /** I posti presi: una fermata uno, il tratto due. */
    fun room(line: String): Int = line.length + line.count { it == '-' }

    /**
     * La linea di fermate dai soli conteggi, nell'ordine fatti, non riusciti, aspettano te, in corso, in coda; `-` è un tratto senza fermate. Più
     * di cinque in coda: tre, tratto, ultima. Se i fatti non ci stanno: la prima, tratto, le ultime che entrano; se non basta si accorcia la coda.
     */
    fun stops(x: Tally, n: Int): String {
        fun live(each: Int, tail: Int) = times('x', minOf(x.failed, each)) + times('m', minOf(x.mine, each)) + times('c', minOf(x.now, each)) +
            (if (x.queue > 5) times('p', tail) + "-p" else times('p', x.queue))
        for ((each, tail, least) in listOf(Triple(9, 3, 6), Triple(9, 1, 4), Triple(2, 1, 4), Triple(1, 1, 4))) {
            val l = live(each, tail)
            val left = n - room(l)
            if (x.done <= left) return times('f', x.done) + l
            if (left >= least) return "f-" + times('f', left - 3) + l
        }
        // Pochissimo posto (la riga della lista su uno schermo stretto): una fermata per stato, col tratto dei fatti se ci sta.
        val one = listOfNotNull('x'.takeIf { x.failed > 0 }, 'm'.takeIf { x.mine > 0 }, 'c'.takeIf { x.now > 0 }, 'p'.takeIf { x.queue > 0 }).joinToString("")
        return if (x.done > 0) (if (x.done > 1 && room(one) + 3 <= n) "f-" else "f") + one else one
    }

    /** Dove sta ogni segno della linea, in passi dalla prima fermata; il tratto a metà della sua lunghezza. */
    fun steps(line: String): List<Float> {
        var at = 0
        return line.map { k -> (if (k == '-') at + 0.5f else at.toFloat()).also { at += if (k == '-') 2 else 1 } }
    }

    /**
     * Per ogni fermata dell'elenco aperto, da quale segno della linea chiusa parte: le stesse a partire dall'ultima, nella coda anche le prime;
     * quelle che nella linea non c'erano escono dal tratto del loro gruppo, o dalla sua prima fermata.
     */
    fun marks(line: String, list: String): List<Int> = list.mapIndexed { i, k ->
        val c = line.indices.filter { line[it] == k }
        if (c.isEmpty()) return@mapIndexed maxOf(0, line.length - 1)
        val nth = list.take(i).count { it == k }
        val end = list.count { it == k } - 1 - nth
        val split = line.indexOf('-', c.first()).takeIf { it > c.first() && it < c.last() }
        val before = split?.let { s -> c.count { it < s } } ?: 0
        when {
            k == 'p' && nth < before -> c[nth]
            end < c.size - before -> c[c.size - 1 - end]
            else -> split ?: c.first()
        }
    }

    /** L'ordine delle caselle con quella aperta sotto la fila in cui era: la casella dopo sale a riempire il posto. */
    fun order(n: Int, open: Int?, cols: Int): List<Int> {
        if (open == null || open !in 0 until n) return List(n) { it }
        val l = (0 until n).filter { it != open }
        val at = minOf(l.size, (open / cols + 1) * cols)
        return l.take(at) + open + l.drop(at)
    }

    /** Le immagini, le bozze e i filmati di un lavoro, dall'ultimo. */
    fun picsOf(w: Work): List<WorkFile> = w.files.asReversed().filter { Guardare.kind(it.kind) in SEEN }

    /**
     * Le immagini da provare come copertina, al massimo tre: la più recente fra i lavori fatti; se non ce n'è, quelle degli altri, e per ultima
     * quella del lavoro in corso, che sta già in alto.
     */
    data class Cover(val work: String, val file: WorkFile)
    fun covers(p: WorksPage, area: String?): List<Cover> {
        val l = inArea(p, area).asReversed()
        fun of(ok: (Work) -> Boolean) = l.filter(ok).flatMap { w -> picsOf(w).map { Cover(w.id, it) } }
        return of { it.state == "done" }.ifEmpty { of { it.state != "done" && it.state != "now" } }.ifEmpty { of { it.state == "now" } }.take(3)
    }

    /** Le aree come si vedono: [grid] le vive con un'immagine, [rows] le vive senza, [over] le finite. Se sono tutte finite, tutte come le vive. */
    data class Looks(val grid: List<String>, val rows: List<String>, val over: List<String>)
    fun looks(p: WorksPage): Looks {
        val names = p.areas.map { it.name }
        val over = names.filter { a -> tally(p, a).let { it.done >= it.total } }
        val all = over.size == names.size
        val (grid, rows) = (if (all) names else names - over.toSet()).partition { covers(p, it).isNotEmpty() }
        return Looks(grid, rows, if (all) emptyList() else over)
    }
}
