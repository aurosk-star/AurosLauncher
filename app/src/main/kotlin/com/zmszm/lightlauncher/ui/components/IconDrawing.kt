package com.zmszm.lightlauncher.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.zmszm.lightlauncher.model.AppEntry
import kotlin.math.roundToInt

/**
 * Draws one app icon: an optional tinted tile for monochrome styles, then the bitmap clipped to the
 * circular / rounded-square shape. Shared by the drawer grid and the letter-matched panel.
 *
 * [visual] must be resolved by the caller because [iconVisual] needs the composable palette.
 */
internal fun DrawScope.drawAppIcon(
  app: AppEntry,
  visual: IconVisual,
  rounded: Boolean,
  left: Float,
  top: Float,
  size: Float,
) {
  val radius = size / 2f
  val corner = CornerRadius(size * 0.30f)
  val center = Offset(left + radius, top + radius)

  // Only monochrome / Anycons icons need a tinted tile behind the glyph;
  // full-color icons render with no background at all.
  if (visual.monochrome) {
    if (rounded) {
      drawRoundRect(
        color = visual.bg,
        topLeft = Offset(left, top),
        size = Size(size, size),
        cornerRadius = corner,
      )
    } else {
      drawCircle(color = visual.bg, radius = radius, center = center)
    }
  }

  val clip =
    Path().apply {
      if (rounded) {
        addRoundRect(RoundRect(left, top, left + size, top + size, corner))
      } else {
        addOval(Rect(left, top, left + size, top + size))
      }
    }
  val mono = if (visual.monochrome) app.monochrome else null
  clipPath(clip) {
    if (mono != null) {
      drawImage(
        image = mono,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(size.roundToInt(), size.roundToInt()),
        filterQuality = FilterQuality.Low,
        colorFilter = ColorFilter.tint(visual.tint),
      )
    } else {
      drawImage(
        image = app.icon,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(size.roundToInt(), size.roundToInt()),
        filterQuality = FilterQuality.Low,
      )
    }
  }
}
