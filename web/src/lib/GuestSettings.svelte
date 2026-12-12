<script lang="ts">
  // Contratto 1.177: le impostazioni minime dell'ospite (bozza ospite-impostazioni.png), gemelle di GuestSettingsScreen: chi è e il
  // consumo, il tema, «Esci da questo accesso». Le notifiche della web restano quelle del browser.
  import { t } from './t'
  import type { Guest } from './contract'

  let { g, theme, onTheme, onBack, onExit }: { g: Guest; theme: string; onTheme: () => void; onBack: () => void; onExit: () => void } = $props()
  const pct = $derived(g.usage.pct)
</script>

<div class="page" data-testid="ospite-impostazioni">
  <header><button class="ic" aria-label={t.back} onclick={onBack}>←</button><h1>{t.settingsTitle}</h1></header>
  <div class="body">
    <div class="card me">
      <div class="top"><span class="av">{g.name.slice(0, 1).toUpperCase()}</span><span class="who"><b>{g.name}</b><small class="mono">{g.folder}</small></span></div>
      {#if pct != null}<div class="use"><span>{t.guestUsage}</span>
        {#if g.usage.cap}<span class="bar"><i style:width="{Math.min(100, pct / g.usage.cap * 100)}%"></i></span><span>{t.guestUsageCap(Math.floor(pct * 100 / g.usage.cap))}</span>
        {:else}<span class="fill"></span><span>{t.guestUsagePct(Math.floor(pct))}</span>{/if}</div>{/if}
      <small>{t.guestCapOwner}</small>
    </div>
    <h2>{t.guestLook}</h2>
    <button class="card row" onclick={onTheme}><b>{t.guestTheme}</b><span>{theme}</span></button>
    <button class="card row exit" data-testid="ospite-esci" onclick={() => { if (confirm(`${t.guestExit}?\n${t.guestExitSub}`)) onExit() }}>
      <span class="col"><b>{t.guestExit}</b><small>{t.guestExitSub}</small></span></button>
  </div>
</div>

<style>
  .page { position: fixed; inset: 0; z-index: 60; background: var(--bg); color: var(--text); display: flex; flex-direction: column; max-width: 640px; margin: 0 auto; }
  header { display: flex; align-items: center; gap: 8px; height: 56px; padding: 0 8px; }
  header h1 { font: 600 22px/1.2 var(--display, inherit); margin: 0; }
  .ic { width: 44px; height: 44px; font-size: 24px; color: var(--text); }
  .body { flex: 1; overflow-y: auto; padding: 0 16px 24px; display: flex; flex-direction: column; gap: 12px; }
  .card { background: var(--low); border: 1px solid var(--line); border-radius: 20px; padding: 18px; color: var(--text); text-align: left; }
  .me { display: flex; flex-direction: column; gap: 12px; }
  .top { display: flex; align-items: center; gap: 14px; }
  .av { width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; background: color-mix(in srgb, #c6a8f2 22%, transparent); color: #c6a8f2; font: 600 19px/1 var(--display, inherit); }
  .who { display: flex; flex-direction: column; }
  .who b { font: 600 20px/1.2 var(--display, inherit); }
  small, .who small { color: var(--text2); }
  .use { display: flex; align-items: center; gap: 14px; color: var(--text2); }
  .bar { flex: 1; height: 8px; border-radius: 999px; background: var(--surface); overflow: hidden; }
  .bar i { display: block; height: 100%; background: #c6a8f2; }
  .fill { flex: 1; }
  h2 { font: 600 13px/1.2 var(--display, inherit); letter-spacing: .1em; text-transform: uppercase; color: var(--text2); margin: 10px 6px 0; }
  .row { display: flex; align-items: center; gap: 12px; }
  .row b { flex: 1; font-weight: 500; }
  .row span { color: var(--text2); }
  .exit .col { display: flex; flex-direction: column; gap: 2px; }
  .exit b { color: var(--gone, #FF5A5F); }
</style>
