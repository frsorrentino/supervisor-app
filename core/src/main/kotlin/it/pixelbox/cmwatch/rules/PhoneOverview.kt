package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.Event
import it.pixelbox.cmwatch.contract.State
import java.time.ZoneId

/**
 * La Panoramica del telefono (restyling 30/09): il brief dell'orologio con le sue regole. Anelli per account, «Adesso»,
 * domande, contesto, «Oggi», notte e ora dell'aggiornamento.
 */
object PhoneOverview {
    /** «l'8%» e «l'11%», non «il 8%»: come si leggono in italiano le cifre che iniziano per vocale (weekOriginsTitle nella web). */
    fun elidesArticle(p: Int): Boolean = p == 1 || p == 11 || p.toString().startsWith("8")

    /**
     * `pace` null senza almeno due campioni, senza l'ora della ripartenza o con un dato vecchio (si proietterebbe dal
     * passato): l'anello resta, il ritmo no. `weekResetAt`: quando si azzera la settimana, per la pillola come sul polso,
     * finché non è passata anche con un dato vecchio (Franz, 02/10 16:51); `stale`: la lettura del conto è vecchia.
     */
    data class Ring(
        val account: String, val personal: Boolean, val h5: Int?, val w7: Int?, val resetAt: Long?, val pace: QuotaHistory.Pace?,
        val weekResetAt: Long? = null, val stale: Boolean = false,
        /** Contratto 1.86: la settimana ora per ora e da dove viene (2A e 2B); null con un relay precedente. */
        val weekPoints: it.pixelbox.cmwatch.contract.WeekPoints? = null, val weekOrigins: it.pixelbox.cmwatch.contract.WeekOrigins? = null,
        /** app-quota-azzeramento-17-11: le ore lette, anche passate, per dire «azzerata» invece di niente. */
        val readResetH5: Long? = null, val readResetW7: Long? = null,
    )

    /**
     * La riga della quota nella home: con almeno un account aggiornato quelli non aggiornati non si mostrano, e l'altro
     * prende tutta la larghezza (segnalazione 05/10 20:54); se sono tutti vecchi restano, con «non aggiornata».
     */
    fun lineRings(rings: List<Ring>): List<Ring> = rings.filter { !it.stale }.ifEmpty { rings }

    /**
     * Il blocco Utilizzo aperto (app-quota-altro-account-22-12, Franz 21/12 20:58): ogni account letto resta, anche con la lettura
     * vecchia, col suo valore e «non aggiornata». Come `shown` in Utilizzo.svelte.
     */
    fun blockRings(rings: List<Ring>): List<Ring> = rings.filter { it.h5 != null || it.w7 != null }

    /**
     * Un altro account dello stesso tipo: allora si scrive il nome vero e non «Professionale». Guarda tutti gli account, anche quelli
     * che il blocco non mostra: `ospiti` prendeva il nome di quello di lavoro quando la lettura di questo era vecchia.
     */
    fun sameKind(r: Ring, all: List<Ring>): Boolean = all.count { it.personal == r.personal } > 1

    /** Una riga del contesto: le soglie della card delle misure, più modello ed effort come li legge il PC. */
    data class ContextRow(val name: String, val pct: Int, val tone: BriefCards.Tone, val model: String?, val effort: String?)

    data class Model(
        val rings: List<Ring>, val now: WorkPanel.Now, val questions: WorkPanel.Questions?,
        val contexts: List<ContextRow>, val today: List<DayBars.Bar>, val nightQueued: Int, val updated: WorkPanel.Updated,
    )

    /** Ordine e regola del reset di `PhoneBoard.quotaRows`: personale prima, nessuna ora da un dato vecchio o passato. */
    fun build(
        state: State, events: List<Event>, samples: Map<String, List<QuotaHistory.Sample>>, now: Long, zone: ZoneId, stale: Boolean,
    ): Model {
        val rings = PhoneBoard.quotaRows(state, now, dataStale = stale).map { row ->
            val q = state.quota.getValue(row.account)
            val pace = samples[row.account]?.takeIf { it.size >= 2 && row.resetAt != null && !stale && !row.stale }
                ?.let { QuotaHistory.pace(it, row.resetAt!!, now) }
            val weekReset = q.resetW7?.takeIf { it > now }
            Ring(row.account, row.personal, UtilizzoRules.fiveHourLive(q.h5, q.resetH5, q.stale, now), q.w7, row.resetAt, pace, weekReset, row.stale, q.w7Points, q.w7Origins, q.resetH5, q.resetW7)
        }
        val contexts = WorkPanel.contexts(state).map { c ->
            val s = state.sessions.first { it.name == c.name }
            ContextRow(c.name, c.pct, c.tone, ModelText.short(s.model), s.effort?.trim()?.takeIf { it.isNotEmpty() })
        }
        val updated = WorkPanel.Updated(((now - state.ts) / 60).toInt().coerceAtLeast(0), state.host, stale)
        return Model(
            rings, WorkPanel.now(state), WorkPanel.questions(state, now), contexts,
            DayBars.today(events, now, zone), state.night.queued, updated,
        )
    }
}
