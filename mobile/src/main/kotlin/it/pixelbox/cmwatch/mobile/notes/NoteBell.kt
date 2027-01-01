package it.pixelbox.cmwatch.mobile.notes

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import it.pixelbox.cmwatch.data.NoteReminders
import it.pixelbox.cmwatch.data.NotesOutbox
import it.pixelbox.cmwatch.mobile.PhoneApp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.DayArticle
import it.pixelbox.cmwatch.rules.NoteAgenda
import it.pixelbox.cmwatch.rules.NoteText
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * L'avviso di un impegno e la sua sveglia (app-note-date-31-12). Il tag della notifica è l'id della nota: lo Yoga la riconosce e non la
 * rispecchia, perché ha già il suo avviso.
 */
class NoteBell(private val ctx: Context) : NoteReminders.Bell {
    override fun ring(note: NotesOutbox.Note, of: NoteAgenda.At) = show(note, of, null)

    // Una tolta non è fra quelle mostrate e non torna. L'ora di prima la tiene al suo posto nell'elenco.
    override fun rewrite(note: NotesOutbox.Note, of: NoteAgenda.At) {
        ctx.getSystemService(NotificationManager::class.java).activeNotifications.firstOrNull { it.tag == note.id && it.id == ID }?.let { show(note, of, it.notification.`when`) }
    }

    /** [was]: l'ora della notifica già mostrata, che si riscrive senza suono; null = suona. */
    private fun show(note: NotesOutbox.Note, of: NoteAgenda.At, was: Long?) {
        val nm = NotificationManagerCompat.from(ctx)
        ctx.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.notes_channel), NotificationManager.IMPORTANCE_HIGH))
        val (words, args) = words(of, note.date.amount, LocalDate.now(), ctx.resources.configuration.locales[0])
        val open = PendingIntent.getActivity(
            ctx, note.id.hashCode(), Intent(ctx, NotesActivity::class.java).setAction("note.${note.id}").putExtra(NotesActivity.NOTE, note.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_n_bell)
            .setContentTitle(NoteText.title(note.text).ifEmpty { ctx.getString(R.string.notes_untitled) })
            .setContentText(ctx.getString(words, *args.toTypedArray()))
            // L'ora dell'impegno: Android scrive da solo fra quanto è.
            .apply { (of.time?.let { of.day.atTime(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() } ?: was)?.let(::setWhen) }.setShowWhen(true).setCategory(NotificationCompat.CATEGORY_REMINDER)
            // Solo riscrivendola: chi si ripete usa la stessa notifica, e con quella di ieri ancora lì oggi non suonerebbe.
            .setOnlyAlertOnce(was != null).setAutoCancel(true).setContentIntent(open).build()
        // Senza il permesso delle notifiche non succede niente: la pagina lo chiede quando si scrive un'ora.
        runCatching { nm.notify(note.id, ID, n) }
    }

    override fun hush(id: String) = NotificationManagerCompat.from(ctx).cancel(id, ID)

    override fun wake(at: ZonedDateTime?) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, NoteAlarmReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (at == null) return am.cancel(pi)
        val ms = at.toInstant().toEpochMilli()
        // Nella build di Play la sveglia esatta si può negare: allora Android la sposta di qualche minuto.
        if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
    }

    companion object {
        private const val CHANNEL = "note"; private const val ID = 77
        private val HM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        /** Il testo dice quando è l'impegno, non quando è l'avviso: alle 23:45 per le 00:15 è «Domani alle 00:15». Per un pagamento, quanto. Passato il giorno, le parole dello Yoga. */
        fun words(of: NoteAgenda.At, amount: String?, today: LocalDate, l: Locale): Pair<Int, List<String>> {
            val last = of.time?.let(HM::format) ?: amount.orEmpty()
            return when (NoteAgenda.away(of, today)) {
                1 -> (if (of.time != null) R.string.notes_tomorrow_at else R.string.notes_tomorrow_pay) to listOf(last)
                0 -> (if (of.time != null) R.string.notes_today_at else R.string.notes_today_pay) to listOf(last)
                -1 -> (if (of.time != null) R.string.notes_was_yesterday_at else R.string.notes_was_yesterday_pay) to listOf(last)
                else -> (if (of.time != null) R.string.notes_was_day_at else R.string.notes_was_day_pay) to listOf(day(of.day, l), last)
            }
        }

        private fun day(d: LocalDate, l: Locale) =
            if (l.language == "it") DayArticle.il(d.dayOfMonth) + DateTimeFormatter.ofPattern("dd/MM").format(d) else DateTimeFormatter.ofPattern("d MMM", l).format(d)
    }
}

/** La sveglia di un impegno, e tutto ciò che la farebbe perdere: il telefono riacceso, l'app aggiornata, l'ora o il fuso cambiati. */
class NoteAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val app = ctx.applicationContext as PhoneApp; val done = goAsync()
        app.scope.launch { try { app.notes.remind() } finally { done.finish() } }
    }
}
