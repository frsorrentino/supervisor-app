package it.pixelbox.cmwatch.mobile.ui


import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Rail

/**
 * Lo stile «Studio e Diretta», terza versione (approvato da Franz il 30/10 alle 09:49, compito app-home-riordino-29-10), solo
 * sulla superficie home e solo di notte; gli stessi valori di web/src/v3.css. Il colore appartiene allo stato: ambra aspetta
 * te, blu lavora, verde fatto, rosso fallito; struttura e azioni neutre, l'unico pieno è bianco. Caratteri OFL in res/font.
 */
internal object V3 {
    /** Le due versioni, un solo punto: `day` lo decide CmPhoneTheme. Marcatore giorno-b: «Attese in ambra», scelta di Franz del 30/10 21:56. */
    class Palette(
        val bg: Color, val s1: Color, val s2: Color, val s3: Color, val line: Color, val tx: Color, val tx2: Color, val tx3: Color, val act: Color, val onAct: Color,
        val wait: Color, val busy: Color, val good: Color, val red: Color, val waitFill: Color, val waitLine: Color, val redFill: Color,
    )
    // Grigi neutri, una scala sola (app-superfici-neutre-04-11, come web/src/v3.css): prima #0B0C0E, #121316, #1B1D22, #272A31, #25272D.
    // Testo e giorno neutri con lo stesso contrasto (app-audit-superfici-luci-04-11): prima #EDEEF0, #969BA4, #858A93; di giorno
    // #F1F4F8, #EAEEF4, #DFE4EB, #121418, #565C66, #60666F.
    private val Night = Palette(
        Color(0xFF0B0B0B), Color(0xFF111111), Color(0xFF181818), Color(0xFF222222), Color(0xFF2A2A2A), Color(0xFFEEEEEE), Color(0xFF9B9B9B), Color(0xFF8A8A8A), Color.White, Color(0xFF0B0B0B),
        // Verde Erba per successo e avanzamento (app-verde-nuovo-08-11, scelta di Franz 08/11 14:08, come web/src/v3.css): prima la
        // salvia #93B89B (app-sessioni-compatte-06-11), e prima ancora #5AA2FF e #34D399.
        Color(0xFFFFB23F), Color(0xFF8FA8D2), Color(0xFF71D083), Color(0xFFFF5A5F), Color(0xFF111111), Color(0xFF2A2A2A), Color(0xFF111111),
    )
    private val Day = Palette(
        Color(0xFFF4F4F4), Color.White, Color.White, Color(0xFFEDEDED), Color(0xFFE4E4E4), Color(0xFF141414), Color(0xFF5B5B5B), Color(0xFF656565), Color(0xFF141414), Color.White,
        Color(0xFF9A5700), Color(0xFF4A6A9C), Color(0xFF2A7E3B), Color(0xFFC9302F), Color(0xFFFFF6E5), Color(0xFFF2D7A2), Color(0xFFFFF3F2),
    )
    /** Un valore semplice, non uno stato di Compose: cambia solo col tema del sistema, che ricrea l'activity; scritto in composizione come stato chiudeva le composizioni delle prove successive. */
    var day = false
    private val p get() = if (day) Day else Night
    val Bg get() = p.bg; val S1 get() = p.s1; val S2 get() = p.s2; val S3 get() = p.s3; val Line get() = p.line
    val Tx get() = p.tx; val Tx2 get() = p.tx2; val Tx3 get() = p.tx3; val Act get() = p.act; val OnAct get() = p.onAct
    val Wait get() = p.wait; val Busy get() = p.busy; val Good get() = p.good; val Red get() = p.red
    /** Giorno: la zona che aspetta in ambra chiaro e le righe rosse in rosa; di notte le scatole normali. */
    /** Le fasce d'avviso: ambra piena di notte, ambra chiaro di giorno. */
    val Banner get() = if (day) p.waitFill else p.wait; val BannerInk get() = if (day) p.wait else p.onAct
    val WaitFill get() = p.waitFill; val WaitLine get() = p.waitLine; val RedFill get() = p.redFill
    val Sans = FontFamily(Font(R.font.v3_barlow_regular, FontWeight.Normal), Font(R.font.v3_barlow_medium, FontWeight.Medium))
    val Display = FontFamily(Font(R.font.v3_barlow_sc_medium, FontWeight.Medium), Font(R.font.v3_barlow_sc_semibold, FontWeight.SemiBold), Font(R.font.v3_barlow_sc_bold, FontWeight.Bold))
    val Mono = FontFamily(Font(R.font.v3_geist_mono_regular, FontWeight.Normal), Font(R.font.v3_geist_mono_medium, FontWeight.Medium))
    val Section get() = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp, color = Tx)
    val Name get() = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 20.sp, color = Tx)
    val Body get() = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 15.5.sp, lineHeight = 21.sp, color = Tx)
    val Small get() = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp, color = Tx2)
    val Meter get() = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp, color = Tx2)
    val RailText = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 16.sp)
    val Rail = 52.dp
    /** app-angoli-uniformi-03-12: il raggio unico di colonne, foglio della master, schede, fascia degli avvisi, bolle e casella (Angoli.DP). */
    val Corner = it.pixelbox.cmwatch.rules.Angoli.DP.dp
    val Shape = RoundedCornerShape(Corner)

    fun tone(g: it.pixelbox.cmwatch.rules.Rail.Glyph) = when (g) {
        it.pixelbox.cmwatch.rules.Rail.Glyph.WAITING -> Wait
        it.pixelbox.cmwatch.rules.Rail.Glyph.BUSY -> Busy
        it.pixelbox.cmwatch.rules.Rail.Glyph.DONE -> Good
        it.pixelbox.cmwatch.rules.Rail.Glyph.RED -> Red
        it.pixelbox.cmwatch.rules.Rail.Glyph.STILL -> Tx3
    }
}

