import type { State, Suggestion } from './contract'

// La scheda «Suggerimenti della master» (Franz 24/10 19:46, scheda A del mockup; contratto 1.84): al massimo tre, dal più
// recente, senza quelli già toccati da questo dispositivo né quelli scaduti. Stessa regola di Suggestions.kt.
// Contratto 1.88 (la coda, Franz 26/10 20:44): prima per `rank` (assente o fuori 0-9 = 5), poi dalla più recente; fra le
// tre al massimo due dello stesso tipo, ma se la coda non ha altro si riempie con le scartate.
export const MAX_SHOWN = 3
// Contratto 1.172: la nota «Heads up» che Claude Code scrive sopra il campo di una sessione, col suo rimedio.
export const HEADS_UP = 'heads_up'
// I quattro del 1.84 e i sei della coda (documento suggerimenti-coda, §8.1), più le note del 1.172; un tipo fuori lista si mostra neutro.
export const KINDS = ['recurring', 'cleanup', 'deadline', 'quota', 'choice', 'followup', 'unsaved', 'waiting', 'idea', 'proposal', 'observe', 'reminder', HEADS_UP] as const
export const known = (kind: string) => (KINDS as readonly string[]).includes(kind)

export const MAX_PER_KIND = 2
const rank = (s: Suggestion) => (s.rank != null && s.rank >= 0 && s.rank <= 9 ? s.rank : 5)

export function visible(st: State, done: Set<string>, now: number): { shown: Suggestion[]; total: number; all: Suggestion[] } {
  const all = (st.suggestions ?? []).filter(s => !done.has(s.id) && (s.expires_at == null || s.expires_at > now)).sort((a, b) => rank(a) - rank(b) || b.at - a.at)
  const shown: Suggestion[] = []
  for (const s of all) if (shown.length < MAX_SHOWN && shown.filter(x => x.kind === s.kind).length < MAX_PER_KIND) shown.push(s)
  for (const s of all) if (shown.length < MAX_SHOWN && !shown.includes(s)) shown.push(s)
  return { shown: all.filter(s => shown.includes(s)), total: all.length, all }
}

// I tasti di una `choice`: le sue 2-4 etichette; altrimenti nessuno, e la voce ha Accetta come le altre.
export const options = (s: Suggestion): string[] => (s.kind === 'choice' && s.options && s.options.length >= 2 && s.options.length <= 4 ? s.options : [])

// Che cosa manda Accetta (app-suggerimento-scelta-24-12): su una scelta l'opzione selezionata, e senza niente, perché un accept senza
// opzione lasciava {choice} nel prompt e il 22/12 un tocco solo ha cambiato due siti in produzione; sulle altre voci accept. Come Suggestions.accept.
export const accept = (s: Suggestion, picked: string | null | undefined): { action: 'accept' } | { action: 'choose'; choice: string } | null =>
  s.kind !== 'choice' ? { action: 'accept' } : picked != null && options(s).includes(picked) ? { action: 'choose', choice: picked } : null

// La fascia «Avvisi e suggerimenti» in cima alla home (app-avvisi-posizione-02-12, proposta B, la consigliata, 03/12): le voci della scheda
// nel loro ordine, una aperta per intero coi tasti Accetta, Parliamone e Scarta, le altre in riga; un tocco su una riga la apre lì. Aperta
// quella toccata finché c'è; se non c'è più (risposta, scaduta, tolta da un altro dispositivo) la prima. Come Suggestions.bandOpen.
export const bandOpen = (v: { shown: Suggestion[] }, tapped: string | null): string | null => (v.shown.find(s => s.id === tapped) ?? v.shown[0])?.id ?? null

// Di chi parla la voce: la sessione di una nota `heads_up`; le altre non ne hanno, e la riga dice il tipo.
export const who = (s: Suggestion): string | null => (s.kind === HEADS_UP && s.session?.trim() ? s.session.trim() : null)

// Il rimedio che Accetta manda alla sessione di una nota `heads_up`, su una riga; null per le altre voci o se manca.
export const remedy = (s: Suggestion): string | null => (s.kind === HEADS_UP ? s.remedy?.replace(/\s+/g, ' ').trim() || null : null)

// Le voci oltre le prime tre, per «Altri N» in Bacheca, dove i suggerimenti si aprono da soli coi primi tre (proposte A e B).
export const others = (v: { shown: Suggestion[]; total: number }): number => Math.max(0, v.total - v.shown.length)

// La sottosezione «Avvisi e suggerimenti» chiusa si riapre da sola per un avviso Heads up nuovo (app-avvisi-posizione-02-12, 03/12); un
// suggerimento nuovo cambia solo il numero. `seen`: gli id delle note già viste su questo dispositivo. Torna se riaprire e gli id da
// ricordare, le note di adesso: quelle uscite si dimenticano, così il ricordo non cresce. Come Suggestions.bandSeen.
// Le schede del carosello della sottosezione (app-avvisi-posizione-02-12, Franz 03/12 11:57, «i suggerimenti siano scorrevoli
// orizzontalmente uno alla volta»): tutta la coda, prima gli avvisi Heads up e poi i suggerimenti, ognuno dal più recente. Come
// Suggestions.carousel.
export const carousel = (all: Suggestion[]): Suggestion[] => [...all].sort((a, b) => Number(a.kind !== HEADS_UP) - Number(b.kind !== HEADS_UP) || b.at - a.at)

export function bandSeen(all: Suggestion[], seen: Iterable<string>): { reopen: boolean; seen: string[] } {
  const had = new Set(seen)
  const heads = [...new Set(all.filter(s => s.kind === HEADS_UP).map(s => s.id))]
  return { reopen: heads.some(id => !had.has(id)), seen: heads }
}
