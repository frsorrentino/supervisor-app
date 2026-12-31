package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState

/**
 * Il pannello di chiusura di una sessione (Franz, 08/10 18:06-18:29, variante A): la pagina non sparisce più. Dopo /exit
 * un pannello sopra la pagina dice che si sta chiudendo, con i passi veri (consegnato, confermato dal PC); poi che è chiusa
 * e a che ora, con «Riapri» e «Torna alla home», e dopo [CLOSED_SHOW_MS] si torna alla home. Gli stessi valori nella web.
 */
object CloseSplash {
    /** Quanto resta il pannello «è chiusa» prima del ritorno alla home. */
    const val CLOSED_SHOW_MS = 3_000L
    /** Oltre questi secondi senza conferma il pannello dice che ci sta mettendo più del solito. */
    const val SLOW_S = 20L
    /**
     * Contratto 1.120: «Chiudi comunque» si chiude a fine turno o entro 180 s; «più del solito» solo dopo. app-chiudi-subito-02-12
     * (contratto 1.170): il tetto vero è `closing.deadline` del relay (close.save_timeout_s della configurazione); 180 resta per chi non la dà.
     */
    const val FORCE_S = 180L
    /** I motivi per cui il relay arma una chiusura (`close` con when after o force): mai una attaccata o che non gira. */
    val ARMABLE = setOf("busy", "question", "background")
    /**
     * Contratto 1.169: un `close_failed` conta per la chiusura chiesta da qui se non è più vecchio della richiesta, con questi secondi
     * di tolleranza fra l'orologio del PC e quello del dispositivo. Quello di un tentativo di prima resta nello stato finché il relay
     * non prende la richiesta nuova.
     */
    const val SKEW_S = 5L

    /**
     * La chiusura chiesta da qui: quale sessione, quando, con quale comando; [refused] è il motivo del rifiuto del relay, già
     * in chiaro (app-chiudi-esito-04-11), e [armable] se si può chiudere quando finisce o comunque (contratto 1.120);
     * [force]: la chiusura è un «Chiudi comunque». [deadline]: l'ultima `closing.deadline` vista per questa chiusura (epoch s), che resta
     * quando `closing` sparisce (app-chiudi-subito-02-12).
     */
    data class Leaving(val name: String, val sentAt: Long, val cmd: String?, val refused: String? = null, val armable: Boolean = false, val force: Boolean = false, val save: Boolean = false, val deadline: Long? = null)

    /** Quanti secondi ha una chiusura armata dalla richiesta: da `closing.deadline` ([s] o quella tenuta in [l]), se no [FORCE_S]. */
    fun cap(s: Session?, l: Leaving): Long = (s?.closing?.deadline ?: l.deadline)?.let { (it - l.sentAt).coerceAtLeast(0) } ?: FORCE_S

    /** La `closing.deadline` da tenere in [l]: quella della sessione se c'è ed è nuova, altrimenti null (niente da cambiare). */
    fun deadlineToKeep(s: Session?, l: Leaving?): Long? = s?.closing?.deadline?.takeIf { l != null && s.name == l.name && it != l.deadline }

    sealed interface Phase {
        /** Contratto 1.155: [save] = «Salva e chiudi»; [step] "save" scrive il passaggio di consegne, "exit" la chiude. */
        data class Closing(val name: String, val sentAt: Long, val delivered: Boolean, val slow: Boolean, val force: Boolean = false, val save: Boolean = false, val step: String? = null) : Phase
        /** Contratto 1.155: [handoff] e [file] = chiusa col passaggio di consegne, [reason] = il salvataggio è scaduto. */
        data class Closed(val name: String, val at: Long, val byMe: Boolean, val save: Boolean = false, val handoff: Boolean = false, val file: String? = null, val reason: String? = null) : Phase
        /**
         * [late] (contratto 1.169): una chiusura armata presa dal PC, ancora viva oltre la scadenza senza `closing` e senza un motivo
         * del relay; [why] è vuoto e il pannello dice che la chiusura non è riuscita.
         */
        data class Refused(val name: String, val why: String, val armable: Boolean = false, val late: Boolean = false) : Phase
    }

