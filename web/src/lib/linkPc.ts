// app-link-pc-09-12 (contratto 1.175, Franz 09/12 10:44: «i link da supervisor non devono aprire con account chrome supervisor, ma con
// account mio»): sullo Yoga l'app è una finestra --app nel profilo Chrome «Supervisor», e Chrome apre i link nel profilo della finestra.
// Dalla finestra del PC un link esterno va al relay (op open_url), che lo apre con xdg-open nel browser predefinito, «Il tuo Chrome».
// Sul telefono e nel web di un altro dispositivo niente cambia; i link interni dell'app restano nell'app.

/** La finestra dell'app sul PC: il suo uid è in `state.pc_devices` e il relay offre open_url. */
export const onPcWindow = (st: { pc_devices?: string[] | null; ops?: string[] | null }, uid: string | null | undefined): boolean =>
  !!uid && !!st.pc_devices?.includes(uid) && !!st.ops?.includes('open_url')

/** L'indirizzo esterno da passare al PC: http o https di un'altra origine, intero; null per i link interni e per gli altri schemi. */
export function externalHref(href: string, origin: string): string | null {
  let u: URL
  try { u = new URL(href, origin) } catch { return null }
  if (u.protocol !== 'http:' && u.protocol !== 'https:') return null
  if (u.origin === origin) return null
  return href.startsWith('http://') || href.startsWith('https://') ? href : u.href
}

type Opener = (url: string) => Promise<boolean>
let pcOpen: Opener | null = null

/** App.svelte lo imposta quando la finestra è quella del PC (null altrove): manda open_url e dice se il relay l'ha aperto. */
export function setPcOpener(f: Opener | null) { pcOpen = f }

/**
 * Apre un indirizzo esterno: dalla finestra del PC nel browser del PC; altrove, o se il relay rifiuta, in una scheda nuova come prima.
 * Falso se il browser ha bloccato la scheda.
 */
export async function openOut(url: string, win: Pick<Window, 'open'> = window): Promise<boolean> {
  if (pcOpen && (await pcOpen(url).catch(() => false))) return true
  const w = win.open(url, '_blank')
  if (w) w.opener = null
  return !!w
}

type LinkClick = {
  target: EventTarget | null; button: number; defaultPrevented: boolean; preventDefault: () => void
}

/**
 * Il clic su un link (sinistro o centrale, anche con Ctrl): se la finestra è quella del PC e il link è esterno, lo apre il PC invece
 * della finestra. Vero quando l'ha preso; i link interni, i download e gli altri schemi restano al browser.
 */
export function takeLinkClick(e: LinkClick, origin: string, open: (url: string) => void = (u) => void openOut(u)): boolean {
  if (!pcOpen || e.defaultPrevented || e.button > 1) return false
  const a = (e.target as Element | null)?.closest?.('a[href]') as HTMLAnchorElement | null
  if (!a || a.hasAttribute('download')) return false
  const url = externalHref(a.getAttribute('href') ?? '', origin)
  if (!url) return false
  e.preventDefault()
  open(url)
  return true
}
