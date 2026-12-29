// Il foglio della master (app-posizioni-sistema-27-11 gruppo 4; proposta B «Foglio» in dalla-master/posizioni-2026-11-27, mockup
// m/b-foglio.html): sale dal basso con tre misure, riga (la riga della master con il suo stato e ▶, e il campo: circa 170 px con la
// maniglia), metà e intera, uguali a ogni larghezza. Trascinato dalla maniglia o dalla sua riga segue il dito, oltre la riga e oltre
// l'intera con l'elastico; al rilascio la velocità si proietta come nei fogli di iOS (decelerazione 0,998) e il foglio scatta alla
// misura più vicina al punto proiettato, con la molla senza rimbalzo della master (MasterGestures: rigidità 300, smorzamento
// critico, gesture.landSpring). Il tocco sulla riga passa alla misura dopo (riga → metà → intera → riga, come il mockup); Esc, e ↓ a
// campo vuoto o senza fuoco, riportano alla riga. Le stesse regole in Kotlin (rules/MasterSheet.kt). Le misure sono altezze dal
// fondo del posto che lo contiene, in px CSS (sul telefono in dp); le velocità in px al secondo, positive verso l'alto.

import { ANGOLO } from './angoli'

export type Stop = 'row' | 'half' | 'full'
export const STOPS: readonly Stop[] = ['row', 'half', 'full']

/** La riga prima di misurarla: la riga della master e il campo (app-maniglia-28-11: senza la fascia della maniglia, 24 px in meno). */
export const ROW_PX = 146
/**
 * app-foglio-master-testata-28-11 (Franz 28/11 14:37, «tra la master e l'header supervisor c'è un po' di spazio che non dovrebbe esserci»):
 * all'intera il foglio arriva alla barra dell'app, senza stacco; prima restavano 8 px e sotto si vedeva una riga della home.
 */
export const GAP_PX = 0
/**
 * app-bordo-master-30-11 (Franz 30/11 11:35, «vorrei che il bordo della master sia equidistante dal bordo del campo di testo, con la
 * curvatura giusta»): la pillola del campo sta a FIELD_GAP dal bordo del foglio a sinistra, a destra e in fondo (prima in fondo 4 px oltre
 * i 760 di larghezza). Le stesse regole in Kotlin (rules/MasterSheet.kt).
 */
export const FIELD_GAP = 12
/**
 * Il raggio dei quattro angoli del foglio, a ogni misura (app-anello-angoli-28-11: anche all'intera, e anche in basso). Era 22.
 * app-bordo-master-30-11: in basso concentrico alla pillola del campo, il suo raggio (bordoMaster.ANGOLO_PX) più la distanza, 24 + 12 = 36;
 * Franz 30/11 12:40, «usiamo lo stesso grado di arrotondamento anche agli angoli sopra della master»: lo stesso raggio anche in alto, dove
 * l'intestazione resta dentro la curva (a 16 dal bordo a sinistra, il chevron a 9 a destra, il contenuto da 4 a 8 sotto la cima).
 */
// app-angoli-uniformi-03-12: il raggio unico (angoli.ts) su tutti e quattro gli angoli, come colonne, schede e campo; non più concentrico.
export const CORNER = ANGOLO
/**
 * app-player-sopra-campo-30-11 (Franz 30/11 14:56, «Sopra il campo»): nel foglio aperto il lettore della voce sta subito sopra il campo, nel
 * suo posto (la conversazione sale, niente resta coperto), a FIELD_GAP dal bordo ai lati come il campo; i suoi angoli sono concentrici a
 * quelli del foglio, il raggio del foglio meno la distanza, come quelli del campo: 36 − 12 = 24. Le stesse regole in Kotlin.
 */
// app-angoli-uniformi-03-12: il raggio unico, come il foglio (il campo dal 29/12 è una pillola, app-campo-pillola-29-12).
export const READER_CORNER = ANGOLO
/** Fra il lettore e il campo sotto di lui la stessa distanza che fra il campo e il bordo. */
export const READER_GAP = FIELD_GAP
/**
 * app-master-colonna-plancia-30-11 (Franz 30/11 15:15, «Quinta colonna»): sulla plancia senza finestre di sessione la master è l'ultima
 * colonna, con la cima, l'altezza, la larghezza e la distanza delle altre. In alto ha i loro angoli (le schede da 14, Plancia.svelte `.col`),
 * in basso resta concentrica al campo (CORNER), come le colonne delle sessioni (Desk.svelte).
 */
