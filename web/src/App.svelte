<script lang="ts">
  import { night as nightOk, reopen as reopenOk, slash as slashOk, typedIn } from './lib/vociAssenti'
  import { tapOf } from './lib/favorites'
  import { FAV_CTX, type FavCtx } from './lib/favContext'
  import { later as undoLater } from './lib/undo.svelte'
  import UndoSnack from './lib/UndoSnack.svelte'
  import { favicons, wanted as wantedFavicons, remembered as rememberedFavicon, keep as keepFavicon, faviconUrl } from './lib/favicons.svelte'
  import { answer as maxAnswer, canSet as canSetMax } from './lib/maxSessions'
  import { gated, type By } from './lib/retryGate'
  import { applyAnswered, live as liveMarks, markAnswer, settle as settleMark, type Answered } from './lib/answered'
  import { locale } from './lib/lang'
  import * as files from './lib/fileActions'
  import { ofSession, seenByPath, withUnseen } from './lib/guardare'
  import { newResults } from './lib/sessionTabs'
  import LavoriSessione from './lib/LavoriSessione.svelte'
  import { keepWorks, loadWorksAll, worksAll, worksAllFailed } from './lib/worksStore.svelte'
  import Insieme from './lib/Insieme.svelte'
  import { going, sessione } from './lib/insieme'
  import type { MenuKind } from './lib/sessionMenu'
  import { coming, failed, media, missed, moving, pages as pageSources, texts, wholes } from './lib/mediaCache.svelte'
  import { capable, moves } from './lib/anteprimeAnimate'
  import { FileQueue } from './lib/fileQueue'
  import { fileKey, firstLines, previewKind, wholeText } from './lib/media'
  import { firstPage } from './lib/pdfPreview'
  import { groups, together } from './lib/shareMulti'
  import { allegatiTarget, type CardFiles } from './lib/allegatiCarta'
  import type { FileAct, Fetched } from './lib/fileActions'
  import { FileStore, sameFile } from './lib/fileStore'
  import { GoneFiles, cannotReduce, fileGone, fileName, reducedFrom, tooLarge } from './lib/fileGone'
  import { zipName } from './lib/zip'
  import { DemoTransport } from './lib/demoTransport'
  import Features from './lib/Features.svelte'
  import DaProvare from './lib/DaProvare.svelte'
  import TiAspettaView from './lib/TiAspettaView.svelte'
  import { WAIT_LANE, waitFileKey, sizeText } from './lib/scelta'
  import { decodeDecisions, decodeMonitor, decodeMonitors, decodeProve, decodeWait, readPage } from './lib/decideDecode'
  import { monitorOf, pollUntil, POLL_S, retryAfter, type RefreshCtx } from './lib/monitors'
  import type { MonitorCard, WaitFile, WaitItem } from './lib/contract'
  import type { DecisionGroup, ProvePage } from './lib/contract'
  import PrimaRaccolta from './lib/PrimaRaccolta.svelte'
  import Seguiti from './lib/Seguiti.svelte'
  import Rendiconti from './lib/Rendiconti.svelte'
  import Pagella from './lib/Pagella.svelte'
  import { decodeConti, type ContiPage } from './lib/conti'
  import { autoOpen as primaAutoOpen } from './lib/primaRaccolta'
  import CinqueMinuti from './lib/CinqueMinuti.svelte'
  import { suggestionNames as suggestionNamesOf } from './lib/slotInfo'
  import { nightTitleParts, okAlso, proveDone } from './lib/decide'
  import { waitGone } from './lib/waitGone'
  import InAppBar from './lib/InAppBar.svelte'
  import { flushSync, setContext, untrack, tick, type Snippet } from 'svelte'
  import type { Attachment } from 'svelte/attachments'
  import { moveInto, offstage, park } from './lib/park'
  import Badge from './lib/Badge.svelte'
  import { morphStart } from './lib/motion'
  import { lift, settle as settleCard } from './lib/cardFx'
  import FoldHead from './lib/FoldHead.svelte'
  import type { PlanciaFold } from './lib/masterSheet'
  import { fly, retractNeck } from './lib/director'
  import type { AgendaPage, Cmd, CmdOp, CmdResult, DonePage, Event, FdRuns, FilmWord, KpiData, PluginsPage, Project, SearchPage, Session, State, TimelinePage, TranscriptEntry, TranscriptPage } from './lib/contract'
  import { older } from './lib/chatFeed'
  import { blankState, decodeChanges, decodeDiff, transcriptArg, afterOnto, withAfterPage, withFirstPage, withTail } from './lib/contract'
  import { cleanEvent } from './lib/alertEvents'
  import { ask } from './lib/changes'
  import { fileArg } from './lib/diff'
  import { advance, prune, status, type PendingStatus, type Sent, type Status, type Upload } from './lib/chatRules'
  import type { Sample } from './lib/quotaHistory'
  import { LocalTransport, localAccess, newCmd, type Transport } from './lib/transport'
  import { LightTransport } from './lib/lightReads'
  import { draftOpen, fetchPublished, reloadFresh, watchVersion } from './lib/newVersion'
  import { CANONICAL, demoFallback, demoLink, demoReason, forget, loadRemote, needsHomeScreen, NO_DATA_MS, realLink, remoteFor, remoteTransport, wantsPairing } from './lib/remoteAccess'
  import { currentSubscription, NoWorker, pushStatus, renewed, subscribe, type PushTrouble } from './lib/push'
  import PairPage from './lib/PairPage.svelte'
  import { approveText, canClear, clearDue, handoffPrompt } from './lib/masterService'
  import { final, follow as followCmd } from './lib/cmdTrack'
  import { toggle } from './lib/speech.svelte'
  import Home from './lib/Home.svelte'
  import Chat from './lib/Chat.svelte'
  import Desk from './lib/Desk.svelte'
  import { decode as decodeCats, top as topOf } from './lib/homeCats'
  import Dash from './lib/Dash.svelte'
  import Plancia from './lib/Plancia.svelte'
  import HomeOrder from './lib/HomeOrder.svelte'
  import Utilizzo from './lib/Utilizzo.svelte'
  import UsagePage from './lib/UsagePage.svelte'
  import SwapPills from './lib/SwapPills.svelte'
  import DeskHead from './lib/DeskHead.svelte'
  import DeskTools from './lib/DeskTools.svelte'
  import DeskNight from './lib/DeskNight.svelte'
  import DeskWork from './lib/DeskWork.svelte'
  import { dashColumns } from './lib/dash'
  import ColumnHead from './lib/ColumnHead.svelte'
  import { t } from './lib/t'
  import HomePane from './lib/HomePane.svelte'
  import MasterSheet from './lib/MasterSheet.svelte'
  import { PREF as SHEET_PREF, readStop, type Stop as SheetStop } from './lib/masterSheet'
  import DockEmbed from './lib/DockEmbed.svelte'
  import { keepViews, panelSession, panelUrl, panelWide } from './lib/panelEmbed'
  import { keepDraft, mayReload, noteError } from './lib/panelGuard'
  import { ridotto } from './lib/molla'
  import { arrivata, chiesto, dove, passa, type Verso } from './lib/passaggio'
  import ChatRotta from './lib/ChatRotta.svelte'
  import { askTab, leaveTab, NO_TABS, tabLine, tabName, tabShown, tabTaken } from './lib/panelTabs'
  import { DOCK_CACHE, dockCacheOf, dockWanted, readDockCache } from './lib/dockEmbed'
  import Lavori from './lib/Lavori.svelte'
  import { NIGHT_TARGET, night as nightCards, setCmd, todayIso } from './lib/recapAgenda'
  import { inProgress as lavoriInProgress } from './lib/lavori'
  import NightAgendaPicker from './lib/NightAgendaPicker.svelte'
  import Guardare from './lib/Guardare.svelte'
  import ResultsRow from './lib/ResultsRow.svelte'
  import PerTe from './lib/PerTe.svelte'
  import PerTeGruppi from './lib/PerTeGruppi.svelte'
  import { canResume, inStandBy } from './lib/standby'
  import { filePending, fileProgress } from './lib/fileProgress.svelte'
  import { boxOpen, boxToggle } from './lib/riquadri.svelte'
  import { applyClosed, openWaits, perTeGroups, readWaits } from './lib/attese.svelte'
  import { splitReplies } from './lib/perTe'
  import { URGENT_BOX } from './lib/urgenti'
  import { boardFilter } from './lib/boardFilter.svelte'
  import { closedIds, isDecide, perSession } from './lib/attese'
  import AppBar, { type Page as PageName } from './lib/AppBar.svelte'
  import RootSheet from './lib/RootSheet.svelte'
  import RootAvviso from './lib/RootAvviso.svelte'
  import RootSetup from './lib/RootSetup.svelte'
  import { daChiedere, doveApprovare, type Dove } from './lib/rootCard'
  import type { RootRequest } from './lib/contract'
  import { creaChiave, firmaScheda, leggiChiave, type Firmato, type InfoRegistrazione, type Registrazione } from './lib/rootWebauthn'
  import { impronta as rootImpronta, b64u } from './lib/rootFirma'
  import HomeBox from './lib/HomeBox.svelte'
  import Page from './lib/Page.svelte'
  import Launch from './lib/Launch.svelte'
  import { allProjects } from './lib/launch'
  import NightPage from './lib/NightPage.svelte'
  import { page as nightPage, showHomeNight, type NightReport } from './lib/night'
  import TodayPanel from './lib/TodayPanel.svelte'
  import { usageRows } from './lib/usageToday'
  import { HEADS_UP, visible as visibleSuggestions } from './lib/suggestions'
  import AvvisiBand from './lib/AvvisiBand.svelte'
  import { readPreview, type Preview } from './lib/closeFinished'
  import Search from './lib/Search.svelte'
  import FrameMeter from './lib/FrameMeter.svelte'
  import { meter } from './lib/meterSwitch.svelte'
  import Settings from './lib/Settings.svelte'
  import Feedback from './lib/Feedback.svelte'
  import LinkMenu from './lib/LinkMenu.svelte'
  import ShrinkOffer from './lib/ShrinkOffer.svelte'
  import FilmSheet from './lib/FilmSheet.svelte'
  import { originalKey, seenKey, wantsLight } from './lib/fileLeggeri'
  import { FILMATO, filmsOn, pronto, readWords, rilette, soleWords, type Foglio } from './lib/filmato'
  import { incoming as attachKind, maxFileBytes, shrinkJpeg } from './lib/shareLimits'
  import { bytesOf, deviceOf, grabTab, parseChoice, parseDraft, relayKind, relayTech, type Draft } from './lib/feedback'
  import AddDevice from './lib/AddDevice.svelte'
  import GuestHome from './lib/GuestHome.svelte'
  import GuestSettings from './lib/GuestSettings.svelte'
  import ShareFlow from './lib/ShareFlow.svelte'
  import SharesPage from './lib/SharesPage.svelte'
  import { pastConversations, type ShareSettings } from './lib/shares'
  import type { Pratica } from './lib/guestHome'
  import { loadTheme, setTheme } from './lib/theme'
  import Queue from './lib/Queue.svelte'
  import AvvisoRichiesta from './lib/AvvisoRichiesta.svelte'
  import { arrived, outOfSight, type Ask } from './lib/inVista'
  import { ring } from './lib/suona'
  import { closeLeft } from './lib/notices'
  import QuotaPanel from './lib/QuotaPanel.svelte'
  import { dataAge } from './lib/utilizzo'
  import Inspector from './lib/Inspector.svelte'
  import ColumnTab from './lib/ColumnTab.svelte'
  import { alert as elsewhereOf, away as awayOf, key as alertKey, keys as alertKeys, type Alert } from './lib/elsewhere'
  import { settled, withoutApproved } from './lib/approvals'
  import { content as elicitContent, inTerminal, openElicitations, type Values } from './lib/elicit'
  import { answerElicit, elicits, visibleElicits } from './lib/elicits.svelte'
  import type { Elicitation, Suggestion } from './lib/contract'
  import { build as devicesOf, linked as linkedDevices } from './lib/devices'
  import { freshness } from './lib/durations'
  import { launchCard, masterOf, masterTarget } from './lib/masterLaunch'
  import { setRate, setVoice } from './lib/speech.svelte'
  import { build as overviewOf } from './lib/overview'
  import ReadingPill from './lib/ReadingPill.svelte'
  import CloseSplash from './lib/CloseSplash.svelte'
  import { closeRefusals, closeSplash, deadlineToKeep, ghostSession, goesHome, Watched, type Leaving } from './lib/closeSplash'
  import { Corsia } from './lib/corsia'
  import { askedSession, askedWait, withoutSession } from './lib/sessionLinks'
  import { afterAnswer, backTo } from './lib/tiAspetta'
  import MonitorView from './lib/MonitorView.svelte'
  import ProvaView from './lib/ProvaView.svelte'
  import { inVerify, provaOf, readProva, type ProvaRead } from './lib/provaLinks'
  import { closedProve, openProve, provaAlreadyDone, staleProve } from './lib/cardLive'
  import { parseAnswer as parseSubagents } from './lib/subagents'
  import { parseFdRuns } from './lib/fdRuns'
  import { monitorsDemo } from './lib/demo'
  import { build, finishedKey, MASTER } from './lib/summary'
  import { nextKey, type ForYouRow } from './lib/masterHome'
  import { since as kpiSince, head as kpiHeadOf, suggestions7d } from './lib/kpi'
  import { add, columns, columnsFromPref, columnsPref, inspect, replace as replaceCol, sharesFromPref, sharesPref, timelineArg, wide as isWide } from './lib/tablet'
  import { refusalText, superseded } from './lib/questionRules'
  import { onPcWindow, setPcOpener, takeLinkClick } from './lib/linkPc'
  import { avvisoPercorso } from './lib/percorsi'
  import { inQuestoPc, setMostraPercorso } from './lib/percorsiPc.svelte'
  import { shouldRead, due, activity, behind, BG_PARALLEL, firstTails, type LastRead, type BgRead } from './lib/readPlan'
  import { of as swipeOf, stable as swipeStable, step as swipeStep, type Pages } from './lib/swipePages'

  const load = (k: string) => { try { return localStorage.getItem(k) } catch { return null } }
  const save = (k: string, v: string) => { try { localStorage.setItem(k, v) } catch { /* resta per la sessione */ } }
  const json = <T,>(k: string, d: T): T => { try { return JSON.parse(load(k) ?? '') as T } catch { return d } }
  const nowS = () => Math.round(Date.now() / 1000)
  const startedAt = Date.now()

  // Strada locale (contratto 1.35) sulla pagina servita dal relay; altrove la strada remota del browser collegato (fase 3),
  // e senza collegamento la pagina che lo fa. Il server di sviluppo e `?demo` mostrano i dati di prova.
  const access = localAccess(new URL(location.href), { get: load, set: save })
  if (access?.clean != null) history.replaceState(null, '', access.clean)
  const store = { get: load, set: save, remove: (k: string) => { try { localStorage.removeItem(k) } catch { /* niente */ } } }
  const remote = access ? null : remoteFor(new URL(location.href), store)
  const pairing = !access && wantsPairing(new URL(location.href), remote)
  const rt = !access && remote ? remoteTransport(remote, store) : null
  // Senza relay e senza collegamento la demo: un PC finto che risponde come quello vero (FakeTransport dell'app).
  const demo = !access && !rt && !pairing ? new DemoTransport() : null
  // app-ospite-12-12: `?demo=ospite` mostra la demo come la vedrebbe un ospite.
  if (demo && new URL(location.href).searchParams.get('demo') === 'ospite') demo.asGuest()
  // Il giro di sicurezza delle letture a riassunto (app-letture-leggere-11-11): ogni 5 minuti, oltre che a ogni cambio.
  let slowTick = $state(0)
  // Letture leggere (app-letture-leggere-11-11): etag su ogni lettura e il conto dei comandi.
  if (access || rt) keepWorks()
  // app-chat-prima-31-12: le letture della home aspettano la prima chat e non occupano mai tutte le connessioni (lib/corsia.ts).
  const corsia = new Corsia()
  const tr: Transport | null = ((raw) => raw ? Object.assign(new LightTransport(raw), { corsia }) : null)(access ? new LocalTransport(access.base, access.token) : rt ?? demo)
  if (tr && (demo || import.meta.env.DEV)) (globalThis as { __cmStats?: unknown }).__cmStats = (tr as LightTransport).stats
  if (tr) setInterval(() => slowTick++, 300_000)
  // La versione nuova (app-web-versione-nuova-11-11): al ritorno in primo piano e ogni 30 minuti, anche nascosta; si ricarica da sola
  // senza niente in corso, altrimenti la riga da toccare. Solo nella build pubblicata, dove /version.json c'è.
  let newVersion = $state(false)
  if (import.meta.env.PROD) watchVersion({ mine: __APP_COMMIT__, fetchPublished, busy: () => draftOpen() || ((tr as LightTransport | null)?.writing ?? 0) > 0, reload: () => void reloadFresh(), offer: () => { newVersion = true } })
  let st = $state<State>(demo ? demo.state : blankState(nowS()))
  // app-web-risposta-toglie-attesa-12-11: lo stato del PC com'è arrivato e le risposte partite; `st` è quello che si vede.
  let rawSt: State = untrack(() => st)
  let marks: Record<string, Answered> = {}
  // app-richiesta-in-vista-22-12: le richieste nuove suonano una volta a pagina aperta; l'avviso resta finché la richiesta è aperta e la sua chat non è a schermo.
  let asks = $state<Ask[]>([]), lastSt: State | null = null
  const seen = (s: State): State => { for (const a of arrived(lastSt, s)) { asks = [...asks.filter(x => x.session !== a.session), a]; ring(a) } closeLeft(lastSt, s); lastSt = s; rawSt = s; marks = liveMarks(marks, s); return applyAnswered(s, marks) }
  /** Una risposta a `name` parte: la voce che aspettava sparisce subito; l'esito del PC dice fino a quando. */
  function answering(name: string): (r: CmdResult | null) => void {
    const m = markAnswer(rawSt, name)
    if (!m) return () => {}
    marks = { ...marks, [name]: m }; st = applyAnswered(rawSt, marks)
    return (r) => { marks = liveMarks(settleMark(marks, name, r), rawSt); st = applyAnswered(rawSt, marks) }
  }
  let ready = $state(!!demo)
  // Il contenuto delle colonne entra con un'assolvenza breve al primo stato (app-avvio-senza-salto-04-11).
  let bootFade = $state(false)
  let down = $state(false)
  let clock = $state(nowS())
  // L'ora delle età e dei conti: quella vera con il relay, quella della fixture nella demo.
  const now = $derived(clock)
  // app-root-approva-07-12: il foglio «Comando di root». Si apre da solo per ogni richiesta nuova in attesa; chiuso senza decidere
  // resta la riga in basso che lo riapre. Dopo la firma segue la stessa scheda fino all'esito.
  let rootAperta = $state<string | null>(null)
  // Nella demo la richiesta che c'è già non salta su all'apertura: resta la riga che la apre.
  const rootViste = new Set<string>(demo ? (demo.state.root ?? []).map(x => x.id) : [])
  const rootDaChiedere = $derived(daChiedere(st.root, now))
  // app-root-dispositivo-28-12: il foglio si apre da solo solo dove si può approvare; altrove l'avviso dice dove. La chiave si rilegge al cambio
  // di pagina (la registrazione è una pagina). Nella demo questo è il browser, non il telefono abilitato; `?root=qui` mostra l'altro ruolo.
  const rootQui = !!demo && new URL(location.href).searchParams.get('root') === 'qui'
  const rootDove = $derived.by((): Dove => { void page; return doveApprovare(st.root_device, demo ? (rootQui ? st.root_device?.id ?? null : 'demo-web') : remote?.uid ?? null, demo ? rootQui : !!leggiChiave()?.confermata) })
  const rootScheda = $derived(rootAperta ? st.root?.find(x => x.id === rootAperta) ?? null : null)
  $effect(() => {
    const nuova = rootDaChiedere.find(x => !rootViste.has(x.id))
    if (rootDove.dove === 'qui' && nuova && !rootAperta) untrack(() => { rootViste.add(nuova.id); rootAperta = nuova.id })
  })
  // Una scheda sparita dallo stato (chiusa da più di un'ora) chiude il foglio.
  $effect(() => { if (rootAperta && !rootScheda) untrack(() => { rootAperta = null }) })
  const rootRegistra = () => { rootAperta = null; openPage('root') }
  // La demo firma per finta: non c'è uno Yoga che verifichi, e la scheda mostra lo stesso percorso.
  const rootFirma = (r: RootRequest): Promise<Firmato> =>
    demo ? Promise.resolve({ ok: true, firma: { tipo: 'webauthn', credential_id: 'demo', authenticator_data: '', client_data_json: '', firma: r.id } }) : firmaScheda(r)
  async function rootCrea(info: InfoRegistrazione, codice: string): Promise<Registrazione> {
    if (!demo) return creaChiave(info, codice)
    const spki = crypto.getRandomValues(new Uint8Array(91))
    return { ok: true, impronta: await rootImpronta(spki), cmd: { arg: info.reg_id, tipo: 'webauthn', spki: b64u.enc(spki), credential_id: 'demo', firma: { tipo: 'webauthn', credential_id: 'demo', authenticator_data: '', client_data_json: '', firma: '' }, attestazione: null } }
  }
  let events = $state<Event[]>(demo ? demo.world.events.map(cleanEvent) : [])
  // Nella demo le conversazioni ci sono già, anche per le pagine accanto della striscia.
  let transcripts = $state<Record<string, TranscriptEntry[]>>(demo ? structuredClone(demo.world.transcripts) : {})
  // I messaggi mandati da qui: lo stato di ognuno viene dal comando (in volo, risposta del PC) e dalla sessione (turno).
  let msgs = $state<Sent[]>(demo ? demo.world.mine.map(([m]) => m) : tr ? prune(json<Sent[]>('cm.sent', []), nowS()) : [])
  let pend = $state<Record<string, PendingStatus>>({})
  let res = $state<Record<string, CmdResult>>({})
  let uploads = $state<Record<string, Upload>>({})
  // Nella demo i messaggi di prova hanno lo stato scritto; quelli mandati adesso seguono le regole, come col relay.
  const demoStatus = new Map(demo?.world.mine.map(([m, x]) => [m.id, x]) ?? [])
  const mine = $derived<[Sent, Status][]>(msgs.map(m => [m, demoStatus.get(m.id)
    ?? status(m, pend[m.id] ?? null, res[m.id] ?? null, st.sessions.find(x => x.name === m.session) ?? null, uploads[m.id] ?? null)]))
  // Le letture della quota delle 5 ore, per il ritmo: le tiene la web app, come QuotaHistory sul telefono.
  let samples = $state<Record<string, Sample[]>>(demo ? demo.world.samples : json('cm.samples', {}))
  // Quello che si è letto o avviato (turni finiti, resoconto, prossimi passi) e i messaggi mandati da qui, per «Per te».
  let read = $state(new Set<string>())
  const sent = $derived(mine.map(([m]) => m))
  // D9 (app-master-avvia-19-11): la master dal flag `sessions[].master`, o dal nome con un relay precedente.
  const master = $derived(masterOf(st.sessions))
  // «Avvia la master» (S1): l'ora del tocco e il rifiuto del relay; si azzerano quando la master compare.
  let launchSent = $state<number | null>(null)
  let launchRefused = $state<string | null>(null)
  $effect(() => { if (master) { launchSent = null; launchRefused = null } })
  const launch = $derived(launchCard(ready ? freshness(st, now) : null, launchSent, launchRefused, now))
  function launchMaster() {
    launchSent = nowS(); launchRefused = null
    run(newCmd('reopen', masterTarget(st.sessions))).then(r => { if (r && !r.ok) launchRefused = r.text })
  }
  // Un comando rifiutato o senza risposta: una riga in basso per qualche secondo.
  let notice = $state<string | null>(null)
  let addDlg: AddDevice | undefined = $state()
  let noticeTimer: ReturnType<typeof setTimeout> | undefined
  /** `sticky`: resta finché non arriva il messaggio dopo (le fasi di un comando che aspetta, app-tasti-riscontro-20-11). */
  function say(text: string, sticky = false) { notice = text; clearTimeout(noticeTimer); if (!sticky) noticeTimer = setTimeout(() => (notice = null), 6000) }

  function record(s: State) {
    const next = { ...samples }
    for (const [acct, q] of Object.entries(s.quota)) {
      if (q.h5 == null || q.stale) continue
      const list = (next[acct] ?? []).filter(x => x.ts >= s.ts - 6 * 3600)
      const last = list.at(-1)
      if (!last || last.pct !== q.h5 || s.ts - last.ts >= 300) list.push({ ts: s.ts, pct: q.h5 })
      next[acct] = list
    }
    samples = next
    if (!demo) save('cm.samples', JSON.stringify(next))
  }

  async function refreshEvents() {
    if (!tr) return
    try {
      // Niente emoji nell'app (Franz, 22/10): gli eventi si puliscono qui, una volta, per tutte le pagine.
      const fresh = (await tr.fetchEvents(events[0]?.ts ?? 0)).map(cleanEvent)
      if (!fresh.length) return
      const keys = new Set(fresh.map(e => e.key))
      events = [...fresh, ...events.filter(e => !keys.has(e.key))].sort((a, b) => b.ts - a.ts).slice(0, 300)
    } catch { /* al prossimo stato */ }
  }

  // app-riapre-chiusa-31-12: quali sessioni si sono viste vive in questa visita (closeSplash.Watched).
  const watched = new Watched()
  const looking = () => { if (document.hidden) watched.stop(); else watched.start(nowS()) }
  looking(); document.addEventListener('visibilitychange', looking)
  setInterval(() => watched.tick(nowS()), 1_000)
  if (tr) {
    tr.subscribe(s => {
      watched.seen(s.sessions.filter(x => x.state !== 'gone').map(x => x.name), nowS())
      // Il primo stato (app-avvio-senza-salto-04-11): le colonne dello scheletro si riempiono, e una colonna salvata che non c'è
      // più esce con la coreografia della home.
      // (Se lo stato arriva già durante l'avvio, prima che la pagina sia pronta, entra e basta.)
      let entered = false
      if (!ready) try {
        if (wide) {
          const gone = cols.filter(n => !s.sessions.some(x => x.name === n))
          bootFade = true; setTimeout(() => (bootFade = false), 1000)
          smooth(() => { st = seen(s); ready = true }, null, gone.length === 1 ? gone[0] : null)
          entered = true
        }
      } catch { /* sotto */ }
      if (!entered) { st = seen(s); ready = true }
      down = false; clock = nowS()
      msgs = msgs.map(m => advance(m, s.sessions.find(x => x.name === m.session) ?? null, nowS()))
      record(s)
      clearsDue(s)
      refreshEvents()
    }, () => { down = true; if (rt) void noData() })
    setInterval(() => (clock = nowS()), 30_000)
    if (rt) setTimeout(() => void noData(), NO_DATA_MS)
  }
  // Mai arrivato uno stato: la demo al posto del vuoto, col suo avviso. Con uno stato già arrivato si resta lì, come oggi.
  async function noData() {
    if (ready || !rt) return
    const denied = await rt.denied()
    if (demoFallback({ hasState: ready, denied, elapsedMs: Date.now() - startedAt })) location.replace(demoLink(denied ? 'denied' : 'offline', new URL(location.href)))
  }
  const demoWhy = demo && loadRemote(store) ? demoReason(new URL(location.href)) : null
  const demoRetry = () => location.replace(realLink(new URL(location.href)))
  const demoPair = () => { forget(store); demoRetry() }
  if (demoWhy === 'offline') addEventListener('online', demoRetry)
  if (demo) document.body.classList.add('demo-on')
  $effect(() => { if (tr && !demo) save('cm.sent', JSON.stringify(msgs)) })

  // Notifiche web push (fase 4), solo sulla strada remota: l'iscrizione si riscrive a ogni avvio, perché il browser può
  // cambiarla; l'interruttore sta nelle Impostazioni e chiede il permesso dal tocco, come vuole Safari.
  const pushable = 'serviceWorker' in navigator && 'PushManager' in globalThis && 'Notification' in globalThis
  const standalone = matchMedia('(display-mode: standalone)').matches || (navigator as { standalone?: boolean }).standalone === true
  let pushOn = $state(false)
  let permission = $state<NotificationPermission>(pushable ? Notification.permission : 'denied')
  let trouble = $state<PushTrouble | null>(null)
  if (rt && pushable) currentSubscription().then(sub => { pushOn = !!sub }, () => {})
  // Quando arriva la chiave del relay, e ogni volta che cambia (app-avvisi-web-31-12): l'iscrizione fatta con un'altra non riceverebbe più niente.
  let withVapid: string | null = null
  $effect(() => {
    const v = st.push?.vapid ?? null
    if (!rt || !pushable || !v || v === withVapid) return
    withVapid = v
    renewed(v).then(doc => { pushOn = !!doc; if (doc) rt.savePush(doc).catch(() => {}) }, async e => { trouble = e instanceof NoWorker ? 'stuck' : 'refused'; pushOn = !!(await currentSubscription().catch(() => null)) })
  })
  const push = $derived(pushStatus({
    remote: !!rt, vapid: st.push?.vapid ?? null, supported: pushable, permission, subscribed: pushOn, trouble,
    homeFirst: needsHomeScreen(navigator.userAgent, standalone, navigator.maxTouchPoints ?? 0),
  }))
  async function setPush(on: boolean) {
    if (!rt) return
    trouble = null
    try {
      if (on && st.push?.vapid) {
        const doc = await subscribe(st.push.vapid)
        permission = Notification.permission
        if (!doc) { say(t.pushFail); return }
        try { await rt.savePush(doc) } catch { trouble = 'unsaved'; say(t.pushFail); return }
        pushOn = true
      } else if (!on) {
        await (await currentSubscription())?.unsubscribe()
        await rt.savePush(null)
        pushOn = false
      }
    } catch (e) { if (on) trouble = e instanceof NoWorker ? 'stuck' : 'refused'; say(t.pushFail) }
  }

  // Contratto 1.37, «Handoff, poi /clear»: il /clear parte a turno finito, una volta sola; dopo 3 ore si lascia perdere.
  let clearAfter = $state<Record<string, number>>(tr && !demo ? json('cm.clear_after', {}) : {})
  // app-tasti-riscontro-20-11 (Franz 20/11 08:35): il tocco dice subito «Mando l'handoff», poi fatto, in coda o il motivo del no; prima
  // il prompt finiva solo nella chat e un invio fallito non diceva niente fuori di lì.
  async function handoff(name: string) {
    const s = st.sessions.find(x => x.name === name)
    if (!s) { say(`✗ ${t.handoffGone(name)}`); return }
    const clear = canClear(st)
    const prompt = handoffPrompt(st, s, clear ? t.ctxHandoffClearPrompt : t.ctxHandoffPrompt)
    if (prompt == null) { say(`✗ ${t.handoffNone(name)}`); return }
    // Le fasi di un comando che non torna (in coda col nome, preso, appeso) le dice track, come per gli altri tasti.
    const id = crypto.randomUUID()
    if (clear) { clearAfter = { ...clearAfter, [name]: nowS() }; if (!demo) save('cm.clear_after', JSON.stringify(clearAfter)) }
    await track({ ...newCmd('prompt', name, prompt), id }, clear ? t.handoffSentClear(name) : t.handoffSent(name), name, () => sendResult(name, prompt, id))
  }
  function clearsDue(s: State) {
    const next = { ...clearAfter }
    let changed = false
    for (const [name, sentAt] of Object.entries(clearAfter)) {
      const due = clearDue(s.sessions.find(x => x.name === name), sentAt)
      if (due) run(newCmd('slash', name, 'clear'))
      if (due || nowS() - sentAt > 3 * 3600) { delete next[name]; changed = true }
    }
    if (changed) { clearAfter = next; if (!demo) save('cm.clear_after', JSON.stringify(next)) }
  }
  // Franz 23/10 21:24: dopo Approva la voce sparisce subito; torna solo se il registro rifiuta (il rifiuto si mostra in basso).
  let okPending = $state(new Set<string>())
  const stShown = $derived(withoutApproved(st, okPending))
  $effect(() => { const s = settled(st, okPending); if (s.size) okPending = new Set([...okPending].filter(x => !s.has(x))) })
  async function approve(task: string, note: string, choice?: string) {
    okPending = new Set([...okPending, task])
    // Contratto 1.81: l'opzione scelta viaggia con l'ok.
    const a = st.approvals.find(x => x.task === task), also = a ? okAlso(a) : undefined
    const r = await run(newCmd('approve', null, task, approveText(note), undefined, choice || also ? { ...(choice ? { choice } : {}), ...(also ? { also } : {}) } : undefined))
    if (r?.ok) say(`✓ ${t.approved}`)
    else okPending = new Set([...okPending].filter(x => x !== task))
  }
  // «Superata» su una carta di scelta (app-scelte-chiudibili-06-11, Franz 06/11 15:06): la carta sparisce subito e l'op
  // `approval_close` (contratto 1.129) la chiude nel registro; ok anche se il compito non aspettava più. Se il relay rifiuta, la
  // carta torna (il motivo in basso, da `run`).
  async function closeApproval(task: string) {
    okPending = new Set([...okPending, task])
    const r = await run(newCmd('approval_close', null, task, t.approvalCloseReason))
    if (r?.ok) say(`✓ ${t.approvalClosed}`)
    else okPending = new Set([...okPending].filter(x => x !== task))
  }
  // Contratto 1.83: la risposta a un server MCP. La scheda sparisce subito e torna solo se il relay rifiuta (il motivo in basso); rimasta
  // nel terminale (1.200) resta mentre il relay scrive, e il motivo di un rifiuto lo dice lei (elicits.svelte.ts).
  async function elicit(e: Elicitation, action: 'accept' | 'decline', values: Values) {
    const c = newCmd('elicit', e.session, e.id, undefined, undefined, { action, ...(action === 'accept' ? { content: elicitContent(e, values) } : {}) })
    if (await answerElicit(e, () => run(c, false, () => inTerminal(e)))) say(`✓ ${t.elicitAnswered}`)
  }
  elicits.answer = (e, action, values) => void elicit(e, action, values)
  const elicitsNow = $derived(visibleElicits(openElicitations(st, now)))
  $effect(() => { elicits.open = elicitsNow; elicits.now = now })
  // Contratto 1.84 (scheda A): la risposta a un suggerimento della master; la voce sparisce subito e torna solo se il relay rifiuta.
  let sugDone = $state(new Set<string>())
  async function suggest(x: Suggestion, action: 'accept' | 'later' | 'never' | 'discuss' | 'choose', choice?: string) {
    // «Parliamone» (Franz 25/10 07:36; contratto 1.88): l'op suggestion con discuss, così il registro la vede; la voce resta
    // per Accetta. Se il relay non la prende, il prompt fisso di prima alla master.
    // Contratto 1.172: per una nota «Heads up» il relay manda Parliamone alla sua sessione, e si apre quella; se non la prende, lo dice.
    const to = x.kind === HEADS_UP && x.session ? x.session : null
    if (action === 'discuss') {
      pick(to ?? MASTER)
      const d = await run(newCmd('suggestion', null, x.id, undefined, undefined, { action }))
      if (!d?.ok) { if (to) say(`✗ ${d?.text ?? t.sugDiscuss}`); else sendTo(MASTER, t.sugDiscussPrompt(x.text)) }
      return
    }
    sugDone = new Set([...sugDone, x.id])
    const r = await run(newCmd('suggestion', null, x.id, undefined, undefined, { action, ...(choice ? { choice } : {}) }))
    if (r?.ok) say(`✓ ${action === 'accept' || action === 'choose' ? (to ? t.sugSentTo(to) : t.sugSent) : action === 'later' ? t.sugHidden : t.sugNeverDone}`)
    else sugDone = new Set([...sugDone].filter(id => id !== x.id))
  }
  const sug = $derived(visibleSuggestions(st, sugDone, now))
  // Contratto 1.84 (B4): prima cosa salva il PC di ognuna, poi la chiusura di quelle che si possono chiudere.
  async function closePreview(names: string[]): Promise<Preview | null> {
    const r = await run(newCmd('close_preview', null, names.join(',')))
    return r?.ok ? readPreview(r.text) : null
  }
  // Contratto 1.161 (issue #4): il dialogo di Chiudi legge `close_preview` per non offrirlo su un lavoro in sottofondo.
  setContext('close-preview', (names: string[]) => (st.ops?.includes('close_preview') ? closePreview(names) : Promise.resolve(null)))
  // app-chiudi-subito-02-12 (contratto 1.170): «Chiudi subito» della finestra di chiusura e della scheda del rifiuto, dopo la conferma.
  setContext('close-now', (name: string) => { if (st.ops?.includes('close')) void arm(name, 'immediate') })
  // app-doppioni-08-12 (contratto 1.174): «Chiudi il doppione» dopo la conferma nella scheda; l'avviso dice l'esito del relay (chiuso, o
  // perché no: aperta in una finestra al PC, non più un doppione…). Un rifiuto lo dice già run.
  setContext('close-duplicate', (name: string) => {
    if (!st.ops?.includes('close_duplicate')) return
    void run(newCmd('close_duplicate', null, name)).then(r => { if (r?.ok) say(`✓ ${r.text}`) })
  })
  // Il relay chiude quelle che può e dice perché le altre restano (`<nome> not closed: <motivo>`): l'avviso conta solo le chiuse.
  async function closeMany(names: string[]) {
    const r = await run(newCmd('close', null, names.join(',')))
    if (!r?.ok) return
    const rf = refusals(r.text)
    const done = names.length - rf.length
    say([...(done > 0 ? [`✓ ${t.closedSaved(done)}`] : []), ...rf.map(x => `✗ ${t.closeRefusedSay(x.name, x.why)}`)].join(' · '))
  }
  /** Contratto 1.120: «Chiudi quando finisce» (after) o «Chiudi comunque» (force, già confermato) dopo un Chiudi rifiutato. */
  async function arm(name: string, when: 'after' | 'force' | 'immediate') {
    const r = await run(newCmd('close', null, name, undefined, undefined, { when }))
    if (!r?.ok) return
    const rf = refusals(r.text)
    if (rf.length) { say(rf.map(x => `✗ ${t.closeRefusedSay(x.name, x.why)}`).join(' · ')); return }
    // «Chiudi subito»: il relay la chiude adesso e lo dice («<nome>: chiusa subito, senza passaggio di consegne»); il pannello segue
    // la chiusura come un Chiudi qualsiasi, che finisce in pochi secondi.
    if (when === 'immediate') { say(`✓ ${r.text.trim().split('\n').pop() ?? name}`); leaving = { name, sentAt: nowS(), delivered: true }; return }
    say(`✓ ${when === 'after' ? t.closeArmedAfter(name) : t.closeArmedForce(name)}`)
    // Quando finisce: la pagina resta com'è e la card lo dice (sessions[].closing); comunque: il pannello segue la chiusura.
    if (when === 'force') leaving = { name, sentAt: nowS(), delivered: true, force: true }
    else if (leaving?.name === name) leaving = null
  }
  /** Contratto 1.90: il tasto di un consiglio del Sistema (sys_kill o close con i nomi); il testo del relay dice cosa ha chiuso. */
  /** Contratto 1.95: l'elenco dei plugin (lettura passiva) e i comandi della sezione; il testo del relay dice com'è andata. */
  async function pluginsLoad(): Promise<PluginsPage | null> {
    const r = await run(newCmd('plugins', null))
    return r?.ok ? JSON.parse(r.text) : null
  }
  const pluginsRun = (op: 'plugin_check' | 'plugin_update' | 'plugin_update_all', arg: string | null) => run(newCmd(op, null, arg ?? undefined))
  async function sysAct(op: string, arg: string) {
    const r = await run(newCmd(op as CmdOp, null, arg))
    if (r?.ok) say(`✓ ${r.text}`)
  }

  /** Un comando al relay; il rifiuto si mostra in basso. */
  /** Contratto 1.80: «Fatto» su una ferma: la richiesta si chiude sul PC (kind e ref, since per una ferma del turno). */
  const attentionDone = (d: { kind: string; ref: string; since?: number }) => track(newCmd('attention_done', null, d.ref, undefined, undefined, { kind: d.kind, since: d.since }), t.tapDone).then(r => !!r?.ok)
  /** app-chiudi-esito-04-11: i «not closed» del relay, col motivo in italiano. */
  const refusals = (text: string) => closeRefusals(text, t.closeBlocked, t.closeRefusedOther)
  /**
   * app-tasti-riscontro-20-11 (Franz 20/11 08:35 e 09:46, «Estendi il controllo ai comandi appesi»): manda un comando da un tasto e
   * dice a che punto è finché non c'è un esito, come tapResult sul telefono (le fasi in cmdTrack.ts, uguali a CmdTrack.kt): «Mando
   * al PC», «Il PC non ha ancora preso il comando», «Il PC ci sta lavorando», l'esito anche tardi, «in coda» col nome della sessione
   * fino alla consegna, e oltre MAX_S «nessuna risposta». `send` cambia il modo di mandare (il prompt passa per la chat).
   */
  async function track(c: Cmd, ok: string, session: string | null = null, send?: () => Promise<CmdResult | null>): Promise<CmdResult | null> {
    if (!tr) { console.info('[cm] comando', c.session, c.op, c.arg, c.text); return null }
    const t0 = tr
    return followCmd({
      send: send ?? (() => t0.send(c)),
      taken: t0.taken ? () => t0.taken!(c.id) : undefined,
      peek: t0.peekResult ? () => t0.peekResult!(c.id) : undefined,
      session: session ? () => st.sessions.find(x => x.name === session) ?? null : undefined,
      now: nowS,
      sleep: ms => new Promise(res => setTimeout(res, ms)),
      onPhase: (ph, r) => say(ph === 'sending' ? t.tapSending : ph === 'not_taken' ? t.trackNotTaken : ph === 'working' ? t.trackWorking
        : ph === 'done' ? `✓ ${ok}` : ph === 'queued' ? (session ? t.trackQueued(session) : t.tapQueued) : ph === 'delivered' ? `✓ ${t.trackDelivered(session ?? '')}`
        : ph === 'refused' ? `✗ ${r ? refusalText(r, c.question ?? null, st.sessions, t.answerAlreadyResolved) : ''}` : `✗ ${t.trackNoAnswer}`, !final(ph)),
    })
  }
  // `quietClose` (app-chiudi-scheda-20-11): il no di una chiusura lo dice una volta sola la carta della chiusura, non anche l'avviso.
  async function run(c: Cmd, quietClose = false, hush?: (text: string) => boolean): Promise<CmdResult | null> {
    if (!tr) { console.info('[cm] comando', c.session, c.op, c.arg, c.text); return null }
    try {
      const r = await tr.send(c)
      // Contratto 1.55: una risposta a una domanda già risolta al PC lo dice in chiaro.
      // Contratto 1.112: una lettura rimpiazzata da una più recente si chiude in silenzio.
      if (!r.ok && !superseded(r) && !waitGone(r.text) && !hush?.(r.text)) {
        // Contratto 1.161 (issue #4): il testo scritto a mano nella casella del PC detto per bene.
        const typed = typedIn(r.text)
        const why = typed ? t.typedRefusal(typed) : refusalText(r, c.question ?? null, st.sessions, t.answerAlreadyResolved)
        const rf = refusals(why)
        // app-carte-stato-vivo-20-11: «prova N: già confermata» vuol dire fatta altrove, non è un errore.
        if (!(quietClose && rf.length) && !provaAlreadyDone(why)) say(`✗ ${rf.length ? rf.map(x => t.closeRefusedSay(x.name, x.why)).join(' · ') : why}`)
      }
      return r
    } catch {
      say(`✗ ${t.noAnswer}`)
      return null
    }
  }

  // La conversazione delle sessioni a schermo: la prima volta le ultime 50 voci, poi solo quelle venute dopo.
  const loadingT = new Set<string>()
  /** Le chat che hanno già la pagina iniziale dall'avvio: solo loro leggono con `after=`. */
  const paged = new Set<string>()
  /** Contratto 1.59: le ultime voci da /tail, senza passare dal relay. Vero se c'erano. */
  async function loadTail(name: string): Promise<boolean> {
    const s = st.sessions.find(x => x.name === name)
    if (!tr?.fetchTail || !s) return false
    const tail = await tr.fetchTail(s.id).catch(() => null)
    if (!tail?.entries.length) return false
    transcripts = { ...transcripts, [name]: withTail(untrack(() => transcripts[name]) ?? [], tail) }
    return true
  }

  // Contratto 1.22: «Carica i messaggi precedenti» in cima alla chat, finché il relay dice che ce ne sono.
  let olderOf = $state<Record<string, boolean>>({})
  // Un clic alla volta per sessione: tre clic di fila (la master con chrome-bridge il 12/11 alle 21:24:40-43) diventavano una lettura
  // sola, ma la sua pagina veniva applicata tre volte; alla seconda non portava più voci nuove, `more` andava a falso e il tasto
  // spariva (app-web-chat-prima-clear-12-11).
  const olderBusy = new Set<string>()
  async function loadOlder(name: string) {
    if (olderBusy.has(name)) return
    olderBusy.add(name)
    try { await loadOlderOnce(name) } finally { olderBusy.delete(name) }
  }
  async function loadOlderOnce(name: string) {
    const first = transcripts[name]?.[0]?.id
    if (!tr || !first) return
    // Il relay tiene una lettura per sessione e la pagina «prima» veniva superata dalla lettura `after` che parte di continuo:
    // non arrivava mai (relay.log 03-04/11, nessun before=) e il tasto si spegneva. Superata, si richiede.
    let r: CmdResult | null = null
    for (let i = 0; i < 4; i++) {
      r = await run(transcriptCmd(name, `50:before=${first}`))
      if (!r || !superseded(r)) break
      await new Promise(res => setTimeout(res, 400 * (i + 1)))
    }
    if (r && superseded(r)) return
    // Franz 23/10 23:17: il tasto carica o sparisce (older): pagina vuota, già nota o rifiutata = niente tasto.
    // Senza risposta (rete, tempo scaduto) o con una risposta che non si legge il tasto resta, per riprovare; un rifiuto lo spegne.
    let page: TranscriptPage | null | undefined
    try { page = !r ? undefined : r.ok ? (JSON.parse(r.text) as TranscriptPage) : null } catch { page = undefined }
    const o = older(transcripts[name] ?? [], page)
    transcripts = { ...transcripts, [name]: o.entries }
    olderOf = { ...olderOf, [name]: o.more }
  }
  // Un risultato di Cerca apre la conversazione nel punto trovato (app-cerca-pagina-03-11): la chat lo porta in vista e lo fa
  // lampeggiare. Contratto 1.127 (app-ricerca-al-punto-06-11, Franz 06/11 01:09: «mi apre semplicemente la master sull'ultimo
  // messaggio»): la pagina attorno alla voce, anche di prima di un /clear, al posto della chat; da lì si scorre in su con
  // «precedenti» e in giù con «successivi», e «Vai in fondo» torna all'ultimo. Finché ci sono voci più nuove la lettura
  // continua delle nuove si ferma, se no riempirebbe la chat da sola. Con un relay di prima: pagine più vecchie finché la
  // voce non c'è, al massimo 8 da 50.
  let focusOf = $state<Record<string, string>>({})
  let newerOf = $state<Record<string, boolean>>({})
  const AROUND_N = 50
  const jumping = new Set<string>()
  function focusOn(name: string, entry: string) {
    // Resta per 3 s: la chat aperta può essere rimontata e la nuova istanza deve trovarlo.
    focusOf = { ...focusOf, [name]: entry }
    setTimeout(() => { if (focusOf[name] === entry) { const { [name]: _, ...rest } = focusOf; focusOf = rest } }, 3000)
  }
  /** «Apri in chat» di un lavoro (contratto 1.184): la voce di quel momento, `at=`; il PC dice quale in `anchor`. */
  async function jumpAt(name: string, at: number) {
    if (!await jumpPage(name, `at=${at}`)) say(t.worksNoChat)
  }
  async function jumpPage(name: string, where: string): Promise<boolean> {
    if (tr) {
      jumping.add(name)
      try {
        const r = await tr.send(transcriptCmd(name, `${AROUND_N}:${where}`)).catch(() => null)
        const p: TranscriptPage | null = r?.ok ? JSON.parse(r.text) : null
        if (p && p.anchor != null) {
          transcripts = { ...transcripts, [name]: p.entries }
          olderOf = { ...olderOf, [name]: !!p.more }
          newerOf = { ...newerOf, [name]: !!p.more_after }
          paged.add(name)
          focusOn(name, p.anchor)
          return true
        }
      } finally { jumping.delete(name) }
    }
    return false
  }
  async function jumpTo(name: string, entry: string) {
    if (await jumpPage(name, `around=${entry}`)) return
    for (let i = 0; i < 40 && !untrack(() => transcripts[name])?.length; i++) await new Promise(r => setTimeout(r, 250))
    for (let i = 0; i < 8; i++) {
      if (untrack(() => transcripts[name])?.some(e => e.id === entry)) { focusOn(name, entry); return }
      if (!untrack(() => olderOf[name])) return
      await loadOlder(name)
    }
  }
  /** «Successivi»: la pagina dopo l'ultima voce; più corta di una pagina intera vuol dire che si è arrivati in fondo. */
  async function loadNewer(name: string) {
    const last = untrack(() => transcripts[name])?.at(-1)?.id
    if (!tr || !last) return
    const r = await run(transcriptCmd(name, `${AROUND_N}:after=${last}`))
    if (!r?.ok) return
    const p: TranscriptPage = JSON.parse(r.text)
    transcripts = { ...transcripts, [name]: withAfterPage(untrack(() => transcripts[name]) ?? [], p) }
    if (p.entries.length < AROUND_N) newerOf = { ...newerOf, [name]: false }
  }
  /** «Vai in fondo»: si lascia il punto trovato e si torna alla pagina delle ultime voci, con la lettura continua. */
  function toLatest(name: string) {
    newerOf = { ...newerOf, [name]: false }
    transcripts = { ...transcripts, [name]: [] }
    paged.delete(name)
    void loadTranscript(name)
  }
  /** Vero quando la lettura è arrivata, anche senza voci nuove. */
  // Contratto 1.82: una conversazione chiusa aperta dalla Notte si legge per sid, in sola lettura.
  let sidOf = $state<Record<string, string>>({})
  // La conversazione chiusa aperta dalla Notte: un riquadro a tutto schermo sopra la pagina, in sola lettura, con ✕.
  let reading = $state<string | null>(null)
  const transcriptCmd = (name: string, arg: string) => {
    const sid = st.sessions.some(x => x.name === name && x.state !== 'gone') ? undefined : sidOf[name]
    return sid ? newCmd('transcript', null, arg, undefined, undefined, { sid }) : newCmd('transcript', name, arg)
  }
  async function loadTranscript(name: string): Promise<boolean> {
    if (!tr || loadingT.has(name) || jumping.has(name) || untrack(() => newerOf[name])) return false
    loadingT.add(name)
    try {
      const have = untrack(() => transcripts[name]) ?? []
      // Franz 28/10 11:02: dopo il riavvio il tail mette solo le ultime voci; la prima lettura chiede comunque la pagina.
      const after = paged.has(name) && have.length > 0
      const r = await tr.send(transcriptCmd(name, transcriptArg(have, paged.has(name))))
      if (!r.ok) {
        if (after && r.text.startsWith('no entry')) { transcripts = { ...transcripts, [name]: [] }; paged.delete(name) }
        return false
      }
      const p: TranscriptPage = JSON.parse(r.text)
      // Arrivata mentre la chat saltava al punto di un risultato: la pagina attorno vince.
      if (jumping.has(name) || untrack(() => newerOf[name])) return true
      if (!after || p.reset) { olderOf = { ...olderOf, [name]: !!p.more }; paged.add(name) }
      if (after && !p.entries.length && !p.reset) return true
      // Sulla lista di adesso, non su quella di quando la lettura è partita: una pagina «prima» arrivata nel frattempo resta in testa
      // (app-web-chat-prima-clear-12-11).
      const cur = untrack(() => transcripts[name]) ?? []
      transcripts = { ...transcripts, [name]: after ? afterOnto(have, cur, p) : withFirstPage(cur, p) }
      return true
    } catch { return false /* al prossimo stato */ } finally { loadingT.delete(name); if (!untrack(() => tried[name])) tried[name] = true }
  }

  // Da 840 px la plancia con le colonne, come il tablet; sotto, una colonna sola come il telefono.
  let width = $state(window.innerWidth)
  // app-web-dentro-mensola-27-12: nel pannello del desktop (`?s=NOME&panel=1`) c'è la sola chat di quella sessione, a ogni larghezza.
  // Il pannello tiene una pagina sola: `#NOME` passa a quella sessione, e l'indirizzo torna subito `?s=NOME&panel=1`.
  let panel = $state(panelSession(location.search, location.hash))
  let panelViews = $state<string[]>([])
  function showPanel(first = false, n = panelSession(location.search, location.hash)) {
    if (!n) return
    const was = untrack(() => panel)
    if (was && was !== n) panelTabs = leaveTab(untrack(() => panelTabs), was)
    panel = n; panelViews = keepViews(untrack(() => panelViews), n); if (!first) page = null
    if (!location.hash.startsWith('#/')) history.replaceState(history.state, '', panelUrl(n, location.search))
    clearTimeout(frontTimer); frontTimer = setTimeout(checkFront, 600)
  }
  // app-cambio-sessione-30-12: al ritorno il cambio è già nella pagina (indirizzo, chat davanti, quella di prima `inert`), poi si vede il passaggio
  // (passaggio.ts). La chat non ancora letta mostra le sagome col campo spento; `tried` dice che la prima lettura è finita, anche a vuoto.
  let tried = $state<Record<string, true>>({})
  const waitsChat = (n: string) => !!panel && transcripts[n] === undefined && !tried[n]
  const views = () => [...document.querySelectorAll<HTMLElement>('.panelpage > [data-panel]')]
  let late: { name: string } & Verso | null = null
  function changePanel(x: { name: string } & Verso, hash = false) {
    const all = views(), was = dove(all), old = all.find(v => !v.inert) ?? null, from = panel
    flushSync(() => { if (hash) showPanel(); else { showPanel(false, x.name); history.replaceState(history.state, '', panelUrl(x.name, location.search)) } })
    if (panel === from && old) return
    const how = { ...x, name: panel!, mosso: x.mosso && !ridotto() }, now = views().find(v => !v.inert) ?? null, ready = !waitsChat(panel!)
    late = ready ? null : how
    passa(old, now, was, how, ready)
  }
  $effect(() => {
    if (!panel || waitsChat(panel)) return
    untrack(() => { if (late?.name === panel) arrivata(views().find(v => !v.inert) ?? null, late); late = null })
  })
  if (untrack(() => panel)) (window as unknown as { supervisorPassa?: (name: unknown, x?: unknown) => boolean }).supervisorPassa = (name, x) => {
    const ask = chiesto(name, x)
    if (!ask) return false
    if (ask.name !== panel || page) changePanel(ask)
    return true
  }
  // app-pannello-chat-ferma-30-12: dopo un cambio la chat davanti dev'essere quella scelta, guardando la pagina e non lo stato, che era giusto anche il 30/12.
  let frontTimer: ReturnType<typeof setTimeout> | undefined
  const local = (): Storage | null => { try { return localStorage } catch { return null } }
  const frontChat = () => document.querySelector<HTMLElement>('.panelpage > [data-panel]:not([inert])')?.dataset.panel ?? null
  const errorAt = (e: unknown) => noteError(local(), e, { at: Date.now(), front: panel ? frontChat() : null, asked: panel })
  function checkFront() {
    if (!panel || page || frontChat() === panel) return
    errorAt(new Error('chat ferma'))
    staleChat()
  }
  function staleChat() { if (mayReload(local(), Date.now())) location.reload(); else say(t.panelStuck, true) }
  /** Quello che parte da una chat del pannello parte solo se è la sessione scelta; un testo fermato resta nella sua bozza. */
  const own = <A extends unknown[], R>(name: string, f: (...a: A) => R) => (...a: A): R => {
    if (!panel || name === panel) return f(...a)
    if (typeof a[0] === 'string' && f.length === 1) keepDraft(local(), panel, a[0])
    errorAt(new Error('invio fermato: ' + name)); staleChat()
    return undefined as R
  }
  addEventListener('error', (e) => { if (!String(e.message).startsWith('ResizeObserver loop')) errorAt(e.error ?? e.message) })
  addEventListener('unhandledrejection', (e) => errorAt(e.reason))
  // app-pannello-schede-29-12: la testata del pannello chiede una tendina e legge dalla console quale è aperta (regole in panelTabs.ts).
  // La funzione c'è da subito, prima dello stato: la richiesta aspetta la chat.
  let panelTabs = $state.raw(NO_TABS)
  const panelLarge = panelWide(location.search, location.hash)
  const panelTab = $derived(panel ? tabShown(panelTabs, panel) : 'chat')
  $effect(() => { if (panel) console.info(tabLine(panel, panelTab)) })
  untrack(() => {
    if (!panel) return
    (window as unknown as { supervisorPannello?: (name: unknown, tab: unknown) => boolean }).supervisorPannello = (name, tab) => {
      const next = askTab(panelTabs, name, tab)
      if (!next) return false
      panelTabs = next
      if (name === panel && page) openPage(null) // un file o una scheda sopra la chat coprirebbe la tendina
      return true
    }
  })
  const wide = $derived(isWide(width) && !panel)
  // app-chat-prima-31-12: nel pannello la home non si vede, e le sue letture partono solo se si apre una pagina.
  const homeReads = $derived(!panel || !!page)
  // `?s=nome` (notifiche e Telegram, Franz 21/10 19:04) o `#nome` apre quella sessione (link diretto, e i provini).
  const linked = askedSession(location.search, location.hash)
  // Contratto 1.130: `#/attesa/<id>` apre la scheda «Ti aspetta», dal link nel testo della master o di una sessione e da fuori.
  let waitId = $state<string | null>(askedWait(location.hash))
  // Da Tocca a te: il tocco su una voce che aspetta apre la sua scheda.
  // La pagina da cui si è aperta la scheda: Indietro e una risposta tornano lì; aperta da un link, la home (app-ti-aspetta-lista-chiusa-08-11).
  let waitFrom = $state<PageName | null>(null)
  // I Monitoraggi (app-monitoraggi-09-11, contratto 1.132): nella demo i dati dei mockup; col relay le schede dall'op `monitors`,
  // rilette quando `/state.monitors` dice che c'è un valore nuovo; senza monitoraggi la sezione non c'è. La scheda aperta, per id:
  // dalla home, da un link `#/monitor/<id>` o da un suggerimento; una scheda che l'elenco non ha ancora si legge da sola.
  let monitors = $state<MonitorCard[] | null>(demo ? monitorsDemo() : null)
  // app-rendiconti-2-02-11 (contratto 1.103): la pagina dei conti si legge all'avvio, se il relay ha l'op: Rendiconti la mostra e la
  // Pagella c'è solo con righe da 10 casi in su. Un mese o un cliente toccati la rileggono.
  let contiPage = $state<ContiPage | null>(null), contiFailed = $state(false), contiAsked = false
  async function loadConti(mese: string | null, project: string | null) {
    const r = await run(newCmd('conti', null, mese, undefined, undefined, project ? { project } : undefined))
    const p = readPage(r, decodeConti, contiPage); contiPage = p.page; contiFailed = p.failed
  }
  const askDraft = async (mese: string, project: string) => {
    const r = await run(newCmd('conti_azione', null, mese, undefined, undefined, { project, device: 'web' }))
    return r ? { ok: r.ok, text: r.text } : null
  }
  $effect(() => { if (homeReads && st.ops?.includes('conti') && !contiAsked) { contiAsked = true; void loadConti(null, null) } })
  // app-favicon-siti-18-11 (contratto 1.153): una lettura `favicon` per impronta, poi la copia nel browser; un'impronta nuova è
  // un'icona nuova. Una lettura fallita si riprova al cambio di stato dopo.
  const faviconAsked = new Set<string>()
  $effect(() => {
    for (const h of wantedFavicons(st)) {
      if (favicons.has(h) || faviconAsked.has(h)) continue
      const mem = rememberedFavicon(h)
      if (mem) { favicons.set(h, mem); continue }
      faviconAsked.add(h)
      void run(newCmd('favicon', null, h)).then(r => { const u = r ? faviconUrl(h, r.ok, r.text) : null; if (u) keepFavicon(h, u); else faviconAsked.delete(h) })
    }
  })
  let monitorOne = $state<MonitorCard | null>(null)
  let monitorId = $state<string | null>(monitorOf(location.hash))
  let monitorFrom = $state<PageName | null>(null)
  const openMonitor = (id: string) => { if (page !== 'monitor') monitorFrom = page; monitorId = id; openPage('monitor') }
  const closeMonitor = () => { const to = monitorFrom; monitorId = null; monitorFrom = null; if (location.hash.startsWith('#/monitor/')) history.replaceState(null, '', location.pathname + location.search); openPage(to) }
  // La lettura delle schede riprova finché arrivano (app-monitoraggi-attesa-10-11, Franz 10/11 15:12: «Perché da app non vedo la scheda
  // monitoraggi?»): il comando restava in fila sul relay 23-51 s e la lettura si arrendeva; intanto la sezione c'è già dal riassunto.
  // Ogni tentativo aspetta quanto una pagina (resultTimeoutMs); il successivo parte dopo retryAfter. In silenzio: niente «✗» a ogni giro.
  // Un rifiuto: per una scheda sola (non c'è più) si smette, per l'elenco si riprova. Una lettura più nuova ferma quella di prima.
  const quiet = async (c: Cmd): Promise<CmdResult | null> => { try { return tr ? await tr.send(c) : null } catch { return null } }
  const nap = (ms: number) => new Promise(r => setTimeout(r, ms))
  let monitorsRead = 0
  async function readMonitorsPatiently<T>(arg: string | null, decode: (raw: string) => T, mine: () => boolean): Promise<T | null> {
    for (let a = 0; mine() && tr; a++) {
      const r = await quiet(newCmd('monitors', null, arg))
      if (!mine()) return null
      if (r?.ok) { const { page } = readPage(r, decode, null); if (page) return page }
      else if (r && arg) return null
      await nap(retryAfter(a) * 1000)
    }
    return null
  }
  // Si rileggono quando cambia il loro riassunto nello stato, non a ogni stato (app-letture-leggere-11-11: ogni 30 s circa dal relay.log),
  // e al giro di sicurezza dei 5 minuti, con l'etag.
  const monitorsSig = $derived(JSON.stringify([st.monitors ?? null, !!st.ops?.includes('monitors')]))
  $effect(() => {
    void monitorsSig; void slowTick
    const sum = untrack(() => st.monitors), can = untrack(() => st.ops?.includes('monitors'))
    if (demo || !can || !homeReads) return
    if (!sum?.n) { untrack(() => { monitors = null }); return }
    const mine = ++monitorsRead
    void readMonitorsPatiently(null, decodeMonitors, () => mine === monitorsRead).then(page => { if (page) monitors = page.items })
  })
  let monitorOneRead = 0
  $effect(() => {
    const id = monitorId
    if (!id || demo || untrack(() => monitors)?.some(x => x.id === id)) return
    const mine = ++monitorOneRead
    void readMonitorsPatiently(id, decodeMonitor, () => mine === monitorOneRead && monitorId === id).then(page => { if (page && monitorId === id) monitorOne = page })
  })
  const monitorShown = $derived(monitors?.find(x => x.id === monitorId) ?? (monitorOne?.id === monitorId ? monitorOne : null))
  // «Aggiorna adesso» (app-monitoraggi-aggiorna-10-11, contratto 1.133): il tocco manda `monitor_refresh` con l'id; la risposta è la scheda
  // che gira e prende il posto della vecchia, poi la si rilegge ogni POLL_S secondi finché gira, al più fino a `timeout_s`; un rifiuto resta
  // in una riga. Nella demo il primo monitoraggio si aggiorna e gli altri no: il giro dura qualche secondo e poi il tasto resta spento.
  // I componenti leggono tutto dal contesto `monitor-refresh` (MonitorRefresh.svelte), come MonitorRefreshUi in Kotlin.
  const refreshCtx = $state<RefreshCtx>({ ops: null, now: Math.floor(Date.now() / 1000), asked: [], failed: {}, onRefresh: (id: string) => void refreshMonitor(id) })
  setContext('monitor-refresh', refreshCtx)
  $effect(() => { refreshCtx.ops = demo ? ['monitors', 'monitor_refresh'] : (st.ops ?? null) })
  $effect(() => { const h = setInterval(() => { refreshCtx.now = Math.floor(Date.now() / 1000) }, 1000); return () => clearInterval(h) })
  const putMonitor = (c: MonitorCard) => { if (monitors) monitors = monitors.map(x => (x.id === c.id ? c : x)); if (monitorOne?.id === c.id) monitorOne = c }
  const pause = (ms: number) => new Promise(r => setTimeout(r, ms))
  async function refreshMonitor(id: string) {
    if (refreshCtx.asked.includes(id)) return
    refreshCtx.asked = [...refreshCtx.asked, id]
    refreshCtx.failed = Object.fromEntries(Object.entries(refreshCtx.failed).filter(([k]) => k !== id))
    try {
      if (demo) {
        const c = monitors?.find(x => x.id === id)
        if (!c?.refreshable) return
        const s = Math.floor(Date.now() / 1000)
        putMonitor({ ...c, refresh: { state: 'running', started: s, ended: null, rc: null, message: null, retry_at: null, timeout_s: 60 } })
        refreshCtx.asked = refreshCtx.asked.filter(x => x !== id)
        await pause(4000)
        const e = Math.floor(Date.now() / 1000)
        putMonitor({ ...c, at: e, refresh: { state: 'ok', started: s, ended: e, rc: 0, message: null, retry_at: e + 20, timeout_s: 60 } })
        return
      }
      const r = await run(newCmd('monitor_refresh', null, id))
      if (!r?.ok) { refreshCtx.failed = { ...refreshCtx.failed, [id]: r?.text?.trim() || t.monitorRefreshFailed }; return }
      let card = decodeMonitor(r.text)
      putMonitor(card)
      refreshCtx.asked = refreshCtx.asked.filter(x => x !== id)
      const until = pollUntil(card, Math.floor(Date.now() / 1000))
      while (card.refresh?.state === 'running' && Math.floor(Date.now() / 1000) < until) {
        await pause(POLL_S * 1000)
        const x = await run(newCmd('monitors', null, id))
        if (x?.ok) { card = decodeMonitor(x.text); putMonitor(card) }
      }
    } catch {
      refreshCtx.failed = { ...refreshCtx.failed, [id]: t.monitorRefreshFailed }
    } finally {
      refreshCtx.asked = refreshCtx.asked.filter(x => x !== id)
    }
  }
  // La scheda di una prova (app-prova-link-10-11, contratto 1.134): da «prova #N» in un messaggio o da `#/prova/<n>`. La lettura riprova
  // finché il PC risponde, in silenzio; un rifiuto o un relay di prima si dicono nella scheda. Nella demo, dall'elenco delle prove.
  let provaId = $state<number | null>(provaOf(location.hash))
  let provaRead = $state<ProvaRead | null>(null)
  let provaFrom = $state<PageName | null>(null)
  // Una prova da fare che Verifica elenca si apre lì, sulla sua scheda e senza la pagina di mezzo (app-prova-link-diretta-10-11, Franz
  // 10/11 22:57); le chiuse restano sulla pagina di dettaglio. `proveFocus` si scorda lasciando Verifica.
  let proveFocus = $state<string | null>(null)
  const openProva = (n: number) => {
    if (inVerify(n, todoProve)) { if (location.hash.startsWith('#/prova/')) history.replaceState(history.state, '', location.pathname + location.search); provaId = null; provaFrom = null; proveFocus = String(n); openPage('prove'); return }
    if (page !== 'prova') provaFrom = page; provaId = n; openPage('prova')
  }
  // L'elenco può arrivare dopo il link (l'app aperta da `#/prova/<n>`): allora si passa a Verifica appena c'è.
  $effect(() => { const n = provaId; if (page === 'prova' && n != null && inVerify(n, todoProve)) untrack(() => openProva(n)) })
  $effect(() => { if (page !== 'prove') untrack(() => { proveFocus = null }) })
  const closeProva = () => { const to = provaFrom; provaId = null; provaFrom = null; if (location.hash.startsWith('#/prova/')) history.replaceState(null, '', location.pathname + location.search); openPage(to) }
  // Le prove citate nelle chat come schede compatte (app-prova-scheda-in-chat-11-11): una lettura per prova con l'etag, poi la cache;
  // riletta solo dopo Ok o Non va dalla scheda. Una lettura senza risposta riprova al più tre volte, poi la scheda resta «in arrivo».
  let provaCards = $state<Record<number, ProvaRead | null>>({})
  async function provaCardRead(n: number) {
    for (let a = 0; a < 3 && tr; a++) {
      const r = await quiet(newCmd('prove', null, String(n)))
      if (r) { provaCards[n] = readProva(r.ok, r.text); return }
    }
  }
  setContext('prova-cards', {
    read: (n: number) => provaCards[n],
    ask: (n: number) => { if (n in provaCards) return; provaCards[n] = null; void provaCardRead(n) },
    open: (n: number) => openProva(n),
    ok: async (n: number) => { const r = await run(newCmd('prova', null, String(n), undefined, undefined, { result: 'ok' })); void provaCardRead(n); return proveDone(r?.ok ?? null, r?.text) },
    ko: async (n: number, why: string) => { const r = await run(newCmd('prova', null, String(n), why, undefined, { result: 'ko' })); void provaCardRead(n); return !!r?.ok },
    closedProve: () => closedProveNow,
  })
  // Le richieste citate nelle chat come schede compatte (app-scheda-scelta-12-11, contratto 1.137): una lettura `attesa` con `archive`
  // per id, poi la cache; una lettura senza risposta riprova al più tre volte, poi la scheda resta «in arrivo»; un rifiuto (un relay
  // di prima, per una richiesta già chiusa) lascia il link. Si rileggono quando una risposta parte da qui e quando cambiano le
  // richieste aperte nello stato (una risposta da un altro dispositivo): solo quelle che la cache dice ancora aperte.
  let waitCards = $state<Record<string, WaitItem | 'gone' | null>>({})
  async function waitCardRead(id: string) {
    for (let a = 0; a < 3 && tr; a++) {
      const r = await quiet({ ...newCmd('attesa', null, id), archive: true })
      if (!r) continue
      if (superseded(r)) continue
      try { waitCards[id] = r.ok ? decodeWait(r.text) : 'gone' } catch { waitCards[id] = 'gone' }
      return
    }
  }
  const sameCard = (a: WaitItem, b: WaitItem) => a.id === b.id || (!!a.card_id && a.card_id === b.card_id)
  const waitCardsRefresh = (only?: WaitItem) => { for (const [id, w] of Object.entries(waitCards)) if (w && w !== 'gone' && (only ? sameCard(w, only) : (w.state ?? 'open') === 'open')) void waitCardRead(id) }
  setContext('wait-cards', {
    read: (id: string) => waitCards[id],
    ask: (id: string) => { if (id in waitCards) return; waitCards[id] = null; void waitCardRead(id) },
    open: (id: string) => openWait(id),
    file: (f: WaitFile) => fileAction(f.session ?? null, f.path, 'preview', waitFileKey(f)),
    openFile: (f: WaitFile) => fileAction(f.session ?? null, f.path, 'open', waitFileKey(f)),
  })
  const openWids = $derived([...st.approvals.map(a => a.wid), ...(st.attention ?? []).map(a => a.wid)].filter(Boolean).sort().join(','))
  let seenWids: string | null = null
  $effect(() => { const now = openWids; if (seenWids != null && seenWids !== now) untrack(() => waitCardsRefresh()); seenWids = now })
  let provaReading = 0
  $effect(() => {
    const n = provaId
    provaRead = null
    if (n == null) return
    const mine = ++provaReading
    void (async () => {
      for (let a = 0; mine === provaReading && tr; a++) {
        const r = await quiet(newCmd('prove', null, String(n)))
        if (mine !== provaReading) return
        if (r) { provaRead = readProva(r.ok, r.text); return }
        await nap(retryAfter(a) * 1000)
      }
    })()
  })
  const openWait = (w: string) => { waitFrom = backTo(waitFrom, page); waitId = w; openPage('attesa') }
  // app-attesa-dopo-scelta-17-11: fuori dalla scheda verso la sessione della voce o la home, mai verso la pagina di partenza.
  const leaveWait = (session: string | null) => { waitId = null; waitFrom = null; if (location.hash.startsWith('#/attesa/')) history.replaceState(null, '', location.pathname + location.search); openPage(null); if (session) pick(session) }
  const closeWait = () => { const to = waitFrom; waitId = null; waitFrom = null; if (location.hash.startsWith('#/attesa/')) history.replaceState(null, '', location.pathname + location.search); openPage(to) }
  $effect(() => {
    const onHash = () => { if (panel && !location.hash.startsWith('#/')) { changePanel({ name: '', verso: 0, mosso: false }, true); return } const w = askedWait(location.hash); if (w) openWait(w); const m = monitorOf(location.hash); if (m) openMonitor(m); const pn = provaOf(location.hash); if (pn != null) openProva(pn) }
    // Un link nel testo apre la scheda dentro l'app, senza ricaricare la pagina.
    const onClick = (e: MouseEvent) => {
      const a = (e.target as Element | null)?.closest?.('a[href]') as HTMLAnchorElement | null
      const hash = a ? new URL(a.href, location.href).hash : ''
      const w = askedWait(hash), m = monitorOf(hash), pn = provaOf(hash)
      if (!w && !m && pn == null) return
      e.preventDefault(); if (w) openWait(w); else if (m) openMonitor(m); else if (pn != null) openProva(pn)
    }
    window.addEventListener('hashchange', onHash); document.addEventListener('click', onClick, true)
    return () => { window.removeEventListener('hashchange', onHash); document.removeEventListener('click', onClick, true) }
  })
  // app-link-pc-09-12 (contratto 1.175): nella finestra dell'app sul PC (il suo uid in state.pc_devices) un link esterno lo apre il relay
  // nel browser del PC, «Il tuo Chrome», invece del profilo «Supervisor» della finestra; un rifiuto lo apre come prima.
  const pcWindow = $derived(!demo && onPcWindow(st, remote?.uid))
  $effect(() => {
    setPcOpener(pcWindow ? async (url: string) => !!(await run(newCmd('open_url', null, url), false, () => true))?.ok : null)
    return () => setPcOpener(null)
  })
  // app-percorsi-in-dolphin-31-12: dalla finestra di questo PC, pannello compreso, un percorso in codice si mostra in Dolphin.
  const percorsiQui = $derived(!demo && inQuestoPc(st, remote?.uid, !!access))
  $effect(() => {
    setMostraPercorso(percorsiQui ? async (p: string) => {
      const r = await run(newCmd('show_path', null, p), false, () => true)
      if (!r) return
      const a = avvisoPercorso(r, { cartella: t.pathGoneFolder, niente: t.pathGone })
      if (a !== null) say(a ?? `✗ ${r.text}`)
    } : null)
    return () => setMostraPercorso(null)
  })
  $effect(() => {
    const onLink = (e: MouseEvent) => { takeLinkClick(e, location.origin) }
    document.addEventListener('click', onLink, true); document.addEventListener('auxclick', onLink, true)
    return () => { document.removeEventListener('click', onLink, true); document.removeEventListener('auxclick', onLink, true) }
  })
  const known = (n: string) => (!!tr && !demo) || st.sessions.some(s => s.name === n && s.state !== 'gone')

  // La master vive nella home, nel suo foglio (mai una pagina a parte); dentro Studio (`dock`) lo stesso foglio a tutta larghezza
  // (app-posizioni-sistema-27-11 gruppo 6).
  // Franz 24/10 09:41 (Studio, strada A): `/embed` è la sola chat della master, incorporata da studio.francescosorrentino.com.
  const embed = /^\/embed(\.html)?$/.test(location.pathname)
  // `/embed?dock=1` (studio-dock-coerente-24-10): il foglio della master, su fondo trasparente, dentro Studio.
  const dock = dockWanted(location.pathname, location.search)
  // Dentro Studio la riga del foglio parte dall'ultima vista (dockEmbed.ts), finché il relay non risponde; poi si aggiorna da sé.
  const dockCached = dock ? readDockCache<Session, TranscriptEntry>(load(DOCK_CACHE)) : null
  $effect(() => { const e = transcripts[MASTER]; if (dock && master && e) save(DOCK_CACHE, dockCacheOf(master, e)) })
  // app-posizioni-sistema-27-11 gruppo 4: la master è un foglio, riga · metà · intera (lib/masterSheet.ts, MasterSheet), al posto della
  // sua barra e delle posizioni di prima. `masterOpen` resta «la conversazione si vede», cioè metà o intera, e `sheetFull` dice quale
  // delle due; l'ultima misura si ricorda, una preferenza sola (cm.master_sheet), alla riga se non c'è.
  const sheetSaved = readStop(load(SHEET_PREF))
  let masterOpen = $state(linked === MASTER || embed || sheetSaved !== 'row')
  let sheetFull = $state(sheetSaved === 'full')
  const sheetAt = $derived<SheetStop>(!masterOpen ? 'row' : sheetFull ? 'full' : 'half')
  function setSheet(s: SheetStop) { masterOpen = s !== 'row'; if (s !== 'row') sheetFull = s === 'full' }
  $effect(() => { const s = sheetAt; if (!embed && !dock) save(SHEET_PREF, s) })
  // app-posizioni-sistema-27-11 gruppo 5: via le posizioni di prima (lato, misure, sotto la home, Home in riga, il tasto tondo, la barra
  // in fondo). Le loro preferenze si tolgono in silenzio; il foglio ne ha una sola (cm.master_sheet).
  for (const k of ['cm.master_left', 'cm.master_under', 'cm.master_stack_h', 'cm.master_wide', 'cm.master_w', 'cm.home_row', 'cm.home_row_since']) store.remove(k)
  // Col movimento ridotto niente onda né volo (waveDelays, setCols).
  const reducedMotion = () => typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches
  // Gli ultimi 32 px della home che scorre sfumano verso il fondo (app-home-sfuma-sopra-master-04-11, Franz 04/11 18:57), solo
  // finché sotto c'è altro; in fondo l'ultima riga si legge intera. Una maschera sul bordo, mai l'opacità delle righe.
  function fadeEnd(top: HTMLElement) {
    const check = () => {
      const s = top.querySelector<HTMLElement>('section.home')
      if (s) s.classList.toggle('fade-end', s.scrollTop + s.clientHeight < s.scrollHeight - 2)
    }
    top.addEventListener('scroll', check, true)
    const ro = new ResizeObserver(check); ro.observe(top)
    const mo = new MutationObserver(check); mo.observe(top, { childList: true, subtree: true })
    check()
    return { destroy() { top.removeEventListener('scroll', check, true); ro.disconnect(); mo.disconnect() } }
  }

  // Telefono: la sessione aperta, o la home.
  let open = $state<string | null>(linked != null && known(linked) && linked !== MASTER ? linked : null)
  // Chiusa una sessione, la sua pagina non sparisce (Franz, 08/10 18:06): resta com'era l'ultima volta, chiusa, sotto il
  // pannello di chiusura (`CloseSplash`), che dopo 3 s riporta alla home o toglie la colonna.
  let leaving = $state<Leaving | null>(null)
  // app-chiudi-subito-02-12 (contratto 1.170): la `closing.deadline` vista resta nella chiusura, così il tetto dei tempi è quello del relay
  // anche quando `closing` sparisce (closeSplash.cap).
  $effect(() => {
    const l = leaving
    if (!l) return
    const d = deadlineToKeep(st.sessions.find(x => x.name === l.name), l)
    if (d != null) leaving = { ...l, deadline: d }
  })
  let lastSeen = $state<Record<string, Session>>({})
  $effect(() => { const next = { ...untrack(() => lastSeen) }; for (const x of st.sessions) next[x.name] = x; lastSeen = next })
  const ghost = (n: string): Session => ghostSession(n, lastSeen)
  const session = $derived(st.sessions.find(s => s.name === open) ?? (open && open !== MASTER ? ghost(open) : null))
  // `always`: per le card della home, che dicono «chiusa alle» anche se nel frattempo non si guardava.
  const splashOf = (n: string, column = false, always = false) => {
    // In colonna una gone non resta: conta come chiusa.
    const ss = column ? st.sessions.filter(x => x.state !== 'gone') : st.sessions
    const g = st.sessions.find(x => x.name === n && x.state === 'gone')
    return closeSplash(n, ss, leaving, g ?? lastSeen[n] ?? null, now, always || watched.has(n, leaving))
  }
  // Tornando alla home la pagina vola al contrario verso la card della sessione appena chiusa, in cima alle sessioni, che resta
  // un attimo e poi si richiude (Franz, 08/10 18:59): le due hanno lo stesso view-transition-name.
  let justClosed = $state<{ s: Session; line: string } | null>(null)
  let justTimer: ReturnType<typeof setTimeout> | undefined
  const showClosed = (x: Session, at: number, ms: number) => {
    justClosed = { s: { ...x, state: 'gone', question: null }, line: t.justClosedLine(new Date(at * 1000).toLocaleTimeString(locale, { hour: '2-digit', minute: '2-digit' })) }
    clearTimeout(justTimer)
    justTimer = setTimeout(() => smooth(() => { justClosed = null }), ms)
  }
  const splashHome = () => {
    const o = open
    const ph = o ? splashOf(o) : null
    const x = o ? (st.sessions.find(y => y.name === o) ?? lastSeen[o]) : null
    smooth(() => {
      if (ph?.kind === 'closed' && x) showClosed(x, ph.at, 2_500)
      if (leaving?.name === o) leaving = null
      open = null
    })
  }
  // app-riapre-chiusa-31-12: finita mentre non si guardava, o già chiusa quando la pagina si apre, si va dritti alla home, e l'indirizzo non la nomina più.
  let openedAlive: string | null = linked
  $effect.pre(() => {
    const o = open
    if (!ready || panel) return
    if (!o) { openedAlive = null; return }
    const x = st.sessions.find(y => y.name === o) ?? null
    if (x && x.state !== 'gone') { openedAlive = o; return }
    if (goesHome(x, true, untrack(() => watched.has(o, leaving)), openedAlive === o)) untrack(() => smooth(() => { if (x) showClosed(x, x.since, 6_000); if (leaving?.name === o) leaving = null; open = null }))
  })
  function forgetLink() {
    if (!ready || panel || !linked || open === linked || heldCols.includes(linked) || st.sessions.some(x => x.name === linked && x.state !== 'gone')) return
    if (askedSession(location.search, location.hash) === linked) history.replaceState(history.state, '', withoutSession(location.pathname, location.search, location.hash))
  }
  $effect(() => forgetLink())
  // Chiusa da una card della home, senza la sua pagina a schermo (Franz 24/10 13:20): la card dice «si sta chiudendo» e,
  // uscita la sessione, in cima resta la card «chiusa alle HH:MM» più a lungo, perché qui non c'è stato il pannello.
  $effect(() => {
    const l = leaving
    if (!l || open === l.name || (wide && cols.includes(l.name))) return
    const ph = splashOf(l.name, false, true)
    if (ph?.kind !== 'closed') return
    const x = st.sessions.find(y => y.name === l.name) ?? untrack(() => lastSeen[l.name])
    untrack(() => smooth(() => { if (x) showClosed(x, ph.at, 6_000); leaving = null }))
  })
  // Contratto 1.169 (app-chiusura-esito-02-12): la card della home dice anche quando la chiusura armata non riesce, come il pannello.
  const failedClose = $derived.by(() => {
    const l = leaving
    if (!l || l.refused) return null
    const p = splashOf(l.name)
    return p?.kind === 'refused' ? { name: p.name, why: p.late ? t.closeFailedLate : p.why, armable: false } : null
  })

  // Plancia: le colonne scelte (le prime tre senza una scelta salvata), le larghezze in dodicesimi, il lato della home.
  // Le colonne sono le sessioni della lista, senza la master: una master rimasta fra le scelte salvate si toglie da sé.
  const summary = $derived(build(st, sent, now, read))
  const live = $derived(summary.rows.map(r => r.session.name).filter(n => n !== MASTER))
  // Tocca a te dentro le sessioni (app-sessioni-compatte-06-11, Franz 06/11 18:28-20:25): le decisioni e le verifiche di una
  // sessione aperta stanno nella sua scheda; in Tocca a te resta solo quello che non è di una sessione aperta. Le pagine si leggono
  // quando cambiano i loro totali nello stato, non a ogni spinta.
  type ProvaItem = ProvePage['groups'][number]['prove'][number]
  let todoDec = $state<DecisionGroup[]>([]), todoProve = $state<ProvaItem[]>([])
  const liveSet = $derived(new Set(live))
  const sessOfTask = (task: string) => st.commitments?.find(c => c.task === task)?.session ?? null
  const provaSession = (p: ProvaItem) => p.session ?? sessOfTask(p.task)
  // app-riall-1-dati-16-11 (contratto 1.151): la lista unica di ciò che aspetta la persona, riletta quando `state.attese.rev` cambia;
  // le voci chiuse altrove escono subito. Con un relay senza `state.attese` tutto resta come prima.
  const unified = $derived(!!st.attese)
  const uItems = $derived(unified ? openWaits() : null)
  // app-carte-stato-vivo-20-11: le schede delle prove nella chat leggono le aperte da qui; quelle che mostrano ancora da fare una prova
  // non più aperta si rileggono, e l'esito letto decide come appaiono. Le schede delle richieste si rileggono anche a ogni `attese.rev`.
  const openProveNow = $derived(uItems ? openProve(uItems) : null)
  const provaSeenOpen = new Set<number>()
  let closedProveNow = $state<Set<number>>(new Set())
  $effect(() => {
    const open = openProveNow
    untrack(() => {
      for (const n of open ?? []) provaSeenOpen.add(n)
      closedProveNow = closedProve(provaSeenOpen, open)
      for (const n of staleProve(Object.fromEntries(Object.entries(provaCards).map(([k, r]) => [k, r?.kind === 'found' ? r.prova : null])), closedProveNow)) void provaCardRead(n)
    })
  })
  let waitRev: string | null = null
  $effect(() => { const rev = st.attese?.rev ?? null; if (waitRev != null && rev !== waitRev) untrack(() => waitCardsRefresh()); waitRev = rev })
  let askedRev: string | null = null
  $effect(() => { const rev = st.attese?.rev ?? null; if (!rev || rev === askedRev || !tr) return; askedRev = rev; untrack(() => void readWaits(run)) })
  $effect(() => { const ids = closedIds(st); if (ids.length) untrack(() => applyClosed(ids)) })
  // app-riall-2-viste-16-11 (direzione A, Franz 16/11): Dalla master per sessione con le stesse righe di «Per te» nella sessione, e il numero
  // sono quelle righe. Aperta da sola quando una voce aspetta la persona, chiusa a mano finché non ne arriva una nuova, come «Per te»
  // nella sessione. app-per-te-solo-scelte-26-12: i risultati non visti non ci stanno più, sono solo in «Risultati».
  // Franz 16/12 pomeriggio (via master): una sessione sta solo in Sessioni. Le sue reply escono da «Per te» e vanno sotto la sua riga
  // (perTe.splitReplies); in «Per te» restano Decidi, Prova e le reply senza sessione.
  const perTeSplit = $derived(unified ? splitReplies(perTeGroups()) : { groups: [], replies: {} })
  const perTeG = $derived(perTeSplit.groups)
  const perTeRows = $derived(perTeG.reduce((n, g) => n + g.voci.length, 0))
  // La sessione con una reply aperta aspetta Franz da quella più vecchia: sta in cima a Sessioni col segno NEEDS YOU. Gli ok che «Per te»
  // elenca già non tornano in Lavori.
  const perTeWait = $derived(Object.fromEntries(Object.entries(perTeSplit.replies).map(([n, v]) => [n, Math.min(...v.map(x => x.since))])))
  const perTeTasks = $derived(new Set((uItems ?? []).map(w => w.task).filter((x): x is string => !!x)))
  // app-standby-per-te-26-11 (contratto 1.163): i compiti messi da parte col tasto «Stand by», in fondo a «Per te»; «Riprendi» col relay che lo sa fare.
  const standbyList = $derived(inStandBy(st.commitments))
  const standbyOk = $derived(canResume(st.ops))
  const perTeWaiting = $derived(perTeG.flatMap(g => g.voci.map(v => v.key)))
  const PER_TE_HOME = '·dalla-master'
  const perTeOpen = $derived(boxOpen(PER_TE_HOME, 'perte', perTeWaiting))
  const perTeToggle = () => boxToggle(PER_TE_HOME, 'perte', perTeWaiting)
  // app-schede-urgenti-28-12: le urgenti tengono aperta anche Bacheca, che di base è chiusa.
  const urgentKeys = $derived(perTeG.flatMap(g => g.voci.filter(v => v.wait.urgency).map(v => v.key)))
  const urgentOpen = $derived(boxOpen(URGENT_BOX, 'perte', urgentKeys))
  let perTeFocus = $state<{ session: string; n: number; at: number } | null>(null)
  /** «anche in Dalla master ›» e il numero sullo schermo largo: il gruppo della sessione in Dalla master; false se lì non si vede. */
  function toMaster(session: string): boolean {
    if (wide && !document.querySelector('[data-testid="home-per-te"], [data-testid="per-te-gruppi"]')) return false
    if (!wide) { openPage(null); smooth(() => { open = null }) }
    if (!perTeOpen) perTeToggle()
    perTeFocus = { session, n: (perTeFocus?.n ?? 0) + 1, at: Date.now() }
    return true
  }
  const todo = $derived.by(() => {
    if (uItems) return perSession(uItems.filter(w => !!w.session && liveSet.has(w.session)))
    const out: Record<string, { d: number; v: number }> = {}
    for (const g of todoDec) for (const i of g.items) if (i.session && liveSet.has(i.session)) (out[i.session] ??= { d: 0, v: 0 }).d++
    for (const p of todoProve) { const s = provaSession(p); if (s && liveSet.has(s)) (out[s] ??= { d: 0, v: 0 }).v++ }
    return out
  })
  const decOfSession = (g: DecisionGroup) => g.items.some(i => !!i.session && liveSet.has(i.session))
  // La testata di «Dalla master»: quello che Franz ha da fare fuori dalle sessioni aperte; i suggerimenti sono contesto.
  const fromMaster = $derived({ todo: uItems ? perTeRows : todoDec.filter(g => !decOfSession(g)).length + todoProve.filter(p => { const s = provaSession(p); return !(s && liveSet.has(s)) }).length + (st.prima_raccolta ? 1 : 0), sug: sug.shown.length })
  // Si rileggono quando cambia il loro riassunto nello stato, non a ogni stato (app-letture-leggere-11-11: 137 letture l'ora a testa con
  // uno stato ogni 30 s); `slowTick` le rilegge comunque ogni 5 minuti, con l'etag la risposta è corta se non è cambiato niente.
  const todoSig = $derived(JSON.stringify([st.decisions ?? null, st.prove ?? null]))
  $effect(() => {
    void todoSig; void slowTick
    if (!tr) return
    untrack(() => {
      void run(newCmd('decisioni', null)).then(r => { const { page } = readPage(r, decodeDecisions, null); if (page) todoDec = page.groups })
      void run(newCmd('prove', null)).then(r => { const { page } = readPage(r, decodeProve, null); if (page) todoProve = page.groups.flatMap(g => g.prove) })
    })
  })
  // La colonna di una sessione appena chiusa resta sotto il pannello di chiusura finché il pannello non la toglie.
  let heldCols = $state<string[]>([])
  let shownCols: string[] = []
  $effect.pre(() => {
    const l = live
    untrack(() => {
      const next = [...heldCols.filter(n => !l.includes(n)), ...shownCols.filter(n => !l.includes(n) && !heldCols.includes(n) && watched.has(n, leaving))]
      if (next.length !== heldCols.length || next.some((n, i) => n !== heldCols[i])) heldCols = next
    })
  })
  const dropCol = (n: string) => smooth(() => { heldCols = heldCols.filter(x => x !== n); if (leaving?.name === n) leaving = null }, null, n)
  let pinned = $state<string[] | null>(columnsFromPref(load('cm.columns')))
  if (linked != null && known(linked) && linked !== MASTER) pinned = add(pinned ?? columns(null, live), linked)
  // Prima della risposta del relay le colonne sono quelle salvate, con lo scheletro al loro posto (app-avvio-senza-salto-04-11):
  // mai la plancia su quattro colonne per prima.
  const seenCols = columnsFromPref(load('cm.columns_seen'))
  const cols = $derived(ready ? columns(pinned, [...live, ...heldCols]) : (pinned ?? seenCols ?? []).filter(n => n !== MASTER))
  // Le colonne che si vedevano, per il prossimo avvio anche senza una scelta salvata.
  $effect(() => { if (ready) save('cm.columns_seen', columnsPref(cols)) })
  $effect(() => { shownCols = cols })
  let shares = $state(sharesFromPref(load('cm.shares'), 0))
  $effect(() => { if (shares.length !== cols.length) shares = sharesFromPref(load('cm.shares'), cols.length) })
  let homeRight = $state(load('cm.home_right') === '1')
  // La barra del titolo nostra: solo nella web app installata con Window Controls Overlay acceso (`?wco=1` la simula).
  const wcoApi = (navigator as Navigator & { windowControlsOverlay?: EventTarget & { visible: boolean } }).windowControlsOverlay
  const wcoForced = new URLSearchParams(location.search).has('wco')
  let wco = $state(wcoForced || !!wcoApi?.visible)
  wcoApi?.addEventListener('geometrychange', () => { wco = wcoForced || !!wcoApi?.visible })
  $effect(() => { document.body.classList.toggle('wco', wco) })
  $effect(() => { document.body.classList.toggle('wcodesk', wco && wide) })
  // Il clic su una scheda porta il cursore nel campo di quella colonna.
  const focusColumn = (name: string) => document.querySelector<HTMLTextAreaElement>(`[data-col="${CSS.escape(name)}"] textarea`)?.focus()
  // I dettagli della prima colonna accanto alle colonne: dalle Impostazioni, spenti di default (Franz, 04/10 14:40).
  let details = $state(load('cm.details') === '1')
  const rowOf = $derived(Object.fromEntries(summary.rows.map(r => [r.session.name, r])))
  // La riga di una colonna appena chiusa, com'era: la sua testata resta finché il pannello non toglie la colonna.
  let rowSeen = $state<Record<string, (typeof summary.rows)[number]>>({})
  $effect(() => { rowSeen = { ...untrack(() => rowSeen), ...rowOf } })
  const headRow = (n: string) => rowOf[n] ?? (heldCols.includes(n) && rowSeen[n] ? { ...rowSeen[n], session: lastSeen[n] ? ghost(n) : rowSeen[n].session } : null)

  // Il cambio con la transizione del browser, quando c'è (Chrome): niente ridisegni continui.
  // Con la pagina nascosta niente transizione: il browser la interrompe e la promessa rifiutata finiva in console (15/10).
  // `morph`: aprendo o chiudendo una pagina, la voce premuta diventa la pagina e ci torna (morphStart in motion.ts).
  let reflowN = 0
  // `focus`: la sessione che entra o esce dalle colonne; la sua scheda e la sua colonna sono la stessa cosa nel cambio.
  const smooth = (go: () => void, morph: 'open' | 'back' | null = null, focus: string | null = null): ViewTransition | null => {
    if (!document.startViewTransition || document.hidden) { go(); return null }
    const m = morph ? morphStart(morph) : null
    // Nella vista larga la home si riposiziona scheda per scheda, una sola coreografia nei due versi
    // (app-home-riposiziona-animata-04-11, `html.reflow` in v3.css).
    const reflow = wide && !m
    const delays = reflow ? waveDelays() : null
    if (reflow) { reflowN++; document.documentElement.classList.add('reflow'); oneName(focus) }
    const vt = document.startViewTransition(m ? async () => { m.before(); go(); await tick(); m.after() } : reflow ? async () => { go(); await tick(); oneName(focus) } : go)
    for (const p of [vt.ready, vt.finished, vt.updateCallbackDone]) p.catch(() => {})
    if (delays?.size) vt.ready.then(() => waveApply(delays), () => {})
    if (m) vt.finished.catch(() => {}).finally(m.done)
    if (reflow) vt.finished.catch(() => {}).finally(() => {
      if (--reflowN > 0) return
      document.documentElement.classList.remove('reflow')
      for (const el of document.querySelectorAll<HTMLElement>('[data-vt], .desk .col[data-col]')) { el.style.removeProperty('view-transition-name'); el.style.removeProperty('view-transition-class') }
    })
    return vt
  }
  // I nomi del cambio, prima e dopo: un nome doppio annulla tutta la transizione, quindi il secondo resta senza. La sessione
  // `focus` è una cosa sola: la sua colonna se c'è, se no la sua scheda, così aprendo la scheda si espande nella colonna e
  // chiudendo la colonna rientra nella scheda, mentre le altre scivolano al loro posto.
  // A onda (app-effetti-movimenti-04-11, punto 6): ogni scheda parte un poco dopo quella sopra e a sinistra, 18 ms a passo e al
  // massimo 160, così il riposizionamento corre come un'onda dall'angolo in alto a sinistra. I ritardi stanno in uno stile della
  // transizione, tolto alla fine; la scheda che diventa colonna parte subito.
  // L'onda senza toccare i fogli di stile (app-fluidita-06-11): prima si leggeva lo stile calcolato di ogni scheda e si scriveva
  // uno <style> con un ritardo per gruppo, poi lo si toglieva; ogni cambio di foglio rifaceva lo stile di tutta la pagina (fino a
  // 1 s a CPU 4x). Ora l'ordine viene dai nomi (data-vt) e dalle posizioni, e i ritardi vanno alle animazioni della transizione.
  function waveDelays(): Map<string, number> {
    const m = new Map<string, number>()
    if (reducedMotion()) return m
    const els = [...document.querySelectorAll<HTMLElement>('[data-vt]')].map(el => ({ n: el.dataset.vt!, r: el.getBoundingClientRect() }))
      .filter(x => x.n && !x.n.startsWith('col-') && x.r.width > 0 && x.r.bottom > 0 && x.r.top < window.innerHeight)
      .sort((a, b) => (a.r.top + a.r.left / 3) - (b.r.top + b.r.left / 3))
    els.forEach((x, i) => { if (!m.has(x.n)) m.set(x.n, Math.min(160, i * 18)) })
    return m
  }
  function waveApply(delays: Map<string, number>) {
    for (const a of document.documentElement.getAnimations({ subtree: true })) {
      const pe = (a.effect as KeyframeEffect | null)?.pseudoElement ?? ''
      const n = /^::view-transition-group\((.+)\)$/.exec(pe)?.[1]
      const d = n == null ? undefined : delays.get(n) ?? delays.get(n.replace(/\\(.)/g, '$1'))
      if (d) a.effect?.updateTiming({ delay: d })
    }
  }
  function oneName(focus: string | null) {
    const seen = new Set<string>()
    for (const el of document.querySelectorAll<HTMLElement>('[data-vt]')) {
      const n = el.dataset.vt!
      if (seen.has(n)) el.style.setProperty('view-transition-name', 'none'); else { seen.add(n); el.style.removeProperty('view-transition-name') }
    }
    if (document.documentElement.matches('.fx-open, .fx-close')) for (const el of document.querySelectorAll<HTMLElement>('.desk .col[data-col]')) {
      if (el.dataset.col === focus) continue
      el.style.setProperty('view-transition-name', `col-${el.dataset.col!.replace(/[^A-Za-z0-9_-]/g, '_')}`)
      el.style.setProperty('view-transition-class', 'home-reflow fx-col')
    }
    if (!focus) return
    const col = document.querySelector<HTMLElement>(`.desk .col[data-col="${CSS.escape(focus)}"]`)
    const el = col ?? document.querySelector<HTMLElement>(`[data-sess="${CSS.escape(focus)}"][data-vt]`)
    if (!el) return
    el.style.setProperty('view-transition-name', `col-${focus.replace(/[^A-Za-z0-9_-]/g, '_')}`)
    el.style.setProperty('view-transition-class', 'home-reflow fx-focus')
  }
  // La sessione che entra o esce, se è una sola.
  const changed = (a: string[], b: string[]) => { const d = [...a.filter(x => !b.includes(x)), ...b.filter(x => !a.includes(x))]; return d.length === 1 ? d[0] : null }
  // La scheda che diventa colonna (app-effetti-movimenti-04-11, punto 1, cardFx.ts): `from` è la scheda toccata, che prima si
  // alza col collo; senza (il +, una ricerca, un avviso) solo lo split. Chiudendo, l'inverso più svelto e la scheda che riassorbe.
  async function setCols(c: string[], focus: string | null = changed(cols, c), from: HTMLElement | null = null) {
    const opening = focus != null && c.includes(focus) && !cols.includes(focus)
    const closing = focus != null && cols.includes(focus) && !c.includes(focus)
    const fx = wide && (opening || closing) && !reducedMotion() && !document.hidden
    if (!fx) { smooth(() => { pinned = c; save('cm.columns', columnsPref(c)) }, null, focus); return }
    // Il regista solo da plancia a plancia (seconda colonna, chiusura di una fra più): lì il volo è identico a quello della
    // transizione. Fra cruscotto e plancia, nei due versi, resta la View Transition: il cruscotto vecchio sfuma mentre le schede
    // attraversano lo schermo, e il regista non lo rifà (fotogrammi del 06/11, scelta B della master).
    if (!cols.length || !c.length) { await viaTransition(c, focus, opening, closing, from); return }
    if (opening) preChat = focus
    let done = () => {}
    if (opening && from) {
      // La colonna vicina al posto nuovo si tende verso di lui.
      const at = c.indexOf(focus!), near = c[at - 1] ?? c[at + 1]
      const el = near ? document.querySelector<HTMLElement>(`.desk .col[data-col="${CSS.escape(near)}"]`) : null
      done = await lift(from, el, c[at - 1] ? 1 : -1)
    }
    // La chat della colonna che arriva è già montata (preChat), e il volo non si ferma per lei (app-volo-web-taratura-05-11).
    // Il regista (lib/director.ts, app-fluidita-06-11) al posto della View Transition: stessi effetti, solo transform e opacity.
    await fly({ focus: focus!, opening, card: () => (opening ? from : null) ?? cardOf(focus!), go: async () => { retractNeck(); done(); pinned = c; save('cm.columns', columnsPref(c)); await tick() } })
    preChat = null
    if (closing) { const el = cardOf(focus!); if (el) settleCard(el) }
  }
  // Dalla home piena alla prima colonna e ritorno (app-sessioni-apri-chiudi-17-12, Franz 17/12 dal desktop: chiudendo l'ultima
  // sessione la scheda compariva enorme e per mezzo secondo lo schermo restava quasi nero). Prima la scheda volava nella colonna e
  // le schede della home nei loro posti nuovi, con le fotografie stirate (flatten); qui niente volo: le due aree del banco, il
  // cruscotto o la colonna (`desk-cols`) e la master o la home stretta (`desk-home`), hanno la stessa misura prima e dopo e cambiano
  // contenuto in fila. Quello che esce sfuma in fretta, quello che entra arriva come una riga che si apre (proposta 1: da 0,96 e
  // 4 px più su, la molla di casa accorciata a 300 ms); chiudendo, la colonna se ne va così all'indietro in 190 ms, accelerando
  // (scelta di Franz). Tempi e curve in v3.css, `html.fx-edge-in` e `html.fx-edge-out`.
  async function viaTransition(c: string[], focus: string | null, opening: boolean, _closing: boolean, _from: HTMLElement | null) {
    if (!document.startViewTransition) { pinned = c; save('cm.columns', columnsPref(c)); return }
    if (opening) preChat = focus
    const root = document.documentElement
    // Proposta 3 (scelta da Franz il 17/12): testata e corpo della colonna sono gruppi a sé, e arrivano o se ne vanno in cascata.
    const parts = (on: boolean) => {
      const col = focus ? document.querySelector<HTMLElement>(`.desk .col[data-col="${CSS.escape(focus)}"] .column`) : null
      const head = col?.firstElementChild as HTMLElement | null, body = col?.querySelector<HTMLElement>('.cbody') ?? null
      for (const [el, n] of [[head, 'edge-head'], [body, 'edge-body']] as const) if (el) el.style.viewTransitionName = on ? n : ''
    }
    root.classList.add(opening ? 'fx-edge-in' : 'fx-edge-out')
    if (!opening) parts(true)
    const vt = document.startViewTransition(async () => { if (!opening) parts(false); pinned = c; save('cm.columns', columnsPref(c)); await tick(); if (opening) parts(true) })
    for (const p of [vt.ready, vt.finished, vt.updateCallbackDone]) p.catch(() => {})
    let over = false
    const end = () => {
      if (over) return
      over = true
      // La colonna arrivata non rifà la sua dissolvenza d'ingresso quando la classe se ne va (data-shown, Desk.svelte).
      for (const el of document.querySelectorAll<HTMLElement>('.desk .col[data-col]')) el.dataset.shown = ''
      root.classList.remove('fx-edge-in', 'fx-edge-out')
      parts(false)
      preChat = null
    }
    void vt.finished.catch(() => {}).finally(end)
    // Il paracadute se `finished` non arriva: ben oltre i 470 ms del passaggio più lungo, anche su una macchina lenta (a 1200 ms, con
    // le animazioni rallentate per registrarle, toglieva le classi a metà e la scena vecchia ripartiva con la dissolvenza del browser).
    void vt.ready.catch(() => {}).finally(() => setTimeout(end, 2500))
  }
  // La scheda di una sessione nella home, se si vede.
  function cardOf(name: string): HTMLElement | null {
    const el = document.querySelector<HTMLElement>(`[data-sess="${CSS.escape(name)}"][data-vt]`)
    const r = el?.getBoundingClientRect()
    return r && r.width > 0 && r.bottom > 0 && r.top < window.innerHeight ? el : null
  }
  // Dal trascinamento niente View Transition: sfumerebbe due fotografie della plancia invece di far scorrere la colonna lasciata
  // fino al suo posto (Franz 03/11 22:50: «al rilascio c'è uno scatto»); il movimento lo fa la transizione di `left` in Desk.
  function dropCols(c: string[]) { pinned = c; save('cm.columns', columnsPref(c)) }
  function setShares(s: number[]) { shares = s; save('cm.shares', sharesPref(s)) }
  // Aprire una sessione (da «Per te», da una ricerca, dal controller della lettura): la master si espande nella home,
  // le altre entrano in colonna sulla plancia o diventano la pagina sul telefono.
  // Le colonne ridotte a striscia (Desk) e quella da riaprire: una striscia non si legge, quindi per l'avviso non è a schermo.
  let deskStrips = $state(new Set<string>()), deskFront = $state<{ name: string } | null>(null)
  const askShown = $derived(outOfSight(asks, st, { page: page != null, wide, open, cols, strips: deskStrips }))
  function pick(name: string) {
    // Aprire una sessione la toglie da «Hanno finito», come nell'app.
    const o = st.sessions.find(x => x.name === name)?.outcome
    if (o && !read.has(finishedKey(name, o.at))) read = new Set([...read, finishedKey(name, o.at)])
    if (panel) { if (name !== panel) location.replace('#' + encodeURIComponent(name)); else openPage(null) }
    else if (name === MASTER || name === master?.name) smooth(() => { masterOpen = true; open = null })
    else if (wide) setCols(add(cols, name), name, cardOf(name))
    else smooth(() => { open = name })
  }
  // Le pagine del menu: sul telefono al posto della home, sulla plancia al posto delle colonne.
  // `?page=diary` apre una pagina (link diretto, e i provini).
  const asked = new URLSearchParams(location.search).get('page')
  // «diary» e «recap» nei link vecchi aprono la pagina unica Lavori (22/10).
  const askedPage = asked === 'diary' || asked === 'recap' ? 'lavori' : asked
  // Da guardare (contratto 1.106): la pagina di tutti i risultati o di una sessione, e il risultato da aprire.
  let watchSession = $state<string | null>(null), watchOpenId = $state<string | null>(null)
  let page = $state<PageName | null>(askedWait(location.hash) ? 'attesa' : monitorOf(location.hash) ? 'monitor' : provaOf(location.hash) != null ? 'prova' :askedPage && ['launch', 'lavori', 'night', 'search', 'settings', 'homeorder', 'queue', 'box-aspetta', 'box-lavoro', 'box-esiti'].includes(askedPage) ? (askedPage as PageName) : null)
  // La pagina Notte (specifica del 07/10, approvata alle 21:50): il rapporto si chiede al PC con l'op `night` (contratto 1.44)
  // quando la pagina si apre e col tasto aggiorna; nella demo è la fixture inventata.
  let night = $state<{ report: NightReport | null; error: string | null; loading: boolean }>({ report: null, error: null, loading: false })
  const nightZone = Intl.DateTimeFormat().resolvedOptions().timeZone
  // Fra le cose da fare solo quello ancora vero adesso (Franz, 08/10 14:20: /clear chiesto a una sessione chiusa).
  const nightModel = $derived(night.report ? nightPage(night.report, nightZone, { live: new Set(st.sessions.filter(s => s.state !== 'gone').map(s => s.name)), pending: new Set((st.approvals ?? []).map(a => a.task)), asking: new Set(st.sessions.filter(s => s.question).map(s => s.name)) }) : null)
  const nightTitle = $derived.by(() => {
    if (!nightModel) return t.menuNight
    const p = nightTitleParts(nightModel.dayBefore, nightModel.day, d => new Intl.DateTimeFormat(locale, { month: 'long', timeZone: 'UTC' }).format(d))
    return p.monthA ? t.nightPageTitleTwo(p.dayA, p.monthA, p.dayB, p.monthB) : t.nightPageTitle(p.dayA, p.dayB, p.monthB)
  })
  // Dopo un errore la lettura non riparte subito (app-agenda-raffica-13-11, lib/retryGate.ts): prima l'effetto qui sotto la
  // richiedeva appena tornava l'errore, senza sosta, finché la pagina restava aperta.
  const nightReader = gated({
    send: () => tr!.send(newCmd('night', null, null)),
    start: () => (night = { ...night, loading: true, error: null }),
    ok: text => (night = { report: JSON.parse(text), error: null, loading: false }),
    fail: text => (night = { report: night.report, error: text == null ? t.noAnswer : /unknown|not allowed|unsupported/i.test(text) ? t.nightOld : text.startsWith('no night report') ? t.nightNone : text, loading: false }),
  })
  // Contratto 1.161 (issue #4): `night` solo se il PC ha un rapporto della notte (`ops` lo dice).
  async function loadNight(by: By = 'auto') { if (tr && nightOk(st.ops)) await nightReader.read(by) }
  // Un rapporto nuovo annunciato dal relay riapre la lettura.
  const nightDay = $derived(st.night?.report ?? null)
  $effect(() => { void nightDay; nightReader.reset() })
  $effect(() => { if (page === 'night' && !night.report && !night.loading) untrack(() => loadNight()) })
  // Il riquadro Notte in home (mockup approvato l'08/10 alle 12:57): finché quella notte non si apre; il rapporto si chiede
  // una volta, per i conteggi. Il giorno aperto si ricorda nel browser.
  let nightSeen = $state<string | null>((() => { try { return localStorage.getItem('night-opened') } catch { return null } })())
  const nightBoxShown = $derived(showHomeNight(st.night?.report, nightSeen))
  $effect(() => { if (homeReads && nightBoxShown && !night.report && !night.loading && !night.error) untrack(() => loadNight()) })
  $effect(() => {
    const d = st.night?.report?.date
    if (page === 'night' && d && d !== nightSeen) { nightSeen = d; try { localStorage.setItem('night-opened', d) } catch { /* solo per questa visita */ } }
  })
  // Il Recap (Franz, 08/10 20:41): le Azioni e le righe dell'agenda (contratto 1.46), chieste quando il relay le conosce, a
  // ogni recap nuovo e all'apertura della pagina; nella demo un'agenda inventata.
  // Solo i «prossimo» del recap del giorno (Franz, 09/10 17:21): i «Prossimi:» delle sessioni stanno sulle loro schede.
  let agenda = $state<{ page: AgendaPage | null; error: string | null; loading: boolean }>({ page: null, error: null, loading: false })
  const canAgenda = $derived(!!st.ops?.includes('agenda'))
  // app-agenda-raffica-13-11: sul relay di un collega, con l'agenda non configurata, l'effetto «niente pagina e niente lettura in
  // corso» (più sotto, per la notte) la richiedeva appena tornava «no agenda file», circa 175 volte al secondo. Ora ogni lettura
  // passa dal cancello: dopo un errore attesa crescente e stop dopo tre uguali; «no agenda file» spegne l'agenda finché il relay
  // non smette di offrirla e la offre di nuovo.
  const agendaReader = gated({
    send: () => tr!.send(newCmd('agenda', null, null)),
    start: () => (agenda = { ...agenda, loading: true, error: null }),
    ok: text => (agenda = { page: JSON.parse(text), error: null, loading: false }),
    fail: text => (agenda = { page: agenda.page, error: text == null ? t.noAnswer : text.startsWith('no agenda file') ? t.recapAgendaNone : text, loading: false }),
    off: text => text.startsWith('no agenda file'),
  })
  async function loadAgenda(by: By = 'auto') { if (tr) await agendaReader.read(by) }
  $effect(() => { if (!canAgenda) agendaReader.reset() })
  const recapDate = $derived(st.recap.date)
  $effect(() => { void recapDate; void slowTick; if (canAgenda && homeReads) untrack(() => loadAgenda()) })
  $effect(() => { if (page === 'lavori' && canAgenda) untrack(() => loadAgenda('user')) })
  // Contratto 1.77: il blocco Fatto dall'op `done`, una pagina per giorno. Oggi appena il relay offre l'op (la riga di home conta
  // «fatto oggi» da lì, come il blocco) e di nuovo a ogni cambio di pagina; un giorno prima al tocco.
  let donePages = $state<Record<string, DonePage>>({})
  const canDone = $derived(!!st.ops?.includes('done'))
  async function loadDone(date: string | null) {
    if (!tr) return
    try { const r = await tr.send(newCmd('done', null, date)); if (r.ok) { const pg = JSON.parse(r.text) as DonePage; donePages = { ...donePages, [pg.date]: pg } } } catch { /* resta quello che c'è */ }
  }
  $effect(() => { if (canDone && homeReads) { page; untrack(() => loadDone(null)) } })
  // Le Azioni sulle schede (piano del 09/10). «Parlane con la master»: la scheda citata nel campo della master, sotto quello
  // che c'era già, e la sua conversazione aperta. Le scritture (Fatto, Rimanda, Rimuovi, Passa) con l'op del contratto 1.47.
  const canWrite = $derived(!!st.ops?.includes('agenda_set'))
  // Il cruscotto della plancia (variante B): senza colonne né pagine, Recap e Utilizzo stanno a destra e non nella home.
  const deskDashboard = $derived(wide && !cols.length && !page)
  // app-master-colonna-plancia-30-11 (Franz 30/11 15:15, «Quinta colonna»): sulla plancia la master è una colonna, sempre aperta; la sua
  // conversazione si vede (il lettore della voce le sta sopra il campo) e Indietro non ha niente da chiudere.
  const masterCol = $derived(deskDashboard && !!master)
  // Il cruscotto a tre colonne (21/10) ha sempre il riquadro della notte: il rapporto si chiede appena c'è.
  $effect(() => { if (deskDashboard && st.night?.report && !night.report && !night.loading && !night.error) untrack(() => loadNight()) })
  // Cruscotto e plancia montati una volta (app-fluidita-montaggio-06-11, lib/park.ts): all'avvio solo quello che si vede; l'altro
  // la prima volta che la pagina è ferma, così il primo cambio non lo rifà.
  let keepBoth = $state(false)
  $effect(() => {
    if (!wide || !ready || keepBoth) return
    if (!window.requestIdleCallback) { const id = setTimeout(() => (keepBoth = true), 2000); return () => clearTimeout(id) }
    const id = requestIdleCallback(() => (keepBoth = true), { timeout: 5000 })
    return () => cancelIdleCallback(id)
  })
  // La chat della master, una sola: sta nel pannello di quello che si vede (cruscotto o plancia), fuori dal documento se lì il
  // pannello non c'è (la master in una colonna ha la sua).
  const mchatHosts: Record<'dash' | 'desk', HTMLElement | null> = $state({ dash: null, desk: null })
  let mchatNode = $state<HTMLElement | null>(null)
  const chatHost = (where: 'dash' | 'desk'): Attachment<HTMLElement> => (el) => {
    mchatHosts[where] = el
    return () => { if (mchatHosts[where] === el) mchatHosts[where] = null }
  }
  const chatNode: Attachment<HTMLElement> = (el) => { mchatNode = el; return () => { mchatNode = null; el.remove() } }
  $effect(() => { const n = mchatNode, h = mchatHosts[deskDashboard ? 'dash' : 'desk']; if (n) moveInto(n, h ?? offstage) })
  // Le chat delle colonne, una per sessione, montate fuori dalla colonna e spostate nel suo posto (app-cambio-sessione-fermo-06-11,
  // Franz 06/11 11:32-11:38: «l'animazione rimane ferma per un secondo», «il reload dopo l'animazione»): la colonna in arrivo volava
  // con lo scheletro e la chat si montava a volo finito, 100-135 ms di fermo a CPU 4x e il riquadro che si riempiva come ricaricato.
  // Ora la chat di quella che arriva si monta al tocco, fuori dal documento, mentre la scheda si alza, e vola già piena. La master
  // in colonna resta com'era.
  let preChat = $state<string | null>(null)
  const colChats = $derived(wide ? [...new Set([...cols, preChat])].filter((n): n is string => !!n && n !== MASTER) : [])
  const colHostEl = new Map<string, HTMLElement>(), colChatEl = new Map<string, HTMLElement>()
  const colHost = (name: string): Attachment<HTMLElement> => (el) => {
    colHostEl.set(name, el)
    const c = colChatEl.get(name)
    if (c) moveInto(c, el)
    return () => {
      if (colHostEl.get(name) === el) colHostEl.delete(name)
      const n = colChatEl.get(name)
      if (n && n.parentElement === el) offstage.append(n)
    }
  }
  const colChat = (name: string): Attachment<HTMLElement> => (el) => {
    colChatEl.set(name, el)
    moveInto(el, colHostEl.get(name) ?? offstage)
    return () => { if (colChatEl.get(name) === el) colChatEl.delete(name); el.remove() }
  }
  let masterInject = $state<{ text: string; n: number } | null>(null)
  // «Fatto» su una pausa che aspetta te (pagina Lavori, 22/10): la master riprende il compito; nessuna op nuova.
  function doneForPerson(c: import('./lib/contract').Commitment) { sendTo(MASTER, t.lavoriDonePrompt(c.paused?.reason ?? '', c.task)) }
  function talk(text: string) {
    masterInject = { text, n: (masterInject?.n ?? 0) + 1 }
    smooth(() => { page = null; masterOpen = true })
  }
  // Contratto 1.47: la scrittura va al relay con `agenda_set`; riuscita, l'agenda si ricarica; «agenda row changed» ricarica
  // e lo dice. Nella demo cambia la riga in memoria, come farebbe il relay.
  // Contratto 1.97: l'ordine delle sezioni della home, unico sul relay; vuoto = il predefinito.
  async function saveHomeOrder(arg: string | null, back = true) {
    if (!tr) return
    try {
      const r = await tr.send(newCmd('home_order', null, arg ?? ''))
      if (!r.ok) { say(r.text); return }
      if (back) openPage('settings')
    } catch { say(t.noAnswer) }
  }
  async function editAgenda(e: import('./lib/recapAgenda').Edit) {
    const c = setCmd(e, agenda.page?.owner ?? null)
    if (!c) return
    if (!tr) return
    try {
      const cmd = { ...newCmd('agenda_set', null, c.key), action: c.action, ...(c.until ? { until: c.until } : {}), ...(c.blocks ? { blocks: c.blocks } : {}) }
      const r = await tr.send(cmd)
      if (!r.ok) say(r.text.startsWith('agenda row changed') ? t.agendaChanged : r.text.startsWith('agenda busy') ? t.agendaBusy : r.text)
      if (r.ok || r.text.startsWith('agenda row changed')) await loadAgenda('user')
    } catch { say(t.noAnswer) }
  }
  // Contratto 1.49 (Franz, 09/10 21:27, scelta A): le schede del Recap stanotte, alla master, un lavoro per scheda col testo
  // di «Fallo»; dal menu Azioni o spuntate nel foglio «Aggiungi alla notte». Un avviso solo, alla fine; nella demo solo quello.
  const canNight = $derived(!!st.night?.master)
  async function queueNight(prompts: string[]) {
    if (!prompts.length) return
    if (!tr) return
    let ok = 0
    for (const p of prompts) {
      try {
        const r = await tr.send(newCmd('night_add', null, NIGHT_TARGET, p))
        if (!r.ok) { say(r.text); return }
        ok++
      } catch { say(t.noAnswer); return }
    }
    say(t.nightAgendaAdded(ok))
  }
  setContext('agendaNight', { get can() { return canNight }, get rows() { return nightCards(agenda.page, todayIso()) }, queue: queueNight })
  $effect(() => { if (homeReads && canNight && canAgenda && !agenda.page && !agenda.loading) untrack(() => loadAgenda()) })
  // Contratto 1.100: all'abbinamento la prima raccolta si apre da sola, una volta per browser; mai nella demo.
  $effect(() => {
    const s = st.prima_raccolta
    if (demo || !s) return
    let seen = true
    try { seen = localStorage.getItem('cm.primaSeen') === '1' } catch { /* senza memoria non si riapre a ogni giro */ }
    if (primaAutoOpen(s, seen)) { try { localStorage.setItem('cm.primaSeen', '1') } catch { /* come sopra */ } ; untrack(() => openPage('prima-raccolta')) }
  })
  const pageTitle: Record<PageName, string> = $derived({ attesa: t.tiAspettaTitle, seguiti: t.seguitiTitle, 'prima-raccolta': t.primaTitle, prove: t.proveTitle, decisions: t.decisionsTitle, features: t.featuresTitle, usage: t.menuQuadro, homeorder: t.reorderTitle, lavori: t.lavoriTitle, launch: t.menuLaunch, night: nightTitle, overview: t.menuQuadro, search: t.search, settings: t.settingsTitle, queue: t.queueTitle, 'box-aspetta': t.boxWaitingTitle, 'box-lavoro': t.boxBusyTitle, 'box-esiti': t.boxOutcomesTitle, guardare: watchSession ? `${t.watchResults} · ${watchSession}` : t.watchPageTitle, monitor: t.monitorsTitle, prova: t.provaTitle(provaId ?? 0), root: t.root.setupTitle })
  // «Utilizzo e limiti» (Utilizzo unito, approvato da Franz il 09/10 alle 16:17): niente più pagina. Il menu, la riga della
  // quota e il Registro portano alla sezione Utilizzo della home, che si apre e si illumina; sulla plancia senza colonne è
  // già a destra, nel cruscotto.
  let usageFocus = $state(0)
  // La pagina «Utilizzo e limiti» (scelta D, 30/10 20:11): nella home resta il blocco compatto.
  function goUsage() { smooth(() => { page = 'usage'; open = null; masterOpen = false }, 'open') }
  // Feedback dal menù (app-feedback-menu-04-11, scelta A): un foglio sopra la pagina dove si è, che resta sotto e si può fotografare.
  // L'invio (contratto 1.121, `feedback_app`, solo se il relay ha l'op): il primo passo manda tipo, testo, dati tecnici e la
  // schermata (su /share, solo se accesa) e riceve la bozza col suo hash; il secondo manda la scelta. La bozza vale una volta.
  let fbDlg = $state<HTMLDialogElement | null>(null)
  let fbOn = $state(false)
  let fbScreen = $state('')
  function openFeedback() {
    fbScreen = page ? pageTitle[page] : open ? t.feedbackSession(open) : t.feedbackHome
    fbOn = true
    void tick().then(() => fbDlg?.showModal())
  }
  const fbTech = $derived({ version: __APP_VERSION__, commit: __APP_COMMIT__, device: deviceOf(navigator.userAgent, window.innerWidth, window.innerHeight), screen: t.feedbackScreen(fbScreen), lang: t.feedbackLang(locale) })
  // Il primo passo parte a «Prepara la bozza» (contratto 1.123): così la riga del PC sulla schermata e il tasto GitHub, solo per
  // chi legge il repo privato dei feedback, ci sono prima dei tasti. La bozza vale una volta.
  let fbDraft: string | null = null
  async function fbPrepare(d: Draft, photo: string | null): Promise<{ notice: string | null; github: boolean } | string> {
    if (!tr) return t.noAnswer
    fbDraft = null
    let share: string | undefined
    const b = photo ? bytesOf(photo) : null
    if (b) { share = crypto.randomUUID(); await tr.share(share, b.mime, b.data, b.mime === 'image/jpeg' ? 'feedback.jpg' : 'feedback.png') }
    const r = await run(newCmd('feedback_app', null, null, d.text.slice(0, 4000), undefined, { kind: relayKind(d.kind), tech: relayTech(fbTech), share }))
    const dr = r?.ok ? parseDraft(r.text) : null
    if (!dr) return r?.text || t.noAnswer
    fbDraft = dr.hash
    return { notice: dr.screenshot ? dr.screenshot_notice ?? null : null, github: dr.github_ok === true }
  }
  async function fbSend(as: 'github' | 'anon' | 'later'): Promise<{ url: string | null; text: string } | string> {
    if (!tr || !fbDraft) return t.noAnswer
    const r = await run(newCmd('feedback_app', null, null, undefined, undefined, { hash: fbDraft, choice: as === 'anon' ? 'anonymous' : as }))
    const c = r?.ok ? parseChoice(r.text) : null
    if (!c) return r?.text || t.noAnswer
    fbDraft = null
    return { url: c.url, text: c.text }
  }
  const fbGrab = () => grabTab(async () => { fbDlg?.close(); await new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r))) }, () => { if (fbOn) fbDlg?.showModal() })
  const openPage = (p: PageName | null) => { if (p === 'overview') goUsage(); else smooth(() => { page = p; if (p !== 'queue') queueSkip = null }, page && !p ? 'back' : !page && p ? 'open' : null) }
  if (asked === 'overview') queueMicrotask(goUsage)
  // La quota per account, come la Panoramica; i campioni del ritmo arrivano col trasporto.
  const overview = $derived(overviewOf(st, events, samples, now, undefined, down))
  let nightDlg: HTMLDialogElement | undefined = $state()
  /** app-preferiti-elenco-28-12: l'elenco completo dei progetti, chiesto al PC quando si apre Lancia o la notte (contratto 1.26). */
  let everyProject = $state<Project[] | null>(null)
  const askProjects = () => void allProjects(st, quiet).then(l => { if (l) everyProject = l })
  // Aperta dal suo indirizzo, la pagina c'è prima dello stato: la domanda parte quando si sa che il PC la sa fare.
  const canAskProjects = $derived(st.ops?.includes('projects') ?? false)
  $effect(() => { if (page === 'launch' && canAskProjects) untrack(askProjects) })
  function openNightDlg() { askProjects(); nightDlg?.showModal() }
  // La ricerca nelle conversazioni (contratto 1.27): per ora la risposta di prova, poi il comando `search` al relay.
  let searchPage = $state<SearchPage | null>(null)
  // Gli avvisi delle altre sessioni chiusi con ✕ (una domanda non si chiude: resta finché qualcuno risponde).
  let seenAlerts = $state(new Set<string>())
  // Sulla plancia niente avviso per una sessione che è già in una colonna accanto.
  function elsewhereFor(name: string) {
    if (panel) return null // le altre sessioni le mostra già il pannello
    const a = elsewhereOf(st, name, now, new Set(sent.map(m => m.session)), seenAlerts)
    if (!a || !wide) return a
    return (a.type === 'waiting' ? a.sessions.every(n => cols.includes(n)) : cols.includes(a.session)) ? null : a
  }
  // Dall'avviso di una chat la coda mostra le sessioni che l'avviso conta, senza quella aperta: «2 sessioni ti aspettano»
  // apre «1 di 2» (15/10: diceva «1 di 1»). Dal menu tutte.
  let queueSkip = $state<string | null>(null)
  function openAlert(a: Alert, from: string | null = null) {
    if (a.type === 'finished') { seenAlerts = new Set([...seenAlerts, alertKey(a)]); pick(a.session) }
    else if (a.sessions.length === 1) pick(a.sessions[0])
    // Una sola coda (Franz 16/12 pomeriggio): più sessioni ferme si vedono in Sessioni col filtro «ferme», non nella pagina «Ti aspettano».
    else { void from; openPage(null); boardFilter.on = 'aspetta' }
  }
  // Il tocco su una scheda della home: sulla plancia apre e chiude la sua colonna (Franz, 05/10 11:09), sul telefono apre.
  // Il clic sulla scheda va al posto della colonna in vista; già in colonna la illumina invece di chiuderla (Franz 04/11,
  // app-scheda-sostituisce-04-11). Il + nel bordo aggiunge, il filo chiude.
  // Franz 16/12: dalla home il chip del modello apre la sessione col Model Picker, «Corsie e albero» la apre su Dettagli (le viste agenti).
  let openTabOf = $state<Record<string, 'dettagli' | 'tune' | 'risultati'>>({})
  function openIn(name: string, what: 'dettagli' | 'tune' | 'risultati') {
    openTabOf = { ...openTabOf, [name]: what }; card(name)
    setTimeout(() => { if (openTabOf[name] === what) { const { [name]: _, ...rest } = openTabOf; openTabOf = rest } }, 2000)
  }
  // app-lavori-per-aree-27-12: un'area toccata nella scheda della lista, o il nome di una sessione nella pagina Lavori, apre la sessione su «Lavori».
  const worksOn = $derived(!!st.ops?.includes('works'))
  let areaOf = $state<Record<string, string | null>>({})
  function openWorks(name: string, area: string | null = null) { areaOf = { ...areaOf, [name]: area }; openPage(null); openIn(name, 'risultati') }
  // app-lavori-insieme-28-12: la pagina «Lavori» è la vista d'insieme, se il PC ha l'op `works_all` (contratto 1.188); se no resta quella di prima.
  // Dentro, due pagine sue: i giorni prima, e i lavori di una sessione che lo stato non elenca più.
  const allOn = $derived(!!st.ops?.includes('works_all'))
  let lavoriSub = $state<{ kind: 'days' } | { kind: 'session'; name: string; session: string } | null>(null)
  $effect(() => { if (page !== 'lavori' && page !== 'guardare') lavoriSub = null })
  $effect(() => { if (page === 'lavori' && allOn) { const r = st.works_all_rev; untrack(() => void loadWorksAll(run, r)) } })
  const resultsFresh = (name: string) => newResults(ofSession({ groups: withUnseen([], st.results?.items) }, name).groups)
  const subagentsOf = (name: string) => run(newCmd('subagents', name, null)).then(r => (r?.ok ? parseSubagents(r.text) : null))
  function card(name: string) {
    if (name === MASTER || !wide) { pick(name); return }
    if (cols.includes(name)) document.querySelector<HTMLElement>(`.desk .col[data-col="${CSS.escape(name)}"]`)?.animate([{ boxShadow: '0 0 0 2px var(--wait)' }, { boxShadow: '0 0 0 2px transparent' }], { duration: 1200, easing: 'ease-out' })
    else setCols(replaceCol(cols, name), name, cardOf(name))
  }
  // Telefono: si scorre di lato fra la home e le sessioni, come nell'app (HorizontalPager con SwipePages; 15/10 20:24: «non
  // funziona lo scroll tra sessioni?»). Mentre una sessione è aperta l'ordine delle pagine resta quello di prima, le nuove in
  // fondo; si rifà tornando alla home. Si disegnano solo la pagina a schermo e le due accanto.
  let swipeOrder: Pages = []
  $effect.pre(() => { if (open == null) swipeOrder = [] })
  const pages = $derived.by(() => { const p = open == null ? swipeOf(live, null) : swipeStable(swipeOrder, swipeOf(live, open)); swipeOrder = p; return p })
  let strip: HTMLElement | undefined = $state()
  let stripAt = $state(0)
  let settledAt: number | null = null
  let settleTimer: ReturnType<typeof setTimeout> | undefined
  const stripTo = (i: number, near: boolean) => strip?.scrollTo({ left: i * strip.clientWidth, behavior: near ? 'smooth' : 'instant' })
  function settle() {
    if (!strip) return
    const i = Math.round(strip.scrollLeft / Math.max(1, strip.clientWidth))
    const go = swipeStep(settledAt, i, false, pages, open)
    settledAt = i
    if (go.type === 'open') open = go.name
    // Il riallineamento salta senza animazione: l'apertura da fuori ha già la transizione della pagina, e uno scorrimento
    // animato dentro la transizione si fermava a metà (15/10).
    else if (go.type === 'scrollTo') stripTo(go.page, false)
  }
  function swiped() {
    if (!strip) return
    fingerAt = Date.now()
    stripAt = strip.scrollLeft / Math.max(1, strip.clientWidth)
    clearTimeout(settleTimer)
    settleTimer = setTimeout(settle, 140)
  }
  // La striscia appena comparsa sta sulla sessione aperta, senza scorrere; poi segue le aperture da fuori (avviso, coda).
  const mountStrip = (el: HTMLElement) => {
    strip = el
    const i = Math.max(0, pages.indexOf(open))
    el.scrollLeft = i * el.clientWidth
    stripAt = i; settledAt = i
    return () => { strip = undefined; settledAt = null; clearTimeout(settleTimer) }
  }
  // Un'apertura da fuori (card, avviso, coda, «Vai a») sposta la striscia subito, dentro la transizione; mai mentre il dito scorre.
  let fingerAt = 0
  $effect(() => {
    void pages; void open
    untrack(() => { if (strip && settledAt != null && Date.now() - fingerAt > 200) { clearTimeout(settleTimer); settle() } })
  })
  const slots = $derived<(string | null)[]>(wide ? [masterOpen || masterCol ? MASTER : null, ...cols] : [session ? session.name : masterOpen ? MASTER : null])

  // «Fuori dalle sessioni»: un messaggio con l'ora nel futuro è programmato (contratto 1.63).
  const scheduled = $derived(sent.map(m => (m.sentAt > now ? { ...m, sentAt: now, scheduledFor: m.sentAt } : m)))
  // Il tasto delle righe di servizio, come nell'app (MasterHome.Row): handoff, ascolta, aggiungi alla notte, avvia, vedi.
  function service(r: ForYouRow) {
    switch (r.kind) {
      case 'context': if (r.session) handoff(r.session); break
      // app-play-lettura-ovunque-27-11: «Ascolta» è diventato il ▶ della riga (ReadButton in Home), che legge da sé; qui la riga letta.
      case 'night_report': if (r.key) read = new Set([...read, r.key]); break
      case 'night': openNightDlg(); break
      case 'next_step':
        read = new Set([...read, nextKey(r.title, r.detail ?? '')])
        if (r.project) cmd(r.title)('launch', r.project, r.detail ?? undefined)
        break
      default: if (r.session) pick(r.session)
    }
  }
  // Il gesto Indietro del telefono (PredictiveBackHandler dell'app): una pagina, una sessione o la master aperta sono un
  // passo nella cronologia del browser, così Indietro torna alla home invece di uscire dalla web app.
  const depth = $derived((page ? 1 : 0) + (page === 'lavori' && lavoriSub ? 1 : 0) + (panel ? 0 : (!wide && open ? 1 : 0) + (masterOpen && !masterCol ? 1 : 0)))
  // Nel pannello la sessione resta quella: chiudere una pagina torna alla sua chat, mai alla home.
  $effect(() => { if (panel && panel !== MASTER && open !== panel) open = panel; else if (panel === MASTER) { if (!masterOpen) masterOpen = true; if (open) open = null } })
  untrack(() => { if (panel) showPanel(true) })
  let pushed = 0
  let skipPop = false
  $effect(() => {
    const d = depth
    untrack(() => {
      while (pushed < d) history.pushState({ cm: ++pushed }, '')
      if (pushed > d) { skipPop = true; history.go(d - pushed); pushed = d }
    })
  })
  addEventListener('popstate', () => {
    // Chiusa la scheda aperta da un link, il passo indietro torna sull'indirizzo `#/attesa/…`: lo si toglie prima che hashchange
    // la riapra (app-ti-aspetta-lista-chiusa-08-11).
    // Lo stesso per una sessione chiusa: il passo indietro torna sull'indirizzo che la nomina (app-riapre-chiusa-31-12).
    if (skipPop) { skipPop = false; forgetLink(); if ((!waitId && askedWait(location.hash)) || (!monitorId && monitorOf(location.hash)) || (provaId == null && provaOf(location.hash) != null)) history.replaceState(history.state, '', location.pathname + location.search); return }
    // Un indirizzo nuovo `#/attesa/…` o `#/monitor/…` (scritto o aperto da fuori) è un passo avanti, non Indietro: lo apre hashchange.
    if (history.state?.cm == null && (askedWait(location.hash) || monitorOf(location.hash) || provaOf(location.hash) != null)) return
    pushed = Math.max(0, pushed - 1)
    if (page === 'attesa') closeWait()
    else if (page === 'monitor') closeMonitor()
    else if (page === 'prova') closeProva()
    else if (page === 'lavori' && lavoriSub) lavoriSub = null
    else if (page) openPage(null)
    else if (!wide && open) smooth(() => { open = null })
    else if (masterOpen && !masterCol) smooth(() => { masterOpen = false })
  })
  /** Vero se il PC ha preso il messaggio (app-feedback-azioni-02-11: chi ha toccato sa se la scheda può uscire). */
  async function sendTo(name: string, text: string): Promise<boolean> {
    // Senza trasporto il messaggio resta «inviato al PC».
    const r = await sendResult(name, text)
    return tr ? !!r?.ok : true
  }
  /** Il prompt e la risposta del PC; null se il PC non ha risposto (o senza trasporto). */
  async function sendResult(name: string, text: string, id: string = crypto.randomUUID()): Promise<CmdResult | null> {
    const m: Sent = { id, session: name, text, sentAt: nowS() }
    msgs = [...msgs, m]
    if (!tr) return null
    pend = { ...pend, [m.id]: 'sending' }
    const done = answering(name)
    // Contratto 1.65: a una sessione chiusa il relay la riapre e poi consegna.
    const closed = st.sessions.find(x => x.name === name)?.state === 'gone'
    if (closed) say(t.reopening(name))
    try {
      const r = await tr.send({ ...newCmd('prompt', name, text), id: m.id, ...(closed ? { reopen: true } : {}) })
      res = { ...res, [m.id]: r }
      done(r)
      return r
    } catch { pend = { ...pend, [m.id]: 'failed' }; done(null); return null }
  }
  // Contratto 1.64: un tocco = un comando; riuscito, si apre la sessione nata.
  async function newProject(parent: string, name: string, first: string, confirm: boolean): Promise<CmdResult | null> {
    if (!tr) return null
    const c = { ...newCmd('project_new', null, parent, name), ...(confirm ? { confirm: true } : {}), ...(first ? { prompt: first } : {}) }
    try {
      const r = await tr.send(c)
      if (r.ok) { openPage(null); if (r.session) pick(r.session) }
      return r
    } catch { say(`✗ ${t.noAnswer}`); return null }
  }
  // app-preferiti-12-12 (contratto 1.176): aggiungere e togliere un preferito partono subito, con l'Annulla di 5 s che fa il contrario; il
  // tocco su una voce entra, riprende la sessione chiusa più recente della cartella o la lancia (tapOf, gemella di Favorites.kt).
  async function favSend(op: 'fav_add' | 'fav_remove', path: string, group = false) {
    if (!tr) return
    try {
      const r = await tr.send(newCmd(op, null, path, undefined, undefined, op === 'fav_add' ? { group } : undefined))
      if (!r.ok) say(`✗ ${r.text}`)
    } catch { say(`✗ ${t.noAnswer}`) }
  }
  const favorites: FavCtx = {
    add: (path, group, name) => { void favSend('fav_add', path, group); undoLater(t.favAdded(name), () => {}, () => void favSend('fav_remove', path)) },
    remove: (path, name, group) => { void favSend('fav_remove', path); undoLater(t.favRemoved(name), () => {}, () => void favSend('fav_add', path, group)) },
    tap: (item) => {
      const tp = tapOf(st, item)
      if (tp.kind === 'open') { openPage(null); pick(tp.session) }
      else if (tp.kind === 'reopen') cmd(tp.session)('reopen')
      else if (tp.kind === 'launch') { cmd(tp.name)('launch', tp.path); openPage(null) }
    },
    launch: (item) => { cmd(item.name)('launch', item.path); openPage(null) },
    get newPratica() { return st.ops?.includes('project_new') ? newProject : null },
    get share() { return st.ops?.includes('share_create') ? (p: string) => { shareFolder = p } : null },
  }
  setContext(FAV_CTX, favorites)
  // Contratto 1.63, «Manda alle…»: il relay tiene il prompt per quell'ora; in chat sta all'ora dell'invio, così il turno che
  // lo prende comincia da lì.
  async function sendAtTo(name: string, text: string, at: number) {
    const m: Sent = { id: crypto.randomUUID(), session: name, text, sentAt: at }
    msgs = [...msgs, m]
    if (!tr) return
    pend = { ...pend, [m.id]: 'sending' }
    try {
      const r = await tr.send({ ...newCmd('prompt', name, text), id: m.id, at })
      res = { ...res, [m.id]: r }
      if (!r.ok) say(`✗ ${r.text}`)
    } catch { pend = { ...pend, [m.id]: 'failed' } }
  }
  // app-file-originali-02-12 (Franz 02/12 19:06, «L'app deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli, ma
  // non puoi ridurli all'insaputa dell'utente o senza che lo voglia lui»): i byte di un allegato sono l'originale; un'immagine oltre il limite
  // (shareLimits, 'shrinkOffer') parte ridotta a 1600 px in JPEG solo col sì della carta ShrinkOffer, e col no null: non parte.
  let shrinkDlg: ShrinkOffer | undefined = $state()
  async function payload(f: File): Promise<{ mime: string; bytes: Uint8Array } | null> {
    const mime = f.type || 'application/octet-stream'
    const kind = attachKind(mime, f.size, st.share)
    // app-note-supervisor-01-01: un file di 0 byte non si manda, e si dice; qui per le carte e per ogni altro ingresso.
    if (kind === 'empty') throw new Error(t.fileEmpty([f.name]))
    if (kind !== 'shrinkOffer') return { mime, bytes: new Uint8Array(await f.arrayBuffer()) }
    const yes = shrinkDlg ? await shrinkDlg.ask(f.name, sizeText(f.size), sizeText(maxFileBytes(st.share))) : false
    if (!yes) return null
    return { mime: 'image/jpeg', bytes: new Uint8Array(await (await shrinkJpeg(f)).arrayBuffer()) }
  }
  // app-filma-28-12 (contratto 1.194): il foglio di un filmato, per ogni campo che allega (contesto FILMATO). Il filmato sale appena scelto;
  // mandato, `report` usa lo stesso id, e le parole rilette solo se è l'unico allegato, come vuole il relay.
  let filmDlg: FilmSheet | undefined = $state()
  setContext<Foglio>(FILMATO, { on: () => !!tr && filmsOn(st), ask: async (f, o) => (await filmDlg?.ask(f, o)) ?? null,
    shoot: (take) => filmDlg?.shoot(take), send: (to, f, text) => void attach(to, [f], text) })
  async function filmUp(f: File): Promise<string> {
    if (!tr) throw new Error(t.noAnswer)
    if (!f.size) throw new Error(t.fileEmpty([f.name]))
    const sid = crypto.randomUUID()
    // fetch dà TypeError quando la rete manca: il suo testo è in inglese e non dice niente.
    try { await tr.share(sid, f.type || 'video/mp4', new Uint8Array(await f.arrayBuffer()), f.name) } catch (e) { throw e instanceof TypeError || !navigator.onLine ? new Error(t.filmOffline) : e }
    return sid
  }
  async function filmRead(id: string) { const r = await tr!.send(newCmd('film_words', null, id)); return r.ok ? readWords(r.text) : null }
  /** Un allegato in /share: un filmato già caricato non sale di nuovo. Null se era da ridurre e la persona ha detto no. */
  async function up(f: File): Promise<{ id: string; words?: FilmWord[] } | null> {
    const film = pronto(f, nowS())
    if (film) return { id: film.id, ...(film.words ? { words: film.words } : {}) }
    const p = await payload(f)
    if (!p) return null
    const sid = crypto.randomUUID()
    await tr!.share(sid, p.mime, p.bytes, f.name)
    const words = rilette(f)
    return { id: sid, ...(words ? { words } : {}) }
  }
  // Allegati: un messaggio per file, il testo con l'ultimo; ogni file va prima in /share/<id>, poi `report` con quell'id.
  // Contratto 1.50 (Franz, 10/10 16:52): se il relay lo sa fare, un messaggio solo per gruppo, col testo nel primo.
  async function attach(name: string, files: File[], text: string) {
    if (together(st.share, files.length)) {
      for (const [g, group] of groups(files, st.share).entries()) await attachTogether(name, group, g === 0 ? text : '')
      return
    }
    for (const [i, f] of files.entries()) {
      const m: Sent = { id: crypto.randomUUID(), session: name, text: i === files.length - 1 ? text : '', sentAt: nowS(), attachment: f.name }
      msgs = [...msgs, m]
      if (!tr) continue
      let sent: Awaited<ReturnType<typeof up>>
      uploads = { ...uploads, [m.id]: { type: 'going' } }
      try {
        sent = await up(f)
        if (!sent) { uploads = { ...uploads, [m.id]: { type: 'failed', reason: t.shrinkDeclined } }; continue }
      } catch (e) {
        uploads = { ...uploads, [m.id]: { type: 'failed', reason: e instanceof Error ? e.message : String(e) } }
        continue
      }
      const { [m.id]: _, ...rest } = uploads
      uploads = rest
      pend = { ...pend, [m.id]: 'sending' }
      try {
        res = { ...res, [m.id]: await tr.send({ ...newCmd('report', name, sent.id, m.text || undefined), id: m.id, ...(sent.words ? { words: sent.words } : {}) }) }
      } catch { pend = { ...pend, [m.id]: 'failed' } }
    }
  }
  async function attachTogether(name: string, files: File[], text: string) {
    const m: Sent = { id: crypto.randomUUID(), session: name, text, sentAt: nowS(), attachments: files.map(f => f.name) }
    msgs = [...msgs, m]
    if (!tr) return
    uploads = { ...uploads, [m.id]: { type: 'going' } }
    const ids: string[] = [], words: (FilmWord[] | undefined)[] = []
    for (const f of files) {
      let sent: Awaited<ReturnType<typeof up>>
      try {
        sent = await up(f)
        if (!sent) { uploads = { ...uploads, [m.id]: { type: 'failed', reason: t.shrinkDeclined } }; return }
        words.push(sent.words)
      } catch (e) {
        uploads = { ...uploads, [m.id]: { type: 'failed', reason: e instanceof Error ? e.message : String(e) } }
        return
      }
      ids.push(sent.id)
    }
    const { [m.id]: _, ...rest } = uploads
    uploads = rest
    pend = { ...pend, [m.id]: 'sending' }
    try {
      res = { ...res, [m.id]: await tr.send({ ...newCmd('report', name, ids.join(','), text || undefined), id: m.id, ...soleWords(words) }) }
    } catch { pend = { ...pend, [m.id]: 'failed' } }
  }
  // app-allegati-carta-27-11: gli allegati del campo di risposta di una carta (Ti aspetta, Banco prova), prima della risposta, alla
  // sessione del compito (allegatiTarget). Come attachTogether: ogni file in /share, poi un `report` per gruppo di `share.multi` col
  // testo nel primo; qui si aspetta l'esito e torna il motivo se non arrivano, così la carta tiene testo e allegati e la risposta non
  // parte. Arrivati, il messaggio entra nella chat di quella sessione come dal suo campo.
  const cardFiles: CardFiles = async (session, task, title, files) => {
    if (!tr) return t.noAnswer
    const name = allegatiTarget(session, task, st)
    for (const [g, group] of groups(files, st.share).entries()) {
      const ids: string[] = [], words: (FilmWord[] | undefined)[] = []
      for (const f of group) {
        try {
          const sent = await up(f)
          if (!sent) return t.shrinkDeclined
          ids.push(sent.id); words.push(sent.words)
        } catch (e) { return e instanceof Error ? e.message : String(e) }
      }
      const m: Sent = { id: crypto.randomUUID(), session: name, text: g === 0 ? t.cardAttachNote(title) : '', sentAt: nowS(), attachments: group.map(f => f.name) }
      let r: CmdResult
      try { r = await tr.send({ ...newCmd('report', name, ids.join(','), m.text || undefined), id: m.id, ...soleWords(words) }) } catch { return t.noAnswer }
      if (!r.ok) return r.text.trim() || t.noAnswer
      msgs = [...msgs, m]
      res = { ...res, [m.id]: r }
    }
    return null
  }
  const cardFilesFn = $derived<CardFiles | null>(tr && st.share ? cardFiles : null)
  // Un file della chat: il comando `file`, poi i byte da /api/file/<id>; il menu del file li chiede appena si apre
  // («prepare») e l'anteprima appena la card è a schermo. Restano pronti finché la chat è a schermo (`FileStore`), con la
  // chiave del file della chat (`fileKey`): lo stesso percorso mandato di nuovo con un'altra misura non riprende quello vecchio.
  const fileStore = new FileStore()
  // I file dichiarati in una richiesta (contratto 1.137, `session` null) stanno nella loro corsia, `WAIT_LANE`, e restano pronti.
  $effect(() => { fileStore.keep([MASTER, WAIT_LANE, ...(open ? [open] : [])]) })
  // app-web-anteprime-in-fila-12-11: i file di una sessione uno alla volta (`FileQueue`), se no il relay tiene solo l'ultimo.
  // Un'anteprima tiene la fila al massimo PREVIEW_LIMIT_MS; un tocco aspetta il PC quanto serve (180 s del trasporto). Il 12/11
  // (relay.log 12:30-13:00, 15 file di win:supervisor-app, tutti ok) la fila del relay dietro le letture lente è arrivata a 103 s e
  // l'esecuzione a 16 s: un limite più corto toglierebbe anteprime che stanno per arrivare.
  const fileQueue = new FileQueue()
  const PREVIEW_LIMIT_MS = 150_000
  // Un file che il PC dice sparito (app-file-mancante-24-11) resta segnato: non si richiede, e solo il tocco lo dice col nome.
  const goneFiles = new GoneFiles()
  // app-condividi-subito-30-11: `key` porta l'avanzamento dei pezzi in fileProgress, per l'anello sul tasto toccato.
  const loadFile = (name: string | null, path: string, quiet: boolean, key: string | null = null, light = false) => (): Promise<Fetched | null> => fileQueue.run(name ?? WAIT_LANE, async () => {
    if (!tr) return null
    if (goneFiles.has(name, path)) { if (!quiet) say(`✗ ${t.fileGonePc(fileName(path))}`); return null }
    // app-firebase-leggero-28-12 (contratto 1.195): `light`, una PNG da guardare arriva in WebP senza perdita.
    const ask = () => { const x = newCmd('file', name, path); if (light) x.webp = true; return x }
    let c = ask(), r: CmdResult | null = null
    // L'anteprima che nasce da sola non avvisa se il file non arriva. Una lettura rimpiazzata da quella di un altro
    // dispositivo si richiede, al massimo due volte.
    for (let i = 0; ; i++) {
      r = quiet ? await tr.send(c).catch(() => null) : await run(c, false, (x) => fileGone(x) || !!tooLarge(x))
      if (!superseded(r) || i >= 2) break
      c = ask()
    }
    if (r && !r.ok && fileGone(r.text)) { goneFiles.add(name, path); if (!quiet) say(`✗ ${t.fileGonePc(fileName(path))}`); return null }
    // app-file-originali-ricevuti-02-12 (contratto 1.171): oltre il tetto il file non arriva; un'immagine che il relay sa ridurre (`fit`)
    // arriva ridotta solo se lo scegli, con «Ricevila ridotta»; senza `fit` il messaggio del limite con le misure.
    const big = r && !r.ok ? tooLarge(r.text) : null
    if (big && !quiet) {
      const size = sizeText(big.bytes), limit = big.max != null ? sizeText(big.max) : ''
      if (!r?.fit || !shrinkDlg || !limit) { say(`✗ ${limit ? t.tooLargeLimit(size, limit) : r?.text ?? ''}`); return null }
      if (!(await shrinkDlg.ask(fileName(path), size, limit, true))) return null
      c = newCmd('file', name, path)
      c.fit = true
      r = await run(c, false, (x) => !!cannotReduce(x))
      if (r && !r.ok) { const w = cannotReduce(r.text); say(`✗ ${w && w !== 'other' ? t.cannotReduce(t.fitWhy[w]) : r.text}`); return null }
    }
    if (!r?.ok) return null
    const f = await tr.fetchFile(c.id, key ? (p) => { fileProgress[sameFile(key)] = p } : undefined).catch(() => null)
    if (key) delete fileProgress[sameFile(key)]
    if (!f) { if (!quiet) say(`✗ ${t.noAnswer}`); return null }
    const from = reducedFrom(r.text)
    if (from && !quiet) say(t.reducedFrom(sizeText(from)))
    const blob = new Blob([f.data as Uint8Array<ArrayBuffer>], { type: f.mime })
    // Il testo letto subito: «Copia» lo scrive negli appunti senza await (Safari).
    return { blob, name: f.name ?? path.split('/').pop() ?? 'file', mime: f.mime, text: files.copyKind(f.mime) === 'text' ? await blob.text() : undefined, light: f.light }
  }, !quiet, quiet ? PREVIEW_LIMIT_MS : 0)
  // Per guardare va bene la copia leggera; per ciò che esce dalla pagina serve l'originale (fileLeggeri.ts).
  const getFile = (name: string | null, path: string, key: string, quiet = false) => fileStore.get(seenKey(fileStore, key), loadFile(name, path, quiet, key, wantsLight(path, tr?.lean === true)))
  const outKey = (path: string, key: string) => originalKey(fileStore, key, path, tr?.lean === true)
  const getOriginal = (name: string | null, path: string, key: string) => fileStore.get(outKey(path, key), loadFile(name, path, true, key))
  // Un file aperto in chat è visto anche in Risultati (app-risultati-visti-03-11, Franz: «rimangono presenti anche se li vedo altrove»).
  // Il menu unico della sessione (app-menu-sessione-03-11): una voce di Tocca a te apre la sua pagina; Guarda solo i lavori di quella sessione.
  function mineGo(name: string, kind: MenuKind) {
    // Con la lista unica (app-riall-3-doppioni-16-11) prove e decisioni della sessione stanno nel suo «Per te»: la sessione si apre con lui.
    if (unified && (kind === 'prove' || kind === 'decidi')) {
      const w = perTeG.find(g => g.session === name)?.voci.map(v => v.key) ?? []
      if (!boxOpen(name, 'perte', w)) boxToggle(name, 'perte', w)
      openPage(null); pick(name); return
    }
    if (kind === 'guarda') { watchSession = name; watchOpenId = null; openPage('guardare') }
    else if (kind === 'prove') openPage('prove')
    else if (kind === 'decidi') openPage('decisions')
    else if (kind === 'seguiti') openPage('seguiti')
  }
  function seenPath(path: string) { for (const id of seenByPath(st.results?.items ?? [], path)) void run(newCmd('result_seen', null, id)) }
  function fileAction(name: string | null, path: string, act: FileAct | 'prepare' | 'ahead' | 'preview' | 'seen', key: string) {
    if (!tr) return
    if (act !== 'prepare' && act !== 'ahead') seenPath(path)
    if (act === 'seen') return
    // Il dito o il mouse su un tasto: si prepara ciò che manderà fuori. La scheda a schermo o sotto il mouse: solo quello che si vede, se no
    // passarci sopra scaricherebbe tutte e due le copie.
    if (act === 'prepare') { void getOriginal(name, path, key); return }
    if (act === 'ahead') { void getFile(name, path, key, true); return }
    if (act === 'preview') { void preview(name, path, key); return }
    // Niente await prima dell'azione quando il file è pronto: condividi e copia vogliono il tocco ancora vivo.
    // app-condividi-subito-30-11: il tasto toccato mentre il file arriva mostra l'anello con l'avanzamento finché il file non c'è.
    const out = outKey(path, key)
    if (!fileStore.peek(out)) { say(t.fileOpening(path.split('/').pop() ?? path)); filePending[key] = act }
    const done = fileStore.tap(out, loadFile(name, path, false, key), f => {
      delete filePending[key]
      notice = null
      if (act === 'open') files.open(f)
      else if (act === 'download') files.download(f)
      else if (act === 'copy') return files.copy(f).then(k => { if (k) say(t.fileCopied(k)) })
      else return files.share(f, path)
    })
    Promise.resolve(done).finally(() => { delete filePending[key] }).catch(e => {
      // Se il file è arrivato dopo il tocco, il tocco è scaduto: al secondo è già pronto e parte subito.
      const n = (e as Error)?.name
      if (n === 'NotAllowedError') say(t.fileTapAgain)
      else if (n !== 'AbortError') say(`✗ ${act === 'share' ? t.fileShareFailed : t.fileCopyFailed}`)
    })
  }
  // Due o più file di seguito (Franz, 16/10 16:01): «Salva tutti» in uno zip, «Condividi tutti» in un solo foglio; come per
  // il singolo file, con tutti pronti la condivisione parte senza await.
  function filesAction(name: string, list: { path: string; key: string }[], act: 'save' | 'share' | 'prepare') {
    if (!tr) return
    if (act === 'prepare') { for (const { path, key } of list) void getOriginal(name, path, key); return }
    if (!list.every(({ path, key }) => fileStore.peek(outKey(path, key)))) say(t.fileOpening(t.filesGroup(list.length)))
    const done = fileStore.tapAll(list.map(({ path, key }) => ({ key: outKey(path, key), load: loadFile(name, path, false) })), fs => {
      notice = null
      return act === 'share' ? files.shareAll(fs) : files.saveAll(fs, zipName(name, new Date()))
    })
    Promise.resolve(done).catch(e => {
      const n = (e as Error)?.name
      if (n === 'NotAllowedError') say(t.fileTapAgain)
      else if (n !== 'AbortError') say(`✗ ${t.fileShareFailed}`)
    })
  }
  async function preview(name: string | null, path: string, key: string) {
    // Ogni allegato in anteprima sotto il suo nome (Franz, 10/10 15:24 per immagini e video, 15/10 22:20 per tutti): i PDF
    // con la prima pagina, i testi con le prime righe.
    if (media[key] || texts[key] || failed[key]) return
    delete missed[key]
    coming[key] = Date.now()
    // app-anteprime-webp-27-11: un WebP o una GIF che si muovono davvero tengono i loro byte (mediaCache.moving), per il primo
    // fotogramma fuori schermo e con «riduci movimento»; letti prima che l'anteprima compaia, così non gira nemmeno un istante.
    const f = await getFile(name, path, key, true).then(async x => {
      if (x && capable(x.mime, path)) await x.blob.arrayBuffer().then(b => { if (moves(new Uint8Array(b))) moving[key] = x.blob }).catch(() => {})
      return x
    }).finally(() => { delete coming[key] })
    // Non arrivata: resta «Mostra anteprima» per riprovare (app-web-anteprime-in-fila-12-11).
    if (!f) { if (!media[key] && !texts[key]) missed[key] = true; return }
    if (media[key] || texts[key]) return
    const kind = previewKind(f.mime, path)
    if (kind === 'pdf') { const png = await firstPage(f.blob); if (png) media[key] = URL.createObjectURL(png); else failed[key] = true }
    else if (kind === 'text') { const text = await f.blob.text(); wholes[key] = wholeText(text); texts[key] = firstLines(text) }
    // Franz, 16/10 11:18: HTML e SVG come pagina nel riquadro sandbox; le prime righe restano per «Codice».
    else if (kind === 'page') { const text = await f.blob.text(); pageSources[key] = { mime: f.mime, text }; texts[key] = firstLines(text) }
    else media[key] = URL.createObjectURL(f.blob)
  }
  // «Chiedi alla master» arriva come `prompt` della sessione: va alla master, come messaggio nella sua chat.
  const cmd = (name: string) => (op: CmdOp, arg?: string, text?: string) => {
    // Contratto 1.161 (issue #4): Riapri su una sessione aperta non si manda, la si apre e basta.
    if (op === 'reopen' && !reopenOk(st.sessions.find(x => x.name === name))) { pick(name); return }
    // Né uno slash a una sessione che non c'è più.
    if (op === 'slash' && !slashOk(st, name)) { say(`✗ ${t.slashGone(name)}`); return }
    if (op === 'prompt' && arg) sendTo(MASTER, arg)
    else if (((op === 'slash' && arg === 'exit') || (op === 'close' && arg === 'save')) && name && name !== MASTER) {
      // Contratto 1.155 (app-chiudi-salva-19-11): «Salva e chiudi» è `close` con save, «Chiudi senza salvare» resta /exit.
      const save = op === 'close'
      const l: Leaving = { name, sentAt: nowS(), delivered: false, save }
      leaving = l
      // Rifiutata, pannello e card dicono perché finché non li togli (Franz, 04/11: il Chiudi dà sempre un esito); senza
      // risposta la chiusura può essere in corso.
      run(save ? newCmd('close', null, name, undefined, undefined, { save: true }) : newCmd(op, name, arg, text), true).then(r => {
        if (r && leaving?.name === name && leaving.sentAt === l.sentAt) {
          const rf = r.ok ? null : refusals(r.text)[0]
          leaving = r.ok ? { ...l, delivered: true } : { ...l, refused: rf?.why ?? r.text, armable: rf?.armable ?? false }
        }
      })
    } else {
      const c = newCmd(op, name || null, arg, text, rawSt.sessions.find(x => x.name === name)?.question?.id)
      const done = name && (op === 'answer' || op === 'allow_all') ? answering(name) : null
      // app-tasti-riscontro-20-11: ogni tasto dice a che punto è il suo comando, anche quando non torna.
      void track(c, t.tapDone, name || null).then(r => done?.(r))
    }
  }
  // La conversazione di quello che è a schermo, la master sempre (vive nella home), alla cadenza del telefono e una lettura
  // alla volta per la pagina (piano prestazioni, Task 5: 888 letture all'ora il 07/10). Il passo dei 5 s fa partire le
  // letture a cadenza anche senza uno stato nuovo; la fine di una lettura fa partire la prossima.
  const reads = new Map<string, LastRead & { key: string }>()
  // Da quando la lettura in volo di ogni conversazione aspetta il PC (ms): la riga «in attesa del PC» della chat (Task 7).
  let waitSince = $state<Record<string, number>>({})
  let readTick = $state(0)
  if (tr) setInterval(() => readTick++, 5_000)
  // Le chat che non sono a schermo si rileggono in sottofondo (Franz, 14/10 18:39: «vedo per qualche secondo il testo
  // vecchio»): a ogni attività nuova, al massimo ogni 12 s per sessione, due alla volta; con la pagina nascosta niente, al
  // ritorno partono subito quelle con novità. `fresh`: le chat a schermo che hanno avuto la loro lettura da quando sono
  // aperte; fino ad allora una copia più vecchia dell'ultima attività dice che si aggiorna.
  let bgReads = $state<Record<string, BgRead>>({})
  let fresh = $state<Record<string, boolean>>({})
  let bgBusy = 0
  let shownBefore = new Set<string>()
  // Le chat a schermo di cui è già partito il /tail (firstTails).
  const tailed = new Set<string>()
  function bgTick() {
    // Senza /tail (il relay locale) ogni rilettura in sottofondo è un `transcript` che fa lavorare il PC: 1.378 il 15/10 entro
    // le 11:30, circa 6 s ciascuno (Franz, 11:40). Lì si legge solo la chat aperta, come prima del 14/10.
    if (!tr || document.hidden || !tr.fetchTail) return
    for (const n of due(st.sessions, bgReads, [MASTER, ...slots], Date.now())) {
      if (bgBusy >= BG_PARALLEL) return
      const s = st.sessions.find(x => x.name === n)
      if (!s || loadingT.has(n)) continue
      const sig = activity(s), at = Date.now()
      bgReads[n] = { sig, atMs: at, done: false }
      bgBusy++
      loadTail(n).then(ok => ok || loadTranscript(n)).then(ok => { bgReads[n] = { sig: ok ? sig : '', atMs: at, done: ok } }).finally(() => { bgBusy-- })
    }
  }
  if (tr) { setInterval(bgTick, 1_000); document.addEventListener('visibilitychange', bgTick) }
  $effect(() => {
    void st.ts; void readTick
    // La chat che si guarda per prima: si leggono una alla volta, e prima della master le altre aspettavano la sua (app-chat-prima-31-12).
    const names = [...new Set([...slots, MASTER])]
    untrack(() => {
      // Una chat appena aperta si legge subito, senza aspettare la cadenza della volta prima.
      for (const n of names) if (n && !shownBefore.has(n)) { reads.delete(n); delete fresh[n]; tailed.delete(n) }
      shownBefore = new Set(names.filter((n): n is string => !!n))
      // Il /tail di tutte insieme, subito: le ultime voci compaiono senza aspettare in fila le letture dal relay.
      for (const n of firstTails(names, st.sessions.map(x => x.name), tailed)) { tailed.add(n); loadTail(n).then(t => { if (t) fresh[n] = true }) }
      // Una lettura in sottofondo in volo non ferma quelle a schermo.
      if (names.some(n => n && loadingT.has(n))) return
      const now = nowS()
      for (const n of names) {
        const s = n ? st.sessions.find(x => x.name === n) : undefined
        if (!n || !s) continue
        const key = `${s.state}|${s.turn_started ?? ''}`
        const last = reads.get(n)
        if (!shouldRead(s, last, !!last && last.key !== key, now)) continue
        reads.set(n, { at: now, answered: false, key })
        waitSince[n] ??= Date.now()
        const sig = activity(s), at = Date.now()
        // Contratto 1.59: il /tail è già partito sopra; qui la pagina dal relay, poi le voci dopo l'ultima.
        loadTranscript(n)
          .then(ok => { if (ok) { fresh[n] = true; bgReads[n] = { sig, atMs: at, done: true } } })
          .finally(() => { const r = reads.get(n); if (r) r.answered = true; delete waitSince[n]; readTick++ })
        return
      }
    })
  })
  // app-chat-prima-31-12: la corsia delle letture della home si apre quando la prima chat a schermo si legge, o se non ce n'è una; dopo cinque secondi comunque.
  const chatDue = $derived(page || !ready ? [] : (panel ? [panel] : wide ? cols : open ? [open] : []).filter(n => st.sessions.some(x => x.name === n && x.state !== 'gone')))
  $effect(() => { corsia.pagina = !!page; if (ready && (!chatDue.length || chatDue.some(n => transcripts[n] !== undefined || tried[n]))) corsia.apri() })
  $effect(() => { if (ready) { const h = setTimeout(() => corsia.apri(), 5_000); return () => clearTimeout(h) } })
  // La ricerca (1.27) e la cronologia di oggi per i dettagli della prima colonna (1.29).
  async function search(q: string) {
    const r = await run(newCmd('search', null, q))
    if (r?.ok) searchPage = JSON.parse(r.text)
  }
  let timeline = $state<TimelinePage | null>(null)
  // Al massimo una al minuto per la stessa sessione, subito per una sessione nuova (piano prestazioni, Task 5).
  let timelineAsked = { name: '', at: 0 }
  $effect(() => {
    if (!tr || !details || !cols[0]) return
    const name = cols[0]
    void st.ts
    const now = nowS()
    if (timelineAsked.name === name && now - timelineAsked.at < 60) return
    timelineAsked = { name, at: now }
    untrack(() => run(newCmd('timeline', name, timelineArg(now)))).then(r => { if (r?.ok) timeline = JSON.parse(r.text) })
  })
  // I KPI 6, 11 e 18 della home (compito app-kpi-medie-25-10): la cronologia di oggi di tutte le sessioni, una lettura
  // passiva al più ogni 5 minuti, solo se il relay ha l'op.
  let kpiPage = $state<TimelinePage | null>(null)
  let kpiAsked = 0
  $effect(() => {
    if (!tr || !homeReads || !st.ops?.includes('timeline')) return
    void st.ts
    const at = nowS()
    if (at - kpiAsked < 300) return
    kpiAsked = at
    untrack(() => run(newCmd('timeline', null, String(kpiSince(at))))).then(r => { if (r?.ok) kpiPage = JSON.parse(r.text) })
  })
  // Le proposte 8, 9, 10, 12, 13 e 17 (contratto 1.96, compito app-kpi-dati-relay-25-10): l'op `kpi`, una lettura passiva
  // al più ogni 5 minuti, solo se il relay ha l'op.
  let kpiData = $state<KpiData | null>(null)
  let kpiDataAsked = 0
  $effect(() => {
    // Anche la demo risponde (app-demo-sempre-allineata-03-11): i riquadri che vivono dell'op non restano vuoti.
    if (!tr || !homeReads || !st.ops?.includes('kpi')) return
    void st.ts
    const at = nowS()
    if (at - kpiDataAsked < 300) return
    kpiDataAsked = at
    untrack(() => run(newCmd('kpi', null))).then(r => { if (r?.ok) kpiData = JSON.parse(r.text) })
  })
  // Contratto 1.178 (app-home-affectui-15-12): i run di fable-director per la tile Token Budget, letti come `kpi`: al più ogni 5 minuti,
  // solo se il relay ha l'op.
  let fdRuns = $state<FdRuns | null>(null)
  let fdRunsAsked = 0
  // Senza l'op (relay vecchio, altro trasporto) i run letti prima non restano a schermo (minore M11 del 15/12).
  $effect(() => {
    if (!tr || !st.ops?.includes('fd_runs')) { untrack(() => { fdRuns = null; fdRunsAsked = 0 }); return }
    if (!homeReads) return
    void st.ts
    const at = nowS()
    if (at - fdRunsAsked < 300) return
    fdRunsAsked = at
    untrack(() => run(newCmd('fd_runs', null))).then(r => { if (r?.ok) fdRuns = parseFdRuns(r.text) })
  })
  // Contratto 1.145 (app-tabellone-frazioni-13-11): «Sessioni al massimo» nelle impostazioni; il numero confermato dal PC vale subito.
  async function setMaxSessions(n: number): Promise<string | null> {
    const r = await run(newCmd('max_sessions_set', null, String(n)))
    if (!r?.ok) return r?.text ?? t.noAnswer
    const v = maxAnswer(r.text) ?? n
    if (kpiData?.kpi_health) kpiData = { ...kpiData, kpi_health: { ...kpiData.kpi_health, sessions_max: v } }
    return null
  }
  const answer = (n: string, x: number) => { pick(n); cmd(n)('answer', String(x)) }

  // app-ospite-12-12 (contratto 1.177): l'accesso limitato. Lato di Franz: la cartella che si condivide e «Accessi condivisi»; lato
  // dell'ospite: le sue impostazioni, il foglio della pratica chiusa e l'uscita. Gemello di MainActivity.
  let shareFolder = $state<string | null>(null)
  let sharesOpen = $state(false)
  let guestSettingsOpen = $state(false)
  let guestPratica = $state<Pratica | null>(null)
  let guestTheme = $state(loadTheme())
  const RELEASES = 'https://github.com/frsorrentino/supervisor-app/releases'
  async function shareRun(op: 'share_create' | 'shares' | 'share_set' | 'share_revoke' | 'conversations', arg: string | null, text: string | null, settings?: ShareSettings) {
    if (!tr) return null
    try { return await tr.send(newCmd(op, null, arg, text ?? undefined, undefined, settings ? { settings: settings as unknown as Record<string, unknown> } : undefined)) } catch { return null }
  }
  async function guestResume(p: Pratica) {
    guestPratica = null
    const r = await shareRun('conversations', null, null)
    const last = r?.ok ? pastConversations(r.text).find(c => c.cwd.replace(/\/$/, '') === p.path.replace(/\/$/, '') || p.path.endsWith('/' + c.folder)) : null
    if (!last) { say(r && !r.ok ? `✗ ${r.text}` : t.guestNoPast); return }
    cmd(p.name)('reopen', last.id)
  }
  function guestLaunch(p: Pratica) { guestPratica = null; cmd(p.name)('launch', p.path) }
  async function guestNewPratica() {
    const name = prompt(`${t.guestNewPratica}\n${t.guestNewPraticaSub}`)?.trim()
    if (!name || !tr) return
    // Contratto 1.177: `project_new` senza `arg` crea la pratica nella cartella dell'accesso; confermata subito, ci si apre la sessione.
    try {
      const c = newCmd('project_new', null, null, name)
      c.confirm = true
      const r = await tr.send(c)
      if (r.ok && r.session) pick(r.session); else if (!r.ok) say(`✗ ${r.text}`)
    } catch { say(`✗ ${t.noAnswer}`) }
  }
  function guestNextTheme() { const all = ['auto', 'day', 'night'] as const; guestTheme = all[(all.indexOf(guestTheme) + 1) % all.length]; setTheme(guestTheme) }
  function leaveGuest() { forget(store); location.reload() }
