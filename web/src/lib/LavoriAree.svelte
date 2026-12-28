<script lang="ts">
  import { tick, untrack } from 'svelte'
  import type { CmdResult, Work, WorkFile, WorksPage } from './contract'
  import { kindOf } from './guardare'
  import { midnight } from './kpi'
  import { covers, dated, fileIcon, filesOf, firstOpen, head, looks, marks, mine, mode, order, picsOf, rows, segni, slots, stillN, stopOf, stops, tally, unseenArea, unseenWork, when } from './lavoriAree'
  import { reducedMotion } from './motion'
  import { t } from './t'
  import Copertina from './Copertina.svelte'
  import Fermate from './Fermate.svelte'
  import Miniatura from './Miniatura.svelte'
  import type { newCmd } from './transport'
  import { daQuando, entrano, giorno as dm, largo, ora as hm, parole, quanti } from './lavoriTesti'
  // I lavori della sessione. app-lavori-aspetto-27-12 (Franz 27/12 21:13, «Griglia»; disegni in 2026-12-27-lavori-per-aree/aspetto): in alto il
  // lavoro in corso, poi il totale, poi una casella per area con la sua ultima immagine e una linea di fermate, una per lavoro; le aree senza
  // immagini in riga, le finite in fondo. Toccata, un'area si apre a tutta larghezza e la linea diventa verticale, coi nomi. Senza aree la
  // linea è una sola, già verticale. Le regole in lavoriAree.ts, uguali sul telefono (LavoriAree.kt). Colori solo per lo stato; niente testi tagliati.
  let { page, now, asked = null, run = null, openWork = null, still = false, onFile, onAll, onChat }: {
    page: WorksPage; now: number
    /** La sessione è chiusa o non si muove da mezz'ora: i suoi lavori in corso sono fermi (app-lavori-insieme-28-12). */
    still?: boolean
    /** L'area toccata nella scheda della lista: si apre quella. */
    asked?: string | null
    /** Per le miniature (op `thumb`); `openWork`, solo per le prove: il lavoro già aperto. */
    run?: ((c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>) | null; openWork?: string | null
    onFile: (id: string) => void; onAll: () => void
    /** «Apri in chat»: il momento della chat a cui andare; null = la sessione non sa ancora saltarci. */
    onChat: ((at: number) => void) | null
  } = $props()
  const kind = $derived(mode(page))
  const day = $derived(midnight(now))
  // In alto solo un lavoro su cui si sta lavorando, o che è in verifica: uno fermo sta nella sua area, con l'anello grigio.
  const top = $derived(head(still ? { ...page, works: page.works.filter(w => w.state !== 'now' || w.checking) } : page, 1))
  const stop = (w: Work) => stopOf(w, still)
  const all = $derived(tally(page, null))
  const see = $derived(looks(page))
  const names = $derived((page.areas ?? []).map(a => a.name))
  const hero = $derived(top.now ? picsOf(top.now).slice(0, 3) : [])
  let open = $state<string | null>(untrack(() => firstOpen(page, asked)))
  let older = $state<Record<string, boolean>>({})
  let work = $state<string | null>(untrack(() => openWork))
  let files = $state<Record<string, boolean>>({})
  // La copertina mostrata in ogni area: è il file che si apre toccandola.
  let cover = $state<Record<string, string>>({})

  // Le misure: quante colonne e quante fermate dipendono dal posto che c'è.
  const GAP = 12, STEP = 12, ROW_STEP = 13
  let lv = $state<HTMLElement>()
  let width = $state(0)
  const W = $derived(width || 384)
  const cols = $derived(Math.max(2, Math.floor((W + GAP) / (170 + GAP))))
  const cell = $derived((W - GAP * (cols - 1)) / cols)
  const cells = $derived(order(see.grid.length, open == null ? null : see.grid.indexOf(open), cols).map(i => see.grid[i]))

  // Il passaggio (0,46 s): dentro questo solo componente (`element.startViewTransition`), così testata e campo restano sopra e usabili. I nomi
  // vanno alle caselle e alle parti dell'area toccata, e solo per la durata del passaggio. Dove manca, o col moto ridotto: cambio immediato.
  let moving = $state<string[] | null>(null)
  let vt: ViewTransition | null = null
  let before = 0
  const vn = (part: string, a: string) => (moving && (part === 'a' || moving.includes(a)) ? `lv-${part}-${names.indexOf(a)}` : null)
  async function change(next: string | null, w: string | null = work) {
    const was = open, box = scroller()
    if (was == null && next != null) before = box?.scrollTop ?? 0
    const go = () => { open = next; work = w }
    const start = (lv as (HTMLElement & { startViewTransition?: (f: () => Promise<void>) => ViewTransition }) | undefined)?.startViewTransition
    if (!start || reducedMotion() || document.hidden) { go(); await tick(); reveal(next, w, false); return }
    vt?.skipTransition()
    moving = [was, next].filter((x): x is string => x != null)
    await tick()
    const v = start.call(lv, async () => { go(); await tick() })
    vt = v
    for (const p of [v.ready, v.finished, v.updateCallbackDone]) p.catch(() => {})
    v.ready.then(() => {
      // Le fermate vanno una dopo l'altra, 16 ms a passo; dalla tredicesima insieme.
      for (const a of lv?.getAnimations({ subtree: true }) ?? []) {
        const n = /^::view-transition-group\(lv-s-\d+-(\d+)\)$/.exec((a.effect as KeyframeEffect | null)?.pseudoElement ?? '')
        if (n) a.effect?.updateTiming({ delay: Math.min(12, Number(n[1])) * 16, fill: 'both' })
      }
    }, () => {})
    v.updateCallbackDone.then(() => reveal(next, w, true), () => {})
    void v.finished.catch(() => {}).finally(() => { if (vt === v) { vt = null; moving = null } })
  }
  const toggle = (a: string) => void change(open === a ? null : a, null)
  /** Un tocco durante il movimento lo porta alla fine, e non fa altro. */
  function skip(e: Event) { if (vt) { vt.skipTransition(); e.preventDefault(); e.stopPropagation() } }

  function scroller(): HTMLElement | null {
    for (let e = lv?.parentElement; e; e = e.parentElement) if (/auto|scroll/.test(getComputedStyle(e).overflowY) && e.scrollHeight > e.clientHeight) return e
    return null
  }
  /** L'area aperta, o il lavoro chiesto, tutta in vista se ci sta, se no dal suo inizio; chiudendo si torna dov'eri. */
  function reveal(a: string | null, w: string | null, smooth: boolean) {
    const box = scroller()
    if (!box || !lv) return
    const go = (y: number) => { if (Math.abs(y - box.scrollTop) > 1) box.scrollTo({ top: y, behavior: smooth ? 'smooth' : 'auto' }) }
    if (a == null && w == null) { if (before) go(before); before = 0; return }
    const el = lv.querySelector<HTMLElement>(w ? `[data-testid="lavoro-${CSS.escape(w)}"]` : `[data-testid="area-${CSS.escape(a!)}"]`)
    if (!el) return
    const b = box.getBoundingClientRect(), r = el.getBoundingClientRect()
    if (r.bottom > b.bottom) go(box.scrollTop + Math.min(r.bottom - b.bottom + 12, r.top - b.top - 8))
    else if (r.top < b.top) go(box.scrollTop + r.top - b.top - 8)
  }
  $effect(() => { const a = asked; if (a) untrack(() => { open = firstOpen(page, a); if (open) void tick().then(() => requestAnimationFrame(() => reveal(open, null, false))) }) })
  /** Il lavoro in corso in alto: apre la sua area su quel lavoro. */
  function heroGo() {
    const w = top.now!, a = names.length ? names.find(n => n === (w.area?.trim() || 'Altro')) ?? null : null
    if (a && open !== a) void change(a, w.id)
    else { work = w.id; void tick().then(() => reveal(a, w.id, !reducedMotion())) }
  }

  /** Chi aspetta altro dice la condizione: la data, o un fatto esterno. */
  const waitsFor = (w: Work) => (w.state === 'waiting' ? w.waits?.text?.trim() || null : null)
  /** Quello che aspetta te porta le istruzioni della prova, anche 200 caratteri: stanno nel dettaglio, la riga resta corta. */
  const why = (w: Work) => (mine(w) || w.state !== 'waiting' ? null : [w.waits?.until && !dated(waitsFor(w), dm(w.waits.until)) ? t.worksFrom(dm(w.waits.until)) : null, waitsFor(w)].filter(Boolean).join(', ') || null)
  function under(w: Work): string | null {
    const x = when(w, day)
    if (w.state === 'now' && w.checking) return t.worksChecking(daQuando(w.checking, now))
    if (w.state === 'now' && still) return w.since ? t.worksStill(daQuando(w.since, now)) : t.worksStillOne
    if (w.night && w.state === 'queued') return t.worksTonight
    return w.state === 'now' ? t.worksGoing : mine(w) ? t.worksYou : w.state === 'failed' ? t.worksFailed : w.state === 'waiting' ? why(w) : x.kind === 'time' ? hm(x.value) : x.kind === 'day' ? dm(x.value) : null
  }
  const more = (w: Work) => !!(w.text?.trim() || (mine(w) && waitsFor(w)) || w.files?.length || (w.chat_at && onChat))
  const fileName = (f: WorkFile) => t.worksKind[kindOf(f.kind)]
  /** La linea chiusa di un'area, con le parole accanto (riga) o sotto (casella). */
  function shut(a: string, box: boolean) {
    const x = tally(page, a), say = entrano(parole(x, !box), box ? cell : W - 80), text = say.map(p => p.text).join(', ')
    return { x, say, line: segni(page, a, stops(x, box ? slots(cell, STEP) : slots(W - (text ? largo(text) + 8 : 0), ROW_STEP)), still) }
  }
  /** Da quale fermata della linea parte ognuna dell'elenco; una sola per segno, l'ultima, le altre si scoprono con l'elenco. */
  function pairs(a: string, box: boolean) {
    const line = shut(a, box).line, r = rows(page, a, older[a]), from = marks(line, [...(r.older ? ['f'] : []), ...r.works.map(stop)])
    const own = from.map((m, i) => (line[m] !== '-' && from.lastIndexOf(m) === i))
    const n = names.indexOf(a)
    return { shut: [...line].map((_, m) => { const i = from.lastIndexOf(m); return i >= 0 && own[i] ? `lv-s-${n}-${i}` : null }), list: from.map((_, i) => (own[i] ? `lv-s-${n}-${i}` : null)) }
  }
</script>

{#snippet say(l: { k: string; text: string }[])}{#each l as p, i (i)}{#if i}{', '}{/if}<span class={p.k}>{p.text}</span>{/each}{/snippet}

{#snippet icon(k: string)}
  <svg class="fi" viewBox="0 0 24 24" aria-hidden="true">{#if k === 'video'}<rect x="3" y="5" width="18" height="14" rx="2.5" /><path d="M10 9.2v5.6l4.8-2.8z" fill="currentColor" />
    {:else if k === 'image' || k === 'mockup'}<path d="M4 5h16v14H4zM4 15l4.5-4.5 4 4 2.5-2.5L20 17M15.5 9.5h.01" />{:else}<path d="M6 3.5h8l4 4V20.5H6z" /><path d="M14 3.5v4h4M9 12h6M9 16h6" />{/if}</svg>
{/snippet}

{#snippet arrow()}<svg class="fr" viewBox="0 0 11 7" aria-hidden="true"><path d="M.8.9h9.4L5.5 6.3z" /></svg>{/snippet}

{#snippet row(w: Work, next: Work | undefined, name: string | null, big: string | null)}
  {@const on = work === w.id}
  {@const pics = picsOf(w)}
  {@const k = stop(w)}
  {@const sub = under(w)}
  <li class="w {k}" class:g={next && stopOf(next) !== 'p'} class:u={next} data-testid="lavoro-{w.id}">
    <i class="s {k}" style:view-transition-name={name} style:view-transition-class={name ? 'lv-stop' : null}></i>
    <button class="r" type="button" disabled={!more(w)} aria-expanded={more(w) ? on : undefined} onclick={() => (work = on ? null : w.id)}>
      <span class="n"><b>{w.short}</b>{#if sub}<small>{#if w.night && w.state === 'queued'}<svg class="luna" viewBox="0 0 24 24" aria-hidden="true"><path d="M20.5 14.2A8.6 8.6 0 0 1 9.8 3.5a8.6 8.6 0 1 0 10.7 10.7z" /></svg>{/if}{sub}</small>{/if}</span>
      {#if unseenWork(w)}<i class="dot" role="img" aria-label={t.worksNew}></i>{/if}
      {#if w.state === 'queued' && w.place}<span class="pn">{t.worksPlace(w.place)}</span>{/if}
      {#if !on}{#if pics.length}{#if big !== w.id}<span class="mini"><Copertina files={pics.slice(0, 3)} {run} small /></span>{/if}{:else if fileIcon(w)}{@render icon(fileIcon(w)!)}{/if}{/if}
    </button>
    {#if on}
      <!-- L'ultimo consegnato per primo: di solito è quello da guardare. Le immagini si vedono, i documenti restano tasti. -->
      {@const l = filesOf(w, files[w.id])}
      <div class="d" data-testid="lavoro-dettaglio">
        {#if mine(w) && waitsFor(w)}<p class="ask" data-testid="lavoro-attesa">{waitsFor(w)}</p>{/if}
        {#if w.text?.trim()}<p>{w.text}</p>{/if}
        {#if l.pics.length}<div class="mm">{#each l.pics as x (x.id)}<Miniatura file={x} {run} onOpen={() => onFile(x.id)} />{/each}</div>{/if}
        <div class="k">
          {#each l.docs as x (x.id)}<button class="pill" type="button" data-testid="lavoro-file-{x.id}" onclick={() => onFile(x.id)}>{@render icon(kindOf(x.kind))}{fileName(x)}{#if x.seen === false}<i class="dot" role="img" aria-label={t.worksNew}></i>{/if}</button>{/each}
          {#if l.more}<button class="pill" type="button" onclick={() => (files = { ...files, [w.id]: true })}>{t.worksMoreFiles(l.more)}</button>{/if}
          {#if w.chat_at && onChat}<button class="pill" type="button" data-testid="lavoro-chat" onclick={() => onChat?.(w.chat_at!)}><svg class="fi" viewBox="0 0 24 24" aria-hidden="true"><path d="M20 12a8 8 0 0 1-11.6 7.1L4 20l1-4.2A8 8 0 1 1 20 12z" /></svg>{t.worksChat}</button>{/if}
        </div>
      </div>
    {/if}
  </li>
{/snippet}

{#snippet list(area: string | null, from: (string | null)[], big: string | null)}
  {@const r = rows(page, area, older[area ?? ''])}
  {@const o = r.older ? 1 : 0}
  <ol class="l">
    <!-- `fold` falso: i più vecchi non sono nella risposta del PC, la riga dice solo quanti sono. -->
    {#if r.older}<li class="w old" class:g={r.works[0] && stopOf(r.works[0]) !== 'p'} class:u={r.works.length}><i class="s f" style:view-transition-name={from[0] ?? null} style:view-transition-class={from[0] ? 'lv-stop' : null}></i>
      <button class="r older" class:still={!r.fold} type="button" disabled={!r.fold} onclick={() => (older = { ...older, [area ?? '']: true })}>{t.worksOlder(r.older, r.from ? t.worksFrom(dm(r.from)) : null)}</button></li>{/if}
    {#each r.works as w, i (w.id)}{@render row(w, r.works[i + 1], from[i + o] ?? null, big)}{/each}
  </ol>
{/snippet}

{#snippet tile(a: string, box: boolean)}
  {@const on = open === a}
  {@const c = box ? covers(page, a) : []}
  {@const s = shut(a, box)}
  {@const p = moving?.includes(a) ? pairs(a, box) : { shut: [], list: [] }}
  {@const fresh = unseenArea(page, a)}
  {@const shown = cover[a] ?? c[0]?.file.id}
  <div class="a" class:casella={box} class:on style:view-transition-name={vn('a', a)} style:view-transition-class={vn('a', a) ? (moving?.includes(a) ? 'lv-a lv-su' : 'lv-a') : null} data-testid="area-{a}">
    {#if c.length}
      <!-- Chiusa apre l'area, come il nome; aperta apre il file nel visore. -->
      <button class="q" type="button" tabindex={on ? 0 : -1} aria-hidden={on ? undefined : 'true'} aria-label={on ? t.worksKind[kindOf(c.find(x => x.file.id === shown)?.file.kind ?? 'image')] : undefined} data-testid="copertina-{a}" onclick={() => (on ? onFile(shown) : toggle(a))}>
        <span class="qi" style:view-transition-name={vn('cop', a)} style:view-transition-class={vn('cop', a) ? 'lv-cop' : null}><Copertina files={c.map(x => x.file)} {run} big={on} onShown={(f) => { if (cover[a] !== f.id) cover[a] = f.id }} /></span>
        {#if fresh && !on}<i class="nuovo"></i>{/if}
      </button>
    {/if}
    <button class="t" type="button" aria-expanded={on} aria-label={[a, ...quanti(s.x, stillN(page, a, still)), fresh ? t.worksNew : ''].filter(Boolean).join(', ')} onclick={() => toggle(a)}>
      <span class="tn"><b style:view-transition-name={vn('n', a)} style:view-transition-class={vn('n', a) ? 'lv-n' : null}>{a}</b>{#if !box || on}{@render arrow()}{/if}{#if fresh && !on && !c.length}<i class="dot"></i>{/if}</span>
      {#if !on}<span class="ln"><Fermate line={s.line} step={box ? STEP : ROW_STEP} names={p.shut} />{#if !box && s.say.length}<span class="et">{@render say(s.say)}</span>{/if}</span>
        {#if box && s.say.length}<span class="et">{@render say(s.say)}</span>{/if}{/if}
    </button>
    {#if on}<div class="li">{@render list(a, p.list, c.find(x => x.file.id === shown)?.work ?? null)}</div>{/if}
  </div>
{/snippet}

<!-- svelte-ignore a11y_no_static_element_interactions -->
<div class="lv lavori-vista" class:largo={W >= 640} data-rows data-testid="lavori-aree" bind:this={lv} bind:clientWidth={width} onpointerdowncapture={skip}>
  {#if top.now}
    <button class="ora" class:img={hero.length} type="button" data-testid="lavori-ora" onclick={heroGo}>
      {#if hero.length}<span class="oi"><Copertina files={hero} {run} big /></span>{:else}<i class="anello" class:v={top.now.checking} aria-hidden="true"></i>{/if}
      <span class="ot"><b>{top.now.short}</b><span class="busy">{top.now.checking ? t.worksChecking(daQuando(top.now.checking, now)) : top.now.since ? t.worksGoingSince(daQuando(top.now.since, now)) : t.worksGoing}</span></span>
    </button>
  {/if}
  {#if top.next.length}<p class="poi" data-testid="lavori-poi">{t.worksThen} <em>{top.next[0].short}</em>{#if all.queue > 1}{' '}{t.worksOthers(all.queue - 1)}{/if}</p>{/if}
  {#if kind === 'areas' || kind === 'flat'}
    <p class="tot" data-testid="lavori-totale">{t.worksTotal(all.done, all.total)}</p>
    {#if kind === 'flat'}<div class="solo">{@render list(null, [], null)}</div>
    {:else}
      {#if cells.length}<div class="gri" style:grid-template-columns="repeat({cols}, minmax(0, 1fr))">{#each cells as a (a)}{@render tile(a, true)}{/each}</div>{/if}
      {#each see.rows as a (a)}{@render tile(a, false)}{/each}
      {#if see.over.length}
        <div class="fin" data-testid="lavori-finite" style:view-transition-name={moving ? 'lv-fin' : null} style:view-transition-class={moving ? 'lv-a' : null}>
          {#each see.over as a (a)}<button type="button" aria-expanded={open === a} data-testid="finita-{a}" onclick={() => toggle(a)}><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 6 9 17l-5-5" /></svg><b>{a}</b><span>{tally(page, a).done}</span>{#if unseenArea(page, a)}<i class="dot" role="img" aria-label={t.worksNew}></i>{/if}</button>{/each}
        </div>
        {#if open && see.over.includes(open)}<div class="af" data-testid="area-{open}" style:view-transition-name={moving ? 'lv-af' : null} style:view-transition-class={moving ? 'lv-a' : null}>{@render list(open, [], null)}</div>{/if}
      {/if}
    {/if}
  {:else}<p class="none">{t.worksNone}</p>{/if}
  {#if page.files_total}<button class="tutti" type="button" data-testid="lavori-tutti-i-file" style:view-transition-name={moving ? 'lv-tutti' : null} style:view-transition-class={moving ? 'lv-a' : null} onclick={onAll}><b>{t.worksFiles}</b><span>{page.files_total}</span><svg class="c" viewBox="0 0 24 24" aria-hidden="true"><path d="M10 7l5 5-5 5" /></svg></button>{/if}
</div>

<style>
  .lv { position: relative; --grigio: color-mix(in srgb, var(--tx3) 40%, var(--bg)); }
  button { font: inherit; text-align: left; color: inherit; background: none; border: 0; padding: 0; cursor: pointer; }
  button:disabled { cursor: default; }
  button:focus-visible { outline: 2px solid var(--tx2); outline-offset: 2px; border-radius: 10px; }
  .busy { color: var(--busy); }
  .wait { color: var(--wait); }
  .bad { color: var(--red); }

  /* Il lavoro in corso. L'immagine a destra, sfumata sul fondo: il suo bordo sinistro non si vede. */
  .ora { position: relative; display: block; width: 100%; margin: 2px 0 0; border-radius: 18px; background: var(--s2); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--tx) 7%, transparent); }
  .ora .ot { display: block; padding: 14px 16px 14px 44px; }
  .ora b { display: block; font: 600 24px/27px var(--display); color: var(--tx); text-wrap: balance; overflow-wrap: anywhere; }
  .ora .busy { font-size: 14.5px; line-height: 19px; }
  .anello { position: absolute; left: 16px; top: 19px; width: 17px; height: 17px; border: 2.5px solid var(--busy); border-radius: 50%; background: radial-gradient(circle, var(--busy) 0 2.7px, transparent 3.2px); }
  .anello.v { background: none; }
  .anello.v::after, .s.v::after { content: ''; position: absolute; left: 3.7px; top: 1.3px; width: 4px; height: 7px; border: solid var(--busy); border-width: 0 2.1px 2.1px 0; transform: rotate(42deg); }
  .img { display: flex; align-items: flex-end; min-height: 114px; overflow: hidden; background: var(--bg); box-shadow: none; }
  .img .ot { position: relative; z-index: 1; width: 54%; padding: 13px 0 13px 16px; }
  .oi { position: absolute; top: 0; bottom: 0; right: 0; width: 74%; --taglio: 60% 20%; }
  .oi::after { content: ''; position: absolute; inset: 0 0 0 -1px; background: linear-gradient(90deg, var(--bg) 4%, color-mix(in srgb, var(--bg) 88%, transparent) 26%, color-mix(in srgb, var(--bg) 62%, transparent) 44%, color-mix(in srgb, var(--bg) 14%, transparent) 66%, transparent 82%); }
  .img::after { content: ''; position: absolute; inset: 0; z-index: 1; border-radius: inherit; box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--tx) 10%, transparent); }
  .poi { margin: 0; padding: 8px 2px 0; font-size: 15px; line-height: 20px; color: var(--tx2); }
  .poi em { font-style: normal; color: var(--tx); }
  .tot { margin: 11px 0 7px; font: 500 15px/20px var(--sans); color: var(--tx); }

  /* La griglia: le caselle in alto, mai stirate; la misura della copertina non dipende dall'immagine. */
  .gri { display: grid; gap: 12px; align-items: start; margin-bottom: 12px; }
  /* Non «box»: la chat della master colora ogni .box che contiene (app-lavori-riquadro-master-28-12). */
  .a.casella { min-width: 0; }
  .a.casella.on { grid-column: 1 / -1; }
  .q { position: relative; display: block; width: 100%; }
  .qi { position: relative; display: block; aspect-ratio: 186 / 88; border-radius: 12px; overflow: hidden; }
  .on .qi { aspect-ratio: 384 / 160; border-radius: 14px; }
  .nuovo { position: absolute; top: -4px; right: -4px; width: 13px; height: 13px; border-radius: 50%; background: var(--wait); border: 2.5px solid var(--bg); }
  .t { display: block; width: 100%; }
  .casella .t { padding-top: 7px; }
  .tn { display: flex; align-items: center; gap: 9px; }
  .t b { font: 600 18px/22px var(--display); color: var(--tx); overflow-wrap: anywhere; }
  .on .t b { font-size: 20px; line-height: 24px; }
  .fr { width: 11px; height: 7px; flex: none; fill: var(--tx3); }
  .on .fr { transform: rotate(180deg); }
  .casella.on .t { min-height: 44px; padding: 9px 4px 6px 0; }
  .casella.on .tn { justify-content: space-between; }
  .ln { display: flex; align-items: center; gap: 6px; margin-top: 3px; }
  .et { font: 400 14px/18px var(--sans); color: var(--tx2); white-space: nowrap; }
  .casella .t > .et { display: block; margin-top: 2px; }
  /* Senza immagini: una riga. */
  .a:not(.casella) { border-top: 1px solid var(--line); }
  .a:not(.casella) .t { min-height: 62px; padding: 9px 0; }
  .a:not(.casella).on .t { min-height: 44px; }
  .a:not(.casella) .ln { margin-top: 5px; }

  /* L'elenco: la linea in verticale, una fermata per lavoro. */
  .l { margin: 0; padding: 6px 0 4px; list-style: none; }
  .solo { padding: 0 0 6px; }
  .w { position: relative; padding-left: 32px; }
  .w.u::before { content: ''; position: absolute; left: 9px; top: 11px; bottom: -11px; width: 2px; background: var(--grigio); }
  .w.g::before { left: 8.75px; width: 2.5px; background: var(--good); }
  .s { position: absolute; left: 10px; top: 11px; z-index: 1; width: 8.5px; height: 8.5px; margin: -4.25px 0 0 -4.25px; border-radius: 50%; }
  .s.f { background: var(--good); }
  .s.x { background: var(--red); }
  .s.m { background: var(--wait); }
  .s.p { border: 1.75px solid var(--tx3); background: var(--bg); }
  .s.c { width: 17px; height: 17px; margin: -8.5px 0 0 -8.5px; border: 2.4px solid var(--busy); background: radial-gradient(circle, var(--busy) 0 2.7px, var(--bg) 3.2px); }
  .s.h { width: 17px; height: 17px; margin: -8.5px 0 0 -8.5px; border: 2.4px solid var(--tx3); background: radial-gradient(circle, var(--tx3) 0 2.7px, var(--bg) 3.2px); }
  .s.v { width: 17px; height: 17px; margin: -8.5px 0 0 -8.5px; border: 2.4px solid var(--busy); background: var(--bg); }
  .v .n small { color: var(--busy); }
  .luna { width: 13px; height: 13px; margin-right: 4px; vertical-align: -2px; fill: var(--tx2); }
  .r { display: flex; align-items: flex-start; gap: 12px; width: 100%; min-height: 46px; padding: 0 0 8px; }
  .r:disabled { min-height: 34px; }
  .n { flex: 1; min-width: 0; }
  .n b { display: block; font: 400 16px/21px var(--sans); color: var(--tx); overflow-wrap: anywhere; }
  .n small { display: block; font: 400 13.5px/17px var(--sans); color: var(--tx2); overflow-wrap: anywhere; }
  .c .n small { color: var(--busy); }
  .m .n small { color: var(--wait); }
  .x .n small { color: var(--red); }
  .p .n b { color: color-mix(in srgb, var(--tx) 78%, var(--bg)); }
  .pn { flex: none; font: 400 14px/21px var(--mono); color: var(--tx3); }
  .older { min-height: 44px; padding: 0 0 10px; font: 600 15px/21px var(--display); color: var(--busy); }
  .older.still { min-height: 34px; color: var(--tx2); }
  .mini { position: relative; flex: none; width: 74px; aspect-ratio: 118 / 74; border-radius: 8px; }
  .fi { width: 19px; height: 19px; flex: none; fill: none; stroke: var(--tx2); color: var(--tx2); stroke-width: 1.7; stroke-linecap: round; stroke-linejoin: round; }
  .r > .fi { margin-top: 1px; }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--wait); flex: none; }
  .r > .dot { margin-top: 7px; }
  .d { margin: 0 0 10px; }
  .d p { margin: 0 0 8px; font-size: 14.5px; line-height: 20px; color: var(--tx2); overflow-wrap: anywhere; }
  .d .ask { color: var(--tx); }
  /* Due per riga anche a 320 px, quante ne entrano sul largo. */
  .mm { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(118px, calc(50% - 4px)), 1fr)); gap: 8px; margin: 0 0 8px; }
  .k { display: flex; flex-wrap: wrap; gap: 8px; }
  .k:empty { display: none; }
  .pill { display: inline-flex; align-items: center; gap: 7px; min-height: 44px; padding: 0 14px 0 12px; border-radius: 22px; background: var(--s3); color: var(--tx); font-size: 14px; }

  .fin { display: flex; flex-wrap: wrap; gap: 0 22px; padding: 4px 0; border-top: 1px solid var(--line); }
  .fin button { display: flex; align-items: center; gap: 7px; min-height: 44px; }
  .fin svg { width: 17px; height: 17px; fill: none; stroke: var(--good); stroke-width: 2.4; stroke-linecap: round; stroke-linejoin: round; }
  .fin b { font: 600 17px/22px var(--display); color: var(--tx); }
  .fin span { font: 400 14px var(--mono); color: var(--tx2); }
  .tutti { display: flex; align-items: center; gap: 8px; width: 100%; min-height: 52px; border-top: 1px solid var(--line); }
  .tutti b { flex: 1; font: 600 16px/20px var(--display); color: var(--tx); }
  .tutti span { font: 400 14px var(--mono); color: var(--tx2); }
  .tutti .c { width: 20px; height: 20px; flex: none; margin-right: -4px; fill: none; stroke: var(--tx2); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .none { margin: 8px 14px; color: var(--tx2); }

  /* Largo (una colonna del PC, il tablet): la copertina a sinistra e l'elenco a destra. */
  .largo .img { min-height: 150px; }
  .largo .oi { width: min(60%, 440px); }
  .largo .casella.on { display: grid; grid-template-columns: minmax(0, 2fr) minmax(0, 3fr); grid-template-rows: auto 1fr; gap: 0 20px; padding: 14px 0; border-top: 1px solid var(--line); }
  .largo .casella.on:not(:last-child) { border-bottom: 1px solid var(--line); }
  .largo .casella.on .t { align-self: start; }
  .largo .casella.on .li { grid-column: 2; grid-row: 1 / span 2; }
  .largo .casella.on .l { padding-top: 0; }
</style>
