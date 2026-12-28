package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Favorite
import it.pixelbox.cmwatch.contract.FavoriteChild
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State

/**
 * app-preferiti-12-12 (Franz 11/12 21:48 e 12/12 07:37): i preferiti in coda a «Sessioni». Qui le regole, gemelle di web/src/lib/favorites.ts:
 * quali voci ci sono, cosa fa il tocco, la ricerca nel foglio del gruppo, la cartella madre da offrire nel menu della sessione. Le schermate
 * le usano e basta. Contratto 1.176: `state.favorites`, op `fav_add` e `fav_remove`.
 */
object Favorites {
    /** Il relay sa dei preferiti: senza, niente sezione, voci di menu né stella. */
    fun canFav(st: State?): Boolean = st?.ops?.contains("fav_add") == true

    /** Le voci nell'ordine d'aggiunta; il campo assente vale elenco vuoto. */
    fun favoritesOf(st: State?): List<Favorite> = if (canFav(st)) st?.favorites.orEmpty() else emptyList()

    fun isFav(st: State?, path: String): Boolean = favoritesOf(st).any { it.path == path }

    /** `sessions[].project` è relativo alla radice del workspace, `path` è assoluto: combaciano su un confine di cartella. */
    fun sameFolder(path: String, project: String): Boolean = project.isNotEmpty() && (path == project || path.endsWith("/$project"))

    sealed interface Tap {
        data class Open(val session: String) : Tap
        data class Reopen(val session: String) : Tap
        data class Launch(val path: String, val name: String) : Tap
        data object Group : Tap
        data object Missing : Tap
    }

    /** Il tocco su una voce: sparita niente; un gruppo apre sempre il foglio; aperta entra; chiusa riprende la più recente sulla stessa cartella, o lancia. */
    fun tapOf(st: State, item: Favorite): Tap = when {
        item.missing == true -> Tap.Missing
        item.group -> Tap.Group
        else -> tapOf(st, FavoriteChild(item.path, item.name, item.open, item.session))
    }

    /** Il tocco su un figlio di un gruppo (o sulla parte comune di una voce). */
    fun tapOf(st: State, item: FavoriteChild): Tap {
        val open = item.session
        if (item.open && open != null) return Tap.Open(open)
        if (st.ops?.contains("reopen") == true) {
            st.sessions.filter { it.state == SessionState.GONE && sameFolder(item.path, it.project) }.maxByOrNull { it.since }?.let { return Tap.Reopen(it.name) }
        }
        return Tap.Launch(item.path, item.name)
    }

    /** La ricerca nel foglio del gruppo: sottostringa senza maiuscole, l'ordine del relay (dal più recente) resta. */
    fun filterChildren(children: List<FavoriteChild>, q: String): List<FavoriteChild> {
        val n = q.trim().lowercase()
        return if (n.isEmpty()) children else children.filter { n in it.name.lowercase() }
    }

    private fun bare(p: String) = p.trimEnd('/')
    private fun dirname(p: String) = bare(p).substringBeforeLast('/', "")

    /**
     * «Aggiungi <madre> ai preferiti»: la cartella che contiene `path`, come gruppo. Non una cartella madre del PC (`project_parents`, es.
     * personali), non la loro radice comune, non una già preferita come gruppo.
     */
    fun parentOffer(st: State, path: String): String? {
        val parent = dirname(path)
        if (parent.isEmpty() || parent == bare(path)) return null
        val roots = st.projectParents.orEmpty().map(::bare)
        if (parent in roots || roots.any { dirname(it) == parent }) return null
        if (favoritesOf(st).any { it.group && it.path == parent }) return null
        return parent
    }

    /** Il percorso assoluto di una sessione, per le voci del menu: dai progetti, dai preferiti (anche i figli dei gruppi) o dalle cartelle madri; null se non si sa. */
    fun sessionPath(st: State, s: Session): String? {
        st.projects.firstOrNull { sameFolder(it.path, s.project) }?.let { return it.path }
        for (f in favoritesOf(st)) {
            if (sameFolder(f.path, s.project)) return f.path
            f.children.orEmpty().firstOrNull { sameFolder(it.path, s.project) }?.let { return it.path }
        }
        return fromParents(st, s.project)
    }

    /**
     * Lo stato può arrivare senza progetti (il tetto del relay): `project` è relativo alla radice del workspace, e una cartella madre che
     * finisce con i suoi primi pezzi dice dov'è quella radice. La madre stessa non è un progetto.
     */
    private fun fromParents(st: State, project: String): String? {
        val parts = project.split('/')
        for (root in st.projectParents.orEmpty().map(::bare)) for (n in parts.size - 1 downTo 1) {
            val head = parts.take(n).joinToString("/")
            if (sameFolder(root, head)) return root + project.substring(head.length)
        }
        return null
    }
}
