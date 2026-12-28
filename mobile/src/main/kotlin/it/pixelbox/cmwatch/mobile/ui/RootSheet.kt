package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.RootRequest
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.RootCard

/**
 * app-root-approva-07-12 (Franz 07/12 22:33, mockup docs/mockup/2026-12-07-root approvato l'08/12 alle 07:06): il foglio «Comando di
 * root», gemello di RootSheet.svelte. Il comando intero, la sessione e il motivo; per un comando fuori dall'elenco consueto il riquadro
 * rosso e «Ho letto il comando intero», che sblocca il tasto. Si tiene premuto l'ambra, poi l'impronta (BiometricPrompt) firma D
 * ricalcolato dall'argv mostrato; dopo la firma lo stesso foglio segue la scheda fino all'esito: i passi, l'uscita, le ultime righe.
 */
internal enum class RootFase { CHIEDI, FIRMO, MANDATA }

private val H2 get() = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 25.sp, color = V3.Tx)
private val Body get() = TextStyle(fontFamily = V3.Sans, fontSize = 16.sp, lineHeight = 22.7.sp, color = V3.Tx)
private val Small get() = TextStyle(fontFamily = V3.Sans, fontSize = 14.sp, lineHeight = 19.sp, color = V3.Tx2)
private val Label get() = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 0.26.sp, color = V3.Tx2)
private val Mono get() = TextStyle(fontFamily = V3.Mono, fontSize = 14.sp, lineHeight = 21.7.sp, color = V3.Tx)
private val Hint get() = TextStyle(fontFamily = V3.Sans, fontSize = 13.5.sp, lineHeight = 18.sp, color = V3.Tx2, textAlign = TextAlign.Center)

private fun hm(s: Long, sec: Boolean = false): String =
    java.time.format.DateTimeFormatter.ofPattern(if (sec) "HH:mm:ss" else "HH:mm").format(java.time.Instant.ofEpochSecond(s).atZone(java.time.ZoneId.systemDefault()))

@Composable
internal fun RootStateText(e: RootCard.Esito): String = stringResource(
    when (e) {
        RootCard.Esito.ATTESA -> R.string.root_state_attesa
        RootCard.Esito.IN_CORSO -> R.string.root_state_in_corso
        RootCard.Esito.OK -> R.string.root_state_ok
        RootCard.Esito.KO -> R.string.root_state_ko
        RootCard.Esito.SCADUTA -> R.string.root_state_scaduta
        RootCard.Esito.RIFIUTATA -> R.string.root_state_rifiutata
        RootCard.Esito.ANNULLATA -> R.string.root_state_annullata
        RootCard.Esito.FIRMA_NON_VALIDA -> R.string.root_state_firma_non_valida
        RootCard.Esito.SCONOSCIUTA -> R.string.root_state_sconosciuta
    },
)

/** Il testo di un rifiuto dal `codice` del risultato; un codice nuovo mostra il testo del relay, nessuna risposta lo dice. */
internal fun rootWhy(c: android.content.Context, codice: String?, testo: String?): String = when (RootCard.motivoRifiuto(codice)) {
    RootCard.Rifiuto.SCADUTA -> c.getString(R.string.root_why_scaduta)
    RootCard.Rifiuto.GIA_USATA -> c.getString(R.string.root_why_gia_usata)
    RootCard.Rifiuto.FIRMA_NON_VALIDA -> c.getString(R.string.root_why_firma_non_valida)
    RootCard.Rifiuto.NON_REGISTRATO -> c.getString(R.string.root_why_non_registrato)
    RootCard.Rifiuto.SCONOSCIUTA -> c.getString(R.string.root_why_sconosciuta)
    RootCard.Rifiuto.NON_INSTALLATO -> c.getString(R.string.root_why_non_installato)
    RootCard.Rifiuto.REGISTRAZIONE_CHIUSA -> c.getString(R.string.root_why_registrazione_chiusa)
    RootCard.Rifiuto.ALTRO -> testo ?: c.getString(R.string.root_why_no_answer)
}

