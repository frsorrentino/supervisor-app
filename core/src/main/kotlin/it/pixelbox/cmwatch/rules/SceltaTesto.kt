package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.contract.TranscriptEntry

/** Che cosa si fa del testo di una chat scelto dalla persona, e che cosa si legge di quello scritto. Come web/src/lib/sceltaTesto.ts. */
object SceltaTesto {
    /** app-apri-url-selezione-22-12: l'indirizzo http(s) toccato dalla selezione [from, to), intero anche se ne prende un pezzo; null se nessuno. */
    fun urlAt(text: String, from: Int, to: Int): String? = Links.find(text).firstOrNull { it.first < to && from <= it.last }?.let(text::substring)

    data class Place(val block: Int, val from: Int, val to: Int)

    /**
     * Lo stesso quando della selezione si sa solo il testo (Compose non dà il posto): fra le occorrenze uguali decide `far`, quanto
     * ognuna è lontana dalla selezione sullo schermo («supervisor» sta sia in una frase sia in un indirizzo). Una selezione su più
     * blocchi non ne ha: vale il primo indirizzo che contiene.
     */
    fun urlOf(selected: String, blocks: List<String>, far: (Place) -> Float): String? {
        if (selected.isBlank()) return null
        val places = blocks.flatMapIndexed { b, t -> generateSequence(t.indexOf(selected)) { i -> t.indexOf(selected, i + 1) }.takeWhile { it >= 0 }.map { Place(b, it, it + selected.length) }.toList() }
        places.minByOrNull(far)?.let { p -> return urlAt(blocks[p.block], p.from, p.to) }
        val u = Links.find(selected).firstOrNull()?.let(selected::substring) ?: return null
        return blocks.flatMap { b -> Links.find(b).map(b::substring) }.firstOrNull { it.startsWith(u) || u.startsWith(it) } ?: u
    }

    data class Doing(val text: String, val raw: Boolean)

    /**
     * app-passi-leggibili-22-12 (Franz 22/12 18:17): la riga di stato dice che cosa fa la sessione, non il comando. Il relay toglie
     * `tool_note` quando lo stato supera il suo peso: allora la descrizione viene dall'ultimo passo della trascrizione, se è lo
     * stesso comando. `raw`: resta il comando.
     */
    fun doing(tool: String?, toolNote: String?, last: TranscriptEntry?): Doing? {
        toolNote?.trim()?.takeIf { it.isNotEmpty() }?.let { return Doing(it, false) }
        val t = tool?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        fun one(x: String?) = x.orEmpty().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
        val name = t.substringBefore(' ')
        val arg = one(t.removePrefix(name))
        val said = last?.note?.trim()?.substringBefore('\n')?.takeIf { it.isNotEmpty() }
        if (said != null && last.tool?.trim() == name && one(last.text).startsWith(arg)) return Doing(said, false)
        val ln = ChatTurns.stepLine(TranscriptEntry(id = "", role = "tool", tool = name, text = arg))
        return Doing("${ln.name} ${ln.arg}".trim(), true)
    }

    /**
     * app-riga-viva-ripetuta-24-12 (Franz 23/12 16:07): la riga di stato dice quello che l'ultimo passo mostra già nell'elenco. Conta
     * quello che il passo mostra (la descrizione, o nome e argomento); il relay può accorciare la sua. Un comando non ancora nell'elenco
     * non si ripete.
     */
    fun saysStep(doing: Doing?, last: TranscriptEntry?): Boolean {
        if (doing == null || last == null) return false
        fun one(x: String) = x.split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
        val ln = ChatTurns.stepLine(last)
        val said = one(doing.text).replace(Regex("\\s*(…|\\.{3})$"), "")
        return said.isNotEmpty() && one(if (ln.prose) ln.arg else "${ln.name} ${ln.arg}").startsWith(said)
    }

    /** app-play-miei-messaggi-22-12: di un messaggio della persona il testo scritto da lei, senza le citazioni della sessione. */
    fun own(text: String): String = Citazione.parts(text).filter { !it.quote }.joinToString("\n\n") { it.text }
}
