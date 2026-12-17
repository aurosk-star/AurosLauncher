package com.zmszm.lightlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.zmszm.lightlauncher.config.AmbientPalette
import com.zmszm.lightlauncher.config.MODE_AMBIENT
import com.zmszm.lightlauncher.config.MODE_CUSTOM
import com.zmszm.lightlauncher.config.ambientTheme
import com.zmszm.lightlauncher.model.LoadedWallpaper
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure wallpaper source for the glass backdrop layer. No readability veil or scrim is baked here,
 * so liquid glass samples undistorted wallpaper colours (same as the library's photo preview).
 */
@Composable
internal fun WallpaperBackdrop(
  mode: String,
  systemWallpaper: LoadedWallpaper?,
  darkMode: Boolean,
  ambientThemeKey: String,
  customWallpaper: LoadedWallpaper? = null,
  ambientPaletteOverride: AmbientPalette? = null,
) {
  Canvas(modifier = Modifier.fillMaxSize()) {
    val customActive = mode == MODE_CUSTOM && customWallpaper != null
    if (mode == MODE_AMBIENT || (mode == MODE_CUSTOM && !customActive)) {
      drawAmbientWallpaper(darkMode, ambientThemeKey, ambientPaletteOverride)
      return@Canvas
    }
    val image = if (customActive) customWallpaper.image else systemWallpaper?.image
    if (image == null) return@Canvas
    val iw = image.width.toFloat()
    val ih = image.height.toFloat()
    if (iw <= 0f || ih <= 0f) return@Canvas
    // cover: scale so both dimensions fill the screen, then center-crop.
    val factor = max(size.width / iw, size.height / ih)
    val dw = (iw * factor).roundToInt().coerceAtLeast(1)
    val dh = (ih * factor).roundToInt().coerceAtLeast(1)
    val dx = ((size.width - dw) / 2f).roundToInt()
    val dy = ((size.height - dh) / 2f).roundToInt()
    drawImage(
      image = image,
      srcOffset = IntOffset.Zero,
      srcSize = IntSize(image.width, image.height),
      dstOffset = IntOffset(dx, dy),
      dstSize = IntSize(dw, dh),
      filterQuality = FilterQuality.Medium,
    )
  }
}

/**
 * Readability veil + top scrim for the native wallpaper. Drawn as a sibling above the backdrop source
 * and below the clock/capsules, so it keeps text legible without polluting glass sampling.
 */
@Composable
internal fun ReadabilityVeil(visible: Boolean, wallpaperDark: Boolean) {
  if (!visible) return
  Canvas(modifier = Modifier.fillMaxSize()) {
    // Subtle global veil so text and glass stay legible on any wallpaper.
    drawRect(if (wallpaperDark) Color(0x33000000) else Color(0x14FFFFFF))
    // Stronger top gradient behind the date/time block.
    val topScrim =
      if (wallpaperDark) {
        Brush.verticalGradient(
          0f to Color(0x8C000000),
          1f to Color(0x00000000),
          startY = 0f,
          endY = size.height * 0.42f,
        )
      } else {
        Brush.verticalGradient(
          0f to Color(0x80FFFFFF),
          1f to Color(0x00FFFFFF),
          startY = 0f,
          endY = size.height * 0.42f,
        )
      }
    drawRect(brush = topScrim, size = size)
  }
}

internal fun DrawScope.drawAmbientWallpaper(
  dark: Boolean,
  themeKey: String,
  paletteOverride: AmbientPalette? = null,
) {
  val w = size.width
  val h = size.height
  val theme = ambientTheme(themeKey)
  val pal = paletteOverride ?: if (dark) theme.dark else theme.light
  drawRect(
    brush = Brush.verticalGradient(listOf(pal.top, pal.bottom)),
    size = size,
  )

  fun blob(cx: Float, cy: Float, r: Float, color: Color, alpha: Float) {
    val center = Offset(w * cx, h * cy)
    val radius = w * r
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
          center = center,
          radius = radius,
        ),
      radius = radius,
      center = center,
    )
  }

  val alphaBoost = if (dark) 0.82f else 1f
  // Slightly more saturated glows so refraction / edge bleed read clearly through the glass.
  blob(0.92f, 0.30f, 0.44f, pal.glowTop, 0.90f * alphaBoost)
  blob(0.12f, 0.74f, 0.52f, pal.glowLeft, 0.84f * alphaBoost)
  blob(0.74f, 0.84f, 0.38f, pal.glowRight, 0.78f * alphaBoost)
  // Bottom glass-color blobs that show through the pills
  blob(0.28f, 0.95f, 0.40f, pal.pillPink, 0.90f * alphaBoost)
  blob(0.80f, 0.96f, 0.38f, pal.pillPurple, 0.90f * alphaBoost)
  blob(0.42f, 1.02f, 0.42f, pal.pillBlue, 0.84f * alphaBoost)

  // Soft glass ring
  val ringCenter = Offset(w * (170f / 412f), h * (490f / 916f))
  drawCircle(
    color = Color.White.copy(alpha = if (dark) 0.14f else 0.40f),
    radius = w * (130f / 412f),
    center = ringCenter,
    style = Stroke(width = w * (18f / 412f)),
  )

  // Accent dot follows the selected theme palette.
  drawCircle(
    color = pal.dot.copy(alpha = if (dark) 0.92f else 0.86f),
    radius = w * (7f / 412f),
    center = Offset(w * (343f / 412f), h * (325f / 916f)),
  )
}
