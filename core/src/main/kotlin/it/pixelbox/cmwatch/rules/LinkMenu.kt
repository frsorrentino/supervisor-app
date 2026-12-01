package it.pixelbox.cmwatch.rules

/**
 * Il menu di un link (app-copia-url-link-01-12, Franz 01/12 21:38: «Dobbiamo aggiungere al supervisor la possibilità di copiare
 * direttamente l'URL di un link»; alle 21:37 aveva dovuto chiedere alla master il link completo di un'offerta, che nel messaggio era
 * solo un'etichetta). La pressione lunga su un link, sul web anche il clic destro, apre il menu: in testa l'indirizzo intero, poi
 * «Copia link» e «Apri»; il tocco apre il link come prima. Come linkMenu.ts del web.
 */
object LinkMenu {
    /**
     * Il menu è dei link del web. Quelli dell'app non hanno un indirizzo da copiare: le prove (`#/prova/518`), le bozze e i compiti,
     * che hanno l'indirizzo finto [ChatNames.TASK_URL].
     */
    fun web(url: String): Boolean =
        (url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)) && !url.startsWith(ChatNames.TASK_URL)

    /** Quanto resta «Link copiato» nel menu prima che si chiuda da solo. */
    const val COPIED_MS = 900L
}
