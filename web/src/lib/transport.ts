// Il trasporto della web app, come l'interfaccia `Transport` dell'app Android. Strada locale (contratto 1.35): il relay
// serve la pagina e l'API su 127.0.0.1, JSON in chiaro con il token Bearer; le GET accettano anche `?t=`.

import { pageDevice } from './panelEmbed'
import { decodeState, type Cmd, type CmdOp, type CmdResult, type Event, type State, type Tail } from './contract'
import { toB64 } from './crypto'

/** `light`: il relay ha mandato una copia più leggera dell'originale (contratto 1.195). */
export type FileBlob = { data: Uint8Array; mime: string; name: string | null; light?: boolean }

export interface Transport {
  /** Contratto 1.195: su questa strada ogni byte passa da Firebase, conviene chiedere le PNG leggere. */
  readonly lean?: boolean
  fetchState(): Promise<State>
  /** Ogni cambiamento di stato; restituisce la funzione che chiude. */
  subscribe(onState: (s: State) => void, onDown?: () => void): () => void
  /** Eventi con ts > since, dal più recente. */
  fetchEvents(since?: number): Promise<Event[]>
  send(cmd: Cmd): Promise<CmdResult>
  /** app-tasti-riscontro-20-11 (comandi appesi): false = il comando è ancora in /cmd, true = il PC l'ha preso, null = non si sa. */
  taken?(id: string): Promise<boolean | null>
  /** L'esito in /result/<id>, anche dopo che `send` ha smesso di aspettarlo; null se non c'è. */
  peekResult?(id: string): Promise<CmdResult | null>
  share(id: string, mime: string, data: Uint8Array, name?: string | null): Promise<void>
  /** app-condividi-subito-30-11: `onProgress` da 0 a 1 mentre arrivano i pezzi, per l'avanzamento sul tasto toccato. */
  fetchFile(id: string, onProgress?: (p: number) => void): Promise<FileBlob | null>
  /** Contratto 1.59: le ultime voci da /tail; solo il trasporto remoto, il relay locale non lo serve. */
  fetchTail?(sessionId: string): Promise<Tail | null>
}

export class TransportError extends Error {
  constructor(readonly status: number, readonly reason: string) { super(`${status} ${reason}`) }
}

const RESULT_TIMEOUT_MS = 20_000
/** Un comando slash che apre un pannello ci mette più di 20 s, come sull'app Android. Anche l'op `done` (1.77): col PC
 * sotto carico il registro risponde in 14-23 s (dal vivo 23/10 14:00) e a 20 s la home restava a «fatto oggi 0». */
const SLASH_RESULT_TIMEOUT_MS = 60_000
/** Un file della chat: il relay lo prepara tutto, anche copiandolo da un altro host, prima di rispondere (10/10). Anche
 * `quota_route` (1.58): la sessione scrive il passaggio di consegne prima del lancio. */
const FILE_RESULT_TIMEOUT_MS = 180_000
/** Le pagine lette dal PC (app-pwa-decisioni-03-11): il 03/11 alle 12:46 `decisioni` è arrivato al relay 29,5 s dopo la partenza
 * ed eseguito in 0,1 s; a 20 s la PWA aveva già lasciato perdere e restava «In arrivo dal PC». */
// E le parole di un filmato (app-filma-28-12): fino a 20 s di lettura, più la fila.
// Anche i Monitoraggi (app-monitoraggi-attesa-10-11): il 10/11 `monitors` è rimasto in fila sul relay 23-51 s, e a 20 s la sezione spariva.
// E la risposta a una domanda MCP rimasta nel terminale (contratto 1.200): il relay la scrive campo per campo, fino a 20 s.
const PAGE_OPS: CmdOp[] = ['decisioni', 'prove', 'seguiti', 'prima_raccolta', 'results', 'works', 'works_all', 'agenda', 'monitors', 'monitor_refresh', 'conti', 'film_words', 'elicit']
export const resultTimeoutMs = (op: CmdOp) =>
  op === 'slash' || op === 'done' || PAGE_OPS.includes(op) ? SLASH_RESULT_TIMEOUT_MS : op === 'file' || op === 'report' || op === 'quota_route' ? FILE_RESULT_TIMEOUT_MS : RESULT_TIMEOUT_MS

