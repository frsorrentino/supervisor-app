import { describe, expect, it } from 'vitest'
import { AFTER_MS, CORNER_MS, FADE_MS, LIT_MS, LIT_PCT, RISE_PX, SCALE_FROM, SHADOW_MS, contactMs, durationMs, frame, keyframes, mode, pieces, Seen } from './aggancio'

// app-tabellone-aggancio-13-12 (Franz 13/12 09:17, variante A «Lastra»): la fascia «Avvisi e suggerimenti» e la riga Sessioni sono voci
// del tabellone, attaccate col filo di 1 px; arrivano sollevate da sotto e si agganciano. Gli stessi casi di AggancioTest in Kotlin.
describe('aggancio al tabellone', () => {
  it('i pezzi: la fascia si attacca ai numeri, Sessioni alla fascia o ai numeri', () => {
    expect(pieces(true, true, true)).toEqual([
      { key: 'kpi', above: false, below: true },
      { key: 'band', above: true, below: true },
      { key: 'sessions', above: true, below: false },
    ])
    // Senza suggerimenti Sessioni sta subito sotto i numeri, come prima.
    expect(pieces(true, false, true)).toEqual([{ key: 'kpi', above: false, below: true }, { key: 'sessions', above: true, below: false }])
    // Senza sessioni vive la fascia chiude il tabellone.
    expect(pieces(true, true, false)).toEqual([{ key: 'kpi', above: false, below: true }, { key: 'band', above: true, below: false }])
    // Senza i numeri (lo stato non c'è ancora) niente a cui attaccarsi in cima.
    expect(pieces(false, true, true)[0]).toEqual({ key: 'band', above: false, below: true })
    expect(pieces(true, false, false)).toEqual([{ key: 'kpi', above: false, below: false }])
  })

  it('quando parte: al primo disegno o all’arrivo della voce, mai allo scorrimento né tornando alla home', () => {
    expect(mode(true, false, false)).toBe('full')
    expect(mode(false, true, false)).toBe('full')
    expect(mode(false, false, false)).toBe('none')
    // Con «riduci movimento» resta il segno del contatto: il filo e la dissolvenza, senza salita.
    expect(mode(true, false, true)).toBe('reduced')
    expect(mode(false, true, true)).toBe('reduced')
    expect(mode(false, false, true)).toBe('none')
  })

  it('una voce si aggancia una volta per presenza: arriva quando prima non c’era', () => {
    const s = new Seen()
    // Al primo disegno la voce c'è già: è l'entrata, non un arrivo.
    expect(s.arrived('band', true, true)).toBe(false)
    expect(s.arrived('band', true, false)).toBe(false)
    // Se ne va e torna: arriva.
    expect(s.arrived('band', false, false)).toBe(false)
    expect(s.arrived('band', true, false)).toBe(true)
    expect(s.arrived('band', true, false)).toBe(false)
    // Una voce che compare per la prima volta dopo il primo disegno arriva.
    expect(s.arrived('sessions', true, false)).toBe(true)
  })

  it('i valori della variante A', () => {
    expect(RISE_PX).toBe(28)
    expect(SCALE_FROM).toBe(0.97)
    expect(CORNER_MS).toBe(140)
    expect(SHADOW_MS).toBe(200)
    expect(LIT_MS).toBe(320)
    expect(LIT_PCT).toBe(70)
    expect(AFTER_MS).toBe(90)
    expect(FADE_MS).toBe(150)
    // Il contatto all'85% della molla di --spring-bounce: 121 ms dopo la partenza, lo stesso numero in Kotlin.
    expect(contactMs()).toBe(121)
  })

  it('la corsa: parte sotto e sollevata, sale con la molla, al contatto chiude gli angoli e accende il filo', () => {
    const a = frame(0, 'full')
    expect(a).toMatchObject({ y: RISE_PX, scale: SCALE_FROM, contact: 0, shadow: 1, lit: 0, fade: 1 })
    const c = contactMs()
    const b = frame(c + CORNER_MS, 'full')
    expect(b.contact).toBe(1)
    expect(b.lit).toBeGreaterThan(0.4)
    expect(b.y).toBeLessThan(RISE_PX * 0.15)
    // Lo sforamento della molla: un poco oltre il posto, mai più del 6% della salita.
    const ys = Array.from({ length: 70 }, (_, i) => frame(i * 10, 'full').y)
    expect(Math.min(...ys)).toBeLessThan(0)
    expect(Math.min(...ys)).toBeGreaterThan(-RISE_PX * 0.06)
    const z = frame(1000, 'full')
    expect(z).toEqual({ y: 0, scale: 1, contact: 1, shadow: 0, lit: 0, fade: 1 })
  })

  it('con «riduci movimento»: già al posto, solo il filo che si spegne e il contenuto che compare', () => {
    const a = frame(0, 'reduced')
    expect(a).toMatchObject({ y: 0, scale: 1, contact: 1, shadow: 0, lit: 1, fade: 0 })
    expect(frame(FADE_MS, 'reduced').fade).toBe(1)
    expect(frame(LIT_MS, 'reduced').lit).toBe(0)
    expect(frame(50, 'none')).toEqual({ y: 0, scale: 1, contact: 1, shadow: 0, lit: 0, fade: 1 })
  })

  it('i fotogrammi per WAAPI: dalla voce sollevata al filo spento, angoli da 14 a 0', () => {
    const c = { wait: '#FFB23F', lift: 'rgba(0, 0, 0, 0.55)' }
    expect(durationMs('full')).toBe(620)
    expect(durationMs('reduced')).toBe(LIT_MS)
    expect(durationMs('none')).toBe(0)
    const k = keyframes('full', c)
    expect(k.length).toBe(Math.round(0.62 * 60) + 1)
    expect(k[0]).toMatchObject({ offset: 0, translate: '0 28.00px', scale: '0.9700', borderRadius: '14.00px', opacity: '1.000' })
    expect(String(k[0].boxShadow)).toContain('rgba(0, 0, 0, 0.55)')
    const last = k[k.length - 1]
    expect(last).toMatchObject({ offset: 1, translate: '0 0.00px', scale: '1.0000', borderRadius: '0.00px' })
    expect(String(last.boxShadow)).toContain('transparent')
    // A metà corsa, dopo il contatto, il filo in cima è acceso d'ambra.
    expect(k.some((f) => /#FFB23F [1-9]\d?%/.test(String(f.boxShadow)))).toBe(true)
    // Con «riduci movimento» niente salita né scala: solo il filo e l'opacità.
    const r = keyframes('reduced', c)
    expect(r.every((f) => f.translate === '0 0.00px' && f.scale === '1.0000')).toBe(true)
    expect(r[0].opacity).toBe('0.000')
    expect(r[r.length - 1].opacity).toBe('1.000')
  })
})
