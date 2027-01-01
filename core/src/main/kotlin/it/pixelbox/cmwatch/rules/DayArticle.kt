package it.pixelbox.cmwatch.rules

/**
 * L'articolo italiano davanti al giorno del mese (app-articolo-date-01-01): «l'8» e «l'11» cominciano per vocale, e così si leggono anche
 * «08» e «11/01»; gli altri hanno «il». Come articolo.ts, con gli stessi casi.
 */
object DayArticle {
    private val BEFORE_A_DAY = Regex("""\b(il|del|dal|al) (?=(\d{1,2})(?!\d))""", RegexOption.IGNORE_CASE)

    fun il(day: Int): String = if (day == 8 || day == 11) "l'" else "il "

    /** La frase finita con l'articolo giusto: «scade il 8/1» diventa «scade l'8/1», «dal 11» «dall'11». Si usa sulle frasi con una data. */
    fun elide(text: String): String = BEFORE_A_DAY.replace(text) { m ->
        val word = m.groupValues[1]
        if (il(m.groupValues[2].toInt()) == "il ") m.value else if (word.equals("il", ignoreCase = true)) (if (word[0] == 'I') "L'" else "l'") else "${word}l'"
    }
}
