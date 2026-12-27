import raw from '../../../core/src/main/resources/it/pixelbox/cmwatch/transport/demo-works.json?raw'
import type { ResultItem, ResultsPage, Work, WorksPage } from './contract'
import { lang } from './lang'

// I lavori della demo (app-lavori-per-aree-27-12), dallo stesso file del telefono (FakeTransport.kt): storefront per aree, blog e altre sotto
// i sei lavori, pricing-page solo coi file, la master niente. I file «non visti» seguono la pagina dei risultati della demo.
type Pair = [string, string]
type Raw = {
  id: string; area: Pair | null; short: Pair; text: Pair; state: Work['state']; place?: number; ago?: number; since?: number; chat?: number
  waits?: { on: 'person' | 'external'; who: string; until_in?: number; text: Pair | null }; files?: { id: string; kind: string; duration_s?: number }[]
}
type Older = { id: string; session: string; title: Pair; kind: string; path: string; mime: string; size: number; ago: number; duration_s?: number }
const data = JSON.parse(raw) as { sessions: Record<string, Raw[]>; files_only: string[]; areas: Record<string, Pair[]>; older: Older[] }
const say = (p: Pair) => p[lang === 'en' ? 1 : 0]

export const demoHasWorks = (session: string): boolean => session in data.sessions || data.files_only.includes(session)

/** Le consegne più vecchie e già viste: la pagina di tutte non le porta, quella della sessione sì (contratto 1.184). */
export function olderDemo(now: number): ResultsPage['groups'] {
  return data.older.map(o => {
    const item: ResultItem = { id: o.id, session: o.session, title: say(o.title), kind: o.kind, path: o.path, mime: o.mime, size: o.size, duration_s: o.duration_s ?? null, at: now - o.ago, version: 1, versions: 1, changed: null, seen_at: now - o.ago + 600, caption: null }
    return { title: item.title, project: null, session: o.session, kind: o.kind, at: item.at, versions: 1, unseen: false, items: [item] }
  })
}

/** `results` di una sessione sola, le più nuove per prime. */
export const sessionResults = (page: ResultsPage, older: ResultsPage['groups'], session: string): ResultsPage => {
  const groups = [...page.groups, ...older].filter(g => g.session === session)
  return { n_unseen: groups.filter(g => g.unseen).length, more: false, groups }
}

export function worksDemo(session: string, page: ResultsPage, older: ResultsPage['groups'], now: number): WorksPage {
  const own = sessionResults(page, older, session).groups
  const unseen = new Set(own.filter(g => g.unseen).map(g => g.items[0].id))
  const works = (data.sessions[session] ?? []).map((w): Work => ({
    id: w.id, area: w.area ? say(w.area) : null, short: say(w.short), text: say(w.text), state: w.state, place: w.place ?? null,
    at: w.ago != null ? now - w.ago : null, since: w.since != null ? now - w.since : null, chat_at: w.chat != null ? now - w.chat : null,
    waits: w.waits ? { on: w.waits.on, who: w.waits.who, until: w.waits.until_in != null ? now + w.waits.until_in : null, text: w.waits.text ? say(w.waits.text) : null } : null,
    files: (w.files ?? []).map(f => ({ id: f.id, kind: f.kind, duration_s: f.duration_s ?? null, seen: !unseen.has(f.id) })),
  }))
  const count = (l: Work[]) => ({ done: l.filter(w => w.state === 'done').length, now: l.filter(w => w.state === 'now').length, queued: l.filter(w => w.state === 'queued').length, waiting: l.filter(w => w.state === 'waiting').length, failed: l.filter(w => w.state === 'failed').length })
  const areas = (data.areas[session] ?? []).map(say).map(name => ({ name, ...count(works.filter(w => w.area === name)) }))
  return { at: now, session, counts: count(works), areas, works, files_total: own.reduce((n, g) => n + g.items.length, 0), more: false }
}
