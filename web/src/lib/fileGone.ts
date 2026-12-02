// Il file non c'è più sul PC (app-file-mancante-24-11, Franz 24/11 21:08: «cos'è questo missing or unreadable che mi appare spesso?»):
// citato nella conversazione e poi spostato o cancellato. Il relay lo dice con «missing or unreadable». Non torna da solo: la web lo
// segna non disponibile, non lo richiede e lo dice in italiano col nome, solo al tocco. FileRefusal.gone sul telefono.
export const fileGone = (reason: string | null | undefined): boolean => !!reason && /missing or unreadable|no such file/i.test(reason)

/** «too large: <byte>», con la 1.34 anche « max <byte>»: la misura del file e il tetto (FileRefusal.tooLarge). */
export function tooLarge(reason: string | null | undefined): { bytes: number; max: number | null } | null {
  const m = /too large:\s*(\d+)(?:\s*max\s*(\d+))?/i.exec(reason ?? '')
  return m ? { bytes: Number(m[1]), max: m[2] ? Number(m[2]) : null } : null
}

/** Contratto 1.171 (app-file-originali-ricevuti-02-12): «… reduced from <byte> bytes», i byte dell'originale; null per un file com'era. */
export function reducedFrom(text: string | null | undefined): number | null {
  const m = /reduced from\s*(\d+)\s*bytes/i.exec(text ?? '')
  return m ? Number(m[1]) : null
}

export type Why = 'notImage' | 'frames' | 'pixels' | 'tooLarge' | 'notEven640' | 'other'

/** Contratto 1.171: perché il relay non sa ridurre un file, «cannot reduce: <perché>», uguale in ogni lingua; null per un altro rifiuto. */
export function cannotReduce(reason: string | null | undefined): Why | null {
  const m = /cannot reduce:\s*(.*)/i.exec(reason ?? '')
  if (!m) return null
  const w = m[1].trim().toLowerCase()
  if (w.startsWith('not an image')) return 'notImage'
  if (w.startsWith('an image with more than one frame')) return 'frames'
  if (w.startsWith('too many pixels')) return 'pixels'
  if (w.startsWith('too large to read')) return 'tooLarge'
  if (w.includes('640 px')) return 'notEven640'
  return 'other'
}

/** Il nome che si legge nell'avviso: l'ultima parte del percorso. */
export const fileName = (path: string): string => path.replace(/\/+$/, '').split('/').pop() || path

/** I file spariti, per sessione e percorso: il tocco dice l'avviso senza chiedere di nuovo il file al PC. */
export class GoneFiles {
  private gone = new Set<string>()
  private k = (session: string | null, path: string) => `${session ?? ''}\n${path}`
  has(session: string | null, path: string): boolean { return this.gone.has(this.k(session, path)) }
  add(session: string | null, path: string): void { this.gone.add(this.k(session, path)) }
}
