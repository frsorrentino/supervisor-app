package it.pixelbox.cmwatch.wear

import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.rules.PhonePrimary

/**
 * Dove va il testo scritto o dettato al polso (app-orologio-domanda-01-01): tastiera, dettatura e risposta nell'avviso passano da qui.
 * La regola è quella del telefono ([PhonePrimary.target]): null se la domanda aperta accetta solo le sue voci, e allora il testo non si
 * manda e si dice. Dopo «Parliamone» ([forcePrompt]) la domanda risulta ancora aperta per un attimo, ma il testo è un messaggio.
 */
object TextRoute {
    fun textTarget(session: Session?, text: String, forcePrompt: Boolean = false): PhonePrimary.Target? =
        if (forcePrompt || session == null) PhonePrimary.Target.PROMPT else PhonePrimary.target(session, text)
}
