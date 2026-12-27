<script lang="ts">
  import { untrack } from 'svelte'
  import type { CmdResult, Work, WorkFile, WorksPage } from './contract'
  import { kindOf } from './guardare'
  import { midnight } from './kpi'
  import { fileIcon, filesOf, firstOpen, head, mine, mode, rows, tally, unseenArea, unseenWork, when, type Tally } from './lavoriAree'
  import { t } from './t'
  import LavoriBarra from './LavoriBarra.svelte'
  import LavoriSegno from './LavoriSegno.svelte'
  import Miniatura from './Miniatura.svelte'
  import type { newCmd } from './transport'
  import { daQuando, giorno as dm, ora as hm, quanti } from './lavoriTesti'
  // app-lavori-per-aree-27-12 (Franz 27/12 17:08, «Unire tutto»; disegni 1 e 2 di 2026-12-27-lavori-per-aree): i lavori della sessione al
  // posto dei Risultati. In alto Ora e Poi, una riga per area con la barra, l'area aperta in ordine di tempo, in fondo Tutti i file. Le
  // regole in lavoriAree.ts, uguali sul telefono (LavoriAree.kt). Colori solo per lo stato; niente testi tagliati.
  let { page, now, asked = null, run = null, openWork = null, onFile, onAll, onChat }: {
    page: WorksPage; now: number
    /** L'area toccata nella scheda della lista: si apre quella. */
    asked?: string | null
    /** Per le miniature di un lavoro aperto (op `thumb`); `openWork`, solo per le prove: il lavoro già aperto. */
    run?: ((c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>) | null; openWork?: string | null
    onFile: (id: string) => void; onAll: () => void
    /** «Apri in chat»: il momento della chat a cui andare; null = la sessione non sa ancora saltarci. */
    onChat: ((at: number) => void) | null
  } = $props()
  const kind = $derived(mode(page))
  const day = $derived(midnight(now))
  const top = $derived(head(page))
  // Aperta all'inizio quella chiesta, o quella del lavoro in corso; poi decide la persona, e una risposta nuova non le chiude niente.
  let open = $state<string | null>(untrack(() => firstOpen(page, asked)))
  $effect(() => { const a = asked; if (a) untrack(() => { open = firstOpen(page, a) }) })
  let all = $state<Record<string, boolean>>({})
  let work = $state<string | null>(untrack(() => openWork))
  let files = $state<Record<string, boolean>>({})
  function left(w: Work): string {
    const x = when(w, day)
    return x.kind === 'time' ? hm(x.value) : x.kind === 'day' ? dm(x.value) : x.kind === 'place' ? t.worksPlace(x.value) : ''
  }
  /** Chi aspetta altro dice la condizione: la data accanto al nome, un fatto esterno sotto. */
  const from = (w: Work) => (w.state === 'waiting' && !mine(w) && w.waits?.until ? t.worksFrom(dm(w.waits.until)) : null)
  const waitsFor = (w: Work) => (w.state === 'waiting' ? w.waits?.text?.trim() || null : null)
  /** Quello che aspetta te porta le istruzioni della prova, anche 200 caratteri: stanno nel dettaglio, la riga resta una riga. */
  const why = (w: Work) => (mine(w) ? null : waitsFor(w))
  const more = (w: Work) => !!(w.text?.trim() || (mine(w) && waitsFor(w)) || w.files?.length || (w.chat_at && onChat))
  const fileName = (f: WorkFile) => t.worksKind[kindOf(f.kind)]
</script>

{#snippet tot(x: Tally)}<span class="q">{#each quanti(x) as p, i (i)}{#if i}{' · '}{/if}<span class="qp">{p}</span>{/each}</span>{/snippet}

{#snippet icon(k: string)}
  <svg class="fi" viewBox="0 0 24 24" aria-hidden="true">{#if k === 'video'}<rect x="3" y="5" width="18" height="14" rx="2.5" /><path d="M10 9.2v5.6l4.8-2.8z" fill="currentColor" />
    {:else if k === 'image' || k === 'mockup'}<path d="M4 5h16v14H4zM4 15l4.5-4.5 4 4 2.5-2.5L20 17M15.5 9.5h.01" />{:else}<path d="M6 3.5h8l4 4V20.5H6z" /><path d="M14 3.5v4h4M9 12h6M9 16h6" />{/if}</svg>
{/snippet}

{#snippet row(w: Work)}
  {@const on = work === w.id}
  {@const f = fileIcon(w)}
  <div class="w {w.state}" data-testid="lavoro-{w.id}">
    <button class="r" type="button" disabled={!more(w)} aria-expanded={more(w) ? on : undefined} onclick={() => (work = on ? null : w.id)}>
      <span class="when">{left(w)}</span><LavoriSegno {w} />
      <span class="n">{w.short}{#if why(w)}<small>{why(w)}</small>{/if}</span>
      {#if unseenWork(w)}<i class="dot" role="img" aria-label={t.worksNew}></i>{/if}
      {#if w.state === 'now'}<span class="s busy">{t.worksGoing}</span>{:else if mine(w)}<span class="s wait">{t.worksYou}</span>{:else if w.state === 'failed'}<span class="s bad">{t.worksFailed}</span>{:else if from(w)}<span class="s">{from(w)}</span>{/if}
      {#if f}{@render icon(f)}{/if}
    </button>
    {#if on}
      <!-- L'ultimo consegnato per primo: di solito è quello da guardare. Le immagini si vedono, i documenti restano tasti. -->
      {@const l = filesOf(w, files[w.id])}
      <div class="d" data-testid="lavoro-dettaglio">
        {#if mine(w) && waitsFor(w)}<p class="ask" data-testid="lavoro-attesa">{waitsFor(w)}</p>{/if}
        {#if w.text?.trim()}<p>{w.text}</p>{/if}
        {#if l.pics.length}<div class="m">{#each l.pics as x (x.id)}<Miniatura file={x} {run} onOpen={() => onFile(x.id)} />{/each}</div>{/if}
        <div class="k">
          {#each l.docs as x (x.id)}<button class="pill" type="button" data-testid="lavoro-file-{x.id}" onclick={() => onFile(x.id)}>{@render icon(kindOf(x.kind))}{fileName(x)}{#if x.seen === false}<i class="dot" role="img" aria-label={t.worksNew}></i>{/if}</button>{/each}
          {#if l.more}<button class="pill" type="button" onclick={() => (files = { ...files, [w.id]: true })}>{t.worksMoreFiles(l.more)}</button>{/if}
          {#if w.chat_at && onChat}<button class="pill" type="button" data-testid="lavoro-chat" onclick={() => onChat?.(w.chat_at!)}><svg class="fi" viewBox="0 0 24 24" aria-hidden="true"><path d="M20 12a8 8 0 0 1-11.6 7.1L4 20l1-4.2A8 8 0 1 1 20 12z" /></svg>{t.worksChat}</button>{/if}
        </div>
      </div>
    {/if}
  </div>
{/snippet}

{#snippet list(area: string | null)}
  {@const r = rows(page, area, all[area ?? ''])}
  <div class="l">
    <!-- `fold` falso: i più vecchi non sono nella risposta del PC, la riga dice solo quanti sono. -->
    {#if r.older}<button class="r older" class:still={!r.fold} type="button" disabled={!r.fold} onclick={() => (all = { ...all, [area ?? '']: true })}><span class="when"></span><span class="sp"></span><span class="n">{t.worksOlder(r.older, r.from ? t.worksFrom(dm(r.from)) : null)}</span></button>{/if}
    {#each r.works as w (w.id)}{@render row(w)}{/each}
  </div>
{/snippet}

<div class="lv" data-rows data-testid="lavori-aree">
  {#if top.now || top.next.length}
    <section class="ora" data-testid="lavori-ora">
      {#if top.now}<h4>{t.kNow}{#if top.now.since}<small>{daQuando(top.now.since, now)}</small>{/if}</h4>
        <div class="g"><b>{top.now.short}</b><span>{t.worksGoing}</span></div>{/if}
      {#if top.next.length}<p>{t.worksThen} {#each top.next as w, i (w.id)}{#if i}{', '}{/if}<em>{w.short}</em>{/each}</p>{/if}
    </section>
  {/if}
  {#if kind === 'areas' || kind === 'flat'}
    <div class="tot" data-testid="lavori-totale"><b>{t.worksAll}</b>{@render tot(tally(page, null))}</div>
    <div class="box">
      {#if kind === 'flat'}<div class="a">{@render list(null)}</div>
      {:else}
        {#each page.areas ?? [] as a (a.name)}
          {@const x = tally(page, a.name)}
          {@const on = open === a.name}
          <div class="a" data-testid="area-{a.name}">
            <button class="t" type="button" aria-expanded={on} onclick={() => (open = on ? null : a.name)}>
              <span class="h"><span class="hn"><b>{a.name}{#if !on && unseenArea(page, a.name)}<i class="dot" role="img" aria-label={t.worksNew}></i>{/if}</b>{@render tot(x)}</span><svg class="c" class:on viewBox="0 0 24 24" aria-hidden="true"><path d="M7 10l5 5 5-5" /></svg></span>
              <LavoriBarra {x} />
            </button>
            {#if on}{@render list(a.name)}{/if}
          </div>
        {/each}
      {/if}
    </div>
  {:else}<p class="none">{t.worksNone}</p>{/if}
  {#if page.files_total}<button class="tutti" type="button" data-testid="lavori-tutti-i-file" onclick={onAll}><b>{t.worksFiles}</b><span>{page.files_total}</span><svg class="c" viewBox="0 0 24 24" aria-hidden="true"><path d="M10 7l5 5-5 5" /></svg></button>{/if}
</div>

<style>
  button { font: inherit; text-align: left; color: inherit; background: none; border: 0; }
  button:focus-visible { outline: 2px solid var(--tx2); outline-offset: -2px; border-radius: 10px; }
  .ora { padding: 12px 14px 14px; background: var(--s1); border: 1px solid var(--line); border-radius: 14px; margin: 0 0 14px; }
  .ora h4 { display: flex; justify-content: space-between; gap: 10px; margin: 0 0 6px; font: 500 12px/16px var(--mono); letter-spacing: .08em; text-transform: uppercase; color: var(--tx3); }
  .ora h4 small { font: 400 12px/16px var(--mono); letter-spacing: 0; text-transform: none; }
  .g { display: flex; align-items: baseline; justify-content: space-between; gap: 10px; }
  .g b { min-width: 0; font: 600 17px/22px var(--display); color: var(--tx); }
  .g span { flex: none; font-size: 14px; color: var(--busy); }
  .ora p { margin: 6px 0 0; font-size: 15px; line-height: 21px; color: var(--tx2); }
  .ora p:first-child { margin-top: 0; }
  .ora em { font-style: normal; color: var(--tx); }
  .tot { display: flex; flex-wrap: wrap; align-items: baseline; justify-content: space-between; gap: 0 10px; padding: 0 14px 8px; }
  .tot b { font: 600 15px/20px var(--display); color: var(--tx); }
  .q { font: 400 12.5px/18px var(--mono); word-spacing: -2px; color: var(--tx2); }
  .qp { white-space: nowrap; }
  .box { background: var(--s1); border: 1px solid var(--line); border-radius: 14px; overflow: hidden; }
  .a { border-top: 1px solid var(--line); }
  .a:first-child { border-top: 0; }
  .t { display: block; width: 100%; padding: 11px 14px 12px; cursor: pointer; }
  .h { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
  /* Il nome e i conteggi su una riga; se non ci stanno, i conteggi vanno sotto interi, mai spezzati a metà. */
  .hn { flex: 1; min-width: 0; display: flex; flex-wrap: wrap; align-items: baseline; justify-content: space-between; gap: 0 10px; }
  .h b { display: inline-flex; align-items: center; gap: 8px; font: 600 17px/22px var(--display); color: var(--tx); }
  .c { width: 20px; height: 20px; flex: none; margin-right: -4px; fill: none; stroke: var(--tx2); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .c.on { transform: rotate(180deg); }
  .l { padding: 0 14px 12px; }
  .a > .l:first-child { padding-top: 6px; padding-bottom: 6px; }
  .r { display: flex; align-items: center; gap: 10px; width: 100%; min-height: 44px; padding: 4px 0; color: var(--tx); cursor: pointer; }
  .r:disabled { cursor: default; }
  .when { width: 42px; flex: none; font: 400 13px var(--mono); color: var(--tx2); }
  .n { flex: 1; min-width: 0; font-size: 15.5px; line-height: 20px; overflow-wrap: anywhere; }
  .n small { display: block; font-size: 13.5px; line-height: 18px; color: var(--tx2); }
  .queued .n, .waiting .n { color: var(--tx2); }
  .older .n { color: var(--busy); font: 600 15px/20px var(--display); }
  .older.still .n { color: var(--tx2); }
  .sp { width: 18px; flex: none; }
  .s { flex: none; font-size: 14px; color: var(--tx2); }
  .s.busy { color: var(--busy); }
  .s.wait { color: var(--wait); }
  .s.bad { color: var(--red); }
  .fi { width: 19px; height: 19px; flex: none; fill: none; stroke: var(--tx2); color: var(--tx2); stroke-width: 1.7; stroke-linecap: round; stroke-linejoin: round; }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--wait); flex: none; }
  .d { margin: 0 0 6px 80px; }
  .d p { margin: 0 0 8px; font-size: 14.5px; line-height: 20px; color: var(--tx2); overflow-wrap: anywhere; }
  .d .ask { color: var(--tx); }
  /* Due per riga anche a 320 px, quante ne entrano sul largo. */
  .m { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(118px, calc(50% - 4px)), 1fr)); gap: 8px; margin: 0 0 8px; }
  .k { display: flex; flex-wrap: wrap; gap: 8px; }
  .k:empty { display: none; }
  .pill { display: inline-flex; align-items: center; gap: 7px; min-height: 44px; padding: 0 14px 0 12px; border-radius: 22px; background: var(--s3); color: var(--tx); font-size: 14px; cursor: pointer; }
  .tutti { display: flex; align-items: center; gap: 8px; width: 100%; min-height: 48px; padding: 4px 14px 0; cursor: pointer; }
  .tutti b { flex: 1; font: 600 15px/20px var(--display); color: var(--tx); }
  .tutti span { font: 400 12.5px var(--mono); color: var(--tx2); }
  .none { margin: 8px 14px; color: var(--tx2); }
</style>
