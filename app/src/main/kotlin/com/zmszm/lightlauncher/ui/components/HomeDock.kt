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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.kyant.backdrop.Backdrop
import com.zmszm.lightlauncher.model.AppEntry

internal data class DockSlot(val app: AppEntry, val iconKey: String)

/**
 * First-screen glass dock matching the approved design:
 * a 58dp glass capsule holding up to 4 user apps (built-in Lucide line icons + 9sp labels),
 * plus a detached 58dp glass AI circle on the right that opens the user's chosen AI app.
 */
@Composable
internal fun HomeDock(
  slots: List<DockSlot>,
  backdrop: Backdrop,
  material: GlassParams?,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onLaunch: (AppEntry) -> Unit,
  onLongClick: (AppEntry) -> Unit,
  onAiClick: () -> Unit,
  onAiLongClick: () -> Unit,
  notificationCounts: Map<String, Int> = emptyMap(),
  showNotificationBadges: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val fg = if (darkMode) Color.White.copy(alpha = 0.94f) else Color(0xFF162033)
  val pillShape = remember(d) { RoundedCornerShape(d(29f)) }

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(d(8f)),
  ) {
    Row(
      modifier =
        Modifier.weight(1f)
          .height(d(58f))
          .then(glassSurface(backdrop, material, darkMode, pillShape, d))
          .padding(horizontal = d(5f)),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      val visible = slots.take(4)
      if (visible.isEmpty()) {
        Text(
          text = "在设置中选择导航应用",
          fontSize = t(9f),
          fontWeight = FontWeight.Medium,
          color = fg.copy(alpha = 0.55f),
          maxLines = 1,
        )
      } else {
        visible.forEach { slot ->
          DockItem(
            slot = slot,
            darkMode = darkMode,
            fg = fg,
            d = d,
            t = t,
            badgeCount = if (showNotificationBadges) notificationCounts[slot.app.packageName] ?: 0 else 0,
            onClick = { onLaunch(slot.app) },
            onLongClick = { onLongClick(slot.app) },
          )
        }
      }
    }

    // Fixed AI entry on the far right (same height as the capsule).
    val aiInteraction = remember { MutableInteractionSource() }
    val aiPressed by aiInteraction.collectIsPressedAsState()
    val aiScale by
      animateFloatAsState(
        targetValue = if (aiPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "dockAiScale",
      )
    Box(
      modifier =
        Modifier.size(d(58f))
          .graphicsLayer {
            scaleX = aiScale
            scaleY = aiScale
          }
          .then(glassSurface(backdrop, material, darkMode, CircleShape, d))
          .combinedClickable(
            interactionSource = aiInteraction,
            indication = null,
            onClick = onAiClick,
            onLongClick = onAiLongClick,
          )
          .semantics { contentDescription = "AI" },
      contentAlignment = Alignment.Center,
    ) {
      LucideIcon(name = "sparkles", tint = fg, modifier = Modifier.size(d(20f)), stroke = 1.6f)
    }
  }
}

@Composable
private fun DockItem(
  slot: DockSlot,
  darkMode: Boolean,
  fg: Color,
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
      targetValue = if (pressed) 0.94f else 1f,
      animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
      label = "dockItemScale",
    )
  val highlightAlpha by
    animateFloatAsState(
      targetValue =
        if (pressed) {
          if (darkMode) 0.18f else 0.10f
        } else {
          0f
        },
      animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
      label = "dockItemHighlight",
    )
  val highlightColor = if (darkMode) Color.White else Color(0xFF162033)
  val shape = remember(d) { RoundedCornerShape(d(22f)) }

  Column(
    modifier =
      Modifier.width(d(54f))
        .height(d(48f))
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .background(highlightColor.copy(alpha = highlightAlpha))
        .combinedClickable(
          interactionSource = interaction,
          indication = null,
          onClick = onClick,
          onLongClick = onLongClick,
        ),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(modifier = Modifier.size(d(20f)), contentAlignment = Alignment.Center) {
      LucideIcon(
        name = slot.iconKey,
        tint = fg,
        modifier = Modifier.size(d(20f)),
        stroke = 1.75f,
      )
      if (badgeCount > 0) {
        Box(
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .offset(x = d(6f), y = d(-5f))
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
    Spacer(Modifier.height(d(3f)))
    Text(
      text = slot.app.label,
      fontSize = t(9f),
      fontWeight = FontWeight.Medium,
      color = fg,
      lineHeight = t(11f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(horizontal = d(1f)),
    )
  }
}
