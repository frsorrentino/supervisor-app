import type { Question } from './contract'
import { parse as markdown, spoken as spokenTables } from './markdown'
import { answerBlocks, type AnswerBlock } from './answerText'
import { wordCount } from './animazioni'
import { outcomeForPhone } from './links'
import { parseSteps } from './nextSteps'
import { approves, optionText } from './questionRules'

// La lettura a voce, porte di SpeechText.kt, SpeechRate.kt, VoiceRules.kt e ReadingBar.kt: il testo pulito per la voce,
// i pezzi tagliati a fine frase, la velocità della pillola, la voce dopo, la prima riga del mini-controller.

const FINE = '.!?:;,…'
/** La lingua di un blocco ``` che dice «testo da copiare», non codice (come AnswerText.isCopyText). */
export const isCopyText = (lang: string) => ['text', 'txt', 'plain', 'plaintext'].includes(lang.trim().toLowerCase())
/** Il markdown letto a voce diventa rumore e si toglie; il codice si annuncia soltanto, il testo da copiare (```text) si legge. */
export function clean(text: string, codeLabel: string): string {
  // Un blocco ```text è testo da copiare e si legge per intero; gli altri blocchi ``` si annunciano (Franz, 25/11 22:53).
  let t = text.replace(/```([^\n`]*)\n?([\s\S]*?)(?:```|$)/g, (_m, lang: string, body: string) => isCopyText(lang) ? `\n${body}\n` : `\n${codeLabel}.\n`)
  t = t.replace(/`([^`]*)`/g, '$1').replace(/!?\[([^\]]*)]\([^)]*\)/g, '$1').replace(/https?:\/\/\S+/g, '')
  t = t.split('\n').map(raw => {
    const line = raw.trim()
      .replace(/^#{1,6}\s*/, '').replace(/^>\s?/, '').replace(/^[-*+]\s+/, '').replace(/^\|?\s*:?-{3,}.*$/, '').replace(/\s*\|\s*/g, ', ')
      .replace(/^[ ,]+|[ ,]+$/g, '')
      .replace(/(\*\*|\*)(?=\S)(.+?)(?<=\S)\1/g, '$2')
    // Una riga senza punteggiatura finale chiude con un punto: la voce fa la pausa.
    return !line || FINE.includes(line[line.length - 1]) ? line : `${line}.`
  }).join('\n')
  return t.replace(/[ \t]+/g, ' ').replace(/\n{2,}/g, '\n').trim()
}
/** Quello che legge il telefono: senza la riga dei consigli, con «Watch:» letto come esito, poi pulito. */
export const forPhone = (text: string, codeLabel: string, outcomeLabel = 'Esito') => clean(outcomeForPhone(parseSteps(text).text, outcomeLabel), codeLabel)

export const MAX_CHUNK = 3500
/** Pezzi da leggere di fila, ognuno entro `max`, tagliati a fine frase; una frase più lunga si taglia a uno spazio. */
export function chunks(text: string, max = MAX_CHUNK): string[] {
  const frasi = text.trim().split(/(?<=[.!?…:;])\s+|\n+/).map(f => f.trim()).filter(Boolean)
  const out: string[] = []
  let cur = ''
  const flush = () => { if (cur) { out.push(cur); cur = '' } }
  for (const f of frasi) {
    let rest = f
    while (rest.length > max) {
      flush()
      const sp = rest.lastIndexOf(' ', max)
      const cut = sp > 0 ? sp : max
      out.push(rest.slice(0, cut).trim())
      rest = rest.slice(cut).trim()
    }
    if (cur && cur.length + 1 + rest.length > max) flush()
    cur = cur ? `${cur} ${rest}` : rest
  }
  flush()
  return out
}
/** La domanda con le opzioni numerate: «Deploy now? 1, yes. 2, no.». */
export const question = (q: Question) => [(approves(q) ?? q.text).trim(), ...q.options.map(o => `${o.n}, ${optionText(o.label)}.`)].join(' ')

