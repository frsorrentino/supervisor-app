<script lang="ts">
  import { locale } from './lang'
  import { tick } from 'svelte'
  import { excerpt, nextRate, rateFraction, rateFromDrag, rateLabel, widestRateLabel } from './speechRules'
  import { cycleVoice, pause, resume, seek, setRate, speech, stop } from './speech.svelte'
  import ReadingScrub from './ReadingScrub.svelte'
  import RateSlider, { THUMB } from './RateSlider.svelte'
  import { t } from './t'
  // Il mini-controller della lettura (ReadingPill dell'app): le barrette che si muovono, da dove arriva il testo e la sua
  // prima riga (il clic riporta lì), la velocità, la voce e ■ per fermare. Stretto restano solo i tasti.
  // Un controller solo per schermata: `slots` sono i posti in vista (le colonne, o la home = null), `here` questo. Sta sopra
  // il campo della sessione che legge, se è in vista; altrimenti nel primo posto.
  let { onOpen, slots, here }: { onOpen?: (source: string) => void; slots: (string | null)[]; here: string | null } = $props()
  const mineHere = $derived(speech.source != null && slots.includes(speech.source) ? speech.source === here : slots[0] === here)
  const rate = $derived(rateLabel(speech.rate, locale))
  // La velocità aperta nella barra (Franz, 07/10, approvata alle 22:06): senza tocchi per 3 s torna pillola.
  let rateOpen = $state(false)
  let draft = $state(1)
  let closer: ReturnType<typeof setTimeout> | undefined
  function touch() { clearTimeout(closer); closer = setTimeout(() => setOpen(false), 3_000) }
  // app-velocita-sotto-dito-28-11 (Franz 28/11 17:20, «la barra appare più sotto rispetto a dove inizio il drag and drop»): aprendo la
  // velocità la riga resta alta com'era, così la pillola non si accorcia e la traccia nasce all'altezza del dito. `rowH` è l'altezza della
  // riga chiusa, presa prima di cambiarla.
  let rowH = $state(0)
  let whatEl = $state<HTMLElement>()
  let pillEl = $state<HTMLElement>()
  // Il fuoco su un tasto che sparisce (la pillola premuta, il valore, lo slider) lo toglie prima il codice: tolto insieme al tasto, il browser
  // spostava di 2 px la lista della chat, che non era più in fondo e mostrava la freccia per tornarci. Pausa e stop restano e lo tengono.
  function setOpen(v: boolean) {
    const a = document.activeElement
    if (a instanceof HTMLElement && pillEl?.contains(a) && !a.matches('.pp, .stop')) a.blur()
    rateOpen = v
  }
  function openRate() { rowH = Math.max(whatEl?.getBoundingClientRect().height ?? 0, 44); draft = speech.rate; setOpen(true); touch() }
  // Il tocco sulla pillola passa alla velocità dopo, la pressione lunga apre lo slider (Franz, 08/10 19:50) e, senza staccare il dito,
  // lo spostamento sceglie la velocità, come sul telefono (Franz, 08/10 20:51).
  let holdTimer: ReturnType<typeof setTimeout> | undefined
  let held = false
  // Il dito premuto sulla pillola, finché tiene o trascina: id, y del punto premuto, ultima x.
  let press: { id: number; y: number; x: number } | null = null
  // Il trascinamento dalla pressione lunga: velocità e x da cui parte, x di adesso, y del punto premuto (per il fumetto).
  let drag = $state<{ from: number; x0: number; x: number; y: number } | null>(null)
  // La corsa del pallino, misurata dallo slider: lo spostamento del dito la percorre tutta da 0,5× a 2× (rateFromDrag).
  let travel = $state(0)
  // Prova 1472 KO (Franz 28/11 20:09, «come nell'esempio»): lo slider nasce col pallino, la velocità di adesso, sotto il dito, e da lì il
  // pallino segue il dito 1:1. La riga dello slider si sposta di lato quanto serve (`shift`), dentro la pillola; se non basta, il pallino
  // resta a una distanza fissa dal dito. I vicini che la riga copre si fanno da parte finché il dito trascina (`veil`); al rilascio la riga
  // torna al suo posto e loro riappaiono.
  let shift = $state(0)
  let veil = $state({ val: false, pp: false, stop: false })
  let rsEl = $state<HTMLElement>()
  const GAP = 10
  function placeRail() {
    if (!drag || !rsEl || !pillEl) return
    const b = rsEl.getBoundingClientRect(), p = pillEl.getBoundingClientRect()
    const home = b.left + THUMB + rateFraction(drag.from) * Math.max(0, b.width - 2 * THUMB)
    const lo = p.left + 8 - b.left, hi = p.right - 8 - b.right
    shift = lo > hi ? 0 : Math.min(hi, Math.max(lo, drag.x0 - home))
    veil = { val: shift < -GAP, pp: shift > GAP, stop: shift > GAP + 44 + GAP }
  }
  // Il gesto è del dito: finché tiene o trascina niente selezione del testo, niente menu né fumetto del sistema (nella prova 1472 il
  // trascinamento selezionava il testo della chat sopra).
  function noDefault(e: Event) { e.preventDefault() }
  let guarded = false
  function guard(on: boolean) {
    if (on === guarded) return
    guarded = on
    const st = document.documentElement.style
    for (const k of ['user-select', '-webkit-user-select', '-webkit-touch-callout']) {
      if (on) st.setProperty(k, 'none')
      else st.removeProperty(k)
    }
    if (on) {
      getSelection()?.removeAllRanges()
      document.addEventListener('selectstart', noDefault, true)
      addEventListener('contextmenu', noDefault, true)
      addEventListener('touchmove', noDefault, { capture: true, passive: false })
    } else {
      document.removeEventListener('selectstart', noDefault, true)
      removeEventListener('contextmenu', noDefault, true)
      removeEventListener('touchmove', noDefault, true)
    }
  }
  function holdStart(e: PointerEvent) {
    held = false
    clearTimeout(holdTimer)
    if (e.button !== 0) return
    press = { id: e.pointerId, y: e.clientY, x: e.clientX }
    guard(true)
    holdTimer = setTimeout(holdFire, 450)
  }
  function holdMove(e: PointerEvent) { if (press && e.pointerId === press.id) press.x = e.clientX }
  function holdEnd() { clearTimeout(holdTimer); if (!drag) { press = null; guard(false) } }
  function holdFire() {
    clearTimeout(holdTimer)
    held = true
    navigator.vibrate?.(15)
    openRate()
    if (!press) return
    // La pillola sparisce sotto il dito: il gesto lo seguono gli ascoltatori della finestra, non lei (la sua cattura andrebbe persa).
    drag = { from: speech.rate, x0: press.x, x: press.x, y: press.y }
    shift = 0
    // Dopo che lo slider è nel documento e prima che si veda: la riga al suo posto.
    tick().then(placeRail)
    addEventListener('pointermove', dragMove, true)
    addEventListener('pointerup', dragEnd, true)
    addEventListener('pointercancel', dragEnd, true)
  }
  function dragMove(e: PointerEvent) {
    if (!drag || !press || e.pointerId !== press.id) return
    e.preventDefault()
    const sel = getSelection()
    if (sel && !sel.isCollapsed) sel.removeAllRanges()
    // Lo spostamento da dove era il dito quando lo slider è comparso: il pallino lo segue 1:1 e il valore non salta.
    const v = rateFromDrag(drag.from, e.clientX - drag.x0, travel)
    drag = { ...drag, x: e.clientX }
    if (v !== draft) { draft = v; liveRate(v) }
    touch()
  }
  function dragEnd(e: PointerEvent) {
    if (!press || e.pointerId !== press.id) return
    stopDrag()
    // Al rilascio come lo slider: la velocità vale subito, e senza tocchi per 3 s torna pillola.
    clearTimeout(live)
    if (draft !== speech.rate) setRate(draft)
    touch()
  }
  function stopDrag() {
    removeEventListener('pointermove', dragMove, true)
    removeEventListener('pointerup', dragEnd, true)
    removeEventListener('pointercancel', dragEnd, true)
    guard(false)
    drag = null
    press = null
    shift = 0
    veil = { val: false, pp: false, stop: false }
    // Il clic che segue il rilascio, se arriva, non è un tocco sulla pillola.
    setTimeout(() => (held = false))
  }
  $effect(() => () => { clearTimeout(holdTimer); clearTimeout(closer); clearTimeout(live); stopDrag() })
  function chipClick() { if (held) { held = false; return } setRate(nextRate(speech.rate)) }
  // Mentre si trascina la voce cambia velocità quando il dito si ferma un attimo: il motore non cambia velocità a metà
  // frase, quindi riparte dal pezzo che sta dicendo.
  let live: ReturnType<typeof setTimeout> | undefined
  function liveRate(v: number) { clearTimeout(live); live = setTimeout(() => { if (v !== speech.rate) setRate(v) }, 300) }
  const draftLabel = $derived(rateLabel(draft, locale))
  // Prova 1391 (Franz, 27/11 11:38): la pillola del valore tiene nascosta, nella stessa cella, l'etichetta più larga; con le cifre
  // tabulari trascinando cambia il numero ma non la larghezza, e lo slider accanto resta fermo.
  const widest = widestRateLabel(locale)
