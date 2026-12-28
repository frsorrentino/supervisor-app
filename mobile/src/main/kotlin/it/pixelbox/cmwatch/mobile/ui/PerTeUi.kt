package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.PerTe
import it.pixelbox.cmwatch.rules.TiAspetta

/**
 * Il formato unico sul telefono e sul tablet (app-formato-unico-12-11, Franz 12/11 07:29: formato A e blocchi B; mockup in
 * docs/mockup/2026-11-12-formato-unico), come Blocco, Voce e PerTe della web.
 * - [ChatBlock]: un blocco della chat ridotto a una riga (icona, nome, quante voci, la prima); il tocco lo apre sul posto e lo
 *   richiude. Lo stesso per «Per te», «Azioni» e «Risultati».
 * - [VoceRow]: una voce: l'icona del tipo, il titolo, una riga di contesto con da quanto aspetta, il tasto principale; il tocco
 *   apre la scheda. Titolo e contesto su una riga, tagliati senza «…».
 * - [PerTeBlock]: «Per te» in cima alla chat di una sessione, una voce per tutto ciò che aspetta la persona.
 */
/** WINDOWS: le finestre sovrapposte delle altre sessioni (app-header-altre-sessioni-02-12): la mano resta solo a «Per te». */
enum class BlockIcon { HAND, BOLT, EYE, WARN, LAYERS, FLAG, WINDOWS }

/**
 * I riquadri della sessione aperti o chiusi, per sessione (app-riquadri-chiusi-16-11, Franz 16/11 20:02): la regola è in
 * [it.pixelbox.cmwatch.rules.Riquadri], qui lo stato di tutte le sessioni, ricordato dall'app con [save]. Chi non ha mai scelto li
 * trova chiusi, tranne «Per te» con una voce che aspetta.
 */
class SessionBoxes(initial: Map<String, it.pixelbox.cmwatch.rules.Riquadri.State>, private val save: (String, it.pixelbox.cmwatch.rules.Riquadri.State) -> Unit) {
    private val all = androidx.compose.runtime.mutableStateMapOf<String, it.pixelbox.cmwatch.rules.Riquadri.State>().apply { putAll(initial) }
    fun isOpen(session: String, kind: it.pixelbox.cmwatch.rules.Riquadri.Kind, waiting: List<String> = emptyList()): Boolean =
        it.pixelbox.cmwatch.rules.Riquadri.isOpen(all[session] ?: it.pixelbox.cmwatch.rules.Riquadri.State(), kind, waiting)
    fun toggle(session: String, kind: it.pixelbox.cmwatch.rules.Riquadri.Kind, waiting: List<String> = emptyList()) {
        val next = it.pixelbox.cmwatch.rules.Riquadri.toggle(all[session] ?: it.pixelbox.cmwatch.rules.Riquadri.State(), kind, waiting)
        all[session] = next
        save(session, next)
    }
}
val LocalSessionBoxes = androidx.compose.runtime.staticCompositionLocalOf { SessionBoxes(emptyMap()) { _, _ -> } }

/** La riga dei riquadri (app-riquadri-chiusi-16-11): le pillole in fila, che vanno a capo; un riquadro aperto prende la riga intera. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun RiquadriRow(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.FlowRowScope.() -> Unit) =
    androidx.compose.foundation.layout.FlowRow(
        modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content,
    )

/** Il velo ambra sopra il fondo: il blocco e i tasti di ciò che aspetta (i Tasti B). */
private fun veil(alpha: Float, on: Color) = V3.Wait.copy(alpha = alpha).compositeOver(on)

@Composable
fun ChatBlock(
    icon: BlockIcon, title: String, n: Int, first: String?, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier,
    amber: Boolean = false, hint: String? = null, tag: String? = null, bg: Color = V3.S1,
    extra: (@Composable RowScope.() -> Unit)? = null,
    /** app-riquadri-chiusi-16-11: chiuso è una pillola con icona, nome e numero; [count] al posto del numero («65%»). */
    pill: Boolean = false, count: String? = null,
    /** Voce 3 di app-animazioni-seconde-26-11 (Per te a pila): chiuso, quanti bordi di voci si vedono sotto, 0-2. */
    stack: Int = 0,
    /** Voce 3 (Fan cards, Franz 26/11 20:38): i titoli delle voci sotto, per il ventaglio con la pressione lunga (FanPile.kt). */
    fan: List<String> = emptyList(),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (pill && !open) return BlockPill(icon, title, count ?: n.toString(), amber, onToggle, modifier, tag, stack, fan)
    val lit = amber && !open
    val shape = RoundedCornerShape(14.dp)
    val label = stringResource(if (open) R.string.box_close else R.string.box_open, title)
    Column(
        modifier.fillMaxWidth().clip(shape).background(if (lit) veil(0.09f, bg) else bg).border(1.dp, if (lit) veil(0.38f, V3.Line) else V3.Line, shape)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).handCursor().clickable(onClickLabel = label, role = Role.Button, onClick = onToggle).padding(start = 12.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tint = if (amber) V3.Wait else V3.Tx2
            BlockGlyph(icon, tint, 20)
            Text(title, style = V3.Name.copy(fontSize = 16.sp), maxLines = 1, softWrap = false)
            Text(count ?: n.toString(), style = V3.Small.copy(fontSize = 13.sp, color = tint), maxLines = 1)
            Text((if (open) hint else first).orEmpty(), style = V3.Small, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
            extra?.invoke(this)
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = V3.Tx3, modifier = Modifier.size(20.dp))
        }
        if (open) content()
    }
}

