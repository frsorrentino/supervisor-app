package it.pixelbox.cmwatch.rules

/**
 * Il corpo di una nota a pezzi (app-note-31-12): righe di testo, caselle e immagini, come le mostra il foglio. Ogni pezzo sono righe intere
 * del Markdown, quindi [Doc.text] ridà il testo com'era; ciò che il foglio non conosce resta fra le righe di testo.
 */
object NoteBlocks {
    private val BOX = Regex("^([ \\t]*[-*+] \\[)([ xX])](?:( )(.*))?$")
    private val SHORT = Regex("^\\[ ?] (.*)$")
    private val BULLET = Regex("^([ \\t]*[-*+] )(.*)$")
    private const val NEW = "- ["

    sealed interface Block { val key: Long; val raw: String }
    data class Words(override val key: Long, val text: String) : Block { override val raw get() = text }
    /** [lead] fino alla parentesi, [x] il segno com'è scritto; [bare]: vuota e senza lo spazio dopo la parentesi. */
    data class Check(override val key: Long, val text: String, val lead: String = NEW, val x: Char = ' ', val bare: Boolean = false) : Block {
        val done get() = x != ' '
        override val raw get() = "$lead$x]" + if (bare && text.isEmpty()) "" else " $text"
    }
    data class Image(override val key: Long, val name: String, override val raw: String) : Block

    /** Dove va il cursore dopo una modifica: il pezzo e la posizione nel suo testo. */
    data class Place(val key: Long, val cursor: Int)

    fun of(body: String): Doc = Doc(emptyList(), null, 0).run { var n = next; val b = read(body) { n++ }; Doc(b, null, n) }

    private fun read(text: String, key: () -> Long): List<Block> {
        val out = mutableListOf<Block>()
        for (l in text.split("\n")) {
            val m = BOX.matchEntire(l); val img = NoteText.imageOf(l); val last = out.lastOrNull()
            when {
                m != null -> out += Check(key(), m.groupValues[4], m.groupValues[1], m.groupValues[2][0], bare = m.groupValues[3].isEmpty())
                img != null -> out += Image(key(), img, l)
                last is Words -> out[out.lastIndex] = last.copy(text = last.text + "\n" + l)
                else -> out += Words(key(), l)
            }
        }
        return out
    }

    data class Doc(val blocks: List<Block>, val focus: Place?, internal val next: Long) {
        fun text(): String = blocks.joinToString("\n") { it.raw }

        private fun at(key: Long) = blocks.indexOfFirst { it.key == key }
        private fun with(i: Int, new: List<Block>, focus: Place?, next: Long, drop: Int = 1) =
            Doc(blocks.subList(0, i) + new + blocks.subList(i + drop, blocks.size), focus, next).joined()

        /** Due pezzi di testo vicini sono uno solo: resta la chiave del primo, e il cursore lo segue. */
        private fun joined(): Doc {
            val out = mutableListOf<Block>(); var f = focus
            for (b in blocks) {
                val last = out.lastOrNull()
                if (b is Words && last is Words) {
                    if (f?.key == b.key) f = Place(last.key, last.text.length + 1 + f.cursor)
                    out[out.lastIndex] = last.copy(text = last.text + "\n" + b.text)
                } else out += b
            }
            return Doc(out, f, next)
        }

        fun toggle(key: Long): Doc = copy(blocks = blocks.map { if (it is Check && it.key == key) it.copy(x = if (it.done) ' ' else 'x') else it }, focus = null)

        /** Il testo di un pezzo dopo un tasto o un incolla, col cursore in [cursor]. [focus] c'è solo se il cursore cambia pezzo. */
        fun edit(key: Long, text: String, cursor: Int): Doc {
            val i = at(key); if (i < 0) return this
            return when (val b = blocks[i]) {
                is Image -> this
                is Check -> {
                    if ('\n' !in text) return copy(blocks = blocks.toMutableList().also { it[i] = b.copy(text = text) }, focus = null)
                    if (text.isBlank()) return Words(b.key, "").let { with(i, listOf(it), Place(it.key, 0), next) }
                    var n = next; val ls = text.split("\n")
                    split(i, ls.mapIndexed { j, l -> if (j == 0) b.copy(text = l) else Check(n++, l, b.lead) }, ls.map { it.length }, cursor) { n }
                }
                is Words -> {
                    var n = next; var first = true
                    // La scorciatoia si legge prima: «[] » a inizio riga è una casella. Il cursore perde i segni che la riga non mostra più.
                    var seen = 0; var place: Place? = null; val out = mutableListOf<Block>()
                    for (l in text.split("\n")) {
                        val short = SHORT.matchEntire(l)?.groupValues?.get(1)
                        val piece = if (short != null) Check(-1, short) else read(l) { -1 }.single()
                        val last = out.lastOrNull()
                        val k = if (piece is Words && last is Words) last.key else if (first) b.key else n++
                        first = false
                        val shift = when (piece) { is Check -> l.length - piece.text.length; else -> 0 }
                        val base = if (piece is Words && last is Words) last.text.length + 1 else 0
                        when (piece) {
                            is Words -> if (last is Words) out[out.lastIndex] = last.copy(text = last.text + "\n" + l) else out += Words(k, l)
                            is Check -> out += piece.copy(key = k)
                            is Image -> out += piece.copy(key = k)
                        }
                        if (place == null && cursor <= seen + l.length) place = Place(k, base + (cursor - seen - shift).coerceAtLeast(0))
                        seen += l.length + 1
                    }
                    if (out.size == 1 && out[0] is Words) copy(blocks = blocks.toMutableList().also { it[i] = out[0] }, focus = null)
                    else with(i, out, place, n)
                }
            }
        }

