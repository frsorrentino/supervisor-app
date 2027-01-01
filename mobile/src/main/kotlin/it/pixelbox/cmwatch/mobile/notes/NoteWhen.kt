package it.pixelbox.cmwatch.mobile.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.contract.NoteDate
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.mobile.ui.V3
import it.pixelbox.cmwatch.rules.DayArticle
import it.pixelbox.cmwatch.rules.NoteAgenda
import it.pixelbox.cmwatch.rules.NoteDates
import it.pixelbox.cmwatch.rules.NotePhrases
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.TextStyle as DayStyle

/*
 * La data di una nota (app-note-date-31-12), dai disegni scelti da Franz il 31/12 alle 23:21, «Tutte e sette»: la pillola nel foglio, il
 * cerchio per spuntare, e il pannello coi giorni come la griglia dello Yoga, oggi pieno e il giorno scelto col bordo ambra.
 */

/** «oggi, 17:00», «gio 14 gennaio, 15:00–16:30», «19–21 gennaio», «in settimana». [near]: oggi e domani per nome. */
@Composable
internal fun whenWords(d: NoteDate, today: LocalDate, near: Boolean = true): String {
    val on = NoteAgenda.read(d.on) ?: return ""
    val l = LocalConfiguration.current.locales[0]
    val turn = NoteAgenda.next(d, today)
    if (on.week) {
        val week = if (turn != null) turn.day else on.day
        val now = today.minusDays(today.dayOfWeek.value - 1L)
        return if (week == now) stringResource(R.string.notes_this_week) else if (week == now.plusDays(7)) stringResource(R.string.notes_next_week) else DayArticle.elide(stringResource(R.string.notes_week_of, NoteDates.day(week, today, l, name = false)))
    }
    val day = if (d.repeat != null && turn != null) turn.turn else on.day
    val end = NoteAgenda.read(d.end)?.let { it.copy(day = it.day.plusDays(day.toEpochDay() - on.day.toEpochDay())) }
    val words = when {
        end != null && end.day > day -> NoteDates.range(day, end.day, today, l)
        near && day == today -> stringResource(R.string.notes_today)
        near && day == today.plusDays(1) -> stringResource(R.string.notes_tomorrow)
        else -> NoteDates.day(day, today, l)
    }
    val time = on.time ?: return words
    return "$words, " + NoteDates.time(time) + (end?.takeIf { it.day == day }?.time?.let { "–" + NoteDates.time(it) }.orEmpty())
}

@Composable
internal fun lateWords(days: Int) = if (days == 1) stringResource(R.string.notes_late_one) else pluralStringResource(R.plurals.notes_late, days, days)

@Composable
internal fun repeatWords(r: String?): String = when (r) {
    null -> stringResource(R.string.notes_repeat_never)
    "ogni giorno" -> stringResource(R.string.notes_repeat_day)
    "ogni settimana" -> stringResource(R.string.notes_repeat_week)
    "ogni 2 settimane" -> stringResource(R.string.notes_repeat_two_weeks)
    "ogni mese" -> stringResource(R.string.notes_repeat_month)
    "ogni anno" -> stringResource(R.string.notes_repeat_year)
    else -> r
}

/** Il cerchio per spuntare: ambra per ciò che c'è da fare, chiaro per un appuntamento. [inText]: allineato a sinistra col testo del foglio. */
@Composable
internal fun Ring(done: Boolean, amber: Boolean, what: String, tag: String, onTick: (() -> Unit)?, modifier: Modifier = Modifier, inText: Boolean = false) = Box(
    modifier.size(width = if (inText) 34.dp else 44.dp, height = 44.dp).toggleable(done, MutableInteractionSource(), null, enabled = onTick != null, role = Role.Checkbox) { onTick?.invoke() }.semantics { contentDescription = what }.testTag(tag),
    contentAlignment = if (inText) Alignment.CenterStart else Alignment.Center,
) {
    val col = if (amber) V3.Wait else V3.Tx2
    Box(Modifier.size(24.dp).clip(CircleShape).then(if (done) Modifier.background(V3.Tx2) else Modifier.border(2.dp, col, CircleShape)), contentAlignment = Alignment.Center) {
        if (done) Icon(Icons.Rounded.Check, null, tint = V3.Bg, modifier = Modifier.size(18.dp))
    }
}

