package com.zmszm.lightlauncher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import com.zmszm.lightlauncher.config.ICON_SHAPE_CIRCLE
import com.zmszm.lightlauncher.config.ICON_STYLE_COLOR
import com.zmszm.lightlauncher.config.MODE_AMBIENT
import com.zmszm.lightlauncher.config.MODE_CUSTOM
import com.zmszm.lightlauncher.config.THEME_MODE_SYSTEM
import com.zmszm.lightlauncher.model.LoadedWallpaper
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import org.json.JSONObject

private const val CUSTOM_WALLPAPER_NAME = "theme_wallpaper.jpg"
private const val CUSTOM_FONT_NAME = "custom_font.ttf"
private const val PREFS_NAME = "light_launcher"

internal data class ThemeShareState(
  val themeMode: String,
  val ambientThemeKey: String,
  val glassStyleKey: String,
  val iconStyleKey: String,
  val iconShapeKey: String,
  val materialYou: Boolean,
  val wallpaperMode: String,
  val customFont: Boolean,
)

private fun prefs(context: Context) =
  context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

// ---------------- custom wallpaper ----------------

internal fun customWallpaperFile(context: Context) = File(context.filesDir, CUSTOM_WALLPAPER_NAME)

internal fun hasCustomWallpaper(context: Context): Boolean = customWallpaperFile(context).let { it.exists() && it.length() > 0 }

internal fun loadCustomWallpaper(context: Context): LoadedWallpaper? {
  val file = customWallpaperFile(context)
  if (!file.exists()) return null
  val bitmap =
    try {
      // Opaque wallpaper photo: RGB_565 halves native bitmap memory.
      decodeScaled(file.absolutePath, 2400, Bitmap.Config.RGB_565)
    } catch (_: Exception) {
      null
    } ?: return null
  if (bitmap.width <= 1 || bitmap.height <= 1) return null
  return LoadedWallpaper(bitmap.asImageBitmap(), isTopAreaDark(bitmap))
}

/**
 * Renders the picked bitmap using the editor's zoom/pan state into a cropped
 * wallpaper file at portrait 1080-wide resolution. Offsets are normalized to
 * the crop viewport width/height so preview and saved output match.
 */
internal fun saveCroppedWallpaper(
  context: Context,
  source: Bitmap,
  zoom: Float,
  offsetXFraction: Float,
  offsetYFraction: Float,
  viewportAspect: Float,
): Boolean {
  if (source.width <= 0 || source.height <= 0) return false
  val targetW = 1080
  val targetH = (targetW * viewportAspect.coerceIn(1.2f, 3.2f)).roundToInt().coerceAtLeast(1)
  val scaledW = source.width * max(targetW / source.width.toFloat(), targetH / source.height.toFloat()) * zoom
  val scaledH = source.height * max(targetW / source.width.toFloat(), targetH / source.height.toFloat()) * zoom
  val dx = (targetW - scaledW) / 2f + offsetXFraction * targetW
  val dy = (targetH - scaledH) / 2f + offsetYFraction * targetH

  val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(output)
  val paint =
    Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
    }
  canvas.drawColor(Color.WHITE)
  val dst = Rect(dx.roundToInt(), dy.roundToInt(), (dx + scaledW).roundToInt(), (dy + scaledH).roundToInt())
  canvas.drawBitmap(source, null, dst, paint)

  return try {
    FileOutputStream(customWallpaperFile(context)).use { out ->
      output.compress(Bitmap.CompressFormat.JPEG, 93, out)
    }
    output.recycle()
    true
  } catch (_: Exception) {
    output.recycle()
    false
  }
}

internal fun decodeScaled(
  path: String,
  maxDim: Int,
  preferredConfig: Bitmap.Config = Bitmap.Config.ARGB_8888,
): Bitmap? {
  val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  BitmapFactory.decodeFile(path, bounds)
  if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
  var sample = 1
  while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
  val opts =
    BitmapFactory.Options().apply {
      inSampleSize = sample
      inPreferredConfig = preferredConfig
    }
  val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
  val longest = max(decoded.width, decoded.height)
  if (longest <= maxDim) return decoded
  val scale = maxDim.toFloat() / longest
  val scaled =
    Bitmap.createScaledBitmap(
      decoded,
      (decoded.width * scale).roundToInt().coerceAtLeast(1),
      (decoded.height * scale).roundToInt().coerceAtLeast(1),
      true,
    )
  if (scaled !== decoded) decoded.recycle()
  return scaled
}

internal fun decodeScaledFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
  return try {
    val temp = File(context.cacheDir, "import_image.tmp")
    context.contentResolver.openInputStream(uri)?.use { input ->
      FileOutputStream(temp).use { output -> input.copyTo(output) }
    } ?: return null
    val bmp = decodeScaled(temp.absolutePath, maxDim)
    temp.delete()
    bmp
  } catch (_: Exception) {
    null
  }
}

// ---------------- custom font ----------------

private fun customFontFile(context: Context) = File(context.filesDir, CUSTOM_FONT_NAME)

internal fun loadCustomFontFamily(context: Context): FontFamily? {
  if (!prefs(context).getBoolean("custom_font", false)) return null
  val file = customFontFile(context)
  if (!file.exists()) return null
  return try {
    FontFamily(Typeface.createFromFile(file))
  } catch (_: Exception) {
    null
  }
}

