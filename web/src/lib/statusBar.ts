// app-barra-ibrida-28-11 (Franz 28/11, H1 di dalla-master/barra-ibrida-28-11.html; la barra C sottile di app-barra-stato-28-11 era «troppo
// stretta e non buona esteticamente»): sotto il titolo delle sessioni e del foglio aperto della master la capsula della riga di icone di
// prima (IconRow: alta 50, la pillola elastica del Rubber dock, il nome sulla scheda aperta, i numeri), con dentro, dopo un separatore
// sottile, lo stato: modello · effort, la quota delle 5 ore e l'anellino del contesto, che aprono Dettagli. Qui le regole che non sono
// disegno, uguali sul telefono (StatusBar.kt): i colori e quanto si riduce lo stato con poco spazio, finché la riga ci sta (come fit() del
// mockup): prima via l'effort, poi il testo più piccolo, poi il nome del modello (resta in Dettagli), infine le percentuali. Le icone coi
// numeri restano sempre; mai a capo, mai tagliato.
// Franz, dal telefono: «non mi piace la batteria, oltre che non capisco cosa rappresenti»: la quota è un orologio e «5h 11%», quanto è
// usato, come la pillola di Utilizzo; ambra dal 70 %, rossa dal 90 %.
import { CHIP_FROM } from './sessionBottom'

/** I passi, uno dopo l'altro: tutto; senza effort; il testo più piccolo; senza il modello; senza le percentuali. */
export type BarStep = 'full' | 'noEffort' | 'small' | 'noModel' | 'noPct'
export const STEPS: readonly BarStep[] = ['full', 'noEffort', 'small', 'noModel', 'noPct']

/** Geist Mono: ogni carattere è largo 0,6 della sua altezza (misurato nel browser, uguale a 400 e a 500). */
export const ADV = 0.6
/**
 * Lo stato: 15 px, e 14 dal passo «small»; fra modello, quota e anellino 16, poi 12. app-barra-leggibile-28-11 (Franz 28/11 21:54, «la barra
 * notifiche, per le icone e lo stato, è un po' troppo scuro e difficile da leggere, in particolare nello stato. Meglio anche un po' più
 * grande»): mai sotto 14 (prima 11 e 10, più piccolo delle icone); gli spazi come la variante C di dalla-master/barra-senza-capsula.html
 * (prima 9 e 6).
 */
// app-barra-leggibile-28-11, prova 1486 (Franz 28/11 23:08, «barra notifiche: un po' troppo, serve via di mezzo, leggermente più piccole e grigio poco meno chiaro»): a metà strada fra la 0.2.2477 e la
// 0.2.2483, il testo a 14 e 13, gli spazi 12 e 8 (sulla griglia di 4).
export const TEXT = 14
export const TEXT_SMALL = 13
export const ITEM_GAP = 12
export const ITEM_GAP_SMALL = 8
/**
 * Il tocco dello stato, che apre Dettagli: 6 prima e 6 in fondo. app-barra-senza-capsula-28-11 (Franz 28/11 22:04, «ok con riga», variante C):
 * niente più capsula né separatore (prima 4 di margine, la riga da 1 e 10 dopo).
 */
export const SEP = 6
export const END = 6
/** L'orologio della quota e l'anellino del contesto, da 15 come nella variante C (prima 12); fra il glifo e il suo testo 5 (prima 3). */
// app-barra-leggibile-28-11, prova 1486: l'orologio e l'anellino da 14, a 4 dal loro testo.
export const GLYPH = 14
export const GLYPH_GAP = 4
/**
 * La riga: i margini del titolo, 12 nelle sessioni (ROW_PAD) e 16 nel foglio della master (SHEET_PAD). app-barra-senza-capsula-28-11: senza
 * capsula la prima icona sta sul margine (la scheda, larga coi suoi 7 per lato, comincia 7 prima, TAB_PAD) e il testo dello stato finisce
 * sul margine (il suo tocco va 6 oltre, END). La riga è alta 44, la pillola da 40 al centro, e sotto la linea sottile.
 */
