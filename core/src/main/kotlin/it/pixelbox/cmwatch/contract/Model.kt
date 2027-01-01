package it.pixelbox.cmwatch.contract

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class SessionState {
    @SerialName("waiting") WAITING, @SerialName("busy") BUSY, @SerialName("idle") IDLE,
    @SerialName("awaiting") AWAITING, @SerialName("gone") GONE;

    /**
     * La regola unica di «al lavoro» (app-awaiting-uniforme-15-11, seguito della segnalazione di Franz del 15/11 07:58 su una sessione): il relay dà
     * AWAITING prima di BUSY quando Franz ha scritto alla sessione, e da lì il turno è suo. Chi lavora e intanto aspetta Franz (domanda,
     * needs_you) è ferma: lo decide chi chiama, con `waitingSince`. Lo stesso in contract.ts (`atWork`).
     */
    val atWork: Boolean get() = this == BUSY || this == AWAITING
}

@Serializable
enum class QuestionKind { @SerialName("permission") PERMISSION, @SerialName("ask") ASK, @SerialName("plan") PLAN }

@Serializable
enum class Tier { @SerialName("low") LOW, @SerialName("medium") MEDIUM, @SerialName("high") HIGH }

@Serializable
enum class EventKind {
    @SerialName("question") QUESTION, @SerialName("answered") ANSWERED, @SerialName("outcome") OUTCOME,
    @SerialName("gone") GONE, @SerialName("launched") LAUNCHED, @SerialName("quota") QUOTA, @SerialName("resumed") RESUMED,
    /** Contratto 1.18 (R4): il diario delle 20:00 e il resoconto della notte; `ref` = giorno ISO, `session` e `account` null. */
    @SerialName("recap") RECAP, @SerialName("night_report") NIGHT_REPORT,
    /** Contratto 1.40: un riavvio di sessione non riuscito; `ref` = nome della sessione, `session` null. */
    @SerialName("restart_failed") RESTART_FAILED,
    /** Contratto 1.45: lo stato del PC è rimasto fermo (codice vecchio, push ferme, lock occupato); `session`, `account` e `ref` null. */
    @SerialName("relay_stale") RELAY_STALE,
    /** Contratto 1.57: il controllo di un task rieseguito quando la sua sessione si ferma; `ref` = id del task. */
    @SerialName("task_check") TASK_CHECK,
    /** Contratto 1.58: quota finita; `ref` = la sessione ferma, con `reset_at`, `window`, `other_account`, `actions`. */
    @SerialName("quota_limit") QUOTA_LIMIT,
    /** Contratto 1.61: un turno finito in errore che non è la quota; `ref` = la sessione, con `reason` e `continue_text`. */
    @SerialName("turn_failed") TURN_FAILED,
    /** Contratto 1.67: quota settimanale ancora libera vicino al reset, e il ritmo che la finisce prima; una riga, senza tasti. */
    @SerialName("week_unused") WEEK_UNUSED, @SerialName("week_pace") WEEK_PACE,
    /**
     * Contratto 1.68: la sessione è ferma per Franz. `needs_you` (body = il motivo) e `turn_blocking` (body = la voce
     * bloccante), `ref` = la sessione; `attention_reminder` dopo 10 e 30 minuti, `ref` = il ref della voce, con `attention_kind`.
     */
    @SerialName("needs_you") NEEDS_YOU, @SerialName("turn_blocking") TURN_BLOCKING, @SerialName("attention_reminder") ATTENTION_REMINDER,
    /**
     * Contratto 1.160 (app-per-te-ordine-23-11): una voce di `state.attention` si è chiusa, da qualsiasi via (app, web, orologio,
     * terminale, master); `ref` e `wid` della voce, `attention_kind`, sempre `quiet`. Telefono e orologio tolgono la sua notifica.
     */
    @SerialName("attention_closed") ATTENTION_CLOSED,
    /** Contratto 1.83: un server MCP chiede qualcosa (elicitation); title = server, body = domanda, ref = id della domanda. */
    @SerialName("elicitation") ELICITATION,
    /** Contratto 1.76: impegni fermi da più di `tasks.stall_hours` senza un passo; `ref` = il primo compito, `session` = a chi tocca, una riga per compito nel body. */
    @SerialName("task_stalled") TASK_STALLED,
    /** Contratto 1.102: un promemoria scattato, una volta sola; title = il testo, ref = l'id del suggerimento. */
    @SerialName("reminder") REMINDER,
}

@Serializable
enum class CmdOp {
    @SerialName("answer") ANSWER, @SerialName("prompt") PROMPT, @SerialName("launch") LAUNCH,
    @SerialName("follow") FOLLOW, @SerialName("unfollow") UNFOLLOW, @SerialName("resume") RESUME,
    @SerialName("screen") SCREEN, @SerialName("allow_all") ALLOW_ALL,
    /** Contratto 1.4: l'ultima risposta intera della sessione, per la lettura a voce. */
    @SerialName("last") LAST,
    /** Contratto 1.9: una sessione gone rilanciata nella sua cartella, stessa conversazione se il PC la conosce. */
    @SerialName("reopen") REOPEN,
    /** Contratto 1.12 (in preparazione da claude-master): modello ed effort della sessione, validi solo per lei. */
    @SerialName("model") MODEL, @SerialName("effort") EFFORT,
    /** Contratto 1.17 (R3): la coda della notte dall'app. `arg` = cartella di un progetto, `text` = prompt; per remove `arg` = id. */
    @SerialName("night_add") NIGHT_ADD, @SerialName("night_remove") NIGHT_REMOVE,
    /** Contratto 1.19 (R5): «Condividi». `session` = nome, `text` = messaggio, `arg` = id di /share o null (solo testo). */
    @SerialName("report") REPORT,
    /** Contratto 1.21: il tasto Stop, un solo Esc e solo a turno in corso. Si mostra solo se `state.ops` lo contiene. */
    @SerialName("interrupt") INTERRUPT,
    /** Contratto 1.22: la conversazione della sessione a pagine; `arg` = "n", "n:before=<id>" o "n:after=<id>". */
    @SerialName("transcript") TRANSCRIPT,
    /**
     * Contratto 1.24: un file della conversazione; `arg` = il `path` di `transcript.entries[].files[]`. Il relay scrive
     * `/file/<id del comando>` (busta come `/share`, in chiaro `{mime, data}`), il dispositivo lo legge e lo cancella.
     */
    @SerialName("file") FILE,
    /**
     * Contratto 1.25: un comando slash digitato nel pannello della sessione senza prefisso; `arg` = il comando senza «/»,
     * `text` = gli argomenti o null. Mai a metà turno («<name> is busy»).
     */
    @SerialName("slash") SLASH,
    /**
     * Contratto 1.26: tutti i progetti di tutti gli account per «Lancia», fuori da /state (che li taglia a 5 per stare in
     * 8 KB). `session` e `arg` null; il testo è un `ProjectsPage`. Una lettura: nessuna push dopo.
     */
    @SerialName("projects") PROJECTS,
    /**
     * Contratto 1.27: cerca nelle conversazioni di tutte le sessioni (vive e chiuse degli ultimi 7 giorni). `session`
     * null, `arg` il testo (1-200 caratteri); il testo del risultato è un `SearchPage`; rifiuto «bad query: …».
     */
    @SerialName("search") SEARCH,
    /**
     * Contratto 1.29: cosa hanno fatto le sessioni, in ordine di tempo. `session` = un nome o null per tutte, `arg` =
     * «90m», «6h», «2d» (al massimo 7 giorni) o un epoch, null = 6h; il testo del risultato è un `TimelinePage`.
     */
    @SerialName("timeline") TIMELINE,
    /**
     * Contratto 1.31: accoppiare un dispositivo nuovo dal telefono, senza PC. `session` e `arg` null; il relay apre da sé
     * `relay pair --add` per 5 minuti e risponde con un `PairAddOffer`. Una lettura: nessuna push dopo.
     */
    @SerialName("pair_add") PAIR_ADD,
    /** Contratto 1.37: l'ok a un compito che lo aspetta; `arg` = id del compito, `text` facoltativo («ok»). */
    @SerialName("approve") APPROVE,
    /**
     * Contratto 1.129: chiude come superata una carta che aspetta l'ok o una scelta; `arg` = id del compito, `text` = motivo
     * facoltativo. Ok anche se il compito non aspettava più (`closed: false`): l'app chiude sempre la carta.
     */
    @SerialName("approval_close") APPROVAL_CLOSE,
    /**
     * Contratto 1.137 (app-scheda-scelta-12-11): «Nessuna, rifare» su una scelta; `arg` = id del compito, `text` = il motivo,
     * obbligatorio, fino a 300 caratteri. Il giro resta scartato col motivo e il compito torna al lavoro.
     */
    @SerialName("approval_redo") APPROVAL_REDO,
    /** Contratto 1.130: le domande che aspettano la persona e una sola, con il pezzo di trascrizione (letture passive). */
    @SerialName("attese") ATTESE,
    @SerialName("attesa") ATTESA,
    /** Contratto 1.132: le schede dei Monitoraggi; senza arg l'elenco, con arg un id quella sola. */
    @SerialName("monitors") MONITORS,
    /** Contratto 1.133: aggiorna subito un monitoraggio, `arg` = id; la risposta ok è la sua scheda con `refresh.state` running. */
    @SerialName("monitor_refresh") MONITOR_REFRESH,
    /** Contratto 1.136: l'anteprima di una consegna (arg = id dei risultati); lettura, corsia lenta. */
    @SerialName("thumb") THUMB,
    /** Contratto 1.153: la favicon di un'impronta di `sessions[].favicon`, una volta per impronta. */
    @SerialName("favicon") FAVICON,
    /** Contratto 1.158: tutti i sottoagenti di una sessione (`session`), fino a 30; lettura passiva. */
    @SerialName("subagents") SUBAGENTS,
    /** Contratto 1.159: il silenzio assenso di un compito; `arg` = id del compito, `text` = «3d», una data, vuoto (3 giorni) o «off». */
    @SerialName("silence") SILENCE,
    /** Contratto 1.37: una decisione da salvare nella memoria della master; `text` obbligatorio, `arg` = progetto o null. */
    @SerialName("decision") DECISION,
    /** Contratto 1.39: togliere un dispositivo accoppiato; `arg` = uid. Solo «Scollega questo browser», col proprio uid. */
    @SerialName("unpair") UNPAIR,
    /** Contratto 1.44: il rapporto della notte (pagina Notte). */
    @SerialName("night") NIGHT,
    /**
     * Contratto 1.46: le decisioni e i lavori aperti dell'agenda, a richiesta come `projects`, mai nello stato. `session` e
     * `arg` null; il testo è un `AgendaPage`; senza file «no agenda file».
     */
    @SerialName("agenda") AGENDA,
    /**
     * Contratto 1.47: una scrittura nell'agenda. `arg` = key della riga, `action` done | snooze (con `until`) | remove | pass
     * (con `blocks`); riuscita, il testo è `{"row": …}` con la key nuova; «agenda row changed» = ricaricare.
     */
    @SerialName("agenda_set") AGENDA_SET,
    /** L'ordine delle sezioni della home: `arg` = array JSON delle chiavi, vuoto = predefinito (compito relay-ordine-home-30-10). */
    @SerialName("home_order") HOME_ORDER,
    /** Contratto 1.58: dopo `quota_limit`, `arg` = other_account | at_reset | pass:<sessione>. */
    @SerialName("quota_route") QUOTA_ROUTE,
    /**
     * Contratto 1.64: una cartella nuova in `arg` (da `state.project_parents`) col nome in `text` e la sessione lanciata lì;
     * `prompt` il primo messaggio. Senza `confirm` il relay risponde «confirm: create <percorso>»; con `confirm` crea.
     */
    @SerialName("project_new") PROJECT_NEW,
    /**
     * Contratto 1.69: `arg` = default | acceptEdits | plan | auto | bypassPermissions; il relay preme Shift+Tab finché il piè
     * di pagina la mostra. Ok «<sessione>: permissions now <modalità>».
     */
    @SerialName("permission_mode") PERMISSION_MODE,
    /**
     * Contratto 1.72: la vista «Modifiche», `arg` null (tutta la cartella rispetto a HEAD) o "file=<percorso relativo>"; il
     * testo è un `ChangesView`. `diff`: il passaggio intero di una voce, `arg` = il suo id; il testo è uno `StepDiff`.
     */
    @SerialName("changes") CHANGES, @SerialName("diff") DIFF,
    /** Contratto 1.73: la pagina Studio, che sta nella PWA Studio personale (Franz, 19/10): l'app non la manda, ma la legge nelle fixture. */
    @SerialName("studio") STUDIO,
    /** Contratto 1.74: l'elenco dei rapporti della notte, `{nights: [{date, title, generated_at, v}]}`; `session` e `arg` null. */
    @SerialName("nights") NIGHTS,
    /** Contratto 1.77: i compiti chiusi per giorno con la prova (`arg` = giorno ISO o null = oggi), a richiesta come `agenda`. */
    @SerialName("done") DONE,
    /** Contratto 1.80: il tasto «Fatto» su una voce di «Serve te»: `kind` della voce, `arg` = il suo ref, `since` per una ferma del turno. */
    @SerialName("attention_done") ATTENTION_DONE,
    /** Contratto 1.145: arg = il massimo di sessioni, intero in testo da 1 a 20; risposta `{"max_sessions": N}`. */
    @SerialName("max_sessions_set") MAX_SESSIONS_SET,
    /**
     * Contratto 1.83: la risposta a una domanda di un server MCP. `session`, `arg` = id della domanda, `action` = accept |
     * decline | cancel, `content` = {key: valore} (per choice il value, i numeri come numeri). Esito «answered <server> (<id>)».
     */
    @SerialName("elicit") ELICIT,
    /** Contratto 1.84: la risposta a un suggerimento della master; `arg` = id, `action` = accept | later | never. */
    @SerialName("suggestion") SUGGESTION,
    /** Contratto 1.84: `arg` = nomi separati da virgola; l'anteprima di cosa si salva (sola lettura), poi la chiusura. */
    @SerialName("close_preview") CLOSE_PREVIEW,
    @SerialName("close") CLOSE,
    /** Contratto 1.90: chiude un processo consigliato; `arg` = «pid:procStart», rifiutato se il consiglio non c'è più. */
    @SerialName("sys_kill") SYS_KILL,
    /** Contratto 1.91: ferma le unità di systemd in ciclo; `arg` = unità separate da virgola, rifiutato se il consiglio non c'è più. */
    @SerialName("sys_unit_stop") SYS_UNIT_STOP,
    /** Contratto 1.95: l'elenco intero di plugin e skill per account (lettura passiva); il testo è un `PluginsPage`. */
    /** Contratto 1.100: la prima raccolta, la pagina (lettura passiva) e il tocco (`action` start, consent con `value` si o no, first_round). */
    @SerialName("prima_raccolta") PRIMA_RACCOLTA, @SerialName("prima_raccolta_azione") PRIMA_RACCOLTA_AZIONE,
    /** Contratto 1.102: quello che resta fuori dal codice, la pagina (lettura passiva) e il tocco (`action` allinea, ok, remind_remove). */
    @SerialName("seguiti") SEGUITI, @SerialName("seguiti_azione") SEGUITI_AZIONE,
    /** Contratto 1.103: i rendiconti e la pagella (fase C), la lettura e il tocco che chiede la bozza alla master. */
    @SerialName("conti") CONTI, @SerialName("conti_azione") CONTI_AZIONE,
    /** Contratto 1.105: le note di claude-observe, il consenso «sempre anonimo», l'anteprima o l'invio (`hash`), il testo libero che diventa una issue pubblica; solo da un tocco. */
    @SerialName("feedback_consent") FEEDBACK_CONSENT, @SerialName("feedback_send") FEEDBACK_SEND, @SerialName("feedback_text") FEEDBACK_TEXT,
    /** Contratto 1.121: il Feedback dal menu, in due passi (bozza col suo hash, poi la scelta). */
    @SerialName("feedback_app") FEEDBACK_APP,
    /** Contratto 1.106: i risultati consegnati dalle sessioni (lettura passiva), «Visto» su una versione, la nota alla sessione. */
    @SerialName("results") RESULTS, @SerialName("result_seen") RESULT_SEEN, @SerialName("result_note") RESULT_NOTE, @SerialName("works") WORKS,
    /** Contratto 1.188 (app-lavori-insieme-28-12): i lavori aperti e quelli chiusi oggi di tutte le sessioni, senza argomento. */
    @SerialName("works_all") WORKS_ALL,
    /** Contratto 1.194 (app-filma-28-12): le parole di un filmato già in /share, prima di mandarlo; `arg` = il suo id. */
    @SerialName("film_words") FILM_WORDS,
    /** Contratto 1.198 (app-note-31-12): le note; `arg` = il cursore dell'ultima volta o null, oppure un JSON in una stringa. */
    @SerialName("notes") NOTES, @SerialName("note_put") NOTE_PUT, @SerialName("note_delete") NOTE_DELETE,
    /** Contratto 1.99: Da provare e Da decidere. */
    @SerialName("prove") PROVE, @SerialName("prova") PROVA, @SerialName("decisioni") DECISIONI, @SerialName("decisione") DECISIONE,
    @SerialName("plugins") PLUGINS,
    /** Contratto 1.95: controlla i marketplace adesso; le versioni arrivano con lo stato dopo. */
    @SerialName("plugin_check") PLUGIN_CHECK,
    /** Contratto 1.95: `arg` = «account:id»; mai -y: se il marketplace chiede una conferma, non ok e va fatto al PC. */
    @SerialName("plugin_update") PLUGIN_UPDATE,
    /** Contratto 1.95: `arg` = account; i plugin dell'utente con un aggiornamento. */
    @SerialName("plugin_update_all") PLUGIN_UPDATE_ALL,
    /** Contratto 1.96: le cifre delle viste KPI (lettura passiva); le usa il compito app-kpi-dati-relay-25-10. */
    @SerialName("kpi") KPI,
    /** Contratto 1.163 (app-standby-per-te-26-11): `arg` = il compito; `on` true lo mette in stand by (fuori da «Per te» e dalle decisioni), false lo riprende. */
    @SerialName("standby") STANDBY,
    /**
     * Contratto 1.173 (app-root-approva-07-12): i comandi di root dello Yoga firmati dal telefono. `arg` = l'id della richiesta
     * (root_approva, root_rifiuta) o il reg_id (root_registra, root_reg_stato); root_reg_info e root_reg_stato sono letture passive.
     * Non stanno nella lista del contratto: le offre solo il PC che ha il servizio approva-root (in coda a `state.ops`).
     */
    @SerialName("root_approva") ROOT_APPROVA, @SerialName("root_rifiuta") ROOT_RIFIUTA,
    @SerialName("root_reg_info") ROOT_REG_INFO, @SerialName("root_registra") ROOT_REGISTRA, @SerialName("root_reg_stato") ROOT_REG_STATO,
    /**
     * Contratto 1.174 (app-doppioni-08-12): chiude subito, senza passaggio di consegne, la sessione `arg` che è doppione di un'altra
     * (`sessions[].duplicate_of`). Fuori dalla lista del contratto: in coda a `state.ops` solo mentre c'è un doppione. Rifiutata, il
     * motivo è in `text` (non aperta, non è un doppione, ha il nome giusto, aperta in una finestra al PC).
     */
    @SerialName("close_duplicate") CLOSE_DUPLICATE,
    /** Contratto 1.176 (app-preferiti-12-12): `arg` = percorso assoluto della cartella, `group` = si apre col foglio delle sottocartelle. */
    @SerialName("fav_add") FAV_ADD,
    /** Contratto 1.176: toglie il preferito `arg` (percorso assoluto); la cartella e le sessioni restano. */
    @SerialName("fav_remove") FAV_REMOVE,
    /**
     * Contratto 1.177 (app-ospite-12-12): solo dai dispositivi di Franz. `share_create` {arg: cartella, text: nome, settings} →
     * `text` JSON `{invite: {qr, expires_at}}`; `shares` → JSON dell'elenco; `share_set` {text: nome, settings}; `share_revoke`
     * {text: nome}. In coda a `state.ops` dopo `fav_add`/`fav_remove`; rifiutate nel canale di un ospite.
     */
    @SerialName("share_create") SHARE_CREATE,
    @SerialName("shares") SHARES,
    @SerialName("share_set") SHARE_SET,
    @SerialName("share_revoke") SHARE_REVOKE,
    /** Contratto 1.177, solo nel canale dell'ospite: le conversazioni passate della cartella, `text` JSON `[{id, cwd, folder, at, title}]`. */
    @SerialName("conversations") CONVERSATIONS,
}

