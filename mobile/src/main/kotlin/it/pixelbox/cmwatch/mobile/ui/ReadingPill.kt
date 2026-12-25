package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.ReadingBar

/**
 * Il mini-controller in sovraimpressione (Franz, 04/10 00:18): uno solo sopra tutte le schermate, che resta fermo mentre
 * le pagine cambiano sotto. `bar` lo mette `MainActivity` (null quando la voce tace); i posti sopra il campo (`ReadingSlot`)
 * dicono dove posarlo, senza posto sta in fondo.
 */
class ReadingOverlay {
    var bar by mutableStateOf<(@Composable () -> Unit)?>(null)
    /**
     * Lo slider della velocità aperto nella barra (Franz, 07/10, approvata alle 22:06). Sta qui perché lo apre anche la
     * pillola «1,5×» accanto al ▶ di un messaggio: c'è una barra sola, e un comando solo per la velocità.
     */
    var rateOpen by mutableStateOf(false)
    /** L'ultimo tocco sullo slider: senza tocchi per 3 s si richiude in pillola. */
    var rateTouched by mutableLongStateOf(0L)
    /** La sessione da cui legge: sul tablet, con più campi in vista, il controller va sopra il suo. */
    var source by mutableStateOf<String?>(null)
    internal var heightPx by mutableIntStateOf(0)
    internal val slots = mutableStateMapOf<Any, ReadingPlace>()
}

/**
 * Un posto del controller: la sessione, il rettangolo nella finestra, quanto rientra dai lati della sua pagina (px) e il raggio degli angoli
 * del controller lì (null = il suo).
 */
internal data class ReadingPlace(val name: String?, val rect: Rect, val inset: Float = 0f, val corner: Dp? = null)

val LocalReadingOverlay = staticCompositionLocalOf<ReadingOverlay?> { null }

/** app-player-sopra-campo-30-11: il raggio degli angoli del controller nel posto dove sta; null = il suo, 28 dp. Lo dà l'host. */
internal val LocalReadingCorner = androidx.compose.runtime.compositionLocalOf<Dp?> { null }

/** Lo spazio sopra il campo della sessione `name` (`SessionSheet`) dove il mini-controller si posa; lo disegna l'host. */
@Composable
fun ReadingSlot(
    name: String?, modifier: Modifier = Modifier,
    /**
     * Sovrapposto (Franz, 08/10 20:31): nessuno spazio nella pagina, il controller si posa 6 dp sopra questo segno e copre
     * la fine della conversazione, che tiene i suoi colori; la lista lascia in fondo `readingRoom()`.
     */
    overlay: Boolean = false,
    /**
     * app-player-sopra-campo-30-11: quanto il posto rientra dai lati della sua pagina, come nel piede del foglio della master
     * ([it.pixelbox.cmwatch.rules.MasterSheet.INSET_DP]). L'host misura la pagina, non il posto: un posto largo quasi quanto lo schermo e
     * spostato di 8 dp sembrava una pagina a metà scorrimento, e il controller restava fermo dov'era, in fondo allo schermo sopra il campo.
     */
    inset: Dp = 0.dp,
    /** Il raggio degli angoli del controller in questo posto; null = il suo. */
    corner: Dp? = null,
) {
    val o = LocalReadingOverlay.current ?: return
    if (o.bar == null) return
    val key = remember { Any() }
    DisposableEffect(key) { onDispose { o.slots.remove(key) } }
    val side = with(LocalDensity.current) { inset.toPx() }
    if (overlay) {
        val gap = with(LocalDensity.current) { 6.dp.toPx() }
        Spacer(modifier.fillMaxWidth().height(0.dp).onGloballyPositioned { c ->
            val p = c.positionInWindow()
            val r = ReadingPlace(name, Rect(androidx.compose.ui.geometry.Offset(p.x, p.y - gap), androidx.compose.ui.geometry.Size(c.size.width.toFloat(), 0f)), side, corner)
            if (o.slots[key] != r) o.slots[key] = r
        })
        return
    }
    val h = with(LocalDensity.current) { if (o.heightPx > 0) o.heightPx.toDp() else 60.dp }
    // I bordi veri del posto, non quelli tagliati dallo schermo (Franz, 04/10 22:15): durante lo swipe la pagina che esce,
    // tagliata, sembrava una colonna stretta, e il controller si restringeva con lei per poi riapparire nella pagina dopo.
    Spacer(modifier.fillMaxWidth().height(h).onGloballyPositioned { c ->
        val r = ReadingPlace(name, Rect(c.positionInWindow(), c.size.toSize()), side, corner)
        if (o.slots[key] != r) o.slots[key] = r
    })
}

/** Lo spazio in fondo a una conversazione quando il controller le sta sopra: la sua altezza e il margine dal campo. */
@Composable
fun readingRoom(): androidx.compose.ui.unit.Dp {
    val o = LocalReadingOverlay.current ?: return 0.dp
    if (o.bar == null) return 0.dp
    return with(LocalDensity.current) { (if (o.heightPx > 0) o.heightPx.toDp() else 60.dp) + 6.dp }
}

/**
 * Il controller sopra tutto. Fra più posti vale uno in vista per almeno metà della sua larghezza: quello della sessione che
 * legge, se c'è (le colonne del tablet), se no il più in vista e poi il più a sinistra (le pagine vicine dello scorrimento).
 * Il salto fra un posto e l'altro, o verso il fondo, scivola invece di riapparire. Con la tastiera aperta resta, sopra di lei
 * (Franz, 10/10 16:25: «quando si apre la tastiera il controller della live sparisce»): il posto sopra il campo sale con il
 * campo, e senza posto il fondo è il bordo della tastiera.
 */
