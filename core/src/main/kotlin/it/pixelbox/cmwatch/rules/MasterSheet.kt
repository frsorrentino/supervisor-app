package it.pixelbox.cmwatch.rules

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Il foglio della master (app-posizioni-sistema-27-11 gruppo 4; proposta B «Foglio» in dalla-master/posizioni-2026-11-27, mockup
 * m/b-foglio.html): sale dal basso con tre misure, riga (la riga della master con il suo stato e ▶, e il campo: circa 170 dp con la
 * maniglia), metà e intera. Trascinato dalla maniglia o dalla sua riga segue il dito, oltre la riga e oltre l'intera con l'elastico;
 * al rilascio la velocità si proietta come nei fogli di iOS (decelerazione 0,998) e il foglio scatta alla misura più vicina al punto
 * proiettato, con la molla senza rimbalzo della master ([MasterGestures.land]). Il tocco sulla riga passa alla misura dopo
 * (riga → metà → intera → riga, come il mockup); Indietro, Esc e ↓ a campo vuoto riportano alla riga. Le misure sono altezze dal fondo
 * del posto che lo contiene, in dp (sul web in px CSS); le velocità in dp al secondo, positive verso l'alto. Le stesse regole sul web
 * (web/src/lib/masterSheet.ts).
 */
object MasterSheet {
    enum class Stop(val id: String) { ROW("row"), HALF("half"), FULL("full") }

    /** La riga prima di misurarla: la riga della master e il campo (app-maniglia-28-11: senza la fascia della maniglia, 24 dp in meno). */
    const val ROW_DP = 146f
    /**
     * app-foglio-master-testata-28-11 (Franz 28/11 14:37, «tra la master e l'header supervisor c'è un po' di spazio che non dovrebbe
     * esserci»): all'intera il foglio arriva alla barra dell'app, senza stacco; prima restavano 8 dp e sotto si vedeva una riga della home.
     */
    const val GAP_DP = 0f

    /**
     * app-bordo-master-30-11 (Franz 30/11 11:35, «vorrei che il bordo della master sia equidistante dal bordo del campo di testo, con la
     * curvatura giusta»): la pillola del campo sta a [FIELD_GAP_DP] dal bordo del piede a sinistra, a destra e in fondo (prima in fondo 10).
     * Le stesse regole sul web (web/src/lib/masterSheet.ts).
     */
    const val FIELD_GAP_DP = 12f
    /**
     * Il raggio dei quattro angoli del foglio, a ogni misura (app-anello-angoli-28-11: anche all'intera, e anche in basso). Era 22.
     * app-bordo-master-30-11: in basso concentrico alla pillola del campo, il suo raggio ([BordoMaster.ANGOLO_DP]) più la distanza,
     * 24 + 12 = 36; Franz 30/11 12:40, «usiamo lo stesso grado di arrotondamento anche agli angoli sopra della master»: lo stesso raggio
     * anche in alto, dove l'intestazione resta dentro la curva (a 16 dal bordo a sinistra, il chevron a 9 a destra, il contenuto da 4 a 8
     * sotto la cima). app-angoli-uniformi-03-12: il raggio unico ([Angoli.DP]) su tutti e quattro gli angoli, come colonne, schede e campo;
     * non più concentrico al campo.
     */
    const val CORNER_DP = Angoli.DP
    /**
     * app-player-sopra-campo-30-11 (Franz 30/11 14:56, «Sopra il campo»): nel foglio aperto il lettore della voce sta subito sopra il campo,
     * nel suo posto (la conversazione sale, niente resta coperto), a [FIELD_GAP_DP] dal bordo ai lati come il campo; i suoi angoli sono
     * concentrici a quelli del foglio, il raggio del foglio meno la distanza, come quelli del campo: 36 − 12 = 24. Le stesse regole sul web.
     * app-angoli-uniformi-03-12: il raggio unico, come il foglio (il campo dal 29/12 è una pillola, app-campo-pillola-29-12).
     */
    const val READER_CORNER_DP = Angoli.DP
    /** Fra il lettore e il campo sotto di lui la stessa distanza che fra il campo e il bordo. */
    const val READER_GAP_DP = FIELD_GAP_DP
    /**
     * app-anello-angoli-28-11 (Franz 28/11 17:45, «quando la master è ingrandita, mantenesse le rotondità degli angoli»): il foglio sta a 8 dp
     * dai lati e dal fondo, campo e avviso delle 5 ore compresi, così i quattro angoli tondi si vedono a ogni misura e l'anello della master
     * li gira tutti. In alto niente stacco ([GAP_DP]): all'intera il foglio tocca la barra dell'app e negli angoli tondi si vede quello che
     * c'è sotto la barra, come ai lati.
     */
    const val INSET_DP = 8f
    /**
     * app-colonne-master-aperta-02-12: sulla plancia la master è l'ultima colonna ([Plancia.withMaster]); in alto ha gli angoli delle altre
     * colonne (14 dp), in basso resta concentrica al campo ([CORNER_DP]). Come COLUMN_TOP della web. Dal 03/12 il raggio unico ([Angoli.DP]).
     */
    const val COLUMN_TOP_DP = Angoli.DP
    /**
     * Metà: il foglio alto il 62 % del posto. Era il 58 % del mockup approvato (m/b-foglio.html, `meta: H * .42`); con la barra di stato
     * (app-barra-stato-28-11) e la maniglia nella sua fascia (app-foglio-master-testata-28-11) la testata aperta è cresciuta di 39 dp, e
     * al 62 % alla conversazione della master tornano circa 200 dp a 360 × 780, fra la barra, i chip delle Azioni e il campo.
     */
    const val HALF_SHARE = 0.62f
    /** La decelerazione di iOS per millisecondo (UIScrollView.DecelerationRate.normal). */
    const val RATE = 0.998f
    /** L'elastico oltre la riga e oltre l'intera: la costante di UIScrollView. */
    const val RUBBER = 0.55f
    /** La preferenza unica, nelle preferenze «ui»: l'ultima misura del foglio. */
    const val PREF = "master_sheet"

