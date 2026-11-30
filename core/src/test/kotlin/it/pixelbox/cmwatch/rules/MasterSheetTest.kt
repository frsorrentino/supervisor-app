package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.rules.MasterSheet.Stop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Il foglio della master (app-posizioni-sistema-27-11 gruppo 4): le tre misure, la proiezione di iOS, lo scatto, l'elastico, il tocco e
 * i tasti. Gli stessi casi di web/src/lib/masterSheet.test.ts.
 */
class MasterSheetTest {
    // Un telefono: sotto la barra in alto restano 700 dp; la riga misura 170.
    private val a = MasterSheet.anchors(700f, 170f)

    @Test fun `le tre misure, la riga misurata, la metà al 58 per cento del posto come nel mockup, tutto meno lo stacco`() {
        assertEquals(0.62f, MasterSheet.HALF_SHARE, 0f)
        assertEquals(170f, a.row, 0f)
        assertEquals(434f, a.half, 0.01f)
        assertEquals(0f, MasterSheet.GAP_DP, 0f)
        assertEquals(700f, a.full, 0f)
        val col = MasterSheet.anchors(736f, 170f)
        assertEquals(456.32f, col.half, 0.01f)
        assertEquals(736f, col.full, 0f)
    }

    @Test fun `in un posto basso la metà non scende sotto la riga e le misure coincidono`() {
        assertEquals(MasterSheet.Anchors(170f, 170f, 250f), MasterSheet.anchors(250f, 170f))
        assertEquals(MasterSheet.Anchors(170f, 170f, 170f), MasterSheet.anchors(150f, 170f))
        assertEquals(MasterSheet.Anchors(0f, 0f, 0f), MasterSheet.anchors(0f, -4f))
    }

    @Test fun `la proiezione di iOS, la velocità per 0,499 s`() {
        assertEquals(0.998f, MasterSheet.RATE, 0f)
        assertEquals(300f, MasterSheet.project(300f, 0f), 0.001f)
        assertEquals(799f, MasterSheet.project(300f, 1000f), 0.01f)
        assertEquals(-199f, MasterSheet.project(300f, -1000f), 0.01f)
    }

    @Test fun `senza slancio scatta alla misura più vicina, a pari distanza la più bassa`() {
        assertEquals(Stop.ROW, MasterSheet.nearest(a, 200f))
        assertEquals(Stop.HALF, MasterSheet.nearest(a, 320f))
        assertEquals(Stop.FULL, MasterSheet.nearest(a, 600f))
        assertEquals(Stop.ROW, MasterSheet.nearest(MasterSheet.Anchors(170f, 350f, 692f), 260f))
        assertEquals(Stop.HALF, MasterSheet.snap(a, 340f, 0f))
    }

    @Test fun `un colpo veloce salta la misura vicina, uno lento no`() {
        assertEquals(Stop.FULL, MasterSheet.snap(a, 180f, 1000f))
        assertEquals(Stop.HALF, MasterSheet.snap(a, 300f, 100f))
        assertEquals(Stop.ROW, MasterSheet.snap(a, 680f, -1200f))
        assertEquals(Stop.HALF, MasterSheet.snap(a, 620f, -400f))
        assertEquals(Stop.ROW, MasterSheet.snap(a, 120f, -3000f))
        assertEquals(Stop.FULL, MasterSheet.snap(a, 720f, 3000f))
    }

    @Test fun `l'elastico, libero fra la riga e l'intera, oltre sempre meno`() {
        assertEquals(400f, MasterSheet.rubber(400f, 170f, 692f, 700f), 0f)
        val below = MasterSheet.rubber(70f, 170f, 692f, 700f)
        assertTrue(below < 170f && below > 70f)
        assertEquals(MasterSheet.band(100f, 700f), 170f - below, 0.001f)
        val over = MasterSheet.rubber(800f, 170f, 692f, 700f)
        assertTrue(over > 692f && over < 800f)
        assertTrue(MasterSheet.band(200f, 700f) < 2f * MasterSheet.band(100f, 700f))
        assertTrue(MasterSheet.band(1e9f, 700f) <= 700f)
        assertEquals(0f, MasterSheet.band(0f, 700f), 0f)
        assertEquals(0f, MasterSheet.band(50f, 0f), 0f)
    }

