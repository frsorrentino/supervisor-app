<script lang="ts">
  import type { Tally } from './lavoriAree'
  // La barra di un'area (app-lavori-per-aree-27-12): verde fatto, blu in corso, ambra aspetta te, grigio il resto. I numeri sono scritti accanto.
  let { x }: { x: Tally } = $props()
  const rest = $derived(x.queue + x.failed)
</script>

<span class="b" aria-hidden="true">{#if x.done}<i class="done" style:flex={x.done}></i>{/if}{#if x.now}<i class="now" style:flex={x.now}></i>{/if}{#if x.mine}<i class="mine" style:flex={x.mine}></i>{/if}{#if rest || !x.total}<i class="rest" style:flex={rest || 1}></i>{/if}</span>

<style>
  .b { display: flex; gap: 2px; height: 3px; }
  i { min-width: 3px; border-radius: 2px; }
  .done { background: var(--good); }
  .now { background: var(--busy); }
  .mine { background: var(--wait); }
  .rest { background: var(--s3); }
</style>
