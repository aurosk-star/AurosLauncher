package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zmszm.lightlauncher.config.AmbientThemes
import com.zmszm.lightlauncher.config.GlassStyleItems
import com.zmszm.lightlauncher.config.ICON_SHAPE_CIRCLE
import com.zmszm.lightlauncher.config.ICON_SHAPE_ROUNDED
import com.zmszm.lightlauncher.config.ICON_STYLE_ANYCONS
import com.zmszm.lightlauncher.config.ICON_STYLE_COLOR
import com.zmszm.lightlauncher.config.ICON_STYLE_MONO
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.config.THEME_MODE_DARK
import com.zmszm.lightlauncher.config.THEME_MODE_LIGHT
import com.zmszm.lightlauncher.config.THEME_MODE_SYSTEM

internal data class ChoiceItem(val key: String, val label: String)

internal val ThemeModeChoices =
  listOf(
    ChoiceItem(THEME_MODE_SYSTEM, "跟随系统"),
    ChoiceItem(THEME_MODE_LIGHT, "浅色"),
    ChoiceItem(THEME_MODE_DARK, "深色"),
  )

internal val IconStyleChoices =
  listOf(
    ChoiceItem(ICON_STYLE_COLOR, "原色"),
    ChoiceItem(ICON_STYLE_MONO, "单色"),
    ChoiceItem(ICON_STYLE_ANYCONS, "Anycons"),
  )

internal val IconShapeChoices =
  listOf(
    ChoiceItem(ICON_SHAPE_CIRCLE, "圆形"),
    ChoiceItem(ICON_SHAPE_ROUNDED, "圆角方形"),
  )

@Composable
internal fun SectionLabel(d: (Float) -> Dp, t: (Float) -> TextUnit, text: String) {
  Text(
    text = text,
    fontSize = t(12f),
    fontWeight = FontWeight.Medium,
    color = P.ink.copy(alpha = 0.82f),
    modifier = Modifier.padding(horizontal = d(2f)),
  )
}

@Composable
internal fun Caption(d: (Float) -> Dp, t: (Float) -> TextUnit, text: String) {
  Text(
    text = text,
    fontSize = t(11f),
    color = P.subInk,
    lineHeight = t(15f),
    modifier = Modifier.padding(horizontal = d(4f)),
  )
}

@Composable
internal fun SegmentedSelector(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  items: List<ChoiceItem>,
  selectedKey: String,
  onSelect: (String) -> Unit,
) {
  Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
    items.forEach { item ->
      val selected = item.key == selectedKey
      val shape = RoundedCornerShape(d(20f))
      Box(
        modifier =
          Modifier.weight(1f)
            .height(d(40f))
            .clip(shape)
            .background(if (selected) P.filledBg else P.actionBg)
            .border(1.dp, if (selected) P.selectedBorder else P.actionBorder, shape)
            .clickable { onSelect(item.key) },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = item.label,
          fontSize = t(12.5f),
          fontWeight = FontWeight.Medium,
          color = if (selected) P.filledFg else P.ink,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
internal fun AmbientThemeSelector(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  selectedKey: String,
  onSelect: (String) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
      AmbientThemes.forEach { theme ->
        val selected = theme.key == selectedKey
        val shape = RoundedCornerShape(d(16f))
        Column(
          modifier =
            Modifier.weight(1f)
              .clip(shape)
              .background(P.optionBg)
              .border(
                if (selected) 1.6.dp else 1.dp,
                if (selected) P.selectedBorder else P.optionBorder,
                shape,
              )
              .clickable { onSelect(theme.key) }
              .padding(d(6f)),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(d(48f))
                .clip(RoundedCornerShape(d(11f)))
                .background(
                  Brush.linearGradient(
                    listOf(theme.light.top, theme.light.glowTop, theme.light.glowLeft, theme.light.glowRight)
                  )
                )
          ) {
            if (selected) {
              Box(
                modifier =
                  Modifier.align(Alignment.TopEnd)
                    .padding(d(4f))
                    .size(d(15f))
                    .clip(CircleShape)
                    .background(P.filledBg),
                contentAlignment = Alignment.Center,
              ) {
                SvgIcon(PATH_CHECK, P.filledFg, Modifier.size(d(9f)), stroke = 2.4f)
              }
            }
          }
          Spacer(Modifier.height(d(5f)))
          Text(
            text = theme.label,
            fontSize = t(12f),
            fontWeight = FontWeight.Medium,
            color = P.ink,
            maxLines = 1,
          )
        }
      }
    }
    Spacer(Modifier.height(d(6f)))
    val current = AmbientThemes.firstOrNull { it.key == selectedKey } ?: AmbientThemes.first()
    Caption(
      d,
      t,
      "${current.subtitle}。选择后自动切到氛围玻璃壁纸，玻璃胶囊会实时取样新配色。",
    )
  }
}

