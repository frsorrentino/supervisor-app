# Preferiti nell'app — piano di dettaglio

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** una sezione «Preferiti» in coda a «Sessioni», sul telefono (Compose) e nella web (Svelte). Ci sono le cartelle preferite, aperte col pallino, e i gruppi, che si aprono in un foglio dal basso. Un preferito si aggiunge dal menu della sessione o con la stella in «Lancia» e si toglie tenendolo premuto.

**Architecture:** le regole stanno in un file gemello per lingua: `web/src/lib/favorites.ts` e `core/.../rules/Favorites.kt`. Dicono quali voci ci sono, cosa fa il tocco, i figli filtrati dalla ricerca e se offrire la cartella madre. Le schermate le usano e basta. I comandi sono `fav_add` e `fav_remove` del relay; le voci arrivano da `state.favorites`.

**Tech Stack:** Svelte 5 e vitest (web, vitest solo su win); Kotlin, kotlinx.serialization e Compose (core, mobile); test unitari JVM in `core`; Paparazzi in CI.

**Spec:**
- `/home/franz/Desktop/workspaces/.claude/proposte/2026-12-11-app-antonietta-design.md` (§1, «Ordine» passo 1);
- `/home/franz/Desktop/workspaces/.claude/proposte/2026-12-11-app-antonietta-piano.md` (compito 2);
- bozze in `docs/mockup/2026-12-11-preferiti/`: `gruppo-b-foglio.png`, `aggiungi.png`, `togli.png`.

## Global Constraints

- Sezione «Preferiti» in coda a «Sessioni» (Franz, 12/12 07:37). Testo `homeFavorites: 'Preferiti'` in `web/src/lib/t.ts`; nel telefono `home_favorites` in `strings.xml`.
- Stellina nella testata di «Sessioni» (Franz, 12/12 07:49): compare solo con almeno un preferito, e un tocco scorre fino alla sezione «Preferiti».
- Ordine stabile, quello di `state.favorites` (l'ordine d'aggiunta). Le voci aperte hanno il pallino della sessione.
- Il tocco:
  - una voce aperta entra nella sessione;
  - una chiusa la riprende (`reopen`) se c'è una sessione chiusa su quella cartella, altrimenti la lancia (`launch`);
  - un gruppo apre il foglio dal basso, con la ricerca, i figli dal più recente e «Nuova pratica» in fondo.
- Tenendo premuto si apre il menu: «Riprendi» o «Apri», «Nuova sessione», «Togli dai preferiti». «Sposta» della bozza non c'è: il relay non ha un'op d'ordine e l'ordine resta quello d'aggiunta.
- Il menu della sessione dà «Aggiungi ai preferiti» (o «Togli dai preferiti») e «Aggiungi <madre> ai preferiti» come gruppo. Dopo l'aggiunta compare un avviso con Annulla.
- In «Lancia» la stella sta sulle righe dei progetti. L'elenco dei preferiti sta solo in «Sessioni».
- Comandi concordati con supervisor il 12/12: `{op:'fav_add', arg:<percorso assoluto>, group:bool}` e `{op:'fav_remove', arg:<percorso assoluto>}`. Il cmd-result è ok o ko col testo.
- Contratto 1.176:
  - `state.favorites`: `[{path, name, group, open, session, missing, children}]`, con `children: [{path, name, open, session}]` dal più recente, al massimo 60;
  - un campo `favorites` assente con `fav_add` in `ops` vale elenco vuoto;
  - senza `fav_add` in `ops` niente sezione, niente voci di menu, niente stella.
- Testi visibili in `t.ts` (it ed en) e in `strings.xml`, mai nel codice. Commit in inglese col nome del compito, file per nome.

## Review Focus

1. **Preferito sparito (`missing: true`).** Atteso: riga attenuata con «cartella non trovata». Il tocco non lancia; si può solo togliere. Test `missingNotLaunchable` in Task 2.
2. **Sessione chiusa con lo stesso nome ma un'altra cartella.** Atteso: `reopen` solo se la cartella della sessione è proprio quella del preferito. Il confronto è `path.endsWith('/' + project)` su un confine di cartella (`/a/b-c` non combacia con `b`). Test `reopenOnlySameFolder` in Task 2.
3. **Ricerca nel gruppo con maiuscole e trattini.** Atteso: «Accordo» trova `accordo-bonario-02-07-26`, e l'ordine resta quello del relay. Test `childrenFilterKeepsOrder` in Task 2.
4. **Cartella madre già radice.** Atteso: niente «Aggiungi <madre>» se la madre è in `state.project_parents` o è la radice del workspace (es. `personali`). Test `parentOfferSkipsRoots` in Task 2.
5. **Relay vecchio.** Atteso: senza `fav_add` in `ops` né sezione né voci; con `fav_add` e senza `favorites` la sezione non compare, mentre le voci di menu sì. Test `absentFieldMeansEmpty` in Task 1.