/**
 * Contratto 1.53: `description` = la riga che spiega l'opzione, sotto il tasto; `recommended` = l'opzione che Claude ha
 * marcato «(Recommended)», col segno già tolto dall'etichetta.
 */
@Serializable data class Option(val n: Int, val label: String, val description: String? = null, val recommended: Boolean = false)

@Serializable data class Question(
    val id: String, val kind: QuestionKind, val text: String, val options: List<Option>,
    val tier: Tier, @SerialName("asked_at") val askedAt: Long,
    /** Contratto 1.56: il testo senza segreti, per le notifiche; presente solo quando è diverso da `text`. */
    val preview: String? = null,
    /** Contratto 1.101, solo per un permesso: cosa si approva, una riga, senza segreti. Assente con un relay precedente. */
    val what: String? = null,
    /** Contratto 1.101, solo per un permesso: il testo del dialogo, senza segreti; il primo a cadere se lo stato è grande. */
    val body: String? = null,
    /** Contratto 1.161: la domanda ha davvero «don't ask again»; assente con un relay precedente (si fa come prima). */
    @SerialName("allow_all") val allowAll: Boolean? = null,
    /** Contratto 1.161: le voci fisse in fondo al dialogo che ci sono davvero, "type" e "chat"; assente se non letta dallo schermo. */
    val foot: List<String>? = null,
    /** Contratto 1.181: quando Claude Code blocca da solo la richiesta (epoch s); assente senza conto alla rovescia. */
    @SerialName("expires_at") val expiresAt: Long? = null,
    /** Contratto 1.181: ha un conto alla rovescia, si avvisa sempre. */
    val urgent: Boolean = false,
    /** Contratto 1.181: il relay non riconosce il dialogo: `text` lo dice, `options` è vuoto, nessun tasto di risposta. */
    val unreadable: Boolean = false,
    /** Contratto 1.200: nel terminale una domanda di un server MCP copre questo permesso; `text` lo dice, `options` è vuoto. */
    @SerialName("covered_by") val coveredBy: CoveredBy? = null,
) {
    /** Contratto 1.101: cosa si approva, se è un permesso e il relay lo sa. Coperto da una domanda MCP (1.200) non si può dare: vale la frase. */
    val approves: String? get() = whatAsked.takeIf { coveredBy == null }
    /** Cosa chiede il permesso, anche quando è coperto: per la sua scheda, che mostra tutt'e due. */
    val whatAsked: String? get() = what?.trim()?.takeIf { kind == QuestionKind.PERMISSION && it.isNotEmpty() }
    /** Il testo per una notifica o la schermata di blocco (contratto 1.56); per un permesso, cosa si approva (1.101). */
    val shareable: String get() = approves ?: preview ?: text
}

/**
 * Contratto 1.66, «serve te»: `kind` question (ref = id della domanda, title = anteprima senza segreti), turn_failed e
 * quota_limit (ref = la sessione), task_red (ref = id del task). Contratto 1.68: needs_you e turn_blocking (ref = la
 * sessione, title = il motivo o la voce).
 */
@Serializable data class Attention(
    val kind: String, val session: String? = null, val ref: String? = null, val title: String = "", val since: Long = 0,
    /** Contratto 1.130: l'id della domanda che aspetta (question, needs_you, turn_blocking), per aprire la sua scheda «Ti aspetta». */
    val wid: String? = null,
    /** Contratto 1.80: come si chiude da sola: answer (la domanda), prompt (il prompt dopo o la chiusura), check (lo verifica il relay). */
    val closes: String? = null,
    /** Contratto 1.80: per needs_you, quando scade (epoch s); 1.181: anche per una domanda col conto alla rovescia. */
    @SerialName("expires_at") val expiresAt: Long? = null,
    /** Contratto 1.180 e 1.181: da fare adesso; una domanda il cui dialogo non si riconosce. */
    val urgent: Boolean = false, val unreadable: Boolean = false,
    /** Contratto 1.193: la scheda (kind card) è urgente; assente = no. */
    val urgency: Urgency? = null,
)

/** Contratto 1.193: `reason` falla, fermo o scadenza; `meanwhile` cosa succede intanto, in parole semplici (al più 90 caratteri); `at` quando è stata segnata. */
@Serializable data class Urgency(val reason: String = "", val meanwhile: String = "", val at: Long = 0)

/** Contratto 1.55: una domanda uscita dallo stato senza risposta da un dispositivo; resta 5 minuti. */
@Serializable data class Resolved(val id: String, val text: String, val at: Long, val by: String = "terminal")

@Serializable data class Outcome(
    val short: String, val full: String, val at: Long,
    /** Contratto 1.60: short e full senza segreti, solo quando il relay ha nascosto qualcosa. */
    val preview: OutcomePreview? = null,
) {
    /** I testi per notifiche e schermata di blocco. */
    val shareShort: String get() = preview?.short ?: short
    val shareFull: String get() = preview?.full ?: full
}

@Serializable data class OutcomePreview(val short: String, val full: String)

@Serializable data class Session(
    val id: String, val name: String, val account: String, val project: String,
    val state: SessionState, val since: Long,
    @SerialName("turn_started") val turnStarted: Long? = null,
    val tool: String? = null, val link: String = "",
    /** Contratto 1.5: la description che Claude scrive accanto al comando Bash, null se non c'è. */
    @SerialName("tool_note") val toolNote: String? = null,
    val attached: Boolean = false, val followed: Boolean = false,
    val question: Question? = null, val outcome: Outcome? = null, val next: String? = null,
    /** Contratto 1.2: data della riga di recap che ha prodotto `next` (mezzanotte locale), assente se non c'è. */
    @SerialName("next_at") val nextAt: Long? = null,
    /** Contratto 1.1: colore della sessione «#RRGGBB» per il badge; assente → grigio. */
    val color: String? = null,
    /** Contratto 1.1: emoji del badge come su Telegram (es. 🟠 / 🟧); l'app disegna il badge da account + color. */
    val icon: String? = null,
    /** Contratto 1.8: «personal» o «work»; assente con un relay precedente (si ripiega sul nome «personale»). */
    @SerialName("account_kind") val accountKind: String? = null,
    /**
     * Contratto 1.11: modello, effort e contesto della sessione, letti dalla sua trascrizione. Valgono null quando non
     * si leggono: nessuna trascrizione (una sessione sparita), nessun turno dell'assistente, e per `context` anche un
     * cambio di modello a metà sessione, dove la finestra non è certa e il PC non stima.
     */
    val model: Model? = null,
    val effort: String? = null,
    val context: Int? = null,
    /** Contratto 1.16: «off», «offered» (limite raggiunto, Claude Code propone di continuare lento) o «active» (viva ma lenta oltre il limite); null se non si legge. */
    @SerialName("low_priority") val lowPriority: String? = null,
    /** Contratto 1.16: la condizione di completamento data con /goal, null senza obiettivo. */
    val goal: Goal? = null,
    /** Contratto 1.23: il prompt suggerito che il terminale mostra attenuato dopo ❯; solo per una sessione ferma. */
    val suggestion: String? = null,
    /** Contratto 1.51: il comando slash dell'handoff; null = nessuno, assente = relay vecchio, quindi fable-director. */
    val handoff: String? = LEGACY_HANDOFF,
    /** Contratto 1.37: il consiglio di fable-director; assente quando non c'è. */
    val advice: Advice? = null,
    /** Contratto 1.37: ferma, con «Esito:» e senza «Prossimi:»; assente = false. */
    val finished: Boolean = false,
    /** Contratto 1.37: la sessione aperta prima sulla stessa cartella e conversazione; assente = null. */
    @SerialName("duplicate_of") val duplicateOf: String? = null,
    /** Contratto 1.177 (supervisor 0.8.256): solo nello stato di Franz, il nome dell'accesso limitato della cartella di questa sessione. */
    val guest: String? = null,
    /** Contratto 1.38: i Prossimi dell'ultimo esito, col «!» tolto; assente = nessun tasto. */
    @SerialName("next_steps") val nextSteps: List<NextStep>? = null,
    /** Contratto 1.84: per una sessione chiusa, lo stato salvato alla chiusura; `session_id` per riprenderla con Riprendi. */
    val closed: ClosedState? = null,
    /** Contratto 1.162: le tappe della prova del compito in verifica; assente (null) senza un compito in verifica. */
    val steps: ProofSteps? = null,
    /** Contratto 1.54: default | acceptEdits | plan | bypassPermissions, o un nome nuovo da mostrare così; null = non si sa. */
    @SerialName("permission_mode") val permissionMode: String? = null,
    /** Contratto 1.55: la domanda risolta al terminale negli ultimi 5 minuti. */
    val resolved: Resolved? = null,
    /** Contratto 1.62: sessione attaccata con un tasto premuto al PC negli ultimi 2 minuti: niente suono per lei. */
    @SerialName("at_pc") val atPc: Boolean = false,
    /** Contratto 1.68: `supervisor needs-you "<motivo>"`, finché la sessione non riceve il prompt dopo. */
    @SerialName("needs_you") val needsYou: NeedsYou? = null,
    @SerialName("heads_up") val headsUp: HeadsUp? = null,
    /** Contratto 1.146: sessione viva lanciata con `claude --bg`; assente altrimenti e per una sparita. Lì `/logout` scollega tutte le sessioni del PC. */
    val bg: Boolean = false,
    /** Contratto 1.68: il turno è finito con una voce bloccante («!» nei Prossimi o un elenco «Da te»), finché è ferma. */
    @SerialName("turn_blocking") val turnBlocking: TurnBlocking? = null,
    /** Contratto 1.69: la sessione può arrivare a bypassPermissions (partita col permesso, o già lì); assente = no. */
    @SerialName("permission_bypass") val permissionBypass: Boolean = false,
    /** Contratto 1.72: i conteggi delle modifiche della cartella; null fuori da git, senza modifiche o con git fermo. */
    val changes: ChangesCount? = null,
    /** Contratto 1.111: le voci di Tocca a te di questa sessione; assente quando sono tutte 0 e con un relay precedente. */
    val tocca: Tocca? = null,
    /** Contratto 1.120: la chiusura armata (`close` con when after o force), solo finché è armata. */
    val closing: Closing? = null,
    /** Contratto 1.169 (issue #5 di supervisor): la chiusura armata che non è riuscita; mai insieme a [closing]. */
    @SerialName("close_failed") val closeFailed: CloseFailed? = null,
    /** Contratto 1.153 (app-favicon-siti-18-11): l'impronta della favicon del sito (12 esadecimali), solo se il progetto ne ha una; l'immagine con l'op `favicon`. */
    val favicon: String? = null,
    /** Contratto 1.154 (D9, app-master-avvia-19-11): true sulla master del PC (`workspace.root_session_name`), con un relay precedente assente. */
    val master: Boolean? = null,
    /** Contratto 1.158 (app-sottoagenti-23-11): i sottoagenti lanciati dalla sessione; assente se nessuno. Tutti con l'op `subagents`. */
    val subagents: Subagents? = null,
    /** Contratto 1.184 (app-lavori-per-aree-27-12): cambia quando cambia la risposta di `works`; assente = nessun lavoro e nessun file. */
    @SerialName("works_rev") val worksRev: String? = null,
)

