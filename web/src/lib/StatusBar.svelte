<script lang="ts">
  import type { Snippet } from 'svelte'
  import IconRow from './IconRow.svelte'
  import { altDigit, type IconTab } from './iconRow'
  import { countOf, shown, TABS, toneOf, type SessionTab, type TabCounts } from './sessionTabs'
  import { barStep, END, GLYPH, GLYPH_GAP, ITEM_GAP, ITEM_GAP_SMALL, modelText, nameRoom, quotaText, quotaTone, ringTone, ROW_PAD, SHEET_PAD, TAB_PAD, TEXT, TEXT_SMALL, type BarTone } from './statusBar'
  import { t } from './t'

  // La barra della sessione (app-barra-ibrida-28-11, H1 di dalla-master/barra-ibrida-28-11.html; prima la barra C sottile): sotto il titolo,
  // e nel foglio aperto della master al posto dell'ultimo esito, la capsula della riga di icone di prima (IconRow, alta 50 con la pillola
  // elastica del Rubber dock e il nome sulla scheda aperta) con Per te, Risultati e Modifiche e i loro numeri: un tocco fa scendere la loro
  // tendina, un altro sull'aperta la richiude. Nella stessa capsula, dopo un separatore, lo stato: modello · effort, la quota delle 5 ore
  // (un orologio e «5h 11%», quanto è usato, al posto della batteria) e l'anellino del contesto: un tocco apre Dettagli. Con poco spazio lo
  // stato si riduce a passi (statusBar.barStep); le icone coi numeri restano. Alt+1…5 come prima (Chat · Per te · Risultati · Modifiche ·
  // Dettagli), Esc richiude.
  // app-barra-larga-28-11 (Franz 28/11 19:43, «la barra delle notifiche facciamola sempre width 100% con allineamento icone a sinistra e
  // stato a destra»): la capsula è sempre larga quanto la riga meno i margini, nelle sessioni e nel foglio a ogni misura; le schede a
  // sinistra, lo stato a destra, lo spazio libero in mezzo. Capsula, pillola, molle, passi e tocchi come prima.
  // app-barra-leggibile-28-11 (Franz 28/11 21:54, «un po' troppo scuro e difficile da leggere, in particolare nello stato. Meglio anche un po'
  // più grande») e app-barra-senza-capsula-28-11 (Franz 22:04, «ok con riga», variante C di dalla-master/barra-senza-capsula.html): niente
  // capsula, la riga alta 44 sul fondo della pagina o del foglio con la linea sottile sotto, la pillola della scheda aperta unica forma piena;
  // prova 1486 (Franz 23:08, «un po' troppo, serve via di mezzo»): stato a 14 e 13, icone da 22, numeri e glifi da 14, i grigi a metà strada
  // (statusBar.TEXT_MIX, ICON_MIX, GLYPH_MIX), l'ambra e il rosso i token. Prima i numeri, poi i nomi, poi il
  // modello (statusBar.barStep): il nome della scheda aperta si apre solo se ci sta (nameRoom).
  let { counts, active, onPick, onEsc, model, effort, quota, ctx, label, sheet = false, more = null, keyScope = null, works = false }: {
    counts: TabCounts
    /** La scheda aperta; `chat` quando la tendina è chiusa. */
    active: SessionTab
    /** Un tocco su un'icona o sullo stato (`dettagli`), anche su quella aperta: decide chi chiama. */
    onPick: (key: SessionTab) => void
    onEsc?: () => void
    /** Il modello corto («Opus 5») e l'effort, come la testata li mostra, con la scelta appena fatta. */
    model: string | null
    effort: string | null
    /** La quota delle 5 ore dell'account: quanto è usato; null senza quota. */
    quota: { h5: number; stale?: boolean } | null
    ctx: number | null
    label: string
    /** Nel foglio della master: lo sfondo del foglio. */
    sheet?: boolean
    /** Il ⋮ della sessione quando nessuna testata lo prende. */
    more?: Snippet | null
    keyScope?: HTMLElement | null
    works?: boolean
  } = $props()

  // app-header-altre-sessioni-02-12 (Franz 02/12 23:28, «ok finestre sovrapposte», proposta E): dopo Modifiche le altre sessioni, le
  // finestre sovrapposte col numero in ambra di quelle che ti aspettano (grigio per un turno finito altrove).
  const LEFT: SessionTab[] = ['perte', 'risultati', 'modifiche', 'altre']
  // app-lavori-per-aree-27-12: col PC che ha `works` l'occhio dei Risultati diventa la lista dei Lavori, stesso posto e stesso numero.
  const ICONS = $derived<Record<string, string>>({ perte: 'svg:hand', risultati: works ? 'svg:works' : 'svg:eye', modifiche: 'svg:diff', altre: 'svg:windows' })
  const NAMES = $derived<Record<string, string>>({ perte: t.forYou, risultati: works ? t.works : t.watchResults, modifiche: t.changesTitle, altre: t.boxOthers })
  const tabs = $derived<IconTab[]>(
    LEFT.filter((k) => shown(k, counts, active)).map((k) => ({ key: k, icon: ICONS[k], label: NAMES[k], count: countOf(k, counts), tone: toneOf(k, counts) })),
  )
  // L'ambra e il rosso sono i token (prova 1486: oltre 4,5:1 sul foglio e sulla pagina); il grigio non ha colore suo: lo danno .st e .gly.
  const TONE: Record<BarTone, string> = { neutral: '', warn: 'var(--wait)', alert: 'var(--red)' }

  let width = $state(0)
  let moreW = $state(0)
  let rest = $state(0)
  let names = $state(0)
  const used = $derived(quota ? Math.round(quota.h5) : null)
  const parts = $derived({ model, effort, used, ctx })
  // Prima della misura tutto; misurate la riga e le schede a riposo, il primo passo che ci sta.
  // Il ⋮ conta solo finché sta nella riga: preso dalla testata della colonna, la sua ultima misura resterebbe.
  // app-testata-spazi-28-11: nel foglio della master i margini sono 16 (SHEET_PAD), nelle sessioni 12.
  const pad = $derived(sheet ? SHEET_PAD : ROW_PAD)
  const avail = $derived(width - (more ? moreW : 0))
  const step = $derived(width > 0 && rest > 0 ? barStep(avail, rest, parts, 1, pad, names) : 'full')
  const room = $derived(width > 0 && rest > 0 ? nameRoom(avail, rest, parts, step, 1, pad) : Infinity)
  const small = $derived(step !== 'full' && step !== 'noEffort')
  const pcts = $derived(step !== 'noPct')
  const mtext = $derived(modelText(model, effort, step))
  const quotaC = $derived(used == null ? '' : TONE[quotaTone(used)])
  const ringC = $derived(ctx == null ? '' : TONE[ringTone(ctx)])
  const stateLabel = $derived(t.barState([model, effort].filter(Boolean).join(' · '), used, ctx))

  /** Alt+1…5 ed Esc col fuoco dentro `keyScope` (la sessione), come la riga di icone di prima; mai da un dialogo aperto. */
  function pageKey(e: KeyboardEvent) {
    if (e.defaultPrevented || e.isComposing || e.ctrlKey || e.metaKey) return
    if (e.target instanceof Element && e.target.closest('dialog[open]')) return
    if (e.key === 'Escape') {
      if (!onEsc || e.altKey || e.shiftKey) return
      e.preventDefault()
      onEsc()
      return
    }
    if (!e.altKey || e.repeat) return
    const m = /^Digit(\d)$/.exec(e.code)
    const i = m ? altDigit(Number(m[1]), TABS.length) : null
    if (i == null) return
    e.preventDefault()
    onPick(TABS[i])
  }
  $effect(() => {
    const el: HTMLElement | Window = keyScope ?? window
    const on = (e: Event) => pageKey(e as KeyboardEvent)
    el.addEventListener('keydown', on)
    return () => el.removeEventListener('keydown', on)
  })
