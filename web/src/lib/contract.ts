// Il contratto con il PC (contract/README.md), lo stesso JSON che legge l'app Android: qui solo i tipi e la lettura.
// I test leggono le fixture di ../contract, come quelli Kotlin.

export type SessionState = 'waiting' | 'busy' | 'idle' | 'awaiting' | 'gone'
/**
 * La regola unica di «al lavoro» (app-awaiting-uniforme-15-11, seguito della segnalazione di Franz del 15/11 07:58 su una sessione): il relay dà
 * `awaiting` prima di `busy` quando Franz ha scritto alla sessione, e da lì il turno è suo. Chi lavora e intanto aspetta Franz (domanda,
 * needs_you) è ferma: lo decide chi chiama, con `waitingSince`. Lo stesso in Model.kt (`SessionState.atWork`).
 */
export const atWork = (s: { state: SessionState }): boolean => s.state === 'busy' || s.state === 'awaiting'
/** Contratto 1.53: la riga che spiega l'opzione e l'opzione consigliata. */
export type Option = { n: number; label: string; description?: string | null; recommended?: boolean }
export type Question = { id: string; kind: 'permission' | 'ask' | 'plan'; text: string; options: Option[]; tier: 'low' | 'medium' | 'high'; asked_at: number
  /** Contratto 1.161: «don't ask again» c'è davvero; assente con un relay precedente. */
  allow_all?: boolean | null
  /** Contratto 1.161: le voci fisse in fondo al dialogo che ci sono, "type" e "chat"; assente se non letta dallo schermo. */
  foot?: string[] | null
  /** Contratto 1.56: il testo senza segreti, solo quando diverso da `text`. */
  preview?: string | null
  /** Contratto 1.101, solo per un permesso: cosa si approva, una riga, senza segreti; assente con un relay precedente. */
  what?: string | null
  /** Contratto 1.101, solo per un permesso: il testo del dialogo, senza segreti. */
  body?: string | null
  /** Contratto 1.181: quando Claude Code blocca da solo la richiesta (epoch s), e che per questo è urgente; assenti senza conto alla rovescia. */
  expires_at?: number | null; urgent?: boolean | null
  /** Contratto 1.181: la sessione aspetta ma il relay non riconosce il dialogo: `text` lo dice, `options` è vuoto, nessun tasto di risposta. */
  unreadable?: boolean | null
  /** Contratto 1.200: nel terminale una domanda di un server MCP copre questo permesso; `id` è la sua scheda in `elicitations`, assente se non ce n'è una. */
  covered_by?: { server: string; id?: string | null } | null }
/** Contratto 1.55: una domanda risolta al terminale, nello stato per 5 minuti. */
/** Contratto 1.66: question | turn_failed | quota_limit | task_red. */
/** Contratto 1.80: `closes` = come si chiude da sola (answer | prompt | check); `expires_at` per needs_you (epoch s). */
export type Attention = { kind: string; session?: string | null; ref?: string | null; title: string; since: number; closes?: string | null; expires_at?: number | null
  /** Contratto 1.130: l'id della domanda che aspetta, per aprire la sua scheda «Ti aspetta». */
  wid?: string | null
  /** Contratto 1.180 e 1.181: da fare adesso; una domanda il cui dialogo non si riconosce. */
  urgent?: boolean | null; unreadable?: boolean | null }
export type Resolved = { id: string; text: string; at: number; by: string }
/** Contratto 1.60: `preview` = short e full senza segreti, solo quando il relay ha nascosto qualcosa. */
export type Outcome = { short: string; full: string; at: number; preview?: { short: string; full: string } | null }
export type Model = { id: string; label?: string | null }
/** Contratto 1.158: `sessions[].subagents` e la risposta dell'op `subagents`. `items` al più 3 nello stato (prima quelli al lavoro), fino a 30 dall'op. */
export type Subagents = { n: number; running: number; at?: number | null; items: Subagent[]; workflows?: { id: string; n: number; running: number }[] | null }
/** Un sottoagente: `finished` decide se è finito (un fork senza trascrizione ha `ended` null anche da finito); `wf` e `phase` solo nei Workflow. */
export type Subagent = { id: string; type: string; desc: string; model?: string | null; bg: boolean; depth: number; started?: number | null; ended?: number | null; finished: boolean; tokens?: { in: number; out: number } | null; wf?: string; phase?: string }

export type Goal = { text: string; since: number; met?: boolean | null }

export type Session = {
  /** Contratto 1.158 (app-sottoagenti-23-11): i sottoagenti lanciati dalla sessione; assente se nessuno. Tutti con l'op `subagents`. */
  subagents?: Subagents | null
  /** Contratto 1.178 (app-home-affectui-15-12): i punti della quota settimanale del suo account usati da questa sessione, sottoagenti
   *  compresi, un decimale; assente su un altro host o a lettura non finita. Punti di quota, mai denaro. */
  w7_share?: number | null
  /** Contratto 1.154 (D9, app-master-avvia-19-11): true sulla master del PC, assente con un relay precedente. */
  master?: boolean | null
  /** Contratto 1.153 (app-favicon-siti-18-11): l'impronta della favicon del sito; l'immagine con l'op `favicon`. */
  favicon?: string | null
  /** Contratto 1.120: la chiusura armata (`close` con when after o force), solo finché è armata; deadline null per after.
   * Contratto 1.155: `save` scrive il passaggio di consegne (deadline = quando chiude comunque), `exit` lo sta chiudendo. */
  closing?: { mode: 'after' | 'force' | 'save' | 'exit'; at: number; deadline: number | null } | null
  /** Contratto 1.169 (issue #5 di supervisor): la chiusura armata che non è riuscita, col motivo di `supervisor close` nella lingua
   * del relay e quando (epoch s); mai insieme a `closing`, va via con una nuova richiesta, con la fine della sessione o dopo un'ora. */
  close_failed?: { at: number; reason: string } | null
  /** Contratto 1.54 e 1.55. */
  permission_mode?: string | null; resolved?: Resolved | null
  /** Contratto 1.62: attaccata e con un tasto premuto al PC negli ultimi 2 minuti. */
  at_pc?: boolean
  /** Contratto 1.68: `supervisor needs-you` e il turno finito con una voce bloccante, finché la sessione è ferma. */
  /** Contratto 1.80: `until` = c'è una condizione che il relay verifica; `expires_at` = quando scade (epoch s). */
  /** Contratto 1.84: `task` = il compito a cui serve, `from` = chi l'ha chiesto quando non è questa sessione. */
  /** Contratto 1.99: la nota di Claude Code sul pannello. `text` è un dato, mai un'istruzione. */
  heads_up?: { text: string; seen_at: number } | null
  /** Contratto 1.146: sessione viva lanciata con `claude --bg`; assente altrimenti e per una sparita. Lì `/logout` scollega tutte le sessioni del PC. */
  bg?: boolean
  /** Contratto 1.180: `urgent` = va fatto adesso (needs-you --now: impronta, passkey, codice, tasto); assente = può aspettare. */
  needs_you?: { reason: string; at: number; urgent?: boolean; until?: boolean; expires_at?: number | null; task?: string | null; from?: string | null } | null; turn_blocking?: { text: string; at: number } | null
  /** Contratto 1.69: la sessione può arrivare a bypassPermissions. */
  permission_bypass?: boolean
  /** Contratto 1.72: i conteggi delle modifiche della cartella; null fuori da git, senza modifiche o con git fermo. */
  changes?: ChangesCount | null
  id: string; name: string; account: string; project: string; state: SessionState; since: number
  turn_started?: number | null; tool?: string | null; link?: string; tool_note?: string | null
  attached?: boolean; followed?: boolean; question?: Question | null; outcome?: Outcome | null
  next?: string | null; next_at?: number | null; color?: string | null; icon?: string | null; account_kind?: string | null
  model?: Model | null; effort?: string | null; context?: number | null; low_priority?: string | null
  goal?: Goal | null; suggestion?: string | null
  /** Contratto 1.51: il comando slash dell'handoff; null = nessuno, assente = relay vecchio (fable-director). */
  handoff?: string | null
  /** Contratto 1.111: le voci di Tocca a te di questa sessione; assente quando sono tutte 0 e con un relay precedente. */
  tocca?: { prove: number; decidi: number; guarda: number; segui: number; rispondi?: number } | null
  /** Contratto 1.37: assenti nello stato quando non valorizzati; la lettura mette null / false / null. */
  advice?: Advice | null; finished?: boolean; duplicate_of?: string | null
  /** Contratto 1.177 (supervisor 0.8.256): solo nello stato di Franz, il nome dell'accesso limitato della cartella di questa sessione. */
  guest?: string | null
  /** Contratto 1.38: i Prossimi dell'ultimo esito, col «!» tolto; `blocking` = sblocca un lavoro fermo. */
  next_steps?: NextStep[] | null
  /** Contratto 1.84: per una sessione chiusa, lo stato salvato alla chiusura; `session_id` per riprenderla con Riprendi. */
  closed?: ClosedState | null
  /** Contratto 1.162: le tappe della prova del compito in verifica; assente senza un compito in verifica. */
  steps?: ProofSteps | null
  /** Contratto 1.184: cambia quando cambia la risposta di `works`; assente = nessun lavoro e nessun file. */
  works_rev?: string | null
}
/** Contratto 1.155: `handoff` e `file` = chiusa dopo il passaggio di consegne; `reason` = il salvataggio è scaduto. */
export type ClosedState = { at: number; outcome?: string | null; next?: string | null; dirty_n?: number | null; dirty?: string[] | null; session_id?: string | null; handoff?: boolean | null; file?: string | null; reason?: string | null }

