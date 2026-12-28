import { TransportError } from './transport'
import { defaultShareSettings, type ShareEntry, type ShareSettings } from './shares'
import changesRaw from '../../../contract/changes-sample.json?raw'
import { decodeChanges, type ChangesView, type Cmd, type CmdResult, type Event, type Session, type State, type TranscriptEntry } from './contract'
import type { FileBlob, Transport } from './transport'
import { lang } from './lang'
import { decisionsDemo, waitsDemo, kpiDemo, demoSearch, pluginsDemo, primaDemo, proveDemo, resultsDemo, seguitiDemo, contiDemo, demoFavicons, subagentsDemo, fdRunsDemo, handoffsDemo, world, type World } from './demo'
import type { DecisionsPage, PrimaRaccoltaPage, ProvePage, ResultsPage, SeguitiPage, WaitAnswered, WaitItem } from './contract'
import { NIGHT_TARGET } from './recapAgenda'
import { doneDemo, olderDemo, sessionResults, worksAllDemo, worksDemo } from './demoWorks'

// La demo che risponde, porta di FakeTransport.kt (Franz, 15/10 20:36: «la demo deve rispecchiare al 100% l'app»): i
// comandi cambiano lo stato come li cambierebbe il PC, con i testi del relay, di successo e di rifiuto. Niente rete.
const MODES = new Set(['default', 'acceptEdits', 'plan', 'auto', 'bypassPermissions'])
const VALID_NAME = /^[A-Za-z0-9._-]{1,64}$/
// app-anteprime-webp-27-11: l'entrata della home come WebP animato di 240 px (fatto da entrata-home-360-web-28-11.webp della master,
// col fermo finale messo in testa: il giro è lo stesso e il primo fotogramma, quello delle animazioni ridotte, è la home intera) e la
// sua bozza HTML dal vivo, con lo stesso nome.
const DEMO_FILES: Record<string, string> = { 'cart-a.png': 'image/png', 'cart-b.png': 'image/png', 'cart-round1.png': 'image/png', 'checkout-before.png': 'image/png', 'checkout-tests.pdf': 'application/pdf', 'edge-caching.md': 'text/markdown', 'bench-data.zip': 'application/zip', 'edge-caching-preview.html': 'text/html', 'entrata-home.webp': 'image/webp', 'entrata-home.html': 'text/html' }

export class DemoTransport implements Transport {
  readonly world: World
  private st: State
  private listeners = new Set<(s: State) => void>()
  private shared = new Set<string>()
  private results = new Map<string, CmdResult>()
  private agendaSeq = 7
  private prove: ProvePage | null = null
  private prima: PrimaRaccoltaPage | null = null
  private seguiti: SeguitiPage | null = null
  private resultsPage: ResultsPage | null = null
  /** Le consegne più vecchie, solo nella pagina di una sessione (contratto 1.184). */
  private older: ResultsPage['groups'] | null = null
  private get olderGroups() { return (this.older ??= olderDemo(this.now())) }
  private decisions: DecisionsPage | null = null
  /** Contratto 1.137: le schede della demo a cui si è risposto, per compito: restano leggibili dall'archivio con com'è finita. */
  /** Contratto 1.159: le scadenze del silenzio assenso messe col tasto, per compito; le attese le portano come farebbe il relay. */
  private silenced = new Map<string, number>()
  /** Contratto 1.163 (app-standby-per-te-26-11): i compiti messi in stand by col tasto; le loro voci escono dalle attese, come nel relay. */
  private standby = new Set<string>()
  /** app-root-approva-07-12: quante volte si è letto lo stato della registrazione; alla seconda è confermata. */
  private regReads = 0
  private withSilence = (w: WaitItem): WaitItem => (w.task && this.silenced.has(w.task) ? { ...w, silence_until: this.silenced.get(w.task)! } : w)
  private waitDone = new Map<string, { state: 'chosen' | 'approved' | 'redo' | 'closed'; answered: WaitAnswered }>()
  /** La risposta a una scheda della demo: resta in archivio con com'è finita, e il suo ok esce dallo stato. */
  private waitAnswer(task: string, state: 'chosen' | 'approved' | 'redo' | 'closed', answered: WaitAnswered) {
    this.waitDone.set(task, { state, answered })
    this.set({ ...this.st, ts: this.now(), approvals: (this.st.approvals ?? []).filter(a => a.task !== task) })
  }
  // app-tieni-premuto-28-11: anche la carta del deploy (un ok con le sue scelte) va in archivio con la risposta.
  private waitOf(task: string | null | undefined): WaitItem | undefined { return task ? waitsDemo(this.now()).find(w => w.task === task && w.type === 'carta' && (w.kind === 'choice' || w.kind === 'ok')) : undefined }

  /** Contratto 1.177: gli accessi limitati della demo. */
  private shares: ShareEntry[] = []

  constructor(private readonly clock: () => number = () => Math.floor(Date.now() / 1000)) {
    this.world = world(clock())
    this.st = this.world.state
  }

  get state(): State { return this.st }

  /**
   * `?demo=ospite` (app-ospite-12-12): lo stato del canale di un ospite fatto dalla demo, per vedere il modo ospite senza un QR; come
   * il relay (contratto 1.177) solo alcune sessioni e cartelle, le op di GUEST_OPS e `guest`.
   */
  asGuest() {
    const s = this.st
    const ops = ['prompt', 'report', 'answer', 'elicit', 'launch', 'reopen', 'close', 'interrupt', 'transcript', 'last', 'file', 'projects', 'project_new', 'suggestion', 'conversations']
    const sessions = s.sessions.filter(x => x.state !== 'gone' && x.name !== 'master').slice(0, 3)
    this.st = { ...s, sessions, projects: s.projects.slice(0, 6), ops, favorites: null,
      guest: { name: 'Ospite', folder: 'pratiche', settings: { new_sessions: true, new_pratiche: true, past: true, expires: null }, usage: { pct: 4.2, cap: 20, at_cap: false, near: false }, expired: false } }
  }
  private now() { return this.clock() }
  private set(s: State) { this.st = s; for (const f of this.listeners) f(s) }
  private replace(x: Session) { this.set({ ...this.st, ts: this.now(), sessions: this.st.sessions.map(s => (s.id === x.id ? x : s)) }) }

  async fetchState(): Promise<State> { return this.st }
  subscribe(onState: (s: State) => void): () => void {
    this.listeners.add(onState)
    queueMicrotask(() => onState(this.st))
    // Come FakeTransport.TICK: senza lavoro lo stato rinfresca solo l'ora, così non risulta mai vecchio.
    const tick = setInterval(() => this.set({ ...this.st, ts: this.now(), published_at: this.now() }), 30_000)
    return () => { this.listeners.delete(onState); clearInterval(tick) }
  }
  async fetchEvents(since = 0): Promise<Event[]> { return this.world.events.filter(e => e.ts > since) }
  async share(id: string, _mime: string, data: Uint8Array): Promise<void> {
    const max = this.st.share?.parts ? this.st.share.max_parts_bytes ?? 0 : this.st.share?.max_bytes ?? 0
    if (max && data.length > max) throw new Error(`file too large: ${data.length} bytes, at most ${max}`)
    this.shared.add(id)
  }
  // I file della demo (Franz, 15/10 22:20): veri, serviti dal sito in /demo-files, così anteprime, apri, scarica e condividi
  // funzionano come col PC. `file` li prepara, `/api/file/<id>` li dà.
  private files = new Map<string, string>()
  async fetchFile(id: string, onProgress?: (p: number) => void): Promise<FileBlob | null> {
    const name = this.files.get(id)
    if (!name) return null
    const r = await fetch(`/demo-files/${name}`).catch(() => null)
    if (!r?.ok) return null
    onProgress?.(1)
    return { data: new Uint8Array(await r.arrayBuffer()), mime: DEMO_FILES[name], name }
  }

