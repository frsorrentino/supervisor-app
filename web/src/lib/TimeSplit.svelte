<script lang="ts">
  import { t } from './t'
  import { lang } from './lang'
  import { odometro } from './odometro'
  import { ORIGIN_COLOR, type Origin, timeSplit } from './budget'
  // app-home-affectui-15-12 (affectUI agent-time-split, mockup docs/mockup/affectui-home/proposta-home.html, tile 2): il blocco «% settimana»
  // del tabellone diventa la prima tile della striscia «Budget». Il numero, la riga e l'azzeramento sono quelli del blocco di prima
  // (usageCell di Home, anche quando dice le 5 ore vicine al limite); sotto, 40 tick colorati per origine dicono dove è andata la
  // settimana. Movimento: i tick crescono da sinistra a onda una volta sola; con una sessione al lavoro l'ultimo tick «Sessioni» brilla
  // piano; puntando una voce della legenda gli altri tick sfumano. Riduci movimento: tutto fermo.
  type Usage = { pct: number; tick: number | null; tone: string; label: string; open: boolean; reset?: string | null }
  let { split, usage, working = false, onUsage, head = true }: { split: NonNullable<ReturnType<typeof timeSplit>>; usage: Usage; working?: boolean; onUsage: () => void; head?: boolean } = $props()
  let hot = $state<Origin | null>(null)
  const lastSession = $derived(split.ticks.lastIndexOf('sessions'))
  const fmt = (x: number) => x.toFixed(1).replace(/\.0$/, '').replace('.', lang === 'en' ? '.' : ',')
</script>

{#snippet origins()}
  <span class="cap">{t.budgetSplitTitle}</span>
  <span class="ticks" aria-hidden="true">
    {#each split.ticks as k, i}<i class:dim={hot && hot !== k} class:live={working && i === lastSession} style:--c={ORIGIN_COLOR[k]} style:--i={i}></i>{/each}
    {#if usage.tick != null}<span class="now" style:left="{Math.min(100, Math.max(0, usage.tick))}%"></span>{/if}
  </span>
  <span class="leg">
    {#each split.legend as l (l.key)}
      <span class="li" role="presentation" onpointerenter={(e) => { if (e.pointerType === 'mouse') hot = l.key }} onpointerleave={() => (hot = null)}>
        <i style:background={ORIGIN_COLOR[l.key]}></i><span class="ln">{t.budgetOrigin[l.key]}</span><span class="lv">{t.budgetOriginLine(fmt(l.pts), Math.round(l.share * 100))}</span>
      </span>
    {/each}
  </span>
{/snippet}
<!-- Franz 16/12 (via master): nella sezione Utilizzo di Risorse la tile è senza la riga del numero (`head` falso), perché Utilizzo ha già la
     barra della settimana: restano i tick per origine e la legenda. -->
{#if head}
<button class="ts" data-testid="home-budget-split" aria-expanded={usage.open} onclick={onUsage}>
  <span class="top">
    <b class="n" style:color={usage.tone === 'var(--tx2)' ? null : usage.tone}><span use:odometro={usage.pct}></span><sup>%</sup></b>
    <span class="lab"><span>{usage.label}</span>{#if usage.reset}<small data-testid="home-box-utilizzo-azzera">{usage.reset}</small>{/if}</span>
    <span class="ms chev" aria-hidden="true">{usage.open ? 'expand_less' : 'expand_more'}</span>
  </span>
  {@render origins()}
</button>
{:else}
<div class="ts bare" data-testid="home-budget-split">{@render origins()}</div>
{/if}

<style>
  .ts { position: relative; display: flex; flex-direction: column; gap: 7px; min-width: 0; padding: 10px 12px 12px; text-align: left; color: var(--tx); cursor: pointer; }
  .ts:hover, .ts[aria-expanded='true'] { background: var(--s2); }
  .ts.bare, .ts.bare:hover { cursor: default; background: none; }
  .ts:focus-visible { outline: 2px solid var(--tx); outline-offset: -2px; }
  .top { display: flex; align-items: flex-start; gap: 10px; padding-right: 22px; }
  .n { flex: none; font: 700 32px/1 var(--display); letter-spacing: -0.01em; font-variant-numeric: tabular-nums; }
  .n sup { font-size: 17px; font-weight: 600; vertical-align: 10px; margin-left: 2px; color: var(--tx2); }
  .n :global(.odo) { position: relative; display: inline-flex; align-items: center; height: 1.32em; margin: -0.16em 0; overflow: hidden; vertical-align: baseline; line-height: 1;
    -webkit-mask-image: linear-gradient(transparent, #000 20%, #000 80%, transparent); mask-image: linear-gradient(transparent, #000 20%, #000 80%, transparent); }
  .n :global(.odo .col) { position: relative; display: block; height: 1em; flex: none; }
  .n :global(.odo .base) { display: block; width: 0; overflow: hidden; visibility: hidden; line-height: 1; }
  .n :global(.odo .dg) { position: absolute; left: 50%; top: 0; height: 1em; line-height: 1; }
  .n :global(.odo .probe) { position: absolute; left: 0; top: 0; visibility: hidden; line-height: 1; }
  .lab { display: flex; flex-direction: column; min-width: 0; padding-top: 2px; font-size: 13.5px; line-height: 1.25; color: var(--tx2); }
  .lab small { font-size: 12px; color: var(--tx3); }
  .chev { position: absolute; top: 12px; right: 8px; color: var(--tx3); }
  .cap { font: 500 11.5px var(--mono); letter-spacing: .06em; text-transform: uppercase; color: var(--tx3); }
  /* I tick del mockup: alti 22, larghi uguali, 2 px fra l'uno e l'altro, angoli di 2. */
  .ticks { position: relative; display: flex; gap: 2px; height: 18px; }
  .ticks i { flex: 1 1 0; min-width: 0; border-radius: 2px; background: var(--c); transform-origin: 50% 100%;
    animation: cresce 420ms cubic-bezier(.23, 1, .32, 1) both; animation-delay: calc(var(--i) * 14ms); transition: opacity 160ms ease; }
  .ticks i.dim { opacity: .22; }
  .ticks i.live { animation: cresce 420ms cubic-bezier(.23, 1, .32, 1) both, brilla 2.4s ease-in-out 900ms infinite alternate; animation-delay: calc(var(--i) * 14ms), 900ms; }
  @keyframes cresce { from { transform: scaleY(0); opacity: 0; } to { transform: scaleY(1); opacity: 1; } }
  @keyframes brilla { from { filter: brightness(1); } to { filter: brightness(1.45); } }
  .now { position: absolute; top: -3px; bottom: -3px; width: 2px; margin-left: -1px; border-radius: 1px; background: var(--tx); }
  .leg { display: flex; flex-wrap: wrap; gap: 4px 12px; font-size: 12.5px; }
  .li { display: inline-flex; align-items: center; gap: 5px; white-space: nowrap; }
  .li i { width: 8px; height: 8px; border-radius: 2px; }
  .ln { color: var(--tx2); }
  .lv { font-family: var(--mono); font-size: 11.5px; color: var(--tx3); }
  @media (prefers-reduced-motion: reduce) { .ticks i, .ticks i.live { animation: none; } .ticks i { transition: none; } }
</style>
