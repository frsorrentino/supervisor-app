package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.ProofStep
import it.pixelbox.cmwatch.contract.ProofSteps

/**
 * Le tappe della prova su un filo (voce 5 della prima proposta di animazioni, app-animazioni-passi-26-11, contratto 1.162): Test,
 * CI, Pre-release, Prova del compito in verifica di una sessione. Il filo si riempie fino alla tappa a cui si è arrivati, le tappe
 * passate sono spunte, quella in corso ha l'arco che gira, una fallita è rossa. Uguale sul web (web/src/lib/passiProva.ts).
 */
object PassiProva {
    enum class Look { DONE, NOW, FAILED, TODO }

    fun look(s: ProofStep): Look = when (s.state) { "ok" -> Look.DONE; "run" -> Look.NOW; "ko" -> Look.FAILED; else -> Look.TODO }

    /** Fin dove arriva il filo: la prima tappa non passata (tutte passate = l'ultima). */
    fun reach(items: List<ProofStep>): Int = items.indexOfFirst { it.state != "ok" }.let { if (it < 0) (items.size - 1).coerceAtLeast(0) else it }

    /** Il filo pieno da 0 a 1, dalla prima tappa all'ultima. */
    fun fill(items: List<ProofStep>): Float = if (items.size <= 1) 1f else reach(items).toFloat() / (items.size - 1)

    /**
     * app-pulsanti-ci-prova-30-11, variante B «Il filo» (Franz 30/11 22:46, «i 2 pulsanti non mi convincono»; 22:56, «CI e Prova non
     * sono chiari come testi e aspetto»; 01/12 dal telefono: «va bene b ma aggiungerei un punto precedente anche se sarà sempre già
     * fatto, 3 punti sono più chiari di 2»): tre punti piccoli su un filo sottile e sotto i nomi in parole intere. Il primo è il lavoro
     * della sessione, sempre fatto quando c'è una prova, salvo i suoi test che girano o sono falliti. Il secondo è la build, la CI e la
     * pre-release insieme: verde quando la si può installare. Il terzo è la prova di Franz. Una chiave che il relay aggiungerà conta
     * nella build, perché sta fra il lavoro e la prova. Il colore dice di chi è il turno: verde passato, blu in corso, rosso fallito,
     * ambra con la mano tocca a te, grigio da fare. Per la prova «run» vuol dire che una prova è aperta e aspetta la persona (contratto
     * 1.162): ambra, non «in corso». Uguale sul web (web/src/lib/passiProva.ts).
     */
    enum class Tone { DONE, RUN, FAILED, YOU, TODO }

    enum class Kind { WORK, BUILD, PROOF }

    data class Point(val kind: Kind, val tone: Tone)

    /** I punti del filo: il lavoro, la build se il relay manda una sua tappa, la prova se c'è; nessuno senza tappe. */
    fun points(steps: ProofSteps?): List<Point> {
        val items = steps?.items?.takeIf { it.isNotEmpty() } ?: return emptyList()
        val test = items.filter { it.key == "test" }
        val build = items.filter { it.key != "test" && it.key != "proof" }
        val proof = items.firstOrNull { it.key == "proof" }
        val work = when {
            test.any { it.state == "ko" } -> Tone.FAILED
            test.any { it.state == "run" } -> Tone.RUN
            else -> Tone.DONE
        }
        return buildList {
            add(Point(Kind.WORK, work))
            if (build.isNotEmpty()) add(Point(Kind.BUILD, group(build)))
            proof?.let { add(Point(Kind.PROOF, when (it.state) { "ok" -> Tone.DONE; "ko" -> Tone.FAILED; "run" -> Tone.YOU; else -> Tone.TODO })) }
        }
    }

    /** Più tappe in un punto: rosso se una è fallita, verde se tutte sono passate, in corso se una gira o è già passata, se no da fare. */
    private fun group(xs: List<ProofStep>): Tone = when {
        xs.any { it.state == "ko" } -> Tone.FAILED
        xs.all { it.state == "ok" } -> Tone.DONE
        xs.any { it.state == "run" || it.state == "ok" } -> Tone.RUN
        else -> Tone.TODO
    }

    /** Fin dove arriva il verde sul filo, da 0 a 1: al primo punto non passato; tutti passati, pieno. */
    fun filled(ps: List<Point>): Float {
        if (ps.size <= 1) return 1f
        val i = ps.indexOfFirst { it.tone != Tone.DONE }
        return if (i < 0) 1f else i.toFloat() / (ps.size - 1)
    }

    /** Il punto diventato quello di adesso (in corso o tocca a te) fa il pop: gli altri restano fermi. */
    fun current(t: Tone): Boolean = t == Tone.RUN || t == Tone.YOU

    /** La riga sotto il filo: quale tappa e in che stato; null senza tappe. */
    enum class Say { RUNNING, FAILED, TODO, ALL_DONE }
    data class Line(val say: Say, val label: String)

    fun line(steps: ProofSteps?): Line? {
        val items = steps?.items?.takeIf { it.isNotEmpty() } ?: return null
        items.firstOrNull { it.state == "ko" }?.let { return Line(Say.FAILED, it.label) }
        items.firstOrNull { it.state == "run" }?.let { return Line(Say.RUNNING, it.label) }
        items.firstOrNull { it.state != "ok" }?.let { return Line(Say.TODO, it.label) }
        return Line(Say.ALL_DONE, "")
    }
}