/**
 * Contratto 1.158, `sessions[].subagents` e la risposta dell'op `subagents`: quanti ne ha lanciati la sessione ([n], anche finiti da
 * giorni), quanti lavorano ancora, l'inizio del più recente; [items] al più 3 nello stato (prima quelli al lavoro), fino a 30 dall'op;
 * sopra gli 8 KB dello stato [items] è vuoto. [workflows] solo coi Workflow.
 */
@Serializable data class Subagents(
    val n: Int = 0, val running: Int = 0, val at: Long? = null, val items: List<Subagent> = emptyList(), val workflows: List<SubagentWorkflow>? = null,
)
/** Un sottoagente: [finished] decide se è finito (un fork senza trascrizione ha [ended] null anche da finito); [wf] e [phase] solo nei Workflow. */
@Serializable data class Subagent(
    val id: String, val type: String = "", val desc: String = "", val model: String? = null, val bg: Boolean = false, val depth: Int = 1,
    val started: Long? = null, val ended: Long? = null, val finished: Boolean = false, val tokens: SubagentTokens? = null,
    val wf: String? = null, val phase: String? = null,
)
@Serializable data class SubagentTokens(@SerialName("in") val input: Long = 0, val out: Long = 0)
@Serializable data class SubagentWorkflow(val id: String, val n: Int = 0, val running: Int = 0)
/** La risposta dell'op `subagents`: null se la sessione non ne ha lanciati. */
@Serializable data class SubagentsAnswer(val subagents: Subagents? = null)

/** Contratto 1.120, `sessions[].closing`: mode after o force, quando è stata armata, la scadenza (null per after).
 * Contratto 1.155: mode `save` scrive il passaggio di consegne (deadline = quando chiude comunque), `exit` la sta chiudendo. */
@Serializable data class Closing(val mode: String, val at: Long = 0, val deadline: Long? = null)

/**
 * Contratto 1.169, `sessions[].close_failed`: una chiusura armata (`close` con save, after o force) il cui ultimo passo,
 * `supervisor close`, non è riuscito. [reason] è la sua frase nella lingua del relay, senza «supervisor close:»; [at] quando (epoch s).
 * Va via con una nuova richiesta di chiusura, con la fine della sessione o dopo un'ora.
 */
@Serializable data class CloseFailed(val at: Long = 0, val reason: String = "")

/** Contratto 1.111, `sessions[].tocca`: contate come le pagine (prove comprende le pause con `prova`; guarda tutti i non visti). */
@Serializable data class Tocca(val prove: Int = 0, val decidi: Int = 0, val guarda: Int = 0, val segui: Int = 0, val rispondi: Int = 0)

@Serializable data class NeedsYou(
    val reason: String, val at: Long = 0,
    /** Contratto 1.80: `until` = c'è una condizione che il relay verifica; `expires_at` = quando scade (epoch s, 24 h senza). */
    val until: Boolean = false, @SerialName("expires_at") val expiresAt: Long? = null,
    /** Contratto 1.84: `task` = il compito a cui serve, `from` = chi l'ha chiesto quando non è questa sessione. */
    val task: String? = null, val from: String? = null,
    /** Contratto 1.180: va fatto adesso (needs-you --now: impronta, passkey, codice, tasto); assente = può aspettare. */
    val urgent: Boolean = false,
)

@Serializable data class TurnBlocking(val text: String, val at: Long = 0)

/** Contratto 1.38: una voce di «Prossimi:»; `blocking` = sblocca un lavoro fermo (un ok, una scelta). 1.152: `wid` = la sua scheda, che il tocco apre. */
@Serializable data class NextStep(val text: String, val blocking: Boolean = false, val wid: String? = null)

/** Contratto 1.37: `when` "now" o "next_task"; `differs` = la scelta attuale è diversa (il puntino sul tasto). */
@Serializable data class Advice(
    val model: String, val effort: String, val reason: String,
    @SerialName("switch_cost_tokens") val switchCostTokens: Long = 0, val at: Long = 0, val source: String? = null,
    @SerialName("when") val whenToSwitch: String? = null, val differs: Boolean = false,
)

/** Contratto 1.37: un compito del registro che aspetta l'ok; `deploy` = esce in produzione. */
/** Contratto 1.200: chi copre un permesso; `id` è la sua scheda in `elicitations`, assente se il telefono non ne ha una. */
@Serializable data class CoveredBy(val server: String, val id: String? = null)

/**
 * Contratto 1.83: una domanda di un server MCP a metà di uno strumento (elicitation). `mode` form = un modulo di `fields`;
 * url = un link da aprire (accesso nel browser), a cui il telefono non risponde. Dopo `expires_at` resta nel terminale: contratto 1.200,
 * `where` «terminal» ed `expires_at` a 24 ore, che non è un conto alla rovescia.
 */
@Serializable data class Elicitation(
    val id: String, val session: String, val server: String, val message: String, val mode: String,
    @SerialName("asked_at") val askedAt: Long, @SerialName("expires_at") val expiresAt: Long,
    val url: String? = null, val fields: List<ElicitField>? = null, val where: String? = null,
)

/** Un campo del modulo: `kind` choice (`options`), boolean, text (lunghezze e `format`), number o integer (`min`, `max`). */
@Serializable data class ElicitField(
    val key: String, val title: String, val required: Boolean = false, val kind: String,
    val description: String? = null, @SerialName("default") val defaultValue: kotlinx.serialization.json.JsonElement? = null,
    val options: List<ElicitOption>? = null,
    @SerialName("min_length") val minLength: Int? = null, @SerialName("max_length") val maxLength: Int? = null, val format: String? = null,
    val min: Double? = null, val max: Double? = null,
)

/** Un tasto di un campo choice: si manda `value`, si mostra `label`. */
@Serializable data class ElicitOption(val value: String, val label: String)

/** Contratto 1.84: lo stato di una sessione salvato quando si è chiusa. */
@Serializable data class ClosedState(
    val at: Long = 0, val outcome: String? = null, val next: String? = null,
    @SerialName("dirty_n") val dirtyN: Int? = null, val dirty: List<String>? = null, @SerialName("session_id") val sessionId: String? = null,
    /** Contratto 1.155: chiusa dopo il passaggio di consegne ([file] il suo percorso); [reason] = il salvataggio è scaduto. */
    val handoff: Boolean? = null, val file: String? = null, val reason: String? = null,
)

/** Contratto 1.84: un suggerimento della master; `kind` = recurring | cleanup | deadline | quota, `key` stabile per «Mai». */
@Serializable data class Suggestion(
    val id: String, val kind: String, val key: String = "", val text: String, val prompt: String = "", val at: Long = 0,
    @SerialName("expires_at") val expiresAt: Long? = null,
    /** Contratto 1.88: posto nella coda (0-9, 0 in cima; assente = 5), chi l'ha scritta (`script` | `master`), le 2-4 opzioni di una `choice`. Il `prompt` non è più nello stato. */
    val rank: Int? = null, val source: String? = null, val options: List<String>? = null,
    /** Contratto 1.132: il link della scheda di un monitoraggio (`kind: monitor`); assente sulle altre voci. */
    val link: String? = null,
    /** Contratto 1.138: per una voce di kind monitor, la pagina della soglia scattata (`link` resta la scheda nell'app). */
    val url: String? = null,
    /**
     * Contratto 1.172: per una voce `heads_up` (la nota «Heads up» che Claude Code scrive sopra il campo di una sessione) la sessione che
     * l'ha scritta e il rimedio da proporle, in inglese; assenti sulle altre voci.
     */
    val session: String? = null, val remedy: String? = null,
)

/** Contratto 1.84: una sessione nei token di oggi; `share` = la parte sul totale dell'account (0..1). */
@Serializable data class UsageToday(val session: String, val account: String = "", val tokens: Long = 0, val share: Double = 0.0)

@Serializable data class Approval(
    val task: String, val title: String, val what: String? = null, val where: String? = null, val deploy: Boolean = false,
    @SerialName("requested_at") val requestedAt: Long = 0,
    /** Contratto 1.130: l'id della domanda che aspetta. */
    val wid: String? = null,
    /** Contratto 1.149: il consiglio, solo quando c'è e lo stato sta negli 8 KB; la scheda lo legge da attese/attesa. */
    val advice: WaitAdvice? = null,
    /** Contratto 1.81: le 2-4 etichette fra cui scegliere (un tasto per opzione al posto di «Approva»); assente = solo un ok. */
    val options: List<String>? = null,
    /** Contratto 1.99, ognuno solo se dichiarato: assente vuol dire «non dichiarato», il relay non li riempie mai. */
    val untested: String? = null, val undo: String? = null, @SerialName("undo_how") val undoHow: String? = null,
    val precedent: ApprovalPrecedent? = null, val also: List<ApprovalAlso>? = null,
    /** Contratto 1.159: la scadenza del silenzio assenso della carta, se c'è. */
    @SerialName("silence_until") val silenceUntil: Long? = null,
    /** Contratto 1.160: si può dare il silenzio assenso. */
    @SerialName("silence_ok") val silenceOk: Boolean? = null,
)
@Serializable data class ApprovalPrecedent(val task: String, val short: String? = null, val relation: String = "")
@Serializable data class ApprovalAlso(val task: String, val short: String? = null, val title: String? = null)
/** Contratto 1.182: `also` di `attese` e `attesa` è una lista di oggetti; prima erano i soli id. */
object AlsoSerializer : kotlinx.serialization.json.JsonTransformingSerializer<ApprovalAlso>(ApprovalAlso.serializer()) {
    override fun transformDeserialize(element: kotlinx.serialization.json.JsonElement): kotlinx.serialization.json.JsonElement =
        if (element is kotlinx.serialization.json.JsonPrimitive) kotlinx.serialization.json.JsonObject(mapOf("task" to element)) else element
}

/** Contratto 1.99: le due righe della home; assenti quando tutto è a zero. */
/** Contratto 1.102, `state.seguiti`: voci indietro, positivi senza compito, promemoria in attesa; assente quando sono tutti a zero. */
@Serializable data class SeguitiSummary(val rimasto: Int = 0, val altrove: Int = 0, val promemoria: Int = 0)
/** `stale` null: non si sa, `why` dice perché (no_git, no_project, check_timeout); con `stale` vero `why` è `paths:N` o `check`. */
@Serializable data class RimastoItem(
    val product: String, val key: String, val title: String = "", val where: String? = null, val stale: Boolean? = null, val why: String? = null,
    val session: String? = null, @SerialName("aligned_version") val alignedVersion: String? = null, @SerialName("aligned_at") val alignedAt: Long? = null, val task: String? = null,
)
/** Un giro di `supervisor altrove`: un errore non è un negativo, un parziale non sostituisce un completo, `running` dice che ne gira uno. */
@Serializable data class AltroveRun(
    val id: String, val text: String = "", val complete: Boolean = false, val at: Long? = null, val total: Int = 0, val done: Int = 0,
    val positive: List<String> = emptyList(), val errors: List<String> = emptyList(), val running: Boolean = false, val task: String? = null,
)
@Serializable data class Promemoria(val id: String, val text: String = "", @SerialName("created_at") val createdAt: Long? = null, @SerialName("expires_at") val expiresAt: Long? = null, @SerialName("at_time") val atTime: Long? = null)
/** `outcome` fired o expired. */
@Serializable data class PromemoriaFired(val id: String, val text: String = "", val outcome: String = "", val at: Long? = null)
/**
 * Contratto 1.106: un risultato è un file che una sessione ha mandato con SendUserFile. `kind` video, mockup, image, document,
 * other; `version` di `versions` del lavoro (stesso titolo); `changed` = cosa è cambiato, solo dalla versione 2.
 */
@Serializable data class ResultItem(
    val id: String, val session: String? = null, val title: String = "", val kind: String = "other", val mime: String? = null,
    val path: String = "", val size: Long? = null, val at: Long = 0, @SerialName("duration_s") val durationS: Double? = null,
    val version: Int = 1, val versions: Int = 1, val changed: String? = null, @SerialName("seen_at") val seenAt: Long? = null,
    /** Solo op `results`. */
    val caption: String? = null, val files: List<TranscriptFile> = emptyList(), val notes: List<ResultNote> = emptyList(), val replaced: Boolean? = null,
)
@Serializable data class ResultNote(val at: Long = 0, val text: String = "", @SerialName("pos_s") val posS: Double? = null)
/** Contratto 1.106, `state.results`: al massimo 10 voci, la più recente prima; `n_unseen` le conta tutte. */
@Serializable data class ResultsSummary(@SerialName("n_unseen") val nUnseen: Int = 0, val items: List<ResultItem> = emptyList())
/** Contratto 1.106, op `results`: i lavori dal più toccato, le versioni dalla più nuova. */
@Serializable data class ResultGroup(
    val title: String = "", val project: String? = null, val session: String? = null, val kind: String = "other", val at: Long = 0,
    val versions: Int = 1, val unseen: Boolean = false, val items: List<ResultItem> = emptyList(),
)
/**
 * Contratto 1.136, op `thumb`: l'anteprima di una consegna, fatta una volta dal relay. `kind` image (`mime` image/jpeg, `data` base64,
 * `width` ≤ 240, `height`), text (`text`, ≤ 20 righe e 1200 caratteri) o none (`why` no_tool, missing, remote, type).
 */
@Serializable data class ThumbPreview(
    val id: String, val path: String = "", val at: Long = 0, val kind: String = "none", val mime: String? = null, val data: String? = null,
    val width: Int? = null, val height: Int? = null, val text: String? = null, val why: String? = null,
)
/** Contratto 1.153, la risposta dell'op `favicon`: un PNG 64×64 in base64. */
@Serializable data class FaviconImage(val hash: String, val domain: String = "", val mime: String = "image/png", val data: String = "", val width: Int = 64, val height: Int = 64, val at: Long = 0)
@Serializable data class ResultsPage(val groups: List<ResultGroup> = emptyList(), @SerialName("n_unseen") val nUnseen: Int = 0, val more: Boolean = false, val next: Long? = null)

/**
 * Contratto 1.184, op `works` (app-lavori-per-aree-27-12): tutti i lavori di una sessione: fatti dal più vecchio, in corso, fila, in attesa, non
 * riusciti. `state` done, now, queued, waiting, failed; `chatAt` = il momento a cui apre «Apri in chat» (`transcript` con `n:at=`), null senza; `at` = chiusura, `since` = da quando è in corso, `place` = posto nella fila;
 * `areas` vuoto sotto i sei lavori; `more` quando i fatti più vecchi restano fuori (i conteggi restano interi).
 */
