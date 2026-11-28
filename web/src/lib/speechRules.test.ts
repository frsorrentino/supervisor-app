import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { decodeState } from './contract'
import { chunks, clean, excerpt, rankVoices, nextVoice, nextRate, preferredVoice, question, RATE_DEFAULT, RATE_MAX, RATE_MIN, RATES, rateFraction, rateFromDrag, rateLabel, rateOf, readBlocks, readItems, itemOf, snapRate, startVoice, voicePosition, widestRateLabel, wordsBefore } from './speechRules'

// Gli stessi casi di SpeechTextTest, SpeechRateTest, VoiceRulesTest e ReadingBarTest in Kotlin.
const code = 'segue un blocco di codice'
describe('testo per la voce', () => {
  it('il codice si annuncia e non si legge', () => {
    const t = clean('Ecco la patch:\n```kotlin\nval x = 1\n```\nFatto.', code)
    expect(t).not.toContain('```'); expect(t).not.toContain('val x'); expect(t).toContain(code); expect(t.endsWith('Fatto.')).toBe(true)
  })
  it('il markdown non si legge a simboli', () =>
    expect(clean('## Stato\n- **tile** rifatta\n- `quotaLine` nuova\nVedi [il piano](docs/plans/x.md).', code)).toBe('Stato.\ntile rifatta.\nquotaLine nuova.\nVedi il piano.'))
  it('le tabelle diventano elenchi', () => expect(clean('| conto | 5 ore |\n|---|---|\n| personale | 9 % |', code)).toBe('conto, 5 ore.\npersonale, 9 %.'))
  it('un testo corto è un pezzo solo', () => expect(chunks('Tutto a posto.')).toEqual(['Tutto a posto.']))
  it('i pezzi si tagliano a fine frase', () => expect(chunks('Uno due tre. Quattro cinque sei. Sette.', 30)).toEqual(['Uno due tre.', 'Quattro cinque sei. Sette.']))
  it('un testo lungo non perde niente', () => {
    const testo = Array.from({ length: 400 }, (_, i) => `Frase numero ${i + 1} della risposta.`).join(' ')
    const pezzi = chunks(testo, 500)
    expect(pezzi.length).toBeGreaterThan(1); expect(pezzi.every(p => p.length <= 500)).toBe(true); expect(pezzi.join(' ')).toBe(testo)
  })
  it('una frase senza punti si taglia a uno spazio', () => {
    const frase = Array.from({ length: 200 }, (_, i) => `parola${i + 1}`).join(' ')
    const pezzi = chunks(frase, 100)
    expect(pezzi.length).toBeGreaterThan(1); expect(pezzi.every(p => p.length <= 100)).toBe(true); expect(pezzi.join(' ')).toBe(frase)
  })
  it('la domanda con le opzioni numerate', () => {
    const q = decodeState(readFileSync(new URL('../../../contract/state-1-question.json', import.meta.url), 'utf8')).sessions.find(s => s.question)!.question!
    expect(question(q)).toBe(`${q.text} ${q.options.map(o => `${o.n}, ${o.label}.`).join(' ')}`)
  })
})
describe('velocità', () => {
  // Dal 07/10 (approvata alle 22:06) è continua, come SpeechRate.kt: slider da 0,5× a 2× a passi di 0,05, scatto su 1×.
  // Franz, 12/11 16:34: chi non ha mai scelto parte dalla sua velocità, 1,25×.
  it('senza scelta quella di partenza, una scelta salvata resta', () => {
    expect(RATE_DEFAULT).toBe(1.25); expect(rateOf(null)).toBe(1.25); expect(rateOf(1)).toBe(1); expect(rateOf(0.9)).toBe(0.9); expect(rateOf(1.35)).toBe(1.35); expect(rateOf(1.25)).toBe(1.25)
  })
  it('un tocco passa alla velocità dopo, e dopo 2× torna a 0,75×', () => {
    expect(nextRate(1)).toBe(1.25); expect(nextRate(1.3)).toBe(1.5); expect(nextRate(2)).toBe(0.75); expect(nextRate(0.5)).toBe(0.75); expect(nextRate(0.75)).toBe(1)
  })
  it('a passi di 0,05', () => { expect(snapRate(0.86)).toBe(0.85); expect(snapRate(1.41)).toBe(1.4); expect(rateOf(1.2)).toBe(1.2) })
  it('vicino a 1 si ferma su 1, 1,05 resta raggiungibile', () => { expect(snapRate(1.03)).toBe(1); expect(snapRate(0.97)).toBe(1); expect(snapRate(1.05)).toBe(1.05) })
  it('fuori dalla corsa o rovinato', () => { expect(rateOf(5)).toBe(RATE_MAX); expect(rateOf(0.1)).toBe(RATE_MIN); expect(rateOf(NaN)).toBe(RATE_DEFAULT); expect(rateOf(-1)).toBe(RATE_DEFAULT) })
  it('la corsa va da metà al doppio', () => { expect(RATE_MIN).toBe(0.5); expect(RATE_MAX).toBe(2); expect(rateFraction(1)).toBeCloseTo(1 / 3) })
})
// app-velocita-sotto-dito-28-11 (Franz 28/11 17:20), come SpeechRateTest: dalla pressione lunga conta lo spostamento del dito, non il punto.
describe('trascinamento dalla pressione lunga', () => {
  it('senza spostamento resta la velocità di partenza: aprendo lo slider il valore non salta', () => {
    expect(rateFromDrag(1.25, 0, 140)).toBe(1.25); expect(rateFromDrag(1.35, 0, 90)).toBe(1.35); expect(rateFromDrag(0.5, 0, 140)).toBe(0.5)
  })
  it('mezza corsa a destra aggiunge metà della corsa delle velocità, a sinistra la toglie', () => {
    expect(rateFromDrag(1.25, 50, 100)).toBe(2); expect(rateFromDrag(1.25, -50, 100)).toBe(0.5); expect(rateFromDrag(1.5, 20, 100)).toBe(1.8)
  })
  it('a passi di 0,05, con lo scatto su 1×', () => {
    expect(rateFromDrag(1.25, 3, 100)).toBe(1.3); expect(rateFromDrag(1.25, -16, 100)).toBe(1); expect(rateFromDrag(1, 4, 100)).toBe(1.05)
  })
  it('oltre i bordi si ferma a 0,5× e a 2×', () => {
    expect(rateFromDrag(1, -500, 100)).toBe(RATE_MIN); expect(rateFromDrag(1, 500, 100)).toBe(RATE_MAX); expect(rateFromDrag(2, 30, 100)).toBe(RATE_MAX)
  })
  it('senza corsa misurata o con uno spostamento rovinato non cambia', () => {
    expect(rateFromDrag(1.25, 40, 0)).toBe(1.25); expect(rateFromDrag(1.25, NaN, 100)).toBe(1.25); expect(rateFromDrag(1.4, 10, -5)).toBe(1.4)
  })
})
describe('voce', () => {
  const v = ['it-it-x-itb-local', 'it-it-x-itc-local', 'it-it-x-itd-local']
  it('dalla predefinita alla prima, in ordine, poi di nuovo la predefinita', () => {
    expect(nextVoice(v, null)).toBe('it-it-x-itb-local'); expect(nextVoice(v, 'it-it-x-itc-local')).toBe('it-it-x-itd-local')
    expect(nextVoice(v, 'it-it-x-itd-local')).toBeNull(); expect(nextVoice(v, 'vecchia')).toBe('it-it-x-itb-local'); expect(nextVoice([], 'x')).toBeNull()
  })
  it('la posizione', () => { expect(voicePosition(v, null)).toBe(0); expect(voicePosition(v, 'it-it-x-itc-local')).toBe(2) })
  // Franz, 12/11 16:34 (schermata delle impostazioni: it-it-x-itc-local, 1,25×): chi non ha mai scelto parte dalla sua voce, dove c'è.
  it('mai scelta parte dalla preferita, dove il browser la offre', () => {
    expect(startVoice(null, ['it-IT-language', ...v])).toBe('it-it-x-itc-local')
    expect(startVoice(null, ['Google it-it-x-itb-local', 'Google it-it-x-itc-local'])).toBe('Google it-it-x-itc-local')
    expect(preferredVoice(['it-it-x-itb-local', 'it-it-x-itc-network'])).toBe('it-it-x-itc-network')
    expect(startVoice(null, ['Google italiano', 'Alice', 'Luca'])).toBeNull()
    expect(startVoice(null, [])).toBeNull()
  })
  it('la predefinita scelta e una voce scelta restano', () => {
    expect(startVoice('', ['it-IT-language', ...v])).toBeNull(); expect(startVoice('Alice', ['it-IT-language', ...v])).toBe('Alice')
  })
})
describe('prima riga del controller', () => {
  it('senza markdown e senza Esito', () => {
    expect(excerpt('\n\n**Esito:** home A installata alle 22:56\nWatch: Home A installata')).toBe('home A installata alle 22:56')
    expect(excerpt('# Consiglio KMP\n\naltro')).toBe('Consiglio KMP')
  })
  it('salta la riga per l\'orologio', () => expect(excerpt('Watch: breve\nFatto')).toBe('Fatto'))
  it('vuoto dà vuoto', () => expect(excerpt('  \n ')).toBe(''))
})

