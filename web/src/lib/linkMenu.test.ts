import { describe, expect, it } from 'vitest'
import { TASK_URL } from './chatLabels'
import { isWebLink, menuSpot } from './linkMenu'
import { parse } from './markdown'
import { provaLink } from './provaLinks'

describe('il menu dei link (app-copia-url-link-01-12)', () => {
  it("il link con un'etichetta porta l'indirizzo intero, che ha il menu", () => {
    // Il caso di Franz del 01/12 21:37: nel messaggio si vede solo «l'offerta», l'indirizzo sta nel markdown.
    const md = parse("Ecco [l'offerta](https://www.example.com/hosting/offerta?promo=dicembre&durata=24).")
    expect(md.text).toBe("Ecco l'offerta.")
    const link = md.spans.find(s => s.kind === 'link')
    expect(link?.url).toBe('https://www.example.com/hosting/offerta?promo=dicembre&durata=24')
    expect(isWebLink(link?.url)).toBe(true)
  })

  it('i link del web hanno il menu', () => {
    expect(isWebLink('https://claude.ai/artifact/RGdmD5fxUWUBLSbwWBBsCz')).toBe(true)
    expect(isWebLink('http://example.com')).toBe(true)
    expect(isWebLink('HTTPS://EXAMPLE.COM/A')).toBe(true)
  })

  it("i link dell'app no", () => {
    expect(isWebLink(provaLink(518))).toBe(false)
    expect(isWebLink(TASK_URL + 'app-copia-url-link-01-12')).toBe(false)
    expect(isWebLink('#bozza')).toBe(false)
    expect(isWebLink('mailto:franz@example.com')).toBe(false)
    expect(isWebLink('')).toBe(false)
    expect(isWebLink(null)).toBe(false)
  })

  it('il menu sta vicino al punto toccato e dentro lo schermo', () => {
    // C'è posto: dal punto verso destra e in giù.
    expect(menuSpot(100, 200, 300, 160, 1280, 800)).toEqual({ x: 100, y: 200 })
    // Vicino al bordo destro rientra, a 8 px.
    expect(menuSpot(1200, 200, 300, 160, 1280, 800)).toEqual({ x: 972, y: 200 })
    // In basso sale sopra il punto, così non resta sotto il dito.
    expect(menuSpot(100, 700, 300, 160, 1280, 800)).toEqual({ x: 100, y: 540 })
    // Telefono stretto: largo quanto lo schermo meno i margini, parte dal margine.
    expect(menuSpot(300, 100, 344, 160, 360, 800)).toEqual({ x: 8, y: 100 })
    // Schermo più basso del menu: dal margine in alto.
    expect(menuSpot(100, 100, 300, 500, 1280, 400)).toEqual({ x: 100, y: 8 })
  })
})
