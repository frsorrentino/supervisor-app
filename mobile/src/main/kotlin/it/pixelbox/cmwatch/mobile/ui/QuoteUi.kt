package it.pixelbox.cmwatch.mobile.ui

import android.content.ClipData
import android.view.ActionMode
import android.view.KeyEvent
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuData
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextLayoutResult
import it.pixelbox.cmwatch.rules.CopiaChat
import it.pixelbox.cmwatch.rules.SceltaTesto
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Quotes
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Citare la trascrizione (app-citazione-trascrizione-07-11, Franz 07/11 20:06): «Cita» accanto a «Copia» sulla selezione,
 * «Cita tutto» per il messaggio intero; i pezzi stanno sopra il campo con l'ora della risposta e una ×, anche più d'uno, e
 * partono in Markdown con la risposta (Quotes.markdown).
 */
class QuoteDraft {
    data class Item(val id: Long, val text: String, val at: Long?)
    val items = mutableStateListOf<Item>()
    private var next = 0L
    /** Quante citazioni aggiunte da qui: a ognuna il campo prende il cursore (app-cita-cursore-28-12). Quelle salvate non contano. */
    var added by mutableIntStateOf(0)
        private set
    /** Dove finiva la selezione citata, in px dalla cima della finestra: il punto da tenere in vista quando sale la tastiera. */
    var readAt: Float? = null
        private set
    fun add(text: String, at: Long?, readAt: Float? = null) {
        val t = Quotes.cut(text).takeIf { it.isNotEmpty() } ?: return
        items += Item(next++, t, at); this.readAt = readAt; added++
    }
    fun remove(id: Long) { items.removeAll { it.id == id } }
    /** Il testo da mandare con la risposta; svuota le citazioni. */
    fun take(reply: String): String = Quotes.markdown(items.map { it.text }, reply).also { items.clear() }

    /** Testo e ora di ogni citazione, per salvarle con la bozza (app-citazione-sparisce-04-12). */
    fun saved(): List<Pair<String, Long?>> = items.map { it.text to it.at }

    companion object {
        fun of(saved: List<Pair<String, Long?>>): QuoteDraft = QuoteDraft().also { d -> saved.forEach { (t, a) -> d.items += Item(d.next++, t, a) } }
    }
}

/** Le citazioni della sessione aperta: le scrive la trascrizione, le legge il campo. */
internal val LocalQuoteDraft = staticCompositionLocalOf<QuoteDraft?> { null }

/** I testi di un messaggio come stanno sullo schermo: dicono in quale punto cade una selezione. */
internal class TextPlaces {
    class Spot(val text: String, val role: CopiaChat.Role) { var layout: TextLayoutResult? = null; var at: LayoutCoordinates? = null }
    val spots = mutableListOf<Spot>()

    /** Il testo da copiare o citare per la selezione `selected` (app-copia-elenchi-telefono-30-12): l'ordine è quello di Compose, dall'alto e da sinistra. */
    fun copied(selected: String, root: LayoutCoordinates?): String {
        if (root == null || !root.isAttached) return selected
        val seen = spots.filter { it.at?.isAttached == true }.map { it to root.localPositionOf(it.at!!) }.sortedWith(compareBy({ it.second.y }, { it.second.x }))
        return CopiaChat.copied(selected, seen.map { (s, _) -> CopiaChat.Spot(s.text, s.role) }) ?: selected
    }

    /** L'indirizzo che la selezione `selected` tocca; `rect` è il suo riquadro rispetto a `root`. */
    fun url(selected: String, rect: Rect, root: LayoutCoordinates): String? {
        val seen = spots.filter { it.at?.isAttached == true && it.layout != null }
        return SceltaTesto.urlOf(selected, seen.map { it.text }) { p ->
            val s = seen[p.block]
            val box = runCatching { s.layout!!.getPathForRange(p.from, p.to).getBounds().translate(root.localPositionOf(s.at!!)) }.getOrNull()
            if (box == null) Float.MAX_VALUE else (box.topLeft - rect.topLeft).getDistance() + (box.bottomRight - rect.bottomRight).getDistance()
        }
    }
}

/** I testi del messaggio attorno, per [TextPlaces]; null fuori da un messaggio. */
internal val LocalTextPlaces = staticCompositionLocalOf<TextPlaces?> { null }

/** Che cos'è il testo disegnato qui dentro, per la copia: un paragrafo se nessuno dice altro. */
private val LocalTextRole = compositionLocalOf<CopiaChat.Role> { CopiaChat.Role.P }

@Composable
internal fun CopyAs(role: CopiaChat.Role, content: @Composable () -> Unit) = CompositionLocalProvider(LocalTextRole provides role, content = content)

/** Il posto di `text` fra i testi del messaggio: il Modifier ne segue la posizione, `onLayout` prende la misura. */
@Composable
internal fun rememberTextSpot(text: String, role: CopiaChat.Role = LocalTextRole.current): TextPlaces.Spot? {
    val places = LocalTextPlaces.current ?: return null
    val spot = remember(text, role) { TextPlaces.Spot(text, role) }
    DisposableEffect(places, spot) { places.spots += spot; onDispose { places.spots -= spot } }
    return spot
}

