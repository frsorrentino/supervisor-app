package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-note-31-12: il testo di una nota è Markdown; qui come si legge nell'elenco e come si cambia dal foglio. */
class NoteTextTest {
    private val caldaia = "# Caldaia\n\nFa rumore quando parte l'acqua calda.\n\n- [x] Foto della targhetta\n- [ ] Chiamare il tecnico"

    @Test fun theTitleIsTheHeadingOrTheFirstLine() {
        assertEquals("Caldaia", NoteText.title(caldaia))
        assertEquals("Comprare il pane", NoteText.title("\n\nComprare il pane\ne i limoni"))
        assertEquals("Pane", NoteText.title("- [ ] Pane\n- [ ] Limoni"))
        assertEquals("", NoteText.title("![](allegati/7f3a9c21/foto.jpg)"))
        assertEquals("", NoteText.title(" \n "))
    }

    @Test fun thePreviewIsWhatComesAfterTheTitleWithoutMarks() {
        assertEquals("Fa rumore quando parte l'acqua calda. Foto della targhetta, Chiamare il tecnico", NoteText.preview(caldaia))
        assertEquals("e i limoni", NoteText.preview("Comprare il pane\ne i limoni"))
        assertEquals("Pane, limoni", NoteText.preview("# Spesa\n\n- Pane\n- limoni\n![](allegati/7f3a9c21/a.jpg)"))
        assertEquals("", NoteText.preview("Una riga sola"))
    }

    @Test fun titleAndBodyGoBackTogetherWithoutLosingACharacter() {
        for (t in listOf(caldaia, "# Solo titolo", "# Attaccato\ncorpo", "senza titolo\n\ncorpo", "", "\n\n# Dopo due righe\n\n\ncorpo\n", "#nontitolo", "# \nx", "## Sotto\nx"))
            assertEquals(t, NoteText.split(t).join())
        assertEquals("Caldaia", NoteText.split(caldaia).title)
        assertTrue(NoteText.split(caldaia).body.startsWith("Fa rumore"))
        assertEquals("", NoteText.split("senza titolo").title)
    }

    @Test fun writingATitleOnANoteWithoutOneAndTakingItAway() {
        assertEquals("# Spesa\n\nPane", NoteText.split("Pane").copy(title = "Spesa").join())
        assertEquals("Fa freddo", NoteText.split("# Caldaia\n\nFa freddo").copy(title = "").join())
        // Un a capo nel titolo lo spezzerebbe in due righe: resta una riga.
        assertEquals("# Due parole\n\nPane", NoteText.split("Pane").copy(title = "Due\nparole").join())
    }

    @Test fun aTitleOnTheSamePageOfABodyThatStartsWithAHeading() {
        // Senza titolo, un corpo che comincia per «# » è il titolo: alla rilettura è lo stesso testo, niente si perde.
        assertEquals("# A\n\n# B", NoteText.split("# A\n\n# B").join())
    }

    @Test fun theImagesOfANoteAreItsOwn() {
        assertEquals(listOf("foto uno.jpg", "b.png"), NoteText.images("Prima\n![](allegati/7f3a9c21/foto%20uno.jpg)\n\n![targa](allegati/7f3a9c21/b.png)\nDopo"))
        assertEquals("un'immagine di internet resta testo", emptyList<String>(), NoteText.images("![](https://example.org/a.jpg)"))
    }

    @Test fun whatArrivesFromShare() {
        assertEquals("Comprare il pane" to null, NoteText.shared(null, "Comprare il pane"))
        assertEquals("# Una pagina" to "https://example.org/a", NoteText.shared("Una pagina", "https://example.org/a"))
        assertEquals("# example.org" to "https://www.example.org/a", NoteText.shared(null, " https://www.example.org/a "))
        assertEquals("Guarda https://example.org/a." to "https://example.org/a", NoteText.shared(null, "Guarda https://example.org/a."))
        assertEquals("due https://a.example https://b.example" to null, NoteText.shared("", "due https://a.example https://b.example"))
        assertEquals("il titolo già scritto non si ripete", "Ricetta\nuova" to null, NoteText.shared("Ricetta", "Ricetta\nuova"))
        assertEquals("" to null, NoteText.shared(null, null))
        val lungo = "https://example.org/" + "a".repeat(3000)
        assertEquals("un indirizzo troppo lungo resta nel testo", lungo to null, NoteText.shared(null, lungo))
    }

    @Test fun theSecondNoteHasItsOwnTitle() {
        assertEquals("# Caldaia (dal Pixel)\n\nx", NoteText.copyTitle("# Caldaia\n\nx", "dal Pixel"))
        assertEquals("# Dal Pixel\n\nsenza titolo", NoteText.copyTitle("senza titolo", "dal Pixel"))
    }

    @Test fun searchFindsEveryWordAnywhereWithoutAccentsOrCase() {
        assertTrue(NoteText.matches(caldaia, listOf("casa"), "TECNICO acqua"))
        assertTrue(NoteText.matches("Perché no", emptyList(), "perche"))
        assertTrue(NoteText.matches(caldaia, listOf("casa"), "cas"))
        assertFalse(NoteText.matches(caldaia, emptyList(), "tecnico gatto"))
        assertTrue("una ricerca vuota trova tutto", NoteText.matches(caldaia, emptyList(), "  "))
    }

    @Test fun whereTheSearchedWordsAre() {
        assertEquals(listOf(0 until 6), NoteText.found("Perché no", "perche"))
        assertEquals(listOf(0 until 2, 8 until 10), NoteText.found("la casa la", "la"))
        assertEquals(listOf(0 until 2, 3 until 7), NoteText.found("la casa", "casa la"))
        assertEquals(emptyList<IntRange>(), NoteText.found("Caldaia", " "))
    }

    @Test fun aNoteFoundShowsTheWordsThatWereSearched() {
        val lunga = "# Lavori\n\n" + "parola ".repeat(30) + "il rubinetto della cucina perde"
        val s = NoteText.snippet(lunga, "rubinetto")
        assertTrue(s, s.startsWith("parola") && s.indexOf("rubinetto") in 1..30)
        assertEquals("vicina all'inizio non si taglia niente", NoteText.preview(caldaia), NoteText.snippet(caldaia, "rumore"))
        assertEquals("trovata nel titolo", NoteText.preview(caldaia), NoteText.snippet(caldaia, "caldaia"))
    }

    @Test fun aLinkIsReadFromTheAddress() {
        assertEquals("preventivo-caldaia.pdf", NoteText.linkName("file:///home/user/Documenti/preventivo-caldaia.pdf"))
        assertEquals("example.org", NoteText.linkName("https://www.example.org/a/b?c=1"))
        assertEquals("un file.pdf", NoteText.linkName("file:///tmp/un%20file.pdf"))
        assertNull(NoteText.linkName(null)); assertNull(NoteText.linkName(" "))
    }
}
