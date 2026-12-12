<script lang="ts">
  import type { Favorite, State } from './contract'
  import Badge from './Badge.svelte'
  import FavGroupSheet from './FavGroupSheet.svelte'
  import { favCtx } from './favContext'
  import { favoritesOf, tapOf } from './favorites'
  import { t } from './t'
  // app-preferiti-12-12 (Franz 12/12 07:37: «inseriamo all'interno di sessioni, in coda, una sezione preferiti in cui compaiono l'elenco
  // delle sessioni aggiunte ai preferiti»): la sezione in coda a Sessioni. Le voci nell'ordine d'aggiunta; un'aperta col pallino della sua
  // sessione, un gruppo con la cartella e il numero di pratiche, una sparita attenuata. Il tocco fa quello che dice tapOf; un gruppo apre il
  // suo foglio. Tenendo premuto (o col tasto destro) il menu della voce: Riprendi o Apri, Nuova sessione, Togli dai preferiti.
  let { st }: { st: State } = $props()
  const ctx = favCtx()
  const list = $derived(favoritesOf(st))
  const sessionOf = (name?: string | null) => (name ? st.sessions.find(s => s.name === name) ?? null : null)
  let group = $state<Favorite | null>(null)
  let menu = $state<Favorite | null>(null)
  let menuDlg: HTMLDialogElement | undefined = $state()
  $effect(() => { if (menu && menuDlg && !menuDlg.open) menuDlg.showModal() })

  function tap(f: Favorite) {
    const tp = tapOf(st, f)
    if (tp.kind === 'group') group = f
    else if (tp.kind !== 'missing') ctx?.tap(f)
  }
  // La pressione lunga: 500 ms ferma; il clic che segue non tocca la voce.
  let holdTimer: ReturnType<typeof setTimeout> | null = null
  let held = false
  function down(f: Favorite, e: PointerEvent) {
    if (e.button !== 0) return
    held = false
    holdTimer = setTimeout(() => { held = true; menu = f; navigator.vibrate?.(10) }, 500)
  }
  function up() { if (holdTimer) clearTimeout(holdTimer); holdTimer = null }
  function click(f: Favorite) { if (held) { held = false; return } tap(f) }
  function closeMenu() { menuDlg?.close(); menu = null }
  const sub = (f: Favorite): string => {
    if (f.missing) return t.favMissing
    if (f.group) return t.favPratiche((f.children ?? []).length)
    const s = f.open ? sessionOf(f.session) : null
    return s ? (s.state === 'busy' ? t.favWorking : '') : t.favClosed
  }
</script>