    /**
     * La fase per la pagina di [name]; null = niente pannello. [lastSeen] è la sessione com'era l'ultima volta nello stato,
     * per l'ora di chiusura quando non c'è più; [delivered] dice se il PC ha risposto al comando di chiusura.
     * Chiusa per conto suo ma ancora nello stato resta una pagina con «Riapri» (03/10 19:57): il pannello arriva solo
     * quando esce dallo stato. [watched]: chi guarda l'ha vista viva, o l'ha chiusa lui, in questa visita ([Watched]); se no «è chiusa»
     * non si mostra (app-riapre-chiusa-31-12).
     */
    fun of(name: String, sessions: List<Session>, leaving: Leaving?, lastSeen: Session?, now: Long, delivered: Boolean = false, watched: Boolean = true): Phase? {
        val s = sessions.firstOrNull { it.name == name }
        val mine = leaving?.name == name
        // Per una gone `since` è l'ultimo avvistamento, cioè quando si è chiusa; per una viva no: allora vale adesso.
        val at = s?.since ?: lastSeen?.takeIf { it.state == SessionState.GONE }?.since ?: now
        val save = mine && leaving!!.save
        fun done(x: Session?, byMe: Boolean): Phase {
            val c = x?.takeIf { it.state == SessionState.GONE }?.closed
            return Phase.Closed(name, at, byMe, save, handoff = c?.handoff == true, file = c?.file, reason = c?.reason)
        }
        return when {
            s == null -> if (watched) done(lastSeen, mine) else null
            s.state == SessionState.GONE -> if (mine && watched) done(s, true) else null
            // Il Chiudi dà sempre un esito (Franz, 04/11): rifiutata, il pannello dice perché finché non lo togli.
            mine && leaving!!.refused != null -> Phase.Refused(name, leaving.refused!!, leaving.armable)
            // Dal vivo 08/10 19:29: dopo /exit Claude Code può chiedere cosa fare dei lavori in background; il pannello non
            // copre la domanda, e torna quando è risposta.
            mine && s.question != null -> null
            mine -> failed(s, leaving!!, now, delivered) ?: run {
                val step = if (save) s.closing?.mode?.takeIf { it == "save" || it == "exit" } else null
                Phase.Closing(name, leaving.sentAt, delivered, slow = now - leaving.sentAt >= (if (leaving.force || save) cap(s, leaving) + SLOW_S else SLOW_S), force = leaving.force, save = save, step = step)
            }
            else -> null
        }
    }

    /**
     * Le sessioni che chi guarda ha visto vive in questa visita (app-riapre-chiusa-31-12, Franz 31/12 18:20: riaperta dopo ore, si vedeva
     * ancora la schermata di chiusura). Una visita va da quando l'app torna a schermo a quando non si vede più; contano solo gli stati
     * ricevuti nel mezzo, perché alla riapertura la copia salvata dà ancora per viva una sessione chiusa da ore. Come Watched nella web.
     */
    class Watched {
        private val names = mutableSetOf<String>()
        private var from: Long? = null
        fun start(now: Long) { from = now; names.clear() }
        fun stop() { from = null; names.clear() }
        /** È arrivato uno stato in questa visita: solo allora si sa che una sessione non c'è più. */
        fun informed(receivedAt: Long?): Boolean = from?.let { f -> receivedAt != null && receivedAt >= f } == true
        /** Le sessioni vive nello stato ricevuto a [receivedAt]. */
        fun seen(alive: List<String>, receivedAt: Long?) { if (informed(receivedAt)) names += alive }
        /** Appena nata da qui: lo stato non la conosce ancora. */
        fun touch(name: String) { if (from != null) names += name }
        fun has(name: String, leaving: Leaving?): Boolean = name in names || (leaving?.name == name && from?.let { f -> leaving.sentAt >= f } == true)
    }