/** Contratto 1.152: `wid` = la scheda della voce, che il tocco apre. */
export type NextStep = { text: string; blocking: boolean; wid?: string | null }

/** Contratto 1.37: il consiglio di fable-director; `when` "now" o "next_task", `differs` = il puntino sul tasto. */
export type Advice = { model: string; effort: string; reason: string; switch_cost_tokens: number; at: number; source: string; when: 'now' | 'next_task'; differs: boolean }
/** Contratto 1.37: un compito che aspetta l'ok; `deploy` = esce in produzione. */
/** Contratto 1.81: `options` = le 2-4 etichette fra cui scegliere (un tasto per opzione al posto di «Approva»); assente = solo un ok. */
export type SuggestionKind = 'recurring' | 'cleanup' | 'deadline' | 'quota' | 'choice' | 'followup' | 'unsaved' | 'waiting' | 'idea' | 'proposal' | 'reminder' | 'heads_up'
// Contratto 1.88: rank (0-9, 0 in cima; assente = 5), source, options sulle choice; prompt non più nello stato.
export type Suggestion = { id: string; kind: SuggestionKind | string; key: string; text: string; prompt?: string; at: number; expires_at?: number | null; rank?: number | null; source?: 'script' | 'master' | string | null; options?: string[] | null; link?: string | null
  /** Contratto 1.138: per una voce di kind monitor, la pagina della soglia scattata (`link` resta la scheda nell'app). */
  url?: string | null
  /** Contratto 1.172: per una voce `heads_up` (la nota «Heads up» che Claude Code scrive sopra il campo di una sessione) la sessione che
   *  l'ha scritta e il rimedio da proporle, in inglese; assenti sulle altre voci. */
  session?: string | null; remedy?: string | null }
export type UsageToday = { session: string; account: string; tokens: number; share: number }
/** Contratto 1.99: `untested`, `undo`, `undo_how`, `precedent`, `also`, ognuno solo se dichiarato: assente vuol dire «non dichiarato». */
export type Approval = { task: string; title: string; what: string; where: string; deploy: boolean; requested_at: number; advice?: WaitAdvice | null; options?: string[]; untested?: string | null; undo?: string | null; undo_how?: string | null; precedent?: { task: string; short?: string | null; relation: string } | null; also?: { task: string; short?: string | null }[] | null; wid?: string | null; silence_until?: number | null
  /** Contratto 1.160: si può dare il silenzio assenso (false su scelte e su ciò che pubblica o paga). */
  silence_ok?: boolean | null }
export type ProveSummary = { n: number; builds: number; red: number; ko: number }
export type DecisionsSummary = { n: number; here: number; tasks: number; snoozed: number }
/** Contratto 1.113: il conto unico di Tocca a te; `today` le voci chiuse da sole oggi (`kind` pause, prova, needs_you; `rule` 1-4). */
export type ToccaClosed = { task: string; short?: string | null; kind: string; rule: number; at: number }
export type ToccaState = { n: number; prove: number; decidi: number; rispondi?: number; today?: { n: number; items: ToccaClosed[] } | null }
/**
 * Contratto 1.151 (app-riall-1-dati-16-11): `attese` è la lista unica di ciò che aspetta la persona. `rev` cambia quando entra o
 * esce una voce, o ne cambiano titolo o tasti; `closed` le voci chiuse negli ultimi 10 minuti, da chiunque (cade per prima sopra gli 8 KB).
 */
/** Contratto 1.162: le tappe della prova; `key` test | ci | prerelease | proof, `state` todo | run | ok | ko. */
export type ProofStep = { key: string; label: string; state: 'todo' | 'run' | 'ok' | 'ko' | string; at: number | null }
export type ProofSteps = { task: string; items: ProofStep[] }
export type AtteseState = { rev: string; n: number; closed?: { id: string; at: number }[] | null }
export type ProveItem = { id: number; task: string; short?: string | null; title?: string | null; session?: string | null; project?: string | null; build: string; dove?: string | null; fai: string; atteso: string; at: number; wid?: string | null; silence_until?: number | null; silence_ok?: boolean | null }
/** Contratto 1.106: un file consegnato da una sessione con SendUserFile; `caption`, `files`, `notes`, `replaced` solo nell'op `results`. */
export type ResultItem = {
  id: string; session?: string | null; title: string; kind: 'video' | 'mockup' | 'image' | 'document' | 'other' | string; mime?: string | null
  path: string; size?: number | null; at: number; duration_s?: number | null; version: number; versions: number; changed?: string | null; seen_at?: number | null
  caption?: string | null; files?: TranscriptFile[]; notes?: ResultNote[]; replaced?: boolean | null
}
export type ResultNote = { at: number; text: string; pos_s?: number | null }
/** Contratto 1.106, `state.results`: l'ultima versione di ogni lavoro non visto, al massimo 10; assente a indice vuoto. */
export type ResultsSummary = { n_unseen: number; items: ResultItem[] }
export type ResultGroup = { title: string; project?: string | null; session?: string | null; kind: string; at: number; versions: number; unseen: boolean; items: ResultItem[] }
/** Contratto 1.106, op `results`. */
/** `next` (1.184), solo con `arg` `session=`: l'`at` da cui chiedere il seguito, `session=<nome>&before=<next>`. */
export type ResultsPage = { groups: ResultGroup[]; n_unseen: number; more: boolean; next?: number | null }

/**
 * Contratto 1.184, op `works` (app-lavori-per-aree-27-12): tutti i lavori di una sessione: fatti dal più vecchio, in corso, fila, in attesa,
 * non riusciti. `at` = chiusura, `since` = da quando è in corso, `place` = posto nella fila; `areas` vuoto sotto i sei lavori; `chat_at` =
 * il momento a cui apre «Apri in chat» (`transcript` con `n:at=`), null senza. `waits.on` person o external.
 */
export type WorkFile = { id: string; kind: string; duration_s?: number | null; seen?: boolean | null }
export type WorkWaits = { on?: string | null; who?: string | null; until?: number | null; text?: string | null }
export type Work = {
  id: string; area?: string | null; short: string; text?: string | null; state: 'done' | 'now' | 'queued' | 'waiting' | 'failed' | string
  place?: number | null; at?: number | null; since?: number | null; waits?: WorkWaits | null; files?: WorkFile[] | null; chat_at?: number | null
  /** Contratto 1.188: da quando gira il controllo del lavoro (epoch s), e true se è nella coda della notte; assenti se non valgono. */
  checking?: number | null; night?: boolean | null
}
export type WorkCounts = { done: number; now: number; queued: number; waiting: number; failed: number }
export type WorksPage = { at: number; session: string; counts: WorkCounts; areas?: (WorkCounts & { name: string })[] | null; works: Work[]; files_total?: number | null; more?: boolean | null }
/**
 * Contratto 1.188, op `works_all` (app-lavori-insieme-28-12): una risposta per tutte le sessioni con un lavoro aperto o chiuso oggi; di ognuna
 * i soli aperti e quelli chiusi oggi. `name` = come si chiama in `sessions[]` dello stato, `session` il nome del registro. `cover` = il file dell'ultimo lavoro finito che ha un'immagine; `yesterday` = i finiti di ieri. `session`
 * può essere di una sessione chiusa o di un altro host. Si rilegge quando cambia `works_all_rev` dello stato, non la `rev` di qui.
 */
export type WorksOf = { session: string; name?: string | null; works: Work[]; cover?: WorkFile | null }
export type WorksAll = { at: number; rev?: string | null; yesterday?: number | null; more?: boolean | null; sessions: WorksOf[] }

