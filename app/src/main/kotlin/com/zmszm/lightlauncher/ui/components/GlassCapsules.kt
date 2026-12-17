package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.data.MusicRepository
import com.zmszm.lightlauncher.data.NowPlaying
import com.zmszm.lightlauncher.data.WeatherInfo
import com.zmszm.lightlauncher.data.WeatherKind
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shared liquid-glass surface modifier used by the music card and the home dock. */
@Composable
internal fun glassSurface(
  backdrop: Backdrop,
  material: GlassParams?,
  darkMode: Boolean,
  shape: Shape,
  d: (Float) -> Dp,
  shadowRadius: Float = 18f,
  shadowOffsetY: Float = 5f,
  shadowAlphaDark: Float = 0.24f,
  shadowAlphaLight: Float = 0.14f,
): Modifier {
  val density = LocalDensity.current
  return if (material != null) {
    Modifier.drawBackdrop(
      backdrop = backdrop,
      shape = { shape },
      effects = {
        if (material.vibrant) vibrancy()
        if (material.blurDp > 0f) blur(with(density) { d(material.blurDp).toPx() })
        if (material.lensHeightDp > 0f && material.lensAmountDp > 0f) {
          lens(
            with(density) { d(material.lensHeightDp).toPx() },
            with(density) { d(material.lensAmountDp).toPx() },
          )
        }
      },
      highlight = {
        Highlight(
          width = d(1f),
          blurRadius = d(0.5f),
          alpha = if (darkMode) 0.55f else 0.45f,
        )
      },
      shadow = {
        Shadow(
          radius = d(shadowRadius),
          offset = DpOffset(0.dp, d(shadowOffsetY)),
          color = Color.Black.copy(alpha = if (darkMode) shadowAlphaDark else shadowAlphaLight),
        )
      },
      onDrawSurface = {
        val tint =
          if (darkMode) Color.Black.copy(alpha = material.tintDark)
          else Color.White.copy(alpha = material.tintLight)
        drawRect(tint)
      },
    )
  } else {
    Modifier
      .clip(shape)
      .background(
        if (darkMode) Color(0xFF1B1C20).copy(alpha = 0.92f)
        else Color(0xFFF3F3F7).copy(alpha = 0.94f)
      )
  }
}

/** Tuning parameters for a [drawBackdrop] glass surface, mapped from the user's glass style choice. */
internal data class GlassParams(
  val blurDp: Float,
  val lensHeightDp: Float,
  val lensAmountDp: Float,
  val tintDark: Float,
  val tintLight: Float,
  val vibrant: Boolean,
)

/** `null` means solid (no glass) fallback. */
internal fun glassParamsFor(styleKey: String): GlassParams? =
  when (styleKey) {
    "thick" -> GlassParams(blurDp = 13f, lensHeightDp = 14f, lensAmountDp = 20f, tintDark = 0.36f, tintLight = 0.44f, vibrant = true)
    "frosted" -> GlassParams(blurDp = 18f, lensHeightDp = 0f, lensAmountDp = 0f, tintDark = 0.30f, tintLight = 0.42f, vibrant = false)
    "solid" -> null
    else -> GlassParams(blurDp = 8f, lensHeightDp = 14f, lensAmountDp = 24f, tintDark = 0.26f, tintLight = 0.30f, vibrant = true)
  }

internal const val CARD_W = 348f
private const val CARD_H = 156f
private const val GRID_ROWS = 5

private fun Modifier.glassClick(onClick: () -> Unit): Modifier = composed {
  clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() }
}

