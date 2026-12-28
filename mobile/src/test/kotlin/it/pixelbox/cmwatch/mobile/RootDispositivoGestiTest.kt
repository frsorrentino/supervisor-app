package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.RootRequest
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.RootFase
import it.pixelbox.cmwatch.mobile.ui.RootNotice
import it.pixelbox.cmwatch.mobile.ui.RootSheetBody
import it.pixelbox.cmwatch.rules.RootCard
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * I gesti di RootDispositivoTest. Stanno a parte perché `gif` qui serve solo a far girare la composizione: senza il gestore silenzioso la
 * verifica cerca un video di riferimento che non c'è, e la gif interrotta fa cadere anche le prove dopo (run 52337044214).
 */
class RootDispositivoGestiTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (412 * 2.75).toInt(), screenHeight = (892 * 2.75).toInt()),
        theme = "android:Theme.Material.NoActionBar",
        snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val f = Json.parseToJsonElement(File("../contract/root-sample.json").readText()).jsonObject
    private val root = ContractJson.json.decodeFromJsonElement(ListSerializer(RootRequest.serializer()), f["root"]!!)
    private val cons = root[1]; private val fuori = root[2]
    private val now = cons.creata + 60
    private val altrove = RootCard.Dove.Altrove("Pixel di prova")

    @Test fun readOnlySheetRefusesButDoesNotApprove() {
        val seen = mutableMapOf<String, Boolean>()
        var said = false; var refused = 0
        probe({ RootSheetBody(fuori, now, RootFase.CHIEDI, null, false, {}, {}, { refused++ }, {}, dove = altrove) }) { v ->
            for (t in listOf("root-approva", "root-letto", "root-rifiuta", "root-cmd")) seen[t] = v.tag(t) != null
            said = v.texts().any { "Pixel di prova" in it }
            v.tag("root-rifiuta")!!.config[SemanticsActions.OnClick].action!!()
        }
        assertEquals(mapOf("root-approva" to false, "root-letto" to false, "root-rifiuta" to true, "root-cmd" to true), seen)
        assertTrue(said); assertEquals(1, refused)
    }

    @Test fun eachRequestOpensItsOwnSheet() {
        val opened = mutableListOf<String>()
        var texts = emptyList<String>(); var register = true
        probe({ RootNotice(listOf(cons, fuori), altrove, now, { opened += it }, {}) }) { v ->
            texts = v.texts(); register = v.tag("root-registra") != null
            v.nodes().filter { it.config.getOrNull(SemanticsProperties.TestTag) == "root-avviso-riga" }.forEach { it.config[SemanticsActions.OnClick].action!!() }
        }
        assertEquals(listOf(cons.id, fuori.id), opened)
        assertTrue(texts.toString(), "2 comandi di root: approva sul Pixel di prova" in texts)
        assertTrue(texts.toString(), cons.motivo in texts && fuori.motivo in texts)
        assertFalse(register)
    }

    @Test fun nobodyEnabledLeadsToTheRegistration() {
        var asked = 0
        probe({ RootNotice(listOf(cons), RootCard.Dove.Registra, now, {}, { asked++ }) }) { v -> v.tag("root-registra")!!.config[SemanticsActions.OnClick].action!!() }
        assertEquals(1, asked)
    }

    private fun probe(ui: @Composable () -> Unit, look: (ComposeView) -> Unit) {
        lateinit var view: ComposeView
        var done = false
        view = ComposeView(paparazzi.context).apply {
            setContent { CmPhoneTheme(still = true) { ui() }; LaunchedEffect(Unit) { repeat(5) { withFrameNanos {} }; look(view); done = true } }
        }
        paparazzi.gif(view, end = 500, fps = 60)
        assertTrue("la schermata non è stata guardata", done)
    }
    private fun ComposeView.nodes() = all((getChildAt(0) as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode)
    private fun ComposeView.tag(t: String) = nodes().firstOrNull { it.config.getOrNull(SemanticsProperties.TestTag) == t }
    private fun ComposeView.texts() = nodes().flatMap { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }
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
