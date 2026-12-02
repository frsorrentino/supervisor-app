package it.pixelbox.cmwatch.rules

/**
 * La plancia del tablet senza sessioni aperte (come `web/src/lib/Plancia.svelte`, pwa2 approvata da Franz il 30/10; sul
 * tablet app-tablet-come-pwa-03-11): le colonne per categoria nell'ordine della home, quante ne stanno a 360 dp l'una
 * tolto il pannello della master; quelle che non stanno scendono in fondo all'ultima che si vede. 320 fino alle sessioni a sé
 * (app-home-sessioni-a-se-08-11): nella colonna delle sessioni nome, tasto e scelta devono starci.
 */
object Plancia {
    const val COL = 360f
    const val MAX = 4

    fun count(width: Float, panel: Float?): Int = ((width - (panel ?: 0f)) / COL).toInt().coerceIn(1, MAX)

    /** Lo stacco fra le colonne della plancia e dai suoi bordi (12 dp, PLANCIA_GAP della web). */
    const val GAP = 12f

    /**
     * app-colonne-master-aperta-02-12 (Franz 02/12 18:34, «da correggere le colonne con master aperta e home»; prima il foglio della master
     * stava a destra sopra le colonne e copriva la terza): la master è l'ultima colonna della plancia, con la cima, l'altezza, la larghezza e
     * lo stacco delle altre, come sulla web (masterSheet.planciaCols, app-master-colonna-plancia-30-11). Quante colonne della home stanno con
     * lei: N colonne da almeno [COL] con uno stacco [GAP] fra l'una e l'altra e uno per lato, una è la master; mai meno di una né più di
     * [homeCols]. Le categorie che non stanno scendono in fondo all'ultima ([layout]).
     */
    fun withMaster(width: Float, homeCols: Int): Int {
        val all = ((width - GAP) / (COL + GAP)).toInt()
        return minOf(homeCols, all - 1).coerceAtLeast(1)
    }

    fun <T> layout(order: List<T>, n: Int): List<List<T>> {
        val k = minOf(n, order.size)
        return (0 until k).map { i -> if (i == k - 1) order.drop(i) else listOf(order[i]) }
    }
}
