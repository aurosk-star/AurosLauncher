package com.zmszm.lightlauncher.data

import android.graphics.Bitmap
import kotlin.math.max

internal fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
  var sample = 1
  while (max(width, height) / (sample * 2) >= maxDim) sample *= 2
  return sample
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
