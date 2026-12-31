import { describe, expect, it } from 'vitest'
import { Corsia } from './corsia'

// app-chat-prima-31-12: Chrome tiene al più sei richieste insieme verso lo stesso indirizzo. Con le letture della home lente (`kpi`, `timeline`) la chat restava in coda nel
// browser: 5-19 secondi a freddo contro 1-2.
const giro = () => new Promise(r => setTimeout(r))
async function manda(c: Corsia, ops: string[]) {
  const partite: string[] = [], esci: Record<string, () => void> = {}
  for (const op of ops) void c.entra(op).then(f => { partite.push(op); esci[op] = f })
  await giro(); return { partite, esci }
}

describe('la corsia delle letture della home', () => {
  it('la chat e le altre letture non aspettano mai', async () => {
    expect((await manda(new Corsia(), ['transcript', 'prove', 'attese', 'file'])).partite).toEqual(['transcript', 'prove', 'attese', 'file'])
  })
  it('quelle lente partono dopo la prima chat, due per volta, prima quelle che si vedono in home', async () => {
    const c = new Corsia(), { partite, esci } = await manda(c, ['conti', 'night', 'done', 'timeline', 'kpi'])
    expect(partite).toEqual([])
    c.apri(); await giro(); expect(partite).toEqual(['kpi', 'timeline'])
    esci.timeline(); await giro(); expect(partite).toEqual(['kpi', 'timeline', 'night'])
    esci.timeline(); await giro(); expect(partite).toHaveLength(3) // uscire due volte non libera due posti
    esci.kpi(); esci.night(); await giro(); expect(partite).toEqual(['kpi', 'timeline', 'night', 'done', 'conti'])
  })
  it('con una pagina aperta la sua lettura passa davanti e ha un posto in più', async () => {
    const c = new Corsia(); c.apri(); const { partite } = await manda(c, ['kpi', 'timeline', 'fd_runs'])
    c.pagina = true; const p = await manda(c, ['night'])
    expect(partite).toEqual(['kpi', 'timeline']); expect(p.partite).toEqual(['night'])
  })
})
