import type { Session } from './contract'
import { lang } from './lang'
import { waitingSince } from './kpi'

// app-home-affectui-15-12 (affectUI agent-fleet, design docs/superpowers/specs/2026-12-15-home-affectui-design.md §1): la card della
// sessione nella flotta dice quanta quota della settimana ha usato (contratto 1.178, `w7_share`, punti di w7 dell'account) e se
// aspetta Franz. Valori in punti di quota, mai denaro; senza dato niente etichetta, mai «0».

/** «2,4% sett» («2.4% wk» in inglese); null senza dato. */
export function shareLabel(v: number | null | undefined): string | null {
  if (v == null) return null
  const n = (Math.round(v * 10) / 10).toFixed(1).replace(/\.0$/, '')
  return lang === 'en' ? `${n}% wk` : `${n.replace('.', ',')}% sett`
}

/** Il pieno della barra del ramo: i punti della sessione sulla settimana dell'account, da 0 a 1. */
export function shareFill(v: number | null | undefined, w7: number | null | undefined): number {
  if (v == null || w7 == null || w7 <= 0) return 0
  return Math.min(1, Math.max(0, v / w7))
}

/** La sessione aspetta Franz: una domanda aperta o una fermata (needs_you, ok a fine turno), come il gruppo «waiting» di summary. */
export const needsYou = (s: Session): boolean => waitingSince(s) != null
