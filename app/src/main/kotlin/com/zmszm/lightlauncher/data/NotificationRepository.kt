package com.zmszm.lightlauncher.data

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.zmszm.lightlauncher.model.AppEntry
import java.util.concurrent.Executors

internal data class NotificationRecent(
  val summary: String,
  val key: String,
  val whenMs: Long,
)

internal data class NotificationGroup(
  val packageName: String,
  val appLabel: String,
  val appIcon: ImageBitmap?,
  val latestSummary: String,
  val count: Int,
  val keys: List<String>,
  val latestKey: String,
  val latestWhenMs: Long,
  val recent: List<NotificationRecent> = emptyList(),
)

/**
 * In-memory notification bridge on top of the existing MediaListenerService notification listener.
 * Nothing is persisted or logged; all state lives in main-thread Compose state.
 */
internal object NotificationRepository {
  var groups by mutableStateOf<List<NotificationGroup>>(emptyList())
    private set

  private data class RawNotification(
    val key: String,
    val packageName: String,
    val summary: String,
    val postTimeMs: Long,
    val contentIntent: android.app.PendingIntent?,
    val flags: Int,
    val isGroupSummary: Boolean,
  )

  private data class RankingInfo(
    val suspended: Boolean,
    val importance: Int,
    val ambient: Boolean,
  )

  private data class AppMeta(val label: String, val icon: ImageBitmap?)

  private data class HistoryEntry(
    val summary: String,
    val key: String,
    val whenMs: Long,
    val packageName: String,
  )

  private const val MAX_GROUPS = 8
  private const val ICON_CACHE_LIMIT = 8
  private const val RECENT_LIMIT = 3

  private val mainHandler = Handler(Looper.getMainLooper())
  private val iconExecutor = Executors.newSingleThreadExecutor()
  private var appContext: Context? = null
  private var listenerService: MediaListenerService? = null

  private val rawByKey = LinkedHashMap<String, RawNotification>()
  private val historyByKey = HashMap<String, MutableList<HistoryEntry>>()
  private val rankingByKey = HashMap<String, RankingInfo>()
  private val countPrefixRegex = Regex("^\\[\\d+条]\\s*")
  private val pendingIconLoads = HashSet<String>()

  private var enabled = true
  private var hideOngoing = true
  private var privacyMode = false
  private var showSilent = false

