import { describe, expect, it } from 'vitest'
import { incoming, maxFileBytes } from './shareLimits'

// app-file-originali-02-12 (Franz 02/12 19:06, «L'app deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli, ma non
// puoi ridurli all'insaputa dell'utente o senza che lo voglia lui»): gli stessi casi di ShareLimitsTest in Kotlin.
describe('limiti degli allegati', () => {
  const parts = { max_bytes: 1_500_000, any: true, parts: true, max_parts_bytes: 52_428_800, multi: 5 }
  const single = { max_bytes: 1_500_000, any: true }

  it('il limite del nodo unico di oggi è circa 843 KB, con i pezzi il tetto sul file intero', () => {
    expect(maxFileBytes(single)).toBe(842_961)
    expect(maxFileBytes(parts)).toBe(52_428_800)
    expect(maxFileBytes(null)).toBe(0)
  })

  it("un'immagine entro il limite parte originale", () => {
    expect(incoming('image/jpeg', 8_000_000, parts)).toBe('image')
    expect(incoming('image/png', 52_428_800, parts)).toBe('image')
  })

  it("un'immagine oltre il limite si propone ridotta, mai ridotta in silenzio", () => {
    expect(incoming('image/jpeg', 52_428_801, parts)).toBe('shrinkOffer')
    expect(incoming('image/jpeg', 3_000_000, single)).toBe('shrinkOffer')
    expect(incoming('image/jpeg', 800_000, single)).toBe('image')
  })

  it('un altro file oltre il limite è troppo grande e non si riduce', () => {
    expect(incoming('application/pdf', 60_000_000, parts)).toBe('tooBig')
    expect(incoming('application/pdf', 60_000, parts)).toBe('file')
    expect(incoming('application/pdf', 60_000, { max_bytes: 1_500_000 })).toBe('notSupported')
  })
})
