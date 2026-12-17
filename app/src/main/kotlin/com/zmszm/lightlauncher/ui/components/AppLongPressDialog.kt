@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.model.AppEntry
import com.zmszm.lightlauncher.util.AppShortcut
import com.zmszm.lightlauncher.util.launchAppShortcut
import com.zmszm.lightlauncher.util.loadAppShortcuts

@Composable
internal fun AppLongPressDialog(
  app: AppEntry,
  canUninstall: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onDismiss: () -> Unit,
  onAppInfo: () -> Unit,
  onUninstall: () -> Unit,
) {
  val context = LocalContext.current
  var shortcuts by remember(app.packageName) { mutableStateOf<List<AppShortcut>>(emptyList()) }
  LaunchedEffect(app.packageName) {
    shortcuts = loadAppShortcuts(context, app.packageName)
  }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = P.sheet,
    contentColor = P.ink,
    tonalElevation = 0.dp,
    scrimColor = P.scrim,
    dragHandle = { BottomSheetDefaults.DragHandle(color = P.sheetHandle) },
    shape = RoundedCornerShape(topStart = d(28f), topEnd = d(28f)),
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = d(16f))
          .padding(top = d(4f), bottom = d(16f)),
      verticalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
          bitmap = app.icon,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(d(50f)).clip(RoundedCornerShape(d(13f))),
        )
        Spacer(Modifier.width(d(12f)))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = app.label,
            fontSize = t(16f),
            fontWeight = FontWeight.Bold,
            color = P.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.height(d(2f)))
          Text(
            text = app.packageName,
            fontSize = t(11f),
            color = P.subInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      if (shortcuts.isNotEmpty()) {
        Spacer(Modifier.height(d(2f)))
        shortcuts.forEach { shortcut ->
          ShortcutRow(
            d = d,
            t = t,
            label = shortcut.label,
            icon = shortcut.icon,
            fallback = app.icon,
            onClick = {
              onDismiss()
              launchAppShortcut(context, app.packageName, shortcut.id)
            },
          )
        }
      }
      Spacer(Modifier.height(d(2f)))
      DialogActionRow(
        d = d,
        t = t,
        label = "应用信息",
        iconName = "info",
        destructive = false,
        onClick = onAppInfo,
      )
      if (canUninstall) {
        DialogActionRow(
          d = d,
          t = t,
          label = "卸载",
          iconName = "trash-2",
          destructive = true,
          onClick = onUninstall,
        )
      }
    }
  }
}

@Composable
private fun ShortcutRow(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  label: String,
  icon: androidx.compose.ui.graphics.ImageBitmap?,
  fallback: androidx.compose.ui.graphics.ImageBitmap,
  onClick: () -> Unit,
) {
  val rowShape = RoundedCornerShape(d(18f))
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(rowShape)
        .background(P.optionBg)
        .border(1.dp, P.optionBorder, rowShape)
        .clickable { onClick() }
        .padding(horizontal = d(14f), vertical = d(10f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Image(
      bitmap = icon ?: fallback,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(d(34f)).clip(RoundedCornerShape(d(9f))),
    )
    Spacer(Modifier.width(d(12f)))
    Text(
      text = label,
      fontSize = t(14f),
      fontWeight = FontWeight.Medium,
      color = P.ink,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun DialogActionRow(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  label: String,
  iconName: String,
  destructive: Boolean,
  onClick: () -> Unit,
) {
  val rowShape = RoundedCornerShape(d(18f))
  val tint = if (destructive) Color(0xFFE5484D) else P.ink
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(rowShape)
        .background(P.optionBg)
        .border(1.dp, P.optionBorder, rowShape)
        .clickable { onClick() }
        .padding(horizontal = d(14f), vertical = d(12f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    LucideIcon(name = iconName, tint = tint, modifier = Modifier.size(d(20f)), stroke = 1.75f)
    Spacer(Modifier.width(d(12f)))
    Text(
      text = label,
      fontSize = t(14f),
      fontWeight = FontWeight.Medium,
      color = tint,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
