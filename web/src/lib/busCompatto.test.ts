import { describe, expect, it, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { MemoryBus, type SseEvent } from './bus'
import { fromHex, openBlob, sealBlob } from './crypto'
import { RemoteTransport } from './remote'
import { GuestBus } from './busRoute'
import { originalKey, seenKey, wantsLight } from './fileLeggeri'
import { FileStore } from './fileStore'
import { LightTransport } from './lightReads'
import type { Cmd } from './contract'

// app-firebase-leggero-28-12 (contratto 1.195): risposte, stato e chat compressi. Il campione è quello del relay, con la sua chiave.
const read = (n: string) => readFileSync(new URL(`../../../contract/${n}`, import.meta.url), 'utf8')
const sample = JSON.parse(read('bus-compressed-sample.json'))
const KEY = fromHex(sample.key)
const Z = 'tail/~z/state'
const plainState = JSON.stringify({ ...JSON.parse(read('state-2-idle.json')), host: 'intero' })
const env = async (plain: string) => JSON.parse(await sealBlob(plain, KEY))
/** Una busta compressa come la scrive il relay, per i contenuti che il campione non ha. */
async function zipped(plain: string, more: object = {}) {
  const { sealBytes } = await import('./crypto')
  const z = new Uint8Array(await new Response(new Blob([plain]).stream().pipeThrough(new CompressionStream('deflate'))).arrayBuffer())
  return { ...JSON.parse(await sealBytes(z, KEY)), z: 1, ...more }
}
const TS = JSON.parse(plainState).ts as number

class StreamBus extends MemoryBus {
  readonly asked: string[] = []
  streams: { path: string; on: (e: SseEvent) => void; down: (w: string) => void; open: boolean }[] = []
  async get(path: string) { this.asked.push(path); return super.get(path) }
  stream(path: string, _q: Record<string, string>, on: (e: SseEvent) => void, down: (w: string) => void) {
    const s = { path, on, down, open: true }
    this.streams.push(s)
    return () => { s.open = false }
  }
}
const put = (data: unknown) => ({ event: 'put', data: JSON.stringify({ path: '/', data }) })
const make = (bus: MemoryBus | GuestBus, o: Partial<ConstructorParameters<typeof RemoteTransport>[1]> = {}) =>
  new RemoteTransport(bus, { key: KEY, uid: 'webUid', pollMs: 1, backoffMs: [1], now: () => TS + 5, ...o })

describe('la busta compressa', () => {
  it('si apre il campione del relay, risposta e stato', async () => {
    for (const x of [sample.result, sample.state]) expect(JSON.parse(await openBlob(JSON.stringify(x.doc), KEY))).toEqual(x.plain)
  })
  it('senza z non è compressa, anche se era stata chiesta', async () => {
    expect(await openBlob(await sealBlob('{"a":1}', KEY), KEY)).toBe('{"a":1}')
  })
  it('una busta che dice z ma non si decomprime è un errore, non un testo a metà', async () => {
    await expect(openBlob(JSON.stringify({ ...(await env('{"a":1}')), z: 1 }), KEY)).rejects.toThrow()
  })
})

describe('comandi', () => {
  it('ogni comando chiede la risposta compressa, e la legge', async () => {
    const cmd = { ...sample.cmd, z: undefined, issued: 1, by: 'web', device: 'web' } as unknown as Cmd
    const bus = new MemoryBus({})
    let sent: { z?: number } = {}
    bus.onPut = async (path, v) => { if (!path.startsWith('cmd/')) return; sent = JSON.parse(await openBlob(JSON.stringify(v), KEY)); bus.data[`result/${cmd.id}`] = sample.result.doc }
    const r = await make(bus).send(cmd)
    expect(sent.z).toBe(1)
    expect(r.text).toBe(sample.result.plain.text)
  })
  it('un ospite non la chiede: nel suo canale non vale', async () => {
    const inner = new MemoryBus({})
    let sent: object = {}
    inner.onPut = async (path, v) => { if (!path.startsWith('gcmd/')) return; sent = JSON.parse(await openBlob(JSON.stringify(v), KEY)); inner.data['g/g1/result/c'] = await env('{"id":"c","ok":true,"text":"ok","at":1}') }
    await make(new GuestBus(inner, 'g1'), { compact: false }).send({ id: 'c', op: 'prompt', session: 's', arg: 'x', issued: 1, by: 'web' } as Cmd)
    expect(sent).not.toHaveProperty('z')
  })
})

describe('stato', () => {
  it('si legge quello compresso, e quello intero non si scarica', async () => {
    const bus = new StreamBus({ [Z]: await zipped(plainState.replace('intero', 'compresso')), state: await env(plainState) })
    expect((await make(bus).fetchState()).host).toBe('compresso')
    expect(bus.asked).toEqual([Z])
  })
  it('se manca, si legge quello intero', async () => {
    expect((await make(new StreamBus({ state: await env(plainState) })).fetchState()).host).toBe('intero')
  })
  it('se è fermo da più di dieci minuti (un relay tornato indietro) vale quello intero', async () => {
    const bus = new StreamBus({ [Z]: await zipped(plainState.replace('intero', 'fermo')), state: await env(plainState) })
    expect((await make(bus, { now: () => TS + 601 }).fetchState()).host).toBe('intero')
  })
  it('lo stream ascolta quello compresso, uno solo alla volta', async () => {
    const bus = new StreamBus({}), got: string[] = []
    const stop = make(bus).subscribe(s => got.push(s.host))
    expect(bus.streams.map(s => s.path)).toEqual([Z])
    bus.streams[0].on(put(await zipped(plainState.replace('intero', 'compresso'))))
    await vi.waitFor(() => expect(got).toEqual(['compresso']))
    expect(bus.streams.length).toBe(1)
    stop()
  })
  it('se non c’è passa a /state senza dirlo come una caduta, e chiude il primo', async () => {
    const bus = new StreamBus({}), got: string[] = []
    const stop = make(bus).subscribe(s => got.push(s.host), () => got.push('caduta'))
    bus.streams[0].on(put(null))
    await vi.waitFor(() => expect(bus.streams.map(s => [s.path, s.open])).toEqual([[Z, false], ['state', true]]))
    bus.streams[1].on(put(await env(plainState)))
    await vi.waitFor(() => expect(got).toEqual(['intero']))
    stop()
  })
  it('se il primo è fermo da tempo passa a /state', async () => {
    const bus = new StreamBus({}), got: string[] = []
    const stop = make(bus, { now: () => TS + 601 }).subscribe(s => got.push(s.host))
    bus.streams[0].on(put(await zipped(plainState)))
    await vi.waitFor(() => expect(bus.streams.map(s => [s.path, s.open])).toEqual([[Z, false], ['state', true]]))
    expect(got).toEqual([])
    stop()
  })
  it('un ospite ascolta solo /state', () => {
    const bus = new StreamBus({})
    make(bus, { compact: false }).subscribe(() => {})()
    expect(bus.streams.map(s => s.path)).toEqual(['state'])
  })
})

describe('chat fresca', () => {
  const tail = (who: string) => JSON.stringify({ v: 1, id: 'S-1', name: who, entries: [] })
  it('quella compressa, e se manca quella intera', async () => {
    const due = new StreamBus({ 'tail/~z/S-1': await zipped(tail('compressa')), 'tail/S-1': await env(tail('intera')) })
    expect((await make(due).fetchTail('S-1') as unknown as { name: string }).name).toBe('compressa')
    expect(due.asked).toEqual(['tail/~z/S-1'])
    expect((await make(new StreamBus({ 'tail/S-1': await env(tail('intera')) })).fetchTail('S-1') as unknown as { name: string }).name).toBe('intera')
  })
})

describe('immagini leggere', () => {
  const f = (o: object = {}) => ({ blob: new Blob(['x']), name: 'shot.png', mime: 'image/png', ...o })
  const K = 'atlas\n/w/shot.png\u0000size=9'
  it('il manifesto del relay dice che c’è un originale', async () => {
    const data = new TextEncoder().encode('webp')
    const { sealBytes, toHex } = await import('./crypto')
    const sha256 = toHex(new Uint8Array(await crypto.subtle.digest('SHA-256', data)))
    const meta = { ...sample.file_meta, n: 1, size: data.length, sha256 }
    const bus = new MemoryBus({ 'file/x/meta': await env(JSON.stringify(meta)), 'file/x/parts/0': JSON.parse(await sealBytes(data, KEY)) })
    expect(await make(bus).fetchFile('x')).toMatchObject({ mime: 'image/webp', name: 'shot.png', light: true })
  })
  it('si chiede leggera solo una PNG, solo sul bus di Firebase', () => {
    expect([wantsLight('/w/a.PNG', true), wantsLight('/w/a.png', false), wantsLight('/w/a.jpg', true)]).toEqual([true, false, false])
    expect(new LightTransport(make(new MemoryBus({}))).lean).toBe(true)
    expect(new LightTransport(make(new MemoryBus({}), { compact: false })).lean).toBe(false)
  })
  it('ciò che esce usa l’originale: quella leggera che si vede non basta', async () => {
    const st = new FileStore()
    await st.get(K, async () => f({ mime: 'image/webp', light: true }))
    expect(originalKey(st, K, '/w/shot.png', true)).not.toBe(K)
    expect(st.peek(originalKey(st, K, '/w/shot.png', true))).toBeUndefined()
    await st.get(originalKey(st, K, '/w/shot.png', true), async () => f())
    expect(st.peek(originalKey(st, K, '/w/shot.png', true))?.mime).toBe('image/png')
    // Con l'originale già qui, anche chi guarda prende quello.
    expect(seenKey(st, 'altra\n/w/nuova.png\u0000size=1')).toBe('altra\n/w/nuova.png\u0000size=1')
  })
  it('una PNG che il PC non ha alleggerito è già l’originale', async () => {
    const st = new FileStore()
    await st.get(K, async () => f())
    expect(originalKey(st, K, '/w/shot.png', true)).toBe(K)
  })
  it('l’originale preso prima dell’anteprima vale anche per lei, e in un’altra sessione', async () => {
    const st = new FileStore()
    await st.get(originalKey(st, K, '/w/shot.png', true), async () => f())
    expect(st.peek(seenKey(st, K.replace('atlas', 'blog')))?.mime).toBe('image/png')
  })
  it('gli altri file e la strada di casa restano come oggi', () => {
    const st = new FileStore()
    expect(originalKey(st, 'a\n/w/a.pdf', '/w/a.pdf', true)).toBe('a\n/w/a.pdf')
    expect(originalKey(st, K, '/w/shot.png', false)).toBe(K)
  })
  it('la scheda prepara quello che si vede, i tasti l’originale: passarci sopra col mouse non scarica due copie', () => {
    const feed = readFileSync(new URL('./Feed.svelte', import.meta.url), 'utf8')
    const card = feed.split('\n').find(l => l.includes('class="fcard"'))!, btn = feed.split('\n').find(l => l.includes('data-testid="file-{a}"'))!
    expect(card).toContain("onpointerenter={() => onFile(f.path, 'ahead', key)}"); expect(card).not.toContain("'prepare'")
    expect(btn).toContain("onpointerenter={() => onFile(f.path, 'prepare', key)}")
    expect(feed.split('\n').find(l => l.includes('class="fgroup"'))).not.toContain('prepare')
  })
})