@Composable
private fun BlockGlyph(icon: BlockIcon, tint: Color, size: Int) {
    val m = Modifier.size(size.dp)
    when (icon) {
        BlockIcon.HAND -> Icon(painterResource(R.drawable.ic_hand), null, tint = tint, modifier = m)
        BlockIcon.BOLT -> Icon(Icons.Outlined.Bolt, null, tint = tint, modifier = m)
        BlockIcon.EYE -> Icon(Icons.Outlined.Visibility, null, tint = tint, modifier = m)
        BlockIcon.WARN -> Icon(androidx.compose.material.icons.Icons.Rounded.WarningAmber, null, tint = tint, modifier = m)
        BlockIcon.LAYERS -> Icon(androidx.compose.material.icons.Icons.Outlined.Layers, null, tint = tint, modifier = m)
        BlockIcon.FLAG -> Icon(androidx.compose.material.icons.Icons.Outlined.Flag, null, tint = tint, modifier = m)
        BlockIcon.WINDOWS -> Icon(painterResource(R.drawable.ic_windows), null, tint = tint, modifier = m)
    }
}

/** Un riquadro chiuso (app-riquadri-chiusi-16-11): una pillola con icona, nome e numero; il tocco lo apre. 40 dp per il dito. */
@Composable
private fun BlockPill(icon: BlockIcon, title: String, count: String, amber: Boolean, onToggle: () -> Unit, modifier: Modifier, tag: String?, stack: Int = 0, fan: List<String> = emptyList()) {
    val tint = if (amber) V3.Wait else V3.Tx2
    // Voce 3, fedele all'originale (Notification stack; app-animazioni-fedeli-26-11): sotto la pillola le altre voci come carte
    // impilate, al massimo due, allineate in basso, ognuna 10 dp più giù e scalata del 5 % per livello (0,95, 0,90).
    val edgeFill = if (amber) veil(0.06f, V3.S1) else V3.S1
    val edgeLine = if (amber) veil(0.25f, V3.Line) else V3.Line
    val edges = if (stack <= 0) Modifier else Modifier.padding(bottom = (STACK_PEEK * stack).dp).drawBehind {
        for (k in stack downTo 1) {
            val sc = 1f - STACK_SCALE * k
            val w = size.width * sc
            val h = size.height * sc
            val dx = (size.width - w) / 2
            val dy = size.height + STACK_PEEK.dp.toPx() * k - h
            val r = androidx.compose.ui.geometry.CornerRadius(h / 2)
            drawRoundRect(edgeFill, androidx.compose.ui.geometry.Offset(dx, dy), androidx.compose.ui.geometry.Size(w, h), r)
            drawRoundRect(edgeLine, androidx.compose.ui.geometry.Offset(dx, dy), androidx.compose.ui.geometry.Size(w, h), r, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        }
    }
    val face: @Composable (Boolean) -> Unit = { fanning -> Row(
        modifier.then(if (fanning) Modifier.padding(bottom = (STACK_PEEK * stack).dp) else edges).clip(CircleShape).background(if (amber) veil(0.09f, V3.S1) else V3.S1).border(1.dp, if (amber) veil(0.38f, V3.Line) else V3.Line, CircleShape)
            .handCursor().clickable(onClickLabel = stringResource(R.string.box_open, title), role = Role.Button, onClick = onToggle)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .heightIn(min = 40.dp).padding(start = 10.dp, end = 13.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BlockGlyph(icon, tint, 19)
        Text(title, style = V3.Name.copy(fontSize = 15.sp), maxLines = 1, softWrap = false)
        Text(count, style = V3.Small.copy(fontSize = 13.sp, color = tint), maxLines = 1, softWrap = false)
    } }
    if (fan.isEmpty() || stack <= 0) face(false) else FanPile(fan, edgeFill, edgeLine, animationsOff(), onToggle, face)
}

/** Il tasto principale di una voce: tonale, in ambra sulla voce che aspetta una risposta. */
@Composable
fun VoceButton(label: String, hot: Boolean, tag: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        label, style = V3.Name.copy(fontSize = 15.sp, color = if (hot) V3.Wait else V3.Tx), maxLines = 1, softWrap = false,
        modifier = Modifier.graphicsLayer { alpha = if (enabled) 1f else 0.5f }.clip(CircleShape).background(if (hot) veil(0.12f, V3.S1) else V3.S3)
            .then(if (hot) Modifier.border(1.dp, V3.Wait.copy(alpha = 0.45f), CircleShape) else Modifier)
            .handCursor().clickable(enabled = enabled, role = Role.Button, onClick = onClick).then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .heightIn(min = 36.dp).padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

private fun groupIcon(g: PerTe.Group): ImageVector? = when (g) {
    PerTe.Group.ASPETTA -> null
    PerTe.Group.DECIDI -> Icons.Outlined.Gavel
    PerTe.Group.PROVA -> Icons.Outlined.Science
}

/**
 * Una voce. `main`: l'etichetta del tasto, null = la freccia; `tone`: il colore del contesto per l'esito di una prova già chiusa;
 * `card`: da sola in una chat, col suo bordo.
 * app-per-te-solo-scelte-26-12 (Franz 26/12 10:35): [wait], la richiesta le cui immagini stanno sotto la riga, come nella sua scheda chiusa
 * in chat; [picks], un tasto per ogni opzione di una scelta ([onPick]), al posto del tasto principale.
 */
@Composable
fun VoceRow(
    group: PerTe.Group, title: String, sub: String, ago: String?, main: String?, onOpen: () -> Unit, onMain: () -> Unit,
    modifier: Modifier = Modifier, tone: Color? = null, card: Boolean = false, tag: String? = null,
    /** app-riall-2-viste-16-11: il consiglio di chi chiede, in ambra in testa alla riga di contesto; [rec]: il tasto è la scelta consigliata. */
    advice: String? = null, rec: Boolean = false,
    /** app-silenzio-assenso-23-11: «si chiude da sola gio 26/11», in blu in testa alla riga e al posto di da quanto aspetta. */
    silence: String? = null,
    /** app-tieni-premuto-28-11 (correzione della master del 28/11): il tasto è un ok o un Va a un tocco, col finale del cerchio verde. */
    tap: Boolean = false,
    wait: it.pixelbox.cmwatch.contract.WaitItem? = null, picks: List<PerTe.Pick> = emptyList(), onPick: (PerTe.Pick) -> Unit = {},
) {
    val hot = group == PerTe.Group.ASPETTA
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.fillMaxWidth()
            .then(if (card) Modifier.clip(shape).background(V3.S1).border(1.dp, V3.Line, shape) else if (hot) Modifier.background(V3.Wait.copy(alpha = 0.08f)) else Modifier)
            .heightIn(min = 52.dp).handCursor().clickable(role = Role.Button, onClick = onOpen).then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(if (hot) veil(0.14f, V3.S1) else V3.S3)
                .then(if (hot) Modifier.border(1.dp, V3.Wait.copy(alpha = 0.4f), RoundedCornerShape(10.dp)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            val tint = if (hot) V3.Wait else V3.Tx2
            groupIcon(group)?.let { Icon(it, null, tint = tint, modifier = Modifier.size(19.dp)) } ?: Icon(painterResource(R.drawable.ic_hand), null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = V3.Name, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
            Text(
                buildAnnotatedString {
                    // La data del silenzio assenso in testa, così la riga tagliata a 360 dp la tiene.
                    if (silence != null) { withStyle(SpanStyle(color = V3.Busy)) { append(silence) }; if (advice != null || sub.isNotEmpty()) append(" · ") }
                    if (advice != null) { withStyle(SpanStyle(color = V3.Wait)) { append(advice) }; if (sub.isNotEmpty()) append(" · ") }
                    append(sub)
                    if (silence == null && ago != null) { if (sub.isNotEmpty()) append(" · "); if (hot) withStyle(SpanStyle(color = V3.Wait)) { append(ago) } else append(ago) }
                },
                style = V3.Small.copy(fontSize = 13.sp, lineHeight = 18.sp, color = tone ?: V3.Tx2), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
            )
        }
        if (main != null && tap) HoldButton(
            main, onDone = onMain, mode = it.pixelbox.cmwatch.rules.TieniPremuto.Mode.TAP, tone = if (hot || rec) HoldTone.AMBER else HoldTone.GREY,
            form = HoldForm.MINI, said = stringResource(R.string.hold_said_ok), tag = tag?.let { t -> "$t-tasto" } ?: "voce-tasto",
        )
        else if (main != null) VoceButton(main, hot || rec, tag?.let { "$it-tasto" }, onClick = onMain)
        else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx3, modifier = Modifier.size(20.dp))
        }
        // Sotto il testo, allineate a lui: le immagini e i tasti delle opzioni.
        wait?.let { w -> WaitThumbs(w, Modifier.padding(start = 42.dp, top = 8.dp), half = true) }
        if (picks.isNotEmpty()) PickButtons(picks, tag, onPick)
    }
}

/** I tasti delle opzioni su una riga loro; oltre la larghezza vanno a capo interi. Scelta una, le altre aspettano che la riga esca. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PickButtons(picks: List<PerTe.Pick>, tag: String?, onPick: (PerTe.Pick) -> Unit) {
    val sent = androidx.compose.runtime.remember { mutableStateOf<Int?>(null) }
    // Se il PC rifiuta la riga resta: i tasti tornano quando il cerchio verde torna pillola.
    androidx.compose.runtime.LaunchedEffect(sent.value) {
        if (sent.value != null) { kotlinx.coroutines.delay(it.pixelbox.cmwatch.rules.TieniPremuto.DONE_MS); sent.value = null }
    }
    val pick: (PerTe.Pick) -> Unit = { p -> if (p.direct) sent.value = p.index; onPick(p) }
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(start = 42.dp, top = 8.dp, bottom = 4.dp).then(if (tag != null) Modifier.testTag("$tag-opzioni") else Modifier),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        picks.forEach { p -> androidx.compose.runtime.key(p.index) {
            val t = tag?.let { x -> "$x-${p.letter}" } ?: "voce-opzione"
            if (p.tap) HoldButton(
                p.label, onDone = { pick(p) }, mode = it.pixelbox.cmwatch.rules.TieniPremuto.Mode.TAP, tone = if (p.recommended) HoldTone.AMBER else HoldTone.GREY,
                form = HoldForm.MINI, a11y = stringResource(R.string.scelta_pick_desc, p.letter, p.label.removePrefix("${p.letter} · ")),
                said = stringResource(R.string.hold_said_ok), enabled = sent.value == null || sent.value == p.index, tag = t,
            ) else VoceButton(p.label, p.recommended, t, enabled = sent.value == null) { pick(p) }
        } }
    }
}

@Composable
private fun groupWord(g: PerTe.Group) = stringResource(when (g) {
    PerTe.Group.ASPETTA -> R.string.per_te_aspetta; PerTe.Group.DECIDI -> R.string.per_te_decidi
    PerTe.Group.PROVA -> R.string.per_te_prova
})

/**
 * Le voci di `attese` in Dalla master, di tutte le sessioni (app-riall-1-dati-16-11, contratto 1.151; Franz 16/11: le voci per intero,
 * coi tasti): la stessa riga di «Per te», col nome della sessione davanti al contesto. Il tocco apre la scheda Ti aspetta; il tasto
 * principale risponde ([onMain] col suo indice), e un tasto che chiede un testo apre la scheda.
 */
@Composable
fun VoceListBody(items: List<it.pixelbox.cmwatch.contract.WaitItem>, now: Long, tag: String, onOpen: (String) -> Unit, onMain: (it.pixelbox.cmwatch.contract.WaitItem, Int) -> Unit) {
    if (items.isEmpty()) return
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(V3.S1).border(1.dp, V3.Line, shape).testTag(tag)) {
        items.forEachIndexed { i, w ->
            val v = PerTe.voceOf(w)
            if (i > 0) HorizontalDivider(color = V3.Line)
            val sub = listOfNotNull(w.session, groupWord(v.group), v.context).joinToString(" · ")
            val age = TiAspetta.age(now - v.since)
            VoceRow(
                v.group, v.title, sub, if (v.group == PerTe.Group.ASPETTA) stringResource(R.string.ti_aspetta_since, age) else age, v.main?.label.takeIf { v.picks.isEmpty() },
                { onOpen(v.key) }, { val m = v.main; if (m == null || !m.direct) onOpen(v.key) else onMain(w, m.index) }, tag = "voce-${v.key}",
                tap = v.main?.tap == true, wait = w, picks = v.picks, onPick = { p -> if (p.direct) onMain(w, p.index) else onOpen(v.key) },
            )
        }
    }
}

/**
 * «Per te» in cima alla chat: chiuso, una pillola col numero (app-riquadri-chiusi-16-11); aperto, l'elenco. `onMain` è il tasto di una
 * voce, il principale o quello di un'opzione (chi lo riceve manda il comando, o apre la scheda se il tasto chiede un testo), `onOpen` il
 * tocco sulla voce.
 */
@Composable
fun PerTeBlock(
    items: List<PerTe.Voce>, now: Long, open: Boolean, onToggle: () -> Unit, onOpen: (PerTe.Voce) -> Unit, onMain: (PerTe.Voce, PerTe.Main?) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * app-riall-2-viste-16-11 (direzione A): [onMaster] è il rimando «anche in Dalla master ›» in testa alla lista; con [numberOnly] (il
     * tablet con la home accanto) la sessione tiene solo il numero, e il tocco mostra il suo gruppo in Dalla master.
     */
    onMaster: (() -> Unit)? = null, numberOnly: Boolean = false,
) {
    val top = items.firstOrNull() ?: return
    ChatBlock(
        BlockIcon.HAND, stringResource(R.string.fy_title), items.size, top.title, open && !(numberOnly && onMaster != null), if (numberOnly && onMaster != null) onMaster else onToggle, modifier, amber = true,
        hint = stringResource(R.string.per_te_hint), tag = "chat-per-te", pill = true, stack = it.pixelbox.cmwatch.rules.Animazioni.stackEdges(items.size), fan = items.drop(1).take(2).map { v -> v.title },
    ) {
        if (onMaster != null && !numberOnly) {
            HorizontalDivider(color = V3.Line)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 36.dp).handCursor().clickable(role = Role.Button, onClick = onMaster).testTag("per-te-in-master").padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End,
            ) {
                Text(stringResource(R.string.per_te_also_master), style = V3.Small.copy(fontSize = 13.sp, color = V3.Tx2), maxLines = 1, softWrap = false)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx2, modifier = Modifier.size(16.dp))
            }
        }
        // app-va-dopo-animazione-28-11 (video di Franz del 28/11 21:58): ogni riga con la sua chiave, così lo stato del tasto (il cerchio
        // verde e la spunta) resta della sua voce; senza, uscita la riga, la spunta passava alla riga sotto.
        // app-schede-urgenti-28-12: le urgenti per prime, nella loro fascia; le altre sotto, come prima.
        val (urgent, rest) = items.partition { v -> v.wait.urgency != null }
        if (urgent.isNotEmpty()) { HorizontalDivider(color = V3.Line); UrgentCards(urgent.map { v -> PerTe.Bloccante(null, v) }, now, onOpen, onMain, flat = true) }
        rest.forEachIndexed { i, v -> androidx.compose.runtime.key(v.key) {
            Column(Modifier.stackDrop(i)) {
                HorizontalDivider(color = V3.Line)
                VoceItem(v, now, onOpen, onMain)
            }
        } }
    }
}

