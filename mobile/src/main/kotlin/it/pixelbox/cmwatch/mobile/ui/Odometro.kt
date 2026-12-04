package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import it.pixelbox.cmwatch.rules.Odometro as Odo
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * app-barre-odometer-04-12 (Franz 04/12 08:11): un numero del tabellone come l'Odometer di designbookmark ([Odo], rules/Odometro.kt): ogni colonna rotola
 * sulla sua molla, il riporto va a sinistra, le cifre stanno su un tamburo con la sfocatura verticale della loro velocità, le colonne in testa
 * crescono e si chiudono, sopra e sotto la finestra sfuma. Compare da 0 quando si vede ([LocalComparsa]) e poi rotola solo a un cambio; il
 * valore già mostrato si salva, così una riga che torna in vista non riparte. Con le animazioni spente (e negli snapshot) disegna [still], il
 * testo di sempre. Ingombra quanto il testo, con la stessa linea di base; la finestra del tamburo esce di poco sopra e sotto.
 */
@Composable
internal fun Odometro(value: Int, style: TextStyle, color: Color, modifier: Modifier = Modifier, still: @Composable () -> Unit) {
    if (animationsOff() || value < 0) { Box(modifier) { still() }; return }
    val comparsa = LocalComparsa.current
    var shown by rememberSaveable { mutableStateOf<Int?>(null) }
    val digits = Odo.digits(value)
    val engine = remember(digits) {
        Odo.Engine(digits).also { it.set(if (Odo.from(shown, value, false) == 0) 0 else (shown ?: value), instant = true) }
    }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(value, engine) {
        val from = Odo.from(shown, value, false)
        if (from == null) { engine.set(value, instant = true); shown = value; tick++; return@LaunchedEffect }
        if (shown == null) comparsa.attendi()
        shown = value
        engine.set(value)
        var last = withFrameNanos { it }
        while (!engine.still) {
            val now = withFrameNanos { it }
            engine.frame((now - last) / 1e9f)
            last = now
            tick++
        }
        engine.settle()
        tick++
    }

    val measurer = rememberTextMeasurer()
    val glyphs = remember(style, measurer) { (0..9).map { measurer.measure(it.toString(), style, maxLines = 1) } }
    val dw = glyphs.maxOf { it.size.width }
    val lineH = glyphs[0].size.height
    val baseline = glyphs[0].firstBaseline.roundToInt()

    Layout(
        content = {
            // Da sinistra: la colonna più alta prima.
            for (col in engine.columns.reversed()) {
                Box(
                    Modifier
                        .graphicsLayer {
                            // Il fotogramma nuovo ([tick]) ridisegna senza ricomporre.
                            if (tick < 0) return@graphicsLayer
                            val h = style.fontSize.toPx()
                            val w = col.w.x
                            alpha = Odo.opacity(w)
                            scaleX = Odo.scaleX(w)
                            scaleY = Odo.stretch(col.s.v, h)
                            // La deviazione standard dell'originale, nel raggio di Android (sigma = 0,577·r + 0,5); solo in verticale.
                            val b = Odo.blur(col.s.v, h)
                            renderEffect = if (b >= 0.25f && android.os.Build.VERSION.SDK_INT >= 31) BlurEffect(0f, ((b - 0.5f) / 0.57735f).coerceAtLeast(0.01f), TileMode.Decal) else null
                        }
                        .drawBehind {
                            if (tick < 0) return@drawBehind
                            val h = style.fontSize.toPx()
                            val top = (size.height - lineH) / 2f
                            val x = col.s.x
                            val base = floor(x).toInt()
                            for (k in 0..3) {
                                val i = base - 1 + k
                                val g = Odo.glyph(i, col.c, engine.max)
                                if (g.isEmpty()) continue
                                val t = glyphs[g[0] - '0']
                                val d = Odo.drum(i, x)
                                val dx = (size.width - t.size.width) / 2f
                                translate(dx, top + d.y * h) {
                                    scale(1f, d.scaleY, pivot = Offset(t.size.width / 2f, lineH / 2f)) { drawText(t, color, alpha = d.alpha) }
                                }
                            }
                        },
                )
            }
        },
        modifier = modifier
            .semantics { text = AnnotatedString(value.toString()) }
            // L'ingombro è quello del testo: la finestra più alta sta centrata sulla riga ed esce di poco sopra e sotto.
            .layout { m, c ->
                val p = m.measure(c)
                layout(p.width, lineH, mapOf(FirstBaseline to baseline)) { p.place(0, -(p.height - lineH) / 2) }
            }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.2f to Color.Black, 0.8f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            },
    ) { ms, _ ->
        if (tick < 0) return@Layout layout(0, 0) {}
        val win = (style.fontSize.toPx() * Odo.WINDOW_EM).roundToInt().coerceAtLeast(lineH)
        val cols = engine.columns.reversed()
        val ws = cols.map { (it.w.x.coerceAtLeast(0f) * dw).roundToInt() }
        val ps = ms.mapIndexed { k, m -> m.measure(Constraints.fixed(ws[k], win)) }
        layout(ws.sum(), win) {
            var x = 0
            for (p in ps) { p.place(x, 0); x += p.width }
        }
    }
}
