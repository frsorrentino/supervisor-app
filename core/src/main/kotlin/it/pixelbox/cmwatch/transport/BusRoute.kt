package it.pixelbox.cmwatch.transport

/**
 * Contratto 1.177 (app-ospite-12-12): il canale di un ospite. Con un `gid` ogni nodo del bus sta sotto `g/<gid>/` e i comandi
 * in `gcmd/<gid>/`; `pair/…` resta dov'è, perché l'abbinamento passa da lì per tutti. Senza `gid` (i dispositivi di Franz) i
 * percorsi non cambiano. Gemello di `web/src/lib/busRoute.ts`.
 */
object BusRoute {
    fun of(gid: String?, path: String): String = when {
        gid == null -> path
        path == "pair" || path.startsWith("pair/") -> path
        path == "cmd" || path.startsWith("cmd/") -> "gcmd/$gid" + path.removePrefix("cmd")
        else -> "g/$gid/$path"
    }
}