---

### Task 1: contratto 1.176 nei due modelli

**Files:**
- Modify: `web/src/lib/contract.ts` (tipo `State`, `CmdOp`, `Cmd`), `web/src/lib/transport.ts` (`newCmd` extra `group`)
- Modify: `core/src/main/kotlin/it/pixelbox/cmwatch/contract/Model.kt` (`State.favorites`, `Op.FAV_ADD`, `Op.FAV_REMOVE`, `Cmd.group`)
- Create: `contract/favorites-sample.json`, copiata dalla fixture del relay (`tests/fixtures/relay/favorites-sample.json` in supervisor). Finché non c'è, la fixture di test sta in `web/src/lib/favorites.fixture.json`, con la forma del piano. Alla release del relay si sostituisce con la sua.
- Test: `web/src/lib/favorites.test.ts`, `core/src/test/kotlin/it/pixelbox/cmwatch/contract/FavoritesContractTest.kt`

**Interfaces:**
- Produces (TS):
  - `type FavoriteChild = { path: string; name: string; open: boolean; session?: string | null }`
  - `type Favorite = FavoriteChild & { group: boolean; missing?: boolean; children?: FavoriteChild[] | null }`
  - `State.favorites?: Favorite[] | null`; `CmdOp` += `'fav_add' | 'fav_remove'`; `Cmd.group?: boolean`
- Produces (Kotlin):
  - `@Serializable data class FavoriteChild(path, name, open = false, session: String? = null)`
  - `@Serializable data class Favorite(path, name, group = false, open = false, session: String? = null, missing = false, children: List<FavoriteChild> = emptyList())`
  - `State.favorites: List<Favorite>? = null`; `Op.FAV_ADD` (`"fav_add"`), `Op.FAV_REMOVE` (`"fav_remove"`); `Cmd.group: Boolean? = null`

- [ ] Step 1: test Kotlin `favoritesParse`. La fixture letta da `State` dà 2+ voci; il gruppo ha `children` nell'ordine del file; `missing` vale false se manca. `absentFieldMeansEmpty`: `state-2-idle.json` dà `favorites == null`.
- [ ] Step 2: test Kotlin `favAddEncodes`: `Cmd(op = Op.FAV_ADD, arg = "/x", group = true)` codificato contiene `"op":"fav_add"` e `"group":true`.
- [ ] Step 3: i modelli. Su win: `gradlew :core:test --tests '*FavoritesContractTest*'`, verde.
- [ ] Step 4: i tipi TS e `newCmd(..., extra.group)`. Test vitest `newCmd fav_add porta group`.
- [ ] Step 5: commit `feat(core): favorites in the state and the fav_add / fav_remove ops of contract 1.176 (app-preferiti-12-12)`.

### Task 2: regole gemelle dei preferiti

**Files:**
- Create: `web/src/lib/favorites.ts`, `core/src/main/kotlin/it/pixelbox/cmwatch/rules/Favorites.kt`
- Test: `web/src/lib/favorites.test.ts`, `core/src/test/kotlin/it/pixelbox/cmwatch/rules/FavoritesTest.kt`

**Interfaces (identiche nei due file, nomi Kotlin in camelCase uguali):**
- `canFav(st): boolean`: `st.ops` contiene `fav_add`.
- `favoritesOf(st): Favorite[]`: `[]` se `!canFav` o il campo manca.
- `isFav(st, path): boolean`.
- `type Tap = { kind: 'open', session } | { kind: 'reopen', session } | { kind: 'launch', path, name } | { kind: 'group' } | { kind: 'missing' }`, con `tapOf(st, item: Favorite | FavoriteChild): Tap`:
  - `missing` vince;
  - un gruppo dà sempre `group`, anche se è aperto: il gruppo si apre col foglio, e una sessione aperta sul gruppo sta nella sua riga del foglio;
  - `open && session` dà `open`;
  - poi viene la sessione `gone` più recente (`since` massimo) di `st.sessions` con la stessa cartella, se `st.ops` contiene `reopen`;
  - altrimenti `launch`.
- `sameFolder(path, project): boolean`: vero se `path === project`, oppure se `path.endsWith('/' + project)`.
- `filterChildren(children, q): FavoriteChild[]`: sottostringa senza distinguere maiuscole, ordine invariato, `q` vuoto restituisce tutto.
- `parentOffer(st, path): string | null`: la cartella madre, se non è in `st.project_parents` (normalizzati senza `/` finale), non è la radice comune delle `project_parents` e non è già un preferito gruppo; altrimenti null.
- `sessionPath(st, s: Session): string | null`: il percorso assoluto della sessione. È il `path` del progetto in `st.projects` con `sameFolder(p.path, s.project)`, o il `path` di un preferito o di un figlio che combacia; altrimenti null, e allora niente voce di menu.

