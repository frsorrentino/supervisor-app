package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.rules.Pensiero

/** app-parole-pensiero-25-12: la parola di chi pensa, in secondi; in inglese resta «thinking». */
@Composable
internal fun thinkingWord(session: String, turn: Long, now: Long): String =
    if (booleanResource(R.bool.thinking_words)) Pensiero.parola(session, turn, now) else stringResource(R.string.live_thinking_me)

/**
 * L'opacità della parola: quella nuova entra in dissolvenza in 200 ms, senza spostarsi, come nel web. La prima, e con le animazioni
 * spente tutte, c'è subito.
 */
@Composable
internal fun wordFade(word: String?): State<Float> {
    val off = animationsOff()
    val shown = remember { arrayOf<String?>(null) }
    val alpha = remember(word) { Animatable(if (off || word == null || shown[0] == null) 1f else 0f) }
    LaunchedEffect(alpha) { shown[0] = word; alpha.animateTo(1f, tween(200, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f))) }
    return alpha.asState()
}

/**
 * La parola in una riga stretta, mai tagliata: una parola sola resta su una riga e si stringe quanto basta («scombussolandomi…»), una
 * frase va su due («mettendo insieme i pezzi…»). Il lettore di schermo sente «sto pensando».
 */
@Composable
internal fun ThinkingWord(word: String, style: TextStyle, modifier: Modifier = Modifier) {
    val alpha = wordFade(word)
    val spoken = AnnotatedString(stringResource(R.string.live_thinking_me))
    BasicText(
        word, modifier.graphicsLayer { this.alpha = alpha.value }.clearAndSetSemantics { text = spoken }, LocalTextStyle.current.merge(style),
        maxLines = if (' ' in word) 2 else 1, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
    )
}