/** Contratto 1.102: `state.seguiti`, assente quando è tutto a zero. */
export type SeguitiSummary = { rimasto: number; altrove: number; promemoria: number }
/** `stale` null: non si sa, `why` dice perché; con `stale` vero `why` è `paths:N` o `check`. */
export type RimastoItem = { product: string; key: string; title: string; where?: string | null; stale: boolean | null; why?: string | null; session?: string | null; aligned_version?: string | null; aligned_at?: number | null; task?: string | null }
export type AltroveRun = { id: string; text: string; complete: boolean; at?: number | null; total: number; done: number; positive: string[]; errors: string[]; running: boolean; task?: string | null }
export type Promemoria = { id: string; text: string; created_at?: number | null; expires_at?: number | null; at_time?: number | null }
export type PromemoriaFired = { id: string; text: string; outcome: string; at?: number | null }
/** Contratto 1.102, op `seguiti`. */
export type SeguitiPage = { at: number; rimasto: RimastoItem[]; altrove: AltroveRun[]; promemoria: Promemoria[]; promemoria_scattati: PromemoriaFired[] }
/** Contratto 1.100: `state.prima_raccolta`, assente se non è mai partita e a giro fatto. */
export type PrimaRaccoltaSummary = { status: string; done: number; total: number; ask?: boolean; first_round_at?: number | null }
export type PrimaRaccoltaSection = { key: string; dove?: string | null; n: number; text?: string | null; why?: string | null; when?: string | null }
/** Contratto 1.100, op `prima_raccolta`. */
export type PrimaRaccoltaPage = { at: number; status: string; done: number; total: number; consent?: boolean | null; ask_text?: string | null; cost: number; sections: PrimaRaccoltaSection[]; first_round?: { at?: number | null; cost?: string | null } | null
  /** Contratto 1.139: la domanda breve mentre è aperta (`text` una riga, `note` la riga piccola, `yes` e `later` i due tasti), se no null. */
  ask?: PrimaRaccoltaAsk | null }
export type PrimaRaccoltaAsk = { text: string; note?: string | null; yes: string; later: string; first_round?: boolean }
export type ProveGroup = { build: string; n: number; at: number; tasks: string[]; prove: ProveItem[] }
/**
 * Contratto 1.134: una prova sola, dall'op `prove` con `arg` = il suo numero (app-prova-link-10-11). `state` todo | ok | ko | red;
 * `text` le parole della persona per ko, il motivo per red; `at` l'ora dell'esito o di quando è stata scritta.
 */
export type ProvaOne = { id: number; task: string; short: string | null; title: string | null; session: string | null; project: string | null; build: string; dove: string | null; fai: string; atteso: string; state: 'todo' | 'ok' | 'ko' | 'red'; text: string | null; at: number }
export type ProvePage = { at: number; n: number; builds: number; groups: ProveGroup[]; ko: (Omit<ProveItem, 'title' | 'session' | 'project'> & { text: string })[]; red: { task: string; short?: string | null; reason?: string | null; at: number }[] }
export type DecisionItem = { kind: string; task?: string | null; short?: string | null; title?: string | null; session?: string | null; project?: string | null; reason?: string | null; since: number; where?: string | null; undo?: string | null; undo_how?: string | null; what?: string | null; where_to?: string | null; options?: string[] | null; untested?: string | null
  /** Contratto 1.104: l'inizio del piano e cosa si aspetta (ok, choice, pc, other); `title` è il titolo intero. */
  plan_start?: string | null; asks?: string | null
  /** Contratto 1.107: la pausa aspetta che la persona provi qualcosa; `release` il tag della pre-release, `web` la versione web. */
  prova?: Prova | null; wid?: string | null }
export type Prova = { project?: string | null; release?: string | null; web?: string | null }
export type DecisionGroup = { key: string; title: string; cause?: string | null; items: DecisionItem[]; unblocks: string[]; weight: number; where?: string | null; since: number; note?: string | null; refs: string[] }
export type DecisionsPage = { at: number; n: number; here: number; tasks: number; snoozed: number; groups: DecisionGroup[] }
/** Contratto 1.76: una voce della vista «Impegni» del registro; `waits` = chi aspetta chi (`person` = l'utente). */
export type Commitment = {
  /** Contratto 1.79: `short` = il titolo breve, 1-28 caratteri su una riga, mai «…»; assente con un relay precedente. */
  task: string; title: string; short?: string | null; project?: string | null; session?: string | null
  state: 'proposed' | 'assigned' | 'running' | 'awaiting_ok' | 'approved' | string; lane?: string | null; plan?: string | null
  approved: boolean; approved_at?: number | null; approved_by?: string | null
  age_s: number; last_step?: { at: number; kind: string; text: string } | null; idle_s: number
  next?: string | null; waits?: { who: string; on: string } | null
  expected?: string | null; outcome_kind?: string | null
  check?: { outcome: string; at: number } | null; paused?: { reason: string; at: number; by?: string | null
    /** Contratto 1.88 e 1.163: person, external, standby (messo da parte da Franz: fuori da «Per te», elencato in «In stand by») o null. */
    waits?: string | null } | null; stalled: boolean
}

/** Contratto 1.86: la quota della settimana ora per ora, `steps` = [ora da `start`, percentuale], una voce a ogni cambio. */
export type WeekPoints = { start: number; steps: [number, number][] }
/** Contratto 1.86: da dove viene la settimana, in punti di `w7` (la somma è `w7`). */
export type WeekOrigins = { sessions: number; automations: number; requests: number }
/** Contratto 1.178 (app-home-affectui-15-12): un budget chiuso di fable-director. `ratio` = used_out/budget_out, quello che il gate
 *  confronta con `gate.warn` e `gate.block`; senza la misura dello Stop hook `used_*`, `ratio` e `tokens_eq` sono null e `models` []. */
export type FdRun = {
  id: number; at: number; session: string | null; task: string | null; type: string | null; outcome: string
  budget_out: number | null; used_out: number | null; budget_in: number | null; used_in: number | null; ratio: number | null
  tokens_eq: number | null; models: string[]
}
/** Contratto 1.178: l'op passiva `fd_runs`, gli ultimi 30 run dal più vecchio; `available` false senza fable-director. */
export type FdRuns = { at: number; available: boolean; gate: { warn: number; block: number }; runs: FdRun[] }
export type QuotaAccount = {
  h5?: number | null; w7?: number | null; reset_w7?: number | null; reset_h5?: number | null; stale?: boolean; kind?: string | null
  w7_points?: WeekPoints | null; w7_origins?: WeekOrigins | null
}
/** Contratto 1.89: `seen` comprende l'ultimo arrivo tenuto dal relay; `cmd_at` = l'ultimo comando con l'uid del dispositivo. */
export type Device = { uid: string; name: string; kind?: string | null; seen?: number | null; cmd_at?: number | null }
/** Contratto 1.89: l'ultimo segno di vita, il più recente fra lettura e comando; null se non c'è nessuno dei due. */
export const lastSign = (d: Device): number | null => {
  const xs = [d.seen, d.cmd_at].filter((x): x is number => x != null)
  return xs.length ? Math.max(...xs) : null
}
export type Recurring = { id: string; label: string; prompt: string; param?: boolean }
/** Contratto 1.75: un host remoto confermato, dall'ultima lettura del poller; con `up` false i numeri sono null e `error` dice perché.
 *  `cpu` fra 0 e 1, RAM e disco in byte (il disco della radice delle sessioni), `sessions` = i nomi delle sessioni vive lì. */
export type HostStatus = {
  name: string; up: boolean; at: number | null; error: string | null; cpu: number | null
  ram_used: number | null; ram_total: number | null; disk_free: number | null; disk_total: number | null; sessions: string[]
}
/** Contratto 1.75: una pubblicazione di oggi, la più nuova prima; `url` null per un remoto non GitHub. */
export type Published = { at: number; kind: 'release' | 'push' | 'deploy' | string; project: string; text: string; url: string | null }

/**
 * Contratto 1.185 (app-pubblica-avanzamento-27-12): a che punto è l'uscita di un ok che dice dove esce. `state` wait (niente ancora
 * partito, `items` vuoto), run, ko (una ferma e nessuna in corso), ok (tutte, `end` l'ora dell'ultima; resta 10 minuti). `items` può
 * crescere. `why`, solo su ko: il nome del primo passo fallito nel workflow.
 */
export type ExitItem = { name: string; state: 'run' | 'ok' | 'ko'; at: number; url?: string | null; why?: string | null }
export type Exit = { task: string; short?: string | null; session?: string | null; ok_at: number; state: 'wait' | 'run' | 'ko' | 'ok'; end?: number | null; items: ExitItem[] }

export type Project = { path: string; name: string; account: string; last_used?: number | null }
export type NightItem = { id: string; dir: string; name: string; prompt: string; added: number; started?: number | null }
/** `report` (contratto 1.44): l'ultimo rapporto della notte; assente senza rapporto o con un relay precedente. */
export type NightReportRef = { date: string; generated_at: number }
/** Contratto 1.49: `master` = `night_add` accetta la master (`NIGHT_TARGET`). */
export type Night = { queued: number; running?: string | null; items?: NightItem[] | null; report?: NightReportRef | null; master?: boolean }
/** Contratto 1.46: una riga dell'agenda, tutta testo libero; le righe nell'ordine del file, `more` = tagliate sopra i 60 KB. */
export type AgendaRow = {
  state: string; scope: string; blocks: string; title: string; short?: string | null; ref: string
  /** Contratto 1.47: il dettaglio con gli a capo (null = non scritto) e `AAAA-MM-GG` fino a cui è sospesa. */
  detail?: string | null; until?: string | null
  /** Contratto 1.47: la chiave della riga, scelta dal relay; cambia a ogni modifica. */
  key?: string
}
/** `owner` (contratto 1.47): il valore di `blocks` che indica l'utente. */
export type AgendaPage = { rows: AgendaRow[]; more: boolean; owner?: string | null }
/** Contratto 1.77, op `done`: i compiti chiusi in un giorno con la prova (`kind` ∈ release|commit|file|check) e i giorni prima col conteggio. */
export type DoneProof = { kind: string; value: string; url?: string | null }
export type DoneRow = { task: string; title: string; short?: string | null; project?: string | null; session?: string | null; at: number; outcome: 'green' | 'cancelled' | 'failed' | string; proof?: DoneProof | null
  /** Contratto 1.159: chiuso per silenzio assenso; assente = chiuso in un altro modo. */
  silence?: { kind: 'ok' | 'prova' | string; until: number } | null }
