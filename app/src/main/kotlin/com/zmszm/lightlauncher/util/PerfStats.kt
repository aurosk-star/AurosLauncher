package com.zmszm.lightlauncher.util

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import android.os.SystemClock
import java.io.File

internal data class PerfSnapshot(
  val appCpuPercent: Float? = null,
  val appMemoryPssMb: Float? = null,
  val appJavaHeapMb: Float? = null,
  val systemCpuPercent: Float? = null,
  val systemMemUsedMb: Float? = null,
  val systemMemTotalMb: Float? = null,
  val systemMemPercent: Float? = null,
)

/**
 * Lightweight debug sampler: own-process CPU from /proc/self/stat, own PSS from Debug.MemoryInfo,
 * system CPU from /proc/stat, system memory from ActivityManager.MemoryInfo.
 */
internal class PerfSampler {
  private var lastAppTicks: Long? = null
  private var lastAppTimeMs: Long = 0L
  private var lastSysTotal: Long? = null
  private var lastSysIdle: Long? = null

  fun sample(context: Context): PerfSnapshot {
    val now = SystemClock.elapsedRealtime()

    val appTicks = readAppCpuTicks()
    val appCpu =
      if (appTicks != null && lastAppTicks != null && now > lastAppTimeMs) {
        val dt = (now - lastAppTimeMs).coerceAtLeast(1L)
        val dTicks = (appTicks - lastAppTicks!!).coerceAtLeast(0L)
        // /proc stat ticks are 100Hz: dTicks * 1000 / dtMs == single-core CPU percent.
        dTicks * 1000f / dt
      } else {
        null
      }
    if (appTicks != null) {
      lastAppTicks = appTicks
      lastAppTimeMs = now
    }

    val sys = readSystemCpu()
    val sysCpu =
      if (sys != null && lastSysTotal != null && lastSysIdle != null) {
        val dTotal = sys.first - lastSysTotal!!
        val dIdle = sys.second - lastSysIdle!!
        if (dTotal > 0L) ((dTotal - dIdle).toFloat() / dTotal.toFloat() * 100f).coerceIn(0f, 100f) else null
      } else {
        null
      }
    if (sys != null) {
      lastSysTotal = sys.first
      lastSysIdle = sys.second
    }

    val pssKb =
      try {
        val info = Debug.MemoryInfo()
        Debug.getMemoryInfo(info)
        info.totalPss.toLong()
      } catch (_: Exception) {
        -1L
      }
    val appPss = if (pssKb > 0L) pssKb / 1024f else null
    val runtime = Runtime.getRuntime()
    val javaHeapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024f * 1024f)

    var usedMb: Float? = null
    var totalMb: Float? = null
    var usedPct: Float? = null
    try {
      val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      if (am != null) {
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        if (mem.totalMem > 0L) {
          totalMb = mem.totalMem / (1024f * 1024f)
          usedMb = (mem.totalMem - mem.availMem) / (1024f * 1024f)
          usedPct = usedMb / totalMb * 100f
        }
      }
    } catch (_: Exception) {
    }

    return PerfSnapshot(
      appCpuPercent = appCpu,
      appMemoryPssMb = appPss,
      appJavaHeapMb = javaHeapMb,
      systemCpuPercent = sysCpu,
      systemMemUsedMb = usedMb,
      systemMemTotalMb = totalMb,
      systemMemPercent = usedPct,
    )
  }

  private fun readAppCpuTicks(): Long? =
    try {
      val stat = File("/proc/self/stat").readText()
      val close = stat.lastIndexOf(')')
      if (close <= 0) {
        null
      } else {
        val parts = stat.substring(close + 2).trim().split(Regex("\\s+"))
        // After ")" comes field 3 (state); utime is field 14 (index 11), stime field 15 (index 12).
        val utime = parts.getOrNull(11)?.toLongOrNull() ?: return null
        val stime = parts.getOrNull(12)?.toLongOrNull() ?: return null
        utime + stime
      }
    } catch (_: Exception) {
      null
    }

  private fun readSystemCpu(): Pair<Long, Long>? =
    try {
      val line = File("/proc/stat").useLines { it.firstOrNull() } ?: return null
      if (!line.startsWith("cpu ")) return null
      val parts = line.trim().split(Regex("\\s+"))
      var total = 0L
      var idle = 0L
      for (i in 1 until parts.size) {
        val v = parts[i].toLongOrNull() ?: 0L
        total += v
        if (i == 4 || i == 5) idle += v // idle + iowait
      }
      if (total > 0L) total to idle else null
    } catch (_: Exception) {
      null
    }
}