@Composable
fun ReadingOverlayHost(o: ReadingOverlay, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val bottomPx = maxOf(WindowInsets.navigationBars.getBottom(density), WindowInsets.ime.getBottom(density)) + with(density) { 12.dp.roundToPx() }
    var root by remember { mutableStateOf(Rect.Zero) }
    var last by remember { mutableStateOf(o.bar) }
    o.bar?.let { last = it }
    Box(modifier.fillMaxSize().onGloballyPositioned { root = it.boundsInWindow() }) {
        val seen = { r: Rect -> if (r.width <= 0f) 0f else ((minOf(r.right, root.right) - maxOf(r.left, root.left)) / r.width).coerceAtLeast(0f) }
        val visible = o.slots.values.filter { p -> seen(p.rect) >= 0.5f }
        val chosen = visible.firstOrNull { p -> p.name != null && p.name == o.source }
            ?: visible.sortedWith(compareByDescending<ReadingPlace> { seen(it.rect) }.thenBy { it.rect.left }).firstOrNull()
        val slot = chosen?.rect
        // app-player-sopra-campo-30-11: la pagina del posto è il posto allargato del suo rientro. È lei che scorre o sta ferma, ed è lei larga
        // quanto lo schermo (una pagina del telefono) o meno (una colonna): il piede del foglio della master rientra di 8 dp per lato.
        val page = chosen?.let { p -> Rect(p.rect.left - p.inset, p.rect.top, p.rect.right + p.inset, p.rect.bottom) }
        val lift = slot?.let { (root.bottom - it.bottom).roundToInt() } ?: bottomPx
        // Fermo durante lo swipe (Franz, 04/10 22:15): finché la pagina scelta scorre, il controller resta all'altezza
        // dell'ultima pagina ferma; a pagina posata scivola alla sua altezza, se è diversa.
        val moving = page != null && root.width > 0f && page.width >= root.width * 0.9f && abs(page.left - root.left) > 1f
        var steady by remember { mutableIntStateOf(lift) }
        LaunchedEffect(moving, lift) { if (!moving) steady = lift }
        val shown by animateIntAsState(if (moving) steady else lift, tween(220, easing = FastOutSlowInEasing), label = "readingLift")
        val column = slot?.takeIf { root.width > 0f && page != null && page.width < root.width * 0.9f }
        // In una pagina larga quanto lo schermo il controller rientra quanto il suo posto e gli sta allineato (nel foglio della master al
        // campo). Da un posto all'altro scivola come l'altezza, e come lei resta fermo durante lo swipe; quando compare è subito al suo posto;
        // mentre esce resta com'è.
        val insetGoal = chosen?.let { p -> if (column == null) p.inset else 0f }
        val inset = remember { androidx.compose.animation.core.Animatable(0f) }
        val placedBefore = remember { booleanArrayOf(false) }
        LaunchedEffect(insetGoal, moving) {
            if (insetGoal == null) { placedBefore[0] = false; return@LaunchedEffect }
            if (moving) return@LaunchedEffect
            if (placedBefore[0]) inset.animateTo(insetGoal, tween(220, easing = FastOutSlowInEasing)) else inset.snapTo(insetGoal)
            placedBefore[0] = true
        }
        // Gli angoli del posto (concentrici al foglio della master), anche loro fermi mentre il controller esce.
        var corner by remember { mutableStateOf<Dp?>(null) }
        if (o.bar != null && chosen != null) corner = chosen.corner
        AnimatedVisibility(
            o.bar != null, Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            // Largo quanto il suo posto quando il posto è una colonna (la conversazione del tablet, le colonne). Un posto largo
            // quanto lo schermo è una pagina del telefono: lì il controller resta fermo a tutta larghezza e non segue la pagina
            // che scorre (Franz, 04/10 15:09: seguendo la x del posto «si ricompone a ogni swipe»). Senza posto, in fondo al
            // centro e mai più largo di 640 dp.
            Box(Modifier.fillMaxWidth()) {
                val place = column?.let { s -> Modifier.align(Alignment.BottomStart).offset { IntOffset((s.left - root.left).roundToInt(), -shown) }.width(with(density) { s.width.toDp() }) }
                    ?: Modifier.align(Alignment.BottomCenter).offset { IntOffset(0, -shown) }.widthIn(max = if (slot != null) Dp.Infinity else 640.dp)
                androidx.compose.runtime.CompositionLocalProvider(LocalReadingCorner provides corner) {
                    Box(place.padding(horizontal = 12.dp + with(density) { inset.value.toDp() }).onSizeChanged { o.heightPx = it.height }) { last?.invoke() }
                }
            }
        }
    }
}

/**
 * Il mini-controller della lettura (Franz, 03/10 23:00): su ogni schermata finché la voce legge. Le barrette che si
 * muovono, da dove arriva il testo e la sua prima riga (il tocco riporta lì), la velocità, la voce e ■ per fermare.
 * Velocità e voce arrivano come parametri: il controller si disegna nell'overlay, fuori dai `CompositionLocal` della
 * lettura (Franz, 04/10 20:28: lì il tasto della velocità leggeva sempre 1× e il tocco non faceva niente).
 */
