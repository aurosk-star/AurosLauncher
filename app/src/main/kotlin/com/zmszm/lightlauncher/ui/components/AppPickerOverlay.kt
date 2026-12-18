package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.data.hasCustomIcon
import com.zmszm.lightlauncher.model.AppEntry

/** App picker used by the theme editor to assign per-app custom icons. */
@Composable
internal fun AppPickerOverlay(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  apps: List<AppEntry>,
  iconRevision: Int,
  onDismiss: () -> Unit,
  onPick: (AppEntry) -> Unit,
  onReset: (AppEntry) -> Unit,
) {
  val context = LocalContext.current
  SheetOverlayScaffold(d = d, top = 8f, bottom = 8f) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(text = "自定义应用图标", fontSize = t(20f), fontWeight = FontWeight.Bold, color = P.ink)
      Spacer(Modifier.weight(1f))
      SheetPill(d, t, "返回", onDismiss)
    }
    Spacer(Modifier.height(d(4f)))
    Text(
      text = "点击应用为其选择新图标；已自定义的应用可单独重置。",
      fontSize = t(11f),
      color = P.subInk,
      lineHeight = t(15f),
    )
    Spacer(Modifier.height(d(8f)))
    Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
      apps.forEach { app ->
        val customized = remember(app, iconRevision) { hasCustomIcon(context, app.packageName, app.activityName) }
        AppListRow(
          app = app,
          d = d,
          t = t,
          iconSize = 40f,
          iconCircle = true,
          subtitle = if (customized) "已自定义图标" else app.packageName,
          trailing = {
            if (customized) {
              Text(
                text = "重置",
                fontSize = t(12f),
                fontWeight = FontWeight.Medium,
                color = P.ink,
                modifier =
                  Modifier.clip(RoundedCornerShape(d(14f)))
                    .clickable { onReset(app) }
                    .padding(horizontal = d(10f), vertical = d(6f)),
              )
            } else {
              Text(text = "选择", fontSize = t(12f), color = P.subInk)
            }
          },
          onClick = { onPick(app) },
        )
      }
    }
  }
}
