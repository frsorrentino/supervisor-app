package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import it.pixelbox.cmwatch.rules.LavoriAree
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * app-lavori-aspetto-27-12 (Franz 27/12 21:13, «Griglia»): le misure e il movimento della vista «Lavori» ([LavoriAreeView]). Una casella per
 * area; toccata si apre a tutta larghezza, la copertina cresce e le fermate scendono dalla linea nell'elenco. Sul web lo fanno le View
 * Transitions (LavoriAree.svelte); qui una disposizione sola, che sta fra quella di prima e quella di dopo.
 */

/**
 * Il passaggio fra l'area aperta prima ([from]) e quella di adesso: un orologio solo, in millisecondi, da cui ogni parte prende la sua curva.
 * Si legge nella misura e nel disegno, mai in composizione. Un tocco lo porta alla fine ([skip]).
 */
@Stable
internal class Passaggio(private val scope: CoroutineScope) {
    var from by mutableStateOf<String?>(null)
        private set
    var ms by mutableFloatStateOf(END)
        private set
    val moving: Boolean by derivedStateOf { ms < END }
    private var job: Job? = null

    /** [was] = l'area aperta fino a ora; [still] = moto ridotto, subito alla fine. */
    fun start(was: String?, still: Boolean) {
        job?.cancel()
        from = was
        ms = if (still) END else 0f
        if (still) return
        job = scope.launch {
            // La durata delle animazioni scelta nel sistema, come per le altre.
            val k = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
            if (k <= 0f) { ms = END; return@launch }
            val t0 = withFrameNanos { it }
            while (ms < END) ms = minOf(END, (withFrameNanos { it } - t0) / 1_000_000f / k)
        }
    }
    /** Fermo a [at] millisecondi, con l'area di prima chiusa: solo per le immagini di prova. */
    internal fun hold(at: Float) { ms = at }
    fun skip(): Boolean {
        if (ms >= END) return false
        job?.cancel()
        ms = END
        return true
    }

    /** Quanto è aperta [area] se quella aperta adesso è [now]: da 0 chiusa a 1 aperta; [i] = la fermata, che parte un po' dopo. */
    fun open(area: String, now: String?, i: Int = 0): Float = when (area) {
        now -> ease(ms, i)
        from -> 1f - ease(ms, i)
        else -> 0f
    }

    companion object {
        const val MS = 460f
        private const val STEP = 16f
        private const val LATE = 12
        /** Quando arriva anche l'ultima fermata. */
        const val END = MS + STEP * LATE
        private val curve = CubicBezierEasing(0.3f, 0.9f, 0.25f, 1f)
        fun ease(ms: Float, i: Int = 0): Float = curve.transform(((ms - STEP * minOf(i, LATE)) / MS).coerceIn(0f, 1f))
    }
}

/** Un tocco durante il movimento lo porta alla fine, e non fa altro. */
internal fun Modifier.skipOnTouch(m: Passaggio): Modifier = pointerInput(m) {
    awaitPointerEventScope {
        while (true) {
            var e = awaitPointerEvent(PointerEventPass.Initial)
            if (e.type != PointerEventType.Press || !m.skip()) continue
            e.changes.forEach { it.consume() }
            while (e.changes.any { it.pressed }) { e = awaitPointerEvent(PointerEventPass.Initial); e.changes.forEach { it.consume() } }
        }
    }
}

/** Lo scorrimento della tendina, per chi dentro deve portare in vista una sua parte. */
internal class ShadeScroll(val state: ScrollState) { var view: LayoutCoordinates? = null }
internal val LocalShadeScroll = staticCompositionLocalOf<ShadeScroll?> { null }

/** Il grigio della linea dove i lavori sono ancora in coda. */
internal fun railGrey(bg: Color): Color = lerp(bg, V3.Tx3, 0.4f)