/** I glifi di stato a contorno, con i significati di Telegram (StateGlyph.svelte): ▶ con l'anello del contesto, tratteggio chi è fermo; il quadrato è l'account di lavoro. */
@Composable
internal fun StateGlyph(kind: Rail.Glyph, ctx: Int? = null, size: Dp = 20.dp, square: Boolean = false, label: String? = null) {
    val col = V3.tone(kind)
    val m = if (label != null) Modifier.semantics { contentDescription = label } else Modifier
    // Effetto A (app-audit-grafica-animazioni-04-11, scelto da Franz il 04/11): fra ▶, ✓ e ✗ il segno cambia forma con la molla
    // invece di scattare. A riposo (`morph` null) si disegna come sempre, così le schermate ferme e i golden non cambiano.
    val off = animationsOff()
    val target = MARKS[kind]
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val prog = remember { Animatable(1f) }
    LaunchedEffect(target, off) {
        val prev = to
        if (target == null || prev == null || off) { from = target; to = target; prog.snapTo(1f); return@LaunchedEffect }
        if (prev === target) return@LaunchedEffect
        from = mix(from ?: prev, prev, prog.value); to = target
        prog.snapTo(0f)
        prog.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
    }
    val f = from; val tt = to; val p = prog.value
    val morph = if (f != null && tt != null && p < 1f && f !== tt) mix(f, tt, p) else null
    val busyness = if (morph == null) 0f else ((if (f === MARKS[Rail.Glyph.BUSY]) 1f - p else 0f) + (if (tt === MARKS[Rail.Glyph.BUSY]) p else 0f)).coerceIn(0f, 1f)
    Canvas(m.size(size)) {
        val u = this.size.minDimension / 20f
        fun outline(width: Float, color: Color = col, effect: PathEffect? = null, sweep: Float = 360f) {
            val st = Stroke(width * u, cap = if (sweep < 360f) StrokeCap.Round else StrokeCap.Butt, pathEffect = effect)
            val tl = Offset(1.8f * u, 1.8f * u); val sz = Size(16.4f * u, 16.4f * u)
            if (square) {
                // L'arco del contesto su un quadrato: la parte in proporzione del perimetro, da mezzogiorno.
                val e = if (sweep < 360f) PathEffect.dashPathEffect(floatArrayOf(sweep / 360f * 65.6f * u, 200f * u)) else effect
                drawRoundRect(color, tl, sz, CornerRadius(4.5f * u), style = Stroke(width * u, cap = st.cap, pathEffect = e))
            } else drawArc(color, -90f, sweep, false, tl, sz, style = st)
        }
        if (morph != null) {
            outline(if (kind == Rail.Glyph.BUSY) 2f else 1.8f, if (kind == Rail.Glyph.BUSY) col.copy(alpha = 0.28f) else col)
            val pth = Path().apply { moveTo(morph[0] * u, morph[1] * u); for (i in 1..3) lineTo(morph[2 * i] * u, morph[2 * i + 1] * u); moveTo(morph[8] * u, morph[9] * u); lineTo(morph[10] * u, morph[11] * u) }
            if (busyness > 0f) drawPath(Path().apply { moveTo(morph[0] * u, morph[1] * u); for (i in 1..3) lineTo(morph[2 * i] * u, morph[2 * i + 1] * u); close() }, col.copy(alpha = col.alpha * busyness))
            drawPath(pth, col, style = Stroke((1.8f - 0.6f * busyness) * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            return@Canvas
        }
        when (kind) {
            Rail.Glyph.BUSY -> {
                outline(2f, col.copy(alpha = 0.28f))
                val pct = (ctx ?: 0).coerceIn(0, 100)
                if (pct > 0) outline(2f, sweep = pct * 3.6f)
                val p = Path().apply { moveTo(8.3f * u, 6.7f * u); lineTo(13.6f * u, 10f * u); lineTo(8.3f * u, 13.3f * u); close() }
                drawPath(p, col); drawPath(p, col, style = Stroke(1.2f * u))
            }
            Rail.Glyph.STILL -> outline(1.8f, effect = PathEffect.dashPathEffect(floatArrayOf(2.6f * u, 2.4f * u)))
            Rail.Glyph.WAITING -> { outline(1.8f); waitingMark(u, col) }
            Rail.Glyph.DONE -> { outline(1.8f); polyline(u, col, 6.4f to 10.2f, 8.8f to 12.6f, 13.6f to 7.6f) }
            Rail.Glyph.RED -> { outline(1.8f); polyline(u, col, 7.3f to 7.3f, 12.7f to 12.7f); polyline(u, col, 12.7f to 7.3f, 7.3f to 12.7f) }
        }
    }
}

/** I segni di ▶, ✓ e ✗ con gli stessi sei punti (una spezzata di quattro e un tratto), così si interpolano; come `StateGlyph.svelte`. */
private val MARKS: Map<Rail.Glyph, FloatArray> = mapOf(
    Rail.Glyph.BUSY to floatArrayOf(8.3f, 6.7f, 13.6f, 10f, 8.3f, 13.3f, 8.3f, 6.7f, 8.3f, 6.7f, 8.3f, 6.7f),
    Rail.Glyph.DONE to floatArrayOf(6.4f, 10.2f, 8.8f, 12.6f, 13.6f, 7.6f, 13.6f, 7.6f, 13.6f, 7.6f, 13.6f, 7.6f),
    Rail.Glyph.RED to floatArrayOf(7.3f, 7.3f, 12.7f, 12.7f, 12.7f, 12.7f, 12.7f, 12.7f, 12.7f, 7.3f, 7.3f, 12.7f),
)

private fun mix(a: FloatArray, b: FloatArray, t: Float) = FloatArray(a.size) { a[it] + (b[it] - a[it]) * t }

private fun DrawScope.polyline(u: Float, col: Color, vararg pts: Pair<Float, Float>) {
    val p = Path().apply { pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * u, y * u) else lineTo(x * u, y * u) } }
    drawPath(p, col, style = Stroke(1.8f * u, cap = StrokeCap.Round))
}