    /** Le altezze delle tre misure. */
    data class Anchors(val row: Float, val half: Float, val full: Float) {
        fun of(s: Stop): Float = when (s) { Stop.ROW -> row; Stop.HALF -> half; Stop.FULL -> full }
    }

    /**
     * Le tre altezze dentro `avail` (l'altezza del posto, sotto la barra in alto): la riga è `row`, misurata; l'intera tutto meno lo
     * stacco; la metà il 62 % del posto ([HALF_SHARE]), mai sotto la riga né sopra l'intera. In un posto troppo basso coincidono con la riga.
     */
    fun anchors(avail: Float, row: Float, gap: Float = GAP_DP): Anchors {
        val r = max(0f, row)
        val full = max(r, avail - gap)
        val half = min(full, max(r, avail * HALF_SHARE))
        return Anchors(r, half, full)
    }

    /** Dove arriverebbe il foglio rallentando come iOS: posizione + (v / 1000) · 0,998 / (1 − 0,998), cioè v · 0,499 s. */
    fun project(pos: Float, v: Float, rate: Float = RATE): Float = pos + v / 1000f * rate / (1f - rate)

    /** La misura più vicina a un'altezza; a pari distanza la più bassa. */
    fun nearest(a: Anchors, h: Float): Stop {
        var best = Stop.ROW
        for (s in Stop.entries) if (abs(a.of(s) - h) < abs(a.of(best) - h)) best = s
        return best
    }

    /** Al rilascio: la misura più vicina al punto proiettato. */
    fun snap(a: Anchors, h: Float, v: Float): Stop = nearest(a, project(h, v))

    /** L'elastico di iOS: `over` dp oltre il bordo diventano meno, mai più di `dim`. */
    fun band(over: Float, dim: Float, k: Float = RUBBER): Float = if (over <= 0f || dim <= 0f) 0f else (1f - 1f / (over * k / dim + 1f)) * dim

    /** L'altezza col dito: libera fra `lo` e `hi`, oltre con l'elastico (`dim`: l'altezza del posto). */
    fun rubber(h: Float, lo: Float, hi: Float, dim: Float, k: Float = RUBBER): Float = when {
        h < lo -> lo - band(lo - h, dim, k)
        h > hi -> hi + band(h - hi, dim, k)
        else -> h
    }

