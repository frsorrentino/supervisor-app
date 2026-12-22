package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.LinkMenu
import kotlin.math.roundToInt

/**
 * Il testo dei messaggi coi link di [linked], più il menu del link (app-copia-url-link-01-12, Franz 01/12 21:38: «Dobbiamo aggiungere al
 * supervisor la possibilità di copiare direttamente l'URL di un link»; alle 21:37 aveva dovuto chiedere alla master il link completo di
 * un'offerta, che nel messaggio era solo un'etichetta). La pressione lunga su un link del web ([LinkMenu.web]) apre il pannello del link
 * ([LinkMenuPanel]): l'indirizzo intero, «Copia link» e «Apri». Il tocco lo apre come prima. Fuori dai link resta tutto com'era: la
 * pressione lunga seleziona il testo (SelectionContainer, «Cita» di [Quotable]). Come Md.svelte e LinkMenu.svelte del web.
 *
 * Il dito su un link del web è di questo testo dal primo istante: il down si consuma nel passo Initial, prima della selezione (che parte
 * solo da un down non consumato) e del Box del link di Compose (che al rilascio aprirebbe il link anche dopo una pressione lunga). Per
 * questo il tocco lo apre qui, con lo stesso [LocalUriHandler] del Box. Lo scorrimento non cambia: la lista e il foglio partono anche da
 * un down consumato, come sopra un tasto.
 */
@Composable
internal fun LinkText(
    text: AnnotatedString, modifier: Modifier = Modifier, color: Color = Color.Unspecified, style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Clip, softWrap: Boolean = true,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    val web = remember(text) { webLinks(text) }
    val spot = rememberTextSpot(text.text)
    if (web.isEmpty()) {
        Text(text, modifier.spot(spot), color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, onTextLayout = { r -> spot?.layout = r; onTextLayout?.invoke(r) })
        return
    }
    var menu by remember { mutableStateOf<String?>(null) }
    val layout = remember { arrayOfNulls<TextLayoutResult>(1) }
    val now by rememberUpdatedState(text)
    val uri by rememberUpdatedState(LocalUriHandler.current)
    val haptic = LocalHapticFeedback.current
    val clip = LocalClipboardManager.current
    val copyLabel = stringResource(R.string.link_copy)
    val press = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val url = webLinkAt(now, layout[0], down.position) ?: return@awaitEachGesture
            down.consume()
            // Tocco, scorrimento o pressione lunga: fino al tempo della pressione lunga si guarda soltanto, senza consumare.
            val end = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var r: Press? = null
                while (r == null) {
                    val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                    r = when {
                        c == null -> Press.LEFT
                        !c.pressed -> { c.consume(); Press.TAP }
                        c.isConsumed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop -> Press.LEFT
                        else -> null
                    }
                }
                r
            }
            when (end) {
                Press.TAP -> runCatching { uri.openUri(url) }
                // Il dito è partito: lo scorrimento è della lista o del foglio, come prima.
                Press.LEFT -> Unit
                null -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menu = url
                    // Fino al rilascio il dito è del menu: niente selezione e niente link aperto.
                    do {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        e.changes.forEach { it.consume() }
                    } while (e.changes.any { it.pressed })
                }
            }
        }
    }
    Text(
        text,
        modifier.spot(spot).then(press).semantics {
            // Con TalkBack: «Copia link: l'offerta» fra le azioni del testo, una per link.
            customActions = web.map { (label, url) -> CustomAccessibilityAction("$copyLabel: $label") { clip.setText(AnnotatedString(url)); true } }
        },
        color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap,
        onTextLayout = { r -> layout[0] = r; spot?.layout = r; onTextLayout?.invoke(r) },
    )
    menu?.let { url -> LinkMenuPanel(url, onDismiss = { menu = null }) }
}

private enum class Press { TAP, LEFT }

/** I link del web del testo, come (etichetta, indirizzo). */
private fun webLinks(text: AnnotatedString): List<Pair<String, String>> =
    text.getLinkAnnotations(0, text.length).mapNotNull { r ->
        (r.item as? LinkAnnotation.Url)?.url?.takeIf(LinkMenu::web)?.let { url -> text.substring(r.start, r.end) to url }
    }

