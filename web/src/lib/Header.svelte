<script lang="ts">
  import { MASTER } from './summary'
  import { MENU_ICON, mineOf, sessionMenu, type MenuKind } from './sessionMenu'
  import { genie } from './motion'
  import HoldButton from './HoldButton.svelte'
  import { holdMs } from './tieniPremuto'
  import { later } from './undo.svelte'
  import { close as closeOk } from './vociAssenti'
  import { HOLD_ICON } from './icons'
  import type { CmdOp, Model, Session, State } from './contract'
  import { modelKind, nextTurn, notes as notesOf, quotaLabel, resetLabel, sameModel, shortModel, tone, wider as widerOf, type QuotaForm, type Tone } from './header'
  import { t } from './t'
  import { favMenuOf } from './favorites'
  import { favCtx } from './favContext'
  import Badge from './Badge.svelte'
  import SessionsMenu from './SessionsMenu.svelte'
  import PermGlyph from './PermGlyph.svelte'
  import Icon from './Icon.svelte'
  import LongText from './LongText.svelte'
  import { counts, inMenu, menuLine, MINUS, pill as changesOf } from './diff'
  import { canChange, choices as permChoices, glyph, needsConfirm } from './permissionModes'
  import { adviceOf, adviceSteps, ctxBand, handoffPrompt, tokens } from './masterService'
  import { heads, lend } from './headMore.svelte'
  import type { Snippet } from 'svelte'
  import { modelColor } from './budget'
  import { barsOf } from './modelBars'

  // La testata della sessione (SheetHeader.kt): una riga con modello · effort in una pillola, la quota delle 5 ore con l'ora
  // dell'azzeramento, il contesto ad anello e il menu ⋮; sotto obiettivo, priorità e finestra. Su desktop a sinistra anche
  // badge e nome, come la plancia del tablet.
  // app-posizioni-sistema-27-11 gruppo 2: con `tabs` (una sessione, non la master) la riga dei dati e le note vanno in Dettagli, e sotto
  // il nome c'è la riga di icone; il ⋮ resta accanto al nome (nella plancia lo prende la testata della colonna, headMore.svelte.ts).
  let { st, s, wide, onBack, onCmd, onPrompt, onHandoff, onUsage = () => {}, onGo = null, onReopen = null, appMenu = null, onChanges = null, onMine = null, tabs = null, inSheet = false }: {
    /**
     * app-posizioni-sistema-27-11 gruppo 4: la master nel suo foglio. Niente testata qui: il ⋮ va nella riga del foglio (headMore).
     * app-barra-stato-28-11: modello ed effort, quota, contesto e note stanno nella barra di stato del foglio e in Dettagli, gli Avvisi in
     * Per te, le Modifiche nella loro tendina: il ⋮ non li ripete.
     */
    inSheet?: boolean
    /**
     * La barra di stato della sessione (app-barra-stato-28-11, al posto della riga di icone del gruppo 2), col ⋮ dentro quando nessuna
     * testata lo prende; senza, la testata di prima con la riga dei dati (la master fuori dal foglio).
     */
    tabs?: Snippet<[Snippet | null]> | null

    /** Sul telefono il menu delle sessioni («Vai a») sul nome e il ≡ dell'app, come la testata della sessione nell'app. */
    onGo?: ((name: string | null) => void) | null; onReopen?: ((name: string) => void) | null; appMenu?: import('svelte').Snippet | null
    /** `wide`: badge e nome a sinistra (la testata unica del desktop); in una colonna della plancia li ha la colonna. */
    st: State; s: Session; wide: boolean; onBack?: () => void
    onCmd: (op: CmdOp, arg?: string) => void; onPrompt: (text: string) => void
    /** Contratto 1.37: «Handoff, poi /clear»; lo gestisce App (prompt e /clear a turno finito). */
    onHandoff: () => void
    /** Il menu unico (app-menu-sessione-03-11): dove porta una voce di Tocca a te di questa sessione. */
    onMine?: ((kind: MenuKind) => void) | null
    /** Il tocco sulla pillola della quota porta a Utilizzo (variante A, 09/10). */
    onUsage?: () => void
    /** Contratto 1.72: il tocco sulla pillola delle modifiche apre la vista «Modifiche»; null = il relay non ha l'op. */
    onChanges?: (() => void) | null
  } = $props()

  // La scelta resta in vista finché il PC non la conferma (Tune.model): qui finché si resta sulla sessione.
  // Contratto 1.125: lo stato riporta la scelta subito, anche a sessione occupata; da lì vale lo stato, e `at` resta per
  // dire «dal prossimo turno» finché dura il turno in cui è stata fatta (Tune.nextTurn).
  let picked = $state<{ model?: Model; effort?: string; followed?: boolean; modelAt?: number; effortAt?: number }>({})
  $effect(() => { s.name; picked = {} })
  $effect(() => { if (picked.model && sameModel(s.model?.id, picked.model.id)) picked.model = undefined })
  $effect(() => { if (picked.effort && s.effort === picked.effort) picked.effort = undefined })
  const model = $derived(picked.model ?? s.model)
  const effort = $derived(picked.effort ?? s.effort)
  const modelNext = $derived(nextTurn(s, picked.modelAt))
  const effortNext = $derived(nextTurn(s, picked.effortAt))
  const nowS = () => Math.floor(Date.now() / 1000)
  const followed = $derived(picked.followed ?? !!s.followed)
  const tunable = $derived(!!st.choices && s.state !== 'gone')
  const quota = $derived(st.quota[s.account])
  const reset = $derived(resetLabel(quota?.reset_h5, st.ts))
  const notes = $derived(notesOf(s, t.notes))
  // Contratto 1.72: la pillola delle modifiche, solo con `changes`; anche su una sessione chiusa (la cartella c'è ancora).
  const changes = $derived(changesOf(s))
  // Sul telefono la pillola è la prima voce del menu ⋮, col puntino sul ⋮: la testata resta su una riga (Franz, 16/10 13:08).
  let viewport = $state(typeof window === 'undefined' ? 1280 : window.innerWidth)
  // Con la barra di stato le modifiche hanno la loro tendina, col numero dei file: niente voce nel menu né puntino sul ⋮; così nel foglio
  // della master (app-barra-stato-28-11).
  const changesMenu = $derived(!tabs && !inSheet && !!changes && inMenu(viewport))
  // Un menu solo, lo stesso dalla home e dalla plancia (app-menu-sessione-03-11): le voci e l'ordine da sessionMenu.
  const items = $derived(sessionMenu(s, st, mineOf(st, s.name), { changes: changesMenu && !!changes, canExit }))
  const favs = favCtx()
  const has = (k: MenuKind) => items.some(i => i.kind === k)
  const wider = $derived(widerOf({ ...s, model }, st.choices))
  const canExit = $derived(!!st.slash?.includes('exit') && s.state !== 'gone')
  // Contratto 1.155: «Salva e chiudi» (`close` con save) per una sessione, non per la master; senza l'op resta /exit.
  const canSaveClose = $derived(!s.master && s.name !== MASTER && !!st.ops?.includes('close'))
  // Contratto 1.37: il consiglio di fable-director, dentro il foglio; il puntino solo se la scelta attuale è diversa.
  const advice = $derived(adviceOf(s, st.choices, st.ts))
  // Tre pillole uguali (variante A, scelta da Franz il 09/10 alle 17:50): la quota prende la forma più lunga che ci sta,
  // «5h 4% · 20:00», «5h 4%» o «5h 4%» senza anello, invece di andare a capo. Come MeterPills nell'app la riga si misura:
  // le pillole accanto, le tre forme disegnate fuori vista, i margini della riga (padding 16 e spazi da 8; col tasto
  // indietro 2 più 36 e spazi da 6) e il menu da 44. Con soglie fisse a 430 px il ⋮ usciva dalla riga (12/10).
  let width = $state(0)
  // Sul telefono il tasto indietro e il nome in una riga sopra le pillole, come la barra in alto dell'app col nome della
  // sessione (15/10: si leggeva solo in «Scrivi a …»; nella riga delle pillole a 500 px restava «atlas-»).
  const top = $derived(!wide && !!onBack)
  const inRow = $derived(!!onBack && !top)
  let modelW = $state(0)
  let ctxW = $state(0)
  const formW = $state<Record<QuotaForm, number>>({ full: 0, short: 0, tiny: 0 })
  // Le larghezze intere di modello e contesto: misurate quando la pillola è nella forma lunga, così accorciarla non cambia
  // il conto che ha deciso di accorciarla.
  let modelFullW = $state(0)
  let ctxFullW = $state(0)
  let effW = $state(0)
  let ctxPctW = $state(0)
  let ctxLongW = $state(0)
  const fixed = $derived.by(() => {
    const items = (inRow ? 1 : 0) + 3 + (s.context != null ? 1 : 0) + 1
    return (inRow ? 2 + 36 : 16) + (items - 1) * (inRow ? 6 : 8) + modelFullW + (s.context != null ? ctxFullW : 0) + 44
  })
  // Franz, 24/10 18:23 e 18:58: «7 file · +161 −14» nella riga del modello quando ci sta, accorciando quello che serve:
  // prima la quota (forma corta, poi senza l'ora), poi la pillola senza effort, poi il contesto senza «ctx». Sulla colonna
  // larga il nome resta intero. Se non ci sta neanche così, nella sua riga sotto le pillole.
  let chW = $state(0)
  let nameW = $state(0)
  const chLevel = $derived.by(() => {
    if (!changes || changesMenu || width === 0 || chW === 0 || modelFullW === 0) return -1
    const q = quota?.h5 != null && width >= 300
    // 16 px di margine: le pillole accorciate non calano esattamente quanto il testo tolto, e la riga non deve sbordare.
    const base = fixed + (wide ? 26 + 12 + nameW : 0) + (inRow ? 6 : 8) + chW + 16
    const cut = (f: QuotaForm, eff: boolean, pct: boolean) => base + (q ? formW[f] : 0) - (eff ? effW : 0) - (pct && s.context != null ? Math.max(0, ctxLongW - ctxPctW) : 0)
    const steps: [QuotaForm, boolean, boolean][] = [['full', false, false], ['short', false, false], ['tiny', false, false], ['tiny', true, false], ['tiny', true, true]]
    return steps.findIndex(([f, e, c]) => cut(f, e, c) <= width)
  })
  const chInline = $derived(chLevel >= 0)
  // Il menu ⋮ sempre in fondo alla riga (app-menu-tre-puntini-05-11, Franz 05/11 23:58: a 415 px con ctx spariva): anche senza
  // la pillola delle modifiche, se la quota più corta non ci sta, si accorcia prima il contesto («62%»), poi il modello senza
  // effort, poi la quota esce dalla riga (è anche nella home).
  const squeeze = $derived.by(() => {
    if (width === 0 || modelFullW === 0 || chInline) return 0
    const q = quota?.h5 != null && width >= 300 ? formW.tiny : 0
    const ctxCut = s.context != null ? Math.max(0, ctxLongW - ctxPctW) : 0
    const fits = [fixed + q, fixed + q - ctxCut, fixed + q - ctxCut - effW, fixed - ctxCut - effW]
    const i = fits.findIndex(n => n <= width)
    return i < 0 ? 3 : i
  })
  const noEffort = $derived(chLevel >= 3 || squeeze >= 2)
  const ctxPct = $derived(chLevel >= 4 || squeeze >= 1)
  $effect(() => { if (!noEffort && modelW) modelFullW = modelW })
  $effect(() => { if (!ctxPct && !compact && ctxW) ctxFullW = ctxW })
  const quotaForm = $derived.by<QuotaForm>(() => {
    if (width === 0) return 'full'
    // Col chip nella riga la quota è quella scelta insieme al chip, non una più lunga.
    if (chInline) return (['full', 'short'] as const)[chLevel] ?? 'tiny'
    return (['full', 'short'] as const).find(f => fixed + formW[f] <= width) ?? 'tiny'
  })
  const forms: QuotaForm[] = ['full', 'short', 'tiny']
  // Una colonna molto stretta: «62%» senza «ctx», così il menu ⋮ resta in vista.
  const compact = $derived(width > 0 && width < 300)
  // Il colore solo per lo stato (Franz 30/10 21:19): sotto le soglie l'anello è neutro.
  const ring: Record<Tone, string> = { neutral: 'var(--tx2)', warn: 'var(--b-warn)', alert: 'var(--b-alert)' }
  const arc = (pct: number) => `${Math.max(0, Math.min(100, pct)) * 0.4712} 100`

  let menu = $state(false)
  // app-tieni-premuto-28-11: il pannello sta dentro lo schermo, sotto il ⋮, come Modello ed effort: a 360 px, ancorato al bordo destro del
  // ⋮, usciva di 30 px a sinistra e tagliava i tasti da tenere premuto.
  let menuPos = $state('')
  function toggleMenu(e: MouseEvent) {
    if (menu) { menu = false; return }
    const r = (e.currentTarget as HTMLElement).getBoundingClientRect(), vw = window.innerWidth
    const w = Math.min(380, vw - 24), top = Math.round(r.bottom + 6)
    menuPos = `position:fixed;top:${top}px;left:${Math.round(Math.max(12, Math.min(r.right - w, vw - w - 12)))}px;right:auto;width:${w}px;max-height:calc(100dvh - ${top + 12}px);overflow-y:auto`
    menu = true
  }
  // La scheda dei permessi a pressione lunga sulla pillola (PermissionUi dell'app): segno, nome e spiegazione.
  let permTip = $state(false)
  let held = false
  let holdTimer: ReturnType<typeof setTimeout> | undefined
  let tune: HTMLDialogElement | undefined = $state()
  let ctx: HTMLDialogElement | undefined = $state()
  function close(d?: HTMLDialogElement) { d?.close() }
  function setModel(m: Model) { picked.model = m; picked.modelAt = nowS(); onCmd('model', m.id); close(tune); close(ctx) }
  function setEffort(e: string) { picked.effort = e; picked.effortAt = nowS(); onCmd('effort', e); close(tune) }
  // Contratto 1.69: più autonomia chiede un secondo tocco; toglierne parte subito.
  let armed = $state<string | null>(null)
  const permName = (m: string | null | undefined) => t.perm.names[m || 'default'] ?? m ?? ''
  const permTitle = $derived(`${permName(s.permission_mode)} · ${t.perm.subs[s.permission_mode || 'default'] ?? t.perm.unknown}`)
  function setPermission(m: string) {
    if (m === (s.permission_mode || 'default')) return
    if (needsConfirm(s.permission_mode, m) && armed !== m) { armed = m; return }
    armed = null; onCmd('permission_mode', m); close(tune)
  }
  // Il pannello scende dalla pillola: sul telefono largo quanto lo schermo meno 12 px per lato, più largo 380 px sotto la
  // pillola, dentro la finestra (come il menu dell'app, AppBar).
  let pill: HTMLButtonElement | undefined = $state()
  let tunePos = $state('')
  /** Il pannello Modello ed effort, sotto la pillola o sotto `anchor` (la riga di Dettagli, gruppo 2). */
  export function openTune(anchor: HTMLElement | null = null) {
    const r = (anchor ?? pill)?.getBoundingClientRect()
    const vw = window.innerWidth
    const top = Math.round((r?.bottom ?? 48) + 6)
    const w = vw < 600 ? vw - 24 : 380
    const left = vw < 600 ? 12 : Math.round(Math.max(12, Math.min((r?.left ?? 12) - 8, vw - w - 12)))
    tunePos = `top:${top}px;left:${left}px;width:${w}px;max-height:calc(100dvh - ${top + 16}px)`
    // Una pagina di sessione tolta durante la transizione non ha più il pannello nel documento.
    if (!tune?.isConnected) return
    tune.showModal()
    // Il fuoco sul pannello, non sulla ✕: l'anello attorno alla ✕ sembrava una scelta.
    tune?.querySelector<HTMLElement>('.tpi')?.focus()
  }
  // «Usa il consiglio»: solo quello che cambia, con l'id della lista; poi il pannello si chiude.
  function useAdvice() {
    if (!advice) return
    const go = adviceSteps(advice, st.choices, model?.id, effort)
    if (go.model) { picked.model = go.model; picked.modelAt = nowS(); onCmd('model', go.model.id) }
    if (go.effort) { picked.effort = go.effort; picked.effortAt = nowS(); onCmd('effort', go.effort) }
    close(tune)
  }
  // Clic sul fondo del dialogo: si chiude, come il foglio dell'app.
  const backdrop = (e: MouseEvent) => { if (e.target === e.currentTarget) (e.currentTarget as HTMLDialogElement).close() }

  // app-posizioni-sistema-27-11 gruppo 2: la scheda Dettagli mostra quello che mostrava la riga dei dati, coi suoi stessi tocchi; il
  // pannello Modello ed effort e il foglio del contesto restano qui, una volta sola.
  /** Il foglio del contesto (handoff, compatta, finestra più grande). */
  export function openCtx() { ctx?.showModal() }
  /** Modello ed effort come li mostra la pillola, con la scelta appena fatta, il segno dei permessi e il puntino del consiglio. */
  export function tuneView() {
    return {
      label: [shortModel(model) ?? t.modelTitle, effort].filter(Boolean).join(' · '), glyph: glyph(s.permission_mode), permTitle, tunable, dot: tunable && !!advice?.dot,
      // app-barra-stato-28-11: separati per la barra di stato, che toglie l'effort quando lo spazio non basta.
      model: shortModel(model) ?? t.modelTitle, effort: effort ?? null,
    }
  }
  // Nella plancia il ⋮ lo prende la testata della colonna; se nessuna lo prende resta accanto alla riga di icone.
  const lent = $derived(!!tabs && !top && (heads.claims[s.name] ?? 0) > 0)
  $effect(() => { if ((tabs && !top) || inSheet) return lend(s.name, more) })
