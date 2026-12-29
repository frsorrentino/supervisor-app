// La strada remota (fase 3 del piano web): lo stesso bus RTDB del telefono, con le buste AES-GCM della chiave del relay,
// come FirebaseTransport.kt del core Android. Dalla web app si usa quando la pagina non è quella servita dal relay.

import { BusError, type Bus, type SseEvent } from './bus'
import { decodeState, tailKey, type Cmd, type CmdResult, type Event, type State, type Tail } from './contract'
import { fromB64, openBlob, openBlobBytes, sealBlob, sealBytes, toB64, toHex } from './crypto'
import { resultTimeoutMs, TransportError, type FileBlob, type Transport } from './transport'

/** Quanto la scheda resta nascosta prima che lo stream dello stato si fermi: un cambio di scheda veloce non lo tocca. */
export const HIDDEN_PAUSE_MS = 60_000

type Bytes = Uint8Array<ArrayBuffer>
type Limits = NonNullable<State['share']>
type Opts = {
  key: Bytes
  uid: string
  pollMs?: number
  timeoutMs?: (op: Cmd['op']) => number
  backoffMs?: number[]
  /**
   * Contratto 1.195 (app-firebase-leggero-28-12): risposte, stato e chat compressi. Falso per un ospite: nel suo canale non vale.
   */
  compact?: boolean
  /** Adesso, in secondi. */
  now?: () => number
  /** 1 MiB come sul telefono (contratto 1.48: consigliato, non obbligatorio). */
  partBytes?: number
}

const PART_BYTES = 1_048_576
const MAX_PARTS = 50
/** I nodi compressi stanno sotto /tail, che i dispositivi leggono già: nessuna regola nuova del database. */
const Z = 'tail/~z/'
/** Uno stato compresso fermo da più di così può essere rimasto da un relay tornato indietro: vale quello intero. */
const Z_OLD_S = 600
const BACKOFF_MS = [1000, 2000, 5000, 15000, 30000]

const isBlob = (v: unknown): v is { v: unknown; enc: string } => !!v && typeof v === 'object' && 'enc' in v
const sha256 = async (b: Bytes) => toHex(new Uint8Array(await crypto.subtle.digest('SHA-256', b)))

export class RemoteTransport implements Transport {
  /** I limiti di `state.share` dell'ultimo stato letto: decidono pezzi o nodo unico. */
  limits: Limits | null = null
  private readonly o: Required<Opts>

  constructor(private readonly bus: Bus, o: Opts) {
    this.o = { pollMs: 1000, timeoutMs: resultTimeoutMs, backoffMs: BACKOFF_MS, partBytes: PART_BYTES, compact: true, now: () => Date.now() / 1000, ...o }
  }

  get lean() { return this.o.compact }

  private open = async (doc: unknown) => {
    try { return await openBlob(JSON.stringify(doc), this.o.key) } catch { throw new TransportError(0, 'cannot decrypt') }
  }
  private seal = async (plain: string) => JSON.parse(await sealBlob(plain, this.o.key))

  private decodeState(plain: string) {
    const s = decodeState(plain)
    this.limits = s.share ?? null
    return s
  }

  /** Contratto 1.20: «ho ricevuto», con l'ora del server; mai d'ostacolo alla lettura. */
  private markSeen() { this.bus.put(`seen/${this.o.uid}`, { '.sv': 'timestamp' }).catch(() => {}) }

  /** Il bus rifiuta questo browser (dispositivo revocato, token non più valido)? La rete giù non è un rifiuto. */
  async denied(): Promise<boolean> {
    try { await this.bus.get('state'); return false } catch (e) { return e instanceof BusError && [400, 401, 403].includes(e.status) }
  }

  /** Lo stato compresso, o null se non c'è, è fermo o non si apre: allora si legge quello intero. */
  private async compactState(doc: unknown): Promise<string | null> {
    if (!isBlob(doc)) return null
    try {
      const plain = await this.open(doc)
      return this.o.now() - (JSON.parse(plain) as State).ts <= Z_OLD_S ? plain : null
    } catch { return null }
  }

  async fetchState(): Promise<State> {
    const z = this.o.compact ? await this.compactState(await this.bus.get(`${Z}state`).catch(() => null)) : null
    if (z != null) { const s = this.decodeState(z); this.markSeen(); return s }
    const doc = await this.bus.get('state')
    if (!doc) throw new TransportError(0, 'no state on the bus')
    const s = this.decodeState(await this.open(doc))
    this.markSeen()
    return s
  }

