import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import type { State } from './contract'
import { DemoTransport } from './demoTransport'
import { allProjects } from './launch'
import Launch from './Launch.svelte'

// app-preferiti-elenco-28-12: lo stato può arrivare senza progetti; Lancia li chiede tutti al PC (contratto 1.26), come sul telefono.
const NOW = 1_798_380_000
const bare = (st: State): State => ({ ...st, projects: [] })
const html = (st: State, projects?: State['projects']) =>
  render(Launch, { props: { st, projects, onLaunch: () => {} } }).body

describe('Lancia coi progetti tagliati dallo stato', () => {
  it('l’elenco completo arriva dalla op projects', async () => {
    const d = new DemoTransport(() => NOW)
    const l = await allProjects(d.state, c => d.send(c))
    expect(l?.length).toBeGreaterThan(0)
    expect(html(bare(d.state))).not.toContain(l![0].name)
    expect(html(bare(d.state), l!)).toContain(l![0].name)
  })
  it('un relay che non la sa fare, un no o niente risposta: restano quelli dello stato', async () => {
    const d = new DemoTransport(() => NOW)
    let asked = 0
    expect(await allProjects({ ...d.state, ops: [] }, async () => { asked++; return null })).toBeNull()
    expect(asked).toBe(0)
    expect(await allProjects(d.state, async () => null)).toBeNull()
    expect(await allProjects(d.state, async c => ({ id: c.id, ok: false, text: 'no' }) as never)).toBeNull()
    expect(await allProjects(d.state, async c => ({ id: c.id, ok: true, text: '{' }) as never)).toBeNull()
  })
})
