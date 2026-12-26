<script lang="ts">
  import type { WaitItem } from './contract'
  import type { Group, Scelta } from './perTe'
  import { MENU_ICON } from './sessionMenu'
  import { DONE_MS } from './tieniPremuto'
  import HoldButton from './HoldButton.svelte'
  import VoceMiniature from './VoceMiniature.svelte'
  import { t } from './t'
  // Una voce del formato unico (app-formato-unico-12-11, variante A, tavola 2 del mockup): l'icona del tipo, il titolo, una riga di
  // contesto con da quanto aspetta, e a destra il tasto principale; il tocco sulla voce apre la sua scheda. Titolo e contesto stanno
  // ognuno su una riga, tagliati senza «…»: il testo intero è nella scheda. `hot`: la voce che aspetta una risposta, in ambra.
  // `tone`: l'esito di una prova già chiusa, al posto del tasto. `advice` (app-riall-2-viste-16-11): il consiglio di chi chiede, in
  // ambra in testa alla riga di contesto; `rec`: il tasto è la scelta consigliata, in ambra.
  // `silence` (app-silenzio-assenso-23-11): «si chiude da sola gio 26/11», in blu in testa alla riga (quella tagliata la tiene) e al posto di da quanto aspetta.
  // `tap` (app-tieni-premuto-28-11, correzione della master del 28/11): il tasto è un ok o un Va a un tocco, col finale del cerchio verde.
  // app-per-te-solo-scelte-26-12 (Franz 26/12 10:35): `wait`, la richiesta le cui immagini stanno sotto la riga, come nella sua scheda chiusa in
  // chat; `picks`, un tasto per ogni opzione di una scelta (`onPick`), al posto del tasto principale.
  let { group, title, sub, wait = null, picks = [], onPick = () => {}, ago = null, silence = null, advice = null, main = null, rec = false, tap = false, tone = null, card = false, testid = undefined, onOpen, onMain = () => {} }: {
    group: Group; title: string; sub: string; wait?: WaitItem | null; picks?: Scelta[]; onPick?: (p: Scelta) => void; ago?: string | null; silence?: string | null; advice?: string | null; main?: string | null; rec?: boolean; tap?: boolean; tone?: 'good' | 'red' | null
    /** Da sola in una chat, fuori da un blocco: col suo bordo. */
    card?: boolean; testid?: string; onOpen: () => void; onMain?: () => void
  } = $props()
  const hot = $derived(group === 'aspetta')
  // Scelta un'opzione, le altre aspettano che la riga esca (o che il cerchio verde torni pillola, se il PC rifiuta).
  let sent = $state<number | null>(null)
  function pick(p: Scelta) {
    if (p.direct) { sent = p.index; setTimeout(() => (sent = null), DONE_MS) }
    onPick(p)
  }
  const key = (e: KeyboardEvent) => { if (e.target === e.currentTarget && (e.key === 'Enter' || e.key === ' ')) { e.preventDefault(); onOpen() } }
</script>

