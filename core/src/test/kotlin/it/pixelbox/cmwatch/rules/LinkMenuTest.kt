package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Il menu dei link (app-copia-url-link-01-12): l'indirizzo intero da copiare, per i soli link del web. */
class LinkMenuTest {
    @Test fun `il link con un'etichetta porta l'indirizzo intero, che ha il menu`() {
        // Il caso di Franz del 01/12 21:37: nel messaggio si vede solo «l'offerta», l'indirizzo sta nel markdown.
        val md = Markdown.parse("Ecco [l'offerta](https://www.example.com/hosting/offerta?promo=dicembre&durata=24).")
        assertEquals("Ecco l'offerta.", md.text)
        val link = md.spans.single { it.kind == Markdown.Kind.LINK }
        assertEquals("https://www.example.com/hosting/offerta?promo=dicembre&durata=24", link.url)
        assertTrue(LinkMenu.web(link.url!!))
    }

    @Test fun `i link del web hanno il menu`() {
        assertTrue(LinkMenu.web("https://claude.ai/artifact/RGdmD5fxUWUBLSbwWBBsCz"))
        assertTrue(LinkMenu.web("http://example.com"))
        assertTrue(LinkMenu.web("HTTPS://EXAMPLE.COM/A"))
    }

    @Test fun `i link dell'app no`() {
        assertFalse(LinkMenu.web(ProvaLinks.link(518)))
        assertFalse(LinkMenu.web(ChatNames.TASK_URL + "app-copia-url-link-01-12"))
        assertFalse(LinkMenu.web("bozza-2"))
        assertFalse(LinkMenu.web("mailto:franz@example.com"))
        assertFalse(LinkMenu.web(""))
    }
}
