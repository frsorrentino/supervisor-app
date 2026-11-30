package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-apertura-master-scatti-26-11: un dito sulla chat mentre la risposta esce ferma l'inseguimento del fondo al primo gesto. */
class ChatFollowTest {
    @Test fun followsWhenFreeAndThereIsMoreBelow() = assertTrue(ChatFollow.chase(follow = true, below = true, items = 3, scrolling = false, touching = false))

    @Test fun aFingerOnTheListStopsTheChaseAtOnce() =
        assertFalse("il dito appoggiato, prima ancora del trascinamento", ChatFollow.chase(follow = true, below = true, items = 3, scrolling = false, touching = true))

    @Test fun neverDuringAScroll() = assertFalse(ChatFollow.chase(follow = true, below = true, items = 3, scrolling = true, touching = false))

    // app-scroll-master-lavoro-27-11: la chat riletta non si sposta per portare in vista qualcosa.
    @Test fun readingHoldsEveryBringIntoView() {
        assertTrue("non segue il fondo", ChatFollow.holdBringIntoView(follow = false, atEnd = false, touching = false, flinging = false, sinceTapMs = 5_000))
        assertTrue("segue ma non è in fondo", ChatFollow.holdBringIntoView(follow = true, atEnd = false, touching = false, flinging = false, sinceTapMs = 5_000))
        assertTrue("dito giù anche in fondo", ChatFollow.holdBringIntoView(follow = true, atEnd = true, touching = true, flinging = false, sinceTapMs = 5_000))
        assertTrue("slancio in corso", ChatFollow.holdBringIntoView(follow = true, atEnd = true, touching = false, flinging = true, sinceTapMs = 5_000))
    }

    @Test fun atTheEndOrRightAfterATapItPasses() {
        assertFalse("in fondo, ferma", ChatFollow.holdBringIntoView(follow = true, atEnd = true, touching = false, flinging = false, sinceTapMs = 5_000))
        assertFalse("un tasto toccato nella risposta", ChatFollow.holdBringIntoView(follow = false, atEnd = false, touching = false, flinging = false, sinceTapMs = 200))
    }

    @Test fun releasedAboveTheBottomItStaysWhereTheFingerLeftIt() {
        assertFalse(ChatFollow.afterRelease(atEnd = false))
        assertTrue(ChatFollow.afterRelease(atEnd = true))
    }

    // app-chat-parte-dalla-fine-30-11: a lista ferma il fondo si lascia solo per un gesto vero.
    @Test fun ourScrollStoppingWhileAnEntryStillGrowsKeepsFollowing() {
        assertTrue("uno scorrimento nostro, una voce che cresce ancora", ChatFollow.afterStop(follow = true, atEnd = false, byUser = false))
        assertFalse("il dito o la rotella sopra il fondo", ChatFollow.afterStop(follow = true, atEnd = false, byUser = true))
        assertTrue("in fondo si torna a seguire", ChatFollow.afterStop(follow = false, atEnd = true, byUser = true))
        assertFalse("chi rileggeva resta dov'è", ChatFollow.afterStop(follow = false, atEnd = false, byUser = false))
    }
}
