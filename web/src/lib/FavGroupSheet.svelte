<script lang="ts">
  import type { Favorite, State } from './contract'
  import Badge from './Badge.svelte'
  import { favCtx } from './favContext'
  import { filterChildren } from './favorites'
  import { t } from './t'
  // app-preferiti-12-12 (bozza gruppo-b-foglio.png, scelta da Franz il 12/12 alle 07:37): un gruppo dei preferiti si apre in un foglio
  // dal basso. In testa nome, percorso e numero di pratiche, poi la ricerca e le sottocartelle dalla più recente (l'ordine del relay):
  // aperta col pallino della sessione, chiusa con la cartella. Il tocco fa quello che fa sulle voci; in fondo «Nuova pratica», che crea la
  // cartella nel gruppo (project_new, prima il percorso da confermare) e la lancia.
  let { st, fav, onClose }: { st: State; fav: Favorite; onClose: () => void } = $props()
  const ctx = favCtx()
  let dlg: HTMLDialogElement | undefined = $state()
  $effect(() => { if (dlg && !dlg.open) dlg.showModal() })
  let q = $state('')
  const kids = $derived(filterChildren(fav.children ?? [], q))
  const rel = $derived(fav.path.split('/').slice(-2).join('/'))
  const sessionOf = (name?: string | null) => (name ? st.sessions.find(s => s.name === name) ?? null : null)
  function close() { dlg?.close(); onClose() }
  function tap(i: number) { const c = kids[i]; if (!c) return; close(); ctx?.tap(c) }

  // «Nuova pratica»: nome e primo messaggio; il primo tocco chiede al PC il percorso, il secondo crea e lancia (come in Lancia).
  const NAME = /^[a-z0-9][a-z0-9._-]{0,63}$/
  let making = $state(false)
  let name = $state('')
  let first = $state('')
  let confirmPath = $state<string | null>(null)
  let refusal = $state<string | null>(null)
  let busy = $state(false)
  const nameOk = $derived(NAME.test(name.trim()) && !(fav.children ?? []).some(c => c.name === name.trim()))
  async function create() {
    if (!ctx?.newPratica || !nameOk) return
    busy = true; refusal = null
    const r = await ctx.newPratica(fav.path, name.trim(), first.trim(), confirmPath != null)
    busy = false
    if (!r) return
    if (r.text.startsWith('confirm: create ')) confirmPath = r.text.slice('confirm: create '.length).trim()
    else if (!r.ok) { refusal = r.text; confirmPath = null }
    else close()
  }
</script>

