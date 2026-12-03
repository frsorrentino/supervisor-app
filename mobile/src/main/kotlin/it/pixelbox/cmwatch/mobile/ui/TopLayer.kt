package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Lo strato in cima alla schermata (app-suggerimenti-mazzo-03-12, Franz 03/12 20:46 e 21:05: «le card al trascinamento finivano sotto
 * altri elementi dell'interfaccia»): disegnato per ultimo alla radice, sopra la home, le colonne e la barra della master, come
 * ReadingOverlayHost. Chi ne ha bisogno ci mette un contenuto e lo toglie; lo strato non ha gesti suoi, quindi non ferma nessun tocco.
 * Le coordinate sono quelle della radice (positionInRoot). Lo usa il mazzo di «Avvisi e suggerimenti» per la scheda in mano o in volo.
 */
class TopLayer {
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
}

val LocalTopLayer = staticCompositionLocalOf<TopLayer?> { null }

@Composable
fun TopLayerHost(layer: TopLayer) {
    layer.content?.invoke()
}