</script>

{#if speech.text && mineHere}
  <div class="pill" class:open={rateOpen} class:dragging={drag != null} role="region" aria-label={t.readingNow} style:--row={rowH ? `${rowH}px` : null} bind:this={pillEl}>
    {#if rateOpen}
      <button class="chip val" class:veil={veil.val} aria-label={t.rateChange(draftLabel)} onclick={() => setOpen(false)}><span class="vw" aria-hidden="true">{widest}</span><span>{draftLabel}</span></button>
      <!-- La riga alta come da chiusa, la traccia al suo centro, dove il dito ha premuto la pillola; spostata di lato col pallino sotto il dito. -->
      <div class="rsbox" bind:this={rsEl} style:translate={shift ? `${shift}px 0` : null}>
        <RateSlider value={draft} drag={drag ? { from: drag.from, dx: drag.x - drag.x0 } : null} bind:travel onInput={(v) => { draft = v; touch(); liveRate(v) }}
          onDone={(v) => { clearTimeout(live); if (v !== speech.rate) setRate(v); touch() }} />
      </div>
    {:else}
      <span class="bars" class:still={speech.paused} aria-hidden="true"><i></i><i></i><i></i></span>
      <button class="what" bind:this={whatEl} disabled={!speech.source || !onOpen} aria-label={speech.source ? t.readingOpen(speech.source) : undefined}
        onclick={() => speech.source && onOpen?.(speech.source)}>
        <span class="mono">{speech.paused ? t.readingPaused : speech.source ?? t.readingNow}</span>
        <span class="line">{excerpt(speech.text)}</span>
      </button>
      <!-- Col dito la pressione lunga apre lo slider anche quando il browser la annuncia col menu (contextmenu) prima dei 450 ms, e il
           trascinamento continua da lì; col tasto destro o il tasto menu si apre e basta, come prima. -->
      <button class="chip rate" aria-label={t.rateChange(rate)} title={t.rateChange(rate)} onclick={chipClick}
        onpointerdown={holdStart} onpointermove={holdMove} onpointerup={holdEnd} onpointercancel={holdEnd} onpointerleave={holdEnd}
        oncontextmenu={(e) => { e.preventDefault(); if (press && !drag) holdFire(); else if (!drag) { holdEnd(); held = true; openRate() } }}>{rate}</button>
      {#if speech.voices.length}
        <button class="chip" aria-label={t.voiceChange(speech.voice ?? t.voiceDefault)} title={t.voiceChange(speech.voice ?? t.voiceDefault)} onclick={cycleVoice}>
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="4" /><path d="M2 21a7 7 0 0 1 14 0M17.5 4.5a5 5 0 0 1 0 7M20.5 2a9 9 0 0 1 0 12.5" /></svg>
        </button>
      {/if}
    {/if}
    {#if speech.paused}
      <button class="pp play" class:veil={veil.pp} aria-label={t.readingResume} title={t.readingResume} onclick={resume}><svg viewBox="0 0 24 24" width="22" height="22"><path d="M8 5.5v13l10.5-6.5z" fill="currentColor" /></svg></button>
    {:else}
      <button class="pp" class:veil={veil.pp} aria-label={t.readingPause} title={t.readingPause} onclick={pause}><svg viewBox="0 0 24 24" width="22" height="22"><rect x="6.5" y="5" width="4" height="14" rx="1.2" fill="currentColor" /><rect x="13.5" y="5" width="4" height="14" rx="1.2" fill="currentColor" /></svg></button>
    {/if}
    <!-- Voce 8 del terzo giro: lo scrubber dei pezzi letti, sotto (a capo nella pillola). -->
    <button class="stop" class:veil={veil.stop} aria-label={t.stopReading} title={t.stopReading} onclick={stop}><svg viewBox="0 0 24 24" width="20" height="20"><rect x="6" y="6" width="12" height="12" rx="2" fill="currentColor" /></svg></button>
    <!-- Con la velocità aperta la barra dei paragrafi tiene il suo posto, nascosta e senza tocchi: la pillola non cambia altezza. -->
    {#if speech.blocks > 1}<ReadingScrub count={speech.blocks} at={speech.block ?? 0} onSeek={seek} />{/if}
  </div>
{/if}

<style>
  .pill { container-type: inline-size; display: flex; flex-wrap: wrap; align-items: center; gap: 10px; min-height: 60px; padding: 6px 8px 6px 16px; margin: 0 12px; border-radius: 28px; background: var(--high); box-shadow: 0 6px 18px rgb(0 0 0 / .45); }
  .bars { display: flex; gap: 3px; align-items: flex-end; height: 20px; flex: none; }
  .bars i { width: 4px; height: 60%; border-radius: 2px; background: var(--icon); animation: bar 520ms ease-in-out infinite alternate; }
  .bars i:nth-child(2) { animation-delay: 180ms; }
  .bars i:nth-child(3) { animation-delay: 360ms; }
  @keyframes bar { from { height: 35%; } to { height: 100%; } }
  @media (prefers-reduced-motion: reduce) { .bars i { animation: none; } }
  .what { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 1px; text-align: left; padding: 4px 6px; border-radius: 12px; }
  .what:not(:disabled):hover { background: rgb(255 255 255 / .05); }
  .what:disabled { cursor: default; }
  .what .mono { white-space: nowrap; overflow: hidden; }
  .line { font-size: 14px; white-space: nowrap; overflow: hidden; }
  .chip { flex: none; min-width: 40px; height: 34px; padding: 0 10px; border-radius: 17px; background: var(--surface); color: var(--text); font-weight: 500; font-size: 14px; display: grid; place-items: center; }
  .stop { flex: none; width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; color: var(--icon); }
  .pill.open { padding-left: 8px; }
  /* app-velocita-sotto-dito-28-11: lo slider in una scatola alta quanto la riga chiusa e la traccia al centro. Lo slider è alto 52 con la
     traccia a 30 dall'alto: alzato di 8 px, il suo margine di 44 sta al centro della scatola e la traccia pure. La barra dei paragrafi resta,
     invisibile e senza tocchi. */
  .rsbox { flex: 1; min-width: 0; height: var(--row, 44px); display: flex; flex-direction: column; justify-content: center; }
  .rsbox > :global(.rs) { flex: none; margin-top: -8px; }
  /* Prova 1472: al rilascio la riga torna al suo posto scivolando e i vicini riappaiono; mentre il dito trascina niente transizioni, la riga
     nasce già al posto giusto. Moto ridotto: subito. */
  .rsbox { transition: translate 280ms cubic-bezier(.2, .8, .2, 1); }
  .val, .pp, .stop { transition: opacity 160ms ease; }
  .pill.dragging .rsbox { transition: none; }
  .veil { opacity: 0; pointer-events: none; }
  @media (prefers-reduced-motion: reduce) { .rsbox, .val, .pp, .stop { transition: none; } }
  .pill.open > :global(.scrub) { visibility: hidden; }
  /* La pressione lunga e il trascinamento sono del dito, non della pagina: niente scorrimento, selezione o menu del testo. */
  .chip.rate { touch-action: none; -webkit-user-select: none; user-select: none; -webkit-touch-callout: none; }
  .val { background: var(--primary); color: var(--on-primary); font-weight: 600; min-width: 64px; font-variant-numeric: tabular-nums; }
  .val > span { grid-area: 1 / 1; }
  .val .vw { visibility: hidden; }
  .pp { flex: none; width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; color: var(--icon); background: var(--s3); }
  .pp.play { background: var(--primary); color: var(--on-primary); }
  .pp:hover { filter: brightness(1.15); }
  .bars.still i { animation: none; height: 45%; background: var(--text2); }
  .chip:hover, .stop:hover { filter: brightness(1.2); }
  /* In una colonna stretta restano i tasti: la riga del testo si vede già nella colonna. */
  @container (max-width: 300px) { .what { visibility: hidden; } }
</style>