  private val appLookup = HashMap<String, AppMeta>()
  private val metaCache =
    object : LinkedHashMap<String, AppMeta>(16, 0.75f, true) {
      override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AppMeta>?): Boolean =
        size > ICON_CACHE_LIMIT
    }

  fun attachContext(context: Context) {
    appContext = context.applicationContext
  }

  fun setAppLookup(apps: List<AppEntry>) {
    appLookup.clear()
    apps.forEach { app ->
      appLookup[app.packageName] = AppMeta(app.label, app.icon)
    }
    if (appContext != null) rebuild()
  }

  fun configure(
    context: Context,
    enabled: Boolean,
    hideOngoing: Boolean,
    privacyMode: Boolean,
    showSilent: Boolean,
  ) {
    appContext = context.applicationContext
    this.enabled = enabled
    this.hideOngoing = hideOngoing
    this.privacyMode = privacyMode
    this.showSilent = showSilent
    rebuild()
  }

  fun onListenerConnected(service: MediaListenerService) {
    appContext = service.applicationContext
    listenerService = service
    runOnMain {
      rawByKey.clear()
      historyByKey.clear()
      rankingByKey.clear()
      val ranking = safeCurrentRanking(service)
      val active =
        try {
          service.activeNotifications
        } catch (_: Exception) {
          emptyArray<StatusBarNotification>()
        }
      active.forEach { sbn ->
        ingest(sbn, ranking)
      }
      rebuild()
    }
  }

  fun onListenerDisconnected() {
    runOnMain {
      listenerService = null
      rawByKey.clear()
      historyByKey.clear()
      rankingByKey.clear()
      rebuild()
    }
  }

  fun onNotificationPosted(service: MediaListenerService, sbn: StatusBarNotification) {
    appContext = service.applicationContext
    listenerService = service
    runOnMain {
      val ranking = safeCurrentRanking(service)
      val changed = ingest(sbn, ranking)
      if (changed) rebuild()
    }
  }

  fun onNotificationRemoved(sbn: StatusBarNotification) {
    runOnMain {
      val removed = rawByKey.remove(sbn.key)
      rankingByKey.remove(sbn.key)
      if (removed != null) {
        // External removal (system shade / app): drop all history for that notification key.
        // Self-cancelled single entries already removed their raw above and keep the remaining
        // history rows so they can still be dismissed one by one on the home screen.
        historyByKey.remove(sbn.key)
        rebuild()
      }
    }
  }

  fun onNotificationRankingUpdate(service: MediaListenerService, ranking: NotificationListenerService.RankingMap?) {
    appContext = service.applicationContext
    runOnMain {
      rankingByKey.clear()
      rawByKey.keys.forEach { key ->
        val info = readRanking(ranking, key)
        if (info != null) rankingByKey[key] = info
      }
      rebuild()
    }
  }

  fun dismissEntry(group: NotificationGroup, entry: NotificationRecent) {
    runOnMain {
      val key = entry.key
      val history = historyByKey[key]
      var removedHistory = false
      if (history != null) {
        val index = history.indexOfFirst { it.whenMs == entry.whenMs }
        if (index >= 0) {
          history.removeAt(index)
          removedHistory = true
        }
        if (history.isEmpty()) historyByKey.remove(key)
      }
      val raw = rawByKey[key]
      val shouldCancel = raw != null && entry.whenMs >= raw.postTimeMs
      if (shouldCancel) {
        rawByKey.remove(key)
        rankingByKey.remove(key)
        try {
          listenerService?.cancelNotification(key)
        } catch (_: Exception) {}
      }
      if (removedHistory || shouldCancel) rebuild()
    }
  }

  fun clearAll() {
    runOnMain {
      val keys = groups.flatMap { it.keys }.distinct()
      val service = listenerService
      keys.forEach { key ->
        try {
          service?.cancelNotification(key)
        } catch (_: Exception) {}
      }
      rawByKey.clear()
      historyByKey.clear()
      rankingByKey.clear()
      rebuild()
    }
  }

  fun openLatest(context: Context, group: NotificationGroup) {
    val pending = rawByKey[group.latestKey]?.contentIntent
    if (pending != null) {
      try {
        pending.send()
        return
      } catch (_: Exception) {}
    }
    try {
      val launch = context.packageManager.getLaunchIntentForPackage(group.packageName)
      if (launch != null) {
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
      }
    } catch (_: Exception) {}
  }

  private fun safeCurrentRanking(
    service: NotificationListenerService,
  ): NotificationListenerService.RankingMap? =
    try {
      service.currentRanking
    } catch (_: Exception) {
      null
    }

  private fun readRanking(
    rankingMap: NotificationListenerService.RankingMap?,
    key: String,
  ): RankingInfo? {
    if (rankingMap == null) return null
    return try {
      val ranking = NotificationListenerService.Ranking()
      if (!rankingMap.getRanking(key, ranking)) return null
      RankingInfo(
        suspended = ranking.isSuspended,
        importance = ranking.importance,
        ambient = ranking.isAmbient,
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun ingest(
    sbn: StatusBarNotification,
    rankingMap: NotificationListenerService.RankingMap?,
  ): Boolean {
    if (sbn.packageName == appContext?.packageName) return false
    val notification = sbn.notification ?: return false
    val flags = notification.flags
    val isGroupSummary = flags and Notification.FLAG_GROUP_SUMMARY != 0
    val extras = notification.extras
    val template = try {
      extras?.getString(Notification.EXTRA_TEMPLATE).orEmpty()
    } catch (_: Exception) {
      ""
    }
    if (notification.category == Notification.CATEGORY_TRANSPORT ||
      template.contains("MediaStyle", ignoreCase = true)
    ) {
      return false
    }
    val summary = extractSummary(extras)
    val postTime = if (sbn.postTime > 0L) sbn.postTime else SystemClock.elapsedRealtime()
    val previous = rawByKey[sbn.key]
    val history = historyByKey.getOrPut(sbn.key) { ArrayList() }
    if (previous == null) {
      history.add(HistoryEntry(summary, sbn.key, postTime, sbn.packageName))
    } else if (previous.summary != summary || previous.postTimeMs != postTime) {
      history.add(HistoryEntry(summary, sbn.key, postTime, sbn.packageName))
    }
    while (history.size > RECENT_LIMIT) history.removeAt(0)
    if (previous == null && history.isEmpty()) {
      // Defensive fallback; normally the branch above already added an entry.
      history.add(HistoryEntry(summary, sbn.key, postTime, sbn.packageName))
    }
    val raw =
      RawNotification(
        key = sbn.key,
        packageName = sbn.packageName,
        summary = summary,
        postTimeMs = postTime,
        contentIntent = notification.contentIntent,
        flags = flags,
        isGroupSummary = isGroupSummary,
      )
    rawByKey[sbn.key] = raw
    val info = readRanking(rankingMap, sbn.key)
    if (info != null) rankingByKey[sbn.key] = info else rankingByKey.remove(sbn.key)
    return true
  }

  private fun extractSummary(extras: Bundle?): String {
    if (extras == null) return "新通知"
    val title = safeCharSequence(extras, Notification.EXTRA_TITLE)
    val text = safeCharSequence(extras, Notification.EXTRA_TEXT)
    val bigText = safeCharSequence(extras, Notification.EXTRA_BIG_TEXT)
    val conversationTitle = safeCharSequence(extras, Notification.EXTRA_CONVERSATION_TITLE)
    val lastMessage = lastMessagingText(extras)
    val rawBody =
      lastMessage?.takeIf { it.isNotBlank() }
        ?: bigText.takeIf { it.isNotBlank() }
        ?: text
    var body = rawBody.replace(countPrefixRegex, "").trim()
    if (title.isNotBlank()) {
      body = body.removePrefix("$title:").removePrefix("$title：").trim()
    }
    val parts = ArrayList<String>(2)
    if (title.isNotBlank()) parts += title
    if (body.isNotBlank() && body != title) parts += body
    if (parts.isEmpty() && conversationTitle.isNotBlank()) parts += conversationTitle
    return when {
      parts.isEmpty() -> "新通知"
      parts.size == 1 -> parts[0]
      else -> "${parts[0]}: ${parts[1]}"
    }
  }

  private fun safeCharSequence(extras: Bundle, key: String): String =
    try {
      extras.getCharSequence(key)?.toString()?.trim().orEmpty()
    } catch (_: Exception) {
      ""
    }

  @Suppress("DEPRECATION")
  private fun lastMessagingText(extras: Bundle): String? {
    val messages =
      try {
        extras.getParcelableArray(Notification.EXTRA_MESSAGES)
      } catch (_: Exception) {
        null
      } ?: return null
    var latest: String? = null
    for (item in messages) {
      val bundle = item as? Bundle ?: continue
      val text = safeCharSequence(bundle, "text")
      if (text.isNotBlank()) latest = text
    }
    return latest
  }

  private fun shouldInclude(raw: RawNotification): Boolean {
    if (!enabled) return false
    if (hideOngoing && raw.flags and Notification.FLAG_ONGOING_EVENT != 0) return false
    val ranking = rankingByKey[raw.key]
    if (ranking != null) {
      if (ranking.suspended) return false
      val silent =
        ranking.ambient || ranking.importance <= NotificationManager.IMPORTANCE_LOW
      if (!showSilent && silent) return false
    }
    val mediaPackage = MusicRepository.activePackage()
    if (!mediaPackage.isNullOrBlank() && raw.packageName == mediaPackage) return false
    return true
  }

  private fun rebuild() {
    if (Looper.myLooper() != Looper.getMainLooper()) {
      mainHandler.post { rebuild() }
      return
    }
    if (!enabled) {
      groups = emptyList()
      return
    }
    val grouped = LinkedHashMap<String, MutableList<RawNotification>>()
    rawByKey.values.forEach { raw ->
      if (!shouldInclude(raw)) return@forEach
      grouped.getOrPut(raw.packageName) { ArrayList() }.add(raw)
    }
    // History entries whose system notification was already cancelled one-by-one stay visible
    // until the user swipes them away as well.
    val retainedByPkg = LinkedHashMap<String, MutableSet<String>>()
    historyByKey.forEach { (key, entries) ->
      if (rawByKey.containsKey(key)) return@forEach
      entries.forEach { entry ->
        retainedByPkg.getOrPut(entry.packageName) { LinkedHashSet() }.add(key)
      }
    }
    val packages = LinkedHashSet<String>().apply {
      addAll(grouped.keys)
      addAll(retainedByPkg.keys)
    }
    val built =
      packages
        .mapNotNull { pkg ->
          val list = grouped[pkg].orEmpty()
          // Group summaries are normally redundant with their child notifications, but some apps
          // (e.g. WeChat on ColorOS) only surface the summary, so keep it as a fallback.
          val children = list.filter { !it.isGroupSummary }
          val visibleList = if (children.isNotEmpty()) children else list
          val sorted = visibleList.sortedByDescending { it.postTimeMs }
          val visibleKeys = LinkedHashSet<String>()
          sorted.forEach { visibleKeys.add(it.key) }
          retainedByPkg[pkg]?.let { visibleKeys.addAll(it) }
          val entries =
            visibleKeys
              .flatMap { key -> historyByKey[key].orEmpty() }
              .sortedByDescending { it.whenMs }
              .take(RECENT_LIMIT)
              .map { entry ->
                NotificationRecent(
                  summary = if (privacyMode) "新通知" else entry.summary.ifBlank { "新通知" },
                  key = entry.key,
                  whenMs = entry.whenMs,
                )
              }
          val latest = sorted.firstOrNull()
          val recent =
            entries.ifEmpty {
              if (latest != null) {
                val summary = if (privacyMode) "新通知" else latest.summary.ifBlank { "新通知" }
                listOf(NotificationRecent(summary, latest.key, latest.postTimeMs))
              } else {
                emptyList()
              }
            }
          if (recent.isEmpty()) return@mapNotNull null
          val meta = metaFor(pkg)
          val top = recent.first()
          NotificationGroup(
            packageName = pkg,
            appLabel = meta.label,
            appIcon = meta.icon,
            latestSummary = top.summary,
            count = maxOf(sorted.size, recent.size),
            keys = sorted.map { it.key },
            latestKey = top.key,
            latestWhenMs = top.whenMs,
            recent = recent,
          )
        }
        .sortedByDescending { it.latestWhenMs }
        .take(MAX_GROUPS)
    groups = built
  }

  private fun metaFor(packageName: String): AppMeta {
    metaCache[packageName]?.let { return it }
    appLookup[packageName]?.let {
      metaCache[packageName] = it
      return it
    }
    val ctx = appContext
    val label =
      try {
        val pm = ctx?.packageManager
        val info = pm?.getApplicationInfo(packageName, 0)
        info?.let { pm.getApplicationLabel(it).toString() } ?: packageName
      } catch (_: Exception) {
        packageName
      }
    val meta = AppMeta(label, null)
    metaCache[packageName] = meta
    scheduleFallbackIcon(packageName)
    return meta
  }

  private fun scheduleFallbackIcon(packageName: String) {
    val ctx = appContext ?: return
    if (!pendingIconLoads.add(packageName)) return
    iconExecutor.execute {
      var meta: AppMeta? = null
      try {
        val pm = ctx.packageManager
        val label =
          try {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
          } catch (_: Exception) {
            packageName
          }
        val drawable =
          try {
            val launcherApps = ctx.getSystemService(LauncherApps::class.java)
            launcherApps
              ?.getActivityList(packageName, Process.myUserHandle())
              ?.firstOrNull()
              ?.getIcon(0)
              ?: pm.getApplicationIcon(packageName)
          } catch (_: Exception) {
            null
          }
        val icon =
          try {
            drawable?.toBitmap(width = 96, height = 96)?.asImageBitmap()
          } catch (_: Exception) {
            null
          }
        meta = AppMeta(label, icon)
      } catch (_: Exception) {
      } finally {
        pendingIconLoads.remove(packageName)
      }
      val loaded = meta
      if (loaded != null) {
        mainHandler.post {
          appLookup[packageName] = loaded
          metaCache[packageName] = loaded
          rebuild()
        }
      }
    }
  }

  private fun runOnMain(block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
  }
}