  /** Le voci di prova di una conversazione, come le darebbe `transcript`. */
  private transcript(name: string, arg: string | null | undefined): CmdResult['text'] | null {
    const all: TranscriptEntry[] = this.world.transcripts[name] ?? []
    const n = Number(arg?.split(':')[0]) || 50
    const after = arg?.match(/after=(.+)$/)?.[1]
    if (after) { const i = all.findIndex(e => e.id === after); return i < 0 ? null : JSON.stringify({ entries: all.slice(i + 1, i + 1 + n), more: false }) }
    const before = arg?.match(/before=(.+)$/)?.[1]
    if (before) { const i = all.findIndex(e => e.id === before); return i < 0 ? null : JSON.stringify({ entries: all.slice(Math.max(0, i - n), i), more: i - n > 0 }) }
    // Contratto 1.127: le `n` voci attorno a una voce, metà prima e metà dopo, spostate dall'altra parte vicino ai capi.
    // Contratto 1.184: `at=` è la voce di quel momento, l'ultima fino ad allora.
    const when = Number(arg?.match(/at=(\d+)$/)?.[1]) || null
    const around = when != null ? (all.findLast(e => (e.at ?? 0) <= when) ?? all[0])?.id : arg?.match(/around=(.+)$/)?.[1]
    if (around) {
      const i = all.findIndex(e => e.id === around)
      if (i < 0) return null
      const from = Math.max(0, Math.min(i - Math.floor(n / 2), all.length - n)), to = Math.min(all.length, from + n)
      return JSON.stringify({ entries: all.slice(from, to), more: from > 0, more_after: to < all.length, anchor: around })
    }
    return JSON.stringify({ entries: all.slice(-n), more: all.length > n })
  }

  /**
   * app-tasti-riscontro-20-11: il comando appeso della demo, come in FakeTransport. «Interrompi» su una sessione al lavoro resta in /cmd 8 s, poi il PC lo
   * prende e l'esito arriva dopo 30 s, oltre l'attesa normale di 20 s: si vedono tutte le righe di un comando che non torna.
   */
  private hanging = new Map<string, { at: number; name: string }>()
  async taken(id: string): Promise<boolean | null> { const h = this.hanging.get(id); return h == null ? true : this.now() - h.at >= 8 }
  async peekResult(id: string): Promise<CmdResult | null> {
    const h = this.hanging.get(id)
    if (h == null || this.results.has(id)) return this.results.get(id) ?? null
    if (this.now() - h.at < 30) return null
    // L'esito tardi ferma davvero il turno, come lo Stop puntuale.
    const ses = this.st.sessions.find(x => x.name === h.name)
    if (ses) this.replace({ ...ses, state: 'idle', turn_started: null })
    const r: CmdResult = { id, ok: true, text: `${h.name}: stopped`, at: this.now() }
    this.results.set(id, r)
    return r
  }

