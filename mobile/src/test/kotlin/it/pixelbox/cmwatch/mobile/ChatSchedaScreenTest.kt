package it.pixelbox.cmwatch.mobile

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.mobile.ui.*
import it.pixelbox.cmwatch.rules.ChatFeed
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * La chat a scheda unica (app-chat-scheda-unica-13-11, Franz 13/11 09:32: E1 a quattro zone, separate come in F3) col turno dei
 * mockup: la richiesta a fumetto a destra, poi una scheda sola con il lavoro (le frasi al loro posto, un passo per riga), la risposta
 * coi suoi titoli e l'indice, il piede con Esito e Tipo (i Prossimi stanno sopra il campo, app-prossimi-un-posto-30-11). Telefono e
 * colonna del tablet, giorno e notte, schermo stretto coi
 * caratteri grandi; un turno ancora al lavoro con un passo fallito. Golden da CI.
 */
class ChatSchedaScreenTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenHeight = 5200), theme = "android:Theme.Material.NoActionBar")
    private val st = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})
    private val t = st.ts - 600
    private val diff = ContractJson.decodeChanges(File("../contract/changes-sample.json").readText()).files[0].let { StepDiff("/home/dev/payments-api/src/refunds/partial.ts", "edit", 14, 3, it.hunks) }
    private val answer = """Il rimborso parziale ora passa su staging: ho corretto l'arrotondamento dei centesimi e aggiunto i test che mancavano. Il deploy della 2.8.1 parte solo con il tuo ok.

## Cosa è cambiato
- `src/refunds/partial.ts`: l'importo si calcola in centesimi interi, così un rimborso in tre rate non perde più 0,01 €.
- `src/webhooks/stripe.ts`: l'evento `charge.refunded` aggiorna l'ordine una volta sola, anche quando Stripe lo manda due volte.
- 18 test nuovi in `tests/refunds.test.ts`, tutti verdi.

## Come l'ho provato
1. `npm run test` in locale: 232 test verdi.
2. `npm run test:staging`: rimborsi, webhook e checkout passano.
3. Un rimborso vero di 12,34 € sulla carta di prova: arriva in 4 secondi e l'ordine passa a «rimborsato».

Per il deploy, quando dici:
```
npm run deploy -- --env production --tag 2.8.1
```

## Cosa resta
**Non provato:** il rimborso su una carta americana, serve la sandbox US.

Esito: rimborso parziale corretto, 232 test verdi, la 2.8.1 è pronta.
Tipo: pronto
Prossimi: ok al deploy della 2.8.1 · prova il rimborso dal vivo · apri la PR"""
    private val turn = listOf(
        TranscriptEntry("u1", "user", text = "Il rimborso parziale perde un centesimo: sistemalo e prova su staging", at = t, origin = "phone"),
        TranscriptEntry("a1", "assistant", text = "Guardo come si calcola l'importo del rimborso parziale.", at = t + 5),
        TranscriptEntry("a2", "tool", text = "/home/dev/payments-api/src/refunds/partial.ts", at = t + 10, tool = "Read"),
        TranscriptEntry("a3", "assistant", text = "L'importo si divide in euro con i decimali: 12,34 € in tre rate fa 4,1133 € a rata, e l'arrotondamento di ogni rata perde un centesimo. Passo ai centesimi interi e do il resto all'ultima rata.", at = t + 20),
        TranscriptEntry("a4", "tool", text = "/home/dev/payments-api/src/refunds/partial.ts", at = t + 30, tool = "Edit", diff = diff),
        TranscriptEntry("a5", "tool", text = "npm run test:staging", at = t + 50, tool = "Bash", note = "Prova su staging"),
        // app-voci-espandibili-20-11: una ricerca sul web ha la freccia come Bash.
        TranscriptEntry("a5w", "tool", text = "rimborso parziale arrotondamento centesimi ultima rata", at = t + 60, tool = "WebSearch"),
        TranscriptEntry("a6", "assistant", text = answer, at = t + 82, turn = TranscriptTurn(started = t, ended = t + 82, out = 640), outcomeType = "done"),
    )
    // Un turno ancora al lavoro: nessuna risposta, un passo fallito, il lavoro lungo chiuso sulle ultime voci.
    private val working = listOf(TranscriptEntry("w0", "user", text = "Prepara il deploy della 2.8.1 e aspetta il mio ok", at = t + 100, origin = "pc")) +
        List(8) { i -> TranscriptEntry("w${i + 1}", "tool", text = if (i == 6) "grep -rn constructEvent src/" else "src/webhooks/step$i.ts", at = t + 110 + i * 5L, tool = if (i == 6) "Bash" else "Read", error = i == 6) } +
        TranscriptEntry("w9", "assistant", text = "La verifica della firma stava in due posti: la sposto nel gestore.", at = t + 160) +
        TranscriptEntry("w10", "tool", text = "/home/dev/payments-api/src/webhooks/stripe.ts", at = t + 170, tool = "Edit", diff = diff.copy(path = "/home/dev/payments-api/src/webhooks/stripe.ts", added = 6, removed = 9))

    // app-chat-testo-da-inviare-13-11: il testo da mandare, citato con «>», in un box suo con «Copia» (la forma della segnalazione, coi nomi cambiati).
    private val quoted = listOf(
        TranscriptEntry("q0", "user", text = "Riscrivi il messaggio: sarà tutto settimana prossima", at = t, origin = "phone"),
        TranscriptEntry("q1", "assistant", at = t + 15, turn = TranscriptTurn(started = t, ended = t + 15, out = 1158), text = """Ecco il messaggio riscritto: dice solo «la prossima settimana», senza data, ora o finestra di manutenzione.

> Buongiorno, la prossima settimana pubblicheremo il nuovo sito atlas-shop.example, su PrestaShop 9. L'indirizzo dell'API resta lo stesso (`https://www.atlas-shop.example/api`), come la chiave e il formato delle risposte: da parte vostra non serve cambiare nulla.
> Due cose da sapere:
> 1. durante la pubblicazione il sito resterà fermo per poco tempo, e in quel momento le chiamate all'API potrebbero fallire. Se una chiamata va in errore, basta ripeterla;
> 2. il connettore verrà reinstallato. Contiamo di riusare l'autorizzazione attuale.
> Dopo la pubblicazione vi chiederemo di controllare che gli ordini arrivino.

**Da te**
1. Manda il messaggio a chi gestisce il gestionale.

Esito: Messaggio generico pronto"""),
    )

    @After fun night() { V3.day = false }

    @androidx.compose.runtime.Composable
    private fun shot(entries: List<TranscriptEntry> = turn, day: Boolean = false, note: String? = null) {
        val s = st.sessions.first { it.question == null }.let { if (note == null) it else it.copy(toolNote = note) }
        CmPhoneTheme(still = true, day = day) { SessionSheet(s, st.ts, emptyList(), 120, none, feed = ChatFeed.merge(entries, emptyList())) }
    }

    @Test fun turn() = paparazzi.snapshot { shot() }
    @Test fun turnDay() = paparazzi.snapshot { shot(day = true) }
    @Test fun working() = paparazzi.snapshot { shot(turn + working) }
    // app-richiesta-in-vista-22-12: la richiesta aperta sopra il campo mentre la sessione lavora; la scheda di un ok, di giorno.
    @androidx.compose.runtime.Composable
    private fun asking(items: List<it.pixelbox.cmwatch.rules.InVista.Item>, day: Boolean = false) {
        val s = st.sessions.first { it.question == null }
        CmPhoneTheme(still = true, day = day) { SessionSheet(s, st.ts, emptyList(), 120, none, feed = ChatFeed.merge(turn + working, emptyList()), inVista = items) }
    }
    private val fingerprint = it.pixelbox.cmwatch.rules.InVista.Item(it.pixelbox.cmwatch.rules.InVista.Kind.NEEDS_YOU, "Metti ora l'impronta sul Pixel: Google la chiede per l'accesso ad Ads Widget", st.ts - 60, st.ts + 1740, null, it.pixelbox.cmwatch.rules.AttentionQueue.Done("needs_you", "ads-widget"))
    private val okCard = it.pixelbox.cmwatch.rules.InVista.Item(it.pixelbox.cmwatch.rules.InVista.Kind.OK, "Deploy della 2.8.1", st.ts - 600, null, "w0000000000", null)
    private fun phone() = paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"))
    @Test fun inVista() { phone(); paparazzi.snapshot { asking(listOf(fingerprint, okCard)) } }
    @Test fun inVistaDay() { phone(); paparazzi.snapshot { asking(listOf(fingerprint), day = true) } }
    @Test fun inVistaOkDay() { phone(); paparazzi.snapshot { asking(listOf(okCard), day = true) } }
    // Contratto 1.181: il permesso che si blocca da solo, col conto; e il dialogo che il relay non riconosce, senza tasti.
    @androidx.compose.runtime.Composable
    private fun asked(day: Boolean, change: (it.pixelbox.cmwatch.contract.Question) -> it.pixelbox.cmwatch.contract.Question) {
        val s = st.sessions.first { it.question != null }
        androidx.compose.runtime.CompositionLocalProvider(it.pixelbox.cmwatch.mobile.ui.LocalEpoch provides { st.ts }) {
            CmPhoneTheme(still = true, day = day) { SessionSheet(s.copy(question = change(s.question!!)), st.ts, emptyList(), 120, none, feed = ChatFeed.merge(turn, emptyList())) }
        }
    }
    @Test fun inVistaDomandaScade() { phone(); paparazzi.snapshot { asked(false) { it.copy(expiresAt = st.ts + 83, urgent = true) } } }
    @Test fun inVistaDomandaIlleggibileDay() { phone(); paparazzi.snapshot { asked(true) { it.copy(unreadable = true, options = emptyList(), what = null, body = null, text = "La sessione aspetta una risposta, ma il dialogo non si riconosce: rispondi al PC") } } }
    // app-passi-leggibili-22-12: le descrizioni si leggono intere, a capo; comandi, percorsi e nome dello strumento stanno indietro.
    private val steps = listOf(
        TranscriptEntry("p0", "user", text = "Controlla i rimborsi parziali e aggiorna la guida", at = t, origin = "phone"),
        TranscriptEntry("p1", "tool", text = "npm run test:refunds -- --seed 23", at = t + 5, tool = "Bash", note = "Rifà la prova dei rimborsi con lo stesso ordine che ieri perdeva un centesimo"),
        TranscriptEntry("p2", "tool", text = "/home/dev/payments-api/src/refunds/partial.ts", at = t + 10, tool = "Read"),
        TranscriptEntry("p3", "assistant", text = "I tre ordini reggono, compreso il 23 che cadeva. Manca la prova su staging; intanto aggiorno la guida.", at = t + 20),
        TranscriptEntry("p4", "tool", text = "grep -rn rimborso docs/", at = t + 30, tool = "Bash", note = "Cerca nei documenti i punti che parlano del rimborso a rate"),
        TranscriptEntry("p5", "tool", text = "git log --oneline -5 -- docs/refunds.md", at = t + 40, tool = "Bash"),
        TranscriptEntry("p6", "tool", text = "npm run test:staging", at = t + 50, tool = "Bash", note = "Prova su staging"),
    )
    @Test fun passi() { phone(); paparazzi.snapshot { shot(steps) } }
    @Test fun passiDay() { phone(); paparazzi.snapshot { shot(steps, day = true) } }
    // app-riga-viva-ripetuta-24-12: la riga in fondo dice lo stesso dell'ultimo passo, che si vede: restano l'icona e il tempo.
    @Test fun passoVisto() { phone(); paparazzi.snapshot { shot(steps, note = "Prova su staging") } }
    @Test fun passoVistoDay() { phone(); paparazzi.snapshot { shot(steps, day = true, note = "Prova su staging") } }
    // app-parole-pensiero-25-12: senza un passo la riga dice una parola scherzosa, minuscola e coi puntini.
    @androidx.compose.runtime.Composable
    private fun thinking(day: Boolean = false) {
        val s = st.sessions.first { it.question == null }.copy(tool = null, toolNote = null, turnStarted = st.ts - 81)
        CmPhoneTheme(still = true, day = day) { SessionSheet(s, st.ts, emptyList(), 120, none, feed = ChatFeed.merge(steps, emptyList())) }
    }
    @Test fun pensa() { phone(); paparazzi.snapshot { thinking() } }
    @Test fun pensaDay() { phone(); paparazzi.snapshot { thinking(day = true) } }
    @Test fun quote() = paparazzi.snapshot { shot(quoted) }
    @Test fun quoteDay() = paparazzi.snapshot { shot(quoted, day = true) }
    @Test fun turn320Font13() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = (320 * 2.75).toInt(), fontScale = 1.3f, screenHeight = 7000))
        paparazzi.snapshot { shot() }
    }
    // Nella colonna larga del tablet.
    @Test fun tablet() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = 1640, screenHeight = 3400, density = com.android.resources.Density.XHIGH))
        paparazzi.snapshot { shot() }
    }
    @Test fun tabletDay() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it", screenWidth = 1640, screenHeight = 3400, density = com.android.resources.Density.XHIGH))
        paparazzi.snapshot { shot(day = true) }
    }
}
