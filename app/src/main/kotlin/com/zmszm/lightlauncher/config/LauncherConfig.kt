package com.zmszm.lightlauncher.config

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal const val MODE_NATIVE = "native"
internal const val MODE_AMBIENT = "ambient"
internal const val MODE_CUSTOM = "custom"

internal data class LauncherPalette(
  val ink: Color,
  val subInk: Color,
  val sheet: Color,
  val sheetHandle: Color,
  val scrim: Color,
  val optionBg: Color,
  val optionBorder: Color,
  val selectedBorder: Color,
  val pillBg: Color,
  val pillBorder: Color,
  val actionBg: Color,
  val actionBorder: Color,
  val tileBg: Color,
  val tileBorder: Color,
  val filledBg: Color,
  val filledFg: Color,
)

internal val LightPalette =
  LauncherPalette(
    ink = Color(0xFF17181C),
    subInk = Color(0xFF6E6F77),
    sheet = Color(0xFFFBF9FC),
    sheetHandle = Color(0x4217181C),
    scrim = Color(0x3317181C),
    optionBg = Color(0xEBFFFFFF),
    optionBorder = Color(0x2217181C),
    selectedBorder = Color(0xFF17181C),
    pillBg = Color(0xF2FFFFFF),
    pillBorder = Color(0xCCFFFFFF),
    actionBg = Color(0xF0FFFFFF),
    actionBorder = Color(0x2617181C),
    tileBg = Color(0x8CFFFFFF),
    tileBorder = Color(0xD9FFFFFF),
    filledBg = Color(0xFF17181C),
    filledFg = Color(0xFFFFFFFF),
  )

internal val DarkPalette =
  LauncherPalette(
    ink = Color(0xFFF2F0F4),
    subInk = Color(0xFFA6A4AF),
    sheet = Color(0xFF17181D),
    sheetHandle = Color(0x66FFFFFF),
    scrim = Color(0x99000000),
    optionBg = Color(0xF0202229),
    optionBorder = Color(0x2EFFFFFF),
    selectedBorder = Color(0xFFF2F0F4),
    pillBg = Color(0xF2262930),
    pillBorder = Color(0x3DFFFFFF),
    actionBg = Color(0xF022252C),
    actionBorder = Color(0x33FFFFFF),
    tileBg = Color(0x2EFFFFFF),
    tileBorder = Color(0x40FFFFFF),
    filledBg = Color(0xFFF2F0F4),
    filledFg = Color(0xFF17181D),
  )

internal val LocalPalette = staticCompositionLocalOf { LightPalette }

internal val P: LauncherPalette
  @Composable @ReadOnlyComposable get() = LocalPalette.current

// Unified foreground/control colors used by every glass surface (dock, capsules, drawer...).
internal fun glassInk(darkMode: Boolean): Color = if (darkMode) Color.White else Color(0xFF15161A)
internal fun glassSubInk(darkMode: Boolean): Color = glassInk(darkMode).copy(alpha = 0.62f)
internal fun glassControlBg(darkMode: Boolean): Color = glassInk(darkMode).copy(alpha = 0.15f)
internal fun glassControlBorder(darkMode: Boolean): Color = glassInk(darkMode).copy(alpha = 0.16f)

internal data class GlassStyleItem(val key: String, val label: String, val subtitle: String)

internal val GlassStyleItems =
  listOf(
    GlassStyleItem("regular", "标准", "8pt 模糊 + 内部折射，最通透，能看清壁纸层次"),
    GlassStyleItem("thick", "厚实", "12pt 强模糊与磨砂厚度，文字更清晰"),
    GlassStyleItem("frosted", "毛玻璃", "只做高斯模糊与提亮，无折射，接近 iOS 毛玻璃"),
    GlassStyleItem("solid", "纯色", "关闭液体玻璃，改用主题纯色胶囊，最省电"),
  )

internal const val THEME_MODE_SYSTEM = "system"
internal const val THEME_MODE_LIGHT = "light"
internal const val THEME_MODE_DARK = "dark"

internal const val ICON_STYLE_COLOR = "color"
internal const val ICON_STYLE_MONO = "mono"
internal const val ICON_STYLE_ANYCONS = "anycons"
internal const val ICON_SOURCE_SYSTEM = "system"
internal const val ICON_SOURCE_DEFAULT = "default"
internal const val ICON_SHAPE_CIRCLE = "circle"
internal const val ICON_SHAPE_ROUNDED = "rounded"

internal data class AmbientPalette(
  val top: Color,
  val bottom: Color,
  val glowTop: Color,
  val glowLeft: Color,
  val glowRight: Color,
  val pillPink: Color,
  val pillPurple: Color,
  val pillBlue: Color,
  val dot: Color,
)

internal data class AmbientTheme(
  val key: String,
  val label: String,
  val subtitle: String,
  val light: AmbientPalette,
  val dark: AmbientPalette,
)