    @Test fun `il tocco sulla riga passa alla misura dopo, freccia su sale fino all'intera`() {
        assertEquals(Stop.HALF, MasterSheet.tap(Stop.ROW))
        assertEquals(Stop.FULL, MasterSheet.tap(Stop.HALF))
        assertEquals(Stop.ROW, MasterSheet.tap(Stop.FULL))
        assertEquals(listOf(Stop.HALF, Stop.FULL, Stop.FULL), listOf(MasterSheet.up(Stop.ROW), MasterSheet.up(Stop.HALF), MasterSheet.up(Stop.FULL)))
    }

    @Test fun `Esc riporta alla riga, freccia giù solo a campo vuoto o fuori dal campo`() {
        assertTrue(MasterSheet.toRow("Escape", inField = true, fieldEmpty = false))
        assertTrue(MasterSheet.toRow("ArrowDown", inField = false, fieldEmpty = false))
        assertTrue(MasterSheet.toRow("ArrowDown", inField = true, fieldEmpty = true))
        assertFalse(MasterSheet.toRow("ArrowDown", inField = true, fieldEmpty = false))
        assertFalse(MasterSheet.toRow("ArrowUp", inField = false, fieldEmpty = true))
        assertFalse(MasterSheet.toRow("Enter", inField = false, fieldEmpty = true))
    }

    @Test fun `la preferenza, una misura nota, altrimenti la riga`() {
        assertEquals(Stop.HALF, MasterSheet.read("half"))
        assertEquals(Stop.FULL, MasterSheet.read("full"))
        assertEquals(Stop.ROW, MasterSheet.read("row"))
        assertEquals(Stop.ROW, MasterSheet.read(null))
        assertEquals(Stop.ROW, MasterSheet.read("compact"))
        assertEquals("master_sheet", MasterSheet.PREF)
    }

    // app-posizioni-sistema-27-11, prova 1447: il blocco rigido e la home che si vela e arretra.
    @Test fun `l'avanzamento va da 0 alla riga a 1 all'intera, e resta fra i due`() {
        assertEquals(0f, MasterSheet.progress(a, 170f), 0f)
        assertEquals(1f, MasterSheet.progress(a, a.full), 0f)
        assertEquals(0.5f, MasterSheet.progress(a, (170f + a.full) / 2f), 0.0001f)
        assertEquals(0f, MasterSheet.progress(a, 90f), 0f)
        assertEquals(1f, MasterSheet.progress(a, 900f), 0f)
        assertEquals(0f, MasterSheet.progress(MasterSheet.anchors(150f, 170f), 170f), 0f)
    }

    @Test fun `all'intera la home è velata al 40 per cento e arretra a 0,96, alla riga niente`() {
        assertEquals(0.4f, MasterSheet.DIM_MAX, 0f)
        assertEquals(0.04f, MasterSheet.RECEDE, 0f)
        assertEquals(MasterSheet.Cues(0f, 1f, MasterSheet.SHADE_MIN), MasterSheet.cues(0f))
        val full = MasterSheet.cues(1f)
        assertEquals(0.4f, full.dim, 0.0001f)
        assertEquals(0.96f, full.scale, 0.0001f)
        assertEquals(MasterSheet.SHADE_MAX, full.shade, 0.0001f)
        val half = MasterSheet.cues(0.5f)
        assertEquals(0.2f, half.dim, 0.0001f)
        assertEquals(0.98f, half.scale, 0.0001f)
        assertEquals(MasterSheet.cues(1f), MasterSheet.cues(1.4f))
        assertEquals(MasterSheet.cues(0f), MasterSheet.cues(-1f))
    }

    @Test fun `con il movimento ridotto la home non arretra, resta il velo`() {
        val r = MasterSheet.cues(1f, reduced = true)
        assertEquals(1f, r.scale, 0f)
        assertEquals(0.4f, r.dim, 0.0001f)
        assertEquals(MasterSheet.SHADE_MAX, r.shade, 0.0001f)
    }

