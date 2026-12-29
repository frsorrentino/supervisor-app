import { afterEach, describe, expect, it, vi } from 'vitest'
import { render } from 'svelte/server'
import type { Session, State, TranscriptEntry } from './contract'
import { merge } from './chatFeed'
import { keepViews, panelDraft, panelSession, panelUrl, panelWide, savePanelDraft, takesKeyboard } from './panelEmbed'
import { newCmd } from './transport'
import Chat from './Chat.svelte'
import { t } from './t'

// app-web-dentro-mensola-27-12: `/?s=NOME&panel=1` è la sola chat di quella sessione, dentro il pannello del desktop.
describe('il segno del pannello', () => {
  it('vale solo con una sessione scelta', () => {
    expect(panelSession('?s=shop&panel=1')).toBe('shop')
    expect(panelSession('?panel=1&s=shop')).toBe('shop')
    for (const q of ['', '?s=shop', '?panel=1', '?s=&panel=1', '?s=shop&panel=0']) expect(panelSession(q), q).toBeNull()
  })
  it("un #NOME passa a quella sessione, e l'indirizzo la dice senza perdere il resto", () => {
    expect(panelSession('?s=shop&panel=1', '#' + encodeURIComponent('win:my shop'))).toBe('win:my shop')
    expect(panelSession('?s=shop&panel=1', '#')).toBe('shop')
    expect(panelSession('?s=shop&panel=1', '#/attesa/w1')).toBe('shop')
    expect(panelSession('?s=shop', '#blog')).toBeNull()
    expect(panelUrl('win:my shop', '?s=shop&panel=1&lang=en')).toBe('/?s=win%3Amy+shop&panel=1&lang=en')
  })
  it('tiene montate le ultime tre sessioni viste, senza spostare quelle che restano', () => {
    let v = keepViews([], 'b')
    for (const n of ['a', 'c']) v = keepViews(v, n)
    expect(v).toEqual(['c', 'a', 'b'])
    expect(keepViews(v, 'b')).toEqual(['b', 'c', 'a'])
    expect(keepViews(v, 'd')).toEqual(['d', 'c', 'a'])
  })
})

describe('le bozze del pannello', () => {
  const store = () => { const m = new Map<string, string>(); return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k), m } }
  const cite = [{ id: 1, text: 'il totale' }] as never[]
  it('restano dopo che la pagina è stata scaricata, una per sessione, con le citazioni', () => {
    const s = store()
    savePanelDraft(s, 'shop', 'metti il', cite); savePanelDraft(s, 'blog', 'altro', [])
    expect(panelDraft(s, 'shop')).toEqual({ text: 'metti il', quotes: cite })
    expect(panelDraft(s, 'blog')).toEqual({ text: 'altro', quotes: [] })
    savePanelDraft(s, 'shop', '', []); savePanelDraft(s, 'blog', '', [])
    expect(panelDraft(s, 'shop')).toEqual({ text: '', quotes: [] }); expect(s.m.size).toBe(0)
  })
  it('senza memoria, o con una memoria rotta, il campo parte vuoto', () => {
    expect(panelDraft(null, 'shop')).toEqual({ text: '', quotes: [] })
    for (const bad of ['{', '3', 'null', '{"shop":7}']) { const s = store(); s.setItem('cm.panel_drafts', bad); expect(panelDraft(s, 'shop'), bad).toEqual({ text: '', quotes: [] }) }
  })
})

describe('la tastiera nel pannello', () => {
  const el = (sel: string[]) => ({ matches: (q: string) => q.split(',').some(x => sel.includes(x.trim())) })
  it('va al campo, ma non si toglie a chi sta scrivendo altrove né a una finestra aperta', () => {
    expect(takesKeyboard(null, false)).toBe(true)
    expect(takesKeyboard(el(['body']), false)).toBe(true)
    expect(takesKeyboard(el(['button']), false)).toBe(true)
    expect(takesKeyboard(el(['textarea']), false)).toBe(false)
    expect(takesKeyboard(el(['input']), false)).toBe(false)
    expect(takesKeyboard(null, true)).toBe(false)
  })
})

describe('i comandi dal pannello', () => {
  afterEach(() => vi.unstubAllGlobals())
  it('partono dal PC; dal browser restano della web app', () => {
    vi.stubGlobal('location', { search: '?s=shop&panel=1' })
    for (const op of ['prompt', 'decision', 'standby'] as const) expect(newCmd(op, 'shop', null, 'ciao'), op).toMatchObject({ device: 'pc', by: 'pc' })
    vi.stubGlobal('location', { search: '?s=shop' })
    expect(newCmd('prompt', 'shop', null, 'ciao')).toMatchObject({ device: 'web', by: 'web' })
  })
  it('il messaggio tornato nella trascrizione (origin «panel») è quello mandato, non un doppione', () => {
    const entry = { role: 'user', text: 'fai il deploy', at: 101, origin: 'panel' } as TranscriptEntry
    const sent = { id: '1', session: 'shop', text: 'fai il deploy', sentAt: 100 } as never
    expect(merge([entry], [[sent, 'sent']])).toMatchObject([{ type: 'mine', status: 'delivered', entry }])
  })
  it('e si legge «dal PC»', () => { expect(t.origin.panel).toBe(t.origin.pc) })
})

describe('la chat nel pannello', () => {
  const s = { id: 'shop', name: 'shop', account: 'personale', project: 'shop', state: 'idle', since: 0 } as Session
  const st = { v: 1, ts: 100, host: 'pc', sessions: [s], quota: {}, ops: [] } as unknown as State
  const html = (session: Session, bare: boolean) => render(Chat, { props: {
    st, s: session, entries: [], mine: [], bare, wide: false, events: [], sent: [], read: new Set(), slots: [],
    onSend() {}, onBack() {}, onPick() {}, onAnswer() {}, onCmd() {}, onRead() {}, onPromptTo() {}, onAttach: async () => null, onFile: async () => null, onHandoff() {},
  } as never }).body
  it('non ha intestazione, freccia indietro né riga di icone, e tiene il campo', () => {
    for (const x of [s, { ...s, name: 'master', master: true }]) {
      const h = html(x, true)
      expect(h).not.toMatch(/<header/); expect(h).not.toContain('class="ib back'); expect(h).not.toContain('testata-schede'); expect(h).not.toContain('chat-riquadri"')
      expect(h).toMatch(/<textarea|contenteditable/)
    }
  })
  it('nel browser resta com\'è', () => {
    const h = html(s, false)
    expect(h).toMatch(/<header/); expect(h).toContain('ib back'); expect(h).toContain('testata-schede')
  })
})

// app-chat-larga-pannello-29-12: nella tendina di Plasma la chat riempie la larghezza se il pannello lo chiede con `wide=1`.
describe('la chat larga del pannello', () => {
  it('solo con panel=1, una sessione e wide=1: nel browser e sul telefono il parametro non fa niente', () => {
    expect(panelWide('?s=shop&panel=1&wide=1')).toBe(true)
    expect(panelWide('?panel=1&wide=1', '#shop')).toBe(true)
    for (const q of ['?s=shop&panel=1', '?s=shop&wide=1', '?wide=1', '?s=shop&panel=1&wide=0', '?panel=1&wide=1']) expect(panelWide(q), q).toBe(false)
  })
  it('passando a un\'altra sessione resta larga', () => {
    expect(panelWide(panelUrl('blog', '?s=shop&panel=1&wide=1').slice(1))).toBe(true)
  })
})
