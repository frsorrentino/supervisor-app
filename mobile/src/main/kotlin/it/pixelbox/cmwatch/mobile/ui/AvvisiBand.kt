package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.Durations
import it.pixelbox.cmwatch.contract.Suggestion
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Leave
import it.pixelbox.cmwatch.rules.RispostaScheda
import it.pixelbox.cmwatch.rules.Suggestions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * La fascia «Avvisi e suggerimenti» in cima alla home (app-avvisi-posizione-02-12, proposta B, la consigliata, 03/12; la scheda di scelta
 * resta aperta e con A l'avviso passa nella chat della sua sessione): le note «Heads up» di Claude Code (contratto 1.172) e i suggerimenti
 * della master, le stesse tre voci della scheda in Bacheca. La voce aperta è intera: chi la riguarda e da quanto, il testo, per una nota il
 * rimedio che Accetta le manda, e i tasti Accetta (il velo ambra dei Tasti B), Parliamone e Scarta; le altre sono righe, e un tocco su una
 * riga la apre lì. Una `choice` ha le sue opzioni al posto di Accetta. Come AvvisiBand.svelte. [onAnswer] riceve accept, discuss, discard
 * (Scarta: «never» per il relay, dopo 5 s con «Annulla», in MainActivity come Mai) o choose con l'opzione.
 *
 * Dal 03/12 (Franz, ritocchi della B) è la prima sottosezione di Sessioni, sotto la sua riga e sopra «Ti aspettano», e la sola casa dei
 * suggerimenti: in Bacheca non ci sono più. [open]/[onToggle]: la riga del titolo la chiude e la apre con la freccia della riga Sessioni
 * ([SectionArrow]); chiusa resta la riga col numero. Senza [onToggle] (i provini) è sempre aperta.
 *
 * Il carosello (Franz 03/12 11:57, «i suggerimenti siano scorrevoli orizzontalmente uno alla volta»): tutta la coda una scheda alla volta,
 * prima gli avvisi Heads up e poi i suggerimenti dal più recente ([Suggestions.carousel]), «2/5» accanto al titolo. Dal 03/12 14:34
 * (app-suggerimenti-mazzo-03-12, Franz: «Posso applicare questo effetto allo scorrimento dei suggerimenti?») è lo Swipe deck di
 * designbookmark, fedele ([it.pixelbox.cmwatch.rules.SwipeDeck]): la scheda in cima segue il dito e si inclina, quelle sotto salgono e sono
 * più scure; lanciata vola via e torna in fondo al mazzo. Il gesto passa solo da una scheda all'altra: Accetta, Parliamone e Scarta restano
 * tasti (dopo Accetta o Scarta la scheda esce e sale la successiva). Con le animazioni ridotte il passaggio è immediato. Il mazzo è alto
 * come la scheda più alta (le schede stanno nello stesso Box), così niente salta. [startAt]: la scheda in cima all'inizio, per i provini.
 *
 * [week]: com'è andata la settimana dei suggerimenti (Kpi13, contratto 1.96/1.164), che stava nella sezione della Bacheca: qui in piccolo
 * nella riga del titolo, aperta o chiusa (master 03/12). Franz 03/12 14:42 («stile e posizione della percentuale non mi convincono»): non più
 * verde con la barretta, ma testo grigio come il riassunto della riga Sessioni, prima del contatore, «39 % accettati · 1/6»; dove non ci
 * sta, «39 % · 1/6».
 */
@Composable
internal fun AvvisiBand(v: Suggestions.Visible, now: Long, onAnswer: (Suggestion, String, String?) -> Unit, startAt: Int = 0, open: Boolean = true, onToggle: (() -> Unit)? = null, week: it.pixelbox.cmwatch.contract.KpiSuggestions? = null, dock: BoardDock? = null) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    // Una voce risposta esce; se il relay la tiene, dopo 3 secondi torna.
    val leaving = remember { mutableStateMapOf<String, String>() }
    // app-feedback-scelte-05-12 (Franz 05/12 22:08, «alla pressione non si ha alcun feedback, la scheda scompare all'istante»): il
    // comando parte al tocco, ma la scheda resta, col tasto scelto che conferma (verde con la spunta) e gli altri spenti, per circa un
    // secondo; poi esce sfumando e stringendosi un poco ([RispostaScheda]). La voce tolta dallo stato (sugDone in MainActivity) resta
    // qui finché non è uscita.
    val answering = remember { mutableStateMapOf<String, Answering>() }
    val answer = { s: Suggestion, action: String, opt: String? ->
        if (s.id !in answering && s.id !in leaving) {
            if (action == "accept" || action == "choose") view.confirmHaptic()
            answering[s.id] = Answering(s, action, opt)
            onAnswer(s, action, opt)
        }
        Unit
    }
    // app-suggerimento-scelta-24-12: su una scelta un tocco seleziona l'opzione e basta (un altro la toglie); la manda Accetta.
    val picked = remember { mutableStateMapOf<String, String>() }
    val held = answering.values.map { a -> a.s }.filter { h -> v.all.none { x -> x.id == h.id } }
    val cards = Suggestions.carousel(v.all + held).filter { it.id !in leaving }
    if (cards.isEmpty()) return
    val bulb = ImageVector.vectorResource(R.drawable.ic_bulb)
    val off = animationsOff()
    // Il tempo di ogni risposta si conta sui fotogrammi; finita l'uscita la scheda si toglie.
    answering.values.toList().forEach { a ->
        androidx.compose.runtime.key(a.s.id) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                val end = RispostaScheda.confirmMs(off, a.action) + RispostaScheda.exitMs(off)
                var t0 = -1L
                while (a.ms < end) androidx.compose.runtime.withFrameMillis { n -> if (t0 < 0) t0 = n; a.ms = n - t0 }
                leaving[a.s.id] = a.action
                scope.launch { delay(3_000); leaving.remove(a.s.id) }
                answering.remove(a.s.id)
            }
        }
    }
    // Quanto è largo lo spazio in cui la scheda vola via (innerWidth nell'originale), in dp.
    val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat()
    // Franz 04/12 12:46: la corsa delle frecce va di metà della scheda, non dello schermo: la larghezza del mazzo, in dp.
    val pxPerDp = androidx.compose.ui.platform.LocalDensity.current.density
    var deckW by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    // Il mazzo fedele; per i provini parte già lanciato [startAt] volte, senza animazione.
    val deck = remember {
        it.pixelbox.cmwatch.rules.SwipeDeck(cards.map { c -> c.id }, reduced = true).also { d ->
            repeat(startAt) { d.fling(1, screenW) }
            d.reduced = off
        }
    }
    deck.reduced = off
    // [frame]: un fotogramma disegnato; [wake]: qualcosa si è mosso, riparte il giro dei fotogrammi finché il mazzo non è fermo.
    var frame by remember { mutableIntStateOf(0) }
    var wake by remember { mutableIntStateOf(0) }
    val ids = cards.map { c -> c.id }
    androidx.compose.runtime.LaunchedEffect(ids) { deck.sync(ids); frame++; wake++ }
    androidx.compose.runtime.LaunchedEffect(wake) {
        var last = -1L
        while (true) {
            val done = androidx.compose.runtime.withFrameNanos { n ->
                if (last >= 0) deck.frame((n - last) / 1_000_000_000f)
                last = n
                frame++
                deck.settled()
            }
            if (done) break
        }
    }
    val pad = 14.dp
    // app-tabellone-aggancio-13-12 (variante A «Lastra»): nel tabellone della home la fascia è una sua voce, attaccata ai numeri e a
    // Sessioni col filo grigio delle voci; l'ambra resta su lampadina e titolo. Fuori dal tabellone (plancia, Bacheca) la carta col filo ambra.
    val bandShape = dock?.shape() ?: V3.Shape
    val edge = if (dock != null) V3.Line else lerp(V3.Line, V3.Wait, 0.4f)
    // La scheda aperta per intero oltre il tetto di sei righe, se una.
    var expanded by remember { mutableStateOf<String?>(null) }
    Column(Modifier.then(if (dock?.above == true) Modifier.pullUp(8.dp) else Modifier).aggancio(dock?.takeIf { it.frame != null }).fillMaxWidth().background(V3.S1, bandShape).border(1.dp, edge, bandShape).testTag("avvisi-fascia")) {
        val head = Modifier.fillMaxWidth().clip(bandShape).then(if (onToggle != null) Modifier.handCursor().clickable(onClick = onToggle) else Modifier).testTag("avvisi-riga")
        // Chiusa, la riga col numero ha lo stesso respiro sopra e sotto; con la freccia il margine destro è quello delle righe del tabellone.
        BoxWithConstraints(head) {
            val title = stringResource(R.string.notices_title)
            val titleStyle = V3.Name.copy(fontSize = 16.sp, lineHeight = 22.sp, color = V3.Wait)
            // Lo stile del riassunto della riga Sessioni (BoardRow): grigio, 14.
            val sumStyle = V3.Small.copy(fontSize = 14.sp, lineHeight = 18.sp, color = V3.Tx2)
            // Aperta il contatore della scheda in cima, «2/5»; chiusa il numero. Prima, la settimana dei suggerimenti.
            val (cur, tot) = frame.let { deck.counter() }
            val count = if (open) stringResource(R.string.notices_counter, cur, tot) else v.total.toString()
            val rate = week?.let { w -> it.pixelbox.cmwatch.rules.Kpi.acceptRate(w) }
            val long = listOfNotNull(rate?.let { r -> stringResource(R.string.notices_rate_long, r) }, count).joinToString(" · ")
            val short = listOfNotNull(rate?.let { r -> stringResource(R.string.notices_rate_short, r) }, count).joinToString(" · ")
            // La versione lunga solo se ci sta col titolo intero: margini, lampadina, spazi e freccia.
            val measurer = rememberTextMeasurer()
            // ‹ › anche nell'app, come sul web largo: da 600 dp (tablet), dove stanno accanto al titolo intero; sul telefono si lancia col dito.
            val arrows = open && cards.size > 1 && screenW >= 600f
            val fixed = (14 + (if (onToggle != null) 10 else 14) + 18 + 8 + 8 + (if (onToggle != null) 8 + 28 else 0) + (if (arrows) 2 * (8 + 40) else 0)).dp
            val room = constraints.maxWidth - measurer.measure(title, titleStyle).size.width - with(LocalDensity.current) { fixed.roundToPx() }
            // A 320 nemmeno la corta sta accanto al titolo intero: allora solo il contatore.
            val shown = when { measurer.measure(long, sumStyle).size.width <= room -> long; measurer.measure(short, sumStyle).size.width <= room -> short; else -> count }
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = if (onToggle != null) 10.dp else 14.dp, top = 11.dp, bottom = if (open) 8.dp else 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(bulb, null, Modifier.size(18.dp), tint = V3.Wait)
                Text(title, Modifier.weight(1f), style = titleStyle, maxLines = 1, overflow = TextOverflow.Clip)
                Text(shown, Modifier.testTag("avvisi-contatore"), style = sumStyle, maxLines = 1, softWrap = false)
                if (onToggle != null) SectionArrow(open)
                if (arrows) {
                    val fling = { dir: Int -> deck.reduced = off; deck.fling(dir, if (deckW > 0f) deckW else screenW, soft = true); frame++; wake++; Unit }
                    DeckArrow(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.notices_prev), "avvisi-prima") { fling(-1) }
                    DeckArrow(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.notices_next), "avvisi-dopo") { fling(1) }
                }
            }
        }
        if (open) {
            // Franz 03/12 20:46 e 21:05: la scheda in mano o in volo sopra tutta la schermata, barra della master compresa. Va nello
            // strato in cima (TopLayer, alla radice) nel suo posto di riposo, misurato qui sulla radice; nel mazzo resta il suo posto,
            // invisibile. Il gesto resta al mazzo, che lo riceve dall'inizio: lo strato non ha gesti. Senza strato (i provini) resta dov'è.
            val layer = LocalTopLayer.current
            // Non `density`: dentro pointerInput coprirebbe quella dello scope del gesto.
            val dens = LocalDensity.current
            var slot by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            var slotSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
            val floating = frame.let { deck.order.filter { c -> c.flying || (deck.dragging && c === deck.top) }.map { c -> c.id } }.takeIf { layer != null }.orEmpty()
            val lifted = cards.filter { c -> c.id in floating }
            androidx.compose.runtime.SideEffect {
                layer?.content = if (lifted.isEmpty() || slotSize == androidx.compose.ui.unit.IntSize.Zero) null else {
                    {
                        lifted.forEach { s ->
                            val l = deck.order.firstOrNull { o -> o.id == s.id }?.let { deck.look(it) }
                            Box(
                                Modifier.offset { androidx.compose.ui.unit.IntOffset(slot.x.roundToInt(), slot.y.roundToInt()) }
                                    .size(with(dens) { slotSize.width.toDp() }, with(dens) { slotSize.height.toDp() })
                                    .graphicsLayer {
                                        if (l != null) {
                                            translationX = l.x.dp.toPx(); translationY = l.y.dp.toPx()
                                            rotationZ = l.rotation; scaleX = l.scale; scaleY = l.scale; alpha = l.alpha
                                        }
                                        shape = V3.Shape; clip = true
                                    }
                                    .background(V3.S2),
                            ) { Capped(CARD_CAP, expanded == s.id) { BandCard(s, now, picked[s.id], {}, answering[s.id]) } }
                        }
                    }
                }
            }
            androidx.compose.runtime.DisposableEffect(layer) { onDispose { layer?.content = null } }
            // Sotto, il posto per le due schede che spuntano.
            val below = if (cards.size >= 3) 20.dp else if (cards.size == 2) 10.dp else 0.dp
            Box(
                // Sopra la fila dei tasti che viene dopo: la scheda trascinata in giù non ci finisce sotto (Franz 03/12 20:46).
                // Franz 03/12 21:03: tutte le schede della stessa misura, quella della più alta (col tetto di Capped): il Box alla misura
                // intrinseca, le schede a tutta altezza.
                Modifier.fillMaxWidth().zIndex(1f).padding(start = pad, end = pad, bottom = 10.dp + below).height(IntrinsicSize.Max)
                    .onGloballyPositioned { c -> slot = c.positionInRoot(); slotSize = c.size; deckW = c.size.width / pxPerDp }.testTag("avvisi-mazzo")
                    .pointerInput(deck) {
                        // La presa parte dopo lo slancio orizzontale del sistema: il dito in verticale scorre la home. La scheda si prende al
                        // primo movimento, coi tempi dell'evento come i movimenti dopo: con l'orologio di sistema per la presa e quello degli
                        // eventi per il resto la velocità del lancio veniva a caso (03/12 sera, AvvisiMazzoGestureTest).
                        var held = false
                        detectHorizontalDragGestures(
                            onDragStart = { held = false },
                            onDragEnd = { if (held) deck.up(screenW); held = false; wake++ },
                            // Il gesto interrotto non lancia: la scheda torna al suo posto (Franz 03/12 21:09).
                            onDragCancel = { if (held) deck.cancel(); held = false; wake++ },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                if (!held) {
                                    deck.reduced = off
                                    val p = change.previousPosition
                                    held = deck.down(p.x / density, p.y / density, upperHalf = p.y < size.height / 2f, now = change.previousUptimeMillis.toFloat())
                                    wake++
                                }
                                deck.move(change.position.x / density, change.position.y / density, change.uptimeMillis.toFloat())
                            },
                        )
                    },
            ) {
                frame.let { }
                cards.forEach { s ->
                    androidx.compose.runtime.key(s.id) {
                        val c = deck.order.firstOrNull { o -> o.id == s.id }
                        val l = c?.let { deck.look(it) }
                        val ans = answering[s.id]
                        Box(
                            // Ogni scheda ferma il tocco per quelle sotto (si prende senza consumarlo): sul testo della prima un dito non
                            // arriva ai tasti di quella sotto, e il trascinamento del mazzo lo riceve intero. Prima lo strato sopra le schede
                            // sotto lo consumava, e il mazzo, vedendolo preso, lasciava perdere: il dito non lanciava la scheda (Franz 03/12 16:04).
                            Modifier.fillMaxWidth().fillMaxHeight().zIndex((l?.z ?: 0).toFloat()).pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                                .graphicsLayer {
                                    if (l != null) {
                                        translationX = l.x.dp.toPx(); translationY = l.y.dp.toPx()
                                        rotationZ = l.rotation; scaleX = l.scale; scaleY = l.scale; alpha = l.alpha
                                    }
                                    // La scheda risposta, dopo la conferma, esce: sfuma e si stringe un poco (letto qui, solo il disegno).
                                    if (ans != null) {
                                        val e = RispostaScheda.at(ans.ms, ans.action, off) ?: RispostaScheda.Look(0f, RispostaScheda.EXIT_SCALE, false)
                                        alpha *= e.alpha; scaleX *= e.scale; scaleY *= e.scale
                                    }
                                    // Nello strato in cima: qui resta solo il posto.
                                    if (s.id in floating) alpha = 0f
                                    shape = V3.Shape; clip = true
                                }
                                .background(V3.S2)
                                // Ogni scheda sotto è un passo più scura (brightness dell'originale): il nero sopra.
                                .drawWithContent { drawContent(); if (l != null && l.dim > 0f) drawRect(Color.Black.copy(alpha = l.dim)) }
                                // Un tocco sulla scheda in cima apre il testo intero oltre il tetto, un altro lo richiude.
                                .then(if (l?.top == true) Modifier.clickable(interactionSource = null, indication = null) { expanded = if (expanded == s.id) null else s.id } else Modifier),
                        ) {
                            // Franz 03/12 21:03: il testo della scheda sotto si confondeva con quello sopra. Le schede sotto mostrano solo la
                            // superficie, oscurata; il testo entra in dissolvenza quando la scheda arriva in cima (e resta su quella in volo).
                            // Franz 03/12 21:49: mentre si trascina la prima, la successiva mostra il testo in proporzione (look.text), subito.
                            // Franz 04/12 12:46: con le frecce la nuova prima mostra il testo da un terzo alla fine della corsa; look.text segue già il
                            // tempo, e lì non si ammorbidisce. Fuori dalla corsa vale 1 sulla prima e su quella in volo, come prima.
                            val softRun = deck.order.any { o -> o.flying && o.soft }
                            val textAlpha by androidx.compose.animation.core.animateFloatAsState(l?.text ?: 0f, if (off || deck.dragging || softRun) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(180), label = "testo-scheda")
                            Box(Modifier.graphicsLayer { alpha = textAlpha }) { Capped(CARD_CAP, expanded == s.id) { BandCard(s, now, picked[s.id], { o -> if (s.id !in answering) { if (picked[s.id] == o) picked.remove(s.id) else picked[s.id] = o } }, ans) } }
                            // Le schede sotto si vedono e basta: niente tocchi alle opzioni di una scelta, niente lettura. Lo strato prende il tocco
                            // senza consumarlo, così il mazzo lo riceve.
                            if (l != null && !l.top) Box(Modifier.matchParentSize().clearAndSetSemantics { }.pointerInput(Unit) {
                                awaitPointerEventScope { while (true) awaitPointerEvent() }
                            })
                        }
                    }
                }
            }
            // Franz 03/12 20:10-20:11: «i tasti li terrei proprio fuori dalle schede», «sempre fuori e sempre fermi. Uguali per tutte le
            // schede». Una fila sotto il mazzo che agisce sulla scheda in cima; mentre una scheda è in mano o in volo il tocco si ignora,
            // senza cambiare aspetto.
            frame.let { }
            val act = { action: String -> if (!deck.moving) cards.firstOrNull { c -> c.id == deck.top?.id }?.let { s -> answer(s, action, null) }; Unit }
            // app-feedback-scelte-05-12: mentre la scheda in cima conferma, il tasto toccato è verde con la spunta e gli altri spenti.
            val topAns = deck.top?.id?.let { id -> answering[id] }
            // app-suggerimento-scelta-24-12: su una scelta Accetta manda l'opzione selezionata; senza è spento, e toccato apre la scheda
            // intera con le opzioni.
            val topCard = cards.firstOrNull { c -> c.id == deck.top?.id }
            val ready = topCard == null || Suggestions.accept(topCard, picked[topCard.id]) != null
            val accept = {
                if (!deck.moving) cards.firstOrNull { c -> c.id == deck.top?.id }?.let { s ->
                    val a = Suggestions.accept(s, picked[s.id])
                    if (a != null) answer(s, a.action, a.choice) else expanded = s.id
                }
                Unit
            }
            val taken = topAns?.action == "accept" || topAns?.action == "choose"
            Row(
                Modifier.fillMaxWidth().padding(start = pad, end = pad, bottom = 12.dp).testTag("avvisi-tasti"),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Dimmed(if (topAns != null) !taken else !ready, Modifier.testTag("avviso-accetta")) { V3Pill(stringResource(R.string.sug_accept), filled = true, confirmed = taken) { accept() } }
                Dimmed(topAns != null && topAns.action != "discuss", Modifier.testTag("avviso-parliamone")) { V3Pill(stringResource(R.string.sug_discuss), confirmed = topAns?.action == "discuss") { act("discuss") } }
                Dimmed(topAns != null, Modifier.testTag("avviso-scarta")) { SugText(stringResource(R.string.sug_discard)) { act("discard") } }
            }
        }
    }
}

