import { findLinks } from './links'
import { parts } from './citazione'
import { stepLine } from './chatTurns'

// Porta di SceltaTesto.kt: che cosa si fa del testo di una chat scelto dalla persona, e che cosa si legge di quello scritto.

/** app-apri-url-selezione-22-12: l'indirizzo http(s) toccato dalla selezione [from, to), intero anche se ne prende un pezzo; null se nessuno. */
export function urlAt(text: string, from: number, to: number): string | null {
  const r = findLinks(text).find(([a, b]) => a < to && from < b)
  return r ? text.slice(r[0], r[1]) : null
}

export type Place = { block: number; from: number; to: number }
/**
 * Lo stesso quando della selezione si sa solo il testo: fra le occorrenze uguali decide `far`, quanto ognuna è lontana dalla selezione
 * sullo schermo («supervisor» sta sia in una frase sia in un indirizzo). Una selezione su più blocchi non ne ha: vale il primo
 * indirizzo che contiene.
 */
export function urlOf(selected: string, blocks: string[], far: (p: Place) => number): string | null {
  if (!selected.trim()) return null
  let best: Place | null = null, dist = Infinity
  blocks.forEach((b, block) => {
    for (let i = b.indexOf(selected); i >= 0; i = b.indexOf(selected, i + 1)) {
      const p = { block, from: i, to: i + selected.length }, d = far(p)
      if (d < dist) { best = p; dist = d }
    }
  })
  if (best) { const p: Place = best; return urlAt(blocks[p.block], p.from, p.to) }
  const l = findLinks(selected)[0]
  if (!l) return null
  const u = selected.slice(l[0], l[1])
  return blocks.flatMap(b => findLinks(b).map(([a, z]) => b.slice(a, z))).find(x => x.startsWith(u) || u.startsWith(x)) ?? u
}

/**
 * app-passi-leggibili-22-12 (Franz 22/12 18:17): la riga di stato dice che cosa fa la sessione, non il comando. Il relay toglie
 * `tool_note` quando lo stato supera il suo peso: allora la descrizione viene dall'ultimo passo della trascrizione, se è lo stesso
 * comando. `raw`: resta il comando.
 */
export function liveDoing(s: { tool?: string | null; tool_note?: string | null }, last: { tool?: string | null; text?: string | null; note?: string | null } | null | undefined): { text: string; raw: boolean } | null {
  const note = s.tool_note?.trim(), tool = s.tool?.trim()
  if (note) return { text: note, raw: false }
  if (!tool) return null
  const one = (x: string | null | undefined) => (x ?? '').split(/\s+/).filter(Boolean).join(' ')
  const name = tool.split(' ')[0], arg = one(tool.slice(name.length)), said = last?.note?.trim().split('\n')[0]
  if (said && last?.tool?.trim() === name && one(last.text).startsWith(arg)) return { text: said, raw: false }
  const ln = stepLine({ id: '', role: 'tool', tool: name, text: arg })
  return { text: `${ln.name} ${ln.arg}`.trim(), raw: true }
}

/**
 * app-riga-viva-ripetuta-24-12 (Franz 23/12 16:07): la riga di stato dice quello che l'ultimo passo mostra già nell'elenco. Conta quello
 * che il passo mostra (la descrizione, o nome e argomento); il relay può accorciare la sua. Un comando non ancora nell'elenco non si ripete.
 */
export function saysStep(doing: { text: string } | null, last: { tool?: string | null; text?: string | null; note?: string | null } | null | undefined): boolean {
  if (!doing || !last) return false
  const one = (x: string) => x.split(/\s+/).filter(Boolean).join(' ')
  const ln = stepLine({ id: '', role: 'tool', tool: last.tool, text: last.text, note: last.note })
  const said = one(doing.text).replace(/\s*(…|\.{3})$/, '')
  return !!said && one(ln.prose ? ln.arg : `${ln.name} ${ln.arg}`).startsWith(said)
}

/** app-play-miei-messaggi-22-12: di un messaggio della persona il testo scritto da lei, senza le citazioni della sessione. */
export const ownText = (text: string): string => parts(text).filter(p => !p.quote).map(p => p.text).join('\n\n')
