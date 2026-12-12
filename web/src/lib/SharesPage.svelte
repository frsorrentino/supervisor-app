<script lang="ts">
  // Contratto 1.177: «Accessi condivisi» (bozza franz-accessi.png), gemello di SharesPage in ShareUi.kt: carica `shares`, cambia le
  // impostazioni con `share_set`, toglie con `share_revoke` dopo la conferma, e da qui si condivide un'altra cartella.
  import { onMount } from 'svelte'
  import { t } from './t'
  import type { CmdResult, State } from './contract'
  import { shareEntries, type ShareEntry, type ShareSettings } from './shares'
  import { whenText } from './whenText'
  import ShareForm from './ShareForm.svelte'
  import ShareFlow from './ShareFlow.svelte'

  let { st, run, link, onBack, say }: {
    st: State; run: (op: 'shares' | 'share_set' | 'share_revoke' | 'share_create', arg: string | null, text: string | null, settings?: ShareSettings) => Promise<CmdResult | null>
    link: string; onBack: () => void; say: (x: string) => void
  } = $props()

  let entries = $state<ShareEntry[] | null>(null)
  let error = $state<string | null>(null)
  let editing = $state<ShareEntry | null>(null)
  let another = $state(false)
  async function load() {
    const r = await run('shares', null, null)
    if (!r) error = t.noAnswer
    else if (!r.ok) error = r.text
    else { entries = shareEntries(r.text); error = null }
  }
  onMount(load)
  const rel = (p: string) => p.split('/').filter(Boolean).slice(-2).join('/')
  const day = (at: number | null | undefined) => at ? new Date(at * 1000).toLocaleDateString('it-IT') : null
  const fmt = (x: number) => (Number.isInteger(x) ? String(x) : x.toFixed(1).replace('.', ','))
  const can = (s: ShareSettings) => [s.new_sessions && t.aclsCanSessions, s.new_pratiche && t.aclsCanPratiche, s.past && t.aclsCanPast].filter(Boolean).join(', ') || t.aclsCanOnlyOpen
  async function revoke(e: ShareEntry) {
    if (!confirm(t.aclsRevokeAsk(e.name))) return
    const r = await run('share_revoke', null, e.name)
    say(r ? r.text : t.noAnswer)
    if (r?.ok) void load()
  }
  async function save(e: ShareEntry, s: ShareSettings) {
    const r = await run('share_set', null, e.name, s)
    if (r?.ok) { editing = null; void load() } else say(r ? r.text : t.noAnswer)
  }
</script>