/** La data nel foglio: il cerchio, la pillola che si tocca per cambiarla, e da quanti giorni aspetta. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DateLine(d: NoteDate, today: LocalDate, what: String, onTick: (() -> Unit)?, onChange: (() -> Unit)?) {
    val on = NoteAgenda.read(d.on) ?: return
    val turn = NoteAgenda.next(d, today)
    val done = d.repeat == null && d.done.isNotEmpty()
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Ring(done, on.time == null, stringResource(R.string.notes_tick, what), "nota-spunta", onTick, inText = true)
        // Il cerchio resta accanto alla pillola anche quando questa è lunga; i giorni d'attesa vanno a capo se non ci stanno.
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.clip(RoundedCornerShape(22.dp)).background(V3.S3).then(if (onChange != null) Modifier.clickable(role = Role.Button, onClick = onChange) else Modifier)
                .heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 8.dp).testTag("nota-data"),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.CalendarToday, null, tint = V3.Tx2, modifier = Modifier.size(18.dp))
            Text(listOfNotNull(whenWords(d, today, near = false), d.repeat?.let { repeatWords(it) }, d.amount).joinToString(", "), style = V3.Body.copy(color = if (done) V3.Tx2 else V3.Tx))
        }
        if (turn != null && turn.late > 0) Text(lateWords(turn.late), style = V3.Body.copy(color = V3.Wait), modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 8.dp))
        }
    }
}

// ---------------------------------------------------------------------- il pannello

private enum class Ask { START, END }

/** Il giorno e il resto, senza conferma: ogni tocco vale subito, come tutto nel foglio. [month] il mese da mostrare all'inizio. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteDatePanel(d: NoteDate, today: LocalDate, onDate: (NoteDate) -> Unit, month: YearMonth? = null) =
    Column(Modifier.fillMaxWidth().widthIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        val on = NoteAgenda.read(d.on); val end = NoteAgenda.read(d.end)
        val l = LocalConfiguration.current.locales[0]
        var shown by remember { mutableStateOf(month ?: YearMonth.from(on?.day ?: today)) }
        var last by remember { mutableStateOf(false) }
        var ask by remember { mutableStateOf<Ask?>(null) }
        fun move(to: NoteAgenda.At?) { onDate(NoteAgenda.move(d, to)); last = false; to?.let { shown = YearMonth.from(it.day) } }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${shown.month.getDisplayName(DayStyle.FULL_STANDALONE, l).replaceFirstChar { it.uppercase() }} ${shown.year}", style = V3.Section.copy(fontSize = 20.sp, lineHeight = 26.sp),
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconButton({ shown = shown.minusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.notes_month_before), tint = V3.Tx) }
            IconButton({ shown = shown.plusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.notes_month_after), tint = V3.Tx) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            for (w in DayOfWeek.entries) Text(w.getDisplayName(DayStyle.NARROW_STANDALONE, l).uppercase(), style = V3.Small, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        }
        val first = shown.atDay(1).let { it.minusDays(it.dayOfWeek.value - 1L) }
        val chosen = on?.let { it.day..(if (it.week) it.day.plusDays(6) else maxOf(end?.day ?: it.day, it.day)) }
        // Sempre sei settimane: il pannello non salta cambiando mese.
        for (w in 0L..5L) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 0L..6L) {
                val x = first.plusDays(w * 7 + i)
                Day(x, x == today, chosen != null && x in chosen, YearMonth.from(x) == shown, NoteDates.day(x, today, l), Modifier.weight(1f)) {
                    if (last && on != null && x >= on.day) { onDate(d.copy(end = if (x == on.day) null else NoteAgenda.At(x).text())); last = false }
                    else move(NoteAgenda.At(x, on?.time))
                }
            }
        }
        FlowRow(Modifier.padding(top = 10.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val monday = today.minusDays(today.dayOfWeek.value - 1L)
            Quick(stringResource(R.string.notes_today)) { move(NoteAgenda.At(today, on?.time)) }
            Quick(stringResource(R.string.notes_tomorrow)) { move(NoteAgenda.At(today.plusDays(1), on?.time)) }
            Quick(stringResource(R.string.notes_this_week)) { move(NoteAgenda.At(monday, week = true)) }
            Quick(stringResource(R.string.notes_next_week)) { move(NoteAgenda.At(monday.plusDays(7), week = true)) }
        }
        if (on?.week != true) {
            Line(stringResource(R.string.notes_hour), on?.time?.let(NoteDates::time) ?: stringResource(R.string.notes_no_hour), "data-ora", on?.time?.let { { move(on.copy(time = null)) } }) { ask = Ask.START }
            if (on != null) Line(
                stringResource(if (on.time != null) R.string.notes_end else R.string.notes_last_day),
                when { last -> stringResource(R.string.notes_last_day_pick); end == null -> stringResource(if (on.time != null) R.string.notes_no_hour else R.string.notes_none_m); end.day > on.day -> NoteDates.day(end.day, today, l); else -> end.time?.let(NoteDates::time) ?: stringResource(R.string.notes_no_hour) },
                "data-fine", end?.let { { onDate(d.copy(end = null)); last = false } },
            ) { if (on.time != null) ask = Ask.END else last = !last }
            if (on != null) Box {
                var menu by remember { mutableStateOf(false) }
                Line(stringResource(R.string.notes_repeat), repeatWords(d.repeat), "data-ripeti", null) { menu = true }
                Box(Modifier.align(Alignment.BottomEnd)) { DropdownMenu(menu, { menu = false }, containerColor = V3.S3) {
                    for (r in listOf(null, "ogni giorno", "ogni settimana", "ogni 2 settimane", "ogni mese", "ogni anno")) DropdownMenuItem(
                        { Text(repeatWords(r), style = V3.Body) },
                        // Ciò che era spuntato come una cosa sola non è una volta di ciò che si ripete, e al contrario.
                        { menu = false; onDate(d.copy(repeat = r, done = if ((r == null) != (d.repeat == null)) emptyList() else d.done)) },
                    )
                } }
            }
        }
        if (on != null) {
            Amount(d.amount) { onDate(d.copy(amount = it)) }
            TextButton({ move(null) }, Modifier.padding(top = 4.dp).testTag("data-togli"), contentPadding = PaddingValues(horizontal = 0.dp, vertical = 10.dp)) { Text(stringResource(R.string.notes_date_remove), style = V3.Body.copy(color = V3.Red, fontWeight = FontWeight.Medium)) }
        }
        ask?.let { a ->
            val was = (if (a == Ask.START) on?.time else end?.time ?: on?.time?.plusHours(1)) ?: LocalTime.of((LocalTime.now().hour + 1) % 24, 0)
            val tp = rememberTimePickerState(was.hour, was.minute, is24Hour = true)
            AlertDialog(
                { ask = null }, containerColor = V3.S2, text = { TimePicker(tp) },
                confirmButton = {
                    TextButton({
                        val t = LocalTime.of(tp.hour, tp.minute); ask = null
                        if (a == Ask.START) move(NoteAgenda.At(on?.day ?: today, t))
                        else if (on?.time != null) onDate(d.copy(end = NoteAgenda.At((end?.day ?: on.day).let { if (it == on.day && t <= on.time) it.plusDays(1) else it }, t).text()))
                    }) { Text(stringResource(R.string.notes_hour_ok), color = V3.Tx) }
                },
                dismissButton = { TextButton({ ask = null }) { Text(stringResource(R.string.cancel), color = V3.Tx2) } },
            )
        }
    }

/** Il giorno scelto è pieno, oggi ha solo numero e contorno in ambra: come nel calendario dello Yoga. */
@Composable
private fun Day(x: LocalDate, today: Boolean, chosen: Boolean, inMonth: Boolean, says: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.heightIn(min = 42.dp).clip(shape).background(if (chosen) V3.Tx else if (inMonth && !today) V3.S3 else Color.Transparent)
            .then(if (today) Modifier.border(if (chosen) 2.dp else 1.dp, V3.Wait, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = says; selected = chosen }.testTag("giorno-$x"),
        contentAlignment = Alignment.Center,
    ) { Text("${x.dayOfMonth}", style = V3.Body.copy(fontWeight = FontWeight.Medium, color = if (chosen) V3.Bg else if (today) V3.Wait else if (!inMonth) V3.Tx3 else V3.Tx)) }
}

