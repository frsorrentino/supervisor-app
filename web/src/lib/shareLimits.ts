import type { State } from './contract'

// Quanto può pesare un allegato e cosa farne: porta di ShareLimits.kt. Il nodo unico di /share (contratto 1.19) codifica il file due volte in
// base64, circa 16/9 del file; con i pezzi (contratto 1.48) vale il tetto sul file intero, `max_parts_bytes`.
// app-file-originali-02-12 (Franz 02/12 19:06, «L'app deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli, ma non
// puoi ridurli all'insaputa dell'utente o senza che lo voglia lui»): un'immagine parte originale come un file ('image'); oltre il limite si
// propone di ridurla ('shrinkOffer') e si riduce solo col sì; un altro file oltre il limite è 'tooBig'.
// app-note-supervisor-01-01: un file di 0 byte è 'empty', prima di tutto il resto: il PC lo rifiuta, e si dice prima di mandarlo.
type Share = NonNullable<State['share']>

/** Nonce (12 byte) e tag (16 byte) di AES-GCM. */
const GCM_BYTES = 28
/** Le chiavi e le virgolette del JSON, `mime` e un nome fino a 120 caratteri anche non ASCII. */
const JSON_BYTES = 1024

function singleBytes(maxEnc: number): number {
  if (maxEnc <= 0) return 0
  const plain = 3 * Math.floor(maxEnc / 4) - GCM_BYTES - JSON_BYTES
  return Math.max(0, 3 * Math.floor(plain / 4))
}

/** Il limite di un allegato in byte: con i pezzi il tetto sul file intero, senza quello del nodo unico; 0 senza relay che lo dica. */
export function maxFileBytes(share: Share | null | undefined): number {
  if (!share) return 0
  if (share.parts && share.max_parts_bytes != null) return share.max_parts_bytes
  return singleBytes(share.max_bytes)
}

export type Incoming = 'image' | 'file' | 'tooBig' | 'shrinkOffer' | 'notSupported' | 'empty'

export function incoming(mime: string | null | undefined, size: number, share: Share | null | undefined): Incoming {
  if (size === 0) return 'empty'
  const max = maxFileBytes(share)
  if (mime?.startsWith('image/')) return max > 0 && size > max ? 'shrinkOffer' : 'image'
  if (!share?.any) return 'notSupported'
  return size > max ? 'tooBig' : 'file'
}

/** La riduzione che l'utente ha scelto: lato lungo 1600 px, JPEG q85, come ImageShrink del telefono; il browser raddrizza l'EXIF. */
export async function shrinkJpeg(f: Blob, longSide = 1600): Promise<Blob> {
  const img = await createImageBitmap(f)
  const k = Math.min(1, longSide / Math.max(img.width, img.height))
  const c = document.createElement('canvas')
  c.width = Math.max(1, Math.round(img.width * k))
  c.height = Math.max(1, Math.round(img.height * k))
  c.getContext('2d')?.drawImage(img, 0, 0, c.width, c.height)
  img.close()
  return await new Promise((ok, ko) => c.toBlob(b => (b ? ok(b) : ko(new Error('jpeg'))), 'image/jpeg', 0.85))
}