export class LocalTransport implements Transport {
  constructor(
    private readonly base: string,
    private readonly token: string,
    private readonly http: typeof fetch = (...a) => fetch(...a),
    private readonly Source: typeof EventSource = globalThis.EventSource,
  ) {}

  private async call(path: string, init: RequestInit = {}, timeoutMs = RESULT_TIMEOUT_MS): Promise<Response> {
    const headers = new Headers(init.headers)
    if (this.token) headers.set('Authorization', `Bearer ${this.token}`)
    const r = await this.http(this.base + path, { ...init, headers, signal: AbortSignal.timeout(timeoutMs) })
    if (!r.ok) {
      const reason = await r.json().then(j => String(j?.error ?? ''), () => '')
      throw new TransportError(r.status, reason)
    }
    return r
  }

  private post(path: string, body: unknown, timeoutMs?: number) {
    return this.call(path, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }, timeoutMs)
  }

  async fetchState() { return decodeState(await (await this.call('/api/state')).text()) }

  async fetchEvents(since = 0): Promise<Event[]> { return (await this.call(`/api/events?since=${since}`)).json() }

  async send(cmd: Cmd): Promise<CmdResult> { return (await this.post('/api/cmd', cmd, resultTimeoutMs(cmd.op))).json() }
  /** Il relay locale prende il comando nella stessa richiesta: preso, sempre. */
  async taken(): Promise<boolean | null> { return true }

  async share(id: string, mime: string, data: Uint8Array, name?: string | null) {
    const body: Record<string, string> = { mime, data: toB64(data as Uint8Array<ArrayBuffer>) }
    if (name) body.name = name
    await this.post(`/api/share/${encodeURIComponent(id)}`, body)
  }

  async fetchFile(id: string, onProgress?: (p: number) => void): Promise<FileBlob | null> {
    try {
      const r = await this.call(`/api/file/${encodeURIComponent(id)}`)
      onProgress?.(1)
      const cd = r.headers.get('Content-Disposition') ?? ''
      const star = /filename\*=UTF-8''([^;]+)/i.exec(cd)
      return { data: new Uint8Array(await r.arrayBuffer()), mime: r.headers.get('Content-Type') ?? 'application/octet-stream', name: star ? decodeURIComponent(star[1]) : null }
    } catch (e) {
      if (e instanceof TransportError && e.status === 404) return null
      throw e
    }
  }

  /** SSE: `event: state` con lo stato intero all'apertura e a ogni push; EventSource si riconnette da sé. */
  subscribe(onState: (s: State) => void, onDown?: () => void): () => void {
    const es = new this.Source(`${this.base}/api/stream?t=${encodeURIComponent(this.token)}`)
    es.addEventListener('state', (m: MessageEvent) => { try { onState(decodeState(m.data)) } catch { /* uno stato rotto si salta */ } })
    es.onerror = () => onDown?.()
    return () => es.close()
  }
}

type Store = { get(k: string): string | null | undefined; set(k: string, v: string): void }
const TOKEN = 'cm.token'

/**
 * La strada locale vale solo sulla pagina servita dal relay (127.0.0.1 o localhost, non il server di Vite).
 * Il token arriva una volta nell'URL di `claude-master relay web`, si ricorda e si toglie dall'indirizzo (`clean`).
 */
export function localAccess(url: URL, store: Store): { base: string; token: string; clean: string | null } | null {
  if (url.hostname !== '127.0.0.1' && url.hostname !== 'localhost') return null
  const fromUrl = url.searchParams.get('t')
  if (fromUrl) store.set(TOKEN, fromUrl)
  const token = fromUrl ?? store.get(TOKEN)
  if (!token) return null
  let clean: string | null = null
  if (fromUrl) {
    const q = new URLSearchParams(url.search)
    q.delete('t')
    clean = url.pathname + (q.size ? `?${q}` : '') + url.hash
  }
  return { base: url.origin, token, clean }
}

// Contratto 1.37: anche approve e decision dicono da dove arrivano. Contratto 1.163: anche standby, che il relay senza device rifiuta.
// 19/12: anche silence, conti_azione e le feedback_* (_touch_refused nel relay): senza device «Dai per risolto se tace» non partiva mai.
const DEVICE_OPS = new Set<CmdOp>(['prompt', 'resume', 'launch', 'report', 'approve', 'decision', 'prova', 'decisione', 'prima_raccolta_azione', 'seguiti_azione', 'feedback_app', 'standby', 'silence', 'conti_azione', 'feedback_consent', 'feedback_send', 'feedback_text'])

