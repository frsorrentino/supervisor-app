package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.SessionSheet
import it.pixelbox.cmwatch.mobile.ui.SheetActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * app-campo-pillola-29-12 (Franz 29/12 13:23): il tasto di destra alla stessa distanza dal bordo sopra, sotto e a destra, misurato sul campo
 * vero; con più righe in basso, e il + centrato sulla curva di sinistra. Il raggio che ne segue lo prova CampoPillolaTest. Paparazzi fa da
 * motore dei fotogrammi, come in SuggFocusTest.
 */
class CampoPillolaUiTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})
    private val tre = "Controlla le tre pagine di ieri.\nDimmi quali immagini mancano\ne prepara l'elenco."

    /** Le distanze in dp: del tasto (sopra, sotto, destra), del centro del + dal fondo e da sinistra, e l'altezza che si vede. */
    private data class Misura(val sopra: Float, val sotto: Float, val destra: Float, val piuSotto: Float, val piuLato: Float, val alto: Float)

    private fun misure(prima: String, dopo: String? = null, carattere: Float = 1f, fermo: Boolean = true): List<Misura> {
        val s = st.sessions.first { it.state == SessionState.IDLE && it.question == null }.copy(context = null)
        val out = mutableListOf<Misura>()
        var errore: Throwable? = null
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                val d = LocalDensity.current
                val draft: MutableState<String> = androidx.compose.runtime.remember { mutableStateOf(prima) }
                CompositionLocalProvider(LocalDensity provides Density(d.density, carattere)) {
                    CmPhoneTheme(still = fermo) { SessionSheet(s, st.ts, emptyList(), 120, none, draftState = draft, canAttach = true) }
                }
                LaunchedEffect(Unit) {
                    repeat(12) { withFrameNanos {} }
                    if (dopo != null) draft.value = dopo
                    repeat(if (dopo != null) 40 else 1) {
                        withFrameNanos {}
                        runCatching { out += misura(view, d.density) }.onFailure { errore = errore ?: it }
                    }
                }
            }
        }
        paparazzi.gif(view, end = 1200, fps = 60)
        errore?.let { throw it }
        assertTrue("nessuna misura", out.isNotEmpty())
        return out
    }

    private fun misura(view: ComposeView, density: Float): Misura {
        val tutti = tutti((view.getChildAt(0) as ViewRootForTest).semanticsOwner.rootSemanticsNode)
        val campo = tutti.first { SemanticsProperties.EditableText in it.config }.boundsInRoot
        fun tasto(id: Int) = tutti.first { n -> SemanticsProperties.Role in n.config && n.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(paparazzi.context.getString(id)) == true }
        val invia = tasto(R.string.send)
        val piu = tasto(R.string.attach_image)
        val y = invia.positionInRoot.y
        return Misura(
            (y - campo.top) / density, (campo.bottom - y - invia.size.height) / density, (campo.right - invia.positionInRoot.x - invia.size.width) / density,
            (campo.bottom - piu.positionInRoot.y - piu.size.height / 2f) / density, (piu.positionInRoot.x + piu.size.width / 2f - campo.left) / density, campo.height / density,
        )
    }

    private fun tutti(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { tutti(it) }

    private fun uguali(m: Misura, riga: Float) {
        val d = (riga - 40f) / 2
        assertEquals("sotto: $m", d, m.sotto, 0.5f)
        assertEquals("a destra: $m", d, m.destra, 0.5f)
        assertEquals("il + dal fondo: $m", riga / 2, m.piuSotto, 0.5f)
        assertEquals("il + da sinistra: $m", riga / 2, m.piuLato, 0.5f)
    }

    @Test fun `con una riga 8 dp sopra, sotto e a destra`() {
        val m = misure("Controlla").last()
        assertEquals("alto: $m", 56f, m.alto, 0.5f)
        assertEquals("sopra: $m", 8f, m.sopra, 0.5f)
        uguali(m, 56f)
    }

    // Il campo si apre già con la bozza di tre righe: la riga sola non si è mai vista.
    @Test fun `aperto con tre righe i tasti stanno in basso, alla stessa distanza`() {
        val m = misure(tre).last()
        assertTrue("tre righe: $m", m.alto > 90f)
        uguali(m, 56f)
    }

    @Test fun `col testo di sistema più grande la distanza cresce uguale da tutte le parti`() {
        val m = misure("Controlla", carattere = 1.5f).last()
        assertTrue("più alto: $m", m.alto > 60f)
        assertEquals("sopra: $m", m.sotto, m.sopra, 0.5f)
        uguali(m, m.alto)
    }

    // Il campo cresce con la molla: in nessun fotogramma il tasto finisce sotto il bordo che si vede.
    @Test fun `mentre il campo cresce il tasto resta sul fondo visibile`() {
        val mm = misure("Controlla", dopo = tre, fermo = false)
        assertTrue("è cresciuto: ${mm.first().alto} -> ${mm.last().alto}", mm.last().alto > mm.first().alto + 30f)
        assertTrue("si vede crescere", mm.any { it.alto > mm.first().alto + 3f && it.alto < mm.last().alto - 3f })
        mm.forEach { assertEquals("sotto: $it", 8f, it.sotto, 1f) }
    }

    // Un messaggio di tre righe inviato: il bordo cala subito, lo spazio attorno con la molla. Il tasto non esce mai sotto il bordo.
    @Test fun `mentre il campo cala il tasto resta dentro il bordo`() {
        val mm = misure(tre, dopo = "Controlla", fermo = false)
        assertTrue("è calato: ${mm.first().alto} -> ${mm.last().alto}", mm.last().alto < mm.first().alto - 30f)
        mm.forEach { assertEquals("sotto: $it", 8f, it.sotto, 1f) }
    }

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
