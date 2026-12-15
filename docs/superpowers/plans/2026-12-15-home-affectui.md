# Home del web affectUI — piano

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** la home del web con Agent Fleet nelle Sessioni, la striscia «Budget» (Time Split, Token Budget) nel tabellone, Blocked on You in cima e il bordo vivo della master.

**Architecture:** regole pure nuove in `web/src/lib/*.ts` con vitest (budget, flotta, urgenza); componenti Svelte nuovi montati da `Home.svelte` e `Kpi7.svelte` al posto dei pezzi che sostituiscono; il bordo resta in `MasterSheet.svelte`. Dati dal contratto 1.178 (`w7_share`, op `fd_runs`) e da quello che c'è già.

**Tech Stack:** Svelte 5, TypeScript, vitest, vite; prova visiva con Chrome headless sulla demo (`?demo`).

**Spec:** `docs/superpowers/specs/2026-12-15-home-affectui-design.md` (approvato da Franz il 15/12 alle 18:23).

## Global Constraints

- Solo web. Il telefono non si tocca; `rules/BordoMaster.kt` resta com'è (il bordo del telefono non cambia).
- Valori in punti/% di quota, mai denaro.
- Colori: «serve te» e «Needs you» ambra `var(--wait)`; Opus `var(--opus)` (#D97757); Sonnet `#60a5fa`, Fable `#2dd4bf`, Haiku `#4ade80`, altri `var(--text2)`; oltre il gate rosa `#fb7185`; Time Split: Richieste `#60a5fa`, Automazioni `var(--wait)`, Sessioni `#2dd4bf`. Temi giorno e notte.
- Il tabellone del 13/12 resta: blocchi «ferme» e «al lavoro» coi filtri, aggancio di fascia e riga Sessioni.
- Animazioni vive (pulse, brillio, raggio) solo su «adesso» e «serve te»; il resto entra una volta; riduci movimento = solo dissolvenze.
- Testi in `t.ts` (italiano, con l'inglese dove `t.ts` lo ha); commit in inglese con l'id `app-home-affectui-15-12`; righe `Novita:` sui commit visibili; file per nome, mai `-A`.
- Carichi pesanti (`vite build`, vitest completo, Chrome headless) con `nice -n 19` e all'alimentatore.

## Review Focus

1. Sessione su win (`w7_share` assente): la card non mostra «0% sett» né una barra vuota → test in Task 4.
2. `fd_runs` con `available:false`, op assente o tutti i run senza misura: la tile non c'è o dice «senza misura», mai barre a zero → test in Task 2.
3. `w7_origins` assente o somma 0: il terzo blocco resta «% settimana» com'era → test in Task 2 e controllo in Task 3.
4. Una sessione che aspetta con il filtro «ferme» acceso: la pila resta in cima e la flotta mostra la riga col badge → controllo in Task 5.
5. Due attese con la stessa scadenza o senza scadenza: ordine stabile (attesa più vecchia prima, poi nome) → test in Task 5.

---

### Task 1: dati — tipi, lettura di `fd_runs`, demo

**Files:** Modify `web/src/lib/contract.ts`, `web/src/App.svelte` (accanto alla lettura di `kpi`, riga ~2009), `web/src/lib/demo.ts`, `web/src/lib/demoTransport.ts`. Test: `web/src/lib/fdRuns.test.ts` (nuovo), `web/src/lib/demo.test.ts`.

**Interfaces — Produces:**
- `Session.w7_share?: number | null`
- `type FdRun = { id: number; at: number; session: string | null; task: string | null; type: string | null; outcome: 'ok' | 'flagged' | 'abandoned' | string; budget_out: number | null; used_out: number | null; budget_in: number | null; used_in: number | null; ratio: number | null; tokens_eq: number | null; models: string[] }`
- `type FdRuns = { at: number; available: boolean; gate: { warn: number; block: number }; runs: FdRun[] }`
- `parseFdRuns(text: string): FdRuns | null` in `web/src/lib/fdRuns.ts`
- `fdRunsDemo(now: number): FdRuns` in `demo.ts` (30 run, 2 oltre 2×, 1 oltre 3×, 8 senza misura, modelli misti)

- [ ] Test rosso: `parseFdRuns` della fixture `contract/fd-runs-sample.json` dà 2 run, `runs[1].ratio === null`, `gate.warn === 2`; testo rotto → null; `available:false` → `runs` vuoto. `w7-share-sample.json`: `sessions[2].w7_share` undefined.
- [ ] Test rosso in `demo.test.ts`: lo stato della demo ha `w7_share` su almeno 3 sessioni locali, nessuna su `win:`; `quota.personal.w7_origins` presente con somma ≈ w7 (±0.3); `ops` contiene `fd_runs`; la demo risponde all'op `fd_runs` con `fdRunsDemo`.
- [ ] Implementa; in `App.svelte` `fdRuns = $state<FdRuns | null>(null)`, letta come `kpi` (al più ogni 300 s, solo se `st.ops?.includes('fd_runs')`), passata a `Home` come prop `fdRuns`.
- [ ] Verde: `nice -n 19 npx vitest run src/lib/fdRuns.test.ts src/lib/demo.test.ts`.
- [ ] Commit (dati e demo: nessuna `Novita:`).

### Task 2: regole della striscia Budget

**Files:** Create `web/src/lib/budget.ts`, `web/src/lib/budget.test.ts`.

**Interfaces — Produces:**
- `modelColor(id: string | null | undefined): string` — opus→`var(--opus)`, sonnet→`#60a5fa`, fable→`#2dd4bf`, haiku→`#4ade80`, altro→`var(--text2)` (match su sottostringa, minuscolo).
- `type Origin = 'requests' | 'automations' | 'sessions'`; `ORIGIN_COLOR: Record<Origin, string>`.
- `timeSplit(o: WeekOrigins | null | undefined, ticks = 40): { ticks: Origin[]; legend: { key: Origin; pts: number; share: number }[] } | null` — null se `o` manca o la somma ≤ 0; tick assegnati coi resti maggiori, ordine requests, automations, sessions; `share` in 0..1.
- `tokenBars(fd: FdRuns | null | undefined, cap = 4): { bars: { id: number; h: number; over: number; unmeasured: boolean; color: string }[]; warn: number; block: number; median: number | null; overN: number; unmeasuredN: number } | null` — null se `fd` manca, `!available` o `runs` vuoto; `h` = min(ratio, cap)/cap; `over` = quota della barra oltre `warn` (0 se sotto); senza misura `h = 0`, `unmeasured = true`; `median` di `used_out` dei misurati (null se nessuno).

- [ ] Test rossi: `timeSplit({requests:7, automations:15.7, sessions:7.3})` → 40 tick, conteggi 9/21/10 (resti maggiori), `legend[1].share ≈ 0.523`; somma 0 → null; null → null. `tokenBars` della fixture: 2 barre, la prima `h = 2.53/4`, `over > 0`, colore `var(--opus)`; la seconda `unmeasured`; `overN 1`, `unmeasuredN 1`, `median 2530`; `available:false` → null. `modelColor('claude-sonnet-5-5') === '#60a5fa'`, `modelColor(null) === 'var(--text2)'`.
- [ ] Implementa; verde con `npx vitest run src/lib/budget.test.ts`.
- [ ] Commit (regole: nessuna `Novita:`).

### Task 3: striscia «Budget» nel tabellone

**Files:** Create `web/src/lib/TimeSplit.svelte`, `web/src/lib/TokenBudget.svelte`, `web/src/lib/BudgetStrip.svelte`. Modify `web/src/lib/Kpi7.svelte` (terzo blocco), `web/src/lib/Home.svelte` (`slotBox`, prima della riga Sessioni), `web/src/lib/t.ts`.

**Interfaces — Consumes:** `timeSplit`, `tokenBars`, `ORIGIN_COLOR`, `modelColor` (Task 2); `fdRuns` (Task 1); `usageCell` e `toggleSec('usage')` di oggi.

- [ ] `Kpi7`: con la striscia accesa (`timeSplit(...)` non null) il terzo blocco non c'è e la riga dei blocchi ha due colonne; altrimenti tutto come oggi.
- [ ] `BudgetStrip` è una riga della lastra (classe `inboard`, filo da 1 px), con la testata «Budget» e due tile affiancate sopra ~560 px, una sotto l'altra sotto. TimeSplit: numero w7 grande e «si azzera …» come il blocco di oggi, tick colorati, legenda «Richieste 7,0» ecc.; il tocco fa `onUsage` (apre i dettagli dell'utilizzo come oggi). TokenBudget: mediana `used_out` («70k / run»), barre, linee tratteggiate a `warn` e `block`, oltre in rosa, «N oltre il gate» e «N senza misura»; senza `tokenBars` la tile non c'è.
- [ ] Movimento (una volta, con `entrataHome`): tick che crescono da sinistra a onda (scaleY, 20 ms di passo), barre dal basso (scaleY, 25 ms di passo); legenda in hover: gli altri tick a opacità .25 (`@media (hover: hover)`); con una sessione al lavoro l'ultimo tratto «Sessioni» ha un brillio lento (opacity .7↔1, 2,4 s); un run nuovo (id mai visto) entra da destra. Riduci movimento: niente di questo, solo dissolvenza 150 ms.
- [ ] Prova: demo a 1280×900 e 412×915, giorno e notte, foto in scratchpad; sonda: la striscia c'è, due blocchi sopra, nessuna barra fuori dalla tile; con `w7_origins` tolto nella demo il terzo blocco torna.
- [ ] Commit con `Novita: In cima alla home la striscia «Budget»: dove è andata la quota della settimana e quanto hanno speso i lavori di fable-director`.

### Task 4: Agent Fleet nelle card delle sessioni

**Files:** Create `web/src/lib/fleet.ts`, `web/src/lib/fleet.test.ts`, `web/src/lib/FleetTree.svelte`. Modify `web/src/lib/Home.svelte` (snippet `card`, ~riga 1309), `web/src/lib/t.ts`.

**Interfaces — Produces:** `shareLabel(v: number | null | undefined): string | null` («2,4% sett», null se null/undefined); `shareFill(v, w7): number` (0..1, 0 se w7 ≤ 0); `needsYou(s: Session): boolean` (needs_you o domanda aperta, come il gruppo «waiting» di oggi); `treeRows(s: Subagents, now)` = `subagents.rows` con `color: modelColor(model)`.

- [ ] Test rossi: `shareLabel(2.4) === '2,4% sett'`, `shareLabel(0) === '0% sett'`, `shareLabel(undefined) === null`; `shareFill(13.6, 38) ≈ 0.358`; `needsYou` vero con `needs_you` e con `question`, falso altrimenti.
- [ ] Nella card chiusa: a destra `shareLabel` (mono) e sotto la riga 1 una barra di 2 px riempita a `shareFill` (una volta, `riempi`); niente di questo se `shareLabel` è null. Con sottoagenti un chip «N sottoagenti · M al lavoro» (testo `t.subagentsSum`) che apre `FleetTree` sotto la card (una sola aperta per volta; si apre con `fold`); il tocco sulla card apre la sessione come oggi.
- [ ] Commit con `Novita: Ogni sessione nella home dice quanta quota della settimana ha usato e apre l'albero dei suoi sottoagenti`.

### Task 5: Blocked on You in cima

**Files:** Create `web/src/lib/blocked.ts`, `web/src/lib/blocked.test.ts`, `web/src/lib/BlockedOnYou.svelte`. Modify `web/src/lib/Home.svelte` (cima della home ~riga 972; `waitingBlock` e la lista Sessioni ~riga 980-1031; `looseOk` in Lavori ~riga 1069), `web/src/lib/t.ts`.

**Interfaces — Produces:** `type Blocked = { kind: 'elicitation' | 'session' | 'ok'; key: string; since: number; expires: number | null }`; `order(items: Blocked[]): Blocked[]` — prima chi ha `expires` (più vicina prima), poi `since` più vecchio, poi `key`.

- [ ] Test rossi: scadenza 100 prima di scadenza 200; con scadenza prima di senza; a parità `since` più vecchio prima; a parità totale ordine per `key`; lista vuota → vuota.
- [ ] `BlockedOnYou`: pila numerata in cima (dove oggi stanno le `ElicitationCard`), voci in `order`: domande al terminale (`ElicitationCard`), sessioni che aspettano (lo `card(r, 'waiting')` di oggi), ok senza sessione (lo `workCard` di oggi); a destra il tempo d'attesa; la prima col bordo `var(--wait)`. Cascata alla prima entrata, `animate:flip` e uscita che scivola come oggi.
- [ ] Via il gruppo «Ti aspettano» da Sessioni (`waitingBlock`) e gli ok senza sessione dalla cima di Lavori. Nella flotta una sessione che aspetta è una riga leggera (icona, nome, riga di stato, badge «Needs you» ambra che pulsa, 2 s) con `data-vt` diverso dalla carta; il tocco sul badge scorre alla sua voce della pila e la illumina; il tocco sulla riga apre la sessione.
- [ ] Prova: demo con un'attesa (blog) e una domanda; sonda: una sola carta d'attesa per sessione in tutta la pagina; col filtro «ferme» la pila resta e la riga col badge c'è.
- [ ] Commit con `Novita: Quello che aspetta te sta in una pila in cima alla home, il più urgente prima; nella lista delle sessioni resta il segno «Needs you»`.

### Task 6: bordo della master

**Files:** Modify `web/src/lib/MasterSheet.svelte` (`.bordo`, ~riga 448-465), `web/src/lib/bordoMaster.ts`, `web/src/lib/bordoMaster.test.ts`.

- [ ] Test rosso in `bordoMaster.test.ts`: `RAGGIO_COLORI` = `['#fb7185', '#ffffff', '#FFB23F']` e `ALONE` = colore `#FFB23F`, raggio 24 px, opacità .35.
- [ ] Il raggio `.bordo i` usa il gradiente rosa → bianco → ambra; il foglio, quando la master lavora (la classe che oggi accende il raggio), ha l'alone caldo (`box-shadow` esterno, entrata 240 ms come il raggio); a riposo anello fermo, niente alone; riduci movimento: anello al 50 %, niente raggio, niente alone che pulsa.
- [ ] Commit con `Novita: Il bordo della master, mentre lavora, ha una luce rosa e ambra che scorre e un alone caldo`.

### Task 7: verifica e uscita

- [ ] `nice -n 19 npx vitest run` (tutto verde), `npx svelte-check --tsconfig ./tsconfig.app.json` (errori ≤ 54 della base), `nice -n 19 npx vite build`.
- [ ] Foto della demo a 1280×900 e 412×915, giorno e notte, guardate; PNG a Franz con `SendUserFile`.
- [ ] `git push origin tab-emoji/22-10`; deploy web verde; `supervisor task check app-home-affectui-15-12` verde.
- [ ] Prova per Franz (`supervisor task prova … --build 0.2.N`), rapporto alla master.
