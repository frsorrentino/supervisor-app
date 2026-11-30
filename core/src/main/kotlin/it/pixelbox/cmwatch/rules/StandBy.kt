package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Commitment

/**
 * app-standby-per-te-26-11 (Franz 26/11 20:26 dal telefono: poter mettere in stand by i lavori fermi per scelta, perché escano da «Per te»;
 * contratto 1.163). Il tasto «Stand by» della carta di una voce mette da parte il suo compito: il relay lo toglie
 * dalle attese e dalle decisioni e lo segna in `commitments[].paused.waits` = standby. L'app elenca questi compiti in fondo a «Per te», in
 * «In stand by», chiuso di base, ognuno con «Riprendi» (op `standby` con `on` false), che lo rimette in «Per te». Il più recente in cima:
 * chi ha appena messo da parte qualcosa per sbaglio lo ritrova subito. [gone]: quelli appena ripresi da qui, fuori finché lo stato non lo dice.
 */
object StandBy {
    /** Un compito in stand by: il titolo breve se c'è, la sessione, da quando (epoch in secondi). */
    data class Item(val task: String, val title: String, val session: String?, val since: Long)

    /** Il valore di `paused.waits` di un compito messo da parte (contratto 1.163). */
    const val WAITS = "standby"

    fun items(commitments: List<Commitment>?, gone: Set<String> = emptySet()): List<Item> =
        commitments.orEmpty().filter { c -> c.paused?.waits == WAITS && c.task !in gone }
            .map { c -> Item(c.task, c.short?.trim()?.takeIf { s -> s.isNotEmpty() } ?: c.title, c.session, c.paused?.at ?: 0L) }
            .sortedWith(compareByDescending<Item> { it.since }.thenBy { it.task })

    /** «Riprendi» c'è solo se il relay conosce l'op (contratto 1.163): con un relay di prima l'elenco non ha tasti che non fanno niente. */
    fun canResume(ops: List<String>?): Boolean = ops?.contains("standby") == true
}