</script>

<div class="sbar line" class:sheet data-step={step} data-testid="barra-stato" bind:clientWidth={width}
  style:--t="{small ? TEXT_SMALL : TEXT}px" style:--gap="{small ? ITEM_GAP_SMALL : ITEM_GAP}px" style:--glyph="{GLYPH}px" style:--ggap="{GLYPH_GAP}px"
  style:--lp="{pad - TAB_PAD}px" style:--rp="{pad - END}px">
  <IconRow {tabs} {active} onPick={(k) => onPick(k as SessionTab)} {label} keys={false} bind:rest bind:names nameRoom={room} trailing={status} wide />
  {#if more}<span class="mr" bind:offsetWidth={moreW}>{@render more()}</span>{/if}
</div>

{#snippet status()}
  <button class="st" class:on={active === 'dettagli'} type="button" role="tab" aria-selected={active === 'dettagli'} aria-label={stateLabel} title={stateLabel}
    data-testid="barra-dettagli" onclick={() => onPick('dettagli')}>
    {#if mtext}<span class="mdl">{mtext}</span>{/if}
    {#if used != null}
      <span class="gly" class:stale={quota?.stale} style:--c={quotaC || null} data-testid="barra-quota">
        <svg viewBox="0 0 24 24" width={GLYPH} height={GLYPH} aria-hidden="true"><circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="2.4" /><path d="M12 7v5l3.2 2" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" /></svg>
        {#if pcts}<span>{quotaText(used)}</span>{/if}
      </span>
    {/if}
    {#if ctx != null}
      <span class="gly" style:--c={ringC || null} data-testid="barra-contesto">
        <svg viewBox="0 0 12 12" width={GLYPH} height={GLYPH} aria-hidden="true">
          <circle cx="6" cy="6" r="4.6" class="trk" stroke-width="2.2" />
          <circle cx="6" cy="6" r="4.6" pathLength="100" stroke-dasharray="{Math.max(0, Math.min(100, ctx))} 100" stroke-width="2.2" transform="rotate(-90 6 6)" />
        </svg>
        {#if pcts}<span>{ctx}%</span>{/if}
      </span>
    {/if}
  </button>
{/snippet}

<style>
  /* app-barra-senza-capsula-28-11 (variante C): la riga sotto il titolo, alta 44 (statusBar.ROW_H), senza capsula sul fondo della pagina o del
     foglio, e sotto la linea sottile. La prima icona sul margine del titolo, 12 nelle sessioni e 16 nel foglio (statusBar.ROW_PAD, SHEET_PAD):
     la scheda comincia 7 prima (--lp, TAB_PAD); il testo dello stato finisce sul margine, il suo tocco 6 oltre (--rp, END). Nel foglio la riga
     sta 12 sotto il titolo (masterSheet.LIFT) e la linea subito sotto. */
  .line { flex: none; display: flex; align-items: center; gap: 8px; min-width: 0; box-sizing: content-box; height: 44px; padding: 0 var(--rp, 6px) 0 var(--lp, 5px);
    background: var(--bg); border-bottom: 1px solid var(--line); }
  .line.sheet { background: var(--s1); }
  /* Lo stato, a destra: il tocco apre Dettagli, alto 40 come le schede, e aperto prende il fondo della pillola. Prova 1486 (Franz 23:08, «serve
     via di mezzo»): il testo --tx al 50 % col grigio (#C5C5C5, 10,9:1, statusBar.TEXT_MIX), i glifi al 30 % (#B4B4B4, GLYPH_MIX), l'ambra e il
     rosso i token; aperto, il testo --tx. */
  .st { display: flex; align-items: center; gap: var(--gap); height: 40px; padding: 0 6px; border-radius: 999px; color: color-mix(in srgb, var(--tx) 50%, var(--tx2));
    font: 500 var(--t)/1 var(--mono); white-space: nowrap; }
  .st.on { color: var(--tx); background: var(--s3); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--tx) 12%, transparent); }
  .st:focus-visible { outline: 2px solid var(--tx2); outline-offset: -2px; }
  .gly { display: inline-flex; align-items: center; gap: var(--ggap); color: var(--c, currentColor); }
  .gly.stale { opacity: .55; }
  .gly svg { flex: none; color: var(--c, color-mix(in srgb, var(--tx) 30%, var(--tx2))); }
  .gly circle { fill: none; stroke: currentColor; }
  .gly circle.trk { stroke: color-mix(in srgb, var(--tx2) 22%, var(--s3)); }
  .mr { flex: none; display: flex; align-items: center; }
</style>
