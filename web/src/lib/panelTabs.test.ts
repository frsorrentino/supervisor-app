import { describe, expect, it } from 'vitest'
import { askTab, escCloses, leaveTab, NO_TABS, tabLine, tabShown, tabTaken } from './panelTabs'

// app-pannello-schede-29-12: la testata la disegna il pannello del desktop, che chiede le tendine da fuori e deve sapere quale è aperta.
describe('chiedere una tendina da fuori', () => {
  it('Lavori, Modifiche e Dettagli si aprono, chat le chiude', () => {
    let p = askTab(NO_TABS, 'shop', 'lavori')!
    expect(p.asked).toEqual({ shop: 'risultati' })
    p = tabTaken(p, 'shop', 'risultati')
    expect(p.asked).toEqual({}); expect(tabShown(p, 'shop')).toBe('risultati')
    expect(askTab(p, 'shop', 'modifiche')!.asked).toEqual({ shop: 'modifiche' })
    expect(askTab(p, 'shop', 'dettagli')!.asked).toEqual({ shop: 'dettagli' })
    expect(tabShown(tabTaken(askTab(p, 'shop', 'chat')!, 'shop', 'chat'), 'shop')).toBe('chat')
  })
  it('una tendina che non c\'è, o senza sessione, non è presa', () => {
    for (const [n, w] of [['shop', 'perte'], ['shop', 'risultati'], ['shop', 'toString'], ['shop', null], ['shop', 3], ['', 'lavori'], [null, 'lavori']]) expect(askTab(NO_TABS, n, w), `${n} ${w}`).toBeNull()
  })
  it('chiesta prima che la sessione si veda, aspetta, e intanto dice già quella: la testata non torna un attimo su Chat', () => {
    const p = askTab(NO_TABS, 'blog', 'lavori')!
    expect(tabShown(p, 'blog')).toBe('risultati'); expect(tabShown(p, 'shop')).toBe('chat')
  })
  it('cambiando sessione si chiude quella che si lascia, non quella chiesta per dove si va', () => {
    let p = tabTaken(NO_TABS, 'shop', 'dettagli')
    p = leaveTab(askTab(p, 'blog', 'lavori')!, 'shop')
    expect(p.asked).toEqual({ blog: 'risultati', shop: 'chat' })
    expect(leaveTab(NO_TABS, 'shop')).toBe(NO_TABS)
  })
})

describe('dire quale è aperta', () => {
  it('una riga col solo nome della sessione e la tendina, coi nomi che usa la testata', () => {
    expect(tabLine('shop', 'risultati')).toBe('supervisor:pannello {"s":"shop","tab":"lavori"}')
    expect(tabLine('win:my "shop"', 'modifiche')).toBe('supervisor:pannello {"s":"win:my \\"shop\\"","tab":"modifiche"}')
    expect(JSON.parse(tabLine('shop', 'perte').slice('supervisor:pannello '.length))).toEqual({ s: 'shop', tab: 'perte' })
  })
})

describe('Esc nel pannello', () => {
  const k = (x: object = {}) => ({ key: 'Escape', defaultPrevented: false, isComposing: false, ctrlKey: false, metaKey: false, altKey: false, shiftKey: false, ...x }) as KeyboardEvent
  it('chiude la tendina aperta, e niente altro', () => {
    expect(escCloses(k(), 'risultati', false)).toBe(true)
    expect(escCloses(k(), 'chat', false), 'alla chat libera il tasto passa al pannello').toBe(false)
    expect(escCloses(k(), 'risultati', true), 'prima si chiude la finestra sopra').toBe(false)
    for (const x of [{ key: 'Enter' }, { defaultPrevented: true }, { isComposing: true }, { shiftKey: true }, { altKey: true }, { ctrlKey: true }]) expect(escCloses(k(x), 'risultati', false), JSON.stringify(x)).toBe(false)
  })
})