export const COLUMN_TOP = ANGOLO
/**
 * Con la master in colonna ogni colonna della plancia, la master compresa, è larga almeno 360 px (Franz 30/11 19:02, «Almeno 360 px»: a
 * 293 px la riga di una sessione tagliava il ✋ e la freccia). Le colonne della home che non stanno scendono in fondo all'ultima, come oggi:
 * a 1536 px tre e la master, da 1872 px quattro e la master.
 */
export const PLANCIA_COL = 360
/** Lo stacco fra le colonne della plancia e dai suoi bordi (Plancia.svelte, `.cols`: gap e padding). */
export const PLANCIA_GAP = 12
/** Quante colonne della home stanno sulla plancia larga `width`, con la master in colonna o senza (`col` px l'una senza). */
export function planciaCols(width: number, homeCols: number, master: boolean, col = 360): number {
  if (!master) return Math.max(1, Math.min(homeCols, Math.floor(width / col)))
  // N colonne da PLANCIA_COL con uno stacco fra l'una e l'altra e uno per lato: N · PLANCIA_COL + (N + 1) · PLANCIA_GAP ≤ width. Una è la master.
  const all = Math.floor((width - PLANCIA_GAP) / (PLANCIA_COL + PLANCIA_GAP))
  return Math.max(1, Math.min(homeCols, all - 1))
}
/**
 * Senza altre sessioni in colonna la master è doppia (Franz 17/12 via master: «la master doveva occupare 2 colonne attuali e le altre 3
 * rimanere della loro dimensione», «sacrificando Lavori, che va sotto Bacheca»). Solo con la master e con tutte le colonne della home
 * in vista: allora Lavori lascia la sua e la master la prende. Questa è la misura delle altre, in px, la stessa di oggi; altrimenti null.
 */
/** La voce che si apre e si chiude dentro una colonna (Lavori sotto Bacheca). */
export type PlanciaFold = { open: boolean; toggle: () => void }
export function planciaSide(width: number, homeCols: number, master: boolean): number | null {
  if (!master || planciaCols(width, homeCols, master) < homeCols) return null
  const cols = homeCols + 1
  return (width - (cols + 1) * PLANCIA_GAP) / cols
}
/**
 * app-anello-angoli-28-11 (Franz 28/11 17:45, «quando la master è ingrandita, mantenesse le rotondità degli angoli»): il foglio sta a 8 px dai
 * lati e dal fondo del posto che lo contiene (la zona sicura in fondo la toglie già #app), così i quattro angoli tondi si vedono a ogni
 * misura e l'anello della master li gira tutti, attorno al campo. In alto niente stacco (GAP_PX): all'intera il foglio tocca la barra
 * dell'app e negli angoli tondi si vede quello che c'è sotto la barra, come ai lati.
 */
export const INSET_PX = 8
/**
 * Metà: il foglio alto il 62 % del posto. Era il 58 % del mockup approvato (m/b-foglio.html, `meta: H * .42`); con la barra di stato
 * (app-barra-stato-28-11) e la maniglia nella sua fascia (app-foglio-master-testata-28-11) la testata aperta è cresciuta di 39 px, e al
 * 62 % alla conversazione della master tornano circa 200 px a 360 × 780, fra la barra, i chip delle Azioni e il campo.
 */
export const HALF_SHARE = 0.62
/** La decelerazione di iOS per millisecondo (UIScrollView.DecelerationRate.normal). */
export const RATE = 0.998
/** L'elastico oltre la riga e oltre l'intera: la costante di UIScrollView. */
export const RUBBER = 0.55
/** La molla della master, senza rimbalzo: rigidità 300 (MasterGestures.SIDE_SPRING_STIFFNESS), massa 1. */
export const STIFFNESS = 300
/** La preferenza unica: l'ultima misura del foglio (prima erano sei, cm.master_*). */
export const PREF = 'cm.master_sheet'

/** Le altezze delle tre misure. */
export type Anchors = Record<Stop, number>