describe('voci migliori', () => {
  it('prima la Google predefinita, poi le Google locali, quelle di rete, le altre, eSpeak in fondo', () => {
    expect(rankVoices(['eSpeak Italian', 'Android Speech Services by Google it-it-x-itd-network', 'Microsoft Elsa', 'Android Speech Services by Google it-it-x-itd-local', 'Android Speech Services by Google it-IT-language']))
      .toEqual(['Android Speech Services by Google it-IT-language', 'Android Speech Services by Google it-it-x-itd-local', 'Android Speech Services by Google it-it-x-itd-network', 'Microsoft Elsa', 'eSpeak Italian'])
  })
})

// Prova 1391 (Franz, 27/11 11:38): la pillola del valore riserva lo spazio dell'etichetta più larga, così trascinando non cambia larghezza.
describe('etichetta più larga della velocità', () => {
  it('tutti i passi da 0,5 a 2, la più lunga ha due decimali', () => {
    expect(RATES).toHaveLength(31)
    expect(RATES[0]).toBe(RATE_MIN)
    expect(RATES[RATES.length - 1]).toBe(RATE_MAX)
    expect(widestRateLabel('it-IT')).toBe('0,55×')
    expect(widestRateLabel('en-US')).toBe('0.55×')
    for (const r of RATES) expect(rateLabel(r, 'it-IT').length).toBeLessThanOrEqual(widestRateLabel('it-IT').length)
    expect(rateLabel(1, 'it-IT')).toBe('1×')
  })
})

