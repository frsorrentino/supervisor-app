import { describe, expect, it } from 'vitest'
import { perTeSec, proveSec } from './homeSec'
import { t } from './t'

// app-per-te-trascina-nome-26-11 (Franz 26/11 22:12): la sezione `decisioni` si chiama «Per te» anche mentre la trascini.
describe('perTeSec', () => {
  it('nome e icona di Per te, mai «Decidi»', () => {
    expect(perTeSec()).toEqual({ icon: 'svg:hand', name: t.forYou })
    expect(perTeSec().name).not.toBe('Decidi')
  })
})

// app-per-te-solo-scelte-26-12: con la lista unica la sezione `prove` porta solo i risultati da guardare, e ovunque si chiama così.
describe('proveSec', () => {
  it('con la lista unica è «Risultati» con l\'occhio, prima resta «Verifica»', () => {
    expect(proveSec(true)).toEqual({ icon: 'svg:eye', name: t.watchResults })
    expect(proveSec(false)).toEqual({ icon: 'checklist', name: t.homeSecVerify })
  })
})
