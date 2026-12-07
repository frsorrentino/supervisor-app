import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { Cmd, CmdResult, RootRequest } from './contract'
import { valoreD } from './rootFirma'

// Contratto 1.173 (app-root-approva-07-12): le schede «Comando di root» e le op root_*, sulla fixture del relay copiata intera.
const f = JSON.parse(readFileSync(new URL('../../../contract/root-sample.json', import.meta.url), 'utf8'))

describe('contratto 1.173: state.root e le op root_*', () => {
  it('tre schede: finita con exit e coda, consueta in attesa con avviso, fuori elenco col perché', () => {
    const [fin, cons, fuori] = f.root as RootRequest[]
    expect([fin.stato, fin.exit, fin.durata_s, fin.troncato]).toEqual(['finita', 0, 9, false])
    expect(cons.consueto && cons.stato === 'in_attesa' && cons.avviso?.startsWith('sorgenti apt non Ubuntu')).toBe(true)
    expect(fuori.consueto).toBe(false)
    expect(fuori.fuori_elenco).toMatch(/^rm non è/)
    expect((f.root_after as RootRequest[]).map(r => r.stato)).toEqual(['finita', 'in_esecuzione', 'rifiutata'])
  })

  it("il valore da firmare viene dall'argv della scheda, non da un campo del relay", async () => {
    const cons = f.root[1] as RootRequest & { da_firmare?: string }
    expect(cons.da_firmare).toBeUndefined()
    expect((await valoreD(cons.id, cons.sfida, cons.comando)).length).toBe(32)
    // una sfida che non è di 32 byte non si firma
    await expect(valoreD(cons.id, cons.sfida.slice(0, -3), cons.comando)).rejects.toThrow(/sfida/)
  })

  it('le op e i risultati: firma intatta, risposta della registrazione, codice nei rifiuti', () => {
    const cmds = f.cmds as Cmd[]
    expect(cmds.map(c => c.op)).toEqual(['root_approva', 'root_rifiuta', 'root_reg_info', 'root_registra', 'root_reg_stato', 'root_approva', 'root_reg_info'])
    expect(cmds[3].tipo).toBe('keystore')
    expect((cmds[0].firma as { tipo: string }).tipo).toBe('keystore')
    const rs = f.results as CmdResult[]
    expect(rs[2].risposta?.reg_id).toBe('abababababababababababababababab')
    expect(rs[3].risposta?.impronta).toBe('ab12 cd34 ef56 7890')
    expect([rs[5].codice, rs[6].codice]).toEqual(['scaduta', 'non_installato'])
  })
})
