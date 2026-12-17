package com.zmszm.lightlauncher.ui.components

import androidx.compose.ui.graphics.Color
import com.zmszm.lightlauncher.config.ICON_STYLE_ANYCONS
import com.zmszm.lightlauncher.config.ICON_STYLE_MONO
import com.zmszm.lightlauncher.config.ICON_STYLE_COLOR
import com.zmszm.lightlauncher.config.LauncherPalette
import com.zmszm.lightlauncher.model.AppEntry

internal data class IconVisual(
  val bg: Color,
  val border: Color,
  val tint: Color,
  val monochrome: Boolean,
)

private val AnyconPairsLight =
  listOf(
    Color(0xFFFFD9E2) to Color(0xFF7A2942),
    Color(0xFFD9E4FF) to Color(0xFF273C77),
    Color(0xFFD5F2E3) to Color(0xFF1E5C42),
    Color(0xFFF6E4C5) to Color(0xFF6B4A17),
    Color(0xFFE6DCFF) to Color(0xFF46308A),
    Color(0xFFCDEFF5) to Color(0xFF155C67),
  )

private val AnyconPairsDark =
  listOf(
    Color(0xFF5B2F42) to Color(0xFFFFD9E2),
    Color(0xFF2F4166) to Color(0xFFD9E4FF),
    Color(0xFF2A4E41) to Color(0xFFD5F2E3),
    Color(0xFF56452B) to Color(0xFFF6E4C5),
    Color(0xFF433561) to Color(0xFFE6DCFF),
    Color(0xFF244C56) to Color(0xFFCDEFF5),
  )

internal fun iconVisual(
  app: AppEntry,
  styleKey: String,
  palette: LauncherPalette,
  dark: Boolean,
): IconVisual {
  val hasMono = app.monochrome != null
  return when {
    styleKey == ICON_STYLE_ANYCONS && hasMono -> {
      val pairs = if (dark) AnyconPairsDark else AnyconPairsLight
      val index = Math.floorMod(app.packageName.hashCode(), pairs.size)
      val (bg, tint) = pairs[index]
      IconVisual(bg = bg, border = tint.copy(alpha = 0.22f), tint = tint, monochrome = true)
    }
    styleKey == ICON_STYLE_MONO && hasMono -> {
      IconVisual(bg = palette.tileBg, border = palette.tileBorder, tint = palette.ink, monochrome = true)
    }
    styleKey == ICON_STYLE_COLOR && hasMono -> {
      IconVisual(bg = palette.tileBg, border = palette.tileBorder, tint = palette.ink, monochrome = false)
    }
    // Anycon / mono requested but the app has no monochrome layer: fall back to the color icon.
    else -> IconVisual(bg = palette.tileBg, border = palette.tileBorder, tint = palette.ink, monochrome = false)
  }
}
