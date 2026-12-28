package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.ShareFormScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * app-condividi-nome-28-12 (Franz 28/12 16:27, «condividi con accesso limitato non genera il qrcode»): senza il nome «Crea il QR» era
 * spento e niente lo diceva. Ora il tocco porta al campo e dice che cosa manca; col nome parte.
 */
class CondividiNomeTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val missing = "Manca il nome di chi userà il QR."

    @Test fun withoutANameTheButtonLeadsToTheField() {
        val sent = mutableListOf<String>()
        val shown = mutableListOf<Boolean>()
        var focused = false
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme { ShareFormScreen("/w/personali/pratiche-demo", onClose = {}) { n, _ -> sent += n } }
                LaunchedEffect(Unit) {
                    suspend fun frames() = repeat(20) { withFrameNanos {} }
                    frames(); shown += view.says(missing)
                    view.tag("condividi-crea").config[SemanticsActions.OnClick].action!!(); frames()
                    shown += view.says(missing)
                    focused = view.tag("condividi-nome").config.getOrNull(SemanticsProperties.Focused) == true
                    assertEquals(emptyList<String>(), sent)
                    view.tag("condividi-nome").config[SemanticsActions.SetText].action!!(AnnotatedString("Prova")); frames()
                    shown += view.says(missing)
                    view.tag("condividi-crea").config[SemanticsActions.OnClick].action!!(); frames()
                }
            }
        }
        paparazzi.gif(view, end = 3_000, fps = 60)
        assertEquals("l'errore c'è solo dopo il tocco e finché manca il nome", listOf(false, true, false), shown)
        assertTrue("il cursore non è nel campo del nome", focused)
        assertEquals(listOf("Prova"), sent)
    }

    @Test fun whileThePcAnswersTheButtonIsOff() {
        var off = false
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme { ShareFormScreen("/w/personali/pratiche-demo", initialName = "Prova", busy = true, onClose = {}) { _, _ -> } }
                LaunchedEffect(Unit) { repeat(10) { withFrameNanos {} }; off = view.tag("condividi-crea").config.getOrNull(SemanticsProperties.Disabled) != null }
            }
        }
        paparazzi.gif(view, end = 500, fps = 60)
        assertTrue(off)
    }

    private fun ComposeView.nodes() = all((getChildAt(0) as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode)
    private fun ComposeView.tag(t: String) = nodes().first { it.config.getOrNull(SemanticsProperties.TestTag) == t }
    private fun ComposeView.says(s: String) = nodes().any { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == s } }
    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }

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
