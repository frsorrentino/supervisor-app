# Condivisione e modo ospite nell'app — piano di dettaglio

> **Per chi esegue:** superpowers:executing-plans, compito per compito, TDD. Passi a caselle (`- [ ]`).

**Obiettivo:** dal lato di Franz «Condividi con accesso limitato» (impostazioni, QR, «Accessi condivisi» con Impostazioni e Togli); dal lato dell'ospite l'abbinamento col QR d'ospite e il modo ospite con la home a elenco, solo le sezioni ammesse e «Esci da questo accesso».

**Architettura:** il contratto 1.177 entra nel core Kotlin e in `web/src/lib` come al solito (regole gemelle, fixture `contract/guest-sample.json` letta dai due lati). Il canale dell'ospite è lo stesso trasporto con i percorsi riscritti da una funzione sola (`g/<gid>/…`, comandi in `gcmd/<gid>/…`, `pair/…` invariato), passata a `Rtdb` e avvolta attorno al `Bus` della web. L'app è in modo ospite quando è abbinata con un `gid`; la home diventa l'elenco delle pratiche.

**Tecnologie:** Kotlin core + Compose (telefono), Svelte 5 (web), `io.nayuki:qrcodegen` già nel telefono, `qrcode-generator` (MIT, senza dipendenze) nella web.

**Spec:** `/home/franz/Desktop/workspaces/.claude/proposte/2026-12-11-app-antonietta-design.md` (§1, §5, §6) e `…-piano.md` (compito 5); contratto in `../supervisor/details/relay.md`, «Contract 1.177»; bozze in `docs/mockup/2026-12-11-ospite-home/` (`home-a-elenco`, `franz-condividi`, `franz-qr`, `franz-accessi`, `ospite-impostazioni`).

## Vincoli globali

- Testo `guestExit: 'Esci da questo accesso'` in `web/src/lib/t.ts`; gli altri testi in `t.ts` e `strings.xml` (it/en).
- Modo ospite: sì Pratiche, Lancia con «Nuova pratica», Per te, i suoi Suggerimenti, chat con allegati e Documenti, notifiche, consumo rispetto al tetto, impostazioni minime; no Master, Lavori, Risorse, Monitoraggi, Riprendi, Ricorrenti, Bacheca, Da seguire, quota degli account, dispositivi, condivisione.
- L'ospite non condivide, non genera QR, non cambia impostazioni né limiti: nessuna di queste voci esiste nel modo ospite.
- Le voci di Franz compaiono solo con `share_create` in `state.ops`.
- Mai la chiave di Franz nel canale dell'ospite: un'app abbinata come ospite usa solo la chiave arrivata nella conferma.
- Nessun nome di cittadini nelle prove e nei golden; nomi di prova: «Ospite», cartella «pratiche».

## Attenzione in revisione

