<script lang="ts">
  // La freccia che apre e chiude una voce: la riga Sessioni, le righe del tabellone e la sottosezione «Avvisi e suggerimenti»
  // (AvvisiBand, app-avvisi-posizione-02-12). `nav`: la voce apre una pagina, la freccia a destra. SectionArrow in KpiViews.kt.
  let { up = false, nav = false }: { up?: boolean; nav?: boolean } = $props()
</script>

<span class="ms tog" class:up={!nav && up} aria-hidden="true">{nav ? 'chevron_right' : 'expand_more'}</span>

<style>
  .tog { color: var(--tx3); transition: transform 200ms cubic-bezier(0.23, 1, 0.32, 1); }
  .tog.up { transform: rotate(180deg); }
  @media (prefers-reduced-motion: reduce) { .tog { transition: none; } }
</style>
