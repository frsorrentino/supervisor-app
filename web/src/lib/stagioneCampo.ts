// app-campo-stagioni-30-12: attacca la scena della stagione al campo di scrittura (Composer.svelte). Il codice delle scene si scarica quando la pagina è aperta e
// il browser non ha altro da fare, una volta sola per tutti i campi: aprirsi non costa niente in più.
import type { Motore } from './stagioniMotore'

let codice: Promise<typeof import('./stagioniMotore')> | null = null
const caricata = () => new Promise<void>(ok => { if (document.readyState === 'complete') ok(); else addEventListener('load', () => ok(), { once: true }) })
const libero = () => new Promise<void>(ok => { if ('requestIdleCallback' in globalThis) requestIdleCallback(() => ok(), { timeout: 3000 }); else setTimeout(ok, 600) })
const scarica = () => (codice ??= caricata().then(libero).then(() => import('./stagioniMotore')).catch(e => { codice = null; throw e }))

const attivi = new WeakMap<HTMLElement, Motore>()
export type Opzioni = { accese: boolean; vuota: boolean }

export function stagione(campo: HTMLElement, o: Opzioni) {
  let ora = o, vivo = true, chiesto = false
  // La chat della master dentro Studio (`/embed`) è un'altra pagina, ospite di un altro sito: lì il campo resta com'è.
  const fuori = document.documentElement.classList.contains('night-only')
  function applica() {
    const m = attivi.get(campo)
    if (!ora.accese || fuori) { m?.smonta(); attivi.delete(campo); return }
    if (m) { m.vuota(ora.vuota); return }
    if (chiesto) return
    chiesto = true
    void scarica().then(({ monta }) => { chiesto = false; if (vivo && ora.accese) attivi.set(campo, monta(campo, ora.vuota)) }, () => { chiesto = false })
  }
  applica()
  return { update(n: Opzioni) { ora = n; applica() }, destroy() { vivo = false; attivi.get(campo)?.smonta(); attivi.delete(campo) } }
}
/** Una lettera smuove la scena sopra il cursore; l'invio la scuote tutta. */
export const batti = (campo: HTMLElement | undefined, area: HTMLTextAreaElement | undefined): void => { if (campo && area) attivi.get(campo)?.tasto(area) }
export const soffia = (campo: HTMLElement | undefined): void => { if (campo) attivi.get(campo)?.soffio() }
