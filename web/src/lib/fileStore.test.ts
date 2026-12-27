import { describe, expect, it, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { WAIT_LANE } from './scelta'
import type { Fetched } from './fileActions'
import { FileStore } from './fileStore'

const file: Fetched = { blob: new Blob(['ciao']), name: 'nota.txt', mime: 'text/plain' }
const key = (session: string) => `${session}\nnota.txt\u0000size=4`

// Franz, 16/10 15:59: «il condividi da pwa non funziona, dice sempre file pronto tocca di nuovo». Il foglio di condivisione
// vuole il tocco ancora vivo: col file già pronto navigator.share parte nello stesso giro del tocco, senza await prima.
describe('file della chat', () => {
  it('Condividi al primo tocco: col file preparato dall\'anteprima la condivisione parte senza await', async () => {
    const store = new FileStore()
    await store.get(key('master'), async () => file)
    const share = vi.fn()
    store.tap(key('master'), async () => { throw new Error('non deve riscaricare') }, f => share(f))
    expect(share).toHaveBeenCalledWith(file)
  })
  it('senza file pronto lo chiede una volta sola, e il secondo tocco parte subito', async () => {
    const store = new FileStore()
    const load = vi.fn(async () => file)
    const share = vi.fn()
    store.tap(key('master'), load, share)
    expect(share).not.toHaveBeenCalled()
    await store.tap(key('master'), load, share)
    expect(load).toHaveBeenCalledTimes(1)
    share.mockClear()
    store.tap(key('master'), load, share)
    expect(share).toHaveBeenCalledTimes(1)
  })
  it('resta pronto finché la chat è a schermo, anche dopo minuti', async () => {
    vi.useFakeTimers()
    const store = new FileStore()
    await store.get(key('pippo'), async () => file)
    await store.get(key('master'), async () => file)
    vi.advanceTimersByTime(30 * 60_000)
    store.keep(['master', 'pippo'])
    expect(store.peek(key('pippo'))).toBe(file)
    store.keep(['master'])
    expect(store.peek(key('pippo'))).toBeUndefined()
    expect(store.peek(key('master'))).toBe(file)
    vi.useRealTimers()
  })
  it('un file che non arriva non resta: il tocco dopo lo richiede', async () => {
    const store = new FileStore()
    expect(await store.get(key('master'), async () => null)).toBeNull()
    expect(await store.get(key('master'), async () => { throw new Error('rete') })).toBeNull()
    expect(await store.get(key('master'), async () => file)).toBe(file)
  })
})

// Franz, 16/10 16:01: due o più file di seguito si condividono in un solo foglio.
describe('Condividi tutti', () => {
  it('con tutti i file pronti il foglio parte senza await, con tutti i file', async () => {
    const store = new FileStore()
    const other: Fetched = { ...file, name: 'due.txt' }
    await store.get(key('master'), async () => file)
    await store.get('master\ndue', async () => other)
    const share = vi.fn()
    store.tapAll([{ key: key('master'), load: async () => null }, { key: 'master\ndue', load: async () => null }], share)
    expect(share).toHaveBeenCalledWith([file, other])
  })
  it('se ne manca uno li chiede, e quelli che non arrivano restano fuori', async () => {
    const store = new FileStore()
    await store.get(key('master'), async () => file)
    const share = vi.fn()
    const p = store.tapAll([{ key: key('master'), load: async () => null }, { key: 'master\nperso', load: async () => null }], share)
    expect(share).not.toHaveBeenCalled()
    await p
    expect(share).toHaveBeenCalledWith([file])
  })
})

// app-file-una-volta-sola-27-12: lo stesso file in chat, in una scheda senza sessione e in Risultati è un file solo.
describe('lo stesso file da più parti', () => {
  const chat = 'pippo\n/w/promo.html\u0000size=4', card = `${WAIT_LANE}\n/w/promo.html\u0000size=4`
  it('mentre arriva per la chat, la scheda aspetta lo stesso arrivo', async () => {
    const store = new FileStore()
    let arrive = (_: Fetched) => {}
    const load = vi.fn(() => new Promise<Fetched>(r => { arrive = r }))
    const a = store.get(chat, load), b = store.get(card, load)
    arrive(file)
    expect(await a).toBe(file); expect(await b).toBe(file)
    expect(load).toHaveBeenCalledTimes(1)
    expect(store.peek(card)).toBe(file)
  })
  it('un\'altra misura, o nessuna misura, è un altro file', async () => {
    const store = new FileStore()
    const load = vi.fn(async () => file)
    for (const k of [chat, 'pippo\n/w/promo.html\u0000size=5', 'pippo\n/w/promo.html\u0000entry=a1', 'pluto\n/w/promo.html\u0000entry=a1']) await store.get(k, load)
    expect(load).toHaveBeenCalledTimes(4)
  })
  it('resta finché serve a una delle due parti', async () => {
    const store = new FileStore()
    await store.get(chat, async () => file); await store.get(card, async () => file)
    store.keep([WAIT_LANE]); expect(store.peek(chat)).toBe(file)
    store.keep(['pluto']); expect(store.peek(chat)).toBeUndefined()
  })
  it('Risultati usa la chiave della chat', () => {
    const app = readFileSync(new URL('../App.svelte', import.meta.url), 'utf8')
    expect(app).not.toContain('`result:${r.id}')
  })
})
