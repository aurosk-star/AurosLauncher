@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.zmszm.lightlauncher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.zmszm.lightlauncher.model.AppEntry

internal data class DockSlot(val app: AppEntry, val iconKey: String)

private val DockBrandPink = Color(0xFFF2388A)
private val DockInkOnLight = Color(0xFF17181C)
private val DockInkOnDark = Color(0xFFF6F1F6)

/**
 * Minimal monochrome dock: no capsule/container, 24dp line icons evenly spaced across the bottom
 * with a 48dp touch target each. Icons adapt to the wallpaper (dark ink on light wallpaper, light
 * ink on dark wallpaper); the optional AI entry keeps the brand pink accent and a customisable
 * Lucide glyph.
 */
@Composable
internal fun HomeDock(
  slots: List<DockSlot>,
  lightOnDark: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onLaunch: (AppEntry) -> Unit,
  onLongClick: (AppEntry) -> Unit,
  onAiClick: () -> Unit,
  onAiLongClick: () -> Unit,
  showAiButton: Boolean = true,
  aiIconKey: String = "sparkles",
  notificationCounts: Map<String, Int> = emptyMap(),
  showNotificationBadges: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val iconColor = if (lightOnDark) DockInkOnDark else DockInkOnLight
  Row(
    modifier = modifier.height(d(58f)),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceEvenly,
  ) {
    val visible = slots.take(4)
    if (visible.isEmpty()) {
      Text(
        text = "在设置中选择导航应用",
        fontSize = t(11f),
        fontWeight = FontWeight.Medium,
        color = iconColor.copy(alpha = 0.62f),
        maxLines = 1,
        modifier = Modifier.padding(horizontal = d(8f)),
      )
    } else {
      visible.forEach { slot ->
        DockItem(
          slot = slot,
          iconColor = iconColor,
          d = d,
          t = t,
          badgeCount = if (showNotificationBadges) notificationCounts[slot.app.packageName] ?: 0 else 0,
          onClick = { onLaunch(slot.app) },
          onLongClick = { onLongClick(slot.app) },
        )
      }
    }

    if (showAiButton) {
      val aiInteraction = remember { MutableInteractionSource() }
      val aiPressed by aiInteraction.collectIsPressedAsState()
      val aiScale by
        animateFloatAsState(
          targetValue = if (aiPressed) 0.92f else 1f,
          animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
          label = "dockAiScale",
        )
      val aiHighlight by
        animateFloatAsState(
          targetValue = if (aiPressed) 0.12f else 0f,
          animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
          label = "dockAiHighlight",
        )
      Box(
        modifier =
          Modifier.size(d(48f))
            .graphicsLayer {
              scaleX = aiScale
              scaleY = aiScale
            }
            .clip(CircleShape)
            .background(iconColor.copy(alpha = aiHighlight))
            .combinedClickable(
              interactionSource = aiInteraction,
              indication = null,
              onClick = onAiClick,
              onLongClick = onAiLongClick,
            )
            .semantics { contentDescription = "AI" },
        contentAlignment = Alignment.Center,
      ) {
        LucideIcon(
          name = aiIconKey,
          tint = DockBrandPink,
          modifier = Modifier.size(d(24f)),
          stroke = 1.7f,
        )
      }
    }
  }
}

@Composable
private fun DockItem(
  slot: DockSlot,
  iconColor: Color,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  badgeCount: Int,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (pressed) 0.92f else 1f,
      animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
      label = "dockItemScale",
    )
  val highlightAlpha by
    animateFloatAsState(
      targetValue = if (pressed) 0.12f else 0f,
      animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
      label = "dockItemHighlight",
    )
  val shape = remember(d) { RoundedCornerShape(d(24f)) }

  Box(
    modifier =
      Modifier.size(d(48f))
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .background(iconColor.copy(alpha = highlightAlpha))
        .combinedClickable(
          interactionSource = interaction,
          indication = null,
          onClick = onClick,
          onLongClick = onLongClick,
        )
        .semantics { contentDescription = slot.app.label },
    contentAlignment = Alignment.Center,
  ) {
    Box(modifier = Modifier.size(d(24f)), contentAlignment = Alignment.Center) {
      LucideIcon(
        name = slot.iconKey,
        tint = iconColor,
        modifier = Modifier.size(d(24f)),
        stroke = 1.7f,
      )
      if (badgeCount > 0) {
        Box(
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .offset(x = d(7f), y = d(-5f))
              .height(d(13f))
              .widthIn(min = d(13f))
              .clip(RoundedCornerShape(50))
              .background(Color(0xFFE5484D))
              .padding(horizontal = d(3f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
            fontSize = t(7.5f),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            lineHeight = t(10f),
            maxLines = 1,
          )
        }
      }
    }
  }
}
