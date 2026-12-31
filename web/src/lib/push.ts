// Notifiche web push (fase 4 del piano web): il relay pubblica la sua chiave VAPID nello stato, il browser si iscrive e
// scrive l'iscrizione cifrata in /push/<uid>; il relay manda la push accanto a quella FCM del telefono. Su iPhone e iPad
// le push arrivano solo all'app aggiunta alla schermata Home, e il permesso si chiede solo da un tocco.

import { fromB64 } from './crypto'

export type PushDoc = { endpoint: string; p256dh: string; auth: string }
export type PushStatus = 'hidden' | 'relay' | 'unsupported' | 'home' | 'denied' | 'off' | 'on' | PushTrouble
/** Perché l'interruttore non si è acceso: il service worker non c'è, il browser ha rifiutato l'iscrizione, o non si è salvata. Si può riprovare. */
export type PushTrouble = 'stuck' | 'refused' | 'unsaved'

export function pushStatus(o: {
  remote: boolean; vapid: string | null; supported: boolean; homeFirst: boolean; permission: NotificationPermission; subscribed: boolean; trouble?: PushTrouble | null
}): PushStatus {
  if (!o.remote) return 'hidden'
  if (!o.vapid) return 'relay'
  if (o.homeFirst) return 'home'
  if (!o.supported) return 'unsupported'
  if (o.permission === 'denied') return 'denied'
  return o.permission === 'granted' && o.subscribed ? 'on' : o.trouble ?? 'off'
}

/** La chiave pubblica VAPID in base64url (il punto P-256 non compresso, 65 byte) per `applicationServerKey`. */
export function vapidBytes(b64url: string): Uint8Array<ArrayBuffer> {
  const b = b64url.replace(/-/g, '+').replace(/_/g, '/')
  return fromB64(b + '='.repeat((4 - b.length % 4) % 4))
}

export function subscriptionDoc(s: PushSubscriptionJSON): PushDoc | null {
  const p256dh = s.keys?.p256dh, auth = s.keys?.auth
  if (!s.endpoint || !p256dh || !auth) return null
  return { endpoint: s.endpoint, p256dh, auth }
}

/** Il service worker non è partito (app-avvisi-web-31-12): senza di lui il browser non può ricevere niente. */
export class NoWorker extends Error {}
const ATTESA = 8000

/** `ready` non finisce mai se la registrazione è fallita: dopo qualche secondo si risponde con l'errore invece di restare appesi. */
function worker(): Promise<ServiceWorkerRegistration> {
  let t: ReturnType<typeof setTimeout>
  return Promise.race([navigator.serviceWorker.ready, new Promise<never>((_, no) => { t = setTimeout(() => no(new NoWorker('service worker')), ATTESA) })]).finally(() => clearTimeout(t))
}

/** L'iscrizione con la chiave del relay di adesso: quella che c'è, o una nuova. Con la chiave di prima non riceverebbe più niente. */
async function withKey(push: PushManager, vapid: string): Promise<PushDoc | null> {
  const old = await push.getSubscription(), key = vapidBytes(vapid)
  if (old) {
    const k = old.options.applicationServerKey
    if (k && new Uint8Array(k).every((x, i) => x === key[i])) return subscriptionDoc(old.toJSON())
    await old.unsubscribe()
  }
  return subscriptionDoc((await push.subscribe({ userVisibleOnly: true, applicationServerKey: key })).toJSON())
}

/** Chiede il permesso (da un tocco), si iscrive con la chiave del relay e restituisce l'iscrizione da salvare. */
export async function subscribe(vapid: string): Promise<PushDoc | null> {
  if (await Notification.requestPermission() !== 'granted') return null
  return withKey((await worker()).pushManager, vapid)
}

export async function currentSubscription(): Promise<PushSubscription | null> {
  if (!('serviceWorker' in navigator) || !('PushManager' in globalThis)) return null
  const reg = await navigator.serviceWorker.getRegistration()
  return (await reg?.pushManager.getSubscription()) ?? null
}

/** All'avvio: chi è già iscritto resta iscritto, con la chiave di adesso. Chi non lo è non lo diventa da solo. */
export async function renewed(vapid: string): Promise<PushDoc | null> {
  if (!(await currentSubscription())) return null
  return withKey((await worker()).pushManager, vapid)
}
