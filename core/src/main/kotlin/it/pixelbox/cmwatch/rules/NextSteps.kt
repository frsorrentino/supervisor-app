package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.NextStep
import it.pixelbox.cmwatch.contract.Session

/**
 * I consigli che la sessione scrive in fondo alla risposta quando si ferma (design 01/10, variante C): l'ultima riga
 * `Prossimi: a · b · c`. Si tolgono dal testo e diventano al massimo [MAX] righe sotto la risposta; un consiglio più lungo
 * di [MAX_CHARS] caratteri si scarta (sotto la risposta va su una riga). Conta solo l'ultima riga non vuota, saltando la
 * riga per l'orologio («Watch:»), che la master chiede dopo tutto il resto.
 */
object NextSteps {
    /** Dopo quante risposte di fila con la stessa azione questa diventa vecchia. */
    const val STALE_AFTER = 3

    const val MAX = 3
    const val MAX_CHARS = 40
    private const val PREFIX = "Prossimi:"
    private const val WATCH = "Watch:"
    private const val ESITO = "Esito:"

    /** Contratto 1.38: `blocking` = le voci scritte con «!» davanti, che sbloccano un lavoro fermo; il «!» si toglie. */
    /** `steps` e `blocking` sono le voci da mandare; `row` tutte, anche quelle con la loro scheda (`wid`), che si aprono e non si mandano. */
    data class Parsed(val text: String, val steps: List<String>, val blocking: Set<String> = emptySet(), val row: List<NextStep> = emptyList())

    /** L'id di una scheda scritto in un Prossimo, come lo legge il relay (contratto 1.152). */
    private val WID = Regex("\\s*#(w[0-9a-f]{10})\\b")

    private fun step(raw: String): NextStep {
        val s = raw.removePrefix("!").trim()
        val w = WID.find(s)
        return NextStep((if (w == null) s else s.removeRange(w.range)).trim(), raw.startsWith("!"), w?.groupValues?.get(1))
    }

    fun parse(text: String): Parsed {
        val lines = text.split('\n')
        // Dopo i Prossimi possono venire la riga per l'orologio e quella dell'esito: una sessione li aveva scritti prima
        // dell'esito, il relay li leggeva e l'app no (12/10 11:17).
        val idx = lines.indices.reversed().firstOrNull { i -> lines[i].isNotBlank() && lines[i].trimStart().let { l -> !l.startsWith(WATCH) && !l.startsWith(ESITO) } }
            ?: return Parsed(text, emptyList())
        val line = lines[idx].trim()
        if (!line.startsWith(PREFIX)) return Parsed(text, emptyList())
        // Il «!» e l'id della scheda non contano nei 40 caratteri (regola 10 del kernel).
        val row = fit(line.removePrefix(PREFIX).split('·').map { step(it.trim()) })
        val raw = toSend(row)
        // Tolta fra due righe vuote, una delle due se ne va con lei.
        val before = lines.take(idx).let { b -> if (b.lastOrNull()?.isBlank() == true && lines.getOrNull(idx + 1)?.isBlank() == true) b.dropLast(1) else b }
        val rest = (before + lines.drop(idx + 1)).joinToString("\n").trimEnd()
        return Parsed(rest, raw.map { it.text }, raw.filter { it.blocking }.map { it.text }.toSet(), row)
    }

    /** Al massimo tre, non troppo lunghe; la stessa scheda con le stesse parole una volta sola. */
    private fun fit(steps: List<NextStep>) = steps.filterIndexed { i, x ->
        x.text.isNotEmpty() && x.text.length <= MAX_CHARS && !(x.wid != null && steps.indexOfFirst { it.wid == x.wid && it.text == x.text } < i)
    }.take(MAX)

    /**
     * Le voci di una sessione che valgono adesso (app-prossimi-ripartita-01-01). Partito un turno dopo l'esito, quelle del turno prima hanno già
     * avuto la loro risposta: lo stato le tiene fino alla fine del turno, ma non si mostrano e non si mandano più. Come `stepsNow` di nextSteps.ts.
     */
    fun of(s: Session): List<NextStep> = if (restarted(s)) emptyList() else s.nextSteps.orEmpty()

    /**
     * È partito un turno dopo l'ultimo esito. Anche nello stesso secondo (un messaggio in coda): gli orari sono interi, e a sessione ferma
     * [Session.turnStarted] è null.
     */
    fun restarted(s: Session): Boolean = s.outcome != null && (s.turnStarted ?: 0) >= s.outcome.at

    /** Le voci che si mandano alla sessione: una con la sua scheda la apre, e non si manda mai. */
    fun toSend(steps: List<NextStep>?): List<NextStep> = steps.orEmpty().filter { it.wid == null }

