# Aggancio al tabellone (app-tabellone-aggancio-13-12)

Richiesta di Franz, 13/12 alle 09:17 dal telefono: «suggerimenti e sessioni dovrebbero avere un aspetto agganciato al tabellone, come
se la voce venisse trascinata sul tabellone».

Skill di design usate:
- impeccable: contesto del prodotto, `shape` e craft floor (niente carte nella carta, un'elevazione sola per elemento).
- emil-design-eng: curve e durate, mai da `scale(0)`, movimento ridotto che tiene il senso.
- apple-design: per l'incastro. Il pezzo si muove dal valore che ha a schermo e il percorso è coerente: arriva da sotto, dove
  sta il dito che lo porta. L'unico rimbalzo ammesso è quello del rilascio, il 5% di `--spring-bounce` che l'app usa già per
  posizione e scala (Franz, 31/10).
- animate: per il movimento. Passa il cancello (momento raro: primo disegno della home o arrivo della voce) e ha uno scopo
  nominato (coerenza spaziale e cambio di stato). Sul web lo strumento è WAAPI, come per l'entrata della home; solo `transform`
  e `opacity`, più angoli, ombra e colore del filo per i 140-320 ms del contatto.
- modern-web-guidance: consultata prima del codice web, dettagli nel commit.

## Com'è oggi

Misure prese dal codice e dal disegno reale (la demo web a 412 px e i golden Paparazzi del telefono).

| | Tabellone (tre numeri) | Fascia «Avvisi e suggerimenti» | Riga e lista di Sessioni |
|---|---|---|---|
| **Telefono, fondo** | S1: `#FFFFFF` giorno, `#111111` notte | S1, come il tabellone | riga: S1; schede di chi aspetta: `#FFF6E5` giorno, S1 notte |
| **Telefono, bordo** | 1 dp Line: `#E4E4E4` / `#2A2A2A` | 1 dp ambra al 40% sul grigio: circa `#C6AC89` / `#7F6132` | riga 1 dp Line; schede `#F2D7A2` giorno, filo acceso notte |
| **Telefono, raggio** | 14 dp sui quattro angoli (con la fascia `joined` è falso) | 14 dp | riga 14 dp sui quattro angoli (`BoardCard` senza `above`) |
| **Telefono, ombra** | nessuna | nessuna | nessuna |
| **Telefono, distanze** | 8 dp sotto (`spacedBy`) | 8 dp sopra e sotto | 8 dp sopra; schede 8 dp fra loro |
| **Telefono, larghezza** | piena (margini della pagina 12 dp) | piena | piena |
| **Web, fondo** | S1 nella carta del tabellone | S1, carta a sé dentro la carta del tabellone | riga piatta dentro il tabellone; lista dentro il tabellone |
| **Web, bordo** | 1 px Line giorno; di notte il filo «luci» acceso solo nell'angolo in alto a sinistra | 1 px `color-mix(wait 40%, line)` | filo di 1 px sopra la riga (`.inboard`); nessun bordo suo |
| **Web, raggio** | 14 px (`--angolo`), `overflow: hidden` | 14 px | nessuno: sta nella carta del tabellone |
| **Web, distanze** | 4 px sopra | rientrata 8 px a sinistra, a destra e sotto, 8 px sopra | 46 px di riga, attaccata |
| **Web, larghezza** | piena | piena meno 16 px | piena |

Quindi: sul telefono sono quattro carte staccate (tabellone, fascia, riga Sessioni, schede), sul web la fascia è una carta dentro un'altra
carta. In nessuno dei due la fascia e Sessioni hanno l'aspetto delle voci che Franz porta sul tabellone, che invece si attaccano con un
filo solo (`BoardCard` con `above`/`below`, app-utilizzo-una-barra-03-11).

## Le varianti

Stessi dati della demo in tutte: tre numeri, la fascia con un suggerimento aperto, Sessioni con 4 sessioni, tre che aspettano.
Per ognuna: l'HTML autonomo animato (`oggi.html`, `A.html`, `B.html`, `C.html`; «Rivedi l'aggancio», «Giorno / notte»), i PNG a
grandezza vera del telefono di giorno e di notte e della colonna web, e il WebP in loop del telefono (normale e con movimento ridotto).

