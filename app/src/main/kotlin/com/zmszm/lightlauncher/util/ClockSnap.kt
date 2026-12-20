package com.zmszm.lightlauncher.util

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.max

/** Vertical gap kept between the status bar and the top of the clock block. */
internal const val CLOCK_STATUS_BAR_GAP_DP = 16f

/** Default top offset of the clock block below the status bar. */
internal const val CLOCK_DEFAULT_TOP_DP = 30f

internal fun snapClockOffset(
  current: Offset,
  clockSize: IntSize,
  screenWpx: Float,
  screenHpx: Float,
  screenScale: Float,
  density: Float,
  statusTopPx: Float,
  navBottomPx: Float,
  dockReserveDp: Float,
  centered: Boolean,
): Offset {
  if (clockSize.width == 0 || clockSize.height == 0) return current
  val unit = screenScale * density
  val defaultLeft = if (centered) (screenWpx - clockSize.width) / 2f else 28f * unit
  val defaultTop = statusTopPx + CLOCK_DEFAULT_TOP_DP * unit
  val curLeft = defaultLeft + if (centered) 0f else current.x * unit
  val curTop = defaultTop + current.y * unit
  val marginPx = 28f * unit
  val usableTop = statusTopPx + CLOCK_STATUS_BAR_GAP_DP * unit
  val usableBottom = max(usableTop + 1f, screenHpx - navBottomPx - (98f + dockReserveDp) * unit)
  val band = (usableBottom - usableTop) / 5f
  val centerY = curTop + clockSize.height / 2f
  val row = ((centerY - usableTop) / band).toInt().coerceIn(0, 4)
  val targetTop =
    (usableTop + band * (row + 0.5f) - clockSize.height / 2f)
      .coerceIn(usableTop, max(usableTop, usableBottom - clockSize.height))
  val targetLeft =
    if (centered) {
      defaultLeft
    } else {
      val targetsLeft = listOf(marginPx, (screenWpx - clockSize.width) / 2f, screenWpx - clockSize.width - marginPx)
      val centerX = curLeft + clockSize.width / 2f
      targetsLeft.minByOrNull { abs(it + clockSize.width / 2f - centerX) } ?: marginPx
    }
  return Offset(
    if (centered) 0f else (targetLeft - defaultLeft) / unit,
    (targetTop - defaultTop) / unit,
  )
}
