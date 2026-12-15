# Home del web coi pattern affectUI — design

Compito `app-home-affectui-15-12`. Richiesta di Franz via master, 15/12/2026 18:00; scelta «A» delle 18:11.
Riferimenti bloccati: `docs/mockup/affectui-home/proposta-home.html`, `docs/mockup/affectui-home/viste-agenti.html`,
`docs/riferimenti-affectui.md` (sezione «Decisioni 15/12»).

## Perché

La home del web dice oggi *quante* sessioni sono ferme e *quanta* quota è andata, ma non *dove* è andata né *cosa* fanno le
sessioni dentro (sottoagenti, run di fable-director). I pattern affectUI (Agent Fleet, Time Split, Token Budget, Blocked on You,
il bordo «tab-overload») rendono visibili queste cose. Si ricostruiscono in Svelte (affectUI è Pro + React: non si installa),
con estetica e movimento dei mockup e i token dell'app.

## Obiettivi (questo giro: il core coi dati pronti)

1. **Agent Fleet** al posto delle righe della lista Sessioni.
2. **Striscia «Budget»** nel tabellone: **Time Split** al posto del blocco «% settimana»; **Token Budget** tile nuova accanto.
3. **Blocked on You** in cima: le attese ordinate per urgenza.
4. **Bordo della master**: upgrade del raggio che già corre sul foglio della master (`MasterSheet.svelte`, `.bordo`).

Dopo (giro successivo, stesso compito o compito nuovo): Model Picker; dentro una sessione Tree / Lanes / Handoff / contesto.

## Non obiettivi

- La home del telefono (Compose) resta com'è: questo lavoro è solo web. Le due home divergono finché non si decide altrimenti.
- Metro Map, Judge Bracket, Cost Waterfall, Away Summary: esclusi dalla home.
- Nessuna dipendenza nuova (niente affectUI, niente React, niente librerie di animazione).

## Anti-obiettivi (fallimento anche se funziona)

- Dollari o € da qualche parte: i valori sono in **% di quota**.
- Il tabellone del 13/12 (variante A «Lastra», prova ok) rotto: i blocchi «ferme» e «al lavoro» restano, coi loro filtri della
  lista, l'aggancio della fascia «Avvisi e suggerimenti» e della riga Sessioni.
- Animazioni «vive» (brillio, pulse, sweep) su ciò che non è «adesso» o «serve te». Il resto entra una volta (entrataHome) e sta fermo.
- Un dato che manca mostrato come zero: senza dato la parte non c'è, o torna al blocco di prima.
- Una seconda sezione chiamata «Monitoraggi» (il nome è già dei monitor, app-monitoraggi-09-11).

## Vincoli

- Svelte 5, i token di `web/src/app.css`, temi giorno e notte (il mockup è solo notte: le tinte del giorno si ricavano con lo stesso
  tono e contrasto AA).
- Palette dei modelli, stabile in tutti i componenti nuovi: Opus `#a78bfa`, Sonnet `#60a5fa`, Fable `#2dd4bf`, Haiku `#4ade80`.
  Ambra `#FFB23F` solo per «attivo / automazioni / brand». «Needs you» rosa `#fb7185`. Time Split: Richieste blu, Automazioni ambra,
  Sessioni teal.
- Riduci movimento: niente pulse, sweep, shimmer né crescite; solo dissolvenze brevi.
- Testi in italiano in `t.ts`; righe `Novita:` nei commit; test prima rossi; golden non toccati (web).
- La demo (`demo.ts`) porta tutti i dati nuovi: è la prova visiva e il posto dove Franz vede la home senza PC.

## Dati (contratto)

| Parte | Fonte | Stato |
|---|---|---|
| Fleet: sottoagenti | `sessions[].subagents` {n, running, items[{model, tokens, finished, desc, depth}]} + op `subagents` | c'è |
| Fleet: Needs you | `sessions[].needs_you`, `question`, `tocca` | c'è |
| Fleet: % del ramo | `sessions[].w7_share` (punti di w7, finestra di w7, null su win) | contratto 1.178, in arrivo |
| Time Split | `quota.<acct>.w7_origins` {requests, automations, sessions} in punti di w7 | c'è (3 voci, niente «Sottofondo») |
| Token Budget | op passiva `fd_runs` → {runs[{id, at, session, task, type, outcome, budget_out, used_out, ratio, tokens_eq, models[]}], gate{warn:2, block:3}, available} | contratto 1.178, in arrivo |
| Blocked on You | le stesse attese di oggi in cima alla home (domande, ok dei compiti, scelte, needs_you) | c'è |

