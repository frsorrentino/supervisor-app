// app-stagioni-bozza-31-12: dove sono le righe di testo sopra il campo. Neve, foglie e insetti ci passano dietro e lì si attenuano, così un messaggio si legge
// come senza scena; fra una riga e l'altra e ai lati tornano pieni.
/** Una riga di testo, nelle coordinate del campo. */
export type Riga = { x: number; y: number; x1: number; y1: number }

/** Le righe che si vedono nella fascia alta `alto` sopra il campo. Si scende solo nei pezzi che toccano la fascia: con una chat lunga il resto non si guarda. */
export function righe(chat: HTMLElement, c: DOMRect, largo: number, alto: number): Riga[] {
  const su = c.top - alto, giu = c.top, out: Riga[] = [], r = document.createRange()
  const scendi = (el: Element) => {
    const b = el.getBoundingClientRect(); if ((b.width || b.height) && (b.bottom < su || b.top > giu)) return
    if (el instanceof SVGElement) { if (b.width) out.push({ x: b.left - c.left, y: b.top - c.top, x1: b.right - c.left, y1: b.bottom - c.top }); return }
    for (const n of el.childNodes) {
      if (n instanceof Element) scendi(n)
      else if (n.nodeType === 3 && n.nodeValue!.trim()) { r.selectNodeContents(n); for (const q of r.getClientRects()) if (q.width && q.bottom > su && q.top < giu && q.left < c.left + largo) out.push({ x: q.left - c.left, y: q.top - c.top, x1: q.right - c.left, y1: q.bottom - c.top }) }
    }
  }
  for (const el of chat.children) if (!el.classList.contains('bar')) scendi(el)
  return out
}

/** Quanto un punto sta sotto un testo: 1 sopra la riga e a 5 px, 0 da 13 in poi. */
export function sopra(t: Riga[], x: number, y: number): number {
  let o = 0
  for (const q of t) { const d = Math.max(q.x - x, x - q.x1, q.y - y, y - q.y1); if (d < 13) { const u = d <= 5 ? 1 : (13 - d) / 8; if (u > o) o = u; if (o === 1) return 1 } }
  return o
}

/** C'è una riga nuova dove prima non c'era testo? I numeri che cambiano dentro una riga (i secondi che passano) non contano. */
export const scoperte = (prima: Riga[], ora: Riga[]): boolean => ora.some(n => !prima.some(v => n.x > v.x - 9 && n.x1 < v.x1 + 9 && n.y > v.y - 4 && n.y1 < v.y1 + 4))