| | A · Lastra | B · Incastro | C · Linguetta |
|---|---|---|---|
| Idea | fascia e riga Sessioni diventano voci del tabellone: una carta sola, fili di 1 px | tre moduli innestati, fessure di 4 px, angoli interni di 6 | fascia e Sessioni appese sotto il bordo del tabellone, rientrate di 12 px |
| Fascia | niente bordo ambra; l'ambra resta su lampadina e titolo | fondo appena caldo al posto del bordo | fondo appena caldo, ombra corta del pezzo sopra |
| Telefono, fine della riga Sessioni (oggi 534 px) | 516 px, 18 px più su | 526 px, 8 più su | 516 px, 18 più su, ma la cima di ogni linguetta sta sotto il pezzo sopra |
| Schede intere nel primo schermo | 2, come oggi | 2, come oggi | 2, come oggi |
| Pro | è lo stesso componente delle voci di Franz: «agganciato» vuol dire già questo nell'app; toglie la carta nella carta del web; nessun colore nuovo; guadagna spazio | si riconosce ancora ogni pezzo; lo scatto dell'innesto è il più fisico | la metafora più letterale del «trascinata sotto e agganciata» |
| Contro | la fascia si distingue meno: resta il titolo ambra | un colore nuovo (il fondo caldo) e la fessura, un terzo modo di stare insieme oltre a staccato e attaccato | perde 24 px di larghezza (il testo della fascia va a capo prima); l'ombra va contro le «luci» del 02/11 (niente aloni) |

**Consigliata: A.** Le voci che Franz porta sul tabellone sono già righe attaccate col filo di 1 px; la fascia e Sessioni diventano
quelle righe, e il tabellone resta un solo oggetto. Sul web sparisce la carta nella carta.

## L'animazione dell'aggancio

- Quando: al primo disegno della home, dentro l'entrata (220 ms dopo il blocco del tabellone, come la barra della settimana dopo il suo
  riquadro: la fascia e Sessioni non scendono dall'alto con gli altri blocchi), e quando la voce arriva: la fascia quando compare il primo
  suggerimento, la riga Sessioni quando compare la prima sessione viva. Mai allo scorrimento, mai tornando alla home da una sessione
  (la stessa volta sola di entrataHome), mai a un aggiornamento dello stato che non cambia la presenza della voce.
- Come (A): la voce parte 28 px sotto il suo posto, al 97% e sollevata (ombra 0 12 28), con tutti e quattro gli angoli tondi, come
  tenuta dal dito; la molla di `--spring-bounce` (z 0,7, ω 20, 620 ms, circa 5% di sforamento, la stessa di `bounceEase` in motion.ts e
  di CmMotion.bounce) la porta su. All'85% della strada c'è il contatto: in 140 ms gli angoli che si toccano vanno a 0 (curva
  `1 − (1 − t)⁴`, la stessa di `leaveOut`), l'ombra si spegne in 200 ms e il filo fra i due pezzi si accende d'ambra (70%) e torna grigio
  in 320 ms. Sessioni parte 90 ms dopo la fascia. Totale circa 0,8 s. Il contatto cade 121 ms dopo la partenza.
- Movimento ridotto: niente salita, niente scala, niente ombra; i pezzi sono già al loro posto, il filo d'ambra si spegne in 320 ms e il
  contenuto della fascia compare in 150 ms. Il segno del contatto resta.
- B e C: stessi tempi; al contatto B stringe la fessura da 12 a 4 px e gli angoli interni da 14 a 6, C fa rientrare la linguetta di
  12 px sotto il bordo e le dà l'ombra corta del pezzo sopra.

## Realizzata: A, sul telefono e sul web

- Web: `web/src/lib/aggancio.ts` (regole e fotogrammi WAAPI, test in `aggancio.test.ts`), il blocco di Sessioni del tabellone fa da
  `data-aggancio-host` in `Home.svelte` (la fascia a filo, senza il suo bordo, e il filo sopra la riga Sessioni), l'entrata della home
  (`entrataHome.ts`) aggancia fascia e Sessioni invece di farle scendere, e l'azione `agganciaHost` le aggancia quando arrivano.
- Telefono: le regole gemelle in `core/.../rules/Aggancio.kt` (test `AggancioTest.kt`), `HomeAggancio.kt` (le partenze fuori dalla lista,
  la forma e il movimento), `AvvisiBand` e `BoardCard` con la forma agganciata, i tre numeri attaccati anche alla fascia (`joined`).
- Le voci di Franz sul tabellone restano com'erano; fuori dalla home (plancia, Bacheca) la fascia resta la carta col filo ambra.

