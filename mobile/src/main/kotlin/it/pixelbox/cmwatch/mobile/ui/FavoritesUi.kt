package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.contract.Favorite
import it.pixelbox.cmwatch.contract.FavoriteChild
import it.pixelbox.cmwatch.contract.State
import kotlinx.coroutines.flow.first
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Favorites
import kotlinx.coroutines.launch

/**
 * app-preferiti-12-12: quello che i preferiti chiedono all'app, messo nel contesto da MainActivity (gemello di favContext.ts). Aggiungere
 * e togliere partono subito, con l'Annulla di 5 s che fa il contrario; [tap] esegue un [Favorites.Tap] (entra, riprende, lancia);
 * [newPratica] è `project_new`, null se il relay non lo sa fare.
 */
class FavActions(
    val add: (path: String, group: Boolean, name: String) -> Unit,
    val remove: (path: String, name: String, group: Boolean) -> Unit,
    val tap: (Favorites.Tap) -> Unit,
    val newPratica: (suspend (parent: String, name: String, first: String, confirm: Boolean) -> CmdResult?)? = null,
    /** Contratto 1.177 (app-ospite-12-12): «Condividi con accesso limitato» sulla cartella; null fuori dall'app. */
    val share: ((path: String) -> Unit)? = null,
    /** Le stelle toccate che il PC non ha ancora confermato. */
    val marks: FavMarks = FavMarks(),
)

/**
 * app-lancia-tocchi-28-12: lo stato nuovo arriva dal PC dopo diversi secondi; intanto la stella mostra quello che si è chiesto. Il segno se ne
 * va quando lo stato lo conferma, oppure subito se il comando è rifiutato o non parte: allora la stella torna com'era.
 */
class FavMarks {
    private class Mark(val on: Boolean)
    private val marks = androidx.compose.runtime.mutableStateMapOf<String, Mark>()

    fun isOn(st: State, path: String): Boolean = marks[path]?.on ?: Favorites.isFav(st, path)

    suspend fun follow(path: String, on: Boolean, states: kotlinx.coroutines.flow.Flow<State?>, send: suspend () -> Boolean) {
        val mine = Mark(on)
        marks[path] = mine
        try {
            if (send()) kotlinx.coroutines.withTimeoutOrNull(30_000) { states.first { Favorites.isFav(it, path) == on } }
        } finally {
            // Un tocco più recente sulla stessa stella ha già messo il suo segno: quello resta.
            if (marks[path] === mine) marks.remove(path)
        }
    }
}

/** Null fuori dall'app (i golden, le anteprime): allora le voci non fanno niente. */
val LocalFavActions = staticCompositionLocalOf<FavActions?> { null }

internal val FavGold = Color(0xFFF4C86A)

/** La stellina accanto alla testata di Sessioni (Franz 12/12 07:49): scorre fino alla sezione Preferiti. */
@Composable
internal fun FavJumpStar(onClick: () -> Unit) {
    val label = stringResource(R.string.fav_jump)
    Box(
        Modifier.size(36.dp).clip(CircleShape).handCursor().clickable(onClick = onClick).semantics { contentDescription = label }.testTag("home-sessioni-stella"),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Star, null, tint = FavGold, modifier = Modifier.size(18.dp)) }
}

