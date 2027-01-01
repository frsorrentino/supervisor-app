package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.contract.Elicitation
import it.pixelbox.cmwatch.contract.Question
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.rules.Elicit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Le risposte alle domande MCP in viaggio (app-domanda-terminale-01-01, contratto 1.200), una sola memoria per la home, la chat e «Ti
 * aspettano»: la stessa domanda si può aprire da più posti. Come elicits.svelte.ts. Una domanda rimasta nel terminale tiene la scheda
 * mentre il relay scrive (fino a 20 s), e un rifiuto si legge lì coi valori scritti; una che aspetta ancora sparisce subito, come prima.
 * [send] torna null se il PC non risponde; [told] dice l'esito (preso, o il testo di un rifiuto che la scheda non mostra già).
 */
class ElicitAnswers(
    private val scope: CoroutineScope, private val state: Flow<State?>,
    private val send: suspend (Elicitation, String, Map<String, String?>) -> CmdResult?,
    private val told: (Elicitation, CmdResult?) -> Unit,
) {
    private enum class Step { SENDING, DONE }
    private val steps = mutableStateMapOf<String, Step>()
    private val refusals = mutableStateMapOf<String, Elicit.Refusal>()

    fun sending(id: String): Boolean = steps[id] == Step.SENDING
    fun refused(id: String): Elicit.Refusal? = refusals[id]

    /** Le domande che si vedono adesso. */
    fun visible(state: State?, now: Long): List<Elicitation> =
        Elicit.open(state, now).filter { e -> steps[e.id].let { it == null || (it == Step.SENDING && Elicit.inTerminal(e)) } }

    /** Un secondo tocco mentre la risposta viaggia non manda niente. */
    fun answer(e: Elicitation, action: String, values: Map<String, String?>) {
        if (steps[e.id] != null) return
        steps[e.id] = Step.SENDING
        refusals.remove(e.id)
        scope.launch {
            val r = runCatching { send(e, action, values) }.getOrNull()
            if (r?.ok == true) steps[e.id] = Step.DONE
            else { refusals[e.id] = Elicit.refusal(e.id, r?.text); steps.remove(e.id) }
            told(e, r)
        }
    }

    /** La domanda che copre il permesso [q], se la sua scheda c'è. */
    @Composable fun coverer(q: Question, now: Long): Elicitation? {
        if (q.coveredBy?.id == null) return null
        val st by state.collectAsState(null)
        return Elicit.coverer(q, visible(st, now))
    }
}

/** Fuori dall'app (i provini) null: la scheda non sa di risposte in viaggio. */
val LocalElicits = staticCompositionLocalOf<ElicitAnswers?> { null }