private fun DrawScope.waitingMark(u: Float, col: Color) {
    drawArc(col, 170f, 270f, false, Offset(7.7f * u, 5.7f * u), Size(4.8f * u, 4.8f * u), style = Stroke(1.7f * u, cap = StrokeCap.Round))
    drawLine(col, Offset(10.6f * u, 10.2f * u), Offset(10f * u, 12f * u), 1.7f * u, StrokeCap.Round)
    drawCircle(col, 1.05f * u, Offset(10f * u, 14.7f * u))
}

/** Il titolo col binario: l'icona grigia allineata ai glifi, il titolo ai nomi, il numero accanto; a destra il riepilogo e l'apertura. */
/** La testata che si trascina con la pressione lunga: `drag` per primo, gli altri come sempre. */
@Composable
internal fun V3Section(drag: Modifier, title: String, icon: ImageVector, count: String? = null, right: String? = null, tag: String? = null, open: Boolean? = null, dot: Color? = null, nav: Boolean = false, hot: Boolean = false, onToggle: (() -> Unit)? = null) =
    V3Section(title, icon, count, right, tag, open, onToggle, drag, dot, nav, hot)

/**
 * Una voce che chiede Franz (app-richiede-te-righe-02-11, mockup richiede-te.png punti 1 e 3): il filo ambra a sinistra. Si disegna
 * sopra il fondo, senza spostare niente: accesa o spenta la riga ha la stessa misura.
 */