/**
 * «Per te» nella tendina della sessione (app-posizioni-sistema-27-11, gruppo 2): le stesse voci e gli stessi tasti di [PerTeBlock], in
 * una scheda, ognuna una riga della tendina che compare al suo turno ([tendinaRow]); in testa il rimando «anche in Bacheca ›» ([onMaster]).
 */
@Composable
fun PerTeRows(items: List<PerTe.Voce>, now: Long, onOpen: (PerTe.Voce) -> Unit, onMain: (PerTe.Voce, PerTe.Main?) -> Unit, onMaster: (() -> Unit)? = null) {
    if (items.isEmpty()) return
    val shape = RoundedCornerShape(14.dp)
    val first = if (onMaster != null) 1 else 0
    Column(Modifier.fillMaxWidth().clip(shape).background(V3.S1).border(1.dp, V3.Line, shape).testTag("tendina-per-te")) {
        if (onMaster != null) Row(
            Modifier.fillMaxWidth().tendinaRow(0).heightIn(min = 36.dp).handCursor().clickable(role = Role.Button, onClick = onMaster).testTag("per-te-in-master").padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End,
        ) {
            Text(stringResource(R.string.per_te_also_master), style = V3.Small.copy(fontSize = 13.sp, color = V3.Tx2), maxLines = 1, softWrap = false)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx2, modifier = Modifier.size(16.dp))
        }
        val (urgent, rest) = items.partition { v -> v.wait.urgency != null }
        if (urgent.isNotEmpty()) Column(Modifier.tendinaRow(first)) {
            if (onMaster != null) HorizontalDivider(color = V3.Line)
            UrgentCards(urgent.map { v -> PerTe.Bloccante(null, v) }, now, onOpen, onMain, flat = true)
        }
        val from = first + if (urgent.isEmpty()) 0 else 1
        rest.forEachIndexed { i, v -> androidx.compose.runtime.key(v.key) {
            Column(Modifier.tendinaRow(from + i)) {
                if (from + i > 0) HorizontalDivider(color = V3.Line)
                VoceItem(v, now, onOpen, onMain)
            }
        } }
    }
}

