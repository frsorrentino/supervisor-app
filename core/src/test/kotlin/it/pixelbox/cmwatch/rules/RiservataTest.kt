package it.pixelbox.cmwatch.rules

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-nascosta-condivisa-28-12: quando l'app è nera per chi guarda lo schermo. */
class RiservataTest {
    private val davanti = Riservata(accesa = true).davanti().assestata()

    @Test fun spentaNonNascondeMai() {
        assertFalse(Riservata(accesa = false).davanti().ripresa(true).nascosta)
        assertFalse("spegnerla a ripresa in corso la riporta subito", davanti.ripresa(true).copy(accesa = false).nascosta)
    }

    @Test fun nascostaSoloDuranteLaRipresa() {
        assertFalse(davanti.nascosta)
        assertTrue(davanti.ripresa(true).nascosta)
        assertFalse(davanti.ripresa(true).ripresa(false).nascosta)
    }

    @Test fun mostraValeFinoAllaFineDiQuellaRipresa() {
        val mostrata = davanti.ripresa(true).mostra()
        assertFalse(mostrata.nascosta)
        assertFalse("un secondo avviso della stessa ripresa non la rinasconde", mostrata.ripresa(true).nascosta)
        assertTrue("la ripresa dopo ricomincia nascosta", mostrata.ripresa(false).ripresa(true).nascosta)
    }

    // Uscendo dall'app Android dice «non si vede», anche se la ripresa continua: tolto lì il nero, chiusura, miniatura e rientro la mostravano.
    @Test fun inSecondoPianoRestaNascosta() {
        val fuori = davanti.ripresa(true).dietro().ripresa(false)
        assertTrue(fuori.nascosta)
        assertTrue(fuori.davanti().nascosta)
        assertTrue("la ripresa c'è ancora", fuori.davanti().ripresa(true).assestata().nascosta)
        assertFalse("finita mentre l'app era dietro", fuori.davanti().assestata().nascosta)
    }

    // Emulatore, 29/12: aperta a ripresa già in corso, chi guardava vedeva l'ultima pagina per 0,4 s, finché Android non avvisava.
    @Test fun daCopertaNonSfuggeAllApertura() {
        assertTrue("appena nata", Riservata(accesa = true).coperta)
        val fuori = davanti.dietro().uscita()
        assertTrue(fuori.coperta)
        assertTrue("al rientro, prima di sapere", fuori.davanti().coperta)
        assertFalse("la riga in cima solo a ripresa certa", fuori.davanti().nascosta)
        assertTrue(fuori.davanti().ripresa(true).assestata().coperta)
        assertFalse("nessuna ripresa: le schermate tornano possibili", fuori.davanti().assestata().coperta)
    }

    @Test fun davantiSenzaRipresaLeSchermateSiFanno() {
        assertFalse(davanti.coperta)
        assertFalse("sotto il foglio di condivisione di Android l'app si vede ancora", davanti.dietro().coperta)
        assertFalse(davanti.ripresa(true).mostra().coperta)
        assertFalse(Riservata(accesa = false).dietro().uscita().coperta)
    }

    // Accesa dalle Impostazioni, con l'app davanti: niente attesa e niente nero.
    @Test fun accesaDaDavantiNonCopre() = assertFalse(Riservata(accesa = false).davanti().assestata().copy(accesa = true).coperta)

    // Fra un'uscita e un rientro la ripresa può essere un'altra, e Android non lo dice: nel dubbio nascosta.
    @Test fun mostraNonSopravviveAUnUscita() {
        assertTrue(davanti.ripresa(true).mostra().dietro().ripresa(false).davanti().ripresa(true).nascosta)
    }
}
