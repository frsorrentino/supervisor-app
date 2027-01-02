import { readFileSync } from 'node:fs'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Attention, Elicitation, Event, Session, State } from './contract'
import { find } from './search'
import { left, sweep } from './notices'

// app-risolto-altrove-02-01 (Franz, 02/01/2027: «se sostituiscono una notifica meglio semplicemente non mostrarla più»): una voce
// risolta da un altro dispositivo perde il suo avviso, e al suo posto non ne compare un altro. Le prove passano dal service worker vero.

type Data = { ref?: string | null; wid?: string | null; at?: number }
type Shown = { title: string; tag: string; data: Data | null; close: () => void }
const CHROME = 'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/151.0.0.0 Safari/537.36'
const IPHONE = 'Mozilla/5.0 (iPhone; CPU iPhone OS 19_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/19.0 Mobile/15E148 Safari/604.1'
const fx = JSON.parse(readFileSync(new URL('../../../contract/web-push-closed.json', import.meta.url), 'utf8')) as {
  push: Record<string, unknown> & { key: string }; shown_before: { tag: string; data: Data; closes: boolean }[]
}

/** Il centro notifiche del browser: quelle a schermo, e i titoli di tutte quelle mostrate. */
function tray(before: { tag: string; data: Data | null }[] = []) {
  const on: Shown[] = [], titles: string[] = []
  const put = (title: string, tag: string, data: Data | null) => {
    const old = on.findIndex(n => n.tag === tag)
    if (old >= 0) on.splice(old, 1)
    const n: Shown = { title, tag, data, close: () => { const i = on.indexOf(n); if (i >= 0) on.splice(i, 1) } }
    on.push(n)
  }
  before.forEach(b => put('prima', b.tag, b.data))
  return {
    titles, tags: () => on.map(n => n.tag),
    getNotifications: async (f?: { tag?: string }) => on.filter(n => !f?.tag || n.tag === f.tag),
    showNotification: async (title: string, o: { tag: string; data?: Data }) => { titles.push(title); put(title, o.tag, o.data ?? null) },
  }
}

describe('il service worker', () => {
  beforeEach(() => vi.resetModules())
  afterEach(() => vi.unstubAllGlobals())
  async function push(registration: ReturnType<typeof tray>, payload: unknown, userAgent = CHROME) {
    const on: Record<string, (e: unknown) => void> = {}
    vi.stubGlobal('self', { registration, navigator: { userAgent }, location: { origin: 'https://esempio.test' }, addEventListener: (k: string, f: (e: unknown) => void) => { on[k] = f } })
    vi.stubGlobal('navigator', { userAgent })
    await import('../sw')
    let work: Promise<unknown> = Promise.resolve()
    on.push({ data: { json: () => payload, text: () => '' }, waitUntil: (p: Promise<unknown>) => { work = p } })
    await work
  }

  it('ogni push chiude gli avvisi elencati in «closed» e lascia quelli nati dopo (esempio del contratto 1.202)', async () => {
    const before = fx.shown_before.filter(n => n.tag !== fx.push.key), t = tray(before)
    await push(t, fx.push)
    expect(before.some(n => n.closes)).toBe(true)
    expect(t.tags().sort()).toEqual([...before.filter(n => !n.closes).map(n => n.tag), fx.push.key].sort())
    expect(t.titles).toHaveLength(1)
  })

  it('un relay di prima manda ancora attention_closed: su Chrome se ne va il vecchio e non compare niente', async () => {
    const t = tray([{ tag: '1798880000_001', data: { ref: 'w57c9b42c2a', wid: 'w57c9b42c2a' } }, { tag: '1798880000_002', data: { ref: 'altro', wid: null } }])
    await push(t, { kind: 'attention_closed', title: 'Risolto altrove', ref: 'w57c9b42c2a', wid: 'w57c9b42c2a', quiet: '1', key: '1798880100_003' })
    expect(t.tags()).toEqual(['1798880000_002'])
    expect(t.titles).toEqual([])
  })

  it('e non toglie l\'avviso nuovo della stessa sessione', async () => {
    const t = tray([{ tag: '1798880200_004', data: { ref: 'atlas', wid: null } }])
    await push(t, { kind: 'attention_closed', title: 'Risolto altrove', ref: 'atlas', quiet: '1', key: '1798880100_003' })
    expect(t.tags()).toEqual(['1798880200_004'])
  })

  it('Safari vuole una notifica per ogni push: una muta, subito chiusa, senza «Risolto altrove»', async () => {
    const t = tray([{ tag: '1798880000_001', data: { ref: 'w57c9b42c2a', wid: null } }])
    await push(t, { kind: 'attention_closed', title: 'Risolto altrove', ref: 'w57c9b42c2a', quiet: '1', key: '1798880100_003' }, IPHONE)
    expect(t.titles).toEqual(['Supervisor'])
    expect(t.tags()).toEqual([])
  })

  it('un «closed» scritto male non ferma l\'avviso', async () => {
    const t = tray([{ tag: '1798880000_001', data: { ref: 'atlas', wid: null } }])
    await push(t, { kind: 'question', title: 'kb', ref: 'q-1', key: '1798880100_003', closed: [null, 'atlas', { ref: 'atlas' }, { at: 1798880100 }] })
    expect(t.tags()).toEqual(['1798880000_001', '1798880100_003'])
  })
})

