<script lang="ts">
  import DropZone from './DropZone.svelte'
  import { inAppHash, touchedUrl } from './selezione'
  import { corsaInArrivo, volaFile } from './molla'
  import { untrack } from 'svelte'
  import { fade } from 'svelte/transition'
  import { COPY_HOLD_MS, newPill } from './animazioni'
  import type { Session, State } from './contract'
  import { MASTER } from './summary'
  import MasterHome from './MasterHome.svelte'
  import Header from './Header.svelte'
  import type { CmdOp, Event } from './contract'
  import type { Scheduled } from './masterHome'
  import type { FileAct } from './fileActions'
  import type { TranscriptEntry } from './contract'
  import type { ChangesView, StepDiff } from './contract'
  import type { Load } from './diff'
  import { merge, group } from './chatFeed'
  import { listEnd } from './viewport'
  import type { Sent, Status } from './chatRules'
  import { toggle } from './speech.svelte'
  import Feed from './Feed.svelte'
  import HeadsUpNote from './HeadsUpNote.svelte'
  import BgNote from './BgNote.svelte'
  import Changes from './Changes.svelte'
  import ReadingPill from './ReadingPill.svelte'
  import ElsewherePill from './ElsewherePill.svelte'
  import type { Alert } from './elsewhere'
  import QuestionCard from './QuestionCard.svelte'
  import InVista from './InVista.svelte'
  import { pinned } from './inVista'
  import { CHAT_ARG, optionText } from './questionRules'
  import { openFailure, openLimit, passArg, passTargets, ways } from './alertEvents'
  import { append, box as boxOf, inDraft } from './composer'
  import Composer from './Composer.svelte'
  import { ALTO } from './stagioni'
  import { stagioni } from './stagioniAccese.svelte'
  import PromptBox from './PromptBox.svelte'
  import Blocco from './Blocco.svelte'
  import { boxOpen, boxToggle } from './riquadri.svelte'
  import { huSeen } from './headsUpSeen.svelte'
  import { bgWarns, visibleHeadsUp } from './decide'
  import { rowOf, stepsState, toSend, withCards } from './nextSteps'
  import { t } from './t'
  import { waitingPc } from './durations'
  import { ctxNudge, handoffPrompt } from './masterService'
  import { reducedMotion, swapOnChange } from './motion'
  import { minePosition, mineStep, mineStops } from './mineJump'
  import { turns } from './chatTurns'
  import { withQuote, type Quote } from './quotes'
  import { copyHtml, copyText, selectedBlocks } from './copiaChat'
  import { panelDraft, savePanelDraft, takesKeyboard } from './panelEmbed'
  import { escCloses } from './panelTabs'
  import { dragHold } from './dragHold'
  import StatusBar from './StatusBar.svelte'
  import Tendina from './Tendina.svelte'
  import SessionDetails from './SessionDetails.svelte'
  import { altreOf, notesCount, pick as pickTab, tabCounts, type SessionTab } from './sessionTabs'
  import OtherSessions from './OtherSessions.svelte'
  import { MINUS, pill as changesOf } from './diff'
  import RigaAzioni from './RigaAzioni.svelte'
  import { ctxChip, pickedOf, rowShown } from './sessionBottom'
  import type { Snippet } from 'svelte'
  let { waiting = false, onDone = null, onOpenWait = null, onNewer = null, onLatest = null, focus = null, onFocused = () => {}, resultsRow = null, worksOn = false, perTe = null, onHeadsUp = null, onTask = null, st, s, entries, mine, onSend, onBack, onPick, onAnswer, onCmd, wide, events, sent, read, onRead, onPromptTo, slots, onAttach, onFile, onFiles = () => {}, onHandoff, elsewhere = null, elsewhereAway = null, onElsewhere = () => {}, onElsewhereDismiss = () => {}, waitingSince = null, updating = false, onSendAt = null, onSendTo = null, inject = null, onInjected = () => {}, onUsage = () => {}, onOlder = null, onGo = null, onReopen = null, appMenu = null, onDiff = null, onChanges = null, onMine = null, sheet = false, bare = false, front = false, onSubagents = null, openTab = null, onOpened = () => {}, askedTab = null, onTab = null }: {
    /**
     * app-posizioni-sistema-27-11 gruppo 4: la master nel suo foglio (MasterSheet). Tiene solo la conversazione: in fondo le Azioni in chip
     * e l'anellino del contesto come le sessioni; la riga dei dati e gli Avvisi vanno nel ⋮ della riga del foglio, niente pillole in cima.
     */
    sheet?: boolean
    /** app-web-dentro-mensola-27-12: nel pannello del desktop, senza intestazione né riga di icone; la tendina resta per «Altre N in Per te». */
    bare?: boolean
    /** Nel pannello la conversazione si sta ancora leggendo: due sagome al suo posto e il campo spento (app-cambio-sessione-30-12). */
    waiting?: boolean
    /** Nel pannello, la chat che si vede fra quelle montate: prende la tastiera. */
    front?: boolean
    /** Contratto 1.106: la riga «Risultati» in cima alla chat; nella sessione (gruppo 2) le sue righe nella tendina, `bare`, e i conteggi. */
    resultsRow?: import('svelte').Snippet<[boolean, ((fresh: number, all: number) => void) | null, boolean, () => void]> | null
    /** Il PC ha l'op `works` (app-lavori-per-aree-27-12): la scheda Risultati diventa «Lavori» e porta le sue carte. */
    worksOn?: boolean
    /** «Per te» in cima alla chat: tutto ciò che aspetta la persona in questa sessione (app-formato-unico-12-11); nella sessione le voci nella tendina. */
    perTe?: import('svelte').Snippet<[boolean, ((n: number) => void) | null]> | null
    /** app-richiesta-in-vista-22-12: «Fatto» e «Apri» della richiesta fissa sopra il campo. */
    onDone?: ((d: import('./queue').Done) => void) | null; onOpenWait?: ((wid: string) => void) | null
    /** La voce da portare in vista, da Cerca (app-cerca-pagina-03-11). */
    focus?: string | null; onFocused?: () => void
    /** Franz 16/12: l'elenco intero dei sottoagenti (op `subagents`); `openTab` apre Dettagli o il Model Picker appena la sessione è aperta. */
    onSubagents?: (() => Promise<import('./contract').Subagents | null>) | null; openTab?: 'dettagli' | 'tune' | 'risultati' | null; onOpened?: () => void
    /** app-pannello-schede-29-12: la tendina chiesta dalla testata del pannello ('chat' la chiude), e quella che è aperta adesso. */
    askedTab?: SessionTab | null; onTab?: ((tab: SessionTab) => void) | null
    st: State; s: Session; entries: TranscriptEntry[]; mine: [Sent, Status][]; onSend: (text: string) => void; onBack?: () => void
    onTask?: ((code: string) => void) | null; onHeadsUp?: ((text: string) => void) | null
    onPick: (name: string) => void; onAnswer: (session: string, n: number) => void
    onCmd: (op: CmdOp, arg?: string, text?: string) => void; wide: boolean; slots: (string | null)[]
    /** Allegati del «+»: prima /share, poi `report` (contratti 1.19 e 1.28). */
    onAttach: (files: File[], text: string) => void
    /** Un file della conversazione (contratto 1.24): il PC lo manda e si apre in una scheda. */
    onFile: (path: string, act: FileAct | 'prepare' | 'ahead' | 'preview' | 'seen', key: string) => void
    onFiles?: (fs: { path: string; key: string }[], act: 'save' | 'share' | 'prepare') => void
    /** Contratto 1.37: «Handoff, poi /clear» (prompt e /clear a turno finito, li gestisce App). */
    onHandoff: () => void
    /** L'avviso delle altre sessioni sotto la barra (Elsewhere). */
    elsewhere?: Alert | null; elsewhereAway?: import('./elsewhere').Away | null; onElsewhere?: () => void; onElsewhereDismiss?: () => void
    /** Da quando (ms) una lettura della conversazione aspetta il PC; null se nessuna è in volo (piano prestazioni, Task 7). */
    waitingSince?: number | null
    /** La copia a schermo è più vecchia dell'ultima attività e la prima lettura non è arrivata (Franz, 14/10 18:39). */
    updating?: boolean
    /** Contratto 1.63, «Manda alle…». */
    onSendAt?: ((text: string, at: number) => void) | null
    /** «@nome» nella chat della master. */
    onSendTo?: ((name: string, text: string) => void) | null
    /** Un testo da mettere nel campo, sotto quello che c'è («Parlane con la master» del Recap, 09/10); `n` cambia a ogni richiesta. */
    inject?: { text: string; n: number } | null; onInjected?: () => void
    /** La pillola della quota in testata porta a Utilizzo (09/10). */
    onUsage?: () => void
    /** Contratto 1.22: c'è una pagina più vecchia della conversazione; il tasto in cima la chiede. */
    onOlder?: (() => void) | null
    /** Contratto 1.127: aperta sul punto di un risultato, le voci dopo e l'ultima. */
    onNewer?: (() => void) | null; onLatest?: (() => void) | null
    /** Sul telefono: «Vai a» sul nome e il ≡ dell'app nella testata. */
    onGo?: ((name: string | null) => void) | null; onReopen?: ((name: string) => void) | null; appMenu?: import('svelte').Snippet | null
    /** Contratto 1.72: «Mostra tutto» sotto un passaggio, l'op `diff` con l'id della voce; null = il relay non la conosce. */
    onDiff?: ((id: string) => Promise<Load<StepDiff>>) | null
    /** Contratto 1.72: la vista «Modifiche», op `changes` con `file` = il percorso relativo o null; null = il relay non la conosce. */
    onChanges?: ((file: string | null) => Promise<Load<ChangesView>>) | null
    /** Il menu unico della sessione (app-menu-sessione-03-11): dove porta una voce di Tocca a te. */
    onMine?: ((kind: import('./sessionMenu').MenuKind) => void) | null
    events: Event[]; sent: Scheduled[]; read: Set<string>; onRead: (key: string) => void; onPromptTo: (session: string, text: string) => void
  } = $props()
  // Franz, 06/10 08:46: la master si apre sulla conversazione; la sua casa resta a un tocco («Casa»).
  let conversation = $state(true)
  const home = $derived(s.name === MASTER && !conversation)

  // app-web-dentro-mensola-27-12: nel pannello la bozza e le citazioni restano anche se la pagina viene scaricata; ogni sessione ha la sua Chat.
  const memory = (() => { try { return localStorage } catch { return null } })()
  const kept = untrack(() => (bare ? panelDraft(memory, s.name) : null))
  let draft = $state(kept?.text ?? '')
  $effect(() => { if (bare) savePanelDraft(memory, s.name, draft, quotes) })
  // Una bozza per sessione (DraftStore dell'app): cambiando sessione la bozza resta dov'era.
  const drafts: Record<string, string> = {}
  let shown = s.name
  // Contratto 1.72: la vista «Modifiche» aperta sopra la sessione; cambiando sessione si chiude.
  let changesOpen = $state(false)
  // app-citazione-sparisce-04-12 (Franz 04/12 12:40, «se non invio in tempo la citazione scompare»): le citazioni stanno nella bozza
  // della sessione come il testo. Prima le svuotava un effetto che leggeva `s`, e quindi ripartiva a ogni stato nuovo dal PC.
  const quotesBy: Record<string, Quote[]> = {}
  $effect.pre(() => { const name = s.name; if (name !== shown) { drafts[shown] = draft; draft = drafts[name] ?? ''; quotesBy[shown] = quotes; quotes = quotesBy[name] ?? []; shown = name; changesOpen = false; tab = 'chat' } })
  let list: HTMLElement | undefined = $state()
  // Citare la trascrizione (app-citazione-trascrizione-07-11, Franz 07/11 20:06): selezionando un pezzo di un messaggio, vicino
  // alla selezione «Cita» e «Cita tutto»; i pezzi vanno sopra il campo e partono in Markdown con la risposta (Composer).
  let quotes = $state<Quote[]>(kept?.quotes ?? [])
  let quoteId = kept ? Math.max(-1, ...kept.quotes.map(q => q.id)) + 1 : 0
  let qsel = $state<{ x: number; y: number; text: string; all: string; at: number | null; url: string | null } | null>(null)
  function selected() {
    const sel = document.getSelection()
    if (!sel || sel.isCollapsed || !sel.rangeCount || !list) { qsel = null; return }
    const n = sel.anchorNode
    const el = (n instanceof Element ? n : n?.parentElement)?.closest<HTMLElement>('[data-quote]')
    if (!el || !list.contains(el)) { qsel = null; return }
    const r = sel.getRangeAt(0).getBoundingClientRect()
    const text = copyText(selectedBlocks(sel.getRangeAt(0), list)) || sel.toString()
    if (text !== qsel?.text) qcopied = false
    qsel = { x: r.left + r.width / 2, y: r.top, text, all: el.dataset.quote ?? '', at: Number(el.dataset.quoteAt) || null, url: touchedUrl(sel.getRangeAt(0), el) }
  }
  // app-copia-elenchi-30-12: Ctrl+C, il tasto destro e «Copia» mettono negli appunti lo stesso testo di «Cita», e l'HTML per Gmail e Word. Un campo
  // di testo copia da sé. Con più chat in vista vale quella toccata; con una sola anche «Seleziona tutto».
  function onCopy(e: ClipboardEvent) {
    const sel = document.getSelection()
    if (e.defaultPrevented || !e.clipboardData || !list || !sel || sel.isCollapsed || !sel.rangeCount || (e.target as Element | null)?.closest?.('input, textarea')) return
    const r = sel.getRangeAt(0), seen = [...document.querySelectorAll('[data-chat-list]')].filter(l => !l.closest('[inert]') && r.intersectsNode(l))
    if (seen.length !== 1 || seen[0] !== list) return
    const b = selectedBlocks(r, list)
    if (!b.length) return
    e.preventDefault()
    e.clipboardData.setData('text/plain', copyText(b)); e.clipboardData.setData('text/html', copyHtml(b))
  }
  $effect(() => { document.addEventListener('copy', onCopy); return () => document.removeEventListener('copy', onCopy) })
  // app-copia-selezione-04-12 (Franz 04/12 12:37, «oltre a cita e cita tutto deve esserci copia»): «Copia» mette negli appunti
  // esattamente il testo selezionato; il tasto diventa «Copiato» per COPY_HOLD_MS, come il tasto Copia dell'app, poi la barra si
  // chiude.
  let qcopied = $state(false)
  let qcopyTimer: ReturnType<typeof setTimeout> | undefined
  async function copySel(text: string) {
    let ok = false
    // La copia della selezione passa da `onCopy`, coi due formati; se il browser la rifiuta resta il testo semplice.
    try { ok = document.execCommand('copy') } catch { /* sotto */ }
    if (!ok) try { await navigator.clipboard.writeText(text); ok = true } catch { /* niente copia: il tasto non dice «Copiato» */ }
    if (!ok) return
    qcopied = true
    clearTimeout(qcopyTimer)
    qcopyTimer = setTimeout(() => { if (qsel?.text === text && qcopied) { document.getSelection()?.removeAllRanges(); qsel = null }; qcopied = false }, COPY_HOLD_MS)
  }
  $effect(() => () => clearTimeout(qcopyTimer))
  // app-apri-url-selezione-22-12 (Franz 22/12 18:19): «Apri» quando la selezione tocca un indirizzo; quelli di supervisor si aprono qui.
  function openSel(url: string) {
    const hash = inAppHash(url)
    if (hash) location.hash = hash; else window.open(url, '_blank', 'noopener')
    document.getSelection()?.removeAllRanges(); qsel = null
  }
  $effect(() => { document.addEventListener('selectionchange', selected); return () => document.removeEventListener('selectionchange', selected) })
  function quote(text: string, at: number | null) {
    document.getSelection()?.removeAllRanges(); qsel = null
    // Subito, non a fine giro: sul telefono la tastiera si apre solo dentro il tocco.
    quotes = withQuote(quotes, text, at, quoteId++, () => composer?.focus())
  }
  // Con pagine più vecchie da caricare i messaggi mandati prima della pagina aspettano la loro: sotto «Carica i messaggi
  // precedenti» c'erano solo i prompt di Franz con «elaborato», senza le risposte (04/11 20:31, inventario-serra).
  const items = $derived(group(merge(entries, mine, onOlder != null)))
  // app-campo-stagioni-30-12: a conversazione nuova, senza messaggi, la scena della stagione è intera sopra il campo.
  const vuota = $derived(!items.length && !s.outcome && !s.question && s.state !== 'busy' && s.state !== 'awaiting' && waitingSince == null)
  let stageH = $state(0)
  // La riga «in attesa del PC»: l'orologio gira solo con una lettura in volo.
  let waitNow = $state(Date.now())
  $effect(() => {
    if (waitingSince == null) return
    waitNow = Date.now()
    const id = setInterval(() => (waitNow = Date.now()), 1_000)
    return () => clearInterval(id)
  })
  const waitS = $derived(waitingPc(entries.length > 0, waitingSince, waitNow))
  // Contratto 1.58: la quota finita ancora da decidere per questa sessione.
  const limit = $derived(openLimit(events, s, st.ts, st.attention ?? []))
  const hhmm = (sec: number) => new Date(sec * 1000).toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' })
  const limitWays = $derived(limit ? ways(limit, { otherAccount: t.quotaWayOther, atReset: t.quotaWayReset, pass: t.quotaWayPass, otherModel: t.quotaWayModel }, hhmm) : [])
  let picking = $state(false)
  // Contratto 1.61: il turno finito in errore ancora da riprendere.
  const failure = $derived(openFailure(events, s, st.ts, st.attention ?? []))
  // I consigli dell'ultima risposta di Claude, se dopo non c'è altro che passaggi.
  const last = $derived.by(() => { const it = [...items].reverse().find(i => i.type !== 'tool' && i.type !== 'steps'); return it?.type === 'claude' ? it.entry : null })
  // app-prossimi-scheda-01-01: quali voci ci sono ancora lo dice lo stato, se è di dopo il messaggio; una voce con la sua scheda la apre, e
  // sparisce quando la scheda si chiude. `steps` sono le altre, che vanno nel campo come prima.
  const nextRow = $derived(last ? rowOf(last.text ?? '', last.at, stepsState(s)) : [])
  const steps = $derived(toSend(nextRow).map(x => x.text))

  let composer: Composer | undefined = $state()
  let injected = 0
  $effect(() => {
    if (!inject || inject.n === injected) return
    injected = inject.n
    const x = inject.text
    untrack(() => { draft = draft.trim() ? `${draft.trimEnd()}\n${x}` : x; onInjected(); queueMicrotask(() => composer?.focus()) })
  })
  // Un'azione già nel campo non si accoda di nuovo (app-prossimi-concatenabili-01-12: due tocchi svelti sullo stesso chip).
  function pick(step: string) { if (!inDraft(draft, step)) draft = append(draft, step, t.then); composer?.focus() }
  // I box sopra il campo, aperti o chiusi come li hai lasciati: Prossimi aperto, Ricorrenti chiuso.
  const saved = (k: string, d: boolean) => { try { const v = localStorage.getItem(k); return v == null ? d : v === '1' } catch { return d } }
  const save = (k: string, v: boolean) => { try { localStorage.setItem(k, v ? '1' : '0') } catch { /* senza memoria resta per la sessione */ } }
  let recurringOpen = $state(saved('cm.recurring_open', false))
  const idle = $derived(s.state === 'idle' && !s.question)
  // app-riall-3-doppioni-16-11 (direzione A): in una sessione i Prossimi stanno solo sopra il campo, non nel campo né nel turno.
  // Gruppo 4: nel foglio anche la master ha i Prossimi solo nei chip, come le sessioni; nel campo resta il suggerito del terminale.
  // app-prossimi-un-posto-30-11 (Franz 30/11 10:16, «Solo sopra il box»): così anche la master in colonna, e nessun messaggio li ripete nel piede.
  const stepsBox = $derived(idle ? boxOf(steps, s.suggestion, draft, 4, true) : { field: null, rows: [] })
  const boxRow = $derived(idle ? withCards(nextRow, stepsBox.rows) : [])
  // app-prossimi-concatenabili-01-12: la riga delle Azioni tiene anche quelle già toccate, al loro posto con la spunta, così le altre si
  // toccano in fila; le sue azioni vengono dal box a campo vuoto, che non toglie quelle già nel campo.
  const chipBox = $derived(idle ? boxOf(steps, s.suggestion, '', 4, true) : { field: null, rows: [] })
  const recurringRows = $derived(s.name === MASTER ? (st.recurring ?? []).filter(r => !inDraft(draft, r.prompt)).map(r => ({ label: r.label, text: r.prompt, direct: !r.param && idle })) : [])
  // Contratto 1.37: la proposta del contesto pieno sopra il campo; chiusa, torna alla fascia dopo (70, 80).
  const loadDismissed = (): Record<string, number> => { try { return JSON.parse(localStorage.getItem('cm.ctx_dismissed') ?? '{}') } catch { return {} } }
  let dismissed = $state(loadDismissed())
  // Contratto 1.51: senza un comando di handoff la proposta non serve.
  const nudge = $derived(home || handoffPrompt(st, s, () => '') == null ? null : ctxNudge(s, dismissed[s.name] ?? null))
  // app-riquadri-chiusi-16-11: gli avvisi della sessione (--bg, nota di Claude Code) in una pillola sola, col loro numero.
  const notesN = $derived(notesCount(bgWarns(s), !!onHeadsUp && !!visibleHeadsUp(s, huSeen.set)))

  // app-posizioni-sistema-27-11 gruppo 2 (B «Foglio»): in una sessione, non nella master, sotto il nome la riga di icone Chat · Per te ·
  // Risultati · Modifiche · Dettagli al posto delle due righe di pillole e della riga dei dati; una scheda diversa da Chat fa scendere la
  // tendina sopra la chat, fino al campo, col contenuto di oggi di quella sezione (Avvisi dentro Per te). Si chiude toccando di nuovo la
  // scheda aperta o Chat, tirandola su, con Esc. I numeri dalla regola di sessionTabs.ts; Per te e Risultati restano montati nella
  // tendina chiusa e dicono quanti sono.
  const tabsOn = $derived(s.name !== MASTER && !s.master)
  // app-barra-stato-28-11 (variante C): la riga di icone lascia il posto alla barra di stato, a sinistra Per te, Risultati e Modifiche
  // coi numeri, a destra modello · effort, quota e contesto, che aprono Dettagli; le schede Chat e Dettagli spariscono (si torna alla chat
  // toccando di nuovo l'icona aperta, tirando su la tendina, con Esc o con Indietro). Anche nel foglio aperto della master, sotto il titolo,
  // coi numeri dalle stesse regole: il suo Per te con gli Avvisi, i Risultati, le Modifiche; le stesse tendine.
  const barOn = $derived(tabsOn || sheet || bare)
  // app-posizioni-sistema-27-11 gruppo 4 (B «Foglio»: «la master tiene solo la conversazione, così niente compare due volte»): nel foglio la
  // master ha in fondo quello delle sessioni (gruppo 3: le Azioni in chip sopra il campo, nascoste scrivendo; il chip «Contesto N% ·
  // Handoff» dal 70 %, solo con un comando di handoff). In cima niente riga dei dati né pillole: dal 28/11 la barra di stato (sopra), e le
  // voci del ⋮ di prima nel ⋮ della riga del foglio (Header `inSheet`, prestato con headMore); le altre sessioni nel tabellone della home.
  const bottomOn = $derived(tabsOn || sheet || bare)
  let tab = $state<SessionTab>('chat')
  // La sezione nella tendina, anche mentre si richiude; `opened` conta le aperture, così Modifiche si rilegge a ogni apertura.
  let lastTab = $state<SessionTab>('perte')
  let opened = $state(0)
  let perTeN = $state(0), resNew = $state(0), resAll = $state(0)
  const changesNow = $derived(changesOf(s))
  // app-header-altre-sessioni-02-12 (proposta E): la quarta icona conta le altre sessioni che ti aspettano, o il turno finito altrove.
  // Nel foglio della master no: le altre sessioni stanno nel tabellone della home.
  const counts = $derived({ ...tabCounts(perTeN, notesN, resNew, changesNow?.files), ...altreOf(sheet ? null : elsewhere) })
  const tabLabel: Record<SessionTab, string> = $derived({ chat: t.tabChat, perte: t.forYou, risultati: worksOn ? t.works : t.watchResults, modifiche: t.changesTitle, altre: t.boxOthers, dettagli: t.tabDetails })
  function choose(key: string) {
    const next = pickTab(tab, key)
    if (next !== 'chat' && next !== tab) { lastTab = next; opened++ }
    tab = next
  }
  const closeTab = () => { tab = 'chat' }
  // Franz 16/12: dalla home il chip del modello apre il Model Picker, «Corsie e albero» dei sottoagenti apre Dettagli, appena la sessione c'è.
  // La richiesta vale per un momento (App la toglie dopo 2 s): la pagina della sessione può nascere due volte durante la transizione, e
  // ogni istanza la esegue una volta sola.
  let tabAsked: string | null = null
  $effect(() => {
    const want = openTab, h = header
    if (!want || tabAsked === want) return
    if (want === 'tune' && !h) return
    tabAsked = want
    untrack(() => {
      if (want === 'dettagli' || want === 'risultati') { if (tab !== want) choose(want) }
      else requestAnimationFrame(() => h?.openTune())
      onOpened()
    })
  })
  $effect(() => {
    const want = askedTab
    if (want) untrack(() => { if (want !== tab) { if (want === 'chat') closeTab(); else choose(want) } onTab?.(tab) })
  })
  $effect(() => { const now = tab; untrack(() => { if (!askedTab) onTab?.(now) }) })
  // Nel pannello la barra di stato, che altrove ascolta Esc, non c'è.
  $effect(() => {
    if (!bare || !front || tab === 'chat') return
    const esc = (e: KeyboardEvent) => { if (escCloses(e, tab, !!document.querySelector('dialog[open]'))) { e.preventDefault(); closeTab() } }
    window.addEventListener('keydown', esc)
    return () => window.removeEventListener('keydown', esc)
  })
  // Alt+1…6 ed Esc valgono col fuoco in questa sessione: due sessioni affiancate non cambiano insieme.
  let section = $state<HTMLElement>()
  let header: Header | undefined = $state()
  // Nel pannello il campo prende la tastiera quando la chat compare e quando la finestra torna attiva, senza aprire niente.
  // Il fuoco rimasto nella chat appena nascosta (`inert`) non conta.
  $effect(() => {
    if (!front || waiting) return
    const take = () => { if (takesKeyboard(document.activeElement?.closest('[inert]') ? null : document.activeElement, tab !== 'chat' || changesOpen || !!document.querySelector('dialog[open]'))) composer?.focus() }
    untrack(take)
    window.addEventListener('focus', take)
    return () => window.removeEventListener('focus', take)
  })
  function dismissNudge() {
    dismissed = { ...dismissed, [s.name]: nudge! }
    try { localStorage.setItem('cm.ctx_dismissed', JSON.stringify(dismissed)) } catch { /* resta per la sessione */ }
  }
  // app-posizioni-sistema-27-11 gruppo 3 (in basso si scrive): in una sessione le Azioni sono una riga di chip sopra il campo, nascosta
  // appena si scrive; il contesto è un anellino nel campo che apre il suo foglio, e dal 70 % il chip «Contesto 72% · Handoff» è il primo
  // della riga. Le regole in sessionBottom.ts. La master resta com'è fino al suo foglio (gruppo 4).
  // Gruppo 4: nel foglio il suggerito del terminale è il primo chip (riempie il campo come «Usa»), invece di una riga sua sopra il campo
  // stretto: alla conversazione della master restano almeno 200 px a metà, a 360 × 780.
  const sheetSug = $derived(sheet ? chipBox.field : null)
  const azioni = $derived<{ text: string; blocking: boolean; terminal?: boolean; wid?: string | null }[]>(bottomOn && !home ? [...(sheetSug ? [{ text: sheetSug, blocking: false, terminal: true }] : []), ...(idle ? withCards(nextRow, chipBox.rows) : [])] : [])
  const picked = $derived(pickedOf(azioni.filter(a => !a.wid).map(a => a.text), draft))
  const chipCtx = $derived(bottomOn ? ctxChip(s.context, s.state === 'idle', handoffPrompt(st, s, () => '') != null) : null)
  const azioniOn = $derived(bottomOn && rowShown(azioni.length, chipCtx != null, draft, picked.size > 0))
  // File trascinati sulla colonna: vanno nel campo come quelli scelti con il +.
  let dragging = $state(false)
  let dragN = $state(0)
  const hasFiles = (e: DragEvent) => !!e.dataTransfer?.types.includes('Files')
  // Il riquadro resta solo mentre il file è sopra questa colonna; un rilascio in qualunque punto lo spegne (app-web-trascina-riquadro-12-11).
  const hold = dragHold(v => (dragging = v))
  $effect(() => {
    const off = () => hold.off()
    window.addEventListener('drop', off, true); window.addEventListener('dragend', off, true)
    return () => { window.removeEventListener('drop', off, true); window.removeEventListener('dragend', off, true); hold.off() }
  })
  // Uscito davvero: il puntatore va fuori dalla colonna; Safari non dice dove va, e allora vale solo l'uscita dalla colonna stessa.
  const leftColumn = (e: DragEvent) => { const to = e.relatedTarget as Node | null; return to ? !(e.currentTarget as HTMLElement).contains(to) : e.target === e.currentTarget }
  function onDrop(e: DragEvent) {
    if (!hasFiles(e)) return
    e.preventDefault()
    hold.off()
    const fl = [...(e.dataTransfer?.files ?? [])]
    if (composer?.addFiles(fl)) { volaFile(fl.map((f) => f.name), e.clientX, e.clientY, (e.currentTarget as HTMLElement | null)?.querySelector('.field') ?? null); composer.focus() }
  }
  // In fondo alla conversazione: subito all'apertura (e dopo che la colonna ha preso la sua misura), con l'animazione
  // quando arriva qualcosa di nuovo, ma solo se si era già in fondo: chi sta rileggendo più su resta dov'è (Franz, 06/10 10:03).
  let settled = false
  let atEnd = $state(true)
  // Da Cerca: la voce trovata al centro, con un lampo giallo; la chat smette di seguire la fine finché non si torna giù, e il primo
  // assestamento in fondo dell'apertura non la riporta giù (`held`). Si riprova a ogni voce nuova finché la voce non è disegnata.
  let held = false
  // Una volta per istanza: la chat può essere rimontata subito dopo l'apertura, e la nuova deve rifare il salto.
  let handled: string | null = null
  let flash = $state<string | null>(null)
  $effect(() => {
    items.length
    if (!focus || !list || focus === handled) return
    const el = list.querySelector<HTMLElement>(`[data-entry="${CSS.escape(focus)}"]`)
    if (!el) return
    held = true; settled = true; atEnd = false; handled = focus
    const id = focus
    // Un salto, ripetuto per due fotogrammi: le voci fuori schermo hanno content-visibility e un'altezza stimata, e mentre si
    // disegnano la voce cercata si sposta; uno scorrimento morbido finiva più su (app-ricerca-al-punto-06-11).
    const center = () => el.scrollIntoView({ block: 'center', behavior: 'auto' })
    requestAnimationFrame(() => {
      center(); requestAnimationFrame(() => { center(); requestAnimationFrame(center) })
      flash = id; setTimeout(() => { if (flash === id) flash = null }, 2200)
    })
    onFocused()
  })
  // app-trova-messaggi-20-11 (Franz 21:12, «ok A»): il salto fra i miei messaggi. Le fermate sono le richieste dei turni (mineJump.ts);
  // il salto porta il messaggio al centro e lo accende col lampo di Cerca; si comincia dall'ultimo. La barra sta al posto del campo,
  // sotto il pollice; arrivati al più vecchio con pagine prima, la freccia su le carica e prosegue.
  let jumping = $state(false)
  let jumpAt = $state<string | null>(null)
  let jumpOlder = false
  const stops = $derived(mineStops(turns(items)))
  function jumpTo(id: string) {
    const el = list?.querySelector<HTMLElement>(`[data-mine="${CSS.escape(id)}"]`)
    jumpAt = id
    if (!el) return
    held = true; settled = true; atEnd = false
    el.scrollIntoView({ block: 'center', behavior: reducedMotion() ? 'auto' : 'smooth' })
    flash = id; setTimeout(() => { if (flash === id) flash = null }, 2200)
  }
  function jump(dir: -1 | 1) {
    if (dir < 0 && jumpAt != null && jumpAt === stops[0] && onOlder) { jumpOlder = true; atEnd = false; onOlder(); return }
    const n = mineStep(stops, jumpAt, dir)
    if (n) jumpTo(n)
  }
  $effect(() => {
    const s0 = stops
    if (!jumpOlder) return
    untrack(() => { const n = mineStep(s0, jumpAt, -1); if (n && n !== jumpAt) { jumpOlder = false; requestAnimationFrame(() => jumpTo(n)) } })
  })
  const jumpPos = $derived(minePosition(stops, jumpAt))
  function jumpClose() { jumping = false; jumpAt = null; jumpOlder = false; toQuestion() }
  function toQuestion() { if (list) { atEnd = true; auto = true; list.scrollTo({ top: endOf(list), behavior: 'smooth' }) } }
  let auto = false
  // Il fondo vero della lista, non mezzo pixel oltre: con lo zoom delle dita il gesto laterale sposta l'inquadratura (viewport.ts).
  const endOf = (el: HTMLElement) => listEnd(el.scrollHeight, parseFloat(getComputedStyle(el).height) || el.clientHeight)
  // Solo un cambio vero di sessione riporta in fondo: `s` è un oggetto nuovo a ogni stato del relay (Franz, 07/10 14:53).
  let shownName: string | undefined
  $effect.pre(() => { if (s.name !== shownName) { shownName = s.name; settled = false; atEnd = true; held = false } })
  $effect(() => {
    items.length; s.question
    if (home || !list) return
    const el = list
    if (!settled) { requestAnimationFrame(() => { if (held) return; el.scrollTop = endOf(el); settled = true; atEnd = true }); return }
    if (!atEnd) return
    // Già in fondo non c'è scorrimento e quindi nemmeno `scrollend`: il segno «scorrimento nostro» non deve restare acceso.
    if (el.scrollHeight - el.scrollTop - el.clientHeight < 2) return
    // app-messaggio-master-effetto-27-11: una risposta che arriva fa lei la sua corsa (arriva, molla.ts); deciso dopo che è montata.
    queueMicrotask(() => {
      if (corsaInArrivo()) return
      auto = true
      setTimeout(() => { auto = false }, 1000)
      el.scrollTo({ top: endOf(el), behavior: 'smooth' })
    })
  })
  // Voce 1 di app-animazioni-seconde-26-11 (Messaggio che entra): mentre leggi più in alto, i messaggi arrivati si contano e il tasto
  // per tornare in fondo diventa la pillola «N nuovi ↓»; in fondo il conto riparte da zero.
  // Si contano solo le voci arrivate dopo l'ultima che si conosceva: quelle più vecchie caricate in cima non sono nuove.
  let unseen = $state(0)
  let lastId: string | null = null
  $effect(() => {
    const list = entries
    untrack(() => {
      const end = list.at(-1)?.id ?? null
      if (atEnd || home) unseen = 0
      else if (lastId != null && end !== lastId) { const k = list.findIndex(e => e.id === lastId); if (k >= 0) unseen += list.length - 1 - k }
      lastId = end
    })
  })
  $effect(() => { if (atEnd) unseen = 0 })
  // Una colonna che cambia larghezza fa andare a capo i testi: resta in fondo se lo era. Lo scorrimento animato nostro non
  // conta come «ha lasciato il fondo» finché non finisce.
  $effect(() => {
    if (!list) return
    const el = list
    // Conta la direzione: salire lascia il fondo (anche durante un nostro scorrimento), solo scendere ci torna. Senza, la testata
    // della master che si chiude allunga la lista, la distanza dal fondo scende sotto 40, la testata riappare e si salta in fondo.
    let lastTop = el.scrollTop
    const gap = () => el.scrollHeight - el.scrollTop - el.clientHeight
    // Franz 27/11 15:17: la lista che si muove (data-moving) non fa partire la corsa di una risposta (arriva, molla.ts).
    let still: ReturnType<typeof setTimeout> | undefined
    // app-chat-parte-dalla-fine-30-11: il fondo si lascia solo per un gesto vero, come sul telefono (NestedScrollSource.UserInput): il dito,
    // la rotella, il puntatore, un tasto fuori dal campo. Una voce che si accorcia fa scendere scrollTop al nuovo limite, e l'evento arrivava
    // quando un'altra voce era già cresciuta: sembrava una salita, e la lista smetteva di seguire il fondo a centinaia di px dall'ultimo
    // messaggio (prova del 30/11, «storefront» della demo: 544 px).
    let userAt = -Infinity
    const intent = () => { userAt = performance.now() }
    const keyIntent = (e: KeyboardEvent) => { if (!(e.target instanceof Element && e.target.closest('textarea, input, [contenteditable]'))) intent() }
    const byUser = () => performance.now() - userAt < 1000
    const onScroll = () => {
      el.dataset.moving = 'true'
      clearTimeout(still)
      still = setTimeout(() => { delete el.dataset.moving }, 150)
      const dir = el.scrollTop - lastTop
      lastTop = el.scrollTop
      if (dir < 0 && gap() > 2 && byUser()) atEnd = false
      else if (dir > 0 && !auto && gap() < 40) atEnd = true
    }
    // app-posizioni-sistema-27-11, prova 1447: mentre il foglio della master si muove la chat è un blocco rigido (data-sheet-frozen): niente
    // salti in fondo, la riporta lui con una corsa breve quando si ferma.
    // app-chat-parte-dalla-fine-30-11 (Franz 30/11 15:24, «spesso il primo caricamento di una sessione non parte dalla fine»): in fondo la
    // lista segue anche il contenuto che cresce dopo il salto, non solo la sua misura: una voce sopra lo schermo che si disegna davvero
    // (content-visibility contava 120 px), un'immagine o un blocco che arrivano dopo. In fondo l'ancoraggio dello scorrimento è spento
    // (.atend), e la lista restava dov'era, centinaia di px sopra l'ultimo messaggio, convinta di essere in fondo. Non durante la corsa di
    // una risposta che arriva (molla.ts) né durante il nostro scorrimento morbido: finito quello, il fondo si riprende (onEnd). Nemmeno
    // subito dopo un tocco nella lista: un blocco aperto col dito in fondo cresce, e se ne vede l'inizio.
    const pin = () => { if (atEnd && !auto && !home && !byUser() && !corsaInArrivo() && !el.closest('[data-sheet-frozen]') && gap() > 0.5) el.scrollTop = endOf(el) }
    const onEnd = () => { lastTop = el.scrollTop; clearTimeout(still); delete el.dataset.moving; if (auto) { auto = false; if (gap() < 40) atEnd = true } pin() }
    const ro = new ResizeObserver(pin)
    // Le voci una per una, e quelle che entrano dopo (messaggi nuovi, pagine più vecchie).
    // Il riquadro intero (border-box), non solo il contenuto: anche un margine interno che cresce sposta il fondo.
    const watch = (x: Element) => ro.observe(x, { box: 'border-box' })
    const mo = new MutationObserver((ms) => { for (const m of ms) for (const n of m.addedNodes) if (n instanceof Element) watch(n) })
    el.addEventListener('scroll', onScroll, { passive: true })
    el.addEventListener('scrollend', onEnd)
    for (const ev of ['wheel', 'touchmove', 'pointerdown'] as const) el.addEventListener(ev, intent, { passive: true })
    addEventListener('keydown', keyIntent, true)
    ro.observe(el)
    for (const c of el.children) watch(c)
    mo.observe(el, { childList: true })
    return () => {
      clearTimeout(still); el.removeEventListener('scroll', onScroll); el.removeEventListener('scrollend', onEnd)
      for (const ev of ['wheel', 'touchmove', 'pointerdown'] as const) el.removeEventListener(ev, intent)
      removeEventListener('keydown', keyIntent, true); ro.disconnect(); mo.disconnect()
    }
  })
