// app-angoli-uniformi-03-12 (Franz 03/12 10:07, «per uniformità dovremmo farli tutti come quelli sopra compreso il box di testo? così sono
// alla stessa curvatura delle colonne»; la master ha scelto il raggio degli angoli alti delle colonne della plancia): un raggio solo per
// colonne, foglio della master su tutti e quattro gli angoli, schede delle sessioni, fascia «Avvisi e suggerimenti», bolle della chat e
// casella di testo (dal 29/12 una pillola, ANGOLO_CAMPO). Tasti e pastiglie dei suggerimenti restano a pillola. Nel CSS è `--angolo` (v3.css); nell'app Angoli.DP (core).
export const ANGOLO = 14
/**
 * app-campo-pillola-29-12 (Franz 29/12 13:23, «arrotondiamola in modo che abbia il bordo equidistante dal tasto di destra»): il campo di testo,
 * e solo lui, è una pillola attorno al suo tasto: il raggio del tasto, 20, più la distanza, 8, cioè metà della riga sola da 56. Nel CSS
 * `--angolo-campo`; nell'app Angoli.CAMPO_DP.
 */
export const ANGOLO_CAMPO = 28
