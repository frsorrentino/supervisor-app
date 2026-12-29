import type { FileStore } from './fileStore'

// app-firebase-leggero-28-12 (contratto 1.195): una PNG si guarda nella copia WebP senza perdita, gli stessi punti con meno byte; quello
// che esce dalla pagina (apri, salva, copia, condividi) è sempre l'originale. Stanno nello stesso deposito, sotto due chiavi.
const ORIG = '\u0000originale'

/** Si chiede leggera solo una PNG, e solo sul bus di Firebase: in casa, dal relay, non serve. */
export const wantsLight = (path: string, lean: boolean): boolean => lean && /\.png$/i.test(path)

/** Dove sta (o andrà) l'originale: la chiave di sempre, se lì non c'è una copia leggera. */
export function originalKey(st: FileStore, key: string, path: string, lean: boolean): string {
  if (!wantsLight(path, lean)) return key
  const r = st.peek(key)
  return r && !r.light ? key : key + ORIG
}

/** Per guardare: con l'originale già qui non si chiede altro. */
export const seenKey = (st: FileStore, key: string): string => (!st.peek(key) && st.peek(key + ORIG) ? key + ORIG : key)
