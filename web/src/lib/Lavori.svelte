<script lang="ts">
  import { dtf } from './dtf'
  // La pagina unica «Lavori» (mockup approvato da Franz il 22/10, LavoriScreen.kt): al posto di Registro, Recap e della
  // sezione Impegni della home. Quattro blocchi per domanda: Per te (ognuno col suo tasto), In corso (un compito per riga
  // con la barra dei sette giorni), Stanotte (la coda, solo qui), Fatto (per giorno, con la prova). La quota resta in
  // «Utilizzo e limiti». Un solo bottone pieno: «Approva» (o «Aggiungi» quando non c'è un ok da dare).
  import { locale } from './lang'
  import type { AgendaPage, Approval, Commitment, DonePage, Event, State } from './contract'
  import { choices } from './approvals'
  import ApproveBody from './ApproveBody.svelte'
  import Kpi8 from './Kpi8.svelte'
  import Kpi9 from './Kpi9.svelte'
  import { done as doneOf, doneFromPages, forYou as forYouOf, inProgress as inProgressOf, ymd, type ForYou, type Line } from './lavori'
  import { getContext, untrack } from 'svelte'
  import SceltaCards from './SceltaCards.svelte'
  import type { WaitCardsHost } from './scelta'
  import { doIt, mark, type Edit } from './recapAgenda'
  import type { RecapAction } from './recapActions'
  import { fold as foldIn, gather } from './motion'
  import { t } from './t'
  import Icon from './Icon.svelte'
  import LongText from './LongText.svelte'

  let { onWait = null, st, agenda = null, events = [], now, timeZone = null, header = 'bar', part = 'all', today = null, onBack = () => {}, onApprove = () => {}, onAgendaEdit = () => {}, onStart = () => {}, onDoneForPerson = () => {}, onAddNight = () => {}, onRemoveNight = () => {}, onNight = () => {}, onSession = () => {}, donePages = {}, onLoadDay = () => {}, onSpeak = null, suggestions, kpi = null }: {
    /** app-riall-3-doppioni-16-11: con la lista unica, la voce di un ok (`wid`) si apre in «Ti aspetta» invece di approvare qui. */
    onWait?: ((id: string) => void) | null
    /** Contratto 1.84 (scheda A): nel cruscotto i suggerimenti della master in cima a «Cosa serve da te». */
    suggestions?: import('svelte').Snippet
    /** Contratto 1.96: le cifre dell'op `kpi`; 8 in cima a «In corso», 9 in fondo a «Fatto» (compito app-kpi-dati-relay-25-10). */
    kpi?: import('./contract').KpiData | null
    st: State; agenda?: AgendaPage | null; events?: Event[]; now: number; timeZone?: string | null
    /** bar = ← e titolo; none = la testata la dà chi ospita; desk = nel cruscotto, il titolo come le sezioni. */
    header?: 'bar' | 'none' | 'desk'
    /** Le due metà del cruscotto: left = Per te e Stanotte, right = In corso e Fatto. `days` = solo i fatti dei giorni prima, ieri già aperto
     *  (app-lavori-insieme-28-12: ci porta «Ieri» della vista d'insieme). */
    part?: 'all' | 'left' | 'right' | 'days'
    today?: string | null
    onBack?: () => void; onApprove?: (task: string, note: string, choice?: string) => void; onAgendaEdit?: (e: Edit) => void
    /** Franz 24/10 09:25: il tasto ▶ nella finestra di conferma di un ok. */
    onSpeak?: ((text: string) => void) | null
    onStart?: (a: RecapAction) => void; onDoneForPerson?: (c: Commitment) => void
    onAddNight?: () => void; onRemoveNight?: (id: string) => void; onNight?: () => void; onSession?: (name: string) => void
    /** Contratto 1.77: le pagine dell'op `done` già caricate, per data; `onLoadDay` carica un giorno richiuso. */
    donePages?: Record<string, DonePage>; onLoadDay?: (date: string) => void
  } = $props()

  const zone = $derived(timeZone ?? Intl.DateTimeFormat().resolvedOptions().timeZone)
  const day = $derived(today ?? ymd(now, zone))
  const fy = $derived(forYouOf(st, agenda, now, day))
  // Una scelta che aspetta sta qui con la sua scheda compatta (app-scheda-scelta-12-11, punto 3), come nella home.
  const waitHost = getContext<WaitCardsHost | undefined>('wait-cards')
  const choiceCard = (a: Approval | null | undefined): a is Approval & { wid: string } => !!a?.wid && choices(a).length > 0 && !!waitHost && waitHost.read(a.wid) !== 'gone'
  const ip = $derived(inProgressOf(st, agenda, now, zone, day))
  const dnAll = $derived(Object.keys(donePages).length ? doneFromPages(donePages, zone) : doneOf(events, zone, day))
  const dn = $derived(part === 'days' ? dnAll.filter(d => d.date !== day) : dnAll)
  const left = $derived(part !== 'right' && part !== 'days')
  const right = $derived(part !== 'left')
  // Ieri si apre da solo, appena la sua pagina o il suo conto arrivano: richiuso a mano resta chiuso.
  $effect(() => {
    const d = part === 'days' ? dn.find(x => x.date === yesterday) : null
    if (d) untrack(() => { if (open[`day:${d.date}`] == null) { open[`day:${d.date}`] = true; if (!d.rows.length && d.n > 0) onLoadDay(d.date) } })
  })
  const oldRelay = $derived(st.commitments == null)
  const progressN = $derived(ip.total)
  const later = $derived(fy.outside.length + fy.claude.length)
  let open = $state<Record<string, boolean>>({})
  const toggle = (k: string) => { open = { ...open, [k]: !open[k] } }
  // Senza una prova da mostrare l'esito in parole, mai il comando del controllo (Franz 24/10 18:36).
  const proofFallback = (x: { outcome?: string }) => (x.outcome === 'superseded' ? t.lavoriProofSuperseded : x.outcome === 'failed' ? t.lavoriProofFailed : x.outcome === 'cancelled' ? t.lavoriProofCancelled : t.lavoriProofCheck)
  const hhmm = (s: number) => dtf(locale, { timeZone: zone, hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).format(new Date(s * 1000))
  const dm = (d: string) => `${d.slice(8, 10)}/${d.slice(5, 7)}`
  const yesterday = $derived(new Date(new Date(day + 'T12:00:00Z').getTime() - 86400000).toISOString().slice(0, 10))
  function weekday(d: string): string {
    const w = dtf(locale, { weekday: 'long' }).format(new Date(d + 'T12:00:00Z'))
    return `${w.charAt(0).toUpperCase()}${w.slice(1)} ${dm(d)}`
  }
  function sub(r: ForYou): string | null {
    if (r.kind === 'ok') return r.who && r.at ? t.lavoriAsks(r.who, hhmm(r.at)) : r.who ? t.lavoriAsksWho(r.who) : t.lavoriWaitsOk
    if (r.commitment) return r.who ? t.lavoriUnblocks(r.who) : null
    return [r.who, r.agenda?.scope].filter(x => x && x.trim()).join(' · ') || null
  }
  // In corso per chi deve muoversi (mockup 22/10 21:16): la riga sotto dice la cosa da sapere, a destra da quando o fino a quando.
  function lineMeta(l: Line): string | null {
    if (l.who === 'others') { const a = l.agenda!; return a.ref?.trim() || a.detail?.split('\n').find(x => x.trim())?.trim() || null }
    if (l.who === 'you') return l.reason ?? l.next ?? l.session
    const okAt = l.approvedAt ? (ymd(l.approvedAt, zone) === day ? t.lavoriOkAt(hhmm(l.approvedAt)) : t.lavoriOkOn(dm(ymd(l.approvedAt, zone)), hhmm(l.approvedAt))) : null
    return [l.session, l.reason ?? okAt].filter(Boolean).join(' · ') || null
  }
  function lineRight(l: Line): string | null {
    if (l.who === 'others') { const u = l.agenda?.until; return u && /^\d{4}-\d{2}-\d{2}$/.test(u) ? t.lavoriUntil(dm(u)) : null }
    if (l.since == null) return null
    return ymd(l.since, zone) === day ? t.lavoriSinceAt(hhmm(l.since)) : t.lavoriSinceOn(dm(ymd(l.since, zone)))
  }
  const toneOf = (who: Line['who']) => (who === 'working' ? 'var(--busy)' : who === 'you' ? 'var(--wait)' : 'var(--text2)')
  const groups = $derived<[Line[], string, string][]>([[ip.working, t.lavoriWorking, 'var(--busy)'], [ip.you, t.lavoriWaitsYou, 'var(--wait)'], [ip.others, t.lavoriOthers, 'var(--text2)']])
  const count = (lines: Line[]) => lines.reduce((n, l) => n + l.n, 0)
  // Elenco | Tempo: la scelta resta nel browser.
  let timeView = $state(false)
  try { timeView = localStorage.getItem('lavori.view') === 'time' } catch { /* senza memoria */ }
  function setView(time: boolean) { timeView = time; try { localStorage.setItem('lavori.view', time ? 'time' : 'list') } catch { /* senza memoria */ } }
  let pending = $state<Approval | null>(null)
  let pendingChoice = $state<string | null>(null)
  let note = $state('')
  let dlg: HTMLDialogElement | undefined = $state()
  function ask(a: Approval, choice: string | null = null) { pending = a; pendingChoice = choice; note = ''; dlg?.showModal() }
  function outsideClick(r: ForYou) { if (r.agenda) onAgendaEdit({ item: 'done', row: r.agenda }); else if (r.commitment) onDoneForPerson(r.commitment) }
</script>

{#snippet fold(text: string, state: boolean | null, onClick: () => void)}
  <button class="fold" onclick={onClick}><span>{text}</span>
    <svg class="turn" class:up={state === true} viewBox="0 0 24 24" width="20" height="20"><path d={state === null ? 'M10 7l5 5-5 5' : 'M6 9l6 6 6-6'} fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" /></svg>
  </button>
{/snippet}

{#snippet row(r: ForYou, button: string | null, filled: boolean, onClick: () => void)}
  <!-- Una scelta che aspetta è la sua scheda compatta, come nella home (app-scheda-scelta-12-11, punto 3). -->
  {#if choiceCard(r.approval) && !onWait}<div class="row pin"><SceltaCards ids={[r.approval.wid]} flat /></div>{:else}
  <!-- Franz 24/10 18:35: con le opzioni la domanda intera a tutta larghezza e i tasti interi sotto, come nella home (e8afbe1c). -->
  <div class="row" class:stack={!!r.approval && choices(r.approval).length > 0}>
    {#if r.agenda}<span class="mark {mark(r.agenda.scope)}"></span>
    {:else if r.commitment?.paused}<svg viewBox="0 0 24 24" width="22" height="22" fill="var(--text2)"><path d="M6 5h4v14H6zM14 5h4v14h-4z" /></svg>
    {:else}<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--advice)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3.85 8.62a4 4 0 0 1 4.78-4.77 4 4 0 0 1 6.74 0 4 4 0 0 1 4.78 4.78 4 4 0 0 1 0 6.74 4 4 0 0 1-4.77 4.78 4 4 0 0 1-6.75 0 4 4 0 0 1-4.78-4.77 4 4 0 0 1 0-6.76z" /><path d="m9 12 2 2 4-4" /></svg>{/if}
    <span class="t"><b>{r.title}</b>{#if sub(r)}<small>{sub(r)}</small>{/if}</span>
    {#if r.approval && choices(r.approval).length}<span class="opts">{#each choices(r.approval) as o (o)}<button class="tonal" onclick={() => ask(r.approval!, o)}>{o}</button>{/each}</span>
    {:else if button}<button class={filled ? 'filled' : 'tonal'} onclick={onClick}>{button}</button>{/if}
  </div>
  {/if}
{/snippet}

{#snippet line(l: Line)}
  {@const tone = toneOf(l.who)}
  <div class="wl">
    <span class="ic" style="--t:{tone}"><Icon name={l.who === 'working' ? 'play' : l.who === 'you' ? 'hand' : 'hourglass'} size={16} color={tone} /></span>
    <span class="t"><span class="tt"><b>{l.short}</b>{#if l.n > 1}<span class="tag" style:color={tone}>{t.lavoriNTasks(l.n)}</span>{/if}</span>{#if lineMeta(l)}<small>{lineMeta(l)}</small>{/if}</span>
    {#if lineRight(l)}<span class="when">{lineRight(l)}</span>{/if}
  {#if l.who === 'working'}<span class="edge-line" out:gather></span>{/if}
  </div>
{/snippet}
{#snippet gantt(l: Line)}
  <div class="grow"><span class="lbl">{l.n > 1 ? `${l.short} (${l.n})` : l.short}</span>
    {#if l.bars.length}
      <div class="track">{#each l.bars as b}<i class:dashed={b.dashed} style:left="{b.from * 100}%" style:width="{(b.to - b.from) * 100}%"></i>{/each}<i class="now" style:left="{ip.axis.now * 100}%"></i></div>
    {:else}<span class="nodate">{t.lavoriAgendaNoDate}</span>{/if}
  </div>
{/snippet}

<div class="lavori">
  {#if header === 'bar'}
    <div class="head">
      <button class="back" onclick={onBack} aria-label={t.back}><svg viewBox="0 0 24 24" width="24" height="24"><path d="M19 12H5M12 19l-7-7 7-7" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg></button>
      <h2>{t.lavoriTitle}</h2><small>{t.lavoriForYouN(fy.ok.length)}</small>
    </div>
  {:else if header === 'desk'}<h3 class="desk">{t.lavoriTitle.toUpperCase()}<i></i></h3>{/if}

  {#if left && suggestions}{@render suggestions()}{/if}
  {#if left}
    <!-- Franz 24/10 19:46 (B1): in alto solo quello che blocca adesso, gli ok; il resto in «Più tardi», chiuso. -->
    <h3 class="sec"><span>{t.lavoriForYou} · {fy.ok.length}</span><i></i></h3>
    <p class="expl">{t.lavoriForYouExpl}</p>
    {#if !fy.total}<p class="expl bright">{t.lavoriNothing}</p>{/if}
    {#if fy.ok.length}
      <h4 class="gh" style="--t:var(--primary)"><span>{t.lavoriOk.toUpperCase()} · {fy.ok.length}</span><i></i></h4>
      <!-- Con la lista unica (app-riall-3-doppioni-16-11) l'ok si dà dalla voce, in «Per te»: qui «aspetta il tuo ok ›» porta lì. -->
      {#each fy.ok as r, i (`ok-${i}`)}{#if onWait && r.approval?.wid}{@const wid = r.approval.wid}{@render row(r, t.lavoriToVoce, false, () => onWait(wid))}{:else}{@render row(r, r.approval ? t.approve : null, true, () => r.approval && ask(r.approval))}{/if}{/each}
    {/if}
    {#if later}{@render fold(t.lavoriLater(later), !!open.later, () => toggle('later'))}{/if}
    {#if fy.outside.length && open.later}<div class="fb" in:foldIn out:foldIn={{ ms: 150 }}><div class="foldin">
      <h4 class="gh" style="--t:var(--b-warn)"><span>{t.lavoriOutside.toUpperCase()} · {fy.outside.length}</span><i></i></h4>
      {#each open.outside ? fy.outside : fy.outside.slice(0, 2) as r, i (`out-${i}`)}{@render row(r, t.agendaDone, false, () => outsideClick(r))}{/each}
      {#if fy.outside.length > 2}{@render fold(open.outside ? t.lavoriLess : t.lavoriMore(fy.outside.length - 2), !!open.outside, () => toggle('outside'))}{/if}
    </div></div>{/if}
    {#if fy.claude.length && open.later}<div class="fb" in:foldIn out:foldIn={{ ms: 150 }}><div class="foldin">
      <h4 class="gh" style="--t:var(--busy)"><span>{t.lavoriClaude.toUpperCase()} · {fy.claude.length}</span><i></i></h4>
      {#each open.claude ? fy.claude : fy.claude.slice(0, 2) as r, i (`cl-${i}`)}{@render row(r, t.lavoriStart, false, () => r.agenda && onStart(doIt(r.agenda)))}{/each}
      {#if fy.claude.length > 2}{@render fold(open.claude ? t.lavoriLess : t.lavoriMore(fy.claude.length - 2), !!open.claude, () => toggle('claude'))}{/if}
    </div></div>{/if}
  {/if}

  {#if right && part !== 'days'}
    <h3 class="sec"><span>{t.lavoriProgress} · {progressN}</span><i></i>
      <span class="seg" role="group" aria-label={t.lavoriProgress}>
        <button class:on={!timeView} aria-pressed={!timeView} onclick={() => setView(false)}>{t.lavoriViewList}</button>
        <button class:on={timeView} aria-pressed={timeView} onclick={() => setView(true)}>{t.lavoriViewTime}</button>
      </span>
    </h3>
    <!-- Proposta 8: quattro cifre e, per compito, l'età e i tentativi già spesi. -->
    {#if kpi?.kpi_tasks}<div class="kpi"><Kpi8 k={kpi.kpi_tasks} /></div>{/if}
    {#if oldRelay}<p class="expl bright">{t.lavoriOldRelay}</p>
    {:else if !progressN}<p class="expl bright">{t.lavoriNothingProgress}</p>{/if}
    {#if !timeView}
      {#each groups as [lines, label, tone] (label)}
        {#if lines.length}
          <h4 class="gh" style="--t:{tone}"><span>{label.toUpperCase()} · {count(lines)}</span><i></i></h4>
          {#each lines as l, i (`${l.who}-${i}`)}{@render line(l)}{/each}
        {/if}
      {/each}
    {:else}
      {#if ip.working.length || ip.you.length}<div class="axis gantt"><span class="lbl"></span><span class="days">{#each ip.axis.days as [label]}<span>{label}</span>{/each}<b>{t.lavoriAxisToday}</b></span></div>{/if}
      {#each groups as [lines, label, tone] (label)}
        {#if lines.length}
          <h4 class="gh" style="--t:{tone}"><span>{label.toUpperCase()} · {count(lines)}</span><i></i></h4>
          {#each lines as l, i (`${l.who}-${i}`)}{@render gantt(l)}{/each}
        {/if}
      {/each}
      {#if progressN}<p class="key">{t.lavoriTimeKey}</p>{/if}
    {/if}
  {/if}

  {#if left}
    <h3 class="sec"><span>{t.lavoriTonight}</span><i></i></h3>
    <p class="expl">{t.lavoriTonightExpl}</p>
    <div class="card night">
      <div class="trow">
        <span class="tcol"><span class="big">{st.night.queued > 0 ? t.regQueued(st.night.queued) : t.regQueueEmpty}</span></span>
        {#if st.night.items}<button class={fy.ok.some(r => r.approval) ? 'tonal' : 'filled'} onclick={onAddNight}>{t.regAdd}</button>{/if}
      </div>
      {#if st.night.running}<p class="running">{t.nightRunning(st.night.running)}</p>{/if}
      {#if !st.night.items}<p class="muted">{t.nightUpdatePc}</p>{/if}
      {#each st.night.items ?? [] as job (job.id)}
        <!-- app-play-lettura-ovunque-27-11: il prompt del lavoro col ▶ accanto, prima di «Rimuovi», se va oltre una riga. -->
        <div class="job">
          <div class="jcol"><b>{job.name}</b><div class="jp"><LongText text={job.prompt} /></div>{#if job.started}<span class="started">{t.nightStarted}</span>{/if}</div>
          <button class="link" disabled={job.started != null} onclick={() => onRemoveNight(job.id)}>{t.nightRemove}</button>
        </div>
      {/each}
    </div>
    {#if st.night.report}{@render fold(t.lavoriLastNight(/^\d{4}-\d{2}-\d{2}$/.test(st.night.report.date) ? dm(st.night.report.date) : st.night.report.date), null, onNight)}{/if}
  {/if}

  {#if right}
    {#if part !== 'days'}<h3 class="sec"><span>{t.lavoriDone}</span><i></i></h3>
    <p class="expl">{t.lavoriDoneExpl}</p>{/if}
    {#if !dn.length}<p class="expl bright">{t.lavoriDoneEmpty}</p>{/if}
    {#each dn as d (d.date)}
      {@const isToday = d.date === day}
      {@const shown = isToday || !!open[`day:${d.date}`]}
      <button class="day" disabled={isToday} onclick={() => { toggle(`day:${d.date}`); if (!d.rows.length && d.n > 0) onLoadDay(d.date) }}>
        <span>{(isToday ? t.lavoriToday(dm(d.date), d.n) : d.date === yesterday ? t.lavoriYesterday(dm(d.date), d.n) : t.lavoriDay(weekday(d.date), d.n) + (d.superseded ? ' · ' + t.lavoriSupersededN(d.superseded) : '')).toUpperCase()}</span><i></i>
        {#if !isToday}<svg class="turn" class:up={shown} viewBox="0 0 24 24" width="18" height="18"><path d="M6 9l6 6 6-6" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" /></svg>{/if}
      </button>
      {#if shown}<div class="fb" in:foldIn out:foldIn={{ ms: 150 }}><div class="foldin">
        {#each d.rows as x (x.task)}
          <!-- app-play-lettura-ovunque-27-11: titolo e prova col ▶ accanto, se vanno oltre una riga; la riga della prova resta coi suoi link. -->
          {@const proofText = x.outcome === 'superseded' ? proofFallback(x) : x.proof ?? proofFallback(x)}
          <div class="done">
            {#if x.outcome === 'failed'}<svg viewBox="0 0 24 24" width="18" height="18"><path d="M6 6l12 12M18 6L6 18" fill="none" stroke="var(--gone)" stroke-width="2.4" stroke-linecap="round" /></svg>
            {:else if x.silence != null}<svg class="silico" viewBox="0 0 24 24" width="18" height="18" aria-label={t.silenceLabel}><circle cx="12" cy="12" r="8.5" fill="none" stroke="var(--busy)" stroke-width="2" /><path d="M12 7.5V12l3 2" fill="none" stroke="var(--busy)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
            {:else if x.outcome === 'cancelled' || x.outcome === 'superseded'}<svg viewBox="0 0 24 24" width="18" height="18"><path d="M5 12h14" fill="none" stroke="var(--text2)" stroke-width="2.4" stroke-linecap="round" /></svg>
            {:else}<svg viewBox="0 0 24 24" width="18" height="18"><path d="M5 12l5 5 9-10" fill="none" stroke="var(--good)" stroke-width="2.4" stroke-linecap="round" /></svg>{/if}
            <span class="tm">{hhmm(x.at)}</span>
            <div class="t"><div class="dt"><LongText text={x.title} /></div><div class="ds"><LongText text={proofText}>{#snippet body()}{#if x.session}<button class="who" onclick={() => onSession(x.session!)}>{x.session}</button> · {/if}{#if x.silence != null}<span class="siltag" data-testid="chiuso-silenzio">{t.silenceLabel}</span> · {/if}{#if x.outcome === 'superseded'}<span class="proof plain">{proofFallback(x)}</span>{:else if x.url}<a class="proof" href={x.url} target="_blank" rel="noopener">{x.proof ?? proofFallback(x)}</a>{:else}<span class="proof" class:plain={!x.proof}>{x.proof ?? proofFallback(x)}</span>{/if}{/snippet}</LongText></div></div>
          </div>
        {/each}
      </div></div>{/if}
    {/each}
    <!-- Proposta 9: i controlli verdi e rossi della settimana. -->
    {#if part !== 'days' && kpi?.kpi_checks_week?.length}<div class="kpi"><Kpi9 days={kpi.kpi_checks_week} /></div>{/if}
    {#if part !== 'days'}<p class="expl quota">{t.lavoriQuotaNote}</p>{/if}
  {/if}
</div>

<dialog bind:this={dlg} class="alert" onclick={(e) => e.target === e.currentTarget && dlg?.close()}>
  {#if pending}
    {#key `${pending.task}:${pendingChoice}`}
      <ApproveBody a={pending} choice={pendingChoice} {onSpeak} onCancel={() => dlg?.close()} onConfirm={(n) => { onApprove(pending!.task, n, pendingChoice ?? undefined); dlg?.close() }} />
    {/key}
  {/if}
</dialog>

<style>
  .row.pin { display: block; }
  .row.pin :global(.wc) { margin: 0; }
  .lavori { display: flex; flex-direction: column; gap: 6px; padding: 0 12px 28px; }
  .head { display: flex; align-items: center; gap: 8px; height: 56px; }
  .head h2 { font: 500 22px/1 var(--sans, inherit); margin: 0; } .head small { color: var(--text2); font-size: 14px; }
  .back { color: var(--text); padding: 8px; border-radius: 50%; }
  .desk, .sec { display: flex; align-items: center; gap: 10px; margin: 14px 0 2px; padding: 0 4px; font: 500 12.5px/1 var(--mono); letter-spacing: .14em; color: var(--text2); }
  .sec span { text-transform: uppercase; }
  .sec i, .desk i, .gh i, .day i { flex: 1; height: 1px; background: var(--line); }
  .gh { display: flex; align-items: center; gap: 8px; margin: 10px 4px 2px; font: 600 11px/1.4 var(--mono); letter-spacing: .1em; color: var(--t); } .gh i { background: color-mix(in srgb, var(--t) 30%, transparent); }
  .expl { margin: 0 6px 6px; color: var(--text2); font-size: 14px; line-height: 1.4; } .expl.bright { color: var(--text); } .expl.quota { margin-top: 14px; color: var(--tx2); border-top: 1px solid var(--line); padding-top: 10px; }
  .row, .card, .done { background: var(--low); border-radius: 14px; }
  .row { display: flex; align-items: center; gap: 12px; padding: 12px 12px 12px 16px; }
  .row .t, .done .t { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; } .row b { font-weight: 600; font-size: 15px; } .row small, .done .ds { color: var(--text2); font-size: 12.5px; }
  .mark { width: 18px; height: 18px; flex: none; border: 2px solid var(--text2); border-radius: 5px; } .mark.personal { border-radius: 50%; } .mark.desk { border-radius: 3px; transform: rotate(45deg) scale(.8); }
  .filled { background: var(--primary); color: var(--on-primary); border-radius: 999px; padding: 9px 16px; font-weight: 500; font-size: 14px; white-space: nowrap; }
  .tonal { background: var(--high); border-radius: 999px; padding: 8px 14px; font-weight: 500; font-size: 14px; white-space: nowrap; }
  .fold { display: flex; align-items: center; gap: 8px; width: 100%; padding: 10px 6px; color: var(--text2); font-size: 14px; text-align: left; border-radius: 12px; } .fold span { flex: 1; }
  .axis { display: flex; padding: 2px 18px; font: 11px var(--mono); color: var(--tx3); } .axis span { flex: 1; } .axis b { font-weight: 400; color: var(--text); }
  .key { margin: 0 6px 6px; font: 11px/1.4 var(--mono); color: var(--tx3); }
  .card { display: flex; flex-direction: column; gap: 4px; padding: 14px; }
  .turn { flex: none; transition: transform 200ms cubic-bezier(0.23, 1, 0.32, 1); }
  .turn.up { transform: rotate(180deg); }
  @media (prefers-reduced-motion: reduce) { .turn { transition: none; } }
  .fb { display: grid; grid-template-columns: minmax(0, 1fr); grid-template-rows: 1fr; }
  .foldin { min-height: 0; display: flex; flex-direction: column; gap: inherit; }
  .foldin > :global(*) { flex-shrink: 0; }
  .wl { position: relative; overflow: hidden; display: flex; align-items: center; gap: 12px; min-height: 64px; padding: 10px 14px; background: var(--low); border-radius: 16px; }
  .ic { flex: none; width: 32px; height: 32px; border-radius: 50%; background: color-mix(in srgb, var(--t) 18%, transparent); display: flex; align-items: center; justify-content: center; }
  .wl .t { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; } .tt { display: flex; align-items: center; gap: 8px; min-width: 0; } .tt b { font-weight: 600; font-size: 15px; white-space: nowrap; overflow: hidden; }
  .wl small { color: var(--text2); font-size: 12.5px; line-height: 1.35; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
  .when { flex: none; font: 12.5px/1 var(--mono); color: var(--text2); white-space: nowrap; }
  .tag { font: 600 11px var(--mono); letter-spacing: .06em; border-radius: 999px; padding: 4px 8px; background: color-mix(in srgb, currentColor 15%, transparent); white-space: nowrap; }
  .axis.gantt { padding: 2px 6px; gap: 8px; } .axis.gantt .lbl, .grow .lbl { width: 120px; flex: none; } .axis .days { flex: 1; display: flex; } .axis .days span { flex: 1; }
  .grow { display: flex; align-items: center; gap: 8px; height: 40px; padding: 0 6px; } .grow .lbl { font-size: 14px; white-space: nowrap; overflow: hidden; } .grow .track { flex: 1; margin: 0; }
  .nodate { flex: 1; font: 11px/16px var(--mono); color: var(--tx3); }
  .track { position: relative; height: 8px; border-radius: 4px; background: var(--b-track); margin: 10px 0 2px; }
  .track i { position: absolute; top: 0; height: 8px; border-radius: 4px; background: var(--busy); }
  .track i.dashed { background: repeating-linear-gradient(90deg, color-mix(in srgb, var(--text2) 70%, transparent) 0 6px, transparent 6px 10px); }
  .track i.now { width: 2px; top: -4px; height: 16px; border-radius: 0; background: var(--text); }
  .card.night { gap: 8px; } .trow { display: flex; align-items: center; gap: 12px; } .tcol { flex: 1; } .big { font-size: 15.5px; }
  .running { color: var(--busy); font-size: 14px; margin: 0; } .muted { color: var(--text2); font-size: 14px; margin: 0; }
  .job { display: flex; align-items: center; gap: 10px; } .jcol { flex: 1; display: flex; flex-direction: column; gap: 2px; font-size: 14px; } .jcol > span:not(:first-child), .jcol > .jp { color: var(--text2); font-size: 12.5px; } .jcol b { font-weight: 600; } .started { color: var(--busy); }
  .link { color: var(--icon); padding: 8px 12px; border-radius: 16px; font-weight: 500; font-size: 14px; }
  .day { display: flex; align-items: center; gap: 8px; width: 100%; margin: 10px 0 2px; padding: 0 6px; font: 600 12.5px/1.6 var(--mono); letter-spacing: .12em; color: var(--text2); text-align: left; } .day:disabled { color: var(--text2); }
  /* Area di tocco allargata dentro il margine sopra, senza cambiare l'aspetto (app-bug-notte-03-11); 48 dp pieni chiederebbero spaziature nuove. */
  .day { position: relative; } .day::after { content: ''; position: absolute; inset: -10px 0 -2px; }
  .done { display: flex; align-items: flex-start; gap: 10px; padding: 10px 14px; border-radius: 18px; } .done .tm { font: 12.5px/1.5 var(--mono); color: var(--text2); } .done .dt { font-weight: 600; font-size: 14px; }
  /* app-silenzio-assenso-23-11: chiuso per silenzio assenso, in blu; mai il verde dell'ok di Franz. */
  .siltag { color: var(--busy); border: 1px solid color-mix(in srgb, var(--busy) 45%, transparent); border-radius: 6px; padding: 0 5px; white-space: nowrap; }
  .done .who { color: var(--text2); font-size: 12.5px; padding: 0; } .proof { color: var(--icon); } .proof.plain { color: var(--text2); }
  /* Franz 24/10 18:36: niente esce dalla scheda, neanche un percorso lungo senza spazi. */
  .row .t, .done .t { overflow-wrap: anywhere; }
  .kpi { padding: 4px 4px 8px; }
  .row.stack { flex-wrap: wrap; } .row.stack .t { flex-basis: calc(100% - 34px); } .row.stack .opts { flex-basis: 100%; justify-content: flex-start; padding-left: 34px; }
  dialog.alert { background: var(--surface); color: var(--text); border: none; border-radius: 28px; padding: 24px; max-width: 420px; width: calc(100% - 48px); }
  dialog.alert::backdrop { background: rgb(0 0 0 / .6); } dialog h3 { margin: 0 0 8px; font-size: 20px; font-weight: 500; } dialog p { margin: 0 0 12px; color: var(--text2); font-size: 14px; }
  dialog input { width: 100%; background: var(--low); color: var(--text); border: 1px solid var(--line); border-radius: 12px; padding: 10px 12px; font-size: 15px; }
  .btns { display: flex; justify-content: flex-end; gap: 8px; margin-top: 16px; } .btns .text2 { color: var(--text2); padding: 10px 16px; border-radius: 999px; }
  @media (prefers-reduced-motion: reduce) { .track i { transition: none; } }
  .opts { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 6px; }
  /* Nella plancia in stile «Studio e Diretta» (pwa2, 30/10): i titoli come quelli della home, senza maiuscolo né filetto. */
  :global(.v3) .sec { margin: 18px 0 6px 60px; padding: 0; gap: 8px; font: 700 18px/1.2 var(--display); letter-spacing: .005em; color: var(--tx); }
  :global(.v3) .sec span { text-transform: none; }
  :global(.v3) .sec i { display: none; }
  :global(.v3) .expl { padding-left: 60px; }
</style>
