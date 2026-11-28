import { describe, expect, it } from 'vitest'
import { barNeeds, barStep, contrast, GLYPH_MIX, ICON_MIX, mix, modelText, TEXT_MIX, TRACK_MIX, nameRoom, quotaText, quotaTone, ringTone, SHEET_PAD, STEPS, statusWidth, TEXT, TEXT_SMALL, type BarParts } from './statusBar'

// app-barra-ibrida-28-11: le regole dello stato nella capsula (H1), uguali a StatusBarTest.kt.
const tipica: BarParts = { model: 'Opus 5', effort: 'high', used: 11, ctx: 34 }

describe('stato nella capsula', () => {
  it('la quota si scrive come la pillola di Utilizzo, quanto è usato', () => {
    expect(quotaText(11)).toBe('5h 11%')
    expect(quotaText(0)).toBe('5h 0%')
    expect(quotaText(99.6)).toBe('5h 100%')
  })

  it('la quota è ambra dal 70 % usato e rossa dal 90 %', () => {
    expect(quotaTone(69)).toBe('neutral')
    expect(quotaTone(70)).toBe('warn')
    expect(quotaTone(89)).toBe('warn')
    expect(quotaTone(90)).toBe('alert')
    expect(quotaTone(100)).toBe('alert')
  })

  it("l'anellino del contesto è ambra dal 70 %", () => {
    expect(ringTone(69)).toBe('neutral')
    expect(ringTone(70)).toBe('warn')
  })

  it("prima via l'effort, poi il modello resta finché c'è posto, poi niente", () => {
    expect(modelText('Opus 5', 'high', 'full')).toBe('Opus 5 · high')
    expect(modelText('Opus 5', 'high', 'noEffort')).toBe('Opus 5')
    expect(modelText('Opus 5', 'high', 'small')).toBe('Opus 5')
    expect(modelText('Opus 5', 'high', 'noModel')).toBe('')
    expect(modelText('Opus 5', 'high', 'noPct')).toBe('')
    expect(modelText('Opus 5', null, 'full')).toBe('Opus 5')
  })

  // app-barra-leggibile-28-11: il testo dello stato a 15 e 14 (prima 11 e 10), i glifi a 14 (prima 12).
  // app-barra-leggibile-28-11, prova 1486: a metà strada, il testo a 14 e 13.
  it('ogni passo stringe lo stato, nelle larghezze scritte nel commento, col testo a 14 e 13', () => {
    expect([TEXT, TEXT_SMALL]).toEqual([14, 13])
    const w = STEPS.map((s) => Math.round(statusWidth(s, tipica)))
    expect(w).toEqual([257, 198, 181, 126, 48])
  })

  // app-barra-leggibile-28-11, app-barra-senza-capsula-28-11: i token di web/src/v3.css e di V3 sul telefono; senza capsula la barra sta sul
  // foglio (--s1) o sulla pagina (--bg).
  // app-barra-leggibile-28-11, prova 1486: la soglia è 4,5:1; i grigi a metà strada, l'ambra e il rosso i token.
  it('sul foglio e sulla pagina, di notte e di giorno, stato, toni, icone e numeri si leggono oltre 4,5:1', () => {
    expect([TEXT_MIX, ICON_MIX, GLYPH_MIX]).toEqual([0.5, 0.35, 0.3])
    expect(mix('#9B9B9B', '#EEEEEE', TEXT_MIX)).toBe('#C5C5C5')
    expect(mix('#9B9B9B', '#EEEEEE', ICON_MIX)).toBe('#B8B8B8')
    expect(mix('#9B9B9B', '#EEEEEE', GLYPH_MIX)).toBe('#B4B4B4')
    expect(mix('#222222', '#9B9B9B', TRACK_MIX)).toBe('#3D3D3D')
    const notte = { fondi: ['#111111', '#0B0B0B'], tx: '#EEEEEE', tx2: '#9B9B9B', toni: ['#FFB23F', '#FF5A5F'] }
    const giorno = { fondi: ['#FFFFFF', '#F4F4F4'], tx: '#141414', tx2: '#5B5B5B', toni: ['#9A5700', '#C9302F'] }
    for (const t of [notte, giorno]) for (const f of t.fondi) {
      for (const m of [TEXT_MIX, ICON_MIX, GLYPH_MIX]) expect(contrast(mix(t.tx2, t.tx, m), f)).toBeGreaterThanOrEqual(4.5)
      for (const c of t.toni) expect(contrast(c, f)).toBeGreaterThanOrEqual(4.5)
    }
    // Prima, sulla capsula (#181818): il grigio a 6,4:1 e il rosso a 5,8:1.
    expect(contrast('#9B9B9B', '#181818')).toBeCloseTo(6.39, 2)
    expect(contrast('#FF5A5F', '#181818')).toBeCloseTo(5.82, 2)
    expect(contrast('#FFFFFF', '#000000')).toBeCloseTo(21, 6)
  })

  it('con tutto lo spazio lo stato è intero, e si riduce in ordine stringendo la riga', () => {
    expect(barStep(800, 190, tipica)).toBe('full')
    let last = 0
    for (let x = 800; x >= 200; x -= 1) {
      const i = STEPS.indexOf(barStep(x, 190, tipica))
      expect(i).toBeGreaterThanOrEqual(last)
      last = i
    }
    expect(barStep(200, 190, tipica)).toBe('noPct')
  })

  // app-barra-leggibile-28-11: le schede chiuse e il nome più lungo separati; prima i numeri, poi i nomi, poi il modello.
  it('a 360, con le tre schede, lo stato tiene i numeri e lascia al nome il posto che resta; con posto il nome resta riservato', () => {
    // Le tre schede strette coi numeri, senza capsula: 7 + 22 + 7 e il numero (6 + 8,4), 2 fra l'una e l'altra (155); Modifiche 59 più 8 (67).
    expect(barStep(360, 155 + 67, tipica)).toBe('noPct')
    expect(barStep(360, 155, tipica, 1, undefined, 67)).toBe('noModel')
    expect(nameRoom(360, 155, tipica, 'noModel')).toBeCloseTo(65.8, 6)
    // A 407 i numeri ci stanno anche col posto del nome più lungo: resta riservato, e il passo non cambia aprendo le schede.
    expect(barStep(407, 155, tipica, 1, undefined, 67)).toBe('noModel')
    expect(nameRoom(407, 155, tipica, 'noModel')).toBeGreaterThanOrEqual(67)
    // A 355 il modello ci starebbe senza il nome (349), ma prima vengono i nomi: lo stato resta senza modello.
    expect(barNeeds('small', 155, tipica)).toBeCloseTo(349, 6)
    expect(barStep(355, 155, tipica, 1, undefined, 67)).toBe('noModel')
  })

  // app-barra-larga-28-11, app-testata-spazi-28-11: nel foglio della master i margini sono 16 per lato, la capsula allineata al titolo.
  it('nel foglio della master, coi margini di 16, la riga vuole 8 in più e lo stato si riduce prima', () => {
    expect(SHEET_PAD).toBe(16)
    expect(barNeeds('noModel', 212, tipica, 1, SHEET_PAD) - barNeeds('noModel', 212, tipica)).toBeCloseTo(8, 6)
    expect(barStep(360, 212, tipica, 1, SHEET_PAD)).toBe('noModel')
    expect(barStep(359, 212, tipica, 1, SHEET_PAD)).toBe('noPct')
    expect(barStep(352, 212, tipica)).toBe('noModel')
  })

  it('al passo scelto la riga ci sta per intero, margini compresi', () => {
    for (let x = 260; x <= 700; x += 9) {
      const s = barStep(x, 190, tipica)
      if (s !== 'noPct') expect(barNeeds(s, 190, tipica)).toBeLessThanOrEqual(x)
    }
  })

  it('col testo grande lo stato si riduce prima', () => {
    expect(statusWidth('full', tipica, 1.3)).toBeGreaterThan(statusWidth('full', tipica))
    expect(STEPS.indexOf(barStep(420, 190, tipica, 1.3))).toBeGreaterThan(STEPS.indexOf(barStep(420, 190, tipica)))
  })

  it('senza quota né contesto lo stato è il solo modello, e senza niente non c\'è', () => {
    expect(statusWidth('full', { ...tipica, used: null, ctx: null })).toBeCloseTo(6 + 6 + 13 * 0.6 * 14, 6)
    expect(statusWidth('noModel', { ...tipica, used: null, ctx: null })).toBe(0)
  })
})
