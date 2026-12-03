<script lang="ts">
  import type { Suggestion } from './contract'
  import { since } from './durations'
  import { split } from './itemRows'
  import SectionArrow from './SectionArrow.svelte'
  import { bandOpen, bandSeen, options, remedy, who } from './suggestions'
  import { t } from './t'
  import { later } from './undo.svelte'
  // La fascia «Avvisi e suggerimenti» in cima alla home (app-avvisi-posizione-02-12, proposta B, la consigliata, 03/12; la scheda di scelta
  // resta aperta e con A l'avviso passa nella chat della sua sessione): le note «Heads up» di Claude Code (contratto 1.172) e i suggerimenti
  // della master, le stesse tre voci della scheda in Bacheca. La voce aperta è intera, con chi la riguarda e da quanto, il testo, per una
  // nota il rimedio che Accetta le manda, e i tasti Accetta (il velo ambra dei Tasti B), Parliamone e Scarta; le altre sono righe, e un
  // tocco su una riga la apre lì. Una `choice` ha le sue opzioni al posto di Accetta. Come AvvisiBand.kt.
  // Dal 03/12 (Franz, ritocchi della B) è la prima sottosezione di Sessioni, sotto la sua riga e sopra «Ti aspettano», e la sola casa dei
  // suggerimenti: in Bacheca non ci sono più, quindi qui «Altri N» mostra la coda intera (`all`). La riga del titolo la chiude e la apre con
  // la freccia della riga Sessioni (SectionArrow); chiusa resta la riga col numero. Lo stato resta sul dispositivo; un avviso Heads up nuovo
  // la riapre da sola, un suggerimento nuovo cambia solo il numero (bandSeen).
  let { shown, all = null, total, now, onAnswer }: {
    shown: Suggestion[]; all?: Suggestion[] | null; total: number; now: number
    onAnswer: (s: Suggestion, action: 'accept' | 'never' | 'discuss' | 'choose', choice?: string) => void
  } = $props()
  const OPEN = 'home-avvisi-aperti', SEEN = 'home-avvisi-visti'
  let isOpen = $state((() => { try { return localStorage.getItem(OPEN) !== '0' } catch { return true } })())
  function toggle() { isOpen = !isOpen; try { localStorage.setItem(OPEN, isOpen ? '1' : '0') } catch { /* senza memoria vale per questa pagina */ } }
  const queue = $derived(all ?? shown)
  $effect(() => {
    if (!queue.length) return
    let seen: string[] = []
    try { seen = JSON.parse(localStorage.getItem(SEEN) ?? '[]') as string[] } catch { /* niente ricordo: tutte nuove */ }
    const r = bandSeen(queue, seen)
    if (r.reopen) isOpen = true
    try { if (r.reopen) localStorage.setItem(OPEN, '1'); localStorage.setItem(SEEN, JSON.stringify(r.seen)) } catch { /* idem */ }
  })
  let every = $state(false)
  let tapped = $state<string | null>(null)
  // Una voce risposta esce subito; se il relay la tiene, dopo 3 secondi torna. Scarta parte dopo 5 s, con «Annulla» che la rimette.
  let leaving = $state<Record<string, string>>({})
  const rows = $derived((every ? queue : shown).filter(s => !leaving[s.id]))
  const othersN = $derived(every ? 0 : Math.max(0, total - shown.length))
  const open = $derived(bandOpen({ shown: rows }, tapped))
  function answer(s: Suggestion, action: 'accept' | 'never' | 'discuss' | 'choose', option?: string) {
    leaving = { ...leaving, [s.id]: action }
    const back = () => { const { [s.id]: _, ...rest } = leaving; leaving = rest }
    const go = () => { onAnswer(s, action, option); setTimeout(back, 3000) }
    if (action === 'never') later(t.undoDiscard(split(s.text)[0] ?? s.text), go, back)
    else go()
  }
  // Chi riguarda: la sessione della nota; per un suggerimento della master il suo tipo.
  const whoOf = (s: Suggestion) => who(s) ?? t.sugKind[s.kind] ?? t.sugKindOther
</script>