@Composable
fun ReadingPill(
    source: String?, text: String, onOpen: (() -> Unit)?, onStop: () -> Unit,
    rate: Float, onRate: (Float) -> Unit,
    /** La velocità mentre si trascina: vale dalla frase dopo, senza ripetere (Franz, 08/10 20:51). */
    onRateLive: (Float) -> Unit = onRate,
    /** La voce di adesso (null = la predefinita) e il tocco che passa alla dopo; null senza voci italiane da scegliere. */
    voice: String?, onVoice: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** In pausa: ⏸ diventa ▶ pieno, le barrette si fermano, sopra il testo «in pausa» (Franz, 07/10 22:06). */
    paused: Boolean = false, onPause: () -> Unit = {}, onResume: () -> Unit = {},
    /** Voce 8 del terzo giro (scrubber della lettura): quanti paragrafi, quello che legge, e il salto a un altro. */
    blocks: Int = 0, block: Int? = null, onSeek: ((Int) -> Unit)? = null,
) {
    val overlay = LocalReadingOverlay.current
    val density = LocalDensity.current
    var localOpen by remember { mutableStateOf(false) }
    val open = overlay?.rateOpen ?: localOpen
    fun setOpen(v: Boolean) { if (overlay != null) { overlay.rateOpen = v; overlay.rateTouched = System.currentTimeMillis() } else localOpen = v }
    var touched by remember { mutableLongStateOf(0L) }
    val lastTouch = overlay?.rateTouched ?: touched
    // Senza tocchi per 3 s lo slider torna pillola.
    LaunchedEffect(open, lastTouch) { if (open) { kotlinx.coroutines.delay(3_000); setOpen(false) } }
    // Uno stato solo per tutta la vita della pillola, rimesso alla velocità di adesso a ogni apertura: il gesto qui sotto nasce
    // una volta e scrive su questo stato; con `remember(open)` l'apertura ne creava uno nuovo, il dito scriveva sul vecchio e
    // lo slider non si muoveva (Franz, 09/10 09:09).
    var draft by remember { mutableFloatStateOf(rate) }
    LaunchedEffect(open) { if (open) draft = rate }
    // Il gesto legge sempre se lo slider è aperto adesso: con il valore vecchio un tocco sullo slider aperto, dove prima c'era
    // la pillola, lo prendeva la barra e la scelta andava persa.
    val openNow by androidx.compose.runtime.rememberUpdatedState(open)
    // Il dito trascina dalla pressione lunga: il fumetto col valore sta sopra il pallino (variante A, Franz 09/10 09:31).
    var pressDrag by remember { mutableStateOf(false) }
    // app-velocita-sotto-dito-28-11, prova 1472 KO (Franz 28/11 20:09, «come nell'esempio»): il trascinamento dalla pressione lunga, con la
    // velocità di partenza e la x del dito (px della finestra) quando lo slider compare e adesso. Il pallino nasce sotto il dito e lo segue 1:1.
    var rateDrag by remember { mutableStateOf<RateDrag?>(null) }
    // L'altezza della riga chiusa: aperta la velocità resta quella, e con lei la pillola e il punto dove il dito ha premuto.
    var rowPx by remember { mutableIntStateOf(0) }
    // L'altezza della barra dei paragrafi: con la velocità aperta resta il suo posto, vuoto.
    var scrubPx by remember { mutableIntStateOf(0) }
    // Mentre si trascina la voce prende la velocità nuova dalla frase dopo (Franz, 08/10 20:51: «in tempo reale»): il motore
    // non la cambia a metà frase, e ripartire dalla frase detta la ripeteva.
    LaunchedEffect(draft, open) {
        if (!open) return@LaunchedEffect
        val v = it.pixelbox.cmwatch.rules.SpeechRate.snap(draft)
        if (v != rate) onRateLive(v)
    }
    // Pressione lunga sulla pillola e, senza staccare il dito, lo spostamento sceglie la velocità (Franz, 08/10 20:51: prima
    // bisognava alzare il dito e premere di nuovo). Il tocco breve passa alla velocità dopo. Posizioni in coordinate della barra.
    var barWin by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var pillWin by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    // Il posto dello slider nella riga, prima dello spostamento di lato: da qui la sua corsa e dove nasce il pallino.
    var slotWin by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    // Il gesto nasce una volta (chiave fissa): mentre trascini la velocità cambia dal vivo, e con `rate` come chiave il gesto
    // ripartiva a metà trascinamento e il dito non muoveva più niente. Velocità e callback le legge aggiornate.
    val rateNow by androidx.compose.runtime.rememberUpdatedState(rate)
    val liveNow by androidx.compose.runtime.rememberUpdatedState(onRateLive)
    val tapNow by androidx.compose.runtime.rememberUpdatedState(onRate)
    val gesture = Modifier.onGloballyPositioned { barWin = it.boundsInWindow() }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
            val pill = pillWin.translate(-barWin.left, -barWin.top)
            if (openNow || pillWin == androidx.compose.ui.geometry.Rect.Zero || !pill.contains(down.position)) return@awaitEachGesture
            down.consume()
            // Dove sta il dito mentre tiene: quando lo slider compare lo spostamento si conta da lì.
            var lastX = down.position.x
            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    e.changes.forEach { it.consume() }
                    e.changes.firstOrNull { it.id == down.id }?.let { lastX = it.position.x }
                    if (e.changes.none { it.pressed }) return@withTimeoutOrNull true
                }
                @Suppress("UNREACHABLE_CODE") false
            }
            if (released == true) { tapNow(it.pixelbox.cmwatch.rules.SpeechRate.next(rateNow)); return@awaitEachGesture }
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            draft = rateNow
            setOpen(true)
            pressDrag = true
            // app-velocita-sotto-dito-28-11: lo spostamento relativo, dalla velocità di adesso e dalla x del dito quando lo slider compare
            // (SpeechRate.fromDrag): il valore non salta. La corsa è quella del pallino, e il pallino, nato sotto il dito, lo segue 1:1.
            val from = rateNow
            val x0 = lastX
            val thumb = 12.dp.toPx()
            rateDrag = RateDrag(from, barWin.left + x0, barWin.left + x0)
            try { while (true) {
                val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                val c = e.changes.firstOrNull { it.id == down.id } ?: e.changes.first()
                c.consume()
                if (!c.pressed) break
                rateDrag = rateDrag?.copy(x = barWin.left + c.position.x)
                val travel = slotWin.width - 2 * thumb
                if (travel > 0f) {
                    draft = it.pixelbox.cmwatch.rules.SpeechRate.fromDrag(from, c.position.x - x0, travel)
                    if (overlay != null) overlay.rateTouched = System.currentTimeMillis() else touched = System.currentTimeMillis()
                }
            } } finally { pressDrag = false; rateDrag = null }
            it.pixelbox.cmwatch.rules.SpeechRate.snap(draft).let { v -> if (v != rateNow) liveNow(v) }
        }
    }
    // Prova 1472 KO (Franz 28/11 20:09, «come nell'esempio»): lo slider nasce col pallino, la velocità di adesso, sotto il dito. La riga dello
    // slider si sposta di lato quanto serve, dentro la pillola (8 dp dai bordi); se non basta, il pallino resta a una distanza fissa dal dito.
    // I vicini che copre si fanno da parte finché il dito trascina; al rilascio la riga torna al suo posto con la molla del pannello e loro
    // riappaiono. Senza il posto misurato (la prima apertura) la riga resta invisibile un fotogramma, invece di saltare.
    val off = animationsOff()
    val thumbPx = with(density) { 12.dp.toPx() }
    val gapPx = with(density) { 10.dp.toPx() }
    val rd = rateDrag
    val shiftTarget: Float? = if (rd == null || slotWin.width <= 2 * thumbPx) null else {
        val home = slotWin.left + thumbPx + it.pixelbox.cmwatch.rules.SpeechRate.fraction(rd.from) * (slotWin.width - 2 * thumbPx)
        val lo = barWin.left + with(density) { 8.dp.toPx() } - slotWin.left
        val hi = barWin.right - with(density) { 8.dp.toPx() } - slotWin.right
        if (lo > hi) 0f else (rd.x0 - home).coerceIn(lo, hi)
    }
    val hideRail = rd != null && shiftTarget == null
    // Mentre il dito trascina la riga sta esattamente lì, senza animazione (prova 1481: il pallino nasce sotto il dito); `glide` la segue
    // e, dopo il rilascio, la riporta a casa.
    val glide = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(shiftTarget, off) {
        if (shiftTarget != null) glide.snapTo(shiftTarget)
        else if (off) glide.snapTo(0f)
        else glide.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 400f))
    }
    val veilSpec: androidx.compose.animation.core.AnimationSpec<Float> = if (off) androidx.compose.animation.core.snap() else tween(160)
    val veilValue by androidx.compose.animation.core.animateFloatAsState(if (shiftTarget != null && shiftTarget < -gapPx) 0f else 1f, veilSpec, label = "veilValue")
    val veilPause by androidx.compose.animation.core.animateFloatAsState(if (shiftTarget != null && shiftTarget > gapPx) 0f else 1f, veilSpec, label = "veilPause")
    val veilStop by androidx.compose.animation.core.animateFloatAsState(
        if (shiftTarget != null && shiftTarget > 2 * gapPx + with(density) { 44.dp.toPx() }) 0f else 1f, veilSpec, label = "veilStop",
    )
    // app-player-sopra-campo-30-11: nel foglio della master gli angoli concentrici al foglio, come il campo (LocalReadingCorner); se no 28 dp.
    Surface(modifier.fillMaxWidth().then(gesture), shape = RoundedCornerShape(LocalReadingCorner.current ?: 28.dp), color = Cm.surfaceHigh, shadowElevation = 6.dp) {
        BoxWithConstraints {
            // In una colonna stretta del tablet restano i tasti: la riga del testo si vede già nella colonna.
            val roomy = maxWidth >= 300.dp
            Column {
            // app-velocita-sotto-dito-28-11: aperta la velocità la riga resta alta come da chiusa (la pillola sta ferma sul fondo, e si
            // accorciava: la riga scendeva sotto il dito).
            val rowMin = if (open && rowPx > 0) with(density) { rowPx.toDp() }.coerceAtLeast(60.dp) else 60.dp
            Row(
                Modifier.onSizeChanged { if (!openNow) rowPx = it.height }.heightIn(min = rowMin)
                    .padding(start = if (open) 8.dp else 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (open) {
                    // La velocità aperta: il valore, lo slider da 0,5× a 2× con il segno di 1×, poi pausa e stop.
                    Box(Modifier.graphicsLayer { alpha = veilValue }) { RateValue(draft, onClick = { setOpen(false) }) }
                    // Lo slider in una scatola alta quanto la sua traccia, al centro della riga: la traccia nasce all'altezza del punto
                    // premuto sulla pillola. Le scritte 0,5× 1× 2× escono sotto la scatola, dentro la riga. Spostato di lato col pallino
                    // sotto il dito.
                    Box(Modifier.weight(1f).height(RATE_TRACK).onGloballyPositioned { slotWin = it.boundsInWindow() }) {
                        RateSlider(
                            draft, dragging = pressDrag, dragFrom = rd?.from, dragDx = if (rd != null) rd.x - rd.x0 else 0f,
                            onChange = { v -> draft = v; if (overlay != null) overlay.rateTouched = System.currentTimeMillis() else touched = System.currentTimeMillis() },
                            onDone = { it.pixelbox.cmwatch.rules.SpeechRate.snap(draft).let { v -> if (v != rate) onRateLive(v) } },
                            modifier = Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)
                                .offset { IntOffset((shiftTarget ?: glide.value).roundToInt(), 0) }.graphicsLayer { alpha = if (hideRail) 0f else 1f },
                        )
                    }
                } else {
                    Bars(still = paused)
                    val openLabel = source?.let { stringResource(R.string.reading_open, it) }
                    if (roomy) Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .then(if (onOpen != null) Modifier.handCursor().clickable(onClickLabel = openLabel, onClick = onOpen) else Modifier)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(if (paused) stringResource(R.string.reading_paused) else source ?: stringResource(R.string.reading_now), style = MonoSmall, maxLines = 1, overflow = TextOverflow.Clip)
                        Text(ReadingBar.excerpt(text), style = MaterialTheme.typography.bodyMedium, color = Cm.text, maxLines = 1, overflow = TextOverflow.Clip)
                    } else Spacer(Modifier.weight(1f))
                    // Tocco e pressione lunga li legge la barra (`gesture`), così il dito resta giù e trascina subito.
                    Box(Modifier.onGloballyPositioned { pillWin = it.boundsInWindow() }) { RatePill(rate, onClick = {}, onLongClick = {}, interactive = false) }
                    if (onVoice != null) VoicePill(voice, onVoice)
                }
                if (paused) FilledIconButton(onClick = onResume, modifier = Modifier.size(44.dp).graphicsLayer { alpha = veilPause }) {
                    Icon(Icons.Rounded.PlayArrow, stringResource(R.string.reading_resume))
                } else FilledTonalIconButton(onClick = onPause, modifier = Modifier.size(44.dp).graphicsLayer { alpha = veilPause }) {
                    Icon(Icons.Rounded.Pause, stringResource(R.string.reading_pause), tint = Cm.actionIcon)
                }
                IconButton(onClick = onStop, modifier = Modifier.size(44.dp).graphicsLayer { alpha = veilStop }) {
                    Icon(Icons.Rounded.Stop, stringResource(R.string.stop_reading), tint = Cm.actionIcon)
                }
            }
            // Con la velocità aperta la barra dei paragrafi lascia il suo posto vuoto, senza tocchi: la pillola non cambia altezza
            // (app-velocita-sotto-dito-28-11). 32 dp è la sua altezza (24 più 8 sotto) se non è ancora stata misurata.
            if (blocks > 1 && onSeek != null) {
                if (open) Spacer(Modifier.fillMaxWidth().height(if (scrubPx > 0) with(density) { scrubPx.toDp() } else 32.dp))
                else Box(Modifier.onSizeChanged { scrubPx = it.height }) { ReadingScrub(blocks, block ?: 0, onSeek) }
            }
            }
        }
    }
}