  /**
   * Lo stream di /state, riaperto con un token fresco dopo `auth_revoked`, `cancel`, un errore o il silenzio, con
   * l'attesa 1-2-5-15-30 s che riparte dal primo stato ricevuto.
   */
  subscribe(onState: (s: State) => void, onDown?: () => void): () => void {
    let stopped = false
    let attempt = 0
    let close = () => {}
    let timer: ReturnType<typeof setTimeout> | undefined
    let marked = false
    // Uno stream solo per volta: prima quello compresso; se non dà uno stato di adesso si chiude e si ascolta /state.
    let compact = this.o.compact, first = true
    const plainNow = () => { if (stopped) return; close(); compact = false; start() }
    const reopen = () => {
      if (stopped) return
      close()
      onDown?.()
      // Caduto prima di dare qualcosa: il giro dopo prova l'altro.
      compact = this.o.compact && !(compact && first)
      const base = this.o.backoffMs[Math.min(attempt++, this.o.backoffMs.length - 1)]
      timer = setTimeout(start, base + base * (Math.random() - 0.5) * 0.4)
    }
    const on = (e: SseEvent) => {
      if (e.event === 'auth_revoked' || e.event === 'cancel') { reopen(); return }
      if (e.event !== 'put' && e.event !== 'patch') return
      let m: { path?: string; data?: unknown }
      try { m = JSON.parse(e.data) } catch { return }
      if (m.path !== '/') return
      const opening = compact && first
      if (!isBlob(m.data)) { if (opening) plainNow(); return }
      const mine = round
      ;(opening ? this.compactState(m.data) : this.open(m.data)).then(plain => {
        if (stopped || mine !== round) return
        if (plain == null) { plainNow(); return }
        first = false
        const s = this.decodeState(plain)
        attempt = 0
        if (!marked) { marked = true; this.markSeen() }
        onState(s)
      }, () => { /* uno stato che non si apre si salta */ })
    }
    let round = 0
    const start = () => { if (stopped) return; round++; first = true; close = this.bus.stream(compact ? `${Z}state` : 'state', {}, on, reopen) }
    start()
    // Con la scheda nascosta da più di HIDDEN_PAUSE_MS lo stream si chiude, senza dirlo come una caduta; al ritorno riparte e Firebase
    // manda subito lo stato di adesso (app-letture-leggere-11-11: 26 KB a ogni stato anche con la scheda dietro). Le notifiche
    // arrivano dal service worker, non da qui.
    let paused = false, pauseT: ReturnType<typeof setTimeout> | undefined
    const vis = () => {
      if (stopped) return
      if (document.hidden) {
        clearTimeout(pauseT)
        pauseT = setTimeout(() => { if (document.hidden && !stopped && !paused) { paused = true; clearTimeout(timer); close(); close = () => {} } }, HIDDEN_PAUSE_MS)
      } else {
        clearTimeout(pauseT)
        if (paused) { paused = false; attempt = 0; compact = this.o.compact; start() }
      }
    }
    if (typeof document !== 'undefined') document.addEventListener('visibilitychange', vis)
    return () => { stopped = true; clearTimeout(timer); clearTimeout(pauseT); if (typeof document !== 'undefined') document.removeEventListener('visibilitychange', vis); close() }
  }

  /** Gli ultimi 200 del bus, come il telefono; qui solo quelli dopo `since`, dal più recente. */
  /** Contratto 1.59: le ultime voci di una sessione viva, dal bus senza passare dal relay; null se il nodo non c'è. */
  async fetchTail(sessionId: string): Promise<Tail | null> {
    for (const path of [...(this.o.compact ? [Z] : []), 'tail/']) {
      const doc = await this.bus.get(path + tailKey(sessionId)).catch(() => null)
      if (isBlob(doc)) try { return JSON.parse(await this.open(doc)) as Tail } catch { /* si prova quella intera */ }
    }
    return null
  }

  /**
   * L'ultima chiave del bus già letta (app-letture-leggere-11-11): dopo la prima volta si chiedono solo le voci da lì in poi
   * (`startAt` sulla chiave, che col bus cresce nel tempo) e quella già vista si scarta. Prima, a ogni stato, i 200 ultimi (82 KB).
   */
  private eventsKey: string | null = null
  async fetchEvents(since = 0): Promise<Event[]> {
    const from = since > 0 ? this.eventsKey : null
    const all = await this.bus.get('events', from ? { orderBy: '"$key"', startAt: JSON.stringify(from), limitToLast: '200' } : { orderBy: '"$key"', limitToLast: '200' }) as Record<string, unknown> | null
    const out: Event[] = []
    for (const [key, doc] of Object.entries(all ?? {})) {
      if (this.eventsKey == null || key > this.eventsKey) this.eventsKey = key
      if (key === from || !isBlob(doc)) continue
      try {
        const e = JSON.parse(await this.open(doc)) as Event
        if (e.ts > since) out.push(e)
      } catch { /* una voce rotta si salta */ }
    }
    return out.sort((a, b) => b.ts - a.ts)
  }