    /** Il tocco sulla riga: alla misura dopo, e dall'intera di nuovo alla riga. */
    fun tap(s: Stop): Stop = when (s) { Stop.ROW -> Stop.HALF; Stop.HALF -> Stop.FULL; Stop.FULL -> Stop.ROW }

    /** ↑ sulla riga del foglio: una misura più su; dall'intera resta lì. */
    fun up(s: Stop): Stop = if (s == Stop.ROW) Stop.HALF else Stop.FULL

    /** La preferenza letta: una misura nota, altrimenti la riga. */
    fun read(raw: String?): Stop = Stop.entries.firstOrNull { it.id == raw } ?: Stop.ROW

    // app-posizioni-sistema-27-11, prova 1447 (Franz: «sembra quasi che si sta alzando solo l'header»; «una sfumatura verso il nero tra il
    // bordo della master superiore e la home e qualche animazione di movimento che fa comprendere bene l'azione di sovrapposizione»): il
    // foglio è un blocco solo, testata e conversazione insieme; la home dietro si vela e arretra mentre lui sale, e sopra il bordo c'è un'ombra.

    /**
     * app-barra-ibrida-28-11 (Franz 16:41, «non dispone in modo centrato il titolo o non stringe in altezza l'header per sfruttare lo
     * spazio avanzato»): aperto, senza l'ultimo esito, la riga del titolo si stringe di [max] («Master», ▶ e ⋮ al centro di una riga sola)
     * e la capsula sale sotto di lei. Cresce coi primi [max] di corsa dalla riga, così niente salta; la misura «riga» non cambia. In px.
     * app-testata-spazi-28-11 (Franz 28/11 20:02, «l'header della master ancora non mi sembra equilibrato, aggiungiamo un po' di padding?»):
     * 4 invece di 12, su una griglia di 4. La riga resta alta 52 e il suo contenuto, alto 44 come i tasti, comincia [HEAD_TOP_DP] sotto la
     * cima del foglio e aperto sale di 4; la parte che si muove le sale sotto di 4 e la capsula le sta subito sotto. Aperto: 16 sopra il
     * titolo, 12 fra il titolo e la capsula, 16 sotto la capsula; ai lati 16, la capsula allineata al glifo del titolo e il chevron a 16 dal
     * bordo destro. Alla riga titolo ed esito stanno a 12 dalla cima e dal campo. Prima: 10, 16, 8. app-barra-senza-capsula-28-11
     * (variante C): senza capsula la riga della barra è alta 44 ([StatusBar.ROW_H]), la pillola da 40 al centro, 12 sotto il titolo, e la
     * linea sottile subito sotto.
     */
    const val LIFT_DP = 4f
    /** app-testata-spazi-28-11: alla riga il contenuto della riga del titolo, alto 44, comincia 8 sotto la cima del foglio; aperto 4. */
    const val HEAD_TOP_DP = 8f

    /**
     * app-maniglia-28-11 (Franz 17:09, «ok, chevron nella riga del titolo»): al posto della maniglia, in fondo alla riga del titolo, un
     * chevron che guarda dove porta un tocco: su alla riga e a metà, giù all'intera; mentre il foglio si muove gira con l'altezza, di 180
     * gradi fra la metà e l'intera. In gradi.
     */
    fun chevron(a: Anchors, h: Float): Float =
        if (a.full <= a.half) (if (h >= a.full) 180f else 0f) else 180f * ((h - a.half) / (a.full - a.half)).coerceIn(0f, 1f)
    fun lift(a: Anchors, h: Float, max: Float): Float = (h - a.row).coerceIn(0f, max)

