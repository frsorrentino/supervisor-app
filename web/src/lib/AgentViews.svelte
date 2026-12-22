<script lang="ts">
  import { onMount } from 'svelte'
  import type { Handoffs, Subagents } from './contract'
  import { outcomeTone, roleOf } from './handoffs'
  import Icon from './Icon.svelte'
  import { lang } from './lang'
  import { lanes, tree, type TreeNode } from './agentViews'
  import { duration, summary, tokens } from './subagents'
  import { modelName } from './conti'
  import { t } from './t'

  // Le viste agenti della sessione (Franz 16/12 via master, opzione A; in fondo dal 22/12): nella scheda Dettagli quando la sessione ha lanciato
  // sottoagenti. «Agenti · 2 al lavoro, 5 finiti», la barra del contesto, poi Corsie | Albero (mockup viste-agenti.html, palette del
  // 15/12 coi colori dei modelli). Le righe arrivano dallo stato; all'apertura l'op `subagents` porta l'elenco intero (fino a 30).
  // Il contratto non ha prezzi: il costo di un agente sono i suoi token. Handoff arriverà col contratto.
  // Contratto 1.179: la terza vista, «Passaggi», gli scambi della sessione con le altre (talk e SendMessage) con l'esito di chi riceve.
  let { subs, ctx = null, now, onAll = null, session = '', handoffsN = 0, onHandoffs = null }: {
    subs: Subagents | null; ctx?: number | null; now: number; onAll?: (() => Promise<Subagents | null>) | null
    session?: string; handoffsN?: number; onHandoffs?: (() => Promise<Handoffs | null>) | null
  } = $props()

  type View = 'lanes' | 'tree' | 'handoffs'
  const KEY = 'sessione-viste-agenti'
  const hasSubs = $derived(!!subs && subs.n > 0)
  const hasHand = $derived(handoffsN > 0 && !!onHandoffs)
  let want = $state<View>((() => { try { const v = localStorage.getItem(KEY); return v === 'tree' || v === 'handoffs' ? v : 'lanes' } catch { return 'lanes' } })())
  // La vista scelta se c'è; altrimenti la prima che la sessione ha.
  const view = $derived<View>(want === 'handoffs' ? (hasHand ? 'handoffs' : 'lanes') : hasSubs ? want : 'handoffs')
  function setView(v: View) { want = v; try { localStorage.setItem(KEY, v) } catch { /* resta per questa visita */ } }
  let hand = $state<Handoffs | null>(null)
  let handState = $state<'idle' | 'loading' | 'failed'>('idle')
  $effect(() => {
    if (view !== 'handoffs' || hand || handState !== 'idle' || !onHandoffs) return
    handState = 'loading'
    onHandoffs().then(r => { hand = r; handState = r ? 'idle' : 'failed' }).catch(() => { handState = 'failed' })
  })
  const ICON: Record<string, 'x' | 'hand' | 'upload' | 'check' | 'message' | 'run' | 'circle'> = { problem: 'x', waiting: 'hand', shipped: 'upload', done: 'check', answer: 'message', running: 'run' }
  const when = (x: number) => { const d = new Date(x * 1000); const today = new Date(now * 1000).toDateString() === d.toDateString(); return today ? hm(x) : d.toLocaleDateString(en ? 'en-GB' : 'it-IT', { day: '2-digit', month: '2-digit' }) + ' ' + hm(x) }

  let full = $state<Subagents | null>(null)
  onMount(() => { if (onAll && subs && subs.n > subs.items.length) void onAll().then(r => { if (r) full = r }).catch(() => {}) })
  const items = $derived((full ?? subs)?.items ?? [])
  const sum = $derived(subs ? summary(subs) : { running: 0, done: 0 })
  const ln = $derived(lanes(items, now))
  const tr = $derived(tree(items, now))
  const en = lang === 'en'
  const pct = (x: number) => `${((x - ln.t0) / (ln.t1 - ln.t0)) * 100}%`
  const hm = (x: number) => new Date(x * 1000).toLocaleTimeString(en ? 'en-GB' : 'it-IT', { hour: '2-digit', minute: '2-digit' })
  const ctxTone = $derived(ctx == null ? '' : ctx >= 80 ? 'var(--red)' : ctx >= 60 ? 'var(--wait)' : 'var(--busy)')
  const initial = (n: TreeNode) => (n.kind === 'workflow' ? 'W' : (n.type ?? n.title).charAt(0).toUpperCase())
