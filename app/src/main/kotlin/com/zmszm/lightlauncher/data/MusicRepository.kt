package com.zmszm.lightlauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import org.json.JSONArray
import org.json.JSONObject

internal data class NowPlaying(
  val hasAccess: Boolean = true,
  val available: Boolean = false,
  val playing: Boolean = false,
  val title: String = "",
  val artist: String = "",
  val artwork: ImageBitmap? = null,
  val lyric: String = "",
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
)

private data class LyricLine(val timeMs: Long, val text: String)

/**
 * Media-session bridge. Active sessions are tracked with MediaSessionManager's change listener and
 * MediaController.Callback so snapshot() is cheap (no repeated binder metadata/state reads).
 */
internal object MusicRepository {
  private val mainHandler = Handler(Looper.getMainLooper())

  private var listenerRegistered = false
  private var activeSessionListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
  private var boundController: MediaController? = null
  private var boundCallback: MediaController.Callback? = null

  private var cachedPs: PlaybackState? = null
  private var cachedExtras: Bundle? = null
  private var cachedTitle = ""
  private var cachedArtist = ""
  private var cachedPackage: String? = null
  private var cachedDurationMs = 0L
  private var lastArtKey: String? = null
  private var cachedArtwork: ImageBitmap? = null

  private var lyricSourceKey: String? = null
  private var lyricLines: List<LyricLine> = emptyList()
  private var lyricStaticLine = ""

  fun hasAccess(context: Context): Boolean =
    try {
      NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    } catch (_: Exception) {
      false
    }

  @Synchronized
  fun snapshot(context: Context): NowPlaying {
    if (!hasAccess(context)) return NowPlaying(hasAccess = false)
    ensureSessionListener(context.applicationContext)
    val ps = cachedPs
    val state = ps?.state
    val hasPlayback =
      cachedTitle.isNotBlank() &&
        state != PlaybackState.STATE_STOPPED &&
        state != PlaybackState.STATE_ERROR &&
        state != PlaybackState.STATE_NONE
    val positionMs = currentPositionMs(ps)
    return NowPlaying(
      hasAccess = true,
      available = hasPlayback,
      playing = state == PlaybackState.STATE_PLAYING,
      title = cachedTitle,
      artist = cachedArtist,
      artwork = cachedArtwork,
      lyric = currentLyric(lineTs = lyricLines, fallback = lyricStaticLine, positionMs = positionMs),
      positionMs = positionMs,
      durationMs = cachedDurationMs,
    )
  }

  private fun skip(context: Context, next: Boolean) {
    try {
      val controls = findBestSession(context)?.transportControls ?: return
      if (next) controls.skipToNext() else controls.skipToPrevious()
    } catch (_: Exception) {
    }
  }

  fun skipNext(context: Context) = skip(context, next = true)

  fun skipPrevious(context: Context) = skip(context, next = false)

