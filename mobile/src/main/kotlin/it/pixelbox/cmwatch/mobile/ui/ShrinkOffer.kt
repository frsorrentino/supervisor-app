package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.mobile.R

/**
 * app-file-originali-02-12 (Franz 02/12 19:06, «L'app deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli, ma
 * non puoi ridurli all'insaputa dell'utente o senza che lo voglia lui»): un'immagine allegata pesa più del limite del relay (ShareLimits,
 * SHRINK_OFFER). Il pannello lo dice col nome, il peso e il limite, e chiede: «Manda ridotta» (il velo ambra dei Tasti B) la riduce a 1600 px
 * in JPEG e la manda, «Non mandarla» (tonale) la lascia. Senza una delle due l'immagine non parte, né originale né ridotta.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ShrinkOfferSheet(name: String, size: String, limit: String, incoming: Boolean = false, answer: (Boolean) -> Unit) {
    // Chiuso il foglio senza scegliere è un no: l'immagine non parte.
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = { answer(false) }, containerColor = Cm.surface) {
        ShrinkOfferContent(name, size, limit, onShrink = { answer(true) }, onCancel = { answer(false) }, incoming = incoming)
    }
}

/**
 * [incoming] (app-file-originali-ricevuti-02-12, contratto 1.171): un'immagine che una sessione manda e che supera il limite per arrivare
 * intera; «Ricevila ridotta» la chiede ridotta al PC, «Non ora» la lascia. Gli stessi tasti e la stessa forma dell'invio.
 */
@Composable
fun ShrinkOfferContent(name: String, size: String, limit: String, onShrink: () -> Unit, onCancel: () -> Unit, incoming: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp).testTag("proposta-riduzione"), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.Image, null, tint = V3.Wait, modifier = Modifier.padding(top = 2.dp).size(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(if (incoming) R.string.fit_offer_title else R.string.shrink_offer_title), style = MaterialTheme.typography.titleMedium, color = V3.Tx)
                Text(stringResource(if (incoming) R.string.fit_offer_text else R.string.shrink_offer_text, name, size, limit), style = MaterialTheme.typography.bodyMedium, color = V3.Tx2)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            V3Pill(stringResource(if (incoming) R.string.fit_offer_no else R.string.shrink_offer_no)) { onCancel() }
            V3Pill(stringResource(if (incoming) R.string.fit_offer_yes else R.string.shrink_offer_yes), filled = true) { onShrink() }
        }
    }
}