internal fun Modifier.hotEdge(hot: Boolean): Modifier = if (!hot) this else drawBehind {
    // Luce 2 (app-luci-02-11, luci2): una spia ambra sottile alta metà riga, con un alone piccolo fatto di due velature più larghe
    // (niente sfocature: costano su Android). Di giorno la spia piena di sempre, senza alone.
    val w = 2.5.dp.toPx(); val x = 4.dp.toPx(); val top = size.height * 0.24f; val h = size.height * 0.52f
    if (!V3.day) listOf(1.5.dp.toPx() to 0.30f, 4.dp.toPx() to 0.10f).forEach { (r, a) ->
        drawRoundRect(Color(0xFFFFB23F).copy(alpha = a), Offset(x - r, top - r), Size(w + 2 * r, h + 2 * r), CornerRadius(w / 2f + r))
    }
    drawRoundRect(if (V3.day) V3.Wait else Color(0xFFFFC867), Offset(x, top), Size(w, h), CornerRadius(w / 2f))
}

/** Il numero di una voce che chiede Franz: in una pillola ambra; altrimenti grigio accanto al nome, come sempre. */
@Composable
internal fun SectionCount(n: String, hot: Boolean, style: TextStyle, modifier: Modifier = Modifier) {
    if (!hot) { Text(n, style = style.copy(color = V3.Tx2), modifier = modifier); return }
    // Luce 2: la pillola col bordo appena acceso, senza alone.
    Text(n, style = style.copy(color = V3.Wait), modifier = modifier.clip(androidx.compose.foundation.shape.CircleShape).background(V3.Wait.copy(alpha = if (V3.day) 0.16f else 0.10f))
        .then(if (V3.day) Modifier else Modifier.border(1.dp, Color(0xFFFFB23F).copy(alpha = 0.28f), androidx.compose.foundation.shape.CircleShape)).padding(horizontal = 8.dp))
}

/**
 * L'unica struttura delle voci della home (Franz 31/10 17:04): sul fondo pagina, senza card e senza filo. `dot`: il pallino di stato
 * prima del riepilogo. `nav`: la voce porta altrove, freccina a destra al posto di quella che apre e chiude.
 */
