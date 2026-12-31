<script lang="ts">
  import { getContext } from 'svelte'
  import type { WaitItem } from './contract'
  import AttesaImmagine from './AttesaImmagine.svelte'
  import { imageRatios } from './mediaCache.svelte'
  import { chiaveIn, thumbStrip, waitFileKey, type WaitCardsHost } from './scelta'
  import { t } from './t'
  // Le immagini di una richiesta sotto la sua riga in «Per te» (app-per-te-solo-scelte-26-12, Franz 26/12 10:35): la stessa fila della sua
  // scheda chiusa in chat (SceltaCards), fino a quattro, con la lettera e il nome dell'opzione e «+N» per quelle oltre. Il tocco apre la
  // scheda, dove si ingrandiscono. Senza immagini, o senza chi le dà (i provini), niente.
  let { wait }: { wait: WaitItem } = $props()
  const host = getContext<WaitCardsHost | undefined>('wait-cards')
  const strip = $derived(thumbStrip(wait))
  const ratio = (r: number | undefined) => Math.min(16 / 9, Math.max(1.1, r && Number.isFinite(r) ? r : 1.1))
</script>

{#if host && strip.thumbs.length}
  <span class="th" style:--n={Math.max(2, strip.thumbs.length + (strip.more ? 1 : 0))} data-testid="voce-immagini">
    {#each strip.thumbs as x, i (chiaveIn(i, x.file))}<span class="tf" style:--ar={ratio(imageRatios[waitFileKey(x.file)])}><AttesaImmagine small strip file={x.file} letter={x.letter} name={x.name} label={[x.letter, x.name || x.file.name].filter(Boolean).join(', ')} onAsk={host.file} /></span>{/each}
    {#if strip.more}<span class="tm" role="img" aria-label={t.sceltaMoreImages(strip.more)}>+{strip.more}</span>{/if}
  </span>
{/if}

<style>
  .th { grid-column: 2 / -1; display: grid; grid-template-columns: repeat(var(--n, 2), minmax(0, 1fr)); gap: 6px; margin-top: 8px; align-items: start; }
  .tf { display: block; min-width: 0; }
  .tm { display: grid; place-items: center; aspect-ratio: 1.1; border-radius: 8px; background: color-mix(in srgb, var(--tx) 6%, var(--s1)); font: 600 22px/1 var(--display); color: var(--tx2); }
</style>