</script>

<svelte:window bind:innerWidth={width} />

{#if pairing && dock}
<DockEmbed master={null} entries={[]} onSpeak={() => {}}>
  {#snippet chat()}{/snippet}
  {#snippet pair()}<PairPage {store} onPaired={() => location.reload()} />{/snippet}
</DockEmbed>
{:else if pairing}
<PairPage {store} onPaired={() => location.reload()} />
{:else}

<!-- app-posizioni-sistema-27-11 gruppo 4: `sheet`, la master dentro il suo foglio (Chat tiene solo la conversazione). -->
{#snippet chatOf(name: string, inColumn: boolean, sheet = false)}
  {@const s = st.sessions.find(x => x.name === name) ?? ghost(name)}
  <!-- app-posizioni-sistema-27-11 gruppo 2: nella sessione «Risultati» e «Per te» stanno nella tendina (`bare`) e dicono i loro numeri alla riga di icone. -->
  {#snippet resultsRow(bare: boolean, onCount: ((fresh: number, all: number) => void) | null, active: boolean, close: () => void)}{#if worksOn && bare}<LavoriSessione {run} look={quiet} session={name} rev={s.works_rev ?? null} fresh={resultsFresh(name)} summary={st.results} {active} now={st.ts} asked={areaOf[name] ?? null} still={!going(sessione(s, st.ts))} {onCount}
    onFile={(id) => { watchSession = name; watchOpenId = id; openPage('guardare') }} onAll={() => { watchSession = name; watchOpenId = null; openPage('guardare') }} onChat={(at) => { close(); void jumpAt(name, at) }} />{:else if st.ops?.includes('results')}<ResultsRow {run} session={name} summary={st.results} {bare} {onCount} onOpen={(id) => { watchSession = name; watchOpenId = id; openPage('guardare') }} />{/if}{/snippet}
  <!-- «Per te» (app-formato-unico-12-11): le richieste che aspettano la persona in questa sessione, riletti quando cambiano nello stato. -->
  {#snippet perTe(bare: boolean, onCount: ((n: number) => void) | null)}{#if st.ops?.includes('attese')}<PerTe {run} session={name} items={uItems} wide={wide && unified} onMaster={unified ? toMaster : null} {bare} {onCount} sig={openWids} now={st.ts}
    onOpenWait={openWait} onAnswered={(w) => waitCardsRefresh(w)} />{/if}{/snippet}
  <Chat {sheet} bare={!!panel} waiting={waitsChat(name)} front={panel === name && !page} {resultsRow} {worksOn} {perTe} onDone={attentionDone} onOpenWait={openWait} openTab={openTabOf[name] ?? null} askedTab={panel ? panelTabs.asked[name] ?? null : null} onTab={panel ? (x) => (panelTabs = tabTaken(panelTabs, name, x)) : null} onSubagents={() => subagentsOf(name)} focus={focusOf[name] ?? null} onMine={(k) => mineGo(name, k)} onHeadsUp={(text) => sendTo(name, text)} onTask={() => openPage('lavori')} {st} {s} entries={transcripts[name] ?? []} mine={mine.filter(([m]) => m.session === name)} onSend={own(name, (x: string) => sendTo(name, x))} onPick={pick} waitingSince={waitSince[name] ?? null}
    updating={!!tr && s.state !== 'gone' && !fresh[name] && behind(s, bgReads[name])}
    onSendAt={st.ops?.includes('project_new') && name !== MASTER ? own(name, (x: string, at: number) => sendAtTo(name, x, at)) : null}
    onSendTo={name === MASTER ? (n, x) => { sendTo(n, x); say(t.mentionSent(n)) } : null}
    onAnswer={answer} onCmd={own(name, cmd(name))} {events} {sent} {read} onRead={(k) => (read = new Set([...read, k]))} onPromptTo={sendTo} onAttach={own(name, (fs: File[], x: string) => attach(name, fs, x))} onFile={(p, a, k) => fileAction(name, p, a, k)} onFiles={(fs, a) => filesAction(name, fs, a)} onHandoff={() => handoff(name)}
    wide={false} {slots} elsewhere={elsewhereFor(name)} elsewhereAway={embed ? (() => { const a = elsewhereFor(name); return a ? awayOf(a, st.sessions, location.origin) : null })() : null} onElsewhere={() => { const a = elsewhereFor(name); if (a) openAlert(a, name) }}
    onElsewhereDismiss={() => { const a = elsewhereFor(name); if (a) seenAlerts = new Set([...seenAlerts, ...alertKeys(a)]) }} onBack={inColumn ? undefined : () => smooth(() => { open = null })}
    inject={name === MASTER ? masterInject : null} onInjected={() => (masterInject = null)} onUsage={goUsage} onOlder={olderOf[name] ? () => loadOlder(name) : null} onNewer={newerOf[name] ? () => loadNewer(name) : null} onLatest={newerOf[name] ? () => toLatest(name) : null}
    onGo={inColumn ? null : (n) => (n == null ? smooth(() => { open = null }) : pick(n))} onReopen={st.ops?.includes('reopen') ? (n) => cmd(n)('reopen') : null} appMenu={inColumn || st.guest ? null : appMenu}
    onDiff={st.ops?.includes('diff') ? (id) => ask(tr, newCmd('diff', name, id), decodeDiff) : null}
    onChanges={st.ops?.includes('changes') ? (f) => ask(tr, newCmd('changes', name, f == null ? null : fileArg(f)), decodeChanges) : null} />
{/snippet}

{#snippet appMenu()}<AppBar {st} now={now} openCount={summary.open} onPage={openPage} onFeedback={openFeedback} menuOnly />{/snippet}

{#snippet homePane()}
  <!-- app-posizioni-sistema-27-11 gruppo 4: la home con la master come foglio sopra (HomePane, MasterSheet), al telefono a tutta
       larghezza e sulla web larga nella colonna della home, dove la conversazione arriva spostata (una sola, chatHost). Il foglio
       alla riga prende il posto della barra della master; la home tiene il suo contenuto (niente riga di icone né schede). -->
  <HomePane master={master && !(wide && cols.includes(MASTER)) ? master : null} entries={transcripts[MASTER] ?? []} stop={sheetAt} onStop={setSheet} onSpeak={(x) => toggle(x, MASTER)}>
    {#snippet head()}<AppBar {st} now={now} openCount={summary.open} onPage={openPage} onFeedback={openFeedback} quota={false} />{/snippet}
    {#snippet list()}
      <div class="list" use:fadeEnd>{@render homeView(null)}</div>
      {#if !master && ready}
        <!-- Senza master (MasterHome.kt, app-master-avvia-19-11): «Avvia la master» con un tocco, anche dopo /exit; con lo
             stato vecchio il PC è spento o WSL è fermo e il tasto non c'è, nessuno lo riceverebbe. -->
        <div class="nomaster" class:off={launch.kind === 'pc_off'}>
          {#if launch.kind === 'starting'}<progress class="spin" aria-label={t.masterStartingTitle}></progress>{/if}
          <span role="status"><b>{launch.kind === 'pc_off' ? t.masterPcOffTitle : launch.kind === 'starting' ? t.masterStartingTitle : launch.kind === 'failed' ? t.masterFailedTitle : t.masterLaunchTitle}</b>
            <small>{launch.kind === 'pc_off' ? t.masterPcOffDetail : launch.kind === 'starting' ? t.masterStartingDetail : launch.kind === 'failed' ? launch.error : t.masterLaunchDetail}</small></span>
          {#if launch.button && st.ops?.includes('reopen')}<button onclick={launchMaster}>{launch.kind === 'failed' ? t.masterRetry : t.masterLaunch}</button>{/if}</div>
      {/if}
      <div class="reading"><ReadingPill {slots} here={null} onOpen={pick} /></div>
    {/snippet}
    {#snippet chat()}{#if wide}<div class="mchat" {@attach chatHost('desk')}></div>{:else}{@render chatOf(MASTER, true, true)}{/if}{/snippet}
  </HomePane>
{/snippet}

<!-- La home, intera (part null: telefono e colonna home della web larga) o per parti nelle colonne della plancia (pwa2). -->
<!-- Le decisioni e le verifiche di una sessione, nella sua scheda aperta (app-sessioni-compatte-06-11). -->
{#snippet sessionTodo(name: string)}<CinqueMinuti rows allOpen only={(g) => g.items.some(i => i.session === name)} onAsk={(x) => sendTo(MASTER, x)} {st} {run} onApprove={approve} onDone={(i) => { if (i.kind === 'needs_you' && i.session) attentionDone({ kind: 'needs_you', ref: i.session, since: i.since }); else { const c = st.commitments?.find(x => x.task === i.task); if (c) doneForPerson(c) } }} />{#if todo[name]?.v}<DaProvare {run} only={(p) => provaSession(p) === name} onScreen={(s) => openPage(s === 'home' ? null : s === 'usage' ? 'overview' : s as PageName)} onFiles={cardFilesFn} share={st.share} />{/if}{/snippet}
{#snippet decisionsBody(rows = false)}<CinqueMinuti {rows} onWait={openWait} only={(g) => !decOfSession(g)} onAsk={(x) => sendTo(MASTER, x)} {st} {run} onApprove={approve} onDone={(i) => { if (i.kind === 'needs_you' && i.session) attentionDone({ kind: 'needs_you', ref: i.session, since: i.since }); else { const c = st.commitments?.find(x => x.task === i.task); if (c) doneForPerson(c) } }} />{/snippet}
<!-- I corpi delle voci del programma del 01/11, gli stessi delle pagine: si aprono sul posto nella home (Franz 02/11 08:05). -->
{#snippet sectionBody(k: string)}
  {#if k === 'seguiti'}<Seguiti {run} summary={st.seguiti} onLavori={() => openPage('lavori')} onMaster={() => { openPage(null); pick(MASTER) }} />
  {:else if k === 'prima_raccolta'}<PrimaRaccolta {run} summary={st.prima_raccolta} onScreen={(s) => openPage(s === 'home' ? null : s === 'usage' ? 'overview' : s as PageName)} onFeatures={() => openPage('features')} />
  <!-- Verifica (app-tocca-sezioni-06-11): le prove, poi i lavori consegnati da guardare. -->
  <!-- app-per-te-solo-scelte-26-12: con la lista unica le prove stanno in «Per te», qui solo i lavori da guardare («Risultati»). -->
  {:else if k === 'prove'}{#if !unified && st.prove && st.prove.n + st.prove.ko + st.prove.red > 0}<DaProvare {run} onWait={openWait} only={(p) => { const s = provaSession(p); return !(s && liveSet.has(s)) }} onScreen={(s) => openPage(s === 'home' ? null : s === 'usage' ? 'overview' : s as PageName)} onFiles={cardFilesFn} share={st.share} />{/if}{#if st.results?.n_unseen}{@render guardare('body')}{/if}
  <!-- Prima raccolta sta dentro Decidi finché c'è (app-sezioni-accorpate-03-11, scelta A). -->
  {:else if k === 'decisioni'}{#if uItems}<PerTeGruppi {run} groups={perTeG} now={st.ts} current={wide ? (cols.length === 1 ? cols : perTeFocus && cols.includes(perTeFocus.session) ? [perTeFocus.session] : []) : []} focus={perTeFocus} onSession={(n) => { openPage(null); pick(n) }} onOpenWait={openWait}
    reread={() => void readWaits(run)} onAnswered={(w) => waitCardsRefresh(w)} standby={standbyList} canResume={standbyOk} />{:else}{#if st.prima_raccolta}<PrimaRaccolta {run} summary={st.prima_raccolta} onScreen={(s) => openPage(s === 'home' ? null : s === 'usage' ? 'overview' : s as PageName)} onFeatures={() => openPage('features')} />{/if}{#if st.decisions?.n}{@render decisionsBody(true)}{/if}{/if}
  {:else if k === 'da_guardare'}{@render guardare('body')}
  {:else if k === 'rendiconti'}<Rendiconti page={contiPage} failed={contiFailed} onLoad={(m, p) => void loadConti(m, p)} onAsk={askDraft} />
  {:else if k === 'pagella' && contiPage?.pagella}<Pagella pagella={contiPage.pagella} />{/if}
{/snippet}
<!-- Contratto 1.106 (app-da-guardare-02-11): i file consegnati dalle sessioni; i file arrivano con l'op `file`, a nome della sessione. -->
{#snippet guardare(mode: 'body' | 'page')}<Guardare {run} own={worksOn} thumbs={!!st.ops?.includes('thumb')} summary={st.results} {mode} session={mode === 'page' ? watchSession : null} openId={mode === 'page' ? watchOpenId : null}
  getFile={(r, f, quiet) => getFile(r.session ?? '', f.path, fileKey(r.session ?? '', f, r.id), quiet).then(x => x?.blob ?? null)}
  onExternal={(r) => fileAction(r.session ?? '', r.path, 'open', fileKey(r.session ?? '', r, r.id))} onExternalFile={(r, f) => fileAction(r.session ?? '', f.path, 'open', fileKey(r.session ?? '', f, r.id))} onSession={(n) => { openPage(null); pick(n) }}
  onAll={() => { watchSession = null; watchOpenId = null; openPage('guardare') }} onOpen={(r) => { watchSession = null; watchOpenId = r.id; openPage('guardare') }} />{/snippet}
<!-- app-entrata-home-27-11: la home dell'app entra a blocchi alla prima apertura della pagina, col primo stato; le colonne no. -->
{#snippet homeView(part: 'sessions' | 'you' | 'work' | 'out' | 'tools' | 'top' | null)}<Home st={stShown} {part} entrata={part ? null : ready ? 'via' : 'attesa'} {urgentOpen} onUrgentShut={() => boxToggle(URGENT_BOX, 'perte', urgentKeys)} {perTeRows} {perTeOpen} onPerTeToggle={perTeToggle} {perTeFocus} perTeBySession={Object.fromEntries(perTeG.filter(g => g.session).map(g => [g.session, g.voci.length]))} {perTeWait} perTeReplies={perTeSplit.replies} onWait={openWait} onAgents={(n) => openIn(n, 'dettagli')} perTeTasks={perTeTasks} works={worksOn ? { run, open: openWorks } : null} perTeFirst={perTeG[0]?.voci[0]?.title ?? null} {monitors} conti={st.ops?.includes('conti') ? contiPage : null} monitorsSum={stShown.monitors ?? null} onMonitor={openMonitor} onNewMonitor={() => talk(t.monitorsNewDraft)} onMine={mineGo} onRestart={handoff} onHomeOrder={!part && st.ops?.includes('home_order') ? (a) => saveHomeOrder(a, false) : null} afterSessions={part === 'work' ? deskTasks : undefined} selected={[]} onPick={card} onAnswer={answer} onStep={(n, x) => { pick(n); sendTo(n, x) }} usage={quotaPanels} usageBlock={usageV3}
        night={nightBoxShown ? nightModel : undefined} {nightTitle} {justClosed} closing={leaving && !leaving.refused && !failedClose ? leaving.name : null} closeRefused={leaving?.refused ? { name: leaving.name, why: leaving.refused, armable: !!leaving.armable } : failedClose} onCloseArm={arm} onCloseSeen={() => (leaving = null)} elicitations={elicitsNow} onElicit={elicit} newBody={sectionBody} suggestionNames={suggestionNamesOf(sug.all, k => t.sugKind[k] ?? t.sugKindOther)} suggestionsAt={sug.shown[0]?.at} band={sug.shown.length ? bandCard : null} suggestionsN={sug.shown.length} suggestionsTotal={sug.total} onClosePreview={st.ops?.includes('close_preview') && st.ops?.includes('close') ? closePreview : null} onCloseMany={closeMany} onSystem={tr && !demo ? sysAct : null} {kpiPage} {kpiData} {fdRuns} onSubagents={(n) => run(newCmd('subagents', n, null)).then(r => (r?.ok ? parseSubagents(r.text) : null))} onBox={(b) => openPage(`box-${b}`)} onQuota={() => openPage('overview')} pluginsLoad={tr && st.ops?.includes('plugins') ? pluginsLoad : null} pluginsRun={tr && st.ops?.includes('plugin_update') ? pluginsRun : null} onNight={() => openPage('night')}
        onApprove={approve} {todo} {sessionTodo} onApprovalClose={closeApproval} onDone={attentionDone} onOk={(n, x) => sendTo(n, x)} onClose={(n, save) => (save ? cmd(n)('close', 'save') : cmd(n)('slash', 'exit'))} closeSave={!!st.ops?.includes('close')} onSessionCmd={(n, op, arg) => cmd(n)(op, arg)} agenda={agenda.page} {donePages} onLavori={() => openPage('lavori')} onEdit={editAgenda} onStart={(a) => sendTo(a.to, a.send)} onDoneForPerson={doneForPerson}
        {usageFocus} onUsageFocused={() => (usageFocus = 0)} onSpeak={(x) => toggle(x)}
        {events} sent={scheduled} {read} {now} onService={service} lastNight={nightModel} onReopen={st.ops?.includes('reopen') ? (n) => cmd(n)('reopen') : null} onJump={(n, entry) => { openPage(null); pick(n); void jumpTo(n, entry) }} />{/snippet}

{#snippet pageView(p: PageName)}
  <!-- La scheda «Ti aspetta» (contratto 1.130, app-scheda-ti-aspetta-07-11): ha la sua testata, con la sessione e da quanto aspetta. -->
  {#if p === 'attesa' && waitId}
  <TiAspettaView id={waitId} {st} now={st.ts} wide={wide} {run} onBack={closeWait} onHome={() => leaveWait(null)} onSession={(n) => leaveWait(n)}
    onSent={(w, what, to) => { const n = afterAnswer(w, what, to, (x) => st.sessions.some(s => s.name === x && s.state !== 'gone')); say(n.line); leaveWait(n.session) }}
    onOpenWait={(w) => (waitId = w)} onJump={(n, entry, sid) => { const live = st.sessions.some(x => x.name === n && x.state !== 'gone'); waitId = null; waitFrom = null; openPage(null); if (!live && sid) { sidOf = { ...sidOf, [n]: sid }; reading = n } else pick(n); void jumpTo(n, entry) }}
    onApprove={approve} onAsk={(x) => sendTo(MASTER, x)}
    onDone={(i) => { if (i.kind === 'needs_you' && i.session) attentionDone({ kind: 'needs_you', ref: i.session, since: i.since }); else { const c = st.commitments?.find(x => x.task === i.task); if (c) doneForPerson(c) } }}
    onScreen={(s) => { waitId = null; waitFrom = null; openPage(s === 'home' ? null : s === 'usage' ? 'overview' : s as PageName) }} onFiles={cardFilesFn}
    onFile={(f, act) => fileAction(f.session ?? null, f.path, act, waitFileKey(f))} onAnswered={(w) => waitCardsRefresh(w)} />
  {:else if p === 'prova' && provaId != null}
  <!-- La scheda di una prova (app-prova-link-10-11): ancora da provare, il tasto apre Verifica, dove si risponde. -->
  <ProvaView n={provaId} read={provaRead} {wide} onBack={closeProva} onVerify={() => { closeProva(); openPage('prove') }} />
  {:else if p === 'monitor' && monitorShown}{@const m = monitorShown}
  <!-- Ferma, Chiedi alla master e Modifica degli avvisi passano dalla chat della master col testo già scritto, finché il contratto
       non porta i comandi (app-monitoraggi-09-11). -->
  <MonitorView {m} {wide} onBack={closeMonitor} onStop={() => { closeMonitor(); talk(t.monitorStopDraft(m.title)) }}
    onAsk={() => { closeMonitor(); talk(t.monitorAskDraft(m.title)) }} onEditAlerts={() => { closeMonitor(); talk(t.monitorAlertsDraft(m.title)) }} />
  {:else}
  <Page title={p === 'lavori' && allOn && lavoriSub ? (lavoriSub.kind === 'days' ? t.worksDays : lavoriSub.name) : pageTitle[p]} v3 onBack={() => { if (p === 'lavori' && lavoriSub) lavoriSub = null; else openPage(null) }}>
    {#if p === 'launch'}
      <Launch {st} projects={everyProject ?? st.projects} onSession={(n, reopen) => { if (reopen) cmd(n)('reopen'); else { openPage(null); pick(n) } }}
        onLaunch={(pr, first) => { cmd(pr.name)('launch', pr.path, first || undefined); openPage(null) }}
        onNewProject={st.ops?.includes('project_new') && st.project_parents?.length ? newProject : null} />
    {:else if p === 'lavori' && allOn && lavoriSub?.kind === 'session'}{@const x = lavoriSub}
      <!-- I lavori di una sessione che lo stato non elenca più: la stessa vista, senza la chat. -->
      <div class="lvpage"><LavoriSessione {run} look={quiet} session={x.session} rev={st.works_all_rev ?? null} fresh={0} summary={st.results} active still now={st.ts} onCount={null} onChat={null}
        onFile={(id) => { watchSession = x.session; watchOpenId = id; openPage('guardare') }} onAll={() => { watchSession = x.session; watchOpenId = null; openPage('guardare') }} /></div>
    {:else if p === 'lavori' && allOn && !lavoriSub}
      {#if worksAll()}<Insieme page={worksAll()!} st={stShown} {now} run={quiet} onDays={() => (lavoriSub = { kind: 'days' })} onNight={() => openPage('night')} onAddNight={() => openNightDlg()} onRemoveNight={(id) => cmd('')('night_remove', id)}
        onSession={(n, session) => { if (st.sessions.some(s => s.name === n)) openWorks(n); else lavoriSub = { kind: 'session', name: n, session } }} />
      {:else if worksAllFailed()}<p class="lvnone">{t.worksFailedRead} <button type="button" onclick={() => void loadWorksAll(run, st.works_all_rev)}>{t.watchRetry}</button></p>
      {:else}<p class="lvnone" role="status">{t.worksReading}</p>{/if}
    {:else if p === 'lavori'}
      <Lavori onSpeak={(x) => toggle(x)} onWait={unified ? openWait : null} st={stShown} agenda={agenda.page} {events} {now} header="none" part={allOn ? 'days' : 'all'} kpi={kpiData} onApprove={approve} onAgendaEdit={editAgenda} onStart={(a) => sendTo(a.to, a.send)} onDoneForPerson={doneForPerson}
        onAddNight={() => openNightDlg()} onRemoveNight={(id) => cmd('')('night_remove', id)} onNight={() => openPage('night')} onSession={(n) => (worksOn && n !== MASTER ? openWorks(n) : (openPage(null), pick(n)))} {donePages} onLoadDay={loadDone} />
    {:else if p === 'night'}
      <NightPage model={nightModel} error={night.error} loading={night.loading} onRefresh={() => loadNight('user')}
        onChat={(n, sid) => { if (sid) { sidOf = { ...sidOf, [n]: sid }; reading = n; loadTranscript(n) } else { openPage(null); pick(n) } }} onAnswer={(n, x) => cmd(n)('answer', String(x))}
        onApprove={(task) => approve(task, '')} onSend={(n, text) => sendTo(n, text)} />
    {:else if p === 'search'}
      <Search {sent} {events} remote onQuery={search} page={searchPage}
        known={new Set(st.sessions.map(x => x.name))} sessions={st.sessions} now={st.ts} onOpen={(n, entry, sid, live) => { if (n && live === false && sid && entry) { sidOf = { ...sidOf, [n]: sid }; openPage(null); reading = n; void jumpTo(n, entry) } else if (n) { openPage(null); pick(n); if (entry) jumpTo(n, entry) } else openPage('lavori') }} />
    {:else if p === 'usage'}
      <UsagePage panels={quotaPanels} st={stShown} page={kpiPage} data={kpiData} {now} pagella={contiPage?.pagella ?? null} />
    {:else if p === 'guardare'}
      {@render guardare('page')}
    {:else if p === 'seguiti'}
      <Seguiti {run} summary={st.seguiti} onLavori={() => openPage('lavori')} onMaster={() => { openPage(null); pick(MASTER) }} />
    {:else if p === 'prima-raccolta'}
      <PrimaRaccolta {run} summary={st.prima_raccolta} onScreen={(s) => openPage(s === 'home' ? null : s === 'usage' ? 'overview' : s as PageName)} onFeatures={() => openPage('features')} />
    {:else if p === 'prove'}
      <DaProvare {run} focus={proveFocus} onScreen={(s) => openPage(s === 'home' ? null : s === 'usage' ? 'overview' : s as PageName)} onFiles={cardFilesFn} share={st.share} />
    {:else if p === 'decisions'}
      <!-- Con la lista unica la pagina è «Per te» con le sole decisioni, con le stesse righe (app-riall-3-doppioni-16-11). -->
      {#if unified}<PerTeGruppi {run} groups={perTeG.map(g => ({ ...g, voci: g.voci.filter(v => v.group === 'decidi') })).filter(g => g.voci.length)} now={st.ts}
        onSession={(n) => { openPage(null); pick(n) }} onOpenWait={openWait} reread={() => void readWaits(run)} onAnswered={(w) => waitCardsRefresh(w)} />
      {:else}{@render decisionsBody()}{/if}
    {:else if p === 'root'}
      <RootSetup crea={rootCrea} onInfo={() => run(newCmd('root_reg_info', null, null), false, () => true)} onStato={(id) => run(newCmd('root_reg_stato', null, id), false, () => true)}
        onRegistra={(c) => run({ ...newCmd('root_registra', null, c.arg), tipo: c.tipo, spki: c.spki, credential_id: c.credential_id, firma: c.firma, attestazione: c.attestazione }, false, () => true)} />
    {:else if p === 'features'}
      <Features onRoute={(r) => openPage(r === 'usage' ? 'overview' : r as PageName)} />
    {:else if p === 'homeorder'}
      <HomeOrder saved={st.home_order} {unified} onSave={saveHomeOrder} />
    {:else if p === 'settings'}
      <Settings m={devicesOf(st.host, st, freshness(st, now), now, '', __APP_VERSION__, true, null, false, null)}
        devices={linkedDevices(st, remote?.uid ?? null, now) ?? []} now={now} channel={access ? t.channelLocal : remote ? t.channelFirebase : t.channelDemo} onRate={setRate} onVoice={setVoice}
        details={wide ? details : null} onDetails={(on) => { details = on; save('cm.details', on ? '1' : '0') }} {push} onPush={setPush}
        onFeatures={() => openPage('features')} onRoot={st.ops?.includes('root_reg_info') ? () => openPage('root') : null} onShares={st.ops?.includes('shares') ? () => (sharesOpen = true) : null} onHomeOrder={st.ops?.includes('home_order') ? () => openPage('homeorder') : null} onAdd={tr && st.ops?.includes('pair_add') ? () => addDlg?.open() : null} demo={!!demo}
        onRevoke={tr && !demo && st.ops?.includes('unpair') ? (uid) => track(newCmd('unpair', null, uid), t.tapRevoked) : null}
        maxSessions={kpiData?.kpi_health?.sessions_max ?? null} onMaxSessions={tr && canSetMax(st.ops) ? setMaxSessions : null} />
    {:else if p === 'box-aspetta' || p === 'box-lavoro' || p === 'box-esiti'}
      <HomeBox box={p === 'box-aspetta' ? 'aspetta' : p === 'box-lavoro' ? 'lavoro' : 'esiti'} st={stShown} page={kpiPage} {now} onSession={(n) => { openPage(null); pick(n) }} onProve={() => openPage('prove')} onSubagents={(n) => run(newCmd('subagents', n, null)).then(r => (r?.ok ? parseSubagents(r.text) : null))} />
    {:else if p === 'queue'}
      <Queue {st} now={now} skip={queueSkip} onAnswer={(n, arg, op = 'answer') => cmd(n)(op, arg || undefined)} onSession={(n) => { openPage(null); pick(n) }} onDone={attentionDone} onOk={(n, x) => sendTo(n, x)} />
    {:else}
      <p class="soon">{t.soon}</p>
    {/if}
  </Page>{/if}
{/snippet}

<!-- Un account fermo (dato vecchio) non ha il suo riquadro se l'altro è aggiornato, come nella riga in alto (Franz, 08/10 20:32). -->
{#snippet usageV3(details: Snippet | null)}<Utilizzo rings={overview.rings} st={stShown} page={kpiPage} data={kpiData} {now} onDetails={goUsage} {details} />{/snippet}
{#snippet quotaPanels()}{#each overview.rings.some(r => !r.stale) ? overview.rings.filter(r => !r.stale) : overview.rings as r (r.account)}<QuotaPanel ring={r} now={now} dataAgeS={dataAge(st, now)} />{/each}<TodayPanel bars={overview.today} usage={usageRows(st.usage_today)} />{/snippet}

{#snippet inspector()}
  {@const first = st.sessions.find(x => x.name === cols[0])}
  {#if first}<Inspector i={inspect(first, timeline, now)} quotaH5={st.quota[first.account]?.h5 ?? null} loading={!!tr && !timeline} />{/if}
{/snippet}

{#snippet columnTab(name: string, grab: (e: PointerEvent) => void)}
  {@const s = st.sessions.find(x => x.name === name)}
  {#if s}<ColumnTab {s} r={rowOf[name]} {now} onGrab={grab} onFocus={() => focusColumn(name)} onClose={() => setCols(cols.filter(c => c !== name))} />{/if}
{/snippet}

<!-- app-avvisi-posizione-02-12: la sottosezione «Avvisi e suggerimenti» di Sessioni (03/12), la sola casa dei suggerimenti, con la coda intera. -->
{#snippet bandCard()}<AvvisiBand shown={sug.shown} all={sug.all} total={sug.total} {now} onAnswer={suggest} week={suggestions7d(st, kpiData)} />{/snippet}
{#snippet lavoriLeft()}<Lavori onSpeak={(x) => toggle(x)} onWait={unified ? openWait : null} st={stShown} agenda={agenda.page} {events} {now} header="desk" part="left" onApprove={approve} onAgendaEdit={editAgenda} onStart={(a) => sendTo(a.to, a.send)} onDoneForPerson={doneForPerson}
  onAddNight={() => openNightDlg()} onRemoveNight={(id) => cmd('')('night_remove', id)} onNight={() => openPage('night')} onSession={(n) => (worksOn && n !== MASTER ? openWorks(n) : pick(n))} {donePages} onLoadDay={loadDone} />{/snippet}
{#snippet lavoriRight()}<Lavori onSpeak={(x) => toggle(x)} onWait={unified ? openWait : null} st={stShown} agenda={agenda.page} {events} {now} header="none" part="right" kpi={kpiData} onApprove={approve} onAgendaEdit={editAgenda} onStart={(a) => sendTo(a.to, a.send)} onDoneForPerson={doneForPerson}
  onNight={() => openPage('night')} onSession={(n) => (worksOn && n !== MASTER ? openWorks(n) : pick(n))} {donePages} onLoadDay={loadDone} />{/snippet}
{#snippet deskTasks()}<DeskWork part="progress" st={stShown} agenda={agenda.page} {now} {events} {donePages} onLavori={() => openPage('lavori')} />{/snippet}
<!-- Lo scheletro di una colonna della plancia finché il relay non risponde (app-avvio-senza-salto-04-11, Franz 04/11: «compare
     prima semivuota e poi di colpo piena»). -->
{#snippet pskel()}<div class="skel" aria-hidden="true"><i class="h"></i><i></i><i class="s"></i><i></i><i class="s"></i><i></i></div>{/snippet}

{#snippet deskPage()}{#if page}{@render pageView(page)}{/if}{/snippet}
<!-- app-posizioni-sistema-27-11 gruppo 4: il foglio della master sulla plancia senza sessioni; la conversazione arriva spostata qui. -->
{#snippet dashSheet()}{#if master}<MasterSheet {master} entries={transcripts[MASTER] ?? []} stop={sheetAt} onStop={setSheet} onSpeak={(x) => toggle(x, MASTER)} column>
  {#snippet chat()}<div class="mchat" {@attach chatHost('dash')}></div>{/snippet}
</MasterSheet>{/if}{/snippet}

{#if st.guest}
  <!-- app-ospite-12-12 (contratto 1.177): abbinata con un QR d'ospite, la web è solo questo: la home a elenco delle pratiche, la chat
       di una sessione, le impostazioni minime. -->
  {@const g = st.guest}
  <div class="phone guestmode">
    {#if open && st.sessions.some(x => x.name === open)}<div class="cbody">{@render chatOf(open, false)}</div>
    {:else if guestSettingsOpen}<GuestSettings {g} theme={guestTheme === 'day' ? t.themeDay : guestTheme === 'night' ? t.themeNight : t.themeAuto} onTheme={guestNextTheme} onBack={() => (guestSettingsOpen = false)} onExit={leaveGuest} />
    {:else}<GuestHome {st} {g} {now} staleMin={(() => { const f = freshness(st, now); return f.stale ? f.minutes : null })()}
      onOpen={(n) => pick(n)} onPratica={(p) => (guestPratica = p)} onAnswer={answer} onNew={() => void guestNewPratica()} onSettings={() => (guestSettingsOpen = true)} />{/if}
    {#if guestPratica}{@const p = guestPratica}{@const blocked = g.expired || g.usage.at_cap}
      <div class="gsheet" role="dialog" aria-label={p.name} data-testid="ospite-pratica-foglio">
        <button class="gscrim" aria-label={t.back} onclick={() => (guestPratica = null)}></button>
        <div class="gbody"><b>{p.name}</b>{#if p.line}<small>{p.line}</small>{/if}
          {#if g.settings.past && !blocked && st.ops?.includes('conversations')}<button onclick={() => void guestResume(p)}><b>{t.guestResume}</b><small>{t.guestResumeSub}</small></button>{/if}
          {#if g.settings.new_sessions && !blocked && st.ops?.includes('launch')}<button onclick={() => guestLaunch(p)}><b>{t.guestNewSession}</b><small>{t.guestNewSessionSub}</small></button>{/if}
          {#if blocked || (!g.settings.past && !g.settings.new_sessions)}<small>{t.guestNothingAllowed}</small>{/if}</div>
      </div>
    {/if}
  </div>
{:else if dock}
  <!-- app-posizioni-sistema-27-11 gruppo 6: dentro Studio la master è il suo foglio, con la conversazione com'è nel foglio della home. -->
  <DockEmbed master={master ?? dockCached?.master ?? ghost(MASTER)} entries={transcripts[MASTER] ?? dockCached?.entries ?? []} onSpeak={(x) => toggle(x, MASTER)}>
    {#snippet chat()}{@render chatOf(MASTER, true, true)}{/snippet}
  </DockEmbed>
{:else if embed}
  <div class="embedded v3">{@render chatOf(MASTER, true)}</div>
{:else if panel}
  <!-- Le ultime chat viste restano montate e nascoste: sempre nello stesso ordine, perché un nodo spostato perde il suo scorrimento, e con
       `visibility`, non `content-visibility: hidden`: con quello al ritorno la lista parte alta quanto lo schermo e lo scorrimento si azzera. Una pagina aperta (un file, una scheda) copre la chat e la ritrova com'era. -->
  <div class="phone panelpage" class:larga={panelLarge} data-testid="pannello" data-tab={tabName(panelTab)}>{#if page}{@render pageView(page)}{/if}
    {#each [...panelViews].sort() as n (n)}{@const on = n === panel && !page}<div class="cbody" class:pback={!on} inert={!on} data-panel={n}><svelte:boundary onerror={errorAt}>{@render chatOf(n, true)}{#snippet failed(_e, reset)}<ChatRotta name={n} retry={reset} />{/snippet}</svelte:boundary></div>{/each}
  </div>
{:else if wide}
  <!-- Cruscotto e plancia montati una volta (app-fluidita-montaggio-06-11, lib/park.ts): quello che non si vede resta montato fuori
       dal documento; il secondo si monta la prima volta che la pagina è ferma, e da lì aprire e chiudere una sessione li scambia
       invece di rifarli. La chat della master è una sola e passa nel pannello di quello che si vede. -->
  {#if keepBoth || deskDashboard}<div class="wslot"><div class="wslot" {@attach park(deskDashboard)}>
  <!-- Le sessioni prima (app-sessioni-evidenti-06-11, scelta J2 di Franz, 06/11 00:52): Sessioni, Tocca a te con Esiti chiuso in
       fondo, Risorse; le altre nell'ordine della home. -->
  <!-- Le sessioni a sé (app-home-sessioni-a-se-08-11, scelta A di Franz 08/11 18:35): la colonna Sessioni prima, poi le categorie
       nell'ordine della home, Lavori (Notte, In corso, Esiti e Fatto oggi) in una colonna sua. -->
  <!-- app-master-colonna-plancia-30-11 (Franz 30/11 15:15 «Quinta colonna», 19:02 «Almeno 360 px»): senza sessioni la master è l'ultima
       colonna della plancia, con la cima, l'altezza e la distanza delle altre; ogni colonna almeno 360 px (prima il foglio galleggiava a
       destra sopra Lavori). -->
  <Plancia {width} order={['sessions', ...decodeCats(st.home_order).map(c => c.id).filter(id => id !== 'out')]} top={null}
    sheet={master && !cols.includes(MASTER) ? dashSheet : null}>
    {#snippet head()}<AppBar {st} now={now} openCount={summary.open} onPage={openPage} onFeedback={openFeedback} quota={false} />{/snippet}
    <!-- Lo spazio in cima della home (app-home-in-cima-02-11): una fascia a tutta larghezza sopra le colonne. -->
    {#snippet topBand()}{@render homeView('top')}{/snippet}
    {#snippet you()}{#if ready}<div class="pboot" class:boot={bootFade} style:animation-delay="0ms"><DeskHead kind="you" h={kpiHeadOf(st, kpiPage, now)} master={fromMaster} {st} {now} onOpen={() => { openPage(null); boardFilter.on = 'aspetta' }} />{@render homeView('you')}</div>{:else}{@render pskel()}{/if}{/snippet}
    {#snippet sessions()}{#if ready}<div class="pboot" class:boot={bootFade} style:animation-delay="0ms"><DeskHead kind="work" h={kpiHeadOf(st, kpiPage, now)} {st} {now} open={summary.open} onOpen={() => openPage('box-lavoro')} />{@render homeView('sessions')}</div>{:else}{@render pskel()}{/if}{/snippet}
    <!-- Con la master doppia (Franz 17/12) Lavori sta sotto Bacheca come una sua voce, che si apre e si chiude (`fold`). -->
    {#snippet work(fold: PlanciaFold | null)}{#if ready}{@const prog = lavoriInProgress(st, agenda.page, now, Intl.DateTimeFormat().resolvedOptions().timeZone, todayIso()).total}<div class="pboot" class:boot={bootFade} style:animation-delay="60ms">{#if fold}<FoldHead icon="play_circle" title={t.catName.work} count={String(prog)} right={t.deskLavoriSub(kpiHeadOf(st, kpiPage, now).outcomes ?? 0)} open={fold.open} onToggle={fold.toggle} testid="plancia-lavori" />{:else}<DeskHead kind="work" h={kpiHeadOf(st, kpiPage, now)} {st} {now} progress={prog} onOpen={() => openPage('lavori')} />{/if}{#if !fold || fold.open}{@render homeView('work')}<DeskWork part="done" st={stShown} agenda={agenda.page} {now} {events} {donePages} onLavori={() => openPage('lavori')} />{/if}</div>{:else}{@render pskel()}{/if}{/snippet}
    {#snippet out()}{#if ready}<div class="pboot" class:boot={bootFade} style:animation-delay="120ms"><DeskHead kind="out" h={kpiHeadOf(st, kpiPage, now)} {st} {now} onOpen={() => openPage('box-esiti')} />{@render homeView('out')}<DeskNight night={nightModel} loading={night.loading} onNight={() => openPage('night')} /><DeskWork part="done" st={stShown} agenda={agenda.page} {now} {events} {donePages} onLavori={() => openPage('lavori')} /></div>{:else}{@render pskel()}{/if}{/snippet}
    {#snippet tools()}{#if ready}<div class="pboot" class:boot={bootFade} style:animation-delay="180ms"><DeskHead kind="tools" h={kpiHeadOf(st, kpiPage, now)} {st} {now} onOpen={() => openPage('overview')} />{@render homeView('tools')}<DeskTools {st} {now} onPick={card} onTalk={talk} onLaunch={(pr) => cmd(pr.name)('launch', pr.path)} /></div>{:else}{@render pskel()}{/if}{/snippet}
  </Plancia>
  </div></div>{/if}
  <!-- Con le sessioni aperte la master è lo stesso foglio, sopra la colonna della home (HomePane); le colonne non si spostano
       (app-posizioni-sistema-27-11 gruppi 4 e 5). -->
  {#if keepBoth || !deskDashboard}<div class="wslot">
  <div class="deskwrap" {@attach park(!deskDashboard)}>
  <div class="dstage">
  <!-- Con la master la home sta a destra, sotto il suo foglio (app-posizioni-sistema-27-11 gruppo 4); le frecce della home restano solo
       senza master. -->
  <Desk {cols} {shares} front={deskFront} onStrips={(x) => (deskStrips = x)} homeRight={master ? true : homeRight} tab={wco ? columnTab : null} onCols={dropCols} onShares={setShares} override={page ? deskPage : null} details={details && cols.length && !page ? inspector : null}
    onHomeSide={master ? null : () => smooth(() => { homeRight = !homeRight; save('cm.home_right', homeRight ? '1' : '0') })}>
    {#snippet home()}{@render homePane()}{/snippet}
    <!-- app-colonne-strette-05-11 (scelta A): la colonna senza posto leggibile è una striscia; la X la toglie come quella della testata. -->
    {#snippet strip(name, open)}
      {@const ses = st.sessions.find(x => x.name === name)}
      <div class="cstrip" role="button" tabindex="0" aria-label={t.stripOpen(name)} title={name} onclick={open} onkeydown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); open() } }}>
        <button class="sx" aria-label={t.tabletClose(name)} title={t.tabletClose(name)} onclick={(e) => { e.stopPropagation(); setCols(cols.filter(c => c !== name)) }}>
          <svg viewBox="0 0 24 24" width="18" height="18"><path d="M6 6l12 12M18 6 6 18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" /></svg>
        </button>
        {#if ses}<Badge s={ses} size={22} />{/if}
        <span class="sname">{name}</span>
      </div>
    {/snippet}
    {#snippet column(name, grab)}
      {@const held = heldCols.includes(name)}
      {@const phase = splashOf(name, true)}
      {@const hr = headRow(name)}
      <div class="column" data-col={name} class:boot={bootFade}>
        {#if !ready}
          <!-- Lo scheletro della colonna salvata finché il relay non risponde (app-avvio-senza-salto-04-11). -->
          <div class="skel" aria-hidden="true"><i class="h"></i><i></i><i class="s"></i><i></i><i class="s"></i></div>
        {:else}
        {#if hr && !wco}<ColumnHead r={hr} now={now} onClose={() => (held ? dropCol(name) : setCols(cols.filter(c => c !== name)))} onGrab={grab} />{/if}
        <div class="cbody">{#if name === MASTER}{@render chatOf(name, true)}{:else}<div class="wslot" {@attach colHost(name)}></div>{/if}
          {#if phase}<CloseSplash {phase} column onArm={(w) => arm(name, w)} onDismiss={() => (leaving = null)} onHome={() => dropCol(name)} onReopen={phase.kind === 'closed' && st.ops?.includes('reopen') ? () => { cmd(name)('reopen'); dropCol(name) } : null} />{/if}
        </div>
        {/if}
      </div>
    {/snippet}
    <!-- Senza colonne il cruscotto a tre colonne (Franz, 21/10 13:02): cosa serve da te, il lavoro, numeri e strumenti. -->
    {#snippet empty()}
      {#if !deskDashboard}<Dash {st} {now} cols={dashColumns(width)} night={nightModel} {nightTitle} nightLoading={night.loading} onNight={() => openPage('night')}
        {lavoriLeft} {lavoriRight} quota={quotaPanels} onPick={card} onTalk={talk}
        onLaunch={(pr) => cmd(pr.name)('launch', pr.path)} />{/if}
    {/snippet}
  </Desk>
  <!-- + e › nel bordo accanto a ogni sessione della home (app-sessione-sostituisci-03-11). -->
  {#if cols.length && !page}<SwapPills shown={cols} homeRight={master ? true : homeRight} onAdd={(n) => { if (!cols.includes(n)) setCols(add(cols, n)) }} onClose={(n) => setCols(cols.filter(c => c !== n))} />{/if}
  </div>
  </div>
  </div>{/if}
  {#if master && !cols.includes(MASTER)}<div class="wslot"><div class="wslot" {@attach chatNode}>{@render chatOf(MASTER, true, true)}</div></div>{/if}
  {#each colChats as n (n)}<div class="wslot"><div class="wslot" {@attach colChat(n)}>{@render chatOf(n, true)}</div></div>{/each}
{:else}
  <div class="phone">
    <InAppBar />
    {#if page}{@render pageView(page)}{:else}
      {@const phase = session ? splashOf(session.name) : null}
      <div class="strip" {@attach mountStrip} onscroll={swiped}>
        {#each pages as p, i (p ?? '')}
          <div class="pg">
            {#if i >= Math.floor(stripAt) - 1 && i <= Math.ceil(stripAt) + 1}
              {#if p == null}{@render homePane()}
              {:else if session && p === session.name}
                {@const sn = session.name}
                <div class="cbody" style:view-transition-name="page-fly">{@render chatOf(sn, false)}
                  {#if phase}<CloseSplash {phase} onArm={(w) => arm(phase.name, w)} onDismiss={() => (leaving = null)} onHome={splashHome} onReopen={phase.kind === 'closed' && st.ops?.includes('reopen') ? () => { cmd(sn)('reopen'); splashHome() } : null} />{/if}
                </div>
              {:else}<div class="cbody">{@render chatOf(p, false)}</div>{/if}
            {/if}
          </div>
        {/each}
      </div>
    {/if}
  </div>
{/if}
{#if shareFolder && !st.guest}<ShareFlow {st} folder={shareFolder} run={shareRun} link={RELEASES} onClose={() => (shareFolder = null)} />{/if}
{#if sharesOpen && !st.guest}<SharesPage {st} run={shareRun} link={RELEASES} onBack={() => (sharesOpen = false)} {say} />{/if}
<AddDevice bind:this={addDlg} origin={CANONICAL} ask={() => tr ? tr.send(newCmd('pair_add', null, null)) : Promise.resolve(null)} />
<!-- Il contatore dei fotogrammi nascosto (app-fluidita-06-11): montato solo quando è acceso. -->
{#if meter.on}<FrameMeter />{/if}
{#if reading}
  <div class="embedded reading">
    <div class="rbar"><button class="rclose" aria-label={t.close} onclick={() => (reading = null)}>✕</button><b>{reading}</b><small>{t.readOnly}</small></div>
    {@render chatOf(reading, true)}
  </div>
{/if}
{#if rootScheda}<RootSheet r={rootScheda} {now} dove={rootDove} onRegistra={rootRegistra} onFirma={rootFirma} onClose={() => { rootAperta = null }}
  onApprova={(r, firma) => run({ ...newCmd('root_approva', null, r.id), firma }, false, () => true)} onRifiuta={(r) => run(newCmd('root_rifiuta', null, r.id))} />
{:else if rootDaChiedere.length && rootDove.dove !== 'qui' && page !== 'root' && !st.guest && !panel}<RootAvviso rr={rootDaChiedere} dove={rootDove} {now} up={newVersion} onApri={(id) => { rootAperta = id }} onRegistra={rootRegistra} />
{:else if rootDaChiedere.length && page !== 'root' && !st.guest && !panel}<button class="rootbar" class:up={newVersion} data-testid="root-riga" onclick={() => { rootAperta = rootDaChiedere[0].id }}>
  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z M12 8v4 M12 16h.01" /></svg>
  <span>{t.root.pending(rootDaChiedere.length)}</span><b>{t.root.open}</b></button>{/if}
{#if newVersion}<button class="newver" data-testid="versione-nuova" onclick={() => void reloadFresh()}>{t.newVersion}</button>{/if}
{#if demo}<div class="demobar" data-testid="demo-avviso"><span>{t.demoBanner}</span>{#if demoWhy === 'offline'}<button onclick={demoRetry}>{t.demoRetry}</button>{:else if demoWhy === 'denied'}<button onclick={demoPair}>{t.demoPair}</button>{/if}</div>{/if}
{#if !demo && (!ready || down)}<span class="demo mono">{ready ? t.relayDown : t.relayConnecting}</span>{/if}
{#if notice}<div class="notice" role="status">{notice}</div>{/if}
{#if askShown && !embed && !panel}{@const a = askShown}<AvvisoRichiesta ask={a} onOpen={() => { openPage(null); pick(a.session); deskFront = { name: a.session } }} onClose={() => (asks = asks.filter(x => x !== a))} />{/if}
<UndoSnack />
{/if}

<!-- «Aggiungi alla notte»: lo stesso foglio di Lancia, solo progetti (LaunchSheet con night_add). -->
<dialog bind:this={nightDlg} class="sheet" onclick={(e) => e.target === e.currentTarget && nightDlg?.close()}>
  <h2>{t.nightAddTitle}</h2>
  <NightAgendaPicker onDone={() => nightDlg?.close()} />
  <Launch {st} projects={everyProject ?? st.projects} action={t.nightAddTitle} onLaunch={(pr, text) => { cmd(pr.name)('night_add', pr.path, text); nightDlg?.close() }} />
</dialog>

{#if fbOn}
<dialog bind:this={fbDlg} class="sheet fbsheet" aria-label={t.feedbackTitle} onclick={(e) => e.target === e.currentTarget && (fbOn = false)} oncancel={() => (fbOn = false)}>
  <h2>{t.feedbackTitle}</h2>
  <Feedback tech={fbTech} onGrab={'getDisplayMedia' in (navigator.mediaDevices ?? {}) ? fbGrab : null} onPrepare={st.ops?.includes('feedback_app') ? fbPrepare : null} onSend={st.ops?.includes('feedback_app') ? fbSend : null} onDone={() => (fbOn = false)} />
</dialog>
{/if}

<!-- app-copia-url-link-01-12: il menu dei link dei messaggi (clic destro o pressione lunga), uno solo, sopra tutto. -->
<LinkMenu />
<ShrinkOffer bind:this={shrinkDlg} />
<FilmSheet bind:this={filmDlg} upload={filmUp} read={filmRead} limit={maxFileBytes(st.share)} />

<style>
  /* La pagina «Lavori» (app-lavori-insieme-28-12): la vista di una sessione chiusa, e l'attesa della prima risposta. */
  .lvpage { max-width: 866px; margin-inline: auto; padding: 4px 12px 28px; }
  .lvnone { margin: 12px; color: var(--tx2); }
  .lvnone button { min-height: 44px; padding: 0 8px; color: var(--busy); }
  /* app-ospite-12-12: il foglio della pratica chiusa dell'ospite. */
  .gsheet { position: fixed; inset: 0; z-index: 55; display: flex; flex-direction: column; justify-content: flex-end; }
  .gscrim { position: absolute; inset: 0; background: rgb(0 0 0 / .55); }
  .gbody { position: relative; background: var(--surface); color: var(--text); border-radius: 28px 28px 0 0; padding: 20px 20px calc(28px + env(safe-area-inset-bottom, 0px)); display: flex; flex-direction: column; gap: 12px; width: min(640px, 100vw); margin: 0 auto; box-sizing: border-box; }
  .gbody > b { font: 600 22px/1.2 var(--display, inherit); }
  .gbody small { color: var(--text2); }
  .gbody button { display: flex; flex-direction: column; align-items: flex-start; gap: 2px; padding: 16px; border-radius: 20px; background: var(--low); color: var(--text); text-align: left; }
  .phone { height: 100%; display: flex; flex-direction: column; max-width: var(--chatw, 760px); margin: 0 auto; }
  .list { flex: 1; min-height: 0; }
  .strip { flex: 1; min-height: 0; display: flex; overflow-x: auto; overflow-y: hidden; scroll-snap-type: x mandatory; overscroll-behavior-x: contain; scrollbar-width: none; }
  .strip::-webkit-scrollbar { display: none; }
  .demobar button { flex: none; padding: 4px 10px; border-radius: 999px; background: var(--wait); color: var(--bg); font-weight: 600; font-size: 12.5px; }
  .rootbar { position: fixed; bottom: calc(16px + env(safe-area-inset-bottom)); left: 50%; transform: translateX(-50%); z-index: 71; display: flex; align-items: center; gap: 10px;
    width: max-content; max-width: calc(100% - 24px); min-height: 48px; padding: 8px 18px 8px 14px; border-radius: 999px; border: 1px solid color-mix(in srgb, var(--wait) 50%, transparent);
    background: color-mix(in srgb, var(--wait) 14%, var(--s1)); color: var(--tx); font: 500 14.5px var(--sans); box-shadow: 0 6px 20px rgb(0 0 0 / .35); cursor: pointer;
    transition: transform .16s cubic-bezier(.23, 1, .32, 1); }
  .rootbar:active { transform: translateX(-50%) scale(.97); }
  .rootbar.up { bottom: calc(68px + env(safe-area-inset-bottom)); }
  .rootbar svg { width: 20px; height: 20px; flex: none; fill: none; stroke: var(--wait); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .rootbar b { font: 600 15px var(--display); color: var(--wait); }
  .newver { position: fixed; bottom: calc(16px + env(safe-area-inset-bottom)); left: 50%; transform: translateX(-50%); z-index: 70; padding: 10px 16px; border-radius: 999px; background: var(--act); color: var(--on-act); font-size: 14px; font-weight: 600; box-shadow: 0 4px 16px rgb(0 0 0 / .25); max-width: calc(100% - 32px); }
  .demobar { position: fixed; top: env(safe-area-inset-top); left: 0; right: 0; z-index: 60; display: flex; align-items: center; justify-content: space-between; gap: 10px; min-height: 36px; box-sizing: border-box; padding: 4px 12px; background: color-mix(in srgb, var(--wait) 22%, var(--bg)); color: var(--wait); font-size: 12.5px; font-weight: 500; }
  .pg { flex: 0 0 100%; min-width: 0; scroll-snap-align: start; scroll-snap-stop: always; display: flex; flex-direction: column; }
  .reading:empty { display: none; }
  .nomaster { display: flex; align-items: center; gap: 12px; margin: 8px 16px; padding: 14px 16px; border-radius: 20px; background: var(--low); }
  .nomaster span { flex: 1; display: flex; flex-direction: column; gap: 2px; }
  .nomaster small { color: var(--text2); font-size: 14px; }
  .nomaster button { height: 44px; padding: 0 20px; border-radius: 999px; background: var(--primary); color: var(--on-primary); font-weight: 500; }
  /* PC spento: la card si spegne anche lei, niente tasto (app-master-avvia-19-11). */
  .nomaster.off b { color: var(--text2); }
  /* Si sta avviando: un <progress> indeterminato, annunciato come tale, con l'anello che gira (lento con meno movimento). */
  .spin { flex: none; inline-size: 22px; block-size: 22px; border-radius: 50%; appearance: none; border: 0; background: conic-gradient(var(--primary) 0 90deg, var(--s2) 0); mask: radial-gradient(farthest-side, transparent calc(100% - 3px), #000 calc(100% - 2.5px)); animation: spin 1s linear infinite; }
  .spin::-webkit-progress-bar, .spin::-webkit-progress-value { background: none; }
  .spin::-moz-progress-bar { background: none; }
  @media (prefers-reduced-motion: reduce) { .spin { animation-duration: 3s; } }
  @media (forced-colors: active) { .spin { forced-color-adjust: none; background: conic-gradient(CanvasText 0 90deg, Canvas 0); } }
  @keyframes spin { to { rotate: 1turn; } }
  .reading { padding: 8px 0; }
  .column { height: 100%; display: flex; flex-direction: column; }
  /* All'avvio (app-avvio-senza-salto-04-11): lo scheletro della colonna salvata, poi il contenuto entra con un'assolvenza breve e
     un leggero spostamento, con la durata e la curva della coreografia della home (v3.css). */
  .skel { display: flex; flex-direction: column; gap: 12px; padding: 18px 16px; }
  .skel i { display: block; height: 14px; border-radius: 7px; background: var(--s2); width: 70%; }
  .skel i.h { height: 22px; width: 45%; margin-bottom: 10px; }
  .skel i.s { width: 50%; }
  .column.boot > :global(*) { animation: boot-in calc(var(--reflow-ms) * .35) var(--reflow-ease) both; }
  /* La plancia al primo stato: le colonne entrano una dopo l'altra, 60 ms fra l'una e l'altra. */
  .pboot.boot { animation: boot-in calc(var(--reflow-ms) * .6) var(--spring-fx) both; }
  @media (prefers-reduced-motion: reduce) { .pboot.boot { animation: boot-fade 150ms ease-out both; } }
  /* A onda (app-effetti-movimenti-04-11, punto 6): ogni colonna sale di 14 px e si assesta con la molla, una dopo l'altra. */
  @keyframes boot-in { from { opacity: 0; translate: 0 14px; scale: .985; } }
  @media (prefers-reduced-motion: reduce) { .column.boot > :global(*) { animation: boot-fade 150ms ease-out both; } }
  @keyframes boot-fade { from { opacity: 0; } }
  .cbody { flex: 1; min-height: 0; position: relative; display: flex; flex-direction: column; }
  .panelpage { position: relative; }
  /* `--chatw` è il limite di larghezza di tutta la chat (Feed, Chat, QuestionCard): qui quanto la finestra, cioè nessuno. Immagini e file
     restano come nella chat stretta (`--filew`, scelta di Franz del 29/12): una schermata del telefono occuperebbe tre videate. */
  .panelpage.larga { --chatw: 100vw; --filew: 660px; }
  .cbody.pback { position: absolute; inset: 0; visibility: hidden; pointer-events: none; }
  .soon { color: var(--text2); padding: 24px; }
  .sheet { margin: auto; border: 0; color: var(--text); background: var(--surface); padding: 20px 0 0; width: min(600px, 100vw); max-height: 90vh; border-radius: 28px; }
  .sheet::backdrop { background: rgb(0 0 0 / .55); }
  .fbsheet { overflow-y: auto; }
  .sheet h2 { font-size: 22px; font-weight: 600; padding: 0 20px; }
  @media (max-width: 599px) { .sheet { margin: auto 0 0; max-width: 100vw; border-radius: 28px 28px 0 0; } }
  .notice { position: fixed; left: 50%; bottom: 72px; transform: translateX(-50%); max-width: min(560px, calc(100vw - 32px)); padding: 10px 16px; border-radius: 16px; background: var(--surface); color: var(--text); box-shadow: 0 4px 16px rgb(0 0 0 / .35); z-index: 20; }
  .demo { position: fixed; right: 12px; bottom: 6px; opacity: .6; pointer-events: none; }
  @media (max-width: 839px) { .demo { bottom: 0; right: 50%; transform: translateX(50%); font-size: 11px; } }
  .embedded { position: fixed; inset: 0; display: flex; flex-direction: column; background: var(--bg); }
  .embedded.reading { z-index: 70; }
  /* Sola lettura: niente campo di scrittura, né avvisi di altre sessioni. */
  .embedded.reading :global(form.field), .embedded.reading :global(.elsewhere) { display: none; }
  .rbar { display: flex; align-items: center; gap: 10px; padding: 8px 12px; border-bottom: 1px solid var(--line); }
  .rbar b { flex: 1; min-width: 0; white-space: nowrap; overflow: hidden; }
  .rbar small { color: var(--text2); font: 500 12.5px/1 var(--mono); }
  .rclose { width: 40px; height: 40px; border-radius: 50%; background: var(--high); color: var(--text); }
  /* La plancia con le sessioni aperte: le colonne, e la master nel foglio sopra la colonna della home (app-posizioni-sistema-27-11 gruppo 5). */
  .deskwrap { height: 100%; display: flex; min-height: 0; }
  /* Esiti chiuso in fondo a Tocca a te (J2): come i titoli dei gruppi; il tocco apre il foglio degli esiti. */
  /* Le stesse misure dei titoli dei gruppi (.sec della home: 18/700, icona a 8 px, numero 15/600; web-tocca-apribile-06-11):
     icona allineata a 13 px e stesso passo fra le righe. */
  /* La striscia (app-colonne-strette-05-11): la X in alto, il pallino, il nome in verticale dal basso in alto. */
  .cstrip { height: 100%; display: flex; flex-direction: column; align-items: center; gap: 10px; padding: 8px 0; cursor: pointer; background: var(--bg); min-height: 0; }
  .cstrip .sx { width: 32px; height: 32px; display: grid; place-items: center; border-radius: 16px; color: var(--text2); }
  .cstrip .sname { writing-mode: vertical-rl; transform: rotate(180deg); white-space: nowrap; overflow: hidden; min-height: 0; font: 600 14px var(--display); color: var(--text); }
  .dstage { flex: 1; min-width: 0; display: flex; flex-direction: column; min-height: 0; }
  .dstage > :global(:first-child) { flex: 1; min-height: 0; }
  /* La sfumatura in fondo alla home che scorre (fadeEnd; app-sfumatura-master-home-06-11, Franz 06/11 12:52). */
  .list :global(section.home.fade-end) { -webkit-mask-image: linear-gradient(to bottom, #000 calc(100% - 32px), transparent); mask-image: linear-gradient(to bottom, #000 calc(100% - 32px), transparent); }
  .mchat { flex: 1; min-height: 0; display: flex; flex-direction: column; }
  .wslot { display: contents; }
</style>
