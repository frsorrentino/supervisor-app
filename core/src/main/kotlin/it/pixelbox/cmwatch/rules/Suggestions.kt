package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.Suggestion

/**
 * La scheda «Suggerimenti della master» (Franz 24/10 19:46, scheda A del mockup; contratto 1.84): al massimo tre, dal più
 * recente, senza quelli già toccati da questo dispositivo né quelli scaduti. Stessa regola di suggestions.ts.
 * Contratto 1.88 (la coda, Franz 26/10 20:44): prima per `rank` (assente o fuori 0-9 = 5), poi dalla più recente; fra le
 * tre al massimo due dello stesso tipo, ma se la coda non ha altro si riempie con le scartate.
 */
object Suggestions {
    const val MAX_SHOWN = 3
    /** Contratto 1.172: la nota «Heads up» che Claude Code scrive sopra il campo di una sessione, col suo rimedio. */
    const val HEADS_UP = "heads_up"
    /** I quattro del 1.84 e i sei della coda (documento suggerimenti-coda, §8.1), più le note del 1.172; un tipo fuori lista si mostra neutro. */
    val KINDS = listOf("recurring", "cleanup", "deadline", "quota", "choice", "followup", "unsaved", "waiting", "idea", "proposal", "observe", "reminder", HEADS_UP)
    fun known(kind: String) = kind in KINDS
    data class Visible(val shown: List<Suggestion>, val total: Int, val all: List<Suggestion> = shown)

    const val MAX_PER_KIND = 2

    private fun rank(s: Suggestion) = s.rank?.takeIf { it in 0..9 } ?: 5

    fun visible(state: State, done: Set<String>, now: Long): Visible {
        val all = state.suggestions.orEmpty().filter { it.id !in done && (it.expiresAt == null || it.expiresAt > now) }
            .sortedWith(compareBy<Suggestion> { rank(it) }.thenByDescending { it.at })
        val shown = mutableListOf<Suggestion>()
        for (s in all) if (shown.size < MAX_SHOWN && shown.count { it.kind == s.kind } < MAX_PER_KIND) shown += s
        for (s in all) if (shown.size < MAX_SHOWN && s !in shown) shown += s
        return Visible(all.filter { it in shown }, all.size, all)
    }

    /** I tasti di una `choice`: le sue 2-4 etichette; altrimenti nessuno, e la voce non si accetta ([accept]). */
    fun options(s: Suggestion): List<String> = s.options?.takeIf { s.kind == "choice" && it.size in 2..4 }.orEmpty()

    /**
     * Che cosa manda Accetta (app-suggerimento-scelta-24-12): su una scelta l'opzione selezionata, e senza niente, perché un accept senza
     * opzione lasciava {choice} nel prompt e il 22/12 un tocco solo ha cambiato due siti in produzione; sulle altre voci accept.
     */
    data class Accept(val action: String, val choice: String? = null)
    fun accept(s: Suggestion, picked: String?): Accept? =
        if (s.kind != "choice") Accept("accept") else picked?.takeIf { it in options(s) }?.let { Accept("choose", it) }

    /**
     * La fascia «Avvisi e suggerimenti» in cima alla home (app-avvisi-posizione-02-12, proposta B, la consigliata, 03/12): le voci della
     * scheda nel loro ordine, una aperta per intero coi tasti Accetta, Parliamone e Scarta, le altre in riga; un tocco su una riga la apre
     * lì. Aperta quella toccata finché c'è; se non c'è più (risposta, scaduta, tolta da un altro dispositivo) la prima.
     */
    fun bandOpen(v: Visible, tapped: String?): String? = v.shown.firstOrNull { it.id == tapped }?.id ?: v.shown.firstOrNull()?.id

    /** Di chi parla la voce: la sessione di una nota `heads_up`; le altre non ne hanno, e la riga dice il tipo. */
    fun who(s: Suggestion): String? = s.session?.trim()?.takeIf { s.kind == HEADS_UP && it.isNotEmpty() }

    /** Il rimedio che Accetta manda alla sessione di una nota `heads_up`, su una riga; null per le altre voci o se manca. */
    fun remedy(s: Suggestion): String? = s.remedy?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { s.kind == HEADS_UP && it.isNotEmpty() }

    /** Le voci oltre le prime tre, per «Altri N» in Bacheca, dove i suggerimenti si aprono da soli coi primi tre (proposte A e B). */
    fun others(v: Visible): Int = (v.total - v.shown.size).coerceAtLeast(0)

    /**
     * La sottosezione «Avvisi e suggerimenti» chiusa si riapre da sola per un avviso Heads up nuovo (app-avvisi-posizione-02-12, 03/12); un
     * suggerimento nuovo cambia solo il numero. [seen]: gli id delle note già viste su questo dispositivo. Torna se riaprire e gli id da
     * ricordare, le note di adesso: quelle uscite si dimenticano, così il ricordo non cresce.
     */
    data class BandSeen(val reopen: Boolean, val seen: Set<String>)

    /**
     * Le schede del carosello della sottosezione (app-avvisi-posizione-02-12, Franz 03/12 11:57, «i suggerimenti siano scorrevoli
     * orizzontalmente uno alla volta»): tutta la coda, prima gli avvisi Heads up e poi i suggerimenti, ognuno dal più recente.
     */
    fun carousel(all: List<Suggestion>): List<Suggestion> = all.sortedWith(compareBy<Suggestion> { it.kind != HEADS_UP }.thenByDescending { it.at })
    fun bandSeen(all: List<Suggestion>, seen: Set<String>): BandSeen {
        val heads = all.filter { it.kind == HEADS_UP }.map { it.id }.toSet()
        return BandSeen(heads.any { it !in seen }, heads)
    }
}