/**
 * app-preferiti-12-12 (Franz 12/12 07:37: «inseriamo all'interno di sessioni, in coda, una sezione preferiti in cui compaiono l'elenco
 * delle sessioni aggiunte ai preferiti»): la sezione in coda a Sessioni, gemella di FavSection.svelte. Le voci nell'ordine d'aggiunta;
 * un'aperta col pallino della sua sessione, un gruppo con la cartella e il numero di pratiche, una sparita attenuata. Il tocco fa quello
 * che dice [Favorites.tapOf]; un gruppo apre [FavGroupSheet]. Tenendo premuto il menu della voce: Riprendi o Apri, Nuova sessione, Togli.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FavSection(st: State, modifier: Modifier = Modifier) {
    val list = Favorites.favoritesOf(st)
    if (list.isEmpty()) return
    val acts = LocalFavActions.current
    var group by remember { mutableStateOf<Favorite?>(null) }
    var menu by remember { mutableStateOf<Favorite?>(null) }
    Column(modifier.fillMaxWidth().testTag("home-preferiti"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Star, null, tint = FavGold, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.home_favorites).uppercase(), style = V3.Small.copy(fontSize = 12.5.sp, letterSpacing = 1.1.sp, color = V3.Tx3))
            Text(list.size.toString(), style = V3.Small.copy(fontSize = 12.5.sp, color = V3.Tx3), modifier = Modifier.padding(start = 6.dp))
        }
        V3List {
            list.forEachIndexed { i, f ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(V3.Line))
                val tap: () -> Unit = { when (val t = Favorites.tapOf(st, f)) { Favorites.Tap.Group -> group = f; Favorites.Tap.Missing -> Unit; else -> acts?.tap?.invoke(t) } }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).combinedClickable(onClick = tap, onLongClick = { menu = f }).testTag("preferito")
                        .padding(top = 8.dp, bottom = 8.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(V3.Rail), contentAlignment = Alignment.Center) {
                        val s = if (f.open && !f.group) st.sessions.firstOrNull { x -> x.name == f.session } else null
                        if (s != null) SessionBadge(s, 24.dp)
                        else Icon(Icons.Outlined.Folder, null, tint = if (f.group) FavGold else V3.Tx2, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(f.name, style = V3.Name.copy(color = if (f.missing == true) V3.Tx3 else V3.Tx))
                        favLine(st, f)?.let { l -> Text(l, style = V3.Small) }
                    }
                    if (f.group) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = V3.Tx3, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
    group?.let { g -> FavGroupSheet(st, g) { group = null } }
    menu?.let { m -> FavMenu(st, m) { menu = null } }
}

@Composable
private fun favLine(st: State, f: Favorite): String? = when {
    f.missing == true -> stringResource(R.string.fav_missing)
    f.group -> f.children.orEmpty().size.let { n -> pluralStringResource(R.plurals.fav_pratiche, n, n) }
    else -> {
        val s = if (f.open) st.sessions.firstOrNull { x -> x.name == f.session } else null
        if (s == null) stringResource(R.string.fav_closed)
        else if (s.state == it.pixelbox.cmwatch.contract.SessionState.BUSY) stringResource(R.string.fav_working) else null
    }
}

/** Il menu della voce (bozza togli.png): Riprendi o Apri, Nuova sessione dove non è aperta, e in fondo, in rosso, Togli dai preferiti. */
@Composable
private fun FavMenu(st: State, f: Favorite, onDismiss: () -> Unit) {
    val acts = LocalFavActions.current
    val tp = Favorites.tapOf(st, f)
    val entries = buildList {
        if (tp is Favorites.Tap.Reopen || tp is Favorites.Tap.Open || tp is Favorites.Tap.Launch) add(
            MenuEntry(Icons.Outlined.PlayArrow, stringResource(if (tp is Favorites.Tap.Reopen) R.string.fav_resume else R.string.fav_open), stringResource(R.string.fav_resume_sub)) { acts?.tap?.invoke(tp) },
        )
        if (tp is Favorites.Tap.Reopen || tp is Favorites.Tap.Launch) add(
            MenuEntry(Icons.Outlined.Add, stringResource(R.string.fav_new), stringResource(R.string.fav_new_sub)) { acts?.tap?.invoke(Favorites.Tap.Launch(f.path, f.name)) },
        )
        // Contratto 1.177: solo coi relay che lo sanno fare, e mai su una cartella sparita.
        if ("share_create" in st.ops.orEmpty() && f.missing != true) acts?.share?.let { go -> add(
            MenuEntry(Icons.Outlined.QrCode2, stringResource(R.string.acl_menu), stringResource(R.string.acl_menu_sub)) { go(f.path) },
        ) }
    }
    val remove = MenuEntry(Icons.Outlined.StarOutline, stringResource(R.string.fav_remove), stringResource(R.string.fav_remove_sub), destructive = true) { acts?.remove?.invoke(f.path, f.name, f.group) }
    MenuPanel(onDismiss = onDismiss, entries = entries, footer = remove, tag = "preferito-menu", origin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)) {
        Column(Modifier.weight(1f)) {
            Text(f.name, style = MaterialTheme.typography.titleMedium, color = Cm.text, maxLines = 1)
            Text(f.path.split('/').takeLast(2).joinToString("/"), style = V3.Small, maxLines = 1)
        }
    }
}

