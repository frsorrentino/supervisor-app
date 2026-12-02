import type { Session, State } from './contract'
import { approves } from './questionRules'
import { stop } from './strongAlert'

// L'avviso delle altre sessioni nella chat di una sessione, porta di Elsewhere.kt: prima chi ti aspetta, poi un turno
// finito, una volta sola e solo se recente, delle sessioni che segui o a cui hai scritto. Mai la sessione aperta.
/**
 * Le finestre sovrapposte, l'icona delle altre sessioni (app-header-altre-sessioni-02-12, proposta E scelta da Franz il 02/12 alle
 * 23:28, «ok finestre sovrapposte»): la quarta icona della riga, il riquadro della master e l'avviso. La mano resta solo a «Per te».
 * Gli stessi tracciati di ic_windows.xml del telefono.
 */
export const WINDOWS = [
  'M8 7.6V5.6C8 4.7 8.7 4 9.6 4h9.8c.9 0 1.6.7 1.6 1.6v8.8c0 .9-.7 1.6-1.6 1.6H17',
  'M4.6 8h10.8c.9 0 1.6.7 1.6 1.6v8.8c0 .9-.7 1.6-1.6 1.6H4.6C3.7 20 3 19.3 3 18.4V9.6C3 8.7 3.7 8 4.6 8z',
  'M3 11.6h14',
]

export type Alert = { type: 'waiting'; sessions: string[]; requests: string[] } | { type: 'finished'; session: string; at: number }

export const key = (a: Alert): string => (a.type === 'waiting' ? 'w:' + a.sessions.join(',') : `f:${a.session}@${a.at}`)
/** Le chiavi da segnare come viste alla chiusura con la ✕ o con lo scorrimento: ogni richiesta in attesa, o l'esito. */
export const keys = (a: Alert): string[] => (a.type === 'waiting' ? a.requests : [key(a)])

/** Oltre questo tempo un esito non è più una novità. */
export const FRESH_S = 600

export function alert(state: State, current: string, now: number, mine: Set<string>, seen: Set<string>): Alert | null {
  const others = state.sessions.filter(s => s.name !== current && s.state !== 'gone')
  // Contratto 1.68: chi è ferma per Franz conta come una domanda.
  const waiting = others.flatMap(s => { const at = s.question?.asked_at ?? stop(s)?.at; return at == null ? [] : [{ n: s.name, at }] })
    .sort((a, b) => a.at - b.at)
  // Franz 23/10: chiuso con la ✕ o con lo scorrimento, torna solo quando arriva una richiesta nuova: ogni richiesta ha la
  // sua chiave in `seen`; una risposta altrove non lo fa tornare.
  const requests = waiting.map(x => `w:${x.n}@${x.at}`)
  if (waiting.length && requests.some(k => !seen.has(k))) return { type: 'waiting', sessions: waiting.map(x => x.n), requests }
  return others.filter(s => s.state === 'idle' && (s.followed || mine.has(s.name)))
    .flatMap(s => (s.outcome && now - s.outcome.at <= FRESH_S ? [{ type: 'finished' as const, session: s.name, at: s.outcome.at }] : []))
    .filter(a => !seen.has(key(a)))
    .reduce<Alert | null>((m, a) => (m == null || a.at > (m as { at: number }).at ? a : m), null)
}

/**
 * Dentro Studio (`/embed`, Franz 24/10 21:38) la striscia non può aprire la sessione: diventa una scheda con la richiesta
 * stessa e un link alla web app. `text` = la domanda o il needs-you (o la voce bloccante del turno), `at` = da quando;
 * `href` = la sessione (`?s=`) o, con più d'una, la coda.
 */
export type Away = { text: string | null; at: number | null; href: string; more: number }
export function away(a: Alert, sessions: Session[], origin: string): Away | null {
  if (a.type !== 'waiting' || !a.sessions.length) return null
  const s = sessions.find(x => x.name === a.sessions[0])
  const ask = s?.question ? { text: approves(s.question) ?? s.question.text, at: s.question.asked_at } : s ? stop(s) : null
  const href = a.sessions.length === 1 ? `${origin}/?s=${encodeURIComponent(a.sessions[0])}` : `${origin}/?page=queue`
  return { text: ask?.text?.trim() || null, at: ask?.at || null, href, more: a.sessions.length - 1 }
}

