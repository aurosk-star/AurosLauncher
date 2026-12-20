package com.zmszm.lightlauncher.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Keeps the system bars in sync with the launcher: dark icons on light surfaces, light icons on dark
 * wallpapers, and an optional fully hidden status bar while no overlay is open.
 */
@Composable
internal fun HomeSystemBars(
  drawerOpen: Boolean,
  overlayOpen: Boolean,
  glassActive: Boolean,
  hideStatusBar: Boolean,
  wallpaperDark: Boolean,
  darkMode: Boolean,
) {
  val view = LocalView.current
  DisposableEffect(drawerOpen, overlayOpen, glassActive, hideStatusBar, wallpaperDark, darkMode) {
    val window = (view.context as? Activity)?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    val applyBars = {
      if (controller != null) {
        val lightBars =
          if (drawerOpen) {
            if (glassActive) !wallpaperDark else !darkMode
          } else {
            !wallpaperDark
          }
        if (hideStatusBar && !drawerOpen && !overlayOpen) {
          controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
          controller.show(WindowInsetsCompat.Type.statusBars())
        }
        controller.isAppearanceLightStatusBars = lightBars
        controller.isAppearanceLightNavigationBars = lightBars
      }
    }
    applyBars()
    // Re-apply once the settings dialog window has finished dismissing and focus is back on home.
    val delayed = Runnable { applyBars() }
    view.postDelayed(delayed, 220)
    onDispose { view.removeCallbacks(delayed) }
  }
}
