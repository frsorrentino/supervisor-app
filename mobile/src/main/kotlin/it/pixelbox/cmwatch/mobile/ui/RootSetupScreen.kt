package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.crypto.RootFirma
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.mobile.root.RootKey
import it.pixelbox.cmwatch.rules.DayArticle
import it.pixelbox.cmwatch.rules.RootCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * app-root-approva-07-12 (mockup docs/mockup/2026-12-07-root, schermate D ed E, approvato l'08/12 alle 07:06): la registrazione del
 * telefono per i comandi di root (PROTOCOLLO.md di approva-root, §8), gemella di RootSetup.svelte. Tre passi: sullo Yoga «sudo
 * approva-root registra» nella console di testo, il codice che compare, poi «Crea la chiave e registra»: root_reg_info dà reg_id e
 * nonce, la chiave nasce nel Keystore con il nonce nell'attestazione, l'impronta firma R e root_registra la porta allo Yoga; l'impronta
 * della chiave resta a schermo finché sullo Yoga non scrivono «si» (root_reg_stato ogni 3 s).
 */
internal sealed interface RootSetupUi {
    data object Vuoto : RootSetupUi
    data object Creo : RootSetupUi
    data class Conferma(val impronta: String, val scade: Long, val strongBox: Boolean) : RootSetupUi
    data class Fatto(val impronta: String, val at: Long, val strongBox: Boolean) : RootSetupUi
}

/** Chi parla col relay: l'op root_* con i suoi campi, e la risposta (null senza rete o senza risposta). */
internal typealias RootSend = suspend (op: CmdOp, arg: String?, firma: JsonObject?, tipo: String?, spki: String?, attestazione: List<String>?) -> CmdResult?

@Composable
internal fun RootSetupScreen(demo: Boolean, send: RootSend, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val nowS = { System.currentTimeMillis() / 1000 }
    // La demo non tocca il Keystore: la sua registrazione vive solo in memoria, come quella della web.
    var demoFatto by remember { mutableStateOf<RootSetupUi.Fatto?>(null) }
    fun stato(): RootSetupUi = if (demo) demoFatto ?: RootSetupUi.Vuoto else RootKey.attiva(ctx)?.let { RootSetupUi.Fatto(it.impronta, it.at, it.strongBox) }
        ?: RootKey.pendente(ctx)?.let { RootSetupUi.Conferma(it.impronta, it.scade, it.strongBox) } ?: RootSetupUi.Vuoto
    var ui by remember { mutableStateOf(stato()) }
    var codice by remember { mutableStateOf("") }
    var errore by remember { mutableStateOf<String?>(null) }
    var regId by remember { mutableStateOf(if (demo) null else RootKey.pendente(ctx)?.regId) }
    val noAnswer = stringResource(R.string.root_why_no_answer)
    val titolo = stringResource(R.string.root_prompt_reg_title)
    val annulla = stringResource(R.string.root_prompt_cancel)
    val why = mapOf(
        "annullato" to stringResource(R.string.root_why_annullato), "chiave_annullata" to stringResource(R.string.root_why_chiave_annullata),
        "refused" to stringResource(R.string.root_refused), "expired" to stringResource(R.string.root_expired),
        "registrazione_chiusa" to stringResource(R.string.root_why_registrazione_chiusa), "non_installato" to stringResource(R.string.root_why_non_installato),
    )
    fun rifiuto(r: CmdResult?): String? = when {
        r == null -> noAnswer
        r.ok -> null
        else -> why[RootCard.motivoRifiuto(r.codice).wire] ?: r.text
    }

    fun crea() = scope.launch {
        errore = null
        ui = RootSetupUi.Creo
        val info = send(CmdOp.ROOT_REG_INFO, null, null, null, null, null)
        rifiuto(info)?.let { errore = it; ui = stato(); return@launch }
        val ri = info!!.risposta
        val reg = (ri?.get("reg_id") as? JsonPrimitive)?.content
        val nonce = (ri?.get("nonce") as? JsonPrimitive)?.content
        val scade = (ri?.get("scade") as? JsonPrimitive)?.content?.toLongOrNull() ?: (nowS() + 600)
        if (reg == null || nonce == null) { errore = noAnswer; ui = stato(); return@launch }
        val c = codice
        if (demo) {
            val spki = java.security.SecureRandom().let { r -> ByteArray(91).also(r::nextBytes) }
            val r = send(CmdOp.ROOT_REGISTRA, reg, RootFirma.firmaKeystore(spki, ByteArray(70)), "keystore", RootFirma.b64u(spki), null)
            rifiuto(r)?.let { errore = it; ui = stato(); return@launch }
            regId = reg
            ui = RootSetupUi.Conferma(RootFirma.impronta(spki), scade, true)
            return@launch
        }
        val alias = RootKey.aliasPer(reg)
        val (spki, strong) = runCatching { RootKey.crea(alias, RootFirma.b64uDec(nonce)) }.getOrElse { e -> errore = e.message ?: noAnswer; ui = stato(); return@launch }
        val valore = RootFirma.valoreR(reg, nonce, c, spki)
        when (val f = RootKey.firma(ctx, alias, valore, titolo, c, annulla)) {
            is RootKey.Esito.Firmato -> {
                val r = send(CmdOp.ROOT_REGISTRA, reg, RootFirma.firmaKeystore(spki, f.der), "keystore", RootFirma.b64u(spki), RootKey.attestazione(alias))
                rifiuto(r)?.let { errore = it; RootKey.scarta(ctx); ui = stato(); return@launch }
                RootKey.segnaPendente(ctx, RootKey.Pendente(alias, reg, RootFirma.impronta(spki), scade, strong))
                regId = reg
                codice = ""
                ui = stato()
            }
            RootKey.Esito.Annullato -> { errore = why["annullato"]; RootKey.scarta(ctx); ui = stato() }
            RootKey.Esito.ChiaveAnnullata -> { errore = why["chiave_annullata"]; RootKey.scarta(ctx); ui = stato() }
            RootKey.Esito.NessunaChiave -> { errore = noAnswer; ui = stato() }
            is RootKey.Esito.Errore -> { errore = f.testo; RootKey.scarta(ctx); ui = stato() }
        }
    }

    // Mentre si aspetta il «si» sullo Yoga: root_reg_stato ogni 3 s, finché non è confermata, rifiutata o scaduta.
    val conferma = ui as? RootSetupUi.Conferma
    LaunchedEffect(conferma, regId) {
        val reg = regId ?: return@LaunchedEffect
        if (conferma == null) return@LaunchedEffect
        while (true) {
            val r = send(CmdOp.ROOT_REG_STATO, reg, null, null, null, null)
            val st = (r?.risposta?.get("stato") as? JsonPrimitive)?.content
            when (st) {
                "confermata" -> {
                    if (demo) demoFatto = RootSetupUi.Fatto(conferma.impronta, nowS(), conferma.strongBox) else RootKey.conferma(ctx, nowS())
                    regId = null; ui = stato(); return@LaunchedEffect
                }
                "rifiutata", "scaduta" -> {
                    errore = why[if (st == "rifiutata") "refused" else "expired"]
                    if (!demo) RootKey.scarta(ctx)
                    regId = null; ui = stato(); return@LaunchedEffect
                }
            }
            if (r != null && !r.ok) { errore = rifiuto(r); if (!demo) RootKey.scarta(ctx); regId = null; ui = stato(); return@LaunchedEffect }
            delay(3000)
        }
    }

    RootSetupBody(ui, codice, { codice = RootCard.formattaCodice(it) }, { crea() }, {
        if (demo) demoFatto = null else RootKey.togli(ctx)
        ui = stato()
    }, errore, onBack)
}

private val Intro get() = TextStyle(fontFamily = V3.Sans, fontSize = 15.5.sp, lineHeight = 22.5.sp, color = V3.Tx2)
private val StepText get() = TextStyle(fontFamily = V3.Sans, fontSize = 15.5.sp, lineHeight = 21.7.sp, color = V3.Tx)
private val Fp get() = TextStyle(fontFamily = V3.Mono, fontWeight = FontWeight.Medium, fontSize = 22.sp, letterSpacing = 0.9.sp, color = V3.Tx)

/** Il corpo della pagina, senza stato (per le foto e per [RootSetupScreen]). */
@Composable
internal fun RootSetupBody(ui: RootSetupUi, codice: String, onCodice: (String) -> Unit, onCrea: () -> Unit, onTogli: () -> Unit, errore: String?, onBack: () -> Unit) {
    val pronto = RootFirma.normalizzaCodice(codice) != null
    Column(Modifier.fillMaxSize().background(V3.Bg).systemBarsPadding().testTag("root-setup")) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.settings_back), tint = V3.Tx2) }
            Text(stringResource(R.string.root_setup_title), style = V3.Section.copy(fontSize = 21.sp, lineHeight = 26.sp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            when (ui) {
                is RootSetupUi.Fatto -> {
                    Card {
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.VerifiedUser, null, Modifier.size(22.dp), tint = V3.Good); Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.root_done), style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = V3.Good)) }
                        Impronta(ui.impronta)
                        Kv(ui.strongBox, null)
                        Text(DayArticle.elide(stringResource(R.string.root_done_since, java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy").format(java.time.Instant.ofEpochSecond(ui.at).atZone(java.time.ZoneId.systemDefault())))),
                            style = Intro.copy(fontSize = 14.sp), modifier = Modifier.padding(top = 12.dp))
                        HoldButton(stringResource(R.string.root_remove), onTogli, Modifier.fillMaxWidth().padding(top = 16.dp), holdMs = 1200, tone = HoldTone.RED, said = stringResource(R.string.root_remove_said), tag = "root-togli")
                    }
                    Text(stringResource(R.string.root_note), style = Intro.copy(fontSize = 14.sp), modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp))
                }
                is RootSetupUi.Conferma -> {
                    Card {
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.Timer, null, Modifier.size(22.dp), tint = V3.Wait); Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.root_confirm_title), style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = V3.Wait)) }
                        Text(stringResource(R.string.root_confirm_text), style = Intro.copy(color = V3.Tx), modifier = Modifier.padding(top = 10.dp))
                        Impronta(ui.impronta)
                        Kv(ui.strongBox, java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(java.time.Instant.ofEpochSecond(ui.scade).atZone(java.time.ZoneId.systemDefault())))
                    }
                    Text(stringResource(R.string.root_note), style = Intro.copy(fontSize = 14.sp), modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp))
                }
                RootSetupUi.Vuoto, RootSetupUi.Creo -> {
                    Text(stringResource(R.string.root_setup_intro), style = Intro, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp))
                    Card {
                        Step(1, false) {
                            Text(stringResource(R.string.root_step1), style = StepText)
                            SelectionContainer { Text("sudo approva-root registra", style = TextStyle(fontFamily = V3.Mono, fontSize = 14.sp, color = V3.Tx),
                                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().background(V3.Bg, RoundedCornerShape(12.dp)).border(1.dp, V3.Line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) }
                        }
                        Spacer(Modifier.height(18.dp))
                        Step(2, pronto) {
                            Text(stringResource(R.string.root_step2), style = StepText)
                            BasicTextField(
                                codice, onCodice, singleLine = true, enabled = ui == RootSetupUi.Vuoto,
                                textStyle = TextStyle(fontFamily = V3.Mono, fontWeight = FontWeight.Medium, fontSize = 22.sp, letterSpacing = 3.sp, color = V3.Tx),
                                cursorBrush = SolidColor(V3.Wait),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { if (pronto) onCrea() }),
                                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(56.dp).background(V3.S2, RoundedCornerShape(12.dp)).border(1.dp, V3.Line, RoundedCornerShape(12.dp)).testTag("root-codice"),
                                decorationBox = { inner -> Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                                    if (codice.isEmpty()) Text("XXXXX-XXXXX", style = TextStyle(fontFamily = V3.Mono, fontSize = 22.sp, letterSpacing = 3.sp, color = V3.Tx3.copy(alpha = 0.5f)))
                                    inner()
                                } },
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Step(3, false) {
                            Text(stringResource(R.string.root_step3), style = StepText)
                            Button(onCrea, Modifier.padding(top = 12.dp).fillMaxWidth().height(52.dp).testTag("root-crea"), enabled = pronto && ui == RootSetupUi.Vuoto, shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = V3.Act, contentColor = V3.OnAct, disabledContainerColor = V3.Act.copy(alpha = 0.4f), disabledContentColor = V3.OnAct.copy(alpha = 0.7f))) {
                                Icon(Icons.Rounded.Fingerprint, null, Modifier.size(22.dp)); Spacer(Modifier.width(8.dp))
                                Text(stringResource(if (ui == RootSetupUi.Creo) R.string.root_creating else R.string.root_create), style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp))
                            }
                        }
                    }
                }
            }
            errore?.let { Text(it, style = TextStyle(fontFamily = V3.Sans, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, lineHeight = 20.sp, color = V3.Red), modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) }
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) = Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 16.dp).fillMaxWidth().background(V3.S1, V3.Shape).border(1.dp, V3.Line, V3.Shape).padding(16.dp)) { content() }

