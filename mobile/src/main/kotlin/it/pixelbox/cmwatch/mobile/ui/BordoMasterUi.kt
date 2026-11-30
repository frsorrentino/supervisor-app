package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import it.pixelbox.cmwatch.rules.BordoMaster
import it.pixelbox.cmwatch.rules.MasterSheet

/**
 * Solo per i provini: il raggio fermo in questo punto del giro (il tempo in ms di [BordoMaster.posizione]), anche con le animazioni spente;
 * così l'immagine non dipende dall'ora. Null nell'app.
 */
internal val LocalBordoFermo = staticCompositionLocalOf<Long?> { null }

private val BordoColore = Color(BordoMaster.COLORE)
private val BordoCurva = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
/** La sfumatura del raggio da davanti a dietro: il colore del bordo con le opacità di [BordoMaster.LUCE], mai il nero trasparente. */
private val BordoLuce: Array<Pair<Float, Color>> = BordoMaster.LUCE.map { (x, a) -> x to BordoColore.copy(alpha = a) }.toTypedArray()

/**
 * app-bordo-master-27-11: il bordo della master, come nel mockup (dalla-master/bordo-master-2026-11-27/bordo-master.html; le regole in
 * [BordoMaster], le stesse del web). Un anello fermo di 1,5 dp, sempre; mentre la master lavora ([lavora]: il suo glifo «al lavoro») un
 * raggio corre lungo il bordo verso antiorario, un giro ogni 15 s, e si accende e si spegne in 240 ms con la curva cubic-bezier(.23, 1, .32,
 * 1); spegnendosi gira ancora. Il raggio è quello del Border Beam del web: una fascia diritta di 320 × 24 dp lungo la tangente del bordo nel
 * punto del giro, con la sfumatura lineare dal davanti al dietro, che colora solo l'anello. Un solo valore che si muove, il tempo nel giro,
 * letto nel disegno: la transizione infinita c'è solo mentre il raggio gira e le animazioni non sono spente, così da ferma la master non
 * tiene lo schermo a 120 Hz. Con le animazioni spente niente giro: mentre lavora l'anello sale al 35 %.
 * app-bordo-foglio-28-11 (Franz, variante B di dalla-master/bordo-foglio-28-11.html): non più sul campo ma attorno a tutto il foglio della
 * master ([MasterSheetBox]), alla riga, a metà e intero.
 * app-anello-angoli-28-11 (Franz 28/11 17:45, «quando la master è ingrandita, mantenesse le rotondità degli angoli»): un rettangolo solo coi
 * quattro angoli tondi di [MasterSheet.CORNER_DP] a ogni misura, attorno al foglio e al suo piede (il campo, l'avviso delle 5 ore e i pezzi
 * sopra il campo). Lo disegna il piede ([piedeFoglio]) sopra il foglio che gli sta sopra: [sopra] è l'altezza di adesso del foglio in px,
 * letta nel disegno, così anello e raggio seguono il foglio nello stesso fotogramma.
 * app-bordo-master-30-11 (Franz 30/11 11:35, «con la curvatura giusta»): gli angoli in basso sono di [MasterSheet.CORNER_BOTTOM_DP],
 * concentrici alla pillola del campo; quelli in alto restano di [MasterSheet.CORNER_DP]. Come sul web.
 */
