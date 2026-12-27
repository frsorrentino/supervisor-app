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
     * fatti e il resto; un non riuscito resta sempre in vista. Il numero viene dai conteggi: con `more` i fatti più vecchi non sono nella
     * risposta, e allora la data del primo non si sa. [Rows.fold] = un tocco ne apre altri; falso quando quelli che mancano non sono arrivati.
     */
    data class Rows(val older: Int, val from: Long?, val fold: Boolean, val works: List<Work>)
    fun rows(p: WorksPage, area: String?, all: Boolean = false): Rows {
        val (done, rest) = inArea(p, area).partition { it.state == "done" }
        val missing = maxOf(0, (if (area == null) p.counts.done else p.areas.firstOrNull { it.name == area }?.done ?: 0) - done.size)
        val can = done.size - LAST
        val closed = if (all || (area == null && p.works.size < FLAT_MAX) || can < 1 || can + missing < 2) 0 else can
        return Rows(closed + missing, if (closed > 0 && missing == 0) done.first().at else null, closed > 0, done.drop(closed) + rest)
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

    /** L'area aperta all'inizio: quella chiesta (un'area toccata nella lista), altrimenti quella del lavoro in corso, altrimenti nessuna. */
    fun firstOpen(p: WorksPage, asked: String? = null): String? {
        val names = p.areas.map { it.name }
        if (asked != null && asked in names) return asked
        return head(p).now?.let(::areaOf)?.takeIf { it in names }
    }

    /** Nella scheda della lista, sotto i sei lavori: i tre più recenti; se non bastano, i primi che vengono dopo. */
    fun recent(p: WorksPage, n: Int = LAST): List<Work> {
        val begun = p.works.filter { past(it) || it.state == "now" }.sortedByDescending { (if (it.state == "now") it.since else it.at) ?: 0 }
        return (begun + p.works.filter { it !in begun }).take(n)
    }
}