@Serializable data class WorkFile(val id: String, val kind: String = "other", @SerialName("duration_s") val durationS: Double? = null, val seen: Boolean? = null)
/** Chi aspetta: `on` person o external (un fatto o una data); `until` epoch; `text` la condizione in parole. */
@Serializable data class WorkWaits(val on: String? = null, val who: String? = null, val until: Long? = null, val text: String? = null)
@Serializable data class Work(
    val id: String, val area: String? = null, val short: String = "", val text: String? = null, val state: String = "queued", val place: Int? = null,
    val at: Long? = null, val since: Long? = null, val waits: WorkWaits? = null, val files: List<WorkFile> = emptyList(), @SerialName("chat_at") val chatAt: Long? = null,
    /** Contratto 1.188: da quando gira il suo controllo; in coda per stanotte. Assenti quando non valgono. */
    val checking: Long? = null, val night: Boolean? = null,
)
@Serializable data class WorkCounts(val done: Int = 0, val now: Int = 0, val queued: Int = 0, val waiting: Int = 0, val failed: Int = 0)
@Serializable data class WorkArea(val name: String, val done: Int = 0, val now: Int = 0, val queued: Int = 0, val waiting: Int = 0, val failed: Int = 0) {
    val counts: WorkCounts get() = WorkCounts(done, now, queued, waiting, failed)
}
@Serializable data class WorksPage(
    val at: Long = 0, val session: String = "", val counts: WorkCounts = WorkCounts(), val areas: List<WorkArea> = emptyList(),
    val works: List<Work> = emptyList(), @SerialName("files_total") val filesTotal: Int = 0, val more: Boolean = false,
)

/**
 * Contratto 1.188, op `works_all` (app-lavori-insieme-28-12): i lavori aperti e quelli chiusi oggi, sessione per sessione. `session` = il nome nel
 * registro, che vale per l'op `works`; `name` = come la chiama lo stato; `cover` = l'ultima immagine consegnata. `yesterday` = i fatti di ieri.
 */
@Serializable data class WorksOf(val session: String = "", val name: String? = null, val works: List<Work> = emptyList(), val cover: WorkFile? = null)
@Serializable data class WorksAll(val at: Long = 0, val rev: String? = null, val yesterday: Int = 0, val more: Boolean = false, val sessions: List<WorksOf> = emptyList())

/** Contratto 1.102, op `seguiti`. */
/** Contratto 1.103 (app-rendiconti-2-02-11): la pagina di `conti`, il mese coi clienti, il dettaglio di uno e la pagella. */
@Serializable data class ContiPage(
    val at: Long, val mese: String, val mesi: List<String> = emptyList(), val clienti: List<ContiCliente> = emptyList(),
    val dettaglio: ContiDettaglio? = null, val pagella: Pagella? = null,
)
@Serializable data class ContiCliente(val project: String, val name: String, val n: Int, @SerialName("draft_at") val draftAt: Long? = null)
@Serializable data class ContiDettaglio(
    val project: String, val name: String, val mese: String, val measured: ContiMeasured,
    val tasks: List<ContiTask> = emptyList(), val commits: List<ContiCommit> = emptyList(), @SerialName("commits_more") val commitsMore: Boolean = false,
    val releases: List<ContiRelease> = emptyList(), val git: Boolean = true,
)
@Serializable data class ContiMeasured(val tasks: Int, val commits: Int, val releases: Int)
@Serializable data class ContiTask(val task: String, val title: String, val at: Long, @SerialName("outcome_kind") val outcomeKind: String? = null)
@Serializable data class ContiCommit(val hash: String, val at: Long, val subject: String)
@Serializable data class ContiRelease(val tag: String, val at: Long)
@Serializable data class Pagella(
    val since: Long, val min: Int = 10, val rows: List<PagellaRow> = emptyList(),
    val advice: List<@Serializable(with = PagellaAdviceSerializer::class) PagellaAdvice> = emptyList(),
    @SerialName("unknown_model") val unknownModel: Int = 0,
)
/**
 * app-pagella-effort-28-11 (nota di win-supervisor, 28/11): dal contratto 1.103 un consiglio della pagella è un oggetto, cioè per un
 * tipo di lavoro ([kind]) il modello che sbaglia meno ([better]) e quello che sbaglia di più ([worse]), coi tassi di difetti da 0 a 1.
 * L'app lo leggeva come stringa: finché la lista era vuota non se ne accorgeva nessuno, col primo consiglio Rendiconti non si sarebbe
 * più letto. Una stringa resta leggibile come [text] (PagellaAdviceSerializer).
 */
@Serializable data class PagellaAdvice(
    val kind: String = "", val better: String = "", val worse: String = "",
    @SerialName("rate_better") val rateBetter: Double? = null, @SerialName("rate_worse") val rateWorse: Double? = null, val text: String? = null,
)
object PagellaAdviceSerializer : kotlinx.serialization.json.JsonTransformingSerializer<PagellaAdvice>(PagellaAdvice.serializer()) {
    override fun transformDeserialize(element: kotlinx.serialization.json.JsonElement): kotlinx.serialization.json.JsonElement =
        if (element is kotlinx.serialization.json.JsonPrimitive && element.isString) kotlinx.serialization.json.JsonObject(mapOf("text" to element)) else element
}
@Serializable data class PagellaRow(
    val model: String, val kind: String, val n: Int, val enough: Boolean = false, val defects: Int? = null, val rate: Double? = null,
    val efforts: Map<String, Int> = emptyMap(),
    /** Contratto 1.167 (app-pagella-effort-28-11): la riga divisa per effort, nell'ordine low, medium, high, xhigh, max, altri, null. */
    @SerialName("by_effort") val byEffort: List<PagellaEffort> = emptyList(),
)
/** Un effort di una riga della pagella: `defects` e `rate` (0..1) solo da `min` casi in su, come la riga; `effort` null se non si sa. */
@Serializable data class PagellaEffort(val effort: String? = null, val n: Int = 0, val enough: Boolean = false, val defects: Int? = null, val rate: Double? = null)

@Serializable data class SeguitiPage(
    val at: Long = 0, val rimasto: List<RimastoItem> = emptyList(), val altrove: List<AltroveRun> = emptyList(), val promemoria: List<Promemoria> = emptyList(),
    @SerialName("promemoria_scattati") val promemoriaScattati: List<PromemoriaFired> = emptyList(),
)

/** Contratto 1.100, `state.prima_raccolta`: assente se non è mai partita e quando è finita col primo giro fatto. `status`: running, ask, interrupted, done. */
@Serializable data class PrimaRaccoltaSummary(val status: String = "", val done: Int = 0, val total: Int = 0, val ask: Boolean = false, @SerialName("first_round_at") val firstRoundAt: Long? = null)
/** Una sezione: con `n` 0 `text` è null e `why` e `when` dicono perché è vuota e quando si riempie. `dove` è una schermata con «Portami lì». */
@Serializable data class PrimaRaccoltaSection(val key: String, val dove: String? = null, val n: Int = 0, val text: String? = null, val why: String? = null, @SerialName("when") val whenFills: String? = null)
/** Il primo giro della master: `cost` è la frase da mostrare prima del tocco, `at` quando è partito. */
@Serializable data class PrimaRaccoltaFirstRound(val at: Long? = null, val cost: String? = null)
/** Contratto 1.100, op `prima_raccolta`. `status` può anche essere none; `consent` null finché non si risponde a `ask_text`. */
@Serializable data class PrimaRaccoltaPage(
    val at: Long = 0, val status: String = "none", val done: Int = 0, val total: Int = 0, val consent: Boolean? = null,
    @SerialName("ask_text") val askText: String? = null, val cost: Int = 0, val sections: List<PrimaRaccoltaSection> = emptyList(),
    @SerialName("first_round") val firstRound: PrimaRaccoltaFirstRound? = null,
    /** Contratto 1.139: la domanda breve mentre è aperta, se no null. */
    val ask: PrimaRaccoltaAsk? = null,
)
/** Contratto 1.139: `text` una riga, `note` la riga piccola sotto, `yes` e `later` i due tasti, nella lingua del relay. */
@Serializable data class PrimaRaccoltaAsk(
    val text: String = "", val note: String? = null, val yes: String = "", val later: String = "", @SerialName("first_round") val firstRound: Boolean = false,
)
@Serializable data class ProveSummary(val n: Int = 0, val builds: Int = 0, val red: Int = 0, val ko: Int = 0)
@Serializable data class DecisionsSummary(val n: Int = 0, val here: Int = 0, val tasks: Int = 0, val snoozed: Int = 0)

/**
 * Contratto 1.113: `state.tocca`, un solo conto di Tocca a te per home, menu e registro. `prove` = le prove più le decisioni con
 * `prova`; `decidi` = le altre decisioni; `n` la somma. `today`: le voci chiuse da sole dal riordino del relay da mezzanotte.
 */
@Serializable data class ToccaState(val n: Int = 0, val prove: Int = 0, val decidi: Int = 0, val today: ToccaToday? = null, val rispondi: Int = 0)
/**
 * Contratto 1.151 (app-riall-1-dati-16-11): `attese` è la lista unica di ciò che aspetta la persona. [rev] cambia quando entra o
 * esce una voce, o ne cambiano titolo o tasti; [closed] le voci chiuse negli ultimi 10 minuti, da chiunque (cade per prima sopra gli 8 KB).
 */
/** Contratto 1.162: le tappe della prova di un compito; `key` test | ci | prerelease | proof, `state` todo | run | ok | ko. */
@Serializable data class ProofSteps(val task: String = "", val items: List<ProofStep> = emptyList())
@Serializable data class ProofStep(val key: String = "", val label: String = "", val state: String = "todo", val at: Long? = null)
@Serializable data class AtteseState(val rev: String = "", val n: Int = 0, val closed: List<AtteseClosed>? = null)
@Serializable data class AtteseClosed(val id: String, val at: Long = 0)
@Serializable data class ToccaToday(val n: Int = 0, val items: List<ToccaClosed> = emptyList())
/** `kind` = pause, prova o needs_you; `rule` 1-4: build più nuova, compito chiuso, richiesta doppia, ferma da 7 giorni. */
@Serializable data class ToccaClosed(val task: String, val short: String? = null, val kind: String = "", val rule: Int = 0, val at: Long = 0)

/** Contratto 1.99, op `prove`. `dove` è una chiave libera che l'app traduce in una schermata. */
@Serializable data class ProveItem(val id: Long, val task: String, val short: String? = null, val title: String? = null, val session: String? = null, val project: String? = null, val build: String = "", val dove: String? = null, val fai: String = "", val atteso: String = "", val at: Long = 0, val wid: String? = null, @SerialName("silence_until") val silenceUntil: Long? = null, @SerialName("silence_ok") val silenceOk: Boolean? = null)
@Serializable data class ProveGroup(val build: String, val n: Int = 0, val at: Long = 0, val tasks: List<String> = emptyList(), val prove: List<ProveItem> = emptyList())
@Serializable data class ProveKo(val id: Long, val task: String, val short: String? = null, val build: String = "", val dove: String? = null, val fai: String = "", val atteso: String = "", val text: String = "", val at: Long = 0)
@Serializable data class ProveRed(val task: String, val short: String? = null, val reason: String? = null, val at: Long = 0)
/**
 * Contratto 1.134: una prova sola, dall'op `prove` con `arg` = il suo numero (app-prova-link-10-11). `state` `todo | ok | ko | red`;
 * `text` le parole della persona per `ko`, il motivo del controllo rosso per `red`; `at` l'ora dell'esito, o di quando è stata scritta.
 * `short`, `title`, `session`, `project` null se il compito non è più nel registro.
 */
@Serializable data class ProvaOne(
    val id: Long, val task: String = "", val short: String? = null, val title: String? = null, val session: String? = null, val project: String? = null,
    val build: String = "", val dove: String? = null, val fai: String = "", val atteso: String = "", val state: String = "todo", val text: String? = null, val at: Long = 0,
    /** Contratto 1.137: i file da guardare della prova. */
    val files: List<WaitFile>? = null,
)
@Serializable data class ProvePage(val at: Long = 0, val n: Int = 0, val builds: Int = 0, val groups: List<ProveGroup> = emptyList(), val ko: List<ProveKo> = emptyList(), val red: List<ProveRed> = emptyList())

/** Contratto 1.99, op `decisioni`. `kind`: pause, ok, needs_you; `where`: here o pc. */
@Serializable data class DecisionItem(
    val kind: String = "", val task: String? = null, val short: String? = null, val title: String? = null, val session: String? = null, val project: String? = null,
    val reason: String? = null, val since: Long = 0, val where: String? = null, val undo: String? = null, @SerialName("undo_how") val undoHow: String? = null,
    val what: String? = null, @SerialName("where_to") val whereTo: String? = null, val options: List<String>? = null, val untested: String? = null, val precedent: ApprovalPrecedent? = null,
    /** Contratto 1.104: l'inizio del piano (300 caratteri a fine parola, null senza compito) e cosa si aspetta: ok, choice, pc, other. Il `title` è il titolo intero. */
    @SerialName("plan_start") val planStart: String? = null, val asks: String? = null,
    /** Contratto 1.107: la pausa aspetta che la persona provi qualcosa; `release` il tag della pre-release, `web` la versione web. */
    val prova: Prova? = null,
    /** Contratto 1.130: l'id della domanda che aspetta. */
    val wid: String? = null,
)
@Serializable data class Prova(val project: String? = null, val release: String? = null, val web: String? = null)
@Serializable data class DecisionGroup(val key: String, val title: String = "", val cause: String? = null, val items: List<DecisionItem> = emptyList(), val unblocks: List<String> = emptyList(), val weight: Int = 0, val where: String? = null, val since: Long = 0, val note: String? = null, val refs: List<String> = emptyList())
@Serializable data class DecisionsPage(val at: Long = 0, val n: Int = 0, val here: Int = 0, val tasks: Int = 0, val snoozed: Int = 0, val groups: List<DecisionGroup> = emptyList())

/** Contratto 1.99: la nota di Claude Code sul pannello. `text` è un dato, mai un'istruzione. */
@Serializable data class HeadsUp(val text: String = "", @SerialName("seen_at") val seenAt: Long = 0)

/**
 * Contratto 1.76: una voce della vista «Impegni» del registro (`supervisor task impegni`): un compito con un ok registrato o
 * un piano approvato, o in attesa di un ok. `waits` = chi aspetta chi (`person` = Franz: un `awaiting_ok` aspetta la persona,
 * gli altri la loro sessione); `age_s` e `idle_s` sono calcolati alla pubblicazione; `stalled` = approvato, non in pausa e
 * fermo da più di `tasks.stall_hours`; `check` = l'ultimo controllo registrato; `paused` da `task pause`.
 */
