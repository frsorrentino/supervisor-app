package it.pixelbox.cmwatch.rules

import kotlin.math.roundToInt

/**
 * app-barra-ibrida-28-11 (Franz 28/11, H1 di dalla-master/barra-ibrida-28-11.html; la barra C sottile di app-barra-stato-28-11 era «troppo
 * stretta e non buona esteticamente»): sotto il titolo delle sessioni e del foglio aperto della master la capsula della riga di icone di
 * prima (IconRow: alta 50, la pillola elastica del Rubber dock, il nome sulla scheda aperta, i numeri), con dentro, dopo un separatore
 * sottile, lo stato: modello · effort, la quota delle 5 ore e l'anellino del contesto, che aprono Dettagli. Qui le regole che non sono
 * disegno, uguali sul web (web/src/lib/statusBar.ts): i colori e quanto si riduce lo stato con poco spazio, finché la riga ci sta (come fit()
 * del mockup): prima via l'effort, poi il testo più piccolo, poi il nome del modello (resta in Dettagli), infine le percentuali. Le icone
 * coi numeri restano sempre; mai a capo, mai tagliato. Franz, dal telefono: «non mi piace la batteria, oltre che non capisco cosa
 * rappresenti»: la quota è un orologio e «5h 11%», quanto è usato, come la pillola di Utilizzo; ambra dal 70 %, rossa dal 90 %.
 * Le misure sono in dp, come i px CSS del web.
 */
object StatusBar {
    /** I passi, uno dopo l'altro: tutto; senza effort; il testo più piccolo; senza il modello; senza le percentuali. */
    enum class Step { FULL, NO_EFFORT, SMALL, NO_MODEL, NO_PCT }

    /** Geist Mono: ogni carattere è largo 0,6 della sua altezza (misurato nel browser, uguale a 400 e a 500). */
    const val ADV = 0.6f

    /**
     * Lo stato: 15 sp, e 14 dal passo SMALL; fra modello, quota e anellino 16, poi 12. app-barra-leggibile-28-11 (Franz 28/11 21:54, «la
     * barra notifiche, per le icone e lo stato, è un po' troppo scuro e difficile da leggere, in particolare nello stato. Meglio anche un po'
     * più grande»): mai sotto 14 (prima 11 e 10, più piccolo delle icone); gli spazi come la variante C di dalla-master/barra-senza-capsula.html
     * (prima 9 e 6).
     */
    // app-barra-leggibile-28-11, prova 1486 (Franz 28/11 23:08, «barra notifiche: un po' troppo, serve via di mezzo, leggermente più piccole e
    // grigio poco meno chiaro»): a metà strada fra la 0.2.2477 e la 0.2.2483, il testo a 14 e 13, gli spazi 12 e 8 (sulla griglia di 4).
    const val TEXT = 14f
    const val TEXT_SMALL = 13f
    const val ITEM_GAP = 12f
    const val ITEM_GAP_SMALL = 8f

    /**
     * Il tocco dello stato, che apre Dettagli: 6 prima e 6 in fondo. app-barra-senza-capsula-28-11 (Franz 28/11 22:04, «ok con riga», variante
     * C): niente più capsula né separatore (prima 4 di margine, la riga da 1 e 10 dopo).
     */
    const val SEP = 6f
    const val END = 6f

    /** L'orologio della quota e l'anellino del contesto, da 15 come nella variante C (prima 12); fra il glifo e il suo testo 5 (prima 3). */
    // app-barra-leggibile-28-11, prova 1486: l'orologio e l'anellino da 14, a 4 dal loro testo.
    const val GLYPH = 14f
    const val GLYPH_GAP = 4f

    /**
     * La riga: i margini del titolo, 12 nelle sessioni ([ROW_PAD]) e 16 nel foglio della master ([SHEET_PAD]). app-barra-senza-capsula-28-11:
     * senza capsula la prima icona sta sul margine (la scheda, larga coi suoi 7 per lato, comincia 7 prima, [TAB_PAD]) e il testo dello
     * stato finisce sul margine (il suo tocco va 6 oltre, [END]). La riga è alta 44, la pillola da 40 al centro, e sotto la linea sottile.
     */
    const val ROW_PAD = 12f
    const val TAB_PAD = 7f
    const val ROW_H = 44f
    /**
     * app-barra-larga-28-11 (Franz 28/11 19:43, «la barra delle notifiche facciamola sempre width 100% con allineamento icone a sinistra e
     * stato a destra»): le schede a sinistra e lo stato a destra, lo spazio libero in mezzo. Nelle sessioni i margini restano 12, come il
     * campo; app-testata-spazi-28-11: nel foglio della master 16, allineata al glifo del titolo (app-barra-senza-capsula-28-11: la prima icona).
     */
    const val SHEET_PAD = 16f

