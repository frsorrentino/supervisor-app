package it.pixelbox.cmwatch.rules

import it.pixelbox.cmwatch.rules.StatusBar.Parts
import it.pixelbox.cmwatch.rules.StatusBar.Step
import it.pixelbox.cmwatch.rules.StatusBar.Tone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

/** app-barra-ibrida-28-11: le regole dello stato nella capsula (H1), uguali a web/src/lib/statusBar.test.ts. */
class StatusBarTest {
    private val tipica = Parts("Opus 5", "high", 11, 34)

    @Test fun `la quota si scrive come la pillola di Utilizzo, quanto è usato`() {
        assertEquals("5h 11%", StatusBar.quotaText(11))
        assertEquals("5h 0%", StatusBar.quotaText(0))
        assertEquals(42, StatusBar.used(42))
        assertEquals(null, StatusBar.used(null))
    }

    @Test fun `la quota è ambra dal 70 % usato e rossa dal 90 %`() {
        assertEquals(Tone.NEUTRAL, StatusBar.quotaTone(69))
        assertEquals(Tone.WARN, StatusBar.quotaTone(70))
        assertEquals(Tone.WARN, StatusBar.quotaTone(89))
        assertEquals(Tone.ALERT, StatusBar.quotaTone(90))
        assertEquals(Tone.ALERT, StatusBar.quotaTone(100))
    }

    @Test fun `l'anellino del contesto è ambra dal 70 %`() {
        assertEquals(Tone.NEUTRAL, StatusBar.ringTone(69))
        assertEquals(Tone.WARN, StatusBar.ringTone(70))
    }

    @Test fun `prima via l'effort, poi il modello resta finché c'è posto, poi niente`() {
        assertEquals("Opus 5 · high", StatusBar.modelText("Opus 5", "high", Step.FULL))
        assertEquals("Opus 5", StatusBar.modelText("Opus 5", "high", Step.NO_EFFORT))
        assertEquals("Opus 5", StatusBar.modelText("Opus 5", "high", Step.SMALL))
        assertEquals("", StatusBar.modelText("Opus 5", "high", Step.NO_MODEL))
        assertEquals("", StatusBar.modelText("Opus 5", "high", Step.NO_PCT))
        assertEquals("Opus 5", StatusBar.modelText("Opus 5", null, Step.FULL))
    }

    // app-barra-leggibile-28-11: il testo dello stato a 15 e 14 (prima 11 e 10), i glifi a 15 (prima 12); app-barra-senza-capsula-28-11: senza
    // separatore.
    @Test fun `ogni passo stringe lo stato, nelle larghezze scritte nel commento, e il testo non scende sotto 14`() {
        assertEquals(listOf(15f, 14f), listOf(StatusBar.TEXT, StatusBar.TEXT_SMALL))
        val w = Step.entries.map { s -> StatusBar.statusWidth(s, tipica).roundToInt() }
        assertEquals(listOf(282, 219, 202, 140, 54), w)
    }

    // app-barra-leggibile-28-11, app-barra-senza-capsula-28-11: i token di V3 e di web/src/v3.css; senza capsula la barra sta sul foglio (S1) o
    // sulla pagina (Bg).
    @Test fun `sul foglio e sulla pagina, di notte e di giorno, lo stato si legge a 7 a 1 e icone e numeri ben oltre 4,5 a 1`() {
        assertEquals(listOf(0.3f, 0.7f, 0.55f), listOf(StatusBar.INK, StatusBar.ICON_MIX, StatusBar.GLYPH_MIX))
        assertEquals(0xFFD5D5D5.toInt(), StatusBar.mix(0xFF9B9B9B.toInt(), 0xFFEEEEEE.toInt(), StatusBar.ICON_MIX))
        assertEquals(0xFFC9C9C9.toInt(), StatusBar.mix(0xFF9B9B9B.toInt(), 0xFFEEEEEE.toInt(), StatusBar.GLYPH_MIX))
        assertEquals(0xFF3D3D3D.toInt(), StatusBar.mix(0xFF222222.toInt(), 0xFF9B9B9B.toInt(), StatusBar.TRACK_MIX))
        val notte = listOf(listOf(0xFF111111, 0xFF0B0B0B), listOf(0xFFEEEEEE, 0xFF9B9B9B), listOf(0xFFFFB23F, 0xFFFF5A5F))
        val giorno = listOf(listOf(0xFFFFFFFF, 0xFFF4F4F4), listOf(0xFF141414, 0xFF5B5B5B), listOf(0xFF9A5700, 0xFFC9302F))
        for (t in listOf(notte, giorno)) for (f in t[0]) {
            val fondo = f.toInt()
            val tx = t[1][0].toInt()
            assertTrue(StatusBar.contrast(tx, fondo) >= 7.0)
            for (c in t[2]) assertTrue(StatusBar.contrast(StatusBar.mix(c.toInt(), tx, StatusBar.INK), fondo) >= 7.0)
            assertTrue(StatusBar.contrast(StatusBar.mix(t[1][1].toInt(), tx, StatusBar.ICON_MIX), fondo) >= 4.5)
        }
        // Prima, sulla capsula (#181818): il grigio a 6,4:1 e il rosso a 5,8:1.
        assertEquals(6.39, StatusBar.contrast(0xFF9B9B9B.toInt(), 0xFF181818.toInt()), 0.01)
        assertEquals(5.82, StatusBar.contrast(0xFFFF5A5F.toInt(), 0xFF181818.toInt()), 0.01)
    }

