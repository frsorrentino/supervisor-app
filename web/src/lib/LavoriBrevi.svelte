<script lang="ts">
  import { untrack } from 'svelte'
  import type { CmdResult, Work } from './contract'
  import { midnight } from './kpi'
  import { mine, mode, recent, segni, slots, stillN, stops, tally, unseenArea, unseenWork, when } from './lavoriAree'
  import { giorno, ora, quanti } from './lavoriTesti'
  import { t } from './t'
  import { newCmd } from './transport'
  import { loadWorks, worksFailed, worksOf } from './worksStore.svelte'
  import Fermate from './Fermate.svelte'
  import LavoriSegno from './LavoriSegno.svelte'
  // app-lavori-per-aree-27-12, disegno 3: i lavori in breve nella scheda della lista, al posto di Prima e Risultati. Una riga per area con la
  // linea di fermate (app-lavori-aspetto-27-12) e «10 di 11»; sotto i sei lavori i tre più recenti. Un tocco apre la sessione su Lavori, con quell'area aperta.
  let { run, session, rev, now, still = false, onOpen }: { run: (c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>; session: string; rev: string; now: number; /** Nessuno ci sta lavorando: gli anelli grigi. */ still?: boolean; onOpen: (area: string | null) => void } = $props()
  const page = $derived(worksOf(session))
  $effect(() => { const r = rev; untrack(() => void loadWorks(run, session, r)) })
  const kind = $derived(page ? mode(page) : 'none')
  const day = $derived(midnight(now))
  const left = (w: Work) => { const x = when(w, day); return x.kind === 'time' ? ora(x.value) : x.kind === 'day' ? giorno(x.value) : x.kind === 'place' ? t.worksPlace(x.value) : '' }
  // Lo spazio della linea è lo stesso in ogni riga: si misura sulla prima.
  let bar = $state(0)
  const go = (e: Event, area: string | null) => { e.stopPropagation(); onOpen(area) }
</script>

{#if page && kind !== 'none'}
  <section class="kg ksec lvb" data-testid="k-lavori"><h4>{t.works}<small>{quanti(tally(page, null), stillN(page, null, still)).join(' · ')}</small></h4>
    {#if kind === 'areas'}
      {#each page.areas ?? [] as a (a.name)}{@const x = tally(page, a.name)}
        <button class="r" type="button" aria-label={[a.name, ...quanti(x, stillN(page, a.name, still))].join(', ')} data-testid="k-area-{a.name}" onclick={(e) => go(e, a.name)}><b>{a.name}{#if unseenArea(page, a.name)}<i class="dot" role="img" aria-label={t.worksNew}></i>{/if}</b><span class="bar" bind:clientWidth={bar}><Fermate line={segni(page, a.name, stops(x, slots(bar || 126, 12)), still)} /></span><span class="n">{t.worksOf(x.done, x.total)}</span></button>
      {/each}
    {:else if kind === 'flat'}
      {#each recent(page) as w (w.id)}
        <button class="r" type="button" data-testid="k-lavoro-{w.id}" onclick={(e) => go(e, null)}><span class="when">{left(w)}</span><LavoriSegno {w} {still} /><span class="w" class:off={w.state === 'queued' || w.state === 'waiting'}>{w.short}</span>{#if unseenWork(w)}<i class="dot" role="img" aria-label={t.worksNew}></i>{/if}{#if w.state === 'now'}<span class="busy" class:fermo={still && !w.checking}>{w.checking ? t.worksCheckingOne : still ? t.worksStillOne : t.worksGoing}</span>{:else if mine(w)}<span class="wait">{t.worksYou}</span>{/if}</button>
      {/each}
    {:else}<button class="r" type="button" onclick={(e) => go(e, null)}><span class="w">{t.worksFiles}</span><span class="n">{page.files_total}</span></button>{/if}
  </section>
{:else if !page}<section class="kg ksec lvb" data-testid="k-lavori-attesa"><h4>{t.works}<small role="status">{worksFailed(session) ? t.worksFailedRead : t.worksReading}</small></h4></section>
{/if}

<style>
  /* Le misure della sezione sono quelle delle altre della scheda (Home, .ka .ksec). */
  .lvb { display: flex; flex-direction: column; padding: 12px 0 14px; border-top: 1px solid var(--line); }
  h4 { display: flex; flex-wrap: wrap; align-items: baseline; justify-content: space-between; gap: 0 8px; margin: 0 0 6px; font: 500 12px/16px var(--mono); letter-spacing: .08em; text-transform: uppercase; color: var(--tx3); }
  h4 small { font: 400 12px/16px var(--mono); letter-spacing: 0; word-spacing: -1px; text-transform: none; }
  .r { display: flex; align-items: center; gap: 12px; width: 100%; min-height: 44px; padding: 0; font: inherit; text-align: left; color: var(--tx); background: none; border: 0; cursor: pointer; }
  .r:focus-visible { outline: 2px solid var(--tx2); outline-offset: 2px; border-radius: 8px; }
  .r b { display: flex; align-items: center; gap: 6px; width: 40%; max-width: 180px; flex: none; font: 400 15.5px/20px var(--sans); }
  .bar { flex: 1; min-width: 24px; --fondo: var(--s1); }
  .n { min-width: 66px; text-align: right; font: 400 12.5px var(--mono); color: var(--tx2); }
  .when { width: 42px; flex: none; font: 400 13px var(--mono); color: var(--tx2); }
  .w { flex: 1; min-width: 0; font-size: 15.5px; line-height: 20px; overflow-wrap: anywhere; }
  .w.off { color: var(--tx2); }
  .busy, .wait { flex: none; font-size: 14px; color: var(--busy); }
  .wait { color: var(--wait); }
  .busy.fermo { color: var(--tx2); }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--wait); flex: none; }
</style>
