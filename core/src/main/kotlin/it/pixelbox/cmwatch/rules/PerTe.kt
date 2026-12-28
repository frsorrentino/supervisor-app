package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.WaitAction
import it.pixelbox.cmwatch.contract.WaitItem

/**
 * Il formato unico (app-formato-unico-12-11, variante A scelta da Franz il 12/11 alle 07:29; mockup in
 * docs/mockup/2026-11-12-formato-unico): tutto ciò che aspetta la persona in una sessione è una voce della stessa forma, nell'ordine
 * Ti aspetta, Decidi, Prova. Ogni voce ha titolo, una riga di contesto, da quanto aspetta e il suo tasto principale; il tocco apre la
 * scheda. Le domande, le decisioni e le prove vengono da `attese` (contratti 1.130-1.137). La stessa regola di web/src/lib/perTe.ts, coi
 * casi di core/src/test/resources/per-te-cases.json.
 * app-per-te-solo-scelte-26-12 (Franz 26/12 10:35: «in entrambe c'è il tasto visto, mentre avrebbe senso solo in risultati, mentre in per
 * te dovrebbero esserci i tasti della scelta da effettuare»): i risultati non visti non sono più voci, stanno solo in «Risultati»; una
 * scelta ha un tasto per ogni opzione ([Pick]).
 */
object PerTe {
    /** Nell'ordine in cui stanno nell'elenco. */
    enum class Group { ASPETTA, DECIDI, PROVA }

    /** Il gruppo di una richiesta dalla sua etichetta: reply, verify, e ogni altra (decide, choose) è una decisione. */
    fun groupOf(label: String): Group = when (label) { "reply" -> Group.ASPETTA; "verify" -> Group.PROVA; else -> Group.DECIDI }

    /**
     * Il tasto sulla voce: `index` nei tasti della richiesta; `direct` false = chiede un testo, quindi apre la scheda; `recommended`: è
     * la scelta consigliata, e la riga lo mostra in ambra (app-riall-2-viste-16-11). `tap` (app-tieni-premuto-28-11): un ok o un Va a un
     * tocco, col finale del cerchio verde.
     */
    data class Main(val index: Int, val label: String, val direct: Boolean, val recommended: Boolean = false, val tap: Boolean = false)

    /** Il tasto sta sulla voce accanto al titolo: al massimo questi caratteri, tagliato a una parola intera; l'etichetta intera è nella scheda. */
    const val MAIN_MAX = 16

    private fun short(label: String, max: Int = MAIN_MAX): String {
        val l = label.replace(Regex("\\s+"), " ").trim()
        if (l.length <= max) return l
        val cut = l.take(max + 1)
        val at = cut.lastIndexOf(' ')
        return (if (at >= max / 2) cut.take(at) else l.take(max)).replace(Regex("[\\s·,;:]+$"), "")
    }

    /**
     * Il tasto principale: la scelta consigliata, altrimenti il tasto pieno, altrimenti la prima scelta numerata; solo tasti secondari,
     * nessuno. Una scelta numerata porta il suo numero («1 · sì»), come nella scheda.
     */
    fun mainOf(actions: List<WaitAction>?): Main? {
        val acts = actions.orEmpty()
        var i = acts.indexOfFirst { it.recommended && it.style != "secondary" }
        if (i < 0) i = acts.indexOfFirst { it.style == "primary" }
        if (i < 0) i = acts.indexOfFirst { it.style == "option" }
        if (i < 0) return null
        val a = acts[i]
        val num = if (TiAspetta.lookOf(a) == TiAspetta.Look.OPTION) acts.take(i + 1).count { TiAspetta.lookOf(it) == TiAspetta.Look.OPTION } else null
        return Main(i, short(if (num != null) "$num · ${a.label}" else a.label), a.textField == null, a.recommended)
    }

