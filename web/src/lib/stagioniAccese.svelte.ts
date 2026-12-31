import { leggiAccese, salvaAccese } from './stagioni'

// L'interruttore «Stagioni nel campo» (app-campo-stagioni-30-12): vale subito, senza ricaricare, e resta nel browser.
export const stagioni = $state({ accese: leggiAccese() })
export function accendi(v: boolean): void { stagioni.accese = v; salvaAccese(v) }
