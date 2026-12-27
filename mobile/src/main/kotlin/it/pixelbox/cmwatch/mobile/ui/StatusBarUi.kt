package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Difference
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.QuotaAccount
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.IconRowRules
import it.pixelbox.cmwatch.rules.SessionTabs
import it.pixelbox.cmwatch.rules.StatusBar

/**
 * Le schede della capsula, nell'ordine: Per te, Risultati, Modifiche e, dalla proposta E di app-header-altre-sessioni-02-12 (Franz 02/12
 * 23:28, «ok finestre sovrapposte»), le altre sessioni, col numero in ambra di quelle che ti aspettano.
 */
private val LEFT = listOf(SessionTabs.Key.PERTE, SessionTabs.Key.RISULTATI, SessionTabs.Key.MODIFICHE, SessionTabs.Key.ALTRE)

/**
 * La barra della sessione (app-barra-ibrida-28-11, H1 di dalla-master/barra-ibrida-28-11.html, al posto della barra C sottile; le regole in
 * [StatusBar], le stesse di web/src/lib/StatusBar.svelte): sotto il titolo della sessione, e nel foglio aperto della master al posto
 * dell'ultimo esito, la capsula della riga di icone di prima ([IconRow], alta 50 con la pillola elastica del Rubber dock e il nome sulla
 * scheda aperta) con Per te, Risultati e Modifiche e i loro numeri: un tocco fa scendere la loro tendina, un altro sull'aperta la richiude.
 * Nella stessa capsula, dopo un separatore, lo stato: modello · effort, la quota delle 5 ore (un orologio e «5h 11%», quanto è usato, al
 * posto della batteria: «non mi piace la batteria, oltre che non capisco cosa rappresenti», Franz) e l'anellino del contesto: un tocco
 * apre Dettagli. Con poco spazio lo stato si riduce a passi ([StatusBar.step], con le schede a riposo col nome più lungo aperto e la scala
 * del testo di sistema); le icone coi numeri restano. La riga: 6 dp sopra, la capsula da 50, 8 sotto e la riga sottile; la testata della
 * sessione a 360 dp è alta circa 108. Alt+1…5 ed Esc li tiene chi la ospita (SessionSheet). [more]: il ⋮ quando la pagina non ne ha uno.
 * app-barra-larga-28-11 (Franz 28/11 19:43, «la barra delle notifiche facciamola sempre width 100% con allineamento icone a sinistra e
 * stato a destra»): la capsula è sempre larga quanto la riga meno i margini, le schede a sinistra, lo stato a destra e lo spazio libero in
 * mezzo; capsula, pillola, molle, passi e tocchi come prima. Nelle sessioni i margini restano 12, come il campo.
 * app-testata-spazi-28-11 (Franz 28/11 20:02): nel foglio della master ([sheet]) la barra sta 12 sotto il titolo (MasterSheet.LIFT_DP) e i
 * margini sono 16 ([StatusBar.SHEET_PAD]), allineati al glifo del titolo.
 * app-barra-leggibile-28-11 (Franz 28/11 21:54, «un po' troppo scuro e difficile da leggere, in particolare nello stato. Meglio anche un po'
 * più grande») e app-barra-senza-capsula-28-11 (Franz 22:04, «ok con riga», variante C di dalla-master/barra-senza-capsula.html): niente
 * capsula, la riga alta 44 ([StatusBar.ROW_H]) sul fondo della pagina o del foglio con la linea sottile sotto, la pillola della scheda aperta
 * unica forma piena. La prima icona sul margine del titolo (la scheda comincia [StatusBar.TAB_PAD] prima), il testo dello stato finisce sul
 * margine (il tocco va [StatusBar.END] oltre). Prova 1486, a metà strada: stato a 14 e 13 sp, icone da 22, numeri e glifi da 14, i grigi
 * ([StatusBar.TEXT_MIX], [StatusBar.ICON_MIX], [StatusBar.GLYPH_MIX]); prima i numeri, poi i nomi, poi il modello: il nome della scheda aperta si apre solo se ci sta
 * ([StatusBar.nameRoom]).
 */