    @Test fun `con tutto lo spazio lo stato è intero, e si riduce in ordine stringendo la riga`() {
        assertEquals(Step.FULL, StatusBar.step(800f, 190f, tipica))
        var last = 0
        for (x in 800 downTo 200) {
            val i = StatusBar.step(x.toFloat(), 190f, tipica).ordinal
            assertTrue(i >= last)
            last = i
        }
        assertEquals(Step.NO_PCT, StatusBar.step(200f, 190f, tipica))
    }

    // app-barra-leggibile-28-11: le schede chiuse e il nome più lungo separati; prima i numeri, poi i nomi, poi il modello.
    @Test fun `a 360, con le tre schede, lo stato tiene i numeri e lascia al nome il posto che resta, con posto il nome resta riservato`() {
        // Le tre schede strette coi numeri, senza capsula: 7 + 24 + 7 e il numero (6 + 9), 2 fra l'una e l'altra (163); Modifiche 59 più 8 (67).
        assertEquals(Step.NO_PCT, StatusBar.step(360f, 163f + 67f, tipica))
        assertEquals(Step.NO_MODEL, StatusBar.step(360f, 163f, tipica, 1f, StatusBar.ROW_PAD, 67f))
        assertEquals(44.4f, StatusBar.nameRoom(360f, 163f, tipica, Step.NO_MODEL), 0.01f)
        // A 407 i numeri ci stanno anche col posto del nome più lungo: resta riservato, e il passo non cambia aprendo le schede.
        assertEquals(Step.NO_MODEL, StatusBar.step(407f, 163f, tipica, 1f, StatusBar.ROW_PAD, 67f))
        assertTrue(StatusBar.nameRoom(407f, 163f, tipica, Step.NO_MODEL) >= 67f)
        // A 380 il modello ci starebbe senza il nome (378), ma prima vengono i nomi: lo stato resta senza modello.
        assertEquals(378f, StatusBar.needs(Step.SMALL, 163f, tipica), 0.01f)
        assertEquals(Step.NO_MODEL, StatusBar.step(380f, 163f, tipica, 1f, StatusBar.ROW_PAD, 67f))
    }

    // app-barra-larga-28-11, app-testata-spazi-28-11: nel foglio della master i margini sono 16 per lato, la capsula allineata al titolo.
    @Test fun `nel foglio della master, coi margini di 16, la riga vuole 8 in più e lo stato si riduce prima`() {
        assertEquals(16f, StatusBar.SHEET_PAD, 0f)
        assertEquals(8f, StatusBar.needs(Step.NO_MODEL, 212f, tipica, 1f, StatusBar.SHEET_PAD) - StatusBar.needs(Step.NO_MODEL, 212f, tipica), 0.001f)
        assertEquals(Step.NO_MODEL, StatusBar.step(373f, 212f, tipica, 1f, StatusBar.SHEET_PAD))
        assertEquals(Step.NO_PCT, StatusBar.step(372f, 212f, tipica, 1f, StatusBar.SHEET_PAD))
        assertEquals(Step.NO_MODEL, StatusBar.step(365f, 212f, tipica))
    }

    @Test fun `al passo scelto la riga ci sta per intero, margini compresi`() {
        for (x in 260..700 step 9) {
            val s = StatusBar.step(x.toFloat(), 190f, tipica)
            if (s != Step.NO_PCT) assertTrue(StatusBar.needs(s, 190f, tipica) <= x)
        }
    }

    @Test fun `col testo grande lo stato si riduce prima`() {
        assertTrue(StatusBar.statusWidth(Step.FULL, tipica, 1.3f) > StatusBar.statusWidth(Step.FULL, tipica))
        assertTrue(StatusBar.step(420f, 190f, tipica, 1.3f).ordinal > StatusBar.step(420f, 190f, tipica).ordinal)
    }

    @Test fun `senza quota né contesto lo stato è il solo modello, e senza niente non c'è`() {
        val solo = tipica.copy(used = null, ctx = null)
        assertEquals(6f + 6f + 13 * 0.6f * 15f, StatusBar.statusWidth(Step.FULL, solo), 0.001f)
        assertEquals(0f, StatusBar.statusWidth(Step.NO_MODEL, solo), 0f)
    }
}
