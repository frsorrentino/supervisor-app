<script lang="ts">
  import { flip } from 'svelte/animate'
  import { fly } from 'svelte/transition'
  import { t } from './t'
  import { lang } from './lang'
  import { tokens } from './subagents'
  import { reducedMotion } from './motion'
  import { modelColor, tokenBars } from './budget'
  // app-home-affectui-15-12 (affectUI token-budget, mockup docs/mockup/affectui-home/proposta-home.html, tile 3): i run di fable-director
  // (contratto 1.178, op fd_runs) contro il gate. Una barra per run, dal più vecchio: altezza = output usato sulla stima (tetto 4×), le linee
  // tratteggiate al gate 2× e 3×, la parte oltre il 2× in rosa, il colore del modello più usato; un run senza misura è una barra vuota.
  // Movimento: le barre crescono dal basso una volta; un run nuovo entra da destra e gli altri scorrono (flip). Nessun brillio: i run sono
  // chiusi. Riduci movimento: tutto fermo.
  const CAP = 4
  let { bars }: { bars: NonNullable<ReturnType<typeof tokenBars>> } = $props()
  const shown = $derived(bars.bars)
  const legend = [['Opus', 'opus'], ['Sonnet', 'sonnet'], ['Fable', 'fable'], ['Haiku', 'haiku']] as const
  let mounted = $state(false)
  $effect(() => { mounted = true })
</script>

<div class="tb" data-testid="home-budget-runs" role="img" aria-label={t.budgetRunsAria(shown.length, bars.overN, bars.median == null ? null : tokens(bars.median, lang === 'en'), bars.unmeasuredN)}>
  <span class="top">
    <b class="n">{bars.median == null ? '–' : tokens(bars.median, lang === 'en')}</b>
    <span class="lab">{t.budgetRunsMedian}</span>
    <span class="gate">{t.budgetRunsGate(bars.warn)}</span>
  </span>
  <span class="cap">{t.budgetRunsTitle}</span>
  <span class="plot" aria-hidden="true">
    <span class="line warn" style:bottom="{(bars.warn / CAP) * 100}%"><em>{bars.warn}×</em></span>
    <span class="line block" style:bottom="{(bars.block / CAP) * 100}%"><em>{bars.block}×</em></span>
    {#each shown as b, i (b.id)}
      <span class="bw" animate:flip={{ duration: reducedMotion() ? 0 : 320 }} in:fly={{ x: mounted && !reducedMotion() ? 24 : 0, duration: mounted && !reducedMotion() ? 320 : 0 }}>
        {#if b.unmeasured}<i class="bar none"></i>
        {:else}<i class="bar" style:height="{Math.max(4, b.h * 100)}%" style:--c={b.color} style:--over="{b.over * 100}%" style:--i={i}></i>{/if}
      </span>
    {/each}
  </span>
  <span class="leg">
    {#each legend as [name, id] (id)}<span class="li"><i style:background={modelColor(id)}></i>{name}</span>{/each}
    <span class="sum">{[bars.overN ? t.budgetRunsOver(bars.overN) : '', bars.unmeasuredN ? t.budgetRunsUnmeasured(bars.unmeasuredN) : ''].filter(Boolean).join(' · ')}</span>
  </span>
</div>

<style>
  .tb { display: flex; flex-direction: column; gap: 7px; min-width: 0; padding: 10px 12px 12px; color: var(--tx); }
  .top { display: flex; align-items: flex-start; gap: 10px; }
  .n { flex: none; font: 700 32px/1 var(--display); letter-spacing: -0.01em; font-variant-numeric: tabular-nums; }
  .lab { flex: 1; min-width: 0; padding-top: 2px; font-size: 13.5px; line-height: 1.25; color: var(--tx2); }
  .gate { flex: none; padding-top: 6px; font: 500 12px var(--mono); color: var(--tint-rose); }
  .cap { font: 500 11.5px var(--mono); letter-spacing: .06em; text-transform: uppercase; color: var(--tx3); }
  /* Le barre del mockup: in basso, 3 px fra l'una e l'altra, angoli di 3 in cima; la parte oltre il gate rosa. */
  .plot { position: relative; display: flex; align-items: flex-end; gap: 3px; height: 52px; }
  .bw { flex: 1 1 0; min-width: 0; height: 100%; display: flex; align-items: flex-end; }
  .bar { width: 100%; border-radius: 3px 3px 1px 1px; transform-origin: 50% 100%;
    background: linear-gradient(to top, var(--c) calc(100% - var(--over)), var(--tint-rose) calc(100% - var(--over)));
    animation: sale 460ms cubic-bezier(.23, 1, .32, 1) both; animation-delay: calc(var(--i) * 18ms); }
  .bar.none { height: 30%; background: none; box-shadow: inset 0 0 0 1px var(--line); animation: none; }
  @keyframes sale { from { transform: scaleY(0); } to { transform: scaleY(1); } }
  .line { position: absolute; left: 0; right: 0; height: 0; border-top: 1px dashed color-mix(in srgb, var(--tint-rose) 70%, transparent); pointer-events: none; z-index: 1; }
  .line.block { border-top-color: color-mix(in srgb, var(--tx2) 60%, transparent); }
  .line em { position: absolute; right: 0; bottom: 1px; font: 500 10px var(--mono); font-style: normal; color: var(--tx3); }
  .leg { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 10px; font-size: 12.5px; color: var(--tx2); }
  .li { display: inline-flex; align-items: center; gap: 5px; }
  .li i { width: 8px; height: 8px; border-radius: 2px; }
  .sum { margin-left: auto; font-family: var(--mono); font-size: 11.5px; color: var(--tx3); }
  @media (prefers-reduced-motion: reduce) { .bar { animation: none; } }
</style>