export const ROW_PAD = 12
export const TAB_PAD = 7
export const ROW_H = 44
/**
 * app-barra-larga-28-11 (Franz 28/11 19:43, «la barra delle notifiche facciamola sempre width 100% con allineamento icone a sinistra e stato
 * a destra»): le schede a sinistra e lo stato a destra, lo spazio libero in mezzo. Nelle sessioni i margini restano 12, come il campo;
 * app-testata-spazi-28-11: nel foglio della master 16, allineata al glifo del titolo (app-barra-senza-capsula-28-11: la prima icona).
 */
export const SHEET_PAD = 16
/** Un margine per gli arrotondamenti del disegno: meglio un passo prima che un testo che tocca il bordo. */
export const SAFE = 2

/**
 * app-barra-leggibile-28-11, app-barra-senza-capsula-28-11: senza capsula la barra sta sul fondo del foglio (--s1) o della pagina (--bg).
 * Prova 1486 (Franz 23:08, «un po' troppo, serve via di mezzo»): i grigi a metà strada fra la 0.2.2477 (tutto --tx2, #9B9B9B) e la 0.2.2483
 * (testo --tx, icone #D5D5D5, glifi #C9C9C9): il testo dello stato e i numeri --tx al 50 % col grigio --tx2 (TEXT_MIX, #C5C5C5, 10,9:1 sul
 * foglio), le icone al 35 % (ICON_MIX, #B8B8B8, 9,5:1), i glifi al 30 % (GLYPH_MIX, #B4B4B4, 9,1:1). L'ambra e il rosso, dal 70 % e dal
 * 90 %, tornano i token, --wait e --red: la soglia ora è 4,5:1 (la richiesta di Franz vince sul 7:1 della scheda), e ci stanno anche di
 * giorno (il più basso, il rosso sulla pagina di giorno, 4,8:1; di notte il rosso 6,2:1).
 */
export const TEXT_MIX = 0.5
export const ICON_MIX = 0.35
export const GLYPH_MIX = 0.3
/** Il binario dell'anellino del contesto: --s3 spinto verso --tx2 del 22 % (#3D3D3D di notte, come la variante C). */
export const TRACK_MIX = 0.22

const rgb = (c: string): number[] => { const n = parseInt(c.slice(1), 16); return [(n >> 16) & 255, (n >> 8) & 255, n & 255] }
/** Il colore `a` (#RRGGBB) spinto verso `b` di `t`, in sRGB come color-mix(in srgb): #RRGGBB. */
export function mix(a: string, b: string, t: number): string {
  const x = rgb(a), y = rgb(b)
  return '#' + x.map((v, i) => Math.round(v * (1 - t) + y[i] * t).toString(16).padStart(2, '0')).join('').toUpperCase()
}
const channel = (v: number): number => { const c = v / 255; return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4 }
const luminance = (c: string): number => { const [r, g, b] = rgb(c).map(channel); return 0.2126 * r + 0.7152 * g + 0.0722 * b }
/** Il contrasto WCAG 2 fra due colori #RRGGBB, da 1 a 21. */
export function contrast(a: string, b: string): number {
  const x = luminance(a), y = luminance(b)
  return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05)
}

export type BarTone = 'neutral' | 'warn' | 'alert'
/** La quota delle 5 ore, quanto è usato: ambra dal 70 %, rossa dal 90 %. */
export const QUOTA_WARN = 70
export const QUOTA_ALERT = 90
export const quotaTone = (used: number): BarTone => (used >= QUOTA_ALERT ? 'alert' : used >= QUOTA_WARN ? 'warn' : 'neutral')
/** L'anellino del contesto è ambra dal 70 %, come il chip «Contesto N% · Handoff» (sessionBottom.CHIP_FROM). */
export const ringTone = (ctx: number): BarTone => (ctx >= CHIP_FROM ? 'warn' : 'neutral')

/** Quello che lo stato scrive del modello: modello · effort; dal secondo passo il modello solo; dal quarto niente (resta in Dettagli). */
export function modelText(model: string | null, effort: string | null, step: BarStep): string {
  if (step === 'noModel' || step === 'noPct') return ''
  if (step === 'full') return [model, effort].filter(Boolean).join(' · ')
  return model ?? ''
}

