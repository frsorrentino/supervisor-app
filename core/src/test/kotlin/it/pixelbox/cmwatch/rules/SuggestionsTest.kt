package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.State
import it.pixelbox.cmwatch.contract.Suggestion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Gli stessi casi di suggestions.test.ts (contratto 1.84, scheda A). */
class SuggestionsTest {
    private fun sg(id: String, at: Long, exp: Long? = null) = Suggestion(id, "cleanup", "k-$id", id, "p $id", at, exp)
    private fun st(xs: List<Suggestion>?) = State(v = 1, ts = 100, host = "pc", sessions = emptyList(), suggestions = xs)

    @Test fun threeAtMostNewestFirst() {
        val v = Suggestions.visible(st(listOf(sg("a", 10), sg("b", 40), sg("c", 30), sg("d", 20), sg("e", 50, 90), sg("f", 60))), setOf("f"), 100)
        assertEquals(listOf("b", "c", "d"), v.shown.map { it.id })
        assertEquals(4, v.total)
        assertEquals(Suggestions.Visible(emptyList(), 0), Suggestions.visible(st(null), emptySet(), 100))
    }

    @Test fun knownKinds() {
        assertEquals(13, Suggestions.KINDS.size)
        // Contratto 1.172: le note «Heads up» hanno il loro nome, «Avviso di Claude Code», non il neutro.
        assertEquals(true, Suggestions.known("heads_up"))
        // Contratto 1.94: le note di claude-observe di un plugin, nella fixture dopo l'attesa esterna.
        assertEquals(true, Suggestions.known("observe"))
        assertEquals("observe:chrome-bridge:2026-W38", ContractJson.decodeState(it.pixelbox.cmwatch.Fixtures.stateStale).suggestions!!.single { it.kind == "observe" }.key)
        assertEquals(true, Suggestions.known("unsaved"))
        assertEquals(false, Suggestions.known("zzz"))
    }

    // Contratto 1.88: la coda per rank (assente o fuori 0-9 = 5), poi dalla più recente; al massimo due dello stesso tipo.
    private fun q(id: String, rank: Int?, at: Long, kind: String = "cleanup", options: List<String>? = null) = Suggestion(id, kind, "k-$id", id, at = at, rank = rank, options = options)

    @Test fun rankBeforeAt() {
        val v = Suggestions.visible(st(listOf(q("a", 6, 50), q("b", 2, 10, "idea"), q("c", 4, 40, "unsaved"), q("d", null, 60, "waiting"))), emptySet(), 0)
        assertEquals(listOf("b", "c", "d"), v.shown.map { it.id })
        assertEquals(4, v.total)
    }

    @Test fun missingRankIsFive() {
        val v = Suggestions.visible(st(listOf(q("a", 6, 90, "idea"), q("x", 12, 80, "waiting"), q("d", null, 60, "unsaved"), q("c", 4, 10, "choice"))), emptySet(), 0)
        assertEquals(listOf("c", "x", "d"), v.shown.map { it.id })
    }

    @Test fun atMostTwoOfAKind() {
        val v = Suggestions.visible(st(listOf(q("u1", 4, 30, "unsaved"), q("u2", 4, 20, "unsaved"), q("u3", 4, 10, "unsaved"), q("i", 6, 5, "idea"))), emptySet(), 0)
        assertEquals(listOf("u1", "u2", "i"), v.shown.map { it.id })
        assertEquals(4, v.total)
    }

    @Test fun fillsWhenOnlyOneKind() {
        val v = Suggestions.visible(st((1..5).map { q("u$it", 4, 100L - it, "unsaved") }), emptySet(), 0)
        assertEquals(listOf("u1", "u2", "u3"), v.shown.map { it.id })
        assertEquals(5, v.total)
    }

    @Test fun optionsOnlyForChoice() {
        assertEquals(listOf("A", "B"), Suggestions.options(q("c", 2, 0, "choice", listOf("A", "B"))))
        assertEquals(emptyList<String>(), Suggestions.options(q("c", 2, 0, "choice", listOf("A"))))
        assertEquals(emptyList<String>(), Suggestions.options(q("c", 2, 0, "choice", listOf("A", "B", "C", "D", "E"))))
        assertEquals(emptyList<String>(), Suggestions.options(q("i", 2, 0, "idea", listOf("A", "B"))))
    }

    // app-suggerimento-scelta-24-12 (22/12: accettata senza opzione, nel prompt restava {choice}): Accetta su una scelta manda l'opzione
    // selezionata; senza, o se non è fra le sue, non manda niente. Sulle altre voci resta accept.
    @Test fun acceptOnAChoiceNeedsItsOption() {
        val c = q("c", 2, 0, "choice", listOf("A", "B"))
        assertNull(Suggestions.accept(c, null))
        assertNull(Suggestions.accept(c, "Z"))
        assertEquals(Suggestions.Accept("choose", "B"), Suggestions.accept(c, "B"))
        assertNull(Suggestions.accept(q("c", 2, 0, "choice"), null))
        assertNull(Suggestions.accept(q("c", 2, 0, "choice", listOf("A")), "A"))
        assertEquals(Suggestions.Accept("accept", null), Suggestions.accept(q("i", 2, 0, "idea"), null))
    }

