package it.pixelbox.cmwatch.transport

import android.content.SharedPreferences

/**
 * Da quale chiave di /events riprendere l'ascolto (app-firebase-leggero-28-12): prima ogni ripresa dello stream riscaricava gli ultimi
 * 200 eventi, 82 KB. Null: gli ultimi 200, come la prima volta.
 */
interface EventCursor {
    fun last(): String?
    fun save(key: String)

    companion object {
        fun of(ctx: android.content.Context, key: ByteArray, empty: () -> Boolean): EventCursor {
            val bus = java.security.MessageDigest.getInstance("SHA-256").digest(key).take(6).joinToString("") { "%02x".format(it) }
            return Saved(ctx.getSharedPreferences("events-cursor", android.content.Context.MODE_PRIVATE), bus, empty)
        }
    }

    class InMemory : EventCursor {
        @Volatile private var key: String? = null
        override fun last() = key
        override fun save(key: String) { this.key = key }
    }

    /**
     * Resta anche a processo chiuso. [bus] distingue un abbinamento dall'altro; [empty] dice che qui non c'è nessun evento salvato
     * (dati tolti, abbinamento rifatto): allora servono di nuovo tutti.
     */
    class Saved(private val prefs: SharedPreferences, private val bus: String, private val empty: () -> Boolean) : EventCursor {
        override fun last() = if (empty()) null else prefs.getString(bus, null)
        override fun save(key: String) { if (prefs.getString(bus, null) != key) prefs.edit().putString(bus, key).apply() }
    }
}
