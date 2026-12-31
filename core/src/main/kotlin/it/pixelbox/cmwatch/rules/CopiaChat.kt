package it.pixelbox.cmwatch.rules

/**
 * app-copia-elenchi-telefono-30-12 (Franz 30/12 12:12: «quando si copia e incolla la formattazione degli elenchi puntati e spazi non è
 * corretta»): il testo scelto in un messaggio, per «Copia» e «Cita». Sul telefono il segno di una voce è un testo suo, e Compose unisce i
 * testi scelti con un a capo: qui si ritrova da quali testi viene la selezione e la si riscrive a blocchi. La stessa regola di `copyText` in
 * web/src/lib/copiaChat.ts, casi in comune in copia-cases.json. Solo testo semplice: un campo di Android che riceve anche l'HTML ne fa stili
 * suoi, e il segno dell'elenco sparisce.
 */
object CopiaChat {
    sealed interface Block {
        data class P(val text: String) : Block
        data class H(val text: String) : Block
        /** `mark` null: la voce è presa da metà, e il suo segno non è stato scelto. */
        data class Li(val depth: Int, val mark: String?, val text: String) : Block
        data class Code(val text: String) : Block
        data class Table(val rows: List<List<String>>) : Block
        /** Il confine fra due messaggi. */
        data object Gap : Block
    }

    /** Che cos'è un testo disegnato nel messaggio. */
    sealed interface Role {
        data object P : Role
        data object H : Role
        data object Code : Role
        /** Il segno di una voce; la voce lo ripete nel suo [Item]. */
        data object Mark : Role
        data class Item(val depth: Int, val mark: String) : Role
        /** Una cella; con `head` la tabella è disegnata a schede, e dalla seconda colonna il testo comincia col titolo della colonna. */
        data class Cell(val table: Any, val row: Int, val col: Int, val head: List<String> = emptyList()) : Role
    }

    data class Spot(val text: String, val role: Role)

    // --- Dai blocchi al testo ---

    private fun lines(s: String) = s.trim().split('\n').map { it.trimEnd() }
    private fun cell(s: String) = s.trim().replace(Regex("\\s+"), " ")

    private fun tidy(blocks: List<Block>): List<Block> {
        val out = mutableListOf<Block>()
        blocks.forEach { b ->
            val full = when (b) {
                is Block.P -> b.text.isNotBlank()
                is Block.H -> b.text.isNotBlank()
                is Block.Li -> b.text.isNotBlank()
                is Block.Code -> b.text.isNotBlank()
                is Block.Table -> b.rows.isNotEmpty()
                Block.Gap -> out.isNotEmpty() && out.last() != Block.Gap
            }
            if (full) out += b
        }
        if (out.lastOrNull() == Block.Gap) out.removeAt(out.lastIndex)
        return out
    }

    fun text(blocks: List<Block>): String {
        val out = StringBuilder()
        var prev: Block? = null
        // I rientri aperti: la prima voce sta a zero, e nessuna scende di più di un gradino alla volta.
        val open = ArrayDeque<Int>()
        tidy(blocks).forEach { b ->
            val listed = b is Block.Li && b.mark != null
            val before = prev
            if (b != Block.Gap) {
                val near = listed && (before is Block.P || before is Block.H || before is Block.Li)
                if (out.isNotEmpty()) out.append(if (near) "\n" else "\n\n")
            }
            if (!listed) open.clear()
            when (b) {
                is Block.P -> out.append(lines(b.text).joinToString("\n"))
                is Block.H -> out.append(lines(b.text).joinToString("\n"))
                is Block.Code -> out.append(b.text)
                is Block.Table -> out.append(b.rows.joinToString("\n") { r -> r.joinToString("\t", transform = ::cell) })
                is Block.Li -> if (b.mark == null) out.append(lines(b.text).joinToString("\n")) else {
                    while (open.isNotEmpty() && open.last() >= b.depth) open.removeLast()
                    open.addLast(b.depth)
                    val pad = "  ".repeat(open.size - 1)
                    val mark = if (b.mark == "•") "- " else "${b.mark} "
                    out.append(pad).append(mark).append(lines(b.text).joinToString("\n" + pad + " ".repeat(mark.length)))
                }
                Block.Gap -> Unit
            }
            prev = b
        }
        return out.toString()
    }

    // --- Dal testo di Compose ai blocchi ---

    private data class Piece(val spot: Int, val from: Int, val to: Int)

    /** Il testo da copiare per la selezione `selected`, dati i testi del messaggio nell'ordine in cui si vedono; null se non viene da lì. */
    fun copied(selected: String, spots: List<Spot>): String? = pieces(selected, spots)?.let { text(blocks(it, spots)) }?.takeIf { it.isNotEmpty() }

