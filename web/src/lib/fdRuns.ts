import type { FdRun, FdRuns } from './contract'

// app-home-affectui-15-12 (contratto 1.178): il risultato dell'op passiva `fd_runs`, letto come `kpi`. Senza fable-director
// (`available` false) nessun run, anche se il relay ne mandasse; un testo senza `runs` è null.
export function parseFdRuns(text: string): FdRuns | null {
  let j: Partial<FdRuns> & { runs?: unknown }
  try { j = JSON.parse(text) } catch { return null }
  if (!j || typeof j !== 'object' || !Array.isArray(j.runs)) return null
  const available = j.available === true
  const gate = { warn: Number(j.gate?.warn ?? 2), block: Number(j.gate?.block ?? 3) }
  const runs = available ? (j.runs as Partial<FdRun>[]).filter(r => typeof r?.id === 'number').map((r): FdRun => ({
    id: r.id!, at: Number(r.at ?? 0), session: r.session ?? null, task: r.task ?? null, type: r.type ?? null, outcome: String(r.outcome ?? 'ok'),
    budget_out: r.budget_out ?? null, used_out: r.used_out ?? null, budget_in: r.budget_in ?? null, used_in: r.used_in ?? null,
    ratio: typeof r.ratio === 'number' ? r.ratio : null, tokens_eq: r.tokens_eq ?? null, models: Array.isArray(r.models) ? r.models : [] })) : []
  return { at: Number(j.at ?? 0), available, gate, runs }
}