    /**
     * La riga dei Prossimi di un messaggio scritto alle [at] (app-prossimi-scheda-01-01). Lo stato della sessione, se il suo esito non è di
     * prima ([outcomeAt]), sa quali schede sono ancora aperte: vale lui, e senza voci ([steps] assente o vuoto) non ne resta nessuna. Se no
     * vale il testo. Gli id non ci sono mai. Come `rowOf` di nextSteps.ts, con gli stessi casi (prossimi-cases.json).
     */
    fun row(text: String, at: Long?, outcomeAt: Long?, steps: List<NextStep>?): List<NextStep> =
        if (at == null || outcomeAt == null || outcomeAt < at) parse(text).row else fit(steps.orEmpty().map { it.copy(text = it.text.trim()) })

    /** La riga sopra il campo: le voci con la scheda tutte, al loro posto, e delle altre quelle che restano in [rows]. */
    fun withCards(row: List<NextStep>, rows: List<String>): List<NextStep> {
        val left = rows.toMutableList()
        return row.filter { x -> x.wid != null || left.remove(x.text) }
    }

    /** Il campo vuoto e il box «Prossimi» (Franz, 04/10 20:21): il suggerimento del campo e le righe che restano nel box. */
    data class Box(val field: String?, val rows: List<String>)

    /**
     * I consigli della sessione vengono prima del suggerito del terminale, che spesso ne copia uno: il primo fa da
     * suggerimento nel campo vuoto, gli altri stanno nel box senza doppioni, e il suggerito del terminale vi entra solo se
     * è diverso da tutti. Una riga già portata nel campo esce dal box e ci torna se il testo la perde; scrivendo altro,
     * anche quella del campo torna nel box. Senza consigli resta il suggerito del terminale nel campo, come prima.
     */
    fun box(steps: List<String>, terminal: String?, draft: String, unite: Boolean = false): Box {
        // Il suggerito che nomina una scheda non si legge e non si manda: la scheda ha il suo tasto.
        val t = terminal?.trim()?.takeIf { it.isNotEmpty() && !WID.containsMatchIn(it) }
        if (steps.isEmpty()) return Box(t?.takeIf { draft.isBlank() }, emptyList())
        val all = (steps + listOfNotNull(t)).distinctBy(::norm)
        // [unite] (app-riall-3-doppioni-16-11, direzione A): i Prossimi in un posto solo, sopra il campo; nel campo resta il suggerito del
        // terminale quando non è già uno dei Prossimi. Come box() di composer.ts.
        if (unite) {
            val own = t?.takeIf { x -> steps.none { s -> norm(s) == norm(x) } }
            return Box(own?.takeIf { draft.isBlank() }, steps.filter { s -> s in all && !inDraft(draft, s) }.take(MAX + 1))
        }
        val field = all.first().takeIf { draft.isBlank() }
        return Box(field, all.filter { it != field && !inDraft(draft, it) }.take(MAX))
    }

    /**
     * Le azioni attuali e quelle vecchie (Franz, 08/10 20:50: «persistono anche se l'argomento è passato»). Quelle tolte a
     * mano (`dismissed`) non tornano; una che ricompare uguale nelle due risposte prima di questa, cioè in tre di fila, è
     * vecchia: sta in fondo, chiusa in una riga. `earlier` = le azioni delle risposte precedenti, dalla più recente.
     */
    data class Split(val fresh: List<String>, val old: List<String>)

    fun split(rows: List<String>, earlier: List<List<String>>, dismissed: Set<String>): Split {
        val gone = dismissed.map(::norm).toSet()
        val kept = rows.filter { norm(it) !in gone }
        val prev = earlier.take(STALE_AFTER - 1).map { l -> l.map(::norm).toSet() }
        val old = if (prev.size < STALE_AFTER - 1) emptyList() else kept.filter { r -> prev.all { norm(r) in it } }
        return Split(kept - old.toSet(), old)
    }

    /** Il testo con cui un'azione si ricorda come tolta: lo stesso confronto dei doppioni. */
    fun key(text: String): String = norm(text)

    /** Un testo già nel campo, a meno di maiuscole, spazi e punteggiatura. */
    fun inDraft(draft: String, text: String): Boolean = norm(text).let { it.isNotEmpty() && it in norm(draft) }

    /**
     * Una riga toccata col campo già scritto si accoda (Franz, 04/10 20:21): «fai X e poi prova dal vivo». La prima lettera
     * scende in minuscolo, tranne nelle sigle (CI, APK); la punteggiatura in fondo al testo di prima si toglie.
     */
    fun append(draft: String, step: String, then: String): String {
        val head = draft.trimEnd().trimEnd('.', ',', ';', ':').trimEnd()
        if (head.isEmpty()) return step
        val tail = if (step.length > 1 && step[0].isUpperCase() && step[1].isLowerCase()) step[0].lowercase() + step.substring(1) else step
        return "$head $then $tail"
    }

    private fun norm(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
}
