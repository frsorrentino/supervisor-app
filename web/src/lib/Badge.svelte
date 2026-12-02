<script lang="ts">
  import type { Session } from './contract'
  import { asks, badge, breathes, PATHS } from './badge'
  import { favicons, ringOfState } from './favicons.svelte'
  import SiteAvatar from './SiteAvatar.svelte'
  // Il badge come sul telefono e sull'orologio (SessionBadge.kt): glifo in un riquadro di 0,6 del diametro, tratto 3 su 24.
  // Il respiro è CSS sull'opacità: la GPU lo fa senza ridisegnare la pagina.
  let { s, size = 22 }: { s: Session; size?: number } = $props()
  // app-header-altre-sessioni-02-12 (proposta E): chi ti aspetta, anche ferma, ha il fumetto coi puntini.
  const b = $derived(badge(s.account, s.color, s.state, s.icon, s.account_kind, asks(s)))
  // app-favicon-siti-18-11 (scelta B): un progetto che è un sito mostra la sua favicon con l'anello dello stato.
  const fav = $derived(s.favicon ? favicons.get(s.favicon) ?? null : null)
</script>

{#if fav}<SiteAvatar url={fav} ring={ringOfState(s.state)} busy={s.state === 'busy'} {size} label={s.name} />{:else}
<svg width={size} height={size} viewBox="0 0 24 24" class:breathe={breathes(s.state)} role="img" aria-label={s.state}>
  {#if b.square}<rect width="24" height="24" rx="5.5" fill={b.fill} />{:else}<circle cx="12" cy="12" r="12" fill={b.fill} />{/if}
  <g transform="translate(4.8 4.8) scale(0.6)" fill="none" stroke={b.ink} stroke-width="3" stroke-linecap="round" stroke-linejoin="round">
    {#each PATHS[b.glyph] as d}<path {d} />{/each}
  </g>
</svg>
{/if}

<style>
  svg { flex: none; display: block; }
  .breathe { animation: breathe 1.5s ease-in-out infinite alternate; }
  @keyframes breathe { to { opacity: .55; } }
  @media (prefers-reduced-motion: reduce) { .breathe { animation: none; } }
</style>