/**
 * Le tre altezze dentro `avail` (l'altezza del posto, sotto la barra in alto): la riga è `row`, misurata; l'intera tutto meno lo
 * stacco; la metà il 62 % del posto (HALF_SHARE), mai sotto la riga né sopra l'intera. In un posto troppo basso coincidono con la riga.
 */
export function anchors(avail: number, row: number, gap = GAP_PX): Anchors {
  const r = Math.max(0, row)
  const full = Math.max(r, avail - gap)
  const half = Math.min(full, Math.max(r, avail * HALF_SHARE))
  return { row: r, half, full }
}

/** Dove arriverebbe il foglio rallentando come iOS: posizione + (v / 1000) · 0,998 / (1 − 0,998), cioè v · 0,499 s. */
export const project = (pos: number, v: number, rate = RATE): number => pos + ((v / 1000) * rate) / (1 - rate)

/** La misura più vicina a un'altezza; a pari distanza la più bassa. */
export function nearest(a: Anchors, h: number): Stop {
  let best: Stop = 'row'
  for (const s of STOPS) if (Math.abs(a[s] - h) < Math.abs(a[best] - h)) best = s
  return best
}

/** Al rilascio: la misura più vicina al punto proiettato. */
export const snap = (a: Anchors, h: number, v: number): Stop => nearest(a, project(h, v))

/** L'elastico di iOS: `over` px oltre il bordo diventano meno, mai più di `dim`. */
export const band = (over: number, dim: number, k = RUBBER): number => (over <= 0 || dim <= 0 ? 0 : (1 - 1 / ((over * k) / dim + 1)) * dim)

/** L'altezza col dito: libera fra `lo` e `hi`, oltre con l'elastico (`dim`: l'altezza del posto). */
export function rubber(h: number, lo: number, hi: number, dim: number, k = RUBBER): number {
  if (h < lo) return lo - band(lo - h, dim, k)
  if (h > hi) return hi + band(h - hi, dim, k)
  return h
}

/** Il tocco sulla riga: alla misura dopo, e dall'intera di nuovo alla riga. */
export const tap = (s: Stop): Stop => (s === 'row' ? 'half' : s === 'half' ? 'full' : 'row')

/** ↑ sulla riga del foglio: una misura più su; dall'intera resta lì. */
export const up = (s: Stop): Stop => (s === 'row' ? 'half' : 'full')

/** La preferenza letta: una misura nota, altrimenti la riga. */
export const readStop = (raw: string | null | undefined): Stop => (raw === 'half' || raw === 'full' ? raw : 'row')

// app-posizioni-sistema-27-11, prova 1447 (Franz: «sembra quasi che si sta alzando solo l'header»; «una sfumatura verso il nero tra il
// bordo della master superiore e la home e qualche animazione di movimento che fa comprendere bene l'azione di sovrapposizione»): il
// foglio è un blocco solo, testata e conversazione insieme; la home dietro si vela e arretra mentre lui sale, e sopra il bordo c'è un'ombra.

/**
 * app-barra-ibrida-28-11 (Franz 16:41, «non dispone in modo centrato il titolo o non stringe in altezza l'header per sfruttare lo spazio
 * avanzato»): aperto, senza l'ultimo esito, la riga del titolo si stringe di LIFT px («Master», ▶ e ⋮ al centro di una riga sola) e la
 * capsula sale sotto di lei. Cresce coi primi LIFT px di corsa dalla riga, così niente salta; la misura «riga» del foglio non cambia.
 * app-testata-spazi-28-11 (Franz 28/11 20:02, «l'header della master ancora non mi sembra equilibrato, aggiungiamo un po' di padding?»):
 * 4 invece di 12, su una griglia di 4. La riga resta alta 52 e il suo contenuto, alto 44 come i tasti, comincia HEAD_TOP sotto la cima del
 * foglio e aperto sale di 4; la parte che si muove le sale sotto di 4 e la capsula le sta subito sotto. Aperto: 16 sopra il titolo, 12 fra
 * il titolo e la capsula, 16 sotto la capsula; ai lati 16, la capsula allineata al glifo del titolo e il chevron a 16 dal bordo destro. Alla
 * riga titolo ed esito stanno a 12 dalla cima e dal campo. Prima: 10, 16, 8. app-barra-senza-capsula-28-11 (variante C): senza capsula
 * la riga della barra è alta 44 (statusBar.ROW_H), la pillola da 40 al centro, 12 sotto il titolo, e la linea sottile subito sotto.
 */
