<script lang="ts">
  import { riempi } from './riempimento'
  import { perTeSec, proveSec } from './homeSec'
  import { inStandBy } from './standby'
  import StepBar from './StepBar.svelte'
  import { dtf } from './dtf'
  import { asking as primaAsking, homeStatus as primaHome } from './primaRaccolta'
  import { MENU_ICON, mineOf, sessionMenu, type MenuKind } from './sessionMenu'
  import HoldButton from './HoldButton.svelte'
  import { holdMs } from './tieniPremuto'
  import { later } from './undo.svelte'
  import { close as closeOk } from './vociAssenti'
  import { HOLD_ICON } from './icons'
  import Check from './Check.svelte'
  import OneLine from './OneLine.svelte'
  import { parts as oneLineParts } from './oneLine'
  import { lang, locale } from './lang'
  import Kpi6 from './Kpi6.svelte'
  import Kpi11 from './Kpi11.svelte'
  import Kpi18 from './Kpi18.svelte'
  import Kpi10 from './Kpi10.svelte'
  import Kpi12 from './Kpi12.svelte'
  import Kpi17 from './Kpi17.svelte'
  import Kpi7 from './Kpi7.svelte'
  import BudgetStrip from './BudgetStrip.svelte'
  import { budgetStrip } from './budget'
  import { shareFill, shareLabel } from './fleet'
  import { servePile } from './blocked'
  import type { Voce } from './perTe'
  import SubagentsFold from './SubagentsFold.svelte'
  import Kpi4 from './Kpi4.svelte'
  import PluginsSection from './PluginsSection.svelte'
  import type { FdRuns, KpiData, PluginsPage, Subagents } from './contract'
  import { day as kpiDay, dayFigures, HANDOFF, boardFold, boardMatch, boardShown, boardTap, head as kpiHead, serveHead, resultsOf, hourly, midnight, outcomes as kpiOutcomes, split as kpiSplit, todayShare, turnsOf, waitingSince } from './kpi'
  import { going, sessione } from './insieme'
  import LavoriBrevi from './LavoriBrevi.svelte'
  import { head as worksHead } from './lavoriAree'
  import { daQuando } from './lavoriTesti'
  import { worksOf } from './worksStore.svelte'
  import { before as kBefore, nextStep as kNext, results as kResultsOf, task as kTask } from './sessionK'
  import type { TimelinePage } from './contract'
  import { actionOf, consumersLine, isOpen as sysIsOpen, num as sysNum, summaryLine, type Manual } from './system'
  import PermGlyph from './PermGlyph.svelte'
  import { homeGlyph } from './permissionModes'
  import { getContext, tick, untrack } from 'svelte'
  import { flip } from 'svelte/animate'
  import { fade, fly, slide } from 'svelte/transition'
  import { cubicOut } from 'svelte/easing'
  import { bounceEase, bounceMs, finishScrollAllowed, fold, gather, pass, reducedMotion, rowCascade } from './motion'
  import FavSection from './FavSection.svelte'
  import { favMenuOf, favoritesOf } from './favorites'
  import { favCtx } from './favContext'
  import { rows as commitmentRowsOf } from './commitments'
  import type { Approval, Cmd, CmdResult, Commitment, Session, State, DonePage } from './contract'
  import { cleanupOf, closeDuplicateOk } from './masterService'
  import { details as lavoriDetails, doneToday as lavoriDoneToday, forYou as lavoriForYou, inProgress as lavoriProgress, place as lavoriPlace, shortTitle, type ForYou as LavoriRow } from './lavori'
  import { shown as shownQuota } from './quotaLine'
  import { askedFor, attachedTasks, build, MASTER, staleHours, type Group, type Row } from './summary'
  import { doneOf, okOf, type Done } from './queue'
  import { detailOf } from './sessionDetail'
  import { line as watchLine } from './guardare'
  import { leave } from './leave'
  import { expiry, since } from './durations'
  import { lavoriInfo, pluginsInfo, systemInfo } from './slotInfo'
  import SlotNames from './SlotNames.svelte'
  import SectionArrow from './SectionArrow.svelte'
  import OkInfo from './OkInfo.svelte'
  import SceltaCards from './SceltaCards.svelte'
  import type { WaitCardsHost } from './scelta'
  import HeadsUpNote from './HeadsUpNote.svelte'
  import LongText from './LongText.svelte'
  import ReadButton from './ReadButton.svelte'
  import { groups as deskGroups } from './tablet'
  import { summary as outcomeSummary } from './outcome'
  import { parseSteps, rowOf, stepsState, toSend, type Step } from './nextSteps'
  import { t } from './t'
  import Badge from './Badge.svelte'
  import { choices } from './approvals'
  import ElicitationCard from './ElicitationCard.svelte'
  import type { Elicitation } from './contract'
  import type { Values } from './elicit'
  import WorkBadge from './WorkBadge.svelte'
  import ApproveBody from './ApproveBody.svelte'
  import Options from './Options.svelte'
  import type { RecapAction } from './recapActions'
  import { doIt, mark, todayIso, type Edit } from './recapAgenda'
  import { readable } from './slashText'
  import { forYou, type ForYouRow, type Scheduled } from './masterHome'
  import { count as outsideCount, groups as outsideGroups, place as placeOutside, tonight as tonightOf, type Category } from './outside'
  import type { Event } from './contract'
  import StateGlyph from './StateGlyph.svelte'
  import SiteAvatar from './SiteAvatar.svelte'
  import { favicons, ringOf } from './favicons.svelte'
  import CatIcon from './CatIcon.svelte'
  import { withUrgent } from './urgenti'
  import { BOARD_MAX, DEFAULT_CATS, EDGE, FOLDING, board as boardKeys, catFor, catKeys, catOrder, toTop as toBoard, fromTop as offBoard, decode as decodeCats, dragCats, encode as encodeCats, flat as flatCats, settle, toggle as toggleCat, top as topOf, type Cat, type CatId, type HomeKey } from './homeCats'
  import { DEFAULT_ORDER, dragTarget, normalize as normalizeOrder, orderArg, overSlot, pinnable, pinned, release, slotKey, type HomeSection } from './homeOrder'
  import { monthName, pagellaRows } from './conti'
  import { dataAge, elapsedPct, H5_S, paceText, resetLine, resetText, usageAlarm, W7_S, weekSlot } from './utilizzo'
  import { resetLabel } from './header'
  import { glyphOf, span as spanOf, type GlyphKind } from './rail'
  import { badge as badgeOf, GREY, personal } from './badge'

  // La home del telefono (SummaryList.kt): ogni sessione una card nei gruppi del bisogno; il tocco apre la sessione, ▼ la
  // apre sul posto. La domanda ha le opzioni subito, chi ha finito i consigli come tasti, sotto la barretta del contesto.
  import type { Snippet } from 'svelte'
  import { candidates as finishedOf, closable as closableOf, immediateOk, type Preview } from './closeFinished'
  import type { NightPage } from './night'
  import { total as seguitiTotal } from './seguiti'
  import { decisions as decBits, prove as proveBits, seguiti as seguitiBits, type Bit } from './homeRight'
  import { closedToday, proveInSessions, toccaCounts } from './toccaRules'
  import { openWaits } from './attese.svelte'
  import { homeOpen, openSessionCard } from './homeOpen.svelte'
  import { boardFilter } from './boardFilter.svelte'
  import ToccaClosed from './ToccaClosed.svelte'
  import MonitorsList from './MonitorsList.svelte'
  import { looking as monitorsLooking, sectionOf as monitorsSection } from './monitors'
  import type { MonitorCard, MonitorsSummary } from './contract'
  import { agganciaHost } from './aggancio'
  import { entrataHome, type Entrata } from './entrataHome'
  let { works = null, urgentOpen = false, onUrgentShut = () => {}, perTeRows = 0, perTeOpen = false, onPerTeToggle = () => {}, perTeFirst = null, perTeFocus = null, perTeBySession = {}, perTeWait = {}, perTeReplies = {}, onWait = () => {}, onAgents = null, perTeTasks = new Set<string>(), newBody, suggestionNames = [], suggestionsAt, onHomeOrder = null, st, selected, onPick, onAnswer, onStep, withMaster = false, footer, onApprove = () => {}, todo = {}, sessionTodo = null, onApprovalClose = null, onDone = () => {}, onOk = () => {}, onClose = () => {}, closeSave = false, onSessionCmd = () => {}, night, nightTitle = '', onNight = () => {}, usage, justClosed = null, closing = null, closeRefused = null, onCloseSeen = () => {}, onCloseArm = null, elicitations = [], onElicit = () => {}, agenda = null, onLavori = () => {}, onEdit = () => {}, onStart = () => {}, onDoneForPerson = () => {}, showLavori = true, showUsage = true, usageFocus = 0, onUsageFocused = () => {}, onSpeak = null, donePages = {}, events = [], sent = [], read = new Set<string>(), now = st.ts, onService = () => {}, onReopen = null, onJump = null, lastNight = null, suggestions, onClosePreview = null, onCloseMany = () => {}, onSystem = null, kpiPage = null, kpiData = null, fdRuns = null, onSubagents = null, onBox = () => {}, onQuota = () => {}, part = null, afterSessions, pluginsLoad = null, pluginsRun = null, suggestionsN = 0, suggestionsTotal, usageBlock, onMine = null, onRestart = null, monitors = null, conti = null, monitorsSum = null, onMonitor = () => {}, onNewMonitor = () => {}, entrata = null, band = null }: {
    suggestionNames?: string[]
    /** I corpi delle voci del programma del 01/11, gli stessi delle pagine: si aprono sul posto (Franz 02/11 08:05). */
    newBody?: Snippet<[string]>
    /** Franz 16/12: per sessione, la reply aperta più vecchia; le reply sotto la riga, `onWait` apre la loro scheda; i compiti che «Per te» ha già. */
    perTeWait?: Record<string, number>; perTeReplies?: Record<string, Voce[]>; onWait?: (id: string) => void; onAgents?: ((name: string) => void) | null; perTeTasks?: ReadonlySet<string>
    /**
     * app-riall-2-viste-16-11 (direzione A): con la lista unica Decidi e Verifica diventano «Per te», Dalla master per sessione. Le righe
     * (anche i risultati da guardare), aperta o chiusa e la prima voce le calcola l'app, che le ha per tutte le viste.
     */
    /** app-schede-urgenti-28-12: c'è un'urgente non ancora vista: Bacheca si mostra aperta, senza cambiare l'ordine salvato; chiusa a mano, `onUrgentShut`. */
    urgentOpen?: boolean; onUrgentShut?: () => void
    perTeRows?: number; perTeOpen?: boolean; onPerTeToggle?: () => void; perTeFirst?: string | null
    /** «anche in Dalla master ›» da una sessione: Dalla master si apre; il gruppo lo porta in vista PerTeGruppi. */
    perTeFocus?: { session: string; n: number; at: number } | null
    /** app-riall-3-doppioni-16-11: le righe di «Per te» di ogni sessione, per «Per te N ›» sulla sua scheda. */
    perTeBySession?: Record<string, number>
    /** Il blocco Utilizzo aperto, scelta D (30/10 20:11); le colonne della plancia tengono le schede (`usage`). */
    usageBlock?: Snippet<[Snippet | null]>
    /** La riga della quota nel tabellone apre il quadro (stile «Studio e Diretta», 30/10: era nella testata). */
    onQuota?: () => void
    /** Una colonna della plancia (pwa2, Franz 30/10): «sessions» le sessioni (app-home-sessioni-a-se-08-11), «you» le attese e i
     *  suggerimenti, «work» i lavori (Notte, In corso, Esiti), «out» gli esiti, «tools» Altro; senza, la home intera col tabellone. */
    part?: 'sessions' | 'you' | 'work' | 'out' | 'tools' | 'top' | null
    /** Contratto 1.97: l'ordine scelto trascinando un titolo di sezione; null = il relay non lo sa fare, o una colonna della plancia. */
    onHomeOrder?: ((arg: string | null) => void) | null
    /** Nella colonna «Attività e code» della plancia: i compiti in corso del registro, subito dopo le sessioni Claude. */
    afterSessions?: Snippet
    /** Contratto 1.84 (B4): l'anteprima di cosa si salva chiudendo queste sessioni, poi la chiusura; null = il relay non le ha. */
    onClosePreview?: ((names: string[]) => Promise<Preview | null>) | null; onCloseMany?: (names: string[]) => void
    /** Contratto 1.90: il tasto di un consiglio del Sistema; null = sola lettura (demo, relay senza l'op). */
    onSystem?: ((op: string, arg: string) => void) | null
    /** I KPI 6, 11 e 18 (compito app-kpi-medie-25-10): la cronologia di oggi di tutte le sessioni; null finché non c'è. */
    kpiPage?: TimelinePage | null
    /** Contratto 1.96: le cifre dell'op `kpi` (proposte 10, 12, 13, 17, compito app-kpi-dati-relay-25-10); null finché non arrivano. */
    kpiData?: KpiData | null
    /** app-lavori-per-aree-27-12: il PC ha l'op `works`; nella scheda aperta i lavori per aree al posto di Prima e Risultati. `open` apre la sessione su «Lavori». */
    works?: { run: (c: Cmd) => Promise<CmdResult | null>; open: (name: string, area: string | null) => void } | null
    /** Contratto 1.178 (app-home-affectui-15-12): l'op `fd_runs`, per la tile Token Budget; null senza l'op. */
    fdRuns?: FdRuns | null
    /** app-home-affectui-15-12: l'elenco intero dei sottoagenti di una sessione (op `subagents`), per «Tutti e N» nella flotta. */
    onSubagents?: ((session: string) => Promise<Subagents | null>) | null
    /** I tre box in alto aprono la loro pagina (app-box-cliccabili-29-10). */
    onBox?: (b: import('./HomeBox.svelte').Box) => void
    /** Contratto 1.95: l'elenco dei plugin e i comandi della sezione «Plugin e skill»; null = il relay non ha le op. */
    pluginsLoad?: (() => Promise<PluginsPage | null>) | null
    pluginsRun?: ((op: 'plugin_check' | 'plugin_update' | 'plugin_update_all', arg: string | null) => Promise<{ ok: boolean; text: string } | null>) | null
    /** Contratto 1.84 (scheda A): la scheda dei suggerimenti della master, dopo chi ti aspetta; assente nel cruscotto.
     *  `suggestionsN`: quanti ne mostra, perché «Ti aspettano» compaia anche quando ci sono solo loro. */
    suggestions?: Snippet; suggestionsN?: number; suggestionsTotal?: number; suggestionsAt?: number
    /** app-avvisi-posizione-02-12, proposta B: la fascia «Avvisi e suggerimenti» in cima alla home (AvvisiBand), sopra il tabellone; sulla
     *  plancia in cima alla colonna delle sessioni. */
    band?: Snippet | null
    /** I Monitoraggi (app-monitoraggi-09-11): l'ultima sezione di Dalla master; null o vuota = la sezione non c'è. */
    monitors?: MonitorCard[] | null; monitorsSum?: MonitorsSummary | null; onMonitor?: (id: string) => void; onNewMonitor?: () => void
    /** app-rendiconti-2-02-11 (contratto 1.103): la pagina dei conti; Rendiconti c'è col relay che la sa leggere, Pagella da 10 casi in su. */
    conti?: import('./conti').ContiPage | null
    /** «Fuori dalle sessioni» (OutsideSessions.kt): le righe di servizio vengono da «Per te», con quello che si è letto e mandato. */
    donePages?: Record<string, DonePage>; events?: Event[]; sent?: Scheduled[]; read?: Set<string>; now?: number; onService?: (r: ForYouRow) => void
    /** «Chiuse»: l'elenco con «Riapri» (contratto 1.9), se il relay lo sa fare. */
    onReopen?: ((name: string) => void) | null
    /** Contratto 1.156: il tocco su un turno o su un file di «Risultati» apre la sessione su quella voce della chat. */
    onJump?: ((name: string, entry: string) => void) | null
    /** L'ultima notte in fondo alla scheda Stanotte, dal rapporto. */
    lastNight?: NightPage | null
    /** `selected`: le sessioni aperte, evidenziate; `withMaster`: la master nella lista come le altre (la plancia). */
    st: State; selected: string[]; onPick: (name: string) => void; withMaster?: boolean
    /** In fondo alla lista: sulla plancia i pannelli della quota (footer di SummaryList). */
    footer?: Snippet
    onAnswer: (session: string, n: number) => void; onStep: (session: string, text: string) => void
    /** Contratto 1.37: l'ok a un compito (`approve`) e «Chiudi» per una sessione finita o doppione (/exit). */
    onApprove?: (task: string, note: string, choice?: string) => void; onClose?: (name: string, save: boolean) => void
    /** Contratto 1.155: la conferma ha «Salva e chiudi» (pieno) e «Chiudi senza salvare». */
    closeSave?: boolean
    /** Tocca a te dentro le sessioni (app-sessioni-compatte-06-11): quante decisioni e verifiche ha ogni sessione, e il loro corpo. */
    todo?: Record<string, { d: number; v: number }>; sessionTodo?: import('svelte').Snippet<[string]> | null
    /** «Superata» su una carta di scelta (app-scelte-chiudibili-06-11): null = niente tasto. */
    onApprovalClose?: ((task: string) => void) | null
    /** Contratto 1.80: il tasto «Fatto» di una ferma (op `attention_done`). */
    onDone?: (d: Done) => void | Promise<boolean>
    /** L'ok di una ferma nata dal «!» di «Prossimi:»: manda la voce alla sessione (queue.ts, okOf). */
    onOk?: (session: string, text: string) => void | Promise<boolean>
    /** Il menu contestuale della card (Franz, 14/10 20:58): segui, fai controllare alla master, come il ⋮ della sessione. */
    onSessionCmd?: (name: string, op: 'follow' | 'unfollow' | 'prompt', arg?: string) => void
    /** Il menu unico della sessione (app-menu-sessione-03-11): dove porta una voce di Tocca a te, e Riparti pulito. */
    onMine?: ((name: string, kind: MenuKind) => void) | null; onRestart?: ((name: string) => void) | null
    /** Il riquadro Notte (mockup approvato l'08/10 alle 12:57): `undefined` = nascosto, null = rapporto in arrivo. */
    night?: NightPage | null | undefined; nightTitle?: string; onNight?: () => void
    /** «Utilizzo»: i pannelli della quota in una sezione richiudibile. */
    usage?: Snippet
    /** La sessione appena chiusa dal pannello di chiusura (Franz, 08/10 18:59): la sua card in cima alle sessioni è dove la
     *  pagina atterra tornando alla home (`view-transition-name: page-fly`), poi si richiude da sola. */
    justClosed?: { s: Session; line: string } | null
    /** La sessione chiusa da una card, finché non esce dallo stato o il PC rifiuta (Franz 24/10 13:20: «nessun feedback»). */
    closing?: string | null
    /** Il Chiudi rifiutato dal relay, col motivo in chiaro; `onCloseSeen` lo toglie. */
    closeRefused?: { name: string; why: string; armable?: boolean } | null; onCloseSeen?: () => void
    /** Contratto 1.120: «Chiudi quando finisce» o «Chiudi comunque» (già confermato qui). */
    onCloseArm?: ((name: string, when: 'after' | 'force') => void) | null
    /** Contratto 1.83: le domande aperte dei server MCP, in cima; `onElicit` manda la risposta. */
    elicitations?: Elicitation[]; onElicit?: (e: Elicitation, action: 'accept' | 'decline', values: Values) => void
    /** La sezione «Lavori» (22/10): l'agenda (null = non arrivata), «Tutti i lavori» apre la pagina; Fatto su una riga dell'agenda
     *  (`agenda_set`), Avvia (il «Fallo» dell'agenda alla sua sessione), Fatto su una pausa che aspetta te (la master riprende). */
    agenda?: import('./contract').AgendaPage | null; onLavori?: () => void; onEdit?: (e: Edit) => void
    onStart?: (a: RecapAction) => void; onDoneForPerson?: (c: Commitment) => void
    /** Sulla plancia senza colonne Recap e Utilizzo stanno nel cruscotto (variante B, 09/10): qui non si ripetono. */
    showLavori?: boolean; showUsage?: boolean
    /** «Utilizzo e limiti» dal menu e dalla riga della quota: a ogni nuovo valore la sezione si apre, si vede e si illumina. */
    usageFocus?: number; onUsageFocused?: () => void
    /** ▶ sul dettaglio di «Approfondisci» (09/10 16:31). */
    onSpeak?: ((text: string) => void) | null
    /**
     * app-entrata-home-27-11: la home dell'app, che alla prima apertura della pagina entra a blocchi (`[data-entra]`, entrataHome.ts):
     * 'attesa' prima del primo stato, 'via' col primo stato; null nelle colonne della plancia e nelle anteprime, che restano ferme.
     */
    entrata?: Entrata
  } = $props()
  // app-suggerimenti-push-27-11: «% accettati» dei sette giorni dalla push (contratto 1.164), che cambia appena Franz accetta;
  // senza il campo, dall'op kpi come prima.
  const today = todayIso()
  // L'ordine nuovo vale subito, finché il relay non lo conferma.
  let sentOrder = $state<{ from: string; cats: Cat[]; pin: HomeSection | null; top: HomeKey[] } | null>(null)
  const savedKey = $derived((st.home_order ?? []).join(','))
  // La home per categorie (Franz 02/11 16:44, app-home-categorie-02-11; HomeCats.kt nell'app): l'ordine piatto è quello delle
  // sezioni dentro le categorie; le chiavi senza sezione qui (Da guardare, Rendiconti, Pagella finché non esistono) non si disegnano.
  // Anche le colonne della plancia seguono l'ordine salvato dentro ogni categoria; aperte o chiuse lì non conta.
  // app-avvisi-posizione-02-12 (Franz 03/12: «suggerimenti non dovrebbe più apparire in bacheca»): i suggerimenti stanno solo nella
  // sottosezione «Avvisi e suggerimenti» di Sessioni, né in Bacheca né sul tabellone. L'ordine salvato li tiene: qui non si mostrano.
  const cats = $derived((sentOrder && sentOrder.from === savedKey && !part ? sentOrder.cats : decodeCats(st.home_order)).map(c => ({ ...c, sections: c.sections.filter(k => k !== 'suggestions') })))
  // Lo spazio in cima (app-home-in-cima-02-11): voci di qualsiasi categoria sopra le categorie, poi il bordo (EDGE) nell'ordine
  // piatto. Nella plancia larga stanno nella fascia sopra le colonne (part 'top') e le colonne non le ripetono.
  const up = $derived((sentOrder && sentOrder.from === savedKey && !part ? sentOrder.top : topOf(st.home_order)).filter(k => k !== 'suggestions'))
  // Le sezioni che la home sa disegnare: l'ordine salvato di sempre più Da guardare, che esiste dal contratto 1.106.
  const SHOWN: string[] = [...DEFAULT_ORDER, 'da_guardare', 'notte', 'monitors', 'rendiconti', 'pagella']
  const pagN = $derived(pagellaRows(conti?.pagella).length)
  const order = $derived(flatCats(up, cats).filter(k => k === EDGE || SHOWN.includes(k)) as HomeSection[])
  const edgeAt = (o: string[]) => Math.max(0, o.indexOf(EDGE))
  // Una sezione si disegna nella home intera, nella colonna della sua categoria e nella fascia della cima della plancia.
  const shows = (c: CatId) => !part || part === c || part === 'top'
  // Le sessioni stanno a sé (app-home-sessioni-a-se-08-11): nella home la prima voce del tabellone (app-posizioni-sistema-27-11), nella
  // plancia nella colonna loro.
  const showsSessions = !part || part === 'sessions'
  // Il nome di transizione di ogni sezione e scheda (app-home-riposiziona-animata-04-11): vale solo durante i cambi della vista
  // larga (`html.reflow`, v3.css), così ognuna scivola dal posto e dalla misura di prima al nuovo, riconoscibile.
  const vt = (k: string) => `home-${k.replace(/[^A-Za-z0-9_-]/g, '_')}`
  // Lo slot del tabellone (Franz 01/11 14:25): l'aggancio salvato nella lista, l'allarme della settimana passa davanti. Le colonne della plancia non ce l'hanno.
  // Lo slot di una voce sola non c'è più: le voci stanno sul tabellone, fino a quattro (app-tabellone-quattro-02-11); nello slot
  // entra solo Utilizzo con l'allarme della settimana, come prima.
  const savedPin = null as HomeSection | null
  const week = $derived(!part && usage && showUsage ? weekSlot(st.quota, now) : null)
  // app-utilizzo-una-barra-03-11: la barra fissa delle 5 ore lascia il tabellone; una finestra vicina al limite (5 ore o settimana) ci
  // entra da sola, in ambra, finché dura. Il nome resta quello di quando scattava solo la settimana.
  const alarm = $derived(!part && usage && showUsage ? usageAlarm(st.quota, now) : null)
  const weekAlarm = $derived(!!alarm)
  // Variante B del tabellone (app-tabellone-utilizzo-b-13-11): l'utilizzo è il terzo blocco, non più una riga. Con una finestra
  // vicina al limite il blocco dice quella (le 5 ore o la settimana) col suo colore; il tocco apre i dettagli nel tabellone.
  const resetOf = (account: string, h5: boolean) => {
    const q = st.quota[account]
    const r = q ? resetLine(h5 ? q.reset_h5 : q.reset_w7, now, q.stale, dataAge(st, now)) : null
    return r ? resetText(r) : null
  }
  const usageCell = $derived.by(() => {
    if (!week) return null
    const a = alarm
    const pct = a ? a.pct : week.pct
    return {
      pct, tick: a ? elapsedPct(a.resetAt, a.week ? W7_S : H5_S, now) : elapsedPct(week.resetAt, W7_S, now),
      tone: a ? (pct >= 90 ? 'var(--red)' : 'var(--wait)') : slotTone(week), label: a && !a.week ? t.usageCell5h : t.usageCellWeek, open: !!open.usage,
      // app-quota-azzeramento-17-11: sotto la percentuale l'ora in cui si azzera la finestra che mostra.
      reset: resetOf(a ? a.account : week.account, !!a && !a.week),
    }
  })
  const kh = $derived(kpiHead(st, kpiPage, now))
  // app-home-affectui-15-12 (Franz 15/12 18:11, scelta A): la striscia «Budget» nel tabellone. Time Split c'è con le origini della
  // settimana dell'account del blocco (contratto 1.86) e prende il posto del terzo blocco; Token Budget solo coi run di fable-director
  // (contratto 1.178). Senza origini il tabellone resta com'era.
  const budget = $derived(budgetStrip(week ? st.quota[week.account]?.w7_origins : null, fdRuns))
  // app-home-affectui-15-12 (Agent Fleet): nella flotta l'albero dei sottoagenti di una sessione sola per volta.
  let fleetOpen = $state<string | null>(null)
  const pin = $derived(slotKey(savedPin, weekAlarm))
  // Una voce riordinabile si trascina sul posto (Franz 31/10 14:27, supera la regola delle 01:01): col mouse subito, al tocco dopo
  // la pressione lunga, senza menu né selezione. Niente si chiude: la sezione resta dov'è, attenuata, e una copia del titolo segue
  // il dito. I movimenti si ascoltano sulla finestra, perché spostare una voce nel DOM le toglie il puntatore.
  // Contratto 1.151: il relay dà la lista unica delle richieste.
  const unified = $derived(!!st.attese)
  const DRAG_SEC = $derived<Record<string, { icon: string; name: string }>>({ seguiti: { icon: 'event_list', name: t.homeSecFollow }, prove: proveSec(unified), decisioni: perTeSec(), sessions: { icon: 'play_circle', name: t.homeSessions }, suggestions: { icon: 'auto_awesome', name: t.sugTitle }, lavori: { icon: 'checklist', name: t.lavoriTitle }, esiti: { icon: 'sports_score', name: t.homeOutcomes }, usage: { icon: 'data_usage', name: t.homeUsage }, system: { icon: 'memory', name: t.homeSystem }, plugins: { icon: 'extension', name: t.homePlugins }, closed: { icon: 'inventory_2', name: t.catClosed }, da_guardare: { icon: 'svg:eye', name: t.homeSecWatch }, monitors: { icon: 'svg:chart', name: t.monitorsTitle } })
  let dragOrder = $state<HomeSection[] | null>(null)
  let dragKey = $state<HomeSection | null>(null)
  let dragY = $state(0)
  // Una voce di In cima presa (app-cima-rilascio-reset-03-11): sotto il bordo tutta la zona è un solo bersaglio che la rimette al suo
  // posto; sopra, si riordina solo fra le voci di In cima. `edgeY`: dove comincia il bersaglio, letto a ogni fotogramma.
  let edgeY = $state(Infinity)
  const topDrag = $derived(!!dragKey && (up as string[]).includes(dragKey))
  const offHot = $derived(topDrag && dragY > edgeY)
  let dragGhost = $state<{ shift: number; left: number; width: number } | null>(null)
  let flyGhost = $state<{ key: HomeSection; top: number; left: number; width: number } | null>(null)
  let dragStartY = 0, dragTimer: ReturnType<typeof setTimeout> | undefined, dragJustEnded = false, dragEl: HTMLElement | null = null, dragRaf = 0, dragLastSwap = 0
  let dragArmed: HomeSection | null = null
  const noScroll = (e: TouchEvent) => { if (dragOrder) e.preventDefault() }
  // La voce nello slot sta solo lì, anche mentre la si trascina fuori: torna in elenco al rilascio, così niente cambia altezza.
  const listSkip = $derived(pin)
  // Il tabellone è l'unico punto di rilascio (Franz 02/11 20:45): una sezione che non c'è ancora; con quattro voci lo dice.
  const boardTakes = (k: string) => !!catFor(k) && !(weekAlarm && k === 'usage') && !(up as string[]).includes(k) && up.length < BOARD_MAX
  const slotOpen = $derived(!!dragKey && !!catFor(dragKey) && !(up as string[]).includes(dragKey) && !(weekAlarm && dragKey === 'usage'))
  const slotFull = $derived(!!dragKey && slotOpen && !boardTakes(dragKey))
  let boardEl: HTMLElement | undefined = $state()
  const inSlot = (k: string, y: number) => { const r = boardEl?.getBoundingClientRect(); return !!r && !!catFor(k) && !(up as string[]).includes(k) && y >= r.top && y <= r.bottom }
  const slotHot = $derived(!!dragKey && inSlot(dragKey, dragY))
  function dragBegin(k: HomeSection) {
    const r = dragEl!.getBoundingClientRect()
    dragGhost = { shift: r.top - dragStartY, left: r.left, width: r.width }
    dragOrder = [...order]; dragKey = k
    navigator.vibrate?.(30)
    dragRaf = requestAnimationFrame(dragFrame)
  }
  // Vicino ai bordi la lista scorre da sola; ogni 120 ms si guarda se il puntatore ha incrociato una testata vicina.
  function dragFrame(now: number) {
    // Non dalla voce presa: uscendo dallo slot il suo titolo sparisce dal DOM.
    const home = boardEl?.closest('.home') as HTMLElement | null
    if (!dragOrder || !dragKey || !home) return
    const r = home.getBoundingClientRect(), edge = 72
    if (dragY < r.top + edge) home.scrollTop -= (r.top + edge - dragY) / edge * 14
    else if (dragY > r.bottom - edge) home.scrollTop += (dragY - (r.bottom - edge)) / edge * 14
    const fromUp = (up as string[]).includes(dragKey)
    if (fromUp) edgeY = home.querySelector(`[data-sec-head="${EDGE}"]`)?.getBoundingClientRect().top ?? Infinity
    if (now - dragLastSwap > 120 && !inSlot(dragKey, dragY) && !(fromUp && dragY > edgeY)) {
      const mids: Partial<Record<HomeSection, number>> = {}
      for (const k of dragOrder) {
        if (k === listSkip) continue
        // Da In cima si riordina solo fra le voci di In cima: niente scivola per sbaglio in una categoria.
        if (fromUp && !(up as string[]).includes(k)) continue
        const b = home.querySelector(`[data-sec-head="${k}"]`)?.getBoundingClientRect()
        if (b) mids[k] = b.top + Math.min(b.height, 48) / 2
      }
      const next = dragCats(dragOrder, dragKey, dragY, mids, (up as string[]).includes(dragKey))
      if (next !== dragOrder) { dragOrder = next; dragLastSwap = now }
    }
    dragRaf = requestAnimationFrame(dragFrame)
  }
  // app-posizioni-sistema-27-11 (Franz 27/11 21:27): Sessioni, con la sua Chiuse, sta ferma in cima al tabellone: non si prende.
  const fixedKey = (k: string) => k === 'sessions' || k === 'closed'
  function secDown(k: string, e: PointerEvent) {
    if (!onHomeOrder || part || e.button !== 0) return
    if ((weekAlarm && k === 'usage') || fixedKey(k)) return
    const key = k as HomeSection; dragStartY = dragY = e.clientY; dragEl = e.currentTarget as HTMLElement
    addEventListener('pointermove', secMove); addEventListener('pointerup', secEnd); addEventListener('pointercancel', secCancel)
    if (e.pointerType === 'mouse') { dragArmed = key; return }
    dragTimer = setTimeout(() => dragBegin(key), 450)
    addEventListener('touchmove', noScroll, { passive: false })
  }
  function secMove(e: PointerEvent) {
    if (dragArmed && Math.abs(e.clientY - dragStartY) > 6) { dragBegin(dragArmed); dragArmed = null }
    if (!dragOrder) { if (Math.abs(e.clientY - dragStartY) > 10) clearTimeout(dragTimer); return }
    dragY = e.clientY
    // Il bordo si rilegge anche qui, non solo nel fotogramma: il bersaglio si accende appena il dito lo passa.
    if (dragKey && (up as string[]).includes(dragKey)) edgeY = document.querySelector(`.home [data-sec-head="${EDGE}"]`)?.getBoundingClientRect().top ?? Infinity
  }
  const secEnd = () => secUp()
  const secCancel = () => secUp(true)
  // Il clic che segue il rilascio non deve aprire o chiudere la voce.
  const swallowClick = (e: Event) => { e.stopPropagation(); e.preventDefault() }
  function secUp(cancel = false) {
    clearTimeout(dragTimer); dragArmed = null; cancelAnimationFrame(dragRaf)
    removeEventListener('touchmove', noScroll); removeEventListener('pointermove', secMove); removeEventListener('pointerup', secEnd); removeEventListener('pointercancel', secCancel)
    if (!dragOrder) return
    // Voce 8: la copia del titolo vola al posto finale invece di sparire di colpo.
    if (!cancel && dragGhost && dragKey && !reducedMotion() && !inSlot(dragKey, dragY)) {
      const k = dragKey, g = dragGhost, from = dragY + g.shift
      flyGhost = { key: k, top: from, left: g.left, width: g.width }
      requestAnimationFrame(() => requestAnimationFrame(() => {
        const r = document.querySelector(`[data-sec-head="${k}"]`)?.getBoundingClientRect()
        if (r && flyGhost) flyGhost = { ...flyGhost, top: r.top }
      }))
      setTimeout(() => { flyGhost = null }, bounceMs())
    }
    const held = dragKey, dropped = !!held && inSlot(held, dragY), y = dragY, off = offHot
    const releaseMids: Partial<Record<HomeSection, number>> = {}
    for (const k of order) { if (k === held || k === listSkip) continue; const b = document.querySelector((k as string) === EDGE ? `[data-sec-head="${EDGE}"]` : `.hsec [data-sec-head="${k}"]`)?.getBoundingClientRect(); if (b) releaseMids[k] = b.top + b.height / 2 }
    const o = dragOrder; dragOrder = null; dragKey = null; dragGhost = null; dragJustEnded = true; edgeY = Infinity
    addEventListener('click', swallowClick, { capture: true, once: true })
    setTimeout(() => { dragJustEnded = false; removeEventListener('click', swallowClick, { capture: true }) }, 50)
    if (!cancel) {
      // Sul tabellone la voce sale in fondo alle altre e resta aperta (pieno, torna dov'era); altrove vale l'ordine del puntatore: una
      // voce del tabellone portata sotto il bordo torna nella sua categoria.
      const n = off ? offBoard(cats, up, held as HomeKey) : dropped ? (boardTakes(held!) ? toBoard(cats, up, held as HomeKey) : { top: up, cats }) : settle(cats, o)
      if (dropped && n.top !== up && held === 'system' && sys) sysManual = { level: sys.level, open: true }
      if (dropped && n.top !== up) { open = { ...open, [held!]: true }; try { localStorage.setItem(SEC, JSON.stringify(open)) } catch { /* resta per questa visita */ } }
      if (n.top.join() !== up.join() || n.cats !== cats || pinned(st.home_order)) { sentOrder = { from: savedKey, cats: n.cats, pin: null, top: n.top }; onHomeOrder?.(encodeCats(n.cats, null, n.top)) }
    }
  }
  // Le categorie si trascinano fra loro dalla testata (app-categorie-trascina-02-11, come SummaryList.kt): col mouse subito, al
  // tocco dopo la pressione lunga; la categoria porta con sé le sue sezioni e il suo interruttore.
  let catDrag = $state<string[] | null>(null)
  let catHeld = $state<CatId | null>(null)
  let catArmed: CatId | null = null, catStartY = 0, catTimer: ReturnType<typeof setTimeout> | undefined, catLast = 0
  // Aperta da un'urgente resta aperta anche dopo la risposta: se no si richiuderebbe sotto il dito.
  let urgentHeld = $state(false)
  $effect(() => { if (urgentOpen) urgentHeld = true })
  const shownCats = $derived(withUrgent(catDrag ? catOrder(cats, catDrag) : cats, urgentOpen || urgentHeld))
  function tapCat(id: CatId) {
    const forced = id === 'you' && (urgentOpen || urgentHeld)
    if (forced) { if (urgentOpen) onUrgentShut(); urgentHeld = false }
    if (!forced || cats.some(c => c.id === id && c.open)) setCats(toggleCat(cats, id))
  }
  function catDown(id: CatId, e: PointerEvent) {
    if (!onHomeOrder || part || e.button !== 0) return
    catStartY = e.clientY
    addEventListener('pointermove', catMove); addEventListener('pointerup', catEnd); addEventListener('pointercancel', catCancel)
    if (e.pointerType === 'mouse') { catArmed = id; return }
    catTimer = setTimeout(() => catBegin(id), 450)
    addEventListener('touchmove', catNoScroll, { passive: false })
  }
  const catNoScroll = (e: TouchEvent) => { if (catDrag) e.preventDefault() }
  function catBegin(id: CatId) { catDrag = catKeys(cats); catHeld = id; navigator.vibrate?.(30) }
  function catMove(e: PointerEvent) {
    if (catArmed && Math.abs(e.clientY - catStartY) > 6) { catBegin(catArmed); catArmed = null }
    if (!catDrag || !catHeld) { if (Math.abs(e.clientY - catStartY) > 10) clearTimeout(catTimer); return }
    const now = performance.now()
    if (now - catLast < 120) return
    const mids: Record<string, number> = {}
    for (const k of catDrag) {
      if (k === `cat:${catHeld}`) continue
      const b = document.querySelector(`[data-testid="cat-${k.slice(4)}"] > .cathead`)?.getBoundingClientRect()
      if (b) mids[k] = b.top + b.height / 2
    }
    const next = dragTarget(catDrag as HomeSection[], `cat:${catHeld}` as HomeSection, e.clientY, mids as Partial<Record<HomeSection, number>>) as string[]
    if (next !== catDrag) { catDrag = next; catLast = now }
  }
  const catEnd = () => catUp()
  const catCancel = () => catUp(true)
  function catUp(cancel = false) {
    clearTimeout(catTimer); catArmed = null
    removeEventListener('touchmove', catNoScroll); removeEventListener('pointermove', catMove); removeEventListener('pointerup', catEnd); removeEventListener('pointercancel', catCancel)
    if (!catDrag) return
    const o = catDrag; catDrag = null; catHeld = null
    addEventListener('click', swallowClick, { capture: true, once: true })
    setTimeout(() => removeEventListener('click', swallowClick, { capture: true }), 50)
    if (!cancel) { const moved = catOrder(cats, o); if (moved.map(c => c.id).join() !== cats.map(c => c.id).join()) setCats(moved) }
  }
  // Aperte o chiuse col tocco, come l'interruttore di Riordina: la scelta si salva (app-home-in-cima-02-11).
  // Il tasto Reset (app-cima-rilascio-reset-03-11): In cima vuota e l'ordine iniziale, come «Ripristina» in Riordina; chiede prima.
  function setCats(next: Cat[]) { sentOrder = { from: savedKey, cats: next, pin: null, top: up }; onHomeOrder?.(encodeCats(next, null, up)) }
  const CATS_ICON: Record<CatId, string> = { you: 'pending_actions', work: 'play_circle', out: 'svg:inbox', tools: 'svg:speed' }
  // Il segnale di una categoria chiusa (Franz: «un segnale, non uno spostamento»), come HomeCatsUi.kt: ambra quando c'è qualcosa da
  // sapere; un fallito è rosso nella riga ma non la fa ambra (mockup, riga 1).
  function catSignal(id: CatId): { bits: { text: string; red?: boolean; mute?: boolean }[]; amber: boolean } {
    const none = [{ text: t.catSigNone }]
    // Le voci nella riga chiusa nell'ordine della lista aperta (app-home-nomi-02-11, punto 4).
    const inOrder = <T,>(parts: [HomeKey, T | null][]) => { const s = (cats.find(c => c.id === id)?.sections ?? []) as string[]; return parts.filter((p): p is [HomeKey, T] => p[1] != null).sort((a, b) => s.indexOf(a[0]) - s.indexOf(b[0])).map(p => p[1]) }
    if (id === 'out') {
      // Una voce in cima esce anche dal segnale della sua categoria (Franz 02/11 19:26).
      const o = up.includes('esiti') ? null : out
      const red = o?.red.length ?? 0, n = o?.settled ?? 0
      return { bits: n + red ? [{ text: t.catSigToday(n) }, ...(red ? [{ text: t.catSigFailed(red), red: true }] : [])] : none, amber: false }
    }
    if (id === 'tools') {
      const w = up.includes('usage') ? null : week, sy = up.includes('system') ? null : sys
      const bits = inOrder<{ text: string }>([['usage', w ? { text: `${w.pct}%` } : null], ['system', sy ? { text: t.catSigLoad(sy.load_per_core) } : null]])
      return { bits: bits.length ? bits : none, amber: !!w?.alarm || (!!sy && sy.level !== 'green') }
    }
    if (id === 'you') {
      // Le voci che la accendono (app-richiede-te-righe-02-11): Da decidere, Da provare e, con voci, Suggerimenti (Franz 20:52).
      // Con la lista unica le righe di «Per te» al posto di decisioni e prove (app-riall-2-viste-16-11).
      const tc = tcu, d = unified || up.includes('decisioni') ? 0 : tc.decidi, p = unified || up.includes('prove') ? 0 : tc.prove
      const f = unified && !up.includes('decisioni') ? perTeRows : 0
      // I suggerimenti non stanno più in Bacheca (app-avvisi-posizione-02-12): non contano nella sua riga.
      const s = 0
      // Prima raccolta che aspetta te accende la riga anche lei (app-bug-notte-03-11).
      // Con la lista unica la prima raccolta è una voce senza sessione di «Per te» (contratto 1.151): niente pezzo a parte.
      // app-per-te-solo-scelte-26-12: i risultati da guardare stanno solo in «Risultati»; la riga chiusa dice quanti, in grigio (non chiedono niente).
      const look = unified && !up.includes('prove') ? st.results?.n_unseen ?? 0 : 0
      const pr = !unified && !up.includes('decisioni') && primaAsking(st.prima_raccolta)
      // I Monitoraggi solo quando uno è da guardare, in ambra; altrimenti non contano (app-monitoraggi-09-11).
      const mo = up.includes('monitors') || (!monitors && !monitorsSum) ? 0 : monitorsLooking(monitorsSum, monitors)
      // Le parti per importanza (Franz 03/11 08:07, variante 1): prima quel che ti chiede qualcosa adesso; Suggerimenti in grigio e per
      // ultimo, cade per primo quando non c'è posto (app-riassunti-una-riga-03-11).
      const bits: { text: string; mute?: boolean }[] = [...(f ? [{ text: t.catSigForYou(f) }] : []), ...(d ? [{ text: t.catSigDecide(d) }] : []), ...(p ? [{ text: t.catSigTest(p) }] : []), ...(pr ? [{ text: `${t.primaTitle} ${t.homePrima.ask}` }] : []), ...(mo ? [{ text: t.catSigMonitors(mo) }] : []), ...(look ? [{ text: t.homeVerifyLook(look), mute: true }] : []), ...(s ? [{ text: t.catSigSuggestions(s), mute: true }] : [])]
      return { bits: bits.length ? bits : none, amber: f + d + p + s + mo > 0 || pr }
    }
    // Lavori chiusa (app-home-sessioni-a-se-08-11, tavola A): «N in corso · N esiti» nell'ordine della lista aperta; un rosso fra gli
    // esiti è rosso nella riga.
    const lo = up.includes('esiti') ? null : out
    const done = (lo?.settled ?? 0) + (lo?.red.length ?? 0)
    const bits = inOrder<{ text: string; red?: boolean }>([['lavori', !up.includes('lavori') && lavoriCount ? { text: t.catSigProgress(lavoriCount) } : null], ['esiti', done ? { text: t.catSigOutcomes(done), red: !!lo?.red.length } : null]])
    return { bits: bits.length ? bits : none, amber: false }
  }
  // I tre riquadri aprono la loro categoria (app-home-categorie-02-11): chiusa, si apre e resta aperta, come col tocco sulla
  // testata (app-home-in-cima-02-11); poi la pagina ci scorre.
  function openCat(b: import('./HomeBox.svelte').Box) {
    // app-tabellone-filtri-14-11: le prime due caselle filtrano la lista delle sessioni sul posto; il secondo tocco toglie il filtro.
    // Le sessioni stanno nel tabellone, subito sotto le caselle (app-posizioni-sistema-27-11, Franz 27/11 21:27): la lista filtrata è
    // già in vista e la pagina non ci scorre più, che portava le caselle fuori dallo schermo.
    if (b === 'aspetta' || b === 'lavoro') { boardFilter.on = boardTap(bf, b, khS); return }
    // Esiti sta in Lavori: il suo riquadro apre Lavori e la sottosezione Esiti, poi la pagina ci scorre.
    const id: CatId = cats.some(c => c.id === 'out') ? 'out' : 'work'
    if (!open.esiti) toggleSec('esiti')
    if (cats.some(c => c.id === id && !c.open)) setCats(toggleCat(cats, id))
    requestAnimationFrame(() => document.querySelector(`[data-testid="cat-${id}"]`)?.scrollIntoView({ behavior: reducedMotion() ? 'auto' : 'smooth', block: 'start' }))
  }
  const slotTone = (w: { pct: number; stale: boolean; alarm: boolean }) => (w.stale ? 'var(--tx3)' : w.pct >= 90 ? 'var(--red)' : w.pct >= 75 || w.alarm ? 'var(--wait)' : 'var(--tx2)')
  const lowerFirst = (x: string | null) => (x ? x[0].toLowerCase() + x.slice(1) : x)
  // app-riall-2-viste-16-11: il rimando da una sessione apre Dalla master se è chiusa; un rimando vecchio (una home ricreata) no.
  let perTeSeen = 0
  $effect(() => {
    const f = perTeFocus
    if (!f || f.n === perTeSeen || Date.now() - f.at > 1500) return
    perTeSeen = f.n
    untrack(() => { if (cats.some(c => c.id === 'you' && !c.open)) setCats(toggleCat(cats, 'you')) })
  })
  let usageEl: HTMLElement | undefined = $state()
  let usageFlash = $state(false)
  $effect(() => {
    if (!usageFocus || !usage || !showUsage) return
    // Il salto si consuma: una home ricreata (ritorno da una sessione) non lo rifà (Franz, 09/10 18:27).
    untrack(() => {
      onUsageFocused()
      if (!open.usage) toggleSec('usage')
      tick().then(() => { usageEl?.scrollIntoView({ block: 'start', behavior: 'smooth' }); usageFlash = true; setTimeout(() => (usageFlash = false), 1200) })
    })
  })
  // Sezioni richiudibili (Franz, 08/10 12:30): restano come le hai lasciate, anche alla prossima apertura.
  // Chiave nuova col riordino (app-home-riordino-29-10): Notte e Utilizzo partono chiuse col numero in vista, anche per chi
  // le aveva aperte; sessioni, lavori ed esiti aperti.
  // Di partenza le voci sono chiuse col loro riassunto (app-home-voci-chiuse-10-11, Franz 10/11 21:28: «Di base, le voci della home
  // devono apparire chiuse, sia da app che da PWA»); restano aperte le sessioni, che stanno a sé. Lo stato salvato fino a ieri
  // (home-sections-2) teneva anche le aperture di partenza, non distinguibili da quelle scelte: si riparte una volta da chiuse.
  const SEC = 'home-sections-3'
  // app-avvisi-posizione-02-12 (proposte A e B): i suggerimenti in Bacheca si aprono da soli, coi primi tre.
  const SEC_START = { suggestions: true, sessions: true, lavori: false, esiti: false, usage: false, night: false, monitors: false }
  // Nella PWA larga le voci In cima si aprono una volta nella loro colonna (app-in-cima-largo-03-11).
  // Non in Risorse, dove le voci partono chiuse come in Bacheca (Franz 17/12); e l'effetto non legge `open`: prima ogni chiusura lo
  // rifaceva partire e la voce si riapriva subito.
  $effect(() => {
    if (!part || part === 'top' || part === 'tools') return
    const ks = up.filter(k => catFor(k) === part)
    untrack(() => { for (const k of ks) if (!open[k]) open[k] = true })
  })
  let open = $state<Record<string, boolean>>((() => { try { return { ...SEC_START, ...JSON.parse(localStorage.getItem(SEC) ?? '{}') } } catch { return { ...SEC_START } } })())
  // Le voci di Dalla master: anche nelle colonne del cruscotto il titolo è un tasto che le apre e le chiude sul posto, come
  // «Compiti in corso» (web-tocca-apribile-06-11, Franz 06/11 01:24: «non sono più chiudibili e apribili», il titolo si
  // selezionava come testo). L'elenco sta in homeCats (FOLDING), coi Monitoraggi (app-monitoraggi-testata-10-11).
  const GROUPS = FOLDING
  // app-titolo-sessioni-24-11 (Franz 24/11 09:41: «di base solo la sezione sessioni deve essere aperta»): all'aggiornamento Sessioni
  // si apre una volta, anche se era stata chiusa sul tabellone; le categorie si chiudono una volta da homeCats (rev:8). Dopo si ricorda.
  try { if (!localStorage.getItem('home-sessioni-titolo')) { open = { ...open, sessions: true }; localStorage.setItem(SEC, JSON.stringify(open)); localStorage.setItem('home-sessioni-titolo', '1') } } catch { /* senza memoria vale SEC_START */ }
  // app-avvisi-posizione-02-12: all'aggiornamento i suggerimenti si aprono una volta, anche se erano stati chiusi; dopo si ricorda.
  try { if (!localStorage.getItem('home-suggerimenti-aperti')) { open = { ...open, suggestions: true }; localStorage.setItem(SEC, JSON.stringify(open)); localStorage.setItem('home-suggerimenti-aperti', '1') } } catch { /* senza memoria vale SEC_START */ }
  // app-tabellone-filtro-25-11: il filtro apre Sessioni senza ricordarlo; togliendolo si torna come prima.
  let sessionsByFilter = false
  $effect(() => {
    const on = boardFilter.on
    untrack(() => {
      const n = boardFold(on, { open: !!open.sessions, byFilter: sessionsByFilter })
      if (n.open !== !!open.sessions) open = { ...open, sessions: n.open }
      sessionsByFilter = n.byFilter
    })
  })
  function toggleSec(k: string) { if (k === 'sessions') sessionsByFilter = false; open = { ...open, [k]: !open[k] }; try { localStorage.setItem(SEC, JSON.stringify(open)) } catch { /* senza memoria resta per questa visita */ } }
  // La sezione «Lavori» (mockup approvato il 22/10): al posto di Da approvare, Impegni e Recap, solo le righe con un tasto
  // (gli ok, le prime due cose da fare fuori dalla chat, la prima che può fare Claude) e la riga «Tutti i lavori».
  const zone = Intl.DateTimeFormat().resolvedOptions().timeZone
  const fy = $derived(st.commitments != null || agenda ? lavoriForYou(st, agenda, now, today) : null)
  // Il dato in più di una voce nello slot; Chiuse non c'è: il relay non dice quando si è chiusa (SlotInfo.kt).
  const slotExtra = $derived.by((): Record<string, { bar?: [number, string][]; number?: string; note?: string | null; names?: string[]; line?: string | null } | null> => {
    const s = sys ? systemInfo(sys, st.hosts_status, st.sessions) : null
    const l = pin === 'lavori' || (up as string[]).includes('lavori') ? lavoriInfo(lavoriProgress(st, agenda, now, zone, today)) : null
    const p = st.plugins ? pluginsInfo(st.plugins) : null
    return {
      system: s && { bar: [[s.barPct, barTone(s.level)]], number: `${s.pct}%`, note: [t.slotRam(s.ramPct), ...s.hosts.map(h => (h.ramPct == null ? t.slotHostOff(h.name) : t.slotHostRam(h.name, h.ramPct))), t.slotSessions(s.sessions)].join(' · ') },
      lavori: l && { bar: l.total ? [[l.youPct, 'var(--wait)'], [100 - l.youPct, 'var(--tx3)']] : [], number: t.slotLavoriOf(l.you, l.total), note: l.last == null ? t.slotLavoriNone : l.lastSince ? t.slotLavoriLastSince(l.last, since(l.lastSince, now)) : t.slotLavoriLast(l.last) },
      suggestions: { names: suggestionNames ?? [] },
      // Il sottotitolo di Sessioni In cima: i nomi, prima chi aspetta Franz, poi «+N» come Suggerimenti (app-in-cima-uguali-03-11).
      sessions: { names: [...new Set([...waitRows.map(r => r.session.name), ...restFlat.map(([r]) => r.session.name)].filter(n => n !== MASTER))] },
      plugins: p && { note: p.names.length ? t.slotPluginsNames(p.names.join(', ')) : p.checkedAt ? t.slotPluginsChecked(hhmm(p.checkedAt)) : null },
    }
  })
  const lavoriLine = $derived.by(() => {
    const ip = lavoriProgress(st, agenda, now, zone, today)
    const doneToday = lavoriDoneToday(donePages, events, zone, today)
    // Gli attivi sono il numero accanto al nome; a destra solo le parti non zero (app-richiede-te-righe-02-11).
    return t.lavoriHomeLine(st.night.queued, doneToday)
  })
  const lavoriCount = $derived(lavoriProgress(st, agenda, now, zone, today).total)
  function fySub(r: LavoriRow): string | null {
    if (r.kind === 'ok') return r.who && r.at ? t.lavoriAsks(r.who, hhmm(r.at)) : r.who ? t.lavoriAsksWho(r.who) : t.lavoriWaitsOk
    if (r.commitment) return r.who ? t.lavoriUnblocks(r.who) : null
    return r.who?.trim() || null
  }
  function fyOutside(r: LavoriRow) { if (r.agenda) onEdit({ item: 'done', row: r.agenda }); else if (r.commitment) onDoneForPerson(r.commitment) }
  const hhmm = (s: number) => dtf(locale, { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).format(new Date(s * 1000))
  // Come la home dell'app: chi ha finito resta finché non lo apri o non gli scrivi (Summary.kt con sent e read).
  const model = $derived(build(st, sent, now, read))
  const outside = $derived(outsideGroups(forYou(st, events, sent, now, { read, limit: Infinity }).rows.filter(r => r.kind !== 'question' && r.kind !== 'finished'), model.closed))
  // Franz 24/10 00:46: un suggerimento che riguarda una sessione aperta (il contesto alto) sta nella sua scheda; in Altro restano gli altri.
  const placedOut = $derived(placeOutside(outside, new Set(model.rows.map(r => r.session.name))))
  // Da riprendere, Stanotte, Da sistemare e Programmati sono lavori: stanno in «Lavori»; le chiuse hanno la loro riga.
  const workGroups = $derived(placedOut.groups.filter(g => g.category !== 'closed'))
  // La Notte è una voce sua (secNotte), non un gruppo di Lavori (app-home-tre-categorie-06-11).
  const nightGroup = $derived(workGroups.find(g => g.category === 'night') ?? null)
  // Il tasto della scelta della scheda chiusa (app-sessioni-compatte-06-11): dice cosa c'è da fare; il tocco apre la scheda, dove si
  // legge tutto e si sceglie. Niente si approva o si risponde dalla riga.
  function verbOf(r: Row, group: Group, c: ReturnType<typeof cleanupOf>): string | null {
    const s = r.session
    // Con la lista unica (app-riall-3-doppioni-16-11, direzione A) la scheda non risponde: «Per te N ›» porta alla sessione. Resta Chiudi.
    if (unified) return c?.canClose && !(perTeBySession[s.name] ?? 0) ? t.cleanupCloseShort : null
    if (group === 'waiting' && s.question) return s.question.options?.length ? t.cmpChoose : t.cmpReply
    if (r.approvals.length) return t.approve
    if (group === 'waiting' && okOf(s)) return t.attentionOk
    if (group === 'waiting' && doneOf(s)) return t.attentionDone
    if (c?.canClose) return t.cleanupCloseShort
    return null
  }
  // Franz 24/10 00:44: ogni voce di Lavori è una scheda della famiglia; il chevron apre i dettagli (lavoriDetails).
  let openWork = $state<string | null>(null)
  const workKey = (r: LavoriRow, i: number) => r.approval?.task ?? r.commitment?.task ?? (r.agenda?.key || null) ?? `${r.kind}-${i}`
  // Franz 24/10 09:22: per un ok «chi chiede» sta nella riga in fondo; in testa la meta resta corta.
  const fyMeta = (r: LavoriRow): string => r.agenda?.scope?.trim() || r.commitment?.session || ''
  const tonightCard = $derived(tonightOf(st.night, now))
  let closedDlg: HTMLDialogElement | undefined = $state()
  const catLabel = (c: Category) => ({ fix: t.catFix, scheduled: t.catScheduled, resume: t.catResume, night: t.catNight, closed: t.catClosed })[c]
  const CAT_ICON: Record<Category, string> = {
    fix: 'M12 4l9 16H3zM12 10v4M12 17v.5', scheduled: 'M12 7v5l3 2M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z', resume: 'M4 12a8 8 0 1 0 2.3-5.6M4 4v4h4',
    night: 'M20 15A8 8 0 0 1 9 4a8 8 0 1 0 11 11z', closed: 'M4 5h16v4H4zM5 9h14v10H5zM10 13h4',
  }
  function serviceText(r: ForYouRow): { title: string; detail: string | null; action: string } {
    const first = (x?: string | null) => x?.split('\n').find(l => l.trim()) ?? null
    switch (r.kind) {
      case 'context': return { title: t.fyContext(r.title, r.number ?? 0), detail: t.fyContextDetail, action: t.fyHandoff }
      case 'night_report': return { title: r.title, detail: first(r.detail), action: t.listen }
      case 'night': return { title: (r.number ?? 0) > 0 ? t.fyNightQueued(r.number!) : t.fyNightEmptyShort, detail: t.fyNightDetail, action: t.fyAdd }
      // Il nome del progetto basta: «prossimo passo» lo dice già l'etichetta della categoria.
      case 'next_step': return { title: r.title, detail: r.detail ?? null, action: t.fyStart }
      case 'scheduled': return { title: t.fyScheduled(r.number ?? 1), detail: r.at ? t.fyScheduledDetail(hhmm(r.at)) : null, action: t.fySee }
      default: return { title: r.title, detail: r.detail ?? null, action: t.fySee }
    }
  }
  let expanded = $state<string | null>(null)
  // app-scheda-sessione-semplice-19-11: la sessione di cui la scheda K mostra tutti i turni di oggi.
  // Le icone di «Risultati»: immagine, file, link, release (un cartellino).
  const K_RES_ICON: Record<string, string> = {
    image: 'M4 5h16v14H4zM4 15l4.5-4.5 4 4 2.5-2.5L20 17M15.5 9.5h.01',
    file: 'M14 3H6v18h12V7zM14 3v4h4M9 13h6M9 17h6',
    link: 'M10 13a5 5 0 0 0 7 0l3-3a5 5 0 0 0-7-7l-1 1M14 11a5 5 0 0 0-7 0l-3 3a5 5 0 0 0 7 7l1-1',
    release: 'M20.6 13.4 13.4 20.6a2 2 0 0 1-2.8 0L3 13V3h10l7.6 7.6a2 2 0 0 1 0 2.8zM7.5 7.5h.01',
  }
  let kAll = $state<string | null>(null), kResAll = $state<string | null>(null)
  const groups = $derived(withMaster ? deskGroups(model) : (['waiting', 'finished', 'working', 'still'] as Group[]).map(g => [g, model.rows.filter(r => r.group === g)] as [Group, Row[]]).filter(([, rows]) => rows.length > 0))
  // Il riordino (Franz 29/10 20:48, app-home-riordino-29-10): chi aspetta te in cima, in «Ti aspettano»; le altre in «Sessioni».
  // Franz 02/11 15:38 (app-feedback-azioni-02-11): Fatto e Ok rispondono al tocco (leave.ts): conferma sul tasto, la card esce
  // senza aspettare lo stato nuovo, le altre salgono; se il PC dice no, torna. La chiave porta il since: una ferma nuova riappare.
  let wPicked = $state<Record<string, string>>({}), wGone = $state<Record<string, true>>({})
  const wKey = (s: Session) => `${s.name}@${s.needs_you?.at ?? s.turn_blocking?.at ?? 0}`
  const wHooks = {
    pick: (ids: string[], v: string | null) => { const n = { ...wPicked }; for (const i of ids) { if (v) n[i] = v; else delete n[i] } wPicked = n },
    hide: (ids: string[], v: boolean) => { const n = { ...wGone }; for (const i of ids) { if (v) n[i] = true; else delete n[i] } wGone = n },
  }
  const wAct = (s: Session, choice: string, send: () => void | Promise<boolean>) => void leave([wKey(s)], choice, () => Promise.resolve(send()).then(x => x !== false), wHooks)
  const waitRows = $derived((groups.find(([g]) => g === 'waiting')?.[1] ?? []).filter(r => !wGone[wKey(r.session)]))
  const restGroups = $derived(groups.filter(([g]) => g !== 'waiting'))
  // Una sola chiave per voce: quando una riga cambia gruppo scivola al posto nuovo invece di sparire e ricomparire.
  const restFlat = $derived(restGroups.flatMap(([g, rows]) => rows.map(r => [r, g] as const)))
  // Franz 16/12 pomeriggio (via master): una sessione sta solo in Sessioni. Chi aspetta Franz (ferma su di lui, al lavoro con una domanda
  // MCP o con una reply aperta) va in cima alla lista, la più urgente prima, col segno NEEDS YOU nella riga della quota; sotto la riga le
  // sue domande MCP, rispondibili sul posto, e le sue reply, che aprono la scheda «Ti aspetta». Le domande di una sessione che non c'è
  // più stanno in cima alla lista. In «Per te» della Bacheca restano solo le voci che non sono una sessione.
  const serve = $derived(servePile({
    waiting: [
      ...waitRows.map(r => ({ name: r.session.name, since: waitingSince(r.session) ?? r.at ?? now, expires: r.session.needs_you?.expires_at ?? null, r: [r, 'waiting' as Group] as const })),
      ...(unified ? restFlat.filter(([r]) => perTeWait[r.session.name] != null).map(([r, g]) => ({ name: r.session.name, since: perTeWait[r.session.name], expires: null, r: [r, g] as const })) : []),
    ],
    rest: restFlat.map(([r, g]) => ({ name: r.session.name, r: [r, g] as const })),
    elicitations,
    oks: [],
  }))
  const serveSess = $derived(serve.items.flatMap(x => (x.kind === 'session' ? [x] : [])))
  const serveNames = $derived(new Set(serveSess.map(x => x.name)))
  const orphanAsks = $derived(serve.items.flatMap(x => (x.kind === 'elicitation' ? [x.e] : [])))
  // Il tabellone conta come la lista: «ferme» sono le sessioni in cima col segno NEEDS YOU, «al lavoro» le altre (kpi.serveHead).
  const khS = $derived(serveHead(kh, serveSess.map(x => ({ since: x.since, session: x.r[0].session })), now))
  // app-posizioni-sistema-27-11 (Franz 27/11 21:27): Sessioni sta nel tabellone come una voce messa a mano, la prima sotto i tre
  // numeri, quando ha qualcosa da mostrare; senza sessioni la sua riga è Chiuse, che resta raggiungibile. Non si salva in `top:` e
  // non conta fra le quattro voci di Franz.
  const sessionsAny = $derived(!!(restFlat.length || justClosed || serve.items.length))
  const sessionsInBoard = $derived(!part && (sessionsAny || model.closed.length > 0))
  // Il filtro del tabellone (app-tabellone-filtri-14-11): le righe a schermo sono quelle che la casella accesa conta; i conti e le
  // altre regole guardano ancora tutta la lista. Un filtro rimasto senza sessioni cade da solo.
  const bf = $derived(boardShown(boardFilter.on, khS))
  const waitShown = $derived(bf ? waitRows.filter(r => boardMatch(r.session, bf)) : waitRows)
  // Col filtro «ferme» la lista tiene chi è in cima, con «al lavoro» solo le altre: le stesse che le caselle contano.
  const serveShown = $derived(bf === 'lavoro' ? [] : bf ? serveSess.filter(x => x.name !== 'master' && x.r[0].session.state !== 'gone') : serveSess)
  const restShown = $derived((bf === 'aspetta' ? [] : bf ? restFlat.filter(([r]) => boardMatch(r.session, bf)) : restFlat).filter(([r]) => !serveNames.has(r.session.name)))
  // Voci 1 e 2: chi ha un compito approvato al lavoro ha la linea sul bordo; quando finisce la linea diventa verde e si spegne
  // (`gather`), una volta. Niente più contorno verde (app-fine-compito-verde-05-11, scelta B, come SummaryList.kt).
  const workingNow = $derived(new Set(st.commitments != null ? commitmentRowsOf(st, now).filter(r => !r.yourTurn).map(r => r.c.session) : []))
  // Voce 11: dopo l'ok il tasto scelto diventa la conferma. Se la card resta (il PC non risponde) i tasti tornano.
  let sentOk = $state<Record<string, string>>({})
  function markSent(task: string, label: string) { sentOk = { ...sentOk, [task]: label }; setTimeout(() => { const { [task]: _, ...rest } = sentOk; sentOk = rest }, 8000) }
  // Voce 10: la spunta solo alla transizione, da qualcuno che aspetta a nessuno.
  let allDone = $state(false)
  let lastWait = -1
  $effect(() => {
    const n = waitRows.length, was = lastWait
    lastWait = n
    if (was > 0 && n === 0 && !reducedMotion()) { allDone = true; setTimeout(() => { allDone = false }, 2500) }
  })
  let prevWorking = new Set<string>()
  const seenOnScreen = new Map<string, boolean>()
  let fingerDown = false, lastTouch = 0, lastAuto = 0
  // Dalla sezione Verifica: la scheda della sessione si apre con le sue prove e viene in vista.
  // La richiesta arriva da qualunque parte della home: apre la scheda qui se la riga è qui, e la porta in vista.
  const openTodo = (name: string) => openSessionCard(name)
  $effect(() => {
    if (!homeOpen.at) return
    const name = untrack(() => homeOpen.name)
    if (!name) return
    untrack(() => { expanded = name })
    void tick().then(() => rowEl(name)?.scrollIntoView({ block: 'center', behavior: reducedMotion() ? 'auto' : 'smooth' }))
  })
  const rowEl = (name: string) => document.querySelector<HTMLElement>(`.cw[data-row="${CSS.escape(name)}"]`)
  const onScreen = (name: string) => { const b = rowEl(name)?.getBoundingClientRect(); return !!b && b.bottom > 0 && b.top < innerHeight }
  $effect(() => {
    const on = (e: Event) => { fingerDown = e.type === 'pointerdown' ? true : e.type === 'pointerup' || e.type === 'pointercancel' ? false : fingerDown; lastTouch = Date.now() }
    const types = ['pointerdown', 'pointerup', 'pointercancel', 'wheel', 'scroll', 'touchmove']
    types.forEach(x => addEventListener(x, on, { capture: true, passive: true }))
    return () => types.forEach(x => removeEventListener(x, on, { capture: true }))
  })
  $effect(() => {
    const cur = workingNow
    const ended = [...prevWorking].filter(n => !cur.has(n))
    const same = ended.length === 0 && [...cur].every(n => prevWorking.has(n))
    if (same) return
    cur.forEach(n => seenOnScreen.set(n, onScreen(n)))
    prevWorking = new Set(cur)
    const done = ended.filter(n => restFlat.some(([r, g]) => r.session.name === n && g !== 'working'))
    if (!done.length) return
    setTimeout(() => {
      const el = rowEl(done[0]); if (!el) return
      const b = el.getBoundingClientRect()
      const dist = b.top < 0 ? b.top : b.bottom > innerHeight ? b.bottom - innerHeight : 0
      const ms = Date.now(), a = document.activeElement
      if (reducedMotion() || !dist) return
      if (finishScrollAllowed({ fingerDown, listMoving: false, sinceTouchMs: ms - lastTouch, wasOnScreen: seenOnScreen.get(done[0]) === true, writing: a instanceof HTMLInputElement || a instanceof HTMLTextAreaElement, sheetOpen: !!document.querySelector('[role="dialog"]'), distancePx: dist, viewportPx: innerHeight, sinceLastMs: ms - lastAuto })) {
        lastAuto = ms
        el.scrollIntoView({ block: 'nearest', behavior: 'smooth' })
      }
    }, 650)
  })
  // Al massimo un bottone pieno: «Fatto» della prima che ti aspetta, se la richiesta non si chiude da sola (correzione 2 del
  // 30/10); senza nessuna, il primo ok di un compito. Le risposte consigliate hanno il bordo chiaro, mai il pieno.
  // Il tasto pieno va alla stessa sessione del NEEDS YOU pieno: la prima in cima a Sessioni (minore M3 del 15/12).
  const primary = $derived(serveSess[0]?.name ?? null)
  // Gli esiti di oggi dalla cronologia (null finché non arriva) e le sessioni vive, che una riga può aprire.
  const out = $derived(kpiPage ? kpiOutcomes(kpiPage, now) : null)
  // Il riassunto a sezione chiusa (Franz 31/10 01:15): quanti esiti, quanti falliti, l'ora dell'ultimo.
  const esitiCount = $derived(part ? (out?.red.length ? String(out.red.length) : null) : out && out.red.length + out.settled > 0 ? String(out.red.length + out.settled) : null)
  const esitiLine = $derived.by(() => {
    if (!out) return null
    const all = [...out.red, ...out.settledRows]
    if (!all.length) return null
    // Il numero accanto al nome come nelle altre voci (Franz 02/11 09:41); qui a destra l'ultimo.
    const base = t.homeLastAt(hhmm(Math.max(...all.map(d => d.at))))
    return out.red.length ? `${t.homeEsitiRed(out.red.length)} · ${base}` : base
  })
  const liveNames = $derived(new Set(st.sessions.filter(s => s.state !== 'gone').map(s => s.name)))
  // Lo stile «Studio e Diretta» (30/10): a sinistra di ogni riga il glifo e, sotto, da quanto aspetta o lavora (o l'ora
  // dell'esito, o dell'ultima attività); sulla riga di una sessione l'ora del suo ultimo rosso di oggi.
  const lastRed = $derived(new Map((out?.red ?? []).slice().sort((a, b) => a.at - b.at).map(d => [d.session, d.at])))
  function railOf(r: Row): { kind: GlyphKind; text: string | null } {
    const s = r.session
    const kind = glyphOf(s, r.group)
    const w = waitingSince(s)
    const text = kind === 'waiting' && w != null ? t.railSpan(spanOf(w, now))
      : kind === 'busy' && s.turn_started != null ? t.railSpan(spanOf(s.turn_started, now))
      : kind === 'done' && s.outcome?.at ? hhmm(s.outcome.at)
      : kind === 'still' ? hhmm(s.since) : null
    return { kind, text }
  }
  // Il colore che Franz dà alla sessione resta, piccolo, accanto al nome: il glifo dice lo stato, il segno dice chi è.
  const idColor = (s: Session) => { const f = badgeOf(s.account, s.color, s.state, s.icon, s.account_kind).fill; return f === GREY ? null : f }
  const square = (s: Session) => !personal(s.account, s.account_kind)
  const sessionsLine = $derived.by(() => {
    const n = (g: Group) => restGroups.find(([x]) => x === g)?.[1].length ?? 0
    return t.homeSessionsLine(n('working'), n('finished'), n('still'))
  })
  // Chiusa, «Utilizzo» dice la settimana di ogni account; la quota 5h sta già nella barra in cima.
  const usageLine = $derived.by(() => {
    const weeks = shownQuota(Object.entries(st.quota)).filter(([, q]) => q.w7 != null)
    if (weeks.length === 1) return `${t.weekShort} ${weeks[0][1].w7}%`
    // Con più account il nome si accorcia: il riepilogo sta su una riga.
    return weeks.map(([a, q]) => `${a.length > 5 ? `${a.slice(0, 4)}.` : a} ${q.w7}%`).join(' · ') || null
  })
  // Chiusa, «Notte» dice com'è andata l'ultima notte.
  const nightLine = $derived(night ? [night.counts.done && t.nightDone(night.counts.done), night.counts.running && t.nightRunningN(night.counts.running), night.counts.partial && t.nightPartial(night.counts.partial), night.counts.stopped && t.nightStopped(night.counts.stopped), night.counts.asking && t.nightAsking(night.counts.asking)].filter(Boolean).join(' · ') || null : null)
  // Con un ok da dare le opzioni delle domande restano tonali, così sulla schermata c'è un solo bottone pieno.
  // Franz 23/10 19:34: gli ok che una sessione aperta chiede stanno nella sua card, non in schede a parte.
  const attached = $derived(attachedTasks(model.rows))
  // Strada B (Franz 23/10 23:08, mockup del 23/10): un lavoro di una sessione aperta sta nella sua scheda, come gli ok;
  // in Lavori restano quelli senza sessione, in una lista compatta (titolo breve, riferimento in mono, tasto piccolo).
  const placed = $derived(fy ? lavoriPlace(fy, new Set(model.rows.map(r => r.session.name)), attached) : null)
  const looseOk = $derived(placed?.loose.ok ?? [])
  // Gli ok ai compiti senza sessione in cima a Lavori (Franz 02/11 23:57), salvo quelli che «Per te» elenca già.
  const looseShown = $derived(looseOk.filter(w => !perTeTasks.has(w.approval?.task ?? w.commitment?.task ?? '')))
  // Franz 24/10 19:46 (B1): in alto solo gli ok che fermano un lavoro; le cose fuori dalla chat e da avviare in «Più tardi».
  let laterOpen = $state(false)
  const laterRows = $derived(placed ? [...placed.loose.outside, ...placed.loose.claude] : [])
  const fyShort = (r: LavoriRow) => shortTitle(r.title, r.agenda?.short ?? r.commitment?.short)
  function fyAct(r: LavoriRow) { if (r.kind === 'outside') fyOutside(r); else if (r.kind === 'claude' && r.agenda) onStart(doIt(r.agenda)) }
  // Franz 02/11 15:38 (app-feedback-azioni-02-11): Fatto e Avvia si accendono al tocco e restano accesi finché la riga cambia;
  // il Fatto di una voce d'agenda apre il suo editor, che è già il segno, e non si accende.
  let fyPicked = $state<Record<string, true>>({})
  function fyTap(r: LavoriRow, k: string) { if (fyPicked[k]) return; if (!(r.kind === 'outside' && r.agenda)) fyPicked = { ...fyPicked, [k]: true }; fyAct(r) }
  const canExit = $derived(!!st.slash?.includes('exit'))
  let pending = $state<Approval | null>(null)
  let pendingChoice = $state<string | null>(null)
  let note = $state('')
  let approveDlg: HTMLDialogElement | undefined = $state()
  // Contratto 1.84 (B4, Franz 24/10 19:46): «Chiudi le finite» chiede prima al PC cosa salva di ognuna e cosa ne impedisce
  // la chiusura; la conferma lo elenca, avvisa dei file non committati e chiude solo quelle che si possono chiudere.
  const finished = $derived(onClosePreview ? finishedOf(model.rows, now) : [])
  let closeDlg: HTMLDialogElement | undefined = $state()
  let preview = $state<Preview | null>(null)
  let previewing = $state(false)
  async function askCloseFinished() {
    if (!onClosePreview) return
    previewing = true; preview = null; closeDlg?.showModal()
    preview = await onClosePreview(finished.map(s => s.name))
    previewing = false
  }
  let confirming = $state<string | null>(null)
  /** La conferma di «Chiudi comunque» nella card (contratto 1.120). */
  let forceAsk = $state<string | null>(null)
  // app-chiudi-subito-02-12 (contratto 1.170): nella scheda del rifiuto di una sessione al lavoro anche «Chiudi subito», se il relay lo
  // prende (close_preview → modes con immediate), dopo la conferma «Chiudere <nome> subito?» nello stile pericoloso.
  const closeNow = getContext<((name: string) => void) | undefined>('close-now')
  // app-doppioni-08-12 (contratto 1.174, Franz 08/12 16:43): «Chiudi il doppione» sulla scheda di un doppione senza finestra, in
  // qualunque stato e anche per la master; prende il posto del «Chiudi» della pulizia. La conferma sta nella scheda, come il Chiudi.
  const closeDup = getContext<((name: string) => void) | undefined>('close-duplicate')
  const dupOn = (s: Session) => !!closeDup && closeDuplicateOk(s, st.ops)
  let dupAsk = $state<string | null>(null)
  const closePreviewCtx = getContext<((names: string[]) => Promise<Preview | null>) | undefined>('close-preview')
  let nowOk = $state<string | null>(null)
  let nowAsk = $state<string | null>(null)
  // closeRefused si ricrea a ogni aggiornamento: l'effetto segue solo il nome della rifiutata, così la conferma aperta resta.
  const refusedName = $derived(closeRefused?.armable ? closeRefused.name : null)
  $effect(() => {
    const n = refusedName
    untrack(() => { nowOk = null; nowAsk = null })
    if (n && closeNow) void closePreviewCtx?.([n]).then(p => { if (refusedName === n && immediateOk(p)) nowOk = n })
  })
  // Contratto 1.90, la sezione «Sistema» (Franz 28/10 13:19): compatta in verde, aperta da sola in giallo e in rosso;
  // il tocco sull'intestazione vale finché il livello non cambia. Ogni tasto chiede conferma nella card, come «Chiudi».
  const sys = $derived(st.system ?? null)
  // I KPI coi dati già nel relay: per ogni sessione viva i suoi eventi di oggi (la voce viva prima di una chiusa omonima).
  const kpiEvents = $derived(new Map((kpiPage?.sessions ?? []).slice().sort((a, b) => Number(a.live) - Number(b.live)).map(x => [x.session, x.events])))
  const dayStart = $derived(midnight(now))
  let sysManual = $state<Manual>(null)
  const sysOpen = $derived(sys ? sysIsOpen(sys.level, sysManual) : false)
  let sysAsk = $state<string | null>(null)
  let sysSent = $state(new Set<string>())
  const SYS_TONE = { green: 'var(--good)', yellow: 'var(--b-warn)', red: 'var(--b-alert)' } as const
  // Le barre di Sistema sono grigie e passano al rosso solo oltre la soglia d'allarme, il livello rosso (Franz 03/11 17:40, app-sistema-barra-kpi-03-11).
  const barTone = (l: string) => (l === 'red' ? 'var(--b-alert)' : 'var(--text2)')
  // Il menu contestuale della sessione sulla card (Franz, 14/10 20:58: «il menu contestuale di una sessione non lo vedo»):
  // tasto destro, o pressione lunga sul telefono; le voci del ⋮ della sessione, «Chiudi» con la conferma nella card.
  let ctx = $state<string | null>(null)
  // Il pannello sta sopra tutto (anche sopra il riquadro della master), vicino al punto toccato e dentro lo schermo.
  let at = $state({ x: 0, y: 0 })
  // app-tieni-premuto-28-11: col tasto da tenere premuto in fondo il menu è più alto.
  const MENU_W = 360, MENU_H = 440
  // app-web-animazioni-cpu-26-12: di quanto cresce l'anello del primo «Serve te», 5 px per lato, come scala sulla sua misura.
  function orlo(node: HTMLElement) {
    const ro = new ResizeObserver(() => {
      const w = node.offsetWidth, h = node.offsetHeight
      if (w && h) { node.style.setProperty('--ox', String(1 + 10 / w)); node.style.setProperty('--oy', String(1 + 10 / h)) }
    })
    ro.observe(node, { box: 'border-box' })
    return { destroy() { ro.disconnect() } }
  }
  function portal(node: HTMLElement) { document.body.appendChild(node); return { destroy() { node.remove() } } }
  function openCtx(name: string, x: number, y: number) {
    at = { x: Math.max(8, Math.min(x, innerWidth - Math.min(MENU_W, innerWidth - 24) - 8)), y: Math.max(8, Math.min(y, innerHeight - MENU_H - 8)) }
    ctx = name
  }
  let held: ReturnType<typeof setTimeout> | null = null
  let longFired = false
  const HOLD_MS = 500
  function holdStart(name: string, e: PointerEvent) {
    if (e.pointerType === 'mouse') return
    longFired = false
    const x = e.clientX, y = e.clientY
    held = setTimeout(() => { longFired = true; openCtx(name, x, y) }, HOLD_MS)
  }
  function holdEnd() { if (held) clearTimeout(held); held = null }
  /** Il menu della sessione ha la voce `k` (sessionMenu): i tasti da tenere premuto stanno in fondo, fuori dall'elenco delle voci. */
  // app-preferiti-12-12: la stellina della testata di Sessioni apre la lista se è chiusa e scorre fino alla sezione Preferiti.
  const favN = $derived(favoritesOf(st).length)
  const favs = favCtx()
  async function jumpToFavorites() {
    if (!open.sessions) toggleSec('sessions')
    await tick()
    document.getElementById('home-preferiti')?.scrollIntoView({ block: 'start', behavior: reducedMotion() ? 'auto' : 'smooth' })
  }
  const menuHas = (s: Session, k: MenuKind): boolean => sessionMenu(s, st, mineOf(st, s.name), { canExit }).some(i => i.kind === k)
  // Il tasto di un passo toccato resta segnato «mandato» finché la sessione non cambia esito (Franz, 06/10 12:32): la card
  // risponde subito, poi la sessione al lavoro la aggiorna.
  let sentSteps = $state(new Set<string>())
  const stepKey = (s: { name: string; outcome?: { at: number } | null }, step: string) => `${s.name}@${s.outcome?.at ?? 0}:${step}`
  // Contratto 1.81: con le opzioni, un tasto per opzione; la finestra conferma quella scelta.
  // Una scelta che aspetta sta qui con la sua scheda compatta, finché non rispondi (app-scheda-scelta-12-11, punto 3): titolo, cosa
  // decidere, miniature e stato; un tocco apre la scheda con le immagini. Vale per gli ok con opzioni che hanno la loro richiesta
  // (`wid`, contratto 1.130) e che il PC sa ancora leggere; gli altri restano la riga coi tasti di prima.
  const waitHost = getContext<WaitCardsHost | undefined>('wait-cards')
  const choiceCard = (a: Approval | null | undefined): a is Approval & { wid: string } => !!a?.wid && choices(a).length > 0 && !!waitHost && waitHost.read(a.wid) !== 'gone'
  function askApprove(a: Approval, choice: string | null = null) { pending = a; pendingChoice = choice; note = ''; approveDlg?.showModal() }
  const ctxTone = (p: number) => (p >= 90 ? 'var(--b-alert)' : p >= 75 ? 'var(--b-warn)' : 'var(--b-ring)')
  const expiryText = (x: number) => { const e = expiry(x, now); return e.day === 'today' ? t.expiresAt(e.hm) : e.day === 'tomorrow' ? t.expiresTomorrow(e.hm) : t.expiresOn(e.date ?? '', e.hm) }
  function text(r: Row) {
    const parsed = parseSteps(r.text ?? '')
    const shown = r.group === 'waiting' ? parsed.text : r.session.outcome ? outcomeSummary(r.session.outcome) : parsed.text
    // app-prossimi-scheda-01-01: le voci con la loro scheda (`cards`) la aprono e non si mandano; chiusa, non ci sono più.
    const row = rowOf(r.text ?? '', r.session.outcome?.at, stepsState(r.session))
    const mine = toSend(row)
    return { body: shown.replace(/\*\*|__|`/g, '').trim(), steps: r.group === 'waiting' ? [] : mine.map(x => x.text), blocking: new Set(mine.filter(x => x.blocking).map(x => x.text)), cards: row.filter(x => x.wid) }
  }
  const seguitiN = $derived(seguitiTotal(st.seguiti))
  // Il testo a destra delle voci nuove (Franz 02/11 09:41): quello che il numero non dice, come le altre voci.
  // app-riall-1-dati-16-11 (contratto 1.151): con la lista unica Decidi e Verifica contano le voci che elencano.
  // app-standby-per-te-26-11: i compiti in stand by tengono la sezione «Per te» anche senza voci (contratto 1.163).
  const standbyN = $derived(inStandBy(st.commitments).length)
  // Il numero di «Per te»: le sue voci (le reply di una sessione stanno sotto la sua riga in Sessioni).
  const perTeN = $derived(perTeRows)
  const tcu = $derived(toccaCounts(st, unified ? openWaits() : null))
  const hasProve = $derived(unified ? tcu.prove > 0 : !!st.prove && st.prove.n + st.prove.ko + st.prove.red > 0)
  // Il progetto accanto al titolo di un compito cede il posto al titolo: se il titolo non ci sta intero, il progetto non si
  // vede (web-plancia-j2-ripasso-06-11: «Fiori: lotto SE» sotto «fioreria-di-esempio»; ctxRoom della scheda del tablet).
  function metaRoom(el: HTMLElement) {
    const name = el.parentElement?.querySelector<HTMLElement>('.name')
    if (!name || typeof ResizeObserver !== 'function') return
    const fit = () => { el.hidden = false; el.hidden = name.scrollWidth > name.clientWidth + 1 }
    const ro = new ResizeObserver(fit); ro.observe(el.parentElement!); fit()
    return { destroy: () => ro.disconnect() }
  }
  const say = (b: Bit[]) => b.map(x => t.homeBit(x.part, x.n)).join(' · ') || null
  function rightOf(k: string): string | null {
    if (k === 'prima_raccolta') return st.prima_raccolta ? t.homePrima[primaHome(st.prima_raccolta)] ?? null : null
    if (k === 'seguiti') return st.seguiti ? say(seguitiBits(st.seguiti)) : null
    // Verifica (app-tocca-sezioni-06-11): le prove, poi quanti lavori consegnati aspettano di essere guardati.
    if (k === 'prove' && !unified) return [st.prove ? say(proveBits(st.prove)) : null, st.results?.n_unseen ? t.homeVerifyLook(st.results.n_unseen) : null].filter(Boolean).join(' · ') || null
    // Prima raccolta sta dentro Decidi (app-sezioni-accorpate-03-11): finché non è fatta, il suo stato apre il riassunto.
    if (k === 'decisioni') { const p = st.prima_raccolta && st.prima_raccolta.status !== 'done' ? `${t.primaTitle} ${t.homePrima[primaHome(st.prima_raccolta)] ?? ''}`.trim() : null; return [p, st.decisions ? say(decBits(st.decisions)) : null].filter(Boolean).join(' · ') || null }
    // Da guardare, chiusa: l'ultimo consegnato.
    if (k === 'da_guardare' || (k === 'prove' && unified)) { const r = st.results?.items[0]; if (!r) return null; const l = watchLine(r); return l.version != null ? t.watchTitleVersion(l.title, l.version) : l.title }
    return null
  }
</script>

<svelte:window onkeydown={(e) => e.key === 'Escape' && ctx && (ctx = null)} />

<!-- La testata di sezione dello stile «Studio e Diretta» (30/10): l'icona grigia nel binario dei glifi, il titolo allineato ai
     nomi, il numero accanto; a destra il riepilogo e la freccina che apre e chiude. -->
<!-- Contratto 1.155 (app-chiudi-salva-19-11): la conferma nella card. app-chiudi-scheda-20-11: gli stessi testi e tasti della carta
     della pagina (CloseDialog.svelte, CloseCard.kt), coi tasti .ck di v3.css; prima di chiudere dice la finestra sul PC. -->
{#snippet closeAsk(s: Session)}
  {@const sv = closeSave && !s.master && s.name !== MASTER}
  <span>{sv ? t.closeInlineSave : t.closeInline}</span>
  {#if s.attached}
    <div class="ck-attached"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="12" rx="2" /><path d="M8 20h8M12 16v4" /></svg><span><b>{t.closeAttached}</b><small>{t.closeAttachedLine}</small></span></div>
  {/if}
  <div class="ck-keys">
    {#if sv}<button class="ck main" onclick={(e) => { e.stopPropagation(); confirming = null; onClose(s.name, true) }}>{t.closeSave}</button>{/if}
    <div class="ck-pair">
      <button class="ck" onclick={(e) => { e.stopPropagation(); confirming = null }}>{t.closeKeep}</button>
      <button class="ck red" onclick={(e) => { e.stopPropagation(); confirming = null; onClose(s.name, false) }}>{sv ? t.closeNoSave : t.closeOk(s.name)}</button>
    </div>
  </div>
{/snippet}
{#snippet sec(key: string, title: string, icon: string, count: string | null = null, testid: string | null = null, right: string | null = null, o: { isOpen?: boolean; onclick?: () => void; nav?: boolean; dot?: string | null; hot?: boolean; star?: (() => void) | null } = {})}
  <!-- In cima ogni voce ha la stessa scheda (Franz 03/11 08:25, app-in-cima-uguali-03-11): senza un dato in più, il riassunto sotto. -->
  <!-- Le voci In cima stanno nel tabellone come righe (app-utilizzo-una-barra-03-11, Franz 03/11 13:11): la scheda resta solo per la voce dello slot. -->
  {@const info = key === listSkip && !part ? (slotExtra[key] ?? { line: right }) : null}
  {#if info}
    <!-- Una voce nello slot (Franz 01/11 17:44): titolo, barra e numero, sotto una riga; il riepilogo a destra non c'è più. -->
    <button class="usageslot" class:draggable={!!onHomeOrder} data-sec-head={key} aria-expanded={o.isOpen ?? !!open[key]} data-testid={testid} onclick={() => { if (dragJustEnded) return; if (o.onclick) o.onclick(); else toggleSec(key) }} onpointerdown={(e) => secDown(key, e)} oncontextmenu={(e) => { if (onHomeOrder) e.preventDefault() }}>
      <span class="ustop">{#if icon.startsWith('svg:')}<CatIcon name={icon.slice(4)} />{:else}<span class="ms">{icon}</span>{/if}<b>{title}</b>{#if count}<small class:hot={o.hot}>{count}</small>{/if}
        {#if info.bar}<span class="usbar">{#each info.bar as [pct, tone]}<i style="width:{pct}%;background:{tone}"></i>{/each}</span>{:else}<span class="sp"></span>{/if}
        {#if o.dot}<b class="sysdot" style:background={o.dot}></b>{/if}{#if info.number}<span class="uspct">{info.number}</span>{/if}<SectionArrow up={o.isOpen ?? !!open[key]} nav={!!o.nav} /></span>
      {#if info.names}<SlotNames names={info.names} />{:else if info.line}<span class="usnote"><OneLine parts={oneLineParts(info.line).map(text => ({ text }))} start /></span>{:else if info.note}<span class="usnote">{info.note}</span>{/if}
    </button>
  {:else if part && !o.onclick && !GROUPS.has(key)}
    <!-- Nelle colonne della plancia le sezioni restano aperte: lo spazio c'è, e ogni colonna ha già il suo argomento. I gruppi di
         Tocca a te no: si aprono e si chiudono col titolo come nella home (web-tocca-apribile-06-11). -->
    <div class="sec static" data-testid={testid}><span class="ic">{#if icon.startsWith('svg:')}<CatIcon name={icon.slice(4)} />{:else}<span class="ms" aria-hidden="true">{icon}</span>{/if}</span><span class="st">{title}</span>{#if count}<small>{count}</small>{/if}</div>
  {:else}
    <!-- app-preferiti-12-12 (Franz 12/12 07:49): con almeno un preferito, la stellina accanto alla testata di Sessioni scorre fino alla
         sezione «Preferiti» in coda; sta fuori dal tasto della testata, che apre e chiude la lista. -->
    {#if o.star}<div class="starwrap">{@render secButton(key, title, icon, count, testid, right, o)}<button class="secstar" aria-label={t.favJump} title={t.favJump} data-testid="home-sessioni-stella" onclick={o.star}><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2.5l2.9 6 6.6.9-4.8 4.6 1.2 6.5L12 17.4l-5.9 3.1 1.2-6.5L2.5 9.4l6.6-.9z" /></svg></button></div>
    {:else}{@render secButton(key, title, icon, count, testid, right, o)}{/if}
  {/if}
{/snippet}
{#snippet secButton(key: string, title: string, icon: string, count: string | null, testid: string | null, right: string | null, o: { isOpen?: boolean; onclick?: () => void; nav?: boolean; dot?: string | null; hot?: boolean; star?: (() => void) | null })}
    <!-- L'unica struttura delle voci della home (Franz 31/10 17:04). -->
    <button class="sec" class:withstar={!!o.star} class:hot={o.hot} class:compact={key === listSkip} class:draggable={!!onHomeOrder && !part && !fixedKey(key)} data-sec-head={key} aria-expanded={o.nav ? undefined : (o.isOpen ?? !!open[key])} data-testid={testid} onclick={() => { if (dragJustEnded) return; if (o.onclick) o.onclick(); else toggleSec(key) }} onpointerdown={(e) => secDown(key, e)} oncontextmenu={(e) => { if (onHomeOrder) e.preventDefault() }}>
      <span class="ic">{#if icon.startsWith('svg:')}<CatIcon name={icon.slice(4)} />{:else}<span class="ms" aria-hidden="true">{icon}</span>{/if}</span><span class="st">{title}</span>{#if count}<small>{count}</small>{/if}
      <span class="sp"></span>{#if o.dot}<b class="sysdot" style:background={o.dot}></b>{/if}{#if right}<span class="rt"><OneLine parts={oneLineParts(right).map(text => ({ text }))} /></span>{/if}<SectionArrow up={o.isOpen ?? !!open[key]} nav={!!o.nav} />
    </button>
{/snippet}

<!-- app-entrata-home-27-11: alla prima apertura della pagina i blocchi `data-entra` entrano dall'alto uno dopo l'altro (entrataHome.ts). -->
<section class="home" class:part={!!part} class:topdrag={topDrag} use:entrataHome={entrata}>
{#snippet secOf(k: HomeSection)}{#if k === 'prima_raccolta'}{@render secNuove(k)}{:else if k === 'seguiti'}{@render secNuove(k)}{:else if k === 'prove'}{@render secNuove(k)}{:else if k === 'decisioni'}{@render secNuove(k)}{:else if k === 'sessions'}{@render secSessions()}{@render secClosed()}{:else if k === 'notte'}{@render secNotte()}{:else if k === 'lavori'}{@render secLavori()}{:else if k === 'esiti'}{@render secEsiti()}{:else if k === 'usage'}{@render secUsage()}{:else if k === 'system'}{@render secSystem()}{#if listSkip !== 'plugins' && !up.includes('system')}{@render secPlugins()}{/if}{:else if k === 'plugins'}{@render secPlugins()}{:else if (k as string) === 'da_guardare'}{@render secNuove(k)}{:else if (k as string) === 'monitors'}{@render secMonitors()}{:else if (k as string) === 'rendiconti'}{@render secConti()}{:else if (k as string) === 'pagella'}{@render secPagella()}{:else}{@render secClosed()}{/if}{/snippet}
<!-- app-rendiconti-2-02-11: Rendiconti in Lavori, coi clienti del mese; Pagella in Risorse, solo con righe da 10 casi in su. -->
{#snippet secConti()}{#if conti && newBody && shows('work')}{@render sec('rendiconti', t.contiTitle, 'svg:inbox', String(conti.clienti.length), 'home-rendiconti', !open['rendiconti'] ? monthName(conti.mese) : null)}{@render nuovaBody('rendiconti' as HomeSection)}{/if}{/snippet}
{#snippet secPagella()}{#if pagN && newBody && shows('tools')}{@render sec('pagella', t.pagellaTitle, 'svg:chart', String(pagN), 'home-pagella')}{@render nuovaBody('pagella' as HomeSection)}{/if}{/snippet}
{#snippet slotBox()}
 {@const live = dragOrder ?? order}
 {@const rows = boardKeys(live.slice(0, edgeAt(live)).filter(k => k !== listSkip), sessionsInBoard)}
 <!-- Le voci In cima dentro il tabellone, sotto i tre numeri, al massimo quattro (app-utilizzo-una-barra-03-11): la fascia separata non c'è più. -->
 <!-- app-tabellone-utilizzo-a-13-11 (Franz 13/11 15:41 e 15:46): sotto i tre blocchi niente riga degli esiti, che restano nelle voci
      della Home al loro posto; qui si aprono solo i dettagli dell'utilizzo. -->
 <!-- app-posizioni-sistema-27-11 (Franz 27/11 21:27): Sessioni è la prima voce del tabellone, come una messa a mano (boardKeys in
      homeCats): la riga con la freccia, aperta la lista e sotto Chiuse; senza sessioni resta la riga di Chiuse. Non si prende e niente le
      va sopra; resta aperta anche mentre si trascina una voce del tabellone, perché chiudendosi farebbe salire la voce oltre il bordo, fuori da In cima. Poi l'allarme e le voci di Franz. -->
 <!-- app-entrata-home-27-11: dentro il tabellone ogni voce è un blocco suo, che entra dopo i tre riquadri. -->
 <!-- app-tabellone-aggancio-13-12 (Franz 13/12 09:17, variante A «Lastra»): la fascia «Avvisi e suggerimenti» e la riga Sessioni sono voci
      del tabellone, attaccate col filo di 1 px; al primo disegno e quando arrivano salgono da sotto e si agganciano (aggancio.ts). -->
 {#if rows[0] === 'sessions'}<div class="hsec inboard" data-entra data-aggancio-host use:agganciaHost={{ band: !!band && showsSessions, sessions: showsSessions && sessionsAny }} data-testid="home-sessioni" data-vt={vt('sessions')} style:--vt={vt('sessions')}>{@render secSessions()}{#if open.sessions || !sessionsAny}{@render secClosed()}{/if}</div>{/if}
 <!-- Franz 16/12 (via master): «Budget» non sta più nel tabellone ma in Risorse, dentro Utilizzo (secUsage); col terzo blocco va via anche la
      % della settimana, che resta per sessione sulle righe. Un utilizzo vicino al limite entra da solo nel tabellone (pin, slotKey). -->
 {#if pin}<div class="hsec inslot" data-entra data-testid="slot-in-alto">{@render secOf(pin)}</div>{/if}
 {#each rows.filter(k => k !== 'sessions') as k (k)}
   <div class="hsec onboard inboard" data-entra class:held={k === dragKey}>{@render secOf(k)}</div>
 {/each}
{/snippet}
  <!-- Contratto 1.83: dopo 120 s la domanda torna al terminale, quindi sta sopra a tutto il resto. -->
  {#if allDone && (!part || part === 'you')}<div class="alldone" data-testid="tutto-fatto"><svg viewBox="0 0 24 24" width="32" height="32"><path pathLength="1" d="M5 12.5l5 5L20 7" /></svg></div>{/if}
<!-- Proposta 7 (compito app-kpi-piccole-25-10): tre cifre in testa alla home, prima delle sezioni. Il primo box è l'unico
     avviso di chi aspetta: niente più banner giallo né «N per te» qui (app-home-riordino-29-10). -->
{#if !part}<div bind:this={boardEl} class="boardwrap" data-entra><Kpi7 h={khS} {st} {now} filter={bf} onBox={openCat} {onQuota} slot={slotBox} usage={null} split={true} onUsage={() => toggleSec('usage')} />{#if slotOpen}<div class="slotdrop" class:hot={slotHot && !slotFull} data-testid={slotFull ? 'slot-pieno' : 'slot-rilascia'}>{slotFull ? t.boardFull : t.slotDrop}</div>{/if}</div>{/if}
<!-- L'ordine (Franz 29/10 20:48, app-home-riordino-29-10): chi aspetta te, le sessioni, i lavori, gli esiti di oggi; poi
     in «Altro» Utilizzo, Sistema, Plugin e Chiuse col numero in vista. La Notte sta nei Lavori (stile «Studio e Diretta»). -->
<!-- Ti aspettano si fonde con Sessioni (Franz 02/11 21:41, app-home-nomi-02-11): le sessioni ferme su una domanda e gli ok senza
     sessione stanno in cima alla lista di Sessioni, con la loro card ambra; la riga Sessioni si accende quando ce n'è una. -->
<!-- Franz 16/12 pomeriggio (via master): la sessione che aspetta Franz, in cima a Sessioni e un elemento solo: la scheda col segno NEEDS
     YOU nella riga della quota, sotto le sue domande MCP (si risponde sul posto), le sue reply (aprono la scheda «Ti aspetta») e i sottoagenti. -->
{#snippet serveEntry(name: string)}
  {@const b = serveSess.find(x => x.name === name)}
  {#if b}<div class="cw" data-row={b.name} data-serve={b.key}>{@render card(b.r[0], b.r[1], b === serveSess[0] ? 'first' : 'on')}{#each b.es as e (e.id)}<ElicitationCard {e} {now} onAnswer={onElicit} entra={false} />{/each}{@render fleetSubs(b.r[0].session)}</div>{/if}
{/snippet}
<!-- Le domande di una sessione che non c'è più: in cima alla lista di Sessioni. -->
{#snippet orphanList()}{#each orphanAsks as e (e.id)}<ElicitationCard {e} {now} onAnswer={onElicit} entra={false} />{/each}{/snippet}
<!-- Contratto 1.84 (scheda A): i suggerimenti della master dopo le sessioni, fuori da «Ti aspettano» e dal suo
     numero, a filo e non pieni: un consiglio non blocca nessuno (correzione 1 del 30/10). -->
{#if part === 'you' && !(newBody && (st.decisions?.n || (st.prove && st.prove.n + st.prove.ko + st.prove.red > 0)))}<p class="wnote">{t.deskYouEmpty}</p>{/if}
<!-- I suggerimenti come sezione richiudibile (Franz 30/10 17:33), dopo le sessioni (16:44): la barra dei 7 giorni sta dentro.
     Nella plancia restano nella colonna «Richiede te». -->
<!-- I Monitoraggi (app-monitoraggi-09-11): l'ultima sezione di Dalla master; il numero si accende quando uno è da guardare. -->
{#snippet secMonitors()}
<!-- C'è appena il riassunto dice n > 0, con le righe in arrivo finché le schede non ci sono (app-monitoraggi-attesa-10-11). -->
{#if shows('you') && monitorsSection(monitorsSum, monitors)}{@const ms = monitorsSection(monitorsSum, monitors)!}{@const n = monitorsLooking(monitorsSum, monitors)}
  {@render sec('monitors', t.monitorsTitle, 'svg:chart', String(ms.count), 'home-sez-monitoraggi', !open.monitors && n ? t.monitorsLook(n) : null, { hot: n > 0 })}
  {#if open.monitors}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">{#if ms.loading || !monitors}<div class="monload" data-testid="monitor-in-arrivo"><span class="spin" aria-hidden="true"></span>{t.monitorsLoading}</div>{:else}<MonitorsList items={monitors} onOpen={onMonitor} onNew={onNewMonitor} />{/if}</div></div>{/if}
{/if}
{/snippet}
<!-- app-avvisi-posizione-02-12 (Franz 03/12): «Avvisi e suggerimenti» è la prima sottosezione di Sessioni, sotto la sua riga e sopra
     «Ti aspettano», uguale nella home stretta, nel tabellone e in cima alla colonna Sessioni della plancia. Resta anche con Sessioni chiusa
     o senza sessioni vive; la sua freccia la chiude e la riapre. -->
{#snippet bandSub()}{#if band && showsSessions}<div class="hband" data-testid="home-avvisi">{@render band()}</div>{/if}{/snippet}
{#snippet secSessions()}
{#if showsSessions && !sessionsAny}{@render bandSub()}{/if}
{#if showsSessions && sessionsAny}
  <!-- Lo stesso numero di «N aperte» in testata: le sessioni vive, senza la master (app-home-nomi-02-11, punto 6). -->
  <!-- app-posizioni-sistema-27-11 (Franz 27/11 21:27): nella home la testata è la riga di Sessioni nel tabellone, la stessa delle voci
       che Franz ci mette, con la freccia che apre e chiude la lista. Nella colonna Sessioni della plancia niente riga «Sessioni N»: la
       testata della colonna la dice già (bozza 19). -->
  <!-- app-home-ordine-08-12 (Franz 08/12 16:47): «Avvisi e suggerimenti» sopra la riga Sessioni, così la riga sta subito sopra la sua lista. -->
  {@render bandSub()}
  {#if !part}{@render sec('sessions', t.homeSessions, 'play_circle', String(model.open), 'home-sez-sessioni', sessionsLine.split(' · ').filter(Boolean).slice(0, 2).join(' · ') || null, { star: favN ? jumpToFavorites : null })}{/if}
  {#if justClosed}
    <div class="card just" style:view-transition-name="page-fly">
      <div class="jrow"><Badge s={justClosed.s} size={24} /><span class="jcol"><b>{justClosed.s.name}</b><small>{justClosed.line}</small></span></div>
    </div>
  {/if}
  {#if part || open.sessions}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
    <!-- La pillola del filtro acceso dal tabellone, con la × che lo toglie (app-tabellone-filtri-14-11). -->
    {#if bf}<div class="fpill" data-testid="home-filtro"><span>{bf === 'aspetta' ? t.boardFilterWaiting : t.boardFilterBusy}</span><button aria-label={t.boardFilterOff} data-testid="home-filtro-togli" onclick={() => (boardFilter.on = null)}><span class="ms" aria-hidden="true">close</span></button></div>{/if}
    <!-- Una lista sola, nell'ordine dei gruppi (hanno finito, al lavoro, ferme): il glifo dice lo stato al posto delle
         intestazioni dei gruppi (stile «Studio e Diretta», 30/10). -->
    <div class="list lit">
      {#if !bf}{@render orphanList()}{/if}{#each serveShown as b (b.key)}{@render serveEntry(b.name)}{/each}
      {#each restShown as [r, group] (r.session.name)}<div class="cw" data-row={r.session.name} animate:flip={{ duration: bounceMs(), easing: bounceEase }} transition:rowCascade><div class="cwc">{@render card(r, group)}{#if group === 'working' && workingNow.has(r.session.name)}<span class="edge-line" out:gather></span>{/if}</div>{@render fleetSubs(r.session)}</div>{/each}
    </div>
    {#if finished.length && !bf}<div class="after"><button class="tonal mini" onclick={askCloseFinished}>{t.closeFinished(finished.length)}</button></div>{/if}
    {#if !bf}<FavSection {st} />{/if}
  </div></div>{/if}
{/if}
<!-- app-preferiti-12-12: senza sessioni vive la lista non c'è, i preferiti sì. -->
{#if showsSessions && !sessionsAny}<FavSection {st} />{/if}
{/snippet}
{#snippet secNotte()}
<!-- La Notte, voce sua sotto le sessioni e fuori da Esiti (app-home-tre-categorie-06-11, Franz 06/11: «Notte deve essere visibile
     fuori da esito»): sempre in vista, senza una testata da aprire; prima stava dentro Lavori. -->
{#if shows('work') && nightGroup}
  {#each nightGroup.rows as r, i (`n-${i}`)}
    {#if r.kind !== 'night'}
      {@const x = serviceText(r)}
      <!-- app-play-lettura-ovunque-27-11: «Ascolta» del resoconto della notte è il ▶ di tutta l'app; legge lo stesso testo e la riga, come
           prima, si segna letta (onService, nella cattura: il ▶ ferma la propagazione). -->
      <div class="card wrows"><div class="wrow"><span class="wic"><span class="ms">bedtime</span></span><span class="otext"><b>{x.title}</b>{#if x.detail}<small>{x.detail}</small>{/if}</span>{#if r.kind === 'night_report' && r.detail}<span class="rdk" role="presentation" onclickcapture={() => onService(r)}><ReadButton text={r.detail} /></span>{:else}<button class="tonal mini" onclick={() => onService(r)}>{x.action}</button>{/if}</div></div>
    {:else if tonightCard.items.length}
      {@render tonight(r)}
    {:else}
      <!-- La Notte su una riga (stile «Studio e Diretta», 30/10): la coda di stanotte e com'è andata la notte scorsa; il tocco apre
           la pagina Notte, «Aggiungi» mette in coda. -->
      <div class="card wrows" data-testid="home-notte">
        <div class="wrow orow" role="button" tabindex="0" onclick={onNight} onkeydown={(e) => e.key === 'Enter' && onNight()}><span class="wic"><span class="ms">bedtime</span></span>
          <span class="otext"><b>{t.homeNight}</b><small class="txt">{t.homeNightRow(0, night ? night.counts.done : null, night ? night.cards.length : null)}</small></span>
          <button class="tonal mini" onclick={(e) => { e.stopPropagation(); onService(r) }}>{t.fyAdd}</button></div>
      </div>
    {/if}
  {/each}
{/if}
{/snippet}
{#snippet secLavori()}
{#if shows('work') && showLavori && (fy || workGroups.some(g => g.category !== 'night'))}
  {#if !part}{@render sec('lavori', t.lavoriProgress, 'checklist', lavoriCount ? String(lavoriCount) : null, 'home-sez-lavori', open.lavori ? null : (lavoriLine || null), { dot: looseShown.length ? 'var(--wait)' : null })}{/if}
  {#if part || open.lavori}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
    <!-- Gli ok ai compiti senza una sessione aperta (Franz 02/11 23:57): in cima ai lavori, con la loro card ambra. -->
    <!-- Franz 16/12: tornano qui da «Serve te», salvo quelli che «Per te» elenca già. -->
    {#each looseShown as r, i (workKey(r, i))}{@render workCard(r, i, !primary && i === 0)}{/each}
    <!-- Anche nelle colonne del PC (app-lavori-insieme-28-12): la pagina Lavori non le elenca più, senza questa riga lì non si vedrebbero. -->
    {#if laterRows.length}
      <button class="all later" aria-expanded={laterOpen} onclick={() => (laterOpen = !laterOpen)}><span class="wic"></span><span class="otext"><b>{t.lavoriLater(laterRows.length)}</b></span>
        <span class="ms tog">{laterOpen ? 'expand_less' : 'expand_more'}</span></button>
      {#if laterOpen}{#each laterRows as r, i (workKey(r, i))}{@render workCard(r, i, false)}{/each}{/if}
    {/if}
    <!-- Da riprendere, Stanotte, Da sistemare e Programmati, che stavano in «Altro», sono lavori (Franz 29/10 20:32). -->
    {#each workGroups as g (g.category)}
      {#if g.category !== 'night'}
        {#if part}<div class="sec static"><span class="ic"><span class="ms">{g.category === 'resume' ? 'replay' : g.category === 'scheduled' ? 'timer' : 'event_list'}</span></span><span class="st">{catLabel(g.category)}</span><small>{outsideCount(g)}</small></div>{:else}
        <h2 class="gh cat" style="--t:{g.category === 'fix' ? 'var(--wait)' : 'var(--text2)'}">
          <svg viewBox="0 0 24 24" width="16" height="16"><path d={CAT_ICON[g.category]} fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
          <span>{t.catCount(catLabel(g.category), outsideCount(g))}</span>
          {#if g.category === 'resume'}<small class="note">{t.catResumeNote}</small>{/if}
        </h2>{/if}
        <div class="card wrows">
          {#each g.rows as r, i (`${g.category}-${i}`)}
            {@const x = serviceText(r)}
            <div class="wrow">
              <span class="wic"><svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d={CAT_ICON[g.category]} fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg></span>
              <span class="otext"><b>{r.kind === 'context' ? r.title : x.title}</b>{#if r.kind === 'context'}<small>{x.title}. {x.detail}</small>{:else if x.detail}<small>{x.detail}</small>{/if}</span>
              <button class="tonal mini" onclick={() => onService(r)}>{x.action}</button>
            </div>
          {/each}
        </div>
      {/if}
    {/each}
    {#if fy && !part}
      <button class="all" onclick={onLavori}><span class="wic"><span class="ms">event_list</span></span><span class="otext"><b>{lavoriLine ? `${t.lavoriAll} · ${lavoriLine}` : t.lavoriAll}</b></span>
        <span class="ms chevr">chevron_right</span></button>
    {/if}
  </div></div>{/if}
{/if}
{/snippet}
{#snippet secEsiti()}
{#if (shows('work') || shows('out')) && out}
  <!-- Gli esiti di oggi dalla cronologia: i rossi in cima, poi «Tutti gli esiti» apre la pagina del terzo box. Dentro Sessioni,
       chiusa di partenza anche nella colonna della plancia (app-home-tre-categorie-06-11). -->
  {@render sec('esiti', part && out.red.length ? t.deskRedToday : t.homeOutcomes, 'sports_score', esitiCount, 'home-sez-esiti', !open.esiti ? esitiLine : null)}
  {#if open.esiti}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
    <div class="card wrows">
      {#each out.red.length ? out.red.slice(0, 3) : out.settledRows.slice(0, 2) as d, i (i)}
        <button class:row-red={d.ref != null} class="wrow orow" onclick={() => (liveNames.has(d.session) ? onPick(d.session) : onBox('esiti'))}>
          <span class="wic rail"><StateGlyph kind={d.ref != null ? 'red' : 'done'} /><b class="rt" class:red={d.ref != null}>{hhmm(d.at)}</b></span>
          <span class="otext"><b>{d.session}</b><small class="txt">{d.text}</small></span>
        </button>
      {:else}
        <p class="wnote">{t.boxOutcomesNone}</p>
      {/each}
      <button class="wrow orow" onclick={() => onBox('esiti')}>
        <span class="wic"><StateGlyph kind="done" /></span>
        <span class="otext"><b>{t.homeAllOutcomes}</b></span>
        <span class="mono">{out.red.length > 3 ? `${t.homeMoreRed(out.red.length - 3)} · ` : ''}{out.settled}</span>
        <span class="ms chevr">chevron_right</span>
      </button>
    </div>
  </div></div>{/if}
{/if}
{/snippet}
<!-- Utilizzo, Sistema, Plugin e skill e Chiuse: la stessa struttura delle altre voci (Franz 31/10 17:04), una voce per volta. -->
{#snippet secUsage()}
  {#if usage && showUsage && (part === 'tools' || part === 'top')}
    <!-- Nella colonna Risorse Utilizzo si apre e si chiude col titolo come le voci di Bacheca, chiusa all'inizio (Franz 17/12; prima
         stava sempre aperta in cima alla colonna col suo grafico, pwa2 del 30/10). Chiusa dice la settimana di ogni account. -->
    {@render sec('usage', t.homeUsage, 'data_usage', null, 'home-sez-utilizzo', usageLine)}
    {#if open.usage}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
      <div class="card wrows"><div class="footer exp" class:flash={usageFlash} bind:this={usageEl}>{@render usage()}</div></div>
      {@render budgetIn()}
    </div></div>{/if}
  {:else if usage && showUsage && !part}
    <div class="secwrap" bind:this={usageEl}>{#if week && (listSkip === 'usage' || (up as string[]).includes('usage'))}
      <!-- Nel tabellone Utilizzo è una riga con la sua barra (app-utilizzo-una-barra-03-11); con l'allarme la riga è ambra e dice la
           finestra vicina al limite: le 5 ore con l'ora in cui si azzera, o la settimana. -->
      {@const a = alarm}
      {@const pct = a ? a.pct : week.pct}
      {@const tick = a ? elapsedPct(a.resetAt, a.week ? W7_S : H5_S, now) : elapsedPct(week.resetAt, W7_S, now)}
      {@const reset = a && !a.week ? resetLabel(a.resetAt, now) : null}
      <button class="sec usagerow" class:alarm={!!a} class:draggable={!!onHomeOrder && !a} data-sec-head="usage" data-testid="slot-utilizzo" aria-expanded={open.usage} onclick={() => { if (!dragJustEnded) toggleSec('usage') }} onpointerdown={(e) => secDown('usage', e)}>
        <span class="ic"><span class="ms" aria-hidden="true">data_usage</span></span><span class="st">{a ? (a.week ? t.usageWeek : t.board5h) : t.homeUsage}</span>
        <span class="usmeter"><i style="width:{pct}%;background:{a ? (pct >= 90 ? 'var(--red)' : 'var(--wait)') : slotTone(week)}"></i>{#if tick != null}<s style="left:{tick}%"></s>{/if}</span>
        <span class="rt">{a ? [`${pct}%`, reset ? t.quotaResetsAt(reset) : null].filter(Boolean).join(' · ') : t.usageWeekPct(pct)}</span><span class="ms tog" class:up={open.usage}>expand_more</span>
      </button>
    {:else}{@render sec('usage', t.homeUsage, 'data_usage', null, 'home-sez-utilizzo', usageLine)}{/if}</div>
    {#if open.usage}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">{#if usageBlock}<div class="card wrows">{@render usageBlock(budget ? budgetBare : null)}</div>{:else}<div class="card wrows">{@render usage()}</div>{@render budgetIn()}{/if}</div></div>{/if}
  {/if}
{/snippet}
<!-- Franz 16/12 (via master): Budget è osservazione, non azione: sta in Utilizzo, sotto le barre. Time Split senza la riga del numero (la
     settimana la dice già Utilizzo): dove è andata la settimana per origine; accanto i run di fable-director contro il gate. -->
{#snippet budgetIn()}{#if budget}<div class="card wrows budin" data-testid="home-budget"><BudgetStrip split={budget.split} usage={usageCell} bars={budget.bars} working={kh.busy > 0} bare onUsage={() => {}} /></div>{/if}{/snippet}
<!-- Lo stesso dentro «Dettagli» di Utilizzo (Franz 17/12), senza la carta: sta già nella carta di Utilizzo. -->
{#snippet budgetBare()}{#if budget}<div data-testid="home-budget"><BudgetStrip split={budget.split} usage={usageCell} bars={budget.bars} working={kh.busy > 0} bare onUsage={() => {}} /></div>{/if}{/snippet}
{#snippet secSystem()}
  {#if sys && shows('tools')}
    {@render sec('system', t.homeSystem, 'memory', null, 'home-sez-sistema', sysOpen ? null : summaryLine(sys, lang), { isOpen: sysOpen, onclick: () => (sysManual = { level: sys.level, open: !sysOpen }), dot: sysOpen || sys.level === 'green' ? null : SYS_TONE[sys.level] })}
        <!-- Lo stesso contenitore delle altre voci, con la molla all'apertura e alla chiusura (app-sistema-rimbalzo-05-11). -->
        {#if sysOpen}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
          <div class="card wrows">
          <!-- Carico e Memoria come le righe di Utilizzo: etichetta, barra lunga, valore a destra, filo sopra (app-sistema-larghezza-05-11). -->
          <div data-testid="system_advice">
          <div class="srows"><div class="srow"><span class="slab">{t.sysLoad}</span><span class="smeter"><i use:riempi={Math.min(100, sys.load_per_core / 3 * 100)} style="width:{Math.min(100, sys.load_per_core / 3 * 100)}%;background:{barTone(sys.load_level)}"></i></span><span class="sval">{t.sysLoadV(sysNum(sys.load_per_core, lang))}</span></div>
          <div class="srow"><span class="slab">{t.sysMem}</span><span class="smeter"><i use:riempi={Math.min(100, (1 - sys.mem_available_mb / Math.max(1, sys.mem_total_mb)) * 100)} style="width:{Math.min(100, (1 - sys.mem_available_mb / Math.max(1, sys.mem_total_mb)) * 100)}%;background:{barTone(sys.mem_level)}"></i></span><span class="sval">{t.sysMemV(sysNum(sys.mem_available_mb / 1024, lang), sysNum(sys.mem_total_mb / 1024, lang))}</span></div></div>
          <div class="exp sys full">
      <!-- Lo stato tagliato a 8 KB arriva spesso senza consumatori: allora niente riga, il livello e i consigli restano.
           Un consumatore per riga: in una riga sola il testo era tagliato a metà altezza (app-home-riordino-29-10). -->
      {#if sys.consumers.length}<p class="mono2 who">{#each consumersLine(sys, lang).split(' · ') as c, i (i)}<span>{c}</span>{/each}</p>{/if}
      {#if sys.advice.length}
        <div class="oks">
          {#each sys.advice as a (a.id)}
            {@const act = onSystem ? actionOf(a, st.ops) : null}
            <i class="oline"></i>
            <div class="ok">
              <b class="sysdot" style:background={SYS_TONE[a.level]}></b>
              <!-- app-play-lettura-ovunque-27-11: il consiglio col ▶ accanto, prima del suo tasto; piegato a due righe come prima. -->
              <div class="okl"><LongText text={a.text} clamp={2} /></div>
              {#if act && sysAsk !== a.id}<button class="tonal mini" in:pass disabled={sysSent.has(a.id)} onclick={() => (sysAsk = a.id)}>{act.label}</button>{/if}
            </div>
            {#if act && sysAsk === a.id}
              <div class="confirm" role="group" aria-label={act.label} in:pass>
                <span>{act.op === 'sys_unit_stop' ? t.sysConfirmStop : t.sysConfirm}</span>
                <button class="keep" onclick={() => (sysAsk = null)}>{t.sysKeep}</button>
                <button class="danger" onclick={() => { sysAsk = null; sysSent = new Set([...sysSent, a.id]); onSystem?.(act.op, act.arg) }}>{act.label}</button>
              </div>
            {/if}
          {/each}
        </div>
      {:else}<p class="okt mono2">{t.sysCalm}</p>{/if}
          </div>
          </div>
          {#if kpiData?.kpi_health}<div class="exp full"><Kpi12 h={kpiData.kpi_health} /></div>{/if}
          </div>
        </div></div>{/if}
  {/if}
{/snippet}
{#snippet pluginsHead(isOpen: boolean, toggle: () => void, line: string)}
  {@render sec('plugins', t.homePlugins, 'extension', null, 'home-sez-plugin', isOpen ? null : line, { isOpen, onclick: toggle })}
{/snippet}
{#snippet secPlugins()}
  {#if pluginsLoad && pluginsRun && shows('tools')}<PluginsSection {st} load={pluginsLoad} run={pluginsRun} head={pluginsHead} />{/if}
{/snippet}
<!-- Le voci del programma del 01/11 (Franz 02/11 08:05): accordion come le altre, si aprono sul posto; ci sono finché hanno qualcosa. -->
{#snippet secNuove(k: HomeSection)}
  <!-- Nella plancia larga anche queste, nella loro colonna (Franz 02/11 11:11: «mancano molte sezioni»): Da decidere e Da
       provare chiedono te, Da seguire e Prima raccolta sono lavoro in corso. -->
  {#if newBody && (!part || part === catFor(k))}
    {#if k === 'seguiti' && seguitiN > 0}{@render sec('seguiti', t.homeSecFollow, 'event_list', String(seguitiN), 'home-seguiti', !open['seguiti'] ? rightOf('seguiti') : null)}{@render nuovaBody(k)}
    <!-- Verifica: le prove e i lavori da guardare in una voce sola (app-tocca-sezioni-06-11). -->
    {:else if k === 'prove' && !unified && (hasProve || st.results?.n_unseen)}{@render sec('prove', t.homeSecVerify, 'checklist', String(tcu.prove + (st.results?.n_unseen ?? 0)), 'home-da-provare', !open['prove'] ? rightOf('prove') : null, { hot: tcu.prove > 0 })}{@render nuovaBody(k)}
    <!-- app-per-te-solo-scelte-26-12: con la lista unica le prove stanno in «Per te», e qui restano i risultati non visti, l'unico posto col tasto Visto. -->
    {:else if k === 'prove' && unified && st.results?.n_unseen}{@render sec('prove', proveSec(true).name, proveSec(true).icon, String(st.results.n_unseen), 'home-risultati', !open['prove'] ? rightOf('prove') : null)}{@render nuovaBody(k)}
    <!-- Con la lista unica (app-riall-2-viste-16-11) Decidi è «Per te», Dalla master per sessione: tutte le voci, il numero sono le righe. -->
    <!-- app-standby-per-te-26-11: c'è anche con i soli compiti in stand by, senza numero (non aspettano Franz), così si possono riprendere. -->
    {:else if k === 'decisioni' && unified && (perTeN > 0 || standbyN > 0)}{@render sec('decisioni', perTeSec().name, perTeSec().icon, perTeN > 0 ? String(perTeN) : null, 'home-per-te', perTeOpen ? null : perTeN > 0 ? perTeFirst : t.standbyRight(standbyN), { hot: perTeN > 0, isOpen: perTeOpen, onclick: onPerTeToggle })}{@render nuovaBody(k)}
    {:else if k === 'decisioni' && !unified && (st.decisions?.n || st.prima_raccolta)}{@render sec('decisioni', perTeSec().name, perTeSec().icon, tcu.decidi ? String(tcu.decidi) : null, 'home-da-decidere', !open['decisioni'] ? rightOf('decisioni') : null, { hot: true })}{@render nuovaBody(k)}
    {/if}
  {/if}
{/snippet}
{#snippet nuovaBody(k: HomeSection)}{#if k === 'decisioni' && unified ? perTeOpen : open[k]}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="newbody" data-testid={`corpo-${k}`}>{@render newBody?.(k)}{#if k === 'prove' && !unified}{@render proveElsewhere()}{/if}</div></div>{/if}{/snippet}
<!-- Le prove delle sessioni aperte stanno nelle loro schede: qui una riga per sessione col numero, e il tocco apre la sua scheda (app-verifica-conto-elenco-12-11). -->
{#snippet proveElsewhere()}
  {#each proveInSessions(todo) as r (r.session)}
    <button class="insess" data-testid="verifica-in-sessione" onclick={() => openTodo(r.session)}><span class="ms">checklist</span><b>{r.session}</b><span class="n">{t.proveInSession(r.n)}</span><span class="ms">chevron_right</span></button>
  {/each}
{/snippet}
{#snippet secClosed()}
  <!-- «Chiuse · N» (ClosedSheet dell'app): il tocco apre l'elenco con «Riapri». -->
  {#if model.closed.length && showsSessions}
    {@render sec('closed', t.catClosed, 'inventory_2', String(model.closed.length), 'home-sez-chiuse', null, { nav: true, onclick: () => closedDlg?.showModal() })}
  {/if}
{/snippet}
<!-- L'ordine scelto da Franz (Impostazioni, Riordina la home); tabellone e «Ti aspettano» restano fissi qui sopra. -->
{#if part === 'top'}
  <!-- La fascia sopra le colonne della plancia larga: le voci in cima, affiancate. -->
  <div class="topband" data-testid="home-cima">{#each up.filter(k => SHOWN.includes(k)) as k (k)}<div class="hsec" data-vt={vt(k)} style:--vt={vt(k)}>{@render secOf(k as HomeSection)}</div>{/each}</div>
{:else if part === 'sessions'}
  <div class="hsec" data-vt={vt('sessions')} style:--vt={vt('sessions')}>{@render secSessions()}{@render secClosed()}</div>
{:else if part}
  {#if part === 'work' && afterSessions}{@render afterSessions()}{/if}
  <!-- Le voci In cima nella PWA larga stanno aperte in cima alla colonna della loro categoria, senza fascia sopra (Franz 03/11
       17:49, app-in-cima-largo-03-11): la schermata si presenta come se non fossero scelte. -->
  {#each [...up.filter(k => catFor(k) === part), ...cats.flatMap(c => c.sections).filter(k => catFor(k) === part)].filter(k => SHOWN.includes(k)) as k (k)}<div class="hsec" data-vt={vt(k)} style:--vt={vt(k)}>{@render secOf(k as HomeSection)}</div>{/each}
  {#if part === 'you' && closedToday(st)}<ToccaClosed today={closedToday(st)!} />{/if}
{:else}
  {@const live = dragOrder ?? order}
  <!-- La fascia «In cima» non c'è più: le sue voci stanno nel tabellone (slotBox, app-utilizzo-una-barra-03-11). -->
  <!-- Il bordo dello spazio in cima: fermo non si vede, durante il trascinamento di una sezione è la striscia dove lasciarla. -->
  <!-- Il bordo non si vede (app-tabellone-quattro-02-11): serve alle voci del tabellone per uscirne verso la loro categoria. -->
  <!-- Con delle voci In cima, il filo le separa dalle categorie anche quando la prima è chiusa (Franz 03/11 10:3x, app-in-cima-uguali-03-11). -->
  <div class="topedge" data-sec-head={EDGE}></div>
  {#if topDrag}<div class="offdrop" class:hot={offHot} style:top="{Math.max(0, edgeY)}px" data-testid={offHot ? 'cima-togli-acceso' : 'cima-togli'}>{t.homeOffTop}</div>{/if}
  <!-- Le sessioni a sé (app-home-sessioni-a-se-08-11) non stanno più qui fra il tabellone e le categorie: sono la prima voce del
       tabellone, con Chiuse (slotBox, app-posizioni-sistema-27-11, Franz 27/11 21:27). -->
  {#each shownCats as c (c.id)}
    <div class="hcat" class:held={catHeld === c.id} data-testid="cat-{c.id}">
      <!-- app-entrata-home-27-11: la testata della categoria e ogni sua voce sono blocchi dell'entrata. -->
      {#if c.open}<button class="catlabel cathead" class:amber={c.id === 'you' && catSignal(c.id).amber} aria-expanded="true" data-entra data-counter={c.id} onpointerdown={(e) => catDown(c.id, e)} onclick={() => tapCat(c.id)}><span>{#if c.id === 'you' && catSignal(c.id).amber}<span class="catic">{#if CATS_ICON[c.id].startsWith('svg:')}<CatIcon name={CATS_ICON[c.id].slice(4)} />{:else}<span class="ms" aria-hidden="true">{CATS_ICON[c.id]}</span>{/if}</span>{/if}{t.catName[c.id]}</span><span class="ms arr up" aria-hidden="true">expand_more</span></button>
      {:else}
        {@const sig = catSignal(c.id)}
        <!-- Chiusa, la stessa testata di una aperta, col riepilogo accanto (app-categorie-testate-06-11, scelta A di Franz 06/11
             «allinea anche da pwa»): prima era una riga come le sottosezioni e sembrava una voce dentro la categoria sopra. -->
        <button class="catlabel cathead shut" class:amber={sig.amber} aria-expanded="false" data-entra data-counter={c.id} onpointerdown={(e) => catDown(c.id, e)} onclick={() => tapCat(c.id)}>
          <span>{t.catName[c.id]}</span>
          <span class="catsig"><OneLine parts={sig.bits.map(b => ({ text: b.text, tone: b.red ? 'red' as const : b.mute ? 'mute' as const : undefined }))} /></span>
          <span class="ms arr" aria-hidden="true">expand_more</span>
        </button>
      {/if}
      {#if c.open}
        {#each live.slice(edgeAt(live) + 1).filter(k => k !== listSkip && catFor(k) === c.id) as k (k)}
          <div class="hsec" class:held={k === dragKey} data-entra data-vt={vt(k)} style:--vt={vt(k)}>{@render secOf(k)}</div>
        {/each}
        <!-- Con Sistema sul tabellone, Plugin e skill restano nella loro categoria, che si sposta come le altre (Franz 03/11 18:54,
             app-risorse-categoria-03-11). -->
        {#if c.id === 'tools' && up.includes('system')}<div class="hsec" data-entra data-vt={vt("plugins")} style:--vt={vt("plugins")}>{@render secPlugins()}</div>{/if}
        <!-- Le voci uscite da sole oggi, solo da guardare (app-pulizia-tocca-03-11, contratto 1.113). -->
        {#if c.id === 'you' && closedToday(st)}<ToccaClosed today={closedToday(st)!} entra />{/if}
      {/if}
    </div>
  {/each}
{/if}
  {#if footer && !part}<div class="footer" data-entra>{@render footer()}</div>{/if}
  {#if dragKey && dragGhost}
    <div class="dragg" data-testid="home-sezione-trascina" style:top="{dragY + dragGhost.shift}px" style:left="{dragGhost.left}px" style:width="{dragGhost.width}px"><span class="ic">{#if DRAG_SEC[dragKey].icon.startsWith('svg:')}<CatIcon name={DRAG_SEC[dragKey].icon.slice(4)} />{:else}<span class="ms" aria-hidden="true">{DRAG_SEC[dragKey].icon}</span>{/if}</span><b>{DRAG_SEC[dragKey].name}</b></div>
  {/if}
  {#if flyGhost}
    <div class="dragg dragfly" style:top="{flyGhost.top}px" style:left="{flyGhost.left}px" style:width="{flyGhost.width}px"><span class="ic">{#if DRAG_SEC[flyGhost.key].icon.startsWith('svg:')}<CatIcon name={DRAG_SEC[flyGhost.key].icon.slice(4)} />{:else}<span class="ms" aria-hidden="true">{DRAG_SEC[flyGhost.key].icon}</span>{/if}</span><b>{DRAG_SEC[flyGhost.key].name}</b></div>
  {/if}
</section>

<!-- «Chiuse · N» (ClosedSheet dell'app): una riga per sessione chiusa, «Riapri» la riapre e chiude il foglio. -->
<dialog bind:this={closedDlg} class="sheet" onclick={(e) => e.target === e.currentTarget && closedDlg?.close()}>
  <h2 class="sh">{t.closedCat(model.closed.length)}</h2>
  {#each model.closed as c (c.name)}
    <!-- Contratto 1.84 (B4): lo stato salvato alla chiusura, e «Riprendi» quando c'è l'id della conversazione. -->
    <!-- app-play-lettura-ovunque-27-11: esito e prossimo salvati col ▶ accanto, se vanno oltre una riga. -->
    <div class="crow"><Badge s={c} size={24} />
      <div class="ccol"><b>{c.name}</b>
        {#if c.closed?.outcome}<div class="cs"><LongText text={t.closeSavesOutcome(c.closed.outcome)} /></div>{/if}
        {#if c.closed?.next}<div class="cs"><LongText text={t.closeSavesNext(c.closed.next)} /></div>{/if}
        {#if c.closed?.dirty_n}<small class="warn">{t.closeDirty(c.closed.dirty_n, (c.closed.dirty ?? []).slice(0, 3).join(', '))}</small>{/if}
      </div>
      {#if onReopen}<button class="obtn" onclick={() => { closedDlg?.close(); onReopen(c.name) }}>{c.closed?.session_id ? t.resumeSaved : t.reopen}</button>{/if}</div>
  {/each}
</dialog>

{#snippet chipRow(s: Session, steps: string[], blocking: Set<string>, cards: Step[])}
        <div class="chips">
          {#each cards as c (c.wid + c.text)}<button class="chip" class:unblock={c.blocking} data-testid="prossimo-scheda" onclick={(e) => { e.stopPropagation(); onWait(c.wid!) }}>{#if c.blocking}<svg class="lock" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="var(--wait)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="11" x="3" y="11" rx="2" /><path d="M7 11V7a5 5 0 0 1 9.9-1" /></svg>{/if}{c.text}</button>{/each}
          {#each steps as step}{@const k = stepKey(s, step)}<button class="chip" class:unblock={blocking.has(step)} class:sent={sentSteps.has(k)} disabled={sentSteps.has(k)} aria-label={sentSteps.has(k) ? t.stepSent(step) : undefined} onclick={(e) => { e.stopPropagation(); sentSteps = new Set([...sentSteps, k]); onStep(s.name, step) }}>{#if sentSteps.has(k)}<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="var(--good)" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5" /></svg>{:else if blocking.has(step)}<svg class="lock" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="var(--wait)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="11" x="3" y="11" rx="2" /><path d="M7 11V7a5 5 0 0 1 9.9-1" /></svg>{/if}{step}</button>{/each}
        </div>
{/snippet}

<!-- app-home-affectui-15-12 (Agent Fleet): i sottoagenti della sessione sotto la sua card (SubagentsFold, la sezione del 23/11), fuori
     dalla card chiusa che ha l'altezza fissa; uno solo aperto per volta. -->
{#snippet fleetSubs(s: Session)}
  {#if s.subagents && s.subagents.n > 0}<div class="fleetsubs" data-testid="flotta-sottoagenti"><SubagentsFold subs={s.subagents} {now} onAll={onSubagents && st.ops?.includes('subagents') ? () => onSubagents!(s.name) : null} onViews={onAgents ? () => onAgents!(s.name) : null} isOpen={fleetOpen === s.name} onToggle={() => (fleetOpen = fleetOpen === s.name ? null : s.name)} /></div>{/if}
{/snippet}
{#snippet card(r: Row, group: Group, need: 'first' | 'on' | null = null)}
    {@const s = r.session}
    {@const x = text(r)}
    {@const open = expanded === s.name}
    {@const c = cleanupOf(s, canExit, st.ts)}
    {@const mine = placed?.inCards.get(s.name) ?? []}
    {@const svc = placedOut.inCards.get(s.name) ?? []}
    {@const rl = railOf(r)}
    <!-- app-attesa-dettagli-02-11: aperta, la scheda dice cosa si sceglie e cosa sta facendo; le statistiche vanno in fondo. -->
    {@const dt = detailOf(s, group, x.body)}
    {@const steps = x.steps.length ? x.steps : open ? dt.steps : []}
    <!-- Le sessioni compatte (app-sessioni-compatte-06-11, Franz 06/11 14:56, ibrido A+C): chiusa, la scheda ha la misura delle altre,
         col nome, il contesto, la prossima azione su una riga e il tasto della scelta; il tasto e la freccia la aprono ad accordion con
         tutto il testo per capire, leggere e fare la scelta. Il tocco sulla scheda apre la sessione. -->
    {@const verb = !open ? verbOf(r, group, c) : null}
    <div class="card r" class:shr={shareLabel(s.w7_share) != null || !!need} data-sess={s.name} data-vt={vt(`s-${s.name}`)} style:--vt={vt(`s-${s.name}`)} class:shut={!open && closing !== s.name && confirming !== s.name} class:armed={!!s.closing && closing !== s.name} class:lit={group === 'waiting'} class:waiting={group === 'waiting'} class:on={selected.includes(s.name)}
      role="button" tabindex="0" onclick={() => { if (longFired) { longFired = false; return } onPick(s.name) }} onkeydown={(e) => e.key === 'Enter' && onPick(s.name)}
      oncontextmenu={(e) => { e.preventDefault(); holdEnd(); openCtx(s.name, e.clientX, e.clientY) }} onpointerdown={(e) => holdStart(s.name, e)} onpointerup={holdEnd} onpointerleave={holdEnd} onpointercancel={holdEnd}>
      {#if ctx === s.name}
        <!-- app-menu-demo-coperto-07-12: il menu e il velo si attaccano alla pagina (portal). Dentro la riga, che ha content-visibility: auto
             (v3.css), il position: fixed si misurava dalla riga invece che dallo schermo e il disegno restava chiuso lì: il menu scendeva
             sotto la riga ed era coperto da quella dopo. -->
        <div class="ctxlayer" use:portal>
        <button class="scrim" aria-label={t.closeWord} onclick={(e) => { e.stopPropagation(); ctx = null }}></button>
        <div class="cmenu" role="menu" tabindex="-1" style="left:{at.x}px; top:{at.y}px" onclick={(e) => e.stopPropagation()} onkeydown={(e) => { if (e.key === 'Escape') ctx = null; e.stopPropagation() }}>
          <div class="ph"><Badge {s} size={20} /><b>{s.name}</b></div>
          <!-- Un menu solo, lo stesso della chat e della plancia (app-menu-sessione-03-11): voci e ordine da sessionMenu. -->
          {#each sessionMenu(s, st, mineOf(st, s.name), { canExit }) as i (i.kind)}
            {#if i.n != null}
              <button class="mi" role="menuitem" disabled={!onMine} onclick={() => { ctx = null; onMine?.(s.name, i.kind) }}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d={MENU_ICON[i.kind]} /></svg>
                <span><span class="mt">{t.smenuCount(t.smenuTitle[i.kind], i.n)}</span><span class="msub">{t.smenuSub[i.kind]}</span></span>
              </button>
            {:else if i.kind === 'follow'}
              <button class="mi" role="menuitem" onclick={() => { onSessionCmd(s.name, s.followed ? 'unfollow' : 'follow'); ctx = null }}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d={s.followed ? 'M8.7 3A6 6 0 0 1 18 8a21 21 0 0 0 .6 5M17 17H3s3-2 3-9a4.7 4.7 0 0 1 .3-1.7M10.3 21a1.9 1.9 0 0 0 3.4 0M2 2l20 20' : 'M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.9 1.9 0 0 0 3.4 0'} /></svg>
                <span><span class="mt">{s.followed ? t.unfollow : t.follow}</span><span class="msub">{s.followed ? t.unfollowSub : t.followSub}</span></span>
              </button>
            {:else if i.kind === 'fav' || i.kind === 'fav_parent'}
              <!-- app-preferiti-12-12: «Aggiungi ai preferiti» o «Togli», e la cartella madre come gruppo. -->
              {@const fm = favMenuOf(st, s)}
            {#if fm && i.kind === 'fav'}
              <button class="mi" role="menuitem" data-testid="menu-preferito" onclick={() => { ctx = null; if (fm.on) favs?.remove(fm.path, fm.name, false); else favs?.add(fm.path, false, fm.name) }}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d={MENU_ICON.fav} /></svg>
                <span><span class="mt">{fm.on ? t.favRemove : t.favAdd}</span><span class="msub">{fm.on ? t.favRemoveSub : t.favAddSub}</span></span>
              </button>
            {:else if fm?.parent && i.kind === 'fav_parent'}
              <button class="mi" role="menuitem" data-testid="menu-preferito-madre" onclick={() => { ctx = null; favs?.add(fm.parent!, true, fm.parentName) }}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d={MENU_ICON.fav_parent} /></svg>
                <span><span class="mt">{t.favAddParent(fm.parentName)}</span><span class="msub">{t.favAddParentSub}</span></span>
              </button>
            {/if}
            {:else if i.kind === 'ask_master'}
              <button class="mi" role="menuitem" onclick={() => { onSessionCmd(s.name, 'prompt', t.askMasterPrompt(s.name)); ctx = null }}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8M22 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8" /></svg>
                <span><span class="mt">{t.askMaster}</span><span class="msub">{t.askMasterSub}</span></span>
              </button>
            {:else if i.kind === 'open_in_claude'}
              <a class="mi" role="menuitem" href={s.link} target="_blank" rel="noopener" onclick={() => (ctx = null)}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d="M15 3h6v6M10 14 21 3M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6" /></svg>
                <span><span class="mt">{t.openInClaude}</span><span class="msub">{t.openInClaudeSub}</span></span>
              </a>
            {:else if i.kind === 'exit' && closeSave && !s.master && s.name !== MASTER && closeOk(s)}
              <!-- app-chiudi-senza-salvare-07-12 (Franz 07/12 12:16): dove il salvataggio c'è, «Salva e chiudi» è una voce a un tocco; «Chiudi senza
                   salvare», che può far perdere dati, è il rosso da tenere premuto in fondo, con l'Annulla di 5 s. -->
              <button class="mi" role="menuitem" data-testid="menu-salva-e-chiudi" onclick={() => { ctx = null; onClose(s.name, true) }}>
                <svg viewBox="0 0 24 24" width="22" height="22"><path d={HOLD_ICON.power} /></svg>
                <span><span class="mt">{t.closeSave}</span><span class="msub">{t.menuSaveSub}</span></span>
              </button>
            {/if}
          {/each}
          <!-- app-tieni-premuto-28-11: in fondo i tasti da tenere premuto, gli stessi del ⋮ della sessione (Header.svelte): ripartire 1 s,
               chiudere 1,2 s, che salva e chiude dove si può; con Franz al PC su questa sessione il motivo al posto del tasto. -->
          {#if (menuHas(s, 'restart_clean') && onRestart) || menuHas(s, 'exit')}
            <div class="holds">
              {#if menuHas(s, 'restart_clean') && onRestart}<HoldButton tone="ink" ms={holdMs('riparti')} icon={MENU_ICON.restart_clean} label={t.holdRestart} said={t.holdSaidRestart(s.name)} testid="tieni-ripartire" onDone={() => { ctx = null; onRestart?.(s.name) }} />{/if}
              {#if menuHas(s, 'exit')}
                {#if closeOk(s) && closeSave && !s.master && s.name !== MASTER}<HoldButton tone="red" ms={holdMs('chiudi')} icon={HOLD_ICON.logout} label={t.holdCloseNoSave} said={t.undoClose(s.name)} testid="tieni-chiudere-senza-salvare" onDone={() => { ctx = null; const n = s.name; later(t.undoClose(n), () => onClose(n, false)) }} />
                {:else if closeOk(s)}<HoldButton tone="red" ms={holdMs('chiudi')} icon={HOLD_ICON.power} label={t.holdClose} said={t.holdSaidClose(s.name)} testid="tieni-chiudere" onDone={() => { ctx = null; onClose(s.name, false) }} />
                {:else}<div class="ck-attached" data-testid="close-blocked"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="12" rx="2" /><path d="M8 20h8M12 16v4" /></svg><span><b>{t.closeBlockedAttached}</b><small>{t.closeBlockedLine}</small></span></div>{/if}
              {/if}
            </div>
          {/if}
        </div>
        </div>
      {/if}
      <!-- Il binario (stile «Studio e Diretta», 30/10): il glifo dello stato e, sotto, da quanto aspetta o lavora, o l'ora. -->
      <span class="rail">{#if s.favicon && favicons.get(s.favicon)}<SiteAvatar url={favicons.get(s.favicon)!} ring={ringOf(rl.kind)} busy={rl.kind === 'busy'} label={`${s.name}, ${t.states[s.state]}`} />{:else}<StateGlyph kind={rl.kind} ctx={s.context} square={square(s)} label={t.states[s.state]} />{/if}{#if rl.text}<b class="rt {rl.kind}">{#if rl.kind === 'busy'}{#each [...rl.text] as ch, i (i)}<span class="wv" style:animation-delay="{i * 70}ms">{ch}</span>{/each}{:else}{rl.text}{/if}</b>{/if}</span>
      <div class="cnt">
      <div class="top">
        <!-- Il colore che dai alla sessione, piccolo accanto al nome; il segno della modalità dei permessi dopo il nome, solo
             se diverso dal solito (mockup del 14/10, schermata 2). -->
        <span class="nm">{#if idColor(s) && !(s.favicon && favicons.get(s.favicon))}<i class="idc" class:sq={square(s)} style:background={idColor(s)}></i>{/if}<span class="name">{s.name}</span><PermGlyph g={homeGlyph(s)} /></span>
        {#if s.duplicate_of}<span class="dup">{t.cleanupDupTag.toUpperCase()}</span>{/if}
        <!-- Contratto 1.177 (design §6): la sessione di una cartella condivisa porta il nome dell'accesso, in lilla. -->
        {#if s.guest}<span class="dup guest">{s.guest.toUpperCase()}</span>{/if}
        <!-- La quota 5h sta una volta sola, nel tabellone; qui il contesto e l'ora dell'ultimo rosso di oggi. -->
        {#if s.context != null && (group === 'waiting' || group === 'working')}<span class="mono">{t.ctx(s.context)}</span>{/if}
        {#if group !== 'waiting' && lastRed.get(s.name)}<span class="redtag"><StateGlyph kind="red" size={14} />{hhmm(lastRed.get(s.name)!)}</span>{/if}
        {#if part === 'sessions'}<button class="apri" onclick={(e) => { e.stopPropagation(); onPick(s.name) }}>{t.deskOpen}</button>{/if}
        {#if verb}<button class="verb" class:wait={group === 'waiting'} data-testid="scheda-scelta" onclick={(e) => { e.stopPropagation(); expanded = s.name }}>{verb}</button>{/if}
        <!-- app-riall-3-doppioni-16-11 (direzione A): quello che la sessione aspetta sta in «Per te»; la scheda lo dice e porta lì. -->
        <!-- Compatta, la mano di «Per te» col numero: il nome della sessione resta intero. -->
        {#if unified && (perTeBySession[s.name] ?? 0) > 0}<button class="verb wait ptn" data-testid="scheda-per-te" aria-label="{t.forYou} {perTeBySession[s.name]}" title="{t.forYou} {perTeBySession[s.name]}" onclick={(e) => { e.stopPropagation(); onPick(s.name) }}><CatIcon name="hand" size={17} />{perTeBySession[s.name]}</button>{/if}
        <button class="chev" aria-label={open ? t.close : t.open} onclick={(e) => { e.stopPropagation(); expanded = open ? null : s.name }}>
          <svg viewBox="0 0 24 24" width="22" height="22"><path d={open ? 'M7 14l5-5 5 5' : 'M7 10l5 5 5-5'} fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
        </button>
      </div>
      <!-- app-home-affectui-15-12 (Agent Fleet): la barra del ramo, la quota della settimana usata dalla sessione e dai suoi sottoagenti
           (contratto 1.178) sulla settimana dell'account, si riempie una volta; a destra i punti. -->
      <!-- «Serve te» (Franz 16/12): il segno «Needs you» apre la riga della barra, così il nome in testa resta intero anche sul telefono. -->
      {#if shareLabel(s.w7_share) || need}<span class="shrow">{#if need}<span class="dup need" class:first={need === 'first'} use:orlo data-testid="scheda-needs-you">{t.blockedNeedsYou.toUpperCase()}</span>{/if}{#if shareLabel(s.w7_share)}{@const f = shareFill(s.w7_share, st.quota[s.account]?.w7) * 100}<span class="shbar" aria-hidden="true"><i use:riempi={f} style="width:{f}%"></i></span><span class="share mono" data-testid="flotta-quota">{shareLabel(s.w7_share)}</span>{/if}</span>{/if}
      <!-- Le tappe della prova stanno nella scheda aperta, sotto il compito che verificano (app-scheda-sessione-a-26-11). -->
      <!-- app-scheda-sessione-semplice-19-11: i blocchi della scheda, gli stessi chiusa e aperta; aperta li mette nell'ordine della K. -->
      {#snippet okDoneB()}
      {#if open && !unified && group === 'waiting' && !s.question}
        {@const d = doneOf(s)}
        {@const ok = okOf(s)}
        {@const wp = wPicked[wKey(s)]}
        <!-- Contratto 1.80: una ferma si chiude da qui col tasto «Fatto»; la scadenza di un needs-you accanto. Una voce dal «!» di
             «Prossimi:» ha «Ok», che la manda alla sessione (Franz 02/11 11:03). -->
        {#if ok}<div class="oks"><div class="ok"><span class="okt mono2"></span><button class={s.name === primary ? 'approve mini' : 'tonal mini'} class:done={wp === 'ok'} disabled={!!wp} onclick={(e) => { e.stopPropagation(); wAct(s, 'ok', () => onOk(s.name, ok)) }}>{#if wp === 'ok'}✓ {/if}{t.attentionOk}</button></div></div>
        {:else if d}<div class="oks"><div class="ok"><span class="okt mono2">{s.needs_you?.expires_at ? expiryText(s.needs_you.expires_at) : ''}</span><button class={s.name === primary && !s.needs_you?.until ? 'approve mini' : 'tonal mini'} class:done={wp === 'done'} disabled={!!wp} onclick={(e) => { e.stopPropagation(); wAct(s, 'done', () => onDone(d)) }}>{#if wp === 'done'}✓ {/if}{t.attentionDone}</button></div></div>{/if}
      {/if}
      {/snippet}
      {#snippet approvalsB()}
      {#if open && !unified && r.approvals.length}
        <!-- Franz 23/10 19:34: gli ok del registro che questa sessione chiede, ognuno col suo Approva, qui e non in schede a parte. -->
        <div class="oks">
          {#each r.approvals as a (a.task)}
            {#if choiceCard(a)}<SceltaCards ids={[a.wid]} flat />{:else}
            <div class="ok" class:wrap={choices(a).length > 0}>
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="var(--advice)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3.85 8.62a4 4 0 0 1 4.78-4.77 4 4 0 0 1 6.74 0 4 4 0 0 1 4.78 4.78 4 4 0 0 1 0 6.74 4 4 0 0 1-4.77 4.78 4 4 0 0 1-6.75 0 4 4 0 0 1-4.78-4.77 4 4 0 0 1 0-6.76M9 12l2 2 4-4" /></svg>
              <span class="okt">{a.title}</span>
              {#if a.deploy}<span class="dup">{t.approvalProd.toUpperCase()}</span>{/if}
              {@render okButtons(a, false)}
            </div>
            <OkInfo {a} />
            {#if onApprovalClose}<button class="superata" data-testid="carta-superata" onclick={(e) => { e.stopPropagation(); onApprovalClose?.(a.task) }}>{t.approvalSuperseded}</button>{/if}
            {/if}
          {/each}
        </div>
      {/if}
      {/snippet}
      {#snippet headsB()}
      {#if open && onSessionCmd}<HeadsUpNote {s} {now} onPropose={(text) => onSessionCmd(s.name, 'prompt', text)} />{/if}
      {/snippet}
      {#snippet mineB()}
      {#if open && mine.length}
        <!-- Strada B (Franz 23/10 23:08): i lavori di questa sessione che aspettano te, qui come gli ok. -->
        <div class="oks">
          {#each mine as w, i (`w-${i}`)}
            <div class="ok">
              <WorkBadge kind={w.kind} bare />
              <span class="okt col"><b>{fyShort(w)}</b><small class="mono2">{w.kind === 'outside' ? t.lavoriYou(w.at ? hhmm(w.at) : null) : t.lavoriCanStart}</small></span>
              {#if w.kind === 'outside'}<button class="approve mini" onclick={(e) => { e.stopPropagation(); fyAct(w) }}>{t.agendaDone}</button>
              {:else}<button class="tonal mini" onclick={(e) => { e.stopPropagation(); fyAct(w) }}>{t.lavoriStart}</button>{/if}
            </div>
          {/each}
        </div>
      {/if}
      {/snippet}
      {#snippet svcB()}
      {#if open && svc.length}
        <!-- Franz 24/10 00:46: un suggerimento che riguarda questa sessione (il contesto alto) sta qui, con il suo tasto tonale. -->
        <div class="oks">
          {#each svc as r, i (`svc-${i}`)}
            {@const x = serviceText(r)}
            <div class="ok">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="var(--wait)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d={CAT_ICON.fix} /></svg>
              <!-- app-play-lettura-ovunque-27-11: il dettaglio del suggerimento col ▶ accanto, se va oltre una riga. -->
              <div class="okt col"><b>{x.title}</b>{#if x.detail}<div class="mono2"><LongText text={x.detail} /></div>{/if}</div>
              <button class="tonal mini" onclick={(e) => { e.stopPropagation(); onService(r) }}>{x.action}</button>
            </div>
          {/each}
        </div>
      {/if}
      {/snippet}
      {#snippet optionsB()}
      {#if open && !unified && group === 'waiting' && s.question}
        <Options q={s.question} onAnswer={(n) => onAnswer(s.name, n)} firstFilled={s.name === primary} tonal="color-mix(in srgb, var(--primary) 12%, var(--surface))" />
      {/if}
      {/snippet}
      {#snippet cleanB()}
      {#if c && (open || closing === s.name || confirming === s.name)}
        <div class="clean">
          <!-- Chi ha finito o è un doppione resta qui e dice di essere aperta (Franz, 06/10 10:57). -->
          <span>{#if s.attached}{t.cleanupAttached}{:else}<b class="alive">● {t.cleanupOpen}</b> · {c.kind === 'duplicate' ? t.cleanupDuplicate(c.of ?? '') : s.outcome?.at ? t.cleanupFinishedAt(new Date(s.outcome.at * 1000).toLocaleTimeString(locale, { hour: '2-digit', minute: '2-digit' })) : t.cleanupFinished}{/if}</span>
          {#if closing !== s.name && c.canClose && confirming !== s.name}
            <button class="close" onclick={(e) => { e.stopPropagation(); confirming = s.name }}>
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="var(--b-alert)" stroke-width="2" stroke-linecap="round"><path d="M12 2v10M18.4 6.6a9 9 0 1 1-12.8 0" /></svg>{t.cleanupCloseShort}
            </button>
          {/if}
        </div>
        <!-- Su una riga sua (Franz, 27/10 13:23): accanto, col nome lungo, lasciava allo stato due-tre lettere per riga. -->
        {#if closing === s.name}
          <div class="clean"><span class="closing" role="status"><i class="spin" aria-hidden="true"></i>{t.splashClosing(s.name)}</span></div>
        {/if}
        <!-- La conferma sta nella card, senza finestre (Franz, 06/10 12:40): il secondo tocco, col nome, chiude. -->
        {#if c.canClose && confirming === s.name}
          <div class="ckbox" role="group" aria-label={t.closeTitle(s.name)}>
            {@render closeAsk(s)}
          </div>
        {/if}
      {/if}
      {#if closing === s.name && !c}
        <div class="clean"><span class="closing" role="status"><i class="spin" aria-hidden="true"></i>{t.splashClosing(s.name)}</span></div>
      {/if}
      <!-- Il Chiudi dà sempre un esito (Franz, 04/11): rifiutata, la card dice perché finché non tocchi «Va bene». -->
      {#if closeRefused?.name === s.name && nowAsk === s.name && closeNow}
        <div class="ckbox" role="group" aria-label={t.closeNowAsk(s.name)} data-testid="chiudi-subito-conferma">
          <span><b>{t.closeNowAsk(s.name)}</b> {t.closeNowWhat}</span>
          <div class="ck-keys"><div class="ck-pair">
            <button class="ck" onclick={(e) => { e.stopPropagation(); nowAsk = null }}>{t.closeForceCancel}</button>
            <button class="ck red" data-testid="chiudi-subito-si" onclick={(e) => { e.stopPropagation(); nowAsk = null; closeNow(s.name) }}>{t.closeNow}</button>
          </div></div>
        </div>
      {:else if closeRefused?.name === s.name && forceAsk === s.name && onCloseArm}
        <div class="ckbox" role="group" aria-label={t.closeForceAsk(s.name)}>
          <span>{t.closeForceWhat}</span>
          <div class="ck-keys"><div class="ck-pair">
            <button class="ck" onclick={(e) => { e.stopPropagation(); forceAsk = null }}>{t.closeForceCancel}</button>
            <button class="ck red" onclick={(e) => { e.stopPropagation(); forceAsk = null; onCloseArm(s.name, 'force') }}>{t.closeForce}</button>
          </div></div>
        </div>
      {:else if closeRefused?.name === s.name}
        <!-- app-play-lettura-ovunque-27-11: il perché del rifiuto col ▶ accanto, se va oltre una riga; si legge il perché. -->
        <div class="ckbox" role="status"><div class="refused"><LongText text={closeRefused.why}>{#snippet body()}<b>{t.splashRefused(s.name)}</b> · {closeRefused?.why}{/snippet}</LongText></div>
          <div class="ck-keys">
            {#if closeRefused.armable && onCloseArm}
              <button class="ck main" onclick={(e) => { e.stopPropagation(); onCloseArm(s.name, 'after') }}>{t.closeAfter}</button>
              <div class="ck-pair">
                <button class="ck" onclick={(e) => { e.stopPropagation(); onCloseSeen() }}>{t.closeKeep}</button>
                <button class="ck red" onclick={(e) => { e.stopPropagation(); forceAsk = s.name }}>{t.closeForce}</button>
              </div>
              {#if nowOk === s.name}<button class="ck red" data-testid="chiudi-subito" onclick={(e) => { e.stopPropagation(); nowAsk = s.name }}>{t.closeNow}</button>{/if}
            {:else}<button class="ck main" onclick={(e) => { e.stopPropagation(); onCloseSeen() }}>{t.splashRefusedOk}</button>{/if}
          </div></div>
      {/if}
      <!-- Contratto 1.120: armata dal relay, la card lo dice finché non si chiude. -->
      {#if s.closing && closing !== s.name}
        <div class="clean"><span class="closing" role="status">{#if s.closing.mode !== 'after'}<i class="spin" aria-hidden="true"></i>{/if}{s.closing.mode === 'force' ? t.closingForce : s.closing.mode === 'save' ? t.closingSave : s.closing.mode === 'exit' ? t.closingExit : t.closingAfter}</span></div>
      {/if}
      {#if confirming === s.name && !c?.canClose}
        <div class="ckbox" role="group" aria-label={t.closeTitle(s.name)}>
          {@render closeAsk(s)}
        </div>
      {/if}
      {/snippet}
      {#if perTeReplies[s.name]?.length}{@const rv = perTeReplies[s.name]}
        <!-- Franz 16/12 (revisione di «Ti aspetta»): la domanda una volta sola, in una riga al posto del sottotitolo: la mano di «Per te»,
             la domanda con l'ellissi, «Rispondi» che apre la sua scheda; l'accento ambra a filo sinistro. Più domande: «+N». -->
        <div class="rline" data-testid="scheda-reply-riga" in:fly={{ y: 4, duration: reducedMotion() ? 0 : 180, easing: cubicOut }}>
          <span class="rh" aria-hidden="true"><CatIcon name="hand" size={15} /></span><span class="rq">{rv[0].title}</span>{#if rv.length > 1}<span class="rn">+{rv.length - 1}</span>{/if}
          <button class="rgo" data-testid="scheda-reply" onclick={(e) => { e.stopPropagation(); onWait(rv[0].key) }}>{t.cmpReply}</button>
        </div>
      {:else if group === 'working' && !open && s.tool}
        <!-- Chiusa, una sessione al lavoro è una riga: lo strumento, da quanto dura il turno, il contesto (app-home-riordino-29-10). -->
        {@const [tool, ...rest] = s.tool.split(' ')}
        <p class="meta mono2"><span class="tool">{tool}</span>{rest.join(' ')}</p>
      {:else if x.body && !open}{@const old = staleHours(r, now)}<p class="body" class:full={open} class:one={!open} class:strong={group === 'waiting' || open} class:stale={old != null}>{#if !open && !unified && (todo[s.name]?.d || todo[s.name]?.v)}<span class="tdchips">{#if todo[s.name].d}<span class="tdc w">{t.todoChips.d(todo[s.name].d)}</span>{/if}{#if todo[s.name].v}<span class="tdc">{t.todoChips.v(todo[s.name].v)}</span>{/if}</span>{/if}{x.body}{#if old != null}<span class="ago">{t.staleAgo(old)}</span>{/if}</p>{/if}
      {#if !open}
        {@render cleanB()}
      {:else}
        <!-- La forma K (Franz 19/11 18:42): dall'alto in ordine di tempo, come la chat; il tasto pieno in fondo, sotto il pollice. La
             giornata a fasce e l'attività per ora sono andate in Utilizzo, i token per turno e la parte di oggi del contesto nelle quote. -->
        <!-- app-scheda-sessione-a-26-11 (proposta A approvata da Franz il 26/11): sotto la testa una riga di stato; poi sezioni a tutta
             larghezza con una piccola etichetta (Prima e Risultati se ci sono, Ora, In verifica, Tocca a te), senza la colonna delle
             etichette né il filo in alto; in fondo il contesto come barra sottile e Chiudi. -->
        {@const kb = works ? null : kBefore(turnsOf(kpiData, s.name), kAll === s.name)}
        {@const kres = works ? null : kResultsOf(resultsOf(kpiData, s.name), kResAll === s.name)}
        <!-- app-lavori-per-aree-27-12: Ora dice il lavoro in corso della vista «Lavori» e i prossimi due; senza, il compito del registro come prima. -->
        {@const wh = works && worksOf(s.name) ? worksHead(worksOf(s.name)!, 2) : null}
        {@const kt = wh?.now ? (st.commitments?.find(cm => cm.task === wh.now!.id) ?? { task: wh.now.id, short: wh.now.short, title: wh.now.short, session: s.name, state: 'running' } as Commitment) : kTask(st.commitments, s.name)}
        {@const kn = kNext(kt, unified ? [] : steps, st.commitments, s.name)}
        {@const kRest = unified ? [] : steps.filter(y => y.trim() !== kn)}
        {@const kCards = unified ? [] : x.cards}
        {@const waitsHere = group === 'waiting' || r.approvals.length > 0 || mine.length > 0}
        {@const pv = s.steps?.items?.length ? s.steps : null}
        {@const pvHere = !!pv && !!kt && pv.task === kt.task}
        {@const pvTitle = pv ? (st.commitments?.find(cm => cm.task === pv.task)?.short ?? pv.task) : ''}
        {@const nowAt = dt.saidAt ?? s.outcome?.at ?? null}
        <p class="kst" data-testid="scheda-stato">{#if s.attached}{t.cleanupAttached}{:else}<b class="alive">● {t.cleanupOpen}</b>{/if}{#each [c ? (c.kind === 'duplicate' ? t.cleanupDuplicate(c.of ?? '') : s.outcome?.at ? t.cleanupFinishedAt(hhmm(s.outcome.at)) : t.cleanupFinished) : group === 'working' ? t.states.busy : group === 'waiting' ? t.kStateWaiting : t.kStillSince(hhmm(s.since)), s.model?.label && s.effort ? `${s.model.label} ${s.effort}` : (s.model?.label ?? s.effort), s.account].filter(Boolean) as bit}<span>{' · '}{bit}</span>{/each}</p>
        <div class="k ka" data-testid="scheda-k">
          {#if kb}
            <section class="kg ksec past" data-testid="k-prima"><h4>{t.kBefore}<small>{t.kTurnsToday(kb.total, kb.minutes)}</small></h4>
              {#if kb.hidden}<button class="kmore" data-testid="k-altri-turni" onclick={(e) => { e.stopPropagation(); kAll = s.name }}>{t.kMoreTurns(kb.hidden)}</button>{/if}
              {#each kb.turns as tu (tu.start)}
                <button class="kr tap" onclick={(e) => { e.stopPropagation(); if (tu.entry && onJump) onJump(s.name, tu.entry); else onPick(s.name) }}>
                  <span class="kl mono2">{hhmm(tu.start)}</span>
                  <span class="kx one"><svg class="ki" class:bad={!tu.ok} viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d={tu.ok ? 'M20 6 9 17l-5-5' : 'M18 6 6 18M6 6l12 12'} /></svg><span class:none={!tu.text}>{tu.text ?? (tu.ok ? t.kTurnOk : t.kTurnFailed)}</span></span>
                  <span class="kd mono2">{t.kMinutes(tu.minutes)}</span>
                </button>
              {/each}
            </section>
          {/if}
          {#if kres}
            <!-- Contratto 1.156: i risultati di oggi, il più nuovo per primo; un link si apre fuori, un file sulla sua voce della chat. -->
            <section class="kg ksec res" data-testid="k-risultati"><h4>{t.kResults}<small>{t.kResultsToday(kres.total)}</small></h4>
              <div class="kres">
                {#each kres.shown as rr, j (j)}
                  {#if rr.url}<a class="kpill" href={rr.url} target="_blank" rel="noopener noreferrer" onclick={(e) => e.stopPropagation()}><svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true"><path d={K_RES_ICON[rr.kind]} /></svg><span>{rr.label}</span></a>
                  {:else}<button class="kpill" onclick={(e) => { e.stopPropagation(); if (rr.entry && onJump) onJump(s.name, rr.entry); else onPick(s.name) }}><svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true"><path d={K_RES_ICON[rr.kind]} /></svg><span>{rr.label}</span></button>{/if}
                {/each}
                {#if kres.hidden}<button class="kmore" data-testid="k-altri-risultati" onclick={(e) => { e.stopPropagation(); kResAll = s.name }}>{t.kMoreResults(kres.hidden)}</button>{/if}
              </div>
            </section>
          {/if}
          <!-- Ora solo se ha qualcosa da dire: una sessione che aspetta senza compito ha tutto in «Tocca a te». -->
          {#if kt || wh?.next.length || s.goal?.text || dt.doing || (x.body && group !== 'waiting') || dt.said || pvHere}
          <section class="kg ksec now" data-testid="k-adesso"><h4>{t.kNow}{#if wh?.now?.since}<small class="kat mono2">{daQuando(wh.now.since, now)}</small>{:else if nowAt}<small class="kat mono2">{hhmm(nowAt)}</small>{/if}</h4>
            <!-- app-play-lettura-ovunque-27-11: obiettivo, cosa sta facendo, ultima riga, ultimo messaggio, prossimo e la domanda di «Tocca a
                 te» col ▶ accanto, se vanno oltre una riga. «Obiettivo:» resta scritto, si legge l'obiettivo. -->
            {#if kt}<div class="ktk"><b>{kt.short ?? kt.task}</b><span class:paused={!!kt.paused} class:calm={!kt.paused && pvHere} data-testid="k-stato-compito">{kt.paused ? t.kTaskPaused : pvHere ? t.kTaskTesting : t.kTaskRunning}</span></div>{#if s.goal?.text}<div class="kgoal"><LongText text={s.goal.text}>{#snippet body()}{t.goal}: {s.goal?.text}{/snippet}</LongText></div>{/if}
            {:else if s.goal?.text}<div class="ktk"><div class="kgt"><LongText text={s.goal.text} /></div></div>{/if}
            {#if wh?.next.length}<p class="kthen" data-testid="k-poi">{t.worksThen} {#each wh.next as w, i (w.id)}{#if i}{', '}{/if}<em>{w.short}</em>{/each}</p>{/if}
            {#if dt.doing}<div class="kline mono2" data-testid="scheda-sta-facendo"><LongText text={dt.doing} /></div>{/if}
            {#if x.body && group !== 'waiting'}{@const old = staleHours(r, now)}{@const xb = x.body}
              {#snippet staleBody()}{xb} <span class="ago">{t.staleAgo(old!)}</span>{/snippet}
              <div class="kline" class:stale={old != null}><LongText text={xb} body={old != null ? staleBody : null} /></div>{/if}
            {#if dt.said}<div class="kline" data-testid="scheda-ultimo-messaggio"><LongText text={dt.said.replace(/\*\*|__|`/g, '')} /></div>{/if}
            {#if pv && pvHere}<StepBar steps={pv} />{/if}
            {@render svcB()}
            {@render headsB()}
          </section>
          {:else}{@render svcB()}{@render headsB()}{/if}
          {#if pv && !pvHere}
            <section class="kg ksec" data-testid="k-verifica"><h4>{t.kVerify}</h4><div class="ktk"><b>{pvTitle}</b></div><StepBar steps={pv} /></section>
          {/if}
          {#if works && s.works_rev}<LavoriBrevi run={works.run} session={s.name} rev={s.works_rev} {now} still={!going(sessione(s, now))} onOpen={(a) => works.open(s.name, a)} />{/if}
          {#if kn || waitsHere || kRest.length || kCards.length || (!unified && sessionTodo && (todo[s.name]?.d || todo[s.name]?.v))}
            <section class="kg ksec you" data-testid="k-prossimo"><h4>{t.kYourTurn}</h4>
              {#if kn}<div class="kline strong"><LongText text={kn} /></div>{/if}
              {#if kRest.length || kCards.length}{@render chipRow(s, kRest, x.blocking, kCards)}{/if}
        {#if open && !unified && sessionTodo && (todo[s.name]?.d || todo[s.name]?.v)}<div class="tdbody" role="presentation" onclick={(e) => e.stopPropagation()}>{@render sessionTodo(s.name)}</div>{/if}
              {#if waitsHere}
                <div class="kr kw"><span class="kl">{t.kWaits}</span><div class="kx">
                  {#if group === 'waiting' && x.body}<div class="body full strong"><LongText text={x.body} /></div>{/if}
                {#if open && group === 'waiting' && askedFor(s)}{@const a = askedFor(s)!}<p class="asked mono2">{a.task ? t.askedForTask(a.from, a.task) : t.askedFor(a.from)}</p>{/if}
                  {@render okDoneB()}{@render approvalsB()}{@render mineB()}{@render optionsB()}
                </div></div>
              {/if}
            </section>
          {/if}
          <div class="kfoot">
            {#if s.context != null}<div class="kfctx"><span class="kfl mono2">{t.kContext} {s.context}%</span><span class="kbar" data-kpi="kpi-5"><span use:riempi={Math.min(100, s.context)} style="width:{Math.min(100, s.context)}%;background:{ctxTone(s.context)}"></span></span></div>{:else}<span class="kfctx"></span>{/if}
            {#if dupOn(s)}
              {#if dupAsk !== s.name}<button class="close" data-testid="chiudi-doppione" onclick={(e) => { e.stopPropagation(); dupAsk = s.name }}><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="var(--b-alert)" stroke-width="2" stroke-linecap="round"><path d="M12 2v10M18.4 6.6a9 9 0 1 1-12.8 0" /></svg>{t.dupClose}</button>{/if}
            {:else if c && closing !== s.name && c.canClose && confirming !== s.name}
              <button class="close" onclick={(e) => { e.stopPropagation(); confirming = s.name }}><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="var(--b-alert)" stroke-width="2" stroke-linecap="round"><path d="M12 2v10M18.4 6.6a9 9 0 1 1-12.8 0" /></svg>{t.cleanupCloseShort}</button>
            {/if}
          </div>
          {#if dupOn(s) && dupAsk === s.name}
            <div class="ckbox" role="group" aria-label={t.dupCloseAsk(s.name)} data-testid="doppione-conferma">
              <span class="dupq">{t.dupCloseAsk(s.name)}</span>
              <span>{t.dupCloseWhat(s.duplicate_of ?? '')}</span>
              <div class="ck-keys"><div class="ck-pair">
                <button class="ck" onclick={(e) => { e.stopPropagation(); dupAsk = null }}>{t.closeKeep}</button>
                <button class="ck red" data-testid="chiudi-doppione-si" onclick={(e) => { e.stopPropagation(); dupAsk = null; closeDup?.(s.name) }}>{t.dupClose}</button>
              </div></div>
            </div>
          {/if}
          {#if closing === s.name}<div class="clean"><span class="closing" role="status"><i class="spin" aria-hidden="true"></i>{t.splashClosing(s.name)}</span></div>{/if}
        </div>
      {/if}
      </div>
    </div>
{/snippet}

{#snippet workCard(r: LavoriRow, i: number, filled: boolean)}
    {@const k = workKey(r, i)}
    {@const openW = openWork === k}
    {@const ds = lavoriDetails(r)}
    <div class="card" class:waiting={r.kind === 'ok'}>
      <div class="top">
        <WorkBadge kind={r.kind} shape={r.agenda ? mark(r.agenda.scope) : 'none'} />
        <span class="nm"><span class="name">{fyShort(r)}</span></span>
        {#if fyMeta(r)}<span class="mono fymeta" use:metaRoom>{fyMeta(r)}</span>{/if}
        <button class="chev" aria-label={openW ? t.close : t.open} onclick={() => (openWork = openW ? null : k)}>
          <svg viewBox="0 0 24 24" width="22" height="22"><path d={openW ? 'M7 14l5-5 5 5' : 'M7 10l5 5 5-5'} fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg>
        </button>
      </div>
      {#if choiceCard(r.approval)}<SceltaCards ids={[r.approval.wid]} flat />{:else}
      <!-- Franz 24/10 09:22: per una scelta la domanda intera, sempre. -->
      <p class="body" class:full={openW || (!!r.approval && choices(r.approval).length > 0)}>{r.title}</p>
      {#if r.approval}<OkInfo a={r.approval} />{/if}
      {#if openW && ds.length}
        <div class="kv wkv">{#each ds as d (d.kind)}<span>{t.lavoriDetail[d.kind]}</span><span>{d.kind === 'asked_at' ? hhmm(Number(d.value)) : d.value}</span>{/each}</div>
      {/if}
      {#if r.approval && sentOk[r.approval.task]}<div class="oksent" in:fade={{ duration: 150 }}><Check inline />{sentOk[r.approval.task]}</div>
      {:else}<div class="oks"><div class="ok" class:stack={!!r.approval && choices(r.approval).length > 0}>
        <span class="okt mono2">{fySub(r) ?? ''}</span>
        {#if r.kind === 'ok'}{#if r.approval}{@render okButtons(r.approval, filled)}{/if}
        {:else}<button class="tonal mini" class:done={!!fyPicked[workKey(r, i)]} disabled={!!fyPicked[workKey(r, i)]} onclick={() => fyTap(r, workKey(r, i))}>{#if fyPicked[workKey(r, i)]}✓ {/if}{r.kind === 'outside' ? t.agendaDone : t.lavoriStart}</button>{/if}
      </div></div>{/if}
      {/if}
    </div>
{/snippet}

<!-- La scheda Stanotte con lavori in coda (mockup approvato l'08/10 alle 20:43): quello in corso per primo, poi l'ultima notte. -->
{#snippet tonight(r: ForYouRow)}
    <div class="card svc">
      <div class="top">
        <svg width="24" height="24" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="12" fill="var(--b-track)" /><g transform="translate(4.8 4.8) scale(0.6)" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d={CAT_ICON.night} /></g></svg>
        <span class="nm"><span class="name">{t.catNight}</span></span>
        <span class="mono">{t.tonightMeta(tonightCard.running, tonightCard.queued)}</span>
      </div>
      <p class="body">{tonightCard.items.length ? t.tonightTitle(tonightCard.items.length) : t.fyNightEmptyShort}</p>
      {#each tonightCard.items as it, k (it.id)}
        <i class="oline"></i>
        <div class="tjob">
          <span class="tn" class:run={it.runningMin != null}>{#if it.runningMin != null}<svg viewBox="0 0 24 24" width="16" height="16"><path d="M8 5.5v13l10.5-6.5z" fill="currentColor" /></svg>{:else}{k + 1}{/if}</span>
          <span class="otext"><b>{it.name}</b><small class="two">{it.prompt}</small></span>
          <span class="ttag" class:run={it.runningMin != null}>{it.runningMin != null ? t.tonightRunning(it.runningMin) : t.tonightQueued}</span>
        </div>
      {/each}
      {#if lastNight}
        <i class="oline"></i>
        <div class="tlast">
          <small>{t.tonightLast(Number(lastNight.dayBefore.slice(8)), Number(lastNight.day.slice(8)))}</small>
          {#if lastNight.counts.done}<small style:color="var(--good)">{t.nightDone(lastNight.counts.done)}</small>{/if}
          {#if lastNight.counts.stopped}<small style:color="var(--gone-dim)">{t.nightStopped(lastNight.counts.stopped)}</small>{/if}
          <span class="sp"></span>
          <button class="olink" onclick={onNight}>{t.tonightReport}</button>
        </div>
      {/if}
      <div class="oks"><div class="ok"><span class="okt mono2">{tonightCard.items.length ? t.tonightSub(tonightCard.running, tonightCard.queued) : t.tonightEmptySub}</span><button class="tonal mini" onclick={() => onService(r)}>{t.fyAdd}</button></div></div>
    </div>
{/snippet}

<!-- `filled`: il solo bottone pieno della schermata, quando prima non c'è chi aspetta (app-home-riordino-29-10). -->
{#snippet okButtons(a: Approval, filled: boolean)}
  {@const opts = choices(a)}
  {#if opts.length}<span class="opts">{#each opts as o (o)}<button class="tonal mini" onclick={(e) => { e.stopPropagation(); askApprove(a, o) }}>{o}</button>{/each}</span>
  {:else}<button class={filled ? 'approve mini' : 'tonal mini'} onclick={(e) => { e.stopPropagation(); askApprove(a) }}>{t.approve}</button>{/if}
{/snippet}

<dialog bind:this={closeDlg} class="alert closef" onclick={(e) => e.target === e.currentTarget && closeDlg?.close()}>
  <h3>{t.closeFinishedTitle}</h3>
  {#if previewing}<p class="sub">{t.closeFinishedLoading}</p>
  {:else if !preview}<p class="sub">{t.closeFinishedNoPreview}</p>
  {:else}
    <p class="sub">{t.closeFinishedSub}</p>
    <div class="cfl">
      {#each preview.sessions as x (x.name)}
        <div class="cf" class:no={!x.closable}>
          <b>{x.name}</b>
          {#if !x.closable}<span class="why">{t.closeBlocked[x.blocked_by ?? ''] ?? t.closeBlockedOther}</span>
          {:else}
            <!-- app-play-lettura-ovunque-27-11: esito e prossimo che salva col ▶ accanto, se vanno oltre una riga. -->
            {#if x.save?.outcome}<LongText text={t.closeSavesOutcome(x.save.outcome)} />{/if}
            {#if x.save?.next}<LongText text={t.closeSavesNext(x.save.next)} />{/if}
            {#if x.save?.dirty_n}<span class="warn">{t.closeDirty(x.save.dirty_n, (x.save.dirty ?? []).slice(0, 3).join(', '))}</span>{/if}
            {#if x.save?.session_id}<span class="ok">{t.closeResumable}</span>{/if}
          {/if}
        </div>
      {/each}
    </div>
  {/if}
  <div class="btns">
    <button class="text2" onclick={() => closeDlg?.close()}>{t.cancel}</button>
    {#if preview && closableOf(preview).length}<button class="filled" onclick={() => { onCloseMany(closableOf(preview!)); closeDlg?.close() }}>{t.closeFinishedGo(closableOf(preview).length)}</button>{/if}
  </div>
</dialog>

<dialog bind:this={approveDlg} class="alert" onclick={(e) => e.target === e.currentTarget && approveDlg?.close()}>
  {#if pending}
    {#key `${pending.task}:${pendingChoice}`}
      <ApproveBody a={pending} choice={pendingChoice} {onSpeak} onCancel={() => approveDlg?.close()} onConfirm={(n) => { markSent(pending!.task, pendingChoice ?? t.approve); onApprove(pending!.task, n, pendingChoice ?? undefined); approveDlg?.close() }} />
    {/key}
  {/if}
</dialog>


<style>
  /* app-scheda-sessione-semplice-19-11: la scheda aperta nella forma K. Un binario a sinistra fa da linea del tempo, un nodo per
     gruppo; ogni riga è etichetta, testo e al massimo un tasto; tutto ciò che si tocca è alto almeno 44 px (mobile-native), la
     pressione risponde subito (emil-design-eng), il monospazio solo per ore e minuti (impeccable). */
  /* Il binario corre sotto la colonna dell'icona (49 px con lo spazio): il testo dei turni ha tutta la larghezza della carta. */
  /* app-scheda-sessione-a-26-11 (proposta A): la scheda aperta a sezioni piene, senza binario né colonna delle etichette. */
  .kst { margin: 2px 0 0; font-size: 13.5px; line-height: 19px; color: var(--tx2); }
  .kst .alive { color: var(--good); font-weight: 500; }
  .k.ka { margin: 12px 0 0 -48px; padding: 0; gap: 0; }
  .k.ka::before { display: none; }
  .ka .ksec { padding: 12px 0 14px; border-top: 1px solid var(--line); }
  .ka .ksec > h4 { justify-content: space-between; font: 500 12px/16px var(--mono); letter-spacing: .08em; text-transform: uppercase; color: var(--tx3); margin-bottom: 6px; }
  .ka .ksec > h4::before { display: none; }
  .ka .ksec > h4 small { font: 400 12px/16px var(--mono); letter-spacing: 0; text-transform: none; }
  .ka .ktk { display: flex; align-items: baseline; justify-content: space-between; gap: 10px; }
  .ka .ktk b { font: 600 17px/22px var(--display); color: var(--tx); min-width: 0; }
  .ka .ktk .kgt { flex: 1; font: 600 17px/22px var(--display); color: var(--tx); min-width: 0; }
  .ka .ktk span { flex: none; font-size: 14px; color: var(--busy); }
  .ka .ktk span.paused { color: var(--wait); }
  /* app-pulsanti-ci-prova-30-11 (variante B): con le tappe della prova sotto, il compito è «in verifica», in grigio: il lavoro è fatto e
     il blu di «in corso» diceva il contrario; di chi è il turno lo dice il filo delle tappe. */
  .ka .ktk span.calm { color: var(--tx2); }
  .ka .kgoal { display: block; font-size: 13px; color: var(--tx2); margin-top: 2px; }
  .ka .kthen { margin: 6px 0 0; font-size: 15px; line-height: 21px; color: var(--tx2); }
  .ka .kthen em { font-style: normal; color: var(--tx); }
  .ka .kline { margin: 6px 0 0; font-size: 15px; line-height: 21px; color: var(--tx2); overflow-wrap: anywhere; }
  .ka .kline.strong { color: var(--tx); }
  .ka .kline.mono2 { font-size: 13px; }
  .ka .kline .ago { font: 400 12px var(--mono); color: var(--b-warn); }
  .ka .kr.kw { display: block; padding: 6px 0 0; }
  .ka .kr.kw .kl { display: none; }
  .ka .ksec.you { margin: 4px 0 8px; padding: 12px 14px 14px; border: 1px solid color-mix(in srgb, var(--wait) 45%, var(--line)); border-radius: 14px; background: color-mix(in srgb, var(--wait) 9%, var(--s1)); }
  .ka .ksec.you > h4 { color: var(--wait); }
  .kfoot { display: flex; align-items: center; gap: 12px; padding: 12px 0 4px; border-top: 1px solid var(--line); }
  .kfctx { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 6px; }
  .kfl { font-size: 12.5px; color: var(--tx2); }
  .k { position: relative; display: flex; flex-direction: column; gap: 14px; margin: 10px 0 0 -49px; padding-left: 22px; }
  .k::before { content: ''; position: absolute; left: 5px; top: 12px; bottom: 18px; width: 2px; border-radius: 1px; background: var(--s3); }
  .kg { position: relative; display: flex; flex-direction: column; }
  .kg > h4 { position: relative; display: flex; align-items: baseline; gap: 8px; margin: 0; font: 600 17px/22px var(--display, inherit); color: var(--text); }
  .kg > h4 small { font: 400 13px/1 inherit; color: var(--tx3); }
  .kg > h4::before { content: ''; position: absolute; left: -21px; top: 6px; width: 10px; height: 10px; border-radius: 50%; box-sizing: border-box; background: var(--s1); border: 2px solid var(--tx3); }
  .kg.now > h4::before { background: var(--busy); border-color: var(--busy); }
  .kg.next > h4 { color: var(--wait); }
  .kg.next > h4::before { background: var(--wait); border-color: var(--wait); box-shadow: 0 0 0 4px color-mix(in srgb, var(--wait) 18%, transparent); }
  .kr { display: grid; grid-template-columns: 64px 1fr auto; column-gap: 12px; align-items: start; min-height: 44px; padding: 10px 0; text-align: left; font: inherit; color: inherit; background: none; border: 0; width: 100%; box-sizing: border-box; }
  .kr.tap { cursor: pointer; border-radius: 12px; margin: 0 -8px; padding: 10px 8px; width: calc(100% + 16px); touch-action: manipulation; transition: background-color 160ms cubic-bezier(.23, 1, .32, 1); }
  .kr.tap:active { background: var(--s2, var(--surface)); }
  /* «Ti aspetta» (app-colonna-ti-aspetta-24-11): se accanto all'etichetta restano meno di 10 em, il contenuto va sotto, largo tutta la riga. */
  .kr.kw { display: flex; flex-wrap: wrap; gap: 6px 12px; }
  .kr.kw .kl { flex: 0 0 64px; }
  .kr.kw .kx { flex: 1 1 10em; }
  .kl { font-size: 13px; line-height: 21px; color: var(--text2); }
  .kl.mono2 { font-variant-numeric: tabular-nums; }
  .kx { min-width: 0; font-size: 15.5px; line-height: 21px; margin: 0; display: flex; flex-direction: column; gap: 2px; }
  .kx small { font-size: 13px; line-height: 18px; color: var(--text2); }
  .kx.one { flex-direction: row; align-items: center; gap: 6px; white-space: nowrap; overflow: hidden; -webkit-mask-image: linear-gradient(90deg, #000 85%, transparent); mask-image: linear-gradient(90deg, #000 85%, transparent); }
  .kx .none { color: var(--text2); font-style: italic; }
  .ki { flex: none; fill: none; stroke: var(--good); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .ki.bad { stroke: var(--red); }
  .kd { font-size: 12.5px; line-height: 21px; color: var(--tx3); white-space: nowrap; text-align: right; min-width: 44px; font-variant-numeric: tabular-nums; }
  .kres { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; padding: 8px 0 4px; }
  .kpill { display: inline-flex; align-items: center; gap: 6px; max-width: 100%; min-height: 44px; padding: 0 14px; box-sizing: border-box; border: 0; border-radius: 999px; background: var(--high); color: var(--text); font: 400 14px/1 inherit; text-decoration: none; cursor: pointer; touch-action: manipulation; user-select: none; -webkit-user-select: none; transition: transform 160ms cubic-bezier(.23, 1, .32, 1); }
  /* Un nome lungo arriva al bordo e sfuma negli ultimi 12 px; uno corto finisce prima, nel margine, e non sfuma. */
  .kpill { -webkit-mask-image: linear-gradient(90deg, #000 calc(100% - 12px), transparent); mask-image: linear-gradient(90deg, #000 calc(100% - 12px), transparent); }
  .kpill span { min-width: 0; white-space: nowrap; overflow: hidden; padding-right: 14px; margin-right: -14px; }
  .kpill svg { flex: none; fill: none; stroke: var(--text2); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .kpill:active { transform: scale(.97); }
  .kpill:focus-visible { outline: none; box-shadow: inset 0 0 0 2px var(--busy); }
  .kmore { align-self: flex-start; min-height: 44px; padding: 0; border: 0; background: none; color: var(--busy); font: 600 15px/1 inherit; cursor: pointer; touch-action: manipulation; }
  .ktask { display: flex; align-items: baseline; gap: 8px; }
  .ktask b { font-weight: 500; }
  .ktask span { font-size: 13.5px; color: var(--busy); flex: none; white-space: nowrap; }
  .ktask span.paused { color: var(--text2); }
  .kctx { display: flex; align-items: center; gap: 10px; height: 21px; }
  .kbar { flex: 1; height: 6px; border-radius: 3px; background: var(--s3); overflow: hidden; }
  .kbar > span { display: block; height: 100%; border-radius: 3px; }
  .kctx b { font-weight: 500; font-size: 14px; font-variant-numeric: tabular-nums; }
  @media (prefers-reduced-motion: reduce) { .kr.tap, .kpill { transition: none; } }
  .alive { color: var(--idle); font-weight: 500; }
  .home { padding: 12px 16px 24px; display: flex; flex-direction: column; gap: 8px; overflow-y: auto; height: 100%; }
  .gh { display: flex; align-items: center; gap: 8px; margin: 6px 8px 0; font: 500 12.5px/1.4 var(--mono); letter-spacing: .08em; color: var(--t); }
  .gh i { flex: 1; height: 1px; background: color-mix(in srgb, var(--t) 25%, transparent); }
  .card.just { background: var(--surface); outline: 1.5px solid color-mix(in srgb, var(--icon) 70%, transparent); cursor: default; padding: 14px; }
  .jrow { display: flex; align-items: center; gap: 12px; }
  .jcol { display: flex; flex-direction: column; min-width: 0; }
  .jcol b { font-size: 15.5px; font-weight: 600; white-space: nowrap; overflow: hidden; }
  .jcol small { font-size: 14px; color: var(--text2); white-space: nowrap; overflow: hidden; }
  .scrim { position: fixed; inset: 0; z-index: 60; cursor: default; background: transparent; }
  .cmenu { position: fixed; z-index: 61; width: min(360px, calc(100vw - 24px)); background: var(--surface); border-radius: 20px; padding: 8px; box-shadow: 0 12px 40px rgb(0 0 0 / .5); border: 1px solid var(--line); cursor: default; }
  .cmenu .ph { display: flex; gap: 10px; align-items: center; padding: 8px 12px 10px; }
  /* Il menu contestuale nella forma della v3 (app-menu-v3-30-10). */
  .cmenu { background: var(--s1); border: 1px solid var(--line); border-radius: 14px; padding: 0; overflow: hidden; }
  .cmenu .ph { min-height: 54px; padding: 0 12px 0 16px; border-bottom: 1px solid var(--line); font: 600 17px var(--display); }
  .cmenu .mi { align-items: center; gap: 8px; min-height: 58px; padding: 9px 12px 9px 0; border-radius: 0; border-top: 1px solid var(--line); }
  .cmenu .ph + .mi { border-top: 0; }
  .cmenu .mi:hover { background: var(--s2); }
  .cmenu .mi svg { margin: 0 15px; stroke: var(--tx2); }
  /* app-tieni-premuto-28-11: i tasti da tenere premuto in fondo, col filo sopra; il menu scorre se lo schermo è basso. */
  .cmenu { max-height: calc(100dvh - 16px); overflow-y: auto; }
  .cmenu .holds { display: flex; flex-direction: column; gap: 10px; padding: 14px 16px 16px; border-top: 1px solid var(--line); }
  .cmenu .holds .ck-attached { margin-top: 0; }
  .cmenu .mt { font: 600 17px/1.2 var(--display); }
  .cmenu .msub { font-size: 14px; line-height: 1.3; color: var(--tx2); }
  .mi { display: flex; gap: 14px; align-items: flex-start; width: 100%; padding: 12px; border-radius: 14px; text-align: left; color: var(--text); text-decoration: none; }
  .mi:hover { background: var(--high); }
  .mi svg { flex: none; fill: none; stroke: var(--icon); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .mi > span { display: flex; flex-direction: column; gap: 2px; }
  .mt { font-size: 15.5px; }
  .msub { font-size: 12.5px; color: var(--text2); }
  .card { position: relative; -webkit-touch-callout: none; background: var(--low); border-radius: 20px; padding: 8px 10px 12px 14px; display: flex; flex-direction: column; gap: 6px; cursor: pointer; transition: background .15s, box-shadow .15s; outline: none; }
  .card.waiting { background: color-mix(in srgb, var(--low) 94%, var(--b-warn)); }
  .card:hover, .card:focus-visible { box-shadow: inset 0 0 0 1px var(--line); }
  .card.on { box-shadow: inset 0 0 0 1.5px var(--b-ring); }
  .top { display: flex; align-items: center; gap: 10px; }
  .nm { flex: 1; min-width: 0; display: flex; align-items: center; gap: 6px; }
  .nm .name { flex: 0 1 auto; }
  .name { flex: 1; min-width: 0; font-weight: 600; font-size: 15.5px; white-space: nowrap; overflow: hidden; }
  .stale { color: var(--wait); }
  .chev { width: 32px; height: 32px; border-radius: 50%; display: grid; place-items: center; color: var(--text2); }
  .chev:hover { background: var(--surface); }
  /* «Apri» nella colonna delle sessioni del cruscotto (app-sessioni-evidenti-06-11, J2). */
  .apri { flex: none; padding: 5px 14px; border-radius: 999px; background: var(--s3); color: var(--tx); font: 600 13.5px var(--display); }
  .apri:hover { filter: brightness(1.15); }
  .goal { font-size: 12.5px; color: var(--b-label); }
  .said, .doing { display: flex; flex-direction: column; gap: 2px; margin: 4px 0 2px; }
  .said small, .doing small { font-size: 11px; color: var(--b-label); }
  .said p { margin: 0; font-size: 14px; line-height: 1.45; white-space: pre-line; color: var(--text); }
  .doing span { font-size: 12.5px; color: var(--text); }
  .details.stats { margin-top: 6px; }
  /* Franz 24/10 19:46 (B2): un esito di più di 6 ore fa si spegne e dice da quanto. */
  .body.stale { font-style: italic; opacity: .75; } .body .ago { font: 600 11px var(--mono); letter-spacing: .06em; color: var(--b-warn); background: color-mix(in srgb, var(--b-warn) 14%, transparent); border-radius: 999px; padding: 1px 7px; margin-left: 6px; font-style: normal; white-space: nowrap; }
  .asked { margin: 2px 0 0; }
  .body { font-size: 14px; color: var(--text2); white-space: pre-wrap; overflow-wrap: anywhere; display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; text-overflow: clip; }
  .body.full { display: block; }
  .body.strong { color: var(--text); }
  .details { font-size: 12.5px; color: var(--text2); }
  .chips { display: flex; flex-wrap: wrap; gap: 8px; }
  .approve.mini { align-self: center; margin: 0; padding: 9px 16px; font-size: 14px; }
  /* La conferma (voce 11), come in DaProvare: il tasto scelto si accende e cresce un poco. */
  .approve.mini, .tonal.mini { transition: background-color 150ms, color 150ms, transform var(--spring-bounce-t) var(--spring-bounce); }
  .approve.mini.done, .tonal.mini.done { background: var(--good); color: var(--bg); transform: scale(1.06); }
  .tonal { background: var(--high); border-radius: 999px; padding: 8px 14px; font-weight: 500; font-size: 14px; white-space: nowrap; }
  /* Strada B (23/10): la lista compatta dei lavori senza sessione e la riga di un lavoro nella scheda della sua sessione. */
  .wkv { display: grid; grid-template-columns: auto 1fr; gap: 3px 12px; font-size: 12.5px; overflow-wrap: anywhere; }
  /* Il titolo dell'avviso va a capo nella colonna stretta: «Contesto di win:supervisor-app a» si tagliava (web-plancia-j2-ripasso-06-11). */
  .okt.col { display: flex; flex-direction: column; gap: 1px; } .okt.col b { font-weight: 500; font-size: 15px; overflow-wrap: anywhere; }
  .mono2 { font-family: ui-monospace, monospace; font-size: 12.5px; color: var(--text2); }
  .opts { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 6px; }
  .opts button { white-space: nowrap; }
  /* Franz 24/10 09:22: con le opzioni chi chiede (o il titolo) sopra e i tasti interi sotto, che vanno a capo fra loro. */
  .ok.stack { flex-direction: column; align-items: stretch; } .ok.stack .opts { justify-content: flex-start; }
  .ok.wrap { flex-wrap: wrap; } .ok.wrap .opts { flex-basis: 100%; justify-content: flex-start; padding-left: 28px; }
  .card .top .mono { max-width: 40%; white-space: nowrap; overflow: hidden; }
  /* Grammatica unica (24/10): la Notte e le voci di Altro come schede della famiglia; il contesto sulla barra col valore accanto. */
  .ncard { width: 100%; text-align: left; }
  .svc { cursor: default; }
  .chevr { flex: none; color: var(--text2); }
  .trackrow { display: flex; align-items: center; gap: 8px; } .trackrow .track { flex: 1; }
  .ctxv { flex: none; font: 500 11px/1 var(--mono); color: var(--text2); }
  /* Contratto 1.76: gli impegni del registro, ambra da 2 ore ferme, rosso da 8. */
  .cmt .line { font-size: 14px; }
  .cmt .tone, .cmt .dim { color: var(--text2); }
  .cmt.warn .tone { color: var(--b-warn, #FFB020); }
  .cmt.alert .tone, .cmt .red { color: var(--gone, #FF453A); }
  .cmt .red { font-size: 12.5px; }
  .stalled { color: var(--banner-ink); background: var(--banner); }
  .prod, .dup { font: 600 11px/1.4 var(--mono); letter-spacing: .08em; border-radius: 999px; padding: 3px 10px; flex: none; }
  .prod { color: var(--prod); background: color-mix(in srgb, var(--prod) 16%, transparent); }
  .dup { color: var(--b-warn); background: color-mix(in srgb, var(--b-warn) 14%, transparent); }
  .dup.guest { color: #c6a8f2; background: color-mix(in srgb, #c6a8f2 16%, transparent); }
  .kv { display: grid; grid-template-columns: auto 1fr; gap: 3px 10px; font-size: 14px; }
  .kv span:nth-child(odd) { color: var(--text2); }
  .approve { align-self: stretch; margin-top: 4px; background: var(--primary); color: var(--on-primary); border-radius: 999px; padding: 11px 20px; font-weight: 500; }
  /* Testo e tasto: se non ci stanno, il tasto scende sotto; il testo non si schiaccia mai (Franz 30/10 19:46). */
  .clean { display: flex; flex-wrap: wrap; justify-content: flex-end; align-items: center; gap: 10px; font-size: 14px; color: var(--text2); }
  .clean span { flex: 1 1 160px; min-width: 0; }
  /* Mandato /exit da una card: la riga lo dice finché la sessione non esce (poi la card «chiusa alle» in cima). */
  .closing { flex: none !important; display: flex; align-items: center; gap: 8px; padding: 8px 14px; border-radius: 999px; background: var(--high); color: var(--text); font-weight: 500; }
  .refused { color: var(--text2); }
  .refused b { color: var(--wait); font-weight: 500; }
  .closing .spin { width: 14px; height: 14px; border-radius: 50%; border: 2px solid var(--b-track); border-top-color: var(--icon); animation: turn 1s linear infinite; }
  @keyframes turn { to { rotate: 360deg; } }
  @media (prefers-reduced-motion: reduce) { .closing .spin { animation: none; } }
  .confirm { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; font-size: 14px; color: var(--text2); }
  /* app-chiudi-scheda-20-11: la chiusura nella card, una colonna con i tasti .ck di v3.css. */
  .ckbox .dupq { color: var(--text); }
  .ckbox { display: flex; flex-direction: column; align-items: stretch; gap: 6px; font-size: 14px; color: var(--text2); }
  .confirm span { flex: 1 1 160px; min-width: 0; }
  .confirm button { border-radius: 999px; padding: 8px 14px; font-weight: 500; flex: none; }
  .confirm .keep, .clean .keep { color: var(--icon); }
  .clean .keep { border-radius: 999px; padding: 8px 14px; font-weight: 500; flex: none; }
  .confirm .keep:hover, .clean .keep:hover { background: var(--high); }
  .confirm .danger { background: var(--gone); color: #fff; }
  .confirm .fill { background: var(--primary); color: var(--on-primary); }
  .confirm .plain { color: var(--gone); }
  .confirm button:active { transform: scale(.97); }
  .close { display: flex; align-items: center; gap: 8px; background: var(--high); border-radius: 999px; padding: 8px 14px; color: var(--text); font-weight: 500; flex: none; }
  dialog.alert { margin: auto; border: 0; color: var(--text); background: var(--surface); padding: 22px; width: min(400px, 92vw); border-radius: 28px; }
  dialog.alert::backdrop { background: rgb(0 0 0 / .55); }
  .ccol { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 1px; overflow-wrap: anywhere; } .ccol small, .ccol .cs { color: var(--text2); font-size: 12.5px; } .ccol small.warn { color: var(--b-warn); }
  .ghact { font: 500 12.5px var(--sans); letter-spacing: 0; color: var(--icon); padding: 3px 10px; border-radius: 14px; background: color-mix(in srgb, var(--icon) 12%, transparent); }
  .ghact:hover { background: color-mix(in srgb, var(--icon) 20%, transparent); }
  .cfl { display: flex; flex-direction: column; gap: 10px; margin-top: 14px; max-height: 50vh; overflow-y: auto; }
  .cf { display: flex; flex-direction: column; gap: 2px; font-size: 14px; color: var(--text2); overflow-wrap: anywhere; }
  .cf b { color: var(--text); font-size: 15px; font-weight: 600; } .cf.no b { color: var(--text2); }
  .cf .warn { color: var(--b-warn); } .cf .ok { color: var(--good); } .cf .why { font-style: italic; }
  dialog h3 { font-size: 22px; font-weight: 600; }
  dialog .sub { color: var(--text2); font-size: 14px; margin-top: 6px; }
  dialog .lab { display: flex; flex-direction: column; gap: 6px; font-size: 12.5px; color: var(--text2); margin-top: 14px; }
  dialog input { background: var(--high); color: var(--text); border: 0; border-radius: 14px; padding: 11px 14px; font: inherit; font-size: 15px; }
  dialog .btns { display: flex; justify-content: flex-end; gap: 8px; margin-top: 18px; }
  dialog .btns button { padding: 10px 16px; border-radius: 20px; font-weight: 500; }
  dialog .text2 { color: var(--text2); }
  dialog .filled { background: var(--primary); color: var(--on-primary); }
  .chip { border-radius: 999px; padding: 8px 14px; font-size: 14px; background: color-mix(in srgb, var(--primary) 12%, transparent); }
  .chip:hover { filter: brightness(1.15); }
  /* Contratto 1.38, variante 2 (Franz, 05/10 22:06): il Prossimo che sblocca ha un filo ambra e il lucchetto aperto. */
  .chip.sent { display: inline-flex; align-items: center; gap: 6px; background: color-mix(in srgb, var(--good) 14%, transparent); color: var(--text2); cursor: default; }
  .chip.unblock { display: inline-flex; align-items: center; gap: 6px; box-shadow: inset 0 0 0 1.5px color-mix(in srgb, var(--wait) 65%, transparent); }
  .track { margin-right: 4px; height: 3px; border-radius: 2px; background: var(--b-track); overflow: hidden; }
  .fill { height: 100%; }
  /* Proposta 5: il segno della soglia di handoff sulla barra del contesto. */
  .track.hand { position: relative; overflow: visible; }
  .track.hand::after { content: ''; position: absolute; left: var(--hand); top: -2px; width: 2px; height: 7px; border-radius: 1px; background: var(--text); opacity: .8; }
  .track.hand .fill { border-radius: 2px; }
  .sec { display: flex; align-items: center; gap: 8px; width: 100%; margin: 14px 0 4px; padding: 0 4px; font: 500 12.5px/1 var(--mono); letter-spacing: .14em; color: var(--text2); text-align: left; }
  .sec i { flex: 1; height: 1px; background: var(--line); }
  .sec small { font: 12.5px/1 var(--sans, inherit); letter-spacing: 0; }
  .sysdot { flex: none; width: 8px; height: 8px; border-radius: 50%; }
  .card.sys { cursor: default; padding: 12px 14px; }
  .sysm { align-items: center; } .sysm .trackrow { min-width: 0; } .sysm .track, .sysm .fill { display: block; }
  .nchips { display: flex; gap: 8px; flex-wrap: wrap; }
  .nchips span { display: inline-flex; align-items: center; gap: 4px; padding: 6px 12px 6px 10px; border-radius: 999px; background: var(--high); font-weight: 500; font-size: 14px; }
  .outside { margin: 18px 4px 0; }
  .oh { display: flex; align-items: center; gap: 12px; }
  .oh h3 { font-size: 15.5px; font-weight: 600; }
  .oh i { flex: 1; height: 1px; background: var(--line); }
  .osub { font-size: 12.5px; color: var(--stale); }
  .cat { margin-top: 6px; }
  .gh .note { font: 400 11px/1 var(--sans, inherit); letter-spacing: 0; text-transform: none; color: var(--stale); }
  .oline { display: block; height: 1px; margin: 0 14px; background: var(--line); }
  .otext { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; text-align: left; }
  .otext b { font-size: 15.5px; font-weight: 600; color: var(--text); }
  .otext small { font-size: 14px; color: var(--text2); }
  .two { display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
  .obtn { flex: none; padding: 9px 16px; border-radius: 999px; background: var(--surface); color: var(--primary); font-size: 14px; font-weight: 500; }
  .tonight .otop { align-items: flex-start; }
  .tjob { display: flex; align-items: flex-start; gap: 12px; }
  .tn { width: 24px; height: 24px; border-radius: 50%; display: grid; place-items: center; background: var(--surface); color: var(--text2); font-size: 12.5px; font-weight: 500; flex: none; }
  .tn.run { background: var(--busy); color: var(--bg); }
  .ttag { flex: none; font: 500 11px/1 var(--mono); padding: 4px 7px; border-radius: 6px; background: var(--surface); color: var(--text2); }
  .ttag.run { color: var(--busy); background: color-mix(in srgb, var(--busy) 14%, transparent); }
  .tlast { display: flex; align-items: center; gap: 10px; font-size: 14px; color: var(--text2); }
  .tlast .sp { flex: 1; }
  .olink { padding: 6px; border-radius: 8px; color: var(--icon); font-size: 14px; font-weight: 500; }
  dialog.sheet { margin: auto auto 0; border: 0; color: var(--text); background: var(--surface); padding: 20px 0 16px; width: min(600px, 100vw); max-height: 80vh; border-radius: 28px 28px 0 0; }
  dialog.sheet::backdrop { background: rgb(0 0 0 / .55); }
  .sh { font-size: 20px; font-weight: 600; padding: 0 20px 8px; }
  .crow { display: flex; align-items: center; gap: 12px; padding: 10px 20px; }
  .crow b { flex: 1; font-weight: 500; }
  .crow .obtn { background: var(--high); }
  .act { display: inline-flex; align-items: baseline; gap: 8px; border-radius: 999px; padding: 10px 16px; background: var(--low); color: var(--text); font-size: 15px; text-align: left; }
  .act:hover { filter: brightness(1.15); }
  .act small { font-size: 12.5px; color: var(--text2); }
  .act.sent { align-items: center; background: color-mix(in srgb, var(--good) 14%, transparent); color: var(--text2); cursor: default; }
  .act small { white-space: nowrap; }
  .all { display: flex; justify-content: space-between; align-items: center; padding: 12px 4px; color: var(--text2); font-size: 15px; text-align: left; }
  .footer.flash { outline: 2px solid color-mix(in srgb, var(--icon) 80%, transparent); outline-offset: 4px; border-radius: 18px; }
  .footer { transition: outline-color .7s; display: flex; flex-direction: column; gap: 12px; padding: 12px 0; }
  .oks { display: flex; flex-direction: column; gap: 6px; }
  .ok { display: flex; flex-wrap: wrap; justify-content: flex-end; align-items: center; gap: 10px; }
  .ok svg { flex: none; }
  .okt.mono2 { font-family: ui-monospace, monospace; font-size: 12.5px; color: var(--text2); }
  .okt { flex: 1 1 140px; min-width: 0; font-size: 14px; color: var(--text); display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
  /* Il consiglio con LongText: le due righe le piega LongText (clamp), qui solo il posto e il carattere di .okt. */
  .okl { flex: 1 1 140px; min-width: 0; font-size: 14px; color: var(--text); }
  .rdk { flex: none; display: flex; }
  /* Il riordino (app-home-riordino-29-10): «Ti aspettano» ha un'intestazione fissa ambra; le card stanno in un involucro
     per l'animazione; chiuse, le card fuori da «Ti aspettano» tengono una riga; Lavori ed Esiti hanno righe compatte. */
  .sec.static { cursor: default; }
  .sec.draggable { user-select: none; -webkit-user-select: none; -webkit-touch-callout: none; touch-action: pan-y; }
  /* Una sezione: stessi margini di quando i suoi pezzi stavano nella home. Quella presa resta dov'è, attenuata. */
  .hsec { display: flex; flex-direction: column; gap: 8px; }
  .hsec > :global(*) { flex-shrink: 0; }
  .hsec:empty, .hsec:not(:has(*)) { display: none; }
  /* La home per categorie (app-home-categorie-02-11, mockup home-categorie-telefono.png). */
  .hcat { display: flex; flex-direction: column; gap: 8px; }
  .catlabel { display: none; width: 100%; align-items: center; justify-content: space-between; margin: 10px 0 0; padding: 8px 12px 2px 4px; border-top: 1px solid var(--line); font: 500 12.5px/1.2 var(--sans, inherit); letter-spacing: .1em; text-transform: uppercase; color: var(--tx3); text-align: left; cursor: pointer; }
  .catlabel .arr { font-size: 20px; letter-spacing: 0; rotate: 180deg; }
  .hcat:has(.hsec > *) .catlabel, .catlabel.shut { display: flex; }
  .catlabel.shut { gap: 12px; padding-bottom: 6px; }
  .catlabel.shut .arr { rotate: 0deg; color: var(--tx3); }
  .catlabel .catsig { letter-spacing: 0; text-transform: none; font-size: 13.5px; color: var(--tx3); }
  .catlabel.shut.amber .catsig { color: var(--wait); }
  /* Lo spazio in cima (app-home-in-cima-02-11): il bordo è una linea vuota; durante il trascinamento la striscia dove lasciare. */
  .topedge { height: 1px; flex: none; }
  .topedge.line:not(.on) { height: 0; margin-top: 10px; border-top: 1px solid var(--line); }
  /* Subito sotto, l'etichetta di una categoria aperta non raddoppia il filo. */
  .topedge.line + .hcat .catlabel { border-top: 0; margin-top: 0; }
  /* I due gruppi dentro Sessioni: «Ti aspettano N» in ambra, «Le altre» in grigio. */
  .starwrap { position: relative; }
  .sec.withstar .rt { margin-right: 34px; }
  .secstar { position: absolute; z-index: 1; right: 38px; top: 50%; transform: translateY(-50%); width: 36px; height: 36px; border-radius: 50%; display: grid; place-items: center; touch-action: manipulation; }
  .secstar svg { width: 18px; height: 18px; fill: var(--fav, #F4C86A); }
  .secstar:focus-visible { outline: 2px solid var(--icon); outline-offset: 2px; }
  .boardlabel { display: flex; align-items: center; gap: 6px; padding: 10px 4px 2px; font: 500 12.5px/1.2 var(--sans, inherit); letter-spacing: .1em; text-transform: uppercase; color: var(--tx3); }
  .boardlabel .ms { font-size: 16px; letter-spacing: 0; text-transform: none; }
  .boardlabel .reset { margin-left: auto; min-height: 32px; padding: 0 4px 0 12px; font: 500 12.5px var(--sans, inherit); letter-spacing: 0; text-transform: none; color: var(--tx2); cursor: pointer; }
  /* Il bersaglio unico sotto In cima: dal bordo al fondo dello schermo, sopra le categorie. */
  .offdrop { position: fixed; left: 12px; right: 12px; bottom: 12px; z-index: 5; display: flex; align-items: center; justify-content: center; padding: 16px; border: 1px dashed var(--tx3); border-radius: 14px; font: 600 15px var(--display); color: var(--tx); text-align: center; background: color-mix(in srgb, var(--bg) 80%, transparent); pointer-events: none; }
  /* Presa una voce di In cima, le voci di In cima restano con la sola testata: sotto si vede il bersaglio (Franz 03/11 12:05). Al
     rilascio tornano come erano; niente si salva. */
  .home.topdrag .onboard > :not(:first-child) { display: none; }
  .offdrop.hot { border: 2px solid var(--tx); background: color-mix(in srgb, var(--bg) 60%, transparent); }
  .topedge.on { height: auto; min-height: 48px; margin: 8px 0 4px; display: flex; align-items: center; justify-content: center; text-align: center; padding: 8px 12px; border: 1px dashed var(--tx3); border-radius: 14px; font: 600 15px var(--display); color: var(--tx); background: color-mix(in srgb, var(--bg) 72%, transparent); }
  .topedge.on.hot { border: 2px solid var(--tx); }
  .topband { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 8px 16px; padding: 8px 16px; }
  /* Su una riga (app-riassunti-una-riga-03-11): prende lo spazio che avanza, le parti che non entrano cadono (OneLine). */
  .catsig { flex: 1 1 0; min-width: 0; text-align: right; font-size: 14px; line-height: 19px; color: var(--tx2); }
  .hsec.held, .hcat.held { opacity: .35; }
  /* Una voce del tabellone con la riga dello slot: nel suo riquadro, come i tre numeri (app-tabellone-aperte-02-11). */
  .onboard > :global(.usageslot), .onboard > :global(.secwrap > .usageslot) { background: var(--s1); border: 1px solid var(--line); border-radius: 14px; }
  .cathead { user-select: none; -webkit-user-select: none; -webkit-touch-callout: none; touch-action: pan-y; }
  .newbody { padding-top: 8px; }
  .insess { display: flex; align-items: center; gap: 10px; width: 100%; margin-top: 8px; padding: 11px 12px 11px 14px; border-radius: 16px; background: var(--s1); border: 1px solid var(--line); color: var(--tx); text-align: left; }
  .insess > .ms { font-size: 20px; color: var(--tx2); } .insess > .ms:last-child { margin-left: auto; color: var(--tx3); }
  .insess b { font: 600 15px var(--display); min-width: 0; overflow: hidden; white-space: nowrap; } .insess .n { font-size: 14px; color: var(--tx2); white-space: nowrap; }
  .boardwrap { flex: none; position: relative; }
  .slotdrop { position: absolute; inset: 0; z-index: 3; display: flex; align-items: center; justify-content: center; border: 1px dashed var(--tx3); border-radius: 14px; font: 600 15px var(--display); color: var(--tx); background: color-mix(in srgb, var(--bg) 72%, transparent); pointer-events: none; }
  .slotdrop.hot { border: 2px solid var(--tx); background: color-mix(in srgb, var(--bg) 55%, transparent); }
  .inslot { gap: 0; border-top: 1px solid var(--line); }
  /* Le righe In cima nel tabellone (app-utilizzo-una-barra-03-11): righe compatte separate da un filo, la stessa scheda dei tre numeri. */
  .inboard { gap: 0; border-top: 1px solid var(--line); }
  /* app-home-affectui-15-12 (Agent Fleet): la quota della settimana della sessione, mono e piccola; la barra del ramo di 2 px sotto la testata. */
  .shrow { display: flex; align-items: center; gap: 8px; height: 14px; margin: -2px 0; }
  .share { flex: none; margin-left: 2px; font-size: 11.5px; color: var(--tx2); white-space: nowrap; }
  .shbar { flex: 1; min-width: 24px; display: block; height: 2px; border-radius: 1px; background: color-mix(in srgb, var(--tx) 10%, transparent); overflow: hidden; }
  .shbar i { display: block; height: 100%; border-radius: 1px; background: var(--tx2); }
  .fleetsubs { padding: 0 12px 0 56px; }
  .fleetsubs :global(.subs) { margin: 0 0 6px; }
  /* app-avvisi-posizione-02-12: la sottosezione «Avvisi e suggerimenti» sotto la riga Sessioni, una carta dentro il tabellone. */
  .hband { margin: 0 0 8px; }
  /* app-tabellone-aggancio-13-12 (variante A «Lastra»): la fascia è una voce del tabellone, non più una carta rientrata dentro di lui:
     a filo, senza il suo bordo ambra (l'ambra resta su lampadina e titolo); sotto, la riga Sessioni col filo di 1 px delle voci. */
  .inboard > .hband { margin: 0; }
  .inboard > .hband > :global(.band) { border: 0; border-radius: 0; background: none; }
  .inboard > .hband + :global(.sec), .inboard > .hband + :global(.starwrap) { border-top: 1px solid var(--line); }
  /* Durante l'aggancio la voce ha il fondo del tabellone e passa sopra le righe vicine. */
  .inboard > :global(.agganciando) { position: relative; z-index: 2; background: var(--s1); }
  .inboard > :global(.sec), .inboard > :global(.starwrap > .sec), .inboard > :global(.secwrap > .sec), .inslot > :global(.secwrap > .sec) { margin: 0; min-height: 46px; padding: 6px 12px 6px 0; font-size: 15.5px; }
  .inboard > :global(.sec .ic), .inboard > :global(.starwrap > .sec .ic), .inboard > :global(.secwrap > .sec .ic), .inslot > :global(.secwrap > .sec .ic) { width: 44px; margin-right: 4px; }
  .usagerow .usmeter { flex: 1; min-width: 40px; margin: 0 12px; }
  .usagerow.alarm { background: color-mix(in srgb, var(--wait) 14%, transparent); }
  .usagerow.alarm .ic .ms, .usagerow.alarm .st, .usagerow.alarm .rt { color: var(--wait); }
  .inslot :global(.card) { margin: 0; border: 0; border-radius: 0; background: none; box-shadow: none; }
  .ustop { width: 100%; }
  .inslot :global(.onehead) { display: none; }
  .inslot :global(.one) { padding-top: 8px; }
  .sec.compact { margin: 0 !important; min-height: 44px; padding: 6px 12px 6px 14px !important; }
  .usageslot { display: flex; flex-direction: column; align-items: stretch; gap: 4px; width: 100%; padding: 8px 12px 10px 14px; text-align: left; color: var(--tx); cursor: pointer; }
  .usageslot.draggable { user-select: none; -webkit-user-select: none; -webkit-touch-callout: none; touch-action: pan-y; }
  .ustop { display: flex; align-items: center; gap: 8px; }
  .ustop .ms:first-child { font-size: 18px; color: var(--tx2); }
  .ustop b { font: 600 15px var(--display); }
  .usmeter { flex: 1; position: relative; height: 6px; border-radius: 3px; background: var(--s3); }
  /* La riga Utilizzo è un .sec: senza height: auto vince l'altezza di 1 px di «.sec i» e il pieno è una riga sul bordo alto. */
  .usmeter i { position: absolute; inset: 0 auto 0 0; height: auto; border-radius: 3px; }
  .usmeter s { position: absolute; top: -3px; width: 2px; height: 12px; margin-left: -1px; border-radius: 1px; background: var(--tx); }
  .uspct { font: 400 12.5px var(--mono); }
  .usnote { font-size: 14px; line-height: 1.3; color: var(--tx2); }
  .ustop small { font: 500 12.5px var(--display); color: var(--tx2); }
  /* Una voce che chiede Franz, In cima: il numero nella pillola ambra come nella sua riga (app-in-cima-uguali-03-11). */
  .ustop small.hot { color: var(--wait); background: color-mix(in srgb, var(--wait) 16%, transparent); border-radius: 999px; padding: 1px 8px; }
  .ustop :global(svg) { flex: none; width: 18px; height: 18px; color: var(--tx2); }
  .ustop .sp { flex: 1; }
  .usbar { flex: 1; display: flex; height: 6px; border-radius: 3px; overflow: hidden; background: var(--s3); }
  .usbar i { flex: none; }
  .dragg { position: fixed; z-index: 5; display: flex; align-items: center; gap: 12px; min-height: 52px; padding: 0 12px 0 14px; border-radius: 16px; background: var(--s3); box-shadow: 0 6px 20px rgba(0, 0, 0, .35); pointer-events: none; }
  .dragg .ic { flex: 0 0 auto; }
  .sec.wait span, .sec.wait small { color: var(--wait); }
  /* Franz 16/12 (revisione di «Ti aspetta»): la riga della domanda nella scheda, accento ambra a filo sinistro, niente riquadro. */
  /* Il filo «al lavoro» sotto la scheda, non sotto i sottoagenti aperti (minore M8 del 15/12). */
  .cwc { position: relative; }
  .rline { display: flex; align-items: center; gap: 8px; min-height: 26px; padding-left: 8px; border-left: 2px solid var(--wait); }
  .rline .rh { display: inline-flex; flex: none; color: var(--wait); }
  .rline .rq { flex: 1; min-width: 0; font-size: 14px; color: var(--tx); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .rline .rn { flex: none; font: 600 11.5px/1 var(--mono); color: var(--wait); }
  .rline .rgo { flex: none; padding: 4px 11px; border-radius: 999px; font-size: 12.5px; font-weight: 600; color: var(--wait); background: color-mix(in srgb, var(--wait) 14%, transparent); transition: transform 140ms cubic-bezier(.23, 1, .32, 1), background-color 140ms ease; }
  .rline .rgo:active { transform: scale(.96); }
  @media (hover: hover) and (pointer: fine) { .rline .rgo:hover { background: color-mix(in srgb, var(--wait) 24%, transparent); } }
  .cw { position: relative; display: flex; flex-direction: column; box-shadow: inset 0 0 0 1.5px transparent; transition: box-shadow var(--spring-slow-t) var(--spring-slow); }
  .oksent { display: flex; align-items: center; justify-content: center; gap: 6px; padding: 8px 14px; border-radius: 99px; background: var(--act); color: var(--on-act); font-weight: 600; transform-origin: right; animation: oksent var(--spring-bounce-t) var(--spring-bounce); }
  .oksent .ms { font-size: 16px; }
  @keyframes oksent { from { transform: scaleX(.45); } }
  .alldone { display: flex; justify-content: center; padding: 4px 0; }
  .alldone path { fill: none; stroke: var(--good); stroke-width: 2.4; stroke-linecap: round; stroke-linejoin: round; stroke-dasharray: 1; animation: alldone 400ms cubic-bezier(0.23, 1, 0.32, 1); }
  @keyframes alldone { from { stroke-dashoffset: 1; } to { stroke-dashoffset: 0; } }
  /* Voce 5: la sezione si apre in altezza (fold in motion.ts). */
  .fold { display: grid; grid-template-columns: minmax(0, 1fr); grid-template-rows: 1fr; }
  .foldin { min-height: 0; display: flex; flex-direction: column; gap: 8px; }
  .foldin > :global(*) { flex-shrink: 0; }
  .dragfly { transition: top var(--spring-bounce-t) var(--spring-bounce); }
  /* Una riga che sfuma al bordo, mai «…» (regole di larghezza, Franz 12/09). */
  .body.one { display: block; -webkit-line-clamp: unset; line-clamp: unset; white-space: nowrap; overflow: hidden; text-overflow: clip; -webkit-mask-image: linear-gradient(to right, #000 82%, transparent); mask-image: linear-gradient(to right, #000 82%, transparent); }
  .superata { align-self: flex-start; margin-left: 28px; min-height: 32px; padding: 0 6px; border-radius: 8px; font: 600 14px var(--display); color: var(--tx2); }
  .superata:hover { background: var(--surface); }
  .verb { flex: none; height: 32px; padding: 0 14px; border-radius: 16px; font: 600 14px var(--display); color: var(--tx); background: var(--s2, var(--surface)); white-space: nowrap; }
  .verb.ptn { display: inline-flex; align-items: center; gap: 5px; padding: 0 11px 0 9px; }
  .verb.wait { color: var(--wait); border: 1px solid color-mix(in srgb, var(--wait) 60%, transparent); background: color-mix(in srgb, var(--wait) 12%, transparent); }
  .meta { margin: 0; white-space: nowrap; overflow: hidden; text-overflow: clip; }
  .meta .tool { color: var(--busy); }
  .who { display: flex; flex-direction: column; gap: 1px; }
  .wrows { cursor: default; padding: 2px 14px; gap: 0; }
  .wrow { display: flex; align-items: center; gap: 10px; padding: 10px 0; border-top: 1px solid var(--line); width: 100%; text-align: left; color: var(--text); }
  .wrow:first-child { border-top: 0; }
  .wrow .otext b { font-size: 15px; font-weight: 500; }
  .wrow .otext small { font: 12.5px/1.35 var(--mono); color: var(--text2); display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
  .wrow .otext small.txt { font: 14px/1.35 var(--sans, inherit); color: var(--text); }
  .wrow { flex-wrap: wrap; }
  .wrow .otext { flex: 1 1 140px; }
  .wrow .mono { font: 12.5px var(--mono); color: var(--text2); white-space: nowrap; }
  .wic { width: 30px; height: 30px; border-radius: 50%; display: grid; place-items: center; flex: none; background: var(--high); color: var(--text2); }
  .wic.red { background: color-mix(in srgb, var(--gone) 20%, transparent); color: var(--gone); }
  .wic.good { background: color-mix(in srgb, var(--idle) 18%, transparent); color: var(--idle); }
  .orow { cursor: pointer; }
  .wnote { font-size: 14px; color: var(--text2); padding: 10px 0; }
  .text.mini { color: var(--icon); font-weight: 500; font-size: 14px; padding: 8px 6px; white-space: nowrap; }

  /* Lo stile «Studio e Diretta», terza versione (approvato da Franz il 30/10 alle 09:49, app-home-riordino-29-10): solo la
     home e solo di notte, coi token di v3.css. Il binario di 52 px tiene glifi e icone; il pieno è per quello che aspetta te
     (schede), il resto sta in liste a filo; i tasti sono pillole in Barlow Semi Condensed, uno solo pieno e bianco. */
  .home { padding: 8px 12px 24px; gap: 8px; }
  /* La home scorre: i blocchi con overflow nascosto (tabellone, liste) non devono restringersi a una riga. */
  .home > * { flex-shrink: 0; }
  /* Nella plancia scorre la colonna, non la home: dopo vengono la notte, il fatto di oggi e gli strumenti. */
  .home.part { height: auto; overflow: visible; padding-bottom: 0; }
  .home.part :global(.vsec), .home.part :global(.vlist) { margin-left: 0; margin-right: 0; }
  /* In «Altro» il titolo non cede mai: è il riepilogo a destra che va a capo, su una colonna stretta. */
  /* A destra come le righe dentro le liste: stessa verticale misurata, 387 a 412 (Franz 31/10 01:14). */
  .sec { gap: 0; margin: 18px 0 2px; padding: 0 13px 0 0; font: 700 18px/1.2 var(--display); letter-spacing: .005em; color: var(--tx); }
  /* Area di tocco allargata dentro il margine sopra, senza cambiare l'aspetto (app-bug-notte-03-11); 48 dp pieni chiederebbero spaziature nuove. */
  button.sec { position: relative; } button.sec::after { content: ''; position: absolute; inset: -13px 0 -2px; }
  .sec .ic { width: 52px; flex: none; display: flex; justify-content: center; margin-right: 8px; }
  .sec .ic .ms { color: var(--tx2); }
  .sec .st { white-space: nowrap; }
  .sec small { font: 600 15px var(--display); letter-spacing: 0; color: var(--tx2); margin-left: 8px; }
  /* Una voce che chiede Franz (app-richiede-te-righe-02-11): filo ambra a sinistra, numero in una pillola ambra, icona ambra. */
  .sec.hot { box-shadow: inset 3px 0 0 var(--wait); border-radius: 2px; }
  .sec.hot .ic .ms { color: var(--wait); }
  .sec.hot small { color: var(--wait); background: color-mix(in srgb, var(--wait) 16%, transparent); border-radius: 999px; padding: 1px 8px; }
  .catlabel.amber { color: var(--wait); }
  .catlabel .catic { display: inline-flex; vertical-align: -3px; margin-right: 6px; color: var(--wait); }
  .catlabel .catic .ms { font-size: 16px; letter-spacing: 0; }
  .sec .sp { flex: 1; min-width: 8px; }
  .sec .rt { flex: 0 1 auto; font: 400 14px var(--sans); color: var(--tx2); text-align: right; min-width: 0; }
  .sec .sysdot { flex: none; margin-right: 6px; }
  .secwrap { display: contents; }
  .sec .tog { color: var(--tx3); margin-left: 6px; transition: transform 200ms cubic-bezier(0.23, 1, 0.32, 1); }
  .sec > :global(.tog) { margin-left: 6px; }
  .usageslot .tog { transition: transform 200ms cubic-bezier(0.23, 1, 0.32, 1); }
  .sec .tog.up, .usageslot .tog.up { transform: rotate(180deg); }
  @media (prefers-reduced-motion: reduce) { .sec .tog, .usageslot .tog { transition: none; } }
  .card { background: var(--s1); border-radius: var(--angolo); padding: 12px; gap: 6px; }
  .card.waiting { background: var(--s2); }
  .card.r { flex-direction: row; align-items: flex-start; gap: 8px; padding: 12px 12px 12px 0; }
  .card.r .cnt { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 6px; }
  /* Chiuse, tutte della stessa misura anche con tasti o testi diversi (app-sessioni-compatte-06-11, Franz 06/11 20:25); aperte
     secondo il contenuto. */
  .card.r.shut { height: 86px; overflow: hidden; }
  /* «Serve te» (Franz 16/12): il segno «Needs you» nella testa della scheda, ambra; pieno e pulsante sulla prima voce. */
  /* Franz 16/12: Budget dentro Utilizzo, una carta sotto le barre. */
  .budin { margin-top: 8px; padding: 0; overflow: hidden; }
  .dup.need { color: var(--wait); background: color-mix(in srgb, var(--wait) 14%, transparent); }
  .dup.need.first { color: var(--bg); background: var(--wait); }
  /* app-web-animazioni-cpu-26-12: gli anelli su uno strato a parte, dipinto una volta; animato, box-shadow ridipingeva la scheda a ogni
     fotogramma. Il primo cresce di 5 px per lato sotto il testo mentre svanisce (--ox e --oy, misurati da orlo); il respiro somma al 18 %
     fisso un secondo anello che arriva al 45 %: insieme fanno il 55 % di prima. */
  .dup.need { position: relative; isolation: isolate; }
  .dup.need::after { content: ''; position: absolute; inset: 0; z-index: -1; border-radius: inherit; pointer-events: none; }
  .dup.need.first::after { background: var(--wait); opacity: .45; animation: needs-pulse 2s ease-in-out infinite; }
  .shrow .dup.need { padding: 1px 8px; font-size: 10px; line-height: 12px; }
  @keyframes needs-pulse { 0%, 100% { transform: scale(1); opacity: .45; } 50% { transform: scale(var(--ox, 1.1), var(--oy, 1.7)); opacity: 0; } }
  /* Il respiro discreto delle altre: l'anello ambra si accende e si spegne piano. */
  .dup.need:not(.first) { box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 18%, transparent); }
  .dup.need:not(.first)::after { box-shadow: inset 0 0 0 1px var(--wait); opacity: 0; animation: needs-breathe 3.2s ease-in-out infinite; }
  @keyframes needs-breathe { 0%, 100% { opacity: 0; } 50% { opacity: .451; } }
  @media (prefers-reduced-motion: reduce) { .dup.need::after { display: none; } .dup.need:not(.first) { box-shadow: none; } }
  /* app-home-affectui-15-12: con la barra del ramo (Agent Fleet) la scheda chiusa cresce della sua riga, così la riga di stato resta intera. */
  .card.r.shut.shr { height: 104px; }
  .card.r.shut.shr.armed { height: auto; min-height: 104px; }
  /* La chiusura armata nella scheda chiusa (app-pillola-chiusura-24-11): la scheda resta compatta e cresce solo della pillola, che
     sta in fondo sotto la riga (chiusa la scheda ha solo la testata e la riga, i blocchi sono dell'aperta); prima il fondo la tagliava. */
  .card.r.shut.armed { height: auto; min-height: 86px; }
  .card.r.shut.armed .clean { justify-content: flex-start; }
  /* I chip delle richieste in testa alla riga della prossima azione: la scheda chiusa resta della sua misura. */
  .tdchips { display: inline-flex; gap: 6px; margin-right: 8px; vertical-align: 1px; }
  .tdc { flex: none; height: 22px; display: inline-flex; align-items: center; padding: 0 10px; border-radius: 13px; font: 600 13px var(--display); color: var(--tx2); background: var(--s1); border: 1px solid var(--line); white-space: nowrap; }
  .tdc.w { color: var(--wait); border-color: color-mix(in srgb, var(--wait) 50%, transparent); }
  .tdbody { display: flex; flex-direction: column; gap: 8px; cursor: auto; }
  /* Le sottoschede, «Bordo leggero» di Franz (app-superfici-plancia-07-11, 07/11 17:56): dal bordo del contenuto della scheda (12 px,
     sopra il binario) e non dalla colonna del titolo; niente fondo, un bordo tenue, meno margine, il dato sotto il titolo. */
  .card.r .tdbody { margin-left: -48px; }
  .card.r .tdbody :global(.il) { border-radius: 10px; background: none; border: 1px solid var(--s3); }
  .card.r .tdbody :global(.il .row) { padding: 9px 11px; min-height: 0; }
  .card.r .tdbody :global(.il .lead) { width: 18px; margin-right: 6px; }
  .card.r .tdbody :global(.il .top) { flex-direction: column; align-items: flex-start; }
  .card.r .tdbody :global(.il .rt) { margin-left: 0; text-align: left; }
  .card.r .tdbody :global(.il .card) { padding: 0 11px 11px; }
  .card.r .tdbody :global(.h) { padding-left: 12px; }
  /* Il glifo sul centro delle maiuscole del nome (app-suggerimenti-icone-03-11): misurato 2,4 px più in alto con 1 px di margine. */
  .rail { width: 52px; flex: none; display: flex; flex-direction: column; align-items: center; gap: 4px; padding-top: 3.4px; }
  .rt { font: 700 15px/1 var(--display); letter-spacing: .01em; color: var(--tx2); white-space: nowrap; }
  .rt.waiting { color: var(--wait); } .rt.busy { color: var(--busy); } .rt.red { color: var(--red); }
  /* Voce 3, fedele all'originale (Kokonut Thinking text; app-animazioni-fedeli-26-11): un'onda passa sul tempo di chi lavora, lettera per
     lettera: opacità fino a 0,3 a metà di 1,6 s, ease-in-out, 70 ms di scarto per lettera. Ferma con le animazioni ridotte. */
  .rt .wv { animation: rt-wave 1.6s ease-in-out infinite both; white-space: pre; }
  @keyframes rt-wave { 50% { opacity: 0.3; } }
  @media (prefers-reduced-motion: reduce) { .rt .wv { animation: none; } }
  .card.on { box-shadow: inset 0 0 0 1.5px color-mix(in srgb, var(--tx) 45%, transparent); }
  .list { background: var(--s1); border: 1px solid var(--line); border-radius: var(--angolo); overflow: hidden; display: flex; flex-direction: column; }
  .list .card { background: none; border-radius: 0; }
  .list .cw + .cw .card { border-top: 1px solid var(--line); }
  /* app-sessioni-apri-chiudi-17-12: le schede della lista sono trasparenti; mentre una riga entra o esce i vicini le scorrono sopra, e
     senza fondo si vedrebbero i due testi sovrapposti. Col fondo della lista su ogni riga, a riposo, non cambia niente. */
  .list .cw { background: var(--s1); }
  .list .card:hover, .list .card:focus-visible { box-shadow: none; background: var(--s2); }
  .list .card.on { background: var(--s2); box-shadow: none; }
  .after { display: flex; justify-content: flex-end; }
  /* La pillola del filtro del tabellone: il nome del filtro e la × che lo toglie, sopra la lista. */
  .fpill { align-self: flex-start; display: inline-flex; align-items: center; gap: 2px; width: fit-content; margin: 2px 0 6px; padding: 0 2px 0 12px; border: 1px solid var(--line); border-radius: 999px; background: var(--s2); color: var(--tx); font-size: 14px; font-weight: 500; }
  .fpill button { display: grid; place-items: center; width: 36px; height: 36px; border-radius: 50%; color: var(--tx2); cursor: pointer; }
  .fpill button:hover { color: var(--tx); }
  .fpill .ms { font-size: 18px; }
  .top { gap: 8px; min-height: 22px; }
  .name { font: 600 17px/1.2 var(--display); }
  .idc { width: 8px; height: 8px; border-radius: 50%; flex: none; } .idc.sq { border-radius: 2px; }
  .card .top .mono { font: 400 12.5px var(--mono); letter-spacing: 0; color: var(--tx2); max-width: none; }
  /* Nella colonna stretta delle sessioni (quattro colonne, app-home-sessioni-a-se-08-11) il nome tiene il suo posto: cede prima il
     contesto, poi il nome si taglia. */
  .nm { min-width: min(45%, 110px); }
  .card .top .mono { flex: 0 1 auto; min-width: 0; }
  .redtag { display: inline-flex; align-items: center; gap: 5px; font: 500 12.5px var(--mono); color: var(--red); white-space: nowrap; flex: none; }
  .chev { width: 28px; height: 28px; color: var(--tx3); }
  .body { color: var(--tx2); }
  .body.strong { color: var(--tx); font-size: 15.5px; line-height: 1.36; }
  .meta { font: 400 12.5px var(--mono); color: var(--tx2); }
  .meta .tool { color: var(--tx2); margin-right: .6em; }
  .mono2, .okt.mono2 { font-family: var(--mono); }
  .approve, .tonal, .text.mini, .close, .confirm button, .obtn, .ghact { font: 600 15px var(--display); letter-spacing: .02em; }
  .approve.mini, .tonal { min-height: 40px; padding: 0 16px; display: inline-flex; align-items: center; justify-content: center; border-radius: 20px; }
  .tonal { background: var(--s3); color: var(--tx); }
  /* Tasti B (app-sessioni-compatte-06-11, Franz 06/11 18:52: «i tasti a sfondo bianco stonano»): l'azione principale col velo e il
     bordo ambra di Tocca a te, la secondaria tonale. */
  .approve { background: color-mix(in srgb, var(--wait) 14%, transparent); color: var(--wait); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 60%, transparent); }
  .text.mini { color: var(--tx2); }
  .chip { background: var(--s3); color: var(--tx); font: 600 15px var(--display); min-height: 36px; padding: 0 14px; display: inline-flex; align-items: center; border-radius: 18px; }
  /* I tasti di Prossimi restano alti 36 px, l'area di tocco arriva a 48 (app-bug-notte-03-11). */
  .chip { position: relative; } .chip::after { content: ''; position: absolute; inset: -6px 0; }
  .chip.unblock { box-shadow: inset 0 0 0 1.5px color-mix(in srgb, var(--tx) 70%, transparent); }
  .wrows { background: var(--s1); border: 1px solid var(--line); border-radius: 14px; padding: 0; }
  .wrow { gap: 8px; min-height: 52px; padding: 10px 12px 10px 0; }
  .wic { width: 52px; height: auto; border-radius: 0; background: none; flex-direction: column; gap: 4px; display: flex; align-items: center; color: var(--tx2); }
  .wic .ms, .wic svg { color: var(--tx2); }
  .wrow .otext b, .all .otext b { font: 600 17px/1.2 var(--display); color: var(--tx); }
  .wrow .otext small { color: var(--tx2); }
  .wrow .otext small.txt { font: 400 14px/1.35 var(--sans); color: var(--tx2); }
  .wrow .mono { font: 400 12.5px var(--mono); color: var(--tx2); }
  .wrow .mono .sysdot { display: inline-block; margin-right: 6px; vertical-align: 1px; }
  .chevr, .tog { color: var(--tx3); }
  .all { gap: 8px; min-height: 52px; padding: 10px 12px 10px 0; background: var(--s1); border: 1px solid var(--line); border-radius: 14px; color: var(--tx); width: 100%; }
  .all .otext { flex: 1; }
  .gh.cat { margin: 8px 0 0 60px; font: 400 14px var(--sans); letter-spacing: 0; color: var(--tx2); }
  .gh.cat svg, .gh.cat i { display: none; }
  .exp { padding: 2px 12px 12px 60px; }
  .footer.exp { padding: 8px 12px 12px; }
  /* Sistema aperto usa tutta la larghezza come le righe di Utilizzo, senza il rientro della colonna delle icone
     (app-sistema-larghezza-05-11, Franz 05/11 13:29: «decentrata e non sfrutta bene lo spazio»). */
  .exp.full { padding: 10px 14px 14px; }
  /* Le due righe in una griglia sola: le barre finiscono allo stesso punto anche col valore della memoria più lungo. */
  /* La barra non scende sotto 64 px: in una colonna stretta il valore lungo della memoria va a capo invece di schiacciarla. */
  .srows { display: grid; grid-template-columns: 100px minmax(64px, 1fr) minmax(0, auto); }
  .srow { grid-column: 1 / -1; display: grid; grid-template-columns: subgrid; column-gap: 10px; align-items: center; min-height: 44px; padding: 6px 12px 6px 14px; border-top: 1px solid var(--line); }
  .srow:first-child { border-top: 0; }
  .slab { font: 600 15px var(--display); color: var(--tx); white-space: nowrap; }
  .smeter { position: relative; height: 6px; border-radius: 3px; background: var(--s3); }
  .smeter i { position: absolute; inset: 0 auto 0 0; border-radius: 3px; }
  .sval { font: 400 12.5px var(--mono); color: var(--tx); text-align: right; text-wrap: balance; }
  .srows + .exp.full { border-top: 1px solid var(--line); }
  .wnote { padding: 12px 12px 12px 60px; }
  /* Effetto D: la home dà il suo scorrimento alla testata, che si compatta (AppBar). Il tabellone resta sempre pieno: sbiadiva
     scorrendo e diventava illeggibile (Franz 04/11 17:30, app-home-niente-dissolvenza-04-11). */
  .home { scroll-timeline: --home-scroll block; }
  /* Le righe dei Monitoraggi in arrivo dal PC (app-monitoraggi-attesa-10-11), come MonitorsLoading in Kotlin. */
  .monload { display: flex; align-items: center; gap: 8px; min-height: 60px; padding: 10px 12px 10px 0; border-radius: 14px; background: var(--s1); color: var(--tx2); font-size: 14px; white-space: nowrap; overflow: hidden; }
  .monload .spin { width: 52px; flex: none; display: grid; place-items: center; }
  .monload .spin::before { content: ""; width: 14px; height: 14px; border-radius: 50%; border: 2px solid var(--tx3); border-top-color: var(--tx2); animation: monspin .9s linear infinite; }
  @keyframes monspin { to { transform: rotate(360deg); } }
  @media (prefers-reduced-motion: reduce) { .monload .spin::before { animation: none; } }
</style>
