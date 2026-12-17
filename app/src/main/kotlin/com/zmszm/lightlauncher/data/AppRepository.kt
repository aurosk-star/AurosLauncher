package com.zmszm.lightlauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.zmszm.lightlauncher.config.ICON_SOURCE_DEFAULT
import com.zmszm.lightlauncher.config.ICON_SOURCE_SYSTEM
import com.zmszm.lightlauncher.config.ICON_STYLE_ANYCONS
import com.zmszm.lightlauncher.config.ICON_STYLE_COLOR
import com.zmszm.lightlauncher.config.ICON_STYLE_MONO
import com.zmszm.lightlauncher.model.AppEntry
import java.lang.reflect.Method
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val oplusUxIconMethod: Method? by lazy {
  try {
    Class.forName("com.oplus.icon.OplusUxIconManager")
      .getMethod(
        "getUxIconDrawable",
        PackageManager::class.java,
        String::class.java,
        Drawable::class.java,
        Boolean::class.javaPrimitiveType,
      )
  } catch (_: Throwable) {
    null
  }
}

internal suspend fun loadApps(context: Context): List<AppEntry> =
  withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
      } else {
        pm.queryIntentActivities(intent, 0)
      }
    val prefs = context.getSharedPreferences("light_launcher", Context.MODE_PRIVATE)
    val iconPackKey = prefs.getString("icon_pack", ICON_SOURCE_SYSTEM) ?: ICON_SOURCE_SYSTEM
    val iconStyleKey = prefs.getString("icon_style", ICON_STYLE_COLOR) ?: ICON_STYLE_COLOR
    // Monochrome layer bitmaps are only needed by mono / Anycons styles; skipping them for the
    // default color style saves ~113KB of native bitmap memory per app.
    val needsMonochrome = iconStyleKey == ICON_STYLE_MONO || iconStyleKey == ICON_STYLE_ANYCONS
    val packResolver =
      if (iconPackKey != ICON_SOURCE_SYSTEM && iconPackKey != ICON_SOURCE_DEFAULT) {
        IconPackResolver(context, iconPackKey)
      } else {
        null
      }
    val seen = HashSet<String>()
    resolved
      .asSequence()
      .filter { it.activityInfo != null && it.activityInfo.packageName != context.packageName }
      .mapNotNull { ri ->
        val ai = ri.activityInfo ?: return@mapNotNull null
        val key = ai.packageName + "/" + ai.name
        if (!seen.add(key)) return@mapNotNull null
        val label = ri.loadLabel(pm).toString().trim().ifEmpty { ai.packageName }
        val baseDrawable = ri.loadIcon(pm)
        val monochrome =
          if (needsMonochrome &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            baseDrawable is AdaptiveIconDrawable
          ) {
            try {
              baseDrawable.monochrome?.toBitmap(width = 168, height = 168)?.asImageBitmap()
            } catch (_: Exception) {
              null
            }
          } else {
            null
          }
        val custom = loadCustomIcon(context, ai.packageName, ai.name)
        val iconDrawable =
          when {
            custom != null -> baseDrawable
            packResolver != null -> packResolver.resolve(ai.packageName, ai.name) ?: baseDrawable
            iconPackKey == ICON_SOURCE_SYSTEM -> loadOplusUxIcon(pm, ai.packageName, baseDrawable)
            else -> baseDrawable
          }
        val icon = custom ?: iconDrawable.toBitmap(width = 168, height = 168).asImageBitmap()
        AppEntry(
          label = label,
          packageName = ai.packageName,
          activityName = ai.name,
          icon = icon,
          // A custom icon is usually a full-color image; force it to render as-is.
          monochrome = if (custom != null) null else monochrome,
        )
      }
      .sortedWith(compareBy({ it.label.lowercase(Locale.getDefault()) }, { it.packageName }))
      .toList()
  }

/**
 * Calls ColorOS's framework UX icon API directly (oplus-framework.jar):
 * com.oplus.icon.OplusUxIconManager.getUxIconDrawable(pm, pkg, src, isForeground).
 * Returns the app's icon transformed with the system icon style (size/shape/padding),
 * or the supplied drawable when the API is unavailable.
 */
private fun loadOplusUxIcon(pm: PackageManager, packageName: String, src: Drawable): Drawable {
  val method = oplusUxIconMethod ?: return src
  return try {
    (method.invoke(null, pm, packageName, src, false) as? Drawable) ?: src
  } catch (_: Throwable) {
    src
  }
}
