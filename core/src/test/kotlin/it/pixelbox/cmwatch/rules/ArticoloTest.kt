package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** L'articolo davanti al giorno del mese (app-articolo-date-01-01), con gli stessi casi di articolo.test.ts. */
class ArticoloTest {
    @Test fun onlyTheEighthAndTheEleventhLoseTheVowel() {
        assertEquals(listOf(8, 11), (1..31).filter { DayArticle.il(it) == "l'" })
        assertEquals(listOf("l'8/1", "Dell'08/01", "dall'11 gen", "fino all'11/1 alle 9"), listOf("il 8/1", "Del 08/01", "dal 11 gen", "fino al 11/1 alle 9").map(DayArticle::elide))
        for (s in listOf("il 1/1", "il 18/1", "del 28", "dal 7/11", "il 30/08", "al 110", "il 80", "alle 8", "mandato il 9 alle 11", "on 8/1")) assertEquals(s, DayArticle.elide(s))
    }

    private val dated = Regex("""<string name="(\w+)">([^<]*\b(?:il|del|dal|al) %(?:1\$)?[^<]*)</string>""", RegexOption.IGNORE_CASE)
    private fun texts(app: String) = dated.findAll(File("../$app/src/main/res/values/strings.xml").readText()).map { it.groupValues[1] to it.groupValues[2] }
        .filterNot { (_, v) -> Regex("""\b(il|del|dal|al) %(\d\$)?[ds](%%| per cento)""").containsMatchIn(v) }

    /** Una frase nuova con l'articolo davanti a una data passa dalla regola: qui si guarda ogni punto in cui l'app la usa. */
    @Test fun everyDateOfTheAppGoesThroughTheRule() {
        val code = listOf("mobile", "wear").flatMap { a -> File("../$a/src/main/kotlin").walk().filter { it.extension == "kt" }.flatMap { it.readLines() } }
        val names = (texts("mobile") + texts("wear")).map { it.first }.toSet()
        assertTrue("$names", names.containsAll(listOf("expires_on", "night_title", "lavori_until", "scelta_on", "works_from")))
        assertEquals(emptyList<String>(), names.filter { n -> code.any { l -> Regex("""R\.string\.$n\b""").containsMatchIn(l) && "DayArticle.elide(" !in l } })
    }
}