@Composable
private fun Ic(v: ImageVector, tint: Color, size: Int = 20) = Icon(v, null, Modifier.size(size.dp), tint = tint)

/**
 * Il corpo del foglio, senza stato: [fase] e [errore] li tiene chi lo ospita (per le foto, fermi). [pin] ferma il pieno del tasto.
 */
@Composable
internal fun RootSheetBody(
    r: RootRequest, now: Long, fase: RootFase, errore: String?, letto: Boolean, onLetto: (Boolean) -> Unit,
    onApprova: () -> Unit, onRifiuta: () -> Unit, onClose: () -> Unit, pin: Float? = null,
    // app-root-dispositivo-28-12: dove non si approva il foglio è in sola lettura; senza un dispositivo abilitato porta alla registrazione.
    dove: RootCard.Dove = RootCard.Dove.Qui, onRegistra: () -> Unit = {},
) {
    val e = RootCard.esito(r)
    val inAttesa = e == RootCard.Esito.ATTESA && r.scade > now
    val fuori = !(r.consueto && r.fuoriElenco == null)
    val clip = LocalClipboardManager.current
    var copiato by remember { mutableStateOf(false) }
    var tutta by rememberSaveable(r.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, bottom = 22.dp).testTag("root-sheet")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val ok = e == RootCard.Esito.OK || e == RootCard.Esito.IN_CORSO
            Ic(if (inAttesa) Icons.Outlined.GppMaybe else if (ok) Icons.Outlined.VerifiedUser else Icons.Outlined.GppMaybe, if (inAttesa) V3.Wait else if (ok) V3.Good else V3.Red, 24)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.root_title), style = H2, modifier = Modifier.weight(1f))
            when {
                inAttesa -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Ic(Icons.Outlined.Timer, V3.Tx2, 17); Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.root_left, RootCard.minutiRestanti(r, now)), style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = V3.Tx2, fontFeatureSettings = "tnum"))
                }
                e == RootCard.Esito.OK || e == RootCard.Esito.KO -> Pill(stringResource(R.string.root_exit, r.exit ?: 0), if (e == RootCard.Esito.OK) V3.Good else V3.Red)
                e != RootCard.Esito.ATTESA -> Pill(RootStateText(e), if (e == RootCard.Esito.IN_CORSO) V3.Good else V3.Red)
                else -> Pill(RootStateText(RootCard.Esito.SCADUTA), V3.Red)
            }
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.background(V3.S3, CircleShape).padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(V3.Busy, CircleShape)); Spacer(Modifier.width(6.dp))
                Text(r.sessione, style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = V3.Tx))
            }
            Spacer(Modifier.width(8.dp))
            Text(r.firmata?.let { stringResource(R.string.root_approved_at, hm(it)) } ?: stringResource(R.string.root_asks, hm(r.creata)), style = Small)
        }
        if (r.motivo.isNotBlank()) Text(r.motivo, style = Body, modifier = Modifier.padding(top = 10.dp))
        Row(Modifier.padding(top = 16.dp, bottom = 6.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.root_whole), style = Label, modifier = Modifier.weight(1f))
            Row(Modifier.heightIn(min = 32.dp).clickable { clip.setText(AnnotatedString(r.comandoTesto)); copiato = true }.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic(Icons.Outlined.ContentCopy, V3.Tx2, 16); Spacer(Modifier.width(4.dp))
                Text(stringResource(if (copiato) R.string.root_copied else R.string.root_copy), style = Label.copy(fontWeight = FontWeight.Medium))
            }
        }
        // Il comando intero, mai tagliato: va a capo dove serve e scorre se è lunghissimo.
        SelectionContainer {
            Text(
                buildAnnotatedString { withStyle(SpanStyle(color = V3.Tx3)) { append("# ") }; append(r.comandoTesto) }, style = Mono,
                modifier = Modifier.fillMaxWidth().heightIn(max = 210.dp).background(V3.Bg, RoundedCornerShape(12.dp)).border(1.dp, V3.Line, RoundedCornerShape(12.dp))
                    .verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp).testTag("root-cmd"),
            )
        }
        if (inAttesa) {
            if (fuori) {
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().background(V3.RedFill, RoundedCornerShape(12.dp)).border(1.dp, V3.Red.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row { Ic(Icons.Outlined.ErrorOutline, V3.Red); Spacer(Modifier.width(8.dp))
                        Text(buildAnnotatedString {
                            withStyle(SpanStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)) { append(stringResource(R.string.root_outside)) }
                            append(" "); append(r.fuoriElenco.orEmpty()); append(" "); append(stringResource(R.string.root_outside_tail))
                        }, style = Body.copy(fontSize = 14.5.sp, lineHeight = 20.sp)) }
                    if (dove == RootCard.Dove.Qui) Box(Modifier.padding(top = 10.dp).fillMaxWidth().background(V3.Red.copy(alpha = 0.25f)).heightIn(min = 1.dp, max = 1.dp))
                    if (dove == RootCard.Dove.Qui) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Switch) { onLetto(!letto) }.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.root_read_all), style = Body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), modifier = Modifier.weight(1f))
                        // Franz, 19/12: spento era nero su nero (i grigi di default del tema scuro). Spento: bordo e pallino grigio chiaro;
                        // acceso: ambra con la spunta nel pallino, così lo stato si legge anche senza colore.
                        Switch(
                            letto, onLetto, Modifier.testTag("root-letto"),
                            thumbContent = if (letto) { { Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize), tint = V3.Wait) } } else null,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = V3.Wait, checkedThumbColor = V3.Bg, checkedBorderColor = V3.Wait,
                                uncheckedTrackColor = V3.S3, uncheckedThumbColor = V3.Tx2, uncheckedBorderColor = V3.Tx2,
                            ),
                        )
                    }
                }
            } else Note(Icons.Rounded.CheckCircle, V3.Good, stringResource(R.string.root_usual))
            r.avviso?.let { Note(Icons.Outlined.ErrorOutline, V3.Wait, it) }
            if (dove != RootCard.Dove.Qui) {
                Note(Icons.Outlined.PhoneAndroid, V3.Wait, if (dove is RootCard.Dove.Altrove) stringResource(R.string.root_read_only, dove.nome ?: stringResource(R.string.root_device_unnamed)) else stringResource(R.string.root_read_only_nobody))
                if (dove == RootCard.Dove.Registra) Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) { Register(stringResource(R.string.root_register_this), onRegistra) }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Box(Modifier.weight(1f)) { Ghost(stringResource(R.string.root_refuse), enabled = true, tag = "root-rifiuta", onClick = onRifiuta) }
                    Box(Modifier.weight(1f)) { Ghost(stringResource(R.string.root_close), enabled = true, tag = "root-chiudi", onClick = onClose) }
                }
            } else Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val sblocca = RootCard.sbloccato(r, letto)
                HoldButton(
                    stringResource(R.string.root_hold), onApprova, Modifier.fillMaxWidth(), holdMs = 1200, tone = HoldTone.AMBER, icon = Icons.Rounded.Fingerprint,
                    said = stringResource(R.string.root_signing), on = if (fase != RootFase.CHIEDI) true else null, pinned = pin, enabled = sblocca, tag = "root-approva",
                )
                if (errore != null) Text(errore, style = Hint.copy(color = V3.Red, fontWeight = FontWeight.Medium, fontSize = 14.sp), modifier = Modifier.fillMaxWidth().semantics { })
                else Text(stringResource(when { fase == RootFase.FIRMO -> R.string.root_signing; fase == RootFase.MANDATA -> R.string.root_sending; sblocca -> R.string.root_hold_hint; else -> R.string.root_hold_locked }), style = Hint, modifier = Modifier.fillMaxWidth())
                Ghost(stringResource(R.string.root_refuse), enabled = fase == RootFase.CHIEDI, tag = "root-rifiuta", onClick = onRifiuta)
            }
        } else {
            Column(Modifier.padding(top = 14.dp)) {
                r.firmata?.let { Step(Icons.Rounded.CheckCircle, V3.Good, stringResource(R.string.root_step_signed), hm(it, true)) }
                r.iniziata?.let { Step(Icons.Rounded.CheckCircle, V3.Good, stringResource(R.string.root_step_verified), hm(it, true)) }
                val fine = if (r.iniziata != null && r.durataS != null) r.iniziata!! + r.durataS!! else null
                when (e) {
                    RootCard.Esito.IN_CORSO -> Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.padding(horizontal = 2.dp).size(18.dp), color = V3.Good, strokeWidth = 2.dp, trackColor = V3.Good.copy(alpha = 0.3f))
                        Spacer(Modifier.width(14.dp)); Text(stringResource(R.string.root_step_running), style = Body.copy(fontSize = 15.sp))
                    }
                    RootCard.Esito.OK -> Step(Icons.Rounded.CheckCircle, V3.Good, stringResource(R.string.root_step_done, (r.durataS ?: 0L).toInt()), fine?.let { hm(it, true) })
                    RootCard.Esito.KO -> Step(Icons.Rounded.Cancel, V3.Red, stringResource(R.string.root_step_failed, r.exit ?: 0, (r.durataS ?: 0L).toInt()), fine?.let { hm(it, true) })
                    else -> Text(RootStateText(e), style = Hint.copy(color = V3.Red, fontWeight = FontWeight.Medium, fontSize = 14.sp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
            val righe = RootCard.ultimeRighe(r.coda, if (tutta) 10_000 else 3)
            if (righe.isNotEmpty()) {
                Row(Modifier.padding(top = 16.dp, bottom = 6.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.root_out_last), style = Label, modifier = Modifier.weight(1f))
                    if (RootCard.ultimeRighe(r.coda, 4).size > 3) Text(stringResource(if (tutta) R.string.root_out_less else R.string.root_out_all), style = Label.copy(fontWeight = FontWeight.Medium),
                        modifier = Modifier.heightIn(min = 32.dp).clickable { tutta = !tutta }.padding(horizontal = 4.dp, vertical = 8.dp))
                }
                Text(righe.joinToString("\n"), style = Mono.copy(fontSize = 12.5.sp, lineHeight = 20.sp, color = V3.Tx2),
                    modifier = Modifier.fillMaxWidth().background(V3.Bg, RoundedCornerShape(12.dp)).border(1.dp, V3.Line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp))
                if (r.troncato) Text(stringResource(R.string.root_cut), style = Hint, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }
            if (e == RootCard.Esito.OK || e == RootCard.Esito.KO) Text(stringResource(R.string.root_to_session, r.sessione), style = Hint, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
            Ghost(stringResource(R.string.root_close), enabled = true, tag = "root-chiudi", onClick = onClose)
        }
    }
}

@Composable
private fun Pill(text: String, c: Color) = Text(text, style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = c),
    modifier = Modifier.background(c.copy(alpha = 0.16f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp))

@Composable
private fun Note(v: ImageVector, tint: Color, text: String) = Row(Modifier.padding(top = 10.dp)) {
    Box(Modifier.padding(top = 1.dp)) { Ic(v, tint, 18) }; Spacer(Modifier.width(8.dp)); Text(text, style = Small.copy(lineHeight = 19.sp))
}

@Composable
private fun Step(v: ImageVector, tint: Color, text: String, time: String?) = Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
    Ic(v, tint, 22); Spacer(Modifier.width(12.dp)); Text(text, style = Body.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
    time?.let { Text(it, style = TextStyle(fontFamily = V3.Mono, fontSize = 13.sp, color = V3.Tx2)) }
}

@Composable
private fun Ghost(text: String, enabled: Boolean, tag: String, onClick: () -> Unit) = Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
    Text(text, style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = if (enabled) V3.Tx2 else V3.Tx2.copy(alpha = 0.4f)),
        modifier = Modifier.heightIn(min = 44.dp).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp).testTag(tag))
}

