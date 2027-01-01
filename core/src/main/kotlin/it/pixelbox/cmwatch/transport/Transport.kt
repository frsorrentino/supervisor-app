package it.pixelbox.cmwatch.transport

import it.pixelbox.cmwatch.contract.Cmd
import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.contract.Event
import it.pixelbox.cmwatch.contract.State
import kotlinx.coroutines.flow.Flow

/** `key` = chiave di sessione derivata (null con il Transport finto: il chiamante ne genera una). */
data class PairingInfo(val uid: String, val host: String, val key: ByteArray? = null)

sealed class TransportException(msg: String) : Exception(msg) {
    class Timeout(id: String) : TransportException("no result for $id")
    class NotPaired : TransportException("not paired")
    class Network(msg: String) : TransportException(msg)
    /** Contratto 1.19: l'immagine cifrata supera `share.max_bytes`. */
    class TooLarge(val size: Int, max: Int) : TransportException("share $size > $max")
}

/** Contratto 1.24: un file della conversazione, già decifrato. */
/** [original] c'è quando questa è una copia più leggera (contratto 1.195): buona da guardare, non da salvare o condividere. */
class FileBlob(val mime: String, val bytes: ByteArray, val original: it.pixelbox.cmwatch.contract.FileOriginal? = null)

/** Il bus con il PC. Due implementazioni: FakeTransport (fixture del contratto) e FirebaseTransport (RTDB). */
interface Transport {
    /** Ogni cambiamento di /state, già decifrato. */
    val state: Flow<State>
    /** /events ordinati per ts decrescente. */
    val events: Flow<List<Event>>
    /** Un GET (sveglia FCM). */
    suspend fun fetchState(): State
    /** Contratto 1.148: l'etag dell'ultimo /state scaricato, dallo stream o con una GET (PushState.etagOf); null se non si sa. */
    val stateEtag: String? get() = null
    /** Contratti 1.57 e 1.58: un evento per chiave, quando la push porta solo `kind` e `key`; null se non c'è. */
    suspend fun fetchEvent(key: String): Event? = null
    /** Contratto 1.59: le ultime voci di una sessione viva; null se il nodo non c'è (relay precedente o sessione finita). */
    suspend fun fetchTail(sessionId: String): it.pixelbox.cmwatch.contract.Tail? = null
    /**
     * Scrive /cmd/<id> e attende /result/<id>; TransportException.Timeout dopo RESULT_TIMEOUT_MS. `onWritten` scatta
     * appena il comando è sul canale, prima del risultato: la chat lo mostra come «inviato al PC» (30/09 22:13).
     */
    suspend fun send(cmd: Cmd, onWritten: () -> Unit = {}): CmdResult
    /**
     * app-tasti-riscontro-20-11 (comandi appesi): il PC ha preso il comando? false = è ancora in /cmd/<id>, true = non c'è più,
     * null = non si sa (rete giù, trasporto che non lo dice).
     */
    suspend fun taken(id: String): Boolean? = null
    /** L'esito in /result/<id>, se c'è, anche dopo che [send] ha smesso di aspettarlo; null se non c'è o non si sa. */
    suspend fun peekResult(id: String): CmdResult? = null
    suspend fun pair(code: String, deviceName: String): PairingInfo
    /** Contratto 1.19: scrive l'immagine cifrata in /share/<id> prima del comando `report`. */
    /** Contratto 1.28: `name` è il nome originale di un file di qualunque formato; null per le immagini. */
    /** Contratto 1.48: `partsMax` non null = il relay accetta i pezzi fino a quel tetto sul file intero. */
    suspend fun share(id: String, mime: String, data: ByteArray, maxBytes: Int, name: String? = null, partsMax: Long? = null)
    /** Contratto 1.24: legge e cancella /file/<id> dopo il comando `file` riuscito; null se non c'è (la Demo non ha file). */
    /** app-condividi-subito-30-11: `onProgress` da 0 a 1 mentre arrivano i pezzi (contratto 1.34), per l'avanzamento sull'icona. */
    /** app-firebase-leggero-28-12: [have] ridà i byte di un file già qui dal suo sha256; allora i pezzi non si scaricano. */
    suspend fun fetchFile(id: String, have: (String) -> ByteArray? = { null }, onProgress: (Float) -> Unit = {}): FileBlob? = null

    companion object {
        const val RESULT_TIMEOUT_MS = 20_000L
        /**
         * Un comando slash che apre un pannello (/cost): il relay aspetta che compaia e smetta di cambiare prima di
         * rispondere, e ci mette più di 20 s (dal vivo 02/10 16:30: «in attesa del PC», poi la risposta con Riprova).
         */
        const val SLASH_RESULT_TIMEOUT_MS = 60_000L
        /**
         * Un file della chat (contratto 1.34): il relay scrive tutti i pezzi, fino a 25 MB, prima di rispondere. Dal vivo 10/10
         * 15:10: 39 s per un video di 7 MB con il PC carico, e a 20 s l'app aveva già detto «File non arrivato».
         */
        const val FILE_RESULT_TIMEOUT_MS = 180_000L

        fun resultTimeoutMs(op: CmdOp): Long = when (op) {
            // Anche `done` (1.77): col PC sotto carico il registro risponde in 14-23 s (dal vivo 23/10 14:00) e a 20 s la
            // home restava a «fatto oggi 0» fino al cambio di scheda.
            // Le parole di un filmato (1.194): fino a 20 s di lettura, più la fila.
            // La risposta a una domanda MCP rimasta nel terminale (1.200): il relay la scrive campo per campo, fino a 20 s.
            CmdOp.SLASH, CmdOp.DONE, CmdOp.FILM_WORDS, CmdOp.ELICIT -> SLASH_RESULT_TIMEOUT_MS
            CmdOp.FILE -> FILE_RESULT_TIMEOUT_MS
            // Un allegato grande: il relay ricompone i pezzi prima di rispondere (dal vivo 31/10 15:50: 19 s per 10 MB).
            CmdOp.REPORT -> FILE_RESULT_TIMEOUT_MS
            // Contratto 1.58: il passaggio di consegne lo scrive la sessione, poi il relay lancia o passa.
            CmdOp.QUOTA_ROUTE -> FILE_RESULT_TIMEOUT_MS
            else -> RESULT_TIMEOUT_MS
        }
    }
}
