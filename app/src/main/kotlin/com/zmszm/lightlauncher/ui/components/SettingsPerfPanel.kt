package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.util.PerfSampler
import com.zmszm.lightlauncher.util.PerfSnapshot
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun PerfPanel(d: (Float) -> Dp, t: (Float) -> TextUnit) {
  val context = LocalContext.current
  val sampler = remember { PerfSampler() }
  var snapshot by remember { mutableStateOf(PerfSnapshot()) }
  LaunchedEffect(Unit) {
    while (true) {
      snapshot = withContext(Dispatchers.IO) { sampler.sample(context) }
      delay(1000)
    }
  }
  val shape = RoundedCornerShape(d(20f))
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(P.optionBg)
        .border(1.dp, P.optionBorder, shape)
        .padding(horizontal = d(14f), vertical = d(12f)),
    verticalArrangement = Arrangement.spacedBy(d(6f)),
  ) {
    PerfRow(
      d,
      t,
      "本应用 CPU",
      snapshot.appCpuPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "采样中…",
    )
    PerfRow(
      d,
      t,
      "本应用内存 (PSS)",
      snapshot.appMemoryPssMb?.let { String.format(Locale.US, "%.1f MB", it) } ?: "—",
    )
    PerfRow(
      d,
      t,
      "Java 堆",
      String.format(Locale.US, "%.1f MB", snapshot.appJavaHeapMb ?: 0f),
    )
    PerfRow(
      d,
      t,
      "系统 CPU",
      snapshot.systemCpuPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "不可用",
    )
    val usedMb = snapshot.systemMemUsedMb
    val totalMb = snapshot.systemMemTotalMb
    PerfRow(
      d,
      t,
      "系统内存",
      if (usedMb != null && totalMb != null) {
        String.format(
          Locale.US,
          "%.2f / %.2f GB (%.0f%%)",
          usedMb / 1024f,
          totalMb / 1024f,
          snapshot.systemMemPercent ?: 0f,
        )
      } else {
        "—"
      },
    )
  }
}

@Composable
private fun PerfRow(d: (Float) -> Dp, t: (Float) -> TextUnit, label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(text = label, fontSize = t(12.5f), color = P.subInk, maxLines = 1)
    Spacer(Modifier.weight(1f))
    Text(text = value, fontSize = t(12.5f), fontWeight = FontWeight.SemiBold, color = P.ink, maxLines = 1)
  }
}