@Composable
internal fun ToggleRow(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  title: String,
  subtitle: String,
  checked: Boolean,
  onToggle: () -> Unit,
) {
  val shape = RoundedCornerShape(d(20f))
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(P.optionBg)
        .border(1.2.dp, if (checked) P.selectedBorder else P.optionBorder, shape)
        .clickable { onToggle() }
        .padding(horizontal = d(14f), vertical = d(10f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, fontSize = t(13f), fontWeight = FontWeight.SemiBold, color = P.ink)
      Spacer(Modifier.height(d(2f)))
      Text(text = subtitle, fontSize = t(11f), color = P.subInk, lineHeight = t(15f))
    }
    Spacer(Modifier.width(d(10f)))
    Box(
      modifier =
        Modifier.width(d(44f))
          .height(d(26f))
          .clip(RoundedCornerShape(d(13f)))
          .background(if (checked) P.filledBg else P.actionBg)
          .border(1.dp, if (checked) P.selectedBorder else P.actionBorder, RoundedCornerShape(d(13f)))
          .padding(d(3f)),
      contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
      Box(
        modifier =
          Modifier.size(d(20f))
            .clip(CircleShape)
            .background(if (checked) P.filledFg else P.ink.copy(alpha = 0.72f))
      )
    }
  }
}

private val GlassStyleChoices = GlassStyleItems.map { ChoiceItem(it.key, it.label) }

@Composable
internal fun GlassStyleSelector(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  selectedKey: String,
  onSelect: (String) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    SegmentedSelector(d, t, GlassStyleChoices, selectedKey, onSelect)
    Spacer(Modifier.height(d(6f)))
    val current = GlassStyleItems.firstOrNull { it.key == selectedKey } ?: GlassStyleItems.first()
    Caption(d, t, current.subtitle)
  }
}

@Composable
internal fun WallpaperOption(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val shape = RoundedCornerShape(d(20f))
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .shadow(elevation = 2.dp, shape = shape, ambientColor = Color(0x1F2B3A5E), spotColor = Color(0x1F2B3A5E))
        .clip(shape)
        .background(P.optionBg)
        .border(1.2.dp, if (selected) P.selectedBorder else P.optionBorder, shape)
        .clickable { onClick() }
        .padding(horizontal = d(14f), vertical = d(12f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, fontSize = t(14f), fontWeight = FontWeight.SemiBold, color = P.ink)
      Spacer(Modifier.height(d(2f)))
      Text(text = subtitle, fontSize = t(11f), color = P.subInk, lineHeight = t(15f))
    }
    Spacer(Modifier.width(d(10f)))
    Box(
      modifier =
        Modifier.size(d(22f)).clip(CircleShape)
          .background(if (selected) P.filledBg else Color.Transparent)
          .border(1.5.dp, if (selected) P.selectedBorder else P.optionBorder, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      if (selected) {
        SvgIcon(PATH_CHECK, P.filledFg, Modifier.size(d(13f)), stroke = 2.6f)
      }
    }
  }
}