<div class="voce" class:hot class:card role="button" tabindex="0" data-testid={testid} onclick={onOpen} onkeydown={key}>
  <span class="ic">
    <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      {#if group === 'aspetta'}<path d="M18 11V6a2 2 0 0 0-4 0M14 10V4a2 2 0 0 0-4 0v2M10 10.5V6a2 2 0 0 0-4 0v8" /><path d="M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.86-5.99-2.34l-3.6-3.6a2 2 0 0 1 2.83-2.82L7 15" />
      {:else if group === 'decidi'}<path d="m14 13-8.4 8.4a2 2 0 0 1-2.8-2.8L11.2 10.2M16 16l6-6M8 8l6-6M9 7l8 8M21 11l-8-8" />
      {:else}<path d={MENU_ICON.prove} />{/if}
    </svg>
  </span>
  <span class="tx"><span class="ti">{title}</span><span class="cx" class:good={tone === 'good'} class:red={tone === 'red'}>{#if silence}<span class="sil">{silence}</span>{advice || sub ? ' · ' : ''}{/if}{#if advice}<span class="adv">{advice}</span>{sub ? ' · ' : ''}{/if}{sub}{#if ago && !silence}{sub ? ' · ' : ''}<span class="ago">{ago}</span>{/if}</span></span>
  {#if main && tap}
    <HoldButton mode="tap" size="mini" tone={hot || rec ? 'amber' : 'grey'} label={main} said={t.holdSaidOk} stop testid={testid ? `${testid}-tasto` : 'voce-tasto'} onDone={onMain} />
  {:else if main}
    <button class="mini" class:rec onclick={(e) => { e.stopPropagation(); onMain() }}>{main}</button>
  {:else}
    <svg class="chev" viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M9 6l6 6-6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
  {/if}
  {#if wait}<VoceMiniature {wait} />{/if}
  {#if picks.length}
    <span class="picks" data-testid={testid ? `${testid}-opzioni` : undefined}>
      {#each picks as p (p.index)}
        {#if p.tap}
          <HoldButton mode="tap" size="mini" tone={p.recommended ? 'amber' : 'grey'} label={p.label} aria={t.sceltaPickAria(p.letter, p.label.slice(p.letter.length + 3))} said={t.holdSaidOk} disabled={sent != null && sent !== p.index} stop testid={testid ? `${testid}-${p.letter}` : 'voce-opzione'} onDone={() => pick(p)} />
        {:else}
          <button class="mini" class:rec={p.recommended} disabled={sent != null} data-testid={testid ? `${testid}-${p.letter}` : 'voce-opzione'} onclick={(e) => { e.stopPropagation(); pick(p) }}>{p.label}</button>
        {/if}
      {/each}
    </span>
  {/if}
</div>

<style>
  .voce { display: grid; grid-template-columns: 32px minmax(0, 1fr) auto; column-gap: 10px; align-items: center; min-height: 52px; padding: 8px 12px; border-top: 1px solid var(--line); cursor: pointer; text-align: left; color: var(--tx); }
  .voce.card { margin-top: 8px; border: 1px solid var(--line); border-radius: 14px; background: var(--s1); }
  .voce.hot { background: color-mix(in srgb, var(--wait) 8%, transparent); }
  .ic { width: 32px; height: 32px; border-radius: 10px; display: grid; place-items: center; background: var(--s3); color: var(--tx2); }
  .hot .ic { background: color-mix(in srgb, var(--wait) 14%, var(--s1)); color: var(--wait); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 40%, transparent); }
  .tx { min-width: 0; display: flex; flex-direction: column; }
  .ti { font: 600 16.5px/21px var(--display); white-space: nowrap; overflow: hidden; text-overflow: clip; }
  .cx { font-size: 13px; line-height: 18px; color: var(--tx2); white-space: nowrap; overflow: hidden; text-overflow: clip; }
  .cx.good { color: var(--good); } .cx.red { color: var(--red); }
  .hot .ago { color: var(--wait); }
  .sil { color: var(--busy); }
  .mini { font: 600 14.5px var(--display); min-height: 36px; padding: 6px 14px; border-radius: 999px; background: var(--s3); color: var(--tx); white-space: nowrap; }
  .hot .mini { background: color-mix(in srgb, var(--wait) 12%, var(--s1)); color: var(--wait); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 45%, transparent); }
  .mini:hover { filter: brightness(1.12); }
  .adv { color: var(--wait); }
  .mini.rec { background: color-mix(in srgb, var(--wait) 14%, var(--s1)); color: var(--wait); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 45%, transparent); }
  .chev { color: var(--tx3); }
  /* I tasti delle opzioni su una riga loro, sotto il testo; oltre la larghezza vanno a capo interi. */
  .picks { grid-column: 2 / -1; display: flex; flex-wrap: wrap; gap: 8px; margin: 8px 0 4px; }
  .picks .mini:disabled { opacity: .5; }
  .voce:focus-visible { outline: 2px solid var(--wait); outline-offset: -2px; }
</style>