@Composable
private fun Quick(text: String, onClick: () -> Unit) = Box(
    Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(20.dp)).background(V3.S3).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp), contentAlignment = Alignment.Center,
) { Text(text.replaceFirstChar { it.uppercase() }, style = V3.Body) }

@Composable
private fun Line(label: String, value: String, tag: String, onClear: (() -> Unit)?, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = V3.Body.copy(color = V3.Tx2), modifier = Modifier.weight(1f))
        Text(value, style = V3.Body, modifier = Modifier.padding(start = 12.dp))
        if (onClear != null) IconButton(onClear, Modifier.padding(start = 4.dp).size(40.dp)) { Icon(Icons.Rounded.Close, stringResource(R.string.notes_clear, label), tint = V3.Tx2, modifier = Modifier.size(20.dp)) }
    }

/** L'importo si salva appena si legge come euro; finché non si legge resta in rosso e la nota tiene quello di prima. */
@Composable
private fun Amount(amount: String?, onAmount: (String?) -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
    var text by remember { mutableStateOf(amount?.removeSuffix(" €").orEmpty()) }
    val good = text.isBlank() || NotePhrases.amount(text) != null
    val label = stringResource(R.string.notes_amount)
    Text(label, style = V3.Body.copy(color = V3.Tx2), modifier = Modifier.weight(1f))
    BasicTextField(
        text, { t -> text = t; if (t.isBlank()) onAmount(null) else NotePhrases.amount(t)?.let(onAmount) }, Modifier.widthIn(min = 96.dp, max = 160.dp).semantics { contentDescription = label }.testTag("data-importo"),
        textStyle = V3.Body.copy(textAlign = TextAlign.End, color = if (good) V3.Tx else V3.Red), singleLine = true, cursorBrush = SolidColor(V3.Wait), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        decorationBox = { inner -> Box(contentAlignment = Alignment.CenterEnd) { if (text.isEmpty()) Text(stringResource(R.string.notes_none_m), style = V3.Body); inner() } },
    )
    if (text.isNotEmpty()) Text(" €", style = V3.Body)
}