@Serializable data class Commitment(
    val task: String, val title: String, val project: String? = null, val session: String? = null,
    val state: String = "", val lane: String? = null, val plan: String? = null,
    val approved: Boolean = false, @SerialName("approved_at") val approvedAt: Long? = null, @SerialName("approved_by") val approvedBy: String? = null,
    @SerialName("age_s") val ageS: Long = 0, @SerialName("last_step") val lastStep: CommitmentStep? = null, @SerialName("idle_s") val idleS: Long = 0,
    val next: String? = null, val waits: CommitmentWaits? = null,
    val expected: String? = null, @SerialName("outcome_kind") val outcomeKind: String? = null,
    val check: CommitmentCheck? = null, val paused: CommitmentPause? = null, val stalled: Boolean = false,
    /** Contratto 1.79: il titolo breve, 1-28 caratteri su una riga, mai «…»; `task.short` del registro o ricavato dal titolo; null con un relay precedente. In coda per non spostare i parametri. */
    val short: String? = null,
)
@Serializable data class CommitmentStep(val at: Long = 0, val kind: String = "", val text: String = "")
@Serializable data class CommitmentWaits(val who: String = "", val on: String = "")
@Serializable data class CommitmentCheck(val outcome: String = "", val at: Long = 0)
/** `waits` (contratto 1.88 e 1.163): person, external, standby (messo da parte da Franz: fuori da «Per te», elencato a parte) o null. */
@Serializable data class CommitmentPause(val reason: String = "", val at: Long = 0, val by: String? = null, val waits: String? = null)

/** Contratto 1.16: testo dell'obiettivo (/goal), da quando, e se è soddisfatto quando il PC lo sa dire. */
@Serializable data class Goal(val text: String, val since: Long, val met: Boolean? = null)

/**
 * Il modello come lo scrive Claude Code: `id` completo (il suffisso `[1m]` dice la finestra da 1M) e nome breve.
 * Dal vivo `label` arriva null (visto il 16/09 08:09 su tutte le sessioni): il nome si ricava dall'id con `ModelText`.
 */
@Serializable data class Model(val id: String, val label: String? = null)

@Serializable data class QuotaAccount(
    val h5: Int? = null, val w7: Int? = null,
    @SerialName("reset_w7") val resetW7: Long? = null, val stale: Boolean = false,
    /** Contratto 1.3: quando riparte la finestra di 5 ore (epoch in secondi); `reset_w7` resta il reset settimanale. */
    @SerialName("reset_h5") val resetH5: Long? = null,
    /** Contratto 1.8: «personal» o «work»; assente con un relay precedente. */
    val kind: String? = null,
    /** Contratto 1.86: la quota della settimana ora per ora; assente senza reset o senza campioni. */
    @SerialName("w7_points") val w7Points: WeekPoints? = null,
    /** Contratto 1.86: da dove viene la settimana, in punti di `w7`; assente finché il conto non è completo. */
    @SerialName("w7_origins") val w7Origins: WeekOrigins? = null,
)

/** `start` = `reset_w7` meno 7 giorni; `steps` = [ora da `start`, percentuale], una voce a ogni cambio, vale fino alla dopo. */
@Serializable data class WeekPoints(val start: Long, val steps: List<List<Int>>)

/** Punti di `w7` per origine (un decimale, la somma è `w7`). */
@Serializable data class WeekOrigins(val sessions: Double, val automations: Double, val requests: Double)

/**
 * Contratto 1.176 (app-preferiti-12-12): una sottocartella di un gruppo preferito, o la parte comune di un preferito. `path` assoluto
 * (realpath); `open` e `session` = una sessione gira lì, e quale.
 */
@Serializable data class FavoriteChild(val path: String, val name: String, val open: Boolean = false, val session: String? = null)

/** Un preferito, nell'ordine d'aggiunta. `group` = si apre col foglio di `children` (dalla più recente, al più 60); `missing` = sparita. */
@Serializable data class Favorite(
    val path: String, val name: String, val group: Boolean = false, val open: Boolean = false, val session: String? = null,
    /** Nullabili: un null del relay non deve far cadere la lettura di tutto lo stato (il Json non forza i null ai valori predefiniti). */
    val missing: Boolean? = null, val children: List<FavoriteChild>? = null,
)

/** Contratto 1.177: le impostazioni che l'ospite vede di sé (le altre, tetto e avvisi, le sa solo Franz). */
@Serializable data class GuestSettings(
    @SerialName("new_sessions") val newSessions: Boolean = true,
    @SerialName("new_pratiche") val newPratiche: Boolean = true,
    val past: Boolean = true,
    /** `AAAA-MM-GG`, valida fino alle 23:59:59 locali; null = mai. */
    val expires: String? = null,
)

/** Contratto 1.177: il consumo della settimana. `pct` null finché non si sa; `cap` null = senza tetto; `near` = oltre l'80% del tetto. */
@Serializable data class GuestUsage(
    val pct: Double? = null, val cap: Int? = null,
    @SerialName("at_cap") val atCap: Boolean = false, val near: Boolean = false,
)

/** Contratto 1.177: chi è l'ospite e su che cartella (`folder` = l'ultimo pezzo del percorso). */
@Serializable data class Guest(
    val name: String, val folder: String,
    val settings: GuestSettings = GuestSettings(), val usage: GuestUsage = GuestUsage(), val expired: Boolean = false,
)

@Serializable data class Project(
    /** `account` manca nello stato dell'ospite (contratto 1.177: solo path, name, last_used). */
    val path: String, val name: String, val account: String = "",
    /** Contratto 1.13: epoch s della trascrizione più recente della cartella nel suo account, null se non ce n'è. */
    @SerialName("last_used") val lastUsed: Long? = null,
)
/**
 * Contratto 1.17: `items` = i lavori di stanotte nell'ordine di esecuzione, sempre presente (anche vuoto) per un relay
 * che la supporta; null = relay precedente, l'app chiede di aggiornare claude-master.
 */
@Serializable data class Night(
    val queued: Int = 0, val running: String? = null, val items: List<NightItem>? = null,
    /** Contratto 1.44: l'ultimo rapporto della notte; null senza rapporto o con un relay precedente. */
    val report: NightReportRef? = null,
    /** Contratto 1.49: `night_add` accetta `master` (`RecapAgenda.NIGHT_TARGET`); false con un relay precedente. */
    val master: Boolean = false,
)

/** Contratto 1.44: `date` = giorno ISO del rapporto, `generated_at` = epoch s. */
@Serializable data class NightReportRef(val date: String, @SerialName("generated_at") val generatedAt: Long)

/** Un lavoro della notte (1.17): `prompt` su una riga, tagliato a fine parola entro 160; `started` null finché non parte. */
@Serializable data class NightItem(
    val id: String, val dir: String, val name: String, val prompt: String, val added: Long, val started: Long? = null,
)
@Serializable data class RecapItem(val project: String, val done: String, val next: String? = null)
@Serializable data class Recap(val date: String = "", val items: List<RecapItem> = emptyList())

/**
 * Contratto 1.185 (app-pubblica-avanzamento-27-12): a che punto è l'uscita di un ok che dice dove esce. `state` wait (niente ancora
 * partito, `items` vuoto), run, ko (una ferma e nessuna in corso), ok (tutte, `end` l'ora dell'ultima; resta 10 minuti). `items` può
 * crescere. `why`, solo su ko: il nome del primo passo fallito nel workflow.
 */
@Serializable data class ExitItem(val name: String, val state: String = "run", val at: Long = 0, val url: String? = null, val why: String? = null)
@Serializable data class Exit(
    val task: String, val short: String? = null, val session: String? = null, @SerialName("ok_at") val okAt: Long = 0, val state: String = "wait",
    val end: Long? = null, val items: List<ExitItem> = emptyList(),
)

@Serializable data class State(
    val v: Int, val ts: Long, val host: String,
    /** Contratto 1.43: epoch s della pubblicazione (decimali ammessi); `ts` resta l'ora di raccolta. Null con un relay precedente. */
    @SerialName("published_at") val publishedAt: Double? = null,
    val sessions: List<Session> = emptyList(),
    val quota: Map<String, QuotaAccount> = emptyMap(),
    val projects: List<Project> = emptyList(),
    val night: Night = Night(), val recap: Recap = Recap(),
    /** Contratto 1.64: le cartelle madri dove `project_new` può creare un progetto; assente con un relay precedente. */
    @SerialName("project_parents") val projectParents: List<String>? = null,
    /** Contratto 1.176: i preferiti nell'ordine d'aggiunta; assente quando non ce n'è nessuno (con `fav_add` in `ops` = elenco vuoto). */
    val favorites: List<Favorite>? = null,
    /** Contratto 1.177: presente solo nello stato del canale di un ospite (`g/<gid>/state`); l'app è in modo ospite. */
    val guest: Guest? = null,
    /** Contratto 1.66: quello che serve a Franz, dalla voce più vecchia; assente quando non c'è niente. */
    val attention: List<Attention>? = null,
    /** Contratto 1.19: presente = il relay accetta «Condividi»; `max_bytes` vale sulla stringa cifrata `enc`. */
    val share: Share? = null,
    /** Contratto 1.12: modelli ed effort che il selettore di una sessione accetta; null con un relay precedente. */
    val choices: Choices? = null,
    /** Contratto 1.21: le op di /cmd che questo relay esegue; null con un relay precedente (vale la lista del contratto). */
    val ops: List<String>? = null,
    /** Contratto 1.25: i comandi slash che il relay consente (senza «/»); null con un relay precedente. */
    val slash: List<String>? = null,
    /** Contratto 1.32: i dispositivi accoppiati, nell'ordine di accoppiamento; null con un relay precedente. */
    val devices: List<Device>? = null,
    /** Contratto 1.33: le azioni ricorrenti della master, dall'ultima usata in cima, al massimo 8; null senza lista. */
    val recurring: List<Recurring>? = null,
    /** Contratto 1.37: i compiti che aspettano l'ok, dal più vecchio; vuota con un relay precedente. */
    val approvals: List<Approval> = emptyList(),
    /** Contratto 1.83: le domande aperte dei server MCP, dalla più vecchia; assente = nessuna. */
    val elicitations: List<Elicitation> = emptyList(),
    /** Contratto 1.84: i token di oggi per sessione, dal più grande; null con un relay precedente. */
    @SerialName("usage_today") val usageToday: List<UsageToday>? = null,
    /** Contratto 1.84: i suggerimenti della master, dal più recente, al massimo 6; null con un relay precedente. */
    val suggestions: List<Suggestion>? = null,
    /** L'ordine delle sezioni della home; null = predefinito (rules.HomeOrder). */
    @SerialName("home_order") val homeOrder: List<String>? = null,
    val prove: ProveSummary? = null, val decisions: DecisionsSummary? = null,
    /** Contratto 1.113: il conto unico di Tocca a te e le chiusure di oggi; null con un relay precedente. */
    val tocca: ToccaState? = null,
    /** Contratto 1.151: la firma della lista unica; null con un relay precedente, che si legge come prima. */
    val attese: AtteseState? = null,
    /** Contratto 1.100: la riga della prima raccolta nella home. */
    @SerialName("prima_raccolta") val primaRaccolta: PrimaRaccoltaSummary? = null,
    /** Contratto 1.102: la voce «Da seguire» nella home. */
    val seguiti: SeguitiSummary? = null,
    /** Contratto 1.106: «Da guardare», l'ultima versione di ogni lavoro consegnato non ancora visto; assente a indice vuoto. */
    val results: ResultsSummary? = null,
    /** Contratto 1.132: quanti Monitoraggi, quanti da guardare, l'ora dell'ultimo valore; assente senza monitoraggi. */
    val monitors: MonitorsSummary? = null,
    /** Contratto 1.75: una voce per macchina confermata, dalla fotografia del poller. */
    @SerialName("hosts_status") val hostsStatus: List<HostStatus> = emptyList(),
    /** Contratto 1.76: la vista «Impegni» del registro, prima i fermi poi per `idle_s`; null con un relay precedente, vuota senza impegni. */
    val commitments: List<Commitment>? = null,
    /** Contratto 1.90: quanto è pesante la macchina e cosa farci; null con un relay precedente o se la lettura fallisce. */
    val system: SystemStatus? = null,
    /** Contratto 1.95: plugin con un aggiornamento, per account; null con un relay precedente. */
    val plugins: PluginsSummary? = null,
    /**
     * Contratto 1.164: gli stessi numeri di `kpi_suggestions_7d` in ogni push, così «% accettati» cambia subito dopo un Accetta;
     * null con un relay precedente o se lo storico non si legge, e allora vale l'op `kpi`.
     */
    @SerialName("suggestions_7d") val suggestions7d: KpiSuggestions? = null,
    /** Contratto 1.173: le schede «Comando di root», in attesa, in esecuzione e chiuse da meno di un'ora; null con un relay precedente. */
    val root: List<RootRequest>? = null,
    /** Contratto 1.198: le note; null senza la cartella, con un relay precedente o con l'accesso limitato. */
    val notes: NotesState? = null,
    /** Contratto 1.189: il dispositivo che può approvare i comandi di root; null = nessuno, o un supervisor di prima. */
    @SerialName("root_device") val rootDevice: RootDevice? = null,
    /** Contratto 1.185: le uscite in corso, dall'ok più recente, al massimo 6; assente quando non esce niente. */
    val exits: List<Exit>? = null,
    /** Contratto 1.188: cambia quando cambia la risposta di `works_all`; assente = la lettura non è riuscita, o un relay precedente. */
    @SerialName("works_all_rev") val worksAllRev: String? = null,
)

/**
 * Contratto 1.173 (app-root-approva-07-12): una richiesta di comando di root. I campi del servizio approva-root arrivano intatti:
 * `comando` è l'argv risolto che il servizio eseguirà, ed è quello che l'app mostra e da cui ricalcola il valore da firmare
 * ([it.pixelbox.cmwatch.crypto.RootFirma.valoreD]). `consueto` false chiede la seconda conferma, col perché in `fuori_elenco`;
 * `avviso` si mostra sempre. Dopo la firma `firmata` e `iniziata`; con `finita` l'uscita, la durata e la coda di stdout e stderr.
 */
@Serializable data class RootRequest(
    val id: String, val sessione: String, val motivo: String = "", val comando: List<String>,
    @SerialName("comando_testo") val comandoTesto: String, val sfida: String, val creata: Long, val scade: Long,
    val consueto: Boolean = false, @SerialName("fuori_elenco") val fuoriElenco: String? = null, val avviso: String? = null,
    val stato: String = "in_attesa", val firmata: Long? = null, val iniziata: Long? = null,
    val exit: Int? = null, @SerialName("durata_s") val durataS: Long? = null, val coda: String? = null, val troncato: Boolean = false,
) {
    val statoNoto: RootStato get() = RootStato.entries.firstOrNull { it.wire == stato } ?: RootStato.ALTRO
}

/** Contratto 1.189: `id` è l'uid di `devices`, e si confronta quello, non il nome. */
@Serializable data class RootDevice(val id: String, val name: String? = null, val kind: String? = null, val since: Long? = null)

enum class RootStato(val wire: String) {
    IN_ATTESA("in_attesa"), IN_ESECUZIONE("in_esecuzione"), FINITA("finita"), SCADUTA("scaduta"), ANNULLATA("annullata"),
    RIFIUTATA("rifiutata"), FIRMA_NON_VALIDA("firma_non_valida"), SCONOSCIUTA("sconosciuta"), ALTRO(""),
}

/**
 * Contratto 1.90: `level`, `load_level` e `mem_level` sono green, yellow o red; `level` il peggiore dei due. Lo stato
 * tagliato a 8 KB arriva spesso con `consumers` vuoto: il livello e i consigli valgono lo stesso.
 */
