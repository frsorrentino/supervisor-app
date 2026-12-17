<script lang="ts">
  import SectionArrow from './SectionArrow.svelte'
  // Una voce che si apre e si chiude dentro una colonna della plancia, con la forma delle voci della home (Per te, Monitoraggi,
  // Riprendi): icona, titolo, numero, riassunto a destra, freccia. Nasce per Lavori sotto Bacheca nelle due colonne larghe (Franz 17/12).
  let { icon, title, count = null, right = null, open, onToggle, testid = null }: {
    icon: string; title: string; count?: string | null; right?: string | null; open: boolean; onToggle: () => void; testid?: string | null
  } = $props()
</script>

<button class="fh" aria-expanded={open} data-testid={testid} onclick={onToggle}>
  <span class="ic"><span class="ms" aria-hidden="true">{icon}</span></span><span class="st">{title}</span>{#if count}<small>{count}</small>{/if}
  <span class="sp"></span>{#if right}<span class="rt">{right}</span>{/if}<SectionArrow up={open} />
</button>

<style>
  .fh { display: flex; align-items: center; width: 100%; min-height: 44px; margin: 18px 0 2px; padding: 0 13px 0 0; font: 700 18px/1.2 var(--display); letter-spacing: .005em; color: var(--tx); text-align: left; }
  .ic { width: 52px; flex: none; display: flex; justify-content: center; margin-right: 8px; }
  .ic .ms { color: var(--tx2); }
  .st { white-space: nowrap; }
  small { font: 600 15px var(--display); letter-spacing: 0; color: var(--tx2); margin-left: 8px; }
  .sp { flex: 1; min-width: 8px; }
  .rt { flex: 0 1 auto; font: 400 14px var(--sans); color: var(--tx2); text-align: right; min-width: 0; margin-right: 6px; }
</style>
