package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.flow.collectLatest

/** Fotogrammi fermi di fila prima di dire che il foglio è arrivato: un decimo di secondo a 60 Hz. */
private const val STILL_FRAMES = 6

/**
 * Rende di nuovo toccabile un foglio fermo (app-lancia-tocchi-28-12; Franz, 28/12 19:32: «il tap sulla stella non produce alcuna modifica»).
 *
 * Alzato con uno scatto, il foglio cambia misura mentre si muove, perché fa posto alla barra di stato. In quel momento
 * `AnchoredDraggableState.updateAnchors` segna un bersaglio che chi ha avviato lo scatto non cancella: `isAnimationRunning` resta vero per
 * sempre e il foglio si prende ogni tocco come «fermati»; a volte si ferma anche un po' sotto il suo posto. Vale per Foundation 1.11.4 e,
 * letto nei sorgenti, ancora per la 1.13.1. `expand()` e `partialExpand()` invece il bersaglio lo cancellano alla fine: qui portano il
 * foglio fermo al bersaglio che già dichiara. Mai sotto il dito, che perderebbe la presa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Modifier.wakeWhenStill(state: SheetState): Modifier {
    var finger by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        snapshotFlow { state.isAnimationRunning && !finger }.collectLatest { stuck ->
            if (!stuck) return@collectLatest
            var y = Float.NaN
            var still = 0
            while (still < STILL_FRAMES) {
                withFrameNanos {}
                val now = runCatching { state.requireOffset() }.getOrDefault(Float.NaN)
                still = if (now == y) still + 1 else 0
                y = now
            }
            when (state.targetValue) {
                SheetValue.Expanded -> state.expand()
                SheetValue.PartiallyExpanded -> state.partialExpand()
                SheetValue.Hidden -> Unit
            }
        }
    }
    return pointerInput(state) {
        awaitPointerEventScope { while (true) finger = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed } }
    }
}
