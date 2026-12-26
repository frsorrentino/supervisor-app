package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ResultGroup
import it.pixelbox.cmwatch.contract.ResultItem
import it.pixelbox.cmwatch.contract.ResultsPage
import it.pixelbox.cmwatch.contract.TranscriptFile

/**
 * «Da guardare» (app-da-guardare-02-11, mockup della master delle 08:16 approvato da Franz alle 16:44): i file che le sessioni
 * hanno consegnato con SendUserFile, dall'indice del relay (contratto 1.106). Qui il contenuto delle righe, uguale per telefono e
 * web (guardare.ts); le parole le mette l'app.
 */
object Guardare {
    enum class Kind { VIDEO, MOCKUP, IMAGE, DOCUMENT, OTHER }
    fun kind(k: String?): Kind = when (k) { "video" -> Kind.VIDEO; "mockup" -> Kind.MOCKUP; "image" -> Kind.IMAGE; "document" -> Kind.DOCUMENT; else -> Kind.OTHER }

    /**
     * Una riga: il titolo con la versione solo quando ce n'è più d'una («Film di Supervisor, versione 8»), sotto sessione, tipo,
     * durata in secondi interi per un video e ora; `unseen` accende il punto ambra.
     */
    data class Line(val title: String, val version: Int?, val session: String?, val kind: Kind, val seconds: Int?, val at: Long, val unseen: Boolean)

    fun line(i: ResultItem): Line = Line(
        i.title.trim().ifEmpty { i.path.substringAfterLast('/') }, i.version.takeIf { i.versions > 1 }, i.session?.trim()?.ifEmpty { null },
        kind(i.kind), i.durationS?.takeIf { kind(i.kind) == Kind.VIDEO && it > 0 }?.let { Math.round(it).toInt().coerceAtLeast(1) }, i.at, i.seenAt == null,
    )

    /** L'immagine da mostrare in piccolo: l'immagine stessa, o quella che accompagna un mockup; null per video e documenti. */
    fun thumb(i: ResultItem): TranscriptFile? = when (kind(i.kind)) {
        Kind.IMAGE -> TranscriptFile(i.path, i.mime, i.size)
        Kind.MOCKUP -> i.files.firstOrNull { it.mime?.startsWith("image/") == true } ?: TranscriptFile(i.path, i.mime, i.size).takeIf { i.mime?.startsWith("image/") == true }
        else -> null
    }

    /** Il file da aprire: per un mockup l'immagine se c'è (si guarda), altrimenti il file stesso. */
    fun main(i: ResultItem): TranscriptFile = TranscriptFile(i.path, i.mime, i.size)

    /**
     * Gli altri file della stessa consegna (app-carta-immagini-26-11: un SendUserFile con un HTML e otto PNG mostrava solo il primo PNG):
     * tutti, in ordine, tranne quello già in grande e il file principale quando c'è già «Apri il file». Vuota con un file solo.
     */
    fun others(i: ResultItem): List<TranscriptFile> {
        val k = kind(i.kind)
        val shown = (thumb(i) ?: main(i).takeIf { k == Kind.VIDEO })?.path
        val opened = i.path.takeIf { k != Kind.VIDEO && k != Kind.IMAGE }
        return (listOf(main(i)) + i.files).filter { it.path.isNotEmpty() }.distinctBy { it.path }.filter { it.path != shown && it.path != opened }
    }

    /**
     * La X della riga «Risultati» (app-risultati-x-05-11, Franz 05/11 23:59: «aggiungere la x per chiuderla, ma che comunque
     * ritorni al risultato successivo»): chiusa, si ricorda il risultato più recente della sessione; la riga torna quando ne
     * arriva uno diverso. Null senza risultati.
     */
    fun lastKey(line: SessionLine): String? = line.groups.flatMap { g -> g.items.map { it.at to it.id } + (g.at to g.title) }.maxByOrNull { it.first }?.let { (at, id) -> "$at/$id" }

