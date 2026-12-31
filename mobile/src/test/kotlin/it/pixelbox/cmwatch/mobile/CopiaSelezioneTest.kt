package it.pixelbox.cmwatch.mobile

import android.view.ActionMode
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalClipboard
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.mobile.ui.ChatBody
import it.pixelbox.cmwatch.mobile.ui.LocalQuoteDraft
import it.pixelbox.cmwatch.mobile.ui.Quotable
import it.pixelbox.cmwatch.mobile.ui.QuoteDraft
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Copiando dalla chat del telefono, elenchi e spazi restano a posto (app-copia-elenchi-telefono-30-12): una pressione lunga vera sulla prima
 * parola, il dito fino in fondo al messaggio, poi «Copia» o «Cita». Sul codice del 30/12 il segno di ogni voce finiva su una riga sua.
 */
class CopiaSelezioneTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, snapshotHandler = silent(SnapshotHandler::class.java))

    // Il motore di Paparazzi non ha il riconoscitore di testo di Android, che allarga la selezione da solo.
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    @Before fun noSmartSelection() { androidx.compose.foundation.ComposeFoundationFlags.isSmartSelectionEnabled = false }

    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    @After fun smartSelection() { androidx.compose.foundation.ComposeFoundationFlags.isSmartSelectionEnabled = true }

    // Testi senza grassetti né link: per quelli Compose passa da Parcel, che qui non c'è. La tabella a schede la prova CopiaChatTest.
    private val list = "Ecco che cosa è successo:\n\n- 21:56: avvia il pagamento.\n- 21:57: la banca registra la rata.\n  - ricevuta sul sito\n\n1. Apri la pagina.\n2. Premi Riprova.\n\nPoi aspetta."
    private val want = "Ecco che cosa è successo:\n- 21:56: avvia il pagamento.\n- 21:57: la banca registra la rata.\n  - ricevuta sul sito\n1. Apri la pagina.\n2. Premi Riprova.\n\nPoi aspetta."

    @Test fun copyKeepsTheList() = assertEquals(want, all(list, "Copia").copied)

    @Test fun quoteKeepsTheList() = assertEquals(listOf(want), all(list, "Cita").quoted)

    @Test fun copyKeepsTablesAndCode() = assertEquals(
        "Ecco:\n\nNome\tOre\nalfa\t2\n\nif (ok) {\n    riprova()\n}",
        all("Ecco:\n\n| Nome | Ore |\n|---|---|\n| alfa | 2 |\n\n```\nif (ok) {\n    riprova()\n}\n```", "Copia").copied,
    )

    private fun it(s: String) = when (s) { "Copy" -> "Copia"; "Quote" -> "Cita"; else -> s }

    private class Result(val copied: String?, val quoted: List<String>)

    /** Sceglie tutto il messaggio col dito e tocca `tap` nel menu. */
    private fun all(text: String, tap: String): Result {
        var copied: String? = null
        val draft = QuoteDraft()
        var box = Rect.Zero
        lateinit var compose: ComposeView
        val board = object : Clipboard {
            override val nativeClipboard get() = error("non serve")
            override suspend fun getClipEntry(): ClipEntry? = null
            override suspend fun setClipEntry(clipEntry: ClipEntry?) { copied = clipEntry?.clipData?.getItemAt(0)?.text?.toString() }
        }
        var last: Pair<ActionMode.Callback, MutableList<Pair<String, MenuItem>>>? = null
        val host = object : FrameLayout(paparazzi.context) {
            override fun startActionModeForChild(v: View, cb: ActionMode.Callback, type: Int): ActionMode {
                val items = mutableListOf<Pair<String, MenuItem>>()
                val menu = menu(items)
                val mode = Mode(menu)
                cb.onCreateActionMode(mode, menu)
                last = cb to items
                return mode
            }
        }
        compose = ComposeView(paparazzi.context).apply {
            setContent {
                CompositionLocalProvider(LocalQuoteDraft provides draft, LocalClipboard provides board) {
                    Column(Modifier.fillMaxSize()) {
                        Quotable(text, null) { SelectionContainer { Box(Modifier.onGloballyPositioned { c -> box = c.boundsInRoot() }) { ChatBody(text) } } }
                    }
                }
                LaunchedEffect(Unit) {
                    repeat(5) { withFrameNanos {} }
                    val root = compose.getChildAt(0)
                    root.requestFocus()
                    val t = android.os.SystemClock.uptimeMillis()
                    fun send(action: Int, at: Long, x: Float, y: Float) = MotionEvent.obtain(t, at, action, x, y, 0).let { e -> e.source = android.view.InputDevice.SOURCE_TOUCHSCREEN; root.dispatchTouchEvent(e); e.recycle() }
                    val x = box.left + 12f; val y = box.top + 24f
                    send(MotionEvent.ACTION_DOWN, t, x, y)
                    // Il tempo della pressione lunga è vero, non quello dei fotogrammi.
                    repeat(20) { Thread.sleep(50); withFrameNanos {} }
                    for (i in 1..10) { send(MotionEvent.ACTION_MOVE, t + 1000 + i * 16, x + (box.right - 4f - x) * i / 10, y + (box.bottom - 4f - y) * i / 10); withFrameNanos {} }
                    send(MotionEvent.ACTION_UP, t + 1300, box.right - 4f, box.bottom - 4f)
                    repeat(20) { withFrameNanos {} }
                    last?.let { (cb, items) -> items.firstOrNull { i -> this@CopiaSelezioneTest.it(i.first) == tap }?.let { i -> cb.onActionItemClicked(Mode(menu(items)), i.second) } }
                    repeat(10) { withFrameNanos {} }
                }
            }
        }
        host.addView(compose, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        paparazzi.gif(host, end = 6000, fps = 30)
        return Result(copied, draft.saved().map { it.first })
    }

    private class Mode(private val m: Menu) : ActionMode() {
        override fun getMenu() = m
        override fun setTitle(title: CharSequence?) = Unit
        override fun setTitle(resId: Int) = Unit
        override fun setSubtitle(subtitle: CharSequence?) = Unit
        override fun setSubtitle(resId: Int) = Unit
        override fun setCustomView(view: View?) = Unit
        override fun invalidate() = Unit
        override fun finish() = Unit
        override fun getTitle(): CharSequence = ""
        override fun getSubtitle(): CharSequence = ""
        override fun getCustomView(): View? = null
        override fun getMenuInflater(): MenuInflater? = null
    }

    /** Un menu che tiene solo titolo e id delle voci. */
    private fun menu(into: MutableList<Pair<String, MenuItem>>): Menu = proxy(Menu::class.java) { name, a ->
        when (name) {
            "clear" -> { into.clear(); null }
            "add" -> { val id = a!![1] as Int; val i = proxy(MenuItem::class.java) { n, _ -> if (n == "getItemId") id else null }; into += a[3].toString() to i; i }
            else -> null
        }
    }

    private fun <T> proxy(type: Class<T>, f: (String, Array<out Any?>?) -> Any?): T = type.cast(
        java.lang.reflect.Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { p, m, a ->
            when (m.name) { "hashCode" -> System.identityHashCode(p); "equals" -> p === a?.get(0); "toString" -> type.simpleName; else -> f(m.name, a) }
        },
    )

    private fun <T> silent(type: Class<T>): T = type.cast(
        java.lang.reflect.Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, m, _ ->
            when (m.name) {
                "newFrameHandler" -> silent(SnapshotHandler.FrameHandler::class.java)
                "hashCode" -> 0
                "equals" -> false
                "toString" -> "silent"
                else -> null
            }
        },
    )
}
