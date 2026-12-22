import { describe, expect, it } from 'vitest'
import { render } from 'svelte/server'
import type { Approval, Commitment, Session, State } from './contract'
import { arrived, countdown, outOfSight, pinned } from './inVista'
import InVista from './InVista.svelte'
import AvvisoRichiesta from './AvvisoRichiesta.svelte'
import QuestionCard from './QuestionCard.svelte'

// app-richiesta-in-vista-22-12 (Franz 22/12 17:34): una richiesta aperta resta sopra il campo, e una nuova avvisa anche da un'altra chat.
// Gli stessi casi di InVistaTest.kt.
const s = (name: string, x: Partial<Session> = {}): Session => ({ id: name, name, account: 'personale', project: name, state: 'busy', since: 0, ...x })
const st = (sessions: Session[], x: Partial<State> = {}) => ({ v: 1, ts: 100, host: 'pc', sessions, quota: {}, ...x } as unknown as State)
const ask = { reason: "Metti ora l'impronta sul Pixel", at: 50, expires_at: 1850, until: true }
const ok = (task: string, at: number, options?: string[]) => ({ task, title: `Titolo di ${task}`, what: '', where: '', deploy: true, requested_at: at, wid: `w${task}`, options } as Approval)
const job = (task: string, session: string, short?: string) => ({ task, session, short, title: task, state: 'awaiting_ok', approved: false, age_s: 0, idle_s: 0, stalled: false } as Commitment)

describe('la richiesta in vista nella chat', () => {
  it('una sessione al lavoro con needs-you ha la sua richiesta, col testo intero e la scadenza', () => {
    const [p, ...rest] = pinned(st([s('ads-widget', { needs_you: ask })]), 'ads-widget')
    expect(rest).toEqual([])
    expect(p).toMatchObject({ kind: 'needs_you', text: ask.reason, since: 50, expiresAt: 1850, wid: null, done: { kind: 'needs_you', ref: 'ads-widget' } })
  })
  it('chiusa la richiesta non resta niente; quella di un\'altra sessione non si vede qui', () => {
    expect(pinned(st([s('ads-widget')]), 'ads-widget')).toEqual([])
    expect(pinned(st([s('ads-widget', { needs_you: ask }), s('kb')]), 'kb')).toEqual([])
    expect(pinned(st([s('ads-widget', { state: 'gone', needs_you: ask })]), 'ads-widget')).toEqual([])
  })
  it('le schede ok e scelta della sessione dopo needs-you, dalla più vecchia, col titolo breve', () => {
    const state = st([s('kb', { needs_you: ask })], { approvals: [ok('b', 40, ['A', 'B']), ok('a', 30), ok('c', 10)], commitments: [job('a', 'kb', 'Deploy del sito'), job('b', 'kb'), job('c', 'altra')] })
    expect(pinned(state, 'kb').map(p => [p.kind, p.text, p.wid])).toEqual([['needs_you', ask.reason, null], ['ok', 'Deploy del sito', 'wa'], ['choice', 'Titolo di b', 'wb']])
  })
})

describe('una richiesta nuova avvisa', () => {
  const before = st([s('ads-widget'), s('kb')]), after = st([s('ads-widget', { needs_you: ask }), s('kb')])
  it('quando compare o cambia, una volta sola', () => {
    expect(arrived(before, after).map(a => [a.session, a.text])).toEqual([['ads-widget', ask.reason]])
    expect(arrived(after, after)).toEqual([])
    expect(arrived(after, st([s('ads-widget', { needs_you: { ...ask, at: 90 } })])).length).toBe(1)
  })
  it('non al primo stato, e non per chi è al PC su quella sessione', () => {
    expect(arrived(null, after)).toEqual([])
    expect(arrived(before, st([s('ads-widget', { needs_you: ask, at_pc: true })]))).toEqual([])
  })
  it('urgente (contratto 1.180, needs-you --now) avvisa anche con la persona al PC', () => {
    expect(arrived(before, st([s('ads-widget', { needs_you: { ...ask, urgent: true }, at_pc: true })])).length).toBe(1)
  })
})

describe('l\'avviso in alto', () => {
  const st1 = st([s('ads-widget', { needs_you: ask }), s('kb')]), asks = [{ session: 'ads-widget', text: ask.reason, at: 50 }]
  const view = { page: false, wide: true, open: null, cols: ['ads-widget', 'kb'], strips: new Set<string>() }
  it('non c\'è se la chat è a schermo; c\'è da un\'altra chat, da una pagina e con la colonna ridotta a striscia', () => {
    expect(outOfSight(asks, st1, view)).toBeNull()
    expect(outOfSight(asks, st1, { ...view, cols: ['kb'] })).toEqual(asks[0])
    expect(outOfSight(asks, st1, { ...view, page: true })).toEqual(asks[0])
    // Visto con la richiesta vera del 22/12 17:45: supervisor-app era una striscia di 48 px e l'avviso non usciva.
    expect(outOfSight(asks, st1, { ...view, strips: new Set(['ads-widget']) })).toEqual(asks[0])
    expect(outOfSight(asks, st1, { ...view, wide: false, open: 'ads-widget' })).toBeNull()
    expect(outOfSight(asks, st1, { ...view, wide: false, open: 'kb' })).toEqual(asks[0])
  })
  it('sparisce quando la richiesta si chiude', () => {
    expect(outOfSight(asks, st([s('ads-widget')]), { ...view, cols: [] })).toBeNull()
  })
})

