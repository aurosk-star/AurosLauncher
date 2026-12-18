package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zmszm.lightlauncher.config.AmbientPalette
import com.zmszm.lightlauncher.config.GlassStyleItems
import com.zmszm.lightlauncher.config.ICON_SHAPE_ROUNDED
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.model.AppEntry

/** Mini home-screen preview at the top of the theme editor. */
@Composable
internal fun ThemePreviewCard(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  darkMode: Boolean,
  ambientPalette: AmbientPalette,
  glassStyleKey: String,
  iconStyleKey: String,
  iconShapeKey: String,
  apps: List<AppEntry>,
) {
  val palette = P
  val shape = RoundedCornerShape(d(26f))
  val ink = if (darkMode) Color.White else Color(0xFF17181C)
  val glassLabel = GlassStyleItems.firstOrNull { it.key == glassStyleKey }?.label ?: "标准"
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(d(210f))
        .clip(shape)
        .background(
          Brush.linearGradient(
            listOf(
              ambientPalette.top,
              ambientPalette.glowTop,
              ambientPalette.glowLeft,
              ambientPalette.glowRight,
            )
          )
        )
        .border(1.dp, palette.optionBorder, shape)
        .padding(d(16f))
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Text(
        text = "12月18日 · 星期五",
        fontSize = t(11f),
        color = ink.copy(alpha = 0.82f),
        lineHeight = t(15f),
      )
      Text(
        text = "02:33",
        fontSize = t(42f),
        fontWeight = FontWeight.Bold,
        color = ink,
        lineHeight = t(46f),
      )
      Text(
        text = "咸阳市 · 阴 0°",
        fontSize = t(11f),
        color = ink.copy(alpha = 0.86f),
        lineHeight = t(15f),
      )
      Spacer(Modifier.weight(1f))
      Row(verticalAlignment = Alignment.CenterVertically) {
        apps.take(4).forEach { app ->
          val visual = iconVisual(app, iconStyleKey, palette, darkMode)
          val iconShape = if (iconShapeKey == ICON_SHAPE_ROUNDED) RoundedCornerShape(d(13f)) else CircleShape
          Box(
            modifier =
              Modifier.size(d(36f))
                .clip(iconShape)
                .background(visual.bg)
                .border(1.dp, visual.border, iconShape),
            contentAlignment = Alignment.Center,
          ) {
            val mono = if (visual.monochrome) app.monochrome else null
            if (mono != null) {
              Image(
                bitmap = mono,
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize().padding(d(5f)),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(visual.tint),
              )
            } else {
              Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
              )
            }
          }
          Spacer(Modifier.width(d(8f)))
        }
        Spacer(Modifier.weight(1f))
      }
      Spacer(Modifier.height(d(10f)))
      val pillShape = RoundedCornerShape(d(17f))
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(d(34f))
            .clip(pillShape)
            .background(palette.pillBg)
            .border(1.dp, palette.pillBorder, pillShape)
            .padding(horizontal = d(12f)),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "问 AI：今天做什么？",
          fontSize = t(12f),
          fontWeight = FontWeight.Medium,
          color = palette.ink,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(text = "${glassLabel}玻璃", fontSize = t(10f), color = palette.subInk, maxLines = 1)
      }
    }
  }
}
