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
          synchronized(this@MusicRepository) { cachedPs = state }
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
          lyricStaticLine =
            rawLyric.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
        }
      }
    }
  }

  private fun clearSession() {
    cachedPs = null
    cachedExtras = null
    cachedTitle = ""
    cachedArtist = ""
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
      for (key in bundle.keySet()) {
        val lower = key.lowercase()
        val isLyricKey = lower.contains("lyric") || lower.contains("lrc")
        val value =
          try {
            bundle.getString(key) ?: bundle.getCharSequence(key)
          } catch (_: Exception) {
            null
          }
        val text =
          when (value) {
            is String -> value
            is CharSequence -> if (isLyricKey) value.toString() else ""
            else -> ""
          }
        if (
          text.isNotBlank() &&
            (isLyricKey || text.contains("[00:") || (text.contains("[0") && text.contains("]")))
        ) {
          return text
        }
      }
    }
    return ""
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

  private val lrcTime = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]")

  private fun parseLrc(lrc: String): List<LyricLine> {
    if (lrc.isBlank()) return emptyList()
    val out = ArrayList<LyricLine>()
    lrc.lineSequence().forEach { raw ->
      val times =
        lrcTime.findAll(raw)
          .map { m ->
            val min = m.groupValues[1].toLongOrNull() ?: 0L
            val sec = m.groupValues[2].toLongOrNull() ?: 0L
            val frac = m.groupValues.getOrNull(3).orEmpty().padEnd(3, '0').take(3).toLongOrNull() ?: 0L
            (min * 60L + sec) * 1000L + frac
          }
          .toList()
      if (times.isEmpty()) return@forEach
      val text = raw.replace(lrcTime, "").trim()
      if (text.isEmpty()) return@forEach
      times.forEach { out.add(LyricLine(it, text)) }
    }
    out.sortBy { it.timeMs }
    return out
  }
}
