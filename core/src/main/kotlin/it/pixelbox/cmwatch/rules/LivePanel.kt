package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State
import kotlinx.serialization.Serializable

/**
 * La pillola della live aperta (variante B2, scelta da Franz l'08/10 alle 21:47): una riga per sessione, chi, che cosa fa
 * o che cosa ha fatto, e da quanto o a che ora. Prima chi chiede, poi chi lavora, poi le ferme; senza le chiuse.
 */
object LivePanel {
    @Serializable enum class Kind { ASKING, WORKING, STILL }
    /** Viaggia anche verso il watch, nella scheda della live tranquilla (Franz, 10/10 10:50). */
    @Serializable data class Row(
        val name: String, val kind: Kind, val what: String? = null, val minutes: Int? = null, val at: Long? = null,
        /**
         * app-parole-pensiero-25-12: l'inizio del turno di chi lavora senza un passo. La parola la calcola chi disegna ([Pensiero]): messa
         * qui, cambierebbe la scheda ogni 20 secondi e il telefono la rimanderebbe all'orologio ogni volta.
         */
        val turn: Long? = null,
    )

    fun rows(state: State, now: Long): List<Row> = state.sessions.filter { it.state != SessionState.GONE }.map { s ->
        when {
            s.question != null -> Row(s.name, Kind.ASKING, s.question.text, null, s.question.askedAt)
            s.state == SessionState.BUSY || s.state == SessionState.AWAITING -> {
                val what = s.toolNote?.takeIf { it.isNotBlank() }
                val turn = s.turnStarted ?: s.since
                Row(s.name, Kind.WORKING, what, ((now - turn) / 60).coerceAtLeast(0).toInt(), null, turn.takeIf { what == null })
            }
            else -> Row(s.name, Kind.STILL, s.outcome?.short, null, s.outcome?.at ?: s.since)
        }
    }.sortedBy { it.kind.ordinal }
}