/**
 * Il valore della velocità mentre lo slider è aperto, su fondo pieno: il tocco richiude lo slider. Largo sempre quanto l'etichetta
 * più larga fra 0,5× e 2× e con le cifre tabulari: trascinando la seconda cifra va e viene, ma la pillola, e con lei lo slider
 * accanto, non cambia larghezza (Franz, 27/11 11:38, prova 1391).
 */
@Composable
internal fun RateValue(rate: Float, onClick: () -> Unit) {
    val style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = CM_TNUM, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    val all = it.pixelbox.cmwatch.rules.SpeechRate.ALL.map { rateLabel(it) }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val widest = remember(all, style, measurer) { all.maxOf { l -> measurer.measure(l, style, maxLines = 1).size.width } }
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.primary, shape = CircleShape, modifier = Modifier.handCursor()) {
        Text(
            rateLabel(rate), style = style, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).width(with(androidx.compose.ui.platform.LocalDensity.current) { widest.toDp() }),
        )
    }
}

/** «1,35×» con la virgola della lingua dell'app. */
@Composable
fun rateLabel(r: Float): String {
    val n = java.text.NumberFormat.getInstance(androidx.compose.ui.platform.LocalConfiguration.current.locales[0])
        .apply { maximumFractionDigits = 2 }.format(r)
    return stringResource(R.string.speech_rate_short, n)
}