/** Una fermata: verde fatto, rosso non riuscito, ambra aspetta te, anello blu in corso, con la spunta in verifica, grigio fermo, vuota in coda. [ring] = il diametro dell'anello. */
internal fun DrawScope.drawStop(k: Char, at: Offset, ring: Float, bg: Color, alpha: Float = 1f) {
    val u = density
    when (k) {
        'c', 'h', 'v' -> {
            val ink = if (k == 'h') V3.Tx3 else V3.Busy
            drawCircle(bg, ring / 2 * u, at, alpha)
            drawCircle(ink, (ring / 2 - 1.2f) * u, at, alpha, Stroke(2.4f * u))
            if (k != 'v') drawCircle(ink, 2.6f * u, at, alpha)
            else {
                val s = ring / 15 * u
                val tick = Path().apply { moveTo(at.x + 2.5f * s, at.y - 2.7f * s); lineTo(at.x - s, at.y + 1.2f * s); lineTo(at.x - 2.8f * s, at.y - 0.4f * s) }
                drawPath(tick, ink, alpha, Stroke(1.9f * s))
            }
        }
        'p' -> {
            drawCircle(bg, 4.25f * u, at, alpha)
            drawCircle(V3.Tx3, (4.25f - 0.875f) * u, at, alpha, Stroke(1.75f * u))
        }
        else -> drawCircle(if (k == 'x') V3.Red else if (k == 'm') V3.Wait else V3.Good, 4.25f * u, at, alpha)
    }
}

/** Il centro di ogni segno della linea dal suo bordo sinistro, in dp. */
internal fun stopXs(line: String, step: Float): List<Float> = LavoriAree.steps(line).map { 5f + it * step }
internal fun lineWidth(line: String, step: Float): Float = (stopXs(line, step).lastOrNull() ?: 5f) + 6f
internal val LineHeight = 16.dp

/**
 * La linea di fermate di un'area, una per lavoro: verde fino all'ultima che non è in coda. Decorativa: chi ascolta sente i conteggi. [hidden] = le
 * fermate che in questo momento disegna la griglia, perché stanno scendendo nell'elenco. Gemella di Fermate.svelte.
 */
@Composable
internal fun StopsLine(line: String, step: Float = 12f, bg: Color = V3.Bg, modifier: Modifier = Modifier, hidden: (Int) -> Boolean = { false }) {
    val grey = railGrey(bg)
    Canvas(modifier.size(lineWidth(line, step).dp, LineHeight)) {
        val x = stopXs(line, step).map { it * density }
        val y = size.height / 2
        val first = x.firstOrNull() ?: return@Canvas
        val live = x.filterIndexed { i, _ -> line[i] != 'p' && line[i] != '-' }.lastOrNull() ?: first
        if (x.last() > live) drawLine(grey, Offset(live, y), Offset(x.last(), y), 2 * density)
        if (live > first) drawLine(V3.Good, Offset(first, y), Offset(live, y), 2.5f * density, StrokeCap.Round)
        x.forEachIndexed { i, cx -> if (line[i] != '-' && !hidden(i)) drawStop(line[i], Offset(cx, y), 15f, bg) }
    }
}

/** Dove sta ogni fermata di un elenco, dal suo bordo alto: lo scrive la misura, lo legge il disegno nello stesso fotogramma. */
internal class Tops(var ids: List<String> = emptyList(), var y: FloatArray = FloatArray(0), var end: FloatArray = FloatArray(0))

/**
 * L'elenco verticale: una fermata per riga, sul centro della prima riga di testo, e la linea che le unisce, verde se la prossima non è in coda.
 * [kinds] = le fermate, una per figlio. [moving] = le fermate le sta disegnando la griglia.
 */
