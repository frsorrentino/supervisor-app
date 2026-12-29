package it.pixelbox.cmwatch.rules

/**
 * app-angoli-uniformi-03-12 (Franz 03/12 10:07, «per uniformità dovremmo farli tutti come quelli sopra compreso il box di testo? così sono
 * alla stessa curvatura delle colonne»; la master ha scelto il raggio degli angoli alti delle colonne della plancia): un raggio solo per
 * colonne, foglio della master su tutti e quattro gli angoli, schede delle sessioni, fascia «Avvisi e suggerimenti», bolle della chat e
 * casella di testo (dal 29/12 una pillola, [CAMPO_DP]). Tasti e pastiglie dei suggerimenti restano a pillola. Lo stesso valore sul web: `--angolo` in web/src/v3.css e ANGOLO in
 * web/src/lib/angoli.ts; AngoliTest li confronta con questo.
 */
object Angoli {
    const val DP = 14f

    /**
     * app-campo-pillola-29-12 (Franz 29/12 13:23, «arrotondiamola in modo che abbia il bordo equidistante dal tasto di destra»): la casella di
     * testo, e solo lei, è una pillola attorno al suo tasto ([CampoPillola]). Sul web `--angolo-campo` e ANGOLO_CAMPO.
     */
    const val CAMPO_DP = 28f
}