@Composable
private fun Step(n: Int, done: Boolean, content: @Composable () -> Unit) = Row {
    Box(Modifier.size(26.dp).background(if (done) V3.Good else V3.S3, CircleShape), contentAlignment = Alignment.Center) {
        Text("$n", style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (done) V3.Bg else V3.Tx))
    }
    Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f).padding(top = 2.dp)) { content() }
}

@Composable
private fun Impronta(impronta: String) = Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    impronta.split(" ").forEach { Text(it, style = Fp) }
}

@Composable
private fun Kv(strongBox: Boolean, window: String?) = Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    @Composable fun row(k: String, v: String) = Row { Text(k, style = TextStyle(fontFamily = V3.Sans, fontSize = 14.5.sp, color = V3.Tx2), modifier = Modifier.width(84.dp)); Text(v, style = TextStyle(fontFamily = V3.Sans, fontSize = 14.5.sp, lineHeight = 20.sp, color = V3.Tx), modifier = Modifier.weight(1f)) }
    row(stringResource(R.string.root_kv_key), stringResource(if (strongBox) R.string.root_kv_key_box else R.string.root_kv_key_tee))
    row(stringResource(R.string.root_kv_use), stringResource(R.string.root_kv_use_text))
    window?.let { row(stringResource(R.string.root_kv_window), stringResource(R.string.root_kv_window_text, it)) }
}
