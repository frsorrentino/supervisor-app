<script lang="ts">
  import { pageUrl } from './monitors'
  import type { Suggestion } from './contract'
  import { t } from './t'
  import { accept, options } from './suggestions'
  import ItemList from './ItemList.svelte'
  import { split, suggestion } from './itemRows'
  import { later } from './undo.svelte'
  import LongText from './LongText.svelte'

  // «Suggerimenti della master» (Franz 24/10 19:46, scheda A del mockup docs/mockup/2026-10-24-suggerimenti-home; contratto
  // 1.84): la stessa struttura delle altre schede, al massimo tre voci, ognuna col suo simbolo, «Accetta» tonale, «Parliamone»,
  // «Non ora» e «Mai». Accetta manda il prompt alla master: niente parte senza un tocco. Contratto 1.88: una scelta
  // (`choice`) ha un tasto tonale per opzione al posto di Accetta, come in «Per te».
  // app-avvisi-posizione-02-12 (proposte A e B): in Bacheca i suggerimenti si aprono da soli coi primi tre; `all` è la coda intera, che
  // «Altri N» mostra tutta.
  let { shown, all = null, onAnswer }: { shown: Suggestion[]; all?: Suggestion[] | null; onAnswer: (s: Suggestion, action: 'accept' | 'later' | 'never' | 'discuss' | 'choose', choice?: string) => void } = $props()
  let every = $state(false)
  // «Altre risposte» (app-home-riordino-29-10): Parliamone, Non ora e Mai dietro un tocco; prima erano dodici tasti in tre voci.
  let more = $state(new Set<string>())
  // Voce 12: la voce esce nel verso della scelta, la successiva sale con la molla. Se la voce resta, torna.
  let leaving = $state<Record<string, string>>({})
  // Una voce risposta esce subito dalle righe; se il relay la tiene, dopo 3 secondi torna.
  // Voce 4 di app-animazioni-seconde-26-11: Non ora e Mai partono dopo 5 s, con «Annulla» che rimette la voce.
  function answer(s: Suggestion, action: 'accept' | 'later' | 'never' | 'discuss' | 'choose', option?: string) {
    leaving = { ...leaving, [s.id]: action }
    const back = () => { const { [s.id]: _, ...rest } = leaving; leaving = rest }
    const go = () => { ;(onAnswer as (a: Suggestion, b: string, c?: string) => void)(s, action, option); setTimeout(back, 3000) }
    if (action === 'later' || action === 'never') later((action === 'later' ? t.undoLater : t.undoNever)(split(s.text)[0]), go, back)
    else go()
  }
  const queue = $derived(all ?? shown)
  const rows = $derived((every ? queue : shown).filter(s => !leaving[s.id]))
  const othersN = $derived(every ? 0 : Math.max(0, queue.length - shown.length))
</script>

<!-- Nello stile «Studio e Diretta» (30/10): fuori da «Ti aspettano», una lista a filo col binario; il tipo è l'icona grigia
     a sinistra e la parola sopra il testo; a destra «Altre risposte» (da cui si rifiuta) e «Accetta» tonale. -->
<!-- Le voci come righe (app-richiede-te-righe-02-11): pallino ambra, la prima frase, a destra il tipo, sotto il resto; il tocco
     apre il testo intero coi tasti: «Altre risposte» (da cui si rifiuta) e «Accetta» tonale. -->
<ItemList rows={rows.map(suggestion)} testid="suggerimento">{#snippet card(r)}{@const s = rows.find(x => x.id === r.key)}{#if s}
  <!-- app-play-lettura-ovunque-27-11: il resto del testo, nella voce aperta, col ▶ accanto se va oltre una riga. -->
  <div class="txt">
    {#if split(s.text)[1]}<div class="body"><LongText text={split(s.text)[1]} /></div>{/if}
    <span class="btns">
      <!-- Contratto 1.132: la voce di un monitoraggio porta il link della sua scheda, che la web apre dentro l'app (app-monitoraggi-09-11). -->
      {#if s.link}<a class="text" href={s.link} data-testid="suggerimento-grafico">{t.sugOpenChart}</a>{/if}
      <!-- Contratto 1.138: la pagina della soglia scattata, nel browser. -->
      {#if pageUrl(s.url)}<a class="text" href={pageUrl(s.url)} target="_blank" rel="noopener" data-testid="suggerimento-pagina">{t.monitorOpenPage}</a>{/if}
      {#if more.has(s.id)}
        <button class="text" onclick={() => answer(s, 'discuss')}>{t.sugDiscuss}</button>
        <button class="text" onclick={() => answer(s, 'later')}>{t.sugLater}</button>
        <button class="text" onclick={() => answer(s, 'never')}>{t.sugNever}</button>
      {:else}<button class="text" aria-expanded="false" onclick={() => (more = new Set([...more, s.id]))}>{t.sugMore}</button>{/if}
      {#each options(s) as o (o)}<button class="tonal" onclick={() => answer(s, 'choose', o)}>{o}</button>{:else}{#if accept(s, null)}<button class="tonal" onclick={() => answer(s, 'accept')}>{t.sugAccept}</button>{/if}{/each}
    </span>
  </div>{/if}{/snippet}</ItemList>
{#if othersN}<button class="others" type="button" data-testid="suggerimenti-altri" onclick={() => (every = true)}>{t.sugOthers(othersN)}</button>{/if}

<style>
  .txt { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; overflow-wrap: anywhere; }
  .body { font-size: 15px; line-height: 1.4; color: var(--tx); }
  .btns { display: flex; flex-wrap: wrap; justify-content: flex-end; align-items: center; gap: 6px; margin-top: 8px; }
  .btns button, .btns a { font: 600 15px var(--display); letter-spacing: .02em; white-space: nowrap; }
  .btns a.text { display: inline-flex; align-items: center; text-decoration: none; color: var(--tx); }
  .tonal { min-height: 40px; padding: 0 16px; border-radius: 20px; background: var(--s3); color: var(--tx); }
  .tonal:hover { background: color-mix(in srgb, var(--tx) 8%, var(--s3)); }
  .text { min-height: 40px; padding: 0 10px; border-radius: 20px; color: var(--tx2); }
  .text:hover { background: var(--s2); }
  /* «Altri N» sotto le prime tre, come nel mockup della scelta (avvisi.html, `.more`). */
  .others { display: block; min-height: 44px; margin-top: 2px; padding: 0 14px; border: 0; border-radius: 22px; background: none; text-align: left; font: 500 14.5px/19px var(--sans); color: var(--tx2); cursor: pointer; }
  .others:active { background: var(--s2); }
  @media (hover: hover) and (pointer: fine) { .others:hover { background: var(--s2); } }
</style>
