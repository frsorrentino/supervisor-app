// app-copia-url-link-01-12: il menu dei link è uno solo, in App.svelte, sopra tutto e fuori dai messaggi (che hanno content-visibility e
// lo taglierebbero); i link di Md.svelte lo aprono da qui con il punto toccato. Il nome non è linkMenu.svelte.ts: su Windows coincide con LinkMenu.svelte.
export const linkMenu = $state({ url: '', x: 0, y: 0, n: 0 })

export function openLinkMenu(url: string, x: number, y: number): void {
  linkMenu.url = url
  linkMenu.x = x
  linkMenu.y = y
  linkMenu.n++
}

// La pressione lunga col dito. Dove il browser manda il clic destro anche al dito (Android) il menu lo apre quello; dove non lo manda
// (iPhone) lo apre il tempo, come la pressione lunga sulle card (Home.svelte, HOLD_MS). Se arrivano tutti e due, aprono lo stesso
// menu nello stesso punto. Il clic che segue una pressione lunga non apre il link.
const HOLD_MS = 500
let held: ReturnType<typeof setTimeout> | null = null
let fired = false
const endHold = () => {
  if (held) clearTimeout(held)
  held = null
}

/** Gli eventi da mettere sul link `<a>` di un indirizzo del web (isWebLink). */
export function linkPress(url: string) {
  return {
    oncontextmenu: (e: MouseEvent) => {
      e.preventDefault()
      endHold()
      fired = true
      let x = e.clientX, y = e.clientY
      // Dalla tastiera (tasto menu, Maiusc+F10) il punto è 0,0: il menu va sotto il link.
      if (x === 0 && y === 0) {
        const r = (e.currentTarget as HTMLElement).getBoundingClientRect()
        x = r.left
        y = r.bottom
      }
      openLinkMenu(url, x, y)
    },
    onpointerdown: (e: PointerEvent) => {
      fired = false
      endHold()
      if (e.pointerType === 'mouse') return
      const x = e.clientX, y = e.clientY
      held = setTimeout(() => {
        held = null
        fired = true
        openLinkMenu(url, x, y)
      }, HOLD_MS)
    },
    // Il dito che si alza o scorre la pagina (il browser manda pointercancel) prima del tempo: era un tocco, o uno scorrimento.
    onpointerup: endHold,
    onpointercancel: endHold,
    onpointerleave: endHold,
    onclick: (e: MouseEvent) => {
      if (fired) {
        e.preventDefault()
        fired = false
      }
    },
  }
}
