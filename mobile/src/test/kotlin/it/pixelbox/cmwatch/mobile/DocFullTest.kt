package it.pixelbox.cmwatch.mobile

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import it.pixelbox.cmwatch.mobile.ui.CmPhoneTheme
import it.pixelbox.cmwatch.mobile.ui.DocFullBody
import it.pixelbox.cmwatch.mobile.ui.LocalBlocksOf
import it.pixelbox.cmwatch.mobile.ui.LocalSpeakFrom
import it.pixelbox.cmwatch.mobile.ui.LocalSpeakText
import it.pixelbox.cmwatch.mobile.ui.LocalSpeaking
import it.pixelbox.cmwatch.mobile.ui.LocalSpeakingBlock
import it.pixelbox.cmwatch.rules.MediaPreview
import org.junit.Rule
import org.junit.Test

/**
 * app-documenti-espandi-12-12 (Franz 12/12 07:50: il piano .md in chat «viene visualizzato tagliato e non ho modo di leggerlo tutto»):
 * «Espandi» apre il documento intero a tutto schermo. Il markdown è reso come le risposte, con titoli, salti, elenchi, tabella e codice;
 * un .txt resta a caratteri fissi.
 */
class DocFullTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(locale = "it"), theme = "android:Theme.Material.NoActionBar")

    private val plan = """
        Preferiti per aprire in fretta le sessioni, anche a gruppi.

        ## Vincoli globali

        - Account personale di Franz (scelta B, 11/12 21:54).
        - Il limite è la cartella con le sue sottocartelle.
          - Lo fa rispettare il PC, non basta nasconderlo.
        1. Invito valido 10 minuti e per un solo uso.

        ## Interfacce

        | Op | Campi | Chi |
        |---|---|---|
        | fav_add | arg, group | telefono |
        | fav_remove | arg | telefono |

        ```
        supervisor fav list --json
        ```

        ## Fatto quando

        I test passano e la release è installata.
    """.trimIndent()

    @Test fun markdownIsRenderedWhole() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { DocFullBody(plan, "2026-12-11-app-antonietta-piano.md", MediaPreview.TextView.MARKDOWN) {} }
    }

    @Test fun plainTextStaysMonospaced() = paparazzi.snapshot {
        CmPhoneTheme(still = true) { DocFullBody("riga 1\nriga 2\n    rientrata\nriga 4", "relay.log", MediaPreview.TextView.PLAIN) {} }
    }

    // app-documenti-play-12-12 (Franz 12/12 09:31: «espandi ok ma serve tasto play»): con la voce, il ▶ in testata accanto alla ×.
    @Test fun playBesideTheClose() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            androidx.compose.runtime.CompositionLocalProvider(LocalSpeakText provides {}) { DocFullBody(plan, "2026-12-11-app-antonietta-piano.md", MediaPreview.TextView.MARKDOWN) {} }
        }
    }

    // app-documenti-play-12-12 (Franz 12/12 09:40): durante la lettura i paragrafi della voce, il terzo in evidenza, toccabili.
    @Test fun paragraphsWhileReading() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            val blocks = { t: String -> it.pixelbox.cmwatch.rules.AnswerText.blocks(it.pixelbox.cmwatch.rules.MarkdownTable.spoken(t)) }
            androidx.compose.runtime.CompositionLocalProvider(
                LocalSpeakText provides {}, LocalSpeaking provides plan, LocalBlocksOf provides blocks, LocalSpeakingBlock provides 2, LocalSpeakFrom provides { _, _ -> },
            ) { DocFullBody(plan, "2026-12-11-app-antonietta-piano.md", MediaPreview.TextView.MARKDOWN) {} }
        }
    }
}
