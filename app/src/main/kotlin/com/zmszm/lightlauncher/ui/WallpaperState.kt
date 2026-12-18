package com.zmszm.lightlauncher.ui

import android.app.WallpaperManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zmszm.lightlauncher.config.MODE_CUSTOM
import com.zmszm.lightlauncher.config.MODE_NATIVE
import com.zmszm.lightlauncher.data.customWallpaperFile
import com.zmszm.lightlauncher.data.loadCustomWallpaper
import com.zmszm.lightlauncher.data.loadSystemWallpaper
import com.zmszm.lightlauncher.data.loadWallpaperPaletteBackdrop
import com.zmszm.lightlauncher.model.LoadedWallpaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Wallpaper bitmaps for the active mode, re-decoded only when the source actually changes. */
internal class WallpaperState {
  var systemWallpaper by mutableStateOf<LoadedWallpaper?>(null)
  var paletteBackdrop by mutableStateOf<LoadedWallpaper?>(null)
  var customWallpaper by mutableStateOf<LoadedWallpaper?>(null)
  var systemWallpaperId = -1
  var customStamp = -1L
}

/**
 * Loads only the active wallpaper source and skips re-decoding when it has not changed.
 * (Decoding both wallpapers or re-decoding on every resume spikes native bitmap memory.)
 */
@Composable
internal fun rememberWallpaperState(
  context: Context,
  mode: String,
  canReadSystemWallpaper: Boolean,
  tick: Int,
): WallpaperState {
  val state = remember { WallpaperState() }
  LaunchedEffect(tick, canReadSystemWallpaper, mode) {
    if (mode != MODE_NATIVE) {
      state.systemWallpaper = null
      state.systemWallpaperId = -1
      state.paletteBackdrop = null
    } else {
      if (!canReadSystemWallpaper) {
        state.systemWallpaper = null
        state.systemWallpaperId = -1
      } else {
        val id =
          withContext(Dispatchers.IO) {
            try {
              WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_SYSTEM)
            } catch (_: Exception) {
              -1
            }
          }
        if (state.systemWallpaper == null || id != state.systemWallpaperId) {
          state.systemWallpaperId = id
          state.systemWallpaper = withContext(Dispatchers.IO) { loadSystemWallpaper(context) }
        }
      }
      state.paletteBackdrop =
        if (state.systemWallpaper == null) {
          withContext(Dispatchers.IO) { loadWallpaperPaletteBackdrop(context) }
        } else {
          null
        }
    }
  }
  // Custom cropped wallpaper lives in app-private storage and needs no read permission.
  LaunchedEffect(tick, mode) {
    if (mode != MODE_CUSTOM) {
      state.customWallpaper = null
      state.customStamp = -1L
    } else {
      val file = customWallpaperFile(context)
      val stamp = if (file.exists()) file.lastModified() * 31L + file.length() else 0L
      if (state.customWallpaper == null || stamp != state.customStamp) {
        state.customStamp = stamp
        state.customWallpaper = withContext(Dispatchers.IO) { loadCustomWallpaper(context) }
      }
    }
  }
  return state
}
