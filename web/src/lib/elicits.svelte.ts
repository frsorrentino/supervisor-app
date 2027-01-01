import type { CmdResult, Elicitation } from './contract'
import { inTerminal, refusal, type Values } from './elicit'

// Le risposte alle domande MCP in viaggio (app-domanda-terminale-01-01, contratto 1.200), una sola memoria per la home, la chat e «Ti
// aspettano»: la stessa domanda si può aprire da più posti. Come ElicitAnswers.kt. Una domanda rimasta nel terminale tiene la scheda
// mentre il relay scrive (fino a 20 s), e un rifiuto si legge lì coi valori scritti; una che aspetta ancora sparisce subito, come prima.
type Answer = (e: Elicitation, action: 'accept' | 'decline', values: Values) => void
class Elicits {
  /** Le domande che si vedono adesso: le mette App, le legge la scheda di un permesso coperto. */
  open = $state.raw<Elicitation[]>([])
  /** L'ora di App, così «da 3 min» e il conto camminano anche dentro la scheda di un permesso. */
  now = $state(Math.floor(Date.now() / 1000))
  sending = $state.raw<ReadonlySet<string>>(new Set())
  done = $state.raw<ReadonlySet<string>>(new Set())
  refused = $state.raw<Readonly<Record<string, string>>>({})
  answer: Answer = () => {}
}
export const elicits = new Elicits()
/** Solo per le prove: la memoria è del modulo. */
export function resetElicits() { elicits.open = []; elicits.sending = new Set(); elicits.done = new Set(); elicits.refused = {} }

const without = (s: ReadonlySet<string>, id: string) => new Set([...s].filter(x => x !== id))

export const visibleElicits = (open: Elicitation[]): Elicitation[] =>
  open.filter(e => !elicits.done.has(e.id) && (inTerminal(e) || !elicits.sending.has(e.id)))

/** Manda la risposta e ne segue l'esito; un secondo tocco mentre viaggia non manda niente. Vero se il relay l'ha presa. */
export async function answerElicit(e: Elicitation, send: () => Promise<CmdResult | null>): Promise<boolean> {
  if (elicits.sending.has(e.id)) return false
  elicits.sending = new Set([...elicits.sending, e.id])
  elicits.refused = Object.fromEntries(Object.entries(elicits.refused).filter(([k]) => k !== e.id))
  const r = await send()
  if (r?.ok) elicits.done = new Set([...elicits.done, e.id])
  else elicits.refused = { ...elicits.refused, [e.id]: refusal(e.id, r?.text ?? null) }
  elicits.sending = without(elicits.sending, e.id)
  return !!r?.ok
}