    /** Un margine per gli arrotondamenti del disegno: meglio un passo prima che un testo che tocca il bordo. */
    const val SAFE = 2f

    /**
     * app-barra-leggibile-28-11, app-barra-senza-capsula-28-11: senza capsula la barra sta sul fondo del foglio (V3.S1) o della pagina (V3.Bg).
     * Prova 1486 (Franz 23:08, «un po' troppo, serve via di mezzo»): i grigi a metà strada fra la 0.2.2477 (tutto Tx2, #9B9B9B) e la 0.2.2483
     * (testo Tx, icone #D5D5D5, glifi #C9C9C9): il testo dello stato e i numeri Tx al 50 % col grigio Tx2 ([TEXT_MIX], #C5C5C5, 10,9:1 sul
     * foglio), le icone al 35 % ([ICON_MIX], #B8B8B8, 9,5:1), i glifi al 30 % ([GLYPH_MIX], #B4B4B4, 9,1:1). L'ambra e il rosso, dal 70 % e
     * dal 90 %, tornano i token, V3.Wait e V3.Red: la soglia ora è 4,5:1 (la richiesta di Franz vince sul 7:1 della scheda), e ci stanno anche
     * di giorno (il più basso, il rosso sulla pagina di giorno, 4,8:1; di notte il rosso 6,2:1).
     */
    const val TEXT_MIX = 0.5f
    const val ICON_MIX = 0.35f
    const val GLYPH_MIX = 0.3f
    /** Il binario dell'anellino del contesto: S3 spinto verso Tx2 del 22 % (#3D3D3D di notte, come la variante C). */
    const val TRACK_MIX = 0.22f

