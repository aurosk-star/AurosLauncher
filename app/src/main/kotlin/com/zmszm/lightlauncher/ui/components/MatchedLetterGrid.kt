package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import com.zmszm.lightlauncher.config.ICON_SHAPE_ROUNDED
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.config.glassInk
import com.zmszm.lightlauncher.model.AppEntry
import kotlin.math.roundToInt

/**
 * Geometry of the letter-matched app panel (5 right-aligned columns under a big letter header).
 * Kept in one place so drawing and pointer hit-testing cannot drift apart.
 */
internal class MatchedPanelMetrics(val rows: Int, d: (Float) -> Dp, density: Density) {
  val cellW = d(62f)
  val cellH = d(66f)
  val gap = d(4f)
  val padH = d(8f)
  val padV = d(8f)
  val headerH = d(30f)
  val panelW: Dp = padH * 2f + cellW * COLUMNS + gap * (COLUMNS - 1)
  val panelH: Dp = padV * 2f + headerH + cellH * rows + gap * (rows - 1).coerceAtLeast(0)
  val cellWPx = with(density) { cellW.toPx() }
  val cellHPx = with(density) { cellH.toPx() }
  val gapPx = with(density) { gap.toPx() }
  val padHPx = with(density) { padH.toPx() }
  val padVPx = with(density) { padV.toPx() }
  val headerPx = with(density) { headerH.toPx() }
  val panelWPx = with(density) { panelW.toPx() }
  val panelHPx = with(density) { panelH.toPx() }
  private val edgePx = with(density) { d(4f).toPx() }

  /** Top-left corner of the panel inside the grid box (px), vertically centred on the active letter. */
  fun placement(
    gridWidthPx: Float,
    gridHeightPx: Float,
    letterCenterY: Float,
    gridTopRootPx: Float,
  ): Offset {
    val left = (gridWidthPx - panelWPx).coerceAtLeast(0f)
    val top =
      (letterCenterY - gridTopRootPx - headerPx - cellHPx / 2f - padVPx)
        .coerceIn(edgePx, (gridHeightPx - panelHPx - edgePx).coerceAtLeast(edgePx))
    return Offset(left, top)
  }

  /** App index under a pointer given in root coordinates, or null when outside the icon grid. */
  fun hitTest(x: Float, y: Float, panelLeftRootPx: Float, panelTopRootPx: Float): Int? {
    if (rows <= 0) return null
    val lx = x - panelLeftRootPx - padHPx
    val ly = y - panelTopRootPx - padVPx - headerPx
    if (lx < 0f || ly < 0f) return null
    val stepX = cellWPx + gapPx
    val stepY = cellHPx + gapPx
    if (lx > stepX * COLUMNS - gapPx || ly > stepY * rows - gapPx) return null
    val physicalCol = (lx / stepX).toInt().coerceIn(0, COLUMNS - 1)
    val row = (ly / stepY).toInt().coerceIn(0, rows - 1)
    return row * COLUMNS + (COLUMNS - 1 - physicalCol)
  }

  companion object {
    const val COLUMNS = 5
  }
}

/** Letter-matched app grid shown in place of the original grid, right-aligned near the index. */
@Composable
internal fun MatchedLetterGrid(
  letter: Char,
  apps: List<AppEntry>,
  metrics: MatchedPanelMetrics,
  hoveredIndex: Int,
  iconStyleKey: String,
  iconShapeKey: String,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  modifier: Modifier = Modifier,
) {
  val palette = P
  val ink = glassInk(darkMode)
  val textMeasurer = rememberTextMeasurer()
  val labelSize = t(10f)
  val density = LocalDensity.current
  val labelLayouts =
    remember(apps, metrics.cellW, labelSize, ink) {
      val style =
        TextStyle(
          color = ink,
          fontSize = labelSize,
          fontWeight = FontWeight.Medium,
          textAlign = TextAlign.Center,
        )
      val maxWidth = with(density) { (metrics.cellW - d(2f)).roundToPx() }.coerceAtLeast(1)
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
  Canvas(modifier = modifier) {
    val letterLayout =
      textMeasurer.measure(
        letter.toString(),
        style =
          TextStyle(
            color = ink.copy(alpha = 0.92f),
            fontSize = t(28f),
            fontWeight = FontWeight.Bold,
          ),
      )
    drawText(
      textLayoutResult = letterLayout,
      topLeft =
        Offset(
          (size.width - letterLayout.size.width) / 2f,
          metrics.padVPx + (metrics.headerPx - letterLayout.size.height) / 2f,
        ),
    )
    val iconSize = d(42f).toPx()
    val iconRadius = iconSize / 2f
    val rounded = iconShapeKey == ICON_SHAPE_ROUNDED
    val iconCorner = CornerRadius(iconSize * 0.30f)
    val actionBg = ink.copy(alpha = 0.16f)
    val actionCorner = CornerRadius(d(16f).toPx())
    apps.forEachIndexed { index, app ->
      val row = index / MatchedPanelMetrics.COLUMNS
      val col = MatchedPanelMetrics.COLUMNS - 1 - (index % MatchedPanelMetrics.COLUMNS)
      val cellLeft = metrics.padHPx + col * (metrics.cellWPx + metrics.gapPx)
      val cellTop = metrics.padVPx + metrics.headerPx + row * (metrics.cellHPx + metrics.gapPx)
      if (index == hoveredIndex) {
        drawRoundRect(
          color = actionBg,
          topLeft = Offset(cellLeft, cellTop),
          size = Size(metrics.cellWPx, metrics.cellHPx),
          cornerRadius = actionCorner,
        )
      }
      val cx = cellLeft + metrics.cellWPx / 2f
      val iconLeft = cx - iconRadius
      val iconTop = cellTop + d(4f).toPx()
      val iconCenter = Offset(cx, iconTop + iconRadius)
      val visual = iconVisual(app, iconStyleKey, palette, darkMode)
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
      val layout = labelLayouts.getOrNull(index) ?: return@forEachIndexed
      val labelTop = iconTop + iconSize + d(3f).toPx()
      drawText(
        textLayoutResult = layout,
        topLeft = Offset(cellLeft + (metrics.cellWPx - layout.size.width) / 2f, labelTop),
      )
    }
  }
}
