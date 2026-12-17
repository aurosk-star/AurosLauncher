package com.zmszm.lightlauncher.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zmszm.lightlauncher.model.ClockText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
internal fun rememberClock(): ClockText {
  var now by remember { mutableStateOf(Date()) }
  LaunchedEffect(Unit) {
    while (true) {
      now = Date()
      val wait = 60_000L - (System.currentTimeMillis() % 60_000L) + 50L
      delay(wait)
    }
  }
  val time = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
  val date = remember(now) { SimpleDateFormat("M月d日 · EEEE", Locale.CHINA).format(now) }
  return ClockText(time, date)
}