export type BarParts = {
  model: string | null
  effort: string | null
  /** La quota delle 5 ore usata, in %; null senza quota. Si scrive «5h 11%». */
  used: number | null
  /** Il contesto in %; null senza. */
  ctx: number | null
}

const mono = (chars: number, size: number, scale: number): number => chars * ADV * size * scale
/** Il testo della quota, «5h 11%», come la pillola di Utilizzo. */
export const quotaText = (used: number): string => `5h ${Math.round(used)}%`

/** La larghezza dello stato al passo `step`: il separatore, modello, quota e anellino coi loro spazi, il margine in fondo. */
export function statusWidth(step: BarStep, p: BarParts, scale = 1): number {
  const small = step !== 'full' && step !== 'noEffort'
  const size = small ? TEXT_SMALL : TEXT
  const pct = step !== 'noPct'
  const w: number[] = []
  const m = modelText(p.model, p.effort, step)
  if (m) w.push(mono(m.length, size, scale))
  if (p.used != null) w.push(GLYPH + (pct ? GLYPH_GAP + mono(quotaText(p.used).length, size, scale) : 0))
  if (p.ctx != null) w.push(GLYPH + (pct ? GLYPH_GAP + mono(`${Math.round(p.ctx)}%`.length, size, scale) : 0))
  if (!w.length) return 0
  return SEP + END + w.reduce((a, b) => a + b, 0) + (w.length - 1) * (small ? ITEM_GAP_SMALL : ITEM_GAP)
}

/**
 * Quanto deve essere larga la riga per il passo `step`, con le schede larghe `tabs` e i margini del titolo `pad` (ROW_PAD nelle sessioni,
 * SHEET_PAD nel foglio della master): la prima scheda comincia TAB_PAD prima del margine, il tocco dello stato finisce END dopo.
 */
export const barNeeds = (step: BarStep, tabs: number, p: BarParts, scale = 1, pad = ROW_PAD): number =>
  pad - TAB_PAD + pad - END + tabs + statusWidth(step, p, scale) + SAFE

/**
 * Il passo dello stato nella riga larga `width` (px CSS sul web, dp sul telefono), con le schede larghe `tabs` a riposo col nome più lungo
 * aperto (così il passo non cambia aprendo e chiudendo le schede) e la scala del testo `scale` (sul telefono quella di sistema; sul web 1):
 * il primo che ci sta per intero; se non ci sta niente, l'ultimo. Con «Opus 5 · high», «5h 11%» e «34%» lo stato è largo 257 a tutto, 198
 * senza effort, 181 col testo piccolo, 126 senza modello, 48 coi soli glifi (app-barra-leggibile-28-11, prova 1486; nella 0.2.2483 282, 219,
 * 202, 140, 54, nella 0.2.2477 214, 168, 153, 111, 51). Nel foglio della master (SHEET_PAD) la riga vuole 8 in più.
 * app-barra-leggibile-28-11: `tabs` sono le schede chiuse e `name` il nome più lungo con lo spazio davanti. Prima i numeri, poi i nomi, poi
 * il modello: finché lo stato coi numeri ci sta insieme al posto del nome più lungo, il passo più alto così, e il posto resta riservato
 * come prima (il passo non cambia aprendo le schede); se no lo stato senza modello, e il nome della scheda aperta si vede solo se ci sta
 * (nameRoom); se no i soli glifi. Coi numeri da 14 a 360 il posto del nome più lungo, 67, li toglieva anche a tendina chiusa.
 */
export function barStep(width: number, tabs: number, p: BarParts, scale = 1, pad = ROW_PAD, name = 0): BarStep {
  const fits = (s: BarStep, t: number) => barNeeds(s, t, p, scale, pad) <= width
  return STEPS.find((s) => s !== 'noPct' && fits(s, tabs + name)) ?? (fits('noModel', tabs) ? 'noModel' : 'noPct')
}

/** app-barra-leggibile-28-11: quanto resta nella riga, al passo `step`, per il nome della scheda aperta (col suo spazio davanti). */
export const nameRoom = (width: number, tabs: number, p: BarParts, step: BarStep, scale = 1, pad = ROW_PAD): number =>
  width - barNeeds(step, tabs, p, scale, pad)