internal fun Modifier.spot(s: TextPlaces.Spot?): Modifier = if (s == null) this else onGloballyPositioned { s.at = it }

/** Gli appunti della selezione: con `take` acceso il testo copiato resta qui e quelli del telefono non cambiano. */
internal class SelectionClipboard(private val real: Clipboard) : Clipboard by real {
    private var take = false
    private var taken: String? = null
    /** Come si scrive la selezione negli appunti; la mette [Quotable]. */
    var rewrite: (String) -> String = { it }
    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        val text = clipEntry?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
        if (take) { taken = text; return }
        val out = text?.let(rewrite)
        real.setClipEntry(if (out == null || out == text) clipEntry else ClipEntry(ClipData.newPlainText(clipEntry.clipData.description.label, out)))
    }

    /**
     * Il testo selezionato adesso. Compose non lo dà al menu: il tasto «copia» della tastiera, mandato alla selezione che ha il fuoco,
     * lo consegna subito qui, senza toglierla.
     */
    fun selected(view: View): String? {
        take = true; taken = null
        try { runCatching { view.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_COPY)) } } finally { take = false }
        return taken?.takeIf { it.isNotBlank() }
    }
}

/**
 * Il menu della selezione: «Copia», «Apri» se tocca un indirizzo (app-apri-url-selezione-22-12, Franz 22/12 18:19), «Cita» e «Cita tutto»,
 * poi le voci di Android. Fino al 22/12 stava su `LocalTextToolbar`, che la SelectionContainer di Compose 1.11 non guarda più: sul telefono
 * si vedeva il menu di Compose, senza «Cita».
 */
internal class SelectionMenu(
    private val view: View, private val clip: SelectionClipboard, private val places: TextPlaces, private val labels: Labels,
    private val onQuote: (String) -> Unit, private val onQuoteAll: () -> Unit, private val onOpen: (String) -> Unit,
) : TextContextMenuProvider {
    data class Labels(val open: String, val quote: String, val quoteAll: String, val copied: String)
    data class Entry(val label: String, val first: Boolean, val run: () -> Unit)

    /** Dove sta il messaggio nella finestra: il riquadro della selezione si misura da qui. */
    var root: LayoutCoordinates? = null
    /** Dove finisce la selezione al tocco su una voce, in px dalla cima della finestra. */
    var bottom: Float? = null
        private set

    /** Le voci, nell'ordine in cui si vedono; `close` chiude il menu. */
    fun entries(data: TextContextMenuData, selected: String?, url: String?, close: () -> Unit): List<Entry> {
        val session = object : TextContextMenuSession { override fun close() = close() }
        val items = data.components.filterIsInstance<TextContextMenuItem>()
        fun of(i: TextContextMenuItem, first: Boolean, after: () -> Unit = {}) = Entry(i.label, first) { i.onClick(session); after() }
        val copy = items.firstOrNull { it.key === TextContextMenuKeys.CopyKey }
        return listOfNotNull(
            // app-copia-selezione-04-12: la copia si conferma con un avviso breve; da Android 13 lo dà il sistema.
            copy?.let { of(it, true) { if (android.os.Build.VERSION.SDK_INT < 33) android.widget.Toast.makeText(view.context, labels.copied, android.widget.Toast.LENGTH_SHORT).show() } },
            url?.let { u -> Entry(labels.open, true) { close(); onOpen(u) } },
            selected?.let { t -> Entry(labels.quote, true) { val q = clip.rewrite(t); close(); onQuote(q) } },
            Entry(labels.quoteAll, true) { close(); onQuoteAll() },
        ) + items.filter { it !== copy }.map { of(it, false) }
    }

    override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
        val at = root?.takeIf { it.isAttached } ?: return
        var selected: String? = null
        var url: String? = null
        fun read() { selected = clip.selected(view); url = selected?.let { places.url(it, dataProvider.contentBounds(at), at) } }
        read()
        val closed = CompletableDeferred<Unit>()
        var shown = emptyList<Entry>()
        fun fill(menu: Menu) {
            menu.clear()
            shown = entries(dataProvider.data(), selected, url) { closed.complete(Unit) }
            shown.forEachIndexed { i, e -> menu.add(0, i, i, e.label).setShowAsAction(if (e.first) MenuItem.SHOW_AS_ACTION_ALWAYS else MenuItem.SHOW_AS_ACTION_IF_ROOM) }
        }
        val mode = view.startActionMode(object : ActionMode.Callback2() {
            override fun onCreateActionMode(m: ActionMode, menu: Menu): Boolean { fill(menu); return true }
            override fun onPrepareActionMode(m: ActionMode, menu: Menu): Boolean { fill(menu); return true }
            override fun onActionItemClicked(m: ActionMode, item: MenuItem): Boolean {
                bottom = root?.takeIf { it.isAttached }?.let { c -> dataProvider.contentBounds(c).bottom + c.positionInRoot().y }
                shown.getOrNull(item.itemId)?.run?.invoke(); return true
            }
            override fun onDestroyActionMode(m: ActionMode) { closed.complete(Unit) }
            override fun onGetContentRect(m: ActionMode, v: View, out: android.graphics.Rect) {
                val c = root?.takeIf { it.isAttached } ?: return
                val r = dataProvider.contentBounds(c).translate(c.positionInRoot())
                out.set(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
            }
        }, ActionMode.TYPE_FLOATING) ?: return
        try {
            coroutineScope {
                // La chat che scorre porta il menu con sé. Una selezione che cambia a menu aperto (Android la allarga da solo a tutto
                // l'indirizzo, «Seleziona tutto») cambia misura: il testo si rilegge.
                var size = dataProvider.contentBounds(at).size
                val follow = launch {
                    snapshotFlow { root?.takeIf { it.isAttached }?.let(dataProvider::contentBounds) }.collect { b ->
                        if (b != null && b.size != size) { size = b.size; read(); mode.invalidate() }
                        mode.invalidateContentRect()
                    }
                }
                closed.await()
                follow.cancel()
            }
        } finally { mode.finish() }
    }
}

