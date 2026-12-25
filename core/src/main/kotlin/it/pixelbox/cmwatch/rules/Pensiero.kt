package it.pixelbox.cmwatch.rules

/**
 * Le parole mentre una sessione pensa (app-parole-pensiero-25-12): al posto di «sta pensando», una parola scherzosa al gerundio, senza
 * «sto», come quelle del terminale di Claude Code (Franz 25/12 01:30); i passi veri restano in prima persona. Il gemello di
 * web/src/lib/pensiero.ts: stesso elenco e stesso conto, provati sugli stessi casi (core/src/test/resources/pensiero-cases.json). La parola
 * viene dal nome della sessione, dall'inizio del turno e dalla finestra di 20 secondi: telefono, web e orologio dicono la stessa nello
 * stesso momento senza passarsela. Sono 67, un numero primo: con qualunque passo si girano tutte prima di ripetersi.
 */
object Pensiero {
    val PAROLE: List<String> = listOf(
        // pensare
        "rimuginando", "almanaccando", "arzigogolando", "lambiccandomi", "cogitando",
        "ruminando", "ponderando", "elucubrando", "filosofeggiando", "scervellandomi",
        "escogitando", "divagando",
        // confondersi
        "scombussolandomi", "raccapezzandomi", "ricomponendomi", "cincischiando", "tergiversando",
        "ciondolando", "farfugliando", "gingillandomi", "traccheggiando",
        // cucinare
        "impastando", "lievitando", "sobbollendo", "infornando", "soffriggendo",
        "montando a neve", "fermentando", "mantecando", "tagliando alla julienne", "filtrando il caffè",
        "sfogliando la cipolla", "girando il ragù",
        // gironzolare
        "gironzolando", "bighellonando", "zampettando", "andando a zigzag", "caracollando",
        "sgusciando", "camminando sulla luna", "volteggiando", "levitando", "girovagando",
        // armeggiare
        "armeggiando", "smanettando", "cesellando", "sbrogliando la matassa", "rammendando",
        "mettendo insieme i pezzi",
        // natura e scienza
        "germogliando", "cristallizzando", "covando l'idea", "facendo fotosintesi", "orbitando",
        "sublimando", "trasmutando", "impollinando", "ondeggiando",
        // spettacolo
        "gesticolando", "strimpellando", "strombazzando", "ancheggiando", "saltellando",
        "piroettando", "facendo baccano", "improvvisando in jazz", "pontificando",
    )

    private const val FINESTRA_S = 20

    /** `turn` = l'inizio del turno, `now` = adesso, in secondi. Coi puntini. */
    fun parola(session: String, turn: Long, now: Long): String {
        // FNV-1a a 32 bit sui byte UTF-8, uguale in TypeScript.
        val h = "$session|$turn".encodeToByteArray().fold(0x811c9dc5u) { a, b -> (a xor b.toUByte().toUInt()) * 0x01000193u }.toLong()
        val n = PAROLE.size
        val step = 1 + (h / n) % (n - 1)
        val k = ((now - turn).coerceAtLeast(0) / FINESTRA_S) % n
        return PAROLE[((h % n + k * step) % n).toInt()] + "…"
    }
}
