package it.pixelbox.cmwatch.mobile

import android.net.Uri
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.mobile.ui.AttachMenuItems
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.FilmContent
import it.pixelbox.cmwatch.mobile.ui.FilmFrom
import it.pixelbox.cmwatch.mobile.ui.V3
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Da chiamare dentro la composizione (`remember`): scritto fuori, lo stato rovina le classi che girano dopo nella stessa JVM. */
private fun film(phase: Filmati.Phase, words: Boolean = false, edit: Boolean = false) = Filmati.Film(Uri.parse("content://films/1"), 1).also { f ->
    f.phase = phase; f.duration = 11.0; f.editing = edit; f.why = "la rete non risponde"
    if (words) { f.lines += Filmati.Line(0, 0.0, 2.6, "La pagina del negozio è aperta."); f.lines += Filmati.Line(1, 4.0, 8.9, "Quando tocco il carrello, il totale in basso trema.") }
}

/** app-filma-28-12 (disegno idea-5): il foglio di un filmato, di notte, di giorno, a 320 dp col testo grande, e quando qualcosa non va. */
class FilmSheetScreenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")
    @After fun night() { V3.day = false }
    private fun shot(make: () -> Filmati.Film, day: Boolean = false, to: String? = "storefront", text: String = "") = paparazzi.snapshot {
        val f = remember { make() }
        CmPhoneTheme(still = true, day = day) {
            Box(Modifier.background(V3.S1).padding(top = 16.dp)) {
                FilmContent(f, FilmFrom.CAMERA, to, text, "62 MB", "52 MB", {}, {}, {}, {}) { Box(Modifier.fillMaxWidth().aspectRatio(1.5f).background(Color(0xFF1D2B3E), RoundedCornerShape(14.dp))) }
            }
        }
    }
    @Test fun parole() = shot({ film(Filmati.Phase.WORDS, true) }, text = "guarda il totale")
    @Test fun correggoGiorno() = shot({ film(Filmati.Phase.WORDS, true, edit = true) }, day = true)
    @Test fun carta320Font13() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (320 * 2.75).toInt(), fontScale = 1.3f))
        shot({ film(Filmati.Phase.WORDS, true) }, to = null)
    }
    @Test fun troppoGrande() = shot({ film(Filmati.Phase.TOO_BIG) })
    @Test fun nonArrivato() = shot({ film(Filmati.Phase.FAILED) })
    @Test fun menu() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { Column(Modifier.background(V3.S1)) { AttachMenuItems(attach = true, files = true, onRecurring = null, onGallery = {}, onCamera = {}, onFile = {}, onMine = {}, onFilm = {}) } }
    }
}

/** Coi tocchi veri: la matita apre le frasi, la × ne toglie una, «Manda» manda; mentre sale «Manda» non risponde. */
class FilmSheetToccoTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java),
    )

    private fun taps(make: () -> Filmati.Film, vararg tags: String): Pair<List<String>, Filmati.Film> {
        val calls = mutableListOf<String>()
        lateinit var view: ComposeView
        lateinit var film: Filmati.Film
        view = ComposeView(paparazzi.context).apply {
            setContent {
                val f = remember { make().also { film = it } }
                CmPhoneTheme(still = true) {
                    FilmContent(f, FilmFrom.CAMERA, "storefront", "", "1 MB", "52 MB", { calls += "chiudi" }, { calls += "rifai" }, { calls += "riprova" }, { calls += "manda" }) { Box(Modifier.fillMaxWidth().aspectRatio(2f)) }
                }
                LaunchedEffect(Unit) {
                    repeat(10) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    for (t in tags) {
                        val n = all((root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode).single { it.config.getOrNull(SemanticsProperties.TestTag) == t }
                        tap(root, n.boundsInRoot.center.x, n.boundsInRoot.center.y); repeat(6) { withFrameNanos {} }
                    }
                }
            }
        }
        paparazzi.gif(view, end = 1000, fps = 60)
        return calls to film
    }

    @Test fun theWordsAreRemovedAndTheFilmIsSent() {
        val (calls, f) = taps({ film(Filmati.Phase.WORDS, true) }, "filmato-matita", "filmato-togli-0", "filmato-matita", "filmato-manda", "filmato-rifai", "filmato-chiudi")
        assertEquals(listOf("manda", "rifai", "chiudi"), calls)
        assertEquals(listOf(1) to false, f.lines.map { it.k } to f.editing)
    }
    @Test fun whileItGoesUpSendDoesNotAnswer() { assertEquals(emptyList<String>(), taps({ film(Filmati.Phase.UPLOADING) }, "filmato-manda").first) }

    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }
    private fun tap(v: View, x: Float, y: Float) {
        val t = SystemClock.uptimeMillis()
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0))
        v.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, x, y, 0))
    }
    private fun <T> silent(type: Class<T>): T = type.cast(
        java.lang.reflect.Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, m, _ ->
            when (m.name) { "newFrameHandler" -> silent(SnapshotHandler.FrameHandler::class.java); "hashCode" -> 0; "equals" -> false; "toString" -> "silent"; else -> null }
        },
    )
}
