// Contratto 1.177 (app-ospite-12-12): il canale di un ospite. Con un `gid` ogni nodo del bus sta sotto `g/<gid>/` e i comandi in
// `gcmd/<gid>/`; `pair/…` resta dov'è, perché l'abbinamento passa da lì per tutti. Senza `gid` i percorsi non cambiano.
// Gemello di BusRoute.kt.

import type { Bus, SseEvent } from './bus'

export function busRoute(gid: string | null | undefined, path: string): string {
  if (!gid) return path
  if (path === 'pair' || path.startsWith('pair/')) return path
  if (path === 'cmd' || path.startsWith('cmd/')) return `gcmd/${gid}` + path.slice(3)
  return `g/${gid}/${path}`
}

/** Il bus di un'app d'ospite: lo stesso bus, coi percorsi nel suo canale. */
export class GuestBus implements Bus {
  constructor(private readonly bus: Bus, private readonly gid: string) {}
  get(path: string, query?: Record<string, string>) { return this.bus.get(busRoute(this.gid, path), query) }
  put(path: string, value: unknown) { return this.bus.put(busRoute(this.gid, path), value) }
  del(path: string) { return this.bus.del(busRoute(this.gid, path)) }
  stream(path: string, query: Record<string, string>, on: (e: SseEvent) => void, down: (why: string) => void) {
    return this.bus.stream(busRoute(this.gid, path), query, on, down)
  }
}
