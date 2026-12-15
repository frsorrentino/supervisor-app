import { describe, expect, it } from 'vitest'
import { parseFdRuns } from './fdRuns'
import fdRaw from '../../../contract/fd-runs-sample.json?raw'
import shareRaw from '../../../contract/w7-share-sample.json?raw'
import type { Session } from './contract'

// app-home-affectui-15-12, contratto 1.178: l'op passiva fd_runs e sessions[].w7_share.
describe('fd_runs', () => {
  it('legge la fixture del relay', () => {
    const r = parseFdRuns(fdRaw)!
    expect(r.available).toBe(true)
    expect(r.gate).toEqual({ warn: 2, block: 3 })
    expect(r.runs).toHaveLength(2)
    expect(r.runs[0].ratio).toBe(2.53)
    expect(r.runs[0].models[0]).toBe('claude-opus-5-5')
    expect(r.runs[1].ratio).toBeNull()
    expect(r.runs[1].models).toEqual([])
  })
  it('testo rotto o senza runs: null', () => {
    expect(parseFdRuns('{')).toBeNull()
    expect(parseFdRuns('{"available":true}')).toBeNull()
  })
  it('senza fable-director: available false e nessun run', () => {
    const r = parseFdRuns('{"at":1,"available":false,"gate":{"warn":2,"block":3},"runs":[{"id":1}]}')!
    expect(r.available).toBe(false)
    expect(r.runs).toEqual([])
  })
})

describe('w7_share', () => {
  it('la sessione su un altro host non ha la quota', () => {
    const s = (JSON.parse(shareRaw) as { sessions: Session[] }).sessions
    expect(s[0].w7_share).toBe(23.9)
    expect(s[1].w7_share).toBe(0)
    expect(s[2].w7_share).toBeUndefined()
  })
})
