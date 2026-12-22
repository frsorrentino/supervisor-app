import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import type { QuotaAccount } from './contract'
import { DemoTransport } from './demoTransport'
import { build } from './overview'
import Utilizzo from './Utilizzo.svelte'

// app-quota-altro-account-22-12 (Franz 21/12 20:58, «la quota personale è a 85% ma la professionale dovrebbe essere 100%»): l'account di
// lavoro aveva la lettura vecchia e spariva; `ospiti`, dello stesso tipo ma con l'abbonamento della personale, ne prendeva il nome.
describe('gli account nel blocco Utilizzo', () => {
  const base = new DemoTransport().state
  const now = base.ts
  const q = (o: Partial<QuotaAccount>) => ({ h5: null, w7: null, reset_h5: null, reset_w7: now + 86400, stale: false, ...o }) as QuotaAccount
  const rows = (quota: Record<string, QuotaAccount>) => {
    const st = { ...base, quota }
    const rings = build(st, [], {}, now, undefined, false).rings
    const { body } = render(Utilizzo, { props: { rings, st, page: null, data: null, now, onDetails: () => {} } })
    const text = body.replace(/<!--.*?-->/g, '')
    return [...text.matchAll(/class="lab[^"]*">([^<]+)<\/span>.*?class="val[^"]*">(\d+%)<.*?data-testid="utilizzo-azzera-w7">([^<]+)</gs)].map((m) => [m[1], m[2], m[3]])
  }

  it('la lettura vecchia resta col suo valore, il suo nome e scritto che non è aggiornata', () => {
    const r = rows({ personale: q({ w7: 84, kind: 'personal' }), professionale: q({ w7: 95, kind: 'work', stale: true }), ospiti: q({ w7: 84, kind: 'work' }) })
    expect(r.map(([n, v]) => [n, v])).toEqual([['Personale', '84%'], ['ospiti', '84%'], ['professionale', '95%']])
    expect(r[2][2]).toBe('non aggiornata')
    expect(r[1][2]).toMatch(/^si azzera/)
  })
  it('un account di lavoro mai letto non lascia il suo nome a un altro', () => {
    const r = rows({ personale: q({ w7: 84, kind: 'personal' }), professionale: q({ kind: 'work' }), ospiti: q({ w7: 84, kind: 'work' }) })
    expect(r.map(([n]) => n)).toEqual(['Personale', 'ospiti'])
  })
  it('un solo account per tipo: Personale e Professionale, come prima', () => {
    const r = rows({ personale: q({ w7: 84, kind: 'personal' }), pixel: q({ w7: 95, kind: 'work' }) })
    expect(r.map(([n]) => n)).toEqual(['Personale', 'Professionale'])
  })
})
