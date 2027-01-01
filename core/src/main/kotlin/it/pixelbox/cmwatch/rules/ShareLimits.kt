package it.pixelbox.cmwatch.rules

/**
 * Quanto può pesare un file da allegare, dato `state.share.max_bytes` (contratto 1.19: la lunghezza massima di `enc`).
 * La busta codifica il file due volte in base64: i dati in chiaro `{mime, data, name}`, poi il cifrato. Pesa circa 16/9
 * del file, non 4/3: col conto di prima un file da 1 MB passava il controllo e il caricamento lo rifiutava (Franz, 07/10
 * 19:49).
 */
object ShareLimits {
    /** Nonce (12 byte) e tag (16 byte) di AES-GCM. */
    private const val GCM_BYTES = 28
    /** Le chiavi e le virgolette del JSON, `mime` e un nome fino a 120 caratteri anche non ASCII (4 byte l'uno in UTF-8). */
    private const val JSON_BYTES = 1024

    /**
     * Cosa fare di un allegato, dalla chat o condiviso da un'altra app (Franz 31/10 15:31). app-file-originali-02-12 (Franz 02/12 19:06, «L'app
     * deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli, ma non puoi ridurli all'insaputa dell'utente o senza
     * che lo voglia lui»): [IMAGE] un'immagine che parte originale, byte per byte come un file (prima era sempre ridotta a 1600 px in JPEG);
     * [SHRINK_OFFER] un'immagine oltre il tetto, che si manda ridotta solo se l'utente lo sceglie; [TOO_BIG] un altro file oltre il tetto.
     * [EMPTY] (app-note-supervisor-01-01) un file di 0 byte, prima di tutto il resto: il PC lo rifiuta, e si dice prima di mandarlo.
     */
    enum class Incoming { IMAGE, FILE, TOO_BIG, SHRINK_OFFER, NOT_SUPPORTED, EMPTY }

    /** `size` -1: il sistema non lo sa, si controlla leggendo i byte con la stessa regola. */
    fun incoming(mime: String?, size: Long, share: it.pixelbox.cmwatch.contract.Share?): Incoming {
        val max = maxFileBytes(share)
        return when {
            size == 0L -> Incoming.EMPTY
            mime?.startsWith("image/") == true -> if (max > 0 && size > max) Incoming.SHRINK_OFFER else Incoming.IMAGE
            share?.any != true -> Incoming.NOT_SUPPORTED
            size > max -> Incoming.TOO_BIG
            else -> Incoming.FILE
        }
    }

    /** Contratto 1.48: con i pezzi vale il tetto sul file intero; senza, quello del nodo unico. */
    fun maxFileBytes(share: it.pixelbox.cmwatch.contract.Share?): Long = when {
        share == null -> 0
        share.parts && share.maxPartsBytes != null -> share.maxPartsBytes
        else -> maxFileBytes(share.maxBytes)
    }

    fun maxFileBytes(maxEnc: Int): Long {
        if (maxEnc <= 0) return 0
        val plain = 3L * (maxEnc / 4) - GCM_BYTES - JSON_BYTES
        return (3L * (plain / 4)).coerceAtLeast(0)
    }

    /** Contratto 1.50: `n` allegati vanno in un `report` solo quando il relay lo dice (`share.multi`) e sono almeno due. */
    fun together(share: it.pixelbox.cmwatch.contract.Share?, n: Int): Boolean = n >= 2 && n <= (share?.multi ?: 0)
}
