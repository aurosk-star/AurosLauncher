package com.zmszm.lightlauncher.model

import androidx.compose.ui.graphics.ImageBitmap

internal data class AppEntry(
  val label: String,
  val packageName: String,
  val activityName: String,
  val icon: ImageBitmap,
  val monochrome: ImageBitmap?,
)

internal data class ClockText(val time: String, val date: String)

internal data class LoadedWallpaper(val image: ImageBitmap, val dark: Boolean)
