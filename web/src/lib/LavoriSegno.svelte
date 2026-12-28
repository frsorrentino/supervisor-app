<script lang="ts">
  import type { Work } from './contract'
  import { mine } from './lavoriAree'
  // Il segno dello stato di un lavoro (app-lavori-per-aree-27-12): fermo anche quello in corso, le animazioni accese pesano sul processore.
  // Uno fermo è grigio, uno in verifica ha la spunta (app-lavori-insieme-28-12).
  let { w, still = false }: { w: Work; still?: boolean } = $props()
</script>

<svg class="i {w.state}" class:mine={mine(w)} class:fermo={still && w.state === 'now' && !w.checking} viewBox="0 0 24 24" aria-hidden="true">
  {#if w.state === 'done'}<path d="M20 6 9 17l-5-5" />
  {:else if w.state === 'now' && w.checking}<circle cx="12" cy="12" r="8.5" /><path d="m8.5 12.2 2.4 2.4 4.6-4.9" />
  {:else if w.state === 'now'}<circle cx="12" cy="12" r="8.5" opacity=".35" /><path d="M12 3.5a8.5 8.5 0 0 1 8.5 8.5" />
  {:else if w.state === 'failed'}<path d="M18 6 6 18M6 6l12 12" />
  {:else}<circle cx="12" cy="12" r="7.5" />{/if}
</svg>

<style>
  .i { width: 18px; height: 18px; flex: none; fill: none; stroke: var(--tx3); stroke-width: 1.6; stroke-linecap: round; stroke-linejoin: round; }
  .done { stroke: var(--good); stroke-width: 2; }
  .now { stroke: var(--busy); stroke-width: 2; }
  .fermo { stroke: var(--tx3); }
  .failed { stroke: var(--red); stroke-width: 2; }
  .mine { stroke: var(--wait); stroke-width: 2; }
</style>
