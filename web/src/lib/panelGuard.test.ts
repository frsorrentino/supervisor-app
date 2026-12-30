import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { withFirstPage, type TranscriptEntry, type TranscriptPage } from './contract'
import { keepDraft, mayReload, noteError, pageErrors, retryAlone } from './panelGuard'
import { panelDraft } from './panelEmbed'

// app-pannello-chat-ferma-30-12 (Franz 30/12 12:00): un errore mentre si montava una chat fermava il disegno del pannello. L'indirizzo e le letture
// andavano alla sessione scelta, la chat davanti e il suo campo restavano a quella di prima. La pagina vera la prova scripts/pannello-chat.mjs.
const store = () => { const m = new Map<string, string>(); return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) } }

describe('il pannello non resta su una chat vecchia', () => {
  it('la prima pagina non porta mai due voci con lo stesso id: due chiavi uguali fermano il disegno', () => {
    const e = (id: string, text: string) => ({ id, text, role: 'user', kind: 'text', ts: 1 }) as unknown as TranscriptEntry
    const page = { session: 'shop', entries: [e('a', '1'), e('b', '2'), e('b', '3')], more: false } as unknown as TranscriptPage
    expect(withFirstPage([], page).map(x => x.id)).toEqual(['a', 'b'])
    expect(withFirstPage([e('b', '4')], page).map(x => x.id)).toEqual(['a', 'b'])
  })
  it('si ricarica da sola, al massimo due volte al minuto', () => {
    const s = store()
    expect([mayReload(s, 1_000), mayReload(s, 2_000), mayReload(s, 3_000)]).toEqual([true, true, false])
    expect(mayReload(s, 62_500)).toBe(true)
  })
  it('una chat che non si disegna riprova da sola una volta, poi lo dice', () => {
    const last = new Map<string, number>()
    expect(retryAlone(last, 'shop', 1_000)).toBe(true)
    expect(retryAlone(last, 'shop', 2_000)).toBe(false)
    expect(retryAlone(last, 'blog', 2_000)).toBe(true)
    expect(retryAlone(last, 'shop', 40_000)).toBe(true)
  })
  it('un messaggio fermato finisce nella bozza della sessione scelta, sotto quella che c’era', () => {
    const s = store()
    keepDraft(s, 'blog', 'ciao')
    expect(panelDraft(s, 'blog').text).toBe('ciao')
    keepDraft(s, 'blog', 'ancora')
    expect(panelDraft(s, 'blog').text).toBe('ciao\nancora')
  })
  it('gli errori restano scritti, gli ultimi venti, con la chat davanti e quella scelta', () => {
    const s = store()
    for (let i = 0; i < 25; i++) noteError(s, new Error('rotta ' + i), { at: i, front: 'shop', asked: 'blog' })
    const l = pageErrors(s)
    expect(l).toHaveLength(20)
    expect(l.at(-1)).toMatchObject({ at: 24, front: 'shop', asked: 'blog', what: 'Error: rotta 24' })
  })
  it('nel pannello ogni chat ha il suo recinto, e quello che scrive passa dal controllo del destinatario', () => {
    const app = readFileSync(new URL('../App.svelte', import.meta.url), 'utf8')
    expect(app).toMatch(/data-panel=\{n\}><svelte:boundary/)
    for (const p of ['onSend={own(name,', 'onAttach={own(name,', 'onCmd={own(name,']) expect(app, p).toContain(p)
  })
})