    @Test fun `dalla riga la conversazione si ferma a quanta se ne vedrà all'arrivo, e col dito a quanta alla metà`() {
        val b = MasterSheet.anchors(700f, 170f)
        assertEquals(b.half - 170f, MasterSheet.freezeAt(b, 170f, Stop.ROW, Stop.HALF), 0.001f)
        assertEquals(b.full - 170f, MasterSheet.freezeAt(b, 170f, Stop.ROW, Stop.FULL), 0.001f)
        assertEquals(b.half - 170f, MasterSheet.freezeAt(b, 170f, Stop.ROW, null), 0.001f)
        assertEquals(0f, MasterSheet.freezeAt(b, 120f, Stop.HALF, Stop.ROW), 0f)
    }

    @Test fun `fuori dalla riga resta quanta se ne vede adesso, scendendo rigida e salendo si allunga col foglio`() {
        val b = MasterSheet.anchors(700f, 170f)
        assertEquals(b.half - 170f, MasterSheet.freezeAt(b, b.half, Stop.HALF, Stop.FULL), 0.001f)
        assertEquals(b.half - 170f, MasterSheet.freezeAt(b, b.half, Stop.HALF, null), 0.001f)
        assertEquals(b.full - 170f, MasterSheet.freezeAt(b, b.full, Stop.FULL, Stop.ROW), 0.001f)
        assertEquals(130f, MasterSheet.freezeAt(b, 300f, Stop.ROW, Stop.FULL), 0.001f)
    }

    @Test fun `la molla arriva senza superare la misura, anche partendo dalla velocità del dito`() {
        val from = -180f
        val land = MasterGestures.land(from, 4000f)
        val w = sqrt(land.stiffness)
        var past = false
        var t = 0f
        while (t <= 1.2f) { if (MasterSheet.settleAt(from, land.velocity, w, t).x > 0.5f) past = true; t += 1f / 240f }
        assertFalse(past)
        assertTrue(abs(MasterSheet.settleAt(from, land.velocity, w, 1.2f).x) < 0.5f)
        val still = MasterGestures.land(-300f, 0f)
        val ws = sqrt(still.stiffness)
        assertEquals(0f, MasterSheet.settleAt(-300f, still.velocity, ws, 0f).v, 0.001f)
        assertTrue(abs(MasterSheet.settleAt(-300f, still.velocity, ws, 0.5f).x) < 3f)
    }

    // app-anello-angoli-28-11: niente più angoli che si squadrano all'intera (prima corner(), 0 all'intera e tondi negli ultimi 22 dp).
    @Test fun `il foglio sta a 8 dp dai lati e dal fondo con i quattro angoli tondi da 36, e all'intera tocca la barra dell'app`() {
        assertEquals(8f, MasterSheet.INSET_DP, 0f)
        assertEquals(36f, MasterSheet.CORNER_DP, 0f)
        // Il posto di 700 dp meno gli 8 del fondo: l'intera arriva in cima, alla barra, senza stacco.
        val dentro = MasterSheet.anchors(700f - MasterSheet.INSET_DP, 170f)
        assertEquals(692f, dentro.full, 0f)
        assertEquals(700f, dentro.full + MasterSheet.INSET_DP, 0f)
        assertEquals(692f * MasterSheet.HALF_SHARE, dentro.half, 0.001f)
    }

    // app-bordo-master-30-11 (Franz 30/11 11:35 e 12:40): la pillola alla stessa distanza dal bordo sui tre lati, gli angoli in basso
    // concentrici ai suoi, e lo stesso raggio anche in alto.
    @Test fun `la pillola sta a 12 dp dal bordo su tre lati e i quattro angoli del foglio sono il suo raggio più la distanza`() {
        assertEquals(12f, MasterSheet.FIELD_GAP_DP, 0f)
        assertEquals(24f, BordoMaster.ANGOLO_DP, 0f)
        assertEquals(BordoMaster.ANGOLO_DP + MasterSheet.FIELD_GAP_DP, MasterSheet.CORNER_DP, 0f)
    }

    // app-player-sopra-campo-30-11 (Franz 30/11 14:56, «Sopra il campo»): il lettore sopra il campo, coi suoi angoli concentrici al foglio.
    @Test fun `il lettore della voce ha gli angoli del campo, concentrici al foglio, e sta a 12 dp dal campo`() {
        assertEquals(24f, MasterSheet.READER_CORNER_DP, 0f)
        assertEquals(MasterSheet.CORNER_DP, MasterSheet.READER_CORNER_DP + MasterSheet.FIELD_GAP_DP, 0f)
        assertEquals(BordoMaster.ANGOLO_DP, MasterSheet.READER_CORNER_DP, 0f)
        assertEquals(MasterSheet.FIELD_GAP_DP, MasterSheet.READER_GAP_DP, 0f)
    }