<dialog bind:this={dlg} class="gsheet" aria-labelledby="fav-group-title" data-testid="preferiti-gruppo" onclose={onClose} onclick={(e) => e.target === e.currentTarget && close()}>
  <div class="grab" aria-hidden="true"></div>
  <div class="hd">
    <svg class="fold" viewBox="0 0 24 24" aria-hidden="true"><path d="M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.7-.9l-.8-1.2A2 2 0 0 0 7.9 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z" /></svg>
    <span class="hcol"><b id="fav-group-title">{fav.name}</b><small>{rel} · {t.favPratiche((fav.children ?? []).length)}</small></span>
    <button class="x" aria-label={t.closeWord} onclick={close}><svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18" /></svg></button>
  </div>
  {#if !making}
    <label class="search"><svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16M21 21l-4.3-4.3" /></svg>
      <input type="search" bind:value={q} placeholder={t.favSearch} aria-label={t.favSearch} autocomplete="off" data-testid="preferiti-cerca" /></label>
    <div class="kids" role="list">
      {#each kids as c, i (c.path)}
        {@const s = c.open ? sessionOf(c.session) : null}
        <button class="kid" role="listitem" onclick={() => tap(i)}>
          {#if s}<Badge {s} size={22} />{:else}<svg class="kf" viewBox="0 0 24 24" aria-hidden="true"><path d="M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.7-.9l-.8-1.2A2 2 0 0 0 7.9 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z" /></svg>{/if}
          <span class="kn">{c.name}</span>{#if c.open}<small class="on">{t.favWorking}</small>{/if}
        </button>
      {:else}<p class="none">{t.favNoMatch}</p>{/each}
    </div>
    {#if ctx?.newPratica}<button class="newp" data-testid="preferiti-nuova-pratica" onclick={() => { making = true; name = q.trim().toLowerCase().replace(/\s+/g, '-'); confirmPath = null; refusal = null }}>
      <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M12 5v14M5 12h14" /></svg>{t.favNewPratica}</button>{/if}
  {:else}
    <div class="form">
      <label class="field"><span>{t.favNewName}</span><input bind:value={name} oninput={() => (confirmPath = null)} autocomplete="off" autocapitalize="none" spellcheck="false" data-testid="preferiti-nome" /></label>
      <small class="hint">{confirmPath ?? `${rel}/${name.trim() || '…'}`} · {t.favNewHint}</small>
      <label class="field"><span>{t.favNewFirst}</span><textarea rows="3" bind:value={first}></textarea></label>
      {#if refusal}<p class="refusal">{refusal}</p>{/if}
      <button class="go" disabled={busy || !nameOk} onclick={create}>{confirmPath ? t.favNewCreate : t.favNewGo}</button>
      <button class="back" onclick={() => (making = false)}>{t.cancel}</button>
    </div>
  {/if}
</dialog>

<style>
  .gsheet { margin: auto auto 0; border: 0; color: var(--text); background: var(--surface); padding: 8px 0 calc(16px + env(safe-area-inset-bottom, 0px)); width: min(600px, 100vw); max-height: 86dvh; border-radius: 28px 28px 0 0; display: flex; flex-direction: column; overscroll-behavior: contain; }
  .gsheet:not([open]) { display: none; }
  .gsheet::backdrop { background: rgb(0 0 0 / .55); }
  .grab { width: 32px; height: 4px; border-radius: 2px; background: var(--line); margin: 4px auto 10px; flex: none; }
  .hd { display: flex; align-items: center; gap: 12px; padding: 0 12px 12px 20px; }
  .fold, .kf { width: 24px; height: 24px; flex: none; fill: none; stroke: var(--fav, #F4C86A); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .kf { stroke: var(--text2); width: 22px; height: 22px; }
  .hcol { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
  .hcol b { font-size: 18px; font-weight: 600; }
  .hcol small { font-size: 13px; color: var(--text2); overflow-wrap: anywhere; }
  .x { width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; color: var(--text); flex: none; }
  .x svg, .search svg, .newp svg { fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; }
  .search { display: flex; align-items: center; gap: 10px; margin: 0 16px 8px; padding: 0 14px; height: 48px; border-radius: 24px; background: var(--low); color: var(--text2); flex: none; }
  .search input { flex: 1; min-width: 0; height: 100%; border: 0; background: none; color: var(--text); font: inherit; font-size: 16px; outline: none; }
  .kids { overflow-y: auto; padding: 0 8px; display: flex; flex-direction: column; min-height: 0; }
  .kid { display: flex; align-items: center; gap: 12px; min-height: 52px; padding: 6px 12px; border-radius: 14px; text-align: left; color: var(--text); }
  .kid:hover, .kid:focus-visible { background: var(--low); outline: none; }
  .kn { flex: 1; min-width: 0; font-size: 15.5px; overflow-wrap: anywhere; }
  .on { font-size: 13px; color: var(--busy, var(--text2)); flex: none; }
  .none { margin: 12px 20px; color: var(--text2); font-size: 14px; }
  .newp { display: flex; align-items: center; justify-content: center; gap: 8px; height: 52px; margin: 10px 16px 0; border-radius: 26px; background: var(--primary); color: var(--on-primary); font-size: 15px; font-weight: 500; flex: none; }
  .form { display: flex; flex-direction: column; gap: 12px; padding: 4px 20px 0; }
  .field { display: flex; flex-direction: column; gap: 6px; font-size: 12.5px; color: var(--text2); }
  .field input, .field textarea { font: inherit; font-size: 16px; color: var(--text); background: none; border: 1px solid rgb(255 255 255 / .25); border-radius: 12px; padding: 14px 16px; outline: none; resize: vertical; }
  .field input:focus, .field textarea:focus { border-color: var(--icon); }
  .hint { font: 12.5px/1.4 var(--mono); color: var(--text2); overflow-wrap: anywhere; }
  .refusal { margin: 0; color: var(--gone); }
  .go { height: 52px; border-radius: 26px; background: var(--primary); color: var(--on-primary); font-size: 15px; font-weight: 500; }
  .go:disabled { background: rgb(255 255 255 / .12); color: rgb(255 255 255 / .38); }
  .back { height: 44px; color: var(--icon); font-weight: 500; }
</style>
