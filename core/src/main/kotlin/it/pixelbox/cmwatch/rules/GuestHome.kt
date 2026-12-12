package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Guest
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State
import java.text.Normalizer

/**
 * Contratto 1.177 (app-ospite-12-12): la home dell'ospite, «Pratiche» a elenco (bozza `home-a-elenco.png`). Una riga per cartella,
 * dai progetti e dalle sessioni del suo canale, dalla più recente. Gemello di `web/src/lib/guestHome.ts`.
 */
object GuestHome {
    enum class Kind { ASKING, WORKING, IDLE, CLOSED }

    /** `path` assoluto se il relay lo conosce, altrimenti il `project` relativo della sessione; `line` = domanda, lavoro o esito. */
    data class Pratica(val name: String, val path: String, val session: String?, val kind: Kind, val line: String?, val at: Long)

    enum class Block { EXPIRED, AT_CAP }

    private fun live(s: Session) = s.state != SessionState.GONE

    private fun kindOf(s: Session?): Kind = when {
        s == null || !live(s) -> Kind.CLOSED
        s.question != null -> Kind.ASKING
        s.state == SessionState.BUSY -> Kind.WORKING
        else -> Kind.IDLE
    }

    private fun lineOf(s: Session?): String? = s?.takeIf(::live)?.let { it.question?.text ?: it.toolNote ?: it.outcome?.short }
        ?: s?.outcome?.short

    fun pratiche(state: State): List<Pratica> {
        val sessions = state.sessions
        val used = mutableSetOf<String>()
        val fromProjects = state.projects.map { p ->
            val s = sessions.filter { p.path.endsWith("/" + it.project) }.let { m -> m.firstOrNull(::live) ?: m.firstOrNull() }
            s?.let { used += it.id }
            Pratica(p.name, p.path, s?.takeIf(::live)?.name, kindOf(s), lineOf(s), maxOf(p.lastUsed ?: 0, s?.since ?: 0))
        }
        val alone = sessions.filter { it.id !in used && live(it) }.map { s ->
            Pratica(s.project.substringAfterLast('/'), s.project, s.name, kindOf(s), lineOf(s), s.since)
        }
        return (fromProjects + alone).sortedByDescending { it.at }
    }

    /** «Per te»: le sessioni aperte con una domanda, dalla più recente. */
    fun perTe(state: State): List<Session> = state.sessions.filter { live(it) && it.question != null }.sortedByDescending { it.since }

    private fun fold(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

    fun filter(list: List<Pratica>, q: String): List<Pratica> = fold(q.trim()).let { k -> if (k.isEmpty()) list else list.filter { fold(it.name).contains(k) } }

    /** Perché l'ospite non può scrivere né aprire: accesso scaduto, o tetto raggiunto con «si ferma» (il relay lo dice con `at_cap`). */
    fun block(g: Guest?): Block? = when {
        g == null -> null
        g.expired -> Block.EXPIRED
        g.usage.atCap -> Block.AT_CAP
        else -> null
    }
}
