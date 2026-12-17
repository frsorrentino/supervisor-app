import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { usageRows } from './usageToday'

describe('Oggi · quota per sessione (contratto 1.84, B5)', () => {
  it('dal più grande; sotto il 3 % insieme in «altre N»; senza dati niente', () => {
    const r = usageRows([
      { session: 'master', account: 'personale', tokens: 140, share: 0.14 },
      { session: 'supervisor-app', account: 'personale', tokens: 340, share: 0.34 },
      { session: 'officina', account: 'personale', tokens: 20, share: 0.02 },
      { session: 'curriculum', account: 'personale', tokens: 10, share: 0.01 },
    ])
    expect(r).toEqual({ rows: [{ key: 'personale/supervisor-app', session: 'supervisor-app', pct: 34 }, { key: 'personale/master', session: 'master', pct: 14 }], others: { n: 2, pct: 3 } })
    expect(usageRows([])).toBeNull()
    expect(usageRows(undefined)).toBeNull()
  })
  it('una sola voce piccola resta col suo nome', () => {
    expect(usageRows([{ session: 'master', account: 'p', tokens: 9, share: 0.9 }, { session: 'console', account: 'p', tokens: 1, share: 0.029 }]))
      .toEqual({ rows: [{ key: 'p/master', session: 'master', pct: 90 }, { key: 'p/console', session: 'console', pct: 3 }], others: null })
  })
  it('la stessa sessione su due account: chiavi distinte (each_key_duplicate in home, 17/12)', () => {
    const r = usageRows([
      { session: 'bisceglie1896.it', account: 'personale', tokens: 65, share: 0.38 },
      { session: 'bisceglie1896.it', account: 'professionale', tokens: 65, share: 0.786 },
      { session: 'master', account: 'personale', tokens: 35, share: 0.208 },
    ])!
    const keys = r.rows.map(u => u.key)
    expect(keys.every(k => typeof k === 'string')).toBe(true)
    expect(new Set(keys).size).toBe(r.rows.length)
    // e TodayPanel le usa come chiave dell'{#each}, non il nome della sessione
    const panel = readFileSync(new URL('./TodayPanel.svelte', import.meta.url), 'utf8')
    expect(panel).toContain('{#each usage.rows as u (u.key)}')
  })
})
