package it.pixelbox.cmwatch.mobile

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.view.inspector.WindowInspector
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import it.pixelbox.cmwatch.rules.Riservata
import java.util.function.Consumer

/**
 * «Nascondi quando condivido lo schermo» (app-nascosta-condivisa-28-12), da Android 15. FLAG_SECURE c'è solo a ripresa in corso e mentre l'app
 * non si vede: sempre acceso bloccherebbe le schermate. Ogni finestra ha il suo: quelle già aperte (fogli, menu, dialoghi) si aggiornano tutte da qui, quelle
 * che si aprono dopo lo prendono dalla finestra sotto (`SecureFlagPolicy.Inherit` di Compose). Regole in [Riservata].
 */
class Riservatezza(private val app: Application) : Application.ActivityLifecycleCallbacks {
    private val prefs = app.getSharedPreferences("riservata", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private var stato by mutableStateOf(Riservata(accesa = possibile && prefs.getBoolean("accesa", false)))
    /** Un Consumer della classe Any: il tipo giusto esiste solo da Android 15. */
    private var ascolto: Any? = null

    val accesa: Boolean get() = stato.accesa
    val nascosta: Boolean get() = stato.nascosta

    fun parti() { if (possibile) { app.registerActivityLifecycleCallbacks(this); if (accesa) ascolta() } }

    fun accendi(on: Boolean) {
        if (!possibile) return
        prefs.edit().putBoolean("accesa", on).apply()
        passa(stato.copy(accesa = on))
        aperte.forEach(::miniatura)
        if (on) ascolta() else smetti()
    }

    fun mostra() = passa(stato.mostra())

    private fun passa(nuovo: Riservata) { stato = nuovo; applica() }

    @RequiresApi(35) private fun ascolta() {
        if (ascolto != null) return
        val c = Consumer<Int> { s -> passa(stato.ripresa(s == WindowManager.SCREEN_RECORDING_STATE_VISIBLE)) }
        ascolto = c
        c.accept(wm(app).addScreenRecordingCallback(app.mainExecutor, c))
    }

    @RequiresApi(35) @Suppress("UNCHECKED_CAST") private fun smetti() {
        (ascolto as? Consumer<Int>)?.let { wm(app).removeScreenRecordingCallback(it) }
        ascolto = null
        passa(Riservata(accesa = false).let { if (davanti > 0) it.davanti().assestata() else it })
    }

    private fun wm(c: Context) = c.getSystemService(WindowManager::class.java)

    private fun applica() {
        val su = stato.coperta
        for (v in WindowInspector.getGlobalWindowViews()) {
            val p = v.layoutParams as? WindowManager.LayoutParams ?: continue
            if (su == (p.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)) continue
            p.flags = if (su) p.flags or WindowManager.LayoutParams.FLAG_SECURE else p.flags and WindowManager.LayoutParams.FLAG_SECURE.inv()
            // Una finestra che si sta chiudendo può non esserci più.
            runCatching { wm(v.context).updateViewLayout(v, p) }
        }
    }

    /**
     * La miniatura dei recenti Android la fotografa all'uscita, prima che l'app sia coperta, e la mostra anche mentre l'app si riapre: a ripresa
     * in corso si vedeva l'ultima pagina (emulatore, 29/12). A opzione accesa la miniatura è vuota; le schermate non c'entrano.
     */
    private fun miniatura(a: Activity) = a.setRecentsScreenshotEnabled(!accesa)

    private val aperte = mutableSetOf<Activity>()
    private var davanti = 0
    private var visibili = 0
    private val assesta = Runnable { passa(stato.assestata()) }

    // Prima del contenuto: una finestra nuova nasce già coperta.
    override fun onActivityCreated(a: Activity, b: Bundle?) {
        aperte += a
        if (accesa) miniatura(a)
        if (stato.coperta) a.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    override fun onActivityResumed(a: Activity) {
        davanti++
        passa(stato.davanti())
        main.removeCallbacks(assesta); main.postDelayed(assesta, ASSESTA_MS)
    }
    override fun onActivityPaused(a: Activity) {
        davanti--
        if (davanti <= 0) { main.removeCallbacks(assesta); passa(stato.dietro()) }
    }
    override fun onActivityStarted(a: Activity) { visibili++ }
    override fun onActivityStopped(a: Activity) { visibili--; if (visibili <= 0) passa(stato.uscita()) }
    override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit
    override fun onActivityDestroyed(a: Activity) { aperte -= a }

    companion object {
        /** L'avviso di ripresa esiste da Android 15. */
        val possibile: Boolean get() = Build.VERSION.SDK_INT >= 35
        private const val ASSESTA_MS = 1_000L
    }
}