  /**
   * Cycles the player's play mode (shuffle / repeat / order) through a matching media-session
   * custom action exposed by the playing app (e.g. NetEase's "播放模式"). Returns false when the
   * player does not expose such an action.
   */
  fun togglePlayMode(context: Context): Boolean {
    val controller = findBestSession(context) ?: return false
    val actions = controller.playbackState?.customActions ?: return false
    val action =
      actions.firstOrNull { ca ->
        val name = ca.name?.toString().orEmpty()
        val act = ca.action.orEmpty()
        name.contains("播放模式") ||
          name.contains("shuffle", ignoreCase = true) ||
          name.contains("repeat", ignoreCase = true) ||
          act.contains("shuffle", ignoreCase = true) ||
          act.contains("repeat", ignoreCase = true)
      } ?: return false
    return try {
      controller.transportControls.sendCustomAction(action, null)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun togglePlay(context: Context) {
    val controller = findBestSession(context) ?: return
    val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
    try {
      if (playing) controller.transportControls.pause() else controller.transportControls.play()
    } catch (_: Exception) {
    }
  }

  fun openAccessSettings(context: Context) {
    val component = ComponentName(context, MediaListenerService::class.java).flattenToString()
    val intent =
      Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      try {
        context.startActivity(
          Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
      } catch (_: Exception) {
      }
    }
  }

  @Synchronized
  private fun ensureSessionListener(context: Context) {
    if (listenerRegistered) return
    val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
    val component = ComponentName(context, MediaListenerService::class.java)
    val listener =
      MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        synchronized(this) { updateActiveSessions(controllers.orEmpty()) }
      }
    try {
      msm.addOnActiveSessionsChangedListener(listener, component, mainHandler)
      activeSessionListener = listener
      listenerRegistered = true
      updateActiveSessions(msm.getActiveSessions(component).orEmpty())
    } catch (_: Exception) {
      listenerRegistered = false
    }
  }

  private fun updateActiveSessions(controllers: List<MediaController>) {
    val best = pickBest(controllers)
    if (best !== boundController) {
      bindController(best)
    } else if (best != null) {
      refreshFromController(best)
    }
  }

  private fun pickBest(controllers: List<MediaController>): MediaController? {
    var best: MediaController? = null
    var bestScore = -1
    for (c in controllers) {
      val md = try {
        c.metadata
      } catch (_: Exception) {
        null
      }
      val title = md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: md?.getString(MediaMetadata.METADATA_KEY_TITLE)
      val state = try {
        c.playbackState?.state
      } catch (_: Exception) {
        null
      }
      val hasMeta = !title.isNullOrBlank()
      val score =
        when {
          hasMeta && state == PlaybackState.STATE_PLAYING -> 4
          hasMeta && (state == PlaybackState.STATE_PAUSED || state == PlaybackState.STATE_BUFFERING) -> 3
          hasMeta -> 2
          state == PlaybackState.STATE_PLAYING -> 1
          else -> 0
        }
      if (score > bestScore) {
        bestScore = score
        best = c
      }
    }
    return if (bestScore >= 0) best else null
  }

  private fun bindController(controller: MediaController?) {
    unbindController()
    boundController = controller
    if (controller == null) {
      clearSession()
      return
    }
    val callback =
      object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
          synchronized(this@MusicRepository) {
            cachedPs = state
            // Some players deliver lyric lines through PlaybackState.extras; refresh on every change.
            val metadata =
              try {
                controller.metadata
              } catch (_: Exception) {
                null
              }
            applyMetadata(controller.packageName, metadata)
          }
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
          synchronized(this@MusicRepository) { applyMetadata(controller.packageName, metadata) }
        }

        override fun onExtrasChanged(extras: Bundle?) {
          synchronized(this@MusicRepository) {
            cachedExtras = extras
            val metadata =
              try {
                controller.metadata
              } catch (_: Exception) {
                null
              }
            applyMetadata(controller.packageName, metadata)
          }
        }

        override fun onSessionDestroyed() {
          synchronized(this@MusicRepository) {
            if (boundController === controller) {
              unbindController()
              clearSession()
            }
          }
        }
      }
    boundCallback = callback
    try {
      controller.registerCallback(callback, mainHandler)
    } catch (_: Exception) {
    }
    refreshFromController(controller)
  }

  private fun unbindController() {
    val c = boundController
    val cb = boundCallback
    if (c != null && cb != null) {
      try {
        c.unregisterCallback(cb)
      } catch (_: Exception) {
      }
    }
    boundCallback = null
    boundController = null
  }

  private fun refreshFromController(controller: MediaController) {
    cachedPs =
      try {
        controller.playbackState
      } catch (_: Exception) {
        null
      }
    cachedExtras =
      try {
        controller.extras
      } catch (_: Exception) {
        null
      }
    val md =
      try {
        controller.metadata
      } catch (_: Exception) {
        null
      }
    applyMetadata(controller.packageName, md)
  }

  private fun applyMetadata(pkg: String?, md: MediaMetadata?) {
    if (!pkg.isNullOrBlank()) cachedPackage = pkg
    val title =
      md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        ?: md?.getString(MediaMetadata.METADATA_KEY_TITLE)
        ?: ""
    val artist =
      md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM)
        ?: ""
    cachedTitle = title
    cachedArtist = artist
    cachedDurationMs = md?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L

    val artKey = "$pkg|$title|$artist|${md?.getString(MediaMetadata.METADATA_KEY_ALBUM)}"
    if (artKey != lastArtKey) {
      lastArtKey = artKey
      cachedArtwork = null
    }
    if (cachedArtwork == null) {
      val art =
        md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
          ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
          ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
      if (art != null) {
        cachedArtwork =
          try {
            art.copy(Bitmap.Config.ARGB_8888, false).asImageBitmap()
          } catch (_: Exception) {
            null
          }
      }
    }

    val rawLyric = readSystemLyric(md)
    val sourceKey = "$pkg|$title|$artist|${rawLyric.hashCode()}"
    if (sourceKey != lyricSourceKey) {
      lyricSourceKey = sourceKey
      if (rawLyric.isBlank()) {
        lyricLines = emptyList()
        lyricStaticLine = ""
      } else {
        val parsed = parseLrc(rawLyric)
        if (parsed.isNotEmpty()) {
          lyricLines = parsed
          lyricStaticLine = ""
        } else {
          lyricLines = emptyList()
          val fallbackSource = unwrapLyricJson(rawLyric) ?: rawLyric
          lyricStaticLine =
            fallbackSource.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
        }
      }
    }
  }

  @Synchronized
  fun activePackage(): String? = cachedPackage

  private fun clearSession() {
    cachedPs = null
    cachedExtras = null
    cachedTitle = ""
    cachedArtist = ""
    cachedPackage = null
    cachedDurationMs = 0L
    lastArtKey = null
    cachedArtwork = null
    lyricSourceKey = null
    lyricLines = emptyList()
    lyricStaticLine = ""
  }

  private fun findBestSession(context: Context): MediaController? {
    val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
    val component = ComponentName(context, MediaListenerService::class.java)
    val sessions =
      try {
        msm.getActiveSessions(component)
      } catch (_: Exception) {
        return null
      }
    return pickBest(sessions.orEmpty())
  }

  private fun MediaMetadata.lyricValue(key: String): String? =
    getString(key)?.takeIf { it.isNotBlank() } ?: getText(key)?.toString()?.takeIf { it.isNotBlank() }

  /** Reads lyrics exposed by the system media session: metadata fields or session extras. */
  private fun readSystemLyric(md: MediaMetadata?): String {
    if (md != null) {
      val metaKeys =
        listOf(
          "lyricInfo",
          "android.media.metadata.LYRIC",
          "android.media.metadata.LRC",
          "lyric",
          "LYRIC",
          "lrc",
          "lyrics",
          "currentLyric",
          "current_lyric",
        ) + md.keySet().filter { key -> key.lowercase().let { it.contains("lyric") || it.contains("lrc") } }
      metaKeys.firstNotNullOfOrNull { md.lyricValue(it) }?.let { return it }
    }
    for (bundle in listOfNotNull(cachedPs?.extras, cachedExtras)) {
      findLyricInBundle(bundle, depth = 0)?.let { return it }
    }
    return ""
  }

  private fun findLyricInBundle(bundle: Bundle, depth: Int): String? {
    if (depth > 2) return null
    for (key in bundle.keySet()) {
      val lower = key.lowercase()
      val isLyricKey = lower.contains("lyric") || lower.contains("lrc")
      val nested = try { bundle.getBundle(key) } catch (_: Exception) { null }
      if (nested != null) {
        findLyricInBundle(nested, depth + 1)?.let { return it }
        continue
      }
      val text =
        try {
          bundle.getString(key) ?: bundle.getCharSequence(key)?.toString().orEmpty()
        } catch (_: Exception) {
          ""
        }
      if (
        text.isNotBlank() &&
          (isLyricKey ||
            text.contains("[00:") ||
            (text.contains("\"lyric\"") && text.contains("\"t\"")) ||
            (text.contains("[0") && text.contains("]")))
      ) {
        return text
      }
    }
    return null
  }

  private fun currentPositionMs(ps: PlaybackState?): Long {
    if (ps == null) return 0L
    val base = ps.position.coerceAtLeast(0L)
    if (ps.state != PlaybackState.STATE_PLAYING) return base
    val speed = if (ps.playbackSpeed > 0f) ps.playbackSpeed else 1f
    val elapsed = SystemClock.elapsedRealtime() - ps.lastPositionUpdateTime
    if (elapsed < 0) return base
    return base + (elapsed * speed).toLong()
  }

  private fun currentLyric(lineTs: List<LyricLine>, fallback: String, positionMs: Long): String {
    if (lineTs.isEmpty()) return fallback
    val target = positionMs + 350L
    return lineTs[lineTs.indexOfLast { it.timeMs <= target }.coerceAtLeast(0)].text
  }

  private val lrcTime = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,4}))?\\]")
  private val lrcOffset = Regex("\\[offset:\\s*([+-]?\\d+)\\]", RegexOption.IGNORE_CASE)
  private val krcLine = Regex("^\\[(\\d{1,10}),(\\d{1,10})\\](.*)$")
  private val inlineWordTag = Regex("<[^>]{1,40}>|\\(\\d+,\\d+(?:,-?\\d+)?\\)")

  private fun cleanLyricText(raw: String): String {
    val stripped = raw.replace(inlineWordTag, "")
    return stripped.replace('\u00A0', ' ').trim()
  }

  private fun parseLrc(lrc: String): List<LyricLine> {
    if (lrc.isBlank()) return emptyList()
    var text = lrc.trim().trimStart('\uFEFF')
    // NetEase/QQ-style wrapper: {"lyric":"...","songName":"...","artist":"..."}
    unwrapLyricJson(text)?.let { inner ->
      if (inner.isNotBlank()) text = inner.trim()
    }
    // Some players double-encode the lyric string (literal \n, \") instead of real line breaks.
    if (text.contains("\\n") || text.contains("\\\"")) {
      text =
        text
          .replace("\\r\\n", "\n")
          .replace("\\n", "\n")
          .replace("\\r", "")
          .replace("\\\"", "\"")
          .replace("\\/", "/")
          .replace("\\\\", "\\")
    }

    val offsetMs = lrcOffset.find(text)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
    val out = ArrayList<LyricLine>()
    text.lineSequence().forEach { raw ->
      val line = raw.trim().trimStart('\uFEFF')
      if (line.isEmpty()) return@forEach

      // NetEase line-synced JSON: {"t":416,"c":[{"tx":"作曲 "},{"tx":"CMJ"}]}
      if (line.startsWith("{")) {
        parseJsonLyricLine(line)?.let { (timeMs, lineText) ->
          if (lineText.isNotEmpty()) {
            out.add(LyricLine((timeMs - offsetMs).coerceAtLeast(0L), lineText))
          }
        }
        return@forEach
      }

      // Standard LRC (possibly several timestamps on one line).
      val times =
        lrcTime.findAll(line)
          .map { m ->
            val min = m.groupValues[1].toLongOrNull() ?: 0L
            val sec = m.groupValues[2].toLongOrNull() ?: 0L
            val fracRaw = m.groupValues.getOrNull(3).orEmpty()
            val frac =
              when (fracRaw.length) {
                0 -> 0L
                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                3 -> fracRaw.toLongOrNull() ?: 0L
                else -> (fracRaw.take(3).toLongOrNull() ?: 0L)
              }
            (min * 60L + sec) * 1000L + frac
          }
          .toList()
      if (times.isNotEmpty()) {
        val lineText = cleanLyricText(line.replace(lrcTime, ""))
        if (lineText.isNotEmpty()) {
          times.forEach { out.add(LyricLine((it - offsetMs).coerceAtLeast(0L), lineText)) }
        }
        return@forEach
      }

      // KRC / QRC: [startMs,durationMs]<0,120,0>char...
      val krc = krcLine.matchEntire(line)
      if (krc != null) {
        val start = krc.groupValues[1].toLongOrNull() ?: return@forEach
        val lineText = cleanLyricText(krc.groupValues[3])
        if (lineText.isNotEmpty()) {
          out.add(LyricLine((start - offsetMs).coerceAtLeast(0L), lineText))
        }
        return@forEach
      }

      // Metadata tags like [ti:...], [ar:...], [al:...] are ignored.
    }
    if (out.isNotEmpty()) out.sortBy { it.timeMs }
    return out
  }

  private fun unwrapLyricJson(raw: String): String? {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("{")) return null
    val obj =
      try {
        JSONObject(trimmed)
      } catch (_: Exception) {
        return null
      }
    val lyricKeys = listOf("lyric", "lrc", "lyrics", "lyricInfo", "klyric", "qrc", "yrc", "content", "text")
    for (key in lyricKeys) {
      val value = obj.optString(key, "")
      if (value.isNotBlank() && (value.contains("[") || value.contains("\"t\"") || value.contains("{"))) {
        return value
      }
    }
    val keys = obj.keys()
    while (keys.hasNext()) {
      val key = keys.next()
      val value = obj.opt(key)
      if (value is JSONObject) {
        unwrapLyricJson(value.toString())?.let { return it }
      }
    }
    return null
  }

  private fun parseJsonLyricLine(line: String): Pair<Long, String>? {
    val obj =
      try {
        JSONObject(line)
      } catch (_: Exception) {
        return null
      }
    val timeMs =
      firstLong(obj, listOf("t", "time", "start", "startTime", "timeMs")) ?: return null
    val content = obj.opt("c") ?: obj.opt("text") ?: obj.opt("tx") ?: obj.opt("lyric")
    val text =
      when (content) {
        is JSONArray -> {
          buildString {
            for (i in 0 until content.length()) {
              when (val item = content.opt(i)) {
                is JSONObject ->
                  append(item.optString("tx").ifEmpty { item.optString("text") })
                is String -> append(item)
                else -> {}
              }
            }
          }
        }
        is JSONObject -> content.optString("tx").ifEmpty { content.optString("text") }
        is String -> content
        else -> ""
      }
    return timeMs to cleanLyricText(text)
  }

  private fun firstLong(obj: JSONObject, keys: List<String>): Long? {
    for (key in keys) {
      if (obj.has(key) && !obj.isNull(key)) {
        val value = obj.optLong(key, Long.MIN_VALUE)
        if (value != Long.MIN_VALUE) return value
      }
    }
    return null
  }
}