</script>

<section class="av" data-testid="agenti">
  <div class="avh"><span class="lb">{t.agents.title}</span><span class="sm">{#if hasSubs}{#if sum.running}<b>{t.subagentsSum(sum.running, 0)}</b>{sum.done ? ', ' : ''}{/if}{t.subagentsSum(0, sum.done)}{/if}{#if hasSubs && hasHand}{' · '}{/if}{#if hasHand}{t.agents.handoffsN(handoffsN)}{/if}</span></div>
  {#if ctx != null}
    <div class="ctx" data-testid="agenti-contesto">
      <span class="cl">{t.agents.ctx}</span>
      <span class="ct"><span class="cf" style:width="{Math.max(0, Math.min(100, ctx))}%" style:background={ctxTone}></span></span>
      <span class="cv" style:color={ctx >= 60 ? ctxTone : null}>{ctx}%</span>
    </div>
  {/if}
  <div class="seg" role="tablist" aria-label={t.agents.views}>
    {#if hasSubs}
      <button role="tab" aria-selected={view === 'lanes'} class:on={view === 'lanes'} data-testid="agenti-corsie" onclick={() => setView('lanes')}>{t.agents.lanes}</button>
      <button role="tab" aria-selected={view === 'tree'} class:on={view === 'tree'} data-testid="agenti-albero" onclick={() => setView('tree')}>{t.agents.tree}</button>
    {/if}
    {#if hasHand}<button role="tab" aria-selected={view === 'handoffs'} class:on={view === 'handoffs'} data-testid="agenti-passaggi" onclick={() => setView('handoffs')}>{t.agents.handoffs}</button>{/if}
  </div>

  {#if view === 'handoffs'}
    <div class="hfs" data-testid="agenti-vista-passaggi">
      {#if !hand}<p class="none">{handState === 'failed' ? t.agents.failed : t.agents.loading}</p>
      {:else}
        {#each hand.items as h (h.id)}
          {@const out = roleOf(h, session || hand.session) === 'out'}
          {@const other = out ? h.to : h.from}
          <div class="hf" class:out>
            <div class="hh">
              <span class="hs" aria-hidden="true">{other.charAt(0).toUpperCase()}</span>
              <span class="hw"><small>{out ? t.agents.to : t.agents.from}</small><b>{other}</b></span>
              {#if h.status !== 'delivered'}<span class="hst">{t.agents.status[h.status] ?? h.status}</span>{/if}
              <span class="ha">{when(h.at)}</span>
            </div>
            <p class="ht">{h.text}</p>
            {#if h.files.length}<div class="hfl">{#each h.files as f (f.path)}<span class="hfi" title={f.path}><i aria-hidden="true"></i>{f.name}</span>{/each}</div>{/if}
            {#if h.outcome}
              <div class="ho t-{outcomeTone(h.outcome.type)}"><span class="hoi" aria-hidden="true"><Icon name={ICON[h.outcome.type ?? ''] ?? 'circle'} size={15} /></span><span class="hot">{#if h.outcome.type}<b>{t.agents.tipo[h.outcome.type] ?? h.outcome.type}</b>{/if}{h.outcome.line ?? ''}</span></div>
            {:else if !out && h.status === 'delivered'}<div class="ho t-muted"><span class="hot">{t.agents.noOutcome}</span></div>{/if}
          </div>
        {/each}
      {/if}
    </div>
  {:else if !ln.lanes.length && !tr.length}
    <p class="none">{t.agents.none}</p>
  {:else if view === 'lanes'}
    <div class="lanes" data-testid="agenti-vista-corsie">
      <div class="axis"><span>{hm(ln.t0)}</span><span>{ln.lanes.some(l => l.running) ? t.agents.now : hm(ln.t1)}</span></div>
      {#each ln.lanes as l (l.id)}
        <div class="lane" style:--mc={l.color}>
          <div class="lt"><span class="sq" aria-hidden="true"></span><span class="ltt">{l.title}</span><span class="lm">{[l.phase, l.model ? modelName(l.model) : null, duration(Math.round(l.end - l.start))].filter(Boolean).join(' · ')}</span></div>
          <div class="trk"><span class="bar" class:run={l.running} style:left={pct(l.start)} style:width="max(6px, calc({pct(l.end)} - {pct(l.start)}))"></span></div>
        </div>
      {/each}
    </div>
  {:else}
    <div class="tree" data-testid="agenti-vista-albero">
      {#each tr as n (n.id)}{@render node(n)}{/each}
    </div>
  {/if}
</section>

{#snippet node(n: TreeNode)}
  <div class="nd" style:--mc={n.color}>
    <div class="nc">
      <span class="ni" aria-hidden="true">{initial(n)}</span>
      <span class="nm">
        <span class="nt"><b>{n.title}</b><span class="st" class:run={n.running}>{n.running ? t.agents.working : t.agents.done}</span></span>
        <span class="nx">{[n.kind === 'workflow' ? null : n.type, n.phase, n.model ? modelName(n.model) : null].filter(Boolean).join(' · ')}</span>
      </span>
      <span class="nn">
        {#if n.total}<span><b>{tokens(n.total, en)}</b><small>{n.children.length && n.tokens !== n.total ? t.agents.total : t.agents.tokens}</small></span>{/if}
        {#if n.seconds != null}<span><b>{duration(n.seconds)}</b><small>{t.agents.time}</small></span>{/if}
      </span>
    </div>
    {#if n.children.length}<div class="kids">{#each n.children as c (c.id)}{@render node(c)}{/each}</div>{/if}
  </div>
{/snippet}

<style>
  .av { display: flex; flex-direction: column; gap: 10px; padding: 12px 14px 14px; border-top: 1px solid var(--line); }
  .av:first-child { border-top: 0; }
  .avh { display: flex; align-items: baseline; gap: 8px; font-size: 14px; color: var(--text2); }
  .avh .lb { font-weight: 600; font-size: 15px; color: var(--tx); }
  .avh b { color: var(--busy); font-weight: 600; }
  .ctx { display: flex; align-items: center; gap: 10px; font-size: 13px; color: var(--text2); }
  .ct { flex: 1; height: 6px; border-radius: 3px; background: var(--high); overflow: hidden; }
  .cf { display: block; height: 100%; border-radius: 3px; }
  .cv { font: 500 13px/1 var(--mono); }
  .seg { display: flex; gap: 2px; padding: 3px; border-radius: 12px; background: var(--low); border: 1px solid var(--line); align-self: flex-start; }
  .seg button { min-height: 36px; padding: 0 16px; border-radius: 9px; font-size: 14px; font-weight: 500; color: var(--text2); transition: background-color .15s, color .15s; }
  .seg button.on { background: var(--high); color: var(--tx); box-shadow: inset 0 0 0 1px var(--line); }
  .none { margin: 0; font-size: 14px; color: var(--text2); }
  .lanes { display: flex; flex-direction: column; gap: 10px; }
  .axis { display: flex; justify-content: space-between; font: 500 11.5px/1 var(--mono); color: var(--text2); }
  .lane { display: flex; flex-direction: column; gap: 5px; }
  .lt { display: flex; align-items: baseline; gap: 8px; min-width: 0; font-size: 14px; }
  .sq { width: 9px; height: 9px; border-radius: 3px; background: var(--mc); flex: none; align-self: center; }
  .ltt { flex: 1; min-width: 0; overflow-wrap: anywhere; }
  .lm { flex: none; font: 12px/1.2 var(--mono); color: var(--text2); }
  .trk { position: relative; height: 8px; border-radius: 4px; background: var(--high); }
  .bar { position: absolute; top: 0; bottom: 0; border-radius: 4px; background: color-mix(in srgb, var(--mc) 70%, transparent); }
  .bar.run { background: var(--mc); box-shadow: 0 0 0 1px color-mix(in srgb, var(--mc) 50%, transparent), 0 0 10px color-mix(in srgb, var(--mc) 45%, transparent); }
  .tree { display: flex; flex-direction: column; gap: 8px; }
  .nd { display: flex; flex-direction: column; gap: 8px; }
  .nc { display: flex; align-items: center; gap: 12px; padding: 10px 12px; border-radius: 14px; background: var(--low); border: 1px solid var(--line); }
  .ni { width: 32px; height: 32px; border-radius: 9px; display: grid; place-items: center; flex: none; font: 700 14px/1 var(--display); color: var(--mc); background: color-mix(in srgb, var(--mc) 14%, var(--high)); border: 1px solid color-mix(in srgb, var(--mc) 40%, transparent); }
  .nm { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
  .nt { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; font-size: 14.5px; }
  .nt b { font-weight: 600; overflow-wrap: anywhere; }
  .st { padding: 1px 7px; border-radius: 6px; font-size: 11.5px; font-weight: 600; color: var(--text2); background: var(--high); }
  .st.run { color: var(--good); background: color-mix(in srgb, var(--good) 16%, transparent); }
  .nx { font: 12px/1.3 var(--mono); color: var(--text2); overflow-wrap: anywhere; }
  .nn { display: flex; gap: 14px; flex: none; text-align: right; }
  .nn span { display: flex; flex-direction: column; gap: 2px; }
  .nn b { font: 600 13.5px/1 var(--mono); }
  .nn small { font: 500 10.5px/1 var(--mono); letter-spacing: .08em; text-transform: uppercase; color: var(--text2); }
  .hfs { display: flex; flex-direction: column; gap: 8px; }
  .hf { display: flex; flex-direction: column; gap: 6px; padding: 10px 12px; border-radius: 14px; background: var(--low); border: 1px solid var(--line); border-left: 2px solid var(--busy); }
  .hf.out { border-left-color: var(--line); }
  .hh { display: flex; align-items: center; gap: 10px; }
  .hs { width: 28px; height: 28px; border-radius: 8px; display: grid; place-items: center; flex: none; font: 700 13px/1 var(--display); color: var(--tx); background: var(--high); border: 1px solid var(--line); }
  .hw { flex: 1; min-width: 0; display: flex; align-items: baseline; gap: 6px; font-size: 14.5px; }
  .hw small { font-size: 12px; color: var(--text2); }
  .hw b { font-weight: 600; overflow-wrap: anywhere; }
  .hst { flex: none; padding: 1px 7px; border-radius: 6px; font-size: 11.5px; font-weight: 600; color: var(--wait); background: color-mix(in srgb, var(--wait) 14%, transparent); }
  .ha { flex: none; font: 12px/1 var(--mono); color: var(--text2); }
  .ht { margin: 0; font-size: 14px; color: var(--tx); overflow-wrap: anywhere; }
  .hfl { display: flex; flex-wrap: wrap; gap: 6px; }
  .hfi { display: inline-flex; align-items: center; gap: 6px; max-width: 100%; padding: 3px 8px; border-radius: 8px; font: 12px/1.3 var(--mono); color: var(--text2); background: var(--high); overflow-wrap: anywhere; }
  .hfi i { width: 7px; height: 7px; flex: none; transform: rotate(45deg); border-radius: 1px; background: var(--tint-blue); }
  .ho { display: flex; align-items: flex-start; gap: 8px; padding-top: 6px; border-top: 1px solid var(--line); font-size: 13.5px; color: var(--text2); }
  .ho b { margin-right: 6px; font-weight: 600; }
  .hoi { display: inline-flex; flex: none; margin-top: 1px; }
  .hot { min-width: 0; overflow-wrap: anywhere; }
  .ho.t-good .hoi, .ho.t-good b { color: var(--good); }
  .ho.t-wait .hoi, .ho.t-wait b { color: var(--wait); }
  .ho.t-red .hoi, .ho.t-red b { color: var(--red); }
  .ho.t-busy .hoi, .ho.t-busy b { color: var(--busy); }
  .kids { display: flex; flex-direction: column; gap: 8px; margin-left: 14px; padding-left: 14px; border-left: 1.5px solid var(--line); }
</style>