- [ ] Step 1: test (TS e Kotlin, stessi nomi):
  - `tapOpen`;
  - `tapReopenLatestGone`: due gone sulla cartella, vince quella con `since` più alto;
  - `reopenOnlySameFolder`: gone su `personali/b` contro il preferito `/w/personali/a-b`, dà `launch`;
  - `tapLaunchWithoutReopenOp`;
  - `groupAlwaysGroup`;
  - `missingNotLaunchable`;
  - `childrenFilterKeepsOrder`: «ACC» su `[canile, accordo-bonario-02-07-26, parere-acc]` dà `[accordo-bonario-02-07-26, parere-acc]`;
  - `parentOfferSkipsRoots`: madre `/w/personali` con `project_parents = ['/w/personali/']` dà null, `/w/personali/antonietta` dà il percorso;
  - `parentOfferNullWhenAlreadyGroup`;
  - `absentFieldMeansEmpty`.
- [ ] Step 2: i test falliscono. Web su win (`npx vitest run src/lib/favorites.test.ts`), Kotlin su win (`gradlew :core:test --tests '*FavoritesTest*'`).
- [ ] Step 3: le due implementazioni.
- [ ] Step 4: verdi tutti e due.
- [ ] Step 5: commit `feat(core,web): favorites rules — tap, group filter, parent offer — twins in Kotlin and TS (app-preferiti-12-12)`.

### Task 3: web — sezione, stellina, foglio del gruppo, menu, Lancia

**Files:**
- Create: `web/src/lib/FavRows.svelte` (righe, pallino, pressione lunga col menu della voce), `web/src/lib/FavGroupSheet.svelte` (dialog dal basso: titolo, «percorso · N pratiche», ricerca, figli col tempo o «al lavoro», «Nuova pratica» con `Launch` già sulla madre)
- Modify: `web/src/lib/Home.svelte` (`secSessions`: stellina nella testata, blocco «Preferiti» dopo la lista e, senza sessioni vive, accanto a Chiuse), `web/src/lib/sessionMenu.ts` (`MenuKind` += `'fav' | 'fav_parent'`), il componente che disegna le voci del menu, `web/src/lib/Launch.svelte` (stella sulle righe progetto), `web/src/App.svelte` (op e avviso con Annulla), `web/src/lib/t.ts`
- Test: `web/src/lib/sessionMenu.test.ts`, `web/src/lib/favRows.test.ts` (logica estratta, non DOM)

**Interfaces:**
- Consumes: Task 2 (`favoritesOf`, `tapOf`, `filterChildren`, `parentOffer`, `sessionPath`, `isFav`).
- `sessionMenu(s, st, mine, opt & { favPath?: string | null })`: con `canFav(st)` e `favPath` aggiunge `{kind:'fav'}` dopo `follow`, poi `{kind:'fav_parent'}` se `parentOffer` non è null.
- Testi in `t.ts`, it ed en:
  - `homeFavorites: 'Preferiti'`, `favJump: 'Vai ai preferiti'`;
  - `favAdd: 'Aggiungi ai preferiti'`, `favAddSub: 'Solo questa cartella'`;
  - `favAddParent: (n) => \`Aggiungi ${n} ai preferiti\``, `favAddParentSub: 'La cartella madre, con le sue pratiche in un foglio'`;
  - `favRemove: 'Togli dai preferiti'`, `favRemoveSub: 'La cartella e le sessioni restano'`;
  - `favAdded: (n) => \`${n} nei preferiti\``;
  - `favResume: 'Riprendi'`, `favResumeSub: 'Quello che fa il tocco'`, `favNew: 'Nuova sessione'`, `favNewSub: 'Da capo, nella stessa cartella'`;
  - `favMissing: 'cartella non trovata'`, `favSearch: 'Cerca una pratica'`, `favPratiche: (n) => n === 1 ? '1 pratica' : \`${n} pratiche\``, `favNewPratica: 'Nuova pratica'`;
  - `favStar: 'Preferito'`, `favStarOff: 'Togli dai preferiti'`.

