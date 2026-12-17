import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { t } from './t'

// Franz 17/12 (via master): «Tutti i dettagli» era l'unica voce di Utilizzo con › e i suoi due grafici (Dove è andata la settimana,
// Run di fable-director) restavano sempre aperti sotto. Diventa «Dettagli», richiudibile come le sorelle, chiusa di default.
const src = (f: string) => readFileSync(new URL(f, import.meta.url), 'utf8')

describe('Utilizzo · Dettagli', () => {
  it('si chiama Dettagli', () => {
    expect(t.usageDetails).toBe('Dettagli')
    expect(src('./t.ts')).toContain("usageDetails: 'Details'")
  })
  it('è una voce che si apre e si chiude con la freccia giù, come Sessioni e Oggi, e parte chiusa', () => {
    const u = src('./Utilizzo.svelte')
    expect(u).toContain(`aria-expanded={open === 'details'} onclick={() => toggle('details')}`)
    expect(u).toContain(`{@render arrow('details')}`)
    expect(u).toContain(`{#if open === 'details'}`)
    const row = u.split('\n').find(l => l.includes("toggle('details')"))!
    expect(row).toContain('{t.usageDetails}')
    expect(row).not.toContain('chevron_right')
    // `open` parte da startOpen, null: nessuna voce aperta
    expect(u).toContain('let open = $state<string | null>(startOpen)')
  })
  it('aperta mostra i grafici del budget e il passaggio alla pagina Utilizzo e limiti', () => {
    const u = src('./Utilizzo.svelte')
    const at = u.indexOf(`{#if open === 'details'}`)
    const block = u.slice(at, u.indexOf('\n  {/if}', at))
    expect(block).toContain('{@render details()}')
    expect(block).toContain('onclick={onDetails}')
  })
  it('nella home i grafici stanno dentro Dettagli, non più in una carta sempre aperta sotto Utilizzo', () => {
    const h = src('./Home.svelte')
    expect(h).toContain('{@render usageBlock(budget ? budgetBare : null)}')
    expect(h).not.toMatch(/\{@render \(usageBlock \?\? usage\)\(\)\}<\/div>\{@render budgetIn\(\)\}/)
  })
})