1. **Un QR d'ospite letto da un'app già abbinata a Franz.** Atteso: l'app chiede conferma perché sostituisce l'abbinamento di Franz; mai le due chiavi insieme. Test in Task 2 (`guestQrOnPairedAppAsks`).
2. **`gid` della conferma diverso da quello del QR.** Atteso: abbinamento rifiutato (`BadConfirm`). Test in Task 2.
3. **Revoca mentre l'app dell'ospite è aperta.** Il canale sparisce: `state` assente o 401/403. Atteso: la home dell'ospite dice «Accesso tolto» con «Esci da questo accesso», non un errore di rete che riprova all'infinito. Test in Task 3 (`revokedChannelReadsAsRevoked`).
4. **Comando rifiutato dal relay** («Fuori dalla cartella di questo accesso.», «Ci sta lavorando chi ti ha dato l'accesso: riprova fra poco.», tetto): atteso il testo del relay così com'è nel solito avviso, senza riprova automatica. Coperto dal flusso dei risultati esistente; un test in Task 3 sul testo di `busy`.
5. **Accesso scaduto o al tetto con `stop`** (`guest.expired`, `usage.at_cap`): atteso «Nuova pratica» e l'invio spenti con la ragione, le pratiche leggibili. Test in Task 3.

---

### Task 1: contratto 1.177

**Files:**
- Create: `contract/guest-sample.json` (copia intera di `../supervisor/tests/fixtures/relay/guest-sample.json`), `core/.../rules/Shares.kt`, `web/src/lib/shares.ts`, `core/src/test/.../GuestContractTest.kt`, `web/src/lib/shares.test.ts`
- Modify: `core/.../contract/Model.kt`, `core/.../pairing/PairQr.kt`, `web/src/lib/contract.ts`, `web/src/lib/transport.ts` (`newCmd` extra `settings`), `contract/README.md`, `ContractTest.kt` (esempi delle op nuove), `FakeTransport.kt` (op nuove)

**Interfacce prodotte:**
- Kotlin `State.guest: Guest?`; `Guest(name, folder, settings: GuestSettings, usage: GuestUsage, expired)`; `GuestSettings(newSessions, newPratiche, past, expires: String?)`; `GuestUsage(pct: Double?, cap: Int?, atCap, near)`. TS gemelli in `contract.ts`.
- `CmdOp.SHARE_CREATE, SHARES, SHARE_SET, SHARE_REVOKE, CONVERSATIONS`; `Cmd.settings: JsonObject?` (TS `Record<string, unknown>`).
- `ShareSettings(quotaWeek: Int?, atCap: String, newSessions, newPratiche, past, expires: String?, alerts: List<String>)` con i default del contratto e `toJson()`; `ShareEntry(name, folder, since, lastUsed, weekPct, settings, devices: List<ShareDevice>, inviteOpen)`; `Invite(qr: String /* il testo da disegnare */, expiresAt)`; `PastConversation(id, cwd, folder, at, title)`.
- `Shares.entries(text): List<ShareEntry>`, `Shares.invite(text): Invite?`, `Shares.conversations(text): List<PastConversation>`, `Shares.left(expiresAt, now): String` («9:41», «0:00»), `Shares.summary(s, t)`.
- `PairQr.g: String?`, `PairQr.guest: Boolean` (`m == "guest"` e `g` di 22 caratteri).

- [ ] Test: la fixture si legge dai due lati — `state.guest.name == "Ospite"`, `usage.cap == 20`, `ops` contiene `conversations`; `share_ops.results[1]` dà un `ShareEntry` con `settings.atCap == "stop"` e un dispositivo; `results[0]` dà un `Invite` con `expiresAt == 1797071400` e il QR che `PairQr.parse` legge come `guest`; `results[1]` dei comandi ospite dà una `PastConversation`. `left(1797071400, 1797070819) == "9:41"`.
- [ ] Test che falliscono, poi il codice, poi verdi (vitest; Kotlin in CI).
- [ ] Commit `feat(contract): 1.177 …`.

### Task 2: canale e abbinamento dell'ospite

**Files:**
- Create: `core/.../transport/BusRoute.kt`, `web/src/lib/busRoute.ts` (+ test)
- Modify: `Rtdb.kt` (parametro `route: (String) -> String = { it }` applicato in get/put/delete/stream), `PhonePairer.kt`, `FirebaseConfig.kt` (`gid: String? = null`), `PhoneApp.kt` (Rtdb con la rotta del `gid`), `web/src/lib/pairing.ts`, `web/src/lib/remote.ts` o chi crea il bus, `PairPage.svelte` e la pagina di abbinamento del telefono (conferma se già abbinata)

**Interfacce prodotte:**
- `BusRoute.of(gid: String?, path: String): String` / `busRoute(gid, path)`: `gid` null → `path`; `pair/…` → `path`; `cmd/x` → `gcmd/<gid>/x`; altrimenti `g/<gid>/<path>`.
- `PhonePairResult.gid: String?`; nella conferma d'ospite la chiave arriva sigillata come in `pair-add` e `ok.gid` deve essere `qr.g`.
- `FirebaseConfig.gid` salvato con l'abbinamento; il topic FCM è già `f.t` (`g-<gid>`).

- [ ] Test rotte: `state`, `events`, `seen/u`, `share/x/parts/0`, `file/x`, `result/c`, `cmd/c`, `pair/i/ok` per gid nullo e no.
- [ ] Test abbinamento con `MemoryBus`/rtdb finto: QR d'ospite → la chiave è quella sigillata nella conferma, `gid` torna; `gid` diverso → `BadConfirm`.
- [ ] Codice; verdi; commit `feat(pairing): …`.

### Task 3: regole del modo ospite (gemelle)

**Files:** `core/.../rules/GuestHome.kt`, `web/src/lib/guestHome.ts` (+ test)

**Interfacce prodotte:**
- `GuestHome.pratiche(state, now): List<Pratica>`: un'unica riga per cartella, da `projects` e `sessions` (sessione abbinata con `path.endsWith("/" + project)`), dalla più recente (`max(last_used, since)`); `Pratica(name, path, session: String?, kind: ASKING|WORKING|IDLE|CLOSED, line: String?, at)`; `line` = la domanda, poi `tool_note`, poi `outcome.short`.
- `GuestHome.perTe(state)`: le sessioni con `question`, dalla più recente.
- `GuestHome.filter(list, q)`: per nome, senza maiuscole e accenti.
- `GuestHome.block(guest): Block?` — `EXPIRED`, `AT_CAP` (solo con `usage.at_cap`), null.
- `GuestHome.revoked(stateMissing, httpStatus)`: vero su stato assente dopo l'abbinamento o 401/403.

- [ ] Test: dalla fixture una pratica ASKING con la domanda e una CLOSED; ordine; filtro «PERIZIA» trova `perizia-variante`; `block` con `expired` e con `at_cap`.
- [ ] Codice; verdi; commit `feat(rules): …`.

### Task 4: lato di Franz sul telefono

**Files:** Create `mobile/.../ui/ShareUi.kt` (ShareForm, ShareQrSheet, SharesScreen); Modify `FavoritesUi.kt` (FavMenu: «Condividi con accesso limitato» su gruppi e cartelle), la schermata Impostazioni (voce «Accessi condivisi»), `MainActivity.kt` (azioni: `share_create`, `shares`, `share_set`, `share_revoke`), `strings.xml` it/en; Test `ShareGoldenTest.kt`.

- Modulo come `franz-condividi.png`: nome, tetto (slider 5-100 o «senza tetto»), al tetto avvisami/si ferma, tre interruttori, scadenza (mai o data), due avvisi, «Crea il QR».
- QR come `franz-qr.png`: QR del testo `invite.qr` (qrcodegen), «valido ancora m:ss · un solo uso» che scorre, testo d'istruzione, «Manda il link per scaricare l'app» (condivisione Android della pagina delle release di `origin`), riga delle impostazioni. Allo scadere: «QR scaduto» con «Crea di nuovo».
- «Accessi condivisi» come `franz-accessi.png`: una carta per `ShareEntry` (Dal, Ultimo uso, Settimana con barra rispetto al tetto, Può, Scade), «Impostazioni» (lo stesso modulo, `share_set`) e «Togli» (conferma, `share_revoke`). «Registro» non c'è: il contratto non ha un'op per leggerlo. «Condividi un'altra cartella» apre la scelta fra gruppi dei preferiti e progetti.
- [ ] Golden del modulo, del QR e della lista dalla fixture; commit.

### Task 5: modo ospite sul telefono

**Files:** Create `mobile/.../ui/GuestUi.kt` (GuestHome, PraticaSheet, GuestSettings); Modify `MainActivity.kt` (con `gid` la home è GuestHome e le altre sezioni non si montano), la pagina di abbinamento (QR d'ospite su app già abbinata: conferma), `PhoneMessagingService` se serve per i tre interruttori delle notifiche, `strings.xml`; Test `GuestGoldenTest.kt`.

- Home come `home-a-elenco.png`: titolo «Pratiche», riga «accesso di <nome> · cartella <folder>», barra del consumo rispetto al tetto, «Per te» con le carte domanda esistenti, «Le tue pratiche · N» con la ricerca, riga per pratica (pallino, nome, riga, quando), bottone «Nuova pratica» se `new_pratiche` (`project_new` sotto la cartella).
- Tocco su una pratica aperta: la chat esistente (allegati e Documenti compresi). Su una chiusa: foglio con «Riprendi l'ultima conversazione» (da `conversations`, se `past`) e «Nuova sessione» (`launch` nella cartella, se `new_sessions`).
- Impostazioni come `ospite-impostazioni.png`: carta con nome, cartella, uso e «Il tetto lo decide chi ti ha dato l'accesso»; tre interruttori delle notifiche (filtro locale sugli eventi), tema, dimensione del testo, «Esci da questo accesso» (disabbina e torna alla pagina d'abbinamento).
- Revocato o scaduto: stato chiaro con «Esci da questo accesso».
- [ ] Golden della home dalla fixture, del foglio pratica e delle impostazioni; commit.

### Task 6: la stessa cosa nella web

**Files:** Create `web/src/lib/ShareForm.svelte`, `ShareQr.svelte`, `SharesPage.svelte`, `GuestHome.svelte`, `GuestSettings.svelte`; Modify `FavSection.svelte` (menu), Impostazioni, `App.svelte` (ramo ospite), `PairPage.svelte`, `t.ts` (it/en, `guestExit` compreso), `demo.ts`/`demoTransport.ts` (le op share e un ospite di demo); `package.json` (`qrcode-generator`).

- [ ] vitest e svelte-check senza errori nuovi; scatti headless a 412 px di modulo, QR, lista, home dell'ospite, impostazioni; commit.

### Task 7: uscita e prova

- [ ] Push; CI verde; pre-release `0.2.N`; web pubblicata dalla CI.
- [ ] Prova vera sul PC: `share_create` dall'app → QR; un secondo telefono (o la web in un profilo pulito) lo scansiona; vede solo la cartella; Togli → smette subito.
- [ ] `supervisor task prova app-ospite-12-12 --build 0.2.N …` con: telefono di prova, scansione, pratica, foto, documento, revoca.

## Scostamenti dal piano, decisi durante il lavoro

- **Revoca vista dall'ospite** (Attenzione 3): il canale tolto non dà un errore distinguibile da un PC spento; la home dice «Nessun aggiornamento da N min: il PC potrebbe essere spento, o l'accesso tolto» con l'uscita a portata. Niente regola `revoked`.
- **«Registro»** nella carta di un accesso: non c'è, il contratto 1.177 non ha un'op per leggerlo.
- **«Dimensione del testo»** nelle impostazioni dell'ospite: non c'è, l'app non ha questa impostazione; restano notifiche, tema e uscita.
- **Notifiche dell'ospite**: le tre scelte filtrano il diff degli stati sul telefono (`GuestNotifyPrefs`); «documento pronto» = un esito che nomina un Word, un PDF o un foglio. Sulla web restano quelle del browser.
- **Link per scaricare l'app**: la pagina delle release del repo pubblico; sul telefono col foglio di condivisione, sulla web da copiare.
- **Etichetta delle sessioni d'ospite** nell'app di Franz: `sessions[].guest` (supervisor 0.8.256), chiesto durante il lavoro.
- **Demo**: le op share rispondono come il relay e `?demo=ospite` mostra il modo ospite (per gli scatti headless).
