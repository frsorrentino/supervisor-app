import type { ResultGroup, ResultItem, ResultsPage, TranscriptFile } from './contract'

// Porta di Guardare.kt (app-da-guardare-02-11, contratto 1.106): i file consegnati dalle sessioni, riga per riga. Le parole
// le mette l'app.
export type Kind = 'video' | 'mockup' | 'image' | 'document' | 'other'
export const kindOf = (k: string | null | undefined): Kind => (k === 'video' || k === 'mockup' || k === 'image' || k === 'document' ? k : 'other')

export type Line = { title: string; version: number | null; session: string | null; kind: Kind; seconds: number | null; at: number; unseen: boolean }

/** Il titolo con la versione solo se ce n'è più d'una; durata in secondi interi per un video; `unseen` = punto ambra. */
export function line(i: ResultItem): Line {
  const k = kindOf(i.kind)
  return {
    title: i.title.trim() || i.path.split('/').pop() || i.path, version: i.versions > 1 ? i.version : null, session: i.session?.trim() || null,
    kind: k, seconds: k === 'video' && i.duration_s && i.duration_s > 0 ? Math.max(1, Math.round(i.duration_s)) : null, at: i.at, unseen: i.seen_at == null,
  }
}

/** L'immagine in piccolo: l'immagine stessa, o quella che accompagna un mockup; null per video e documenti. */
export function thumb(i: ResultItem): TranscriptFile | null {
  const k = kindOf(i.kind)
  if (k === 'image') return { path: i.path, mime: i.mime, size: i.size }
  if (k === 'mockup') return (i.files ?? []).find(f => f.mime?.startsWith('image/')) ?? (i.mime?.startsWith('image/') ? { path: i.path, mime: i.mime, size: i.size } : null)
  return null
}

/**
 * Gli altri file della stessa consegna (app-carta-immagini-26-11: un SendUserFile con un HTML e otto PNG mostrava solo il primo PNG):
 * tutti, in ordine, tranne quello già in grande e il file principale quando c'è già «Apri il file». Come Guardare.others.
 */
export function others(i: ResultItem): TranscriptFile[] {
  const k = kindOf(i.kind)
  const shown = (thumb(i) ?? (k === 'video' ? { path: i.path } : null))?.path
  const opened = k !== 'video' && k !== 'image' ? i.path : null
  const seen = new Set<string>()
  return [{ path: i.path, mime: i.mime, size: i.size }, ...(i.files ?? [])].filter(f => {
    if (!f.path || seen.has(f.path)) return false
    seen.add(f.path)
    return f.path !== shown && f.path !== opened
  })
}

/** Nella sessione, la riga «Risultati»: i suoi lavori e l'ultima versione consegnata. */
/** La X della riga «Risultati» (Guardare.lastKey, app-risultati-x-05-11): il risultato più recente della sessione. */
export function lastKey(l: { groups: ResultGroup[] }): string | null {
  let best: [number, string] | null = null
  for (const g of l.groups) for (const [at, id] of [...g.items.map(i => [i.at, i.id] as [number, string]), [g.at, g.title] as [number, string]]) if (!best || at > best[0]) best = [at, id]
  return best ? `${best[0]}/${best[1]}` : null
}
export const shown = (l: { groups: ResultGroup[] }, closed: string | null | undefined) => l.groups.length > 0 && lastKey(l) !== (closed ?? null)

export function ofSession(page: ResultsPage | null | undefined, session: string): { groups: ResultGroup[]; latest: ResultItem | null } {
  const groups = (page?.groups ?? []).filter(g => g.session === session)
  // Solo un lavoro non visto fa da anteprima (Franz 03/11 19:54: «anche se visto tutto è rimasto Icona di Progress Bars»).
  const top = groups.filter(g => g.unseen).reduce<ResultGroup | null>((a, g) => (!a || g.at > a.at ? g : a), null)
  return { groups, latest: top?.items[0] ?? null }
}

export const older = (g: ResultGroup): ResultItem[] => g.items.slice(1)

/**
 * app-risultati-visti-03-11 (Franz 03/11 15:26: «dovrebbero rimanere solo se effettivamente non li ho visti»), porta di Guardare.splitSeen:
 * in elenco i lavori con l'ultima versione non vista; quelli visti, dal relay o qui (`local`), in fondo e chiusi.
 */
export function splitSeen(groups: ResultGroup[], local: Set<string>): { fresh: ResultGroup[]; seen: ResultGroup[] } {
  const isFresh = (g: ResultGroup) => !!g.items[0] && g.items[0].seen_at == null && !local.has(g.items[0].id)
  return { fresh: groups.filter(isFresh), seen: groups.filter(g => !isFresh(g)) }
}

/**
 * app-per-te-solo-scelte-26-12: i non visti del riassunto dello stato che la pagina non ha (il relay la taglia a un tetto di byte, dai più
 * vecchi) tornano in fondo, dal più recente, così ognuno resta raggiungibile da «Risultati». Una versione più nuova di quella in pagina va
 * in testa al suo lavoro; una più vecchia è superata. Come Guardare.withUnseen.
 */
export function withUnseen(groups: ResultGroup[], unseen: readonly ResultItem[] | null | undefined): ResultGroup[] {
  const out = [...groups], have = new Set(groups.flatMap(g => g.items.map(i => i.id)))
  for (const i of [...(unseen ?? [])].filter(x => !have.has(x.id)).sort((a, b) => b.at - a.at)) {
    const at = out.findIndex(g => g.title === i.title && (g.session ?? null) === (i.session ?? null))
    if (at < 0) out.push({ title: i.title, session: i.session, kind: i.kind, at: i.at, versions: i.versions, unseen: true, items: [i] })
    else if (i.at > (out[at].items[0]?.at ?? 0)) out[at] = { ...out[at], at: i.at, unseen: true, items: [i, ...out[at].items] }
  }
  return out
}

/** Un file aperto altrove nell'app (la chat): i risultati non visti che lo consegnano, da segnare visti. */
export const seenByPath = (items: ResultItem[], path: string): string[] =>
  items.filter(i => i.seen_at == null && (i.path === path || (i.files ?? []).some(f => f.path === path))).map(i => i.id)

/** «36,7 s», «6 s», «1:05». */
export function pos(s: number): string {
  const t = Math.round(s * 10) / 10
  if (t >= 60) { const n = Math.floor(t); return `${Math.floor(n / 60)}:${String(n % 60).padStart(2, '0')}` }
  return Number.isInteger(t) ? `${t} s` : `${Math.floor(t)},${Math.round((t % 1) * 10)} s`
}

export const NOTE_MAX = 2000
export const note = (text: string): string | null => text.trim() ? text.trim().slice(0, NOTE_MAX) : null