/**
 * La scheda di una sessione in Home (app-riall-3-doppioni-16-11, direzione A): niente tasti di risposta, la mano di «Per te» col numero
 * delle sue voci, compatta perché il nome resti intero; il tocco apre la sessione.
 */
@Composable
fun PerTeCardChip(n: Int, onClick: () -> Unit) {
    val label = "${stringResource(R.string.fy_title)} $n"
    Row(
        Modifier.clip(CircleShape).background(veil(0.12f, V3.S1)).border(1.dp, V3.Wait.copy(alpha = 0.45f), CircleShape).handCursor()
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }.testTag("scheda-per-te").heightIn(min = 32.dp).padding(start = 9.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(painterResource(R.drawable.ic_hand), null, tint = V3.Wait, modifier = Modifier.size(17.dp))
        Text(n.toString(), style = V3.Name.copy(fontSize = 14.sp, color = V3.Wait), maxLines = 1)
    }
}

/** Il consiglio di chi chiede sulla riga (app-riall-2-viste-16-11): «consigliata: approvare», «consigliata: 2 · sì». */
@Composable
fun adviceText(a: PerTe.Advice?): String? {
    if (a == null) return null
    val o = a.option
    return when {
        o != null -> stringResource(R.string.per_te_advice_option, o)
        a.approve == true -> stringResource(R.string.per_te_advice_approve)
        else -> stringResource(R.string.per_te_advice_reject)
    }
}

