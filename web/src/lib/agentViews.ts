import type { Subagent } from './contract'
import { modelColor } from './budget'

// Le viste agenti di una sessione (Franz 16/12 via master, ordine A; mockup docs/mockup/affectui-home/viste-agenti.html): Lanes, una
// corsia per sottoagente sullo stesso asse del tempo, e Tree, chi ha avviato chi coi token che risalgono i rami. Dati dell'op
// `subagents` (contratto 1.158): il contratto non porta prezzi, quindi il costo di un agente sono i suoi token.

export type Lane = { id: string; title: string; model: string | null; color: string; start: number; end: number; running: boolean; wf: string | null; phase: string | null }

const title = (a: Subagent) => a.desc.trim() || a.type
const endOf = (a: Subagent, now: number) => (a.finished ? (a.ended ?? a.started ?? now) : now)

/** Le corsie in ordine di partenza; quelle di un workflow vicine, al posto del primo partito. Chi non è partito non ha corsia. */
export function lanes(items: readonly Subagent[], now: number): { lanes: Lane[]; t0: number; t1: number } {
  const on = items.filter((a): a is Subagent & { started: number } => a.started != null)
  const first = new Map<string, number>()
  for (const a of on) if (a.wf) first.set(a.wf, Math.min(first.get(a.wf) ?? Infinity, a.started))
  const at = (a: { started: number; wf?: string }) => (a.wf ? first.get(a.wf)! : a.started)
  const out = [...on].sort((x, y) => at(x) - at(y) || (x.wf ?? '').localeCompare(y.wf ?? '') || x.started - y.started).map((a): Lane => ({
    id: a.id, title: title(a), model: a.model ?? null, color: modelColor(a.model), start: a.started, end: Math.max(a.started, endOf(a, now)), running: !a.finished, wf: a.wf ?? null, phase: a.phase ?? null,
  }))
  const t0 = out.length ? Math.min(...out.map(l => l.start)) : now
  const t1 = Math.max(t0 + 1, ...out.map(l => l.end))
  return { lanes: out, t0, t1 }
}

/** Un nodo dell'albero: un sottoagente o un workflow; `tokens` i suoi (in + out), `total` coi rami sotto. */
export type TreeNode = {
  id: string; kind: 'agent' | 'workflow'; title: string; type: string | null; model: string | null; color: string; phase: string | null
  running: boolean; tokens: number | null; total: number; seconds: number | null; children: TreeNode[]
}

function nodeOf(a: Subagent, now: number): TreeNode {
  const tk = a.tokens ? a.tokens.in + a.tokens.out : null
  const seconds = a.started == null ? null : Math.max(0, endOf(a, now) - a.started)
  return { id: a.id, kind: 'agent', title: title(a), type: a.type, model: a.model ?? null, color: modelColor(a.model), phase: a.phase ?? null, running: !a.finished, tokens: tk, total: tk ?? 0, seconds, children: [] }
}

/** Annida per `depth`: il genitore di un nodo è il precedente con depth − 1; senza, sta in cima. */
function nest(items: readonly Subagent[], now: number): TreeNode[] {
  const roots: TreeNode[] = []
  const stack: { depth: number; n: TreeNode }[] = []
  for (const a of items) {
    const n = nodeOf(a, now)
    while (stack.length && stack[stack.length - 1].depth >= a.depth) stack.pop()
    const parent = stack[stack.length - 1]
    if (parent && parent.depth === a.depth - 1) parent.n.children.push(n); else roots.push(n)
    stack.push({ depth: a.depth, n })
  }
  return roots
}

function sum(n: TreeNode): number {
  n.total = (n.tokens ?? 0) + n.children.reduce((s, c) => s + sum(c), 0)
  return n.total
}

/** L'albero sotto la sessione, in ordine di partenza; i sottoagenti di un workflow sotto il nodo del workflow. */
export function tree(items: readonly Subagent[], now: number): TreeNode[] {
  const ord = [...items].sort((x, y) => (x.started ?? Infinity) - (y.started ?? Infinity))
  const out: { at: number; n: TreeNode }[] = nest(ord.filter(a => !a.wf), now).map(n => ({ at: items.find(a => a.id === n.id)?.started ?? Infinity, n }))
  const wfs = [...new Set(ord.filter(a => a.wf).map(a => a.wf!))]
  for (const w of wfs) {
    const mine = ord.filter(a => a.wf === w)
    const kids = nest(mine, now)
    const starts = mine.map(a => a.started).filter((x): x is number => x != null)
    const t0 = starts.length ? Math.min(...starts) : null
    const running = mine.some(a => !a.finished)
    const t1 = running ? now : Math.max(...mine.map(a => endOf(a, now)))
    out.push({ at: t0 ?? Infinity, n: { id: `wf:${w}`, kind: 'workflow', title: w, type: null, model: null, color: 'var(--text2)', phase: null, running, tokens: null, total: 0, seconds: t0 == null ? null : Math.max(0, t1 - t0), children: kids } })
  }
  const roots = out.sort((x, y) => x.at - y.at).map(x => x.n)
  for (const r of roots) sum(r)
  return roots
}