@Composable
internal fun StopsList(kinds: String, tops: Tops, top: Dp, moving: () -> Boolean, content: @Composable () -> Unit) {
    val bg = V3.Bg
    val grey = railGrey(bg)
    Layout(
        content,
        Modifier.drawBehind {
            val x = STOP_X * density
            for (i in 0 until minOf(kinds.length, tops.y.size) - 1) {
                val live = kinds[i + 1] != 'p'
                drawLine(if (live) V3.Good else grey, Offset(x, tops.y[i]), Offset(x, tops.y[i + 1]), (if (live) 2.5f else 2f) * density)
            }
            if (!moving()) for (i in 0 until minOf(kinds.length, tops.y.size)) drawStop(kinds[i], Offset(x, tops.y[i]), 17f, bg)
        },
    ) { rows, c ->
        val l = rows.map { it.measure(c.copy(minHeight = 0)) }
        val y = IntArray(l.size)
        var at = top.roundToPx()
        l.forEachIndexed { i, p -> y[i] = at; at += p.height }
        val mid = 10.5.sp.toPx()
        tops.y = FloatArray(l.size) { y[it] + mid }
        tops.end = FloatArray(l.size) { (y[it] + l[it].height).toFloat() }
        layout(c.maxWidth, at + 4.dp.roundToPx()) { l.forEachIndexed { i, p -> p.placeRelative(0, y[i]) } }
    }
}
/** La colonna delle fermate nell'elenco, in dp; il testo comincia a 32. */
internal const val STOP_X = 10f

/** Un'area nella griglia: [cover] false = senza immagini, una riga a tutta larghezza. */
internal class AreaShape(val name: String, val cover: Boolean, val line: String, val list: String, val words: Boolean) {
    /** Da quale segno della linea parte ogni fermata dell'elenco; una sola per segno, l'ultima: le altre si scoprono con l'elenco. */
    val from: List<Int> = if (list.isEmpty()) emptyList() else LavoriAree.marks(line, list)
    val own: List<Boolean> = from.mapIndexed { i, m -> line.getOrNull(m).let { it != null && it != '-' } && from.lastIndexOf(m) == i }
    val leaving: Set<Int> = from.filterIndexed { i, _ -> own[i] }.toSet()
}

/** Dove stanno le parti di un'area; [list] e [bottom] contano solo da aperta. */
internal class Spot(val cover: Rect, val head: Rect, val list: Offset, val bottom: Float)
internal class Plan(val spots: Map<String, Spot>, val over: Float, val tail: Float, val height: Float)

/** Le due disposizioni fra cui si muove la griglia, e dove sta nella pagina: servono al disegno e a portare in vista un'area. */
@Stable
internal class GridPlace {
    var from by mutableStateOf<Plan?>(null, neverEqualPolicy())
    var to by mutableStateOf<Plan?>(null, neverEqualPolicy())
    var at: LayoutCoordinates? = null
    val tops = HashMap<String, Tops>()
    fun topsOf(a: String): Tops = tops.getOrPut(a) { Tops() }
}

/** Le misure decise in composizione, in pixel: quante colonne, quanto è larga una casella, se c'è posto per copertina ed elenco affiancati. */
internal class GridSize(val width: Int, val cols: Int, val cell: Int, val wide: Boolean, val left: Int)

/** Le altezze della testata di un'area (nome, linea, parole), che dipendono dal testo: le calcola chi conosce i caratteri. */
internal interface HeadSize {
    fun closed(a: AreaShape): Int
    fun open(a: AreaShape): Int
    /** Dal bordo alto della testata chiusa al centro della linea. */
    fun line(a: AreaShape): Float
}

/**
 * La griglia: caselle con copertina, poi le aree senza immagini in riga, poi le finite ([over]) con sotto l'elenco di quella aperta. Ogni figlio
 * ha il suo `layoutId` («cover:», «head:», «list:» e il nome). A ogni fotogramma del passaggio si rimisura solo ciò che cambia grandezza.
 */
