// app-campo-stagioni-30-12: attacca la scena della stagione al campo di scrittura (Composer.svelte). Il codice delle scene si scarica quando la pagina è aperta e
// il browser non ha altro da fare, una volta sola per tutti i campi: aprirsi non costa niente in più. Qui si decide anche quanto posto ha la scena
// (app-stagioni-bozza-31-12), prima che il codice arrivi: i 70 px sopra il campo ci sono dal primo fotogramma e la chat non salta. `data-scena` sulla chat
// li fa (Composer.svelte) e mette la conversazione davanti alla tela (Chat.svelte).
import type { Motore } from './stagioniMotore'
import { posto, SUOLO, type Posto, type Stagione } from './stagioni'

let codice: Promise<typeof import('./stagioniMotore')> | null = null
const caricata = () => new Promise<void>(ok => { if (document.readyState === 'complete') ok(); else addEventListener('load', () => ok(), { once: true }) })
const libero = () => new Promise<void>(ok => { if ('requestIdleCallback' in globalThis) requestIdleCallback(() => ok(), { timeout: 3000 }); else setTimeout(ok, 600) })
const scarica = () => (codice ??= caricata().then(libero).then(() => import('./stagioniMotore')).catch(e => { codice = null; throw e }))

const attivi = new WeakMap<HTMLElement, Motore>()
/** `scelta` null segue la data. */
export type Opzioni = { accese: boolean; scelta: Stagione | null; vuota: boolean; attaccati: boolean }
/** Il campo è dentro Studio (`/embed`), una pagina ospite di un altro sito: lì resta com'è, senza scena e senza tasto. */
export const ospite = (): boolean => typeof document !== 'undefined' && document.documentElement.classList.contains('night-only')
/** Gli 8 px della barra sopra il campo fanno parte dei 70: il resto è suo. */
const SOPRA = SUOLO - 8

export function stagione(campo: HTMLElement, o: Opzioni) {
  let ora = o, vivo = true, chiesto = false, p: Posto = { intera: false, basso: true, alto: 0 }
  const fuori = ospite(), chat = campo.closest<HTMLElement>('.chat'), stage = chat?.querySelector<HTMLElement>(':scope > .stage')
  function misura() {
    const intera = chat?.dataset.scena === 'intera'
    p = posto({ vuota: ora.vuota, libero: stage ? stage.offsetHeight + (intera ? SOPRA : 0) : 0, foglio: !!campo.closest('.msheet'), attaccati: ora.attaccati })
    if (chat && p.intera !== intera) { if (p.intera) chat.dataset.scena = 'intera'; else delete chat.dataset.scena }
  }
  const spegni = () => { attivi.get(campo)?.smonta(); attivi.delete(campo); if (chat) delete chat.dataset.scena }
  function applica() {
    if (!ora.accese || fuori) { spegni(); return }
    misura()
    const m = attivi.get(campo)
    if (m) { m.rivedi(p, ora.scelta); return }
    if (chiesto) return
    chiesto = true
    void scarica().then(({ monta }) => { chiesto = false; if (vivo && ora.accese) attivi.set(campo, monta(campo, p, ora.scelta)) }, () => { chiesto = false })
  }
  // Al fotogramma dopo: cambiare lo spazio dentro l'osservatore lo farebbe ripartire nello stesso giro.
  let giro = 0
  const ro = new ResizeObserver(() => { if (ora.accese && !giro) giro = requestAnimationFrame(() => { giro = 0; if (vivo && ora.accese) applica() }) })
  applica(); if (!fuori) { ro.observe(campo); if (stage) ro.observe(stage) }
  return { update(n: Opzioni) { ora = n; applica() }, destroy() { vivo = false; cancelAnimationFrame(giro); ro.disconnect(); spegni() } }
}
/** Una lettera smuove la scena sopra il cursore; l'invio la scuote tutta. */
export const batti = (campo: HTMLElement | undefined, area: HTMLTextAreaElement | undefined): void => { if (campo && area) attivi.get(campo)?.tasto(area) }
export const soffia = (campo: HTMLElement | undefined): void => { if (campo) attivi.get(campo)?.soffio() }
