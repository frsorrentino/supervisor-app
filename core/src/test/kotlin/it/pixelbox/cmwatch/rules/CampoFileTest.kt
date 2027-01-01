package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/**
 * app-note-supervisor-01-01: dove va il testo scritto quando c'è una domanda, e un file di 0 byte. Gli stessi casi del web
 * (campo-cases.json e file-cases.json, letti anche da web/src/lib/campoFile.test.ts).
 */
class CampoFileTest {
    private fun cases(name: String) = Json.parseToJsonElement(javaClass.getResource("/$name")!!.readText()).jsonArray.map { it.jsonObject }
    private fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.contentOrNull

    private fun session(c: JsonObject): Session {
        val q = (c["domanda"] as? JsonObject)?.let { d ->
            Question(
                "q1", QuestionKind.PERMISSION, "Procedo?", listOf(Option(1, "Sì"), Option(2, "No")), Tier.MEDIUM, 0,
                foot = d["foot"]?.jsonArray?.map { it.jsonPrimitive.content }, unreadable = d["unreadable"]?.jsonPrimitive?.boolean ?: false,
            )
        }
        return Session(id = "1", name = "prova", account = "a", project = "p", state = SessionState.valueOf(c.str("stato")!!.uppercase()), since = 0, question = q)
    }

    @Test fun textGoesWhereTheQuestionTakesIt() = cases("campo-cases.json").forEach { c ->
        assertEquals(c.str("caso"), c.str("atteso"), PhonePrimary.target(session(c), c.str("testo")!!)?.name?.lowercase())
    }

    /** «Invia» è spento proprio quando c'è un testo e non ha dove andare. */
    @Test fun sendIsOffWhenTheTextHasNowhereToGo() = cases("campo-cases.json").filter { it.str("testo")!!.isNotBlank() }.forEach { c ->
        val s = session(c); val off = c.str("atteso") == null
        assertEquals(c.str("caso"), off, PhonePrimary.composer(s, c.str("testo")!!, listOf("interrupt")) == PhonePrimary.Composer.NONE)
        assertEquals(c.str("caso"), off, PhonePrimary.locked(s))
    }

    /** «@nome testo» dalla master va a un'altra sessione: la domanda di questa non lo ferma. */
    @Test fun aMentionIsNotStoppedByTheQuestion() {
        val s = session(cases("campo-cases.json").first { it.str("atteso") == null })
        assertEquals(PhonePrimary.Composer.SEND_TONAL, PhonePrimary.composer(s, "@blog ciao", null, elsewhere = true))
    }

    @Test fun anEmptyFileIsSaidBeforeAnythingElse() = cases("file-cases.json").forEach { c ->
        val share = Share(maxBytes = 1 shl 20, any = true)
        assertEquals(c.str("caso"), c.str("atteso"), ShareLimits.incoming(c.str("mime"), c["byte"]!!.jsonPrimitive.long, share).name.lowercase())
    }

    /** Vuoto viene prima anche di un relay che non prende altri file; una dimensione sconosciuta non è vuota. */
    @Test fun emptyComesFirstAndUnknownIsNotEmpty() {
        assertEquals(ShareLimits.Incoming.EMPTY, ShareLimits.incoming("application/pdf", 0, null))
        assertEquals(ShareLimits.Incoming.FILE, ShareLimits.incoming("application/pdf", -1, Share(maxBytes = 1 shl 20, any = true)))
    }
}
