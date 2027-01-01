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
import it.pixelbox.cmwatch.rules.NoteAgenda
import it.pixelbox.cmwatch.rules.NoteText
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * L'avviso di un impegno e la sua sveglia (app-note-date-31-12). Il tag della notifica è l'id della nota: lo Yoga la riconosce e non la
 * rispecchia, perché ha già il suo avviso.
 */
class NoteBell(private val ctx: Context) : NoteReminders.Bell {
    override fun ring(note: NotesOutbox.Note, of: NoteAgenda.At) {
        val nm = NotificationManagerCompat.from(ctx)
        ctx.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.notes_channel), NotificationManager.IMPORTANCE_HIGH))
        val (words, arg) = words(of, note.date.amount, LocalDate.now())
        val open = PendingIntent.getActivity(
            ctx, note.id.hashCode(), Intent(ctx, NotesActivity::class.java).setAction("note.${note.id}").putExtra(NotesActivity.NOTE, note.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_n_bell)
            .setContentTitle(NoteText.title(note.text).ifEmpty { ctx.getString(R.string.notes_untitled) })
            .setContentText(ctx.getString(words, arg))
            // L'ora dell'impegno: Android scrive da solo fra quanto è.
            .apply { of.time?.let { setWhen(of.day.atTime(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()) } }.setShowWhen(true).setCategory(NotificationCompat.CATEGORY_REMINDER)
            // Niente setOnlyAlertOnce: chi si ripete usa la stessa notifica, e con quella di ieri ancora lì oggi non suonerebbe.
            .setAutoCancel(true).setContentIntent(open).build()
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

        /** Il testo dice quando è l'impegno, non quando è l'avviso: alle 23:45 per le 00:15 è «Domani alle 00:15». Per un pagamento, quanto. */
        fun words(of: NoteAgenda.At, amount: String?, today: LocalDate): Pair<Int, String> {
            val day = of.day.compareTo(today)
            return of.time?.let { (if (day > 0) R.string.notes_tomorrow_at else if (day < 0) R.string.notes_yesterday_at else R.string.notes_today_at) to HM.format(it) }
                ?: ((if (day > 0) R.string.notes_tomorrow_pay else if (day < 0) R.string.notes_yesterday_pay else R.string.notes_today_pay) to amount.orEmpty())
        }
    }
}

/** La sveglia di un impegno, e tutto ciò che la farebbe perdere: il telefono riacceso, l'app aggiornata, l'ora o il fuso cambiati. */
class NoteAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val app = ctx.applicationContext as PhoneApp; val done = goAsync()
        app.scope.launch { try { app.notes.remind() } finally { done.finish() } }
    }
}
