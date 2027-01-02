import type { State } from './contract'
import { settled } from './inVista'
import { closeItems, type Closed, type Tray } from './pushView'

// app-risolto-altrove-02-01: con una pagina aperta, anche dietro o ridotta, la notifica di una voce se ne va appena la voce esce
// dallo stato, da qualunque dispositivo sia arrivata la risposta. A pagina chiusa lo fa il service worker, con `closed` (1.202).

type Item = { kind: string; ref: string; wid: string | null; since: number }
const items = (s: State): Item[] => [
  ...(s.attention ?? []).flatMap(a => (a.ref ? [{ kind: a.kind, ref: a.ref, wid: a.wid ?? null, since: a.since }] : [])),
  ...(s.elicitations ?? []).map(e => ({ kind: 'elicitation', ref: e.id, wid: null, since: e.asked_at })),
]

/** Le voci uscite fra due stati e gli avvisi della pagina (suona.ts) che non servono più. Al primo stato niente. */
export function left(prev: State | null, cur: State): { items: Closed[]; tags: string[] } {
  if (!prev) return { items: [], tags: [] }
  const open = items(cur), key = (x: Item) => `${x.kind}|${x.ref}`, now = new Set(open.map(key))
  return {
    // Turni e richieste hanno per ref il nome della sessione: con un'altra voce ancora aperta si chiude solo quello nato prima di lei.
    items: items(prev).filter(x => !now.has(key(x))).map(x => ({ ref: x.ref, wid: x.wid, at: Math.min(cur.ts, ...open.filter(o => o.ref === x.ref).map(o => o.since)) })),
    tags: settled(prev, cur).map(n => `needs-${n}`),
  }
}

export async function sweep(tray: Tray, gone: { items: Closed[]; tags: string[] }): Promise<void> {
  if (gone.items.length) await closeItems(tray, gone.items)
  for (const tag of gone.tags) for (const n of await tray.getNotifications({ tag })) n.close()
}

/** A ogni stato nuovo. Senza service worker, o senza niente di chiuso, non fa niente. */
export function closeLeft(prev: State | null, cur: State): void {
  const gone = left(prev, cur)
  if (!gone.items.length && !gone.tags.length) return
  void globalThis.navigator?.serviceWorker?.getRegistration().then(r => (r ? sweep(r, gone) : undefined)).catch(() => { /* la prossima push porta `closed` */ })
}
