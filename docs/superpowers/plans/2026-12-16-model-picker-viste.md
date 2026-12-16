# Model Picker e viste agenti della sessione (web) — piano

Approvato da Franz via master il 16/12 (ordine A): prima il picker senza barre, Lanes, Tree e ctx col contratto attuale; poi,
una per volta, le richieste al relay (barre dei modelli 1.179, poi Handoff). Solo web; il telefono resta com'è.
Riferimenti: docs/mockup/affectui-home/proposta-home.html (Model Picker), viste-agenti.html (Tree, Lanes), docs/riferimenti-affectui.md
(Decisioni 15/12: Opus #D97757, Sonnet #60a5fa, Fable #2dd4bf, Haiku #4ade80 = budget.modelColor; «serve te» ambra).

## Scelte (mie, dette alla master nel piano)
- Il Model Picker è il pannello «tune» che c'è già (Header.svelte: ops model/effort, st.choices). Cambia l'aspetto delle righe:
  quadratino col colore del modello e l'iniziale, nome, descrizione (t.modelSub), ✓ sul modello in uso, anello ambra sulla riga
  scelta. Restano consiglio, effort a segmenti e permessi. Niente prezzo, primo token, Thinking, Web search, Auto: non hanno né
  comando né dato. Le barre velocità/qualità/costo arrivano col contratto 1.179.
- Sulla scheda di una sessione in home un chip del modello (quadratino colorato + nome corto): apre la sessione e il picker.
- «Agenti N» nella testata della sessione (con sottoagenti): apre un foglio con la barra del contesto (s.context %) e due
  schede, Lanes e Tree. Handoff non c'è finché il contratto non lo porta. «Sottoagenti» sotto la scheda in home ha un tasto che
  apre la sessione su quel foglio.
- Dati: op `subagents` (elenco intero) all'apertura, prima `s.subagents.items`. Costo per agente = token in/out (il contratto non
  ha prezzi). Tempo = ended − started, o da quanto lavora.
- Lanes: una corsia per sottoagente sullo stesso asse del tempo, dalla partenza alla fine (o adesso, che cresce), col colore del
  modello; i workflow raggruppati per `wf`.
- Tree: radice la sessione; sotto i sottoagenti, annidati per `depth` (il genitore è il precedente con depth − 1); quelli di un
  workflow sotto un nodo del workflow. Ogni nodo: quadratino colorato, titolo, chip tipo · modello, stato (al lavoro verde,
  finito grigio), a destra token e tempo; i token risalgono ai rami.

## Task
1. `agentViews.ts` + test: `lanes(items, now)` e `tree(items)` (TDD).
2. Picker: righe nuove nel pannello tune (Header.svelte).
3. `AgentViews.svelte` (foglio: ctx, Lanes, Tree) + «Agenti N» in Header.
4. Ingressi dalla home: chip modello sulla scheda, tasto nei Sottoagenti; App apre la sessione e poi picker o foglio.
5. vitest, svelte-check (54/95), scatti sulla demo, commit con Novita, push, prova.