        private fun split(i: Int, new: List<Block>, lengths: List<Int>, cursor: Int, next: () -> Long): Doc {
            var left = cursor; var j = 0
            while (j < lengths.lastIndex && left > lengths[j]) { left -= lengths[j] + 1; j++ }
            return with(i, new, Place(new[j].key, left.coerceIn(0, lengths[j])), next())
        }

        /** Cancellare dall'inizio di un pezzo: una casella torna riga, una riga si unisce alla casella di sopra. */
        fun back(key: Long): Doc {
            val i = at(key); if (i < 0) return this
            val b = blocks[i]
            if (b is Check) return with(i, listOf(Words(b.key, b.text)), Place(b.key, 0), next)
            val up = blocks.getOrNull(i - 1) as? Check ?: return this
            if (b !is Words) return this
            val line = b.text.substringBefore('\n'); val rest = if ('\n' in b.text) listOf(b.copy(text = b.text.substringAfter('\n'))) else emptyList()
            return with(i - 1, listOf(up.copy(text = up.text + line)) + rest, Place(up.key, up.text.length), next, drop = 2)
        }

        /** Il tasto dell'elenco sulla riga del cursore. */
        fun box(key: Long, cursor: Int): Doc {
            val i = at(key); if (i < 0) return boxAtEnd()
            val b = blocks[i]
            if (b is Check) return with(i, listOf(Words(b.key, b.text)), Place(b.key, cursor), next)
            if (b !is Words) return boxAtEnd()
            val at = cursor.coerceIn(0, b.text.length)
            val from = if (at == 0) 0 else b.text.lastIndexOf('\n', at - 1) + 1
            val to = b.text.indexOf('\n', at).let { if (it < 0) b.text.length else it }
            val line = b.text.substring(from, to); val m = BULLET.matchEntire(line)
            var n = next
            val new = listOfNotNull(
                b.text.substring(0, from).takeIf { from > 0 }?.let { Words(b.key, it.dropLast(1)) },
                Check(n++, m?.groupValues?.get(2) ?: line, m?.let { it.groupValues[1] + "[" } ?: NEW),
                b.text.substring(to).takeIf { it.isNotEmpty() }?.let { Words(n++, it.drop(1)) },
            )
            val c = new.first { it is Check } as Check
            return with(i, new, Place(c.key, (at - from - (line.length - c.text.length)).coerceAtLeast(0)), n)
        }

        fun boxAtEnd(): Doc {
            val last = blocks.lastOrNull(); val c = Check(next, "")
            return if (last is Words && (last.text.isEmpty() || last.text.endsWith("\n")))
                with(blocks.lastIndex, listOfNotNull(last.text.takeIf { it.isNotEmpty() }?.let { last.copy(text = it.dropLast(1)) }, c), Place(c.key, 0), next + 1)
            else Doc(blocks + c, Place(c.key, 0), next + 1)
        }

        fun remove(key: Long): Doc {
            val i = at(key); if (i < 0) return this
            val left = with(i, emptyList(), null, next)
            return if (left.blocks.isEmpty()) Doc(listOf(Words(next, "")), null, next + 1) else left
        }

        /** Un tocco sotto l'ultimo pezzo: si continua a scrivere, con una riga nuova se in fondo c'è una casella o un'immagine. */
        fun writeAtEnd(): Doc {
            val last = blocks.lastOrNull()
            // [next] avanza anche qui: lo stesso tocco due volte deve riportare il cursore due volte.
            if (last is Words) return copy(focus = Place(last.key, last.text.length), next = next + 1)
            return Doc(blocks + Words(next, ""), Place(next, 0), next + 1)
        }

        /** «Invio» nel titolo: ciò che stava dopo il cursore ([rest]) passa all'inizio del corpo, e si continua da lì. */
        fun fromTitle(rest: String): Doc {
            if (rest.isEmpty() && blocks.firstOrNull().let { it is Words && it.text.isEmpty() || it is Check }) return copy(focus = Place(blocks[0].key, 0), next = next + 1)
            val alone = text().isEmpty(); val head = Words(next, rest)
            return Doc(if (alone) listOf(head) else listOf(head) + blocks, Place(next, 0), next + 1).joined()
        }
    }
}
