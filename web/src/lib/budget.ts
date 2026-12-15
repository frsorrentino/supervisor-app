import type { FdRuns, WeekOrigins } from './contract'

// app-home-affectui-15-12: le regole della striscia «Budget» della home (design docs/superpowers/specs/2026-12-15-home-affectui-design.md).
// Time Split (affectUI agent-time-split): dove è andata la quota della settimana, in tick colorati per origine. Token Budget
// (affectUI token-budget): i run di fable-director contro il gate 2× / 3×. Valori in punti di quota o rapporti, mai denaro.

/** La palette dei modelli (Franz 15/12 18:23): Opus resta l'arancio dell'app, gli altri come nel mockup; i token `--tint-*` (v3.css)
 *  hanno di giorno una tinta più scura dello stesso tono, che sul bianco tiene il contrasto 3:1 delle grafiche. */
export function modelColor(id: string | null | undefined): string {
  const m = (id ?? '').toLowerCase()
  if (m.includes('opus')) return 'var(--opus)'
  if (m.includes('sonnet')) return 'var(--tint-blue)'
  if (m.includes('fable')) return 'var(--tint-teal)'
  if (m.includes('haiku')) return 'var(--tint-green)'
  return 'var(--text2)'
}

export type Origin = 'requests' | 'automations' | 'sessions'
const ORIGINS: Origin[] = ['requests', 'automations', 'sessions']
/** Richieste blu, Automazioni ambra (l'ambra dell'app è «attivo / automazioni»), Sessioni teal. */
export const ORIGIN_COLOR: Record<Origin, string> = { requests: 'var(--tint-blue)', automations: 'var(--wait)', sessions: 'var(--tint-teal)' }

/**
 * I tick della striscia: `ticks` tacche divise fra le origini in proporzione ai punti, coi resti maggiori (la somma torna sempre),
 * nell'ordine richieste, automazioni, sessioni. Senza dato o a somma zero niente striscia: il blocco resta «% settimana».
 */
export function timeSplit(o: WeekOrigins | null | undefined, ticks = 40): { ticks: Origin[]; legend: { key: Origin; pts: number; share: number }[] } | null {
  if (!o) return null
  const pts = ORIGINS.map(k => Math.max(0, Number(o[k]) || 0))
  const sum = pts.reduce((a, b) => a + b, 0)
  if (sum <= 0) return null
  const exact = pts.map(p => (p / sum) * ticks)
  const n = exact.map(Math.floor)
  let left = ticks - n.reduce((a, b) => a + b, 0)
  for (const i of exact.map((e, i) => i).sort((a, b) => (exact[b] - n[b]) - (exact[a] - n[a]) || a - b)) { if (left <= 0) break; n[i]++; left-- }
  return {
    ticks: ORIGINS.flatMap((k, i) => Array<Origin>(n[i]).fill(k)),
    legend: ORIGINS.map((key, i) => ({ key, pts: pts[i], share: pts[i] / sum })),
  }
}

/** La parte della barra disegnata oltre il gate: dalla linea del gate alla cima, anche quando la barra è tagliata al tetto. */
const overOf = (ratio: number, warn: number, cap: number) => { const shown = Math.min(ratio, cap); return shown > warn ? (shown - warn) / shown : 0 }

export type Bar = { id: number; h: number; over: number; unmeasured: boolean; color: string }

/**
 * Le barre di Token Budget, una per run dal più vecchio: altezza = ratio sul tetto `cap` (oltre resta piena), `over` = la parte
 * della barra oltre il gate d'avviso, colore = il modello più usato. Un run senza misura è una barra vuota, mai zero. Senza
 * fable-director, senza l'op o senza run la tile non c'è (null).
 */
export function tokenBars(fd: FdRuns | null | undefined, cap = 4): { bars: Bar[]; warn: number; block: number; median: number | null; overN: number; unmeasuredN: number } | null {
  if (!fd || !fd.available || !fd.runs.length) return null
  const { warn, block } = fd.gate
  const bars = fd.runs.map((r): Bar => r.ratio == null
    ? { id: r.id, h: 0, over: 0, unmeasured: true, color: 'var(--text2)' }
    : { id: r.id, h: Math.min(r.ratio, cap) / cap, over: overOf(r.ratio, warn, cap), unmeasured: false, color: modelColor(r.models[0]) })
  const used = fd.runs.map(r => r.used_out).filter((x): x is number => x != null).sort((a, b) => a - b)
  const m = used.length >> 1
  const median = !used.length ? null : used.length % 2 ? used[m] : (used[m - 1] + used[m]) / 2
  return { bars, warn, block, median, overN: fd.runs.filter(r => r.ratio != null && r.ratio > warn).length, unmeasuredN: bars.filter(b => b.unmeasured).length }
}

/**
 * La striscia «Budget» (revisione finale, I1): Time Split e Token Budget sono indipendenti. Senza origini della settimana resta Token
 * Budget (e il tabellone tiene il suo terzo blocco); senza run resta Time Split; senza nessuna delle due niente striscia.
 */
export function budgetStrip(o: WeekOrigins | null | undefined, fd: FdRuns | null | undefined): { split: ReturnType<typeof timeSplit>; bars: ReturnType<typeof tokenBars> } | null {
  const split = timeSplit(o), bars = tokenBars(fd)
  return split || bars ? { split, bars } : null
}
