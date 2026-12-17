import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { FOLDING } from './homeCats'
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

  // Franz 17/12 (via master), home desktop a quattro colonne: in Risorse le voci non avevano la ⌄ e restavano aperte, in Bacheca sì.
  it('nella colonna Risorse Utilizzo e Pagella si aprono e si chiudono come le voci di Bacheca, chiuse all’inizio', () => {
    expect(FOLDING.has('usage')).toBe(true)
    expect(FOLDING.has('pagella')).toBe(true)
    const h = src('./Home.svelte')
    const at = h.indexOf("{#if usage && showUsage && (part === 'tools' || part === 'top')}")
    const block = h.slice(at, h.indexOf("{:else if usage && showUsage && !part}", at))
    expect(block).toContain("{@render sec('usage', t.homeUsage, 'data_usage', null, 'home-sez-utilizzo', usageLine)}")
    expect(block).toContain('{#if open.usage}')
    expect(block).not.toContain('sec static')
    expect(h).toMatch(/SEC_START = \{[^}]*usage: false/)
    // le voci del tabellone non si riaprono da sole in Risorse
    expect(h).toContain("if (!part || part === 'top' || part === 'tools') return")
  })
  it('anche PC Windows, Ricorrenti e Lancio rapido partono chiuse, e il browser ricorda le aperture', () => {
    const d = src('./DeskTools.svelte')
    expect(d).toContain("const OPEN = 'cm.tools_open'")
    expect(d).toContain('aria-expanded={!!shown[k]}')
    for (const k of ['win', 'recurring', 'launch']) expect(d).toContain(`{#if shown.${k}}`)
  })
})