    // app-avvisi-posizione-02-12, proposta B: la fascia in cima alla home apre la voce toccata, altrimenti la prima.
    @Test fun bandOpensTheTappedOneOrTheFirst() {
        val v = Suggestions.visible(st(listOf(q("a", 2, 30), q("b", 4, 20, "idea"), q("c", 6, 10, "waiting"))), emptySet(), 0)
        assertEquals("a", Suggestions.bandOpen(v, null))
        assertEquals("b", Suggestions.bandOpen(v, "b"))
        // La voce toccata non c'è più (risposta da un altro dispositivo, scaduta): si apre la prima.
        assertEquals("a", Suggestions.bandOpen(v, "andata"))
        assertEquals(null, Suggestions.bandOpen(Suggestions.visible(st(null), emptySet(), 0), "a"))
    }

    // app-avvisi-posizione-02-12 (03/12): chiusa, la sottosezione si riapre per un avviso Heads up nuovo, non per un suggerimento nuovo.
    @Test fun bandReopensOnlyForANewHeadsUp() {
        val note = q("n1", 2, 30, Suggestions.HEADS_UP)
        val idea = q("i1", 4, 20, "idea")
        assertEquals(Suggestions.BandSeen(true, setOf("n1")), Suggestions.bandSeen(listOf(note, idea), emptySet()))
        assertEquals(Suggestions.BandSeen(false, setOf("n1")), Suggestions.bandSeen(listOf(note, idea, q("i2", 4, 40, "idea")), setOf("n1")))
        assertEquals(Suggestions.BandSeen(true, setOf("n1", "n2")), Suggestions.bandSeen(listOf(note, q("n2", 2, 50, Suggestions.HEADS_UP)), setOf("n1")))
        // Una nota uscita si dimentica; senza note non si riapre niente.
        assertEquals(Suggestions.BandSeen(false, emptySet()), Suggestions.bandSeen(listOf(idea), setOf("n1")))
    }

    // Il carosello (03/12 11:57): prima gli avvisi Heads up, poi i suggerimenti, ognuno dal più recente; tutta la coda.
    @Test fun carouselPutsHeadsUpFirstThenTheNewest() {
        val xs = listOf(q("i1", 4, 10, "idea"), q("n1", 2, 20, Suggestions.HEADS_UP), q("c1", 5, 40), q("n2", 2, 30, Suggestions.HEADS_UP), q("r1", 6, 50, "recurring"))
        assertEquals(listOf("n2", "n1", "r1", "c1", "i1"), Suggestions.carousel(xs).map { it.id })
        assertEquals(emptyList<String>(), Suggestions.carousel(emptyList()).map { it.id })
    }

    // Contratto 1.172: una nota heads_up dice la sua sessione e il rimedio; le altre voci no, anche con quei campi.
    @Test fun headsUpHasItsSessionAndRemedy() {
        val list = Json.parseToJsonElement(Fixtures.read("suggestion-heads-up.json")).jsonObject.getValue("suggestions").jsonArray
            .map { ContractJson.json.decodeFromJsonElement(Suggestion.serializer(), it) }
        assertEquals(listOf("atlas-shop", "orbit-docs"), list.map { Suggestions.who(it) })
        assertEquals("Ask atlas-shop to review this choice: if a way avoids the risk it takes it, otherwise it says why it keeps it.", Suggestions.remedy(list[0]))
        assertEquals(null, Suggestions.who(list[0].copy(kind = "idea")))
        assertEquals(null, Suggestions.remedy(list[0].copy(kind = "idea")))
        assertEquals(null, Suggestions.remedy(list[0].copy(remedy = "  ")))
        assertEquals("Ask it again", Suggestions.remedy(list[0].copy(remedy = "Ask it\n again")))
        // Nella coda le due note (rank 2) stanno prima di un'idea (rank 4), la più recente in cima.
        val v = Suggestions.visible(st(list + q("i", 4, 1789217099, "idea")), emptySet(), 0)
        assertEquals(listOf("s-022b61c0ad", "s-5211a7ea43", "i"), v.shown.map { it.id })
    }

    // In Bacheca i suggerimenti si aprono da soli coi primi tre; «Altri N» conta il resto.
    @Test fun othersBeyondTheFirstThree() {
        assertEquals(2, Suggestions.others(Suggestions.visible(st((1..5).map { q("u$it", 4, 100L - it, "unsaved") }), emptySet(), 0)))
        assertEquals(0, Suggestions.others(Suggestions.visible(st(listOf(q("a", 2, 3))), emptySet(), 0)))
    }
}