    /**
     * Il consiglio di chi chiede, sulla riga (app-riall-2-viste-16-11, direzione A: «consigliata: approvare»; contratto 1.149): approvare
     * o no su un ok; su una scelta l'opzione consigliata, col suo numero come sul tasto quando il tasto è lei. Senza consiglio, niente.
     */
    data class Advice(val approve: Boolean?, val option: String?)
    fun adviceOf(w: WaitItem, main: Main?, picks: List<Pick> = emptyList()): Advice? {
        val a = w.advice ?: return null
        a.approve?.let { x -> return Advice(x, null) }
        // Coi tasti delle opzioni il consiglio porta la lettera del suo tasto.
        picks.firstOrNull { it.recommended }?.let { p -> return Advice(null, p.label) }
        if (main?.recommended == true) return Advice(null, main.label)
        val o = one(a.option)
        return if (o.isEmpty()) null else Advice(null, short(o))
    }

    /**
     * app-per-te-solo-scelte-26-12: i tasti di una scelta sulla riga, uno per opzione con la lettera e il nome della sua scheda («B · barra
     * in fondo»), con o senza immagini. [direct] false = la riga apre la scheda (l'opzione chiede un testo, o pubblica e lì si tiene
     * premuta); [tap]: col finale del cerchio verde. Meno di due opzioni col loro tasto: nessuno, resta il tasto principale.
     */
    data class Pick(val index: Int, val letter: String, val label: String, val direct: Boolean, val recommended: Boolean, val tap: Boolean) {
        /** Il tasto come [Main], per chi risponde. */
        val main: Main get() = Main(index, label, direct, recommended, tap)
    }

    /** Il nome di un'opzione sul suo tasto: sta su una riga sua, quindi più lungo di [MAIN_MAX]. */
    const val PICK_MAX = 24
    fun picksOf(w: WaitItem): List<Pick> {
        if (!Scelta.isChoice(w)) return emptyList()
        return Scelta.choiceOf(w).options.mapNotNull { o ->
            val i = o.action ?: return@mapNotNull null
            val a = w.actions!![i]
            val place = TieniPremuto.placeOf(w, i)
            val name = short(o.name, PICK_MAX)
            val here = a.textField == null && place != TieniPremuto.Place.PUBBLICA
            Pick(i, o.letter, if (name.isEmpty()) o.letter else "${o.letter} · $name", here, o.recommended || a.recommended, here && place != null)
        }.takeIf { it.size >= 2 }.orEmpty()
    }

    /** La richiesta, con [main] il suo tasto e [picks] i tasti delle opzioni di una scelta (al posto di [main] sulla riga). */
    data class Voce(
        val key: String, val group: Group, val title: String, val context: String?, val since: Long,
        val wait: WaitItem, val main: Main? = null, val picks: List<Pick> = emptyList(), val advice: Advice? = null,
    )

    private fun one(s: String?): String = s.orEmpty().replace(Regex("\\s+"), " ").trim()

    /** app-riquadri-chiusi-16-11: le voci che aspettano la persona; «Per te» si apre da solo per queste. */
    fun waitingKeys(items: List<Voce>): List<String> = items.map { it.key }

    /** La voce di una richiesta: titolo, contesto, gruppo e tasto principale. La stessa in «Per te» e in Dalla master (app-riall-1-dati-16-11). */
    fun voceOf(w: WaitItem): Voce {
        val title = one(w.title).ifEmpty { one(w.text) }
        val context = listOf(one(w.text), one(w.description)).firstOrNull { it.isNotEmpty() && it != title }
        // app-tieni-premuto-28-11: l'ok che pubblica si tiene premuto nella sua scheda, quindi la riga la apre; ogni altro ok e ogni Va
        // restano un tocco sulla riga ([Main.tap]), col finale del cerchio verde (correzione della master del 28/11).
        val m = mainOf(w.actions)
        val place = if (m != null) TieniPremuto.placeOf(w, m.index) else null
        // app-scheda-compresi-24-12: la riga non elenca gli altri compiti dell'ok, quindi apre la scheda che li mostra.
        val more = m != null && !w.also.isNullOrEmpty() && (w.actions?.getOrNull(m.index)?.cmd?.get("op") as? kotlinx.serialization.json.JsonPrimitive)?.content == "approve"
        val main = if (m != null && (place == TieniPremuto.Place.PUBBLICA || more)) m.copy(direct = false)
            else if (m != null && place != null) m.copy(tap = true)
            else m
        val picks = picksOf(w)
        return Voce(w.id, groupOf(w.label), title, context, w.at, wait = w, main = main, picks = picks, advice = adviceOf(w, main, picks))
    }