@Composable
internal fun V3Section(title: String, icon: ImageVector, count: String? = null, right: String? = null, tag: String? = null, open: Boolean? = null, onToggle: (() -> Unit)? = null, drag: Modifier = Modifier, dot: Color? = null, nav: Boolean = false, hot: Boolean = false) {
    var m = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp).hotEdge(hot)
    if (onToggle != null) m = m.handCursor().clickable(onClick = onToggle)
    if (tag != null) m = m.testTag(tag)
    // La zona della pressione lunga: il gesto lo legge la lista (SummaryList), qui si dice solo dove sta il titolo.
    m = m.then(drag)
    // Frecce e riassunti sulla stessa verticale di quelli dentro le liste, che hanno 12 dp a destra (Franz 31/10 01:14).
    Row(m.heightIn(min = 36.dp).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(V3.Rail), contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (hot) V3.Wait else V3.Tx2, modifier = Modifier.capAlign(V3.Section).size(22.dp)) }
        Spacer(Modifier.width(8.dp))
        Text(title, style = V3.Section, maxLines = 1)
        count?.let { SectionCount(it, hot, V3.Section.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp), Modifier.padding(start = 8.dp)) }
        // Il riepilogo prende quello che avanza, mai addosso al numero (Franz 30/10 19:46), e sta su una riga: le parti che non entrano
        // cadono intere dall'ultima (app-riassunti-una-riga-03-11).
        Row(Modifier.weight(1f).padding(start = 12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            dot?.let { c -> Box(Modifier.padding(end = 6.dp).size(7.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c)) }
            right?.let { OneLineText(it, V3.Small, Modifier.weight(1f, fill = false)) }
        }
        if (open != null) TurnArrow(open, V3.Tx3, Modifier.padding(start = 6.dp).size(24.dp))
        else if (nav) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx3, modifier = Modifier.padding(start = 6.dp).size(24.dp))
    }
}

/**
 * Le icone a sinistra di un titolo stanno sul centro delle sue maiuscole, non sul centro della riga (Franz 03/11 12:15,
 * app-suggerimenti-icone-03-11): in Barlow le maiuscole stanno 0,042 em sotto il centro della riga (ascesa 1,0, discesa 0,2,
 * maiuscole 0,7 em), quindi l'icona scende di tanto. Segue il testo grande, perché si misura dal corpo del titolo.
 */
@Composable
internal fun Modifier.capAlign(title: TextStyle): Modifier {
    val d = androidx.compose.ui.platform.LocalDensity.current
    return this.then(Modifier.offset(y = with(d) { (title.fontSize * 0.042f).toDp() }))
}

/** Voce 5: la freccina delle voci richiudibili ruota, senza rimbalzo. Una sola per tutta l'app. */
@Composable
internal fun TurnArrow(open: Boolean, tint: Color, modifier: Modifier = Modifier, description: String? = null) {
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, if (animationsOff()) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(200, easing = CmMotion.easing), label = "turn")
    Icon(Icons.Rounded.ExpandMore, description, tint = tint, modifier = modifier.graphicsLayer { rotationZ = turn })
}

/** Voce 5, dove il corpo non è un elemento di una lista pigra: si apre in altezza, il contenuto entra quando c'è posto. */
@Composable
internal fun FoldIn(visible: Boolean, content: @Composable () -> Unit) {
    val still = animationsOff()
    androidx.compose.animation.AnimatedVisibility(
        visible,
        enter = if (still) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(200, easing = CmMotion.easing)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, delayMillis = 60)),
        exit = if (still) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(150, easing = CmMotion.easing)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(80)),
    ) { androidx.compose.foundation.layout.Box(Modifier.sheetIn()) { content() } }
}

/** Voce 5, nelle liste pigre: quel che compare aspetta che le sezioni sotto abbiano fatto posto, quel che esce sparisce prima che salgano. */
@Composable
internal fun androidx.compose.foundation.lazy.LazyItemScope.foldItem(): Modifier =
    if (animationsOff()) Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
    else Modifier.animateItem(fadeInSpec = androidx.compose.animation.core.tween(130, delayMillis = 170), fadeOutSpec = androidx.compose.animation.core.tween(80), placementSpec = CmMotion.bounce)

/** Il filetto delle scatole bianche del giorno B; di notte il fondo basta. */
internal fun Modifier.v3Edge(): Modifier = if (V3.day) border(1.dp, V3.Line, V3.Shape) else border(1.dp, LitEdge, V3.Shape)

/**
 * Luce 1 (app-luci-02-11, mockup luci2 della master, ok di Franz il 02/11 alle 22:24): riquadri, schede e voci del tabellone restano
 * piatti e scuri; il bordo di 1 dp prende luce solo nell'angolo in alto a sinistra e si spegne entro un terzo della larghezza.
 */
internal val LitEdge = Brush.linearGradient(
    0f to Color.White.copy(alpha = 0.30f), 0.18f to Color.White.copy(alpha = 0.07f), 0.40f to Color.Transparent,
    0.82f to Color.Transparent, 1f to Color.White.copy(alpha = 0.06f),
)