</script>

<!-- tabindex -1: un tocco dentro la sessione le dà il fuoco, così Alt+1…5 ed Esc della riga di icone valgono per lei (gruppo 2). -->
<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
<section class="chat" class:dragging class:master={s.name === MASTER} class:reading={s.name === MASTER && !atEnd} aria-label={s.name} bind:this={section} tabindex={barOn ? -1 : undefined}
  ondragover={(e) => { if (hasFiles(e)) { e.preventDefault(); dragN = e.dataTransfer?.items?.length ?? 0; hold.over() } }} ondragleave={(e) => hold.leave(leftColumn(e))} ondrop={onDrop}>
  {#if dragging}<DropZone n={dragN} to={s.name} />{/if}
  <Header bind:this={header} {st} {s} wide={wide} {onBack} {onCmd} onPrompt={onSend} {onHandoff} {onUsage} {onGo} {onReopen} {appMenu} {onMine} onChanges={onChanges ? () => (changesOpen = true) : null} tabs={tabsOn ? tabsRow : null}
    inSheet={sheet || bare} />
  <!-- app-barra-stato-28-11: nel foglio aperto della master la barra di stato sta subito sotto la riga del foglio, al posto dell'ultimo esito. -->
  {#if sheet}{@render tabsRow(null)}{/if}
  <!-- Franz 24/10 18:58: la riga «Home» sopra la conversazione della master è tolta: l'intestazione resta più bassa. -->

  <!-- Contratto 1.146: l'avviso su /logout nelle sessioni lanciate con --bg, fisso sotto l'intestazione. -->
  <!-- I blocchi in cima alla chat, ognuno ridotto a una riga (app-formato-unico-12-11): «Per te», poi «Risultati». -->
  <!-- app-riquadri-chiusi-16-11 (Franz 16/11 20:02): i riquadri della sessione in una riga di pillole col numero, aperti al tocco;
       da solo si apre soltanto «Per te» con una voce che aspetta. Lo stato resta per sessione. Un riquadro aperto prende la riga intera. -->
  <!-- app-posizioni-sistema-27-11 gruppo 2: in una sessione le pillole lasciano il posto alla riga di icone; restano nella master (gruppo 4). -->
  {#if !tabsOn && !sheet && !bare}
  <div class="riq" data-testid="chat-riquadri">
    {#if perTe && !home}{@render perTe(false, null)}{/if}
    {#if notesN}<Blocco pill icon="warn" title={t.boxNotes} n={notesN} amber open={boxOpen(s.name, 'avvisi')} testid="chat-avvisi" onToggle={() => boxToggle(s.name, 'avvisi')}>
      <div class="inbox"><BgNote {s} />{#if onHeadsUp}<HeadsUpNote {s} now={st.ts} onPropose={onHeadsUp} />{/if}</div>
    </Blocco>{/if}
    {#if elsewhere}<Blocco pill icon={elsewhere.type === 'waiting' ? 'windows' : 'flag'} title={t.boxOthers} n={elsewhere.type === 'waiting' ? elsewhere.sessions.length : 1} amber={elsewhere.type === 'waiting'} open={boxOpen(s.name, 'altre')} testid="chat-altre" onToggle={() => boxToggle(s.name, 'altre')}>
      <div class="inbox"><ElsewherePill alert={elsewhere} onOpen={onElsewhere} onDismiss={onElsewhereDismiss} away={elsewhereAway} now={st.ts} /></div>
    </Blocco>{/if}
    {#if resultsRow}{@render resultsRow(false, null, false, () => {})}{/if}
  </div>
  {/if}
  <div class="stage" class:fade={barOn} class:waiting bind:clientHeight={stageH}>
  {#if waiting}<div class="sagome" data-testid="sagome" aria-hidden="true" out:fade={{ duration: 110 }}><i></i><i></i></div>{/if}
  <div class="lines" class:dots={home} class:atend={atEnd} bind:this={list} data-chat-list data-at-end={atEnd}>
    {#if home}
      <MasterHome {st} master={s} {entries} onConversation={() => (conversation = true)} onStep={pick} onSendStep={onSend}
        {onAnswer} {onOpenWait} onSession={onPick} onSpeak={(x) => toggle(x, s.name)} {events} {sent} {read} {onRead} onPrompt={onPromptTo} {onCmd} />
    {:else}
    {#if onOlder}<button class="older" onclick={() => { atEnd = false; onOlder() }}>{t.loadOlder}</button>{/if}
    {#key s.name}<Feed {flash} {focus} {s} {items} now={st.ts} {onFile} {onFiles} {onDiff} sessions={st.sessions} onSession={onPick} commitments={st.commitments} onTask={onTask} />{/key}
    {#if onNewer}<button class="older" data-testid="chat-successivi" onclick={() => { atEnd = false; onNewer() }}>{t.loadNewer}</button>{/if}
    <!-- A chat già piena la rotella non c'è: una riga sottile dice da quanto la lettura aspetta il PC. -->
    <!-- Senza messaggi, esito, domanda e lavoro in corso una riga, invece di una pagina che sembra rotta (SessionSheet). -->
    {#if vuota}<p class="emptychat" class:scena={stagioni.accese && stageH + 62 >= ALTO + 40}>{t.chatEmpty}</p>{/if}
    {#if waitS != null}<p class="waitpc">{t.chatWaitingPc(waitS)}</p>{:else if updating && entries.length}<p class="waitpc">{t.chatUpdating}</p>{/if}
    {#if s.question}
      <QuestionCard q={s.question} source={s.name} onAnswer={(n) => onCmd('answer', String(n))} onChat={() => onCmd('answer', CHAT_ARG)} onAllowAll={() => onCmd('allow_all')} />
    {/if}
    {#if limit}
      <!-- Contratto 1.58: quota finita, una riga e i tasti delle strade proposte dal relay. -->
      <div class="qlimit">
        <p>{limit.title}</p>
        {#each limitWays as w, i}
          <button class="qway" class:filled={i === 0} onclick={() => (w.arg ? onCmd('quota_route', w.arg) : (picking = !picking))}>{w.label}</button>
        {/each}
        {#if picking}
          {#each passTargets(st.sessions, s.name) as n}<button class="qway" onclick={() => onCmd('quota_route', passArg(n))}>{n}</button>{/each}
        {/if}
      </div>
    {/if}
    {#if failure?.continue_text}
      <!-- Contratto 1.61: una riga e «Continua», che manda alla sessione il testo del relay. -->
      <div class="qlimit fail"><p>{failure.title}</p><button class="qway filled" onclick={() => onSend(failure.continue_text!)}>{t.turnContinue}</button></div>
    {/if}
    {#if !s.question && s.resolved}
      <!-- Contratto 1.55: risolta al PC, resta qualche minuto invece di sparire. -->
      <p class="resolved">✓ {t.resolvedAtTerminal} · {optionText(s.resolved.text)}</p>
    {/if}
    {/if}
    <!-- Aperta sul punto di un risultato con voci più nuove dopo (contratto 1.127): il tasto c'è anche in fondo alla pagina e
         porta all'ultima voce vera, non al fondo di quello che è caricato. -->
    <!-- app-fumetto-menu-file-25-11 (Franz 25/11 12:30): il tasto dei miei messaggi non galleggia più qui, è l'ultima voce del +. -->
    {#if (!atEnd || onLatest) && !home}
      <div class="toend"><button class:news={newPill(atEnd, unseen)} aria-label={newPill(atEnd, unseen) ? t.chatNewCount(unseen) : t.toLatest} title={t.toLatest} data-testid="chat-in-fondo" onclick={() => { if (!list) return; onLatest?.(); atEnd = true; auto = true; list.scrollTo({ top: endOf(list), behavior: 'smooth' }) }}>
        {#if newPill(atEnd, unseen)}<span class="nn">{t.chatNewCount(unseen)}</span>{/if}
        <svg viewBox="0 0 24 24" width="22" height="22"><path d="M12 5v14M6 13l6 6 6-6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
      </button></div>
    {/if}
  </div>
  {#if barOn}
    <!-- La tendina: il contenitore è Tendina, il contenuto di ogni sezione è quello di prima (pillole e riga dei dati). -->
    <Tendina open={tab !== 'chat'} key={lastTab} label={tabLabel[lastTab]} onClose={closeTab}>
      <div class="sec" hidden={lastTab !== 'perte'} data-testid="tendina-per-te">
        <div class="card pcard" class:empty={!perTeN} data-rows>{@render perTe?.(true, (n) => (perTeN = n))}</div>
        {#if notesN}
          <p class="sh">{t.boxNotes}</p>
          <div class="card" data-rows><BgNote {s} />{#if onHeadsUp}<HeadsUpNote {s} now={st.ts} onPropose={onHeadsUp} />{/if}</div>
        {/if}
        {#if !perTeN && !notesN}<p class="none">{t.perTeNone}</p>{/if}
      </div>
      <div class="sec" hidden={lastTab !== 'risultati'} data-testid="tendina-risultati">
        {#if worksOn}{@render resultsRow?.(true, (f) => { resNew = f }, tab === 'risultati', closeTab)}
        {:else}<div class="card" class:empty={!resAll} data-rows>{@render resultsRow?.(true, (f, a) => { resNew = f; resAll = a }, tab === 'risultati', closeTab)}</div>
        {#if !resAll}<p class="none">{t.resultsNone}</p>{/if}{/if}
      </div>
      {#if lastTab === 'modifiche'}
        <div class="sec" data-testid="tendina-modifiche">
          {#if onChanges}{#key opened}<Changes {s} load={onChanges} bare onClose={closeTab} />{/key}
          {:else if changesNow}<p class="none">{t.changesFiles(changesNow.files)} · <b class="plus">+{changesNow.added}</b> <b class="minus">{MINUS}{changesNow.removed}</b></p>
          {:else}<p class="none">{t.changesNoneHere}</p>{/if}
        </div>
      {/if}
      <!-- app-header-altre-sessioni-02-12 (Franz 02/12 23:28, proposta E): le altre sessioni che ti aspettano, la più vecchia in alto, ognuna
           col suo Rispondi che la apre; senza, il turno finito altrove con Apri; senza niente, una riga. -->
      {#if lastTab === 'altre'}
        <div class="sec" data-testid="tendina-altre">
          {#if elsewhere}<div class="card" data-rows><OtherSessions alert={elsewhere} sessions={st.sessions} now={st.ts} onOpen={(n) => { closeTab(); onPick(n) }} /></div>
          {:else}<p class="none">{t.othersNone}</p>{/if}
        </div>
      {/if}
      {#if lastTab === 'dettagli'}
        <div class="sec" data-testid="tendina-dettagli">
          <SessionDetails {s} {st} tune={header?.tuneView() ?? null} onTune={(el) => header?.openTune(el)} {onUsage}
            onCtx={st.choices && s.state !== 'gone' ? () => header?.openCtx() : null} {onSubagents} />
        </div>
      {/if}
    </Tendina>
  {/if}
  </div>

  <!-- app-richiesta-in-vista-22-12 (Franz 22/12 17:34): la richiesta aperta resta qui, fuori dal trascritto che scorre, finché non si chiude.
       La domanda ha già la sua carta in fondo al trascritto: la fascia c'è solo quando si è scorsi via da lì. -->
  {#if onDone && onOpenWait}<InVista items={pinned(st, s.name).filter(p => p.kind !== 'question' || !atEnd)} onQuestion={toQuestion} now={st.ts} {onDone} onOpen={onOpenWait} onMore={() => (barOn ? choose('perte') : boxToggle(s.name, 'perte'))} />{/if}

  <!-- Sopra il campo, «Azioni» e «Contesto» come pillole (app-riquadri-chiusi-16-11); restano nella master fino al suo foglio (gruppo 4). -->
  {#if !bottomOn}
  <div class="riq low" data-testid="chat-riquadri-sotto">
    {#if boxRow.length && !home}
      <PromptBox pill title={t.next} rows={boxRow.map(x => ({ label: x.text, text: x.text, direct: true, blocking: x.blocking, wid: x.wid }))} open={boxOpen(s.name, 'azioni')}
        onOpen={() => boxToggle(s.name, 'azioni')} draftBlank={!draft.trim()} onPick={(r) => (r.wid ? onOpenWait?.(r.wid) : pick(r.text))} onSend={(r) => onSend(r.text)} />
    {/if}
    {#if nudge != null}<Blocco pill icon="layers" title={t.boxContext} n={`${s.context ?? nudge}%`} amber open={boxOpen(s.name, 'contesto')} testid="chat-contesto" onToggle={() => boxToggle(s.name, 'contesto')}>
      <div class="nudge" role="status">
      <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--b-warn)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2 2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5" /></svg>
      <span class="nt"><b>{t.ctxNudge(s.context ?? nudge)}</b><span class="nsub">{t.ctxNudgeSub}</span></span>
      <button class="go" onclick={onHandoff}>{t.ctxNudgeGo}</button>
      <button class="x" aria-label={t.closeWord} title={t.closeWord} onclick={dismissNudge}><svg viewBox="0 0 24 24" width="18" height="18"><path d="M6 6l12 12M18 6 6 18" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg></button>
      </div>
    </Blocco>{/if}
  </div>
  {:else if azioniOn && !jumping}
    <!-- Gruppo 3: le Azioni in una riga di chip sopra il campo, a campo vuoto o con un'azione già toccata (app-prossimi-concatenabili-01-12);
         il chip del contesto per primo. -->
    <RigaAzioni actions={azioni} ctx={chipCtx} {picked} onPick={pick} {onOpenWait} {onHandoff} />
  {/if}
  {#if recurringOpen && recurringRows.length}
    <PromptBox title={t.recurring} rows={recurringRows} open={true} onOpen={() => { recurringOpen = false; save('cm.recurring_open', false) }} draftBlank={!draft.trim()}
      onPick={(r) => { draft = append(draft, r.direct ? r.text : r.text.trimEnd() + ' ', t.then); recurringOpen = false; save('cm.recurring_open', false); composer?.focus() }}
      onSend={(r) => { recurringOpen = false; save('cm.recurring_open', false); onSend(r.text) }} />
  {/if}
  <ReadingPill onOpen={onPick} {slots} here={s.name} />
  {#if jumping}
    <div class="mjbar" data-testid="chat-miei-barra">
      <span class="mjl"><b>{t.mineJump}</b>{#if jumpPos}<small>{t.mineJumpPos(jumpPos[0], jumpPos[1])}</small>{/if}</span>
      <button aria-label={t.mineJumpPrev} title={t.mineJumpPrev} disabled={jumpAt === stops[0] && !onOlder} onclick={() => jump(-1)}><svg viewBox="0 0 24 24" width="22" height="22"><path d="m6 15 6-6 6 6" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" /></svg></button>
      <button aria-label={t.mineJumpNext} title={t.mineJumpNext} disabled={jumpAt === stops[stops.length - 1]} onclick={() => jump(1)}><svg viewBox="0 0 24 24" width="22" height="22"><path d="m6 9 6 6 6-6" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" /></svg></button>
      <button aria-label={t.mineJumpClose} title={t.mineJumpClose} onclick={jumpClose}><svg viewBox="0 0 24 24" width="20" height="20"><path d="M6 6l12 12M18 6 6 18" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" /></svg></button>
    </div>
  {:else}
  <Composer bind:this={composer} {waiting} vuota={vuota && !home} {st} {s} bind:draft field={sheet ? null : stepsBox.field} toMaster={s.name === MASTER} {onSend}
    onAnswerText={(arg) => onCmd('answer', arg)} onSlash={(c, a) => onCmd('slash', c, a ?? undefined)} onStop={() => onCmd('interrupt')}
    onReopen={() => onCmd('reopen')} {onAttach} onCloseSave={s.name !== MASTER && st.ops?.includes('close') ? () => onCmd('close', 'save') : null}
    onRecurring={recurringRows.length ? () => { recurringOpen = !recurringOpen; save('cm.recurring_open', recurringOpen) } : null}
    onMineJump={stops.length && !home ? () => { jumping = true; jumpAt = null; jump(-1) } : null}
    {onSendAt} {onSendTo} bind:quotes oneLine={sheet} />
  {/if}
  {#if qsel}{@const p = qsel}
    <div class="qpick" role="toolbar" style="left:{p.x}px;top:{p.y}px">
      <button type="button" data-testid="copia-selezione" onmousedown={(e) => e.preventDefault()} onclick={() => copySel(p.text)}><span class="qw" use:swapOnChange={qcopied}>{qcopied ? t.copiedWord : t.copy}</span></button>
      {#if p.url}{@const u = p.url}<button type="button" data-testid="apri-selezione" title={u} onmousedown={(e) => e.preventDefault()} onclick={() => openSel(u)}>{t.linkOpen}</button>{/if}
      <button type="button" data-testid="cita" onmousedown={(e) => e.preventDefault()} onclick={() => quote(p.text, p.at)}>{t.quote}</button>
      <button type="button" data-testid="cita-tutto" onmousedown={(e) => e.preventDefault()} onclick={() => quote(p.all, p.at)}>{t.quoteAll}</button>
    </div>
  {/if}
  {#if changesOpen && onChanges}
    <!-- Contratto 1.72: sopra la sessione; sulla plancia resta nella sua colonna. -->
    <div class="chgwrap"><Changes {s} load={onChanges} onClose={() => (changesOpen = false)} /></div>
  {/if}
</section>


<!-- app-barra-stato-28-11: la barra di stato della sessione o del foglio della master; `more`, il ⋮ quando nessuna testata lo prende. -->
{#snippet tabsRow(more: Snippet | null)}
  {@const tv = header?.tuneView()}
  <StatusBar {counts} active={tab} onPick={choose} onEsc={tab !== 'chat' ? closeTab : undefined} model={tv?.model ?? null} effort={tv?.effort ?? null}
    quota={st.quota[s.account]?.h5 != null ? { h5: st.quota[s.account]!.h5!, stale: st.quota[s.account]?.stale } : null} ctx={s.state !== 'gone' ? s.context ?? null : null}
    label={t.tabsLabel} works={worksOn} sheet={sheet} {more} keyScope={section ?? null} />
{/snippet}

<style>
  .chgwrap { position: absolute; inset: 0; z-index: 16; }
  /* app-posizioni-sistema-27-11 gruppo 2: la chat e, sopra, la tendina delle schede; il campo resta sotto, fuori, sempre in vista. */
  .stage { position: relative; flex: 1; min-height: 0; display: flex; flex-direction: column; }
  /* app-barra-stato-28-11 (Franz, «sotto spunta il testo»): sotto la barra di stato la conversazione sfuma in 12 px, dal fondo della pagina (o
     del foglio della master, --fade-bg) al trasparente: il testo che le scorre sotto svanisce invece di tagliarsi a metà. Sotto le tendine,
     senza prendere i tocchi. */
  .stage.fade::before { content: ''; position: absolute; left: 0; right: 0; top: 0; height: 12px; z-index: 2; pointer-events: none;
    background: linear-gradient(var(--fade-bg, var(--bg)), transparent); }
  .chat:focus { outline: none; }
  .sec { display: flex; flex-direction: column; gap: 8px; }
  .sec[hidden] { display: none; }
  .card { border: 1px solid var(--line); border-radius: 14px; background: var(--s1); overflow: hidden; flex: none; }
  .card.empty { display: none; }
  .pcard > :global(div:first-child > .voce), .card > :global(.row:first-child) { border-top: 0; }
  .sh { margin: 6px 4px 0; font: 500 12.5px/1 var(--mono); letter-spacing: .12em; text-transform: uppercase; color: var(--tx2); }
  .none { padding: 14px 6px; font-size: 14px; color: var(--tx2); }
  .none b { font-weight: 500; }
  .plus { color: var(--b-good); }
  .minus { color: var(--b-alert); }
  .older { display: block; width: 100%; padding: 10px; color: var(--icon); font-size: 14px; font-weight: 500; border-radius: 12px; }
  .emptychat { text-align: center; color: var(--text2); font-size: 14px; padding: 32px 16px; }
  /* Sopra il campo c'è la scena della stagione (app-campo-stagioni-30-12): la riga sta sopra, se la chat è alta abbastanza da averla. */
  .emptychat.scena { padding-bottom: 120px; }
  /* app-stagioni-bozza-31-12: con la scena intera la conversazione sta davanti alla tela, e in fondo sfuma prima degli alberi. */
  :global(.chat[data-scena=intera] > .stage), :global(.chat[data-scena=intera] > .stage ~ :not(.bar, .chgwrap, .qpick, .mjbar, dialog)) { position: relative; z-index: 1; }
  :global(.chat[data-scena=intera]) .lines { padding-bottom: 28px; scroll-padding-bottom: 28px; mask-image: linear-gradient(to top, transparent, #000 24px); }
  :global(.chat[data-scena=intera]) .toend button { bottom: 26px; }
  /* La master aperta, piatta e velata di celeste come la sua linguetta: la chat su un solo tono più scuro, testata e campo sul
     fondo della master, bolle e Prossimi un passo sopra (Celeste velato, Franz 06/10 21:23). */
  .chat.master { background: var(--master-low); }
  .chat.master > :global(header) { background: var(--master-high); border-bottom: 1px solid var(--line); max-height: 200px; transition: max-height .4s var(--spring), opacity .2s; }
  /* Mentre rileggi più su, la riga modello/quota rientra, come le barre che si comprimono del Material 3 Expressive; in fondo
     torna (Franz, 06/10 22:27). */
  .chat.master.reading > :global(header) { max-height: 0; opacity: 0; overflow: hidden; border-bottom-width: 0; }
  @media (prefers-reduced-motion: reduce) { .chat.master > :global(header) { transition: none; } }
  .chat.master :global(header .pill) { background: var(--master-highest); }
  .chat.master .lines { background: none; }
  .chat.master :global(.play), .chat.master :global(.box) { background: var(--master-highest); }
  .chat.master :global(.box) { border: 0; }
  .chat.master :global(.box .row) { border-top-color: var(--line); }
  .chat.master > :global(.bar) { margin-top: 10px; padding-top: 10px; border-radius: var(--angolo) var(--angolo) 0 0; background: var(--master-high); }
  /* app-cielo-master-31-12: con la scena intera il cielo della stagione passa dietro al riquadro del campo, e un tono suo farebbe una riga dove comincia. `:global`
     perché `data-scena` la mette stagioneCampo.ts: senza, Svelte toglie la regola. */
  :global(.chat.master[data-scena=intera] > .bar) { background: none; }
  .chat { display: flex; flex-direction: column; height: 100%; min-width: 0; position: relative; container-type: inline-size; }
  /* Gli hover nella master: un passo sopra il suo fondo celeste, non il grigio delle altre sessioni (Franz, 07/10 14:49). */
  .chat.master > :global(header .ib:hover), .chat.master > :global(header .ctxb:not(:disabled):hover),
  .chat.master :global(.bar :is(.plus, .use, .chip, .sugrow):hover), .chat.master .lines :global(.sm:hover) { background: var(--master-highest); }
  /* La griglia di puntini dietro la casa della master (TechStyle.dotGrid): un'immagine ripetuta, niente ridisegni. */
  .lines.dots { padding: 16px max(10px, calc((100% - var(--chatw, 760px)) / 2)); }
  .dots { background-image: radial-gradient(rgb(255 255 255 / .07) 1px, transparent 1.4px); background-size: 16px 16px; }
  /* «Torna all'ultimo messaggio»: incollato al fondo visibile della lista, alto zero per non cambiarne la misura. */
  .toend { position: sticky; bottom: 0; height: 0; margin-top: -16px; align-self: flex-end; }
  .toend button { position: absolute; right: 0; bottom: 8px; width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; background: var(--high); color: var(--icon); box-shadow: 0 4px 16px rgb(0 0 0 / .4); }
  .toend button:hover { filter: brightness(1.15); }
  /* Voce 1: con messaggi nuovi il tasto si allarga in pillola e la scritta entra con la molla di casa. */
  .toend button.news { width: auto; padding: 0 12px 0 16px; border-radius: 22px; display: flex; gap: 6px; align-items: center; font: 600 14px var(--display); color: var(--tx); animation: nn-in var(--spring-bounce-t) var(--spring-bounce) both; }
  @keyframes nn-in { from { transform: scale(.9); opacity: 0; } }
  /* app-trova-messaggi-20-11: il tasto dei miei messaggi sopra «Torna all'ultimo»; la barra del salto al posto del campo. */
  .mjbar { display: flex; align-items: center; gap: 6px; margin: 8px 12px max(8px, env(safe-area-inset-bottom)); padding: 6px 6px 6px 18px; border-radius: var(--angolo); background: var(--s2); border: 1px solid var(--line); box-shadow: 0 -8px 24px rgb(0 0 0 / .35); }
  .mjl { flex: 1; min-width: 0; display: flex; flex-direction: column; }
  .mjl b { font: 600 15px/1.2 var(--display); color: var(--text); }
  .mjl small { font-size: 13px; color: var(--text2); font-variant-numeric: tabular-nums; }
  .mjbar button { flex: none; width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; background: var(--s3); color: var(--text); touch-action: manipulation; transition: transform 140ms cubic-bezier(.23, 1, .32, 1); }
  .mjbar button:active { transform: scale(.97); }
  .mjbar button:disabled { color: var(--text2); opacity: .4; }
  @media (prefers-reduced-motion: reduce) { .mjbar button:active { transform: none; } }
  .chat.master .toend button { background: var(--master-highest); }
  /* «Cita» e «Cita tutto» sopra la selezione, come il menu di sistema del telefono. */
  .qpick { position: fixed; z-index: 30; transform: translate(-50%, calc(-100% - 8px)); display: flex; gap: 2px; padding: 4px; border-radius: 12px; background: var(--s3); border: 1px solid var(--line); box-shadow: 0 6px 20px rgb(0 0 0 / .35); }
  .qpick button { padding: 8px 12px; border-radius: 8px; font: 600 14px var(--display); color: var(--tx); white-space: nowrap; }
  .qpick button:hover { background: var(--s2); }
  .qpick .qw { display: inline-block; }
  .lines { flex: 1; overflow-y: auto; padding: 20px; display: flex; flex-direction: column; gap: 16px; }
  /* Una chat corta sta in fondo, accanto al campo, come ogni chat (app-ios-chat-scroll-13-11): con un turno solo e il lavoro ridotto
     alle ultime voci restava in cima, con lo spazio vuoto sotto. `margin-top: auto` sulla prima voce, non `justify-content`, che
     toglierebbe lo scorrimento verso l'alto a una chat lunga. Lo scorrimento arrivato in cima o in fondo non passa alla pagina. */
  .lines { overscroll-behavior: contain; }
  /* Le sagome della chat che tarda: dopo 120 ms, in basso come l'ultimo messaggio (app-cambio-sessione-30-12). */
  .stage.waiting > .lines { visibility: hidden; }
  .sagome { position: absolute; inset: 0; padding: 20px; display: flex; flex-direction: column; justify-content: flex-end; gap: 14px; pointer-events: none; animation: sagome-in 240ms cubic-bezier(.23, 1, .32, 1) 120ms backwards; }
  .sagome i { height: 120px; border-radius: 18px; background: var(--s2); animation: respira 1.6s ease-in-out infinite alternate; }
  .sagome i + i { width: 34%; height: 46px; align-self: flex-end; }
  @keyframes sagome-in { from { opacity: 0; } }
  @keyframes respira { to { opacity: .45; } }
  @media (prefers-reduced-motion: reduce) { .sagome i { animation: none; } }
  /* app-messaggio-master-effetto-27-11: in fondo l'ancoraggio dello scorrimento non serve (sopra non cambia niente) e spostava la lista di
     tutta l'altezza della risposta appena inserita, un salto prima della sua corsa (arriva, molla.ts). Rileggendo più su resta acceso. */
  .lines.atend { overflow-anchor: none; }
  .lines:not(.dots) > :global(:first-child) { margin-top: auto; }
  .qlimit { display: flex; flex-direction: column; gap: 6px; margin: 4px 0 8px; padding: 16px; border-radius: 24px; border: 2px solid var(--gone); background: var(--high); max-width: var(--chatw, 760px); }
  .qlimit p { margin: 0 0 4px; }
  .qlimit.fail { border-color: var(--wait); }
  .qway { min-height: 44px; padding: 10px 18px; border-radius: 22px; background: var(--surface); color: var(--text); font-size: 15.5px; font-weight: 500; text-align: left; }
  .qway.filled { background: var(--primary); color: var(--on-primary); }
  .resolved { margin: 4px 4px 8px; font-size: 14px; color: var(--text2); display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
  .waitpc { margin: 0; text-align: center; font-size: 12.5px; color: var(--text2); }
  /* I riquadri della sessione (app-riquadri-chiusi-16-11): pillole in fila, un riquadro aperto a tutta larghezza. */
  .riq { display: flex; flex-wrap: wrap; gap: 6px; padding: 0 12px; flex: none; }
  .riq:has(> :global(*)) { margin-bottom: 8px; }
  .riq > :global(.blk) { flex: 1 0 100%; margin: 0; }
  .inbox { display: flex; flex-direction: column; gap: 4px; padding: 0 0 6px; }
  .inbox > :global(*) { margin: 0 8px; }
  .nudge { display: flex; align-items: center; gap: 12px; padding: 6px 6px 10px 14px; border-top: 1px solid var(--line); }
  .nudge .nt { flex: 1; min-width: 0; display: flex; flex-direction: column; font-size: 14px; line-height: 1.3; color: var(--text2); }
  .nudge .nt b { font-weight: 500; font-size: 14px; color: var(--text); white-space: nowrap; }
  .nudge .nsub { white-space: nowrap; }
  /* Una colonna stretta della plancia: resta il titolo, su una riga. */
  @container (max-width: 380px) { .nudge { flex-wrap: wrap; } .nudge .nsub { display: none; } .nudge .nt { flex: 1 1 calc(100% - 40px); } .nudge .go { margin-left: auto; } }
  .nudge .go { background: color-mix(in srgb, var(--primary) 16%, var(--high)); color: var(--primary); border-radius: 999px; padding: 9px 16px; font-weight: 500; }
  .nudge .x { width: 36px; height: 36px; border-radius: 50%; display: grid; place-items: center; }
  .sheet { margin: auto; border: 0; color: var(--text); background: var(--surface); padding: 20px 20px 24px; width: min(560px, 100vw); max-height: 85vh; border-radius: 28px; }
  .sheet::backdrop { background: rgb(0 0 0 / .55); }
  @media (max-width: 599px) { .sheet { margin: auto 0 0; max-width: 100vw; border-radius: 28px 28px 0 0; } }
  .sheet h3 { font-size: 22px; font-weight: 600; margin-bottom: 4px; }
  .sheet .sub { color: var(--text2); font-size: 14px; }
  .sheet textarea { width: 100%; margin-top: 12px; background: var(--high); color: var(--text); border: 0; border-radius: 16px; padding: 12px 14px; font: inherit; font-size: 15.5px; resize: vertical; }
  .sheet .lab { font-size: 12.5px; color: var(--text2); margin: 14px 0 6px; }
  .pick { display: flex; gap: 8px; flex-wrap: wrap; }
  .pick button { background: var(--high); border-radius: 999px; padding: 7px 14px; font-weight: 500; }
  .pick button.on { background: color-mix(in srgb, var(--primary) 22%, var(--high)); color: var(--primary); }
  .btns { display: flex; justify-content: flex-end; gap: 8px; margin-top: 18px; }
  .btns button { padding: 10px 16px; border-radius: 20px; font-weight: 500; }
  .text2 { color: var(--text2); }
  .filled { background: var(--primary); color: var(--on-primary); }
  .filled:disabled { opacity: .5; }
</style>
