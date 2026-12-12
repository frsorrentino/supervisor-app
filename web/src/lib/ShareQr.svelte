<script lang="ts">
  // Contratto 1.177: il QR dell'invito (bozza franz-qr.png), gemello di ShareQrScreen. Scorre «valido ancora m:ss · un solo uso»;
  // scaduto, sbiadisce e offre «Crea di nuovo».
  import { onDestroy } from 'svelte'
  import { t } from './t'
  import QrCode from './QrCode.svelte'
  import { inviteLeft, type ShareInvite, type ShareSettings } from './shares'

  let { name, folder, invite, settings, now = () => Date.now() / 1000, link, onClose, onAgain }: {
    name: string; folder: string; invite: ShareInvite; settings: ShareSettings; now?: () => number; link: string
    onClose: () => void; onAgain: () => void
  } = $props()

  // svelte-ignore state_referenced_locally
  let at = $state(now())
  const tick = setInterval(() => (at = now()), 1000)
  onDestroy(() => clearInterval(tick))
  const expired = $derived(at >= invite.expiresAt)
  let copied = $state(false)
  const summary = $derived([settings.quota_week ? `${settings.quota_week}%` : t.aclCapNone, settings.at_cap === 'stop' ? t.aclSumStop : t.aclSumWarn,
    settings.new_pratiche ? t.aclSumPraticheYes : t.aclSumPraticheNo].join(' · '))
  async function copy() {
    try { await navigator.clipboard.writeText(link); copied = true } catch { copied = false }
  }
</script>

<div class="page" data-testid="condividi-qr">
  <header><button class="ic" aria-label={t.back} onclick={onClose}>×</button><h1>{t.aclQrTitle(name)}</h1></header>
  <div class="body">
    <div class="qrbox"><QrCode text={invite.qr} dim={expired} label={t.aclQrTitle(name)} /></div>
    <p class="left" class:red={expired} data-testid="condividi-qr-tempo">⏱ {expired ? t.aclQrExpired : t.aclQrLeft(inviteLeft(invite.expiresAt, at))}</p>
    <h2>{t.aclQrHow}</h2>
    <p class="how">{t.aclQrHowSub(name, folder.split('/').filter(Boolean).pop() ?? folder)}</p>
    {#if expired}<button class="main" onclick={onAgain}>{t.aclQrAgain}</button>
    {:else}<button class="line" onclick={copy}>{copied ? t.aclLinkCopied : t.aclSendLink}</button>{/if}
    <p class="sum">{t.aclSettingsLine(summary)}</p>
  </div>
</div>

<style>
  .page { position: fixed; inset: 0; z-index: 61; background: var(--bg); color: var(--text); display: flex; flex-direction: column; max-width: 640px; margin: 0 auto; }
  header { display: flex; align-items: center; gap: 8px; height: 56px; padding: 0 8px; }
  header h1 { font: 600 22px/1.2 var(--display, inherit); margin: 0; }
  .ic { width: 44px; height: 44px; font-size: 24px; color: var(--text); }
  .body { flex: 1; overflow-y: auto; padding: 12px 20px 24px; display: flex; flex-direction: column; align-items: center; text-align: center; }
  .qrbox { width: min(268px, 80vw); background: #fff; border-radius: 22px; padding: 10px; }
  .left { margin: 14px 0 0; padding: 8px 16px; border-radius: 999px; background: var(--low); color: var(--text2); }
  .left.red { color: var(--gone, #FF5A5F); }
  h2 { font: 600 22px/1.2 var(--display, inherit); margin: 22px 0 6px; }
  .how { color: var(--text2); margin: 0 0 22px; line-height: 1.4; }
  .main, .line { width: 100%; min-height: 52px; border-radius: 999px; font: 600 16px/1 var(--display, inherit); }
  .main { background: var(--text); color: var(--bg); }
  .line { border: 1px solid var(--line); color: var(--text); }
  .sum { color: var(--text2); font: 600 14px/1.3 var(--display, inherit); margin-top: 18px; }
</style>
