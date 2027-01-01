import { readFileSync } from 'node:fs'
import { render } from 'svelte/server'
import { beforeEach, describe, expect, it } from 'vitest'
import { servePile } from './blocked'
import type { CmdResult, Elicitation, Question, State } from './contract'
import { coverer, openElicitations, refusal } from './elicit'
import { answerElicit, elicits, resetElicits, visibleElicits } from './elicits.svelte'
import ElicitationCard from './ElicitationCard.svelte'
import QuestionCard from './QuestionCard.svelte'
import { approves, permissionCard } from './questionRules'
import { resultTimeoutMs } from './transport'
import { t } from './t'

// app-domanda-terminale-01-01 (contratto 1.200): una domanda MCP rimasta nel terminale e il permesso che ci sta sotto. L'esempio è quello
// di supervisor, uguale; gli stessi casi in DomandaTerminaleTest.kt.
const fx = JSON.parse(readFileSync(new URL('../../../contract/elicitation-terminal.json', import.meta.url), 'utf8')) as { elicitation: Elicitation; session_question: Question; refused: { ok: boolean; text: string } }
const e = fx.elicitation, q = fx.session_question
const now = e.asked_at + 3 * 3600
const res = (ok: boolean, text: string) => ({ id: 'c', ok, text, at: now }) as CmdResult
const card = (x: Elicitation = e, at = now) => render(ElicitationCard, { props: { e: x, now: at, onAnswer() {} } }).body
const perm = (x: object = {}) => render(QuestionCard, { props: { q: { ...q, ...x } as Question, source: 'atlas-shop', onAnswer() {}, onChat() {}, onAllowAll() {} } }).body
beforeEach(() => resetElicits())

describe('la domanda rimasta nel terminale', () => {
  it('dice da quando è aperta, senza conto alla rovescia', () => {
    expect(card()).toContain(t.elicitTerminal('atlas-shop', '3\u00a0h'))
    expect(card()).not.toMatch(/\d+:\d\d/)
  })
  it('una che aspetta ancora ha il suo conto', () => expect(card({ ...e, where: undefined, expires_at: now + 75 })).toContain(t.elicitMeta('atlas-shop', '1:15')))
  it('resta finché il relay la manda, anche oltre le 24 ore; una col conto finito va via', () => {
    const st = { elicitations: [e] } as unknown as State
    expect(openElicitations(st, e.expires_at + 10)).toHaveLength(1)
    expect(openElicitations({ elicitations: [{ ...e, where: undefined }] } as unknown as State, e.expires_at + 10)).toEqual([])
  })
  it('non passa per una che scade: in cima resta chi scade davvero', () => {
    const other = { ...e, id: 'e-2', session: 'blog', where: undefined, asked_at: now, expires_at: e.expires_at + 999 }
    expect(servePile({ waiting: [], rest: [], elicitations: [e, other], oks: [] }).items.map(x => [x.key, x.expires])).toEqual([['e:e-2', other.expires_at], [`e:${e.id}`, null]])
  })
})

describe('la risposta scritta nel terminale', () => {
  it('ci mette fino a 20 secondi: il comando aspetta di più', () => expect(resultTimeoutMs('elicit')).toBeGreaterThanOrEqual(60_000))
  it('intanto la scheda resta e dice che sta scrivendo, coi tasti fermi', async () => {
    let done!: (r: CmdResult) => void
    const p = answerElicit(e, () => new Promise<CmdResult>(r => (done = r)))
    expect(visibleElicits([e])).toEqual([e])
    const b = card()
    expect(b).toContain(t.elicitWriting)
    expect(b.match(/<button[^>]*disabled/g)).toHaveLength(4)
    done(res(true, `answered tracker (${e.id})`))
    expect(await p).toBe(true)
    expect(visibleElicits([e])).toEqual([])
  })
  it('una domanda che aspetta ancora sparisce subito, come prima, e torna col rifiuto', async () => {
    const w = { ...e, where: undefined }
    let done!: (r: CmdResult) => void
    const p = answerElicit(w, () => new Promise<CmdResult>(r => (done = r)))
    expect(visibleElicits([w])).toEqual([])
    done(res(false, 'no')); await p
    expect(visibleElicits([w])).toEqual([w])
  })
  it('un rifiuto si legge nella scheda e la domanda resta', async () => {
    await answerElicit(e, async () => res(false, fx.refused.text))
    expect(visibleElicits([e])).toEqual([e])
    const b = card()
    expect(b).toContain(t.elicitNotTaken('Must be a valid email address, e.g. user@example.com'))
    expect(b).not.toContain(t.elicitWriting)
    expect(b).not.toContain(e.id)
  })
  it('senza risposta dal PC lo dice, e la domanda resta', async () => {
    await answerElicit(e, async () => null)
    expect(card()).toContain(t.elicitNoAnswer)
  })
  it('riprovare toglie il rifiuto di prima', async () => {
    await answerElicit(e, async () => res(false, fx.refused.text))
    void answerElicit(e, () => new Promise(() => {}))
    expect(card()).not.toContain('Must be a valid email')
  })
  it('due tocchi mandano una risposta sola', async () => {
    let n = 0
    void answerElicit(e, () => { n++; return new Promise(() => {}) })
    await answerElicit(e, async () => { n++; return res(true, '') })
    expect(n).toBe(1)
  })
  it('i rifiuti in parole', () => {
    expect(refusal(e.id, fx.refused.text)).toBe(t.elicitNotTaken('Must be a valid email address, e.g. user@example.com'))
    expect(refusal(e.id, `${e.id}: another question covers it in the terminal, answer that one first`)).toBe(t.elicitCovered)
    expect(refusal(e.id, `${e.id}: no question waiting`)).toBe('no question waiting')
  })
})

describe('il permesso coperto', () => {
  it('mostra la frase e cosa si approva, e il tasto che apre la domanda', () => {
    elicits.open = [e]
    const b = perm()
    expect(b).toContain('covers it in the terminal')
    expect(b).toContain('Publish the docs: git push origin main')
    expect(b).toContain(t.elicitOpenCover('tracker'))
    expect(coverer(q, [e])).toBe(e)
  })
  it("senza id, o con una domanda che non c'è, solo la frase", () => {
    elicits.open = [e]
    expect(perm({ covered_by: { server: 'tracker' } })).not.toContain('data-testid="apri-domanda"')
    elicits.open = []
    const b = perm()
    expect(b).toContain('covers it in the terminal')
    expect(b).not.toContain('data-testid="apri-domanda"')
  })
  it('chiusa la domanda tornano i tasti del permesso', () => {
    elicits.open = []
    const b = perm({ covered_by: undefined, unreadable: undefined, text: 'Do you want to proceed?', options: [{ n: 1, label: 'Yes' }, { n: 2, label: 'No' }] })
    expect(b).toContain('Yes'); expect(b).not.toContain('data-testid="apri-domanda"')
  })
  it('dove c\'è una riga sola dice la frase, non un permesso che non si può dare', () => {
    expect(approves(q)).toBeNull()
    expect(approves({ ...q, covered_by: null })).toBe(q.what)
    expect(permissionCard(q)).toMatchObject({ main: q.what, question: q.text })
  })
})