/** La lista a filo: un fondo solo, con le righe separate dal filo. */
@Composable
internal fun V3List(content: @Composable () -> Unit) {
    // Dentro una scheda (LocalSubCard) la lista è una sottoscheda, «Bordo leggero» di Franz (app-superfici-plancia-07-11, 07/11 17:56):
    // niente fondo suo, un bordo tenue e angoli più stretti.
    if (LocalSubCard.current) Column(Modifier.fillMaxWidth().clip(SubShape).border(1.dp, V3.S3, SubShape)) { content() }
    else Column(Modifier.fillMaxWidth().clip(V3.Shape).background(V3.S1).v3Edge()) { content() }
}

/** Le liste dentro la scheda aperta di una sessione sono sottoschede (app-superfici-plancia-07-11, variante B «Bordo leggero»). */
internal val LocalSubCard = androidx.compose.runtime.staticCompositionLocalOf { false }
internal val SubShape = RoundedCornerShape(10.dp)

/** Il fondo della pagina dove sta la sessione: sul tablet il pannello è una scheda (S1), altrove il fondo (app-superfici-plancia-07-11). */
internal val LocalPageBg = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.ui.graphics.Color?> { null }

/**
 * Una riga della lista col binario: icona o glifo a sinistra, poi il testo, in fondo quello che serve. `meter`: un riepilogo a
 * destra di un titolo corto; il titolo tiene la sua larghezza e il riepilogo prende quello che avanza, andando a capo. Dentro
 * `trailing` un testo lungo si misurerebbe per primo e lascerebbe al titolo una lettera per riga (Franz 30/10 16:03).
 */
@Composable
internal fun V3Row(first: Boolean = false, onClick: (() -> Unit)? = null, rail: @Composable () -> Unit, trailing: @Composable RowScope.() -> Unit = {}, meter: (@Composable () -> Unit)? = null, fill: Color = Color.Transparent, body: @Composable () -> Unit) {
    if (!first) Box(Modifier.fillMaxWidth().padding(start = 0.dp).heightIn(min = 1.dp, max = 1.dp).background(V3.Line))
    var m = Modifier.fillMaxWidth().background(fill).heightIn(min = 52.dp)
    if (onClick != null) m = m.handCursor().clickable(onClick = onClick)
    Row(m.padding(top = 10.dp, bottom = 10.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(V3.Rail), contentAlignment = Alignment.Center) { rail() }
        Spacer(Modifier.width(8.dp))
        if (meter == null) V3Split(Modifier.weight(1f), text = { Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { body() } }) { Row(verticalAlignment = Alignment.CenterVertically, content = trailing) }
        else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { body() }
            Row(Modifier.weight(1f).padding(start = 8.dp, end = 4.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { meter() }
            trailing()
        }
    }
}

/** La pillola tonale delle righe (Fatto, Avvia, Aggiungi): mai piena, salvo l'unico bottone pieno della schermata. `base`: il fondo pieno sotto il velo, quando il tasto sta su una fascia già velata (app-richiesta-in-vista-22-12). */
@Composable
internal fun V3Pill(text: String, filled: Boolean = false, confirmed: Boolean = false, base: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit) {
    val press = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    // `confirmed` (voce 11, Franz 02/11 15:38): il tasto toccato diventa la conferma, verde con la spunta, e cresce un poco.
    // D3 (app-motion-loops-04-11): confermato, verde scuro col bordo, l'etichetta sparisce e la spunta si disegna.
    // Tasti B (app-sessioni-compatte-06-11): pieno è il velo ambra di Tocca a te col suo bordo, mai il bianco.
    val bg by androidx.compose.animation.animateColorAsState(if (confirmed) CheckFill else if (filled) V3.Wait.copy(alpha = 0.14f) else V3.S3, androidx.compose.animation.core.tween(it.pixelbox.cmwatch.rules.Leave.CHECK_LABEL_MS), label = "pill-bg")
    val fg = if (confirmed) V3.Tx else if (filled) V3.Wait else V3.Tx
    androidx.compose.material3.Surface(onClick = { if (!confirmed) onClick() }, interactionSource = press, modifier = Modifier.pressScale(press), shape = pressShape(press), color = base?.let { bg.compositeOver(it) } ?: bg, contentColor = fg, border = if (confirmed) androidx.compose.foundation.BorderStroke(1.dp, CheckLine) else if (filled) androidx.compose.foundation.BorderStroke(1.dp, V3.Wait.copy(alpha = 0.6f)) else null) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 9.dp)) { CheckLabel(confirmed) { Text(text, style = V3.Name.copy(fontSize = 15.sp, color = fg), maxLines = 1, softWrap = false) } }
    }
}

