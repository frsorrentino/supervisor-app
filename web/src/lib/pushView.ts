// Quello che il service worker mostra di una push: sta da solo perché sw.ts non divida codice con l'app (un service
// worker classico non può importare moduli); emoji.ts è puro e piccolo, il bundler lo include.
import { stripEmoji } from './emoji'

export type Payload = {
  kind?: string; title?: string; body?: string; session?: string | null; key?: string
  /** Contratto 1.56: titolo e corpo senza segreti, quando il relay ha nascosto qualcosa. */
  preview?: { title?: string; body?: string } | null
  /** Contratto 1.62: Franz è al PC su quella sessione, senza suono né vibrazione. */
  quiet?: string | boolean
  /** Contratto 1.160: il ref e l'attesa della voce, per chiudere le sue notifiche con `attention_closed`. */
  ref?: string | null; wid?: string | null
  /** Contratto 1.202: le voci chiuse nelle ultime 24 ore, dalla più recente; assente se non ce n'è. */
  closed?: unknown
} | null

/** Una voce chiusa: via i suoi avvisi nati prima di `at` (epoch s, orologio del PC). */
export type Closed = { ref?: string | null; wid?: string | null; at: number }
type Data = { ref?: string | null; wid?: string | null; at?: number | null } | null
type Shown = { tag: string; data: unknown; close(): void }
/** La parte di ServiceWorkerRegistration che serve qui. */
export type Tray = { getNotifications(f?: { tag?: string }): Promise<Shown[]>; showNotification(title: string, o: NotificationOptions): Promise<void> }

/** Quello che il service worker mostra: il tocco apre la sessione (`/#<nome>`, come i link della web app). */
/** Contratto 1.68: le interruzioni con l'avviso forte (copia di STRONG in strongAlert.ts, il service worker sta da solo). */
const STRONG = ['question', 'needs_you', 'turn_blocking', 'turn_failed', 'quota_limit', 'attention_reminder']

/**
 * Contratto 1.160 (app-per-te-ordine-23-11): `attention_closed` dice che una voce ha avuto risposta altrove. Le notifiche già mostrate
 * della stessa voce (stesso ref o wid nei loro dati) si chiudono e al loro posto non ne compare un'altra (Franz, 02/01/2027). Dal
 * contratto 1.202 i browser non la ricevono più: le voci chiuse arrivano in `closed`, dentro la push dopo.
 */
export const isClosed = (p: Payload): boolean => p?.kind === 'attention_closed'
export const sameItem = (data: { ref?: string | null; wid?: string | null } | null | undefined, p: Payload): boolean => {
  const ids = [p?.ref, p?.wid].filter((x): x is string => !!x)
  return !!data && ids.some(id => data.ref === id || data.wid === id)
}

/** Il secondo in cui è nato un avviso: la key dell'evento, che è il suo tag, comincia con quello. */
const bornAt = (key: string | undefined): number | null => { const m = /^(\d+)_/.exec(key ?? ''); return m ? Number(m[1]) : null }

/**
 * Chiude gli avvisi di queste voci nati PRIMA della chiusura: turni e richieste hanno per ref il nome della sessione, e un avviso
 * nuovo della stessa sessione deve restare. Di un avviso senza ora non si sa, e resta.
 */
export async function closeItems(tray: Tray, closed: Closed[]): Promise<void> {
  for (const n of await tray.getNotifications()) {
    const d = n.data as Data, born = d?.at ?? bornAt(n.tag)
    if (born != null && closed.some(c => born < c.at && sameItem(d, c))) n.close()
  }
}

const closedIn = (p: Payload): Closed[] => {
  if (isClosed(p)) return [{ ref: p?.ref, wid: p?.wid, at: bornAt(p?.key) ?? Infinity }]
  return Array.isArray(p?.closed) ? p.closed.filter((c): c is Closed => typeof c?.at === 'number') : []
}

/** Safari toglie l'iscrizione a chi riceve una push e non mostra niente; su iPhone ogni browser è Safari. */
const webkit = (ua: string): boolean => /AppleWebKit/.test(ua) && !/Chrome|Chromium|Android/.test(ua)

const ICON = { icon: '/icon-192.png', badge: '/icon-192.png' }

/** Una push arrivata: prima si chiudono gli avvisi delle voci chiuse, poi si mostra il suo. */
export async function onPush(tray: Tray, p: Payload, ua: string): Promise<void> {
  const closed = closedIn(p)
  if (closed.length) await closeItems(tray, closed).catch(() => { /* l'avviso nuovo si mostra lo stesso */ })
  const n = notificationOf(p)
  if (isClosed(p)) {
    if (!webkit(ua)) return
    await tray.showNotification('Supervisor', { tag: n.tag, silent: true, ...ICON })
    for (const x of await tray.getNotifications({ tag: n.tag })) x.close()
    return
  }
  // Contratto 1.68: un'interruzione resta finché non la tocchi e vibra come telefono e orologio (dove il browser lo fa).
  const strong = n.strong && !n.silent ? { requireInteraction: true, renotify: true, vibrate: [220, 120, 220] } : {}
  await tray.showNotification(n.title, { body: n.body, tag: n.tag, silent: n.silent, ...ICON, data: { url: n.url, ref: p?.ref ?? null, wid: p?.wid ?? null }, ...strong } as NotificationOptions)
}

export function notificationOf(p: Payload): { title: string; body: string; tag: string; url: string; silent: boolean; strong: boolean } {
  // Niente emoji nelle notifiche (Franz, 22/10): titolo e corpo passano dal filtro, anche da un relay prima dell'1.78.
  return {
    silent: p?.quiet === true || p?.quiet === '1',
    strong: STRONG.includes(p?.kind ?? ''),
    title: stripEmoji(p?.preview?.title || p?.title || '') || 'Supervisor',
    body: stripEmoji(p?.preview?.body ?? p?.body ?? ''),
    tag: p?.key || 'supervisor',
    url: p?.session ? `/#${encodeURIComponent(p.session)}` : '/',
  }
}
