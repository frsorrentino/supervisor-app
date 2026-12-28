// app-schede-urgenti-28-12 (contratto 1.193; Franz 28/12 alle 20:03 via master, disegno idea-6): una scheda può essere urgente per tre
// motivi soli, una falla aperta, un sito fermo, una scadenza entro oggi, e sta in cima a «Per te» con una riga in parole semplici. Chi
// chiede lo scrive; qui non si deduce niente. La stessa regola di Urgenti.kt, coi casi di core/src/test/resources/urgenti-cases.json.
import type { Urgency } from './contract'
import type { Advice, Voce } from './perTe'
import type { Cat } from './homeCats'
import { lookOf } from './tiAspetta'
import { t } from './t'

export type Reason = 'falla' | 'fermo' | 'scadenza' | 'altro'
/** Un motivo che questa versione non conosce resta urgente, con l'icona generica. */
export const reasonOf = (u: Urgency): Reason => (u.reason === 'falla' || u.reason === 'fermo' || u.reason === 'scadenza' ? u.reason : 'altro')

/** Le urgenti di una sessione e le altre, ognuna nel suo ordine (voci() mette già le urgenti per prime). */
export const splitUrgent = <V extends Voce>(items: readonly V[]): { urgent: V[]; rest: V[] } =>
  ({ urgent: items.filter(v => !!v.wait.urgency), rest: items.filter(v => !v.wait.urgency) })

/**
 * Bacheca parte chiusa: con un'urgente non ancora vista si mostra aperta, se no la scheda in cima non si vedrebbe. L'ordine salvato non
 * cambia. Chiusa a mano resta chiusa fino alla prossima (la regola di «Per te», riquadri.ts, con le sole urgenti: `URGENT_BOX`).
 */
export const URGENT_BOX = '·bacheca-urgenti'
export const withUrgent = (cats: Cat[], urgent: boolean): Cat[] => (urgent ? cats.map(c => (c.id === 'you' && !c.open ? { ...c, open: true } : c)) : cats)

/** Il nome del tasto: il numero davanti ha senso solo fra più risposte, e un ok consigliato è una sola («Approva», non «1 · Approva»). */
export const mainLabel = (v: Pick<Voce, 'main' | 'wait'>): string =>
  (v.wait.actions ?? []).filter(a => lookOf(a) === 'option').length === 1 ? (v.main?.label ?? '').replace(/^1 · /, '') : (v.main?.label ?? '')

export type OpenFor = { n: number; unit: 'min' | 'h' | 'g' }
/** Da quanto è aperta, a parole: le ore fino a due giorni («30 ore» dice più di «1 giorno»), poi i giorni. */
export function openFor(seconds: number): OpenFor {
  if (seconds < 3600) return { n: Math.max(1, Math.floor(seconds / 60)), unit: 'min' }
  if (seconds < 172800) return { n: Math.floor(seconds / 3600), unit: 'h' }
  return { n: Math.floor(seconds / 86400), unit: 'g' }
}

export type Undo = 'si' | 'no' | 'in-parte'
/** Se si annulla, accanto al consiglio di fare qualcosa; con «non approvare», o senza consiglio, niente. */
export const undoOf = (a: Advice | null, undo: string | null | undefined): Undo | null =>
  a && a.approve !== false && (undo === 'si' || undo === 'no' || undo === 'in-parte') ? undo : null

/** «albo, aperta da 30 ore. Consiglio: approva, si può annullare»; nella sua sessione comincia da «Aperta». */
export function openText(v: Voce, now: number, session: string | null): string {
  const o = openFor(now - v.since), open = t.urgentOpen(o.n, o.unit), a = v.advice
  const head = session ? `${session}, ${open}` : open.charAt(0).toUpperCase() + open.slice(1)
  if (!a) return head
  const what = a.option != null ? a.option : a.approve ? t.urgentApprove : t.urgentReject
  const undo = undoOf(a, v.wait.card?.undo)
  return `${head}. ${t.urgentAdvice(what)}${undo ? `, ${t.urgentUndo[undo]}` : ''}`
}
