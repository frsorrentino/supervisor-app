// app-percorsi-in-dolphin-31-12 (Franz 31/12 11:41: «che una directory come quella dell'immagine sia un link che apre dolphin al percorso
// del file»): il testo in codice che è tutto un percorso di questo PC. Il file non si apre mai: il relay lo mostra nella sua cartella.

/** Le cartelle di primo livello di Linux e del Mac: senza questo elenco anche «/v1/messages» o «/api/state» sembrano percorsi. */
const RADICI = /^\/(home|root|etc|usr|var|tmp|opt|mnt|media|srv|run|proc|sys|dev|boot|lib|lib64|bin|sbin|nix|snap|data|Users|Applications|Library|Volumes|System|private)\/./
/** Segnaposto, metacaratteri della shell e caratteri di controllo: è un comando o un esempio, non un percorso. */
const NO = /[\p{Cc}<>|*$;"`\\…]|&&|\.\.\./u
/** Dopo uno spazio un'opzione o un altro percorso: è un comando con i suoi argomenti. */
const ARGOMENTI = /\s(--?\w|~?\/)/
const PROGRAMMA = /\/s?bin\/[^/\s]+\s/

/** Il percorso, se il testo è tutto lì (anche con spazi, anche con «:42» in fondo); altrimenti null. */
export function percorso(testo: string): string | null {
  const s = testo.trim()
  if (s.length > 4096 || !(s.startsWith('~/') || RADICI.test(s))) return null
  return NO.test(s) || ARGOMENTI.test(s) || PROGRAMMA.test(s) ? null : s
}

export type PezzoRiga = { s: string; percorso: string | null }

/** Un blocco di codice a pezzi: le righe che sono tutte un percorso da sole, il resto unito. Messi in fila ridanno il testo identico. */
export function righePercorso(testo: string): PezzoRiga[] {
  const out: PezzoRiga[] = []
  const testoSolo = (s: string) => { const u = out[out.length - 1]; if (!s) return; if (u && !u.percorso) u.s += s; else out.push({ s, percorso: null }) }
  testo.split('\n').forEach((riga, i) => {
    if (i) testoSolo('\n')
    const p = percorso(riga)
    if (!p) return testoSolo(riga)
    const da = riga.indexOf(p)
    testoSolo(riga.slice(0, da)); out.push({ s: p, percorso: p }); testoSolo(riga.slice(da + p.length))
  })
  return out
}

/** L'avviso dopo il clic: null se il PC l'ha mostrato, undefined se è un altro rifiuto (vale il testo del PC). */
export function avvisoPercorso(r: { ok: boolean; shown?: string | null }, parole: { cartella: string; niente: string }): string | null | undefined {
  if (r.ok) return r.shown === 'parent' ? parole.cartella : null
  return r.shown === 'none' ? parole.niente : undefined
}