@Composable
internal fun WeatherLine(
  weather: WeatherInfo?,
  lightOnDark: Boolean,
  hasLocationPermission: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onClick: () -> Unit,
) {
  val textColor = if (lightOnDark) Color.White.copy(alpha = 0.90f) else P.subInk
  val label =
    weather?.summary ?: if (hasLocationPermission) "获取天气…" else "开启天气定位"
  Row(
    modifier =
      Modifier.offset(x = d(0.5f))
        .clip(RoundedCornerShape(50))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) { onClick() }
        .padding(vertical = d(4f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    WeatherIcon(Modifier.size(d(18f)), weather?.kind ?: WeatherKind.Cloudy)
    Spacer(Modifier.width(d(6f)))
    Text(
      text = label,
      fontSize = t(13f),
      fontWeight = FontWeight.Medium,
      color = textColor,
      lineHeight = t(18f),
      maxLines = 1,
    )
  }
}

/** Floating music card drawn over the backdrop with the liquid-glass [drawBackdrop] effect. */
@Composable
internal fun GlassActionCluster(
  backdrop: Backdrop,
  material: GlassParams?,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  initialMusicOffset: Offset,
  onMusicOffsetPersist: (Offset) -> Unit,
  onDragStateChange: (Boolean) -> Unit,
  onMusicBoundsChange: (Rect?) -> Unit,
  bottomReserveDp: Float = 0f,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var nowPlaying by remember { mutableStateOf(NowPlaying()) }
  var shuffleOn by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    while (true) {
      nowPlaying = withContext(Dispatchers.IO) { MusicRepository.snapshot(context) }
      delay(1000)
    }
  }
  fun action(block: () -> Unit, delayMs: Long = 250) {
    scope.launch {
      withContext(Dispatchers.IO) { block() }
      delay(delayMs)
      nowPlaying = withContext(Dispatchers.IO) { MusicRepository.snapshot(context) }
    }
  }
  val onTogglePlay: () -> Unit = {
    if (!nowPlaying.hasAccess) {
      MusicRepository.openAccessSettings(context)
    } else {
      action({ MusicRepository.togglePlay(context) }, 150)
    }
  }
  val onPrev: () -> Unit = { action({ MusicRepository.skipPrevious(context) }) }
  val onNext: () -> Unit = { action({ MusicRepository.skipNext(context) }) }
  val onToggleShuffle: () -> Unit = {
    shuffleOn = !shuffleOn
    scope.launch { withContext(Dispatchers.IO) { MusicRepository.togglePlayMode(context) } }
  }

  // Show the card whenever the system has an active playback session (playing or paused);
  // hide it only when there is no active media session / playback has stopped.
  val showMusic = nowPlaying.available
  var musicOffset by remember { mutableStateOf(initialMusicOffset) }
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val screenWpx = with(density) { maxWidth.toPx() }
    val screenHpx = with(density) { maxHeight.toPx() }
    val unitPx = with(density) { d(1f).toPx() }
    val topInsetPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx() }
    val bottomInsetPx =
      with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx() }
    val cardWpx = with(density) { d(CARD_W).toPx() }
    val cardHpx = with(density) { d(CARD_H).toPx() }
    val bottomMarginPx = with(density) { d(18f + bottomReserveDp).toPx() } + bottomInsetPx
    val baseMusicX = (screenWpx - cardWpx) / 2f
    val baseMusicY = screenHpx - bottomMarginPx - cardHpx

    // Music card snaps to 5 equal vertical bands, horizontal center.
    val usableTop = topInsetPx
    val usableBottom = screenHpx - bottomMarginPx
    val bandH = ((usableBottom - usableTop) / GRID_ROWS).coerceAtLeast(1f)

    fun clampMusicOffset(offset: Offset): Offset {
      val x = (baseMusicX + offset.x * unitPx).coerceIn(0f, max(0f, screenWpx - cardWpx))
      val y =
        (baseMusicY + offset.y * unitPx)
          .coerceIn(usableTop, max(usableTop, usableBottom - cardHpx))
      return Offset((x - baseMusicX) / unitPx, (y - baseMusicY) / unitPx)
    }

    fun snapMusicOffset(offset: Offset): Offset {
      val curTop = baseMusicY + offset.y * unitPx
      val centerY = curTop + cardHpx / 2f
      val row = ((centerY - usableTop) / bandH).toInt().coerceIn(0, GRID_ROWS - 1)
      val targetTop =
        (usableTop + bandH * (row + 0.5f) - cardHpx / 2f)
          .coerceIn(usableTop, max(usableTop, usableBottom - cardHpx))
      return Offset(0f, (targetTop - baseMusicY) / unitPx)
    }

    fun finishMusicDrag() {
      val snapped = snapMusicOffset(musicOffset)
      musicOffset = snapped
      onDragStateChange(false)
      onMusicOffsetPersist(snapped)
    }

    val musicPos = clampMusicOffset(musicOffset)

    LaunchedEffect(showMusic, musicPos, screenWpx, screenHpx, unitPx, cardWpx, cardHpx) {
      if (showMusic) {
        val left = baseMusicX + musicPos.x * unitPx
        val top = baseMusicY + musicPos.y * unitPx
        onMusicBoundsChange(Rect(left, top, left + cardWpx, top + cardHpx))
      } else {
        onMusicBoundsChange(null)
      }
    }

    Box(modifier = Modifier.fillMaxSize()) {
      if (showMusic) {
        val left = baseMusicX + musicPos.x * unitPx
        val top = baseMusicY + musicPos.y * unitPx
        val cardShape = remember(d) { RoundedCornerShape(d(26f)) }
        val surfaceModifier =
          glassSurface(
            backdrop = backdrop,
            material = material,
            darkMode = darkMode,
            shape = cardShape,
            d = d,
            shadowRadius = 22f,
            shadowOffsetY = 7f,
            shadowAlphaDark = 0.26f,
            shadowAlphaLight = 0.16f,
          )
        Box(
          modifier =
            Modifier.offset { IntOffset(left.roundToInt(), top.roundToInt()) }
              .size(d(CARD_W), d(CARD_H))
              .then(surfaceModifier)
              .pointerInput(screenWpx, screenHpx, unitPx, topInsetPx, bottomInsetPx) {
                detectDragGesturesAfterLongPress(
                  onDragStart = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDragStateChange(true)
                  },
                  onDragEnd = { finishMusicDrag() },
                  onDragCancel = { finishMusicDrag() },
                  onDrag = { change, dragAmount ->
                    change.consume()
                    val next =
                      Offset(musicOffset.x + dragAmount.x / unitPx, musicOffset.y + dragAmount.y / unitPx)
                    musicOffset = clampMusicOffset(next)
                  },
                )
              },
        ) {
          MusicCardContent(
            d = d,
            t = t,
            darkMode = darkMode,
            nowPlaying = nowPlaying,
            shuffleOn = shuffleOn,
            onTogglePlay = onTogglePlay,
            onPrev = onPrev,
            onNext = onNext,
            onToggleShuffle = onToggleShuffle,
          )
        }
      }
    }
  }
}