    // app-tastiera-foglio-28-11: la tastiera si chiude, l'inset va da 300 a 0 e il posto del foglio cresce di 300; le misure sul posto senza
    // tastiera (700).
    @Test fun `chiudendo la tastiera la cima del foglio resta dov'è a metà e intero, e alla riga la riga resta sopra il campo`() {
        val senza = 700f
        val b = MasterSheet.anchors(senza, 52f)
        for (stop in listOf(MasterSheet.Stop.HALF, MasterSheet.Stop.FULL)) {
            val h = b.of(stop)
            val cima = MasterSheet.top(senza, 0f, h, b.row)
            for (ime in 300 downTo 0 step 10) assertEquals(cima, MasterSheet.top(senza - ime, ime.toFloat(), h, b.row), 0.001f)
        }
        // All'intera la cima è la barra dell'app, con la tastiera aperta o chiusa.
        assertEquals(0f, MasterSheet.top(senza - 300f, 300f, b.full, b.row), 0.001f)
        // Alla riga la riga sta sopra il campo, che segue la tastiera.
        for (ime in 300 downTo 0 step 10) assertEquals(senza - ime - b.row, MasterSheet.top(senza - ime, ime.toFloat(), b.row, b.row), 0.001f)
        // Mai sotto la riga; sotto la riga, col dito, la tastiera non cambia niente; senza tastiera il foglio è alto quanto la sua misura.
        assertEquals(52f, MasterSheet.withIme(200f, 300f, 52f), 0f)
        assertEquals(30f, MasterSheet.withIme(30f, 200f, 52f), 0f)
        assertEquals(434f, MasterSheet.withIme(434f, 0f, 52f), 0f)
    }

    // app-testata-spazi-28-11: 4 invece di 12.
    @Test fun `aperto, la riga del titolo sale di 4, alla riga no, e cresce coi primi 4 di corsa`() {
        val m = MasterSheet.LIFT_DP
        assertEquals(4f, m, 0f)
        assertEquals(0f, MasterSheet.lift(a, a.row, m), 0f)
        assertEquals(0f, MasterSheet.lift(a, a.row - 20f, m), 0f)
        assertEquals(2.5f, MasterSheet.lift(a, a.row + 2.5f, m), 0.001f)
        assertEquals(4f, MasterSheet.lift(a, a.half, m), 0f)
        assertEquals(4f, MasterSheet.lift(a, a.full, m), 0f)
    }

    // app-testata-spazi-28-11: la testata aperta su una griglia di 4, col titolo alto 20 e i tasti da 44 al centro della riga del titolo.
    // app-barra-senza-capsula-28-11: la riga della barra, alta 44 senza capsula, comincia 12 sotto il titolo; la linea le sta subito sotto.
    @Test fun `aperto 16 sopra il titolo e 12 fino alla riga della barra, e i tasti da 44 del titolo non toccano la barra`() {
        val row = 52f
        val title = 20f
        val tap = 44f
        val center = MasterSheet.HEAD_TOP_DP - MasterSheet.LIFT_DP + tap / 2f
        assertEquals(16f, center - title / 2f, 0f)
        val bar = row - MasterSheet.LIFT_DP
        assertEquals(12f, bar - (center + title / 2f), 0f)
        assertTrue(center + tap / 2f <= bar)
    }

    @Test fun `il chevron guarda dove porta un tocco, su alla riga e a metà, giù all'intera, e gira in mezzo`() {
        assertEquals(0f, MasterSheet.chevron(a, a.row), 0f)
        assertEquals(0f, MasterSheet.chevron(a, a.half), 0f)
        assertEquals(90f, MasterSheet.chevron(a, (a.half + a.full) / 2f), 0.01f)
        assertEquals(180f, MasterSheet.chevron(a, a.full), 0f)
        assertEquals(180f, MasterSheet.chevron(a, a.full + 40f), 0f)
        val basso = MasterSheet.anchors(250f, 170f)
        assertEquals(0f, MasterSheet.chevron(basso, basso.row), 0f)
        assertEquals(180f, MasterSheet.chevron(basso, basso.full), 0f)
    }
}
