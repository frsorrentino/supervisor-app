package it.pixelbox.cmwatch.rules

/** L'articolo italiano davanti al giorno del mese: «l'8» e «l'11» cominciano per vocale, e così si leggono anche «08» e «11/01»; gli altri hanno «il». */
object DayArticle {
    fun il(day: Int): String = if (day == 8 || day == 11) "l'" else "il "
}