/**
 * app-preferiti-12-12 (bozza gruppo-b-foglio.png, scelta da Franz il 12/12 alle 07:37): il foglio dal basso di un gruppo, gemello di
 * FavGroupSheet.svelte. In testa nome, percorso e numero di pratiche; la ricerca; le sottocartelle dalla più recente (l'ordine del relay),
 * aperta col pallino della sessione; in fondo «Nuova pratica», che crea la cartella nel gruppo (`project_new`, prima il percorso da
 * confermare) e la lancia.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun FavGroupSheet(st: State, fav: Favorite, onDismiss: () -> Unit) {
    val acts = LocalFavActions.current
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = Modifier.testTag("preferiti-gruppo")) {
        FavGroupBody(st, fav, acts, onDismiss)
    }
}

/** Il contenuto del foglio, senza la finestra: lo usano il foglio e il golden. */
@Composable
internal fun FavGroupBody(st: State, fav: Favorite, acts: FavActions?, onDismiss: () -> Unit, startQuery: String = "") {
    var q by rememberSaveable(fav.path) { mutableStateOf(startQuery) }
    var making by rememberSaveable(fav.path) { mutableStateOf(false) }
    val rel = fav.path.split('/').takeLast(2).joinToString("/")
    val all = fav.children.orEmpty()
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Folder, null, tint = FavGold, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(fav.name, style = V3.Name.copy(fontSize = 18.sp))
                Text("$rel · " + pluralStringResource(R.plurals.fav_pratiche, all.size, all.size), style = V3.Small)
            }
        }
        if (!making) {
            OutlinedTextField(
                q, { q = it }, singleLine = true, placeholder = { Text(stringResource(R.string.fav_search)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = V3.Tx2) }, shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("preferiti-cerca"),
            )
            Spacer(Modifier.height(6.dp))
            val kids = Favorites.filterChildren(all, q)
            if (kids.isEmpty()) Text(stringResource(R.string.fav_no_match), style = V3.Small, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(kids, key = { it.path }) { c -> FavChildRow(st, c) { t -> onDismiss(); acts?.tap?.invoke(t) } }
            }
            if (acts?.newPratica != null && st.ops?.contains("project_new") == true) Button(
                onClick = { making = true }, colors = ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(52.dp).testTag("preferiti-nuova-pratica"),
            ) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.fav_new_pratica))
            }
        } else NewPraticaForm(fav, rel, q, acts, onDone = onDismiss) { making = false }
    }
}

@Composable
private fun FavChildRow(st: State, c: FavoriteChild, onTap: (Favorites.Tap) -> Unit) {
    val s = if (c.open) st.sessions.firstOrNull { x -> x.name == c.session } else null
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).handCursor().clickable { onTap(Favorites.tapOf(st, c)) }.padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (s != null) SessionBadge(s, 22.dp) else Icon(Icons.Outlined.Folder, null, tint = V3.Tx2, modifier = Modifier.size(22.dp))
        Text(c.name, style = V3.Body, modifier = Modifier.weight(1f))
        if (c.open) Text(stringResource(R.string.fav_working), style = V3.Small)
    }
}

/** «Nuova pratica»: nome e primo messaggio; il primo tocco chiede al PC il percorso, il secondo crea e lancia (come in Lancia). */
@Composable
private fun NewPraticaForm(fav: Favorite, rel: String, typed: String, acts: FavActions?, onDone: () -> Unit, onBack: () -> Unit) {
    var name by rememberSaveable(fav.path) { mutableStateOf(typed.trim().lowercase().replace(Regex("\\s+"), "-")) }
    var first by rememberSaveable(fav.path) { mutableStateOf("") }
    var confirmPath by remember { mutableStateOf<String?>(null) }
    var refusal by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ok = Regex("^[a-z0-9][a-z0-9._-]{0,63}$").matches(name.trim()) && fav.children.orEmpty().none { it.name == name.trim() }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(name, { name = it; confirmPath = null }, singleLine = true, label = { Text(stringResource(R.string.fav_new_name)) }, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().testTag("preferiti-nome"))
        Text((confirmPath ?: "$rel/${name.trim().ifEmpty { "…" }}") + " · " + stringResource(R.string.fav_new_hint), style = MonoSmall.copy(color = V3.Tx2, fontSize = 12.5.sp))
        OutlinedTextField(first, { first = it }, minLines = 3, label = { Text(stringResource(R.string.fav_new_first)) }, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
        refusal?.let { r -> Text(r, style = V3.Small.copy(color = V3.Red)) }
        Button(
            onClick = {
                val create = acts?.newPratica ?: return@Button
                busy = true; refusal = null
                scope.launch {
                    val r = create(fav.path, name.trim(), first.trim(), confirmPath != null)
                    busy = false
                    val path = r?.let { res -> it.pixelbox.cmwatch.rules.NewProject.confirmPath(res.text) }
                    when {
                        r == null -> Unit
                        path != null -> confirmPath = path
                        !r.ok -> { refusal = r.text; confirmPath = null }
                        else -> onDone()
                    }
                }
            },
            enabled = ok && !busy, colors = ButtonDefaults.buttonColors(containerColor = Cm.primary, contentColor = Cm.onPrimary),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(stringResource(if (confirmPath == null) R.string.fav_new_go else R.string.fav_new_create)) }
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.cancel), color = Cm.actionIcon) }
    }
}