/**
 * Lo slider della velocità, da 0,5× a 2× a passi di 0,05, con le scritte 0,5×, 1× e 2× sotto (Franz, 07/10 22:06). Lo usano
 * la barra di lettura e le impostazioni. `onDone` arriva al rilascio: la voce riparte una volta sola, dalla frase in corso.
 */
/** La parte della traccia dopo il cursore, visibile sul fondo della barra (#292F3A) e delle impostazioni. */
// app-player-grigio-chiaro-28-11: la traccia del cursore della velocità in bianco al 35 % (3,2:1), il pieno e il punto in bianco.
private val SLIDER_TRACK get() = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.35f)

/**
 * Alta la scatola della traccia dello slider; nella barra di lettura la scatola sta al centro della riga, all'altezza del punto premuto
 * sulla pillola (app-velocita-sotto-dito-28-11).
 */
internal val RATE_TRACK = 28.dp

/**
 * Quanto sale la goccia col numero sopra la traccia: 41 dp invece dei 38 dell'originale, perché il numero stia più su del dito. È il più
 * alto che tiene il collo anche nel rimbalzo della comparsa (con 42 si stacca per un attimo) e nei trascinamenti fino a 250 dp/s; il bordo
 * basso della goccia resta 23 dp sopra la traccia (prova 1472, app-velocita-sotto-dito-28-11).
 */
private val RATE_RISE = 41.dp

/**
 * Il trascinamento cominciato dalla pressione lunga sulla pillola (app-velocita-sotto-dito-28-11, prova 1472): la velocità di partenza
 * e la x del dito in px della finestra, quando lo slider compare ([x0]) e adesso ([x]).
 */
private data class RateDrag(val from: Float, val x0: Float, val x: Float)

