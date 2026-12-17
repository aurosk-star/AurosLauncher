@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private val SheetDestructiveRed = Color(0xFFE5484D)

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
    containerColor = Color.Transparent,
    contentColor = P.ink,
    tonalElevation = 0.dp,
    scrimColor = P.scrim,
    dragHandle = null,
    shape = RoundedCornerShape(0.dp),
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
  ) {
    FloatingSheetCard(d = d) {
      Text(
        text = app.label,
        fontSize = t(22f),
        fontWeight = FontWeight.Bold,
        color = P.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(d(2f)))
      Text(
        text = app.packageName,
        fontSize = t(12f),
        color = P.subInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(d(12f)))
      shortcuts.forEach { shortcut ->
        SheetActionRow(
          d = d,
          t = t,
          label = shortcut.label,
          onClick = {
            onDismiss()
            launchAppShortcut(context, app.packageName, shortcut.id)
          },
          leading = {
            Image(
              bitmap = shortcut.icon ?: app.icon,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(d(24f)).clip(RoundedCornerShape(d(7f))),
            )
          },
        )
      }
      SheetActionRow(
        d = d,
        t = t,
        label = "应用信息",
        onClick = onAppInfo,
        leading = {
          LucideIcon(
            name = "info",
            tint = P.ink,
            modifier = Modifier.size(d(22f)),
            stroke = 1.75f,
          )
        },
      )
      if (canUninstall) {
        SheetActionRow(
          d = d,
          t = t,
          label = "卸载",
          tint = SheetDestructiveRed,
          onClick = onUninstall,
          leading = {
            LucideIcon(
              name = "trash-2",
              tint = SheetDestructiveRed,
              modifier = Modifier.size(d(22f)),
              stroke = 1.75f,
            )
          },
        )
      }
      Spacer(Modifier.height(d(14f)))
      SheetPrimaryButton(d = d, t = t, label = "完成", onClick = onDismiss)
    }
  }
}