/** Una macchina di `state.hosts_status`: `up` false quando l'ultima lettura è fallita; la RAM è in byte. */
@Serializable data class HostStatus(val name: String, val up: Boolean = false, @SerialName("ram_used") val ramUsed: Long? = null, @SerialName("ram_total") val ramTotal: Long? = null)

@Serializable data class SystemStatus(
    val at: Long, val cores: Int, val load1: Double,
    @SerialName("load_per_core") val loadPerCore: Double,
    @SerialName("mem_total_mb") val memTotalMb: Int,
    @SerialName("mem_available_mb") val memAvailableMb: Int,
    val level: String, @SerialName("load_level") val loadLevel: String, @SerialName("mem_level") val memLevel: String,
    val consumers: List<SystemConsumer> = emptyList(), val advice: List<SystemAdvice> = emptyList(),
    /** Contratto 1.91: i processi bloccati sul ponte grafico, fuori da `load_per_core`; null se non ce ne sono. */
    val stuck: SystemStuck? = null,
)

/** Contratto 1.95: il riassunto nello stato; `checked_at` null se i marketplace non sono mai stati controllati. */
@Serializable data class PluginsSummary(@SerialName("checked_at") val checkedAt: Long? = null, val accounts: List<PluginsAccountSummary> = emptyList())
@Serializable data class PluginsAccountSummary(val account: String, val updates: List<String> = emptyList())

/** Contratto 1.95: il risultato dell'op `plugins`, l'elenco intero per account. */
@Serializable data class PluginsPage(@SerialName("checked_at") val checkedAt: Long? = null, val accounts: List<PluginsAccount> = emptyList())
@Serializable data class PluginsAccount(val account: String, val plugins: List<Plugin> = emptyList(), val skills: List<Skill> = emptyList())

/** `latest` null quando il marketplace non lo dice; `update` true se `latest` è più nuova, null se non si sa. */
@Serializable data class Plugin(
    val id: String, val name: String, val marketplace: String? = null, val scope: String? = null,
    val installed: String? = null, val latest: String? = null, val update: Boolean? = null,
)

/** `source` = account, «repo@commit», «link:destinazione» o local; le skill non si aggiornano dall'app. */
@Serializable data class Skill(val name: String, val version: String? = null, val source: String? = null)

/** Contratto 1.91: `since` = l'avvio del più vecchio (epoch s), `units` = le unità di systemd da cui vengono. */
@Serializable data class SystemStuck(val count: Int, val since: Long, @SerialName("rss_mb") val rssMb: Int, val units: List<String> = emptyList())

/** Contratto 1.90: `cpu` in percento di un core, sommato sui processi del gruppo (claude, chrome_bridge, relay, other). */
@Serializable data class SystemConsumer(val group: String, val count: Int, val cpu: Double, @SerialName("rss_mb") val rssMb: Int)

/** Contratto 1.90: `text` già scritto dal relay; `action` null = solo parole (heavy_job, low_memory). */
@Serializable data class SystemAdvice(val id: String, val kind: String, val level: String, val text: String, val action: SystemAction? = null)

/** Contratto 1.90: op `sys_kill` con arg «pid:procStart», o `close` con i nomi delle sessioni. */
@Serializable data class SystemAction(val op: String, val arg: String, val label: String)

/** Contratto 1.43: da quando lo stato vale per il PC, cioè la pubblicazione; `ts` con un relay precedente. */
val State.publishedTs: Long get() = publishedAt?.toLong() ?: ts

/**
 * Contratto 1.32: un dispositivo accoppiato come lo vede il PC. `kind` = phone, watch, tablet, chromebook o null se non si
 * sa; `seen` = epoch s dell'ultima lettura (`/seen`), null se non è mai arrivata. Contratto 1.89: `seen` comprende l'ultimo
 * arrivo tenuto dal relay, `cmd_at` = l'ultimo comando con l'uid del dispositivo (assente se non ce n'è uno).
 */
@Serializable data class Device(
    val uid: String, val name: String, val kind: String? = null, val seen: Long? = null,
    @SerialName("cmd_at") val cmdAt: Long? = null,
) {
    /** Contratto 1.89: l'ultimo segno di vita, il più recente fra lettura e comando; null se non c'è nessuno dei due. */
    val lastSign: Long? get() = listOfNotNull(seen, cmdAt).maxOrNull()
}

/**
 * Contratto 1.33: un'azione ricorrente della master (Franz, 04/10 20:24). `param` = il prompt aspetta un pezzo da
 * aggiungere (un link, un numero di release): va nel campo col cursore in fondo, senza invio diretto.
 */
@Serializable data class Recurring(val id: String, val label: String, val prompt: String, val param: Boolean = false)

/** Contratto 1.12: l'id del modello è quello completo di `model.id` (col suffisso `[1m]` dove c'è). */
@Serializable data class Choices(val models: List<Model> = emptyList(), val efforts: List<String> = emptyList())

/**
 * Contratto 1.19 «Condividi»; 1.28: `any` = il relay accetta file di qualunque formato (non solo JPEG e PNG), con `name`
 * nel blob di /share; false con un relay precedente.
 */
@Serializable data class Share(
    @SerialName("max_bytes") val maxBytes: Int, val any: Boolean = false,
    /** Contratto 1.48: il relay accetta il file a pezzi (/share/<id>/parts e meta) fino a `max_parts_bytes` sul file intero. */
    val parts: Boolean = false,
    @SerialName("max_parts_bytes") val maxPartsBytes: Long? = null,
    /** Contratto 1.50: quanti allegati vanno in un `report` solo, id separati da virgola; null = uno per report. */
    val multi: Int? = null,
)

@Serializable data class Event(
    val key: String, val kind: EventKind, val session: String? = null, val account: String? = null,
    val ts: Long, val title: String, val body: String = "", val ref: String? = null,
    /** Contratto 1.56: titolo e corpo senza segreti, solo quando il relay ha nascosto qualcosa. */
    val preview: EventPreview? = null,
    /** Contratto 1.58, `quota_limit`: epoch del reset o null, "5h" | "week", l'altro account, le strade in ordine. */
    @SerialName("reset_at") val resetAt: Long? = null,
    val window: String? = null,
    @SerialName("other_account") val otherAccount: String? = null,
    /** `quota_limit` con window "model": l'etichetta dell'altro modello per la strada `other_model` (es. «Opus 5.5»). */
    @SerialName("other_model") val otherModel: String? = null,
    val actions: List<String>? = null,
    /** Contratto 1.61, `turn_failed`: il motivo in una riga (senza segreti) e il testo che fa continuare la sessione. */
    val reason: String? = null,
    @SerialName("continue_text") val continueText: String? = null,
    /** Contratto 1.62: Franz è al PC su quella sessione; l'evento si mostra senza suono né vibrazione. */
    val quiet: Boolean = false,
    /** Contratto 1.78: sui `task_check` l'esito (true = verde), perché il titolo non porta più ✓ o ✗; null sugli altri eventi e con un relay precedente. */
    val ok: Boolean? = null,
    /** Contratto 1.68, `attention_reminder`: il kind della voce di `state.attention` che aspetta ancora. */
    @SerialName("attention_kind") val attentionKind: String? = null,
    /** Contratto 1.160, `attention_closed`: l'id dell'attesa della voce chiusa (null se la voce non ne ha una). */
    val wid: String? = null,
    /** Relay 0.8.30: il `turn_failed` chiuso, riscritto senza `continue_text` e con l'ora della chiusura. */
    @SerialName("settled_at") val settledAt: Long? = null,
    /** Contratto 1.193, `attention_reminder` di una scheda urgente (mai quiet): il motivo e la riga semplice. */
    val urgent: Boolean = false, val urgency: Urgency? = null,
) {
    /** Titolo e corpo per notifiche e schermata di blocco (contratto 1.56), senza emoji né simboli di stato (Franz, 22/10). */
    val shareTitle: String get() = it.pixelbox.cmwatch.rules.Emoji.strip(preview?.title ?: title)
    val shareBody: String get() = it.pixelbox.cmwatch.rules.Emoji.strip(preview?.body ?: body)
}

@Serializable data class EventPreview(val title: String, val body: String = "")

/** Contratto 1.194: una frase del filmato, coi secondi. */
@Serializable data class FilmWord(val from: Double = 0.0, val to: Double = 0.0, val text: String = "")

/** Contratto 1.194: la risposta di `film_words`. `voice` null = non si sa; `why` = perché le parole mancano (no_model, busy, memory, failed, late, no_ffmpeg). */
@Serializable data class FilmWords(val duration: Double? = null, val voice: Boolean? = null, val words: List<FilmWord> = emptyList(), val why: String? = null)

@Serializable data class Cmd(
    val id: String, val op: CmdOp, val session: String? = null, val arg: String? = null,
    val issued: Long, val by: String,
    /**
     * Contratto 1.13: il primo messaggio di un `launch`. Assente, non scritto: un comando senza messaggio resta identico
     * a prima, e un relay vecchio lancia senza messaggio invece di uno a metà.
     */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val text: String? = null,
    /** Contratto 1.22: "phone" o "watch", per il prefisso del prompt e l'`origin` della trascrizione. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val device: String? = null,
    /** Contratto 1.34: `file` a pezzi (/file/<id>/parts e /meta). Assente, non scritto: un relay vecchio scrive il nodo unico. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val parts: Boolean? = null,
    /** Contratto 1.195: 1 = la risposta in /result compressa. Lo mette FirebaseTransport; assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val z: Int? = null,
    /** Contratto 1.195, `file`: una PNG in WebP senza perdita, da guardare. Assente, non scritto: arriva il file com'è. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val webp: Boolean? = null,
    /** Contratto 1.194, `report` con un filmato solo: le parole rilette, al posto di quelle automatiche; un elenco vuoto = nessuna. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val words: List<FilmWord>? = null,
    /**
     * Contratto 1.171 (app-file-originali-ricevuti-02-12): `file` con la riduzione chiesta dall'utente, solo dopo un rifiuto «too large»
     * che porta `fit`. Assente, non scritto: senza, il relay manda l'originale o lo rifiuta.
     */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val fit: Boolean? = null,
    /** Contratto 1.42: `prompt` dettato nella modalità live; il relay aggiunge il testo d'istruzioni vocale. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val voice: Boolean? = null,
    /** Contratto 1.42: `approve` dalla modalità live ("live"), con le conferme date; il relay rifiuta un live con meno di 2. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val via: String? = null,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val confirmations: Int? = null,
    /** Contratto 1.47, `agenda_set`: done | snooze | remove | pass. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val action: String? = null,
    /** Contratto 1.47: `AAAA-MM-GG` di uno snooze. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val until: String? = null,
    /** Contratto 1.47: «claude» o l'`owner` dell'agenda, per un pass. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val blocks: String? = null,
    /**
     * Contratto 1.52: `answer` e `allow_all`, l'id della domanda a cui l'utente ha risposto, fissato al tocco e salvato nella
     * coda offline. Il relay non preme tasti se la domanda aperta è un'altra. Assente, non scritto.
     */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val question: String? = null,
    /** Contratto 1.63: `prompt` da consegnare a quest'ora (epoch s, entro 7 giorni). Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val at: Long? = null,
    /** Contratto 1.64, `project_new`: il secondo tocco, che crea davvero. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val confirm: Boolean? = null,
    /** Contratto 1.64, `project_new`: il primo messaggio della sessione nuova. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val prompt: String? = null,
    /** Contratto 1.65: `prompt` a una sessione chiusa, che il relay riapre e poi le consegna. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val reopen: Boolean? = null,
    /** Contratto 1.176, `fav_add`: true = la cartella è un gruppo. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val group: Boolean? = null,
    /** Contratto 1.177, `share_create` e `share_set`: le impostazioni dell'accesso (vedi [it.pixelbox.cmwatch.rules.ShareSettings]). */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val settings: kotlinx.serialization.json.JsonObject? = null,
    /** Contratto 1.80, `attention_done`: il kind della voce da chiudere (needs_you, turn_blocking, turn_failed, quota_limit, task_red). */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val kind: String? = null,
    /** Contratto 1.80, `attention_done` di un turn_blocking: il `since` della voce. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val since: Long? = null,
    /** Contratto 1.82: `transcript` di una conversazione chiusa (session null); assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val sid: String? = null,
    /** Contratto 1.99, `prova`: ok o ko. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val result: String? = null,
    /** Contratto 1.99, `decisione`: not_now con le ore, drop con la ragione. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val hours: Int? = null,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val reason: String? = null,
    /** Contratto 1.99, `approve`: gli id mostrati sulla card; una lista diversa viene rifiutata. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val also: List<String>? = null,
    /** Contratto 1.100: `prima_raccolta_azione` con `action` consent, si o no; assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val value: String? = null,
    /** Contratto 1.102: `seguiti_azione`, il prodotto e la voce (allinea, ok) o l'id del promemoria (remind_remove); assenti, non scritti. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val product: String? = null,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val key: String? = null,
    /** Contratto 1.103: `conti` e `conti_azione`, il progetto del cliente; assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val project: String? = null,
    /** Contratto 1.106, `result_note`: il secondo del video a cui si riferisce la nota; assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    @SerialName("pos_s") val posS: Double? = null,
    /** Contratto 1.81: `approve`, l'opzione scelta fra `options` dell'ok; assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val choice: String? = null,
    /** Contratto 1.83, `elicit`: le risposte del modulo, {key: valore}. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val content: kotlinx.serialization.json.JsonObject? = null,
    /** Contratto 1.89: l'uid Firebase con cui il dispositivo si è abbinato; lo mette il trasporto. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val uid: String? = null,
    /** Contratto 1.120, `close`: now (o assente), after = quando finisce, force = comunque. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    @SerialName("when") val closeWhen: String? = null,
    /** Contratto 1.155, `close`: true = «Salva e chiudi», prima il passaggio di consegne se serve. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val save: Boolean? = null,
    /** Contratto 1.121, `feedback_app`: i dati tecnici, l'id /share della schermata (solo con `screenshot_ok`), l'hash della bozza. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val tech: Map<String, String>? = null,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val share: String? = null,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    @SerialName("screenshot_ok") val screenshotOk: Boolean? = null,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val hash: String? = null,
    /** Contratto 1.135: l'etag dell'ultima risposta a questa stessa lettura (EtagTransport). Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val etag: String? = null,
    /** Contratto 1.137, `attesa`: la scheda di qualsiasi giro, anche dopo la risposta. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val archive: Boolean? = null,
    /** Contratto 1.163, `standby`: true mette il compito in stand by, false lo riprende. Assente, non scritto. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val on: Boolean? = null,
    /**
     * Contratto 1.173, root_approva e root_registra: la firma del telefono come la vuole approva-root (`{tipo, key_id, firma}` o
     * `{tipo: webauthn, …}`), passata intatta dal relay. Assente, non scritto.
     */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val firma: kotlinx.serialization.json.JsonObject? = null,
    /** Contratto 1.173, root_registra: `keystore` o `webauthn`, la chiave pubblica (SPKI DER base64url), la credenziale WebAuthn. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val tipo: String? = null,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val spki: String? = null,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    @SerialName("credential_id") val credentialId: String? = null,
    /** Contratto 1.173, root_registra: la catena di attestazione del Keystore, un certificato DER base64url per voce. */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val attestazione: List<String>? = null,
)

/**
 * Contratto 1.34: il manifesto di un file a pezzi, in chiaro dentro /file/<id>/meta, scritto dal relay dopo tutti i pezzi.
 * `n` pezzi da 1 MB (l'ultimo più corto), `size` e `sha256` (esadecimale) del file intero.
 */
