package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State

/** Cosa fare quando arriva un nuovo /state (sveglia FCM o stream): notifiche solo per ciò che è cambiato, poi tile e complication. */
object Wake {
    /** STOPPED: contratto 1.68, la sessione è ferma per Franz (needs_you o turno bloccante). */
    enum class NotifyKind { QUESTION, OUTCOME, GONE, QUOTA, STOPPED }

    sealed class Action {
        data class Notify(val kind: NotifyKind, val session: String?) : Action()
        /** La domanda di questa sessione è sparita (risposta dal terminale, dal telefono o dal polso): via la sua notifica. */
        data class CloseQuestion(val session: String) : Action()
        data object RefreshTile : Action()
        data object RefreshComplications : Action()
    }

    fun plan(prev: State?, cur: State, quotaThreshold: Int = 95): List<Action> {
        val out = ArrayList<Action>()
        val before = prev?.sessions?.associateBy { it.name }.orEmpty()
        for (s in cur.sessions) {
            val p = before[s.name]
            // Contratto 1.181: il conto alla rovescia può comparire dopo la domanda, e allora si avvisa di nuovo.
            s.question?.let { q -> if (p?.question?.id != q.id || q.urgent && !p.question.urgent) out += Action.Notify(NotifyKind.QUESTION, s.name) }
            s.outcome?.let { o -> if (s.followed && p?.outcome?.at != o.at) out += Action.Notify(NotifyKind.OUTCOME, s.name) }
            // 1.68: quando compare o cambia; all'avvio (nessuno stato prima) no, ci sono i promemoria del relay.
            StrongAlert.stop(s)?.let { st -> if (p != null && StrongAlert.stop(p) != st) out += Action.Notify(NotifyKind.STOPPED, s.name) }
            if (s.state == SessionState.GONE && p != null && p.state != SessionState.GONE) out += Action.Notify(NotifyKind.GONE, s.name)
        }
        // Risposta data altrove (Franz, 14/09 22:10): la domanda non c'è più, e la notifica non deve restare aperta.
        for (p in before.values) if (p.question != null && cur.sessions.firstOrNull { it.name == p.name }?.question == null) out += Action.CloseQuestion(p.name)
        val names = cur.sessions.map { it.name }.toSet()
        for (p in before.values) if (p.name !in names && p.state != SessionState.GONE) out += Action.Notify(NotifyKind.GONE, p.name)
        for ((account, q) in cur.quota) {
            val hot = maxOf(q.h5 ?: 0, q.w7 ?: 0) >= quotaThreshold
            val was = prev?.quota?.get(account)?.let { maxOf(it.h5 ?: 0, it.w7 ?: 0) >= quotaThreshold } ?: false
            if (hot && !was) out += Action.Notify(NotifyKind.QUOTA, account)
        }
        out += Action.RefreshTile
        out += Action.RefreshComplications
        return out
    }
}
