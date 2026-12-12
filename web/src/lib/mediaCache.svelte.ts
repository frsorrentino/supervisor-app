// Le anteprime già arrivate: chiave del file (`fileKey`, sessione, percorso e misura o voce) → indirizzo del blob. Restano
// finché la pagina è aperta, così la chat che si ridisegna non le richiede al PC.
export const media: Record<string, string> = $state({})
/** Le prime righe dei file di testo (Franz, 15/10 22:20), con la stessa chiave. */
export const texts: Record<string, { lines: string; more: boolean }> = $state({})
/** app-documenti-espandi-12-12: il testo intero dei file di testo, per «Espandi»; con la stessa chiave. */
export const wholes: Record<string, string> = $state({})
/** Le anteprime che non si possono fare (PDF rotto, testo illeggibile): resta la scheda. */
export const failed: Record<string, boolean> = $state({})
/** Le anteprime partite da sole e non arrivate: la scheda mostra «Mostra anteprima» per riprovare (app-web-anteprime-in-fila-12-11). */
export const missed: Record<string, boolean> = $state({})
/** Le anteprime chieste e non ancora arrivate, con l'ora della richiesta (ms): la scheda dice che sono in arrivo e da quanto. */
export const coming: Record<string, number> = $state({})
/** Franz, 16/10 11:18: il sorgente intero di HTML e SVG, da mostrare come pagina nel riquadro sandbox; con la stessa chiave. */
export const pages: Record<string, { mime: string; text: string }> = $state({})
/** Le proporzioni (larghezza / altezza) delle immagini già viste, con la stessa chiave: la cornice di una scheda di scelta prende la forma delle sue immagini (app-scheda-scelta-12-11). */
export const imageRatios: Record<string, number> = $state({})
/** app-anteprime-webp-27-11: i byte dei WebP e delle GIF che si muovono davvero, con la stessa chiave; il primo fotogramma si disegna da qui. */
export const moving: Record<string, Blob> = $state({})
