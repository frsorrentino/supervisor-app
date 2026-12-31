import { leggiAccese, leggiScelta, prossima, salvaAccese, salvaScelta, stagioneDi, type Stagione } from './stagioni'

// L'interruttore «Stagioni nel campo» (app-campo-stagioni-30-12) e la stagione scelta col tasto (app-stagioni-bozza-31-12): valgono subito, senza ricaricare, in tutti i
// campi aperti, e restano nel browser. `scelta` null segue la data.
export const stagioni = $state<{ accese: boolean; scelta: Stagione | null }>({ accese: leggiAccese(), scelta: leggiScelta() })
export function accendi(v: boolean): void { stagioni.accese = v; salvaAccese(v) }
export function scegli(s: Stagione | null): void { stagioni.scelta = s; salvaScelta(s); if (!stagioni.accese) accendi(true) }
/** Il tocco sul tasto: la stagione dopo quella che si vede; da spenta si riaccende. */
export function avanti(): void { if (stagioni.accese) scegli(prossima(stagioni.scelta ?? stagioneDi(new Date()))); else accendi(true) }
