import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { RootDevice, RootRequest } from './contract'
import { daChiedere, doveApprovare, esito, formattaCodice, minutiRestanti, motivoRifiuto, sbloccato, ultimeRighe, webauthnLocale, flagBE } from './rootCard'

// app-root-approva-07-12: le regole della scheda «Comando di root» e della registrazione, gemelle di RootCard.kt con gli stessi casi.
const f = JSON.parse(readFileSync(new URL('../../../contract/root-sample.json', import.meta.url), 'utf8'))
const root = f.root as RootRequest[]
const [fin, cons, fuori] = root

describe('app-root-dispositivo-28-12: la conferma solo sul dispositivo abilitato', () => {
  const d = f.root_device as RootDevice
  it('qui: il dispositivo è questo e la chiave c’è', () => expect(doveApprovare(d, d.id, true)).toEqual({ dove: 'qui' }))
  it('altrove: il dispositivo è un altro, anche se qui c’è una chiave vecchia', () => {
    expect(doveApprovare(d, 'uid-web', false)).toEqual({ dove: 'altrove', nome: 'Pixel di prova' })
    expect(doveApprovare(d, 'uid-web', true)).toEqual({ dove: 'altrove', nome: 'Pixel di prova' })
    expect(doveApprovare({ ...d, name: ' ' }, 'uid-web', false)).toEqual({ dove: 'altrove', nome: null })
  })
  it('registra: il dispositivo è questo ma la chiave non c’è più', () => expect(doveApprovare(d, d.id, false)).toEqual({ dove: 'registra' }))
  it('senza dispositivo (null, o un supervisor di prima) decide la chiave di qui', () => {
    for (const x of [null, undefined]) {
      expect(doveApprovare(x, 'uid-web', true)).toEqual({ dove: 'qui' })
      expect(doveApprovare(x, 'uid-web', false)).toEqual({ dove: 'registra' })
    }
  })
  it('senza il proprio id (relay in casa) decide la chiave di qui', () => {
    expect(doveApprovare(d, null, true)).toEqual({ dove: 'qui' })
    expect(doveApprovare(d, null, false)).toEqual({ dove: 'altrove', nome: 'Pixel di prova' })
  })
})

describe('scheda «Comando di root»', () => {
  it('si chiedono solo le schede in attesa e non scadute, la più vecchia prima', () => {
    expect(daChiedere(root, cons.creata + 60).map(r => r.id)).toEqual([cons.id, fuori.id])
    // scaduta la prima, resta la seconda; scadute tutte, niente
    expect(daChiedere(root, cons.scade).map(r => r.id)).toEqual([fuori.id])
    expect(daChiedere(root, fuori.scade + 1)).toEqual([])
    expect(daChiedere(f.root_after as RootRequest[], cons.creata + 60)).toEqual([])
    expect(daChiedere(null, 0)).toEqual([])
  })

  it('i minuti che restano, arrotondati in su e mai sotto zero', () => {
    expect(minutiRestanti(cons, cons.scade - 600)).toBe(10)
    expect(minutiRestanti(cons, cons.scade - 541)).toBe(10)
    expect(minutiRestanti(cons, cons.scade - 540)).toBe(9)
    expect(minutiRestanti(cons, cons.scade - 1)).toBe(1)
    expect(minutiRestanti(cons, cons.scade + 30)).toBe(0)
  })

  it('il tasto da tenere premuto: subito per un comando consueto, fuori elenco solo dopo «Ho letto il comando intero»', () => {
    expect(sbloccato(cons, false)).toBe(true)
    expect(sbloccato(fuori, false)).toBe(false)
    expect(sbloccato(fuori, true)).toBe(true)
    // una scheda che dice consueto ma porta un fuori_elenco conta come fuori elenco
    expect(sbloccato({ ...cons, fuori_elenco: 'bash non è fra i comandi consueti' }, false)).toBe(false)
  })

  it("l'esito per stato e uscita", () => {
    expect(esito(fin)).toBe('ok')
    expect(esito({ ...fin, exit: 100 })).toBe('ko')
    expect(esito(cons)).toBe('attesa')
    const after = f.root_after as RootRequest[]
    expect(after.map(esito)).toEqual(['ok', 'in_corso', 'rifiutata'])
    expect(['scaduta', 'annullata', 'firma_non_valida', 'sconosciuta', 'boh'].map(s => esito({ ...cons, stato: s }))).toEqual(['scaduta', 'annullata', 'firma_non_valida', 'sconosciuta', 'sconosciuta'])
  })

  it("le ultime righe dell'uscita, senza le vuote in fondo", () => {
    expect(ultimeRighe(fin.coda, 2)).toEqual(['Configurazione di fonts-noto-color-emoji (2.047-0ubuntu1) ...', 'Elaborazione dei trigger per fontconfig (2.15.0-2ubuntu1) ...'])
    expect(ultimeRighe('una\n\n', 3)).toEqual(['una'])
    expect(ultimeRighe(null, 3)).toEqual([])
    expect(ultimeRighe('a\nb\r\nc', 5)).toEqual(['a', 'b', 'c'])
  })

  it('il motivo di un rifiuto dal codice del risultato', () => {
    expect(['scaduta', 'gia_usata', 'firma_non_valida', 'non_registrato', 'sconosciuta', 'non_installato', 'registrazione_chiusa'].map(motivoRifiuto))
      .toEqual(['scaduta', 'gia_usata', 'firma_non_valida', 'non_registrato', 'sconosciuta', 'non_installato', 'registrazione_chiusa'])
    expect(motivoRifiuto(null)).toBe('altro')
    expect(motivoRifiuto('nuovo')).toBe('altro')
  })
})

describe('registrazione', () => {
  it('il codice come si scrive: maiuscolo, solo il suo alfabeto, trattino dopo il quinto, al massimo dieci', () => {
    expect(formattaCodice('k7q2m9xdh4')).toBe('K7Q2M-9XDH4')
    expect(formattaCodice('K7Q2')).toBe('K7Q2')
    expect(formattaCodice('K7Q2M')).toBe('K7Q2M')
    expect(formattaCodice('K7Q2M-')).toBe('K7Q2M')
    expect(formattaCodice('k7q2m 9xd')).toBe('K7Q2M-9XD')
    // 0, 1, O e I non sono nell'alfabeto: cadono
    expect(formattaCodice('O0I1K7')).toBe('K7')
    expect(formattaCodice('K7Q2M9XDH4ZZ')).toBe('K7Q2M-9XDH4')
  })

  it('la firma WebAuthn vale solo sul dominio pubblico: in locale lo Yoga la rifiuterebbe', () => {
    expect(webauthnLocale('https://supervisor.francescosorrentino.com')).toBe(false)
    expect(webauthnLocale('http://127.0.0.1:8765')).toBe(true)
    expect(webauthnLocale('https://supervisor.francescosorrentino.com.evil.example')).toBe(true)
  })

  it("il flag BE dell'authenticatorData: una passkey sincronizzata lo Yoga non la prende", () => {
    const ad = new Uint8Array(37)
    ad[32] = 0x05
    expect(flagBE(ad)).toBe(false)
    ad[32] = 0x0d
    expect(flagBE(ad)).toBe(true)
    expect(flagBE(new Uint8Array(10))).toBe(true)
  })
})