{#if another}<ShareFlow {st} folder={null} {run} {link} onClose={() => { another = false; void load() }} />
{:else if editing}{@const e = editing}<ShareForm folder={e.folder} initialName={e.name} initial={e.settings} editing onClose={() => (editing = null)} onSubmit={(_, s) => void save(e, s)} />
{:else}
<div class="page" data-testid="accessi-condivisi">
  <header><button class="ic" aria-label={t.back} onclick={onBack}>←</button><h1>{t.aclsTitle}</h1></header>
  <div class="body">
    <p class="intro">{t.aclsIntro}</p>
    {#if error}<p class="err">{error}</p>
    {:else if entries == null}<p class="intro">{t.aclsLoading}</p>
    {:else if entries.length === 0}<p class="intro">{t.aclsEmpty}</p>
    {:else}
      {#each entries as e (e.name)}
        <article class="card" data-testid="accesso-{e.name}">
          <div class="top"><span class="av">{e.name.slice(0, 1).toUpperCase()}</span>
            <span class="who"><b>{e.name}</b><small class="mono">{rel(e.folder)}</small></span>
            <span class="st" class:on={e.devices.length > 0}><i></i>{e.devices.length ? t.aclsActive : t.aclsWaiting}</span></div>
          <dl>
            {#if day(e.since)}<dt>{t.aclsSince}</dt><dd>{day(e.since)}</dd>{/if}
            {#if e.last_used}<dt>{t.aclsLast}</dt><dd>{whenText(e.last_used, Date.now() / 1000)}</dd>{/if}
            {#if e.week_pct != null}<dt>{t.aclsWeek}</dt><dd class="wk"><span>{t.aclsWeekQuota(fmt(e.week_pct))}</span>
              {#if e.settings.quota_week}<span class="bar"><i style:width="{Math.min(100, e.week_pct / e.settings.quota_week * 100)}%"></i></span><span>{t.aclsWeekCap(String(Math.floor(e.week_pct * 100 / e.settings.quota_week)))}</span>{/if}</dd>{/if}
            <dt>{t.aclsCan}</dt><dd>{can(e.settings)}</dd>
            <dt>{t.aclsExpires}</dt><dd>{e.settings.expires ? e.settings.expires.split('-').reverse().join('/') : t.aclNever}</dd>
          </dl>
          <div class="acts"><button class="pill" onclick={() => (editing = e)}>{t.aclsSettings}</button><span></span><button class="pill red" data-testid="accesso-togli" onclick={() => void revoke(e)}>{t.aclsRevoke}</button></div>
        </article>
      {/each}
    {/if}
    <button class="line" data-testid="accessi-altra" onclick={() => (another = true)}>+ {t.aclsAnother}</button>
    <p class="note">ⓘ {t.aclsNote}</p>
  </div>
</div>
{/if}

<style>
  .page { position: fixed; inset: 0; z-index: 60; background: var(--bg); color: var(--text); display: flex; flex-direction: column; max-width: 640px; margin: 0 auto; }
  header { display: flex; align-items: center; gap: 8px; height: 56px; padding: 0 8px; }
  header h1 { font: 600 22px/1.2 var(--display, inherit); margin: 0; }
  .ic { width: 44px; height: 44px; font-size: 24px; color: var(--text); }
  .body { flex: 1; overflow-y: auto; padding: 0 16px 24px; display: flex; flex-direction: column; gap: 14px; }
  .intro { color: var(--text2); margin: 6px; line-height: 1.4; }
  .err { color: var(--gone, #FF5A5F); margin: 6px; }
  .card { background: var(--low); border: 1px solid var(--line); border-radius: 20px; padding: 18px; }
  .top { display: flex; align-items: center; gap: 14px; }
  .av { width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; background: color-mix(in srgb, #c6a8f2 22%, transparent); color: #c6a8f2; font: 600 19px/1 var(--display, inherit); }
  .who { flex: 1; display: flex; flex-direction: column; }
  .who b { font: 600 20px/1.2 var(--display, inherit); }
  .who small { color: var(--text2); }
  .st { color: var(--wait, #F5B041); display: flex; align-items: center; gap: 6px; }
  .st i { width: 9px; height: 9px; border-radius: 50%; background: currentColor; }
  .st.on { color: var(--good, #4ADE80); }
  dl { display: grid; grid-template-columns: 104px 1fr; gap: 6px 0; margin: 12px 0; }
  dt { color: var(--text2); }
  dd { margin: 0; }
  .wk { display: flex; align-items: center; gap: 10px; color: var(--text2); flex-wrap: wrap; }
  .bar { flex: 1; min-width: 60px; height: 8px; border-radius: 999px; background: var(--surface); overflow: hidden; }
  .bar i { display: block; height: 100%; background: #c6a8f2; border-radius: 999px; }
  .acts { display: flex; gap: 10px; }
  .acts span { flex: 1; }
  .pill { padding: 11px 18px; border-radius: 999px; background: var(--surface); color: var(--text); font-weight: 600; }
  .pill.red { background: none; border: 1px solid var(--gone, #FF5A5F); color: var(--gone, #FF5A5F); }
  .line { min-height: 56px; border-radius: 999px; border: 1px solid var(--line); color: var(--text); font: 600 16px/1 var(--display, inherit); }
  .note { color: var(--text2); margin: 0 6px; line-height: 1.4; }
</style>
