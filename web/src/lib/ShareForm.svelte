<script lang="ts">
  // Contratto 1.177 (app-ospite-12-12): il modulo dell'accesso limitato (bozza franz-condividi.png), gemello di ShareFormScreen in
  // ShareUi.kt. Nome, tetto della settimana e cosa succede al tetto, cosa può fare, scadenza e avvisi; un solo bottone pieno.
  import { t } from './t'
  import { defaultShareSettings, type ShareSettings } from './shares'

  let { folder, initialName = '', initial = { ...defaultShareSettings(), quota_week: 20 }, editing = false, busy = false, onClose, onSubmit }: {
    folder: string; initialName?: string; initial?: ShareSettings; editing?: boolean; busy?: boolean
    onClose: () => void; onSubmit: (name: string, s: ShareSettings) => void
  } = $props()

  // svelte-ignore state_referenced_locally
  let name = $state(initialName)
  // svelte-ignore state_referenced_locally
  let s = $state<ShareSettings>({ ...initial, alerts: [...initial.alerts] })
  // app-condividi-nome-28-12: il tasto resta acceso; toccato senza nome porta al campo e dice che cosa manca.
  let nameEl: HTMLInputElement | undefined = $state()
  let tried = $state(false)
  const missing = $derived(tried && !name.trim())
  function submit() {
    if (!name.trim()) { tried = true; nameEl?.focus(); return }
    onSubmit(name.trim(), $state.snapshot(s))
  }
  const rel = $derived(folder.split('/').filter(Boolean).slice(-2).join('/'))
  const last = $derived(folder.split('/').filter(Boolean).pop() ?? folder)
  const alert = (k: 'apertura' | 'tetto', on: boolean) => { s.alerts = on ? [...new Set([...s.alerts, k])] : s.alerts.filter(a => a !== k) }
</script>

