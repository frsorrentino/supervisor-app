package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState

/**
 * Il solo bottone pieno della scheda sessione (design 29/09) e dove va il testo scritto. Con una domanda che ha opzioni
 * il bottone pieno è la prima opzione, come sull'orologio, e «Invia» resta tonale (restyling 30/09).
 */
object PhonePrimary {
    enum class Button { OPTION, SEND, REOPEN, NONE }
    enum class Target { ANSWER_TEXT, PROMPT }

    fun button(s: Session, draft: String): Button = when {
        s.state == SessionState.GONE -> Button.REOPEN
        !s.question?.options.isNullOrEmpty() -> Button.OPTION
        draft.isNotBlank() -> Button.SEND
        else -> Button.NONE
    }

    /**
     * La domanda accetta solo le sue voci (app-note-supervisor-01-01): un permesso non ha «Type something.» e il PC rifiutava il testo. Il
     * campo resta scrivibile, «Invia» è spento e si legge perché; chiusa la domanda, il testo parte come messaggio.
     */
    fun locked(s: Session): Boolean = s.state != SessionState.GONE && s.question?.let { !VociAssenti.type(it) } == true

    /** Risposta libera se la domanda c'è ancora e la accetta, altrimenti prompt; null se non si può mandare. */
    fun target(s: Session, draft: String): Target? = when {
        draft.isBlank() -> null
        // Contratto 1.65: a una sessione chiusa si scrive lo stesso; il relay la riapre e consegna.
        s.state == SessionState.GONE -> Target.PROMPT
        locked(s) -> null
        s.question != null -> Target.ANSWER_TEXT
        else -> Target.PROMPT
    }

    /**
     * Il tasto della barra di scrittura (design 30/09, parti 1 e 7): come in Claude Code, Stop mentre la sessione lavora
     * e il campo è vuoto, e solo se il relay sa fermare (`ops` con «interrupt»); appena si scrive torna Invia. Invia è
     * tonale quando la prima opzione della domanda è il bottone pieno; una sessione chiusa ha solo Riapri. Spento con un testo che la
     * domanda non accetta ([locked]), salvo che vada a un'altra sessione ([elsewhere], «@nome testo» dalla master).
     */
    enum class Composer { SEND, SEND_TONAL, STOP, REOPEN, NONE }

    fun composer(s: Session, draft: String, ops: List<String>?, elsewhere: Boolean = false): Composer = when {
        s.state == SessionState.GONE && draft.isBlank() -> Composer.REOPEN
        draft.isNotBlank() && locked(s) && !elsewhere -> Composer.NONE
        draft.isNotBlank() -> if (button(s, draft) == Button.OPTION) Composer.SEND_TONAL else Composer.SEND
        (s.state == SessionState.BUSY || s.state == SessionState.AWAITING) && ops?.contains("interrupt") == true -> Composer.STOP
        else -> Composer.NONE
    }

    /**
     * Il prompt suggerito da mostrare sopra la barra (contratto 1.23): solo per una sessione ferma, senza domanda, con il
     * campo vuoto. Lo stato ottimistico dopo un invio mette la sessione al lavoro e così la pillola sparisce subito
     * (Franz, 01/10 14:57).
     */
    fun suggestion(s: Session, draft: String): String? =
        s.suggestion?.takeIf { it.isNotBlank() && s.state == SessionState.IDLE && s.question == null && draft.isBlank() }
}
