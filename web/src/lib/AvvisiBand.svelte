<script lang="ts">
  import type { Suggestion } from './contract'
  import { since } from './durations'
  import { split } from './itemRows'
  import SectionArrow from './SectionArrow.svelte'
  import { accept, bandSeen, carousel, options, remedy, who } from './suggestions'
  import { reducedMotion } from './motion'
  import { SwipeDeck } from './swipeDeck'
  import { untrack } from 'svelte'
  import type { KpiSuggestions } from './contract'
  import { acceptRate } from './kpi'
  import { t } from './t'
  import { later } from './undo.svelte'
  import Check from './Check.svelte'
  import { at as answerLook, confirmMs, exitMs, EXIT_SCALE } from './rispostaScheda'
  // La fascia «Avvisi e suggerimenti» in cima alla home (app-avvisi-posizione-02-12, proposta B, la consigliata, 03/12; la scheda di scelta
  // resta aperta e con A l'avviso passa nella chat della sua sessione): le note «Heads up» di Claude Code (contratto 1.172) e i suggerimenti
  // della master, le stesse tre voci della scheda in Bacheca. La voce aperta è intera, con chi la riguarda e da quanto, il testo, per una
  // nota il rimedio che Accetta le manda, e i tasti Accetta (il velo ambra dei Tasti B), Parliamone e Scarta; le altre sono righe, e un
  // tocco su una riga la apre lì. Una `choice` ha le sue opzioni nella scheda: il tocco ne seleziona una, Accetta la manda. Come AvvisiBand.kt.
  // Dal 03/12 (Franz, ritocchi della B) è la prima sottosezione di Sessioni, sotto la sua riga e sopra «Ti aspettano», e la sola casa dei
  // suggerimenti: in Bacheca non ci sono più. La riga del titolo la chiude e la apre con la freccia della riga Sessioni (SectionArrow);
  // chiusa resta la riga col numero. Lo stato resta sul dispositivo; un avviso Heads up nuovo la riapre da sola, un suggerimento nuovo
  // cambia solo il numero (bandSeen).
  // Il carosello (Franz 03/12 11:57, «i suggerimenti siano scorrevoli orizzontalmente uno alla volta»): tutta la coda (`all`) una scheda
  // alla volta, prima gli avvisi Heads up e poi i suggerimenti dal più recente (carousel), «2/5» accanto al titolo. Dal 03/12 14:34 (Franz,
  // «Posso applicare questo effetto allo scorrimento dei suggerimenti?») è lo Swipe deck di designbookmark, fedele (swipeDeck.ts): la
  // scheda in cima segue il dito o il mouse e si inclina, quelle sotto salgono e sono più scure; lanciata vola via e torna in fondo al
  // mazzo. Il gesto passa solo da una scheda all'altra: Accetta, Parliamone e Scarta restano tasti (dopo Accetta o Scarta la scheda esce e
  // sale la successiva). ‹ › e i tasti freccia lanciano la scheda; con «riduci movimento» il passaggio è immediato. Il mazzo è alto come la
  // scheda più alta (le schede stanno nella stessa cella della griglia), così niente salta.
  // `week`: com'è andata la settimana dei suggerimenti (Kpi13), che stava nella sezione della Bacheca: qui in piccolo nella riga del titolo,
  // aperta o chiusa (master 03/12). Franz 03/12 14:42 («stile e posizione della percentuale non mi convincono»): testo grigio come il
  // riassunto della riga Sessioni, prima del contatore, «39 % accettati · 1/6»; dove non ci sta, «39 % · 1/6». Come in AvvisiBand.kt.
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
  // app-feedback-scelte-05-12 (Franz 05/12 22:08, «alla pressione non si ha alcun feedback, la scheda scompare all'istante»): il comando
  // parte al tocco, ma la scheda resta, col tasto scelto che conferma (verde con la spunta) e gli altri spenti, per circa un secondo; poi
  // esce sfumando e stringendosi un poco (rispostaScheda.ts). La voce tolta dallo stato (sugDone in App.svelte) resta qui finché non è uscita.
  type Answering = { s: Suggestion; action: string; option?: string; off: boolean; ms: number }
  let answering = $state<Record<string, Answering>>({})
  const held = $derived(Object.values(answering).map(a => a.s).filter(h => !queue.some(x => x.id === h.id)))
  const cards = $derived(carousel([...queue, ...held]).filter(s => !leaving[s.id]))
  /** Come si vede la scheda risposta: null se non lo è; finita l'uscita, trasparente fino a quando si toglie. */
  const exitOf = (id: string) => { const a = answering[id]; return a ? (answerLook(a.ms, a.action, a.off) ?? { alpha: 0, scale: EXIT_SCALE, confirming: false }) : null }
  const chose = (a: Answering | undefined, action: string, option?: string) => !!a && a.action === action && (option == null || a.option === option)
  // Il mazzo: il modello fedele, un fotogramma per volta finché qualcosa si muove, poi si ferma.
  let deckEl = $state<HTMLDivElement | null>(null)
  const deck = new SwipeDeck(cards.map(s => s.id), reducedMotion())
  let frameN = $state(0)
  let raf = 0
  let last = 0
  function wake() { if (raf) return; last = performance.now(); raf = requestAnimationFrame(tick) }
  function tick(now: number) {
    deck.frame((now - last) / 1000)
    last = now
    frameN++
    raf = deck.settled() ? 0 : requestAnimationFrame(tick)
  }
  // Una scheda risposta esce, una nuova arriva: chi resta tiene le sue molle.
  $effect(() => { const ids = cards.map(s => s.id); untrack(() => { deck.sync(ids); frameN++; wake() }) })
  $effect(() => () => cancelAnimationFrame(raf))
  const looks = $derived.by(() => { void frameN; return new Map(deck.order.map(c => [c.id, deck.look(c)])) })
  // Franz 03/12 20:46: «le card al trascinamento finivano sotto altri elementi dell'interfaccia». La scheda in mano o in volo esce dal
  // flusso: fissa sullo schermo nel suo posto di riposo, sopra tutto, e nessun contenitore (il tabellone ha overflow hidden) la taglia. Il
  // mazzo intanto tiene la sua altezza, così niente salta.
  let rest = $state<{ left: number; top: number; width: number; inner: number } | null>(null)
  function grabRest() {
    if (!deckEl) return
    const r = deckEl.getBoundingClientRect()
    const cs = getComputedStyle(deckEl)
    const pl = parseFloat(cs.paddingLeft), pr = parseFloat(cs.paddingRight), pt = parseFloat(cs.paddingTop), pb = parseFloat(cs.paddingBottom)
    rest = { left: r.left + pl, top: r.top + pt, width: r.width - pl - pr, inner: r.height - pt - pb }
  }
  const floating = $derived.by(() => { void frameN; return new Set(deck.order.filter(c => c.flying || (deck.dragging && c === deck.top)).map(c => c.id)) })
  const counter = $derived.by(() => { void frameN; return deck.counter() })
  const topAnswer = $derived.by(() => { void frameN; const id = deck.top?.id; return id ? answering[id] : undefined })
  // ‹ › e i tasti freccia lanciano la scheda a sinistra o a destra, come nell'originale.
  function go(dir: number) { grabRest(); deck.reduced = reducedMotion(); deck.fling(dir, deckEl?.clientWidth || innerWidth, 0, 0, true); frameN++; wake() }
  function key(e: KeyboardEvent) {
    if (e.key === 'ArrowRight') { e.preventDefault(); go(1) } else if (e.key === 'ArrowLeft') { e.preventDefault(); go(-1) }
  }
  // Dito e mouse: la presa parte dopo 6 px, così un tocco su Accetta, Parliamone o Scarta resta un tocco; il dito che va in verticale
  // lascia scorrere la pagina (touch-action: pan-y).
  const DRAG_PX = 6
  let press: { id: number; x: number; y: number; on: boolean; upper: boolean } | null = null
  let dragged = false
  let dragging = $state(false)
  function down(e: PointerEvent) {
    if (e.button !== 0 || !deckEl || !deck.top) return
    const topEl = deckEl.querySelector<HTMLElement>(`[data-card="${CSS.escape(deck.top.id)}"]`)
    if (!topEl) return
    const r = topEl.getBoundingClientRect()
    press = { id: e.pointerId, x: e.clientX, y: e.clientY, on: false, upper: e.clientY < r.top + r.height / 2 }
    dragged = false
  }
  function move(e: PointerEvent) {
    if (!press || e.pointerId !== press.id) return
    if (!press.on) {
      if (Math.hypot(e.clientX - press.x, e.clientY - press.y) < DRAG_PX) return
      deck.reduced = reducedMotion()
      grabRest()
      if (!deck.down(press.x, press.y, press.upper, e.timeStamp)) { press = null; return }
      press.on = true
      dragged = true
      dragging = true
      try { deckEl?.setPointerCapture(e.pointerId) } catch { /* il puntatore è già andato */ }
    }
    e.preventDefault()
    deck.move(e.clientX, e.clientY, e.timeStamp)
    wake()
  }
  function up(e: PointerEvent) {
    if (!press || e.pointerId !== press.id) return
    const on = press.on
    press = null
    if (!on) return
    dragging = false
    deck.up(innerWidth)
    wake()
  }
  // I tasti fissi agiscono sulla scheda in cima; con una scheda in mano o in volo il tocco si ignora.
  function act(action: 'accept' | 'never' | 'discuss') {
    if (deck.moving) return
    const s = cards.find(c => c.id === deck.top?.id)
    if (!s) return
    if (action !== 'accept') { answer(s, action); return }
    // app-suggerimento-scelta-24-12: su una scelta Accetta manda l'opzione selezionata; senza, apre la scheda intera con le opzioni.
    const a = accept(s, picked[s.id])
    if (a) answer(s, a.action, a.action === 'choose' ? a.choice : undefined)
    else expanded = s.id
  }
  // L'opzione selezionata di ogni scelta: un tocco la seleziona e basta, un altro la toglie; Accetta è la conferma.
  let picked = $state<Record<string, string | null>>({})
  const pick = (s: Suggestion, o: string) => { if (!answering[s.id]) picked[s.id] = picked[s.id] === o ? null : o }
  const taken = $derived(chose(topAnswer, 'accept') || chose(topAnswer, 'choose'))
  const topReady = $derived.by(() => { void frameN; const s = cards.find(c => c.id === deck.top?.id); return !s || accept(s, picked[s.id]) != null })
  // La scheda aperta per intero oltre il tetto, se una; e chi va oltre il tetto (data-over), per la sfumatura in fondo.
  let expanded = $state<string | null>(null)
  function overflow(node: HTMLElement) {
    const f = () => node.toggleAttribute('data-over', node.scrollHeight > node.clientHeight + 1)
    const ro = typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(f)
    ro?.observe(node)
    f()
    return { destroy() { ro?.disconnect() } }
  }
  // Lo strato sopra la pagina: il nodo va in fondo al body finché c'è.
  function portal(node: HTMLElement) { document.body.appendChild(node); return { destroy() { node.remove() } } }
  // Il gesto interrotto (pointercancel) non lancia: la scheda torna al suo posto (Franz 03/12 21:09).
  function cancelPress(e: PointerEvent) {
    if (!press || e.pointerId !== press.id) return
    const on = press.on
    press = null
    if (!on) return
    dragging = false
    deck.cancel()
    wake()
  }
  // Dopo un trascinamento il clic che il browser manda al rilascio non deve premere un tasto.
  function click(e: MouseEvent) { if (dragged) { e.preventDefault(); e.stopPropagation(); dragged = false } }
  function answer(s: Suggestion, action: 'accept' | 'never' | 'discuss' | 'choose', option?: string) {
    if (answering[s.id] || leaving[s.id]) return
    const off = reducedMotion(), end = confirmMs(off, action) + exitMs(off), t0 = performance.now()
    answering = { ...answering, [s.id]: { s, action, option, off, ms: 0 } }
    const drop = () => { const { [s.id]: _, ...rest } = answering; answering = rest }
    // Il tempo della risposta sui fotogrammi; finita l'uscita la scheda si toglie.
    const step = (now: number) => {
      const a = answering[s.id]
      if (!a) return
      if (now - t0 >= end) { leaving = { ...leaving, [s.id]: action }; drop(); return }
      a.ms = now - t0
      requestAnimationFrame(step)
    }
    requestAnimationFrame(step)
    const back = () => { const { [s.id]: _, ...rest } = leaving; leaving = rest; drop() }
    const go = () => { onAnswer(s, action, option); setTimeout(back, 3000) }
    if (action === 'never') later(t.undoDiscard(split(s.text)[0] ?? s.text), go, back)
    else go()
  }
  // Chi riguarda: la sessione della nota; per un suggerimento della master il suo tipo.
  const rate = $derived(week ? acceptRate(week) : null)
  const count = $derived(isOpen ? `${counter[0]}/${counter[1]}` : String(total))
  const sumLong = $derived([rate != null ? t.noticesRateLong(rate) : null, count].filter(Boolean).join(' · '))
  const sumShort = $derived([rate != null ? t.noticesRateShort(rate) : null, count].filter(Boolean).join(' · '))
  // La versione lunga solo se ci sta fra il titolo intero e la freccia: la misura su una copia nascosta.
  let titleEl = $state<HTMLElement | null>(null)
  let arrowEl = $state<HTMLElement | null>(null)
  let measEl = $state<HTMLElement | null>(null)
  let measShortEl = $state<HTMLElement | null>(null)
  // 2 la lunga, 1 la corta, 0 solo il contatore (a 320 nemmeno la corta sta accanto al titolo intero).
  let fits = $state(2)
  function fit() {
    if (!titleEl || !arrowEl || !measEl || !measShortEl) return
    // Le larghezze, non le posizioni: con la riga troppo piena le posizioni sono già schiacciate. Lampadina 18, tre spazi da 8.
    const row = titleEl.parentElement
    if (!row) return
    const cs = getComputedStyle(row)
    const room = row.clientWidth - parseFloat(cs.paddingLeft) - parseFloat(cs.paddingRight) - 18 - 3 * 8 - titleEl.offsetWidth - arrowEl.offsetWidth
    fits = measEl.offsetWidth <= room ? 2 : measShortEl.offsetWidth <= room ? 1 : 0
  }
  $effect(() => { void sumLong; void titleEl; queueMicrotask(fit) })
  // Si rimisura quando cambia la riga, il titolo o le copie: i caratteri arrivano dopo, e prima della loro misura vera il testo è più largo.
  $effect(() => {
    if (!titleEl || !measEl || !measShortEl || typeof ResizeObserver === 'undefined') return
    const ro = new ResizeObserver(fit)
    for (const el of [titleEl.parentElement ?? titleEl, titleEl, measEl, measShortEl]) ro.observe(el)
    void document.fonts?.ready.then(fit)
    return () => ro.disconnect()
  })
  const whoOf = (s: Suggestion) => who(s) ?? t.sugKind[s.kind] ?? t.sugKindOther
