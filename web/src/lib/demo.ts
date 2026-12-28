import demoFaviconsRaw from '../../../core/src/main/resources/it/pixelbox/cmwatch/transport/demo-favicons.json?raw'
import { demoHasWorks } from './demoWorks'
import stateRaw from '../../../contract/state-1-question.json?raw'
import monitorsMockup from '../../../core/src/test/resources/monitors-mockup.json'
import type { Approval, FdRuns, Handoffs, MonitorCard, MonitorsPage, Subagent, Subagents } from './contract'
import { DEFAULT_CATS, encode as encodeCats, toTop } from './homeCats'
import idleRaw from '../../../contract/state-2-idle.json?raw'
import changesRaw from '../../../contract/changes-sample.json?raw'
import eventsRaw from '../../../contract/events-sample.json?raw'
import nightRaw from '../../../contract/night-report-sample.json?raw'
import { decodeChanges, decodeState } from './contract'
import type { AgendaPage, ChangedFile, Event, SearchPage, Session, State, StepDiff, TimelinePage, TranscriptEntry, PrimaRaccoltaPage, SeguitiPage, ResultItem, ResultsPage } from './contract'
import type { Sent, Status } from './chatRules'
import type { Sample } from './quotaHistory'
import type { Commitment, DecisionsPage, WaitFile, WaitItem, KpiData, PluginsPage, ProvePage, SystemStatus, TimelineEvent } from './contract'
import { midnight } from './kpi'
import type { NightReport } from './night'
import { lang } from './lang'

// Il mondo della demo, porta di FakeTransport.kt e DemoText.kt: le fixture del contratto con i nomi e i testi della demo
// dell'app (payments-api, storefront, blog, pricing-page), portate ad adesso. In più, rispetto all'app, la master e una
// conversazione breve per sessione, perché la web app mostri la chat.
//
// I conti tornano (Franz, 15/10 20:36: «la demo deve essere affidabile»): niente eventi nel futuro, nessuna risposta a una
// domanda ancora aperta, nessun limite di quota su un account all'11 %, la domanda della notte è quella aperta adesso.
//
// In inglese i testi della demo sono inglesi (Franz, 13/10 21:48); le righe «Esito:» e «Prossimi:» restano: sono il
// formato con cui le sessioni chiudono il turno, e la web app le mostra come «Outcome» e come tasti.
/** Le favicon inventate della demo (app-favicon-siti-18-11), le stesse della demo del telefono (FakeTransport). */
export const demoFavicons: { hashes: Record<string, string>; images: Record<string, { hash: string; domain: string; mime: string; data: string; width: number; height: number; at: number }> } = JSON.parse(demoFaviconsRaw)
const en = lang === 'en'

/** DemoText.kt: frasi più lunghe prima delle più corte che le contengono. Più, solo qui, la domanda col token in chiaro. */
const DRESS: [string, string][] = [
  // Contratto 1.153: le fixture del relay accorciano la domanda («client ok pending»), nelle tre forme.
  ["Deploy ready with DEPLOY_TOKEN=dpl_9f8e7d6c5b4a, client ok pending. Deploy now?", 'Staging is green. Deploy 2.8.0?'],
  ["Deploy ready with DEPLOY_TOKEN=•••, client ok pending. Deploy now?", 'Staging is green. Deploy 2.8.0?'],
  ['Deploy ready with DEPLOY_TOKEN=\u2022\u2022\u2022, client ok pending. Deploy now?', 'Staging is green. Deploy 2.8.0?'],
  ["Deploy ready with DEPLOY_TOKEN=dpl_9f8e7d6c5b4a, waiting for the client's ok. Deploy now?", 'Staging is green. Deploy 2.8.0?'],
  ["Deploy ready with DEPLOY_TOKEN=\u2022\u2022\u2022, waiting for the client's ok. Deploy now?", 'Staging is green. Deploy 2.8.0?'],
  ['Deploy ready with DEPLOY_TOKEN=\\u2022\\u2022\\u2022, waiting for the client\'s ok. Deploy now?', 'Staging is green. Deploy 2.8.0?'],
  // Il comando e lo schema col vecchio nome del plugin: nella demo quello di oggi.
  ['team-supervisor', 'supervisor'],
  ["Deploy ready, waiting for the client's ok. Deploy now?", 'Staging is green. Deploy 2.8.0?'],
  ['Esito: migrations 008-011 applied, tests green.\\nThe test seeds and the admin page are still to review.',
    'Applied migrations 008-011 for saved carts and gift cards; all 214 tests are green.\\nThe seed data and the new orders admin page are still to review, and the gift card flow needs a manual check on staging.'],
  ['Esito: README rewritten with the three sections asked for.',
    'Rewrote the post on edge caching with the three sections you asked for, added the benchmark table and fixed three broken links.'],
  ['Esito: seeds and admin page reviewed, 42 tests green.', 'Reviewed the seed data and the orders admin page; 214 tests green and the gift card flow checked on staging.'],
  ['Migrations 008-011 applied, tests green', 'Applied migrations 008-011 for saved carts and gift cards; all 214 tests green'],
  ['Review the seeds', 'Review the seed data and the new orders admin page'],
  ['README rewritten', 'Rewrote the post on edge caching, added the benchmark table and fixed three broken links'],
  ['Run the test suite', 'Run the checkout test suite after the Stripe webhook refactor'],
  ['Wait for the go', "Wait for the client's go, then deploy 2.8.0"],
  ['Pick up the pricing page', 'Pick up the pricing page redesign for the App Store listing'],
  ['Deploy ready', 'Refund endpoint ready'],
  ['Deploy 2.4 to production now', 'Deploy 2.8.0 to production now'],
  ['Update the changelog for 2.4 and check the migration notes', 'Update the changelog for 2.8.0 and check the release notes'],
  ...NAMES(),
  ['crostini-demo', 'dev-laptop'],
  // La quota di lavoro della fixture è «stale» e senza finestra di 5 ore: nel video sembrava un errore (17/09 02:30).
  ['"h5": null,\n      "w7": 75,', '"h5": 38,\n      "w7": 75,'],
  ['"stale": true,\n      "kind": "work"', '"stale": false,\n      "kind": "work"'],
]
function NAMES(): [string, string][] {
  return [['ledger-api', 'payments-api'], ['atlas-shop', 'storefront'], ['field-notes', 'blog'], ['orbit-docs', 'pricing-page']]
}
export const dress = (json: string, pairs = DRESS) => pairs.reduce((s, [a, b]) => s.split(a).join(b), json)

/** La finestra delle 5 ore in corso da tre ore (FakeTransport: DEMO_WINDOW_LEFT_S). */
const WINDOW_LEFT_S = 2 * 3600

