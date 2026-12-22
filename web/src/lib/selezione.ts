import { urlAt } from './sceltaTesto'
import { askedWait } from './sessionLinks'
import { monitorOf } from './monitors'
import { provaOf } from './provaLinks'

// app-apri-url-selezione-22-12: dalla selezione del browser all'indirizzo che tocca. Il testo si legge blocco per blocco (paragrafo,
// voce, cella, blocco di codice), così un indirizzo in fondo a un blocco non si attacca a quello dopo.
export function touchedUrl(range: Range, root: HTMLElement): string | null {
  const blockOf = (n: Node): Element => {
    let el = n.parentElement ?? root
    while (el !== root && el.parentElement && getComputedStyle(el).display.startsWith('inline')) el = el.parentElement
    return el
  }
  const blocks = new Map<Element, { text: string; from: number; to: number }>()
  const walk = document.createTreeWalker(root, NodeFilter.SHOW_TEXT)
  for (let n = walk.nextNode(); n; n = walk.nextNode()) {
    const k = blockOf(n), b = blocks.get(k) ?? { text: '', from: -1, to: -1 }, data = (n as Text).data
    if (range.intersectsNode(n)) {
      const a = n === range.startContainer ? range.startOffset : 0, z = n === range.endContainer ? range.endOffset : data.length
      if (z > a) { if (b.from < 0) b.from = b.text.length + a; b.to = b.text.length + z }
    }
    b.text += data
    blocks.set(k, b)
  }
  for (const b of blocks.values()) if (b.from >= 0) { const u = urlAt(b.text, b.from, b.to); if (u) return u }
  return null
}

/** Un indirizzo di supervisor (una scheda «Ti aspetta», un monitoraggio, una prova) si apre dentro l'app: il suo `#/…`; null per gli altri. */
export function inAppHash(url: string): string | null {
  const i = url.indexOf('#/')
  if (i < 0) return null
  const hash = url.slice(i)
  return askedWait(hash) || monitorOf(hash) || provaOf(hash) != null ? hash : null
}