Senza `w7_share` la card non mostra la %. Senza `w7_origins` il terzo blocco resta «% settimana» com'è oggi. Senza `fd_runs`
(op assente o `available:false`) la tile Token Budget non c'è.

## Approcci considerati

1. **Innesto nei componenti esistenti (scelto).** Componenti nuovi (`FleetCard`, `TimeSplit`, `TokenBudget`, `BlockedOnYou`) montati
   da `Home.svelte` e `Kpi7.svelte` al posto dei pezzi che sostituiscono; il bordo resta in `MasterSheet.svelte` e cambia solo
   colori e alone. Tiene ordine della home, trascinamento, plancia a colonne, entrata e aggancio.
2. **Home nuova da zero** (`HomeAffect.svelte`) dietro un interruttore. Più libera, ma rifà a mano 2300 righe di decisioni di Franz
   (ordine, filtri, plancia, preferiti, chiusura): rischio di regressioni alto. Scartata.
3. **Solo pelle (CSS)** sulle righe di oggi. Non porta i dati nuovi (sottoagenti, origini, run): non risponde al perché. Scartata.

## Il design

### 1. Agent Fleet (lista Sessioni)

Ogni riga della lista diventa una card della flotta, nell'ordine e nei gruppi di oggi:

```
┌──────────────────────────────────────────────┐
│ [M] master                         2,4% sett │
│     Aruba · voltura completata · agent-views │
└──────────────────────────────────────────────┘
   ├ ● voltura servizi · done                     (albero, aperto)
   └ ● mockup viste agenti · working
┌──────────────────────────────────────────────┐
│ [F] francescosorrentino-com      [Needs you] │
│     in attesa di te                          │
└──────────────────────────────────────────────┘
```

- Riga 1: avatar/icona di oggi, nome, a destra `w7_share` come «2,4% sett» (mono) oppure il badge **Needs you** rosa che pulsa
  (needs_you o domanda aperta). Riga 2: la riga di stato di oggi (esito, strumento, attesa).