    /**
     * La sessione aperta è finita mentre non si guardava: si va dritti alla home. Una chiusa ancora nello stato ci va solo se era viva
     * quando è stata aperta ([openedAlive]): dal menu «Chiuse» la si apre apposta per leggerla.
     */
    fun goesHome(s: Session?, informed: Boolean, watched: Boolean, openedAlive: Boolean): Boolean =
        informed && !watched && (s == null || (s.state == SessionState.GONE && openedAlive))

    /**
     * Contratto 1.169 (issue #5 di supervisor, app-chiusura-esito-02-12): la chiusura chiesta da qui non è riuscita, e il pannello lo
     * dice invece di restare su «Salvo». Col motivo del relay (`close_failed`, mai insieme a `closing`) se è di questa richiesta
     * ([SKEW_S]). Senza motivo, quando il PC ha preso una chiusura armata («Salva e chiudi» o «Chiudi comunque») e oltre la sua
     * scadenza, [FORCE_S] più [SLOW_S], la sessione è viva e senza `closing`: un relay prima della 0.8.232, o un motivo già scaduto.
     */
    private fun failed(s: Session, l: Leaving, now: Long, delivered: Boolean): Phase.Refused? {
        if (s.closing != null) return null
        s.closeFailed?.takeIf { f -> f.at >= l.sentAt - SKEW_S && f.reason.isNotBlank() }?.let { f -> return Phase.Refused(s.name, f.reason.trim()) }
        return Phase.Refused(s.name, "", late = true).takeIf { delivered && (l.save || l.force) && now - l.sentAt >= cap(null, l) + SLOW_S }
    }

    /** Una riga «<nome> not closed: <motivo>» del relay (op close e /exit); [kind] è la chiave di `blocked_by`, null se nuova. */
    data class Refusal(val name: String, val kind: String?, val reason: String) {
        /** Contratto 1.120: si può chiudere quando finisce o comunque. */
        val armable get() = kind in ARMABLE
    }

    /** «<nome> non chiusa: <motivo>» (relay 0.8.196, in italiano) e «<nome> not closed: <motivo>» (relay di prima). */
    private val NOT_CLOSED = Regex("""(?:^|\s)(\S+) (?:non chiusa|not closed): (.+)$""")

    /**
     * Il motivo del relay come una delle chiavi di `close_preview.blocked_by`; null se non lo riconosce. Come la web. In italiano
     * dalla 0.8.196 (app-chiudi-scheda-20-11), in inglese prima: il sottofondo per primo, perché «c'è un lavoro in sottofondo»
     * dice anche «lavoro».
     */
    fun refusalKind(reason: String): String? = when {
        reason.contains("background", ignoreCase = true) || reason.contains("sottofondo", ignoreCase = true) -> "background"
        reason.contains("question", ignoreCase = true) || reason.contains("domanda", ignoreCase = true) -> "question"
        reason.contains("working", ignoreCase = true) || reason.contains("busy", ignoreCase = true) || reason.contains("lavorando", ignoreCase = true) -> "busy"
        reason.contains("not running", ignoreCase = true) || reason.contains("non è in esecuzione", ignoreCase = true) -> "gone"
        Regex("attached|terminal|open at the PC", RegexOption.IGNORE_CASE).containsMatchIn(reason) -> "attached"
        else -> null
    }

    /** Le sessioni che il relay non ha chiuso, dal testo del risultato. */
    fun refusals(text: String): List<Refusal> = text.lines().mapNotNull { l ->
        NOT_CLOSED.find(l.trim())?.let { m -> Refusal(m.groupValues[1], refusalKind(m.groupValues[2]), m.groupValues[2]) }
    }
}
