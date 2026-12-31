import { afterEach, describe, expect, it, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { render } from 'svelte/server'
import type { Cmd, CmdResult } from './contract'
import Md from './Md.svelte'
import { avvisoPercorso, percorso, righePercorso } from './percorsi'
import { inQuestoPc, mostraPercorso, percorsiPc, setMostraPercorso } from './percorsiPc.svelte'

// app-percorsi-in-dolphin-31-12 (Franz 31/12 11:41): dal PC un percorso in codice è un link che lo mostra in Dolphin. Nomi inventati.
describe('un percorso, e solo quello', () => {
  it.each([
    '/home/anna/Progetti/rifugio/proposte/2026-12-31-stagioni/1-quattro-stagioni.png', '/home/anna/Foto/mare di dicembre 2026.jpg', '/home/anna/Città/perché no.md',
    '~/Scaricati/preventivo.pdf', '~/', '/etc/hosts', '/tmp/prova/', '/home/anna/rifugio/src/App.svelte:42', '/home/anna/rifugio/src/App.svelte:42:7', '/home/anna/.config/app/config.json',
  ])('%s', (s) => expect(percorso(s)).toBe(s))
  it('gli spazi attorno non contano', () => expect(percorso('  /etc/hosts  ')).toBe('/etc/hosts'))
  it.each([
    '/clear', '/model opus', '/plugin install rifugio/meteo', '/home', '//server/cartella', '/v1/messages', '/api/state', 'https://example.com/home/anna', 'example.com/home/anna', 'src/lib/App.svelte', './home/anna', '~anna/file', '~',
    'cd /home/anna', '/usr/bin/python3 prova.py', '~/.local/bin/rifugio stato', '/home/anna/installa.sh --yes', '/home/anna/a.txt /home/anna/b.txt', '/home/anna/a.txt ~/b.txt', '/home/anna/a | wc', '/home/anna/a > b', '/home/anna/a && ls', '/home/anna/a; ls',
    '/home/<utente>/file', '/home/anna/*.png', '/home/anna/$NOME', '/home/anna/…/file', '/home/anna/a \\', '/home/anna/\u0007a', '/etc/hosts\n/etc/passwd', '',
  ])('non %j', (s) => expect(percorso(s)).toBeNull())
  it('un programma senza argomenti è un file come gli altri', () => expect(percorso('/usr/bin/python3')).toBe('/usr/bin/python3'))
})

describe('le righe di un blocco', () => {
  it('ognuna per conto suo, e il testo resta identico', () => {
    const b = 'cd /home/anna\n  /home/anna/Foto/mare 2026.jpg \n\n/clear\n~/note.md'
    const r = righePercorso(b)
    expect(r.filter(x => x.percorso).map(x => x.percorso)).toEqual(['/home/anna/Foto/mare 2026.jpg', '~/note.md'])
    expect(r.map(x => x.s).join('')).toBe(b)
  })
  it('senza percorsi è un pezzo solo', () => expect(righePercorso('npm i\nnpm test')).toEqual([{ s: 'npm i\nnpm test', percorso: null }]))
})

describe('dove', () => {
  const st = { pc_devices: ['uidPc'], ops: ['prompt', 'show_path'] }
  it('la finestra del PC e il pannello; non un telefono, non senza la op', () => {
    expect(inQuestoPc(st, 'uidPc', false)).toBe(true)
    expect(inQuestoPc(st, null, true)).toBe(true)
    expect(inQuestoPc(st, 'uidTelefono', false)).toBe(false)
    expect(inQuestoPc(st, null, false)).toBe(false)
    expect(inQuestoPc({ ...st, ops: ['prompt'] }, 'uidPc', true)).toBe(false)
  })
})

describe('la risposta del PC', () => {
  const parole = { cartella: 'cartella', niente: 'niente' }
  it('avvisa solo se il file non c\'è più', () => {
    expect(avvisoPercorso({ ok: true, shown: 'file' }, parole)).toBeNull()
    expect(avvisoPercorso({ ok: true, shown: 'folder' }, parole)).toBeNull()
    expect(avvisoPercorso({ ok: true, shown: 'parent' }, parole)).toBe('cartella')
    expect(avvisoPercorso({ ok: false, shown: 'none' }, parole)).toBe('niente')
  })
  it('contratto 1.197: i sei esiti del relay, e gli stessi percorsi che manda la chat', () => {
    const f = JSON.parse(readFileSync(new URL('../../../contract/show-path-sample.json', import.meta.url), 'utf8')) as { state: { pc_devices: string[]; ops_tail: string[] }; cmds: (Cmd & { uid: string })[]; results: CmdResult[] }
    expect(f.results.map(r => avvisoPercorso(r, parole))).toEqual([null, null, 'cartella', 'niente', undefined, undefined])
    expect(f.cmds.map(c => percorso(c.arg!))).toEqual(f.cmds.map(c => (c.arg === 'sparita.png' ? null : c.arg)))
    expect(f.cmds.map(c => inQuestoPc({ pc_devices: f.state.pc_devices, ops: f.state.ops_tail }, c.uid, false))).toEqual([true, true, true, true, true, false])
  })
  it('un altro rifiuto resta quello del PC', () => expect(avvisoPercorso({ ok: false }, parole)).toBeUndefined())
})

describe('in chat', () => {
  afterEach(() => setMostraPercorso(null))
  const html = (text: string) => render(Md, { props: { text } }).body
  it('sul telefono il percorso resta testo', () => expect(html('È in `/home/anna/Foto/mare.jpg`.')).not.toContain('role="link"'))
  it('dal PC il codice che è un percorso è un link, il resto no', () => {
    setMostraPercorso(async () => {})
    const h = html('È in `/home/anna/Foto/mare 2026.jpg`, poi `/clear` e `npm i`; /home/anna/fuori dal codice.')
    expect(h.match(/role="link"/g)).toHaveLength(1)
    expect(h).toMatch(/role="link" tabindex="0"[^>]*title="Mostra in Dolphin"[^>]*>[\s\S]*\/home\/anna\/Foto\/mare 2026\.jpg<\/span>/)
  })
  it('il clic manda il percorso intero', () => {
    const f = vi.fn(async () => {}); setMostraPercorso(f)
    mostraPercorso('/home/anna/a b.txt:42'); expect(f).toHaveBeenCalledWith('/home/anna/a b.txt:42'); expect(percorsiPc.attivi).toBe(true)
  })
})
