package it.pixelbox.cmwatch.rules

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Il mazzo di «Avvisi e suggerimenti» (app-suggerimenti-mazzo-03-12, Franz 03/12 14:34, «Posso applicare questo effetto allo scorrimento
 * dei suggerimenti?»): lo Swipe deck di designbookmark (docs/proposte/2026-11-26-animazioni-fedeli/originale/swipe-deck/deck.js con le
 * molle di shared/motion.js), fedele. La scheda in cima segue il dito e si inclina attorno al punto preso (in su da sopra, in giù da sotto);
 * quelle sotto salgono mentre la si trascina; lanciata oltre [THRESHOLD] o abbastanza veloce vola via e torna in fondo al mazzo, e la
 * successiva diventa la prima. Scelte della master: il gesto passa solo da una scheda all'altra, non decide niente (niente timbri «Save» e
 * «Skip»); le frecce e i tasti freccia lanciano la scheda; con [reduced] il passaggio è immediato.
 *
 * Le misure sono quelle dell'originale in px CSS: la web le usa così, l'app in dp. Le molle sono «rigidità smorzamento» con massa 1, passo
 * semi-implicito, 4 sottopassi a fotogramma, fotogramma al massimo di 1/30 s: come motion.js. Lo stesso in web/src/lib/swipeDeck.ts.
 */
class SwipeDeck(ids: List<String>, var reduced: Boolean = false) {
    class Spring(var x: Float, var k: Float, var c: Float) {
        var v = 0f
        var t = x
        fun step(dt: Float) {
            val a = -k * (x - t) - c * v
            v += a * dt
            x += v * dt
        }
        fun rest(): Boolean = abs(x - t) < 0.01f && abs(v) < 0.01f
        fun reset(to: Float) { x = to; t = to; v = 0f }
    }

    class Card(val id: String, depth: Float) {
        val x = Spring(0f, DRAG_K, DRAG_C)
        val y = Spring(0f, DRAG_K, DRAG_C)
        val d = Spring(depth, DEPTH_K, DEPTH_C)
        /** Presa dalla metà alta 1, dalla bassa -1: il verso in cui si inclina. */
        var grabSign = 1f
        var flying = false
        /** Lanciata da una freccia o da un tasto: una corsa lenta e breve che sparisce presto (Franz 03/12 21:51 e 04/12 12:46). */
        var soft = false
        /** Di quella corsa: i secondi passati, il verso e la larghezza dello spazio. */
        internal var softT = 0f
        internal var softDir = 1
        internal var softW = 0f
    }

    /** Come disegnare una scheda: spostamento, rotazione in gradi, scala, opacità, quanto scurirla (0-1, il nero sopra), ordine. */
    data class Look(val x: Float, val y: Float, val rotation: Float, val scale: Float, val alpha: Float, val dim: Float, val z: Int, val top: Boolean, val text: Float = 0f)

    private class Drag(val card: Card, val x0: Float, val y0: Float, var lx: Float, var ly: Float, var lt: Float) {
        var vx = 0f
        var vy = 0f
    }

    private class Timer(var left: Float, val card: Card)

    var order: List<Card> = ids.mapIndexed { i, id -> Card(id, i.toFloat()) }
        private set
    private var ids: List<String> = ids
    private var drag: Drag? = null
    private val timers = mutableListOf<Timer>()

    val top: Card? get() = order.firstOrNull()
    val dragging: Boolean get() = drag != null
    /** Un dito sulla scheda o una scheda in volo: i tasti fissi sotto il mazzo ignorano il tocco (Franz 03/12 20:11). */
    val moving: Boolean get() = drag != null || order.any { it.flying }

    /** La coda cambia (una scheda risposta esce, una nuova arriva): chi resta tiene le sue molle, le nuove entrano in fondo. */
    fun sync(next: List<String>) {
        if (next == ids) return
        val keep = order.filter { it.id in next }
        val have = keep.map { it.id }.toSet()
        val fresh = next.filter { it !in have }.mapIndexed { i, id -> Card(id, keep.size + i + 0.5f) }
        order = keep + fresh
        ids = next
        timers.removeAll { it.card.id !in next }
        if (drag?.card?.id?.let { it !in next } == true) drag = null
    }

