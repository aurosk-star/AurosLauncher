package com.zmszm.lightlauncher.data

import android.content.SharedPreferences
import com.zmszm.lightlauncher.config.ICON_SHAPE_CIRCLE
import com.zmszm.lightlauncher.config.ICON_SOURCE_SYSTEM
import com.zmszm.lightlauncher.config.ICON_STYLE_COLOR
import com.zmszm.lightlauncher.config.MODE_NATIVE

internal data class ThemePrefs(
  val wallpaperMode: String,
  val glassStyleKey: String,
  val ambientThemeKey: String,
  val iconStyleKey: String,
  val iconShapeKey: String,
  val iconPackKey: String,
  val clockCentered: Boolean,
)

internal fun readThemePrefs(prefs: SharedPreferences): ThemePrefs =
  ThemePrefs(
    wallpaperMode = prefs.getString("wallpaper_mode", MODE_NATIVE) ?: MODE_NATIVE,
    glassStyleKey = prefs.getString("glass_style", "regular") ?: "regular",
    ambientThemeKey = prefs.getString("ambient_theme", "moon") ?: "moon",
    iconStyleKey = prefs.getString("icon_style", ICON_STYLE_COLOR) ?: ICON_STYLE_COLOR,
    iconShapeKey = prefs.getString("icon_shape", ICON_SHAPE_CIRCLE) ?: ICON_SHAPE_CIRCLE,
    iconPackKey = prefs.getString("icon_pack", ICON_SOURCE_SYSTEM) ?: ICON_SOURCE_SYSTEM,
    clockCentered = prefs.getBoolean("clock_center", false),
  )

/** Single-key preference writes; keeps the launcher screen free of editor boilerplate. */
internal fun SharedPreferences.putPref(key: String, value: Boolean) {
  edit().putBoolean(key, value).apply()
}

internal fun SharedPreferences.putPref(key: String, value: String) {
  edit().putString(key, value).apply()
}