@Composable
internal fun AreasGrid(
    grid: List<AreaShape>, rows: List<AreaShape>, size: GridSize, heads: HeadSize, open: String?, m: Passaggio, place: GridPlace, modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val bg = V3.Bg
    val all = grid + rows
    val divider = V3.Line
    Layout(
        content,
        modifier.drawWithContent {
            val to = place.to ?: return@drawWithContent
            val from = place.from.takeIf { m.moving } ?: to
            val e = Passaggio.ease(m.ms)
            // I filetti: sopra ogni riga senza immagini; sul largo, anche intorno all'area aperta.
            fun rule(y: Float, alpha: Float = 1f) = drawLine(divider, Offset(0f, y), Offset(this.size.width, y), 1.dp.toPx(), alpha = alpha)
            for (a in rows) rule(lerp(from.spots[a.name]?.head?.top ?: 0f, to.spots[a.name]?.head?.top ?: 0f, e))
            if (size.wide) for (a in grid) {
                val f = m.open(a.name, open)
                if (f <= 0f) continue
                val p = from.spots[a.name] ?: continue; val q = to.spots[a.name] ?: continue
                rule(lerp(p.cover.top, q.cover.top, e) - 14.dp.toPx() * f, f)
                // Sotto solo se nella griglia c'è ancora una fila: dopo l'ultima il filetto lo mette già chi viene.
                if (grid.any { x -> (to.spots[x.name]?.cover?.top ?: 0f) > q.bottom }) rule(lerp(p.bottom, q.bottom, e), f)
            }
            drawContent()
            if (!m.moving) return@drawWithContent
            // Le fermate in viaggio: dalla linea della casella chiusa al loro posto nell'elenco, o al contrario.
            for (a in all) if (a.name == open || a.name == m.from) {
                val opens = a.name == open
                val shut = (if (opens) from else to).spots[a.name] ?: continue
                val wide = (if (opens) to else from).spots[a.name] ?: continue
                val tops = place.topsOf(a.name).y
                val xs = stopXs(a.line, if (a.cover) CELL_STEP else ROW_STEP)
                val y = shut.head.top + heads.line(a)
                a.list.forEachIndexed { i, k ->
                    if (i >= tops.size) return@forEachIndexed
                    val f = m.open(a.name, open, i)
                    val p = Offset(shut.head.left + xs[a.from[i]] * density, y)
                    val q = Offset(wide.list.x + STOP_X * density, wide.list.y + tops[i])
                    drawStop(k, lerp(p, q, f), lerp(15f, 17f, f), bg, if (a.own[i]) 1f else f)
                }
            }
        },
    ) { boxes, _ ->
        val by = boxes.associateBy { it.layoutId as String }
        val moving = m.moving
        val was = m.from
        fun shows(a: String) = a == open || (moving && a == was)
        val gap = 12.dp.roundToPx().toFloat()
        val w = size.width.toFloat()
        val side = 20.dp.roundToPx()
        val pad = 14.dp.roundToPx().toFloat()
        // Gli elenchi hanno sempre la loro larghezza finale: durante il passaggio si scoprono, non si rimpaginano.
        val lists = HashMap<String, Placeable>()
        for (a in by.keys) if (a.startsWith("list:")) {
            val n = a.removePrefix("list:")
            val lw = if (size.wide && grid.any { it.name == n }) size.width - size.left - side else size.width
            lists[n] = by.getValue(a).measure(Constraints.fixedWidth(lw))
        }
        val over = by["over"]?.measure(Constraints.fixedWidth(size.width))

        fun plan(on: String?): Plan {
            val spots = HashMap<String, Spot>()
            var y = 0f; var c = 0; var tall = 0f
            fun nextRow() { if (c > 0) { y += tall + gap; c = 0; tall = 0f } }
            for (i in LavoriAree.order(grid.size, grid.indexOfFirst { it.name == on }.takeIf { it >= 0 }, size.cols)) {
                val a = grid[i]
                val h = lists[a.name]?.height?.toFloat() ?: 0f
                if (a.name == on && size.wide) {
                    nextRow()
                    val l = size.left.toFloat()
                    val cover = Rect(0f, y + pad, l, y + pad + l * 160 / 384)
                    val head = Rect(0f, cover.bottom, l, cover.bottom + heads.open(a))
                    spots[a.name] = Spot(cover, head, Offset(l + side, y + pad), maxOf(head.bottom, y + pad + h) + pad)
                    y = spots.getValue(a.name).bottom + gap
                } else if (a.name == on) {
                    nextRow()
                    val cover = Rect(0f, y, w, y + w * 160 / 384)
                    val head = Rect(0f, cover.bottom, w, cover.bottom + heads.open(a))
                    spots[a.name] = Spot(cover, head, Offset(0f, head.bottom), head.bottom + h)
                    y = head.bottom + h + gap
                } else {
                    if (c == size.cols) nextRow()
                    val x = c * (size.cell + gap)
                    val cover = Rect(x, y, x + size.cell, y + size.cell * 88f / 186)
                    val head = Rect(x, cover.bottom, x + size.cell, cover.bottom + heads.closed(a))
                    spots[a.name] = Spot(cover, head, Offset(x, head.bottom), head.bottom)
                    tall = maxOf(tall, head.bottom - y)
                    c++
                }
            }
            nextRow()
            for (a in rows) {
                val head = Rect(0f, y, w, y + if (a.name == on) heads.open(a) else heads.closed(a))
                val end = head.bottom + if (a.name == on) lists[a.name]?.height ?: 0 else 0
                spots[a.name] = Spot(Rect(head.topLeft, head.topLeft), head, Offset(0f, head.bottom), end)
                y = end
            }
            val chips = y
            y += over?.height ?: 0
            val tail = y
            if (on != null && all.none { it.name == on }) y += lists[on]?.height ?: 0
            return Plan(spots, chips, tail, y)
        }
        val to = plan(open)
        val from = if (moving) plan(was) else to
        val e = Passaggio.ease(m.ms)
        fun at(p: Rect, q: Rect) = if (!moving) q else lerp(p, q, e)
        val laid = all.map { a ->
            val p = from.spots.getValue(a.name); val q = to.spots.getValue(a.name)
            val cr = at(p.cover, q.cover); val hr = at(p.head, q.head)
            fun fixed(r: Rect) = Constraints.fixed(r.width.roundToInt().coerceAtLeast(0), r.height.roundToInt().coerceAtLeast(0))
            Laid(a, cr, hr, by["cover:${a.name}"]?.measure(fixed(cr)), by.getValue("head:${a.name}").measure(fixed(hr)), lerp(p.bottom, q.bottom, e))
        }
        place.from = from; place.to = to
        layout(size.width, lerp(from.height, to.height, e).roundToInt()) {
            for (x in laid) {
                val on = shows(x.a.name)
                val z = if (on && moving) 1f else 0f
                x.cover?.place(x.at.left.roundToInt(), x.at.top.roundToInt(), z)
                x.head.place(x.headAt.left.roundToInt(), x.headAt.top.roundToInt(), z)
                val l = lists[x.a.name]?.takeIf { on } ?: continue
                val f = m.open(x.a.name, open)
                val spot = (if (x.a.name == open) to else from).spots.getValue(x.a.name)
                val beside = spot.list.x > 0f
                val y = if (beside) lerp(x.at.top, spot.list.y, f) else x.headAt.bottom
                reveal(l, spot.list.x.roundToInt(), y.roundToInt(), x.bottom - y, f, moving)
            }
            over?.place(0, lerp(from.over, to.over, e).roundToInt())
            for (n in listOf(open, was).distinct()) if (n != null && shows(n) && all.none { it.name == n }) lists[n]?.let { l ->
                val f = m.open(n, open)
                reveal(l, 0, lerp(from.tail, to.tail, e).roundToInt(), l.height * f, f, moving)
            }
        }
    }
}

private class Laid(val a: AreaShape, val at: Rect, val headAt: Rect, val cover: Placeable?, val head: Placeable, val bottom: Float)

/** L'elenco che si scopre: si vede solo la parte che è già dentro la sua area. */
private fun Placeable.PlacementScope.reveal(l: Placeable, x: Int, y: Int, seen: Float, f: Float, moving: Boolean) {
    if (!moving) { l.place(x, y); return }
    l.placeWithLayer(x, y, 1f) {
        alpha = ((f - 0.15f) / 0.6f).coerceIn(0f, 1f)
        clip = true
        shape = TopSlice(seen)
    }
}
private class TopSlice(private val h: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density) =
        androidx.compose.ui.graphics.Outline.Rectangle(Rect(0f, 0f, size.width, h.coerceIn(0f, size.height)))
}

internal const val CELL_STEP = 12f
internal const val ROW_STEP = 13f
