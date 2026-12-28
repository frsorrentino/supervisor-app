package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.Work
import it.pixelbox.cmwatch.contract.WorkFile
import it.pixelbox.cmwatch.contract.WorksAll

/**
 * app-lavori-insieme-28-12 (scelta di Franz del 28/12 13:09, «Foto accanto»): i lavori di tutte le sessioni insieme, nella pagina «Lavori» della
 * home. Gemello di web/src/lib/insieme.ts, con gli stessi casi (lavori-insieme-cases.json). Qui si decide chi si vede, in che ordine e con che
 * segni; le parole, gli orari e le misure li mette la pagina.
 */
object Insieme {
    /** Quello che della sessione dice lo stato: aperta, al lavoro, ferma da quanti minuti, che cosa sta facendo. */
    data class Sessione(val open: Boolean, val busy: Boolean, val idle: Int?, val note: String?)
    /** [name] come la chiama lo stato, [session] il registro. */
    data class Riga(
        val name: String, val session: String, val busy: Boolean, val note: String?, val cover: WorkFile?, val today: List<Work>, val mine: List<Work>,
        val now: List<Work>, val still: List<Work>, val queue: List<Work>, val waits: List<Work>,
    ) { val left: Int get() = mine.size + now.size + still.size + queue.size + waits.size }

    /** Un lavoro «in corso» è fermo se la sessione è chiusa, o se non si muove da mezz'ora: nessuno ci sta lavorando. */
    private const val STILL_MIN = 30
    fun going(s: Sessione?): Boolean = s != null && s.open && (s.busy || (s.idle ?: 0) < STILL_MIN)
    fun sessione(s: Session?, now: Long): Sessione? = s?.let {
        Sessione(it.state != SessionState.GONE, it.state.atWork, if (it.state.atWork) null else maxOf(0, ((now - it.since) / 60).toInt()), it.toolNote?.trim()?.ifEmpty { null })
    }

    private fun riga(name: String, session: String, works: List<Work>, cover: WorkFile?, s: Sessione?, day: Long): Riga {
        val on = going(s)
        // Il controllo di un lavoro lo fa girare il PC, anche a sessione chiusa: allora non è fermo.
        val (now, still) = works.filter { it.state == "now" }.sortedByDescending { it.since ?: 0 }.partition { on || it.checking != null }
        return Riga(
            name, session, busy = s != null && s.open && s.busy, note = s?.note, cover = cover,
            today = works.filter { (it.state == "done" || it.state == "failed") && (it.at ?: 0) >= day }.sortedBy { it.at ?: 0 },
            mine = works.filter(LavoriAree::mine), now = now, still = still,
            queue = works.filter { it.state == "queued" }.sortedBy { it.place ?: 99 }, waits = works.filter { it.state == "waiting" && !LavoriAree.mine(it) },
        )
    }
    private fun rank(r: Riga) = when { r.busy && r.now.isNotEmpty() -> 0; r.mine.isNotEmpty() -> 1; r.now.isNotEmpty() -> 2; else -> 3 }

    data class Fatto(val w: Work, val name: String, val session: String)
    /**
     * [live] = aperta con qualcosa da fare, o con qualcosa che aspetta te; [rows] le stesse come si vedono, prima chi ha un'immagine; [busy] chi
     * lavora adesso; [rest] le altre, divise per il motivo: [still] a metà, [waits] aspettano qualcuno, [ready] da avviare, [parked] in stand by.
     */
    data class Vista(
        val live: List<Riga>, val rows: List<Riga>, val busy: List<Riga>, val rest: List<Riga>, val still: List<Riga>, val waits: List<Riga>,
        val ready: List<Riga>, val parked: List<Riga>, val done: List<Fatto>, val count: Int, val left: Int,
    )
    fun of(p: WorksAll, state: (String) -> Sessione?, standby: Set<String>, day: Long): Vista {
        val all = p.sessions.map { x -> val name = x.name ?: x.session; val s = state(name); (s?.open == true) to riga(name, x.session, x.works, x.cover, s, day) }
        fun alive(x: Pair<Boolean, Riga>) = x.second.let { r -> r.mine.isNotEmpty() || r.now.isNotEmpty() || (x.first && r.left > r.waits.size) }
        val live = all.filter(::alive).map { it.second }.sortedWith(compareBy<Riga> { rank(it) }.thenByDescending { it.left })
        val rest = all.filter { !alive(it) && it.second.left > 0 }.map { it.second }
        val by = rest.groupBy { r -> when { r.still.isNotEmpty() -> "still"; r.queue.isEmpty() -> "waits"; r.queue.all { it.id in standby } -> "parked"; else -> "ready" } }
        val done = all.flatMap { (_, r) -> r.today.map { Fatto(it, r.name, r.session) } }.sortedBy { it.w.at ?: 0 }
        return Vista(
            live, live.partition { it.cover != null }.let { (a, b) -> a + b }, live.filter { it.busy && it.now.isNotEmpty() }, rest,
            by["still"].orEmpty(), by["waits"].orEmpty(), by["ready"].orEmpty(), by["parked"].orEmpty(), done, done.count { it.w.state == "done" }, all.sumOf { it.second.left },
        )
    }

