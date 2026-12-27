<script module lang="ts">
  export type Box = 'aspetta' | 'lavoro' | 'esiti'
</script>

<script lang="ts">
  import type { State, Subagents, TimelinePage } from './contract'
  import SubagentsFold from './SubagentsFold.svelte'
  import { publishedRows } from './dash'
  import { exitShow, exitTitle } from './uscita'
  import { groupsBySession, groupsByType, head, outcomes as outcomesOf, stillRows, waitingRows, workingRows, type OutcomeType, type WaitKind } from './kpi'
  import { fold as foldIn } from './motion'
  import { since } from './durations'
  import Icon from './Icon.svelte'
  import LongText from './LongText.svelte'
  import { t } from './t'
  // Le pagine dietro i tre box in alto della home (compito app-box-cliccabili-29-10, mockup approvato da Franz il 29/10
  // alle 18:57), porta di HomeBoxScreen.kt: il numero spiegato in una frase, sotto le righe che lo fanno.
  let { box, st, page, now, onSession, onProve = null, onSubagents = null }: { box: Box; st: State; page: TimelinePage | null; now: number; onSession: (name: string) => void; onProve?: (() => void) | null
    /** Contratto 1.158: tutti i sottoagenti di una sessione (op `subagents`). */
    onSubagents?: ((session: string) => Promise<Subagents | null>) | null } = $props()
  // app-sottoagenti-23-11: i sottoagenti sotto la sessione, solo per chi ne ha lanciati; «Tutti e N» solo se il relay ha l'op.
  const subsOf = (name: string) => st.sessions.find(x => x.name === name)?.subagents ?? null
  const allOf = (name: string) => (onSubagents && st.ops?.includes('subagents') ? () => onSubagents!(name) : null)
  // Le pubblicazioni di oggi stanno negli Esiti (web-pubblicazioni-voci-06-11, Franz 06/11 01:46: «sposta»): un gruppo che si apre
  // e si chiude col titolo, e su ogni voce le sue azioni: Apri (la release o il commit su GitHub, la web), Prove per una release,
  // Ricarica per una web pubblicata dopo quella aperta.
  const published = $derived(publishedRows(st.published_today))
  // app-pubblica-avanzamento-27-12: ogni uscita in corso è una riga sottile in cima alle pubblicazioni di oggi; fra le cose che
  // aspettano la persona non conta. Una già uscita ha anche la sua pubblicazione sotto, quindi nel numero c'è una volta.
  const exits = $derived((st.exits ?? []).map(e => ({ e, s: exitShow(e, t.exitWords) })))
  const pubN = $derived(published.length + exits.filter(x => x.s.tone !== 'ok').length)
  let pubOpen = $state(true)
  const running = Number(__APP_VERSION__?.split('.').pop() ?? 0)

  const PAGE = 20
  const h = $derived(head(st, page, now))
  const waiting = $derived(waitingRows(st))
  const working = $derived(workingRows(st, now))
  const still = $derived(stillRows(st))
  const out = $derived(outcomesOf(page, now))
  let stillAll = $state(false)
  const VIEW = 'cm-box-outcomes-view'
  let byType = $state((() => { try { return localStorage.getItem(VIEW) !== 'session' } catch { return true } })())
  function setView(type: boolean) { byType = type; try { localStorage.setItem(VIEW, type ? 'type' : 'session') } catch { /* senza memoria resta per questa visita */ } }
  const groups = $derived(out ? (byType ? groupsByType(out.done) : groupsBySession(out.done)) : [])
  let groupOpen = $state<Record<string, boolean>>({})
  let groupShown = $state<Record<string, number>>({})
  const typeName: Record<OutcomeType, string> = { problem: t.outcomeTypeProblem, waiting: t.outcomeTypeWaiting, shipped: t.outcomeTypeShipped, done: t.outcomeTypeDone, answer: t.outcomeTypeAnswer, none: t.outcomeTypeNone, running: t.outcomeTypeRunning }
  const typeIcon = { problem: 'x', waiting: 'hand', shipped: 'upload', done: 'check', answer: 'message', none: 'circle', running: 'run' } as const
  const typeTone: Record<OutcomeType, string> = { problem: 'r', waiting: 'w', shipped: 'g', done: 'g', answer: 'n', none: 'n', running: 'b' }
  const live = $derived(new Set(st.sessions.filter(s => s.state !== 'gone').map(s => s.name)))
  const hm = (at: number) => { const d = new Date(at * 1000); return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}` }
  const kindText: Record<WaitKind, string> = { question: t.boxKindQuestion, needs_you: t.boxKindNeedsYou, blocking: t.boxKindBlocking }
  const kindIcon = { question: 'question', needs_you: 'hand', blocking: 'hourglass' } as const
</script>

{#snippet chevron()}<svg class="chev" width="18" height="18" viewBox="0 0 24 24" aria-hidden="true"><path d="M9 6l6 6-6 6" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" /></svg>{/snippet}

<div class="box" data-testid="home-box-page-{box}">
  {#if box === 'aspetta'}
    <div class="hero"><b class="n" class:wait={waiting.length > 0}>{waiting.length}</b>
      <p>{waiting.length ? t.boxWaitingHead(since(waiting[0].since, now)) : t.boxWaitingNone}</p></div>
    {#if waiting.length}
      <div class="card">
        {#each waiting as w (w.session)}
          <button class="row" onclick={() => onSession(w.session)}>
            <span class="ic w"><Icon name={kindIcon[w.kind]} size={16} /></span>
            <span class="bd">
              <span class="hd"><b>{w.session}</b><span>{t.queueAge(since(w.since, now))}</span></span>
              <span class="kind w">{kindText[w.kind]}{#if w.closesItself}{` · ${t.boxClosesItself}`}{/if}</span>
              <span class="tx">{w.text}</span>
            </span>
            {@render chevron()}
          </button>
        {/each}
      </div>
      <p class="note">{t.boxWaitingNote}</p>
    {/if}
  {:else if box === 'lavoro'}
    <div class="hero"><b class="n" class:busy={working.length > 0}>{working.length}</b><p>{working.length ? t.boxBusyHead : t.boxBusyNone}</p></div>
    {#if working.length}
      <div class="card">
        {#each working as w (w.session)}
          <button class="row" onclick={() => onSession(w.session)}>
            <span class="ic b"><Icon name="run" size={16} /></span>
            <span class="bd">
              <span class="hd"><b>{w.session}</b>{#if w.turnS != null}<span>{t.queueAge(since(now - w.turnS, now))}</span>{/if}</span>
              {#if w.goal}<span class="tx">{w.goal}</span>{/if}
              {#if w.tool}{@const [name, ...rest] = w.tool.split(' ')}<span class="meta"><span class="busy">{name}</span>{rest.length ? ` ${rest.join(' ')}` : ''}{#if w.toolNote}{` · ${w.toolNote}`}{/if}</span>{/if}
              {#if w.model || w.context != null}<span class="meta">{[w.model, w.context != null ? `ctx ${w.context}%` : null].filter(Boolean).join(' · ')}</span>{/if}
            </span>
            {@render chevron()}
          </button>
          {#if subsOf(w.session)}<SubagentsFold subs={subsOf(w.session)!} {now} onAll={allOf(w.session)} />{/if}
        {/each}
      </div>
      <p class="note">{t.boxBusyNote}</p>
    {/if}
    {#if still.length}
      <div class="sec"><span>{t.boxStill}</span><i></i><small>{still.length}</small></div>
      <div class="card">
        {#each stillAll ? still : still.slice(0, 2) as s (s.session)}
          <button class="row" onclick={() => onSession(s.session)}>
            <span class="ic g"><Icon name="check" size={16} /></span>
            <span class="bd"><span class="hd"><b>{s.session}</b>{#if s.at}<span>{hm(s.at)}</span>{/if}</span>{#if s.outcome}<span class="tx">{s.outcome}</span>{/if}</span>
            {@render chevron()}
          </button>
          {#if subsOf(s.session)}<SubagentsFold subs={subsOf(s.session)!} {now} onAll={allOf(s.session)} />{/if}
        {/each}
      </div>
      {#if !stillAll && still.length > 2}<div class="more"><span>{t.boxMore(still.length - 2)}</span><button class="text" onclick={() => (stillAll = true)}>{t.boxShow}</button></div>{/if}
    {/if}
  {:else}
    <div class="hero"><b class="n">{h.outcomes ?? '–'}</b>
      <p>{out ? t.boxOutcomesHead(out.red.length) : t.boxOutcomesLoading}</p></div>
    <button class="sec gh plain" aria-expanded={pubOpen} data-testid="esiti-pubblicazioni" onclick={() => (pubOpen = !pubOpen)}>
      <span>{t.dashPublished}</span><i></i><small>{pubN}</small>
      <svg class="turn" class:up={pubOpen} viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M6 9l6 6 6-6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
    </button>
    {#if pubOpen}<div class="fb" in:foldIn out:foldIn={{ ms: 150 }}><div class="foldin">
      {#if exits.length}
        <div class="card" data-testid="esiti-uscite">
          {#each exits as x (x.e.task)}<p class="exit {x.s.tone}"><i aria-hidden="true"></i><span><b>{exitTitle(x.e)}</b> {x.s.text}</span></p>{/each}
        </div>
      {/if}
      {#if published.length}
        <div class="card">
          {#each published as p, i (i)}
            <!-- app-play-lettura-ovunque-27-11: il testo della pubblicazione col ▶ accanto, se va oltre una riga. -->
            <div class="row pub">
              <span class="ic g"><Icon name="upload" size={16} /></span>
              <div class="bd">
                <span class="hd"><b>{t.dashPubKind[p.kind] ?? p.kind} · {p.name}</b><span>{hm(p.at)}</span></span>
                <div class="tx"><LongText text={p.text} /></div>
                <span class="acts">
                  {#if p.url}<a class="tonal mini" href={p.url} target="_blank" rel="noopener">{t.pubOpen}</a>{/if}
                  {#if p.kind === 'release' && onProve}<button class="tonal mini" onclick={onProve}>{t.pubProve}</button>{/if}
                  {#if p.kind === 'deploy' && /0\.2\.(\d+)/.test(p.text) && Number(/0\.2\.(\d+)/.exec(p.text)![1]) > running}<button class="tonal mini" onclick={() => location.reload()}>{t.pubReload}</button>{/if}
                </span>
              </div>
            </div>
          {/each}
        </div>
      {:else if !exits.length}<p class="note">{t.dashPublishedNone}</p>{/if}
    </div></div>{/if}
    {#if out}
      {#if out.red.length}
        <div class="sec red"><span>{t.boxRed}</span><i></i><small>{out.red.length}</small></div>
        <div class="card">
          {#each out.red as r, i (i)}
            <button class="row" disabled={!live.has(r.session)} onclick={() => onSession(r.session)}>
              <span class="ic r"><Icon name="x" size={16} /></span>
              <span class="bd">
                <span class="hd"><b>{r.session}</b><span>{hm(r.at)}</span></span>
                <span class="kind r">{t.boxRedKind}{#if r.ref}{` · ${r.ref}`}{/if}</span>
                <span class="tx">{r.text}</span>
              </span>
              {#if live.has(r.session)}{@render chevron()}{/if}
            </button>
          {/each}
        </div>
      {/if}
      {#if out.done.length}
        <div class="views"><span class="seg" role="group" aria-label={t.boxOutcomesTitle}>
          <button class:on={byType} aria-pressed={byType} onclick={() => setView(true)}>{t.boxViewType}</button>
          <button class:on={!byType} aria-pressed={!byType} onclick={() => setView(false)}>{t.boxViewSession}</button>
        </span></div>
        {#each groups as g (g.key)}
          {@const isOpen = groupOpen[g.key] ?? !g.startsClosed}
          {@const n = groupShown[g.key] ?? PAGE}
          <button class="sec gh {g.type ? `t-${typeTone[g.type]}` : 'plain'}" aria-expanded={isOpen} onclick={() => (groupOpen = { ...groupOpen, [g.key]: !isOpen })}>
            <span>{g.session ?? typeName[g.type!]}</span><i></i><small>{g.rows.length}</small>
            <svg class="turn" class:up={isOpen} viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M6 9l6 6 6-6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" /></svg>
          </button>
          {#if isOpen}<div class="fb" in:foldIn out:foldIn={{ ms: 150 }}><div class="foldin">
            <div class="card">
              {#each g.rows.slice(0, n) as d, i (i)}
                {@const type = d.type ?? 'none'}
                <button class="row" disabled={!live.has(d.session)} onclick={() => onSession(d.session)}>
                  <span class="ic {typeTone[type]}"><Icon name={typeIcon[type]} size={16} /></span>
                  <span class="bd">
                    {#if g.session == null}<span class="hd"><b>{d.session}</b><span>{hm(d.at)}</span></span>
                    {:else}<span class="meta">{hm(d.at)}</span>{#if type !== 'none'}<span class="kind {typeTone[type]}">{typeName[type]}</span>{/if}{/if}
                    <span class="tx">{d.text}</span>
                  </span>
                  {#if live.has(d.session)}{@render chevron()}{/if}
                </button>
              {/each}
            </div>
            {#if g.rows.length > n}<div class="more"><span>{t.boxRest(g.rows.length - n)}</span><button class="tonal" onclick={() => (groupShown = { ...groupShown, [g.key]: n + PAGE })}>{t.boxShowMore(Math.min(PAGE, g.rows.length - n))}</button></div>{/if}
          </div></div>{/if}
        {/each}
      {:else}
        <p class="note">{t.boxOutcomesNone}</p>
      {/if}
      <p class="note">{t.boxOutcomesNote}{#if out.atLeast} {t.boxAtLeast}{/if}{#if out.cut} {t.boxRowsCut}{/if}</p>
    {/if}
  {/if}
</div>

<style>
  .row.pub .acts { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 8px; }
  .row.pub .acts a { text-decoration: none; }
  .box { padding: 0 12px 24px; max-width: 720px; }
  .hero { display: flex; gap: 14px; align-items: flex-start; background: var(--low); border-radius: 14px; padding: 14px 16px; margin-bottom: 14px; }
  .n { font-size: 44px; font-weight: 500; line-height: 1; flex: none; }
  .n.wait { color: var(--wait); } .n.busy { color: var(--busy); }
  .hero p { font-size: 14px; line-height: 1.35; color: var(--text2); }
  .sec { display: flex; align-items: center; gap: 8px; margin: 16px 0 6px; padding: 0 4px; font: 500 12.5px/1 var(--mono); letter-spacing: .14em; color: var(--text2); text-transform: uppercase; }
  /* Area di tocco allargata dentro il margine sopra, senza cambiare l'aspetto (app-bug-notte-03-11); 48 dp pieni chiederebbero spaziature nuove. */
  button.sec { position: relative; } button.sec::after { content: ''; position: absolute; inset: -13px 0 -6px; }
  .sec.red span { color: var(--gone); }
  .views { display: flex; justify-content: flex-end; margin-top: 12px; }
  .gh { width: calc(100% - 8px); box-sizing: content-box; cursor: pointer; }
  .gh.plain span { text-transform: none; letter-spacing: .04em; }
  .gh.t-r span { color: var(--gone); } .gh.t-w span { color: var(--wait); } .gh.t-g span { color: var(--idle); } .gh.t-b span { color: var(--busy); }
  .turn { flex: none; color: var(--text2); transition: transform 200ms cubic-bezier(0.23, 1, 0.32, 1); }
  .turn.up { transform: rotate(180deg); }
  @media (prefers-reduced-motion: reduce) { .turn { transition: none; } }
  .fb { display: grid; grid-template-columns: minmax(0, 1fr); grid-template-rows: 1fr; }
  .foldin { min-height: 0; display: flex; flex-direction: column; }
  .foldin > :global(*) { flex-shrink: 0; }
  .ic.n { background: color-mix(in srgb, var(--text2) 18%, transparent); color: var(--text2); }
  .kind.g { color: var(--idle); } .kind.b { color: var(--busy); } .kind.n { color: var(--text2); }
  .sec i { flex: 1; height: 1px; background: var(--line); }
  .sec small { font-size: 12.5px; letter-spacing: 0; text-transform: none; font-family: inherit; }
  .card { background: var(--low); border-radius: 14px; padding: 4px 14px; margin-bottom: 8px; }
  .row { display: flex; gap: 10px; padding: 10px 0; width: 100%; text-align: left; color: var(--text); align-items: flex-start; border-top: 1px solid var(--line); }
  .row:first-child { border-top: 0; }
  .row:disabled { cursor: default; }
  .exit { --c: var(--busy); display: flex; align-items: baseline; gap: 10px; padding: 8px 0; font-size: 14px; line-height: 20px; color: var(--text2); }
  .exit.ok { --c: var(--good); } .exit.ko { --c: var(--gone); }
  .exit + .exit { border-top: 1px solid var(--line); }
  .exit i { flex: none; width: 8px; height: 8px; border-radius: 50%; background: var(--c); }
  .exit b { font-weight: 600; color: var(--text); margin-right: 4px; }
  .ic { width: 30px; height: 30px; border-radius: 50%; display: grid; place-items: center; flex: none; margin-top: 1px; }
  .ic.w { background: color-mix(in srgb, var(--wait) 18%, transparent); color: var(--wait); }
  .ic.b { background: color-mix(in srgb, var(--busy) 18%, transparent); color: var(--busy); }
  .ic.g { background: color-mix(in srgb, var(--idle) 18%, transparent); color: var(--idle); }
  .ic.r { background: color-mix(in srgb, var(--gone) 20%, transparent); color: var(--gone); }
  .bd { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
  .hd { display: flex; align-items: baseline; gap: 8px; }
  .hd b { font-weight: 600; flex: 1; min-width: 0; overflow-wrap: anywhere; }
  .hd span { font: 12.5px var(--mono); color: var(--text2); flex: none; }
  .kind { font: 500 11px var(--mono); letter-spacing: .08em; text-transform: uppercase; overflow-wrap: anywhere; }
  .kind.w { color: var(--wait); } .kind.r { color: var(--gone); }
  .tx { font-size: 14px; overflow-wrap: anywhere; }
  .meta { font: 12.5px var(--mono); color: var(--text2); overflow-wrap: anywhere; }
  .meta .busy { color: var(--busy); }
  .chev { flex: none; align-self: center; color: var(--text2); }
  .more { display: flex; align-items: center; gap: 8px; padding: 6px 4px 0; }
  .more span { flex: 1; font: 12.5px var(--mono); color: var(--text2); }
  .text { color: var(--icon); font-weight: 500; font-size: 14px; padding: 8px 6px; }
  .tonal { background: var(--high); color: var(--text); border-radius: 999px; padding: 8px 14px; font-weight: 500; font-size: 14px; white-space: nowrap; }
  .note { font-size: 12.5px; color: var(--text2); padding: 8px 4px 0; }
</style>