@Composable
internal fun StatusBarRow(
    counts: SessionTabs.Counts, active: SessionTabs.Key, onPick: (String) -> Unit,
    model: String?, effort: String?, quota: QuotaAccount?, ctx: Int?, bg: Color, more: (@Composable () -> Unit)? = null,
    sheet: Boolean = false,
) {
    val hand = ImageVector.vectorResource(R.drawable.ic_hand)
    val windows = ImageVector.vectorResource(R.drawable.ic_windows)
    // app-lavori-per-aree-27-12: col PC che ha `works` l'occhio dei Risultati diventa la lista dei Lavori, stesso posto e stesso numero.
    val works = LocalLavori.current?.on == true
    val scale = LocalDensity.current.fontScale
    val used = StatusBar.used(quota?.h5)
    val labels = mapOf(
        SessionTabs.Key.PERTE to stringResource(R.string.fy_title),
        SessionTabs.Key.RISULTATI to stringResource(if (works) R.string.works else R.string.watch_results),
        SessionTabs.Key.MODIFICHE to stringResource(R.string.changes_title),
        SessionTabs.Key.ALTRE to stringResource(R.string.box_others),
    )
    val icons = mapOf(SessionTabs.Key.PERTE to hand, SessionTabs.Key.RISULTATI to (if (works) ImageVector.vectorResource(R.drawable.ic_works) else Icons.Outlined.Visibility), SessionTabs.Key.MODIFICHE to Icons.Outlined.Difference, SessionTabs.Key.ALTRE to windows)
    val tabs = LEFT.filter { k -> SessionTabs.shown(k, counts, active) }
        .map { k -> IconTab(k.id, icons.getValue(k), labels.getValue(k), count = SessionTabs.count(k, counts), tone = SessionTabs.tone(k, counts)) }
    val stateDesc = listOfNotNull(
        listOfNotNull(model, effort).joinToString(" · ").takeIf { x -> x.isNotEmpty() },
        used?.let { n -> stringResource(R.string.bar_quota_used, n) },
        ctx?.let { n -> stringResource(R.string.bar_ctx, n) },
    ).joinToString(", ") + ". " + stringResource(R.string.bar_open_details)
    val pad = if (sheet) StatusBar.SHEET_PAD else StatusBar.ROW_PAD
    Column(Modifier.fillMaxWidth().background(bg).testTag("barra-stato")) {
        Row(Modifier.fillMaxWidth().height(StatusBar.ROW_H.dp), verticalAlignment = Alignment.CenterVertically) {
            BoxWithConstraints(
                Modifier.weight(1f).padding(start = (pad - StatusBar.TAB_PAD).dp, end = (pad - StatusBar.END).dp), contentAlignment = Alignment.Center,
            ) {
                val tight = IconRowRules.tight(maxWidth.value)
                val rest = iconRowRest(tabs, tight)
                val parts = StatusBar.Parts(model, effort, used, ctx)
                val row = maxWidth.value + (pad - StatusBar.TAB_PAD) + (pad - StatusBar.END)
                val step = StatusBar.step(row, rest.closed, parts, scale, pad, rest.name)
                val room = StatusBar.nameRoom(row, rest.closed, parts, step, scale, pad)
                IconRow(tabs, active.id, onPick, keys = false, wide = true, nameRoom = room, trailing = {
                    BarState(step, model, effort, used, quota?.stale == true, ctx, on = active == SessionTabs.Key.DETTAGLI, desc = stateDesc) {
                        onPick(SessionTabs.Key.DETTAGLI.id)
                    }
                })
            }
            more?.invoke()
        }
        HorizontalDivider(color = V3.Line)
    }
}

/** app-barra-leggibile-28-11: un colore della barra spinto verso il testo principale V3.Tx di [t], in sRGB come color-mix sul web. */
internal fun barMix(c: Color, t: Float): Color = Color(StatusBar.mix(c.toArgb(), V3.Tx.toArgb(), t))

/** L'ambra e il rosso sono i token (prova 1486: oltre 4,5:1 sul foglio e sulla pagina); il grigio non ha colore suo (null). */
private fun stateTone(t: StatusBar.Tone): Color? = when (t) {
    StatusBar.Tone.ALERT -> V3.Red
    StatusBar.Tone.WARN -> V3.Wait
    StatusBar.Tone.NEUTRAL -> null
}

