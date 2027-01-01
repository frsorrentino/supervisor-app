package it.pixelbox.cmwatch.mobile.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import it.pixelbox.cmwatch.contract.EventKind
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.mobile.MainActivity
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Emoji
import it.pixelbox.cmwatch.rules.NotificationIcon
import it.pixelbox.cmwatch.rules.NotificationPlan
import it.pixelbox.cmwatch.rules.PhoneAlert
import it.pixelbox.cmwatch.rules.StrongAlert

/** Le notifiche del telefono (design 29/09): due canali, suono o silenzio secondo PhoneAlert. Testi senza emoji (Franz, 22/10). */
class PhoneNotifier(private val ctx: Context) {
    private val nm = NotificationManagerCompat.from(ctx)

    fun ensureChannels() {
        val m = ctx.getSystemService(NotificationManager::class.java)
        m.createNotificationChannel(NotificationChannel(CH_SOUND, ctx.getString(R.string.channel_questions), NotificationManager.IMPORTANCE_HIGH))
        m.createNotificationChannel(NotificationChannel(CH_QUIET, ctx.getString(R.string.channel_quiet), NotificationManager.IMPORTANCE_LOW))
        // Contratto 1.68: l'avviso forte, la stessa vibrazione dell'orologio (StrongAlert.VIBRATION) e il suono di sistema.
        m.createNotificationChannel(NotificationChannel(CH_STRONG, ctx.getString(R.string.channel_strong), NotificationManager.IMPORTANCE_HIGH).apply {
            enableVibration(true); vibrationPattern = StrongAlert.VIBRATION
        })
        // Proposta 16 (compito app-kpi-piccole-25-10): il riepilogo fisso, su un canale suo che si spegne dalle impostazioni.
        m.createNotificationChannel(NotificationChannel(CH_PINNED, ctx.getString(R.string.channel_pinned), NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) })
    }

    /**
     * Proposta 16: la notifica fissa con quante sessioni ti aspettano e da quanto la prima, la quota 5h con la barra e l'ora in
     * cui riparte; `null` la toglie (niente stato, Demo, non accoppiato).
     */
    fun pinned(p: it.pixelbox.cmwatch.rules.Kpi.Pinned?) {
        val m = nm
        if (p == null) { m.cancel(PINNED_TAG, PINNED_ID); return }
        val title = listOfNotNull(
            if (p.waiting > 0) ctx.resources.getQuantityString(R.plurals.pinned_waiting, p.waiting, p.waiting) else ctx.getString(R.string.pinned_none_waiting),
            p.quota?.let { ctx.getString(R.string.pinned_quota, it) },
        ).joinToString(" · ")
        val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm").withZone(java.time.ZoneId.systemDefault())
        val text = listOfNotNull(
            p.oldestWaitS?.let { ctx.getString(R.string.pinned_wait, maxOf(1L, (it + 30) / 60)) },
            p.resetAt?.let { ctx.getString(R.string.pinned_reset, hm.format(java.time.Instant.ofEpochSecond(it))) },
        ).joinToString(" · ")
        val b = NotificationCompat.Builder(ctx, CH_PINNED).setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title).setContentText(text.ifEmpty { null }).setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setShowWhen(false).setCategory(NotificationCompat.CATEGORY_STATUS).setContentIntent(open(PINNED_ID))
        p.quota?.let { b.setProgress(100, it.coerceIn(0, 100), false) }
        runCatching { m.notify(PINNED_TAG, PINNED_ID, b.build()) }
    }

    private fun channel(mode: PhoneAlert.Mode) = if (mode == PhoneAlert.Mode.SOUND) CH_SOUND else CH_QUIET
    /** 1.68: le interruzioni (domanda, ferma per te, turno fallito, quota finita, promemoria) sul canale forte. */
    private fun strong(mode: PhoneAlert.Mode) = if (mode == PhoneAlert.Mode.SOUND) CH_STRONG else CH_QUIET
    private fun id(session: String) = session.hashCode()

    /** L'icona piccola per tipo di avviso (Franz, 22/10): Lucide a tratto, bianche, come quelle del widget. */
    private fun icon(kind: EventKind, ok: Boolean? = null): Int = when (NotificationIcon.of(kind, ok)) {
        NotificationIcon.Icon.QUESTION -> R.drawable.ic_notification
        NotificationIcon.Icon.DONE -> R.drawable.ic_w_outcome
        NotificationIcon.Icon.CHECK -> R.drawable.ic_n_check
        NotificationIcon.Icon.CROSS -> R.drawable.ic_n_x
        NotificationIcon.Icon.BLOCK -> R.drawable.ic_n_ban
        NotificationIcon.Icon.WARN -> R.drawable.ic_n_alert
        NotificationIcon.Icon.WEEK -> R.drawable.ic_w_week
        NotificationIcon.Icon.HAND -> R.drawable.ic_w_waiting
        NotificationIcon.Icon.BELL -> R.drawable.ic_n_bell
        NotificationIcon.Icon.CLOCK -> R.drawable.ic_w_turn
        NotificationIcon.Icon.NIGHT -> R.drawable.ic_w_night
        NotificationIcon.Icon.APP -> R.drawable.ic_launcher_mono
    }

    private val labels get() = NotificationPlan.Labels(
        open = "", reply = ctx.getString(R.string.answer_free), retry = ctx.getString(R.string.retry), read = ctx.getString(R.string.read_aloud),
        stop = "", write = ctx.getString(R.string.write_prompt), resume = ctx.getString(R.string.reopen), sent = "", confirmed = "",
        notDelivered = ctx.getString(R.string.not_delivered), sessions = ctx.getString(R.string.tab_sessions),
        permissionAsks = ctx.getString(R.string.permission_asks),
    )

    /** `queue`: il tocco apre la coda «Ti aspettano» invece dell'app dov'era (piano 30/09, Task 1). */
    private fun open(code: Int, queue: Boolean = false) = PendingIntent.getActivity(
        ctx, code, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_QUEUE, queue),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun broadcast(action: String, session: String, n: Int, code: Int, mutable: Boolean = false) = PendingIntent.getBroadcast(
        ctx, code, Intent(ctx, ReplyReceiver::class.java).setAction(action).putExtra(ReplyRoute.SESSION, session).putExtra(ReplyRoute.N, n),
        (if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE) or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun post(id: Int, b: NotificationCompat.Builder) = runCatching { nm.notify(id, b.build()) }

    fun question(s: Session, mode: PhoneAlert.Mode) {
        val q = s.question ?: return
        val plan = NotificationPlan.question(s, labels, emptyList())
        val text = Emoji.strip(it.pixelbox.cmwatch.rules.QuestionRules.notificationText(q, labels.permissionAsks))
        val b = NotificationCompat.Builder(ctx, strong(mode)).setSmallIcon(icon(EventKind.QUESTION))
            .setContentTitle(plan.title).setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSubText(plan.subText).setContentIntent(open(openCode(s.name, queue = true), queue = true)).setOnlyAlertOnce(!q.urgent)
        q.options.take(3).forEach { o ->
            b.addAction(0, it.pixelbox.cmwatch.rules.QuestionRules.optionLabel(o), broadcast(ReplyRoute.OPTION, s.name, o.n, id(s.name) * 10 + o.n))
        }
        // Contratto 1.181: su un dialogo che il relay non riconosce nessun tasto di risposta. Lo stesso se la domanda accetta solo le sue
        // voci (app-note-supervisor-01-01).
        if (it.pixelbox.cmwatch.rules.VociAssenti.type(q)) b.addAction(
            NotificationCompat.Action.Builder(0, labels.reply, broadcast(ReplyRoute.REPLY, s.name, 0, id(s.name) * 10 + 9, mutable = true))
                .addRemoteInput(RemoteInput.Builder(ReplyRoute.TEXT).setLabel(labels.reply).build()).build(),
        )
        post(id(s.name), b)
    }

    fun outcome(s: Session, mode: PhoneAlert.Mode) {
        val o = s.outcome ?: return
        post(id(s.name), NotificationCompat.Builder(ctx, channel(mode)).setSmallIcon(icon(EventKind.OUTCOME))
            .setContentTitle(s.name).setContentText(Emoji.strip(o.shareShort)).setStyle(NotificationCompat.BigTextStyle().bigText(Emoji.strip(o.shareFull)))
            .setSubText(s.account).setContentIntent(open(openCode(s.name, queue = false))).setAutoCancel(true))
    }

    /** Contratto 1.57: il controllo di un task allo stop, una riga verde o rossa che apre la sessione. */
    fun taskCheck(e: it.pixelbox.cmwatch.contract.Event) {
        val green = it.pixelbox.cmwatch.rules.AlertEvents.green(e)
        post(("task-" + e.ref).hashCode(), NotificationCompat.Builder(ctx, if (green || e.quiet) CH_QUIET else CH_SOUND).setSmallIcon(icon(e.kind, green))
            .setContentTitle(e.shareTitle).setContentText(e.shareBody.lineSequence().firstOrNull { it.isNotBlank() })
            .setStyle(NotificationCompat.BigTextStyle().bigText(e.shareBody))
            .setColor(if (green) 0xFF34D399.toInt() else 0xFFFF5A5F.toInt()).setColorized(false)
            .setContentIntent(openSession(e.session)).setAutoCancel(true))
    }

    /**
     * Contratto 1.58: quota finita. «Continua sull'altro account» e «riprendi al reset» sono tasti della notifica; «passa a
     * un'altra sessione» apre la sessione, dove si sceglie a chi.
     */
    fun quotaLimit(e: it.pixelbox.cmwatch.contract.Event, mode: PhoneAlert.Mode) {
        val session = e.ref ?: e.session ?: return
        val words = it.pixelbox.cmwatch.rules.AlertEvents.Words(
            ctx.getString(R.string.quota_way_other), ctx.getString(R.string.quota_way_reset), ctx.getString(R.string.quota_way_pass),
            ctx.getString(R.string.quota_way_model),
        )
        val hhmm = { s: Long -> java.time.Instant.ofEpochSecond(s).atZone(java.time.ZoneId.systemDefault()).toLocalTime().toString().take(5) }
        val b = NotificationCompat.Builder(ctx, if (e.quiet) CH_QUIET else strong(mode)).setSmallIcon(icon(e.kind))
            .setContentTitle(e.shareTitle).setContentIntent(openSession(session)).setAutoCancel(true)
        it.pixelbox.cmwatch.rules.AlertEvents.ways(e, words, hhmm).forEachIndexed { i, w ->
            b.addAction(0, w.label, w.arg?.let { arg ->
                PendingIntent.getBroadcast(
                    ctx, ("quota-$session-$i").hashCode(),
                    Intent(ctx, ReplyReceiver::class.java).setAction(ReplyRoute.QUOTA).putExtra(ReplyRoute.SESSION, session).putExtra(ReplyRoute.ARG, arg),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            } ?: openSession(session))
        }
        post(("quota-limit-$session").hashCode(), b)
    }

    /** Contratto 1.61: turno finito in errore, una riga e il tasto «Continua» che manda `continue_text`. */
    fun turnFailed(e: it.pixelbox.cmwatch.contract.Event, mode: PhoneAlert.Mode) {
        val session = e.ref ?: e.session ?: return
        val b = NotificationCompat.Builder(ctx, if (e.quiet) CH_QUIET else strong(mode)).setSmallIcon(icon(e.kind))
            .setContentTitle(e.shareTitle).setContentIntent(openSession(session)).setAutoCancel(true)
        e.continueText?.takeIf { it.isNotBlank() }?.let { text ->
            b.addAction(0, ctx.getString(R.string.turn_continue), PendingIntent.getBroadcast(
                ctx, ("continue-$session").hashCode(),
                Intent(ctx, ReplyReceiver::class.java).setAction(ReplyRoute.CONTINUE).putExtra(ReplyRoute.SESSION, session).putExtra(ReplyRoute.ARG, text),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ))
        }
        post(("turn-failed-$session").hashCode(), b)
    }

    /** Contratto 1.67: la settimana di un account, una riga senza tasti e senza suono, che apre l'utilizzo. */
    fun week(e: it.pixelbox.cmwatch.contract.Event) {
        post(("week-" + e.account + "-" + e.kind).hashCode(), NotificationCompat.Builder(ctx, CH_QUIET).setSmallIcon(icon(e.kind))
            .setContentTitle(e.shareTitle).setContentText(e.shareBody.lineSequence().firstOrNull { it.isNotBlank() })
            .setContentIntent(open(("week-" + e.account).hashCode())).setAutoCancel(true))
    }

    /** Contratto 1.68: la sessione è ferma per Franz (needs_you o turno bloccante): il motivo in una riga, il tocco la apre. */
    fun stopped(s: Session, mode: PhoneAlert.Mode) {
        val stop = StrongAlert.stop(s) ?: return
        post(("stop-" + s.name).hashCode(), NotificationCompat.Builder(ctx, strong(mode)).setSmallIcon(icon(EventKind.NEEDS_YOU))
            .setContentTitle(s.name).setContentText(Emoji.strip(stop.text)).setStyle(NotificationCompat.BigTextStyle().bigText(Emoji.strip(stop.text)))
            .setSubText(s.account).setWhen(stop.at * 1000).setContentIntent(openSession(s.name)).setOnlyAlertOnce(false))
    }

    /** Contratto 1.68: il promemoria del relay a 10 e 30 minuti, lo stesso avviso forte in una riga. */
    fun reminder(e: it.pixelbox.cmwatch.contract.Event, mode: PhoneAlert.Mode) {
        // app-schede-urgenti-28-12 (contratto 1.193): una scheda urgente suona sempre, sul canale forte, ogni volta che il relay la ripete, e
        // prende il posto del suo avviso di prima (stesso ref). Dice cosa succede intanto, in parole semplici, mai il titolo tecnico.
        it.pixelbox.cmwatch.rules.Urgenti.noticeOf(e)?.let { line ->
            post(("reminder-" + e.ref).hashCode(), NotificationCompat.Builder(ctx, CH_STRONG).setSmallIcon(R.drawable.ic_n_alert)
                .setContentTitle(e.session?.let { s -> ctx.getString(R.string.notif_urgent, s) } ?: ctx.getString(R.string.urgent_title))
                .setContentText(line).setStyle(NotificationCompat.BigTextStyle().bigText(line)).setOnlyAlertOnce(false)
                .setContentIntent(openSession(e.session)).setAutoCancel(true))
            return
        }
        post(("reminder-" + e.ref).hashCode(), NotificationCompat.Builder(ctx, if (e.quiet) CH_QUIET else strong(mode)).setSmallIcon(icon(e.kind))
            .setContentTitle(e.shareTitle).setContentIntent(openSession(e.session)).setAutoCancel(true))
    }

    /** Contratto 1.102: un promemoria scattato, una volta; non è un'interruzione, il suggerimento con Accetta sta nella home. */
    fun promemoria(e: it.pixelbox.cmwatch.contract.Event, mode: PhoneAlert.Mode) {
        post(("promemoria-" + (e.ref ?: e.key)).hashCode(), NotificationCompat.Builder(ctx, if (e.quiet) CH_QUIET else channel(mode)).setSmallIcon(icon(e.kind))
            .setContentTitle(e.shareTitle).setContentIntent(openSession(null)).setAutoCancel(true))
    }

    /** Contratto 1.76: impegni fermi da più di due ore senza un passo; l'avviso forte con una riga per compito. */
    fun stalled(e: it.pixelbox.cmwatch.contract.Event, mode: PhoneAlert.Mode) {
        post(("stalled-" + (e.ref ?: e.key)).hashCode(), NotificationCompat.Builder(ctx, if (e.quiet) CH_QUIET else strong(mode)).setSmallIcon(icon(e.kind))
            .setContentTitle(e.shareTitle).setContentText(e.shareBody).setStyle(NotificationCompat.BigTextStyle().bigText(e.shareBody))
            .setContentIntent(openSession(e.session)).setAutoCancel(true))
    }

    /**
     * Contratto 1.83: un server MCP chiede qualcosa a metà di uno strumento (titolo il server, testo la domanda). Avviso forte.
     * Contratto 1.200: la domanda può restare aperta nel terminale per ore, e l'avviso resta con lei: lo toglie
     * l'`attention_closed` della domanda, o [closeElicits] con un relay che non lo manda.
     */
    fun elicitation(e: it.pixelbox.cmwatch.contract.Event, mode: PhoneAlert.Mode) {
        post(it.pixelbox.cmwatch.rules.Elicit.alertTag(e.ref ?: e.key).hashCode(), NotificationCompat.Builder(ctx, if (e.quiet) CH_QUIET else strong(mode)).setSmallIcon(icon(e.kind))
            .setContentTitle(ctx.getString(R.string.notif_elicit, e.shareTitle)).setContentText(e.shareBody).setStyle(NotificationCompat.BigTextStyle().bigText(e.shareBody))
            .setTimeoutAfter(ELICIT_TIMEOUT_MS).setContentIntent(openSession(null)).setAutoCancel(true)
            .addExtras(android.os.Bundle().apply { putString(EXTRA_ELICIT, e.ref); putLong(EXTRA_ELICIT_AT, e.ts) }))
    }

    /** Via gli avvisi delle domande MCP che non sono più nello stato. Si leggono da quelli a schermo: valgono anche dopo un riavvio dell'app. */
    fun closeElicits(state: it.pixelbox.cmwatch.contract.State) {
        val shown = ctx.getSystemService(android.app.NotificationManager::class.java).activeNotifications
            .mapNotNull { n -> n.notification.extras.getString(EXTRA_ELICIT)?.let { it to n.notification.extras.getLong(EXTRA_ELICIT_AT) } }.toMap()
        if (shown.isNotEmpty()) it.pixelbox.cmwatch.rules.Elicit.alertsToClose(shown, state).forEach { id -> nm.cancel(it.pixelbox.cmwatch.rules.Elicit.alertTag(id).hashCode()) }
    }

    /**
     * app-root-notifica-09-12 (contratto 1.173, Franz 09/12 11:00): una richiesta di root in attesa della firma. Avviso forte, sempre
     * col suono (gli eventi root_request non sono mai quiet): il comando intero, la sessione e il motivo; il tocco apre il foglio
     * «Comando di root» di quella richiesta. Sparisce da sola alla scadenza, o prima con [closeRoot].
     */
    fun rootRequest(r: it.pixelbox.cmwatch.contract.RootRequest, now: Long) {
        val body = listOfNotNull(r.comandoTesto, r.motivo.takeIf { it.isNotBlank() }).joinToString("\n")
        post(("root-" + r.id).hashCode(), NotificationCompat.Builder(ctx, CH_STRONG).setSmallIcon(R.drawable.ic_n_alert)
            .setContentTitle(ctx.getString(R.string.notif_root, r.sessione)).setContentText(r.comandoTesto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setOnlyAlertOnce(true)
            .setTimeoutAfter(maxOf(1L, r.scade - now) * 1000).setContentIntent(openRoot(r.id)).setAutoCancel(true))
    }

    /** La richiesta di root non aspetta più la firma (firmata, rifiutata, scaduta): via la sua notifica. */
    fun closeRoot(id: String) = nm.cancel(("root-$id").hashCode())

    private fun openRoot(id: String) = PendingIntent.getActivity(
        ctx, ("root-open-$id").hashCode(),
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_ROOT, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Contratto 1.68: la voce è uscita da `state.attention`, la sua notifica e il suo promemoria si chiudono. */
    fun closeAttention(a: it.pixelbox.cmwatch.contract.Attention) {
        val ref = a.ref ?: return
        it.pixelbox.cmwatch.rules.StrongAlert.tags(a.kind, ref).forEach { nm.cancel(it.hashCode()) }
    }

    /** Contratto 1.160 (app-per-te-ordine-23-11): `attention_closed`, la voce ha avuto risposta altrove: via la sua notifica, per ref e wid. */
    fun closedElsewhere(e: it.pixelbox.cmwatch.contract.Event) {
        val kind = e.attentionKind ?: "card"
        setOfNotNull(e.ref, e.wid).forEach { r -> closeAttention(it.pixelbox.cmwatch.contract.Attention(kind, e.session, r)) }
    }

    fun closeTurnFailed(session: String) = nm.cancel(("turn-failed-$session").hashCode())

    private fun openSession(session: String?) = PendingIntent.getActivity(
        ctx, ("open-" + session).hashCode(),
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_SESSION, session),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun closeQuotaLimit(session: String) = nm.cancel(("quota-limit-$session").hashCode())

    fun quota(account: String, title: String) {
        post(("quota-$account").hashCode(), NotificationCompat.Builder(ctx, CH_QUIET).setSmallIcon(icon(EventKind.QUOTA))
            .setContentTitle(title).setContentIntent(open(account.hashCode())).setAutoCancel(true))
    }

    /** Diario o resoconto pronti: una notifica silenziosa che apre l'app (il testo sta nella scheda Diario). */
    fun diary(title: String) {
        if (!ctx.getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled()) return
        val prefs = kotlinx.coroutines.runBlocking { (ctx.applicationContext as it.pixelbox.cmwatch.mobile.PhoneApp).prefs.current() }
        if (prefs.demoMode || !prefs.paired) return
        post(title.hashCode(), NotificationCompat.Builder(ctx, CH_QUIET).setSmallIcon(icon(EventKind.NIGHT_REPORT))
            .setContentTitle(title).setContentIntent(open(title.hashCode())).setAutoCancel(true))
    }

    fun waitingNetwork(session: String) {
        post(id(session), NotificationCompat.Builder(ctx, CH_QUIET).setSmallIcon(icon(EventKind.LAUNCHED))
            .setContentTitle(session).setContentText(ctx.getString(R.string.waiting_network)).setOnlyAlertOnce(true))
    }

    /** app-note-supervisor-01-01: la domanda è cambiata mentre si scriveva e accetta solo le sue voci; il testo scritto resta leggibile qui. */
    fun textNotTaken(session: String, text: String) {
        val t = ctx.getString(R.string.question_only_options_notice, text)
        post(id(session), NotificationCompat.Builder(ctx, CH_QUIET).setSmallIcon(icon(EventKind.QUESTION)).setContentTitle(session).setContentText(t)
            .setStyle(NotificationCompat.BigTextStyle().bigText(t)).setContentIntent(open(openCode(session, queue = true), queue = true)).setOnlyAlertOnce(true))
    }

    fun closeQuestion(session: String) = nm.cancel(id(session))

    companion object {
        const val CH_SOUND = "phone_questions"
        const val CH_QUIET = "phone_quiet"
        const val CH_STRONG = "phone_strong"
        const val CH_PINNED = "phone_pinned"
        /** Il tag della notifica fissa: l'identificatore stabile della proposta 16. */
        const val PINNED_TAG = "kpi-16"
        const val PINNED_ID = 16
        /** Solo un tetto, se non arriva più nessuno stato: le 24 ore che il relay dà a una domanda rimasta nel terminale (1.200). */
        const val ELICIT_TIMEOUT_MS = 86_400_000L
        private const val EXTRA_ELICIT = "cm.elicit"
        private const val EXTRA_ELICIT_AT = "cm.elicit_at"

        /** Il codice del tocco: la domanda (apre la coda) e l'esito della stessa sessione hanno PendingIntent distinti. */
        fun openCode(session: String, queue: Boolean): Int = session.hashCode() * 2 + if (queue) 1 else 0
    }
}
