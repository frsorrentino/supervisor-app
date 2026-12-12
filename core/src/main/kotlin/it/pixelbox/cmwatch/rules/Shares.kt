package it.pixelbox.cmwatch.rules

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** `encodeDefaults`: i campi al default partono anche loro. */
private val settingsJson = Json { encodeDefaults = true; explicitNulls = true }

/**
 * Contratto 1.177 (app-ospite-12-12): le impostazioni di un accesso limitato, come le scrive Franz in `share_create` e
 * `share_set`. I default sono quelli del relay: senza tetto, al tetto un avviso, tutto permesso, senza scadenza, i due avvisi.
 */
@Serializable
data class ShareSettings(
    /** 1-100, la % della quota settimanale; null = senza tetto. */
    @SerialName("quota_week") val quotaWeek: Int? = null,
    /** `avviso` o `stop`. */
    @SerialName("at_cap") val atCap: String = AVVISO,
    @SerialName("new_sessions") val newSessions: Boolean = true,
    @SerialName("new_pratiche") val newPratiche: Boolean = true,
    val past: Boolean = true,
    /** `AAAA-MM-GG` o null = mai. */
    val expires: String? = null,
    /** Sottoinsieme di `apertura`, `tetto`. */
    val alerts: List<String> = listOf(APERTURA, TETTO),
) {
    /** Il campo `settings` del comando: tutti i campi, anche quelli al default, così il relay non ne indovina nessuno. */
    fun toJson(): JsonObject = settingsJson.encodeToJsonElement(serializer(), this).jsonObject

    companion object {
        const val AVVISO = "avviso"
        const val STOP = "stop"
        const val APERTURA = "apertura"
        const val TETTO = "tetto"
    }
}

@Serializable data class ShareDevice(val uid: String, val name: String = "", @SerialName("paired_at") val pairedAt: Long? = null)

/** Una voce di `shares`: chi, che cartella (assoluta), da quando, ultimo uso, la % della settimana, impostazioni, dispositivi. */
@Serializable
data class ShareEntry(
    val name: String, val folder: String,
    val since: Long? = null,
    @SerialName("last_used") val lastUsed: Long? = null,
    @SerialName("week_pct") val weekPct: Double? = null,
    val settings: ShareSettings = ShareSettings(),
    val devices: List<ShareDevice> = emptyList(),
    /** Un QR fatto e non ancora usato. */
    @SerialName("invite_open") val inviteOpen: Boolean = false,
)

/** La risposta di `share_create`: `qr` è il testo da disegnare nel QR (l'oggetto di `pair-qr.json` con `m: guest`). */
data class Invite(val qr: String, val expiresAt: Long)

/** Una conversazione passata della cartella dell'ospite (`conversations`), dalla più recente. */
@Serializable
data class PastConversation(val id: String, val cwd: String, val folder: String, val at: Long, val title: String? = null)

object Shares {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    fun entries(text: String?): List<ShareEntry> =
        text?.let { runCatching { json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(ShareEntry.serializer()), it) }.getOrNull() }.orEmpty()

    fun invite(text: String?): Invite? = runCatching {
        val inv = json.parseToJsonElement(text!!).jsonObject["invite"]!!.jsonObject
        val qr = inv["qr"]!!.jsonObject
        val exp = (inv["expires_at"] as kotlinx.serialization.json.JsonPrimitive).content.toDouble().toLong()
        Invite(qr.toString(), exp)
    }.getOrNull()

    fun conversations(text: String?): List<PastConversation> =
        text?.let { runCatching { json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(PastConversation.serializer()), it) }.getOrNull() }.orEmpty()

    /** Il tempo che resta al QR, «m:ss»; «0:00» quando è scaduto. */
    fun left(expiresAt: Long, now: Long): String {
        val s = (expiresAt - now).coerceAtLeast(0)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }
}
