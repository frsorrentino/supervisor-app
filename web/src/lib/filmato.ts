import type { FilmWord, State } from './contract'

// app-filma-28-12 (contratto 1.194; disegno idea-5, scelto da Franz il 28/12): un filmato allegato si carica subito, il PC ne legge le
// parole (`film_words`) e la persona le rilegge prima di mandare. Le regole, gemelle di Filmato.kt, coi casi di filmato-cases.json.

/** Cosa ha letto il PC: `voice` null se non si sa, `why` perché le parole mancano. */
export type Letto = { duration: number | null; voice: boolean | null; words: FilmWord[]; why: string | null }
/** Un filmato già sul PC: l'id di /share, le parole rilette (null = le legge il PC da solo) e quando è salito. */
export type Pronto = { id: string; words: FilmWord[] | null; read: boolean; at: number }
/** Da dove arriva: «Rifai» riapre la stessa strada. */
export type Origine = 'film' | 'gallery' | 'file' | null
/** Il foglio del filmato, dato dall'app a chi allega (contesto `FILMATO`): 'again' è «Rifai». */
export type Foglio = {
  on: () => boolean
  ask: (f: File, o: { to: string | null; text: string; from: Origine; attach?: boolean }) => Promise<Pronto | 'again' | null>
  /** La fotocamera, da un ingresso che sta nel foglio e non nel campo: girando il telefono il campo viene rifatto, il filmato no. */
  shoot: (take: (files: File[]) => void) => void
  /** Manda alla sessione per nome, anche se il campo da cui è partito non c'è più. */
  send: (to: string, f: File, text: string) => void
}
export const FILMATO = Symbol('filmato')

const EXT = /\.(mp4|m4v|mov|webm|mkv|3gp|avi)$/i
export const isFilm = (mime: string, name: string): boolean =>
  mime.startsWith('video/') || ((!mime || mime === 'application/octet-stream') && EXT.test(name))

/** Senza l'op (un PC di prima, un ospite) un filmato è un file come gli altri, e le parole le legge comunque il PC se sa farlo. */
export const filmsOn = (st: Pick<State, 'ops' | 'share'>): boolean => !!st.share?.any && !!st.ops?.includes('film_words')

export const minute = (s: number): string => `${Math.floor(s / 60)}:${String(Math.floor(s) % 60).padStart(2, '0')}`

export function readWords(text: string): Letto | null {
  try {
    const d = JSON.parse(text)
    if (!d || typeof d !== 'object' || Array.isArray(d)) return null
    return { duration: d.duration ?? null, voice: d.voice ?? null, words: Array.isArray(d.words) ? d.words : [], why: d.why ?? null }
  } catch { return null }
}

/** words: ci sono frasi da rileggere; silent: nel filmato non si parla; unread: il PC non le ha lette. In ogni caso si manda. */
export const stateOf = (l: Letto | null): 'words' | 'silent' | 'unread' => (!l || l.why ? 'unread' : l.words.length ? 'words' : 'silent')

/** Le frasi come le vuole `report`: niente vuote, al più 400 da 600 caratteri. Tutte tolte = un elenco vuoto, che il PC rispetta. */
export const clean = (ws: readonly FilmWord[]): FilmWord[] =>
  ws.map(w => ({ from: w.from, to: w.to, text: w.text.trim().slice(0, 600) })).filter(w => w.text).slice(0, 400)

/** Il PC tiene 30 minuti un filmato di cui ha letto le parole, 10 uno solo caricato: con un margine, poi si ricarica. */
export const fresh = (p: Pick<Pronto, 'read' | 'at'>, now: number): boolean => now - p.at < (p.read ? 1500 : 480)

/** Contratto 1.194: le parole valgono con un filmato solo nel `report` (anche insieme a delle foto); con due il relay le ignora. */
export const soleWords = (xs: readonly (FilmWord[] | undefined)[]): { words?: FilmWord[] } => { const w = xs.filter(x => x !== undefined); return w.length === 1 ? { words: w[0] } : {} }

const pronti = new WeakMap<File, Pronto>()
export const segna = (f: File, p: Pronto): void => { pronti.set(f, p) }
export const pronto = (f: File, now: number): Pronto | null => { const p = pronti.get(f); return p && fresh(p, now) ? p : null }
/** Le parole rilette restano anche quando il filmato sul PC è scaduto e va caricato di nuovo. */
export const rilette = (f: File): FilmWord[] | null => pronti.get(f)?.words ?? null
/** Il posto di un campo d'allegati, per nome: un filmato pronto dopo che il campo è stato rifatto va a quello nuovo, o lo aspetta. */
const posti = new Map<string, (f: File) => void>(), fermi = new Map<string, File[]>()
export function posto(nome: string, prendi: (f: File) => void): () => void {
  posti.set(nome, prendi)
  const xs = fermi.get(nome); fermi.delete(nome); xs?.forEach(prendi)
  return () => { if (posti.get(nome) === prendi) posti.delete(nome) }
}
export function consegna(nome: string, f: File): void {
  const prendi = posti.get(nome)
  if (prendi) prendi(f); else fermi.set(nome, [...(fermi.get(nome) ?? []), f])
}
export const togli = (f: File): void => { pronti.delete(f) }
