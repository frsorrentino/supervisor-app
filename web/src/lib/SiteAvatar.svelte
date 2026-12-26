<script lang="ts">
  import { passi } from './passo'
  // app-favicon-siti-18-11, scelta B di Franz (18/11 17:11): la favicon su un riquadro chiaro arrotondato, così si legge anche scura
  // di notte, con intorno l'anello del colore dello stato. SiteAvatar.kt sul telefono.
  // Al lavoro (app-indicatore-scelto-24-11, Franz 24/11 20:28, proposta A «traccia sul bordo»): il riquadro sta fermo e un tratto
  // lungo un quarto del contorno lo percorre in 1,6 s sopra l'anello tenue; con «riduci movimento» l'anello è pieno e fermo.
  // app-web-animazioni-cpu-26-12: il giro è una striscia di 32 disegni già pronti, uno sotto l'altro, che scorre a scatti dietro il riquadro;
  // animare il tratto (stroke-dashoffset) lo ridipingeva a ogni fotogramma.
  let { url, ring, busy = false, size = 28, label }: { url: string; ring: string; busy?: boolean; size?: number; label?: string } = $props()
  const w = $derived(size * 0.075)
  const PASSI = passi(1600)
</script>

<span class="av" class:busy style="--s:{size}px; --ring:{ring}" role={label ? 'img' : undefined} aria-label={label}>
  <span class="tile"><img src={url} alt="" /></span>
  {#if busy}
    <span class="trk" aria-hidden="true"><svg viewBox="0 0 {size} {size * PASSI}" style:height="{PASSI * 100}%">
      {#each { length: PASSI } as _, i (i)}<rect class="run" pathLength="100" x={w / 2} y={i * size + w / 2} width={size - w} height={size - w} rx={size * 0.3 - w / 2} stroke-width={w} stroke-dashoffset={100 - (100 * i) / PASSI} />{/each}
    </svg></span>
  {/if}
</span>

<style>
  .av { position: relative; flex: none; display: inline-grid; place-items: center; width: var(--s); height: var(--s); border-radius: calc(var(--s) * .3);
    box-shadow: inset 0 0 0 calc(var(--s) * .075) var(--ring); }
  .tile { width: calc(var(--s) * .72); height: calc(var(--s) * .72); border-radius: calc(var(--s) * .2); background: #F5F5F2; display: grid; place-items: center; }
  :global(.theme-day) .tile { background: #fff; box-shadow: 0 0 0 1px rgba(0, 0, 0, .12); }
  img { width: 80%; height: 80%; display: block; }
  .busy { box-shadow: inset 0 0 0 calc(var(--s) * .075) color-mix(in srgb, var(--ring) 28%, transparent); }
  .trk { position: absolute; inset: 0; overflow: hidden; pointer-events: none; }
  .trk svg { display: block; width: 100%; animation: corre 1.6s steps(32) infinite; }
  .run { fill: none; stroke: var(--ring); stroke-linecap: round; stroke-dasharray: 24 76; }
  @keyframes corre { to { transform: translateY(-100%); } }
  @media (prefers-reduced-motion: reduce) { .trk svg { animation: none; } .run { stroke-dasharray: none; } }
</style>
