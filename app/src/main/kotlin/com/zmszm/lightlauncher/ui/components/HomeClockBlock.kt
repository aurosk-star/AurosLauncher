@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.data.WeatherInfo
import com.zmszm.lightlauncher.util.CLOCK_DEFAULT_TOP_DP
import com.zmszm.lightlauncher.util.CLOCK_STATUS_BAR_GAP_DP
import com.zmszm.lightlauncher.util.snapClockOffset
import kotlin.math.max

/**
 * Date / big time / weather block at the top of the home screen.
 * Long-press drags it freely; on release it snaps to the 5×3 home grid.
 */
@Composable
internal fun HomeClockBlock(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  date: String,
  time: String,
  lightOnDark: Boolean,
  weather: WeatherInfo?,
  hasLocationPermission: Boolean,
  centered: Boolean,
  offset: Offset,
  onOffsetChange: (Offset) -> Unit,
  onDragStarted: () -> Unit,
  onDragFinished: () -> Unit,
  onBoundsChange: (Rect) -> Unit,
  screenWpx: Float,
  screenHpx: Float,
  screenScale: Float,
  statusTopPx: Float,
  navBottomPx: Float,
  dockReserveDp: Float,
  onCalendarClick: () -> Unit,
  onTimeClick: () -> Unit,
  onWeatherClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val currentOnOffsetChange by rememberUpdatedState(onOffsetChange)
  val currentOnDragFinished by rememberUpdatedState(onDragFinished)
  var blockSize by remember { mutableStateOf(IntSize.Zero) }
  // Local copy keeps drag deltas live between recompositions; the parent stays the source of truth.
  var dragOffset by remember { mutableStateOf(offset) }
  var dragging by remember { mutableStateOf(false) }
  LaunchedEffect(offset) {
    if (!dragging) dragOffset = offset
  }

  fun finishDrag() {
    val snapped =
      snapClockOffset(
        current = dragOffset,
        clockSize = blockSize,
        screenWpx = screenWpx,
        screenHpx = screenHpx,
        screenScale = screenScale,
        density = density.density,
        statusTopPx = statusTopPx,
        navBottomPx = navBottomPx,
        dockReserveDp = dockReserveDp,
        centered = centered,
      )
    dragOffset = snapped
    dragging = false
    currentOnOffsetChange(snapped)
    currentOnDragFinished()
  }

  Column(
    modifier =
      modifier
        .padding(top = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding())
        .padding(start = if (centered) d(0f) else d(28f), top = d(CLOCK_DEFAULT_TOP_DP))
        .offset(
          x = if (centered) d(0f) else d(offset.x),
          y = d(offset.y.coerceAtLeast(CLOCK_STATUS_BAR_GAP_DP - CLOCK_DEFAULT_TOP_DP)),
        )
        .onSizeChanged { blockSize = it }
        .onGloballyPositioned { onBoundsChange(it.boundsInRoot()) }
        .pointerInput(blockSize, screenWpx, screenHpx, screenScale, centered) {
          detectDragGesturesAfterLongPress(
            onDragStart = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              dragging = true
              onDragStarted()
            },
            onDragEnd = { finishDrag() },
            onDragCancel = { finishDrag() },
            onDrag = { change, dragAmount ->
              change.consume()
              val unit = screenScale * density.density
              val defaultLeft = if (centered) (screenWpx - blockSize.width) / 2f else 28f * unit
              val defaultTop = statusTopPx + CLOCK_DEFAULT_TOP_DP * unit
              val cur =
                Offset(
                  defaultLeft + if (centered) 0f else dragOffset.x * unit,
                  defaultTop + dragOffset.y * unit,
                )
              val maxX = max(0f, screenWpx - blockSize.width)
              val minTop = statusTopPx + CLOCK_STATUS_BAR_GAP_DP * unit
              val maxY =
                max(minTop, screenHpx - navBottomPx - dockReserveDp * unit - blockSize.height)
              val nx =
                if (centered) defaultLeft else (cur.x + dragAmount.x).coerceIn(0f, maxX)
              val ny = (cur.y + dragAmount.y).coerceIn(minTop, maxY)
              val next =
                Offset(
                  if (centered) 0f else (nx - defaultLeft) / unit,
                  (ny - defaultTop) / unit,
                )
              dragOffset = next
              currentOnOffsetChange(next)
            },
          )
        },
    horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
  ) {
    Text(
      text = date,
      modifier =
        Modifier.clip(RoundedCornerShape(50))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) { onCalendarClick() },
      fontSize = t(14f),
      fontWeight = FontWeight.Medium,
      color = if (lightOnDark) Color.White.copy(alpha = 0.82f) else P.subInk,
      lineHeight = t(20f),
    )
    Spacer(Modifier.height(d(2f)))
    Text(
      text = time,
      fontSize = t(76f),
      fontWeight = FontWeight.Bold,
      color = if (lightOnDark) Color.White else P.ink,
      lineHeight = t(84f),
      // Optically align the big digits with the date glyph's left edge.
      modifier =
        Modifier.offset(x = if (centered) d(0f) else d(-2.5f))
          .clip(RoundedCornerShape(50))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) { onTimeClick() },
    )
    Spacer(Modifier.height(d(4f)))
    WeatherLine(
      weather = weather,
      lightOnDark = lightOnDark,
      hasLocationPermission = hasLocationPermission,
      d = d,
      t = t,
      onClick = onWeatherClick,
    )
  }
}