export type DonePage = { date: string; rows: DoneRow[]; days: { date: string; n: number }[]; more: boolean }
export type RecapItem = { project: string; done: string; next?: string | null }
export type Recap = { date: string; items: RecapItem[] }
export type EventKind = 'reminder' | 'question' | 'answered' | 'outcome' | 'gone' | 'launched' | 'quota' | 'resumed' | 'recap' | 'night_report' | 'restart_failed' | 'relay_stale' | 'task_check' | 'quota_limit' | 'turn_failed' | 'week_unused' | 'week_pace' | 'needs_you' | 'turn_blocking' | 'attention_reminder' | 'task_stalled' | 'elicitation' | 'attention_closed'
export type Event = { key: string; kind: EventKind; session?: string | null; account?: string | null; ts: number; title: string; body?: string; ref?: string | null
  /** Contratto 1.56: titolo e corpo senza segreti. */
  preview?: { title: string; body?: string } | null
  /** Contratto 1.58, `quota_limit`. */
  reset_at?: number | null; window?: string | null; other_account?: string | null; other_model?: string | null; actions?: string[] | null
  /** Contratto 1.61 (`turn_failed`) e 1.62 (`quiet`: senza suono, Franz è al PC). */
  reason?: string | null; continue_text?: string | null; quiet?: boolean
  /** Contratto 1.68, `attention_reminder`: il kind della voce che aspetta ancora. */
  attention_kind?: string | null
  /** Relay 0.8.30: il `turn_failed` chiuso, riscritto senza `continue_text` e con l'ora della chiusura. */
  settled_at?: number | null
  /** Contratto 1.78: sui `task_check` l'esito (true = verde), perché il titolo non porta più ✓ o ✗; null altrove e con un relay precedente. */
  ok?: boolean | null
  /** Contratto 1.160, `attention_closed`: l'id dell'attesa della voce chiusa altrove. */
  wid?: string | null }

// Trascrizione (contratto 1.22): `in` comprende la cache; `queued` = scritta a turno in corso e non ancora presa; `cut` = accorciata dal PC.
export type TranscriptTurn = { started?: number | null; ended?: number | null; in?: number | null; out?: number | null }
export type TranscriptFile = { path: string; mime?: string | null; size?: number | null }
export type TranscriptEntry = {
  id: string; role: string; text?: string | null; at?: number | null; tool?: string | null; note?: string | null
  error?: boolean | null; cut?: boolean; turn?: TranscriptTurn | null; files?: TranscriptFile[] | null
  origin?: string | null; queued?: boolean
  /** Contratto 1.99: il tipo dell'esito con cui finisce il messaggio. */
  outcome_type?: string | null
  /** Contratto 1.72: il diff del passaggio, sulle voci tool di Edit, MultiEdit, Write e NotebookEdit. */
  diff?: StepDiff | null
  /** Contratto 1.126, sulle voci `separator`: motivo, cosa ricorda la sessione da lì, il file dell'handoff. */
  reason?: string | null; memory?: string | null; handoff?: string | null
}
/** Contratto 1.93: `reset` = l'id di `after` non c'è più (riavvio, /clear): le ultime voci prendono il posto della lista. */
/** Contratto 1.127: con `n:around=<id>` la pagina porta `anchor` (l'id chiesto) e `more_after` (voci più nuove dopo). */
export type TranscriptPage = { entries: TranscriptEntry[]; more?: boolean; reset?: boolean; anchor?: string | null; more_after?: boolean }
// Contratto 1.72, il diff dal telefono: un pezzo come in `git diff -U3`, le righe che cominciano per «-», «+» o spazio.
export type Hunk = { old_start: number; old_lines: number; new_start: number; new_lines: number; lines: string[] }
/** Il diff di un passaggio di modifica; `kind` edit | create | overwrite; `cut` = oltre 200 righe, il resto con l'op `diff`. */
export type StepDiff = { path: string; kind: string; added: number; removed: number; hunks: Hunk[]; cut: boolean }
/** I conteggi delle modifiche della cartella, per la pillola della testata. */
export type ChangesCount = { files: number; added: number; removed: number; at: number }
/** Un file della vista «Modifiche»: `path` relativo alla radice, `status` modified | added | deleted | renamed | binary. */
export type ChangedFile = { path: string; status: string; added: number; removed: number; size: number | null; hunks: Hunk[]; cut: boolean }
/** Il risultato dell'op `changes`: `source` git | transcript, `base` null in un repo senza commit, `cut` oltre 50 file o 2000 righe. */
export type ChangesView = { source: string; repo: string | null; base: string | null; files: ChangedFile[]; totals: { files: number; added: number; removed: number }; cut: boolean; at: number }

/** Il `text` dell'op `changes`, coi valori di default dove mancano. */
export function decodeChanges(raw: string): ChangesView {
  const v = JSON.parse(raw)
  if (typeof v?.source !== 'string' || !Array.isArray(v?.files)) throw new Error('not a changes view')
  return {
    source: v.source, repo: v.repo ?? null, base: v.base ?? null, cut: !!v.cut, at: v.at ?? 0,
    totals: { files: v.totals?.files ?? 0, added: v.totals?.added ?? 0, removed: v.totals?.removed ?? 0 },
    files: v.files.map((f: Partial<ChangedFile> & { path: string; status: string }) => ({
      path: f.path, status: f.status, added: f.added ?? 0, removed: f.removed ?? 0, size: f.size ?? null, hunks: f.hunks ?? [], cut: !!f.cut,
    })),
  }
}

