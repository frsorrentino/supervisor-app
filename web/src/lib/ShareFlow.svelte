<script lang="ts">
  // Contratto 1.177: il giro di una condivisione nuova, gemello di ShareFlow in ShareUi.kt: (la scelta della cartella) → modulo →
  // `share_create` → QR. Un rifiuto del relay resta sul modulo col suo testo.
  import { t } from './t'
  import type { CmdResult, State } from './contract'
  import { shareInvite, type ShareInvite, type ShareSettings } from './shares'
  import ShareForm from './ShareForm.svelte'
  import ShareQr from './ShareQr.svelte'

  let { st, folder, run, link, onClose }: {
    st: State; folder: string | null; link: string; onClose: () => void
    run: (op: 'share_create', arg: string | null, text: string | null, settings?: ShareSettings) => Promise<CmdResult | null>
  } = $props()

  // svelte-ignore state_referenced_locally
  let dir = $state(folder)
  let busy = $state(false)
  let error = $state<string | null>(null)
  let made = $state<{ name: string; invite: ShareInvite; settings: ShareSettings } | null>(null)
  const favs = $derived((st.favorites ?? []).filter(f => !f.missing).sort((a, b) => Number(b.group) - Number(a.group)))
  async function create(name: string, s: ShareSettings) {
    if (!dir) return
    busy = true; error = null
    const r = await run('share_create', dir, name, s)
    busy = false
    if (!r) error = t.noAnswer
    else if (!r.ok) error = r.text
    else { const inv = shareInvite(r.text); if (inv) made = { name, invite: inv, settings: s }; else error = r.text }
  }
</script>

{#if !dir}
  <div class="page" data-testid="accessi-scegli">
    <header><button class="ic" aria-label={t.back} onclick={onClose}>←</button><h1>{t.aclsPick}</h1></header>
    <div class="body">
      {#if favs.length === 0}<p class="intro">{t.aclsPickEmpty}</p>{/if}
      <div class="card">{#each favs as f (f.path)}<button class="row" onclick={() => (dir = f.path)}><b>{f.name}</b><small>{f.path.split('/').slice(-2).join('/')}</small></button>{/each}</div>
    </div>
  </div>
{:else if made}
  <ShareQr name={made.name} folder={dir} invite={made.invite} settings={made.settings} {link} {onClose} onAgain={() => (made = null)} />
{:else}
  <ShareForm folder={dir} {busy} {onClose} onSubmit={(n, s) => void create(n, s)} />
  {#if error}<div class="err" role="alert"><span>{error}</span><button onclick={() => (error = null)}>OK</button></div>{/if}
{/if}

<style>
  .page { position: fixed; inset: 0; z-index: 60; background: var(--bg); color: var(--text); display: flex; flex-direction: column; max-width: 640px; margin: 0 auto; }
  header { display: flex; align-items: center; gap: 8px; height: 56px; padding: 0 8px; }
  header h1 { font: 600 22px/1.2 var(--display, inherit); margin: 0; }
  .ic { width: 44px; height: 44px; font-size: 24px; color: var(--text); }
  .body { flex: 1; overflow-y: auto; padding: 0 16px 24px; }
  .intro { color: var(--text2); margin: 6px; }
  .card { background: var(--low); border: 1px solid var(--line); border-radius: 20px; overflow: hidden; display: flex; flex-direction: column; }
  .row { display: flex; flex-direction: column; align-items: flex-start; gap: 2px; padding: 14px 18px; color: var(--text); text-align: left; }
  .row + .row { border-top: 1px solid var(--line); }
  .row small { color: var(--text2); }
  .err { position: fixed; z-index: 62; left: 16px; right: 16px; bottom: 90px; max-width: 600px; margin: 0 auto; display: flex; gap: 12px; align-items: center; padding: 14px 18px; border-radius: 16px; background: var(--surface); color: var(--text); box-shadow: 0 8px 30px rgb(0 0 0 / .4); }
  .err span { flex: 1; }
  .err button { font-weight: 600; color: var(--text); }
</style>