/** Una risposta in corso su una scheda (app-feedback-scelte-05-12): la voce, il tasto e i ms dal tocco, contati sui fotogrammi. */
internal class Answering(val s: Suggestion, val action: String, val option: String?) {
    var ms by androidx.compose.runtime.mutableLongStateOf(0L)
}

/** Un tasto della risposta, spento ([RispostaScheda.DIM]) mentre un altro conferma (app-feedback-scelte-05-12). */
@Composable
private fun Dimmed(dim: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val off = animationsOff()
    val a by androidx.compose.animation.core.animateFloatAsState(
        if (dim) RispostaScheda.DIM else 1f,
        if (off) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(Leave.CHECK_LABEL_MS), label = "tasto-spento",
    )
    Box(modifier.graphicsLayer { alpha = a }) { content() }
}

/** Il tetto della scheda: la riga di chi e quando più circa sei righe di testo, coi margini (Franz 03/12 21:03). */
private val CARD_CAP = 176.dp

/**
 * Il contenuto fino a [cap]; oltre, tagliato e sfumato in fondo nel colore della scheda (niente «…» nel corpo dei testi, regola del 12/09),
 * a meno che [open]. La misura intera la dice il contenuto, così il Box del mazzo prende l'altezza della più alta col tetto.
 */
@Composable
private fun Capped(cap: androidx.compose.ui.unit.Dp, open: Boolean, content: @Composable () -> Unit) {
    // Scritto nella misura, letto nel disegno dello stesso fotogramma: niente ricomposizione.
    val over = remember { BooleanArray(1) }
    androidx.compose.ui.layout.Layout(
        content,
        Modifier.clipToBounds().drawWithContent {
            drawContent()
            if (over[0] && !open) {
                val h = 28.dp.toPx()
                drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, V3.S2), startY = size.height - h, endY = size.height), topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - h))
            }
        },
    ) { ms, c ->
        val p = ms.first().measure(c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
        val capPx = cap.roundToPx()
        over[0] = p.height > capPx
        val h = (if (open) p.height else minOf(p.height, capPx)).coerceIn(c.minHeight, c.maxHeight)
        layout(p.width, h) { p.place(0, 0) }
    }
}

