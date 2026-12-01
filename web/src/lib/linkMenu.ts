import { TASK_URL } from './chatLabels'

// Il menu di un link (app-copia-url-link-01-12, Franz 01/12 21:38: «Dobbiamo aggiungere al supervisor la possibilità di copiare
// direttamente l'URL di un link»; alle 21:37 aveva dovuto chiedere alla master il link completo di un'offerta, che nel messaggio era
// solo un'etichetta). Il clic destro o la pressione lunga su un link apre il menu: in testa l'indirizzo intero, poi «Copia link» e
// «Apri»; il clic apre il link come prima. Come LinkMenu.kt dell'app.

/**
 * Il menu è dei link del web. Quelli dell'app non hanno un indirizzo da copiare: le prove (`#/prova/518`), le bozze e i compiti, che
 * hanno l'indirizzo finto TASK_URL.
 */
export const isWebLink = (url: string | null | undefined): url is string => !!url && /^https?:\/\//i.test(url) && !url.startsWith(TASK_URL)

/** Quanto resta «Link copiato» nel menu prima che si chiuda da solo. */
export const COPIED_MS = 900

/**
 * Dove sta il menu largo `w` e alto `h`: dal punto toccato verso destra e in giù; se in basso non c'è posto sale sopra il punto, così
 * non finisce sotto il dito. Sempre dentro lo schermo, a `m` px dai bordi.
 */
export function menuSpot(x: number, y: number, w: number, h: number, vw: number, vh: number, m = 8): { x: number; y: number } {
  const left = Math.max(m, Math.min(x, vw - w - m))
  const top = y + h + m <= vh ? Math.max(m, y) : Math.max(m, y - h)
  return { x: left, y: top }
}