/**
 * Lo stato al passo [step], in fondo a destra: modello · effort, l'orologio con la quota usata, l'anellino del contesto; un tocco apre
 * Dettagli. app-barra-senza-capsula-28-11: niente separatore; il tocco alto 40 come le schede, 6 prima e 6 in fondo ([StatusBar.SEP],
 * [StatusBar.END]), e aperto ([on]) prende il fondo della pillola. Il testo in Tx, i glifi Tx al 55 % col grigio, l'ambra e il rosso
 * spinti verso Tx.
 */
@Composable
private fun BarState(step: StatusBar.Step, model: String?, effort: String?, used: Int?, stale: Boolean, ctx: Int?, on: Boolean, desc: String, onClick: () -> Unit) {
    val small = step != StatusBar.Step.FULL && step != StatusBar.Step.NO_EFFORT
    val fs = if (small) StatusBar.TEXT_SMALL else StatusBar.TEXT
    val style = TextStyle(fontFamily = V3.Mono, fontWeight = FontWeight.Medium, fontSize = fs.sp, lineHeight = (fs + 2f).sp)
    val text = StatusBar.modelText(model, effort, step)
    val pcts = step != StatusBar.Step.NO_PCT
    val glyph = barMix(V3.Tx2, StatusBar.GLYPH_MIX)
    // Prova 1486: il testo Tx al 50 % col grigio; aperto Tx.
    val ink = if (on) V3.Tx else barMix(V3.Tx2, StatusBar.TEXT_MIX)
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.height(40.dp).clip(shape)
            .then(if (on) Modifier.background(V3.S3).border(1.dp, V3.Tx.copy(alpha = 0.12f), shape) else Modifier)
            .selectable(selected = on, role = Role.Tab, onClick = onClick).handCursor()
            .semantics(mergeDescendants = true) { contentDescription = desc }
            .padding(start = StatusBar.SEP.dp, end = StatusBar.END.dp).testTag("barra-dettagli"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((if (small) StatusBar.ITEM_GAP_SMALL else StatusBar.ITEM_GAP).dp),
    ) {
        if (text.isNotEmpty()) Text(text, style = style.copy(color = ink), maxLines = 1, softWrap = false)
        used?.let { n ->
            val c = stateTone(StatusBar.quotaTone(n))
            Row(Modifier.alpha(if (stale) 0.55f else 1f).testTag("barra-quota"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(StatusBar.GLYPH_GAP.dp)) {
                Icon(Icons.Rounded.Schedule, null, tint = c ?: glyph, modifier = Modifier.size(StatusBar.GLYPH.dp))
                if (pcts) Text(StatusBar.quotaText(n), style = style.copy(color = c ?: ink), maxLines = 1, softWrap = false)
            }
        }
        ctx?.let { n ->
            val c = stateTone(StatusBar.ringTone(n))
            Row(Modifier.testTag("barra-contesto"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(StatusBar.GLYPH_GAP.dp)) {
                Ring(n, c ?: glyph)
                if (pcts) Text("$n%", style = style.copy(color = c ?: ink), maxLines = 1, softWrap = false)
            }
        }
    }
}

/**
 * L'anellino del contesto da [StatusBar.GLYPH] dp: il binario e l'arco. app-barra-senza-capsula-28-11: il binario S3 spinto verso Tx2 di
 * [StatusBar.TRACK_MIX] (#3D3D3D di notte, come la variante C), che sul foglio senza capsula si vede.
 */
@Composable
private fun Ring(pct: Int, color: Color) {
    val track = Color(StatusBar.mix(V3.S3.toArgb(), V3.Tx2.toArgb(), StatusBar.TRACK_MIX))
    Canvas(Modifier.size(StatusBar.GLYPH.dp)) {
        val w = 2.2.dp.toPx()
        val inset = w / 2f + 0.3.dp.toPx()
        val corner = Offset(inset, inset)
        val box = Size(size.width - 2f * inset, size.height - 2f * inset)
        drawArc(track, -90f, 360f, false, topLeft = corner, size = box, style = Stroke(w))
        if (pct > 0) drawArc(color, -90f, 360f * pct.coerceIn(0, 100) / 100f, false, topLeft = corner, size = box, style = Stroke(w))
    }
}
