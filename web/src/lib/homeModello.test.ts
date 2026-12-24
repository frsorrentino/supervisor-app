import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import { DemoTransport } from './demoTransport'
import { shortModel } from './header'
import Home from './Home.svelte'

// app-lettera-modello-via-24-12 (Franz 24/12 18:19): la lettera del modello sulle schede (O, F) si leggeva come lo stato, «operativa» e «ferma».
// Lo stato sta già nel bordo e nell'icona; il modello si vede e si cambia dalla testata della sessione.
describe('le schede delle sessioni nella home', () => {
  const st = new DemoTransport().state
  const open = st.sessions.filter((s) => s.model && s.state !== 'gone' && s.name !== 'master')
  const props = { st, selected: [], onPick: () => {}, onAnswer: () => {}, onStep: () => {}, onModel: () => {}, part: 'sessions' as const }
  const { body } = render(Home, { props: props as never })

  it('non portano il modello, né come lettera né come tasto', () => {
    expect(open.length).toBeGreaterThan(1)
    for (const s of open) expect(body, s.name).toContain(`<span class="name`)
    for (const s of open) expect(body, s.name).toContain(s.name)
    for (const s of open) expect(body, s.name).not.toContain(shortModel(s.model!) ?? s.model!.id)
    // il tasto con una lettera sola; i segnaposto di Svelte via prima, così la ricerca resta lineare
    expect(body.replaceAll(/<!--[^>]*-->/g, '')).not.toMatch(/<button[^>]*>[A-Z]<\/button>/)
  })
  it('tengono l’icona dello stato', () => {
    expect([...body.matchAll(/class="rail/g)].length).toBeGreaterThanOrEqual(open.length)
  })
})
