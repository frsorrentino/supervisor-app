import { describe, expect, it } from 'vitest'
import { autoPreview, canPreview, fileKey, firstLines, isVideo, prefetchFile, previewKind, pageHeight, textView, VIDEO_AUTO_MAX, wholeText } from './media'

describe('la chiave di un file della chat, come FileCache.key nell\'app', () => {
  const video = { path: '/home/franz/bozza.mp4', mime: 'video/mp4', size: 11_402 }
  it('lo stesso file tiene la sua chiave a ogni riapertura', () => {
    expect(fileKey('master', video, 'e1')).toBe(fileKey('master', { ...video }, 'e1'))
    // La misura c'è: una voce nuova con lo stesso file è ancora lo stesso file.
    expect(fileKey('master', video, 'e2')).toBe(fileKey('master', video, 'e1'))
  })
  it('lo stesso percorso con un\'altra misura è un altro file', () => {
    expect(fileKey('master', { ...video, size: 83_203 }, 'e1')).not.toBe(fileKey('master', video, 'e1'))
  })
  it('senza misura decide la voce', () => {
    const bare = { path: '/home/franz/bozza.mp4', mime: 'video/mp4', size: null }
    expect(fileKey('master', bare, 'e1')).toBe(fileKey('master', bare, 'e1'))
    expect(fileKey('master', bare, 'e2')).not.toBe(fileKey('master', bare, 'e1'))
    expect(fileKey('master', { path: bare.path }, 'e1')).toBe(fileKey('master', bare, 'e1'))
  })
  it('la sessione resta nella chiave', () => {
    expect(fileKey('supervisor-app', video, 'e1')).not.toBe(fileKey('master', video, 'e1'))
  })
})

describe('anteprime che arrivano da sole, come sul telefono', () => {
  it('immagini fino a 10 MB', () => {
    expect(autoPreview('image/png', 24_645)).toBe(true)
    expect(autoPreview('image/png', null)).toBe(true)
    expect(autoPreview('image/jpeg', 10_000_001)).toBe(false)
  })
  it('video fino a 25 MB, non col risparmio dati e non senza misura', () => {
    expect(autoPreview('video/mp4', 7_211_071)).toBe(true)
    expect(autoPreview('video/mp4', 26_214_400)).toBe(true)
    expect(autoPreview('video/mp4', 31_291_332)).toBe(false)
    expect(autoPreview('video/mp4', 7_211_071, false)).toBe(false)
    expect(autoPreview('video/mp4', null)).toBe(false)
  })
  // Franz, 15/10 22:20: «ogni file allegato mostri già l'anteprima».
  it('PDF fino a 10 MB e testi fino a 1 MB, non col risparmio dati', () => {
    expect(autoPreview('application/pdf', 212_000)).toBe(true)
    expect(autoPreview('application/pdf', 10_000_001)).toBe(false)
    expect(autoPreview('application/pdf', 212_000, false)).toBe(false)
    expect(autoPreview('text/markdown', 4_000)).toBe(true)
    expect(autoPreview(null, 4_000, true, '/w/notes/README.md')).toBe(true)
    expect(autoPreview('text/plain', 1_000_001)).toBe(false)
    expect(autoPreview('text/plain', 4_000, false)).toBe(false)
  })
  it('gli altri file hanno la scheda larga, senza scaricare', () => {
    expect(autoPreview('application/zip', 1_000)).toBe(false)
    expect(autoPreview(undefined, 1_000)).toBe(false)
    expect(previewKind('application/zip', 'a.zip')).toBe('other')
    expect(canPreview('application/zip')).toBe(false)
    expect(isVideo('video/webm')).toBe(true)
  })
  it('il tipo di anteprima', () => {
    expect(previewKind('image/png')).toBe('image')
    // Franz, 16/10 11:18: HTML e SVG si vedono come pagina, in un riquadro isolato; XML resta testo.
    expect(['text/html', 'image/svg+xml', 'application/xhtml+xml', 'text/html; charset=utf-8'].map(m => previewKind(m))).toEqual(['page', 'page', 'page', 'page'])
    expect(previewKind('application/octet-stream', '/w/site/index.html')).toBe('page')
    expect(previewKind('application/xml')).toBe('text')
    expect(previewKind('application/pdf')).toBe('pdf')
    expect(previewKind('application/octet-stream', '/w/x/notes.md')).toBe('text')
    expect(previewKind('application/json')).toBe('text')
    expect(previewKind('video/mp4')).toBe('video')
  })
  it('una pagina arriva da sola come un testo: fino a 1 MB e senza risparmio dati', () => {
    expect([autoPreview('text/html', 2000), autoPreview('text/html', 2_000_000), autoPreview('image/svg+xml', 2000, false)]).toEqual([true, false, false])
    expect(canPreview('text/html')).toBe(true)
  })
  it('le prime righe di un testo', () => {
    expect(firstLines('a\r\nb\n\n', 12)).toEqual({ lines: 'a\nb', more: false })
    expect(firstLines(Array.from({ length: 20 }, (_, i) => String(i)).join('\n'), 12)).toEqual({ lines: Array.from({ length: 12 }, (_, i) => String(i)).join('\n'), more: true })
  })

  // Franz 24/10 00:40 (anteprime in app): un HTML allegato si vede a tutta larghezza e alto quanto basta: il 60% dello schermo, fra 360 e 720.
  it('il riquadro pagina prende il 60% dello schermo, fra 360 e 720', () => {
    expect([pageHeight(500), pageHeight(915), pageHeight(1400)]).toEqual([360, 549, 720])
  })
})

