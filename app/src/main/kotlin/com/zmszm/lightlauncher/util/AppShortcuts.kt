package com.zmszm.lightlauncher.util

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class AppShortcut(
  val id: String,
  val label: String,
  val icon: ImageBitmap?,
)

internal suspend fun loadAppShortcuts(context: Context, packageName: String): List<AppShortcut> =
  withContext(Dispatchers.IO) {
    try {
      val launcherApps =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
          ?: return@withContext emptyList()
      if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
      val query =
        LauncherApps.ShortcutQuery()
          .setPackage(packageName)
          .setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
              LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
              LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
          )
      val shortcuts = launcherApps.getShortcuts(query, Process.myUserHandle()) ?: return@withContext emptyList()
      val density = context.resources.displayMetrics.densityDpi
      shortcuts
        .asSequence()
        .filter { it.isEnabled }
        .take(4)
        .map { sc ->
          val label =
            (sc.shortLabel ?: sc.longLabel)?.toString()?.trim().orEmpty().ifEmpty { sc.id }
          val icon =
            try {
              launcherApps.getShortcutIconDrawable(sc, density)?.toBitmap(96, 96)?.asImageBitmap()
            } catch (_: Exception) {
              null
            }
          AppShortcut(id = sc.id, label = label, icon = icon)
        }
        .toList()
    } catch (_: Exception) {
      emptyList()
    }
  }

internal fun launchAppShortcut(context: Context, packageName: String, shortcutId: String): Boolean =
  try {
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return false
    launcherApps.startShortcut(packageName, shortcutId, null, null, Process.myUserHandle())
    true
  } catch (_: Exception) {
    false
  }