@Composable
fun RateSlider(
    value: Float, onChange: (Float) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier,
    /** Un trascinamento cominciato fuori dallo slider (la pressione lunga sulla pillola): mostra anche lui il fumetto. */
    dragging: Boolean = false,
    /**
     * Prova 1472 KO (Franz 28/11 20:09, «come nell'esempio»): quel trascinamento parte dalla velocità [dragFrom] e il dito si è spostato
     * di [dragDx] px da lì. Il pollice lo segue 1:1 come nell'originale, con l'elastico oltre le estremità.
     */
    dragFrom: Float? = null, dragDx: Float = 0f,
) {
    val r = it.pixelbox.cmwatch.rules.SpeechRate
    val label = rateLabel(value)
    val desc = stringResource(R.string.speech_rate)
    // Variante A (Franz, 09/10 09:31): mentre il dito trascina, sopra il pallino un fumetto col valore, fuori dal pollice;
    // al passaggio su 1× uno scatto, per sentire il normale senza guardare.
    var ownDrag by remember { mutableStateOf(false) }
    // Voce 5 del terzo giro (gelatina, JellyRate.kt): dove sta il dito, per l'elastico oltre le estremità.
    var finger by remember { mutableStateOf<Float?>(null) }
    val showBubble = dragging || ownDrag
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var last by remember { mutableFloatStateOf(value) }
    LaunchedEffect(value) {
        if (showBubble && last != value && (last - r.NORMAL) * (value - r.NORMAL) <= 0f) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        last = value
    }
    // I gesti si registrano una volta: leggono sempre le funzioni di adesso.
    val change by androidx.compose.runtime.rememberUpdatedState(onChange)
    val done by androidx.compose.runtime.rememberUpdatedState(onDone)
    Column(modifier) {
        // Disegnato qui, come nel mockup approvato: traccia sottile e pallino tondo. Lo slider di Material 3 Expressive ha
        // una traccia spessa, il cursore a stanghetta e la parte dopo il cursore quasi invisibile sul fondo della barra.
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(RATE_TRACK)
                .semantics {
                    contentDescription = desc
                    stateDescription = label
                    progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(value, r.MIN..r.MAX)
                    setProgress { v -> change(r.snap(v)); done(); true }
                }
                .pointerInput(Unit) {
                    fun at(x: Float) = r.snap(r.MIN + (x / size.width).coerceIn(0f, 1f) * (r.MAX - r.MIN))
                    detectTapGestures(onTap = { o -> change(at(o.x)); done() })
                }
                .pointerInput(Unit) {
                    fun at(x: Float) = r.snap(r.MIN + (x / size.width).coerceIn(0f, 1f) * (r.MAX - r.MIN))
                    detectHorizontalDragGestures(
                        onDragStart = { o -> ownDrag = true; finger = o.x; change(at(o.x)) },
                        onDragEnd = { ownDrag = false; finger = null; done() }, onDragCancel = { ownDrag = false; finger = null; done() },
                        onHorizontalDrag = { c, _ -> finger = c.position.x; change(at(c.position.x)) },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val f = r.fraction(value).coerceIn(0f, 1f)
            // Voce 5 del terzo giro, fedele all'originale con la gelatina b (JellyRate.kt): traccia, riempimento che finisce sotto il
            // centro del pollice, una tacca ogni 0,05 (lunga ogni 0,25) che si accende quando il valore la passa, il pollice che
            // si allunga con la velocità; mentre trascini pollice, collo e goccia col numero escono sopra, in un popup, per non
            // tagliarsi al bordo della pillola.
            val off = animationsOff()
            val measurer = androidx.compose.ui.text.rememberTextMeasurer()
            val sim = remember { JellySim() }
            val dens = androidx.compose.ui.platform.LocalDensity.current
            val w = constraints.maxWidth.toFloat()
            val rr = with(dens) { 12.dp.toPx() }
            val rest = jellyX(f, w, rr)
            val fingerX = finger
            if (!sim.ready && w > 0f) { sim.X.x = rest; sim.X.t = rest; sim.DX.x = rest; sim.DX.t = rest; sim.ready = true }
            val band = with(dens) { 18.dp.toPx() }
            // Prova 1481 (Franz 28/11 21:47, «segue il dito con troppo ritardo»): col dito sulla traccia, o con quello che trascina dalla
            // pillola (dalla velocità di partenza più lo spostamento), il pollice sta sotto il dito in ogni fotogramma: la sua x si scrive
            // qui, prima del disegno, senza molla; solo l'elastico oltre le estremità. Le molle restano sulla goccia. Senza dito torna sul
            // valore con la molla dell'originale, partendo con la velocità del dito.
            val held = if (ownDrag && fingerX != null) JellySim.rubber(fingerX, rr, w - rr, band)
                else if (dragging && dragFrom != null) JellySim.rubber(jellyX(r.fraction(dragFrom), w, rr) + dragDx, rr, w - rr, band)
                else null
            sim.pinned = held != null
            if (held != null) { sim.X.x = held; sim.X.t = held } else sim.X.t = rest
            if (showBubble) { sim.X.k = 900f; sim.X.c = 50f } else { sim.X.k = 300f; sim.X.c = 14f }
            sim.DY.t = if (showBubble) -with(dens) { RATE_RISE.toPx() } else 0f
            sim.DS.t = if (showBubble) 1f else 0.5f
            sim.PS.t = if (showBubble) 1.16f else 1f
            val tick = rememberJellyClock(sim, showBubble, off, sim.X.t)
            val lifted = showBubble || sim.DS.x > 0.52f || kotlin.math.abs(sim.DY.x) > with(dens) { 1.dp.toPx() }
            val fillColor = androidx.compose.ui.graphics.Color.White
            val track = SLIDER_TRACK
            val markOff = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.35f); val markOn = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f); val majorOff = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f); val majorOn = androidx.compose.ui.graphics.Color.White
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(RATE_TRACK)) {
                tick
                val cy = size.height / 2
                drawRoundRect(track, androidx.compose.ui.geometry.Offset(0f, cy - 2.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 4.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                val x = sim.X.x
                val fw = x.coerceIn(0f, size.width) * ((x - rr) / rr).coerceIn(0f, 1f)
                if (fw > 0f) drawRoundRect(fillColor, androidx.compose.ui.geometry.Offset(0f, cy - 2.dp.toPx()), androidx.compose.ui.geometry.Size(fw, 4.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                val steps = ((r.MAX - r.MIN) / 0.05f).roundToInt()
                for (i in 0..steps) {
                    val v = r.MIN + i * 0.05f
                    val major = i % 5 == 0
                    val lit = v <= value + 0.001f
                    val mx = jellyX(r.fraction(v), size.width, rr)
                    val mh = (if (major) 8 else 4).dp.toPx()
                    drawRect(if (major) (if (lit) majorOn else majorOff) else (if (lit) markOn else markOff), androidx.compose.ui.geometry.Offset(mx - 0.75.dp.toPx(), cy + 5.dp.toPx()), androidx.compose.ui.geometry.Size(1.5.dp.toPx(), mh))
                }
                if (!lifted) drawJelly(sim, androidx.compose.ui.geometry.Offset(x, cy), fillColor, Cm.onPrimary, "", measurer, androidx.compose.ui.text.TextStyle.Default, withDrop = false)
            }
            if (lifted) {
                // Il popup sopra lo slider (JellyWindow), alto abbastanza per la goccia che sale di 41 dp e rimbalza un po' più su.
                val lift = with(dens) { 76.dp.roundToPx() }
                val labelStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontFeatureSettings = CM_TNUM)
                JellyPopup(lift, maxWidth + 80.dp, 116.dp) {
                    tick
                    drawJelly(sim, androidx.compose.ui.geometry.Offset(sim.X.x + 40.dp.toPx(), 76.dp.toPx()), fillColor, Cm.onPrimary, label, measurer, labelStyle, withDrop = true)
                }
            }
        }
        Box(Modifier.fillMaxWidth()) {
            val small = MaterialTheme.typography.labelSmall.copy(color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f))
            Text(rateLabel(r.MIN), style = small, modifier = Modifier.align(Alignment.TopStart))
            Text(rateLabel(r.NORMAL), style = small, modifier = Modifier.align(androidx.compose.ui.BiasAlignment(2 * r.fraction(r.NORMAL) - 1, -1f)))
            Text(rateLabel(r.MAX), style = small, modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

/** Il fumetto sopra il pallino: centrato sul pallino, `gap` px sopra il suo centro, sempre dentro lo schermo. */
private class AboveThumb(val fraction: Float, val gap: Int) : androidx.compose.ui.window.PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize,
    ): IntOffset {
        val cx = anchorBounds.left + (anchorBounds.width * fraction).roundToInt()
        val x = (cx - popupContentSize.width / 2).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        return IntOffset(x, anchorBounds.top + anchorBounds.height / 2 - gap - popupContentSize.height)
    }
}

/** Il valore grande, sotto «normale 1×», su fondo chiaro con la punta verso il pallino (mockup A del 09/10). */
@Composable
internal fun RateBubble(value: Float) {
    val r = it.pixelbox.cmwatch.rules.SpeechRate
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.width(88.dp).clip(RoundedCornerShape(14.dp)).background(Cm.primary).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(rateLabel(value), style = MaterialTheme.typography.titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = Cm.onPrimary)
            Text(stringResource(R.string.speech_rate_bubble_normal, rateLabel(r.NORMAL)), style = MaterialTheme.typography.labelSmall, color = Cm.onPrimary)
        }
        androidx.compose.foundation.Canvas(Modifier.size(width = 14.dp, height = 7.dp)) {
            drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, Cm.primary)
        }
    }
}

/**
 * Cambia voce durante la lettura (Franz, 04/10 20:28): a ogni tocco la voce italiana dopo, dopo l'ultima di nuovo la
 * predefinita (`VoiceRules.next`); la lettura riparte dal pezzo che stava dicendo, con la voce nuova.
 */
@Composable
private fun VoicePill(voice: String?, onClick: () -> Unit) {
    val desc = stringResource(R.string.voice_change, voice ?: stringResource(R.string.voice_default))
    Surface(onClick = onClick, color = Cm.surface, shape = CircleShape, modifier = Modifier.handCursor().semantics { contentDescription = desc }) {
        Icon(Icons.Rounded.RecordVoiceOver, null, tint = Cm.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).size(20.dp))
    }
}