@Serializable data class FileMeta(
    val n: Int, val size: Long, val sha256: String, val mime: String, val name: String? = null,
    /** Contratto 1.171: l'immagine ridotta su richiesta (`fit`), la sua misura e i byte dell'originale; null per un file com'era. */
    val fitted: Fitted? = null,
    /** Contratto 1.195: il file sul PC, quando qui arriva una copia più leggera (`webp`); null per il file com'è. */
    val original: FileOriginal? = null,
)

/** Contratto 1.195: tipo e byte del file sul PC. */
@Serializable data class FileOriginal(val mime: String = "", val size: Long = 0)

/** Contratto 1.171: la misura in pixel dell'immagine ridotta e quanti byte aveva l'originale. */
@Serializable data class Fitted(val w: Int = 0, val h: Int = 0, @SerialName("from_bytes") val fromBytes: Long = 0)

@Serializable data class CmdResult(
    val id: String, val ok: Boolean, val text: String, val at: Long = 0,
    /** Contratto 1.171: il rifiuto «too large» di un'immagine che il relay sa ridurre; solo con questo l'app offre la versione ridotta. */
    val fit: Boolean = false,
    /** Contratto 1.13: la sessione nata da un `launch`, come in `sessions[].name`; c'è anche se il messaggio non è arrivato. */
    val session: String? = null,
    /** Contratto 1.17: l'id del lavoro accodato da `night_add`. */
    val job: String? = null,
    /** Contratto 1.112: lettura rimpiazzata da una più recente della stessa sessione; si chiude senza avviso. */
    val superseded: Boolean = false,
    /** Contratto 1.135: l'impronta di una lettura riuscita; `unchanged` = uguale all'etag mandato, `text` vuoto (app-letture-leggere-11-11). */
    val etag: String? = null,
    val unchanged: Boolean = false,
    /** Contratto 1.159, op `silence`: la scadenza messa (null con `off`). */
    @SerialName("silence_until") val silenceUntil: Long? = null,
    /** Contratto 1.173: la risposta del servizio approva-root alle op della registrazione (reg_id, nonce, rp_id, scade; stato, impronta). */
    val risposta: kotlinx.serialization.json.JsonObject? = null,
    /** Contratto 1.198: un rifiuto che più tardi può riuscire uguale; false = rimandarlo com'è non serve. */
    val retry: Boolean = false,
    /** Contratto 1.173: il codice di un rifiuto delle op root_* (del servizio: scaduta, gia_usata, firma_non_valida…; del relay: non_installato…). */
    val codice: String? = null,
)

/**
 * Contratto 1.22: una voce della conversazione di una sessione, dalla sua trascrizione. `role` = user, assistant o tool;
 * `id` è opaco e serve solo per le pagine `before`/`after`; `cut` = testo accorciato dal PC oltre 4000 caratteri; `turn`
 * sta sull'ultima voce di un turno chiuso; `files` = i file prodotti in quel passo (percorso sul PC).
 */
@Serializable data class TranscriptEntry(
    val id: String, val role: String, val text: String? = null, val at: Long? = null,
    val tool: String? = null, val note: String? = null, val error: Boolean? = null, val cut: Boolean = false,
    val turn: TranscriptTurn? = null, val files: List<TranscriptFile>? = null,
    /** Da dove è arrivato un messaggio dell'utente (phone, watch, pc); null con un relay che non lo dice. */
    val origin: String? = null,
    /** Contratto 1.99: il tipo dell'esito con cui finisce il messaggio; assente = nessuno. */
    @SerialName("outcome_type") val outcomeType: String? = null,
    /** Scritto a turno in corso e non ancora preso da Claude: «in coda». Poi la stessa voce (stesso id) diventa false. */
    val queued: Boolean = false,
    /** Contratto 1.72: il diff del passaggio, sulle voci tool di Edit, MultiEdit, Write e NotebookEdit. */
    val diff: StepDiff? = null,
    /**
     * Contratto 1.126, sulle voci `separator` fra due conversazioni della stessa sessione: `reason` clear | startup | resume |
     * restart | compact, `memory` none | handoff | all | summary (cosa ricorda la sessione da lì), `handoff` il file annunciato.
     */
    val reason: String? = null, val memory: String? = null, val handoff: String? = null,
)

/** `in` comprende la cache letta e scritta; per il costo del turno conta di più `out`. */
@Serializable data class TranscriptTurn(val started: Long? = null, val ended: Long? = null, @SerialName("in") val input: Long? = null, val out: Long? = null)

@Serializable data class TranscriptFile(val path: String, val mime: String? = null, val size: Long? = null)

/**
 * Contratto 1.72: un pezzo di diff come in `git diff -U3`. `lines` cominciano per «-» (tolta), «+» (aggiunta) o spazio
 * (contesto); `old_start` e `new_start` sono le prime righe del pezzo nelle due versioni.
 */
@Serializable data class Hunk(
    @SerialName("old_start") val oldStart: Int, @SerialName("old_lines") val oldLines: Int,
    @SerialName("new_start") val newStart: Int, @SerialName("new_lines") val newLines: Int,
    val lines: List<String> = emptyList(),
)

/**
 * Contratto 1.72: il diff di un passaggio di modifica. `path` assoluto come in `tool`; `kind` edit | create | overwrite (una
 * stringa: un valore nuovo del relay non rompe la lettura); `added` e `removed` contano tutto il passaggio anche quando
 * `hunks` è tagliato; `cut` = oltre 200 righe, il resto con l'op `diff`.
 */
@Serializable data class StepDiff(
    val path: String, val kind: String = "edit", val added: Int = 0, val removed: Int = 0,
    val hunks: List<Hunk> = emptyList(), val cut: Boolean = false,
)

/** Contratto 1.72: i conteggi delle modifiche della cartella rispetto all'ultimo commit, per la pillola della testata. */
@Serializable data class ChangesCount(val files: Int, val added: Int, val removed: Int, val at: Long = 0)

/**
 * Contratto 1.72: un file della vista «Modifiche». `path` relativo alla radice del repo; `status` modified | added | deleted |
 * renamed | binary (stringa, come `kind`); `size` in byte. Binari, file oltre 1 MB e nomi sensibili arrivano senza `hunks`.
 */
@Serializable data class ChangedFile(
    val path: String, val status: String, val added: Int = 0, val removed: Int = 0, val size: Long? = null,
    val hunks: List<Hunk> = emptyList(), val cut: Boolean = false,
)

@Serializable data class ChangesTotals(val files: Int = 0, val added: Int = 0, val removed: Int = 0)

/**
 * Contratto 1.72: il risultato dell'op `changes`. `source` git | transcript (cartella fuori da git: i passaggi di Claude in
 * questa conversazione); `repo` la radice o null; `base` l'hash corto di HEAD o null (repo senza commit); `cut` = oltre 50
 * file o 2000 righe, e `totals` conta anche i file rimasti fuori.
 */
@Serializable data class ChangesView(
    val source: String, val repo: String? = null, val base: String? = null, val files: List<ChangedFile> = emptyList(),
    val totals: ChangesTotals = ChangesTotals(), val cut: Boolean = false, val at: Long = 0,
)

/** Contratto 1.26: il risultato di `projects`, dal più recente (`last_used` null in fondo); `more` oltre i 60 KB. */
/**
 * Contratto 1.46: una riga dell'agenda come nel TSV. Tutti testo libero: `state` aperto/fatto/sospeso (o altro), `scope`
 * agenzia/personale/postazione, `blocks` chi deve muoversi (franz, claude, terzi, nessuno), `ref` un rimando o "".
 */
@Serializable data class AgendaRow(
    val state: String = "", val scope: String = "", val blocks: String = "", val title: String = "", val ref: String = "",
    /** Contratto 1.47: poche righe su cos'è, perché è lì e cosa serve per chiuderla, già con gli a capo; null = non scritto. */
    val detail: String? = null,
    /** Contratto 1.47: `AAAA-MM-GG`; con stato `sospeso` da quel giorno la scheda conta come aperta. */
    val until: String? = null,
    /** Contratto 1.47: la chiave della riga, scelta dal relay; cambia a ogni modifica. "" con un relay 1.46. */
    val key: String = "",
    /** Contratto 1.79: il titolo breve (colonna 8 dell'agenda o ricavato dal titolo); null con un relay precedente. In coda per non spostare i parametri. */
    val short: String? = null,
)
/** Contratto 1.46: le righe nell'ordine del file; `more` = tagliate sopra i 60 KB. */
@Serializable data class AgendaPage(
    val rows: List<AgendaRow> = emptyList(), val more: Boolean = false,
    /** Contratto 1.47: il valore di `blocks` che indica l'utente («franz» sul PC); null con un relay 1.46. */
    val owner: String? = null,
)
/** Contratto 1.47: l'esito di `agenda_set`, la riga aggiornata con la key nuova. */
@Serializable data class AgendaSetResult(val row: AgendaRow)

/** Contratto 1.77, op `done`: la prova di un compito chiuso (`kind` ∈ release|commit|file|check), con il link quando c'è. */
@Serializable data class DoneProof(val kind: String = "", val value: String = "", val url: String? = null)
/** Un compito chiuso in un giorno; `outcome` ∈ green|cancelled|failed; `project` come `sessions[].project`. */
@Serializable data class DoneRow(
    val task: String, val title: String = "", val project: String? = null, val session: String? = null,
    val at: Long = 0, val outcome: String = "green", val proof: DoneProof? = null,
    /** Contratto 1.79: il titolo breve, come in `Commitment`; in coda per non spostare i parametri. */
    val short: String? = null,
    /** Contratto 1.159: chiuso per silenzio assenso (kind ok o prova, la scadenza); assente = chiuso in un altro modo. */
    val silence: DoneSilence? = null,
)
@Serializable data class DoneSilence(val kind: String = "", val until: Long = 0)
/** Un giorno prima con almeno un compito chiuso, col conteggio: l'app lo apre con un'altra chiamata. */
@Serializable data class DoneDayRef(val date: String, val n: Int = 0)
@Serializable data class DonePage(val date: String = "", val rows: List<DoneRow> = emptyList(), val days: List<DoneDayRef> = emptyList(), val more: Boolean = false)

@Serializable data class ProjectsPage(val projects: List<Project> = emptyList(), val more: Boolean = false)

/**
 * Contratto 1.27: un punto trovato. `session` è il nome nel contratto se viva, se no quello della cartella; `entry` l'id
 * di `transcript`; `match` = [inizio, fine) della parola trovata dentro `snippet` (fino a 160 caratteri, senza «…»).
 */
@Serializable data class SearchHit(
    val session: String, val live: Boolean, val project: String? = null, val entry: String? = null,
    val role: String? = null, val at: Long? = null, val snippet: String, val match: List<Int> = emptyList(),
    /** Contratto 1.127: la conversazione del risultato; prima di un /clear di una sessione viva, il suo nome e `live` true. */
    val sid: String? = null,
)

@Serializable data class SearchPage(val hits: List<SearchHit> = emptyList(), val more: Boolean = false)

/**
 * Contratto 1.29: un evento della cronologia, sempre con tutte le chiavi. `kind`: prompt (`ref` = phone o watch se arriva
 * dal relay, null se scritto al PC), test (`text` = la suite, `ok` verde o rosso, `ref` = la riga di riepilogo), commit
 * (`ref` = hash corto), outcome (la riga «Esito:»), task (`ok` dal controllo rieseguito, `ref` = id del compito). `text`
 * al massimo 160 caratteri su una riga. Stringa, non enum: un kind nuovo del relay non rompe la lettura.
 */
@Serializable data class TimelineEvent(val at: Long, val kind: String, val text: String, val ok: Boolean? = null, val ref: String? = null, /** Contratto 1.98, solo su `outcome`: shipped, done, waiting, running, answer, problem o null. */ val type: String? = null)

/** Una sessione della cronologia: `project` relativo come `state.sessions[].project`; `live` distingue la stessa cartella viva e chiusa. */
@Serializable data class TimelineSession(val session: String, val live: Boolean, val project: String? = null, val events: List<TimelineEvent> = emptyList())

/** Contratto 1.29: le sessioni dalla più recente, al massimo 40 eventi ciascuna; `more` = tagliata oltre 60 KB. */
@Serializable data class TimelinePage(
    val since: Long, val sessions: List<TimelineSession> = emptyList(), val more: Boolean = false,
    /** Contratto 1.98: gli esiti nella finestra e quelli non `running`, contati prima dei tagli. Assenti con un relay vecchio. */
    @SerialName("outcomes_n") val outcomesN: Int? = null, @SerialName("outcomes_settled_n") val outcomesSettledN: Int? = null,
)

/**
 * Contratto 1.31: l'invito aperto dal relay per un dispositivo in più. `qr` = il documento del QR della 1.30 (con `m`
 * «add»), null se mancano i dati dell'app Firebase; `code` = il codice a 6 cifre; `exp` = quando scade (epoch s).
 */
@Serializable data class PairAddOffer(val qr: kotlinx.serialization.json.JsonObject? = null, val code: String, val exp: Long)

/** L'invito per chi lo mostra: il QR già come testo da disegnare (lo stesso che `PairQr.parse` legge). */
data class PairAddInvite(val qr: String?, val code: String, val exp: Long)

/**
 * Contratto 1.93: `reset` = la pagina `after` chiedeva un id che non c'è più (riavvio, /clear, conversazione nuova): sono
 * le ultime voci e prendono il posto della lista. Assente nelle altre pagine.
 */
/** Contratto 1.127: con `n:around=<id>` la pagina porta `anchor` (l'id chiesto) e `more_after` (voci più nuove dopo). */
@Serializable data class TranscriptPage(
    val entries: List<TranscriptEntry> = emptyList(), val more: Boolean = false, val reset: Boolean = false,
    val anchor: String? = null, @SerialName("more_after") val moreAfter: Boolean = false,
)

/**
 * Contratto 1.59: `/tail/<id>`, le ultime voci di una sessione viva che il relay riscrive quando la trascrizione cambia (al
 * massimo ogni 10 s): la chat si apre da qui, senza il testo vecchio, poi chiede le voci dopo l'ultima come prima.
 */
@Serializable data class Tail(
    val session: String, val id: String, val at: Long, val entries: List<TranscriptEntry> = emptyList(), val more: Boolean = false,
    val tx: String? = null,
) {
    companion object {
        /** La chiave del nodo: l'id della sessione con . # $ [ ] / cambiati in _. */
        fun key(sessionId: String): String = sessionId.replace(Regex("[.#$\\[\\]/]"), "_")
    }
}

/** Contratto 1.51: con un relay che non dice `handoff`, il comando di prima. */
const val LEGACY_HANDOFF = "/fable-director:handoff --here"

/**
 * Contratto 1.96: il risultato dell'op `kpi`, le cifre delle proposte 8, 9, 10, 12, 13 e 17 del 25/10. Un blocco che il relay
 * non riesce a leggere è null.
 */
@Serializable data class KpiData(
    val at: Long,
    @SerialName("kpi_tasks") val tasks: KpiTasks? = null,
    @SerialName("kpi_checks_week") val checksWeek: List<KpiChecksDay>? = null,
    @SerialName("kpi_turns_today") val turnsToday: List<KpiSessionTurns>? = null,
    @SerialName("kpi_health") val health: KpiHealth? = null,
    @SerialName("kpi_suggestions_7d") val suggestions7d: KpiSuggestions? = null,
    @SerialName("kpi_waits") val waits: KpiWaits? = null,
)