<div class="page" data-testid="condividi-modulo">
  <header><button class="ic" aria-label={t.back} onclick={onClose}>{editing ? '←' : '×'}</button><h1>{editing ? name : t.aclTitle}</h1></header>
  <div class="body">
    {#if !editing}<p class="intro">{t.aclIntro('\u0000').split('\u0000')[0]}<b>{rel}</b>{t.aclIntro('\u0000').split('\u0000')[1]}</p>{/if}
    <div class="card">
      {#if !editing}<label class="row"><span class="k">{t.aclName}</span><input data-testid="condividi-nome" bind:this={nameEl} bind:value={name} maxlength="40" autocomplete="off" required aria-invalid={missing ? 'true' : 'false'} aria-describedby={missing ? 'condividi-nome-manca' : undefined} /></label>
        {#if missing}<p class="miss" id="condividi-nome-manca">{t.aclNameMissing}</p>{/if}{/if}
      <div class="cap">
        <div class="ct"><b>{t.aclCap}</b><span class="lil">{s.quota_week ? `${s.quota_week}%` : t.aclCapNone}</span></div>
        <small>{t.aclCapSub}</small>
        <input type="range" min="0" max="100" step="5" value={s.quota_week ?? 0} data-testid="condividi-tetto"
          oninput={(e) => { const v = +(e.currentTarget as HTMLInputElement).value; s.quota_week = v > 0 ? v : null }} />
        <div class="seg" role="radiogroup">
          <button role="radio" aria-checked={s.at_cap === 'avviso'} class:on={s.at_cap === 'avviso'} onclick={() => (s.at_cap = 'avviso')}>{t.aclAtCapWarn}</button>
          <button role="radio" aria-checked={s.at_cap === 'stop'} class:on={s.at_cap === 'stop'} onclick={() => (s.at_cap = 'stop')}>{t.aclAtCapStop}</button>
        </div>
      </div>
    </div>
    <h2>{t.aclCan}</h2>
    <div class="card">
      <label class="sw"><span><b>{t.aclNewSessions}</b></span><input type="checkbox" role="switch" bind:checked={s.new_sessions} /></label>
      <label class="sw"><span><b>{t.aclNewPratiche}</b><small>{t.aclNewPraticheSub(last)}</small></span><input type="checkbox" role="switch" bind:checked={s.new_pratiche} /></label>
      <label class="sw"><span><b>{t.aclPast}</b><small>{t.aclPastSub}</small></span><input type="checkbox" role="switch" bind:checked={s.past} /></label>
    </div>
    <h2>{t.aclTime}</h2>
    <div class="card">
      <label class="sw"><span><b>{t.aclExpires}</b><small>{s.expires ? '' : t.aclNever}</small></span>
        <input type="date" value={s.expires ?? ''} onchange={(e) => (s.expires = (e.currentTarget as HTMLInputElement).value || null)} /></label>
      <label class="sw"><span><b>{t.aclAlertOpen}</b></span><input type="checkbox" role="switch" checked={s.alerts.includes('apertura')} onchange={(e) => alert('apertura', (e.currentTarget as HTMLInputElement).checked)} /></label>
      <label class="sw"><span><b>{t.aclAlertCap}</b></span><input type="checkbox" role="switch" checked={s.alerts.includes('tetto')} onchange={(e) => alert('tetto', (e.currentTarget as HTMLInputElement).checked)} /></label>
    </div>
  </div>
  <button class="main" data-testid="condividi-crea" disabled={busy} onclick={submit}>{editing ? t.aclSave : t.aclMakeQr}</button>
</div>

<style>
  .page { position: fixed; inset: 0; z-index: 60; background: var(--bg); color: var(--text); display: flex; flex-direction: column; max-width: 640px; margin: 0 auto; }
  header { display: flex; align-items: center; gap: 8px; height: 56px; padding: 0 8px; }
  header h1 { font: 600 22px/1.2 var(--display, inherit); margin: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .ic { width: 44px; height: 44px; font-size: 24px; color: var(--text); }
  .body { flex: 1; overflow-y: auto; padding: 0 16px 24px; }
  .intro { color: var(--text2); font-size: 15.5px; line-height: 1.4; margin: 6px 6px 14px; }
  .intro b { color: var(--text); font-weight: 500; }
  h2 { font: 600 13px/1.2 var(--display, inherit); letter-spacing: .1em; text-transform: uppercase; color: var(--text2); margin: 20px 6px 8px; }
  .card { background: var(--low); border: 1px solid var(--line); border-radius: 20px; overflow: hidden; }
  .row, .sw { display: flex; align-items: center; gap: 12px; padding: 14px 18px; }
  .row + .cap, .miss + .cap, .sw + .sw { border-top: 1px solid var(--line); }
  .row .k { flex: 1; font-weight: 500; }
  .row input { width: 50%; padding: 10px 12px; border-radius: 12px; border: 1px solid var(--line); background: var(--bg); color: var(--text); font: inherit; }
  .row input[aria-invalid='true'] { border-color: var(--red); }
  .miss { margin: -6px 18px 12px; text-align: right; color: var(--red); font-size: 14px; line-height: 1.35; }
  .sw span { flex: 1; display: flex; flex-direction: column; gap: 2px; }
  .sw b { font-weight: 500; }
  small { color: var(--text2); font-size: 13.5px; }
  .cap { padding: 14px 18px; display: flex; flex-direction: column; gap: 4px; }
  .ct { display: flex; justify-content: space-between; }
  .lil { color: #c6a8f2; font-weight: 600; }
  input[type=range] { accent-color: #c6a8f2; margin: 8px 0; }
  input[type=checkbox] { accent-color: #c6a8f2; width: 22px; height: 22px; }
  input[type=date] { background: var(--bg); color: var(--text); border: 1px solid var(--line); border-radius: 10px; padding: 6px 8px; font: inherit; color-scheme: dark; }
  .seg { display: flex; border: 1px solid var(--line); border-radius: 999px; padding: 3px; }
  .seg button { flex: 1; padding: 10px; border-radius: 999px; color: var(--text2); font-weight: 600; }
  .seg button.on { background: var(--surface); color: var(--text); }
  .main { margin: 12px 16px calc(16px + env(safe-area-inset-bottom, 0px)); min-height: 56px; border-radius: 999px; background: var(--text); color: var(--bg); font: 600 17px/1 var(--display, inherit); }
  .main:disabled { opacity: .45; }
</style>
