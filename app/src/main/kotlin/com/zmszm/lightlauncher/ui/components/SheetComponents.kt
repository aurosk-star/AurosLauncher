package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.zmszm.lightlauncher.config.P

@Composable
internal fun FullscreenDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
  Dialog(
    onDismissRequest = onDismissRequest,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    val view = LocalView.current
    val lightBars = P.sheet.luminance() > 0.5f
    SideEffect {
      val window = (view.parent as? DialogWindowProvider)?.window
      if (window != null) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = lightBars
          isAppearanceLightNavigationBars = lightBars
        }
      }
    }
    content()
  }
}

@Composable
internal fun SheetOverlayScaffold(
  d: (Float) -> Dp,
  top: Float = 10f,
  bottom: Float = 8f,
  content: @Composable ColumnScope.() -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize().background(P.sheet).statusBarsPadding().navigationBarsPadding()) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(horizontal = d(20f))
          .padding(top = d(top), bottom = d(bottom)),
      content = content,
    )
  }
}

@Composable
internal fun SheetPageScaffold(
  d: (Float) -> Dp,
  top: Float = 10f,
  bottom: Float = 24f,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(P.sheet)
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = d(20f))
        .padding(top = d(top), bottom = d(bottom)),
    content = content,
  )
}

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

/**
 * Floating rounded sheet card matching the reference style: inset from the screen edges,
 * a small centered grabber at the top, generous horizontal padding and no per-row borders.
 */
@Composable
internal fun FloatingSheetCard(
  d: (Float) -> Dp,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(d(32f))
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = d(12f))
        .padding(bottom = d(12f)),
  ) {
    Column(
      modifier =
        modifier
          .fillMaxWidth()
          .shadow(d(18f), shape, clip = false)
          .clip(shape)
          .background(P.sheet)
          .padding(horizontal = d(22f))
          .padding(top = d(10f), bottom = d(18f)),
      horizontalAlignment = Alignment.Start,
    ) {
      SheetDragHandle(d = d, color = P.sheetHandle)
      Spacer(Modifier.height(d(12f)))
      content()
    }
  }
}

/** Small rounded grab bar shown at the top of sheet surfaces. */
@Composable
internal fun SheetDragHandle(d: (Float) -> Dp, color: Color) {
  Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    Box(
      modifier =
        Modifier.width(d(42f))
          .height(d(4f))
          .clip(RoundedCornerShape(50))
          .background(color)
    )
  }
}

@Composable
internal fun SheetActionRow(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  label: String,
  tint: Color = P.ink,
  trailing: (@Composable () -> Unit)? = null,
  onClick: () -> Unit,
  leading: @Composable () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(d(16f)))
        .clickable { onClick() }
        .padding(horizontal = d(2f), vertical = d(11f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(modifier = Modifier.size(d(24f)), contentAlignment = Alignment.Center) { leading() }
    Spacer(Modifier.width(d(16f)))
    Text(
      text = label,
      modifier = Modifier.weight(1f),
      fontSize = t(15f),
      fontWeight = FontWeight.Medium,
      color = tint,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    trailing?.invoke()
  }
}
