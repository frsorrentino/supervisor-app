import { readFileSync } from 'node:fs'
import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import type { RootRequest } from './contract'
import RootAvviso from './RootAvviso.svelte'
import RootSheet from './RootSheet.svelte'

// app-root-dispositivo-28-12 (Franz 28/12 15:03: «la conferma di un comando root appaia solo sul dispositivo abilitato e sugli altri
// appare un avviso che dice di accettare su quel dispositivo»): l'avviso e il foglio in sola lettura. Gemello di RootDispositivoTest.kt.
const f = JSON.parse(readFileSync(new URL('../../../contract/root-sample.json', import.meta.url), 'utf8'))
const [, cons, fuori] = f.root as RootRequest[]
const now = cons.creata + 60
const altrove = { dove: 'altrove', nome: 'Pixel di prova' } as const
const no = () => {}
const avviso = (rr: RootRequest[], dove: object) => render(RootAvviso, { props: { rr, dove, now, onApri: no, onRegistra: no } as never }).body
const foglio = (r: RootRequest, dove: object) => render(RootSheet, { props: { r, dove, now, onFirma: no, onApprova: no, onRifiuta: no, onClose: no, onRegistra: no } as never }).body

describe('app-root-dispositivo-28-12: avviso sugli altri dispositivi', () => {
  it('dice dove approvare, con sessione, motivo e minuti', () => {
    const b = avviso([cons], altrove)
    for (const s of ['Comando di root: approva sul Pixel di prova', cons.sessione, cons.motivo, '9 min']) expect(b).toContain(s)
    expect(b).not.toContain('data-testid="root-registra"')
  })
  it('più richieste: il conto nel titolo e una riga per ognuna', () => {
    const b = avviso([cons, fuori], altrove)
    expect(b).toContain('2 comandi di root: approva sul Pixel di prova')
    expect(b.match(/data-testid="root-avviso-riga"/g)).toHaveLength(2)
  })
  it('nessun dispositivo abilitato: porta alla registrazione', () => {
    const b = avviso([cons], { dove: 'registra' })
    expect(b).toContain('Comando di root: registra un dispositivo per approvarlo'); expect(b).toContain('data-testid="root-registra"')
  })
})

describe('app-root-dispositivo-28-12: il foglio in sola lettura', () => {
  it('altrove: il comando intero e «Rifiuta», senza il tasto che approva né «Ho letto»', () => {
    const b = foglio(fuori, altrove)
    expect(b).toContain(fuori.comando_testo); expect(b).toContain('data-testid="root-rifiuta"'); expect(b).toContain('Si approva sul Pixel di prova')
    expect(b).not.toContain('data-testid="root-approva"'); expect(b).not.toContain('data-testid="root-letto"')
  })
  it('qui: tutto come prima', () => {
    const b = foglio(fuori, { dove: 'qui' })
    expect(b).toContain('data-testid="root-approva"'); expect(b).toContain('data-testid="root-letto"')
  })
})
