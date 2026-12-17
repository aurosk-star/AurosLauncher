package com.zmszm.lightlauncher

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zmszm.lightlauncher.config.THEME_MODE_DARK
import com.zmszm.lightlauncher.config.THEME_MODE_LIGHT
import com.zmszm.lightlauncher.config.THEME_MODE_SYSTEM
import com.zmszm.lightlauncher.ui.LauncherScreen
import com.zmszm.lightlauncher.ui.theme.LightLauncherTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Let the system wallpaper show through the transparent launcher window.
    window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )

    setContent {
      val prefs = remember { getSharedPreferences("light_launcher", MODE_PRIVATE) }
      var themeMode by remember {
        mutableStateOf(prefs.getString("theme_mode", THEME_MODE_SYSTEM) ?: THEME_MODE_SYSTEM)
      }
      var materialYou by remember { mutableStateOf(prefs.getBoolean("material_you", false)) }
      val systemDark = isSystemInDarkTheme()
      val dark =
        when (themeMode) {
          THEME_MODE_LIGHT -> false
          THEME_MODE_DARK -> true
          else -> systemDark
        }
      LightLauncherTheme(darkTheme = dark, dynamicColor = false) {
        LauncherScreen(
          themeMode = themeMode,
          onThemeModeChange = { mode ->
            themeMode = mode
            prefs.edit().putString("theme_mode", mode).apply()
          },
          materialYou = materialYou,
          onMaterialYouChange = { enabled ->
            materialYou = enabled
            prefs.edit().putBoolean("material_you", enabled).apply()
          },
        )
      }
    }
  }
}
