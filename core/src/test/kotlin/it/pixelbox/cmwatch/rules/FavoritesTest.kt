package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Favorite
import it.pixelbox.cmwatch.contract.FavoriteChild
import it.pixelbox.cmwatch.contract.Project
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.rules.Favorites.Tap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-preferiti-12-12: le regole dei preferiti, gli stessi casi di favorites.test.ts nella web. */
class FavoritesTest {
    private val w = "/home/franz/Desktop/workspaces"
    private val kids = listOf(
        FavoriteChild("$w/personali/pratiche-demo/accordo-lotto-7", "accordo-lotto-7", open = true, session = "accordo-lotto-7"),
        FavoriteChild("$w/personali/pratiche-demo/piano-luci", "piano-luci"),
        FavoriteChild("$w/personali/pratiche-demo/vivaio", "vivaio"),
    )
    private val favs = listOf(
        Favorite("$w/personali/supervisor-app", "supervisor-app", open = true, session = "supervisor-app"),
        Favorite("$w/personali/pratiche-demo", "pratiche-demo", group = true, children = kids),
        Favorite("$w/personali/tema-plasma", "tema-plasma"),
        Favorite("$w/personali/vecchio", "vecchio", missing = true),
    )
    private fun sess(name: String, project: String, state: SessionState, since: Long = 0) = Session(id = name, name = name, account = "personale", project = project, state = state, since = since)
    private fun st(ops: List<String> = listOf("launch", "reopen", "fav_add", "fav_remove"), favorites: List<Favorite>? = favs, sessions: List<Session> = emptyList(), projects: List<Project> = emptyList()) =
        State(v = 1, ts = 0, host = "yoga", sessions = sessions, projects = projects, ops = ops, favorites = favorites, projectParents = listOf("$w/personali/", "$w/pixelfarm/"))

    @Test fun absentFieldMeansEmpty() {
        assertFalse(Favorites.canFav(st(ops = listOf("launch"))))
        assertEquals(emptyList<Favorite>(), Favorites.favoritesOf(st(ops = listOf("launch"))))
        assertTrue(Favorites.canFav(st(favorites = null)))
        assertEquals(emptyList<Favorite>(), Favorites.favoritesOf(st(favorites = null)))
        assertEquals(listOf("supervisor-app", "pratiche-demo", "tema-plasma", "vecchio"), Favorites.favoritesOf(st()).map { it.name })
        assertTrue(Favorites.isFav(st(), "$w/personali/tema-plasma"))
        assertFalse(Favorites.isFav(st(), "$w/personali/altro"))
    }

    @Test fun tapOpen() = assertEquals(Tap.Open("supervisor-app"), Favorites.tapOf(st(), favs[0]))

    @Test fun tapReopenLatestGone() {
        val s = st(sessions = listOf(sess("tema-plasma", "personali/tema-plasma", SessionState.GONE, 100), sess("tema-plasma-2", "personali/tema-plasma", SessionState.GONE, 300)))
        assertEquals(Tap.Reopen("tema-plasma-2"), Favorites.tapOf(s, favs[2]))
    }

    @Test fun reopenOnlySameFolder() {
        val f = Favorite("$w/personali/a-b", "a-b")
        assertEquals(Tap.Launch("$w/personali/a-b", "a-b"), Favorites.tapOf(st(sessions = listOf(sess("b", "b", SessionState.GONE, 100))), f))
        assertTrue(Favorites.sameFolder("$w/personali/a-b", "personali/a-b"))
        assertFalse(Favorites.sameFolder("$w/personali/a-b", "b"))
    }

    @Test fun tapLaunchWithoutReopenOp() {
        val s = st(ops = listOf("launch", "fav_add"), sessions = listOf(sess("tema-plasma", "personali/tema-plasma", SessionState.GONE, 100)))
        assertEquals(Tap.Launch("$w/personali/tema-plasma", "tema-plasma"), Favorites.tapOf(s, favs[2]))
    }

    @Test fun groupAlwaysGroup() {
        assertEquals(Tap.Group, Favorites.tapOf(st(), favs[1]))
        assertEquals(Tap.Group, Favorites.tapOf(st(), favs[1].copy(open = true, session = "pratiche-demo")))
    }

    @Test fun missingNotLaunchable() = assertEquals(Tap.Missing, Favorites.tapOf(st(), favs[3]))

    @Test fun aChildBehavesLikeAnEntry() {
        assertEquals(Tap.Open("accordo-lotto-7"), Favorites.tapOf(st(), kids[0]))
        assertEquals(Tap.Launch("$w/personali/pratiche-demo/vivaio", "vivaio"), Favorites.tapOf(st(), kids[2]))
    }

    @Test fun childrenFilterKeepsOrder() {
        val k = listOf("vivaio", "accordo-lotto-7", "parere-acc").map { FavoriteChild("/x/$it", it) }
        assertEquals(listOf("accordo-lotto-7", "parere-acc"), Favorites.filterChildren(k, "ACC").map { it.name })
        assertEquals(k, Favorites.filterChildren(k, "  "))
    }

    @Test fun parentOfferSkipsRoots() {
        val s = st(favorites = emptyList())
        assertNull(Favorites.parentOffer(s, "$w/personali/tema-plasma"))
        assertEquals("$w/personali/pratiche-demo", Favorites.parentOffer(s, "$w/personali/pratiche-demo/vivaio"))
        assertNull(Favorites.parentOffer(s, "$w/personali"))
    }

    @Test fun parentOfferNullWhenAlreadyGroup() = assertNull(Favorites.parentOffer(st(), "$w/personali/pratiche-demo/vivaio"))

    @Test fun sessionPathFromProjectsOrFavorites() {
        val s = st(projects = listOf(Project("$w/personali/tema-plasma", "tema-plasma", "personale")))
        assertEquals("$w/personali/tema-plasma", Favorites.sessionPath(s, sess("tema-plasma", "personali/tema-plasma", SessionState.IDLE)))
        assertEquals("$w/personali/pratiche-demo/vivaio", Favorites.sessionPath(s, sess("vivaio", "personali/pratiche-demo/vivaio", SessionState.IDLE)))
        assertNull(Favorites.sessionPath(s, sess("x", "altrove/sconosciuta", SessionState.IDLE)))
    }

    /** app-preferiti-elenco-28-12: coi progetti tagliati dallo stato il percorso viene dalle cartelle madri. */
    @Test fun sessionPathFromTheParentFolders() {
        val s = st(favorites = emptyList())
        assertEquals("$w/personali/pratiche-nuove/vivaio", Favorites.sessionPath(s, sess("vivaio", "personali/pratiche-nuove/vivaio", SessionState.IDLE)))
        val due = s.copy(projectParents = listOf("/home/demo/spazi/lavoro/clienti"))
        assertEquals("/home/demo/spazi/lavoro/clienti/atlas.example", Favorites.sessionPath(due, sess("atlas", "lavoro/clienti/atlas.example", SessionState.IDLE)))
        assertNull(Favorites.sessionPath(due, sess("master", "spazi", SessionState.IDLE)))
        assertNull(Favorites.sessionPath(due, sess("madre", "lavoro/clienti", SessionState.IDLE)))
    }
}