/** La riga in fondo alla home quando un comando di root aspetta e il foglio è chiuso: il tocco lo riapre. */
@Composable
internal fun RootPendingPill(n: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.heightIn(min = 48.dp).background(V3.WaitFill, CircleShape).border(1.dp, V3.Wait.copy(alpha = 0.5f), CircleShape).clickable(onClick = onOpen)
            .padding(start = 14.dp, end = 18.dp, top = 8.dp, bottom = 8.dp).testTag("root-riga"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ic(Icons.Outlined.GppMaybe, V3.Wait); Spacer(Modifier.width(10.dp))
        Text(if (n == 1) stringResource(R.string.root_pending_one) else stringResource(R.string.root_pending_many, n), style = Body.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.root_open), style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = V3.Wait))
    }
}

@Composable
private fun Register(text: String, onClick: () -> Unit) = Text(text, style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = V3.Bg),
    modifier = Modifier.background(V3.Wait, CircleShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp).testTag("root-registra"))

/** In fondo alla pagina quando un comando di root aspetta: dove si approva la riga che riapre il foglio, altrove l'avviso. */
@Composable
internal fun RootBottom(rr: List<RootRequest>, dove: RootCard.Dove, now: Long, onApri: (String) -> Unit, onRegistra: () -> Unit) =
    if (dove == RootCard.Dove.Qui) RootPendingPill(rr.size, onOpen = { onApri(rr.first().id) }) else Box(Modifier.padding(horizontal = 12.dp)) { RootNotice(rr, dove, now, onApri, onRegistra) }

