package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.QuotaAccount
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.Tier

/**
 * Piano di una notifica (specifica di Franz, 12/09 15:25 e 15:26): tutto ciò che il Notifier di :wear deve costruire,
 * senza Android. Testabile: titolo, righe della conversazione, azioni per tier, chip, cronometro, canale, gruppo.
 */
object NotificationPlan {
    /** Contratto 1.68: il canale dell'avviso forte, con la vibrazione di StrongAlert; prima era «domande». */
    const val CH_QUESTIONS = "serve_te"
    const val CH_QUESTIONS_OLD = "domande"
    const val CH_OUTCOMES = "esiti"
    const val CH_GONE = "sparite"
    const val CH_QUOTA = "quota"
    const val GROUP = "cm"

    data class Labels(
        val open: String, val reply: String, val retry: String, val read: String, val stop: String, val write: String, val resume: String,
        val sent: String, val confirmed: String, val notDelivered: String, val sessions: String,
        /** «Sessione chiusa. Per riaprirla tocca Riprendi.»: la notifica di chiusura lo dice a parole (Franz, 15/09 17:27). */
        val goneText: String = "",
        /** Lo stato a parole nel riepilogo, al posto degli emoji (Franz, 16/09 16:30): «in attesa», «al lavoro», «ferma», «chiusa». */
        val waiting: String = "", val busy: String = "", val idle: String = "", val gone: String = "",
        /** Al posto di un testo di domanda senza parole («-: -» dal relay, Franz 07/10 18:01). */
        val noQuestionText: String = "",
        /** Contratto 1.101: un permesso da un relay che non dice cosa si approva si legge almeno come permesso. */
        val permissionAsks: String = "",
    )

    sealed class Act {
        data class Option(val n: Int, val label: String) : Act()
        data object Reply : Act()
        data object Open : Act()
        data object Retry : Act()
        data object Read : Act()
        data object Write : Act()
        data object Resume : Act()
    }

    /** Una domanda già risposta, che resta nel thread. */
    data class Qa(val question: String, val answer: String, val at: Long)

    data class Plan(
        val session: String?, val title: String, val person: String?, val messages: List<String>, val bigText: String?,
        val actions: List<Act>, val choices: List<String>, val freeForm: Boolean, val channel: String,
        val whenS: Long?, val chronometer: Boolean, val subText: String?, val autoCancel: Boolean,
        val timeoutMs: Long?, val progress: Int?, val accent: SessionState?,
    )

    data class Summary(val title: String, val rows: List<String>)

    private fun optionLabel(n: Int, label: String) = "$n ${QuestionRules.optionText(label)}"

    fun question(s: Session, l: Labels, history: List<Qa>): Plan {
        val q = s.question ?: error("no question")
        val high = q.tier == Tier.HIGH
        // app-orologio-domanda-01-01: testo libero solo se la domanda lo accetta. Senza, «Rispondi» offre le sole voci, e serve se sono
        // più delle due che hanno già il loro tasto.
        val free = !high && VociAssenti.type(q)
        val actions = buildList {
            if (!high) { q.options.take(2).forEach { add(Act.Option(it.n, optionLabel(it.n, it.label))) }; if (free || q.options.size > 2) add(Act.Reply) }
            add(Act.Open)
        }
        return Plan(
            // Niente emoji nel titolo né nelle righe (Franz, 16/09 16:30: «? e x un po' grossolani»): lo stato lo dice
            // l'icona grande, il fumetto ambra.
            // Niente pallino dell'account davanti al nome (Franz, 22/10: niente emoji nelle notifiche); il colore sta nell'icona.
            session = s.name, title = s.name, person = s.name,
            messages = history.map { "${it.question} → ${it.answer}" } + QuestionRules.notificationText(q, l.permissionAsks, l.noQuestionText), bigText = null,
            actions = actions, choices = if (high) emptyList() else q.options.map { optionLabel(it.n, it.label) },
            freeForm = free, channel = CH_QUESTIONS, whenS = q.askedAt, chronometer = true, subText = s.account,
            autoCancel = false, timeoutMs = null, progress = null, accent = SessionState.WAITING,
        )
    }

    /**
     * Il tasto di lettura della notifica: «Leggi», e «Ferma» mentre la voce legge quello che ha fatto partire (Franz,
     * 14/09 16:08: «rimane leggi mentre è in riproduzione»). Un secondo tocco ferma già; così si vede.
     */
    fun readLabel(reading: Boolean, l: Labels) = if (reading) l.stop else l.read

    fun sentLine(n: Int, label: String, l: Labels) = "$n · $label ${l.sent}"
    fun confirmedLine(l: Labels) = l.confirmed
    fun failedLine(l: Labels) = "${l.notDelivered} · ${l.retry}"

    fun outcome(s: Session, l: Labels): Plan {
        val o = s.outcome ?: error("no outcome")
        return Plan(
            session = s.name, title = s.name, person = null, messages = listOf(o.shareShort),
            // La riga «Prossimi:» sono tasti nell'app, non testo da leggere nella notifica (contratto 1.38: ora c'è nell'esito).
            bigText = NextSteps.parse(o.shareFull).text,
            actions = listOf(Act.Read, Act.Write, Act.Open), choices = emptyList(), freeForm = true, channel = CH_OUTCOMES,
            whenS = o.at, chronometer = false, subText = s.account, autoCancel = true, timeoutMs = 12 * 3600_000L,
            progress = null, accent = SessionState.IDLE,
        )
    }

    fun gone(name: String, account: String?, l: Labels): Plan = Plan(
        session = name, title = name, person = null,
        messages = listOfNotNull(l.goneText.ifEmpty { null }), bigText = l.goneText.ifEmpty { null },
        actions = listOf(Act.Resume), choices = emptyList(), freeForm = false, channel = CH_GONE,
        whenS = null, chronometer = false, subText = account, autoCancel = true, timeoutMs = null, progress = null, accent = SessionState.GONE,
    )

    fun quota(account: String, q: QuotaAccount, l: Labels, threshold: Int = 95): Plan {
        val pct = maxOf(q.h5 ?: 0, q.w7 ?: 0)
        return Plan(
            session = null, title = "$pct % $account", person = null, messages = emptyList(), bigText = null,
            actions = listOf(Act.Open), choices = emptyList(), freeForm = false, channel = CH_QUOTA,
            whenS = null, chronometer = false, subText = null, autoCancel = true, timeoutMs = null, progress = pct, accent = null,
        )
    }

    /** Summary del gruppo: una riga per sessione con lo stato. */
    fun summary(state: State, l: Labels): Summary {
        val q = state.sessions.count { it.question != null }
        val title = "${state.sessions.size} ${l.sessions}" + if (q > 0) " · $q?" else ""
        val rows = state.sessions.map { s ->
            val stato = if (s.question != null) l.waiting else when (s.state) {
                SessionState.WAITING -> l.waiting; SessionState.BUSY, SessionState.AWAITING -> l.busy; SessionState.IDLE -> l.idle; SessionState.GONE -> l.gone
            }
            if (stato.isEmpty()) s.name else "${s.name} · $stato"
        }
        return Summary(title, rows)
    }
}
