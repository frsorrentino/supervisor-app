// app-preferiti-12-12 (Franz 11/12 21:48 e 12/12 07:37): i preferiti in coda a «Sessioni». Qui le regole, gemelle di Favorites.kt:
// quali voci ci sono, cosa fa il tocco, la ricerca nel foglio del gruppo, la cartella madre da offrire nel menu della sessione. Le
// schermate le usano e basta. Contratto 1.176: `state.favorites`, op `fav_add` e `fav_remove`.
import type { Favorite, FavoriteChild, Session, State } from './contract'

/** Il relay sa dei preferiti: senza, niente sezione, voci di menu né stella. */
export const canFav = (st: State): boolean => !!st.ops?.includes('fav_add')

/** Le voci nell'ordine d'aggiunta; il campo assente vale elenco vuoto. */
export const favoritesOf = (st: State): Favorite[] => (canFav(st) ? st.favorites ?? [] : [])

export const isFav = (st: State, path: string): boolean => favoritesOf(st).some(f => f.path === path)

/** `sessions[].project` è relativo alla radice del workspace, `path` è assoluto: combaciano su un confine di cartella. */
export const sameFolder = (path: string, project: string): boolean => !!project && (path === project || path.endsWith(`/${project}`))

export type Tap =
  | { kind: 'open'; session: string }
  | { kind: 'reopen'; session: string }
  | { kind: 'launch'; path: string; name: string }
  | { kind: 'group' }
  | { kind: 'missing' }

/**
 * Il tocco su una voce o su un figlio di un gruppo: una cartella sparita non fa niente; un gruppo apre sempre il suo foglio; una
 * voce aperta entra; una chiusa riprende la sessione chiusa più recente sulla stessa cartella (se il relay sa riaprire), altrimenti
 * la lancia.
 */
export function tapOf(st: State, item: Favorite | FavoriteChild): Tap {
  if ('missing' in item && item.missing) return { kind: 'missing' }
  if ('group' in item && item.group) return { kind: 'group' }
  if (item.open && item.session) return { kind: 'open', session: item.session }
  if (st.ops?.includes('reopen')) {
    const gone = st.sessions.filter(s => s.state === 'gone' && sameFolder(item.path, s.project)).sort((a, b) => b.since - a.since)[0]
    if (gone) return { kind: 'reopen', session: gone.name }
  }
  return { kind: 'launch', path: item.path, name: item.name }
}

/** La ricerca nel foglio del gruppo: sottostringa senza maiuscole, l'ordine del relay (dal più recente) resta. */
export function filterChildren<T extends { name: string }>(children: T[], q: string): T[] {
  const n = q.trim().toLowerCase()
  return n ? children.filter(c => c.name.toLowerCase().includes(n)) : children
}

const bare = (p: string) => p.replace(/\/+$/, '')
const dirname = (p: string) => bare(p).replace(/\/[^/]*$/, '')

/**
 * «Aggiungi <madre> ai preferiti»: la cartella che contiene `path`, come gruppo. Non una cartella madre del PC (`project_parents`, es.
 * personali), non la loro radice comune, non una già preferita come gruppo.
 */
export function parentOffer(st: State, path: string): string | null {
  const parent = dirname(path)
  if (!parent || parent === bare(path)) return null
  const roots = (st.project_parents ?? []).map(bare)
  if (roots.includes(parent) || roots.some(r => dirname(r) === parent)) return null
  if (favoritesOf(st).some(f => f.group && f.path === parent)) return null
  return parent
}

/** Il percorso assoluto di una sessione, per le voci del menu: dai progetti, dai preferiti (anche i figli dei gruppi) o dalle cartelle madri; null se non si sa. */
export function sessionPath(st: State, s: Session): string | null {
  const p = st.projects.find(x => sameFolder(x.path, s.project))
  if (p) return p.path
  for (const f of favoritesOf(st)) {
    if (sameFolder(f.path, s.project)) return f.path
    const c = f.children?.find(x => sameFolder(x.path, s.project))
    if (c) return c.path
  }
  return fromParents(st, s.project)
}

/**
 * Lo stato può arrivare senza progetti (il tetto del relay): `project` è relativo alla radice del workspace, e una cartella madre che
 * finisce con i suoi primi pezzi dice dov'è quella radice. La madre stessa non è un progetto.
 */
function fromParents(st: State, project: string): string | null {
  const parts = project.split('/')
  for (const root of (st.project_parents ?? []).map(bare)) {
    for (let n = parts.length - 1; n > 0; n--) {
      const head = parts.slice(0, n).join('/')
      if (sameFolder(root, head)) return root + project.slice(head.length)
    }
  }
  return null
}

/** Le voci dei preferiti nel menu della sessione: il percorso, se è già preferita, e la cartella madre da offrire come gruppo. */
export function favMenuOf(st: State, s: Session): { path: string; name: string; on: boolean; parent: string | null; parentName: string } | null {
  const path = canFav(st) ? sessionPath(st, s) : null
  if (!path) return null
  const parent = parentOffer(st, path)
  return { path, name: path.split('/').pop() ?? path, on: isFav(st, path), parent, parentName: parent?.split('/').pop() ?? '' }
}