/**
 * app-root-dispositivo-28-12 (Franz 28/12 15:03): dove un comando di root non si può approvare c'è questo avviso, non il foglio. Dice su
 * quale dispositivo si approva, con una riga per richiesta (sessione, minuti, motivo) che apre il comando in sola lettura; se nessun
 * dispositivo è abilitato porta alla registrazione. Si riduce al titolo, così non copre la chat. Gemello di RootAvviso.svelte.
 */
@Composable
internal fun RootNotice(rr: List<RootRequest>, dove: RootCard.Dove, now: Long, onApri: (String) -> Unit, onRegistra: () -> Unit, modifier: Modifier = Modifier) {
    var ridotto by rememberSaveable { mutableStateOf(false) }
    val n = rr.size
    val titolo = if (dove is RootCard.Dove.Altrove) (dove.nome ?: stringResource(R.string.root_device_unnamed)).let { if (n == 1) stringResource(R.string.root_elsewhere_one, it) else stringResource(R.string.root_elsewhere_many, n, it) }
        else if (n == 1) stringResource(R.string.root_nobody_one) else stringResource(R.string.root_nobody_many, n)
    val shape = RoundedCornerShape(20.dp)
    Column(modifier.widthIn(max = 440.dp).background(V3.WaitFill, shape).border(1.dp, V3.Wait.copy(alpha = 0.5f), shape).testTag("root-avviso")) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { ridotto = !ridotto }.padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp).testTag("root-avviso-titolo"), verticalAlignment = Alignment.CenterVertically) {
            Ic(Icons.Outlined.GppMaybe, V3.Wait); Spacer(Modifier.width(10.dp))
            Text(titolo, style = Body.copy(fontSize = 15.sp, lineHeight = 19.5.sp, fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp)); Ic(if (ridotto) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, V3.Tx2)
        }
        if (ridotto) return@Column
        Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
            for (r in rr) {
                Box(Modifier.fillMaxWidth().background(V3.Wait.copy(alpha = 0.22f)).heightIn(min = 1.dp, max = 1.dp))
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { onApri(r.id) }.padding(start = 44.dp, end = 14.dp, top = 9.dp, bottom = 11.dp).testTag("root-avviso-riga")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(r.sessione, style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = V3.Tx), modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.root_left, RootCard.minutiRestanti(r, now)), style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = V3.Wait, fontFeatureSettings = "tnum"))
                    }
                    if (r.motivo.isNotBlank()) Text(r.motivo, style = Small, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
        if (dove == RootCard.Dove.Registra) Box(Modifier.padding(start = 44.dp, bottom = 12.dp, top = 2.dp)) { Register(stringResource(R.string.root_register), onRegistra) }
    }
}
