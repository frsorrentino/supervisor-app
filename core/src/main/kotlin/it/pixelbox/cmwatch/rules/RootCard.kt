package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.RootRequest
import kotlin.math.ceil

/**
 * app-root-approva-07-12 (Franz 07/12 22:33, mockup approvato l'08/12 alle 07:06): le regole della scheda «Comando di root» e della
 * registrazione del telefono che non sono disegno. Gemello di rootCard.ts, con gli stessi casi nei test. Il protocollo è PROTOCOLLO.md
 * di approva-root: la scheda mostra il comando intero; con un comando fuori dall'elenco consueto il tasto da tenere premuto si sblocca
 * solo dopo «Ho letto il comando intero».
 */
object RootCard {
    /** Le schede da chiedere adesso: in attesa e non scadute, la più vecchia prima. */
    fun daChiedere(root: List<RootRequest>?, now: Long): List<RootRequest> =
        root.orEmpty().filter { it.stato == "in_attesa" && it.scade > now }.sortedBy { it.creata }

    /**
     * app-root-notifica-09-12 (Franz 09/12 11:00; richieste 17269551 e a3622cae dell'08/12 scadute senza che il telefono suonasse):
     * le richieste da notificare, in attesa adesso e non in attesa nello stato di prima (nuove o appena tornate visibili).
     */
    fun daNotificare(prev: List<RootRequest>?, cur: List<RootRequest>?, now: Long): List<RootRequest> {
        val prima = daChiedere(prev, now).map { it.id }.toSet()
        return daChiedere(cur, now).filter { it.id !in prima }
    }

    /** Gli id da togliere dalle notifiche: in attesa prima, ora firmate, rifiutate, scadute o sparite dallo stato. */
    fun daTogliere(prev: List<RootRequest>?, cur: List<RootRequest>?, now: Long): Set<String> =
        prev.orEmpty().filter { it.stato == "in_attesa" }.map { it.id }.toSet() - daChiedere(cur, now).map { it.id }.toSet()

    /** I minuti che restano prima che la richiesta scada, arrotondati in su; 0 se è scaduta. */
    fun minutiRestanti(r: RootRequest, now: Long): Int = maxOf(0, ceil((r.scade - now) / 60.0).toInt())

    /** Un comando consueto si approva subito; uno fuori elenco (anche solo con il perché) dopo «Ho letto il comando intero». */
    fun sbloccato(r: RootRequest, letto: Boolean): Boolean = (r.consueto && r.fuoriElenco == null) || letto

    enum class Esito { ATTESA, IN_CORSO, OK, KO, SCADUTA, RIFIUTATA, ANNULLATA, FIRMA_NON_VALIDA, SCONOSCIUTA }

    /** Lo stato della scheda come lo dice l'app: finita con uscita 0 è ok, con un'altra uscita è ko. */
    fun esito(r: RootRequest): Esito = when (r.stato) {
        "in_attesa" -> Esito.ATTESA
        "in_esecuzione" -> Esito.IN_CORSO
        "finita" -> if (r.exit == 0) Esito.OK else Esito.KO
        "scaduta" -> Esito.SCADUTA
        "rifiutata" -> Esito.RIFIUTATA
        "annullata" -> Esito.ANNULLATA
        "firma_non_valida" -> Esito.FIRMA_NON_VALIDA
        else -> Esito.SCONOSCIUTA
    }

    /** Le ultime `n` righe dell'uscita, senza le righe vuote in fondo. */
    fun ultimeRighe(coda: String?, n: Int): List<String> = coda.orEmpty().split(Regex("\r?\n")).dropLastWhile { it.isBlank() }.takeLast(n)

    enum class Rifiuto(val wire: String) {
        SCADUTA("scaduta"), GIA_USATA("gia_usata"), FIRMA_NON_VALIDA("firma_non_valida"), NON_REGISTRATO("non_registrato"),
        SCONOSCIUTA("sconosciuta"), NON_INSTALLATO("non_installato"), REGISTRAZIONE_CHIUSA("registrazione_chiusa"), ALTRO(""),
    }

    /** Il motivo di un rifiuto dal `codice` del risultato (contratto 1.173); un codice nuovo è «altro» e si mostra il testo. */
    fun motivoRifiuto(codice: String?): Rifiuto = Rifiuto.entries.firstOrNull { it != Rifiuto.ALTRO && it.wire == codice } ?: Rifiuto.ALTRO

    private const val ALFABETO = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

    /** Il codice della registrazione mentre si scrive: maiuscolo, solo il suo alfabeto, al massimo dieci, trattino dopo il quinto. */
    fun formattaCodice(input: String): String {
        val s = input.uppercase().filter { it in ALFABETO }.take(10)
        return if (s.length > 5) "${s.take(5)}-${s.drop(5)}" else s
    }
}
