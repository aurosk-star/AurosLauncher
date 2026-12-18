package com.zmszm.lightlauncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

/** Onboarding permission steps: wallpaper pixels, location and notification access. */
@Composable
internal fun LauncherPermissionGuide(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  canReadWallpaper: Boolean,
  legacyStorageGranted: Boolean,
  allFilesAccessGranted: Boolean,
  canLocate: Boolean,
  notificationAccess: Boolean,
  postNotificationsGranted: Boolean,
  notificationBadgesEnabled: Boolean,
  onRequestWallpaper: () -> Unit,
  onOpenAllFilesAccess: () -> Unit,
  onRequestLocation: () -> Unit,
  onRequestPostNotifications: () -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onOpenAppNotificationSettings: () -> Unit,
  onFinish: () -> Unit,
) {
  val storageDenied = !legacyStorageGranted && !allFilesAccessGranted
  PermissionGuideScreen(
    d = d,
    t = t,
    steps =
      listOf(
        PermissionStep(
          index = "1",
          title = "壁纸与照片权限",
          description =
            when {
              !storageDenied ->
                "已获得壁纸读取权限，可读取系统壁纸，玻璃卡片使用真实壁纸模糊与折射采样。"
              canReadWallpaper ->
                "当前为壁纸主色调回退：Android 13+ 系统未授予存储权限（READ_EXTERNAL_STORAGE），无法读取壁纸像素。"
              else -> "用于读取系统壁纸并给液态玻璃卡片采样；未授权时玻璃会使用壁纸主色调回退。"
            },
          granted = canReadWallpaper,
          actionLabel = "去授权",
          onAction = onRequestWallpaper,
          note =
            if (storageDenied) {
              "Android 13+ 若系统未弹出存储权限窗口，可点击下方「开启所有文件访问权限」；开启后返回桌面会自动刷新为真实壁纸模糊。"
            } else {
              null
            },
          secondaryLabel = if (storageDenied) "开启所有文件访问权限（真实壁纸模糊）" else null,
          onSecondary = if (storageDenied) onOpenAllFilesAccess else null,
        ),
        PermissionStep(
          index = "2",
          title = "定位权限",
          description = "用于获取所在城市的实时天气；未授权时天气会按缓存或手动刷新显示。",
          granted = canLocate,
          actionLabel = "去授权",
          onAction = onRequestLocation,
        ),
        PermissionStep(
          index = "3",
          title = "通知使用权与系统通知权限",
          description =
            "用于读取系统媒体会话与系统通知，在桌面显示音乐卡片和主屏通知胶囊；同时需要允许 Auros Launcher 发送系统通知。",
          granted = notificationAccess && postNotificationsGranted,
          actionLabel = if (!postNotificationsGranted) "开启系统通知权限" else "去开启",
          onAction = {
            if (!postNotificationsGranted) onRequestPostNotifications() else onOpenNotificationAccess()
          },
          note =
            if (notificationAccess && !notificationBadgesEnabled) {
              "系统通知圆点当前未开启，Dock 上的未读角标可能无法显示，可前往系统设置开启。"
            } else {
              null
            },
          secondaryLabel =
            if (notificationAccess && !notificationBadgesEnabled) "前往系统通知设置" else null,
          onSecondary =
            if (notificationAccess && !notificationBadgesEnabled) onOpenAppNotificationSettings else null,
        ),
      ),
    onFinish = onFinish,
  )
}