    /** Le voci della sessione: le richieste ancora aperte. */
    fun voci(waits: List<WaitItem>, session: String): List<Voce> {
        val out = mutableListOf<Voce>()
        for (w in waits) {
            if (w.session != session || (w.state ?: "open") != "open") continue
            out += voceOf(w)
        }
        return out.sortedWith(byOrder)
    }

    /** app-schede-urgenti-28-12: le urgenti per prime, dalla più vecchia. */
    private val byOrder = compareBy<Voce> { it.wait.urgency == null }.thenBy { it.group.ordinal }.thenBy { it.since }

    /** Un gruppo di Dalla master: le voci di una sessione, o quelle senza sessione (`session` null). */
    data class Gruppo(val session: String?, val voci: List<Voce>)

    /**
     * Per te in ordine (app-per-te-ordine-23-11, Franz 23/11 19:00 e 19:01; contratto 1.160): in alto, aperte, le carte che bloccano
     * un compito in corso (`blocking`), dalla più vecchia, ognuna con la sua sessione; sotto i gruppi per sessione col resto (pause,
     * domande), chiusi di base. Un gruppo che resta senza voci non c'è. La stessa regola di splitBlocking in perTe.ts.
     * app-schede-urgenti-28-12 (contratto 1.193): sopra tutte le urgenti ([Ordine.urgent]), dalla più vecchia; una che blocca anche un
     * lavoro sta solo lì.
     */
    data class Bloccante(val session: String?, val voce: Voce)
    data class Ordine(val top: List<Bloccante>, val groups: List<Gruppo>, val urgent: List<Bloccante> = emptyList())
    fun splitBlocking(groups: List<Gruppo>): Ordine {
        fun pick(on: (Voce) -> Boolean) = groups.flatMap { g -> g.voci.filter(on).map { v -> Bloccante(g.session, v) } }.sortedBy { it.voce.since }
        val urgent = pick { v -> v.wait.urgency != null }
        val top = pick { v -> v.wait.urgency == null && v.wait.blocking == true }
        val rest = groups.mapNotNull { g -> g.voci.filter { v -> v.wait.urgency == null && v.wait.blocking != true }.takeIf { it.isNotEmpty() }?.let { Gruppo(g.session, it) } }
        return Ordine(top, rest, urgent)
    }

    /**
     * Dalla master (app-riall-2-viste-16-11, direzione A scelta da Franz il 16/11): le stesse voci di «Per te» di ogni sessione, una
     * sessione per gruppo; prima quella che aspetta da più tempo, in fondo le voci senza sessione (la prima raccolta). Le voci già
     * risposte ([answered]) restano fuori, e un gruppo senza voci non c'è. La stessa regola di groupsOf in perTe.ts.
     */
    fun groupsOf(waits: List<WaitItem>, answered: Set<String> = emptySet()): List<Gruppo> {
        fun open(w: WaitItem) = (w.state ?: "open") == "open"
        val names = LinkedHashSet<String>()
        waits.forEach { w -> w.session?.takeIf { s -> s.isNotEmpty() && open(w) }?.let { s -> names += s } }
        val out = names.map { s -> Gruppo(s, voci(waits, s).filter { v -> v.key !in answered }) }.filter { g -> g.voci.isNotEmpty() }
            .sortedWith(compareBy<Gruppo> { g -> g.voci.minOf { v -> v.since } }.thenBy { g -> g.session.orEmpty() })
        val loose = waits.filter { w -> w.session.isNullOrEmpty() && open(w) }.map(::voceOf).filter { v -> v.key !in answered }.sortedWith(byOrder)
        return if (loose.isEmpty()) out else out + Gruppo(null, loose)
    }
}