  async send(cmd: Cmd): Promise<CmdResult> {
    const seen = this.results.get(cmd.id)
    if (seen) return seen
    const busy = this.st.sessions.find(x => x.name === cmd.session && (x.state === 'busy' || x.state === 'awaiting'))
    if (cmd.op === 'interrupt' && busy) {
      if (!this.hanging.has(cmd.id)) this.hanging.set(cmd.id, { at: this.now(), name: busy.name })
      return new Promise((_, no) => setTimeout(() => no(new TransportError(0, 'timeout')), 20_000))
    }
    const s = this.st
    const ses = s.sessions.find(x => x.name === cmd.session)
    const t = this.now()
    const ok = (text: string, extra: Partial<CmdResult> = {}): CmdResult => ({ id: cmd.id, ok: true, text, at: t, ...extra })
    const ko = (text: string): CmdResult => ({ id: cmd.id, ok: false, text, at: t })
    const r = ((): CmdResult => {
      switch (cmd.op) {
        case 'answer': {
          const q = ses?.question
          if (!ses) return ko(`no session ${cmd.session}`)
          if (!q) return ko(`${ses.name} has no question`)
          // Contratto 1.10: «Type something.» e «Chat about this», con i testi del relay.
          if (cmd.arg?.startsWith('text:')) {
            const x = cmd.arg.slice(5)
            if (!x.trim()) return ko('empty text')
            this.replace({ ...ses, question: null, state: 'busy', since: t, turn_started: t, tool: 'Bash', tool_note: x })
            return ok(`answered ${q.options.length + 1}. ${x}`)
          }
          if (cmd.arg === 'chat') { this.replace({ ...ses, question: null, state: 'idle', since: t }); return ok(`answered ${q.options.length + 2}. Chat about this`) }
          const n = Number(cmd.arg)
          if (!Number.isInteger(n)) return ko(`answer ${cmd.arg}: expected a number, text:<text> or chat`)
          const opt = q.options.find(o => o.n === n)
          // Dopo la risposta la sessione dice cosa sta facendo, non «turno in corso» (Franz, 18/09 07:39).
          this.replace({ ...ses, question: null, state: 'busy', since: t, turn_started: t, tool: 'Bash', tool_note: n === 1 ? 'Deploying 2.8.0 to production' : opt?.description ?? opt?.label ?? null })
          this.set({ ...this.st, attention: (this.st.attention ?? []).filter(a => !(a.kind === 'question' && a.session === ses.name)) })
          return ok(`answered ${cmd.arg}. ${opt?.label ?? cmd.arg}`)
        }
        // Contratto 1.63: con `at` il prompt aspetta nella coda della sessione; nella demo non parte.
        case 'prompt': {
          if (!ses) return ko(`no session ${cmd.session}`)
          if (cmd.at != null) {
            const hm = new Date(cmd.at * 1000).toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })
            return ok(`scheduled for ${hm}: ${ses.name} gets it then (at its first stop after, if it is working)`)
          }
          // Contratto 1.65: a una sessione chiusa il relay la riapre e poi consegna.
          if (ses.state === 'gone' && !cmd.reopen) return ko(`no session ${cmd.session}`)
          this.replace({ ...ses, state: 'busy', question: null, turn_started: t, since: t, tool: 'Bash', tool_note: cmd.text ?? ses.tool_note ?? null, needs_you: null, turn_blocking: null })
          this.set({ ...this.st, attention: (this.st.attention ?? []).filter(a => a.session !== ses.name || a.kind === 'question') })
          return ok('delivered')
        }
        // Contratto 1.194: la demo «legge» sempre le stesse due frasi, inventate; servono a vedere il foglio del filmato.
        case 'film_words': {
          if (!cmd.arg || !this.shared.has(cmd.arg)) return ko('video missing or unreadable')
          return ok(JSON.stringify({ id: cmd.arg, duration: null, voice: true, why: null, words: lang === 'it'
            ? [{ from: 0, to: 2.6, text: 'La pagina del negozio è aperta.' }, { from: 4, to: 8.9, text: 'Quando tocco il carrello, il totale in basso trema.' }]
            : [{ from: 0, to: 2.6, text: 'The shop page is open.' }, { from: 4, to: 8.9, text: 'When I tap the cart, the total at the bottom shakes.' }] }))
        }
        case 'report': {
          const ids = (cmd.arg ?? '').split(',').map(x => x.trim()).filter(Boolean)
          const saved = (i: string) => `docs/segnalazioni/demo-${i.slice(0, 8)}.jpg`
          if (!ses || ses.state === 'gone') return ko(`no session ${cmd.session}`)
          if ((cmd.text?.length ?? 0) > 4000) return ko('text too long: at most 4000 characters')
          if (ids.length > 5) return ko('too many attachments: at most 5')
          if (ids.some(i => !this.shared.has(i))) return ko('image missing or unreadable')
          if (!ids.length && !cmd.text?.trim()) return ko('empty report: nothing to send')
          this.replace({ ...ses, state: 'busy', turn_started: t, since: t, tool: 'Read', tool_note: cmd.text || null })
          return ok(ids.length ? `sent to ${ses.name}: ${ids.length > 1 ? 'images saved as' : 'image saved as'} ${ids.map(saved).join(', ')}` : `sent to ${ses.name}`)
        }
        case 'launch': {
          const p = s.projects.find(x => x.path === cmd.arg)
          if (!p) return ko('unknown project')
          const there = s.sessions.find(x => x.name === p.name)
          const fresh: Session = { id: `demo-${p.name}`, name: p.name, account: p.account, account_kind: p.account, project: p.path.split('/').slice(-2).join('/'), state: 'busy', since: t,
            turn_started: t, tool: 'Bash', tool_note: cmd.text ?? null, model: { id: 'claude-opus-5-6[1m]', label: 'Opus 5.6' }, effort: 'medium', context: 3 }
          this.set({ ...s, ts: t, sessions: there ? s.sessions.map(x => (x.name === p.name ? { ...x, ...fresh, id: x.id, question: null } : x)) : [...s.sessions, fresh],
            projects: s.projects.map(x => (x.path === p.path ? { ...x, last_used: t } : x)) })
          return ok(`launched ${p.name} (${p.account})`, { session: p.name })
        }
        case 'follow': if (!ses) return ko(`no session ${cmd.session}`); this.replace({ ...ses, followed: true }); return ok(`following ${ses.name}`)
        case 'unfollow': if (!ses) return ko(`no session ${cmd.session}`); this.replace({ ...ses, followed: false }); return ok('unfollowed')
        case 'resume': return ses?.state === 'gone' ? ko(`${ses.name} is gone: use launch`) : ok('resumed')
        // Contratto 1.9: i testi del relay; riaperta, la sessione torna fra le vive.
        case 'reopen':
          if (!ses) return ko(`${cmd.session} is not a closed session`)
          if (ses.state !== 'gone') return ko(`${ses.name} is already running`)
          this.replace({ ...ses, state: 'idle', since: t })
          return ok(`reopened ${ses.name} (${ses.account}): last conversation in the folder`)
        case 'allow_all': return ko("no «don't ask again» option on this question")
        case 'last': return ses?.outcome?.full ? ok(ses.outcome.full) : ko(`${cmd.session}: nessun messaggio da leggere`)
        // Contratto 1.12: la demo non cambia modello né effort, lo dice come farebbe il relay con una sessione occupata.
        case 'model': case 'effort': return ko(`${cmd.session}: not available in demo`)
        case 'transcript': { const x = ses ? this.transcript(ses.name, cmd.arg) : null; return x == null ? ko(`${cmd.session}: no transcript`) : ok(x) }
        case 'file': {
          const name = (cmd.arg ?? '').split('/').pop() ?? ''
          // Contratto 1.137: un file dichiarato in una richiesta si chiede senza sessione.
          const declared = cmd.session == null && waitsDemo(this.now()).some(w => [...(w.files ?? []), ...(w.options ?? []).flatMap(o => o.files ?? []), ...(w.rounds ?? []).flatMap(r => r.files ?? [])].some(f => f.path === cmd.arg))
          if ((!ses && !declared) || !DEMO_FILES[name]) return ko('missing or unreadable')
          this.files.set(cmd.id, name)
          return ok(`ready: ${name}`)
        }
        case 'slash': {
          if (!ses) return ko(`no session ${cmd.session}`)
          // /exit chiude davvero, così il pannello di chiusura arriva in fondo; /clear svuota la conversazione di prova.
          if (cmd.arg === 'exit') {
            // Come il relay: una sessione al lavoro non si chiude con /exit; il rifiuto apre «Chiudi quando finisce», «Chiudi comunque» e,
            // col relay 1.170, «Chiudi subito» (app-chiudi-subito-02-12).
            if (ses.state === 'busy') return ko(`${ses.name} not closed: it is working`)
            this.replace({ ...ses, state: 'gone', since: t, question: null, needs_you: null, turn_blocking: null })
            // Chiusa, non aspetta più nessuno: il relay la toglie da `attention` (15/10: il banner la contava ancora).
            this.set({ ...this.st, attention: (this.st.attention ?? []).filter(a => a.session !== ses.name) })
          }
          if (cmd.arg === 'clear') { this.world.transcripts[ses.name] = []; this.replace({ ...ses, context: 0 }) }
          return ok(`sent /${cmd.arg} to ${cmd.session}`)
        }
        case 'interrupt':
          if (!ses || ses.state === 'gone') return ko(`${cmd.session} is not running`)
          if (ses.state !== 'busy' && ses.state !== 'awaiting') return ko(`${ses.name}: nothing to stop`)
          this.replace({ ...ses, state: 'idle', turn_started: null })
          return ok(`${ses.name}: stopped`)
        case 'projects': return ok(JSON.stringify({ projects: [...s.projects].sort((a, b) => (b.last_used ?? 0) - (a.last_used ?? 0) || a.name.localeCompare(b.name)) }))
        case 'search': {
          const q = (cmd.arg ?? '').trim().replace(/\s+/g, ' ')
          return !q || q.length > 200 ? ko('bad query: from 1 to 200 characters') : ok(JSON.stringify(demoSearch({ state: s, transcripts: this.world.transcripts }, q)))
        }
        case 'prima_raccolta': return ok(JSON.stringify(this.prima ??= primaDemo(this.now())))
        case 'prima_raccolta_azione': {
          const p = (this.prima ??= primaDemo(this.now()))
          if (cmd.action === 'consent' && cmd.value === 'later') {
            // Contratto 1.139: «Non ora» non scrive il consenso e nasconde la domanda per un giorno.
            this.prima = { ...p, ask: null, ask_text: null }
            if (s.prima_raccolta) this.set({ ...s, prima_raccolta: { ...s.prima_raccolta, ask: false } })
          } else if (cmd.action === 'consent') {
            const yes = cmd.value === 'si'
            this.prima = { ...p, consent: yes, status: 'done', done: p.total, ask_text: null, ask: null, sections: p.sections.map(x => x.key === 'sessions' && yes ? { key: x.key, dove: x.dove, n: 12, text: (lang === 'en' ? '12 recent sessions' : '12 sessioni recenti') } : x) }
            this.set({ ...s, prima_raccolta: { status: 'done', done: p.total, total: p.total, ask: false, first_round_at: null } })
          } else if (cmd.action === 'first_round') {
            this.prima = { ...p, first_round: { ...p.first_round, at: this.now() } }
            this.set({ ...s, prima_raccolta: null })
          } else return ko(`prima_raccolta_azione: bad action ${cmd.action}`)
          return ok('ok')
        }
        case 'seguiti': return ok(JSON.stringify(this.seguiti ??= seguitiDemo(this.now())))
        // Contratto 1.103: i conti del mese (e il dettaglio di un cliente); la bozza la chiede alla master.
        case 'conti': return ok(JSON.stringify(contiDemo(this.now(), cmd.arg ?? null, cmd.project ?? null)))
        // Contratto 1.153: la favicon di un'impronta della demo; una che non c'è è l'errore del relay.
        case 'favicon': { const f = demoFavicons.images[cmd.arg ?? '']; return f ? ok(JSON.stringify(f)) : ko(`favicon ${cmd.arg} not found`) }
        // Contratto 1.178 (app-home-affectui-15-12): gli ultimi run di fable-director, per la tile Token Budget.
        case 'fd_runs': return ok(JSON.stringify(fdRunsDemo(this.now())))
        // Contratto 1.179 (Handoff): gli scambi di una sessione con le altre.
        case 'handoffs': return cmd.session ? ok(JSON.stringify(handoffsDemo(this.now(), cmd.session))) : ko('handoffs needs a session')
        // Contratto 1.158 (app-sottoagenti-23-11): tutti i sottoagenti della sessione; null per chi non ne ha lanciati.
        case 'subagents': {
          const s = this.st.sessions.find(x => x.name === cmd.session)
          if (!s) return ko(`nessuna sessione ${cmd.session}`)
          return ok(JSON.stringify({ subagents: s.subagents?.at != null ? subagentsDemo(s.subagents.at, true) : null }))
        }
        // Contratto 1.159 (app-silenzio-assenso-23-11): la demo risponde come il relay.
        case 'silence': {
          if (cmd.text === 'off') { if (cmd.arg) this.silenced.delete(cmd.arg); return ok(`${cmd.arg}: silenzio assenso tolto, si aspetta la risposta`, { silence_until: null }) }
          const until = t + 3 * 86400
          if (cmd.arg) this.silenced.set(cmd.arg, until)
          return ok(`${cmd.arg}: silenzio assenso fra 3 giorni: senza risposta, col controllo verde si chiude da solo`, { silence_until: until })
        }
        case 'conti_azione': return cmd.project ? ok('draft asked of the master') : ko('conti_azione: no project')
        // Contratto 1.163 (app-standby-per-te-26-11): la demo risponde come il relay: il compito esce da «Per te» ed entra in «In stand by», o torna.
        case 'standby': {
          const task = cmd.arg ?? ''
          if (typeof cmd.on !== 'boolean') return ko('standby: on must be true or false')
          const c = s.commitments?.find(x => x.task === task)
          const w = waitsDemo(this.now()).find(x => x.task === task)
          if (!c && !w) return ko(`${task}: not an open task`)
          if (!cmd.on && c?.paused?.waits !== 'standby') return ko(`${task}: not in stand by`)
          if (cmd.on) this.standby.add(task); else this.standby.delete(task)
          const paused = cmd.on ? { reason: 'Stand by', at: t, by: 'web', waits: 'standby' } : null
          const commitments = c ? (s.commitments ?? []).map(x => (x.task === task ? { ...x, paused } : x))
            : [...(s.commitments ?? []), { task, title: w!.title ?? w!.text, short: w!.title ?? null, session: w!.session ?? null, state: 'running', approved: true, age_s: 0, idle_s: 0, stalled: false, paused }]
          const n = waitsDemo(this.now()).filter(x => !(x.task && (this.waitDone.has(x.task) || this.standby.has(x.task)))).length
          this.set({ ...s, ts: t, commitments, attese: { rev: `demo-sb-${t}-${this.standby.size}`, n } })
          return ok(cmd.on ? `${task}: in stand by` : `${task}: ripreso`)
        }
        // Contratto 1.106: Visto segna la versione e quelle prima; il lavoro esce da Da guardare; la nota si salva come fa il relay.
        case 'results': {
          const p = (this.resultsPage ??= resultsDemo(this.now()))
          // Contratto 1.184: i file di una sessione sola, o una consegna sola dal suo id.
          const of = cmd.arg?.match(/^session=([^&]+)/)?.[1], one = cmd.arg?.match(/^id=(.+)$/)?.[1]
          if (one) {
            const g = [...p.groups, ...this.olderGroups].find(x => x.items.some(i => i.id === one))
            return g ? ok(JSON.stringify({ n_unseen: 0, more: false, groups: [{ ...g, items: g.items.filter(i => i.id === one) }] })) : ko(`no result ${one}`)
          }
          return ok(JSON.stringify(of ? sessionResults(p, this.olderGroups, of) : p))
        }
        // Contratto 1.184 (app-lavori-per-aree-27-12): i lavori di una sessione.
        case 'works': return cmd.arg ? ok(JSON.stringify(worksDemo(cmd.arg, this.resultsPage ??= resultsDemo(this.now()), this.olderGroups, this.now()))) : ko('no session')
        // Contratto 1.188 (app-lavori-insieme-28-12): quelli di tutte le sessioni.
        case 'works_all': return ok(JSON.stringify(worksAllDemo(this.resultsPage ??= resultsDemo(this.now()), this.olderGroups, this.now(), this.st.works_all_rev ?? '')))
        case 'done': return ok(JSON.stringify(doneDemo(this.resultsPage ??= resultsDemo(this.now()), this.olderGroups, this.now(), cmd.arg ?? null)))
        // Contratto 1.136: l'anteprima di una consegna della demo; le prime righe per i testi, una prima pagina disegnata per gli altri.
        case 'thumb': {
          const it = [...(this.resultsPage ??= resultsDemo(this.now())).groups, ...this.olderGroups].flatMap(g => g.items).find(i => i.id === cmd.arg)
          if (!it) return ko(`result ${cmd.arg} not found`)
          const ext = it.path.split('.').pop()?.toLowerCase() ?? ''
          if (['md', 'txt', 'csv', 'json', 'log', 'yaml'].includes(ext)) return ok(JSON.stringify({ id: it.id, path: it.path, at: it.at, kind: 'text', text: `# ${it.title}

${it.caption ?? ''}`.trim() }))
          const lines = Array.from({ length: 9 }, (_, k) => `<rect x="18" y="${58 + k * 14}" width="${k % 3 === 2 ? 120 : 204}" height="6" rx="3" fill="#d6d6d6"/>`).join('')
          if (it.kind === 'other') return ok(JSON.stringify({ id: it.id, path: it.path, at: it.at, kind: 'none', why: 'type' }))
          // Immagini, mockup e filmati: una schermata disegnata.
          const screen = `<svg xmlns="http://www.w3.org/2000/svg" width="240" height="150"><rect width="240" height="150" fill="#1d3442"/><rect width="240" height="24" fill="#27485a"/><rect x="12" y="8" width="52" height="8" rx="4" fill="#8fb6c6"/>${[12, 88, 164].map((x, k) => `<rect x="${x}" y="38" width="64" height="58" rx="6" fill="${['#d98e54', '#6fa58c', '#c9b458'][k]}"/><rect x="${x}" y="104" width="${[50, 58, 42][k]}" height="6" rx="3" fill="#8fb6c6"/>`).join('')}</svg>`
          if (it.kind !== 'document') return ok(JSON.stringify({ id: it.id, path: it.path, at: it.at, kind: 'image', mime: 'image/svg+xml', data: btoa(screen), width: 240, height: 150 }))
          const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="240" height="320"><rect width="240" height="320" fill="#fff"/><rect x="18" y="22" width="140" height="14" rx="4" fill="#9a9a9a"/>${lines}</svg>`
          return ok(JSON.stringify({ id: it.id, path: it.path, at: it.at, kind: 'image', mime: 'image/svg+xml', data: btoa(svg), width: 240, height: 320 }))
        }
        case 'result_seen': case 'result_note': {
          const p = (this.resultsPage ??= resultsDemo(this.now()))
          const g = [...p.groups, ...this.olderGroups].find(x => x.items.some(i => i.id === cmd.arg))
          const it = g?.items.find(i => i.id === cmd.arg)
          if (!g || !it) return ko(`no result ${cmd.arg}`)
          if (cmd.op === 'result_note') {
            if (!cmd.text?.trim()) return ko('empty note')
            it.notes = [...(it.notes ?? []), { at: this.now(), text: cmd.text.trim(), pos_s: cmd.pos_s ?? null }]
            return ok(`note sent to ${g.session}`)
          }
          for (const i of g.items) if (i.version <= it.version && i.seen_at == null) i.seen_at = this.now()
          g.unseen = g.items.some(i => i.seen_at == null && i.version === g.versions)
          const left = p.groups.filter(x => x.unseen)
          p.n_unseen = left.length
          // Il visto cambia anche i lavori della sessione: `works_rev` nuovo.
          this.set({ ...this.st, works_all_rev: `demo${left.length}${it.id}`, sessions: this.st.sessions.map(x => (x.name === g.session && x.works_rev ? { ...x, works_rev: `demo${left.length}${it.id}` } : x)), results: left.length ? { n_unseen: left.length, items: left.map(x => { const { caption: _c, files: _f, notes: _n, replaced: _r, ...i } = x.items[0]; return i }) } : null })
          return ok('seen')
        }
        case 'seguiti_azione': {
          const p = (this.seguiti ??= seguitiDemo(this.now()))
          const same = (i: { product: string; key: string }) => i.product === cmd.product && i.key === cmd.key
          let text: string
          if (cmd.action === 'allinea') {
            text = `allinea-${cmd.product}-${cmd.key}`
            this.seguiti = { ...p, rimasto: p.rimasto.map(i => same(i) ? { ...i, task: text } : i) }
          } else if (cmd.action === 'ok') {
            text = lang === 'en' ? 'marked aligned with this version' : 'segnata allineata a questa versione'
            this.seguiti = { ...p, rimasto: p.rimasto.map(i => same(i) ? { ...i, stale: false, why: null, aligned_at: this.now() } : i) }
          } else if (cmd.action === 'remind_remove') {
            text = lang === 'en' ? 'reminder removed' : 'promemoria tolto'
            this.seguiti = { ...p, promemoria: p.promemoria.filter(x => x.id !== cmd.key) }
          } else return ko(`seguiti_azione: bad action ${cmd.action}`)
          const q = this.seguiti
          this.set({ ...s, seguiti: { rimasto: q.rimasto.filter(i => i.stale === true).length, altrove: q.altrove.filter(r => r.positive.length > 0 && !r.task).length, promemoria: q.promemoria.length } })
          return ok(text)
        }
        case 'prove': {
          const page = (this.prove ??= proveDemo(this.now()))
          if (!cmd.arg) return ok(JSON.stringify(page))
          // Contratto 1.134 (app-prova-link-10-11): con l'arg una prova sola, dall'elenco della demo; un numero che non c'è è un errore in una riga.
          const n = Number(cmd.arg)
          if (!Number.isInteger(n)) return ko(`prova: «${cmd.arg}» non è il numero di una prova`)
          const p = page.groups.flatMap(g => g.prove).find(x => x.id === n)
          if (p) return ok(JSON.stringify({ id: p.id, task: p.task, short: p.short ?? null, title: p.title ?? null, session: p.session ?? null, project: p.project ?? null, build: p.build, dove: p.dove ?? null, fai: p.fai, atteso: p.atteso, state: 'todo', text: null, at: page.at }))
          const k = page.ko.find(x => x.id === n)
          if (k) return ok(JSON.stringify({ id: k.id, task: k.task, short: k.short ?? null, title: null, session: null, project: null, build: k.build, dove: k.dove ?? null, fai: k.fai, atteso: k.atteso, state: 'ko', text: k.text, at: page.at }))
          return ko(`prova ${n}: non esiste`)
        }
        case 'decisioni': return ok(JSON.stringify(this.decisions ??= decisionsDemo(this.now())))
        // Contratto 1.130: le domande che aspettano; `attesa` dà la voce col pezzo di trascrizione, una chiusa è un rifiuto come nel relay.
        case 'attese': return ok(JSON.stringify({ at: this.now(), items: waitsDemo(this.now()).filter(w => !(w.task && (this.waitDone.has(w.task) || this.standby.has(w.task)))).map(({ msg: _m, rounds: _r, ...w }) => this.withSilence(w)) }))
        // Contratto 1.137: con `archive` l'id di qualsiasi giro dà la scheda, anche dopo la risposta: lo stato, `answered`, nessun tasto.
        case 'attesa': {
          const w = waitsDemo(this.now()).find(x => x.id === cmd.arg || (cmd.archive && (x.card_id === cmd.arg || !!x.rounds?.some(r => r.id === cmd.arg))))
          const done = w?.task ? this.waitDone.get(w.task) : undefined
          if (!w || (done && !cmd.archive)) return ko(`${cmd.arg}: nessuna attesa aperta con questo id`)
          return ok(JSON.stringify(done ? { ...w, state: done.state, answered: done.answered, actions: [], answer: null } : this.withSilence(w)))
        }
        // Contratto 1.137: «Nessuna, rifare» vuole il motivo; un compito che non aspetta più risponde ok con closed false.
        case 'approval_redo': {
          const w = this.waitOf(cmd.arg)
          if (!w) return ko(`${cmd.arg}: unknown task`)
          if (!cmd.text?.trim()) return ko(`${cmd.arg}: «none, redo» needs the reason`)
          if (this.waitDone.has(w.task!)) return ok(JSON.stringify({ task: cmd.arg, closed: false, state: 'approved', text: `${cmd.arg}: it no longer waited for an ok, the card closes` }))
          this.waitAnswer(w.task!, 'redo', { by: 'web', at: t, choice: null, reason: cmd.text.trim().slice(0, 300) })
          return ok(JSON.stringify({ task: cmd.arg, closed: true, state: 'running', text: `${cmd.arg}: proposals discarded, the task is back to running` }))
        }
        case 'kpi': return ok(JSON.stringify(kpiDemo(this.now())))
        // Contratto 1.83: la risposta a una domanda MCP la toglie da Tocca a te.
        case 'elicit': { this.set({ ...s, elicitations: (s.elicitations ?? []).filter(e => e.id !== cmd.session && e.id !== (cmd.arg ?? '').split(' ')[0]) }); return ok('answered') }
        case 'prova': {
          const p = (this.prove ??= proveDemo(this.now()))
          const ids = (cmd.arg ?? '').split(',').map(Number)
          if (cmd.result === 'ko' && !cmd.text?.trim()) return ko('prova: ko needs text')
          const groups = p.groups.map(g => { const prove = g.prove.filter(x => !ids.includes(x.id)); return { ...g, prove, n: prove.length } }).filter(g => g.prove.length)
          const n = groups.reduce((a, g) => a + g.n, 0)
          this.prove = { ...p, groups, n }
          this.set({ ...s, prove: n ? { n, builds: groups.length, red: 0, ko: 0 } : null })
          return ok(cmd.result === 'ko' ? `prova ${cmd.arg}: segnalata alla master` : `prove ok: ${ids.length}`)
        }
        case 'decisione': {
          if (cmd.action === 'drop' && !cmd.reason?.trim()) return ko('drop: reason required')
          const p = (this.decisions ??= decisionsDemo(this.now()))
          const groups = p.groups.filter(g => g.key !== cmd.arg)
          this.decisions = { ...p, groups, n: groups.length }
          this.set({ ...s, decisions: groups.length ? { n: groups.length, here: groups.filter(g => g.where === 'here').length, tasks: groups.reduce((a, g) => a + g.weight, 0), snoozed: 0 } : null })
          return ok(cmd.action === 'drop' ? 'lasciato perdere' : `non ora: torna tra ${cmd.hours ?? 24} ore`)
        }
        case 'home_order': { let o: string[]; try { o = JSON.parse(cmd.arg ?? '[]') } catch { return ko('home_order: expected a JSON array') } this.set({ ...s, home_order: o.length ? o : undefined }); return ok('saved') }
        case 'plugins': return ok(JSON.stringify({ ...pluginsDemo(this.now()), accounts: pluginsDemo(this.now()).accounts.map(a => ({ ...a, plugins: a.plugins.map(p => ({ ...p, update: !!p.update && !!s.plugins?.accounts.some(x => x.updates.includes(p.id)) })) })) }))
        case 'plugin_check': this.set({ ...s, plugins: s.plugins ? { ...s.plugins, checked_at: this.now() } : s.plugins }); return ok('checked')
        case 'plugin_update': case 'plugin_update_all': { const id = cmd.op === 'plugin_update' ? (cmd.arg ?? '').split(':').slice(1).join(':') : null; this.set({ ...s, plugins: s.plugins ? { ...s.plugins, accounts: s.plugins.accounts.map(a => ({ ...a, updates: id ? a.updates.filter(u => u !== id) : [] })) } : s.plugins }); return ok('updated') }
        case 'timeline': return ok(JSON.stringify(cmd.session ? { ...this.world.timeline, sessions: this.world.timeline.sessions.filter(x => x.session === cmd.session) } : this.world.timeline))
        case 'night_add': {
          const p = s.projects.find(x => x.path === cmd.arg)
          const items = s.night.items ?? []
          const master = cmd.arg === NIGHT_TARGET
          if (!p && !master) return ko(`${cmd.arg} is not a published project`)
          if (!cmd.text?.trim()) return ko('empty prompt: nothing to queue')
          if (items.length >= 8) return ko("tonight's queue is full (8 jobs): remove one first")
          const id = Math.abs([...(cmd.id + t)].reduce((h, c) => (h * 31 + c.charCodeAt(0)) | 0, 0)).toString(16).padStart(8, '0').slice(0, 8)
          const one = cmd.text.split('\n').join(' ').trim()
          const prompt = one.length <= 160 ? one : one.slice(0, one.lastIndexOf(' ', 160))
          const name = p?.name ?? 'master', dir = p?.path ?? '/home/demo/workspaces/personal/control-room'
          const next = [...items, { id, dir, name, prompt, added: t, started: null }]
          this.set({ ...s, ts: t, night: { ...s.night, queued: next.length, items: next } })
          return ok(`queued for tonight: ${name} (${p?.account ?? 'personal'}), job ${id}`, { job: id })
        }
        case 'night_remove': {
          const items = s.night.items ?? []
          const it = items.find(i => i.id === cmd.arg)
          if (!it) return ko(`no job ${cmd.arg} in tonight's queue`)
          if (it.started != null) return ko(`job ${it.id} has already started: it cannot be removed`)
          const next = items.filter(i => i !== it)
          this.set({ ...s, ts: t, night: { ...s.night, queued: next.length, items: next } })
          return ok(`removed from tonight's queue: ${it.id}`)
        }
        // Contratto 1.31: la demo non ha un PC con una chiave a cui aggiungere un dispositivo; risponde come il relay.
        case 'pair_add': return ko('pair --add: no saved key, nothing to add to — use `relay pair`')
        case 'unpair': {
          const dv = s.devices?.find(x => x.uid === cmd.arg)
          if (!dv) return ko(`unknown device ${cmd.arg}`)
          this.set({ ...s, devices: s.devices!.filter(x => x.uid !== dv.uid) })
          return ok(`removed ${dv.name}`)
        }
        // Contratto 1.37: la demo toglie il compito approvato dalla lista.
        // Contratto 1.129: chiusa come superata; ok anche se il compito non aspettava più.
        case 'approval_close': {
          if (!cmd.arg) return ko('no task')
          const cw = this.waitOf(cmd.arg)
          if (cw && !this.waitDone.has(cmd.arg)) { this.waitAnswer(cmd.arg, 'closed', { by: 'web', at: t, choice: null, reason: cmd.text?.trim() || null }); return ok(JSON.stringify({ task: cmd.arg, closed: true, state: 'superseded' })) }
          const was = s.approvals.some(a => a.task === cmd.arg)
          this.set({ ...s, approvals: s.approvals.filter(a => a.task !== cmd.arg) })
          return ok(JSON.stringify({ task: cmd.arg, closed: was, state: was ? 'superseded' : 'unknown' }))
        }
        case 'approve':
          // La scheda di scelta della demo (contratto 1.137): la risposta la porta in archivio con l'opzione scelta.
          if (this.waitOf(cmd.arg) && !this.waitDone.has(cmd.arg!)) { this.waitAnswer(cmd.arg!, cmd.choice ? 'chosen' : 'approved', { by: 'web', at: t, choice: cmd.choice ?? null, reason: null }); return ok(`approved ${cmd.arg}`) }
          if (!s.approvals.some(a => a.task === cmd.arg)) return ko(`${cmd.arg}: no task waiting for an ok`)
          this.set({ ...s, approvals: s.approvals.filter(a => a.task !== cmd.arg) })
          return ok(`approved ${cmd.arg}`)
        // Contratto 1.84 (B4): cosa si salva di ognuna, poi la chiusura con lo stato salvato.
        case 'close_preview': {
          const names = (cmd.arg ?? '').split(',').map(x => x.trim()).filter(Boolean)
          return ok(JSON.stringify({ sessions: names.map(n => {
            const x = s.sessions.find(y => y.name === n)
            if (!x || x.state === 'gone') return { name: n, closable: false, blocked_by: null }
            if (x.state === 'busy') return { name: n, closable: false, blocked_by: 'busy' }
            return { name: n, closable: true, blocked_by: null, save: { outcome: x.outcome?.short ?? null, next: x.next_steps?.[0]?.text ?? null, session_id: `demo-${x.id}`, dirty_n: n === 'docs' ? 2 : 0, dirty: n === 'docs' ? ['README.md', 'docs/api.md'] : [] } }
          }), modes: ['now', 'after', 'force', 'immediate'] }))
        }
        case 'close': {
          // Contratto 1.170 (app-chiudi-subito-02-12): «Chiudi subito» la chiude adesso, anche al lavoro, senza passaggio di consegne.
          if (cmd.when === 'immediate') {
            const x = s.sessions.find(y => y.name === cmd.arg?.trim())
            if (!x || x.state === 'gone') return ko(`${cmd.arg} not closed: it is not running`)
            const at = Math.round(Date.now() / 1000)
            this.replace({ ...x, state: 'gone', since: at, closing: null, question: null, needs_you: null, turn_blocking: null,
              closed: { at, outcome: x.outcome?.short ?? null, next: x.next_steps?.[0]?.text ?? null, session_id: `demo-${x.id}`, handoff: false } })
            return ok(`closed: ${x.name}\n${x.name}: closed at once, without a handoff`)
          }
          // Contratto 1.155: «Salva e chiudi» passa dai due passi del relay (closing save, poi exit) e si chiude col passaggio
          // di consegne, così la demo mostra il pannello intero.
          if (cmd.save) {
            const x = s.sessions.find(y => y.name === cmd.arg?.trim())
            if (!x || x.state === 'gone') return ko(`${cmd.arg} not closed: it is not running`)
            const step = (ms: number, f: () => void) => setTimeout(f, ms)
            const cur = () => this.st.sessions.find(y => y.id === x.id)
            this.replace({ ...x, closing: { mode: 'save', at: t, deadline: t + 180 } })
            step(2_500, () => { const y = cur(); if (y) this.replace({ ...y, closing: { mode: 'exit', at: this.now(), deadline: null } }) })
            step(4_000, () => {
              const y = cur(); if (!y) return
              const at = this.now()
              this.replace({ ...y, state: 'gone', since: at, closing: null, question: null, needs_you: null, turn_blocking: null,
                closed: { at, outcome: y.outcome?.short ?? null, next: y.next_steps?.[0]?.text ?? null, session_id: `demo-${y.id}`, handoff: true, file: `docs/handoff-${new Date(at * 1000).toISOString().slice(0, 10)}.md` } })
            })
            return ok(`${x.name}: writing the handoff if needed, then it closes (within 180 s)`)
          }
          const names = new Set((cmd.arg ?? '').split(',').map(x => x.trim()))
          const at = Math.round(Date.now() / 1000)
          this.set({ ...s, sessions: s.sessions.map(x => (names.has(x.name) && x.state === 'idle' ? { ...x, state: 'gone' as const, closed: { at, outcome: x.outcome?.short ?? null, next: x.next_steps?.[0]?.text ?? null, session_id: `demo-${x.id}`, dirty_n: 0, dirty: [] } } : x)) })
          return ok(`closed ${[...names].join(', ')}`)
        }
        case 'suggestion': {
          // Contratto 1.84: accept manda il prompt alla master; later e never tolgono la voce. 1.88: choose con una delle
          // opzioni la toglie (fuori dalle opzioni rifiutato, la voce resta); discuss la lascia.
          const sg = s.suggestions?.find(x => x.id === cmd.arg)
          if (!sg) return ko(`unknown suggestion ${cmd.arg}`)
          if (cmd.action === 'discuss') return ok('sent to master to talk it over')
          // Contratto 1.182: una scelta non si accetta senza la sua opzione.
          if (cmd.action === 'accept' && sg.kind === 'choice') return ko(`suggestion: choose one of ${(sg.options ?? []).join(', ')}`)
          if (cmd.action === 'choose' && !(sg.options ?? []).includes(cmd.choice ?? '')) return ko(`suggestion: «${cmd.choice}» is not one of its options`)
          this.set({ ...s, suggestions: s.suggestions!.filter(x => x.id !== sg.id) })
          return ok(cmd.action === 'accept' ? 'sent to master' : cmd.action === 'choose' ? 'sent to master with the choice' : cmd.action === 'later' ? 'hidden until the next round' : 'never again')
        }
        case 'decision': return cmd.text?.trim() ? ok('decision sent to the master') : ko('empty decision')
        case 'night': return ok(JSON.stringify(this.world.night))
        case 'agenda': return ok(JSON.stringify(this.world.agenda))
        case 'agenda_set': {
          const rows = this.world.agenda.rows
          const i = rows.findIndex(x => x.key === cmd.arg)
          if (i < 0) return ko('agenda row changed')
          const row = rows[i]
          const nu = cmd.action === 'done' ? { ...row, state: 'fatto' }
            : cmd.action === 'snooze' ? (/^\d{4}-\d{2}-\d{2}$/.test(cmd.until ?? '') ? { ...row, state: 'sospeso', until: cmd.until } : null)
            : cmd.action === 'remove' ? { ...row, state: 'scartato' }
            : cmd.action === 'pass' ? (cmd.blocks === 'claude' || cmd.blocks === 'you' ? { ...row, blocks: cmd.blocks } : null)
            : undefined
          if (nu === undefined) return ko(`bad agenda action: ${cmd.action}`)
          if (nu === null) return ko(cmd.action === 'snooze' ? `bad until date: ${cmd.until}` : `bad blocks: ${cmd.blocks}`)
          const key = `d${++this.agendaSeq}`
          this.world.agenda = { ...this.world.agenda, rows: rows.map((x, k) => (k === i ? { ...nu, key } : x)) }
          return ok(JSON.stringify({ key }))
        }
        // Contratto 1.69: i testi del relay; nella demo la modalità cambia subito nello stato.
        case 'permission_mode':
          if (!ses || ses.state === 'gone') return ko(`no session ${cmd.session}`)
          if (!MODES.has(cmd.arg ?? '')) return ko(`unknown permission mode: ${cmd.arg}`)
          if (cmd.arg === 'bypassPermissions' && !ses.permission_bypass) return ko(`${ses.name}: bypassPermissions is not in this session's Shift+Tab cycle, left on ${ses.permission_mode ?? 'default'}`)
          this.replace({ ...ses, permission_mode: cmd.arg })
          return ok(`${ses.name}: permissions now ${cmd.arg}`)
        // Contratto 1.176 (app-preferiti-12-12): come il relay, idempotente; fuori dalle cartelle della demo rifiutato.
        case 'fav_add': {
          const path = (cmd.arg ?? '').replace(/\/+$/, '')
          if (!path.startsWith('/home/demo/workspaces/')) return ko(`${path} is outside the workspace`)
          const favs = s.favorites ?? []
          if (favs.some(f => f.path === path)) return ok(`${path} already in favourites`)
          const name = path.split('/').pop() ?? path
          const live = s.sessions.find(x => x.state !== 'gone' && path.endsWith(`/${x.project}`))
          const children = cmd.group ? s.projects.filter(p => p.path.startsWith(`${path}/`)).map(p => ({ path: p.path, name: p.name, open: false, session: null })) : null
          this.set({ ...s, ts: t, favorites: [...favs, { path, name, group: !!cmd.group, open: !!live, session: live?.name ?? null, ...(children ? { children } : {}) }] })
          return ok(`added ${path} to favourites`)
        }
        // Contratto 1.177 (app-ospite-12-12): come il relay (gemello di FakeTransport); il QR della demo è un invito che nessun PC conferma.
        case 'share_create': {
          const name = (cmd.text ?? '').trim(), folder = (cmd.arg ?? '').replace(/\/+$/, '')
          if (!name) return ko('share_create: manca il nome')
          if (!folder.startsWith('/home/demo/workspaces/')) return ko(`${folder} is outside the workspace`)
          if (this.shares.some(x => x.name === name)) return ko(`c'è già un accesso di nome ${name}`)
          const settings = { ...defaultShareSettings(), ...(cmd.settings ?? {}) } as ShareSettings
          this.shares = [...this.shares, { name, folder, since: t, last_used: null, week_pct: null, settings, devices: [], invite_open: true }]
          const g = 'RGVtb0d1ZXN0RGVtbzAwMQ'
          const qr = { v: 1, i: 'RGVtb0ludml0b0RlbW8wMQ', c: 'j0DFrbaPJWJK5bIU6nZ6bslNgp09e14a0bpvPiE4KF8=', h: 'demo', e: t + 600, m: 'guest', g, f: { k: 'demo', p: 'demo', a: '1:1:android:1', d: 'https://demo.invalid', t: `g-${g}` } }
          return ok(JSON.stringify({ invite: { qr, expires_at: t + 600 } }))
        }
        case 'shares': return ok(JSON.stringify(this.shares))
        case 'share_set': {
          const e = this.shares.find(x => x.name === cmd.text)
          if (!e) return ko(`nessun accesso di nome ${cmd.text}`)
          this.shares = this.shares.map(x => x === e ? { ...x, settings: { ...x.settings, ...(cmd.settings ?? {}) } as ShareSettings } : x)
          return ok(`impostazioni di ${e.name} aggiornate`)
        }
        case 'share_revoke': {
          const e = this.shares.find(x => x.name === cmd.text)
          if (!e) return ko(`nessun accesso di nome ${cmd.text}`)
          this.shares = this.shares.filter(x => x !== e)
          return ok(`accesso di ${e.name} tolto: la sua app non legge più niente`)
        }
        case 'conversations': return ok('[]')
        case 'fav_remove': {
          const path = (cmd.arg ?? '').replace(/\/+$/, '')
          this.set({ ...s, ts: t, favorites: (s.favorites ?? []).filter(f => f.path !== path) })
          return ok(`removed ${path} from favourites`)
        }
        // Contratto 1.64: la cartella si crea al secondo tocco, con `confirm`; nella demo nasce anche la sessione.
        case 'project_new': {
          const name = cmd.text ?? ''
          const path = `${(cmd.arg ?? '').replace(/\/+$/, '')}/${name}`
          if (!VALID_NAME.test(name)) return ko(`bad project name: ${name} (letters, digits, . _ -, at most 64)`)
          if (!cmd.confirm) return ko(`confirm: create ${path}`)
          this.set({ ...s, ts: t, projects: [...s.projects, { path, name, account: 'personal', last_used: t }],
            sessions: [...s.sessions, { id: `demo-${name}`, name, account: 'personal', account_kind: 'personal', project: `personal/${name}`, state: 'busy', since: t, turn_started: t, tool: 'Bash', tool_note: cmd.prompt ?? null, context: 2 }] })
          return ok(`created ${path} and launched it (personal)`, { session: name })
        }
        // Contratto 1.58: le tre strade dopo una quota finita, con i testi del relay.
        case 'quota_route': {
          const name = cmd.session ?? '', arg = cmd.arg ?? ''
          if (!s.sessions.some(x => x.name === name)) return ko(`${name} is not running`)
          if (arg === 'other_account') return ok(`${name}-2 continues on work from the handoff`, { session: `${name}-2` })
          if (arg === 'at_reset') return ok(`${name} resumes by itself at 18:00, when the quota resets`)
          if (arg.startsWith('pass:')) { const to = arg.slice(5); return s.sessions.some(x => x.name === to) ? ok(`passed to ${to} with the handoff`) : ko(`${to} is not running`) }
          return ko(`quota_route ${arg}: expected other_account, at_reset or pass:<session>`)
        }
        // Contratto 1.72 (FakeTransport): la sessione con `changes` nello stato (storefront) ha le modifiche della fixture del
        // contratto, le altre sono pulite; `file=` dà quel file solo, coi suoi conteggi.
        case 'changes': {
          if (!ses) return ko(`no session ${cmd.session}`)
          const all: ChangesView = ses.changes ? { ...decodeChanges(changesRaw), at: t }
            : { source: 'git', repo: `/home/demo/workspaces/${ses.project}`, base: 'f00ba47', files: [], totals: { files: 0, added: 0, removed: 0 }, cut: false, at: t }
          const file = cmd.arg?.startsWith('file=') ? cmd.arg.slice(5) : null
          if (file == null) return ok(JSON.stringify(all))
          const fs = all.files.filter(f => f.path === file)
          return ok(JSON.stringify({ ...all, files: fs, cut: false, totals: { files: fs.length, added: fs.reduce((n, f) => n + f.added, 0), removed: fs.reduce((n, f) => n + f.removed, 0) } }))
        }
        // Contratto 1.72: il passaggio intero di una voce; quello tagliato di blog ha la sua versione lunga nel mondo della demo.
        case 'diff': {
          const e = (this.world.transcripts[cmd.session ?? ''] ?? []).find(x => x.id === cmd.arg)
          if (!e) return ko(`no entry ${cmd.arg} in the transcript`)
          const d = this.world.fullDiffs[`${cmd.session}/${e.id}`] ?? e.diff
          return d ? ok(JSON.stringify(d)) : ko(`no diff for ${cmd.arg}`)
        }
        case 'screen': return ses ? ok(['⏺ Reading the checklist', 'Read(RELEASE.md)', 'Edit app/admin.py', 'Read app/seed.py'].join('\n')) : ko(`no session ${cmd.session}`)
        // app-root-approva-07-12, come FakeTransport.kt: la firma della demo è finta e si accetta; il comando «gira» tre secondi e finisce
        // con uscita 0, come lo racconterebbe il relay. La registrazione dà la sua finestra, prende la chiave e alla seconda lettura è
        // confermata, come se sullo Yoga avessero scritto «si».
        case 'root_approva': case 'root_rifiuta': {
          const r = (s.root ?? []).find(x => x.id === cmd.arg)
          if (!r) return { ...ko('approva-root: richiesta sconosciuta'), codice: 'sconosciuta' }
          if (r.stato !== 'in_attesa') return { ...ko('approva-root: già firmata, annullata o rifiutata'), codice: 'gia_usata' }
          if (r.scade <= t) return { ...ko('approva-root: la richiesta è scaduta'), codice: 'scaduta' }
          const put = (x: typeof r) => this.set({ ...this.st, ts: this.now(), root: (this.st.root ?? []).map(y => (y.id === x.id ? x : y)) })
          if (cmd.op === 'root_rifiuta') { put({ ...r, stato: 'rifiutata' }); return ok(`rifiutata: ${r.sessione} (${r.id.slice(0, 8)})`) }
          put({ ...r, stato: 'in_esecuzione', firmata: t, iniziata: t })
          setTimeout(() => {
            const x = (this.st.root ?? []).find(y => y.id === r.id)
            if (x?.stato === 'in_esecuzione') put({ ...x, stato: 'finita', exit: 0, durata_s: 3, troncato: false, coda: 'Lettura elenco dei pacchetti...\nI seguenti pacchetti NUOVI saranno installati:\n  fonts-noto-color-emoji\nConfigurazione di fonts-noto-color-emoji (2.047-0ubuntu1) ...\nElaborazione dei trigger per fontconfig (2.15.0-2ubuntu1) ...\n' })
          }, 3000)
          return ok(`approvata: ${r.sessione} (${r.id.slice(0, 8)}), in esecuzione`)
        }
        case 'root_reg_info': return ok('fatto', { risposta: { reg_id: 'abababababababababababababababab', nonce: 'ZGVtby1ub25jZS0zMi1ieXRlLWRlbGxhLWRlbW8tb2s', rp_id: 'supervisor.francescosorrentino.com', scade: t + 600 } })
        case 'root_registra': return cmd.spki ? ok('fatto', { risposta: { stato: 'da_confermare' } }) : { ...ko('approva-root: chiave mancante'), codice: 'registrazione_chiusa' }
        case 'root_reg_stato': { this.regReads += 1; return ok('fatto', { risposta: { stato: this.regReads >= 2 ? 'confermata' : 'da_confermare' } }) }
        default: return ko(`${cmd.op}: not available in demo`)
      }
    })()
    this.results.set(cmd.id, r)
    return r
  }
}
