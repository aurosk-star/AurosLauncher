package com.zmszm.lightlauncher.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import com.zmszm.lightlauncher.model.AppEntry

/** Lays out single-line, centre-aligned app labels for the canvas based grids. */
internal fun measureAppLabels(
  apps: List<AppEntry>,
  textMeasurer: TextMeasurer,
  color: Color,
  fontSize: TextUnit,
  maxWidthPx: Int,
): List<TextLayoutResult> {
  val style =
    TextStyle(
      color = color,
      fontSize = fontSize,
      fontWeight = FontWeight.Medium,
      textAlign = TextAlign.Center,
    )
  return apps.map { app ->
    textMeasurer.measure(
      text = app.label,
      style = style,
      overflow = TextOverflow.Ellipsis,
      softWrap = false,
      maxLines = 1,
      constraints = Constraints(maxWidth = maxWidthPx.coerceAtLeast(1)),
    )
  }
}
