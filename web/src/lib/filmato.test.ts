import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import cases from '../../../core/src/test/resources/filmato-cases.json'
import sample from '../../../contract/film-words-sample.json'
import { DemoTransport } from './demoTransport'
import { clean, consegna, filmsOn, fresh, isFilm, minute, posto, pronto, readWords, rilette, segna, soleWords, stateOf, togli, type Letto } from './filmato'
import { newCmd, resultTimeoutMs } from './transport'

// app-filma-28-12 (contratto 1.194; disegno idea-5): «Filma» accanto a «Scatta una foto», e le parole da rileggere prima di mandare.
const frasi = (xs: string[]) => xs.map((text, i) => ({ from: i, to: i + 1, text }))

describe('le regole, coi casi comuni al telefono', () => {
  it('cosa è un filmato', () => { for (const c of cases.film) expect(isFilm(c.mime, c.name), c.name).toBe(c.is) })
  it('quando il PC le sa leggere', () => { for (const c of cases.on) expect(filmsOn({ ops: c.ops ?? undefined, share: { max_bytes: 1, any: c.any } })).toBe(c.on) })
  it('il minuto', () => { for (const c of cases.minute) expect(minute(c.s)).toBe(c.is) })
  it('che cosa ha capito il PC', () => {
    for (const c of cases.state) expect(stateOf({ duration: 3, voice: c.voice, words: frasi(Array(c.words).fill('x')), why: c.why } as Letto), c.what).toBe(c.is)
    expect(stateOf(null)).toBe('unread')
  })
  it('le frasi rilette', () => { for (const c of cases.clean) expect(clean(frasi(c.in)).map(w => w.text), c.what).toEqual(c.out) })
  it('i tetti del contratto: 400 frasi da 600 caratteri', () => {
    const w = clean(frasi(Array(450).fill('a'.repeat(700))))
    expect([w.length, w[0].text.length]).toEqual([400, 600])
  })
  it('fino a quando il filmato caricato è ancora sul PC', () => { for (const c of cases.fresh) expect(fresh({ read: c.read, at: 1000 }, 1000 + c.age), JSON.stringify(c)).toBe(c.is) })
})

describe('la risposta di film_words', () => {
  it('si legge la fixture del relay; una risposta rotta vale nessuna parola', () => {
    expect(readWords(JSON.stringify(sample.result))).toEqual({ duration: 11.3, voice: true, words: sample.result.words, why: null })
    expect(readWords('boh')).toBeNull()
    expect(readWords('{"id": "x"}')).toEqual({ duration: null, voice: null, words: [], why: null })
  })
  it('il PC ci mette fino a 20 secondi, in fila dietro ad altro: si aspetta di più', () => { expect(resultTimeoutMs('film_words')).toBeGreaterThanOrEqual(60_000) })
})

describe('il filmato pronto', () => {
  it('si segna sul file e si usa una volta sola', () => {
    const f = new File(['x'], 'a.mp4', { type: 'video/mp4' })
    segna(f, { id: 'k1', words: [], read: true, at: 10 })
    expect(pronto(f, 20)?.id).toBe('k1')
    expect(pronto(f, 5000)).toBeNull()
    expect(rilette(f)).toEqual([]) // scaduto sul PC: si ricarica, ma le parole tolte dalla persona restano tolte
    togli(f)
    expect(pronto(f, 20)).toBeNull()
  })
  it('le parole valgono con un filmato solo; un elenco vuoto conta', () => {
    const w = frasi(['a'])
    expect([soleWords([undefined, w]), soleWords([[]]), soleWords([w, w]), soleWords([undefined])]).toEqual([{ words: w }, { words: [] }, {}, {}])
  })
  it('nella demo il PC legge le parole e il report le accetta', async () => {
    const tr = new DemoTransport()
    await tr.share('k9', 'video/mp4', new Uint8Array(3), 'a.mp4')
    const r = await tr.send(newCmd('film_words', null, 'k9'))
    const l = readWords(r.text)
    expect([r.ok, stateOf(l)]).toEqual([true, 'words'])
    const s = tr.state.sessions.find(x => x.state !== 'gone')!
    expect((await tr.send({ ...newCmd('report', s.name, 'k9', 'ecco'), words: l!.words })).ok).toBe(true)
    expect((await tr.send(newCmd('film_words', null, 'mai-caricato'))).ok).toBe(false)
  })
})

describe('le due strade che allegano', () => {
  const src = (n: string) => readFileSync(new URL(n, import.meta.url), 'utf8')
  it('chat e carte hanno «Filma» accanto alla foto, e il filmato passa dal foglio', () => {
    for (const f of ['./Composer.svelte', './CardAttach.svelte']) {
      // L'ingresso della fotocamera sta nel foglio: nel campo si perderebbe girando il telefono.
      expect(src(f), f).not.toContain('accept="video/*"')
      expect(src(f), f).toContain('foglio!.shoot(')
      expect(src(f), f).toContain('t.attachFilm')
      expect(src(f), f).toContain('isFilm(')
    }
    expect(src('./FilmSheet.svelte')).toContain('accept="video/*" capture="environment"')
  })
})

// Girando il telefono di traverso la pagina passa alle colonne e il campo che aspettava la fotocamera viene rifatto: il filmato non si perde.
describe('il filmato per un campo che nel frattempo è stato rifatto', () => {
  const f = (n: string) => new File(['x'], n, { type: 'video/mp4' })
  it('va al campo nuovo con lo stesso nome, e a nessun altro', () => {
    const a: string[] = [], b: string[] = []
    const viaA = posto('carta A', (x) => a.push(x.name)), viaB = posto('carta B', (x) => b.push(x.name))
    consegna('carta A', f('1.mp4'))
    expect([a, b]).toEqual([['1.mp4'], []])
    viaA(); viaB()
  })
  it('se il campo non c’è ancora aspetta, e si ritira una volta sola', () => {
    const a: string[] = []
    consegna('carta C', f('2.mp4'))
    const via = posto('carta C', (x) => a.push(x.name)); via()
    posto('carta C', (x) => a.push(x.name))()
    expect(a).toEqual(['2.mp4'])
  })
  it('il campo vecchio che si chiude dopo non toglie il posto a quello nuovo', () => {
    const a: string[] = [], vecchio = posto('carta D', () => a.push('vecchio')), nuovo = posto('carta D', () => a.push('nuovo'))
    vecchio(); consegna('carta D', f('3.mp4')); nuovo()
    expect(a).toEqual(['nuovo'])
  })
})
