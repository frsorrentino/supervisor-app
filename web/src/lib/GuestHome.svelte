<script lang="ts">
  // Contratto 1.177 (app-ospite-12-12): la home dell'ospite, a elenco (bozza home-a-elenco.png scelta da Franz il 12/12 07:29),
  // gemella di GuestHomeScreen in GuestUi.kt: chi è e il consumo, «Per te» con le domande, le pratiche con la ricerca, «Nuova pratica».
  import { t } from './t'
  import type { Guest, State } from './contract'
  import { filterPratiche, guestBlock, perTe, pratiche, type Pratica } from './guestHome'
  import { whenText } from './whenText'

  let { st, g, now, staleMin = null, onOpen, onPratica, onAnswer, onNew, onSettings, startQuery = null }: {
    st: State; g: Guest; now: number; staleMin?: number | null; startQuery?: string | null
    onOpen: (session: string) => void; onPratica: (p: Pratica) => void; onAnswer: (session: string, n: number) => void
    onNew: () => void; onSettings: () => void
  } = $props()

  // svelte-ignore state_referenced_locally
  let searching = $state(startQuery != null)
  // svelte-ignore state_referenced_locally
  let q = $state(startQuery ?? '')
  const block = $derived(guestBlock(g))
  const all = $derived(pratiche(st))
  const list = $derived(filterPratiche(all, q))
  const asks = $derived(perTe(st))
  const pct = $derived(g.usage.pct)
  const cap = $derived(g.usage.cap)
</script>

