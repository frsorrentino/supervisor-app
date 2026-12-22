<script lang="ts">
  import type { PinnedItem } from './inVista'
  import type { Done } from './queue'
  import { expiry } from './durations'
  import { age } from './summary'
  import { t } from './t'
  import ContoRovescia from './ContoRovescia.svelte'
  // La richiesta aperta di questa sessione, fissa sopra il campo (app-richiesta-in-vista-22-12): il testo intero di cosa fare e il suo tasto.
  // Una sola alla volta; le altre restano in «Per te», e la riga sotto le conta. Fatta o chiusa, la fascia se ne va.
  let { items, now, onDone, onOpen, onMore, onQuestion }: { items: PinnedItem[]; now: number; onDone: (d: Done) => void; onOpen: (wid: string) => void; onMore: () => void; onQuestion: () => void } = $props()
  const first = $derived(items[0])
  const head = $derived(first?.kind === 'question' ? t.pinQuestion : first?.kind === 'choice' ? t.pinChoice : first?.kind === 'ok' ? t.pinOk : t.pinNeeds)
  const expires = (x: number) => { const e = expiry(x, now); return e.day === 'today' ? t.expiresAt(e.hm) : e.day === 'tomorrow' ? t.expiresTomorrow(e.hm) : t.expiresOn(e.date ?? '', e.hm) }
</script>

{#if first}
  <div class="iv" role="alert" data-testid="richiesta-in-vista">
    <svg class="hand" viewBox="0 0 24 24" width="22" height="22" aria-hidden="true"><path d="M18 11V6a2 2 0 0 0-4 0v5M14 10V4a2 2 0 0 0-4 0v2M10 10.5V6a2 2 0 0 0-4 0v8" /><path d="M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.86-5.99-2.34l-3.6-3.6a2 2 0 0 1 2.83-2.82L7 15" /></svg>
    <div class="body">
      <p class="head"><b>{head}</b><span>{[first.since ? age(first.since, now) : null, first.expiresAt && first.kind !== 'question' ? expires(first.expiresAt) : null].filter(Boolean).join(' · ')}</span>{#if first.expiresAt && first.kind === 'question'}<ContoRovescia at={first.expiresAt} />{/if}</p>
      <p class="txt">{first.text}</p>
      {#if items.length > 1}<button class="more" data-testid="richiesta-altre" onclick={onMore}>{t.pinMore(items.length - 1)}</button>{/if}
    </div>
    {#if first.kind === 'question'}<button class="go" data-testid="richiesta-domanda" onclick={onQuestion}>{t.pinAnswer}</button>
    {:else if first.done}{@const d = first.done}<button class="go" data-testid="richiesta-fatto" onclick={() => onDone(d)}>{t.tapDone}</button>
    {:else if first.wid}{@const w = first.wid}<button class="go" data-testid="richiesta-apri" onclick={() => onOpen(w)}>{t.pinOpen}</button>{/if}
  </div>
{/if}

<style>
  .iv { flex: none; display: flex; align-items: flex-start; gap: 10px; margin: 6px 12px 0; padding: 10px 10px 10px 12px; border-radius: 16px; color: var(--tx);
    background: color-mix(in srgb, var(--wait) 14%, var(--s2)); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 60%, transparent); animation: in .22s cubic-bezier(.23, 1, .32, 1); }
  .hand { flex: none; margin-top: 1px; fill: none; stroke: var(--wait); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .body { flex: 1; min-width: 0; }
  p { margin: 0; }
  .head { display: flex; flex-wrap: wrap; align-items: baseline; column-gap: 8px; font-size: 13px; line-height: 18px; color: var(--tx2); font-variant-numeric: tabular-nums; }
  .head b { font: 600 14px/20px var(--display); color: var(--tx); }
  .txt { font-size: 15.5px; line-height: 22px; font-weight: 500; overflow-wrap: anywhere; }
  .more { padding: 4px 0 0; font-size: 13px; line-height: 18px; color: var(--tx2); text-decoration: underline; text-underline-offset: 3px; }
  .more:hover { color: var(--tx); }
  /* Il tasto pieno è il velo ambra col bordo (Tasti B, app-sessioni-compatte-06-11), mai il bianco. */
  .go { flex: none; align-self: center; min-height: 40px; padding: 0 16px; border-radius: 999px; background: color-mix(in srgb, var(--wait) 14%, var(--s2)); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 60%, transparent); color: var(--wait); font: 600 14px var(--display); }
  .go:active { transform: scale(.97); }
  @keyframes in { from { opacity: 0; translate: 0 8px; } }
  @media (prefers-reduced-motion: reduce) { .iv { animation: none; } }
</style>
