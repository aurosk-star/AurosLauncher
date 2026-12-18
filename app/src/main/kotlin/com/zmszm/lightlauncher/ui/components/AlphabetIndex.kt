package com.zmszm.lightlauncher.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.zmszm.lightlauncher.config.glassInk
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Right-edge alphabet strip drawn as one canvas; the active letter ripples through its neighbours. */
@Composable
internal fun AlphabetIndex(
  letters: List<Char>,
  activeIndex: Int,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "alphabetWave")
  val phase by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = (2 * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
      label = "alphabetWavePhase",
    )
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current
  val activeColor = glassInk(darkMode)
  val waveAmp = with(density) { d(6f).toPx() }
  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val spacing = size.height / letters.size
      letters.forEachIndexed { i, letter ->
        val isActive = i == activeIndex
        val dist = if (activeIndex >= 0) abs(i - activeIndex) else 99
        val wave = if (activeIndex >= 0) (1f - dist / 4f).coerceIn(0f, 1f) else 0f
        val waveX = if (wave > 0f) sin(phase + i * 0.75f) * waveAmp * wave else 0f
        val alpha =
          when {
            isActive -> 1f
            activeIndex < 0 -> 0.55f
            dist <= 3 -> 0.85f
            else -> 0.35f
          }
        val layout =
          textMeasurer.measure(
            letter.toString(),
            style =
              TextStyle(
                color = activeColor.copy(alpha = alpha),
                fontSize = if (isActive) t(12.5f) else t(10f),
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
              ),
          )
        val cx = size.width / 2f + waveX
        val cy = spacing * (i + 0.5f)
        drawText(
          textLayoutResult = layout,
          topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f),
        )
      }
    }
  }
}
