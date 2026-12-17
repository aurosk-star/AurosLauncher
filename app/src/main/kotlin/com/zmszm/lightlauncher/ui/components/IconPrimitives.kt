package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import com.zmszm.lightlauncher.data.WeatherKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val PATH_PLAY = "M8 5.2l11 6.8-11 6.8V5.2z"
internal const val PATH_PAUSE = "M7 5h3.4v14H7zM13.6 5H17v14h-3.6z"
internal const val PATH_PREV = "M6.5 5h2.2v14H6.5zM18.6 5.4v13.2L9.2 12z"
internal const val PATH_NEXT = "M15.3 5h2.2v14h-2.2zM5.4 5.4v13.2L14.8 12z"
internal const val PATH_PREV_DOUBLE = "M11.6 5.5v13L4.2 12zM19.8 5.5v13L12.4 12z"
internal const val PATH_NEXT_DOUBLE = "M12.4 5.5v13L19.8 12zM4.2 5.5v13L11.6 12z"
internal const val PATH_SHUFFLE =
  "M10.59 9.17L5.41 4 4 5.41l5.17 5.17 1.42-1.41zM14.5 4l2.04 2.04L4 18.59 5.41 20 17.96 7.46 20 9.5V4h-5.5zm.33 9.41l-1.41 1.41 3.13 3.13L14.5 20H20v-5.5l-2.04 2.04-3.13-3.13z"
internal const val PATH_REPEAT =
  "M7 7h10v3l4-4-4-4v3H5v6h2V7zm10 10H7v-3l-4 4 4 4v-3h12v-6h-2v4z"
internal const val PATH_INFO =
  "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z"
internal const val PATH_DELETE = "M6 7h12l-1 13H7L6 7zm3-4h6l1 2h4v2H4V5h4l1-2z"
internal const val PATH_CHECK = "M5 12.5l4.5 4.5L19 7"
internal const val PATH_SEARCH = "M10.5 4a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13zM15.4 15.4L21 21"
internal const val PATH_CLOSE = "M6 6l12 12M18 6L6 18"
internal const val PATH_PLUS = "M12 5v14M5 12h14"
internal const val PATH_CLOUD =
  "M6 18h11.5a3.8 3.8 0 0 0 .4-7.6 5.6 5.6 0 0 0-10.6-1.2A4.2 4.2 0 0 0 6 18z"

@Composable
internal fun WeatherIcon(modifier: Modifier = Modifier, kind: WeatherKind = WeatherKind.Cloudy) {
  val cloud = remember { parsePath(PATH_CLOUD) }
  Canvas(modifier) {
    val k = size.minDimension / 24f
    val outline = Color(0xFF3A3D4E)
    fun cloudAt(dy: Float = 0f) {
      translate(top = dy * k) {
        scale(k, k, pivot = Offset.Zero) {
          drawPath(cloud, Color.White)
          drawPath(cloud, outline, style = Stroke(width = 1.5f, join = StrokeJoin.Round))
        }
      }
    }
    when (kind) {
      WeatherKind.Sunny -> {
        val center = Offset(12f * k, 12f * k)
        drawCircle(Color(0xFFF3B35E), radius = 4.6f * k, center = center)
        for (i in 0 until 8) {
          val angle = i * (PI / 4.0)
          val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
          drawLine(
            color = Color(0xFFF3B35E),
            start = center + dir * (6.6f * k),
            end = center + dir * (9.2f * k),
            strokeWidth = 1.8f * k,
            cap = StrokeCap.Round,
          )
        }
      }
      WeatherKind.Cloudy -> {
        drawCircle(Color(0xFFF3B35E), radius = 4.2f * k, center = Offset(16.5f * k, 8f * k))
        cloudAt()
      }
      WeatherKind.Rainy -> {
        cloudAt(-2.5f)
        val drops = listOf(8.6f to 19.6f, 12.4f to 20.8f, 16.2f to 19.6f)
        for ((x, y) in drops) {
          drawLine(
            color = Color(0xFF6AA9E8),
            start = Offset(x * k, y * k),
            end = Offset((x - 1.2f) * k, (y + 2.4f) * k),
            strokeWidth = 1.8f * k,
            cap = StrokeCap.Round,
          )
        }
      }
      WeatherKind.Snowy -> {
        cloudAt(-2.5f)
        val flakes = listOf(8.4f to 21.2f, 12.2f to 22.2f, 16f to 21.2f)
        for ((x, y) in flakes) {
          drawCircle(Color.White, radius = 1.5f * k, center = Offset(x * k, y * k))
          drawCircle(
            outline,
            radius = 1.5f * k,
            center = Offset(x * k, y * k),
            style = Stroke(width = 0.8f * k),
          )
        }
      }
      WeatherKind.Foggy -> {
        cloudAt(-2.8f)
        for (y in listOf(19.6f, 22.2f)) {
          drawLine(
            color = outline.copy(alpha = 0.55f),
            start = Offset(6.2f * k, y * k),
            end = Offset(18.2f * k, y * k),
            strokeWidth = 2.6f * k,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = Color.White,
            start = Offset(6.2f * k, y * k),
            end = Offset(18.2f * k, y * k),
            strokeWidth = 1.5f * k,
            cap = StrokeCap.Round,
          )
        }
      }
    }
  }
}

@Composable
internal fun SvgIcon(
  d: String,
  tint: Color,
  modifier: Modifier = Modifier,
  stroke: Float? = null,
) {
  val path = remember(d) { parsePath(d) }
  Canvas(modifier) {
    val k = size.minDimension / 24f
    scale(k, k, pivot = Offset.Zero) {
      if (stroke != null) {
        drawPath(
          path,
          tint,
          style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      } else {
        drawPath(path, tint)
      }
    }
  }
}

internal fun parsePath(d: String): Path {
  val parser = PathParser()
  parser.parsePathString(d)
  return parser.toPath(Path())
}
