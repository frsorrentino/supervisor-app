package it.pixelbox.cmwatch.mobile

import android.view.ActionMode
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.mobile.ui.LinkText
import it.pixelbox.cmwatch.mobile.ui.LocalQuoteDraft
import it.pixelbox.cmwatch.mobile.ui.Quotable
import it.pixelbox.cmwatch.mobile.ui.QuoteDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Il menu della selezione nella chat (app-apri-url-selezione-22-12): una pressione lunga vera sul testo, poi le voci che il menu mostra.
 * L'indirizzo è lungo e va a capo, scritto in un testo senza link, come in un blocco di codice. Paparazzi fa solo da motore dei fotogrammi.
 */
class MenuSelezioneTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, snapshotHandler = silent(SnapshotHandler::class.java))

    // Il motore di Paparazzi non ha il riconoscitore di testo di Android, che allarga la selezione da solo.
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    @Before fun noSmartSelection() { androidx.compose.foundation.ComposeFoundationFlags.isSmartSelectionEnabled = false }

    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    @After fun smartSelection() { androidx.compose.foundation.ComposeFoundationFlags.isSmartSelectionEnabled = true }

    private val url = "https://supervisor.example.com/progetti/atlas-shop/rapporti/2026/12/22/rimborsi-della-settimana?vista=completa"
    private val text = "supervisor ha scritto il rapporto qui:\ncurl -s $url | head"

    @Test fun aPieceOfAnAddressOffersOpenAndOpensAllOfIt() {
        val r = press("atlas-shop", tap = "Apri")
        assertEquals(listOf("Copia", "Apri", "Cita", "Cita tutto"), r.titles.take(4).map(::it))
        assertEquals(listOf(url), r.opened)
    }

    @Test fun textWithoutAnAddressHasNoOpen() {
        val r = press("rapporto qui", tap = "Cita")
        assertEquals(listOf("Copia", "Cita", "Cita tutto"), r.titles.take(3).map(::it))
        assertEquals(emptyList<String>(), r.opened)
        assertEquals(listOf("rapporto"), r.quoted)
    }

    // La stessa parola sta anche nell'indirizzo: decide il posto.
    @Test fun aWordThatIsAlsoInTheAddressHasNoOpen() {
        val r = press("supervisor ha", tap = null)
        assertTrue(r.titles.isNotEmpty())
        assertEquals(emptyList<String>(), r.titles.map(::it).filter { it == "Apri" })
    }

    private fun it(s: String) = when (s) { "Copy" -> "Copia"; "Open" -> "Apri"; "Quote" -> "Cita"; "Quote all" -> "Cita tutto"; else -> s }

    private class Result(val titles: List<String>, val opened: List<String>, val quoted: List<String>)

    private fun press(word: String, tap: String?): Result {
        val opened = mutableListOf<String>()
        val draft = QuoteDraft()
        var titles = emptyList<String>()
        var layout: TextLayoutResult? = null
        var x0 = 0f; var y0 = 0f
        lateinit var compose: ComposeView
        val host = object : FrameLayout(paparazzi.context) {
            override fun startActionModeForChild(v: View, cb: ActionMode.Callback, type: Int): ActionMode {
                val items = mutableListOf<Pair<String, MenuItem>>()
                val menu = menu(items)
                val mode = Mode(menu)
                cb.onCreateActionMode(mode, menu)
                titles = items.map { it.first }
                tap?.let { t -> items.firstOrNull { i -> this@MenuSelezioneTest.it(i.first) == t }?.let { i -> cb.onActionItemClicked(mode, i.second) } }
                return mode
            }
        }
        compose = ComposeView(paparazzi.context).apply {
            setContent {
                CompositionLocalProvider(LocalQuoteDraft provides draft, LocalUriHandler provides object : UriHandler { override fun openUri(uri: String) { opened += uri } }) {
                    Column(Modifier.fillMaxSize()) {
                        Quotable(text, null) {
                            SelectionContainer {
                                LinkText(AnnotatedString(text), Modifier.onGloballyPositioned { c -> c.positionInRoot().let { x0 = it.x; y0 = it.y } }, onTextLayout = { layout = it })
                            }
                        }
                    }
                }
                LaunchedEffect(Unit) {
                    repeat(5) { withFrameNanos {} }
                    val b = layout!!.getBoundingBox(text.indexOf(word) + 2)
                    val root = compose.getChildAt(0)
                    root.requestFocus()
                    val t = android.os.SystemClock.uptimeMillis()
                    fun send(action: Int, at: Long) = MotionEvent.obtain(t, at, action, x0 + b.center.x, y0 + b.center.y, 0).let { e -> e.source = android.view.InputDevice.SOURCE_TOUCHSCREEN; root.dispatchTouchEvent(e); e.recycle() }
                    send(MotionEvent.ACTION_DOWN, t)
                    // Il tempo della pressione lunga è vero, non quello dei fotogrammi.
                    repeat(20) { Thread.sleep(50); withFrameNanos {} }
                    send(MotionEvent.ACTION_UP, t + 1000)
                    repeat(20) { withFrameNanos {} }
                }
            }
        }
        host.addView(compose, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        paparazzi.gif(host, end = 6000, fps = 30)
        return Result(titles, opened, draft.saved().map { it.first })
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