/** Una voce di «Per te», la stessa nella sessione e in Dalla master: contesto, da quanto aspetta, il consiglio e il tasto. */
@Composable
fun VoceItem(v: PerTe.Voce, now: Long, onOpen: (PerTe.Voce) -> Unit, onMain: (PerTe.Voce, PerTe.Main?) -> Unit, session: String? = null) {
    // [session]: una carta che blocca un lavoro, fuori dal gruppo della sua sessione, la dice in testa (app-per-te-ordine-23-11).
    val sub = listOfNotNull(
        session,
        groupWord(v.group),
        v.context,
    ).joinToString(" · ")
    val age = TiAspetta.age(now - v.since)
    VoceRow(
        v.group, v.title, sub, if (v.group == PerTe.Group.ASPETTA) stringResource(R.string.ti_aspetta_since, age) else age,
        // Coi tasti delle opzioni il tasto principale non c'è: sarebbe la stessa scelta due volte.
        v.main?.label.takeIf { v.picks.isEmpty() }, { onOpen(v) }, { onMain(v, v.main) }, tag = "voce-${v.key}",
        advice = adviceText(v.advice), rec = v.main?.recommended == true, tap = v.main?.tap == true,
        wait = v.wait, picks = v.picks, onPick = { p -> onMain(v, p.main) },
        silence = v.wait.silenceUntil?.takeIf { u -> it.pixelbox.cmwatch.rules.Silence.pending(u, now) }?.let { u ->
            stringResource(R.string.silence_row, it.pixelbox.cmwatch.rules.Silence.whenShort(u, java.time.ZoneId.systemDefault(), it.pixelbox.cmwatch.rules.Silence.localeOf(androidx.compose.ui.platform.LocalConfiguration.current.locales[0])))
        },
    )
}

