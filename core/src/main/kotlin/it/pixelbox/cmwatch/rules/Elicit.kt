package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ElicitField
import it.pixelbox.cmwatch.contract.Elicitation
import it.pixelbox.cmwatch.contract.Question
import it.pixelbox.cmwatch.contract.State
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/**
 * Contratto 1.83 (lavoro mcp-elicitation-lavoro-24-10, approvato da Franz): le domande dei server MCP sul telefono. Una
 * scheda per domanda aperta; il modulo si compila qui e parte con l'op `elicit`. I valori del modulo stanno come testo
 * (choice = il value, boolean = "true"/"false", numeri come digitati) e diventano JSON solo all'invio. Il relay ricontrolla
 * tutto: qui si ferma solo l'invio che sarebbe rifiutato di sicuro, senza riempire nulla da solo.
 */
object Elicit {
    sealed interface Problem {
        data object Required : Problem
        data class Length(val min: Int?, val max: Int?) : Problem
        data object NotNumber : Problem
        data object NotWhole : Problem
        data class Range(val min: Double?, val max: Double?) : Problem
        data object NotOption : Problem
    }

    /** Contratto 1.200: nessuno ha risposto in tempo e la domanda è rimasta aperta nel terminale; `expires_at` non è più un conto. */
    fun inTerminal(e: Elicitation): Boolean = e.where == "terminal"

    /** Le domande ancora aperte: fino a `expires_at`, o finché il relay le manda se sono rimaste nel terminale. */
    fun open(state: State?, now: Long): List<Elicitation> = state?.elicitations.orEmpty().filter { inTerminal(it) || it.expiresAt > now }

    /** Contratto 1.200: la domanda che copre questo permesso, se la sua scheda c'è. */
    fun coverer(q: Question, open: List<Elicitation>): Elicitation? = q.coveredBy?.id?.let { id -> open.firstOrNull { it.id == id } }

    /**
     * Gli avvisi da togliere: la loro domanda non è più nello stato (risposta, ritirata, sessione chiusa). [shown]: id della domanda e ora
     * dell'evento. Un relay senza l'`attention_closed` di queste domande non lo dice, quindi si
     * guarda a ogni stato; uno scritto prima della domanda, o insieme, non conta.
     */
    fun alertsToClose(shown: Map<String, Long>, state: State): Set<String> {
        val open = state.elicitations.mapTo(mutableSetOf()) { it.id }
        return shown.filter { (id, at) -> id !in open && state.ts > at + ALERT_GRACE_S }.keys
    }
    private const val ALERT_GRACE_S = 10
    /** Il nome dell'avviso sul telefono di questa domanda. */
    fun alertTag(ref: String): String = "elicit-$ref"

    /** Un rifiuto dell'op `elicit`: i due del contratto 1.200, un altro (senza l'id della domanda), o nessuna risposta dal PC. */
    sealed interface Refusal {
        data class NotTaken(val why: String) : Refusal
        data object Covered : Refusal
        data object NoAnswer : Refusal
        data class Other(val text: String) : Refusal
    }

    private val NOT_TAKEN = Regex("^the terminal did not take the answer \\((.*)\\), the question is still open$", RegexOption.DOT_MATCHES_ALL)

    fun refusal(id: String, text: String?): Refusal {
        val s = text?.removePrefix("$id: ") ?: return Refusal.NoAnswer
        if (s.startsWith("another question covers it in the terminal")) return Refusal.Covered
        return NOT_TAKEN.find(s)?.let { Refusal.NotTaken(it.groupValues[1]) } ?: Refusal.Other(s)
    }

    /** Il valore di partenza: il `default` del server, se c'è; mai inventato. */
    fun initial(f: ElicitField): String? = (f.defaultValue as? JsonPrimitive)?.let { p -> p.booleanOrNull?.toString() ?: p.contentOrNull }

    /** Cosa non va nel valore di un campo; null = va bene (vuoto e facoltativo va bene). */
    fun problem(f: ElicitField, v: String?): Problem? {
        val x = v?.trim().orEmpty()
        if (x.isEmpty()) return if (f.required) Problem.Required else null
        return when (f.kind) {
            "choice" -> if (f.options.orEmpty().none { it.value == x }) Problem.NotOption else null
            "boolean" -> if (x != "true" && x != "false") Problem.NotOption else null
            "text" -> if ((f.minLength != null && x.length < f.minLength) || (f.maxLength != null && x.length > f.maxLength)) Problem.Length(f.minLength, f.maxLength) else null
            "number", "integer" -> {
                val n = x.replace(',', '.').toDoubleOrNull() ?: return Problem.NotNumber
                when {
                    f.kind == "integer" && n != Math.floor(n) -> Problem.NotWhole
                    (f.min != null && n < f.min) || (f.max != null && n > f.max) -> Problem.Range(f.min, f.max)
                    else -> null
                }
            }
            else -> null
        }
    }

    /** Si può mandare: ogni campo senza problemi. */
    fun ready(e: Elicitation, values: Map<String, String?>): Boolean = e.fields.orEmpty().all { problem(it, values[it.key]) == null }

    /** Il `content` dell'op `elicit`: i campi compilati, con il tipo giusto (numeri come numeri, sì/no come booleani). */
    fun content(e: Elicitation, values: Map<String, String?>): JsonObject = buildJsonObject {
        e.fields.orEmpty().forEach { f ->
            val x = values[f.key]?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
            when (f.kind) {
                "boolean" -> put(f.key, x == "true")
                "integer" -> x.replace(',', '.').toDoubleOrNull()?.let { put(f.key, it.toLong()) }
                "number" -> x.replace(',', '.').toDoubleOrNull()?.let { n -> if (n == Math.floor(n) && Math.abs(n) < 1e15) put(f.key, n.toLong()) else put(f.key, n) }
                else -> put(f.key, x)
            }
        }
    }
}
