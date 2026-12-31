// app-web-animazioni-cpu-26-12 (Franz 26/12 10:46, «il processore è spesso al limite, cosa lo tiene così occupato?»). Con la web app aperta e
// le sessioni al lavoro le animazioni che non finiscono mai tenevano acceso oltre mezzo core: ognuna chiedeva un fotogramma nuovo a ogni giro
// dello schermo, 120 volte al secondo. Due rimedi, senza toccare forme, colori, curve e durate:
//  1. muovono solo proprietà che la scheda grafica applica da sola (la guardia in passo.test.ts), così la pagina non ridipinge niente;
//  2. avanzano a passi di PASSO_MS, tutte sullo stesso battito: fra un passo e l'altro non c'è niente da ridisegnare.
// Il passo si mette sul tempo dell'animazione (updateTiming), non nel CSS: lì cancellerebbe le curve ease-in-out dei fotogrammi chiave.

/** Venti posizioni al secondo. */
export const PASSO_MS = 50

/** Le animazioni che restano accese a pagina ferma, finché una sessione lavora o aspetta: a passi, e solo su transform, opacity e simili. */
export const CONTINUE = ['edge-run', 'rt-wave', 'sb-wave', 'pr-wave', 'sb-ring', 'pr-spin', 'needs-pulse', 'needs-breathe', 'corre',
  'stella-giro', 'stella-respiro', 'breathe', 'brilla']
/** Le attese brevi (un caricamento, la lettura a voce): durano finché dura l'attesa, restano alla frequenza dello schermo. */
export const ATTESE = ['spin', 'giro', 'run', 'bar', 'sp', 'pvspin', 'ring-turn', 'r', 'turn', 'monspin', 'respira']

/** Quanti passi in un giro. */
export const passi = (durata: number): number => Math.max(1, Math.round(durata / PASSO_MS))

/** L'inizio spostato sul battito comune: tutte le animazioni cambiano nello stesso fotogramma, invece che ognuna nel suo. */
export const inizio = (st: number, ritardo = 0): number => Math.round((st + ritardo) / PASSO_MS) * PASSO_MS - ritardo

/** Mette a passi un'animazione CSS della lista; false se non è una di quelle. Svelte allunga i nomi: `svelte-mqnx2g-rt-wave`. */
export function metti(a: CSSAnimation): boolean {
  if (!CONTINUE.includes((a.animationName ?? '').replace(/^svelte-[a-z0-9]+-/, ''))) return false
  const e = a.effect as KeyframeEffect | null
  if (!e) return false
  const { duration, delay = 0 } = e.getTiming()
  // Chi va già a passi nel CSS (la striscia di SiteAvatar) si allinea soltanto.
  if (typeof duration === 'number' && !e.getKeyframes()[0]?.easing?.startsWith('steps')) e.updateTiming({ easing: `steps(${passi(duration)})` })
  if (typeof a.startTime === 'number') a.startTime = inizio(a.startTime, delay)
  return true
}

/** Dall'avvio dell'app: ogni animazione della lista prende il passo appena parte (l'evento arriva anche dagli pseudo-elementi). */
export function installPasso(doc: Document = document): void {
  doc.addEventListener('animationstart', (ev) => {
    const el = ev.target
    if (!(el instanceof Element) || !el.getAnimations) return
    for (const a of el.getAnimations({ subtree: !!ev.pseudoElement })) {
      if ((a as CSSAnimation).animationName !== ev.animationName) continue
      if (((a.effect as KeyframeEffect | null)?.pseudoElement ?? '') === ev.pseudoElement) metti(a as CSSAnimation)
    }
  }, { capture: true, passive: true })
}
