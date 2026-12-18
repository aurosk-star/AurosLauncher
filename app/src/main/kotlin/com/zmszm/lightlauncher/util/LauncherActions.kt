package com.zmszm.lightlauncher.util

import android.Manifest
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.zmszm.lightlauncher.model.AppEntry

private fun Context.startFirst(vararg intents: Intent): Boolean {
  for (intent in intents) {
    try {
      startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      return true
    } catch (_: Exception) {}
  }
  return false
}

private fun Context.startFirstPackage(vararg packages: String): Boolean {
  for (pkg in packages) {
    val intent = packageManager.getLaunchIntentForPackage(pkg) ?: continue
    if (startFirst(intent)) return true
  }
  return false
}

private fun Context.toast(text: String) {
  Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}

internal fun openSystemWallpaperPicker(context: Context) {
  val ok =
    context.startFirst(
      Intent("android.intent.action.SET_WALLPAPER"),
      Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER),
      Intent("com.android.wallpaper.picker.WallpaperPickerActivity"),
      Intent("com.oplus.wallpapers.WallpaperPickerActivity"),
      Intent(Settings.ACTION_SETTINGS),
    )
  if (!ok) context.toast("无法打开系统壁纸选择器")
}

internal fun launchApp(context: Context, app: AppEntry) {
  val intent =
    Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
      component = ComponentName(app.packageName, app.activityName)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
  if (!context.startFirst(intent)) context.startFirstPackage(app.packageName)
}

internal fun openAppDetails(context: Context, packageName: String) {
  context.startFirst(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
  )
}

internal fun hasNotificationPermission(context: Context): Boolean =
  Build.VERSION.SDK_INT < 33 ||
    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

internal fun systemNotificationBadgesEnabled(context: Context): Boolean =
  try {
    Settings.Secure.getInt(context.contentResolver, "notification_badging", 1) != 0
  } catch (_: Exception) {
    true
  }

internal fun openAppNotificationSettings(context: Context) {
  try {
    context.startActivity(
      Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  } catch (_: Exception) {
    try {
      context.startActivity(
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      )
    } catch (_: Exception) {}
  }
}

internal fun openHomeSettings(context: Context) {
  context.startFirst(
    Intent("android.settings.HOME_SETTINGS"),
    Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
    Intent(Settings.ACTION_SETTINGS),
  )
}

internal fun isDefaultHome(context: Context): Boolean {
  val roleManager = context.getSystemService(RoleManager::class.java)
  if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
    return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
  }
  val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
  val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
  return resolved?.activityInfo?.packageName == context.packageName
}

internal fun isRemovableApp(context: Context, packageName: String): Boolean =
  try {
    val info = context.packageManager.getApplicationInfo(packageName, 0)
    (info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 ||
      (info.flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
  } catch (_: Exception) {
    false
  }

internal fun uninstallApp(context: Context, packageName: String) {
  val uri = Uri.parse("package:$packageName")
  val ok =
    context.startFirst(
      Intent(Intent.ACTION_DELETE, uri),
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri),
    )
  if (!ok) context.toast("无法打开卸载页面")
}

internal fun openAlarmClock(context: Context) {
  val ok =
    context.startFirst(Intent("android.intent.action.SHOW_ALARMS")) ||
      context.startFirstPackage(
        "com.coloros.alarmclock",
        "com.oplus.alarmclock",
        "com.android.deskclock",
        "com.google.android.deskclock",
      )
  if (!ok) context.toast("没有可用的时钟应用")
}

internal fun openCalendarApp(context: Context) {
  val ok =
    context.startFirst(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)) ||
      context.startFirstPackage("com.coloros.calendar", "com.android.calendar", "com.google.android.calendar")
  if (!ok) context.toast("没有可用的日历应用")
}

internal fun openWeatherApp(context: Context) {
  if (!context.startFirstPackage("com.coloros.weather2", "com.coloros.weather")) {
    context.toast("没有可用的天气应用")
  }
}

internal fun expandNotificationPanel(context: Context) {
  try {
    val service = context.getSystemService("statusbar") ?: return
    val method =
      service.javaClass.methods.firstOrNull {
        it.name == "expandNotificationsPanel" && it.parameterTypes.isEmpty()
      }
        ?: Class.forName("android.app.StatusBarManager")
          .getMethod("expandNotificationsPanel")
    method.isAccessible = true
    method.invoke(service)
  } catch (_: Exception) {}
}