@Composable
internal fun Modifier.bordoMaster(lavora: Boolean, sopra: () -> Float): Modifier {
    val fermo = LocalBordoFermo.current
    // Nei provini col raggio fermo ([LocalBordoFermo]) il raggio si disegna anche con le animazioni spente, fermo in quel punto.
    val ridotto = animationsOff() && fermo == null
    val gira = BordoMaster.gira(lavora, ridotto)
    val anello = BordoMaster.anello(lavora, ridotto)
    // La luce del raggio; il giro c'è finché è accesa, anche mentre si spegne.
    val luce = remember { Animatable(if (gira) 1f else 0f) }
    var corre by remember { mutableStateOf(gira && fermo == null) }
    LaunchedEffect(gira, fermo) {
        if (fermo != null) return@LaunchedEffect
        if (gira) { corre = true; luce.animateTo(1f, tween(BordoMaster.SFUMA_MS, easing = BordoCurva)) }
        else { luce.animateTo(0f, tween(BordoMaster.SFUMA_MS, easing = BordoCurva)); corre = false }
    }
    // Il punto del giro viene dall'orologio, come sul web: web e telefono mostrano il raggio nello stesso punto.
    val inizio = remember(corre) { System.currentTimeMillis() }
    val giro = if (corre) rememberInfiniteTransition(label = "bordo-master").animateFloat(
        0f, BordoMaster.GIRO_MS.toFloat(), infiniteRepeatable(tween(BordoMaster.GIRO_MS.toInt(), easing = LinearEasing)), label = "giro",
    ) else null
    return drawWithCache {
        val w = BordoMaster.SPESSORE_DP.dp.toPx()
        val bordo = foglio(size, w / 2f, MasterSheet.CORNER_DP.dp.toPx(), MasterSheet.CORNER_BOTTOM_DP.dp.toPx(), sopra())
        val misura = PathMeasure().apply { setPath(bordo, false) }
        val tratto = Stroke(width = w)
        val lungo = BordoMaster.RAGGIO_DP.dp.toPx()
        val mezza = BordoMaster.FASCIA_DP.dp.toPx() / 2f
        val fascia = Path()
        onDrawWithContent {
            drawContent()
            drawPath(bordo, BordoColore.copy(alpha = anello), style = tratto)
            val ms = when {
                fermo != null -> fermo.takeIf { lavora }
                giro != null -> inizio + giro.value.toLong()
                else -> null
            } ?: return@onDrawWithContent
            val accesa = if (fermo != null) 1f else luce.value
            if (accesa <= 0f || misura.length <= 0f) return@onDrawWithContent
            // Il punto del giro sul bordo, la direzione del bordo lì (in senso orario) e la sua normale: davanti, verso cui il raggio va
            // girando al contrario, il primo terzo della luce; dietro gli altri due.
            val d = BordoMaster.posizione(ms) * misura.length
            val p = misura.getPosition(d)
            val t = misura.getTangent(d)
            val n = Offset(-t.y, t.x) * mezza
            val davanti = p - t * (lungo * BordoMaster.CAPO)
            val dietro = p + t * (lungo * (1f - BordoMaster.CAPO))
            fascia.rewind()
            fascia.moveTo(davanti.x + n.x, davanti.y + n.y)
            fascia.lineTo(dietro.x + n.x, dietro.y + n.y)
            fascia.lineTo(dietro.x - n.x, dietro.y - n.y)
            fascia.lineTo(davanti.x - n.x, davanti.y - n.y)
            fascia.close()
            clipPath(fascia) {
                drawPath(bordo, Brush.linearGradient(*BordoLuce, start = davanti, end = dietro), alpha = accesa, style = tratto)
            }
        }
    }
}

/**
 * Il contorno di foglio e piede come percorso chiuso, sulla linea a metà dell'anello ([i] dal bordo): dalla cima del foglio, [sopra] px
 * sopra il piede, al fondo del piede ([s] è la misura del piede), con gli angoli tondi all'esterno di [alto] in alto e di [basso] in basso
 * (app-anello-angoli-28-11, prima quelli in basso erano diritti; app-bordo-master-30-11, in basso concentrici alla pillola del campo).
 * Come il CSS, se i raggi non ci stanno si riducono tutti dello stesso fattore. Parte dall'estremo sinistro del lato di sopra e gira in
 * senso orario, come `rect()` in CSS, così [BordoMaster.posizione] è lo stesso punto sul web e qui.
 */
private fun foglio(s: Size, i: Float, alto: Float, basso: Float, sopra: Float): Path {
    val sx = i
    val su = i - sopra
    val dx = s.width - i
    val giu = s.height - i
    val ra0 = (alto - i).coerceAtLeast(0f)
    val rb0 = (basso - i).coerceAtLeast(0f)
    val f = minOf(
        1f,
        if (ra0 + rb0 > 0f) (giu - su) / (ra0 + rb0) else 1f,
        if (maxOf(ra0, rb0) > 0f) (dx - sx) / (2f * maxOf(ra0, rb0)) else 1f,
    ).coerceAtLeast(0f)
    val ra = ra0 * f
    val rb = rb0 * f
    return Path().apply {
        moveTo(sx + ra, su)
        lineTo(dx - ra, su)
        if (ra > 0f) arcTo(Rect(dx - 2f * ra, su, dx, su + 2f * ra), -90f, 90f, false)
        lineTo(dx, giu - rb)
        if (rb > 0f) arcTo(Rect(dx - 2f * rb, giu - 2f * rb, dx, giu), 0f, 90f, false)
        lineTo(sx + rb, giu)
        if (rb > 0f) arcTo(Rect(sx, giu - 2f * rb, sx + 2f * rb, giu), 90f, 90f, false)
        lineTo(sx, su + ra)
        if (ra > 0f) arcTo(Rect(sx, su, sx + 2f * ra, su + 2f * ra), 180f, 90f, false)
        close()
    }
}
