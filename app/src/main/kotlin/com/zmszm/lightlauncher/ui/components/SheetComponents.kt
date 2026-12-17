package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zmszm.lightlauncher.config.P

@Composable
internal fun SheetAction(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  label: String,
  filled: Boolean,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  onClick: () -> Unit,
) {
  val shape = RoundedCornerShape(d(22f))
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(d(44f))
        .clip(shape)
        .background(if (enabled && filled) P.filledBg else P.actionBg)
        .border(1.dp, if (enabled && filled) Color.Transparent else P.actionBorder, shape)
        .clickable(enabled = enabled) { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      fontSize = t(13f),
      fontWeight = FontWeight.Medium,
      color = if (!enabled) P.subInk else if (filled) P.filledFg else P.ink,
      maxLines = 1,
    )
  }
}

@Composable
internal fun SheetPill(d: (Float) -> Dp, t: (Float) -> TextUnit, label: String, onClick: () -> Unit) {
  val shape = RoundedCornerShape(d(16f))
  Box(
    modifier =
      Modifier.height(d(32f))
        .shadow(elevation = 3.dp, shape = shape, ambientColor = Color(0x262B3A5E), spotColor = Color(0x262B3A5E))
        .clip(shape)
        .background(P.pillBg)
        .border(1.dp, P.pillBorder, shape)
        .clickable { onClick() }
        .padding(horizontal = d(12f)),
    contentAlignment = Alignment.Center,
  ) {
    Text(text = label, fontSize = t(11f), fontWeight = FontWeight.Medium, color = P.ink, maxLines = 1)
  }
}
