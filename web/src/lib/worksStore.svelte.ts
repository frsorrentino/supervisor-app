import type { CmdResult, WorksAll, WorksPage } from './contract'
import { newCmd } from './transport'

// app-lavori-per-aree-27-12: le risposte dell'op `works`, una per sessione. All'apertura si vede subito l'ultima salvata, poi quella nuova;
// si rilegge solo quando la vista è aperta e `sessions[].works_rev` è cambiato, mai a ogni stato (letture leggere, 11/11).
type Run = (c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>
export const WORKS_KEY = 'cm.works', WORKS_ALL_KEY = 'cm.works_all'
/** Quante sessioni restano salvate in questo browser, le ultime aperte. */
const KEEP = 12
let keeps = false

export function decodeWorks(text: string): WorksPage | null {
  try { const p = JSON.parse(text) as WorksPage; return p && Array.isArray(p.works) && p.counts ? p : null } catch { return null }
}
function read(): Record<string, WorksPage> {
  try { const x = JSON.parse(localStorage.getItem(WORKS_KEY) ?? '{}'); return x && typeof x === 'object' ? x : {} } catch { return {} }
}

let every = $state.raw<WorksAll | null>(null)
let everyFailed = $state(false)
let everyRev: string | null = null, everyFlying = false

let pages = $state<Record<string, WorksPage>>({})
let failed = $state<Record<string, true>>({})
/** Il `works_rev` della risposta che si ha, solo di questa visita: alla prossima si rilegge. */
const have = new Map<string, string>()
const flying = new Set<string>()

/** Con un PC vero le risposte si salvano e all'apertura si riprendono; la demo non salva: i suoi lavori non devono comparire fra quelli veri. */
export function keepWorks() { keeps = true; pages = read(); try { every = decodeWorksAll(localStorage.getItem(WORKS_ALL_KEY) ?? '') } catch { /* si legge dal PC */ } }

export const worksOf = (session: string): WorksPage | null => pages[session] ?? null
/** L'ultima lettura non è arrivata e non c'è niente di salvato: si offre «Riprova». */
export const worksFailed = (session: string): boolean => !!failed[session] && !pages[session]

export async function loadWorks(run: Run, session: string, rev: string | null | undefined): Promise<void> {
  const want = rev ?? ''
  if (flying.has(session) || have.get(session) === want) return
  flying.add(session)
  try {
    const r = await run(newCmd('works', session, session))
    const p = r?.ok ? decodeWorks(r.text) : null
    if (!p) { failed = { ...failed, [session]: true }; return }
    have.set(session, want)
    const { [session]: _f, ...left } = failed; failed = left
    const { [session]: _p, ...others } = pages
    pages = { ...others, [session]: p }
    if (keeps) try { localStorage.setItem(WORKS_KEY, JSON.stringify(Object.fromEntries(Object.entries(pages).slice(-KEEP)))) } catch { /* restano per la visita */ }
  } finally { flying.delete(session) }
}

export function decodeWorksAll(text: string): WorksAll | null {
  try { const p = JSON.parse(text) as WorksAll; return p && Array.isArray(p.sessions) ? p : null } catch { return null }
}
/** app-lavori-insieme-28-12: i lavori di tutte le sessioni, op `works_all`: una risposta sola, riletta a pagina aperta quando cambia `works_all_rev`. */
export const worksAll = (): WorksAll | null => every
export const worksAllFailed = (): boolean => everyFailed && !every
export async function loadWorksAll(run: Run, rev: string | null | undefined): Promise<void> {
  const want = rev ?? ''
  if (everyFlying || everyRev === want) return
  everyFlying = true
  try {
    const r = await run(newCmd('works_all', null))
    const p = r?.ok ? decodeWorksAll(r.text) : null
    everyFailed = !p
    if (!p) return
    everyRev = want; every = p
    if (keeps) try { localStorage.setItem(WORKS_ALL_KEY, r!.text) } catch { /* resta per la visita */ }
  } finally { everyFlying = false }
}