/**
 * Dalla master per sessione (app-riall-2-viste-16-11, direzione A scelta da Franz il 16/11; mockup a-master e a-largo in
 * docs/mockup/2026-11-16-chiarezza): le stesse voci e gli stessi tasti di «Per te» nella sessione, un gruppo per sessione. Il titolo del
 * gruppo porta alla sessione; sul tablet il gruppo della sessione accanto è acceso («questa»). In fondo le voci senza sessione. Prende il
 * posto di Decidi e Verifica: il numero della sezione sono queste righe. [focus]: il rimando da una sessione, il cui gruppo viene in
 * vista e si illumina un momento.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PerTeGroupsBody(
    groups: List<PerTe.Gruppo>, now: Long, current: Set<String>, focus: HomeFolds.PerTeFocus?,
    onSession: (String) -> Unit, onOpen: (PerTe.Voce) -> Unit, onMain: (PerTe.Voce, PerTe.Main?) -> Unit,
    /**
     * app-standby-per-te-26-11 (Franz 26/11 20:26; contratto 1.163): in fondo «In stand by», chiuso di base come i gruppi delle sessioni, coi
     * compiti messi da parte col tasto «Stand by» della loro carta; ognuno ha «Riprendi» ([onResume], solo con [canResume]), che lo rimette
     * in «Per te». C'è anche senza voci. [standbyOpen]: il gruppo nasce aperto (le immagini di prova).
     */
    standby: List<it.pixelbox.cmwatch.rules.StandBy.Item> = emptyList(), canResume: Boolean = false, onResume: (String) -> Unit = {}, standbyOpen: Boolean = false,
) {
    if (groups.isEmpty() && standby.isEmpty()) return
    // app-per-te-ordine-23-11 (Franz 23/11 19:00 e 19:01; contratto 1.160): in alto, aperte, le carte che bloccano un compito in corso,
    // ognuna con la sua sessione; sotto i gruppi per sessione col resto, chiusi di base, col nome, quante voci e da quanto, e la stessa
    // freccia delle altre sezioni; «apri» porta alla sessione. Il rimando da una sessione apre il suo gruppo. I gruppi aperti a mano
    // restano aperti finché l'app è aperta.
    val order = PerTe.splitBlocking(groups)
    val opened = androidx.compose.runtime.saveable.rememberSaveable(
        saver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<String>, String>({ it.toList() }, { androidx.compose.runtime.mutableStateListOf(*it.toTypedArray()) }),
    ) { androidx.compose.runtime.mutableStateListOf<String>().apply { if (standbyOpen) add(STANDBY_KEY) } }
    val shape = RoundedCornerShape(16.dp)
    // app-schede-urgenti-28-12 (contratto 1.193): le urgenti in una scheda loro, sopra; senza urgenti qui non c'è niente.
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (order.urgent.isNotEmpty()) UrgentCards(order.urgent, now, onOpen, onMain)
    if (order.top.isNotEmpty() || order.groups.isNotEmpty() || standby.isNotEmpty())
    Column(Modifier.fillMaxWidth().clip(shape).background(V3.S1).border(1.dp, V3.Line, shape).testTag("per-te-gruppi")) {
        if (order.top.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().background(V3.Wait.copy(alpha = 0.10f).compositeOver(V3.S2)).heightIn(min = 48.dp).padding(horizontal = 16.dp).testTag("per-te-bloccanti"),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(V3.Wait))
                Text(stringResource(R.string.per_te_blocking), style = V3.Name.copy(fontSize = 16.sp), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                Text(pluralStringResource(R.plurals.per_te_group_n, order.top.size, order.top.size), style = V3.Small.copy(fontSize = 13.sp, color = V3.Tx2), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
            }
            order.top.forEach { bl ->
                HorizontalDivider(color = V3.Line)
                VoceItem(bl.voce, now, onOpen, onMain, session = bl.session)
            }
        }
        order.groups.forEachIndexed { gi, g ->
            if (gi > 0 || order.top.isNotEmpty()) HorizontalDivider(color = V3.Line)
            val name = g.session
            val key = name.orEmpty()
            val on = key in opened
            val here = name != null && name in current
            val req = androidx.compose.runtime.remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
            var lit by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            val fx = focus?.takeIf { f -> f.session == name }
            androidx.compose.runtime.LaunchedEffect(fx?.n) {
                if (fx == null || System.currentTimeMillis() - fx.at > 1500) return@LaunchedEffect
                if (key !in opened) opened += key
                lit = true
                req.bringIntoView()
                kotlinx.coroutines.delay(1600)
                lit = false
            }
            val bg by androidx.compose.animation.animateColorAsState(
                when { lit -> V3.Wait.copy(alpha = 0.26f).compositeOver(V3.S2); here -> V3.Wait.copy(alpha = 0.12f).compositeOver(V3.S2); else -> V3.S2 }, label = "gruppo",
            )
            Row(Modifier.fillMaxWidth().bringIntoViewRequester(req).background(bg).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).handCursor().clickable(role = Role.Button) { if (on) opened -= key else opened += key }
                        .testTag(if (name != null) "gruppo-$name" else "gruppo-senza-sessione").padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(V3.Wait))
                    Text(name ?: stringResource(R.string.per_te_no_session), style = V3.Name.copy(fontSize = 16.sp), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                    Text(
                        pluralStringResource(R.plurals.per_te_group_n, g.voci.size, g.voci.size) + " · " +
                            (if (here) stringResource(R.string.per_te_group_this) else TiAspetta.age(now - g.voci.minOf { v -> v.since })),
                        style = V3.Small.copy(fontSize = 13.sp, color = if (here) V3.Wait else V3.Tx2), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f),
                    )
                    TurnArrow(on, V3.Tx2, Modifier.size(20.dp))
                }
                if (name != null) Row(
                    Modifier.heightIn(min = 48.dp).handCursor().clickable(role = Role.Button) { onSession(name) }.testTag("gruppo-apri-$name").padding(start = 6.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.per_te_group_open), style = V3.Small.copy(fontSize = 13.sp, color = V3.Tx2), maxLines = 1, softWrap = false)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx2, modifier = Modifier.size(16.dp))
                }
            }
            FoldIn(on) {
                Column {
                    g.voci.forEach { v -> androidx.compose.runtime.key(v.key) {
                        HorizontalDivider(color = V3.Line)
                        VoceItem(v, now, onOpen, onMain)
                    } }
                }
            }
        }
        if (standby.isNotEmpty()) {
            if (order.groups.isNotEmpty() || order.top.isNotEmpty()) HorizontalDivider(color = V3.Line)
            val on = STANDBY_KEY in opened
            Row(
                Modifier.fillMaxWidth().background(V3.S2).heightIn(min = 48.dp).handCursor().clickable(role = Role.Button) { if (on) opened -= STANDBY_KEY else opened += STANDBY_KEY }
                    .testTag("gruppo-in-stand-by").padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(V3.Tx3))
                Text(stringResource(R.string.per_te_standby), style = V3.Name.copy(fontSize = 16.sp), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                Text(
                    pluralStringResource(R.plurals.per_te_standby_n, standby.size, standby.size), style = V3.Small.copy(fontSize = 13.sp, color = V3.Tx2),
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f),
                )
                TurnArrow(on, V3.Tx2, Modifier.size(20.dp))
            }
            FoldIn(on) {
                Column {
                    standby.forEach { x -> androidx.compose.runtime.key(x.task) {
                        HorizontalDivider(color = V3.Line)
                        StandByRow(x, now, canResume, onResume)
                    } }
                }
            }
        }
    }
    }
}