/** Un testo della trascrizione che si può citare: il menu della selezione ha «Cita» e «Cita tutto» (`text`, con l'ora `at`). */
@Composable
internal fun Quotable(text: String, at: Long?, content: @Composable () -> Unit) {
    val draft = LocalQuoteDraft.current
    if (draft == null) { content(); return }
    val view = LocalView.current
    val uri by rememberUpdatedState(LocalUriHandler.current)
    val real = LocalClipboard.current
    val clip = remember(real) { SelectionClipboard(real) }
    val places = remember { TextPlaces() }
    val labels = SelectionMenu.Labels(stringResource(R.string.link_open), stringResource(R.string.quote), stringResource(R.string.quote_all), stringResource(R.string.copied_word))
    val focus = LocalFocusManager.current
    val menu = remember(view, clip, places, text, at, labels, focus) {
        // Senza il fuoco la selezione si toglie, come fa «Copia»: se resta, il menu ricompare da solo.
        lateinit var m: SelectionMenu
        m = SelectionMenu(view, clip, places, labels, { t -> focus.clearFocus(); draft.add(t, at, m.bottom) }, { focus.clearFocus(); draft.add(text, at, m.bottom) }, { u -> focus.clearFocus(); runCatching { uri.openUri(u) } })
        m
    }
    CompositionLocalProvider(LocalClipboard provides clip, LocalTextContextMenuToolbarProvider provides menu, LocalTextPlaces provides places) {
        SideEffect { clip.rewrite = { places.copied(it, menu.root) } }
        Box(Modifier.onGloballyPositioned { menu.root = it }, propagateMinConstraints = true) { content() }
    }
}

/** Quanto dura la salita della tastiera, con margine. */
private const val KEEP_MS = 1_000L

/**
 * app-cita-cursore-28-12: la tastiera che sale accorcia la chat dal basso. Il punto a `bottom` px dalla cima della lista, se finirebbe
 * sotto, sale quanto basta; uno che resta in vista non si muove.
 */
internal suspend fun LazyListState.keepInView(bottom: Float) {
    var at = bottom
    withTimeoutOrNull(KEEP_MS) {
        snapshotFlow { layoutInfo.viewportSize.height }.collect { h -> if (h > 0 && at > h) at -= scrollBy(at - h) }
    }
}

/** Dopo ogni citazione il campo prende il cursore, in fondo alla bozza: sul telefono si apre la tastiera (app-cita-cursore-28-12). */
@Composable
internal fun QuoteTakesField(draft: QuoteDraft?, field: TextFieldState, focus: FocusRequester) {
    val n = draft?.added ?: return
    val seen = remember(draft) { intArrayOf(n) }
    LaunchedEffect(draft, n) {
        if (n == seen[0]) return@LaunchedEffect
        seen[0] = n
        field.edit { placeCursorAtEnd() }
        runCatching { focus.requestFocus() }
    }
}

private val HM = DateTimeFormatter.ofPattern("HH:mm")

/** I pezzi citati sopra il campo: la riga a sinistra, l'ora della risposta, il testo in tre righe al più e la × per toglierlo. */
@Composable
internal fun QuoteChips(draft: QuoteDraft) {
    if (draft.items.isEmpty()) return
    Column(Modifier.fillMaxWidth().testTag("citazioni"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        draft.items.forEach { q ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(SubShape).border(1.dp, V3.S3, SubShape).testTag("citazione-${q.id}"),
                verticalAlignment = Alignment.Top,
            ) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(V3.Tx3))
                Column(Modifier.weight(1f).padding(start = 10.dp, top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    q.at?.let { t -> Text(stringResource(R.string.quote_from, HM.format(Instant.ofEpochSecond(t).atZone(ZoneId.systemDefault()))), style = V3.Meter) }
                    Text(q.text, style = V3.Small.copy(color = V3.Tx), maxLines = 3, overflow = TextOverflow.Clip)
                }
                IconButton(onClick = { draft.remove(q.id) }, modifier = Modifier.size(40.dp).handCursor().testTag("citazione-togli-${q.id}")) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.quote_remove), tint = V3.Tx2, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
