package it.pixelbox.cmwatch.transport

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.ResultGroup
import it.pixelbox.cmwatch.contract.ResultItem
import it.pixelbox.cmwatch.contract.ResultsPage
import it.pixelbox.cmwatch.contract.Work
import it.pixelbox.cmwatch.contract.WorkArea
import it.pixelbox.cmwatch.contract.WorkCounts
import it.pixelbox.cmwatch.contract.WorkFile
import it.pixelbox.cmwatch.contract.WorkWaits
import it.pixelbox.cmwatch.contract.WorksPage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * I lavori della demo (app-lavori-per-aree-27-12), dallo stesso file del web (demoWorks.ts): storefront per aree, blog e altre sotto i sei
 * lavori, pricing-page solo coi file, la master niente. Nomi inventati, coppie [italiano, inglese], tempi in secondi da adesso.
 */
object DemoWorks {
    @Serializable private class Waits(val on: String, val who: String, @SerialName("until_in") val untilIn: Long? = null, val text: List<String>? = null)
    @Serializable private class Row(
        val id: String, val area: List<String>? = null, val short: List<String>, val text: List<String>, val state: String, val place: Int? = null,
        val ago: Long? = null, val since: Long? = null, val chat: Long? = null, val waits: Waits? = null, val files: List<WorkFile> = emptyList(),
    )
    @Serializable private class Item(val id: String, val session: String, val title: List<String>, val kind: String, val path: String, val mime: String, val size: Long, val ago: Long)
    @Serializable private class Data(
        val sessions: Map<String, List<Row>> = emptyMap(), @SerialName("files_only") val filesOnly: List<String> = emptyList(),
        val areas: Map<String, List<List<String>>> = emptyMap(), val older: List<Item> = emptyList(), val fresh: List<Item> = emptyList(),
    )

    private val data: Data by lazy {
        runCatching { ContractJson.json.decodeFromString(Data.serializer(), DemoWorks::class.java.getResourceAsStream("demo-works.json")!!.bufferedReader().readText()) }.getOrDefault(Data())
    }

    private fun say(p: List<String>): String = if (java.util.Locale.getDefault().language == "it") p[0] else p[1]

    fun has(session: String): Boolean = session in data.sessions || session in data.filesOnly

    private fun groups(now: Long, seen: Set<String>): List<ResultGroup> {
        val fresh = data.fresh.map { it.id }.toSet()
        return (data.fresh + data.older).sortedBy { it.ago }.map { o ->
            val new = o.id in fresh && o.id !in seen
            val i = ResultItem(
                id = o.id, session = o.session, title = say(o.title), kind = o.kind, path = o.path, mime = o.mime, size = o.size, at = now - o.ago,
                version = 1, versions = 1, seenAt = if (new) null else now - o.ago + 60,
            )
            ResultGroup(title = i.title, session = o.session, kind = o.kind, at = i.at, versions = 1, unseen = new, items = listOf(i))
        }
    }

    /** `results` con `session=`: i file di quella sessione, i più nuovi per primi. */
    fun results(session: String, now: Long, seen: Set<String>): ResultsPage = groups(now, seen).filter { it.session == session }.let { g -> ResultsPage(g, g.count { it.unseen }) }

    /** `results` con `id=`: una consegna sola. */
    fun result(id: String, now: Long, seen: Set<String>): ResultsPage? = groups(now, seen).firstOrNull { g -> g.items.any { it.id == id } }?.let { ResultsPage(listOf(it)) }

    fun works(session: String, now: Long, seen: Set<String>): WorksPage {
        val own = results(session, now, seen).groups
        val known = own.flatMap { g -> g.items }.associateBy { it.id }
        val works = data.sessions[session].orEmpty().map { w ->
            Work(
                id = w.id, area = w.area?.let(::say), short = say(w.short), text = say(w.text), state = w.state, place = w.place,
                at = w.ago?.let { now - it }, since = w.since?.let { now - it }, chatAt = w.chat?.let { now - it },
                waits = w.waits?.let { x -> WorkWaits(x.on, x.who, x.untilIn?.let { now + it }, x.text?.let(::say)) },
                files = w.files.mapNotNull { f -> known[f.id]?.let { i -> f.copy(seen = i.seenAt != null) } },
            )
        }
        fun count(l: List<Work>) = WorkCounts(l.count { it.state == "done" }, l.count { it.state == "now" }, l.count { it.state == "queued" }, l.count { it.state == "waiting" }, l.count { it.state == "failed" })
        val areas = data.areas[session].orEmpty().map(::say).map { n -> count(works.filter { it.area == n }).let { c -> WorkArea(n, c.done, c.now, c.queued, c.waiting, c.failed) } }
        return WorksPage(now, session, count(works), areas, works, own.sumOf { it.items.size })
    }
}
