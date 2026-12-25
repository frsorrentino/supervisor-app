import { render } from 'svelte/server'
import { readFileSync } from 'node:fs'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { DemoTransport } from './demoTransport'
import Feed from './Feed.svelte'
import { PAROLE, pensiero } from './pensiero'

// app-parole-pensiero-25-12. Gli stessi casi, e lo stesso elenco, di PensieroTest.kt: se web e nucleo divergono, uno dei due cade.
const c = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/pensiero-cases.json', import.meta.url), 'utf8'))

describe('la parola mentre una sessione pensa', () => {
  it('l’elenco è quello del nucleo', () => expect(PAROLE).toEqual(c.words))
  for (const x of c.cases) it(x.name, () => expect(pensiero(x.session, x.turn, x.now)).toBe(x.out))
  it('non si ripete finché non sono passate tutte', () => {
    for (const s of ['tema-plasma', 'blog', 'a']) expect(new Set(c.words.map((_: string, i: number) => pensiero(s, 1000, 1000 + i * 20))).size).toBe(c.words.length)
  })
})

describe('la riga viva', () => {
  afterEach(() => vi.useRealTimers())
  const st = new DemoTransport().state
  const x = c.cases[1]
  const line = (over: object) => {
    vi.useFakeTimers(); vi.setSystemTime(x.now * 1000)
    const s = { ...st.sessions[0], name: x.session, state: 'busy', turn_started: x.turn, tool: null, tool_note: null, question: null, ...over }
    const { body } = render(Feed, { props: { st, s, items: [], entries: [], now: x.now } as never })
    return body.slice(body.indexOf('data-testid="chat-riga-viva"')).split('</svg>')[1].replaceAll(/<!--.*?-->/g, '')
  }
  it('mostra la parola, e al lettore di schermo dice sempre «sto pensando»', () => {
    const l = line({})
    expect(l).toContain('36 s · ')
    expect(l).toMatch(new RegExp(`<span[^>]*aria-hidden="true"[^>]*>${x.out}</span>`))
    expect(l).toMatch(/<span class="sr[^>]*>sto pensando<\/span>/)
    expect(l).not.toContain('sta pensando')
  })
  it('con un passo vero resta il passo', () => {
    const l = line({ tool: 'Bash', tool_note: 'Rileggo la guida' })
    expect(l).toContain('Rileggo la guida')
    for (const w of c.words) expect(l).not.toContain(`${w}…`)
    expect(l).not.toContain('sto pensando')
  })
})
