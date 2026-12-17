@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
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
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
      ListItem(
        leadingContent = {
          Image(
            bitmap = app.icon,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
          )
        },
        headlineContent = {
          Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        supportingContent = {
          Text(
            text = app.packageName,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
      )
      HorizontalDivider()
      shortcuts.forEach { shortcut ->
        ListItem(
          leadingContent = {
            Image(
              bitmap = shortcut.icon ?: app.icon,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)),
            )
          },
          headlineContent = {
            Text(
              text = shortcut.label,
              style = MaterialTheme.typography.bodyLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          colors = ListItemDefaults.colors(containerColor = Color.Transparent),
          modifier =
            Modifier.clickable {
              onDismiss()
              launchAppShortcut(context, app.packageName, shortcut.id)
            },
        )
      }
      ListItem(
        leadingContent = {
          LucideIcon(
            name = "info",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
            stroke = 1.75f,
          )
        },
        headlineContent = {
          Text(text = "应用信息", style = MaterialTheme.typography.bodyLarge)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable { onAppInfo() },
      )
      if (canUninstall) {
        ListItem(
          leadingContent = {
            LucideIcon(
              name = "trash-2",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(24.dp),
              stroke = 1.75f,
            )
          },
          headlineContent = {
            Text(
              text = "卸载",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.error,
            )
          },
          colors = ListItemDefaults.colors(containerColor = Color.Transparent),
          modifier = Modifier.clickable { onUninstall() },
        )
      }
    }
  }
}
