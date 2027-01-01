package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.SessionBottom

// In basso nella sessione (app-posizioni-sistema-27-11 gruppo 3, app-posizioni-basso-27-11: in alto si consulta, in basso si scrive), come
// RigaAzioni.svelte e l'anellino di Composer.svelte sul web; misure e colori del mockup dalla-master/posizioni-2026-11-27/pagina/m/a-regia.html.
// Le regole in SessionBottom.

/** Un'azione della riga sopra il campo: il testo, se sblocca un lavoro fermo (contratto 1.38), se è vecchia (ripetuta in tre risposte). */
/** `terminal`: il suggerito del terminale (app-posizioni-sistema-27-11 gruppo 4, nel foglio della master), col segno del prompt. */
/** `wid`: la scheda dell'azione (app-prossimi-scheda-01-01): il tocco la apre, non va nel campo, non si accoda e non si toglie a mano. */
internal data class AzioneChip(val text: String, val blocking: Boolean = false, val old: Boolean = false, val terminal: Boolean = false, val wid: String? = null)

/**
 * La riga delle Azioni sopra il campo: i Prossimi della sessione in chip da 32 dp su una riga che scorre di lato, 6 dp fra l'uno e l'altro.
 * C'è a campo vuoto o con un'azione già toccata nel campo ([SessionBottom.rowShown]). Il tocco porta l'azione nel campo, e le altre si
 * accodano con «e poi» (app-prossimi-concatenabili-01-12, Franz 01/12: «ora i tasti per i suggerimenti non si possono più concatenare»);
 * quella già nel campo ([picked]) resta al suo posto con la spunta e non si tocca di nuovo. Tenuta premuta un'azione si toglie, e le tolte
 * non tornano. Quelle che sbloccano un lavoro fermo hanno il lucchetto al posto del fulmine; le vecchie stanno in fondo, attenuate. Dal 70 %
 * di contesto il primo chip, ambra, è «Contesto 72% · Handoff» e fa l'handoff di prima.
 */
@Composable
internal fun AzioniRow(
    actions: List<AzioneChip>, ctxPct: Int?, onPick: (String) -> Unit, onHandoff: () -> Unit, onDismiss: ((String) -> Unit)?, modifier: Modifier = Modifier,
    picked: Set<String> = emptySet(), onCard: (String) -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().testTag("azioni").horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ctxPct != null) AzioneChipView(stringResource(R.string.ctx_chip, ctxPct), Icons.Outlined.Layers, onClick = onHandoff, amber = true, tag = "azioni-contesto")
        actions.forEach { a ->
            AzioneChipView(
                a.text, if (a.terminal) Icons.Outlined.Terminal else if (a.blocking) Icons.Outlined.Lock else Icons.Outlined.Bolt, onClick = { a.wid?.let(onCard) ?: onPick(a.text) }, faded = a.old,
                desc = if (a.blocking) stringResource(R.string.steps_unblock) else null,
                onLongClick = onDismiss?.takeIf { !a.terminal && a.wid == null }?.let { d -> { d(a.text) } }, inField = a.wid == null && a.text in picked,
            )
        }
    }
}

/**
 * Un chip della riga: icona da 16 e testo su una riga sola; ambra il chip del contesto, attenuate le azioni vecchie. [inField]
 * (app-prossimi-concatenabili-01-12): l'azione è già nel campo, e il chip resta al suo posto vuoto dentro col solo bordo, il testo attenuato
 * e la spunta verde che si disegna ([DrawnCheck], come le conferme); non si tocca di nuovo. Come `.chip.in` di RigaAzioni.svelte.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AzioneChipView(
    text: String, icon: ImageVector, onClick: () -> Unit, amber: Boolean = false, faded: Boolean = false, desc: String? = null, tag: String? = null,
    onLongClick: (() -> Unit)? = null, inField: Boolean = false,
) {
    val fill = when {
        amber -> V3.Wait.copy(alpha = 0.12f).compositeOver(V3.S2)
        inField -> Color.Transparent
        else -> V3.S2
    }
    val line = if (amber) V3.Wait.copy(alpha = 0.5f) else V3.Line
    val ink = when {
        amber -> V3.Wait
        faded || inField -> V3.Tx2
        else -> V3.Tx
    }
    val inFieldDesc = stringResource(R.string.chip_in_field)
    Row(
        Modifier.height(32.dp).clip(CircleShape).background(fill).border(1.dp, line, CircleShape).then(if (inField) Modifier else Modifier.handCursor())
            .combinedClickable(enabled = !inField, role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .then(if (inField) Modifier.semantics { stateDescription = inFieldDesc } else Modifier)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (inField) DrawnCheck(size = 16.dp)
        else Icon(icon, desc, tint = if (amber) V3.Wait else V3.Tx2, modifier = Modifier.size(16.dp))
        Text(text, style = ChipText.copy(color = ink), maxLines = 1, softWrap = false)
    }
}

private val ChipText get() = TextStyle(fontFamily = V3.Sans, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, lineHeight = 16.sp)