/** Tre barrette che salgono e scendono mentre legge; ferme con le animazioni spente, basse e grigie in pausa. */
@Composable
internal fun Bars(still: Boolean = false) {
    val off = animationsOff() || still
    val flow = if (off) null else rememberInfiniteTransition(label = "bars")
    Row(Modifier.height(20.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf(0, 180, 360).forEach { delay ->
            val h = flow?.let {
                val v by it.animateFloat(0.35f, 1f, infiniteRepeatable(tween(520, delayMillis = delay, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bar$delay")
                v
            } ?: if (still) 0.45f else 0.6f
            Box(Modifier.width(4.dp).fillMaxHeight(h).clip(RoundedCornerShape(2.dp)).background(if (still) Cm.text2 else Cm.actionIcon))
        }
    }
}


/**
 * Il pannello della modalità live (Franz, 08/10 20:03: «un box di controllo proprio come quello audio anche nell'app»):
 * stesso posto e stessa forma del mini-controller della lettura. Le barrette si muovono mentre la live parla in cuffia;
 * sopra «LIVE» col filtro o il perché della pausa, sotto l'ultima cosa detta; poi il filtro al posto della velocità, pausa
 * e spegni. La notizia dopo resta sul watch: un tasto in più lasciava al testo una parola sola.
 */
@Composable
fun LivePill(
    last: String?, speaking: Boolean, paused: Boolean, noHeadset: Boolean, onlyBlocking: Boolean,
    onPause: () -> Unit, onFilter: () -> Unit, onRecap: () -> Unit = {},
    /** Aperta (B2, Franz 08/10 21:47): una riga per sessione, il filtro e i tasti Recap, Azioni, Ripeti, Salta. */
    rows: List<it.pixelbox.cmwatch.rules.LivePanel.Row> = emptyList(), onActions: () -> Unit = {}, onRepeat: () -> Unit = {},
    onSkip: () -> Unit = {}, onStatus: (String) -> Unit = {},
    /** Solo per i provini: la pillola già aperta. */
    startOpen: Boolean = false, onStop: () -> Unit, modifier: Modifier = Modifier,
    /**
     * La scheda in corso (Franz, 10/10 08:37): con una domanda o dei Prossimi la pillola si allarga e mostra in breve il testo
     * e le risposte come tasti; `onOption` riceve il numero, da 1.
     */
    card: it.pixelbox.cmwatch.rules.LiveCard? = null, onOption: (Int) -> Unit = {},
    /** L'ora per la parola di chi pensa, in secondi: quella del momento in cui la riga si disegna, senza un timer suo. */
    now: Long = System.currentTimeMillis() / 1000,
) {
    var expanded by remember { mutableStateOf(startOpen) }
    // app-player-sopra-campo-30-11: nel foglio della master, chiusa, gli angoli del lettore (LocalReadingCorner), concentrici al foglio.
    Surface(modifier.fillMaxWidth().animateContentSize(), shape = RoundedCornerShape(if (expanded) 24.dp else LocalReadingCorner.current ?: 28.dp), color = Cm.surfaceHigh, shadowElevation = 6.dp) {
        if (expanded) LiveOpen(rows, now, speaking, paused, noHeadset, onlyBlocking, onPause, onFilter, onStop, onRecap, onActions, onRepeat, onSkip, onStatus) { expanded = false }
        else Column {
            card?.takeIf { c -> c.options.isNotEmpty() && (c.kind == it.pixelbox.cmwatch.rules.LiveCard.Kind.QUESTION || c.kind == it.pixelbox.cmwatch.rules.LiveCard.Kind.OUTCOME) }
                ?.let { c -> LiveChoice(c, onOption) }
            BoxWithConstraints {
            val roomy = maxWidth >= 300.dp
            Row(
                Modifier.heightIn(min = 60.dp).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Bars(still = !speaking || paused)
                // Il tocco sul testo chiede il recap delle sessioni (Franz, 08/10 20:15), come il tasto Recap del watch.
                val recapLabel = stringResource(R.string.live_recap_now)
                if (roomy) Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).handCursor().clickable(onClickLabel = recapLabel) { expanded = true }.padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    // Il pallino rosso accanto a «LIVE» (Franz, 08/10 21:30): pulsa mentre la live è accesa, fermo in pausa.
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "live")
                        val a by pulse.animateFloat(
                            1f, 0.25f,
                            androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900), androidx.compose.animation.core.RepeatMode.Reverse),
                            label = "dot",
                        )
                        Box(Modifier.size(8.dp).graphicsLayer { alpha = if (paused) 1f else a }.clip(CircleShape).background(Cm.gone))
                        Text(
                            stringResource(
                                when {
                                    paused -> R.string.live_panel_paused
                                    onlyBlocking -> R.string.live_panel_blocking
                                    else -> R.string.live_panel_all
                                }
                            ),
                            style = MonoSmall.copy(color = Cm.gone), maxLines = 1, overflow = TextOverflow.Clip,
                        )
                    }
                    Text(
                        // Senza cuffie la riga sotto dice perché tace, in chiaro: in alto non ci stava.
                        if (noHeadset) stringResource(R.string.live_panel_no_headset) else last?.let { ReadingBar.excerpt(it) } ?: stringResource(R.string.live_panel_quiet),
                        style = MaterialTheme.typography.bodyMedium, color = Cm.text, maxLines = 1, overflow = TextOverflow.Clip,
                    )
                } else Spacer(Modifier.weight(1f))
                // Il filtro come la pillola della velocità: dice quello che c'è, il tocco passa all'altro.
                val filterLabel = stringResource(if (onlyBlocking) R.string.live_chip_blocking else R.string.live_chip_all)
                val filterDesc = stringResource(if (onlyBlocking) R.string.live_all else R.string.live_only_blocking)
                Surface(onClick = onFilter, color = Cm.surface, shape = CircleShape, modifier = Modifier.handCursor().semantics { contentDescription = filterDesc }) {
                    Text(filterLabel, style = MaterialTheme.typography.labelLarge, color = Cm.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
                if (paused) FilledIconButton(onClick = onPause, modifier = Modifier.size(44.dp), enabled = !noHeadset) {
                    Icon(Icons.Rounded.PlayArrow, stringResource(R.string.reading_resume))
                } else FilledTonalIconButton(onClick = onPause, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Pause, stringResource(R.string.reading_pause), tint = Cm.actionIcon)
                }
                IconButton(onClick = onStop, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Stop, stringResource(R.string.live_stop), tint = Cm.actionIcon)
                }
            }
            }
        }
    }
}