    /** Il colore [a] (ARGB) spinto verso [b] di [t], in sRGB come color-mix(in srgb) sul web; l'alfa resta quella di [a]. */
    fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, y: Int): Int = (x * (1f - t) + y * t).roundToInt().coerceIn(0, 255)
        return (a ushr 24 shl 24) or (ch(a shr 16 and 255, b shr 16 and 255) shl 16) or (ch(a shr 8 and 255, b shr 8 and 255) shl 8) or ch(a and 255, b and 255)
    }

    private fun channel(v: Int): Double { val c = v / 255.0; return if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4) }
    private fun luminance(c: Int): Double = 0.2126 * channel(c shr 16 and 255) + 0.7152 * channel(c shr 8 and 255) + 0.0722 * channel(c and 255)

    /** Il contrasto WCAG 2 fra due colori (ARGB, alfa ignorata), da 1 a 21. */
    fun contrast(a: Int, b: Int): Double {
        val x = luminance(a)
        val y = luminance(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }

    enum class Tone { NEUTRAL, WARN, ALERT }

    /** La quota delle 5 ore, quanto è usato: ambra dal 70 %, rossa dal 90 %. */
    const val QUOTA_WARN = 70
    const val QUOTA_ALERT = 90

    fun quotaTone(used: Int): Tone = when {
        used >= QUOTA_ALERT -> Tone.ALERT
        used >= QUOTA_WARN -> Tone.WARN
        else -> Tone.NEUTRAL
    }

    /** L'anellino del contesto è ambra dal 70 %, come il chip «Contesto N% · Handoff» (SessionBottom.CHIP_FROM). */
    fun ringTone(ctx: Int): Tone = if (ctx >= SessionBottom.CHIP_FROM) Tone.WARN else Tone.NEUTRAL

    /** Il testo della quota, «5h 11%», come la pillola di Utilizzo. */
    fun quotaText(used: Int): String = "5h $used%"

    /** Quello che lo stato scrive del modello: modello · effort; dal secondo passo il modello solo; dal quarto niente (resta in Dettagli). */
    fun modelText(model: String?, effort: String?, step: Step): String = when (step) {
        Step.NO_MODEL, Step.NO_PCT -> ""
        Step.FULL -> listOfNotNull(model, effort).filter { it.isNotEmpty() }.joinToString(" · ")
        else -> model.orEmpty()
    }

    /** Quello che mostra lo stato: modello ed effort; la quota delle 5 ore usata in % (null senza quota); il contesto in % (null senza). */
    data class Parts(val model: String?, val effort: String?, val used: Int?, val ctx: Int?)

    private fun mono(chars: Int, size: Float, scale: Float): Float = chars * ADV * size * scale

    /** La larghezza dello stato al passo [step]: il separatore, modello, quota e anellino coi loro spazi, il margine in fondo. */
    fun statusWidth(step: Step, p: Parts, scale: Float = 1f): Float {
        val small = step != Step.FULL && step != Step.NO_EFFORT
        val size = if (small) TEXT_SMALL else TEXT
        val pct = step != Step.NO_PCT
        val w = mutableListOf<Float>()
        val m = modelText(p.model, p.effort, step)
        if (m.isNotEmpty()) w += mono(m.length, size, scale)
        p.used?.let { u -> w += GLYPH + (if (pct) GLYPH_GAP + mono(quotaText(u).length, size, scale) else 0f) }
        p.ctx?.let { c -> w += GLYPH + (if (pct) GLYPH_GAP + mono("$c%".length, size, scale) else 0f) }
        if (w.isEmpty()) return 0f
        return SEP + END + w.sum() + (w.size - 1) * (if (small) ITEM_GAP_SMALL else ITEM_GAP)
    }

    /**
     * Quanto deve essere larga la riga per il passo [step], con le schede larghe [tabs] e i margini del titolo [pad] ([ROW_PAD] nelle
     * sessioni, [SHEET_PAD] nel foglio della master): la prima scheda comincia [TAB_PAD] prima del margine, il tocco dello stato finisce [END]
     * dopo.
     */
    fun needs(step: Step, tabs: Float, p: Parts, scale: Float = 1f, pad: Float = ROW_PAD): Float =
        pad - TAB_PAD + pad - END + tabs + statusWidth(step, p, scale) + SAFE

    /**
     * Il passo dello stato nella riga larga [width] dp, con le schede larghe [tabs] a riposo col nome più lungo aperto (così il passo non
     * cambia aprendo e chiudendo le schede) e la scala del testo di sistema [scale]: il primo che ci sta per intero; se non ci sta niente,
     * l'ultimo. Con «Opus 5 · high», «5h 11%» e «34%» lo stato è largo 257 a tutto, 198 senza effort, 181 col testo piccolo, 126 senza
     * modello, 48 coi soli glifi (app-barra-leggibile-28-11, prova 1486; nella 0.2.2483 282, 219, 202, 140, 54, nella 0.2.2477 214, 168, 153,
     * 111, 51). Nel foglio della
     * master ([SHEET_PAD]) la riga vuole 8 in più.
     * app-barra-leggibile-28-11: [tabs] sono le schede chiuse e [name] il nome più lungo con lo spazio davanti. Prima i numeri, poi i nomi, poi
     * il modello: finché lo stato coi numeri ci sta insieme al posto del nome più lungo, il passo più alto così, e il posto resta riservato
     * come prima (il passo non cambia aprendo le schede); se no lo stato senza modello, e il nome della scheda aperta si vede solo se ci sta
     * ([nameRoom]); se no i soli glifi. Coi numeri da 14 a 360 il posto del nome più lungo, 67, li toglieva anche a tendina chiusa.
     */
    fun step(width: Float, tabs: Float, p: Parts, scale: Float = 1f, pad: Float = ROW_PAD, name: Float = 0f): Step =
        Step.entries.firstOrNull { s -> s != Step.NO_PCT && needs(s, tabs + name, p, scale, pad) <= width }
            ?: if (needs(Step.NO_MODEL, tabs, p, scale, pad) <= width) Step.NO_MODEL else Step.NO_PCT

    /** app-barra-leggibile-28-11: quanto resta nella riga, al passo [step], per il nome della scheda aperta (col suo spazio davanti). */
    fun nameRoom(width: Float, tabs: Float, p: Parts, step: Step, scale: Float = 1f, pad: Float = ROW_PAD): Float =
        width - needs(step, tabs, p, scale, pad)

    /** La quota usata del contratto (in %), per [Parts.used]. */
    fun used(h5: Int?): Int? = h5?.let { (it.toFloat()).roundToInt().coerceIn(0, 100) }
}