- Con sottoagenti (`subagents.n > 0`) un chip «3 sottoagenti · 1 al lavoro» apre l'**albero** sotto la card: una riga per
  sottoagente (pallino col colore del modello, descrizione, stato); le altre card si ripiegano (si chiude l'albero aperto prima).
  **Mia scelta:** il tocco sulla card apre la sessione come oggi; l'albero si apre dal chip. Nel mockup «un clic apre l'albero», ma
  aprire la sessione è il gesto principale della home e non va spostato.
- Barra del ramo: sotto la riga 1, sottile, `w7_share` sulla scala di w7 dell'account; si riempie una volta all'entrata.
- Movimento: albero che si dispiega (altezza + dissolvenza, `fold` esistente), Needs you pulse 2 s, barra che si riempie
  (`riempi` esistente). Riduci movimento: albero senza movimento, niente pulse.

### 2. Striscia «Budget» nel tabellone

Il tabellone resta una lastra. Riga dei blocchi: **ferme | al lavoro** (invariati, filtri compresi). Il blocco «% settimana» esce
dalla riga dei blocchi e diventa la prima tile della striscia «Budget», che sta nel tabellone subito sotto, come riga della lastra
(filo da 1 px), prima di «Avvisi e suggerimenti» e della riga Sessioni:

```
┌ ferme 3/4 ─────────┬ al lavoro 1/4 ─────────┐
├ Budget ─────────────────────────────────────┤
│ Time Split              │ Token Budget       │
│ 38% settimana · ven 4:44│ 70k / run  gate 2× │
│ ▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮▮ │ ▂▄▃▆▅▇▃▂▅█▄        │
│ ● Richieste 11,4        │ ● Opus ● Sonnet …  │
├ Avvisi e suggerimenti ──────────────────────┤
├ Sessioni ───────────────────────────────────┤
```

- **Time Split:** il numero grande è w7 (come oggi, con «si azzera ven 4:44» e la tacca del tempo passato); sotto, la striscia di
  tick colorati per origine in proporzione ai punti; legenda con i punti e la quota sul totale. Tocco: apre i dettagli
  dell'utilizzo come oggi il terzo blocco. Movimento: i tick crescono da sinistra a destra a onda, una volta; se una sessione
  lavora adesso, l'ultimo tratto «Sessioni» brilla piano; puntando una voce della legenda gli altri tick sfumano.
- **Token Budget:** una barra per run (ultimi 30 di `fd_runs`), altezza = `ratio`, colore = il primo modello di `models[]`;
  linee tratteggiate al gate 2× (avviso) e 3× (blocco); la parte oltre 2× in rosa; i run senza misura come barre vuote col solo
  contorno e la voce «N senza misura». In testa la mediana di `used_out` e «N oltre il gate». Movimento: barre che crescono dal
  basso, una volta; un run nuovo entra da destra e gli altri scorrono. Nessun brillio (i run di `fd_runs` sono chiusi).
- Sotto ~560 px di larghezza le due tile vanno una sotto l'altra.

### 3. Blocked on You (in cima)

Oggi le attese stanno in tre posti: le domande tornate al terminale (`ElicitationCard`) in cima a tutto; le sessioni che aspettano
Franz come gruppo «Ti aspettano» in cima alla lista Sessioni (Franz 02/11 23:57: «aspettano te sia un sottoinsieme di sessioni»);
gli ok senza sessione in cima a Lavori. Blocked on You le raccoglie in una pila numerata in cima alla home, la più urgente prima
(urgenza: scade prima, poi aspetta da più tempo), col tempo d'attesa a destra e la prima evidenziata (bordo rosa). Ogni voce è la
carta di oggi, coi suoi tasti: cambia la pila, non la carta. Righe che entrano a cascata la prima volta; una risolta scivola via e
le altre salgono (FLIP). Dove va il gruppo «Ti aspettano» di Sessioni lo dice la domanda 3.

### 4. Bordo della master

Stesso meccanismo di `.bordo` (anello mascherato + raggio su `offset-path`, giro in 15 s, fermo mentre il foglio si muove), con:
il raggio che va rosa → bianco → ambra invece del verde salvia, e un **alone caldo** ambra fuori dal bordo (box-shadow sfumato),
acceso solo quando la master lavora. A riposo: anello fermo, niente alone. Riduci movimento: anello più acceso, niente raggio.

## Lasciato al costruttore

Nomi dei file e dei componenti, la funzione d'urgenza esatta, le tinte del tema giorno, la forma dei test (regole pure in `.ts`
con vitest; il resto con le foto headless della demo), l'ordine dei commit.

## Domande aperte (di Franz)

1. **Colore di «serve te».** Oggi in tutta l'app chi ti aspetta è ambra (`--wait`, anche il blocco «ferme» del tabellone). La
   decisione del 15/12 dice «Needs you» rosa e ambra solo per «attivo». Rosa ovunque (anche «ferme» e le carte di oggi), o rosa
   solo nei componenti nuovi? **Consiglio:** rosa in tutta la home del web, «ferme» compreso, così un significato ha un colore
   solo sulla stessa schermata; il resto dell'app (chat, telefono) per ora resta ambra.
2. **Colore di Opus.** Oggi Opus è arancio (`--opus #D97757`, testata delle sessioni). La palette del 15/12 lo vuole viola
   `#a78bfa` «stabile ovunque». Viola anche nelle parti di oggi? **Consiglio:** sì, sul web: è un token solo (`--opus`).
3. **Dove stanno le sessioni che ti aspettano.** Il 02/11 hai voluto le sessioni che ti aspettano come gruppo in cima a
   Sessioni. Con Blocked on You in cima alla home: (a) **consigliata** — la carta d'attesa (coi tasti) sta solo nella pila in cima; nella flotta la sessione resta una card
   normale col badge «Needs you», e il badge porta alla sua voce della pila (nessun doppione della carta; il gruppo «Ti aspettano»
   di Sessioni non c'è più);
   (b) la carta resta anche nel gruppo «Ti aspettano» di Sessioni (doppione, come i Prossimi prima del 30/11).
