@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.zmszm.lightlauncher.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.kyant.backdrop.Backdrop
import com.zmszm.lightlauncher.data.NotificationGroup
import com.zmszm.lightlauncher.data.NotificationRecent
import kotlin.math.abs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Minimal glass notification capsules shown above the music card / home dock.
 * Collapsed: up to 3 stacked layers (2 while music is playing). Expanded: plain capsule rows.
 */
@Composable
internal fun NotificationStack(
  groups: List<NotificationGroup>,
  expanded: Boolean,
  hasMusic: Boolean,
  availableAbovePx: Float,
  backdrop: Backdrop,
  material: GlassParams?,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onExpandChange: (Boolean) -> Unit,
  onOpen: (NotificationGroup) -> Unit,
  onClearGroup: (NotificationGroup) -> Unit,
  onClearAll: () -> Unit,
  onBoundsChange: (androidx.compose.ui.geometry.Rect?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val fg = if (darkMode) Color.White else Color(0xFF15161A)
  val density = LocalDensity.current
  LaunchedEffect(groups.isEmpty()) {
    if (groups.isEmpty()) onBoundsChange(null)
  }
  DisposableEffect(Unit) { onDispose { onBoundsChange(null) } }

  if (groups.isEmpty()) return

  val compactThresholdPx = with(density) { d(66f).toPx() }
  val collapsedSingle = hasMusic && availableAbovePx < compactThresholdPx
  val maxLayers = if (hasMusic) 2 else 3
  val collapsedLayers =
    groups
      .flatMap { group ->
        val entries =
          group.recent
            .take(3)
            .ifEmpty {
              listOf(NotificationRecent(group.latestSummary, group.latestKey, group.latestWhenMs))
            }
        entries.map { entry -> group to entry }
      }
      .sortedByDescending { it.second.whenMs }
      .take(maxLayers)
  val layerCount = if (expanded) 0 else collapsedLayers.size

  Box(
    modifier =
      modifier
        .width(d(CARD_W))
        .onGloballyPositioned { coords -> onBoundsChange(coords.boundsInRoot()) },
  ) {
    AnimatedContent(
      targetState = expanded,
      transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
      label = "notificationStackMode",
    ) { isExpanded ->
      if (isExpanded) {
        Column(modifier = Modifier.width(d(CARD_W))) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = d(11f))
                .padding(bottom = d(6f)),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "通知",
              fontSize = t(12f),
              fontWeight = FontWeight.SemiBold,
              color = fg.copy(alpha = 0.78f),
              maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            Text(
              text = "全部清除",
              fontSize = t(12f),
              fontWeight = FontWeight.Medium,
              color = fg.copy(alpha = 0.78f),
              maxLines = 1,
              modifier =
                Modifier
                  .clip(RoundedCornerShape(50))
                  .clickable { onClearAll() }
                  .padding(horizontal = d(6f), vertical = d(3f)),
            )
          }
          val expandedRows =
            groups
              .take(8)
              .flatMap { group ->
                val entries =
                  group.recent
                    .take(3)
                    .ifEmpty {
                      listOf(NotificationRecent(group.latestSummary, group.latestKey, group.latestWhenMs))
                    }
                entries.map { entry -> group to entry }
              }
          val scrollable = expandedRows.size > 4
          if (scrollable) {
            LazyColumn(
              modifier =
                Modifier.width(d(CARD_W))
                  .height(d(46f * 4 + 8f * 3)),
              verticalArrangement = Arrangement.spacedBy(d(8f)),
            ) {
              val (pinnedGroup, pinnedEntry) = expandedRows.first()
              stickyHeader(key = "pinned-${pinnedGroup.packageName}-${pinnedEntry.key}-${pinnedEntry.whenMs}") {
                val rowGroup =
                  pinnedGroup.copy(
                    latestSummary = pinnedEntry.summary,
                    latestKey = pinnedEntry.key,
                    latestWhenMs = pinnedEntry.whenMs,
                  )
                InteractiveNotificationCapsule(
                  group = rowGroup,
                  backdrop = backdrop,
                  material = material,
                  darkMode = darkMode,
                  d = d,
                  t = t,
                  onClick = { onOpen(rowGroup) },
                  onSwipeUp = { onClearGroup(pinnedGroup) },
                  swipeUpEnabled = false,
                  swipeHorizontal = true,
                )
              }
              items(
                items = expandedRows.drop(1),
                key = { (group, entry) -> "${group.packageName}-${entry.key}-${entry.whenMs}-${entry.summary}" },
              ) { (group, entry) ->
                val rowGroup =
                  group.copy(latestSummary = entry.summary, latestKey = entry.key, latestWhenMs = entry.whenMs)
                InteractiveNotificationCapsule(
                  group = rowGroup,
                  backdrop = backdrop,
                  material = material,
                  darkMode = darkMode,
                  d = d,
                  t = t,
                  onClick = { onOpen(rowGroup) },
                  onSwipeUp = { onClearGroup(group) },
                  swipeUpEnabled = false,
                  swipeHorizontal = true,
                )
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(d(8f))) {
              expandedRows.forEach { (group, entry) ->
                key(group.packageName, entry.key, entry.whenMs, entry.summary) {
                  val rowGroup =
                    group.copy(latestSummary = entry.summary, latestKey = entry.key, latestWhenMs = entry.whenMs)
                  InteractiveNotificationCapsule(
                    group = rowGroup,
                    backdrop = backdrop,
                    material = material,
                    darkMode = darkMode,
                    d = d,
                    t = t,
                    onClick = { onOpen(rowGroup) },
                    onSwipeUp = { onClearGroup(group) },
                    swipeUpEnabled = true,
                  )
                }
              }
            }
          }
        }
      } else if (collapsedSingle) {
        val total = groups.sumOf { it.count }
        val shape = remember(d) { RoundedCornerShape(d(23f)) }
        Row(
          modifier =
            Modifier.width(d(CARD_W))
              .height(d(46f))
              .then(glassSurface(backdrop, material, darkMode, shape, d))
              .pointerInput(groups.size) {
                detectTapGestures(onTap = { onExpandChange(true) })
              }
              .padding(start = d(11f), end = d(15f)),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LucideIcon("bell", fg, Modifier.size(d(20f)), stroke = 1.75f)
          Spacer(Modifier.width(d(9f)))
          Text(
            text = "$total 条通知",
            fontSize = t(13f),
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        val stackHeight by
          animateDpAsState(
            targetValue = d(46f + 9f * (layerCount - 1).coerceAtLeast(0)),
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            label = "notificationStackHeight",
          )
        Box(modifier = Modifier.width(d(CARD_W)).height(stackHeight)) {
          for (index in layerCount - 1 downTo 0) {
            val (group, entry) = collapsedLayers.getOrNull(index) ?: continue
            val rowGroup =
              group.copy(latestSummary = entry.summary, latestKey = entry.key, latestWhenMs = entry.whenMs)
            key(group.packageName, entry.key, entry.whenMs) {
              NotificationLayer(
                group = rowGroup,
                layerIndex = index,
                isTop = index == 0,
                backdrop = backdrop,
                material = material,
                darkMode = darkMode,
                d = d,
                t = t,
                onSwipeUp = { onClearGroup(group) },
                onExpand = { onExpandChange(true) },
                modifier = Modifier.align(Alignment.TopCenter),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NotificationLayer(
  group: NotificationGroup,
  layerIndex: Int,
  isTop: Boolean,
  backdrop: Backdrop,
  material: GlassParams?,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onSwipeUp: () -> Unit,
  onExpand: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val targetScale = when (layerIndex) {
    0 -> 1f
    1 -> 0.955f
    else -> 0.91f
  }
  val targetOffsetDp = 9f * layerIndex
  val targetAlpha = when (layerIndex) {
    0 -> 1f
    1 -> 0.82f
    else -> 0.58f
  }
  val scale = remember { Animatable(targetScale) }
  val offsetY = remember { Animatable(targetOffsetDp) }
  val alpha = remember { Animatable(targetAlpha) }
  LaunchedEffect(layerIndex) {
    coroutineScope {
      launch {
        scale.animateTo(targetScale, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
      }
      launch {
        offsetY.animateTo(targetOffsetDp, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
      }
      launch {
        alpha.animateTo(targetAlpha, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
      }
    }
  }
  val shape = remember(d) { RoundedCornerShape(d(23f)) }
  Box(
    modifier =
      modifier
        .width(d(CARD_W))
        .height(d(46f))
        .offset(y = d(offsetY.value))
        .graphicsLayer {
          scaleX = scale.value
          scaleY = scale.value
          this.alpha = alpha.value
          transformOrigin = TransformOrigin(0.5f, 0.5f)
        },
  ) {
    if (isTop) {
      InteractiveNotificationCapsule(
        group = group,
        backdrop = backdrop,
        material = material,
        darkMode = darkMode,
        d = d,
        t = t,
        onClick = onExpand,
        onSwipeUp = onSwipeUp,
      )
    } else {
      NotificationCapsuleVisual(
        group = group,
        darkMode = darkMode,
        d = d,
        t = t,
        modifier =
          Modifier
            .fillMaxSize()
            .then(glassSurface(backdrop, material, darkMode, shape, d))
            .pointerInput(group.packageName, group.latestKey) {
              detectTapGestures(onTap = { onExpand() })
            },
      )
    }
  }
}

@Composable
private fun InteractiveNotificationCapsule(
  group: NotificationGroup,
  backdrop: Backdrop,
  material: GlassParams?,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onClick: () -> Unit,
  onSwipeUp: () -> Unit,
  modifier: Modifier = Modifier,
  swipeUpEnabled: Boolean = true,
  swipeHorizontal: Boolean = false,
) {
  val shape = remember(d) { RoundedCornerShape(d(23f)) }
  var dragY by remember(group.latestKey) { mutableFloatStateOf(0f) }
  var dragX by remember(group.latestKey) { mutableFloatStateOf(0f) }
  val swipeThresholdPx = with(LocalDensity.current) { d(26f).toPx() }
  val horizontalThresholdPx = with(LocalDensity.current) { d(56f).toPx() }
  Box(
    modifier =
      modifier
        .width(d(CARD_W))
        .height(d(46f))
        .graphicsLayer {
          translationX = dragX
          translationY = dragY
          val fade =
            when {
              dragX != 0f -> abs(dragX) / (horizontalThresholdPx * 1.8f)
              dragY < 0f -> -dragY / (swipeThresholdPx * 4f)
              else -> 0f
            }
          alpha = (1f - fade).coerceIn(0.35f, 1f)
        }
        .then(glassSurface(backdrop, material, darkMode, shape, d))
        .then(
          when {
            swipeHorizontal -> {
              Modifier.pointerInput(group.latestKey) {
                detectHorizontalDragGestures(
                  onDragStart = { dragX = 0f },
                  onHorizontalDrag = { change, amount ->
                    change.consume()
                    dragX = (dragX + amount).coerceIn(-horizontalThresholdPx * 2.2f, horizontalThresholdPx * 2.2f)
                  },
                  onDragEnd = {
                    if (abs(dragX) > horizontalThresholdPx) {
                      dragX = 0f
                      onSwipeUp()
                    } else {
                      dragX = 0f
                    }
                  },
                  onDragCancel = { dragX = 0f },
                )
              }
            }
            swipeUpEnabled -> {
              Modifier.pointerInput(group.latestKey) {
                detectVerticalDragGestures(
                  onDragStart = { dragY = 0f },
                  onVerticalDrag = { change, amount ->
                    change.consume()
                    dragY = (dragY + amount).coerceIn(-swipeThresholdPx * 2.4f, 0f)
                  },
                  onDragEnd = {
                    if (dragY < -swipeThresholdPx) {
                      dragY = 0f
                      onSwipeUp()
                    } else {
                      dragY = 0f
                    }
                  },
                  onDragCancel = { dragY = 0f },
                )
              }
            }
            else -> Modifier
          }
        )
        .pointerInput(group.latestKey) {
          detectTapGestures(onTap = { onClick() })
        },
    contentAlignment = Alignment.CenterStart,
  ) {
    NotificationCapsuleVisual(
      group = group,
      darkMode = darkMode,
      d = d,
      t = t,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
private fun NotificationCapsuleVisual(
  group: NotificationGroup,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  modifier: Modifier = Modifier,
) {
  val fg = if (darkMode) Color.White else Color(0xFF15161A)
  Row(
    modifier = modifier.padding(start = d(11f), end = d(15f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val icon = group.appIcon
    if (icon != null) {
      Image(
        bitmap = icon,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(d(24f)).clip(RoundedCornerShape(d(7f))),
      )
    } else {
      Box(
        modifier =
          Modifier.size(d(24f))
            .clip(RoundedCornerShape(d(7f)))
            .background(fg.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        val initial = group.appLabel.trim().firstOrNull()?.toString().orEmpty()
        if (initial.isNotEmpty()) {
          Text(
            text = initial,
            fontSize = t(12f),
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
          )
        } else {
          LucideIcon("bell", fg, Modifier.size(d(15f)), stroke = 1.75f)
        }
      }
    }
    Spacer(Modifier.width(d(9f)))
    Text(
      text = capsuleTitle(group.appLabel, group.latestSummary),
      fontSize = t(13f),
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Spacer(Modifier.width(d(8f)))
    Text(
      text = "${group.count} 条",
      fontSize = t(11f),
      color = fg.copy(alpha = 0.58f),
      maxLines = 1,
    )
  }
}

private fun capsuleTitle(appLabel: String, summary: String): AnnotatedString =
  buildAnnotatedString {
    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(appLabel) }
    append(" · ")
    append(summary)
  }
