package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Exit
import it.pixelbox.cmwatch.contract.WaitItem

/**
 * Dopo «Pubblica» il tasto resta al suo posto e dice a che punto è l'uscita (app-pubblica-avanzamento-27-12, Franz 27/12 19:20, «Tutte e
 * due»; contratto 1.185, `state.exits`). Gemello di web/src/lib/uscita.ts, con gli stessi casi (uscita-cases.json). Il pieno dice le tappe
 * finite (nessuna, una su due, tutte), mai una percentuale stimata.
 */
object Uscita {
    /** Le parole, dalla lingua dell'app; `%s` è il nome o l'elenco dei nomi. */
    data class Words(
        val site: String, val phone: String, val theSite: String, val thePhone: String, val theRelease: String, val and: String,
        val soon: String, val going: String, val goingTo: String, val out: String, val outF: String, val outMany: String, val left: String, val leftMany: String,
        val stop: String, val stopF: String, val stopMany: String, val redTests: String, val allOut: String, val allOutBare: String, val stays: String, val stayMany: String, val fixes: String,
    )
    enum class Tone { RUN, KO, OK }
    /** [done] tappe finite su [all]; [note] la riga piccola sotto un'uscita ferma: che cosa resta fuori e chi corregge. */
    data class Show(val tone: Tone, val done: Int, val all: Int, val text: String, val note: String?)

    /** Quanto la scheda aspetta la voce del PC dopo l'ok; poi dice com'è finita la carta, come prima della 1.185. */
    const val GRACE_S = 120L
    /** Il PC e chi guarda possono avere orologi un po' diversi. */
    private const val SKEW_S = 120L
    /** Il primo passo fallito si chiama come nel workflow; le prove hanno un nome nella lingua dell'app. */
    private const val TESTS = "Unit tests"
    private val WAITING = Exit(task = "")

    fun waiting(sentAt: Long?, now: Long): Boolean = sentAt != null && now - sentAt < GRACE_S

    /** La voce dell'uscita nata con l'ok dato a [since]; quella di un ok di prima dello stesso compito non conta. */
    fun of(list: List<Exit>?, task: String?, since: Long): Exit? = task?.let { t -> list?.firstOrNull { it.task == t && it.okAt >= since - SKEW_S } }

    /**
     * L'uscita che la scheda mostra. [sentAt] l'ok dato adesso da qui, [answeredAt] quello di una scheda riaperta dall'archivio; [last] l'uscita
     * finita vista a scheda aperta, che resta detta dopo che il PC l'ha tolta. Null: la scheda dice com'è finita la carta, come prima.
     */
    fun shown(list: List<Exit>?, task: String?, sentAt: Long?, answeredAt: Long?, last: Exit?, now: Long): Exit? {
        val going = (sentAt ?: answeredAt)?.let { of(list, task, it) }
        return going ?: last ?: WAITING.takeIf { waiting(sentAt, now) }
    }

    /** Il tasto [i] è «Pubblica» e il PC seguirà la sua uscita: la carta ha un compito e dice dove esce. */
    fun follows(w: WaitItem, i: Int): Boolean {
        val where = w.card?.where?.trim()
        return !w.task.isNullOrEmpty() && !where.isNullOrEmpty() && where != "-" && TieniPremuto.holdIndex(w) == i
    }

    fun title(e: Exit): String = e.short?.trim()?.takeIf { it.isNotEmpty() } ?: e.task

    private fun isSite(n: String) = n == "sito" || n == "website"
    private fun isPhone(n: String) = n == "telefono" || n == "phone"
    private fun isRelease(n: String) = n.startsWith("release ")
    private fun put(tpl: String, x: String) = tpl.replace("%s", x)
    private fun cap(s: String) = s.replaceFirstChar { it.uppercaseChar() }

    fun show(e: Exit, w: Words): Show {
        fun bare(n: String) = when { isSite(n) -> w.site; isPhone(n) -> w.phone; else -> n }
        fun the(n: String) = when { isSite(n) -> w.theSite; isPhone(n) -> w.thePhone; isRelease(n) -> put(w.theRelease, n); else -> n }
        fun list(xs: List<String>) = if (xs.size < 2) xs.joinToString("") else xs.dropLast(1).joinToString(", ") + w.and + xs.last()
        fun say(ns: List<String>, one: String, f: String, many: String) = put(if (ns.size > 1) many else if (isRelease(ns[0])) f else one, list(ns.map(::bare)))
        // Sempre sito, telefono, il resto: il PC le dà come sono partite.
        fun names(s: String) = e.items.filter { it.state == s }.map { it.name }.sortedBy { if (isSite(it)) 0 else if (isPhone(it)) 1 else 2 }
        val ok = names("ok"); val ko = names("ko"); val run = names("run")
        val why = if (ko.size == 1) e.items.first { it.state == "ko" }.why?.trim()?.takeIf { it.isNotEmpty() } else null
        val stopped = if (ko.isEmpty()) null else say(ko, w.stop, w.stopF, w.stopMany) + (why?.let { ": " + if (it == TESTS) w.redTests else it } ?: "")
        fun show(tone: Tone, text: String, note: String? = null) = Show(tone, ok.size, e.items.size, text, note)
        if (e.state == "ok") return show(Tone.OK, if (ok.isEmpty()) w.allOutBare else put(w.allOut, list(ok.map(::bare))))
        if (e.state == "ko") return show(Tone.KO, stopped?.let(::cap) ?: w.going, listOfNotNull(if (ok.isEmpty()) null else put(if (ok.size > 1) w.stayMany else w.stays, cap(list(ok.map(::the)))), w.fixes).joinToString(" "))
        if (e.state == "wait" || e.items.isEmpty()) return show(Tone.RUN, w.soon)
        val left = if (run.isEmpty()) null else put(if (run.size > 1) w.leftMany else w.left, list(run.map(::the)))
        val past = listOfNotNull(if (ok.isEmpty()) null else say(ok, w.out, w.outF, w.outMany), stopped)
        if (past.isEmpty()) return show(Tone.RUN, put(w.goingTo, list(run.map(::bare))))
        return show(Tone.RUN, cap((past + listOfNotNull(left)).joinToString(", ")))
    }
}