{#snippet bulb()}<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 14c.2-1 .7-1.7 1.5-2.5 1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5.7.7 1.3 1.5 1.5 2.5" /><path d="M9 18h6" /><path d="M10 22h4" /></svg>{/snippet}

{#if rows.length}
  <section class="band" data-testid="avvisi-fascia" aria-label={t.noticesTitle}>
    <button class="bt" type="button" aria-expanded={isOpen} data-testid="avvisi-riga" onclick={toggle}>{@render bulb()}<span>{t.noticesTitle}</span><small>{total}</small><SectionArrow up={isOpen} /></button>
    {#if isOpen}
    {#each rows as s, i (s.id)}
      {#if s.id === open}
        {@const fix = remedy(s)}
        <div class="open" class:sep={i > 0} data-testid="avviso-{s.id}">
          <div class="who">{whoOf(s)} · {since(s.at, now)}</div>
          <p class="text">{s.text}</p>
          {#if fix}<p class="fix"><b>{t.sugRemedy}</b> {fix}</p>{/if}
          <div class="keys">
            {#each options(s) as o (o)}<button class="ck" onclick={() => answer(s, 'choose', o)}>{o}</button>{:else}<button class="ck main" data-testid="avviso-accetta" onclick={() => answer(s, 'accept')}>{t.sugAccept}</button>{/each}
            <button class="ck" data-testid="avviso-parliamone" onclick={() => answer(s, 'discuss')}>{t.sugDiscuss}</button>
            <button class="ck quiet" data-testid="avviso-scarta" onclick={() => answer(s, 'never')}>{t.sugDiscard}</button>
          </div>
        </div>
      {:else}
        <button class="row" class:sep={i > 0} type="button" aria-expanded="false" data-testid="avviso-{s.id}" onclick={() => (tapped = s.id)}>
          {@render bulb()}
          <span class="tx"><span class="line">{s.text}</span><small>{whoOf(s)} · {since(s.at, now)}</small></span>
          <svg class="chev" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6" /></svg>
        </button>
      {/if}
    {/each}
    {#if othersN}<button class="others sep" type="button" data-testid="avvisi-altri" onclick={() => (every = true)}>{t.sugOthers(othersN)}</button>{/if}
    {/if}
  </section>
{/if}

<style>
  /* Le misure del mockup approvato per la scelta (docs/mockup/2026-12-02-avvisi-posizione/avvisi.html, #B): la carta col filo ambra. */
  .band { border-radius: var(--angolo); background: var(--s1); border: 1px solid color-mix(in srgb, var(--wait) 40%, var(--line)); overflow: hidden; }
  .bt { display: flex; align-items: center; gap: 8px; width: 100%; padding: 11px 10px 4px 14px; border: 0; background: none; text-align: left; cursor: pointer; font: 600 16px/22px var(--display); color: var(--wait); }
  /* Chiusa, la riga col numero ha lo stesso respiro sopra e sotto. */
  .bt[aria-expanded="false"] { padding-bottom: 11px; }
  .bt small { margin-left: auto; font: 400 13px/18px var(--mono); color: var(--tx3); }
  .others { display: block; width: 100%; padding: 11px 14px; border: 0; background: none; text-align: left; cursor: pointer; font: 600 15px var(--display); color: var(--tx2); }
  .open { padding: 4px 14px 12px; }
  .who { font: 400 13px/18px var(--sans); color: var(--tx2); }
  .text { margin: 2px 0 0; font: 400 15.5px/22px var(--sans); color: var(--tx); overflow-wrap: anywhere; }
  .fix { margin: 6px 0 0; font: 400 14px/20px var(--sans); color: var(--tx2); overflow-wrap: anywhere; }
  .fix b { font-weight: 500; color: var(--tx); }
  .keys { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 10px; }
  .keys .ck { min-height: 44px; padding: 0 16px; }
  .ck.quiet { background: transparent; color: var(--tx2); padding: 0 10px; }
  /* Il filo divide le voci; la prima, sotto il titolo, non ne ha. */
  .band .sep { border-top: 1px solid var(--line); }
  .row { display: flex; align-items: flex-start; gap: 10px; width: 100%; padding: 11px 14px; border: 0; background: none; color: var(--tx); text-align: left; cursor: pointer; transition: background-color 140ms cubic-bezier(.23, 1, .32, 1); }
  .row:active { background: var(--s2); }
  @media (hover: hover) and (pointer: fine) { .row:hover { background: var(--s2); } }
  .row > svg { flex: none; margin-top: 2px; color: var(--tx2); }
  .row .chev { color: var(--tx3); }
  .tx { flex: 1; min-width: 0; }
  /* Due righe al massimo, tagliate senza «…» (regole di larghezza del 12/09): la voce intera si legge aprendola. */
  .line { display: block; font: 400 15px/21px var(--sans); max-height: 42px; overflow: hidden; overflow-wrap: anywhere; }
  .tx small { display: block; font: 400 13px/18px var(--sans); color: var(--tx2); }
</style>
