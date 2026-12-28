package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Event
import it.pixelbox.cmwatch.contract.Urgency

/**
 * app-schede-urgenti-28-12 (contratto 1.193; Franz 28/12 alle 20:03 via master, disegno idea-6): una scheda può essere urgente per tre
 * motivi soli, una falla aperta, un sito fermo, una scadenza entro oggi, e sta in cima a «Per te» con una riga in parole semplici. Chi
 * chiede lo scrive; qui non si deduce niente. La stessa regola di web/src/lib/urgenti.ts, coi casi di urgenti-cases.json.
 */
object Urgenti {
    /** Un motivo che questa versione non conosce resta urgente, con l'icona generica. */
    enum class Reason(val key: String) { FALLA("falla"), FERMO("fermo"), SCADENZA("scadenza"), ALTRO("altro") }
    fun reasonOf(u: Urgency): Reason = Reason.entries.firstOrNull { it.key == u.reason } ?: Reason.ALTRO

    /**
     * Bacheca parte chiusa: con un'urgente non ancora vista si mostra aperta, se no la scheda in cima non si vedrebbe. L'ordine salvato non
     * cambia. Chiusa a mano resta chiusa fino alla prossima (la regola di «Per te», [Riquadri], con le sole urgenti: [BOX]).
     */
    const val BOX = "·bacheca-urgenti"
    fun withUrgent(cats: List<HomeCats.Cat>, urgent: Boolean): List<HomeCats.Cat> =
        if (urgent) cats.map { c -> if (c.id == "you" && !c.open) c.copy(open = true) else c } else cats

    /** Il nome del tasto: il numero davanti ha senso solo fra più risposte, e un ok consigliato è una sola («Approva», non «1 · Approva»). */
    fun mainLabel(v: PerTe.Voce): String = v.main?.label.orEmpty().let { l ->
        if (v.wait.actions.orEmpty().count { TiAspetta.lookOf(it) == TiAspetta.Look.OPTION } == 1) l.removePrefix("1 · ") else l
    }

    enum class Span(val key: String) { MIN("min"), HOUR("h"), DAY("g") }
    data class OpenFor(val n: Long, val unit: Span)

    /** Da quanto è aperta, a parole: le ore fino a due giorni («30 ore» dice più di «1 giorno»), poi i giorni. */
    fun openFor(seconds: Long): OpenFor = when {
        seconds < 3_600 -> OpenFor(maxOf(1, seconds / 60), Span.MIN)
        seconds < 172_800 -> OpenFor(seconds / 3_600, Span.HOUR)
        else -> OpenFor(seconds / 86_400, Span.DAY)
    }

    enum class Undo(val key: String) { YES("si"), PARTLY("in-parte"), NO("no") }
    /** Se si annulla, accanto al consiglio di fare qualcosa; con «non approvare», o senza consiglio, niente. */
    fun undoOf(a: PerTe.Advice?, undo: String?): Undo? = if (a == null || a.approve == false) null else Undo.entries.firstOrNull { it.key == undo }

    /** La riga semplice dell'avviso di una scheda urgente, senza segreti; null = un avviso come gli altri. */
    fun noticeOf(e: Event): String? = e.urgency?.takeIf { e.urgent }?.let { u -> Emoji.strip(e.preview?.body?.takeIf { it.isNotBlank() } ?: u.meanwhile) }?.takeIf { it.isNotBlank() }
}
