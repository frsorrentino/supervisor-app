import { describe, expect, it } from 'vitest'
import { GoneFiles, cannotReduce, fileGone, fileName, reducedFrom, tooLarge } from './fileGone'

// app-file-mancante-24-11: il rifiuto del relay per un file sparito dal PC, il nome per l'avviso e il segno che evita di richiederlo.
describe('file sparito dal PC', () => {
  it('riconosce il rifiuto del relay', () => {
    expect(fileGone('missing or unreadable')).toBe(true)
    expect(fileGone('too large: 3630371')).toBe(false)
    expect(fileGone(null)).toBe(false)
  })
  it("il nome è l'ultima parte del percorso", () =>
    expect(fileName('rino/legale/reinvio-Provincia-2026-11/Verbale-prescrizione-06-2025_pag1_scanner.pdf')).toBe('Verbale-prescrizione-06-2025_pag1_scanner.pdf'))
  it('resta segnato per sessione e percorso', () => {
    const g = new GoneFiles()
    g.add('legale', 'a/b.pdf')
    expect(g.has('legale', 'a/b.pdf')).toBe(true)
    expect(g.has('altro', 'a/b.pdf')).toBe(false)
  })
})

// Contratto 1.171 (app-file-originali-ricevuti-02-12): gli stessi casi di FileRefusalTest in Kotlin.
describe('immagini oltre il tetto e versione ridotta', () => {
  it('il rifiuto dice la misura e il tetto', () => {
    expect(tooLarge('too large: 31457280 max 26214400')).toEqual({ bytes: 31457280, max: 26214400 })
    expect(tooLarge('too large: 3630371')).toEqual({ bytes: 3630371, max: null })
    expect(tooLarge('missing or unreadable')).toBeNull()
  })
  it('ridotta su richiesta dice da quanto, e quel che non si riduce dice perché', () => {
    expect(reducedFrom('file ready (image/jpeg, 1843522 bytes, reduced from 31457280 bytes)')).toBe(31457280)
    expect(reducedFrom('file ready (image/png, 2000 bytes)')).toBeNull()
    expect(cannotReduce('cannot reduce: not an image it can read')).toBe('notImage')
    expect(cannotReduce('cannot reduce: an image with more than one frame')).toBe('frames')
    expect(cannotReduce('cannot reduce: too many pixels to read')).toBe('pixels')
    expect(cannotReduce('cannot reduce: too large to read: 120000000 max 104857600')).toBe('tooLarge')
    expect(cannotReduce('cannot reduce: it does not fit even at 640 px')).toBe('notEven640')
    expect(cannotReduce('cannot reduce: something new')).toBe('other')
    expect(cannotReduce('too large: 31457280 max 26214400')).toBeNull()
  })
})