</script>

<svelte:window bind:innerWidth={viewport} onkeydown={(e) => e.key === 'Escape' && (menu = false)} />

{#if !inSheet}
<header bind:clientWidth={width} class:bare={!tabs && !notes.length && (!changes || changesMenu || chInline)} class:tabs={!!tabs}>
  {#if top}
    <div class="row top">
      <button class="ib back" onclick={onBack} aria-label={t.back}><svg viewBox="0 0 24 24" width="22" height="22"><path d="M15 6l-6 6 6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg></button>
      {#if onGo}<SessionsMenu {st} {s} now={st.ts} {onGo} {onReopen} />{:else}<span class="lead"><Badge {s} size={26} /><h1>{s.name}</h1></span>{/if}
      {#if tabs}{@render more()}{/if}
      {#if appMenu}{@render appMenu()}{/if}
    </div>
  {/if}
  {#if tabs}
    <!-- app-barra-stato-28-11: sotto il nome la barra di stato, larga quanto la colonna; il ⋮ dentro solo se nessuna testata lo prende. -->
    <div class="trow" data-testid="testata-schede">{@render tabs(!top && !lent ? more : null)}</div>
  {:else}
  <div class="row v3">
    {#if inRow}<button class="ib back" onclick={onBack} aria-label={t.back}><svg viewBox="0 0 24 24" width="22" height="22"><path d="M15 6l-6 6 6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg></button>{/if}
    {#if wide}
      <span class="lead"><Badge {s} size={26} /><h1>{s.name}</h1></span>
    {/if}
    <button class="pill" bind:this={pill} bind:offsetWidth={modelW} disabled={!tunable} onclick={() => { if (held) { held = false; return } openTune() }}
      oncontextmenu={(e) => { if (glyph(s.permission_mode) !== 'none') { e.preventDefault(); permTip = true } }}
      onpointerdown={(e) => { if (e.pointerType !== 'mouse' && glyph(s.permission_mode) !== 'none') holdTimer = setTimeout(() => { held = true; permTip = true }, 500) }}
      onpointerup={() => clearTimeout(holdTimer)} onpointerleave={() => clearTimeout(holdTimer)}>
      <span class="lbl">{[shortModel(model) ?? t.modelTitle, noEffort ? null : effort].filter(Boolean).join(' · ')}</span>
      <!-- Il segno della modalità dei permessi (mockup del 14/10); il nome e la spiegazione passandoci sopra. -->
      {#if glyph(s.permission_mode) !== 'none'}<span class="pm" title={permTitle}><PermGlyph g={glyph(s.permission_mode)} /></span>{/if}
      {#if tunable}<svg viewBox="0 0 24 24" width="18" height="18"><path d="M7 10l5 5 5-5z" fill="var(--text2)" /></svg>{/if}
      {#if tunable && advice?.dot}<span class="dot" title={t.adviceDot} aria-label={t.adviceDot}></span>{/if}
    </button>
    {#if permTip}
      <button class="tipscrim" aria-label={t.closeWord} onclick={() => (permTip = false)}></button>
      <div class="permtip" role="tooltip"><PermGlyph g={glyph(s.permission_mode)} /><span><b>{permName(s.permission_mode)}</b><small>{t.perm.subs[s.permission_mode || 'default'] ?? t.perm.unknown}</small></span></div>
    {/if}
    {#if chInline && changes}{@render changesPill(changes)}{/if}
    {#if wide}<span class="ghost" aria-hidden="true"><span class="gname" bind:offsetWidth={nameW}>{s.name}</span></span>{/if}
    <span class="ghost" aria-hidden="true"><span class="gl" bind:offsetWidth={effW}>{effort ? ` · ${effort}` : ''}</span>{#if s.context != null}<span class="gl" bind:offsetWidth={ctxLongW}>{t.ctx(s.context)}</span><span class="gl" bind:offsetWidth={ctxPctW}>{`${s.context}%`}</span>{/if}</span>
    {#if !wide}<span class="sp"></span>{/if}
    <!-- In una colonna stretta la quota lascia il posto a modello, contesto e menu (è anche nella home). -->
    {#if quota?.h5 != null && (width === 0 || width >= 300) && squeeze < 3}
      {@const bare = quotaForm === 'tiny'}
      <!-- Nella forma più corta l'anello lascia il posto a «5h», e il colore delle soglie passa al testo. -->
      <button class="mpill" class:bare title={reset ? t.quotaResetDesc(quota.h5, reset) : undefined} onclick={onUsage}>
        {#if !bare}<svg viewBox="0 0 20 20" width="16" height="16"><circle cx="10" cy="10" r="7.5" class="trk" /><circle cx="10" cy="10" r="7.5" pathLength="47.12" stroke-dasharray={arc(quota.h5)} style="stroke:{quota.stale ? 'var(--wait)' : ring[tone(quota.h5)]}" class="arc" /></svg>{/if}
        <span class:stale={quota.stale} style:color={bare && !quota.stale && tone(quota.h5) !== 'neutral' ? ring[tone(quota.h5)] : null}>{quotaLabel(quotaForm, t.quota5h(quota.h5), reset)}</span>
      </button>
      <span class="ghost" aria-hidden="true">
        {#each forms as f}
          <span class="mpill" class:bare={f === 'tiny'} bind:offsetWidth={formW[f]}>{#if f !== 'tiny'}<svg width="16" height="16"></svg>{/if}<span>{quotaLabel(f, t.quota5h(quota.h5), reset)}</span></span>
        {/each}
      </span>
    {/if}
    {#if s.context != null}
      <button class="mpill" bind:offsetWidth={ctxW} disabled={!tunable} onclick={() => ctx?.showModal()}>
        <svg viewBox="0 0 20 20" width="16" height="16"><circle cx="10" cy="10" r="7.5" class="trk" /><circle cx="10" cy="10" r="7.5" pathLength="47.12" stroke-dasharray={arc(s.context)} style="stroke:{ring[tone(s.context)]}" class="arc" /></svg>
        <span>{compact || ctxPct ? `${s.context}%` : t.ctx(s.context)}</span>
      </button>
    {/if}
    {@render more()}
  </div>
  <!-- Contratto 1.72: nella riga delle pillole quando ci sta (chInline), altrimenti in una riga sua sotto. -->
  {#if changes && !changesMenu && !chInline}<div class="chrow">{@render changesPill(changes)}</div>{/if}
  <!-- app-play-lettura-ovunque-27-11: le note sotto la testata (obiettivo, priorità, finestra) sono testo che va a capo, non un'anteprima
       che si apre: l'obiettivo lungo ha il ▶ accanto. -->
  {#each notes as n}<div class="note"><LongText text={n} /></div>{/each}
  {/if}
</header>
{/if}

<!-- Il menu ⋮ della sessione: nella riga dei dati, nella riga del nome o nella testata della colonna (gruppo 2). -->
{#snippet more()}
  <span class="anchor">
    <!-- Aperto il menu, «⋮» diventa «×» e lo richiude (Genie, app-genie-menu-09-11); sta sopra lo sfondo che chiude. -->
    <button class="ib trig" class:open={menu} aria-label={menu ? t.closeWord : t.more} aria-expanded={menu} onclick={toggleMenu}>
      {#if menu}<svg viewBox="0 0 24 24" width="22" height="22"><path d="M18 6 6 18M6 6l12 12" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg>
      {:else}<svg viewBox="0 0 24 24" width="22" height="22"><g fill="var(--text2)"><circle cx="12" cy="5" r="2" /><circle cx="12" cy="12" r="2" /><circle cx="12" cy="19" r="2" /></g></svg>{/if}
      {#if changesMenu}<span class="mdot" aria-hidden="true"></span>{/if}
    </button>
    {#if menu}
      <button class="scrim" aria-label={t.closeWord} onclick={() => (menu = false)}></button>
      <div class="panel v3" style={menuPos} transition:genie role="menu">
        <div class="ph"><Badge {s} size={20} /><b>{s.name}</b></div>
        {#if has('changes') && changes}
          <button class="mi" role="menuitem" disabled={!onChanges} onclick={() => { menu = false; onChanges?.() }}>
            <Icon name="diff" size={22} color="var(--icon)" />
            <span><span class="mt">{menuLine(t.changesTitle, t.changesFiles(changes.files), changes)}</span><span class="msub">{t.changesOpen}</span></span>
          </button>
        {/if}
        {#each items.filter(i => i.n != null) as i (i.kind)}
          <button class="mi" role="menuitem" disabled={!onMine} onclick={() => { menu = false; onMine?.(i.kind) }}>
            <svg viewBox="0 0 24 24" width="22" height="22"><path d={MENU_ICON[i.kind]} /></svg>
            <span><span class="mt">{t.smenuCount(t.smenuTitle[i.kind], i.n ?? 0)}</span><span class="msub">{t.smenuSub[i.kind]}</span></span>
          </button>
        {/each}
        <button class="mi" role="menuitem" onclick={() => { picked.followed = !followed; onCmd(followed ? 'unfollow' : 'follow'); menu = false }}>
          <svg viewBox="0 0 24 24" width="22" height="22"><path d={followed ? 'M8.7 3A6 6 0 0 1 18 8a21 21 0 0 0 .6 5M17 17H3s3-2 3-9a4.7 4.7 0 0 1 .3-1.7M10.3 21a1.9 1.9 0 0 0 3.4 0M2 2l20 20' : 'M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.9 1.9 0 0 0 3.4 0'} /></svg>
          <span><span class="mt">{followed ? t.unfollow : t.follow}</span><span class="msub">{followed ? t.unfollowSub : t.followSub}</span></span>
        </button>
        <!-- app-preferiti-12-12: «Aggiungi ai preferiti» o «Togli», e la cartella madre come gruppo. -->
        {#each items.filter(i => i.kind === 'fav' || i.kind === 'fav_parent') as i (i.kind)}
            {@const fm = favMenuOf(st, s)}
            {#if fm && i.kind === 'fav'}
              <button class="mi" role="menuitem" data-testid="menu-preferito" onclick={() => { menu = false; if (fm.on) favs?.remove(fm.path, fm.name, false); else favs?.add(fm.path, false, fm.name) }}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d={MENU_ICON.fav} /></svg>
                <span><span class="mt">{fm.on ? t.favRemove : t.favAdd}</span><span class="msub">{fm.on ? t.favRemoveSub : t.favAddSub}</span></span>
              </button>
            {:else if fm?.parent && i.kind === 'fav_parent'}
              <button class="mi" role="menuitem" data-testid="menu-preferito-madre" onclick={() => { menu = false; favs?.add(fm.parent!, true, fm.parentName) }}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d={MENU_ICON.fav_parent} /></svg>
                <span><span class="mt">{t.favAddParent(fm.parentName)}</span><span class="msub">{t.favAddParentSub}</span></span>
              </button>
            {/if}
        {/each}
        {#if has('ask_master')}
          <button class="mi" role="menuitem" onclick={() => { onCmd('prompt', t.askMasterPrompt(s.name)); menu = false }}>
            <svg viewBox="0 0 24 24" width="22" height="22"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8M22 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8" /></svg>
            <span><span class="mt">{t.askMaster}</span><span class="msub">{t.askMasterSub}</span></span>
          </button>
        {/if}
        {#if s.link?.trim()}
          <a class="mi" role="menuitem" href={s.link} target="_blank" rel="noopener" onclick={() => (menu = false)}>
            <svg viewBox="0 0 24 24" width="22" height="22"><path d="M15 3h6v6M10 14 21 3M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6" /></svg>
            <span><span class="mt">{t.openInClaude}</span><span class="msub">{t.openInClaudeSub}</span></span>
          </a>
        {/if}
        <!-- app-posizioni-sistema-27-11 gruppo 5: via le voci delle posizioni della master, spente dal 03/11. -->
        <!-- app-chiudi-senza-salvare-07-12 (Franz 07/12 12:16): «chiudi senza salvare, più di salva e chiudi, dovrebbe avere il tieni premuto
             per confermare, perché è un'azione che potenzialmente fa perdere dati». Dove il salvataggio c'è, «Salva e chiudi» è una voce a un
             tocco; «Chiudi senza salvare» è il rosso da tenere premuto in fondo, e tiene l'Annulla di 5 s. -->
        {#if has('exit') && canSaveClose && closeOk(s)}
          <button class="mi" role="menuitem" data-testid="menu-salva-e-chiudi" onclick={() => { menu = false; onCmd('close', 'save') }}>
            <svg viewBox="0 0 24 24" width="22" height="22"><path d={HOLD_ICON.power} /></svg>
            <span><span class="mt">{t.closeSave}</span><span class="msub">{t.menuSaveSub}</span></span>
          </button>
        {/if}
        <!-- app-tieni-premuto-28-11: in fondo i tasti da tenere premuto, al posto della voce e della carta «Chiudere X?» di prima.
             Ripartire 1 s col colore del testo; chiudere 1,2 s in rosso, che fa quello che faceva «Salva e chiudi» (handoff, poi /exit;
             la master e un relay senza «close»: /exit). Con Franz al PC su questa sessione niente chiusura: il motivo, come la carta. -->
        {#if has('restart_clean') || has('exit')}
          <div class="holds">
            {#if has('restart_clean')}<HoldButton tone="ink" ms={holdMs('riparti')} icon={MENU_ICON.restart_clean} label={t.holdRestart} said={t.holdSaidRestart(s.name)} testid="tieni-ripartire" onDone={() => { menu = false; onHandoff() }} />{/if}
            {#if has('exit')}
              {#if closeOk(s) && canSaveClose}<HoldButton tone="red" ms={holdMs('chiudi')} icon={HOLD_ICON.logout} label={t.holdCloseNoSave} said={t.undoClose(s.name)} testid="tieni-chiudere-senza-salvare" onDone={() => { menu = false; const n = s.name; later(t.undoClose(n), () => onCmd('slash', 'exit')) }} />
              {:else if closeOk(s)}<HoldButton tone="red" ms={holdMs('chiudi')} icon={HOLD_ICON.power} label={t.holdClose} said={t.holdSaidClose(s.name)} testid="tieni-chiudere" onDone={() => { menu = false; onCmd('slash', 'exit') }} />
              {:else}<div class="ck-attached" data-testid="close-blocked"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="12" rx="2" /><path d="M8 20h8M12 16v4" /></svg><span><b>{t.closeBlockedAttached}</b><small>{t.closeBlockedLine}</small></span></div>{/if}
            {/if}
          </div>
        {/if}
      </div>
    {/if}
  </span>
{/snippet}

{#snippet changesPill(c: NonNullable<typeof changes>)}
  <button class="cpill v3" bind:offsetWidth={chW} disabled={!onChanges} title={t.changesOpen} aria-label={`${t.changesOpen}: ${t.changesFiles(c.files)} · ${counts(c.added, c.removed)}`} onclick={() => onChanges?.()}>
    <Icon name="diff" size={16} color="var(--icon)" />
    <span>{t.changesFiles(c.files)} · <b class="plus">+{c.added}</b> <b class="minus">{MINUS}{c.removed}</b></span>
  </button>
{/snippet}

<!-- Il pannello Modello ed effort (bozza approvata da Franz il 07/10 alle 00:06, docs/mockup/2026-10-06-modello-effort/):
     come il menu dell'app, scende dalla pillola; in testa il consiglio sul compito, poi i modelli con la riga che li spiega
     e l'effort come gruppo di tasti. -->
<dialog bind:this={tune} class="tunep" style={tunePos} onclick={backdrop} aria-label={t.tuneHead}>
  <div class="tpi" tabindex="-1">
    <div class="tph"><span>{t.tuneHead}</span><button class="ib" aria-label={t.closeWord} onclick={() => close(tune)}><svg viewBox="0 0 24 24" width="22" height="22"><path d="M6 6l12 12M18 6 6 18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" /></svg></button></div>
    {#if advice}
      {@const am = st.choices?.models.find(m => sameModel(m.id, advice.model))}
      {@const label = `${am?.label ?? shortModel(am) ?? advice.model} · ${advice.effort}`}
      {@const steps = adviceSteps(advice, st.choices, model?.id, effort)}
      {@const same = !steps.model && !steps.effort}
      <!-- Consiglio uguale alla scelta: verde con ✓, una conferma e non un suggerimento (Franz, 07/10 21:21). -->
      <div class="adv" class:same>
        <div class="advr">
          <span class="circ adc">{#if same}<svg viewBox="0 0 24 24" width="22" height="22"><path d="M20 6 9 17l-5-5" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" /></svg>{:else}<svg viewBox="0 0 24 24" width="22" height="22"><path d="M19 9l1.25-2.75L23 5l-2.75-1.25L19 1l-1.25 2.75L15 5l2.75 1.25L19 9zm-7.5.5L9 4 6.5 9.5 1 12l5.5 2.5L9 20l2.5-5.5L17 12l-5.5-2.5zM19 15l-1.25 2.75L15 19l2.75 1.25L19 23l1.25-2.75L23 19l-2.75-1.25L19 15z" fill="currentColor" /></svg>{/if}</span>
          <span class="tx"><span class="ov">{t.adviceHead}</span><span class="at">{same ? t.adviceSame(label) : label}</span>{#if advice.reason?.trim()}<span class="aw">{advice.reason}</span>{/if}</span>
        </div>
        {#if !same && advice.cost}
          <p class="cost"><svg viewBox="0 0 24 24" width="16" height="16"><path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0zM12 9v4M12 17h.01" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>{t.adviceCost(tokens(advice.cost))}</p>
        {/if}
        {#if !same}<button class="use" onclick={useAdvice}>{t.adviceUse}</button>{/if}
      </div>
    {/if}
    <!-- Franz 16/12 (opzione B): le barre velocità, qualità e costo sono un giudizio indicativo (modelBars.ts), e il titolo lo dice. -->
    <p class="grp">{t.modelTitle}{#if st.choices?.models.some(m => barsOf(m.id))}<span class="gi">{t.modelBars.note}</span>{/if}</p>
    <div role="radiogroup" aria-label={t.modelTitle}>
      {#each st.choices?.models ?? [] as m}
        {@const label = m.label ?? shortModel(m) ?? m.id}
        {@const on = sameModel(m.id, model?.id)}
        {@const kind = modelKind(m.id)}
        <button class="tr" class:on role="radio" aria-checked={on} onclick={() => setModel(m)} style:--mc={modelColor(m.id)}>
          <span class="msq" aria-hidden="true">{label.charAt(0).toUpperCase()}</span>
          <span class="tx">
            <span class="tt">{label}{#if !on && advice && sameModel(m.id, advice.model)}<span class="rec">{t.adviceTag}</span>{/if}</span>
            {#if on && modelNext}<span class="ts next">{t.tuneNextTurn}</span>{:else if kind}<span class="ts">{t.modelSub[kind]}</span>{/if}
          </span>
          {#if barsOf(m.id)}{@const b = barsOf(m.id)!}<span class="mb" title={b.source} aria-label="{t.modelBars.speed} {b.speed}/5, {t.modelBars.quality} {b.quality}/5, {t.modelBars.cost} {b.cost}/5">{#each [[t.modelBars.v, b.speed], [t.modelBars.q, b.quality], [t.modelBars.c, b.cost]] as [l, n], i (i)}<span class="mbr"><i>{l}</i><span class="mbt"><span class="mbf" style:width="{Number(n) * 20}%" style:animation-delay="{i * 40}ms"></span></span></span>{/each}</span>{/if}
          <svg class="ok" class:hid={!on} aria-hidden={!on} viewBox="0 0 24 24" width="24" height="24"><path d="M5 12.5l4.5 4.5L19 7.5" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" /></svg>
        </button>
      {/each}
    </div>
    <p class="grp">{t.effortTitle}</p>
    <div class="bgp" role="radiogroup" aria-label={t.effortTitle}>
      {#each st.choices?.efforts ?? [] as e}
        <button class:on={e === effort} role="radio" aria-checked={e === effort} style:flex-grow={e.length + 2} onclick={() => setEffort(e)}>{e}{#if e !== effort && advice?.effort === e}<i title={t.adviceTag}></i>{/if}</button>
      {/each}
    </div>
    {#if effort}<p class="ed">{[effort, effortNext ? t.tuneNextTurn : null, t.effortSub[effort]].filter(Boolean).join(' · ')}</p>{/if}
    {#if canChange(st, s)}
      <p class="grp">{t.perm.title}</p>
      <div class="perms" role="radiogroup" aria-label={t.perm.title}>
        {#each permChoices(s) as m}
          {@const on = m === (s.permission_mode || 'default')}
          <button class:on class:armed={armed === m} role="radio" aria-checked={on} title={t.perm.subs[m]} onclick={() => setPermission(m)}>
            <PermGlyph g={glyph(m)} /><span>{permName(m)}</span>
          </button>
        {/each}
      </div>
      {#if armed}<p class="pconf">{t.perm.confirm(permName(armed))}</p>{/if}
      <p class="ed">{t.perm.note}</p>
    {/if}
  </div>
</dialog>

<dialog bind:this={ctx} onclick={backdrop}>
  {#if s.context != null}
    <h3>{t.ctxTitle(s.context)}</h3>
    <div class="col">
      {#if handoffPrompt(st, s, () => '') != null}<button class:filled={ctxBand(s.context) != null} class="tonal opt" onclick={() => { onHandoff(); close(ctx) }}>{t.ctxHandoffClear}<small>{t.ctxHandoffClearSub}</small></button>{/if}
      <button class="tonal opt" onclick={() => { onPrompt('/compact'); close(ctx) }}>{t.ctxCompact}<small>{t.ctxCompactSub}</small></button>
      {#if wider}<button class="tonal opt" onclick={() => setModel(wider!)}>{t.ctxWider}<small>{t.ctxWiderSub}</small></button>{/if}
    </div>
  {/if}
</dialog>


<style>
  header { border-bottom: 1px solid var(--line); padding: 2px 0 6px; background: var(--bg); }
  /* Senza note sotto le pillole lo stesso margine di sopra, così stanno al centro della barra, come nell'app (Franz, 10/10
     14:32; sulla web 12/10 11:11: «dovrebbe essere un po' meno alta»). */
  header.bare { padding-bottom: 2px; }
  /* Franz 24/10 18:58: «header troppo alto»: la riga delle pillole da 48 a 42 px, le pillole restano alte 31-33. */
  .row { display: flex; align-items: center; gap: 8px; padding: 0 0 0 16px; min-height: 42px; }
  .row:has(.back) { padding-left: 2px; gap: 6px; }
  .lead { flex: 1; min-width: 0; display: flex; align-items: center; gap: 12px; }
  .row.top { padding-left: 2px; gap: 6px; min-height: 44px; }
  .row.top .lead { gap: 10px; }
  h1 { font-size: 19px; font-weight: 600; white-space: nowrap; overflow: hidden; }
  .sp { flex: 1; }
  .ib { width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; color: var(--text2); flex: none; }
  .ib:hover { background: var(--surface); }
  .back { color: var(--text); width: 36px; }
  .pill { display: flex; align-items: center; min-width: 0; overflow: hidden; background: var(--surface); border-radius: 999px; height: 31px; padding: 0 6px 0 12px; font-size: 12.5px; font-weight: 500; white-space: nowrap; flex: 0 1 auto; }
  /* Le pillole di quota e contesto, alte e larghe come quella del modello (variante A, 09/10). */
  .mpill { display: flex; align-items: center; gap: 5px; background: var(--surface); border-radius: 999px; height: 33px; padding: 0 10px 0 8px; font-size: 12.5px; font-weight: 500; white-space: nowrap; flex: none; color: var(--text); }
  /* Il testo al centro sulle maiuscole e le cifre, non sulla riga del carattere: con Roboto a 13 px stavano 1 px sopra il
     centro, e la barra sembrava avere più spazio sotto le pillole che sopra (Franz, 12/10 15:19). */
  .lbl, .mpill > span { text-box: trim-both cap alphabetic; }
  .mpill.bare { padding: 0 10px; }
  /* Le tre forme della quota fuori vista, misurate per scegliere quella che ci sta: niente spazio nella riga, niente tocco. */
  .ghost { position: absolute; width: 0; height: 0; overflow: hidden; visibility: hidden; display: flex; }
  .mpill:not(:disabled):hover { filter: brightness(1.2); }
  .mpill:disabled { cursor: default; }
  .mpill .stale { color: var(--wait); }
  .pill { position: relative; }
  .tipscrim { position: fixed; inset: 0; z-index: 30; background: transparent; }
  .row { position: relative; background: none; }
  .permtip { position: absolute; left: 12px; top: 42px; z-index: 31; width: min(320px, calc(100vw - 24px)); display: flex; gap: 12px; align-items: flex-start; padding: 14px 16px; border-radius: 16px; background: var(--high); box-shadow: 0 8px 28px rgb(0 0 0 / .5); }
  .permtip span { display: flex; flex-direction: column; gap: 4px; }
  .permtip small { color: var(--text2); font-size: 14px; line-height: 1.4; }
  .pill svg { flex: none; }
  /* Il puntino del consiglio, in alto a destra della pillola (mockup 1.37). */
  .dot { position: absolute; top: 2px; right: 2px; width: 9px; height: 9px; border-radius: 50%; background: var(--advice); border: 2px solid var(--bg); }
  /* Il pannello Modello ed effort, come il menu dell'app (AppBar): angoli da 28, voci da 64 con il cerchio da 40. */
  dialog.tunep { position: fixed; inset: auto; margin: 0; padding: 0; max-width: none; border-radius: 28px; box-shadow: 0 12px 40px rgb(0 0 0 / .5); overflow-y: auto; transform-origin: top left; }
  dialog.tunep::backdrop { animation: fade .15s; }
  @media (max-width: 599px) { dialog.tunep { margin: 0; border-radius: 28px; } }
  @media (prefers-reduced-motion: reduce) { dialog.tunep, dialog.tunep::backdrop { animation: none; } }
  @keyframes pop { from { opacity: 0; scale: .96; } }
  @keyframes fade { from { opacity: 0; } }
  .tpi { padding: 8px 0 14px; outline: none; }
  .tph { display: flex; align-items: center; min-height: 48px; padding: 0 2px 0 20px; font-size: 14px; color: var(--text2); }
  .tph span { flex: 1; }
  .circ { width: 40px; height: 40px; border-radius: 50%; display: grid; place-items: center; flex: none; background: var(--high); color: var(--icon); font-size: 17px; font-weight: 600; }
  .tx { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; text-align: left; }
  /* Il consiglio sul compito: fondo lilla tenue, il motivo sotto, il costo e «Usa il consiglio» solo se è diverso. */
  .adv { margin: 2px 12px 4px; padding: 12px 14px 14px; border-radius: 20px; background: color-mix(in srgb, var(--advice) 10%, transparent); }
  .advr { display: flex; gap: 14px; align-items: flex-start; }
  .adc { background: color-mix(in srgb, var(--advice) 22%, transparent); color: var(--advice); }
  .ov { font: 600 11px/1.4 var(--mono); letter-spacing: .08em; text-transform: uppercase; color: var(--advice); }
  .adv.same { background: color-mix(in srgb, var(--good) 10%, transparent); }
  .adv.same .adc { background: color-mix(in srgb, var(--good) 22%, transparent); color: var(--good); }
  .adv.same .ov { color: var(--good); }
  .at { font-size: 17px; font-weight: 500; }
  .aw { font-size: 14px; line-height: 1.35; color: var(--text2); }
  .cost { display: flex; gap: 8px; align-items: flex-start; margin: 10px 0 0 54px; font-size: 12.5px; line-height: 1.35; color: var(--b-warn); }
  .cost svg { flex: none; margin-top: 1px; }
  .use { margin: 12px 0 0 54px; padding: 9px 18px; border-radius: 999px; font-size: 14px; font-weight: 500; color: color-mix(in srgb, var(--advice) 30%, white); background: color-mix(in srgb, var(--advice) 24%, transparent); }
  .use:hover { filter: brightness(1.15); }
  .grp { margin: 16px 20px 6px; font: 500 12.5px/1 var(--mono); letter-spacing: .14em; text-transform: uppercase; color: var(--text2); }
  /* Model Picker (Franz 16/12, mockup affectUI): il quadratino col colore del modello (palette del 15/12, budget.modelColor) e l'iniziale;
     la riga scelta ha l'anello ambra e la spunta ambra. */
  .tr { display: flex; align-items: center; gap: 14px; width: calc(100% - 16px); min-height: 64px; margin: 0 8px; padding: 10px 12px; border-radius: 16px; transition: background-color .15s; }
  .tr:hover, .tr.on { background: var(--high); }
  .tr.on { box-shadow: inset 0 0 0 1.5px color-mix(in srgb, var(--wait) 60%, transparent); }
  .tr.on .ok { color: var(--wait); }
  /* Le barre (giudizio indicativo): tre righe sottili col colore del modello, che si riempiono quando il pannello si apre. */
  .grp .gi { margin-left: 10px; font: 400 11px/1 var(--mono); letter-spacing: .02em; text-transform: none; color: var(--text2); }
  .mb { flex: none; display: flex; flex-direction: column; gap: 3px; width: 58px; }
  .mbr { display: flex; align-items: center; gap: 5px; }
  .mbr i { width: 9px; font: 600 9px/1 var(--mono); font-style: normal; color: var(--text2); }
  .mbt { flex: 1; height: 4px; border-radius: 2px; background: var(--line); overflow: hidden; }
  .mbf { display: block; height: 100%; border-radius: 2px; background: var(--mc); transform-origin: left; animation: mb-grow 420ms cubic-bezier(.23, 1, .32, 1) both; }
  @keyframes mb-grow { from { transform: scaleX(0); } }
  @media (prefers-reduced-motion: reduce) { .mbf { animation: none; } }
  .msq { width: 36px; height: 36px; border-radius: 10px; display: grid; place-items: center; flex: none; font: 700 15px/1 var(--display); color: var(--mc); background: color-mix(in srgb, var(--mc) 14%, var(--high)); border: 1px solid color-mix(in srgb, var(--mc) 40%, transparent); }
  .tt { display: flex; align-items: center; gap: 10px; font-size: 15.5px; font-weight: 500; white-space: nowrap; }
  .ts { font-size: 12.5px; color: var(--text2); white-space: nowrap; overflow: hidden; }
  .ok { flex: none; color: var(--icon); }
  /* Il posto della spunta resta anche sulle righe non scelte: le barre stanno in colonna. */
  .ok.hid { visibility: hidden; }
  .rec { font: 600 11px/1.4 var(--mono); letter-spacing: .06em; text-transform: uppercase; color: var(--advice); background: color-mix(in srgb, var(--advice) 14%, transparent); border-radius: 999px; padding: 3px 9px; }
  /* L'effort come gruppo di tasti connessi (ButtonGroup dell'app): la scelta si arrotonda tutta. */
  .bgp { display: flex; gap: 2px; margin: 4px 20px 0; }
  /* Larghi quanto la loro parola (Franz, 07/10 21:16: «medium» usciva dal suo tasto a larghezze uguali). */
  .bgp button { position: relative; flex: 1 1 0; min-width: 0; height: 44px; border-radius: 8px; background: var(--high); font-size: 14px; font-weight: 500; transition: border-radius .2s cubic-bezier(.2, .8, .2, 1), background-color .2s; }
  .bgp button:first-child { border-radius: 22px 8px 8px 22px; }
  .bgp button:last-child { border-radius: 8px 22px 22px 8px; }
  .bgp button.on { border-radius: 22px; background: var(--primary); color: var(--on-primary); }
  .bgp button:not(.on):hover { filter: brightness(1.2); }
  .bgp i { position: absolute; top: 6px; right: 7px; width: 7px; height: 7px; border-radius: 50%; background: var(--advice); }
  .ed { margin: 10px 20px 0; font-size: 12.5px; color: var(--text2); }
  .opt { display: flex; flex-direction: column; align-items: flex-start; text-align: left; }
  .opt small { font-size: 12.5px; font-weight: 400; opacity: .8; margin-top: 2px; }
  .pill:disabled { padding-right: 12px; cursor: default; }
  .pm { display: inline-flex; margin-left: 4px; }
  /* Il gruppo Permessi (mockup del 14/10): tre per riga, la scelta piena, il tocco che chiede conferma col bordo ambra. */
  .perms { display: grid; grid-template-columns: repeat(3, 1fr); gap: 4px; margin: 4px 20px 0; }
  .perms button { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; min-height: 64px; padding: 6px; border-radius: 12px; background: var(--high); font-size: 12.5px; text-align: center; border: 2px solid transparent; }
  .perms button.on { background: var(--primary); color: var(--on-primary); }
  .perms button.armed { border-color: var(--b-warn); }
  .perms button:not(.on):hover { filter: brightness(1.2); }
  .pconf { margin: 10px 20px 0; font-size: 14px; color: var(--b-warn); }
  .pill:not(:disabled):hover { filter: brightness(1.2); }
  .trk, .arc { fill: none; stroke-width: 3; }
  .trk { stroke: var(--b-track); }
  .arc { stroke-linecap: round; transform: rotate(-90deg); transform-origin: center; }
  .note { padding: 0 16px; font-size: 12.5px; font-weight: 500; color: var(--b-label); letter-spacing: .03em; }
  /* Gruppo 4: le note (obiettivo, priorità, finestra) e gli Avvisi in cima al ⋮ del foglio della master. */
  .chrow { display: flex; padding: 4px 0 6px 16px; }
  /* La barra di stato della sessione (app-barra-stato-28-11): sotto il nome, a tutta larghezza, con la sua riga sottile. */
  header.tabs { padding: 0; border-bottom: 0; }
  .trow { display: block; }
  .mdot { position: absolute; top: 9px; right: 9px; width: 9px; height: 9px; border-radius: 50%; background: var(--icon); border: 2px solid var(--bg); }
  .gname { font-size: 19px; font-weight: 600; white-space: nowrap; }
  .gl { font-size: 12.5px; font-weight: 500; white-space: pre; }
  .cpill { flex: none; display: flex; align-items: center; gap: 6px; height: 33px; padding: 0 12px 0 10px; border-radius: 999px; background: var(--surface); font-size: 12.5px; font-weight: 500; white-space: nowrap; color: var(--text); }
  .cpill:not(:disabled):hover { filter: brightness(1.2); }
  .cpill:disabled { cursor: default; }
  .cpill b { font-weight: 500; }
  .plus { color: var(--b-good); }
  .minus { color: var(--b-alert); }
  .anchor { position: relative; flex: none; }
  /* Se neanche così ci sta, il nome del modello si taglia: il menu ⋮ non esce mai dalla riga. */
  /* Taglia solo di lato (app-pillola-p-tagliata-09-11, Franz 09/11 10:09): col riquadro portato alla linea di base da text-box,
     overflow: hidden tagliava le gambe di p, g, q e y («Opus»). */
  .pill .lbl { min-width: 0; overflow-x: clip; overflow-y: visible; }
  .scrim { position: fixed; inset: 0; z-index: 9; cursor: default; }
  .trig.open { position: relative; z-index: 11; animation: trig .22s ease-out; }
  @keyframes trig { from { rotate: -90deg; opacity: .3; } }
  /* Le voci del Genie: trasparenti e sfocate mentre la goccia si gonfia (--genie-k dalla transizione, motion.ts). */
  .panel.v3 > * { opacity: var(--genie-k, 1); filter: blur(calc((1 - var(--genie-k, 1)) * 10px)); }
  @media (prefers-reduced-motion: reduce) { .trig.open { animation: none; } }
  /* Il menu a pannello dell'app (AppMenuPanel): 380 px su desktop, voci con la spiegazione sotto. */
  .panel { position: absolute; right: 4px; top: 46px; z-index: 10; width: min(380px, calc(100vw - 24px)); background: var(--surface); border-radius: 20px; padding: 8px; box-shadow: 0 12px 40px rgb(0 0 0 / .5); border: 1px solid var(--line); }
  .ph { display: flex; align-items: center; gap: 12px; padding: 10px 12px 12px; font-size: 15.5px; }
  .mi { display: flex; gap: 14px; align-items: flex-start; width: 100%; padding: 12px; border-radius: 14px; text-align: left; color: var(--text); text-decoration: none; }
  .mi:hover { background: var(--high); }
  .mi svg { flex: none; fill: none; stroke: var(--icon); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .mi > span { display: flex; flex-direction: column; gap: 2px; }
  .mt { font-size: 15.5px; }
  .msub { font-size: 12.5px; color: var(--text2); }
  /* Il menu ⋮ nella forma della v3 (app-menu-v3-30-10): icone grigie nel binario, una voce per riga col filo. */
  .panel { background: var(--s1); border: 1px solid var(--line); border-radius: 14px; padding: 0; overflow: hidden; }
  .ph { min-height: 54px; padding: 0 12px 0 16px; border-bottom: 1px solid var(--line); font: 600 17px var(--display); }
  .mi { align-items: center; gap: 8px; min-height: 58px; padding: 9px 12px 9px 0; border-radius: 0; border-top: 1px solid var(--line); }
  .ph + .mi { border-top: 0; }
  .mi:hover { background: var(--s2); }
  .mi > :global(svg) { margin: 0 15px; stroke: var(--tx2); }
  .mt { font: 600 17px/1.2 var(--display); }
  .msub { font-size: 14px; line-height: 1.3; color: var(--tx2); }
  /* app-tieni-premuto-28-11: i tasti da tenere premuto in fondo al menu, uno per riga, col filo sopra come le voci. */
  .holds { display: flex; flex-direction: column; gap: 10px; padding: 14px 16px 16px; border-top: 1px solid var(--line); }
  .holds .ck-attached { margin-top: 0; }
  /* I fogli: in basso sul telefono, una scheda al centro da 600 px (fogli adattivi dell'app). */
  dialog { margin: auto; border: 0; color: var(--text); background: var(--surface); padding: 20px 20px 24px; width: min(560px, 100vw); max-height: 85vh; border-radius: 28px; }
  dialog::backdrop { background: rgb(0 0 0 / .55); }
  dialog :focus-visible { outline: 2px solid var(--icon); outline-offset: 2px; }
  @media (max-width: 599px) { dialog { margin: auto 0 0; max-width: 100vw; border-radius: 28px 28px 0 0; } }
  dialog h3 { font-size: 22px; font-weight: 600; margin: 12px 0 4px; }
  dialog h3:first-child { margin-top: 0; }
  .col { display: flex; flex-direction: column; gap: 12px; margin-top: 12px; }
  .tonal { background: var(--high); border-radius: 999px; padding: 12px 20px; font-weight: 500; }
  .tonal.filled { background: var(--primary); color: var(--on-primary); }
  .tonal:hover { filter: brightness(1.12); }
</style>
