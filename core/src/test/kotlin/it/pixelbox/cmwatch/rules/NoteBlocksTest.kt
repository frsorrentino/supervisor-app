package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.rules.NoteBlocks.Check
import it.pixelbox.cmwatch.rules.NoteBlocks.Image
import it.pixelbox.cmwatch.rules.NoteBlocks.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-note-31-12: il corpo della nota a pezzi — righe, caselle, immagini — e il testo che torna uguale. */
class NoteBlocksTest {
    private val body = "Fa rumore.\nLa pressione è a 1,2.\n\n- [x] Foto della targhetta\n- [ ] Chiamare il tecnico\n\nPassa di mattina.\n![](allegati/7f3a9c21/foto.jpg)"
    private fun doc(s: String) = NoteBlocks.of(s)
    private fun NoteBlocks.Doc.key(i: Int) = blocks[i].key

    @Test fun aBodyInPieces() {
        val b = doc(body).blocks
        assertEquals(listOf("Words", "Check", "Check", "Words", "Image"), b.map { it::class.simpleName })
        assertEquals("Fa rumore.\nLa pressione è a 1,2.\n", (b[0] as Words).text)
        assertTrue((b[1] as Check).done); assertEquals("Foto della targhetta", (b[1] as Check).text); assertFalse((b[2] as Check).done)
        assertEquals("foto.jpg", (b[4] as Image).name)
        assertEquals("ognuno ha la sua chiave", b.size, b.map { it.key }.toSet().size)
    }

    @Test fun thePiecesGiveBackTheSameText() {
        for (t in listOf(body, "", "\n", "\n\n", "- [ ] ", "- [ ]", "* [X] a", "  + [x] rientrata\n", "a\n- [ ] b\n\n\n- [x] c\n\n", "- [y] no", "![](allegati/7f3a9c21/a.jpg)\n![x](allegati/7f3a9c21/b.jpg)\n", "- voce\n1. numero"))
            assertEquals(t, doc(t).text())
    }

    @Test fun tickingABox() {
        val d = doc(body); val on = d.toggle(d.key(2))
        assertEquals(body.replace("[ ]", "[x]"), on.text())
        assertEquals(body, on.toggle(d.key(2)).text())
        assertEquals("il resto del segno non cambia", "  * [ ] a", doc("  * [X] a").let { it.toggle(it.key(0)) }.text())
    }

    @Test fun writingInAPiece() {
        val d = doc(body)
        assertEquals(body.replace("Passa di mattina", "Passa di sera"), d.edit(d.key(3), "\nPassa di sera.", 5).text())
        assertEquals(body.replace("il tecnico", "l'idraulico"), d.edit(d.key(2), "Chiamare l'idraulico", 20).text())
    }

    @Test fun enterInABoxMakesTheNextOne() {
        val d = doc("- [x] Pane e limoni\n- [ ] Caffè"); val e = d.edit(d.key(0), "Pane\n e limoni", 5)
        assertEquals("- [x] Pane\n- [ ]  e limoni\n- [ ] Caffè", e.text())
        assertEquals("il cursore va nella voce nuova", NoteBlocks.Place(e.key(1), 0), e.focus)
        assertEquals("la prima resta lei", d.key(0), e.key(0))
    }

    @Test fun enterOnAnEmptyBoxEndsTheList() {
        val d = doc("- [ ] Pane\n- [ ] "); val e = d.edit(d.key(1), "\n", 1)
        assertEquals("- [ ] Pane\n", e.text())
        assertTrue(e.blocks[1] is Words); assertEquals(NoteBlocks.Place(e.key(1), 0), e.focus)
    }

    @Test fun moreLinesPastedInABoxAreMoreBoxes() {
        val d = doc("- [ ] Pane"); val e = d.edit(d.key(0), "Pane\nLimoni\nCaffè", 17)
        assertEquals("- [ ] Pane\n- [ ] Limoni\n- [ ] Caffè", e.text()); assertEquals(NoteBlocks.Place(e.key(2), 5), e.focus)
    }

    @Test fun theShortcutMakesABoxWhileWriting() {
        val d = doc("Spesa\n[]\nfine"); val e = d.edit(d.key(0), "Spesa\n[] \nfine", 9)
        assertEquals("Spesa\n- [ ] \nfine", e.text())
        assertEquals(NoteBlocks.Place(e.key(1), 0), e.focus)
        assertEquals("[ ] fa lo stesso", "- [ ] ", doc("[ ]").let { it.edit(it.key(0), "[ ] ", 4) }.text())
        assertEquals("in mezzo a una riga no", "a [] ", doc("a []").let { it.edit(it.key(0), "a [] ", 5) }.text())
    }