/** Una freccia del mazzo, ‹ o ›: lancia la scheda in cima da quella parte (app-suggerimenti-mazzo-03-12). */
@Composable
private fun DeckArrow(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) =
    Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).handCursor().clickable(onClickLabel = label, onClick = onClick).testTag(tag), contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(22.dp), tint = V3.Tx2)
    }

/** Chi riguarda la voce: la sessione di una nota; per un suggerimento della master il suo tipo. */
@Composable
private fun whoOf(s: Suggestion): String = Suggestions.who(s) ?: stringResource(sugKindLabel(s.kind))

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BandCard(s: Suggestion, now: Long, picked: String?, pick: (String) -> Unit, ans: Answering? = null) {
    val small = V3.Body.copy(fontSize = 13.sp, lineHeight = 18.sp, color = V3.Tx2)
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp).testTag("avviso-${s.id}")) {
        Text("${whoOf(s)} · ${Durations.since(s.at, now)}", style = small, maxLines = 1, overflow = TextOverflow.Clip)
        Text(s.text, Modifier.padding(top = 2.dp), style = V3.Body.copy(fontSize = 15.5.sp, lineHeight = 22.sp))
        Suggestions.remedy(s)?.let { fix ->
            val label = stringResource(R.string.sug_remedy)
            Text(
                buildAnnotatedString { withStyle(SpanStyle(color = V3.Tx, fontWeight = FontWeight.Medium)) { append(label) }; append(" "); append(fix) },
                Modifier.padding(top = 6.dp), style = V3.Body.copy(fontSize = 14.sp, lineHeight = 20.sp, color = V3.Tx2),
            )
        }
        // Una scelta della master tiene le sue opzioni nella scheda, come pastiglie: sono il contenuto della domanda. I tre tasti fissi
        // restano sotto il mazzo.
        val opts = Suggestions.options(s)
        if (opts.isNotEmpty()) Text(stringResource(R.string.sug_pick), Modifier.padding(top = 6.dp), style = V3.Body.copy(fontSize = 14.sp, lineHeight = 20.sp, color = V3.Tx2))
        if (opts.isNotEmpty()) FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // app-feedback-scelte-05-12: l'opzione toccata diventa la conferma, le altre si spengono.
            val chosen = ans?.takeIf { a -> a.action == "choose" }?.option
            opts.forEach { o ->
                Dimmed(ans != null && chosen != o, if (chosen == o) Modifier.testTag("avviso-confermata") else Modifier) {
                    Box(Modifier.semantics { selected = picked == o }) { V3Pill(o, filled = ans == null && picked == o, confirmed = chosen == o) { pick(o) } }
                }
            }
        }
    }
}
