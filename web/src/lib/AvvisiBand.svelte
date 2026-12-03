<script lang="ts">
  import type { Suggestion } from './contract'
  import { since } from './durations'
  import { split } from './itemRows'
  import SectionArrow from './SectionArrow.svelte'
  import { bandSeen, carousel, options, remedy, who } from './suggestions'
  import { reducedMotion } from './motion'
  import type { KpiSuggestions } from './contract'
  import { acceptRate } from './kpi'
  import { t } from './t'
  import { later } from './undo.svelte'
  // La fascia «Avvisi e suggerimenti» in cima alla home (app-avvisi-posizione-02-12, proposta B, la consigliata, 03/12; la scheda di scelta
  // resta aperta e con A l'avviso passa nella chat della sua sessione): le note «Heads up» di Claude Code (contratto 1.172) e i suggerimenti
  // della master, le stesse tre voci della scheda in Bacheca. La voce aperta è intera, con chi la riguarda e da quanto, il testo, per una
  // nota il rimedio che Accetta le manda, e i tasti Accetta (il velo ambra dei Tasti B), Parliamone e Scarta; le altre sono righe, e un
  // tocco su una riga la apre lì. Una `choice` ha le sue opzioni al posto di Accetta. Come AvvisiBand.kt.
  // Dal 03/12 (Franz, ritocchi della B) è la prima sottosezione di Sessioni, sotto la sua riga e sopra «Ti aspettano», e la sola casa dei
  // suggerimenti: in Bacheca non ci sono più. La riga del titolo la chiude e la apre con la freccia della riga Sessioni (SectionArrow);
  // chiusa resta la riga col numero. Lo stato resta sul dispositivo; un avviso Heads up nuovo la riapre da sola, un suggerimento nuovo
  // cambia solo il numero (bandSeen).
  // Il carosello (Franz 03/12 11:57, «i suggerimenti siano scorrevoli orizzontalmente uno alla volta», scelte della master): tutta la coda
  // (`all`) una scheda alla volta, prima gli avvisi Heads up e poi i suggerimenti dal più recente (carousel); si scorre e si aggancia a una
  // scheda (scroll-snap), si vede il bordo della successiva, accanto al titolo «2/5»; sul web largo anche ‹ › e i tasti freccia. Ogni
  // scheda ha i suoi tasti; dopo Accetta o Scarta esce ed entra la successiva al suo posto. Tutte alte come la più alta; niente scorrimento
  // da solo; con «riduci movimento» il salto è immediato.
  // `week`: com'è andata la settimana dei suggerimenti (Kpi13), che stava nella sezione della Bacheca: qui in piccolo nella riga del titolo,
  // aperta o chiusa (master 03/12), la percentuale in verde e sotto la barra coi colori di Kpi13. Come WeekMini in AvvisiBand.kt.
  let { shown, all = null, total, now, onAnswer, week = null }: {
    shown: Suggestion[]; all?: Suggestion[] | null; total: number; now: number; week?: KpiSuggestions | null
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
  // Una voce risposta esce subito; se il relay la tiene, dopo 3 secondi torna. Scarta parte dopo 5 s, con «Annulla» che la rimette.
  let leaving = $state<Record<string, string>>({})
  const cards = $derived(carousel(queue).filter(s => !leaving[s.id]))
  let track = $state<HTMLDivElement | null>(null)
  let index = $state(0)
  const GAP = 8
  const step = () => ((track?.querySelector('.acard') as HTMLElement | null)?.offsetWidth ?? 0) + GAP
  function onScroll() {
    if (!track) return
    const st = step()
    index = track.scrollLeft >= track.scrollWidth - track.clientWidth - 1 && track.scrollWidth > track.clientWidth ? cards.length - 1 : st > GAP ? Math.min(cards.length - 1, Math.round(track.scrollLeft / st)) : 0
  }
  // Una scheda esce: il contatore segue la posizione nuova.
  $effect(() => { void cards.length; queueMicrotask(onScroll) })
  function go(d: number) {
    if (!track) return
    const to = Math.max(0, Math.min(cards.length - 1, index + d))
    track.scrollTo({ left: to * step(), behavior: reducedMotion() ? 'auto' : 'smooth' })
  }
  // Franz 03/12 12:41, «dovrebbe scorrere anche con la pressione del mouse»: col mouse si trascina; il movimento parte dopo 6 px, così un
  // clic su Accetta, Parliamone o Scarta resta un clic. Al rilascio la scheda più vicina si aggancia, o la successiva se il gesto è lungo.
  const DRAG_PX = 6
  let drag: { x: number; left: number; from: number; on: boolean } | null = null
  let dragged = false
  let dragging = $state(false)
  function down(e: PointerEvent) {
    if (e.pointerType !== 'mouse' || e.button !== 0 || !track) return
    drag = { x: e.clientX, left: track.scrollLeft, from: index, on: false }
    dragged = false
  }
  function move(e: PointerEvent) {
    if (!drag || !track) return
    const dx = e.clientX - drag.x
    if (!drag.on && Math.abs(dx) < DRAG_PX) return
    if (!drag.on) { drag.on = true; dragged = true; track.setPointerCapture(e.pointerId); dragging = true }
    e.preventDefault()
    track.scrollLeft = drag.left - dx
  }
  function up(e: PointerEvent) {
    if (!drag || !track) return
    const d = drag
    drag = null
    if (!d.on) return
    dragging = false
    if (track.hasPointerCapture(e.pointerId)) track.releasePointerCapture(e.pointerId)
    const dx = e.clientX - d.x
    const st = step()
    let to = st > GAP ? Math.round(track.scrollLeft / st) : d.from
    // Un trascinamento oltre un quinto di scheda passa alla vicina anche se non ha superato la metà.
    if (to === d.from && Math.abs(dx) > st / 5) to = d.from + (dx < 0 ? 1 : -1)
    to = Math.max(0, Math.min(cards.length - 1, to))
    track.scrollTo({ left: to * st, behavior: reducedMotion() ? 'auto' : 'smooth' })
  }
  // Dopo un trascinamento il clic che il browser manda al rilascio non deve premere un tasto.
  function click(e: MouseEvent) { if (dragged) { e.preventDefault(); e.stopPropagation(); dragged = false } }
  function key(e: KeyboardEvent) {
    if (e.key === 'ArrowRight') { e.preventDefault(); go(1) } else if (e.key === 'ArrowLeft') { e.preventDefault(); go(-1) }
  }
  function answer(s: Suggestion, action: 'accept' | 'never' | 'discuss' | 'choose', option?: string) {
    leaving = { ...leaving, [s.id]: action }
    const back = () => { const { [s.id]: _, ...rest } = leaving; leaving = rest }
    const go = () => { onAnswer(s, action, option); setTimeout(back, 3000) }
    if (action === 'never') later(t.undoDiscard(split(s.text)[0] ?? s.text), go, back)
    else go()
  }
  // Chi riguarda: la sessione della nota; per un suggerimento della master il suo tipo.
  const TONE: Record<string, string> = { accepted: 'var(--good)', discussed: 'var(--busy)', later: 'var(--b-week)', never: 'var(--stale)', expired: 'var(--b-track)' }
  const rate = $derived(week ? acceptRate(week) : null)
  const weekParts = $derived(week ? (['accepted', 'discussed', 'later', 'never', 'expired'] as const).map(k => ({ k, n: week[k] })).filter(p => p.n > 0) : [])
  const whoOf = (s: Suggestion) => who(s) ?? t.sugKind[s.kind] ?? t.sugKindOther
</script>

{#snippet bulb()}<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 14c.2-1 .7-1.7 1.5-2.5 1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5.7.7 1.3 1.5 1.5 2.5" /><path d="M9 18h6" /><path d="M10 22h4" /></svg>{/snippet}

{#if cards.length}
  <section class="band" data-testid="avvisi-fascia" aria-label={t.noticesTitle}>
    <div class="bt">
      <button class="btog" type="button" aria-expanded={isOpen} data-testid="avvisi-riga" onclick={toggle}>{@render bulb()}<span>{t.noticesTitle}</span>{#if rate != null}<span class="wk" data-testid="avvisi-kpi" role="img" aria-label={t.kpi13Rate(rate)}><b>{rate}%</b><span class="wkbar">{#each weekParts as p (p.k)}<i style:flex-grow={p.n} style:background={TONE[p.k]}></i>{/each}</span></span>{/if}<small data-testid="avvisi-contatore">{isOpen ? `${index + 1}/${cards.length}` : total}</small><SectionArrow up={isOpen} /></button>
      {#if isOpen && cards.length > 1}
        <button class="nav" type="button" aria-label={t.noticesPrev} data-testid="avvisi-prima" disabled={index === 0} onclick={() => go(-1)}><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 6l-6 6 6 6" /></svg></button>
        <button class="nav" type="button" aria-label={t.noticesNext} data-testid="avvisi-dopo" disabled={index === cards.length - 1} onclick={() => go(1)}><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6" /></svg></button>
      {/if}
    </div>
    {#if isOpen}
      <!-- svelte-ignore a11y_no_noninteractive_tabindex -->
      <div class="track" class:dragging bind:this={track} tabindex="0" role="group" aria-roledescription="carosello" aria-label={t.noticesTitle} data-testid="avvisi-carosello" onscroll={onScroll} onkeydown={key} onpointerdown={down} onpointermove={move} onpointerup={up} onpointercancel={up} onclickcapture={click}>
        {#each cards as s (s.id)}
          {@const fix = remedy(s)}
          <article class="acard" class:only={cards.length === 1} data-testid="avviso-{s.id}">
            <div class="who">{whoOf(s)} · {since(s.at, now)}</div>
            <p class="text">{s.text}</p>
            {#if fix}<p class="fix"><b>{t.sugRemedy}</b> {fix}</p>{/if}
            <div class="keys">
              {#each options(s) as o (o)}<button class="ck" onclick={() => answer(s, 'choose', o)}>{o}</button>{:else}<button class="ck main" data-testid="avviso-accetta" onclick={() => answer(s, 'accept')}>{t.sugAccept}</button>{/each}
              <button class="ck" data-testid="avviso-parliamone" onclick={() => answer(s, 'discuss')}>{t.sugDiscuss}</button>
              <button class="ck quiet" data-testid="avviso-scarta" onclick={() => answer(s, 'never')}>{t.sugDiscard}</button>
            </div>
          </article>
        {/each}
      </div>
    {/if}
  </section>
{/if}

<style>
  /* Le misure del mockup approvato per la scelta (docs/mockup/2026-12-02-avvisi-posizione/avvisi.html, #B): la carta col filo ambra. */
  .band { border-radius: var(--angolo); background: var(--s1); border: 1px solid color-mix(in srgb, var(--wait) 40%, var(--line)); overflow: hidden; }
  .bt { display: flex; align-items: center; gap: 2px; padding-right: 6px; }
  .btog { flex: 1; min-width: 0; display: flex; align-items: center; gap: 8px; padding: 11px 4px 8px 14px; border: 0; background: none; text-align: left; cursor: pointer; font: 600 16px/22px var(--display); color: var(--wait); }
  /* Chiusa, la riga col numero ha lo stesso respiro sopra e sotto. */
  .btog[aria-expanded="false"] { padding-bottom: 11px; }
  /* La settimana in piccolo: larga 30 px, così il titolo resta intero. */
  .wk { margin-left: auto; flex: none; width: 30px; display: flex; flex-direction: column; align-items: center; gap: 2px; }
  .wk b { font: 400 11px/13px var(--mono); color: var(--good); }
  .wkbar { display: flex; gap: 1px; width: 100%; height: 3px; }
  .wkbar i { display: block; flex-basis: 0; height: 100%; border-radius: 1.5px; }
  .btog .wk + small { margin-left: 0; }
  .btog small { margin-left: auto; font: 400 13px/18px var(--mono); color: var(--tx3); font-variant-numeric: tabular-nums; }
  /* ‹ › solo sul web largo; sul telefono si scorre col dito. Disegnate: il font dei simboli è ridotto e non ha chevron_left/right. */
  .nav { display: none; width: 36px; height: 36px; place-items: center; border: 0; border-radius: 50%; background: none; color: var(--tx2); cursor: pointer; }
  .nav:disabled { color: var(--tx3); opacity: .45; cursor: default; }
  @media (hover: hover) and (pointer: fine) { .nav:not(:disabled):hover { background: var(--s2); } }
  @media (min-width: 600px) { .nav { display: grid; } }
  /* Una scheda alla volta, agganciata; il bordo della successiva si vede a destra. Le schede sono alte come la più alta (stretch). */
  .track { display: flex; gap: 8px; overflow-x: auto; scroll-snap-type: x mandatory; scroll-padding: 0 14px; padding: 0 14px 12px; scrollbar-width: none; overscroll-behavior-x: contain; scroll-behavior: smooth; outline: none; }
  .track::-webkit-scrollbar { display: none; }
  @media (hover: hover) and (pointer: fine) { .track { cursor: grab; } }
  /* Mentre il mouse trascina: niente aggancio né scorrimento morbido, segue il puntatore; niente testo selezionato. */
  .track.dragging { scroll-snap-type: none; scroll-behavior: auto; cursor: grabbing; user-select: none; }
  .track:focus-visible { box-shadow: inset 0 0 0 2px color-mix(in srgb, var(--wait) 50%, transparent); }
  @media (prefers-reduced-motion: reduce) { .track { scroll-behavior: auto; } }
  .acard { flex: 0 0 calc(100% - 16px); scroll-snap-align: start; display: flex; flex-direction: column; padding: 12px 14px; border-radius: var(--angolo); background: var(--s2); min-width: 0; }
  .acard.only { flex-basis: 100%; }
  .who { font: 400 13px/18px var(--sans); color: var(--tx2); }
  .text { margin: 2px 0 0; font: 400 15.5px/22px var(--sans); color: var(--tx); overflow-wrap: anywhere; }
  .fix { margin: 6px 0 0; font: 400 14px/20px var(--sans); color: var(--tx2); overflow-wrap: anywhere; }
  .fix b { font-weight: 500; color: var(--tx); }
  .keys { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 10px; }
  .keys .ck { min-height: 44px; padding: 0 16px; }
  .ck.quiet { background: transparent; color: var(--tx2); padding: 0 10px; }
</style>
