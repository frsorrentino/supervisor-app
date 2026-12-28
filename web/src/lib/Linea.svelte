<script lang="ts">
  import { lungo, posti } from './insieme'
  import './segni.css'
  // La linea di una sessione con «adesso» in mezzo (app-lavori-insieme-28-12): a sinistra i fatti di oggi, a destra quello che resta. Gli stessi
  // segni di Fermate.svelte. `axis` = a che distanza dal bordo sta «adesso». Decorativa: chi ascolta sente i conteggi. Gemella di LineaInsieme in LavoriInsiemeUi.kt.
  let { before, after, axis, gap }: { before: string; after: string; axis: number; gap: number } = $props()
  const side = $derived(Math.max(6, gap))
  const from = $derived(Math.round(axis - side - lungo(before, gap)))
  const start = $derived(Math.round(axis + side))
  const l = $derived([...posti(before, gap).map((x, i) => ({ k: before[i], x: from + x })), ...posti(after, gap).map((x, i) => ({ k: after[i], x: start + x }))])
  const end = $derived(l[l.length - 1]?.x ?? 0)
  // Verde fin dove il lavoro è arrivato davvero: un lavoro fermo o in coda non lo allunga.
  const live = $derived(l.reduce((m, s) => ('fxmcv'.includes(s.k) ? s.x : m), l[0]?.x ?? 0))
</script>

<span class="linea" style:width="{end + 8}px" aria-hidden="true">
  {#if l.length > 1}<span class="lr" style:left="{live}px" style:width="{end - live}px"></span><span class="lg" style:left="{l[0].x}px" style:width="{live - l[0].x}px"></span>{/if}
  {#each l as s, i (i)}{#if s.k !== '-'}<i class="segno {s.k}" style:left="{s.x}px"></i>{/if}{/each}
</span>

<style>
  .linea { position: relative; display: block; flex: none; height: 16px; }
  .lg, .lr { position: absolute; top: 50%; height: 2.5px; margin-top: -1.25px; border-radius: 2px; background: var(--good); }
  .lr { height: 2px; margin-top: -1px; background: color-mix(in srgb, var(--tx3) 40%, var(--bg)); }
</style>
