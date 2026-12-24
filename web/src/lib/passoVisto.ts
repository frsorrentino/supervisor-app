/**
 * Se l'ultimo passo del lavoro si vede davvero nell'elenco della chat (app-riga-viva-ripetuta-24-12, Franz 23/12 16:07): allora la riga
 * in fondo non ne ripete la frase. Torna l'azione da mettere su ogni passo, `last` vero solo sull'ultimo; `onSeen` riceve il sì e il no.
 * Un passo nuovo prende il posto del vecchio senza un «no» in mezzo, così la frase non lampeggia a ogni passo; un elenco che si chiude
 * toglie il passo dalla pagina e la frase torna. Come LiveStep in SessionSheet.kt.
 */
export const SEEN_MIN = 0.6
export function passoVisto(onSeen: (seen: boolean) => void) {
  let current: HTMLElement | null = null, io: IntersectionObserver | null = null
  function watch(node: HTMLElement) {
    io?.disconnect()
    current = node
    onSeen(true)
    if (typeof IntersectionObserver === 'undefined') return
    io = new IntersectionObserver(es => { const e = es[es.length - 1]; if (current === node && e) onSeen(e.intersectionRatio >= SEEN_MIN) }, { threshold: [0, SEEN_MIN, 1] })
    io.observe(node)
  }
  function drop(node: HTMLElement) {
    if (current !== node) return
    current = null
    io?.disconnect(); io = null
    queueMicrotask(() => { if (!current) onSeen(false) })
  }
  return (node: HTMLElement, last: boolean) => {
    if (last) watch(node)
    return {
      update(now: boolean) { if (now && current !== node) watch(node); else if (!now) drop(node) },
      destroy() { drop(node) },
    }
  }
}