</script>

{#snippet bulb()}<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 14c.2-1 .7-1.7 1.5-2.5 1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5.7.7 1.3 1.5 1.5 2.5" /><path d="M9 18h6" /><path d="M10 22h4" /></svg>{/snippet}

{#snippet cardBody(s: Suggestion)}
  {@const fix = remedy(s)}
  {@const a = answering[s.id]}
  <!-- Franz 03/12 21:03: schede della stessa misura col tetto di circa sei righe; oltre, il testo sfuma in fondo (niente «…» nel corpo
       dei testi) e un tocco sulla scheda in cima lo apre intero. -->
  <div class="cap" class:open={expanded === s.id} use:overflow>
  <div class="who">{whoOf(s)} · {since(s.at, now)}</div>
  <p class="text">{s.text}</p>
  {#if fix}<p class="fix"><b>{t.sugRemedy}</b> {fix}</p>{/if}
  <!-- Una scelta della master tiene le sue opzioni nella scheda, come pastiglie: sono il contenuto della domanda. -->
  {#if options(s).length}<p class="fix" data-testid="avviso-scegli">{t.sugPick}</p><div class="opts">{#each options(s) as o (o)}<button class="ck" class:sel={!a && picked[s.id] === o} aria-pressed={picked[s.id] === o} class:done={chose(a, 'choose', o)} class:fade={!!a && !chose(a, 'choose', o)} data-testid={chose(a, 'choose', o) ? 'avviso-confermata' : undefined} onclick={(e) => { e.stopPropagation(); pick(s, o) }}><span class="lbl">{o}</span>{#if chose(a, 'choose', o)}<Check />{/if}</button>{/each}</div>{/if}
  </div>
{/snippet}

{#if cards.length}
  <section class="band" data-testid="avvisi-fascia" aria-label={t.noticesTitle}>
    <div class="bt">
      <button class="btog" type="button" aria-expanded={isOpen} data-testid="avvisi-riga" onclick={toggle}>{@render bulb()}<span class="tt" bind:this={titleEl}>{t.noticesTitle}</span><small data-testid="avvisi-contatore">{fits === 2 ? sumLong : fits === 1 ? sumShort : count}</small><span class="ar" bind:this={arrowEl}><SectionArrow up={isOpen} /></span><span class="meas" bind:this={measEl} aria-hidden="true">{sumLong}</span><span class="meas" bind:this={measShortEl} aria-hidden="true">{sumShort}</span></button>
      {#if isOpen && cards.length > 1}
        <button class="nav" type="button" aria-label={t.noticesPrev} data-testid="avvisi-prima" onclick={() => go(-1)}><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 6l-6 6 6 6" /></svg></button>
        <button class="nav" type="button" aria-label={t.noticesNext} data-testid="avvisi-dopo" onclick={() => go(1)}><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6" /></svg></button>
      {/if}
    </div>
    {#if isOpen}
      <!-- svelte-ignore a11y_no_noninteractive_tabindex -->
      <div class="deck" class:dragging class:float={floating.size > 0} bind:this={deckEl} style:padding-bottom="{10 + (cards.length >= 3 ? 20 : cards.length === 2 ? 10 : 0)}px" style:min-height={floating.size && rest ? `${rest.inner}px` : undefined} tabindex="0" role="group" aria-roledescription="mazzo" aria-label={t.noticesTitle} data-testid="avvisi-mazzo" onkeydown={key} onpointerdown={down} onpointermove={move} onpointerup={up} onpointercancel={cancelPress} onclickcapture={click}>
        {#each cards as s (s.id)}
          {@const l = looks.get(s.id)}
          {@const fl = floating.has(s.id) && !!rest}
          {@const ex = exitOf(s.id)}
          <!-- Le schede sotto si vedono e basta: niente tocchi, niente lettura. In mano o in volo la scheda sta nello strato sopra la
               pagina (sotto, fuori dal mazzo); qui resta il suo posto, invisibile, così il mazzo non cambia altezza. -->
          <!-- Franz 03/12 21:03: sotto, solo la superficie oscurata; il testo entra in dissolvenza quando la scheda arriva in cima. -->
          <!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_noninteractive_element_interactions -->
          <article class="acard" class:under={!l?.top} onclick={() => { if (l?.top) expanded = expanded === s.id ? null : s.id }} style:visibility={fl ? 'hidden' : undefined} data-card={s.id} data-testid="avviso-{s.id}" inert={fl || (l != null && !l.top)} aria-hidden={l != null && !l.top ? 'true' : undefined}
            style:transform={l && !fl ? `translate(${l.x}px, ${l.y}px) rotate(${l.rotation}deg) scale(${l.scale * (ex?.scale ?? 1)})` : undefined}
            style:opacity={ex ? (l?.alpha ?? 1) * ex.alpha : l?.alpha} style:z-index={l?.z} style:filter={l && l.dim > 0 ? `brightness(${1 - l.dim})` : undefined}>
            <!-- Franz 03/12 21:49: mentre si trascina la prima, la successiva mostra il testo in proporzione (look.text); con le frecce da un terzo
                 alla fine della corsa (Franz 04/12 12:46). -->
            <div class="reveal" style:opacity={l ? l.text : 0}>{@render cardBody(s)}</div>
          </article>
        {/each}
      </div>
      <!-- Franz 03/12 20:10-20:11: «i tasti li terrei proprio fuori dalle schede», «sempre fuori e sempre fermi. Uguali per tutte le
           schede». Una fila sotto il mazzo che agisce sulla scheda in cima; mentre una scheda è in mano o in volo il tocco si ignora,
           senza cambiare aspetto. -->
      <!-- app-feedback-scelte-05-12: mentre la scheda in cima conferma, il tasto toccato è verde con la spunta e gli altri spenti. -->
      <div class="keys" data-testid="avvisi-tasti">
        <button class="ck main" class:done={taken} class:fade={(!!topAnswer && !taken) || (!topAnswer && !topReady)} aria-disabled={!topReady} data-testid="avviso-accetta" onclick={() => act('accept')}><span class="lbl">{t.sugAccept}</span>{#if taken}<Check />{/if}</button>
        <button class="ck" class:done={chose(topAnswer, 'discuss')} class:fade={!!topAnswer && !chose(topAnswer, 'discuss')} data-testid="avviso-parliamone" onclick={() => act('discuss')}><span class="lbl">{t.sugDiscuss}</span>{#if chose(topAnswer, 'discuss')}<Check />{/if}</button>
        <button class="ck quiet" class:fade={!!topAnswer} data-testid="avviso-scarta" onclick={() => act('never')}>{t.sugDiscard}</button>
      </div>
    {/if}
  </section>
  <!-- Franz 03/12 20:46: la scheda in mano o in volo sopra tutta l'interfaccia, colonne della plancia e barra della master comprese: uno
       strato attaccato alla pagina (portal), fisso nel posto di riposo della scheda, che nessun contenitore taglia. -->
  {#if floating.size && rest}
    <div class="flayer" use:portal aria-hidden="true">
      {#each cards.filter(c => floating.has(c.id)) as s (s.id)}
        {@const l = looks.get(s.id)}
        <!-- Franz 06/12 20:48: «quando la scheda viene mossa dovrebbe conservare la stessa dimensione e proporzione di quando è fissa».
             Da ferma la scheda ha l'altezza della più alta del mazzo (la griglia la stira); qui fuori prenderebbe solo quella del suo testo. -->
        <article class="acard floating" style:left="{rest.left}px" style:top="{rest.top}px" style:width="{rest.width}px" style:height="{rest.inner}px"
          style:transform={l ? `translate(${l.x}px, ${l.y}px) rotate(${l.rotation}deg) scale(${l.scale})` : undefined} style:opacity={l?.alpha}>
          {@render cardBody(s)}
        </article>
      {/each}
    </div>
  {/if}
{/if}

<style>
  /* Le misure del mockup approvato per la scelta (docs/mockup/2026-12-02-avvisi-posizione/avvisi.html, #B): la carta col filo ambra. */
  .band { border-radius: var(--angolo); background: var(--s1); border: 1px solid color-mix(in srgb, var(--wait) 40%, var(--line)); }
  .bt { display: flex; align-items: center; gap: 2px; padding-right: 6px; }
  .btog { flex: 1; min-width: 0; display: flex; align-items: center; gap: 8px; padding: 11px 4px 8px 14px; border: 0; background: none; text-align: left; cursor: pointer; font: 600 16px/22px var(--display); color: var(--wait); }
  /* Chiusa, la riga col numero ha lo stesso respiro sopra e sotto. */
  .btog[aria-expanded="false"] { padding-bottom: 11px; }
  .btog { position: relative; }
  .btog .tt, .btog > :global(svg) { flex: none; }
  /* Lo stile del riassunto della riga Sessioni (.sec .rt in Home.svelte): grigio, 14. */
  .btog small { margin-left: auto; font: 400 14px/18px var(--sans); color: var(--tx2); white-space: nowrap; font-variant-numeric: tabular-nums; }
  .ar { display: flex; flex: none; }
  .meas { position: absolute; visibility: hidden; white-space: nowrap; font: 400 14px/18px var(--sans); pointer-events: none; }
  /* ‹ › solo sul web largo; sul telefono si scorre col dito. Disegnate: il font dei simboli è ridotto e non ha chevron_left/right. */
  .nav { display: none; width: 36px; height: 36px; place-items: center; border: 0; border-radius: 50%; background: none; color: var(--tx2); cursor: pointer; }
  @media (hover: hover) and (pointer: fine) { .nav:hover { background: var(--s2); } }
  @media (min-width: 600px) { .nav { display: grid; } }
  /* Il mazzo: tutte le schede nella stessa cella della griglia, così è alto come la più alta e niente salta; sotto, il posto per le due
     schede che spuntano. Isolato: lo z-index delle schede resta dentro. pan-y: il dito in verticale scorre la pagina. */
  .deck { display: grid; padding: 0 14px 12px; touch-action: pan-y; outline: none; isolation: isolate; box-sizing: content-box; }
  /* In mano o in volo: fuori dal flusso, sopra a tutto (la barra della master compresa), mai tagliata. */
  /* La riga di chi e quando più circa sei righe di testo (18 + 2 + 6 x 22). */
  .cap { max-height: 152px; overflow: hidden; }
  .cap.open { max-height: none; }
  .cap[data-over]:not(.open) { mask-image: linear-gradient(#000 calc(100% - 28px), transparent); }
  .reveal { transition: opacity 180ms ease-out; }
  .deck.dragging .reveal { transition: none; }
  @media (prefers-reduced-motion: reduce) { .reveal { transition: none; } }
  .flayer { position: fixed; inset: 0; z-index: 1000; pointer-events: none; }
  .acard.floating { position: fixed; }
  /* Da ferma il mazzo tiene dentro di sé lo z-index delle schede; con una scheda fuori dal flusso no, se no resterebbe chiusa lì. */
  .deck.float { isolation: auto; }
  .deck:focus-visible { box-shadow: inset 0 0 0 2px color-mix(in srgb, var(--wait) 50%, transparent); border-radius: var(--angolo); }
  @media (hover: hover) and (pointer: fine) { .deck { cursor: grab; } }
  .deck.dragging { cursor: grabbing; user-select: none; }
  .acard { grid-area: 1 / 1; min-width: 0; display: flex; flex-direction: column; padding: 12px 14px; border-radius: var(--angolo); background: var(--s2); will-change: transform; transform-origin: 50% 50%; }
  .who { font: 400 13px/18px var(--sans); color: var(--tx2); }
  .text { margin: 2px 0 0; font: 400 15.5px/22px var(--sans); color: var(--tx); overflow-wrap: anywhere; }
  .fix { margin: 6px 0 0; font: 400 14px/20px var(--sans); color: var(--tx2); overflow-wrap: anywhere; }
  .fix b { font-weight: 500; color: var(--tx); }
  .keys { display: flex; flex-wrap: wrap; gap: 8px; padding: 0 14px 12px; }
  .opts { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 10px; }
  .opts .ck { min-height: 40px; padding: 0 14px; }
  /* L'opzione selezionata: il filo ambra di Accetta, che la manda. */
  .opts .ck.sel { color: var(--wait); background: color-mix(in srgb, var(--wait) 14%, transparent); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 60%, transparent); }
  .keys .ck { min-height: 44px; padding: 0 16px; }
  .ck.quiet { background: transparent; color: var(--tx2); padding: 0 10px; }
  /* app-feedback-scelte-05-12: gli altri tasti spenti mentre lo scelto conferma (come .fade di Decidi); Accetta confermato perde il filo ambra. */
  .ck.fade { opacity: .35; transition: opacity 180ms ease-out; }
  .ck.main.done { box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--good) 34%, var(--s2)); }
  @media (prefers-reduced-motion: reduce) { .ck.fade { transition: none; } }
</style>
