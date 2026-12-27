package it.pixelbox.cmwatch.transport

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.rules.ChatFeed
import it.pixelbox.cmwatch.rules.LavoriAree
import it.pixelbox.cmwatch.rules.Thumbs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

/** I lavori della demo (app-lavori-per-aree-27-12), dallo stesso file del web: i tre casi, coi file che si aprono. */
class DemoWorksTest {
    private val clock = 1789210800L
    private val tr = FakeTransport(load = { DemoText.dress(Fixtures.read("$it.json")) }, now = { clock })
    private var n = 0
    private suspend fun ask(op: CmdOp, arg: String?) = tr.send(Cmd("w${n++}", op, null, arg, clock, "test"))
    private suspend fun works(s: String) = ContractJson.decodeWorks(ask(CmdOp.WORKS, s).text)

    @Test fun `per aree, sotto i sei e solo coi file`() = runTest {
        assertTrue("works" in tr.state.first().ops.orEmpty())
        val big = works("storefront")
        assertEquals(LavoriAree.Mode.AREAS, LavoriAree.mode(big))
        assertEquals("i conteggi delle aree fanno il totale", big.works.size, big.areas.sumOf { a -> LavoriAree.tally(big, a.name).total })
        val small = works("blog")
        assertEquals(LavoriAree.Mode.FLAT, LavoriAree.mode(small)); assertTrue(small.works.size in 1..5)
        assertEquals(LavoriAree.Mode.FILES, LavoriAree.mode(works("pricing-page")))
        assertEquals(LavoriAree.Mode.NONE, LavoriAree.mode(works("master")))
    }

    @Test fun `ogni file di un lavoro si apre da solo e sta fra quelli della sessione`() = runTest {
        val p = works("storefront")
        val own = ContractJson.decodeResults(ask(CmdOp.RESULTS, "session=storefront").text).groups.flatMap { it.items }
        assertEquals(p.filesTotal, own.size)
        val files = p.works.flatMap { it.files }
        assertTrue(files.isNotEmpty())
        files.forEach { f ->
            assertTrue(f.id, own.any { it.id == f.id })
            assertEquals(f.id, ContractJson.decodeResults(ask(CmdOp.RESULTS, "id=${f.id}").text).groups.single().items.single().id)
        }
        assertFalse(ask(CmdOp.RESULTS, "id=nope").ok)
    }

    /** app-lavori-immagini-27-12: nella demo le caselle dei lavori hanno la loro miniatura. */
    @Test fun `ogni immagine di un lavoro ha la miniatura`() = runTest {
        val pics = works("storefront").works.flatMap { LavoriAree.filesOf(it, all = true).pics }
        assertTrue(pics.isNotEmpty())
        pics.forEach { f -> assertTrue(f.id, ask(CmdOp.THUMB, f.id).let { r -> Thumbs.shown(Thumbs.read(r.ok, r.text)) } is Thumbs.Shown.Image) }
    }

    @Test fun `visto toglie il puntino e cambia works_rev`() = runTest {
        val before = tr.state.first().sessions.first { it.name == "storefront" }.worksRev
        assertNotNull(before)
        val id = works("storefront").works.flatMap { it.files }.first { it.seen == false }.id
        ask(CmdOp.RESULT_SEEN, id)
        assertEquals(true, works("storefront").works.flatMap { it.files }.first { it.id == id }.seen)
        assertNotEquals(before, tr.state.first().sessions.first { it.name == "storefront" }.worksRev)
    }

    @Test fun `apri in chat chiede la pagina a quel momento`() {
        assertEquals("${ChatFeed.PAGE}:at=1789210800", ChatFeed.whereArg(ChatFeed.moment(1789210800)))
        assertEquals("${ChatFeed.PAGE}:around=a1.0", ChatFeed.whereArg("a1.0"))
    }
}