describe('la pagina aperta', () => {
  const item = (kind: string, ref: string, since: number, wid: string | null = null): Attention => ({ kind, ref, since, wid, session: 'atlas', title: '' })
  const st = (attention: Attention[], o: Partial<State> = {}): State => ({ v: 1, ts: 2_000, host: 'pc', sessions: [], quota: {}, projects: [], night: { queued: 0 }, recap: { date: '', items: [] }, approvals: [], attention, ...o }) as unknown as State
  const closing = async (prev: State | null, cur: State, before: { tag: string; data: Data | null }[]) => { const t = tray(before); await sweep(t, left(prev, cur)); expect(t.titles).toEqual([]); return t.tags() }

  it('chiude l\'avviso della voce appena uscita, e solo quello', async () => {
    const card = item('card', 'w1', 900, 'w1'), ask = item('question', 'q-1', 900)
    expect(await closing(st([card, ask]), st([ask]), [{ tag: '1000_001', data: { ref: 'w1', wid: 'w1' } }, { tag: '1000_002', data: { ref: 'q-1', wid: null } }])).toEqual(['1000_002'])
  })

  it('la stessa sessione con un\'altra voce aperta tiene il suo avviso', async () => {
    const prev = st([item('turn_blocking', 'atlas', 900), item('needs_you', 'atlas', 1_200)]), cur = st([item('needs_you', 'atlas', 1_200)])
    expect(await closing(prev, cur, [{ tag: '900_001', data: { ref: 'atlas' } }, { tag: '1200_002', data: { ref: 'atlas' } }])).toEqual(['1200_002'])
  })

  it('vale per le domande MCP e per l\'avviso mostrato dalla pagina stessa', async () => {
    const e = { id: 'e-1', session: 'atlas', asked_at: 900 } as Elicitation
    expect(await closing(st([], { elicitations: [e] }), st([]), [{ tag: '900_001', data: { ref: 'e-1' } }])).toEqual([])
    const waits = { name: 'atlas', state: 'waiting', question: { id: 'q-9', kind: 'permission', text: 'rm', options: [], tier: 'high', asked_at: 900, urgent: true } } as unknown as Session
    const free = { ...waits, question: null } as Session
    const own = [{ tag: 'needs-atlas', data: { ref: 'atlas', at: 900 } }]
    expect(await closing(st([], { sessions: [waits] }), st([], { sessions: [free] }), own)).toEqual([])
    expect(await closing(st([], { sessions: [waits] }), st([], { sessions: [waits] }), own)).toEqual(['needs-atlas'])
  })

  it('al primo stato, e quando niente è uscito, non tocca niente', async () => {
    const s = st([item('card', 'w1', 900, 'w1')]), n = [{ tag: '1000_001', data: { ref: 'w1' } }]
    expect(await closing(null, s, n)).toEqual(['1000_001'])
    expect(await closing(s, s, n)).toEqual(['1000_001'])
  })
})

it('la ricerca non elenca le righe «Risolto altrove»', () => {
  const ev: Event[] = [{ key: '1_1', kind: 'attention_closed', ts: 1, title: 'Risolto altrove', ref: 'w1' }, { key: '1_2', kind: 'outcome', ts: 2, title: 'kb', body: 'Risolto il conflitto' }]
  expect(find('risolto', [], ev).map(h => h.line)).toEqual(['Risolto il conflitto'])
})