/**
 * La domanda o i Prossimi della notizia in corso, sopra i tasti della pillola (Franz, 10/10 08:37: «vorrei che le risposte
 * della domanda apparissero anche nella scheda live, che si espande per mostrare in breve domanda e risposte con tasto»): da
 * chi arriva, il testo in tre righe al massimo, poi una risposta per tasto. Il tocco risponde come dal watch.
 */
@Composable
private fun LiveChoice(card: it.pixelbox.cmwatch.rules.LiveCard, onOption: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (card.title.isNotBlank()) Text(card.title, style = MonoSmall.copy(color = Cm.text2), maxLines = 1, overflow = TextOverflow.Clip)
        if (card.text.isNotBlank()) Text(card.text, style = MaterialTheme.typography.bodyMedium, color = Cm.text, maxLines = 3, overflow = TextOverflow.Clip)
        card.options.forEachIndexed { i, o ->
            androidx.compose.material3.FilledTonalButton(
                onClick = { onOption(i + 1) }, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).handCursor(),
                shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = Cm.surface, contentColor = Cm.text),
            ) {
                Text("${i + 1} · $o", style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** La pillola della live aperta (B2): il tocco sulla riga in alto la richiude. */
@Composable
private fun LiveOpen(
    rows: List<it.pixelbox.cmwatch.rules.LivePanel.Row>, now: Long, speaking: Boolean, paused: Boolean, noHeadset: Boolean, onlyBlocking: Boolean,
    onPause: () -> Unit, onFilter: () -> Unit, onStop: () -> Unit, onRecap: () -> Unit, onActions: () -> Unit, onRepeat: () -> Unit,
    onSkip: () -> Unit, onStatus: (String) -> Unit, onClose: () -> Unit,
) {
    val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).handCursor().clickable(onClick = onClose), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Bars(still = !speaking || paused)
            Box(Modifier.size(8.dp).clip(CircleShape).background(Cm.gone))
            Text(stringResource(if (paused) R.string.live_panel_paused else R.string.live_panel_all), style = MonoSmall.copy(color = Cm.gone), modifier = Modifier.weight(1f))
            if (paused) FilledIconButton(onClick = onPause, modifier = Modifier.size(44.dp), enabled = !noHeadset) { Icon(Icons.Rounded.PlayArrow, stringResource(R.string.reading_resume)) }
            else FilledTonalIconButton(onClick = onPause, modifier = Modifier.size(44.dp)) { Icon(Icons.Rounded.Pause, stringResource(R.string.reading_pause), tint = Cm.actionIcon) }
            IconButton(onClick = onStop, modifier = Modifier.size(44.dp)) { Icon(Icons.Rounded.Stop, stringResource(R.string.live_stop), tint = Cm.actionIcon) }
        }
        if (noHeadset) Text(stringResource(R.string.live_panel_no_headset), style = MaterialTheme.typography.bodyMedium, color = Cm.waiting)
        Column {
            rows.take(6).forEachIndexed { i, r ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Cm.line))
                Row(
                    Modifier.fillMaxWidth().handCursor().clickable { onStatus(r.name) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val tone = when (r.kind) {
                        it.pixelbox.cmwatch.rules.LivePanel.Kind.ASKING -> Cm.advice
                        it.pixelbox.cmwatch.rules.LivePanel.Kind.WORKING -> Cm.busy
                        it.pixelbox.cmwatch.rules.LivePanel.Kind.STILL -> Cm.text2
                    }
                    Box(Modifier.size(12.dp).clip(CircleShape).background(tone))
                    Text(r.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = Cm.text, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.width(118.dp))
                    val word = r.turn?.takeIf { r.what == null }?.let { thinkingWord(r.name, it, now) }
                    if (word != null) ThinkingWord(word, MaterialTheme.typography.bodyMedium.copy(color = Cm.text2), Modifier.weight(1f))
                    else Text(
                        r.what ?: stringResource(if (r.kind == it.pixelbox.cmwatch.rules.LivePanel.Kind.WORKING) R.string.live_thinking_me else R.string.state_idle),
                        style = MaterialTheme.typography.bodyMedium, color = Cm.text2, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f),
                    )
                    Text(
                        r.minutes?.let { stringResource(R.string.live_panel_min, it) } ?: r.at?.let { hm.format(java.time.Instant.ofEpochSecond(it).atZone(java.time.ZoneId.systemDefault())) }.orEmpty(),
                        style = MonoSmall,
                    )
                }
            }
        }
        // Il filtro come scelta a due: quello acceso è tonale, così l'unico tasto pieno resta Recap.
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(Cm.surface).padding(3.dp)) {
            listOf(false to R.string.live_all, true to R.string.live_only_blocking).forEach { (blocking, label) ->
                val on = onlyBlocking == blocking
                Text(
                    stringResource(label), style = MaterialTheme.typography.labelLarge, color = if (on) Cm.text else Cm.text2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f).clip(CircleShape).background(if (on) Cm.actionIcon.copy(alpha = 0.18f) else androidx.compose.ui.graphics.Color.Transparent)
                        .handCursor().clickable(enabled = !on, onClick = onFilter).padding(vertical = 7.dp),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            LiveKey(Icons.Rounded.Refresh, R.string.live_key_recap, primary = true, onRecap)
            LiveKey(Icons.Rounded.Checklist, R.string.live_key_actions, primary = false, onActions)
            LiveKey(Icons.Rounded.Replay, R.string.live_key_repeat, primary = false, onRepeat)
            LiveKey(Icons.Rounded.SkipNext, R.string.live_key_skip, primary = false, onSkip)
        }
    }
}

@Composable
private fun LiveKey(icon: androidx.compose.ui.graphics.vector.ImageVector, label: Int, primary: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.width(72.dp)) {
        // Il nome sta sul tasto, così TalkBack lo legge; il testo sotto si vede ma non si ripete (app-bug-notte-03-11).
        val name = stringResource(label)
        if (primary) FilledIconButton(onClick = onClick, modifier = Modifier.size(48.dp)) { Icon(icon, name) }
        else FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(48.dp)) { Icon(icon, name, tint = Cm.actionIcon) }
        Text(name, style = MaterialTheme.typography.labelMedium, color = Cm.text2, modifier = Modifier.clearAndSetSemantics {})
    }
}
