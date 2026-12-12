package it.pixelbox.cmwatch.mobile

import android.content.Context
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.mobile.ui.GuestNotify
import it.pixelbox.cmwatch.rules.Wake

/**
 * app-ospite-12-12 (bozza `ospite-impostazioni.png`): le tre scelte delle notifiche dell'ospite, sul telefono. Valgono solo in modo
 * ospite: una domanda suona con «ti chiede qualcosa»; un esito con «a fine lavoro», o con «documento pronto» se nomina un Word o un PDF.
 */
object GuestNotifyPrefs {
    private const val FILE = "guest"
    private val DOC = Regex("\\.(docx?|pdf|odt|xlsx?)\\b", RegexOption.IGNORE_CASE)

    fun read(ctx: Context): GuestNotify = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).let { p ->
        GuestNotify(ask = p.getBoolean("ask", true), doc = p.getBoolean("doc", true), done = p.getBoolean("done", false))
    }

    fun save(ctx: Context, n: GuestNotify) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("ask", n.ask).putBoolean("doc", n.doc).putBoolean("done", n.done).apply()
    }

    fun allows(n: GuestNotify, kind: Wake.NotifyKind, s: Session?): Boolean = when (kind) {
        Wake.NotifyKind.QUESTION -> n.ask
        Wake.NotifyKind.OUTCOME -> n.done || (n.doc && s?.outcome?.let { o -> DOC.containsMatchIn(o.short) || DOC.containsMatchIn(o.full) } == true)
        Wake.NotifyKind.STOPPED -> n.done
        else -> true
    }
}
