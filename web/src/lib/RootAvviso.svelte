<script lang="ts">
  import type { RootRequest } from './contract'
  import { minutiRestanti, type Dove } from './rootCard'
  import { t } from './t'
  // app-root-dispositivo-28-12 (Franz 28/12 15:03): dove un comando di root non si può approvare c'è questo avviso, non il foglio. Dice su
  // quale dispositivo si approva, con una riga per richiesta (sessione, minuti, motivo) che apre il comando in sola lettura; se nessun
  // dispositivo è abilitato porta alla registrazione. Si riduce al titolo, così non copre la chat. Gemello di RootNotice in RootSheet.kt.
  let { rr, dove, now, up = false, onApri, onRegistra }: {
    rr: RootRequest[]; dove: Dove; now: number; up?: boolean; onApri: (id: string) => void; onRegistra: () => void
  } = $props()
  let ridotto = $state(false)
  const titolo = $derived(dove.dove === 'altrove' ? t.root.elsewhere(rr.length, dove.nome) : t.root.nobody(rr.length))
</script>

<div class="av" class:up role="region" aria-label={t.root.title} data-testid="root-avviso">
  <button type="button" class="hd" aria-expanded={!ridotto} onclick={() => (ridotto = !ridotto)} data-testid="root-avviso-titolo">
    <svg class="sh" viewBox="0 0 24 24" aria-hidden="true"><path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z M12 8v4 M12 16h.01" /></svg>
    <span>{titolo}</span>
    <svg class="ch" class:giu={!ridotto} viewBox="0 0 24 24" aria-hidden="true"><path d="M6 15l6-6 6 6" /></svg>
  </button>
  {#if !ridotto}
    <div class="rows">
      {#each rr as r (r.id)}
        <button type="button" class="r" onclick={() => onApri(r.id)} data-testid="root-avviso-riga">
          <span class="s"><b>{r.sessione}</b><small>{t.root.left(minutiRestanti(r, now))}</small></span>
          {#if r.motivo}<span class="m">{r.motivo}</span>{/if}
        </button>
      {/each}
    </div>
    {#if dove.dove === 'registra'}<button type="button" class="reg" onclick={onRegistra} data-testid="root-registra">{t.root.register}</button>{/if}
  {/if}
</div>

<style>
  .av { position: fixed; bottom: calc(16px + env(safe-area-inset-bottom)); left: 50%; transform: translateX(-50%); z-index: 71; box-sizing: border-box;
    width: max-content; max-width: min(440px, calc(100% - 24px)); max-height: 60dvh; overflow: auto; overscroll-behavior: contain; border-radius: 20px;
    border: 1px solid color-mix(in srgb, var(--wait) 50%, transparent); background: color-mix(in srgb, var(--wait) 14%, var(--s1)); color: var(--tx); box-shadow: 0 6px 20px rgb(0 0 0 / .35); }
  .av.up { bottom: calc(68px + env(safe-area-inset-bottom)); }
  button { font: inherit; color: inherit; background: none; border: 0; cursor: pointer; text-align: left; }
  button:focus-visible { outline: 2px solid var(--tx); outline-offset: -3px; border-radius: 16px; }
  svg { width: 20px; height: 20px; flex: none; fill: none; stroke: var(--wait); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .hd { display: flex; align-items: center; gap: 10px; width: 100%; min-height: 48px; padding: 8px 12px 8px 14px; font: 600 15px/1.3 var(--sans); }
  .hd span { flex: 1; }
  .ch { stroke: var(--tx2); transition: transform .2s cubic-bezier(.23, 1, .32, 1); }
  .ch.giu { transform: rotate(180deg); }
  @media (prefers-reduced-motion: reduce) { .ch { transition: none; } }
  .r { display: block; width: 100%; min-height: 48px; padding: 9px 14px 11px 44px; border-top: 1px solid color-mix(in srgb, var(--wait) 22%, transparent); }
  .s { display: flex; align-items: baseline; gap: 12px; }
  .s b { flex: 1; font: 600 15px/1.3 var(--display); overflow-wrap: anywhere; }
  .s small { flex: none; font: 500 14px var(--display); color: var(--wait); font-variant-numeric: tabular-nums; }
  .m { display: block; margin-top: 2px; font: 400 14px/1.35 var(--sans); color: var(--tx2); }
  .reg { display: block; margin: 2px 14px 12px 44px; min-height: 44px; padding: 0 18px; border-radius: 999px; background: var(--wait); color: var(--bg); font: 600 15px var(--display); }
</style>