    /** I segni ai due lati di «adesso»: prima i fatti di oggi, dopo chi aspetta te, in corso o in verifica, fermi, in coda. */
    fun past(r: Riga): String = r.today.joinToString("") { LavoriAree.stopOf(it).toString() }
    fun next(r: Riga): String = "m".repeat(r.mine.size) + r.now.joinToString("") { LavoriAree.stopOf(it).toString() } + "h".repeat(r.still.size) + "p".repeat(r.queue.size + r.waits.size)

    /** Mezza larghezza di un segno: gli anelli sono più larghi dei punti, il tratto prende il posto di due. */
    private fun half(k: Char): Double = when (k) { '-' -> 9.0; 'c', 'h', 'v' -> 7.5; else -> 4.25 }
    /** Dove sta ogni segno, dal bordo di partenza, in dp interi. */
    fun posti(line: String, gap: Double): List<Int> {
        var x = 0.0
        return line.mapIndexed { i, k -> x += (if (i > 0) gap else 0.0) + half(k); Math.round(x).toInt().also { x += half(k) } }
    }
    fun lungo(line: String, gap: Double): Double = if (line.isEmpty()) 0.0 else posti(line, gap).last() + half(line.last())

    /** Quello che resta, accorciato se non ci sta: prima la coda, poi chi aspetta te; i primi, un tratto, l'ultimo. Quanti sono lo dicono le parole. */
    fun entra(line: String, width: Double, gap: Double): String {
        if (lungo(line, gap) <= width + 1) return line
        var l = line
        for (k in "pm") {
            val from = l.indexOf(k)
            if (from < 0) continue
            val n = l.lastIndexOf(k) - from + 1
            fun cut(keep: Int) = l.take(from) + k.toString().repeat(keep) + "-" + k + l.drop(from + n)
            (n - 3 downTo 1).firstOrNull { lungo(cut(it), gap) <= width }?.let { return cut(it) }
            if (n > 3) l = cut(1)
        }
        return l
    }
    /** I fatti di oggi, accorciati allo stesso modo: il primo, un tratto, gli ultimi. */
    fun entraPrima(line: String, width: Double, gap: Double): String {
        if (lungo(line, gap) <= width + 1) return line
        return (line.length - 2 downTo 1).map { "${line.first()}-${line.takeLast(it)}" }.firstOrNull { lungo(it, gap) <= width } ?: line.takeLast(1)
    }

    /** Le parole sotto la linea: quanti aspettano te, quanti sono fermi ([Conto.since]: il più vecchio), quanti in coda. Solo ciò che c'è. */
    enum class Che { MINE, STILL, QUEUE }
    data class Conto(val k: Che, val n: Int, val since: Long? = null)
    fun parole(r: Riga): List<Conto> = listOf(Conto(Che.MINE, r.mine.size), Conto(Che.STILL, r.still.size, oldest(r.still)), Conto(Che.QUEUE, r.queue.size + r.waits.size)).filter { it.n > 0 }
    fun oldest(l: List<Work>): Long? = l.mapNotNull { it.since?.takeIf { s -> s > 0 } }.minOrNull()
}
