package it.pixelbox.cmwatch.transport

import org.junit.Assert.assertEquals
import org.junit.Test

/** Contratto 1.177: le rotte del canale di un ospite; gemello di `busRoute` in `web/src/lib/shares.test.ts`. */
class BusRouteTest {
    private val g = "R3Vlc3RJZDAxMjM0NTY3OA"

    @Test fun franzKeepsThePaths() {
        listOf("state", "events", "cmd/c1", "result/c1", "pair/x/ok").forEach { assertEquals(it, BusRoute.of(null, it)) }
    }

    @Test fun aGuestTalksInItsChannel() {
        assertEquals("g/$g/state", BusRoute.of(g, "state"))
        assertEquals("g/$g/events", BusRoute.of(g, "events"))
        assertEquals("g/$g/seen/u1", BusRoute.of(g, "seen/u1"))
        assertEquals("g/$g/share/x/parts/0", BusRoute.of(g, "share/x/parts/0"))
        assertEquals("g/$g/file/x", BusRoute.of(g, "file/x"))
        assertEquals("g/$g/result/c1", BusRoute.of(g, "result/c1"))
        assertEquals("gcmd/$g/c1", BusRoute.of(g, "cmd/c1"))
        assertEquals("pair/abc/ok", BusRoute.of(g, "pair/abc/ok"))
    }
}
