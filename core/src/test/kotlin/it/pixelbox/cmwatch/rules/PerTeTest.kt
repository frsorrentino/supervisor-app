package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ContractJson
import it.pixelbox.cmwatch.contract.WaitAction
import it.pixelbox.cmwatch.contract.WaitItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Il formato unico (app-formato-unico-12-11): gli stessi casi di web/src/lib/perTe.test.ts, dallo stesso file. */
class PerTeTest {
    private val cases = Json.parseToJsonElement(javaClass.getResource("/per-te-cases.json")!!.readText()).jsonObject
    private fun str(o: JsonObject, k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
    private fun action(o: JsonObject) = WaitAction(
        label = str(o, "label")!!, style = str(o, "style")!!, cmd = JsonObject(emptyMap()), textField = str(o, "text_field"),
        recommended = (o["recommended"] as? JsonPrimitive)?.boolean == true,
    )

    @Test fun main() = cases["main"]!!.jsonArray.forEach { c ->
        val o = c.jsonObject
        val got = PerTe.mainOf(o["actions"]!!.jsonArray.map { action(it.jsonObject) })
        val want = (o["out"] as? JsonObject)?.let { w -> PerTe.Main(w["index"]!!.jsonPrimitive.int, str(w, "label")!!, w["direct"]!!.jsonPrimitive.boolean, w["recommended"]!!.jsonPrimitive.boolean) }
        assertEquals(str(o, "name"), want, got)
    }

    @Test fun noActions() = assertNull(PerTe.mainOf(null))

    @Test fun voci() = cases["voci"]!!.jsonArray.forEach { c ->
        val o = c.jsonObject
        val waits = o["waits"]!!.jsonArray.map { it.jsonObject }.map { w ->
            WaitItem(id = str(w, "id")!!, label = str(w, "label")!!, session = str(w, "session"), title = str(w, "title"), text = str(w, "text").orEmpty(),
                description = str(w, "description"), at = w["at"]!!.jsonPrimitive.long, state = str(w, "state"))
        }
        val got = PerTe.voci(waits, str(o, "session")!!).map { v -> listOf(v.key, v.group.name.lowercase(), v.title, v.context) }
        val want = o["out"]!!.jsonArray.map { it.jsonObject }.map { w -> listOf(str(w, "key"), str(w, "group"), str(w, "title"), if (w["context"] is JsonNull) null else str(w, "context")) }
        assertEquals(str(o, "name"), want, got)
    }

    @Test fun aVoiceCarriesItsRequest() {
        val w = WaitItem(id = "w1", label = "reply", session = "a", text = "Sì?", at = 1, actions = listOf(WaitAction("sì", "option", JsonObject(emptyMap()))))
        val got = PerTe.voci(listOf(w), "a").single()
        assertEquals(PerTe.Main(0, "1 · sì", true), got.main)
        assertEquals("w1", got.wait.id)
        assertEquals(emptyList<PerTe.Pick>(), got.picks)
    }

    /** app-per-te-solo-scelte-26-12 (Franz 26/12 10:35): un tasto per ogni opzione di una scelta, gli stessi casi di perTe.test.ts. */
    @Test fun picks() = cases["picks"]!!.jsonArray.forEach { c ->
        val o = c.jsonObject
        val w = ContractJson.decodeWaits("""{"at": 1, "items": [${o["wait"]}]}""").items.single()
        val want = o["out"]!!.jsonArray.map { it.jsonObject }.map { p ->
            fun flag(k: String) = p[k]!!.jsonPrimitive.boolean
            PerTe.Pick(p["index"]!!.jsonPrimitive.int, str(p, "letter")!!, str(p, "label")!!, flag("direct"), flag("recommended"), flag("tap"))
        }
        assertEquals(str(o, "name"), want, PerTe.picksOf(w))
        assertEquals(str(o, "name"), want, PerTe.voceOf(w).picks)
        assertEquals(str(o, "name"), str(o, "advice"), PerTe.voceOf(w).advice?.option)
    }

    @Test fun labels() = assertEquals(
        listOf(PerTe.Group.ASPETTA, PerTe.Group.DECIDI, PerTe.Group.DECIDI, PerTe.Group.PROVA, PerTe.Group.DECIDI),
        listOf("reply", "decide", "choose", "verify", "altro").map(PerTe::groupOf),
    )

    /** app-riall-2-viste-16-11 (direzione A): Dalla master per sessione; gli stessi casi di perTe.test.ts, dalla fixture del relay. */
    private val rd = Json.parseToJsonElement(java.io.File("../contract/attese-rd-sample.json").readText()).jsonObject
    private val rdItems = it.pixelbox.cmwatch.contract.ContractJson.decodeWaits(rd["attese"].toString()).items

    @Test fun groupsBySessionOldestFirstLooseLast() {
        val g = PerTe.groupsOf(rdItems)
        assertEquals(listOf("win:alfa", "delta", null), g.map { x -> x.session })
        assertEquals(rdItems.size, g.sumOf { x -> x.voci.size })
        rd["state"]!!.jsonObject["sessions"]!!.jsonArray.forEach { e ->
            val o = e.jsonObject
            val t = o["tocca"]!!.jsonObject
            val name = o["name"]!!.jsonPrimitive.content
            assertEquals(name, t["prove"]!!.jsonPrimitive.int + t["decidi"]!!.jsonPrimitive.int + t["rispondi"]!!.jsonPrimitive.int, g.first { x -> x.session == name }.voci.size)
        }
        assertEquals(PerTe.voci(rdItems, "win:alfa"), g[0].voci)
    }

    @Test fun answeredLeaveAndAnEmptyGroupWithThem() {
        assertEquals(listOf("delta", null), PerTe.groupsOf(rdItems, setOf("w17f9a258a0", "wdd48019c59")).map { x -> x.session })
        assertEquals(emptyList<PerTe.Gruppo>(), PerTe.groupsOf(emptyList()))
    }

    @Test fun theAdviceOnTheRow() {
        val ok = PerTe.voceOf(rdItems.first { w -> w.id == "w17f9a258a0" })
        assertEquals(PerTe.Advice(true, null), ok.advice)
        // app-tieni-premuto-28-11: l'ok di «pubblica 1.4» pubblica, quindi si tiene premuto nella sua scheda e la riga la apre.
        assertEquals(PerTe.Main(0, "1 · Approva", false, true), ok.main)
        // Il Va di una prova resta un tocco sulla riga, col finale del cerchio verde.
        assertEquals(PerTe.Main(0, "Va", true, false, tap = true), PerTe.voceOf(rdItems.first { w -> w.id == "wdd48019c59" }).main)
        assertNull(PerTe.voceOf(rdItems.first { w -> w.id == "wdd48019c59" }).advice)
        val pick = PerTe.mainOf(listOf(act("no", "option"), act("sì", "option", true)))
        fun adv(a: it.pixelbox.cmwatch.contract.WaitAdvice?, m: PerTe.Main?) = PerTe.adviceOf(rdItems[0].copy(advice = a), m)
        assertEquals(PerTe.Advice(null, "2 · sì"), adv(it.pixelbox.cmwatch.contract.WaitAdvice("già provato"), pick))
        assertEquals(PerTe.Advice(false, null), adv(it.pixelbox.cmwatch.contract.WaitAdvice("x", approve = false), pick))
        assertEquals(PerTe.Advice(null, "Domani mattina"), adv(it.pixelbox.cmwatch.contract.WaitAdvice("x", option = "  Domani   mattina "), null))
        assertNull(adv(it.pixelbox.cmwatch.contract.WaitAdvice("solo il motivo"), null))
        assertNull(adv(null, pick))
    }
    private fun act(label: String, style: String, rec: Boolean = false) = WaitAction(label = label, style = style, cmd = JsonObject(emptyMap()), recommended = rec)
    // app-per-te-ordine-23-11 (contratto 1.160): le carte che bloccano un compito in alto, il resto nei gruppi. Come perTe.test.ts.
    private fun w(id: String, session: String, at: Long, blocking: Boolean? = null) =
        WaitItem(id, type = "carta", kind = "ok", label = "decide", labelText = "Decidi", session = session, task = id, text = id, at = at, state = "open", blocking = blocking)

    // app-scheda-compresi-24-12: la riga non mostra gli altri compiti dell'ok, quindi il suo tasto apre la scheda che li elenca.
    @Test fun anOkWithOtherTasksOpensItsCard() {
        fun w(also: List<it.pixelbox.cmwatch.contract.ApprovalAlso>?) = WaitItem(id = "w1", kind = "ok", label = "decide", task = "a", text = "Sì?", at = 1, also = also,
            actions = listOf(WaitAction("Approva", "primary", JsonObject(mapOf("op" to JsonPrimitive("approve"), "arg" to JsonPrimitive("a"))), recommended = true)))
        assertEquals(true, PerTe.voceOf(w(null)).main?.direct)
        val m = PerTe.voceOf(w(listOf(it.pixelbox.cmwatch.contract.ApprovalAlso("b")))).main
        assertEquals(false, m?.direct); assertEquals(false, m?.tap)
    }

    @Test fun blockingOnTopOldestFirstWithTheirSession() {
        val o = PerTe.splitBlocking(PerTe.groupsOf(listOf(w("a1", "albo", 100), w("a2", "albo", 200), w("s1", "shop", 300, true), w("a3", "albo", 50, true))))
        assertEquals(listOf("a3" to "albo", "s1" to "shop"), o.top.map { it.voce.key to it.session })
        assertEquals(listOf("albo" to listOf("a1", "a2")), o.groups.map { g -> g.session to g.voci.map { it.key } })
    }

    @Test fun beforeTheContractAllInGroups() {
        val groups = PerTe.groupsOf(listOf(w("a1", "albo", 100), w("s1", "shop", 300)))
        assertEquals(PerTe.Ordine(emptyList(), groups), PerTe.splitBlocking(groups))
    }
}