    /**
     * app-tastiera-foglio-28-11 (Franz 28/11 22:00, «la chiusura della tastiera abbassa anche la master per un momento»): la tastiera non muove
     * il foglio. Le misure si contano sul posto senza tastiera (il posto di adesso più la tastiera, [ime]), che non cambia mentre lei si apre e
     * si chiude; il foglio, alto [h] su quel posto, con la tastiera aperta è alto [h] meno [ime]: la sua cima resta dov'è e solo il campo,
     * sotto, segue la tastiera. Mai sotto la riga, che sta sopra il campo: alla riga il foglio sale e scende col campo. Sotto la riga
     * (l'elastico del dito) resta com'è. Prima le misure seguivano il posto a ogni fotogramma della tastiera e la molla le rincorreva:
     * all'intera la cima scendeva sotto la barra dell'app e tornava su.
     */
    fun withIme(h: Float, ime: Float, row: Float): Float = maxOf(minOf(h, row), h - maxOf(0f, ime))

    /** app-tastiera-foglio-28-11: la cima del foglio dall'alto del posto [box] di adesso, con la tastiera aperta di [ime] sotto il piede. */
    fun top(box: Float, ime: Float, h: Float, row: Float): Float = box - withIme(h, ime, row)

    /** Quanto è salito il foglio: 0 alla riga, 1 all'intera. Guida il velo, l'arretramento della home e l'ombra sopra il bordo. */
    fun progress(a: Anchors, h: Float): Float = if (a.full <= a.row) 0f else ((h - a.row) / (a.full - a.row)).coerceIn(0f, 1f)

    /** Il velo nero sulla home all'intera: 40 %. */
    const val DIM_MAX = 0.4f
    /** La home arretra fino a 0,96 all'intera, dal centro in alto. */
    const val RECEDE = 0.04f
    /** L'ombra sopra il bordo del foglio: nero che sfuma verso l'alto, dal 30 % alla riga al 55 % all'intera, alta SHADE_DP. */
    const val SHADE_MIN = 0.3f
    const val SHADE_MAX = 0.55f
    const val SHADE_DP = 40f

    data class Cues(val dim: Float, val scale: Float, val shade: Float)

    /**
     * Il velo sulla home, la sua scala e l'ombra sopra il bordo per l'avanzamento `p`. Con il movimento ridotto la home non arretra: restano
     * il velo e l'ombra, che non si muovono.
     */
    fun cues(p: Float, reduced: Boolean = false): Cues {
        val q = p.coerceIn(0f, 1f)
        return Cues(DIM_MAX * q, if (reduced) 1f else 1f - RECEDE * q, SHADE_MIN + (SHADE_MAX - SHADE_MIN) * q)
    }

    /**
     * La conversazione rigida (prova 1447): quanta tenerne ferma (px) all'inizio di un movimento, col foglio alto [h], partito da [from],
     * verso [to] (null quando lo tiene il dito). Dalla riga, dove non se ne vede niente, quanta se ne vedrà all'arrivo (col dito, alla misura
     * sopra): sale tutta insieme alla testata e il campo la copre finché non arriva. Altrimenti quanta se ne vede adesso: scendendo resta
     * rigida e passa sotto il campo; salendo si allunga col foglio e l'ultimo messaggio resta sopra il campo, perché sotto l'ultimo non c'è
     * altro da mostrare (alzarla tutta subito farebbe saltare quello che si vede). Da fermo torna alta quanto si vede.
     */
    fun freezeAt(a: Anchors, h: Float, from: Stop, to: Stop?): Float {
        val vis = { x: Float -> max(0f, x - a.row) }
        return if (h <= a.row + 0.5f) vis(a.of(to ?: up(from))) else vis(h)
    }

    /** Esc riporta sempre alla riga; ↓ solo a campo vuoto o col fuoco fuori dal campo. */
    fun toRow(key: String, inField: Boolean, fieldEmpty: Boolean): Boolean = key == "Escape" || (key == "ArrowDown" && (!inField || fieldEmpty))

    /** Distanza dall'arrivo e velocità della molla d'arrivo al tempo `t` (s): x(t) = (x0 + (v0 + ω·x0)·t)·e^(−ωt). */
    data class At(val x: Float, val v: Float)

    fun settleAt(from: Float, v: Float, w: Float, t: Float): At {
        val e = exp(-w * t)
        val b = v + w * from
        return At((from + b * t) * e, (b - w * (from + b * t)) * e)
    }
}
