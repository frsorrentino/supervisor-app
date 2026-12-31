<script lang="ts">
  import { onMount } from 'svelte'
  import type { Subagents } from './contract'
  import { lang } from './lang'
  import { lanes, tree, type TreeNode } from './agentViews'
  import { duration, summary, tokens } from './subagents'
  import { modelName } from './conti'
  import { t } from './t'

  // Le viste agenti della sessione (Franz 16/12 via master, opzione A; in fondo dal 22/12): nella scheda Dettagli quando la sessione ha lanciato
  // sottoagenti. «Agenti · 2 al lavoro, 5 finiti», la barra del contesto, poi Corsie | Albero (mockup viste-agenti.html, palette del
  // 15/12 coi colori dei modelli). Le righe arrivano dallo stato; all'apertura l'op `subagents` porta l'elenco intero (fino a 30).
  // Il contratto non ha prezzi: il costo di un agente sono i suoi token. Gli scambi con le altre sessioni stanno nelle chat: qui una terza
  // vista c'è stata fino al 31/12, e Franz l'ha tolta (app-togli-passaggi-31-12).
  let { subs, ctx = null, now, onAll = null }: {
    subs: Subagents; ctx?: number | null; now: number; onAll?: (() => Promise<Subagents | null>) | null
  } = $props()

  type View = 'lanes' | 'tree'
  const KEY = 'sessione-viste-agenti'
  let view = $state<View>((() => { try { return localStorage.getItem(KEY) === 'tree' ? 'tree' : 'lanes' } catch { return 'lanes' } })())
  function setView(v: View) { view = v; try { localStorage.setItem(KEY, v) } catch { /* resta per questa visita */ } }
  let full = $state<Subagents | null>(null)
  onMount(() => { if (onAll && subs.n > subs.items.length) void onAll().then(r => { if (r) full = r }).catch(() => {}) })
  const items = $derived((full ?? subs).items ?? [])
  const sum = $derived(summary(subs))
  const ln = $derived(lanes(items, now))
  const tr = $derived(tree(items, now))
  const en = lang === 'en'
  const pct = (x: number) => `${((x - ln.t0) / (ln.t1 - ln.t0)) * 100}%`
  const hm = (x: number) => new Date(x * 1000).toLocaleTimeString(en ? 'en-GB' : 'it-IT', { hour: '2-digit', minute: '2-digit' })
  const ctxTone = $derived(ctx == null ? '' : ctx >= 80 ? 'var(--red)' : ctx >= 60 ? 'var(--wait)' : 'var(--busy)')
  const initial = (n: TreeNode) => (n.kind === 'workflow' ? 'W' : (n.type ?? n.title).charAt(0).toUpperCase())
</script>

<section class="av" data-testid="agenti">
  <div class="avh"><span class="lb">{t.agents.title}</span><span class="sm">{#if sum.running}<b>{t.subagentsSum(sum.running, 0)}</b>{sum.done ? ', ' : ''}{/if}{t.subagentsSum(0, sum.done)}</span></div>
  {#if ctx != null}
    <div class="ctx" data-testid="agenti-contesto">
      <span class="cl">{t.agents.ctx}</span>
      <span class="ct"><span class="cf" style:width="{Math.max(0, Math.min(100, ctx))}%" style:background={ctxTone}></span></span>
      <span class="cv" style:color={ctx >= 60 ? ctxTone : null}>{ctx}%</span>
    </div>
  {/if}
  <div class="seg" role="tablist" aria-label={t.agents.views}>
    <button role="tab" aria-selected={view === 'lanes'} class:on={view === 'lanes'} data-testid="agenti-corsie" onclick={() => setView('lanes')}>{t.agents.lanes}</button>
    <button role="tab" aria-selected={view === 'tree'} class:on={view === 'tree'} data-testid="agenti-albero" onclick={() => setView('tree')}>{t.agents.tree}</button>
  </div>

  {#if !ln.lanes.length && !tr.length}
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
  .kids { display: flex; flex-direction: column; gap: 8px; margin-left: 14px; padding-left: 14px; border-left: 1.5px solid var(--line); }
</style>
