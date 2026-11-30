import { describe, expect, it } from 'vitest'
import type { Commitment } from './contract'
import { newCmd } from './transport'
import { canResume, inStandBy } from './standby'

// app-standby-per-te-26-11 (contratto 1.163): gli stessi casi di StandByTest in Kotlin.
const c = (task: string, waits: string | null | undefined, at = 100, short: string | null = null, session: string | null = 'win:alfa'): Commitment => ({
  task, title: `Il titolo lungo di ${task}`, short, session, state: 'running', approved: true, age_s: 0, idle_s: 0, stalled: false,
  paused: waits === undefined ? null : { reason: 'motivo', at, by: 'franz', waits },
})

describe('in stand by', () => {
  it('elenca solo i compiti messi da parte', () => {
    expect(inStandBy([c('a', 'standby'), c('b', 'person'), c('c', 'external'), c('d', null), c('e', undefined)]).map(x => x.task)).toEqual(['a'])
  })

  it('col titolo breve, la sessione e da quando', () => {
    expect(inStandBy([c('a', 'standby', 1700, 'Video promo')])).toEqual([{ task: 'a', title: 'Video promo', session: 'win:alfa', since: 1700 }])
    expect(inStandBy([c('b', 'standby', 100, '  ')])[0].title).toBe('Il titolo lungo di b')
  })

  it('il più recente in cima, e quelli appena ripresi fuori', () => {
    const all = [c('old', 'standby', 10), c('new', 'standby', 30), c('mid-b', 'standby', 20), c('mid-a', 'standby', 20)]
    expect(inStandBy(all).map(x => x.task)).toEqual(['new', 'mid-a', 'mid-b', 'old'])
    expect(inStandBy(all, new Set(['mid-a', 'mid-b'])).map(x => x.task)).toEqual(['new', 'old'])
    expect(inStandBy(null)).toEqual([])
  })

  it('Riprendi solo con un relay che conosce l\'op', () => {
    expect(canResume(['attese', 'standby'])).toBe(true)
    expect(canResume(['attese', 'silence'])).toBe(false)
    expect(canResume(null)).toBe(false)
  })

  it('il comando porta on e il device, che il relay pretende', () => {
    const r = newCmd('standby', null, 'app-y', undefined, undefined, { on: false })
    expect(r).toMatchObject({ op: 'standby', arg: 'app-y', on: false, device: 'web', session: null })
    // «Stand by» dai tasti del relay: il comando del tasto si stende sopra quello nuovo, come in waitAct.answerWait.
    expect({ ...newCmd('standby', null, 'app-y'), ...{ op: 'standby', session: null, arg: 'app-y', on: true } }).toMatchObject({ on: true, device: 'web' })
  })
})