/** 8 · `attempts` = i controlli rossi già spesi; al massimo 12 compiti. */
@Serializable data class KpiTasks(
    val open: Int = 0, @SerialName("waiting_you") val waitingYou: Int = 0, val stalled: Int = 0,
    @SerialName("closed_today") val closedToday: Int = 0, val tasks: List<KpiTask> = emptyList(),
)
@Serializable data class KpiTask(
    val task: String, val short: String? = null, val state: String, @SerialName("age_s") val ageS: Long = 0,
    val attempts: Int = 0, @SerialName("attempts_max") val attemptsMax: Int = 3, val stalled: Boolean = false, val who: String? = null,
)

/** 9 · sette giorni, il più vecchio prima. */
@Serializable data class KpiChecksDay(val date: String, val green: Int = 0, val red: Int = 0)

/** 10 · `outcome` ok | fail | question | running; `tokens` = input + scritture in cache + output, `cache_read` a parte. */
@Serializable data class KpiSessionTurns(val session: String, val turns: List<KpiTurn> = emptyList(), val results: List<KpiResult> = emptyList())
/** Contratto 1.156: un risultato di oggi — un file mandato (`image`, `file`: `path`) o un link nel messaggio finale (`link`, `release`: `url`); `entry` la voce della chat. */
@Serializable data class KpiResult(val kind: String, val label: String = "", val path: String? = null, val url: String? = null, val at: Long = 0, val entry: String? = null)
/** app-scheda-sessione-semplice-19-11: `text` la prima riga dell'esito del turno, chiesto al relay; null con un relay precedente. */
@Serializable data class KpiTurn(val start: Long, val end: Long, val outcome: String, val tokens: Long = 0, @SerialName("cache_read") val cacheRead: Long = 0, val text: String? = null, val entry: String? = null)

/** 12 · la latenza dalla push alla lettura nell'ultima ora, le sessioni di questo computer e le altre macchine. */
@Serializable data class KpiHealth(
    val latency: KpiLatency? = null, @SerialName("sessions_here") val sessionsHere: Int? = null,
    @SerialName("sessions_max") val sessionsMax: Int? = null, val hosts: List<KpiHost> = emptyList(),
    /** Contratto 1.109. */
    val commands: KpiCommands? = null,
    /** Contratto 1.110: il disco di questo computer (quello delle sessioni); null se non si legge o con un relay precedente. */
    @SerialName("local_disk") val localDisk: KpiDisk? = null,
)
@Serializable data class KpiDisk(val free: Long, val total: Long)
/** Contratto 1.108: `p95_s` al rango più vicino, sugli stessi campioni di p50 e max (dalla push alla lettura, ultima ora). */
/** Contratto 1.109: il tempo di risposta dei comandi del bus di oggi, da `issued` all'esito scritto; null senza comandi. */
@Serializable data class KpiCommands(@SerialName("p50_s") val p50S: Double? = null, @SerialName("p95_s") val p95S: Double? = null, val n: Int = 0)
@Serializable data class KpiLatency(@SerialName("p50_s") val p50S: Double? = null, @SerialName("max_s") val maxS: Double? = null, val n: Int = 0, @SerialName("p95_s") val p95S: Double? = null)
/** Contratto 1.110: `working` (null con un relay precedente) e i motivi `job`, `session`, `cpu`. */
@Serializable data class KpiHost(
    val name: String, val up: Boolean, val cpu: Double? = null, @SerialName("ram_pct") val ramPct: Int? = null, @SerialName("disk_pct") val diskPct: Int? = null,
    val working: Boolean? = null, @SerialName("working_why") val workingWhy: List<String> = emptyList(),
)

/** 13 · come sono finiti i suggerimenti degli ultimi sette giorni; `accepted` conta anche le scelte. */
@Serializable data class KpiSuggestions(val accepted: Int = 0, val discussed: Int = 0, val later: Int = 0, val never: Int = 0, val expired: Int = 0)

/** 17 · chi aspetta adesso (`kind` question, permission, needs_you) e la mediana in minuti delle attese chiuse ogni giorno. */
@Serializable data class KpiWaits(val now: List<KpiWaitNow> = emptyList(), val week: List<KpiWaitDay> = emptyList())
@Serializable data class KpiWaitNow(val session: String, val kind: String, val since: Long)
@Serializable data class KpiWaitDay(val date: String, @SerialName("median_min") val medianMin: Double? = null, val n: Int = 0)

/**
 * Contratto 1.130 (app-scheda-ti-aspetta-07-11): una domanda che aspetta la persona, con un id stabile. `type` carta (dal registro)
 * o chat; `kind` ok, choice, pausa, prova, login, prossimi, needs_you, question; `label` decide, choose, verify, reply e
 * `labelText` nella lingua del relay; `answer` l'op che risponde, la stessa dei tasti della carta; `msg` solo da `attesa`.
 */
@Serializable data class WaitItem(
    val id: String, val type: String = "", val kind: String = "", val label: String = "", @SerialName("label_text") val labelText: String = "",
    val session: String? = null, val task: String? = null, val text: String = "", val options: List<WaitOption>? = null, val at: Long = 0,
    val card: WaitCard? = null, val link: String? = null, val answer: WaitAnswer? = null, val msg: WaitMsg? = null,
    /** Contratto 1.131: una riga per gli elenchi (il nome breve del compito per una carta, la domanda per la chat) e i tasti della carta. */
    val title: String? = null, val actions: List<WaitAction>? = null,
    /**
     * Contratto 1.137 (app-scheda-scelta-12-11): la descrizione vera; i file (di una scelta quelli delle opzioni più `--files`, di una
     * verifica quelli delle sue prove); l'id stabile della scheda (quello del primo giro); lo stato (`open`; dall'archivio anche
     * chosen, approved, redo, closed) con `answered`; da `attesa` i giri precedenti, dal più vecchio.
     */
    val description: String? = null, val files: List<WaitFile>? = null, @SerialName("card_id") val cardId: String? = null,
    val state: String? = null, val answered: WaitAnswered? = null, val rounds: List<WaitRound>? = null,
    /** Contratto 1.149: il consiglio di chi chiede, su una carta ok o choice; null sulle carte nate prima e sulle altre voci. */
    val advice: WaitAdvice? = null,
    /** Contratto 1.151: il gruppo in Decidi, le prove di una verifica con la loro versione (la più nuova in [build]), il controllo rosso. */
    val decision: WaitDecision? = null, val tests: List<WaitTest>? = null, val build: String? = null, val red: WaitRed? = null,
    val asks: String? = null, val where: String? = null,
    /** Contratto 1.159 (app-silenzio-assenso-23-11): la scadenza del silenzio assenso (epoch), su ok e prova; assente = nessuna. */
    @SerialName("silence_until") val silenceUntil: Long? = null,
    /** Contratto 1.160: si può dare il silenzio assenso (la regola del registro); il tasto c'è solo con true. */
    @SerialName("silence_ok") val silenceOk: Boolean? = null,
    /** Contratto 1.160 (app-per-te-ordine-23-11): la carta blocca un compito in corso; assente sulle altre voci. */
    val blocking: Boolean? = null,
    /** Contratto 1.182: gli altri compiti compresi nell'ok della carta; null quando non ce ne sono. */
    val also: List<@Serializable(with = AlsoSerializer::class) ApprovalAlso>? = null,
    /** Contratto 1.193: la scheda è urgente, solo su ok e scelte; assente = no. */
    val urgency: Urgency? = null,
)
@Serializable data class WaitDecision(val key: String = "", val title: String? = null, val cause: String? = null, val where: String? = null, val weight: Double? = null, val unblocks: List<String>? = null, val note: String? = null, val since: Long? = null)
@Serializable data class WaitTest(val id: Long = 0, val build: String = "", val dove: String? = null, val fai: String = "", val atteso: String = "", val state: String = "todo", val text: String? = null, val at: Long? = null)
@Serializable data class WaitRed(val reason: String? = null, val running: Boolean = false)
/**
 * Contratto 1.137: un file di una richiesta. `kind` image, document (pdf, testo, markdown, html, office, svg) o other; `session` null =
 * dichiarato nella richiesta, servito dall'op `file` solo finché la richiesta è aperta; con la sessione è un file di quella trascrizione.
 */
@Serializable data class WaitFile(val path: String, val name: String = "", val mime: String? = null, val size: Long? = null, val kind: String = "", val session: String? = null)
/** Contratto 1.137: com'è finita una scheda (`attesa` con `archive`): chi, quando, l'opzione scelta (il suo `value`) o il motivo. */
@Serializable data class WaitAnswered(val by: String? = null, val at: Long? = null, val choice: String? = null, val reason: String? = null)
/** Contratto 1.137: un giro precedente della stessa scheda; `state` redo (col motivo), closed o replaced. */
@Serializable data class WaitRound(
    val id: String, val at: Long = 0, val text: String = "", val description: String? = null, val options: List<WaitOption>? = null,
    val files: List<WaitFile>? = null, val state: String = "", val reason: String? = null, val by: String? = null,
    @SerialName("answered_at") val answeredAt: Long? = null, val choice: String? = null,
    /** Contratto 1.149: il consiglio di quel giro, o null. */
    val advice: WaitAdvice? = null,
)
/**
 * Contratto 1.149 (app-consiglio-carte-16-11): il consiglio di chi chiede. `text` la motivazione, una riga, al più 200 caratteri;
 * `option` in una scelta il `value` dell'opzione consigliata (in `/state.approvals` la sua etichetta); `approve` su una carta di ok
 * vero = approvare, falso = non approvare. I segni «consigliata» li porta già `recommended` su opzioni e tasti.
 */
@Serializable data class WaitAdvice(val text: String = "", val option: String? = null, val approve: Boolean? = null)
/**
 * Contratto 1.131: un tasto della carta. `style` primary, option o secondary; `cmd` il comando del relay già pronto (op, session, arg e i
 * campi dell'op), l'app aggiunge id, issued, by e device; `textField` il campo di `cmd` che la persona scrive prima di mandare.
 */
@Serializable data class WaitAction(
    val label: String, val style: String = "secondary", val cmd: kotlinx.serialization.json.JsonObject,
    @SerialName("text_field") val textField: String? = null, val recommended: Boolean = false,
)
/** Contratto 1.137: `description` è la riga di pro e contro, `files` i file dell'opzione. */
@Serializable data class WaitOption(val n: Int, val label: String, val value: String = label, val recommended: Boolean = false, val description: String? = null, val files: List<WaitFile>? = null)
@Serializable data class WaitCard(
    val what: String? = null, val where: String? = null, val untested: String? = null, val undo: String? = null, @SerialName("undo_how") val undoHow: String? = null,
    /** Contratto 1.131: cosa o dove nominano la produzione; la carta porta il segno «produzione». */
    val deploy: Boolean = false,
)
@Serializable data class WaitAnswer(val op: String, val arg: String? = null, val session: String? = null, val kind: String? = null, val done: WaitAnswer? = null)
/** Dove la domanda è stata spiegata: `id` la voce della trascrizione (per `n:around=<id>`), `key` la frase da accendere. */
@Serializable data class WaitMsg(
    val session: String? = null, @SerialName("session_id") val sessionId: String? = null, val id: String? = null, val uuid: String? = null,
    val text: String = "", val key: String? = null, val at: Long? = null,
)
@Serializable data class WaitsPage(val at: Long = 0, val items: List<WaitItem> = emptyList(), val rev: String? = null)

/** Contratto 1.132: `/state.monitors`. */
@Serializable data class MonitorsSummary(val n: Int = 0, val watch: Int = 0, val at: Long? = null)

/**
 * Contratto 1.132: la scheda di un monitoraggio, dall'op `monitors`. `value` e `delta` già scritti nella lingua della
 * configurazione; `status` `ok | watch` (watch = una soglia scattata adesso); `example` = dati non veri, da dire. Le forme:
 * tile, line, multiples, bars, meter (con `max`, `limit`, `pct`), table (con `rows`), status (`value` «sì» o «no»).
 */
@Serializable data class MonitorCard(
    val id: String, val title: String = "", val form: String = "", val unit: String? = null, val status: String = "ok",
    val verdict: String? = null, @SerialName("verdict_at") val verdictAt: Long? = null,
    val value: String? = null, val delta: String? = null, @SerialName("delta_pct") val deltaPct: Double? = null,
    @SerialName("delta_since") val deltaSince: Long? = null, val at: Long? = null, val source: String? = null, val every: String? = null,
    val example: Boolean = false, val alerts: List<MonitorAlert> = emptyList(), val hits: List<MonitorAlert> = emptyList(),
    val series: List<MonitorSeries> = emptyList(), val link: String? = null,
    val max: Double? = null, val limit: String? = null, val pct: Double? = null, val rows: List<MonitorRow> = emptyList(),
    /** Contratto 1.138: la pagina della cosa guardata, quella del primo avviso scattato, se no della serie principale; null senza link. */
    val url: String? = null,
    /** Contratto 1.147: il nome della serie di [value] e [delta] quando le serie con valori sono più d'una, null altrimenti: va accanto al valore. */
    @SerialName("value_series") val valueSeries: String? = null,
    /** Contratto 1.133: si può aggiornare subito con `monitor_refresh`; solo allora c'è il tasto. */
    val refreshable: Boolean = false,
    /** Contratto 1.133: l'ultimo aggiornamento chiesto; null se [refreshable] è falso. */
    val refresh: MonitorRefresh? = null,
)
/**
 * Contratto 1.133: lo stato dell'aggiornamento immediato. `state` `idle | running | ok | error`; `started`, `ended`, `retry_at` epoche in
 * secondi; `rc` 124 = tempo scaduto; `message` l'ultima riga utile (al massimo 200 caratteri); prima di `retry_at` il tasto è spento.
 */
@Serializable data class MonitorRefresh(
    val state: String = "idle", val started: Long? = null, val ended: Long? = null, val rc: Int? = null, val message: String? = null,
    @SerialName("retry_at") val retryAt: Long? = null, @SerialName("timeout_s") val timeoutS: Int? = null,
    /** Contratto 1.147: i punti li ha scritti un cron dopo l'ultimo giro chiesto: `state` ok, [ended] l'ora di quella scrittura, [started] e [rc] null. */
    val external: Boolean = false,
)
/** Contratto 1.138: `url` la pagina del punto che ha fatto scattare la soglia (solo negli `hits`), o null. */
@Serializable data class MonitorAlert(val kind: String = "", val value: Double? = null, val series: String? = null, val text: String = "", val url: String? = null)
/** `points` al massimo 60, `[ts, valore]`; `n`, `min` e `max` contano tutta la storia. */
@Serializable data class MonitorSeries(
    val name: String? = null, val points: List<List<Double>> = emptyList(), val n: Int = 0, val last: Double? = null,
    @SerialName("last_text") val lastText: String? = null, val min: Double? = null, val max: Double? = null,
    /** Contratto 1.138: la pagina dell'ultimo punto che ne ha una, se no il link fisso della serie, se no null. */
    val url: String? = null,
)
@Serializable data class MonitorRow(val name: String = "", val value: String = "", val text: String? = null, val url: String? = null)
@Serializable data class MonitorsPage(val at: Long = 0, val items: List<MonitorCard> = emptyList())
