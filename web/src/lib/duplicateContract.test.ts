import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { Cmd, CmdResult, Session } from './contract'
import { cleanupOf, closeDuplicateOk } from './masterService'

// Contratto 1.174 (app-doppioni-08-12): sessions[].duplicate_of e l'op close_duplicate, sulla fixture del relay copiata intera; e
// quando la scheda offre «Chiudi il doppione». Gemello di DuplicateContractTest.kt.
const f = JSON.parse(readFileSync(new URL('../../../contract/duplicate-sample.json', import.meta.url), 'utf8'))
const ops = ['prompt', 'close', 'close_duplicate']
const [master, dup] = (f.sessions as Session[]).map(s => ({ ...s, state: 'idle', since: 0, finished: false, duplicate_of: s.duplicate_of ?? null }) as Session)

describe('contratto 1.174: duplicate_of e close_duplicate', () => {
  it('master-2 è il doppione di master, master no', () => {
    expect([master.duplicate_of, master.attached]).toEqual([null, true])
    expect([dup.duplicate_of, dup.attached]).toEqual(['master', false])
  })

  it("il tasto sta sul doppione senza finestra e solo con l'op offerta", () => {
    expect(closeDuplicateOk(dup, ops)).toBe(true)
    expect(closeDuplicateOk(master, ops)).toBe(false)
    expect(closeDuplicateOk(dup, ops.filter(o => o !== 'close_duplicate'))).toBe(false)
    expect(closeDuplicateOk(dup, undefined)).toBe(false)
    // aperta in una finestra al PC: il relay la rifiuta, la scheda non la offre
    expect(closeDuplicateOk({ ...dup, attached: true }, ops)).toBe(false)
    // al lavoro resta un doppione: il tasto c'è anche se la pulizia (solo a sessione ferma) non la propone
    const busy = { ...dup, state: 'busy' } as Session
    expect(closeDuplicateOk(busy, ops)).toBe(true)
    expect(cleanupOf(busy, true, 1)).toBeNull()
  })

  it("l'op col nome in arg e i risultati: chiuso, rifiuti col motivo in text", () => {
    const [c] = f.cmds as Cmd[]
    expect([c.op, c.arg, c.session]).toEqual(['close_duplicate', 'master-2', null])
    const rs = f.results as CmdResult[]
    expect(rs.map(r => r.ok)).toEqual([true, false, false])
    expect(rs[0].text).toBe('chiuso il doppione «master-2»; resta «master»')
    expect(rs[1].text).toMatch(/aperta in una finestra al PC/)
    expect(rs[2].text).toMatch(/non è il doppione/)
  })
})