/** L'indirizzo del link del web sotto il dito, se il dito sta proprio su un suo carattere (non a fianco della riga, non sotto). */
private fun webLinkAt(text: AnnotatedString, layout: TextLayoutResult?, at: Offset): String? {
    if (layout == null || text.isEmpty() || at.y < 0f || at.y > layout.size.height) return null
    val off = layout.getOffsetForPosition(at)
    // Il punto sta fra due caratteri: quello prima o quello dopo, se il dito cade nel suo riquadro.
    for (o in intArrayOf(off, off - 1)) {
        if (o < 0 || o >= text.length) continue
        val box = layout.getBoundingBox(o)
        if (at.x < box.left || at.x > box.right || at.y < box.top || at.y > box.bottom) continue
        text.getLinkAnnotations(o, o + 1).firstNotNullOfOrNull { r -> (r.item as? LinkAnnotation.Url)?.url?.takeIf(LinkMenu::web) }?.let { return it }
    }
    return null
}

/**
 * Il pannello del link, nella forma dei menu dell'app ([PanelShell]: cresce dal punto premuto, fondo oscurato, ✕ in testa). In testa
 * l'indirizzo intero, a capo a qualunque carattere come il codice e, oltre quattro righe, scorre; poi «Copia link», che copia l'indirizzo
 * e diventa «Link copiato» con la spunta come il tasto Copia ([CopyIcons], molle 420 18 e 260 20) e chiude il pannello dopo
 * [LinkMenu.COPIED_MS]; poi «Apri», che apre il link come il tocco. [copied]: già copiato, per le immagini di prova.
 */
@Composable
internal fun LinkMenuPanel(url: String, copied: Boolean = false, onDismiss: () -> Unit) {
    val clip = LocalClipboardManager.current
    val uri = LocalUriHandler.current
    // Il pannello sta dalla parte del dito, sul tablet (su telefono è largo quanto lo schermo).
    val w = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val left = (LastPress.at?.x ?: w) < w / 2
    // Un carattere invisibile fra le lettere: l'indirizzo va a capo ovunque, senza un «?» da solo su una riga.
    val shown = remember(url) { url.toList().joinToString("\u200B") }
    PanelShell(
        onDismiss,
        header = {
            Text(
                shown, style = V3.Meter.copy(fontSize = 13.sp, lineHeight = 19.sp),
                modifier = Modifier.weight(1f).padding(vertical = 8.dp).heightIn(max = (19 * 4).dp).verticalScroll(rememberScrollState())
                    .clearAndSetSemantics { contentDescription = url }.testTag("link-indirizzo"),
            )
        },
        origin = TransformOrigin(if (left) 0f else 1f, 0f), tag = "menu-link",
    ) { close ->
        var done by remember { mutableStateOf(copied) }
        LaunchedEffect(done) { if (done && !copied) { kotlinx.coroutines.delay(LinkMenu.COPIED_MS); close() } }
        val i = molla(if (done) 1f else 0f, 420f, 18f, "link-copia-icone")
        val r = molla(if (done) 1f else 0f, 260f, 20f, "link-copia-rullo")
        V3Row(first = true, onClick = { if (!done) { clip.setText(AnnotatedString(url)); done = true } }, rail = { CopyIcons(i, V3.Tx2, 22.dp) }) {
            RollLabel(stringResource(R.string.link_copy), stringResource(R.string.link_copied), r, done, Modifier.testTag("link-copia"))
        }
        V3Row(onClick = { close(); runCatching { uri.openUri(url) } }, rail = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = V3.Tx2, modifier = Modifier.size(22.dp)) }) {
            Text(stringResource(R.string.link_open), style = V3.Name, modifier = Modifier.testTag("link-apri"))
        }
    }
}

/** La parola che sale da [a] a [b] (verde) come in [CopyPill]: [r] va da 0 a 1. Per TalkBack una sola, annunciata quando cambia. */
@Composable
private fun RollLabel(a: String, b: String, r: Float, on: Boolean, modifier: Modifier = Modifier) {
    Layout(
        content = {
            Text(a, style = V3.Name, maxLines = 1, softWrap = false)
            Text(b, style = V3.Name.copy(color = V3.Good), maxLines = 1, softWrap = false)
        },
        modifier = modifier.clipToBounds().clearAndSetSemantics { contentDescription = if (on) b else a; liveRegion = LiveRegionMode.Polite },
    ) { ms, cs ->
        val pa = ms[0].measure(cs.copy(minWidth = 0))
        val pb = ms[1].measure(cs.copy(minWidth = 0))
        val h = pa.height
        layout(maxOf(pa.width, pb.width), h) {
            val dy = (-h * r).roundToInt()
            pa.place(0, dy)
            pb.place(0, dy + h)
        }
    }
}