// app-condividi-subito-30-11 (Franz 30/11 22:48): gli stessi casi di MediaPreviewTest.onWifiEveryFileUpToTheCapArrivesByItself.
describe('il file che arriva da solo per condividerlo subito', () => {
  const docx = 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
  it('senza contatore ogni file fino al tetto del PC, anche un .docx di 22 MB', () => {
    expect(prefetchFile(docx, 22_000_000, true, 'tesi.docx')).toBe(true)
    expect(prefetchFile(docx, 22_000_000, false, 'tesi.docx')).toBe(false)
    expect(prefetchFile(docx, VIDEO_AUTO_MAX + 1, true, 'tesi.docx')).toBe(false)
    expect(prefetchFile(docx, null, true, 'tesi.docx')).toBe(false)
    expect(prefetchFile('image/png', 2_000_000, false, 'a.png')).toBe(true)
  })
})

// app-documenti-espandi-12-12 (Franz 12/12 07:50): il piano .md di 181 righe in chat mostrava solo le prime 12 e il tocco lo passava al
// browser o a un'altra app; «Espandi» lo apre intero nell'app. Gli stessi casi di MediaPreviewTest sul telefono.
describe('un testo lungo si legge intero', () => {
  it('l\'anteprima di un .md lungo è tagliata, e si apre intero col markdown reso', () => {
    const plan = Array.from({ length: 181 }, (_, i) => `riga ${i + 1}`).join('\n')
    const { lines, more } = firstLines(plan)
    expect(lines.split('\n')).toHaveLength(12)
    expect(more).toBe(true)
    expect(textView('text/markdown', 'piano.md')).toBe('markdown')
    expect(textView(null, '/x/2026-12-11-app-antonietta-piano.md')).toBe('markdown')
    expect(textView('application/octet-stream', 'NOTE.MARKDOWN')).toBe('markdown')
  })
  it('gli altri testi a caratteri fissi; pagine e binari no', () => {
    expect([textView('text/plain', 'log.txt'), textView('application/json', 'a.json'), textView(null, 'script.py')]).toEqual(['plain', 'plain', 'plain'])
    expect([textView('text/html', 'mock.html'), textView('application/pdf', 'a.pdf'), textView('image/png', 'a.png')]).toEqual([null, null, null])
  })
  it('il testo intero tiene ogni riga, con gli a capo Unix', () => {
    expect(wholeText('a\r\nb\rc\n\n')).toBe('a\nb\nc')
  })
})
