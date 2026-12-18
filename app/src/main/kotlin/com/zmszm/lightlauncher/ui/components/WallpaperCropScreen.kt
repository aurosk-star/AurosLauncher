package com.zmszm.lightlauncher.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

/** Full-screen wallpaper cropper: pan + pinch zoom, then save the viewport as the custom wallpaper. */
@Composable
internal fun WallpaperCropScreen(
  bitmap: Bitmap,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onCancel: () -> Unit,
  onApply: (zoom: Float, offsetXFraction: Float, offsetYFraction: Float, viewportAspect: Float) -> Unit,
) {
  val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
  var zoom by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }
  var viewportSize by remember { mutableStateOf(IntSize.Zero) }

  fun baseScaleFor(width: Int, height: Int): Float =
    if (width <= 0 || height <= 0) 1f
    else max(width / bitmap.width.toFloat(), height / bitmap.height.toFloat())

  fun clampOffset(next: Offset, nextZoom: Float, width: Int, height: Int): Offset {
    if (width <= 0 || height <= 0) return Offset.Zero
    val scale = baseScaleFor(width, height) * nextZoom
    val maxX = ((bitmap.width * scale - width) / 2f).coerceAtLeast(0f)
    val maxY = ((bitmap.height * scale - height) / 2f).coerceAtLeast(0f)
    return Offset(next.x.coerceIn(-maxX, maxX), next.y.coerceIn(-maxY, maxY))
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black)
        .onSizeChanged { viewportSize = it }
  ) {
    Canvas(
      modifier =
        Modifier.fillMaxSize().pointerInput(bitmap) {
          detectTransformGestures { _, pan, zoomChange, _ ->
            val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
            zoom = nextZoom
            offset = clampOffset(offset + pan, nextZoom, viewportSize.width, viewportSize.height)
          }
        }
    ) {
      val base = baseScaleFor(size.width.toInt(), size.height.toInt())
      val scale = base * zoom
      val dw = bitmap.width * scale
      val dh = bitmap.height * scale
      val left = (size.width - dw) / 2f + offset.x
      val top = (size.height - dh) / 2f + offset.y
      drawImage(
        image = imageBitmap,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(dw.roundToInt().coerceAtLeast(1), dh.roundToInt().coerceAtLeast(1)),
        filterQuality = FilterQuality.High,
      )
      // Subtle inner frame to indicate the crop viewport (actual crop is the whole viewport).
      drawRoundRect(
        color = Color.White.copy(alpha = 0.22f),
        style = Stroke(width = 1.5.dp.toPx()),
      )
    }

    Row(
      modifier =
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = d(16f), vertical = d(10f)),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = "裁剪壁纸", fontSize = t(16f), fontWeight = FontWeight.Bold, color = Color.White)
      Spacer(Modifier.weight(1f))
      val pill = RoundedCornerShape(d(18f))
      Box(
        modifier =
          Modifier.clip(pill).background(Color.Black.copy(alpha = 0.45f)).clickable { onCancel() }
            .padding(horizontal = d(14f), vertical = d(8f))
      ) {
        Text(text = "取消", fontSize = t(13f), color = Color.White)
      }
      Spacer(Modifier.width(d(8f)))
      Box(
        modifier =
          Modifier.clip(pill).background(Color.White.copy(alpha = 0.92f)).clickable {
            val vw = viewportSize.width
            val vh = viewportSize.height
            if (vw > 0 && vh > 0) {
              onApply(
                zoom,
                offset.x / vw,
                offset.y / vh,
                vh.toFloat() / vw.toFloat(),
              )
            }
          }.padding(horizontal = d(16f), vertical = d(8f))
      ) {
        Text(text = "完成", fontSize = t(13f), fontWeight = FontWeight.Medium, color = Color(0xFF17181C))
      }
    }
    Text(
      text = "拖动平移 · 双指缩放",
      fontSize = t(12f),
      color = Color.White.copy(alpha = 0.82f),
      modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = d(20f)),
    )
  }
}