export const LIFT = 4
/** app-testata-spazi-28-11: alla riga il contenuto della riga del titolo, alto 44, comincia 8 sotto la cima del foglio; aperto 4. */
export const HEAD_TOP = 8
/**
 * app-maniglia-28-11 (Franz 17:09, «ok, chevron nella riga del titolo»): al posto della maniglia, in fondo alla riga del titolo, un chevron
 * che guarda dove porta un tocco: su alla riga e a metà, giù all'intera; mentre il foglio si muove gira con l'altezza, di 180 gradi fra la
 * metà e l'intera.
 */
export const chevron = (a: Anchors, h: number): number => (a.full <= a.half ? (h >= a.full ? 180 : 0) : 180 * Math.min(1, Math.max(0, (h - a.half) / (a.full - a.half))))
export const lift = (a: Anchors, h: number): number => Math.min(LIFT, Math.max(0, h - a.row))

/** Quanto è salito il foglio: 0 alla riga, 1 all'intera. Guida il velo, l'arretramento della home e l'ombra sopra il bordo. */
export function progress(a: Anchors, h: number): number {
  if (a.full <= a.row) return 0
  return Math.min(1, Math.max(0, (h - a.row) / (a.full - a.row)))
}

/** Il velo nero sulla home all'intera: 40 %. */
export const DIM_MAX = 0.4
/** La home arretra fino a 0,96 all'intera, dal centro in alto. */
export const RECEDE = 0.04
/** L'ombra sopra il bordo del foglio: nero che sfuma verso l'alto, dal 30 % alla riga al 55 % all'intera, alta SHADE_PX. */
export const SHADE_MIN = 0.3
export const SHADE_MAX = 0.55
export const SHADE_PX = 40

export type Cues = { dim: number; scale: number; shade: number }

/**
 * Il velo sulla home, la sua scala e l'ombra sopra il bordo per l'avanzamento `p`. Con il movimento ridotto la home non arretra: restano
 * il velo e l'ombra, che non si muovono.
 */
export function cues(p: number, reduced = false): Cues {
  const q = Math.min(1, Math.max(0, p))
  return { dim: DIM_MAX * q, scale: reduced ? 1 : 1 - RECEDE * q, shade: SHADE_MIN + (SHADE_MAX - SHADE_MIN) * q }
}

/**
 * La conversazione rigida (prova 1447): quanta tenerne ferma (px) all'inizio di un movimento, col foglio alto `h`, partito da `from`,
 * verso `to` (null quando lo tiene il dito). Dalla riga, dove non se ne vede niente, quanta se ne vedrà all'arrivo (col dito, alla misura
 * sopra): sale tutta insieme alla testata e il campo la copre finché non arriva. Altrimenti quanta se ne vede adesso: scendendo resta
 * rigida e passa sotto il campo; salendo si allunga col foglio e l'ultimo messaggio resta sopra il campo, perché sotto l'ultimo non c'è
 * altro da mostrare (alzarla tutta subito farebbe saltare quello che si vede). Da fermo torna alta quanto si vede.
 */
export function freezeAt(a: Anchors, h: number, from: Stop, to: Stop | null): number {
  const vis = (x: number) => Math.max(0, x - a.row)
  return h <= a.row + 0.5 ? vis(a[to ?? up(from)]) : vis(h)
}

/** Esc riporta sempre alla riga; ↓ solo a campo vuoto o col fuoco fuori dal campo. */
export const toRow = (key: string, inField: boolean, fieldEmpty: boolean): boolean => key === 'Escape' || (key === 'ArrowDown' && (!inField || fieldEmpty))

/**
 * La molla d'arrivo senza rimbalzo (MasterGestures.land, gesture.landSpring): x(t) = (x0 + (v0 + ω·x0)·t)·e^(−ωt), x0 la distanza
 * dall'arrivo. Torna la distanza e la velocità al tempo `t` (s).
 */
export function settleAt(from: number, v: number, w: number, t: number): { x: number; v: number } {
  const e = Math.exp(-w * t), b = v + w * from
  return { x: (from + b * t) * e, v: (b - w * (from + b * t)) * e }
}
