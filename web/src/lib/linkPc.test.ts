import { afterEach, describe, expect, it, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import type { Cmd, CmdResult } from './contract'
import { externalHref, onPcWindow, openOut, setPcOpener, takeLinkClick } from './linkPc'

// Contratto 1.175 (app-link-pc-09-12): state.pc_devices e l'op open_url, sulla fixture del relay copiata intera.
const f = JSON.parse(readFileSync(new URL('../../../contract/open-url-sample.json', import.meta.url), 'utf8'))
const PC = f.state.pc_devices[0] as string
const ORIGIN = 'https://supervisor.francescosorrentino.com'
const st = { pc_devices: f.state.pc_devices as string[], ops: ['prompt', ...(f.state.ops_tail as string[])] }

/** Un clic finto su un <a>: quello che takeLinkClick legge dall'evento. */
function click(href: string | null, o: { button?: number; download?: boolean; prevented?: boolean } = {}) {
  const a = href == null ? null : { getAttribute: (k: string) => (k === 'href' ? href : null), hasAttribute: (k: string) => k === 'download' && !!o.download }
  const e = { target: { closest: () => a }, button: o.button ?? 0, defaultPrevented: !!o.prevented, preventDefault: vi.fn() }
  return e as unknown as Parameters<typeof takeLinkClick>[0] & { preventDefault: ReturnType<typeof vi.fn> }
}

afterEach(() => setPcOpener(null))

describe('contratto 1.175: la finestra del PC e open_url', () => {
  it('è la finestra del PC solo col suo uid in pc_devices e con open_url offerta', () => {
    expect(onPcWindow(st, PC)).toBe(true)
    expect(onPcWindow(st, 'uidDelTelefono')).toBe(false)
    expect(onPcWindow(st, null)).toBe(false)
    expect(onPcWindow({ ...st, ops: ['prompt'] }, PC)).toBe(false)
    expect(onPcWindow({ ops: st.ops }, PC)).toBe(false)
  })

  it("l'op porta l'indirizzo intero in arg e l'uid; il risultato dice l'host o il motivo del rifiuto", () => {
    const [c] = f.cmds as (Cmd & { uid: string })[]
    expect([c.op, c.arg, c.uid]).toEqual(['open_url', 'https://preventivi.example.com/p/2026-118', PC])
    const rs = f.results as CmdResult[]
    expect(rs.map(r => r.ok)).toEqual([true, false, false])
    expect(rs[0].text).toBe('aperto nel browser del PC: preventivi.example.com')
  })

  it('esterni solo http e https di un altro sito, intatti; i link interni e gli altri schemi no', () => {
    expect(externalHref('https://preventivi.example.com/p/2026-118?x=1#y', ORIGIN)).toBe('https://preventivi.example.com/p/2026-118?x=1#y')
    expect(externalHref('http://github.com/a', ORIGIN)).toBe('http://github.com/a')
    expect(externalHref(`${ORIGIN}/#/attesa/w1`, ORIGIN)).toBeNull()
    expect(externalHref('#/prova/12', ORIGIN)).toBeNull()
    expect(externalHref('/ricarica', ORIGIN)).toBeNull()
    expect(externalHref('mailto:a@b.c', ORIGIN)).toBeNull()
    expect(externalHref('blob:https://x/1', ORIGIN)).toBeNull()
    expect(externalHref('javascript:alert(1)', ORIGIN)).toBeNull()
  })
})

describe('il clic su un link nella finestra del PC', () => {
  it('fuori dal PC il browser fa come sempre', () => {
    const e = click('https://preventivi.example.com/p/1'), open = vi.fn()
    expect(takeLinkClick(e, ORIGIN, open)).toBe(false)
    expect(e.preventDefault).not.toHaveBeenCalled(); expect(open).not.toHaveBeenCalled()
  })

  it('sul PC un link esterno lo apre il PC, anche col tasto centrale; interni, download e già gestiti no', () => {
    setPcOpener(async () => true)
    const open = vi.fn()
    const e = click('https://preventivi.example.com/p/1')
    expect(takeLinkClick(e, ORIGIN, open)).toBe(true)
    expect(e.preventDefault).toHaveBeenCalled(); expect(open).toHaveBeenCalledWith('https://preventivi.example.com/p/1')
    expect(takeLinkClick(click('https://github.com/x', { button: 1 }), ORIGIN, open)).toBe(true)
    expect(takeLinkClick(click('https://github.com/x', { button: 2 }), ORIGIN, open)).toBe(false)
    expect(takeLinkClick(click('#/attesa/w1'), ORIGIN, open)).toBe(false)
    expect(takeLinkClick(click('https://x.com/f.pdf', { download: true }), ORIGIN, open)).toBe(false)
    expect(takeLinkClick(click('https://x.com/', { prevented: true }), ORIGIN, open)).toBe(false)
    expect(takeLinkClick(click(null), ORIGIN, open)).toBe(false)
    expect(open).toHaveBeenCalledTimes(2)
  })

  it('openOut: aperto dal PC niente scheda; rifiutato dal relay o fuori dal PC una scheda nuova come prima', async () => {
    const win = { open: vi.fn(() => ({ opener: {} }) as unknown as Window) }
    setPcOpener(async () => true)
    expect(await openOut('https://a.example/', win)).toBe(true)
    expect(win.open).not.toHaveBeenCalled()
    setPcOpener(async () => false)
    expect(await openOut('https://a.example/', win)).toBe(true)
    expect(win.open).toHaveBeenCalledWith('https://a.example/', '_blank')
    setPcOpener(null)
    const blocked = { open: vi.fn(() => null) }
    expect(await openOut('https://a.example/', blocked)).toBe(false)
  })
})
