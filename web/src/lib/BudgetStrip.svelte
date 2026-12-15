<script lang="ts">
  import { t } from './t'
  import TimeSplit from './TimeSplit.svelte'
  import TokenBudget from './TokenBudget.svelte'
  import type { timeSplit, tokenBars } from './budget'
  // app-home-affectui-15-12 (Franz 15/12 18:11, scelta A): la striscia «Budget» è una riga della lastra del tabellone, sotto i blocchi
  // «ferme» e «al lavoro», attaccata col filo da 1 px come le altre voci (variante A «Lastra» del 13/12). Time Split prende il posto del
  // blocco «% settimana»; Token Budget le sta accanto, e c'è solo coi run di fable-director. Le due tile stanno affiancate da 560 px di
  // larghezza della striscia, sotto una sopra l'altra.
  type Usage = { pct: number; tick: number | null; tone: string; label: string; open: boolean; reset?: string | null }
  // Revisione finale (I1): le due tile sono indipendenti; Time Split c'è con le origini e il blocco dell'utilizzo, Token Budget coi run.
  let { split = null, usage = null, bars = null, working = false, onUsage }: {
    split?: ReturnType<typeof timeSplit>; usage?: Usage | null; bars?: ReturnType<typeof tokenBars>; working?: boolean; onUsage: () => void
  } = $props()
</script>

<section class="bud" data-testid="home-budget" aria-label={t.budgetTitle}>
  <h3 class="bh">{t.budgetTitle}</h3>
  <div class="tiles" class:two={!!bars && !!split && !!usage}>
    {#if split && usage}<TimeSplit {split} {usage} {working} {onUsage} />{/if}
    {#if bars}<TokenBudget {bars} />{/if}
  </div>
</section>

<style>
  .bud { container-type: inline-size; border-top: 1px solid var(--line); }
  .bh { margin: 0; padding: 10px 12px 0; font: 500 11.5px var(--mono); letter-spacing: .08em; text-transform: uppercase; color: var(--tx3); }
  .tiles { display: grid; grid-template-columns: 1fr; }
  .tiles > :global(* + *) { border-top: 1px solid var(--line); }
  @container (min-width: 560px) {
    .tiles.two { grid-template-columns: 1fr 1fr; }
    .tiles.two > :global(* + *) { border-top: 0; border-left: 1px solid var(--line); }
  }
</style>