/**
 * Un comando nuovo dalla web app: `by` = "web" come mette il relay di default, "pc" dal pannello del desktop. `question` (contratto 1.52): per `answer` e
 * `allow_all`, l'id della domanda aperta al tocco; il relay non preme tasti se nel frattempo ne è arrivata un'altra.
 */
export function newCmd(op: CmdOp, session: string | null, arg?: string | null, text?: string, question?: string, extra?: { product?: string; key?: string; value?: string; result?: 'ok' | 'ko'; hours?: number; reason?: string; also?: string[]; kind?: string; since?: number; choice?: string; sid?: string; action?: string; content?: Record<string, string | number | boolean>; pos_s?: number; when?: 'now' | 'after' | 'force'; save?: boolean; tech?: Record<string, string>; share?: string; hash?: string; project?: string; device?: string; on?: boolean; group?: boolean; settings?: Record<string, unknown> }): Cmd {
  const c: Cmd = { id: crypto.randomUUID(), op, session, arg: arg ?? null, issued: Math.round(Date.now() / 1000), by: pageDevice() }
  if (text !== undefined) c.text = text
  // Contratto 1.34: il file della chat a pezzi da 1 MB fino a 25 MB, come il telefono (Repo.file); senza, il relay rifiuta
  // ogni file oltre il nodo unico (Franz, 24/10 18:27: Scarica e Condividi su un PDF di 4 MB, «too large»).
  if (op === 'file') c.parts = true
  // Contratto 1.80, `attention_done`: il kind della voce e, per un turn_blocking, il suo since.
  if (extra?.result !== undefined) c.result = extra.result
  if (extra?.group !== undefined) c.group = extra.group
  if (extra?.settings !== undefined) c.settings = extra.settings
  if (extra?.hours !== undefined) c.hours = extra.hours
  if (extra?.reason !== undefined) c.reason = extra.reason
  if (extra?.also !== undefined) c.also = extra.also
  if (extra?.kind !== undefined) c.kind = extra.kind
  if (extra?.since !== undefined) c.since = extra.since
  // Contratto 1.81, `approve`: l'opzione scelta.
  if (extra?.choice !== undefined) c.choice = extra.choice
  // Contratto 1.82, `transcript`: la conversazione chiusa da leggere.
  if (extra?.sid !== undefined) c.sid = extra.sid
  // Contratto 1.83, `elicit`: accept | decline | cancel e le risposte del modulo.
  if (extra?.action !== undefined) c.action = extra.action
  // Contratto 1.163: «Riprendi» di un compito in stand by (`on` false); «Stand by» arriva già col suo `on` dai tasti del relay.
  if (extra?.on !== undefined) c.on = extra.on
  if (extra?.when !== undefined) c.when = extra.when
  if (extra?.save !== undefined) c.save = extra.save
  // Contratto 1.121, `feedback_app`.
  if (extra?.tech !== undefined) c.tech = extra.tech
  if (extra?.share !== undefined) { c.share = extra.share; c.screenshot_ok = true }
  if (extra?.hash !== undefined) c.hash = extra.hash
  if (extra?.value !== undefined) c.value = extra.value
  if (extra?.product !== undefined) c.product = extra.product
  // Contratto 1.103, `conti` e `conti_azione`: il progetto del cliente e da dove parte la richiesta della bozza.
  if (extra?.project !== undefined) c.project = extra.project
  if (extra?.device !== undefined) c.device = extra.device
  if (extra?.key !== undefined) c.key = extra.key
  if (extra?.content !== undefined) c.content = extra.content
  // Contratto 1.106, `result_note`: il secondo del video.
  if (extra?.pos_s !== undefined) c.pos_s = extra.pos_s
  if (question !== undefined && (op === 'answer' || op === 'allow_all')) c.question = question
  // Contratto 1.36: il relay scrive «via web app» e la trascrizione dà origin "web"; dal pannello del desktop (1.183) «dal PC» e "panel".
  if (DEVICE_OPS.has(op)) c.device = pageDevice()
  return c
}
