package it.pixelbox.cmwatch.rules

import org.junit.Assert.*
import org.junit.Test

/**
 * La velocità della voce (Franz, 02/10 15:49: «un po' troppo rapida»), ricordata. Dal 07/10 (approvata alle 22:06) è
 * continua: uno slider da 0,5× a 2× a passi di 0,05, con uno scatto su 1×.
 */
class SpeechRateTest {
    // Franz, 12/11 16:34: chi non ha mai scelto parte dalla sua velocità, 1,25×.
    @Test fun withoutAChoiceItStartsAtOneAndAQuarter() = assertEquals(1.25f, SpeechRate.of(null))

    @Test fun aSavedChoiceStays() {
        assertEquals(0.9f, SpeechRate.of(0.9f))
        assertEquals(1.35f, SpeechRate.of(1.35f))
        assertEquals(1.25f, SpeechRate.of(1.25f))   // le scelte di prima restano quelle
    }

    @Test fun theSliderMovesInStepsOfFiveHundredths() {
        assertEquals(0.85f, SpeechRate.snap(0.86f))
        assertEquals(1.4f, SpeechRate.snap(1.41f))
        assertEquals(1.2f, SpeechRate.of(1.2f))
    }

    @Test fun nearOneItSnapsToOne() {
        assertEquals(1.0f, SpeechRate.snap(1.03f))
        assertEquals(1.0f, SpeechRate.snap(0.97f))
        assertEquals(1.05f, SpeechRate.snap(1.05f))   // 1,05× resta raggiungibile
    }

    @Test fun outsideTheRangeOrBrokenValues() {
        assertEquals(SpeechRate.MAX, SpeechRate.of(5f))
        assertEquals(SpeechRate.MIN, SpeechRate.of(0.1f))
        assertEquals(SpeechRate.DEFAULT, SpeechRate.of(Float.NaN))
        assertEquals(SpeechRate.DEFAULT, SpeechRate.of(-1f))
    }

    @Test fun theSliderSpansHalfToDouble() {
        assertEquals(0.5f, SpeechRate.MIN); assertEquals(2.0f, SpeechRate.MAX)
        assertEquals(1f / 3f, SpeechRate.fraction(1.0f), 1e-6f)
    }

    // Franz, 08/10 19:50: un tocco sulla pillola passa alla velocità dopo, tenuta premuta apre lo slider.
    @Test fun aTapGoesToTheNextSpeedAndWrapsAround() {
        assertEquals(1.25f, SpeechRate.next(1.0f))
        assertEquals(1.5f, SpeechRate.next(1.3f))
        assertEquals(0.75f, SpeechRate.next(2.0f))
        assertEquals(0.75f, SpeechRate.next(0.5f))
        assertEquals(1.0f, SpeechRate.next(0.75f))
    }

    // app-velocita-sotto-dito-28-11 (Franz 28/11 17:20): dalla pressione lunga conta lo spostamento del dito, non il punto sotto il dito.
    @Test fun `senza spostamento resta la velocita di partenza, aprendo lo slider il valore non salta`() {
        assertEquals(1.25f, SpeechRate.fromDrag(1.25f, 0f, 140f))
        assertEquals(1.35f, SpeechRate.fromDrag(1.35f, 0f, 90f))
        assertEquals(0.5f, SpeechRate.fromDrag(0.5f, 0f, 140f))
    }

    @Test fun `mezza corsa a destra aggiunge meta della corsa delle velocita, a sinistra la toglie`() {
        assertEquals(2.0f, SpeechRate.fromDrag(1.25f, 50f, 100f))
        assertEquals(0.5f, SpeechRate.fromDrag(1.25f, -50f, 100f))
        assertEquals(1.8f, SpeechRate.fromDrag(1.5f, 20f, 100f))
    }

    @Test fun `a passi di 0,05 con lo scatto su 1x`() {
        assertEquals(1.3f, SpeechRate.fromDrag(1.25f, 3f, 100f))
        assertEquals(1.0f, SpeechRate.fromDrag(1.25f, -16f, 100f))
        assertEquals(1.05f, SpeechRate.fromDrag(1.0f, 4f, 100f))
    }

    @Test fun `oltre i bordi si ferma a 0,5x e a 2x`() {
        assertEquals(SpeechRate.MIN, SpeechRate.fromDrag(1.0f, -500f, 100f))
        assertEquals(SpeechRate.MAX, SpeechRate.fromDrag(1.0f, 500f, 100f))
        assertEquals(SpeechRate.MAX, SpeechRate.fromDrag(2.0f, 30f, 100f))
    }

    @Test fun `senza corsa misurata o con uno spostamento rovinato non cambia`() {
        assertEquals(1.25f, SpeechRate.fromDrag(1.25f, 40f, 0f))
        assertEquals(1.25f, SpeechRate.fromDrag(1.25f, Float.NaN, 100f))
        assertEquals(1.4f, SpeechRate.fromDrag(1.4f, 10f, -5f))
    }
}