// La velocità continua (SpeechRate.kt, slider approvato da Franz il 07/10 alle 22:06): da 0,5× a 2× a passi di 0,05,
// con uno scatto su 1× per ritrovare la velocità normale al tatto.
export const RATE_MIN = 0.5
export const RATE_MAX = 2
export const RATE_STEP = 0.05
export function snapRate(v: number): number {
  const c = Math.min(RATE_MAX, Math.max(RATE_MIN, v))
  if (Math.abs(c - 1) < 0.035) return 1
  return (Math.round(c / RATE_STEP) * 5) / 100
}
/**
 * Da dove parte chi non ha mai scelto una velocità (Franz, 12/11 16:34, con la schermata delle sue impostazioni: «voce di lettura e
 * velocità di lettura fossero di default le stesse che ho impostato io»): la sua, 1,25×. Come SpeechRate.DEFAULT.
 */
export const RATE_DEFAULT = 1.25
/** Il valore salvato portato sul passo; senza scelta o rovinato, quello di partenza. */
export function rateOf(saved: number | null | undefined): number {
  if (saved == null || !Number.isFinite(saved) || saved <= 0) return RATE_DEFAULT
  return snapRate(saved)
}
/**
 * La voce da cui parte chi non ne ha mai scelta una: quella di Franz sul telefono, `it-it-x-itc-local` dei servizi vocali Google, o
 * la stessa di rete, dove il browser la offre (i nomi possono avere un prefisso); altrove null, cioè la migliore italiana di
 * `rankVoices`. Come VoiceRules.preferred.
 */
export const VOICE_PREFERRED = 'it-it-x-itc'
export function preferredVoice(names: string[]): string | null {
  const has = (tail: string) => names.find(n => n.toLowerCase().includes(`${VOICE_PREFERRED}-${tail}`))
  return has('local') ?? has('network') ?? null
}
/**
 * La voce con cui si parte da quella salvata: mai scelta (null) la preferita; vuota = è stata scelta la predefinita; altrimenti
 * quella salvata. Come VoiceRules.start.
 */
export const startVoice = (saved: string | null, names: string[]): string | null => (saved == null ? preferredVoice(names) : saved === '' ? null : saved)
// Il giro del tocco sulla pillola (SpeechRate.kt; Franz, 08/10 19:50): un tocco passa alla velocità dopo, dopo 2× torna
// a 0,75×; tenuta premuta apre lo slider.
export const RATE_CYCLE = [0.75, 1, 1.25, 1.5, 1.75, 2]
export const nextRate = (v: number) => RATE_CYCLE.find(r => r > v + 0.001) ?? RATE_CYCLE[0]
/** Tutte le velocità dello slider, da 0,5 a 2 a passi di 0,05 (come SpeechRate.ALL). */
export const RATES: number[] = Array.from({ length: Math.round((RATE_MAX - RATE_MIN) / RATE_STEP) + 1 }, (_, i) => snapRate(RATE_MIN + i * RATE_STEP))
/** «1,35×» con la virgola della lingua. */
export const rateLabel = (r: number, loc: string): string => `${r.toLocaleString(loc, { maximumFractionDigits: 2 })}×`
/**
 * Prova 1391 (Franz, 27/11 11:38): l'etichetta più lunga dello slider; con le cifre tabulari è anche la più larga. La pillola del
 * valore ne riserva lo spazio e, trascinando, non cambia larghezza.
 */
export const widestRateLabel = (loc: string): string => RATES.map(r => rateLabel(r, loc)).reduce((a, b) => (b.length > a.length ? b : a))
/** Dove sta `v` sulla corsa dello slider, da 0 a 1: per il segno di 1×. */
export const rateFraction = (v: number) => (v - RATE_MIN) / (RATE_MAX - RATE_MIN)
/**
 * app-velocita-sotto-dito-28-11 (Franz 28/11 17:20): trascinando dalla pressione lunga la velocità parte da quella di adesso e cambia con lo
 * spostamento del dito da dove è partito, non con il punto della traccia sotto il dito: quando lo slider compare il valore non salta.
 * `width` è la corsa del pallino in px (come SpeechRate.fromDrag); fuori dalla corsa si ferma a 0,5× e a 2×, a passi di 0,05 con lo
 * scatto su 1×.
 */
