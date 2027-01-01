package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class DayArticleTest {
    @Test fun onlyTheEighthAndTheEleventhLoseTheVowel() {
        assertEquals(listOf(8, 11), (1..31).filter { DayArticle.il(it) == "l'" })
        assertEquals("il ", DayArticle.il(18))
    }
}