    fun shown(line: SessionLine, closed: String?): Boolean = line.groups.isNotEmpty() && lastKey(line) != closed

    /** Nella sessione, la riga «Risultati»: i suoi lavori dalla pagina, il numero e l'ultimo («Film, versione 8»). */
    data class SessionLine(val groups: List<ResultGroup>, val latest: ResultItem?)
    fun ofSession(page: ResultsPage?, session: String): SessionLine {
        val gs = page?.groups.orEmpty().filter { it.session == session }
        // Solo un lavoro non visto fa da anteprima (Franz 03/11 19:54: «anche se visto tutto è rimasto Icona di Progress Bars»).
        return SessionLine(gs, gs.filter { it.unseen }.maxByOrNull { it.at }?.items?.firstOrNull())
    }

    /** Le versioni prima dell'ultima, che si aprono sotto «Versioni precedenti N». */
    fun older(g: ResultGroup): List<ResultItem> = g.items.drop(1)

    /**
     * app-risultati-visti-03-11 (Franz 03/11 15:26: «dovrebbero rimanere solo se effettivamente non li ho visti»): in elenco i lavori con
     * l'ultima versione non vista; quelli visti, dal relay o qui (`local`, il tocco su Visto prima della risposta), in fondo e chiusi.
     */
    data class Split(val fresh: List<ResultGroup>, val seen: List<ResultGroup>)
    fun splitSeen(groups: List<ResultGroup>, local: Set<String>): Split =
        groups.partition { g -> g.items.firstOrNull()?.let { it.seenAt == null && it.id !in local } == true }.let { (a, b) -> Split(a, b) }

    /**
     * app-per-te-solo-scelte-26-12: i non visti del riassunto dello stato che la pagina non ha (il relay la taglia a un tetto di byte, dai
     * più vecchi) tornano in fondo, dal più recente, così ognuno resta raggiungibile da «Risultati». Una versione più nuova di quella in
     * pagina va in testa al suo lavoro; una più vecchia è superata. Come withUnseen in guardare.ts.
     */
    fun withUnseen(groups: List<ResultGroup>, unseen: List<ResultItem>?): List<ResultGroup> {
        val out = groups.toMutableList()
        val have = groups.flatMap { g -> g.items.map { it.id } }.toSet()
        unseen.orEmpty().filter { it.id !in have }.sortedByDescending { it.at }.forEach { i ->
            val at = out.indexOfFirst { g -> g.title == i.title && g.session == i.session }
            if (at < 0) out += ResultGroup(title = i.title, session = i.session, kind = i.kind, at = i.at, versions = i.versions, unseen = true, items = listOf(i))
            else if (i.at > (out[at].items.firstOrNull()?.at ?: 0L)) out[at] = out[at].let { g -> g.copy(at = i.at, unseen = true, items = listOf(i) + g.items) }
        }
        return out
    }

    /** Un file aperto altrove nell'app (la chat): i risultati non visti che lo consegnano, da segnare visti. */
    fun seenByPath(items: List<ResultItem>, path: String): List<String> =
        items.filter { i -> i.seenAt == null && (i.path == path || i.files.orEmpty().any { f -> f.path == path }) }.map { it.id }

    /** La posizione di una nota: «36,7 s» col decimale solo se serve, «1:05» oltre il minuto. */
    fun pos(s: Double): String {
        val t = Math.round(s * 10) / 10.0
        if (t >= 60) { val n = t.toInt(); return "%d:%02d".format(n / 60, n % 60) }
        return if (t % 1.0 == 0.0) "${t.toInt()} s" else "${t.toInt()},${Math.round((t % 1.0) * 10)} s"
    }

    /** La nota parte vuota mai, e al massimo 2000 caratteri (contratto 1.106). */
    const val NOTE_MAX = 2000
    fun note(text: String): String? = text.trim().takeIf { it.isNotEmpty() }?.take(NOTE_MAX)
}
