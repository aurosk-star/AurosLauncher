package com.zmszm.lightlauncher.data

import android.Manifest
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.asImageBitmap
import com.zmszm.lightlauncher.model.LoadedWallpaper
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal fun wallpaperPermissions(): Array<String> =
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
  } else {
    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
  }

internal const val LEGACY_STORAGE_PERMISSION = Manifest.permission.READ_EXTERNAL_STORAGE

internal fun isLegacyStorageGranted(context: Context): Boolean =
  ContextCompat.checkSelfPermission(context, LEGACY_STORAGE_PERMISSION) == PackageManager.PERMISSION_GRANTED

/** Android 13+ also needs legacy READ_EXTERNAL_STORAGE for direct WallpaperManager pixel access. */
internal fun needsLegacyStoragePermission(context: Context): Boolean =
  Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isLegacyStorageGranted(context)

internal fun isAllFilesAccessGranted(context: Context): Boolean =
  try {
    Environment.isExternalStorageManager()
  } catch (_: Exception) {
    false
  }

internal fun openAllFilesAccessSettings(context: Context) {
  try {
    context.startActivity(
      Intent(
          Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
          Uri.parse("package:${context.packageName}"),
        )
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  } catch (_: Exception) {
    try {
      context.startActivity(
        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      )
    } catch (_: Exception) {}
  }
}

internal fun hasWallpaperPermission(context: Context): Boolean {
  if (isAllFilesAccessGranted(context)) return true
  val perms =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      arrayOf(Manifest.permission.READ_MEDIA_IMAGES, LEGACY_STORAGE_PERMISSION)
    } else {
      arrayOf(LEGACY_STORAGE_PERMISSION)
    }
  return perms.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
}

/**
 * Decode the current system wallpaper into an ImageBitmap scaled near screen size.
 * Strategy 1: read the system wallpaper file descriptor and sample-decode it.
 * Strategy 2: fall back to WallpaperManager.drawable (bitmap drawable or render to screen size).
 */
internal fun loadSystemWallpaper(context: Context): LoadedWallpaper? {
  val manager = WallpaperManager.getInstance(context)
  val metrics = context.resources.displayMetrics
  val maxDim = max(metrics.widthPixels, metrics.heightPixels)
  var bitmap: Bitmap? = null

  try {
    manager.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { file ->
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFileDescriptor(file.fileDescriptor, null, bounds)
      if (bounds.outWidth > 0 && bounds.outHeight > 0) {
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
        val opts =
          BitmapFactory.Options().apply {
            inSampleSize = sample
            // Wallpapers are opaque photos: RGB_565 keeps full resolution at half the native memory.
            inPreferredConfig = Bitmap.Config.RGB_565
          }
        bitmap = BitmapFactory.decodeFileDescriptor(file.fileDescriptor, null, opts)
      }
    }
  } catch (_: Exception) {
    // Android 13+ (some ROMs 14/15) rejects direct wallpaper access without legacy storage permission.
  }

  if (bitmap == null) {
    try {
      val drawable = manager.drawable
      if (drawable != null) {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
          val src = drawable.bitmap
          val scale = min(1f, maxDim.toFloat() / max(src.width, src.height).toFloat())
          bitmap =
            if (scale < 1f) {
              Bitmap.createScaledBitmap(
                src,
                (src.width * scale).roundToInt().coerceAtLeast(1),
                (src.height * scale).roundToInt().coerceAtLeast(1),
                true,
              )
            } else {
              src
            }
        } else {
          val w = metrics.widthPixels.coerceAtLeast(1)
          val h = metrics.heightPixels.coerceAtLeast(1)
          val rendered = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
          val canvas = AndroidCanvas(rendered)
          drawable.setBounds(0, 0, w, h)
          drawable.draw(canvas)
          bitmap = rendered
        }
      }
    } catch (_: Exception) {}
  }

  val bmp = bitmap ?: return null
  if (bmp.width <= 1 || bmp.height <= 1) return null
  return LoadedWallpaper(bmp.asImageBitmap(), isTopAreaDark(bmp))
}

/**
 * Android 13+ restricts reading the wallpaper pixels for normal apps. When direct decoding fails we
 * still ask the system for the wallpaper's dominant colours (no storage permission needed) and build
 * a tiny blurred-look gradient bitmap so the glass backdrop keeps its blur/refraction/colour instead
 * of turning transparent. Only used as the glass sampling source; the real system wallpaper stays
 * visible behind the transparent window.
 */
internal fun loadWallpaperPaletteBackdrop(context: Context): LoadedWallpaper? {
  val colors: WallpaperColors =
    try {
      WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
    } catch (_: Exception) {
      null
    } ?: return null
  val primary = colors.primaryColor.toArgb()
  val secondary = colors.secondaryColor?.toArgb() ?: primary
  val tertiary = colors.tertiaryColor?.toArgb() ?: secondary
  val dark = (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) == 0

  val metrics = context.resources.displayMetrics
  val w = 180
  val h = (w * metrics.heightPixels.toFloat() / metrics.widthPixels.coerceAtLeast(1)).roundToInt().coerceIn(240, 480)
  val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
  val canvas = AndroidCanvas(bmp)
  val base = if (dark) Color.BLACK else Color.WHITE
  val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
  paint.shader =
    LinearGradient(
      0f,
      0f,
      0f,
      h.toFloat(),
      blendColor(primary, base, 0.55f),
      blendColor(secondary, base, 0.42f),
      Shader.TileMode.CLAMP,
    )
  canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

  fun glow(cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
    paint.shader =
      RadialGradient(
        w * cx,
        h * cy,
        w * radius,
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color)),
        Color.argb(0, Color.red(color), Color.green(color), Color.blue(color)),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
  }
  glow(0.88f, 0.20f, 0.52f, primary, 150)
  glow(0.12f, 0.72f, 0.56f, secondary, 135)
  glow(0.72f, 0.96f, 0.44f, tertiary, 120)

  return LoadedWallpaper(bmp.asImageBitmap(), dark)
}

private fun blendColor(color: Int, base: Int, fraction: Float): Int {
  val f = fraction.coerceIn(0f, 1f)
  fun lerp(a: Int, b: Int) = (a + (b - a) * f).roundToInt().coerceIn(0, 255)
  return Color.argb(
    255,
    lerp(Color.red(color), Color.red(base)),
    lerp(Color.green(color), Color.green(base)),
    lerp(Color.blue(color), Color.blue(base)),
  )
}

internal fun isTopAreaDark(bitmap: Bitmap): Boolean {
  val w = bitmap.width
  val h = bitmap.height
  if (w <= 0 || h <= 0) return false
  val maxX = max(1, (w * 0.6f).toInt())
  val stepX = max(1, maxX / 20)
  val stepY = max(1, h / 24)
  val maxY = max(1, (h * 0.22f).toInt())
  var sum = 0.0
  var count = 0
  var y = 0
  while (y < maxY) {
    var x = 0
    while (x < maxX) {
      val c = bitmap.getPixel(x, y)
      sum +=
        0.2126 * ((c shr 16) and 0xFF) / 255.0 +
          0.7152 * ((c shr 8) and 0xFF) / 255.0 +
          0.0722 * (c and 0xFF) / 255.0
      count++
      x += stepX
    }
    y += stepY
  }
  return count > 0 && (sum / count) < 0.5
}