@Composable
private fun MusicCardContent(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  darkMode: Boolean,
  nowPlaying: NowPlaying,
  shuffleOn: Boolean,
  onTogglePlay: () -> Unit,
  onPrev: () -> Unit,
  onNext: () -> Unit,
  onToggleShuffle: () -> Unit,
) {
  val dark = darkMode
  val fg = if (dark) Color.White else Color(0xFF15161A)
  val quiet = if (dark) Color.White.copy(alpha = 0.68f) else Color(0xFF15161A).copy(alpha = 0.58f)
  val playBtnBg = if (dark) Color.White.copy(alpha = 0.16f) else Color(0xFF15161A).copy(alpha = 0.10f)
  val secondary = if (nowPlaying.lyric.isNotBlank()) nowPlaying.lyric else nowPlaying.artist.ifBlank { "正在播放" }
  val fraction =
    if (nowPlaying.durationMs > 0L) {
      (nowPlaying.positionMs.toFloat() / nowPlaying.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }
  Column(
    modifier =
      Modifier.fillMaxSize()
        .padding(start = d(14f), end = d(14f), top = d(12f), bottom = d(12f))
  ) {
    // Top row: artwork + title/artist (no heart button)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
      Box(
        modifier =
          Modifier.size(d(54f))
            .clip(RoundedCornerShape(d(14f)))
            .background(Brush.linearGradient(listOf(Color(0xFFF7C2D5), Color(0xFFCBC7FF)))),
        contentAlignment = Alignment.Center,
      ) {
        val art = nowPlaying.artwork
        if (art != null) {
          Image(
            bitmap = art,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          SvgIcon(PATH_PLAY, Color.White.copy(alpha = 0.85f), Modifier.size(d(19f)))
        }
      }
      Spacer(Modifier.width(d(12f)))
      Column(modifier = Modifier.weight(1f).padding(top = d(2f))) {
        Text(
          text = nowPlaying.title,
          modifier =
            Modifier.fillMaxWidth()
              .basicMarquee(initialDelayMillis = 1500, repeatDelayMillis = 2000, velocity = 30.dp),
          fontSize = t(17f),
          fontWeight = FontWeight.Bold,
          color = fg,
          lineHeight = t(22f),
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(d(2f)))
        Text(
          text = secondary,
          modifier =
            Modifier.fillMaxWidth()
              .basicMarquee(initialDelayMillis = 1500, repeatDelayMillis = 2000, velocity = 30.dp),
          fontSize = t(12f),
          fontWeight = FontWeight.Medium,
          color = quiet,
          lineHeight = t(16f),
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Spacer(Modifier.height(d(10f)))
    // Progress bar
    Box(
      modifier =
        Modifier.fillMaxWidth().height(d(4f)).clip(RoundedCornerShape(50)).background(fg.copy(alpha = 0.24f))
    ) {
      Box(
        modifier =
          Modifier.fillMaxHeight()
            .fillMaxWidth(fraction)
            .clip(RoundedCornerShape(50))
            .background(fg.copy(alpha = 0.95f))
      )
    }
    Spacer(Modifier.weight(1f))
    // Bottom row: ⏪ ⏩  time  shuffle  (pause)
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = d(2f)),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(d(34f)).clip(CircleShape).glassClick { onPrev() },
        contentAlignment = Alignment.Center,
      ) {
        SvgIcon(PATH_PREV_DOUBLE, fg, Modifier.size(d(20f)))
      }
      Spacer(Modifier.width(d(2f)))
      Box(
        modifier = Modifier.size(d(34f)).clip(CircleShape).glassClick { onNext() },
        contentAlignment = Alignment.Center,
      ) {
        SvgIcon(PATH_NEXT_DOUBLE, fg, Modifier.size(d(20f)))
      }
      Spacer(Modifier.width(d(8f)))
      Text(
        text = "${formatTime(nowPlaying.positionMs)} - ${formatTime(nowPlaying.durationMs)}",
        fontSize = t(11.5f),
        fontWeight = FontWeight.Medium,
        color = fg.copy(alpha = 0.9f),
        lineHeight = t(15f),
        maxLines = 1,
      )
      Spacer(Modifier.weight(1f))
      Box(
        modifier = Modifier.size(d(34f)).clip(CircleShape).glassClick { onToggleShuffle() },
        contentAlignment = Alignment.Center,
      ) {
        SvgIcon(PATH_SHUFFLE, fg.copy(alpha = if (shuffleOn) 0.98f else 0.78f), Modifier.size(d(17f)))
      }
      Spacer(Modifier.width(d(8f)))
      Box(
        modifier =
          Modifier.size(d(40f))
            .clip(CircleShape)
            .background(playBtnBg)
            .glassClick { onTogglePlay() },
        contentAlignment = Alignment.Center,
      ) {
        SvgIcon(
          d = if (nowPlaying.playing) PATH_PAUSE else PATH_PLAY,
          tint = fg,
          modifier = Modifier.size(d(15f)),
        )
      }
    }
  }
}

private fun formatTime(ms: Long): String {
  val totalSec = ms.coerceAtLeast(0L) / 1000L
  val minutes = totalSec / 60L
  val seconds = totalSec % 60L
  return String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
}

