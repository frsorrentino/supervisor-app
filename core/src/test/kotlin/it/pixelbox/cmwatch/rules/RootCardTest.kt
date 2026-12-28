package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.Fixtures
import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.RootDevice
import it.pixelbox.cmwatch.contract.RootRequest
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** app-root-approva-07-12: le regole della scheda «Comando di root» e della registrazione, gemelle di rootCard.ts con gli stessi casi. */
class RootCardTest {
    private val f = Json.parseToJsonElement(Fixtures.read("root-sample.json")).jsonObject
    private fun list(k: String) = ContractJson.json.decodeFromJsonElement(ListSerializer(RootRequest.serializer()), f[k]!!)
    private val root = list("root")
    private val fin = root[0]; private val cons = root[1]; private val fuori = root[2]

    @Test fun `si chiedono solo le schede in attesa e non scadute, la più vecchia prima`() {
        assertEquals(listOf(cons.id, fuori.id), RootCard.daChiedere(root, cons.creata + 60).map { it.id })
        assertEquals(listOf(fuori.id), RootCard.daChiedere(root, cons.scade).map { it.id })
        assertEquals(emptyList<RootRequest>(), RootCard.daChiedere(root, fuori.scade + 1))
        assertEquals(emptyList<RootRequest>(), RootCard.daChiedere(list("root_after"), cons.creata + 60))
        assertEquals(emptyList<RootRequest>(), RootCard.daChiedere(null, 0))
    }

    // app-root-dispositivo-28-12: la conferma solo sul dispositivo abilitato, con gli stessi casi di rootCard.test.ts.
    @Test fun `dove si approva - qui, altrove o da registrare`() {
        val d = ContractJson.json.decodeFromJsonElement(RootDevice.serializer(), f["root_device"]!!)
        val altrove = RootCard.Dove.Altrove("Pixel di prova")
        assertEquals(RootCard.Dove.Qui, RootCard.doveApprovare(d, d.id, true))
        assertEquals(altrove, RootCard.doveApprovare(d, "uid-web", false))
        assertEquals(altrove, RootCard.doveApprovare(d, "uid-web", true))
        assertEquals(RootCard.Dove.Altrove(null), RootCard.doveApprovare(d.copy(name = " "), "uid-web", false))
        assertEquals(RootCard.Dove.Registra, RootCard.doveApprovare(d, d.id, false))
        // senza dispositivo (null, o un supervisor di prima) decide la chiave di qui
        assertEquals(RootCard.Dove.Qui, RootCard.doveApprovare(null, "uid-web", true))
        assertEquals(RootCard.Dove.Registra, RootCard.doveApprovare(null, "uid-web", false))
        // senza il proprio id decide la chiave di qui
        assertEquals(RootCard.Dove.Qui, RootCard.doveApprovare(d, null, true))
        assertEquals(altrove, RootCard.doveApprovare(d, null, false))
    }

    @Test fun `suona solo il dispositivo che può approvare`() {
        val t = cons.creata + 60
        assertEquals(listOf(cons.id, fuori.id), RootCard.daNotificare(null, root, t, RootCard.Dove.Qui).map { it.id })
        assertEquals(emptyList<RootRequest>(), RootCard.daNotificare(null, root, t, RootCard.Dove.Altrove("Pixel di prova")))
        assertEquals(emptyList<RootRequest>(), RootCard.daNotificare(null, root, t, RootCard.Dove.Registra))
    }

    // app-root-notifica-09-12: il telefono suona per una richiesta nuova in attesa e toglie la notifica quando la richiesta si chiude.
    @Test fun `si notificano solo le richieste in attesa che prima non lo erano`() {
        val t = cons.creata + 60
        assertEquals(listOf(cons.id, fuori.id), RootCard.daNotificare(null, root, t, RootCard.Dove.Qui).map { it.id })
        assertEquals(listOf(fuori.id), RootCard.daNotificare(listOf(fin, cons), root, t, RootCard.Dove.Qui).map { it.id })
        // la stessa push riletta non suona di nuovo
        assertEquals(emptyList<RootRequest>(), RootCard.daNotificare(root, root, t, RootCard.Dove.Qui))
        // scaduta nel frattempo: niente notifica
        assertEquals(emptyList<RootRequest>(), RootCard.daNotificare(null, listOf(cons), cons.scade, RootCard.Dove.Qui))
    }