internal fun saveCustomFont(context: Context, uri: Uri): Boolean {
  val file = customFontFile(context)
  return try {
    context.contentResolver.openInputStream(uri)?.use { input ->
      FileOutputStream(file).use { output -> input.copyTo(output) }
    } ?: return false
    // Validate it is a loadable font before persisting the switch.
    Typeface.createFromFile(file)
    prefs(context).edit().putBoolean("custom_font", true).apply()
    true
  } catch (_: Exception) {
    file.delete()
    false
  }
}

internal fun clearCustomFont(context: Context) {
  customFontFile(context).delete()
  prefs(context).edit().putBoolean("custom_font", false).apply()
}

// ---------------- custom app icons ----------------

private fun customIconKey(packageName: String, activityName: String): String =
  Integer.toHexString("$packageName/$activityName".hashCode())

internal fun customIconFile(context: Context, packageName: String, activityName: String): File =
  File(context.filesDir, "custom_icons/${customIconKey(packageName, activityName)}.png")

internal fun hasCustomIcon(context: Context, packageName: String, activityName: String): Boolean =
  customIconFile(context, packageName, activityName).exists()

internal fun saveCustomIcon(
  context: Context,
  packageName: String,
  activityName: String,
  source: Bitmap,
): Boolean {
  if (source.width <= 0 || source.height <= 0) return false
  val side = minOf(source.width, source.height)
  val sx = (source.width - side) / 2
  val sy = (source.height - side) / 2
  val output = Bitmap.createBitmap(168, 168, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(output)
  val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
  canvas.drawBitmap(source, Rect(sx, sy, sx + side, sy + side), Rect(0, 0, 168, 168), paint)
  val file = customIconFile(context, packageName, activityName)
  return try {
    file.parentFile?.mkdirs()
    FileOutputStream(file).use { out -> output.compress(Bitmap.CompressFormat.PNG, 100, out) }
    output.recycle()
    true
  } catch (_: Exception) {
    output.recycle()
    false
  }
}

internal fun deleteCustomIcon(context: Context, packageName: String, activityName: String) {
  customIconFile(context, packageName, activityName).delete()
}

internal fun loadCustomIcon(context: Context, packageName: String, activityName: String): ImageBitmap? {
  val file = customIconFile(context, packageName, activityName)
  if (!file.exists()) return null
  return try {
    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
  } catch (_: Exception) {
    null
  }
}

// ---------------- theme sharing ----------------

internal fun exportThemeJson(context: Context, state: ThemeShareState): String {
  val root =
    JSONObject().apply {
      put("format", "lightlauncher-theme")
      put("version", 1)
      put("theme_mode", state.themeMode)
      put("ambient_theme", state.ambientThemeKey)
      put("glass_style", state.glassStyleKey)
      put("icon_style", state.iconStyleKey)
      put("icon_shape", state.iconShapeKey)
      put("material_you", state.materialYou)
      put("wallpaper_mode", state.wallpaperMode)
      put("custom_font", state.customFont)
      val wallpaper = customWallpaperFile(context)
      if (wallpaper.exists()) {
        put("wallpaper_base64", Base64.encodeToString(wallpaper.readBytes(), Base64.NO_WRAP))
      }
      val font = File(context.filesDir, CUSTOM_FONT_NAME)
      if (state.customFont && font.exists()) {
        put("font_base64", Base64.encodeToString(font.readBytes(), Base64.NO_WRAP))
      }
    }
  return root.toString()
}

internal fun importThemeJson(context: Context, json: String): Boolean {
  return try {
    val root = JSONObject(json)
    if (root.optString("format") != "lightlauncher-theme") return false
    val mode = root.optString("wallpaper_mode", MODE_AMBIENT)
    val wallpaperData = root.optString("wallpaper_base64", "")
    val hasWallpaper = wallpaperData.isNotEmpty()
    if (hasWallpaper) {
      val bytes = Base64.decode(wallpaperData, Base64.DEFAULT)
      FileOutputStream(customWallpaperFile(context)).use { it.write(bytes) }
    } else if (mode == MODE_CUSTOM) {
      // Imported theme expected an embedded wallpaper that is missing; fall back to ambient.
      customWallpaperFile(context).delete()
    }
    val fontData = root.optString("font_base64", "")
    val useFont = root.optBoolean("custom_font", false) && fontData.isNotEmpty()
    val fontFile = File(context.filesDir, CUSTOM_FONT_NAME)
    if (useFont) {
      val bytes = Base64.decode(fontData, Base64.DEFAULT)
      FileOutputStream(fontFile).use { it.write(bytes) }
      try {
        Typeface.createFromFile(fontFile)
      } catch (_: Exception) {
        fontFile.delete()
      }
    } else {
      fontFile.delete()
    }
    val importedMode =
      when {
        mode == MODE_CUSTOM && hasWallpaper -> MODE_CUSTOM
        else -> if (mode == MODE_AMBIENT) MODE_AMBIENT else com.zmszm.lightlauncher.config.MODE_NATIVE
      }
    prefs(context)
      .edit()
      .putString("theme_mode", root.optString("theme_mode", THEME_MODE_SYSTEM))
      .putString("ambient_theme", root.optString("ambient_theme", "moon"))
      .putString("glass_style", root.optString("glass_style", "regular"))
      .putString("icon_style", root.optString("icon_style", ICON_STYLE_COLOR))
      .putString("icon_shape", root.optString("icon_shape", ICON_SHAPE_CIRCLE))
      .putBoolean("material_you", root.optBoolean("material_you", false))
      .putString("wallpaper_mode", importedMode)
      .putBoolean("custom_font", fontFile.exists())
      .apply()
    true
  } catch (_: Exception) {
    false
  }
}
