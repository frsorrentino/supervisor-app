// «adesso», «12 min fa», «oggi 18:34», «1 dic»: quando, detto corto (righe delle pratiche e «Ultimo uso»). Gemello di whenText in ShareUi.kt.
import { t } from './t'
import { lang } from './lang'

export function whenText(at: number, now: number): string {
  const d = now - at
  if (d < 120) return t.whenNow
  if (d < 3600) return t.whenMin(Math.floor(d / 60))
  const a = new Date(at * 1000), b = new Date(now * 1000)
  if (a.toDateString() === b.toDateString()) return t.whenToday(a.toLocaleTimeString(lang === 'en' ? 'en-GB' : 'it-IT', { hour: '2-digit', minute: '2-digit' }))
  return a.toLocaleDateString(lang === 'en' ? 'en-GB' : 'it-IT', { day: 'numeric', month: 'short' }).replace('.', '')
}