    @Test fun aListPastedInTheTextBecomesBoxes() {
        val d = doc("Spesa"); val e = d.edit(d.key(0), "Spesa\n- [ ] Pane\n- [x] Caffè", 28)
        assertEquals(3, e.blocks.size); assertEquals(NoteBlocks.Place(e.key(2), 5), e.focus)
    }

    @Test fun deletingFromTheStartOfABoxMakesItALine() {
        val d = doc("Prima\n- [x] Pane\nDopo"); val e = d.back(d.key(1))
        assertEquals("Prima\nPane\nDopo", e.text()); assertEquals("un pezzo solo", 1, e.blocks.size)
        assertEquals(NoteBlocks.Place(e.key(0), 6), e.focus)
    }

    @Test fun deletingFromTheStartOfALineJoinsTheBoxAbove() {
        val d = doc("- [ ] Pane\n e limoni\nDopo"); val e = d.back(d.key(1))
        assertEquals("- [ ] Pane e limoni\nDopo", e.text()); assertEquals(NoteBlocks.Place(e.key(0), 4), e.focus)
        val one = doc("- [ ] Pane\n").let { it.back(it.key(1)) }
        assertEquals("- [ ] Pane", one.text())
        val top = doc("Testo"); assertEquals("in cima non c'è niente da unire", top, top.back(top.key(0)))
        val pic = doc("![](allegati/7f3a9c21/a.jpg)\ntesto"); assertEquals("un'immagine non si cancella così", "![](allegati/7f3a9c21/a.jpg)\ntesto", pic.back(pic.key(1)).text())
    }

    @Test fun theListButtonTurnsTheLineOfTheCursor() {
        val d = doc("Pane\nLimoni\nCaffè"); val e = d.box(d.key(0), 7)
        assertEquals("Pane\n- [ ] Limoni\nCaffè", e.text()); assertEquals(NoteBlocks.Place(e.key(1), 2), e.focus)
        assertEquals("Pane\nLimoni\nCaffè", e.box(e.key(1), 2).text())
        assertEquals("- [ ] ", doc("").let { it.box(it.key(0), 0) }.text())
        assertEquals("una voce con la lineetta non la tiene due volte", "- [ ] Pane", doc("- Pane").let { it.box(it.key(0), 2) }.text())
    }

    @Test fun theListButtonWithoutACursorAddsABoxAtTheEnd() {
        assertEquals("Testo\n- [ ] ", doc("Testo").boxAtEnd().text())
        assertEquals("- [ ] ", doc("").boxAtEnd().text())
        assertEquals("- [ ] a\n- [ ] ", doc("- [ ] a\n").boxAtEnd().text())
    }

    @Test fun takingAnImageAway() {
        val d = doc("Prima\n![](allegati/7f3a9c21/a.jpg)\nDopo"); assertEquals("Prima\nDopo", d.remove(d.key(1)).text())
        val solo = doc("![](allegati/7f3a9c21/a.jpg)"); assertEquals("", solo.remove(solo.key(0)).text())
    }

    @Test fun belowTheLastBoxOrImageOneCanAlwaysWrite() {
        val d = doc("- [ ] a"); val e = d.writeAtEnd()
        assertEquals("- [ ] a\n", e.text()); assertEquals(NoteBlocks.Place(e.key(1), 0), e.focus)
        assertTrue("un secondo tocco riporta il cursore", doc("Testo").writeAtEnd().let { it != it.writeAtEnd() })
        val t = doc("Testo"); assertEquals(NoteBlocks.Place(t.key(0), 5), t.writeAtEnd().focus); assertEquals("Testo", t.writeAtEnd().text())
    }

    @Test fun enterInTheTitleGoesToTheBody() {
        val e = doc("").fromTitle(""); assertEquals("", e.text()); assertEquals(NoteBlocks.Place(e.key(0), 0), e.focus)
        assertTrue("la seconda volta vale ancora", e != e.fromTitle(""))
        val c = doc("- [ ] Pane").fromTitle(""); assertEquals("- [ ] Pane", c.text()); assertEquals(NoteBlocks.Place(c.key(0), 0), c.focus)
        val t = doc("Testo").fromTitle(""); assertEquals("\nTesto", t.text()); assertEquals(NoteBlocks.Place(t.key(0), 0), t.focus)
        val m = doc("Testo").fromTitle("coda"); assertEquals("coda\nTesto", m.text()); assertEquals(NoteBlocks.Place(m.key(0), 0), m.focus)
        assertEquals("sola", doc("").fromTitle("sola").text())
    }
}
