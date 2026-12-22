<script lang="ts">
  import { countdown } from './inVista'
  import { t } from './t'
  // Contratto 1.181: Claude Code blocca da solo la richiesta a `at`; i secondi scorrono qui, senza aspettare lo stato.
  let { at }: { at: number } = $props()
  let now = $state(Date.now() / 1000)
  $effect(() => { const i = setInterval(() => (now = Date.now() / 1000), 1000); return () => clearInterval(i) })
</script>

<span class="cr" data-testid="domanda-scade">{t.pinBlocks(countdown(at, now))}</span>

<style>
  .cr { font: 600 14px/20px var(--display); color: var(--wait); font-variant-numeric: tabular-nums; }
</style>
