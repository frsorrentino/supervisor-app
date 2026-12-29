package it.pixelbox.cmwatch.rules

/**
 * app-nascosta-condivisa-28-12 (Franz, 28/12 20:12: «ok nascondi ma opzionale»): mentre lo schermo del telefono è condiviso o registrato l'app
 * è nera per chi guarda. [accesa] è l'opzione delle Impostazioni. Android avvisa solo se l'app *si vede* in una ripresa: quando va dietro dice
 * di no anche a ripresa in corso. Perciò da dietro un «no» non basta a toglierla: decide [assestata], poco dopo il rientro.
 * Al rientro l'avviso arriva dopo i primi fotogrammi: da quando non si vede fino ad allora l'app resta [coperta] in ogni caso.
 */
data class Riservata(
    val accesa: Boolean,
    /** L'ultima cosa detta da Android. */
    private val vista: Boolean = false,
    private val inRipresa: Boolean = false,
    private val mostrata: Boolean = false,
    private val davanti: Boolean = false,
    /** Non si vede, o è appena tornata: se una ripresa c'è non si sa ancora. */
    private val incerta: Boolean = true,
) {
    /** Nera per chi guarda, con la riga in cima. */
    val nascosta: Boolean get() = accesa && inRipresa && !mostrata
    /** Le finestre fuori da ogni ripresa e schermata: [nascosta], più i momenti in cui non si sa. */
    val coperta: Boolean get() = nascosta || (accesa && incerta)

    fun ripresa(visibile: Boolean): Riservata = when {
        visibile -> copy(vista = true, inRipresa = true, incerta = false)
        davanti -> copy(vista = false, inRipresa = false, mostrata = false)
        else -> copy(vista = false, mostrata = false)
    }

    /** «Mostra»: fino alla fine di questa ripresa, o finché si esce dall'app (al rientro la ripresa può essere un'altra). */
    fun mostra(): Riservata = copy(mostrata = true)
    fun davanti(): Riservata = copy(davanti = true)
    fun dietro(): Riservata = copy(davanti = false)
    /** Non si vede più niente dell'app. */
    fun uscita(): Riservata = copy(incerta = true)

    /** Poco dopo il rientro: se Android non ha ridetto che l'app si vede, la ripresa è finita. */
    fun assestata(): Riservata = when {
        !davanti -> this
        vista -> copy(incerta = false)
        else -> copy(inRipresa = false, mostrata = false, incerta = false)
    }
}
