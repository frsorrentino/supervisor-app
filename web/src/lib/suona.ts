import type { Ask } from './inVista'
import { VIBRATION } from './strongAlert'
import { t } from './t'

// Il suono di una richiesta nuova a pagina aperta (app-richiesta-in-vista-22-12): due note brevi fatte qui, senza file, e la stessa
// vibrazione di telefono e orologio dove il browser la fa. A pagina nascosta anche una notifica, se il permesso c'è già.
let ctx: AudioContext | null = null

export function ring(a: Ask): void {
  navigator.vibrate?.(VIBRATION)
  try {
    ctx ??= new AudioContext()
    void ctx.resume()
    for (const [i, hz] of [784, 1047].entries()) {
      const o = ctx.createOscillator(), g = ctx.createGain(), at = ctx.currentTime + i * 0.18
      o.frequency.value = hz
      g.gain.setValueAtTime(0, at); g.gain.linearRampToValueAtTime(0.25, at + 0.02); g.gain.exponentialRampToValueAtTime(0.001, at + 0.35)
      o.connect(g).connect(ctx.destination); o.start(at); o.stop(at + 0.36)
    }
  } catch { /* senza audio restano avviso e vibrazione */ }
  if (document.hidden && 'Notification' in globalThis && Notification.permission === 'granted')
    void navigator.serviceWorker?.getRegistration().then(r => r?.showNotification(t.pinFrom(a.session), { body: a.text, tag: `needs-${a.session}`, requireInteraction: true, icon: '/icon-192.png', badge: '/icon-192.png', data: { url: `/#${encodeURIComponent(a.session)}`, ref: a.session, at: a.at } }))
}
