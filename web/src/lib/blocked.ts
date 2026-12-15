import { lang } from './lang'

// app-home-affectui-15-12 (affectUI blocked-on-you; Franz 15/12 18:23, opzione a): quello che aspetta Franz sta in una pila in cima alla
// home: le domande tornate al terminale, le sessioni ferme su di lui, gli ok ai compiti senza sessione. Prima chi scade (la scadenza più
// vicina), poi chi aspetta da più tempo, poi la chiave: l'ordine non salta fra un disegno e l'altro.
export type Blocked = { kind: 'elicitation' | 'session' | 'ok'; key: string; since: number; expires: number | null }

export function order<T extends Blocked>(items: T[]): T[] {
  return [...items].sort((a, b) =>
    (a.expires == null ? 1 : 0) - (b.expires == null ? 1 : 0)
    || (a.expires ?? 0) - (b.expires ?? 0)
    || a.since - b.since
    || (a.key < b.key ? -1 : a.key > b.key ? 1 : 0))
}

/** Da quanto aspetta, corto: «ora», «25 min», «2 h 05». */
export function waited(s: number): string {
  if (s < 60) return lang === 'en' ? 'now' : 'ora'
  const m = Math.floor(s / 60)
  if (m < 60) return `${m} min`
  const h = Math.floor(m / 60), r = m % 60
  return r ? `${h} h ${String(r).padStart(2, '0')}` : `${h} h`
}