// Contratto 1.181: Claude Code blocca da solo un permesso dopo un paio di minuti, e a volte il dialogo non si riconosce.
describe('la domanda che scade e quella illeggibile', () => {
  const q = (x = {}) => ({ id: 'q1', kind: 'permission' as const, text: 'Do you want to proceed?', what: 'rm -rf build', options: [{ n: 1, label: 'Yes' }, { n: 2, label: 'No' }], tier: 'low' as const, asked_at: 60, ...x })
  const w = (x = {}, y: Partial<Session> = {}) => st([s('kb', { state: 'waiting', question: q(x), ...y })])
  it('il conto alla rovescia in minuti e secondi, mai sotto zero', () => {
    expect([countdown(200, 77), countdown(200, 195), countdown(200, 200), countdown(200, 260)]).toEqual(['2:03', '0:05', '0:00', '0:00'])
  })
  it('una domanda aperta sta in fascia, per prima, con la sua scadenza', () => {
    expect(pinned(w({ expires_at: 190, urgent: true }, { needs_you: ask }), 'kb').map(p => [p.kind, p.text, p.expiresAt])).toEqual([['question', 'rm -rf build', 190], ['needs_you', ask.reason, 1850]])
  })
  it('una col conto avvisa, anche al PC e anche se il conto compare dopo; una senza conto no; una volta sola', () => {
    const urgent = { expires_at: 190, urgent: true }
    expect(arrived(st([s('kb')]), w(urgent, { at_pc: true }))).toEqual([{ session: 'kb', text: 'rm -rf build', at: 60 }])
    expect(arrived(w(), w(urgent))).toHaveLength(1)
    expect(arrived(w(urgent), w(urgent))).toEqual([])
    expect(arrived(st([s('kb')]), w())).toEqual([])
  })
  it('l\'avviso in alto resta finché la domanda è aperta', () => {
    const a = [{ session: 'kb', text: 'rm -rf build', at: 60 }], v = { page: false, wide: false, open: null, cols: [], strips: new Set<string>() }
    expect(outOfSight(a, w({ urgent: true }), v)).toEqual(a[0])
    expect(outOfSight(a, st([s('kb')]), v)).toBeNull()
  })
  const card = (x: object) => render(QuestionCard, { props: { q: q(x), source: 'kb', onAnswer() {}, onChat() {}, onAllowAll() {} } }).body
  it('la carta mostra il conto; una illeggibile il testo e nessun tasto di risposta', () => {
    expect(card({ expires_at: Date.now() / 1000 + 90 })).toContain('data-testid="domanda-scade"')
    expect(card({})).not.toContain('data-testid="domanda-scade"')
    const u = card({ unreadable: true, options: [], what: null, tier: 'high', text: 'Il dialogo non si riconosce: rispondi al PC' })
    expect(u).toContain('Il dialogo non si riconosce: rispondi al PC')
    expect(u).not.toMatch(/class="(outl|opt|warn)/)
  })
})

describe('cosa si vede', () => {
  const base = { now: 100, onDone: () => {}, onOpen: () => {}, onMore: () => {} }
  it('la fascia: il testo intero e «Fatto»; per una scheda il tasto che la apre', () => {
    const items = pinned(st([s('ads-widget', { needs_you: ask })]), 'ads-widget')
    const html = render(InVista, { props: { ...base, items } }).body
    expect(html).toContain('Metti ora l\'impronta sul Pixel')
    expect(html).toContain('Fatto')
    const card = render(InVista, { props: { ...base, items: pinned(st([s('kb')], { approvals: [ok('a', 30)], commitments: [job('a', 'kb')] }), 'kb') } }).body
    expect(card).toContain('Titolo di a')
    expect(card).not.toContain('Fatto')
  })
  it('senza richieste la fascia non occupa niente', () => {
    expect(render(InVista, { props: { ...base, items: [] } }).body).not.toContain('data-testid')
  })
  it('l\'avviso da un\'altra chat dice quale sessione e cosa fare', () => {
    const html = render(AvvisoRichiesta, { props: { ask: { session: 'ads-widget', text: ask.reason, at: 50 }, onOpen: () => {}, onClose: () => {} } }).body
    expect(html).toContain('ads-widget')
    expect(html).toContain('Metti ora l\'impronta sul Pixel')
  })
})