    /** Il contatore accanto al titolo: la scheda in cima nella coda, «2/5». */
    fun counter(): Pair<Int, Int> = (ids.indexOf(top?.id).coerceAtLeast(0) + 1) to ids.size

    /** Il dito prende la scheda in cima nel punto [px], [py] (ms: [now]); [upperHalf] se l'ha presa nella metà alta. */
    fun down(px: Float, py: Float, upperHalf: Boolean, now: Float): Boolean {
        val c = top ?: return false
        if (c.flying) return false
        drag = Drag(c, px - c.x.x, py - c.y.x, px, py, now)
        c.grabSign = if (upperHalf) 1f else -1f
        tune(c.x, DRAG_K, DRAG_C); tune(c.y, DRAG_K, DRAG_C)
        return true
    }

    fun move(px: Float, py: Float, now: Float) {
        val g = drag ?: return
        val dt = max(1f, now - g.lt) / 1000f
        g.vx = g.vx * 0.5f + ((px - g.lx) / dt) * 0.5f
        g.vy = g.vy * 0.5f + ((py - g.ly) / dt) * 0.5f
        g.lx = px; g.ly = py; g.lt = now
        g.card.x.t = px - g.x0
        g.card.y.t = (py - g.y0) * 0.6f
        if (reduced) { g.card.x.reset(g.card.x.t); g.card.y.reset(g.card.y.t) }
    }

    /** Il dito lascia: oltre la soglia o lanciata veloce vola via, altrimenti torna al suo posto. [width]: quanto è largo lo spazio. */
    fun up(width: Float) {
        val g = drag ?: return
        drag = null
        val c = g.card
        val x = c.x.t
        val dir = when {
            abs(x) > THRESHOLD -> sign(x)
            abs(g.vx) > FLING_V && sign(g.vx) == sign(if (x != 0f) x else g.vx) -> sign(g.vx)
            else -> 0f
        }
        if (dir != 0f) { fling(dir.toInt(), width, g.vx, g.vy); return }
        if (reduced) { c.x.reset(0f); c.y.reset(0f); return }
        tune(c.x, RETURN_K, RETURN_C); tune(c.y, RETURN_K, RETURN_C)
        c.x.t = 0f; c.y.t = 0f
    }

    /**
     * Il gesto interrotto (ACTION_CANCEL, pointercancel: la pagina che parte a scorrere, il sistema che se lo prende): la scheda non vola
     * mai, torna al suo posto (Franz 03/12 21:09).
     */
    fun cancel() {
        val g = drag ?: return
        drag = null
        val c = g.card
        if (reduced) { c.x.reset(0f); c.y.reset(0f); return }
        tune(c.x, RETURN_K, RETURN_C); tune(c.y, RETURN_K, RETURN_C)
        c.x.t = 0f; c.y.t = 0f
    }