{#if list.length}
  <section class="favs" id="home-preferiti" data-testid="home-preferiti" aria-labelledby="home-preferiti-t">
    <div class="sgroup" id="home-preferiti-t"><svg class="star" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2.5l2.9 6 6.6.9-4.8 4.6 1.2 6.5L12 17.4l-5.9 3.1 1.2-6.5L2.5 9.4l6.6-.9z" /></svg>{t.homeFavorites}<small>{list.length}</small></div>
    <div class="rows">
      {#each list as f (f.path)}
        {@const s = f.open && !f.group ? sessionOf(f.session) : null}
        {@const line = sub(f)}
        <button class="row" class:missing={f.missing} data-testid="preferito" data-path={f.path} onclick={() => click(f)} onpointerdown={(e) => down(f, e)} onpointerup={up} onpointerleave={up} onpointercancel={up}
          oncontextmenu={(e) => { e.preventDefault(); up(); menu = f }}>
          {#if s}<Badge {s} size={24} />{:else}<svg class="fold" class:g={f.group} viewBox="0 0 24 24" aria-hidden="true"><path d="M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.7-.9l-.8-1.2A2 2 0 0 0 7.9 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z" /></svg>{/if}
          <span class="col"><b>{f.name}</b>{#if line}<small>{line}</small>{/if}</span>
          {#if f.group}<svg class="chev" viewBox="0 0 24 24" aria-hidden="true"><path d="M9 6l6 6-6 6" /></svg>{/if}
        </button>
      {/each}
    </div>
  </section>
{/if}

{#if group}<FavGroupSheet {st} fav={group} onClose={() => (group = null)} />{/if}

{#if menu}{@const m = menu}{@const tp = tapOf(st, m)}
  <dialog bind:this={menuDlg} class="msheet" aria-label={m.name} data-testid="preferito-menu" onclose={() => (menu = null)} onclick={(e) => e.target === e.currentTarget && closeMenu()}>
    <div class="grab" aria-hidden="true"></div>
    <div class="mh"><b>{m.name}</b><small>{m.path.split('/').slice(-2).join('/')}</small></div>
    {#if tp.kind !== 'missing'}
      <button class="mi" onclick={() => { closeMenu(); tap(m) }}><span class="mt">{tp.kind === 'reopen' ? t.favResume : t.favOpen}</span><span class="msb">{t.favResumeSub}</span></button>
    {/if}
    {#if tp.kind === 'reopen' || tp.kind === 'launch'}
      <button class="mi" onclick={() => { closeMenu(); ctx?.launch(m) }}><span class="mt">{t.favNew}</span><span class="msb">{t.favNewSub}</span></button>
    {/if}
    {#if ctx?.share && !m.missing}{@const go = ctx.share}
      <button class="mi" data-testid="preferito-condividi" onclick={() => { const p = m.path; closeMenu(); go(p) }}><span class="mt">{t.aclMenu}</span><span class="msb">{t.aclMenuSub}</span></button>
    {/if}
    <button class="mi red" data-testid="preferito-togli" onclick={() => { closeMenu(); ctx?.remove(m.path, m.name, m.group) }}><span class="mt">{t.favRemove}</span><span class="msb">{t.favRemoveSub}</span></button>
  </dialog>
{/if}

<style>
  .favs { display: flex; flex-direction: column; gap: 6px; margin-top: 10px; scroll-margin-top: 72px; }
  .sgroup { display: flex; align-items: center; gap: 6px; padding: 2px 6px 0; font: 500 12.5px/1.2 var(--sans, inherit); letter-spacing: .1em; text-transform: uppercase; color: var(--tx3); }
  .sgroup small { font-size: 12.5px; }
  .star { width: 14px; height: 14px; fill: var(--fav, #F4C86A); stroke: none; }
  .rows { background: var(--low); border-radius: 20px; padding: 2px 14px; display: flex; flex-direction: column; }
  .row { display: flex; align-items: center; gap: 12px; min-height: 56px; padding: 8px 0; text-align: left; color: var(--text); -webkit-touch-callout: none; user-select: none; touch-action: manipulation; }
  .row + .row { border-top: 1px solid var(--line); }
  .row.missing { opacity: .55; }
  .fold { width: 24px; height: 24px; flex: none; fill: none; stroke: var(--text2); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .fold.g { stroke: var(--fav, #F4C86A); }
  .col { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
  .col b { font-size: 15.5px; font-weight: 500; overflow-wrap: anywhere; }
  .col small { font-size: 13px; color: var(--text2); }
  .chev { width: 20px; height: 20px; flex: none; fill: none; stroke: var(--tx3); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .msheet { margin: auto auto 0; border: 0; color: var(--text); background: var(--surface); padding: 8px 0 calc(16px + env(safe-area-inset-bottom, 0px)); width: min(600px, 100vw); border-radius: 28px 28px 0 0; }
  .msheet::backdrop { background: rgb(0 0 0 / .55); }
  .grab { width: 32px; height: 4px; border-radius: 2px; background: var(--line); margin: 4px auto 12px; }
  .mh { display: flex; flex-direction: column; gap: 2px; padding: 0 24px 10px; border-bottom: 1px solid var(--line); }
  .mh b { font-size: 17px; font-weight: 600; }
  .mh small { font-size: 13px; color: var(--text2); }
  .mi { display: flex; flex-direction: column; gap: 2px; width: 100%; padding: 12px 24px; text-align: left; color: var(--text); }
  .mi:hover, .mi:focus-visible { background: var(--low); outline: none; }
  .mt { font-size: 15.5px; }
  .msb { font-size: 13px; color: var(--text2); }
  .mi.red .mt { color: var(--gone, #FF5A5F); }
</style>