- [ ] Step 1: test `sessionMenu`: `fav` dopo `follow` con `canFav`; nessuna voce senza `fav_add` in `ops`; `fav_parent` solo con `parentOffer`.
- [ ] Step 2: rosso, poi il codice di `sessionMenu`, poi verde.
- [ ] Step 3: la sezione in `Home.svelte`, la stellina con `scrollIntoView({block:'start', behavior: reducedMotion() ? 'auto' : 'smooth'})` sul blocco `data-testid="home-preferiti"` (aprendo prima Sessioni se è chiusa), `FavRows`, `FavGroupSheet`, la stella in `Launch`. L'aggiunta passa da `tr.send(newCmd('fav_add', null, path, undefined, undefined, { group }))`, con avviso `favAdded` e Annulla che manda `fav_remove`. Su ko, il testo del relay.
- [ ] Step 4: demo. In `demoTransport.ts` `fav_add` e `fav_remove` cambiano `favorites` dello stato demo, e lo stato demo ha due preferiti e il gruppo `antonietta` con 7 figli (i nomi delle bozze).
- [ ] Step 5: a larghezza di telefono (412) sulla build demo, in headless su win o in CI, mai sul Chromebook. Guardo la sezione, la stellina, il foglio e la ricerca, e la stella in Lancia: PNG confrontati con le bozze.
- [ ] Step 6: `npx vitest run` e `npm run check` su win, verdi. Commit `feat(web): Preferiti at the end of Sessioni … (app-preferiti-12-12)`.

### Task 4: telefono — le stesse cose in Compose

**Files:**
- Create: `mobile/src/main/kotlin/it/pixelbox/cmwatch/mobile/ui/FavoritesUi.kt` (`FavRows`, menu della voce a pressione lunga), `mobile/src/main/kotlin/it/pixelbox/cmwatch/mobile/ui/FavGroupSheet.kt` (`ModalBottomSheet`, ricerca, figli, «Nuova pratica»)
- Modify: `mobile/.../ui/SummaryList.kt` (dopo `sessions-list`: `item(key="favorites")`; stellina nella `SlotRow` delle Sessioni, che scorre con `listState.animateScrollToItem` all'indice di `favorites`), `core/.../rules/SessionMenu.kt` (`Kind.FAV`, `Kind.FAV_PARENT` dopo `FOLLOW`, con `favPath` parametro), `mobile/.../ui/SessionMenuEntries.kt` (voci e `SessionMenuActions.fav` / `favParent`), `mobile/.../ui/LaunchSheet.kt` (stella), `mobile/.../MainActivity.kt` (op, Snackbar con Annulla), `mobile/src/main/res/values/strings.xml` e `values-en/strings.xml` se c'è
- Test: `core/src/test/kotlin/it/pixelbox/cmwatch/rules/SessionMenuTest.kt` (estende), golden Paparazzi `FavoritesGoldenTest` (sezione con aperto, chiuso, gruppo, sparito; foglio del gruppo con ricerca), nuovi golden dalla CI

**Interfaces:** Task 2 in Kotlin; stringhe `home_favorites`, `fav_jump`, `fav_add`, `fav_add_sub`, `fav_add_parent` (%1$s), `fav_add_parent_sub`, `fav_remove`, `fav_remove_sub`, `fav_added` (%1$s), `fav_resume`, `fav_resume_sub`, `fav_new`, `fav_new_sub`, `fav_missing`, `fav_search`, `fav_pratiche` (plurals), `fav_new_pratica`, `fav_star`, `fav_star_off`, con gli stessi testi italiani di `t.ts`.

- [ ] Step 1: test `SessionMenuTest`: `FAV` dopo `FOLLOW` con `fav_add` in `ops` e `favPath`; niente senza; `FAV_PARENT` solo con `parentOffer`.
- [ ] Step 2: rosso, poi il codice, poi verde (win o CI).
- [ ] Step 3: `FavoritesUi`, `FavGroupSheet`, il blocco in `SummaryList` e la stellina, la stella in `LaunchSheet`, il cablaggio in `MainActivity` (`Repo` manda `Cmd(op=FAV_ADD, arg, group)`).
- [ ] Step 4: `FavoritesGoldenTest` in CI. Guardo i golden e li confronto con le bozze (in RGB).
- [ ] Step 5: commit `feat(phone): Preferiti at the end of Sessioni … (app-preferiti-12-12)`.

### Task 5: rilascio e prova di Franz

- [ ] Step 1: alla release del relay copio la sua fixture in `contract/favorites-sample.json`, tolgo quella provvisoria, e i test del contratto la leggono. Commit `test(contract): favorites fixture from the relay 1.176`.
- [ ] Step 2: push (coperto dall'ok di Franz al design), CI web verde con pubblicazione, CI Android verde, pre-release dell'APK (`notte-AAAA-MM-GG` o la successiva, mai latest).
- [ ] Step 3: `supervisor task wait-ok` di prova, a larghezza di telefono. Franz:
  - aggiunge una voce con la stella in Lancia e la vede in «Preferiti»;
  - tocca la stellina di Sessioni e arriva alla sezione;
  - apre il gruppo antonietta e cerca;
  - toglie una voce tenendola premuta.
- [ ] Step 4: con l'ok di Franz, `supervisor task done app-preferiti-12-12`.