  async taken(id: string): Promise<boolean | null> { try { return (await this.bus.get(`cmd/${id}`)) == null } catch { return null } }
  async peekResult(id: string): Promise<CmdResult | null> {
    try { const doc = await this.bus.get(`result/${id}`); return doc ? JSON.parse(await this.open(doc)) as CmdResult : null } catch { return null }
  }

  async send(cmd: Cmd): Promise<CmdResult> {
    // Contratto 1.89: l'uid dell'abbinamento in ogni comando, per l'ultimo segno di vita del browser.
    await this.bus.put(`cmd/${cmd.id}`, await this.seal(JSON.stringify({ ...cmd, uid: cmd.uid ?? this.o.uid, ...(this.o.compact ? { z: 1 } : {}) })))
    const deadline = Date.now() + this.o.timeoutMs(cmd.op)
    while (Date.now() <= deadline) {
      const doc = await this.bus.get(`result/${cmd.id}`).catch(() => null)
      if (doc) return JSON.parse(await this.open(doc)) as CmdResult
      await new Promise(r => setTimeout(r, this.o.pollMs))
    }
    throw new TransportError(0, 'timeout')
  }

  /** Fase 4 del piano web: l'iscrizione web push del browser, cifrata, in /push/<uid>; null la toglie. */
  async savePush(doc: { endpoint: string; p256dh: string; auth: string } | null) {
    if (doc) await this.bus.put(`push/${this.o.uid}`, await this.seal(JSON.stringify(doc)))
    else await this.bus.del(`push/${this.o.uid}`)
  }

  /** Contratto 1.48: con `parts` i pezzi da 1 MiB e per ultimo il manifesto; altrimenti il nodo unico {mime, data, name}. */
  async share(id: string, mime: string, data: Uint8Array, name?: string | null) {
    const bytes = data as Bytes
    const l = this.limits
    if (l?.parts && l.max_parts_bytes) {
      const n = Math.max(1, Math.ceil(bytes.length / this.o.partBytes))
      if (bytes.length > l.max_parts_bytes || n > MAX_PARTS) throw new TransportError(413, `too large: ${bytes.length}`)
      for (let i = 0; i < n; i++) {
        const part = bytes.slice(i * this.o.partBytes, (i + 1) * this.o.partBytes)
        await this.bus.put(`share/${id}/parts/${i}`, JSON.parse(await sealBytes(part, this.o.key)))
      }
      const meta = { n, size: bytes.length, sha256: await sha256(bytes), mime, name: name ?? null }
      await this.bus.put(`share/${id}/meta`, await this.seal(JSON.stringify(meta)))
      return
    }
    const plain: Record<string, string> = { mime, data: toB64(bytes) }
    if (name) plain.name = name
    const doc = await this.seal(JSON.stringify(plain))
    if (l?.max_bytes && doc.enc.length > l.max_bytes) throw new TransportError(413, `too large: ${doc.enc.length}`)
    await this.bus.put(`share/${id}`, doc)
  }

  /** Contratto 1.34: i pezzi in ordine con il controllo di misura e sha256, o il nodo unico; letto, si cancella. */
  async fetchFile(id: string, onProgress?: (p: number) => void): Promise<FileBlob | null> {
    const metaDoc = await this.bus.get(`file/${id}/meta`)
    if (metaDoc) {
      try {
        const meta = JSON.parse(await this.open(metaDoc)) as { n: number; size: number; sha256: string; mime: string; name?: string | null; original?: object | null }
        const out = new Uint8Array(meta.size)
        let at = 0
        for (let k = 0; k < meta.n; k++) {
          const doc = await this.bus.get(`file/${id}/parts/${k}`)
          if (!doc) throw new TransportError(0, `file ${id}: part ${k} missing`)
          let part: Bytes
          try { part = await openBlobBytes(JSON.stringify(doc), this.o.key) } catch { throw new TransportError(0, 'cannot decrypt') }
          if (at + part.length > meta.size) throw new TransportError(0, `file ${id}: size mismatch`)
          out.set(part, at)
          at += part.length
          onProgress?.((k + 1) / meta.n)
        }
        if (at !== meta.size || await sha256(out) !== meta.sha256) throw new TransportError(0, `file ${id}: size or sha256 mismatch`)
        return { data: out, mime: meta.mime, name: meta.name ?? null, ...(meta.original ? { light: true } : {}) }
      } finally { await this.bus.del(`file/${id}`).catch(() => {}) }
    }
    const doc = await this.bus.get(`file/${id}`)
    if (!doc) return null
    const plain = JSON.parse(await this.open(doc)) as { mime: string; data: string; name?: string; original?: object | null }
    await this.bus.del(`file/${id}`).catch(() => {})
    onProgress?.(1)
    return { data: fromB64(plain.data), mime: plain.mime, name: plain.name ?? null, ...(plain.original ? { light: true } : {}) }
  }
}