export function rateFromDrag(start: number, dx: number, width: number): number {
  if (!(width > 0) || !Number.isFinite(dx)) return snapRate(start)
  return snapRate(start + (dx / width) * (RATE_MAX - RATE_MIN))
}

/** La voce dopo `current`: dalla predefinita alla prima, poi in ordine, dopo l'ultima di nuovo la predefinita (null). */
export function nextVoice(voices: string[], current: string | null): string | null {
  if (!voices.length) return null
  const i = current == null ? -1 : voices.indexOf(current)
  return current == null || i < 0 ? voices[0] : voices[i + 1] ?? null
}
export const voicePosition = (voices: string[], current: string | null) => (current == null ? 0 : voices.indexOf(current) + 1)

/** La prima riga del mini-controller: testo vero, senza markdown, senza «Esito:» e senza la riga per l'orologio. */
export function excerpt(text: string): string {
  const line = markdown(text).text.split('\n').map(l => l.trim()).find(l => l && !l.startsWith('Watch:'))
  return line ? line.replace(/^Esito:/, '').trim() : ''
}

/**
 * Le voci italiane dalla migliore (Franz, 05/10 16:54: «legge molto male»): senza una voce scelta Chrome prendeva eSpeak.
 * Prima la voce italiana predefinita dei servizi vocali Google, la stessa che usa l'app sul telefono, poi le altre Google
 * sul dispositivo, poi quelle di rete, poi le altre; eSpeak in fondo.
 */
export function rankVoices(names: string[]): string[] {
  const score = (n: string) => {
    const x = n.toLowerCase()
    if (x.includes('espeak')) return 9
    if (!x.includes('google')) return 5
    if (x.endsWith('-language')) return 0
    return x.includes('network') ? 2 : 1
  }
  return [...names].sort((a, b) => score(a) - score(b))
}

// app-web-parola-lettura-27-11 (Franz 27/11 11:50, «ok anche web»): la web legge per paragrafi come il telefono (Speech.speakBlocks), così
// la risposta letta mostra il paragrafo e la parola detta.
/** I paragrafi che si leggono e si mostrano durante la lettura, come Speech.blocksOf: senza la riga dei consigli, «Watch:» come esito, le tabelle come schede. */
export const readBlocks = (text: string, outcomeLabel = 'Esito'): AnswerBlock[] => answerBlocks(spokenTables(outcomeForPhone(parseSteps(text).text, outcomeLabel)))
/** Quello che la voce dice di un paragrafo: il codice si annuncia, il resto pulito (come SpeechText.forBlock). */
export const forBlock = (b: AnswerBlock, codeLabel: string): string => (b.kind === 'code' ? `${codeLabel}.` : clean(b.text, codeLabel))
export type ReadItem = { b: number; text: string }
/** I pezzi da leggere di fila, ognuno col suo paragrafo. */
export const readItems = (blocks: AnswerBlock[], codeLabel: string): ReadItem[] => blocks.flatMap((bl, i) => chunks(forBlock(bl, codeLabel)).map(text => ({ b: i, text })))
/** Le parole dei pezzi dello stesso paragrafo prima del pezzo `k`: la parola detta si conta da lì (come onRangeStart del telefono). */
export const wordsBefore = (items: ReadItem[], k: number): number => items.slice(0, k).filter(x => x.b === items[k]?.b).reduce((n, x) => n + wordCount(x.text), 0)
/** Il primo pezzo del paragrafo `block`, o dell'ultimo se non c'è. */
export const itemOf = (items: ReadItem[], block: number): number => { const k = items.findIndex(x => x.b >= block); return k < 0 ? Math.max(0, items.length - 1) : k }