internal val AmbientThemes =
  listOf(
    AmbientTheme(
      key = "moon",
      label = "月白",
      subtitle = "粉紫蓝柔光，最贴近当前液态玻璃的默认配色",
      light =
        AmbientPalette(
          top = Color(0xFFFBF9F8),
          bottom = Color(0xFFF4F1F7),
          glowTop = Color(0xFFFFC6DC),
          glowLeft = Color(0xFFCEC6FF),
          glowRight = Color(0xFFC9DEFF),
          pillPink = Color(0xFFFF99C4),
          pillPurple = Color(0xFFB39FFF),
          pillBlue = Color(0xFF93CBFF),
          dot = Color(0xFFF23889),
        ),
      dark =
        AmbientPalette(
          top = Color(0xFF14131A),
          bottom = Color(0xFF1B1826),
          glowTop = Color(0xFF84406A),
          glowLeft = Color(0xFF554CA0),
          glowRight = Color(0xFF315690),
          pillPink = Color(0xFF9A4371),
          pillPurple = Color(0xFF6253B8),
          pillBlue = Color(0xFF2F62AA),
          dot = Color(0xFFF23889),
        ),
    ),
    AmbientTheme(
      key = "ocean",
      label = "海盐",
      subtitle = "薄荷与海盐蓝，清凉通透，适合玻璃折射显色",
      light =
        AmbientPalette(
          top = Color(0xFFF7FBFC),
          bottom = Color(0xFFEEF5F8),
          glowTop = Color(0xFFB9EFE9),
          glowLeft = Color(0xFFBED8FF),
          glowRight = Color(0xFFC9F2DC),
          pillPink = Color(0xFF9FE8E0),
          pillPurple = Color(0xFFA9C7FF),
          pillBlue = Color(0xFFA5E4D0),
          dot = Color(0xFF1DA8A0),
        ),
      dark =
        AmbientPalette(
          top = Color(0xFF0F171B),
          bottom = Color(0xFF122127),
          glowTop = Color(0xFF2C6E72),
          glowLeft = Color(0xFF2F568C),
          glowRight = Color(0xFF2C7360),
          pillPink = Color(0xFF3A8D8E),
          pillPurple = Color(0xFF3A6AA8),
          pillBlue = Color(0xFF2F8572),
          dot = Color(0xFF39D6C8),
        ),
    ),
    AmbientTheme(
      key = "dusk",
      label = "暮紫",
      subtitle = "暮色紫与星雾蓝，安静、偏夜间的氛围",
      light =
        AmbientPalette(
          top = Color(0xFFF9F7FD),
          bottom = Color(0xFFF1EEF9),
          glowTop = Color(0xFFE4C8FF),
          glowLeft = Color(0xFFC9C4FF),
          glowRight = Color(0xFFF0C9EA),
          pillPink = Color(0xFFD9B8FF),
          pillPurple = Color(0xFFBEB6FF),
          pillBlue = Color(0xFFE6B6E0),
          dot = Color(0xFF8E63F2),
        ),
      dark =
        AmbientPalette(
          top = Color(0xFF15121C),
          bottom = Color(0xFF1E182B),
          glowTop = Color(0xFF6C429C),
          glowLeft = Color(0xFF4D4BA8),
          glowRight = Color(0xFF7A3E8C),
          pillPink = Color(0xFF8048AE),
          pillPurple = Color(0xFF5B4FC0),
          pillBlue = Color(0xFF75449E),
          dot = Color(0xFFA77BFF),
        ),
    ),
    AmbientTheme(
      key = "sunset",
      label = "晚霞",
      subtitle = "暖桃与珊瑚粉，温暖明亮，适合黄昏氛围",
      light =
        AmbientPalette(
          top = Color(0xFFFDF9F5),
          bottom = Color(0xFFFAF0EA),
          glowTop = Color(0xFFFFD0B5),
          glowLeft = Color(0xFFFFC0CB),
          glowRight = Color(0xFFD8C6FF),
          pillPink = Color(0xFFFFB08F),
          pillPurple = Color(0xFFFF9FB8),
          pillBlue = Color(0xFFC8B4FF),
          dot = Color(0xFFFF6B4A),
        ),
      dark =
        AmbientPalette(
          top = Color(0xFF1B1414),
          bottom = Color(0xFF271A1B),
          glowTop = Color(0xFFA85B3A),
          glowLeft = Color(0xFF8A4D68),
          glowRight = Color(0xFF6E437A),
          pillPink = Color(0xFFB5643E),
          pillPurple = Color(0xFF8D4A7E),
          pillBlue = Color(0xFF6C4A8A),
          dot = Color(0xFFFF7F5C),
        ),
    ),
  )

internal fun ambientTheme(key: String): AmbientTheme =
  AmbientThemes.firstOrNull { it.key == key } ?: AmbientThemes.first()

/** Maps a Material 3 dynamic/static color scheme onto the launcher's surface palette. */
internal fun materialYouPalette(s: ColorScheme): LauncherPalette =
  LauncherPalette(
    ink = s.onSurface,
    subInk = s.onSurfaceVariant,
    sheet = s.surfaceContainerHigh,
    sheetHandle = s.onSurfaceVariant.copy(alpha = 0.45f),
    scrim = s.scrim.copy(alpha = 0.36f),
    optionBg = s.surfaceContainerHigh.copy(alpha = 0.96f),
    optionBorder = s.outlineVariant.copy(alpha = 0.55f),
    selectedBorder = s.primary,
    pillBg = s.surfaceContainerHighest.copy(alpha = 0.95f),
    pillBorder = s.outlineVariant.copy(alpha = 0.75f),
    actionBg = s.surfaceContainerHigh.copy(alpha = 0.95f),
    actionBorder = s.outlineVariant.copy(alpha = 0.70f),
    tileBg = s.surfaceContainerHighest.copy(alpha = 0.55f),
    tileBorder = s.outlineVariant.copy(alpha = 0.70f),
    filledBg = s.primary,
    filledFg = s.onPrimary,
  )

/** Ambient wallpaper palette derived from the wallpaper's Material You colors. */
internal fun materialYouAmbientPalette(s: ColorScheme): AmbientPalette =
  AmbientPalette(
    top = s.surface,
    bottom = s.surfaceContainerLow,
    glowTop = s.primaryContainer,
    glowLeft = s.secondaryContainer,
    glowRight = s.tertiaryContainer,
    pillPink = s.primaryContainer,
    pillPurple = s.secondaryContainer,
    pillBlue = s.tertiaryContainer,
    dot = s.primary,
  )