    @Test fun `si tolgono le notifiche delle richieste non più in attesa`() {
        val t = cons.creata + 60
        assertEquals(emptySet<String>(), RootCard.daTogliere(root, root, t))
        // firmata (in esecuzione), rifiutata o sparita dallo stato
        assertEquals(setOf(cons.id), RootCard.daTogliere(root, listOf(fin, cons.copy(stato = "in_esecuzione"), fuori), t))
        assertEquals(setOf(cons.id, fuori.id), RootCard.daTogliere(root, listOf(fin), t))
        // scaduta per l'orologio anche se lo stato dice ancora in_attesa
        assertEquals(setOf(cons.id), RootCard.daTogliere(root, root, cons.scade))
    }

    @Test fun `i minuti che restano, arrotondati in su e mai sotto zero`() {
        assertEquals(10, RootCard.minutiRestanti(cons, cons.scade - 600))
        assertEquals(10, RootCard.minutiRestanti(cons, cons.scade - 541))
        assertEquals(9, RootCard.minutiRestanti(cons, cons.scade - 540))
        assertEquals(1, RootCard.minutiRestanti(cons, cons.scade - 1))
        assertEquals(0, RootCard.minutiRestanti(cons, cons.scade + 30))
    }

    @Test fun `il tasto da tenere premuto - subito per un comando consueto, fuori elenco solo dopo Ho letto`() {
        assertTrue(RootCard.sbloccato(cons, false))
        assertFalse(RootCard.sbloccato(fuori, false))
        assertTrue(RootCard.sbloccato(fuori, true))
        assertFalse(RootCard.sbloccato(cons.copy(fuoriElenco = "bash non è fra i comandi consueti"), false))
    }

    @Test fun `l'esito per stato e uscita`() {
        assertEquals(RootCard.Esito.OK, RootCard.esito(fin))
        assertEquals(RootCard.Esito.KO, RootCard.esito(fin.copy(exit = 100)))
        assertEquals(RootCard.Esito.ATTESA, RootCard.esito(cons))
        assertEquals(listOf(RootCard.Esito.OK, RootCard.Esito.IN_CORSO, RootCard.Esito.RIFIUTATA), list("root_after").map(RootCard::esito))
        assertEquals(
            listOf(RootCard.Esito.SCADUTA, RootCard.Esito.ANNULLATA, RootCard.Esito.FIRMA_NON_VALIDA, RootCard.Esito.SCONOSCIUTA, RootCard.Esito.SCONOSCIUTA),
            listOf("scaduta", "annullata", "firma_non_valida", "sconosciuta", "boh").map { RootCard.esito(cons.copy(stato = it)) },
        )
    }

    @Test fun `le ultime righe dell'uscita, senza le vuote in fondo`() {
        assertEquals(listOf("Configurazione di fonts-noto-color-emoji (2.047-0ubuntu1) ...", "Elaborazione dei trigger per fontconfig (2.15.0-2ubuntu1) ..."), RootCard.ultimeRighe(fin.coda, 2))
        assertEquals(listOf("una"), RootCard.ultimeRighe("una\n\n", 3))
        assertEquals(emptyList<String>(), RootCard.ultimeRighe(null, 3))
        assertEquals(listOf("a", "b", "c"), RootCard.ultimeRighe("a\nb\r\nc", 5))
    }

    @Test fun `il motivo di un rifiuto dal codice del risultato`() {
        val codici = listOf("scaduta", "gia_usata", "firma_non_valida", "non_registrato", "sconosciuta", "non_installato", "registrazione_chiusa")
        assertEquals(codici, codici.map { RootCard.motivoRifiuto(it).wire })
        assertEquals(RootCard.Rifiuto.ALTRO, RootCard.motivoRifiuto(null))
        assertEquals(RootCard.Rifiuto.ALTRO, RootCard.motivoRifiuto("nuovo"))
    }

    @Test fun `il codice come si scrive - maiuscolo, solo il suo alfabeto, trattino dopo il quinto, al massimo dieci`() {
        assertEquals("K7Q2M-9XDH4", RootCard.formattaCodice("k7q2m9xdh4"))
        assertEquals("K7Q2", RootCard.formattaCodice("K7Q2"))
        assertEquals("K7Q2M", RootCard.formattaCodice("K7Q2M"))
        assertEquals("K7Q2M", RootCard.formattaCodice("K7Q2M-"))
        assertEquals("K7Q2M-9XD", RootCard.formattaCodice("k7q2m 9xd"))
        assertEquals("K7", RootCard.formattaCodice("O0I1K7"))
        assertEquals("K7Q2M-9XDH4", RootCard.formattaCodice("K7Q2M9XDH4ZZ"))
    }
}
