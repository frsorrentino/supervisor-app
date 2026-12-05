package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-feedback-scelte-05-12: il tasto scelto conferma per circa un secondo, poi la scheda esce animata. Come rispostaScheda.test.ts. */
class RispostaSchedaTest {
    @Test fun theChoiceConfirmsForAboutASecondThenTheCardLeaves() {
        assertEquals(RispostaScheda.Look(1f, 1f, true), RispostaScheda.at(0, "choose", off = false))
        assertEquals(true, RispostaScheda.at(1000, "choose", off = false)?.confirming)
        val mid = RispostaScheda.at(RispostaScheda.CONFIRM_MS + 80, "choose", off = false)!!
        assertEquals(false, mid.confirming)
        assertTrue("trasparenza a metà uscita ${mid.alpha}", mid.alpha > 0.05f && mid.alpha < 0.6f)
        assertTrue("scala a metà uscita ${mid.scale}", mid.scale > 0.96f && mid.scale < 0.99f)
        assertNull(RispostaScheda.at(RispostaScheda.CONFIRM_MS + RispostaScheda.EXIT_MS, "choose", off = false))
    }

    @Test fun theTimesAreTheCheckAndAShortExit() {
        assertEquals(1100L, RispostaScheda.CONFIRM_MS)
        assertEquals(200L, RispostaScheda.EXIT_MS)
    }

    @Test fun acceptAndDiscussConfirmLikeAChoice() {
        assertEquals(true, RispostaScheda.at(900, "accept", off = false)?.confirming)
        assertEquals(true, RispostaScheda.at(900, "discuss", off = false)?.confirming)
    }

    // Scarta ha «Annulla» in basso: niente conferma sul tasto, ma esce lo stesso con l'animazione.
    @Test fun discardLeavesAtOnceButAnimated() {
        assertEquals(false, RispostaScheda.at(0, "discard", off = false)?.confirming)
        assertEquals(false, RispostaScheda.at(0, "never", off = false)?.confirming)
        assertTrue(RispostaScheda.at(100, "discard", off = false)!!.alpha < 0.5f)
        assertNull(RispostaScheda.at(200, "discard", off = false))
    }

    @Test fun withReducedMotionTheCardGoesAtOnce() = assertNull(RispostaScheda.at(0, "choose", off = true))
}