    /** Lancia la scheda in cima ([dir] -1 a sinistra, 1 a destra): va in fondo al mazzo e la successiva diventa la prima. */
    fun fling(dir: Int, width: Float, vx: Float = 0f, vy: Float = 0f, soft: Boolean = false) {
        val c = top ?: return
        if (c.flying) return
        // Le schede sotto erano salite col trascinamento: la salita resta nelle loro molle, così non ricadono di un livello per risalire.
        val p = (abs(c.x.x) / (THRESHOLD * 1.6f)).coerceIn(0f, 1f)
        order.forEach { o -> if (o !== c) o.d.x = max(0f, o.d.x - p) }
        order = order.drop(1) + c
        if (reduced) {
            c.x.reset(0f); c.y.reset(0f)
            order.forEachIndexed { i, o -> o.d.reset(i.toFloat()) }
            return
        }
        c.flying = true
        if (soft) {
            // Franz 04/12 12:46 (prova 1542): con le frecce «la scheda dovrebbe scomparire prima e il movimento dovrebbe essere molto più
            // lento». Una corsa a tempo di SOFT_S su una curva in uscita lenta: la scheda va di metà larghezza, rimpicciolisce appena ed è
            // trasparente a un terzo del percorso; le schede sotto salgono con una molla morbida e la successiva si schiarisce e mostra il
            // testo da un terzo alla fine ([look]). Il trascinamento resta com'è. Come SwipeDeck.fling(soft) in swipeDeck.ts.
            c.soft = true
            c.grabSign = 1f
            c.softT = 0f; c.softDir = dir; c.softW = width
            c.x.reset(0f); c.y.reset(0f)
            order.forEach { o -> tune(o.d, SOFT_DEPTH_K, SOFT_DEPTH_C) }
            timers += Timer(SOFT_S, c)
            return
        }
        // Smorzata abbastanza da continuare la corsa invece di tornare indietro.
        tune(c.x, 70f, 17f); tune(c.y, 70f, 17f)
        c.x.v = dir * max(abs(vx), 1500f)
        c.x.t = dir * max(width / 2f + 360f, abs(c.x.x) + 420f)
        c.y.t = c.y.x + (vy * 0.2f).coerceIn(-120f, 120f)
        timers += Timer(LAND_S, c)
    }

    /** Un fotogramma di [elapsed] secondi: i tempi, poi 4 sottopassi delle molle. */
    fun frame(elapsed: Float) {
        val dt = min(elapsed, 1f / 30f)
        timers.toList().forEach { t ->
            t.left -= dt
            if (t.left <= 0f) { timers.remove(t); land(t.card) }
        }
        order.forEach { c -> if (c.flying && c.soft) { c.softT += dt; c.x.reset(c.softDir * c.softW * SOFT_RUN * softEase(c)) } }
        val sub = dt / 4f
        repeat(4) {
            order.forEachIndexed { i, c -> c.d.t = i.toFloat() }
            order.forEach { c -> c.x.step(sub); c.y.step(sub); c.d.step(sub) }
        }
    }

    /** Fermo: nessun dito, nessuna scheda in volo, tutte le molle a riposo. Allora i fotogrammi si possono fermare. */
    fun settled(): Boolean = drag == null && timers.isEmpty() && order.withIndex().all { (i, c) -> c.x.rest() && c.y.rest() && c.d.rest() && abs(c.d.t - i) < 0.01f }

    fun look(c: Card): Look {
        val t = top
        val p = if (t != null && !t.flying) (abs(t.x.x) / (THRESHOLD * 1.6f)).coerceIn(0f, 1f) else 0f
        val isTop = c === t
        val depth = max(0f, c.d.x - if (isTop || c.flying) 0f else p)
        val dd = min(depth, 3f)
        // La successiva mentre si trascina la prima (Franz 03/12 21:49): si schiarisce e mostra il testo in proporzione, piena alla soglia;
        // se il dito torna indietro torna scura.
        val next = order.getOrNull(1) === c && drag != null && t != null
        val q = if (next) (abs(t!!.x.x) / THRESHOLD).coerceIn(0f, 1f) else 0f
        // La corsa delle frecce: la scheda che parte sparisce a un terzo del percorso e rimpicciolisce appena; la nuova prima si schiarisce
        // e mostra il testo da un terzo alla fine del tempo.
        if (c.flying && c.soft) {
            val e = softEase(c)
            return Look(x = c.x.x, y = c.y.x, rotation = c.x.x * SOFT_TILT * c.grabSign, scale = 1f - SOFT_SHRINK * e, alpha = (1f - 3f * e).coerceIn(0f, 1f), dim = 0f, z = 50, top = false, text = 1f)
        }
        val reveal = if (isTop) order.firstOrNull { it.flying && it.soft }?.let { f -> ((f.softT / SOFT_S - 1f / 3f) * 1.5f).coerceIn(0f, 1f) } else null
        if (reveal != null) {
            return Look(
                x = c.x.x, y = c.y.x + dd * 16f, rotation = 0f, scale = 1f - dd * 0.055f, alpha = (3.6f - depth).coerceIn(0f, 1f),
                dim = 0.22f * (1f - reveal), z = 40 - c.d.t.roundToInt(), top = true, text = reveal,
            )
        }
        return Look(
            x = c.x.x, y = c.y.x + dd * 16f, rotation = c.x.x * (if (c.soft) SOFT_TILT else 0.065f) * c.grabSign, scale = 1f - dd * 0.055f,
            alpha = (3.6f - depth).coerceIn(0f, 1f), dim = if (depth > 0.01f) dd * 0.22f * (1f - q) else 0f,
            z = if (c.flying) 50 else 40 - c.d.t.roundToInt(), top = isTop,
            // Il testo (Franz 03/12 21:03 e 21:49): pieno sulla scheda in cima e su quella in volo; su quella subito sotto compare mentre la
            // prima si trascina, col passo della sua salita; sulle altre niente.
            text = if (isTop || c.flying) 1f else q,
        )
    }