/** Il `text` dell'op `diff`: un passaggio intero, nella forma di `diff`. */
export function decodeDiff(raw: string): StepDiff {
  const d = JSON.parse(raw)
  if (typeof d?.path !== 'string') throw new Error('not a diff')
  return { path: d.path, kind: d.kind ?? 'edit', added: d.added ?? 0, removed: d.removed ?? 0, hunks: d.hunks ?? [], cut: !!d.cut }
}
/** Contratto 1.59: `/tail/<id>`, le ultime voci di una sessione viva, riscritte dal relay al massimo ogni 10 s. */
export type Tail = { session: string; id: string; tx?: string; at: number; entries: TranscriptEntry[]; more?: boolean }
/** La chiave del nodo: l'id della sessione con . # $ [ ] / cambiati in _. */
export const tailKey = (sessionId: string) => sessionId.replace(/[.#$[\]/]/g, '_')
/** Le voci del tail sulla copia: agganciate in coda se la prima c'è già, altrimenti al posto della copia troppo vecchia. */
export function withTail(old: TranscriptEntry[], tail: Tail): TranscriptEntry[] {
  const first = tail.entries[0]?.id
  if (!first) return old
  if (!old.some(e => e.id === first)) return tail.entries
  const byId = new Map(tail.entries.map(e => [e.id, e]))
  const seen = new Set(old.map(e => e.id))
  return [...old.map(e => byId.get(e.id) ?? e), ...tail.entries.filter(e => !seen.has(e.id))]
}
/** L'arg del `transcript`: la prima lettura dall'avvio chiede la pagina intera anche se il tail ha già messo delle voci. */
export const transcriptArg = (have: TranscriptEntry[], paged: boolean): string => {
  const last = have.at(-1)?.id
  return paged && last ? `200:after=${last}` : '50'
}
/** La prima pagina con le voci già in copia (dal tail): le stesse si aggiornano, le più nuove restano in coda. */
/** Mai due voci con lo stesso id: resta la prima, al suo posto (una ripresa può ricopiare i messaggi di prima; due chiavi uguali rompono l'elenco della chat). */
export function uniqueById(list: TranscriptEntry[]): TranscriptEntry[] {
  const seen = new Set<string>()
  return list.filter(e => (seen.has(e.id) ? false : (seen.add(e.id), true)))
}
/**
 * Una pagina `after` in coda; con `reset` (contratto 1.93) al posto della lista. Una voce che c'è già si aggiorna dov'è, senza
 * ripetersi in coda (app-web-chat-prima-clear-12-11).
 */
export function withAfterPage(have: TranscriptEntry[], page: TranscriptPage): TranscriptEntry[] {
  if (page.reset) return uniqueById(page.entries)
  const byId = new Map(page.entries.map(e => [e.id, e]))
  const seen = new Set(have.map(e => e.id))
  return uniqueById([...have.map(e => byId.get(e.id) ?? e), ...page.entries.filter(e => !seen.has(e.id))])
}
/**
 * La lettura continua (`after`) è partita con la lista `had` e torna quando a schermo c'è `now`: la pagina va in coda a quella di
 * adesso, così una pagina «prima» caricata nel frattempo resta in testa; se nel frattempo la coda è cambiata (un'altra lettura, un
 * ritorno in fondo) la pagina non vale più e la lista resta com'è, fino alla prossima lettura (app-web-chat-prima-clear-12-11).
 */
export function afterOnto(had: TranscriptEntry[], now: TranscriptEntry[], page: TranscriptPage): TranscriptEntry[] {
  if (page.reset) return withAfterPage(now, page)
  return had.at(-1)?.id === now.at(-1)?.id ? withAfterPage(now, page) : now
}
export const withFirstPage = (have: TranscriptEntry[], page: TranscriptPage): TranscriptEntry[] =>
  // Due voci con lo stesso id sono due chiavi uguali, e fermano il disegno della chat (app-pannello-chat-ferma-30-12).
  uniqueById(have.length ? withTail(page.entries, { session: '', id: '', at: 0, entries: have }) : page.entries)

// Ricerca (contratto 1.27): `match` = [inizio, fine] dentro `snippet`.
/** Contratto 1.127: `sid`, la conversazione del risultato; prima di un /clear di una sessione viva, il suo nome e `live` true. */
export type SearchHit = { session: string; live: boolean; project?: string | null; entry?: string | null; role?: string | null; at?: number | null; snippet: string; match?: number[]; sid?: string | null }
export type SearchPage = { hits?: SearchHit[]; more?: boolean }

/** Contratto 1.29: la cronologia di oggi; `live` distingue la stessa cartella viva e chiusa. */
/** `type`, contratto 1.98, solo su `outcome`: shipped, done, waiting, running, answer, problem o null. */
export type TimelineEvent = { at: number; kind: string; text: string; ok?: boolean | null; ref?: string | null; type?: string | null }
export type TimelineSession = { session: string; live: boolean; project?: string | null; events: TimelineEvent[] }
/** `outcomes_n` e `outcomes_settled_n`, contratto 1.98: contati prima dei tagli; assenti con un relay vecchio. */
export type TimelinePage = { since: number; sessions: TimelineSession[]; more?: boolean; outcomes_n?: number; outcomes_settled_n?: number }

/** Contratto 1.176 (app-preferiti-12-12): una cartella preferita o una sottocartella di un gruppo; `path` assoluto (realpath), `open` e
 *  `session` = una sessione gira lì, e quale. */
export type FavoriteChild = { path: string; name: string; open: boolean; session?: string | null }
/** `group` = si apre col foglio delle sue sottocartelle (`children`, dalla più recente, al più 60); `missing` = la cartella non c'è più. */
export type Favorite = FavoriteChild & { group: boolean; missing?: boolean | null; children?: FavoriteChild[] | null }

/** Contratto 1.177: le impostazioni che l'ospite vede di sé; `expires` `AAAA-MM-GG` o null = mai. */
export type GuestSettings = { new_sessions: boolean; new_pratiche: boolean; past: boolean; expires?: string | null }
/** `pct` null finché non si sa; `cap` null = senza tetto; `near` = oltre l'80% del tetto. */
export type GuestUsage = { pct?: number | null; cap?: number | null; at_cap: boolean; near: boolean }
/** Chi è l'ospite e su che cartella (`folder` = l'ultimo pezzo del percorso). */
export type Guest = { name: string; folder: string; settings: GuestSettings; usage: GuestUsage; expired: boolean }

export type State = {
  v: number; ts: number; host: string
  /** Contratto 1.176: i preferiti nell'ordine d'aggiunta; assente quando non ce n'è nessuno (con `fav_add` in `ops` = elenco vuoto). */
  favorites?: Favorite[] | null
  /** Contratto 1.177: presente solo nello stato del canale di un ospite (`g/<gid>/state`); l'app è in modo ospite. */
  guest?: Guest | null
  /** Contratto 1.64: le cartelle madri per un progetto nuovo. */
  project_parents?: string[] | null
  /** Contratto 1.66: quello che serve a Franz, dalla voce più vecchia; assente quando non c'è niente. */
  attention?: Attention[] | null
  /** 1.43: epoch s della pubblicazione (decimali ammessi); assente con un relay precedente. */
  published_at?: number | null
  sessions: Session[]; quota: Record<string, QuotaAccount>
  projects: Project[]; night: Night; recap: Recap
  /** Contratto 1.188: cambia quando cambia la risposta di `works_all`; assente se il PC non l'ha letta. */
  works_all_rev?: string | null
  ops?: string[] | null; slash?: string[] | null
  /** Contratto 1.175 (app-link-pc-09-12): gli uid dei dispositivi che sono finestre dell'app su questo PC; assente senza. */
  pc_devices?: string[] | null
  devices?: Device[] | null; recurring?: Recurring[] | null
  choices?: { models: Model[]; efforts: string[] } | null
  /** Contratto 1.48: `parts` = il relay accetta il file a pezzi fino a `max_parts_bytes`. */
  /** Contratto 1.50: `multi` = quanti allegati in un `report` solo, id separati da virgola. */
  share?: { max_bytes: number; any?: boolean; parts?: boolean; max_parts_bytes?: number; multi?: number } | null
  /** Fase 4 del piano web: la chiave pubblica VAPID del relay (base64url); assente = il relay non manda web push. */
  push?: { vapid: string } | null
  approvals?: Approval[]
  /** Contratto 1.83: le domande aperte dei server MCP, dalla più vecchia; assente = nessuna. */
  elicitations?: Elicitation[]
  /** Contratto 1.84: i token di oggi per sessione, dal più grande; `share` = la parte sul totale dell'account (0..1). */
  usage_today?: UsageToday[]
  /** Contratto 1.84: i suggerimenti della master, dal più recente, al massimo 6; assente con un relay precedente. */
  suggestions?: Suggestion[]
  /** Contratto 1.97: l'ordine delle sezioni della home; assente = predefinito (homeOrder.ts). */
  home_order?: string[]
  prove?: ProveSummary | null; decisions?: DecisionsSummary | null
  /** Contratto 1.113: il conto unico di Tocca a te e le chiusure di oggi; assente con un relay precedente. */
  tocca?: ToccaState | null
  /** Contratto 1.151: la firma della lista unica; assente con un relay precedente, che si legge come prima. */
  attese?: AtteseState | null
  /** Contratto 1.173: le schede «Comando di root», in attesa, in esecuzione e chiuse da meno di un'ora; assente con un relay precedente. */
  root?: RootRequest[] | null
  /** Contratto 1.189: il dispositivo che può approvare i comandi di root (`id` = l'uid di `devices`); null = nessuno, assente con un supervisor di prima. */
  root_device?: RootDevice | null
  prima_raccolta?: PrimaRaccoltaSummary | null
  /** Contratto 1.102: la voce «Da seguire» nella home. */
  seguiti?: SeguitiSummary | null
  /** Contratto 1.106: «Da guardare». */
  results?: ResultsSummary | null
  /** Contratto 1.132: quanti Monitoraggi, quanti da guardare, l'ora dell'ultimo valore; assente senza monitoraggi. */
  monitors?: MonitorsSummary | null
  /** Contratto 1.76: null o assente con un relay precedente, [] senza impegni. */
  commitments?: Commitment[] | null
  /** Contratto 1.75: gli host remoti e le pubblicazioni di oggi; [] con un relay precedente. Firebase ne porta al massimo 5. */
  hosts_status: HostStatus[]; published_today: Published[]
  /** Contratto 1.185: le uscite in corso, dall'ok più recente, al massimo 6; assente quando non esce niente. */
  exits?: Exit[] | null
  /** Contratto 1.90: quanto è pesante la macchina e cosa farci; assente con un relay precedente o se la lettura fallisce. */
  system?: SystemStatus | null
  /** Contratto 1.95: plugin con un aggiornamento, per account; assente con un relay precedente. */
  plugins?: { checked_at: number | null; accounts: { account: string; updates: string[] }[] } | null
  /** Contratto 1.164: gli stessi numeri di `kpi_suggestions_7d` in ogni push, così «% accettati» cambia subito dopo un Accetta;
   *  assente con un relay precedente o se lo storico non si legge, e allora vale l'op `kpi`. */
  suggestions_7d?: KpiSuggestions | null
}

/** Contratto 1.95: l'elenco intero dell'op `plugins`. `latest` null se il marketplace non lo dice; `update` null se non si sa. */
export type Plugin = { id: string; name: string; marketplace?: string | null; scope?: string | null; installed?: string | null; latest?: string | null; update?: boolean | null }
export type Skill = { name: string; version?: string | null; source?: string | null }
export type PluginsPage = { checked_at: number | null; accounts: { account: string; plugins: Plugin[]; skills: Skill[] }[] }

/** Contratto 1.96: il risultato dell'op `kpi`, le cifre delle proposte 8, 9, 10, 12, 13 e 17 del 25/10; un blocco illeggibile è null. */
export type KpiTask = { task: string; short: string | null; state: string; age_s: number; attempts: number; attempts_max: number; stalled: boolean; who: string | null }
export type KpiTasks = { open: number; waiting_you: number; stalled: number; closed_today: number; tasks: KpiTask[] }
export type KpiChecksDay = { date: string; green: number; red: number }
/** app-scheda-sessione-semplice-19-11: `text` la prima riga dell'esito del turno, chiesto al relay; assente con un relay precedente. */
/** Contratto 1.156: `text` l'esito del turno (una riga, fino a 120 caratteri, mai «…»), `entry` la sua voce nella chat (`<uuid>.<block>`). */
export type KpiTurn = { start: number; end: number; outcome: 'ok' | 'fail' | 'question' | 'running' | string; tokens: number; cache_read: number; text?: string | null; entry?: string | null }
/** Contratto 1.156: un risultato di oggi della sessione — un file mandato (`image`, `file`: `path`) o un link nel messaggio finale (`link`, `release`: `url`). */
export type KpiResult = { kind: 'image' | 'file' | 'link' | 'release' | string; label: string; path?: string | null; url?: string | null; at: number; entry?: string | null }
/** `working` (1.110): assente con un relay precedente; `working_why` fra job, session, cpu. */
export type KpiHost = { name: string; up: boolean; cpu: number | null; ram_pct: number | null; disk_pct: number | null; working?: boolean | null; working_why?: string[] }
export type KpiCommands = { p50_s: number | null; p95_s: number | null; n: number }
/** `local_disk` (1.110): il disco di questo computer, in byte. */
export type KpiHealth = { local_disk?: { free: number; total: number } | null; commands?: KpiCommands | null; latency: { p50_s: number | null; p95_s?: number | null; max_s: number | null; n: number } | null; sessions_here: number | null; sessions_max: number | null; hosts: KpiHost[] }
export type KpiSuggestions = { accepted: number; discussed: number; later: number; never: number; expired: number }
export type KpiWaits = { now: { session: string; kind: string; since: number }[]; week: { date: string; median_min: number | null; n: number }[] }
export type KpiData = {
  at: number
  kpi_tasks: KpiTasks | null
  kpi_checks_week: KpiChecksDay[] | null
  kpi_turns_today: { session: string; turns: KpiTurn[]; results?: KpiResult[] | null }[] | null
  kpi_health: KpiHealth | null
  kpi_suggestions_7d: KpiSuggestions | null
  kpi_waits: KpiWaits | null
}

/** Contratto 1.90: `green`, `yellow` o `red`; `level` è il peggiore fra carico e memoria. */
export type SystemLevel = 'green' | 'yellow' | 'red'
/** Contratto 1.90: `cpu` in percento di un core, sommato sui processi del gruppo. */
export type SystemConsumer = { group: string; count: number; cpu: number; rss_mb: number }
/** Contratto 1.90: `action` null = il consiglio è solo parole (spostalo su win). */
export type SystemAdvice = { id: string; kind: string; level: SystemLevel; text: string; action: { op: string; arg: string; label: string } | null }
export type SystemStatus = {
  at: number; cores: number; load1: number; load_per_core: number; mem_total_mb: number; mem_available_mb: number
  level: SystemLevel; load_level: SystemLevel; mem_level: SystemLevel
  /** Lo stato tagliato a 8 KB arriva spesso senza consumatori: il livello e i consigli valgono lo stesso. */
  consumers: SystemConsumer[]; advice: SystemAdvice[]
  /** Contratto 1.91: i processi bloccati sul ponte grafico, fuori da `load_per_core` (`load1` resta grezzo); null se non ce ne sono. */
  stuck?: { count: number; since: number; rss_mb: number; units: string[] } | null
}

export type CmdOp = 'answer' | 'prompt' | 'launch' | 'follow' | 'unfollow' | 'resume' | 'screen' | 'allow_all' | 'last' | 'reopen' | 'done'
  | 'model' | 'effort' | 'night_add' | 'night_remove' | 'report' | 'interrupt' | 'transcript' | 'file' | 'slash' | 'projects'
  | 'search' | 'timeline' | 'pair_add' | 'approve' | 'approval_close' | 'attese' | 'attesa' | 'monitors' | 'monitor_refresh' | 'thumb' | 'favicon' | 'subagents' | 'silence' | 'decision' | 'unpair' | 'night' | 'agenda' | 'agenda_set' | 'quota_route' | 'project_new'
  | 'attention_done'
  /** Contratto 1.145: arg = il massimo di sessioni, intero in testo da 1 a 20; risposta `{"max_sessions": N}`. */
  | 'max_sessions_set'
  /** Contratto 1.176: `fav_add` (arg = percorso assoluto, `group`) e `fav_remove` (arg = percorso). */
  | 'fav_add' | 'fav_remove'
  /** Contratto 1.177: solo dai dispositivi di Franz (`share_create` arg = cartella, text = nome, settings; `shares`; `share_set` e
   *  `share_revoke` text = nome); `conversations` solo nel canale dell'ospite. */
  | 'share_create' | 'shares' | 'share_set' | 'share_revoke' | 'conversations'
  /** Contratto 1.97: arg = array JSON delle chiavi, vuoto = predefinito. */
  /** Contratto 1.194: arg = l'id di un filmato già in /share; le sue parole, prima di mandarlo. */
  | 'film_words'
  | 'works_all' | 'home_order' | 'prove' | 'prova' | 'decisioni' | 'decisione' | 'prima_raccolta' | 'prima_raccolta_azione' | 'seguiti' | 'seguiti_azione' | 'conti' | 'conti_azione' | 'feedback_consent' | 'feedback_send' | 'feedback_text' | 'feedback_app' | 'results' | 'result_seen' | 'result_note' | 'works'
  /** Contratto 1.83: la risposta a una domanda di un server MCP; arg = id, `action` e `content`. */
  | 'elicit'
  /** Contratto 1.84: la risposta a un suggerimento della master; arg = id, `action` = accept | later | never. */
  | 'suggestion'
  /** Contratto 1.163 (app-standby-per-te-26-11): arg = il compito; `on` true lo mette in stand by (fuori da «Per te»), false lo riprende. */
  | 'standby'
  /** Contratto 1.173 (app-root-approva-07-12): i comandi di root dello Yoga firmati dal telefono; arg = l'id della richiesta o il reg_id.
   *  Solo dove il PC ha il servizio approva-root (in coda a `state.ops`). */
  | 'root_approva' | 'root_rifiuta' | 'root_reg_info' | 'root_registra' | 'root_reg_stato'
  /** Contratto 1.174 (app-doppioni-08-12): chiude subito il doppione `arg`; fuori dalla lista, in coda a ops solo mentre c'è un doppione. */
  | 'close_duplicate'
  /** Contratto 1.175 (app-link-pc-09-12): il PC apre `arg` (http o https) nel suo browser; solo da un uid di `pc_devices`, fuori dalla lista. */
  | 'open_url'
  /** Contratto 1.197 (app-percorsi-in-dolphin-31-12): il PC mostra `arg` (percorso assoluto o con ~/) nel gestore dei file, senza aprirlo; solo da questo PC. */
  | 'show_path'
  /** Contratto 1.84: cosa si salva chiudendo queste sessioni (arg = nomi separati da virgola), e la chiusura stessa. */
  | 'close_preview' | 'close'
  /** Contratto 1.90: chiude un processo consigliato; arg = «pid:procStart», rifiutato se il consiglio non c'è più. */
  | 'sys_kill'
  /** Contratto 1.91: ferma le unità di systemd in ciclo; arg = unità separate da virgola. */
  | 'sys_unit_stop'
  /** Contratto 1.95: l'elenco (passivo), il controllo, l'aggiornamento (arg «account:id») e tutti (arg account), mai -y. */
  | 'plugins' | 'plugin_check' | 'plugin_update' | 'plugin_update_all'
  /** Contratto 1.96: le cifre delle viste KPI, lettura passiva. */
  | 'kpi'
  // Contratto 1.178 (app-home-affectui-15-12): gli ultimi run di fable-director, lettura passiva.
  | 'fd_runs'
  /** Contratto 1.69: arg = default | acceptEdits | plan | auto | bypassPermissions. */
  | 'permission_mode'
  /** Contratto 1.72: la vista «Modifiche» (arg null o file=<percorso>) e il passaggio intero (arg = id della voce). */
  | 'changes' | 'diff'
  /** Contratto 1.137: «Nessuna, rifare»; arg = il compito, `text` = il motivo, obbligatorio, fino a 300 caratteri. */
  | 'approval_redo'
/** Contratto 1.121: la bozza del primo passo di `feedback_app` e l'esito del secondo. */
/** Contratto 1.123: `screenshot_notice` con la schermata (null senza); `github_ok` true solo se il gh del PC legge il repo privato dei feedback (assente = no). */
export type FeedbackDraft = { hash: string; kind: string; label: string; title: string; body: string; screenshot: boolean; screenshot_notice?: string | null; github_ok?: boolean; options: { id: string; label: string; description: string }[] }
/** Contratto 1.123: `screenshot_url`, il link dell'immagine per github, null altrimenti. */
export type FeedbackChoice = { choice: 'github' | 'anonymous' | 'later'; url: string | null; text: string; screenshot_url: string | null }
/** Contratto 1.194: una frase del filmato, coi secondi. */
export type FilmWord = { from: number; to: number; text: string }
export type Cmd = {
  id: string; op: CmdOp; session?: string | null; arg?: string | null; issued: number; by: string; text?: string; device?: string; parts?: boolean
  /** Contratto 1.195: la risposta compressa (lo mette RemoteTransport); `webp`: una PNG in WebP senza perdita. */
  z?: 1; webp?: boolean
  /** Contratto 1.194, `report` con un solo filmato: le parole rilette, al posto di quelle automatiche. */
  words?: FilmWord[]
  /** Contratto 1.171: `file` con la riduzione scelta dall'utente, dopo un rifiuto che porta `fit`. */
  fit?: boolean
  /** Contratto 1.135: l'etag dell'ultima risposta a questa stessa lettura (LightTransport). */
  etag?: string
  /** Contratto 1.99: `prova`, `decisione`, gli id mostrati su un ok. */
  result?: 'ok' | 'ko'; hours?: number; reason?: string; also?: string[]
  /** Contratto 1.163, `standby`: true mette il compito in stand by, false lo riprende. */
  on?: boolean
  /** Contratto 1.173, root_approva e root_registra: la firma come la vuole approva-root, passata intatta dal relay. */
  firma?: Record<string, unknown>
  /** Contratto 1.173, root_registra: `keystore` o `webauthn`, la chiave pubblica (SPKI DER base64url), la credenziale, l'attestazione. */
  tipo?: 'keystore' | 'webauthn'; spki?: string; credential_id?: string | null; attestazione?: string[] | null
  /** Contratto 1.100: `prima_raccolta_azione` con `action` consent, si o no. */
  value?: string
  /** Contratto 1.102: `seguiti_azione`, il prodotto e la voce o l'id del promemoria. */
  product?: string; key?: string
  /** Contratto 1.103: `conti` e `conti_azione`. */
  project?: string
  /** Contratto 1.106, `result_note`: il secondo del video. */
  pos_s?: number
  /** Contratto 1.52: `answer` e `allow_all`, l'id della domanda a cui si risponde. */
  question?: string
  /** Contratto 1.121, `feedback_app`: primo passo kind, text, tech e la schermata (share, solo con screenshot_ok); secondo hash e choice. */
  tech?: Record<string, string>; share?: string; screenshot_ok?: boolean; hash?: string
  /** Contratto 1.120, `close`: now (o assente), after = quando finisce, force = comunque. */
  when?: 'now' | 'after' | 'force' | 'immediate'
  /** Contratto 1.155, `close`: true = «Salva e chiudi», prima il passaggio di consegne se serve. */
  save?: boolean
  /** Contratto 1.63: `prompt` da consegnare a quest'ora (epoch s). Contratto 1.64: `project_new`, conferma e primo messaggio. */
  at?: number; confirm?: boolean; prompt?: string
  /** Contratto 1.65: a una sessione chiusa, che il relay riapre e poi le consegna. */
  reopen?: boolean
  /** Contratto 1.176, `fav_add`: true = la cartella è un gruppo, che si apre col foglio delle sue sottocartelle. */
  group?: boolean
  /** Contratto 1.177, `share_create` e `share_set`: le impostazioni dell'accesso (vedi `ShareSettings` in shares.ts). */
  settings?: Record<string, unknown>
  /** Contratto 1.47, `agenda_set`: done | snooze | remove | pass, il giorno di uno snooze, a chi passa. */
  action?: string; until?: string; blocks?: string
  /** Contratto 1.80, `attention_done`: il kind della voce da chiudere e, per un turn_blocking, il suo since. */
  kind?: string; since?: number
  /** Contratto 1.82: `transcript` di una conversazione chiusa (session null). */
  sid?: string
  /** Contratto 1.81: `approve`, l'opzione scelta fra `options` dell'ok. */
  choice?: string
  /** Contratto 1.83, `elicit`: le risposte del modulo, {key: valore}. */
  content?: Record<string, string | number | boolean>
  /** Contratto 1.89: l'uid Firebase dell'abbinamento; lo mette il trasporto remoto. */
  uid?: string
  /** Contratto 1.137, `attesa`: la scheda di qualsiasi giro, anche dopo la risposta. */
  archive?: boolean
}
/**
 * Contratto 1.83: una domanda di un server MCP a metà di uno strumento (elicitation). `mode` form = un modulo di `fields`;
 * url = un link da aprire, a cui la web app non risponde. Dopo `expires_at` resta nel terminale: contratto 1.200, `where` «terminal»
 * ed `expires_at` a 24 ore, che non è un conto alla rovescia.
 */
export type Elicitation = {
  id: string; session: string; server: string; message: string; mode: 'form' | 'url' | string
  asked_at: number; expires_at: number; where?: 'terminal' | string; url?: string; fields?: ElicitField[]
}
export type ElicitField = {
  key: string; title: string; required: boolean; kind: 'choice' | 'boolean' | 'text' | 'number' | 'integer' | string
  description?: string; default?: string | number | boolean; options?: { value: string; label: string }[]
  min_length?: number; max_length?: number; format?: string; min?: number; max?: number
}
/** `superseded` (1.112): lettura rimpiazzata da una più recente della stessa sessione, si chiude senza avviso. */
export type CmdResult = { id: string; ok: boolean; text: string; at: number; session?: string | null; job?: string | null; superseded?: boolean
  /** Contratto 1.171: il rifiuto «too large» di un'immagine che il relay sa ridurre; solo con questo la web offre la versione ridotta. */
  fit?: boolean
  /** Contratto 1.135: l'impronta di una lettura riuscita; `unchanged` = uguale all'etag mandato, `text` vuoto (app-letture-leggere-11-11). */
  etag?: string; unchanged?: boolean
  /** Contratto 1.159, op `silence`: la scadenza messa (null con `off`) e dove (`ok` la carta, `prova` le prove). */
  silence_until?: number | null; on?: string | null
  /** Contratto 1.173: la risposta di approva-root alle op della registrazione, e il codice di un rifiuto delle op root_*. */
  risposta?: Record<string, unknown> | null; codice?: string | null
  /** Op `show_path`: cosa si vede. «parent» = il file non c'è più e si è aperta la sua cartella; «none» = non c'è più niente; assente = rifiutata. */
  shown?: 'file' | 'folder' | 'parent' | 'none' }

/**
 * Contratto 1.173 (app-root-approva-07-12): una richiesta di comando di root, coi campi del servizio approva-root intatti. `comando` è
 * l'argv risolto che il servizio eseguirà: la scheda lo mostra e il valore da firmare si ricalcola da lì (rootFirma.valoreD).
 */
export type RootStato = 'in_attesa' | 'in_esecuzione' | 'finita' | 'scaduta' | 'annullata' | 'rifiutata' | 'firma_non_valida' | 'sconosciuta'
export type RootDevice = { id: string; name?: string | null; kind?: string | null; since?: number | null }
export type RootRequest = {
  id: string; sessione: string; motivo: string; comando: string[]; comando_testo: string; sfida: string; creata: number; scade: number
  consueto: boolean; fuori_elenco: string | null; avviso: string | null; stato: RootStato | string
  firmata?: number | null; iniziata?: number | null
  exit?: number | null; durata_s?: number | null; coda?: string | null; troncato?: boolean
}

/** Lo stato come arriva: i campi che mancano prendono i valori di default del contratto. */
export function decodeState(raw: string): State {
  const s = JSON.parse(raw)
  if (typeof s?.v !== 'number' || typeof s?.ts !== 'number' || typeof s?.host !== 'string') throw new Error('not a state')
  const sessions = (s.sessions ?? []).map((x: Session) => ({ ...x, advice: x.advice ?? null, finished: x.finished ?? false, duplicate_of: x.duplicate_of ?? null }))
  return { ...s, sessions, approvals: s.approvals ?? [], quota: s.quota ?? {}, projects: s.projects ?? [], hosts_status: s.hosts_status ?? [], published_today: s.published_today ?? [], night: { queued: 0, ...s.night }, recap: { date: '', items: [], ...s.recap } }
}

/** Lo stato prima del primo /state del relay: vuoto, così i dati di prova non si mescolano mai a quelli veri. */
export const blankState = (ts: number): State => decodeState(JSON.stringify({ v: 1, ts, host: '' }))

/**
 * Contratto 1.130 (app-scheda-ti-aspetta-07-11): una domanda che aspetta la persona, con un id stabile. `type` carta o chat; `kind`
 * ok, choice, pausa, prova, login, prossimi, needs_you, question; `answer` l'op che risponde, la stessa dei tasti della carta;
 * `msg` solo da `attesa`, dove la domanda è stata spiegata.
 */
/**
 * Contratto 1.137 (app-scheda-scelta-12-11): un file di una richiesta. `kind` image, document (pdf, testo, markdown, html, office,
 * svg) o other; `session` null = dichiarato nella richiesta, servito dall'op `file` solo finché la richiesta è aperta; con la
 * sessione è un file di quella trascrizione. Si chiede con `file`, `arg` = `path` esatto e `session` = `session`.
 */
export type WaitFile = { path: string; name: string; mime?: string | null; size?: number | null; kind: 'image' | 'document' | 'other' | string; session?: string | null }
/** Contratto 1.137: `description` è la riga di pro e contro, `files` i file dell'opzione. */
export type WaitOption = { n: number; label: string; value: string; recommended?: boolean; description?: string | null; files?: WaitFile[] | null }
export type WaitAnswer = { op: string; arg?: string | null; session?: string | null; kind?: string | null; done?: WaitAnswer | null }
export type WaitMsg = { session?: string | null; session_id?: string | null; id?: string | null; uuid?: string | null; text: string; key?: string | null; at?: number | null }
/** Contratto 1.137: com'è finita una scheda (`attesa` con `archive`): chi, quando, l'opzione scelta (il suo `value`) o il motivo. */
export type WaitAnswered = { by?: string | null; at?: number | null; choice?: string | null; reason?: string | null }
/** Contratto 1.137: un giro precedente della stessa scheda. `state` redo (col motivo), closed o replaced (richiesto di nuovo senza risposta). */
/**
 * Contratto 1.149 (app-consiglio-carte-16-11): il consiglio di chi chiede. `text` la motivazione, una riga; `option` in una scelta il
 * `value` dell'opzione consigliata (in `/state.approvals` la sua etichetta); `approve` su una carta di ok vero = approvare, falso = non
 * approvare. I segni «consigliata» li porta già `recommended` su opzioni e tasti.
 */
export type WaitAdvice = { text: string; option?: string | null; approve?: boolean | null }
export type WaitRound = {
  id: string; at: number; text: string; description?: string | null; options?: WaitOption[] | null; files?: WaitFile[] | null
  state: 'redo' | 'closed' | 'replaced' | string; reason?: string | null; by?: string | null; answered_at?: number | null; choice?: string | null
  advice?: WaitAdvice | null
}
export type WaitItem = {
  id: string; type: string; kind: string; label: string; label_text: string; session?: string | null; task?: string | null; text: string
  options?: WaitOption[] | null; at: number; card?: { what?: string; where?: string; untested?: string; undo?: string; undo_how?: string; deploy?: boolean } | null
  link?: string | null; answer?: WaitAnswer | null; msg?: WaitMsg | null
  /** Contratto 1.131: una riga per gli elenchi e i tasti della carta, ognuno col comando del relay già pronto. */
  title?: string | null; actions?: WaitAction[] | null
  /**
   * Contratto 1.137: la descrizione vera, i file (di una scelta: quelli delle opzioni più `--files`; di una verifica: quelli delle
   * sue prove), l'id stabile della scheda (quello del primo giro), lo stato (`open`; dall'archivio anche chosen, approved, redo,
   * closed) con `answered`, e da `attesa` i giri precedenti dal più vecchio.
   */
  description?: string | null; files?: WaitFile[] | null; card_id?: string | null
  state?: 'open' | 'chosen' | 'approved' | 'redo' | 'closed' | string | null; answered?: WaitAnswered | null; rounds?: WaitRound[] | null
  /** Contratto 1.151: il gruppo in Decidi, le prove di una verifica con la loro versione (la più nuova in `build`), il controllo rosso. */
  decision?: { key: string; title?: string | null; cause?: string | null; where?: string | null; weight?: number | null; unblocks?: string[] | null; note?: string | null; since?: number | null } | null
  tests?: { id: number; build: string; dove?: string | null; fai: string; atteso: string; state: 'todo' | 'ko' | string; text?: string | null; at?: number | null }[] | null
  build?: string | null; red?: { reason?: string | null; running?: boolean } | null; asks?: string | null; where?: string | null
  /** Contratto 1.159 (app-silenzio-assenso-23-11): la scadenza del silenzio assenso (epoch), su ok e prova; assente = nessuna. */
  silence_until?: number | null
  /** Contratto 1.160: si può dare il silenzio assenso (la regola del registro); il tasto c'è solo con true. */
  silence_ok?: boolean | null
  /** Contratto 1.160 (app-per-te-ordine-23-11): la carta blocca un compito in corso; assente sulle altre voci. */
  blocking?: boolean | null
  /** Contratto 1.182: gli altri compiti compresi nell'ok della carta; prima della 1.182 i soli id. */
  also?: (string | { task: string; short?: string | null; title?: string | null })[] | null
  /** Contratto 1.149: il consiglio di chi chiede, su una carta ok o choice; null sulle carte nate prima e sulle altre voci. */
  advice?: WaitAdvice | null
  /** Contratto 1.193: la scheda è urgente, solo su ok e scelte; assente = no. */
  urgency?: Urgency | null
}
/** Contratto 1.193: `reason` falla, fermo o scadenza; `meanwhile` cosa succede intanto, in parole semplici (al più 90 caratteri); `at` quando è stata segnata. */
export type Urgency = { reason: string; meanwhile: string; at: number }
export type WaitAction = { label: string; style: 'primary' | 'option' | 'secondary'; cmd: Record<string, unknown> & { op: string; session?: string | null; arg?: string | null }; text_field?: string | null; recommended?: boolean }
export type WaitsPage = { at: number; items: WaitItem[]; rev?: string | null }

/** Contratto 1.132: `/state.monitors`. */
export type MonitorsSummary = { n: number; watch: number; at: number | null }
/** Contratto 1.132: una soglia (`below`, `above`, `new_min`, `new_max`) e quelle scattate adesso (`hits`). */
/** Contratto 1.138: `url` la pagina del punto che ha fatto scattare la soglia (solo negli `hits`), o null. */
export type MonitorAlert = { kind: string; value: number | null; series: string | null; text: string; url?: string | null }
/** `points` al massimo 60, `[ts, valore]`; `n`, `min` e `max` contano tutta la storia. */
/** Contratto 1.138: `url` la pagina dell'ultimo punto che ne ha una, se no il link fisso della serie, se no null. */
export type MonitorSeries = { name: string | null; points: [number, number][]; n: number; last: number | null; last_text: string | null; min: number | null; max: number | null; url?: string | null }
/**
 * Contratto 1.132: la scheda di un monitoraggio, dall'op `monitors`. `status` `ok | watch`; `example` = dati non veri; meter con
 * `max`, `limit`, `pct`; table con `rows`.
 */
export type MonitorCard = {
  id: string; title: string; form: string; unit: string | null; status: string; verdict: string | null; verdict_at: number | null
  value: string | null; delta: string | null; delta_pct: number | null; delta_since: number | null; at: number | null; source: string | null; every: string | null
  example: boolean; alerts: MonitorAlert[]; hits: MonitorAlert[]; series: MonitorSeries[]; link: string | null
  max?: number | null; limit?: string | null; pct?: number | null; rows?: { name: string; value: string; text: string | null; url?: string | null }[]
  /** Contratto 1.138: la pagina della cosa guardata, quella del primo avviso scattato, se no della serie principale; null senza link. */
  url?: string | null
  /** Contratto 1.147: il nome della serie di `value` e `delta` quando le serie con valori sono più d'una, null altrimenti: va accanto al valore. */
  value_series?: string | null
  /** Contratto 1.133: si può aggiornare subito con `monitor_refresh`; solo allora c'è il tasto. */
  refreshable?: boolean; refresh?: MonitorRefresh | null
}
/**
 * Contratto 1.133: lo stato dell'aggiornamento immediato. `state` idle | running | ok | error; epoche in secondi; `rc` 124 = tempo
 * scaduto; `message` l'ultima riga utile; prima di `retry_at` il tasto è spento.
 */
export type MonitorRefresh = { state: 'idle' | 'running' | 'ok' | 'error'; started: number | null; ended: number | null; rc: number | null; message: string | null; retry_at: number | null; timeout_s: number | null
  /** Contratto 1.147: i punti li ha scritti un cron dopo l'ultimo giro chiesto: `state` ok, `ended` l'ora di quella scrittura, `started` e `rc` null. */
  external?: boolean }
export type MonitorsPage = { at: number; items: MonitorCard[] }
