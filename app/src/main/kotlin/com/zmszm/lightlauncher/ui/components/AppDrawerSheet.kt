package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import com.zmszm.lightlauncher.config.ICON_SHAPE_ROUNDED
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.model.AppEntry
import kotlin.math.roundToInt

@Composable
internal fun AppDrawerSheet(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  apps: List<AppEntry>,
  iconStyleKey: String,
  iconShapeKey: String,
  darkMode: Boolean,
  onLaunch: (AppEntry) -> Unit,
  onLongPress: (AppEntry) -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth().fillMaxHeight(0.82f).navigationBarsPadding().padding(horizontal = d(20f))
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(text = "全部应用", fontSize = t(22f), fontWeight = FontWeight.Bold, color = P.ink)
    }
    Spacer(Modifier.height(d(6f)))
    AppGridCanvas(
      d = d,
      t = t,
      apps = apps,
      iconStyleKey = iconStyleKey,
      iconShapeKey = iconShapeKey,
      darkMode = darkMode,
      onLaunch = onLaunch,
      onLongPress = onLongPress,
      modifier = Modifier.fillMaxWidth().weight(1f),
    )
  }
}

/**
 * Draws the whole app grid in a single [Canvas] instead of ~30 composable tiles.
 * This removes per-tile composition / semantics / ripple overhead on the first frame,
 * so the native sheet slide-in animation stays smooth.
 */
@Composable
private fun AppGridCanvas(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  apps: List<AppEntry>,
  iconStyleKey: String,
  iconShapeKey: String,
  darkMode: Boolean,
  onLaunch: (AppEntry) -> Unit,
  onLongPress: (AppEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val scrollState = rememberScrollState()
  val rows = (apps.size + 3) / 4

  val padTop = d(10f)
  val padBottom = d(16f)
  val gap = d(4f)
  val rowHeight = d(82f)
  val rowGap = d(6f)
  val cellWidth = d(90f)
  val totalHeight = padTop + rowHeight * rows + rowGap * (rows - 1).coerceAtLeast(0) + padBottom

  val labelSize = t(11f)
  val palette = P
  val ink = palette.ink
  val actionBg = palette.actionBg
  val textMeasurer = rememberTextMeasurer()
  val labelLayouts =
    remember(apps, cellWidth, labelSize, ink, density) {
      val style =
        TextStyle(
          color = ink,
          fontSize = labelSize,
          fontWeight = FontWeight.Medium,
          textAlign = TextAlign.Center,
        )
      val maxWidth = with(density) { cellWidth.roundToPx() }.coerceAtLeast(1)
      apps.map { app ->
        textMeasurer.measure(
          text = app.label,
          style = style,
          overflow = TextOverflow.Ellipsis,
          softWrap = false,
          maxLines = 1,
          constraints = Constraints(maxWidth = maxWidth),
        )
      }
    }

  var pressedIndex by remember { mutableIntStateOf(-1) }

  Box(modifier = modifier.clipToBounds()) {
    Canvas(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(scrollState)
          .height(totalHeight)
          .pointerInput(apps) {
            fun indexAt(pos: Offset): Int? {
              val topPad = padTop.toPx()
              val rowStep = (rowHeight + rowGap).toPx()
              val rowHeightPx = rowHeight.toPx()
              val y = pos.y - topPad
              if (y < 0f) return null
              val row = (y / rowStep).toInt()
              if (row >= rows) return null
              if (y - row * rowStep > rowHeightPx) return null
              val gapPx = gap.toPx()
              val cw = (size.width - gapPx * 3f) / 4f
              if (pos.x < 0f || pos.x > size.width) return null
              val col = (pos.x / (cw + gapPx)).toInt().coerceIn(0, 3)
              val within = pos.x - col * (cw + gapPx)
              if (within > cw) return null
              return (row * 4 + col).takeIf { it < apps.size }
            }

            detectTapGestures(
              onPress = { pos ->
                pressedIndex = indexAt(pos) ?: -1
                try {
                  tryAwaitRelease()
                } finally {
                  pressedIndex = -1
                }
              },
              onTap = { pos -> indexAt(pos)?.let { onLaunch(apps[it]) } },
              onLongPress = { pos -> indexAt(pos)?.let { onLongPress(apps[it]) } },
            )
          }
    ) {
      val gapPx = gap.toPx()
      val cw = (size.width - gapPx * 3f) / 4f
      val iconSize = d(50f).toPx()
      val iconRadius = iconSize / 2f
      val tilePad = d(6f).toPx()
      val labelGap = d(5f).toPx()
      val rowStep = (rowHeight + rowGap).toPx()
      val topPad = padTop.toPx()
      val tileCorner = CornerRadius(d(18f).toPx())

      apps.forEachIndexed { index, app ->
        val row = index / 4
        val col = index % 4
        val left = col * (cw + gapPx)
        val top = topPad + row * rowStep

        if (pressedIndex == index) {
          drawRoundRect(
            color = actionBg,
            topLeft = Offset(left, top),
            size = Size(cw, rowHeight.toPx()),
            cornerRadius = tileCorner,
          )
        }

        val cx = left + cw / 2f
        val iconLeft = cx - iconRadius
        val iconTop = top + tilePad
        val iconCenter = Offset(cx, iconTop + iconRadius)
        val rounded = iconShapeKey == ICON_SHAPE_ROUNDED
        val iconCorner = CornerRadius(iconSize * 0.30f)
        val visual = iconVisual(app, iconStyleKey, palette, darkMode)

        // Only monochrome / Anycons icons need a tinted tile behind the glyph;
        // full-color icons render with no background at all.
        if (visual.monochrome) {
          if (rounded) {
            drawRoundRect(
              color = visual.bg,
              topLeft = Offset(iconLeft, iconTop),
              size = Size(iconSize, iconSize),
              cornerRadius = iconCorner,
            )
          } else {
            drawCircle(color = visual.bg, radius = iconRadius, center = iconCenter)
          }
        }

        val iconClip =
          Path().apply {
            if (rounded) {
              addRoundRect(
                RoundRect(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize, iconCorner)
              )
            } else {
              addOval(Rect(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize))
            }
          }
        val mono = if (visual.monochrome) app.monochrome else null
        clipPath(iconClip) {
          if (mono != null) {
            drawImage(
              image = mono,
              dstOffset = IntOffset(iconLeft.roundToInt(), iconTop.roundToInt()),
              dstSize = IntSize(iconSize.roundToInt(), iconSize.roundToInt()),
              filterQuality = FilterQuality.Low,
              colorFilter = ColorFilter.tint(visual.tint),
            )
          } else {
            drawImage(
              image = app.icon,
              dstOffset = IntOffset(iconLeft.roundToInt(), iconTop.roundToInt()),
              dstSize = IntSize(iconSize.roundToInt(), iconSize.roundToInt()),
              filterQuality = FilterQuality.Low,
            )
          }
        }
        val layout = labelLayouts[index]
        val labelTop = iconTop + iconSize + labelGap
        val labelLeft = left + (cw - layout.size.width) / 2f
        drawText(textLayoutResult = layout, topLeft = Offset(labelLeft, labelTop))
      }
    }
  }
}
