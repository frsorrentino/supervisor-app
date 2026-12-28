<script lang="ts">
  import type { CmdResult, State, Work, WorksAll } from './contract'
  import { entra, entraPrima, insieme, left, lungo, next, oldest, parole, past, sessione, type Riga } from './insieme'
  import { midnight } from './kpi'
  import { picsOf } from './lavoriAree'
  import { daQuando, largo, ora } from './lavoriTesti'
  import { t } from './t'
  import type { newCmd } from './transport'
  import Copertina from './Copertina.svelte'
  import Linea from './Linea.svelte'
  import LongText from './LongText.svelte'
  // La pagina «Lavori» della home (app-lavori-insieme-28-12, scelta di Franz del 28/12 13:09: «Foto accanto»; disegni in
  // 2026-12-28-lavori-insieme): la stessa cosa della vista di sessione, ma d'insieme. In alto chi lavora adesso; poi una riga per sessione con la
  // sua immagine, i fatti di oggi e quello che resta ai due lati della stessa barra; le ferme chiuse in una riga; Stanotte, i fatti di oggi, ieri.
  // Le regole in insieme.ts, uguali sul telefono (Insieme.kt). Colori solo per lo stato; niente testi tagliati.
  let { page, st, now, run, openRest = false, openNight = false, onSession, onDays, onNight, onAddNight, onRemoveNight }: {
    page: WorksAll; st: State; now: number
    /** Per le immagini (op `thumb`). `openRest` e `openNight`, solo per le prove: le due righe già aperte. */
    run: ((c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>) | null; openRest?: boolean; openNight?: boolean
    /** `name` come nello stato, `session` come nel registro. */
    onSession: (name: string, session: string) => void; onDays: () => void
    onNight: () => void; onAddNight: () => void; onRemoveNight: (id: string) => void
  } = $props()
  const day = $derived(midnight(now))
  const standby = $derived(new Set((st.commitments ?? []).filter(c => c.paused?.waits === 'standby').map(c => c.task)))
  const all = $derived(insieme(page, n => sessione(st.sessions.find(s => s.name === n), now), standby, day))
  const da = (s: number) => daQuando(s, now)
  // svelte-ignore state_referenced_locally
  let rest = $state(openRest), older = $state(false), night = $state(openNight)

  // Le misure: l'immagine, poi a sinistra della barra il nome e i fatti, a destra la coda e le sue parole. La barra è una sola per tutte le righe.
  let width = $state(0)
  const W = $derived(width || 388)
  const wide = $derived(W >= 640)
  // Sotto i 340 px immagine e nome cedono posto alle parole a destra, che se no si spezzerebbero.
  const tight = $derived(W < 340)
  const FOTO = $derived(wide ? 164 : tight ? 80 : 117), SIN = $derived(wide ? 190 : tight ? 96 : 114), gap = $derived(wide ? 8.5 : 3.5)
  const destra = $derived(W - FOTO - SIN - Math.max(8, gap))

  /** Chi lavora adesso: con una sessione sola il suo lavoro ha l'immagine e sotto gli altri aperti; con più, una riga l'una. */
  const solo = $derived(all.busy.length === 1 ? all.busy[0] : null)
  const pics = (w: Work) => picsOf(w).slice(0, 3)
  const sinceOf = (w: Work) => (w.checking ? t.worksChecking(da(w.checking)) : w.since ? da(w.since) : t.worksGoing)

  type Parola = { k: string; text: string }
  const words = (r: Riga): Parola[] => parole(r).map(p => (p.k === 'mine' ? { k: 'wait', text: t.worksYouN(p.n) } : { k: '', text: p.k === 'still' ? t.worksStillN(p.n, p.since ? da(p.since) : null) : t.worksQueue(p.n) }))
  /** Le parole che stanno su una riga; se non ci stanno, le prime: chi aspetta te viene prima della coda. */
  // Le parole si rimisurano quando il carattere è arrivato: la prima volta è quello di riserva, più largo.
  let letters = $state(0)
  $effect(() => { void document.fonts?.load(`400 14px ${getComputedStyle(document.body).fontFamily}`).then(() => letters++, () => {}) })
  const fit = (l: Parola[], w: number): Parola[] => { void letters; let n = l.length; while (n > 1 && largo(l.slice(0, n).map(p => p.text).join(', ')) > w) n--; return l.slice(0, n) }
  const label = (r: Riga) => [r.name, r.today.length ? t.worksDoneToday(r.today.filter(w => w.state === 'done').length) : '', r.now.length ? t.worksGoingN(r.now.length) : '', ...words(r).map(p => p.text)].filter(Boolean).join(', ')
  const prima = (r: Riga) => entraPrima(past(r), r.cover ? SIN - 8 : wide ? 180 : 78, gap)
  /** Senza immagine il nome sta sulla riga dei fatti di oggi: si ferma prima. */
  const libero = (r: Riga) => (r.cover || !prima(r) ? 3 : Math.max(6, gap) + lungo(prima(r), gap) + 6)
  const what = (r: Riga) => (left(r) === 1 ? [...r.still, ...r.waits, ...r.queue][0].short : t.worksN(left(r)))
  const half = (r: Riga) => { const s = oldest(r.still); return s ? `${what(r)}, ${da(s)}` : what(r) }

  const LAST = 3
  const done = $derived(older || all.done.length <= LAST + 1 ? all.done : all.done.slice(-LAST))
  const hid = $derived(all.done.length - done.length)
  const jobs = $derived(st.night.items ?? [])
  const tonight = $derived([st.night.running ? t.worksNightNow(st.night.running) : '', st.night.queued ? t.worksQueue(st.night.queued) : ''].filter(Boolean).join(', ') || t.worksNightNone)
</script>

{#snippet arrow()}<svg class="fr" viewBox="0 0 11 7" aria-hidden="true"><path d="M.8.9h9.4L5.5 6.3z" /></svg>{/snippet}
{#snippet chevron()}<svg class="ch" viewBox="0 0 24 24" aria-hidden="true"><path d="M10 7l5 5-5 5" /></svg>{/snippet}

{#snippet quiet(title: string, l: Riga[], tail: (r: Riga) => string)}
  {#if l.length}
    <div class="gr">
      <h3>{title}</h3>
      {#each l as r (r.session)}<button type="button" data-testid="ferma-{r.name}" onclick={() => onSession(r.name, r.session)}><b>{r.name}</b><span>{tail(r)}</span></button>{/each}
    </div>
  {/if}
{/snippet}

<div class="cont"><div class="pg"><div class="ins" class:wide data-testid="lavori-insieme" bind:clientWidth={width}>
  {#if all.busy.length}
    <div class="adesso" class:molti={!solo} data-testid="insieme-adesso">
      {#each all.busy as r (r.session)}
        {@const w = r.now[0]}
        {@const h = solo ? pics(w) : []}
        <button class="ora" class:img={h.length} type="button" data-testid="adesso-{r.name}" onclick={() => onSession(r.name, r.session)}>
          {#if h.length}<span class="oi"><Copertina files={h} {run} big /></span>{:else}<i class="anello" class:v={w.checking} aria-hidden="true"></i>{/if}
          <span class="ot"><b>{w.short}</b><span class="busy">{r.name}, {sinceOf(w)}</span>{#if r.note}<span class="fa">{r.note}</span>{/if}</span>
        </button>
      {/each}
    </div>
    {#if solo && solo.now.length > 1}<p class="poi">{t.worksAlso} <em>{solo.now[1].short}</em>{#if solo.now.length > 2}{' '}{t.worksOthers(solo.now.length - 2)}{/if}</p>{/if}
  {/if}

  {#if all.rows.length}
    <div class="linee" style="--foto:{FOTO}px;--asse:{SIN}px" data-testid="insieme-linee">
      <p class="testa"><span>{t.worksDoneToday(all.count)}</span><span>{t.worksLeft(all.left)}</span></p>
      {#each all.rows as r (r.session)}
        <button class="rf" class:nuda={!r.cover} type="button" aria-label={label(r)} data-testid="insieme-{r.name}" onclick={() => onSession(r.name, r.session)}>
          {#if r.cover}<span class="fi"><Copertina files={[r.cover]} {run} /></span>{/if}
          <b style:padding-right="{libero(r)}px">{r.name}</b>
          <span class="lf"><Linea before={prima(r)} after={entra(next(r), destra, gap)} axis={SIN} {gap} /></span>
          <span class="et">{#each fit(words(r), W - FOTO - SIN - 9) as p, i (i)}{#if i}{', '}{/if}<span class={p.k}>{p.text}</span>{/each}</span>
        </button>
      {/each}
    </div>
  {:else if !all.rest.length && !all.done.length}<p class="none">{t.worksAllNone}</p>{/if}

  {#if all.rest.length}
    <button class="altre" type="button" aria-expanded={rest} data-testid="insieme-altre" onclick={() => (rest = !rest)}>{rest ? t.worksRestOpen : t.worksRest(all.rest.length)}{@render arrow()}</button>
    {#if rest}
      <div class="gruppi">
        {@render quiet(t.worksHalf, all.still, half)}
        {@render quiet(t.worksWaiting, all.waits, what)}
        {@render quiet(t.worksReady, all.ready, what)}
        {@render quiet(t.worksParked, all.parked, what)}
      </div>
    {/if}
  {/if}

  <div class="notte" data-testid="insieme-notte">
    <svg class="luna" viewBox="0 0 24 24" aria-hidden="true"><path d="M20.5 14.2A8.6 8.6 0 0 1 9.8 3.5a8.6 8.6 0 1 0 10.7 10.7z" /></svg>
    <!-- La coda si apre qui: «Togli» un lavoro della notte sta solo in questa pagina. -->
    {#if jobs.length}<button class="nt" type="button" aria-expanded={night} data-testid="notte-apri" onclick={() => (night = !night)}><b>{t.lavoriTonight}</b><span class="et">{tonight}</span>{@render arrow()}</button>
    {:else}<span class="nt"><b>{t.lavoriTonight}</b><span class="et">{tonight}</span></span>{/if}
    {#if st.night.items}<button class="tasto" type="button" data-testid="notte-aggiungi" onclick={onAddNight}>{t.regAdd}</button>{/if}
    {#if st.night.report}<button class="scorsa" type="button" data-testid="notte-scorsa" onclick={onNight}>{t.worksLastNight}{@render chevron()}</button>{/if}
    {#if night && jobs.length}
      <ul>
        {#each jobs as j (j.id)}<li><span class="jt"><b>{j.name}</b><LongText text={j.prompt} />{#if j.started}<span class="busy">{t.nightStarted}</span>{/if}</span><button class="togli" type="button" disabled={j.started != null} data-testid="notte-togli-{j.id}" onclick={() => onRemoveNight(j.id)}>{t.nightRemove}</button></li>{/each}
      </ul>
    {/if}
  </div>

  {#if all.done.length}
    <h2>{t.worksToday}</h2>
    <ol class="l" data-testid="insieme-fatti">
      {#if hid}<li class="w g"><i class="s"></i><button class="r older" type="button" onclick={() => (older = true)}>{t.worksEarlier(hid, all.done[0].w.at ? da(all.done[0].w.at) : null)}</button></li>{/if}
      {#each done as d, i (d.w.id)}
        {@const m = pics(d.w)}
        <li class="w" class:g={i < done.length - 1}><i class="s" class:x={d.w.state === 'failed'}></i>
          <button class="r" type="button" data-testid="fatto-{d.w.id}" onclick={() => onSession(d.name, d.session)}><span class="rn"><b>{d.w.short}</b><small>{d.name}, {d.w.state === 'failed' ? `${t.worksFailed}, ` : ''}{ora(d.w.at ?? 0)}</small></span>{#if m.length}<span class="mini"><Copertina files={m} {run} small /></span>{/if}</button></li>
      {/each}
    </ol>
  {/if}
  <button class="prima" class:sola={!all.done.length} type="button" data-testid="insieme-ieri" onclick={onDays}><b>{t.worksYesterday}</b><span>{page.yesterday ?? 0}</span>{@render chevron()}</button>
</div></div></div>

<style>
  .cont { container: lavori-insieme / inline-size; }
  .pg { max-width: 866px; margin-inline: auto; padding: 4px 12px 28px; }
  @container lavori-insieme (min-width: 640px) { .pg { padding: 6px 30px 40px; } }
  button { font: inherit; text-align: left; color: inherit; background: none; border: 0; padding: 0; cursor: pointer; }
  button:focus-visible { outline: 2px solid var(--tx2); outline-offset: 2px; border-radius: 10px; }
  .busy { color: var(--busy); }
  .wait { color: var(--wait); }
  .none { margin: 12px 0; color: var(--tx2); }
  .et { font: 400 14px/18px var(--sans); color: var(--tx2); }
  .fr { width: 11px; height: 7px; flex: none; fill: var(--tx3); }
  [aria-expanded='true'] > .fr { transform: rotate(180deg); }
  .ch { width: 20px; height: 20px; flex: none; margin-right: -4px; fill: none; stroke: var(--tx2); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }

  /* Chi lavora adesso: la stessa scheda della vista di sessione, con la sessione e quello che sta facendo. */
  .molti { border-radius: 18px; background: var(--s2); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--tx) 7%, transparent); }
  .ora { position: relative; display: block; width: 100%; border-radius: 18px; background: var(--s2); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--tx) 7%, transparent); }
  .ora .ot { display: block; padding: 14px 16px 14px 44px; }
  .ora b { display: block; font: 600 24px/27px var(--display); color: var(--tx); text-wrap: balance; overflow-wrap: anywhere; }
  .ora .busy, .fa { display: block; font-size: 14.5px; line-height: 19px; }
  .fa { margin-top: 5px; color: var(--tx2); text-wrap: pretty; overflow-wrap: anywhere; }
  .anello { position: absolute; left: 16px; top: 19px; width: 17px; height: 17px; border: 2.5px solid var(--busy); border-radius: 50%; background: radial-gradient(circle, var(--busy) 0 2.7px, transparent 3.2px); }
  .anello.v { background: none; }
  .anello.v::after { content: ''; position: absolute; left: 3.7px; top: 1.3px; width: 4px; height: 7px; border: solid var(--busy); border-width: 0 2.1px 2.1px 0; transform: rotate(42deg); }
  .molti .ora { background: none; box-shadow: none; border-radius: 0; }
  .molti .ora + .ora::before { content: ''; position: absolute; left: 44px; right: 16px; top: 0; height: 1px; background: color-mix(in srgb, var(--tx) 9%, transparent); }
  .molti .ora .ot { padding-block: 11px 12px; }
  .molti .ora b { font-size: 19px; line-height: 23px; }
  .molti .anello { top: 14px; }
  .wide .molti .ot { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 0 24px; }
  .wide .molti .fa { grid-column: 2; grid-row: 1 / span 2; margin-top: 2px; }
  .img { display: flex; align-items: flex-end; min-height: 114px; overflow: hidden; background: var(--bg); box-shadow: none; }
  .img .ot { position: relative; z-index: 1; width: 58%; padding: 13px 0 13px 16px; }
  .oi { position: absolute; inset: 0 0 0 auto; width: 74%; --taglio: 60% 20%; }
  .oi::after { content: ''; position: absolute; inset: 0 0 0 -1px; background: linear-gradient(90deg, var(--bg) 4%, color-mix(in srgb, var(--bg) 88%, transparent) 26%, color-mix(in srgb, var(--bg) 62%, transparent) 44%, color-mix(in srgb, var(--bg) 14%, transparent) 66%, transparent 82%); }
  .img::after { content: ''; position: absolute; inset: 0; z-index: 1; border-radius: inherit; box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--tx) 10%, transparent); }
  .poi { margin: 0; padding: 8px 2px 0; font-size: 15px; line-height: 20px; color: var(--tx2); }
  .poi em { font-style: normal; color: var(--tx); }

  /* Una riga per sessione, tutte sulla stessa barra: l'immagine, il nome sopra i fatti di oggi, le parole sotto la coda. */
  .linee { position: relative; margin-top: 16px; }
  .linee::before { content: ''; position: absolute; left: calc(var(--foto) + var(--asse)); top: 2px; bottom: 6px; width: 1px; margin-left: -.5px; background: color-mix(in srgb, var(--tx) 26%, var(--bg)); }
  .testa { display: grid; grid-template-columns: calc(var(--foto) + var(--asse)) 1fr; margin: 0 0 6px; font: 500 15px/20px var(--sans); color: var(--tx); }
  .testa span:first-child { padding-right: 9px; text-align: right; }
  .testa span:last-child { padding-left: 9px; }
  .rf { position: relative; display: grid; grid-template: 1fr auto auto auto 1fr / var(--foto) var(--asse) minmax(0, 1fr); align-items: center; width: 100%; padding: 7px 0; }
  .fi { position: relative; grid-area: 1 / 1 / -1 / 2; margin-right: 9px; aspect-ratio: 108 / 66; border-radius: 10px; overflow: hidden; }
  .wide .fi { margin-right: 16px; border-radius: 12px; }
  .rf b { grid-area: 2 / 2; font: 600 18px/21px var(--display); color: var(--tx); overflow-wrap: anywhere; }
  .lf { grid-area: 3 / 2 / auto / span 2; }
  .rf .et { grid-area: 4 / 3; padding-left: 9px; }
  .nuda { padding: 6px 0 8px; }
  .nuda b { grid-area: 3 / 1 / auto / span 2; }

  /* Le altre: chiuse in una riga; aperte dicono perché sono ferme. */
  .altre { display: flex; align-items: center; gap: 8px; min-height: 44px; margin-top: 4px; font: 600 15px/21px var(--display); color: var(--busy); }
  .gruppi { display: grid; gap: 14px 40px; padding: 2px 0 8px; }
  .wide .gruppi { grid-template-columns: 1fr 1fr; }
  .gr h3 { margin: 0 0 2px; font: 400 14px/20px var(--sans); color: var(--tx2); }
  .gr button { display: grid; grid-template-columns: auto minmax(0, 1fr); gap: 14px; align-items: baseline; width: 100%; min-height: 44px; padding: 6px 0; }
  .gr b { font: 600 16px/21px var(--display); color: var(--tx); }
  .gr button span { font: 400 14px/19px var(--sans); color: var(--tx2); text-align: right; overflow-wrap: anywhere; }

  /* La coda della notte e i giorni prima: una riga l'una, come «Tutti i file» nella vista di sessione. */
  .notte { display: flex; flex-wrap: wrap; align-items: center; gap: 0 9px; width: 100%; min-height: 56px; margin-top: 8px; border-block: 1px solid var(--line); }
  .luna { width: 18px; height: 18px; flex: none; fill: var(--tx2); }
  .nt { display: flex; align-items: center; gap: 9px; flex: 1; min-width: 0; min-height: 54px; }
  .nt b, .prima b { font: 600 18px/22px var(--display); color: var(--tx); }
  .nt .et { padding-top: 2px; }
  .tasto { min-height: 40px; padding: 0 16px; border-radius: 20px; background: var(--s3); font: 600 15px var(--display); color: var(--tx); }
  .scorsa { display: flex; align-items: center; gap: 2px; flex-basis: 100%; min-height: 44px; margin: -6px 0 2px; padding-left: 27px; font: 600 15px/21px var(--display); color: var(--busy); }
  .scorsa .ch { width: 18px; height: 18px; stroke: var(--busy); }
  .wide .scorsa { flex-basis: auto; order: 1; margin: 0 6px 0 0; padding: 0; }
  .wide .tasto { order: 2; }
  .notte ul { order: 3; flex-basis: 100%; margin: 0; padding: 0 0 8px 27px; list-style: none; }
  .notte li { display: flex; align-items: flex-start; gap: 12px; padding: 6px 0; }
  .jt { flex: 1; min-width: 0; font: 400 14px/19px var(--sans); color: var(--tx2); overflow-wrap: anywhere; }
  .jt b { display: block; font: 600 16px/21px var(--display); color: var(--tx); }
  .togli { min-width: 44px; min-height: 44px; font: 600 15px/21px var(--display); color: var(--busy); }
  .togli:disabled { color: var(--tx3); cursor: default; }
  .prima { display: flex; align-items: center; gap: 9px; width: 100%; min-height: 52px; margin-top: 6px; border-top: 1px solid var(--line); }
  /* Senza fatti di oggi la riga di «Stanotte» è già qui sopra. */
  .prima.sola { margin-top: 0; border-top: 0; }
  .prima b { flex: 1; font-size: 16px; }
  .prima span { font: 400 14px var(--mono); color: var(--tx2); }

  /* I lavori di oggi: la linea in verticale, com'è già nella vista di sessione. */
  h2 { margin: 16px 0 6px; font: 600 20px/24px var(--display); color: var(--tx); }
  .l { margin: 0; padding: 4px 0 8px; list-style: none; }
  .w { position: relative; padding-left: 32px; }
  .w.g::before { content: ''; position: absolute; left: 8.75px; top: 11px; bottom: -11px; width: 2.5px; background: var(--good); }
  .s { position: absolute; left: 10px; top: 11px; z-index: 1; width: 8.5px; height: 8.5px; margin: -4.25px 0 0 -4.25px; border-radius: 50%; background: var(--good); }
  .s.x { background: var(--red); }
  .r { display: flex; align-items: flex-start; gap: 12px; width: 100%; min-height: 48px; padding: 0 0 8px; }
  .rn { flex: 1; min-width: 0; }
  .rn b { display: block; font: 400 16px/21px var(--sans); color: var(--tx); overflow-wrap: anywhere; }
  .rn small { display: block; font: 400 13.5px/17px var(--sans); color: var(--tx2); overflow-wrap: anywhere; }
  .older { min-height: 40px; padding: 0 0 10px; font: 600 15px/21px var(--display); color: var(--busy); }
  .mini { position: relative; flex: none; width: 74px; aspect-ratio: 118 / 74; border-radius: 8px; }
</style>
