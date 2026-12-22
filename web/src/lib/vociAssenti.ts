import type { Question, Session, State } from './contract'
import { allowAllVisible } from './questionRules'

// Le voci che l'app non offre più quando il relay dice che non ci sono (app-issue4-cause-app-26-11, contratto 1.161, issue #4), porta
// di VociAssenti.kt: «Chat about this», «Scrivi», «Consenti sempre», la notte, Riapri, gli slash e Chiudi.

/** «Chat about this»: solo se c'è in fondo al dialogo; senza `foot` come prima. Mai su un dialogo che il relay non riconosce (1.181). */
export const chat = (q: Question): boolean => !q.unreadable && (q.foot == null || q.foot.includes('chat'))
/** «Scrivi»: solo se il dialogo ha «Type something.»; senza `foot` come prima. */
export const type = (q: Question): boolean => !q.unreadable && (q.foot == null || q.foot.includes('type'))
/** «Consenti sempre»: le regole di sempre e `allow_all` che non dice false. */
export const allowAll = (q: Question): boolean => allowAllVisible(q)
/** La notte: `ops` ha `night` solo con un rapporto su disco; senza `ops` come prima. */
export const night = (ops: string[] | null | undefined): boolean => ops == null || ops.includes('night')
/** Riapri: mai su una sessione che c'è ed è aperta; una chiusa, o che lo stato non porta più, la decide il PC. */
export const reopen = (s: Session | null | undefined): boolean => s == null || s.state === 'gone'
/** Uno slash va solo a una sessione che c'è ed è aperta. */
export const slash = (st: State | null | undefined, name: string): boolean => !!st?.sessions?.some(s => s.name === name && s.state !== 'gone')
/**
 * Chiudi (app-chiudi-sessioni-ferme-26-11, contratto del relay dal 20/11, scelta di Franz): una sessione ferma con la finestra aperta
 * sul PC (`attached`) si chiude, come con `supervisor close`. Il blocco vale solo con `at_pc` (attaccata e un tasto negli ultimi
 * 120 s) o con `close_preview` → `blocked_by` busy, question, background o gone. Come VociAssenti.close.
 */
export const BLOCKING = ['busy', 'question', 'background', 'gone']
export const close = (s: Session, blockedBy: string | null = null): boolean => !s.at_pc && !BLOCKING.includes(blockedBy ?? '')
/** Il rifiuto del PC per del testo scritto a mano nella casella della sessione: il nome della sessione, o null. */
export function typedIn(text: string | null | undefined): string | null {
  const m = /casella di «([^»]+)» c'è del testo digitato/.exec(text ?? '')
  return m ? m[1] : null
}
