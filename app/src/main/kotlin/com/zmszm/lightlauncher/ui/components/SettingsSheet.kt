package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.model.AppEntry

internal data class DockSettingsState(
  val apps: List<AppEntry> = emptyList(),
  val dockPackages: List<String> = emptyList(),
  val onDockPackagesChange: (List<String>) -> Unit = {},
  val dockIcons: Map<String, String> = emptyMap(),
  val onDockIconChange: (String, String) -> Unit = { _, _ -> },
  val aiPackage: String? = null,
  val onAiPackageChange: (String?) -> Unit = {},
  val aiVisible: Boolean = true,
  val onAiVisibleChange: (Boolean) -> Unit = {},
  val aiIcon: String? = null,
  val onAiIconChange: (String) -> Unit = {},
  val startAiPicker: Boolean = false,
  val onAiPickerConsumed: () -> Unit = {},
)

internal data class NotificationSettings(
  val enabled: Boolean = true,
  val onEnabledChange: (Boolean) -> Unit = {},
  val dockBadgesEnabled: Boolean = true,
  val onDockBadgesEnabledChange: (Boolean) -> Unit = {},
  val hideOngoing: Boolean = true,
  val onHideOngoingChange: (Boolean) -> Unit = {},
  val privacy: Boolean = false,
  val onPrivacyChange: (Boolean) -> Unit = {},
  val showSilent: Boolean = false,
  val onShowSilentChange: (Boolean) -> Unit = {},
)

@Composable
internal fun SettingsSheet(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  isDefault: Boolean,
  onOpenThemeEditor: () -> Unit,
  onOpenPermissionGuide: () -> Unit,
  onDefaultClick: () -> Unit,
  onSystemSettings: () -> Unit,
  onClose: () -> Unit,
  dockSettings: DockSettingsState = DockSettingsState(),
  notificationSettings: NotificationSettings = NotificationSettings(),
  clockCentered: Boolean = false,
  onClockCenteredChange: (Boolean) -> Unit = {},
  hideStatusBar: Boolean = false,
  onHideStatusBarChange: (Boolean) -> Unit = {},
) {
  SheetPageScaffold(d = d) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(text = "桌面设置", fontSize = t(22f), fontWeight = FontWeight.Bold, color = P.ink)
      Spacer(Modifier.weight(1f))
      SheetPill(d, t, "完成", onClose)
    }

    // ---------------- 主题与图标 ----------------
    Spacer(Modifier.height(d(18f)))
    Text(text = "主题与图标", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
    Spacer(Modifier.height(d(8f)))
    SheetAction(
      d = d,
      t = t,
      label = "打开主题编辑器（外观 / 壁纸 / 图标字体 / 主题分享）",
      filled = false,
      onClick = onOpenThemeEditor,
    )

    // ---------------- 桌面 ----------------
    Spacer(Modifier.height(d(20f)))
    Text(text = "桌面", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
    Spacer(Modifier.height(d(8f)))
    Row(horizontalArrangement = Arrangement.spacedBy(d(10f))) {
      if (!isDefault) {
        SheetAction(
          d = d,
          t = t,
          label = "设为默认桌面",
          filled = true,
          modifier = Modifier.weight(1f),
          onClick = onDefaultClick,
        )
      }
      SheetAction(
        d = d,
        t = t,
        label = "系统桌面设置",
        filled = false,
        modifier = Modifier.weight(1f),
        onClick = onSystemSettings,
      )
    }
    Spacer(Modifier.height(d(8f)))
    ToggleRow(
      d = d,
      t = t,
      title = "时钟居中显示",
      subtitle = "将日期、时间与天气水平居中显示在桌面顶部",
      checked = clockCentered,
      onToggle = { onClockCenteredChange(!clockCentered) },
    )
    Spacer(Modifier.height(d(8f)))
    ToggleRow(
      d = d,
      t = t,
      title = "隐藏状态栏",
      subtitle = "隐藏主屏顶部状态栏，抽屉与设置页仍保持显示",
      checked = hideStatusBar,
      onToggle = { onHideStatusBarChange(!hideStatusBar) },
    )

    // ---------------- 首屏导航 ----------------
    Spacer(Modifier.height(d(20f)))
    Text(text = "首屏导航", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
    Spacer(Modifier.height(d(8f)))
    DockConfigSection(d = d, t = t, state = dockSettings)

    // ---------------- 主屏通知 ----------------
    Spacer(Modifier.height(d(20f)))
    Text(text = "主屏通知", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
    Spacer(Modifier.height(d(8f)))
    ToggleRow(
      d = d,
      t = t,
      title = "主屏通知预览",
      subtitle = "在首屏显示通知胶囊堆叠",
      checked = notificationSettings.enabled,
      onToggle = { notificationSettings.onEnabledChange(!notificationSettings.enabled) },
    )
    Spacer(Modifier.height(d(8f)))
    ToggleRow(
      d = d,
      t = t,
      title = "Dock 通知圆点",
      subtitle = "在首屏导航图标右上角显示未读数量角标",
      checked = notificationSettings.dockBadgesEnabled,
      onToggle = { notificationSettings.onDockBadgesEnabledChange(!notificationSettings.dockBadgesEnabled) },
    )
    Spacer(Modifier.height(d(8f)))
    ToggleRow(
      d = d,
      t = t,
      title = "隐藏常驻通知",
      subtitle = "过滤常驻或进行中的通知",
      checked = notificationSettings.hideOngoing,
      onToggle = { notificationSettings.onHideOngoingChange(!notificationSettings.hideOngoing) },
    )
    Spacer(Modifier.height(d(8f)))
    ToggleRow(
      d = d,
      t = t,
      title = "隐藏通知内容（隐私模式）",
      subtitle = "摘要统一显示为「新通知」",
      checked = notificationSettings.privacy,
      onToggle = { notificationSettings.onPrivacyChange(!notificationSettings.privacy) },
    )
    Spacer(Modifier.height(d(8f)))
    ToggleRow(
      d = d,
      t = t,
      title = "展示静默通知",
      subtitle = "显示低重要度或静默通知",
      checked = notificationSettings.showSilent,
      onToggle = { notificationSettings.onShowSilentChange(!notificationSettings.showSilent) },
    )

    // ---------------- 权限 ----------------
    Spacer(Modifier.height(d(20f)))
    Text(text = "权限", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
    Spacer(Modifier.height(d(8f)))
    SheetAction(
      d = d,
      t = t,
      label = "权限引导（壁纸 / 定位 / 通知权限）",
      filled = false,
      onClick = onOpenPermissionGuide,
    )

    // ---------------- 调试 · 性能 ----------------
    Spacer(Modifier.height(d(20f)))
    Text(text = "调试 · 性能（实时）", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
    Spacer(Modifier.height(d(8f)))
    PerfPanel(d, t)
  }
}
