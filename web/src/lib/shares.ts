// Contratto 1.177 (app-ospite-12-12): gli accessi limitati di Franz e le conversazioni passate dell'ospite. Gemello di Shares.kt.

/** Le impostazioni di un accesso, come le scrive Franz in `share_create` e `share_set`. */
export type ShareSettings = {
  /** 1-100, la % della quota settimanale; null = senza tetto. */
  quota_week: number | null
  at_cap: 'avviso' | 'stop'
  new_sessions: boolean
  new_pratiche: boolean
  past: boolean
  /** `AAAA-MM-GG` o null = mai. */
  expires: string | null
  alerts: ('apertura' | 'tetto')[]
}

/** I default del relay: senza tetto, al tetto un avviso, tutto permesso, senza scadenza, i due avvisi. */
export const defaultShareSettings = (): ShareSettings =>
  ({ quota_week: null, at_cap: 'avviso', new_sessions: true, new_pratiche: true, past: true, expires: null, alerts: ['apertura', 'tetto'] })

export type ShareDevice = { uid: string; name: string; paired_at?: number | null }
export type ShareEntry = {
  name: string; folder: string; since?: number | null; last_used?: number | null; week_pct?: number | null
  settings: ShareSettings; devices: ShareDevice[]; invite_open: boolean
}
/** `qr` è il testo da disegnare (l'oggetto di `pair-qr.json` con `m: guest`). */
export type ShareInvite = { qr: string; expiresAt: number }
export type PastConversation = { id: string; cwd: string; folder: string; at: number; title?: string | null }

function parse(text: string | null | undefined): unknown {
  if (!text) return null
  try { return JSON.parse(text) } catch { return null }
}

export function shareEntries(text: string | null | undefined): ShareEntry[] {
  const a = parse(text)
  if (!Array.isArray(a)) return []
  return a.filter(e => e && typeof e.name === 'string' && typeof e.folder === 'string').map(e => ({
    name: e.name, folder: e.folder, since: e.since ?? null, last_used: e.last_used ?? null, week_pct: e.week_pct ?? null,
    settings: { ...defaultShareSettings(), ...(e.settings ?? {}) }, devices: Array.isArray(e.devices) ? e.devices : [], invite_open: e.invite_open === true,
  }))
}

export function shareInvite(text: string | null | undefined): ShareInvite | null {
  const o = parse(text) as { invite?: { qr?: unknown; expires_at?: unknown } } | null
  const inv = o?.invite
  if (!inv || !inv.qr || typeof inv.qr !== 'object' || typeof inv.expires_at !== 'number') return null
  return { qr: JSON.stringify(inv.qr), expiresAt: Math.floor(inv.expires_at) }
}

export function pastConversations(text: string | null | undefined): PastConversation[] {
  const a = parse(text)
  if (!Array.isArray(a)) return []
  return a.filter(c => c && typeof c.id === 'string' && typeof c.cwd === 'string' && typeof c.at === 'number')
}

/** Il tempo che resta al QR, «m:ss»; «0:00» quando è scaduto. */
export function inviteLeft(expiresAt: number, now: number): string {
  const s = Math.max(0, Math.floor(expiresAt - now))
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
}
