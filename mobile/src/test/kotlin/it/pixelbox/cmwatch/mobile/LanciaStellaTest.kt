package it.pixelbox.cmwatch.mobile

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.Favorite
import it.pixelbox.cmwatch.contract.Project
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.FavActions
import it.pixelbox.cmwatch.mobile.ui.FavMarks
import it.pixelbox.cmwatch.mobile.ui.LaunchSheet
import it.pixelbox.cmwatch.mobile.ui.LocalFavActions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/** La stella di «Lancia» (segnalazione di Franz, 28/12 19:32: «dall'app il tap sulla stella non produce alcuna modifica»), con tocchi veri. */
class LanciaStellaTest {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar", snapshotHandler = silent(SnapshotHandler::class.java),
    )
    private val base = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private fun p(n: String) = Project(path = "/w/demo/$n", name = n, account = "personale", lastUsed = 10)
    private val st = base.copy(ops = base.ops.orEmpty() + listOf("fav_add", "fav_remove"), favorites = listOf(Favorite(path = "/w/demo/orto", name = "orto")), projects = listOf(p("orto"), p("faro")))

    @Test fun aTapOnTheStarReachesTheAction() {
        val calls = mutableListOf<String>()
        val acts = FavActions(add = { path, _, _ -> calls += "add $path" }, remove = { path, _, _ -> calls += "remove $path" }, tap = {})
        var stars = 0
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                CmPhoneTheme(still = true) { CompositionLocalProvider(LocalFavActions provides acts) { LaunchSheet(st) { _, _ -> } } }
                LaunchedEffect(Unit) {
                    repeat(10) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    val all = all((root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode).filter { it.config.getOrNull(SemanticsProperties.TestTag) == "lancia-stella" }
                    stars = all.size
                    for (n in all) { tap(root, n.boundsInRoot.center.x, n.boundsInRoot.center.y); repeat(6) { withFrameNanos {} } }
                }
            }
        }
        paparazzi.gif(view, end = 1000, fps = 60)
        assertEquals("stelle", 2, stars)
        assertEquals(setOf("remove /w/demo/orto", "add /w/demo/faro"), calls.toSet())
        assertTrue(calls.toString(), calls.size == 2)
    }

    /** app-lancia-tocchi-28-12: col PC che risponde dopo secondi la stella cambia lo stesso al tocco; se il PC rifiuta, torna com'era. */
    @Test fun theStarChangesAtOnceAndGoesBackIfThePcRefuses() {
        val seen = mutableListOf<List<String>>()
        val answer = CompletableDeferred<Boolean>()
        val marks = FavMarks()
        lateinit var view: ComposeView
        view = ComposeView(paparazzi.context).apply {
            setContent {
                val scope = rememberCoroutineScope()
                val acts = remember { FavActions(add = { path, _, _ -> scope.launch { marks.follow(path, true, flowOf(st)) { answer.await() } } }, remove = { _, _, _ -> }, tap = {}, marks = marks) }
                CmPhoneTheme(still = true) { CompositionLocalProvider(LocalFavActions provides acts) { LaunchSheet(st) { _, _ -> } } }
                LaunchedEffect(Unit) {
                    repeat(10) { withFrameNanos {} }
                    val root = view.getChildAt(0)
                    fun nodes() = all((root as ViewRootForTest).semanticsOwner.unmergedRootSemanticsNode)
                    fun labels() = nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull() }.filter { "preferiti" in it }
                    seen += labels()
                    val star = nodes().filter { it.config.getOrNull(SemanticsProperties.TestTag) == "lancia-stella" }[seen[0].indexOf("Aggiungi ai preferiti")]
                    tap(root, star.boundsInRoot.center.x, star.boundsInRoot.center.y); repeat(8) { withFrameNanos {} }
                    seen += labels()
                    answer.complete(false); repeat(8) { withFrameNanos {} }
                    seen += labels()
                }
            }
        }
        paparazzi.gif(view, end = 1000, fps = 60)
        assertEquals(listOf(1, 0, 1), seen.map { l -> l.count { it == "Aggiungi ai preferiti" } })
    }

    private fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { all(it) }
    private fun tap(v: View, x: Float, y: Float) {
        val t = SystemClock.uptimeMillis()
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0))
        v.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, x, y, 0))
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