// app-web-parola-lettura-27-11: la web legge per paragrafi come il telefono; la parola detta si conta nei pezzi dello stesso paragrafo.
describe('lettura per paragrafi', () => {
  it('i paragrafi letti: senza consigli, codice annunciato, tabelle come schede', () => {
    const b = readBlocks(['Ho finito il controllo.', '', '- primo punto', '- secondo punto', '', '```', 'npm test', '```', '', '| Nome | Stato |', '|---|---|', '| build | verde |'].join(String.fromCharCode(10)), 'Esito')
    expect(b.map(x => x.kind)).toEqual(['para', 'bullet', 'bullet', 'code', 'para'])
    expect(b[4].text).toContain('build')
    const items = readItems(b, 'Codice')
    expect(items.map(x => x.b)).toEqual([0, 1, 2, 3, 4])
    expect(items[3].text).toBe('Codice.')
  })
  it('le parole dei pezzi prima, solo dello stesso paragrafo', () => {
    const items = [{ b: 0, text: 'Uno due tre.' }, { b: 1, text: 'Quattro cinque.' }, { b: 1, text: 'Sei sette otto.' }, { b: 2, text: 'Nove.' }]
    expect([0, 1, 2, 3].map(k => wordsBefore(items, k))).toEqual([0, 0, 2, 0])
    expect([itemOf(items, 0), itemOf(items, 1), itemOf(items, 2), itemOf(items, 7)]).toEqual([0, 1, 3, 3])
  })
})
