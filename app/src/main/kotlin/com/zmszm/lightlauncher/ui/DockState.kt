package com.zmszm.lightlauncher.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zmszm.lightlauncher.data.defaultDockPackages
import com.zmszm.lightlauncher.data.detectDefaultAiApp
import com.zmszm.lightlauncher.data.encodeDockIcons
import com.zmszm.lightlauncher.data.parseDockIcons
import com.zmszm.lightlauncher.data.parseDockPackages
import com.zmszm.lightlauncher.model.AppEntry
import com.zmszm.lightlauncher.ui.components.DockSlot
import com.zmszm.lightlauncher.ui.components.LucideIcons

/** Home dock slots and the AI shortcut, persisted in shared preferences. */
internal class DockState(
  private val context: Context,
  private val prefs: SharedPreferences,
) {
  var packages by mutableStateOf(parseDockPackages(prefs.getString("dock_packages", "")))
    private set
  var icons by mutableStateOf(parseDockIcons(prefs.getString("dock_icons", "")))
    private set
  var aiPackage by mutableStateOf(prefs.getString("dock_ai_package", "")?.takeIf { it.isNotBlank() })
    private set
  var aiVisible by mutableStateOf(prefs.getBoolean("dock_ai_visible", true))
    private set
  var aiIcon by mutableStateOf(prefs.getString("dock_ai_icon", "")?.takeIf { it.isNotBlank() })
    private set
  var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private set
  private var configured = prefs.contains("dock_packages")

  val slots: List<DockSlot>
    get() =
      packages
        .mapNotNull { pkg ->
          val app = apps.firstOrNull { it.packageName == pkg } ?: return@mapNotNull null
          val override = icons[pkg]?.takeIf { LucideIcons.has(context, it) }
          DockSlot(app, override ?: LucideIcons.autoIconFor(app))
        }
        .take(4)

  val aiApp: AppEntry?
    get() = aiPackage?.let { pkg -> apps.firstOrNull { it.packageName == pkg } }

  fun updatePackages(list: List<String>) {
    val clean = list.distinct().take(4)
    packages = clean
    configured = true
    prefs.edit().putString("dock_packages", clean.joinToString(",")).apply()
    val keptIcons = icons.filterKeys { it in clean }
    if (keptIcons != icons) {
      icons = keptIcons
      prefs.edit().putString("dock_icons", encodeDockIcons(keptIcons)).apply()
    }
  }

  fun updateIcon(pkg: String, iconKey: String) {
    val updated = icons + (pkg to iconKey)
    icons = updated
    prefs.edit().putString("dock_icons", encodeDockIcons(updated)).apply()
  }

  fun updateAiPackage(pkg: String?) {
    aiPackage = pkg
    prefs.edit().putString("dock_ai_package", pkg ?: "").apply()
  }

  fun updateAiVisible(visible: Boolean) {
    aiVisible = visible
    prefs.edit().putBoolean("dock_ai_visible", visible).apply()
  }

  fun updateAiIcon(iconKey: String) {
    aiIcon = iconKey
    prefs.edit().putString("dock_ai_icon", iconKey).apply()
  }

  /** Initialise the dock with common apps on first run and drop uninstalled apps. */
  fun sync(installed: List<AppEntry>) {
    apps = installed
    if (installed.isEmpty()) return
    if (!configured) {
      updatePackages(defaultDockPackages(installed))
    } else {
      val valid = packages.filter { pkg -> installed.any { it.packageName == pkg } }
      if (valid != packages) updatePackages(valid)
    }
    val validIcons = icons.filterKeys { pkg -> pkg in packages }
    if (validIcons != icons) {
      icons = validIcons
      prefs.edit().putString("dock_icons", encodeDockIcons(validIcons)).apply()
    }
    if (!prefs.contains("dock_ai_package")) {
      updateAiPackage(detectDefaultAiApp(installed)?.packageName)
    } else {
      val current = aiPackage
      if (current != null && installed.none { it.packageName == current }) updateAiPackage(null)
    }
  }
}

@Composable
internal fun rememberDockState(
  context: Context,
  prefs: SharedPreferences,
  installedApps: List<AppEntry>,
): DockState {
  val state = remember(prefs) { DockState(context, prefs) }
  LaunchedEffect(installedApps) { state.sync(installedApps) }
  return state
}
