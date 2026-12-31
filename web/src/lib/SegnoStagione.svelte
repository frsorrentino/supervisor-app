<script lang="ts">
  import type { Stagione } from './stagioni'
  // Il segno di una stagione (app-stagioni-bozza-31-12): fiocco, fiore, onda, foglia; `data` è il calendario di «Segue la data», la barra dice spenta.
  let { s, size = 20, spenta = false }: { s: Stagione | 'data'; size?: number; spenta?: boolean } = $props()
</script>

<svg viewBox="0 0 24 24" width={size} height={size} fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
  {#if s === 'inverno'}<path d="M12 2.5v19M3.8 7.25l16.4 9.5M20.2 7.25 3.8 16.75M9.6 4.3 12 6.6l2.4-2.3M9.6 19.7 12 17.4l2.4 2.3M4 10.6l3.2-.9-.8-3.2M20 13.4l-3.2.9.8 3.2M20 10.6l-3.2-.9.8-3.2M4 13.4l3.2.9-.8 3.2" />
  {:else if s === 'primavera'}<path d="M6.5 3.2 9.4 5.6 12 2.6l2.6 3 2.9-2.4v5.1a5.5 5.5 0 0 1-11 0zM12 13.8v7.7M12 20.2c0-3.6 2.4-5.4 6.4-5.4 0 3.6-2.4 5.4-6.4 5.4zM12 21.4c0-2.8-1.9-4.2-5-4.2 0 2.8 1.9 4.2 5 4.2z" />
  {:else if s === 'estate'}<path d="M2.5 15.5c2 0 2-1.5 4-1.5 5 0 3.5-8 9.5-8 3 0 4.7 2 4.7 4-1.2-1-3-1.3-4.2-.3-1.8 1.5-.6 5.8 5 5.8M2.5 20c1.6 0 1.6-1.2 3.2-1.2S7.3 20 8.9 20s1.6-1.2 3.2-1.2 1.6 1.2 3.2 1.2 1.6-1.2 3.2-1.2 1.5 1.2 3 1.2" />
  {:else if s === 'autunno'}<path d="M20 3.5c.9 8.5-2.3 14-8.2 14-4 0-6.3-2.7-6.3-6C5.5 6.2 11.5 4.3 20 3.5zM3.5 21c1.8-5.2 5.2-8.8 10-11M8.3 13.9l-.6-3.7M10.8 11.5l3.7.7" />
  {:else}<rect x="3.5" y="5" width="17" height="15.5" rx="3" /><path d="M3.5 10h17M8 2.8v4M16 2.8v4" />{/if}
  {#if spenta}<path d="M4 3.5 20 20.5" stroke="var(--fondo-segno, var(--bg))" stroke-width="5" /><path d="M4 3.5 20 20.5" />{/if}
</svg>