    private fun land(c: Card) {
        c.flying = false
        if (c.soft && order.none { it !== c && it.flying && it.soft }) order.forEach { o -> tune(o.d, DEPTH_K, DEPTH_C) }
        c.soft = false
        tune(c.x, DRAG_K, DRAG_C); tune(c.y, DRAG_K, DRAG_C)
        c.x.reset(0f); c.y.reset(0f)
        // Ricompare da più in fondo dell'ultima.
        c.d.x = order.size + 0.5f
    }

    /** Quanto della corsa delle frecce è fatto: la curva in uscita lenta 1 - (1 - t)², che arriva a un terzo del percorso in circa 150 ms. */
    private fun softEase(c: Card): Float { val p = (c.softT / SOFT_S).coerceIn(0f, 1f); val r = 1f - p; return 1f - r * r }

    // Con la riduzione del movimento motion.js smorza al critico; qui il passaggio è immediato (scelta della master), le molle restano.
    private fun tune(s: Spring, k: Float, c: Float) { s.k = k; s.c = c }

    companion object {
        /** --deck-drag: la scheda tenuta dal dito. */
        const val DRAG_K = 900f
        const val DRAG_C = 50f
        /** --deck-return: torna al suo posto se non lanciata abbastanza. */
        const val RETURN_K = 280f
        const val RETURN_C = 16f
        /** La profondità delle schede sotto (S(i, 260, 22) di deck.js). */
        const val DEPTH_K = 260f
        const val DEPTH_C = 22f
        /** --deck-threshold: px di trascinamento che lanciano la scheda. */
        const val THRESHOLD = 110f
        /** Un lancio più veloce di così (px/s) vola via anche sotto la soglia. */
        const val FLING_V = 700f
        /** --spring-soft: il lancio delle frecce e dei tasti, che parte da fermo. */
        const val SOFT_K = 260f
        const val SOFT_C = 24f
        /** L'inclinazione di quel lancio, gradi per px: un terzo di quella del dito. */
        const val SOFT_TILT = 0.02f
        /** Dopo quanto la scheda lanciata atterra in fondo al mazzo. */
        const val LAND_S = 0.42f
        /** La corsa delle frecce (Franz 04/12 12:46): quanto dura, di quanta larghezza si sposta, quanto rimpicciolisce. */
        const val SOFT_S = 0.8f
        const val SOFT_RUN = 0.5f
        const val SOFT_SHRINK = 0.06f
        /** Le schede sotto in quella corsa: una molla morbida, smorzata al critico, ferma in circa 800 ms. */
        const val SOFT_DEPTH_K = 40f
        const val SOFT_DEPTH_C = 12.65f
    }
}