<div class="gh" data-testid="ospite-home">
  <header>
    <div class="ti"><h1>{t.guestTitle}</h1><p class="who">🔒 {t.guestWho(g.name, g.folder)}</p></div>
    <button class="av" data-testid="ospite-impostazioni-apri" aria-label={t.settingsTitle} onclick={onSettings}>{g.name.slice(0, 1).toUpperCase()}</button>
  </header>
  {#if pct != null}
    <div class="use"><span>{t.guestUsage}</span>
      {#if cap}<span class="bar"><i style:width="{Math.min(100, pct / cap * 100)}%"></i></span><span class:warn={g.usage.near || g.usage.at_cap}>{t.guestUsageCap(Math.floor(pct * 100 / cap))}</span>
      {:else}<span class="fill"></span><span>{t.guestUsagePct(Math.floor(pct))}</span>{/if}</div>
  {/if}
  {#if block === 'expired'}<p class="banner" data-testid="ospite-avviso">{t.guestExpired}</p>
  {:else if block === 'at_cap'}<p class="banner" data-testid="ospite-avviso">{t.guestAtCap}</p>
  {:else if staleMin != null}<p class="banner" data-testid="ospite-avviso">{t.guestStale(staleMin)}</p>{/if}

  {#if asks.length}
    <h2 class="amber">{t.guestForYou(asks.length)}</h2>
    {#each asks as s (s.name)}{@const qq = s.question!}
      <article class="ask" data-testid="ospite-domanda-{s.name}">
        <div class="ah"><i></i><b>{s.name}</b><span>{whenText(qq.asked_at, now)}</span></div>
        <p>{qq.text}</p>
        <div class="opts">
          {#each qq.options.slice(0, 3) as o, i (o.n)}<button class:first={i === 0} disabled={block != null} onclick={() => onAnswer(s.name, o.n)}>{o.label}</button>{/each}
          <button onclick={() => onOpen(s.name)}>{t.guestReply}</button>
        </div>
      </article>
    {/each}
  {/if}

  <div class="ph"><h2>{t.guestPratiche(all.length)}</h2><button class="se" aria-label={t.guestSearch} onclick={() => { searching = !searching; if (!searching) q = '' }}>⌕</button></div>
  {#if searching}<input class="q" data-testid="ospite-cerca" placeholder={t.guestSearch} bind:value={q} />{/if}
  <div class="rows">
    {#if list.length === 0}<p class="none">{all.length ? t.guestNoneFound : t.guestNone}</p>{/if}
    {#each list as p (p.path)}
      <button class="row" data-testid="ospite-pratica-{p.name}" onclick={() => (p.session ? onOpen(p.session) : onPratica(p))}>
        <i class="dot {p.kind}"></i>
        <span class="col"><span class="l1"><b>{p.name}</b>{#if p.at > 0}<small>{whenText(p.at, now)}</small>{/if}</span>{#if p.line}<small class="ln">{p.line}</small>{/if}</span>
      </button>
    {/each}
  </div>
  {#if g.settings.new_pratiche && block == null}<button class="new" data-testid="ospite-nuova-pratica" onclick={onNew}>+ {t.guestNewPratica}</button>{/if}
</div>

<style>
  .gh { max-width: 640px; margin: 0 auto; padding: 20px 16px 110px; color: var(--text); }
  header { display: flex; align-items: flex-start; gap: 12px; }
  .ti { flex: 1; min-width: 0; }
  h1 { font: 700 32px/1.1 var(--display, inherit); margin: 0; }
  .who { color: #c6a8f2; margin: 4px 0 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .av { width: 48px; height: 48px; border-radius: 50%; background: color-mix(in srgb, #c6a8f2 22%, transparent); color: #c6a8f2; font: 600 20px/1 var(--display, inherit); }
  .use { display: flex; align-items: center; gap: 14px; margin-top: 14px; color: var(--text2); }
  .bar { flex: 1; height: 8px; border-radius: 999px; background: var(--surface); overflow: hidden; }
  .bar i { display: block; height: 100%; background: #c6a8f2; border-radius: 999px; }
  .fill { flex: 1; }
  .warn { color: var(--wait, #F5B041); }
  .banner { margin: 14px 0 0; padding: 14px; border-radius: 16px; color: var(--wait, #F5B041); background: color-mix(in srgb, var(--wait, #F5B041) 12%, transparent); }
  h2 { font: 600 16px/1.2 var(--display, inherit); letter-spacing: .08em; text-transform: uppercase; color: var(--text2); margin: 22px 4px 12px; }
  h2.amber { color: var(--wait, #F5B041); }
  .ask { border: 1px solid color-mix(in srgb, var(--wait, #F5B041) 45%, transparent); background: color-mix(in srgb, var(--wait, #F5B041) 8%, var(--bg)); border-radius: 20px; padding: 18px; margin-bottom: 10px; }
  .ah { display: flex; align-items: center; gap: 12px; }
  .ah i { width: 12px; height: 12px; border-radius: 50%; background: var(--wait, #F5B041); }
  .ah b { flex: 1; color: var(--wait, #F5B041); font: 600 19px/1.2 var(--display, inherit); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .ah span { color: var(--text2); }
  .ask p { font-size: 17px; line-height: 1.4; margin: 10px 0 14px; }
  .opts { display: flex; flex-wrap: wrap; gap: 10px; }
  .opts button { padding: 12px 20px; border-radius: 999px; background: var(--surface); color: var(--text); font: 600 16px/1.2 var(--display, inherit); }
  .opts button.first { background: var(--wait, #F5B041); color: #1a1205; }
  .ph { display: flex; align-items: center; }
  .ph h2 { flex: 1; }
  .se { width: 44px; height: 44px; font-size: 24px; color: var(--text2); }
  .q { width: 100%; box-sizing: border-box; margin-bottom: 10px; padding: 12px 14px; border-radius: 14px; border: 1px solid var(--line); background: var(--low); color: var(--text); font: inherit; }
  .rows { background: var(--low); border: 1px solid var(--line); border-radius: 20px; overflow: hidden; }
  .none { color: var(--text2); padding: 18px; margin: 0; }
  .row { display: flex; align-items: center; gap: 18px; width: 100%; padding: 14px 18px; text-align: left; color: var(--text); }
  .row + .row { border-top: 1px solid var(--line); }
  .dot { width: 12px; height: 12px; border-radius: 50%; flex: none; box-sizing: border-box; }
  .dot.asking { background: var(--wait, #F5B041); }
  .dot.working { background: var(--busy, #7FA7E8); }
  .dot.idle { background: var(--text2); }
  .dot.closed { border: 2px solid var(--text2); }
  .col { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
  .l1 { display: flex; gap: 10px; align-items: baseline; }
  .l1 b { flex: 1; font: 600 19px/1.2 var(--display, inherit); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  small { color: var(--text2); font-size: 14.5px; }
  .ln { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .new { position: fixed; left: 16px; right: 16px; bottom: calc(16px + env(safe-area-inset-bottom, 0px)); max-width: 608px; margin: 0 auto; min-height: 60px; border-radius: 999px; background: var(--text); color: var(--bg); font: 600 19px/1 var(--display, inherit); }
</style>