/**
 * Il tema della v3 per i gusci che portano altro dentro: fogli, dialoghi, pannelli dei menu, Impostazioni (approvato da Franz il
 * 30/10 alle 19:25, compito app-menu-v3-30-10). Ogni testo del Material prende i caratteri giusti, senza toccare i contenuti.
 */
@Composable
internal fun V3Theme(content: @Composable () -> Unit) {
    val c = androidx.compose.material3.MaterialTheme.colorScheme
    val t = androidx.compose.material3.MaterialTheme.typography
    fun d(x: TextStyle, w: FontWeight = FontWeight.SemiBold) = x.copy(fontFamily = V3.Display, fontWeight = w)
    fun b(x: TextStyle) = x.copy(fontFamily = V3.Sans)
    androidx.compose.material3.MaterialTheme(
        colorScheme = c.copy(surface = V3.S1, surfaceContainer = V3.S2, surfaceContainerHigh = V3.S2, surfaceVariant = V3.S2, onSurface = V3.Tx, onSurfaceVariant = V3.Tx2, outline = V3.Line, primary = V3.Act, onPrimary = V3.OnAct),
        typography = t.copy(
            headlineSmall = d(t.headlineSmall, FontWeight.Bold), titleLarge = d(t.titleLarge, FontWeight.Bold), titleMedium = d(t.titleMedium), titleSmall = d(t.titleSmall),
            bodyLarge = b(t.bodyLarge), bodyMedium = b(t.bodyMedium), bodySmall = b(t.bodySmall), labelLarge = d(t.labelLarge), labelMedium = d(t.labelMedium),
            // Gli ultimi tre ruoli restavano in Roboto (audit grafica 04/11).
            labelSmall = b(t.labelSmall), headlineMedium = d(t.headlineMedium, FontWeight.Bold), displaySmall = d(t.displaySmall, FontWeight.Bold),
        ),
        content = content,
    )
}

/**
 * Un testo e, a destra, un contenuto senza larghezza fissa (un tasto, un valore, un nome). In una `Row` il contenuto si misura per
 * primo e al testo può restare una lettera per riga (Franz 30/10 16:03 e 19:46). Qui il testo ha la precedenza: se gli resta meno
 * di metà riga e non ci sta intero, il contenuto scende sotto, allineato a destra. Mai il testo in colonna.
 */
@Composable
internal fun V3Split(modifier: Modifier = Modifier, gap: Dp = 8.dp, text: @Composable () -> Unit, action: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout({ Box { text() }; Box { action() } }, modifier) { ms, c ->
        val w = c.maxWidth
        val free = c.copy(minWidth = 0, minHeight = 0)
        val a = ms[1].measure(free)
        val g = if (a.width > 0) gap.roundToPx() else 0
        val room = w - a.width - g
        val side = a.width == 0 || room >= w / 2 || room >= ms[0].maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity)
        if (side) {
            val t = ms[0].measure(free.copy(maxWidth = room.coerceAtLeast(0)))
            val h = maxOf(t.height, a.height)
            // Un testo solo sulla riga occupa tutta la larghezza: il contenuto a destra resta in fondo.
            layout(w, h) { t.place(0, (h - t.height) / 2); a.place(w - a.width, (h - a.height) / 2) }
        } else {
            val t = ms[0].measure(free)
            layout(w, t.height + g + a.height) { t.place(0, 0); a.place(w - a.width, t.height + g) }
        }
    }
}