/** La chiave del gruppo «In stand by» fra quelle aperte: nessuna sessione può chiamarsi così. */
private const val STANDBY_KEY = "\u0000standby"

/**
 * Un compito in stand by (app-standby-per-te-26-11): come una voce ([VoceRow]) ma senza scheda da aprire: il segno della pausa, il titolo
 * breve, la sessione e da quando, e «Riprendi» tonale.
 */
@Composable
private fun StandByRow(x: it.pixelbox.cmwatch.rules.StandBy.Item, now: Long, canResume: Boolean, onResume: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("stand-by-${x.task}").padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(V3.S3), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Pause, null, tint = V3.Tx2, modifier = Modifier.size(19.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(x.title, style = V3.Name, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
            Text(
                listOfNotNull(x.session, TiAspetta.age(now - x.since)).joinToString(" · "),
                style = V3.Small.copy(fontSize = 13.sp, lineHeight = 18.sp, color = V3.Tx2), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
            )
        }
        if (canResume) VoceButton(stringResource(R.string.per_te_standby_resume), hot = false, tag = "riprendi-${x.task}") { onResume(x.task) }
    }
}

/** Notification stack: la sporgenza di ogni carta sotto e la scala che perde per livello. */
private const val STACK_PEEK = 10
private const val STACK_SCALE = 0.05f