const isoDay = (t: number) => new Intl.DateTimeFormat('en-CA', { year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date(t * 1000))

/** Il risultato dell'op `plugins`: gli stessi due di `state.plugins`, più gli aggiornati e le skill. */
export const pluginsDemo = (now: number): PluginsPage => ({ checked_at: now - 2400, accounts: [{ account: 'personal', plugins: [
  { id: 'docs-helper@demo', name: 'docs-helper', installed: '1.2.0', latest: '1.3.0', update: true },
  { id: 'release-notes@demo', name: 'release-notes', installed: '0.9.1', latest: '0.9.4', update: true },
  { id: 'test-runner@demo', name: 'test-runner', installed: '2.0.0', latest: '2.0.0', update: false },
], skills: [{ name: 'changelog', version: '1.0' }] }] })

/** Contratto 1.99: gli elenchi dietro le due righe della home, solo nomi della demo. */
export const proveDemo = (now: number): ProvePage => ({ at: now, n: 2, builds: 1, ko: [], red: [], groups: [{ build: 'demo-rc-2', n: 2, at: now - 3600, tasks: ['demo-cart', 'demo-users'], prove: [
  { id: 1, task: 'demo-cart', short: en ? 'Cart totals' : 'Totali del carrello', build: 'demo-rc-2', dove: 'box-esiti', fai: en ? 'Open today\'s outcomes' : 'Apri gli esiti di oggi', atteso: en ? 'The cart outcome is under Done' : 'L\'esito del carrello sta sotto Fatto', at: now - 3600, wid: 'w00000000d4' },
  { id: 2, task: 'demo-users', short: en ? 'Users table' : 'Tabella utenti', build: 'demo-rc-2', dove: 'lavori', fai: en ? 'Open Work' : 'Apri Lavori', atteso: en ? 'The users table is in progress' : 'La tabella utenti è in corso', at: now - 3600 },
] }] })
/** Contratto 1.100: la prima raccolta a un passo dalla fine, dati del mondo della demo; manca il sì sulle sessioni passate. */
export const primaDemo = (now: number): PrimaRaccoltaPage => ({ at: now, status: 'ask', done: 9, total: 10, consent: null, cost: 0,
  ask_text: en ? 'May I read your past sessions of the last 14 days, to count them and pick up what they left open? The data stays on this machine; it reaches the phone encrypted.' : 'Posso leggere le sessioni passate degli ultimi 14 giorni, per contarle e riprendere quello che hanno lasciato aperto? I dati restano su questa macchina; al telefono arrivano cifrati.',
  sections: [
    { key: 'machine', dove: 'usage', n: 1, text: en ? 'This PC: 16 GB, 2 sessions at work' : 'Questo PC: 16 GB, 2 sessioni al lavoro' },
    { key: 'hosts', dove: 'settings', n: 0, why: en ? 'No other machine is connected.' : 'Nessuna altra macchina collegata.', when: en ? 'It fills when you add one from Settings.' : 'Si riempie quando ne aggiungi una dalle Impostazioni.' },
    { key: 'quota', dove: 'usage', n: 1, text: en ? '1 account, 22% of the 5 hours' : '1 account, 22% delle 5 ore' },
    { key: 'plugins', dove: 'settings', n: 12, text: en ? '12 plugins, 2 to update, 30 skills' : '12 plugin, 2 da aggiornare, 30 skill' },
    { key: 'projects', dove: 'launch', n: 6, text: en ? '6 projects' : '6 progetti' },
    { key: 'live', dove: 'home', n: 4, text: en ? '4 open sessions' : '4 sessioni aperte' },
    { key: 'sessions', dove: 'search', n: 0, why: en ? 'Past sessions are read only with your yes.' : 'Le sessioni passate si leggono solo col tuo sì.', when: en ? 'It fills as soon as you answer.' : 'Si riempie appena rispondi.' },
    { key: 'suggestions', dove: 'home', n: 2, text: en ? '2 suggestions from the master' : '2 suggerimenti della master' },
    { key: 'night', dove: 'night', n: 1, text: en ? '1 job for tonight' : '1 lavoro per stanotte' },
    { key: 'recap', dove: 'box-esiti', n: 3, text: en ? '3 outcomes today' : '3 esiti di oggi' },
  ],
  first_round: { at: null, cost: en ? "The master's first round uses your plan's quota: usually a small part of the 5 hours. It starts only if you touch it." : 'Il primo giro della master consuma la quota del tuo piano: di solito una piccola parte delle 5 ore. Parte solo se lo tocchi.' },
  // Contratto 1.139: la domanda breve, coi testi del relay.
  ask: en ? { text: 'To finish the setup, scan your sessions.', note: "The data stays on this computer (it reaches the phone encrypted); the master's first round uses a small part of your quota.", yes: 'Scan', later: 'Not now', first_round: true }
    : { text: 'Per completare la configurazione, effettua la scansione delle sessioni.', note: 'I dati restano su questo computer (al telefono arrivano cifrati); il primo giro della master usa una piccola parte della quota.', yes: 'Scansiona', later: 'Non ora', first_round: true } })
/** Contratto 1.102: quello che resta fuori dal codice, dati del mondo della demo. */
/** Contratto 1.103 (app-rendiconti-2-02-11): i conti del mese coi clienti della demo, il dettaglio di uno e la pagella. */
export function contiDemo(now: number, mese: string | null, project: string | null) {
  const d = new Date(now * 1000), cur = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
  const p = new Date(d.getFullYear(), d.getMonth() - 1, 1), prev = `${p.getFullYear()}-${String(p.getMonth() + 1).padStart(2, '0')}`
  const m = mese ?? cur
  const clienti = m === cur
    ? [{ project: 'work/storefront', name: 'storefront', n: 7, draft_at: null }, { project: 'work/ledger-api', name: 'ledger-api', n: 3, draft_at: now - 2 * 86400 }]
    : [{ project: 'work/storefront', name: 'storefront', n: 11, draft_at: now - 20 * 86400 }]
  const c = clienti.find(x => x.project === project)
  return { at: now, mese: m, mesi: [cur, prev], clienti,
    dettaglio: c ? { project: c.project, name: c.name, mese: m, measured: { tasks: c.n, commits: c.n * 6, releases: 2 },
      tasks: [{ task: 'demo-cart', title: en ? 'Cart totals' : 'Totali del carrello', at: now - 3 * 86400, outcome_kind: 'release' }, { task: 'demo-checkout', title: en ? 'Checkout page' : 'Pagina del checkout', at: now - 6 * 86400, outcome_kind: 'release' }],
      commits: [], commits_more: false, releases: [{ tag: 'v2.4.0', at: now - 3 * 86400 }, { tag: 'v2.3.1', at: now - 9 * 86400 }], git: true } : null,
    pagella: { since: now - 30 * 86400, min: 10, advice: [], unknown_model: 0, rows: [
      { model: 'claude-opus-5-5', kind: 'fix', n: 14, enough: true, defects: 2, rate: 0.143, efforts: { high: 14 } },
      { model: 'claude-sonnet-5-5', kind: 'feature', n: 11, enough: true, defects: 3, rate: 0.273, efforts: { medium: 11 } },
      { model: 'claude-sonnet-5-5', kind: 'fix', n: 6, enough: false, defects: null, rate: null, efforts: {} },
    ] } }
}
export const seguitiDemo = (now: number): SeguitiPage => ({ at: now,
  rimasto: [
    { product: 'storefront', key: 'demo', title: en ? 'Site demo' : 'Demo del sito', where: en ? 'the demo on the site' : 'la demo sul sito', stale: true, why: 'paths:3', session: 'storefront', aligned_version: 'v2.3.0', aligned_at: now - 12 * 86400, task: null },
    { product: 'storefront', key: 'store', title: en ? 'Store listing' : 'Scheda dello store', where: en ? 'the store page' : 'la pagina dello store', stale: null, why: 'no_git', session: null, aligned_version: null, aligned_at: null, task: null },
    { product: 'blog', key: 'readme', title: 'README', where: 'README.md', stale: false, why: null, session: 'blog', aligned_version: 'v1.8.0', aligned_at: now - 2 * 86400, task: null },
  ],
  altrove: [
    { id: 'demo-dump', text: en ? 'Public dumps in the web root' : 'Dump pubblici nella cartella del sito', complete: true, at: now - 3600, total: 6, done: 6, positive: ['blog'], errors: [], running: false, task: 'altrove-demo-dump' },
    { id: 'demo-log', text: en ? 'Debug log left on' : 'Log di debug rimasto acceso', complete: false, at: now - 7200, total: 6, done: 4, positive: [], errors: ['admin-panel'], running: true, task: null },
  ],
  promemoria: [
    { id: 'demo-store', text: en ? 'When the store approves, the amber icon' : "Quando lo store approva, l'icona ambra", created_at: now - 86400, expires_at: null, at_time: null },
    { id: 'demo-domain', text: en ? 'Renew the domain' : 'Rinnova il dominio', created_at: now - 86400, expires_at: null, at_time: now + 5 * 86400 },
  ],
  promemoria_scattati: [{ id: 'demo-cert', text: en ? 'Renew the certificate' : 'Rinnova il certificato', outcome: 'fired', at: now - 7200 }],
})
/**
 * L'op `kpi` nella demo (contratto 1.96-1.110, app-demo-sempre-allineata-03-11): i compiti, i controlli della settimana, i turni
 * di oggi, la salute (disco di questo computer, tempi dei comandi, win al lavoro), i suggerimenti e le attese. Prima la demo non
 * rispondeva e i riquadri che ne vivono (il quarto KPI di Sistema, il disco) restavano vuoti.
 */
export const kpiDemo = (now: number): KpiData => {
  const day = (k: number) => new Date((now - k * 86400) * 1000).toISOString().slice(0, 10)
  const week = [6, 5, 4, 3, 2, 1, 0]
  return {
    at: now,
    kpi_tasks: { open: 6, waiting_you: 2, stalled: 1, closed_today: 3, tasks: [
      { task: 'shop-checkout', short: 'Checkout', state: 'running', age_s: 5400, attempts: 1, attempts_max: 3, stalled: false, who: 'storefront' },
      { task: 'blog-post', short: 'Post', state: 'paused', age_s: 7200, attempts: 1, attempts_max: 3, stalled: false, who: 'blog' },
      { task: 'docs-migrate', short: 'Docs', state: 'assigned', age_s: 90000, attempts: 2, attempts_max: 3, stalled: true, who: null },
    ] },
    kpi_checks_week: week.map((k, i) => ({ date: day(k), green: 3 + (i % 3), red: i === 4 ? 1 : 0 })),
    kpi_turns_today: [
      // Contratto 1.156: l'esito del turno e la sua voce nella chat; i risultati di oggi, il più nuovo per primo.
      { session: 'storefront', turns: [{ start: now - 5400, end: now - 4800, outcome: 'ok', tokens: 41000, cache_read: 380000, text: en ? 'The signature check now lives in the handler, with a test for a forged event' : 'Il controllo della firma ora sta nel gestore, con un test per un evento falso', entry: 'a4.0' }, { start: now - 1500, end: now - 420, outcome: 'question', tokens: 22000, cache_read: 210000 }], results: [
        { kind: 'file', label: 'checkout-tests.pdf', path: '/w/storefront/docs/checkout-tests.pdf', at: now - 600, entry: 'a7.0' },
        { kind: 'image', label: 'checkout-before.png', path: '/w/storefront/docs/checkout-before.png', at: now - 620, entry: 'a6.0' },
        { kind: 'release', label: 'v0.4.12', url: 'https://github.com/example/storefront/releases/tag/v0.4.12', at: now - 4800, entry: 'a4.0' },
        { kind: 'link', label: 'staging', url: 'https://staging.example.com/checkout', at: now - 4810, entry: 'a4.0' },
      ] },
      { session: 'blog', turns: [{ start: now - 3000, end: now - 240, outcome: 'question', tokens: 18000, cache_read: 160000 }] },
    ],
    kpi_health: {
      local_disk: { free: 84e9, total: 256e9 }, commands: { p50_s: 0.8, p95_s: 2.4, n: 146 },
      latency: { p50_s: 1.1, p95_s: 3.2, max_s: 9.5, n: 146 }, sessions_here: 5, sessions_max: 12,
      hosts: [{ name: 'win', up: true, cpu: 22, ram_pct: 58, disk_pct: 61, working: true, working_why: ['job'] }],
    },
    kpi_suggestions_7d: { accepted: 6, discussed: 2, later: 3, never: 1, expired: 2 },
    kpi_waits: { now: [{ session: 'storefront', kind: 'needs_you', since: now - 420 }], week: week.map((k, i) => ({ date: day(k), median_min: 4 + i, n: 3 + (i % 2) })) },
  }
}

export const decisionsDemo = (now: number): DecisionsPage => ({ at: now, n: 3, here: 2, tasks: 4, snoozed: 0, groups: [
  { key: 'demo-a', title: en ? 'Cover image for the post' : 'Immagine di copertina del post', cause: null, unblocks: ['demo-cover', 'demo-docs'], weight: 2, where: 'here', since: now - 1200, note: null, refs: ['demo-cover'], items: [{ wid: 'w00000000a1', kind: 'pause', task: 'demo-cover', short: en ? 'Cover image' : 'Immagine di copertina', session: 'blog', reason: en ? 'Send me the cover image' : 'Mandami l\'immagine di copertina', since: now - 1200, where: 'here', asks: 'other' }] },
  { key: 'demo-c', title: en ? 'Try the new checkout on the phone' : 'Prova il nuovo checkout sul telefono', cause: null, unblocks: ['demo-checkout'], weight: 1, where: 'here', since: now - 300, note: null, refs: ['demo-checkout'], items: [{ kind: 'pause', task: 'demo-checkout', short: en ? 'New checkout' : 'Nuovo checkout', session: 'storefront', reason: en ? 'Waits for you to try build 0.4.12 on the phone' : 'Aspetta la tua prova della versione 0.4.12 sul telefono', since: now - 300, where: 'here', asks: 'other' }] },
  { key: 'demo-b', title: en ? 'Log in to the payment sandbox' : 'Login nella sandbox dei pagamenti', cause: null, unblocks: ['demo-cart'], weight: 1, where: 'pc', since: now - 420, note: null, refs: [], items: [{ kind: 'needs_you', task: null, session: 'storefront', reason: en ? 'Log in to the sandbox' : 'Fai il login nella sandbox', since: now - 420, where: 'pc', asks: 'pc' }] },
] })

export type World = {
  state: State; events: Event[]; transcripts: Record<string, TranscriptEntry[]>; mine: [Sent, Status][]; samples: Record<string, Sample[]>
  night: NightReport; agenda: AgendaPage; timeline: TimelinePage
  /** Contratto 1.72: il passaggio intero che l'op `diff` dà per «Mostra tutto», per «sessione/id della voce». */
  fullDiffs: Record<string, StepDiff>
}

/** L'ultimo messaggio di blog: la proposta e le scelte, come le scrive una sessione (app-attesa-dettagli-02-11). */
const blogOutcome = (now: number) => en
  ? { short: 'post ready, only publishing is left', at: now - 240, full: 'I re-read the post and fixed the links: the draft is in content/posts/release-2-8.md and the cover is already in the repo.\nShall I publish it now, or schedule it for tomorrow morning when the newsletter goes out?\nEsito: post ready, only publishing is left\nProssimi: !ok to publish the post · schedule it for tomorrow 9:00 · send me the preview first' }
  : { short: 'post pronto, manca solo la pubblicazione', at: now - 240, full: "Ho riletto il post e sistemato i link: la bozza è in content/posts/release-2-8.md e la copertina è già nel repo.\nLo pubblico adesso o lo programmo per domattina, quando parte la newsletter?\nEsito: post pronto, manca solo la pubblicazione\nProssimi: !ok alla pubblicazione del post · programmalo per domani alle 9 · mandami prima l'anteprima" }

/** Da guardare nella demo (contratto 1.106): una schermata in due versioni con la nota di Franz, una pagina e un rapporto in PDF. */
/**
 * I sottoagenti della demo (app-sottoagenti-23-11, contratto 1.158), come nel mockup A scelto da Franz: admin-panel ne ha lanciati 7,
 * due al lavoro. `at` è l'inizio del più recente; lo stato ne porta 3 (`all` falso), l'op `subagents` tutti.
 */
export function subagentsDemo(at: number, all: boolean): Subagents {
  const en = lang === 'en'
  const a = (id: string, type: string, it: string, enText: string, model: string, bg: boolean, start: number, end: number | null, tin = 0, tout = 0): Subagent =>
    ({ id, type, desc: en ? enText : it, model, bg, depth: 1, started: at - start, ended: end == null ? null : at - end, finished: end != null, tokens: end == null ? null : { in: tin, out: tout } })
  const items = [
    a('a01', 'general-purpose', 'Misura la tabella utenti su 3 browser', 'Measure the users table on 3 browsers', 'claude-sonnet-5-5', true, 240, null),
    a('a02', 'Explore', 'Cerca dove si filtrano gli utenti', 'Find where the users are filtered', 'claude-haiku-5-5', false, 0, null),
    a('a03', 'Explore', 'Leggi i test che falliscono', 'Read the failing tests', 'claude-haiku-5-5', false, 420, 402, 69_142, 589),
    a('a04', 'general-purpose', 'Confronta le query dei filtri', 'Compare the filter queries', 'claude-sonnet-5-5', true, 900, 610, 182_400, 2_310),
    a('a05', 'Explore', 'Elenca le pagine lente del pannello', 'List the slow pages of the panel', 'claude-haiku-5-5', false, 1500, 1440, 54_020, 410),
    a('a06', 'general-purpose', 'Scrivi la migrazione della tabella', 'Draft the table migration', 'claude-sonnet-5-5', true, 2600, 2100, 240_900, 5_800),
    a('a07', 'Explore', 'Mappa i permessi degli utenti', 'Map the user permissions', 'claude-haiku-5-5', false, 3300, 3180, 41_200, 350),
  ]
  return { n: items.length, running: items.filter(x => !x.finished).length, at, items: all ? items : items.slice(0, 3) }
}

export function resultsDemo(now: number): ResultsPage {
  const img = { path: '/home/dev/storefront/checkout-before.png', mime: 'image/png', size: 182000 }
  const item = (x: Partial<ResultItem> & Pick<ResultItem, 'id' | 'session' | 'title' | 'kind' | 'path' | 'at'>): ResultItem => ({ mime: null, size: null, duration_s: null, version: 1, versions: 1, changed: null, seen_at: null, caption: null, files: [], notes: [], replaced: false, ...x })
  return { n_unseen: 3, more: false, groups: [
    { title: en ? 'Checkout page' : 'Pagina del checkout', project: 'work/storefront', session: 'storefront', kind: 'image', at: now - 900, versions: 2, unseen: true, items: [
      item({ id: 'demo-r2', session: 'storefront', title: en ? 'Checkout page' : 'Pagina del checkout', kind: 'image', ...img, at: now - 900, version: 2, versions: 2, changed: en ? 'Pay button above the fold' : 'il tasto Paga sale sopra la piega', caption: en ? 'Checkout page, version 2: Pay button above the fold' : 'Pagina del checkout, versione 2: il tasto Paga sale sopra la piega' }),
      item({ id: 'demo-r1', session: 'storefront', title: en ? 'Checkout page' : 'Pagina del checkout', kind: 'image', ...img, at: now - 7200, version: 1, versions: 2, seen_at: now - 6000, notes: [{ at: now - 5900, text: en ? 'The Pay button is too low' : 'Il tasto Paga è troppo in basso', pos_s: null }] }),
    ] },
    { title: en ? 'Cache preview' : 'Anteprima della cache', project: 'personal/blog', session: 'blog', kind: 'mockup', at: now - 1800, versions: 1, unseen: true, items: [
      item({ id: 'demo-r3', session: 'blog', title: en ? 'Cache preview' : 'Anteprima della cache', kind: 'mockup', path: '/home/dev/blog/edge-caching-preview.html', mime: 'text/html', size: 24000, at: now - 1800, files: [img] }),
    ] },
    { title: en ? 'Payments test report' : 'Rapporto dei test dei pagamenti', project: 'work/payments-api', session: 'payments-api', kind: 'document', at: now - 3000, versions: 1, unseen: true, items: [
      item({ id: 'demo-r4', session: 'payments-api', title: en ? 'Payments test report' : 'Rapporto dei test dei pagamenti', kind: 'document', path: '/home/dev/payments-api/checkout-tests.pdf', mime: 'application/pdf', size: 88000, at: now - 3000 }),
    ] },
  ] }
}

/** app-home-affectui-15-12 (contratto 1.178): i punti della settimana di ogni sessione; pricing-page niente dal rinnovo. */
const DEMO_SHARE: Record<string, number> = { master: 13.6, 'payments-api': 6.2, storefront: 4.1, blog: 2.4, 'admin-panel': 3.7, 'pricing-page': 0 }

/**
 * app-home-affectui-15-12 (contratto 1.178): gli ultimi 30 run di fable-director, dal più vecchio, uno ogni 3 ore: 8 senza misura,
 * 3 oltre il gate dei 2× e uno di quelli oltre i 3×, coi modelli misti.
 */
export function fdRunsDemo(now: number): FdRuns {
  const ratios = [0.8, 1.1, null, 0.6, 1.4, 0.9, null, 2.4, 1.2, 0.7, null, 1.0, 1.6, 0.5, null, 3.4, 0.9, 1.3, null, 0.8, 1.1, 2.1, null, 0.6, 1.5, null, 0.9, 1.2, null, 1.0]
  const mix = [['claude-sonnet-5-5'], ['claude-opus-5-5', 'claude-haiku-5-5'], ['claude-fable-5-2'], ['claude-haiku-5-5'], ['claude-opus-5-5']]
  const types = ['code-review', 'batch', 'refactor', 'research', 'fix']
  return { at: now, available: true, gate: { warn: 2, block: 3 }, runs: ratios.map((ratio, i) => {
    const budget = 2000 + (i % 4) * 1500, used = ratio == null ? null : Math.round(budget * ratio)
    return { id: 100 + i, at: now - (30 - i) * 3 * 3600, session: ['m', 'p', 'a', 'b'][i % 4], task: `t${100 + i}`, type: types[i % 5], outcome: ratio != null && ratio > 2 ? 'flagged' : 'ok',
      budget_out: budget, used_out: used, budget_in: budget * 5, used_in: used == null ? null : used * 4, ratio, tokens_eq: used == null ? null : used * 30,
      models: ratio == null ? [] : mix[i % 5] }
  }) }
}

// La demo specchio dell'app (Franz 16/12 via master): i modelli di oggi al posto di quelli della fixture del contratto (Opus 5, Sonnet 5,
// Haiku 4.5, Fable 5.1), così il Model Picker mostra colori e barre (modelBars.ts) come col relay vero. La fixture resta com'è.
const NOW_MODEL: Record<string, { id: string; label: string }> = {
  'claude-opus-5[1m]': { id: 'claude-opus-5-6[1m]', label: 'Opus 5.6' }, 'claude-opus-5': { id: 'claude-opus-5-6', label: 'Opus 5.6' },
  'claude-sonnet-5': { id: 'claude-sonnet-5-6', label: 'Sonnet 5.6' }, 'claude-haiku-4-5': { id: 'claude-haiku-5-5', label: 'Haiku 5.5' },
  'claude-fable-5-1': { id: 'claude-fable-5-2', label: 'Fable 5.2' },
}
const nowModel = <M extends { id: string; label?: string | null }>(m: M | null | undefined): M | null | undefined => (m && NOW_MODEL[m.id] ? { ...m, ...NOW_MODEL[m.id] } : m)
const nowSession = (s: Session): Session => ({ ...s, model: nowModel(s.model) ?? s.model, advice: s.advice ? { ...s.advice, model: NOW_MODEL[s.advice.model]?.id ?? s.advice.model } : s.advice })

/** Il mondo della demo all'istante `now` (epoch s). */
export function world(now: number): World {
  const base = decodeState(dress(stateRaw))
  const d = now - base.ts
  const sh = <T extends number | null | undefined>(x: T): T => (x == null ? x : ((x + d) as T))
  const stopLogin = { reason: en ? 'Log in to the payment sandbox and send me the code' : 'Fai il login nella sandbox dei pagamenti e mandami il codice', at: now - 420 }
  const stopOk = { text: en ? 'ok to publish the post' : 'ok alla pubblicazione del post', at: now - 240 }
  const blogSteps = en ? [{ text: 'ok to publish the post', blocking: true }, { text: 'schedule it for tomorrow 9:00', blocking: false }, { text: 'send me the preview first', blocking: false }]
    : [{ text: 'ok alla pubblicazione del post', blocking: true }, { text: 'programmalo per domani alle 9', blocking: false }, { text: "mandami prima l'anteprima", blocking: false }]
  const sessions: Session[] = [
    { id: 'm', name: 'master', account: 'personal', account_kind: 'personal', project: 'personal/control-room', state: 'idle', since: now - 3600, context: 34, attached: true,
      model: { id: 'claude-opus-5[1m]', label: 'Opus 5' }, effort: 'high', suggestion: 'commit the README changes and open a PR', handoff: '/supervisor:handoff --here' },
    ...base.sessions.map((s): Session => {
      const x: Session = { ...s, since: s.since + d, turn_started: sh(s.turn_started), question: s.question ? { ...s.question, asked_at: s.question.asked_at + d, kind: 'permission', what: en ? 'Publish the 2.8.0 deploy: ./deploy.sh --env production' : 'Pubblica il deploy 2.8.0: ./deploy.sh --env production', text: 'Do you want to proceed?' } : s.question,
        outcome: s.outcome ? { ...s.outcome, at: s.outcome.at + d } : s.outcome, goal: s.goal ? { ...s.goal, since: s.goal.since + d } : s.goal,
        advice: s.advice ? { ...s.advice, at: s.advice.at + d } : s.advice,
        // Contratto 1.72: i conteggi della pillola sono di due minuti fa (nella fixture `at` non segue `ts`).
        changes: s.changes ? { ...s.changes, at: now - 120 } : s.changes,
        // Contratto 1.153 (app-favicon-siti-18-11): storefront e blog sono siti, con le favicon inventate della demo del telefono.
        favicon: s.favicon ?? demoFavicons.hashes[s.name] ?? null }
      // Contratto 1.68 nella demo (FakeTransport.stopped): storefront ferma per te con un login, blog con un ok alla fine del
      // turno. Blog è seguita e al 64 % di contesto: si vedono «ha finito» e la proposta «handoff, poi /clear».
      // Contratto 1.113 per sessione (app-demo-sempre-allineata-03-11): i conti di Tocca a te, che sommati fanno quelli di `tocca`.
      if (x.name === 'storefront') return { ...x, needs_you: stopLogin, tocca: { prove: 2, decidi: 2, guarda: 1, segui: 1 } }
      // app-attesa-dettagli-02-11: la ferma ha la sua proposta e tre scelte, così la scheda aperta mostra cosa si sceglie.
      if (x.name === 'blog') return { ...x, tocca: { prove: 0, decidi: 1, guarda: 0, segui: 0 }, turn_blocking: stopOk, followed: true, context: 64, outcome: blogOutcome(now), next_steps: blogSteps, heads_up: { text: en ? 'This conversation is getting long: a handoff would help' : 'Questa conversazione si sta allungando: conviene un handoff', seen_at: now - 780 } }
      return x
    }),
    // Al lavoro adesso: nella fixture l'unica in turno è ferma su un login, e il tabellone direbbe 0.
    { id: 'a', name: 'admin-panel', account: 'personal', account_kind: 'personal', project: 'personal/admin-panel', state: 'busy', since: now - 1500, turn_started: now - 1500, context: 41, bg: true,
      tool: 'Bash npm test', tool_note: en ? 'Run the tests of the filters on the three browsers' : 'Lancio i test dei filtri sui tre browser', model: { id: 'claude-sonnet-5', label: 'Sonnet 5' }, handoffs_n: 3, goal: { text: en ? 'New users table with filters' : 'Nuova tabella utenti con i filtri', since: now - 1500 }, subagents: subagentsDemo(now - 60, false) },
  ]
  // Lavori: due aspettano te e tre lavorano. L'ok della fixture è della release di storefront e sta nella sua scheda; la pausa di blog
  // chiede un'altra cosa rispetto al suo «ok alla pubblicazione», così nessuna scheda chiede la stessa cosa due volte.
  const task = (id: string, title: string, session: string, on: string, extra: Partial<Commitment> = {}): Commitment => ({
    task: id, title, short: title, session, state: on === 'person' ? 'awaiting_ok' : 'running', approved: on !== 'person', age_s: 3 * 3600, idle_s: 300, stalled: false, waits: { who: on === 'person' ? 'you' : session, on }, ...extra,
  })
  const commitments: Commitment[] = [
    ...base.approvals.map(a => task(a.task, a.title, 'storefront', 'person')),
    task('demo-cart-layout', en ? 'Cart on the phone' : 'Carrello sul telefono', 'storefront', 'person'),
    task('demo-cover', en ? 'Cover image' : 'Immagine di copertina', 'blog', 'person', { paused: { reason: en ? 'Send me the cover image' : 'Mandami l\'immagine di copertina', at: now - 1200 } }),
    task('demo-docs', en ? 'API pages' : 'Pagine API', 'payments-api', 'session'),
    task('demo-users', en ? 'Users table' : 'Tabella utenti', 'admin-panel', 'session'),
    task('demo-cart', en ? 'Cart totals' : 'Totali del carrello', 'storefront', 'session'),
    // app-standby-per-te-26-11 (contratto 1.163): un compito messo da parte da due giorni, in «In stand by» in fondo a «Per te».
    task('demo-video', en ? 'Promo video' : 'Video promo', 'blog', 'session', { paused: { reason: 'Stand by', at: now - 2 * 86400, by: 'phone', waits: 'standby' } }),
  ]
  const state: State = {
    ...base, ts: now, published_at: now, works_all_rev: 'demo0000', sessions: sessions.map(nowSession).map(s => (s.name in DEMO_SHARE ? { ...s, w7_share: DEMO_SHARE[s.name] } : s)).map(s => (demoHasWorks(s.name) ? { ...s, works_rev: 'demo0000' } : s)),
    choices: base.choices ? { ...base.choices, models: base.choices.models.map(m => nowModel(m) ?? m) } : base.choices,
    // Contratto 1.75: win acceso e le tre pubblicazioni di state-2-idle, spostate su adesso come il resto.
    ...(() => { const idle = decodeState(dress(idleRaw)), di = now - idle.ts
      return { hosts_status: idle.hosts_status.map(h => ({ ...h, at: now - 40 })), published_today: idle.published_today.map(x => ({ ...x, at: x.at + di })) } })(),
    // La settimana personale coi suoi punti, sul ritmo pari a un terzo della settimana: «36% ora» e «ritmo pari» si cercavano lo
    // stesso posto, e il 100% cade prima del rinnovo (web-plancia-j2-ripasso-06-11).
    quota: Object.fromEntries(Object.entries(base.quota).map(([k, q]) => [k, { ...q, reset_h5: q.h5 != null && q.reset_h5 != null ? now + WINDOW_LEFT_S : sh(q.reset_h5), reset_w7: sh(q.reset_w7),
      // app-home-affectui-15-12 (contratto 1.178): da dove viene la settimana, in punti che sommano w7 (36 e 75).
      ...(k === 'personal' ? { w7_origins: { requests: 10.8, automations: 9.4, sessions: 15.8 } } : k === 'work' ? { w7_origins: { requests: 30.5, automations: 12, sessions: 32.5 } } : {}),
      ...(k === 'personal' && q.reset_w7 != null ? { w7_points: { start: sh(q.reset_w7)! - 7 * 86400, steps: [[2, 1], [10, 6], [20, 12], [30, 18], [40, 25], [50, 31], [56, 35]] as [number, number][] } } : {}) }])),
    projects: base.projects.map(p => ({ ...p, last_used: sh(p.last_used) })),
    approvals: [...base.approvals.map(a => ({ ...a, requested_at: a.requested_at + d, untested: en ? 'a real phone' : 'un telefono vero', undo: 'in-parte', undo_how: en ? 'pull the build' : 'si ritira la build' })), cartApproval(now)],
    devices: base.devices?.map(x => ({ ...x, seen: sh(x.seen) })) ?? null,
    night: { ...base.night, items: base.night.items?.map(i => ({ ...i, added: i.added + d, started: sh(i.started) })) ?? null },
    // Il recap di oggi, con un progetto senza sessione: così «Da riprendere» propone il suo prossimo passo.
    recap: { date: isoDay(now), items: [...base.recap.items, { project: 'docs-site', done: en ? 'API pages drafted' : 'Bozze delle pagine API', next: en ? 'Review the API pages' : 'Rivedi le pagine API' }] },
    attention: [...(base.attention ?? []).map(a => ({ ...a, since: a.since + d })),
      { kind: 'needs_you', session: 'storefront', ref: 'storefront', title: stopLogin.reason, since: stopLogin.at },
      { kind: 'turn_blocking', session: 'blog', ref: 'blog', title: stopOk.text, since: stopOk.at },
    ].sort((a, b) => a.since - b.since),
    // Contratto 1.84: suggerimenti, anteprima e chiusura salvando lo stato.
    ops: [...new Set([...(base.ops ?? []), 'suggestion', 'close_preview', 'close', 'home_order', 'prima_raccolta', 'prima_raccolta_azione', 'seguiti', 'seguiti_azione', 'conti', 'conti_azione', 'results', 'result_seen', 'result_note', 'works', 'works_all', 'film_words', 'thumb', 'plugins', 'plugin_check', 'plugin_update', 'plugin_update_all', 'subagents', 'fd_runs', 'handoffs', 'silence', 'standby', 'root_approva', 'root_rifiuta', 'root_reg_info', 'root_registra', 'root_reg_stato', 'fav_add', 'fav_remove', 'share_create', 'shares', 'share_set', 'share_revoke'])],
    // app-root-approva-07-12: una richiesta di root in attesa, come FakeTransport.kt (demo specchio).
    root: [demoRoot(now)],
    // app-root-dispositivo-28-12: approva il telefono della demo; la web è l'altro dispositivo e mostra l'avviso.
    root_device: { id: 'phoneUid00000000000000000000', name: 'Pixel 9', kind: 'phone', since: now - 86400 * 20 },
    // app-preferiti-12-12: tre preferiti e un gruppo di pratiche coi nomi della bozza (gruppo-b-foglio.png), dalla più recente.
    favorites: [
      { path: '/home/demo/workspaces/work/storefront', name: 'storefront', group: false, open: true, session: 'storefront' },
      { path: '/home/demo/workspaces/personal/pratiche', name: 'pratiche', group: true, open: false, session: null,
        children: ['accordo-lotto-7', 'piano-luci', 'vivaio', 'parere-tetto', 'manutenzione-verde', 'sopralluogo-ponte-nord-2', 'verifica-impianti']
          .map(n => ({ path: `/home/demo/workspaces/personal/pratiche/${n}`, name: n, open: false, session: null })) },
      { path: '/home/demo/workspaces/personal/docs-site', name: 'docs-site', group: false, open: false, session: null },
    ],
    commitments,
    // Contratto 1.99: le righe di Da provare e Da decidere, coi conti degli elenchi `proveDemo` e `decisionsDemo`.
    prove: { n: 2, builds: 1, red: 0, ko: 0 }, decisions: { n: 3, here: 2, tasks: 4, snoozed: 0 },
    // Contratto 1.113 (app-pulizia-tocca-03-11): lo stesso conto delle righe qui sopra e tre voci uscite da sole stamattina.
    // Il consumo di oggi per sessione (Utilizzo, «chi ha speso di più»; app-demo-sempre-allineata-03-11): le quote per account sommano a 1.
    usage_today: [
      { session: 'storefront', account: 'personal', tokens: 1840000, share: 0.52 }, { session: 'master', account: 'personal', tokens: 1130000, share: 0.32 },
      { session: 'blog', account: 'personal', tokens: 560000, share: 0.16 },
    ],
    // Contratto 1.83: una domanda di un server MCP in cima a Tocca a te (app-demo-sempre-allineata-03-11); nella demo non scade.
    elicitations: [{
      id: 'e-demo-1', session: 'storefront', server: 'issue-tracker', mode: 'form', asked_at: now - 40, expires_at: now + 3600,
      message: en ? 'Which project should the checkout issue go to?' : 'In quale progetto apro la issue del checkout?',
      fields: [
        { key: 'project', title: en ? 'Project' : 'Progetto', required: true, kind: 'choice', options: [{ value: 'SHOP', label: en ? 'Shop' : 'Negozio' }, { value: 'OPS', label: en ? 'Operations' : 'Operazioni' }] },
        { key: 'urgent', title: en ? 'Urgent' : 'Urgente', required: false, kind: 'boolean', default: false },
      ],
    }],
    // La lista unica (contratto 1.151): con lei la demo mostra le viste di app-riall-2-viste-16-11, Dalla master per sessione.
    attese: { rev: 'demo-1', n: waitsDemo(now).length },
    tocca: { n: 5, prove: 2, decidi: 3, today: { n: 3, items: [
      { task: 'shop-banner', short: en ? 'Banner on the home' : 'Banner in home', kind: 'prova', rule: 1, at: now - 5400 },
      { task: 'blog-feed', short: en ? 'RSS feed' : 'Feed RSS', kind: 'pause', rule: 2, at: now - 9000 },
      { task: 'storefront-login', short: en ? 'Login to the shop' : 'Accesso al negozio', kind: 'needs_you', rule: 3, at: now - 12600 },
    ] } },
    prima_raccolta: { status: 'ask', done: 9, total: 10, ask: true, first_round_at: null },
    seguiti: { rimasto: 1, altrove: 0, promemoria: 2 },
    // Contratto 1.106 (app-da-guardare-02-11): tre consegne da guardare, l'ultima versione di ogni lavoro.
    results: (() => { const g = resultsDemo(now).groups.filter(x => x.unseen); return { n_unseen: g.length, items: g.map(x => { const { caption: _c, files: _f, notes: _n, replaced: _r, ...i } = x.items[0]; return i }) } })(),
    // Utilizzo agganciato: dalla prima schermata si vede il dato in più dello slot.
    // La home per categorie (app-home-categorie-02-11), con Utilizzo agganciato allo slot e Sessioni nello spazio in cima
    // (app-home-in-cima-02-11), così la prima schermata mostra anche quello.
    // Il tabellone a quattro voci (app-tabellone-quattro-02-11): Utilizzo ci sta sopra; le sessioni stanno a sé
    // (app-home-sessioni-a-se-08-11), prima voce del tabellone senza salvarsi qui (app-posizioni-sistema-27-11).
    home_order: JSON.parse(encodeCats(toTop(DEFAULT_CATS, [], 'usage').cats, null, ['usage'])!) as string[],
    // Contratto 1.90: la macchina tranquilla, così «Sistema» parte chiuso come di solito.
    system: { at: now - 30, cores: 8, load1: 3.4, load_per_core: 0.42, mem_total_mb: 16000, mem_available_mb: 10100, level: 'green', load_level: 'green', mem_level: 'green',
      consumers: [{ group: 'node', count: 6, cpu: 1.4, rss_mb: 1800 }, { group: 'chrome', count: 9, cpu: 0.6, rss_mb: 1200 }], advice: [] } satisfies SystemStatus,
    // Contratto 1.95: lo stesso elenco di `pluginsDemo`, due da aggiornare.
    plugins: { checked_at: now - 2400, accounts: [{ account: 'personal', updates: ['docs-helper@demo', 'release-notes@demo'] }] },
    // Contratto 1.84 (scheda A): tre suggerimenti della master del giro delle 8 o delle 19, uno per tipo.
    suggestions: [
      // Contratto 1.172: la nota «Heads up» di blog (la stessa di `heads_up` della sessione) col suo rimedio; nella fascia in cima alla home
      // (app-avvisi-posizione-02-12, proposta B) è la prima, aperta coi tasti.
      { id: 'sg-hu', kind: 'heads_up', key: 'heads_up:blog:demo', text: en ? 'This conversation is getting long: a handoff would help before the next task.' : 'Questa conversazione si sta allungando: conviene un handoff prima del prossimo compito.', at: now - 780, rank: 2, source: 'script', session: 'blog', remedy: en ? 'Ask blog to write a handoff now and start the next task from it.' : 'Chiedi a blog di scrivere adesso un handoff e di ripartire da lì col prossimo compito.' },
      { id: 'sg-1', kind: 'recurring', key: 'recurring:ci-storefront', text: en ? 'storefront: you often ask how the CI went, add it to Recurring?' : 'storefront: chiedi spesso com\'è andata la CI, la aggiungo ai Ricorrenti?', prompt: 'Add «how did the storefront CI go» to Recurring', at: now - 900 },
      { id: 'sg-2', kind: 'cleanup', key: 'cleanup:paused:docs', text: en ? 'admin-panel: two tasks paused for 2 days, archive them?' : 'admin-panel: due compiti in pausa da 2 giorni, li archivio?', prompt: 'Archive the two tasks paused for 2 days', at: now - 900 },
      { id: 'sg-3', kind: 'deadline', key: 'deadline:cron:blog', text: en ? 'blog: the nightly cron never ran, turn it on tonight?' : 'blog: il cron notturno non è mai partito, lo attivo stasera?', prompt: 'Turn on the blog nightly cron', at: now - 900 },
      // Una scelta: il tocco seleziona l'opzione, Accetta la manda (app-suggerimento-scelta-24-12).
      { id: 'sg-4', kind: 'choice', key: 'choice:week', text: en ? 'payments-api: week at 62 %, when do I run the heavy jobs?' : 'payments-api: settimana al 62 %, quando lancio i lavori pesanti?', prompt: 'Heavy jobs: {choice}', options: en ? ['Tonight', 'As now'] : ['Stanotte', 'Come adesso'], at: now - 960 },
    ],
  }
  state.projects = [...state.projects, { path: '/home/demo/workspaces/personal/docs-site', name: 'docs-site', account: 'personal', last_used: now - 26 * 3600 }]

  // Gli eventi della fixture con lo stesso spostamento dello stato: nessuno nel futuro, nessuna risposta alla domanda ancora
  // aperta, nessun limite di quota (l'account personale è all'11 %) e nessun turno fallito di una sessione al lavoro.
  const open = new Set(sessions.filter(s => s.question).map(s => s.name))
  const fixture = (JSON.parse(dress(eventsRaw)) as Event[]).map(e => ({ ...e, ts: e.ts + d, reset_at: e.reset_at != null ? e.reset_at + d : e.reset_at }))
    .filter(e => e.ts <= now && e.kind !== 'quota_limit' && e.kind !== 'turn_failed' && !(e.kind === 'answered' && open.has(e.session ?? '')))
    .map(e => (e.kind === 'question' ? { ...e, ts: sessions.find(s => s.name === e.session)?.question?.asked_at ?? e.ts } : e))
  // Un giro di eventi lungo la giornata per le colonne di «Oggi» (FakeTransport.demoEvents).
  const names = base.sessions.map(s => s.name)
  const kinds = ['outcome', 'launched', 'outcome', 'launched'] as const
  const spread: Event[] = Array.from({ length: 14 }, (_, i) => {
    const k = i + 1, name = names[k % names.length]
    return { key: `demo-${k}`, kind: kinds[k % kinds.length], session: name, ts: now - k * 47 * 60 - 3600, title: name }
  })
  const events = [...fixture, ...spread].sort((a, b) => b.ts - a.ts)

  const t0 = now - 600
  const said = (id: string, text: string, at: number, origin = 'pc'): TranscriptEntry => ({ id, role: 'user', text, at, origin })
  const claude = (id: string, text: string, at: number, extra: Partial<TranscriptEntry> = {}): TranscriptEntry => ({ id, role: 'assistant', text, at, ...extra })
  const tool = (id: string, name: string, text: string, at: number, extra: Partial<TranscriptEntry> = {}): TranscriptEntry => ({ id, role: 'tool', tool: name, text, at, ...extra })
  const numbers = en ? 'Give me the numbers of the post' : 'Dammi i numeri del post'
  const table = en
    ? 'The files touched:\n\n| file | lines |\n|---|---|\n| edge-caching.md | 336 |\n| bench.csv | 47 |\n\nThe numbers\n\n| what | now | at noon |\n|---|---|---|\n| post on edge caching | 223 views, 4 reposts | 121 views, 1 repost |\n| new followers | 1 | — |\n\nEsito: numbers of the post on edge caching collected\nProssimi: publish the post · share it on X'
    : 'I file toccati:\n\n| file | righe |\n|---|---|\n| edge-caching.md | 336 |\n| bench.csv | 47 |\n\nI numeri\n\n| cosa | ora | a mezzogiorno |\n|---|---|---|\n| post sull\'edge caching | 223 visualizzazioni, 4 repost | 121 visualizzazioni, 1 repost |\n| nuovi follower | 1 | — |\n\nEsito: numeri del post sull\'edge caching raccolti\nProssimi: pubblica il post · condividilo su X'
  // Contratto 1.72: i diff veri della fixture del contratto (changes-sample.json) nei passaggi di storefront, e su blog un CSV
  // lungo, tagliato a 200 righe come fa il PC, per «Mostra tutto».
  const sample = decodeChanges(changesRaw)
  const stepOf = (f: ChangedFile, kind: string): StepDiff => ({ path: `${sample.repo}/${f.path}`, kind, added: f.added, removed: f.removed, hunks: f.hunks, cut: false })
  const benchPages = ['home', 'product', 'category', 'cart']
  const bench = ['page,run,before_ms,after_ms', ...Array.from({ length: 260 }, (_, i) => `${benchPages[i % 4]},${Math.floor(i / 4) + 1},${380 + ((i * 37) % 160)},${34 + ((i * 11) % 12)}`)]
  const benchHunk = (n: number) => ({ old_start: 0, old_lines: 0, new_start: 1, new_lines: bench.length, lines: bench.slice(0, n).map(l => `+${l}`) })
  const benchStep: StepDiff = { path: '/w/blog/bench/results.csv', kind: 'create', added: bench.length, removed: 0, hunks: [benchHunk(200)], cut: true }
  const fullDiffs: Record<string, StepDiff> = { 'blog/w1': { ...benchStep, hunks: [benchHunk(bench.length)], cut: false } }
  // La mattina della master prima del giro di adesso: una chat lunga, che scorre nel foglio della master (app-fluidita-06-11;
  // app-posizioni-sistema-27-11 gruppo 5: il morph della master fra i posti di prima non c'è più).
  const morning: [string, string, string, string][] = [
    ['Apri la giornata: cosa è rimasto di ieri?', 'Ieri sono rimasti tre lavori: il deploy di payments-api, le prove del checkout e la copertina del blog.', 'Open the day: what is left from yesterday?', 'Three jobs are left from yesterday: the payments-api deploy, the checkout tests and the blog cover.'],
    ['Comincia dalle prove del checkout', 'Le prove del checkout girano su storefront: 42 su 44 verdi, due rosse sui totali con i buoni regalo.', 'Start with the checkout tests', 'The checkout tests run on storefront: 42 of 44 green, two red on totals with gift cards.'],
    ['Perché i buoni regalo sbagliano i totali?', 'Il buono si sottrae prima delle tasse invece che dopo: la regola sta in due posti diversi del carrello.', 'Why do gift cards break the totals?', 'The card is subtracted before tax instead of after: the rule lives in two places of the cart.'],
    ['Correggilo in un posto solo', 'Fatto: la regola vive in totals.ts, con un test per il buono più grande del totale.', 'Fix it in one place', 'Done: the rule lives in totals.ts, with a test for a card larger than the total.'],
    ['E la copertina del blog?', 'La copertina è pronta in due varianti, chiara e scura; aspetta la tua scelta.', 'And the blog cover?', 'The cover is ready in two variants, light and dark; it waits for your pick.'],
    ['Prendi la scura', 'Presa la scura: la mando alla sessione del blog insieme al testo del post.', 'Take the dark one', 'Dark one taken: I send it to the blog session with the post text.'],
  ]
  const transcripts: Record<string, TranscriptEntry[]> = {
    master: [
      // La notte prima: venti giri, così un risultato vecchio della ricerca apre una pagina con altre voci dopo (contratto 1.127).
      ...Array.from({ length: 20 }, (_, k) => [said(`n${k}u`, en ? `Night round ${k + 1}: anything to report?` : `Giro della notte ${k + 1}: novità?`, now - 30000 + k * 1200, 'pc'),
        claude(`n${k}a`, k === 3 ? (en ? 'Round 4: the lighthouse backup finished, 212 files copied.' : 'Giro 4: il backup del faro è finito, 212 file copiati.') : (en ? `Round ${k + 1}: nothing new, the sessions are still.` : `Giro ${k + 1}: niente di nuovo, le sessioni sono ferme.`), now - 30000 + k * 1200 + 30)]).flat(),
      ...morning.flatMap(([q, a, qe, ae], i) => [said(`m${i}u`, en ? qe : q, now - 5400 + i * 600), claude(`m${i}a`, en ? ae : a, now - 5400 + i * 600 + 40)]),
      claude('a0', en
        ? 'demo-cover is ready for you, the other jobs are running.\n\n**For you**\n1. Send the cover image to the blog session.\n2. Log in to the payment sandbox.\n\n**Not tested:** the checkout on a real phone.\n\nEsito: two things wait for you.'
        : 'demo-cover è pronto per te, gli altri lavori vanno avanti.\n\n**Da te**\n1. Manda l\'immagine di copertina alla sessione del blog.\n2. Fai il login nella sandbox dei pagamenti.\n\n**Non provato:** il checkout su un telefono vero.\n\nLe prove #1 e #2 aspettano te in Verifica.\n\nEsito: due cose aspettano te.', now - 900, { outcome_type: 'waiting' }),
      said('u1', en ? 'Launch payments-api on phase 2.2' : 'Lancia payments-api sulla fase 2.2', now - 660, 'phone'),
      claude('a1', en
        ? 'payments-api launched on phase 2.2. Local commits only: push and release with your ok.\n• **Link:** https://claude.ai/code/session_01ledger\n\nEsito: Phase 2.2 started on payments-api\nProssimi: review the refund flow · try the checkout live'
        : 'Lanciata payments-api sulla fase 2.2. Solo commit locali: push e release con il tuo ok.\n• **Link:** https://claude.ai/code/session_01ledger\n\nEsito: Fase 2.2 avviata su payments-api\nProssimi: rivedi il flusso dei rimborsi · prova il checkout dal vivo', now - 600, { outcome_type: 'running' }),
    ],
    'payments-api': [
      // Un testo da mandare a un cliente, citato con «>» (app-chat-testo-da-inviare-13-11): in un box suo, con «Copia».
      said('q0', en ? 'Rewrite the message for the client: everything next week' : 'Riscrivi il messaggio per il cliente: sarà tutto settimana prossima', t0 - 1700, 'phone'),
      claude('q1', en ? "Here is the rewritten message: it only says «next week», with no date or time.\n\n> Good morning, next week we will publish the new site, on PrestaShop 9. The API address stays the same (`https://www.storefront.example/api`), like the key: nothing to change on your side.\n> Two things to know:\n> 1. during the publication the site will be down for a short time: if a call fails, just repeat it;\n> 2. the connector will be reinstalled. We expect to reuse the current authorisation.\n> After the publication we will ask you to check that the orders arrive.\n\nEsito: message for the client ready" : "Ecco il messaggio riscritto: dice solo «la prossima settimana», senza data né ora.\n\n> Buongiorno, la prossima settimana pubblicheremo il nuovo sito, su PrestaShop 9. L'indirizzo dell'API resta lo stesso (`https://www.storefront.example/api`), come la chiave: da parte vostra non serve cambiare nulla.\n> Due cose da sapere:\n> 1. durante la pubblicazione il sito resterà fermo per poco tempo: se una chiamata va in errore, basta ripeterla;\n> 2. il connettore verrà reinstallato. Contiamo di riusare l'autorizzazione attuale.\n> Dopo la pubblicazione vi chiederemo di controllare che gli ordini arrivino.\n\nEsito: messaggio per il cliente pronto", t0 - 1685, { turn: { started: t0 - 1700, ended: t0 - 1685, out: 1158 }, outcome_type: 'done' }),
      // Il turno dei mockup della chat (app-chat-scheda-unica-13-11): lavoro con le frasi al loro posto, risposta coi titoli, piede.
      said('r0', en ? 'The partial refund loses a cent: fix it and try it on staging' : 'Il rimborso parziale perde un centesimo: sistemalo e prova su staging', t0 - 1500, 'phone'),
      claude('r1', en ? 'I look at how the partial refund amount is computed.' : "Guardo come si calcola l'importo del rimborso parziale.", t0 - 1495),
      tool('r2', 'Read', 'src/refunds/partial.ts', t0 - 1490),
      claude('r3', en ? 'The amount is split in euros with decimals: rounding each instalment loses a cent. I switch to whole cents and give the rest to the last instalment.' : "L'importo si divide in euro con i decimali: 12,34 € in tre rate fa 4,1133 € a rata, e l'arrotondamento di ogni rata perde un centesimo. Passo ai centesimi interi e do il resto all'ultima rata.", t0 - 1480),
      tool('r4', 'Edit', '/home/dev/payments-api/src/refunds/partial.ts', t0 - 1470, { diff: stepOf(sample.files[0], 'edit') }),
      tool('r5', 'Bash', 'npm run test:staging', t0 - 1450, { note: en ? 'Run the tests on staging' : 'Prova su staging' }),
      claude('r6', en
        ? 'The partial refund now passes on staging: I fixed the rounding of cents and added the missing tests. The 2.8.1 deploy starts only with your ok.\n\n## What changed\n- `src/refunds/partial.ts`: the amount is computed in whole cents, so a refund in three instalments no longer loses 0.01 €.\n- `src/webhooks/stripe.ts`: the `charge.refunded` event updates the order once, even when Stripe sends it twice.\n- 18 new tests in `tests/refunds.test.ts`, all green.\n\n## How I tried it\n1. `npm run test` locally: 232 green tests.\n2. `npm run test:staging`: refunds, webhooks and checkout pass.\n3. A real refund of 12.34 € on the test card: it arrives in 4 seconds.\n\nFor the deploy, when you say:\n```\nnpm run deploy -- --env production --tag 2.8.1\n```\n\n## What is left\n**Not tested:** the refund on an American card, it needs the US sandbox.\n\nEsito: partial refund fixed, 232 green tests, 2.8.1 is ready.\nTipo: ready\nProssimi: ok to deploy 2.8.1 · try the refund live · open the PR'
        : "Il rimborso parziale ora passa su staging: ho corretto l'arrotondamento dei centesimi e aggiunto i test che mancavano. Il deploy della 2.8.1 parte solo con il tuo ok.\n\n## Cosa è cambiato\n- `src/refunds/partial.ts`: l'importo si calcola in centesimi interi, così un rimborso in tre rate non perde più 0,01 €.\n- `src/webhooks/stripe.ts`: l'evento `charge.refunded` aggiorna l'ordine una volta sola, anche quando Stripe lo manda due volte.\n- 18 test nuovi in `tests/refunds.test.ts`, tutti verdi.\n\n## Come l'ho provato\n1. `npm run test` in locale: 232 test verdi.\n2. `npm run test:staging`: rimborsi, webhook e checkout passano.\n3. Un rimborso vero di 12,34 € sulla carta di prova: arriva in 4 secondi e l'ordine passa a «rimborsato».\n\nPer il deploy, quando dici:\n```\nnpm run deploy -- --env production --tag 2.8.1\n```\n\n## Cosa resta\n**Non provato:** il rimborso su una carta americana, serve la sandbox US.\n\nEsito: rimborso parziale corretto, 232 test verdi, la 2.8.1 è pronta.\nTipo: pronto\nProssimi: ok al deploy della 2.8.1 · prova il rimborso dal vivo · apri la PR", t0 - 1418, { turn: { started: t0 - 1500, ended: t0 - 1418, out: 640 }, outcome_type: 'done' }),
      said('u1', 'Prepare the 2.8.0 deploy of the refund endpoint and wait for my ok', t0 - 300),
      tool('a1', 'Bash', 'npm run build && npm run test:staging', t0 - 250, { note: 'Build and test on staging' }),
      tool('a2', 'Read', 'docs/releases/2.8.0.md', t0 - 200),
      claude('a3', 'The build is ready and **staging is green**: refunds, webhooks and checkout pass. I deploy 2.8.0 only with your ok.', t0 - 120, { turn: { started: t0 - 300, ended: t0 - 118, out: 412 } }),
    ],
    storefront: [
      said('u1.0', 'Refactor the Stripe webhook, then run the checkout tests', t0),
      claude('a1.0', "I'll read the webhook handler first.", t0 + 5),
      tool('a1.1', 'Read', 'src/webhooks/stripe.ts', t0 + 5),
      tool('a3.0', 'Bash', 'grep -rn constructEvent src/', t0 + 20, { note: 'Find where the events are verified', error: true }),
      claude('a4.0', 'The signature check lived in two places: I moved it into the handler and wrote a test for a forged event.', t0 + 40, { turn: { started: t0, ended: t0 + 45, in: 4020, out: 130 } }),
      tool('a6.0', 'Write', 'docs/checkout-before.png', t0 + 152, { files: [{ path: '/w/storefront/docs/checkout-before.png', mime: 'image/png', size: 35_449 }] }),
      tool('a7.0', 'SendUserFile', 'Checkout test report', t0 + 155, { files: [{ path: '/w/storefront/docs/checkout-tests.pdf', mime: 'application/pdf', size: 1_872 }] }),
      said('p1.0', 'Also run the gift card flow on staging', t0 + 158, 'phone'),
      tool('a8.0', 'Edit', '/home/dev/storefront/src/checkout/totals.ts', t0 + 160, { diff: stepOf(sample.files[0], 'edit') }),
      tool('a8.1', 'Write', '/home/dev/storefront/tests/checkout/totals.test.ts', t0 + 170, { diff: stepOf(sample.files[1], 'create') }),
      // Un WebP animato da solo (app-anteprime-webp-27-11): gira finché è a schermo e il tocco lo apre nel visore.
      tool('a8.2', 'SendUserFile', en ? 'The home entrance, animated' : "L'entrata della home, animata", t0 + 172, { files: [{ path: '/w/storefront/docs/entrata-home.webp', mime: 'image/webp', size: 128_816 }] }),
      // La scelta del carrello chiesta in chat (app-scheda-scelta-12-11): il link della richiesta diventa la sua scheda compatta.
      claude('demo-store-cart', `${cartChoice(now).msg!.text}

https://supervisor.example.com/#/attesa/w00000000c3`, t0 + 175),
    ],
    // La sessione al lavoro coi suoi passi: l'ultimo si vede nell'elenco e la riga in fondo dice solo il tempo (app-riga-viva-ripetuta-24-12).
    'admin-panel': [
      said('demo-users-ask', en ? 'Add the filters to the users table, as in the mockup' : 'Aggiungi i filtri alla tabella utenti, come nel mockup', now - 1500, 'phone'),
      tool('demo-users-1', 'Read', '/home/demo/workspaces/personal/admin-panel/src/users/table.ts', now - 1480),
      tool('demo-users-2', 'Bash', 'npm run build', now - 900, { note: en ? 'Build the table with the new filters' : 'Compilo la tabella coi filtri nuovi' }),
      tool('demo-users-3', 'Bash', 'npm test', now - 60, { note: en ? 'Run the tests of the filters on the three browsers' : 'Lancio i test dei filtri sui tre browser' }),
    ],
    blog: [
      tool('a0', 'Write', 'posts/edge-caching.md', t0 - 120, { files: [{ path: '/w/blog/posts/edge-caching.md', mime: 'text/markdown', size: 547 }, { path: '/w/blog/bench/bench-data.zip', mime: 'application/zip', size: 166 }, { path: '/w/blog/posts/edge-caching-preview.html', mime: 'text/html', size: 868 }] }),
      said('u1', numbers, t0, 'phone'),
      tool('w1', 'Write', 'bench/results.csv', t0 + 20, { diff: benchStep }),
      // La riga Esito tipizzata come la manda il relay (app-chat-esito-01-11): nella demo mancava e l'Esito restava testo.
      claude('a1', table, t0 + 60, { turn: { started: t0 + 5, ended: t0 + 60, out: 288 }, outcome_type: 'done' }),
    ],
  }
  const mine: [Sent, Status][] = [
    [{ id: 'c1', session: 'storefront', text: 'Also run the gift card flow on staging', sentAt: t0 + 156 }, 'working'],
    [{ id: 'c2', session: 'blog', text: numbers, sentAt: t0 - 2 }, 'done'],
  ]

  // Le letture della quota delle 5 ore che l'app avrebbe registrato nelle ultime tre ore (FakeTransport.demoQuotaSamples).
  const samples: Record<string, Sample[]> = Object.fromEntries(Object.entries(state.quota).filter(([, q]) => q.h5 != null && q.reset_h5 != null).map(([k, q]) => {
    const from = Math.max(q.reset_h5! - 5 * 3600, now - 3 * 3600) + 600, steps = 9
    return [k, Array.from({ length: steps + 1 }, (_, i) => ({ ts: Math.round(from + (now - from) * i / steps), pct: Math.floor(q.h5! * (i + 1) / (steps + 1)) }))]
  }))

  // La notte appena passata: il rapporto inventato del contratto 1.44 con i nomi della demo, finito alle 02:36 di oggi; la
  // domanda che aspetta è quella aperta adesso.
  const raw = JSON.parse(nightRaw) as NightReport & { generated_at: number; window: { end: number } }
  const q = sessions.find(s => s.name === 'payments-api')?.question
  const end = (() => { const x = new Date(now * 1000); x.setHours(2, 36, 0, 0); const e = Math.round(x.getTime() / 1000); return e > now ? e - 86400 : e })()
  const nd = end - raw.window.end
  const shift = (v: unknown, key = ''): unknown => {
    if (typeof v === 'number' && v > 1e9 && /at$|^start$|^end$|^floor$|_at$/.test(key)) return v + nd
    if (Array.isArray(v)) return v.map(x => shift(x, key))
    if (v && typeof v === 'object') return Object.fromEntries(Object.entries(v).map(([k, x]) => [k, shift(x, k)]))
    return v
  }
  const nightText = dress(JSON.stringify(en ? nightEn(raw) : raw))
    .split(en ? 'Shall I publish release 1.4 now?' : 'Pubblico la release 1.4 adesso?').join(q?.text ?? '')
  const night = { ...(shift(JSON.parse(nightText)) as NightReport), date: isoDay(end) } as NightReport
  const nq = (night as unknown as { attention?: { questions?: { session: string; id: string; options: unknown; asked_at: number }[] } }).attention?.questions
  if (nq && q) for (const x of nq) if (x.session === 'payments-api') { x.id = q.id; x.options = q.options.map(o => ({ n: o.n, label: o.label })); x.asked_at = q.asked_at }
  state.night = { ...state.night, report: { date: night.date, generated_at: (night as unknown as { generated_at: number }).generated_at } }

  // Contratto 1.46: l'agenda inventata, un gruppo per ognuno di chi deve muoversi (come FakeTransport).
  const agenda: AgendaPage = { more: false, owner: 'you', rows: [
    { state: 'aperto', scope: 'agenzia', blocks: 'you', title: en ? 'Confirm the 6 client ids with a candidate' : 'Conferma i 6 id cliente con un candidato', ref: '.claude/to-decide-client-id.md',
      detail: en ? 'Six ids have a likely client from the invoices.\nConfirm them one by one, then the import can run.' : 'Sei id hanno un cliente probabile dalle fatture.\nConfermali uno per uno, poi l\'importazione può partire.', key: 'd1' },
    { state: 'aperto', scope: 'personale', blocks: 'you', title: en ? 'Renew the domain of the docs site' : 'Rinnova il dominio del sito della documentazione', ref: 'docs-site', key: 'd2' },
    { state: 'aperto', scope: 'personale', blocks: 'claude', title: en ? 'Move the docs site to the new host' : 'Sposta il sito della documentazione sul nuovo host', ref: 'docs-site', key: 'd3' },
    { state: 'aperto', scope: 'postazione', blocks: 'claude', title: en ? 'Clear the orphan plugin caches' : 'Pulisci le cache orfane dei plugin', ref: en ? 'after restarting every session' : 'dopo aver riavviato le sessioni', key: 'd4' },
    { state: 'sospeso', scope: 'agenzia', blocks: 'terzi', title: en ? 'Staging of storefront not reachable from the CLI' : 'Lo staging di storefront non si raggiunge dalla CLI', ref: '', until: isoDay(now + 5 * 86400), key: 'd5' },
    { state: 'aperto', scope: 'agenzia', blocks: 'terzi', title: en ? 'Client answer on the domain' : 'Risposta del cliente sul dominio', ref: '', key: 'd6' },
    // Un titolo lungo con un progetto lungo: il progetto cede il posto al titolo (web-plancia-j2-ripasso-06-11).
    { state: 'aperto', scope: 'fioreria-di-esempio', blocks: 'claude', title: en ? 'Flowers: October SEO batch, skipped, and its report' : 'Fiori: lotto SEO di ottobre, saltato, e il suo report', ref: '', key: 'd8' },
    { state: 'fatto', scope: 'postazione', blocks: 'nessuno', title: en ? 'Backups of the workstation every night' : 'Backup della postazione ogni notte', ref: 'crontab', key: 'd7' },
  ] }

  // La cronologia di oggi (contratto 1.29) per i dettagli della plancia.
  const d0 = now - 5 * 3600
  const timeline: TimelinePage = { since: d0, sessions: [
    { session: 'payments-api', live: true, events: [{ at: d0 + 600, kind: 'prompt', text: 'Prepare the 2.8.0 deploy', ref: 'payments-api' }, { at: d0 + 4000, kind: 'commit', text: 'bump version to 2.8.0', ref: '4c1e9a2' },
      { at: d0 + 9000, kind: 'test', text: 'refund endpoint tests', ok: true }, { at: d0 + 15000, kind: 'question', text: q?.text ?? '' }] },
    { session: 'storefront', live: true, events: [{ at: d0 + 1200, kind: 'commit', text: 'fix the cart totals', ref: '4be1c2a' }, { at: d0 + 2400, kind: 'prompt', text: 'ok, run the checkout tests', ref: 'storefront' },
      { at: d0 + 6000, kind: 'test', text: 'checkout tests', ok: true }] },
  ] }
  // Gli esiti di oggi, uno per tipo (contratto 1.98), sempre da mezzanotte in poi: il tabellone non scende a zero di notte.
  const today = midnight(now)
  const esito = (ago: number, text: string, type: string | null): TimelineEvent => ({ at: Math.max(today + 1, now - ago), kind: 'outcome', text, ok: null, ref: null, type })
  const add = (session: string, ...e: TimelineEvent[]) => { timeline.sessions.find(s => s.session === session)?.events.push(...e) }
  timeline.sessions.push({ session: 'admin-panel', live: true, events: [] }, { session: 'blog', live: true, events: [] })
  add('payments-api', esito(5400, en ? 'Refund endpoint tests are red on the partial case' : 'I test dei rimborsi sono rossi sul caso parziale', 'problem'), esito(2700, en ? 'Deploy 2.8.0 ready: waiting for your ok' : 'Rilascio 2.8.0 pronto: aspetta il tuo ok', 'waiting'))
  add('storefront', esito(4800, en ? 'Cart totals fixed, checkout tests green' : 'Totali del carrello corretti, test del checkout verdi', 'done'), esito(600, en ? 'Tests running on the checkout' : 'Test in corso sul checkout', 'running'))
  add('blog', esito(3600, en ? 'Post published on the staging site' : 'Post pubblicato sul sito di prova', 'shipped'), esito(7200, en ? 'The feed is generated at build time' : 'Il feed si genera al momento della build', 'answer'))
  add('admin-panel', esito(6300, en ? 'Filters added to the users table' : 'Filtri aggiunti alla tabella utenti', null), esito(300, en ? 'Build running on the new table' : 'Build in corso sulla nuova tabella', 'running'))
  for (const s of timeline.sessions) s.events.sort((a, b) => a.at - b.at)

  return { state, events, transcripts, mine, samples, night, agenda, timeline, fullDiffs }
}

/**
 * Quello che il relay risponderebbe a `search` (contratto 1.27) cercando nelle conversazioni di prova: un punto trovato per
 * voce, la riga intorno (fino a 160 caratteri) e la parte trovata.
 */
export function demoSearch(w: Pick<World, 'state' | 'transcripts'>, q: string): SearchPage {
  const needle = q.toLowerCase()
  const hits = Object.entries(w.transcripts).flatMap(([session, entries]) => entries.flatMap(e => {
    const line = (e.text ?? '').split('\n').find(l => l.toLowerCase().includes(needle))
    if (!line) return []
    const snippet = line.slice(0, 160)
    const i = snippet.toLowerCase().indexOf(needle)
    return i < 0 ? [] : [{ session, live: w.state.sessions.some(s => s.name === session && s.state !== 'gone'), entry: e.id, role: e.role, at: e.at ?? null, snippet, match: [i, i + needle.length], sid: `demo-${session}` }]
  }))
  return { hits, more: false }
}

/** Il rapporto della notte in inglese: le stesse voci, i testi tradotti (i titoli «nome — prompt» compresi). */
const NIGHT_EN: Record<string, string> = {
  'vado a dormire, prosegui tu e segui le sessioni': "I'm going to sleep, carry on and follow the sessions",
  'Pubblico la release 1.4 adesso?': 'Shall I publish release 1.4 now?',
  'domanda: Pubblico la release 1.4 adesso?': 'question: Shall I publish release 1.4 now?',
  'Migrazione del registro committata in locale, nessuna release': 'Ledger migration committed locally, no release',
  'Porta a termine la migrazione del registro: committala in locale e non fare release finché non torno.': "Finish the ledger migration: commit it locally and don't release until I'm back.",
  'Checkout rifatto, test verdi': 'Checkout redone, tests green',
  'fermo prima del piano: la specifica non si legge.': 'stopped before the plan: the spec cannot be read.',
  'Dati del registro dei pagamenti per la pagina mensile.': 'Payment ledger data for the monthly page.',
  'dati fatti e verificati, 3 commit sul ramo notte/registro.': 'data done and checked, 3 commits on the night/ledger branch.',
  'Riordino delle note di campo per cartella e data, con un indice in testa.': 'Sort the field notes by folder and date, with an index at the top.',
  'Dalla master: sposta il sito della documentazione sul nuovo host, senza cambiare il dominio.': 'From the master: move the documentation site to the new host, without changing the domain.',
  'sposta il sito della documentazione sul nuovo host, senza cambiare il dominio.': 'move the documentation site to the new host, without changing the domain.',
  'Dalla master: porta a termine la migrazione del registro e non fare release.': 'From the master: finish the ledger migration and make no release.',
  'Migrazione del registro': 'Ledger migration', 'Pagina mensile': 'Monthly page', 'Esportazione CSV': 'CSV export',
  'Indice delle note per data': 'Index of the notes by date',
}
const CHECKOUT_EN = "First run of the night job on the checkout: redo the cart and the integration tests without touching production. Tonight nobody answers questions: write the choices you cannot make alone in docs/night/questions.md and stop before any step that needs them. Read the spec in docs/spec/checkout.md, redo the cart following the spec, then the tests"
function nightEn(v: unknown): unknown {
  if (typeof v === 'string') {
    if (NIGHT_EN[v]) return NIGHT_EN[v]
    if (v.startsWith('Prima esecuzione del lavoro notturno')) return CHECKOUT_EN
    const dash = v.indexOf(' — ')
    if (dash > 0) {
      const rest = v.slice(dash + 3)
      const tr = NIGHT_EN[rest] ?? (rest.startsWith('Prima esecuzione') ? CHECKOUT_EN.slice(0, CHECKOUT_EN.lastIndexOf(' ', 160)) : null)
      if (tr) return `${v.slice(0, dash).replace(/-notte$/, '-night')} — ${tr}`
    }
    return v.replace(/-notte\b/g, '-night').replace(/^notte\//, 'night/')
  }
  if (Array.isArray(v)) return v.map(nightEn)
  if (v && typeof v === 'object') return Object.fromEntries(Object.entries(v).map(([k, x]) => [k, nightEn(x)]))
  return v
}

/**
 * Contratto 1.130 nella demo (app-scheda-ti-aspetta-07-11): due domande che aspettano, la pausa di blog del registro (la stessa voce
 * di decisionsDemo, col suo wid) e una scelta nata in chat su payments-api; `attesa` aggiunge il pezzo di trascrizione.
 */
/**
 * I Monitoraggi della demo (app-monitoraggi-09-11): i dati dei mockup approvati nella forma del contratto 1.132, una scheda per forma,
 * gli stessi dei test di Kotlin e della web.
 */
export const monitorsDemo = (): MonitorCard[] =>
  // «Aggiorna adesso» nella demo (app-monitoraggi-aggiorna-10-11): il primo si aggiorna, gli altri no.
  structuredClone((monitorsMockup as MonitorsPage).items).map((m, i) => (i === 0
    ? { ...m, refreshable: true, refresh: { state: 'idle' as const, started: null, ended: null, rc: null, message: null, retry_at: null, timeout_s: 60 } }
    : { ...m, refreshable: false, refresh: null }))

/** Un file dichiarato in una richiesta della demo (contratto 1.137): servito da /demo-files come gli altri. */
const demoShot = (name: string, size: number): WaitFile => ({ path: `/home/demo/workspaces/work/storefront/docs/mockups/${name}`, name, mime: 'image/png', size, kind: 'image', session: null })
/**
 * La scheda di scelta della demo (app-scheda-scelta-12-11): due proposte del carrello di storefront con le loro immagini, la B
 * consigliata, «Nessuna, rifare», e un primo giro scartato col suo motivo.
 */
const cartChoice = (now: number): WaitItem => {
  const a = demoShot('cart-a.png', 37719), b = demoShot('cart-b.png', 37043), r1 = demoShot('cart-round1.png', 33952)
  const A = en ? 'A summary on top' : 'A riepilogo in alto', B = en ? 'B bar at the bottom' : 'B barra in fondo', Bv = `${B} (${en ? 'recommended' : 'consigliata'})`
  const R = en ? 'A dense list' : 'A lista fitta'
  return {
    id: 'w00000000c3', type: 'carta', kind: 'choice', label: 'choose', label_text: en ? 'Choose' : 'Scegli', session: 'storefront', task: 'demo-cart-layout',
    title: en ? 'Cart on the phone' : 'Carrello sul telefono',
    text: en ? 'Where the total and the Pay button go in the cart' : 'Dove stanno il totale e il tasto Paga nel carrello',
    description: en ? 'Two proposals for the cart on the phone: only the place of the total and of the Pay button changes. B keeps the button under the thumb, A shows it before the items.'
      : 'Due proposte per il carrello sul telefono: cambia solo dove stanno il totale e il tasto Paga. La B tiene il tasto sotto il pollice, la A lo mostra prima degli articoli.',
    options: [
      { n: 1, label: A, value: A, description: en ? 'The total shows at once; with many items the button stays at the top.' : 'Il totale si vede subito; con molti articoli il tasto resta in cima.', files: [a] },
      { n: 2, label: B, value: Bv, recommended: true, description: en ? 'Pay is always under the thumb; it covers one row of the list.' : 'Paga è sempre sotto il pollice; copre una riga della lista.', files: [b] },
    ],
    at: now - 540, card: null, link: '#/attesa/w00000000c3', answer: { op: 'approve', arg: 'demo-cart-layout' },
    // Contratto 1.160: la scelta blocca il compito del carrello (app-per-te-ordine-23-11); una scelta non si dà per risolta col silenzio.
    blocking: true, silence_ok: false,
    actions: [
      { label: A, style: 'option', cmd: { op: 'approve', session: null, arg: 'demo-cart-layout', text: 'ok', choice: A } },
      { label: B, style: 'primary', recommended: true, cmd: { op: 'approve', session: null, arg: 'demo-cart-layout', text: 'ok', choice: Bv } },
      { label: en ? 'None, redo' : 'Nessuna, rifare', style: 'secondary', cmd: { op: 'approval_redo', session: null, arg: 'demo-cart-layout' }, text_field: 'text' },
      { label: en ? 'Close without ok' : 'Chiudi senza ok', style: 'secondary', cmd: { op: 'approval_close', session: null, arg: 'demo-cart-layout' }, text_field: 'text' },
    ],
    files: [a, b], card_id: 'w00000000c1', state: 'open', answered: null,
    rounds: [{
      id: 'w00000000c1', at: now - 5400, text: en ? 'Cart on the phone' : 'Carrello sul telefono', description: en ? 'A dense list with the button at the end of the page.' : 'Una lista fitta, col tasto in fondo alla pagina.',
      options: [{ n: 1, label: R, value: R, description: en ? 'five items on screen' : 'cinque articoli a schermo', files: [r1] }], files: [r1],
      state: 'redo', reason: en ? 'Too dense: the prices are hard to read and the button ends below the fold.' : 'Troppo fitta: i prezzi si leggono male e il tasto finisce sotto la piega.', by: 'phone', answered_at: now - 4800, choice: null,
    }],
    msg: { session: 'storefront', id: 'demo-store-cart', at: now - 560,
      text: en ? 'The cart on the phone is redone after your note on the first round.\n\nWhich of the two do I build? A keeps the summary on top, B puts total and Pay in a bar at the bottom.'
        : 'Il carrello sul telefono è rifatto dopo la tua nota sul primo giro.\n\nQuale delle due costruisco? La A tiene il riepilogo in alto, la B mette totale e Paga in una barra in fondo.',
      key: en ? 'Which of the two do I build?' : 'Quale delle due costruisco?' },
  }
}

/** La stessa scelta come ok che aspetta nello stato (app-scheda-scelta-12-11, punto 3): la home e la scheda di storefront la tengono fissa. */
const cartApproval = (now: number): Approval => {
  const w = cartChoice(now)
  return { task: w.task!, title: w.title!, what: w.text, where: en ? "storefront's cart, on the phone" : 'il carrello di storefront, sul telefono', deploy: false, requested_at: w.at, options: w.options!.map(o => o.value), wid: w.id,
    untested: en ? 'a real phone' : 'un telefono vero', undo: 'si', undo_how: en ? 'the cart of before comes back' : 'torna il carrello di prima' }
}

/** La prova 1 della demo come richiesta, coi file di cosa guardare (app-scheda-scelta-12-11, punto 5): l'immagine e il resoconto. */
const cartProva = (now: number): WaitItem => ({
  id: 'w00000000d4', type: 'carta', kind: 'prova', label: 'verify', label_text: en ? 'Verify' : 'Verifica', session: 'storefront', task: 'demo-cart',
  title: en ? 'Cart totals' : 'Totali del carrello', text: en ? "Open today's outcomes: the cart outcome is under Done" : "Apri gli esiti di oggi: l'esito del carrello sta sotto Fatto",
  options: null, at: now - 3600, card: null, link: '#/attesa/w00000000d4', answer: { op: 'prova', arg: '1' },
  actions: [
    { label: en ? 'Works' : 'Va', style: 'primary', cmd: { op: 'prova', session: null, arg: '1', result: 'ok' } },
    { label: en ? 'Does not work' : 'Non va', style: 'secondary', cmd: { op: 'prova', session: null, arg: '1', result: 'ko' }, text_field: 'text' },
  ],
  // app-anteprime-webp-27-11: da guardare anche l'entrata della home, il WebP animato con la sua bozza HTML (lo stesso nome): l'anteprima
  // gira nella carta e il tocco apre la bozza dal vivo.
  files: [
    { ...demoShot('entrata-home.webp', 128816), mime: 'image/webp' }, demoShot('checkout-before.png', 35449),
    { ...demoShot('checkout-tests.pdf', 1872), mime: 'application/pdf', kind: 'document' }, { ...demoShot('entrata-home.html', 2744), mime: 'text/html', kind: 'document' },
  ],
  description: null, card_id: 'w00000000d4', state: 'open', answered: null,
  // Contratto 1.160: una prova del carrello si può dare per risolta se tace, e blocca il compito finché non ha risposta.
  silence_ok: true, blocking: true,
})

/**
 * app-tieni-premuto-28-11: la carta del mockup approvato da Franz, un deploy in produzione di payments-api. La scelta consigliata diventa
 * il tasto ambra da tenere premuto 1,5 s (tieniPremuto.holdIndex); il «no» resta un ok a un tocco.
 */
const deployCard = (now: number): WaitItem => ({
  id: 'w00000000e5', type: 'carta', kind: 'ok', label: 'decide', label_text: en ? 'Decide' : 'Decidi', session: 'payments-api', task: 'demo-deploy-2-8',
  title: en ? 'Publish the 2.8.0 deploy' : 'Pubblica il deploy 2.8.0',
  text: en ? 'Staging is green: do I deploy 2.8.0 to production now?' : 'Staging è verde: faccio il deploy della 2.8.0 in produzione adesso?',
  options: null, at: now - 300, card: { what: './deploy.sh --env production', where: en ? 'payments-api, production' : 'payments-api, produzione', deploy: true },
  // Contratto 1.182 (app-scheda-compresi-24-12): lo stesso ok vale anche per le note di rilascio, e la scheda lo dice.
  also: [{ task: 'demo-notes-2-8', short: en ? 'Release notes' : 'Note di rilascio', title: en ? 'Release notes of 2.8.0 for the clients' : 'Note di rilascio della 2.8.0 per i clienti' }],
  link: '#/attesa/w00000000e5', answer: { op: 'approve', arg: 'demo-deploy-2-8' },
  actions: [
    { label: en ? 'yes · Deploy 2.8.0 to production now' : 'sì · Deploy 2.8.0 in produzione adesso', style: 'option', recommended: true, cmd: { op: 'approve', session: null, arg: 'demo-deploy-2-8', text: 'ok', choice: en ? 'yes' : 'sì' } },
    { label: en ? "no · wait for the client's ok" : "no · aspetta l'ok del cliente", style: 'option', cmd: { op: 'approve', session: null, arg: 'demo-deploy-2-8', text: 'ok', choice: 'no' } },
    { label: en ? "Let's talk" : 'Parliamone', style: 'secondary', cmd: { op: 'prompt', session: 'payments-api' }, text_field: 'arg' },
  ],
  description: null, card_id: 'w00000000e5', state: 'open', answered: null,
})

/**
 * app-schede-urgenti-28-12 (contratto 1.193): la scheda urgente della demo, inventata: una falla aperta di storefront da 20 ore. La stessa
 * di FakeTransport.kt.
 */
const urgentCard = (now: number): WaitItem => ({
  id: 'w00000000f6', type: 'carta', kind: 'ok', label: 'decide', label_text: en ? 'Decide' : 'Decidi', session: 'storefront', task: 'demo-order-pages',
  title: en ? 'Order pages: open hole' : 'Pagine degli ordini: falla aperta',
  text: en ? 'Do I close the order pages to whoever is not signed in?' : 'Chiudo le pagine degli ordini a chi non è entrato?',
  options: null, at: now - 72600, card: { what: en ? 'the check on the order pages' : 'il controllo sulle pagine degli ordini', where: en ? "storefront's site" : 'il sito di storefront', undo: 'si', undo_how: en ? 'the pages of before come back' : 'tornano le pagine di prima', deploy: false },
  link: '#/attesa/w00000000f6', answer: { op: 'approve', arg: 'demo-order-pages' }, blocking: true,
  urgency: { reason: 'falla', meanwhile: en ? 'Anyone can read the orders, without signing in' : 'Chiunque può leggere gli ordini, senza entrare', at: now - 72600 },
  advice: { text: en ? 'Yes: the fix is ready and tried on staging.' : 'Sì: la correzione è pronta e provata in staging.', option: null, approve: true },
  actions: [
    { label: en ? 'Approve' : 'Approva', style: 'primary', recommended: true, cmd: { op: 'approve', session: null, arg: 'demo-order-pages', text: 'ok' } },
    { label: en ? 'Close without ok' : 'Chiudi senza ok', style: 'secondary', cmd: { op: 'approval_close', session: null, arg: 'demo-order-pages' }, text_field: 'text' },
  ],
  description: null, card_id: 'w00000000f6', state: 'open', answered: null,
})

// Contratto 1.163 (app-standby-per-te-26-11): ogni voce di un compito (ok, scelta, pausa, prova) finisce con «Stand by», come la manda il relay.
const withStandby = (items: WaitItem[]): WaitItem[] => items.map(w => (w.task && w.actions && ['ok', 'choice', 'pausa', 'prova'].includes(w.kind)
  ? { ...w, actions: [...w.actions, { label: 'Stand by', style: 'secondary' as const, cmd: { op: 'standby', session: null, arg: w.task, on: true } }] } : w))

export const waitsDemo = (now: number): WaitItem[] => withStandby([
  urgentCard(now),
  cartChoice(now),
  cartProva(now),
  deployCard(now),
  { id: 'w00000000a1', type: 'carta', kind: 'pausa', label: 'decide', label_text: en ? 'Decide' : 'Decidi', session: 'blog', task: 'demo-cover',
    text: en ? 'Send me the cover image' : "Mandami l'immagine di copertina", options: null, at: now - 1200, card: null, link: '#/attesa/w00000000a1',
    answer: { op: 'decisione', arg: 'demo-a' },
    title: en ? 'Cover image' : 'Immagine di copertina',
    actions: [
      { label: en ? 'Reply' : 'Rispondi', style: 'primary', cmd: { op: 'prompt', session: 'blog' }, text_field: 'arg' },
      { label: en ? 'Not now' : 'Non ora', style: 'secondary', cmd: { op: 'decisione', session: null, arg: 'demo-a', action: 'not_now' } },
      { label: en ? 'Drop it' : 'Lascia perdere', style: 'secondary', cmd: { op: 'decisione', session: null, arg: 'demo-a', action: 'drop' }, text_field: 'reason' },
    ],
    msg: { session: 'blog', id: 'demo-blog-cover', text: en ? 'The post is ready and the links are checked.\n\nI need the cover image: send it to me and I publish with the newsletter.' : "Il post è pronto e i link sono controllati.\n\nMi serve l'immagine di copertina: mandamela e pubblico con la newsletter.", key: en ? 'I need the cover image' : "Mi serve l'immagine di copertina", at: now - 1260 } },
  // La domanda di una sessione: `prossimi` ha l'etichetta reply come nel relay (cm-attese.py LABELS), e in home sta sotto la riga di payments-api.
  { id: 'w00000000b2', type: 'chat', kind: 'prossimi', label: 'reply', label_text: en ? 'Reply' : 'Rispondi', session: 'payments-api', task: null,
    text: en ? 'Which branch name for the refunds fix?' : 'Che nome do al branch della correzione dei rimborsi?', at: now - 720, card: null, link: '#/attesa/w00000000b2',
    options: [{ n: 1, label: 'hotfix/refunds', value: 'hotfix/refunds', recommended: true, description: en ? 'it goes out with 2.8.1' : 'esce con la 2.8.1' }, { n: 2, label: 'release/2.9', value: 'release/2.9' }],
    answer: { op: 'prompt', arg: 'payments-api', done: { op: 'attention_done', arg: 'payments-api', kind: 'turn_blocking' } },
    title: en ? 'Branch name for the refunds fix' : 'Nome del branch dei rimborsi',
    actions: [
      { label: 'hotfix/refunds', style: 'primary', recommended: true, cmd: { op: 'prompt', session: 'payments-api', arg: 'hotfix/refunds' } },
      { label: 'release/2.9', style: 'option', cmd: { op: 'prompt', session: 'payments-api', arg: 'release/2.9' } },
      { label: en ? 'Reply' : 'Rispondi', style: 'secondary', cmd: { op: 'prompt', session: 'payments-api' }, text_field: 'arg' },
      { label: en ? 'Done' : 'Fatto', style: 'secondary', cmd: { op: 'attention_done', session: null, arg: 'payments-api', kind: 'turn_blocking' } },
    ],
    msg: { session: 'payments-api', id: 'demo-pay-branch', text: en ? 'The refunds fix is ready and the tests pass.\n\nWhich branch name for the refunds fix? hotfix/refunds goes out with 2.8.1.' : 'La correzione dei rimborsi è pronta e i test passano.\n\nChe nome do al branch della correzione dei rimborsi? hotfix/refunds esce con la 2.8.1.', key: en ? 'Which branch name for the refunds fix?' : 'Che nome do al branch della correzione dei rimborsi?', at: now - 760 } },
])

/**
 * app-root-approva-07-12: la richiesta «Comando di root» della demo, la stessa di FakeTransport.kt: un apt install consueto di storefront
 * in attesa da un minuto, che scade fra nove. L'id e la sfida sono finti ma della misura vera (16 e 32 byte), così D si calcola.
 */
export function demoRoot(now: number): import('./contract').RootRequest {
  const en = lang === 'en'
  return {
    id: 'd3e0d3e0d3e0d3e0d3e0d3e0d3e0d3e0', sessione: 'storefront',
    motivo: en ? 'The product previews need the emoji fonts: without them the labels render as boxes.' : 'Le anteprime dei prodotti vogliono i font delle emoji: senza, le etichette escono a quadratini.',
    comando: ['/usr/bin/apt', 'install', '-y', 'fonts-noto-color-emoji'], comando_testo: '/usr/bin/apt install -y fonts-noto-color-emoji',
    sfida: 'ZGVtby1zZmlkYS0zMi1ieXRlLWRlbGxhLWRlbW8tb2s', creata: now - 60, scade: now + 540, consueto: true, fuori_elenco: null, avviso: null, stato: 'in_attesa',
  }
}

/** Contratto 1.179 (Handoff): gli scambi di admin-panel con la master, come li dà l'op `handoffs`; le altre sessioni non ne hanno. */
export function handoffsDemo(now: number, session: string): Handoffs {
  if (session !== 'admin-panel') return { at: now, session, items: [] }
  return { at: now, session, items: [
    { id: 'h3', from: 'admin-panel', to: 'master', at: now - 300, via: 'send', status: 'delivered', text: en ? 'Filters done, the users table loads in 0.4 s on all 3 browsers.' : 'Filtri fatti, la tabella utenti si carica in 0,4 s su tutti e 3 i browser.', files: [], outcome: null },
    { id: 'h2', from: 'master', to: 'admin-panel', at: now - 1500, via: 'send', status: 'delivered', text: en ? 'Franz: ok to the filters, do them as in the mockup ~/ws/admin-panel/mockup/filtri.png' : 'Franz: ok ai filtri, falli come nel mockup ~/ws/admin-panel/mockup/filtri.png', files: [{ name: 'filtri.png', path: '~/ws/admin-panel/mockup/filtri.png' }], outcome: { line: en ? 'Filters built and tested, waiting for the measure on the browsers' : 'Filtri costruiti e provati, aspetto la misura sui browser', type: 'running', at: now - 600 } },
    { id: 'h1', from: 'master', to: 'admin-panel', at: now - 7200, via: 'talk', status: 'delivered', text: en ? 'New users table: send me a plan before building.' : 'Nuova tabella utenti: mandami un piano prima di costruire.', files: [], outcome: { line: en ? 'Plan sent to the master, three steps' : 'Piano mandato alla master, tre passi', type: 'waiting', at: now - 6600 } },
  ] }
}