    /**
     * I pezzi di cui è fatta la selezione: la fine di un testo, i testi interi che seguono, l'inizio dell'ultimo. Una riga che non è di
     * nessuno è un'etichetta dell'app («Copia», i salti ai titoli) e resta fuori; fra due letture vale quella che ne lascia fuori meno.
     */
    private fun pieces(selected: String, spots: List<Spot>): List<Piece>? {
        if (selected.isBlank()) return null
        spots.forEachIndexed { i, s -> s.text.indexOf(selected).let { at -> if (at >= 0) return listOf(Piece(i, at, at + selected.length)) } }
        var best: List<Piece>? = null
        var cost = Int.MAX_VALUE
        fun follow(first: Piece?, next: Int, at: Int, lost: Int) {
            val got = listOfNotNull(first).toMutableList()
            var j = next; var c = at; var n = lost
            while (c < selected.length && n < cost) {
                val t = spots.getOrNull(j)?.text
                val end = t != null && selected.length - c <= t.length && t.startsWith(selected.substring(c))
                if (end) { got += Piece(j, 0, selected.length - c); c = selected.length }
                else if (t != null && selected.startsWith(t, c) && selected.getOrNull(c + t.length) == '\n') { got += Piece(j, 0, t.length); c += t.length + 1; j++ }
                else { n++; c = selected.indexOf('\n', c).let { if (it < 0) selected.length else it + 1 } }
            }
            if (n < cost && got.isNotEmpty()) { best = got; cost = n }
        }
        val breaks = selected.indices.filter { selected[it] == '\n' }
        breaks.forEach { q ->
            val head = selected.substring(0, q)
            spots.forEachIndexed { i, s -> if (cost > 0 && s.text.endsWith(head)) follow(Piece(i, s.text.length - q, s.text.length), i + 1, q + 1, 0) }
        }
        // La selezione comincia in un'etichetta: il primo testo del messaggio è più giù.
        breaks.forEachIndexed { k, q ->
            if (k + 1 < cost) spots.forEachIndexed { i, s ->
                val rest = selected.length - q - 1
                if (rest > 0 && (selected.startsWith(s.text + "\n", q + 1) || (rest <= s.text.length && s.text.startsWith(selected.substring(q + 1))))) follow(null, i, q + 1, k + 1)
            }
        }
        return best
    }

    private fun blocks(pieces: List<Piece>, spots: List<Spot>): List<Block> {
        val out = mutableListOf<Block>()
        val many = pieces.count { spots[it.spot].role != Role.Mark } > 1
        var marked = false
        var i = 0
        while (i < pieces.size) {
            val p = pieces[i]; val s = spots[p.spot]; val text = s.text.substring(p.from, p.to)
            when (val r = s.role) {
                Role.P -> out += Block.P(text)
                Role.H -> out += Block.H(text)
                Role.Code -> out += Block.Code(text)
                Role.Mark -> Unit
                is Role.Item -> out += Block.Li(r.depth, r.mark.takeIf { p.from == 0 && (marked || many) }, text)
                is Role.Cell -> {
                    val cells = pieces.drop(i).takeWhile { (spots[it.spot].role as? Role.Cell)?.table == r.table }
                    out += table(cells, spots)
                    i += cells.size - 1
                }
            }
            marked = s.role == Role.Mark
            i++
        }
        return out
    }

    /** Le celle scelte, dalla prima all'ultima colonna toccata; una sola è un pezzo di testo. */
    private fun table(pieces: List<Piece>, spots: List<Spot>): Block {
        var titled = false
        var head = emptyList<String>()
        val cells = pieces.mapNotNull { p ->
            val s = spots[p.spot]; val r = s.role as Role.Cell
            head = r.head
            // «Ore: 2»: il titolo della colonna non è della cella.
            val label = if (r.head.isNotEmpty() && r.col > 0) r.head[r.col].length + 2 else 0
            if (p.from < label) titled = true
            val from = maxOf(p.from, label)
            if (from >= p.to) null else r to s.text.substring(from, p.to)
        }
        if (cells.size < 2) return Block.P(cells.firstOrNull()?.second.orEmpty())
        val cols = cells.minOf { it.first.col }..cells.maxOf { it.first.col }
        val rows = cells.groupBy { it.first.row }.toSortedMap().values.map { row -> cols.map { c -> row.firstOrNull { it.first.col == c }?.second.orEmpty() } }
        return Block.Table(if (titled) listOf(cols.map { head[it] }) + rows else rows)
    }
}
