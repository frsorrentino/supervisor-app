package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State

/**
 * app-richiesta-in-vista-22-12 (Franz 22/12 17:34: «c'era una richiesta di impronta sul telefono ma non era in evidenza perché era nel
 * transcript in corso»). Una richiesta aperta nella chat si vedeva solo come numero sulla scheda «Per te», chiusa. Adesso resta sopra il
 * campo finché è aperta. Gemello di inVista.ts.
 */
object InVista {
    enum class Kind { QUESTION, NEEDS_YOU, OK, CHOICE }

    data class Item(val kind: Kind, val text: String, val since: Long, val expiresAt: Long?, val wid: String?, val done: AttentionQueue.Done?)

    private fun needs(s: Session) = s.needsYou?.takeIf { s.state != SessionState.GONE && it.reason.isNotBlank() }

    private fun asks(s: Session) = s.question?.takeIf { s.state != SessionState.GONE }

    /** Il conto alla rovescia di una domanda che Claude Code blocca da solo (1.181): minuti e secondi, mai sotto zero. */
    fun countdown(at: Long, now: Long): String = maxOf(0L, at - now).let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" }

    /** Quello che la sessione `name` aspetta dalla persona: la domanda aperta, poi needs-you, poi le schede ok e scelta dei suoi compiti, dalla più vecchia. */
    fun pinned(st: State, name: String): List<Item> {
        val s = st.sessions.firstOrNull { it.name == name }?.takeIf { it.state != SessionState.GONE } ?: return emptyList()
        val jobs = st.commitments.orEmpty().filter { it.session == name }.associateBy { it.task }
        val cards = st.approvals.filter { it.task in jobs }.sortedBy { it.requestedAt }.map { a ->
            Item(if (Approvals.choices(a).isNotEmpty()) Kind.CHOICE else Kind.OK, jobs[a.task]?.short?.trim()?.takeIf { it.isNotEmpty() } ?: a.title, a.requestedAt, null, a.wid, null)
        }
        return listOfNotNull(asks(s)?.let { Item(Kind.QUESTION, it.approves ?: it.text, it.askedAt, it.expiresAt, null, null) }, needs(s)?.let { Item(Kind.NEEDS_YOU, it.reason, it.at, it.expiresAt, null, AttentionQueue.Done("needs_you", name)) }) + cards
    }

    /** Ad app aperta avvisa con suono e vibrazione solo una richiesta needs-you o una domanda col conto alla rovescia (1.181), e non con la persona al PC su quella sessione (1.62), salvo una urgente. */
    fun alertsInForeground(kind: Wake.NotifyKind, s: Session?): Boolean =
        urgent(kind, s) || kind == Wake.NotifyKind.STOPPED && s != null && needs(s) != null && !s.atPc

    /** Contratto 1.180 e 1.181: una richiesta da fare adesso, che scade in un minuto o due. Suona sempre: anche al PC, anche con l'orologio al polso. */
    fun urgent(kind: Wake.NotifyKind, s: Session?): Boolean = when (kind) {
        Wake.NotifyKind.STOPPED -> s?.let(::needs)?.urgent == true
        Wake.NotifyKind.QUESTION -> s?.let(::asks)?.urgent == true
        else -> false
    }
}