/**
 * Voce 3, fedele all'originale (Notification stack; app-animazioni-fedeli-26-11): all'apertura ogni voce scende dalla pila al suo posto,
 * da 10 dp per livello sotto la testa e con la scala del suo livello, in 300 ms con (0.23, 1, 0.32, 1); dalla quarta in giù entrano
 * dall'invisibile, come nella pila chiusa. Animazioni spente: al loro posto e basta.
 */
@Composable
private fun Modifier.stackDrop(index: Int): Modifier {
    // Con le animazioni spente (e nelle immagini di prova) le voci stanno al loro posto, piene: niente moto, come vuole la regola.
    if (animationsOff() || androidx.compose.ui.platform.LocalInspectionMode.current) return this
    val off = false
    val p = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    var y by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(Float.NaN) }
    androidx.compose.runtime.LaunchedEffect(Unit) { p.animateTo(1f, androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.CubicBezierEasing(0.23f, 1f, 0.32f, 1f))) }
    val depth = minOf(index + 1, 3)
    return onPlaced { c -> if (y.isNaN()) y = c.positionInParent().y }.graphicsLayer {
        val q = p.value
        val hidden = depth > 2
        alpha = if (hidden || off) q else 1f
        if (!off && !y.isNaN()) {
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
            val from = -y + STACK_PEEK.dp.toPx() * depth
            translationY = from * (1f - q)
            val sc = 1f - STACK_SCALE * depth * (1f - q)
            scaleX = sc; scaleY = sc
        }
    }
}
