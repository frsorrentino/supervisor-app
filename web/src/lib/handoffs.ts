import type { Handoff, Handoffs } from './contract'

// La vista «Passaggi» delle viste agenti (contratto 1.179, Handoff; mockup viste-agenti.html): per una sessione gli scambi con le altre,
// talk e SendMessage, dal più recente, ognuno con l'esito del primo fine turno di chi l'ha ricevuto. Il «perso per strada» del mockup
// non c'è: non si ricava dai dati senza un giudizio.

const str = (x: unknown) => (typeof x === 'string' ? x : '')

/** La risposta dell'op `handoffs`; null se non è JSON o non ha `items`. Campi mancanti diventano vuoti. */
export function parseHandoffs(text: string): Handoffs | null {
  try {
    const j = JSON.parse(text) as Partial<Handoffs> & { items?: Partial<Handoff>[] }
    if (!j || !Array.isArray(j.items)) return null
    return {
      at: Number(j.at) || 0, session: str(j.session),
      items: j.items.map((i): Handoff => ({
        id: str(i.id), from: str(i.from), to: str(i.to), at: Number(i.at) || 0, via: str(i.via) || 'talk', status: str(i.status) || 'delivered',
        text: str(i.text), files: Array.isArray(i.files) ? i.files.filter(f => f && typeof f.path === 'string').map(f => ({ name: str(f.name) || f.path.split('/').pop() || f.path, path: f.path })) : [],
        outcome: i.outcome && typeof i.outcome === 'object' ? { line: i.outcome.line ?? null, type: i.outcome.type ?? null, at: Number(i.outcome.at) || 0 } : null,
      })),
    }
  } catch { return null }
}

/** Per la sessione aperta: un passaggio ricevuto (`in`) o mandato (`out`). */
export const roleOf = (h: Pick<Handoff, 'from'>, session: string): 'in' | 'out' => (h.from === session ? 'out' : 'in')

export type OutcomeTone = 'good' | 'wait' | 'red' | 'busy' | 'muted'
/** Il colore dell'esito dal Tipo (chiavi della 1.152): fatto e pubblicato verdi, aspetta ambra, problema rosso, in corso blu. */
export function outcomeTone(type: string | null | undefined): OutcomeTone {
  return type === 'shipped' || type === 'done' ? 'good' : type === 'waiting' ? 'wait' : type === 'problem' ? 'red' : type === 'running' ? 'busy' : 'muted'
}
