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
     * app-pulsanti-ci-prova-30-11 (Franz 30/11 22:46, «i 2 pulsanti non mi convincono»; 22:56, «CI e Prova non sono chiari come testi
     * e aspetto»), variante A «Riga di stato»: le tappe come una riga di testo, senza riquadri che sembrano tasti. Ogni tappa dice con
     * parole intere cosa è successo («Build verde») o cosa aspetta Franz («Da provare tu»), e il colore dice di chi è il turno: verde
     * passata, blu con la rotella in corso, rosso fallita, ambra con la mano tocca a lui, grigio da fare. Per la prova «run» vuol dire che
     * una prova è aperta e aspetta la persona (contratto 1.162): ambra, non «in corso». Provvisoria: partita il 01/12 col via della master
     * mentre Franz non aveva ancora scelto fra A, B e C; se sceglie un'altra si rifà. Uguale sul web (web/src/lib/passiProva.ts).
     */
    enum class Tone { DONE, RUN, FAILED, YOU, TODO }

    fun tone(s: ProofStep): Tone = when (s.state) {
        "ok" -> Tone.DONE
        "ko" -> Tone.FAILED
        "run" -> if (s.key == "proof") Tone.YOU else Tone.RUN
        else -> Tone.TODO
    }

    /** Quale tappa: le quattro del contratto 1.162; OTHER per una chiave che il relay aggiungerà, detta col suo nome. */
    enum class Kind { TEST, BUILD, PRERELEASE, PROOF, OTHER }

    fun kind(s: ProofStep): Kind = when (s.key) { "test" -> Kind.TEST; "ci" -> Kind.BUILD; "prerelease" -> Kind.PRERELEASE; "proof" -> Kind.PROOF; else -> Kind.OTHER }

    /** La tappa diventata quella di adesso (in corso o tocca a te) fa il pop: le altre restano ferme. */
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
